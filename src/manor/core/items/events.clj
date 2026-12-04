(ns manor.core.items.events
  "The item events' reducers (w/apply-event), what each names and who
  perceives it (manor.knowledge/subjects, w/perceived-by, w/done-to), the
  :item subject's knowledge methods, and their narration (narrate/describe):
  the steward's, finding's, tidy judge's and place reviewer's events too, so
  replay needs only this namespace. manor.core.items requires it, so these
  methods are loaded whenever items are, and re-exposes the helpers other
  namespaces' reducers use (mark-dirty, remove-items, redescribe, ...)."
  (:require [clojure.string :as str]
            [manor.core.between :as between]
            [manor.core.items.access :refer [current-place in-reach item job outermost waiting? within]]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as n]
            [manor.world :as w]))

(defn mark-dirty
  "The world with the container `id` marked dirty (see `dirty`); anything
  else, or nil, is left alone. For the reducers of moves no judge made:
  here, and goods a shop sends up (manor.features.deliveries)."
  [world id]
  (if (and id (:container (item world id)))
    (update world :items-dirty (fnil conj #{}) id)
    world))

(defn- clear-dirty
  "The world without dirty marks on `ids`, and without :items-dirty once
  none are left."
  [world ids]
  (let [left (apply disj (set (:items-dirty world)) ids)]
    (if (seq left) (assoc world :items-dirty left) (dissoc world :items-dirty))))

(defmethod w/apply-event :item/added [world {:keys [data]}]
  ;; added straight into a container during play (belongings), not at the start
  (cond-> (assoc-in world [:items (get-in data [:item :id])] (assoc (:item data) :touched (:round world)))
    (not (:start? data)) (mark-dirty (get-in data [:item :in]))))

(defn- touch
  "The item `id` marked as handled or changed this round."
  [world id]
  (assoc-in world [:items id :touched] (:round world)))

(defn- settle-waiting
  "The world with the :waiting marker dropped from the item `id`, and from
  everything inside it, that no longer shows as waiting where it's been
  moved (see `waiting?`): taken or given to someone other than the keeper,
  or put down or in something away from the shop."
  [world id]
  (reduce (fn [world it]
            (cond-> world
              (and (:waiting it) (not (waiting? world it))) (update-in [:items (:id it)] dissoc :waiting)))
          world
          (cons (item world id) (within world id))))

(defmethod w/apply-event :item/taken [world {:keys [actor data]}]
  (-> world
      (mark-dirty (:in (item world (:item data))))
      (update-in [:items (:item data)] #(-> % (dissoc :place :in) (assoc :custodian actor)))
      (settle-waiting (:item data))
      (touch (:item data))))

(defmethod w/apply-event :item/put-down [world {:keys [data]}]
  (-> world
      (mark-dirty (:in (item world (:item data))))
      (update-in [:items (:item data)] #(-> % (dissoc :custodian :in) (assoc :place (:place data))))
      (settle-waiting (:item data))
      (touch (:item data))))

(defmethod w/apply-event :item/put-in [world {:keys [data]}]
  (-> world
      (mark-dirty (:in (item world (:item data))))
      (mark-dirty (:into data))
      (update-in [:items (:item data)] #(-> % (dissoc :place :custodian) (assoc :in (:into data))))
      (settle-waiting (:item data))
      (touch (:item data))))

(defmethod w/apply-event :item/given [world {:keys [data]}]
  (-> world
      (mark-dirty (:in (item world (:item data))))
      (update-in [:items (:item data)] #(-> % (dissoc :in) (assoc :custodian (:to data))))
      (settle-waiting (:item data))
      (touch (:item data))))

(doseq [t [:item/taken :item/put-down :item/put-in :item/given :item/found :item/not-found]]
  (defmethod w/perceived-by t [_] :sight))

(defn- change-subjects
  "The places and things a list of aspect changes names ({:item} or {:place};
  a person's or a record's change names none)."
  [changes]
  (concat (knowledge/typed :item (map :item changes))
          (knowledge/typed :location (map :place changes))))

;; What each item event names (manor.knowledge/subjects): the thing moved,
;; where from and where to
(defmethod knowledge/subjects :item/taken [{:keys [data]}]
  (concat (knowledge/typed :item [(:item data) (:from-item data)])
          (knowledge/typed :location [(:from-place data)])))

(defmethod knowledge/subjects :item/put-down [{:keys [data]}]
  (concat (knowledge/typed :item [(:item data)]) (knowledge/typed :location [(:place data)])))

(defmethod knowledge/subjects :item/put-in [{:keys [data]}]
  (knowledge/typed :item [(:item data) (:into data)]))

(defmethod knowledge/subjects :item/given [{:keys [data]}]
  (knowledge/typed :item [(:item data) (:from-item data)]))

(defmethod knowledge/subjects :item/found [{:keys [data]}]
  (let [it (:item data)]
    (concat (knowledge/typed :item [(:id it) (:in it) (:from data) (:drawn-from it)])
            (knowledge/typed :location [(:place data) (:place it)])
            (change-subjects (:changes data)))))

(defmethod knowledge/subjects :item/not-found [{:keys [data]}]
  (concat (knowledge/typed :item (cons (:from data) (:existing data)))
          (knowledge/typed :location [(:place data)])))

(defmethod knowledge/subjects :item/added [{{it :item} :data}]
  (concat (knowledge/typed :item [(:id it) (:in it)]) (knowledge/typed :location [(:place it)])))

(defmethod knowledge/subjects :item/written [{:keys [data]}]
  (knowledge/typed :item [(:item data) (get-in data [:made :in])]))

(defmethod knowledge/subjects :item/read [{:keys [data]}]
  (knowledge/typed :item [(:item data)]))

(defmethod w/done-to :item/given [{:keys [data]}] [(:to data)])
(defmethod w/done-to :item/taken [{:keys [data]}] (some-> (:from-person data) vector))
;; A found thing placed on someone present (the finder's `with`) is done to
;; them, so they learn of it even when they can't see: :item/found is
;; perceived by sight, and audience/perceivable keeps only those it was done to.
(defmethod w/done-to :item/found [{:keys [actor data]}]
  (let [custodian (get-in data [:item :custodian])]
    (when (and custodian (not= custodian actor)) [custodian])))

(defmethod knowledge/conceal :item [world [_ id]]
  ;; The thing and everything inside it at any depth. A thing gone keeps its
  ;; name under :items-gone for old lines, so that goes too.
  (cond
    (item world id)
    (let [ids (cons id (map :id (within world id)))]
      (-> (reduce #(knowledge/concealed %1 [:item %2]) world ids)
          (update :items #(apply dissoc % ids))))
    (contains? (:items-gone world) id)
    (-> world (update :items-gone dissoc id) (knowledge/concealed [:item id]))
    :else world))

(defmethod knowledge/witnesses :item [world [_ id]]
  ;; Only the direct holder: whoever carries a closed chest doesn't learn of
  ;; a hidden letter inside it.
  (keep :custodian [(item world id)]))

(defn- whereabouts
  "Where `it` is, for a decision model: the place it lies in, or who carries
  it, after the thing it's directly inside, if any. Nil while its carrier is
  at no place and has no name."
  [world it]
  (let [container (some->> (:in it) (item world))
        o (outermost world it)
        at (cond (:custodian o) (str "carried by " (:name (w/agent world (:custodian o)) (:custodian o)))
                 (:place o) (:name (space/location world (:place o)) (:place o)))]
    (cond (and container at) (str "in " (:name container) ", " at)
          container (str "in " (:name container))
          :else at)))

(defmethod knowledge/describe-subject :item [world [_ id]]
  (when-let [it (item world id)]
    (let [where (whereabouts world it)
          owner (some-> (:owner it) (as-> o (:name (w/agent world o) o)))]
      (cond-> {:kind "hidden item" :name (:name it id)}
        (:desc it) (assoc :desc (:desc it))
        where (assoc :where where)
        owner (assoc :owner owner)
        (seq (:aspects it)) (assoc :aspects (:aspects it))))))

(defmethod knowledge/local-to? :item [world place-id [_ id]]
  (boolean (when-let [it (item world id)]
             (= place-id (current-place world it)))))

(defmethod w/apply-event :item/work-begun [world {:keys [data]}]
  (assoc-in world [:item-jobs (:id data)] data))

(defn- remove-things
  "Remove a batch, recording fates from the pre-removal world so descendants
  retain their place even when their container is removed first. A removed
  container loses its dirty mark."
  [world used absorbed]
  (-> (reduce (fn [after {id :item :keys [name fate into]}]
                (let [it (item world id)
                      outer (outermost world it)]
                  (-> after
                      (update :items dissoc id)
                      (assoc-in [:items-gone id]
                                {:name name :place (or (:place outer) (space/location-of world (:custodian outer)))
                                 :round (:round world)
                                 :fate (if into (str "put away in the " (:name (item world into))) fate)}))))
              world (concat used absorbed))
      (cond-> (:items-dirty world) (clear-dirty (map :item (concat used absorbed))))))

(defn remove-items
  "The world without the items `ids`, each recorded under :items-gone with
  `fate` (\"sent up by the shop's courier\"), so older lines still read its
  name. For reducers: the items must have nothing in them."
  [world ids fate]
  (remove-things world (for [id ids] {:item id :name (:name (item world id)) :fate fate}) []))

(defn- set-aspect
  "The thing at `path` with aspect `k` set to `to`, or removed if `to` is
  nil; a thing with no aspects left has no :aspects."
  [world path k to]
  (update-in world path (fn [thing]
                          (let [aspects (if to (assoc (:aspects thing) k to) (dissoc (:aspects thing) k))]
                            (if (seq aspects) (assoc thing :aspects aspects) (dissoc thing :aspects))))))

(defn- changed
  "Apply one change of an aspect: of an item (which is then touched), of a
  place, of a person or of what lies between two places (`:between`, a
  record's id, manor.core.between). A record that doesn't exist is left
  alone."
  [world {:keys [item place person between aspect to]}]
  (cond
    item (touch (set-aspect world [:items item] aspect to) item)
    person (set-aspect world [:agents person] aspect to)
    between (cond-> world (between/record world between) (set-aspect [:space :between between] aspect to))
    :else (set-aspect world [:space :locations place] aspect to)))

(defn place-aspects-changed
  "Place `place` with the aspect keys `removed` taken away and `aspects`
  set (each key to its phrase), through the same path as the scene judge's
  changes to a place; for reducers (an alter of the place itself,
  manor.features.works)."
  [world place aspects removed]
  (as-> world w
    (reduce #(changed %1 {:place place :aspect %2 :to nil}) w removed)
    (reduce (fn [w [k v]] (changed w {:place place :aspect k :to v})) w aspects)))

;; Descriptions: an item's :desc, and a place's :desc and :detail, change only
;; when a judge finds them plainly false (docs/archived/descriptions-design.md). Names
;; and ids never change, except in a split (`split-part`), where one thing
;; becomes two and each side may need a new name (docs/archived/quantity-split-design.md).

(defn redescribe
  "The world with one thing's description rewritten: `{:item id :desc d}`,
  or `{:place id :desc d? :detail d?}`, where a blank detail removes it.
  For reducers; an item is touched. A thing that doesn't exist is left alone."
  [world {:keys [item place desc detail]}]
  (cond
    item (cond-> world (and desc (get-in world [:items item])) (-> (assoc-in [:items item :desc] desc) (touch item)))
    (nil? (get-in world [:space :locations place])) world
    :else (cond-> world
      desc (assoc-in [:space :locations place :desc] desc)
      (and detail (str/blank? detail)) (update-in [:space :locations place] dissoc :detail)
      (and detail (not (str/blank? detail))) (assoc-in [:space :locations place :detail] detail))))

(defmethod w/perceived-by :item/work-done [_] :sight)
(defmethod w/done-to :item/work-done [{:keys [data]}] (:on data))

(defmethod knowledge/subjects :item/work-done [{:keys [data]}]
  (concat (knowledge/typed :location [(:place data)])
          (change-subjects (:changes data))
          (knowledge/typed :item (map :item (:gone data)))
          (knowledge/typed :item (mapcat (juxt :item :into) (:absorbed data)))
          (knowledge/typed :item (mapcat (juxt :id :in :drawn-from) (:made data)))
          (knowledge/typed :location (map :place (:made data)))
          (knowledge/typed :item (map :item (:redescribed data)))
          (knowledge/typed :location (map :place (:redescribed data)))))

(defmethod w/apply-event :item/work-done [world {:keys [data]}]
  (as-> world world
    (reduce touch world (keep :id (in-reach world (job world (:job data)))))
    (reduce changed world (:changes data))
    (remove-things world (:gone data) (:absorbed data))
    (reduce (fn [world it] (touch (assoc-in world [:items (:id it)] it) (:id it))) world (:made data))
    (reduce redescribe world (:redescribed data))
    (update world :item-jobs dissoc (:job data))))

(defmethod w/apply-event :item/work-ended [world {:keys [data]}]
  (update world :item-jobs dissoc (:job data)))

(defmethod knowledge/subjects :item/work-ended [{:keys [data]}]
  (knowledge/typed :location [(:place data)]))

(defn- moved
  "Move one thing or person as an act's `moved` says: a thing into
  someone's hands (:custodian) or down at a place (:place); a person into
  someone's charge (:custodian, taken, see manor.core.custody) or out
  of anyone's."
  [world {:keys [item person custodian place]}]
  (if person
    (update-in world [:agents person] #(if custodian
                                         (assoc % :custodian custodian :taken? true)
                                         (dissoc % :custodian :taken?)))
  (-> world
      (update-in [:items item] #(if custodian
                                  (-> % (dissoc :place :in) (assoc :custodian custodian))
                                  (-> % (dissoc :custodian :in) (assoc :place place))))
      (settle-waiting item)
      (touch item))))

;; An immediate act on people (manor.judging.item-actions `act-on`): its
;; event is built in manor.core.items.work, its statuses follow as their
;; own events (manor.core.physical)
(defmethod w/apply-event :person/acted-on [world {:keys [data]}]
  (as-> world world
    (reduce touch world (filter #(item world %) (:with data)))
    (reduce changed world (:changes data))
    (reduce moved world (:moved data))))

(defmethod w/perceived-by :person/acted-on [_] :sight)
(defmethod w/done-to :person/acted-on [{:keys [data]}] (:on data))

(defmethod knowledge/subjects :person/acted-on [{:keys [data]}]
  (concat (knowledge/typed :location [(:place data)])
          (knowledge/typed :item (:with data))
          (change-subjects (:changes data))
          (knowledge/typed :item (map :item (:moved data)))
          (knowledge/typed :location (map :place (:moved data)))))

;; Dividing (docs/archived/quantity-split-design.md): a part made beside the whole,
;; or a thing drawn from a container's stock. Neither marks anything dirty:
;; both are where the whole (or the stock) was, and the move that follows
;; marks the container it leaves.
(defn with-text
  "`old` text with `added` written after it, a blank line between; `added`
  alone when there was none."
  [old added]
  (if (str/blank? old) added (str old "\n\n" added)))

(defmethod w/apply-event :item/written [world {:keys [data]}]
  ;; a new thing to write on comes in the same event (:made), so one event
  ;; makes it and writes on it
  (let [{:keys [item text made]} data
        world (cond-> world made (assoc-in [:items (:id made)] made))]
    (if (get-in world [:items item])
      (-> world (update-in [:items item :text] with-text text) (touch item))
      world)))

(defmethod w/apply-event :item/read [world {:keys [data]}]
  (let [{:keys [item summary-cache]} data]
    (cond-> world
      (and summary-cache (get-in world [:items item])) (assoc-in [:items item :summary-cache] summary-cache))))

(defmethod w/perceived-by :item/written [_] :sight)
(defmethod w/perceived-by :item/read [_] :sight)

(defmethod w/apply-event :item/split [world {:keys [data]}]
  (let [{:keys [item part remainder]} data]
    (-> world
        (assoc-in [:items (:id part)] part)
        (update-in [:items item] merge remainder)
        (touch (:id part))
        (touch item))))

(defmethod w/apply-event :item/drawn [world {:keys [data]}]
  (-> (reduce changed world (:changes data))
      (assoc-in [:items (get-in data [:item :id])] (:item data))
      (touch (get-in data [:item :id]))))

;; The steward's and finding's events (manor.judging.steward, .find)
(defmethod w/apply-event :items/steward-ran [world {:keys [data]}]
  (assoc world :items-steward-day (:day data)))

(defmethod w/apply-event :items/stewarded [world {:keys [data]}]
  (remove-things (reduce changed world (:changes data)) (:gone data) (:absorbed data)))

(defmethod w/apply-event :item/found [world {:keys [data]}]
  (-> (reduce changed world (:changes data))
      (assoc-in [:items (get-in data [:item :id])] (:item data))
      (touch (get-in data [:item :id]))))

(defmethod w/apply-event :item/not-found [world {:keys [data]}]
  (if-let [path (:path data)]
    (cond-> (assoc-in world (conj path :aspects) (:aspects data))
      (= :items (first path)) (touch (second path)))
    world))

(defmethod w/apply-event :items/place-reviewed [world {:keys [data]}]
  (as-> world world
    (reduce changed world (:changes data))
    (redescribe world (assoc (select-keys data [:desc :detail]) :place (:place data)))))

;; The tidy judge's event (manor.judging.tidy): its checked changes
;; and things absorbed, or none when it was skipped or failed, and the marks
;; it clears
(defmethod w/apply-event :items/tidied [world {:keys [data]}]
  (-> (reduce changed world (:changes data))
      (remove-things [] (:absorbed data))
      (clear-dirty (:clears data))))

(defmethod w/apply-event :items/place-review-ran [world {:keys [data]}]
  (assoc world :places-reviewed-through (:through data)))

;; ---------------------------------------------------------------------------
;; Narration: names are looked up when the line is written.

(defn lower-first [s] (str (str/lower-case (subs s 0 1)) (subs s 1)))

(defn- named
  "The thing `id`'s name as the reader knows it (`names`, which holds a
  neutral phrase for a hidden thing they don't know of). `fallback`, the
  name an event recorded, only when the reader's world never had the id."
  [names id fallback]
  (get names [:item id] (or fallback id)))

(defn- the [names id]
  (str "the " (lower-first (named names id nil))))

(defn- a-or-an [s]
  (str (if (re-find #"(?i)^[aeiou]" s) "an " "a ") (lower-first s)))

(defmethod n/describe :item/added [{:keys [data]} names]
  (let [{:keys [id custodian place in] :as it} (:item data)
        item-name (named names id (:name it))
        {:keys [amount]} data
        named (str item-name (when amount (str " (" amount ")")))]
    (cond
      custodian (str (n/who names custodian) " now has "
                  (if amount (lower-first named) (a-or-an item-name)) ".")
      in (str "Item added to " (the names in) ": " named ".")
      :else (str "Item added in " (n/place names place) ": " named "."))))

(defmethod n/describe :item/written [{:keys [actor data]} names]
  (if-let [made (:made data)]
    ;; "the": a writer's name may be anything ("Household needs")
    (str (n/who names actor) " writes the " (lower-first (named names (:id made) (:name made))) ".")
    (str (n/who names actor) " writes on " (the names (:item data)) ".")))

(defmethod n/describe :item/read [{:keys [actor data]} names]
  (str (n/who names actor) " reads " (the names (:item data)) "."))

(defn- moved-thing
  "The thing a move names: \"the fat goose\", with its `:amount` after it
  when only part was moved (\"the fat goose (1 goose)\")."
  [names {:keys [item amount]}]
  (str (the names item) (when amount (str " (" amount ")"))))

(defmethod n/describe :item/taken [{:keys [actor data]} names]
  (let [{box :from-item person :from-person} data
        thing (moved-thing names data)]
    (cond
      (and box person) (str (n/who names actor) " takes " thing " from " (the names box)
                            " " (n/who names person) " holds.")
      person (str (n/who names actor) " takes " thing " from " (n/who names person) ".")
      box (str (n/who names actor) " takes " thing " from " (the names box) ".")
      :else (str (n/who names actor) " picks up " thing "."))))

(defmethod n/describe :item/put-in [{:keys [actor data]} names]
  (str (n/who names actor) " puts " (moved-thing names data) " in " (the names (:into data)) "."))

(defmethod n/describe :item/put-down [{:keys [actor data]} names]
  (str (n/who names actor) " puts down " (moved-thing names data) "."))

(defmethod n/describe :item/given [{:keys [actor data]} names]
  (str (n/who names actor) " gives " (moved-thing names data)
       (when-let [box (:from-item data)] (str " from " (the names box)))
       " to " (n/who names (:to data)) "."))

(defmethod n/describe :item/split [{:keys [data]} names]
  (let [{:keys [item part remainder]} data]
    (str "The " (lower-first (get names [:item item] item)) " is divided: "
         (get-in part [:aspects :amount]) " (" (:id part) ") apart, "
         (get-in remainder [:aspects :amount]) " left.")))

(declare changes-text)

(defmethod n/describe :item/drawn [{:keys [data]} names]
  (str "Drawn from the stock of " (the names (:from data)) ": "
       (lower-first (get-in data [:item :name])) " (" (get-in data [:item :aspects :amount]) ", " (get-in data [:item :id]) ")"
       (when (seq (:changes data)) (str "; " (changes-text names (:changes data))))
       "."))

(defn work-opener
  "\"Hale finishes dusting the china cabinet.\", or \"leaves off\" when they stopped early."
  [worker-name doing stopped-early?]
  (str worker-name (if stopped-early? " leaves off " " finishes ") doing "."))

(defmethod n/describe :item/work-begun [{:keys [actor data]} names]
  (str (n/who names actor) " starts " (:doing data) " (" (:id data)
       (when-let [on (seq (concat (:items data) (:people data)))] (str ", on " (str/join ", " on)))
       ", until " (n/at names (:due data)) ")."))

(defn- aspect-name [k] (str/replace (name k) "-" " "))

(defn- change-text
  "The new value (\"swept\"), or \"no longer lacking\" for an aspect removed:
  values are whole phrases, so the key isn't repeated. A person's removed
  aspect reads by its old value: \"no longer spattered with grease\"."
  [{:keys [person aspect from to]}]
  (or to (str "no longer " (if (and person from) from (aspect-name aspect)))))

(defn- changes-text
  "\"Drawing room: swept; Piano: dusted; Ada: hair dressed high\": the
  changes, thing by thing, in the order they come."
  [names changes]
  (let [thing (fn [{:keys [item place person between]}]
                (cond item [:item item] person person between [:between between] :else [:loc place]))
        thing-name (fn [k] (if (vector? k) (get names k (second k)) (n/who names k)))
        by-thing (group-by thing changes)]
    (str/join "; " (for [k (distinct (map thing changes))]
                     (str (thing-name k) ": " (str/join ", " (map change-text (by-thing k))))))))

(defn- gone-text
  "\" Rib of beef: eaten at supper. Goose: hung on the third game hook.\":
  what became of each thing gone, by its own fate."
  [names gone]
  (str/join (for [{:keys [item name fate]} gone] (str " " (named names item name) ": " fate "."))))

(defmethod n/describe :item/work-done [{:keys [actor data]} names]
  (let [{:keys [doing stopped-early? summary changes gone absorbed made fetched]} data
        fetched-items (filter #(some #{(:id %)} fetched) made)
        made (remove #(some #{(:id %)} fetched) made)
        opener (work-opener (n/who names actor) doing stopped-early?)]
    (str opener
         (when (and summary (not= summary opener)) (str " " summary))
         (when (seq changes)
           (str " (" (changes-text names changes) ")."))
         (gone-text names gone)
         (when (seq absorbed)
           (str " Put away: " (str/join "; " (for [{:keys [item name into]} absorbed]
                                               (str (named names item name) " (in the " (named names into nil) ")"))) "."))
         (when (seq fetched-items)
           (str " Fetched: " (str/join "; " (map #(named names (:id %) (:name %)) fetched-items)) "."))
         (when (seq made)
           (str " Made: " (str/join "; " (for [it made] (str (named names (:id it) (:name it))
                                                             (when (:in it) (str " in " (the names (:in it)))))))
                ".")))))

(defn- moved-text
  "\"the jewel case to Will\", \"the poker put down\", and for a person
  (custody/moved-to.md, custody/moved-free.md) \"Hale in Will's charge\",
  \"Hale free of Will\"."
  [names {:keys [item person custodian from]}]
  (if person
    (n/render names (if custodian "custody/moved-to.md" "custody/moved-free.md")
              {:person (n/who names person) :custodian (n/who names (or custodian from))})
    (str (the names item) (if custodian (str " to " (n/who names custodian)) " put down"))))

(defmethod n/describe :person/acted-on [{:keys [actor data]} names]
  (let [{:keys [on doing summary changes moved]} data]
    (str (n/who names actor) (if (seq on) (str " acts on " (str/join ", " (map #(n/who names %) on))) " acts") ": " doing "."
         (when summary (str " " summary))
         (when (seq changes) (str " (" (changes-text names changes) ")."))
         (when (seq moved) (str " Moved: " (str/join "; " (map #(moved-text names %) moved)) ".")))))

(defmethod n/describe :item/work-ended [{:keys [actor data]} names]
  (if (= :retired (:reason data))
    (str (n/who names actor) "'s work (" (:doing data) ", " (:job data) ") is dropped.")
    (str (n/who names actor) " leaves off " (:doing data) " before getting anywhere.")))

(defmethod n/describe :item/judge-failed [{:keys [data]} _]
  (str "The judge's answer for " (:job data) " was not used: " (:reason data)))

;; The steward's and finding's events
(defmethod n/describe :items/steward-ran [{:keys [data]} _]
  (str "The nightly steward ran for " (:day data) "."))

(defmethod n/describe :items/stewarded [{:keys [data]} names]
  (str "Steward at " (n/place names (:place data)) ": " (:summary data)
       (when (seq (:changes data)) (str " (" (changes-text names (:changes data)) ")."))
       (gone-text names (:gone data))))

(defmethod n/describe :items/tidied [{:keys [data]} names]
  (let [{:keys [place summary changes absorbed failure skipped?]} data
        boxes (str/join ", " (map #(get names [:item %] %) (:clears data)))]
    (cond
      skipped? (str "Tidy at " (n/place names place) ": nothing to judge (" boxes ").")
      failure (str "The tidy judge's answer at " (n/place names place) " was not used: " failure
                   " Nothing changed; the marks on " boxes " are cleared.")
      :else (str "Tidy at " (n/place names place) ": " summary
                 (when (seq changes) (str " (" (changes-text names changes) ")."))
                 (when (seq absorbed)
                   (str " Put away: " (str/join "; " (for [{:keys [name into]} absorbed]
                                                       (str name " (in the " (get names [:item into] into) ")"))) "."))))))

(defmethod n/describe :items/place-reviewed [{:keys [data]} names]
  (let [{:keys [place desc detail changes summary]} data
        rewritten (cond-> [] desc (conj "description") detail (conj "detail"))]
    (str "Place review at " (n/place names place) ": " summary
         (when (seq rewritten) (str " (" (str/join " and " rewritten) " rewritten)"))
         (when (seq changes) (str " (" (changes-text names changes) ")"))
         ".")))

(defmethod n/describe :items/place-review-requested [{:keys [data]} names]
  (str "A review of " (n/place names (:place data)) " is asked for" (when (:why data) (str ": " (:why data))) "."))

(defmethod n/describe :items/place-review-failed [{:keys [data]} _]
  (str "The place review's answer at " (:place data) " was not used: " (:reason data)))

(defmethod n/describe :items/steward-failed [{:keys [data]} _]
  (str "The steward's answer at " (:place data) " was not used: " (:reason data)))

(defmethod n/describe :item/found [{:keys [actor data]} names]
  (let [{:keys [id in custodian] :as it} (:item data)
        thing (str "the " (lower-first (named names id (:name it))))]
    (str (n/who names actor) " looks for " (:what data)
         (cond
           custodian (str ": " (n/who names custodian) " has " thing)
           in (str " and finds " thing " in " (the names in))
           :else (str " and finds " thing " here" (when (:spot data) (str ", " (:spot data)))))
         "."
         (when (seq (:changes data)) (str " (" (changes-text names (:changes data)) ").")))))

(defmethod n/describe :item/not-found [{:keys [actor data]} names]
  (str (n/who names actor) " looks for " (:what data) ": there's none"
       (if (:from data) (str " in " (the names (:from data))) " here") "."))
