(ns manor.knowledge-jev-test
  "Learning of hidden things from what is heard (Phase 1 of
  docs/archived/knowledge-jev-design.md: manor.judging.knowledge, the engine's
  judges/check-conversation-knowledge! and check-events-knowledge!), on
  test/fixtures/hidden.edn (manor.scenarios.hidden): Mrs Ashe knows the
  priest hole, the dagger and the letter; Father Gale, in the priest hole,
  knows it and the chalice he holds; Tom knows nothing hidden. Calls to the
  decision model are counted through the decider the run is given."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.core.occupation :as occupation]
            [manor.engine :as e]
            [manor.engine.ask :as ask]
            [manor.engine.judges :as judges]
            [manor.engine.round :as round]
            [manor.engine.resolve :as resolve]
            [manor.engine.run :as run]
            [manor.io.decisions :as decisions]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.judging.knowledge :as knowledge-judge]
            [manor.judging.relations :as relations-judge]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.rng :as rng]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def hole [:location "priest-hole"])
(def dagger [:item "dagger"])
(def letter [:item "letter"])

(defn- scoring
  "A decider that scores every knowledge question `score` (or throws, for
  :throw) and records each knowledge request in `seen`; relations
  questions get their own mock's answers."
  [seen score]
  (decisions/mock
   (fn [{:keys [ctx] :as request}]
     (case (:kind ctx)
       :knowledge (do (swap! seen conj request)
                      (when (= :throw score) (throw (ex-info "decision model down" {})))
                      (into {} (for [q (keys (:questions request))]
                                 [q {:type :score :score score :confidence 1.0}])))
       :relations (relations-judge/mock-answers request)
       nil))))

(defn- start
  ([] (start {}))
  ([opts]
   (e/start-run :hidden (merge {:llm :mock :offline? true :test? true
                                :run-id (str (gensym "knowledge-jev-"))}
                               opts))))

(defn- try! [run actor action args]
  (resolve/execute! run actor (run/action-named run action) args))

(defn- learned
  "The {agent subject} pairs learned from talk since the start (events
  `from` on)."
  [run from]
  (set (for [ev (subvec (e/events run) from)
             :when (= :knowledge/learned (:type ev))]
         [(get-in ev [:data :agent]) (get-in ev [:data :subject])])))

(defn- knows? [run id subject] (knowledge/knows? (e/world run) id subject))

;; ---------------------------------------------------------------------------
;; Subjects described for a decision model

