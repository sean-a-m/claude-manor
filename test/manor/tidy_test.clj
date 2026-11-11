(ns manor.tidy-test
  "Dirty marks and the tidy judge (manor.mechanics.items.tidy,
  docs/containers-as-stores-design.md section 5), in a variant of the
  hamlet world with pantry shelves, a meat safe and a closed cupboard in
  the hall."
  (:require [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.io.store :as store]
            [manor.io.worldfile :as wf]
            [manor.mechanics.deliveries]
            [manor.mechanics.items :as items]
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
   {:id "joint" :name "Joint of beef" :holder "Ben" :consumable? true :desc "A rib of beef for tonight."}
   {:id "letter" :name "Letter" :holder "Ben" :desc "A letter to the vicar."}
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
        (e/emit! run [(items/added (e/world run) {:name "Bun" :desc "A bun." :in "cupboard"} :gm)
                      (items/added (e/world run) {:name "Stone" :desc "A stone." :place "hall"} :gm)])
        (is (= ["cupboard"] (items/dirty (e/world run)))))
      (testing "judge-made changes don't mark"
        (clear! run)
        (e/emit! run [{:type :items/stewarded :visible-to :gm
                       :data {:place "hall" :summary "x" :changes [{:item "shelves" :aspect :stock :from "flour, rice and jam" :to "flour"}]
                              :absorbed [{:item "candle" :name "Candle" :into "shelves"}]}}])
        (is (empty? (items/dirty (e/world run)))))
      (testing "a container that is gone loses its mark"
        (act! run "ada" :put-in {:item "joint" :container "cupboard"})
        (is (= ["cupboard"] (items/dirty (e/world run))))
        (e/emit! run [{:type :items/stewarded :visible-to :gm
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
