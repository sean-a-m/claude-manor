(ns manor.palace-court-test
  "The palace court: the qing-palace setting written for rivalry, run for a
  mock day. Checks structure and invariants only, never the authored cast,
  so the world file and the day can be rewritten freely: whatever is
  compared is read from the world file or the mock day's script."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.format :as fmt]
            [manor.test-support :as support]
            [manor.io.store :as store]
            [manor.money :as money]
            [manor.core.worldfile :as worldfile]
            [manor.core.goals :as goals]
            [manor.core.items :as items]
            [manor.ruleset.init :as ruleset-init]
            [manor.ruleset.mock :as mock]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def world-file "worlds/palace-court.edn")
(def mock-day "worlds/palace-court-day.edn")

(defn- wf [] (:world-file (worldfile/load-world world-file)))

(defn- scripted
  "Every call of `tool` in the mock day, as [agent-id args]."
  [day tool]
  (for [[id times] day [_ calls] times [t args] calls :when (= tool t)] [id args]))

(deftest the-palace-court-world-file
  (let [wf (wf)]
    (is (empty? (ruleset-init/problems wf)))
    (is (= "settings/qing-palace" (get-in wf [:meta :setting-pack])))))

(deftest palace-court-mock-day-and-replay
  (let [wf (wf)
        day (mock/read-day mock-day)
        run (e/start-run :palace-court {:llm :mock :offline? true :test? true
                                       :run-id (str (gensym "palace-court-day-"))})]
    (try
      (let [world (e/world run)
            spec (money/spec world)
            ids (set (map (comp fmt/slug :name) (:agents wf)))]
        (testing "the world file's cast is the run's cast, and the mock day names only them"
          (is (= ids (set (map :id (remove #(= :gm (:role %)) (w/active-agents world))))))
          (is (every? ids (keys day))))
        (testing "starting goals, relations and inner state are the world file's"
          (doseq [{:keys [name] :as a} (:agents wf) :let [id (fmt/slug name)]]
            (is (= (vec (:goals a)) (goals/goals world id)) name)
            (is (= (update-vals (:relations a {}) #(mapv :feeling %))
                   (update-vals (get-in world [:agents id :relations] {}) #(mapv :feeling %))) name)
            (is (= (:inner a) (get-in world [:agents id :inner])) name)))
        (testing "the world file's calendar entries are in the run, their audiences people of the cast"
          (doseq [{:keys [id visible-to]} (:calendar wf)]
            (is (some? (get-in world [:calendar :entries id])) id)
            (when (set? visible-to) (is (every? ids visible-to) id))))
        (testing "one shared account with the world file's funds, and a purse for each purse in the file"
          (is (= (money/authored->units spec (get-in wf [:meta :starting-funds]))
                 (get-in world [:state :accounts "household"])))
          (doseq [{:keys [name purse]} (:agents wf) :when purse]
            (is (= (money/authored->units spec purse) (get-in world [:state :accounts (fmt/slug name)])) name))))
      (let [start-total (reduce + (vals (get-in (e/world run) [:state :accounts])))]
        (e/auto! run 48)
        (is (= :idle (e/wait-idle run 180000)))
        (let [world (e/world run)
              events (e/events run)
              calls (store/read-llm (:dir run))
              of-type (fn [t] (filter #(= t (:type %)) events))]
          (is (= 48 (:round world)))
          (is (not-any? #(#{:action/forfeited :item/judge-failed :items/steward-failed :adjudication/failed :run/paused} (:type %)) events))
          (is (not-any? #(re-find #"^(error:|rejected:)" (str (:content %))) (mapcat :replies calls)))
          (testing "every scripted whisper was heard by its target alone"
            (is (= (count (scripted day :whisper)) (count (of-type :agent/whispered))))
            (doseq [{:keys [actor data visible-to]} (of-type :agent/whispered)]
              (is (= #{actor (:to data)} visible-to))))
          (testing "every scripted gift ended in the receiver's hands"
            (doseq [[_ {:keys [item to]}] (scripted day :give)]
              (is (= to (:custodian (items/item world item))) item)))
          (testing "payments only move money between accounts: the total falls by what shops were paid"
            (is (= (count (scripted day :pay)) (count (of-type :money/paid))))
            (is (= (- start-total (reduce + (map (comp :price :data) (of-type :shop/bought))))
                   (reduce + (vals (get-in world [:state :accounts]))))))
          (is (= world (w/replay (store/read-events (:dir run)))))))
      (finally (e/stop-run run)))))
