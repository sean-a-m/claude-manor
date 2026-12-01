(ns manor.engine.ask
  "Putting an :ask action to the people it asks (manor.actions): within the
  asker's turn, or their line in a conversation, each person asked answers
  at once in a short model call of their own, with only the answer tools
  the action gives them. The asker's tool reply is what they then saw. It
  uses nobody's turn and touches nobody's occupation.

  The engine knows nothing of what is asked: the action's :effect is the
  asking, and its :ask gives, for each person asked, their tools, the
  closing of their request, the events if they give no answer, and the
  mock's answer (custody's `ask-along` is the one so far).

  A query's :react (manor.actions) names people the same way, after its
  result is applied: `run-reactions!` has them answer before the query's
  reply is made (a walk stopped by someone, docs/traversal-design.md)."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.engine.models :as models]
            [manor.engine.prompt :as prompt]
            [manor.engine.resolve :as resolve]
            [manor.engine.run :as run]
            [manor.engine.turn :as turn]
            [manor.narrate :as narrate]
            [manor.world :as w]))

(def ^:private max-steps "Model calls for one answer, retries included." 3)

(defn- answers
  "The turn state of `asked`'s answer to `asking`, put by `asker`'s
  `action`: a human's from the panel, a model's from a short request."
  [run asker action {asked :of :keys [actions closing mock]}]
  (let [world @(:world run)
        actions (cond-> (vec actions)
                  (run/action-named run :note) (conj (run/action-named run :note)))
        call-opts {:commit (fn [action args] (resolve/resolve! run asked action args true))
                   :max-finals 1 :max-queries 0 :keep-occupation? true}]
    (if (= :human (:controller (w/agent world asked)))
      (turn/human-calls run asked (constantly actions) call-opts closing)
      (turn/run-calls run asked
                      {:settings (models/call-settings (:opts run) (w/agent world asked))
                       :messages (prompt/asked-messages (:scenario run) world @(:events run) asked (:opts run) closing)
                       :actions actions
                       :max-steps max-steps
                       :call-opts call-opts
                       :remind (constantly nil)
                       :ctx {:role (:role (w/agent world asked))
                             :asked {:by asker :action (:name action) :mock mock}}
                       :log {:asked {:by asker :action (name (:name action))}}}))))

(defn- answer!
  "Have the person `asking` names answer it. With no answer (none given in
  `max-steps` calls, the run's cost limit reached, or a failed call, which
  also asks the run to pause) its :unanswered events are recorded."
  [run asker action {asked :of :keys [unanswered] :as asking}]
  (run/set-status! run update :acting conj asked)
  (try
    (when (or (run/cost-reached? run)
              (empty? (:finals (answers run asker action asking))))
      (run/emit! run unanswered))
    (catch Throwable t
      (run/emit! run (conj (vec unanswered)
                           {:type :run/pause-requested :visible-to :system
                            :data {:reason (str "error during " asked "'s answer to " asker "'s "
                                                (name (:name action)) ": " (ex-message t))}})))
    (finally
      (run/set-status! run update :acting disj asked))))

(defn- seen-since
  "The lines of what `viewer` saw after the first `n` events."
  [run viewer n]
  (let [names (narrate/names @(:world run))]
    (->> (subvec @(:events run) n)
         (filter #(w/visible-to? % viewer))
         (remove #(or (= :llm/usage (:type %)) (= :system (:visible-to %)) (= viewer (:actor %))))
         (map #(narrate/describe % names)))))

(defn run-ask!
  "Carry out `actor`'s :ask `action`: its effect (the asking), then each
  answer in turn. Returns {:rejected reason} or {:summary text}, the tool
  reply: what the asker saw of the answers. With `keep-occupation?` (a line
  in a conversation) the asker's interrupted occupation goes on."
  ([run actor action args] (run-ask! run actor action args false))
  ([run actor action args keep-occupation?]
   (if-let [reason (a/check action @(:world run) actor args)]
     {:rejected reason}
     (let [_ (when-not keep-occupation? (resolve/stop-interrupted! run actor action))
           askings (locking (:world run)
                     (let [world @(:world run)]
                       (if-let [reason (a/check action world actor args)]
                         {:rejected reason}
                         (let [askings ((:ask action) world actor args)]
                           (run/emit! run (a/effect-events action world actor args))
                           askings))))]
       (if (:rejected askings)
         askings
         (let [before (count @(:events run))]
           (doseq [asking askings] (answer! run actor action asking))
           {:summary (or (not-empty (str/join "\n" (seen-since run actor before)))
                         "You can't tell what answer you were given.")}))))))

(defn run-reactions!
  "Have the people `actor`'s query `action` names react to its `result`,
  whose events start after the run's first `before`: the action's :react
  gives the askings for the events so far, each is answered as an :ask
  action's are, and it is asked again about the events the answers made,
  until it names nobody. So an answer that carries the action further (a
  walker let pass, stopped again further on) is reacted to in turn."
  [run actor action args result before]
  (loop [from before]
    (let [events @(:events run)]
      (when-let [askings (seq ((:react action) @(:world run) actor args result (subvec events from)))]
        (doseq [asking askings] (answer! run actor action asking))
        (recur (count events))))))
