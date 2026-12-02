(ns manor.taking-people-test
  "Taking people (manor.core.custody, phase 2 of docs/custody-design.md)
  in the burglary fixture world, with mock judges: take-hold, moving with
  the people taken (walk and travel), their refusals, getting away through
  act-on's moved, letting go with put-down, a helpless custodian, carrying
  the unconscious and the dead, leaving the map, hibernation, the judge's
  checks on moved people, and replay."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.core.custody :as custody]
            [manor.core.items :as items]
            [manor.judging.scene :as judge]
            [manor.core.items.views :as item-views]
            [manor.core.items.work :as work]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.space :as space]
            [manor.narrate :as n]
            [manor.engine.prompt :as prompt]
            [manor.prompts :as prompts]
            [manor.ruleset.hibernation :as hibernation]
            [manor.scenarios.burglary :as burglary]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(defn- start [& [opts]]
  (e/start-run :burglary (merge {:llm :mock :offline? true :test? true
                                 :run-id (str (gensym "taking-people-"))} opts)))

(defn- stop! [run]
  (e/stop-run run)
  (is (.awaitTermination ^java.util.concurrent.ExecutorService (:exec run)
                         10 java.util.concurrent.TimeUnit/SECONDS)))

(defn- act! [run actor tool args]
  (resolve/resolve! run actor (get (a/by-name (:actions run)) tool) args))

