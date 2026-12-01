(ns manor.between-walk-test
  "A walk meets what lies between two places (docs/between-design.md,
  phase 3; manor.judging.traversal and the ruleset's walk) on
  test/fixtures/between.edn: yard - passage - hall - chamber, a gate
  between the yard and the passage, nothing between the passage and the
  hall, a door between the hall and the chamber, and a window between the
  chamber and the garden, which no route joins. Tull walks; Wren, in the
  passage, is idle unless a test occupies him."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.actions :as a]
            [manor.core.occupation :as occupation]
            [manor.core.space :as space]
            [manor.engine :as e]
            [manor.engine.ask :as ask]
            [manor.engine.resolve :as resolve]
            [manor.engine.turn :as turn]
            [manor.io.decisions :as decisions]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.judging.traversal :as traversal]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def world-file "test/fixtures/between.edn")

(defn- reacting
  "A mock model policy: someone asked about a walker they stopped answers
  `answer` (a call), and every other call passes."
  [answer]
  (fn [{:keys [asked]}] (if asked answer {:tool :pass})))

(defn- stops-policy
  "A mock decider's policy: yes (0.9) for the candidates in `stoppers`
  (people by id, records as [:between id]), by the question walk's ctx
  names for each; no for the rest."
  [stoppers]
  (fn [{:keys [ctx]}]
    (into {} (for [k stoppers :let [q (get-in ctx [:question-of k])] :when q]
               [q {:type :noul :noul 0.9}]))))

(defn- walk-run
  "The between fixture with `stoppers` stopping walkers (`stops-policy`),
  each of `places` placed and each of `doing` occupied; whoever is asked
  to react answers `answer` (let pass, by default)."
  [& [{:keys [stoppers places doing answer]}]]
  (let [run (e/start-run :household {:llm :mock :llm-impl (llm/mock (reacting (or answer {:tool :let-pass})))
                                     :offline? true :test? true :gm :off
                                     :world-file world-file :leave-out []
                                     :decider-impl (decisions/mock (stops-policy stoppers))
                                     :run-id (str (gensym "between-walk-"))})]
    (doseq [[id place] places] @(e/place! run id place))
    (doseq [[id activity] doing]
      (e/emit! run [(occupation/occupy (e/world run) id activity (+ 10 (:round (e/world run))))]))
    run))

(defn- walk!
  "`actor`'s call of walk to `to` as a turn makes it, whoever stops them
  reacting: the reply."
  [run actor to]
  (let [react (fn [action args result before] (ask/run-reactions! run actor action args result before))
        st (turn/handle-call run actor (a/by-name (:actions run)) {:max-queries 0 :max-finals 1 :react react}
                             {:finals [] :queries 0 :used [] :replies []} {:id "w" :name "walk" :arguments {:to to}})]
    (:content (first (:replies st)))))

