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
            [manor.mechanics.calendar :as calendar]
            [manor.mechanics.goals :as goals]
            [manor.prompt :as prompt]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def interpreter
  "The interpreter's name in the llm log, the usage events and its cache key."
  "interpreter")

(def max-calls-per-message
  "The interpreter's model calls for one message of the character's. The
  turn's :max-steps counts every model call of the turn, the character's
  and the interpreter's together, so it stays the cost guard it is on :tools."
  4)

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
  :interpreter variant is its own) and the scenario's rules (its :rules, a
  function of the world), both rendered for the :interpreter audience.
  Nothing in it is particular to an agent, so it is the same for every
  agent in a run and caches across them."
  [scenario world]
  (let [world (prompts/for-audience world :interpreter)]
    {:role "system"
     :content (str (prompts/render world "agent/preamble.md" {})
                   (when-let [rules (:rules scenario)]
                     (str "\n\n" (rules world))))}))

(defn- view-json [scenario world agent-id]
  (prompt/->json (prompt/agent-view scenario world agent-id)))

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
  [{:keys [scenario] :as run} world agent-id {:keys [goals-due? journal-due?]} view text]
  (let [lines (prompt/recent-lines world (run/events run) agent-id recent-events)]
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
   :messages [(system-message (:scenario run) @(:world run))]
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
  (let [world @(:world run)
        agent-id (:agent-id session)
        view (view-json (:scenario run) world agent-id)
        content (if (:view session)
                  (next-message world agent-id (when (not= view (:view session)) view) text)
                  (first-message run world agent-id session view text))]
    (-> session
        (update :messages conj {:role "user" :content content})
        (assoc :view view))))

;; ---------------------------------------------------------------------------
;; One response's calls

(defn- own-mistake?
  "Is `call` the interpreter's own mistake, which it corrects and the
  character never sees: a tool the agent hasn't, or arguments that don't
  decode? Judged from the call's structure, not the engine's reply."
  [by-name {:keys [name arguments]}]
  (let [action (get by-name name)]
    (or (nil? action) (some? (:error (a/decode-args action arguments))))))

(defn- not-done?
  "Was the call refused by the world (a rejection, or a query's refusal or
  failure)? These prefixes are the engine's own (turn/handle-call)."
  [content]
  (or (str/starts-with? content "rejected:") (str/starts-with? content "error:")))

(defn- skipped
  "The reply to a call after the calls stopped, so the calls happen in the
  order meant: the turn is over, or an earlier one wasn't done."
  [turn-over? {:keys [id]}]
  {:role "tool" :tool_call_id id
   :content (if turn-over?
              "ignored: your turn is already over"
              "ignored: an earlier call in this reply was not done")})

