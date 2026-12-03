(ns manor.scenarios-test
  "Every bundled scenario should run offline with its mock policy and replay
  to the same world. Add new scenarios to `bundled`: `every-bundled-mock-day`
  checks each one whatever its content, so a scenario's own test says only
  what it reads from its world file or mock day (docs/scenario-authoring.md,
  \"Stable test conditions\")."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.test-support :as support]
            [manor.io.store :as store]
            [manor.core.items :as items]
            [manor.core.space :as space]
            [manor.ruleset.init :as ruleset-init]
            [manor.ruleset.views :as views]
            [manor.world :as w]))

(def bundled [:village :treasure :quiz :claudeworth :claudeworth-medium :claudeworth-small :lodge :palace :palace-court :dressing :burglary :hidden])

(use-fixtures :once support/with-runs)

(def failures
  "Events that say a mock day went wrong: an invalid action, or a judge, the
  steward, an adjudicator or the place reviewer that never answered well."
  #{:action/forfeited :item/judge-failed :items/steward-failed :adjudication/failed
    :conversation/judge-failed :items/place-review-failed :weather/summary-failed})

(defn mock-day-rounds
  "The rounds of a mock day: a day of the scenario's clock, or 8 rounds when
  a round is a day or longer."
  [world]
  (let [minutes (get-in world [:clock :minutes-per-round])]
    (if (< minutes 1440) (quot 1440 minutes) 8)))

