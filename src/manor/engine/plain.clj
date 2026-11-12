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
  \"interpreter\"."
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
  "The interpreter's model calls for one message of the character's, apart
  from the turn's :max-steps, which counts the character's messages."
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
  "The interpreter's system message: its preamble and the scenario's rules
  (its :rules, a function of the world). Nothing in it is particular to an
  agent, so it is the same for every agent in a run and caches across them."
  [scenario world]
  {:role "system"
   :content (str (prompts/render world "interpreter/preamble.md" {})
                 (when-let [rules (:rules scenario)]
                   (str "\n\n" (rules world))))})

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

(defn- first-message
  "The interpreter's first user message of a turn, ordered by how often each
  part changes (the provider caches the longest shared start): the calendar
  and the recent events first, the view and the character's words last."
  [{:keys [scenario] :as run} world agent-id {:keys [goals-due?]} view text]
  (let [lines (prompt/recent-lines world (run/events run) agent-id recent-events)]
    (prompts/render world "interpreter/context.md"
                    {:name (:name (w/agent world agent-id))
                     :calendar (or (calendar/character-section world agent-id) "")
                     :recent (if (seq lines) (str/join "\n" lines) "(nothing yet)")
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
  for turn/handle-call; :goals-due?, whether this turn asks them to review
  their goals."
  [run agent-id {:keys [actions-fn call-opts goals-due?]}]
  {:agent-id agent-id
   :messages [(system-message (:scenario run) @(:world run))]
   :actions-fn actions-fn
   :call-opts call-opts
   :goals-due? goals-due?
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

(defn- reply-kind
  "How the engine's reply to a call reads for the driver: :error (the
  interpreter's own mistake, kept inside), :rejected (the world's answer),
  or :done. These prefixes are the engine's own (turn/handle-call)."
  [content]
  (cond (str/starts-with? content "error:") :error
        (str/starts-with? content "rejected:") :rejected
        :else :done))

(defn- skipped
  "The reply to a call after one that wasn't done: it is skipped, so the
  calls happen in the order meant."
  [{:keys [id]}]
  {:role "tool" :tool_call_id id :content "ignored: an earlier call in this reply was not done"})

(defn- handle-calls
  "Handle `calls` in order through turn/handle-call, stopping at the first
  that errs or is rejected, or once the turn is done (the rest are
  skipped). Returns {:st :replies :shown :rejected?}, with :shown the [call
  reply] pairs to show the character."
  [run agent-id by-name call-opts st calls]
  (reduce (fn [{:keys [st stopped?] :as acc} call]
            (if stopped?
              (update acc :replies conj (skipped call))
              (let [st' (turn/handle-call run agent-id by-name call-opts (assoc st :replies []) call)
                    reply (last (:replies st'))
                    kind (reply-kind (:content reply))]
                (cond-> (-> acc
                            (assoc :st (dissoc st' :replies))
                            (update :replies conj reply))
                  (not= :error kind) (update :shown conj [call reply])
                  (or (not= :done kind) (:done? st')) (assoc :stopped? true)
                  (= :rejected kind) (assoc :rejected? true)))))
          {:st st :replies [] :shown [] :stopped? false :rejected? false}
          calls))

(defn- record-usage!
  "The interpreter's usage, counted towards the run's cost under its own
  name, with the agent it was for."
  [run agent-id request response]
  (run/emit! run [{:type :llm/usage :actor interpreter :visible-to :system
                   :data (assoc (:usage response) :agent interpreter :for agent-id :model (:model request))}]))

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

(defn interpret!
  "Interpret one message of `agent-id`'s, `text`, in `session` (see
  `session`): the interpreter's calls go through turn/handle-call until it
  answers without calls, one is rejected, the turn is done, or it has made
  `max-calls-per-message` calls. `error:` replies go back to the
  interpreter only. Returns {:session :feedback :done?}, the feedback
  already through `present`."
  [run agent-id session text]
  (loop [session (with-message run session text), n 0, shown [], note nil]
    (let [st (:st session)
          by-name (a/by-name ((:actions-fn session)))
          finish (fn [session shown note]
                   {:session session
                    :feedback (present (feedback @(:world run) shown note))
                    :done? (boolean (:done? (:st session)))})]
      (if (or (:done? st) (>= n max-calls-per-message))
        (finish session shown note)
        (let [world @(:world run)
              actions ((:actions-fn session))
              request (assoc (:settings session) :messages (:messages session)
                             :tools (mapv #(a/->tool % world) actions))
              response (models/complete! run interpreter
                                         (assoc request :ctx {:world world :agent-id agent-id
                                                              :role (:role (w/agent world agent-id))
                                                              :interpreter? true
                                                              :step (:calls session) :used (:used st)}))
              _ (record-usage! run agent-id request response)
              calls (:tool-calls response)
              note (or (some-> (:content response) str/trim not-empty) note)]
          (if (empty? calls)
            (do (models/record-call! run interpreter request response [] {:for agent-id})
                (finish (-> session
                            (update :messages models/conj-reply (:message response))
                            (update :calls inc))
                        shown note))
            (let [{:keys [replies rejected?] st' :st more :shown}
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
              (if rejected?
                (finish session shown note)
                (recur session (inc n) shown note)))))))))

;; ---------------------------------------------------------------------------
;; The turn

(defn- character-feedback
  "The user message back to the character after `response`: an empty
  answer cut off by :max-tokens is told to think briefly, another empty one
  that nothing was done; otherwise the interpretation's feedback."
  [world response result]
  (cond result (:feedback result)
        (= "length" (:finish-reason response)) (prompts/render world "plain/nudge-length.md" {})
        :else (prompts/render world "plain/nothing-done.md" {})))

(defn run-turn
  "A :plain agent's turn, beside turn/run-calls and turn/human-calls, and
  shaped like them: `settings` are the character's call settings, sent with
  no tools; `messages` start their conversation; `actions-fn` (fn []) gives
  their tools from the live world, for the interpreter; `call-opts` go to
  turn/handle-call; `remind` (fn [turn-state calls-made next-actions]) may
  add a reminder to the feedback; `goals-due?` goes to the session; `ctx`
  goes to the LLM with each call. Ends when a turn-ending action is
  accepted or `max-steps` messages are spent. Returns the turn state."
  [run agent-id {:keys [settings messages actions-fn max-steps call-opts remind goals-due? ctx]}]
  (loop [messages messages, step 0
         session (session run agent-id {:actions-fn actions-fn :call-opts call-opts :goals-due? goals-due?})]
    (let [st (:st session)]
      (if (or (:done? st) (>= step max-steps))
        st
        (let [world @(:world run)
              request (assoc settings :messages messages :tools [])
              response (models/complete! run agent-id
                                         (assoc request :ctx (merge {:world world :agent-id agent-id :step step
                                                                     :used (:used st) :interface :plain}
                                                                    ctx)))
              _ (models/record-usage! run agent-id request response)
              text (some-> (:content response) str/trim not-empty)
              result (try (when text (interpret! run agent-id session text))
                          (catch Throwable t
                            (models/record-call! run agent-id request response [])
                            (throw t)))
              session (if result (:session result) session)
              st' (:st session)
              reminder (when (and remind (not (:done? st')))
                         (remind st' (inc step) (actions-fn)))
              content (cond-> (character-feedback @(:world run) response result)
                        reminder (str "\n\n" reminder))
              replies [{:role "user" :content content}]]
          (models/record-call! run agent-id request response replies)
          (recur (into (models/conj-reply messages (:message response)) replies)
                 (inc step) session))))))