(defn- action [run n] (first (filter #(= n (:name %)) (:actions run))))
(defn- decisions-logged [run] (filter :decision? (store/read-llm (:dir run))))
(defn- asked-logged [run] (filter :asked (store/read-llm (:dir run))))
(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))
(defn- moves-of [run id] (map :data (filter #(= id (:actor %)) (of-type run :agent/moved))))
(defn- replays? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))
(defn- where [run id] (space/location-of (e/world run) id))

(defn- view-here
  "The name of the place in the view that ends a stopped walk's `reply`."
  [reply]
  (get-in (json/read-value (last (str/split-lines reply)) json/keyword-keys-object-mapper) [:here :name]))

(deftest records-on-the-way-are-candidates
  (let [run (walk-run)]
    (try
      (let [world (e/world run)
            found (fn [from to] (traversal/candidates world "tull" from (space/walk-path world from to)))]
        (testing "a step's records, on the place entered, met before its people"
          (is (= [{:place "passage" :meets :passing :people []
                   :connections [{:between "yard-gate" :place "yard" :beyond "passage" :name "Yard gate"
                                  :aspects {:state "barred"}}]}
                  {:place "chamber" :meets :entering :people []
                   :connections [{:between "chamber-door" :place "hall" :beyond "chamber" :name "Chamber door"}]}]
                 (found "yard" "chamber")))
          (let [w2 (w/apply-event world (occupation/occupy world "wren" "keeping the passage" 10))]
            (is (= [[:between "yard-gate"] "wren"]
                   (map traversal/candidate-key
                        (traversal/in-order (traversal/candidates w2 "tull" "yard" ["passage"])))))))
        (testing "either way round"
          (is (= [["yard-gate" "passage" "yard"]]
                 (map (juxt :between :place :beyond) (mapcat :connections (found "hall" "yard"))))))
        (testing "a record between two places with no route is never one"
          (is (not-any? #{"chamber-window"} (map :between (mapcat :connections (found "garden" "chamber")))))
          (is (= ["yard-gate" "chamber-door"] (map :between (mapcat :connections (found "garden" "chamber"))))))
        (testing "a walk across one asks, whatever its aspects say"
          (is (traversal/asks? world "tull" "passage"))
          (let [opened (w/apply-event world {:type :between/aspects-changed
                                             :data {:id "yard-gate" :aspects {:state "standing wide open"}}})]
            (is (traversal/asks? opened "tull" "passage")))
          (is (= :query (a/kind (action run :walk) world "tull" {:to "passage"})))))
      (finally (e/stop-run run)))))

(deftest the-state-shows-each-record
  (let [run (walk-run {:places {"tull" "yard"} :doing {"wren" "keeping the passage"}})]
    (try
      (let [{:keys [state questions question-of]} (traversal/ask (e/world run) [] "tull" "chamber")
            [passage chamber] (:places state)]
        (testing "under the place entered, :way_in: name, description and aspects"
          (is (= [{:name "Yard gate" :description "A heavy oak gate in the wall between the yard and the passage."
                   :aspects {:state "barred"}}]
                 (:way_in passage)))
          (is (= ["Wren"] (map :name (:people passage))))
          (is (= [{:name "Chamber door" :description "A panelled door with an iron lock."}] (:way_in chamber)))
          (is (not (contains? chamber :people)) "no people key where nobody is a candidate"))
        (testing "one noul per record, pointing at it, with its own templates; one per person"
          (is (= #{:stops-0-0 :through-0-0 :through-1-0} (set (keys questions))))
          (is (= "`places[1].way_in[0]`" (get-in questions [:through-1-0 :instructions :connection])))
          (is (= (prompts/render (e/world run) "decisions/between-stops.md" {})
                 (get-in questions [:through-0-0 :instructions :question])))
          (is (= {"wren" :stops-0-0 [:between "yard-gate"] :through-0-0 [:between "chamber-door"] :through-1-0}
                 question-of))
          (is (nil? (decisions/check-request {:model "~typesafe/jev-latest" :state state :questions questions})))))
      (finally (e/stop-run run)))))

(deftest a-walk-with-nothing-on-the-way-asks-nothing
  (let [run (walk-run)]
    (try
      (is (= :free (a/kind (action run :walk) (e/world run) "wren" {:to "hall"})))
      (let [reply (walk! run "wren" "hall")]
        (is (= "hall" (where run "wren")))
        (is (= "Hall" (get-in (json/read-value reply json/keyword-keys-object-mapper) [:here :name])))
        (is (empty? (decisions-logged run)))
        (is (empty? (of-type run :traversal/stopped))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-walk-let-through
  (let [run (walk-run)]
    (try
      (walk! run "tull" "chamber")
      (is (= "chamber" (where run "tull")))
      (is (= 1 (count (decisions-logged run))))
      (is (empty? (of-type run :traversal/stopped)))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest stopped-by-a-record
  (testing "on the way out of where they are: no move, and nobody reacts"
    (let [run (walk-run {:stoppers [[:between "yard-gate"]]})]
      (try
        (let [reply (walk! run "tull" "chamber")
              [stopped] (of-type run :traversal/stopped)
              world (e/world run)]
          (is (= "yard" (where run "tull")))
          (is (empty? (moves-of run "tull")))
          (is (= {:between "yard-gate" :name "Yard gate" :aspects {:state "barred"} :at "yard" :beyond "passage"
                  :to "chamber" :probability 0.9}
                 (:data stopped)))
          (is (= #{"tull"} (:visible-to stopped)))
          (is (empty? (asked-logged run)) "nobody is asked to react")
          (is (= (traversal/stopped-line world stopped) (first (str/split-lines reply))))
          (is (= "Yard" (view-here reply))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "further on: the walker and their party stand in the place before it"
    (let [run (walk-run {:stoppers [[:between "chamber-door"]] :places {"tull" "passage"}})]
      (try
        (is (:ok (resolve/resolve! run "wren" (action run :follow) {:who "tull"})))
        (let [reply (walk! run "tull" "chamber")
              [stopped] (of-type run :traversal/stopped)]
          (is (= ["hall" "hall"] (map #(where run %) ["tull" "wren"])))
          (is (= [{:from "passage" :to "hall"}] (moves-of run "tull")))
          (is (= [{:from "passage" :to "hall" :with "tull"}] (moves-of run "wren")))
          (is (= {:at "hall" :beyond "chamber" :between "chamber-door"} (select-keys (:data stopped) [:at :beyond :between])))
          (is (= #{"tull" "wren"} (:visible-to stopped)) "the people there; Moss, in the hall, can't see")
          (is (empty? (asked-logged run)))
          (is (= "Hall" (view-here reply))))
        (is (replays? run))
        (finally (e/stop-run run))))))

(deftest a-person-and-a-record-on-one-walk
  (testing "the record first: stopped before it, the person beyond never reached nor asked to react"
    (let [run (walk-run {:stoppers [[:between "yard-gate"] "wren"] :doing {"wren" "keeping the passage"}})]
      (try
        (walk! run "tull" "hall")
        (is (= "yard" (where run "tull")))
        (is (= ["yard-gate"] (map #(get-in % [:data :between]) (of-type run :traversal/stopped))))
        (is (empty? (asked-logged run)))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "the person first and keeping them: the record beyond is not reached"
    (let [run (walk-run {:stoppers ["wren" [:between "chamber-door"]] :places {"tull" "passage" "wren" "hall"}
                         :doing {"wren" "keeping the hall"} :answer {:tool :stop-them}})]
      (try
        (walk! run "tull" "chamber")
        (is (= "hall" (where run "tull")))
        (is (= ["wren"] (map #(get-in % [:data :by]) (of-type run :traversal/stopped))))
        (is (= #{"wren"} (set (map :agent (asked-logged run)))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "let pass by the person, then stopped by the record further on, in the same call"
    (let [run (walk-run {:stoppers ["wren" [:between "chamber-door"]] :places {"tull" "passage" "wren" "hall"}
                         :doing {"wren" "keeping the hall"}})]
      (try
        (let [reply (walk! run "tull" "chamber")
              [by-wren by-door] (of-type run :traversal/stopped)
              world (e/world run)]
          (is (= "hall" (where run "tull")) "before the door, which is where Wren let him pass")
          (is (= "wren" (get-in by-wren [:data :by])))
          (is (= {:between "chamber-door" :at "hall" :beyond "chamber"} (select-keys (:data by-door) [:between :at :beyond])))
          (is (= 1 (count (of-type run :traversal/let-pass))))
          (is (= #{"wren"} (set (map :agent (asked-logged run)))) "only Wren reacts")
          (is (= 1 (count (decisions-logged run))))
          (is (str/includes? reply (traversal/stopped-line world by-wren)))
          (is (str/includes? reply (traversal/stopped-line world by-door)))
          (is (= "Hall" (view-here reply))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "let pass by the person where the walk starts, then stopped by the record beyond"
    (let [run (walk-run {:stoppers ["wren" [:between "yard-gate"]] :places {"tull" "passage"}
                         :doing {"wren" "keeping the passage"}})]
      (try
        (walk! run "tull" "yard")
        (is (= "passage" (where run "tull")))
        (is (empty? (moves-of run "tull")))
        (is (= ["wren" nil] (map #(get-in % [:data :by]) (of-type run :traversal/stopped))))
        (is (= "yard-gate" (get-in (second (of-type run :traversal/stopped)) [:data :between])))
        (is (replays? run))
        (finally (e/stop-run run))))))

(deftest a-record-gone-before-the-answer-makes-no-stop
  (let [run-ref (promise)
        moving (reify decisions/Decider
                 (decide [_ request]
                   ;; while the model is asked, the walker is moved elsewhere
                   (e/emit! @run-ref [{:type :agent/placed :data {:id "tull" :to "garden"} :visible-to #{"tull"}}])
                   (decisions/decide (decisions/mock (stops-policy [[:between "yard-gate"]])) request)))
        run (e/start-run :household {:llm :mock :offline? true :test? true :gm :off
                                     :world-file world-file :leave-out [] :decider-impl moving
                                     :run-id (str (gensym "between-walk-stale-"))})]
    (deliver run-ref run)
    (try
      (let [reply (walk! run "tull" "hall")]
        (is (= "garden" (where run "tull")))
        (is (str/starts-with? reply "rejected: "))
        (is (empty? (of-type run :traversal/stopped))))
      (finally (e/stop-run run)))))

(deftest the-stopped-texts-use-the-event
  (let [run (walk-run {:stoppers [[:between "yard-gate"]]})]
    (try
      (walk! run "tull" "passage")
      (let [[stopped] (of-type run :traversal/stopped)
            ;; the gate changes afterwards: the texts still say how it was
            _ (e/emit! run [{:type :between/aspects-changed :data {:id "yard-gate" :aspects {:state "thrown open"}}}])
            world (e/world run)]
        (doseq [audience prompts/audiences
                :let [world (prompts/for-audience world audience)
                      line (traversal/stopped-line world stopped)
                      told (narrate/describe stopped (narrate/names world))]]
          (doseq [text [line told]]
            (is (every? #(str/includes? text %) ["Yard" "Yard gate" "Passage" "barred"]) (str (name audience) ": " text))
            (is (not (str/includes? text "thrown open"))))
          (is (str/includes? told "Tull")))
        (testing "a record with no aspects gives no reason, and the texts still read"
          (let [event (traversal/stopped-by-between "tull" {:between "chamber-door" :name "Chamber door" :place "hall"
                                                            :beyond "chamber" :to "chamber" :probability 0.9}
                                                    #{"tull"})]
            (is (not (contains? (:data event) :aspects)))
            (is (str/includes? (traversal/stopped-line world event) "Chamber door"))
            (is (str/includes? (narrate/describe event (narrate/names world)) "Chamber"))))
        (is (empty? (w/done-to stopped)) "nobody to whom it was done"))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest the-decision-texts-render
  (let [run (walk-run)]
    (try
      (doseq [t ["decisions/between-stops.md" "decisions/between-stops-true.md" "decisions/between-stops-false.md"]]
        (is (not (str/blank? (prompts/render (e/world run) t {}))) t))
      (finally (e/stop-run run)))))
