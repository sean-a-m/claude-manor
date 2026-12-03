(ns manor.judging.relations
  "Jev decision-model evaluation of interpersonal relation shifts
  (docs/relations-jev-design.md, section 7).

  Pure request builder and answer applier in the `judging` tier (no dependency
  on `engine/`). Builds one batched decision request per interaction (a
  conversation, or a judged act/job with at least two judged people), asking
  one 5-level `:score` question per `(perceiver, target, axis)` using templates
  under `resources/prompts/decisions/relations/<axis>.md`."
  (:require [clojure.string :as str]
            [manor.core.conversation :as conversation]
            [manor.core.items.work :as item-work]
            [manor.core.positions :as positions]
            [manor.core.relations :as relations]
            [manor.core.space :as space]
            [manor.prompts :as prompts]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; Extracting interactions from conversations and judged acts/jobs

(def line-types
  "The event types that form a conversation's lines."
  #{:agent/said :person/muffled :conversation/silent :conversation/left})

(defn- who [world id]
  (or (:name (w/agent world id)) id))

(defn conversation-lines
  "The lines of conversation `conv-id` among `events`, in order. A gagged
  speaker's words (`:muffled`, see `manor.core.physical/spoken`) aren't among
  them: their muffled noise is."
  [events conv-id]
  (vec (filter #(and (line-types (:type %))
                     (not (get-in % [:data :muffled])))
               (conversation/of events conv-id))))

(defn- heard-by
  "The `members` (ids, in order) who heard `event`, from its `:visible-to`."
  [members event]
  (filterv #(w/visible-to? event %) members))

(defn- line-entry
  "One conversation line as the relations judge reads it, with `:heard_by`
  (names) when not every member heard it. A muffled noise counts as heard by
  its speaker too."
  [world members {:keys [type actor data] :as event}]
  (let [all-members (vec members)
        heard (heard-by all-members
                        (cond-> event
                          (and (= :person/muffled type) (set? (:visible-to event)))
                          (update :visible-to conj actor)))
        base (case type
               :agent/said {:speaker (who world actor) :says (:text data)}
               :person/muffled {:speaker (who world actor) :does "tries to speak, but only muffled noises come out"}
               :conversation/silent {:speaker (who world actor) :does "says nothing"}
               :conversation/left {:speaker (who world actor) :does "leaves the conversation, staying within hearing"})]
    (cond-> base
      (not= heard all-members) (assoc :heard_by (mapv #(who world %) heard)))))

(defn conversation-interaction
  "Build an interaction map for conversation `conv` (`{:id :initiator :members}`)
  from `world` and `events`, or nil when there are fewer than two members or no
  lines to judge."
  [world events {:keys [id initiator members]}]
  (let [lines (conversation-lines events id)]
    (when (and (>= (count members) 2) (seq lines))
      (let [place-id (space/location-of world initiator)
            place-name (when place-id (:name (space/location world place-id) place-id))]
        (cond-> {:participants (vec members)
                 :lines (mapv #(line-entry world members %) lines)}
          place-name (assoc :place place-name))))))

(defn- describe-physical
  "Summarize a scene-judge `:physical` change list (`[[id change] ...]`) into
  compact readable lines, or nil when empty."
  [world physical-changes]
  (not-empty
   (vec (for [[id {:keys [physical impediments] death :died}] physical-changes
              :let [person (who world id)
                    parts (concat
                           (for [{:keys [faculty level cause]} physical]
                             (str (name faculty) " " (name level)
                                  (when cause (str " (" cause ")"))))
                           (for [{:keys [key value]} impediments]
                             (if (str/blank? value)
                               (str (name key) " cleared")
                               (str (name key) ": " value)))
                           (when death
                             [(if (string? death) (str "died (" death ")") "died")]))]
              :when (seq parts)]
          (str person ": " (str/join ", " parts))))))

(defn work-interaction
  "Build an interaction map for a judged act or job (`job`, `verdict`), or nil
  when fewer than two judged people took part or `verdict` has no `:summary`."
  [world job verdict]
  (let [participants (item-work/judged-people world job)
        summary (:summary verdict)]
    (when (and (>= (count participants) 2) (not (str/blank? summary)))
      (let [place (:place job)
            place-name (when place (:name (space/location world place) place))
            phys (describe-physical world (:physical verdict))]
        (cond-> {:participants participants
                 :doing (:doing job)
                 :summary summary}
          place-name (assoc :place place-name)
          phys (assoc :physical phys))))))

;; ---------------------------------------------------------------------------
;; Decision request & answer application

(defn question-key
  "Decision question keyword for `(perceiver, target, axis)`."
  [perceiver target axis]
  (keyword (str perceiver "__" target "__" (name axis))))

(defn- perceiver? [world id]
  (let [a (w/agent world id)]
    (and (some? a)
         (w/active? world id)
         (not= :gm (:role a)))))

(defn- target? [world id]
  (let [a (w/agent world id)]
    (and (some? a)
         (not= :gm (:role a)))))

(defn- participant-entry [world id]
  (let [a (w/agent world id)
        title (or (:title (positions/position world id))
                  (:position a)
                  (some-> (:role a) name))]
    (cond-> {:id id :name (who world id)}
      title (assoc :position title))))

(defn- parse-axis-template
  "Split a rendered axis decision template into `{:question :criteria}`.
  Lines beginning with `- ` form the ordered `:criteria` (lowest to highest);
  preceding non-blank lines form `:question`."
  [path text]
  (let [lines (str/split-lines text)
        criteria-lines (filter #(str/starts-with? (str/triml %) "- ") lines)
        question-lines (remove #(str/starts-with? (str/triml %) "- ") lines)
        question (str/trim (str/join "\n" (remove str/blank? question-lines)))
        criteria (mapv #(str/trim (subs (str/triml %) 2)) criteria-lines)]
    (when (or (str/blank? question) (< (count criteria) 2))
      (throw (ex-info (str "Bad relations decision template " path
                           ": expected a question and at least 2 criteria lines")
                      {:template path :question question :criteria criteria})))
    {:question question :criteria criteria}))

(defn- axis-question
  "Build one `:score` decision question for `(p-name, t-name, axis)`."
  [world axis p-name t-name partial-hearing?]
  (let [path (str "decisions/relations/" (name axis) ".md")
        rendered (prompts/render world path {:perceiver p-name :target t-name})
        {:keys [question criteria]} (parse-axis-template path rendered)
        full-question (if partial-hearing?
                        (str question " "
                             (prompts/render world "decisions/relations/heard-only.md"
                                             {:perceiver p-name}))
                        question)]
    {:type :score
     :instructions {:perceiver p-name
                    :target t-name
                    :question full-question}
     :criteria criteria}))

(defn request
  "Build `{:state :questions :meta {:pairs :axes}}` for `models/decide!`, or
  nil when `cfg` is nil, fewer than two participants took part, there is no
  interaction content, or no questions apply.

  `interaction` has `:participants` (agent ids), optional `:place` (place
  name), and either `:lines` (conversation lines), `:event` (prose event), or
  `:doing`/`:summary`/`:physical` (judged act/job)."
  [world cfg interaction]
  (when (and cfg interaction)
    (let [participants (vec (distinct (:participants interaction)))
          has-content? (boolean (or (seq (:lines interaction))
                                    (not (str/blank? (:event interaction)))
                                    (not (str/blank? (:summary interaction)))))
          axes (vec (relations/axis-order cfg))]
      (when (and (>= (count participants) 2) has-content? (seq axes))
        (let [pairs (vec (for [p participants
                               :when (perceiver? world p)
                               t participants
                               :when (and (not= p t) (target? world t))]
                           [p t]))]
          (when (seq pairs)
            (let [partial-hearing? (boolean (some :heard_by (:lines interaction)))
                  inter-state (cond-> {}
                                (:place interaction) (assoc :place (:place interaction))
                                (seq (:lines interaction)) (assoc :lines (vec (:lines interaction)))
                                (:event interaction) (assoc :event (:event interaction))
                                (:doing interaction) (assoc :doing (:doing interaction))
                                (:summary interaction) (assoc :summary (:summary interaction))
                                (seq (:physical interaction)) (assoc :physical (vec (:physical interaction))))
                  questions (into (sorted-map)
                                  (for [[p t] pairs
                                        axis axes]
                                    [(question-key p t axis)
                                     (axis-question world axis (who world p) (who world t) partial-hearing?)]))]
              {:state {:participants (mapv #(participant-entry world %) participants)
                       :interaction inter-state}
               :questions questions
               :meta {:pairs pairs :axes axes}})))))))

(defn apply-answers
  "Apply checked Jev `answers` to `world` under `cfg` for `source` using
  `:meta` from `request`. Returns a vector of `:person/relations-changed`
  events (empty when no axis score changed after deadzone and clamping)."
  [world cfg source {:keys [pairs axes]} answers]
  (let [perceivers (vec (distinct (map first pairs)))
        updates-by-person
        (for [perceiver perceivers
              :let [targets (map second (filter #(= perceiver (first %)) pairs))
                    updates (into {}
                                  (for [target targets
                                        :let [axis->score
                                              (into {}
                                                    (for [axis axes
                                                          :let [s (get-in answers [(question-key perceiver target axis) :score])]
                                                          :when (number? s)]
                                                      [axis s]))
                                              res (when (seq axis->score)
                                                    (relations/apply-pair-scores cfg world perceiver target axis->score))]
                                        :when (:changed? res)]
                                    [target (select-keys res [:scores :bands :deltas])]))]
              :when (seq updates)]
          {:person perceiver :updates updates})]
    (relations/changed-events source updates-by-person)))

(defn mock-answers
  "Neutral mock answers (`{:type :score :score 2.0 :confidence 1.0}`) for every
  question in `request`."
  [request]
  (into {} (for [q-id (keys (:questions request))]
             [q-id {:type :score :score 2.0 :confidence 1.0}])))
