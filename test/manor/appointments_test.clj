(ns manor.appointments-test
  "Appointments on the household-with-staff fixture (mock and offline):
  `appoint`, `dismiss`, `assign-bedroom`, the GM's `change-post` and the post
  check that admits the first two."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.io.store :as store]
            [manor.features.appointments :as appointments]
            [manor.features.appointments.post-check :as post-check]
            [manor.core.positions :as positions]
            [manor.features.visits :as visits]
            [manor.narrate :as n]
            [manor.engine.prompt :as prompt]
            [manor.prompts :as prompts]
            [manor.ruleset.rules :as rules]
            [manor.scenarios.household :as household]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def refusal "A housemaid cannot dismiss the lady of the house.")

(def world-file "test/fixtures/household-staff.edn")

(defn- start
  "A run of the household-with-staff fixture whose post check answers with
  `checker` (default: allowed), counting its calls in `calls`."
  ([] (start (constantly {:allowed true}) (atom 0)))
  ([checker calls]
   (let [scenario (assoc-in household/scenario [:adjudicators :people/post-check :mock]
                            (fn [ctx] (swap! calls inc) {:tool :check-post :args (checker ctx)}))]
     (with-redefs [e/load-scenario (constantly scenario)]
       (e/start-run :household {:llm :mock :offline? true :test? true :gm :off
                                :world-file world-file :leave-out []
                                :run-id (str (gensym "appointments-"))})))))

