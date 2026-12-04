(ns manor.scenarios.prize
  "Minimal test scenario: one prize, and only one claim can succeed. Each
  player claims it while it is unclaimed, and passes once it is."
  (:require [manor.world :as w]))

(defmethod w/apply-event :prize/claimed [world {:keys [actor]}]
  (assoc-in world [:state :winner] actor))

(def scenario
  {:name :prize
   :init (fn [_] {:clock {:start "1904-10-15T08:00" :minutes-per-round 30}
                  :state {:winner nil}
                  :agents [{:name "P1" :role :player} {:name "P2" :role :player}]})
   :roles {:player {:brief "Claim the prize."}}
   :actions [{:name :claim
              :roles #{:player}
              :doc "Claim the prize."
              :valid? (fn [world _ _] (when (get-in world [:state :winner]) "already claimed"))
              :effect (fn [_ _ _] [{:type :prize/claimed :visible-to :all}])}]
   :observe (fn [world _] {:winner (get-in world [:state :winner])})
   :mock-policy (fn [{:keys [world]}]
                  (if (get-in world [:state :winner]) {:tool :pass} {:tool :claim}))})
