(ns manor.tidy-test
  "Dirty marks and the tidy judge (manor.judging.tidy,
  docs/containers-as-stores-design.md section 5), in a variant of the
  hamlet world with pantry shelves, a meat safe and a closed cupboard in
  the hall."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.judges :as judges]
            [manor.engine.work :as work]
            [jsonista.core :as json]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.core.worldfile :as wf]
            [manor.features.deliveries]
            [manor.core.items :as items]
            [manor.judging.tidy :as tidy]
            [manor.recent :as recent]
            [manor.test-support :as support]
            [manor.world :as w]))

;; All runs here use {:test? true}, so they live under test-runs/.
(use-fixtures :once support/with-runs)

(def larder
  "In the hall: pantry shelves with stock and a lacking, an empty meat
  safe, and a closed cupboard holding a candle. Ben carries a joint and a
  letter; a packet of salt lies on the floor."
  [{:id "shelves" :name "Pantry shelves" :place "hall" :fixed? true :container :open :desc "Deal shelves."
    :aspects {:stock "flour, rice and jam" :lacking "meat; salt"}}
   {:id "safe" :name "Meat safe" :place "hall" :fixed? true :container :closed :desc "A gauze-fronted safe."}
   {:id "cupboard" :name "Cupboard" :place "hall" :fixed? true :container :closed :desc "A painted cupboard."}
   {:id "candle" :name "Candle" :in "cupboard" :consumable? true :desc "A tallow candle."}
   {:id "joint" :name "Stewing meat" :custodian "Ben" :consumable? true :desc "A pound of stewing beef."}
   {:id "letter" :name "Letter" :custodian "Ben" :desc "A letter to the vicar."}
   {:id "salt" :name "Salt" :place "hall" :consumable? true :desc "A packet of salt."}])

(def world-file
  (update (wf/read-file "test/fixtures/hamlet.edn") :items into larder))

(defn- file-of [wf]
  (let [file-name (str (gensym "tidy-") ".edn")]
    (store/write-text! store/test-runs-root file-name (wf/->edn-string wf))
    (str (io/file store/test-runs-root file-name))))

(defn- start [& [opts]]
  (e/start-run :hamlet (merge {:llm :mock :test? true :run-id (str (gensym "tidy-"))
                               :world-file (file-of world-file)}
                              opts)))

