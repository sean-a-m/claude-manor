(ns manor.features.works.record
  "The works record (manor.features.works): work orders in [:state :work-orders],
  who knows of them and where they're done, and the :works/planned event."
  (:require [clojure.string :as str]
            [manor.core.items :as items]
            [manor.knowledge :as knowledge]
            [manor.money :as money]
            [manor.core.space :as space]
            [manor.narrate :as n]
            [manor.world :as w]))

;; Plans not yet given to anyone, per planner (decision 11).
(def max-open-plans 3)
(def kinds #{"install" "fabricate" "alter" "remove"})

(defn work-orders
  "Every work record, by id."
  [world]
  (get-in world [:state :work-orders] {}))
(defn work-order [world id] (get-in world [:state :work-orders id]))

(defn ordered [world] (sort-by :n (vals (work-orders world))))

(defn open-plans
  "`actor`'s plans that haven't yet been given to anyone."
  [world actor]
  (filter #(and (= actor (:planner %)) (= :planned (:status %))) (ordered world)))

(defn next-n [world] (inc (get-in world [:state :work-order-count] 0)))

;; :away is for works done away (docs/archived/works-away-design.md 5.2).
(def open-statuses #{:planned :offered :accepted :away :finishing})

(defn away?
  "Is work `wo` done away, at its worker's own place off the map?"
  [wo]
  (boolean (:away? wo)))

(defn days-text [n] (if (= 1 n) "a day" (str n " days")))

(declare work-place)

(defn- home-work?
  "Is work `wo` done in the home: its place (see `work-place`) a home
  location?"
  [world wo]
  (boolean (some->> (or (work-place world wo) (:place wo)) (space/home-location? world))))

(defn public?
  "Can `actor` see work `wo` without being one of its people: it's open
  (not yet done, failed or cancelled), it's in the home, and so are they.
  Open works are public so nobody plans the same work twice; settled ones
  stay with the people involved."
  [world actor wo]
  (and (contains? open-statuses (:status wo))
       (home-work? world wo)
       (some->> (space/location-of world actor) (space/home-location? world))))

(defn knows?
  "Does `actor` know of work `wo`: one of its people, or able to see it as
  an open work of the home?"
  [world actor wo]
  (boolean (and wo (or (contains? (:known-to wo) actor) (public? world actor wo)))))

(defn open-work-on
  "The open work on the thing `target`, or nil: one at a time per thing."
  [world target]
  (first (filter #(and (some? target) (= target (:target %)) (contains? open-statuses (:status %))) (ordered world))))

(defn place-alter?
  "Is work `wo` an alter with no target: work on its place itself (its
  doors, walls, floors, roof, windows)?"
  [{:keys [kind target]}]
  (and (= :alter kind) (nil? target)))

(defn open-place-alter
  "The open alter of place `place` itself, or nil: one at a time per place,
  apart from the works on the things in it."
  [world place]
  (first (filter #(and (place-alter? %) (= place (:place %)) (contains? open-statuses (:status %))) (ordered world))))

;; ---------------------------------------------------------------------------
;; The record

(defmethod knowledge/subjects :works/planned [{:keys [data]}]
  (concat (knowledge/typed :location [(:place data)]) (knowledge/typed :item [(:target data)])))

(defmethod w/apply-event :works/planned [world {:keys [data]}]
  (-> world
      (assoc-in [:state :work-orders (:id data)] data)
      (assoc-in [:state :work-order-count] (:n data))))

(defn show-money
  "`n` in the setting's money, or as a plain number without one."
  [names n]
  (if-let [m (get names [:money])] (money/display m n) (str n)))

(defn- materials-text
  "The plan's money, in the setting's money: its materials and labour and
  the estimate they make, or for household work (no labour in the
  estimate) the materials alone."
  [names {:keys [estimate materials]}]
  (let [show #(show-money names %)
        labour (- estimate materials)]
    (cond (zero? estimate) "Materials: none; no labour charged (household work): it costs nothing."
          (zero? labour) (str "Materials " (show materials) "; no labour charged (household work).")
          :else (str "Materials " (if (zero? materials) "none" (show materials)) ", labour " (show labour)
                     ": estimate " (show estimate) "."))))

(defn price-split
  "A price split into materials and labour, for the worker to see what
  they'd get: \"£9: materials £2, labour £7 to you\" (`to-whom` is \"you\"
  or the worker's name). Just the price when it has no materials, or no
  labour."
  [names price materials to-whom]
  (let [show #(show-money names %)]
    (if (or (zero? materials) (= price materials))
      (show price)
      (str (show price) ": materials " (show materials) ", labour " (show (- price materials)) " to " to-whom))))

(defn targeted-install?
  "Is work `wo` an install of an existing thing (its target), brought to
  the work's place and fitted there?"
  [{:keys [kind target]}]
  (boolean (and (= :install kind) target)))

(defn as-now
  "Work `wo` as its thing stands now, for `where-text` in a view: the
  target's current name, and for a targeted install `:from`, where it lies
  now (if it still lies somewhere)."
  [world wo]
  (let [it (some->> (:target wo) (items/item world))
        at (when (and it (targeted-install? wo)) (items/place-of world it))]
    (cond-> wo
      it (assoc :target-name (:name it))
      at (assoc :from at))))

(defn where-text
  "Where the work is done, so a plan made for the wrong place shows it: an
  install or a fabricate in the work's place (a targeted install
  bringing its thing from `from`, where it lies); an alter on its thing
  where it stands; a removal takes it from there. The thing is named by `:target-name`, its name when
  planned, or else as it's named now."
  [{:keys [kind place target target-name from away-days back-at] :as wo} names]
  (let [at #(str "the " (n/place names %) " (" % ")")
        thing (str "the " (or target-name (get names [:item target] target)))
        back (if back-at (at back-at) "the house")]
    (case (if (away? wo) [kind :away] kind)
      [:alter :away] (str "Done away: " thing " taken from " (at place) " to the worker's own place for about "
                          (days-text away-days) ", then brought back done to " back ".")
      [:fabricate :away] (str "Done away: made at the worker's own place in about " (days-text away-days)
                              ", then brought to " back ".")
      :install (cond (and (targeted-install? wo) from (not= from place))
                     (str "Bringing " thing " from " (at from) ", to be fitted in " (at place) ".")
                     (targeted-install? wo) (str "Fitting " thing " in " (at place) ".")
                     :else (str "It goes in " (at place) "."))
      :fabricate (str "It is made in " (at place) ".")
      :alter (if target
               (str "On " thing ", in place in " (at place) ".")
               (str "On " (at place) " itself."))
      :remove (str "From " (at place) ".")
      nil)))

(defn duration
  "\"half an hour\", \"an hour\", \"an hour and a half\", \"2 hours\", or minutes."
  [minutes]
  (cond (= 30 minutes) "half an hour"
        (= 60 minutes) "an hour"
        (= 90 minutes) "an hour and a half"
        (zero? (mod minutes 60)) (str (quot minutes 60) " hours")
        :else (str minutes " minutes")))

(defn- item-text
  "What a plan's `item` is: what an install or fabricate makes, or what an
  alter's thing will be (its desc; it keeps its name)."
  [kind {:keys [name desc]}]
  (if (= :alter kind)
    (str "As it will be: " desc " ")
    (str "It makes: " name ", " desc " ")))

(defn aspect-list
  "Aspects as \"key: value; key: value\"."
  [aspects]
  (str/join "; " (map (fn [[k v]] (str (name k) ": " v)) aspects)))

(defn plan-text
  "What a plan says: the work and where, who should do it, its stages,
  what it makes or what becomes of the thing, and its money."
  [{:keys [id summary who phases item fate kind place-aspects place-desc place-detail] :as data} names]
  (str "Work plan " id ": " summary " " (where-text data names) " Who should do it: " who
       " " (count phases) (if (= 1 (count phases)) " stage, " " stages, ")
       (str/join "; " (map #(str (duration (:minutes %)) ": \"" (:doing %) "\"") phases)) ". "
       (when item (item-text kind item))
       (when place-aspects (str "As the place will be: " (aspect-list place-aspects) ". "))
       (when place-desc (str "Its description will read: " place-desc " "))
       (when place-detail (str "Its detail will read: " place-detail " "))
       (when fate (str "The old thing: " fate ". "))
       (materials-text names data)))

(defn trade-hint
  "How to find the tradesperson a plan wants, or nil for household work. A
  hint only: the plan may still be given to anyone."
  [{:keys [id trade]}]
  (when trade
    (str " It wants a " trade ": to find one, ask someone who might know to recommend with wanted \"" trade
         "\", then send-for them with the contact's id and an about naming " id
         ", and give them the plan with order-work when they come.")))

(defn describe-plan
  "A plan as its knowers read it."
  [{:keys [id] :as data} names]
  (str (plan-text data names)
       (trade-hint data)
       " Use order-work with id \"" id "\" to give it to someone to carry out; it is offered at the estimate"
       " unless you give price, so if you've agreed another price with them, give that."
       (when (or (#{:install :fabricate} (:kind data)) (place-alter? data))
         " If this isn't where it should go, cancel-work it and plan it again with place, the id of the right room.")))

(defmethod n/describe :works/planned [{:keys [data]} names]
  (describe-plan data names))

(defn work-place
  "Where work `wo` is done: an install (with a target or without), a
  fabricate or an alter of the place itself at its place, where it was
  planned; an alter or removal of a thing where its target lies now
  (nil if it's carried or gone)."
  [world {:keys [kind place target] :as wo}]
  (if (or (#{:install :fabricate} kind) (place-alter? wo))
    place
    (some->> (items/item world target) (items/place-of world))))

(defn place-name [world place] (:name (space/location world place)))

(defn with-worker?
  "Is item `id` in `worker`'s custody, directly or inside something they
  carry (`items/outermost`)?"
  [world id worker]
  (boolean (when-let [it (some->> id (items/item world))]
             (= worker (:custodian (items/outermost world it))))))
