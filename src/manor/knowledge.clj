(ns manor.knowledge
  "Hidden things and who knows of them (docs/archived/hidden-knowledge-design.md).

  A subject is a typed key, so an item and a place may share an id:
    [:location \"priest-hole\"]   [:item \"dagger\"]

  World shape, both changed only by the events below:
    :hidden {[:location \"priest-hole\"] 412}          ; subject -> revision (only hidden things)
    :known  {\"li-dehai\" {[:location \"priest-hole\"] 412}} ; person -> subject -> revision learned

  A thing is known to everyone unless it is hidden; a hidden thing is known
  to the people whose table holds its current revision. The revision is the
  sequence id of the event that hid it, so hiding a thing again makes what
  people knew of it stale without touching their tables. Stale entries, and
  entries for things that no longer exist, match nothing and stay.

  Each kind of subject registers, beside its own reducers, a `conceal`
  method (the world without the thing and what hangs off it) and a
  `witnesses` method (who plainly knows it now from state). `world-for`
  gives the world as one person knows it. This namespace knows of no
  mechanic, so manor.actions and manor.narrate may require it."
  (:require [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; Queries

(defn hidden?
  "Is `subject` hidden?"
  [world subject]
  (contains? (:hidden world) subject))

(defn revision
  "The revision `subject` was hidden at, or nil if it isn't hidden."
  [world subject]
  (get-in world [:hidden subject]))

(defn knows?
  "Does `agent-id` know of `subject`: it isn't hidden, or their table holds
  its current revision."
  [world agent-id subject]
  (or (not (hidden? world subject))
      (= (revision world subject) (get-in world [:known agent-id subject]))))

(defmulti subjects
  "The places and things `event` names, as subjects ([:location id],
  [:item id]); nil (the default) for an event that names none. Each event
  type that names a place or thing declares its method beside its reducer,
  so what an event involves is read from one place, never guessed from its
  data (test/manor/events_test.clj checks every sight event has one or is
  listed as naming none)."
  :type)

(defmethod subjects :default [_] nil)

(defn typed
  "[kind id] for each of `ids` that is an id (a string): for `subjects`
  methods, which may pass optional keys straight in."
  [kind ids]
  (for [id ids :when (string? id)] [kind id]))

(defn subjects-involved
  "The hidden subjects `event` names (`subjects`), sorted. A thing inside a
  hidden container isn't counted unless the event names it."
  [world event]
  (->> (subjects event)
       (filter #(hidden? world %))
       distinct
       sort))

;; ---------------------------------------------------------------------------
;; Events

(defn hidden
  "Event: `subject` is hidden, at the revision of this event's own id."
  [subject]
  {:type :knowledge/hidden :data {:subject subject} :visible-to :operator})

(defn learned
  "Event: `agent-id` learns of `subject` at its current revision in `world`."
  [world agent-id subject]
  {:type :knowledge/learned :visible-to :operator
   :data {:agent agent-id :subject subject :revision (revision world subject)}})

(defmethod w/apply-event :knowledge/hidden [world {:keys [id data]}]
  (assoc-in world [:hidden (:subject data)] id))

(defmethod w/apply-event :knowledge/learned [world {{:keys [agent subject revision]} :data}]
  (assoc-in world [:known agent subject] revision))

;; ---------------------------------------------------------------------------
;; Kinds

(defmulti conceal
  "The world without `subject` and what hangs off it, leaving no dangling
  reference; each subject it removes is recorded with `concealed`. A
  subject that no longer exists leaves the world as it is. Dispatches on
  the subject's kind."
  (fn [_world subject] (first subject)))

(defmulti witnesses
  "The ids of the people who plainly know `subject` now from state.
  Dispatches on the subject's kind."
  (fn [_world subject] (first subject)))

(defmulti describe-subject
  "A compact map describing hidden `subject` for a decision model, by name
  and never by id: {:kind :name :desc ...} with the cues that let it match
  an informal description (the places a hidden place connects to, where a
  hidden thing is and whose it is). Nil if the subject no longer exists.
  Dispatches on the subject's kind."
  (fn [_world subject] (first subject)))

(defmulti local-to?
  "Is hidden `subject` at or beside `place-id`, so that someone there could
  come on it or see it used? Dispatches on the subject's kind."
  (fn [_world _place-id subject] (first subject)))

(defn concealed
  "The world recording that `subject` was removed from it, so what is built
  from a projection can tell a concealed thing from one that never existed.
  For `conceal` methods, once for each subject they remove."
  [world subject]
  (update world :concealed (fnil conj #{}) subject))

;; ---------------------------------------------------------------------------
;; The projection and learning from state

(defn- sees-all?
  "Is `viewer` no person (a keyword such as :operator, or nil): someone who
  gets the world as it is?"
  [viewer]
  (or (nil? viewer) (keyword? viewer)))

(defn world-for
  "The world as `agent-id` knows it: without the hidden subjects they don't
  know, with what was removed under :concealed (see `concealed`). No
  person (:operator or nil) gets the world as it is."
  [world agent-id]
  (if (sees-all? agent-id)
    world
    (reduce conceal world
            (sort (remove #(knows? world agent-id %) (keys (:hidden world)))))))

(defn known-hidden
  "The hidden subjects `world` still holds, by what it records: in a
  projection (`world-for`), the hidden things its person knows of; in the
  world as it is, all of them."
  [world]
  (sort (remove (set (:concealed world)) (keys (:hidden world)))))

(defn mark
  "`shown`, a map that lists `subject` in someone's view, with `:hidden true`
  when the subject is hidden. Built from a projection, only what its person
  knows of is there to be marked: the mark tells them not everyone does."
  [world subject shown]
  (cond-> shown (hidden? world subject) (assoc :hidden true)))

(defn due-learned
  "The :knowledge/learned events due in `world`: for each hidden subject,
  one for each of its witnesses who doesn't know its current revision."
  [world]
  (for [subject (sort (keys (:hidden world)))
        agent-id (sort (witnesses world subject))
        :when (not (knows? world agent-id subject))]
    (learned world agent-id subject)))
