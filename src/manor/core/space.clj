(ns manor.core.space
  "Locations as a graph.

  World shape:
    :space {:locations {\"square\" {:id \"square\" :name \"Village square\" :desc \"...\"}}
            :routes    {\"square\" {\"market\" {:travel 1 :open? true}}}}   ; directed edges

  Agents carry :location (nil while travelling) and, while travelling,
  :travel {:from \"square\" :to \"lisbon\" :arrives 7}.

  Moving along a route with :travel 1 is immediate (it is the agent's action
  for the round). A route with :travel n > 1 puts the agent in transit: they
  skip turns and arrive at the start of round (current + n). A route with
  :travel 0 joins places with negligible distance between them (rooms of one
  house); places joined that way form an `area`.

  Location matters for visibility: use `here` to make an event visible to
  everyone where it happens.

  People remember where they last saw each other. When two people part (one
  of them moves, sets off or is placed elsewhere), the movement reducers
  record it:
    :seen {\"ada\" {\"ben\" {:place \"hall\" :round 4 :went \"porch\"}}}
  Ada saw Ben in the hall in round 4, going to the porch (:went only for
  the one who stayed). `last-seen` reads it for views."
  (:require [manor.clock :as clock]
            [manor.core.between :as between]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; Queries

(defn enabled? [world] (boolean (seq (get-in world [:space :locations]))))

(defn location [world loc-id] (get-in world [:space :locations loc-id]))

(defn location-of [world agent-id] (:location (w/agent world agent-id)))

(defn meeting-place
  "Where people from elsewhere arrive (candidates, guests, deliveries): a
  location id the scenario keeps at [:state :meeting-place], or nil."
  [world]
  (get-in world [:state :meeting-place]))

(defn home-domain
  "The home area (Claudeworth's :house): the domain of its rooms, its
  bedrooms and the rooms built onto it. [:state :home-domain] when the world
  sets one, otherwise the meeting place's domain."
  [world]
  (or (get-in world [:state :home-domain]) (:domain (location world (meeting-place world)))))

(defn home-location?
  "Is this an existing location in the household's home area?"
  [world loc-id]
  (when-let [home (home-domain world)]
    (when-let [loc (location world loc-id)]
      (= home (:domain loc)))))

(defn in-transit? [world agent-id] (some? (:travel (w/agent world agent-id))))

(defn present
  "Ids of active agents at `loc-id`."
  [world loc-id]
  (if (nil? loc-id)
    #{}
    (set (keep #(when (= loc-id (:location %)) (:id %)) (w/active-agents world)))))

(defn here
  "Visibility for something `agent-id` does where they are: everyone present
  plus the agent. Without locations, everyone."
  [world agent-id]
  (if-let [loc (location-of world agent-id)]
    (conj (present world loc) agent-id)
    :all))

(defn together? [world a b]
  (let [la (location-of world a)]
    (and (some? la) (= la (location-of world b)))))

(defn route [world from to] (get-in world [:space :routes from to]))

(defn exits
  "Open routes out of `loc-id`: [{:to id :travel n} ...]."
  [world loc-id]
  (for [[to r] (sort-by key (get-in world [:space :routes loc-id]))
        :when (:open? r)]
    {:to to :travel (:travel r)}))

(defn- shortest
  "[total-travel locations-after-from] for the quickest route over open
  routes, or nil if unreachable."
  [world from to]
  (loop [frontier {from [0 []]} done #{}]
    (when (seq frontier)
      (let [[loc [cost p]] (apply min-key (comp first val) frontier)]
        (if (= loc to)
          [cost p]
          (recur (reduce (fn [f {nxt :to t :travel}]
                           (let [c (+ cost t)]
                             (if (or (contains? done nxt) (<= (first (get f nxt [Long/MAX_VALUE])) c))
                               f
                               (assoc f nxt [c (conj p nxt)]))))
                         (dissoc frontier loc)
                         (exits world loc))
                 (conj done loc)))))))

(defn path
  "Quickest route (by total travel) from `from` to `to` over open routes, as
  the list of locations after `from`. nil if unreachable."
  [world from to]
  (second (shortest world from to)))

(defn distance
  "Total travel (rounds) of the quickest route from `from` to `to`, or nil."
  [world from to]
  (first (shortest world from to)))

(defn next-step [world from to] (first (path world from to)))

(defn area
  "Every location reachable from `loc-id` over open :travel 0 routes,
  including itself: the rooms of one house, the shops round a green."
  [world loc-id]
  (loop [seen #{loc-id} todo [loc-id]]
    (if-let [[loc & more] (seq todo)]
      (let [nxt (for [{:keys [to travel]} (exits world loc)
                      :when (and (zero? travel) (not (seen to)))]
                  to)]
        (recur (into seen nxt) (into (vec more) nxt)))
      seen)))

(defn walk-path
  "The places walked through from `from` to `to` over open :travel 0 routes
  (those `area` follows), as the list of locations after `from` ending with
  `to`, like `path`; [] when `from` = `to`, as `path` gives. nil when `to` is
  not within walking distance (not in `from`'s area).

  `path` is not enough here: inside an area every route has travel 0, so all
  routes tie by total travel and the one it returns need not pass through the
  fewest places. This is breadth-first, so it does; among routes equally
  short it takes the one whose place ids, compared from the first, come first
  in order (exits are taken sorted by id, and the queue keeps that), so the choice
  never depends on map ordering. Pure."
  [world from to]
  (loop [paths {from []} todo (conj clojure.lang.PersistentQueue/EMPTY from)]
    (when-let [loc (peek todo)]
      (if (= loc to)
        (paths loc)
        (let [nxt (for [{nxt :to travel :travel} (exits world loc)
                        :when (and (zero? travel) (not (contains? paths nxt)))]
                    nxt)]
          (recur (reduce #(assoc %1 %2 (conj (paths loc) %2)) paths nxt)
                 (into (pop todo) nxt)))))))

(defn travel-path
  "The places travelled through from `from` to `to` over open routes, as
  the list of locations after `from` ending with `to`, like `path`: the
  quickest by total travel, then the fewest places, and among routes equal
  in both the one whose place ids, compared from the first, come first. So
  the choice never depends on map ordering, where `path` breaks ties among
  :travel 0 steps arbitrarily. [] when `from` = `to`; nil if unreachable.
  Its total travel is always `distance`'s. Pure."
  [world from to]
  (loop [frontier (sorted-set [0 0 [] from]) done #{}]
    (when-let [[cost n p loc :as entry] (first frontier)]
      (let [frontier (disj frontier entry)]
        (cond (= loc to) p
              (contains? done loc) (recur frontier done)
              :else (recur (into frontier (for [{nxt :to t :travel} (exits world loc)
                                                :when (not (contains? done nxt))]
                                            [(+ cost t) (inc n) (conj p nxt) nxt]))
                           (conj done loc)))))))

(defn journey-stage
  "How far one call of `travel` goes along `path` (what `travel-path`
  gives, from `from`): the walkable stretch (:travel 0 steps) up to the
  first timed connection, that one timed leg, and, when the leg takes at
  most one round (it arrives within the turn), the walkable stretch after
  it, as far as the end of `path` or the start of the next timed leg.
  {:path the places of the stage after `from`, in order (what a walk's
  path is to manor.judging.traversal), :before `from` and the places
  before the leg (where no time has passed), :leg {:from :to :travel} or
  nil, :end the place the stage ends at}. Pure."
  [world from path]
  (let [steps (map (fn [a b] [a b (:travel (route world a b))]) (cons from path) path)
        [before [leg & more]] (split-with #(zero? (nth % 2)) steps)
        after (when (and leg (<= (nth leg 2) 1)) (take-while #(zero? (nth % 2)) more))
        stage (vec (map second (concat before (when leg [leg]) after)))]
    {:path stage
     :before (vec (cons from (map second before)))
     :leg (when leg (zipmap [:from :to :travel] leg))
     :end (or (peek stage) from)}))

(defn rounds-to
  "The rounds a journey from `from` along `path` takes to reach `place` on
  it: the sum of each step's travel up to it."
  [world from path place]
  (let [upto (conj (vec (take-while #(not= place %) path)) place)]
    (reduce + 0 (map #(:travel (route world %1 %2) 0) (cons from upto) upto))))

(defn- person
  "Someone in a view of the people here: who they are, how to address them
  if their position says (manor.core.positions), their appearance, how they
  differ from it now (:aspects, see manor.core.items), their physical
  statuses and impediments, whether they're dead (manor.core.physical)
  and what they're doing."
  [world id]
  (let [a (w/agent world id)
        address (positions/addressed-as world id)]
    (cond-> (physical/with-status (select-keys a [:id :name :role :appearance :aspects]) a)
      address (assoc :address-as address)
      (:busy a) (assoc :doing (get-in a [:busy :activity])))))

(defn- seen-where
  "Where `agent-id` last saw each person `keep?` accepts (an id), most recent
  first: [{:id :name :place (a place name) :at (a time) :went (a place
  name, if they saw them go)}]."
  [world agent-id keep?]
  (let [loc-name #(:name (location world %) %)]
    (->> (get-in world [:seen agent-id])
         (filter (fn [[id _]] (keep? id)))
         (sort-by (fn [[id {:keys [round]}]] [(- round) (:name (w/agent world id))]))
         (mapv (fn [[id {:keys [place round went]}]]
                 (cond-> {:id id :name (:name (w/agent world id)) :place (loc-name place)
                          :at (clock/short-time world round)}
                   went (assoc :went (loc-name went))))))))

(defn last-seen
  "Where `agent-id` last saw each active person who isn't with them now, most
  recent first: [{:id :name :place (a place name) :at (a time)
  :went (a place name, if they saw them go)}]."
  [world agent-id]
  (let [with-me (present world (location-of world agent-id))]
    (seen-where world agent-id #(and (w/active? world %) (not (with-me %))))))

(defn away-acquaintances
  "Where `agent-id` last saw each person they've met who is away now (gone
  elsewhere, and able to come back), most recent first, as `last-seen` shows them."
  [world agent-id]
  (seen-where world agent-id #(= :away (:status (w/agent world %)))))

(defn view
  "The location section of an agent's observation: the place you're in
  (with its :aspects, if it has any, and under :between what lies between
  it and other places, if anything does), the exits, the people here (the
  dead among them) and where you last saw others. With a clock, times
  replace round numbers. A hidden place is marked (manor.knowledge/mark)."
  [world agent-id]
  (let [a (w/agent world agent-id)
        loc-name #(:name (location world %))]
    (cond->
      (if-let [{:keys [from to arrives]} (:travel a)]
        {:travelling {:from from :to to :to-name (loc-name to) :arrives (clock/world-label world arrives)}}
        (let [loc (:location a)
              between (between/seen-from world loc)]
          {:here (knowledge/mark world [:location loc]
                                 (cond-> (select-keys (location world loc) [:id :name :desc :aspects])
                                   (seq between) (assoc :between between)))
           :exits (mapv (fn [{:keys [to travel]}]
                          (knowledge/mark world [:location to]
                                          {:to to :name (loc-name to) :travel-minutes (clock/minutes world travel)}))
                        (exits world loc))
           :people-here (mapv #(person world %) (sort (into (disj (present world loc) agent-id)
                                                             (physical/dead-at world loc))))}))
      (seq (last-seen world agent-id)) (assoc :last-seen (last-seen world agent-id)))))

;; ---------------------------------------------------------------------------
;; Events

(defn init-events
  "Events that build the graph from a scenario's
  {:locations [{:id :name :desc}] :routes [[from to travel] or [from to travel :one-way]]
   :between [{:id :places :name :desc :aspects}]}, the last optional
  (manor.core.between)."
  [{:keys [locations routes between]}]
  (concat
   (for [l locations]
     {:type :space/location-added :data {:location l} :visible-to :operator})
   (for [[from to travel one-way] routes]
     {:type :space/route-opened :visible-to :operator
      :data {:from from :to to :travel (or travel 1) :one-way? (= one-way :one-way)}})
   (between/init-events between)))

(defn waypoint
  "Event: `id` has come as far as `place` on a journey to `destination`,
  which takes more than one call of the ruleset's travel (one timed leg a
  call). Seen by them alone, so its line reaches their later prompts and
  nobody learns where they are headed: travel/waypoint.md, or with :walk?
  (the rest is within walking distance, as after a long leg's arrival)
  travel/waypoint-walk.md."
  [world id place destination]
  {:type :travel/waypoint :actor id :visible-to #{id}
   :data (cond-> {:at place :to destination}
           (contains? (area world place) destination) (assoc :walk? true))})

(defmethod narrate/describe :travel/waypoint [{:keys [data]} names]
  (narrate/render names (if (:walk? data) "travel/waypoint-walk.md" "travel/waypoint.md")
                  {:place (narrate/place names (:at data)) :destination (narrate/place names (:to data))}))

(defn bound
  "Event: `id`, in transit, is bound for `destination` beyond where their
  journey's leg arrives, so `arrivals` gives them a `waypoint` there.
  For the engine only (:system): nobody reads it."
  [id destination]
  {:type :travel/bound :actor id :visible-to :system :data {:to destination}})

(defmethod w/apply-event :travel/bound [world {:keys [actor data]}]
  (cond-> world
    (get-in world [:agents actor :travel]) (assoc-in [:agents actor :travel :bound] (:to data))))

(defn arrivals
  "Arrival events for travellers due by the current round: the living, and
  the dead carried on a journey (:taken?, manor.core.custody); after the
  arrival of someone bound further (`bound`), their `waypoint`."
  [world]
  (mapcat (fn [a]
            (let [{:keys [from to arrives bound]} (:travel a)]
              (when (and arrives (<= arrives (:round world)))
                (cond-> [{:type :agent/arrived :actor (:id a) :data {:from from :to to}
                          :visible-to (conj (present world to) (:id a))}]
                  (and bound (not= bound to)) (conj (waypoint world (:id a) to bound))))))
          (filter #(or (= :active (:status %)) (and (= :dead (:status %)) (:taken? %))) (w/agents-in-order world))))

(defmethod w/apply-event :space/location-added [world {:keys [data]}]
  (let [l (:location data)]
    (assoc-in world [:space :locations (:id l)] l)))

(defmethod w/apply-event :space/route-opened [world {{:keys [from to travel one-way?]} :data}]
  (cond-> (assoc-in world [:space :routes from to] {:travel travel :open? true})
    (not one-way?) (assoc-in [:space :routes to from] {:travel travel :open? true})))

(defmethod w/apply-event :space/route-closed [world {{:keys [from to one-way?]} :data}]
  (let [close (fn [wd a b] (if (route wd a b) (assoc-in wd [:space :routes a b :open?] false) wd))]
    (cond-> (close world from to)
      (not one-way?) (close to from))))

(defn- parted
  "The world after `mover` leaves `from` for `to` (nil if unseen): each
  person there remembers seeing them go there, and they remember each person
  they left, if they could see them (manor.core.physical/sees?). Call
  it before the move is applied."
  [world mover from to]
  (reduce (fn [world p]
            (cond-> world
              (physical/sees? world p)
              (assoc-in [:seen p mover] (cond-> {:place from :round (:round world)} to (assoc :went to)))
              (physical/sees? world mover)
              (assoc-in [:seen mover p] {:place from :round (:round world)})))
          world
          (disj (present world from) mover)))

(defmethod w/apply-event :agent/moved [world {:keys [actor data]}]
  (-> (parted world actor (:from data) (:to data))
      (assoc-in [:agents actor :location] (:to data))))

(defmethod w/apply-event :agent/placed [world {:keys [data]}]
  (-> (parted world (:id data) (location-of world (:id data)) nil)
      (update-in [:agents (:id data)] #(-> % (assoc :location (:to data)) (dissoc :travel)))))

(defmethod w/apply-event :agent/departed [world {:keys [actor data]}]
  (-> (parted world actor (:from data) (:to data))
      (update-in [:agents actor] assoc :location nil :travel (select-keys data [:from :to :arrives]))))

(defmethod w/apply-event :agent/arrived [world {:keys [actor data]}]
  (update-in world [:agents actor] #(-> % (assoc :location (:to data)) (dissoc :travel))))

(doseq [t [:agent/moved :agent/placed :agent/departed :agent/arrived]]
  (defmethod w/perceived-by t [_] :sight)
  (defmethod knowledge/subjects t [{:keys [data]}]
    (knowledge/typed :location (concat [(:from data) (:to data)] (:via data)))))

(doseq [t [:space/route-opened :space/route-closed]]
  (defmethod knowledge/subjects t [{:keys [data]}] (knowledge/typed :location [(:from data) (:to data)])))

(defmethod knowledge/subjects :space/location-added [{:keys [data]}]
  (knowledge/typed :location [(get-in data [:location :id])]))

(defmethod knowledge/subjects :travel/waypoint [{:keys [data]}]
  (knowledge/typed :location [(:at data) (:to data)]))

;; ---------------------------------------------------------------------------
;; Hidden places (manor.knowledge)

(defn- item-ids-at
  "The ids of the items lying at `loc-id` and everything inside them at any
  depth. Read from the world's :items map: manor.core.items requires this
  namespace."
  [world loc-id]
  (let [all (vals (:items world))]
    (loop [ids (set (keep #(when (= loc-id (:place %)) (:id %)) all))]
      (let [more (into ids (keep #(when (contains? ids (:in %)) (:id %)) all))]
        (if (= more ids) ids (recur more))))))

(defn- without-routes
  "Routes without any to or from `loc-id`."
  [routes loc-id]
  (into {} (map (fn [[from tos]] [from (dissoc tos loc-id)])) (dissoc routes loc-id)))

(defn- without-sightings
  "A :seen table without sightings at `loc-id`, and with no :went naming it."
  [seen loc-id]
  (into {} (map (fn [[viewer by-id]]
                  [viewer (into {} (keep (fn [[id s]]
                                           (when (not= loc-id (:place s))
                                             [id (cond-> s (= loc-id (:went s)) (dissoc :went))])))
                                by-id)]))
        seen))

(defmethod knowledge/conceal :location [world [_ loc-id :as subject]]
  ;; The place, its routes, the records between it and others (recorded as
  ;; [:between id], so a line naming one reads a neutral phrase), and the
  ;; items lying in it with their contents. The people in it stay, at no place.
  (if-not (location world loc-id)
    world
    (let [item-ids (item-ids-at world loc-id)]
      (-> (reduce #(knowledge/concealed %1 [:item %2]) world (sort item-ids))
          (update-in [:space :locations] dissoc loc-id)
          (update-in [:space :routes] without-routes loc-id)
          (cond-> (get-in world [:space :between])
            (update-in [:space :between] #(into {} (remove (fn [[_ rec]] (some #{loc-id} (:places rec)))) %)))
          (as-> w (reduce #(knowledge/concealed %1 [:between (:id %2)]) w (between/at world loc-id)))
          (cond-> (seq item-ids) (update :items #(apply dissoc % item-ids)))
          (update :agents #(into {} (map (fn [[id a]] [id (cond-> a (= loc-id (:location a)) (dissoc :location))])) %))
          (cond-> (:seen world) (update :seen without-sightings loc-id))
          (knowledge/concealed subject)))))

(defmethod knowledge/witnesses :location [world [_ loc-id]]
  (present world loc-id))

(defn- neighbours
  "The ids of the places a route joins to `loc-id`, either way."
  [world loc-id]
  (into (set (keys (get-in world [:space :routes loc-id])))
        (keep (fn [[from tos]] (when (contains? tos loc-id) from)))
        (get-in world [:space :routes])))

(defmethod knowledge/describe-subject :location [world [_ loc-id]]
  (when-let [loc (location world loc-id)]
    (let [joined (sort (map #(:name (location world %) %) (neighbours world loc-id)))]
      (cond-> {:kind "hidden place" :name (:name loc loc-id)}
        (:desc loc) (assoc :desc (:desc loc))
        (seq joined) (assoc :connected_to (vec joined))))))

(defmethod knowledge/local-to? :location [world place-id [_ loc-id]]
  (or (= loc-id place-id) (contains? (neighbours world loc-id) place-id)))

;; ---------------------------------------------------------------------------
;; Actions

(defn- endpoints-visibility [world from to]
  (let [v (into (present world from) (present world to))]
    (if (seq v) v :operator)))

(defn actions []
  [{:name :move
    :doc (prompts/doc "docs/space/move.md")
    :args [:map [:to :string]]
    :available? (fn [world actor] (some? (location-of world actor)))
    :valid? (fn [world actor {:keys [to]}]
              (let [from (location-of world actor)
                    r (route world from to)]
                (cond (= to from) "you are already there"
                      (nil? (location world to)) (str "there is no location " to)
                      (nil? r) (str "there is no route from here to " to)
                      (not (:open? r)) (str "the route to " to " is closed")
                      :else (physical/movement-reason world actor (:travel r)))))
    :effect (fn [world actor {:keys [to]}]
              (let [from (location-of world actor)
                    travel (:travel (route world from to))]
                (if (<= travel 1)
                  [{:type :agent/moved :data {:from from :to to}
                    :visible-to (into (here world actor) (present world to))}]
                  [{:type :agent/departed :data {:from from :to to :arrives (+ (:round world) travel)}
                    :visible-to (here world actor)}])))}])

;; ---------------------------------------------------------------------------
;; Changing the map (the operator's, between rounds)

(defn add-location-problem
  "Why a place {:id :name :desc?} can't be added, or nil."
  [world {:keys [id name]}]
  (cond (not (enabled? world)) "this world has no map"
        (not (and (string? id) (re-matches #"^[a-z0-9-]+$" id))) "a place id is lower-case letters, digits and hyphens"
        (not (and (string? name) (seq name))) "a place needs a name"
        (or (location world id) (between/id? world id)) (str id " already exists")))

(defn location-added
  "Event: the place {:id :name :desc?} is added to the map, seen by nobody."
  [{:keys [id name desc]}]
  {:type :space/location-added :data {:location {:id id :name name :desc (or desc "")}} :visible-to :operator})

(defn route-problem
  "Why a route between `from` and `to` can't be opened, or nil."
  [world {:keys [from to]}]
  (cond (not (enabled? world)) "this world has no map"
        (nil? (location world from)) (str "there is no location " from)
        (nil? (location world to)) (str "there is no location " to)
        (= from to) "a route needs two different locations"))

(defn route-opened
  "Event: a route from `from` to `to` opens (both ways unless :one-way),
  taking `travel` rounds (default: the route's present time, or 1). Seen by
  those at either end."
  [world {:keys [from to travel one-way]}]
  {:type :space/route-opened :visible-to (endpoints-visibility world from to)
   :data {:from from :to to :one-way? (boolean one-way)
          :travel (or travel (:travel (route world from to)) 1)}})

(defn close-route-problem
  "Why the route from `from` to `to` can't be closed, or nil."
  [world {:keys [from to]}]
  (when-not (route world from to) (str "there is no route from " from " to " to)))

(defn route-closed
  "Event: the route from `from` to `to` closes (both ways unless :one-way).
  Seen by those at either end."
  [world {:keys [from to one-way]}]
  {:type :space/route-closed :visible-to (endpoints-visibility world from to)
   :data {:from from :to to :one-way? (boolean one-way)}})
