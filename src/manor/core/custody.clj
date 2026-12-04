(ns manor.core.custody
  "Custody: one rule for what moves together (docs/archived/custody-design.md).
  Anything, a thing or a person, may be in one person's custody, and
  whatever is in someone's custody goes where they go. That person is its
  custodian; a custodian with everything in their custody, and in the
  custody of those people in turn, is a party.

  World shape: :custodian, an id, on items (manor.core.items: a
  carried thing, whose place is its custodian's) and on agents (a follower:
  they keep their own :location and get their own move event when the
  party moves). The custodian is stored as an id and the code that walks a
  party doesn't assume it is a person, so that a vehicle might be one later;
  for now `follow` allows only people.

  Following someone: `follow {who}` puts you in another person's custody
  here, so that whenever they walk or travel you go too, at once and within
  their turn, until you `follow-stop`, go somewhere on your own, or can't
  keep up. Both are free actions, offered in conversations' speaking turns
  too, so someone asked to come along can say yes and follow in the same
  line.

  Asking someone along: `ask-along {who text?}` asks up to `max-asked`
  people here to come with you. A free action with :handoff :react (manor.actions):
  its :react asks each of them, who answers at once, within the asker's turn, with `come-along` (they
  follow the asker, exactly as `follow` would) or `stay-behind`, so someone
  setting off needn't guess whether the other will follow on a later turn.
  Nobody is made to come: that is `take-hold`. It is offered in speaking
  turns too.

  A follower who is busy (spending time on something) when their custodian
  goes stops it and goes with them: the work is judged on the time done, as
  when an interrupted job is stopped. One who can't go (asleep, unconscious,
  unable to move, or no longer in the place the custodian leaves) is left
  behind and stops following. Followers of followers go too. Nobody can
  follow someone who, directly or through others, follows them.

  Every action that moves its actor wraps its events with `along` (the
  ruleset's walk and travel) or is wrapped by `taking-along` (the engine's
  `move`). The agent's view gets `you.following` and `you.followed-by`
  (`add-to-view`). Other movers (hibernation, the operator's `place`,
  arrivals) don't take a party along."
  (:require [clojure.string :as str]
            [manor.core.conversation :as conversation]
            [manor.core.items :as items]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.recent :as recent]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; Accessors

(def max-taken
  "How many people taken and fixed things together one person may have in
  their custody at once: a structural cap; the judge decides what's
  plausible below it (a second piano)."
  4)

(defn fixed-held
  "The fixed things in `id`'s custody (a wardrobe being moved), by name."
  [world id]
  (items/by-name (filter :fixed? (items/held-by world id))))

(defn- present?
  "Does `id` count as a custodian or a member of a party: an active person,
  or a thing that exists?"
  [world id]
  (if (w/agent world id) (w/active? world id) (some? (items/item world id))))

(defn- in-play?
  "Can person `id` be in custody now: active, or dead and taken (a body
  being carried)?"
  [world id]
  (or (w/active? world id)
      (and (w/dead? world id) (get-in world [:agents id :taken?]))))

(defn recorded-custodian
  "The custodian on `id`'s record, whether or not it still counts."
  [world id]
  (get-in world [:agents id :custodian]))

(defn custodian
  "The id of the one in whose custody person `id` is, or nil. Custody of a
  person holds only while both are in play: the custodian active (or a
  thing that exists), the person active, or dead and taken. Once either has
  died or gone (retired, away), it no longer counts, though the record
  stays on the agent."
  [world id]
  (let [c (recorded-custodian world id)]
    (when (and c (in-play? world id) (present? world c)) c)))

(defn- with?
  "Are `a` and `b` together: in one place, or on one journey?"
  [world a b]
  (let [x (w/agent world a) y (w/agent world b)]
    (boolean (or (and (:location x) (= (:location x) (:location y)))
                 (and (:travel x) (= (:travel x) (:travel y)))))))

(defn taken?
  "Is person `id` taken: in the custody of someone they're with, not by
  their own choice? Someone moved apart from their custodian some other way
  (the operator's `place`) isn't, and leaves the custody when either next
  goes anywhere."
  [world id]
  (let [c (custodian world id)]
    (boolean (and c (get-in world [:agents id :taken?]) (with? world id c)))))

(defn link
  "How `id` is in someone's custody, chosen from structure: :following,
  :taken (conscious), :carried (taken, unconscious) or :body (taken, dead);
  nil if in nobody's, or taken but apart from their custodian (moved some
  other way: they leave the custody when either next goes)."
  [world id]
  (cond (taken? world id) (cond (w/dead? world id) :body
                                (not (physical/can? world id :consciousness)) :carried
                                :else :taken)
        (get-in world [:agents id :taken?]) nil
        (custodian world id) :following))

