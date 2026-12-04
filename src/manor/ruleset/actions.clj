(ns manor.ruleset.actions
  "The ruleset's own actions: `walk` (free) anywhere in the current area,
  `call` to everyone within walking distance, `travel` (a turn) to another
  area, `sleep` in a bedroom, and `rouse` someone asleep or busy; and `pass`,
  noticed only by the people present. Docs and reasons describe mechanics,
  or look names up in the world: nothing here should become false if the
  map changes."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.clock :as clock]
            [manor.core.between :as between]
            [manor.core.custody :as custody]
            [manor.core.items.views :as item-views]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.format :as fmt]
            [manor.judging.traversal :as traversal]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.ruleset.places :as places]
            [manor.world :as w]))

(def max-sleep-hours 12)
(def max-call 300)
(def max-calls 5)

(defn arrival
  "What `walk` replies about the place `id` has walked into: what their view
  would show of it (the place, what lies between it and other places, its
  opening hours, who is there and what they are doing or carrying, and the
  things there), so they needn't `look`.
  Someone who can't see gets only the place's name and :cant-see
  (manor.core.physical/view-by-sight)."
  [world id]
  (let [here (space/location-of world id)
        hours (:hours (space/location world here))
        loc (:location (physical/view-by-sight world id (-> {:location (space/view world id)}
                                                            (item-views/add-to-view world id)
                                                            (custody/add-to-people-here world id))))]
    (cond-> (select-keys loc [:here :people-here :cant-see])
      hours (update :here merge {:open (str/join "-" hours) :open-now? (clock/open-now? world hours)}))))

