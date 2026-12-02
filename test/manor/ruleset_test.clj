(ns manor.ruleset-test
  "The ruleset's world-file data (the meeting place, the home area, the
  architect's office) and a ruleset scenario without a calendar. On the
  test household (test/fixtures/household.edn: the house's bedrooms are the
  earl's, the countess's, the secretary's and the maid's room; the village's
  is the architect's lodgings; an architect's office in the village)."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.test-support :as support]
            [manor.core.worldfile :as worldfile]
            [manor.core.space :as space]
            [manor.features.building :as building]
            [manor.features.visits :as visits]
            [manor.io.store :as store]
            [manor.prompts :as prompts]
            [manor.ruleset.init :as ruleset-init]
            [manor.ruleset.mock :as mock]
            [manor.ruleset.rules :as rules]
            [manor.ruleset.views :as views]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def architect-actions #{:consult-references :price-list :draw-plans :show-plans :commission})

(deftest meeting-place-and-home-domain-are-checked
  (let [wf (:world-file (worldfile/load-world "test/fixtures/household.edn"))]
    (is (empty? (ruleset-init/problems wf)))
    (is (= [":meta :meeting-place must be the id of a location, where people from elsewhere arrive, not nil"]
           (ruleset-init/problems (update wf :meta dissoc :meeting-place))))
    (is (= [":meta :meeting-place must be the id of a location, where people from elsewhere arrive, not \"nowhere\""]
           (ruleset-init/problems (assoc-in wf [:meta :meeting-place] "nowhere"))))
    (is (= [":meta :home-domain :palace is not the :domain of any location"]
           (ruleset-init/problems (assoc-in wf [:meta :home-domain] :palace))))
    (is (empty? (ruleset-init/problems (assoc-in wf [:meta :home-domain] :village))))))

(deftest the-home-area-is-the-meeting-places-domain-unless-the-world-says
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :run-id (str (gensym "ruleset-home-"))})]
    (try
      (let [world (e/world run)
            bedrooms #(set (map :id (get-in (views/observe % "lord-claudeworth") [:household :bedrooms])))]
        (testing "from the world file's :meta :meeting-place"
          (is (= "carriage-sweep" (space/meeting-place world)))
          (is (not (contains? (:state world) :home-domain)))
          (is (= :house (space/home-domain world)))
          (is (= #{"earls-bedroom" "countess-bedroom" "secretarys-room" "maids-room"} (bedrooms world))))
        (testing "or :home-domain"
          (let [elsewhere (assoc-in world [:state :home-domain] :village)]
            (is (= :village (space/home-domain elsewhere)))
            (is (= #{"architects-lodgings"} (bedrooms elsewhere)))))
        (testing "the architect's actions are offered only with an office"
          (is (= architect-actions
                 (set (keep (comp architect-actions :name) (a/available (:actions run) world "lord-claudeworth")))))
          (let [no-office (update-in world [:space :locations "architects-office" :services] disj :architect)]
            (is (not-any? #(architect-actions (:name %)) (a/available (:actions run) no-office "lord-claudeworth"))))))
      (finally (e/stop-run run)))))

(defn- update-location
  "Change exactly one location of a world file; a missing id is a setup error."
  [wf id f]
  (assert (some #(= id (:id %)) (:locations wf)) (str "no location " id))
  (update wf :locations (partial mapv #(if (= id (:id %)) (f %) %))))

(deftest worlds-with-and-without-an-office
  (let [wf (:world-file (worldfile/load-world "test/fixtures/household.edn"))]
    (is (empty? (building/problems wf)))
    (is (= ["at least one architect service needs :hours"]
           (building/problems (update-location wf "architects-office" #(dissoc % :hours)))))
    (is (= [":meta :architect-prices must name a price list, such as \"architect/prices-1904.edn\", when there is an architect's office"]
           (building/problems (update wf :meta dissoc :architect-prices))))
    (is (empty? (building/problems (-> (update-location wf "architects-office" #(update % :services disj :architect))
                                       (update :meta dissoc :architect-prices))))))
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true
                                     :run-id (str (gensym "ruleset-office-"))})]
    (try
      (let [world (e/world run)
            no-office (update-in world [:space :locations "architects-office" :services] disj :architect)]
        (testing "the rules have the building section, filled from the world's price list, with an office"
          (let [building (prompts/render world "rules/sections/building.md"
                                         {:sizes (str/join ", " (map :size (get-in world [:state :architect-prices :sizes])))
                                          :fee-percent building/fee-percent})]
            (is (.contains (rules/rules world) building))
            (is (.contains (rules/rules world) (prompts/render world "rules/sections/shopping-paid-commissions.md" {})))
            (is (not (.contains (rules/rules no-office) building)))))
        (testing "and don't advertise it without one"
          (doseq [tool architect-actions]
            (is (not (.contains (rules/rules no-office) (str "`" (name tool) "`"))) tool))))
      (finally (e/stop-run run)))))

(deftest invitations-without-a-calendar
  (let [day {"lord-claudeworth" {"08:00" [[:travel {:to "general-store"}]]
                                 "08:30" [[:invite {:by "in-person" :who "briggs" :date "1904-10-15" :time "10:00" :stay "to tea"}]
                                          [:travel {:to "carriage-sweep"}]]}
             "briggs" {"09:30" [[:travel {:to "carriage-sweep"}]]}}
        run (with-redefs [e/load-scenario (constantly (assoc (e/load-scenario :household)
                                                             :mock-policy #(mock/scripted-policy day %)))]
              (e/start-run :household {:llm :mock :offline? true :test? true :gm :off
                                       :run-id (str (gensym "ruleset-visit-"))}))]
    (try
      (is (nil? (:calendar (e/world run))))
      (is (= "Claudeworth Manor" (:house (visits/config (e/world run)))) "the world file's :meta :name")
      (is (.contains (rules/rules (e/world run)) (visits/rules (e/world run))))
      (e/auto! run 6)
      (is (= :idle (e/wait-idle run 60000)))
      (let [world (e/world run) events (e/events run) v (visits/visit world "visit-1")]
        (is (= {:guest "briggs" :host "lord-claudeworth" :by :in-person :told? true}
               (select-keys v [:guest :host :by :told?])))
        (is (= :here (:status v)))
        (is (some #(= :visits/invited (:type %)) events))
        (is (not-any? #(#{:action/forfeited :run/paused} (:type %)) events))
        (is (= world (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))
