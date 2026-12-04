(ns manor.hidden-world-test
  "Hidden things in a world file and learning from state (phases 2 and 5 of
  docs/archived/hidden-knowledge-design.md), on test/fixtures/hidden.edn
  (manor.scenarios.hidden)."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.core.items :as items]
            [manor.core.worldfile :as wf]
            [manor.engine :as e]
            [manor.io.store :as store]
            [manor.knowledge :as knowledge]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def fixture "test/fixtures/hidden.edn")

(def hole [:location "priest-hole"])
(def dagger [:item "dagger"])
(def letter [:item "letter"])
(def chalice [:item "chalice"])
(def rosary [:item "rosary"])

(defn- hidden-run [& [opts]]
  (e/start-run :hidden (merge {:llm :mock :offline? true :test? true :run-id (str (gensym "hidden-"))} opts)))

(defn- known [world agent-id]
  (set (filter #(knowledge/knows? world agent-id %) (keys (:hidden world)))))

(defn- replayed? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))

(deftest the-file-sets-what-is-hidden-and-who-knows-it
  (let [run (hidden-run)]
    (try
      (let [world (e/world run)]
        (testing "the places and items marked :hidden? are hidden; the mark isn't kept on them"
          (is (= #{hole dagger letter chalice rosary} (set (keys (:hidden world)))))
          (is (not-any? :hidden? (vals (get-in world [:space :locations]))))
          (is (not-any? :hidden? (items/all world))))
        (testing ":knowledge is learned at the current revision"
          (is (= #{hole dagger letter} (known world "mrs-ashe")))
          (is (= (select-keys (:hidden world) [hole dagger letter]) (get-in world [:known "mrs-ashe"])))
          (is (= #{} (known world "tom"))))
        (testing "the priest knows the place he starts in and what he holds, without an entry"
          (is (= #{hole chalice} (known world "father-gale")))))
      (testing "walking someone into the hidden place, or handing them a hidden thing, teaches it"
        @(e/place! run "tom" "priest-hole")
        (is (knowledge/knows? (e/world run) "tom" hole))
        (is (not (knowledge/knows? (e/world run) "tom" letter)) "what lies there isn't learned by being there")
        (e/emit! run [{:type :item/given :actor "father-gale" :visible-to #{"father-gale" "tom"}
                       :data {:item "chalice" :to "tom"}}])
        (is (knowledge/knows? (e/world run) "tom" chalice))
        (let [evs (e/events run)
              given (.indexOf ^java.util.List (mapv :type evs) :item/given)]
          (is (= [:knowledge/learned "tom" chalice]
                 ((juxt :type (comp :agent :data) (comp :subject :data)) (nth evs (inc given))))
              "the learned event follows the event that caused it")))
      (testing "replay reproduces the live world, :hidden and :known included"
        (is (replayed? run)))
      (testing "export writes :hidden? and :knowledge back, people by name"
        (let [out (wf/export (e/world run) (store/read-world-start (:dir run)))]
          (is (= #{"priest-hole"} (set (map :id (filter :hidden? (:locations out))))))
          (is (= #{"dagger" "letter" "chalice" "rosary"} (set (map :id (filter :hidden? (:items out))))))
          (is (= {"Mrs Ashe" (vec (sort [hole dagger letter]))
                  "Father Gale" (vec (sort [hole chalice]))
                  "Tom" (vec (sort [hole chalice]))}
                 (:knowledge out)))
          (testing "and the exported file loads again"
            (is (empty? (wf/problems out))))))
      (finally (e/stop-run run)))))

(deftest a-world-with-nothing-hidden-emits-nothing
  (let [run (e/start-run :hamlet {:llm :mock :test? true :run-id (str (gensym "hamlet-"))})]
    (try
      @(e/place! run "ada" "bedroom")
      (is (not-any? #(= "knowledge" (namespace (:type %))) (e/events run)))
      (is (nil? (:hidden (e/world run))))
      (finally (e/stop-run run)))))

(deftest left-out-people-are-skipped
  (let [run (hidden-run {:leave-out ["mrs-ashe" "father-gale"]})]
    (try
      (let [world (e/world run)]
        (is (= #{hole dagger letter rosary} (set (keys (:hidden world)))) "the chalice left with the priest")
        (is (empty? (:known world))))
      (finally (e/stop-run run)))))

(deftest the-knowledge-section-is-checked
  (let [base (wf/read-file fixture)
        problems #(wf/problems (assoc base :knowledge %))]
    (is (empty? (wf/problems base)))
    (testing "an unknown name"
      (is (some #(str/includes? % "\"Nobody\"") (problems {"Nobody" [hole]}))))
    (testing "an unknown subject, and one of an unknown kind"
      (is (some #(str/includes? % "\"cellar\"") (problems {"Tom" [[:location "cellar"]]})))
      (is (some #(str/includes? % ":aspect") (problems {"Tom" [[:aspect "lamp"]]}))))
    (testing "a subject that isn't hidden"
      (is (some #(str/includes? % "\"lamp\"") (problems {"Tom" [[:item "lamp"]]}))))
    (testing "a well-formed entry"
      (is (empty? (problems {"Tom" [hole letter]}))))))
