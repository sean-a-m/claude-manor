(ns manor.traversal-test
  "A walk stopped on the way (manor.judging.traversal): reading the decision
  model's probabilities into the first candidate that stops the walker."
  (:require [clojure.test :refer [deftest is testing]]
            [manor.judging.traversal :as traversal]))

(def ^:private candidates
  "Along a path: two people in the yard, then one at the gate."
  [{:id "cook" :place "yard"} {:id "groom" :place "yard"} {:id "guard" :place "gate"}])

(deftest stops-over-a-half
  (is (traversal/stops? 0.86))
  (is (traversal/stops? 0.51))
  (is (not (traversal/stops? 0.5)))
  (is (not (traversal/stops? 0.08))))

(deftest the-first-stopper-along-the-path
  (testing "nobody stops the walker"
    (is (nil? (traversal/first-stopper candidates {"cook" 0.08 "groom" 0.1 "guard" 0.3})))
    (is (nil? (traversal/first-stopper [] {}))))
  (testing "the only one who does"
    (is (= "guard" (:id (traversal/first-stopper candidates {"cook" 0.08 "groom" 0.1 "guard" 0.86})))))
  (testing "the earlier place wins, whatever the later probability"
    (is (= "groom" (:id (traversal/first-stopper candidates {"cook" 0.08 "groom" 0.6 "guard" 0.99})))))
  (testing "in one place, the first listed"
    (is (= "cook" (:id (traversal/first-stopper candidates {"cook" 0.7 "groom" 0.9 "guard" 0.2})))))
  (testing "a candidate with no probability is an error"
    (is (thrown? clojure.lang.ExceptionInfo (traversal/first-stopper candidates {"cook" 0.08})))))
