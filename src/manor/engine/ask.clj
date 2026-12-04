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
  reply is made (a walk stopped by someone, docs/archived/traversal-design.md). An
  asking with a :turn lets one of its answers open a turn of the asked
  person's own within it: their ordinary tools, their occupation set
  aside as an interruption would."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.engine.judges :as judges]
            [manor.engine.models :as models]
            [manor.engine.prompt :as prompt]
            [manor.engine.resolve :as resolve]
            [manor.engine.run :as run]
            [manor.engine.turn :as turn]
            [manor.core.occupation :as occupation]
            [manor.core.positions :as positions]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.world :as w]))

(def ^:private max-steps "Model calls for one answer, retries included." 3)

(defn- own-tools
  "`asked`'s ordinary tools on the live world as they know it, as a turn of
  their own would have them, without what runs other people's calls within
  it (a conversation, an :ask action)."
  [run asked]
  (let [world (knowledge/world-for @(:world run) asked)]
    (->> (a/available (a/for-role (:actions run) (:role (w/agent world asked)) (positions/capabilities world asked))
                      world asked)
         (remove #(#{:converse :ask} (a/kind %))))))

(defn- tools-now
  "The tools `asked` has at this point of answering `asking`, begun when
  the run had `start` events: its :actions and `note`; or, once its :turn
  has begun (:begun?, of the events since), the :turn's own :actions and
  their ordinary tools. One of each name, the asking's first."
  [run {asked :of :keys [actions turn]} start]
  (let [begun? (and turn ((:begun? turn) (subvec @(:events run) start)))
        tools (if begun?
                (concat (:actions turn) (own-tools run asked))
                (cond-> (vec actions) (run/action-named run :note) (conj (run/action-named run :note))))]
    (vec (vals (reduce (fn [m action] (if (contains? m (:name action)) m (assoc m (:name action) action)))
                       (array-map) tools)))))

(defn- answers
  "The turn state of `asked`'s answer to `asking`, put by `asker`'s
  `action`: a human's from the panel, a model's from a short request. An
  asking with a :turn is answered as a turn of the asked person's own is,
  with the run's step and query limits, but an occupation set aside stays
  set aside through free actions and queries (speaking, looking): only the
  turn-ending action decides it, ending it unless it is carry-on or leaves
  the occupation be."
  [run asker action {asked :of :keys [closing mock turn] :as asking}]
  (let [world @(:world run)
        start (count @(:events run))
        tools #(tools-now run asking start)
        opts (:opts run)
        call-opts {:commit (fn [action args] (resolve/resolve! run asked action args (not turn)))
                   :max-finals 1 :max-queries (if turn (:max-queries opts) 0)
                   ;; free actions and queries never end an occupation here; in a
                   ;; :turn a turn-ending action does (`commit`), as on their own turn
                   :keep-occupation? true}]
    (if (= :human (:controller (w/agent world asked)))
      (turn/human-calls run asked tools call-opts closing)
      (turn/run-calls run asked
                      {:settings (models/call-settings opts (w/agent world asked))
                       :messages (prompt/asked-messages (:scenario run) world @(:events run) asked opts closing)
                       :actions (tools)
                       :refresh-actions tools
                       :max-steps (if turn (:max-steps opts) max-steps)
                       :call-opts call-opts
                       :remind (constantly nil)
                       :ctx {:role (:role (w/agent world asked))
                             :asked {:by asker :action (:name action) :mock mock}}
                       :log {:asked {:by asker :action (name (:name action))}}}))))

(defn- resume-left-off!
  "Someone whose answer was a :turn of their own and ended with their
  occupation set aside and nothing done goes back to it, as after a
  forfeited turn."
  [run {asked :of :keys [turn]}]
  (when (and turn (:interrupted-by (w/busy @(:world run) asked)))
    (run/emit! run [(occupation/resume @(:world run) asked)])))

(defn- answer!
  "Have the person `asking` names answer it. With no answer (none given in
  the calls allowed, the run's cost limit reached, or a failed call, which
  also asks the run to pause) its :unanswered events are recorded."
  [run asker action {asked :of :keys [unanswered] :as asking}]
  (run/set-status! run update :acting conj asked)
  (try
    (when (or (run/cost-reached? run)
              (empty? (:finals (answers run asker action asking))))
      (run/emit! run unanswered)
      (resume-left-off! run asking))
    (catch Throwable t
      (run/emit! run (conj (vec unanswered)
                           {:type :run/pause-requested :visible-to :system
                            :data {:reason (str "error during " asked "'s answer to " asker "'s "
                                                (name (:name action)) ": " (ex-message t))}}))
      (resume-left-off! run asking))
    (finally
      (run/set-status! run update :acting disj asked))))

(defn- seen-since
  "The lines of what `viewer` saw after the first `n` events, named as
  they know the world (manor.knowledge/world-for)."
  [run viewer n]
  (let [names (narrate/names (knowledge/world-for @(:world run) viewer))]
    (->> (subvec @(:events run) n)
         (filter #(w/visible-to? % viewer))
         (remove #(or (= :llm/usage (:type %)) (= :system (:visible-to %)) (= viewer (:actor %))))
         (map #(narrate/describe % names)))))

(defn run-ask!
  "Carry out `actor`'s :ask `action`: its effect (the asking), then each
  answer in turn. Returns {:rejected reason} or {:summary text}, the tool
  reply: what the asker saw of the answers. With `keep-occupation?` (a line
  in a conversation) the asker's interrupted occupation goes on. Words
  heard in the asking are checked for a hidden thing disclosed
  (judges/check-events-knowledge!) before anyone answers; each answer's as
  it is applied."
  ([run actor action args] (run-ask! run actor action args false))
  ([run actor action args keep-occupation?]
   (if-let [reason (a/check action @(:world run) actor args)]
     {:rejected reason}
     (let [_ (when-not keep-occupation? (resolve/stop-interrupted! run actor action))
           [askings asked] (locking (:world run)
                             (let [world @(:world run)
                                   before (count @(:events run))]
                               (if-let [reason (a/check action world actor args)]
                                 [{:rejected reason}]
                                 (let [askings ((:ask action) world actor args)]
                                   (run/emit! run (a/effect-events action world actor args))
                                   [askings (subvec @(:events run) before)]))))]
       (if (:rejected askings)
         askings
         (let [_ (judges/check-events-knowledge! run actor asked)
               before (count @(:events run))]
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