(defn- hearers
  "Everyone within walking distance of `id`'s place, and `id`."
  [world id]
  (conj (set (mapcat #(space/present world %) (space/area world (space/location-of world id)))) id))

(defn- answers-calls?
  "Would a call stop `id` to answer: are they busy but awake, and not yet interrupted?"
  [world id]
  (let [busy (w/busy world id)]
    (and busy (not= "asleep" (:activity busy)) (not (:hibernating? busy)) (not (:interrupted-by busy)))))

(defn- call-events
  "The call, heard by everyone within walking distance; and if it names
  someone who hears it and is busy but awake, their interruption. With the
  caller's speech impeded, it's a muffled cry heard only in the room
  (manor.core.physical/spoken)."
  [world actor {:keys [text to]}]
  (let [heard-by (if (physical/impeded? world actor :speech) (space/here world actor) (hearers world actor))]
    (cond-> (physical/spoken world actor :call
                             {:type :agent/called :data (cond-> {:text text :at (space/location-of world actor)} to (assoc :to to))
                              :visible-to heard-by})
      (and to (heard-by to) (physical/can? world to :hearing) (answers-calls? world to)) (conj (occupation/interrupt world to actor)))))

(defmethod w/perceived-by :agent/called [_] :hearing)
(defmethod knowledge/subjects :agent/called [{:keys [data]}] (knowledge/typed :location [(:at data)]))

(defmethod narrate/describe :agent/called [{:keys [actor data]} names]
  (str (narrate/who names actor) " calls" (when-let [to (:to data)] (str " for " (narrate/who names to)))
       " from the " (str/lower-case (narrate/place names (:at data))) ": \"" (:text data) "\"" (narrate/muffled data)))

(defn- way-map
  "The map `mover` finds their own way on: the world as they know it
  (manor.knowledge/world-for), so a route never goes through a place they
  don't know (docs/archived/hidden-knowledge-design.md, section 5). Only the path
  is found on it; the events are made on the world as it is."
  [world mover]
  (knowledge/world-for world mover))

(defn- destination-from
  "Where `travel` to `to` goes from `place`: the place itself, or for an
  area name the nearest place of that area from there. nil if neither. A
  journey of several calls aims again from where each call starts, so
  travelling on to an area named goes to its nearest place from the
  waypoint; inside the area named, it is `place` itself: it is reached."
  [world place to]
  (cond (space/location world to) to
        (= to (places/area-of world place)) place
        (contains? (places/area-names world) to) (first (places/way-in world place to))))

(defn- destination
  "Where `actor`'s `travel` to `to` goes from where they stand
  (`destination-from`)."
  [world actor to]
  (destination-from world (space/location-of world actor) to))

(defn- walk-reason
  "Why `actor` can't walk to `to`, or nil."
  [world actor {:keys [to]}]
  (let [here (space/location-of world actor)]
    (cond (nil? (space/location world to))
          (str to " is not a place. Use a place id: " (places/examples (places/walkable world here))
               (when (and (contains? (places/area-names world) to) (not= to (places/area-of world here)))
                 (str "; to go to the " to ", use travel")))
          (= to here) (str "you are already in " (places/loc-name world to))
          (not (contains? (space/area world here) to))
          (str (places/loc-name world to) " is not within walking distance of here; use travel")
          :else (physical/movement-reason world actor 0))))

(defn- walk-events
  "`actor` walking from where they are to `place` along `path` (what
  space/walk-path gives, from here): the :agent/moved, seen by the people
  in both places, with the party going along (custody/along). :via, the
  places passed through before `place` (docs/archived/traversal-design.md), is
  recorded only: nobody there sees the move (3.9). Omitted when `place` is
  next door. The party's moves copy this :data, so they carry it too."
  ([world actor place path] (walk-events world actor place path 0))
  ([world actor place path travel]
   (let [here (space/location-of world actor)
         via (take-while #(not= place %) path)]
     (custody/along world actor travel
                    [{:type :agent/moved :data (cond-> {:from here :to place} (seq via) (assoc :via (vec via)))
                      :visible-to (into (space/here world actor) (space/present world place))}]))))

(declare stopped-moving)

(defn- stopped-events
  "`actor`'s walk to `to`, stopped by `stopper` (traversal/decided): they
  and their party go as far as the stopper's :place and stand there, no
  move at all when it is the place they are leaving. For a person that is
  where they are, always (docs/archived/traversal-design.md, 3.5), so the two are
  together; for a record of what lies between, the place before it
  (docs/archived/between-design.md, 6.2). A :traversal/stopped records it, seen by
  everyone there then."
  [world actor to path stop]
  (stopped-moving world actor to stop #(walk-events %1 %2 %3 path)))

(defn- stopped-moving
  "As `stopped-events`, `move` (fn [world actor place]) giving the events
  of going as far as `place`: a walk's, or a travel's, which may cross a
  leg."
  [world actor to {:keys [stopper probability]} move]
  (let [here (space/location-of world actor)
        place (:place stopper)
        moves (when (not= place here) (move world actor place))
        movers (keep #(when (= :agent/moved (:type %)) (:actor %)) moves)
        seen-by (into (space/present world place) (cons actor movers))]
    (conj (vec moves)
          (if (:between stopper)
            (traversal/stopped-by-between actor (assoc stopper :to to :probability probability) seen-by)
            (traversal/stopped actor {:by (:id stopper) :place place :to to
                                      :activity (:activity stopper) :probability probability}
                               seen-by)))))

(defn- still-on-the-way?
  "Is `stopper` (a candidate, traversal/candidates) still on a walk from
  `here` along `path` and able to stop it: a person still in their place
  on it, or a record still between two places that follow each other on
  it?"
  [world here path stopper]
  (if-let [id (:between stopper)]
    (some (fn [[a b]] (and (= [a b] [(:place stopper) (:beyond stopper)])
                           (some #(= id (:id %)) (between/of world a b))))
          (partition 2 1 (cons here path)))
    (and (some #{(:place stopper)} path)
         (contains? (space/present world (:place stopper)) (:id stopper)))))

(defn- ask-on-the-way
  "walk's :run, for a walk asked about: ask the decision model about the candidates the walk
  meets (manor.judging.traversal: in the place left, the places passed
  through and the destination), from the world as it is now. The result
  says where the walker set off from and what was decided; with no
  candidate left, nothing is asked. The run's events go in for what the
  walker and each candidate lately saw."
  [world actor {:keys [to]} {:keys [decide events]}]
  (let [here (space/location-of world actor)]
    (if-let [{:keys [state questions question-of] :as asked} (traversal/ask world (events) actor to)]
      (assoc (traversal/decided asked (decide "decision/traversal" state questions
                                              {:walker actor :to to :question-of question-of}))
             :from here)
      {:from here :path (space/walk-path (way-map world actor) here to)})))

(defn- still-so?
  "Is what was decided about `actor`'s walk to `to` still so in `world`,
  after the call: they are where they set off from, the way is the same,
  and whoever stopped them is still in their place (a record is still
  there)?"
  [world actor to {:keys [from path stopper]}]
  (and (= from (space/location-of world actor))
       (= path (space/walk-path (way-map world actor) from to))
       (or (nil? stopper)
           (if (:between stopper)
             (still-on-the-way? world from path stopper)
             (contains? (space/present world (:place stopper)) (:id stopper))))))

(defn- moved?
  "Did `actor` move in `events`?"
  [actor events]
  (some #(and (= :agent/moved (:type %)) (= actor (:actor %))) events))

(defn- stop-of
  "`actor`'s latest :traversal/stopped among `events`, or nil."
  [actor events]
  (last (filter #(and (= :traversal/stopped (:type %)) (= actor (:actor %))) events)))

(defn- stopped-reply
  "The reply to a walk stopped at least once (`events`, everything since it
  set off, the reactions included), whether the walker moved or not: each
  stop as the stopped line (traversal/stopped-line: where, by whom, and
  what they are doing, or by what lies between and how it is) and, in order with them, what the walker saw others
  do since (what the one who stopped them said, that they were let pass);
  then on the next line the `arrival` view of the place the walker now
  stands in, as JSON. One string, so the lines can't be missed among the
  view's fields. Moves are left out (the view says where everyone is), and
  so is the stopper's activity being set aside, which is recorded as the
  walker interrupting them."
  [world actor events]
  (let [names (narrate/names world)
        line (fn [event]
               (cond (and (= :traversal/stopped (:type event)) (= actor (:actor event)))
                     (traversal/stopped-line world event)
                     (and (= :travel/waypoint (:type event)) (= actor (:actor event)))
                     (narrate/describe event names)
                     (and (w/visible-to? event actor) (not= actor (:actor event))
                          (not (#{:llm/usage :agent/moved :agent/interrupted} (:type event))) (not= :system (:visible-to event)))
                     (narrate/describe event names)))]
    (str (str/join "\n" (keep line events)) "\n" (fmt/->json (arrival world actor)))))

(defn- onward
  "Events: `walker`, let pass where they were stopped, walks on to `to`: as
  far as the first of `later` (the stoppers further on, traversal/stoppers)
  still on the way (`still-on-the-way?`: a person in their place, a record
  between two of its places), or else all the way. Nothing when they are
  there already or can no longer walk there. A reaction's going on for a
  walk (`reaction`'s `go-on`)."
  [world walker to later]
  (let [here (space/location-of world walker)
        known (way-map world walker)]
    (when (and (not= here to) (nil? (walk-reason known walker {:to to})))
      (let [path (space/walk-path known here to)
            next-stopper (first (filter #(still-on-the-way? world here path %) later))]
        (mapv #(cond-> % (not (contains? % :actor)) (assoc :actor walker))
              (if next-stopper
                (stopped-events world walker to path {:stopper next-stopper :probability (:probability next-stopper)})
                (walk-events world walker to path)))))))

(defn- reaction-actions
  "The tools `stopper` answers with, `walker` having come to them on the
  way to `to`, as {:let-pass :stop-them :pass}, the first two with a few
  words in `text` if the stopper can speak. `let-pass` ends the answer: the walker goes on
  (`onward`) and the stopper carries on with what they were doing, also
  after `stop-them` if nothing they did since ended it. `stop-them` is
  free: the walker stays, and the stopper's activity is set aside as an
  interruption sets it aside: free actions leave it so, `carry-on` goes
  back to it, and any other turn-ending action ends it (`spend-time` to
  take up something else; `pass`, here narrated as stopping the walker).
  `go-on` (fn [world walker later]) gives the events of the walker going
  on (`onward` for a walk)."
  [world stopper walker go-on later]
  (let [args (if (physical/can? world stopper :speech)
               [:map [:text {:optional true} [:string {:max 1500}]]]
               [:map])
        params {:walker (:name (w/agent world walker))}
        here? (fn [world actor _]
                (when-not (space/together? world actor walker) (str (:walker params) " is no longer here")))]
    {:let-pass
     {:name :let-pass :kind :final :hint (prompts/doc "docs/hints/answer.md")
      :leaves-occupation? true
      :doc (prompts/doc "docs/traversal/let-pass.md" params)
      :args args
      :valid? here?
      :effect (fn [world actor {:keys [text]}]
                (-> (vec (custody/said world actor text))
                    (conj (traversal/let-pass world actor walker (space/location-of world actor)))
                    (into (when (:interrupted-by (w/busy world actor)) [(occupation/resume world actor)]))
                    (into (go-on world walker later))))}
     :stop-them
     {:name :stop-them :kind :free :per-turn 1
      :leaves-occupation? true
      :doc (prompts/doc "docs/traversal/stop-them.md" params)
      :args args
      :valid? here?
      :effect (fn [world actor {:keys [text]}]
                (-> (vec (custody/said world actor text))
                    (conj (traversal/kept world actor walker (space/location-of world actor)))
                    (into (when (occupation/engaged? world actor) [(occupation/interrupt world actor walker)]))))
      ;; words muffled by impeded speech weren't heard, so they aren't confirmed
      :reply (fn [world actor {:keys [text]}]
               (traversal/kept-reply world walker (:activity (w/busy world actor))
                                     (when-not (or (str/blank? text) (physical/impeded? world actor :speech))
                                       (str/trim text))))}
     ;; in place of the ordinary pass, whose narration ("waits") says nothing of the walker
     :pass
     {:name :pass :kind :final
      :doc (prompts/doc "docs/traversal/pass.md" params)
      :effect (fn [world actor _] [(traversal/held world actor walker (space/location-of world actor))])}}))

(defn- mock-reaction
  "The mock's answer of someone a walker came to: keep them, then go back
  to what they were doing."
  [{:keys [used]}]
  (if (some #{"stop-them"} used) {:tool :carry-on} {:tool :stop-them}))

(declare reacting)

(defn- reaction
  "walk's :react: whoever last stopped `actor` among `events` answers at
  once, within the walker's turn (docs/archived/traversal-design.md, section 12):
  `let-pass`, or `stop-them` and then a turn of their own (an asking's
  :turn, manor.actions) with their ordinary tools and `let-pass` still
  (and `stop-them`, spent: a second call of it is refused).
  With no answer the walker stays stopped. Asked again after each answer,
  so a walker let pass and stopped further on is answered for there too.
  Nobody answers for a stop by a record of what lies between (a plain
  stop, docs/archived/between-design.md, phase 3). `reacting` does it, for a travel
  too."
  [world actor {:keys [to]} result events]
  (reacting world actor result events (fn [world walker later] (onward world walker to later))))

(defn- reacting
  "Whoever last stopped `actor` among `events`, as `reaction` asks them,
  `go-on` (fn [world walker later]) giving the events of the walker going
  on once let pass."
  [world actor {:keys [stoppers]} events go-on]
  (when-let [{{:keys [by]} :data :as event} (stop-of actor events)]
    (let [[stopper & later] (drop-while #(not= by (:id %)) stoppers)]
      (when (and by stopper (space/together? world by actor))
        (let [{:keys [let-pass stop-them pass]} (reaction-actions world by actor go-on later)]
          [{:of by
            :actions [let-pass stop-them]
            ;; stop-them stays among the tools though it is spent (:per-turn 1): a
            ;; model that no longer finds the tool it just called takes the call
            ;; for a failure and does it over (docs/archived/traversal-design.md, section 17)
            :turn {:begun? (fn [events] (some #(and (= :traversal/kept (:type %)) (= by (:actor %))) events))
                   :actions [let-pass stop-them pass]}
            :closing (traversal/reaction-closing (knowledge/world-for world by) event (:meets stopper)
                                                 (physical/can? world by :speech))
            :unanswered []
            :mock mock-reaction}])))))

(def ^:private changed-on-the-way
  "things changed while you set off, and you haven't gone; walk again")

(def walk
  "`walk` anywhere in the current area, free. A walk that meets someone
  who might stop the walker (traversal/asks?: in the place left, a place
  passed through or the destination), or a record of what lies between
  two places on its way, asks the decision model once (`ask-on-the-way`),
  and ends where the first candidate that stops the walker leaves them
  (`stopped-events`), or at the destination. The call is made outside the
  world's lock, so the walk is then checked again on the live world
  (`still-so?`), and makes no move if it no longer holds. Whoever stops
  the walker then answers at once whether they let them pass (:react,
  `reaction`). A walk with nobody to ask about is its plain move, with no
  result."
  (let [base (custody/refusing-taken
              {:name :walk
               :kind :free
               :doc (prompts/doc "docs/walk.md")
               :args [:map [:to :string]]
               :per-turn physical/walks-per-turn
               :valid? walk-reason
               ;; the plain move, which :run gives when nobody is asked about
               ;; (and what applying a walk purely gives)
               :effect (fn [world actor {:keys [to]}]
                         (walk-events world actor to (space/walk-path (way-map world actor) (space/location-of world actor) to)))})
        ok? (fn [world actor args] (nil? (a/check base world actor args)))]
    (assoc base
           :run (fn [world actor {:keys [to] :as args} services]
                  (if (and (ok? world actor args) (traversal/asks? (knowledge/world-for world actor) actor to))
                    (let [result (ask-on-the-way world actor args services)
                          live ((:world services))]
                      {:result result
                       :events (when (and (ok? live actor args) (still-so? live actor to result))
                                 (if (:stopper result)
                                   (stopped-events live actor to (:path result) result)
                                   (walk-events live actor to (:path result))))})
                    {:events ((:effect base) world actor args)}))
           :react reaction
           :reply (fn [world actor args {:keys [result events]}]
                    ;; a stop comes first: a walker stopped where they are makes no move
                    (cond (nil? result) (arrival world actor)
                          (stop-of actor events) (stopped-reply world actor events)
                          (moved? actor events) (arrival world actor)
                          :else (str "rejected: " (or (a/check base world actor args) changed-on-the-way)))))))

;; ---------------------------------------------------------------------------
;; travel: one timed leg a call, its way checked as a walk's is
;; (docs/archived/traversal-design.md, section 16)

(defn- travel-reason
  "Why `actor` can't travel to `to`, or nil."
  [world actor {:keys [to]}]
  (let [here (space/location-of world actor)
        dest (destination world actor to)]
    (cond (and (nil? (space/location world to)) (= to (places/area-of world here)))
          (str "you are already in the " to "; use walk to go to a particular place, e.g. "
               (places/examples (places/walkable world here)))
          (nil? dest)
          (str to " is not a place. Use a place id: "
               (places/examples (remove (space/area world here) (keys (get-in world [:space :locations]))))
               ", or an area name: " (str/join ", " (places/area-names world)))
          (= dest here) (str "you are already in " (places/loc-name world dest))
          (contains? (space/area world here) dest)
          (str (places/loc-name world dest) " is close by; use walk, which doesn't use up your turn")
          (nil? (space/distance world here dest)) (str "there is no way to " (places/loc-name world dest) " from here")
          :else (physical/movement-reason world actor 1))))

(defn- stage-of
  "How far `actor`'s travel to `to` goes from where they stand
  (space/journey-stage over space/travel-path), with :dest, the place it is
  bound for (`destination`: an area name's nearest place from here), and
  :to, as the traveller named it. Found on the map they know (`way-map`)."
  [world actor to]
  (let [known (way-map world actor)
        here (space/location-of known actor)
        dest (destination known actor to)]
    (assoc (space/journey-stage known here (space/travel-path known here dest)) :dest dest :to to)))

(defn- long-leg?
  "Does the stage's leg take more than a round, putting the traveller in
  transit (so nobody at its far end is asked)?"
  [{:keys [leg]}]
  (boolean (and leg (> (:travel leg) 1))))

(defn- candidate-opts [stage] {:people-at-end? (not (long-leg? stage))})

(defn- ahead-of
  "The places of `path` still ahead of `here`: those after it, when it is
  on the path (a traveller let pass where they were stopped), else all."
  [here path]
  (if (some #{here} path) (vec (rest (drop-while #(not= here %) path))) (vec path)))

(defn- travel-move
  "Events: `actor` goes along the stage's `path` as far as `place`, with
  their party (custody/along, with the rounds it takes): an :agent/moved
  when it takes at most a round, seen by the people at both ends, else an
  :agent/departed, seen where they set off, arriving in as many rounds. The
  places passed are recorded as :via, as a walk's are."
  [world actor path place]
  (let [here (space/location-of world actor)
        ahead (ahead-of here path)
        via (vec (take-while #(not= place %) ahead))
        d (space/rounds-to world here ahead place)
        data (cond-> {:from here :to place} (seq via) (assoc :via via))]
    (custody/along world actor d
                   [(if (<= d 1)
                      {:type :agent/moved :data data
                       :visible-to (into (space/here world actor) (space/present world place))}
                      {:type :agent/departed :data (assoc data :arrives (+ (:round world) d))
                       :visible-to (space/here world actor)})])))

(defn- stage-events
  "Events: `actor` travels the rest of `stage` from where they stand to
  its end, and when that is short of where they are bound (`destination-from`
  its end), is told so: their private
  `space/waypoint` at once, or in transit `space/bound`, so it comes with
  their arrival. Where they are bound is found on the map they know
  (`way-map`)."
  [world actor {:keys [path end to]}]
  (let [dest (destination-from (way-map world actor) end to)
        moves (when (not= end (space/location-of world actor)) (travel-move world actor path end))
        in-transit? (some #(and (= :agent/departed (:type %)) (contains? #{nil actor} (:actor %))) moves)]
    (cond-> (vec moves)
      (and dest (not= end dest)) (conj (if in-transit? (space/bound actor dest) (space/waypoint world actor end dest))))))

(defn- travel-stopped-events
  "Events: `actor`, travelling `stage`, stopped by the candidate of
  `decided` (traversal/decided): they stand where a walker would (in a
  person's place, before a record), having gone along the stage that far."
  [world actor {:keys [path dest]} decided]
  (stopped-moving world actor dest decided (fn [world actor place] (travel-move world actor path place))))

(defn- travel-onward
  "Events: `walker`, let pass on a travel's `stage`, goes on along it: as
  far as the first of `later` still on the way, or else to its end
  (`stage-events`). Nothing when they can no longer go."
  [stage world walker later]
  (let [here (space/location-of world walker)
        ahead (ahead-of here (:path stage))]
    (when (and here (seq ahead) (nil? (custody/going-reason world walker))
               (nil? (physical/movement-reason world walker 1)))
      (let [next-stopper (first (filter #(still-on-the-way? world here ahead %) later))]
        (mapv #(cond-> % (not (contains? % :actor)) (assoc :actor walker))
              (if next-stopper
                (travel-stopped-events world walker stage {:stopper next-stopper :probability (:probability next-stopper)})
                (stage-events world walker stage)))))))

(defn- ask-on-the-journey
  "travel's :run, for a stage asked about: ask the decision model about the candidates the
  stage meets, as a walk's are, from the world as it is now: the result
  has where they set off from (:from), the :stage and what was decided."
  [world actor {:keys [to]} {:keys [decide events]}]
  (let [here (space/location-of world actor)
        stage (stage-of world actor to)
        result {:from here :stage stage :path (:path stage)}]
    (if-let [{:keys [state questions question-of] :as asked}
             (traversal/ask-along world (events) actor (:path stage) (candidate-opts stage))]
      (merge result (traversal/decided asked (decide "decision/traversal" state questions
                                                     {:walker actor :to (:dest stage) :question-of question-of})))
      result)))

(defn- journey-still-so?
  "Is what was decided about `actor`'s travel to `to` still so: they are
  where they set off from, the stage is the same, and whoever stopped them
  is still in their place (a record is still on the way)?"
  [world actor to {:keys [from stage stopper]}]
  (and (= from (space/location-of world actor))
       (= stage (stage-of world actor to))
       (or (nil? stopper)
           (if (:between stopper)
             (still-on-the-way? world from (:path stage) stopper)
             (contains? (space/present world (:place stopper)) (:id stopper))))))

(defn- travel-view
  "What travel to `to` replies once it has taken `actor` somewhere: the
  arrival view of where they are (as walk's), after the line of their
  `space/waypoint` when they are short of where they are bound (the same
  line their later prompts show); or, in transit, \"done\". Where they are
  bound is `destination` from where they now stand, so an area named is
  its nearest place from there."
  [world actor to]
  (let [here (space/location-of world actor)
        dest (destination-from world here to)]
    (cond (nil? here) "done"
          (and dest (not= dest here))
          (str (narrate/describe (space/waypoint world actor here dest) (narrate/names world)) "\n"
               (fmt/->json (arrival world actor)))
          :else (arrival world actor))))

(def travel
  "`travel` to a place beyond walking distance, or an area's nearest place,
  over the quickest way (space/travel-path), one timed leg a call
  (space/journey-stage): the walkable stretch to the first timed
  connection and that leg, and after a leg of at most a round the walkable
  stretch beyond, as far as the destination or the next timed leg. A
  longer leg leaves them in transit, arriving at its far end. Short of the
  destination they are told so privately (`space/waypoint`), and travel
  again to go on.

  The stage is checked as a walk is: with nothing on it that could stop
  them (traversal/asks-along?), it is its plain leg, with no result, and
  ends the turn, as travel always did; otherwise the decision model is
  asked once (`ask-on-the-journey`), the stage checked again on the live
  world, and whoever stops them reacts (:react) as a walker's stopper
  does. Such a travel ends the turn once it has got as far as the leg
  (:ends-turn?): stopped before it, no time has passed and the turn goes
  on, as a stopped walker's does."
  (let [base (custody/refusing-taken
              {:name :travel
               :kind :final
               :doc (prompts/doc "docs/travel.md")
               :args [:map [:to :string]]
               :valid? travel-reason
               ;; the plain leg, which :run gives when nobody is asked about
               ;; (and what applying a travel purely gives)
               :effect (fn [world actor {:keys [to]}] (stage-events world actor (stage-of world actor to)))})
        ok? (fn [world actor args] (nil? (a/check base world actor args)))]
    (assoc base
           :run (fn [world actor {:keys [to] :as args} services]
                  (if (and (ok? world actor args)
                           (let [known (knowledge/world-for world actor)
                                 stage (stage-of known actor to)]
                             (traversal/asks-along? known actor (:path stage) (candidate-opts stage))))
                    (let [{:keys [stage stopper] :as result} (ask-on-the-journey world actor args services)
                          live ((:world services))]
                      {:result result
                       :events (when (and (ok? live actor args) (journey-still-so? live actor to result))
                                 (if stopper
                                   (travel-stopped-events live actor stage result)
                                   (stage-events live actor stage)))})
                    {:events ((:effect base) world actor args)}))
           :react (fn [world actor _ {:keys [stage] :as result} events]
                    (reacting world actor result events (partial travel-onward stage)))
           ;; a plain leg ends the turn; one asked about once past the leg's
           ;; start (or in transit): time has passed
           :ends-turn? (fn [world actor _ {:keys [stage] :as result} _]
                         (let [here (space/location-of world actor)]
                           (boolean (or (nil? result)
                                        (and stage (or (nil? here) (not (some #{here} (:before stage)))))))))
           :reply (fn [world actor args {:keys [result events]}]
                    (cond (nil? result) (travel-view world actor (:to args))
                          (stop-of actor events) (stopped-reply world actor events)
                          (or (moved? actor events) (space/in-transit? world actor)) (travel-view world actor (:to args))
                          :else (str "rejected: " (or (a/check base world actor args)
                                                      "things changed while you set off, and you haven't gone; travel again")))))))

(def actions
  [;; overrides the built-in, which everyone sees: here only people present notice
   {:name :pass
    :doc (prompts/doc "docs/pass.md")
    :effect (fn [world actor _] [{:type :agent/passed :visible-to (space/here world actor)}])}

   walk

   {:name :call
    :kind :free :per-turn max-calls
    :doc (prompts/doc "docs/call.md" {:max-call max-call})
    :args [:map [:text [:string {:min 1 :max max-call}]] [:to {:optional true} :string]]
    :available? (fn [world actor] (physical/can? world actor :speech))
    :valid? (fn [world actor {:keys [to]}]
              (or (physical/speech-reason world actor)
                  (cond (nil? (space/location-of world actor)) "you can't call out while travelling"
                        (= to actor) "you can't call for yourself"
                        (and to (not (some #(= to (:id %)) (w/active-agents world)))) (str "no one has the id " to))))
    :effect call-events}

   travel

   {:name :sleep
    :doc (prompts/doc "docs/sleep.md" {:max-sleep-hours max-sleep-hours})
    :args [:map [:until :string]]
    :valid? (fn [world actor {:keys [until]}]
              (let [round (:round world)
                    bed (places/bedroom-of world actor)
                    here (space/location-of world actor)
                    lodgings (places/lodgings world)]
                (cond (not (or (= :bedroom (:kind (space/location world here)))
                               (and bed (= bed here))
                               (some #{here} lodgings)))
                      (str "go to a bedroom first"
                           (when bed (str "; yours is " (places/loc-name world bed) " (" bed ")"))
                           (when (seq lodgings)
                             (str "; anyone without a bed of their own may sleep at " (places/named world lodgings))))
                      (not (clock/hh-mm? until)) "until must be a time of day like \"07:00\""
                      (> (- (clock/round-at (:clock world) round until) round) (clock/rounds world (* max-sleep-hours 60)))
                      (str until " is more than " max-sleep-hours " hours away; sleep until an earlier time"))))
    :effect (fn [world actor {:keys [until]}]
              [(occupation/occupy world actor "asleep" (clock/round-at (:clock world) (:round world) until) {:asleep? true})])}

   {:name :rouse
    :kind :free
    :doc (prompts/doc "docs/rouse.md")
    :args [:map [:who :string]]
    :valid? (fn [world actor {:keys [who]}]
              (cond (not (space/together? world actor who)) (str who " is not here")
                    (w/dead? world who) (str (:name (w/agent world who)) " is dead")
                    (physical/unconscious? world who)
                    (str (:name (w/agent world who)) " is unconscious: rousing won't bring them round")
                    (not (w/busy world who)) (str (:name (w/agent world who)) " is not asleep or busy")
                    (:interrupted-by (w/busy world who)) (str (:name (w/agent world who)) " has already been interrupted")))
    :effect (fn [world actor {:keys [who]}] [(occupation/interrupt world who actor)])}])

