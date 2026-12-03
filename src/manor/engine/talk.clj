(ns manor.engine.talk
  "Running a conversation (manor.core.conversation has its rules): the speaking
  turns, each a short model call by the speaker, the relations update
  (manor.engine.judges), and the summary the initiator gets back as the reply
  to `converse`."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.engine.ask :as ask]
            [manor.engine.judges :as judges]
            [manor.engine.models :as models]
            [manor.engine.resolve :as resolve]
            [manor.engine.run :as run]
            [manor.engine.turn :as turn]
            [manor.core.conversation :as conversation]
            [manor.core.items :as items]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.engine.prompt :as prompt]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(defn- once-per-line
  "A query tool on a line is used at most once there, unless it has a
  stricter limit of its own."
  [action]
  (cond-> action (and (= :query (a/kind action)) (nil? (:per-turn action))) (assoc :per-turn 1)))

(defn- extra-speaking-actions
  "Scenario tools for this line: only available free, query and ask
  actions, never replacements for the conversation's tools or note; each
  query at most once."
  [scenario world speaker conv]
  (let [extras (->> ((:speaking-actions scenario (constantly [])) world speaker conv)
                    (filter #(#{:free :query :ask} (a/kind %)))
                    (remove #(#{:reply :stay-silent :leave :end-conversation :note :give} (:name %))))]
    (mapv once-per-line (a/available extras world speaker))))

(defn- give-on-a-line
  "The run's `give` for a line in `conv`, in every world with items, when
  `speaker` carries something: handing a thing to someone in the
  conversation as it's agreed. Nil otherwise."
  [run world speaker {:keys [members]}]
  (when-let [give (run/action-named run :give)]
    (when (seq (items/held-by world speaker))
      (update give :valid?
              (fn [valid?]
                (fn [world actor args]
                  (or (when-not (some #{(:to args)} members)
                        "give on your line only to someone in this conversation")
                      (valid? world actor args))))))))

(defn- open-on-a-line
  "The run's `open` for a line, when `speaker` carries a container or one can
  be seen where they are: looking inside a box or a drawer while talking, to
  find something asked for. Nil otherwise."
  [run world speaker]
  (when-let [open (run/action-named run :open)]
    (let [here (space/location-of world speaker)
          things (concat (items/held-by world speaker) (when here (items/visible-at world here)))]
      (when (some :container things) open))))

(defn- read-on-a-line
  "The run's `read` for a line, when `speaker` could read something here
  (its :available?): a letter just handed over is read while talking.
  Nil otherwise. `write` is never offered on a line."
  [run world speaker]
  (when-let [read (run/action-named run :read)]
    (when ((:available? read (constantly true)) world speaker) read)))

(defn- may-query?
  "Is `action` free with some arguments and a query with others (a move
  with an `amount`, manor.judging.portion)?"
  [action]
  (boolean (and (:kind-for action) (not= :query (a/kind action))
                (or (:adjudicate action) (:query-fn action)))))

(defn- line-queries
  "How many queries a line with the tools `extra-actions` may make: as many
  as each query tool offered may be used there (its :per-turn, one unless
  it allows more, as `plan-work` does), and one for each tool that may be a
  query with some arguments, whatever its :per-turn (`dispatch`'s 4): one
  query per such tool."
  [extra-actions world speaker]
  (->> extra-actions
       (keep #(cond (= :query (a/kind %)) (or (a/per-turn % world speaker) 1)
                    (may-query? %) 1))
       (reduce + 0)))

(defn- speaking-turn-steps
  "Three calls for a line and retries; one more for each query it may make,
  one more when it may `open` something first, and one more when it may
  ask something of someone (an :ask action) first."
  [queries open? ask?]
  (cond-> (+ 3 queries) open? inc ask? inc))

(defn- speaking-reminder
  "The reminder before a speaking turn's last call."
  [world max-steps st calls-made actions]
  (when (and (empty? (:finals st)) (= calls-made (dec max-steps)))
    (prompts/render world "agent/reminder-speaking-last.md"
                    {:actions (turn/or-list (map (comp name :name) (filter a/ends-turn? actions)))})))

(defn- during
  "The events of conversation `id` after it started, up to its end."
  [run id]
  (->> @(:events run)
       (drop-while #(not (and (= :conversation/started (:type %))
                              (= id (get-in % [:data :conversation])))))
       rest
       (take-while #(not (and (= :conversation/ended (:type %))
                              (= id (get-in % [:data :conversation])))))))

