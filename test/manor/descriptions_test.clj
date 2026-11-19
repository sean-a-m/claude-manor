(ns manor.descriptions-test
  "Descriptions that change (docs/archived/descriptions-design.md): the scene judge's
  `redescribed`, its checks and the work-target refusal; the place reviewer
  after works and on the GM's request; replay. The hamlet world (a hall with
  a detail) and the test household (works moving the piano)."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.io.store :as store]
            [manor.mechanics.items :as items]
            [manor.mechanics.items.judge :as item-judge]
            [manor.mechanics.items.place-review :as place-review]
            [manor.mechanics.items.work :as item-work]
            [manor.mechanics.space :as space]
            [manor.narrate :as n]
            [manor.ruleset.mock :as mock]
            [manor.scenarios.household :as household]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)
(use-fixtures :each (partial support/with-structured-attempts 4))

(defn- judge-says [args]
  {:tool-calls [{:id "j1" :name "judge" :arguments (json/write-value-as-string args)}]})

(defn- start-hamlet []
  (e/start-run :hamlet {:llm :mock :test? true :run-id (str (gensym "descriptions-"))}))

(deftest the-judge-rewrites-descriptions
  (let [run (start-hamlet)
        world (e/world run)
        job {:items ["hall" "clock"] :place "hall" :actor "ben"}
        things (item-work/judged-things world job)
        judge #(item-judge/judgement (judge-says (assoc % :summary "Done.")) world things nil job)]
    (try
      (testing "the place's desc and detail, and a focus thing's desc, with the old text kept"
        (let [v (:verdict (judge {:redescribed [{:thing "hall" :detail "Coats on pegs and a new Turkey rug."}
                                                {:thing "clock" :desc "A tall oak clock with a new brass face."}]}))]
          (is (= [{:place "hall" :detail "Coats on pegs and a new Turkey rug."
                   :was {:detail "Coats on pegs, a worn rug, and a smell of pipe smoke."}}
                  {:item "clock" :desc "A tall oak clock with a new brass face."
                   :was {:desc "A tall oak clock that strikes the hours."}}]
                 (:redescribed v)))
          (let [done (item-work/work-done world (assoc job :id "job-1") {:minutes 30} v)
                after (w/apply-event world done)]
            (is (= "Coats on pegs and a new Turkey rug." (:detail (space/location after "hall"))))
            (is (= "A small hall." (:desc (space/location after "hall"))))
            (is (= "A tall oak clock with a new brass face." (:desc (items/item after "clock"))))
            (is (= "Grandfather clock" (:name (items/item after "clock"))) "never renamed"))))
      (testing "unchanged text is no rewrite"
        (is (nil? (:redescribed (:verdict (judge {:redescribed [{:thing "hall" :desc "A small hall."}]}))))))
      (testing "refused: things not worked on, twice, a thing's detail, nothing given"
        (is (str/includes? (:error (judge {:redescribed [{:thing "umbrella" :desc "A green umbrella."}]}))
                           "only the place or the things worked on: hall, clock; not umbrella"))
        (is (str/includes? (:error (judge {:redescribed [{:thing "ben" :desc "x"}]})) "not ben"))
        (is (= "rewrite each thing's description only once"
               (:error (judge {:redescribed [{:thing "clock" :desc "a"} {:thing "clock" :desc "b"}]}))))
        (is (= "only the place has a detail; give a thing only desc"
               (:error (judge {:redescribed [{:thing "clock" :detail "x"}]}))))
        (is (= "give clock a new desc" (:error (judge {:redescribed [{:thing "clock"}]}))))
        (is (str/includes? (:error (judge {:redescribed [{:thing "clock" :desc (apply str (repeat 401 "x"))}]}))
                           "the limit is 400")))
      (testing "gone or absorbed things keep their descriptions"
        (let [world (w/apply-event world {:type :item/added :data {:item {:id "bun" :name "Bun" :desc "A bun." :place "hall" :consumable? true}}})
              job (assoc job :items ["hall" "bun"])
              things (item-work/judged-things world job)]
          (is (str/includes? (:error (item-judge/judgement (judge-says {:summary "x" :gone [{:thing "bun" :fate "eaten"}]
                                                                         :redescribed [{:thing "bun" :desc "Crumbs."}]})
                                                           world things nil job))
                             "is gone or put away"))))
      (testing "a planned work's job has no redescribed"
        (is (not (contains? (into {} (map (juxt first identity)) (rest (item-judge/answer-schema nil false nil true)))
                            :redescribed)))
        (is (contains? (into {} (map (juxt first identity)) (rest (item-judge/answer-schema nil false nil false)))
                       :redescribed)))
      (testing "an immediate act can't rewrite descriptions: the key is dropped"
        (let [act {:act? true :id "act-1" :place "hall" :actor "ben" :items [] :people ["ada"]}
              v (:verdict (item-judge/judgement (judge-says {:summary "x" :redescribed [{:thing "hall" :desc "x"}]})
                                                world (item-work/judged-things world act) nil act))]
          (is (nil? (:redescribed v)))))
      (testing "redescribe leaves things that don't exist alone"
        (is (= world (items/redescribe world {:item "nothing" :desc "x"})))
        (is (= world (items/redescribe world {:place "attic" :desc "x"}))))
      (testing "the judge is told of the place's detail and the field"
        (let [request (item-judge/judge-request (:scenario run) world job {:minutes 30})]
          (is (str/includes? (get-in request [:messages 1 :content]) "Coats on pegs"))
          (is (str/includes? (get-in request [:messages 0 :content]) "redescribed"))
          (is (get-in request [:tools 0 :function :parameters :properties :redescribed]))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; The place reviewer

(defn- start-household [day mock-review]
  (with-redefs [e/load-scenario (constantly (cond-> (assoc household/scenario :mock-policy #(mock/scripted-policy day %))
                                              mock-review (assoc :mock-place-review mock-review)))]
    (e/start-run :household {:test? true :llm :mock :offline? true :gm :off :max-cost 0.20
                             :run-id (str (gensym "place-review-"))})))

(def carry-day
  "Hale plans the piano brought from the drawing room and set in the dining
  room (a targeted install), takes it on himself and carries it out."
  {"hale" {"08:00" [[:walk {:to "dining-room"}]
                    [:plan-work {:kind "install" :target "piano" :request "the piano set against the dining-room wall"}]
                    [:order-work {:id "work-1" :worker "hale"}]
                    [:do-work {:id "work-1"}]]}})

(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))

(deftest a-work-done-is-followed-by-reviews-of-the-places-it-changed
  (let [asked (atom [])
        run (start-household carry-day
                             (fn [{:keys [place] :as ctx}]
                               (swap! asked conj place)
                               {:tool :review_place
                                :args (if (= "drawing-room" place)
                                        {:desc "A drawing room, the space by the window bare where the piano stood."
                                         :changes [{:aspect "air" :value "dust stirred up"}]
                                         :summary "The piano has gone."}
                                        {:summary "Nothing needed changing."})}))]
    (try
      (e/auto! run 6)
      (is (= :idle (e/wait-idle run 60000)))
      (let [world (e/world run)
            [done] (of-type run :works/done)
            reviewed (of-type run :items/place-reviewed)
            call (first (filter #(= "place-review" (:agent %)) (store/read-llm (:dir run))))]
        (is done)
        (is (= #{"drawing-room" "dining-room"} (set @asked)) "the place it left and the one it came to, once each")
        (is (= 2 (count reviewed)))
        (is (every? #(= :gm (:visible-to %)) reviewed))
        (is (= "A drawing room, the space by the window bare where the piano stood."
               (:desc (space/location world "drawing-room"))))
        (is (= "dust stirred up" (get-in (space/location world "drawing-room") [:aspects :air])))
        (is (str/includes? (get-in call [:messages 1 :content]) "finishes work work-1"))
        (is (str/includes? (n/describe (first (filter #(= "drawing-room" (get-in % [:data :place])) reviewed)) (n/names world))
                           "description rewritten"))
        (testing "not reviewed again for the same work"
          (e/auto! run 2)
          (is (= :idle (e/wait-idle run 60000)))
          (is (= 2 (count @asked))))
        (testing "replay"
          (is (= (e/world run) (w/replay (store/read-events (:dir run)))))))
      (finally (e/stop-run run)))))

(deftest the-gm-asks-for-a-review
  (let [run (start-household {} nil)
        world (e/world run)
        act (first (filter #(= :review-place (:name %)) (:actions run)))]
    (try
      (is (= "there is no location attic" (a/check act world "gm" {:place "attic"})))
      (is (nil? (a/check act world "gm" {:place "kitchen" :why "a new range put in"})))
      (e/emit! run (a/effect-events act world "gm" {:place "kitchen" :why "a new range put in"}))
      (is (= {"kitchen" 1} (update-vals (place-review/due (e/world run) (e/events run)) count)))
      (e/auto! run 1)
      (is (= :idle (e/wait-idle run 60000)))
      (is (= 1 (count (of-type run :items/place-reviewed))) "the mock leaves it as it is")
      (is (empty? (place-review/due (e/world run) (e/events run))))
      (finally (e/stop-run run)))))

(deftest the-reviewers-checks
  (let [run (start-hamlet)
        world (e/world run)
        check #(place-review/checked world "hall" (merge {:summary "x"} %))]
    (try
      (is (= {:summary "x" :changes []} (check {:desc "A small hall."})) "unchanged desc is left out")
      (is (= {:summary "x" :changes [] :detail ""} (check {:detail ""})) "an empty detail removes it")
      (let [after (w/apply-event world (place-review/reviewed world "hall" (check {:detail ""})))]
        (is (nil? (:detail (space/location after "hall")))))
      (is (= [{:place "hall" :aspect :hearth :from "cold ash in the grate" :to nil}]
             (:changes (check {:changes [{:aspect "hearth" :value ""}]}))))
      (is (str/includes? (check {:changes [{:aspect "a" :value "x"} {:aspect "b" :value "x"} {:aspect "c" :value "x"}]})
                         "at most 4"))
      (is (str/includes? (check {:changes [{:aspect "Glass Eye" :value "x"}]}) "lower-case"))
      (finally (e/stop-run run)))))

(deftest a-judged-rewrite-through-a-run-replays
  (let [run (e/start-run :hamlet {:test? true :run-id (str (gensym "descriptions-"))
                                  :llm-impl (manor.io.llm/mock
                                             (fn [{:keys [role agent-id world step task]}]
                                               (cond
                                                 (= :items/activity-check task) {:tool :check-activity :args {:allowed true}}
                                                 (= role :judge) {:tool :judge :args {:summary "Papered."
                                                                                      :redescribed [{:thing "hall" :detail "Coats on pegs and new green paper."}]}}
                                                 (and (= agent-id "ben") (= 1 (:round world)) (zero? step))
                                                 {:tool :work-on :args {:items ["hall"] :doing "papering the hall" :hours 0.5}}
                                                 :else {:tool :pass})))})]
    (try
      (e/auto! run 3)
      (is (= :idle (e/wait-idle run 60000)))
      (is (= "Coats on pegs and new green paper." (:detail (space/location (e/world run) "hall"))))
      (is (= [{:place "hall" :detail "Coats on pegs and new green paper."
               :was {:detail "Coats on pegs, a worn rug, and a smell of pipe smoke."}}]
             (get-in (first (of-type run :item/work-done)) [:data :redescribed])))
      (is (= (e/world run) (w/replay (store/read-events (:dir run)))))
      (finally (e/stop-run run)))))

(deftest a-failed-review-is-not-retried
  (let [asked (atom 0)
        run (start-household carry-day (fn [_] (swap! asked inc) {:tool :review_place :args {:changes [{:aspect "Bad Key" :value "x"}] :summary "x"}}))]
    (try
      (e/auto! run 8)
      (is (= :idle (e/wait-idle run 60000)))
      (is (= 2 (count (of-type run :items/place-review-failed))) "both places, after four attempts each")
      (is (= 8 @asked))
      (is (empty? (of-type run :items/place-reviewed)))
      (is (empty? (place-review/due (e/world run) (e/events run))))
      (finally (e/stop-run run)))))

(deftest due-places
  (let [run (start-household {} nil)
        world (assoc (e/world run) :round 5)
        done (fn [id data] {:id id :round 5 :type :works/done :data data})]
    (try
      (testing "a work's place and where its thing came from; places that don't exist"
        (is (= {"drawing-room" 1 "kitchen" 2}
               (update-vals (place-review/due world [(done 1 {:place "drawing-room" :from "drawing-room"})
                                                     (done 2 {:place "kitchen" :from "attic"})
                                                     (done 3 {:place "kitchen"})
                                                     (done 4 {:place "pantry" :place-alter? true})])
                            count))
            "an alter of the place itself isn't reviewed again"))
      (testing "only events after the marker, and since the round before"
        (is (empty? (place-review/due (assoc world :places-reviewed-through 3) [(done 3 {:place "kitchen"})])))
        (is (empty? (place-review/due world [(assoc (done 1 {:place "kitchen"}) :round 2)]))))
      (testing "the works' things are shown first"
        (let [many (for [i (range 30)] {:id (str "a-" i) :name (str "A " i) :desc "x" :place "kitchen"})
              world (reduce w/apply-event world (items/init-events (conj (vec many) {:id "zz-range" :name "Zz range" :desc "x" :place "kitchen"})))
              shown (place-review/things-shown world "kitchen" [(done 9 {:place "kitchen" :item {:id "zz-range"}})])]
          (is (= place-review/max-things (count shown)))
          (is (= "zz-range" (:id (first shown))))))
      (testing "with reviews off, none run and the GM has no review-place"
        (is (not (place-review/enabled? (assoc-in household/scenario [:items :place-review?] false))))
        (is (not-any? #(= :review-place (:name %)) (e/all-actions (assoc-in household/scenario [:items :place-review?] false)))))
      (finally (e/stop-run run)))))

(deftest duplicate-aspect-changes-count-once
  (let [run (start-hamlet)]
    (try
      (is (= [{:place "hall" :aspect :hearth :from "cold ash in the grate" :to "a fire laid"}]
             (:changes (place-review/checked (e/world run) "hall"
                                             {:summary "x" :changes [{:aspect "hearth" :value "swept"} {:aspect "hearth" :value "a fire laid"}]}))))
      (finally (e/stop-run run)))))
