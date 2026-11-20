(ns manor.claudeworth-medium-test
  "The medium household: a baron's family and their servants in a house that
  means to grow (see docs/household-1904-proposal.md). Checks structure and
  invariants only, never the authored cast, so the world file can be
  rewritten freely: whatever is compared is read from the world file. The
  mechanics (away guests, authored visits, :leave-out) are tested on
  test/fixtures/visits.edn in manor.visits-test."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.format :as fmt]
            [manor.test-support :as support]
            [manor.io.store :as store]
            [manor.core.worldfile :as worldfile]
            [manor.core.items :as items]
            [manor.core.space :as space]
            [manor.features.visits :as visits]
            [manor.ruleset.init :as ruleset-init]
            [manor.features.building :as building]
            [manor.world :as w])
  (:import (java.time LocalDateTime)))

(use-fixtures :once support/with-runs)

(def world-file "worlds/claudeworth-medium.edn")

(defn- world [] (:world-file (worldfile/load-world world-file)))

(defn- start
  ([] (start {}))
  ([opts] (e/start-run :claudeworth-medium
                       (merge {:llm :mock :offline? true :test? true
                               :run-id (str (gensym "medium-"))} opts))))

(defn- at [{:keys [date time]}] (LocalDateTime/parse (str date "T" time)))

(defn- authored-visits
  "The world file's authored :visits after its start, earliest first."
  [wf]
  (let [start (LocalDateTime/parse (get-in wf [:meta :start]))]
    (sort-by at (filter #(.isAfter ^LocalDateTime (at %) start) (:visits wf)))))

(defn- run-visit
  "The run's visit for authored visit `spec`: the same guest at the same time."
  [world spec]
  (first (filter #(and (= (:who spec) (:guest %)) (= (str (at spec)) (:at %)))
                 (vals (visits/visits world)))))

(defn- away-ids [wf] (set (map (comp fmt/slug :name) (filter :away? (:agents wf)))))

(deftest the-medium-household-matches-its-world-file
  (let [wf (world)
        away (away-ids wf)]
    (is (empty? (ruleset-init/problems wf)))
    (testing "every person in the file holds their post, and those away are in the run but elsewhere"
      (let [run (start)]
        (try
          (let [world (e/world run)]
            (doseq [{:keys [name role bedroom]} (:agents wf) :let [id (fmt/slug name)]]
              (is (= role (:role (w/agent world id))) name)
              (is (= bedroom (get-in world [:state :bedrooms id])) name)
              (when (away id)
                (is (= :away (:status (w/agent world id))) name)
                (is (nil? (:location (w/agent world id))) name)))
            (is (= (set (remove away (map (comp fmt/slug :name) (:agents wf))))
                   (set (map :id (w/active-agents world))))))
          (testing "the file's authored visits are scheduled, from the world file, for those who know of them"
            (doseq [{:keys [who bedroom known-to] :as spec} (authored-visits wf)
                    :let [v (run-visit (e/world run) spec)]]
              (is (= {:guest who :host nil :by :authored :bedroom bedroom :known-to (set known-to) :status :scheduled}
                     (-> (select-keys v [:guest :host :by :bedroom :known-to :status]) (update :known-to set)))
                  who)))
          (testing "every store in the file is a store in the run"
            (is (= (set (map :id (filter #(get-in % [:aspects :stock]) (:items wf))))
                   (set (map :id (items/items-where (e/world run) #(get-in % [:aspects :stock])))))))
          (finally (e/stop-run run)))))
    (testing "the architect's sizes rise in price"
      (let [prices (:sizes (building/read-price-list (get-in wf [:meta :architect-prices])))]
        (is (apply < (map :price prices)))))))

(deftest a-short-mock-authored-arrival
  (let [wf (world)
        meeting-place (get-in wf [:meta :meeting-place])]
    ;; the first authored visit of someone away, started an hour before it
    (doseq [{:keys [who] :as spec} (take 1 (filter #((away-ids wf) (:who %)) (authored-visits wf)))]
      (let [run (start {:start (str (.minusHours ^LocalDateTime (at spec) 1))})]
        (try
          (e/auto! run 3)
          (is (= :idle (e/wait-idle run 60000)))
          (let [world (e/world run)]
            (is (= 3 (:round world)))
            (is (= meeting-place (space/location-of world who)) who)
            (is (= :here (:status (run-visit world spec))) who)
            (is (= world (w/replay (store/read-events (:dir run))))))
          (finally (e/stop-run run)))))))

(deftest starting-after-the-authored-visits-skips-them
  (let [wf (world)
        away (away-ids wf)]
    (when-let [last-visit (last (authored-visits wf))]
      (let [run (start {:start (str (.plusDays ^LocalDateTime (at last-visit) 1))})]
        (try
          (is (empty? (visits/visits (e/world run))))
          (doseq [id away]
            (is (= :away (:status (w/agent (e/world run) id))) id)
            (is (nil? (space/location-of (e/world run) id)) id))
          (is (= (e/world run) (w/replay (store/read-events (:dir run)))))
          (finally (e/stop-run run)))))))
