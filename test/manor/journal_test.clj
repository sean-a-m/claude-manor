(ns manor.journal-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.format :as fmt]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.core.journal :as journal]
            [manor.engine.prompt :as prompt]
            [manor.test-support :as support]
            [manor.world :as w]))

;; All runs here use {:test? true}, so they live under test-runs/.
(use-fixtures :once support/with-runs)

(defn- test-id [base] (str (gensym (str base "-"))))

(defn- call [tool args]
  (let [c {:id "c1" :name tool :arguments (fmt/->json args)}]
    {:message {:role "assistant" :content nil
               :tool_calls [{:id "c1" :type "function" :function (select-keys c [:name :arguments])}]}
     :tool-calls [c]
     :usage {:prompt-tokens 10 :completion-tokens 5 :cost 0.001}}))

(def ^:private entry-asked "Time to write in your journal")

(defn- user-text [messages] (:content (second messages)))

(defn- clocked
  "A world at `round` whose clock starts at 08:00 with half-hour rounds, with
  agent `ada` spawned in round 0."
  [round]
  (-> (w/new-world)
      (assoc :clock {:start "1904-10-15T08:00" :minutes-per-round 30} :round round)
      (assoc-in [:agents "ada"] {:id "ada" :name "Ada" :spawned-round 0})))

