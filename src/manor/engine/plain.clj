(ns manor.engine.plain
  "The plain interface (docs/plain-interface-design.md): a character says
  in plain text what they do, and a second model, the interpreter, makes
  the tool calls it means. Its calls go through turn/handle-call exactly as
  an agent's do, so nothing below the turn knows the difference.

  Two layers:
  - `interpret!`, one message of the character's: text in, the
    interpreter's calls, feedback out. The interpreter's session lasts one
    turn and is built only from what that agent may see.
  - `run-turn`, a turn: the character's model calls without tools, each
    answer interpreted, the feedback sent back, until a turn-ending action
    is accepted or `:max-steps` messages are spent. It returns the same
    turn state as turn/run-calls.

  The interpreter makes no events of its own; only the actions it calls
  do. Its calls are in the llm log as agent \"interpreter\" with :for, the
  agent they were for, and their usage counts towards the run's cost under
  \"interpreter\". A turn's :max-steps counts the character's calls and
  the interpreter's together."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.engine.models :as models]
            [manor.engine.run :as run]
            [manor.engine.turn :as turn]
            [manor.format :as fmt]
            [manor.knowledge :as knowledge]
            [manor.core.calendar :as calendar]
            [manor.core.goals :as goals]
            [manor.engine.prompt :as prompt]
            [manor.prompts :as prompts]
            [manor.recent :as recent]
            [manor.world :as w]))

(def interpreter
  "The interpreter's name in the llm log, the usage events and its cache key."
  "interpreter")

(def max-attempts
  "The interpreter's model calls for one message of the character's: the
  first, and more only to correct its own mistakes. The turn's :max-steps
  counts every model call of the turn, the character's and the
  interpreter's together, so it stays the cost guard it is on :tools."
  3)

(def recent-events
  "How many of the latest events the agent saw go into the interpreter's
  context, so \"answer him\" and \"the letter that just came\" resolve."
  8)

(defn interface
  "Which interface `agent` acts through: :tools or :plain. The agent's own
  :interface (a world-file key), else the run's. The GM and human seats are
  always on :tools (decisions 7 and 11 of the design)."
  [opts agent]
  (if (or (= :gm (:role agent)) (= :human (:controller agent)))
    :tools
    (or (:interface agent) (:interface opts) :tools)))

(defn interpreter-settings
  "The interpreter's call settings: the run's :interpreter, in the form of an
  agent's :model (an id, or a map of call settings), over the run's; the
  run's :model without it."
  [opts]
  (models/call-settings opts {:model (:interpreter opts)}))

(defn present
  "What goes back to the character, from the feedback the engine wrote. The
  identity for now: the place for a presentation layer that hides ids and
  tool names (section 9 of the design)."
  [text]
  text)

;; ---------------------------------------------------------------------------
;; The interpreter's request

(defn- system-message
  "The interpreter's system message: its preamble (agent/preamble.md, whose
  :interpreter variant is its own), its guide to reading what a character
  says (interpreter/guide.md), what to do when a message holds several
  things (interpreter/several-things.md, or several-things-chain.md when
  `mode`, the run's :plain-calls, is :chain) and the scenario's rules (its
  :rules, a function of the world), all rendered for the :interpreter
  audience. Nothing in it is particular
  to an agent, so it is the same for every agent in a run and caches
  across them."
  [scenario world mode]
  (let [world (prompts/for-audience world :interpreter)]
    {:role "system"
     :content (str (prompts/render world "agent/preamble.md" {})
                   "\n\n" (prompts/render world "interpreter/guide.md" {})
                   "\n\n" (prompts/render world (if (= :chain mode)
                                                   "interpreter/several-things-chain.md"
                                                   "interpreter/several-things.md")
                                           {})
                   (when-let [rules (:rules scenario)]
                     (str "\n\n" (rules world))))}))

(defn interpreter-view
  "The agent's view as the interpreter is given it: `prompt/agent-view`
  without their inner state (their view of others sits outside `agent-view`
  as a record section and is never sent to the interpreter). It needs only
  who and what they can mean, and inner state invites it to act for them."
  [scenario world agent-id]
  (update (prompt/agent-view scenario (knowledge/world-for world agent-id) agent-id)
          :you dissoc :inner))

