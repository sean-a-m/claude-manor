(ns manor.written-text-test
  "Reading and writing on things (manor.judging.read,
  docs/archived/written-text-design.md): `write` adds words to a thing or makes the
  world's blank; `read` shows them, or for a thing with none asks the reader
  judge once and keeps its summary; words are never shown elsewhere, never
  lost to housekeeping, never divided. In the hamlet test world, Ada and
  Ben in the hall."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.core.items :as items]
            [manor.core.items.views :as item-views]
            [manor.engine :as e]
            [manor.engine.prompt :as prompt]
            [manor.engine.turn :as turn]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.judging.read :as reading]
            [manor.judging.scene :as item-judge]
            [manor.judging.scene.verdict :as scene-verdict]
            [manor.narrate :as n]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)
(use-fixtures :each (partial support/with-structured-attempts 4))

(def things
  [{:id "letter" :name "Letter" :desc "A folded letter." :custodian "ada"}
   {:id "ledger" :name "Ledger" :desc "The household's account book." :place "hall"}
   {:id "slate" :name "Slate" :desc "A kitchen slate." :place "hall" :fixed? true}])

(defn- start [& [opts]]
  (let [run (e/start-run :hamlet (merge {:llm :mock :test? true :run-id (str (gensym "written-"))} opts))]
    (e/emit! run (items/init-events things))
    run))

(defn- by-name [run] (a/by-name (:actions run)))

(defn- call!
  "One tool call by `actor` in a fresh turn state (or `st`): the turn state after it."
  ([run actor tool args] (call! run actor tool args {:finals [] :queries 0 :used [] :replies []}))
  ([run actor tool args st]
   (turn/handle-call run actor (by-name run) {:max-queries 20}
                     (assoc st :replies []) {:id "c" :name (name tool) :arguments args})))

(defn- reply [st] (:content (last (:replies st))))
(defn- item [run id] (items/item (e/world run) id))
(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))
(defn- replays? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))

(def never
  "An LLM that must not be called."
  (reify llm/LLM (complete [_ _] (throw (ex-info "no model call expected" {})))))