(deftest an-entry-falls-due-at-each-journal-time
  (let [times ["12:00" "21:00"]
        due? #(journal/due? % "ada" times)
        wrote (fn [world round] (assoc-in world [:agents "ada" :journaled] round))]
    (testing "not before the first time, then from it until they write"
      (is (not (due? (clocked 1))))
      (is (not (due? (clocked 8))) "11:30")
      (is (due? (clocked 9)) "12:00")
      (is (due? (clocked 20)) "still, hours later"))
    (testing "writing settles it until the next time"
      (is (not (due? (wrote (clocked 12) 9))))
      (is (not (due? (wrote (clocked 26) 9))) "20:30")
      (is (due? (wrote (clocked 27) 9)) "21:00"))
    (testing "someone asleep through a time is asked when they wake, once"
      (is (due? (wrote (clocked 47) 20)) "07:00 the next day, last written 17:30")
      (is (not (due? (wrote (clocked 47) 28))) "written at 21:30")
      (is (not (due? (wrote (clocked 48) 47)))))
    (testing "someone spawned after a time isn't asked about it"
      (is (not (due? (assoc-in (clocked 12) [:agents "ada" :spawned-round] 10)))))
    (testing "no times, no entries"
      (is (not (journal/due? (clocked 30) "ada" [])))
      (is (empty? (journal/actions []))))
    (testing "without a clock, every 24 rounds"
      (let [world #(-> (clocked %) (dissoc :clock))]
        (is (not (due? (world 24))))
        (is (due? (world 25)))
        (is (not (due? (wrote (world 30) 25))))))))

(deftest journal-takes-at-most-two-lines
  (let [action (first (journal/actions ["12:00"]))
        lines (fn [n] {:lines (mapv #(str "line " %) (range n))})]
    (is (:args (a/decode-args action (lines 2))))
    (is (:args (a/decode-args action (lines 0))) "nothing notable")
    (is (str/includes? (:error (a/decode-args action (lines 3))) "the limit is 2"))
    (is (string? ((:valid? action) (clocked 3) "ada" (lines 1))) "refused when none is due")
    (is (nil? ((:valid? action) (clocked 9) "ada" (lines 1))))))

(deftest agents-write-their-journal-when-asked
  (let [prompts (atom [])
        ;; ada writes whenever her turn asks her to; everyone then waits
        scripted (reify llm/LLM
                   (complete [_ {:keys [messages ctx]}]
                     (swap! prompts conj [(:agent-id ctx) (:step ctx) (user-text messages)])
                     (if (and (= "ada" (:agent-id ctx)) (zero? (:step ctx))
                              (str/includes? (user-text messages) entry-asked))
                       (call "journal" {:lines [(str "Entry of round " (:round (:world ctx)))]})
                       (call "pass" {}))))
        ;; Hamlet starts at 21:00 with half-hour rounds: an entry falls due in round 3
        run (e/start-run :hamlet {:llm :mock :llm-impl scripted :offline? true :test? true
                                  :goals-every 0 :journal-at ["22:00"] :run-id (test-id "journal")})]
    (e/auto! run 4)
    (is (= :idle (e/wait-idle run 120000)))
    (let [world (e/world run)
          written (filter #(= :agent/journaled (:type %)) (e/events run))
          turn-prompts (filter (fn [[_ step]] (zero? step)) @prompts)
          asked (fn [id] (count (filter (fn [[who _ text]] (and (= id who) (str/includes? text entry-asked))) turn-prompts)))]
      (testing "she is asked once, writes, and only she sees it"
        (is (= [3] (map :round written)))
        (is (every? #(= #{"ada"} (:visible-to %)) written))
        (is (= 1 (asked "ada")))
        (is (= [{:round 3 :lines ["Entry of round 3"]}] (journal/entries world "ada"))))
      (testing "her next prompt shows it with her other records, before her goals and notes"
        (let [text (last (keep (fn [[id _ text]] (when (= "ada" id) text)) turn-prompts))]
          (is (apply < (map #(str/index-of text %)
                            ["\n## Your records\n" "\n### Your journal\n- Saturday 15 October at 22:00: Entry of round 3"
                             "\n### Your goals\n" "\n### Your notes\n" "\n## Your turn\n"])))))
      (testing "nobody else sees it, and those who don't write are asked again"
        (is (not-any? (fn [[id _ text]] (and (not= "ada" id) (str/includes? text "Entry of round"))) @prompts))
        (is (some #(= 2 (asked %)) (remove #{"ada"} (map :id (w/active-agents world))))))
      (testing "replay rebuilds the journal"
        (is (= world (w/replay (store/read-events (:dir run)))))))
    (e/stop-run run)))

(deftest an-empty-entry-settles-the-request
  (let [world (-> (clocked 9)
                  (w/apply-event {:type :agent/journaled :actor "ada" :round 9 :data {:lines []}}))]
    (is (empty? (journal/entries world "ada")))
    (is (not (journal/due? world "ada" ["12:00" "21:00"])))
    (is (nil? (journal/section-lines world "ada")))))

(deftest entries-are-shown-with-a-date-that-never-changes
  (let [world (-> (clocked 9)
                  (w/apply-event {:type :agent/journaled :actor "ada" :round 9
                                  :data {:lines ["The gate was mended." "Ben owes me a shilling."]}}))
        shown #(journal/section-lines (assoc world :round %) "ada")]
    (is (= "- Saturday 15 October at 12:00: The gate was mended.\n  Ben owes me a shilling." (shown 9)))
    (is (= (shown 9) (shown 200)) "the same days later, so the cache can reuse it")))

(deftest notes-and-goals-carry-full-dates
  (let [run (e/start-run :hamlet {:llm :mock :offline? true :test? true :run-id (test-id "dates")})
        world (-> (e/world run)
                  (assoc :round 60)
                  (w/apply-event {:type :agent/noted :actor "ada" :round 2 :data {:text "Ben has the key."}})
                  (w/apply-event {:type :agent/goals-set :actor "ada" :round 3 :data {:goals ["Mend the gate."]}})
                  (w/apply-event {:type :agent/goals-set :actor "ada" :round 50
                                  :data {:goals ["Mend the gate." "Learn the fiddle."]}}))
        user (:content (second (prompt/agent-messages (:scenario run) world (e/events run) "ada" {})))]
    (try
      (is (str/includes? user "### Your notes\n- Saturday 15 October at 21:30: Ben has the key."))
      (is (str/includes? user (str "### Your goals\nLast reviewed Sunday 16 October at 21:30.\n"
                                   "- Mend the gate. (set Saturday 15 October at 22:00)\n"
                                   "- Learn the fiddle. (set Sunday 16 October at 21:30)")))
      (finally (e/stop-run run)))))
