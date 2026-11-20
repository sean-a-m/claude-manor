(ns manor.scenarios.palace-pack
  "Stable test palace on the ruleset and the qing-palace setting pack. The
  world (test/fixtures/palace-pack.edn) and the scripted day
  (test/fixtures/palace-pack-day.edn) are test-owned frozen copies of the
  bundled palace, so the pack's behaviour and the mechanics its day touches
  are tested here, whatever the bundled palace becomes."
  (:require [clojure.edn :as edn]
            [manor.ruleset :as ruleset]))

(def world-file "test/fixtures/palace-pack.edn")

(def mock-day (edn/read-string (slurp "test/fixtures/palace-pack-day.edn")))

(defn mock-conversation
  "At the morning call the consort answers the noble lady once; other turns
  take the default (the initiator ends it, the others stay silent)."
  [{:keys [agent-id conversation]}]
  (when (and (= "sumuru-wanxia" agent-id) (= 1 (:pass conversation)))
    {:tool :reply :args {:text "Well enough. You will take tea with me this afternoon."}}))

(def scenario
  (ruleset/scenario
   {:name :palace-pack
    :doc "A stable test palace on the qing-palace setting pack."
    :defaults {:world-file world-file :max-cost 0.20}
    :mock-day mock-day
    :mock-conversation mock-conversation}))
