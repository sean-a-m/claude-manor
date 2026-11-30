(ns manor.traversal-test
  "A walk stopped on the way (manor.judging.traversal): the candidates on a
  path, and reading the decision model's probabilities into the first
  candidate that stops the walker, and the decision request about them
  (its state, one question per candidate, the answers read back).
  Candidates on the test household
  (test/fixtures/household.edn), where the secretary's room leads to the
  study through the gallery, the staircase and the entrance hall."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.core.custody :as custody]
            [manor.core.occupation :as occupation]
            [manor.core.space :as space]
            [manor.engine :as e]
            [manor.io.decisions :as decisions]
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

;; ---------------------------------------------------------------------------
;; The decision request

(defn- walk-to-study
  "Hale on his way to the study, with the countess busy on the staircase and two
  more in the entrance hall; the gallery passed empty."
  [world]
  (setting world {"lady-claudeworth" "staircase" "pugh" "entrance-hall" "lord-claudeworth" "entrance-hall"}
           {"lady-claudeworth" "arranging flowers on the landing" "pugh" "keeping the hall door"
            "lord-claudeworth" "waiting for the post"}))

(deftest the-state-the-decision-model-reads
  (let [world (walk-to-study (household-world))
        w (-> world
              (assoc-in [:agents "hale" :situation] "secretly owes the bookmaker")
              (assoc-in [:agents "hale" :inner] {:mood "anxious"})
              (assoc-in [:agents "hale" :temperament] {:boldness 2})
              (assoc-in [:agents "hale" :aspects] {:dress "ink on his cuff"}))
        {:keys [state questions places candidates path]} (traversal/ask w "hale" "study")]
    (testing "the walker, where from and to, and only the places with candidates, in path order"
      (is (= path ["gallery" "staircase" "entrance-hall" "study"]))
      (is (= #{:walker :from :to :passing} (set (keys state))))
      (is (= "Hale" (get-in state [:walker :name])))
      (is (= {:dress "ink on his cuff"} (get-in state [:walker :aspects])))
      (is (string? (get-in state [:walker :position])))
      (is (= "Study" (:to state)))
      (is (= (:name (space/location w "secretarys-room")) (:from state)))
      (is (= [(:name (space/location w "staircase")) (:name (space/location w "entrance-hall"))]
             (map :name (:passing state))))
      (is (= (:desc (space/location w "staircase")) (get-in state [:passing 0 :description]))))
    (testing "each candidate by name, position and activity, in the order first-stopper reads them"
      (is (= ["Lady Claudeworth" "Lord Claudeworth" "Pugh"] (mapcat #(map :name (:people %)) (:passing state))))
      (is (= ["lady-claudeworth" "lord-claudeworth" "pugh"] (map :id candidates)))
      (is (= "keeping the hall door" (get-in state [:passing 1 :people 1 :activity])))
      (is (every? :position (mapcat :people (:passing state)))))
    (testing "the walker's party and what they carry go with them"
      (is (= ["Pocket notebook"] (map :name (get-in state [:walker :carrying]))))
      (let [w2 (-> (at w "lady-claudeworth" "secretarys-room")
                   (as-> x (w/apply-event x (custody/started x "lady-claudeworth" "hale"))))
            st (:state (traversal/ask w2 "hale" "study"))]
        (is (= ["Lady Claudeworth"] (map :name (get-in st [:walker :with_them]))))
        (is (not-any? #{"Lady Claudeworth"} (mapcat #(map :name (:people %)) (:passing st))))))
    (testing "nothing private, and no ids"
      (let [text (pr-str state)]
        (doseq [private ["secretly owes the bookmaker" "anxious" ":boldness" ":persona" ":situation"
                         ":inner" ":goals" ":notes" ":relations" ":temperament" ":id"]]
          (is (not (str/includes? text private)) private))))
    (testing "one question per candidate, a noul pointing at its candidate, sendable"
      (is (= 3 (count questions)))
      (is (every? #(= :noul (:type %)) (vals questions)))
      (is (= #{:true :false} (set (keys (:criteria (first (vals questions)))))))
      (is (= ["`passing[0].people[0]`" "`passing[1].people[0]`" "`passing[1].people[1]`"]
             (map #(get-in % [:instructions :candidate]) (vals questions))))
      (is (nil? (decisions/check-request {:model "~typesafe/jev-latest" :state state :questions questions}))))
    (testing "the places are the candidates'"
      (is (= ["staircase" "entrance-hall"] (map :place places))))))

(deftest no-candidate-no-request
  (let [world (household-world)]
    (is (nil? (traversal/ask (setting world {} {}) "hale" "study")))
    (is (nil? (traversal/ask (setting world {"pugh" "study"} {"pugh" "dusting"}) "hale" "study")))))

(deftest answers-read-back-into-the-first-stopper
  (let [world (walk-to-study (household-world))
        {:keys [state questions places candidates]} (traversal/ask world "hale" "study")
        request {:model "~typesafe/jev-latest" :state state :questions questions}
        decide (fn [policy]
                 (let [{:keys [answers]} (decisions/decide (decisions/mock policy) request)]
                   (traversal/probabilities places (decisions/check-answers questions answers))))]
    (testing "the mock's default, no (0.0), stops nobody"
      (let [ps (decide nil)]
        (is (= {"lady-claudeworth" 0.0 "lord-claudeworth" 0.0 "pugh" 0.0} ps))
        (is (nil? (traversal/first-stopper candidates ps)))))
    (testing "a yes for the one keeping the door stops the walker there"
      (let [door (some (fn [[k q]] (when (= "`passing[1].people[1]`" (get-in q [:instructions :candidate])) k))
                       questions)
            ps (decide (constantly {door {:type :noul :noul 0.9}}))]
        (is (= 0.9 (ps "pugh")))
        (is (= {:id "pugh" :place "entrance-hall" :activity "keeping the hall door"}
               (traversal/first-stopper candidates ps)))))
    (testing "a missing answer leaves the candidate without a probability, which first-stopper refuses"
      (is (thrown? clojure.lang.ExceptionInfo
                   (traversal/first-stopper candidates (traversal/probabilities places {})))))))