(deftest writing-and-reading
  (let [run (start {:llm-impl never})]
    (try
      (testing "write on a thing carried; the reply names it"
        (let [st (call! run "ada" :write {:text "Dear Mother, all is well."  :item "letter"})]
          (is (= "Written on the letter (letter)." (reply st)))
          (is (= "Dear Mother, all is well." (:text (item run "letter"))))
          (testing "once a turn"
            (is (str/includes? (reply (call! run "ada" :write {:text "More." :item "letter"} st)) "only once per turn")))))
      (testing "a second write adds after what's there"
        (call! run "ada" :write {:text "Your loving Ada." :item "letter"})
        (is (= "Dear Mother, all is well.\n\nYour loving Ada." (:text (item run "letter")))))
      (testing "reading it is free and shows the words exactly"
        (let [st (call! run "ada" :read {:item "letter"})]
          (is (= 0 (:queries st)))
          (is (= "The letter (letter): it reads:\nDear Mother, all is well.\n\nYour loving Ada." (reply st)))))
      (testing "others see the writing and the reading, never the words"
        (let [lines (map #(n/describe % (n/names (e/world run))) (concat (of-type run :item/written) (of-type run :item/read)))]
          (is (= ["Ada writes on the letter." "Ada writes on the letter." "Ada reads the letter."] lines))
          (is (every? #(contains? (:visible-to %) "ben") (of-type run :item/written)))))
      (testing "views and look never show the words"
        (let [world (e/world run)]
          (is (not (str/includes? (pr-str (prompt/agent-view (:scenario run) world "ada")) "Dear Mother")))
          (is (not (str/includes? (pr-str (prompt/agent-view (:scenario run) world "ben")) "Dear Mother")))
          (is (not (str/includes? (pr-str (item-views/look world "ben")) "Dear Mother")))))
      (testing "a fixed thing here can be written on; something out of reach can't"
        (call! run "ben" :write {:text "Coal Tuesday." :item "slate"})
        (is (= "Coal Tuesday." (:text (item run "slate"))))
        (is (str/includes? (reply (call! run "ben" :write {:text "x" :item "nothing"})) "no item with id nothing"))
        (is (not (str/includes? (pr-str (item-views/look (e/world run) "ada")) "Coal Tuesday"))))
      (testing "too long for what's left on it"
        (let [long-text (apply str (repeat 1990 "a"))]
          (is (str/includes? (reply (call! run "ben" :write {:text long-text :item "slate"})) "room for only 1985 more characters"))))
      (testing "name only for a new thing"
        (is (str/includes? (reply (call! run "ben" :write {:text "x" :item "slate" :name "Note"})) "name is only for a new thing")))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest writing-on-a-fresh-sheet
  (let [run (start {:llm-impl never})]
    (try
      (testing "the default blank, carried and owned by the writer"
        (let [st (call! run "ben" :write {:text "Gone to the farm."})
              it (item run "note")]
          (is (= "Written on the note (note)." (reply st)))
          (is (= {:name "Note" :desc "A sheet of paper." :custodian "ben" :owner "ben" :text "Gone to the farm."}
                 (select-keys it [:name :desc :custodian :owner :text])))
          (is (= "Ben writes the note." (n/describe (last (of-type run :item/written)) (n/names (e/world run)))))))
      (testing "named"
        (call! run "ada" :write {:text "Dear Sir," :name "Letter to the vicar"})
        (is (= "Dear Sir," (:text (item run "letter-to-the-vicar")))))
      (testing "a world's own blank"
        (let [world (assoc-in (e/world run) [:state :writing-blank] {:name "Tablet" :desc "A wax tablet."})]
          (is (= {:name "Tablet" :desc "A wax tablet."} (items/writing-blank world)))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest reading-something-unwritten-asks-the-judge-once
  (let [calls (atom [])
        llm (llm/mock (fn [ctx]
                        (swap! calls conj ctx)
                        (if (= :items/read (:task ctx))
                          {:tool :read :args {:summary "Columns of the household's accounts, the last entry a week old."}}
                          (throw (ex-info "unexpected call" {})))))
        run (start {:llm-impl llm})]
    (try
      (let [st (call! run "ada" :read {:item "ledger"})]
        (is (= 1 (:queries st)) "a judged read is a query")
        (is (= "The ledger (ledger): Columns of the household's accounts, the last entry a week old." (reply st)))
        (is (= "Columns of the household's accounts, the last entry a week old." (:summary-cache (item run "ledger")))))
      (testing "the judge sees the reader's whole record and the thing"
        (let [{:keys [messages]} (reading/read-request (e/world run) "ada" {:item "ledger"} (e/events run))
              user (:content (second messages))]
          (is (str/includes? user "An early riser who likes things orderly."))
          (is (str/includes? user "The household's account book."))))
      (testing "later reads are free and the same, for anyone"
        (let [st (call! run "ben" :read {:item "ledger"})]
          (is (= 0 (:queries st)))
          (is (str/includes? (reply st) "Columns of the household's accounts")))
        (is (= 1 (count (filter #(= :items/read (:task %)) @calls)))))
      (testing "words written on it later come after the summary"
        (call! run "ada" :write {:text "Coals, 4s." :item "ledger"})
        (is (= "The ledger (ledger): Columns of the household's accounts, the last entry a week old.\n\nWritten on it besides:\nCoals, 4s."
               (reply (call! run "ben" :read {:item "ledger"})))))
      (testing "the summary is never shown in views"
        (is (not (str/includes? (pr-str (prompt/agent-view (:scenario run) (e/world run) "ben")) "Columns"))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-failed-reader-judge-changes-nothing
  (let [run (start {:llm-impl (llm/mock (fn [_] {:tool :read :args {}}))})]
    (try
      (let [st (call! run "ada" :read {:item "ledger"})]
        (is (= "You can't make out what it says." (reply st)))
        (is (nil? (:summary-cache (item run "ledger"))))
        (is (empty? (of-type run :item/read))))
      (finally (e/stop-run run)))))

(deftest reading-needs-sight-and-reach
  (let [run (start {:llm-impl never})]
    (try
      (is (str/includes? (reply (call! run "ben" :read {:item "letter"})) "isn't here or carried by you")
          "Ada's letter is in her keeping")
      (finally (e/stop-run run)))))

(deftest written-things-survive-housekeeping
  (let [letter {:id "letter" :name "Letter" :desc "A folded letter." :custodian "ada" :consumable? true :text "Dear Mother,"}]
    (testing "never folded into stock or cleared by the steward"
      (is (not (items/absorbable? letter)))
      (is (not (items/clearable? letter))))
    (testing "never divided"
      (let [world (-> (w/replay [])
                      (assoc :items {"letter" letter}))]
        (is (= {:problem "the Letter can't be divided"}
               (items/split-part world "letter" {:amount "half"} {:amount "half"})))))
    (testing "shown to the scene judge as written, never its words"
      (is (= [{:id "letter" :name "Letter" :desc "A folded letter." :consumable true :written true}]
             (item-judge/judged-json [letter]))))
    (testing "a world file may start a thing with words on it, and set its blank"
      (is (empty? (items/problems [(-> letter (dissoc :custodian) (assoc :place "hall"))] {:places #{"hall"} :holders #{}})))
      (is (seq (items/problems [(-> letter (dissoc :custodian) (assoc :place "hall" :text ""))] {:places #{"hall"} :holders #{}})))
      (is (some? (items/writing-blank-problem {:name ""})))
      (is (nil? (items/writing-blank-problem {:name "Tablet" :desc "A wax tablet."}))))))

(deftest written-things-may-be-destroyed-on-purpose
  (let [run (start {:llm-impl never})]
    (try
      (call! run "ada" :write {:text "Burn this." :item "letter"})
      (let [world (e/world run)
            letter (item run "letter")
            room (assoc (select-keys (get-in world [:space :locations "hall"]) [:id :name :aspects]) :room? true)
            things [room letter]]
        (testing "work may destroy it"
          (is (nil? (:error (scene-verdict/checked-verdict world {:gone [{:thing "letter" :fate "burnt in the grate"}] :summary "s"}
                                                        things [] false)))))
        (testing "never kept as an aspect: its words would be lost"
          (is (str/includes? (str (:error (scene-verdict/checked-verdict world {:gone [{:thing "letter" :fate "f" :on "hall" :aspect :state :value "ash"}]
                                                                             :summary "s"}
                                                                      things [] false)))
                             "has writing on it")))
        (testing "housekeeping never clears it"
          (is (some? (:error (scene-verdict/checked-verdict world {:gone [{:thing "letter" :fate "tidied"}] :summary "s"}
                                                         things [] true))))))
      (finally (e/stop-run run)))))