(deftest subjects-are-described-by-name-and-place
  (let [run (start)]
    (try
      (let [world (e/world run)
            place-name #(:name (get-in world [:space :locations %]))]
        (testing "a hidden place: its name, description and the places it joins"
          (let [d (knowledge/describe-subject world hole)]
            (is (= (place-name "priest-hole") (:name d)))
            (is (string? (:desc d)))
            (is (= (set [(place-name "library") (place-name "old-chapel")]) (set (:connected_to d))))))
        (testing "a hidden thing: where it lies, or who carries it"
          (is (= (place-name "library") (:where (knowledge/describe-subject world dagger))))
          (is (re-find #"Father Gale" (:where (knowledge/describe-subject world [:item "chalice"])))))
        (testing "nil for what doesn't exist"
          (is (nil? (knowledge/describe-subject world [:item "no-such-thing"])))
          (is (nil? (knowledge/describe-subject world [:location "no-such-place"])))))
      (testing "local-to?: a place is local to itself and its neighbours; a thing to where it is"
        (let [world (e/world run)]
          (is (knowledge/local-to? world "priest-hole" hole))
          (is (knowledge/local-to? world "library" hole))
          (is (knowledge/local-to? world "old-chapel" hole))
          (is (not (knowledge/local-to? world "kitchen" hole)))
          (is (knowledge/local-to? world "library" dagger))
          (is (not (knowledge/local-to? world "kitchen" dagger)))
          (is (knowledge/local-to? world "priest-hole" [:item "chalice"]))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; The request, on lines built by hand

(defn- line
  ([actor text heard] (line actor text heard nil))
  ([actor text heard conv]
   {:type :agent/said :actor actor :visible-to (set heard)
    :data (cond-> {:text text :at "library"} conv (assoc :conversation conv))}))

(deftest nothing-is-asked-without-a-knower-speaking-to-a-non-knower
  (let [run (start)]
    (try
      (let [world (e/world run)]
        (testing "Tom, who knows nothing hidden, speaking to Father Gale"
          (is (nil? (knowledge-judge/disclosed-request world [(line "tom" "Morning, Father." ["tom" "father-gale"])]))))
        (testing "two who know every hidden thing the speaker knows"
          (let [both (reduce #(w/apply-stamped %1 (assoc (knowledge/learned %1 "father-gale" %2) :id (inc (:seq %1))))
                             world [dagger letter])]
            (is (nil? (knowledge-judge/disclosed-request both [(line "mrs-ashe" "The dagger is behind the books." ["mrs-ashe" "father-gale"])])))))
        (testing "a knower heard by nobody else"
          (is (nil? (knowledge-judge/disclosed-request world [(line "mrs-ashe" "The dagger is behind the books." ["mrs-ashe"])]))))
        (testing "a listener asleep isn't asked about"
          (let [asleep (w/apply-stamped world (assoc (occupation/occupy world "tom" "asleep" 10 {:asleep? true}) :id (inc (:seq world))))]
            (is (nil? (knowledge-judge/disclosed-request asleep [(line "mrs-ashe" "The dagger is behind the books." ["mrs-ashe" "tom"])]))))))
      (finally (e/stop-run run))))
  (testing "a world with nothing hidden"
    (let [run (e/start-run :hamlet {:llm :mock :offline? true :test? true :run-id (str (gensym "knowledge-jev-hamlet-"))})]
      (try
        (is (nil? (knowledge-judge/disclosed-request (e/world run) [(line "ada" "The clock is wound." ["ada" "ben"])])))
        (finally (e/stop-run run))))))

(deftest listeners-are-asked-about-together-unless-they-heard-different-lines
  (let [run (start)]
    (try
      (let [world (e/world run)]
        (testing "the same lines heard: one question a subject, naming both"
          (let [{:keys [asked questions state]} (knowledge-judge/disclosed-request
                                                 world [(line "mrs-ashe" "The dagger is behind the books." ["mrs-ashe" "tom" "father-gale"])])
                dagger-q (first (filter #(= dagger (:subject %)) asked))]
            (is (= ["tom" "father-gale"] (:listeners dagger-q)))
            (is (= #{hole dagger letter} (set (map :subject asked))))
            (is (= ["tom"] (:listeners (first (filter #(= hole (:subject %)) asked)))))
            (is (= (count asked) (count questions)))
            (is (= 3 (count (:hidden_things state))))
            (is (not-any? :heard_by (get-in state [:interaction :lines])))))
        (testing "partial hearing: whoever didn't hear the knower isn't asked; the others separately, told to judge only what they heard"
          (let [lines [(line "tom" "Where is it?" ["mrs-ashe" "tom" "father-gale"])
                       (line "mrs-ashe" "The dagger is behind the books." ["mrs-ashe" "tom"])]
                {:keys [asked questions state]} (knowledge-judge/disclosed-request world lines)]
            (is (every? #(= ["tom"] (:listeners %)) asked))
            (is (some :heard_by (get-in state [:interaction :lines])))
            (let [q (get questions (:question (first asked)))
                  heard-only (prompts/render world "decisions/knowledge/heard-only.md" {:listener "Tom"})]
              (is (.contains ^String (get-in q [:instructions :question]) heard-only))))))
      (finally (e/stop-run run)))))

(deftest answers-are-applied-on-the-live-world
  (let [run (start)]
    (try
      (let [world (e/world run)
            {:keys [asked]} (knowledge-judge/disclosed-request
                             world [(line "mrs-ashe" "The dagger is behind the books." ["mrs-ashe" "tom"])])
            answers (fn [score] (into {} (for [{:keys [question]} asked] [question {:type :score :score score}])))]
        (testing "at or above the threshold, learned; below, not"
          (is (= (set (map :subject asked))
                 (set (map #(get-in % [:data :subject])
                           (knowledge-judge/apply-disclosed-answers world asked (answers knowledge-judge/disclosed-threshold))))))
          (is (empty? (knowledge-judge/apply-disclosed-answers world asked (answers 0.9)))))
        (testing "not again for someone who learned it meanwhile, nor for a thing hidden again since"
          (let [learned-meanwhile (w/apply-stamped world (assoc (knowledge/learned world "tom" dagger) :id (inc (:seq world))))
                rehidden (w/apply-stamped world (assoc (knowledge/hidden dagger) :id (inc (:seq world))))]
            (is (not-any? #(= dagger (get-in % [:data :subject]))
                          (knowledge-judge/apply-disclosed-answers learned-meanwhile asked (answers 2.0))))
            (is (not-any? #(= dagger (get-in % [:data :subject]))
                          (knowledge-judge/apply-disclosed-answers rehidden asked (answers 2.0)))))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; The engine: words said, whispered, called, and asking along

(deftest a-knower-saying-where-it-is-teaches-the-hearer
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)})]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :say {:text "The dagger is behind the books on the lowest shelf."})))
        (is (= 1 (count @seen)))
        (is (= #{["tom" hole] ["tom" dagger] ["tom" letter]} (learned run from)))
        (testing "Tom can now walk into the priest hole"
          (is (nil? (a/check (run/action-named run :walk) (e/world run) "tom" {:to "priest-hole"}))))
        (testing "nothing of the check reaches Tom but what he now knows"
          (is (not-any? #(and (= "knowledge" (namespace (:type %))) (w/visible-to? % "tom"))
                        (subvec (e/events run) from))))
        (testing "replay gives the same knowledge"
          (is (= (:known (e/world run)) (:known (w/replay (store/read-events (:dir run)))))))
        (testing "once both know all of it, saying it again asks nothing"
          (is (:ok (try! run "mrs-ashe" :say {:text "Mind the dagger behind the books."})))
          (is (= 1 (count @seen)))))
      (finally (e/stop-run run)))))

(deftest a-vague-hint-teaches-nothing
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 0.9)})]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :say {:text "This old house keeps its secrets."})))
        (is (= 1 (count @seen)))
        (is (empty? (learned run from)))
        (is (not (knows? run "tom" hole))))
      (finally (e/stop-run run)))))

(deftest no-call-when-nobody-could-learn
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)})]
    (try
      @(e/place! run "tom" "library")
      (testing "two people who don't know"
        (is (:ok (try! run "tom" :say {:text "Has anyone seen the lamp oil?"}))))
      (testing "the knower alone"
        @(e/place! run "tom" "kitchen")
        (is (:ok (try! run "mrs-ashe" :say {:text "The dagger is behind the books."}))))
      (testing "a listener asleep"
        @(e/place! run "tom" "library")
        (e/emit! run [(occupation/occupy (e/world run) "tom" "asleep" 99 {:asleep? true})])
        (is (:ok (try! run "mrs-ashe" :say {:text "The dagger is behind the books."}))))
      (is (empty? @seen))
      (finally (e/stop-run run)))))

(deftest whispered-and-called-words-teach-who-heard-them
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)})]
    (try
      (testing "a whisper: only the one whispered to"
        @(e/place! run "tom" "library")
        (let [from (count (e/events run))]
          (is (:ok (try! run "mrs-ashe" :whisper {:to "tom" :text "The priest hole is behind the chimney breast."})))
          (is (= 1 (count @seen)))
          (is (= #{["tom" hole] ["tom" dagger] ["tom" letter]} (learned run from)))))
      (testing "a call: everyone within hearing, in another room too"
        (let [from (count (e/events run))]
          (reset! seen [])
          (is (:ok (try! run "mrs-ashe" :call {:text "Father, the letter is in the crack in the bricks!"})))
          (is (= 1 (count @seen)))
          (is (= #{["father-gale" dagger] ["father-gale" letter]} (learned run from)))))
      (finally (e/stop-run run)))))

(deftest words-said-in-asking-along-are-checked
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)
                    :llm-impl (llm/mock (fn [ctx] (if (:asked ctx) {:tool :stay-behind} {:tool :pass})))})]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))]
        (is (:ok (resolve/execute! run "mrs-ashe" (run/action-named run :ask-along)
                                   {:who ["tom"] :text "Come, I'll show you the priest hole behind the chimney."}
                                   {:react (fn [action args result before]
                                             (ask/run-reactions! run "mrs-ashe" action args result before))})))
        (is (= 1 (count @seen)))
        (is (contains? (learned run from) ["tom" hole])))
      (finally (e/stop-run run)))))

