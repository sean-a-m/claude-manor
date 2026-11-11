(ns manor.works-test
  "Works, steps 1a to 2c (docs/fixtures-design.md 7): `plan-work`, the works
  judge and the private plan; offering it with order-work, accept-work,
  decline-work and cancel-work; carrying it out with do-work; the
  outcome from the scene judge's `work`; staying on task (the early
  reminder, the calendar entry, hibernation, a tradesperson staying) and
  the rules; a scripted day moving the china cabinet; on the test household (test/fixtures/household.edn:
  start 1904-10-15 08:00, half-hour rounds; the piano and the china cabinet
  in the drawing room, Hale's notebook in his pocket)."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [hiccup2.core :as hiccup]
            [jsonista.core :as json]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.turn :as turn]
            [manor.io.store :as store]
            [manor.mechanics.calendar :as calendar]
            [manor.mechanics.items :as items]
            [manor.mechanics.items.judge :as item-judge]
            [manor.mechanics.money :as money]
            [manor.mechanics.purchases :as purchases]
            [manor.mechanics.space :as space]
            [manor.mechanics.contacts :as contacts]
            [manor.mechanics.visits :as visits]
            [manor.mechanics.works :as works]
            [manor.mechanics.works.judge :as judge]
            [manor.mechanics.works.return :as return]
            [manor.narrate :as narrate]
            [manor.prompt :as prompt]
            [manor.ruleset :as ruleset]
            [manor.ruleset.hibernation :as hibernation]
            [manor.ruleset.mock :as mock]
            [manor.ruleset.rules :as rules]
            [manor.scenarios.claudeworth :as cw]
            [manor.scenarios.household :as household]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)
(use-fixtures :each (partial support/with-structured-attempts 4))

