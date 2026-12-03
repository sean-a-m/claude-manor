(ns manor.scenarios.calendar-fixture
  "Small, test-owned schedule world. No real model or bridge needed."
  (:require [manor.core.worldfile :as worldfile]))

(def scenario
  {:name :calendar-fixture
   :calendar {}
   :roles {:resident {:brief "Live here."}}
   :init (fn [opts]
           (if-let [file (:world-file opts)]
             (assoc (worldfile/load-world file) :state {:money 100})
             {:state {:money 100}
              :clock {:start "1904-10-15T04:30" :minutes-per-round (:minutes-per-round opts 30)}
              :agents [{:name "Ada" :role :resident} {:name "Ben" :role :resident}]
              :calendar (:entries opts [])}))
   :mock-policy (constantly {:tool :pass})})
