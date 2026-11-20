(ns manor.feed-test
  "The panel feed's day and page selection, and the jobs page."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [hiccup2.core :as h]
            [manor.engine :as e]
            [manor.test-support :as support]
            [manor.tools.feed :as feed]
            [manor.tools.jobs :as jobs]
            [manor.tools.web :as web]))

(use-fixtures :once support/with-runs)

(defn- evs [rounds] (vec (map-indexed (fn [i r] {:id i :round r}) rounds)))

(deftest days
  (let [world {:clock {:start "1904-10-15T08:00" :minutes-per-round 30}}
        ;; rounds 1..32 are 15 October (08:00 to 23:30), 33 on is the 16th
        events (evs (concat (repeat 3 1) (repeat 2 32) (repeat 4 33)))
        latest (feed/select world events {})]
    (testing "the latest day by default, newest first"
      (is (= ["1904-10-15" "1904-10-16"] (mapv :key (:days latest))))
      (is (= [5 4] (mapv :count (:days latest))))
      (is (= "1904-10-16" (:day latest)))
      (is (= [8 7 6 5] (mapv :id (:events latest))))
      (is (:live? latest))
      (is (= "1904-10-15" (:prev-day latest)))
      (is (nil? (:next-day latest))))
    (testing "an earlier day isn't live"
      (let [first-day (feed/select world events {:day "1904-10-15"})]
        (is (= [4 3 2 1 0] (mapv :id (:events first-day))))
        (is (not (:live? first-day)))
        (is (= "1904-10-16" (:next-day first-day)))))
    (testing "an unknown day falls back to the latest"
      (is (= "1904-10-16" (:day (feed/select world events {:day "nope"})))))))

(deftest pages
  (let [world {:clock {:start "1904-10-15T08:00" :minutes-per-round 30}}
        ;; rounds 1..32 are 15 October (08:00 to 23:30), 33 on is the 16th
        events (evs (concat (repeat (+ feed/page-size 10) 2) [33]))
        sel (feed/select world events {:day "1904-10-15"})]
    (is (= ["1904-10-15" "1904-10-16"] (mapv :key (:days sel))))
    (is (str/includes? (:label (first (:days sel))) "15 October 1904"))
    (is (= 2 (:pages sel)))
    (is (= feed/page-size (count (:events sel))))
    (let [older (feed/select world events {:day "1904-10-15" :page "2"})]
      (is (= 10 (count (:events older))))
      (is (= 0 (:id (last (:events older)))))
      (is (= 2 (:page older))))
    (is (= 2 (:page (feed/select world events {:day "1904-10-15" :page "99"}))) "pages are clamped")))

(deftest jobs-page-renders
  (let [run (e/start-run :hamlet {:llm :mock :offline? true :test? true :run-id (str (gensym "jobs-"))})]
    (try
      (e/auto! run 3)
      (e/wait-idle run 60000)
      (let [body (str (h/html (jobs/body (e/world run))))]
        (is (str/includes? body "Item jobs"))
        (is (str/includes? body "Work orders"))
        (is (str/includes? body "Busy people")))
      (web/show! run)
      (let [r (#'web/handler {:uri "/panel" :query-string "day=nope&page=x" :request-method :get})]
        (is (= 200 (:status r)))
        (is (str/includes? (:body r) "data-live=\"true\"")))
      (finally (e/stop-run run)))))
