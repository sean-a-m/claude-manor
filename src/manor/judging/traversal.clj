(ns manor.judging.traversal
  "A walk can be stopped on the way (docs/traversal-design.md): the walk
  follows a path, a decision model (manor.io.decisions) gives for each
  candidate on it the probability that it stops the walker, and the first
  candidate along the path that does ends the walk there.

  Which candidates a path holds (`candidates`, `in-order`, `asks?`), the
  decision request about them (`state`, `questions`, put together by
  `ask`), the reading of the answers (`probabilities`, `decided`), and the
  event of a walker stopped (`stopped`). The ruleset's `walk` asks. How a
  probability becomes a yes or no (`stops?`) and which candidate it is
  (`first-stopper`) are kept apart from everything else so they can change:
  another threshold, a roll, candidates weighed together. All pure: asking
  the model is the caller's (manor.engine.models/decide!)."
  (:require [manor.core.custody :as custody]
            [manor.core.items.views :as item-views]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.relations :as relations]
            [manor.core.space :as space]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(defn- person-candidate?
  "Could `id` stop `walker` (rule 3.6): engaged in an activity, awake and
  attending (manor.core.occupation/engaged?), conscious and alive, and
  neither the walker nor in their `party`?"
  [world walker party id]
  (and (not= id walker)
       (not (party id))
       (not (w/dead? world id))
       (not (physical/unconscious? world id))
       (occupation/engaged? world id)))

(defn candidates
  "What could stop `walker` on `path` (what manor.core.space/walk-path
  gives: the places after the one left, ending with the destination): the
  places passed through, neither the one left nor the destination, that
  hold something, in path order, each {:place id :people [...] :connections
  []}. :people are the candidates there by id, each {:id :place :activity};
  :connections is for obstacles on the way, not collected yet. Pure."
  [world walker path]
  (let [party (set (:people (custody/party world walker)))]
    (vec (for [place (butlast path)
               :let [people (vec (for [id (sort (space/present world place))
                                       :when (person-candidate? world walker party id)]
                                   {:id id :place place :activity (:activity (w/busy world id))}))]
               :when (seq people)]
           {:place place :people people :connections []}))))

