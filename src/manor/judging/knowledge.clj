(ns manor.judging.knowledge
  "Learning of hidden things from what is heard (docs/knowledge-jev-design.md,
  Phase 1): when someone who knows a hidden place or thing speaks, and
  someone who doesn't hears them, the run's decision model is asked whether
  the words disclose it clearly enough for the hearer to know of it and
  where it is (decisions/knowledge/disclosed.md, a 3-level score). The
  same question is asked of what a reader was shown (`read-request`,
  Phase 2a) about every hidden subject they don't know.

  Pure: the words heard (`speech`, and a conversation's lines from
  manor.core.conversation), the request (`disclosed-request`), reading the
  answers into :knowledge/learned events (`apply-disclosed-answers`), the
  mock's answers and the failure event. The engine (manor.engine.judges)
  makes the call.

  Who heard a line is its recorded :visible-to (manor.core.physical's
  perception filter has already left out whoever couldn't hear it), less
  whoever is asleep or out of play, which that filter doesn't cover. Nothing
  is asked unless someone who spoke knows a hidden subject that someone who
  heard them doesn't: two people who don't know, two who both know, or a
  world with nothing hidden make no call."
  (:require [clojure.string :as str]
            [manor.core.conversation :as conversation]
            [manor.core.items :as items]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def disclosed-threshold
  "The `disclosed` score at or above which a hearer learns the subject: the
  calibrated cut between a clear disclosure (1.93 to 2.00) and a vague hint
  (0.95 to 1.00); docs/knowledge-jev-design.md, section 2."
  1.4)

(def disclosed-levels "The levels of disclosed.md, lowest first." 3)

;; ---------------------------------------------------------------------------
;; Words heard

(defn words?
  "Is `event` words someone could hear: an event perceived by hearing
  (w/perceived-by) that carries its words as :text, and not muffled
  (manor.core.physical/spoken). Something said, whispered or called."
  [event]
  (and (= :hearing (w/perceived-by event))
       (string? (get-in event [:data :text]))
       (not (get-in event [:data :muffled]))))

(defn speech
  "The words heard among `events` that aren't a conversation's lines: those
  are judged once, at the conversation's end, with the whole of it."
  [events]
  (filterv #(and (words? %) (nil? (get-in % [:data :conversation]))) events))

(defn- who [world id] (or (:name (w/agent world id)) id))

(defn- and-list [xs]
  (if (next xs) (str (str/join ", " (butlast xs)) " and " (last xs)) (first xs)))

(defn- attending?
  "Can `id` take in what they heard or saw: an active person, not the GM,
  not asleep and not out of play."
  [world id]
  (let [a (w/agent world id)]
    (and a (w/active? world id) (not= :gm (:role a))
         (not (occupation/asleep? world id))
         (not (occupation/hibernating? world id)))))

(defn- audience
  "Everyone who heard or saw any of `lines`, by their recorded :visible-to,
  in spawn order."
  [world lines]
  (filterv (fn [id] (some #(w/visible-to? % id) lines)) (map :id (w/active-agents world))))

(defn- place-name [world lines]
  (when-let [at (or (some #(get-in % [:data :at]) lines)
                    (some #(space/location-of world (:actor %)) lines))]
    (:name (space/location world at) at)))

;; ---------------------------------------------------------------------------
;; The request

(defn- card
  "What the decision model is told of hidden `subject`: its description
  (knowledge/describe-subject) and who knows of it, by name and position."
  [world subject]
  (let [knowers (for [a (w/active-agents world)
                      :when (knowledge/knows? world (:id a) subject)
                      :let [title (:title (positions/position world (:id a)))]]
                  (str (:name a) (when title (str " (" title ")"))))]
    (cond-> (knowledge/describe-subject world subject)
      (seq knowers) (assoc :known_by (vec knowers)))))

(defn disclosed-question
  "The `disclosed` score question about `hidden_things[thing-index]` for
  `listener` (a name, or names joined), with the heard-only instruction when
  not everyone heard every line (`partial?`). Shared with the calibration
  harness (dev/knowledge_eval.clj)."
  [world thing-index listener partial?]
  (let [{:keys [question criteria]} (prompts/score-template world "decisions/knowledge/disclosed.md"
                                                            {:listener listener} disclosed-levels)]
    {:type :score
     :instructions {:hidden_thing (str "`hidden_things[" thing-index "]`")
                    :listener listener
                    :question (cond-> question
                                partial? (str "\n\n" (prompts/render world "decisions/knowledge/heard-only.md"
                                                                     {:listener listener})))}
     :criteria criteria}))

(defn- in-groups
  "`xs` grouped by `(f x)`, groups in the order their first member comes."
  [f xs]
  (let [groups (group-by f xs)]
    (map groups (distinct (map f xs)))))

(defn disclosed-request
  "The decision request about `lines` (events: a conversation's lines, or
  words heard outside one) in `world`, as {:state :questions :asked}, or
  nil when nothing need be asked: nothing hidden, or no hidden subject that
  someone who spoke words knows and someone who heard them doesn't.
  Listeners who heard the same lines are asked about together, one question
  a subject; they're asked about separately only where what they heard
  differs. :asked (not sent) is a vector of {:question :subject :revision
  :listeners}: the revision the subject was hidden at when asked."
  [world lines]
  (when (and (seq (:hidden world)) (some words? lines))
    (let [lines (vec lines)
          aud (audience world lines)
          heard (fn [id] (set (keep-indexed (fn [i e] (when (w/visible-to? e id) i)) lines)))
          told? (fn [id subject]
                  (some #(let [e (nth lines %)]
                           (and (words? e) (not= id (:actor e)) (knowledge/knows? world (:actor e) subject)))
                        (heard id)))
          groups (for [subject (sort (keys (:hidden world)))
                       :when (knowledge/describe-subject world subject)
                       ids (in-groups heard (filter #(and (attending? world %)
                                                          (not (knowledge/knows? world % subject))
                                                          (told? % subject))
                                                    aud))]
                   [subject ids])]
      (when (seq groups)
        (let [entries (mapv #(conversation/line-entry world aud %) lines)
              partial? (boolean (some :heard_by entries))
              subjects (vec (distinct (map first groups)))
              index (zipmap subjects (range))
              asked (vec (map-indexed (fn [n [subject ids]]
                                        {:question (keyword (str "q" n)) :subject subject
                                         :revision (knowledge/revision world subject) :listeners (vec ids)})
                                      groups))
              place (place-name world lines)]
          {:state {:interaction (cond-> {:lines entries} place (assoc :place place))
                   :hidden_things (mapv #(card world %) subjects)}
           :questions (into (sorted-map)
                            (for [{:keys [question subject listeners]} asked]
                              [question (disclosed-question world (index subject)
                                                            (and-list (map #(who world %) listeners))
                                                            partial?)]))
           :asked asked})))))

;; ---------------------------------------------------------------------------
;; Writing read

(defn reading?
  "Is `event` someone reading a thing (manor.judging.read, :item/read)?"
  [event]
  (= :item/read (:type event)))

(defn read-lines
  "What the reader of `it` was shown (manor.judging.read/reading): its kept
  summary, then the words written on it, each as a line `disclosed.md`
  reads, its speaker the writing on the thing (as the calibration's
  written case has it)."
  [world it]
  (let [speaker (prompts/render world "decisions/knowledge/written-on.md" {:thing (:name it)})]
    (vec (for [t [(:summary-cache it) (:text it)] :when (not (str/blank? t))]
           {:speaker speaker :says t}))))

(defn read-request
  "The decision request about `event`, someone reading a thing, in `world`
  (the world after it), as `disclosed-request` gives one, or nil when
  nothing need be asked: nothing hidden, the thing gone or nothing on it,
  the reader unable to take it in, or no hidden subject they don't know.
  Judged on exactly what the reader was shown (`read-lines`)."
  [world {reader :actor :as event}]
  (let [it (items/item world (get-in event [:data :item]))
        lines (when it (read-lines world it))
        subjects (when (and (seq (:hidden world)) (seq lines) (attending? world reader))
                   (vec (for [subject (sort (keys (:hidden world)))
                              :when (and (not (knowledge/knows? world reader subject))
                                         (knowledge/describe-subject world subject))]
                          subject)))]
    (when (seq subjects)
      (let [asked (vec (map-indexed (fn [n subject]
                                      {:question (keyword (str "q" n)) :subject subject
                                       :revision (knowledge/revision world subject) :listeners [reader]})
                                    subjects))
            place (some->> (space/location-of world reader) (space/location world) :name)]
        {:state {:interaction (cond-> {:document (:name it) :lines lines} place (assoc :place place))
                 :hidden_things (mapv #(card world %) subjects)}
         :questions (into (sorted-map)
                          (for [[n {:keys [question]}] (map-indexed vector asked)]
                            [question (disclosed-question world n (who world reader) false)]))
         :asked asked}))))

;; ---------------------------------------------------------------------------
;; Sights seen (Phase 2b)

(def noticed-threshold
  "The `noticed` score at or above which a bystander learns the subject:
  the calibrated cut, as for `disclosed-threshold`."
  1.4)

(def noticed-levels "The levels of noticed.md, lowest first." 3)

(defn witnessed
  "The events among `events` worth asking about as sights: seen by a set of
  people (not :gm, :system or :all) and naming a hidden subject
  (knowledge/subjects-involved). Words are judged by `disclosed-request`
  instead."
  [world events]
  (filterv #(and (set? (:visible-to %))
                 (not (words? %))
                 (seq (knowledge/subjects-involved world %)))
           events))

(defn- bystander?
  "Could `id`, in `event`'s audience, have seen it: not its actor, able to
  take it in, and able to see. The emit! perception filter already leaves
  the blind out of sight events, :agent/moved among them, but it keeps
  whoever an event is done to (w/done-to), and this request may be built
  on events that never passed through it; so sight is checked here too."
  [world event id]
  (and (not= id (:actor event))
       (attending? world id)
       (physical/can? world id :sight)))

(defn- doing
  "What `id` is doing now, for a decision model: their activity, or the
  idle phrase when they're not busy."
  [world id]
  (or (:activity (w/busy world id))
      (prompts/render world "decisions/knowledge/idle.md" {})))

(defn noticed-question
  "The `noticed` score question about `hidden_things[thing-index]` for
  `bystanders[bystander-index]`, named `bystander`. Shared with the
  calibration harness (dev/knowledge_eval.clj)."
  [world thing-index bystander-index bystander]
  (let [{:keys [question criteria]} (prompts/score-template world "decisions/knowledge/noticed.md"
                                                            {:bystander bystander} noticed-levels)]
    {:type :score
     :instructions {:hidden_thing (str "`hidden_things[" thing-index "]`")
                    :bystander (str "`bystanders[" bystander-index "]`")
                    :question question}
     :criteria criteria}))

(defn- noticed-at
  "The request for the bystanders standing in one place: `pairs` are
  [subject id], each a bystander who doesn't know the subject."
  [world event place pairs]
  (let [subjects (vec (distinct (map first pairs)))
        ids (vec (distinct (map second pairs)))
        subject-index (zipmap subjects (range))
        id-index (zipmap ids (range))
        asked (vec (map-indexed (fn [n [subject id]]
                                  {:question (keyword (str "q" n)) :subject subject
                                   :revision (knowledge/revision world subject) :listeners [id]})
                                pairs))
        place-name (some->> place (space/location world) :name)]
    {:state (cond-> {:event (narrate/describe event (narrate/names world))
                     :bystanders (mapv #(physical/with-status {:name (who world %) :doing (doing world %)}
                                                              (w/agent world %))
                                       ids)
                     :hidden_things (mapv #(knowledge/describe-subject world %) subjects)}
              place-name (assoc :place place-name))
     :questions (into (sorted-map)
                      (for [{:keys [question subject listeners]} asked
                            :let [id (first listeners)]]
                        [question (noticed-question world (subject-index subject) (id-index id) (who world id))]))
     :asked asked}))

(defn noticed-request
  "The decision requests about `event`, a sight, in `world` (the world after
  it), one for each place its bystanders stand in (a walk is seen at both
  ends; almost always there is one), each {:state :questions :asked} with
  one question for each hidden subject it names and each bystander there
  who doesn't know it; or nil when nothing need be asked. The mover's party
  and a thing's receiver have learned from state by then, so drop out as
  knowers."
  [world event]
  (when (set? (:visible-to event))
    (let [subjects (filter #(knowledge/describe-subject world %) (knowledge/subjects-involved world event))
          ids (filter #(bystander? world event %) (map :id (w/active-agents world)))
          pairs (for [subject subjects
                      id ids
                      :when (and (w/visible-to? event id) (not (knowledge/knows? world id subject)))]
                  [subject id])]
      (when (seq pairs)
        (vec (for [group (in-groups #(space/location-of world (second %)) pairs)]
               (noticed-at world event (space/location-of world (second (first group))) group)))))))

;; ---------------------------------------------------------------------------
;; The answers

(defn apply-answers
  "The :knowledge/learned events the checked `answers` give, on the live
  `world`: for each question scored at least `threshold`, one for each
  person asked about (:listeners) who still doesn't know a subject that is
  still hidden at the revision asked about (hidden again since, it is
  another secret). For every request here: words, writing and sights."
  [world asked answers threshold]
  (vec (for [{:keys [question subject revision listeners]} asked
             :let [score (get-in answers [question :score])]
             :when (and (number? score) (>= score threshold)
                        (= revision (knowledge/revision world subject)))
             id listeners
             :when (not (knowledge/knows? world id subject))]
         (knowledge/learned world id subject))))

(defn apply-noticed-answers
  "`apply-answers` at `noticed-threshold`: for sights seen."
  [world asked answers]
  (apply-answers world asked answers noticed-threshold))

(defn apply-disclosed-answers
  "`apply-answers` at `disclosed-threshold`: for words heard and writing read."
  [world asked answers]
  (apply-answers world asked answers disclosed-threshold))

(defn mock-answers
  "A stand-in decision model's answers: nothing disclosed (score 0) to
  every question, so a mock run learns nothing from talk unless a test's
  policy says otherwise."
  [request]
  (into {} (for [q (keys (:questions request))]
             [q {:type :score :score 0 :confidence 1.0}])))

(defn failed
  "Event: the knowledge check for `source` failed for `reason`; nobody
  learned anything from it. The operator's only."
  [source reason]
  {:type :knowledge/failed :visible-to :system :data {:source source :reason reason}})

(defmethod narrate/describe :knowledge/failed [{:keys [data]} _]
  (str "Knowledge check (" (pr-str (:source data)) ") failed: " (:reason data)))
