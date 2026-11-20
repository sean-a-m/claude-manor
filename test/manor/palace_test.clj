(ns manor.palace-test
  "The bundled palace: a second setting pack on the shared ruleset. What is
  said here is read from its world file and mock day, so the palace's content
  may change freely; the pack's behaviour and the mechanics of a palace day
  are tested on the frozen test palace (manor.palace-pack-test), and its mock
  day's generic checks are manor.scenarios-test/every-bundled-mock-day."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.test-support :as support]
            [manor.core.worldfile :as worldfile]
            [manor.format :as fmt]
            [manor.money :as money]
            [manor.ruleset.init :as ruleset-init]
            [manor.ruleset.mock :as mock]
            [manor.settings :as settings]))

(use-fixtures :once support/with-runs)

(def world-file "worlds/palace.edn")

(deftest the-palace-world-is-on-its-pack
  (let [wf (:world-file (worldfile/load-world world-file))
        pack (settings/for-worldfile wf)]
    (is (empty? (ruleset-init/problems wf)))
    (is (= "qing-palace" (:id pack)) "the palace is the qing-palace pack's world")))

(deftest the-palace-starts-as-its-world-file-says
  (let [wf (:world-file (worldfile/load-world world-file))
        run (e/start-run :palace {:llm :mock :offline? true :test? true
                                  :run-id (str (gensym "palace-start-"))})]
    (try
      (let [world (e/world run)
            units #(money/authored->units (money/spec world) %)]
        (testing "everyone in the world file is in the run"
          (is (= (set (map (comp fmt/slug :name) (:agents wf)))
                 (set (remove #{"gm"} (keys (:agents world)))))))
        (testing "the household's funds and each purse, in the pack's money"
          (is (= (units (get-in wf [:meta :starting-funds])) (get-in world [:state :accounts "household"])))
          (doseq [a (:agents wf) :when (contains? a :purse)]
            (is (= (units (:purse a)) (get-in world [:state :accounts (fmt/slug (:name a))])) (:name a))))
        (testing "everyone the mock day scripts is in the world"
          (is (every? (set (keys (:agents world))) (keys (mock/read-day "worlds/palace-day.edn"))))))
      (finally (e/stop-run run)))))