(deftest a-failed-call-records-a-failure-and-teaches-nothing
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen :throw)})]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :say {:text "The dagger is behind the books."})))
        (is (empty? (learned run from)))
        (let [failed (filter #(= :knowledge/failed (:type %)) (subvec (e/events run) from))]
          (is (= 1 (count failed)))
          (is (every? #(= :system (:visible-to %)) failed))))
      (finally (e/stop-run run)))))

(deftest no-call-once-the-cost-limit-is-reached
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0) :max-cost 0})]
    (try
      @(e/place! run "tom" "library")
      (is (:ok (try! run "mrs-ashe" :say {:text "The dagger is behind the books."})))
      (is (empty? @seen))
      (finally (e/stop-run run)))))

(deftest the-default-mock-asks-and-teaches-nothing
  (let [run (start)]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :say {:text "The dagger is behind the books."})))
        (is (= 1 (count (filter #(= "decision/knowledge" (:agent %)) (store/read-llm (:dir run))))))
        (is (empty? (learned run from))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; A conversation: judged once, at its end, with all its lines

(deftest a-conversation-is-judged-once-at-its-end
  (let [seen (atom [])
        policy (fn [{:keys [agent-id step conversation]}]
                 (cond conversation (if (= "mrs-ashe" agent-id)
                                      {:tool :end-conversation}
                                      {:tool :reply :args {:text "Where would that be, ma'am?"}})
                       (and (= "mrs-ashe" agent-id) (zero? step))
                       {:tool :converse :args {:with ["tom"] :text "Tom, there is a hiding place in this house."}}
                       :else {:tool :pass}))
        run (start {:decider-impl (scoring seen 2.0) :llm-impl (llm/mock policy)})]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))]
        (e/step! run)
        (is (= :idle (e/wait-idle run 60000)))
        (let [said (filter #(and (= :agent/said (:type %)) (get-in % [:data :conversation]))
                           (subvec (e/events run) from))]
          (is (= 2 (count said)) "the opening line and Tom's reply")
          (is (= 1 (count @seen)))
          (is (= (count said) (count (get-in (first @seen) [:state :interaction :lines])))))
        (is (contains? (learned run from) ["tom" hole]))
        (is (= (:known (e/world run)) (:known (w/replay (store/read-events (:dir run)))))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Reading: what the reader was shown (Phase 2a)

(def note "The kitchen's note, whose text tells of the priest hole." "note")

(deftest a-read-is-judged-on-exactly-what-the-reader-was-shown
  (let [run (start)]
    (try
      (let [world (e/world run)
            ev {:type :item/read :actor "tom" :data {:item note}}
            {:keys [state questions asked]} (knowledge-judge/read-request world ev)
            it (get-in world [:items note])]
        (is (= [{:speaker (prompts/render world "decisions/knowledge/written-on.md" {:thing (:name it)})
                 :says (:text it)}]
               (get-in state [:interaction :lines])))
        (is (= (count asked) (count questions)))
        (is (every? #(= ["tom"] (:listeners %)) asked))
        (is (= (set (map :subject asked)) (set (remove #(knowledge/knows? world "tom" %) (keys (:hidden world))))))
        (testing "a kept summary comes first, as the reader is shown it"
          (let [summarised (assoc-in world [:items note :summary-cache] "A summary.")]
            (is (= ["A summary." (:text it)]
                   (map :says (get-in (knowledge-judge/read-request summarised ev) [:state :interaction :lines]))))))
        (testing "a reader who knows every hidden thing isn't asked about"
          (let [knows-all (reduce #(w/apply-stamped %1 (assoc (knowledge/learned %1 "tom" %2) :id (inc (:seq %1))))
                                  world (keys (:hidden world)))]
            (is (nil? (knowledge-judge/read-request knows-all ev))))))
      (finally (e/stop-run run)))))

(deftest reading-a-disclosing-text-teaches-the-reader
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)})]
    (try
      (let [from (count (e/events run))]
        (is (:ok (try! run "tom" :read {:item note})))
        (is (= 1 (count @seen)))
        (is (contains? (learned run from) ["tom" hole]))
        (testing "replay gives the same knowledge"
          (is (= (:known (e/world run)) (:known (w/replay (store/read-events (:dir run))))))))
      (finally (e/stop-run run)))))

(deftest reading-a-thing-judged-by-the-reader-judge-is-checked-too
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)})]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))]
        (is (:reply (resolve/execute! run "tom" (run/action-named run :read) {:item "lamp"})))
        (is (= 1 (count @seen)))
        (is (contains? (learned run from) ["tom" hole])))
      (finally (e/stop-run run)))))