(defn- heard
  "The events of conversation `id` so far that `viewer` saw."
  [run id viewer]
  (->> (during run id)
       (filter #(w/visible-to? % viewer))
       (remove #(or (= :llm/usage (:type %)) (= :system (:visible-to %))))))

(defn- human-context
  "The heading of a human speaker's form: whose conversation, which line,
  and what they've heard of it so far."
  [run conv speaker {:keys [pass final? in]}]
  (let [world (knowledge/world-for @(:world run) speaker)
        names (narrate/names world)
        others (remove #{speaker} in)]
    (str "Your " (if final? "last word" (str "line (pass " pass " of " conversation/passes ")"))
         " in the conversation with " (str/join ", " (map #(narrate/who names %) others))
         ". So far:\n" (str/join "\n" (map #(narrate/describe % names) (heard run (:id conv) speaker))))))

(defn- speaking-turn!
  "One member's turn to speak in conversation `conv`. `turn` is {:pass
  :final? :in} (see manor.engine.prompt/conversation-messages). Returns :spoke,
  :silent, :left or :ended, or :failed if the call failed (the run is then
  asked to pause). A member who takes no action is silent; an initiator who
  takes none ends it. Nobody's occupation is touched. The tools offered
  are chosen by what the speaker knows of the world
  (manor.knowledge/world-for)."
  [run conv speaker turn]
  (let [{:keys [scenario opts]} run
        world @(:world run)
        known (knowledge/world-for world speaker)
        give (give-on-a-line run known speaker conv)
        open (open-on-a-line run known speaker)
        read (read-on-a-line run known speaker)
        extra-actions (cond-> (extra-speaking-actions scenario known speaker conv)
                        open (conj open)
                        give (conj give)
                        read (conj read))
        queries (line-queries extra-actions known speaker)
        max-steps (speaking-turn-steps queries (some? open) (boolean (some #(= :ask (a/kind %)) extra-actions)))
        actions (into (cond-> (conversation/speaking-actions known conv speaker)
                        (run/action-named run :note) (conj (run/action-named run :note)))
                      extra-actions)
        initiator? (= speaker (:initiator conv))]
    (run/set-status! run update :acting conj speaker)
    (try
      (let [call-opts {:commit (fn [action args] (resolve/resolve! run speaker action args true))
                       :ask (fn [action args] (ask/run-ask! run speaker action args true))
                       :max-finals 1 :max-queries queries :keep-occupation? true}
            st (if (= :human (:controller (w/agent world speaker)))
                 (turn/human-calls run speaker (constantly actions) call-opts
                                   (human-context run conv speaker turn))
                 (turn/run-calls run speaker
                                 {:settings (models/call-settings opts (w/agent world speaker))
                                  :messages (prompt/conversation-messages scenario world @(:events run) speaker opts conv
                                                                          (assoc turn :extra-actions extra-actions))
                                  :actions actions
                                  :max-steps max-steps
                                  ;; models often write the line as plain text, not as a reply
                                  :call-opts (assoc call-opts :text-as (when (physical/can? world speaker :speech) "reply"))
                                  :remind (partial speaking-reminder world max-steps)
                                  :ctx {:role (:role (w/agent world speaker))
                                        :conversation (assoc (select-keys conv [:id :initiator :members])
                                                             :pass (:pass turn) :final? (boolean (:final? turn)))}
                                  :log {:conversation {:id (:id conv) :pass (if (:final? turn) :last-word (:pass turn))}}}))
            outcome (conversation/outcome (some-> (first (:finals st)) :action :name name))]
        (cond
          (and initiator? (= :silent outcome)) :ended
          (and (= :silent outcome) (empty? (:finals st)))
          (do (run/emit! run [(conversation/silent @(:world run) speaker conv)]) :silent)
          :else outcome))
      (catch Throwable t
        (run/emit! run [{:type :run/pause-requested :visible-to :system
                         :data {:reason (str "error during " speaker "'s line in " (:id conv) ": " (ex-message t))}}])
        :failed)
      (finally
        (run/set-status! run update :acting disj speaker)))))

(defn- converse!
  "Run the speaking turns of `conv` after the initiator's opening line, and
  return how it ended (a key of manor.core.conversation/endings): up to
  `conversation/passes` passes, the initiator first (who opened pass 1
  already), then the initiator's last word. It ends early when the
  initiator ends it, when everyone else has left, when nobody else speaks
  in a pass, at the cost limit, or when a call fails."
  [run {:keys [initiator members] :as conv}]
  (loop [pass 1, queue (vec (rest members)), in members, answered? false]
    (cond
      (run/cost-reached? run) :cost-limit
      (empty? queue)
      (cond (not answered?) :silence
            (< pass conversation/passes) (recur (inc pass) in in false)
            :else (case (speaking-turn! run conv initiator {:pass pass :final? true :in in})
                    :failed :error
                    :ended :ended
                    :finished))
      :else
      (let [speaker (first queue)
            outcome (speaking-turn! run conv speaker {:pass pass :in in})
            in' (if (= :left outcome) (vec (remove #{speaker} in)) in)]
        (case outcome
          :failed :error
          :ended :ended
          (if (= [initiator] in')
            :everyone-left
            (recur pass (subvec queue 1) in' (or answered? (and (not= speaker initiator) (= :spoke outcome))))))))))

(defn- judge!
  "From `conv`'s lines: with relations in the scenario, update
  interpersonal relations; then whether they disclosed a hidden thing to
  someone who heard them (judges/check-conversation-knowledge!). A failure
  changes nothing. Not when it was cut short (`ending` :cost-limit or
  :error) or the run's cost limit is reached. Runs before the initiator's
  summary, so their next step and everyone's later turns see the result."
  [run conv ending]
  (when (and (not (#{:cost-limit :error} ending))
             (not (run/cost-reached? run)))
    (let [events (during run (:id conv))]
      (when (get-in run [:scenario :relations])
        (judges/update-conversation-relations! run @(:world run) conv events))
      (judges/check-conversation-knowledge! run conv events))))

(defn- conversation-summary
  "The initiator's tool reply: visible events during the conversation and
  its ending, named as they know the world (manor.knowledge/world-for)."
  [run {:keys [id initiator]} ending]
  (let [names (narrate/names (knowledge/world-for @(:world run) initiator))
        lines (heard run id initiator)]
    (str "The conversation is over: " (conversation/endings ending) ".\n"
         (str/join "\n" (map #(narrate/describe % names) lines))
         "\nCarry on with your turn.")))

(defn- start-conversation!
  "Draw the members in and say the opening line. Keep the last event id
  before the exchange, the boundary in each speaker's visible window."
  [run actor with text]
  (locking (:world run)
    (let [world @(:world run)
          conv {:id (conversation/new-id world) :prior-event (:seq world) :initiator actor
                :members (conversation/members world actor with)}]
      (run/emit! run [(conversation/started world actor conv)])
      (run/emit! run (conversation/line-events @(:world run) actor conv text))
      conv)))

(defn run-conversation!
  "Start and run a conversation for `actor`'s `converse` call. Returns
  {:rejected reason} or {:summary text}, the tool reply."
  [run actor action {:keys [with text] :as args}]
  (let [world @(:world run)]
    (if-let [reason (a/check action world actor args)]
      {:rejected reason}
      (let [_ (resolve/stop-interrupted! run actor action)
            conv (start-conversation! run actor with text)
            ending (converse! run conv)]
        (run/emit! run [(conversation/ended @(:world run) conv ending)])
        (judge! run conv ending)
        {:summary (conversation-summary run conv ending)}))))