(defn- view-json [scenario world agent-id]
  (fmt/->json (interpreter-view scenario world agent-id)))

(defn- goals-text
  "The agent's current goals, for a turn that asks them to review them, so
  the interpreter can copy those they keep."
  [world agent-id]
  (prompts/render world "interpreter/goals.md"
                  {:name (:name (w/agent world agent-id))
                   :goals (let [gs (goals/goals world agent-id)]
                            (if (seq gs) (str/join "\n" (map #(str "- " %) gs)) "(none yet)"))}))

(defn- journal-text
  "That a journal entry is due this turn, so the interpreter makes the
  character's journal lines into a `journal` call."
  [world agent-id]
  (prompts/render world "interpreter/journal.md" {:name (:name (w/agent world agent-id))}))

(defn- first-message
  "The interpreter's first user message of a turn, ordered by how often each
  part changes (the provider caches the longest shared start): the calendar
  and the recent events first, the view and the character's words last."
  [run world agent-id {:keys [goals-due? journal-due?]} view text]
  (let [lines (recent/lines world (run/events run) agent-id recent-events)]
    (prompts/render world "interpreter/context.md"
                    {:name (:name (w/agent world agent-id))
                     :calendar (or (calendar/character-section world agent-id) "")
                     :recent (if (seq lines) (str/join "\n" lines) "(nothing yet)")
                     :journal (if journal-due? (journal-text world agent-id) "")
                     :goals (if goals-due? (goals-text world agent-id) "")
                     :view view
                     :text text})))

(defn- next-message
  "A later message of the turn: the fresh view if an action changed it,
  then the character's words."
  [world agent-id changed-view text]
  (let [name (:name (w/agent world agent-id))]
    (prompts/render world "interpreter/next.md"
                    {:name name :text text
                     :view (if changed-view
                             (prompts/render world "interpreter/view-changed.md" {:name name :view changed-view})
                             "")})))

(defn session
  "A new interpreter session for `agent-id`'s turn. `opts`: :actions-fn
  (fn [] actions), the agent's tools from the live world; :call-opts, as
  for turn/handle-call; :goals-due? and :journal-due?, whether this turn
  asks them to review their goals and to write in their journal."
  [run agent-id {:keys [actions-fn call-opts goals-due? journal-due?]}]
  {:agent-id agent-id
   :messages [(system-message (:scenario run) @(:world run) (:plain-calls (:opts run)))]
   :actions-fn actions-fn
   :call-opts call-opts
   :goals-due? goals-due?
   :journal-due? journal-due?
   :settings (interpreter-settings (:opts run))
   :view nil
   :calls 0
   :st {:finals [] :queries 0 :used []}})

(defn- with-message
  "The session with the character's `text` added as the interpreter's next
  user message: the whole context the first time, later only what changed."
  [run session text]
  (let [agent-id (:agent-id session)
        world (knowledge/world-for @(:world run) agent-id)
        view (view-json (:scenario run) world agent-id)
        content (if (:view session)
                  (next-message world agent-id (when (not= view (:view session)) view) text)
                  (first-message run world agent-id session view text))]
    (-> session
        (update :messages conj {:role "user" :content content})
        (assoc :view view))))

;; ---------------------------------------------------------------------------
;; One response's calls

(defn calls-mode
  "How many calls of one interpreter response are carried out: the run's
  :plain-calls, :first (the default: only the first, decision 12) or
  :chain (experimental, for the harness: the calls in order until one is
  refused, is its own mistake or ends the turn; see `handle-chain`)."
  [opts]
  (or (:plain-calls opts) :first))

(defn own-mistake?
  "Is `call` the interpreter's own mistake, which it corrects and the
  character never sees: a tool the agent hasn't, or arguments that don't
  decode? Judged from the call's structure, not the engine's reply."
  [by-name {:keys [name arguments]}]
  (let [action (get by-name name)]
    (or (nil? action) (some? (:error (a/decode-args action arguments))))))

(defn- not-done-reply
  "The reply to a call of a response that wasn't carried out: after the
  first in :first mode, after the call that stopped a chain in :chain."
  [mode {:keys [id]}]
  {:role "tool" :tool_call_id id
   :content (if (= :chain mode)
              "not done: an earlier call in this reply was refused, was a mistake, or ended the turn"
              "not done: one action at a time; only the first call of a reply is carried out")})

(defn- carry-out
  "Carry out `call` through turn/handle-call. Returns [st reply]."
  [run agent-id by-name call-opts st call]
  (let [st' (turn/handle-call run agent-id by-name call-opts (assoc st :replies []) call)]
    [(dissoc st' :replies) (last (:replies st'))]))

(defn- refused?
  "Did the engine refuse the call: a `rejected:` reply (the world's answer)
  or an `error:` one (a query the world refused)? Read from the engine's own
  reply prefixes (manor.engine.turn/handle-call), not from model text."
  [{:keys [content]}]
  (boolean (re-find #"^(rejected|error):" (str content))))

(defn- handle-first-call
  "Carry out the first of `calls`; the rest get `not-done-reply`. Returns
  {:st :replies :done :mistake? :rest-not-done?}: :done is [[call reply]]
  unless the call was its own mistake."
  [run agent-id by-name call-opts st [call & more]]
  (let [mistake? (own-mistake? by-name call)
        [st reply] (carry-out run agent-id by-name call-opts st call)]
    {:st st
     :replies (into [reply] (map #(not-done-reply :first %)) more)
     :done (if mistake? [] [[call reply]])
     :mistake? mistake?
     :rest-not-done? (boolean more)}))

(defn- handle-chain
  "Carry out `calls` in order, each through turn/handle-call on the world
  the earlier ones left, stopping after the first that is refused, is the
  interpreter's own mistake, or ends the turn; the rest get
  `not-done-reply`. Returns as `handle-first-call`; :mistake? only when the
  first call was its own mistake (so nothing was done and it may correct
  itself), and a later mistake just stops the chain. The agent's tools
  are fetched again for each call after the first (`actions-fn`), as
  turn/run-calls does: walking into a shop can offer new ones."
  [run agent-id by-name actions-fn call-opts st calls]
  (loop [st st, [call & more] calls, replies [], done [], by-name by-name]
    (let [mistake? (own-mistake? by-name call)
          finals (count (:finals st))
          [st reply] (carry-out run agent-id by-name call-opts st call)
          replies (conj replies reply)
          done (if mistake? done (conj done [call reply]))
          stop? (or mistake? (refused? reply) (:done? st) (> (count (:finals st)) finals))]
      (if (and more (not stop?))
        (recur st more replies done (a/by-name (actions-fn)))
        {:st st
         :replies (into replies (map #(not-done-reply :chain %)) more)
         :done done
         :mistake? (and mistake? (empty? done))
         :rest-not-done? (boolean more)}))))

(defn- not-done?
  "Is `reply` the driver's own `not-done-reply`?"
  [{:keys [content]}]
  (str/starts-with? (str content) "not done:"))

(defn- without-undone-arguments
  "The interpreter's `message` as its session keeps it: the calls that
  weren't carried out (their reply in `replies` is `not-done-reply`) with
  empty arguments. They only mark that the rest of the message wasn't done;
  arguments it wrote for them are not the character's words, and kept they
  would be read back later as if they were (\"start a conversation with
  her\" taking the words it once guessed)."
  [message replies]
  (let [undone (into #{} (comp (filter not-done?) (map :tool_call_id)) replies)]
    (cond-> message
      (seq undone) (update :tool_calls (partial mapv #(cond-> % (undone (:id %)) (assoc-in [:function :arguments] "{}")))))))

(defn- handle-calls
  "Carry out the calls of one response as the run's `calls-mode` says."
  [run agent-id by-name actions-fn call-opts st calls]
  (if (= :chain (calls-mode (:opts run)))
    (handle-chain run agent-id by-name actions-fn call-opts st calls)
    (handle-first-call run agent-id by-name call-opts st calls)))

;; ---------------------------------------------------------------------------
;; Feedback

(defn- action-line [[{:keys [name arguments]} {:keys [content]}]]
  (str "`" name " " (if (string? arguments) arguments (fmt/->json arguments)) "`: " content))

(defn- feedback
  "What the character is told, written by code (decision 9): the actions
  they were taken to mean, with their arguments, beside the engine's
  replies (one: plain/feedback-action.md; several, in :chain mode:
  plain/feedback-chain.md), and that the rest of what they said was not
  done when the interpreter made more calls than were carried out; or,
  when it made none, its own text (a question, or why it can't be done).
  Nil when there is neither."
  [world {:keys [shown rest-not-done? note mode]}]
  (cond
    (seq shown)
    (cond-> (if (next shown)
              (prompts/render world "plain/feedback-chain.md" {:actions (str/join "\n" (map action-line shown))})
              (prompts/render world "plain/feedback-action.md" {:action (action-line (first shown))}))
      rest-not-done? (str "\n\n" (prompts/render world (if (= :chain mode) "plain/chain-rest-not-done.md" "plain/rest-not-done.md") {})))
    note (prompts/render world "plain/feedback-note.md" {:text note})))

;; ---------------------------------------------------------------------------
;; The step

(defn- finish
  "The result of interpreting a message: the session, the feedback (through
  `present`), whether the turn is done, and whether anything was made of
  the message (an action, or the interpreter's own text): when nothing
  was, the feedback says so (plain/nothing-done.md)."
  [run session outcome]
  (let [world @(:world run)
        text (feedback world outcome)]
    {:session session
     :feedback (present (or text (prompts/render world "plain/nothing-done.md" {})))
     :understood? (some? text)
     :done? (boolean (:done? (:st session)))}))

(defn- ask-interpreter!
  "One interpreter call in `session`, with the agent's tools from the live
  world. Returns [request response actions]."
  [run agent-id session]
  (let [world @(:world run)
        actions ((:actions-fn session))
        request (assoc (:settings session) :messages (:messages session)
                       :tools (mapv #(a/->tool % (-> (knowledge/world-for world agent-id)
                                                     (prompts/for-audience :interpreter)))
                                    actions))
        response (models/complete! run interpreter
                                   (assoc request :ctx {:world world :agent-id agent-id
                                                        :role (:role (w/agent world agent-id))
                                                        :interpreter? true
                                                        :step (:calls session) :used (:used (:st session))}))]
    (models/record-usage! run interpreter request response {:for agent-id})
    [request response actions]))

(defn interpret!
  "Interpret one message of `agent-id`'s, `text`, in `session` (see
  `session`): one action per message. Only the first call of the
  interpreter's response is carried out, through turn/handle-call; any
  others are not done, and the feedback says so. The interpreter is asked
  again for the message only when that call was its own mistake (an unknown
  tool, bad arguments), which goes back to it only, up to `max-calls`
  interpreter calls (default `max-attempts`). Its text goes back to the
  character only from a response with no call. Returns {:session :feedback
  :understood? :done?}. With the run's :plain-calls :chain (`calls-mode`)
  the calls of one response are carried out in order instead, until one is
  refused, is a mistake or ends the turn (`handle-chain`); it is still not
  called again after their results, except after its own mistake on the
  first call."
  ([run agent-id session text] (interpret! run agent-id session text max-attempts))
  ([run agent-id session text max-calls]
   (loop [session (with-message run session text), n 1]
     (let [[request response actions] (ask-interpreter! run agent-id session)
           calls (:tool-calls response)
           session (update session :calls inc)]
       (if (empty? calls)
         (do (models/record-call! run interpreter request response [] {:for agent-id})
             (finish run (update session :messages models/conj-reply (:message response))
                     {:note (some-> (:content response) str/trim not-empty)}))
         (let [{:keys [st replies done mistake? rest-not-done?]}
               (try (handle-calls run agent-id (a/by-name actions) (:actions-fn session) (:call-opts session) (:st session) calls)
                    (catch Throwable t
                      (models/record-call! run interpreter request response [] {:for agent-id})
                      (throw t)))
               session (-> session
                           (assoc :st st)
                           (update :messages models/conj-reply (without-undone-arguments (:message response) replies))
                           (update :messages into replies))]
           (models/record-call! run interpreter request response replies {:for agent-id})
           (cond
             (not mistake?) (finish run session {:shown done :rest-not-done? rest-not-done?
                                                 :mode (calls-mode (:opts run))})
             (< n max-calls) (recur session (inc n))
             :else (finish run session {}))))))))

;; ---------------------------------------------------------------------------
;; The turn

(defn- character-feedback
  "The user message back to the character after `response`: an empty
  answer cut off by :max-tokens is told to think briefly, another empty one
  that nothing was done; otherwise the interpretation's feedback. It ends
  with `reminder` if there is one, else, after an action or the
  interpreter's answer while the turn goes on, by asking what they do next
  (plain/what-next.md): a reminder asks that already, and so do the
  replies that nothing was done and to think briefly."
  [world response result reminder]
  (let [text (cond result (:feedback result)
                   (= "length" (:finish-reason response)) (prompts/render (prompts/for-audience world :plain) "agent/nudge-length.md" {})
                   :else (prompts/render world "plain/nothing-done.md" {}))
        ending (or reminder (when (and (:understood? result) (not (:done? result)))
                              (prompts/render world "plain/what-next.md" {})))]
    (cond-> text ending (str "\n\n" ending))))

(defn- calls-made
  "The turn's model calls so far: the character's `step` messages and the
  interpreter's calls."
  [step session]
  (+ step (:calls session)))

(defn- reminder-calls
  "The count to give the turn's `remind` after a message, so its reminders
  mean what they do on :tools: the early one after the second message, the
  last one when only one more message (and one interpreter call) fits in
  `max-steps`, and none once no further message fits."
  [step session max-steps]
  (let [left (- max-steps (calls-made (inc step) session))]
    (cond (< left 2) max-steps
          (= left 2) (dec max-steps)
          :else (inc step))))

(defn run-turn
  "A :plain agent's turn, beside turn/run-calls and turn/human-calls, and
  shaped like them: `settings` are the character's call settings, sent with
  no tools; `messages` start their conversation; `actions-fn` (fn []) gives
  their tools from the live world, for the interpreter; `call-opts` go to
  turn/handle-call; `remind` (fn [turn-state calls-made next-actions]) may
  add a reminder to the feedback; `goals-due?` and `journal-due?` go to the
  session; `ctx`
  goes to the LLM with each call. Ends when a turn-ending action is
  accepted or no further message and interpreter call fit in `max-steps`,
  which counts both. Returns the turn state."
  [run agent-id {:keys [settings messages actions-fn max-steps call-opts remind goals-due? journal-due? ctx]}]
  (loop [messages messages, step 0
         session (session run agent-id {:actions-fn actions-fn :call-opts call-opts
                                        :goals-due? goals-due? :journal-due? journal-due?})]
    (let [st (:st session)]
      (if (or (:done? st) (> (+ 2 (calls-made step session)) max-steps))
        st
        (let [world @(:world run)
              request (assoc settings :messages messages :tools [])
              response (models/complete! run agent-id
                                         (assoc request :ctx (merge {:world world :agent-id agent-id :step step
                                                                     :used (:used st) :interface :plain}
                                                                    ctx)))
              _ (models/record-usage! run agent-id request response)
              text (some-> (:content response) str/trim not-empty)
              budget (min max-attempts (- max-steps (calls-made (inc step) session)))
              result (try (when text (interpret! run agent-id session text budget))
                          (catch Throwable t
                            (models/record-call! run agent-id request response [])
                            (throw t)))
              session (if result (:session result) session)
              st' (:st session)
              reminder (when (and remind (not (:done? st')))
                         (remind st' (reminder-calls step session max-steps) (actions-fn)))
              replies [{:role "user" :content (character-feedback @(:world run) response result reminder)}]]
          (models/record-call! run agent-id request response replies)
          (recur (into (models/conj-reply messages (:message response)) replies)
                 (inc step) session))))))
