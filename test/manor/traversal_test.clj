(ns manor.traversal-test
  "A walk stopped on the way (manor.judging.traversal): the candidates on a
  path, and reading the decision model's probabilities into the first
  candidate that stops the walker, and the decision request about them
  (its state, one question per candidate, the answers read back).
  Candidates on the test household
  (test/fixtures/household.edn), where the secretary's room leads to the
  study through the gallery, the staircase and the entrance hall."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.core.custody :as custody]
            [manor.core.occupation :as occupation]
            [manor.core.space :as space]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.engine.turn :as turn]
            [manor.io.decisions :as decisions]
            [manor.io.store :as store]
            [manor.judging.traversal :as traversal]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.recent :as recent]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(defn- action [run n] (first (filter #(= n (:name %)) (:actions run))))

(def ^:private candidates
  "Along a path: two people in the yard, then one at the gate."
  [{:id "cook" :place "yard"} {:id "groom" :place "yard"} {:id "guard" :place "gate"}])

(deftest stops-over-a-half
  (is (traversal/stops? 0.86))
  (is (traversal/stops? 0.51))
  (is (not (traversal/stops? 0.5)))
  (is (not (traversal/stops? 0.08))))

(deftest the-first-stopper-along-the-path
  (testing "nobody stops the walker"
    (is (nil? (traversal/first-stopper candidates {"cook" 0.08 "groom" 0.1 "guard" 0.3})))
    (is (nil? (traversal/first-stopper [] {}))))
  (testing "the only one who does"
    (is (= "guard" (:id (traversal/first-stopper candidates {"cook" 0.08 "groom" 0.1 "guard" 0.86})))))
  (testing "the earlier place wins, whatever the later probability"
    (is (= "groom" (:id (traversal/first-stopper candidates {"cook" 0.08 "groom" 0.6 "guard" 0.99})))))
  (testing "in one place, the first listed"
    (is (= "cook" (:id (traversal/first-stopper candidates {"cook" 0.7 "groom" 0.9 "guard" 0.2})))))
  (testing "a candidate with no probability is an error"
    (is (thrown? clojure.lang.ExceptionInfo (traversal/first-stopper candidates {"cook" 0.08})))))

;; ---------------------------------------------------------------------------
;; Candidates

(defn- household-world
  "The test household's starting world, from a mock run stopped at once."
  []
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true
                                     :run-id (str (gensym "traversal-"))})]
    (try (e/world run) (finally (e/stop-run run)))))

(defn- at [world id place] (w/apply-event world {:type :agent/placed :data {:id id :to place}}))

(defn- busy [world id activity & [opts]]
  (w/apply-event world (occupation/occupy world id activity (+ 10 (:round world)) opts)))

(defn- setting
  "Hale in the secretary's room; everyone else in the house placed by
  `places`, and occupied by `doing` (id to activity)."
  [world places doing]
  (reduce-kv busy
             (reduce-kv at (at world "hale" "secretarys-room") places)
             doing))

(def ^:private path ["gallery" "staircase" "entrance-hall" "study"])

(defn- found [world] (traversal/candidates world "hale" path))

(defn- ids [world] (map :id (traversal/in-order (found world))))

(deftest the-path-is-the-one-walked
  (is (= path (space/walk-path (household-world) "secretarys-room" "study"))))

