(ns manor.steward-test
  "The nightly steward: selection, narrow requests, checked effects and replay."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.engine :as e]
            [manor.test-support :as support]
            [manor.engine.work :as work]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.io.worldfile :as wf]
            [manor.mechanics.items :as items]
            [manor.mechanics.items.steward :as item-steward]
            [manor.mechanics.items.work :as item-work]
            [manor.narrate :as n]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def config {:at "02:00" :idle-hours 6 :max-per-call 8})

(def supplies
  [{:id "pantry" :name "Pantry shelves" :desc "Stout shelves." :place "hall" :fixed? true :container :open
    :aspects {:stock "food and utensils"}}
   {:id "loaf-sugar" :name "Loaf sugar" :desc "A loaf of sugar." :place "hall" :consumable? true}
   {:id "tin" :name "Dripping tin" :desc "A tin." :place "hall" :drawn-from "pantry"}
   {:id "carried" :name "Carried bun" :desc "A bun." :custodian "ben" :consumable? true}
   {:id "closed" :name "Closed cupboard" :desc "A shut cupboard." :place "hall" :container :closed :fixed? true}
   {:id "hidden" :name "Hidden bun" :desc "A bun." :in "closed" :consumable? true}
   {:id "fixed" :name "Fixed food" :desc "Fixed." :place "hall" :fixed? true :consumable? true}
   {:id "open" :name "Open shelf" :desc "A shelf." :place "hall" :fixed? true :container :open}
   {:id "visible" :name "Visible bun" :desc "A bun." :in "open" :consumable? true}
   {:id "bedroom-food" :name "Bedroom food" :desc "A bun." :place "bedroom" :consumable? true}])

(defn- start [& [opts]]
  (e/start-run :hamlet (merge {:llm :mock :test? true :start "1904-10-15T20:00"
                               :run-id (str (gensym "steward-"))} opts)))

(defn- at-round! [run round]
  (e/emit! run [{:type :round/started :data {:round round} :visible-to :all}]))

(defn- say [args]
  {:tool-calls [{:id "s1" :name "steward" :arguments (json/write-value-as-string args)}]})

