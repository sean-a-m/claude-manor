(ns manor.taking-fixed-things-test
  "Taking fixed things (manor.core.custody, phase 3 of
  docs/custody-design.md) in the burglary fixture world, with mock
  judges: a wardrobe taken hold of, walked to another room and set down
  (still fixed), a barrow used, a failed take-hold, give and put-in
  refused, take's hint, the view marks, the judge's scene and checks, the
  cap, hibernation and replay."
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
            [manor.narrate :as n]
            [manor.engine.prompt :as prompt]
            [manor.prompts :as prompts]
            [manor.ruleset.hibernation :as hibernation]
            [manor.scenarios.burglary :as burglary]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def wardrobe
  {:id "wardrobe" :name "Wardrobe" :place "dining-room" :fixed? true
   :desc "A tall oak wardrobe with a mirrored door."})

(def barrow
  {:id "barrow" :name "Wheelbarrow" :place "dining-room" :desc "A wooden wheelbarrow."})

(def shelves
  {:id "shelves" :name "Pantry shelves" :place "dining-room" :fixed? true
   :desc "Deal shelves." :container :open :aspects {:stock "dry goods"}})

(def range-item
  {:id "range" :name "Kitchen range" :place "kitchen" :fixed? true
   :desc "A black iron range set into the chimney breast."})

(defn- with-judge
  "A mock policy: `judge-fn` for the judge (falling back to the burglary
  mock), the GM done, everyone else passing."
  [judge-fn]
  (llm/mock (fn [{:keys [role] :as ctx}]
              (case role
                :judge (or (judge-fn ctx) (burglary/mock-judge ctx))
                :gm {:tool :done}
                {:tool :pass}))))

(defn- start [& [opts]]
  (let [run (e/start-run :burglary (merge {:llm :mock :offline? true :test? true
                                           :run-id (str (gensym "taking-fixed-"))} opts))]
    (e/emit! run (vec (for [it [wardrobe barrow shelves range-item]] {:type :item/added :visible-to :gm :data {:item it}})))
    run))

(defn- stop! [run]
  (e/stop-run run)
  (is (.awaitTermination ^java.util.concurrent.ExecutorService (:exec run)
                         10 java.util.concurrent.TimeUnit/SECONDS)))

(defn- act! [run actor tool args]
  (resolve/resolve! run actor (get (a/by-name (:actions run)) tool) args))

