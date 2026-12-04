(ns manor.core.conversation
  "Conversations within a turn. `converse` draws up to three people in the
  same place into an exchange: the initiator opens, then everyone speaks in
  turn, the initiator first, for up to two passes, and the initiator has
  the last word. The initiator may end it at any of their turns; the others
  may stay silent or leave. It uses nobody's turn, and it doesn't touch
  anyone's occupation: someone busy talks while they work.

  The engine runs the exchange (manor.engine.talk/run-conversation!), one short
  model call per speaking turn. This namespace has the rules: who can be
  drawn in, the tools of a speaking turn, the events and their narration.
  Lines are ordinary `:agent/said` events, heard by everyone in the place,
  or by the speaker only, with a muffled noise for the rest, when their
  speech is impeded (manor.core.physical/spoken).
  The conversation's state (who is still in it, the pass) lives only in the
  engine's loop; the events are the record."
  (:require [clojure.string :as str]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def max-others "People the initiator can draw in." 3)

(def passes "Full passes of speaking turns, before the initiator's last word." 2)

(def line-limit
  "The length models are told to keep a line to. The schema allows up to
  1500 characters, as `say` does, and advises longer lines down to this."
  400)

(def ^:private line [:string {:min 1 :max 1500 :advised-max line-limit}])

;; ---------------------------------------------------------------------------
;; Who can be drawn in

(defn- who [world id] (or (:name (w/agent world id)) id))

(defn- here? [world a b]
  (if (space/enabled? world) (space/together? world a b) true))

(defn reason-not-drawn-in
  "Why `id` can't be drawn into a conversation by `actor`, or nil."
  [world actor id]
  (let [a (w/agent world id)
        busy (w/busy world id)]
    (cond (= id actor) "you can't converse with yourself"
          (not (and a (w/active? world id))) (str "no one has the id " id)
          (not (here? world actor id)) (str (who world id) " is not here")
          (occupation/asleep? world id) (str (who world id) " is asleep")
          (physical/unconscious? world id) (str (who world id) " is unconscious")
          (not (physical/can? world id :hearing)) (physical/hearing-reason world id)
          (and (:hibernating? busy) (not (:interrupted-by busy)))
          (str (who world id) " is " (:activity busy) " and not free to talk"))))

(defn- others-here
  "Everyone else here, in spawn order."
  [world actor]
  (keep #(when (and (not= actor (:id %)) (here? world actor (:id %))) (:id %))
        (w/active-agents world)))

(defn- invited
  "The ids `with` names, or everyone else here when it's empty."
  [world actor with]
  (if (seq with) with (others-here world actor)))

(defn check
  "Why `actor` can't start a conversation with `with` (ids, or empty for
  everyone here), or nil."
  [world actor {:keys [with]}]
  (let [ids (invited world actor with)
        problems (keep #(reason-not-drawn-in world actor %) ids)]
    (cond
      (not (physical/can? world actor :speech)) (physical/speech-reason world actor)
      (not (physical/can? world actor :hearing)) (physical/disabled-reason world actor :hearing "hold a conversation")
      (and (space/enabled? world) (nil? (space/location-of world actor))) "you can't converse while travelling"
      (= (:round world) (:conversed-round (w/agent world actor))) "you have already started a conversation this round"
      (not= (count ids) (count (distinct ids))) "name each person in with only once"
      (seq with) (if (> (count ids) max-others)
                   (str "at most " max-others " people can join you; name up to " max-others " in with")
                   (first problems))
      (empty? ids) "there is no one here to talk to"
      (= (count problems) (count ids)) (str "no one here can talk: " (str/join "; " problems))
      (> (- (count ids) (count problems)) max-others)
      (str (- (count ids) (count problems)) " people here could join you, but at most " max-others
           " can; name up to " max-others " in with"))))

(defn members
  "Everyone in the conversation `actor` starts, in speaking order: `actor`
  first, then the people `with` names, in its order, or everyone here who
  can talk, in spawn order."
  [world actor with]
  (into [actor] (remove #(reason-not-drawn-in world actor %)) (invited world actor with)))

;; ---------------------------------------------------------------------------
;; Events. Each carries the conversation's id as :conversation.

(defn new-id [world] (str "conv-" (inc (:seq world))))

(defn started
  "Event: `actor` starts conversation `conv` ({:id :members})."
  [world actor {:keys [id members]}]
  {:type :conversation/started :actor actor :visible-to (space/here world actor)
   :data {:conversation id :members members :at (space/location-of world actor)}})

(defn said
  "Event: `actor` says `text` in the conversation: an ordinary `:agent/said`."
  [world actor {:keys [id]} text]
  {:type :agent/said :actor actor :visible-to (space/here world actor)
   :data {:text text :at (space/location-of world actor) :conversation id}})

(defn line-events
  "Events: `actor`'s line `text` in the conversation, heard as muffled
  noises if their speech is impeded (manor.core.physical/spoken)."
  [world actor conv text]
  (physical/spoken world actor :speech (said world actor conv text)))

(defn silent [world actor {:keys [id]}]
  {:type :conversation/silent :actor actor :visible-to (space/here world actor) :data {:conversation id}})

(defn left [world actor {:keys [id]}]
  {:type :conversation/left :actor actor :visible-to (space/here world actor) :data {:conversation id}})

(defn ended
  "Event: the conversation is over, for `reason` (a keyword, see `endings`)."
  [world {:keys [id initiator]} reason]
  {:type :conversation/ended :actor initiator :visible-to (space/here world initiator)
   :data {:conversation id :reason reason}})

(def endings
  "How a conversation can end, as the initiator is told."
  {:ended "you ended it"
   :finished "everyone had their say"
   :everyone-left "everyone else left it"
   :silence "nobody else said anything"
   :cost-limit "it was cut short"
   :error "it was cut short"})

(defn of
  "The events of conversation `id` among `events`."
  [events id]
  (filter #(= id (get-in % [:data :conversation])) events))

;; ---------------------------------------------------------------------------
;; Lines as a decision model reads them (manor.judging.relations,
;; manor.judging.knowledge)

(def line-types
  "The event types that form a conversation's lines."
  #{:agent/said :person/muffled :conversation/silent :conversation/left})

(defn lines
  "The lines of conversation `conv-id` among `events`, in order. A gagged
  speaker's words (`:muffled`, see `manor.core.physical/spoken`) aren't among
  them: their muffled noise is."
  [events conv-id]
  (vec (filter #(and (line-types (:type %))
                     (not (get-in % [:data :muffled])))
               (of events conv-id))))

(defn heard-by
  "The `audience` (ids, in order) who heard `event`, from its recorded
  `:visible-to`."
  [audience event]
  (filterv #(w/visible-to? event %) audience))

(defn line-entry
  "One line (a conversation's, or any words heard) as a decision model
  reads it, with `:heard_by` (names) when not everyone in `audience` (ids)
  heard it. A muffled noise counts as heard by its speaker too. Words said,
  whispered or called are `:says`."
  [world audience {:keys [type actor data] :as event}]
  (let [all (vec audience)
        heard (heard-by all (cond-> event
                              (and (= :person/muffled type) (set? (:visible-to event)))
                              (update :visible-to conj actor)))
        base (case type
               :person/muffled {:speaker (who world actor) :does "tries to speak, but only muffled noises come out"}
               :conversation/silent {:speaker (who world actor) :does "says nothing"}
               :conversation/left {:speaker (who world actor) :does "leaves the conversation, staying within hearing"}
               {:speaker (who world actor) :says (:text data)})]
    (cond-> base
      (not= heard all) (assoc :heard_by (mapv #(who world %) heard)))))

(defmethod knowledge/subjects :conversation/started [{:keys [data]}] (knowledge/typed :location [(:at data)]))

(defmethod w/apply-event :conversation/started [world {:keys [actor round data]}]
  (reduce #(assoc-in %1 [:agents %2 :last-conversation-round] round)
          (assoc-in world [:agents actor :conversed-round] round)
          (:members data)))

(defn- and-list [xs]
  (if (next xs) (str (str/join ", " (butlast xs)) " and " (last xs)) (first xs)))

(defmethod narrate/describe :conversation/started [{:keys [actor data]} names]
  (str (narrate/who names actor) " draws " (and-list (map #(narrate/who names %) (rest (:members data))))
       " into conversation."))

(defmethod narrate/describe :conversation/silent [{:keys [actor]} names]
  (str (narrate/who names actor) " says nothing."))

(defmethod narrate/describe :conversation/left [{:keys [actor]} names]
  (str (narrate/who names actor) " leaves the conversation."))

(defmethod narrate/describe :conversation/ended [{:keys [actor]} names]
  (str "The conversation " (narrate/who names actor) " started is over."))

;; ---------------------------------------------------------------------------
;; Actions

(def converse
  {:name :converse
   :kind :converse :per-turn 1
   :doc (prompts/doc "docs/conversation/converse.md" {:max-others max-others :passes passes :line-limit line-limit})
   :args [:map
          [:with {:optional true} [:vector {:max 10 :decode/json #(if (string? %) [%] %)} :string]]
          [:text line]]
   :available? (fn [world actor] (physical/can? world actor :speech))
   :valid? check})

(def ^:private speaking-hint
  "Each speaking-turn tool ends the line, which models otherwise read, from
  the usual hint, as ending their own turn."
  (prompts/doc "docs/hints/speaking-turn.md"))

(defn- speaking-turn-action
  "A speaking-turn tool for `spec`, whose `effect` (fn [world actor conv
  args]) returns its events."
  [conv spec effect]
  (assoc spec :kind :final :hint speaking-hint
         :effect (fn [world actor args] (effect world actor conv args))))

(defn- unquote-line
  "`text` without quotation marks around the whole of it, which models
  sometimes add to a line; left as it is if there are quotes inside too
  (\"Yes,\" she said, \"now.\")."
  [text]
  (let [t (str/trim text)]
    (if-let [[_ inner] (re-matches #"(?s)[\"“]+(.*?)[\"”]+" t)]
      (if (or (str/blank? inner) (re-find #"[\"“”]" inner)) t inner)
      t)))

(defn speaking-actions
  "The tools of `speaker`'s speaking turn in `conv` ({:id :initiator}),
  besides `note`. Each ends the speaking turn. `end-conversation` emits
  nothing: the engine ends the conversation. Someone who can't speak
  (manor.core.physical) has no `reply`."
  [world {:keys [initiator] :as conv} speaker]
  (let [reply (speaking-turn-action conv {:name :reply
                                          :doc (prompts/doc "docs/conversation/reply.md" {:line-limit line-limit})
                                          :args [:map [:text line]]}
                                    (fn [world actor conv {:keys [text]}] (line-events world actor conv (unquote-line text))))]
    (into (if (physical/can? world speaker :speech) [reply] [])
          (if (= speaker initiator)
            [{:name :end-conversation :kind :final :hint speaking-hint
              :doc (prompts/doc "docs/conversation/end-conversation.md")}]
            [(speaking-turn-action conv {:name :stay-silent :doc (prompts/doc "docs/conversation/stay-silent.md")}
                                   (fn [world actor conv _] [(silent world actor conv)]))
             (speaking-turn-action conv {:name :leave :doc (prompts/doc "docs/conversation/leave.md")}
                                   (fn [world actor conv _] [(left world actor conv)]))]))))

(defn outcome
  "How a speaking turn went, from the name of its accepted action (nil if
  it took none): :spoke, :silent, :left or :ended."
  [action-name]
  (case action-name
    "reply" :spoke
    "leave" :left
    "end-conversation" :ended
    :silent))

(defn mock-default
  "Mock answers for a speaking turn, unless a scenario has
  :mock-conversation: the initiator ends it, the others stay silent."
  [{:keys [agent-id conversation]}]
  {:tool (if (= agent-id (:initiator conversation)) :end-conversation :stay-silent)})
