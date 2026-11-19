(ns manor.activity-check-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.io.store :as store]
            [manor.mechanics.items :as items]
            [manor.mechanics.items.activity-check :as activity-check]
            [manor.mechanics.occupation :as occupation]
            [manor.scenarios.hamlet :as hamlet]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def correction "Use movement actions to reach the shop, collect the goods there, then return.")
(def errand "going to the shop to collect the geese and returning to the hall")

(defn- start [checker overrides]
  (let [scenario (merge hamlet/scenario
                        {:adjudicators (assoc-in activity-check/adjudicators [:items/activity-check :mock] checker)}
                        overrides)]
    (with-redefs [e/load-scenario (constantly scenario)]
      (e/start-run :hamlet {:llm :mock :offline? true :test? true
                           :run-id (str (gensym "activity-check-"))}))))

(defn- action [run name] (first (filter #(= name (:name %)) (:actions run))))
(defn- jobs [run] (filter #(= :item/work-begun (:type %)) (e/events run)))
(defn- replayed? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))

(defn- request-data [world actor doing]
  (json/read-value (get-in (activity-check/request world actor {:doing doing} []) [:messages 1 :content])
                   json/keyword-keys-object-mapper))

(deftest answer-contract-and-the-room
  (is (= {:allowed true} (activity-check/check-answer {:allowed true})))
  (is (= {:allowed false :reason correction}
         (activity-check/check-answer {:allowed false :reason correction})))
  (doseq [bad [{} {:allowed false} {:allowed false :reason "  "} {:allowed "maybe"}]]
    (is (:error (activity-check/check-answer bad))))
  (let [run (start (constantly {:tool :check-activity :args {:allowed true}}) {})
        _ (e/emit! run (items/init-events
                        [{:id "chest" :name "Oak chest" :place "hall" :fixed? true :container :closed
                          :desc "A carved oak chest." :aspects {:stock "spare blankets" :lacking "candles"}}
                         {:id "darning" :name "Darning wool" :in "chest" :desc "A skein of grey wool."}
                         {:id "crate" :name "Shop crate" :place "shop" :container :open :aspects {:stock "tinned peaches"}}
                         {:id "geese" :name "Brace of geese" :in "crate" :desc "Two fat geese."}]))
        world (e/world run)
        data (request-data world "ada" errand)
        text (get-in (activity-check/request world "ada" {:doing errand} []) [:messages 1 :content])]
    (testing "the proposal and the room as the actor could see it"
      (is (= #{:doing :place :loose :containers :carrying :people} (set (keys data))))
      (is (= errand (:doing data)))
      (is (= {:id "hall" :name "Hall" :desc "A small hall."
              :detail "Coats on pegs, a worn rug, and a smell of pipe smoke."
              :aspects {:cleanliness "muddy boot prints by the door" :hearth "cold ash in the grate"}}
             (:place data)))
      (is (= ["Grandfather clock" "Umbrella"] (map :name (:loose data))))
      (is (= [{:name "Ben"}] (:people data)))
      (is (= [] (:carrying data)))
      (is (= ["Pipe"] (map :name (:carrying (request-data world "ben" "smoking")))) "what the actor carries")
      (is (= [{:name "Ada"}] (:people (request-data world "ben" "smoking")))))
    (testing "a closed container's aspects and contents are shown, as the judges see them"
      (is (= [{:id "chest" :name "Oak chest" :aspects {:stock "spare blankets" :lacking "candles"} :container true :closed true :fixed true}
              {:id "darning" :name "Darning wool" :in "chest"}]
             (:containers data))))
    (testing "nothing from other rooms"
      (doseq [s ["Shop crate" "tinned peaches" "Brace of geese" "\"shop\"" "Basket"]]
        (is (not (str/includes? text s)) s)))
    (e/stop-run run)))

(deftest a-missing-material-is-refused-before-work-starts
  (let [missing "There is no sirloin here to roast; bring it here first."
        run (start (constantly {:tool :check-activity :args {:allowed false :reason missing}}) {})]
    (is (= {:rejected missing} (resolve/resolve! run "ada" (action run :spend-time) {:doing "roasting the sirloin"})))
    (is (empty? (jobs run)))
    (is (nil? (w/busy (e/world run) "ada")))
    (is (replayed? run))
    (e/stop-run run)))

(deftest rejection-preserves-interrupted-work-and-alias
  (let [calls (atom 0)
        run (start (fn [_] (swap! calls inc) {:tool :check-activity :args {:allowed false :reason correction}}) {})]
    (e/emit! run [(occupation/occupy (e/world run) "ada" "resting" 10)])
    (e/emit! run [(occupation/interrupt (e/world run) "ada" "ben")])
    (let [busy (w/busy (e/world run) "ada")]
      (doseq [[name args] [[:spend-time {:doing errand}] [:work-on {:doing errand :items ["clock"]}]]]
        (is (= {:rejected correction} (resolve/resolve! run "ada" (action run name) args)))
        (is (= busy (w/busy (e/world run) "ada")))))
    (is (= 2 @calls))
    (is (empty? (jobs run)))
    (is (= "hall" (get-in (e/world run) [:agents "ada" :location])))
    (is (replayed? run))
    (e/stop-run run)))

(deftest invalid-target-does-not-call-model
  (let [calls (atom 0)
        run (start (fn [_] (swap! calls inc) {:tool :check-activity :args {:allowed true}}) {})]
    (is (:rejected (resolve/resolve! run "ada" (action run :spend-time)
                                    {:doing "polishing" :on ["basket"]})))
    (is (zero? @calls))
    (is (empty? (jobs run)))
    (e/stop-run run)))

(deftest failed-check-never-starts
  (doseq [checker [(fn [_] (throw (ex-info "provider failed" {})))
                   (constantly {:tool :check-activity :args {:allowed false}})]]
    (let [run (start checker {})]
      (is (:rejected (resolve/resolve! run "ada" (action run :spend-time) {:doing "resting"})))
      (is (empty? (jobs run)))
      (is (nil? (w/busy (e/world run) "ada")))
      (is (some #(= :adjudication/failed (:type %)) (e/events run)))
      (is (replayed? run))
      (e/stop-run run))))

(deftest rejection-can-be-corrected-in-the-same-turn
  (doseq [schedule [:round-robin :simultaneous]]
    (let [checks (atom [])
          checker (fn [{:keys [doing]}]
                    (swap! checks conj doing)
                    ;; Explicit scripted verdicts, not a prose classifier.
                    {:tool :check-activity :args (if (= doing errand)
                                                  {:allowed false :reason correction}
                                                  {:allowed true})})
          policy (fn [{:keys [agent-id step]}]
                   (if (= agent-id "ada")
                     {:tool :spend-time :args {:doing (if (zero? step) errand "sweeping the hall")}}
                     {:tool :pass}))
          run (start checker {:schedule schedule :mock-policy policy})]
      (e/auto! run 1)
      (is (= :idle (e/wait-idle run 60000)))
      (is (= [errand "sweeping the hall"] @checks) "accepted queued actions are not checked twice")
      (is (= ["sweeping the hall"] (map #(get-in % [:data :doing]) (jobs run))))
      (is (= "hall" (get-in (e/world run) [:agents "ada" :location])))
      (is (some #(= (str "rejected: " correction) (:content %))
                (mapcat :replies (store/read-llm (:dir run)))))
      (is (replayed? run))
      (e/stop-run run))))

(deftest cost-cap-prevents-admission-call
  (let [calls (atom 0)
        run (start (fn [_] (swap! calls inc) {:tool :check-activity :args {:allowed true}}) {})
        capped (assoc-in run [:opts :max-cost] 0)]
    (is (:rejected (resolve/resolve! capped "ada" (action run :spend-time) {:doing "resting"})))
    (is (zero? @calls))
    (is (empty? (jobs run)))
    (e/stop-run run)))