(deftest a-vague-text-teaches-nothing
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 0.9)})]
    (try
      (let [from (count (e/events run))]
        (is (:ok (try! run "tom" :read {:item note})))
        (is (= 1 (count @seen)))
        (is (empty? (learned run from)))
        (is (not (knows? run "tom" hole))))
      (finally (e/stop-run run)))))

(deftest no-read-call-when-the-reader-could-learn-nothing
  (testing "a reader who knows every hidden thing"
    (let [seen (atom [])
          run (start {:decider-impl (scoring seen 2.0)})]
      (try
        (e/emit! run (mapv #(knowledge/learned (e/world run) "tom" %) (keys (:hidden (e/world run)))))
        (is (:ok (try! run "tom" :read {:item note})))
        (is (empty? @seen))
        (finally (e/stop-run run)))))
  (testing "a world with nothing hidden"
    (let [seen (atom [])
          run (e/start-run :hamlet {:llm :mock :offline? true :test? true :decider-impl (scoring seen 2.0)
                                    :run-id (str (gensym "knowledge-jev-hamlet-"))})]
      (try
        (is (:ok (try! run "ada" :write {:item "umbrella" :text "Back by noon."})))
        (is (:ok (try! run "ada" :read {:item "umbrella"})))
        (is (empty? @seen))
        (finally (e/stop-run run))))))

(deftest a-failed-read-call-records-a-failure-and-teaches-nothing
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen :throw)})]
    (try
      (let [from (count (e/events run))]
        (is (:ok (try! run "tom" :read {:item note})))
        (is (empty? (learned run from)))
        (is (= 1 (count (filter #(= :knowledge/failed (:type %)) (subvec (e/events run) from))))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Witnessing: the hidden subjects an event names (Phase 2b)

(deftest subjects-involved-are-the-hidden-subjects-an-event-declares
  (let [run (start)]
    (try
      (let [world (e/world run)]
        (testing "a move into the priest hole"
          (is (= [hole] (knowledge/subjects-involved
                         world {:type :agent/moved :actor "mrs-ashe" :data {:from "library" :to "priest-hole"}}))))
        (testing "a move through it"
          (is (= [hole] (knowledge/subjects-involved
                         world {:type :agent/moved :actor "mrs-ashe"
                                :data {:from "library" :to "old-chapel" :via ["priest-hole"]}}))))
        (testing "a hidden thing put down"
          (is (= [dagger] (knowledge/subjects-involved
                           world {:type :item/put-down :actor "mrs-ashe" :data {:item "dagger" :place "library"}}))))
        (testing "nested deep, several at once, sorted"
          (is (= [dagger hole] (knowledge/subjects-involved
                                world {:type :item/work-done :actor "mrs-ashe"
                                       :data {:changes [{:item "dagger" :place "priest-hole"}]}}))))
        (testing "an event naming nothing hidden"
          (is (empty? (knowledge/subjects-involved
                       world {:type :agent/moved :actor "tom" :data {:from "kitchen" :to "library"}})))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Witnessing: the request about a sight, on events built by hand (Phase 2b)

(defn- into-hole
  "Mrs Ashe's walk from the library into the priest hole, seen by `seen`."
  [seen]
  {:type :agent/moved :actor "mrs-ashe" :visible-to (set (conj seen "mrs-ashe"))
   :data {:from "library" :to "priest-hole"}})

(defn- dagger-down
  "Mrs Ashe putting the dagger down in the library, seen by `seen`."
  [seen]
  {:type :item/put-down :actor "mrs-ashe" :visible-to (set (conj seen "mrs-ashe"))
   :data {:item "dagger" :place "library"}})

(deftest witnessed-events-are-sights-naming-something-hidden
  (let [run (start)]
    (try
      (let [world (e/world run)
            said (line "mrs-ashe" "The dagger is behind the books." ["mrs-ashe" "tom"])]
        (is (= [(into-hole ["tom"]) (dagger-down ["tom"])]
               (knowledge-judge/witnessed world [(into-hole ["tom"]) said (dagger-down ["tom"])
                                                 (assoc (into-hole []) :visible-to :operator)
                                                 {:type :agent/moved :actor "tom" :visible-to #{"tom"}
                                                  :data {:from "kitchen" :to "library"}}]))))
      (finally (e/stop-run run)))))

(deftest no-noticed-request-when-nobody-could-learn
  (let [run (start)]
    (try
      @(e/place! run "tom" "library")
      (let [world (e/world run)]
        (testing "an onlooker who already knows"
          (is (nil? (knowledge-judge/noticed-request world (into-hole ["father-gale"])))))
        (testing "nobody there but the actor"
          (is (nil? (knowledge-judge/noticed-request world (into-hole [])))))
        (testing "nothing hidden named"
          (is (nil? (knowledge-judge/noticed-request
                     world {:type :agent/moved :actor "mrs-ashe" :visible-to #{"mrs-ashe" "tom"}
                            :data {:from "library" :to "entrance-hall"}}))))
        (testing "an onlooker asleep"
          (let [asleep (w/apply-stamped world (assoc (occupation/occupy world "tom" "asleep" 10 {:asleep? true})
                                                     :id (inc (:seq world))))]
            (is (nil? (knowledge-judge/noticed-request asleep (into-hole ["tom"])))))))
      (testing "an onlooker who can't see, though the event says he saw it"
        @(e/afflict! run "tom" {:faculty :sight :level :disabled})
        (is (nil? (knowledge-judge/noticed-request (e/world run) (into-hole ["tom"])))))
      (finally (e/stop-run run))))
  (testing "a world with nothing hidden"
    (let [run (e/start-run :hamlet {:llm :mock :offline? true :test? true :run-id (str (gensym "knowledge-jev-hamlet-"))})]
      (try
        (is (nil? (knowledge-judge/noticed-request
                   (e/world run) {:type :item/put-down :actor "ada" :visible-to #{"ada" "ben"}
                                  :data {:item "umbrella"}})))
        (finally (e/stop-run run))))))

(deftest noticed-asks-once-for-each-subject-and-bystander
  (let [run (start)]
    (try
      @(e/place! run "tom" "library")
      @(e/place! run "father-gale" "library")
      (e/emit! run [(occupation/occupy (e/world run) "father-gale" "reading his breviary" 99 {})])
      (let [world (e/world run)
            [{:keys [state questions asked]} :as requests]
            ;; the dagger put down in the priest hole: a sight naming both
            (knowledge-judge/noticed-request world {:type :item/put-down :actor "mrs-ashe"
                                                    :visible-to #{"mrs-ashe" "tom" "father-gale"}
                                                    :data {:item "dagger" :place "priest-hole"}})
            names (mapv :name (:bystanders state))
            gale (get-in world [:agents "father-gale" :name])
            tom (get-in world [:agents "tom" :name])]
        (is (= 1 (count requests)) "everyone stands in the library")
        (is (= (:name (get-in world [:space :locations "library"])) (:place state)))
        (is (string? (:event state)))
        (testing "Tom doesn't know the hole or the dagger, Father Gale only the dagger"
          (is (= #{[hole ["tom"]] [dagger ["tom"]] [dagger ["father-gale"]]}
                 (set (map (juxt :subject :listeners) asked))))
          (is (= (count asked) (count questions)))
          (is (= (set (map #(knowledge/describe-subject world %) [dagger hole])) (set (:hidden_things state))))
          (is (not-any? :known_by (:hidden_things state))))
        (testing "each question points at its subject and bystander, and names the bystander"
          (doseq [{:keys [question subject listeners]} asked
                  :let [{:keys [instructions criteria]} (get questions question)
                        ti (parse-long (re-find #"\d+" (:hidden_thing instructions)))
                        bi (parse-long (re-find #"\d+" (:bystander instructions)))
                        who (get-in world [:agents (first listeners) :name])
                        expected (prompts/score-template world "decisions/knowledge/noticed.md" {:bystander who} 3)]]
            (is (= (knowledge/describe-subject world subject) (nth (:hidden_things state) ti)))
            (is (= who (nth names bi)))
            (is (= (:question expected) (:question instructions)))
            (is (= (:criteria expected) criteria))))
        (testing "a busy bystander's activity, and an idle one's phrase"
          (is (= {tom (prompts/render world "decisions/knowledge/idle.md" {})
                  gale "reading his breviary"}
                 (into {} (map (juxt :name :doing) (:bystanders state))))))
        (testing "answers at the threshold teach; below, not"
          (let [answers (fn [score] (into {} (for [{:keys [question]} asked] [question {:type :score :score score}])))]
            (is (= 3 (count (knowledge-judge/apply-noticed-answers world asked (answers knowledge-judge/noticed-threshold)))))
            (is (empty? (knowledge-judge/apply-noticed-answers world asked (answers 0.9)))))))
      (finally (e/stop-run run)))))

(deftest a-sight-seen-in-two-places-makes-a-request-for-each
  (let [run (start)]
    (try
      @(e/place! run "tom" "library")
      @(e/place! run "father-gale" "old-chapel")
      (let [world (e/world run)
            requests (knowledge-judge/noticed-request
                      world {:type :item/taken :actor "mrs-ashe" :visible-to #{"mrs-ashe" "tom" "father-gale"}
                             :data {:item "dagger" :from-place "library"}})
            place (fn [id] (:name (get-in world [:space :locations id])))]
        (is (= #{[(place "library") ["tom"]] [(place "old-chapel") ["father-gale"]]}
               (set (for [{:keys [state asked]} requests]
                      [(:place state) (vec (distinct (mapcat :listeners asked)))]))))
        (is (every? #(= 1 (count (get-in % [:state :bystanders]))) requests)))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Witnessing in the engine (Phase 2c): judges/check-events-knowledge! on an
;; action's events, the round's sweep and an operator's command

(deftest seeing-a-knower-walk-into-the-priest-hole-teaches-the-onlooker
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)})]
    (try
      @(e/place! run "tom" "library")
      (reset! seen [])
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :walk {:to "priest-hole"})))
        (is (= 1 (count @seen)))
        (is (= :noticed (get-in (first @seen) [:ctx :mode])))
        (is (= #{["tom" hole]} (learned run from)))
        (testing "replay gives the same knowledge"
          (is (= (:known (e/world run)) (:known (w/replay (store/read-events (:dir run))))))))
      (finally (e/stop-run run)))))

(deftest a-sight-scored-low-teaches-nothing
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 0.9)})]
    (try
      @(e/place! run "tom" "library")
      (reset! seen [])
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :walk {:to "priest-hole"})))
        (is (= 1 (count @seen)))
        (is (empty? (learned run from)))
        (is (not (knows? run "tom" hole))))
      (finally (e/stop-run run)))))

(deftest no-sight-call-when-nobody-could-notice
  (letfn [(walk-calls [prepare!]
            (let [seen (atom [])
                  run (start {:decider-impl (scoring seen 2.0)})]
              (try
                (prepare! run)
                (reset! seen [])
                (is (:ok (try! run "mrs-ashe" :walk {:to "priest-hole"})))
                (count @seen)
                (finally (e/stop-run run)))))]
    (testing "Tom elsewhere"
      (is (zero? (walk-calls (fn [_])))))
    (testing "Tom asleep in the library"
      (is (zero? (walk-calls #(do @(e/place! % "tom" "library")
                                  (e/emit! % [(occupation/occupy (e/world %) "tom" "asleep" 99 {:asleep? true})]))))))
    (testing "Tom blind in the library"
      (is (zero? (walk-calls #(do @(e/place! % "tom" "library")
                                  @(e/afflict! % "tom" {:faculty :sight :level :disabled}))))))
    (testing "Tom already knowing of the hole"
      (is (zero? (walk-calls #(do @(e/place! % "tom" "library")
                                  (e/emit! % [(knowledge/learned (e/world %) "tom" hole)]))))))))

(deftest a-hidden-thing-put-down-in-front-of-someone-is-checked
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)})]
    (try
      ;; taken before Tom comes, so the taking teaches him nothing
      (is (:ok (try! run "mrs-ashe" :take {:item "dagger"})))
      @(e/place! run "tom" "library")
      (reset! seen [])
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :put-down {:item "dagger"})))
        (is (= 1 (count @seen)))
        (is (= #{["tom" dagger]} (learned run from))))
      (finally (e/stop-run run)))))

