(ns manor.features.works.away
  "Works done away (docs/archived/works-away-design.md, manor.features.works):
  leaving with them, and their return settled by the return judge."
  (:require [manor.clock :as clock]
            [manor.core.arrivals :as arrivals]
            [manor.core.items :as items]
            [manor.knowledge :as knowledge]
            [manor.core.positions :as positions]
            [manor.core.purchases :as purchases]
            [manor.core.space :as space]
            [manor.features.works.record :refer [away? days-text ordered with-worker?]]
            [manor.features.works.orders :refer [entry-removed]]
            [manor.features.works.execution :refer [earliest-return has-target? outcome-events worker-fitness]]
            [manor.narrate :as n]
            [manor.rng :as rng]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; Leaving with a work done away (docs/archived/works-away-design.md 5.2)

(defn going-works
  "The accepted works done away that go with `id` if they leave now: an
  alter whose thing they have in their custody (`has-target?`), and a
  fabricate."
  [world id]
  (filter #(and (= id (:worker %)) (away? %) (= :accepted (:status %))
                (or (= :fabricate (:kind %)) (has-target? world %)))
          (ordered world)))

(defn leave-reason
  "Why `actor`, not dismissed, can't take leave with `args` while works
  done away would go with them, or nil: they need a return time, at least
  the longest such work's `away-days` from now."
  [world actor args]
  (when-let [wo (last (sort-by :away-days (going-works world actor)))]
    (let [at (arrivals/return-at args)]
      (when (or (nil? at) (.isBefore at (earliest-return world wo)))
        (str (:id wo) " needs " (days-text (:away-days wo)) " away: give a return-date and return-time on or after "
             (clock/when-label world (earliest-return world wo)))))))

(defn away-events
  "The events taking `actor`'s going works away as they leave with a return
  time `at`: :works/away for each, due back at `at`, and the cancelling
  of each one's calendar entry. Before the leaving, so they're still here
  to be seen going."
  [world actor at]
  (let [here (space/here world actor)]
    (vec (mapcat (fn [wo]
                   (into [{:type :works/away :actor actor
                           :visible-to (into (if (set? here) here #{actor}) (remove nil? [(:planner wo) (:orderer wo)]))
                           :data {:id (:id wo) :kind (:kind wo) :worker actor :target (:target wo)
                                  :target-name (some->> (:target wo) (items/item world) :name)
                                  :due (clock/round-of (:clock world) at) :due-label (clock/when-label world at)}}]
                         (entry-removed world (:id wo))))
                 (going-works world actor)))))

(defn leaving-take-leave
  "Visits' `take-leave`, as works done away go with their worker: refused
  without a late enough return time; with one, :works/away first. Someone
  dismissed, or leaving with no return time allowed, takes no work away."
  [spec]
  (-> spec
      (update :valid? (fn [valid?]
                        (fn [world actor args]
                          (or (valid? world actor args)
                              (when-not (positions/dismissed? world actor) (leave-reason world actor args))))))
      (update :effect (fn [effect]
                        (fn [world actor args]
                          (let [at (arrivals/return-at args)
                                before (when (and at (not (positions/dismissed? world actor)))
                                         (away-events world actor at))]
                            (into (vec before) (effect world actor args))))))))

(defmethod knowledge/subjects :works/away [{:keys [data]}] (knowledge/typed :item [(:target data)]))

(defmethod w/apply-event :works/away [world {:keys [data]}]
  (-> world
      (update-in [:state :work-orders (:id data)] assoc :status :away :due (:due data) :due-label (:due-label data)
                 :left (:round world))
      (purchases/work-away (:id data) (:due data))))

(defmethod n/describe :works/away [{:keys [data]} names]
  (let [{:keys [id kind worker target-name due-label]} data]
    (str (n/who names worker) " takes work " id " away"
         (if (= :alter kind) (str ", with the " target-name ",") ", to make it at their own place,")
         " due back about " due-label ".")))

;; ---------------------------------------------------------------------------
;; The return (docs/archived/works-away-design.md 5.2, 6.2): an away work settles when
;; its worker is back on the map, judged once by the return judge

(defn returning-works
  "The :away works whose workers are back on the map (active again: their
  return visit, or any other, has brought them to the meeting place),
  oldest first. They settle now, whatever the due round."
  [world]
  (filter #(and (= :away (:status %)) (w/active? world (:worker %))) (ordered world)))

(defn return-luck
  "The luck of work `id`'s return, 1 to 100, the same for its request and its record."
  [world id]
  (inc (rng/roll world [:works/return id] 100)))

(defn- days-away
  "Days since work `wo` went away, to a tenth of a day."
  [world wo]
  (let [rounds (- (:round world) (:left wo (:round world)))]
    (/ (Math/round (* 10.0 (/ rounds (double (clock/rounds-per-day (:clock world)))))) 10.0)))

(defn return-input
  "What the return judge sees of away work `wo`: the plan (kind, summary,
  who, the planned item, for an alter the thing as it was), the worker
  (name, trade or position, persona), the days planned and spent away, and
  the luck."
  [world {:keys [id kind summary who item target worker away-days] :as wo}]
  (let [a (w/agent world worker)
        it (some->> target (items/item world))]
    (cond-> {:kind (name kind) :summary summary :who who
             :worker (cond-> {:name (:name a worker) :is (worker-fitness world worker)}
                       (:persona a) (assoc :nature (:persona a)))
             :away-days away-days
             :luck (return-luck world id)
             :days-away (days-away world wo)}
      item (assoc (if (= :alter kind) :as-planned :planned-thing) (select-keys item [:name :desc :aspects]))
      it (assoc :thing-before (select-keys it [:name :desc :aspects])))))

(defn return-compose
  "The works system's :compose: the return judge's checked verdict for each
  returning work, by id, ({:outcome kw :item?}), or nil for a failed call.
  nil, calling nothing, when no work is returning."
  [world {:keys [adjudicate]}]
  (when-let [wos (seq (returning-works world))]
    (into {} (for [wo wos]
               [(:id wo) (try (adjudicate :works/return {:input (return-input world wo)})
                              (catch Exception _ nil))]))))

(defn- return-place
  "Where away work `wo`'s thing is left: the meeting place it comes back to;
  an alter's thing no longer in its worker's hands stays where it lies."
  [world {:keys [kind target worker back-at]}]
  (let [it (some->> target (items/item world))]
    (if (and (= :alter kind) it (not (with-worker? world target worker)))
      (or (items/place-of world it) back-at)
      back-at)))

(defn return-events
  "The events settling returning work `wo` from the return judge's
  `verdict` (nil counts as as-planned), through `outcome-events`, at the
  place its thing is left, with the luck recorded."
  [world wo verdict]
  (mapv #(assoc-in % [:data :luck] (return-luck world (:id wo)))
        (outcome-events world {:place (return-place world wo)} wo verdict)))

(defn return-tick
  "The works system's :tick: each returning work settles from its verdict
  in what compose made, oldest first, each on the world the earlier ones
  left (so a fabricate's new thing gets a fresh id)."
  [world {:keys [result]}]
  (second (reduce (fn [[world evs] wo]
                    (let [new (return-events world wo (get result (:id wo)))]
                      [(reduce w/apply-event world new) (into evs new)]))
                  [world []] (returning-works world))))

(def return-system
  "The works system: away works settle as their workers come back. After
  visits' tick, so it sees this round's arrivals."
  {:name :works/returns :compose return-compose :tick return-tick})