(deftest steward-selection-and-schedule
  (let [run (start)]
    (try
      (e/emit! run (items/init-events supplies))
      (at-round! run 13) ; exactly six hours later, 02:00
      (e/emit! run (items/init-events [{:id "fresh" :name "Fresh bun" :desc "A bun." :place "hall" :consumable? true}
                                       {:id "fresh-in" :name "Fresh roll" :desc "A roll." :in "closed" :consumable? true}
                                       {:id "fresh-open" :name "Fresh scone" :desc "A scone." :in "open" :consumable? true}]))
      (let [world (e/world run)
            selected (item-steward/steward-candidates world config)]
        (is (= {"bedroom" ["bedroom-food"] "hall" ["hidden" "loaf-sugar" "tin" "visible"]}
               (update-vals selected #(mapv :id %)))
            "old things loose and inside open and closed containers are candidates; recent ones and carried ones aren't")
        (is (= ["hidden"] (map :id (get (item-steward/steward-candidates world (assoc config :max-per-call 1)) "hall"))))
        (is (= "1904-10-16" (item-steward/steward-day world config)))
        (is (nil? (item-steward/steward-day (assoc world :round 1) config)) "skip the first day's already-past 02:00")
        (is (nil? (item-steward/steward-day world nil)))
        (is (= "1904-10-16" (item-steward/steward-day (assoc world :round 14) config)) "first round after at is also due")
        (is (= "1904-10-16" (item-steward/steward-day (assoc world :round 1 :clock {:start "1904-10-16T02:00" :minutes-per-round 30}) config)))
        (is (nil? (item-steward/steward-day (w/apply-event world {:type :items/steward-ran :data {:day "1904-10-16"}}) config))))
      (testing "taking, putting down, or finishing work protects handled things"
        (e/emit! run [{:type :item/taken :actor "ben" :data {:item "tin"}}])
        (e/emit! run [{:type :item/put-down :actor "ben" :data {:item "tin" :place "hall"}}])
        (e/emit! run [{:type :item/work-begun :actor "ben"
                       :data {:id "job-test" :actor "ben" :place "hall" :items ["loaf-sugar"]
                              :doing "dusting" :started 13 :due 14}}])
        (e/emit! run [(item-work/work-done (e/world run) (items/job (e/world run) "job-test") {:minutes 30} nil)])
        (is (= ["hidden" "visible"] (map :id (get (item-steward/steward-candidates (e/world run) config) "hall"))))
        (is (= 13 (:touched (items/item (e/world run) "loaf-sugar")))))
      (is (= (e/world run) (w/replay (e/events run))))
      (finally (e/stop-run run)))))

(defn- scene-of
  "The JSON scene of a steward request's user message."
  [request]
  (let [user (get-in request [:messages 1 :content])]
    (json/read-value (subs user (+ (str/index-of user "```json") 7) (str/last-index-of user "```"))
                     json/keyword-keys-object-mapper)))

(deftest steward-checks-and-mock
  (let [run (start)]
    (try
      (e/emit! run (items/init-events supplies))
      (at-round! run 13)
      (e/emit! run (items/init-events [{:id "fresh-in" :name "Fresh roll" :desc "A roll." :in "open" :consumable? true}]))
      (let [world (e/world run)
            candidates (get (item-steward/steward-candidates world config) "hall")
            check #(item-steward/stewardship (say (assoc % :summary "Tidied.")) world "hall" candidates)]
        (is (= ["hidden" "loaf-sugar" "tin" "visible"] (map :id candidates)))
        (testing "each candidate may be absorbed, used up, changed, or left; only containers' stock and lacking change besides"
          (doseq [args [{:absorbed [{:thing "clock" :into "pantry"}] :changes [{:thing "pantry" :aspect "stock" :value "food"}]}
                        {:absorbed [{:thing "tin" :into "closed"}]}
                        {:absorbed [{:thing "tin" :into "pantry"}]}
                        {:absorbed [{:thing "tin" :into "pantry"}] :changes [{:thing "pantry" :aspect "stock" :value ""}]}
                        {:gone [{:thing "fixed" :fate "thrown out"}]}
                        {:changes [{:thing "pantry" :aspect "state" :value "dusty"}]}
                        {:changes [{:thing "fresh-in" :aspect "state" :value "stale"}]}
                        {:changes [{:thing "hall" :aspect "cleanliness" :value "clean"}]}]]
            (is (:error (check args)) (pr-str args)))
          (is (str/starts-with? (:error (check {:absorbed [{:thing "tin" :into "pantry"}]}))
                                "absorbing into the Pantry shelves (pantry) changes what it holds")
              "the steward gives the stock of a container it absorbs into (C9)")
          (is (str/starts-with? (:error (check {:absorbed [{:thing "tin" :into "closed"}]}))
                                "absorbing into the Closed cupboard (closed) changes what it holds")
              "and of one with no stock yet")
          (is (= "of the Pantry shelves (pantry) you may change only its stock and lacking; not state"
                 (:error (check {:changes [{:thing "pantry" :aspect "state" :value "dusty"}]}))))
          (is (str/starts-with? (:error (check {:changes [{:thing "hall" :aspect "cleanliness" :value "clean"}]}))
                                "you may change only these things: hidden, loaf-sugar, tin, visible; and the stock or lacking of these containers: closed, open, pantry; not hall")))
        (testing "a thing shown for context can't be absorbed, used up or changed"
          (doseq [args [{:absorbed [{:thing "fresh-in" :into "open"}] :changes [{:thing "open" :aspect "stock" :value "rolls"}]}
                        {:gone [{:thing "fresh-in" :fate "eaten"}]}]]
            (is (str/starts-with? (:error (check args))
                                  "fresh-in isn't marked candidate: it is shown only for context, and stays as it is; you may use up or absorb only these: hidden, loaf-sugar, tin, visible; not fresh-in")
                (pr-str args))))
        (testing "an old thing in a closed cupboard folded into it, starting its stock; a loose one put away on the shelves"
          (let [verdict (:verdict (check {:absorbed [{:thing "hidden" :into "closed"} {:thing "tin" :into "pantry"}]
                                          :changes [{:thing "closed" :aspect "stock" :value "a few buns"}
                                                    {:thing "pantry" :aspect "stock" :value "food and utensils"}]}))
                after (w/apply-event world (item-steward/stewarded world "hall" verdict))]
            (is (= [{:item "closed" :aspect :stock :from nil :to "a few buns"}] (:changes verdict)))
            (is (nil? (items/item after "hidden")))
            (is (= "put away in the Closed cupboard" (get-in after [:items-gone "hidden" :fate])))
            (is (= "a few buns" (get-in (items/item after "closed") [:aspects :stock])))
            (is (nil? (items/item after "tin")))))
        (testing "lacking on another container here"
          (is (= [{:item "pantry" :aspect :lacking :from nil :to "salt"} {:item "open" :aspect :stock :from nil :to "a bun"}]
                 (:changes (:verdict (check {:absorbed [{:thing "visible" :into "open"}]
                                             :changes [{:thing "pantry" :aspect "lacking" :value "salt"}
                                                       {:thing "open" :aspect "stock" :value "a bun"}]}))))))
        (testing "used up, changed and absorbed together"
          (let [verdict (:verdict (check {:gone [{:thing "tin" :fate "worn out and discarded"}]
                                          :absorbed [{:thing "loaf-sugar" :into "pantry"}]
                                          :changes [{:thing "visible" :aspect "state" :value "stale"}
                                                    {:thing "pantry" :aspect "stock" :value "food and utensils"}]
                                          :made [{:name "Impossible invention"}]}))
                event (item-steward/stewarded world "hall" verdict)
                after (w/apply-event world event)]
            (is (= :gm (:visible-to event)))
            (is (not (contains? (:data event) :made)))
            (is (= "worn out and discarded" (get-in after [:items-gone "tin" :fate])))
            (is (= "put away in the Pantry shelves" (get-in after [:items-gone "loaf-sugar" :fate])))
            (is (= "stale" (get-in (items/item after "visible") [:aspects :state])))
            (is (= [{:item "visible" :aspect :state :from nil :to "stale"}] (:changes verdict))
                "the pantry's stock, given unchanged, isn't a change")
            (is (some? (items/item after "hidden")))))
        (testing "mock absorbs things in containers into them and loose ones into the container with stock"
          (let [mock (item-steward/mock-steward {:world world :place "hall" :candidates candidates})]
            (is (= [{:thing "hidden" :into "closed"} {:thing "loaf-sugar" :into "pantry"}
                    {:thing "tin" :into "pantry"} {:thing "visible" :into "open"}]
                   (get-in mock [:args :absorbed])))
            (is (= #{["closed" "hidden bun"] ["pantry" "food and utensils"] ["open" "visible bun"]}
                   (set (map (juxt :thing :value) (get-in mock [:args :changes])))))
            (is (nil? (:error (check (:args mock))))))
          (is (empty? (get-in (item-steward/mock-steward {:world world :place "bedroom" :candidates [(items/item world "bedroom-food")]}) [:args :absorbed]))))
        (testing "the request shows every container here with all it holds, the candidates marked; nothing carried or private"
          (let [request (item-steward/steward-request world "hall" candidates)
                scene (scene-of request)
                by-id (into {} (map (juxt :id identity)) (concat (:containers scene) (:loose scene)))
                tool (get-in request [:tools 0 :function :parameters :properties])]
            (is (not (contains? tool :made)))
            (is (= ["closed" "hidden" "open" "fresh-in" "visible" "pantry"] (map :id (:containers scene)))
                "containers by name, each followed by what it holds, open or closed")
            (is (= ["loaf-sugar" "tin"] (map :id (:loose scene))) "loose things: only candidates")
            (is (= #{"hidden" "visible" "loaf-sugar" "tin"} (set (keep #(when (:candidate %) (:id %)) (vals by-id)))))
            (is (= {:id "hidden" :name "Hidden bun" :desc "A bun." :in "closed" :consumable true :candidate true} (by-id "hidden")))
            (is (= {:id "fresh-in" :name "Fresh roll" :desc "A roll." :in "open" :consumable true} (by-id "fresh-in")))
            (is (= "food and utensils" (get-in (by-id "pantry") [:aspects :stock])))
            (is (true? (:closed (by-id "closed"))))
            (is (not (contains? by-id "carried")))
            (is (not (contains? by-id "bedroom-food")))))
        (testing "with no candidates it sees no things"
          (let [scene (scene-of (item-steward/steward-request world "hall" []))]
            (is (= [[] []] [(:containers scene) (:loose scene)])))))
      (finally (e/stop-run run)))))

(deftest steward-sees-waiting-goods
  (let [run (start)]
    (try
      (e/emit! run (items/init-events
                    (into supplies
                          [{:id "goose" :name "Goose" :desc "A goose." :place "hall" :consumable? true
                            :waiting {:for "ben" :keeper "ada" :at "hall" :since 1}}
                           {:id "fowl" :name "Fowl" :desc "A fowl." :place "hall" :consumable? true
                            :waiting {:for "ben" :keeper "ada" :at "porch" :since 1}}])))
      (at-round! run 13)
      (let [world (e/world run)
            candidates (get (item-steward/steward-candidates world config) "hall")
            request (item-steward/steward-request world "hall" candidates)
            scene (scene-of request)
            by-id (into {} (map (juxt :id identity)) (concat (:containers scene) (:loose scene)))]
        (testing "waiting goods stay candidates, marked with whom for and since when"
          (is (:candidate (by-id "goose")))
          (is (= "for Ben since Sat 20:00" (:waiting (by-id "goose")))))
        (testing "they may be cleared away, but never folded into stock"
          (let [check #(item-steward/stewardship (say (assoc % :summary "Tidied.")) world "hall" candidates)]
            (is (:verdict (check {:gone [{:thing "goose" :fate "gone off, thrown out"}]})))
            (is (str/starts-with? (:error (check {:absorbed [{:thing "goose" :into "pantry"}]
                                                  :changes [{:thing "pantry" :aspect "stock" :value "food and a goose"}]}))
                                  "the Goose (goose) must stay a separate thing, so it can't be folded into stock"))))
        (testing "only while shown as waiting, and never on other candidates"
          (is (:candidate (by-id "fowl")))
          (is (not-any? :waiting (vals (dissoc by-id "goose")))))
        (testing "the instructions say to leave them unless plainly forgotten"
          (is (str/includes? (get-in request [:messages 0 :content]) "`waiting`"))))
      (finally (e/stop-run run)))))

(deftest steward-runs-once-per-night-and-replays
  (let [run (start)]
    (try
      (e/emit! run (items/init-events supplies))
      (let [run (assoc-in run [:scenario :items :steward] config)]
        (at-round! run 1)
        (work/run-steward! run)
        (is (not-any? #(= :items/steward-ran (:type %)) (e/events run)))
        (at-round! run 13)
        (work/run-steward! run)
        (work/run-steward! run)
        (at-round! run 14)
        (work/run-steward! run)
        (let [world (e/world run)
              markers (filter #(= :items/steward-ran (:type %)) (e/events run))
              events (filter #(= :items/stewarded (:type %)) (e/events run))
              calls (filter #(= "steward" (:agent %)) (store/read-llm (:dir run)))]
          (is (= ["1904-10-16"] (map #(get-in % [:data :day]) markers)))
          (is (= ["bedroom" "hall"] (map #(get-in % [:data :place]) events)))
          (is (= 2 (count calls)))
          (is (= 2 (count (filter #(and (= :llm/usage (:type %)) (= "steward" (:actor %))) (e/events run)))))
          (is (nil? (items/item world "loaf-sugar")))
          (is (nil? (items/item world "hidden")) "an old bun in the closed cupboard is folded into it")
          (is (= "hidden bun" (get-in (items/item world "closed") [:aspects :stock])))
          (is (some? (items/item world "bedroom-food")) "with no container in the bedroom it stays")
          (is (= world (w/replay (store/read-events (:dir run))))))
        (at-round! run 61) ; next 02:00
        (work/run-steward! run)
        (is (= 2 (count (filter #(= :items/steward-ran (:type %)) (e/events run))))))
      (finally (e/stop-run run)))))

(deftest steward-container-safety
  (let [run (start)]
    (try
      (e/emit! run (items/init-events (into supplies
                                            [{:id "bag" :name "Bag" :desc "A bag." :place "hall" :consumable? true :container :closed}
                                             {:id "bag-bun" :name "Secret bun" :desc "A bun." :in "bag" :consumable? true}])))
      (at-round! run 13)
      (testing "a container whose contents are all old candidates goes with them"
        (let [world (e/world run)
              candidates (get (item-steward/steward-candidates world config) "hall")
              mock (item-steward/mock-steward {:world world :place "hall" :candidates candidates})
              check #(item-steward/stewardship (say (assoc % :summary "Tidied.")) world "hall" candidates)]
          (is (every? (set (map :id candidates)) ["bag" "bag-bun"]))
          (is (= #{{:thing "bag" :into "pantry"} {:thing "bag-bun" :into "pantry"}}
                 (set (filter #(#{"bag" "bag-bun"} (:thing %)) (get-in mock [:args :absorbed])))))
          (is (nil? (:error (check (:args mock)))))
          (is (str/starts-with? (:error (check {:absorbed [{:thing "bag" :into "pantry"}]
                                                :changes [{:thing "pantry" :aspect "stock" :value "food"}]}))
                                "the Bag (bag) still holds bag-bun; absorb those too"))))
      (testing "one that also holds a recent thing stays, with it"
        (e/emit! run (items/init-events [{:id "bag-roll" :name "Fresh roll" :desc "A roll." :in "bag" :consumable? true}]))
        (let [world (e/world run)
              candidates (get (item-steward/steward-candidates world config) "hall")
              mock (item-steward/mock-steward {:world world :place "hall" :candidates candidates})
              check #(item-steward/stewardship (say (assoc % :summary "Tidied.")) world "hall" candidates)]
          (is (not-any? #(= "bag-roll" (:id %)) candidates))
          (is (not-any? #(= "bag" (:thing %)) (get-in mock [:args :absorbed])))
          (is (some #(= {:thing "bag-bun" :into "bag"} %) (get-in mock [:args :absorbed])))
          (is (nil? (:error (check (:args mock)))))
          (is (:error (check {:absorbed [{:thing "bag" :into "pantry"} {:thing "bag-bun" :into "pantry"}]
                              :changes [{:thing "pantry" :aspect "stock" :value "food"}]})))
          (is (:error (check {:gone [{:thing "bag" :fate "thrown out"} {:thing "bag-bun" :fate "thrown out"}]})))))
      (finally (e/stop-run run)))))

(deftest steward-retries-and-counts-cost
  (let [attempts (atom 0)
        mock (llm/mock (fn [_]
                         (if (= 1 (swap! attempts inc))
                           {:tool :steward :args {:gone [{:thing "fixed" :fate "thrown out"}] :summary "Invalid."}}
                           {:tool :steward :args {:gone [{:thing "loaf-sugar" :fate "eaten by the staff"}]
                                                  :summary "The sugar was eaten."}})))
        run (start {:llm-impl (reify llm/LLM
                                (complete [_ request]
                                  (assoc-in (llm/complete mock request) [:usage :cost] 0.01)))})]
    (try
      (e/emit! run (items/init-events (remove #(= "bedroom-food" (:id %)) supplies)))
      (is (= "pantry" (:drawn-from (first (filter #(= "tin" (:id %))
                                                  (:items (wf/read-file (str (io/file (:dir run) "map.edn")))))))))
      (at-round! run 13)
      (work/run-steward! (assoc-in run [:scenario :items :steward] config))
      (is (= 2 @attempts))
      (is (= 0.02 (w/total-cost (e/world run))))
      (is (= "eaten by the staff" (get-in (e/world run) [:items-gone "loaf-sugar" :fate])))
      (is (= 2 (count (filter #(= "steward" (:agent %)) (store/read-llm (:dir run))))))
      (is (not-any? #(= :items/steward-failed (:type %)) (e/events run)))
      (is (not-any? #(= "loaf-sugar" (:id %)) (:items (wf/read-file (str (io/file (:dir run) "map.edn"))))))
      (is (= (e/world run) (w/replay (store/read-events (:dir run)))))
      (finally (e/stop-run run)))))
