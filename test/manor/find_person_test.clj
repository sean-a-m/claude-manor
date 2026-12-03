(ns manor.find-person-test
  "find-person (manor.judging.find-person): what the decision model is
  shown, what its answers mean, the seeded roll, the replies and replay."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.core.occupation :as occupation]
            [manor.test-support :as support]
            [manor.engine.resolve :as resolve]
            [manor.io.decisions :as decisions]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.judging.find-person :as fp]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.rng :as rng]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(defn- start [& [opts]]
  (e/start-run :household (merge {:llm :mock :offline? true :test? true :run-id (str (gensym "find-person-"))} opts)))

(defn- action [run] (get (a/by-name (:actions run)) "find-person"))
(defn- seek! [run who] (resolve/run-query! run "lord-claudeworth" (action run) {:who who}))
(defn- sought [run] (filter #(= :people/sought (:type %)) (e/events run)))

(defn- replays? [run]
  (= (e/world run) (with-redefs [rng/roll (fn [& _] (throw (Exception. "no roll on replay")))
                                 llm/complete (fn [& _] (throw (Exception. "no call on replay")))]
                     (w/replay (store/read-events (:dir run))))))

(deftest the-decision-sees-only-the-people-about
  (let [run (start)
        world (w/apply-event (e/world run) (occupation/occupy (e/world run) "hale" "copying letters" 5))]
    (try
      (let [{:keys [state questions people]} (fp/request world "lord-claudeworth" {:who "my secretary" :recent ["a line"]})]
        (testing "everyone within walking distance but the seeker; not the village"
          (is (= ["hale" "lady-claudeworth"] (map :id (:people state))))
          (is (= people (:people state))))
        (testing "only what anyone could see of them: where they are and what they're doing, no persona or notes"
          (is (= "copying letters" (:doing (first (filter #(= "hale" (:id %)) people)))))
          (is (every? :place people))
          (is (not-any? #(some % [:nature :persona :notes :situation :inner]) people)))
        (testing "the seeker's own context and recent lines"
          (is (= "Lord Claudeworth" (get-in state [:seeker :name])))
          (is (= ["a line"] (get-in state [:seeker :recent])))
          (is (= "my secretary" (:who state))))
        (testing "whether someone is meant, who among the people listed, and the odds: a request the decision model takes"
          (is (= #{:means :person :likelihood} (set (keys questions))))
          (is (= #{:hale :lady-claudeworth} (set (keys (get-in questions [:person :criteria])))))
          (is (= (count prompts/likelihood-levels) (count (get-in questions [:likelihood :criteria]))))
          (is (nil? (decisions/check-request {:model "m" :state state :questions questions})))))
      (testing "one person about: no choice to make"
        (is (= #{:means :likelihood} (set (keys (fp/questions world [{:id "hale" :name "Hale"}]))))))
      (finally (e/stop-run run)))))

(defn- answers [means picks likely]
  {:means {:type :noul :noul means}
   :person {:type :choice :choice (key (apply max-key val picks)) :probabilities picks}
   :likelihood {:type :score :score 3.4 :probabilities likely}})

(deftest what-the-answers-mean
  (let [people [{:id "hale"} {:id "lady-claudeworth"}]
        certain {:0 0 :1 0 :2 0 :3 0.3 :4 0.7}]
    (testing "a clear yes and a clear pick: that person, at the likeliest level (not the mean score rounded)"
      (is (= {:person "hale" :likelihood "certain" :means 0.9 :picked 0.95 :score 3.4}
             (fp/verdict people (answers 0.9 {:hale 0.95 :lady-claudeworth 0.05} certain)))))
    (testing "a no, or a pick spread between people: nobody"
      (is (= {:nobody true :means 0.3} (fp/verdict people (answers 0.3 {:hale 0.95 :lady-claudeworth 0.05} certain))))
      (is (:nobody (fp/verdict people (answers 0.9 {:hale 0.6 :lady-claudeworth 0.4} certain)))))
    (testing "one person about: the noul alone says"
      (is (= "hale" (:person (fp/verdict [{:id "hale"}] (dissoc (answers 0.9 {:hale 1.0} certain) :person))))))
    (testing "levels"
      (is (= "likely" (prompts/most-probable-level prompts/likelihood-levels {:score 3.4 :probabilities {:3 0.6 :4 0.4}})))
      (is (= "impossible" (prompts/most-probable-level prompts/likelihood-levels {:score 0.2}))))))

(deftest finding-someone-says-where-they-are
  (let [run (start)]
    (try
      (e/emit! run [(occupation/occupy (e/world run) "hale" "copying letters" 5)])
      (let [{:keys [reply]} (seek! run "Hale, my secretary")
            [event] (sought run)]
        (is (= "Hale (hale) is in the Secretary's room (secretarys-room), copying letters. To go there, walk to secretarys-room."
               reply))
        (testing "a private record of the odds, the roll and where they were found; no one moves"
          (is (= #{"lord-claudeworth"} (:visible-to event)))
          (is (= {:who "Hale, my secretary" :outcome :found :person "hale" :likelihood "certain" :at "secretarys-room"}
                 (select-keys (:data event) [:who :outcome :person :likelihood :at])))
          (is (= "earls-bedroom" (get-in (e/world run) [:agents "lord-claudeworth" :location])))
          (is (= "Lord Claudeworth looks for Hale and finds them in the secretary's room."
                 (n/describe event (n/names (e/world run)))))))
      (testing "no one about answers: the same reply as a miss"
        (is (= "You look about for Mr Pugh but don't find them." (:reply (seek! run "Mr Pugh"))))
        (is (= {:who "Mr Pugh" :outcome :not-found} (select-keys (:data (last (sought run))) [:who :outcome :person]))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest the-engine-rolls-the-decisions-odds
  (let [run (start {:decider-impl (decisions/mock (fn [_] (answers 0.9 {:hale 1.0 :lady-claudeworth 0.0} {:1 1.0})))})]
    (try
      (with-redefs [rng/roll (fn [_ _ _] 25)]
        (is (= "You look about for my secretary but don't find them." (:reply (seek! run "my secretary")))))
      (with-redefs [rng/roll (fn [_ _ _] 24)]
        (is (str/starts-with? (:reply (seek! run "my secretary")) "Hale (hale) is in the Secretary's room")))
      (is (= [[:not-found 25] [:found 24]] (map (comp (juxt :outcome :roll) :data) (sought run))))
      (is (= "Lord Claudeworth looks about for my secretary but doesn't find them."
             (n/describe (first (sought run)) (n/names (e/world run)))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest someone-in-the-same-room
  (let [run (start)]
    (try
      (e/emit! run [{:type :agent/placed :data {:id "hale" :to "earls-bedroom"}}])
      (is (= "Hale (hale) is here with you." (:reply (seek! run "Hale"))))
      (finally (e/stop-run run)))))

(deftest a-free-query-once-a-turn
  (let [run (start)
        act (action run)]
    (try
      (is (= :query (a/kind act)))
      (is (= 1 (:per-turn act)))
      (doseq [raw [{:who ""} {:who (apply str (repeat 81 "x"))} {}]]
        (is (:error (a/decode-args act raw))))
      (let [world (-> (e/world run)
                      (assoc-in [:agents "lord-claudeworth" :travel] {:to "village-green"})
                      (update-in [:agents "lord-claudeworth"] dissoc :location))]
        (is (empty? (a/available [act] world "lord-claudeworth")))
        (is (= "you can't look for anyone while travelling" (a/check act world "lord-claudeworth" {:who "Hale"}))))
      (finally (e/stop-run run)))))
