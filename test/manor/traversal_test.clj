(ns manor.traversal-test
  "A walk stopped on the way (manor.judging.traversal): the candidates on a
  path, and reading the decision model's probabilities into the first
  candidate that stops the walker. Candidates on the test household
  (test/fixtures/household.edn), where the secretary's room leads to the
  study through the gallery, the staircase and the entrance hall."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.core.custody :as custody]
            [manor.core.occupation :as occupation]
            [manor.core.space :as space]
            [manor.engine :as e]
            [manor.judging.traversal :as traversal]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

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

;; ---------------------------------------------------------------------------
;; Candidates

(defn- household-world
  "The test household's starting world, from a mock run stopped at once."
  []
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true
                                     :run-id (str (gensym "traversal-"))})]
    (try (e/world run) (finally (e/stop-run run)))))

(defn- at [world id place] (w/apply-event world {:type :agent/placed :data {:id id :to place}}))

(defn- busy [world id activity & [opts]]
  (w/apply-event world (occupation/occupy world id activity (+ 10 (:round world)) opts)))

(defn- setting
  "Hale in the secretary's room; everyone else in the house placed by
  `places`, and occupied by `doing` (id to activity)."
  [world places doing]
  (reduce-kv busy
             (reduce-kv at (at world "hale" "secretarys-room") places)
             doing))

(def ^:private path ["gallery" "staircase" "entrance-hall" "study"])

(defn- found [world] (traversal/candidates world "hale" path))

(defn- ids [world] (map :id (traversal/in-order (found world))))

(deftest the-path-is-the-one-walked
  (is (= path (space/walk-path (household-world) "secretarys-room" "study"))))

(deftest candidates-on-a-path
  (let [world (household-world)]
    (testing "someone busy in a place passed through is a candidate, with their place and activity"
      (let [w (setting world {"pugh" "staircase"} {"pugh" "sweeping the stairs"})]
        (is (= [{:place "staircase"
                 :people [{:id "pugh" :place "staircase" :activity "sweeping the stairs"}]
                 :connections []}]
               (found w)))
        (is (= [{:id "pugh" :place "staircase" :activity "sweeping the stairs"}]
               (traversal/in-order (found w))))))
    (testing "someone idle there is not, and a path with nobody gives nothing"
      (is (= [] (found (setting world {"pugh" "staircase"} {}))))
      (is (= [] (traversal/in-order []))))
    (testing "asleep, hibernating, already interrupted, unconscious or dead: not a candidate"
      (let [w (setting world {"pugh" "staircase"} {"pugh" "sweeping the stairs"})]
        (is (empty? (found (setting world {"pugh" "staircase"} {}))))
        (is (empty? (found (busy w "pugh" "asleep" {:asleep? true}))))
        (is (empty? (found (w/apply-event w (occupation/hibernate w "pugh" "dusting")))))
        (is (empty? (found (w/apply-event w (occupation/interrupt w "pugh" "lord-claudeworth")))))
        (is (empty? (found (assoc-in w [:agents "pugh" :physical :consciousness] {:level :disabled :cause "a blow"}))))
        (is (empty? (found (assoc-in w [:agents "pugh" :status] :dead))))))
    (testing "not at the destination, nor at the place left"
      (is (empty? (found (setting world {"pugh" "study" "lord-claudeworth" "secretarys-room"}
                                  {"pugh" "dusting" "lord-claudeworth" "reading"})))))
    (testing "not the walker, nor anyone in their party"
      (let [w (setting world {"lady-claudeworth" "secretarys-room"} {})
            w (w/apply-event w (custody/started w "lady-claudeworth" "hale"))
            w (busy (at w "lady-claudeworth" "gallery") "lady-claudeworth" "admiring the watercolours")]
        (is (= ["lady-claudeworth"] (:people (custody/party w "hale"))))
        (is (empty? (found w)))
        (is (empty? (traversal/candidates (busy (at world "hale" "gallery") "hale" "musing") "hale" path)))))
    (testing "places in path order, and within one place by id"
      (let [w (setting world {"pugh" "entrance-hall" "lord-claudeworth" "entrance-hall" "lady-claudeworth" "gallery"}
                       {"pugh" "dusting" "lord-claudeworth" "waiting" "lady-claudeworth" "looking at pictures"})]
        (is (= ["gallery" "entrance-hall"] (map :place (found w))))
        (is (= ["lady-claudeworth" "lord-claudeworth" "pugh"] (ids w)))))))
