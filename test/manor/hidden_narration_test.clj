(ns manor.hidden-narration-test
  "Narrations name places and things by id through the reader's names
  (roadmap C18), on test/fixtures/hidden.edn (manor.scenarios.hidden): Mrs
  Ashe knows the priest hole, the dagger and the letter; Tom knows nothing
  hidden. A line about a hidden thing, read by Tom, never holds its name,
  even when the event recorded the name; read by Mrs Ashe, it does."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.judging.traversal :as traversal]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(defn- start []
  (e/start-run :hidden {:llm :mock :offline? true :test? true :run-id (str (gensym "hidden-narration-"))}))

(defn- line-for
  "`event` narrated as `viewer` reads it: names from the world as they know it."
  [world viewer event]
  (narrate/describe event (narrate/names (knowledge/world-for world viewer))))

(defn- names?
  "Does `line` hold `thing-name`, in any case (a line may lower its first letter)?"
  [line thing-name]
  (str/includes? (str/lower-case line) (str/lower-case thing-name)))

(defn- shown-only-to-knowers
  "The hidden thing's `hidden-name` is in Mrs Ashe's line for `event` and
  not in Tom's."
  [world event hidden-name]
  (is (names? (line-for world "mrs-ashe" event) hidden-name) "a knower reads its name")
  (is (not (names? (line-for world "tom" event) hidden-name)) "a non-knower never does"))

(deftest item-lines-never-name-a-hidden-thing-to-a-non-knower
  (let [run (start)]
    (try
      (let [world (e/world run)
            dagger (get-in world [:items "dagger"])
            letter (get-in world [:items "letter"])
            seen #{"mrs-ashe" "tom"}]
        (testing ":item/added"
          (shown-only-to-knowers world {:type :item/added :visible-to seen :data {:item dagger}} (:name dagger)))
        (testing ":item/found"
          (shown-only-to-knowers world {:type :item/found :actor "mrs-ashe" :visible-to seen
                                        :data {:what "something sharp" :place "library" :item dagger}}
                                 (:name dagger)))
        (testing ":item/work-done: gone"
          (shown-only-to-knowers world {:type :item/work-done :actor "mrs-ashe" :visible-to seen
                                        :data {:doing "tidying" :changes []
                                               :gone [{:item "dagger" :name (:name dagger) :fate "thrown away"}]}}
                                 (:name dagger)))
        (testing ":item/work-done: absorbed, the thing and what it went into"
          (let [event {:type :item/work-done :actor "mrs-ashe" :visible-to seen
                       :data {:doing "tidying" :changes []
                              :absorbed [{:item "dagger" :name (:name dagger) :into "letter"}]}}]
            (shown-only-to-knowers world event (:name dagger))
            (shown-only-to-knowers world event (:name letter))))
        (testing ":item/work-done: made"
          (shown-only-to-knowers world {:type :item/work-done :actor "mrs-ashe" :visible-to seen
                                        :data {:doing "mending" :changes [] :made [dagger]}}
                                 (:name dagger))))
      (finally (e/stop-run run)))))

(deftest a-thing-gone-from-the-world-is-named-from-its-record
  (testing "the name an event recorded is the fallback only where the world never had the id"
    (let [run (start)]
      (try
        (let [world (e/world run)
              event {:type :item/work-done :actor "mrs-ashe" :visible-to #{"mrs-ashe" "tom"}
                     :data {:doing "tidying" :changes []
                            :gone [{:item "never-was" :name "Old ledger" :fate "burnt"}]}}]
          (is (names? (line-for world "tom" event) "Old ledger")))
        (finally (e/stop-run run))))))

(deftest a-walk-stopped-between-never-names-the-way-to-a-hidden-place
  (let [run (start)]
    (try
      (let [panel {:id "panel" :places ["library" "priest-hole"] :name "Sliding panel"
                   :desc "A panel in the chimney breast."}
            _ (e/emit! run [{:type :between/added :visible-to :operator :data {:between panel}}])
            world (e/world run)
            event (traversal/stopped-by-between "mrs-ashe"
                                                {:between "panel" :name (:name panel) :place "library"
                                                 :beyond "priest-hole" :to "priest-hole" :probability 0.9}
                                                #{"mrs-ashe" "tom"})]
        (shown-only-to-knowers world event (:name panel))
        (shown-only-to-knowers world event (get-in world [:space :locations "priest-hole" :name])))
      (finally (e/stop-run run)))))