(defn- it [run id] (items/item (e/world run) id))
(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))
(defn- narrated [run t]
  (let [names (n/names (e/world run))]
    (map #(n/describe % names) (of-type run t))))
(defn- replays? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))
(defn- view [run id] (prompt/agent-view (:scenario run) (e/world run) id))

(defn- wardrobe-phrase
  "The custody template custody/`file`.md about the wardrobe, as the run fills it."
  [run file]
  (prompts/render (e/world run) (str "custody/" file ".md") {:thing "wardrobe" :thing-id "wardrobe" :id "wardrobe"}))

(deftest moving-a-wardrobe
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (testing "take refuses it, pointing to take-hold"
        (is (str/includes? (:rejected (act! run "will" "take" {:item "wardrobe"})) (wardrobe-phrase run "fixed-hint"))))
      (testing "take-hold is judged and puts the wardrobe in Will's custody, still fixed"
        (is (:ok (act! run "will" "take-hold" {:of ["wardrobe"] :with ["barrow"] :doing "tipping it onto the barrow"})))
        (let [[acted] (of-type run :person/acted-on)]
          (is (= ["barrow" "wardrobe"] (sort (get-in acted [:data :with]))))
          (is (= [] (get-in acted [:data :on])))
          (is (= [{:item "wardrobe" :from nil :custodian "will"}] (get-in acted [:data :moved])))
          (is (str/includes? (first (narrated run :person/acted-on)) "the wardrobe to Will")))
        (is (= "will" (:custodian (it run "wardrobe"))))
        (is (:fixed? (it run "wardrobe")))
        (is (nil? (:place (it run "wardrobe")))))
      (testing "Will's view lists it under carrying, marked heavy; others see him moving it"
        (is (= {:id "wardrobe" :name "Wardrobe" :heavy true}
               (first (filter #(= "wardrobe" (:id %)) (get-in (view run "will") [:you :carrying])))))
        (let [will (first (filter #(= "will" (:id %)) (get-in (view run "slade") [:location :people-here])))]
          (is (= [(wardrobe-phrase run "moving")] (:moving will)))
          (is (not-any? #{"Wardrobe"} (:carrying will))))
        (let [will (first (filter #(= "Will" (:name %)) (:people (item-views/look (e/world run) "slade"))))]
          (is (= [(wardrobe-phrase run "moving")] (:moving will)))
          (is (not-any? #(= "wardrobe" (:id %)) (:carrying will)))))
      (testing "give and put-in refuse it, saying to set it down; nobody else can take it"
        (is (str/includes? (:rejected (act! run "will" "give" {:item "wardrobe" :to "slade"})) (wardrobe-phrase run "fixed-carried")))
        (is (str/includes? (:rejected (act! run "will" "put-in" {:item "wardrobe" :container "sideboard"})) (wardrobe-phrase run "fixed-carried")))
        (is (str/includes? (:rejected (act! run "slade" "take" {:item "wardrobe"})) "Will is holding the Wardrobe"))
        (is (str/includes? (:rejected (act! run "slade" "take-hold" {:of ["wardrobe"] :doing "grabbing it"})) "Will is moving the Wardrobe")))
      (testing "it goes where Will walks"
        (is (:ok (act! run "will" "walk" {:to "entrance-hall"})))
        (is (nil? (items/place-of (e/world run) (it run "wardrobe"))) "no place of its own")
        (is (= "will" (:custodian (it run "wardrobe"))))
        (is (= "entrance-hall" (get-in (e/world run) [:agents "will" :location]))))
      (testing "put-down of it is judged and ends the turn; it stays fixed where it's set down"
        (is (= :final (a/kind (get (a/by-name (:actions run)) "put-down") (e/world run) "slade" {:item "wardrobe"})))
        (is (:ok (act! run "will" "put-down" {:item "wardrobe"})))
        (let [acted (last (of-type run :person/acted-on))]
          (is (= (wardrobe-phrase run "setting-down") (get-in acted [:data :doing])))
          (is (= [{:item "wardrobe" :from "will" :place "entrance-hall"}] (get-in acted [:data :moved]))))
        (is (= "entrance-hall" (:place (it run "wardrobe"))))
        (is (nil? (:custodian (it run "wardrobe"))))
        (is (:fixed? (it run "wardrobe")))
        (is (= {:id "wardrobe" :name "Wardrobe" :fixed true}
               (first (filter #(= "wardrobe" (:id %)) (get-in (view run "will") [:location :here :items]))))))
      (is (replays? run))
      (finally (stop! run)))))

(deftest a-failed-take-hold
  (let [run (start {:llm-impl (with-judge (fn [{:keys [job]}]
                                            (when (= :take (:custody job))
                                              {:tool :judge :args {:summary "The range is built into the chimney breast; taking it out needs a remove work."}})))})]
    (try
      @(e/place! run "will" "kitchen")
      (is (:ok (act! run "will" "take-hold" {:of ["range"] :doing "heaving at the range"})))
      (is (= "kitchen" (:place (it run "range"))))
      (is (nil? (:custodian (it run "range"))))
      (is (:ok (act! run "will" "walk" {:to "entrance-hall"})))
      (is (= "kitchen" (:place (it run "range"))))
      (is (replays? run))
      (finally (stop! run)))))

(deftest take-hold-refusals-before-judging
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (is (str/includes? (:rejected (act! run "will" "take-hold" {:of ["brass-candlestick"] :doing "grabbing it"})) "use `take`"))
      (is (str/includes? (:rejected (act! run "will" "take-hold" {:of ["range"] :doing "heaving"})) "range is not here"))
      (is (str/includes? (:rejected (act! run "will" "take-hold" {:of ["silver-candlesticks"] :doing "lifting"})) "use `take`"))
      (testing "a fixed container with stock is taken hold of like any fixed thing; its stock goes with it"
        (is (nil? (:rejected (act! run "will" "take-hold" {:of ["shelves"] :doing "lifting"}))))
        (is (= "will" (:custodian (items/item (e/world run) "shelves"))))
        (is (= "dry goods" (get-in (items/item (e/world run) "shelves") [:aspects :stock]))))
      (testing "at most custody/max-taken people and fixed things at once"
        (let [world (reduce (fn [world i]
                              (w/apply-event world {:type :item/added :data {:item {:id (str "chair-" i) :name "Chair" :fixed? true
                                                                                    :custodian "will" :desc "A chair."}}}))
                            (e/world run) (range custody/max-taken))
              take-hold (get (a/by-name (:actions run)) "take-hold")]
          (is (str/includes? (a/check take-hold world "will" {:of ["wardrobe"] :doing "lifting it too"}) "more than 4"))
          (is (nil? (hibernation/hibernate (assoc-in world [:agents "tom" :location] "potting-shed") "will"))
              "someone moving a fixed thing stays in play")))
      (finally (stop! run)))))

(defn- answer [world job args]
  (judge/judgement {:tool-calls [{:id "j" :name "judge" :arguments (merge {:summary "The act ended."} args)}]}
                   world (work/judged-things world job) nil job))

(deftest the-judge-moves-only-named-fixed-things
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (let [world (e/world run)
            take-job (assoc (work/act-job world "will" {:on [] :with ["wardrobe"] :doing "lifting it"}) :holding ["wardrobe"])
            plain-job (work/act-job world "will" {:on ["slade"] :doing "shoving him"})]
        (testing "a fixed thing the act names may go to the actor"
          (is (= [{:item "wardrobe" :to "will"}]
                 (get-in (answer world take-job {:moved [{:item "wardrobe" :to "will"}]}) [:verdict :moved]))))
        (testing "not to anyone else, and not when the act doesn't take hold of it (only uses it)"
          (is (:error (answer world (assoc take-job :people ["slade"]) {:moved [{:item "wardrobe" :to "slade"}]})))
          (is (:error (answer world plain-job {:moved [{:item "sideboard" :to "will"}]})))
          (is (:error (answer world (dissoc take-job :holding) {:moved [{:item "wardrobe" :to "will"}]}))))
        (testing "a fixed container with stock may go like any fixed thing the act takes hold of"
          (is (= [{:item "shelves" :to "will"}]
                 (get-in (answer world (assoc take-job :holding ["shelves"] :items ["shelves"])
                                 {:moved [{:item "shelves" :to "will"}]}) [:verdict :moved]))))
        (testing "one a judged person has may be set down"
          (let [world (w/apply-event world {:type :person/acted-on :actor "will"
                                            :data {:on [] :changes [] :moved [{:item "wardrobe" :custodian "will"}]}})]
            (is (= [{:item "wardrobe" :to "place"}]
                   (get-in (answer world plain-job {:moved [{:item "wardrobe" :to "place"}]}) [:verdict :moved])))
            (testing "and the judge's scene shows what the worker has"
              (let [request (judge/judge-request (:scenario run) world (assoc plain-job :custody :let-go) {:luck 50 :minutes 0})
                    user (:content (last (:messages request)))]
                (is (str/includes? user "Wardrobe (wardrobe, fixed: they are moving it)"))
                (is (str/includes? user (wardrobe-phrase run "moving")))
                (is (str/includes? user (prompts/render world "judges/custody-let-go.md" {:actor "will" :people "Slade (slade)"})))))))
        (testing "the cap counts fixed things with people"
          (let [world (reduce (fn [world i]
                                (w/apply-event world {:type :item/added :data {:item {:id (str "chair-" i) :name "Chair" :fixed? true
                                                                                      :custodian "will" :desc "A chair."}}}))
                              world (range custody/max-taken))]
            (is (str/includes? (:error (answer world take-job {:moved [{:item "wardrobe" :to "will"}]})) "more than 4")))))
      (finally (stop! run)))))

(deftest a-helpless-custodian-and-world-files
  (let [run (start)]
    (try
      @(e/place! run "will" "dining-room")
      (act! run "will" "take-hold" {:of ["wardrobe"] :doing "lifting it"})
      @(e/afflict! run "will" {:faculty :consciousness :level :disabled :minutes 60})
      (testing "others see it beside him, with its id"
        (let [will (first (filter #(= "will" (:id %)) (get-in (view run "slade") [:location :people-here])))]
          (is (= [(wardrobe-phrase run "beside")] (:moving will)))))
      (testing "from someone who can't keep hold of it, it isn't taken but may be taken hold of"
        (is (str/includes? (:rejected (act! run "slade" "take" {:item "wardrobe"})) (wardrobe-phrase run "fixed-hint")))
        (is (:ok (act! run "slade" "take-hold" {:of ["wardrobe"] :doing "dragging it off him"})))
        (is (= "slade" (:custodian (it run "wardrobe")))))
      (testing "a world file may start a fixed thing in someone's custody"
        (is (empty? (items/problems [(-> wardrobe (dissoc :place) (assoc :custodian "Will"))]
                                    {:places #{"dining-room"} :holders #{"Will"}}))))
      (is (replays? run))
      (finally (stop! run)))))