(defn people-in-custody
  "Ids of the people in `id`'s custody, in spawn order: the active ones,
  and the dead who are taken."
  [world id]
  (keep #(when (and (= id (:custodian %)) (in-play? world (:id %))) (:id %))
        (w/agents-in-order world)))

(defn taken-by
  "Ids of the people `id` has taken, in spawn order."
  [world id]
  (filter #(taken? world %) (people-in-custody world id)))

(defn party
  "Everyone and everything going with `id`, not `id` themselves:
  {:people [ids] :things [ids]}, the people in their custody and in those
  people's custody in turn (each once, in the order found), and the things
  in the custody of any of them."
  [world id]
  (let [people (loop [queue (vec (people-in-custody world id)) seen #{id} found []]
                 (if-let [p (first queue)]
                   (if (seen p)
                     (recur (subvec queue 1) seen found)
                     (recur (into (subvec queue 1) (people-in-custody world p)) (conj seen p) (conj found p)))
                   found))]
    {:people people
     :things (vec (for [p (cons id people) it (items/held-by world p)] (:id it)))}))

(defn- leads-to?
  "Does custody on from `id` (their custodian, their custodian's, ...)
  reach `target`?"
  [world id target]
  (loop [x id seen #{}]
    (cond (nil? x) false
          (= x target) true
          (seen x) false
          :else (recur (custodian world x) (conj seen x)))))

(defn- name-of [world id] (:name (w/agent world id) id))

;; ---------------------------------------------------------------------------
;; Presentation: fixed phrases chosen from structure, as prompt templates
;; under custody/ (a setting pack may replace them)

(defn pronouns
  "Template parameters for referring to `id`: :their, :them and :they-go
  (\"his\", \"him\", \"he goes\"), from their :sex, else \"their\", \"them\",
  \"they go\"."
  [world id]
  (case (keyword (:sex (w/agent world id)))
    :male {:their "his" :them "him" :they-go "he goes"}
    :female {:their "her" :them "her" :they-go "she goes"}
    {:their "their" :them "them" :they-go "they go"}))

(defn- phrase
  "The custody template `file` for the link between `person` and
  `custodian`: their names under :person and :custodian, and the pronouns
  of `pronouns-of` (one of them)."
  [world file person custodian pronouns-of]
  (prompts/render world (str "custody/" file ".md")
                  (merge (pronouns world pronouns-of)
                         {:person (name-of world person) :custodian (name-of world custodian)
                          :person-id person :custodian-id custodian})))

(defn shown
  "The phrase for `id`'s place in a custody link, from the point of view
  of `viewer`, or nil when there's nothing to say:
  - `id` in someone's custody: to themselves, `you.taken` (nil for a
    follower: `you.following` says it, and for the senseless); to others,
    \"with Lady Claudeworth\", \"in Constable Rudge's charge\", \"carried by
    Hale\", only while the two are together;
  - with `of`, `id` as the custodian of the person `of`: to themselves
    \"you have Hale in your charge: he goes where you go\", to others \"has
    Hale in his charge\" (nil for a follower: `followed-by` says it)."
  ([world viewer id]
   (when-let [l (link world id)]
     (let [c (custodian world id)]
       (if (= viewer id)
         (when (= :taken l) (phrase world "you-taken" id c c))
         (when (with? world id c) (phrase world (str "with-" (name l)) id c c))))))
  ([world viewer id of]
   (when-let [l (when (= id (custodian world of)) (link world of))]
     (when-not (= :following l)
       (phrase world (str (if (= viewer id) "you-have-" "has-") (name l)) of id
               (if (= viewer id) of id))))))

(defn moving
  "What others see of the fixed thing `it` in `id`'s custody, with its id
  so they can name it: \"moving the wardrobe (wardrobe)\"
  (custody/moving.md), or while `id` is helpless (dead, unconscious or
  unable to grasp: anyone may take hold of it), \"with the wardrobe
  (wardrobe)\" (custody/beside.md)."
  [world id it]
  (prompts/render world (if (physical/helpless? world id) "custody/beside.md" "custody/moving.md")
                  {:thing (items/lower-first (:name it)) :thing-id (:id it)}))

(defn shown-to-others
  "What others see of `id`'s custody links, for a person entry in a view or
  a scene: :with (whose custody they're in), :charge (the people they
  have taken) and :moving (the fixed things they have, see `moving`),
  each only when there's one."
  [world viewer id]
  (let [with (shown world viewer id)
        charge (seq (keep #(shown world viewer id %) (taken-by world id)))
        fixed (seq (map #(moving world id %) (fixed-held world id)))]
    (cond-> {}
      with (assoc :with with)
      charge (assoc :charge (vec charge))
      fixed (assoc :moving (vec fixed)))))

(defn going-reason
  "Why `id` can't go anywhere themselves, or nil: they're taken, by
  someone who isn't helpless (manor.core.physical/helpless?). Once
  their custodian is helpless they may walk away, which ends the custody."
  [world id]
  (when (taken? world id)
    (let [c (custodian world id)]
      (when-not (physical/helpless? world c)
        (phrase world "refused-taken" id c c)))))

;; ---------------------------------------------------------------------------
;; Events

(defn started
  "Event: `actor` starts following `who`. Everyone here sees it."
  [world actor who]
  {:type :agent/following :actor actor :visible-to (space/here world actor) :data {:custodian who}})

(defn stopped
  "Event: `actor` leaves their custodian's custody, for `reason`: :chose
  (follow-stop), :own-way (they went somewhere themselves; for someone
  taken, they got away from a helpless custodian), :left-behind (they
  couldn't go with them) or :apart (they weren't with them when they went;
  only they know). :taken? says they had been taken."
  [world actor reason]
  {:type :agent/stopped-following :actor actor
   :visible-to (if (= :apart reason) #{actor} (space/here world actor))
   :data (cond-> {:custodian (recorded-custodian world actor) :reason reason}
           (get-in world [:agents actor :taken?]) (assoc :taken? true))})

(defmethod w/apply-event :agent/following [world {:keys [actor data]}]
  (update-in world [:agents actor] #(-> % (assoc :custodian (:custodian data)) (dissoc :taken?))))

(defmethod w/apply-event :agent/stopped-following [world {:keys [actor]}]
  (update-in world [:agents actor] dissoc :custodian :taken?))

(defmethod w/perceived-by :agent/following [_] :sight)
(defmethod w/perceived-by :agent/stopped-following [_] :sight)

(defmethod narrate/describe :agent/following [{:keys [actor data]} names]
  (str (narrate/who names actor) " follows " (narrate/who names (:custodian data)) ", to go where they go."))

(defmethod narrate/describe :agent/stopped-following [{:keys [actor data]} names]
  (let [them (narrate/who names (:custodian data))
        params {:person (narrate/who names actor) :custodian them}]
    (if (:taken? data)
      (narrate/render names (if (= :own-way (:reason data)) "custody/got-away.md" "custody/let-go.md") params)
      (str (narrate/who names actor)
           (case (:reason data)
             :left-behind (str " can't go with " them ", and stops following them.")
             :apart (str " is no longer with " them ", and stops following them.")
             (str " stops following " them "."))))))

;; ---------------------------------------------------------------------------
;; Going along

(defn- cant-go?
  "Can't `id` go with their custodian on a journey of `travel` rounds (0
  for a walk)? Someone taken always goes."
  [world id travel]
  (boolean (and (not (get-in world [:agents id :taken?]))
                (or (occupation/asleep? world id)
                    (occupation/hibernating? world id)
                    (space/in-transit? world id)
                    (physical/movement-reason world id travel)))))

(defn- going-with
  "Events for everyone in `mover`'s custody going with them on `move` (their
  :agent/moved or :agent/departed, with :with naming the mover and, for
  someone taken, :as their link: :taken, :carried or :body), and for those
  in theirs in turn. Someone taken who is asleep or busy wakes or stops.
  `seen` holds everyone already going. Returns [events seen]."
  [world mover move travel seen]
  (reduce (fn [[events seen] f]
            (cond
              (seen f) [events seen]
              (not= (get-in move [:data :from]) (space/location-of world f))
              [(conj events (stopped world f :apart)) seen]
              (cant-go? world f travel) [(conj events (stopped world f :left-behind)) seen]
              :else
              (let [l (link world f)
                    own (assoc move :actor f :data (cond-> (assoc (:data move) :with mover)
                                                     (not= :following l) (assoc :as l)
                                                     true (dissoc :by)))
                    [more seen] (going-with world f own travel (conj seen f))]
                [(-> events
                     (cond-> (w/busy world f) (conj (occupation/free world f mover)))
                     (conj own)
                     (into more))
                 seen])))
          [[] seen]
          (people-in-custody world mover)))

(defn along
  "`events`, an action of `actor`'s that takes them `travel` rounds away (0
  for a walk), with what custody does to it, all computed on `world` before
  the move: if `actor` was in someone's custody, they leave it first (they
  went their own way, or were already apart from them); then, after their :agent/moved or :agent/departed,
  the people in their party go too, with :with naming whom they went with.
  Things in custody need no events: their place is their custodian's."
  [world actor travel events]
  (if-let [move (first (filter #(#{:agent/moved :agent/departed} (:type %)) events))]
    (let [move (assoc move :actor actor)
          [going _] (going-with world actor move travel #{actor})]
      (-> (if-let [c (recorded-custodian world actor)]
            [(stopped world actor (if (with? world actor c) :own-way :apart))]
            [])
          (into events)
          (into going)))
    events))

(defn refusing-taken
  "`action` (one that takes its actor somewhere) refused while they are
  taken (see `going-reason`)."
  [action]
  (update action :valid? (fn [valid?]
                           (fn [world actor args]
                             (or (going-reason world actor) (when valid? (valid? world actor args)))))))

(defn taking-along
  "`action`, a moving action, refused while its actor is taken, with its
  events wrapped by `along`; `(travel-fn world actor args)` gives the
  journey's rounds."
  [action travel-fn]
  (-> action
      refusing-taken
      (update :effect
              (fn [effect]
                (fn [world actor args]
                  (along world actor (travel-fn world actor args) (effect world actor args)))))))

(defn- route-travel
  "The rounds of the route `move` takes to `to`."
  [world actor {:keys [to]}]
  (or (:travel (space/route world (space/location-of world actor) to)) 0))

(defn with-move-along
  "`actions` with manor.core.space's `move` taking its mover's party
  along."
  [actions]
  (map #(if (= :move (:name %)) (taking-along % route-travel) %) actions))

(defn leaving
  "`events`, `actor` leaving the map (a :people/departed for them, from
  `take-leave`), with what custody does to it: the living they have taken
  go away with them, the people following them and the bodies they carry
  are left behind, and if `actor` was in someone's custody they leave it.
  Things go with their custodian, needing no events."
  [world actor events]
  (if-let [gone (first (filter #(and (= :people/departed (:type %)) (= actor (get-in % [:data :id]))) events))]
    (-> (if (recorded-custodian world actor) [(stopped world actor :own-way)] [])
        (into events)
        (into (for [p (people-in-custody world actor)]
                (if (and (taken? world p) (w/active? world p))
                  (-> gone
                      (assoc-in [:data :id] p)
                      (assoc-in [:data :reason] (phrase world "taken-away" p actor actor))
                      (update :data dissoc :returns))
                  (stopped world p :left-behind)))))
    events))

(defn leaving-along
  "`action` (`take-leave`) refused while its actor is taken, and taking
  the people they have taken away with them (see `leaving`)."
  [action]
  (-> action
      refusing-taken
      (update :effect (fn [effect] (fn [world actor args] (leaving world actor (effect world actor args)))))))

;; ---------------------------------------------------------------------------
;; Actions

(defn follow-reason
  "Why `actor` can't follow `who`, or nil."
  [world actor {:keys [who]}]
  (let [a (w/agent world who)]
    (cond (= who actor) "you can't follow yourself"
          (not (and a (w/active? world who))) (str "no one has the id " who)
          (nil? (space/location-of world actor)) "you can't follow anyone while travelling"
          (not (space/together? world actor who)) (str (name-of world who) " is not here")
          (going-reason world actor) (going-reason world actor)
          (= who (custodian world actor)) (str "you are already following " (name-of world who))
          (leads-to? world who actor) (str (name-of world who) " is following you, so you can't follow them")
          :else (physical/movement-reason world actor 0))))

(defn- follow-events
  "Events: `actor` starts following `who`, leaving whoever they followed."
  [world actor who]
  (cond-> []
    (recorded-custodian world actor) (conj (stopped world actor :chose))
    true (conj (started world actor who))))

;; ---------------------------------------------------------------------------
;; Asking someone along

(def max-asked "People one `ask-along` can ask." 3)

(def ^:private words
  "A few words said while asking or answering. Models pass \"\" for none."
  [:string {:max 1500 :advised-max conversation/line-limit}])

(defn- and-list [xs]
  (if (next xs) (str (str/join ", " (butlast xs)) " and " (last xs)) (first xs)))

(defn said
  "Events: `actor` says `text` aloud, if there's any: an ordinary
  `:agent/said`, muffled if their speech is impeded."
  [world actor text]
  (when-not (str/blank? text)
    (physical/spoken world actor :speech
                     {:type :agent/said :actor actor :visible-to (space/here world actor)
                      :data {:text (str/trim text) :at (space/location-of world actor)}})))

(defn asked-along
  "Event: `actor` asks `who` (ids) to come along. Everyone here sees it."
  [world actor who]
  {:type :agent/asked-along :actor actor :visible-to (space/here world actor) :data {:who (vec who)}})

(defn stayed
  "Event: `actor`, asked along by `asker`, doesn't go with them; with
  `unanswered?`, because they gave no answer."
  ([world actor asker] (stayed world actor asker false))
  ([world actor asker unanswered?]
   {:type :agent/stayed-behind :actor actor :visible-to (space/here world actor)
    :data (cond-> {:custodian asker} unanswered? (assoc :unanswered? true))}))

(defmethod narrate/describe :agent/asked-along [{:keys [actor data]} names]
  (str (narrate/who names actor) " asks " (and-list (map #(narrate/who names %) (:who data))) " to come along."))

(defmethod narrate/describe :agent/stayed-behind [{:keys [actor data]} names]
  (if (:unanswered? data)
    (str (narrate/who names actor) " gives " (narrate/who names (:custodian data)) " no answer.")
    (str (narrate/who names actor) " doesn't go along with " (narrate/who names (:custodian data)) ".")))

(defn- reason-not-asked
  "Why `actor` can't ask `id` along, or nil. Whether `id` is able to come
  is theirs to find out: `come-along` is checked as `follow` is."
  [world actor id]
  (cond (= id actor) "you can't ask yourself along"
        (conversation/reason-not-drawn-in world actor id) (conversation/reason-not-drawn-in world actor id)
        (= actor (custodian world id)) (str (name-of world id) " already goes where you go")
        (leads-to? world actor id)
        (str "you are following " (name-of world id) ", so they can't follow you; use follow-stop first")))

(defn ask-reason
  "Why `actor` can't ask `who` (ids) along, or nil."
  [world actor {:keys [who text]}]
  (cond (and (not (str/blank? text)) (not (physical/can? world actor :speech)))
        (str (physical/speech-reason world actor) "; leave out text to ask without words")
        (nil? (space/location-of world actor)) "you can't ask anyone along while travelling"
        (going-reason world actor) (going-reason world actor)
        (not= (count who) (count (distinct who))) "name each person in who only once"
        (> (count who) max-asked) (str "you can ask at most " max-asked " people along at once")
        :else (some #(reason-not-asked world actor %) who)))

(defn- answer-actions
  "The tools `asked` answers `asker`'s `ask-along` with: `come-along`
  (follow them; checked as `follow` is) and `stay-behind`, each with a few
  words in `text` if `asked` can speak."
  [world asker asked]
  (let [args (if (physical/can? world asked :speech) [:map [:text {:optional true} words]] [:map])
        hint (prompts/doc "docs/hints/answer.md")
        params {:asker (name-of world asker)}]
    [{:name :come-along :kind :final :hint hint
      :doc (prompts/doc "docs/following/come-along.md" params)
      :args args
      :valid? (fn [world actor _] (follow-reason world actor {:who asker}))
      :effect (fn [world actor {:keys [text]}]
                (into (vec (said world actor text)) (follow-events world actor asker)))}
     {:name :stay-behind :kind :final :hint hint
      :doc (prompts/doc "docs/following/stay-behind.md" params)
      :args args
      :effect (fn [world actor {:keys [text]}]
                (conj (vec (said world actor text)) (stayed world actor asker)))}]))

(defn- asking
  "What the engine needs to put `asker`'s `ask-along` to `asked` (an asking
  its :react gives, manor.actions): their answer tools, the closing of their
  request (agent/asked-along.md), the event if they give no answer, and
  the mock's answer."
  [world asker asked]
  (let [busy (w/busy world asked)]
    {:of asked
     :actions (answer-actions world asker asked)
     :closing (prompts/render world "agent/asked-along.md"
                              (merge (pronouns world asker)
                                     {:asker (name-of world asker)
                                      :words (if (physical/can? world asked :speech)
                                               (prompts/render world "agent/asked-along-words.md" {})
                                               "")
                                      :busy (if (and busy (not (:interrupted-by busy)))
                                              (prompts/render world "agent/asked-along-busy.md"
                                                              {:activity (:activity busy) :asker (name-of world asker)})
                                              "")}))
     :unanswered [(stayed world asked asker true)]
     :mock {:tool :stay-behind}}))

(def actions
  [{:name :follow
    :kind :free :per-turn 1
    :doc (prompts/doc "docs/following/follow.md")
    :args [:map [:who :string]]
    :valid? follow-reason
    :effect (fn [world actor {:keys [who]}] (follow-events world actor who))
    :reply (fn [world _ {:keys [who]}]
             (str "You are following " (name-of world who) ": you go wherever they go until you use follow-stop."))}

   {:name :follow-stop
    :kind :free :per-turn 1
    :doc (prompts/doc "docs/following/follow-stop.md")
    :args [:map]
    :available? (fn [world actor] (= :following (link world actor)))
    :valid? (fn [world actor _]
              (cond (going-reason world actor) (going-reason world actor)
                    (not (custodian world actor)) "you aren't following anyone"))
    :effect (fn [world actor _] [(stopped world actor :chose)])}

   {:name :ask-along
    :kind :free :handoff :react :per-turn 1
    :doc (prompts/doc "docs/following/ask-along.md" {:max-asked max-asked})
    :hint (prompts/doc "docs/hints/ask.md")
    :args [:map
           [:who [:vector {:min 1 :max 10 :decode/json #(if (string? %) [%] %)} :string]]
           [:text {:optional true} words]]
    :valid? ask-reason
    :effect (fn [world actor {:keys [who text]}]
              (conj (vec (said world actor text)) (asked-along world actor who)))
    ;; asked once, for the events holding this call's own asking; nobody after the answers
    :react (fn [world actor {:keys [who]} _ events]
             (when (some #(and (= :agent/asked-along (:type %)) (= actor (:actor %))) events)
               (mapv #(asking world actor %) who)))
    ;; what the asker saw of the answers
    :reply (fn [world actor _ {:keys [events]}]
             (or (not-empty (str/join "\n" (recent/seen-lines world events actor)))
                 "You can't tell what answer you were given."))}])

;; ---------------------------------------------------------------------------
;; Views

(defn add-to-view
  "`view` with, under :you, whom `id` follows, if they're together
  (:following {:id :name}), and who here follows them (:followed-by [{:id
  :name}]); whose charge they are in (:taken, a phrase, see `shown`), and
  whom they have taken (:in-your-charge [phrases]); each only where there
  is one."
  [view world id]
  (let [person #(hash-map :id % :name (name-of world %))
        led (when (and (= :following (link world id)) (space/together? world id (custodian world id))) (custodian world id))
        by (seq (filter #(and (= :following (link world %)) (space/together? world id %)) (people-in-custody world id)))
        taken (shown world id id)
        charge (seq (keep #(shown world id id %) (taken-by world id)))]
    (cond-> view
      led (assoc-in [:you :following] (person led))
      by (assoc-in [:you :followed-by] (mapv person by))
      taken (assoc-in [:you :taken] taken)
      charge (assoc-in [:you :in-your-charge] (vec charge)))))

(defn add-to-people-here
  "`view` with each of `location.people-here` showing their custody links
  as `viewer` sees them (:with, :charge; see `shown-to-others`)."
  [view world viewer]
  (cond-> view
    (get-in view [:location :people-here])
    (update-in [:location :people-here]
               (fn [people] (mapv #(merge % (shown-to-others world viewer (:id %))) people)))))