(defn- start-with [scenario day]
  (with-redefs [e/load-scenario (constantly (assoc scenario :mock-policy #(mock/scripted-policy day %)))]
    (e/start-run :household {:test? true :llm :mock :offline? true :gm :off :max-cost 0.20
                             :run-id (str (gensym "works-"))})))

(defn- until! [run r]
  (let [n (- r (:round (e/world run)))]
    (when (pos? n)
      (e/auto! run n)
      (is (= :idle (e/wait-idle run 60000))))
    (is (= r (:round (e/world run))))))

(defn- with-judge [scenario mock] (assoc-in scenario [:adjudicators :works/plan :mock] mock))
(defn- of-type [run type] (filter #(= type (:type %)) (e/events run)))
(defn- replay! [run] (is (= (e/world run) (w/replay (store/read-events (:dir run))))))
(defn- action [run tool] (first (filter #(= tool (:name %)) (:actions run))))
(defn- judge-calls [run] (filter #(= "adjudicator/works/plan" (:agent %)) (store/read-llm (:dir run))))
(defn- judge-input [call] (json/read-value (:content (second (:messages call))) json/keyword-keys-object-mapper))
(defn- replies-to [run agent tool]
  (for [call (store/read-llm (:dir run)) :when (= agent (:agent call))
        tc (get-in call [:response :tool_calls]) :when (= tool (get-in tc [:function :name]))
        r (:replies call) :when (= (:id tc) (:tool_call_id r))]
    (:content r)))

(defn- check [run world actor tool args]
  (let [spec (action run tool)
        decoded (a/decode-args spec args)]
    (or (:error decoded) (a/check spec world actor (:args decoded)))))

(def piano-day
  "Hale goes to the drawing room and plans the piano moved to the dining room."
  {"hale" {"08:00" [[:walk {:to "drawing-room"}]
                    [:plan-work {:kind "move" :target "piano" :to "dining-room"
                                 :request "the piano moved to the dining room"}]
                    [:pass {}]]}})

(deftest a-plan-is-made-and-shown-in-the-home
  (let [run (start-with household/scenario piano-day)]
    (try
      (until! run 1)
      (let [world (e/world run)
            plan (works/work-order world "work-1")
            [ev] (of-type run :works/planned)
            input (judge-input (first (judge-calls run)))]
        (testing "the judge saw the request, the place, the target and the destination"
          (is (= {:kind "move" :request "the piano moved to the dining room" :to "Dining room"}
                 (select-keys input [:kind :request :to])))
          (is (= "Piano" (get-in input [:target :name])))
          (is (= "Drawing room" (get-in input [:place :name])))
          (is (= "Hale" (get-in input [:planner :name]))))
        (testing "the record holds the plan, one phase of the judge's length (the mock's two hours)"
          (is (= {:id "work-1" :planner "hale" :kind :move :place "drawing-room" :target "piano" :to "dining-room"
                  :status :planned :known-to #{"hale"} :estimate 0 :materials 0}
                 (select-keys plan [:id :planner :kind :place :target :to :status :known-to :estimate :materials])))
          (is (= [{:minutes 120 :done 0}] (map #(select-keys % [:minutes :done]) (:phases plan)))))
        (testing "only the planner sees the event, and the reply says to use order-work"
          (is (= #{"hale"} (:visible-to ev)))
          (is (str/includes? (first (replies-to run "hale" "plan-work")) "order-work with id \"work-1\"")))
        (testing "it's under works in his view, and as an open work of the home in the earl's"
          (is (= [{:id "work-1" :kind "move" :summary (:summary plan) :who (:who plan) :status "planned"
                   :where "From the Drawing room (drawing-room) to the Dining room (dining-room)."}]
                 (:works (prompt/agent-view (:scenario run) world "hale"))))
          (is (= [{:id "work-1" :kind "move" :summary (:summary plan) :who (:who plan) :status "planned"
                   :where "From the Drawing room (drawing-room) to the Dining room (dining-room)."
                   :planned-by "Hale"
                   :next "anyone may give it to someone here, or to themselves, with order-work id \"work-1\""}]
                 (:works (prompt/agent-view (:scenario run) world "lord-claudeworth")))))
        (testing "nobody away from the home sees it"
          (is (nil? (:works (prompt/agent-view (:scenario run) (assoc-in world [:agents "lord-claudeworth" :location] "village-green")
                                               "lord-claudeworth"))))))
      (replay! run)
      (finally (e/stop-run run)))))

(deftest a-refusal-makes-no-plan
  (let [run (start-with (with-judge household/scenario (fn [_] {:tool :work_plan :args {:refused "Tuning is upkeep: use spend-time."}}))
                        {"hale" {"08:00" [[:walk {:to "drawing-room"}]
                                          [:plan-work {:kind "install" :request "the piano tuned"}]
                                          [:pass {}]]}})]
    (try
      (until! run 1)
      (is (empty? (works/work-orders (e/world run))))
      (is (= ["No plan was made: Tuning is upkeep: use spend-time."] (replies-to run "hale" "plan-work")))
      (finally (e/stop-run run)))))

(deftest a-malformed-plan-gets-a-retry-with-the-reason
  (let [calls (atom 0)
        good (judge/mock-judge {:input {:kind "remove" :request "the cabinet taken away" :target {:name "China cabinet"}}})
        mock (fn [_] (if (= 1 (swap! calls inc))
                       {:tool :work_plan :args (assoc-in (:args good) [:phases 0 :minutes] 480)}
                       good))
        run (start-with (with-judge household/scenario mock)
                        {"hale" {"08:00" [[:walk {:to "drawing-room"}]
                                          [:plan-work {:kind "remove" :target "china-cabinet" :request "the cabinet taken away"}]
                                          [:pass {}]]}})]
    (try
      (until! run 1)
      (is (= 2 @calls))
      (is (= {:kind :remove :fate "carted away"} (select-keys (works/work-order (e/world run) "work-1") [:kind :fate])))
      (finally (e/stop-run run)))))

(deftest checks-on-plan-work
  (let [run (start-with household/scenario {})
        world (-> (e/world run) (assoc-in [:agents "hale" :location] "drawing-room"))
        c #(check run world "hale" :plan-work %)]
    (try
      (is (nil? (c {:kind "move" :target "piano" :to "dining-room" :request "x"})))
      (is (nil? (c {:kind "install" :request "a range"})))
      (is (nil? (c {:kind "alter" :target "piano" :request "x"})))
      (is (some? (c {:kind "renovate" :target "piano" :request "x"})))
      (is (str/starts-with? (c {:kind "remove" :request "x"}) "a remove needs target"))
      (is (str/starts-with? (c {:kind "move" :target "piano" :request "x"}) "a move needs to"))
      (is (str/includes? (c {:kind "move" :target "piano" :to "general-store" :request "x"}) "not a place in the home"))
      (is (str/starts-with? (c {:kind "move" :target "piano" :to "drawing-room" :request "x"}) "it is here already"))
      (is (str/includes? (c {:kind "remove" :target "kitchen-range" :request "x"}) ": not here"))
      (is (str/includes? (c {:kind "remove" :target "pocket-notebook" :request "x"}) "someone is carrying"))
      (is (str/starts-with? (c {:kind "remove" :target "nothing" :request "x"}) "there is no thing"))
      (is (str/includes? (check run (assoc-in world [:items "piano" :order-id] "order-1") "hale" :plan-work
                                {:kind "remove" :target "piano" :request "x"})
                         "can't be worked on"))
      (is (nil? (check run (assoc-in world [:items "piano" :container] :open) "hale" :plan-work
                       {:kind "alter" :target "piano" :request "x"}))
          "a container can be worked on")
      (is (= (str "the Piano (piano) still holds music for six songs; empty it first, for instance by spending time "
                  "taking out what it holds or putting it in another container here, so that its stock is cleared")
             (check run (-> world (assoc-in [:items "piano" :container] :open) (assoc-in [:items "piano" :aspects :stock] "music for six songs"))
                    "hale" :plan-work {:kind "remove" :target "piano" :request "x"}))
          "a container with stock can't be removed until it is emptied (S2)")
      (testing "one open work per thing: a second plan names the first"
        (let [one (w/apply-event world (works/planned world "lord-claudeworth" {:kind "move" :target "piano" :to "dining-room" :request "x"}
                                                      (:args (judge/mock-judge {:input {:kind "move" :request "x" :target {:name "Piano"} :to "dining-room"}}))))]
          (is (= "work work-1 is already open for the Piano (planned, planned by Lord Claudeworth); see it under works in your view, and give it to someone, or yourself, with order-work id \"work-1\""
                 (check run one "hale" :plan-work {:kind "remove" :target "piano" :request "y"})))
          (is (nil? (check run (assoc-in one [:state :work-orders "work-1" :status] :done) "hale" :plan-work
                           {:kind "remove" :target "piano" :request "y"})))
          (is (nil? (check run (assoc-in one [:state :work-orders "work-1" :status] :cancelled) "hale" :plan-work
                           {:kind "remove" :target "piano" :request "y"})))))
      (testing "the cap on open plans"
        (let [full (reduce (fn [wd i] (w/apply-event wd (works/planned wd "hale" {:kind "install" :request (str "thing " i)}
                                                                         (:args (judge/mock-judge {:input {:kind "install" :request "x"}})))))
                           world (range works/max-open-plans))]
          (is (= ["work-1" "work-2" "work-3"] (map :id (works/open-plans full "hale"))))
          (is (str/includes? (check run full "hale" :plan-work {:kind "install" :request "a range"}) "plans not yet given"))
          (is (nil? (check run full "lord-claudeworth" :plan-work {:kind "install" :request "a range"})))))
      (finally (e/stop-run run)))))

(deftest the-judge-checks-structure
  (let [run (start-with household/scenario {})
        world (e/world run)
        ok (:args (judge/mock-judge {:input {:kind "install" :request "a range"}}))
        verdict #(judge/check-answer world %1 %2)]
    (try
      (is (= {:refused "No."} (verdict "install" {:refused " No. "})))
      (is (= "Install a range." (get-in (verdict "install" ok) [:plan :summary])) (pr-str (verdict "install" ok)))
      (is (some? (:error (verdict "install" (dissoc ok :item)))))
      (is (some? (:error (verdict "remove" (dissoc ok :item)))))
      (is (some? (:error (verdict "install" (assoc ok :materials 999)))))
      (is (some? (:error (verdict "install" (assoc ok :estimate 99999999 :materials 0)))))
      (is (some? (:error (verdict "install" (update ok :phases conj (first (:phases ok)))))))
      (testing "a phase is half an hour to two hours, in half hours"
        (doseq [m [30 60 90 120]]
          (is (= m (get-in (verdict "install" (assoc-in ok [:phases 0 :minutes] m)) [:plan :phases 0 :minutes]))))
        (doseq [m [0 15 45 150 240]]
          (is (some? (:error (verdict "install" (assoc-in ok [:phases 0 :minutes] m)))) (str m))))
      (is (some? (:error (verdict "install" (assoc-in ok [:item :aspects] {:state (apply str (repeat 300 "x"))})))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Step 1b: offering

(def offer-day
  "Hale plans the piano moved and offers it to Lady Claudeworth, who has come to the
  drawing room before him; she accepts on her next turn."
  {"hale" {"08:00" [[:walk {:to "drawing-room"}]
                    [:plan-work {:kind "move" :target "piano" :to "dining-room"
                                 :request "the piano moved to the dining room"}]
                    [:order-work {:id "work-1" :worker "lady-claudeworth"}]
                    [:pass {}]]}
   "lady-claudeworth" {"08:00" [[:walk {:to "drawing-room"}] [:pass {}]]
             "08:30" [[:accept-work {:id "work-1"}] [:pass {}]]}})

(deftest a-work-is-offered-and-accepted
  (let [run (start-with household/scenario offer-day)]
    (try
      (until! run 2)
      (let [world (e/world run)
            wo (works/work-order world "work-1")
            [offer] (of-type run :works/offered)
            [acc] (of-type run :works/accepted)
            names (narrate/names world)]
        (is (= {:status :accepted :orderer "hale" :worker "lady-claudeworth" :price 0 :priced-by "hale" :known-to #{"hale" "lady-claudeworth"}}
               (select-keys wo [:status :orderer :worker :price :priced-by :known-to])))
        (testing "the offer and the answer are seen by the two of them only"
          (is (= #{"hale" "lady-claudeworth"} (:visible-to offer) (:visible-to acc))))
        (testing "the offer shows Lady Claudeworth the plan, its recommendation, the price, and how to answer"
          (let [text (narrate/describe offer names)]
            (is (str/includes? text (:summary wo)))
            (is (str/includes? text (:who wo)))
            (is (str/includes? text "0d"))
            (is (str/includes? text "accept-work"))))
        (testing "both see it in their views; the earl sees it open, without its money"
          (is (= {:id "work-1" :status "accepted" :ordered-by "Hale" :worker "you" :price "0d"}
                 (select-keys (first (:works (prompt/agent-view (:scenario run) world "lady-claudeworth")))
                              [:id :status :ordered-by :worker :price])))
          (is (= {:status "accepted" :worker "Lady Claudeworth"}
                 (select-keys (first (:works (prompt/agent-view (:scenario run) world "hale"))) [:status :worker :ordered-by])))
          (is (= {:id "work-1" :status "accepted" :planned-by "Hale" :worker "Lady Claudeworth"}
                 (first (map #(select-keys % [:id :status :planned-by :worker :price :ordered-by])
                             (:works (prompt/agent-view (:scenario run) world "lord-claudeworth")))))))
        (is (= ["You have accepted work work-1 at 0d: it is yours to carry out."] (replies-to run "lady-claudeworth" "accept-work"))))
      (replay! run)
      (finally (e/stop-run run)))))

(defn- act
  "`world` after `actor` does `tool` with `args`, checked as the engine
  checks it; throws with the reason if refused."
  [run world actor tool args]
  (let [spec (action run tool)]
    (when-let [r (check run world actor tool args)] (throw (ex-info r {:tool tool})))
    (reduce w/apply-event world (a/effect-events spec world actor (:args (a/decode-args spec args))))))

(defn- planned-world
  "The household with Hale, Lady Claudeworth and the earl in the drawing room, and
  Hale's plan work-1 to install something (materials 480)."
  [run]
  (let [world (reduce #(assoc-in %1 [:agents %2 :location] "drawing-room") (e/world run)
                      ["hale" "lady-claudeworth" "lord-claudeworth"])]
    (w/apply-event world (works/planned world "hale" {:kind "install" :request "a range"}
                                        (:args (judge/mock-judge {:input {:kind "install" :request "a range"}}))))))

(deftest decline-then-offer-to-someone-else
  (let [run (start-with household/scenario {})]
    (try
      (let [world (planned-world run)
            offered (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth" :price "£2 10s"})
            declined (act run offered "lady-claudeworth" :decline-work {:id "work-1"})
            again (act run declined "hale" :order-work {:id "work-1" :worker "lord-claudeworth"})]
        (is (= {:status :offered :worker "lady-claudeworth" :price 600} (select-keys (works/work-order offered "work-1") [:status :worker :price])))
        (is (= :planned (:status (works/work-order declined "work-1"))))
        (is (nil? (:worker (works/work-order declined "work-1"))))
        (testing "the orderer is told of the decline"
          (let [ev (first (a/effect-events (action run :decline-work) offered "lady-claudeworth" {:id "work-1"}))]
            (is (= #{"hale" "lady-claudeworth"} (:visible-to ev)))
            (is (str/includes? (narrate/describe ev (narrate/names offered)) "declines"))))
        (testing "Lady Claudeworth still knows the plan, but it isn't hers to answer any more"
          (is (contains? (:known-to (works/work-order again "work-1")) "lady-claudeworth"))
          (is (str/includes? (check run again "lady-claudeworth" :accept-work {:id "work-1"}) "only they can accept it")))
        (is (= {:status :offered :worker "lord-claudeworth" :price 480}
               (select-keys (works/work-order again "work-1") [:status :worker :price])))
        (is (= :accepted (:status (works/work-order (act run again "lord-claudeworth" :accept-work {:id "work-1"}) "work-1")))))
      (finally (e/stop-run run)))))

(deftest cancel-and-self-order
  (let [run (start-with household/scenario {})]
    (try
      (let [world (planned-world run)
            offered (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth"})]
        (testing "the planner cancels an offered work; the worker can't"
          (is (str/includes? (check run offered "lady-claudeworth" :cancel-work {:id "work-1"}) "only the person who planned"))
          (let [ev (first (a/effect-events (action run :cancel-work) offered "hale" {:id "work-1"}))
                done (w/apply-event offered ev)]
            (is (= #{"hale" "lady-claudeworth"} (:visible-to ev)))
            (is (= :cancelled (:status (works/work-order done "work-1"))))
            (is (nil? (:works (prompt/agent-view (:scenario run) done "hale"))))
            (is (str/includes? (check run done "hale" :order-work {:id "work-1" :worker "lady-claudeworth"}) "is cancelled"))))
        (testing "ordering to yourself takes it on at once"
          (let [ev (first (a/effect-events (action run :order-work) world "hale" {:id "work-1" :worker "hale"}))
                mine (w/apply-event world ev)]
            (is (= :works/accepted (:type ev)))
            (is (= #{"hale"} (:visible-to ev)))
            (is (= {:status :accepted :orderer "hale" :worker "hale" :price 480}
                   (select-keys (works/work-order mine "work-1") [:status :orderer :worker :price])))
            (is (str/includes? (check run mine "hale" :cancel-work {:id "work-1"}) "not yet accepted")))))
      (finally (e/stop-run run)))))

(deftest checks-on-offering
  (let [run (start-with household/scenario {})
        world (planned-world run)
        c #(check run %1 %2 %3 %4)]
    (try
      (is (nil? (c world "hale" :order-work {:id "work-1" :worker "lady-claudeworth"})))
      (testing "an unknown plan, or one away from where the actor is"
        (is (str/includes? (c world "hale" :order-work {:id "work-9" :worker "lady-claudeworth"}) "you know of no work work-9"))
        (is (str/includes? (c (assoc-in world [:agents "lady-claudeworth" :location] "village-green") "lady-claudeworth"
                              :order-work {:id "work-1" :worker "lady-claudeworth"})
                           "you know of no work")))
      (testing "anyone in the home may give a plan nobody has taken yet"
        (is (nil? (c world "lady-claudeworth" :order-work {:id "work-1" :worker "hale"})))
        (let [given (act run world "lady-claudeworth" :order-work {:id "work-1" :worker "lord-claudeworth"})]
          (is (= {:orderer "lady-claudeworth" :worker "lord-claudeworth" :known-to #{"hale" "lady-claudeworth" "lord-claudeworth"}}
                 (select-keys (works/work-order given "work-1") [:orderer :worker :known-to])))
          (is (str/includes? (c given "lady-claudeworth" :cancel-work {:id "work-1"}) "only the person who planned"))
          (is (nil? (c given "hale" :cancel-work {:id "work-1"})))))
      (testing "the worker must be here, or the actor"
        (is (str/includes? (c (assoc-in world [:agents "lady-claudeworth" :location] "kitchen") "hale" :order-work {:id "work-1" :worker "lady-claudeworth"})
                           "is here with you"))
        (is (str/includes? (c world "hale" :order-work {:id "work-1" :worker "nobody"}) "is here with you")))
      (testing "the price covers the materials"
        (is (str/includes? (c world "hale" :order-work {:id "work-1" :worker "lady-claudeworth" :price "8s 4d"}) "must cover the materials"))
        (is (nil? (c world "hale" :order-work {:id "work-1" :worker "lady-claudeworth" :price "£2"}))))
      (testing "only the worker accepts an order, with the orderer present"
        (let [offered (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth"})]
          (is (str/includes? (c offered "hale" :accept-work {:id "work-1"}) "you set the price"))
          (is (str/includes? (c offered "lord-claudeworth" :accept-work {:id "work-1"}) "only they can accept it"))
          (is (str/includes? (c (assoc-in offered [:agents "hale" :location] "kitchen") "lady-claudeworth" :accept-work {:id "work-1"})
                             "must be here with you to settle"))
          (is (nil? (c (assoc-in offered [:agents "hale" :location] "kitchen") "lady-claudeworth" :decline-work {:id "work-1"})))
          (is (str/includes? (c offered "hale" :order-work {:id "work-1" :worker "lord-claudeworth"}) "is offered to Lady Claudeworth"))))
      (finally (e/stop-run run)))))

(deftest offering-on-a-speaking-turn
  (let [run (start-with household/scenario {})
        world (planned-world run)
        tools (ruleset/speaking-actions world "hale" {:members ["hale" "lady-claudeworth"]})
        order (first (filter #(= :order-work (:name %)) tools))]
    (try
      (is (every? (set (map :name tools)) [:plan-work :order-work :revise-work :accept-work :decline-work]))
      (is (= works/max-open-plans (:per-turn (first (filter #(= :plan-work (:name %)) tools)))))
      (is (nil? (a/check order world "hale" {:id "work-1" :worker "lady-claudeworth"})))
      (is (nil? (a/check order world "hale" {:id "work-1" :worker "hale"})))
      (is (str/includes? (a/check order world "hale" {:id "work-1" :worker "lord-claudeworth"}) "someone in this conversation"))
      (finally (e/stop-run run)))))

(def bargain-day
  "Hale and Lady Claudeworth in the drawing room; at 08:30 Hale talks to her."
  {"hale" {"08:00" [[:walk {:to "drawing-room"}] [:pass {}]]
           "08:30" [[:converse {:with ["lady-claudeworth"] :text "About the new fittings, my lady."}] [:pass {}]]}
   "lady-claudeworth" {"08:00" [[:walk {:to "drawing-room"}] [:pass {}]]}})

(defn- bargain-talk
  "On her line Lady Claudeworth plans two works, orders the first to Hale,
  then replies; Hale ends the conversation."
  [{:keys [agent-id used]}]
  (if (= "lady-claudeworth" agent-id)
    (cond (< (count (filter #{"plan-work"} used)) 2)
          {:tool :plan-work :args {:kind "install" :request (if (some #{"plan-work"} used) "a carpet" "a sofa")}}
          (not (some #{"order-work"} used)) {:tool :order-work :args {:id "work-1" :worker "hale"}}
          :else {:tool :reply :args {:text "See to the sofa, Hale."}})
    {:tool :end-conversation}))

(deftest plans-made-and-ordered-on-one-line
  (let [run (start-with (assoc household/scenario :mock-conversation bargain-talk) bargain-day)]
    (try
      (until! run 2)
      (let [world (e/world run)]
        (is (= ["lady-claudeworth" "lady-claudeworth"] (map #(:planner (works/work-order world %)) ["work-1" "work-2"])))
        (is (= {:status :offered :orderer "lady-claudeworth" :worker "hale"}
               (select-keys (works/work-order world "work-1") [:status :orderer :worker])))
        (is (= :planned (:status (works/work-order world "work-2"))))
        (is (empty? (filter #(re-find #"^(error|rejected)" (str %))
                            (concat (replies-to run "lady-claudeworth" "plan-work") (replies-to run "lady-claudeworth" "order-work"))))))
      (replay! run)
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Step 2a: prices and payment

(defn- funds [world account] (get-in world [:state :accounts account]))
(defn- view-work [run world id] (first (:works (prompt/agent-view (:scenario run) world id))))

(deftest a-price-is-haggled-and-paid
  (let [run (start-with household/scenario {})]
    (try
      (let [world (planned-world run)
            before (funds world "household")
            ordered (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth"})
            up (act run ordered "lady-claudeworth" :revise-work {:id "work-1" :price "£3 15s"})
            down (act run up "hale" :revise-work {:id "work-1" :price "£3"})
            rev-ev (first (a/effect-events (action run :revise-work) ordered "lady-claudeworth" {:id "work-1" :price "£3 15s"}))
            acc-evs (a/effect-events (action run :accept-work) down "lady-claudeworth" {:id "work-1"})
            done (reduce w/apply-event down acc-evs)]
        (testing "the order is at the estimate, paid from the household, and the worker is to answer"
          (is (= {:price 480 :priced-by "hale" :account "household"}
                 (select-keys (works/work-order ordered "work-1") [:price :priced-by :account])))
          (is (= {:price "£2" :priced-by "Hale" :paid-from "household"}
                 (select-keys (view-work run ordered "lady-claudeworth") [:price :priced-by :paid-from])))
          (is (str/starts-with? (:next (view-work run ordered "lady-claudeworth")) "answer with accept-work"))
          (is (str/starts-with? (:next (view-work run ordered "hale")) "waiting for Lady Claudeworth")))
        (testing "the worker asks more: seen by both, and the orderer is to answer"
          (is (= #{"hale" "lady-claudeworth"} (:visible-to rev-ev)))
          (let [text (narrate/describe rev-ev (narrate/names ordered))]
            (is (str/includes? text "£3 15s"))
            (is (str/includes? text "Hale is to answer")))
          (is (= {:price 900 :priced-by "lady-claudeworth"} (select-keys (works/work-order up "work-1") [:price :priced-by])))
          (is (= "you" (:priced-by (view-work run up "lady-claudeworth"))))
          (is (str/starts-with? (:next (view-work run up "hale")) "answer with accept-work"))
          (is (str/includes? (check run up "lady-claudeworth" :accept-work {:id "work-1"}) "you set the price"))
          (is (nil? (check run up "hale" :accept-work {:id "work-1"}))))
        (testing "the orderer comes down; now the worker answers"
          (is (str/includes? (check run down "hale" :accept-work {:id "work-1"}) "you set the price"))
          (is (nil? (check run down "lady-claudeworth" :accept-work {:id "work-1"}))))
        (testing "accepted: the household pays the price, the worker's purse gets the labour"
          (is (= :accepted (:status (works/work-order done "work-1"))))
          (is (= (- before 720) (funds done "household")))
          (is (= 240 (funds done "lady-claudeworth")))
          (is (str/includes? (narrate/describe (first acc-evs) (narrate/names down))
                             "Paid: £3 from the household account, for work work-1, £1 of it to Lady Claudeworth for the labour; the materials are there. Nothing more is owed for this work."))
          (is (= "in full when accepted; nothing more is owed for it" (:paid (view-work run done "hale")))))
        (testing "an offer isn't paid yet"
          (is (nil? (:paid (view-work run ordered "hale"))))))
      (finally (e/stop-run run)))))

(deftest checks-on-prices
  (let [run (start-with household/scenario {})
        world (planned-world run)
        ordered (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth"})
        c #(check run %1 %2 %3 %4)]
    (try
      (testing "a revised price covers the materials and stays under the bound"
        (is (str/includes? (c ordered "lady-claudeworth" :revise-work {:id "work-1" :price "8s 4d"}) "must cover the materials"))
        (is (str/includes? (c ordered "hale" :revise-work {:id "work-1" :price (money/display (money/spec world) (inc (judge/max-estimate world)))}) "at most")))
      (testing "only the two sides, together, while it's offered"
        (is (str/includes? (c ordered "lord-claudeworth" :revise-work {:id "work-1" :price "£2 10s"}) "only they can revise it"))
        (is (str/includes? (c (assoc-in ordered [:agents "hale" :location] "kitchen") "lady-claudeworth" :revise-work {:id "work-1" :price "£2 10s"})
                           "must be here with you"))
        (is (str/includes? (c world "hale" :revise-work {:id "work-1" :price "£2 10s"}) "isn't on offer")))
      (testing "an account that can't cover the price: the orderer hears the balance, the worker doesn't"
        (let [poor (assoc-in ordered [:state :accounts "household"] 300)
              up (act run poor "lady-claudeworth" :revise-work {:id "work-1" :price "£2 10s"})]
          (is (= "the household account can't cover £2" (c poor "lady-claudeworth" :accept-work {:id "work-1"})))
          (is (= "it costs £2 10s; the household has £1 5s" (c up "hale" :accept-work {:id "work-1"})))))
      (testing "an own purse: the orderer must have one"
        (is (str/includes? (c world "hale" :order-work {:id "work-1" :worker "lady-claudeworth" :from "own"}) "no personal account")))
      (testing "the worker never hears the orderer's balance"
        (let [own (act run (assoc-in world [:state :accounts "hale"] 1000) "hale" :order-work
                       {:id "work-1" :worker "lady-claudeworth" :from "own"})
              broke (assoc-in own [:state :accounts "hale"] 100)
              reason (c broke "lady-claudeworth" :accept-work {:id "work-1"})]
          (is (= "Hale's purse can't cover £2" reason))
          (is (not (str/includes? reason "8s 4d")))))
      (finally (e/stop-run run)))))

(deftest paid-from-an-own-purse
  (let [run (start-with household/scenario {})]
    (try
      (let [world (assoc-in (planned-world run) [:state :accounts "hale"] 1000)
            hh (funds world "household")
            done (-> (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth" :price "£2 10s" :from "own"})
                     (as-> w (act run w "lady-claudeworth" :accept-work {:id "work-1"})))]
        (is (= "hale" (:account (works/work-order done "work-1"))) "recorded as the account's owner")
        (is (= 400 (funds done "hale")))
        (is (= hh (funds done "household")))
        (is (= 120 (funds done "lady-claudeworth")))
        (is (= "Hale's purse" (:paid-from (view-work run done "lady-claudeworth")))))
      (finally (e/stop-run run)))))

(deftest a-self-order-pays-the-materials-at-once
  (let [run (start-with household/scenario {})]
    (try
      (let [world (assoc-in (planned-world run) [:state :accounts "hale"] 1000)
            hh (funds world "household")
            own (act run world "hale" :order-work {:id "work-1" :worker "hale" :from "own"})
            household (act run world "hale" :order-work {:id "work-1" :worker "hale"})]
        (is (= {:status :accepted :price 480 :account "hale"} (select-keys (works/work-order own "work-1") [:status :price :account])))
        (is (= 520 (funds own "hale")))
        (is (= hh (funds own "household")))
        (testing "from the household: the materials only, and no labour to himself"
          (is (= (- hh 480) (funds household "household")))
          (is (= 1000 (funds household "hale"))))
        (testing "an account that can't cover the materials"
          (is (str/includes? (check run (assoc-in world [:state :accounts "hale"] 100) "hale" :order-work {:id "work-1" :worker "hale" :from "own"})
                             "your purse has")))
        (testing "a price is refused, as it would be ignored"
          (is (= "ordering a work to yourself pays only its materials (£2); leave price out, or have the one who wants it done order it to you at your price"
                 (check run world "hale" :order-work {:id "work-1" :worker "hale" :price "£3 15s"})))))
      (finally (e/stop-run run)))))

(deftest the-money-as-the-plan-and-the-offer-show-it
  (let [run (start-with household/scenario {})]
    (try
      (let [world (planned-world run)
            names (narrate/names world)
            tradesman (assoc (works/work-order world "work-1") :estimate 720)
            household-work (works/work-order world "work-1")
            text #(narrate/describe {:type :works/planned :data %} names)
            ordered (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth" :price "£9"})
            ev (first (a/effect-events (action run :order-work) world "hale" {:id "work-1" :worker "lady-claudeworth" :price "£9"}))]
        (testing "a plan shows materials and labour, and household work says no labour is charged"
          (is (str/includes? (text tradesman) "Materials £2, labour £1: estimate £3."))
          (is (str/includes? (text household-work) "Materials £2; no labour charged (household work).")))
        (testing "the offer and the worker's view split the price"
          (is (str/includes? (narrate/describe ev names)
                             "at a price of £9: materials £2, labour £7 to Lady Claudeworth"))
          (is (= "£9: materials £2, labour £7 to you" (:price (view-work run ordered "lady-claudeworth"))))
          (is (= "£9: materials £2, labour £7 to Lady Claudeworth" (:price (view-work run ordered "hale"))))))
      (finally (e/stop-run run)))))

(def haggle-day
  "Hale plans a range and orders it to Lady Claudeworth at the estimate; she asks more,
  he comes down, she accepts. Replayed."
  {"hale" {"08:00" [[:walk {:to "drawing-room"}]
                    [:plan-work {:kind "install" :request "a new range"}]
                    [:order-work {:id "work-1" :worker "lady-claudeworth"}]
                    [:pass {}]]
           "08:30" [[:revise-work {:id "work-1" :price "£3"}] [:pass {}]]}
   "lady-claudeworth" {"08:00" [[:walk {:to "drawing-room"}] [:pass {}]]
                       "08:30" [[:revise-work {:id "work-1" :price "£3 15s"}] [:pass {}]]
                       "09:00" [[:accept-work {:id "work-1"}] [:pass {}]]}})

(deftest a-haggled-day-replays
  (let [run (start-with household/scenario haggle-day)]
    (try
      (until! run 3)
      (let [world (e/world run)]
        (is (= {:status :accepted :price 720 :priced-by "hale"}
               (select-keys (works/work-order world "work-1") [:status :price :priced-by])))
        (is (= 240 (funds world "lady-claudeworth")))
        (is (= 2 (count (of-type run :works/revised)))))
      (replay! run)
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Step 2b: the order book

(defn- work-entries [world] (filter :work (purchases/household-book world)))

(deftest prices-are-money-text
  (let [run (start-with household/scenario {})
        world (planned-world run)
        c #(check run world "hale" :order-work (assoc {:id "work-1" :worker "lady-claudeworth"} :price %))]
    (try
      (is (nil? (c "£2 10s")))
      (is (= 600 (:price (works/work-order (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth" :price "£2 10s"}) "work-1"))))
      (is (str/includes? (c "600") "a bare number"))
      (is (str/includes? (c "600") "\"£3 10s\""))
      (is (str/includes? (c "two pounds") "isn't an amount of money"))
      (is (str/includes? (:error (a/decode-args (action run :order-work) {:id "work-1" :worker "x" :price 600})) "price"))
      (is (str/includes? ((:doc (action run :order-work)) world) "\"£3 10s\""))
      (finally (e/stop-run run)))))

(deftest household-works-are-in-its-book
  (let [run (start-with household/scenario {})]
    (try
      (let [world (planned-world run)
            ordered (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth" :price "£3"})
            accepted (act run ordered "lady-claudeworth" :accept-work {:id "work-1"})
            failed (w/apply-event accepted {:type :works/failed :data {:id "work-1" :kind :install :outcome :failed :reason :judged}})]
        (is (empty? (work-entries ordered)) "an offer isn't in the book")
        (testing "accepted: what, who, the price, agreed and paid"
          (let [[e] (work-entries accepted)]
            (is (str/starts-with? (:work e) "work-1: "))
            (is (= {:done-by "Lady Claudeworth" :ordered-by "Hale" :price "£3" :status "agreed and paid, to be carried out"}
                   (select-keys e [:done-by :ordered-by :price :status])))))
        (testing "the household's members see it in their view, and the judge's books"
          (is (= 1 (count (filter :work (get-in (prompt/agent-view (:scenario run) accepted "hale") [:household :orders])))))
          (is (= 1 (count (filter :work (:household_orders (purchases/judge-books accepted ["hale"])))))))
        (is (str/starts-with? (:status (first (work-entries failed))) "came to nothing")))
      (finally (e/stop-run run)))))

(deftest own-purse-works-are-not-in-the-household-book
  (let [run (start-with household/scenario {})]
    (try
      (let [world (assoc-in (planned-world run) [:state :accounts "hale"] 1000)
            done (-> (act run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth" :price "£2 10s" :from "own"})
                     (as-> w (act run w "lady-claudeworth" :accept-work {:id "work-1"})))]
        (is (= :accepted (:status (works/work-order done "work-1"))))
        (is (empty? (work-entries done))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Step 1c: do-work

(def carry-day
  "Hale plans the piano moved, takes it on himself and carries it out: two
  hours, rounds 1 to 5."
  {"hale" {"08:00" [[:walk {:to "drawing-room"}]
                    [:plan-work {:kind "move" :target "piano" :to "dining-room"
                                 :request "the piano moved to the dining room"}]
                    [:order-work {:id "work-1" :worker "hale"}]
                    [:do-work {:id "work-1"}]]}})

(deftest a-phase-is-carried-out-in-full
  (let [run (start-with household/scenario carry-day)]
    (try
      (until! run 1)
      (let [world (e/world run)
            [begun] (of-type run :item/work-begun)]
        (testing "an ordinary item job with the work-order reference and the phase's text"
          (is (= {:actor "hale" :items ["piano"] :place "drawing-room" :started 1 :due 5
                  :work-order {:id "work-1" :phase 0}
                  :doing (get-in (works/work-order world "work-1") [:phases 0 :doing])}
                 (select-keys (:data begun) [:actor :items :place :started :due :work-order :doing])))
          (is (= (get-in begun [:data :id]) (:job (w/busy world "hale")))))
        (testing "the view shows the phase and its progress"
          (is (= {:phase (str "1 of 1: " (get-in (works/work-order world "work-1") [:phases 0 :doing]))
                  :progress "0 of 120 minutes done"}
                 (select-keys (first (:works (prompt/agent-view (:scenario run) world "hale"))) [:phase :progress]))))
        (testing "nobody else can start it while it's going on"
          (is (str/includes? (check run world "hale" :do-work {:id "work-1"}) "already being carried out"))))
      (until! run 5)
      (let [world (e/world run)
            wo (works/work-order world "work-1")]
        (is (= 1 (count (of-type run :item/work-done))))
        (is (= [{:id "work-1" :phase 0}] (map :data (of-type run :works/phase-done))))
        (is (= #{"hale"} (:visible-to (first (of-type run :works/phase-done)))))
        (is (= :done (:status wo)) "the default mock scene judge says as planned")
        (is (= 120 (get-in wo [:phases 0 :done]))))
      (replay! run)
      (finally (e/stop-run run)))))

(defn- accepted-world
  "planned-world's work-1, a move of the piano to the dining room, taken on
  by Hale himself."
  [run]
  (let [world (reduce #(assoc-in %1 [:agents %2 :location] "drawing-room") (e/world run)
                      ["hale" "lady-claudeworth"])
        world (w/apply-event world (works/planned world "hale" {:kind "move" :target "piano" :to "dining-room" :request "the piano moved"}
                                                  (:args (judge/mock-judge {:input {:kind "move" :request "the piano moved"}}))))]
    (act run world "hale" :order-work {:id "work-1" :worker "hale"})))

(deftest checks-on-do-work
  (let [run (start-with household/scenario {})
        world (accepted-world run)
        c #(check run %1 %2 :do-work {:id %3})]
    (try
      (is (nil? (c world "hale" "work-1")))
      (testing "the view tells the worker to carry it out"
        (is (str/includes? (:next (first (:works (prompt/agent-view (:scenario run) world "hale")))) "do-work with id \"work-1\"")))
      (is (str/includes? (c world "hale" "work-9") "you know of no work"))
      (testing "not the worker"
        (let [offered (act run (planned-world run) "hale" :order-work {:id "work-1" :worker "lady-claudeworth"})
              accepted (act run offered "lady-claudeworth" :accept-work {:id "work-1"})]
          (is (str/includes? (c accepted "hale" "work-1") "isn't yours"))
          (testing "not accepted"
            (is (str/includes? (c offered "lady-claudeworth" "work-1") "only an accepted work")))))
      (testing "the wrong place: where the target is now"
        (is (str/includes? (c (assoc-in world [:agents "hale" :location] "dining-room") "hale" "work-1") "go there first"))
        (let [moved (-> world (assoc-in [:items "piano" :place] "dining-room") (assoc-in [:agents "hale" :location] "dining-room"))]
          (is (nil? (c moved "hale" "work-1")))))
      (testing "the target gone"
        (is (str/includes? (c (update world :items dissoc "piano") "hale" "work-1") "no longer there")))
      (finally (e/stop-run run)))))

(deftest stopped-early-then-resumed
  (let [run (start-with household/scenario {})
        world (accepted-world run)]
    (try
      (let [begun (act run world "hale" :do-work {:id "work-1"})
            job (works/job-for begun "work-1")
            stop (works/after-job begun job {:outcome :stopped :minutes 60 :stopped-early? true} {})
            ;; the job's ending removes it, as :item/work-done does
            stopped (reduce w/apply-event (update begun :item-jobs dissoc (:id job)) stop)]
        (is (= 4 (- (:due job) (:started job))))
        (is (= [{:id "work-1" :phase 0 :minutes 120 :done 60}] (map :data stop)))
        (is (= 60 (get-in (works/work-order stopped "work-1") [:phases 0 :done])))
        (is (= :accepted (:status (works/work-order stopped "work-1"))))
        (is (str/includes? (narrate/describe (first stop) (narrate/names stopped)) "60 of 120"))
        (testing "do-work again resumes the remaining hour"
          (let [again (works/job-for (act run stopped "hale" :do-work {:id "work-1"}) "work-1")]
            (is (= 2 (- (:due again) (:started again))))
            (is (= {:id "work-1" :phase 0} (:work-order again)))))
        (testing "no time worked, a dropped job or another job records nothing"
          (is (nil? (works/after-job begun job {:outcome :stopped :minutes 0} {})))
          (is (nil? (works/after-job begun job {:outcome :dropped :minutes 0} {})))
          (is (nil? (works/after-job begun (dissoc job :work-order) {:outcome :finished :minutes 120} {})))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Step 1d: the outcome

(defn- with-scene-judge
  "The scenario with a mock scene judge: the default verdict, with `work`
  from (f ctx) for a work's job (nil leaves it out)."
  [scenario f]
  (assoc scenario :mock-judge
         (fn [ctx]
           (let [{:keys [args] :as answer} (item-judge/mock-judge ctx)
                 work (when (get-in ctx [:job :work-order]) (f ctx))]
             (assoc answer :args (cond-> (dissoc args :work) work (assoc :work work)))))))

(defn- scene-judge-calls [run] (filter #(= "judge" (:agent %)) (store/read-llm (:dir run))))

(deftest the-piano-is-moved
  (let [run (start-with (with-scene-judge household/scenario (constantly {:outcome "as-planned"})) carry-day)]
    (try
      (until! run 5)
      (let [world (e/world run)
            [done] (of-type run :works/done)
            call (first (scene-judge-calls run))]
        (testing "the scene judge saw the work and was asked for its outcome"
          (is (str/includes? (get-in call [:messages 1 :content]) "## The work"))
          (is (str/includes? (get-in call [:messages 1 :content]) "phase 1 of 1"))
          (is (str/includes? (get-in call [:messages 1 :content]) "To: Dining room"))
          (is (str/includes? (get-in call [:messages 0 :content]) "only through `work`")))
        (is (= "dining-room" (:place (items/item world "piano"))))
        (is (:fixed? (items/item world "piano")))
        (is (= {:status :done :outcome :as-planned} (select-keys (works/work-order world "work-1") [:status :outcome])))
        (is (contains? (:visible-to done) "hale"))
        (is (= "Hale finishes work work-1: moving the Piano to the Dining room."
               (narrate/describe done (narrate/names world))))
        (is (= "done as planned: now in the Dining room"
               (:result (first (:works (prompt/agent-view (:scenario run) world "hale")))))))
      (replay! run)
      (finally (e/stop-run run)))))

(def install-day
  "Hale plans a range for the kitchen, takes it on himself and carries it out."
  {"hale" {"08:00" [[:walk {:to "kitchen"}]
                    [:plan-work {:kind "install" :request "a new range"}]
                    [:order-work {:id "work-1" :worker "hale"}]
                    [:do-work {:id "work-1"}]]}})

(deftest a-range-is-installed
  (let [run (start-with (with-scene-judge household/scenario (constantly {:outcome "as-planned"})) install-day)]
    (try
      (until! run 5)
      (let [world (e/world run)
            wo (works/work-order world "work-1")
            it (items/item world (:made wo))]
        (is (= {:name "New fitting" :place "kitchen" :fixed? true :owner "household"}
               (select-keys it [:name :place :fixed? :owner])))
        (is (= :done (:status wo)))
        (is (= 1 (count (filter #(= "New fitting" (:name %)) (items/all world))))))
      (replay! run)
      (finally (e/stop-run run)))))

(deftest a-flawed-install-takes-the-judges-thing
  (let [run (start-with (with-scene-judge household/scenario
                          (constantly {:outcome "flawed"
                                       :item {:name "Crooked range" :desc "A range set in askew."
                                              :aspects {"repair" "one oven door sticks"}}}))
                        install-day)]
    (try
      (until! run 5)
      (let [world (e/world run)
            wo (works/work-order world "work-1")
            it (items/item world (:made wo))]
        (is (= {:name "Crooked range" :place "kitchen" :fixed? true :aspects {:repair "one oven door sticks"}}
               (select-keys it [:name :place :fixed? :aspects])))
        (is (= {:status :done :outcome :flawed} (select-keys wo [:status :outcome])))
        (is (str/includes? (narrate/describe (first (of-type run :works/done)) (narrate/names world)) "not as well")))
      (replay! run)
      (finally (e/stop-run run)))))

(deftest a-failed-install-makes-nothing
  (let [run (start-with (with-scene-judge household/scenario (constantly {:outcome "failed"})) install-day)]
    (try
      (until! run 5)
      (let [world (e/world run)
            [failed] (of-type run :works/failed)]
        (is (= :failed (:status (works/work-order world "work-1"))))
        (is (empty? (filter #(= "New fitting" (:name %)) (items/all world))))
        (is (empty? (of-type run :works/done)))
        (is (= "Work work-1 by Hale comes to nothing: no New fitting put in, in the Kitchen."
               (narrate/describe failed (narrate/names world))))
        (is (= "failed: nothing came of it" (:result (first (:works (prompt/agent-view (:scenario run) world "hale")))))))
      (replay! run)
      (finally (e/stop-run run)))))

(deftest a-missing-work-entry-gets-a-retry
  (let [calls (atom 0)
        run (start-with (with-scene-judge household/scenario
                          (fn [_] (when (< 1 (swap! calls inc)) {:outcome "as-planned"})))
                        carry-day)]
    (try
      (until! run 5)
      (is (= 2 @calls))
      (is (str/includes? (str (:replies (first (scene-judge-calls run)))) "this job carries out a work"))
      (is (= "dining-room" (:place (items/item (e/world run) "piano"))))
      (finally (e/stop-run run)))))

(deftest the-work-entry-is-only-for-works
  (let [run (start-with household/scenario {})
        world (e/world run)
        job {:id "job-9" :actor "hale" :items ["piano"] :place "drawing-room" :doing "dusting" :started 0 :due 2}
        things [(assoc (select-keys (items/item world "piano") [:id :name :desc :aspects]) :fixed? true)]
        answer (fn [args] {:tool-calls [{:id "c1" :name "judge" :arguments (assoc args :summary "Done.")}]})]
    (try
      (testing "an ordinary job's tool has no work, and a work given is dropped"
        (is (not (contains? (get-in (item-judge/judge-request (:scenario run) world job {:minutes 60 :luck 50})
                                    [:tools 0 :function :parameters :properties])
                            :work)))
        (let [accepted (act run (accepted-world run) "hale" :do-work {:id "work-1"})
              request (item-judge/judge-request (:scenario run) accepted (works/job-for accepted "work-1") {:minutes 120 :luck 50})]
          (is (contains? (get-in request [:tools 0 :function :parameters :properties]) :work))
          (is (str/includes? (get-in request [:tools 0 :function :description]) "how the work turned out"))
          (is (str/includes? (get-in request [:messages 1 :content]) "The worker is: Private secretary")))
        (is (nil? (:work (:verdict (item-judge/judgement (answer {:work {:outcome "failed"}}) world things nil job))))))
      (testing "a work's job needs it, well formed"
        (let [wjob (assoc job :work-order {:id "work-1" :phase 0})]
          (is (str/includes? (:error (item-judge/judgement (answer {}) world things nil wjob)) "give work"))
          (is (some? (:error (item-judge/judgement (answer {:work {:outcome "superb"}}) world things nil wjob))))
          (is (= {:outcome :flawed :item {:name "X" :desc "Y."}}
                 (:work (:verdict (item-judge/judgement (answer {:work {:outcome "flawed" :item {:name " X " :desc "Y."}}})
                                                        world things nil wjob)))))))
      (finally (e/stop-run run)))))

(defn- finished
  "`world` with work `id`'s current phase carried out by Hale and judged
  with `work` (nil: the judge failed): the job's ending applied, then the
  after-job events."
  [run world id work]
  (let [begun (act run world "hale" :do-work {:id id})
        job (works/job-for begun id)
        ended (update begun :item-jobs dissoc (:id job))
        evs (works/after-job ended job {:outcome :finished :minutes 120} (when work {:verdict {:work work}}))]
    [(reduce w/apply-event ended evs) evs]))

(defn- with-dresser
  "The drawing room with a dresser holding a jug."
  [world]
  (-> world
      (assoc-in [:items "dresser"] {:id "dresser" :name "Dresser" :desc "An oak dresser." :place "drawing-room"
                                    :fixed? true :container :open})
      (assoc-in [:items "jug"] {:id "jug" :name "Jug" :desc "A blue jug." :in "dresser"})))

(deftest a-dresser-is-removed-its-contents-left
  (let [run (start-with household/scenario {})]
    (try
      (let [world (-> (with-dresser (e/world run))
                      (assoc-in [:agents "hale" :location] "drawing-room")
                      (assoc-in [:agents "lady-claudeworth" :location] "drawing-room"))
            world (w/apply-event world (works/planned world "hale" {:kind "remove" :target "dresser" :request "the dresser gone"}
                                                      (:args (judge/mock-judge {:input {:kind "remove" :request "the dresser gone"}}))))
            world (act run world "hale" :order-work {:id "work-1" :worker "hale"})
            [after [_ done]] (finished run world "work-1" {:outcome :as-planned})]
        (is (nil? (items/item after "dresser")))
        (is (= "carted away" (get-in after [:items-gone "dresser" :fate])))
        (is (= {:place "drawing-room"} (select-keys (items/item after "jug") [:place :in])))
        (is (contains? (:visible-to done) "lady-claudeworth"))
        (is (= "Hale finishes work work-1: taking away the Dresser (carted away); what was in it is left in the Drawing room."
               (narrate/describe done (narrate/names after)))))
      (finally (e/stop-run run)))))

(deftest a-target-gone-fails-the-work
  (let [run (start-with household/scenario {})]
    (try
      (let [world (accepted-world run)
            begun (act run world "hale" :do-work {:id "work-1"})
            job (works/job-for begun "work-1")
            gone (-> begun (update :item-jobs dissoc (:id job)) (items/remove-items ["piano"] "burnt"))
            [_ failed] (works/after-job gone job {:outcome :finished :minutes 120} {:verdict {:work {:outcome :as-planned}}})
            after (w/apply-event gone failed)]
        (is (= :works/failed (:type failed)))
        (is (= {:status :failed :failure :gone} (select-keys (works/work-order after "work-1") [:status :failure])))
        (is (str/includes? (narrate/describe failed (narrate/names after)) "what it was for, the Piano, is no longer there")))
      (testing "a failed judge counts as done as planned"
        (let [[after _] (finished run (accepted-world run) "work-1" nil)]
          (is (= "dining-room" (:place (items/item after "piano"))))))
      (testing "a failed move leaves it where it was"
        (let [[after _] (finished run (accepted-world run) "work-1" {:outcome :failed})]
          (is (= "drawing-room" (:place (items/item after "piano"))))
          (is (= :failed (:status (works/work-order after "work-1"))))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Step 1e: staying on task and the rules

(deftest the-early-reminder-mentions-accepted-work
  (let [run (start-with household/scenario {})
        world (accepted-world run)
        remind (:early-reminder (:scenario run))]
    (try
      (testing "nothing before the work is accepted, or for someone else"
        (is (nil? (remind (planned-world run) "hale")))
        (is (nil? (remind world "lady-claudeworth"))))
      (testing "accepted and not yet finished: one sentence, with the id, the place and do-work"
        (is (= "You have accepted work work-1, not yet finished: use `do-work` with id \"work-1\" in the Drawing room (drawing-room)."
               (remind world "hale"))))
      (testing "added to the early reminder only"
        (let [early (turn/turn-reminder world 2 8 ["pass"] (remind world "hale"))]
          (is (str/includes? early "turn-ending action"))
          (is (str/ends-with? early "in the Drawing room (drawing-room).")))
        (is (not (str/includes? (turn/turn-reminder world 7 8 ["pass"] (remind world "hale")) "work-1"))))
      (testing "not while it's being carried out, nor once done"
        (is (nil? (remind (act run world "hale" :do-work {:id "work-1"}) "hale")))
        (is (nil? (remind (first (finished run world "work-1" {:outcome :as-planned})) "hale"))))
      (finally (e/stop-run run)))))

(def calendar-household
  "The test household with a calendar."
  (ruleset/scenario {:name :household :defaults {:world-file household/world-file :leave-out ["nellie"]}}))

(deftest the-worker-gets-a-calendar-entry-until-the-work-is-done
  (let [run (start-with calendar-household {})
        world (accepted-world run)
        entry #(get-in % [:calendar :entries "works-work-1"])]
    (try
      (is (nil? (entry (planned-world run))))
      (is (= {:date "1904-10-15" :visible-to #{"hale"} :managed-by :works}
             (select-keys (entry world) [:date :visible-to :managed-by])))
      (is (str/includes? (calendar/character-section world "hale") "Do work work-1: "))
      (is (str/includes? (calendar/character-section world "hale") "(in the Drawing room)"))
      (is (not (str/includes? (calendar/character-section world "lady-claudeworth") "work-1")))
      (testing "offered and accepted, it's the worker's"
        (let [offered (act run (planned-world run) "hale" :order-work {:id "work-1" :worker "lady-claudeworth"})
              accepted (act run offered "lady-claudeworth" :accept-work {:id "work-1"})]
          (is (nil? (entry offered)))
          (is (= #{"lady-claudeworth"} (:visible-to (entry accepted))))))
      (testing "nobody else may edit it"
        (is (thrown-with-msg? Exception #"managed by works"
                              (calendar/command-events world :cancel {:id "works-work-1"}))))
      (testing "removed when the work is done or fails"
        (doseq [work [{:outcome :as-planned} {:outcome :failed}]]
          (let [[after evs] (finished run world "work-1" work)]
            (is (some #(= :calendar/cancelled (:type %)) evs))
            (is (= :cancelled (get-in (entry after) [:lifecycle :status])))
            (is (not (str/includes? (calendar/character-section after "hale") "work-1"))))))
      (finally (e/stop-run run)))))

(deftest open-work-keeps-pugh-in-play
  (let [run (start-with household/scenario {})
        world (assoc (e/world run) :round 5)
        given #(assoc-in world [:state :work-orders "work-1"] {:id "work-1" :n 1 :worker "pugh" :status %})]
    (try
      (is (some? (hibernation/hibernate world "pugh")))
      (is (nil? (hibernation/hibernate (given :accepted) "pugh")))
      (is (nil? (hibernation/hibernate (given :finishing) "pugh")))
      (is (some? (hibernation/hibernate (given :done) "pugh")))
      (is (some? (hibernation/hibernate (given :offered) "pugh")))
      (finally (e/stop-run run)))))

(deftest fixed-things-point-to-plan-work
  (let [run (start-with household/scenario {})
        world (reduce #(assoc-in %1 [:agents %2 :location] "drawing-room") (e/world run) ["hale"])]
    (try
      (is (= (str "the Piano is fixed in place; to move it, plan a work here with plan-work {kind \"move\", target \"piano\", to, request}, "
                  "then give the plan with order-work to someone here or to yourself; whoever has it moves it with do-work")
             (check run world "hale" :take {:item "piano"})))
      (testing "with a work open on it, take points to that work"
        (let [planned (w/apply-event world (works/planned world "hale" {:kind "move" :target "piano" :to "dining-room" :request "x"}
                                                          (:args (judge/mock-judge {:input {:kind "move" :request "x" :target {:name "Piano"} :to "dining-room"}}))))]
          (is (= (str "the Piano is fixed in place; work work-1 is already open for the Piano (planned, planned by Hale); "
                      "see it under works in your view, and give it to someone, or yourself, with order-work id \"work-1\"")
                 (check run planned "hale" :take {:item "piano"})))))
      (testing "the view marks fixed things"
        (is (= {:id "piano" :name "Piano" :fixed true}
               (first (filter #(= "piano" (:id %)) (get-in (prompt/agent-view (:scenario run) world "hale") [:location :here :items])))))
        (is (= {:id "silver-candlesticks" :name "Silver candlesticks"}
               (first (filter #(= "silver-candlesticks" (:id %))
                              (get-in (prompt/agent-view (:scenario run) (assoc-in world [:agents "hale" :location] "dining-room") "hale")
                                      [:location :here :items]))))))
      (testing "the rules say so"
        (let [text (rules/rules world)]
          (is (str/includes? text "### Works"))
          (is (str/includes? text "`plan-work {kind \"move\", target, to, request}`, then `order-work`"))))
      (finally (e/stop-run run)))))

(def tuner-day
  "Hale recommends a piano tuner from elsewhere to the earl, who sends for him."
  {"hale" {"20:00" [[:travel {:to "post-office"}]]
           "20:30" [[:recommend {:wanted "a piano tuner" :for "lord-claudeworth"}] [:pass {}]]}
   "lord-claudeworth" {"20:00" [[:pass {}]]
                       "20:30" [[:pass {}]]
                       "21:00" [[:send-for {:id "contact-1" :about "tune the drawing-room piano"}]]}})

(defn- start-trades
  "The trades test world (test/fixtures/visits.edn), Claudeworth's scenario, `day` scripted."
  [day]
  (with-redefs [e/load-scenario (constantly (assoc cw/scenario :mock-policy #(mock/scripted-policy day %)))]
    (e/start-run :claudeworth {:test? true :llm :mock :offline? true :gm :off :max-cost 0.20
                               :world-file "test/fixtures/visits.edn" :run-id (str (gensym "works-trades-"))})))

(deftest a-tradesperson-with-open-work-may-still-take-leave
  (let [run (start-trades tuner-day)]
    (try
      (until! run 9)
      (let [world (e/world run)
            tuner (:agent-id (contacts/contact world "contact-1"))
            given (assoc-in world [:state :work-orders "work-1"] {:id "work-1" :n 1 :worker tuner :status :accepted})]
        (is (= "carriage-sweep" (space/location-of world tuner)) "he has arrived")
        (is (works/open-work? given tuner))
        (is (nil? (check run given tuner :take-leave {})) "take-leave stays allowed: he decides when to go"))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Step 1f: a scripted day, end to end

(def move-day
  "Lady Claudeworth plans the china cabinet moved to the dining room and
  orders it to Nellie, who accepts, looks about (so the early reminder comes),
  and carries it out: two hours from 09:30."
  {"lady-claudeworth" {"08:00" [[:walk {:to "drawing-room"}] [:pass {}]]
                       "08:30" [[:plan-work {:kind "move" :target "china-cabinet" :to "dining-room"
                                             :request "the china cabinet moved to the dining room"}]
                                [:order-work {:id "work-1" :worker "nellie"}]
                                [:pass {}]]}
   "nellie" {"08:00" [[:walk {:to "drawing-room"}] [:pass {}]]
             "09:00" [[:accept-work {:id "work-1"}] [:look {}] [:pass {}]]
             "09:30" [[:do-work {:id "work-1"}]]}})

(def move-household
  "The test household with Nellie and a calendar."
  (ruleset/scenario {:name :household :defaults {:world-file household/world-file :leave-out []}}))

(defn- html [x] (str (hiccup/html x)))

(deftest a-scripted-day-moves-the-cabinet
  (let [run (start-with move-household move-day)]
    (try
      (until! run 5)
      (testing "the scene view shows the work under way: listed, a badge on its room, in the inspectors"
        (let [world (e/world run)
              hooks (:scene (:scenario run))
              toolbar (html ((:toolbar hooks) world))]
          (is (str/includes? toolbar "Works: "))
          (is (str/includes? toolbar "1 open"))
          (is (str/includes? toolbar "work-1"))
          (is (str/includes? toolbar "Nellie"))
          (is (some #(str/starts-with? % "1 work") ((:badges hooks) world "drawing-room")))
          (is (empty? ((:badges hooks) world "dining-room")) "the badge is on the room the work is done in")
          (is (str/includes? (html ((:inspect hooks) world "place" "drawing-room")) "Works here"))
          (is (str/includes? (html ((:inspect hooks) world "agent" "nellie")) "work-1"))
          (is (str/includes? (html ((:inspect hooks) world "agent" "lady-claudeworth")) "work-1"))
          (is (nil? ((:inspect hooks) world "agent" "hale")) "nobody else's works")))
      (until! run 9)
      (testing "once it's done, the scene view folds it away with its result"
        (let [world (e/world run)
              hooks (:scene (:scenario run))
              toolbar (html ((:toolbar hooks) world))]
          (is (str/includes? toolbar "0 open, 1 finished or cancelled"))
          (is (str/includes? toolbar "done as planned"))
          (is (empty? ((:badges hooks) world "drawing-room")))))
      (let [world (e/world run)
            calls (store/read-llm (:dir run))
            reminders (for [c calls :when (= "nellie" (:agent c)) r (:replies c)
                            :when (str/includes? (:content r "") "You have accepted work work-1, not yet finished")]
                        (:content r))
            entry (get-in world [:calendar :entries "works-work-1"])]
        (testing "no forfeits or refused calls"
          (is (empty? (of-type run :action/forfeited)))
          (is (not-any? #(re-find #"^(error:|rejected:)" (:content % "")) (mapcat :replies calls))))
        (testing "planned, offered, accepted, carried out and done"
          (is (= [:works/planned :works/offered :works/accepted :works/phase-done :works/done]
                 (map :type (filter #(= "works" (namespace (:type %))) (e/events run)))))
          (is (= {:status :done :outcome :as-planned :orderer "lady-claudeworth" :worker "nellie"}
                 (select-keys (works/work-order world "work-1") [:status :outcome :orderer :worker]))))
        (testing "the cabinet is in the dining room, still fixed"
          (is (= "dining-room" (:place (items/item world "china-cabinet"))))
          (is (:fixed? (items/item world "china-cabinet"))))
        (testing "the early reminder came once, while the work was accepted and not begun"
          (is (= 1 (count reminders)))
          (is (str/includes? (first reminders) "in the Drawing room (drawing-room)")))
        (testing "the household's book has the work, done"
          (let [[e] (work-entries world)]
            (is (= {:done-by "Nellie" :ordered-by "Lady Claudeworth" :price "0d"} (select-keys e [:done-by :ordered-by :price])))
            (is (str/starts-with? (:status e) "done at "))))
        (testing "Nellie's calendar entry was made and is cancelled now"
          (is (= #{"nellie"} (:visible-to entry)))
          (is (= :cancelled (get-in entry [:lifecycle :status])))))
      (replay! run)
      (finally (e/stop-run run)))))

(def shared-move-day
  "The chairs case of docs/sending-for-run-review-2026-11-09.md B3, with the
  cabinet: Hale tries to take it and is told the way; he plans the move and
  goes about his business. Nellie comes in, tries to take it and is pointed
  to Hale's open plan; her own plan of it is refused; she gives Hale's plan
  to herself and carries it out."
  {"hale" {"08:00" [[:walk {:to "drawing-room"}]
                    [:take {:item "china-cabinet"}]
                    [:plan-work {:kind "move" :target "china-cabinet" :to "dining-room"
                                 :request "the china cabinet carried through to the dining room"}]
                    [:walk {:to "study"}]
                    [:pass {}]]}
   "nellie" {"08:30" [[:walk {:to "drawing-room"}]
                      [:take {:item "china-cabinet"}]
                      [:plan-work {:kind "move" :target "china-cabinet" :to "dining-room" :request "the cabinet moved"}]
                      [:order-work {:id "work-1" :worker "nellie"}]
                      [:do-work {:id "work-1"}]]}})

(deftest an-open-plan-is-found-and-taken-on-by-someone-else
  (let [run (start-with move-household shared-move-day)]
    (try
      (until! run 7)
      (let [world (e/world run)
            [hale-take] (replies-to run "hale" "take")
            [nellie-take] (replies-to run "nellie" "take")
            nellie-plans (replies-to run "nellie" "plan-work")]
        (testing "take tells Hale the whole way, and Nellie the open work"
          (is (str/includes? hale-take "plan-work {kind \"move\", target \"china-cabinet\""))
          (is (str/includes? hale-take "order-work to someone here or to yourself"))
          (is (str/includes? nellie-take "work work-1 is already open for the China cabinet (planned, planned by Hale)")))
        (testing "Nellie's second plan is refused, naming Hale's"
          (is (str/includes? (first nellie-plans) "work work-1 is already open"))
          (is (= ["work-1"] (keys (works/work-orders world)))))
        (testing "Nellie gave herself Hale's plan and moved the cabinet"
          (is (= {:status :done :planner "hale" :orderer "nellie" :worker "nellie"}
                 (select-keys (works/work-order world "work-1") [:status :planner :orderer :worker])))
          (is (= "dining-room" (:place (items/item world "china-cabinet")))))
        (testing "once done, it's shown only to those involved"
          (is (seq (:works (prompt/agent-view (:scenario run) world "hale"))))
          (is (seq (:works (prompt/agent-view (:scenario run) world "nellie"))))
          (is (nil? (:works (prompt/agent-view (:scenario run) world "lord-claudeworth"))))))
      (replay! run)
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Step 2c: tradespeople

(deftest a-plan-names-the-trade-it-wants
  (let [run (start-with household/scenario {})
        world (planned-world run)
        wo (works/work-order world "work-1")
        c #(judge/check-answer world "install" %)
        ok (:args (judge/mock-judge {:input {:kind "install" :request "a range"}}))]
    (try
      (testing "the mock wants a gas fitter for an install, the household for a move"
        (is (= {:household false :trade "gas fitter"} (select-keys wo [:household :trade])))
        (is (true? (get-in (judge/mock-judge {:input {:kind "move" :request "x"}}) [:args :household]))))
      (testing "the plan says how to find one, and the view names the trade"
        (let [text (works/describe-plan wo (narrate/names world))]
          (is (str/includes? text "recommend with wanted \"gas fitter\""))
          (is (str/includes? text "send-for them")))
        (is (= "gas fitter" (:trade (view-work run world "hale")))))
      (testing "household work has no hint"
        (is (nil? (works/trade-hint {:id "work-1"}))))
      (testing "the plan says where it goes, that a price agreed in talk must be given, and how to re-plan"
        (let [text (works/describe-plan wo (narrate/names world))
              place (:place wo)]
          (is (str/includes? text (str "(" place "), where it was planned")))
          (is (str/includes? text "give that"))
          (is (str/includes? text "cancel-work it and plan it again"))
          (is (= (works/where-text wo (narrate/names world)) (:where (view-work run world "hale"))))))
      (testing "only structure is checked"
        (is (str/includes? (:error (c (dissoc ok :household))) "household"))
        (is (str/includes? (:error (c (dissoc ok :trade))) "trade"))
        (is (nil? (:trade (:plan (c (assoc ok :household true))))) "household work keeps no trade")
        (is (some? (:error (c (assoc ok :trade (apply str (repeat 81 "x"))))))))
      (finally (e/stop-run run)))))

(def gas-fitter-day
  "On the trades test world from 08:00: Hale plans a gasolier for the
  drawing room (the mock judge wants a gas fitter); the earl comes home and
  recommends one, from Ely; Hale sends for him at 10:00 with the work's id
  in about. He arrives at the carriage sweep at noon and walks in; Hale orders
  him the work at the estimate (£2, all materials), he asks £3 10s, Hale
  accepts, and he carries it out: two hours from 14:30. \"@tradesman\" in a
  script is the gas fitter's id, and \"tradesman\" his script."
  {"hale" {"08:00" [[:plan-work {:kind "install" :request "a three-light gas chandelier over the drawing-room fireplace"}]
                    [:pass {}]]
           "10:00" [[:send-for {:id "contact-1" :about "work-1: fit the gasolier in the drawing room"}]]
           "13:00" [[:order-work {:id "work-1" :worker "@tradesman"}] [:pass {}]]
           "14:00" [[:accept-work {:id "work-1"}] [:pass {}]]}
   "lord-claudeworth" {"08:00" [[:travel {:to "drawing-room"}]]
                       "08:30" [[:recommend {:wanted "a gas fitter" :for "hale"}] [:pass {}]]}
   "tradesman" {"12:30" [[:walk {:to "drawing-room"}] [:pass {}]]
                "13:30" [[:revise-work {:id "work-1" :price "£3 10s"}] [:pass {}]]
                "14:30" [[:do-work {:id "work-1"}]]}})

(defn- tradesman-policy
  "The scripted policy for `day`, with the gas fitter (contact-1's person)
  following the \"tradesman\" script and \"@tradesman\" in any args his id."
  [day]
  (fn [{:keys [world agent-id] :as ctx}]
    (let [fitter (:agent-id (contacts/contact world "contact-1"))
          day (cond-> day (= fitter agent-id) (assoc agent-id (get day "tradesman")))
          answer (mock/scripted-policy day ctx)]
      (update answer :args #(update-vals (or % {}) (fn [v] (if (= "@tradesman" v) fitter v)))))))

(deftest a-gas-fitter-is-sent-for-and-fits-the-gasolier
  (let [scenario (with-scene-judge cw/scenario (constantly {:outcome "as-planned"}))
        run (with-redefs [e/load-scenario (constantly (assoc scenario :mock-policy (tradesman-policy gas-fitter-day)))]
              (e/start-run :claudeworth {:test? true :llm :mock :offline? true :gm :off :max-cost 0.20 :start "1904-10-15T08:00"
                                         :world-file "test/fixtures/visits.edn" :run-id (str (gensym "works-gas-"))}))]
    (try
      (until! run 5)
      (let [world (e/world run)
            fitter (:agent-id (contacts/contact world "contact-1"))]
        (testing "the plan named the trade and how to find one"
          (is (= "gas fitter" (:trade (works/work-order world "work-1"))))
          (is (str/includes? (first (replies-to run "hale" "plan-work")) "recommend with wanted \"gas fitter\"")))
        (testing "the gas fitter is recommended and sent for with the work's id"
          (is (= {:line "gas fitter" :known-to #{"hale" "lord-claudeworth"}}
                 (select-keys (contacts/contact world "contact-1") [:line :known-to])))
          (is (= "work-1: fit the gasolier in the drawing room" (:stay (visits/visit world "visit-1"))))
          (is (= :away (:status (w/agent world fitter))))))
      (until! run 18)
      (let [world (e/world run)
            fitter (:agent-id (contacts/contact world "contact-1"))
            wo (works/work-order world "work-1")
            it (items/item world (:made wo))
            start (* 100 240)]
        (testing "ordered at the estimate, haggled once, accepted and paid"
          (is (= [:works/planned :works/offered :works/revised :works/accepted :works/phase-done :works/done]
                 (map :type (filter #(= "works" (namespace (:type %))) (e/events run)))))
          (is (= {:status :done :outcome :as-planned :orderer "hale" :worker fitter :price 840 :priced-by fitter :account "household"}
                 (select-keys wo [:status :outcome :orderer :worker :price :priced-by :account]))))
        (testing "the household (starting with £100) paid £3 10s, and £1 10s of it is his labour"
          (is (= (- start 840) (funds world "household")))
          (is (= 360 (funds world fitter))))
        (testing "the gasolier is fixed in the drawing room"
          (is (= {:place "drawing-room" :fixed? true :owner "household"} (select-keys it [:place :fixed? :owner]))))
        (testing "the scene judge was told he's a gas fitter by trade"
          (is (some #(str/includes? (get-in % [:messages 1 :content]) "a gas fitter (by trade)") (scene-judge-calls run))))
        (testing "the household's book shows it done"
          (let [[e] (work-entries world)]
            (is (= {:done-by (:name (w/agent world fitter)) :ordered-by "Hale" :price "£3 10s"} (select-keys e [:done-by :ordered-by :price])))
            (is (str/starts-with? (:status e) "done at "))))
        (testing "no forfeits or refused calls"
          (is (empty? (of-type run :action/forfeited)))
          (is (not-any? #(re-find #"^(error:|rejected:)" (:content % "")) (mapcat :replies (store/read-llm (:dir run)))))))
      (replay! run)
      (finally (e/stop-run run)))))

(def maid-day
  "Lady Claudeworth plans a gasolier for the dining room and orders it to
  Nellie, the housemaid, who accepts and carries it out from 09:30."
  {"lady-claudeworth" {"08:00" [[:walk {:to "dining-room"}] [:pass {}]]
                       "08:30" [[:plan-work {:kind "install" :request "a three-light gas chandelier over the dining table"}]
                                [:order-work {:id "work-1" :worker "nellie"}]
                                [:pass {}]]}
   "nellie" {"08:00" [[:walk {:to "dining-room"}] [:pass {}]]
             "09:00" [[:accept-work {:id "work-1"}] [:pass {}]]
             "09:30" [[:do-work {:id "work-1"}]]}})

(defn- with-gas-in-the-air
  "`scenario`'s scene judge, as with-scene-judge with a flawed work, also
  saying the place's air smells of gas."
  [scenario]
  (let [s (with-scene-judge scenario (constantly {:outcome "flawed"
                                                   :item {:name "Brass gasolier" :desc "A three-light brass gasolier."
                                                          :aspects {"repair" "hanging crooked, one tap stiff"}}}))
        judge (:mock-judge s)]
    (assoc s :mock-judge
           (fn [ctx]
             (cond-> (judge ctx)
               (get-in ctx [:job :work-order])
               (update-in [:args :changes] (fnil conj [])
                          {:thing (get-in ctx [:job :place]) :aspect "air" :value "smelling faintly of gas"}))))))

(deftest a-maid-botches-the-gasolier
  (let [run (start-with (with-gas-in-the-air move-household) maid-day)]
    (try
      (until! run 9)
      (let [world (e/world run)
            wo (works/work-order world "work-1")
            it (items/item world (:made wo))]
        (testing "anyone may be given it: the plan wanted a gas fitter, Nellie took it"
          (is (= {:trade "gas fitter" :worker "nellie" :status :done :outcome :flawed}
                 (select-keys wo [:trade :worker :status :outcome]))))
        (testing "the flawed gasolier is fixed in the dining room, with its fault"
          (is (= {:name "Brass gasolier" :place "dining-room" :fixed? true :aspects {:repair "hanging crooked, one tap stiff"}}
                 (select-keys it [:name :place :fixed? :aspects]))))
        (testing "and the dining room smells of gas"
          (is (= "smelling faintly of gas" (get-in (space/location world "dining-room") [:aspects :air]))))
        (testing "the scene judge was told she's a housemaid"
          (is (some #(str/includes? (get-in % [:messages 1 :content]) "The worker is: Housemaid") (scene-judge-calls run))))
        (is (empty? (of-type run :action/forfeited))))
      (replay! run)
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; docs/works-away-design.md phase 2: alter and fabricate here, install with a target

(def chairs
  "Two kitchen chairs, fixed, in the drawing room."
  {:id "kitchen-chairs" :name "Kitchen chairs" :desc "Two rush-seated kitchen chairs, the seats sagging."
   :place "drawing-room" :owner "household" :fixed? true :aspects {:repair "the rush seats split"}})

(def chandelier
  "A loose brass chandelier delivered at the carriage sweep by a shop's order."
  {:id "brass-chandelier" :name "Brass chandelier" :desc "A six-light brass chandelier, still in its straw."
   :place "carriage-sweep" :owner "household" :order-id "order-1"})

(defn- with-item [world it] (assoc-in world [:items (:id it)] it))

(defn- self-ordered
  "`world` with Hale at `place` and work-1, `args` planned by him with the
  mock judge's checked plan (or `plan`'s answer, if given), taken on by
  himself."
  ([run world place args] (self-ordered run world place args nil))
  ([run world place args answer]
   (let [world (assoc-in world [:agents "hale" :location] place)
         target (some->> (:target args) (items/item world))
         raw (or answer (:args (judge/mock-judge {:input (cond-> args target (assoc :target target))})))
         {:keys [plan error]} (judge/check-answer world (:kind args) (some? (:target args)) raw)
         _ (is (nil? error))
         world (w/apply-event world (works/planned world "hale" args plan))]
     (act run world "hale" :order-work {:id "work-1" :worker "hale"}))))

(def restuffed
  "The works judge's plan for the chairs, re-stuffed and re-covered."
  {:summary "Re-stuff and re-cover the two kitchen chairs." :who "An upholsterer." :household false
   :trade "upholsterer" :estimate 720 :materials 480
   :item {:desc "Two kitchen chairs with stuffed seats in green leather."
          :aspects {:repair "the leather fresh and tight"}}
   :phases [{:doing "re-stuffing the kitchen chairs" :minutes 120}]})

(def chairs-day
  "Hale plans the chairs re-stuffed where they stand, takes it on himself
  and does it: two hours from 08:00."
  {"hale" {"08:00" [[:walk {:to "drawing-room"}]
                    [:plan-work {:kind "alter" :target "kitchen-chairs" :request "the kitchen chairs re-stuffed and covered in leather"}]
                    [:order-work {:id "work-1" :worker "hale"}]
                    [:do-work {:id "work-1"}]]}})

(defn- start-with-items
  "`start-with`, with `its` added to the world before the first round."
  [scenario day & its]
  (let [run (start-with scenario day)]
    (e/emit! run (vec (for [it its] {:type :item/added :visible-to :gm :data {:item it}})))
    run))

(deftest chairs-are-re-stuffed-where-they-stand
  (let [run (start-with-items (-> household/scenario
                                  (with-judge (constantly {:tool :work_plan :args restuffed}))
                                  (with-scene-judge (constantly {:outcome "as-planned"})))
                              chairs-day chairs)]
    (try
      (until! run 1)
      (let [world (e/world run)
            input (judge-input (first (judge-calls run)))
            wo (works/work-order world "work-1")]
        (testing "the judge saw the chairs, and the plan says what they'll be"
          (is (= "alter" (:kind input)))
          (is (= "Kitchen chairs" (get-in input [:target :name])))
          (is (= {:kind :alter :target "kitchen-chairs" :target-name "Kitchen chairs" :place "drawing-room"}
                 (select-keys wo [:kind :target :target-name :place])))
          (is (= (:item restuffed) (:item wo)) "no name: the chairs keep theirs"))
        (testing "the plan and the view say it's on the chairs, where they stand"
          (is (str/includes? (first (replies-to run "hale" "plan-work"))
                             "On the Kitchen chairs, in place in the Drawing room (drawing-room)."))
          (is (str/includes? (first (replies-to run "hale" "plan-work")) "As it will be: Two kitchen chairs with stuffed seats in green leather."))
          (is (= "On the Kitchen chairs, in place in the Drawing room (drawing-room)."
                 (:where (view-work run world "hale")))))
        (testing "the job works on the chairs"
          (is (= ["kitchen-chairs"] (get-in (first (of-type run :item/work-begun)) [:data :items])))))
      (until! run 5)
      (let [world (e/world run)
            it (items/item world "kitchen-chairs")
            [done] (of-type run :works/done)
            call (first (scene-judge-calls run))]
        (testing "the scene judge was told what the chairs will be"
          (is (str/includes? (get-in call [:messages 1 :content]) "- As it will be: Kitchen chairs: Two kitchen chairs with stuffed seats in green leather."))
          (is (str/includes? (get-in call [:messages 1 :content]) "- Worked on: Kitchen chairs (kitchen-chairs)"))
          (is (str/includes? (get-in call [:messages 0 :content]) "never name the thing worked on in `gone`, `absorbed` or `moved`")))
        (testing "the same thing, in the same place, changed"
          (is (= {:id "kitchen-chairs" :name "Kitchen chairs" :desc "Two kitchen chairs with stuffed seats in green leather."
                  :place "drawing-room" :owner "household" :fixed? true :aspects {:repair "the leather fresh and tight"}}
                 (dissoc it :touched)))
          (is (= 1 (count (filter #(= "drawing-room" (:place %)) (filter #(str/includes? (:name %) "chairs") (items/all world)))))))
        (testing "the narration names the chairs, which keep their name"
          (is (= "Hale finishes work work-1: altering the Kitchen chairs (kitchen-chairs)."
                 (narrate/describe done (narrate/names world))))
          (is (str/includes? (narrate/describe (first (of-type run :works/planned)) (narrate/names world)) "On the Kitchen chairs")))
        (is (= "done as planned: the Kitchen chairs (kitchen-chairs) altered" (:result (view-work run world "hale"))))
        (testing "the household's book has it under the plan's summary"
          (is (= "work-1: Re-stuff and re-cover the two kitchen chairs." (:work (first (work-entries world)))))))
      (replay! run)
      (finally (e/stop-run run)))))

(deftest a-flawed-or-failed-alter
  (let [run (start-with household/scenario {})
        world (self-ordered run (with-item (e/world run) chairs) "drawing-room"
                            {:kind "alter" :target "kitchen-chairs" :request "re-stuffed"} restuffed)]
    (try
      (testing "flawed with the judge's item: the chairs as they really are, their name kept"
        (let [[after [_ done]] (finished run world "work-1" {:outcome :flawed :item {:name "Lumpy chairs" :desc "Two chairs, badly stuffed."
                                                                                       :aspects {:repair "the stuffing lumpy"}}})]
          (is (= {:name "Kitchen chairs" :desc "Two chairs, badly stuffed." :aspects {:repair "the stuffing lumpy"} :fixed? true}
                 (select-keys (items/item after "kitchen-chairs") [:name :desc :aspects :fixed?])))
          (is (str/includes? (narrate/describe done (narrate/names after)) "not as well"))))
      (testing "flawed without an item: as planned"
        (let [[after _] (finished run world "work-1" {:outcome :flawed})]
          (is (= (get-in restuffed [:item :desc]) (:desc (items/item after "kitchen-chairs"))))
          (is (= :flawed (:outcome (works/work-order after "work-1"))))))
      (testing "failed: unchanged"
        (let [[after [_ failed]] (finished run world "work-1" {:outcome :failed})]
          (is (= chairs (dissoc (items/item after "kitchen-chairs") :touched)))
          (is (= "Work work-1 by Hale comes to nothing: nothing about the Kitchen chairs is changed."
                 (narrate/describe failed (narrate/names after))))))
      (testing "an alter keeps the name even when the plan gives another"
        (let [same (assoc-in restuffed [:item :name] "Upholstered chairs")
              w2 (self-ordered run (with-item (e/world run) chairs) "drawing-room"
                               {:kind "alter" :target "kitchen-chairs" :request "re-stuffed"} same)
              [after [_ done]] (finished run w2 "work-1" {:outcome :as-planned})]
          (is (= "Hale finishes work work-1: altering the Kitchen chairs (kitchen-chairs)."
                 (narrate/describe done (narrate/names after))))))
      (testing "an alter of a loose thing is allowed, and the chairs carried off fail it"
        (let [loose (self-ordered run (with-item (e/world run) (dissoc chairs :fixed?)) "drawing-room"
                                  {:kind "alter" :target "kitchen-chairs" :request "re-stuffed"} restuffed)
              begun (act run loose "hale" :do-work {:id "work-1"})
              job (works/job-for begun "work-1")
              gone (-> begun (update :item-jobs dissoc (:id job)) (items/remove-items ["kitchen-chairs"] "burnt"))
              [_ failed] (works/after-job gone job {:outcome :finished :minutes 120} {:verdict {:work {:outcome :as-planned}}})]
          (is (= {:reason :gone} (select-keys (:data failed) [:reason])))))
      (finally (e/stop-run run)))))

(def wardrobe
  "The works judge's plan for a wardrobe made in the yard."
  {:summary "Build an oak wardrobe." :who "A carpenter." :household false :trade "carpenter"
   :estimate 960 :materials 600
   :item {:name "Oak wardrobe" :desc "A tall oak wardrobe with two panelled doors." :aspects {:state "smelling of fresh shavings"}}
   :phases [{:doing "building the wardrobe" :minutes 120}]})

(def wardrobe-day
  "Hale has a wardrobe made at the carriage sweep, by himself."
  {"hale" {"08:00" [[:walk {:to "carriage-sweep"}]
                    [:plan-work {:kind "fabricate" :request "an oak wardrobe"}]
                    [:order-work {:id "work-1" :worker "hale"}]
                    [:do-work {:id "work-1"}]]}})

(deftest a-wardrobe-is-made-in-the-yard
  (let [run (start-with (-> household/scenario
                            (with-judge (constantly {:tool :work_plan :args wardrobe}))
                            (with-scene-judge (constantly {:outcome "as-planned"})))
                        wardrobe-day)]
    (try
      (until! run 5)
      (let [world (e/world run)
            wo (works/work-order world "work-1")
            it (items/item world (:made wo))
            [done] (of-type run :works/done)]
        (is (str/includes? (first (replies-to run "hale" "plan-work"))
                           "It is made in the Carriage sweep (carriage-sweep), where it was planned."))
        (is (= ["carriage-sweep"] (get-in (first (of-type run :item/work-begun)) [:data :items])))
        (is (= {:id "oak-wardrobe" :name "Oak wardrobe" :place "carriage-sweep" :fixed? true :owner "household"
                :aspects {:state "smelling of fresh shavings"}}
               (select-keys it [:id :name :place :fixed? :owner :aspects])))
        (is (= "Hale finishes work work-1: making the Oak wardrobe (oak-wardrobe), fixed in the Carriage sweep."
               (narrate/describe done (narrate/names world))))
        (is (= "done as planned: Oak wardrobe (oak-wardrobe)" (:result (view-work run world "hale"))))
        (is (str/includes? (get-in (first (scene-judge-calls run)) [:messages 1 :content]) "- Planned thing: Oak wardrobe")))
      (replay! run)
      (finally (e/stop-run run)))))

(deftest a-failed-fabricate-makes-nothing
  (let [run (start-with household/scenario {})
        world (self-ordered run (e/world run) "carriage-sweep" {:kind "fabricate" :request "a wardrobe"} wardrobe)]
    (try
      (let [[after [_ failed]] (finished run world "work-1" {:outcome :failed})]
        (is (nil? (items/item after "oak-wardrobe")))
        (is (= "Work work-1 by Hale comes to nothing: no Oak wardrobe made, in the Carriage sweep."
               (narrate/describe failed (narrate/names after)))))
      (testing "flawed with the judge's item"
        (let [[after _] (finished run world "work-1" {:outcome :flawed :item {:name "Crooked wardrobe" :desc "A wardrobe that leans."}})]
          (is (= {:name "Crooked wardrobe" :place "carriage-sweep" :fixed? true}
                 (select-keys (items/item after (:made (works/work-order after "work-1"))) [:name :place :fixed?])))))
      (testing "flawed with an item without a name: the planned name"
        (let [[after _] (finished run world "work-1" {:outcome :flawed :item {:desc "A wardrobe that leans."}})]
          (is (= {:name "Oak wardrobe" :desc "A wardrobe that leans."}
                 (select-keys (items/item after (:made (works/work-order after "work-1"))) [:name :desc])))))
      (finally (e/stop-run run)))))

(def chandelier-day
  "Hale, in the dining room, plans the delivered chandelier fitted there
  and does it himself, without going to fetch it."
  {"hale" {"08:00" [[:walk {:to "dining-room"}]
                    [:plan-work {:kind "install" :target "brass-chandelier" :request "the chandelier hung over the dining table"}]
                    [:order-work {:id "work-1" :worker "hale"}]
                    [:do-work {:id "work-1"}]]}})

(deftest a-delivered-chandelier-is-installed-in-the-dining-room
  (let [run (start-with-items (with-scene-judge household/scenario (constantly {:outcome "as-planned"}))
                              chandelier-day chandelier)]
    (try
      (until! run 1)
      (let [world (e/world run)
            input (judge-input (first (judge-calls run)))
            wo (works/work-order world "work-1")
            where "Bringing the Brass chandelier from the Carriage sweep (carriage-sweep), to be fitted in the Dining room (dining-room), where it was planned."]
        (testing "the judge saw the chandelier and where it lies"
          (is (= {:name "Brass chandelier" :from "Carriage sweep"} (select-keys (:target input) [:name :from]))))
        (testing "the plan is in the dining room, from the carriage sweep, with no item"
          (is (= {:kind :install :place "dining-room" :target "brass-chandelier" :from "carriage-sweep" :item nil}
                 (select-keys wo [:kind :place :target :from :item]))))
        (testing "the plan, the view and the public view say so"
          (is (str/includes? (first (replies-to run "hale" "plan-work")) where))
          (is (= where (:where (view-work run world "hale"))))
          (is (= where (:where (first (:works (prompt/agent-view (:scenario run) (assoc-in world [:agents "lady-claudeworth" :location] "drawing-room")
                                                                 "lady-claudeworth")))))))
        (testing "do-work is in the dining room, the chandelier still at the sweep"
          (is (= {:place "dining-room" :items ["dining-room"]} (select-keys (:data (first (of-type run :item/work-begun))) [:place :items])))
          (is (= "carriage-sweep" (:place (items/item world "brass-chandelier"))))))
      (until! run 5)
      (let [world (e/world run)
            it (items/item world "brass-chandelier")
            [done] (of-type run :works/done)]
        (is (str/includes? (get-in (first (scene-judge-calls run)) [:messages 1 :content])
                           "- Fitted here: Brass chandelier (brass-chandelier): A six-light brass chandelier, still in its straw.; brought from the Carriage sweep"))
        (testing "the same chandelier, now fixed in the dining room, its order kept"
          (is (= (assoc chandelier :place "dining-room" :fixed? true) (dissoc it :touched))))
        (is (= "Hale finishes work work-1: fitting the Brass chandelier (brass-chandelier) in the Dining room, brought from the Carriage sweep."
               (narrate/describe done (narrate/names world))))
        (is (= "done as planned: Brass chandelier (brass-chandelier) fitted in the Dining room" (:result (view-work run world "hale"))))
        (is (nil? (:made (works/work-order world "work-1")))))
      (replay! run)
      (finally (e/stop-run run)))))

(deftest a-targeted-install-that-fails
  (let [run (start-with household/scenario {})
        world (self-ordered run (with-item (e/world run) chandelier) "dining-room"
                            {:kind "install" :target "brass-chandelier" :request "hung"})
        end (fn [w] (let [begun (act run w "hale" :do-work {:id "work-1"})
                          job (works/job-for begun "work-1")]
                      [(update begun :item-jobs dissoc (:id job)) job]))]
    (try
      (is (nil? (:item (works/work-order world "work-1"))) "the mock plans no item for a targeted install")
      (testing "failed: it stays where it was"
        (let [[after [_ failed]] (finished run world "work-1" {:outcome :failed})]
          (is (= chandelier (dissoc (items/item after "brass-chandelier") :touched)))
          (is (= "Work work-1 by Hale comes to nothing: it leaves the Brass chandelier where it was."
                 (narrate/describe failed (narrate/names after))))))
      (testing "flawed with the judge's item: fitted, as it really is"
        (let [[after _] (finished run world "work-1" {:outcome :flawed :item {:name "Brass chandelier" :desc "A chandelier hung askew."}})]
          (is (= {:place "dining-room" :fixed? true :desc "A chandelier hung askew."}
                 (select-keys (items/item after "brass-chandelier") [:place :fixed? :desc])))))
      (testing "gone when the job ends: failed"
        (let [[ended job] (end world)
              gone (items/remove-items ended ["brass-chandelier"] "smashed")
              [_ failed] (works/after-job gone job {:outcome :finished :minutes 120} {:verdict {:work {:outcome :as-planned}}})
              after (w/apply-event gone failed)]
          (is (= {:status :failed :failure :gone} (select-keys (works/work-order after "work-1") [:status :failure])))
          (is (= "failed: the thing it was for was gone" (:result (view-work run after "hale"))))))
      (testing "picked up when the job ends: failed, left with whoever has it"
        (let [[ended job] (end world)
              carried (-> ended (update-in [:items "brass-chandelier"] dissoc :place) (assoc-in [:items "brass-chandelier" :holder] "nellie"))
              [_ failed] (works/after-job carried job {:outcome :finished :minutes 120} {:verdict {:work {:outcome :as-planned}}})
              after (w/apply-event carried failed)]
          (is (= :carried (get-in failed [:data :reason])))
          (is (= "nellie" (:holder (items/item after "brass-chandelier"))))
          (is (str/includes? (narrate/describe failed (narrate/names after)) "someone is carrying the Brass chandelier, which can't be fitted"))))
      (testing "do-work refuses while it's carried, and once it's gone"
        (is (str/includes? (check run (-> world (update-in [:items "brass-chandelier"] dissoc :place) (assoc-in [:items "brass-chandelier" :holder] "nellie"))
                                  "hale" :do-work {:id "work-1"})
                           "someone is carrying the Brass chandelier"))
        (is (str/includes? (check run (update world :items dissoc "brass-chandelier") "hale" :do-work {:id "work-1"}) "no longer there"))
        (is (str/includes? (check run (assoc-in world [:agents "hale" :location] "carriage-sweep") "hale" :do-work {:id "work-1"})
                           "done in the Dining room")))
      (finally (e/stop-run run)))))

(deftest checks-on-the-new-kinds
  (let [run (start-with household/scenario {})
        world (-> (e/world run) (with-item chairs) (with-item chandelier)
                  (with-item {:id "parcel" :name "Parcel" :desc "A brown-paper parcel." :place "general-store"})
                  (with-item {:id "letter" :name "Letter" :desc "A letter." :place "carriage-sweep" :contact-id "contact-1"})
                  (with-item {:id "lamp" :name "Lamp" :desc "An oil lamp." :place "dining-room" :waiting {:for "hale" :keeper "briggs" :at "dining-room" :since 0}})
                  (with-item {:id "box" :name "Box" :desc "A box." :place "carriage-sweep" :container :open})
                  (with-item {:id "vase" :name "Vase" :desc "A vase." :in "box"})
                  (assoc-in [:agents "hale" :location] "dining-room"))
        c #(check run %1 "hale" :plan-work %2)]
    (try
      (testing "fabricate takes no target; alter needs one, here"
        (is (nil? (c world {:kind "fabricate" :request "a sideboard"})))
        (is (str/includes? (c world {:kind "fabricate" :target "family-portrait" :request "x"}) "takes no target"))
        (is (nil? (c world {:kind "alter" :request "x"})) "no target: the place itself")
        (is (nil? (c world {:kind "alter" :target "family-portrait" :request "cut down"})))
        (is (str/includes? (c world {:kind "alter" :target "kitchen-chairs" :request "x"}) ": not here"))
        (is (str/includes? (c world {:kind "fabricate" :to "kitchen" :request "x"}) "only a move takes to")))
      (testing "an install's target may be anywhere in the home, but not outside it, carried or inside something"
        (is (nil? (c world {:kind "install" :target "brass-chandelier" :request "hung"})))
        (is (nil? (c world {:kind "install" :target "kitchen-chairs" :request "set"})))
        (is (str/includes? (c world {:kind "install" :target "parcel" :request "x"}) "not in the home"))
        (is (str/includes? (c world {:kind "install" :target "pocket-notebook" :request "x"}) "someone is carrying"))
        (is (str/includes? (c world {:kind "install" :target "vase" :request "x"}) "inside something"))
        (is (str/starts-with? (c world {:kind "install" :target "nothing" :request "x"}) "there is no thing nothing; give the id of a thing in the home")))
      (testing "goods sent up may be installed, moved or altered, never removed; letters and waiting goods never"
        (let [here (assoc-in world [:agents "hale" :location] "carriage-sweep")]
          (is (nil? (c here {:kind "move" :target "brass-chandelier" :to "dining-room" :request "x"})))
          (is (nil? (c here {:kind "alter" :target "brass-chandelier" :request "x"})))
          (is (str/includes? (c here {:kind "remove" :target "brass-chandelier" :request "x"}) "can't be worked on"))
          (is (str/includes? (c world {:kind "install" :target "letter" :request "x"}) "can't be worked on"))
          (is (str/includes? (c here {:kind "alter" :target "letter" :request "x"}) "can't be worked on"))
          (is (str/includes? (c world {:kind "install" :target "lamp" :request "x"}) "can't be worked on"))))
      (testing "one open work per thing, for a targeted install too"
        (let [one (w/apply-event world (works/planned world "hale" {:kind "install" :target "brass-chandelier" :request "x"}
                                                      (:plan (judge/check-answer world "install" true (:args (judge/mock-judge {:input {:kind "install" :request "x" :target {:name "Brass chandelier"}}}))))))]
          (is (str/starts-with? (c one {:kind "install" :target "brass-chandelier" :request "y"}) "work work-1 is already open for the Brass chandelier"))
          (is (str/starts-with? (check run (assoc-in one [:agents "hale" :location] "carriage-sweep") "hale" :plan-work
                                       {:kind "move" :target "brass-chandelier" :to "kitchen" :request "y"})
                                "work work-1 is already open"))))
      (testing "plans stay private: the planner only"
        (let [ev (works/planned world "hale" {:kind "alter" :target "family-portrait" :request "x"} (:plan (judge/check-answer world "alter" true restuffed)))]
          (is (= #{"hale"} (:visible-to ev)))))
      (finally (e/stop-run run)))))

(deftest the-judge-checks-the-new-kinds
  (let [run (start-with household/scenario {})
        world (e/world run)
        v #(judge/check-answer world %1 %2 %3)]
    (try
      (testing "fabricate and alter need item; an untargeted install too"
        (is (str/includes? (:error (v "fabricate" false (dissoc wardrobe :item))) "a fabricate needs item"))
        (is (str/includes? (:error (v "alter" true (dissoc restuffed :item))) "an alter needs item"))
        (is (str/includes? (:error (v "install" false (dissoc wardrobe :item))) "an install needs item"))
        (is (some? (:error (v "alter" true (assoc-in restuffed [:item :desc] " "))))))
      (testing "a targeted install needs none, and one given is dropped"
        (is (nil? (:item (:plan (v "install" true (dissoc wardrobe :item))))))
        (is (nil? (:item (:plan (v "install" true wardrobe))))))
      (testing "an alter's planned thing is kept, trimmed, with no name: the thing keeps its own"
        (is (= (:item restuffed) (:item (:plan (v "alter" true (-> restuffed (assoc-in [:item :name] "Upholstered chairs")
                                                                     (update-in [:item :desc] #(str " " % " "))))))))
        (is (str/includes? (:error (v "fabricate" false (update wardrobe :item dissoc :name))) "item needs a name")))
      (testing "the mock plans each kind"
        (doseq [[kind target?] [["fabricate" false] ["alter" true] ["install" true] ["install" false]]]
          (let [args (:args (judge/mock-judge {:input (cond-> {:kind kind :request "x"} target? (assoc :target {:name "Chairs"}))}))]
            (is (:plan (v kind target? args)) (str kind " " target?))
            (is (= (judge/needs-item? kind target?) (contains? args :item)) (str kind " " target?)))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; docs/works-away-design.md phase 3a: away plans, loading, holding, leaving

(def restuffed-away
  "The works judge's plan for the chairs, re-stuffed at the upholsterer's
  own shop in two days; the phase here is loading them."
  (assoc restuffed :away true :away-days 2
         :phases [{:doing "loading the kitchen chairs onto the cart" :minutes 30}]))

(def wardrobe-away
  "The works judge's plan for a wardrobe made at the carpenter's own shop in three days."
  (assoc wardrobe :away true :away-days 3))

(defn- from-elsewhere
  "`world` with `id` a guest from elsewhere, here on a visit."
  [world id]
  (assoc-in world [:state :visits "visit-9"] {:id "visit-9" :guest id :host "lord-claudeworth" :status :here
                                               :from-away? true :at "1904-10-15T08:00" :arrived 1 :stay "work"}))

(defn- away-world
  "The household with the chairs in the drawing room and Hale, from
  elsewhere, there with work-1 planned from `answer` and taken on himself."
  [run args answer]
  (self-ordered run (-> (e/world run) (with-item chairs) (from-elsewhere "hale")) "drawing-room" args answer))

(def alter-away-args {:kind "alter" :target "kitchen-chairs" :request "re-stuffed at your shop"})

(defn- loaded-world
  "`away-world` for the chairs, loaded by Hale (the judge saying as planned)."
  [run]
  (first (finished run (away-world run alter-away-args restuffed-away) "work-1" {:outcome :as-planned})))

(deftest the-judge-checks-away
  (let [run (start-with household/scenario {})
        world (e/world run)
        v #(judge/check-answer world %1 %2 %3)]
    (try
      (is (= {:away? true :away-days 2} (select-keys (:plan (v "alter" true restuffed-away)) [:away? :away-days])))
      (is (= {:away? true :away-days 3} (select-keys (:plan (v "fabricate" false wardrobe-away)) [:away? :away-days])))
      (is (not (contains? (:plan (v "alter" true restuffed)) :away?)) "not away: nothing recorded")
      (is (not (contains? (:plan (v "alter" true (assoc restuffed :away false))) :away?)))
      (testing "only a fabricate or an alter is away, for 1 to max-away-days days"
        (is (str/includes? (:error (v "move" true (assoc (:args (judge/mock-judge {:input {:kind "move" :request "x" :target {:name "P"} :to "x"}}))
                                                         :away true :away-days 1)))
                           "only a fabricate or an alter"))
        (is (some? (:error (v "alter" true (dissoc restuffed-away :away-days)))))
        (is (some? (:error (v "alter" true (assoc restuffed-away :away-days 0)))))
        (is (some? (:error (v "alter" true (assoc restuffed-away :away-days (inc judge/max-away-days))))))
        (is (= judge/max-away-days (:away-days (:plan (v "alter" true (assoc restuffed-away :away-days judge/max-away-days))))))
        (is (some? (:error (v "alter" true (assoc restuffed :away-days 2)))) "away-days without away"))
      (testing "the judge's instructions and the mock"
        (is (str/includes? (judge/instructions world) (str "from 1 to " judge/max-away-days)))
        (is (not (contains? (:args (judge/mock-judge {:input {:kind "alter" :request "x" :target {:name "C"}}})) :away))))
      (finally (e/stop-run run)))))

(deftest an-away-work-is-planned-and-ordered-to-someone-from-elsewhere
  (let [run (start-with household/scenario {})]
    (try
      (let [base (-> (e/world run) (with-item chairs) (assoc-in [:agents "hale" :location] "drawing-room")
                     (assoc-in [:agents "lady-claudeworth" :location] "drawing-room"))
            {:keys [plan]} (judge/check-answer base "alter" true restuffed-away)
            ev (works/planned base "hale" alter-away-args plan)
            world (w/apply-event base ev)
            wo (works/work-order world "work-1")]
        (is (= {:away? true :away-days 2 :back-at "carriage-sweep"} (select-keys wo [:away? :away-days :back-at])))
        (is (str/includes? (narrate/describe ev (narrate/names world))
                           (str "Done away: the Kitchen chairs loaded in the Drawing room (drawing-room) and taken to the worker's own place "
                                "for about 2 days, then brought back done to the Carriage sweep (carriage-sweep).")))
        (testing "only someone from elsewhere may be given it"
          (is (= "work work-1 is done away, at the worker's own place; give it to someone who comes from elsewhere"
                 (check run world "hale" :order-work {:id "work-1" :worker "lady-claudeworth"})))
          (is (= "work work-1 is done away, at the worker's own place; give it to someone who comes from elsewhere"
                 (check run world "hale" :order-work {:id "work-1" :worker "hale"})))
          (is (nil? (check run (from-elsewhere world "lady-claudeworth") "hale" :order-work {:id "work-1" :worker "lady-claudeworth"}))))
        (testing "a work done here may go to anyone"
          (let [here (w/apply-event base (works/planned base "hale" alter-away-args (:plan (judge/check-answer base "alter" true restuffed))))]
            (is (nil? (check run here "hale" :order-work {:id "work-1" :worker "lady-claudeworth"}))))))
      (finally (e/stop-run run)))))

(deftest the-chairs-are-loaded
  (let [run (start-with household/scenario {})]
    (try
      (let [world (away-world run alter-away-args restuffed-away)]
        (testing "before loading, the next line says load them, then leave late enough"
          (is (= (str "load the Kitchen chairs with do-work id \"work-1\" in the Drawing room (drawing-room); then take-leave with a return time "
                      "on or after Monday 17 October at 08:00, and bring the Kitchen chairs back done")
                 (:next (view-work run world "hale"))))
          (is (str/includes? (works/early-reminder world "hale") "done away at your own place: load the Kitchen chairs")))
        (testing "the scene judge is told the job is only loading"
          (let [begun (act run world "hale" :do-work {:id "work-1"})]
            (is (str/includes? (works/work-section begun (works/job-for begun "work-1") (works/work-order begun "work-1"))
                               "This job is only loading the Kitchen chairs to take away"))))
        (testing "loaded: held by Hale, fixed, at no place"
          (let [[after evs] (finished run world "work-1" {:outcome :as-planned})
                it (items/item after "kitchen-chairs")
                loaded (last evs)]
            (is (= :works/loaded (:type loaded)))
            (is (= {:holder "hale" :fixed? true} (select-keys it [:holder :fixed? :place :in])))
            (is (= :loaded (:status (works/work-order after "work-1"))))
            (is (= "Hale loads the Kitchen chairs (kitchen-chairs) for work work-1, to take away to be done."
                   (narrate/describe loaded (narrate/names after))))
            (is (= (get-in restuffed [:item :desc]) (get-in after [:state :work-orders "work-1" :item :desc])))
            (is (= (:desc chairs) (:desc it)) "not yet altered")
            (is (= "Kitchen chairs" (:name it)))
            (is (str/starts-with? (:next (view-work run after "hale")) "you have the Kitchen chairs loaded; take-leave with a return time on or after"))
            (is (works/open-work? after "hale"))
            (is (str/includes? (check run after "hale" :do-work {:id "work-1"}) "is done away, not here"))))
        (testing "a failed load leaves them where they were, the work accepted to load again"
          (let [[after evs] (finished run world "work-1" {:outcome :failed})
                wo (works/work-order after "work-1")]
            (is (= :works/load-failed (:type (last evs))))
            (is (= "drawing-room" (:place (items/item after "kitchen-chairs"))))
            (is (= {:status :accepted :done 0} {:status (:status wo) :done (get-in wo [:phases 0 :done])}))
            (is (str/includes? (narrate/describe (last evs) (narrate/names after)) "fails to load the Kitchen chairs"))
            (is (nil? (check run after "hale" :do-work {:id "work-1"})))))
        (testing "carried off by someone else, the work fails"
          (let [begun (act run world "hale" :do-work {:id "work-1"})
                job (works/job-for begun "work-1")
                carried (-> begun (update :item-jobs dissoc (:id job))
                            (update-in [:items "kitchen-chairs"] #(-> % (dissoc :place) (assoc :holder "lady-claudeworth"))))
                evs (works/after-job carried job {:outcome :finished :minutes 30} {:verdict {:work {:outcome :as-planned}}})]
            (is (= {:reason :carried} (select-keys (:data (last evs)) [:reason]))))))
      (finally (e/stop-run run)))))

(deftest a-loaded-thing-is-kept-or-put-down
  (let [run (start-with household/scenario {})]
    (try
      (let [world (-> (loaded-world run) (assoc-in [:agents "lady-claudeworth" :location] "drawing-room"))]
        (testing "give, put-in and someone else's take are refused"
          (is (= "you have loaded the Kitchen chairs for work-1: keep hold of your load, or set it down with put-down"
                 (check run world "hale" :give {:item "kitchen-chairs" :to "lady-claudeworth"})))
          (is (str/starts-with? (check run (with-item world {:id "box" :name "Box" :desc "A box." :place "drawing-room" :container :open})
                                       "hale" :put-in {:item "kitchen-chairs" :container "box"})
                                "you have loaded the Kitchen chairs"))
          (is (= "Hale has loaded the Kitchen chairs for work-1; leave the load with them"
                 (check run world "lady-claudeworth" :take {:item "kitchen-chairs"}))))
        (testing "they go where Hale goes, and put down in the dining room they're fixed there and the work is accepted again"
          (let [moved (assoc-in world [:agents "hale" :location] "dining-room")
                after (act run moved "hale" :put-down {:item "kitchen-chairs"})
                wo (works/work-order after "work-1")]
            (is (= {:place "dining-room" :fixed? true} (select-keys (items/item after "kitchen-chairs") [:place :fixed? :holder])))
            (is (= :accepted (:status wo)))
            (is (= 0 (get-in wo [:phases 0 :done])))
            (is (str/includes? (:next (view-work run after "hale")) "load the Kitchen chairs with do-work id \"work-1\" in the Dining room"))))
        (testing "out of his hands by any other path, the work reads as accepted"
          (let [lost (update-in world [:items "kitchen-chairs"] #(-> % (dissoc :holder) (assoc :place "kitchen")))]
            (is (= :accepted (:status (works/work-order lost "work-1"))))
            (is (nil? (works/loaded-work-of lost "kitchen-chairs")))
            (is (nil? (check run lost "hale" :take-leave {}))))))
      (finally (e/stop-run run)))))

(deftest leaving-takes-the-chairs-away
  (let [run (start-with household/scenario {})]
    (try
      (let [world (-> (loaded-world run) (assoc-in [:agents "lady-claudeworth" :location] "drawing-room"))]
        (testing "take-leave needs a return time at least away-days ahead"
          (is (= "work-1 needs 2 days away: give a return-date and return-time on or after Monday 17 October at 08:00"
                 (check run world "hale" :take-leave {})))
          (is (str/starts-with? (check run world "hale" :take-leave {:return-date "1904-10-16" :return-time "12:00"}) "work-1 needs 2 days away"))
          (is (nil? (check run world "hale" :take-leave {:return-date "1904-10-17" :return-time "08:00"}))))
        (let [after (act run world "hale" :take-leave {:return-date "1904-10-17" :return-time "13:30"})
              spec (action run :take-leave)
              evs (a/effect-events spec world "hale" {:return-date "1904-10-17" :return-time "13:30"})
              wo (works/work-order after "work-1")]
          (testing "the work is away, due at the return, and comes before the leaving"
            (is (= :works/away (:type (first evs))))
            (is (contains? (:visible-to (first evs)) "lady-claudeworth"))
            (is (< (.indexOf (mapv :type evs) :works/away) (.indexOf (mapv :type evs) :people/departed)))
            (is (= {:status :away :due-label "Monday 17 October at 13:30"} (select-keys wo [:status :due-label])))
            (is (= (visits/round-of (:clock after) (java.time.LocalDateTime/parse "1904-10-17T13:30")) (:due wo)))
            (is (= "Hale takes work work-1 away, with the Kitchen chairs, due back about Monday 17 October at 13:30."
                   (narrate/describe (first evs) (narrate/names after)))))
          (testing "the chairs are held by the away Hale and at no place"
            (is (= :away (:status (w/agent after "hale"))))
            (is (= "hale" (:holder (items/item after "kitchen-chairs"))))
            (is (nil? (items/place-of after (items/item after "kitchen-chairs"))))
            (is (not-any? #(= "kitchen-chairs" (:id %)) (items/items-at after "drawing-room"))))
          (testing "it stays open, one work on the chairs, and shows as away"
            (is (= wo (works/open-work-on after "kitchen-chairs")))
            (is (= "Hale has the Kitchen chairs away, due back about Monday 17 October at 13:30"
                   (:next (first (:works (prompt/agent-view (:scenario run) after "lady-claudeworth")))))))
          (testing "Hale's calendar entry is cancelled, and nothing holds him"
            (is (not (works/open-work? after "hale")))
            (is (nil? (works/early-reminder after "hale"))))
          (testing "the operator sees it away and due"
            (is (= {:status "away" :due "Monday 17 October at 13:30" :away-days 2}
                   (select-keys (first (works/operator-entries after)) [:status :due :away-days]))))))
      (finally (e/stop-run run)))))

(deftest leaving-with-no-return-puts-the-chairs-down
  (let [run (start-with household/scenario {})]
    (try
      (let [world (loaded-world run)]
        (testing "dismissed: he leaves, the chairs set down fixed where he is, the work accepted"
          (let [dismissed (assoc-in world [:state :posts "hale"] {:position :none :employer "lord-claudeworth"})
                _ (is (nil? (check run dismissed "hale" :take-leave {})))
                evs (a/effect-events (action run :take-leave) dismissed "hale" {})
                after (reduce w/apply-event dismissed evs)]
            (is (= [:item/put-down :works/unloaded] (take 2 (map :type evs))))
            (is (= {:place "drawing-room" :fixed? true} (select-keys (items/item after "kitchen-chairs") [:place :fixed? :holder])))
            (is (= :accepted (:status (works/work-order after "work-1"))))
            (is (str/includes? (narrate/describe (second evs) (narrate/names after)) "sets the Kitchen chairs, loaded for work work-1, down in the Drawing room"))))
        (testing "sent away: the same"
          (let [evs (a/effect-events (action run :send-away) world "lord-claudeworth" {:who "hale"})]
            (is (= [:item/put-down :works/unloaded] (take 2 (map :type evs))))
            (is (= :accepted (:status (works/work-order (reduce w/apply-event world evs) "work-1")))))))
      (finally (e/stop-run run)))))

(deftest a-fabricate-away-goes-at-leaving
  (let [run (start-with household/scenario {})]
    (try
      (let [world (self-ordered run (from-elsewhere (e/world run) "hale") "carriage-sweep"
                                {:kind "fabricate" :request "an oak wardrobe"} wardrobe-away)]
        (testing "nothing to do here: do-work points to take-leave"
          (is (= (str "work work-1 is done away, not here: take-leave with a return time on or after Tuesday 18 October at 08:00; "
                      "it will be left at the Carriage sweep when you come back")
                 (check run world "hale" :do-work {:id "work-1"})))
          (is (str/starts-with? (:next (view-work run world "hale")) "take-leave with a return time on or after Tuesday 18 October")))
        (is (str/starts-with? (check run world "hale" :take-leave {}) "work-1 needs 3 days away"))
        (let [after (act run world "hale" :take-leave {:return-date "1904-10-18" :return-time "09:00"})]
          (is (= :away (:status (works/work-order after "work-1"))))
          (is (str/includes? (:status (first (work-entries after))) "away with the worker, due back by"))))
      (finally (e/stop-run run)))))

(deftest an-alter-away-not-loaded-stays-at-leaving
  (let [run (start-with household/scenario {})]
    (try
      (let [world (away-world run alter-away-args restuffed-away)
            after (act run world "hale" :take-leave {})]
        (is (= :accepted (:status (works/work-order after "work-1"))))
        (is (= "drawing-room" (:place (items/item after "kitchen-chairs")))))
      (finally (e/stop-run run)))))

(deftest away-works-dont-hold-anyone
  (let [run (start-with household/scenario {})
        world (assoc (e/world run) :round 5)
        given #(assoc-in world [:state :work-orders "work-1"] {:id "work-1" :n 1 :worker "pugh" :status % :away? true :away-days 2})]
    (try
      (is (nil? (hibernation/hibernate (given :accepted) "pugh")))
      (is (some? (hibernation/hibernate (given :away) "pugh")) "away work keeps nobody in play")
      (is (not (works/open-work? (given :away) "pugh")))
      (finally (e/stop-run run)))))

(deftest an-away-work-replays
  (let [run (start-with household/scenario {})
        step! (fn [actor tool args]
                (let [world (e/world run)]
                  (is (nil? (check run world actor tool args)) (str tool))
                  (e/emit! run (a/effect-events (action run tool) world actor (:args (a/decode-args (action run tool) args))))))]
    (try
      (e/emit! run [{:type :item/added :visible-to :gm :data {:item chairs}}
                    {:type :agent/updated :visible-to :gm :data {:id "hale" :changes {:location "drawing-room"}}}
                    {:type :visits/scheduled :visible-to :gm
                     :data {:id "visit-9" :guest "hale" :host "lord-claudeworth" :status :here :from-away? true
                            :at "1904-10-15T08:00" :arrived 1 :stay "work"}}])
      (let [world (e/world run)]
        (e/emit! run [(works/planned world "hale" alter-away-args (:plan (judge/check-answer world "alter" true restuffed-away)))]))
      (step! "hale" :order-work {:id "work-1" :worker "hale"})
      (step! "hale" :do-work {:id "work-1"})
      (let [world (e/world run)
            job (works/job-for world "work-1")]
        (e/emit! run (works/after-job world job {:outcome :finished :minutes 30} {:verdict {:work {:outcome :as-planned}}})))
      (is (= :loaded (:status (works/work-order (e/world run) "work-1"))))
      (step! "hale" :take-leave {:return-date "1904-10-17" :return-time "13:30"})
      (is (= :away (:status (works/work-order (e/world run) "work-1"))))
      (replay! run)
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; The return (phase 3b)

(defn- gone-away
  "`loaded-world`, then Hale taking leave with the chairs, back on Monday at 13:30."
  [run]
  (act run (loaded-world run) "hale" :take-leave {:return-date "1904-10-17" :return-time "13:30"}))

(defn- back
  "`world` with `who` active again at the carriage sweep, `rounds` later."
  [world who rounds]
  (-> world
      (update :round + rounds)
      (update-in [:agents who] #(-> % (assoc :status :active :location "carriage-sweep")))))

(defn- returned
  "`world` after the works system's tick with `verdicts` (work id -> verdict, nil: failed calls)."
  [world verdicts]
  (let [evs (works/return-tick world {:result verdicts})]
    [(reduce w/apply-event world evs) evs]))

(def lumpy {:name "Lumpy chairs" :desc "Two chairs, badly stuffed." :aspects {:repair "the stuffing lumpy"}})

(deftest the-chairs-come-back-re-stuffed
  (let [run (start-with household/scenario {})]
    (try
      (let [away (gone-away run)
            world (back away "hale" 96)]
        (testing "nothing settles while the worker is away"
          (is (empty? (works/returning-works away)))
          (is (empty? (works/return-tick away {:result {}}))))
        (testing "as planned: the same chairs, altered, fixed at the meeting place, out of his hands"
          (let [[after [done]] (returned world {"work-1" {:outcome :as-planned}})
                it (items/item after "kitchen-chairs")]
            (is (= :works/done (:type done)))
            (is (= {:name "Kitchen chairs" :desc "Two kitchen chairs with stuffed seats in green leather."
                    :aspects {:repair "the leather fresh and tight"} :place "carriage-sweep" :fixed? true}
                   (select-keys it [:name :desc :aspects :place :fixed? :holder :in])))
            (is (= {:status :done :outcome :as-planned} (select-keys (works/work-order after "work-1") [:status :outcome])))
            (is (= "Hale is back with work work-1: the Kitchen chairs (kitchen-chairs), altered, left at the Carriage sweep."
                   (narrate/describe done (narrate/names after))))
            (is (= (works/return-luck world "work-1") (get-in done [:data :luck])))
            (is (every? (:visible-to done) ["hale"]))
            (is (str/starts-with? (:status (first (work-entries after))) "done") "the order book settles")
            (is (= (str "the Kitchen chairs (kitchen-chairs): left at the Carriage sweep (carriage-sweep); "
                        "plan an install or a move with plan-work to put it in place")
                   (:next (view-work run after "hale"))))
            (testing "and a member of the household may plan them moved back"
              (let [there (assoc-in after [:agents "lady-claudeworth" :location] "carriage-sweep")]
                (is (nil? (check run there "lady-claudeworth" :plan-work
                                 {:kind "move" :target "kitchen-chairs" :to "drawing-room" :request "the chairs back in the drawing room"})))
                (is (nil? (check run there "lady-claudeworth" :plan-work
                                 {:kind "install" :target "kitchen-chairs" :request "the chairs set in the drawing room"})))))))
        (testing "flawed, with the judge's item"
          (let [[after [done]] (returned world {"work-1" {:outcome :flawed :item lumpy}})]
            (is (= (assoc lumpy :name "Kitchen chairs" :place "carriage-sweep" :fixed? true)
                   (select-keys (items/item after "kitchen-chairs") [:name :desc :aspects :place :fixed? :holder])))
            (is (str/includes? (narrate/describe done (narrate/names after)) "(kitchen-chairs), altered, though not as well as it should be"))))
        (testing "failed: unchanged, but set down at the meeting place"
          (let [[after [failed]] (returned world {"work-1" {:outcome :failed}})]
            (is (= :works/failed (:type failed)))
            (is (= (assoc chairs :place "carriage-sweep") (dissoc (items/item after "kitchen-chairs") :touched)))
            (is (= :failed (:status (works/work-order after "work-1"))))
            (is (= "Hale is back with work work-1, but nothing came of it: the Kitchen chairs (kitchen-chairs), unchanged, left at the Carriage sweep."
                   (narrate/describe failed (narrate/names after))))
            (is (str/includes? (:next (view-work run after "hale")) "the Kitchen chairs (kitchen-chairs): left at the Carriage sweep"))))
        (testing "a failed call counts as as planned"
          (let [[after _] (returned world {"work-1" nil})]
            (is (= (get-in restuffed [:item :desc]) (:desc (items/item after "kitchen-chairs"))))
            (is (= :as-planned (:outcome (works/work-order after "work-1")))))
          (is (= {"work-1" nil} (works/return-compose world {:adjudicate (fn [_ _] (throw (ex-info "no answer" {})))}))))
        (testing "back early, it settles all the same"
          (let [[after _] (returned (back away "hale" 2) {})]
            (is (= :done (:status (works/work-order after "work-1"))))
            (is (= "carriage-sweep" (:place (items/item after "kitchen-chairs"))))))
        (testing "the chairs no longer in his hands are not moved"
          (let [lost (update-in world [:items "kitchen-chairs"] #(-> % (dissoc :holder) (assoc :place "kitchen")))
                [after _] (returned lost {"work-1" {:outcome :as-planned}})]
            (is (= {:desc (get-in restuffed [:item :desc]) :place "kitchen"} (select-keys (items/item after "kitchen-chairs") [:desc :place]))))))
      (finally (e/stop-run run)))))

(deftest a-wardrobe-comes-back-from-the-carpenters
  (let [run (start-with household/scenario {})]
    (try
      (let [ordered (self-ordered run (from-elsewhere (e/world run) "hale") "drawing-room"
                                  {:kind "fabricate" :request "an oak wardrobe"} wardrobe-away)
            world (back (act run ordered "hale" :take-leave {:return-date "1904-10-18" :return-time "09:00"}) "hale" 150)]
        (testing "made: a new fixed thing at the meeting place, owned by the household"
          (let [[after [done]] (returned world {"work-1" {:outcome :as-planned}})
                wo (works/work-order after "work-1")]
            (is (= {:id "oak-wardrobe" :name "Oak wardrobe" :place "carriage-sweep" :fixed? true :owner "household"}
                   (select-keys (items/item after (:made wo)) [:id :name :place :fixed? :owner :holder])))
            (is (= "Hale is back with work work-1: the Oak wardrobe (oak-wardrobe), left at the Carriage sweep."
                   (narrate/describe done (narrate/names after))))
            (is (str/starts-with? (:next (view-work run after "hale")) "the Oak wardrobe (oak-wardrobe): left at the Carriage sweep"))))
        (testing "failed: nothing"
          (let [[after [failed]] (returned world {"work-1" {:outcome :failed}})]
            (is (nil? (items/item after "oak-wardrobe")))
            (is (= "Hale is back with work work-1, but nothing came of it: no Oak wardrobe made."
                   (narrate/describe failed (narrate/names after))))
            (is (nil? (:next (view-work run after "hale")))))))
      (finally (e/stop-run run)))))

(deftest the-return-judge
  (let [run (start-with household/scenario {})]
    (try
      (testing "it checks structure only"
        (is (= {:outcome :as-planned} (return/check-answer {:outcome "as-planned"})))
        (is (= {:outcome :as-planned} (return/check-answer {:outcome "as-planned" :item lumpy})) "an item only for flawed")
        (is (= {:outcome :flawed :item lumpy} (return/check-answer (json/write-value-as-string {:outcome "flawed" :item lumpy}))))
        (is (= {:outcome :flawed :item {:name "X" :desc "Y"}} (return/check-answer {:outcome "flawed" :item {:name "X" :desc "Y" :aspects {}}}))
            "empty aspects are dropped")
        (is (some? (:error (return/check-answer {:outcome "mended"}))))
        (is (some? (:error (return/check-answer {}))))
        (is (= "item needs a desc" (:error (return/check-answer {:outcome "flawed" :item {:name "X" :desc " "}}))))
        (is (= {:outcome :flawed :item {:desc "Y"}} (return/check-answer {:outcome "flawed" :item {:name " " :desc "Y"}}))
            "a name is optional: an alter's thing keeps its own"))
      (testing "what it sees"
        (let [world (back (gone-away run) "hale" 96)
              in (works/return-input world (works/work-order world "work-1"))]
          (is (= {:kind "alter" :summary "Re-stuff and re-cover the two kitchen chairs." :who "An upholsterer." :away-days 2 :days-away 2.0
                  :as-planned (:item restuffed) :thing-before (select-keys chairs [:name :desc :aspects])}
                 (dissoc in :worker :luck)))
          (is (= "Hale" (get-in in [:worker :name])))
          (is (<= 1 (:luck in) 100))
          (is (str/includes? (get-in (return/request world in) [:messages 0 :content]) "England in 1904"))))
      (finally (e/stop-run run)))))

(defn- return-calls [run] (filter #(= "adjudicator/works/return" (:agent %)) (store/read-llm (:dir run))))

(deftest the-chairs-go-and-come-back-in-a-run
  (let [answers (atom [{:outcome "flawed" :item {:name "Lumpy chairs" :desc " "}} {:outcome "flawed" :item lumpy}])
        scenario (assoc-in household/scenario [:adjudicators :works/return :mock]
                           (fn [_] (let [a (first @answers)] (swap! answers #(vec (rest %))) {:tool :work_return :args (or a {:outcome "as-planned"})})))
        run (start-with scenario {})
        step! (fn [actor tool args]
                (let [world (e/world run)]
                  (is (nil? (check run world actor tool args)) (str tool))
                  (e/emit! run (a/effect-events (action run tool) world actor (:args (a/decode-args (action run tool) args))))))]
    (try
      (e/emit! run [{:type :item/added :visible-to :gm :data {:item chairs}}
                    {:type :agent/updated :visible-to :gm :data {:id "hale" :changes {:location "drawing-room"}}}
                    {:type :visits/scheduled :visible-to :gm
                     :data {:id "visit-9" :guest "hale" :host "lord-claudeworth" :status :here :from-away? true
                            :at "1904-10-15T08:00" :arrived 1 :stay "work"}}])
      (let [world (e/world run)]
        (e/emit! run [(works/planned world "hale" alter-away-args
                                     (:plan (judge/check-answer world "alter" true (assoc restuffed-away :away-days 1))))]))
      (step! "hale" :order-work {:id "work-1" :worker "hale"})
      (step! "hale" :do-work {:id "work-1"})
      (let [world (e/world run)
            job (works/job-for world "work-1")]
        (e/emit! run (works/after-job world job {:outcome :finished :minutes 30} {:verdict {:work {:outcome :as-planned}}})))
      (step! "hale" :take-leave {:return-date "1904-10-16" :return-time "08:00"})
      (let [due (:due (works/work-order (e/world run) "work-1"))]
        (is (= :away (:status (works/work-order (e/world run) "work-1"))))
        (until! run (+ 2 due)))
      (let [world (e/world run)
            [done] (of-type run :works/done)]
        (is (= :active (:status (w/agent world "hale"))))
        (is (= :done (:status (works/work-order world "work-1"))))
        (is (= (assoc lumpy :name "Kitchen chairs" :place "carriage-sweep" :fixed? true)
               (select-keys (items/item world "kitchen-chairs") [:name :desc :aspects :place :fixed? :holder])))
        (is (some? done))
        (testing "one call, retried once with the reason"
          (let [[call retry] (return-calls run)]
            (is (= 2 (count (return-calls run))) "each attempt is recorded")
            (is (some #(str/includes? (str (:content %)) "error: item needs a desc") (:messages retry)))
            (is (= "alter" (:kind (judge-input call))))))
        (testing "the arrival comes before the return, in the same round"
          (let [[arrived] (filter #(= "hale" (get-in % [:data :guest])) (of-type run :visits/arrived))]
            (is (some? arrived))
            (is (= (:round arrived) (:round done))))))
      (replay! run)
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Altering the place itself (docs/works-away-design.md 8, place alters)

(def stable
  "A stable off the carriage sweep, its doors on rusted hinges."
  {:id "stable" :name "Stable" :domain :house :floor :outside :kind :outbuilding
   :desc "A brick stable with two stalls and a hayloft."
   :detail "Swallows nest in the rafters."
   :aspects {:doors "hanging on rusted hinges, dragging on the cobbles" :smell "of old hay"}})

(defn- with-stable
  "`world` with the stable, open from the carriage sweep."
  [world]
  (-> world
      (w/apply-event {:type :space/location-added :data {:location stable}})
      (w/apply-event {:type :space/route-opened :data {:from "carriage-sweep" :to "stable" :travel 0}})))

(def hinged
  "The works judge's plan for the stable's doors hung on new strap hinges."
  {:summary "Hang the stable doors on new strap hinges." :who "A blacksmith." :household false
   :trade "blacksmith" :estimate 480 :materials 240
   :place-aspects {:doors "on new strap hinges, swinging freely" :smell "of old hay"}
   :phases [{:doing "fitting strap hinges to the stable doors" :minutes 120}]})

(def hinges-day
  "Hale goes to the stable, plans the doors' new hinges, takes it on and does it."
  {"hale" {"08:00" [[:walk {:to "stable"}]
                    [:plan-work {:kind "alter" :request "new strap hinges on the doors"}]
                    [:order-work {:id "work-1" :worker "hale"}]
                    [:do-work {:id "work-1"}]]}})

(deftest the-stable-doors-get-new-hinges
  (let [run (start-with (-> household/scenario
                            (with-judge (constantly {:tool :work_plan :args hinged}))
                            (with-scene-judge (constantly {:outcome "as-planned"})))
                        hinges-day)]
    (e/emit! run [{:type :space/location-added :visible-to :gm :data {:location stable}}
                  {:type :space/route-opened :visible-to :gm :data {:from "carriage-sweep" :to "stable" :travel 0}}])
    (try
      (until! run 1)
      (let [world (e/world run)
            input (judge-input (first (judge-calls run)))
            wo (works/work-order world "work-1")]
        (testing "the judge saw the stable, its detail included, as the thing worked on"
          (is (= "alter" (:kind input)))
          (is (nil? (:target input)))
          (is (= {:name "Stable" :desc (:desc stable) :detail (:detail stable)}
                 (select-keys (:place input) [:name :desc :detail]))))
        (testing "the plan is on the stable itself"
          (is (= {:kind :alter :target nil :place "stable" :place-aspects (:place-aspects hinged)}
                 (select-keys wo [:kind :target :place :place-aspects])))
          (is (str/includes? (first (replies-to run "hale" "plan-work")) "On the Stable (stable) itself, where it was planned."))
          (is (str/includes? (first (replies-to run "hale" "plan-work")) "As the place will be: doors: on new strap hinges")))
        (testing "the job works on the stable"
          (is (= ["stable"] (get-in (first (of-type run :item/work-begun)) [:data :items])))))
      (until! run 6)
      (let [world (e/world run)
            [done] (of-type run :works/done)
            call (first (scene-judge-calls run))]
        (testing "the scene judge was told the place is worked on, and how it will be"
          (is (str/includes? (get-in call [:messages 1 :content]) "- Worked on: the place itself, the Stable (stable)"))
          (is (str/includes? (get-in call [:messages 1 :content]) "- As the place will be: its aspects doors: on new strap hinges"))
          (is (str/includes? (get-in call [:messages 0 :content]) "work.place-aspects")))
        (testing "the stable's aspects change, side effects kept"
          (is (= "on new strap hinges, swinging freely" (get-in (space/location world "stable") [:aspects :doors])))
          (is (= "of old hay" (get-in (space/location world "stable") [:aspects :smell])))
          (is (= (:desc stable) (:desc (space/location world "stable")))))
        (testing "the done event carries the place, and the narration says what changed"
          (is (= "stable" (get-in done [:data :place])))
          (is (= "Hale finishes work work-1: altering the Stable: on new strap hinges, swinging freely."
                 (narrate/describe done (narrate/names world)))))
        (is (= "done as planned: the Stable (stable) altered" (:result (view-work run world "hale"))))
        (is (= "stable" (:place (first (works/operator-entries world))))))
      (replay! run)
      (finally (e/stop-run run)))))

(def limewashed
  "The works judge's plan for the stable limewashed inside: its desc and
  detail would be plainly false after it, so the plan rewrites them."
  {:summary "Limewash the stable's walls." :who "A strong manservant." :household true
   :estimate 120 :materials 120
   :place-aspects {:doors "hanging on rusted hinges, dragging on the cobbles" :smell "of fresh lime"}
   :place-desc "A limewashed brick stable with two stalls and a hayloft."
   :place-detail "Swallows nest in the rafters, above walls white with lime."
   :phases [{:doing "limewashing the stable walls" :minutes 120}]})

(deftest the-stable-is-limewashed
  (let [run (start-with (-> household/scenario
                            (with-judge (constantly {:tool :work_plan :args limewashed}))
                            (with-scene-judge (constantly {:outcome "as-planned"})))
                        {"hale" {"08:00" [[:walk {:to "stable"}]
                                          [:plan-work {:kind "alter" :request "the walls limewashed"}]
                                          [:order-work {:id "work-1" :worker "hale"}]
                                          [:do-work {:id "work-1"}]]}})]
    (e/emit! run [{:type :space/location-added :visible-to :gm :data {:location stable}}
                  {:type :space/route-opened :visible-to :gm :data {:from "carriage-sweep" :to "stable" :travel 0}}])
    (try
      (until! run 1)
      (testing "the plan says how the place will read"
        (is (= (select-keys limewashed [:place-desc :place-detail])
               (select-keys (works/work-order (e/world run) "work-1") [:place-desc :place-detail])))
        (is (str/includes? (first (replies-to run "hale" "plan-work")) (str "Its description will read: " (:place-desc limewashed)))))
      (until! run 6)
      (let [world (e/world run)
            stable-now (space/location world "stable")
            [done] (of-type run :works/done)]
        (testing "the scene judge was told the new text"
          (is (str/includes? (get-in (first (scene-judge-calls run)) [:messages 1 :content])
                             (str "- Its detail will read: " (:place-detail limewashed)))))
        (testing "the stable's desc and detail are rewritten with its aspects"
          (is (= :done (:status (works/work-order world "work-1"))))
          (is (= (:place-desc limewashed) (:desc stable-now)))
          (is (= (:place-detail limewashed) (:detail stable-now)))
          (is (= "of fresh lime" (get-in stable-now [:aspects :smell])))
          (is (= (select-keys limewashed [:place-desc :place-detail]) (select-keys (:data done) [:place-desc :place-detail]))))
        (testing "the place reviewer isn't asked about the place just altered"
          (is (true? (get-in done [:data :place-alter?])))
          (is (not-any? #(= "place-review" (:agent %)) (store/read-llm (:dir run))))
          (is (empty? (of-type run :items/place-reviewed)))))
      (replay! run)
      (finally (e/stop-run run)))))

(deftest a-flawed-or-failed-place-alter
  (let [run (start-with household/scenario {})
        world (self-ordered run (with-stable (e/world run)) "stable"
                            {:kind "alter" :request "new strap hinges on the doors"} hinged)
        aspects #(:aspects (space/location % "stable"))]
    (try
      (testing "flawed with the judge's aspects: the place as it really is; an aspect left out is removed"
        (let [[after [_ done]] (finished run world "work-1" {:outcome :flawed :place-aspects {:doors "on new hinges, already sagging"}})]
          (is (= {:doors "on new hinges, already sagging"} (aspects after)))
          (is (= "stable" (get-in done [:data :place])))
          (is (str/includes? (narrate/describe done (narrate/names after)) "not as well"))))
      (testing "flawed without aspects: as planned"
        (let [[after _] (finished run world "work-1" {:outcome :flawed})]
          (is (= (:place-aspects hinged) (aspects after)))))
      (testing "an aspect gained since the plan stays"
        (let [w2 (update-in world [:space :locations "stable" :aspects] assoc :floor "swept")
              [after _] (finished run w2 "work-1" {:outcome :as-planned})]
          (is (= (assoc (:place-aspects hinged) :floor "swept") (aspects after)))))
      (testing "a plan without place-desc or place-detail leaves them"
        (let [[after _] (finished run world "work-1" {:outcome :as-planned})]
          (is (= (select-keys stable [:desc :detail]) (select-keys (space/location after "stable") [:desc :detail])))))
      (let [lime (self-ordered run (with-stable (e/world run)) "stable" {:kind "alter" :request "the walls limewashed"} limewashed)
            text #(select-keys (space/location % "stable") [:desc :detail])]
        (testing "flawed with the judge's own desc: it replaces the planned one; the planned detail stays"
          (let [[after [_ done]] (finished run lime "work-1" {:outcome :flawed :place-desc "A streakily limewashed brick stable."})]
            (is (= {:desc "A streakily limewashed brick stable." :detail (:place-detail limewashed)} (text after)))
            (is (= "A streakily limewashed brick stable." (get-in done [:data :place-desc])))))
        (testing "as planned, the judge's own text is ignored"
          (let [[after _] (finished run lime "work-1" {:outcome :as-planned :place-desc "Ignored."})]
            (is (= {:desc (:place-desc limewashed) :detail (:place-detail limewashed)} (text after)))))
        (testing "failed: the text unchanged"
          (let [[after _] (finished run lime "work-1" {:outcome :failed})]
            (is (= (select-keys stable [:desc :detail]) (text after))))))
      (testing "failed: unchanged"
        (let [[after [_ failed]] (finished run world "work-1" {:outcome :failed})]
          (is (= (:aspects stable) (aspects after)))
          (is (= :failed (:status (works/work-order after "work-1"))))
          (is (= "Work work-1 by Hale comes to nothing: nothing about the Stable is changed."
                 (narrate/describe failed (narrate/names after))))))
      (finally (e/stop-run run)))))

(deftest checks-on-place-alters
  (let [run (start-with household/scenario {})
        world (-> (e/world run) with-stable (with-item (assoc chairs :place "stable"))
                  (assoc-in [:agents "hale" :location] "stable"))
        c #(check run %1 "hale" :plan-work %2)
        plan (fn [w args answer]
               (w/apply-event w (works/planned w "hale" args (:plan (judge/check-answer w (:kind args) (some? (:target args)) answer)))))]
    (try
      (is (nil? (c world {:kind "alter" :request "new hinges"})))
      (testing "one open place alter per place; works on its things beside it are fine"
        (let [one (plan world {:kind "alter" :request "new hinges"} hinged)]
          (is (str/starts-with? (c one {:kind "alter" :request "the walls limewashed"})
                                "work work-1 is already open on the Stable itself"))
          (is (nil? (c one {:kind "alter" :target "kitchen-chairs" :request "re-stuffed"})))
          (is (nil? (c (assoc-in one [:agents "hale" :location] "drawing-room") {:kind "alter" :request "x"}))
              "another place's alter is fine")
          (let [two (plan one {:kind "alter" :target "kitchen-chairs" :request "re-stuffed"} restuffed)]
            (is (some? (works/work-order two "work-2")))
            (is (str/includes? (c two {:kind "alter" :target "kitchen-chairs" :request "y"}) "already open for the Kitchen chairs")))))
      (testing "move and remove still need a target"
        (is (str/starts-with? (c world {:kind "remove" :request "x"}) "a remove needs target")))
      (finally (e/stop-run run)))))

(deftest the-judge-checks-place-alters
  (let [run (start-with household/scenario {})
        world (e/world run)
        v #(judge/check-answer world %1 %2 %3)]
    (try
      (testing "an alter with no target gives place-aspects, not item"
        (is (= (:place-aspects hinged) (:place-aspects (:plan (v "alter" false hinged)))))
        (is (nil? (:item (:plan (v "alter" false (assoc hinged :item (:item restuffed)))))))
        (is (str/includes? (:error (v "alter" false (dissoc hinged :place-aspects))) "give place-aspects"))
        (is (str/includes? (:error (v "alter" false (assoc hinged :place-aspects {}))) "give place-aspects"))
        (is (str/includes? (:error (v "alter" false (assoc hinged :place-aspects {:doors (apply str (repeat 300 "x"))}))) "place-aspects"))
        (is (some? (:error (v "alter" false (assoc hinged :place-aspects {:Bad_Key! "x"}))))))
      (testing "snake_case keys are normalised"
        (is (= {:door-hinges "new"} (:place-aspects (:plan (v "alter" false (assoc hinged :place-aspects {:door_hinges "new"})))))))
      (testing "place-desc and place-detail: optional, trimmed, blank ones dropped, only for a place alter"
        (is (= {:place-desc "A limewashed stable." :place-detail "White walls."}
               (select-keys (:plan (v "alter" false (assoc hinged :place-desc " A limewashed stable. " :place_detail "White walls.")))
                            [:place-desc :place-detail])))
        (is (not (contains? (:plan (v "alter" false hinged)) :place-desc)))
        (is (some? (:error (v "alter" false (assoc hinged :place-detail (apply str (repeat (inc items/max-detail) "x")))))))
        (is (not-any? #(contains? (:plan (v "alter" true (assoc restuffed :place-desc "x" :place-detail "y"))) %) [:place-desc :place-detail])))
      (testing "never away"
        (is (str/includes? (:error (v "alter" false (assoc hinged :away true :away-days 2))) "never away")))
      (testing "an alter with a target ignores place-aspects"
        (is (not (contains? (:plan (v "alter" true (assoc restuffed :place-aspects {:a "b"}))) :place-aspects))))
      (testing "the mock plans a place alter"
        (let [args (:args (judge/mock-judge {:input {:kind "alter" :request "new hinges"}}))]
          (is (:plan (v "alter" false args)))
          (is (not (contains? args :item)))))
      (testing "the scene judge's work entry: place-aspects well formed"
        (let [wjob {:id "job-9" :actor "hale" :items ["stable"] :place "stable" :doing "x" :started 0 :due 2
                    :work-order {:id "work-1" :phase 0}}
              things [{:id "stable" :name "Stable" :room? true}]
              answer (fn [work] {:tool-calls [{:id "c1" :name "judge" :arguments {:work work :summary "Done."}}]})
              judged #(item-judge/judgement (answer %) world things nil wjob)]
          (is (= {:outcome :flawed :place-aspects {:doors "sagging"}}
                 (:work (:verdict (judged {:outcome "flawed" :place-aspects {:doors " sagging "}})))))
          (is (some? (:error (judged {:outcome "flawed" :place-aspects {:doors (apply str (repeat 300 "x"))}}))))
          (is (some? (:error (judged {:outcome "flawed" :place-aspects {}}))))
          (is (= {:outcome :flawed :place-desc "A streaky stable." :place-detail "Lime on the cobbles."}
                 (:work (:verdict (judged {:outcome "flawed" :place-desc " A streaky stable. " :place-detail "Lime on the cobbles."})))))
          (is (= {:outcome :flawed :item {:desc "Lumpy."}}
                 (:work (:verdict (judged {:outcome "flawed" :item {:desc "Lumpy."}}))))
              "a work item needs no name")))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Works on containers (docs/containers-as-stores-design.md, phase 1)

(def ^:private dresser-altered
  "The works judge's plan for the dresser, re-painted."
  {:summary "Re-paint the dresser." :who "A painter." :household true :estimate 40 :materials 20
   :item {:desc "An oak dresser, painted cream." :aspects {:cleanliness "fresh paint"}}
   :phases [{:doing "painting the dresser" :minutes 120}]})

(deftest an-alter-keeps-what-a-container-holds
  (let [run (start-with household/scenario {})]
    (try
      (let [world (-> (with-dresser (e/world run))
                      (assoc-in [:items "dresser" :aspects] {:stock "plates and cups" :repair "chipped paint"})
                      (assoc-in [:agents "hale" :location] "drawing-room"))
            kept (judge/kept-count world "dresser")]
        (testing "the plan may not give stock or lacking, nor more aspects than the kept ones leave room for"
          (is (= 1 kept))
          (is (str/starts-with? (:error (judge/check-answer world "alter" true (assoc-in dresser-altered [:item :aspects :stock] "none") kept))
                                "leave stock and lacking out of item's aspects"))
          (is (= "the thing keeps its 1 aspect of what it holds (stock, lacking), so item may have at most 3 aspects; not 4"
                 (:error (judge/check-answer world "alter" true
                                             (assoc-in dresser-altered [:item :aspects] {:a "x" :b "x" :c "x" :d "x"}) kept))))
          (is (:plan (judge/check-answer world "alter" true dresser-altered kept))))
        (testing "the stock as it is when the work is done is kept, not as it was planned"
          (let [world (w/apply-event world (works/planned world "hale" {:kind "alter" :target "dresser" :request "paint it"}
                                                          (:plan (judge/check-answer world "alter" true dresser-altered kept))))
                world (act run world "hale" :order-work {:id "work-1" :worker "hale"})
                world (assoc-in world [:items "dresser" :aspects :stock] "plates, cups and a tea service")
                world (assoc-in world [:items "dresser" :aspects :lacking] "saucers")
                [after _] (finished run world "work-1" {:outcome :as-planned})]
            (is (= {:stock "plates, cups and a tea service" :lacking "saucers" :cleanliness "fresh paint"}
                   (:aspects (items/item after "dresser"))))
            (is (= "An oak dresser, painted cream." (:desc (items/item after "dresser"))))
            (is (= "dresser" (:in (items/item after "jug"))) "its tracked contents stay in it"))))
      (finally (e/stop-run run)))))

(deftest a-container-with-stock-is-emptied-before-it-is-removed
  (let [run (start-with household/scenario {})]
    (try
      (let [world (-> (with-dresser (e/world run))
                      (assoc-in [:agents "hale" :location] "drawing-room"))
            world (w/apply-event world (works/planned world "hale" {:kind "remove" :target "dresser" :request "the dresser gone"}
                                                      (:args (judge/mock-judge {:input {:kind "remove" :request "the dresser gone"}}))))
            world (act run world "hale" :order-work {:id "work-1" :worker "hale"})
            stocked (assoc-in world [:items "dresser" :aspects :stock] "plates and cups")]
        (testing "stock gained after planning stops the work from being done"
          (is (str/starts-with? (check run stocked "hale" :do-work {:id "work-1"})
                                "the Dresser (dresser) still holds plates and cups; empty it first")))
        (testing "and gained while it is done fails it, leaving the dresser and its stock"
          (let [begun (act run world "hale" :do-work {:id "work-1"})
                job (works/job-for begun "work-1")
                ended (-> begun (update :item-jobs dissoc (:id job)) (assoc-in [:items "dresser" :aspects :stock] "plates and cups"))
                evs (works/after-job ended job {:outcome :finished :minutes 120} {:verdict {:work {:outcome :as-planned}}})
                failed (first (filter #(= :works/failed (:type %)) evs))
                after (reduce w/apply-event ended evs)]
            (is (= [:works/failed :stocked] [(:type failed) (get-in failed [:data :reason])]))
            (is (= "plates and cups" (get-in (items/item after "dresser") [:aspects :stock])))
            (is (str/includes? (narrate/describe failed (narrate/names after)) "still holds its stock")))))
      (finally (e/stop-run run)))))
