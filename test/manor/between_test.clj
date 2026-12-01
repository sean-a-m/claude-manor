(ns manor.between-test
  "What lies between two places (manor.core.between, docs/between-design.md)
  on test/fixtures/between.edn: a gate between the yard and the passage,
  nothing between the passage and the hall, a door between the hall and the
  chamber, and a window between the chamber and the garden, which no route
  joins."
  (:require [clojure.edn :as edn]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [hiccup2.core :as h]
            [jsonista.core :as json]
            [manor.actions :as a]
            [manor.core.between :as between]
            [manor.core.items :as items]
            [manor.core.items.work :as item-work]
            [manor.core.space :as space]
            [manor.core.spawn :as spawn]
            [manor.core.worldfile :as wf]
            [manor.engine :as e]
            [manor.engine.prompt :as prompt]
            [manor.engine.resolve :as resolve]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.judging.activity-check :as activity-check]
            [manor.judging.item-actions :as item-actions]
            [manor.judging.scene :as item-judge]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.ruleset.actions :as ruleset-actions]
            [manor.ruleset.rules :as rules]
            [manor.test-support :as support]
            [manor.tools.scene-inspect :as inspect]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def world-file "test/fixtures/between.edn")

(defn- start []
  (e/start-run :household {:llm :mock :offline? true :test? true :gm :off
                           :world-file world-file :leave-out []
                           :run-id (str (gensym "between-"))}))

(defn- problems-of [wf] (str/join "\n" (wf/problems wf)))

(deftest the-world-file-is-checked
  (let [good (wf/read-file world-file)]
    (is (empty? (wf/problems good)))
    (testing "two places that no route joins are allowed"
      (is (nil? (space/route (reduce w/apply-event (w/new-world) (space/init-events (wf/->space good)))
                             "chamber" "garden"))))
    (testing "the id is unique among records"
      (is (str/includes? (problems-of (update good :between conj (assoc (first (:between good)) :places ["hall" "chamber"])))
                         "between \"yard-gate\" is defined 2 times")))
    (testing "the id is not a place's, an item's or a person's"
      (is (str/includes? (problems-of (assoc-in good [:between 0 :id] "hall"))
                         "between \"hall\": the id is also a place's"))
      (is (str/includes? (problems-of (-> good
                                          (assoc :items [{:id "lantern" :name "Lantern" :place "yard" :desc "A lantern."}])
                                          (assoc-in [:between 0 :id] "lantern")))
                         "between \"lantern\": the id is also an item's"))
      (is (str/includes? (problems-of (assoc-in good [:between 0 :id] "wren"))
                         "between \"wren\": the id is also a person's"))
      (is (str/includes? (problems-of (assoc-in good [:between 0 :id] "gm"))
                         "between \"gm\": the id is also a person's")))
    (testing "two different places that exist"
      (is (str/includes? (problems-of (assoc-in good [:between 0 :places] ["yard" "moat"]))
                         "between \"yard-gate\": unknown location \"moat\""))
      (is (str/includes? (problems-of (assoc-in good [:between 0 :places] ["yard" "yard"]))
                         "between \"yard-gate\": :places needs two different locations"))
      (is (str/includes? (problems-of (assoc-in good [:between 0 :places] ["yard"]))
                         "between \"yard-gate\": {:places")))
    (testing "name, description and aspects within an item's limits"
      (doseq [[k v] [[:name ""] [:name (apply str (repeat 61 "x"))] [:desc ""] [:desc (apply str (repeat 401 "x"))]
                     [:aspects {:state ""}] [:aspects {:a "1" :b "2" :c "3" :d "4" :e "5"}] [:aspects {:State "x"}]]]
        (is (str/includes? (problems-of (assoc-in good [:between 0 k] v)) (str "between \"yard-gate\": {" k))
            (pr-str k v)))
      (is (str/includes? (problems-of (assoc-in good [:between 0 :aspects] {:stock "hay"}))
                         "between \"yard-gate\": it isn't a container")))
    (testing "nothing else on a record"
      (is (str/includes? (problems-of (assoc-in good [:between 0 :shut?] true))
                         "between \"yard-gate\": {:shut?"))
      (is (str/includes? (problems-of (update-in good [:between 0] dissoc :desc))
                         "between \"yard-gate\": {:desc")))
    (testing "an id of the usual form"
      (is (str/includes? (problems-of (assoc-in good [:between 0 :id] "Yard Gate"))
                         "between \"Yard Gate\": {:id")))))

