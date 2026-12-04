(ns manor.judging.item-actions
  "Item actions, for every role: all free but timed activities
  and `act-on`, an immediate act on other people that the work judge
  decides within the turn. `look` and `open` change nothing: they only
  reply."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.clock :as clock]
            [manor.core.between :as between]
            [manor.core.custody :as custody]
            [manor.core.items :as items]
            [manor.judging.find :as item-find]
            [manor.judging.portion :as portion]
            [manor.judging.read :as reading]
            [manor.core.items.views :as item-views]
            [manor.core.items.work :as item-work]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.physical.changes :as physical-changes]
            [manor.core.space :as space]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(defn- listing
  "\"china-cabinet (China cabinet), piano (Piano)\", or `none`."
  [items none]
  (if (seq items)
    (str/join ", " (map #(str (:id %) " (" (:name %) ")") (items/by-name items)))
    none))

(defn- here-list
  "The items `actor` can see here, for reasons: never what's in closed
  containers, and nothing if they can't see."
  [world actor]
  (if (physical/can? world actor :sight)
    (str "items here: " (listing (items/visible-at world (space/location-of world actor)) "none"))
    "you can't see what's here"))

(defn- carried-list [world actor]
  (str "you carry: " (listing (items/held-by world actor) "nothing")))

(defn- held-by-helpless
  "The person here who holds `it`, or the thing it's in, and can't keep hold
  of it (dead, unconscious or unable to grasp, see manor.core.physical),
  or nil."
  [world actor it]
  (let [custodian (:custodian (items/outermost world it))]
    (when (and custodian (not= actor custodian) (space/together? world actor custodian) (physical/helpless? world custodian))
      custodian)))

(defn- grasp-reason
  "Why `actor` can't take hold of things, or nil."
  [world actor cant]
  (physical/disabled-reason world actor :grasp cant))

(defn- take-reason
  "Why `actor` can't take the item `id`, or nil: it must lie here, directly or
  in a container (at any depth, open or closed), and not be fixed, or be
  held (or be in something held) by someone here who can't keep hold of it
  (a fixed thing never: it is taken hold of with `take-hold`).
  Something inside what anyone else keeps hold of is just \"not here\", so
  nothing hidden leaks. With their grasp disabled, they can't take anything.
  `fixed-hint` (the scenario's :items :fixed-hint), if given, ends the
  refusal of a fixed thing, saying how it could be moved: a string, or
  (fn [world item]) => string."
  ([world actor args] (take-reason nil world actor args))
  ([fixed-hint world actor {id :item}]
  (let [it (items/item world id)
        custodian (:custodian it)
        fixed (fn [] (str "the " (:name it) " is fixed in place"
                          (when fixed-hint (str "; " (if (fn? fixed-hint) (fixed-hint world it) fixed-hint)))))]
    (cond
      (nil? (space/location-of world actor)) "you can't pick things up while travelling"
      (not (physical/can? world actor :grasp)) (grasp-reason world actor "pick things up")
      (= actor custodian) (str "you are already carrying the " (:name it))
      (and it (held-by-helpless world actor it)) (when (:fixed? it) (fixed))
      (and custodian (space/together? world actor custodian))
      (str (:name (w/agent world custodian)) " is holding the " (:name it))
      (not (and it (items/reachable? world actor it))) (str id " is not here; " (here-list world actor))
      (:fixed? it) (fixed)))))

(defn- fixed-carried-reason
  "Why `actor` can't hand over or put away the fixed thing `id` they have
  (a wardrobe being moved), or nil: it is only set down
  (custody/fixed-carried.md)."
  [world actor id]
  (let [it (items/item world id)]
    (when (and (:fixed? it) (= actor (:custodian it)))
      (prompts/render world "custody/fixed-carried.md" {:thing (items/lower-first (:name it)) :id id}))))

(defn- container-reason
  "Why `actor` can't get at the container `id`, or nil."
  [world actor id verb]
  (let [box (items/item world id)]
    (cond
      (not (and box (items/reachable? world actor box))) (str id " is not here; " (here-list world actor))
      (not (:container box)) (str "the " (:name box) " is not something you can " verb))))

(defn- put-in-reason
  "Why `actor` can't put the item `id` in the container `to`, or nil: the
  item is carried or could be taken here, the container is here or carried,
  and the item isn't the container or around it."
  [fixed-hint world actor {id :item to :container}]
  (let [it (items/item world id)]
    (or (grasp-reason world actor "put things in anything")
        (fixed-carried-reason world actor id)
        (when-not (and it (= actor (:custodian it))) (take-reason fixed-hint world actor {:item id}))
        (container-reason world actor to "put things in")
        (cond
          (or (= id to) (some #(= to (:id %)) (items/within world id)))
          (str "you can't put the " (:name it) " inside itself")
          (= to (:in it)) (str "the " (:name it) " is already in the " (:name (items/item world to)))))))

(defn- source-reason
  "Why `actor` can't take part of what the container `id` holds, or nil
  (an `amount` with a container as `item`, manor.judging.portion):
  not picking the container up, only reaching into it, so a fixed one or
  one they carry will do. They can grasp and aren't travelling, and it is
  here or carried, at any depth, open or closed, or held by someone here
  who can't keep hold of it; inside what anyone else keeps hold of, it is
  just \"not here\"."
  [world actor {id :item}]
  (let [box (items/item world id)]
    (cond
      (nil? (space/location-of world actor)) "you can't take things out of anything while travelling"
      (not (physical/can? world actor :grasp)) (grasp-reason world actor "take things out of anything")
      (not (and box (or (items/reachable? world actor box) (held-by-helpless world actor box))))
      (str id " is not here; " (here-list world actor)))))

(defn- put-in-source-reason
  "Why `actor` can't put part of what the container `id` holds into `to`,
  or nil: they can reach into it (`source-reason`), `to` is a container
  they can get at, and not the source itself."
  [world actor {id :item to :container :as args}]
  (or (source-reason world actor args)
      (container-reason world actor to "put things in")
      (when (= id to) (str "it is already in the " (:name (items/item world to))))))

(defn- open-reason [world actor {id :container}]
  (if (space/location-of world actor)
    (or (grasp-reason world actor "open things")
        (physical/sight-reason world actor "see inside things")
        (container-reason world actor id "open"))
    "you can't open things while travelling"))

(defn- carrying-reason [world actor id]
  (when-not (= actor (:custodian (items/item world id)))
    (str "you are not carrying " id "; " (carried-list world actor))))

(defn- carried-or-packed?
  "Does `actor` carry the item `id`, or something it's inside?"
  [world actor id]
  (some->> (items/item world id) (items/outermost world) :custodian (= actor)))

(defn- give-reason
  "Why `actor` can't give the item `id` to `to`, or nil: they carry it, or
  something it's in, and `to` is someone else here."
  [world actor {id :item to :to}]
  (or (grasp-reason world actor "hand things over")
      (fixed-carried-reason world actor id)
      (when-not (carried-or-packed? world actor id) (carrying-reason world actor id))
      (cond (= to actor) "you already have it; give it to someone else here"
            (not (some #(= to (:id %)) (w/active-agents world))) (str "no one has the id " to)
            (not (space/together? world actor to)) (str to " is not here"))))

(defn- person-id?
  "Does `id` in `on` name a person: not an item or the place, but someone
  taking part?"
  [world actor id]
  (and (nil? (items/item world id))
       (not= id (space/location-of world actor))
       (some #(= id (:id %)) (w/active-agents world))))

(defn- people-list
  "The people here, for reasons: \"people here: you (ada), Ben (ben)\";
  only yourself if you can't see."
  [world actor]
  (str "people here: you (" actor ")"
       (if (physical/can? world actor :sight)
         (str/join (for [id (sort (disj (space/present world (space/location-of world actor)) actor))]
                     (str ", " (:name (w/agent world id)) " (" id ")")))
         "; you can't see who else is here")))

(defn- between-named-reason
  "Why `id` can't be named, when it is a between record's
  (manor.core.between): what lies between places is judged with the place,
  so it needs no naming, only describing in `doing`."
  [world id]
  (when-let [rec (between/record world id)]
    (str "the " (items/lower-first (:name rec)) " (" id ") is not a thing to name: what lies between this place "
         "and another is part of the place, and changes with whatever you do here; say what you do to it in doing")))

(defn- work-reason
  "Why `actor` can't name `id` as focus: items here or carried, the place
  they're in, a container in scope (see items/containers-for), or a person
  here (themselves included) are allowed. A between record is never
  named (`between-named-reason`)."
  [world actor id]
  (let [it (items/item world id)
        custodian (:custodian it)
        here (space/location-of world actor)]
    (cond
      (between-named-reason world id) (between-named-reason world id)
      (= actor custodian) nil
      (and custodian (space/together? world actor custodian)) (str (:name (w/agent world custodian)) " is holding the " (:name it))
      (and it (items/reachable? world actor it)) nil
      (= id here) nil
      (items/in-scope? world here id) nil
      (person-id? world actor id)
      (when-not (or (= id actor) (space/together? world actor id))
        (str (:name (w/agent world id)) " is not here; " (people-list world actor)))
      :else
      (str id " is neither here nor carried by you; this place: " here " (" (:name (space/location world here)) "); "
           (here-list world actor) "; " (carried-list world actor) "; " (people-list world actor)))))

(defn- work-on-reason [world actor {ids :items}]
  (cond (nil? (space/location-of world actor)) "you can't work on things while travelling"
        :else (some #(work-reason world actor %) (distinct ids))))

(defn- work-on-events
  "The job (seen by nobody) and the occupation that carries its id (seen by
  everyone here). The people named go under :people, the things under
  :items. Job ids come from the world's event count, so they are
  deterministic."
  [world actor {ids :items :keys [doing hours]}]
  (let [id (str "job-" (inc (:seq world)))
        due (+ (:round world) (clock/rounds world (* 60 (or hours items/default-work-hours))))
        {people true things false} (group-by #(boolean (person-id? world actor %)) (distinct ids))]
    [{:type :item/work-begun :visible-to :operator
      :data (cond-> {:id id :actor actor :items (vec things) :doing doing
                     :place (space/location-of world actor) :started (:round world) :due due}
              (seq people) (assoc :people (vec people)))}
     (assoc-in (occupation/occupy world actor doing due) [:data :job] id)]))

(defn- put-in-events
  "Move at once. The reducer marks the containers dirty, and the tidy judge
  keeps their stock and lacking true next round (manor.judging.tidy)."
  [world actor {id :item to :container}]
  [{:type :item/put-in :data {:item id :into to} :visible-to (space/here world actor)}])

(defn- timed-activity
  "One activity, with work-on's old argument spelling retained as an alias.
  With `act-on?`, its doc points to `act-on` for what's done at once."
  [action-name act-on?]
  (let [alias? (= :work-on action-name)
        activity-args (fn [args] (if alias? args (assoc args :items (:on args))))]
    {:name action-name
     :kind :final
     :doc (fn [world]
            (prompts/render world "docs/items/spend-time.md"
                            {:alias (if alias? (str (prompts/render world "docs/items/work-on-alias.md" {}) " ") "")
                             :advised-doing items/advised-doing :max-work-hours items/max-work-hours
                             :max-work-items items/max-work-items :on (if alias? "items" "on")
                             :act-on (if act-on? (str (prompts/render world "docs/items/spend-time-act-on.md" {}) " ") "")}))
     :args [:map
            [(if alias? :items :on) (if alias? {} {:optional true})
             [:vector {:min (if alias? 1 0) :max items/max-work-items} :string]]
            [:doing [:string {:min 3 :max items/max-doing :json-schema/maxLength items/advised-doing}]]
            [:hours {:optional true} [:double {:min 0.5 :max items/max-work-hours}]]]
     :admission :items/activity-check
     :valid? (fn [world actor args] (work-on-reason world actor (activity-args args)))
     :effect (fn [world actor args] (work-on-events world actor (activity-args args)))}))

(def max-act-on
  "How many people an act may be done to."
  3)

(def max-act-with
  "How many things an act may use."
  2)

(defn- on-reason
  "Why `actor` can't act on `id`, or nil: someone else here, alive or dead."
  [world actor id]
  (cond (= id actor) "name only other people with on, not yourself"
        (not (or (w/active? world id) (w/dead? world id))) (str "no one has the id " id "; " (people-list world actor))
        (not (space/together? world actor id)) (str (:name (w/agent world id)) " is not here; " (people-list world actor))))

(defn- with-reason
  "Why `actor` can't use the item `id` in an act, or nil: it must be here or carried."
  [world actor id]
  (let [it (items/item world id)]
    (or (between-named-reason world id)
        (when-not (and it (items/reachable? world actor it))
          (str id " is neither here nor carried by you; " (here-list world actor) "; " (carried-list world actor))))))

(defn- act-on-reason [world actor {:keys [on with]}]
  (or (when-not (w/active? world actor) "only living participants can act on people")
      (physical/disabled-reason world actor :consciousness "act")
      (when (nil? (space/location-of world actor)) "you can't act on people while travelling")
      (some #(on-reason world actor %) (distinct on))
      (some #(with-reason world actor %) (distinct with))))

(defn- act-on-events
  "The act's events, from its judgement (see manor.engine.resolve): what
  item-work/result-events gives, then the interruption of anyone acted on
  who is still busy (asleep, working), as with a change to their body."
  [world actor _ {:keys [job work verdict] :as result}]
  (let [evs (item-work/result-events world job (item-work/acted-on world job work verdict) result)]
    (into evs (physical-changes/interrupts (reduce w/apply-event world evs) (:people job) actor))))

(defn- judged-act
  "A :run for an act judged at once by the scene judge (the engine's
  :judge-job service): `job-of` (fn [world actor args]) gives its job,
  and its outcome is `act-on-events`. What the actor came on in doing it
  is emitted before the act's own events."
  [job-of]
  (fn [world actor args {:keys [judge-job]}]
    (let [job (job-of world actor args)]
      {:events []
       :result (judge-job job (item-work/act-work world job)
                          (fn [world judged] (act-on-events world actor args judged)))})))

(defn- act-on-reply
  "The act's summary, or without one (a failed judgement) its narration:
  from the judged outcome's own events, those the judge service returned."
  [world _ _ {{:keys [events]} :result}]
  (let [acted (first (filter #(= :person/acted-on (:type %)) events))]
    (or (get-in acted [:data :summary]) (n/describe acted (n/names world)))))

(def act-on
  "Doing something to other people here at once: judged by the work judge
  within the turn (manor.engine.resolve's :judge-job service), it ends the turn with
  no occupation. A scenario offers it with its :items config's :act-on?."
  {:name :act-on
   :kind :final
   :doc (prompts/doc "docs/items/act-on.md" {:max-act-on max-act-on :max-act-with max-act-with :advised-doing items/advised-doing})
   :args [:map
          [:on [:vector {:min 1 :max max-act-on} :string]]
          [:with {:optional true} [:vector {:max max-act-with} :string]]
          [:doing [:string {:min 3 :max items/max-doing :json-schema/maxLength items/advised-doing}]]]
   :valid? act-on-reason
   :run (judged-act item-work/act-job)
   :reply act-on-reply})

(defn- thing-of?
  "Does `id` in take-hold's `of` name a thing rather than a person?"
  [world id]
  (and (items/item world id) (not (w/agent world id))))

(defn- fixed-of-reason
  "Why `actor` can't take hold of the thing `id`, or nil: a fixed thing,
  standing here, not inside anything, or one someone here has who can't
  keep hold of it (see `held-by-helpless`). An ordinary thing is taken
  with `take`."
  [world actor id]
  (let [it (items/item world id)
        custodian (:custodian it)]
    (cond (not (:fixed? it)) (str "the " (:name it) " isn't fixed: to carry it, use `take`")
          (= actor custodian) (str "you already have the " (:name it))
          (held-by-helpless world actor it) (grasp-reason world actor "take hold of things")
          (and custodian (space/together? world actor custodian))
          (str (:name (w/agent world custodian)) " is moving the " (:name it))
          (not (and (:place it) (= (:place it) (space/location-of world actor))))
          (str id " is not here; " (here-list world actor))
          :else (grasp-reason world actor "take hold of things"))))

(defn- of-reason
  "Why `actor` can't take hold of `id`, or nil: a fixed thing here (see
  `fixed-of-reason`), or someone else here, alive or dead, not already in
  their charge."
  [world actor id]
  (cond (thing-of? world id) (fixed-of-reason world actor id)
        (and (= actor (custody/custodian world id)) (custody/taken? world id))
        (str "you already have " (:name (w/agent world id)))
        :else (on-reason world actor id)))

(defn- in-custody-count
  "How many people taken and fixed things `actor` has, counted against
  custody/max-taken."
  [world actor]
  (+ (count (custody/taken-by world actor)) (count (custody/fixed-held world actor))))

(defn- cap-reason
  "Why `actor` can't take hold of `of` as well as what they already have,
  or nil: at most custody/max-taken people and fixed things."
  [world actor of]
  (when (> (+ (in-custody-count world actor) (count (distinct of))) custody/max-taken)
    (str "you can't have more than " custody/max-taken " people and heavy things at once; "
         "set something down with `put-down` first")))

(defn- take-hold-reason [world actor {:keys [of with]}]
  (or (when-not (w/active? world actor) "only living participants can take hold of anything")
      (physical/disabled-reason world actor :consciousness "act")
      (when (nil? (space/location-of world actor)) "you can't take hold of anything while travelling")
      (some #(of-reason world actor %) (distinct of))
      (some #(with-reason world actor %) (distinct with))
      (cap-reason world actor of)))

(defn- custody-job
  "`job` (an act's) marked as taking hold of its people (:custody :take)
  or letting go of them (:custody :let-go), for the judge (manor.judging.scene)."
  [job custody]
  (assoc job :custody custody))

(defn- take-hold-job
  "take-hold's act: the people named under :people (`on`), the fixed things
  under :items with what's used (`with`) and also under :holding (the only
  fixed things the judge's `moved` may take up, see
  manor.judging.scene), marked :custody :take."
  [world actor {:keys [of with doing]}]
  (let [{things true people false} (group-by #(boolean (thing-of? world %)) (distinct of))]
    (-> (item-work/act-job world actor {:on (vec people) :with (vec (distinct (concat things with))) :doing doing})
        (assoc :holding (vec things))
        (custody-job :take))))

(def take-hold
  "Taking hold of people or fixed things here, to have them in your custody,
  so they go where you go (manor.core.custody): judged at once by the
  work judge on `act-on`'s machinery, whose `moved` puts each with the
  actor, or not. Offered with `act-on`."
  {:name :take-hold
   :kind :final
   :doc (prompts/doc "docs/items/take-hold.md" {:max-act-on max-act-on :max-act-with max-act-with :advised-doing items/advised-doing})
   :args [:map
          [:of [:vector {:min 1 :max max-act-on} :string]]
          [:with {:optional true} [:vector {:max max-act-with} :string]]
          [:doing [:string {:min 3 :max items/max-doing :json-schema/maxLength items/advised-doing}]]]
   :valid? take-hold-reason
   :run (judged-act take-hold-job)
   :reply act-on-reply})

(defn- letting-go?
  "Does a `put-down` call name a person (letting go of someone taken) or
  a fixed thing (setting it down): a judged call?"
  [world {id :item}]
  (or (some? (w/agent world id)) (:fixed? (items/item world id))))

(defn- let-go-reason
  "Why `actor` can't let go of the person `id`, or nil: they must have
  taken them, and be able to act."
  [world actor id]
  (let [a (w/agent world id)]
    (cond (not (= actor (custody/custodian world id))) (str "you don't have " (:name a) "; " (carried-list world actor))
          (not (custody/taken? world id))
          (str (:name a) " is following you, not in your charge: they stop with `follow-stop`, or ask them to")
          (not (w/active? world actor)) "only living participants can let go of people"
          :else (physical/disabled-reason world actor :consciousness "act"))))

(defn- put-down-reason [world actor {id :item}]
  (or (when-not (space/location-of world actor) "you can't put things down while travelling")
      (cond (w/agent world id) (let-go-reason world actor id)
            (letting-go? world {:item id})
            (or (carrying-reason world actor id)
                (when-not (w/active? world actor) "only living participants can set things down")
                (physical/disabled-reason world actor :consciousness "act"))
            :else (carrying-reason world actor id))))

(defn- put-down-job
  "put-down's judged act: letting go of a person (under :people) or
  setting down a fixed thing (under :items and :holding), marked :custody :let-go,
  with a `doing` of its own when none is given."
  [world actor {id :item :keys [doing]}]
  (let [person (w/agent world id)
        default (if person
                  (prompts/render world "custody/letting-go.md" {:person (:name person)})
                  (prompts/render world "custody/setting-down.md" {:thing (items/lower-first (:name (items/item world id)))}))]
    (custody-job (if person
                   (item-work/act-job world actor {:on [id] :doing (or doing default)})
                   (assoc (item-work/act-job world actor {:with [id] :doing (or doing default)}) :holding [id]))
                 :let-go)))

(defn- put-down-effect
  "An ordinary put-down: the thing is left here."
  [world actor {id :item}]
  [{:type :item/put-down :data {:item id :place (space/location-of world actor)}
    :visible-to (space/here world actor)}])

(def plain-put-down
  "Putting down something carried, free; or, naming a person you have
  taken or a fixed thing you have (manor.core.custody), letting go of
  them or setting it down, judged as an act (that call ends the turn,
  :ends-turn?, and the work judge's `moved` frees them or sets it down,
  still fixed, or not)."
  {:name :put-down
   :kind :free
   :hint (prompts/doc "docs/hints/put-down.md")
   :doc (prompts/doc "docs/items/put-down.md" {:advised-doing items/advised-doing})
   :args [:map [:item :string]
          [:doing {:optional true} [:string {:min 3 :max items/max-doing :json-schema/maxLength items/advised-doing}]]]
   :valid? put-down-reason
   :effect put-down-effect
   ;; only the letting-go call is judged; an ordinary put-down is its :effect
   :run (let [judged (judged-act put-down-job)]
          (fn [world actor args services]
            (if (letting-go? world args)
              (judged world actor args services)
              {:events (put-down-effect world actor args)})))
   ;; the judged letting-go, the one call with a result, ends the turn
   :ends-turn? (fn [_ _ _ result _] (some? result))
   :reply (fn [world actor args {:keys [result] :as outcome}]
            (if result (act-on-reply world actor args outcome) "ok"))})

(declare find-events find-reply)

(defn actions
  "The item actions (`read` and `write` among them, manor.judging.read),
  configured by a scenario's :items: `act-on?` to offer
  `act-on` and `take-hold`, and `fixed-hint`, the end of take's refusal of a fixed thing."
  ([] (actions {}))
  ([{:keys [act-on? fixed-hint]}]
   (cond->
    [{:name :find
      :kind :free :hint a/query-hint :per-turn 1
      :doc (prompts/doc "docs/items/find.md")
      :args [:map [:what [:string {:min 1 :max 60}]]]
      :available? (fn [world actor] (some? (space/location-of world actor)))
      :valid? (fn [world actor _]
                (when-not (space/location-of world actor)
                  "you can't find things while travelling"))
      :adjudicate :items/find :on-result item-find/find-events
      :reply (fn [world actor args {:keys [result events]}]
               (item-find/find-reply world actor args (assoc result :events events)))}

     {:name :look
      :kind :free
      :doc (prompts/doc "docs/items/look.md")
      :valid? (fn [world actor _]
                (if (space/location-of world actor)
                  (physical/sight-reason world actor "look around")
                  "you can't look around while travelling"))
      :reply (fn [world actor _] (item-views/look world actor))}

     (portion/divisible
      {:name :take
       :kind :free
       :doc (prompts/doc "docs/items/take.md")
       :args [:map [:item :string]]
       :valid? (partial take-reason fixed-hint)
       :effect (fn [world actor {id :item}]
                 (let [it (items/item world id)
                       from (held-by-helpless world actor it)]
                   [{:type :item/taken :data (cond-> {:item id :from-place (items/place-of world it)}
                                               (:in it) (assoc :from-item (:in it))
                                               from (assoc :from-person from))
                     :visible-to (space/here world actor)}]))}
      source-reason)

     {:name :open
      :kind :free
      :doc (prompts/doc "docs/items/open.md")
      :args [:map [:container :string]]
      :valid? open-reason
      :reply (fn [world _ {id :container}] (item-views/opened world (items/item world id)))}

     (portion/divisible
      {:name :put-in
       :kind :free
       :doc (prompts/doc "docs/items/put-in.md")
       :args [:map [:item :string] [:container :string]]
       :valid? (partial put-in-reason fixed-hint)
       :effect put-in-events}
      put-in-source-reason)

     (portion/divisible plain-put-down)

     (portion/divisible
      {:name :give
       :kind :free
       :doc (prompts/doc "docs/items/give.md")
       :args [:map [:item :string] [:to :string]]
       :valid? give-reason
       :effect (fn [world actor {id :item to :to}]
                 (let [box (:in (items/item world id))]
                   [{:type :item/given :data (cond-> {:item id :to to} box (assoc :from-item box))
                     :visible-to (space/here world actor)}]))}
      ;; a container the giver carries, directly or packed, is checked as a
      ;; thing given from it is
      give-reason)

     (timed-activity :spend-time act-on?)
     (timed-activity :work-on act-on?)
     reading/read-action
     reading/write-action]
    act-on? (conj act-on take-hold))))