(deftest candidates-on-a-path
  (let [world (household-world)]
    (testing "someone busy in a place passed through is a candidate, with their place and activity"
      (let [w (setting world {"pugh" "staircase"} {"pugh" "sweeping the stairs"})]
        (is (= [{:place "staircase"
                 :people [{:id "pugh" :place "staircase" :activity "sweeping the stairs"}]
                 :connections []}]
               (found w)))
        (is (= [{:id "pugh" :place "staircase" :activity "sweeping the stairs"}]
               (traversal/in-order (found w))))))
    (testing "someone idle there is not, and a path with nobody gives nothing"
      (is (= [] (found (setting world {"pugh" "staircase"} {}))))
      (is (= [] (traversal/in-order []))))
    (testing "asleep, hibernating, already interrupted, unconscious or dead: not a candidate"
      (let [w (setting world {"pugh" "staircase"} {"pugh" "sweeping the stairs"})]
        (is (empty? (found (setting world {"pugh" "staircase"} {}))))
        (is (empty? (found (busy w "pugh" "asleep" {:asleep? true}))))
        (is (empty? (found (w/apply-event w (occupation/hibernate w "pugh" "dusting")))))
        (is (empty? (found (w/apply-event w (occupation/interrupt w "pugh" "lord-claudeworth")))))
        (is (empty? (found (assoc-in w [:agents "pugh" :physical :consciousness] {:level :disabled :cause "a blow"}))))
        (is (empty? (found (assoc-in w [:agents "pugh" :status] :dead))))))
    (testing "not at the destination, nor at the place left"
      (is (empty? (found (setting world {"pugh" "study" "lord-claudeworth" "secretarys-room"}
                                  {"pugh" "dusting" "lord-claudeworth" "reading"})))))
    (testing "not the walker, nor anyone in their party"
      (let [w (setting world {"lady-claudeworth" "secretarys-room"} {})
            w (w/apply-event w (custody/started w "lady-claudeworth" "hale"))
            w (busy (at w "lady-claudeworth" "gallery") "lady-claudeworth" "admiring the watercolours")]
        (is (= ["lady-claudeworth"] (:people (custody/party w "hale"))))
        (is (empty? (found w)))
        (is (empty? (traversal/candidates (busy (at world "hale" "gallery") "hale" "musing") "hale" path)))))
    (testing "places in path order, and within one place by id"
      (let [w (setting world {"pugh" "entrance-hall" "lord-claudeworth" "entrance-hall" "lady-claudeworth" "gallery"}
                       {"pugh" "dusting" "lord-claudeworth" "waiting" "lady-claudeworth" "looking at pictures"})]
        (is (= ["gallery" "entrance-hall"] (map :place (found w))))
        (is (= ["lady-claudeworth" "lord-claudeworth" "pugh"] (ids w)))))))

;; ---------------------------------------------------------------------------
;; The decision request

(defn- walk-to-study
  "Hale on his way to the study, with the countess busy on the staircase and two
  more in the entrance hall; the gallery passed empty."
  [world]
  (setting world {"lady-claudeworth" "staircase" "pugh" "entrance-hall" "lord-claudeworth" "entrance-hall"}
           {"lady-claudeworth" "arranging flowers on the landing" "pugh" "keeping the hall door"
            "lord-claudeworth" "waiting for the post"}))

