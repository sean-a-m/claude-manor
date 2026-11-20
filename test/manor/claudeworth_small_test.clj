(ns manor.claudeworth-small-test
  "The small household: a test bed for building a house out. Checks the
  world file's structure and a whole mock day, all offline, never the
  authored cast, rooms or prose: whatever is compared is read from the world
  file, so it can be rewritten freely."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.format :as fmt]
            [manor.money :as money]
            [manor.test-support :as support]
            [manor.io.store :as store]
            [manor.core.worldfile :as worldfile]
            [manor.core.items :as items]
            [manor.core.positions :as positions]
            [manor.ruleset.init :as ruleset-init]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def world-file "worlds/claudeworth-small.edn")

(defn- world [] (:world-file (worldfile/load-world world-file)))

(defn- start []
  (e/start-run :claudeworth-small {:llm :mock :offline? true :test? true
                                   :run-id (str (gensym "small-"))}))

(defn- household
  "The world file's agents whose bedroom is in the house."
  [wf]
  (let [domain (into {} (map (juxt :id :domain)) (:locations wf))]
    (filter #(= :house (domain (:bedroom %))) (:agents wf))))

(deftest the-small-household-world-file
  (let [wf (world)
        house (filter #(= :house (:domain %)) (:locations wf))]
    (is (empty? (ruleset-init/problems wf)))
    (testing "someone of the household, each with a bedroom in the house, and a kitchen there"
      (is (seq (household wf)))
      (is (some #(= :kitchen (:kind %)) house)))
    (testing "the household's roles have :abouts"
      (let [table (positions/table wf {})]
        (doseq [{:keys [name role]} (household wf)]
          (is (seq (:about (table role))) name))))))

(deftest a-whole-mock-day-of-the-small-household
  (let [wf (world)
        run (start)]
    (try
      (testing "the world file's cast is the run's cast"
        (is (= (set (map (comp fmt/slug :name) (:agents wf)))
               (set (map :id (remove #(= :gm (:role %)) (w/active-agents (e/world run))))))))
      (e/auto! run 48)
      (is (= :idle (e/wait-idle run 300000)))
      (let [w (e/world run)
            replies (mapcat :replies (store/read-llm (:dir run)))]
        (is (= 48 (:round w)))
        (is (empty? (filter #(= :action/forfeited (:type %)) (e/events run))))
        (is (not-any? #(re-find #"^(error:|rejected:)" (str (:content %))) replies))
        (is (= w (w/replay (store/read-events (:dir run)))))
        (testing "every container of the world file is still one at the end of the day"
          (let [containers (into #{} (map :id) (items/items-where w :container))]
            (doseq [{:keys [id]} (filter :container (:items wf))]
              (is (contains? containers id) id))))
        (is (= (money/authored->units (money/spec w) (get-in wf [:meta :starting-funds]))
               (get-in w [:state :accounts "household"]))))
      (finally (e/stop-run run)))))
