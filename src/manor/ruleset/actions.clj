(ns manor.ruleset.actions
  "The ruleset's own actions: `walk` (free) anywhere in the current area,
  `call` to everyone within walking distance, `travel` (a turn) to another
  area, `sleep` in a bedroom, and `rouse` someone asleep or busy; and `pass`,
  noticed only by the people present. Docs and reasons describe mechanics,
  or look names up in the world: nothing here should become false if the
  map changes."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.clock :as clock]
            [manor.core.between :as between]
            [manor.core.custody :as custody]
            [manor.core.items.views :as item-views]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.format :as fmt]
            [manor.judging.traversal :as traversal]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.ruleset.places :as places]
            [manor.world :as w]))

(def max-sleep-hours 12)
(def max-call 300)
(def max-calls 5)

(defn arrival
  "What `walk` replies about the place `id` has walked into: what their view
  would show of it (the place, what lies between it and other places, its
  opening hours, who is there and what they are doing or carrying, and the
  things there), so they needn't `look`.
  Someone who can't see gets only the place's name and :cant-see
  (manor.core.physical/view-by-sight)."
  [world id]
  (let [here (space/location-of world id)
        hours (:hours (space/location world here))
        loc (:location (physical/view-by-sight world id (-> {:location (space/view world id)}
                                                            (item-views/add-to-view world id)
                                                            (custody/add-to-people-here world id))))]
    (cond-> (select-keys loc [:here :people-here :cant-see])
      hours (update :here merge {:open (str/join "-" hours) :open-now? (clock/open-now? world hours)}))))