(deftest what-an-operator-command-emits-is-checked
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)})]
    (try
      @(e/place! run "tom" "library")
      (testing "a placing is seen only where it lands: Tom doesn't see Mrs Ashe put into the priest hole"
        (reset! seen [])
        @(e/place! run "mrs-ashe" "priest-hole")
        (is (empty? @seen))
        (is (not (knows? run "tom" hole))))
      (testing "a command whose events name a hidden thing in front of Tom"
        @(e/place! run "mrs-ashe" "library")
        (reset! seen [])
        (let [from (count (e/events run))
              with-command (update-in run [:scenario :commands] (fnil conj [])
                                      {:name :drop-dagger :doc "Drop the dagger in front of Tom."
                                       :events (fn [_ _] [(assoc (dagger-down ["tom"]) :actor "mrs-ashe")])})]
          @(e/command! with-command :drop-dagger)
          (is (= 1 (count @seen)))
          (is (= #{["tom" dagger]} (learned run from)))))
      (finally (e/stop-run run)))))

(deftest what-the-round-itself-changes-is-checked
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0)
                    :llm-impl (llm/mock (constantly {:tool :pass}))})
        dropped (atom false)
        ;; a system whose tick puts the dagger down in front of Tom once, as a
        ;; delivery or a job's end emits a thing with no agent's action behind it
        with-system (update-in run [:scenario :systems] (fnil conj [])
                               {:name :drop-dagger
                                :tick (fn [_ _] (when (compare-and-set! dropped false true)
                                                  [(dagger-down ["tom"])]))})]
    (try
      @(e/place! run "tom" "library")
      (reset! seen [])
      (let [from (count (e/events run))]
        (round/run-round! with-system)
        (is (= 1 (count @seen)))
        (is (= #{["tom" dagger]} (learned run from)))
        (is (= (:known (e/world run)) (:known (w/replay (store/read-events (:dir run)))))))
      (finally (e/stop-run run)))))

