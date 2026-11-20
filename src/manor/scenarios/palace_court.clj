(ns manor.scenarios.palace-court
  "The Palaces of Jade Splendour and Cloud Brocade: the qing-palace setting
  written for rivalry, on the shared ruleset (manor.ruleset) with no
  mechanics of its own. Two consorts' palaces side by side, each with a
  noble lady, a chief eunuch and maids; a store both draw on; a stall
  beyond the gate. The conflict is content only: starting goals that
  conflict, old grudges as starting relations, secrets in circumstances and
  the things that prove them, a scarce store, and dated occasions in the
  calendar that the off-stage Noble Consort decides through the GM. The
  world is in resources/worlds/palace-court.edn, its mock day in
  resources/worlds/palace-court-day.edn; the skeleton it grew from is
  :palace.

    clojure -M:run palace-court --mock --offline --test --port 8091"
  (:require [manor.ruleset :as ruleset]))

(def scenario
  (ruleset/scenario
   {:name :palace-court
    :doc "Two rival consorts' palaces in the inner court, 1784: their noble ladies, eunuchs and maids, a store they share and a stall beyond the gate."
    :defaults {:world-file "worlds/palace-court.edn" :max-cost 0.50}
    :mock-day "worlds/palace-court-day.edn"}))
