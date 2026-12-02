(ns manor.judging.traversal
  "A walk can be stopped (docs/traversal-design.md): the walk follows a
  path, a decision model (manor.io.decisions) gives for each candidate in
  the place left, the places passed through and the destination, and for
  each record of what lies between two places on a step of the way
  (manor.core.between, docs/between-design.md), the probability that it
  stops the walker, and the first in that order that does ends the walk:
  the walker stands in a stopping person's place, or in the place before a
  stopping record.

  Which candidates a walk meets (`candidates`, `in-order`, `asks?`), the
  decision request about them (`state`, `questions`, put together by
  `ask`), the reading of the answers (`probabilities`, `decided`), and the
  event of a walker stopped (`stopped`). The ruleset's `walk` asks, and
  then has whoever stopped the walker react (`let-pass`,
  `reaction-closing`). How a
  probability becomes a yes or no (`stops?`) and which candidate it is
  (`first-stopper`) are kept apart from everything else so they can change:
  another threshold, a roll, candidates weighed together. All pure: asking
  the model is the caller's (manor.engine.models/decide!)."
  (:require [clojure.string :as str]
            [manor.core.between :as between]
            [manor.core.custody :as custody]
            [manor.core.items.views :as item-views]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.relations :as relations]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.recent :as recent]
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

(def walk-meets
  "How a walk meets a place that holds a candidate, as the decision state
  says it (each place's :walk): the place being left, a place passed
  through, or the destination. A stopped walker stands in the stopper's
  place whichever it is (manor.ruleset.actions/walk)."
  {:leaving "leaving" :passing "passing through" :entering "entering"})

(defn- met-places
  "The places a walk from `from` along `path` (what
  manor.core.space/walk-path gives: the places after `from`, ending with the
  destination) meets, in order, each [place how]: `from` being left, the
  places passed through, then the destination being entered."
  [from path]
  (concat [[from :leaving]]
          (map vector (butlast path) (repeat :passing))
          (when (seq path) [[(last path) :entering]])))

(defn- connections
  "The records between `before` and `place` (manor.core.between/of), the
  step of a walk into `place`, as candidates: each {:between id :place
  before :beyond place :name :aspects}. :place is where a walker it stops
  stands (docs/between-design.md, 6.2), :beyond the place they don't reach;
  its name and aspects are kept as they are now, for the event of a stop."
  [world before place]
  (vec (for [{:keys [id name aspects]} (when before (between/of world before place))]
         (cond-> {:between id :place before :beyond place :name name}
           (seq aspects) (assoc :aspects aspects)))))

(defn candidates
  "What could stop `walker` on a walk from `from` along `path` (what
  manor.core.space/walk-path gives: the places after `from`, ending with
  the destination): the places that hold something, in the order the walk
  meets them (the place left, the places passed through, the destination;
  docs/traversal-design.md, 3.4), each {:place id :meets how :people [...]
  :connections [...]}, `how` a key of `walk-meets`. :people are the
  candidates there by id, each {:id :place :meets :activity}, so whoever
  stops the walker says where the walk ends. :connections are the records
  of what lies between the place before on the way and this one
  (`connections`), which the walk meets on its way in. A place is given
  when it has either. Pure.

  With `{:people-at-end? false}` the people of the last place are left
  out, its records kept: a journey whose last step is a long leg arrives
  there in a later round, and nobody there is asked
  (docs/traversal-design.md, section 16)."
  ([world walker from path] (candidates world walker from path {}))
  ([world walker from path {:keys [people-at-end?] :or {people-at-end? true}}]
  (let [party (set (:people (custody/party world walker)))
        before (zipmap path (cons from path))
        end (last path)]
    (vec (for [[place how] (met-places from path)
               :let [people (vec (for [id (sort (space/present world place))
                                       :when (and (or people-at-end? (not= place end) (= how :leaving))
                                                  (person-candidate? world walker party id))]
                                   {:id id :place place :meets how :activity (:activity (w/busy world id))}))
                     ways (if (= how :leaving) [] (connections world (before place) place))]
               :when (or (seq people) (seq ways))]
           {:place place :meets how :people people :connections ways})))))