(defn in-order
  "The candidates of `candidates`'s places as one list, in the order met:
  along the path, and within a place people then connections. What
  `first-stopper` takes."
  [places]
  (vec (mapcat #(concat (:people %) (:connections %)) places)))

;; ---------------------------------------------------------------------------
;; The decision request (docs/traversal-design.md, 3.2 and 3.7)

(defn- position-title [world id] (:title (positions/position world id)))

(defn- carried-entry
  "A thing carried as the decision model reads it: name, description and
  aspects, the description under :description as a place's is."
  [{:keys [name desc aspects]}]
  (cond-> {:name name}
    desc (assoc :description desc)
    (seq aspects) (assoc :aspects aspects)))

(defn- shown-person
  "`id` as anyone with them sees them (manor.core.items.views/look-person:
  appearance, aspects, physical statuses, custody links as others see them,
  what they carry), with their position's title, and without ids. What
  they're doing is left out: a walker is walking, and the people with them
  go where they go."
  [world id]
  (let [p (item-views/look-person world id)
        title (position-title world id)]
    (cond-> (dissoc p :doing)
      title (assoc :position title)
      (:carrying p) (update :carrying (fn [things] (mapv carried-entry things))))))

(def ^:private own-keys
  "What the engine holds about a person beyond what others see, as the
  walker's entry gives it. Their notes and journal are left out: they grow
  without limit, and a question has a size limit."
  [:sex :manner :persona :situation :circumstances :goals :inner :temperament])

(defn- feelings
  "`id`'s feelings toward everyone they have any about, by name: the latest
  entries a judge sees (manor.core.relations/judge-view), or nil."
  [world id]
  (let [others (keys (:relations (w/agent world id)))]
    (not-empty (into (array-map)
                     (for [[other entries] (relations/judge-view world id others)]
                       [(:name (w/agent world other) other) entries])))))

(defn- walker-entry
  "The walker as the decision model reads them: everything, to keep it
  simple (the user, 2026-11-30). What anyone sees (`shown-person`), what
  the engine holds besides (`own-keys`: who they are, their situation and
  circumstances, goals, inner state, temperament), their :feelings toward
  others, and :with_them, the people in their party
  (manor.core.custody/party), each as others see them. So the model judges
  with more than the person on the way could know of them; the question
  asks it to take the walker as that person would."
  [world walker]
  (let [a (w/agent world walker)
        own (into {} (filter (fn [[_ v]] (if (coll? v) (seq v) (some? v))) (select-keys a own-keys)))
        feelings (feelings world walker)
        party (:people (custody/party world walker))]
    (cond-> (merge (shown-person world walker) own)
      feelings (assoc :feelings feelings)
      (seq party) (assoc :with_them (mapv #(shown-person world %) party)))))

(defn- candidate-entry
  "A candidate as the decision model reads them: name, position, physical
  statuses and impediments, and the activity they're engaged in."
  [world {:keys [id activity]}]
  (let [a (w/agent world id)
        title (position-title world id)]
    (cond-> (physical/with-status {:name (:name a)} a)
      title (assoc :position title)
      true (assoc :activity activity))))

(defn- place-entry
  "A place passed through as the decision model reads it: its name,
  description and aspects (what anyone there sees), and its candidates."
  [world {:keys [place people]}]
  (let [loc (space/location world place)]
    (cond-> {:name (:name loc place)}
      (:desc loc) (assoc :description (:desc loc))
      (seq (:aspects loc)) (assoc :aspects (:aspects loc))
      true (assoc :people (mapv #(candidate-entry world %) people)))))

(defn state
  "What the decision model reads about one walk (3.7), as named fields:
  :moving-agent (`walker-entry`: the walker, named for whoever is moving
  however they move), :from and :to (place names), and :passing, the
  places passed through that hold a candidate (`places`, what `candidates`
  gives), in path order, each with its name, description and candidates.
  The walker is given in full; the candidates and the walker's party only
  as others see them. No recent events and no ids: a question points at
  its candidate by path (`candidate-path`)."
  [world walker to places]
  (let [place-name #(:name (space/location world %) %)]
    {:moving-agent (walker-entry world walker)
     :from (place-name (space/location-of world walker))
     :to (place-name to)
     :passing (mapv #(place-entry world %) places)}))

(defn question-key
  "The question id for the `j`th candidate of the `i`th place in :passing.
  Not sent to the model."
  [i j]
  (keyword (str "stops-" i "-" j)))

(defn candidate-path
  "Where in the state the `j`th candidate of the `i`th place passed through
  is, as the question's instructions point at it."
  [i j]
  (str "passing[" i "].people[" j "]"))

(defn- question
  "The noul for the candidate at `path`: a structured instructions object,
  the candidate in one field and the question in another (as Jev's
  documentation recommends for one question per item), and criteria. A
  high value means the candidate stops the walker."
  [world path]
  {:type :noul
   :instructions {:candidate (str "`" path "`")
                  :question (prompts/render world "decisions/traversal-stops.md" {})}
   :criteria {:true (prompts/render world "decisions/traversal-stops-true.md" {})
              :false (prompts/render world "decisions/traversal-stops-false.md" {})}})

(defn questions
  "One noul per candidate in `state`'s :passing (3.2), keyed by
  `question-key`: does this candidate stop the walker from passing through
  their place? All go in one request; each is answered on its own."
  [world state]
  (into (sorted-map)
        (for [[i place] (map-indexed vector (:passing state))
              j (range (count (:people place)))]
          [(question-key i j) (question world (candidate-path i j))])))

(defn probabilities
  "The probability each candidate stops the walker, by candidate id, from
  the checked `answers` (manor.io.decisions/check-answers) to `questions`
  asked about `places` (what `candidates` gave): what `first-stopper`
  takes. A missing answer gives no probability, which `first-stopper`
  refuses."
  [places answers]
  (into {} (for [[i place] (map-indexed vector places)
                 [j {:keys [id]}] (map-indexed vector (:people place))
                 :let [p (get-in answers [(question-key i j) :noul])]
                 :when (number? p)]
             [id p])))

(defn- on-the-way
  "`walker`'s path to `to` and the places on it that hold a candidate
  ({:path :places}), or nil when there are none."
  [world walker to]
  (let [path (space/walk-path world (space/location-of world walker) to)
        places (when path (candidates world walker path))]
    (when (seq places) {:path path :places places})))

(defn asks?
  "Does `walker`'s walk to `to` need the decision model: does its path
  hold a candidate? Cheaper than `ask`, which also builds the request."
  [world walker to]
  (some? (on-the-way world walker to)))

(defn question-of
  "Each candidate's question id in the request about `places` (what
  `candidates` gives), by candidate id: for a mock's policy."
  [places]
  (into {} (for [[i place] (map-indexed vector places)
                 [j {:keys [id]}] (map-indexed vector (:people place))]
             [id (question-key i j)])))

(defn ask
  "Everything pure about deciding `walker`'s walk to `to`: nil when the
  path holds no candidate (the walk needs no call), else {:path
  :places (`candidates`) :candidates (`in-order`, for `first-stopper`)
  :state :questions :question-of}. Read the answers back with
  `probabilities` over :places."
  [world walker to]
  (when-let [{:keys [places] :as found} (on-the-way world walker to)]
    (let [st (state world walker to places)]
      (assoc found :candidates (in-order places) :state st
             :questions (questions world st) :question-of (question-of places)))))

(defn stops?
  "Does a candidate stop the walker, given the `probability` (0 to 1) the
  decision model gave that it does? Anything over a half, for now."
  [probability]
  (> probability 0.5))

(declare first-stopper)

(defn decided
  "What the decision model's checked `answers` to `asked` (what `ask`
  gave) mean for the walk: {:path} when nobody stops the walker, with
  :stopper (the candidate, {:id :place :activity}) and :probability when
  one does (`first-stopper`). Throws when a candidate has no answer."
  [asked answers]
  (let [ps (probabilities (:places asked) answers)
        stopper (first-stopper (:candidates asked) ps)]
    (cond-> {:path (:path asked)}
      stopper (assoc :stopper stopper :probability (get ps (:id stopper))))))

(defn stopped
  "Event: `walker`, on the way to `to`, is stopped at `place` by the
  person `by`, who is engaged in `activity` (as it was when the decision
  model was asked: `probability`, its answer that they would). A record
  only: the walker's :agent/moved to `place` changes the world. The
  activity is kept in the event so its narration needs nothing of a world
  that has changed since. `seen-by` are the people in that place when it
  happens, the walker and their party among them."
  [walker {:keys [by place to activity probability]} seen-by]
  {:type :traversal/stopped :actor walker :visible-to (set seen-by)
   :data {:by by :at place :to to :activity activity :probability probability}})

(defn- stopped-params [{:keys [actor data]} names]
  {:walker (narrate/who names actor) :place (narrate/place names (:at data))
   :name (narrate/who names (:by data)) :activity (:activity data)})

(defn stopped-line
  "The stopped walker's own message (docs/traversal-design.md, 3.8), from
  the template traversal/you-stopped.md filled with the facts of their
  :traversal/stopped `event`: where, by whom, and what that person is
  engaged in. No reason is given: there is none."
  [world event]
  (prompts/render world "traversal/you-stopped.md" (stopped-params event (narrate/names world))))

;; seen as a move is; the one who stopped the walker always knows
(defmethod w/perceived-by :traversal/stopped [_] :sight)
(defmethod w/done-to :traversal/stopped [{:keys [data]}] [(:by data)])

(defmethod narrate/describe :traversal/stopped [event names]
  (narrate/render names "traversal/stopped.md" (stopped-params event names)))

(defn first-stopper
  "The first of `candidates` that stops the walker, or nil if none does.
  `candidates` are in the order met: along the path, and within one place in
  the order listed. Each is a map with an :id, and `probabilities` maps each
  :id to the probability that it stops the walker. A candidate with no
  probability is an error, never taken as letting the walker by."
  [candidates probabilities]
  (first (filter (fn [{:keys [id] :as candidate}]
                   (let [p (get probabilities id)]
                     (when-not (number? p)
                       (throw (ex-info (str "No probability for the candidate " id) {:candidate candidate})))
                     (stops? p)))
                 candidates)))
