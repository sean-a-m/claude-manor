(ns manor.custody-test
  "Custody (manor.core.custody), following so far: who can follow whom, going along
  on walks and journeys, busy followers stopped, those left behind, chains,
  following from a conversation, the view and replay."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.core.occupation :as occupation]
            [manor.test-support :as support]
            [manor.engine.resolve :as resolve]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.core.custody :as custody]
            [manor.narrate :as n]
            [manor.engine.prompt :as prompt]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(defn- start
  "A household run with the earl, the countess and Hale in the dining room."
  [& [opts]]
  (let [run (e/start-run :household (merge {:llm :mock :offline? true :test? true
                                            :run-id (str (gensym "following-"))}
                                           opts))]
    (doseq [id ["lord-claudeworth" "lady-claudeworth" "hale"]]
      @(e/place! run id "dining-room"))
    run))

(defn- act! [run actor tool args]
  (resolve/resolve! run actor (get (a/by-name (:actions run)) tool) args))

(defn- where [run id] (get-in (e/world run) [:agents id :location]))

(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))

(defn- narrated [run t]
  (let [names (n/names (e/world run))]
    (map #(n/describe % names) (of-type run t))))

(defn- replays? [run]
  (= (e/world run) (w/replay (store/read-events (:dir run)))))

(deftest who-can-follow-whom
  (let [run (start)
        world (e/world run)
        reason #(custody/follow-reason %1 %2 {:who %3})]
    (try
      (is (nil? (reason world "hale" "lord-claudeworth")))
      (is (= "you can't follow yourself" (reason world "hale" "hale")))
      (is (= "no one has the id nobody" (reason world "hale" "nobody")))
      (is (= "Briggs is not here" (reason world "hale" "briggs")))
      (let [world (w/apply-event world (custody/started world "hale" "lord-claudeworth"))]
        (is (= "you are already following Lord Claudeworth" (reason world "hale" "lord-claudeworth")))
        (is (= "Hale is following you, so you can't follow them" (reason world "lord-claudeworth" "hale")))
        (let [world (w/apply-event world (custody/started world "lady-claudeworth" "hale"))]
          (is (= "Lady Claudeworth is following you, so you can't follow them"
                 (reason world "lord-claudeworth" "lady-claudeworth"))
              "nor through someone else")))
      (is (some? (reason (assoc-in world [:agents "hale" :physical :movement] {:level :disabled :cause "bound"})
                         "hale" "lord-claudeworth"))
          "someone who can't move can't follow")
      (is (= "you aren't following anyone"
             (:rejected (act! run "hale" "follow-stop" {}))))
      (finally (e/stop-run run)))))

(deftest followers-go-along
  (let [run (start)]
    (try
      (is (:ok (act! run "hale" "follow" {:who "lord-claudeworth"})))
      (is (:ok (act! run "lady-claudeworth" "follow" {:who "hale"})))
      (testing "following is seen, and shown in the view of both"
        (is (= ["Hale follows Lord Claudeworth, to go where they go."
                "Lady Claudeworth follows Hale, to go where they go."]
               (narrated run :agent/following)))
        (is (= #{"lord-claudeworth" "lady-claudeworth" "hale"}
               (:visible-to (first (of-type run :agent/following)))))
        (let [view #(prompt/agent-view (:scenario run) (e/world run) %)]
          (is (= {:id "lord-claudeworth" :name "Lord Claudeworth"} (get-in (view "hale") [:you :following])))
          (is (= [{:id "hale" :name "Hale"}] (get-in (view "lord-claudeworth") [:you :followed-by])))))
      (testing "a walk takes the follower, and their follower, along at once"
        (is (:ok (act! run "lord-claudeworth" "walk" {:to "study"})))
        (is (= ["study" "study" "study"] (map #(where run %) ["lord-claudeworth" "hale" "lady-claudeworth"])))
        (is (= ["Lord Claudeworth goes from Dining room to Study."
                "Hale goes with Lord Claudeworth from Dining room to Study."
                "Lady Claudeworth goes with Hale from Dining room to Study."]
               (narrated run :agent/moved))))
      (testing "a busy follower stops what they're doing; their work is judged on the time done"
        (e/emit! run [(occupation/occupy (e/world run) "hale" "copying letters" 10)])
        (is (:ok (act! run "lord-claudeworth" "walk" {:to "dining-room"})))
        (is (nil? (w/busy (e/world run) "hale")))
        (is (= "Hale is no longer copying letters (interrupted by Lord Claudeworth)."
               (last (narrated run :agent/freed))))
        (is (= "dining-room" (where run "hale") (where run "lady-claudeworth"))))
      (testing "someone asleep is left behind and stops following, and so their follower stays too"
        (e/emit! run [(occupation/occupy (e/world run) "hale" "asleep" 10 {:asleep? true})])
        (is (:ok (act! run "lord-claudeworth" "walk" {:to "study"})))
        (is (= ["study" "dining-room" "dining-room"] (map #(where run %) ["lord-claudeworth" "hale" "lady-claudeworth"])))
        (is (= "Hale can't go with Lord Claudeworth, and stops following them."
               (last (narrated run :agent/stopped-following))))
        (is (nil? (custody/custodian (e/world run) "hale")))
        (is (= "hale" (custody/custodian (e/world run) "lady-claudeworth")) "she still follows Hale"))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest following-ends
  (let [run (start)]
    (try
      (testing "with follow-stop"
        (act! run "hale" "follow" {:who "lord-claudeworth"})
        (is (:ok (act! run "hale" "follow-stop" {})))
        (act! run "lord-claudeworth" "walk" {:to "study"})
        (is (= "dining-room" (where run "hale")))
        (is (= "Hale stops following Lord Claudeworth." (last (narrated run :agent/stopped-following)))))
      (testing "when the follower goes somewhere themselves"
        (act! run "lady-claudeworth" "follow" {:who "hale"})
        (act! run "lady-claudeworth" "walk" {:to "kitchen"})
        (is (nil? (custody/custodian (e/world run) "lady-claudeworth")))
        (act! run "hale" "walk" {:to "study"})
        (is (= "kitchen" (where run "lady-claudeworth"))))
      (testing "when the follower is no longer with them, which only they are told"
        (act! run "hale" "follow" {:who "lord-claudeworth"})
        @(e/place! run "hale" "kitchen")
        (act! run "lord-claudeworth" "walk" {:to "dining-room"})
        (is (= "kitchen" (where run "hale")))
        (let [ev (last (of-type run :agent/stopped-following))]
          (is (= :apart (get-in ev [:data :reason])))
          (is (= #{"hale"} (:visible-to ev)))))
      (testing "following someone else instead stops following the first"
        @(e/place! run "hale" "dining-room")
        @(e/place! run "lady-claudeworth" "dining-room")
        (act! run "hale" "follow" {:who "lord-claudeworth"})
        (is (:ok (act! run "hale" "follow" {:who "lady-claudeworth"})))
        (is (= "lady-claudeworth" (custody/custodian (e/world run) "hale"))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest followers-travel-too
  (let [run (start)]
    (try
      @(e/place! run "lord-claudeworth" "village-green")
      @(e/place! run "hale" "village-green")
      (act! run "hale" "follow" {:who "lord-claudeworth"})
      (testing "a journey of a round arrives within the turn, together"
        (is (:ok (act! run "lord-claudeworth" "travel" {:to "carriage-sweep"})))
        (is (= "carriage-sweep" (where run "lord-claudeworth") (where run "hale"))))
      (testing "a journey of two legs, a call each, together on each"
        (e/emit! run [{:type :space/route-closed :data {:from "carriage-sweep" :to "abbey-gatehouse"} :visible-to :gm}])
        (is (:ok (act! run "lord-claudeworth" "travel" {:to "abbey-gatehouse"})))
        (is (= "village-green" (where run "lord-claudeworth") (where run "hale")))
        (is (:ok (act! run "lord-claudeworth" "travel" {:to "abbey-gatehouse"})))
        (is (= "abbey-gatehouse" (where run "lord-claudeworth") (where run "hale")))
        @(e/place! run "lord-claudeworth" "carriage-sweep")
        @(e/place! run "hale" "carriage-sweep"))
      (testing "a longer journey leaves them both travelling, to arrive together"
        (e/emit! run [{:type :space/route-closed :data {:from "abbey-gatehouse" :to "village-green"} :visible-to :gm}
                      {:type :space/route-opened :data {:from "carriage-sweep" :to "abbey-gatehouse" :travel 3} :visible-to :gm}])
        (is (:ok (act! run "lord-claudeworth" "travel" {:to "abbey-gatehouse"})))
        (let [world (e/world run)]
          (is (= (get-in world [:agents "lord-claudeworth" :travel])
                 (get-in world [:agents "hale" :travel])))
          (is (= "abbey-gatehouse" (get-in world [:agents "hale" :travel :to]))))
        (is (str/starts-with? (last (narrated run :agent/departed))
                              "Hale leaves Carriage sweep with Lord Claudeworth for Abbey gatehouse")))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest the-dead-and-the-helpless
  (let [run (start)]
    (try
      (act! run "hale" "follow" {:who "lord-claudeworth"})
      (testing "an unconscious follower is left behind"
        @(e/afflict! run "hale" {:faculty :consciousness :level :disabled :minutes 60})
        (act! run "lord-claudeworth" "walk" {:to "study"})
        (is (= "dining-room" (where run "hale")))
        (is (= :left-behind (get-in (last (of-type run :agent/stopped-following)) [:data :reason]))))
      (testing "so is a bound one"
        @(e/place! run "lady-claudeworth" "study")
        (act! run "lady-claudeworth" "follow" {:who "lord-claudeworth"})
        @(e/afflict! run "lady-claudeworth" {:faculty :movement :level :disabled :cause "bound hand and foot"})
        (act! run "lord-claudeworth" "walk" {:to "dining-room"})
        (is (= "study" (where run "lady-claudeworth"))))
      (testing "a dead follower stays where they died, and no longer follows anyone"
        @(e/afflict! run "lady-claudeworth" {:faculty :movement :level :normal})
        @(e/place! run "lady-claudeworth" "dining-room")
        (act! run "lady-claudeworth" "follow" {:who "lord-claudeworth"})
        @(e/afflict! run "lady-claudeworth" {:died "a fall"})
        (act! run "lord-claudeworth" "walk" {:to "study"})
        (is (= "dining-room" (where run "lady-claudeworth")))
        (is (nil? (custody/custodian (e/world run) "lady-claudeworth")))
        (is (empty? (custody/people-in-custody (e/world run) "lord-claudeworth"))))
      (testing "following a dead leader doesn't count: not in the view, and no follow-stop"
        @(e/place! run "hale" "study")
        @(e/afflict! run "hale" {:faculty :consciousness :level :normal})
        (act! run "hale" "follow" {:who "lord-claudeworth"})
        @(e/afflict! run "lord-claudeworth" {:died "a stroke"})
        (is (nil? (custody/custodian (e/world run) "hale")))
        (is (nil? (get-in (prompt/agent-view (:scenario run) (e/world run) "hale") [:you :following])))
        (is (= "you aren't following anyone" (:rejected (act! run "hale" "follow-stop" {})))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(defn- come-along
  "A policy: the earl asks Hale to come to the study, then walks there; in
  the conversation Hale follows him and answers; other turns pass."
  [{:keys [agent-id role step conversation used]}]
  (cond (= role :gm) {:tool :done}
        conversation (cond (= agent-id "lord-claudeworth") {:tool :end-conversation}
                           (not (some #{"follow"} used)) {:tool :follow :args {:who "lord-claudeworth"}}
                           :else {:tool :reply :args {:text "At once, my lord."}})
        (and (= agent-id "lord-claudeworth") (= 0 step))
        {:tool :converse :args {:with ["hale"] :text "Come with me to the study, Hale."}}
        (and (= agent-id "lord-claudeworth") (= 1 step)) {:tool :walk :args {:to "study"}}
        :else {:tool :pass}))

(deftest following-from-a-conversation
  (let [run (start {:llm :mock :llm-impl (llm/mock come-along)})]
    (try
      (e/step! run)
      (is (= :idle (e/wait-idle run 60000)))
      (testing "follow is offered in a speaking turn, and Hale goes along when the earl walks after it"
        (is (some #(= :follow (:name %)) ((:speaking-actions (:scenario run)) (e/world run) "hale" nil)))
        (is (= "study" (where run "hale")))
        (is (< (:id (first (of-type run :agent/following)))
               (:id (first (of-type run :conversation/ended)))
               (:id (first (filter #(= "hale" (:actor %)) (of-type run :agent/moved)))))))
      (is (empty? (of-type run :action/forfeited)))
      (is (replays? run))
      (finally (e/stop-run run)))))

(defn- asking-along
  "A policy: the earl asks Hale and the countess along with a word, then
  walks to the study; Hale comes, with a word; the countess gets the
  asking's own mock answer (she stays). Other turns pass."
  [{:keys [agent-id role step asked]}]
  (cond (= role :gm) {:tool :done}
        asked (if (= agent-id "hale") {:tool :come-along :args {:text "At once, my lord."}} (:mock asked))
        (and (= agent-id "lord-claudeworth") (= 0 step))
        {:tool :ask-along :args {:who ["hale" "lady-claudeworth"] :text "To the study, both of you."}}
        (and (= agent-id "lord-claudeworth") (= 1 step)) {:tool :walk :args {:to "study"}}
        :else {:tool :pass}))

(deftest asking-someone-along
  (let [run (start {:llm :mock :llm-impl (llm/mock asking-along)})]
    (try
      (e/step! run)
      (is (= :idle (e/wait-idle run 60000)))
      (testing "each person asked answers within the asker's turn, before he walks"
        (is (= "lord-claudeworth" (custody/custodian (e/world run) "hale")))
        (is (= "study" (where run "lord-claudeworth") (where run "hale")))
        (is (= "dining-room" (where run "lady-claudeworth")))
        (is (< (:id (first (of-type run :agent/asked-along)))
               (:id (first (of-type run :agent/following)))
               (:id (first (of-type run :agent/stayed-behind)))
               (:id (first (filter #(= "hale" (:actor %)) (of-type run :agent/moved)))))))
      (testing "what was asked and answered is narrated, the words said aloud"
        (is (= ["Lord Claudeworth asks Hale and Lady Claudeworth to come along."] (narrated run :agent/asked-along)))
        (is (= ["Lady Claudeworth doesn't go along with Lord Claudeworth."] (narrated run :agent/stayed-behind)))
        (is (= ["To the study, both of you." "At once, my lord."]
               (map #(get-in % [:data :text]) (of-type run :agent/said)))))
      (testing "the asker's reply is what he saw of the answers"
        (let [reply (->> (store/read-llm (:dir run))
                         (filter #(= "lord-claudeworth" (:agent %)))
                         (mapcat :replies)
                         (map :content)
                         (filter #(str/includes? (str %) "follows Lord Claudeworth"))
                         first)]
          (is (some? reply))
          (is (str/includes? (str reply) "Lady Claudeworth doesn't go along"))))
      (testing "the answers are logged as the asked person's own calls"
        (is (= #{"hale" "lady-claudeworth"}
               (set (map :agent (filter :asked (store/read-llm (:dir run))))))))
      (is (empty? (of-type run :action/forfeited)))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest who-can-be-asked-along
  (let [run (start)
        world (e/world run)
        reason #(custody/ask-reason %1 %2 {:who %3})]
    (try
      (is (nil? (reason world "lord-claudeworth" ["hale" "lady-claudeworth"])))
      (is (= "you can't ask yourself along" (reason world "hale" ["hale"])))
      (is (= "Briggs is not here" (reason world "hale" ["briggs"])))
      (is (= "name each person in who only once" (reason world "hale" ["lord-claudeworth" "lord-claudeworth"])))
      (let [world (w/apply-event world (custody/started world "hale" "lord-claudeworth"))]
        (is (= "Hale already goes where you go" (reason world "lord-claudeworth" ["hale"])))
        (is (str/starts-with? (reason world "hale" ["lord-claudeworth"]) "you are following Lord Claudeworth")))
      (testing "it is offered on a turn and on a line, and a single id is accepted"
        (let [ask-along (get (a/by-name (:actions run)) "ask-along")]
          (is (= :ask (a/kind ask-along)))
          (is (= {:args {:who ["hale"]}} (a/decode-args ask-along "{\"who\": \"hale\"}")))
          (is (some #(= :ask-along (:name %)) ((:speaking-actions (:scenario run)) world "hale" nil)))))
      (finally (e/stop-run run)))))

(defn- asking-on-a-line
  "A policy: the earl draws Hale into conversation and asks him along on
  his own line; Hale comes."
  [{:keys [agent-id role step conversation asked used]}]
  (cond (= role :gm) {:tool :done}
        asked {:tool :come-along}
        conversation (cond (not= agent-id "lord-claudeworth") {:tool :reply :args {:text "My lord?"}}
                           (not (some #{"ask-along"} used)) {:tool :ask-along :args {:who ["hale"]}}
                           :else {:tool :end-conversation})
        (and (= agent-id "lord-claudeworth") (= 0 step))
        {:tool :converse :args {:with ["hale"] :text "A word, Hale."}}
        :else {:tool :pass}))

(deftest asking-along-from-a-conversation
  (let [run (start {:llm :mock :llm-impl (llm/mock asking-on-a-line)})]
    (try
      (e/step! run)
      (is (= :idle (e/wait-idle run 60000)))
      (is (= "lord-claudeworth" (custody/custodian (e/world run) "hale")))
      (is (< (:id (first (of-type run :agent/following)))
             (:id (first (of-type run :conversation/ended)))))
      (is (empty? (of-type run :action/forfeited)))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest the-village-move-takes-followers-along
  (let [run (e/start-run :village {:llm :mock :offline? true :test? true :run-id (str (gensym "custody-village-"))})]
    (try
      @(e/place! run "ana" "square")
      @(e/place! run "bruno" "square")
      (e/emit! run [(custody/started (e/world run) "bruno" "ana")])
      (testing "a move of a round takes the follower along"
        (is (:ok (act! run "ana" "move" {:to "market"})))
        (is (= "market" (where run "ana") (where run "bruno")))
        (is (= "Bruno goes with Ana from Village square to Market." (last (narrated run :agent/moved)))))
      (testing "a longer move leaves them both travelling, to arrive together"
        @(e/place! run "ana" "square")
        @(e/place! run "bruno" "square")
        (is (:ok (act! run "ana" "move" {:to "lisbon"})))
        (is (= (get-in (e/world run) [:agents "ana" :travel])
               (get-in (e/world run) [:agents "bruno" :travel]))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-party
  (let [run (start)]
    (try
      (act! run "hale" "follow" {:who "lord-claudeworth"})
      (act! run "lady-claudeworth" "follow" {:who "hale"})
      (let [world (e/world run)
            world (assoc world :items {"watch" {:id "watch" :name "Watch" :custodian "lady-claudeworth"}})]
        (testing "the people in custody, and in theirs in turn, and the things any of them carry"
          (is (= {:people ["hale" "lady-claudeworth"] :things ["watch"]} (custody/party world "lord-claudeworth"))))
        (testing "a custodian that is a thing is read as an id, though nobody can follow one yet"
          (let [world (assoc-in world [:agents "hale" :custodian] "watch")]
            (is (= "watch" (custody/custodian world "hale")))
            (is (= ["hale" "lady-claudeworth"] (:people (custody/party world "watch")))))))
      (finally (e/stop-run run)))))
