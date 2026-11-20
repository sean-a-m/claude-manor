(ns manor.lodge-test
  "Ashby Lodge, the small bundled world, run for a mock day: production
  household mechanics without an architect's office or a calendar. Checks
  structure and what the mock day does, never the authored cast or prose:
  whatever is compared is read from the world file, the mock day or the
  run's own record. The office's rules and invitations without a calendar
  are mechanics, tested on the test household (manor.ruleset-test)."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.format :as fmt]
            [manor.core.visitors :as visitors]
            [manor.test-support :as support]
            [manor.io.store :as store]
            [manor.core.worldfile :as worldfile]
            [manor.features.contacts :as contacts]
            [manor.core.items :as items]
            [manor.core.space :as space]
            [manor.ruleset.init :as ruleset-init]
            [manor.ruleset.mock :as mock]
            [manor.ruleset.rules :as rules]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def world-file "worlds/lodge.edn")
(def mock-day "worlds/lodge-day.edn")

(defn- wf [] (:world-file (worldfile/load-world world-file)))

(defn- scripted
  "Every call of `tool` in the mock day, as [agent-id args]."
  [day tool]
  (for [[id times] day [_ calls] times [t args] calls :when (= tool t)] [id args]))

(defn- called
  "The arguments of every call of `tool` that `agent-id` made, from the llm log."
  [calls agent-id tool]
  (for [{:keys [agent response]} calls :when (= agent-id agent)
        {{:keys [name arguments]} :function} (:tool_calls response) :when (= (clojure.core/name tool) name)]
    (json/read-value arguments json/keyword-keys-object-mapper)))

(def architect-actions #{:consult-references :price-list :draw-plans :show-plans :commission})

(deftest lodge-mock-day-and-replay
  (let [wf (wf)
        day (mock/read-day mock-day)
        run (e/start-run :lodge {:llm :mock :offline? true :test? true
                                :run-id (str (gensym "lodge-day-"))})]
    (try
      (is (empty? (ruleset-init/problems wf)))
      (let [world (e/world run)
            agents (remove #(= :gm (:role %)) (w/active-agents world))
            locations (set (keys (get-in world [:space :locations])))]
        (testing "the world file's cast and start, all in one walkable area, each with a bedroom"
          (is (= (set (map (comp fmt/slug :name) (:agents wf))) (set (map :id agents))))
          (is (every? (set (map :id agents)) (keys day)) "the mock day names only the cast")
          (is (= (get-in wf [:meta :start]) (get-in world [:clock :start])))
          (doseq [agent agents]
            (is (= locations (space/area world (:location agent))) (:id agent))
            (is (seq (:situation agent)) (:id agent))
            (is (= :bedroom (:kind (space/location world (get-in world [:state :bedrooms (:id agent)])))) (:id agent))))
        (testing "a cost guard by default"
          (is (pos? (get-in run [:opts :max-cost]))))
        (testing "no architect's office, so neither tools nor rules advertise building"
          (doseq [agent agents]
            (is (not-any? #(architect-actions (:name %)) (a/available (:actions run) world (:id agent))) (:id agent)))
          (doseq [tool architect-actions]
            (is (not (.contains (rules/rules world) (str "`" (name tool) "`"))) tool))
          (is (every? (set (map :name (:actions run))) [:quote-goods :buy :spend-time :find :look]))))
      (e/auto! run 48)
      (is (= :idle (e/wait-idle run 120000)))
      (let [world (e/world run)
            events (e/events run)
            calls (store/read-llm (:dir run))
            p (first (vals (contacts/contacts world)))
            id (:agent-id p)
            [[employer engaged]] (scripted day :engage)]
        (is (= 48 (:round world)))
        (testing "the contact recommended was sent for, came with her things and took the place the day offers"
          (is (some? p))
          (is (seq (items/held-by world id)) "she brought her box")
          (is (some #(= (:id p) (:contact-id %)) (items/all world)) "and a written character")
          (is (not (visitors/from-elsewhere? world id)) "taking the place ended her visit")
          (is (= (keyword (:position engaged)) (:role (w/agent world id))))
          (is (= employer (get-in world [:state :posts id :employer])))
          (is (= (:bedroom engaged) (get-in world [:state :bedrooms id])))
          (is (seq (called calls id :accept-place)) "she accepted it herself")
          (is (= (:conditions (first (called calls id :accept-place)))
                 (get-in world [:state :posts id :conditions]))))
        (doseq [type [:contacts/recommended :contacts/sent-for :visits/arrived :people/offered
                      :conversation/started :shop/goods-quoted :shop/bought
                      :item/put-in :item/work-done :items/steward-ran]]
          (is (some #(= type (:type %)) events) (name type)))
        (is (some #(= "judge" (:agent %)) calls))
        (testing "every thing scripted to be put in a container is in it"
          (doseq [[_ {:keys [item container]}] (scripted day :put-in)]
            (is (some #(= container (:into (:data %))) (filter #(= :item/put-in (:type %)) events)) item)))
        (testing "every thing and place a scripted work is on was changed by a judged work"
          (let [worked (set (for [e events :when (= :item/work-done (:type e)) c (get-in e [:data :changes])] (or (:item c) (:place c))))]
            (doseq [[actor {:keys [on]}] (scripted day :spend-time) thing on]
              (is (contains? worked thing) (str actor " on " thing)))))
        (is (not-any? #(#{:action/forfeited :item/judge-failed :items/steward-failed :adjudication/failed} (:type %)) events))
        (is (not-any? #(re-find #"^(error:|rejected:)" (:content % "")) (mapcat :replies calls)))
        (is (= world (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))
