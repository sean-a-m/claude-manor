(ns manor.travel-test
  "The ruleset's travel checks its way as walk does, one timed leg a call
  (docs/archived/traversal-design.md, section 16), on test/fixtures/journey.edn:
  yard - lane ~1 round~ green - market ~3 rounds~ farm - barn. Tull
  travels; Wren is in the lane, Moss in the market, Ivy at the farm; a
  test occupies whoever is to be a candidate and adds the records it needs."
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

(def world-file "test/fixtures/journey.edn")

(defn- stops-policy
  "A mock decider's policy: yes (0.9) for the candidates in `stoppers`
  (people by id, records as [:between id]); no for the rest."
  [stoppers]
  (fn [{:keys [ctx]}]
    (into {} (for [k stoppers :let [q (get-in ctx [:question-of k])] :when q]
               [q {:type :noul :noul 0.9}]))))

(defn- journey-run
  "The journey fixture with `stoppers` stopping travellers, each of
  `places` placed, each of `doing` occupied and each of `records` added;
  whoever is asked to react answers `answer` (let pass, by default), and
  every other model call passes."
  [& [{:keys [stoppers places doing records answer llm-impl schedule]}]]
  (let [run (e/start-run :household (cond-> {:llm :mock
                                             :llm-impl (or llm-impl (llm/mock (fn [{:keys [asked]}]
                                                                                (if asked (or answer {:tool :let-pass}) {:tool :pass}))))
                                             :offline? true :test? true
                                             :world-file world-file :leave-out []
                                             :decider-impl (decisions/mock (stops-policy stoppers))
                                             :run-id (str (gensym "journey-"))}
                                      schedule (assoc :schedule schedule)))]
    (when (seq records)
      (e/emit! run (for [r records] {:type :between/added :data {:between r} :visible-to :operator})))
    (doseq [[id place] places] @(e/place! run id place))
    (doseq [[id activity] doing]
      (e/emit! run [(occupation/occupy (e/world run) id activity (+ 10 (:round (e/world run))))]))
    run))

(defn- travel!
  "`actor`'s call of travel to `to` within a sequential turn: the turn
  state after it, with :reply."
  [run actor to]
  (let [react (fn [action args result before] (ask/run-reactions! run actor action args result before))
        st (turn/handle-call run actor (a/by-name (:actions run))
                             {:max-queries 0 :max-finals 1 :react react
                              :commit (fn [action args] (resolve/resolve! run actor action args))}
                             {:finals [] :queries 0 :used [] :replies []} {:id "t" :name "travel" :arguments {:to to}})]
    (assoc st :reply (:content (first (:replies st))))))

(defn- action [run n] (first (filter #(= n (:name %)) (:actions run))))
(defn- decisions-logged [run] (filter :decision? (store/read-llm (:dir run))))
(defn- asked-logged [run] (filter :asked (store/read-llm (:dir run))))
(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))
(defn- replays? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))
(defn- where [run id] (space/location-of (e/world run) id))
(defn- kind [run actor to] (a/kind (action run :travel) (e/world run) actor {:to to}))
(defn- waypoints [run id] (map :data (filter #(= id (:actor %)) (of-type run :travel/waypoint))))

(defn- view-here [reply]
  (get-in (json/read-value (last (str/split-lines reply)) json/keyword-keys-object-mapper) [:here :name]))

(def ^:private lane-gate
  {:id "lane-gate" :places ["yard" "lane"] :name "Lane gate" :desc "A field gate across the lane." :aspects {:state "chained"}})

(deftest a-single-leg-with-nothing-on-the-way
  (let [run (journey-run {:places {"tull" "lane"}})]
    (try
      (is (= :final (kind run "tull" "market")))
      (let [{:keys [reply finals done?]} (travel! run "tull" "market")]
        (is done?)
        (is (= 1 (count finals)))
        (is (not (:applied? (first finals))) "an ordinary turn-ending action")
        (is (= "market" (where run "tull")) "the walkable stretch after a one-round leg too")
        (is (= "Market" (view-here reply)))
        (is (= [{:from "lane" :to "market" :via ["green"]}] (map :data (of-type run :agent/moved)))))
      (is (empty? (decisions-logged run)))
      (is (empty? (of-type run :travel/waypoint)))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-keeper-before-the-leg
  (testing "stops the traveller, who keeps their turn, and the keeper reacts"
    (let [run (journey-run {:stoppers ["wren"] :doing {"wren" "keeping the lane"} :answer {:tool :stop-them}})]
      (try
        (is (= :query (kind run "tull" "green")))
        (let [{:keys [reply finals done?]} (travel! run "tull" "green")]
          (is (not done?))
          (is (empty? finals))
          (is (= "lane" (where run "tull")) "in the keeper's place")
          (is (str/starts-with? reply (traversal/stopped-line (e/world run) (first (of-type run :traversal/stopped)))))
          (is (= "Lane" (view-here reply))))
        (is (= #{"wren"} (set (map :agent (asked-logged run)))))
        (is (= 1 (count (decisions-logged run))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "let pass, the traveller goes on over the leg and the turn ends"
    (let [run (journey-run {:stoppers ["wren"] :doing {"wren" "keeping the lane"}})]
      (try
        (let [{:keys [reply finals done?]} (travel! run "tull" "market")]
          (is done?)
          (is (:applied? (first finals)))
          (is (= "market" (where run "tull")))
          (is (str/includes? reply (narrate/describe (first (of-type run :traversal/let-pass)) (narrate/names (e/world run)))))
          (is (= "Market" (view-here reply))))
        (is (= 1 (count (of-type run :traversal/let-pass))))
        (is (replays? run))
        (finally (e/stop-run run))))))

(deftest records-on-the-stage
  (testing "on the stretch before the leg: stopped before it, the turn goes on, nobody reacts"
    (let [run (journey-run {:stoppers [[:between "lane-gate"]] :records [lane-gate]})]
      (try
        (let [{:keys [reply done?]} (travel! run "tull" "green")]
          (is (not done?))
          (is (= "yard" (where run "tull")))
          (is (str/starts-with? reply (traversal/stopped-line (e/world run) (first (of-type run :traversal/stopped))))))
        (is (empty? (asked-logged run)))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "on the leg itself: at its near end, the turn goes on"
    (let [run (journey-run {:stoppers [[:between "toll"]]
                            :records [{:id "toll" :places ["lane" "green"] :name "Toll bar" :desc "A toll bar." :aspects {:state "down"}}]})]
      (try
        (let [{:keys [done?]} (travel! run "tull" "market")]
          (is (not done?))
          (is (= "lane" (where run "tull"))))
        (is (= [{:from "yard" :to "lane"}] (map :data (of-type run :agent/moved))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "on the stretch after a one-round leg: stopped there, the leg crossed, the turn over"
    (let [run (journey-run {:stoppers [[:between "market-chain"]]
                            :records [{:id "market-chain" :places ["green" "market"] :name "Market chain" :desc "A chain."}]})]
      (try
        (let [{:keys [done? finals]} (travel! run "tull" "market")]
          (is done?)
          (is (:applied? (first finals)))
          (is (= "green" (where run "tull"))))
        (is (empty? (waypoints run "tull")) "stopped, not short by the one-leg rule")
        (is (replays? run))
        (finally (e/stop-run run))))))

(deftest a-journey-of-two-legs
  (testing "two calls: the private line after the first, none after the second"
    (let [run (journey-run {:places {"moss" "yard"}})]
      (try
        (let [{:keys [reply done?]} (travel! run "tull" "barn")]
          (is done?)
          (is (= "market" (where run "tull")))
          (is (= [{:at "market" :to "barn"}] (waypoints run "tull")))
          (let [line (narrate/describe (first (of-type run :travel/waypoint)) (narrate/names (e/world run)))]
            (is (= (prompts/render (e/world run) "travel/waypoint.md" {:place "Market" :destination "Barn"}) line))
            (is (str/starts-with? reply line) "the reply begins with the same line")))
        (testing "seen by the traveller alone"
          (is (= #{"tull"} (:visible-to (first (of-type run :travel/waypoint))))))
        (let [{:keys [reply]} (travel! run "tull" "barn")]
          (is (= "done" reply))
          (is (space/in-transit? (e/world run) "tull"))
          (is (= {:from "market" :to "farm" :arrives (+ 3 (:round (e/world run))) :bound "barn"}
                 (:travel (w/agent (e/world run) "tull")))))
        (testing "a long leg: arriving at its far end, with the line, others seeing only the arrival"
          (e/auto! run 3)
          (is (= :idle (e/wait-idle run 60000)))
          (is (= "farm" (where run "tull")))
          (let [arrived (first (filter #(= "tull" (:actor %)) (of-type run :agent/arrived)))
                waypoint (last (of-type run :travel/waypoint))]
            (is (contains? (:visible-to arrived) "ivy"))
            (is (= {:at "farm" :to "barn" :walk? true} (:data waypoint)))
            (is (= (prompts/render (e/world run) "travel/waypoint-walk.md" {:place "Farm" :destination "Barn"})
                   (narrate/describe waypoint (narrate/names (e/world run)))))
            (is (= #{"tull"} (:visible-to waypoint)))
            (is (not-any? #(str/includes? (narrate/describe % (narrate/names (e/world run))) "Barn")
                          (filter #(w/visible-to? % "ivy") (e/events run)))
                "Ivy, at the farm, reads nothing of where he is bound")))
        (is (replays? run))
        (is (str/includes? (:reply (travel! run "tull" "barn")) "close by; use walk")
            "the rest is a walk, as the line says")
        (is (= 2 (count (waypoints run "tull"))))
        (finally (e/stop-run run)))))
  (testing "two calls ending at the destination: the line after the first, none after the second"
    (let [run (journey-run)]
      (try
        (travel! run "tull" "farm")
        (is (= "market" (where run "tull")))
        (is (= [{:at "market" :to "farm"}] (waypoints run "tull")))
        (travel! run "tull" "farm")
        (is (= {:from "market" :to "farm" :arrives (+ 3 (:round (e/world run)))} (:travel (w/agent (e/world run) "tull")))
            "not bound further")
        (is (= [:agent/arrived] (map :type (space/arrivals (assoc (e/world run) :round 10)))))
        (finally (e/stop-run run)))))
  (testing "an area named: each call aims at its nearest place from where it starts"
    (let [run (journey-run {:places {"tull" "farm"}})]
      (try
        (travel! run "tull" "house")
        (is (space/in-transit? (e/world run) "tull"))
        (is (= "market" (get-in (e/world run) [:agents "tull" :travel :to])))
        (is (= "lane" (get-in (e/world run) [:agents "tull" :travel :bound])) "the house's nearest place from the market")
        (finally (e/stop-run run))))))

(deftest the-far-end-of-a-long-leg-is-not-asked
  (let [run (journey-run {:stoppers ["ivy"] :places {"tull" "market"} :doing {"ivy" "keeping the farm"}})]
    (try
      (is (= :final (kind run "tull" "farm")) "nobody at the far end is a candidate")
      (travel! run "tull" "farm")
      (is (space/in-transit? (e/world run) "tull"))
      (is (empty? (decisions-logged run)))
      (finally (e/stop-run run)))))

(deftest a-party-travels-together
  (let [run (journey-run {:places {"wren" "yard"}})]
    (try
      (is (:ok (resolve/resolve! run "wren" (action run :follow) {:who "tull"})))
      (travel! run "tull" "barn")
      (is (= "market" (where run "tull") (where run "wren")))
      (travel! run "tull" "barn")
      (is (= (get-in (e/world run) [:agents "tull" :travel :to]) (get-in (e/world run) [:agents "wren" :travel :to])))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-party-stopped-with-the-traveller
  (let [run (journey-run {:stoppers [[:between "market-chain"]]
                          :places {"wren" "yard"}
                          :records [{:id "market-chain" :places ["green" "market"] :name "Market chain" :desc "A chain."}]})]
    (try
      (is (:ok (resolve/resolve! run "wren" (action run :follow) {:who "tull"})))
      (travel! run "tull" "market")
      (is (= "green" (where run "tull") (where run "wren")))
      (is (replays? run))
      (finally (e/stop-run run)))))

(defn- traveller-policy
  "Tull travels to the market, then passes; everyone else passes."
  [{:keys [agent-id used asked]}]
  (cond asked {:tool :let-pass}
        (and (= "tull" agent-id) (not (some #{"travel"} used))) {:tool :travel :args {:to "market"}}
        :else {:tool :pass}))

(deftest through-a-round
  (testing "in a simultaneous group an asked travel is applied once, and the turn is not forfeited"
    (let [run (journey-run {:stoppers ["wren"] :doing {"wren" "keeping the lane"} :places {"moss" "farm"}
                            :llm-impl (llm/mock traveller-policy) :schedule :simultaneous})]
      (try
        (e/step! run)
        (is (= :idle (e/wait-idle run 60000)))
        (is (= "market" (where run "tull")))
        (is (= [{:from "yard" :to "lane"} {:from "lane" :to "market" :via ["green"]}]
               (map :data (filter #(= "tull" (:actor %)) (of-type run :agent/moved))))
            "stopped in the lane, then on: each move once")
        (is (empty? (filter #(= "tull" (:actor %)) (of-type run :action/forfeited))))
        (is (empty? (of-type run :action/rejected)))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "a travel with nothing to ask, in a simultaneous group, deferred as before"
    (let [run (journey-run {:llm-impl (llm/mock traveller-policy) :schedule :simultaneous})]
      (try
        (e/step! run)
        (is (= :idle (e/wait-idle run 60000)))
        (is (= "market" (where run "tull")))
        (is (empty? (of-type run :action/forfeited)))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "a human seat's turn ends with an asked travel"
    (let [run (journey-run {:stoppers ["wren"] :doing {"wren" "keeping the lane"}})]
      (try
        @(e/update-agent! run "tull" {:controller :human})
        (e/step! run)
        (is (= :awaiting-human (e/wait-idle run 10000)))
        (e/act! run "tull" "travel" {:to "market"})
        (is (= :idle (e/wait-idle run 60000)))
        (is (= "market" (where run "tull")))
        (is (empty? (of-type run :action/forfeited)))
        (finally (e/stop-run run))))))

(deftest the-texts-render-for-every-audience
  (let [run (journey-run)]
    (try
      (let [world (e/world run)
            event (space/waypoint world "tull" "market" "barn")]
        (doseq [audience prompts/audiences
                :let [world (prompts/for-audience world audience)]]
          (is (str/includes? (narrate/describe event (narrate/names world)) "Market"))
          (is (str/includes? (narrate/describe (space/waypoint world "tull" "farm" "barn") (narrate/names world)) "Barn"))
          (doseq [t ["docs/travel.md" "rules/sections/getting-about.md"]]
            (let [text (prompts/render world t {})]
              (is (not (str/blank? text)) (str (name audience) " " t))
              (is (not (str/includes? text "{{")) (str (name audience) " " t))))))
      (finally (e/stop-run run)))))

(deftest candidates-of-a-stage
  (let [run (journey-run {:doing {"wren" "keeping the lane" "moss" "selling eggs" "ivy" "feeding hens"}})]
    (try
      (let [world (e/world run)]
        (is (= ["wren" "moss"]
               (map :id (traversal/in-order (traversal/candidates world "tull" "yard" ["lane" "green" "market"])))))
        (is (= ["moss"]
               (map :id (traversal/in-order (traversal/candidates world "tull" "market" ["farm"] {:people-at-end? false}))))
            "the place left still counts; the far end of a long leg doesn't"))
      (finally (e/stop-run run)))))