(defn- handle-calls
  "Handle `calls` in order through turn/handle-call, stopping at the first
  that is the interpreter's own mistake or that the world refuses, or once
  the turn is done (the rest are skipped). Returns {:st :replies :shown
  :refused?}, with :shown the [call reply] pairs to show the character:
  every call but the interpreter's own mistakes."
  [run agent-id by-name call-opts st calls]
  (reduce (fn [{:keys [st stopped?] :as acc} call]
            (if stopped?
              (update acc :replies conj (skipped (:done? st) call))
              (let [mistake? (own-mistake? by-name call)
                    st' (turn/handle-call run agent-id by-name call-opts (assoc st :replies []) call)
                    reply (last (:replies st'))
                    refused? (and (not mistake?) (not-done? (:content reply)))]
                (cond-> (-> acc
                            (assoc :st (dissoc st' :replies))
                            (update :replies conj reply))
                  (not mistake?) (update :shown conj [call reply])
                  (or mistake? refused? (:done? st')) (assoc :stopped? true)
                  refused? (assoc :refused? true)))))
          {:st st :replies [] :shown [] :stopped? false :refused? false}
          calls))

;; ---------------------------------------------------------------------------
;; Feedback

(defn- action-line [{:keys [name arguments]} {:keys [content]}]
  (str "- `" name " " (if (string? arguments) arguments (prompt/->json arguments)) "`: " content))

(defn- feedback
  "What the character is told, written by code: each action they were taken
  to mean, with its arguments, beside the engine's reply, and the
  interpreter's own text if it wrote any (decision 9)."
  [world shown text]
  (let [parts (cond-> []
                (seq shown) (conj (prompts/render world "plain/feedback-actions.md"
                                                  {:actions (str/join "\n" (map #(apply action-line %) shown))}))
                text (conj (prompts/render world "plain/feedback-note.md" {:text text})))]
    (if (seq parts)
      (str/join "\n\n" parts)
      (prompts/render world "plain/nothing-done.md" {}))))

;; ---------------------------------------------------------------------------
;; The step

(defn- finish
  "The result of interpreting a message: the session, the feedback (through
  `present`) and whether the turn is done."
  [run session shown note]
  {:session session
   :feedback (present (feedback @(:world run) shown note))
   :done? (boolean (:done? (:st session)))})

(defn interpret!
  "Interpret one message of `agent-id`'s, `text`, in `session` (see
  `session`): the interpreter's calls go through turn/handle-call until it
  answers without calls, the world refuses one, the turn is done, or it has
  made `max-calls` calls (default `max-calls-per-message`). Its own
  mistakes (an unknown tool, bad arguments) go back to it only. Returns
  {:session :feedback :done?}."
  ([run agent-id session text] (interpret! run agent-id session text max-calls-per-message))
  ([run agent-id session text max-calls]
   (loop [session (with-message run session text), n 0, shown [], note nil]
     (let [st (:st session)]
       (if (or (:done? st) (>= n max-calls))
         (finish run session shown note)
         (let [world @(:world run)
               actions ((:actions-fn session))
               request (assoc (:settings session) :messages (:messages session)
                              :tools (mapv #(a/->tool % (prompts/for-audience world :interpreter)) actions))
               response (models/complete! run interpreter
                                          (assoc request :ctx {:world world :agent-id agent-id
                                                               :role (:role (w/agent world agent-id))
                                                               :interpreter? true
                                                               :step (:calls session) :used (:used st)}))
               _ (models/record-usage! run interpreter request response {:for agent-id})
               calls (:tool-calls response)
               note (or (some-> (:content response) str/trim not-empty) note)]
           (if (empty? calls)
             (do (models/record-call! run interpreter request response [] {:for agent-id})
                 (finish run (-> session
                                 (update :messages models/conj-reply (:message response))
                                 (update :calls inc))
                         shown note))
             (let [{:keys [replies refused?] st' :st more :shown}
                   (try (handle-calls run agent-id (a/by-name actions) (:call-opts session) st calls)
                        (catch Throwable t
                          (models/record-call! run interpreter request response [] {:for agent-id})
                          (throw t)))
                   session (-> session
                               (assoc :st st')
                               (update :messages #(into (models/conj-reply % (:message response)) replies))
                               (update :calls inc))
                   shown (into shown more)]
               (models/record-call! run interpreter request response replies {:for agent-id})
               (if refused?
                 (finish run session shown note)
                 (recur session (inc n) shown note))))))))))

;; ---------------------------------------------------------------------------
;; The turn

(defn- character-feedback
  "The user message back to the character after `response`: an empty
  answer cut off by :max-tokens is told to think briefly, another empty one
  that nothing was done; otherwise the interpretation's feedback."
  [world response result]
  (cond result (:feedback result)
        (= "length" (:finish-reason response)) (prompts/render (prompts/for-audience world :plain) "agent/nudge-length.md" {})
        :else (prompts/render world "plain/nothing-done.md" {})))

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
              budget (min max-calls-per-message (- max-steps (calls-made (inc step) session)))
              result (try (when text (interpret! run agent-id session text budget))
                          (catch Throwable t
                            (models/record-call! run agent-id request response [])
                            (throw t)))
              session (if result (:session result) session)
              st' (:st session)
              reminder (when (and remind (not (:done? st')))
                         (remind st' (reminder-calls step session max-steps) (actions-fn)))
              content (cond-> (character-feedback @(:world run) response result)
                        reminder (str "\n\n" reminder))
              replies [{:role "user" :content content}]]
          (models/record-call! run agent-id request response replies)
          (recur (into (models/conj-reply messages (:message response)) replies)
                 (inc step) session))))))
