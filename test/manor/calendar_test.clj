(ns manor.calendar-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is use-fixtures]]
            [manor.engine :as e]
            [manor.test-support :as support]
            [manor.io.store :as store]
            [manor.core.worldfile :as worldfile]
            [manor.core.calendar :as c]
            [manor.engine.prompt :as p]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def day {:id "holiday" :date "1904-10-15" :description "A holiday." :visible-to :all})
(defn- start [& [opts]]
  (e/start-run :calendar-fixture (merge {:llm :mock :offline? true :test? true
                                        :run-id (str "calendar-" (random-uuid))} opts)))
(defmacro with-run [[sym opts] & body]
  `(let [~sym (start ~opts)] (try ~@body (finally (e/stop-run ~sym)))))
(defn- step [run] @(e/step! run))
(defn- status [world id] (get-in world [:calendar :entries id :lifecycle :status]))
(defn- of-type [run type] (filter #(= type (:type %)) (e/events run)))
(defn- apply-events [world events] (reduce w/apply-event world events))
(defn- command [world op args] (apply-events world (c/command-events world op args)))
(defn- user [messages] (:content (last messages)))
(defn- events-part
  "The start of a user message, up to the time: the recent events, which the
  provider's prompt cache reuses."
  [text]
  (first (str/split text #"\n# Now:")))

(deftest projections-and-prefix
  (with-run [run {:start "1904-10-15T04:00"
                 :entries [day
                           {:id "visit" :at "1904-10-15T14:00" :description "Expected visitor." :visible-to #{"ada"}}
                           {:id "private" :date "1904-10-15" :description "PRIVATE-ENTRY"}
                           {:id "edge" :date "1904-11-14" :description "Horizon edge." :visible-to :all}
                           {:id "outside" :date "1904-11-15" :description "Outside horizon." :visible-to :all}]}]
    (let [world (e/world run) scenario (:scenario run)
          text (fn [world id] (user (p/agent-messages scenario world (e/events run) id {})))
          ada (text world "ada") ben (text world "ben")
          conv (user (p/conversation-messages scenario world (e/events run) "ada" {}
                                              {:initiator "ada" :members ["ada" "ben"]}
                                              {:pass 1 :in ["ada" "ben"]}))]
      (is (str/starts-with? ada "## Recent events"))
      (is (< (str/index-of ada "## Your view") (str/index-of ada "## Your calendar") (str/index-of ada "## Your records"))
          "the calendar comes after the events and the view, so a change to it leaves the cached events alone")
      (is (str/includes? ada "15 October 1904 — A holiday."))
      (is (str/includes? ada "15 October 1904, 14:00 — Expected visitor."))
      (is (str/includes? ada "Horizon edge."))
      (doseq [hidden ["PRIVATE-ENTRY" "Outside horizon." "05:00" "visible-to" "lifecycle"]]
        (is (not (str/includes? ada hidden)))
        (is (not (str/includes? conv hidden))))
      (is (not (str/includes? ben "Expected visitor.")))
      (is (= (events-part ada) (events-part conv)))
      (let [later (-> world (assoc :round 40) (assoc-in [:agents "ada" :notes] [{:round 2 :text "Changing notes"}]))
            changed (command later :update {:id "visit" :description "Corrected arrangement."})]
        (is (str/includes? (text changed "ada") "Corrected arrangement."))
        (is (= (events-part (text later "ada")) (events-part (text changed "ada")))
            "a changed calendar entry changes nothing before the time"))
      (is (not (str/includes? (text (assoc world :round 41) "ada") "A holiday.")))
      (is (not (str/includes? (c/character-section (assoc-in world [:calendar :lookahead-days] 0) "ada") "Horizon edge.")))
      (is (= (first (p/agent-messages scenario world [] "ada" {}))
             (first (p/agent-messages scenario (assoc world :round 2) [] "ada" {}))))
      (doseq [event (filter #(= "calendar" (namespace (:type %))) (e/events run))]
        (is (= :operator (:visible-to event)))
        (is (not (w/visible-to? event "ada")))))))

(deftest validation-and-mutation
  (with-run [run {:entries [day]}]
    (let [world (e/world run)]
      (doseq [entry [(assoc day :id "bad" :date "1904-02-30")
                     (assoc day :id "bad" :at "1904-10-15T15:00")
                     (assoc day :id "bad" :visible-to #{"missing"})
                     (assoc day :id "bad" :notes "unknown field")
                     (assoc day :id "bad" :description (apply str (repeat 601 "x")))
                     (assoc day :id "bad" :date "1904-10-14")
                     {:id "bad" :at "1904-10-15T04:00" :description "Past"}]]
        (is (thrown? Exception (c/command-events world :add entry))))
      (is (thrown? Exception (c/command-events world :add day)))
      (is (thrown? Exception (c/command-events world :add (assoc day :id "bad" :lifecycle {:status :reviewed :revision 1})))))
    @(e/update-calendar-entry! run "holiday" {:visible-to #{"ben"}})
    (is (not (str/includes? (c/character-section (e/world run) "ada") "A holiday.")))
    (is (str/includes? (c/character-section (e/world run) "ben") "A holiday."))
    @(e/cancel-calendar-entry! run "holiday")
    (is (= :cancelled (status (e/world run) "holiday")))
    (is (thrown? Exception @(e/add-calendar-entry! run day)))))

(deftest startup-clock-override-and-history
  (doseq [[time expected] [["04:59" :pending] ["05:00" :reviewed] ["08:00" :reviewed]]]
    (with-run [run {:start (str "1904-10-15T" time)
                   :entries [day (assoc day :id "old" :date "1904-10-14")
                             {:id "past" :at "1904-10-15T04:00" :description "Past appointment." :visible-to :all}]}]
      (is (= expected (status (e/world run) "holiday")))
      (is (= :historical (status (e/world run) "old")))
      (is (= :historical (status (e/world run) "past")))
      (is (str/includes? (c/character-section (e/world run) "ada") "15 October 1904, 04:00 — Past appointment."))
      (is (empty? (store/read-llm (:dir run))))
      (step run)
      (is (= expected (status (e/world run) "holiday")) "the first round is at the start time")
      (step run)
      (is (= :reviewed (status (e/world run) "holiday")))
      (is (= :historical (status (e/world run) "past")))
      (is (= 1 (count (of-type run :calendar/reviewed)))))))

(deftest crossed-times-are-marked-in-one-event-with-no-model-call
  (with-run [run {:minutes-per-round 60 :event-window 0
                 :entries [day {:id "visit" :at "1904-10-15T05:20" :description "A visit." :visible-to :all}]}]
    (step run) ; the first round, at 04:30
    (is (= :pending (status (e/world run) "holiday")))
    (step run) ; crosses both due times at 05:30
    (is (= :reviewed (status (e/world run) "holiday")))
    (is (= :reviewed (status (e/world run) "visit")))
    (is (= 1 (count (of-type run :calendar/reviewed))))
    (is (= {"holiday" 1 "visit" 1} (get-in (first (of-type run :calendar/reviewed)) [:data :revisions])))
    (is (= #{"ada" "ben"} (set (map :agent (store/read-llm (:dir run))))) "only the characters call a model")
    (step run)
    (is (= 1 (count (of-type run :calendar/reviewed))))
    (is (= 100 (get-in (e/world run) [:state :money])))
    (is (= #{"ada" "ben"} (set (keys (:agents (e/world run)))))))
  (with-run [run {:entries [day] :max-cost 0}]
    (step run)
    (step run)
    (is (= :reviewed (status (e/world run) "holiday")) "marking costs nothing, so the cost limit doesn't stop it")))

(deftest revision-safe-acknowledgement
  (with-run [run {:entries [day]}]
    (let [world (e/world run)
          due (assoc world :round 2) ; 05:00
          [ack] (c/reviewed-events due)]
      (is (= :pending (status world "holiday")))
      (is (= {"holiday" 1} (get-in ack [:data :revisions])))
      (doseq [[edit expected] [[:cancel :cancelled] [:reschedule :pending] [:describe :pending]]]
        (let [changed (case edit
                        :cancel (command due :cancel {:id "holiday"})
                        :reschedule (command due :update {:id "holiday" :at "1904-10-16T10:00"})
                        :describe (command due :update {:id "holiday" :description "Corrected"}))
              acknowledged (w/apply-event changed ack)]
          (is (= expected (status acknowledged "holiday")))
          (is (= (:calendar changed) (:calendar acknowledged)))))
      (let [reviewed (w/apply-event due ack)
            edited (command reviewed :update {:id "holiday" :description "Not another review"})
            moved (command edited :update {:id "holiday" :date "1904-10-16"})]
        (is (= :reviewed (status edited "holiday")))
        (is (nil? (c/reviewed-events edited)))
        (is (= :pending (status moved "holiday")))))))

(deftest replay-load-branch-and-export
  (with-run [run {:start "1904-10-15T05:00"
                 :entries [day (assoc day :id "historical" :date "1904-10-14")
                           (assoc day :id "pending" :date "1904-10-20")]}]
    (step run)
    @(e/add-calendar-entry! run {:id "future" :date "1904-10-17" :description "Future" :visible-to #{"ada"}})
    @(e/cancel-calendar-entry! run "future")
    (step run)
    (let [world (e/world run)
          loaded (e/load-run (:id run) {:test? true})
          branch (e/branch-run run 2)]
      (try
        (is (= world (w/replay (store/read-events (:dir run)))))
        (is (= world (e/world loaded) (e/world branch)))
        (step loaded)
        (is (= 1 (count (of-type loaded :calendar/reviewed))))
        (let [start {:locations [{:id "hall" :name "Hall"}] :agents [{:name "Ada" :role :resident} {:name "Ben" :role :resident}]
                     :meta {:start "1904-10-15T05:00" :minutes-per-round 30}}
              ;; Add space for a valid world-file export; production map export uses live space.
              world (assoc-in world [:space :locations "hall"] {:id "hall" :name "Hall"})
              exported (worldfile/export world start)
              path (str (:dir run) "/calendar-export.edn")]
          (spit path (worldfile/->edn-string exported))
          (with-run [imported {:world-file path}]
            (is (= (:calendar world) (:calendar (e/world imported))))
            (step imported)
            (is (empty? (of-type imported :calendar/reviewed)))))
        (finally (e/stop-run loaded) (e/stop-run branch))))))

(deftest new-audience-export-limitation
  (with-run [run {:start "1904-10-15T05:00" :entries [day]}]
    @(e/spawn! run {:name "Newcomer" :role :resident})
    @(e/add-calendar-entry! run {:id "new-person" :date "1904-10-16" :description "Private arrangement" :visible-to #{"newcomer"}})
    (let [world (e/world run)
          exported (worldfile/export world {:agents [{:name "Ada" :role :resident}]})
          recipient (first (filter #(= "new-person" (:id %)) (:calendar exported)))
          loaded (e/load-run (:id run) {:test? true})]
      (try
        (is (= #{"newcomer"} (:visible-to recipient)))
        (is (= world (e/world loaded)))
        (is (str/includes? (c/character-section (e/world loaded) "newcomer") "Private arrangement"))
        (is (= (:calendar world)
               (:calendar (apply-events (dissoc world :calendar) (c/init-events world {} (:calendar exported))))))
        (is (thrown-with-msg? Exception #"existing character IDs"
                              (c/init-events (update world :agents dissoc "newcomer") {} (:calendar exported))))
        (finally (e/stop-run loaded))))))

(deftest opt-out-is-unchanged
  (let [run (e/start-run :treasure {:llm :mock :offline? true :test? true :run-id (str "calendar-optout-" (random-uuid))})]
    (try
      (is (nil? (:calendar (e/world run))))
      (is (nil? (c/character-section (e/world run) "anyone")))
      (finally (e/stop-run run)))))

(deftest exact-timed-boundary-and-live-today-addition
  (with-run [run {:start "1904-10-15T05:00"
                 :entries [{:id "exact" :at "1904-10-15T05:30" :description "Exact appointment" :visible-to :all}]}]
    (step run)
    (is (= :pending (status (e/world run) "exact")))
    @(e/add-calendar-entry! run day)
    (is (= :pending (status (e/world run) "holiday")))
    (step run)
    (is (= :reviewed (status (e/world run) "exact")))
    (is (= :reviewed (status (e/world run) "holiday")))
    (is (str/includes? (c/character-section (e/world run) "ada") "Exact appointment"))))

(deftest calendar-live-map-refresh-and-audience-does-not-follow-post
  (let [path (str "/tmp/manor-calendar-fixture-" (random-uuid) ".edn")]
    (try
      (spit path (worldfile/->edn-string
                  {:meta {:start "1904-10-15T05:00" :minutes-per-round 30}
                   :locations [{:id "hall" :name "Hall"}]
                   :agents [{:name "Ada" :role :resident} {:name "Ben" :role :resident}]
                   :calendar [(assoc day :visible-to #{"ada"})]}))
      (with-run [run {:world-file path}]
        @(e/update-calendar-entry! run "holiday" {:description "Changed arrangement"})
        (let [live (worldfile/read-file (str (:dir run) "/map.edn"))]
          (is (= "Changed arrangement" (:description (first (:calendar live))))))
        @(e/spawn! run {:name "Replacement" :role :resident})
        (is (not (str/includes? (c/character-section (e/world run) "replacement") "Changed arrangement")))
        (let [messages (p/agent-messages (:scenario run) (e/world run) (e/events run) "ben" {})]
          (doseq [secret ["Changed arrangement" "calendar/updated" "visible-to"]]
            (is (not (str/includes? (pr-str messages) secret))))))
      (finally (.delete (java.io.File. path))))))

(deftest shared-initial-validation-and-deterministic-order
  (with-run [run {}]
    (let [world (e/world run)]
      (is (thrown-with-msg? Exception #"non-negative integer" (c/init-events world {:lookahead-days -1} [])))
      (is (thrown-with-msg? Exception #"already reserved" (c/init-events world {} [day day])))
      (is (thrown-with-msg? Exception #"persisted calendar lifecycle"
                            (c/init-events world {} [(assoc day :lifecycle {:status :unknown :revision 1})]))))
    @(e/add-calendar-entry! run (assoc day :id "b"))
    @(e/add-calendar-entry! run (assoc day :id "a"))
    @(e/add-calendar-entry! run {:id "a-time" :at "1904-10-15T05:00:00" :description "Timed A" :visible-to :all})
    @(e/add-calendar-entry! run {:id "b-time" :at "1904-10-15T05:00" :description "Timed B" :visible-to :all})
    (let [world (assoc (e/world run) :round 2)
          marked (c/reviewed-events world)
          section (c/character-section world "ada")]
      (is (= ["a" "a-time" "b" "b-time"] (keys (get-in (first marked) [:data :revisions]))))
      (is (< (.indexOf section "Timed A") (.indexOf section "Timed B")))
      (is (= section (c/character-section (apply-events world marked) "ada"))))))