(deftest every-bundled-mock-day
  ;; Holds whatever the scenario's content: its world file is accepted (the
  ;; run starts), its mock day runs to the end, or to the scenario's own
  ;; :pause-when, with no failures or bad replies, and replays to the same world.
  (doseq [k bundled]
    (testing (name k)
      (let [run (e/start-run k {:llm :mock :offline? true :test? true
                                :run-id (str (gensym (str "mock-day-" (name k) "-")))})
            rounds (mock-day-rounds (e/world run))]
        (try
          (e/auto! run rounds)
          (is (= :idle (e/wait-idle run 300000)))
          (let [world (e/world run)
                events (e/events run)
                own-pause (some-> (:pause-when (:scenario run)) (apply [world]))]
            (is (or (= rounds (:round world)) (some? own-pause))
                "the day runs to its last round unless the scenario says it is over")
            (is (every? #(= [own-pause] (get-in % [:data :reasons])) (filter #(= :run/paused (:type %)) events))
                "no pause but the scenario's own")
            (is (empty? (filter #(failures (:type %)) events))
                "the mock policy chooses valid actions, and every judge answers")
            (is (not-any? #(re-find #"^(error:|rejected:)" (str (:content %)))
                          (mapcat :replies (store/read-llm (:dir run)))))
            (is (= world (w/replay (store/read-events (:dir run))))))
          (finally (e/stop-run run)))))))

(deftest household-cast-options
  ;; Character options and permissions use fixed test content, not the live cast.
  (doseq [opts [{} {:leave-out ["nellie"]}]]
    (let [run (e/start-run :household
                           (merge {:llm :mock :offline? true :test? true :leave-out []
                                   :run-id (str (gensym "household-defaults-"))} opts))]
      (try
        (let [world (e/world run)]
          (is (= (empty? (:leave-out opts)) (some? (w/agent world "nellie"))))
          (doseq [agent (w/active-agents world) :when (not= :gm (:role agent))]
            (is (= :bedroom (:kind (space/location world (get-in world [:state :bedrooms (:id agent)]))))
                (:id agent))
            (is (contains? (views/observe world (:id agent)) :household) (:id agent))
            (is (= #{:buy :commission}
                   (set (keep #(when (#{:buy :commission} (:name %)) (:name %))
                              (a/for-role (:actions run) (:role agent)))))
                (:id agent)))
          (is (= world (w/replay (store/read-events (:dir run))))))
        (finally (e/stop-run run)))))
  (is (empty? (ruleset-init/problems (:world-file (ruleset-init/init {:world-file "test/fixtures/household.edn"}))))))

(deftest household-containers
  ;; Exact contents and choreography belong to a frozen test-owned world.
  (let [run (e/start-run :household-containers {:llm :mock :offline? true :test? true
                                       :run-id (str (gensym "household-containers-"))})
        in (fn [world id] (:in (items/item world id)))]
    (try
      (let [world (e/world run)]
        (testing "the household containers and what's in them"
          (is (= {"china-cabinet" :open "sideboard" :closed "kitchen-dresser" :open "sugar-jar" :open}
                 (into {} (map (juxt :id :container)) (items/items-where world :container))))
          (is (= ["meissen-harlequin" "meissen-pug" "meissen-shepherdess"] (map :id (items/contents world "china-cabinet"))))
          (is (= ["canteen-of-cutlery" "silver-candlesticks" "table-linen"] (map :id (items/contents world "sideboard"))))
          (is (= ["blacking-brushes" "kettle" "saucepans"] (map :id (items/contents world "kitchen-dresser"))))
          (is (= "kitchen" (:place (items/item world "sugar-jar"))))
          (is (nil? (:aspects (items/item world "sugar-jar"))) "its contents say it's empty; no aspect does")
          (is (empty? (items/contents world "sugar-jar")))))
      (e/auto! run 12)
      (is (= :idle (e/wait-idle run 120000)))
      (let [world (e/world run)
            replies (mapcat :replies (store/read-llm (:dir run)))]
        (testing "the morning has no forfeits or bad replies"
          (is (empty? (filter #(= :action/forfeited (:type %)) (e/events run))))
          (is (not-any? #(re-find #"^(error:|rejected:)" (:content % "")) replies)))
        (testing "the countess opened the sideboard and found the candlesticks"
          (is (some #(re-find #"\"id\":\"silver-candlesticks\"" (:content % "")) replies)))
        (testing "Nellie put the candlesticks back and the brushes away"
          (is (= "sideboard" (in world "silver-candlesticks")))
          (is (= "kitchen-dresser" (in world "blacking-brushes")))
          (is (= [:item/taken :item/put-in :item/taken :item/put-in]
                 (map :type (filter #(and (= "nellie" (:actor %)) (#{:item/taken :item/put-in} (:type %)))
                                    (e/events run))))))
        (is (= world (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))

(deftest household-store-demonstration
  ;; Purchase choreography uses the test household; bundled content only gets smoke checks.
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true
                                    :run-id (str (gensym "household-store-day-"))})]
    (try
      (let [world (e/world run)
            clerks (filter #(= :shopkeeper (:role %)) (w/active-agents world))]
        (is (seq clerks))
        (doseq [clerk clerks]
          (is (contains? (:services (space/location world (:location clerk))) :general-store))))
      (e/auto! run 47)
      (is (= :idle (e/wait-idle run 120000)))
      (let [world (e/world run) events (e/events run)
            bought (filter #(= :shop/bought (:type %)) events)
            quoted (into {} (for [e events :when (= :shop/goods-quoted (:type e))]
                              [(get-in e [:data :id]) (:data e)]))]
        (is (= 47 (:round world)))
        (is (seq bought))
        (doseq [purchase bought
                :let [offer (get quoted (get-in purchase [:data :quote-id]))]]
          (is (= (:actor purchase) (:buyer offer)))
          (is (= (get-in purchase [:data :price]) (:price offer))))
        (is (not-any? #(#{:action/forfeited :adjudication/failed} (:type %)) events))
        (is (not-any? #(re-find #"^(error:|rejected:)" (:content % ""))
                      (mapcat :replies (store/read-llm (:dir run)))))
        (is (= world (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))

(deftest every-action-becomes-a-tool
  ;; The mock GM never builds its tools, so a bad schema (e.g. an empty
  ;; :enum) would otherwise only show up in a real run.
  (doseq [k bundled]
    (testing (name k)
      (let [run (e/start-run k {:llm :mock :offline? true :test? true
                                :run-id (str (gensym (str "tools-" (name k) "-")))})]
        (doseq [action (:actions run)]
          (is (map? (try (a/->tool action (e/world run)) (catch Exception ex (ex-message ex))))
              (str (name (:name action)) " should become a tool")))
        (e/stop-run run)))))

(deftest claudeworth-judged-mock-day-stays-quiet
  (let [run (e/start-run :claudeworth {:llm :mock :offline? true :test? true
                                      :run-id (str (gensym "claudeworth-activities-"))})]
    (try
      (let [world (e/world run)
            stores (items/items-where world #(and (:container %) (get-in % [:aspects :stock])))
            sleep (first (filter #(= :sleep (:name %)) (:actions run)))]
        (testing "every resident has a reachable sleeping place, including makeshift bedrooms"
          (doseq [agent (w/active-agents world) :when (not= :gm (:role agent))
                  :let [id (:id agent)
                        bed (get-in world [:state :bedrooms id])
                        at-bed (w/apply-event world {:type :agent/placed :data {:id id :to bed}})]]
            (is (= :bedroom (:kind (space/location world bed))) id)
            (is (contains? (space/area world (space/location-of world id)) bed) id)
            (is (nil? (a/check sleep at-bed id {:until "09:00"})) id)))
        (is (seq stores))
        (is (= {:at "02:00" :idle-hours 4 :max-per-call 8}
               (get-in run [:scenario :items :steward])))
        (is (every? #(items/in-scope? world (:place %) (:id %)) stores))
        (is (not-any? :serves (items/all world)) "no bundled world uses :serves"))
      (e/auto! run 48)
      (is (= :idle (e/wait-idle run 120000)))
      (let [world (e/world run)
            events (e/events run)
            calls (store/read-llm (:dir run))
            begun (into {} (for [event events :when (= :item/work-begun (:type event))]
                             [(get-in event [:data :id]) (:data event)]))
            pastimes (filter #(and (= :item/work-done (:type %))
                                   (empty? (:items (begun (get-in % [:data :job]))))) events)]
        (is (= 48 (:round world)))
        (testing "goods left at the shop are sent up by the shopkeeper and arrive at the meeting place"
          (let [sent (filter #(= :deliveries/sent-up (:type %)) events)
                ids (set (map :id (mapcat (comp :orders :data) sent)))]
            (is (seq sent))
            (is (some #(= "leave" (get-in % [:data :hand-over])) (filter #(= :shop/bought (:type %)) events)))
            (is (every? #(contains? (:items-gone world) %) (mapcat #(map :item-id (get-in % [:data :orders])) sent)))
            (is (every? (set (mapcat (comp :orders :data) (filter #(= :deliveries/arrived (:type %)) events))) ids))
            (is (every? (set (keep :order-id (items/items-where world #(= (space/meeting-place world) (:place %))))) ids)
                "and lies at the meeting place")))
        (is (seq pastimes))
        (is (every? #(every? empty? ((juxt :changes :gone :made) (:data %))) pastimes))
        (is (not-any? #(#{:action/forfeited :item/judge-failed :items/steward-failed :adjudication/failed} (:type %)) events))
        (is (not-any? #(re-find #"^(error:|rejected:)" (:content % "")) (mapcat :replies calls)))
        (is (= world (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))


(deftest claudeworth-evening-mock-day-crosses-steward-time
  (let [run (e/start-run :claudeworth {:llm :mock :offline? true :test? true
                                      :start "1904-10-15T20:00"
                                      :run-id (str (gensym "claudeworth-steward-night-"))})]
    (try
      (e/auto! run 48)
      (is (= :idle (e/wait-idle run 120000)))
      (let [world (e/world run)
            events (e/events run)
            markers (filter #(= :items/steward-ran (:type %)) events)]
        (is (= 48 (:round world)))
        (is (= [[13 "1904-10-16"]] (map (juxt :round #(get-in % [:data :day])) markers)))
        (is (not-any? #(#{:action/forfeited :item/judge-failed :items/steward-failed :adjudication/failed} (:type %)) events))
        (is (not-any? #(re-find #"^(error:|rejected:)" (:content % ""))
                      (mapcat :replies (store/read-llm (:dir run)))))
        (is (= world (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))
