(ns manor.space-test
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.test-support :as support]
            [manor.io.store :as store]
            [manor.core.space :as space]
            [manor.engine.prompt :as prompt]
            [manor.world :as w]))

;; All runs here use {:test? true}, so they live under test-runs/.
(use-fixtures :once support/with-runs)

(defn- village []
  (e/start-run :village {:llm :mock :offline? true :test? true :run-id (str (gensym "space-village-"))}))

(defn- action [run n] (first (filter #(= n (:name %)) (:actions run))))

(defn- perform
  "Check and apply an action purely. Returns [world events] or a rejection reason."
  [run world actor n args]
  (let [act (action run n)]
    (or (a/check act world actor args)
        (let [evs (a/effect-events act world actor args)]
          [(reduce w/apply-event world evs) evs]))))

(deftest graph-and-views
  (let [run (village)
        world (e/world run)]
    (testing "the scenario's graph is built from events"
      (is (= #{"square" "market" "fields" "lisbon"} (set (keys (get-in world [:space :locations])))))
      (is (= 2 (:travel (space/route world "lisbon" "square")))))
    (testing "agents start where their role says"
      (is (= "fields" (space/location-of world "ana")))
      (is (= "market" (space/location-of world "clara"))))
    (testing "an agent's view includes where they are, exits and who is there"
      (let [loc (:location (prompt/agent-view (:scenario run) world "ana"))]
        (is (= "fields" (get-in loc [:here :id])))
        (is (= #{"market" "square"} (set (map :to (:exits loc)))))
        (is (= ["bruno"] (map :id (:people-here loc))))))
    (testing "quickest path"
      (is (= ["square" "lisbon"] (space/path world "fields" "lisbon")))
      (is (= "square" (space/next-step world "fields" "lisbon"))))
    (e/stop-run run)))

(deftest moving-and-hearing
  (let [run (village)
        world (e/world run)
        [world [moved]] (perform run world "ana" :move {:to "market"})]
    (testing "a one-round move is immediate and seen at both ends"
      (is (= "market" (space/location-of world "ana")))
      (is (= #{"ana" "bruno" "clara"} (:visible-to moved))))
    (testing "speech is heard only where it is said"
      (let [[_ [said]] (perform run world "ana" :say {:text "hello"})]
        (is (= #{"ana" "clara"} (:visible-to said)))))
    (testing "whispering and trading need both people in the same place"
      (is (= "bruno is not here" (a/check (action run :whisper) world "ana" {:to "bruno" :text "psst"})))
      (is (= "duarte is not here" (a/check (action run :offer) world "ana" {:to "duarte" :give-coins 1})))
      (is (nil? (a/check (action run :offer) world "ana" {:to "clara" :give-coins 5 :want-grain 1}))))
    (testing "location-gated actions explain where to go"
      (is (re-find #"must be at Fields" (a/check (action run :plant) world "ana" {:grain 2}))))
    (testing "unknown or unconnected destinations are rejected"
      (is (= "there is no location moon" (a/check (action run :move) world "ana" {:to "moon"})))
      (is (= "there is no route from here to lisbon" (a/check (action run :move) world "ana" {:to "lisbon"}))))
    (e/stop-run run)))

(deftest travel-takes-time
  (let [run (village)
        world (assoc (e/world run) :round 3)
        [world [departed]] (perform run world "duarte" :move {:to "lisbon"})]
    (testing "a long trip puts the agent in transit"
      (is (= :agent/departed (:type departed)))
      (is (= 5 (get-in departed [:data :arrives])))
      (is (space/in-transit? world "duarte"))
      (is (nil? (space/location-of world "duarte"))))
    (testing "travellers can't take the move action"
      (is (not ((:available? (action run :move)) world "duarte"))))
    (testing "arrival happens at the start of the due round"
      (is (empty? (space/arrivals (assoc world :round 4))))
      (let [[arrived] (space/arrivals (assoc world :round 5))]
        (is (= "lisbon" (get-in arrived [:data :to])))
        (is (= "lisbon" (space/location-of (w/apply-event world arrived) "duarte")))))
    (e/stop-run run)))

(deftest travellers-skip-turns
  (let [run (village)]
    (e/auto! run 5)
    (is (= :idle (e/wait-idle run 60000)))
    (let [evs (e/events run)
          departed (first (filter #(and (= :agent/departed (:type %)) (= "clara" (:actor %))) evs))
          {:keys [arrives]} (:data departed)
          acted-in-transit (filter #(and (= "clara" (:actor %))
                                         (< (:round departed) (:round %) arrives)
                                         (not (#{:village/ate :village/hungry :llm/usage} (:type %))))
                                   evs)]
      (is (some? departed))
      (is (empty? acted-in-transit))
      (is (some #(and (= :agent/arrived (:type %)) (= "clara" (:actor %)) (= arrives (:round %))) evs))
      (testing "replay rebuilds positions too"
        (is (= (e/world run) (w/replay (store/read-events (:dir run)))))))
    (e/stop-run run)))

(deftest the-graph-can-change
  (let [run (village)
        world (e/world run)
        _ (is (nil? (space/close-route-problem world {:from "square" :to "lisbon"})))
        world (w/apply-event world (space/route-closed world {:from "square" :to "lisbon"}))]
    (is (= "the route to lisbon is closed" (a/check (action run :move) world "duarte" {:to "lisbon"})))
    (is (nil? (space/path world "square" "lisbon")))
    (is (= "there is no route from square to porto" (space/close-route-problem world {:from "square" :to "porto"})))
    (is (= "square already exists" (space/add-location-problem world {:id "square" :name "Square"})))
    (is (some? (space/add-location-problem world {:id "Porto!" :name "Porto"})))
    (is (nil? (space/add-location-problem world {:id "porto" :name "Porto"})))
    (let [world (w/apply-event world (space/location-added {:id "porto" :name "Porto"}))
          _ (is (= "a route needs two different locations" (space/route-problem world {:from "porto" :to "porto"})))
          _ (is (nil? (space/route-problem world {:from "square" :to "porto"})))
          world (w/apply-event world (space/route-opened world {:from "square" :to "porto" :travel 3}))]
      (is (= ["porto"] (space/path world "square" "porto")))
      (is (= 3 (:travel (space/route world "porto" "square")))))
    (testing "operator can place an agent directly"
      @(e/place! run "ana" "square")
      (is (= "square" (space/location-of (e/world run) "ana"))))
    (e/stop-run run)))

(deftest next-door-routes
  (let [run (e/start-run :hamlet {:llm :mock :test? true :run-id (str (gensym "space-hamlet-"))})
        world (e/world run)]
    (testing "travel 0 routes join an area; journeys don't"
      (is (= #{"hall" "bedroom" "porch"} (space/area world "bedroom")))
      (is (= #{"green" "shop"} (space/area world "shop")))
      (is (= #{"farm"} (space/area world "farm"))))
    (testing "paths and distances count only journeys"
      (is (= ["porch" "green" "farm"] (space/path world "hall" "farm")))
      (is (= 4 (space/distance world "hall" "farm")))
      (is (= 0 (space/distance world "hall" "bedroom")))
      (is (nil? (space/distance world "hall" "nowhere"))))
    (testing "moving next door is immediate"
      (let [[world [moved]] (perform run world "ben" :move {:to "porch"})]
        (is (= :agent/moved (:type moved)))
        (is (= "porch" (space/location-of world "ben")))))
    (testing "a next-door route can be opened"
      (let [world (w/apply-event world (space/route-opened world {:from "shop" :to "farm" :travel 0}))]
        (is (contains? (space/area world "shop") "farm"))))
    (e/stop-run run)))

;; ---------------------------------------------------------------------------
;; Last seen

(defn- seen [world id] (get-in (prompt/agent-view (e/load-scenario :hamlet) world id) [:location :last-seen]))

(deftest last-seen
  (let [run (e/start-run :hamlet {:llm :mock :test? true :run-id (str (gensym "space-seen-"))})
        world (assoc (e/world run) :round 1)          ; Ada and Ben in the hall, 21:00
        [parted] (perform run world "ada" :move {:to "bedroom"})]
    (testing "nothing while they're together"
      (is (nil? (seen world "ada")))
      (is (nil? (seen world "ben"))))
    (testing "when Ada goes upstairs, Ben saw her go, and she remembers where she left him"
      (is (= [{:id "ada" :name "Ada" :place "Hall" :at "21:00" :went "Bedroom"}] (seen parted "ben")))
      (is (= [{:id "ben" :name "Ben" :place "Hall" :at "21:00"}] (seen parted "ada"))))
    (testing "together again, neither is listed; the record stays for next time"
      (let [[met] (perform run (assoc parted :round 2) "ben" :move {:to "bedroom"})]
        (is (nil? (seen met "ada")))
        (is (= "hall" (get-in met [:seen "ada" "ben" :place])))))
    (testing "a journey: the people left behind see where they set off for"
      (let [at-green (-> world
                         (w/apply-event {:type :agent/placed :data {:id "ada" :to "green"}})
                         (w/apply-event {:type :agent/placed :data {:id "ben" :to "green"}})
                         (assoc :round 3))
            [gone] (perform run at-green "ben" :move {:to "farm"})]
        (is (space/in-transit? gone "ben"))
        (is (= [{:id "ben" :name "Ben" :place "Green" :at "22:00" :went "Far farm"}] (seen gone "ada")))
        (is (= ["Green"] (map :place (seen gone "ben"))) "shown while travelling too")))
    (testing "the operator placing someone elsewhere: seen, but not where they went"
      (let [placed (w/apply-event world {:type :agent/placed :data {:id "ben" :to "shop"}})]
        (is (= [{:id "ben" :name "Ben" :place "Hall" :at "21:00"}] (seen placed "ada")))))
    (testing "most recent first, and the retired are left out"
      (let [[w1] (perform run parted "ben" :move {:to "porch"})
            w2 (w/apply-event w1 {:type :agent/retired :data {:id "ada" :reason "moved away"}})]
        (is (= ["ada"] (map :id (seen w1 "ben"))))
        (is (nil? (seen w2 "ben")))))
    (e/stop-run run)))

;; ---------------------------------------------------------------------------
;; A walk's path

(defn- graph
  "A world holding only a map: places named by id, and routes
  [from to travel] or [from to travel :one-way]."
  [ids routes]
  (reduce w/apply-event {}
          (space/init-events {:locations (for [id ids] {:id id :name id}) :routes routes})))

(deftest walk-path
  (testing "a chain: every place passed through, ending with the destination"
    (let [world (graph ["a" "b" "c" "d"] [["a" "b" 0] ["b" "c" 0] ["c" "d" 0]])]
      (is (= ["b" "c" "d"] (space/walk-path world "a" "d")))
      (is (= ["c" "b" "a"] (space/walk-path world "d" "a")))
      (is (= ["b"] (space/walk-path world "a" "b")))
      (is (= [] (space/walk-path world "a" "a")) "as path gives for here")
      (is (= (space/path world "a" "a") (space/walk-path world "a" "a")))))
  (testing "two routes equally short: the one by the lower place id, whatever order they were made in"
    (doseq [routes [[["a" "y" 0] ["y" "d" 0] ["a" "x" 0] ["x" "d" 0]]
                    [["a" "x" 0] ["x" "d" 0] ["a" "y" 0] ["y" "d" 0]]]]
      (is (= ["x" "d"] (space/walk-path (graph ["a" "x" "y" "d"] routes) "a" "d")))))
  (testing "the fewest places, with a longer route beside it"
    (let [world (graph ["a" "b" "c" "d" "e"]
                       [["a" "b" 0] ["b" "c" 0] ["c" "d" 0] ["d" "e" 0] ["a" "e" 0]])]
      (is (= ["e"] (space/walk-path world "a" "e")))
      (is (= ["e" "d"] (space/walk-path world "a" "d")))))
  (testing "a closed route is not used"
    (let [world (-> (graph ["a" "b" "c" "d"] [["a" "b" 0] ["b" "c" 0] ["c" "d" 0] ["a" "d" 0]])
                    (w/apply-event {:type :space/route-closed :data {:from "a" :to "d"}}))]
      (is (= ["b" "c" "d"] (space/walk-path world "a" "d")))
      (is (= ["c" "b" "a"] (space/walk-path world "d" "a")))))
  (testing "nil outside the area, even where a journey reaches it"
    (let [world (graph ["a" "b" "far"] [["a" "b" 0] ["b" "far" 2]])]
      (is (= ["b" "far"] (space/path world "a" "far")))
      (is (nil? (space/walk-path world "a" "far")))
      (is (nil? (space/walk-path world "a" "nowhere")))))
  (testing "a one-way route is walked only its own way"
    (let [world (graph ["a" "b" "c"] [["a" "b" 0] ["b" "c" 0] ["c" "a" 0 :one-way]])]
      (is (= ["a"] (space/walk-path world "c" "a")))
      (is (= ["b" "c"] (space/walk-path world "a" "c"))))))

;; ---------------------------------------------------------------------------
;; A journey's path, and how far one call of travel goes

(deftest travel-path
  (testing "the quickest by total travel, as distance measures it"
    (let [world (graph ["a" "b" "c" "d"] [["a" "b" 0] ["b" "d" 3] ["a" "c" 1] ["c" "d" 1]])]
      (is (= ["c" "d"] (space/travel-path world "a" "d")))
      (is (= 2 (space/distance world "a" "d")))))
  (testing "equally quick: the fewest places, then the lower ids, whatever order the routes were made in"
    (doseq [routes [[["a" "y" 0] ["y" "far" 1] ["a" "x" 0] ["x" "far" 1] ["a" "p" 0] ["p" "q" 0] ["q" "far" 1]]
                    [["a" "p" 0] ["p" "q" 0] ["q" "far" 1] ["a" "x" 0] ["x" "far" 1] ["a" "y" 0] ["y" "far" 1]]]]
      (is (= ["x" "far"] (space/travel-path (graph ["a" "p" "q" "x" "y" "far"] routes) "a" "far")))))
  (testing "here, unreachable, and a closed route"
    (let [world (-> (graph ["a" "b" "c"] [["a" "b" 1] ["b" "c" 1]])
                    (w/apply-event {:type :space/route-closed :data {:from "b" :to "c"}}))]
      (is (= [] (space/travel-path world "a" "a")))
      (is (nil? (space/travel-path world "a" "c")))
      (is (nil? (space/travel-path world "a" "nowhere"))))))

(deftest journey-stage
  (let [;; yard - lane ~1~ green - market ~3~ farm - barn, and a gate lane - green also ~1~
        world (graph ["yard" "lane" "green" "market" "farm" "barn"]
                     [["yard" "lane" 0] ["lane" "green" 1] ["green" "market" 0] ["market" "farm" 3] ["farm" "barn" 0]])
        stage (fn [from to] (space/journey-stage world from (space/travel-path world from to)))]
    (testing "the walkable stretch, a one-round leg and the walkable stretch after it"
      (is (= {:path ["lane" "green" "market"] :before ["yard" "lane"]
              :leg {:from "lane" :to "green" :travel 1} :end "market"}
             (stage "yard" "barn"))))
    (testing "a long leg: the stage ends at its far end"
      (is (= {:path ["farm"] :before ["market"] :leg {:from "market" :to "farm" :travel 3} :end "farm"}
             (stage "market" "barn")))
      (is (= {:path ["market" "farm"] :before ["green" "market"] :leg {:from "market" :to "farm" :travel 3} :end "farm"}
             (stage "green" "farm"))))
    (testing "the destination on the stretch after a short leg"
      (is (= ["lane" "green"] (:path (stage "yard" "green")))))
    (testing "no timed leg: the whole path, walkable"
      (is (= {:path ["lane"] :before ["yard" "lane"] :leg nil :end "lane"} (stage "yard" "lane"))))
    (testing "the rounds to a place on the way"
      (let [path (space/travel-path world "yard" "barn")]
        (is (= 1 (space/rounds-to world "yard" path "market")))
        (is (= 4 (space/rounds-to world "yard" path "barn")))
        (is (= 0 (space/rounds-to world "yard" path "lane")))))))
