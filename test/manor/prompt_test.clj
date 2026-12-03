(ns manor.prompt-test
  "How requests are laid out for the provider's prompt cache: a stable start
  (system message, tools in a fixed order, a window of events that only grows
  between jumps), and what changes every call at the end."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.recent :as recent]
            [manor.test-support :as support]
            [manor.engine.prompt :as prompt]))

(use-fixtures :once support/with-runs)

(defn- said [n] {:type :say :visible-to :all :round 1 :data {:n n}})

(defn- shown [total window]
  (map (comp :n :data) (recent/visible-events (map said (range total)) "ada" window)))

(deftest the-event-window-jumps
  (testing "fewer than the window: all of them"
    (is (= (range 5) (shown 5 30))))
  (testing "the window grows at its end, up to 2n-1 events"
    (is (= (range 59) (shown 59 30))))
  (testing "then its start jumps by n"
    (is (= (range 30 60) (shown 60 30)))
    (is (= (range 30 89) (shown 89 30)))
    (is (= (range 60 90) (shown 90 30))))
  (testing "always at least n and fewer than 2n once there are n"
    (doseq [total (range 30 200)
            :let [c (count (shown total 30))]]
      (is (<= 30 c 59) total)))
  (testing "a zero window shows nothing"
    (is (empty? (shown 10 0)))))

(deftest tools-keep-a-fixed-order
  (let [act (fn [n & [avail?]] (cond-> {:name n} avail? (assoc :available? (constantly true))))]
    (testing "a later list overrides an action but keeps its first place"
      (is (= [:a :b :c] (map :name (a/merge-actions [(act :a) (act :b)] [(act :c) (assoc (act :a) :doc "new")]))))
      (is (= "new" (:doc (first (a/merge-actions [(act :a)] [(assoc (act :a) :doc "new")]))))))
    (testing "more than eight actions stay in declaration order"
      (let [names (map #(keyword (str "t" %)) (range 20))]
        (is (= names (map :name (apply a/merge-actions (map (comp vector act) names)))))))
    (testing "actions that come and go are listed after the rest"
      (is (= [:a :c :b :d] (map :name (a/available [(act :a) (act :b true) (act :c) (act :d true)] {} "ada")))))))

(deftest a-request-is-laid-out-for-the-cache
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :run-id (str (gensym "prompt-"))})
        world (e/world run)
        [system user] (map :content (prompt/agent-messages (:scenario run) world (e/events run) "hale" {}))]
    (testing "the system message ends with the reference"
      (is (str/includes? system "\n\n## Reference\n"))
      (is (str/includes? system "\"places\""))
      (is (str/includes? system "\"positions\"")))
    (testing "the user message has the events first, then now, the view, the notes and the turn"
      (is (str/starts-with? user "## Recent events you witnessed\n"))
      (is (apply < (map #(str/index-of user %) ["## Recent events" "\n# Now: " "\n## Your view\n" "\n## Your records\n" "\n### Your notes\n" (prompt/turn-closing world)])))
      (is (not (str/includes? user "\"places\"")) "the reference isn't repeated in the view")
      (is (not (str/includes? user "\n  \"")) "the view is compact JSON"))
    (e/stop-run run)))

(deftest speaking-turns-split-one-visible-window
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :run-id (str (gensym "prompt-"))})
        scenario (:scenario run) world (e/world run)
        members ["hale" "lord-claudeworth"]
        conv {:id "conv-test" :members members :initiator (first members) :prior-event 2}
        render (fn [w events n]
                 (:content (last (prompt/conversation-messages scenario w events "hale" {:event-window n}
                                                               conv {:pass 1 :in members}))))
        line (fn [id text to] {:type :agent/said :actor "lord-claudeworth" :id id :round 1
                               :visible-to to :data {:text text}})
        events [(line 1 "older-visible" :all) (line 2 "before-visible" :all)
                (assoc-in (line 3 "opening-line" :all) [:data :conversation] (:id conv))
                (line 4 "private-aside" #{"lord-claudeworth"})
                (line 5 "untagged-interjection" :all)]
        w (assoc-in world [:agents "hale" :notes] [{:round 1 :text "current-record"}])
        user (render w events 3)]
    (testing "even an event without a conversation tag belongs after the records if witnessed during it"
      (is (apply < (map #(str/index-of user %) ["older-visible" "before-visible" "current-record" "opening-line" "untagged-interjection"])))
      (doseq [marker ["older-visible" "before-visible" "opening-line" "untagged-interjection"]]
        (is (= (str/index-of user marker) (str/last-index-of user marker))))
      (is (not (str/includes? user "private-aside"))))
    (testing "a window jump can drop the opening without losing later events or pinning stale records"
      (let [later (render (assoc-in w [:agents "hale" :notes 0 :text] "updated-record")
                          (conj events (line 6 "second-line" :all) (line 7 "last-line" :all)) 3)]
        (is (apply < (map #(str/index-of later %) ["updated-record" "untagged-interjection" "second-line" "last-line"])))
        (doseq [absent ["older-visible" "before-visible" "opening-line" "current-record" "private-aside"]]
          (is (not (str/includes? later absent))))))
    (e/stop-run run)))

(deftest special-instructions-end-the-system-message
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :run-id (str (gensym "prompt-"))})
        world (e/world run)
        scenario (:scenario run)
        system (fn [scenario world] (:content (first (prompt/agent-messages scenario world (e/events run) "hale" {}))))
        own (assoc-in world [:agents "hale" :special-instructions] "Speak only in questions.")
        made (assoc scenario :special-instructions (fn [_ id] (when (= "hale" id) "Keep to the study.")))]
    (testing "none: no heading"
      (is (not (str/includes? (system scenario world) "## Special Instructions"))))
    (testing "the agent's own come last, after the reference"
      (let [s (system scenario own)]
        (is (str/ends-with? s "\n\n## Special Instructions\nSpeak only in questions."))
        (is (< (str/index-of s "## Reference") (str/index-of s "## Special Instructions")))))
    (testing "the scenario's alone"
      (is (str/ends-with? (system made world) "\n\n## Special Instructions\nKeep to the study.")))
    (testing "both: the scenario's appended to the agent's own"
      (is (str/ends-with? (system made own) "\n\n## Special Instructions\nSpeak only in questions.\n\nKeep to the study.")))
    (testing "only the agent's own prompt has them"
      (is (not (str/includes? (:content (first (prompt/agent-messages scenario own (e/events run) "lord-claudeworth" {})))
                              "Speak only in questions."))))
    (e/stop-run run))
  (testing "a spawn spec's (a world file's agent's) are kept on the agent"
    (let [run (e/start-run :household {:llm :mock :offline? true :test? true :run-id (str (gensym "prompt-"))})]
      @(e/spawn! run {:role :guest :name "Iris" :special-instructions "Say little."})
      (is (str/ends-with? (:content (first (prompt/agent-messages (:scenario run) (e/world run) (e/events run) "iris" {})))
                          "## Special Instructions\nSay little."))
      (e/stop-run run))))

(deftest the-gm-view-leaves-out-the-setting-pack
  (let [world {:state {:setting "A house." :setting-pack {:id "test" :positions {:cook {}}}
                       :quotes {}}
               :agents {}}]
    (is (= {:quotes {}} (:state (prompt/default-gm-view world))))))
