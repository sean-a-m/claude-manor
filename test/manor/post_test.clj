(ns manor.post-test
  "The stopgap post (manor.features.post): the postmistress `dispatch`es a
  letter handed to her at the post office, and it leaves the map. On the
  test-owned visits world (test/fixtures/visits.edn), whose postmistress
  takes the catalogue's capabilities."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.io.store :as store]
            [manor.core.items :as items]
            [manor.features.post :as post]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.ruleset :as ruleset]
            [manor.ruleset.mock :as mock]
            [manor.ruleset.rules :as rules]
            [manor.scenarios.claudeworth :as cw]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(defn- start []
  (e/start-run :claudeworth {:test? true :llm :mock :offline? true :gm :off :max-cost 0.20
                             :world-file "test/fixtures/visits.edn" :run-id (str (gensym "post-"))}))

(defn- action [run tool] (first (filter #(= tool (:name %)) (:actions run))))

(defn- fate
  "The fate of something posted `to`, as `world` words it."
  [world to]
  (prompts/render world "docs/post/fate.md" {:to to}))

(defn- check [run actor args]
  (let [spec (action run :dispatch)
        decoded (a/decode-args spec args)]
    (or (:error decoded) (a/check spec (e/world run) actor (:args decoded)))))

(def letters
  "Hale's letter in an envelope, which Mrs Bell holds."
  [{:id "envelope" :name "Envelope" :desc "A plain envelope." :custodian "mrs-bell" :container :closed}
   {:id "letter" :name "Letter to his mother" :desc "Hale's fortnightly letter." :in "envelope"}
   {:id "hat" :name "Hat" :desc "Hale's hat." :custodian "hale"}])

(defn- at-counter!
  "Mrs Bell and Hale at the post office, by the GM's route tool."
  [run]
  (e/emit! run (for [id ["mrs-bell" "hale"]]
                 {:type :agent/moved :actor id :data {:from (get-in (e/world run) [:agents id :location]) :to "post-office"}})))

(deftest dispatching-a-letter
  (let [run (start)]
    (try
      (e/emit! run (items/init-events letters))
      (testing "away from the counter she can't send it"
        (e/emit! run [{:type :agent/moved :actor "mrs-bell" :data {:from "postmistress-room" :to "postmistress-room"}}])
        (is (not (post/can-dispatch? (e/world run) "mrs-bell")))
        (is (str/includes? (check run "mrs-bell" {:item "envelope" :to "Dudley"}) "only at the post office")))
      (at-counter! run)
      (let [world (e/world run)]
        (testing "the postmistress has the tool at her counter, holding something; nobody else does"
          (is (= "post-office" (get-in world [:agents "mrs-bell" :location])))
          (is (post/applies? world))
          (is (post/can-dispatch? world "mrs-bell"))
          (is (not (post/can-dispatch? world "hale")))
          (is (not (a/allowed? (action run :dispatch) :secretary #{})))
          (let [line (fn [who] (map :name (ruleset/speaking-actions (:actions run) world who {:members ["mrs-bell" "hale"]})))]
            (is (some #{:dispatch} (line "mrs-bell")))
            (is (not-any? #{:dispatch} (line "hale")))))
        (testing "refusals"
          (is (str/includes? (check run "mrs-bell" {:item "letter" :to "Dudley"}) "not carrying"))
          (is (str/includes? (check run "mrs-bell" {:item "hat" :to "Dudley"}) "not carrying"))
          (is (some? (check run "mrs-bell" {:item "envelope"})))
          (is (str/includes? (check run "mrs-bell" {:item "envelope" :to "Dudley" :from "nobody"}) "`from`"))))
      (testing "sent: the envelope and the letter in it leave the map, with a fate"
        (is (nil? (check run "mrs-bell" {:item "envelope" :to "Mrs Hale, Dudley"})))
        (let [spec (action run :dispatch)
              names (n/names (e/world run))
              evs (a/effect-events spec (e/world run) "mrs-bell" {:item "envelope" :to "Mrs Hale, Dudley"})]
          (e/emit! run evs)
          (let [after (e/world run)
                [ev] (filter #(= :post/dispatched (:type %)) (e/events run))]
            (is (= #{"mrs-bell" "hale" "lord-claudeworth"} (:visible-to ev)) "everyone at the counter")
            (is (nil? (items/item after "envelope")))
            (is (nil? (items/item after "letter")))
            (is (= (fate after "Mrs Hale, Dudley") (get-in after [:items-gone "envelope" :fate])))
            (testing "kept as a record for a later postal system"
              (let [r (get (post/records after) "post-1")]
                (is (= {:id "post-1" :to "Mrs Hale, Dudley" :clerk "mrs-bell" :at "post-office" :status :sent}
                       (select-keys r [:id :to :clerk :at :status])))
                (is (= "Hale's fortnightly letter." (get-in r [:inside 0 :desc])))
                (is (= "envelope" (get-in r [:item :id])))
                (is (nil? (get-in r [:item :custodian])))))
            (is (contains? (:items-gone after) "letter"))
            (is (empty? (items/held-by after "mrs-bell")))
            (is (not (post/can-dispatch? after "mrs-bell")) "nothing left to send")
            (is (= (str "Mrs Bell sends off the Envelope: " (fate after "Mrs Hale, Dudley") ".") (n/describe ev names)))
            (is (= (prompts/render after "docs/post/reply.md" {:to "Mrs Hale, Dudley"})
                   ((:reply spec) after "mrs-bell" {:to "Mrs Hale, Dudley"})))
            (is (= after (w/replay (store/read-events (:dir run)))) "replay"))))
      (testing "the rules say how posting works"
        (is (str/includes? (rules/rules (e/world run)) (prompts/render (e/world run) "rules/sections/post.md" {}))))
      (finally (e/stop-run run)))))

(deftest dispatching-part-of-a-lot
  (testing "part of a carried lot is sent off through the portion judge's mock; the rest stays carried"
    (let [run (start)]
      (try
        (e/emit! run (items/init-events [{:id "stamps" :name "Postage stamps" :desc "Penny stamps." :custodian "mrs-bell"
                                          :aspects {:amount "5 × one"}}]))
        (at-counter! run)
        (let [{:keys [reply]} (resolve/run-query! run "mrs-bell" (action run :dispatch)
                                                  {:item "stamps" :to "Mrs Hale, Dudley" :amount "two"})
              after (e/world run)
              [ev] (filter #(= :post/dispatched (:type %)) (e/events run))]
          (is (= "postage-stamps" (get-in ev [:data :item])) "the part, a fresh id from its name")
          (is (= "2 × one" (get-in ev [:data :amount])))
          (is (= (str "Mrs Bell sends off the Postage stamps (2 × one): " (fate after "Mrs Hale, Dudley") ".")
                 (n/describe ev (n/names after))))
          (is (nil? (items/item after "postage-stamps")))
          (is (= {:custodian "mrs-bell" :aspects {:amount "3 × one"}} (select-keys (items/item after "stamps") [:custodian :aspects])))
          (is (and (str/includes? reply "postage-stamps") (str/includes? reply "sent off")
                   (str/includes? reply (prompts/render after "docs/items/portion/left.md"
                                                        {:id "stamps" :amount "3 × one" :where "you have it"}))))
          (is (str/ends-with? reply (prompts/render after "docs/post/reply.md" {:to "Mrs Hale, Dudley"}))
              "dispatch's own reply follows")
          (is (= after (w/replay (store/read-events (:dir run))))))
        (finally (e/stop-run run))))))

(deftest no-post-without-a-post-office
  (testing "the test palace has no post office: no rules section, no tool offered"
    (let [run (e/start-run :palace-pack {:test? true :llm :mock :offline? true :gm :off
                                         :run-id (str (gensym "post-palace-"))})]
      (try
        (is (not (post/applies? (e/world run))))
        (is (not (str/includes? (rules/rules (e/world run)) (prompts/render (e/world run) "rules/sections/post.md" {}))))
        (finally (e/stop-run run))))))

(deftest posting-through-turns
  (testing "in a mock turn: Hale hands his letter over, and Mrs Bell dispatches it"
    (let [day {"hale" {"20:00" [[:give {:item "hales-letter" :to "mrs-bell"}] [:pass {}]]}
               "mrs-bell" {"20:30" [[:dispatch {:item "hales-letter" :to "Mrs Hale, Dudley" :from "hale"}] [:pass {}]]}}
          run (with-redefs [e/load-scenario (constantly (assoc cw/scenario :mock-policy #(mock/scripted-policy day %)))]
                (start))]
      (try
        (e/emit! run (concat (items/init-events [{:id "hales-letter" :name "Letter to Dudley" :desc "Hale's letter." :custodian "hale"}])
                             (for [id ["mrs-bell" "hale"]]
                               {:type :agent/moved :actor id :data {:from (get-in (e/world run) [:agents id :location]) :to "post-office"}})))
        (e/auto! run 2)
        (is (= :idle (e/wait-idle run 60000)))
        (let [world (e/world run)]
          (is (= ["hales-letter"] (map #(get-in % [:data :item]) (filter #(= :post/dispatched (:type %)) (e/events run)))))
          (is (nil? (items/item world "hales-letter")))
          (is (= (fate world "Mrs Hale, Dudley") (get-in world [:items-gone "hales-letter" :fate])))
          (is (= {:from "hale" :status :sent :round 2} (select-keys (get (post/records world) "post-1") [:from :status :round])))
          (is (= world (w/replay (store/read-events (:dir run))))))
        (finally (e/stop-run run))))))
