(ns manor.scenarios.hidden
  "Test scenario for hidden knowledge (manor.knowledge) on the ruleset,
  loaded from test/fixtures/hidden.edn: a hidden priest hole off the
  library, hidden things in both, a mistress who knows them, a footman who
  doesn't, and a priest who starts in the priest hole. Its mock day is
  empty: everyone passes.

    clojure -M:dev:run hidden --mock --offline --test --port 8091"
  (:require [manor.ruleset :as ruleset]))

(def world-file "test/fixtures/hidden.edn")

(def scenario
  (ruleset/scenario {:name :hidden
                     :doc "Ashcombe Hall, 1904: a priest hole only some know of."
                     :defaults {:world-file world-file}
                     :calendar? false}))