(deftest records-in-the-world
  (let [run (start)]
    (try
      (let [world (e/world run)]
        (testing "held by id, with :places sorted"
          (is (= {:id "yard-gate" :places ["passage" "yard"] :name "Yard gate"
                  :desc "A heavy oak gate in the wall between the yard and the passage."
                  :aspects {:state "barred"}}
                 (between/record world "yard-gate")))
          (is (= ["chamber" "garden"] (:places (between/record world "chamber-window")))))
        (testing "of: the records between two places, either way round"
          (is (= ["yard-gate"] (map :id (between/of world "yard" "passage"))))
          (is (= ["yard-gate"] (map :id (between/of world "passage" "yard"))))
          (is (empty? (between/of world "passage" "hall"))))
        (testing "at: the records with a place as one of their two, in id order"
          (is (= ["chamber-door" "chamber-window"] (map :id (between/at world "chamber"))))
          (is (= ["chamber-window"] (map :id (between/at world "garden"))))
          (is (empty? (between/at world "nowhere"))))
        (testing "aspects change by event, and a record with none left has none"
          (let [changed (w/apply-event world {:type :between/aspects-changed
                                              :data {:id "yard-gate" :aspects {:state "open" :hinge "creaking"}}})
                cleared (w/apply-event changed {:type :between/aspects-changed
                                                :data {:id "yard-gate" :removed [:state :hinge]}})]
            (is (= {:state "open" :hinge "creaking"} (:aspects (between/record changed "yard-gate"))))
            (is (not (contains? (between/record cleared "yard-gate") :aspects)))
            (is (= world (w/apply-event world {:type :between/aspects-changed :data {:id "moat" :aspects {:state "x"}}})))))
        (testing "a record added mid-run"
          (e/emit! run [{:type :between/added
                         :data {:between {:id "hall-screen" :places ["passage" "hall"] :name "Screen"
                                          :desc "A carved wooden screen."}}}
                        {:type :between/aspects-changed :data {:id "chamber-door" :aspects {:lock "locked"}}}])
          (is (= ["hall" "passage"] (:places (between/record (e/world run) "hall-screen")))))
        (testing "replay reproduces the world"
          (is (= (e/world run) (w/replay (store/read-events (:dir run))))))
        (testing "export writes the live records back, the file's first, in its order"
          (let [start (wf/read-file world-file)
                exported (wf/export (e/world run) start)]
            (is (= ["yard-gate" "chamber-door" "chamber-window" "hall-screen"] (map :id (:between exported))))
            (is (= {:lock "locked"} (:aspects (second (:between exported)))))
            (is (empty? (wf/problems exported)))
            (is (= exported (edn/read-string (wf/->edn-string exported))))
            (is (= (:between (wf/export world start))
                   (mapv #(update % :places (comp vec sort)) (:between start)))))))
      (finally (e/stop-run run)))))

(deftest a-world-without-records-has-none
  (let [world (reduce w/apply-event (w/new-world) (space/init-events (wf/->space (wf/read-file "test/fixtures/hamlet.edn"))))]
    (is (empty? (between/all world)))
    (is (not (contains? (:space world) :between)))
    (is (not (contains? (wf/export world (wf/read-file "test/fixtures/hamlet.edn")) :between)))))

;; ---------------------------------------------------------------------------
;; Seen from both places (phase 2)

(defn- action [run n] (first (filter #(= n (:name %)) (:actions run))))

(defn- walked
  "The world after `actor` walks to `to`, applied purely."
  [run world actor to]
  (let [walk (action run :walk)]
    (is (nil? (a/check walk world actor {:to to})))
    (reduce w/apply-event world (a/effect-events walk world actor {:to to}))))

(defn- at [world id place] (w/apply-event world {:type :agent/placed :data {:id id :to place}}))

(def gate {:id "yard-gate" :name "Yard gate"
           :desc "A heavy oak gate in the wall between the yard and the passage."
           :aspects {:state "barred"}})

(deftest seen-from-both-places
  (let [run (start)]
    (try
      (let [world (e/world run)
            here (fn [world id] (get-in (prompt/agent-view (:scenario run) world id) [:location :here]))]
        (testing "from each of its two places, with the other as :to"
          (is (= [(assoc gate :to "yard")] (:between (here world "wren"))))
          (is (= [(assoc gate :to "passage")] (:between (here (at world "wren" "yard") "wren")))))
        (testing "every record of a place, in id order, a record with no aspects showing none"
          (is (= [{:id "chamber-door" :name "Chamber door" :desc "A panelled door with an iron lock." :to "hall"}
                  {:id "chamber-window" :name "Chamber window" :desc "A leaded casement looking onto the garden."
                   :aspects {:state "shuttered"} :to "garden"}]
                 (:between (here (at world "wren" "chamber") "wren")))))
        (testing "a record joining places no route joins is seen from both"
          (is (= ["chamber-window"] (map :id (:between (here (at world "wren" "garden") "wren"))))))
        (testing "a place with none has no :between at all"
          (is (not (contains? (here (at world "wren" "pantry") "wren") :between))))
        (testing "aspects as they are now"
          (let [changed (w/apply-event world {:type :between/aspects-changed :data {:id "yard-gate" :aspects {:state "open"}}})]
            (is (= {:state "open"} (:aspects (first (:between (here changed "wren"))))))))
        (testing "the walk reply shows the same as the view"
          (let [walked-in (walked run world "wren" "yard")]
            (is (= (here walked-in "wren") (:here (ruleset-actions/arrival walked-in "wren"))))
            (is (= [(assoc gate :to "passage")] (get-in (ruleset-actions/arrival walked-in "wren") [:here :between])))))
        (testing "someone who can't see is shown none"
          (is (= {:id "hall" :name "Hall"} (here world "moss")))
          (let [in-the-chamber (walked run world "moss" "chamber")]
            (is (seq (between/at in-the-chamber "chamber")))
            (is (= {:id "chamber" :name "Chamber"} (:here (ruleset-actions/arrival in-the-chamber "moss"))))))
        (testing "the operator's inspector shows them on a place"
          (let [page (str (h/html (inspect/fragment {:world world :events [] :scenario {}} [] "place" "chamber")))]
            (doseq [text ["Chamber door" "chamber-door" "Chamber window" "shuttered" "data-id=\"garden\""]]
              (is (str/includes? page text) text)))
          (is (str/includes? (str (h/html (inspect/fragment {:world world :events [] :scenario {}} [] "place" "hall")))
                             "Chamber door"))
          (is (not (str/includes? (str (h/html (inspect/fragment {:world world :events [] :scenario {}} [] "place" "pantry")))
                                  "Between here")))))
      (finally (e/stop-run run)))))

(deftest a-world-without-records-shows-none
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :gm :off
                                     :run-id (str (gensym "between-none-"))})]
    (try
      (let [world (e/world run)]
        (doseq [id (map :id (w/active-agents world))
                :when (space/location-of world id)]
          (is (not (contains? (get-in (prompt/agent-view (:scenario run) world id) [:location :here]) :between)) id)))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Changed by what people do (phase 4): the scene judge shows a place's records
;; and may change their aspects through `changes`, as the place's.

(defn- judging-run
  "A run on the fixture whose judge answers with `judge-fn` (given the ctx),
  every other model call passing."
  [judge-fn]
  (e/start-run :household {:llm :mock :offline? true :test? true :gm :off
                           :world-file world-file :leave-out []
                           :run-id (str (gensym "between-judged-"))
                           :llm-impl (llm/mock (fn [ctx]
                                                 (case (:role ctx)
                                                   :judge (judge-fn ctx)
                                                   :adjudicator {:tool :check-activity :args {:allowed true}}
                                                   {:tool :pass})))}))

(defn- scene-json [request]
  (let [content (get-in request [:messages 1 :content])
        from (+ (str/index-of content "```json\n") 8)]
    (json/read-value (subs content from (str/index-of content "\n```" from)) json/keyword-keys-object-mapper)))

(defn- judge-says [changes]
  {:tool :judge :args {:summary "Done." :changes changes}})

(defn- act! [run actor on doing]
  (resolve/resolve! run actor item-actions/act-on {:on [on] :doing doing}))

(deftest the-judge-is-shown-the-records-of-the-place
  (let [run (start)]
    (try
      (let [world (e/world run)
            job (item-work/act-job world "wren" {:on ["moss"] :doing "barring the gate"})
            request (item-judge/judge-request (:scenario run) world job {:minutes 0 :luck 50 :recent []})]
        (testing "under the place's between, as the view shows them"
          (is (= [(assoc gate :to "yard")] (:between (:place (scene-json request))))))
        (testing "and its instructions say what they are"
          (is (str/includes? (get-in request [:messages 0 :content])
                             (prompts/render world "judges/scene-between.md" {}))))
        (testing "they are judged things, marked, the place's alone"
          (is (= [(assoc gate :between? true)] (filter :between? (item-work/judged-things world job))))
          (is (empty? (filter :between? (item-work/judged-things world (assoc job :place "pantry"))))))
        (testing "jobs on either side of a record are not judged together"
          (is (contains? (item-work/job-scope world job) [:between "yard-gate"]))
          (is (contains? (item-work/job-scope world (assoc job :place "yard" :actor "moss")) [:between "yard-gate"])))
        (testing "the activity check sees them as part of the place"
          (is (= [(assoc gate :to "yard")] (get-in (activity-check/room world "wren") [:place :between])))
          (is (not (contains? (:place (activity-check/room (at world "wren" "pantry") "wren")) :between))))
        (testing "a place without records shows none"
          (let [pantry (item-judge/judge-request (:scenario run) world (assoc job :place "pantry") {:minutes 0 :luck 50 :recent []})]
            (is (not (contains? (:place (scene-json pantry)) :between))))))
      (finally (e/stop-run run)))))

(deftest a-world-without-records-judges-as-before
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :gm :off
                                     :run-id (str (gensym "between-none-judge-"))})]
    (try
      (let [world (e/world run)
            id (first (keep #(when (space/location-of world (:id %)) (:id %)) (w/active-agents world)))
            job (item-work/act-job world id {:on [] :doing "looking about"})
            request (item-judge/judge-request (:scenario run) world job {:minutes 0 :luck 50 :recent []})
            template (prompts/render world "judges/scene.md"
                                     {:between "" :advised-aspect items/advised-aspect :max-aspects items/max-aspects
                                      :max-made items/max-made :max-impediments items/max-impediments
                                      :max-summary items/max-summary :max-desc items/max-desc :max-detail items/max-detail})]
        (is (= template (item-judge/judge-instructions world)) "no paragraph about records")
        (is (not (contains? (:place (scene-json request)) :between)))
        (is (empty? (filter :between? (item-work/judged-things world job))))
        (is (not (str/includes? (rules/rules world) (prompts/render world "rules/sections/things-between.md" {})))))
      (finally (e/stop-run run)))))

(deftest an-act-changes-a-record-from-either-side
  (let [said (atom [])
        answers (atom [(judge-says [{:thing "yard-gate" :aspect "state" :value "unbarred and ajar"}])
                       (judge-says [{:thing "yard-gate" :aspect "state" :value "barred"}
                                    {:thing "yard-gate" :aspect "hinge" :value "creaking"}])
                       (judge-says [{:thing "yard-gate" :aspect "hinge" :value ""}])])
        run (judging-run (fn [ctx] (swap! said conj (:job ctx)) (let [a (first @answers)] (swap! answers rest) a)))]
    (try
      @(e/place! run "moss" "passage")
      @(e/spawn! run {:role :footman :name "Fenn" :location "yard"})
      (testing "from the passage"
        (is (:ok (act! run "wren" "moss" "lifting the bar from the yard gate")))
        (is (= {:state "unbarred and ajar"} (:aspects (between/record (e/world run) "yard-gate"))))
        (let [acted (last (filter #(= :person/acted-on (:type %)) (e/events run)))]
          (is (= [{:between "yard-gate" :aspect :state :from "barred" :to "unbarred and ajar"}] (get-in acted [:data :changes])))
          (is (= #{"wren" "moss"} (set (:visible-to acted))) "seen by whoever sees the act")
          (is (str/includes? (n/describe acted (n/names (e/world run))) "(Yard gate: unbarred and ajar)."))))
      (testing "someone on the other side gets no line of it, and sees the record as it now is"
        (let [acted (last (filter #(= :person/acted-on (:type %)) (e/events run)))]
          (is (not (contains? (set (:visible-to acted)) "fenn")))
          (is (= "unbarred and ajar" (get-in (first (get-in (prompt/agent-view (:scenario run) (e/world run) "fenn") [:location :here :between]))
                                             [:aspects :state])))))
      (testing "from the yard, with an aspect added"
        @(e/place! run "moss" "yard")
        (is (:ok (act! run "moss" "fenn" "barring the gate again")))
        (is (= "yard" (:place (last @said))))
        (is (= {:state "barred" :hinge "creaking"} (:aspects (between/record (e/world run) "yard-gate")))))
      (testing "an aspect removed"
        (is (:ok (act! run "fenn" "moss" "oiling the hinge")))
        (is (= {:state "barred"} (:aspects (between/record (e/world run) "yard-gate")))))
      (testing "replay reproduces the world"
        (is (= (e/world run) (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))

(deftest a-record-not-at-the-place-is-refused-and-asked-again
  (let [calls (atom 0)
        run (judging-run (fn [_]
                           (swap! calls inc)
                           (if (= 1 @calls)
                             (judge-says [{:thing "chamber-door" :aspect "lock" :value "forced"}])
                             (judge-says [{:thing "yard-gate" :aspect "state" :value "open"}]))))]
    (try
      @(e/place! run "moss" "passage")
      (is (:ok (act! run "wren" "moss" "forcing the chamber door")))
      (is (= 2 @calls) "refused once, then answered")
      (let [world (e/world run)
            refusal (->> (store/read-llm (:dir run)) (filter #(= "judge" (:agent %))) first :replies first :content)]
        (is (str/includes? refusal "you may change only these things: passage, yard-gate"))
        (is (str/includes? refusal "not chamber-door"))
        (is (nil? (:aspects (between/record world "chamber-door"))))
        (is (= {:state "open"} (:aspects (between/record world "yard-gate")))))
      (finally (e/stop-run run)))))

(deftest a-record-keeps-its-limits
  (let [run (start)]
    (try
      (let [world (e/world run)
            job (item-work/act-job world "wren" {:on ["moss"] :doing "chalking on the gate"})
            answer #(item-judge/judgement {:tool-calls [{:id "j" :name "judge" :arguments {:summary "x" :changes %}}]}
                                          world (item-work/judged-things world job) nil job)]
        (is (str/includes? (:error (answer [{:thing "yard-gate" :aspect "stock" :value "hay"}])) "isn't a container"))
        (is (str/includes? (:error (answer (for [k ["a" "b" "c" "d"]] {:thing "yard-gate" :aspect k :value "x"})))
                           "would have 5 aspects"))
        (is (str/includes? (:error (answer [{:thing "yard-gate" :aspect "Bad Key" :value "x"}])) "an aspect's key"))
        (is (= [{:between "yard-gate" :aspect :state :from "barred" :to nil}]
               (:changes (:verdict (answer [{:thing "yard-gate" :aspect "state" :value ""}]))))))
      (finally (e/stop-run run)))))

(deftest a-work-changes-a-record
  (let [run (judging-run (fn [{:keys [job]}]
                           (when-not (:act? job) (judge-says [{:thing "chamber-door" :aspect "lock" :value "mended"}]))))
        spend-time (action run :spend-time)]
    (try
      @(e/place! run "wren" "hall")
      (testing "a record is not named in on: it is judged with the place"
        (is (str/includes? (a/check spend-time (e/world run) "wren" {:on ["chamber-door"] :doing "mending the lock" :hours 0.5})
                           "is not a thing to name")))
      (is (:ok (resolve/resolve! run "wren" spend-time {:on ["hall"] :doing "mending the lock of the chamber door" :hours 0.5})))
      (e/auto! run 1)
      (is (= :idle (e/wait-idle run 60000)))
      (let [world (e/world run)
            done (last (filter #(= :item/work-done (:type %)) (e/events run)))]
        (is (= [{:between "chamber-door" :aspect :lock :from nil :to "mended"}] (get-in done [:data :changes])))
        (is (= {:lock "mended"} (:aspects (between/record world "chamber-door"))))
        (is (= world (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))

(deftest ids-made-in-a-run-step-around-records
  (let [run (start)]
    (try
      (let [world (e/world run)]
        (is (= "yard-gate-2" (spawn/unique-id world "yard-gate")))
        (is (= "yard-gate-2" (items/fresh-id world "Yard gate")))
        (is (= "yard-gate already exists" (a/check (action run :add-location) world "gm" {:id "yard-gate" :name "Gate"}))))
      (finally (e/stop-run run)))))