(defn- where [run id] (get-in (e/world run) [:agents id :location]))
(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))
(defn- narrated [run t]
  (let [names (n/names (e/world run))]
    (map #(n/describe % names) (of-type run t))))
(defn- replays? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))
(defn- view [run id] (prompt/agent-view (:scenario run) (e/world run) id))

(defn- phrase
  "The custody template custody/`file`.md as the world fills it for `person`
  in `custodian`'s custody (ids), with the pronouns of `pronouns-of`."
  [run file person custodian pronouns-of]
  (let [world (e/world run)]
    (prompts/render world (str "custody/" file ".md")
                    (merge (custody/pronouns world pronouns-of)
                           {:person (:name (w/agent world person)) :custodian (:name (w/agent world custodian))
                            :person-id person :custodian-id custodian}))))

(defn- moved-line
  "The narration of `person` going with `custodian` (ids) from one place to
  another (names), from the template custody/`file`.md."
  [run file person custodian from to]
  (let [world (e/world run)]
    (prompts/render world (str "custody/" file ".md")
                    {:person (:name (w/agent world person)) :custodian (:name (w/agent world custodian))
                     :from from :to to})))

(defn- with-judge
  "A mock policy: `judge-fn` for the judge (falling back to the burglary
  mock), the default mock steward, the GM done, everyone else passing."
  [judge-fn]
  (llm/mock (fn [{:keys [role] :as ctx}]
              (case role
                :judge (or (judge-fn ctx) (burglary/mock-judge ctx))
                :gm {:tool :done}
                {:tool :pass}))))

(deftest taking-someone-and-going-with-them
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (testing "take-hold is offered with act-on, is final and judged, and puts Slade in Will's charge"
        (is (= :final (a/kind (get (a/by-name (:actions run)) "take-hold"))))
        (is (:ok (act! run "will" "take-hold" {:of ["slade"] :doing "seizing him by the collar"})))
        (let [world (e/world run)
              [acted] (of-type run :person/acted-on)]
          (is (= [{:person "slade" :custodian "will"}] (get-in acted [:data :moved])))
          (is (str/includes? (first (narrated run :person/acted-on)) (phrase run "moved-to" "slade" "will" "will")))
          (is (custody/taken? world "slade"))
          (is (= ["slade"] (custody/taken-by world "will")))
          (is (= :taken (custody/link world "slade")))))
      (testing "both see it in their views, in fixed phrases"
        (is (= (phrase run "you-taken" "slade" "will" "will") (get-in (view run "slade") [:you :taken])))
        (is (= [(phrase run "you-have-taken" "slade" "will" "slade")] (get-in (view run "will") [:you :in-your-charge])))
        (let [slade (first (filter #(= "slade" (:id %)) (get-in (view run "will") [:location :people-here])))]
          (is (= (phrase run "with-taken" "slade" "will" "will") (:with slade))))
        (is (= [(phrase run "has-taken" "slade" "will" "will")]
               (:charge (first (filter #(= "Will" (:name %)) (:people (item-views/look (e/world run) "slade"))))))))
      (testing "taking him again, or a thing, is refused before judging"
        (is (= "you already have Slade" (:rejected (act! run "will" "take-hold" {:of ["slade"] :doing "holding on"}))))
        (is (str/includes? (:rejected (act! run "will" "take-hold" {:of ["brass-candlestick"] :doing "grabbing it"})) "use `take`")))
      (testing "Slade can't walk, travel or follow, and is told who has him and to use act-on"
        (doseq [[tool args] [["walk" {:to "entrance-hall"}] ["travel" {:to "village-green"}] ["follow" {:who "ivy"}]]]
          (let [reason (:rejected (act! run "slade" tool args))]
            (is (str/includes? reason (phrase run "refused-taken" "slade" "will" "will")) tool))))
      (testing "where Will walks, Slade goes, asleep or not"
        (is (:ok (act! run "will" "walk" {:to "entrance-hall"})))
        (is (= "entrance-hall" (where run "slade")))
        (is (= (moved-line run "moved-taken" "slade" "will" "Dining room" "Entrance hall") (last (narrated run :agent/moved))))
        (e/emit! run [(occupation/occupy (e/world run) "slade" "asleep" 10 {:asleep? true})])
        (is (:ok (act! run "will" "walk" {:to "carriage-sweep"})))
        (is (= "carriage-sweep" (where run "slade")))
        (is (nil? (w/busy (e/world run) "slade")) "he wakes"))
      (testing "and travels with him: a round's journey, then a longer one, arriving together"
        (is (:ok (act! run "will" "travel" {:to "village-green"})))
        (is (= "village-green" (where run "slade")))
        (e/emit! run [{:type :space/route-opened :visible-to :gm :data {:from "carriage-sweep" :to "village-green" :travel 2}}])
        (is (:ok (act! run "will" "travel" {:to "carriage-sweep"})))
        (is (= (get-in (e/world run) [:agents "will" :travel]) (get-in (e/world run) [:agents "slade" :travel])))
        (is (= :taken (get-in (last (of-type run :agent/departed)) [:data :as])))
        (is (custody/taken? (e/world run) "slade") "still in his charge on the road"))
      (is (replays? run))
      (finally (stop! run)))))

(deftest getting-away-and-letting-go
  (let [run (start {:llm-impl (with-judge (fn [{:keys [job]}]
                                            (when (and (= "slade" (:actor job)) (= ["will"] (:people job)))
                                              {:tool :judge :args {:summary "Slade twisted free of Will."
                                                                   :moved [{:item "slade" :to "place"}]}})))})]
    (try
      @(e/place! run "will" "dining-room")
      (act! run "will" "take-hold" {:of ["slade"] :doing "seizing him"})
      (testing "Slade gets away with act-on, whose moved frees him"
        (is (:ok (act! run "slade" "act-on" {:on ["will"] :doing "twisting free of his grip"})))
        (is (= {:person "slade" :from "will"} (first (get-in (last (of-type run :person/acted-on)) [:data :moved]))))
        (is (str/includes? (last (narrated run :person/acted-on)) (phrase run "moved-free" "slade" "will" "will")))
        (is (not (custody/taken? (e/world run) "slade")))
        (is (:ok (act! run "slade" "walk" {:to "entrance-hall"}))))
      (testing "put-down lets go of someone taken, judged and ending the turn; of a thing, it stays free"
        @(e/place! run "slade" "dining-room")
        (act! run "will" "take-hold" {:of ["slade"] :doing "seizing him again"})
        (let [put-down (get (a/by-name (:actions run)) "put-down")]
          (is (= :final (a/kind put-down (e/world run) "slade" {:item "slade"})))
          (is (= :free (a/kind put-down (e/world run) "slade" {:item "jewel-case"}))))
        (let [letting-go (phrase run "letting-go" "slade" "will" "will")]
          (is (str/includes? (:reply (act! run "will" "put-down" {:item "slade"})) letting-go))
          (is (not (custody/taken? (e/world run) "slade")))
          (is (= letting-go (get-in (last (of-type run :person/acted-on)) [:data :doing]))))
        (is (:ok (act! run "slade" "put-down" {:item "sack"})))
        (is (= "dining-room" (:place (items/item (e/world run) "sack")))))
      (testing "someone not taken isn't put down: a follower stops with follow-stop"
        (is (:ok (act! run "ivy" "follow" {:who "will"})))
        (is (str/includes? (:rejected (act! run "will" "put-down" {:item "ivy"})) "follow-stop"))
        (is (str/includes? (:rejected (act! run "will" "put-down" {:item "slade"})) "you don't have Slade")))
      (is (replays? run))
      (finally (stop! run)))))

(deftest a-helpless-custodian-no-longer-binds
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (act! run "will" "take-hold" {:of ["slade"] :doing "seizing him"})
      (testing "a sleeping custodian still has him"
        (e/emit! run [(occupation/occupy (e/world run) "will" "asleep" 10 {:asleep? true})])
        (is (:rejected (act! run "slade" "walk" {:to "entrance-hall"})))
        (e/emit! run [(occupation/free (e/world run) "will")]))
      (testing "an unconscious one doesn't: Slade walks away, and the custody ends"
        @(e/afflict! run "will" {:faculty :consciousness :level :disabled :minutes 60})
        (is (:ok (act! run "slade" "walk" {:to "entrance-hall"})))
        (is (= "dining-room" (where run "will")))
        (is (nil? (custody/custodian (e/world run) "slade")))
        (is (= (phrase run "got-away" "slade" "will" "will") (last (narrated run :agent/stopped-following)))))
      (is (replays? run))
      (finally (stop! run)))))

(deftest carrying-the-unconscious-and-the-dead
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (testing "the dead can be taken, and carried with what they had on them"
        (is (:ok (act! run "will" "take-hold" {:of ["albert"] :doing "lifting the body"})))
        (is (= :body (custody/link (e/world run) "albert")))
        (is (= [(phrase run "you-have-body" "albert" "will" "albert")] (get-in (view run "will") [:you :in-your-charge])))
        (is (:ok (act! run "will" "walk" {:to "entrance-hall"})))
        (let [world (e/world run)]
          (is (= "entrance-hall" (where run "albert")))
          (is (= (moved-line run "moved-body" "albert" "will" "Dining room" "Entrance hall") (last (narrated run :agent/moved))))
          (is (contains? (physical/dead-at world "entrance-hall") "albert"))
          (is (empty? (physical/dead-at world "dining-room")))
          (is (not (contains? (custody/party world "will") "albert")))
          (is (some #{"pantry-keys"} (:things (custody/party world "will"))) "his keys go with him")
          (is (= "albert" (:custodian (items/item world "pantry-keys"))))
          (let [body (first (filter #(= "Albert" (:name %)) (:people (item-views/look world "will"))))]
            (is (:dead body))
            (is (= (phrase run "with-body" "albert" "will" "will") (:with body)))
            (is (= ["Pantry keys"] (map :name (:carrying body)))))))
      (testing "the body is put down where they are"
        (is (:ok (act! run "will" "put-down" {:item "albert"})))
        (is (nil? (custody/custodian (e/world run) "albert")))
        (is (:ok (act! run "will" "walk" {:to "kitchen"})))
        (is (= "entrance-hall" (where run "albert"))))
      (testing "the unconscious are carried, in other words"
        (is (:ok (act! run "will" "take-hold" {:of ["mrs-bell"] :doing "lifting her"})))
        (is (= :carried (custody/link (e/world run) "mrs-bell")))
        (is (nil? (get-in (view run "mrs-bell") [:you :taken])) "she knows nothing of it")
        (is (:ok (act! run "will" "walk" {:to "entrance-hall"})))
        (is (= "entrance-hall" (where run "mrs-bell")))
        (is (= (moved-line run "moved-carried" "mrs-bell" "will" "Kitchen" "Entrance hall") (last (narrated run :agent/moved))))
        (is (contains? (:visible-to (last (of-type run :agent/moved))) "will")))
      (is (replays? run))
      (finally (stop! run)))))

(deftest leaving-the-map-and-hibernation
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (act! run "will" "take-hold" {:of ["slade"] :doing "seizing him"})
      (act! run "ivy" "follow" {:who "will"})
      (let [world (e/world run)
            gone {:type :people/departed :visible-to #{"will"} :data {:id "will" :reason "takes leave" :towards "Ely"}}
            evs (custody/leaving world "will" [gone])
            slade (first (filter #(= "slade" (get-in % [:data :id])) evs))
            ivy (first (filter #(= "ivy" (:actor %)) evs))]
        (testing "a taken person goes away with someone taking leave; a follower is left behind"
          (is (= {:id "slade" :reason (phrase run "taken-away" "slade" "will" "will") :towards "Ely"} (:data slade)))
          (is (= [:agent/stopped-following :left-behind] [(:type ivy) (get-in ivy [:data :reason])])))
        (testing "take-leave is refused to someone taken"
          (let [leave (get (a/by-name (:actions run)) "take-leave")]
            (is (str/includes? ((:valid? leave) world "slade" {}) (phrase run "refused-taken" "slade" "will" "will"))))))
      (testing "nobody who is taken, or has someone in their custody, hibernates"
        (let [world (e/world run)
              tom-free (hibernation/hibernate world "tom")
              world (-> world
                        (assoc-in [:agents "albert" :location] "potting-shed")
                        (assoc-in [:agents "albert" :custodian] "tom")
                        (assoc-in [:agents "albert" :taken?] true))]
          (is (some? tom-free))
          (is (nil? (hibernation/hibernate world "tom")))))
      (finally (stop! run)))))

(defn- answer [world job args]
  (judge/judgement {:tool-calls [{:id "j" :name "judge" :arguments (merge {:summary "The act ended."} args)}]}
                   world (work/judged-things world job) nil job))

(deftest the-judge-moves-only-judged-people-without-loops
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (let [world (e/world run)
            job (work/act-job world "will" {:on ["slade" "ivy"] :doing "seizing them"})]
        (is (= [{:item "slade" :to "will"} {:item "ivy" :to "slade"}]
               (get-in (answer world job {:moved [{:item "slade" :to "will"} {:item "ivy" :to "slade"}]}) [:verdict :moved])))
        (is (nil? (get-in (answer world job {:moved [{:item "ivy" :to "place"}]}) [:verdict :moved]))
            "freeing someone in nobody's custody changes nothing")
        (doseq [bad [[{:item "will" :to "will"}]
                     [{:item "slade" :to "ivy"} {:item "ivy" :to "slade"}]
                     [{:item "crane" :to "will"}]
                     [{:item "slade" :to "albert"}]
                     [{:item "slade" :to "crane"}]]]
          (is (:error (answer world job {:moved bad})) (pr-str bad)))
        (testing "the judge's scene shows who is in whose charge"
          (let [world (w/apply-event world {:type :person/acted-on :actor "will" :data {:on ["slade"] :changes [] :moved [{:person "slade" :custodian "will"}]}})
                request (judge/judge-request (:scenario run) world (assoc job :custody :take) {:luck 50 :minutes 0})
                user (:content (last (:messages request)))]
            (is (str/includes? user (phrase run "with-taken" "slade" "will" "will")))
            (is (str/includes? user (prompts/render world "judges/custody-take.md"
                                                    {:actor "will" :people "Slade (slade), Ivy (ivy)"}))))))
      (finally (stop! run)))))

(deftest a-body-on-a-journey-arrives-and-the-dead-on-the-road-do-not
  (let [run (start)]
    (try
      @(e/place! run "will" "carriage-sweep")
      @(e/place! run "albert" "carriage-sweep")
      (e/emit! run [{:type :space/route-opened :visible-to :gm :data {:from "carriage-sweep" :to "village-green" :travel 2}}])
      (act! run "will" "take-hold" {:of ["albert"] :doing "lifting the body onto his shoulder"})
      (is (:ok (act! run "will" "travel" {:to "village-green"})))
      (is (= "village-green" (get-in (e/world run) [:agents "albert" :travel :to])))
      (let [arrives (get-in (e/world run) [:agents "albert" :travel :arrives])]
        (e/emit! run [{:type :round/started :visible-to :system :data {:round arrives}}])
        (testing "a dead person carried on a journey arrives with their custodian"
          (e/emit! run (vec (space/arrivals (e/world run))))
          (is (= "village-green" (where run "albert") (where run "will")))
          (is (custody/taken? (e/world run) "albert")))
        (testing "someone dead on the road who isn't carried doesn't arrive"
          (let [world (-> (e/world run)
                          (assoc-in [:agents "slade" :status] :dead)
                          (assoc-in [:agents "slade" :location] nil)
                          (assoc-in [:agents "slade" :travel] {:from "carriage-sweep" :to "village-green" :arrives arrives}))]
            (is (not-any? #(= "slade" (:actor %)) (space/arrivals world))))))
      (is (replays? run))
      (finally (stop! run)))))

(deftest a-taken-person-goes-off-the-map-with-take-leave
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (e/emit! run [(positions/post-changed (e/world run) "will" :none {:employer "crane"})])
      (act! run "will" "take-hold" {:of ["slade"] :doing "seizing him"})
      (act! run "ivy" "follow" {:who "will"})
      (testing "Slade can't take leave himself"
        (is (:rejected (act! run "slade" "take-leave" {}))))
      (testing "Will's take-leave takes Slade away with him and leaves Ivy behind"
        (is (:ok (act! run "will" "take-leave" {})))
        (let [world (e/world run)]
          (is (= :away (:status (w/agent world "will"))))
          (is (= :away (:status (w/agent world "slade"))))
          (is (= (phrase run "taken-away" "slade" "will" "will")
                 (get-in (first (filter #(= "slade" (get-in % [:data :id])) (of-type run :people/departed))) [:data :reason])))
          (is (w/active? world "ivy"))
          (is (= "dining-room" (where run "ivy")))
          (is (nil? (custody/custodian world "ivy")))))
      (testing "coming back from elsewhere leaves the custody"
        (e/emit! run [{:type :people/returned :visible-to :gm :data {:id "slade" :at "carriage-sweep"}}
                      {:type :people/returned :visible-to :gm :data {:id "will" :at "carriage-sweep"}}])
        (is (not (custody/taken? (e/world run) "slade")))
        (is (nil? (get-in (e/world run) [:agents "slade" :custodian]))))
      (is (replays? run))
      (finally (stop! run)))))

(deftest someone-placed-apart-from-their-custodian
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (act! run "will" "take-hold" {:of ["slade"] :doing "seizing him"})
      @(e/place! run "slade" "entrance-hall")
      (let [world (e/world run)]
        (is (nil? (custody/link world "slade")) "not taken, and not a follower either")
        (is (nil? (custody/shown world "ivy" "slade")))
        (is (not ((:available? (get (a/by-name (:actions run)) "follow-stop")) world "slade"))))
      (is (:ok (act! run "slade" "walk" {:to "kitchen"})))
      (is (nil? (get-in (e/world run) [:agents "slade" :custodian])))
      (testing "the walk's reply shows who has whom in their charge"
        @(e/place! run "slade" "dining-room")
        (act! run "will" "take-hold" {:of ["slade"] :doing "seizing him"})
        @(e/place! run "ivy" "entrance-hall")
        @(e/afflict! run "ivy" {:faculty :sight :level :normal})
        (let [reply (resolve/free-reply (get (a/by-name (:actions run)) "walk") (do (act! run "ivy" "walk" {:to "dining-room"}) (e/world run)) "ivy" {})]
          (is (str/includes? reply (phrase run "with-taken" "slade" "will" "will")))
          (is (str/includes? reply (phrase run "has-taken" "slade" "will" "will")))))
      (is (replays? run))
      (finally (stop! run)))))
