(ns manor.plain-cases-test
  "The interpreter cases harness (manor.tools.plain-cases): the cases file
  loads and every situation sets up, a case is played through the real
  driver with a scripted interpreter, chains see the world the earlier
  calls left, and the structural checks and comparison."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.format :as fmt]
            [manor.io.llm :as llm]
            [manor.tools.plain-cases :as pc]
            [manor.tools.plain-cases-report :as rep]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(defn- scripted-interpreter
  "An interpreter LLM that answers every request with `calls` ([tool args])
  and `text`."
  [calls text]
  (reify llm/LLM
    (complete [_ _]
      (let [tcs (map-indexed (fn [i [t args]] {:id (str "c" i) :name t :arguments (fmt/->json args)}) calls)]
        {:message (cond-> {:role "assistant" :content text}
                    (seq tcs) (assoc :tool_calls (mapv (fn [{:keys [id name arguments]}]
                                                         {:id id :type "function" :function {:name name :arguments arguments}})
                                                       tcs)))
         :content text
         :tool-calls (vec tcs)
         :thoughts "thinking"
         :usage {:prompt-tokens 100 :completion-tokens 10 :cost 0.001}}))))

(def cases-data (pc/load-cases))

(defn- case-of [id] (first (filter #(= id (:id %)) (:cases cases-data))))

(defn- play [id calls text opts]
  (pc/play-case cases-data (case-of id) (str "pc-test/" id "-" (random-uuid))
                (merge {:interpreter-llm (scripted-interpreter calls text)} opts)))

(deftest the-cases-file-is-well-formed
  (let [{:keys [situations cases]} cases-data]
    (is (<= 40 (count cases) 90))
    (is (apply distinct? (map :id cases)) "ids are unique")
    (doseq [{:keys [id situation agent says kind expect-by]} cases]
      (is (contains? situations situation) id)
      (is (and (string? agent) (string? says) (keyword? kind)) id)
      (is (every? pc/approaches (keys expect-by)) id))))

(deftest every-situation-sets-up
  (doseq [[sit c] (into {} (map (juxt :situation identity)) (:cases cases-data))]
    (let [r (play (:id c) [["pass" {}]] nil {})]
      (is (nil? (:error r)) (str sit ": " (:error r))))))

(deftest a-case-is-played-through-the-driver
  (testing ":first: only the first call is carried out, and the checks see it"
    (let [c (case-of "go-then-ask")
          r (play "go-then-ask" [["walk" {:to "kitchen"}] ["converse" {:with ["mr-fenwick"] :text (:quote c)}]] nil
                  {:plain-calls :first})
          checked (pc/checked c :first r)]
      (is (= ["walk"] (mapv :tool (pc/effective-calls r))))
      (is (= [true false] (mapv :carried? (:calls r))))
      (is (= ["thinking"] (:thoughts r)))
      (is (str/includes? (:feedback r) "`walk"))
      (is (= 0.001 (:cost r)))
      (is (:pass? checked) (pr-str (:checks checked)))
      (is (not (:pass? (pc/checked c :chain r))) "the chain expects the conversation too")))
  (testing ":chain: the conversation is started in the kitchen the walk reached"
    (let [c (case-of "go-then-ask")
          r (play "go-then-ask" [["walk" {:to "kitchen"}] ["converse" {:with ["mr-fenwick"] :text (:quote c)}]] nil
                  {:plain-calls :chain})
          checked (pc/checked c :chain r)]
      (is (= ["walk" "converse"] (mapv :tool (pc/effective-calls r))))
      (is (not (str/starts-with? (:reply (second (:calls r))) "rejected")))
      (is (:pass? checked) (pr-str (:checks checked)))))
  (testing "a question back: no call, the text is the feedback"
    (let [r (play "topic-larder" [] "What do you ask him?" {})
          checked (pc/checked (case-of "topic-larder") :first r)]
      (is (empty? (:calls r)))
      (is (= ["What do you ask him?"] (:texts r)))
      (is (:pass? checked)))))

(deftest checks-are-on-structure
  (let [result (fn [& calls] {:calls (mapv (fn [[t args]] {:tool t :args args :reply "ok" :carried? true :mistake? false}) calls)})]
    (testing "verbatim is string equality with the case's quote, surrounding quotes aside"
      (is (every? :pass? (pc/check-result {:verbatim {"say" :text}} "Hello there." (result ["say" {:text "\"Hello there.\""}]))))
      (is (not-every? :pass? (pc/check-result {:verbatim {"say" :text}} "Hello there." (result ["say" {:text "Hello there, sir."}])))))
    (testing "args: equal, one of a set, or all of a vector"
      (is (every? :pass? (pc/check-result {:args {"travel" {:to #{"village" "village-green"}}}} nil (result ["travel" {:to "village"}]))))
      (is (every? :pass? (pc/check-result {:args {"spend-time" {:on ["ledger"]}}} nil (result ["spend-time" {:on ["ledger" "parlour-table"]}]))))
      (is (not-every? :pass? (pc/check-result {:args {"walk" {:to "kitchen"}}} nil (result ["walk" {:to "larder"}])))))
    (testing "no-call, first, sequence and never"
      (is (every? :pass? (pc/check-result {:no-call :required} nil (result))))
      (is (not-every? :pass? (pc/check-result {} nil (result))) "something must be done by default")
      (is (every? :pass? (pc/check-result {:no-call :allowed :first #{"walk"}} nil (result))))
      (is (every? :pass? (pc/check-result {:sequence [#{"walk"} #{"say" "converse"}]} nil (result ["walk" {}] ["say" {}]))))
      (is (not-every? :pass? (pc/check-result {:sequence [#{"walk"}]} nil (result ["walk" {}] ["say" {}]))))
      (is (not-every? :pass? (pc/check-result {:never #{"take"}} nil
                                              {:calls [{:tool "take" :carried? false :mistake? false}]}))
          "never counts calls proposed, even when not carried out"))
    (testing "expectations per approach are merged over the common ones"
      (is (= {:first #{"walk"} :max-calls 1 :verbatim {"converse" :text} :args {"converse" {:with ["mr-fenwick"]}}}
             (pc/expectations (case-of "go-then-ask") :first)))
      (is (= :required (:no-call (pc/expectations (case-of "go-then-ask") :refuse)))))))

(deftest a-suite-is-written-and-compared
  (let [run #(pc/run-suite {:approach % :only ["wait-plain" "go-then-ask"] :label (str "test-" (name %))
                            :interpreter-llm (scripted-interpreter [["walk" {:to "kitchen"}] ["pass" {}]] nil)})
        a (run :first)
        b (run :chain)]
    (is (= 2 (get-in a [:summary :total :runs])))
    (is (= :chain (get-in b [:suite :approach])))
    (is (str/includes? (rep/report a) "## Cases"))
    (let [text (rep/compare-report a b)]
      (is (str/includes? text "| **total** |"))
      (is (str/includes? text "go-then-ask")))))
