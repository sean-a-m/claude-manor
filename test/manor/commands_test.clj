(ns manor.commands-test
  "The operator's commands (manor.engine.commands): decoding and checking
  their arguments, refusals, a scenario's own command, the spawn limit, and
  the list of them as tools. On the hamlet world (items, no calendar) and the
  calendar fixture."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.engine.commands :as commands]
            [manor.io.store :as store]
            [manor.narrate :as narrate]
            [manor.tools.web :as web]
            [manor.core.space :as space]
            [manor.scenarios.hamlet :as hamlet]
            [manor.test-support :as support]
            [manor.world :as w])
  (:import (java.io ByteArrayInputStream)
           (java.net URLEncoder)))

(use-fixtures :once support/with-runs)

(def ^:private ring-bell
  {:name :ring-bell
   :doc "Ring the bell."
   :args [:map [:times [:int {:min 1 :max 3}]]]
   :events (fn [_ {:keys [times]}] [{:type :system/note :data {:text (str "rang " times)} :visible-to :operator}])})

(defn- start [scenario]
  (with-redefs [e/load-scenario (constantly scenario)]
    (e/start-run :hamlet {:llm :mock :offline? true :test? true :run-id (str (gensym "commands-"))})))

(defmacro ^:private with-run
  "`body` with `sym` bound to a run of `scenario`, stopped after."
  [[sym scenario] & body]
  `(let [~sym (start ~scenario)] (try ~@body (finally (e/stop-run ~sym)))))

(defn- refusal [f]
  (try @(f) nil
       (catch java.util.concurrent.ExecutionException ex (ex-message (ex-cause ex)))))

(deftest arguments-are-decoded-as-actions-are
  (with-run [run hamlet/scenario]
    (testing "a JSON string with snake_case keys, and unknown keys dropped"
      (let [evs @(e/command! run "place" "{\"id\": \"ben\", \"to\": \"porch\", \"why\": \"x\"}")]
        (is (= [:agent/placed] (map :type evs)))
        (is (= "operator" (:actor (first evs))))
        (is (= "porch" (space/location-of (e/world run) "ben")))))
    (testing "keyword values come from strings"
      @(e/command! run :update-agent {:id "ben" :changes {:controller "human"}})
      (is (= :human (:controller (w/agent (e/world run) "ben")))))
    (is (= (e/world run) (w/replay (store/read-events (:dir run)))))))

(deftest refusals-change-nothing
  (with-run [run hamlet/scenario]
    (let [before (count (e/events run))]
      (is (re-find #"invalid arguments" (refusal #(e/command! run :place {:id "ben"}))))
      (is (= "there is no location attic" (refusal #(e/command! run :place {:id "ben" :to "attic"}))))
      (is (= "no pending bridge request req-1" (refusal #(e/command! run :approve {:req-id "req-1"}))))
      (is (= "there is no location attic" (refusal #(e/command! run :review-place {:place "attic"}))))
      (is (re-find #"afflict" (refusal #(e/command! run :afflict {:id "ben" :faculty :speech :level :numb}))))
      (testing "a command that isn't there throws at once"
        (is (thrown? clojure.lang.ExceptionInfo (e/command! run :add-calendar-entry {}))))
      (is (= before (count (e/events run))))
      (testing "the run goes on, with the reason shown"
        (is (= :idle (:state (e/status run))))
        @(e/step! run)
        (is (= 1 (:round (e/world run))))))))

(deftest the-map-and-reviews
  (with-run [run hamlet/scenario]
    @(e/command! run :add-location {:id "barn" :name "Barn"})
    @(e/command! run :open-route {:from "green" :to "barn" :travel 2})
    (is (= 2 (:travel (space/route (e/world run) "barn" "green"))))
    @(e/command! run :close-route {:from "green" :to "barn"})
    (is (false? (:open? (space/route (e/world run) "barn" "green"))))
    (is (= [:items/place-review-requested] (map :type @(e/command! run :review-place {:place "hall"}))))))

(deftest a-scenario-command
  (with-run [run (assoc hamlet/scenario :commands [ring-bell])]
    (is (= ["rang 2"] (map (comp :text :data) @(e/command! run :ring-bell {:times 2}))))
    (is (re-find #"invalid arguments" (refusal #(e/command! run :ring-bell {:times 9}))))))

(deftest spawn-keeps-to-the-limit
  (with-run [run (assoc-in hamlet/scenario [:limits :max-agents] 3)]
    @(e/spawn! run {:role :resident :name "Cal" :location "porch"})
    (is (= "porch" (space/location-of (e/world run) "cal")))
    (is (re-find #"limit of 3" (refusal #(e/spawn! run {:role :resident :name "Dot"}))))
    @(e/retire! run "cal" "moved away")
    (is (= [:agent/spawned] (map :type @(e/spawn! run {:role "resident" :name "Dot"}))))))

(deftest the-calendar-commands
  (let [run (e/start-run :calendar-fixture {:llm :mock :offline? true :test? true :run-id (str (gensym "commands-"))})]
    (try
        @(e/command! run :add-calendar-entry {:id "fair" :date "1904-10-20" :description "The fair." :visible_to ["ada"]})
        (is (= #{"ada"} (get-in (e/world run) [:calendar :entries "fair" :visible-to])))
        @(e/command! run :update-calendar-entry {:id "fair" :description "The autumn fair."})
        (is (= "The autumn fair." (get-in (e/world run) [:calendar :entries "fair" :description])))
        (is (= "calendar ID is already reserved"
               (refusal #(e/command! run :add-calendar-entry {:id "fair" :date "1904-10-21" :description "Again."}))))
        @(e/command! run :cancel-calendar-entry {:id "fair"})
        (is (= :cancelled (get-in (e/world run) [:calendar :entries "fair" :lifecycle :status])))
        (finally (e/stop-run run)))))

(deftest commands-are-listed-as-tools
  (let [scenario (assoc hamlet/scenario :commands [ring-bell])
        cmds (commands/all scenario)
        names (set (map :name cmds))]
    (is (every? names [:spawn :retire :update-agent :place :change-post :afflict :add-location
                       :open-route :close-route :review-place :approve :deny :ring-bell]))
    (is (not (names :add-calendar-entry)) "only with a calendar")
    (is (every? (comp seq :doc) cmds))
    (doseq [c cmds
            :let [tool (commands/->tool c)]]
      (is (= (name (:name c)) (get-in tool [:function :name])))
      (is (= (:doc c) (get-in tool [:function :description])))
      (is (= "object" (get-in tool [:function :parameters :type]))))
    (testing "a scenario's command replaces a built-in one of its name"
      (let [mine (assoc ring-bell :name :place)]
        (is (= mine (commands/by-name (commands/all (assoc scenario :commands [mine])) :place)))))))

(deftest a-retirement-without-a-reason-says-none
  (with-run [run hamlet/scenario]
    (let [[ev] @(e/command! run :retire {:id "ben"})]
      (is (not (contains? (:data ev) :reason)))
      (is (not (str/includes? (narrate/describe ev (narrate/names (e/world run))) ":"))))))

(deftest the-panel-runs-any-command
  (with-run [run hamlet/scenario]
    (web/show! run)
    (let [params {:command "place" :args "{\"id\": \"ben\", \"to\": \"porch\"}"}
          body (str/join "&" (for [[k v] params] (str (name k) "=" (URLEncoder/encode v "UTF-8"))))]
      (is (= 204 (:status (#'web/handler {:uri "/cmd/operator" :request-method :post
                                         :body (ByteArrayInputStream. (.getBytes body "UTF-8"))}))))
      (let [deadline (+ (System/currentTimeMillis) 5000)]
        (while (and (not= "porch" (space/location-of (e/world run) "ben"))
                    (< (System/currentTimeMillis) deadline))
          (Thread/sleep 10)))
      (is (= "porch" (space/location-of (e/world run) "ben"))))))
