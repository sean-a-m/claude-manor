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
            [manor.core.positions :as positions]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.world :as w]))

(defn- own-tools
  "`asked`'s ordinary tools on the live world as they know it, as a turn of
  their own would have them, without what runs other people's calls within
  it (a conversation, an :ask action): the handoffs a :reaction-turn
  doesn't allow (manor.engine.turn/modes)."
  [run asked]
  (let [world (knowledge/world-for @(:world run) asked)]
    (->> (a/available (a/for-role (:actions run) (:role (w/agent world asked)) (positions/capabilities world asked))
                      world asked)
         (filter #(turn/offers? :reaction-turn %)))))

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

(defn- answer-mode
  "The turn mode `asking` is answered in (manor.engine.turn/modes): an
  :answer, or with a :turn a :reaction-turn from its first call, so the
  answer has the run's step limit and its turn-ending action decides an
  occupation set aside, as on the asked person's own turn."
  [{:keys [turn]}]
  (if turn :reaction-turn :answer))

(defn- answers
  "The turn state of `asked`'s answer to `asking`, put by `asker`'s
  `action`: a human's from the panel, a model's from a short request, in
  the asking's mode (`answer-mode`)."
  [run asker action {asked :of :keys [closing mock] :as asking}]
  (let [world @(:world run)
        start (count @(:events run))
        tools #(tools-now run asking start)
        opts (:opts run)
        mode (answer-mode asking)
        call-opts {:mode mode}]
    (if (= :human (:controller (w/agent world asked)))
      (turn/human-calls run asked tools call-opts closing)
      (turn/run-calls run asked
                      {:settings (models/call-settings opts (w/agent world asked))
                       :messages (prompt/asked-messages (:scenario run) world @(:events run) asked opts closing)
                       :actions (tools)
                       :refresh-actions tools
                       :max-steps (turn/max-steps mode opts)
                       :call-opts call-opts
                       :remind (constantly nil)
                       :ctx {:role (:role (w/agent world asked))
                             :asked {:by asker :action (:name action) :mock mock}}
                       :log {:asked {:by asker :action (name (:name action))}}}))))

(defn- resume-left-off!
  "Someone who gave no answer is treated as forfeiting it: under a
  :reaction-turn's policy an occupation set aside resumes; an :answer's
  leaves it be."
  [run {asked :of :as asking}]
  (resolve/apply-occupation-policy! run asked (:occupation-policy (turn/mode (answer-mode asking))) :forfeit nil))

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
  reply: what the asker saw of the answers. `policy` (default
  :end-on-action) is the asker's turn's occupation policy (a line in a
  conversation: :preserve, so their interrupted occupation goes on). The
  post-commit observers see the asking (judges/flush-observers!) before
  anyone answers, and what the answers left at the end."
  ([run actor action args] (run-ask! run actor action args :end-on-action))
  ([run actor action args policy]
   (if-let [reason (a/check action @(:world run) actor args)]
     {:rejected reason}
     (let [_ (resolve/apply-occupation-policy! run actor policy :action action)
           world @(:world run)
           askings ((:ask action) world actor args)
           _ (run/emit! run (a/effect-events action world actor args))
           _ (judges/flush-observers! run actor)
           before (count @(:events run))]
       (doseq [asking askings] (answer! run actor action asking))
       (judges/flush-observers! run actor)
       {:summary (or (not-empty (str/join "\n" (seen-since run actor before)))
                     "You can't tell what answer you were given.")}))))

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