(defn- action [run name] (first (filter #(= name (:name %)) (:actions run))))
(defn- act! [run actor name args] (resolve/resolve! run actor (action run name) args))
(defn- replayed? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))
(defn- tools [run world id]
  (set (map :name (a/for-role (:actions run) (:role (w/agent world id)) (positions/capabilities world id)))))
(defn- new-events [run before] (drop before (e/events run)))
(defn- recent [run world id]
  (str/join "\n" (map :content (prompt/agent-messages (:scenario run) world (e/events run) id
                                                      (assoc (:opts run) :event-window 1000)))))

(deftest tools-only-for-appointers
  (let [run (start)
        world (e/world run)]
    (try
      (doseq [id ["lord-claudeworth" "lady-claudeworth" "mrs-finch"]]
        (is (every? (tools run world id) [:appoint :dismiss :assign-bedroom]) id)
        (is (not (contains? (tools run world id) :change-post)) id))
      (doseq [id ["hale" "nellie" "bert" "daisy" "briggs"]]
        (is (not-any? (tools run world id) [:appoint :dismiss :assign-bedroom]) id))
      (is (contains? (set (map :name (a/for-role (:actions run) :gm #{}))) :change-post))
      (finally (e/stop-run run)))))

(deftest appointing-changes-the-post-for-the-two-only
  (let [calls (atom 0)
        run (start (constantly {:allowed true}) calls)
        before (count (e/events run))]
    (try
      (is (:ok (act! run "lady-claudeworth" :appoint {:who "nellie" :position "cook" :terms "£28 a year"})))
      (let [world (e/world run)
            events (new-events run before)
            change (first (filter #(= :people/post-changed (:type %)) events))]
        (is (= 1 @calls))
        (testing "role, post and situation change together"
          (is (= :cook (:role (w/agent world "nellie"))))
          (is (= {:position :cook :household "household" :terms "£28 a year" :employer "lady-claudeworth"}
                 (select-keys (positions/post world "nellie") [:position :household :terms :employer])))
          (is (= (prompts/render world "situations/appointed.md"
                                 {:by "Lady Claudeworth" :post "cook"
                                  :terms (prompts/render world "situations/appointed-terms.md" {:terms "£28 a year"})})
                 (:situation (w/agent world "nellie")))))
        (testing "only the two see it, wherever they are"
          (is (= #{"lady-claudeworth" "nellie"} (:visible-to change)))
          (is (not (w/visible-to? change "hale")))
          (is (str/includes? (recent run world "nellie") "appointed by Lady Claudeworth"))
          (is (not (str/includes? (recent run world "hale") "now holds the post of Cook"))))
        (is (= "Nellie now holds the post of Cook, on these terms: £28 a year; appointed by Lady Claudeworth."
               (n/describe change (n/names world)))))
      (testing "the bedroom is unchanged"
        (is (= "maids-room" (get-in (e/world run) [:state :bedrooms "nellie"]))))
      (testing "appointing someone to the post they hold, or yourself, is refused before the check"
        (is (str/includes? (:rejected (act! run "lady-claudeworth" :appoint {:who "nellie" :position "cook"})) "already holds"))
        (is (= "you cannot appoint or dismiss yourself"
               (:rejected (act! run "lady-claudeworth" :appoint {:who "lady-claudeworth" :position "housekeeper"}))))
        (is (:rejected (act! run "lady-claudeworth" :appoint {:who "nellie" :position "guest"})))
        (is (:rejected (act! run "lady-claudeworth" :appoint {:who "nellie" :position "duke"})))
        (is (= 1 @calls)))
      (is (replayed? run))
      (finally (e/stop-run run)))))

(deftest a-refusal-changes-nothing
  (let [run (start (constantly {:allowed false :reason refusal}) (atom 0))
        world (e/world run)]
    (try
      (is (= {:rejected refusal} (act! run "mrs-finch" :dismiss {:who "lady-claudeworth"})))
      (is (= {:rejected refusal} (act! run "mrs-finch" :appoint {:who "lord-claudeworth" :position "scullery-maid"})))
      (is (= (get-in world [:state :posts]) (get-in (e/world run) [:state :posts])))
      (is (= :countess (:role (w/agent (e/world run) "lady-claudeworth"))))
      (is (replayed? run))
      (finally (e/stop-run run))))
  (testing "a failed check rejects too"
    (let [run (start (fn [_] (throw (ex-info "provider failed" {}))) (atom 0))]
      (try
        (is (:rejected (act! run "mrs-finch" :dismiss {:who "daisy"})))
        (is (= :scullery-maid (:role (w/agent (e/world run) "daisy"))))
        (finally (e/stop-run run))))))

(deftest dismissal
  (let [run (start)]
    (try
      (is (:ok (act! run "mrs-finch" :dismiss {:who "daisy" :reason "idle"})))
      (let [world (e/world run)
            events (e/events run)]
        (is (= :none (:role (w/agent world "daisy"))))
        (is (= {:position :none :household nil :employer "mrs-finch"}
               (select-keys (positions/post world "daisy") [:position :household :employer])))
        (is (not (positions/household-member? world "daisy")))
        (is (nil? (get-in world [:state :bedrooms "daisy"])))
        (is (= (prompts/render world "situations/dismissed.md" {:by "Mrs Finch" :post "scullery maid"})
               (:situation (w/agent world "daisy"))))
        (is (every? #(= #{"mrs-finch" "daisy"} (:visible-to %))
                    (filter #(and (#{:people/post-changed :people/bedroom-assigned} (:type %)) (= "daisy" (get-in % [:data :id])) (:actor %)) events)))
        (is (str/includes? (recent run world "daisy") "Daisy no longer holds a post: dismissed by Mrs Finch."))
        (testing "someone with no post can't be dismissed again"
          (is (str/includes? (:rejected (act! run "mrs-finch" :dismiss {:who "daisy"})) "no post"))))
      (is (replayed? run))
      (finally (e/stop-run run)))))

(deftest assigning-bedrooms
  (let [calls (atom 0)
        run (start (constantly {:allowed true}) calls)]
    (try
      (is (:ok (act! run "lady-claudeworth" :assign-bedroom {:who "nellie" :bedroom "kitchen-box-room"})))
      (is (= "kitchen-box-room" (get-in (e/world run) [:state :bedrooms "nellie"])))
      (let [given (last (filter #(= :people/bedroom-assigned (:type %)) (e/events run)))]
        (is (= #{"lady-claudeworth" "nellie"} (:visible-to given)))
        (is (= "Lady Claudeworth has given Nellie the Box-room off the kitchen to sleep in."
               (n/describe given (n/names (e/world run))))))
      (testing "self is allowed, with no judge"
        (is (:ok (act! run "lady-claudeworth" :assign-bedroom {:who "lady-claudeworth" :bedroom "drawing-room"})))
        (is (= "drawing-room" (get-in (e/world run) [:state :bedrooms "lady-claudeworth"])))
        (is (zero? @calls)))
      (testing "structure: a home room, someone of the household, not where they already sleep"
        (is (:rejected (act! run "lady-claudeworth" :assign-bedroom {:who "nellie" :bedroom "general-store"})))
        (is (:rejected (act! run "lady-claudeworth" :assign-bedroom {:who "briggs" :bedroom "maids-room"})))
        (is (:rejected (act! run "lady-claudeworth" :assign-bedroom {:who "nellie" :bedroom "kitchen-box-room"}))))
      (is (replayed? run))
      (finally (e/stop-run run)))))

(deftest the-gms-change-post
  (let [run (start)]
    (try
      (is (:ok (act! run "gm" :change-post {:who "hale" :position "butler" :terms "for the season"})))
      (let [world (e/world run)
            change (last (filter #(= :people/post-changed (:type %)) (e/events run)))]
        (is (= :butler (:role (w/agent world "hale"))))
        (is (= "household" (:household (positions/post world "hale"))))
        (is (= #{"hale"} (:visible-to change))))
      (is (:ok (act! run "gm" :change-post {:who "hale" :position "none" :household ""})))
      (is (nil? (:household (positions/post (e/world run) "hale"))))
      (is (:rejected (act! run "gm" :change-post {:who "hale" :position "duke"})))
      (is (replayed? run))
      (finally (e/stop-run run)))))

(deftest the-check-sees-only-the-proposal
  (let [run (start)
        world (e/world run)]
    (try
      (let [request (post-check/request world "lady-claudeworth" {:who "nellie" :position "cook" :reason "she cooks well"} [])
            data (json/read-value (get-in request [:messages 1 :content]) json/keyword-keys-object-mapper)]
        (is (= #{:action :by :who :to :reason :setting} (set (keys data))))
        (is (= "appoint" (:action data)))
        (is (= #{:name :post :about :household} (set (keys (:by data))) (set (keys (:who data)))))
        (is (= "Cook" (get-in data [:to :post])))
        (is (= (get-in world [:state :setting]) (:setting data))))
      (let [data (json/read-value (get-in (post-check/request world "mrs-finch" {:who "daisy"} []) [:messages 1 :content])
                                  json/keyword-keys-object-mapper)]
        (is (= "dismiss" (:action data)))
        (is (not (contains? data :to))))
      (testing "a refusal needs a reason"
        (is (= {:allowed true} (post-check/check-answer {:allowed true})))
        (doseq [bad [{} {:allowed false} {:allowed false :reason " "} {:allowed "maybe"}]]
          (is (:error (post-check/check-answer bad)))))
      (is (= appointments/adjudicators (select-keys (get-in household/scenario [:adjudicators]) [:people/post-check])))
      (finally (e/stop-run run)))))

(deftest the-posts-rules-show-only-with-appointers
  (let [run (start)
        world (e/world run)]
    (try
      (is (str/includes? (rules/rules world) (prompts/render world "rules/sections/posts.md" {})))
      (let [none (update-in world [:state :positions] update-vals #(update % :capabilities disj :appoints))]
        (is (not (str/includes? (rules/rules none) (prompts/render none "rules/sections/posts.md" {})))))
      (testing "an appointer's position line says what they can do; others' don't"
        (is (str/includes? (rules/agent-brief world "mrs-finch")
                           "Your position: Cook. You live in. You can appoint people to posts, dismiss them and assign their bedrooms."))
        (is (not (str/includes? (rules/agent-brief world "nellie") "You can appoint"))))
      (finally (e/stop-run run)))))

(defn- offered? [run world id] (contains? (set (map :name (a/available (:actions run) world id))) :take-leave))

(deftest the-dismissed-take-leave
  (let [run (start)]
    (try
      (testing "nobody with a post, or never dismissed, is offered it"
        (is (not (offered? run (e/world run) "daisy"))))
      (is (:ok (act! run "mrs-finch" :dismiss {:who "daisy"})))
      (let [world (e/world run)]
        (is (positions/dismissed? world "daisy"))
        (is (offered? run world "daisy"))
        (testing "from anywhere: the scullery, not the meeting place"
          (is (= "scullery" (:location (w/agent world "daisy")))))
        (testing "no return time"
          (is (str/includes? (:rejected (act! run "daisy" :take-leave {:return-date "1904-10-16" :return-time "09:00"}))
                             "without a return time")))
        (testing "not with their movement disabled"
          @(e/afflict! run "daisy" {:faculty :movement :level :disabled})
          (is (str/includes? (:rejected (act! run "daisy" :take-leave {})) "can't leave"))
          @(e/afflict! run "daisy" {:faculty :movement :level :normal})))
      (let [before (count (e/events run))]
        (is (:ok (act! run "daisy" :take-leave {})))
        (let [world (e/world run)
              departed (first (filter #(= :people/departed (:type %)) (new-events run before)))]
          (is (= :away (:status (w/agent world "daisy"))))
          (is (nil? (:location (w/agent world "daisy"))))
          (is (= {:id "daisy" :reason "takes leave" :towards "elsewhere" :off-map? true} (:data departed)))
          (is (not-any? #(= :calendar/added (:type %)) (new-events run before)))))
      (is (replayed? run))
      (finally (e/stop-run run)))))

(deftest a-dismissed-contact-goes-home-and-can-be-sent-for-again
  (let [run (start)]
    (try
      (is (:ok (act! run "mrs-finch" :dismiss {:who "daisy"})))
      (let [world (w/apply-event (e/world run) {:type :contacts/made
                                                :data {:id "contact-1" :created 1 :agent-id "daisy" :line "scullery maid seeking a place"
                                                       :based "a cottage at Ely" :known-to #{"mrs-finch"}}})
            events (visits/dismissed-leave-events world "daisy")
            after (reduce w/apply-event world events)]
        (is (= "a cottage at Ely" (get-in (first (filter #(= :people/departed (:type %)) events)) [:data :towards])))
        (is (= :away (:status (w/agent after "daisy"))))
        (is (some? (get-in after [:state :contacts "contact-1"])) "the contact remains, to send for again"))
      (finally (e/stop-run run)))))

(deftest someone-with-no-post-was-not-dismissed
  (let [world (e/world (doto (start) e/stop-run))
        unplaced (w/apply-event world (positions/post-changed world "hale" :none {:household nil}))]
    (is (not (positions/dismissed? unplaced "hale")))
    (is (not (positions/dismissed? world "nellie")))))

(deftest visitors-and-callers-are-not-appointed-or-dismissed
  (let [calls (atom 0)
        run (start (constantly {:allowed true}) calls)]
    (try
      (let [world (e/world run)
            caller (w/apply-event world (positions/post-changed world "nellie" :caller {:household nil}))
            guest (w/apply-event world (positions/post-changed world "nellie" :guest {:household nil}))]
        (testing "someone sent for is engaged, not appointed"
          (is (str/includes? (appointments/appoint-reason caller "mrs-finch" {:who "nellie" :position "cook"}) "use engage"))
          (is (str/includes? (appointments/dismiss-reason caller "mrs-finch" {:who "nellie"}) "visitor")))
        (testing "a guest's visit isn't a post"
          (is (str/includes? (appointments/appoint-reason guest "mrs-finch" {:who "nellie" :position "cook"}) "visitor"))
          (is (str/includes? (appointments/dismiss-reason guest "mrs-finch" {:who "nellie"}) "visitor"))))
      (testing "the GM can't make anyone the GM"
        (is (= "nobody can be made the GM" (:rejected (act! run "gm" :change-post {:who "hale" :position "gm"})))))
      (is (zero? @calls))
      (finally (e/stop-run run)))))
