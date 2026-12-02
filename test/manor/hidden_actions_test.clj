(ns manor.hidden-actions-test
  "An agent's action is checked against the world as they know it, and its
  reply is made from it (phase 4 of docs/hidden-knowledge-design.md,
  manor.actions/check and manor.actions/reply), on test/fixtures/hidden.edn
  (manor.scenarios.hidden): Tom knows nothing hidden, Mrs Ashe knows the
  priest hole and the dagger."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.core.items :as items]
            [manor.core.space :as space]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.engine.run :as run]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(defn- start []
  (e/start-run :hidden {:llm :mock :offline? true :test? true :gm :off
                        :run-id (str (gensym "hidden-actions-"))}))

(defn- try! [run actor action args]
  (resolve/resolve! run actor (run/action-named run action) args))

(deftest an-unknown-hidden-thing-is-refused-as-a-nonexistent-one
  (let [run (start)]
    (try
      @(e/place! run "tom" "library")
      (testing "a walk to the hidden place reads as one to a place that doesn't exist"
        (let [hidden (:rejected (try! run "tom" :walk {:to "priest-hole"}))
              made-up (:rejected (try! run "tom" :walk {:to "no-such-place"}))]
          (is (string? hidden))
          (is (= (str/replace made-up "no-such-place" "priest-hole") hidden))
          (is (= "library" (space/location-of (e/world run) "tom")))))
      (testing "taking the hidden dagger reads as taking a thing that doesn't exist"
        (let [hidden (:rejected (try! run "tom" :take {:item "dagger"}))
              made-up (:rejected (try! run "tom" :take {:item "no-such-thing"}))]
          (is (string? hidden))
          (is (= (str/replace made-up "no-such-thing" "dagger") hidden))
          (is (= "library" (items/place-of (e/world run) (items/item (e/world run) "dagger"))))))
      (finally (e/stop-run run)))))

(deftest a-knower-takes-and-walks
  (let [run (start)]
    (try
      (is (:ok (try! run "mrs-ashe" :take {:item "dagger"})))
      (is (= "mrs-ashe" (:custodian (items/item (e/world run) "dagger"))))
      (let [walk (run/action-named run :walk)]
        (is (nil? (a/check walk (e/world run) "mrs-ashe" {:to "priest-hole"}))))
      (finally (e/stop-run run)))))

(deftest look-shows-only-what-the-looker-knows
  (let [run (start)]
    (try
      @(e/place! run "tom" "library")
      (let [world (e/world run)
            look (run/action-named run :look)
            dagger (items/item world "dagger")
            reply #(resolve/free-reply look (e/world run) % {})]
        (testing "Tom's look names neither the dagger's id nor its name"
          (let [text (reply "tom")]
            (is (not (str/includes? text "dagger")))
            (is (not (str/includes? text (:name dagger))))))
        (testing "Mrs Ashe's does"
          (let [text (reply "mrs-ashe")]
            (is (str/includes? text "dagger")))))
      (finally (e/stop-run run)))))

(deftest the-mock-day-runs-for-everyone
  (let [run (e/start-run :hidden {:llm :mock :offline? true :test? true
                                  :run-id (str (gensym "hidden-day-"))})]
    (try
      (e/auto! run 4)
      (e/wait-idle run)
      (is (<= 4 (:round (e/world run))))
      (is (not-any? #(= :run/pause-requested (:type %)) (e/events run)))
      (finally (e/stop-run run)))))