(defn in-order
  "The candidates of `candidates`'s places as one list, in the order met:
  along the walk, and within a place its connections (met on the way in)
  then its people (docs/between-design.md, phase 3). What `first-stopper`
  takes."
  [places]
  (vec (mapcat #(concat (:connections %) (:people %)) places)))

(defn candidate-key
  "What a candidate is known by among a walk's answers: a person's id, or
  [:between id] for a record, so a record's id is never taken for a
  person's."
  [{:keys [id between]}]
  (if between [:between between] id))

;; ---------------------------------------------------------------------------
;; The decision request (docs/traversal-design.md, 3.2 and 3.7)

(def recent-rounds
  "How many rounds of what someone lately saw the decision state gives
  them: this one and the one before, since a stop in one round is usually
  answered in the stopper's turn and followed by the walker's next walk a
  round later."
  2)

(def recent-cap
  "At most this many of the latest lines of what someone lately saw."
  15)

(defn- seen-lately
  "What `id` has lately seen in `events` (`recent-rounds`, at most
  `recent-cap` lines), as their own prompt shows it, or nil when nothing.
  Their own view on purpose: what that person knows, and nothing they
  couldn't."
  [world events id]
  (not-empty (recent/lines-since world events id (max 0 (- (:round world) (dec recent-rounds))) recent-cap)))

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
  others, :recent, what they lately saw (`seen-lately`), and :with_them,
  the people in their party (manor.core.custody/party), each as others see
  them. So the model judges with more than the person on the way could
  know of them; the question asks it to take the walker as that person
  would."
  [world events walker]
  (let [a (w/agent world walker)
        own (into {} (filter (fn [[_ v]] (if (coll? v) (seq v) (some? v))) (select-keys a own-keys)))
        feelings (feelings world walker)
        lately (seen-lately world events walker)
        party (:people (custody/party world walker))]
    (cond-> (merge (shown-person world walker) own)
      feelings (assoc :feelings feelings)
      lately (assoc :recent lately)
      (seq party) (assoc :with_them (mapv #(shown-person world %) party)))))

(defn- candidate-entry
  "A candidate as the decision model reads them: name, position, physical
  statuses and impediments, the activity they're engaged in, and :recent,
  what they lately saw (`seen-lately`: whether they stopped this walker
  already, what passed between them, what they were told)."
  [world events {:keys [id activity]}]
  (let [a (w/agent world id)
        title (position-title world id)
        lately (seen-lately world events id)]
    (cond-> (physical/with-status {:name (:name a)} a)
      title (assoc :position title)
      true (assoc :activity activity)
      lately (assoc :recent lately))))

(defn- connection-entry
  "A record on the way as the decision model reads it: its name,
  description and aspects, as anyone there sees it."
  [world {:keys [between name aspects]}]
  (let [desc (:desc (between/record world between))]
    (cond-> {:name name}
      desc (assoc :description desc)
      (seq aspects) (assoc :aspects aspects))))

(defn- place-entry
  "A place the walk meets as the decision model reads it: its name,
  description and aspects (what anyone there sees), :walk, how the walk
  meets it (a value of `walk-meets`: leaving it, passing through it, entering
  it), :way_in, what lies on the way into it from the place before it on
  the route (`connection-entry`), and :people, its candidates; each of the
  last two only when there are some."
  [world events {:keys [place meets people connections]}]
  (let [loc (space/location world place)]
    (cond-> {:name (:name loc place)}
      (:desc loc) (assoc :description (:desc loc))
      (seq (:aspects loc)) (assoc :aspects (:aspects loc))
      true (assoc :walk (walk-meets meets))
      (seq connections) (assoc :way_in (mapv #(connection-entry world %) connections))
      (seq people) (assoc :people (mapv #(candidate-entry world events %) people)))))

(defn state
  "What the decision model reads about one walk (3.7), as named fields:
  :moving-agent (`walker-entry`: the walker, named for whoever is moving
  however they move), :from and :to (place names), :route (the names of
  every place of the walk in the order walked, from the place left to the
  destination: `path` is what manor.core.space/walk-path gave), and
  :places, the places the walk meets that hold a candidate (`places`, what `candidates`
  gives: the place left, places passed through, the destination), in that
  order, each with its name, description, how the walk meets it (:walk),
  what lies on the way into it (:way_in) and its people.
  The walker is given in full; the candidates and the walker's party only
  as others see them. The walker and each candidate carry what they
  lately saw in `events` (the run's, so far), each by their own view. No
  ids: a question points at its candidate by path (`candidate-path`,
  `connection-path`)."
  [world events walker to path places]
  (let [place-name #(:name (space/location world %) %)
        from (space/location-of world walker)]
    {:moving-agent (walker-entry world events walker)
     :from (place-name from)
     :to (place-name to)
     :route (mapv place-name (cons from path))
     :places (mapv #(place-entry world events %) places)}))

(defn question-key
  "The question id for the `j`th candidate of the `i`th place in :places.
  Not sent to the model."
  [i j]
  (keyword (str "stops-" i "-" j)))

(defn candidate-path
  "Where in the state the `j`th candidate of the `i`th place the walk meets
  is, as the question's instructions point at it."
  [i j]
  (str "places[" i "].people[" j "]"))

(defn connection-key
  "The question id for the `k`th record on the way into the `i`th place in
  :places. Not sent to the model."
  [i k]
  (keyword (str "through-" i "-" k)))

(defn connection-path
  "Where in the state the `k`th record on the way into the `i`th place the
  walk meets is, as the question's instructions point at it."
  [i k]
  (str "places[" i "].way_in[" k "]"))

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

(defn- connection-question
  "The noul for the record at `path` (docs/between-design.md, phase 3):
  does it stop the walker going through, given who they are, what they
  carry and who is with them? Its own templates; a high value means it
  stops them."
  [world path]
  {:type :noul
   :instructions {:connection (str "`" path "`")
                  :question (prompts/render world "decisions/between-stops.md" {})}
   :criteria {:true (prompts/render world "decisions/between-stops-true.md" {})
              :false (prompts/render world "decisions/between-stops-false.md" {})}})

(defn questions
  "One noul per candidate in `state`'s :places (3.2), keyed by
  `question-key`: does this candidate stop the walker from leaving, passing
  through or entering their place? And one per record on the way, keyed by
  `connection-key`: does it stop the walker going through? All go in one
  request; each is answered on its own."
  [world state]
  (into (sorted-map)
        (concat
         (for [[i place] (map-indexed vector (:places state))
               j (range (count (:people place)))]
           [(question-key i j) (question world (candidate-path i j))])
         (for [[i place] (map-indexed vector (:places state))
               k (range (count (:way_in place)))]
           [(connection-key i k) (connection-question world (connection-path i k))]))))

(defn- keyed
  "Each candidate of `places` (what `candidates` gives) with its question
  id: [candidate question-id], people and records alike."
  [places]
  (for [[i place] (map-indexed vector places)
        [qk cs] [[#(question-key i %) (:people place)] [#(connection-key i %) (:connections place)]]
        [j c] (map-indexed vector cs)]
    [c (qk j)]))

(defn probabilities
  "The probability each candidate stops the walker, by `candidate-key`,
  from the checked `answers` (manor.io.decisions/check-answers) to
  `questions` asked about `places` (what `candidates` gave): what
  `first-stopper` takes. A missing answer gives no probability, which
  `first-stopper` refuses."
  [places answers]
  (into {} (for [[c k] (keyed places)
                 :let [p (get-in answers [k :noul])]
                 :when (number? p)]
             [(candidate-key c) p])))

(defn- on-the-way
  "`walker`'s `path` from where they stand and the places it meets that
  hold a candidate ({:path :places}), or nil when there are none. `opts`
  go to `candidates`."
  [world walker path opts]
  (let [from (space/location-of world walker)
        places (when (seq path) (candidates world walker from path opts))]
    (when (seq places) {:path path :places places})))

(defn- walk-path-of
  "The way `walker` walks to `to` from where they stand, found on the map
  they know (manor.knowledge/world-for), as the ruleset's walk finds it:
  never through a place they don't know. The candidates on it are read
  from the world as it is."
  [world walker to]
  (space/walk-path (knowledge/world-for world walker) (space/location-of world walker) to))

(defn asks?
  "Does `walker`'s walk to `to` need the decision model: does the place
  left, a place passed through or the destination hold a candidate, or a
  step of the way a record of what lies between (every such walk asks; no
  code reads a record's aspects)? Cheaper than `ask`, which also builds the
  request."
  [world walker to]
  (some? (on-the-way world walker (walk-path-of world walker to) {})))

(defn asks-along?
  "Does a move of `walker`'s along `path` (from where they stand, the last
  place where it ends) meet a candidate? As `asks?`, for any path: a stage
  of a journey (the ruleset's travel). `opts` go to `candidates`."
  [world walker path opts]
  (some? (on-the-way world walker path opts)))

(defn question-of
  "Each candidate's question id in the request about `places` (what
  `candidates` gives), by `candidate-key` (a person's id, [:between id] for
  a record): for a mock's policy."
  [places]
  (into {} (for [[c k] (keyed places)] [(candidate-key c) k])))

(defn ask-along
  "As `ask` below, for a move of `walker`'s along `path` (from where they stand,
  ending where it ends, which the state gives as :to): a stage of a
  journey. `opts` go to `candidates`."
  [world events walker path opts]
  (when-let [{:keys [places] :as found} (on-the-way world walker path opts)]
    (let [st (state world events walker (last path) path places)]
      (assoc found :candidates (in-order places) :state st
             :questions (questions world st) :question-of (question-of places)))))

(defn ask
  "Everything pure about deciding `walker`'s walk to `to`, with `events`
  the run's so far (for what the walker and the candidates lately saw):
  nil when the walk meets no candidate (the walk needs no call), else
  {:path :places (`candidates`) :candidates (`in-order`, for
  `first-stopper`) :state :questions :question-of}. Read the answers back
  with `probabilities` over :places."
  [world events walker to]
  (ask-along world events walker (walk-path-of world walker to) {}))

(defn stops?
  "Does a candidate stop the walker, given the `probability` (0 to 1) the
  decision model gave that it does? Anything over a half, for now."
  [probability]
  (> probability 0.5))

(declare stoppers)

(defn decided
  "What the decision model's checked `answers` to `asked` (what `ask`
  gave) mean for the walk: {:path} when nobody stops the walker, with
  :stopper (the candidate: a person {:id :place :meets :activity}, or a
  record {:between :place :beyond :name :aspects}) and :probability when
  one does (`first-stopper`; its :meets says where the walk ends), and
  :stoppers, everyone who would stop them in the order met (`stoppers`,
  the first of them the :stopper), for a walker the first lets pass.
  Throws when a candidate has no answer."
  [asked answers]
  (let [ps (probabilities (:places asked) answers)
        [stopper :as all] (vec (stoppers (:candidates asked) ps))]
    (cond-> {:path (:path asked)}
      stopper (assoc :stopper stopper :probability (get ps (candidate-key stopper)) :stoppers all))))

(defn stopped
  "Event: `walker`, on the way to `to`, is stopped by the person `by`, who
  is engaged in `activity` (as it was when the decision model was asked:
  `probability`, its answer that they would). `place` is the stopper's
  place, where the walker now stands. A record only: the walker's
  :agent/moved, if any, changes the world. The activity is kept in the
  event so its narration needs nothing of a world that has changed since.
  `seen-by` are the people there, the walker and their party among them."
  [walker {:keys [by place to activity probability]} seen-by]
  {:type :traversal/stopped :actor walker :visible-to (set seen-by)
   :data {:by by :at place :to to :activity activity :probability probability}})

(defn stopped-by-between
  "Event: `walker`, on the way to `to`, is stopped by the record `between`
  (docs/between-design.md, phase 3): they stand in `place`, the place
  before it, and don't reach `beyond`. The record's `name` and `aspects`
  are kept as they were when the decision model was asked (`probability`),
  since the record can change later and its narration reads the event
  alone. A record only, as `stopped` is; nobody reacts to it. `seen-by` are
  the people in `place`, the walker and their party among them."
  [walker {:keys [between name aspects place beyond to probability]} seen-by]
  {:type :traversal/stopped :actor walker :visible-to (set seen-by)
   :data (cond-> {:between between :name name :at place :beyond beyond :to to :probability probability}
           (seq aspects) (assoc :aspects aspects))})

(defn- as-it-is
  "A stopping record's aspects as the reason a walker gets: \": barred,
  creaking\", the phrases in key order, or \"\" when it has none."
  [aspects]
  (if (seq aspects) (str ": " (str/join ", " (vals (into (sorted-map) aspects)))) ""))

(defn- stopped-params [{:keys [actor data]} names]
  (if (:between data)
    {:walker (narrate/who names actor) :place (narrate/place names (:at data))
     :name (:name data) :beyond (narrate/place names (:beyond data)) :as-it-is (as-it-is (:aspects data))}
    {:walker (narrate/who names actor) :place (narrate/place names (:at data))
     :name (narrate/who names (:by data)) :activity (:activity data)}))

(defn- stopped-template
  "The template for a :traversal/stopped `event`: by a person, or the
  `-between` one by a record."
  [base {:keys [data]}]
  (str base (when (:between data) "-between") ".md"))

(defn stopped-line
  "The stopped walker's own message (docs/traversal-design.md, 3.8), from
  the template traversal/you-stopped.md filled with the facts of their
  :traversal/stopped `event`: where they were stopped and now stand, by
  whom, and what that person is engaged in. No reason is given: there is
  none. Stopped by a record, traversal/you-stopped-between.md: where they
  stand, the record's name, the place beyond and the record's aspects as
  they were, which are the only reason."
  [world event]
  (prompts/render world (stopped-template "traversal/you-stopped" event) (stopped-params event (narrate/names world))))

;; seen as a move is; the one who stopped the walker always knows
(defmethod w/perceived-by :traversal/stopped [_] :sight)
(defmethod w/done-to :traversal/stopped [{:keys [data]}] (some-> (:by data) vector))

(defmethod narrate/describe :traversal/stopped [event names]
  (narrate/render names (stopped-template "traversal/stopped" event) (stopped-params event names)))

(defn stoppers
  "The candidates that stop the walker, in the order met, one for each
  place where anyone does: the one most likely to there (the first listed,
  when equal), with its :probability. Each record that stops the walker is
  a stop of its own, never one with the people of a place.
  `candidates` are in the order met, each a map with its :place and an :id
  (a person) or :between (a record), and `probabilities` maps each
  `candidate-key` to the probability that it stops the walker. A candidate
  with no probability is an error, never taken as letting the walker by.
  Several people stopping someone together are not weighed together yet."
  [candidates probabilities]
  (let [p (fn [candidate]
            (let [p (get probabilities (candidate-key candidate))]
              (when-not (number? p)
                (throw (ex-info (str "No probability for the candidate " (candidate-key candidate)) {:candidate candidate})))
              p))]
    (keep (fn [in-place]
            (when-let [stopping (seq (filter (comp stops? p) in-place))]
              ;; the first of the highest: reduce keeps the earlier one on a tie
              (let [likeliest (reduce #(if (> (p %2) (p %1)) %2 %1) stopping)]
                (assoc likeliest :probability (p likeliest)))))
          ;; people by place; a record alone (its :between differs from theirs, nil)
          (partition-by (juxt :place :between) candidates))))

(defn first-stopper
  "The candidate that stops the walker, or nil if none does: the first of
  `stoppers`, without its :probability."
  [candidates probabilities]
  (some-> (first (stoppers candidates probabilities)) (dissoc :probability)))

;; ---------------------------------------------------------------------------
;; The reaction (docs/traversal-design.md, section 12): whoever stopped the
;; walker says at once whether they let them pass

(defn let-pass
  "Event: `stopper`, having stopped `walker` at `place`, lets them go on.
  A record only, seen by everyone there: the walker's :agent/moved, if
  they have further to go, changes the world."
  [world stopper walker place]
  {:type :traversal/let-pass :actor stopper :visible-to (space/here world stopper)
   :data {:walker walker :at place}})

(defmethod w/perceived-by :traversal/let-pass [_] :sight)
(defmethod w/done-to :traversal/let-pass [{:keys [data]}] [(:walker data)])

(defmethod narrate/describe :traversal/let-pass [{:keys [actor data]} names]
  (narrate/render names "traversal/let-pass.md"
                  {:name (narrate/who names actor) :walker (narrate/who names (:walker data))}))

(defn kept
  "Event: `stopper`, having stopped `walker` at `place`, has them stay for
  now, to deal with them. A record only, seen by everyone there."
  [world stopper walker place]
  {:type :traversal/kept :actor stopper :visible-to (space/here world stopper)
   :data {:walker walker :at place}})

(defmethod w/perceived-by :traversal/kept [_] :sight)
(defmethod w/done-to :traversal/kept [{:keys [data]}] [(:walker data)])

(defmethod narrate/describe :traversal/kept [{:keys [actor data]} names]
  (narrate/render names "traversal/kept.md"
                  {:name (narrate/who names actor) :walker (narrate/who names (:walker data))}))

(defn held
  "Event: `stopper`, having kept `walker` at `place`, does no more about
  them: the walker is stopped there. What `pass` is within the reaction,
  so onlookers read that the walker was stopped and not that someone
  waits. A record only, seen by everyone there."
  [world stopper walker place]
  {:type :traversal/held :actor stopper :visible-to (space/here world stopper)
   :data {:walker walker :at place}})

(defmethod w/perceived-by :traversal/held [_] :sight)
(defmethod w/done-to :traversal/held [{:keys [data]}] [(:walker data)])

(defmethod narrate/describe :traversal/held [{:keys [actor data]} names]
  (narrate/render names "traversal/held.md"
                  {:name (narrate/who names actor) :walker (narrate/who names (:walker data))}))

(defn reaction-closing
  "The end of the request of `stopper`, whom `walker` has just come to on
  a walk (their :traversal/stopped `event`; `meets`, how the walk met the
  stopper's place): what happened and the two answers
  (agent/stopped-someone.md), with the sentence about words when
  `speaks?`. Neutral about why one would keep someone: to turn them away
  or to do them a service."
  [world event meets speaks?]
  (let [names (narrate/names world)]
    (prompts/render world "agent/stopped-someone.md"
                    (assoc (stopped-params event names)
                           :walk (walk-meets meets)
                           :words (if speaks?
                                    (prompts/render world "agent/stopped-someone-words.md"
                                                    {:walker (narrate/who names (:actor event))})
                                    "")))))

(defn kept-reply
  "What `stopper` is told on keeping `walker` (`stop-them`'s reply,
  traversal/you-kept.md): the words they said with it (`said`, or nil:
  traversal/you-kept-said.md, so that nobody says them over again), that
  the walker is here, what was set aside (`activity`, or nil) and how this
  ends."
  ([world walker activity] (kept-reply world walker activity nil))
  ([world walker activity said]
   (let [walker-name (:name (w/agent world walker))]
     (prompts/render world "traversal/you-kept.md"
                     {:walker walker-name
                      :said (if said
                              (prompts/render world "traversal/you-kept-said.md" {:walker walker-name :text said})
                              "")
                      :aside (if activity
                               (prompts/render world "traversal/you-kept-aside.md" {:activity activity})
                               "")}))))
