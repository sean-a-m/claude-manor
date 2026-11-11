(ns manor.mechanics.custody
  "Custody: one rule for what moves together (docs/custody-design.md).
  Anything, a thing or a person, may be in one person's custody, and
  whatever is in someone's custody goes where they go. That person is its
  custodian; a custodian with everything in their custody, and in the
  custody of those people in turn, is a party.

  World shape: :custodian, an id, on items (manor.mechanics.items: a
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
  (:require [manor.mechanics.builtins :as b]
            [manor.mechanics.items :as items]
            [manor.mechanics.physical :as physical]
            [manor.mechanics.space :as space]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; Accessors

(defn- present?
  "Does `id` count as a custodian or a member of a party: an active person,
  or a thing that exists?"
  [world id]
  (if (w/agent world id) (w/active? world id) (some? (items/item world id))))

(defn custodian
  "The id of the one in whose custody person `id` is, or nil. Custody of a
  person holds only between the living and present: once either has died or
  gone (retired, away), it no longer counts, though the record stays on the
  agent."
  [world id]
  (let [c (get-in world [:agents id :custodian])]
    (when (and c (w/active? world id) (present? world c)) c)))

(defn people-in-custody
  "Ids of the active people in `id`'s custody, in spawn order."
  [world id]
  (keep #(when (= id (:custodian %)) (:id %)) (w/active-agents world)))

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
;; Events

(defn started
  "Event: `actor` starts following `who`. Everyone here sees it."
  [world actor who]
  {:type :agent/following :actor actor :visible-to (space/here world actor) :data {:custodian who}})

(defn stopped
  "Event: `actor` stops following their custodian, for `reason`: :chose
  (follow-stop), :own-way (they went somewhere themselves), :left-behind
  (they couldn't go with them) or :apart (they weren't with them when they
  went; only they know)."
  [world actor reason]
  {:type :agent/stopped-following :actor actor
   :visible-to (if (= :apart reason) #{actor} (space/here world actor))
   :data {:custodian (custodian world actor) :reason reason}})

(defmethod w/apply-event :agent/following [world {:keys [actor data]}]
  (assoc-in world [:agents actor :custodian] (:custodian data)))

(defmethod w/apply-event :agent/stopped-following [world {:keys [actor]}]
  (update-in world [:agents actor] dissoc :custodian))

(defmethod w/perceived-by :agent/following [_] :sight)
(defmethod w/perceived-by :agent/stopped-following [_] :sight)

(defmethod narrate/describe :agent/following [{:keys [actor data]} names]
  (str (narrate/who names actor) " follows " (narrate/who names (:custodian data)) ", to go where they go."))

(defmethod narrate/describe :agent/stopped-following [{:keys [actor data]} names]
  (let [them (narrate/who names (:custodian data))]
    (str (narrate/who names actor)
         (case (:reason data)
           :left-behind (str " can't go with " them ", and stops following them.")
           :apart (str " is no longer with " them ", and stops following them.")
           (str " stops following " them ".")))))

;; ---------------------------------------------------------------------------
;; Going along

(defn- cant-go?
  "Can't `id` go with their custodian on a journey of `travel` rounds (0
  for a walk)?"
  [world id travel]
  (boolean (or (b/asleep? world id)
               (b/hibernating? world id)
               (space/in-transit? world id)
               (physical/movement-reason world id travel))))

(defn- going-with
  "Events for everyone in `mover`'s custody going with them on `move` (their
  :agent/moved or :agent/departed), and for those in theirs in turn. `seen`
  holds everyone already going. Returns [events seen]."
  [world mover move travel seen]
  (reduce (fn [[events seen] f]
            (cond
              (seen f) [events seen]
              (not= (get-in move [:data :from]) (space/location-of world f))
              [(conj events (stopped world f :apart)) seen]
              (cant-go? world f travel) [(conj events (stopped world f :left-behind)) seen]
              :else
              (let [own (assoc move :actor f :data (assoc (:data move) :with mover))
                    [more seen] (going-with world f own travel (conj seen f))]
                [(-> events
                     (cond-> (w/busy world f) (conj (b/free world f mover)))
                     (conj own)
                     (into more))
                 seen])))
          [[] seen]
          (people-in-custody world mover)))

(defn along
  "`events`, an action of `actor`'s that takes them `travel` rounds away (0
  for a walk), with what custody does to it, all computed on `world` before
  the move: if `actor` was following someone, they stop first (they went
  their own way); then, after their :agent/moved or :agent/departed, the
  people in their party go too, with :with naming whom they went with.
  Things in custody need no events: their place is their custodian's."
  [world actor travel events]
  (if-let [move (first (filter #(#{:agent/moved :agent/departed} (:type %)) events))]
    (let [move (assoc move :actor actor)
          [going _] (going-with world actor move travel #{actor})]
      (-> (if (custodian world actor) [(stopped world actor :own-way)] [])
          (into events)
          (into going)))
    events))

(defn taking-along
  "`action`, a moving action, with its events wrapped by `along`;
  `(travel-fn world actor args)` gives the journey's rounds."
  [action travel-fn]
  (update action :effect
          (fn [effect]
            (fn [world actor args]
              (along world actor (travel-fn world actor args) (effect world actor args))))))

(defn- route-travel
  "The rounds of the route `move` takes to `to`."
  [world actor {:keys [to]}]
  (or (:travel (space/route world (space/location-of world actor) to)) 0))

(defn with-move-along
  "`actions` with manor.mechanics.space's `move` taking its mover's party
  along."
  [actions]
  (map #(if (= :move (:name %)) (taking-along % route-travel) %) actions))

;; ---------------------------------------------------------------------------
;; Actions

(defn follow-reason
  "Why `actor` can't follow `who`, or nil."
  [world actor {:keys [who]}]
  (let [a (w/agent world who)]
    (cond (= who actor) "you can't follow yourself"
          (not (and a (w/active? world who) (not= :gm (:role a)))) (str "no one has the id " who)
          (nil? (space/location-of world actor)) "you can't follow anyone while travelling"
          (not (space/together? world actor who)) (str (name-of world who) " is not here")
          (= who (custodian world actor)) (str "you are already following " (name-of world who))
          (leads-to? world who actor) (str (name-of world who) " is following you, so you can't follow them")
          :else (physical/movement-reason world actor 0))))

(def actions
  [{:name :follow
    :kind :free :per-turn 1
    :doc (prompts/doc "docs/following/follow.md")
    :args [:map [:who :string]]
    :valid? follow-reason
    :effect (fn [world actor {:keys [who]}]
              (cond-> []
                (custodian world actor) (conj (stopped world actor :chose))
                true (conj (started world actor who))))
    :reply (fn [world actor {:keys [who]}]
             (str "You are following " (name-of world who) ": you go wherever they go until you use follow-stop."))}

   {:name :follow-stop
    :kind :free :per-turn 1
    :doc (prompts/doc "docs/following/follow-stop.md")
    :args [:map]
    :available? (fn [world actor] (some? (custodian world actor)))
    :valid? (fn [world actor _] (when-not (custodian world actor) "you aren't following anyone"))
    :effect (fn [world actor _] [(stopped world actor :chose)])}])

;; ---------------------------------------------------------------------------
;; Views

(defn add-to-view
  "`view` with, under :you, whom `id` follows, if they're together
  (:following {:id :name}), and who here follows them (:followed-by [{:id :name}]), where there are any."
  [view world id]
  (let [person #(hash-map :id % :name (name-of world %))
        led (when (space/together? world id (custodian world id)) (custodian world id))
        by (seq (filter #(space/together? world id %) (people-in-custody world id)))]
    (cond-> view
      led (assoc-in [:you :following] (person led))
      by (assoc-in [:you :followed-by] (mapv person by)))))
