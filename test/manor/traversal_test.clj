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
            [manor.engine.ask :as ask]
            [manor.engine.resolve :as resolve]
            [manor.engine.turn :as turn]
            [manor.io.decisions :as decisions]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.judging.scene :as item-judge]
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
  (testing "in one place, the likeliest of those who stop them; the first listed when equal"
    (is (= "groom" (:id (traversal/first-stopper candidates {"cook" 0.7 "groom" 0.9 "guard" 0.2}))))
    (is (= "cook" (:id (traversal/first-stopper candidates {"cook" 0.9 "groom" 0.7 "guard" 0.95}))))
    (is (= "cook" (:id (traversal/first-stopper candidates {"cook" 0.8 "groom" 0.8 "guard" 0.2})))))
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

(defn- found [world] (traversal/candidates world "hale" "secretarys-room" path))

(defn- ids [world] (map :id (traversal/in-order (found world))))

(deftest the-path-is-the-one-walked
  (is (= path (space/walk-path (household-world) "secretarys-room" "study"))))

(deftest candidates-on-a-path
  (let [world (household-world)]
    (testing "someone busy in a place passed through is a candidate, with their place, how the walk meets it and activity"
      (let [w (setting world {"pugh" "staircase"} {"pugh" "sweeping the stairs"})]
        (is (= [{:place "staircase" :meets :passing
                 :people [{:id "pugh" :place "staircase" :meets :passing :activity "sweeping the stairs"}]
                 :connections []}]
               (found w)))
        (is (= [{:id "pugh" :place "staircase" :meets :passing :activity "sweeping the stairs"}]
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
    (testing "the place left and the destination count too, in the order met: left, passed, entered"
      (let [w (setting world {"pugh" "study" "lord-claudeworth" "secretarys-room" "lady-claudeworth" "gallery"}
                       {"pugh" "dusting" "lord-claudeworth" "reading" "lady-claudeworth" "looking at pictures"})]
        (is (= [["secretarys-room" :leaving] ["gallery" :passing] ["study" :entering]]
               (map (juxt :place :meets) (found w))))
        (is (= ["lord-claudeworth" "lady-claudeworth" "pugh"] (ids w)))
        (is (= [:leaving :passing :entering] (map :meets (traversal/in-order (found w)))))))
    (testing "next door: the place left and the destination, nothing passed"
      (let [w (setting world {"pugh" "gallery" "lord-claudeworth" "secretarys-room"}
                       {"pugh" "dusting" "lord-claudeworth" "reading"})]
        (is (= [["secretarys-room" :leaving] ["gallery" :entering]]
               (map (juxt :place :meets) (traversal/candidates w "hale" "secretarys-room" ["gallery"]))))))
    (testing "not the walker, nor anyone in their party"
      (let [w (setting world {"lady-claudeworth" "secretarys-room"} {})
            w (w/apply-event w (custody/started w "lady-claudeworth" "hale"))
            w (busy (at w "lady-claudeworth" "gallery") "lady-claudeworth" "admiring the watercolours")]
        (is (= ["lady-claudeworth"] (:people (custody/party w "hale"))))
        (is (empty? (found w)))
        (is (empty? (traversal/candidates (busy (at world "hale" "gallery") "hale" "musing") "hale" "secretarys-room" path)))))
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
        {:keys [state questions places candidates path]} (traversal/ask w [] "hale" "study")]
    (testing "the walker, where from and to, and only the places with candidates, in the order met"
      (is (= path ["gallery" "staircase" "entrance-hall" "study"]))
      (is (= #{:moving-agent :from :to :route :places} (set (keys state))))
      (testing "the route: every place of the walk by name, from the place left to the destination"
        (is (= (map #(:name (space/location w %)) (cons "secretarys-room" path)) (:route state))))
      (is (= "Hale" (get-in state [:moving-agent :name])))
      (is (= {:dress "ink on his cuff"} (get-in state [:moving-agent :aspects])))
      (is (string? (get-in state [:moving-agent :position])))
      (is (= "Study" (:to state)))
      (is (= (:name (space/location w "secretarys-room")) (:from state)))
      (is (= [(:name (space/location w "staircase")) (:name (space/location w "entrance-hall"))]
             (map :name (:places state))))
      (is (= (:desc (space/location w "staircase")) (get-in state [:places 0 :description])))
      (is (= ["passing through" "passing through"] (map :walk (:places state))) "how the walk meets each place, as data"))
    (testing "the place left and the destination say so"
      (let [st (:state (traversal/ask (setting w {"pugh" "study" "lord-claudeworth" "secretarys-room"}
                                               {"pugh" "dusting" "lord-claudeworth" "reading"})
                                      [] "hale" "study"))]
        (is (= ["leaving" "passing through" "entering"] (map :walk (:places st))))
        (is (= [(:name (space/location w "secretarys-room")) (:name (space/location w "staircase")) "Study"]
               (map :name (:places st))))))
    (testing "each candidate by name, position and activity, in the order first-stopper reads them"
      (is (= ["Lady Claudeworth" "Lord Claudeworth" "Pugh"] (mapcat #(map :name (:people %)) (:places state))))
      (is (= ["lady-claudeworth" "lord-claudeworth" "pugh"] (map :id candidates)))
      (is (= "keeping the hall door" (get-in state [:places 1 :people 1 :activity])))
      (is (every? :position (mapcat :people (:places state)))))
    (testing "the walker's party and what they carry go with them"
      (is (= ["Pocket notebook"] (map :name (get-in state [:moving-agent :carrying]))))
      (is (every? #(and (:description %) (not (:desc %))) (get-in state [:moving-agent :carrying]))
          "a thing's description is keyed as a place's is")
      (let [w2 (-> (at w "lady-claudeworth" "secretarys-room")
                   (as-> x (w/apply-event x (custody/started x "lady-claudeworth" "hale"))))
            st (:state (traversal/ask w2 [] "hale" "study"))]
        (is (= ["Lady Claudeworth"] (map :name (get-in st [:moving-agent :with_them]))))
        (is (not-any? #{"Lady Claudeworth"} (mapcat #(map :name (:people %)) (:places st))))))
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
                  (mapcat :people (:places state))))
      (let [text (pr-str state)]
        (doseq [absent ["jotted" ":notes" ":relations" ":id"]]
          (is (not (str/includes? text absent)) absent))))
    (testing "one question per candidate, a noul pointing at its candidate, sendable"
      (is (= 3 (count questions)))
      (is (every? #(= :noul (:type %)) (vals questions)))
      (is (= #{:true :false} (set (keys (:criteria (first (vals questions)))))))
      (is (= ["`places[0].people[0]`" "`places[1].people[0]`" "`places[1].people[1]`"]
             (map #(get-in % [:instructions :candidate]) (vals questions))))
      (is (nil? (decisions/check-request {:model "~typesafe/jev-latest" :state state :questions questions}))))
    (testing "the places are the candidates'"
      (is (= ["staircase" "entrance-hall"] (map :place places))))))

(deftest no-candidate-no-request
  (let [world (household-world)]
    (is (nil? (traversal/ask (setting world {} {}) [] "hale" "study")))
    (is (nil? (traversal/ask (setting world {"pugh" "study"} {}) [] "hale" "study")) "someone idle at the destination")
    (is (not (traversal/asks? world "hale" "secretarys-room")) "no walk to where one is")))

(deftest answers-read-back-into-the-first-stopper
  (let [world (walk-to-study (household-world))
        {:keys [state questions places candidates]} (traversal/ask world [] "hale" "study")
        request {:model "~typesafe/jev-latest" :state state :questions questions}
        decide (fn [policy]
                 (let [{:keys [answers]} (decisions/decide (decisions/mock policy) request)]
                   (traversal/probabilities places (decisions/check-answers questions answers))))]
    (testing "the mock's default, no (0.0), stops nobody"
      (let [ps (decide nil)]
        (is (= {"lady-claudeworth" 0.0 "lord-claudeworth" 0.0 "pugh" 0.0} ps))
        (is (nil? (traversal/first-stopper candidates ps)))))
    (testing "a yes for the one keeping the door stops the walker there"
      (let [door (some (fn [[k q]] (when (= "`places[1].people[1]`" (get-in q [:instructions :candidate])) k))
                       questions)
            ps (decide (constantly {door {:type :noul :noul 0.9}}))]
        (is (= 0.9 (ps "pugh")))
        (is (= {:id "pugh" :place "entrance-hall" :meets :passing :activity "keeping the hall door"}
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
  (let [run (walk-run {:places {"pugh" "study"}})]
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

(defn- once
  "A mock policy that answers as `policy` the first time and no after."
  [policy]
  (let [asked (atom 0)]
    (fn [request] (when (= 1 (swap! asked inc)) (policy request)))))

(deftest a-walk-stopped-on-the-way
  (let [run (walk-run {:decider (decisions/mock (once (stops-policy ["pugh"])))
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
        (testing "they can walk again in the same turn: the stopper, now where they set off from, is asked again"
          (let [[_ reply2] (walk-call run "hale" "study" st)]
            (is (str/includes? reply2 "\"here\""))
            (is (= "study" (space/location-of (e/world run) "hale")))
            (is (= 2 (count (decisions-logged run)))))))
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

(defn- reply-line
  "The stopped line and the place named in the view of a stopped walk's `reply`."
  [reply]
  (let [[line view] (str/split reply #"\n" 2)]
    [line (get-in (json/read-value view json/keyword-keys-object-mapper) [:here :name])]))

(deftest a-walk-stopped-where-it-starts
  (let [run (walk-run {:decider (decisions/mock (stops-policy ["lord-claudeworth"]))
                       :places {"lord-claudeworth" "secretarys-room" "pugh" "entrance-hall"}
                       :doing {"lord-claudeworth" "keeping his secretary at his letters"}})]
    (try
      (is (= :query (a/kind (action run :walk) (e/world run) "hale" {:to "study"})))
      (let [[st reply] (walk-call run "study")
            [stopped] (of-type run :traversal/stopped)
            world (e/world run)]
        (testing "the walker doesn't leave: no move at all"
          (is (= "secretarys-room" (space/location-of world "hale")))
          (is (empty? (filter #(= "hale" (:actor %)) (of-type run :agent/moved)))))
        (testing "the event: where they stand is the stopper's place; seen there"
          (is (= {:by "lord-claudeworth" :at "secretarys-room" :to "study" :activity "keeping his secretary at his letters"
                  :probability 0.9} (:data stopped)))
          (is (= #{"hale" "lord-claudeworth"} (:visible-to stopped)))
          (is (not (w/visible-to? stopped "pugh"))))
        (testing "the reply is the stopped line and the view of where they stand, not a rejection"
          (let [[line here] (reply-line reply)]
            (is (= (traversal/stopped-line world stopped) line))
            (is (= (:name (space/location world "secretarys-room")) here))))
        (testing "the walk is used up as any walk is, and they can still act and walk again"
          (is (= ["walk"] (:used st)))
          (let [run-st (assoc st :used [])
                [_ reply2] (walk-call run "hale" "gallery" run-st)]
            (is (not (str/starts-with? reply2 "rejected")))
            (is (= 2 (count (decisions-logged run))) "asked again: he is still in the room left")
            (is (= "secretarys-room" (space/location-of (e/world run) "hale")) "stopped again by the mock"))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-walk-stopped-at-its-destination
  (testing "with places between: they stand in the destination, with the one who stopped them"
    (let [run (walk-run {:decider (decisions/mock (stops-policy ["pugh"]))
                         :places {"pugh" "study" "lady-claudeworth" "entrance-hall"}
                         :doing {"pugh" "keeping the study closed"}})]
      (try
        (let [[_ reply] (walk-call run "study")
              [move] (filter #(= "hale" (:actor %)) (of-type run :agent/moved))
              [stopped] (of-type run :traversal/stopped)
              world (e/world run)]
          (is (= "study" (space/location-of world "hale")))
          (is (= {:from "secretarys-room" :to "study" :via ["gallery" "staircase" "entrance-hall"]} (:data move)))
          (is (= {:by "pugh" :at "study" :to "study" :activity "keeping the study closed"
                  :probability 0.9} (:data stopped)))
          (is (= #{"hale" "pugh"} (:visible-to stopped)) "the people where the walker stands, not those passed")
          (let [[line here] (reply-line reply)]
            (is (= (traversal/stopped-line world stopped) line))
            (is (str/includes? line (:name (space/location world "study"))) "names where they stand")
            (is (= (:name (space/location world "study")) here))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "next door: the same, one step"
    (let [run (walk-run {:decider (decisions/mock (stops-policy ["pugh"]))
                         :places {"pugh" "gallery"}
                         :doing {"pugh" "keeping the gallery closed"}})]
      (try
        (let [[st reply] (walk-call run "gallery")
              [stopped] (of-type run :traversal/stopped)]
          (is (= "gallery" (space/location-of (e/world run) "hale")))
          (is (= [{:from "secretarys-room" :to "gallery"}]
                 (map :data (filter #(= "hale" (:actor %)) (of-type run :agent/moved)))))
          (is (= {:by "pugh" :at "gallery" :to "gallery" :activity "keeping the gallery closed"
                  :probability 0.9} (:data stopped)))
          (is (= #{"hale" "pugh"} (:visible-to stopped)))
          (is (= (:name (space/location (e/world run) "gallery")) (second (reply-line reply))))
          (is (= ["walk"] (:used st))))
        (is (replays? run))
        (finally (e/stop-run run))))))

(deftest the-party-stops-with-the-walker-at-either-end
  (testing "stopped leaving: neither moves"
    (let [run (walk-run {:decider (decisions/mock (stops-policy ["lord-claudeworth"]))
                         :places {"lord-claudeworth" "secretarys-room" "lady-claudeworth" "secretarys-room"}
                         :doing {"lord-claudeworth" "keeping the door"}})]
      (try
        (is (:ok (resolve/resolve! run "lady-claudeworth" (action run :follow) {:who "hale"})))
        (walk-call run "study")
        (is (= ["secretarys-room" "secretarys-room"] (map #(space/location-of (e/world run) %) ["hale" "lady-claudeworth"])))
        (is (empty? (of-type run :agent/moved)))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "stopped at the destination: both stand there"
    (let [run (walk-run {:decider (decisions/mock (stops-policy ["pugh"]))
                         :places {"pugh" "study" "lady-claudeworth" "secretarys-room"}
                         :doing {"pugh" "keeping the study closed"}})]
      (try
        (is (:ok (resolve/resolve! run "lady-claudeworth" (action run :follow) {:who "hale"})))
        (walk-call run "study")
        (is (= ["study" "study"] (map #(space/location-of (e/world run) %) ["hale" "lady-claudeworth"])))
        (is (contains? (:visible-to (first (of-type run :traversal/stopped))) "lady-claudeworth"))
        (is (replays? run))
        (finally (e/stop-run run))))))

;; ---------------------------------------------------------------------------
;; What the walker and the candidates lately saw (3.7)

(defn- said [world who text audience]
  {:type :agent/said :actor who :data {:text text :at (space/location-of world who)} :visible-to (set audience)})

(defn- round-started [round] {:type :round/started :data {:round round} :visible-to :all})

(defn- stamped
  "`world` with `events` applied, and the events stamped as the run's are."
  [world events]
  (reduce (fn [[w evs] e] (let [s (w/stamp w e)] [(w/apply-stamped w s) (conj evs s)]))
          [world []] events))

(deftest what-the-walker-and-candidates-lately-saw
  (let [world (setting (household-world) {"pugh" "staircase"} {"pugh" "keeping the stairs"})
        r (:round world)
        [w evs] (stamped world [(round-started (+ r 1))
                                (said world "pugh" "Very old news." #{"pugh"})
                                (round-started (+ r 2))
                                (said world "hale" "Good morning." #{"hale"})
                                (said world "pugh" "Only for my ears." #{"pugh"})
                                (said world "lady-claudeworth" "Hers alone." #{"lady-claudeworth"})
                                (round-started (+ r 3))
                                (said world "pugh" "Mind the step." #{"pugh" "hale"})])
        st (:state (traversal/ask w evs "hale" "study"))
        pugh (get-in st [:places 0 :people 0])
        hale (:moving-agent st)]
    (testing "each by their own view, stamped as prompts show it, round markers left out"
      (is (some #(str/includes? % "Only for my ears.") (:recent pugh)))
      (is (some #(str/includes? % "Mind the step.") (:recent pugh)))
      (is (not-any? #(str/includes? % "Good morning.") (:recent pugh)) "Hale's own aside isn't Pugh's")
      (is (not-any? #(str/includes? % "Hers alone.") (concat (:recent pugh) (:recent hale))))
      (is (every? #(str/starts-with? % "[") (:recent pugh)))
      (is (= 2 (count (:recent pugh)))))
    (testing "the window: this round and the one before"
      (is (not-any? #(str/includes? % "Very old news.") (:recent pugh))))
    (testing "the walker's own"
      (is (= 2 (count (:recent hale))))
      (is (some #(str/includes? % "Good morning.") (:recent hale))))
    (testing "the cap: the latest lines only"
      (let [many (for [i (range (+ 5 traversal/recent-cap))] (said world "pugh" (str "Line " i ".") #{"pugh"}))
            [w2 evs2] (stamped w (vec many))
            lines (get-in (:state (traversal/ask w2 (into evs evs2) "hale" "study")) [:places 0 :people 0 :recent])]
        (is (= traversal/recent-cap (count lines)))
        (is (str/includes? (last lines) (str "Line " (+ 4 traversal/recent-cap) ".")))))
    (testing "left out when there is nothing"
      (let [st0 (:state (traversal/ask world [] "hale" "study"))]
        (is (not (contains? (get-in st0 [:places 0 :people 0]) :recent)))
        (is (not (contains? (:moving-agent st0) :recent)))))))

(deftest a-second-walk-reads-the-first-stop-and-what-was-said
  (let [run (walk-run {:decider (decisions/mock (stops-policy ["pugh"]))
                       :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
    (try
      (walk-call run "study")
      (is (= "staircase" (space/location-of (e/world run) "hale")))
      (e/emit! run [(said (e/world run) "pugh" "Go on through, Mr Hale." (space/here (e/world run) "pugh"))])
      (walk-call run "study")
      (let [[_ second-call] (decisions-logged run)
            pugh (get-in second-call [:state :places 0 :people 0])
            hale (get-in second-call [:state :moving-agent])
            stop (narrate/describe (first (of-type run :traversal/stopped)) (narrate/names (e/world run)))]
        (is (= "leaving" (get-in second-call [:state :places 0 :walk])) "Pugh is now in the place he leaves")
        (doseq [[who entry] {"pugh" pugh "hale" hale}]
          (is (some #(str/includes? % stop) (:recent entry)) (str who " saw the stop"))
          (is (some #(str/includes? % "Go on through, Mr Hale.") (:recent entry)) (str who " heard what was said"))))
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


;; ---------------------------------------------------------------------------
;; The reaction (phase 6): whoever stopped the walker answers at once

(defn- reacting
  "A mock model policy: whoever is asked about a walker they stopped
  makes `answers`'s calls for them (by id: a call, or several in order),
  or else the asking's own mock answer (they stay stopped); every other
  call passes."
  [answers]
  (fn [{:keys [agent-id asked step role] :as ctx}]
    (cond
      ;; the checks of a judged action, which a policy handed in answers itself
      (= :adjudicator role) {:tool :check-activity :args {:allowed true}}
      (= :judge role) (item-judge/mock-judge ctx)
      :else
    (if asked
      (let [calls (get answers agent-id)]
        (cond (nil? calls) ((:mock asked) ctx)
              (map? calls) calls
              :else (nth calls step {:tool :carry-on})))
      {:tool :pass}))))

(defn- reaction-run
  "`walk-run` with the people asked answering as `answers` says (`reacting`)."
  [answers opts]
  (let [run (e/start-run :household {:llm :mock :llm-impl (llm/mock (reacting answers)) :offline? true :test? true
                                     :gm :off :decider-impl (:decider opts)
                                     :run-id (str (gensym "traversal-reaction-"))})]
    (doseq [[id place] (:places opts)] @(e/place! run id place))
    (doseq [[id activity] (:doing opts)]
      (e/emit! run [(occupation/occupy (e/world run) id activity (+ 10 (:round (e/world run))))]))
    run))

(defn- walk-with-reactions
  "Hale's call of walk to `to` as a turn makes it, the people who stop him
  reacting: the reply."
  [run to]
  (let [react (fn [action args result before] (ask/run-reactions! run "hale" action args result before))
        st (turn/handle-call run "hale" (a/by-name (:actions run)) {:max-queries 0 :max-finals 1 :react react}
                             {:finals [] :queries 0 :used [] :replies []} {:id "w" :name "walk" :arguments {:to to}})]
    (:content (first (:replies st)))))

(defn- asked-logged [run] (filter :asked (store/read-llm (:dir run))))

(deftest the-one-who-stops-a-walker-reacts-at-once
  (testing "keeping them stopped, with a word: the walker stays and is told what was said"
    (let [run (reaction-run {"pugh" [{:tool :stop-them :args {:text "Not this way, Mr Hale."}} {:tool :carry-on}]}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (let [reply (walk-with-reactions run "study")
              [line said kept] (str/split-lines reply)
              view (last (str/split-lines reply))
              world (e/world run)]
          (is (= "staircase" (space/location-of world "hale")))
          (is (= (traversal/stopped-line world (first (of-type run :traversal/stopped))) line))
          (is (str/includes? said "Not this way, Mr Hale."))
          (is (= (narrate/describe (first (of-type run :traversal/kept)) (narrate/names world)) kept))
          (is (= (:name (space/location world "staircase"))
                 (get-in (json/read-value view json/keyword-keys-object-mapper) [:here :name])))
          (is (= #{"pugh"} (set (map :agent (asked-logged run)))) "only the stopper is asked")
          (is (= [{:walker "hale" :at "staircase"}] (map :data (of-type run :traversal/kept))))
          (is (= ["hale"] (map #(get-in % [:data :by]) (of-type run :agent/interrupted)))
              "their activity is set aside, as an interruption sets it aside")
          (is (occupation/engaged? world "pugh") "carry-on takes them back to it")
          (is (not (str/includes? reply "interrupts")) "the walker isn't told they interrupted anyone")
          (is (empty? (of-type run :traversal/let-pass))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "letting them pass: the walker goes on to where they were going, in the same call"
    (let [run (reaction-run {"pugh" {:tool :let-pass :args {:text "Go on, then."}}}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (let [reply (walk-with-reactions run "study")
              world (e/world run)
              [let-pass] (of-type run :traversal/let-pass)]
          (is (= "study" (space/location-of world "hale")))
          (is (= {:walker "hale" :at "staircase"} (:data let-pass)))
          (is (= "pugh" (:actor let-pass)))
          (is (= ["secretarys-room" "staircase"] (map #(get-in % [:data :from]) (filter #(= "hale" (:actor %)) (of-type run :agent/moved)))))
          (testing "the reply: the stop, what was said, that they were let pass, then where they now stand"
            (is (str/includes? reply "Go on, then."))
            (is (str/includes? reply (narrate/describe let-pass (narrate/names world))))
            (is (= (:name (space/location world "study"))
                   (get-in (json/read-value (last (str/split-lines reply)) json/keyword-keys-object-mapper) [:here :name]))))
          (is (= 1 (count (decisions-logged run))) "going on asks the decision model nothing more")
          (is (occupation/engaged? world "pugh")))
        (is (replays? run))
        (finally (e/stop-run run))))))

(deftest keeping-someone-opens-a-turn-of-ones-own
  (testing "free actions after stop-them leave the activity set aside, and carry-on goes back to it"
    (let [run (reaction-run {"pugh" [{:tool :stop-them}
                                     {:tool :say :args {:text "A letter came for you, sir."}}
                                     {:tool :look}
                                     {:tool :carry-on}]}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (let [reply (walk-with-reactions run "study")
              tools (map (comp set :tools) (asked-logged run))]
          (is (str/includes? reply "A letter came for you, sir."))
          (is (every? #(contains? % "carry-on") (rest tools)) "carry-on stays offered after speaking and looking")
          (is (empty? (of-type run :agent/freed)))
          (is (occupation/engaged? (e/world run) "pugh"))
          (is (= "staircase" (space/location-of (e/world run) "hale"))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "spend-time ends the answer and takes up something else in place of the activity"
    (let [run (reaction-run {"pugh" [{:tool :stop-them}
                                     {:tool :spend-time :args {:doing "seeing Mr Hale back to his room" :hours 0.5}}]}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (walk-with-reactions run "study")
        (is (= 2 (count (asked-logged run))))
        (is (not= "keeping the stairs" (:activity (w/busy (e/world run) "pugh"))))
        (is (some? (w/busy (e/world run) "pugh")) "busy with the new activity")
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "pass after stop-them is narrated as stopping the walker, and ends the activity"
    (let [run (reaction-run {"pugh" [{:tool :stop-them}
                                     {:tool :say :args {:text "A letter came for you, sir."}}
                                     {:tool :pass}]}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (let [reply (walk-with-reactions run "study")
              world (e/world run)]
          (is (= "staircase" (space/location-of world "hale")))
          (is (str/includes? reply "A letter came for you, sir."))
          (is (str/includes? reply (narrate/describe (first (of-type run :traversal/held)) (narrate/names world))))
          (is (empty? (of-type run :agent/passed)))
          (is (nil? (w/busy world "pugh")) "a turn-ending action other than carry-on ends it")
          (is (= 3 (count (asked-logged run)))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "a judged turn-ending action: taking hold of the walker is judged within the reaction"
    (let [run (reaction-run {"pugh" [{:tool :stop-them}
                                     {:tool :take-hold :args {:of ["hale"] :doing "taking him by the arm"}}]}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (walk-with-reactions run "study")
        (is (= 2 (count (asked-logged run))) "the judged action ended the answer")
        (is (nil? (w/busy (e/world run) "pugh")))
        (is (empty? (filter #(= :run/pause-requested (:type %)) (e/events run))))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "let-pass after keeping them: the walker goes on and the activity carries on"
    (let [run (reaction-run {"pugh" [{:tool :stop-them :args {:text "One moment."}} {:tool :let-pass}]}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (walk-with-reactions run "study")
        (is (= "study" (space/location-of (e/world run) "hale")))
        (is (occupation/engaged? (e/world run) "pugh"))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "the tools: the two answers first, then both still with their own tools, no conversation"
    (let [run (reaction-run {"pugh" [{:tool :stop-them} {:tool :carry-on}]}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (walk-with-reactions run "study")
        (let [[first-tools then] (map (comp set :tools) (asked-logged run))]
          (is (= #{"let-pass" "stop-them" "note"} first-tools))
          (is (every? then ["let-pass" "stop-them" "note" "carry-on" "say" "take-hold" "act-on" "spend-time"])
              "the tools of the first call are all still there")
          (is (not-any? then ["converse" "ask-along"])))
        (finally (e/stop-run run)))))
  (testing "stop-them's reply confirms the words, and a second stop-them is refused, saying nothing again"
    (let [run (reaction-run {"pugh" [{:tool :stop-them :args {:text "One moment, sir."}}
                                     {:tool :stop-them :args {:text "One moment, sir."}}
                                     {:tool :carry-on}]}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (walk-with-reactions run "study")
        (let [[first-reply second-reply] (map (comp :content first :replies) (asked-logged run))]
          (is (str/includes? first-reply "One moment, sir."))
          (is (str/starts-with? second-reply "rejected: "))
          (is (= 1 (count (filter #(= "pugh" (:actor %)) (of-type run :agent/said)))))
          (is (= 1 (count (of-type run :traversal/kept))))
          (is (occupation/engaged? (e/world run) "pugh")))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "stop-them with no words confirms none"
    (let [run (reaction-run {} {:decider (decisions/mock (stops-policy [])) :places {} :doing {}})]
      (try
        (let [world (e/world run)
              plain (traversal/kept-reply world "hale" "keeping the stairs")]
          (is (= plain (traversal/kept-reply world "hale" "keeping the stairs" nil)))
          (is (not= plain (traversal/kept-reply world "hale" "keeping the stairs" "Not this way.")))
          (is (str/includes? (traversal/kept-reply world "hale" "keeping the stairs" "Not this way.") "Not this way.")))
        (finally (e/stop-run run)))))
  (testing "kept and then nothing done: they go back to what they were doing"
    (let [run (reaction-run {"pugh" (into [{:tool :stop-them}] (repeat 40 {:tool :no-such-tool}))}
                            {:decider (decisions/mock (stops-policy ["pugh"]))
                             :places {"pugh" "staircase"} :doing {"pugh" "keeping the stairs"}})]
      (try
        (walk-with-reactions run "study")
        (is (occupation/engaged? (e/world run) "pugh"))
        (is (replays? run))
        (finally (e/stop-run run))))))

(deftest let-pass-by-one-and-stopped-by-the-next
  (let [run (reaction-run {"pugh" {:tool :let-pass}}
                          {:decider (decisions/mock (stops-policy ["pugh" "lady-claudeworth"]))
                           :places {"pugh" "gallery" "lady-claudeworth" "staircase"}
                           :doing {"pugh" "keeping the gallery" "lady-claudeworth" "keeping the stairs"}})]
    (try
      (walk-with-reactions run "study")
      (is (= "staircase" (space/location-of (e/world run) "hale")))
      (is (= ["pugh" "lady-claudeworth"] (map #(get-in % [:data :by]) (of-type run :traversal/stopped))))
      (is (= ["pugh" "lady-claudeworth"] (dedupe (map :agent (asked-logged run)))) "each reacts in turn")
      (is (= 1 (count (decisions-logged run))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-stop-where-the-walk-starts-let-pass
  (let [run (reaction-run {"lord-claudeworth" {:tool :let-pass}}
                          {:decider (decisions/mock (stops-policy ["lord-claudeworth"]))
                           :places {"lord-claudeworth" "secretarys-room"}
                           :doing {"lord-claudeworth" "dictating letters"}})]
    (try
      (walk-with-reactions run "study")
      (is (= "study" (space/location-of (e/world run) "hale")))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-reaction-within-a-real-turn
  (testing "through a round: the walker's turn holds the stop, the reaction and the rest of the walk"
    (let [policy (fn [{:keys [agent-id asked step]}]
                   (cond asked {:tool :let-pass :args {:text "Go on, then."}}
                         (and (= "hale" agent-id) (= 0 step)) {:tool :walk :args {:to "study"}}
                         :else {:tool :pass}))
          run (e/start-run :household {:llm :mock :llm-impl (llm/mock policy) :offline? true :test? true :gm :off
                                       :decider-impl (decisions/mock (stops-policy ["pugh"]))
                                       :run-id (str (gensym "traversal-reaction-turn-"))})]
      (try
        @(e/place! run "pugh" "staircase")
        (e/emit! run [(occupation/occupy (e/world run) "pugh" "keeping the stairs" (+ 10 (:round (e/world run))))])
        (e/step! run)
        (is (= :idle (e/wait-idle run 60000)))
        (is (= "study" (space/location-of (e/world run) "hale")))
        (is (= #{"pugh"} (set (map :agent (asked-logged run)))))
        (is (occupation/engaged? (e/world run) "pugh"))
        (is (empty? (of-type run :action/forfeited)))
        (is (some #(str/includes? (str %) "Go on, then.")
                  (->> (store/read-llm (:dir run)) (filter #(= "hale" (:agent %))) (mapcat :replies) (map :content)))
            "the walker's reply holds what was said")
        (is (replays? run))
        (finally (e/stop-run run))))))

(deftest the-reaction-texts-render-for-every-audience
  (let [world (household-world)
        event (traversal/stopped "hale" {:by "pugh" :place "staircase" :to "study" :activity "keeping the stairs" :probability 0.9}
                                 #{"hale" "pugh"})]
    (doseq [audience prompts/audiences
            :let [world (prompts/for-audience world audience)
                  closing (traversal/reaction-closing world event :passing true)]]
      (is (every? #(str/includes? closing %) [(:name (w/agent world "hale")) "keeping the stairs" "let-pass" "stop-them"])
          (name audience))
      (is (str/includes? (traversal/kept-reply world "hale" "keeping the stairs") "keeping the stairs"))
      (doseq [doc ["docs/traversal/let-pass.md" "docs/traversal/stop-them.md"]]
        (is (string? (prompts/render world doc {:walker "Hale"})))))))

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