(defn- action [run n] (first (filter #(= n (:name %)) (:actions run))))

(defn- act!
  "Check and emit an action for `actor` on the run's live world."
  [run actor n args]
  (let [act (action run n)]
    (is (nil? (a/check act (e/world run) actor args)) (str n " " args))
    (e/emit! run (a/effect-events act (e/world run) actor args))))

;; ---------------------------------------------------------------------------
;; Marks

(defn- clear!
  "Clear every mark, as a skipped tidy does."
  [run]
  (e/emit! run [{:type :items/tidied :visible-to :system
                 :data {:place "hall" :clears (vec (items/dirty (e/world run))) :skipped? true}}])
  (is (empty? (items/dirty (e/world run)))))

(deftest marks
  (let [run (start)]
    (try
      (testing "starting items in containers mark nothing"
        (is (empty? (items/dirty (e/world run))))
        (is (not (contains? (e/world run) :items-dirty))))
      (testing "put-in marks the container it goes into"
        (act! run "ben" :put-in {:item "joint" :container "safe"})
        (is (= ["safe"] (items/dirty (e/world run)))))
      (testing "put-in from one container to another marks both"
        (act! run "ben" :put-in {:item "candle" :container "shelves"})
        (is (= ["cupboard" "safe" "shelves"] (items/dirty (e/world run)))))
      (testing "take, give and put-down out of a container mark it"
        (clear! run)
        (act! run "ben" :take {:item "joint"})
        (is (= ["safe"] (items/dirty (e/world run))) "take")
        (act! run "ben" :put-in {:item "joint" :container "safe"})
        (clear! run)
        (e/emit! run [{:type :item/given :data {:item "joint" :to "ada"}}])
        (is (= ["safe"] (items/dirty (e/world run))) "give (out of a carried container, in play)")
        (act! run "ada" :put-in {:item "joint" :container "safe"})
        (clear! run)
        (e/emit! run [{:type :item/put-down :data {:item "joint" :place "hall"}}])
        (is (= ["safe"] (items/dirty (e/world run))) "put-down"))
      (testing "a thing added into a container during play marks it; one added loose doesn't"
        (clear! run)
        (e/emit! run [(items/added (e/world run) {:name "Bun" :desc "A bun." :in "cupboard"} :operator)
                      (items/added (e/world run) {:name "Stone" :desc "A stone." :place "hall"} :operator)])
        (is (= ["cupboard"] (items/dirty (e/world run)))))
      (testing "judge-made changes don't mark"
        (clear! run)
        (e/emit! run [{:type :items/stewarded :visible-to :operator
                       :data {:place "hall" :summary "x" :changes [{:item "shelves" :aspect :stock :from "flour, rice and jam" :to "flour"}]
                              :absorbed [{:item "candle" :name "Candle" :into "shelves"}]}}])
        (is (empty? (items/dirty (e/world run)))))
      (testing "a container that is gone loses its mark"
        (act! run "ada" :put-in {:item "joint" :container "cupboard"})
        (is (= ["cupboard"] (items/dirty (e/world run))))
        (e/emit! run [{:type :items/stewarded :visible-to :operator
                       :data {:place "hall" :summary "x" :gone [{:item "cupboard" :name "Cupboard" :fate "burnt"}
                                                                  {:item "joint" :name "Joint" :fate "eaten"}
                                                                  {:item "bun" :name "Bun" :fate "eaten"}]}}])
        (is (empty? (items/dirty (e/world run))))
        (is (not (contains? (e/world run) :items-dirty)) "no marks left, no key"))
      (testing "marks survive replay"
        (e/emit! run [{:type :item/put-in :data {:item "letter" :into "safe"}}])
        (is (= ["safe"] (items/dirty (e/world run))))
        (is (= (e/world run) (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))

(deftest goods-sent-up-from-a-shop-container-mark-it
  (let [world (-> (w/new-world)
                  (assoc-in [:items "counter-box"] {:id "counter-box" :name "Box" :place "shop" :container :open :desc "x"})
                  (assoc-in [:items "tea"] {:id "tea" :name "Tea" :in "counter-box" :desc "x"}))
        after (w/apply-event world {:type :deliveries/sent-up
                                    :data {:orders [{:id "order-tea" :item-id "tea" :location "shop"}]}})]
    (is (= ["counter-box"] (items/dirty after)))
    (is (nil? (items/item after "tea")))))

;; ---------------------------------------------------------------------------
;; The tidy judge

(defn- tidy-calls [run] (filter #(= "tidy" (:agent %)) (store/read-llm (:dir run))))

(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))

(defn- request-json
  "The JSON of a tidy request's user message."
  [request]
  (json/read-value (second (re-find #"(?s)```json\n(.*)\n```" (get-in request [:messages 1 :content])))
                   json/keyword-keys-object-mapper))

(defn- answer
  "A tidy response with `args`, checked for the hall's dirty `dirty`."
  [world dirty args]
  (tidy/tidy-check world "hall" dirty {:tool-calls [{:id "t" :name "tidy"
                                                     :arguments (json/write-value-as-string (merge {:summary "Tidied."} args))}]}))

(deftest the-larder-case
  (let [run (start)]
    (try
      (e/step! run)
      (is (= :idle (e/wait-idle run 30000)))
      (act! run "ben" :put-in {:item "joint" :container "safe"})
      (e/step! run)
      (is (= :idle (e/wait-idle run 30000)))
      (let [world (e/world run)
            [tidied] (of-type run :items/tidied)
            [call] (tidy-calls run)]
        (testing "one call, for the hall"
          (is (= 1 (count (tidy-calls run))))
          (is (= "hall" (get-in tidied [:data :place]))))
        (testing "the joint was folded into the safe's stock, and \"meat\" is no longer lacking on the shelves beside it"
          (is (nil? (items/item world "joint")))
          (is (= "stewing meat" (get-in (items/item world "safe") [:aspects :stock])))
          (is (= "salt" (get-in (items/item world "shelves") [:aspects :lacking])))
          (is (= "put away in the Meat safe" (get-in world [:items-gone "joint" :fate]))))
        (testing "the marks are cleared, and the event is seen by nobody"
          (is (empty? (items/dirty world)))
          (is (= :operator (:visible-to tidied)))
          (is (= ["safe"] (get-in tidied [:data :clears])))
          (doseq [id ["ada" "ben"]]
            (is (not-any? #(= :items/tidied (:type %)) (recent/visible-events (e/events run) id 1000)) id)))
        (testing "the request: the containers here with the dirty one marked, closed ones' contents, no people"
          (let [scene (request-json call)
                by-id (into {} (map (juxt :id identity)) (:containers scene))]
            (is (= "hall" (get-in scene [:place :id])))
            (is (true? (get-in by-id ["safe" :dirty])))
            (is (nil? (get-in by-id ["shelves" :dirty])))
            (is (= "cupboard" (get-in by-id ["candle" :in])) "inside a closed container")
            (is (= "safe" (get-in by-id ["joint" :in])))
            (is (not (contains? scene :people)))
            (is (some #(str/includes? % "puts the stewing meat in the meat safe") (:recent scene)))))
        (testing "replay"
          (is (= world (w/replay (store/read-events (:dir run)))))))
      (finally (e/stop-run run)))))

(deftest skipped-without-a-call
  (let [run (start)]
    (try
      (testing "a letter put in the empty cupboard: nothing to absorb, no stock or lacking there"
        (e/emit! run [{:type :items/stewarded :visible-to :operator
                       :data {:place "hall" :summary "x" :changes [{:item "shelves" :aspect :stock :from "flour, rice and jam" :to nil}
                                                                    {:item "shelves" :aspect :lacking :from "meat; salt" :to nil}]}}])
        (act! run "ben" :put-in {:item "letter" :container "safe"})
        (is (tidy/skip? (e/world run) "hall" ["safe"]))
        (e/step! run)
        (is (= :idle (e/wait-idle run 30000)))
        (is (empty? (tidy-calls run)))
        (is (empty? (items/dirty (e/world run))))
        (is (= {:place "hall" :clears ["safe"] :skipped? true} (:data (first (of-type run :items/tidied)))))
        (is (= :system (:visible-to (first (of-type run :items/tidied))))))
      (testing "but not when a container here has stock or lacking, or something absorbable is put in"
        (let [world (e/world run)]
          (is (not (tidy/skip? (assoc-in world [:items "shelves" :aspects :lacking] "salt") "hall" ["safe"])))
          (is (not (tidy/skip? (assoc-in world [:items "letter" :consumable?] true) "hall" ["safe"])))))
      (finally (e/stop-run run)))))

(deftest one-call-per-place-and-carried-containers
  (let [world (-> (e/world (doto (start) e/stop-run))
                  (assoc-in [:items "trunk"] {:id "trunk" :name "Trunk" :custodian "ben" :container :closed :desc "A tin trunk."})
                  (assoc-in [:items "porch-box"] {:id "porch-box" :name "Box" :place "porch" :container :open :desc "A box."})
                  (assoc :items-dirty #{"safe" "shelves" "trunk" "porch-box"}))]
    (testing "dirty containers are grouped by place, a carried one where its holder is"
      (is (= {"hall" ["safe" "shelves" "trunk"] "porch" ["porch-box"]} (tidy/due-places world))))
    (testing "a carried container waits while its holder travels"
      (let [travelling (update-in world [:agents "ben"] dissoc :location)]
        (is (= {"hall" ["safe" "shelves"] "porch" ["porch-box"]} (tidy/due-places travelling)))))
    (testing "a carried dirty container is among those the judge sees"
      (is (some #(= {:id "trunk" :name "Trunk" :desc "A tin trunk." :container true :closed true :dirty true :carried true} %)
                (:containers (request-json (tidy/request world [] "hall" ["safe" "trunk"]))))))))

(defn- two-places!
  "The joint put in the hall's meat safe, and salt in a new box on the porch."
  [run]
  (e/emit! run [(items/added (e/world run) {:name "Box" :desc "A box." :place "porch" :container :open} :operator)])
  (act! run "ben" :put-in {:item "joint" :container "safe"})
  (e/emit! run [{:type :item/put-in :data {:item "salt" :into "box"}}])
  (is (= ["box" "safe"] (items/dirty (e/world run)))))

(deftest the-engine-pass
  (testing "one call per place, the events in place order"
    (let [run (start)]
      (try
        (two-places! run)
        (work/run-tidy! run)
        (is (= 2 (count (tidy-calls run))))
        (is (= ["hall" "porch"] (map #(get-in % [:data :place]) (of-type run :items/tidied))))
        (is (empty? (items/dirty (e/world run))))
        (is (= "salt" (get-in (items/item (e/world run) "box") [:aspects :stock])))
        (is (= (e/world run) (w/replay (store/read-events (:dir run)))))
        (finally (e/stop-run run)))))
  (testing "past the cost limit no call is made and the marks are kept; a skip still clears its marks"
    (let [run (start {:max-cost 0})]
      (try
        (two-places! run)
        (e/emit! run [(items/added (e/world run) {:name "Crate" :desc "A crate." :place "bedroom" :container :open} :operator)
                      {:type :item/put-in :data {:item "letter" :into "crate"}}])
        (work/run-tidy! run)
        (is (empty? (tidy-calls run)))
        (is (= ["box" "safe"] (items/dirty (e/world run))))
        (is (= [{:place "bedroom" :clears ["crate"] :skipped? true}] (map :data (of-type run :items/tidied))))
        (finally (e/stop-run run)))))
  (testing "a failed answer clears the marks with nothing changed, in an event seen by nobody"
    (let [run (start {:llm-impl (llm/mock (fn [ctx] (if (= :tidy (:role ctx))
                                                       {:tool :tidy :args {:summary "x" :absorbed [{:thing "letter" :into "safe"}]}}
                                                       {:tool :pass})))})]
      (try
        (act! run "ben" :put-in {:item "joint" :container "safe"})
        (with-redefs [judges/max-attempts 1]
          (work/run-tidy! run))
        (let [[e] (of-type run :items/tidied)]
          (is (= :operator (:visible-to e)))
          (is (str/includes? (get-in e [:data :failure]) "no valid answer"))
          (is (empty? (items/dirty (e/world run))))
          (is (some? (items/item (e/world run) "joint"))))
        (finally (e/stop-run run))))))

(deftest the-verdict-checks
  (let [run (start)
        _ (act! run "ben" :put-in {:item "joint" :container "safe"})
        _ (e/emit! run [{:type :item/put-in :data {:item "letter" :into "safe"}}])
        world (e/world run)
        dirty ["safe"]
        error #(:error (answer world dirty %))]
    (e/stop-run run)
    (testing "absorbing needs the container's stock in the same answer (C9); the same phrase is accepted and not recorded"
      (is (str/starts-with? (error {:absorbed [{:thing "joint" :into "safe"}]}) "absorbing into the Meat safe (safe)"))
      (is (= {:summary "Tidied." :changes [] :absorbed [{:thing "salt" :into "shelves"}]}
             (:verdict (answer (assoc-in world [:items "salt"] {:id "salt" :name "Salt" :in "shelves" :consumable? true :desc "x"})
                               ["shelves"]
                               {:absorbed [{:thing "salt" :into "shelves"}]
                                :changes [{:thing "shelves" :aspect "stock" :value "flour, rice and jam"}]})))))
    (testing "only stock and lacking"
      (is (str/includes? (error {:changes [{:thing "safe" :aspect "state" :value "full"}]}) "invalid arguments")))
    (testing "only containers here"
      (is (str/starts-with? (error {:changes [{:thing "clock" :aspect "stock" :value "x"}]}) "changes may name only these containers"))
      (is (str/starts-with? (error {:changes [{:thing "porch-box" :aspect "stock" :value "x"}]}) "changes may name only these containers")))
    (testing "only absorbable things inside a container: not the letter, not one a mechanic tracks"
      (is (str/starts-with? (error {:absorbed [{:thing "letter" :into "safe"}] :changes [{:thing "safe" :aspect "stock" :value "x"}]})
                            "absorb only unfixed consumable"))
      (is (str/includes? (:error (answer (assoc-in world [:items "joint" :waiting] {:for "ben" :keeper "ada" :at "hall" :since 0}) dirty
                                         {:absorbed [{:thing "joint" :into "safe"}] :changes [{:thing "safe" :aspect "stock" :value "x"}]}))
                         "must stay a separate thing"))
      (is (nil? (:error (answer (assoc-in world [:items "joint" :order-id] "order-1") dirty
                                {:absorbed [{:thing "joint" :into "safe"}] :changes [{:thing "safe" :aspect "stock" :value "stewing beef"}]})))
          "goods a shop sent up are folded in like anything else"))
    (testing "a change to any container here, lacking on the shelves beside the safe"
      (is (= [{:item "shelves" :aspect :lacking :from "meat; salt" :to "salt"}]
             (get-in (answer world dirty {:changes [{:thing "shelves" :aspect "lacking" :value "salt"}]}) [:verdict :changes]))))))
