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
  would show of it (the place, its opening hours, who is there and what they
  are doing or carrying, and the things there), so they needn't `look`.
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

(defn- stands-at
  "Where `actor`, walking from `here` along `path`, stands when `stopper`
  stops them (docs/traversal-design.md, 3.5): where they are, when stopped
  in the place they are leaving; in the stopper's place, when stopped in a
  place passed through; and in the place before the destination, when kept
  out of it (`here` when the destination is next door)."
  [here path {:keys [place meets]}]
  (case meets
    :leaving here
    :passing place
    :entering (or (last (butlast path)) here)))

(defn- stopped-events
  "`actor`'s walk to `to`, stopped by `stopper` (traversal/decided): they
  and their party go only as far as `stands-at` says, with no move at all
  when that is where they are, and a :traversal/stopped records it, seen by
  everyone where they stand then and in the stopper's place."
  [world actor to path {:keys [stopper probability]}]
  (let [here (space/location-of world actor)
        place (stands-at here path stopper)
        moves (when (not= place here) (walk-events world actor place path))
        movers (keep #(when (= :agent/moved (:type %)) (:actor %)) moves)
        seen-by (-> (into (space/present world place) (cons actor movers))
                    (into (space/present world (:place stopper))))]
    (conj (vec moves)
          (traversal/stopped actor {:by (:id stopper) :place place :by-at (:place stopper) :to to
                                    :activity (:activity stopper) :probability probability}
                             seen-by))))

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
  and whoever stopped them is still in their place?"
  [world actor to {:keys [from path stopper]}]
  (and (= from (space/location-of world actor))
       (= path (space/walk-path world from to))
       (or (nil? stopper) (contains? (space/present world (:place stopper)) (:id stopper)))))

(defn- moved?
  "Did `actor` move in `events`?"
  [actor events]
  (some #(and (= :agent/moved (:type %)) (= actor (:actor %))) events))

(defn- stopped-reply
  "The reply to a stopped walk (`event`, its :traversal/stopped), whether
  the walker moved or not: the stopped line first, plainly
  (traversal/stopped-line: where, by whom, and what they are doing), then
  on the next line the `arrival` view of the place the walker now stands
  in, as JSON. One string, so the line can't be missed among the view's
  fields and the reply never says they arrived."
  [world actor event]
  (str (traversal/stopped-line world event) "\n" (fmt/->json (arrival world actor))))

(def ^:private changed-on-the-way
  "things changed while you set off, and you haven't gone; walk again")

(def walk
  "`walk` anywhere in the current area, free. A walk that meets someone
  who might stop the walker (traversal/asks?: in the place left, a place
  passed through or the destination) is a query instead (:kind-for): the
  decision model is asked once, and the walk ends where the first
  candidate that stops the walker leaves them (`stopped-events`), or at
  the destination. Such a query doesn't count towards :max-queries
  (:query-limit? false): walk has its own :per-turn. The call is made
  outside the world's lock, so its :on-result checks the walk again on the
  world as it is then (`still-so?`), and makes no move if it no longer
  holds."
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
           :on-result (fn [world actor {:keys [to] :as args} result]
                        (when (and (ok? world actor args) (still-so? world actor to result))
                          (if (:stopper result)
                            (stopped-events world actor to (:path result) result)
                            (walk-events world actor to (:path result)))))
           :reply (fn
                    ([world actor _] (arrival world actor))
                    ([world actor args {:keys [events]}]
                     ;; a stop comes first: a walker stopped where they are makes no move
                     (let [stopped (first (filter #(and (= :traversal/stopped (:type %)) (= actor (:actor %))) events))]
                       (cond stopped (stopped-reply world actor stopped)
                             (moved? actor events) (arrival world actor)
                             :else (str "rejected: " (or (a/check base world actor args) changed-on-the-way)))))))))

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

