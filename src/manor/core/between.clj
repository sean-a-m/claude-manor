(ns manor.core.between
  "What lies between two places (docs/archived/between-design.md): a door, a gate,
  a ford, a window. A record belongs to neither place, so it is stored once
  and named by its own id:

    [:space :between] {\"court-gate\" {:id \"court-gate\"
                                      :places [\"covered-street\" \"palace-gate\"]  ; sorted
                                      :name \"Gate of the inner court\"
                                      :desc \"A gate in a wall twice a man's height.\"
                                      :aspects {:state \"barred for the night\"}}}

  Description only: no code reads a record's aspects or decides anything
  from it. Records are sparse (a world with none behaves as before) and
  two-way, and the two places need not be joined by a route. A world file
  gives them under :between, checked by manor.core.worldfile/problems.

  This namespace requires nothing that knows of places, so manor.core.space
  can show records in the view of where someone is."
  (:require [clojure.string :as str]
            [manor.narrate :as n]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; Queries. They scan the records: there are tens at most.

(defn all
  "Every record, in id order."
  [world]
  (sort-by :id (vals (get-in world [:space :between]))))

(defn record [world id] (get-in world [:space :between id]))

(defn of
  "The records between places `a` and `b`, in id order."
  [world a b]
  (let [pair (vec (sort [a b]))]
    (filter #(= pair (:places %)) (all world))))

(defn at
  "The records with `place` as one of their two, in id order."
  [world place]
  (filter #(some #{place} (:places %)) (all world)))

(defn other-side
  "The place of `rec` that isn't `place`."
  [rec place]
  (first (remove #{place} (:places rec))))

(defn seen-from
  "The records at `place` as they are seen from it, in id order: each
  record's id, name, description and aspects (if it has any), and `:to`,
  the id of the place on the other side. The agents' view and the scene
  judge show them so."
  [world place]
  (vec (for [rec (at world place)]
         (assoc (select-keys rec [:id :name :desc :aspects]) :to (other-side rec place)))))

(defn id?
  "Is `id` a record's? Ids made during a run (people, things, places) step
  around records' ids, since a judge looks records up by id among them."
  [world id]
  (contains? (get-in world [:space :between]) id))

;; ---------------------------------------------------------------------------
;; Events

(defn init-events
  "Events adding a world file's records at the start, seen by nobody."
  [records]
  (for [rec records]
    {:type :between/added :data {:between rec} :visible-to :operator}))

(defmethod w/apply-event :between/added [world {{rec :between} :data}]
  (assoc-in world [:space :between (:id rec)] (update rec :places #(vec (sort %)))))

(defmethod w/apply-event :between/aspects-changed [world {{:keys [id aspects removed]} :data}]
  ;; As items/place-aspects-changed: the keys `removed` go, `aspects` are set,
  ;; and a record with none left has no :aspects. An unknown id changes nothing.
  (if (record world id)
    (update-in world [:space :between id]
               (fn [rec]
                 (let [as (merge (apply dissoc (:aspects rec) removed) aspects)]
                   (if (seq as) (assoc rec :aspects as) (dissoc rec :aspects)))))
    world))

(defmethod n/describe :between/added [{{rec :between} :data} names]
  (str "Between " (str/join " and " (map #(n/place names %) (:places rec))) ": "
       (:name rec) " (" (:id rec) ")."))

(defmethod n/describe :between/aspects-changed [{{:keys [id aspects removed]} :data} _]
  (str "Between record " id ":"
       (when (seq aspects) (str " now " (str/join ", " (for [[k v] aspects] (str (name k) " " v)))))
       (when (seq removed) (str " no longer " (str/join ", " (map name removed))))
       "."))