(deftest a-failed-sight-call-records-a-failure-and-teaches-nothing
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen :throw)})]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :walk {:to "priest-hole"})))
        (is (empty? (learned run from)))
        (is (= 1 (count (filter #(= :knowledge/failed (:type %)) (subvec (e/events run) from))))))
      (finally (e/stop-run run)))))

(deftest the-default-mock-teaches-nothing-by-sight
  (let [run (start)]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :walk {:to "priest-hole"})))
        (is (pos? (count (filter #(= "decision/knowledge" (:agent %)) (store/read-llm (:dir run))))))
        (is (empty? (learned run from))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Uncovering in the course of work: the request, rolls and learning (Phase 3b)

(defn- library-job
  "Tom's job in the library, `id` its job id."
  ([] (library-job "job-1"))
  ([id] {:id id :actor "tom" :place "library" :doing "dusting the shelves" :started 1}))

(defn- applied [world events]
  (reduce (fn [wd e] (w/apply-stamped wd (assoc e :id (inc (:seq wd))))) world events))

(defn- answered
  "Every question in `request` answered with the level at `index`."
  [request index]
  (into {} (for [q (keys (:questions request))]
             [q {:type :score :score index :confidence 1.0
                 :probabilities {(keyword (str index)) 1.0}}])))

(deftest uncovered-asks-about-what-is-hidden-where-the-work-is
  (let [run (start)]
    (try
      (let [world (e/world run)
            tom (get-in world [:agents "tom" :name])
            {:keys [state questions asked] :as request} (knowledge-judge/uncovered-request world (library-job) {:minutes 30})]
        (is (= [dagger hole] (mapv :subject asked)) "the letter lies in the hole, not in the library")
        (is (= (mapv #(knowledge/revision world %) [dagger hole]) (mapv :revision asked)))
        (is (= (mapv #(knowledge/describe-subject world %) [dagger hole]) (:hidden_things state)))
        (is (not-any? :known_by (:hidden_things state)))
        (is (= {:worker tom :doing "dusting the shelves" :minutes 30} (:activity state)))
        (is (= (get-in world [:space :locations "library" :name]) (:place state)))
        (is (= [(knowledge-judge/uncovered-question world 0 tom) (knowledge-judge/uncovered-question world 1 tom)]
               (vals questions)))
        (is (= (:criteria (prompts/score-template world "decisions/knowledge/uncovered.md" {:worker tom}))
               (get-in questions [:q0 :criteria])))
        (is (= (count prompts/likelihood-levels) (count (get-in questions [:q0 :criteria]))))
        (testing "an act's activity has no minutes"
          (is (not (contains? (:activity (:state (knowledge-judge/uncovered-request world (library-job) {:minutes 0})))
                              :minutes))))
        (testing "the default mock answers impossible: nothing rolled"
          (is (empty? (knowledge-judge/uncovered-rolls world (library-job) asked
                                                       (knowledge-judge/mock-answers request))))))
      (finally (e/stop-run run)))))

(deftest no-uncovered-request-when-nobody-could-come-on-anything
  (let [run (start)]
    (try
      (let [world (e/world run)]
        (testing "a worker who knows it all"
          (is (nil? (knowledge-judge/uncovered-request world (assoc (library-job) :actor "mrs-ashe") {:minutes 30}))))
        (testing "nothing hidden at the place"
          (is (nil? (knowledge-judge/uncovered-request world (assoc (library-job) :place "kitchen") {:minutes 30}))))
        (testing "a sleeping worker"
          (let [asleep (applied world [(occupation/occupy world "tom" "asleep" 10 {:asleep? true})])]
            (is (nil? (knowledge-judge/uncovered-request asleep (library-job) {:minutes 30}))))))
      (finally (e/stop-run run))))
  (testing "a world with nothing hidden"
    (let [run (e/start-run :hamlet {:llm :mock :offline? true :test? true :run-id (str (gensym "knowledge-jev-hamlet-"))})]
      (try
        (let [world (e/world run)
              id (first (keys (:agents world)))]
          (is (nil? (knowledge-judge/uncovered-request
                     world {:id "job-1" :actor id :place (get-in world [:agents id :location]) :doing "looking about"}
                     {:minutes 30}))))
        (finally (e/stop-run run))))))

(deftest uncovered-rolls-are-seeded-by-job-and-subject
  (let [run (start)]
    (try
      (let [world (e/world run)
            {:keys [asked] :as request} (knowledge-judge/uncovered-request world (library-job) {:minutes 30})
            certain (dec (count prompts/likelihood-levels))
            rolled (knowledge-judge/uncovered-rolls world (library-job) asked (answered request certain))]
        (testing "certain always uncovers"
          (is (= [:uncovered :uncovered] (mapv #(get-in % [:data :outcome]) rolled)))
          (is (every? #(and (= :knowledge/uncovered-rolled (:type %)) (= :operator (:visible-to %)) (= "tom" (:actor %)))
                      rolled))
          (is (= (mapv :subject asked) (mapv #(get-in % [:data :subject]) rolled)))
          (is (every? string? (map #(narrate/describe % (narrate/names world)) rolled))))
        (testing "impossible is never rolled"
          (is (empty? (knowledge-judge/uncovered-rolls world (library-job) asked (answered request 0)))))
        (testing "the roll is keyed by the job and the subject"
          (let [other (knowledge-judge/uncovered-rolls world (library-job "job-2") asked (answered request 2))
                these (knowledge-judge/uncovered-rolls world (library-job) asked (answered request 2))]
            (is (= [:uncovered "job-1" dagger] (get-in (first these) [:data :roll-key])))
            (is (not= (get-in (first these) [:data :roll-key]) (get-in (first other) [:data :roll-key])))
            (is (= (rng/roll world [:uncovered "job-1" dagger] 100) (get-in (first these) [:data :roll])))
            (is (every? #(= (if (< (get-in % [:data :roll]) (prompts/likelihood-odds "even")) :uncovered :missed)
                            (get-in % [:data :outcome]))
                        (concat these other))))))
      (finally (e/stop-run run)))))

(deftest uncovered-learned-skips-what-was-learned-meanwhile
  (let [run (start)]
    (try
      (let [world (e/world run)
            {:keys [asked] :as request} (knowledge-judge/uncovered-request world (library-job) {:minutes 30})
            rolled (knowledge-judge/uncovered-rolls world (library-job) asked
                                                    (answered request (dec (count prompts/likelihood-levels))))]
        (is (= [(knowledge/learned world "tom" dagger) (knowledge/learned world "tom" hole)]
               (knowledge-judge/uncovered-learned world rolled)))
        (let [meanwhile (applied world [(knowledge/learned world "tom" dagger)])]
          (is (= [(knowledge/learned meanwhile "tom" hole)]
                 (knowledge-judge/uncovered-learned meanwhile rolled))))
        (testing "a miss teaches nothing"
          (is (empty? (knowledge-judge/uncovered-learned
                       world (mapv #(assoc-in % [:data :outcome] :missed) rolled))))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; Uncovering in the engine (Phase 3c): a job's end and an immediate act

(defn- judging
  "A model whose judge reports nothing changed and whose activity check
  allows; everyone else passes."
  []
  (llm/mock (fn [ctx]
              (case (:role ctx)
                :judge {:tool :judge :args {:summary "Done." :changes []}}
                :adjudicator {:tool :check-activity :args {:allowed true}}
                {:tool :pass}))))

(def certain "The score of the highest likelihood level." (dec (count prompts/likelihood-levels)))

(defn- judge-content
  "The user message of the run's first call to the scene judge."
  [run]
  (get-in (first (filter #(= "judge" (:agent %)) (store/read-llm (:dir run)))) [:messages 1 :content]))

(defn- types-from [run from]
  (mapv :type (subvec (e/events run) from)))

(defn- index-of [xs x] (.indexOf ^java.util.List xs x))

(defn- tom-dusts!
  "Tom spends half an hour dusting in the library, and the round runs to
  its end. The event count before."
  [run]
  @(e/place! run "tom" "library")
  (let [from (count (e/events run))]
    (is (:ok (try! run "tom" :spend-time {:doing "dusting the shelves" :hours 0.5})))
    (e/auto! run 1)
    (is (= :idle (e/wait-idle run 60000)))
    from))

(deftest a-job-that-uncovers-a-hidden-thing-teaches-the-worker
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen certain) :llm-impl (judging)})]
    (try
      (let [from (tom-dusts! run)
            types (types-from run from)
            world (e/world run)
            names (mapv #(:name (knowledge/describe-subject world %)) [dagger hole])]
        (is (= 1 (count @seen)))
        (is (= :uncovered (get-in (first @seen) [:ctx :mode])))
        (is (= #{["tom" dagger] ["tom" hole]} (learned run from)))
        (testing "rolled, then learned, before the job's end"
          (is (< (index-of types :knowledge/uncovered-rolled) (index-of types :knowledge/learned)
                 (index-of types :item/work-done))))
        (testing "the judge is told what was come on, and the scene now holds it"
          (let [content (judge-content run)]
            (is (str/includes? content (prompts/render world "judges/scene-uncovered.md"
                                                       {:things (str/join ", " names)})))
            (is (str/includes? content "\"dagger\""))))
        (testing "Tom now sees the dagger"
          (is (contains? (:items (knowledge/world-for world "tom")) "dagger")))
        (testing "replay gives the same knowledge"
          (is (= (:known world) (:known (w/replay (store/read-events (:dir run))))))))
      (finally (e/stop-run run)))))

(deftest the-default-mock-uncovers-nothing
  (let [run (start {:llm-impl (judging)})]
    (try
      (let [from (tom-dusts! run)]
        (is (some #(= :item/work-done %) (types-from run from)))
        (is (= 1 (count (filter #(= "decision/knowledge" (:agent %)) (store/read-llm (:dir run))))))
        (is (empty? (learned run from)))
        (is (not (str/includes? (judge-content run) "\"dagger\"")))
        (is (not (contains? (:items (knowledge/world-for (e/world run) "tom")) "dagger"))))
      (finally (e/stop-run run)))))

(deftest a-failed-uncovered-call-records-a-failure-and-the-job-still-ends
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen :throw) :llm-impl (judging)})]
    (try
      (let [from (tom-dusts! run)
            types (types-from run from)]
        (is (= 1 (count @seen)))
        (is (empty? (learned run from)))
        (is (= 1 (count (filter #{:knowledge/failed} types))))
        (is (some #{:item/work-done} types)))
      (finally (e/stop-run run)))))

(deftest nothing-is-uncovered-at-the-cost-limit
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen certain) :llm-impl (judging) :max-cost 0})]
    (try
      @(e/place! run "tom" "library")
      (let [world (e/world run)
            job {:id "job-1" :actor "tom" :place "library" :doing "dusting" :items [] :started 1}]
        (is (= {:records [] :events [] :failed nil :world world :uncovered []}
               (judges/ask-uncovered run world job {:minutes 30})))
        (is (empty? @seen)))
      (finally (e/stop-run run)))))

(deftest an-act-that-uncovers-a-hidden-thing-teaches-the-actor
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen certain) :llm-impl (judging)})]
    (try
      @(e/place! run "tom" "library")
      (let [from (count (e/events run))
            result (try! run "tom" :act-on {:on ["mrs-ashe"] :doing "helping Mrs Ashe lift down the heavy books"})
            types (types-from run from)
            world (e/world run)]
        (is (:ok result))
        (is (= [:uncovered] (map #(get-in % [:ctx :mode]) @seen)) "no sight check: the rolls are the operator's")
        (is (= #{["tom" dagger] ["tom" hole]} (learned run from)))
        (is (< (index-of types :knowledge/uncovered-rolled) (index-of types :knowledge/learned)
               (index-of types :person/acted-on)))
        (is (str/includes? (judge-content run)
                           (prompts/render world "judges/scene-uncovered.md"
                                           {:things (str/join ", " (map #(:name (knowledge/describe-subject world %)) [dagger hole]))})))
        (is (= (:known world) (:known (w/replay (store/read-events (:dir run)))))))
      (finally (e/stop-run run)))))

(deftest a-knower-acting-with-a-hidden-thing-in-front-of-someone-is-checked
  (let [seen (atom [])
        run (start {:decider-impl (scoring seen 2.0) :llm-impl (judging)})]
    (try
      @(e/place! run "tom" "library")
      @(e/place! run "father-gale" "library")
      (reset! seen [])
      (let [from (count (e/events run))]
        (is (:ok (try! run "mrs-ashe" :act-on {:on ["father-gale"] :with ["dagger"]
                                               :doing "showing Father Gale the dagger's edge"})))
        (testing "the sight is asked about (and, Father Gale having the chalice here, what Mrs Ashe came on)"
          (is (= #{:noticed :uncovered} (set (map #(get-in % [:ctx :mode]) @seen)))))
        (testing "the act names the dagger, so the onlookers who didn't know it are asked"
          (is (= #{["tom" dagger] ["father-gale" dagger]}
                 (set (filter #(= dagger (second %)) (learned run from)))))))
      (finally (e/stop-run run)))))
