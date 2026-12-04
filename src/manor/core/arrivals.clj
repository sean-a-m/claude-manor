(ns manor.core.arrivals
  "Coming to the house from elsewhere and going away again, shared by
  everything that brings people (visits, deliveries, people sent for):
  whether someone can arrive, the arrival at the meeting place, the things
  they bring the first time, and leaving with a return time."
  (:require [manor.clock :as clock]
            [manor.core.items.belongings :as belongings]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.core.spawn :as spawn]
            [manor.knowledge :as knowledge]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.world :as w])
  (:import (java.time LocalDate LocalDateTime LocalTime)))

(defn idle-rounds
  "Rounds since `id` arrived (in round `arrived`) or last conversed, whichever is later."
  [world id arrived]
  (- (:round world) (max arrived (:last-conversation-round (w/agent world id) 0))))

(defn room-for-arrival?
  "Is the run under its cap of active people, so someone more can arrive?"
  [world]
  (< (count (w/active-agents world)) (get-in world [:state :hiring-max-agents] spawn/default-max-agents)))

(defn can-arrive?
  "May an existing away person return by code? Disabled movement or
  unconsciousness keeps them away; impeded movement does not."
  [world id]
  (and (= :away (:status (w/agent world id)))
       (not (physical/held-in-place? world id))))

(defmethod n/describe :people/departed [{:keys [data]} names]
  (str (n/who names (:id data)) " leaves towards " (:towards data)
       (when (:off-map? data) " (outside the mapped area)") ": " (:reason data)
       (when-let [back (:returns data)] (str ", meaning to be back at " (n/place names (:at back)) " on " (:when back)))
       "."))

(defmethod n/describe :people/returned [{:keys [data]} names]
  (str (n/who names (:id data)) " returns to " (n/place names (:at data)) "."))

(doseq [t [:people/departed :people/returned]]
  (defmethod w/perceived-by t [_] :sight)
  (defmethod w/done-to t [{:keys [data]}] [(:id data)]))

(defmethod knowledge/subjects :people/returned [{:keys [data]}] (knowledge/typed :location [(:at data)]))
(defmethod knowledge/subjects :people/departed [{:keys [data]}]
  (knowledge/typed :location [(get-in data [:returns :at])]))

(defn arrival
  "Someone arriving at `at` (the meeting place) from elsewhere, shared by
  deliveries and visits: {:id :events}. An away agent `id` returns
  there, seen by everyone there, themselves and the ids in `also` (or by
  `visible-to`, when given), with their :situation replaced if `situation`
  is given. If they cannot return (`can-arrive?`), no events are made.
  Without an `id`, a new agent is spawned there from `spawn` (a
  spec for spawn/spawn-events, without :location); the spawn holds a private
  persona and traits, so its events are never public."
  [scenario world at {:keys [id spawn situation also visible-to]}]
  (if id
    {:id id
     :events (if-not (can-arrive? world id)
               []
               (cond-> [{:type :people/returned :data {:id id :at at}
                         :visible-to (or visible-to (into (conj (space/present world at) id) (remove nil?) also))}]
                 situation (conj {:type :agent/updated :visible-to :system
                                  :data {:id id :changes {:situation situation}}})))}
    (let [spawned (spawn/spawn-events scenario world (assoc spawn :location at))]
      {:id (get-in (first spawned) [:data :agent :id])
       :events (mapv #(assoc % :visible-to :system) spawned)})))

(defmethod w/apply-event :people/belongings-brought [world {:keys [data]}]
  (update-in world [:state :contacts (:contact data)] dissoc :pending-belongings))

(defn first-arrival-events
  "The things contact `c`'s person `id` brings the first time they come, from
  the descriptions written with them (:pending-belongings), carried and
  seen only by them; a paper marked as their reference carries the
  contact's id as its :contact-id. Then the descriptions are gone, so
  coming again brings nothing more. `world` has them arrived. Nil if there
  are none waiting."
  [world id c]
  (when (contains? c :pending-belongings)
    (conj (belongings/arrival-events world id (:pending-belongings c) {:contact-id (:id c)})
          {:type :people/belongings-brought :visible-to :system :data {:contact (:id c)}})))

(defn held-reason
  "Why `who` can't be sent off now (unconscious, or their movement
  disabled), or nil."
  [world who]
  (when (physical/held-in-place? world who)
    (str (:name (w/agent world who)) " cannot leave: "
         (if (physical/unconscious? world who)
           "they are unconscious; revive them first"
           "their movement is disabled; restore their movement first"))))

;; ---------------------------------------------------------------------------
;; Leaving with a return time

(def max-return-days
  "How far ahead someone taking leave may say they'll be back."
  7)

(def return-args
  "`take-leave`'s optional return time, both or neither."
  [:map [:return-date {:optional true} :string] [:return-time {:optional true} :string]])

(defn take-leave-doc [world]
  (prompts/render world "docs/hiring/take-leave.md"
                  {:example-date (prompts/example-date world) :max-return-days max-return-days}))

(defn return-at
  "The time someone taking leave gave for coming back, or nil."
  ^LocalDateTime [{:keys [return-date return-time]}]
  (try (LocalDateTime/of (LocalDate/parse (str return-date)) (LocalTime/parse (str return-time)))
       (catch Exception _ nil)))

(defn return-reason
  "Why `take-leave` can't have this return time, or nil when it has none or
  a good one. Shared with visits' `take-leave`."
  [world {:keys [return-date return-time] :as args}]
  (when (or return-date return-time)
    (let [at (return-at args)]
      (cond (not (and return-date return-time)) "give both return-date and return-time, or neither"
            (nil? at) (prompts/render world "docs/hiring/return-time-format.md"
                                      {:example-date (prompts/example-date world)})
            (not (.isAfter at (clock/now world))) "the return time must be later than now"
            (.isAfter at (.plusDays (clock/now world) max-return-days))
            (str "say you'll be back within " max-return-days " days")))))