(deftest the-state-the-decision-model-reads
  (let [world (walk-to-study (household-world))
        w (-> world
              (assoc-in [:agents "hale" :situation] "secretly owes the bookmaker")
              (assoc-in [:agents "hale" :inner] {:mood "anxious"})
              (assoc-in [:agents "hale" :temperament] {:boldness 2})
              (assoc-in [:agents "hale" :notes] [{:round 0 :text "jotted"}])
              (assoc-in [:agents "hale" :relations] {"lord-claudeworth" [{:round 0 :feeling "wary" :because "a sharp word"}]})
              (assoc-in [:agents "lady-claudeworth" :situation] "hers alone")
              (assoc-in [:agents "hale" :aspects] {:dress "ink on his cuff"}))
        {:keys [state questions places candidates path]} (traversal/ask w "hale" "study")]
    (testing "the walker, where from and to, and only the places with candidates, in path order"
      (is (= path ["gallery" "staircase" "entrance-hall" "study"]))
      (is (= #{:moving-agent :from :to :passing} (set (keys state))))
      (is (= "Hale" (get-in state [:moving-agent :name])))
      (is (= {:dress "ink on his cuff"} (get-in state [:moving-agent :aspects])))
      (is (string? (get-in state [:moving-agent :position])))
      (is (= "Study" (:to state)))
      (is (= (:name (space/location w "secretarys-room")) (:from state)))
      (is (= [(:name (space/location w "staircase")) (:name (space/location w "entrance-hall"))]
             (map :name (:passing state))))
      (is (= (:desc (space/location w "staircase")) (get-in state [:passing 0 :description]))))
    (testing "each candidate by name, position and activity, in the order first-stopper reads them"
      (is (= ["Lady Claudeworth" "Lord Claudeworth" "Pugh"] (mapcat #(map :name (:people %)) (:passing state))))
      (is (= ["lady-claudeworth" "lord-claudeworth" "pugh"] (map :id candidates)))
      (is (= "keeping the hall door" (get-in state [:passing 1 :people 1 :activity])))
      (is (every? :position (mapcat :people (:passing state)))))
    (testing "the walker's party and what they carry go with them"
      (is (= ["Pocket notebook"] (map :name (get-in state [:moving-agent :carrying]))))
      (is (every? #(and (:description %) (not (:desc %))) (get-in state [:moving-agent :carrying]))
          "a thing's description is keyed as a place's is")
      (let [w2 (-> (at w "lady-claudeworth" "secretarys-room")
                   (as-> x (w/apply-event x (custody/started x "lady-claudeworth" "hale"))))
            st (:state (traversal/ask w2 "hale" "study"))]
        (is (= ["Lady Claudeworth"] (map :name (get-in st [:moving-agent :with_them]))))
        (is (not-any? #{"Lady Claudeworth"} (mapcat #(map :name (:people %)) (:passing st))))))
    (testing "the walker in full: what the engine holds about them, their feelings by name"
      (let [me (:moving-agent state)]
        (is (= "secretly owes the bookmaker" (:situation me)))
        (is (= {:mood "anxious"} (:inner me)))
        (is (= {:boldness 2} (:temperament me)))
        (is (= (:persona (w/agent w "hale")) (:persona me)))
        (is (= ["Lord Claudeworth"] (keys (:feelings me))))
        (is (= "wary" (get-in me [:feelings "Lord Claudeworth" 0 :feeling])))))
    (testing "the candidates only as others see them, no notes, and no ids"
      (is (every? #(empty? (select-keys % [:persona :situation :inner :goals :temperament :relations :feelings]))
                  (mapcat :people (:passing state))))
      (let [text (pr-str state)]
        (doseq [absent ["jotted" ":notes" ":relations" ":id"]]
          (is (not (str/includes? text absent)) absent))))
    (testing "one question per candidate, a noul pointing at its candidate, sendable"
      (is (= 3 (count questions)))
      (is (every? #(= :noul (:type %)) (vals questions)))
      (is (= #{:true :false} (set (keys (:criteria (first (vals questions)))))))
      (is (= ["`passing[0].people[0]`" "`passing[1].people[0]`" "`passing[1].people[1]`"]
             (map #(get-in % [:instructions :candidate]) (vals questions))))
      (is (nil? (decisions/check-request {:model "~typesafe/jev-latest" :state state :questions questions}))))
    (testing "the places are the candidates'"
      (is (= ["staircase" "entrance-hall"] (map :place places))))))

(deftest no-candidate-no-request
  (let [world (household-world)]
    (is (nil? (traversal/ask (setting world {} {}) "hale" "study")))
    (is (nil? (traversal/ask (setting world {"pugh" "study"} {"pugh" "dusting"}) "hale" "study")))))

(deftest answers-read-back-into-the-first-stopper
  (let [world (walk-to-study (household-world))
        {:keys [state questions places candidates]} (traversal/ask world "hale" "study")
        request {:model "~typesafe/jev-latest" :state state :questions questions}
        decide (fn [policy]
                 (let [{:keys [answers]} (decisions/decide (decisions/mock policy) request)]
                   (traversal/probabilities places (decisions/check-answers questions answers))))]
    (testing "the mock's default, no (0.0), stops nobody"
      (let [ps (decide nil)]
        (is (= {"lady-claudeworth" 0.0 "lord-claudeworth" 0.0 "pugh" 0.0} ps))
        (is (nil? (traversal/first-stopper candidates ps)))))
    (testing "a yes for the one keeping the door stops the walker there"
      (let [door (some (fn [[k q]] (when (= "`passing[1].people[1]`" (get-in q [:instructions :candidate])) k))
                       questions)
            ps (decide (constantly {door {:type :noul :noul 0.9}}))]
        (is (= 0.9 (ps "pugh")))
        (is (= {:id "pugh" :place "entrance-hall" :activity "keeping the hall door"}
               (traversal/first-stopper candidates ps)))))
    (testing "a missing answer leaves the candidate without a probability, which first-stopper refuses"
      (is (thrown? clojure.lang.ExceptionInfo
                   (traversal/first-stopper candidates (traversal/probabilities places {})))))))

;; ---------------------------------------------------------------------------
;; walk asks (phase 4)

(defn- stops-policy
  "A mock decider's policy: yes (0.9) for the candidates in `stoppers`
  (ids), by the question walk's ctx names for each; no for the rest."
  [stoppers]
  (fn [{:keys [ctx]}]
    (into {} (for [id stoppers :let [k (get-in ctx [:question-of id])] :when k]
               [k {:type :noul :noul 0.9}]))))

(defn- walk-run
  "The test household with `decider` (a manor.io.decisions/Decider; the
  free mock by default), Hale in the secretary's room, each of `places`
  placed and each of `doing` occupied."
  [& [{:keys [decider places doing]}]]
  (let [run (e/start-run :household (cond-> {:llm :mock :offline? true :test? true :gm :off
                                             :run-id (str (gensym "traversal-walk-"))}
                                      decider (assoc :decider-impl decider)))]
    (doseq [[id place] places] @(e/place! run id place))
    (doseq [[id activity] doing]
      (e/emit! run [(occupation/occupy (e/world run) id activity (+ 10 (:round (e/world run))))]))
    run))

(defn- walk-call
  "Hale's (or `actor`'s) call of walk to `to` through the turn's tool-call
  handling, with no queries left this turn: [turn-state reply]."
  ([run to] (walk-call run "hale" to {:finals [] :queries 0 :used []}))
  ([run actor to st]
   (let [st (turn/handle-call run actor (a/by-name (:actions run)) {:max-queries 0 :max-finals 1}
                              (assoc st :replies []) {:id "w" :name "walk" :arguments {:to to}})]
     [(dissoc st :replies) (:content (first (:replies st)))])))

(defn- decisions-logged [run] (filter :decision? (store/read-llm (:dir run))))
(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))
(defn- replays? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))

(deftest a-walk-with-nobody-on-the-way-asks-nothing
  (let [run (walk-run {:places {"pugh" "study"} :doing {"pugh" "dusting"}})]
    (try
      (is (= :free (a/kind (action run :walk) (e/world run) "hale" {:to "study"})))
      (let [[_ reply] (walk-call run "study")]
        (is (= "study" (space/location-of (e/world run) "hale")))
        (is (str/includes? reply "\"here\""))
        (is (empty? (decisions-logged run)))
        (is (empty? (of-type run :traversal/stopped))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-walk-past-someone-asks-once-and-arrives-when-let-by
  (let [run (walk-run {:places {"pugh" "staircase"} :doing {"pugh" "sweeping the stairs"}})]
    (try
      (is (= :query (a/kind (action run :walk) (e/world run) "hale" {:to "study"})))
      (let [[st reply] (walk-call run "study")
            [move] (filter #(= "hale" (:actor %)) (of-type run :agent/moved))]
        (is (= "study" (space/location-of (e/world run) "hale")))
        (is (= {:from "secretarys-room" :to "study" :via ["gallery" "staircase" "entrance-hall"]} (:data move)))
        (is (str/includes? reply "\"here\""))
        (is (= 0 (:queries st)) "not counted towards :max-queries, though none were left")
        (is (= 1 (count (decisions-logged run))))
        (is (= "decision/traversal" (:agent (first (decisions-logged run)))))
        (is (zero? (get-in (e/world run) [:usage "decision/traversal" :cost] 0)) "the mock costs nothing")
        (is (empty? (of-type run :traversal/stopped))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-walk-stopped-on-the-way
  (let [run (walk-run {:decider (decisions/mock (stops-policy ["pugh"]))
                       :places {"pugh" "staircase" "lord-claudeworth" "study"}
                       :doing {"pugh" "keeping the stairs"}})]
    (try
      (let [[st reply] (walk-call run "study")
            [move] (filter #(= "hale" (:actor %)) (of-type run :agent/moved))
            [stopped] (of-type run :traversal/stopped)]
        (testing "the walker stands in the stopper's place, the move says so"
          (is (= "staircase" (space/location-of (e/world run) "hale")))
          (is (= {:from "secretarys-room" :to "staircase" :via ["gallery"]} (:data move)))
          (is (= #{"hale" "pugh"} (:visible-to move)) "seen in the place it ends, not at the destination"))
        (testing ":traversal/stopped records who, by whom, where, where to, the stopper's activity and how likely"
          (is (= "hale" (:actor stopped)))
          (is (= {:by "pugh" :at "staircase" :to "study" :activity "keeping the stairs" :probability 0.9} (:data stopped)))
          (is (= #{"hale" "pugh"} (:visible-to stopped)))
          (is (not (w/visible-to? stopped "lord-claudeworth"))))
        (let [world (e/world run)
              facts [(:name (space/location world "staircase")) (:name (w/agent world "pugh")) "keeping the stairs"]]
          (testing "the reply: the stopped line first, from the event's facts, then the place they stand in"
            (let [[line view] (str/split reply #"\n" 2)]
              (is (every? #(str/includes? line %) facts))
              (is (not (str/includes? line (:name (space/location world "study")))) "the destination isn't claimed")
              (is (= (traversal/stopped-line world stopped) line))
              (is (= (:name (space/location world "staircase")) (get-in (json/read-value view json/keyword-keys-object-mapper) [:here :name])))))
          (testing "narrated for whoever sees it, the walker in their later prompts too"
            (let [line (narrate/describe stopped (narrate/names world))]
              (is (every? #(str/includes? line %) (cons (:name (w/agent world "hale")) facts))))
            (doseq [viewer ["pugh" "hale"]]
              (is (some #(str/includes? % "keeping the stairs") (recent/lines world (e/events run) viewer 30)) viewer))))
        (testing "they can walk again in the same turn: from the stopper's place, nobody is on the way"
          (let [[_ reply2] (walk-call run "hale" "study" st)]
            (is (str/includes? reply2 "\"here\""))
            (is (= "study" (space/location-of (e/world run) "hale")))
            (is (= 1 (count (decisions-logged run)))))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest the-first-stopper-on-the-path-wins
  (let [run (walk-run {:decider (decisions/mock (stops-policy ["pugh" "lady-claudeworth"]))
                       :places {"lady-claudeworth" "gallery" "pugh" "staircase"}
                       :doing {"lady-claudeworth" "admiring the watercolours" "pugh" "keeping the stairs"}})]
    (try
      (walk-call run "study")
      (is (= "gallery" (space/location-of (e/world run) "hale")))
      (is (= "lady-claudeworth" (get-in (first (of-type run :traversal/stopped)) [:data :by])))
      (is (nil? (get-in (last (of-type run :agent/moved)) [:data :via])) "the gallery is next door")
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest the-party-stops-with-the-walker
  (let [run (walk-run {:decider (decisions/mock (stops-policy ["pugh"]))
                       :places {"pugh" "staircase" "lady-claudeworth" "secretarys-room"}
                       :doing {"pugh" "keeping the stairs"}})]
    (try
      (is (:ok (resolve/resolve! run "lady-claudeworth" (action run :follow) {:who "hale"})))
      (walk-call run "study")
      (is (= "staircase" (space/location-of (e/world run) "hale")))
      (is (= "staircase" (space/location-of (e/world run) "lady-claudeworth")))
      (let [along (last (filter #(= "lady-claudeworth" (:actor %)) (of-type run :agent/moved)))]
        (is (= {:from "secretarys-room" :to "staircase" :via ["gallery"] :with "hale"} (:data along))))
      (is (contains? (:visible-to (first (of-type run :traversal/stopped))) "lady-claudeworth"))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-failed-decision-leaves-the-walker-where-they-were
  (let [failing (reify decisions/Decider
                  (decide [_ _] (throw (ex-info "the decision model is down" {}))))
        run (walk-run {:decider failing :places {"pugh" "staircase"} :doing {"pugh" "sweeping the stairs"}})]
    (try
      (let [[st reply] (walk-call run "study")]
        (is (= "secretarys-room" (space/location-of (e/world run) "hale")))
        (is (= "error: The enquiry failed; try again later." reply))
        (is (= {:task :walk :caller "hale" :reason "the decision model is down"}
               (:data (first (of-type run :adjudication/failed)))))
        (is (empty? (filter #(= "hale" (:actor %)) (of-type run :agent/moved))))
        (is (nil? (get-in st [:uses :walk])) "a failed walk isn't used up"))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest the-world-is-read-again-after-the-call
  (let [run-ref (promise)
        moving (reify decisions/Decider
                 (decide [_ request]
                   ;; while the model is asked, someone else moves the walker
                   (e/emit! @run-ref [{:type :agent/placed :data {:id "hale" :to "kitchen"} :visible-to #{"hale"}}])
                   (decisions/decide (decisions/mock nil) request)))
        run (walk-run {:decider moving :places {"pugh" "staircase"} :doing {"pugh" "sweeping the stairs"}})]
    (deliver run-ref run)
    (try
      (let [[_ reply] (walk-call run "study")]
        (is (= "kitchen" (space/location-of (e/world run) "hale")) "no move from a stale position")
        (is (str/starts-with? reply "rejected: "))
        (is (empty? (filter #(= "hale" (:actor %)) (of-type run :agent/moved)))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-judged-walk-wakes-hibernators-as-any-walk-does
  (let [run (walk-run {:places {"lady-claudeworth" "staircase" "pugh" "study"}
                       :doing {"lady-claudeworth" "arranging flowers"}})]
    (try
      (e/emit! run [(occupation/hibernate (e/world run) "pugh" "at his drawing board")])
      (is (occupation/hibernating? (e/world run) "pugh"))
      (walk-call run "study")
      (is (= 1 (count (decisions-logged run))))
      (is (= "study" (space/location-of (e/world run) "hale")))
      (is (not (occupation/hibernating? (e/world run) "pugh")) "walked in on, he wakes")
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest the-stopped-line-renders-for-every-audience
  (let [world (household-world)
        event (traversal/stopped "hale" {:by "pugh" :place "staircase" :to "study" :activity "keeping the stairs" :probability 0.9}
                                 #{"hale" "pugh"})]
    (doseq [audience prompts/audiences
            :let [line (traversal/stopped-line (prompts/for-audience world audience) event)]]
      (is (every? #(str/includes? line %) [(:name (space/location world "staircase")) (:name (w/agent world "pugh")) "keeping the stairs"])
          (name audience)))
    (testing "the walk's tool text renders for every audience"
      (doseq [audience prompts/audiences]
        (is (string? (prompts/render (prompts/for-audience world audience) "docs/walk.md" {})))))))
