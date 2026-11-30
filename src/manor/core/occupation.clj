(ns manor.core.occupation
  "Occupation: an agent who is asleep or busy skips turns (no model calls)
  until a round, like a traveller. Scenarios occupy agents from action
  effects; the engine frees them at the start of that round. Hibernation,
  below, is an occupation with no end of its own."
  (:require [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.world :as w]))

(defn occupy
  "Event: `id` is busy with `activity` and next acts in round `until`.
  `activity` reads after \"is\": \"asleep\", \"reading in the library\".
  With `{:asleep? true}` they are asleep, which matters to anyone who would
  talk to them (manor.core.conversation). Everyone present sees it."
  ([world id activity until] (occupy world id activity until nil))
  ([world id activity until {:keys [asleep?]}]
   {:type :agent/occupied :actor id :visible-to (space/here world id)
    :data (cond-> {:activity activity :until until} asleep? (assoc :asleep? true))}))

(defmethod w/perceived-by :agent/occupied [_] :sight)

(defn asleep?
  "Is `id` asleep (occupied with :asleep?) and not roused?"
  [world id]
  (let [busy (w/busy world id)]
    (boolean (and (:asleep? busy) (not (:interrupted-by busy))))))

(defn engaged?
  "Is `id` engaged in an activity and attending to the world: busy, but
  not asleep, not hibernating and not already interrupted? Pure."
  [world id]
  (let [busy (w/busy world id)]
    (boolean (and busy (not (:asleep? busy)) (not (:hibernating? busy)) (not (:interrupted-by busy))))))

(defn free
  "Event: `id` stops being busy, optionally because `by` interrupted them."
  ([world id] (free world id nil))
  ([world id by]
   (let [v (space/here world id)]
     {:type :agent/freed :actor id :visible-to (if (and by (set? v)) (conj v by) v)
      :data (cond-> {:activity (:activity (w/busy world id))} by (assoc :by by))})))

(defn interrupt
  "Event: ask a busy agent to decide whether to stop on their next turn."
  [world id by]
  {:type :agent/interrupted :actor id :visible-to (conj (space/here world id) by)
   :data {:activity (:activity (w/busy world id)) :by by}})

(defn resume
  "Event: keep the occupation and its original deadline, ignoring an interruption."
  [world id]
  {:type :agent/resumed :actor id :visible-to (space/here world id)
   :data (select-keys (w/busy world id) [:activity :until :hibernating?])})

(defn releases
  "Events freeing everyone whose occupation ends by the current round."
  [world]
  (for [a (w/active-agents world)
        :let [{:keys [until]} (:busy a)]
        :when (and until (<= until (:round world)))]
    (free world (:id a))))

;; ---------------------------------------------------------------------------
;; Hibernation: an agent nobody needs is left out of play, at no model cost,
;; until someone comes near. Each round the scenario's :hibernate function
;; says where and how such an agent spends their time, or nil to wake them;
;; the engine moves them there and keeps them occupied with no end of their own.

(defn hibernating? [world id] (boolean (:hibernating? (w/busy world id))))

(defn hibernate
  "Event: `id` is out of play, `activity`, until the scenario wakes them.
  Everyone present sees it, like any occupation."
  [world id activity]
  {:type :agent/occupied :actor id :visible-to (space/here world id)
   :data {:activity activity :hibernating? true}})

(defn- hibernation-events
  "Events taking `id` to `location` (if they're elsewhere) and occupying them
  with `activity` there."
  [world id {:keys [activity location]}]
  (let [here (space/location-of world id)
        moved (when (and location (not= location here))
                {:type :agent/moved :actor id :data {:from here :to location}
                 :visible-to (into (space/here world id) (space/present world location))})]
    (conj (if moved [moved] [])
          (hibernate (cond-> world moved (w/apply-event moved)) id activity))))

(defn- hibernation-change
  "Events for one agent: hibernate, wake, or change place or activity."
  [hibernate-fn world {:keys [id busy]}]
  (let [wanted (hibernate-fn world id)]
    (cond
      (nil? busy) (when wanted (hibernation-events world id wanted))
      (nil? wanted) [(free world id)]
      (or (not= (:activity wanted) (:activity busy))
          (and (:location wanted) (not= (:location wanted) (space/location-of world id))))
      (hibernation-events world id wanted))))

(defn hibernations
  "Events putting agents out of play or back in, as `hibernate-fn` (the
  scenario's :hibernate) says. Each agent is decided on the world as the
  previous one left it. Travellers, human seats, agents interrupted or
  busy with an occupation of their own, and anyone code mustn't move (their
  movement disabled or unconscious, see manor.core.physical) are left
  alone. `skip` gives agents released this round a turn before returning
  to their routine."
  ([hibernate-fn world] (hibernations hibernate-fn world #{}))
  ([hibernate-fn world skip]
   (second
    (reduce (fn [[world events] a]
              (let [evs (hibernation-change hibernate-fn world a)]
                [(reduce w/apply-event world evs) (into events evs)]))
            [world []]
            (filter #(and (not (contains? skip (:id %)))
                          (not (:travel %))
                          (not= :human (:controller %))
                          (not (physical/held-in-place? world (:id %)))
                          (or (nil? (:busy %))
                              (and (get-in % [:busy :hibernating?]) (not (get-in % [:busy :interrupted-by])))))
                    (w/active-agents world))))))

(defn wakings
  "Events waking uninterrupted hibernators whose routine no longer applies.
  Unlike `hibernations`, this never puts anyone out of play mid-round."
  [hibernate-fn world]
  (for [{:keys [id busy]} (w/active-agents world)
        :when (and (:hibernating? busy) (not (:interrupted-by busy))
                   (nil? (hibernate-fn world id)))]
    (free world id)))
