(ns manor.core.items.access
  "The item accessors the reducers need (manor.core.items.events), below
  manor.core.items so both can require them; manor.core.items re-exposes
  them, and other namespaces use them from there."
  (:require [manor.core.space :as space]))

(defn all
  "Every item, by id."
  [world]
  (sort-by :id (vals (:items world))))

(defn item [world id] (get-in world [:items id]))

(defn items-where [world pred] (filter pred (all world)))

(defn items-at
  "Items lying at `place` (not those carried by people there)."
  [world place]
  (if place (items-where world #(= place (:place %))) []))

(defn job [world id] (get-in world [:item-jobs id]))

(defn by-name [items] (sort-by (juxt :name :id) items))

(defn contents
  "The items directly inside the container `id`, by name."
  [world id]
  (by-name (items-where world #(= id (:in %)))))

(defn within
  "Every item inside the container `id` at any depth, each followed by its
  own contents."
  [world id]
  (mapcat #(cons % (within world (:id %))) (contents world id)))

(defn outermost
  "The item that `it` is ultimately inside, or `it` itself if it's in
  nothing: the one that lies at a place or is held."
  [world it]
  (loop [it it seen #{}]
    (if-let [c (when-not (seen (:id it)) (some->> (:in it) (item world)))]
      (recur c (conj seen (:id it)))
      it)))

(defn current-place
  "The place where `it` is now: where it lies (directly or inside
  containers), or where whoever carries it, or what it's in, is; nil while
  they are at no place (travelling)."
  [world it]
  (let [o (outermost world it)]
    (or (:place o) (some->> (:custodian o) (space/location-of world)))))

(defn waiting?
  "Is `it` shown as waiting for someone: has it a :waiting marker, and does
  it (or the container it's in) lie at the marker's :at, or is it held by
  the :keeper while they're there?"
  [world it]
  (boolean (when-let [{:keys [at keeper]} (:waiting it)]
             (let [o (outermost world it)]
               (or (= at (:place o))
                   (and (= keeper (:custodian o)) (= at (space/location-of world keeper))))))))

(defn containers-at
  "What the judges see of the containers at `place`: each container lying
  there, by name, followed by everything inside it at any depth, open or
  closed. What agents see is `visible-at`."
  [world place]
  (mapcat #(cons % (within world (:id %))) (filter :container (by-name (items-at world place)))))

(defn containers-for
  "The containers in scope of work and finding at `place`, each followed by
  all it holds: `containers-at`, then any container lying elsewhere whose
  :serves names `place`. No bundled world uses :serves (it is kept so that
  work in one room could again draw on a container in another; see
  docs/containers-as-stores-design.md, C5)."
  [world place]
  (if place
    (distinct (concat (containers-at world place)
                      (mapcat #(cons % (within world (:id %)))
                              (filter #(and (:container %) (:place %) (not= place (:place %)) (some #{place} (:serves %)))
                                      (all world)))))
    []))

(defn in-scope?
  "Is the item `id` one of the containers in scope at `place`, or in one
  (see `containers-for`)?"
  [world place id]
  (boolean (some #(= id (:id %)) (containers-for world place))))

(defn in-reach
  "The job's items still to hand (lying at the job's place, in a container or
  not, or carried by the worker, or a container in scope, see
  `containers-for`), each followed by everything inside it."
  [world {:keys [items place actor]}]
  (->> items
       (keep #(let [it (item world %)
                    o (some->> it (outermost world))]
                (when (and it (or (= actor (:custodian o))
                                  (and place (= place (:place o)))
                                  (in-scope? world place (:id it))))
                  it)))
       (mapcat #(cons % (within world (:id %))))
       distinct))