(defn- hearers
  "Everyone within walking distance of `id`'s place, and `id`."
  [world id]
  (conj (set (mapcat #(space/present world %) (space/area world (space/location-of world id)))) id))

(defn- answers-calls?
  "Would a call stop `id` to answer: are they busy but awake, and not yet interrupted?"
  [world id]
  (let [busy (w/busy world id)]
    (and busy (not= "asleep" (:activity busy)) (not (:hibernating? busy)) (not (:interrupted-by busy)))))

(defn- call-events
  "The call, heard by everyone within walking distance; and if it names
  someone who hears it and is busy but awake, their interruption. With the
  caller's speech impeded, it's a muffled cry heard only in the room
  (manor.core.physical/spoken)."
  [world actor {:keys [text to]}]
  (let [heard-by (if (physical/impeded? world actor :speech) (space/here world actor) (hearers world actor))]
    (cond-> (physical/spoken world actor :call
                             {:type :agent/called :data (cond-> {:text text :at (space/location-of world actor)} to (assoc :to to))
                              :visible-to heard-by})
      (and to (heard-by to) (physical/can? world to :hearing) (answers-calls? world to)) (conj (occupation/interrupt world to actor)))))

(defmethod w/perceived-by :agent/called [_] :hearing)

(defmethod narrate/describe :agent/called [{:keys [actor data]} names]
  (str (narrate/who names actor) " calls" (when-let [to (:to data)] (str " for " (narrate/who names to)))
       " from the " (str/lower-case (narrate/place names (:at data))) ": \"" (:text data) "\"" (narrate/muffled data)))

(defn- destination
  "Where `travel` to `to` goes: the place itself, or for an area name the
  nearest place of that area. nil if neither."
  [world actor to]
  (cond (space/location world to) to
        (contains? (places/area-names world) to) (first (places/way-in world (space/location-of world actor) to))))

(defn- walk-reason
  "Why `actor` can't walk to `to`, or nil."
  [world actor {:keys [to]}]
  (let [here (space/location-of world actor)]
    (cond (nil? (space/location world to))
          (str to " is not a place. Use a place id: " (places/examples (places/walkable world here))
               (when (and (contains? (places/area-names world) to) (not= to (places/area-of world here)))
                 (str "; to go to the " to ", use travel")))
          (= to here) (str "you are already in " (places/loc-name world to))
          (not (contains? (space/area world here) to))
          (str (places/loc-name world to) " is not within walking distance of here; use travel")
          :else (physical/movement-reason world actor 0))))

(defn- walk-events
  "`actor` walking from where they are to `place` along `path` (what
  space/walk-path gives, from here): the :agent/moved, seen by the people
  in both places, with the party going along (custody/along). :via, the
  places passed through before `place` (docs/traversal-design.md), is
  recorded only: nobody there sees the move (3.9). Omitted when `place` is
  next door. The party's moves copy this :data, so they carry it too."
  [world actor place path]
  (let [here (space/location-of world actor)
        via (take-while #(not= place %) path)]
    (custody/along world actor 0
                   [{:type :agent/moved :data (cond-> {:from here :to place} (seq via) (assoc :via (vec via)))
                     :visible-to (into (space/here world actor) (space/present world place))}])))

(defn- stopped-events
  "`actor`'s walk to `to`, stopped by `stopper` (traversal/decided): they
  and their party go as far as the stopper's :place and stand there, no
  move at all when it is the place they are leaving. For a person that is
  where they are, always (docs/traversal-design.md, 3.5), so the two are
  together; for a record of what lies between, the place before it
  (docs/between-design.md, 6.2). A :traversal/stopped records it, seen by
  everyone there then."
  [world actor to path {:keys [stopper probability]}]
  (let [here (space/location-of world actor)
        place (:place stopper)
        moves (when (not= place here) (walk-events world actor place path))
        movers (keep #(when (= :agent/moved (:type %)) (:actor %)) moves)
        seen-by (into (space/present world place) (cons actor movers))]
    (conj (vec moves)
          (if (:between stopper)
            (traversal/stopped-by-between actor (assoc stopper :to to :probability probability) seen-by)
            (traversal/stopped actor {:by (:id stopper) :place place :to to
                                      :activity (:activity stopper) :probability probability}
                               seen-by)))))

(defn- still-on-the-way?
  "Is `stopper` (a candidate, traversal/candidates) still on a walk from
  `here` along `path` and able to stop it: a person still in their place
  on it, or a record still between two places that follow each other on
  it?"
  [world here path stopper]
  (if-let [id (:between stopper)]
    (some (fn [[a b]] (and (= [a b] [(:place stopper) (:beyond stopper)])
                           (some #(= id (:id %)) (between/of world a b))))
          (partition 2 1 (cons here path)))
    (and (some #{(:place stopper)} path)
         (contains? (space/present world (:place stopper)) (:id stopper)))))

(defn- ask-on-the-way
  "walk's :query-fn: ask the decision model about the candidates the walk
  meets (manor.judging.traversal: in the place left, the places passed
  through and the destination), from the world as it is now. The result
  says where the walker set off from and what was decided; with no
  candidate left, nothing is asked. The run's events go in for what the
  walker and each candidate lately saw."
  [world actor {:keys [to]} {:keys [decide events]}]
  (let [here (space/location-of world actor)]
    (if-let [{:keys [state questions question-of] :as asked} (traversal/ask world (events) actor to)]
      (assoc (traversal/decided asked (decide "decision/traversal" state questions
                                              {:walker actor :to to :question-of question-of}))
             :from here)
      {:from here :path (space/walk-path world here to)})))

(defn- still-so?
  "Is what was decided about `actor`'s walk to `to` still so in `world`,
  after the call: they are where they set off from, the way is the same,
  and whoever stopped them is still in their place (a record is still
  there)?"
  [world actor to {:keys [from path stopper]}]
  (and (= from (space/location-of world actor))
       (= path (space/walk-path world from to))
       (or (nil? stopper)
           (if (:between stopper)
             (still-on-the-way? world from path stopper)
             (contains? (space/present world (:place stopper)) (:id stopper))))))

(defn- moved?
  "Did `actor` move in `events`?"
  [actor events]
  (some #(and (= :agent/moved (:type %)) (= actor (:actor %))) events))

(defn- stop-of
  "`actor`'s latest :traversal/stopped among `events`, or nil."
  [actor events]
  (last (filter #(and (= :traversal/stopped (:type %)) (= actor (:actor %))) events)))

(defn- stopped-reply
  "The reply to a walk stopped at least once (`events`, everything since it
  set off, the reactions included), whether the walker moved or not: each
  stop as the stopped line (traversal/stopped-line: where, by whom, and
  what they are doing, or by what lies between and how it is) and, in order with them, what the walker saw others
  do since (what the one who stopped them said, that they were let pass);
  then on the next line the `arrival` view of the place the walker now
  stands in, as JSON. One string, so the lines can't be missed among the
  view's fields. Moves are left out (the view says where everyone is), and
  so is the stopper's activity being set aside, which is recorded as the
  walker interrupting them."
  [world actor events]
  (let [names (narrate/names world)
        line (fn [event]
               (cond (and (= :traversal/stopped (:type event)) (= actor (:actor event)))
                     (traversal/stopped-line world event)
                     (and (w/visible-to? event actor) (not= actor (:actor event))
                          (not (#{:llm/usage :agent/moved :agent/interrupted} (:type event))) (not= :system (:visible-to event)))
                     (narrate/describe event names)))]
    (str (str/join "\n" (keep line events)) "\n" (fmt/->json (arrival world actor)))))

(defn- onward
  "Events: `walker`, let pass where they were stopped, goes on to `to`: as
  far as the first of `later` (the stoppers further on, traversal/stoppers)
  still on the way (`still-on-the-way?`: a person in their place, a record
  between two of its places), or else all the way. Nothing when they are
  there already or can no longer walk there."
  [world walker to later]
  (let [here (space/location-of world walker)]
    (when (and (not= here to) (nil? (walk-reason world walker {:to to})))
      (let [path (space/walk-path world here to)
            next-stopper (first (filter #(still-on-the-way? world here path %) later))]
        (mapv #(cond-> % (not (contains? % :actor)) (assoc :actor walker))
              (if next-stopper
                (stopped-events world walker to path {:stopper next-stopper :probability (:probability next-stopper)})
                (walk-events world walker to path)))))))

(defn- reaction-actions
  "The tools `stopper` answers with, `walker` having come to them on the
  way to `to`, as {:let-pass :stop-them :pass}, the first two with a few
  words in `text` if the stopper can speak. `let-pass` ends the answer: the walker goes on
  (`onward`) and the stopper carries on with what they were doing, also
  after `stop-them` if nothing they did since ended it. `stop-them` is
  free: the walker stays, and the stopper's activity is set aside as an
  interruption sets it aside: free actions leave it so, `carry-on` goes
  back to it, and any other turn-ending action ends it (`spend-time` to
  take up something else; `pass`, here narrated as stopping the walker)."
  [world stopper walker to later]
  (let [args (if (physical/can? world stopper :speech)
               [:map [:text {:optional true} [:string {:max 1500}]]]
               [:map])
        params {:walker (:name (w/agent world walker))}
        here? (fn [world actor _]
                (when-not (space/together? world actor walker) (str (:walker params) " is no longer here")))]
    {:let-pass
     {:name :let-pass :kind :final :hint (prompts/doc "docs/hints/answer.md")
      :leaves-occupation? true
      :doc (prompts/doc "docs/traversal/let-pass.md" params)
      :args args
      :valid? here?
      :effect (fn [world actor {:keys [text]}]
                (-> (vec (custody/said world actor text))
                    (conj (traversal/let-pass world actor walker (space/location-of world actor)))
                    (into (when (:interrupted-by (w/busy world actor)) [(occupation/resume world actor)]))
                    (into (onward world walker to later))))}
     :stop-them
     {:name :stop-them :kind :free :per-turn 1
      :leaves-occupation? true
      :doc (prompts/doc "docs/traversal/stop-them.md" params)
      :args args
      :valid? here?
      :effect (fn [world actor {:keys [text]}]
                (-> (vec (custody/said world actor text))
                    (conj (traversal/kept world actor walker (space/location-of world actor)))
                    (into (when (occupation/engaged? world actor) [(occupation/interrupt world actor walker)]))))
      :reply (fn [world actor _]
               (traversal/kept-reply world walker (:activity (w/busy world actor))))}
     ;; in place of the ordinary pass, whose narration ("waits") says nothing of the walker
     :pass
     {:name :pass :kind :final
      :doc (prompts/doc "docs/traversal/pass.md" params)
      :effect (fn [world actor _] [(traversal/held world actor walker (space/location-of world actor))])}}))

(defn- mock-reaction
  "The mock's answer of someone a walker came to: keep them, then go back
  to what they were doing."
  [{:keys [used]}]
  (if (some #{"stop-them"} used) {:tool :carry-on} {:tool :stop-them}))

(defn- reaction
  "walk's :react: whoever last stopped `actor` among `events` answers at
  once, within the walker's turn (docs/traversal-design.md, section 12):
  `let-pass`, or `stop-them` and then a turn of their own (an asking's
  :turn, manor.actions) with their ordinary tools and `let-pass` still.
  With no answer the walker stays stopped. Asked again after each answer,
  so a walker let pass and stopped further on is answered for there too.
  Nobody answers for a stop by a record of what lies between (a plain
  stop, docs/between-design.md, phase 3)."
  [world actor {:keys [to]} {:keys [stoppers]} events]
  (when-let [{{:keys [by]} :data :as event} (stop-of actor events)]
    (let [[stopper & later] (drop-while #(not= by (:id %)) stoppers)]
      (when (and by stopper (space/together? world by actor))
        (let [{:keys [let-pass stop-them pass]} (reaction-actions world by actor to later)]
          [{:of by
            :actions [let-pass stop-them]
            :turn {:begun? (fn [events] (some #(and (= :traversal/kept (:type %)) (= by (:actor %))) events))
                   :actions [let-pass pass]}
            :closing (traversal/reaction-closing world event (:meets stopper) (physical/can? world by :speech))
            :unanswered []
            :mock mock-reaction}])))))

(def ^:private changed-on-the-way
  "things changed while you set off, and you haven't gone; walk again")

(def walk
  "`walk` anywhere in the current area, free. A walk that meets someone
  who might stop the walker (traversal/asks?: in the place left, a place
  passed through or the destination), or a record of what lies between
  two places on its way, is a query instead (:kind-for): the decision
  model is asked once, and the walk ends where the first candidate that
  stops the walker leaves them (`stopped-events`), or at the destination. Such a query doesn't count towards :max-queries
  (:query-limit? false): walk has its own :per-turn. The call is made
  outside the world's lock, so its :on-result checks the walk again on the
  world as it is then (`still-so?`), and makes no move if it no longer
  holds. Whoever stops the walker then answers at once whether they let
  them pass (:react, `reaction`)."
  (let [base (custody/refusing-taken
              {:name :walk
               :kind :free
               :query-limit? false
               :doc (prompts/doc "docs/walk.md")
               :args [:map [:to :string]]
               :per-turn physical/walks-per-turn
               :valid? walk-reason
               :effect (fn [world actor {:keys [to]}]
                         (walk-events world actor to (space/walk-path world (space/location-of world actor) to)))
               :query-fn ask-on-the-way})
        ok? (fn [world actor args] (nil? (a/check base world actor args)))]
    (assoc base
           ;; an invalid walk stays free, so it's refused as one, with no call
           :kind-for (fn [world actor {:keys [to] :as args}]
                       (if (and (ok? world actor args) (traversal/asks? world actor to)) :query :free))
           :react reaction
           :on-result (fn [world actor {:keys [to] :as args} result]
                        (when (and (ok? world actor args) (still-so? world actor to result))
                          (if (:stopper result)
                            (stopped-events world actor to (:path result) result)
                            (walk-events world actor to (:path result)))))
           :reply (fn
                    ([world actor _] (arrival world actor))
                    ([world actor args {:keys [events]}]
                     ;; a stop comes first: a walker stopped where they are makes no move
                     (cond (stop-of actor events) (stopped-reply world actor events)
                             (moved? actor events) (arrival world actor)
                           :else (str "rejected: " (or (a/check base world actor args) changed-on-the-way))))))))

(def actions
  [;; overrides the built-in, which everyone sees: here only people present notice
   {:name :pass
    :doc (prompts/doc "docs/pass.md")
    :effect (fn [world actor _] [{:type :agent/passed :visible-to (space/here world actor)}])}

   walk

   {:name :call
    :kind :free :per-turn max-calls
    :doc (prompts/doc "docs/call.md" {:max-call max-call})
    :args [:map [:text [:string {:min 1 :max max-call}]] [:to {:optional true} :string]]
    :available? (fn [world actor] (physical/can? world actor :speech))
    :valid? (fn [world actor {:keys [to]}]
              (or (physical/speech-reason world actor)
                  (cond (nil? (space/location-of world actor)) "you can't call out while travelling"
                        (= to actor) "you can't call for yourself"
                        (and to (not (some #(= to (:id %)) (w/active-agents world)))) (str "no one has the id " to))))
    :effect call-events}

   (custody/refusing-taken
   {:name :travel
    :kind :final
    :doc (prompts/doc "docs/travel.md")
    :args [:map [:to :string]]
    :valid? (fn [world actor {:keys [to]}]
              (let [here (space/location-of world actor)
                    dest (destination world actor to)]
                (cond (and (nil? (space/location world to)) (= to (places/area-of world here)))
                      (str "you are already in the " to "; use walk to go to a particular place, e.g. "
                           (places/examples (places/walkable world here)))
                      (nil? dest)
                      (str to " is not a place. Use a place id: "
                           (places/examples (remove (space/area world here) (keys (get-in world [:space :locations]))))
                           ", or an area name: " (str/join ", " (places/area-names world)))
                      (= dest here) (str "you are already in " (places/loc-name world dest))
                      (contains? (space/area world here) dest)
                      (str (places/loc-name world dest) " is close by; use walk, which doesn't use up your turn")
                      (nil? (space/distance world here dest)) (str "there is no way to " (places/loc-name world dest) " from here")
                      :else (physical/movement-reason world actor 1))))
    :effect (fn [world actor {:keys [to]}]
              (let [here (space/location-of world actor)
                    dest (destination world actor to)
                    d (space/distance world here dest)]
                (custody/along world actor d
                               (if (<= d 1)
                                 [{:type :agent/moved :data {:from here :to dest}
                                   :visible-to (into (space/here world actor) (space/present world dest))}]
                                 [{:type :agent/departed :data {:from here :to dest :arrives (+ (:round world) d)}
                                   :visible-to (space/here world actor)}]))))})

   {:name :sleep
    :doc (prompts/doc "docs/sleep.md" {:max-sleep-hours max-sleep-hours})
    :args [:map [:until :string]]
    :valid? (fn [world actor {:keys [until]}]
              (let [round (:round world)
                    bed (places/bedroom-of world actor)
                    here (space/location-of world actor)
                    lodgings (places/lodgings world)]
                (cond (not (or (= :bedroom (:kind (space/location world here)))
                               (and bed (= bed here))
                               (some #{here} lodgings)))
                      (str "go to a bedroom first"
                           (when bed (str "; yours is " (places/loc-name world bed) " (" bed ")"))
                           (when (seq lodgings)
                             (str "; anyone without a bed of their own may sleep at " (places/named world lodgings))))
                      (not (clock/hh-mm? until)) "until must be a time of day like \"07:00\""
                      (> (- (clock/round-at (:clock world) round until) round) (clock/rounds world (* max-sleep-hours 60)))
                      (str until " is more than " max-sleep-hours " hours away; sleep until an earlier time"))))
    :effect (fn [world actor {:keys [until]}]
              [(occupation/occupy world actor "asleep" (clock/round-at (:clock world) (:round world) until) {:asleep? true})])}

   {:name :rouse
    :kind :free
    :doc (prompts/doc "docs/rouse.md")
    :args [:map [:who :string]]
    :valid? (fn [world actor {:keys [who]}]
              (cond (not (space/together? world actor who)) (str who " is not here")
                    (w/dead? world who) (str (:name (w/agent world who)) " is dead")
                    (physical/unconscious? world who)
                    (str (:name (w/agent world who)) " is unconscious: rousing won't bring them round")
                    (not (w/busy world who)) (str (:name (w/agent world who)) " is not asleep or busy")
                    (:interrupted-by (w/busy world who)) (str (:name (w/agent world who)) " has already been interrupted")))
    :effect (fn [world actor {:keys [who]}] [(occupation/interrupt world who actor)])}])

