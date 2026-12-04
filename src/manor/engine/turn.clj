(ns manor.engine.turn
  "The model calls of one turn, or one speaking turn in a conversation:
  each response's tool calls are handled in order, with replies, nudges
  and reminders sent back, until a turn-ending action or the step limit."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.engine.models :as models]
            [manor.engine.resolve :as resolve]
            [manor.engine.run :as run]
            [manor.format :as fmt]
            [manor.knowledge :as knowledge]
            [manor.prompts :as prompts]))

(def modes
  "The four kinds of turn (docs/architecture-simplification-design.md, 2.2),
  each named by its key in a turn's call options (:mode):
  :turn, an agent's own turn; :speaking, one line in a conversation;
  :answer, a short answer to an asking (ask-along, or a stopped walker
  before the stopper decides); :reaction-turn, an answer to an asking with
  a :turn (a stopper's turn of their own within the walker's).
  :max-steps is the model calls allowed (:run: the run's :max-steps).
  :handoffs are the other people's calls it may run within it: :converse
  (a conversation) and :react (an :ask action's answers, a query's
  :react). :occupation-policy says what its calls do to an interrupted
  occupation (manor.engine.resolve/apply-occupation-policy!)."
  {:turn {:max-steps :run :handoffs #{:converse :react} :occupation-policy :end-on-action}
   :speaking {:max-steps 10 :handoffs #{:react} :occupation-policy :preserve}
   :answer {:max-steps 3 :handoffs #{} :occupation-policy :preserve}
   :reaction-turn {:max-steps :run :handoffs #{} :occupation-policy :end-on-final}})

(defn mode
  "The mode named `k` (a key of `modes`)."
  [k]
  (or (get modes k) (throw (ex-info (str "no turn mode " (pr-str k)) {:mode k}))))

(defn max-steps
  "The model calls a turn in mode `k` allows, with the run's `opts`."
  [k opts]
  (let [n (:max-steps (mode k))]
    (if (= :run n) (:max-steps opts) n)))

(defn handoff
  "The handoff a call of `action` would be (manor.actions kind :converse
  is :converse, :ask is :react), or nil."
  [action]
  (case (a/kind action) :converse :converse :ask :react nil))

(defn offers?
  "May a turn in mode `k` offer `action`: it runs no handoff the mode
  doesn't allow?"
  [k action]
  (let [h (handoff action)]
    (or (nil? h) (contains? (:handoffs (mode k)) h))))

(defn- limit-reached
  "Why `actor` can't use `action` again this turn, or nil: its :per-turn
  uses (counted under its limit key, in the turn state's :uses) are spent."
  [by-name st action world actor]
  (let [k (a/limit-key action)
        n (a/per-turn action world actor)]
    (when (and n (>= (get-in st [:uses k] 0) n))
      (let [sharing (sort (keep #(when (= k (a/limit-key %)) (name (:name %))) (vals by-name)))]
        (str "you can use " (str/join " or " sharing) " only "
             (if (= 1 n) "once" (str n " times")) " per turn; take your turn-ending action now, and use "
             (if (next sharing) "them" "it") " again next turn")))))

(defn- use-up
  "The turn state after an accepted use of an action with a :per-turn limit."
  [st action]
  (cond-> st (:per-turn action) (update-in [:uses (a/limit-key action)] (fnil inc 0))))

(defn- query-ends-turn?
  "Did this query call of `action` end the turn (its :ends-turn?, given
  the world after it, its result and the run's events since it was
  applied, `response`'s :events)?"
  [run agent-id action args {:keys [result events]}]
  (when-let [f (:ends-turn? action)]
    (boolean (f @(:world run) agent-id args result events))))

(defn handle-call
  "Process one tool call within a turn. A turn-ending action is applied at
  once (resolve/resolve!) and ends the turn. `converse` (fn [action args])
  runs a conversation (manor.engine.talk/run-conversation!); it's needed
  only where a conversation is offered. `ask` (fn [action args]) puts an
  :ask action to the people it asks (manor.engine.ask/run-ask!). `react`
  (fn [action args result before]) has the people a query's :react names
  answer its result (manor.engine.ask/run-reactions!); without it, or
  where the mode allows no :react handoff, nobody reacts. `mode` (a key of
  `modes`, by default :turn) is the kind of turn: its :occupation-policy says what each
  accepted call does to an interrupted occupation. A query whose
  :ends-turn? says so of its result ends the turn as a final does: it is
  in the turn state's :finals, and the policy applies to it as to a
  turn-ending action. Returns the updated turn state."
  [run agent-id by-name {:keys [converse ask react] :as call-opts} st {:keys [id name arguments]}]
  (let [reply (fn [st text] (update st :replies conj {:role "tool" :tool_call_id id :content text}))
        action (get by-name name)
        {:keys [handoffs] policy :occupation-policy} (mode (:mode call-opts :turn))]
    (cond
      (:done? st) (reply st "ignored: your turn is already over")
      (nil? action) (reply st (str "error: there is no tool called " name))
      :else
      (let [{:keys [args error]} (a/decode-args action arguments)
            spent (when-not error (limit-reached by-name st action @(:world run) agent-id))]
        (cond
          error (reply st (str "error: " error))
          spent (reply st (str "rejected: " spent))
          :else
          (case (a/kind action @(:world run) agent-id args)
            :free
            (let [{:keys [rejected world]} (resolve/resolve! run agent-id action args policy)]
              (-> st
                  (update :used conj name)
                  (cond-> (not rejected) (use-up action))
                  (reply (if rejected
                           (str "rejected: " rejected)
                           (resolve/free-reply action world agent-id args)))))

            (:converse :ask)
            (let [run-it (if (= :ask (a/kind action @(:world run) agent-id args)) ask converse)
                  {:keys [rejected summary]} (run-it action args)]
              (-> st
                  (update :used conj name)
                  (cond-> (not rejected) (use-up action))
                  (reply (if rejected (str "rejected: " rejected) summary))))

            :query
            (let [{:keys [result error] :as response} (resolve/run-query! run agent-id action args policy
                                                                           (when (and react (:react action) (:react handoffs))
                                                                             (fn [result before] (react action args result before))))
                  ends? (and result (query-ends-turn? run agent-id action args response))]
              (when ends? (resolve/apply-occupation-policy! run agent-id policy :turn-ending action))
              (-> st
                  (update :used conj name)
                  (cond-> (or (not error) (:reply response)) (use-up action))
                  (reply (or (:reply response) (if error (str "error: " error) (fmt/->json result))))
                  (cond-> ends? (-> (update :finals conj {:action action :args args})
                                    (assoc :done? true)))))

            (:final :act)
            (let [{:keys [rejected] judged :reply} (resolve/resolve! run agent-id action args policy)]
              (if rejected
                (reply st (str "rejected: " rejected))
                (-> st
                    (use-up action)
                    (update :finals conj {:action action :args args})
                    (update :used conj name)
                    (reply (cond (= :act (a/kind action)) "requested; it will happen if the operator approves"
                                 judged judged
                                 :else "done"))
                    (assoc :done? true))))))))))

(defn human-calls
  "A human seat's turn or speaking turn: wait for `act!` input and handle
  each as a tool call, its reply shown as feedback, until a turn-ending
  action finishes it. `actions-fn` (fn []) gives the tools for each wait,
  described from the world as the seat knows it (manor.knowledge/world-for);
  `context` (text, or nil) heads the panel's form. Returns the turn state."
  [run agent-id actions-fn call-opts context]
  (loop [st {:finals [] :used []} feedback nil]
    (let [actions (actions-fn)
          by-name (a/by-name actions)
          p (promise)]
      (reset! (:input run) {:agent agent-id :promise p :request-id (str (random-uuid))
                           :tools (sort (keys by-name)) :tool-specs (let [world (knowledge/world-for @(:world run) agent-id)]
                                        (mapv #(a/->tool % world) actions))
                           :feedback feedback :context context})
      (run/set-status! run assoc :state :awaiting-human :awaiting agent-id)
      (let [{:keys [action args]} @p
            st' (handle-call run agent-id by-name call-opts (assoc st :replies [])
                             {:id "human" :name action :arguments args})
            fb (:content (last (:replies st')))
            st' (dissoc st' :replies)]
        (if (:done? st')
          (do (reset! (:input run) nil)
              (run/set-status! run assoc :state :running :awaiting nil :last-human-feedback fb)
              st')
          (recur st' fb))))))

(def ^:private early-reminder-at
  "Calls into a turn, with no turn-ending action yet, after which an agent is
  first reminded to take one. It is reminded again before its last call."
  2)

(defn or-list [names]
  (let [names (map #(str "`" % "`") names)]
    (if (next names)
      (str (str/join ", " (butlast names)) " or " (last names))
      (first names))))

(defn turn-reminder
  "A reminder for an agent that has made `calls-made` calls this turn without
  a turn-ending action, or nil: once `early-reminder-at` calls have passed,
  and again before the last call. `final-names` are the turn-ending actions
  it has. `extra`, if given, is added to the early reminder (a scenario's
  :early-reminder, such as accepted work not yet done)."
  ([world calls-made max-steps final-names] (turn-reminder world calls-made max-steps final-names nil))
  ([world calls-made max-steps final-names extra]
  (let [params {:actions (or-list final-names)
                :wait (if (some #{"pass"} final-names)
                        (str " " (prompts/render world "agent/reminder-pass.md" {}))
                        "")}]
    (cond
      (>= calls-made max-steps) nil
      (= calls-made (dec max-steps)) (prompts/render world "agent/reminder-last.md" params)
      (= calls-made early-reminder-at)
      (cond-> (prompts/render world "agent/reminder-early.md" params)
        (not (str/blank? extra)) (str " " extra))))))

(defn- nudge
  "The reply to a response without tool calls. One cut off by `:max-tokens`
  (usually all reasoning) is told to think briefly."
  [world response]
  (prompts/render world (if (= "length" (:finish-reason response))
                          "agent/nudge-length.md"
                          "agent/nudge-no-tool.md")
                  {}))

(defn- handle-text-as
  "A response with text and no tool call, taken as a call of `tool` with
  that text (a speaking turn's line). The engine's reply goes back as a
  user message, since the model made no tool call to answer."
  [run agent-id by-name call-opts st tool text]
  (let [st (handle-call run agent-id by-name call-opts (assoc st :replies [])
                        {:id "text" :name tool :arguments {:text text}})]
    (update st :replies (partial mapv (fn [{:keys [content] :as m}]
                                        (if (= "text" (:tool_call_id m))
                                          {:role "user" :content (str "(Your text was taken as `" tool "`.) " content)}
                                          m))))))

(defn- handle-response
  "The turn state after one model response, with :replies (the messages to
  send back). A response without tool calls is told to call one; a second
  ends the turn. With call-opts :text-as (a tool name), its text, if any,
  is taken as a call of that tool instead."
  [run agent-id by-name call-opts st response]
  (let [calls (:tool-calls response)
        text (some-> (:content response) str/trim not-empty)]
    (cond
      (seq calls) (reduce (partial handle-call run agent-id by-name call-opts) (assoc st :replies []) calls)
      (and text (:text-as call-opts)) (handle-text-as run agent-id by-name call-opts st (:text-as call-opts) text)
      (:nudged st) (assoc st :replies [] :done? true)
      :else (assoc st :nudged true
                   :replies [{:role "user" :content (nudge @(:world run) response)}]))))

(defn- add-reminder
  "Append `text` to the replies as a user message, merged into one already
  there."
  [replies text]
  (let [lst (peek replies)]
    (cond (nil? text) replies
          (= "user" (:role lst)) (conj (pop replies) (update lst :content str " " text))
          :else (conj replies {:role "user" :content text}))))

(defn run-calls
  "The model calls of one turn (or speaking turn), until it's done or
  `max-steps` calls are made. `settings` are the calls' model and settings
  (models/call-settings). `messages` start the conversation with the
  model, `actions` are its initial tools. Optional `refresh-actions` (fn [])
  supplies the next step's actions from the live world. `remind` (fn
  [turn-state calls-made next-actions]) may add a reminder after a call.
  `ctx` goes to the LLM with each call and `log` into each llm.edn entry.
  The tools' descriptions are rendered from the world as the agent knows it
  (manor.knowledge/world-for). Returns the turn state."
  [run agent-id {:keys [settings messages actions refresh-actions max-steps call-opts remind ctx log]}]
  (loop [messages messages, actions actions, step 0, st {:finals [] :used [] :nudged false}]
    (if (or (:done? st) (>= step max-steps))
      st
      (let [by-name (a/by-name actions)
            tools (let [world (knowledge/world-for @(:world run) agent-id)] (mapv #(a/->tool % world) actions))
            request (assoc settings :messages messages :tools tools)
            response (models/complete! run agent-id
                                       (assoc request :ctx (merge {:world @(:world run) :agent-id agent-id
                                                                   :step step :used (:used st)}
                                                                  ctx)))
            _ (models/record-usage! run agent-id request response)
            st' (try (handle-response run agent-id by-name call-opts st response)
                     (catch Throwable t
                       (models/record-call! run agent-id request response [] log)
                       (throw t)))
            next-actions (if (and refresh-actions (not (:done? st')))
                           (refresh-actions)
                           actions)
            replies (cond-> (:replies st')
                      (not (:done? st')) (add-reminder (remind st' (inc step) next-actions)))]
        (models/record-call! run agent-id request response replies log)
        (recur (into (models/conj-reply messages (:message response)) replies)
               next-actions (inc step) (dissoc st' :replies))))))
