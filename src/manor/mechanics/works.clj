(ns manor.mechanics.works
  "Works (docs/fixtures-design.md): lasting changes to the things of a
  place, planned, given to someone and carried out. A work is an
  engine-owned record in [:state :work-orders], keyed by its id (\"work-N\").
  `plan-work`, a query, asks the works judge (manor.mechanics.works.judge)
  for a plan: `install` (something new made and fitted here, or with a
  target a thing of the home brought here and fitted), `fabricate`
  (something new made here, set down fixed), `alter` (a thing here changed
  in place, keeping its id), `move` or `remove`
  (docs/works-away-design.md 4). `order-work` offers a
  plan someone knows to a worker with them at a price, paid from the
  household or the orderer's own purse, or takes it on oneself (paying the
  materials at once); the two haggle with `revise-work` until whoever
  didn't set the current price answers with `accept-work`, which pays the
  price and puts the labour (price less materials) in the worker's purse;
  the worker may `decline-work`; `cancel-work` drops a plan not yet
  accepted. Planner, orderer and worker
  see it under `works` in their views, and while it's open so does
  everyone in the home, who may give a plan nobody has taken
  (docs/fixtures-design.md decision 13); a thing has one open work at a time. The worker does it with `do-work`:
  each phase an ordinary timed item job with a :work-order reference,
  which can be stopped and resumed. The scene judge's `work` entry on the
  last phase decides the outcome (:works/done or :works/failed), which
  applies the work. Accepted work keeps its worker on
  task: a calendar entry, the early reminder, no hibernation. Money is kept in the setting's smallest unit; tools take
  prices as money text (\"£15 10s\"), read by `money/parse`. Works paid
  from the household's account are in its order book
  (manor.mechanics.purchases, :kind :work records)."
  (:require [clojure.string :as str]
            [manor.clock :as clock]
            [manor.mechanics.builtins :as b]
            [manor.mechanics.calendar :as calendar]
            [manor.mechanics.hiring :as hiring]
            [manor.mechanics.items :as items]
            [manor.mechanics.items.actions :as item-actions]
            [manor.mechanics.money :as money]
            [manor.mechanics.payments :as payments]
            [manor.mechanics.purchases :as purchases]
            [manor.mechanics.space :as space]
            [manor.mechanics.visits :as visits]
            [manor.mechanics.works.judge :as judge]
            [manor.mechanics.works.return :as return]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.rng :as rng]
            [manor.world :as w]))

;; Plans not yet given to anyone, per planner (decision 11).
(def max-open-plans 3)
(def kinds #{"install" "fabricate" "alter" "move" "remove"})

(defn- unloaded
  "Work `wo` no longer loaded: accepted again, its loading phase to do again."
  [wo]
  (-> wo (assoc :status :accepted) (update :phases (fn [ps] (mapv #(assoc % :done 0) ps)))))

(defn loaded?
  "Is work `wo` :loaded with its worker still holding its target? A loaded
  work whose thing has left the worker's hands by any path (death, the scene
  judge) reads as accepted again (`work-orders`), so it can't be stuck."
  [world {:keys [status worker target]}]
  (and (= :loaded status) (some? target) (= worker (:holder (items/item world target)))))

(defn- as-held
  "Work `wo` as it stands: a :loaded work whose worker no longer holds its
  thing is accepted again."
  [world wo]
  (if (and (= :loaded (:status wo)) (not (loaded? world wo))) (unloaded wo) wo))

(defn work-orders
  "Every work record, by id, each as it stands (`as-held`)."
  [world]
  (update-vals (get-in world [:state :work-orders] {}) #(as-held world %)))
(defn work-order [world id] (some->> (get-in world [:state :work-orders id]) (as-held world)))

(defn- ordered [world] (sort-by :n (vals (work-orders world))))

(defn open-plans
  "`actor`'s plans that haven't yet been given to anyone."
  [world actor]
  (filter #(and (= actor (:planner %)) (= :planned (:status %))) (ordered world)))

(defn- next-n [world] (inc (get-in world [:state :work-order-count] 0)))

;; :loaded and :away are for works done away (docs/works-away-design.md 5.2).
(def open-statuses #{:planned :offered :accepted :loaded :away :finishing})

(defn away?
  "Is work `wo` done away, at its worker's own place off the map?"
  [wo]
  (boolean (:away? wo)))

(defn days-text [n] (if (= 1 n) "a day" (str n " days")))

(declare work-place)

(defn- home-work?
  "Is work `wo` done in the home: its place (see `work-place`) a home
  location?"
  [world wo]
  (boolean (some->> (or (work-place world wo) (:place wo)) (space/home-location? world))))

(defn public?
  "Can `actor` see work `wo` without being one of its people: it's open
  (not yet done, failed or cancelled), it's in the home, and so are they.
  Open works are public so nobody plans the same work twice; settled ones
  stay with the people involved."
  [world actor wo]
  (and (contains? open-statuses (:status wo))
       (home-work? world wo)
       (some->> (space/location-of world actor) (space/home-location? world))))

(defn knows?
  "Does `actor` know of work `wo`: one of its people, or able to see it as
  an open work of the home?"
  [world actor wo]
  (boolean (and wo (or (contains? (:known-to wo) actor) (public? world actor wo)))))

(defn open-work-on
  "The open work on the thing `target`, or nil: one at a time per thing."
  [world target]
  (first (filter #(and (some? target) (= target (:target %)) (contains? open-statuses (:status %))) (ordered world))))

(defn place-alter?
  "Is work `wo` an alter with no target: work on its place itself (its
  doors, walls, floors, roof, windows)?"
  [{:keys [kind target]}]
  (and (= :alter kind) (nil? target)))

(defn open-place-alter
  "The open alter of place `place` itself, or nil: one at a time per place,
  apart from the works on the things in it."
  [world place]
  (first (filter #(and (place-alter? %) (= place (:place %)) (contains? open-statuses (:status %))) (ordered world))))

;; ---------------------------------------------------------------------------
;; The record

(defmethod w/apply-event :works/planned [world {:keys [data]}]
  (-> world
      (assoc-in [:state :work-orders (:id data)] data)
      (assoc-in [:state :work-order-count] (:n data))))

(defn- show-money
  "`n` in the setting's money, or as a plain number without one."
  [names n]
  (if-let [m (get names [:money])] (money/display m n) (str n)))

(defn- materials-text
  "The plan's money, in the setting's money: its materials and labour and
  the estimate they make, or for household work (no labour in the
  estimate) the materials alone."
  [names {:keys [estimate materials]}]
  (let [show #(show-money names %)
        labour (- estimate materials)]
    (cond (zero? estimate) "Materials: none; no labour charged (household work): it costs nothing."
          (zero? labour) (str "Materials " (show materials) "; no labour charged (household work).")
          :else (str "Materials " (if (zero? materials) "none" (show materials)) ", labour " (show labour)
                     ": estimate " (show estimate) "."))))

(defn- price-split
  "A price split into materials and labour, for the worker to see what
  they'd get: \"£9: materials £2, labour £7 to you\" (`to-whom` is \"you\"
  or the worker's name). Just the price when it has no materials, or no
  labour."
  [names price materials to-whom]
  (let [show #(show-money names %)]
    (if (or (zero? materials) (= price materials))
      (show price)
      (str (show price) ": materials " (show materials) ", labour " (show (- price materials)) " to " to-whom))))

(defn targeted-install?
  "Is work `wo` an install of an existing thing (its target), brought to
  the work's place and fitted there?"
  [{:keys [kind target]}]
  (boolean (and (= :install kind) target)))

(defn- as-now
  "Work `wo` as its thing stands now, for `where-text` in a view: the
  target's current name, and for a targeted install `:from`, where it lies
  now (if it still lies somewhere)."
  [world wo]
  (let [it (some->> (:target wo) (items/item world))
        at (when (and it (targeted-install? wo)) (items/place-of world it))]
    (cond-> wo
      it (assoc :target-name (:name it))
      at (assoc :from at))))

(defn where-text
  "Where the work is done, so a plan made in the wrong place shows it: an
  install or a fabricate in the planner's place (a targeted install
  bringing its thing from `from`, where it lies); an alter on its thing
  where it stands; a move takes the thing from there to `to`; a removal
  takes it from there. The thing is named by `:target-name`, its name when
  planned, or else as it's named now."
  [{:keys [kind place to target target-name from away-days back-at] :as wo} names]
  (let [at #(str "the " (n/place names %) " (" % ")")
        thing (str "the " (or target-name (get names [:item target] target)))
        back (if back-at (at back-at) "the house")]
    (case (if (away? wo) [kind :away] kind)
      [:alter :away] (str "Done away: " thing " loaded in " (at place) " and taken to the worker's own place for about "
                          (days-text away-days) ", then brought back done to " back ".")
      [:fabricate :away] (str "Done away: made at the worker's own place in about " (days-text away-days)
                              ", then brought to " back ".")
      :install (cond (and (targeted-install? wo) from (not= from place))
                     (str "Bringing " thing " from " (at from) ", to be fitted in " (at place) ", where it was planned.")
                     (targeted-install? wo) (str "Fitting " thing " in " (at place) ", where it was planned.")
                     :else (str "It goes in " (at place) ", where it was planned."))
      :fabricate (str "It is made in " (at place) ", where it was planned.")
      :alter (if target
               (str "On " thing ", in place in " (at place) ".")
               (str "On " (at place) " itself, where it was planned."))
      :move (str "From " (at place) " to " (at to) ".")
      :remove (str "From " (at place) ".")
      nil)))

(defn duration
  "\"half an hour\", \"an hour\", \"an hour and a half\", \"2 hours\", or minutes."
  [minutes]
  (cond (= 30 minutes) "half an hour"
        (= 60 minutes) "an hour"
        (= 90 minutes) "an hour and a half"
        (zero? (mod minutes 60)) (str (quot minutes 60) " hours")
        :else (str minutes " minutes")))

(defn- item-text
  "What a plan's `item` is: what an install or fabricate makes, or what an
  alter's thing will be (its desc; it keeps its name)."
  [kind {:keys [name desc]}]
  (if (= :alter kind)
    (str "As it will be: " desc " ")
    (str "It makes: " name ", " desc " ")))

(defn- aspect-list
  "Aspects as \"key: value; key: value\"."
  [aspects]
  (str/join "; " (map (fn [[k v]] (str (name k) ": " v)) aspects)))

(defn- plan-text
  "What a plan says: the work and where, who should do it, its stages,
  what it makes or what becomes of the thing, and its money."
  [{:keys [id summary who phases item fate kind place-aspects place-desc place-detail] :as data} names]
  (str "Work plan " id ": " summary " " (where-text data names) " Who should do it: " who
       " " (count phases) (if (= 1 (count phases)) " stage, " " stages, ")
       (str/join "; " (map #(str (duration (:minutes %)) ": \"" (:doing %) "\"") phases)) ". "
       (when item (item-text kind item))
       (when place-aspects (str "As the place will be: " (aspect-list place-aspects) ". "))
       (when place-desc (str "Its description will read: " place-desc " "))
       (when place-detail (str "Its detail will read: " place-detail " "))
       (when fate (str "The old thing: " fate ". "))
       (materials-text names data)))

(defn trade-hint
  "How to find the tradesperson a plan wants, or nil for household work. A
  hint only: the plan may still be given to anyone."
  [{:keys [id trade]}]
  (when trade
    (str " It wants a " trade ": to find one, ask someone who might know to recommend with wanted \"" trade
         "\", then send-for them with the contact's id and an about naming " id
         ", and give them the plan with order-work when they come.")))

(defn describe-plan
  "A plan as its knowers read it."
  [{:keys [id] :as data} names]
  (str (plan-text data names)
       (trade-hint data)
       " Use order-work with id \"" id "\" to give it to someone to carry out; it is offered at the estimate"
       " unless you give price, so if you've agreed another price with them, give that."
       (when (or (#{:install :fabricate} (:kind data)) (place-alter? data))
         (str " If this isn't where it should go, cancel-work it and plan it again in the right place."))))

(defmethod n/describe :works/planned [{:keys [data]} names]
  (describe-plan data names))

;; ---------------------------------------------------------------------------
;; plan-work

(defn bound-against?
  "Does a mechanic's hold on `it` (items/identity-bound?) keep it from a
  work of `kind`? A written character or goods waiting at a shop, always.
  Goods sent up by a shop (:order-id) only from a removal: an install,
  alter or move keeps the id, so the order book still finds them."
  [kind it]
  (and (items/identity-bound? it)
       (or (= "remove" kind) (some #(contains? it %) [:contact-id :waiting]))))

(defn stock-reason
  "Why the thing `it` can't be taken away yet, or nil: it still has a
  `stock` aspect, untracked things that would vanish with it (S2 of
  docs/containers-as-stores-design.md). Its tracked contents are left
  behind and don't block."
  [it]
  (when-let [stock (get-in it [:aspects :stock])]
    (str "the " (:name it) " (" (:id it) ") still holds " stock "; empty it first, for instance by spending time "
         "taking out what it holds or putting it in another container here, so that its stock is cleared")))

(defn target-reason
  "Why `target` can't be the target of a work of `kind` by `actor`, or nil.
  A targeted install's thing may lie anywhere in the home (it's brought to
  the planner's place); any other work's must lie here."
  [world actor kind target]
  (let [it (items/item world target)
        here (space/location-of world actor)
        install? (= "install" kind)]
    (cond (nil? it) (str "there is no thing " target "; give the id of a thing " (if install? "in the home" "here"))
          (:holder (items/outermost world it)) (str "someone is carrying the " (:name it) "; set it down first, or move it yourself")
          (and install? (not (space/home-location? world (items/place-of world it))))
          (str "the " (:name it) ": not in the home; only a thing in the home can be brought and fitted")
          (and (not install?) (not= here (items/place-of world it)))
          (str "the " (:name it) ": not here; plan a work where the thing is")
          (:in it) (str "the " (:name it) ": inside something; plan the work on what holds it")
          (bound-against? kind it) (str "the " (:name it) " can't be worked on now")
          (= "remove" kind) (stock-reason it))))

(defn open-work-reason
  "Why no new work may be planned on the thing of open work `wo`: it names
  the work, what it does and who has it, so the planner can use it."
  [world {:keys [id status worker planner target]}]
  (let [who #(n/who (n/names world) %)
        it-name (:name (items/item world target))]
    (str "work " id " is already open for the " it-name " (" (name status)
         (if worker (str ", " (who worker) " to do it") (str ", planned by " (who planner)))
         "); see it under works in your view"
         (when (= :planned status) (str ", and give it to someone, or yourself, with order-work id \"" id "\"")))))

(defn- open-place-alter-reason
  "Why no new alter of the place may be planned while open work `wo` alters it."
  [world {:keys [id status worker planner place]}]
  (let [who #(n/who (n/names world) %)]
    (str "work " id " is already open on the " (:name (space/location world place) place) " itself (" (name status)
         (if worker (str ", " (who worker) " to do it") (str ", planned by " (who planner)))
         "); see it under works in your view, and put everything for the place into one work"
         (when (= :planned status) (str ", or give it to someone, or yourself, with order-work id \"" id "\"")))))

(defn plan-reason
  "Why `actor` can't plan this work, or nil. An alter with no target
  works on the place itself: one open at a time per place."
  [world actor {:keys [kind target to request]}]
  (let [here (space/location-of world actor)]
    (cond (nil? here) "you must be somewhere to plan a work there"
          (not (kinds kind)) "kind must be install, fabricate, alter, move or remove"
          (str/blank? request) "say in request what you want done, in your words"
          (and (= "fabricate" kind) target) "a fabricate makes something new: it takes no target"
          (and (#{"move" "remove"} kind) (nil? target)) (str "a " kind " needs target, the id of a thing here")
          (and (= "move" kind) (nil? to)) "a move needs to, a place in the home to move it to"
          (and (not= "move" kind) to) "only a move takes to"
          (and to (not (space/home-location? world to))) (str to " is not a place in the home; to must be one")
          (and to (= to here)) "it is here already; to must be another place"
          (and target (target-reason world actor kind target)) (target-reason world actor kind target)
          (and target (open-work-on world target)) (open-work-reason world (open-work-on world target))
          (and (= "alter" kind) (nil? target) (open-place-alter world here))
          (open-place-alter-reason world (open-place-alter world here))
          (>= (count (open-plans world actor)) max-open-plans)
          (str "you have " max-open-plans " plans not yet given to anyone; give them out or let them go first"))))

(defn planned
  "The event for a checked plan: the record, visible to the planner only.
  A target's `:target-name` is its name when planned, and a targeted
  install records `:from`, where its thing lies then."
  [world actor {:keys [kind request target to]} plan]
  (let [n (next-n world)]
    {:type :works/planned :visible-to #{actor}
     :data (cond-> (merge {:id (str "work-" n) :n n :planner actor :kind (keyword kind)
                           :place (space/location-of world actor) :target target :to to
                           :request request :item nil :fate nil
                           :known-to #{actor} :status :planned}
                          (when target {:target-name (:name (items/item world target))})
                          (update plan :phases (fn [ps] (mapv #(assoc % :done 0) ps))))
             (and (= "alter" kind) (nil? target))
             (assoc :place-aspects-before (or (:aspects (space/location world (space/location-of world actor))) {}))
             (and (= "install" kind) target)
             (assoc :from (some->> (items/item world target) (items/place-of world)))
             (:away? plan) (assoc :back-at (get-in world [:state :meeting-place])))}))

(defn- plan-events
  "On the world after the query: the plan, if it's still allowed."
  [world actor args result]
  (when (and (:plan result) (nil? (plan-reason world actor args)))
    [(planned world actor args (:plan result))]))

(defn- plan-reply [world _ _ {:keys [refused events]}]
  (cond (seq events) (n/describe (first events) (n/names world))
        refused (str "No plan was made: " refused)
        :else "No plan was made: the work can't be planned now."))

(def plan-action
  {:name :plan-work
   :doc (prompts/doc "docs/works/plan-work.md" {:max-open-plans max-open-plans})
   :roles :all
   :kind :query
   :args [:map
          [:kind [:enum "install" "fabricate" "alter" "move" "remove"]]
          [:request [:string {:min 1 :max judge/max-request}]]
          [:target {:optional true} :string]
          [:to {:optional true} :string]]
   :valid? plan-reason
   :adjudicate :works/plan
   :on-result plan-events
   :reply plan-reply})

;; ---------------------------------------------------------------------------
;; Offering: order-work, accept-work, decline-work, cancel-work

(defn- show-money-in [world n] (show-money (n/names world) n))

(defn- known-reason
  "Why `actor` can't name work `id`, or nil. A plan they don't know of is
  as unknown as one that doesn't exist."
  [world actor id]
  (when-not (knows? world actor (work-order world id))
    (str "you know of no work " id "; use the id of a plan under works in your view")))

(defn- status-reason
  "Why work `id` isn't open to `wanted` status, or nil."
  [world id wanted what]
  (let [{:keys [status worker]} (work-order world id)]
    (when (not= wanted status)
      (str "work " id " is " (name status)
           (when (and worker (#{:offered :accepted} status)) (str " to " (n/who (n/names world) worker)))
           "; only a " (name wanted) " work can be " what))))

(defn- worker-reason
  "Why `worker` can't be offered work by `actor`, or nil: they must be a
  living participant here, or the actor. Never their fitness (decision 5)."
  [world actor worker]
  (when-not (or (= worker actor)
                (and (w/active? world worker) (not= :gm (:role (w/agent world worker)))
                     (space/together? world actor worker)))
    (str "no one with id " worker " is here with you; offer work to someone present, or to yourself")))

(defn price-of
  "A price as a tool takes it, money text in the setting's money (\"£15 10s\"),
  in the smallest unit; nil if it isn't money."
  [world price]
  (money/parse (money/spec world) price))

(defn- price-reason
  "Why `price` (money text) won't do for work `id`, or nil: money as people
  write it, at least the work's materials, at most the bound on estimates."
  [world id price]
  (let [spec (money/spec world)
        {:keys [materials]} (work-order world id)
        most (judge/max-estimate world)]
    (if-let [n (price-of world price)]
      (cond (< n materials) (str "the price must cover the materials, " (show-money-in world materials))
            (> n most) (str "the price is at most " (show-money-in world most)))
      (str "price: " (money/parse-reason spec price)))))

(defn- self-order? [actor worker] (= actor worker))

(defn- account-reason
  "Why `account` can't pay `n` for a work, or nil; nothing to pay needs no
  account. The orderer (`payer?`) hears the balance, as `buy` says it;
  the worker hears only that it can't be covered, never the balance."
  [world actor payer? account n]
  (when (pos? n)
    (if payer?
      (some->> (money/spend-reason world actor (if (= account actor) "own" "household") n)
               (str "it costs " (show-money-in world n) "; "))
      (when (> n (get-in world [:state :accounts account] 0))
        (str (if (= "household" account) "the household account" (str (n/who (n/names world) account) "'s purse"))
             " can't cover " (show-money-in world n))))))

(defn- away-worker-reason
  "Why `worker` can't be given work `id`, done away, or nil: only someone
  from elsewhere, who can `take-leave` with a return time, can do it."
  [world id worker]
  (when (and (away? (work-order world id)) (not (visits/from-elsewhere? world worker)))
    (str "work " id " is done away, at the worker's own place; give it to someone who comes from elsewhere")))

(defn- self-price-reason
  "Why a work ordered to oneself takes no `price`: it pays only the
  materials, so a price would be silently ignored."
  [world id]
  (str "ordering a work to yourself pays only its materials (" (show-money-in world (:materials (work-order world id)))
       "); leave price out, or have the one who wants it done order it to you at your price"))

(defn order-reason
  "Why `actor` can't order work `id` to `worker`, or nil. Ordering to
  oneself pays the materials at once, so the account must cover them, and
  takes no price."
  [world actor {:keys [id worker price from]}]
  (or (known-reason world actor id)
      (status-reason world id :planned "ordered")
      (worker-reason world actor worker)
      (when (and price (self-order? actor worker)) (self-price-reason world id))
      (when price (price-reason world id price))
      (away-worker-reason world id worker)
      (when (self-order? actor worker)
        (account-reason world actor true (money/account actor from) (:materials (work-order world id))))
      (when (and (= "own" from) (nil? (get-in world [:state :accounts actor])))
        "you have no personal account; use from \"household\" instead")))

(defn- payment
  "What accepting work `wo` pays: the price from its account, the labour
  (price less materials) to the worker's purse. Someone working for
  themselves pays only the materials, and no labour moves."
  [{:keys [orderer worker price materials account]}]
  (if (= orderer worker)
    {:account account :paid materials :labour 0}
    {:account account :paid price :labour (- price materials)}))

(defn offered
  "The event for a checked order: offered to `worker`, seen by both; or, to
  oneself, taken on and paid for at once (the materials only)."
  [world actor {:keys [id worker price from]}]
  (let [{:keys [estimate materials]} (work-order world id)
        self? (self-order? actor worker)
        data {:id id :orderer actor :worker worker :account (money/account actor from)
              :price (if self? materials (or (price-of world price) estimate)) :priced-by actor}]
    (if self?
      {:type :works/accepted :visible-to #{actor}
       :data (merge data (payment (assoc data :materials materials)))}
      {:type :works/offered :visible-to #{actor worker} :data data})))

(defn answerer
  "Who is to answer offered work `wo`: whoever didn't set its current price."
  [{:keys [orderer worker priced-by]}]
  (if (= priced-by worker) orderer worker))

(defn- offer-of
  "Work `id` as offered to `actor`, or nil."
  [world actor id]
  (let [wo (work-order world id)]
    (when (and (= :offered (:status wo)) (= actor (:worker wo))) wo)))

(defn answer-reason
  "Why `actor` can't decline the offer of work `id`, or nil: only its worker can."
  [world actor {:keys [id]}]
  (or (known-reason world actor id)
      (when-not (offer-of world actor id)
        (str "work " id " isn't offered to you; only the person it's offered to can decline it"))))

(defn- other-party [{:keys [orderer worker]} actor] (if (= actor orderer) worker orderer))

(defn- together-reason
  "Why `actor` and the other side of offered work `wo` can't settle it now, or nil."
  [world actor wo]
  (let [other (other-party wo actor)]
    (when-not (and (w/active? world other) (space/together? world actor other))
      (str (n/who (n/names world) other) " (" other ") must be here with you to settle work " (:id wo)
           (when (= actor (:worker wo)) "; go to them, or decline-work")))))

(defn- party-reason
  "Why `actor` isn't a side of offered work `id`, or nil."
  [world actor id what]
  (let [{:keys [orderer worker status] :as wo} (work-order world id)]
    (or (known-reason world actor id)
        (when-not (= :offered status) (str "work " id " isn't on offer; only an offered work can be settled"))
        (when-not (some #{actor} [orderer worker])
          (str "work " id " is between " (n/who (n/names world) orderer) " and " (n/who (n/names world) worker)
               "; only they can " what " it"))
        (together-reason world actor wo))))

(defn accept-reason
  "Why `actor` can't accept work `id`, or nil: they must be the side that
  didn't set the current price, with the other side, and its account must
  cover the price."
  [world actor {:keys [id] :as args}]
  (let [wo (work-order world id)]
    (or (party-reason world actor id "accept")
        (when-not (= actor (answerer wo))
          (str "you set the price of work " id "; " (n/who (n/names world) (other-party wo actor))
               " is to answer it with accept-work or revise-work"))
        (let [{:keys [account paid]} (payment wo)]
          (account-reason world actor (= actor (:orderer wo)) account paid)))))

(defn revise-reason
  "Why `actor` can't revise the price of work `id` to `price`, or nil: they
  must be its orderer or worker, with the other, while it's offered; the
  price at least the materials and at most the bound."
  [world actor {:keys [id price]}]
  (or (party-reason world actor id "revise")
      (price-reason world id price)))

(defn- revised [world actor {:keys [id price]}]
  (let [wo (work-order world id)]
    [{:type :works/revised :visible-to #{(:orderer wo) (:worker wo)}
      :data {:id id :price (price-of world price) :priced-by actor :orderer (:orderer wo) :worker (:worker wo)}}]))

(defn- accepted [world _ {:keys [id]}]
  (let [wo (work-order world id)]
    [{:type :works/accepted :visible-to #{(:orderer wo) (:worker wo)}
      :data (merge (select-keys wo [:id :orderer :worker :price :priced-by :account]) (payment wo))}]))

(defn- declined [world _ {:keys [id]}]
  (let [wo (work-order world id)]
    [{:type :works/declined :visible-to #{(:orderer wo) (:worker wo)}
      :data (select-keys wo [:id :orderer :worker])}]))

(defn cancel-reason
  "Why `actor` can't cancel work `id`, or nil: only its planner, and only
  before it's accepted. Plans are open to everyone in the home, so whoever
  offers someone else's plan can't cancel it; the worker can decline it."
  [world actor {:keys [id]}]
  (let [{:keys [planner status]} (work-order world id)]
    (or (known-reason world actor id)
        (when-not (= actor planner) "only the person who planned a work can cancel it")
        (when-not (#{:planned :offered} status)
          (str "work " id " is " (name status) "; only a work not yet accepted can be cancelled")))))

(defn- cancelled [world actor {:keys [id]}]
  [{:type :works/cancelled :visible-to (:known-to (work-order world id)) :data {:id id :by actor}}])

(def ^:private terms [:orderer :worker :price :priced-by :account])

(defn- given
  "Work `id` with the terms in `data`, at `status`, known to the worker."
  [world data status]
  (update-in world [:state :work-orders (:id data)]
             #(-> (merge % (select-keys data terms)) (assoc :status status) (update :known-to into (remove nil? [(:orderer data) (:worker data)])))))

(defmethod w/apply-event :works/offered [world {:keys [data]}] (given world data :offered))

(defn- pay
  "The payment of an acceptance: `paid` from the account, `labour` to the
  worker's purse (opened if they have none)."
  [world {:keys [account paid labour worker]}]
  (cond-> world
    (pos? (or paid 0)) (update-in [:state :accounts account] (fnil - 0) paid)
    (pos? (or labour 0)) (update-in [:state :accounts worker] (fnil + 0) labour)))

(defmethod w/apply-event :works/accepted [world {:keys [data]}]
  (-> world (given data :accepted) (pay data) (purchases/work-accepted data)))

(defmethod w/apply-event :works/revised [world {:keys [data]}]
  (update-in world [:state :work-orders (:id data)] merge (select-keys data [:price :priced-by])))

(defmethod w/apply-event :works/declined [world {:keys [data]}]
  (update-in world [:state :work-orders (:id data)]
             #(-> (apply dissoc % terms) (assoc :status :planned))))

(defmethod w/apply-event :works/cancelled [world {:keys [data]}]
  (assoc-in world [:state :work-orders (:id data) :status] :cancelled))

(defn- paid-by
  "Who pays, as the narration says it."
  [names account]
  (if (= "household" account) "the household account" (str (n/who names account) "'s own purse")))

(defmethod n/describe :works/offered [{:keys [data]} names]
  (let [{:keys [id orderer worker price account]} data]
    (str (n/who names orderer) " offers " (n/who names worker) " work " id " at a price of "
         (price-split names price (or (get-in data [:plan :materials]) 0) (n/who names worker)) ", paid from " (paid-by names account) ". "
         (plan-text (assoc (:plan data) :id id) names)
         " " (n/who names worker) " answers with accept-work, revise-work (another price) or decline-work with id \"" id "\"; "
         "the two must be together to settle it, and " (n/who names orderer) " may cancel-work before it is accepted.")))

(defmethod n/describe :works/revised [{:keys [data]} names]
  (let [{:keys [id price priced-by orderer worker]} data
        other (if (= priced-by worker) orderer worker)]
    (str (n/who names priced-by) " asks a price of " (show-money names price) " for work " id ". "
         (n/who names other) " is to answer with accept-work, or revise-work with another price"
         (when (= other worker) ", or decline-work") ".")))

(defmethod n/describe :works/accepted [{:keys [data]} names]
  (let [{:keys [id orderer worker price summary account paid labour]} data]
    (if (= orderer worker)
      (str (n/who names worker) " takes on work " id " themselves: " summary
           (when (pos? (or paid 0))
             (str " " (payments/paid-line names {:amount paid :account account :for (str "for the materials of work " id ", which are there")
                                                 :owed " for this work"})))
           " It is theirs to carry out.")
      (str "Work " id " is agreed between " (n/who names orderer) " and " (n/who names worker) " at a price of "
           (show-money names price) ": " summary
           (when (pos? (or paid 0))
             (str " " (payments/paid-line names {:amount paid :account account
                                                 :for (str "for work " id
                                                           (when (pos? (or labour 0)) (str ", " (show-money names labour) " of it to " (n/who names worker) " for the labour"))
                                                           "; the materials are there")
                                                 :owed " for this work"})))
           " It is now " (n/who names worker) "'s to carry out."))))

(defmethod n/describe :works/declined [{:keys [data]} names]
  (let [{:keys [id orderer worker]} data]
    (str (n/who names worker) " declines work " id ". It is a plan again; " (n/who names orderer)
         " may offer it to someone else with order-work.")))

(defmethod n/describe :works/cancelled [{:keys [data]} names]
  (str (n/who names (:by data)) " cancels work " (:id data) "; it will not be done."))

(defn- with-plan
  "Event `ev` with the work's plan in its data, so its narration can show
  it and a summary: what the worker learns."
  [world ev]
  (let [wo (work-order world (get-in ev [:data :id]))]
    (update ev :data assoc :summary (:summary wo)
            :plan (select-keys (as-now world wo) [:summary :who :phases :item :place-aspects :fate :estimate :materials :kind :place :to :target :target-name :from]))))

(declare place-name)

(def calendar-owner
  "How works own their calendar entries (see manor.mechanics.calendar): ids
  starting works- are theirs, one per accepted work, for its worker."
  {:id-prefix "works-" :hint "it is kept by the work until it's done"})

(defn- entry-id [id] (str "works-" id))

(defn- clip [s] (if (<= (count s) 600) s (str (subs s 0 599) "…")))

(defn- calendar-entry
  "`worker`'s calendar entry for work `id` they have just accepted, dated
  today (all day), saying what to carry out and where; nil without a
  calendar."
  [world id worker]
  (let [{:keys [summary] :as wo} (work-order world id)
        place (work-place world wo)]
    (when (:calendar world)
      (calendar/managed-command-events
       world :add {:id (entry-id id) :date (str (.toLocalDate (calendar/now world))) :visible-to #{worker}
                   :description (clip (if (away? wo)
                                        (str "Work " id ", done away (about " (days-text (:away-days wo)) "): " summary)
                                        (str "Do work " id ": " summary
                                             (when place (str " (in the " (place-name world place) ")")))))}
       :works))))

(defn- entry-removed
  "The events that cancel work `id`'s calendar entry, if it has one still standing."
  [world id]
  (let [entry (get-in world [:calendar :entries (entry-id id)])]
    (when (and entry (not= :cancelled (get-in entry [:lifecycle :status])))
      (calendar/managed-command-events world :cancel {:id (entry-id id)} :works))))

(defn- with-entry
  "`events`, and the worker's calendar entry if they accept a work."
  [world events]
  (into (vec events)
        (mapcat #(when (= :works/accepted (:type %)) (calendar-entry world (get-in % [:data :id]) (get-in % [:data :worker]))))
        events))

(defn- money-doc
  "A tool's description from the template at `path`, with {{money-example}}:
  a price in the setting's money as people write it."
  [path]
  (fn [world] (prompts/render world path {:money-example (money/example (money/spec world))})))

(def order-action
  {:name :order-work
   :doc (money-doc "docs/works/order-work.md")
   :roles :all
   :kind :free
   :available? (fn [world actor] (boolean (some #(and (= :planned (:status %)) (knows? world actor %))
                                                (vals (work-orders world)))))
   :args [:map [:id :string] [:worker :string] [:price {:optional true} :string]
          [:from {:optional true} [:enum "household" "own"]]]
   :valid? order-reason
   :effect (fn [world actor args] (with-entry world [(with-plan world (offered world actor args))]))
   :reply (fn [world actor {:keys [id worker]}]
            (let [{:keys [price]} (work-order world id)]
              (if (= actor worker)
                (str "You have taken on work " id " yourself"
                     (when (pos? price) (str ", its materials paid (" (show-money-in world price) ")"))
                     ": it is yours to carry out.")
                (str "You have offered work " id " to " (n/who (n/names world) worker) " at "
                     (price-split (n/names world) price (:materials (work-order world id)) (n/who (n/names world) worker))
                     ". Stay with them until they answer with accept-work, revise-work or decline-work: you must be together to settle it."))))})

(defn- offered-to? [world actor]
  (boolean (some #(and (= :offered (:status %)) (= actor (:worker %))) (vals (work-orders world)))))

(defn- to-answer? [world actor]
  (boolean (some #(and (= :offered (:status %)) (= actor (answerer %))) (vals (work-orders world)))))

(defn- haggling? [world actor]
  (boolean (some #(and (= :offered (:status %)) (some #{actor} [(:orderer %) (:worker %)])) (vals (work-orders world)))))

(def accept-action
  {:name :accept-work
   :doc (prompts/doc "docs/works/accept-work.md")
   :roles :all
   :kind :free
   :available? to-answer?
   :args [:map [:id :string]]
   :valid? accept-reason
   :effect (fn [world actor args] (with-entry world (mapv #(with-plan world %) (accepted world actor args))))
   :reply (fn [world actor {:keys [id]}]
            (let [{:keys [worker price]} (work-order world id)]
              (str "You have accepted work " id " at " (show-money-in world price) ": "
                   (if (= actor worker) "it is yours to carry out." (str "it is " (n/who (n/names world) worker) "'s to carry out.")))))})

(def revise-action
  {:name :revise-work
   :doc (money-doc "docs/works/revise-work.md")
   :roles :all
   :kind :free
   :available? haggling?
   :args [:map [:id :string] [:price :string]]
   :valid? revise-reason
   :effect revised
   :reply (fn [world actor {:keys [id price]}]
            (str "You have asked " (show-money-in world (price-of world price)) " for work " id "; "
                 (n/who (n/names world) (other-party (work-order world id) actor)) " is to answer."))})

(def decline-action
  {:name :decline-work
   :doc (prompts/doc "docs/works/decline-work.md")
   :roles :all
   :kind :free
   :available? offered-to?
   :args [:map [:id :string]]
   :valid? answer-reason
   :effect declined
   :reply (fn [_ _ {:keys [id]}] (str "You have declined work " id "."))})

(def cancel-action
  {:name :cancel-work
   :doc (prompts/doc "docs/works/cancel-work.md")
   :roles :all
   :kind :free
   :available? (fn [world actor] (boolean (some #(and (#{:planned :offered} (:status %)) (= actor (:planner %)))
                                                (vals (work-orders world)))))
   :args [:map [:id :string]]
   :valid? cancel-reason
   :effect cancelled
   :reply (fn [_ _ {:keys [id]}] (str "You have cancelled work " id "."))})

(defn speaking-actions
  "Tools for a line in a conversation: planning works (up to
  `max-open-plans` on one line, so a bundle can be priced as it's
  bargained over), ordering a work to someone in it (or oneself), and
  answering an offer made by someone in it. A line's tools are fixed when
  it starts, so `order-work` is offered on every line, not only once a plan
  exists: a plan made earlier on the line can be ordered there."
  [_world _speaker {:keys [members]}]
  [(assoc plan-action :per-turn max-open-plans)
   (-> order-action
       (dissoc :available?)
       (update :valid?
               (fn [valid?]
                 (fn [world actor args]
                   (or (when-not (some #{(:worker args)} members) "order work on your line only to someone in this conversation, or yourself")
                       (valid? world actor args))))))
   revise-action
   accept-action
   decline-action])

;; ---------------------------------------------------------------------------
;; do-work: a phase as an ordinary timed item job

(defn current-phase
  "The index of work `wo`'s first phase not yet complete, or nil."
  [wo]
  (first (keep-indexed (fn [i {:keys [minutes done]}] (when (< done minutes) i)) (:phases wo))))

(defn- remaining [phase] (- (:minutes phase) (:done phase)))

(defn work-place
  "Where work `wo` is done: an install (with a target or without), a
  fabricate or an alter of the place itself at its place, where it was
  planned; an alter, move or removal of a thing where its target lies now
  (nil if it's carried or gone)."
  [world {:keys [kind place target] :as wo}]
  (if (or (#{:install :fabricate} kind) (place-alter? wo))
    place
    (some->> (items/item world target) (items/place-of world))))

(defn job-for
  "The item job carrying out work `id`, or nil."
  [world id]
  (first (filter #(= id (get-in % [:work-order :id])) (items/jobs world))))

(defn- place-name [world place] (:name (space/location world place)))

(defn- work-target-reason
  "Why the thing of work `wo` can't be worked on now, or nil: it must still
  exist and not be carried. A targeted install brings its thing from
  wherever it lies in the home as part of the job, so the worker needn't
  be with it, nor a way open to it (docs/works-away-design.md 4); a rule
  that they must belongs here, the one place it would be checked."
  [world {:keys [id target kind]}]
  (let [it (items/item world target)]
    (cond (nil? it) (str "the thing work " id " was for is no longer there")
          (:holder (items/outermost world it))
          (str "someone is carrying the " (:name it) ", which must be set down to be worked on")
          (= :remove kind) (stock-reason it))))

(declare away-next)

(defn do-work-reason
  "Why `actor` can't carry out work `id` now, or nil: they must be its
  worker, it accepted, they at the work's place, its target still there
  and not carried, and nobody already at it. A fabricate done away has
  nothing to do here, and a loaded work waits for its worker's leaving:
  the reason says the next step (`away-next`)."
  [world actor {:keys [id]}]
  (let [{:keys [worker status target kind] :as wo} (work-order world id)
        place (when wo (work-place world wo))]
    (or (known-reason world actor id)
        (when (nil? (:clock world)) "there is no game time to work in")
        (when (not= actor worker) (str "work " id " isn't yours to carry out"))
        (when (and (away? wo) (or (= :loaded status) (and (= :accepted status) (= :fabricate kind))))
          (str "work " id " is done away, not here: " (away-next world wo)))
        (when (not= :accepted status) (str "work " id " is " (name status) "; only an accepted work can be carried out"))
        (when target (work-target-reason world wo))
        (when (not= place (space/location-of world actor))
          (str "work " id " is done in the " (place-name world place) " (" place "); go there first"))
        (when-let [job (job-for world id)]
          (str "work " id " is already being carried out (" (:id job) "); it ends as the next round starts, "
               "then use do-work again to go on")))))

(defn do-work-events
  "The job for the current phase (seen by the GM), with a :work-order
  reference {:id :phase}, its :doing the phase's text and its length the
  phase's minutes not yet worked, and the occupation that carries the job
  id (seen by everyone here). The target is the job's item; an install, a
  fabricate or an alter with no target works on the place itself (a targeted install's thing comes
  from elsewhere, and the work section names it). Job ids come from the
  world's event count, as for spend-time."
  [world actor {:keys [id]}]
  (let [{:keys [kind target phases] :as wo} (work-order world id)
        i (current-phase wo)
        {:keys [doing] :as phase} (nth phases i)
        place (space/location-of world actor)
        job-id (str "job-" (inc (:seq world)))
        due (+ (:round world) (clock/rounds-for (:clock world) (remaining phase)))]
    [{:type :item/work-begun :visible-to :gm
      :data {:id job-id :actor actor :items [(if (or (#{:install :fabricate} kind) (place-alter? wo)) place target)] :doing doing
             :place place :started (:round world) :due due :work-order {:id id :phase i}}}
     (assoc-in (b/occupy world actor doing due) [:data :job] job-id)]))

(defn- yours-to-do-work? [world actor]
  (boolean (some #(and (= :accepted (:status %)) (= actor (:worker %))) (vals (work-orders world)))))

(def do-work-action
  {:name :do-work
   :doc (prompts/doc "docs/works/do-work.md")
   :roles :all
   :kind :final
   :available? yours-to-do-work?
   :args [:map [:id :string]]
   :valid? do-work-reason
   :effect do-work-events})

;; Ending a phase's job: progress, or the phase done.

(defmethod w/apply-event :works/progressed [world {:keys [data]}]
  (assoc-in world [:state :work-orders (:id data) :phases (:phase data) :done] (:done data)))

(defmethod w/apply-event :works/phase-done [world {:keys [data]}]
  (update-in world [:state :work-orders (:id data)]
             #(-> % (assoc-in [:phases (:phase data) :done] (get-in % [:phases (:phase data) :minutes]))
                  (assoc :status :finishing))))

(defmethod n/describe :works/progressed [{:keys [data]} _]
  (let [{:keys [id done minutes]} data]
    (str "Work " id ": " done " of " minutes " minutes done. Use do-work with id \"" id "\" to go on with it.")))

(defmethod n/describe :works/phase-done [{:keys [data]} _]
  (str "Work " (:id data) ": the work is carried out; what came of it remains to be seen."))

;; ---------------------------------------------------------------------------
;; The scene judge's brief for a work's job

(defn- worker-fitness
  "What the worker is, for weighing them against the work: their contact's
  line if they're known as a contact, else their position's title."
  [world worker]
  (let [contact (first (filter #(= worker (:agent-id %)) (vals (get-in world [:state :contacts]))))
        title (get-in world [:state :positions (:role (w/agent world worker)) :title])]
    (cond contact (str "a " (:line contact) " (by trade)")
          title title
          :else "no particular position or trade")))

(defn- aspects-text
  "Aspects as \" (key: value; ...)\", or nothing without any."
  [aspects]
  (when (seq aspects)
    (str " (" (str/join "; " (map (fn [[k v]] (str (name k) ": " v)) aspects)) ")")))

(defn loading?
  "Is work `wo` an alter done away, whose one phase here is only loading its thing?"
  [wo]
  (and (away? wo) (= :alter (:kind wo))))

(defn work-section
  "The scene judge's \"## The work\" section for `job`, a phase of work `wo`."
  [world job wo]
  (let [{:keys [kind summary who phases item target to place-aspects place-desc place-detail]} wo
        phase (get-in job [:work-order :phase])
        it (some->> target (items/item world))
        from (when (and it (targeted-install? wo)) (items/place-of world it))]
    (str "## The work\n\n"
         "- Kind: " (name kind) "\n"
         "- Plan: " summary "\n"
         "- Who should do it: " who "\n"
         "- This phase: " (get-in phases [phase :doing]) " (phase " (inc phase) " of " (count phases) ")\n"
         (when item (str (if (= :alter kind)
                           (str "- As it will be: " (:name it target) ": ")
                           (str "- Planned thing: " (:name item) ": "))
                         (:desc item) (aspects-text (:aspects item)) "\n"))
         (when target (str (if (targeted-install? wo) "- Fitted here: " "- Worked on: ") (:name it target) " (" target ")"
                           (when it (str ": " (:desc it) (aspects-text (:aspects it))))
                           (when (and from (not= from (:place job))) (str "; brought from the " (place-name world from)))
                           "\n"))
         (when (place-alter? wo)
           (let [loc (space/location world (:place job))]
             (str "- Worked on: the place itself, the " (:name loc) " (" (:place job) ")" (aspects-text (:aspects loc)) "\n"
                  "- As the place will be: its aspects " (aspect-list place-aspects) "\n"
                  (when place-desc (str "- Its desc will read: " place-desc "\n"))
                  (when place-detail (str "- Its detail will read: " place-detail "\n")))))
         (when to (str "- To: " (place-name world to) " (" to ")\n"))
         (when (loading? wo)
           (str "- Done away: the work itself is done at the worker's own place, about " (days-text (:away-days wo))
                ", and judged when they bring it back. This job is only loading the " (:name it target)
                " to take away: `as-planned` or `flawed` means it is loaded (flawed may damage it, through `changes`), "
                "`failed` that it is not loaded and stays where it is.\n"))
         "- The worker is: " (worker-fitness world (:worker wo)))))

(defn work-brief
  "The scenario's :items :work-brief: for a work's job, the scene judge's
  instructions on works and the work's section."
  [world job]
  (when-let [wo (work-order world (get-in job [:work-order :id]))]
    {:instructions (prompts/render world "judges/scene-work.md" {})
     :section (work-section world job wo)}))

;; ---------------------------------------------------------------------------
;; The outcome (decision 6): the scene judge's `work` entry applied

(defn- outcome-audience
  "Who sees a work's outcome: everyone at the job's place, the worker, the
  planner and the orderer."
  [world {:keys [place]} wo]
  (into (space/present world place) (remove nil? [(:worker wo) (:planner wo) (:orderer wo)])))

(defn- judged-place-aspects
  "The place's aspects as an alter of the place leaves them: the judge's
  `place-aspects` for a flawed work if it gave them, else the planned ones."
  [wo {:keys [outcome place-aspects]}]
  (if (and (= :flawed outcome) place-aspects) place-aspects (:place-aspects wo)))

(defn- makes-new?
  "Does work `wo` make a new thing: an untargeted install or a fabricate?"
  [{:keys [kind] :as wo}]
  (or (= :fabricate kind) (and (= :install kind) (not (targeted-install? wo)))))

(defn- judged-place-text
  "The place's new desc and detail as an alter of the place leaves them,
  each the judge's for a flawed work if it gave one, else the planned one;
  only those that change (`:place-desc`, `:place-detail`)."
  [wo {:keys [outcome] :as work}]
  (let [flawed (when (= :flawed outcome) (select-keys work [:place-desc :place-detail]))]
    (merge (select-keys wo [:place-desc :place-detail]) flawed)))

(defn- judged-item
  "The thing as the work leaves it: the judge's `item` for a flawed work if
  it gave one, else the planned one (nil for a targeted install, which
  plans none); its desc and aspects, and for a new thing its name (a
  flawed new thing with no name keeps the planned one). An alter's has no
  name: the thing keeps its own."
  [wo {:keys [outcome item]}]
  (let [planned (:item wo)
        judged (if (and (= :flawed outcome) item) item planned)
        named (when (makes-new? wo) {:name (or (:name judged) (:name planned))})]
    (merge (select-keys judged [:desc :aspects]) named)))

(defn- installed-item
  "The new fixed thing an untargeted install or a fabricate leaves at
  `place` (`judged-item`), owned by the paying account. A fresh id on
  `world`."
  [world wo place work]
  (items/new-item world (assoc (judged-item wo work)
                               :place place :fixed? true :owner (:account wo "household"))))

(defn- left-behind
  "Ids of the things directly inside `target`: a removal leaves them at its place."
  [world target]
  (vec (sort (map :id (filter #(= target (:in %)) (items/all world))))))

(defn outcome-events
  "The events that apply work `wo`'s outcome after its last phase's `job`:
  :works/done or :works/failed, from the judge's `work` ({:outcome :item?}).
  With no checked verdict (the judge failed), the work counts as done as
  planned, as the job's neutral summary says. A work whose target is gone
  fails whatever the judge said, and a targeted install whose thing is
  being carried fails too (nobody can fit it)."
  [world job wo work]
  (let [{:keys [id kind target to fate]} wo
        {:keys [outcome] :as work} (or work {:outcome :as-planned})
        it (when target (items/item world target))
        place (:place job)
        base (cond-> {:id id :kind kind :worker (:worker wo) :place place :outcome outcome}
               (away? wo) (assoc :away? true))
        ev (fn [type data] {:type type :visible-to (outcome-audience world job wo) :data (merge base data)})]
    (cond
      (and target (nil? it))
      [(ev :works/failed {:target target :reason :gone})]

      (and (targeted-install? wo) (:holder (items/outermost world it)))
      [(ev :works/failed {:target target :target-name (:name it) :reason :carried})]

      (and (= :remove kind) (stock-reason it))
      [(ev :works/failed {:target target :target-name (:name it) :reason :stocked})]

      (and (place-alter? wo) (= :failed outcome))
      [(ev :works/failed {:reason :judged :place-alter? true})]

      (place-alter? wo)
      (let [after (judged-place-aspects wo work)
            now (:aspects (space/location world place))]
        [(ev :works/done (merge {:place-alter? true :place-aspects after
                                 :removed (vec (sort (remove (set (keys after)) (keys (:place-aspects-before wo)))))
                                 :changed (into {} (remove (fn [[k v]] (= v (get now k)))) after)}
                                (judged-place-text wo work)))])

      (= :failed outcome)
      [(ev :works/failed (cond-> {:reason :judged}
                           it (assoc :target target :target-name (:name it))
                           (makes-new? wo) (assoc :item-name (get-in wo [:item :name]))))]

      (makes-new? wo)
      [(ev :works/done {:item (installed-item world wo place work)})]

      (= :install kind)
      [(ev :works/done (cond-> {:target target :target-name (:name it) :from (items/place-of world it)}
                         (and (= :flawed outcome) (:item work)) (assoc :item (judged-item wo work))))]

      (= :alter kind)
      [(ev :works/done {:target target :target-name (:name it) :item (judged-item wo work)})]

      (= :move kind)
      [(ev :works/done {:target target :target-name (:name it) :to to})]

      :else
      [(ev :works/done {:target target :target-name (:name it) :fate fate
                        :from (items/place-of world it) :left (left-behind world target)})])))

(defn- settle
  "Work `id` at `status`, with its outcome recorded."
  [world {:keys [id outcome reason]} status]
  (update-in world [:state :work-orders id]
             #(cond-> (assoc % :status status :outcome outcome) reason (assoc :failure reason))))

(defn- kept-aspects
  "`aspects` (the thing as a work leaves it) with the `stock` and `lacking`
  the thing has now kept as they are: a work on a thing doesn't change
  what is kept in it. Should they leave more than items/max-aspects (stock
  gained after planning), the work's own come in key order until full."
  [now aspects]
  (let [kept (select-keys now items/container-aspects)
        own (apply dissoc aspects items/container-aspects)]
    (into kept (take (- items/max-aspects (count kept)) (sort-by key own)))))

(defn- altered
  "The world with item `id` as an alter leaves it: the same id, name,
  place, owner and the rest, with `item`'s desc (through
  `items/redescribe`) and aspects (the thing as it now is, with its stock
  and lacking as they are when the work is done, see `kept-aspects`; no
  aspects and no stock leaves it none)."
  [world id item]
  (-> world
      (items/redescribe {:item id :desc (:desc item)})
      (update-in [:items id] #(let [aspects (kept-aspects (:aspects %) (:aspects item))]
                                (cond-> (dissoc % :aspects) (seq aspects) (assoc :aspects aspects))))))

(defn- brought-back
  "Item `id`, if `worker` still holds it, out of their hands and set down
  fixed at `place`: a thing back from a work done away. A thing no longer
  in their hands (by some other path) isn't moved."
  [world id worker place]
  (if (and id (= worker (:holder (items/item world id))))
    (update-in world [:items id] #(-> % (dissoc :holder :in) (assoc :place place :fixed? true :touched (:round world))))
    world))

(defn- apply-done
  "The structural change of a work done: a new fixed item (an untargeted
  install or a fabricate), a thing brought to the work's place and fixed
  there (a targeted install; a flawed one with the judge's `item` if it
  gave one, since the thing may lie outside the judged scene), a thing changed in place (an alter), a thing
  moved, or a thing removed with what it held left at its place. An alter
  done away also brings its thing back (`brought-back`): its place is
  where it's left. An alter of the place itself sets the judged aspects
  (the whole set after the work, as an alter's item gives the thing's) and
  removes those the place had when planned that the set leaves out
  (`:removed`); aspects it gained since (the scene judge's side effects of
  the work itself, say) stay; a new desc or detail it gives is set through
  `items/redescribe`."
  [world {:keys [kind item target to place fate from left away? worker place-aspects removed place-desc place-detail]}]
  (let [round (:round world)]
    (case kind
      (:install :fabricate)
      (if target
        (cond-> (update-in world [:items target] #(-> % (dissoc :holder :in) (assoc :place place :fixed? true :touched round)))
          item (altered target item))
        (assoc-in world [:items (:id item)] (assoc item :touched round)))
      :alter (if target
               (cond-> (altered world target item)
                 away? (brought-back target worker place))
               (-> (items/place-aspects-changed world place place-aspects removed)
                   (items/redescribe {:place place :desc place-desc :detail place-detail})))
      :move (update-in world [:items target] #(-> % (dissoc :holder :in) (assoc :place to :touched round)))
      :remove (-> (reduce (fn [w id] (update-in w [:items id] #(-> % (dissoc :in) (assoc :place from :touched round))))
                          world left)
                  (items/remove-items [target] fate)))))

(defmethod w/apply-event :works/done [world {:keys [data]}]
  (-> world
      (apply-done data)
      (settle data :done)
      (cond-> (get-in data [:item :id]) (assoc-in [:state :work-orders (:id data) :made] (get-in data [:item :id])))
      (purchases/work-settled (:id data) :done (:outcome data))))

(defmethod w/apply-event :works/failed [world {:keys [data]}]
  (-> world
      (cond-> (:away? data) (brought-back (:target data) (:worker data) (:place data)))
      (settle data :failed)
      (purchases/work-settled (:id data) :failed nil)))

(defn- flaw-note [outcome] (when (= :flawed outcome) ", though not as well as it should be"))

(defn- describe-return
  "A work done away brought back: what is left at the meeting place."
  [{:keys [id kind worker place item target target-name outcome]} names]
  (str (n/who names worker) " is back with work " id ": "
       (if (= :alter kind)
         (str "the " target-name " (" target "), altered")
         (str "the " (:name item) " (" (:id item) ")"))
       (flaw-note outcome) ", left at the " (n/place names place) "."))

(defmethod n/describe :works/done [{:keys [data]} names]
  (let [{:keys [id kind worker place item target target-name from to fate left outcome]} data
        who (n/who names worker)]
    (if (:away? data)
      (describe-return data names)
    (str who " finishes work " id ": "
         (case kind
           :install (if target
                      (str "fitting the " target-name " (" target ") in the " (n/place names place)
                           (when (and from (not= from place)) (str ", brought from the " (n/place names from))))
                      (str "putting in the " (:name item) " (" (:id item) "), in the " (n/place names place)))
           :fabricate (str "making the " (:name item) " (" (:id item) "), fixed in the " (n/place names place))
           :alter (if (:place-alter? data)
                    (str "altering the " (n/place names place)
                         (when (seq (:changed data)) (str ": " (str/join "; " (vals (:changed data))))))
                    (str "altering the " target-name " (" target ")"))
           :move (str "moving the " target-name " to the " (n/place names to))
           :remove (str "taking away the " target-name " (" fate ")"
                        (when (seq left) (str "; what was in it is left in the " (n/place names place)))))
         (flaw-note outcome) "."))))

(defmethod n/describe :works/failed [{:keys [data]} names]
  (let [{:keys [id kind worker place target target-name item-name reason away?]} data]
    (if (and away? (= :judged reason))
      (str (n/who names worker) " is back with work " id ", but nothing came of it: "
           (if (= :alter kind)
             (str "the " target-name " (" target "), unchanged, left at the " (n/place names place))
             (str "no " item-name " made"))
           ".")
    (str "Work " id " by " (n/who names worker) " comes to nothing: "
         (cond (= :gone reason) (str "what it was for, the " (get names [:item target] target) ", is no longer there")
               (= :carried reason) (str "someone is carrying the " target-name ", which can't be fitted")
               (= :stocked reason) (str "the " target-name " still holds its stock, so it can't be taken away until it is emptied")
               item-name (str "no " item-name " " (if (= :fabricate kind) "made" "put in") ", in the " (n/place names place))
               (:place-alter? data) (str "nothing about the " (n/place names place) " is changed")
               (= :alter kind) (str "nothing about the " target-name " is changed")
               :else (str "it leaves the " target-name " where it was"))
         "."))))

(defn loading-events
  "The events that end the loading of work `wo`, an alter done away, after
  its phase's `job`, from the judge's `work`: loaded (:works/loaded, the
  thing in its worker's hands) unless the judge says `failed`
  (:works/load-failed, accepted again with the phase to do again). With no
  checked verdict it counts as loaded. A thing gone or carried by someone
  fails the work, as for a work done here."
  [world job wo work]
  (let [{:keys [id target worker]} wo
        it (items/item world target)
        outcome (:outcome work :as-planned)
        ev (fn [type data] {:type type :visible-to (outcome-audience world job wo)
                            :data (merge {:id id :kind :alter :worker worker :place (:place job) :target target} data)})]
    (cond (nil? it) [(ev :works/failed {:reason :gone :outcome outcome})]
          (:holder (items/outermost world it)) [(ev :works/failed {:reason :carried :target-name (:name it) :outcome outcome})]
          (= :failed outcome) [(ev :works/load-failed {:target-name (:name it)})]
          :else [(ev :works/loaded {:target-name (:name it) :outcome outcome})])))

(defmethod w/apply-event :works/loaded [world {:keys [data]}]
  (-> world
      (update-in [:items (:target data)] #(-> % (dissoc :place :in) (assoc :holder (:worker data) :touched (:round world))))
      (assoc-in [:state :work-orders (:id data) :status] :loaded)))

(defmethod w/apply-event :works/load-failed [world {:keys [data]}]
  (update-in world [:state :work-orders (:id data)] unloaded))

(defmethod w/apply-event :works/unloaded [world {:keys [data]}]
  (update-in world [:state :work-orders (:id data)] unloaded))

(defmethod n/describe :works/loaded [{:keys [data]} names]
  (let [{:keys [id worker target target-name outcome]} data]
    (str (n/who names worker) " loads the " target-name " (" target ") for work " id ", to take away to be done"
         (flaw-note outcome) ".")))

(defmethod n/describe :works/load-failed [{:keys [data]} names]
  (let [{:keys [id worker target-name place]} data]
    (str (n/who names worker) " fails to load the " target-name " for work " id "; it stays in the " (n/place names place)
         ". Use do-work with id \"" id "\" to try again.")))

(defmethod n/describe :works/unloaded [{:keys [data]} names]
  (let [{:keys [id worker target-name place]} data]
    (str (n/who names worker) " sets the " target-name ", loaded for work " id ", down in the " (n/place names place)
         "; it must be loaded again with do-work before it can be taken away.")))

(defn after-job
  "A scenario :after-job hook (manor.engine.work): when the job of a work's
  phase ends, the events that record it. Stopped early, the minutes worked
  add up on the phase (:works/progressed); finished, the phase is complete
  (:works/phase-done) and, for the last phase, the outcome follows from the
  scene judge's `work` (`outcome-events`). Nothing for other jobs, or a job
  dropped or ended with no time worked."
  [world job {:keys [outcome minutes]} result]
  (when-let [{:keys [id phase]} (:work-order job)]
    (let [wo (work-order world id)
          {:keys [done] total :minutes} (get-in wo [:phases phase])
          worker #{(:worker wo)}
          last? (= phase (dec (count (:phases wo))))]
      (cond
        (= :finished outcome)
        (cond-> [{:type :works/phase-done :visible-to worker :data {:id id :phase phase}}]
          (and last? (loading? wo)) (into (loading-events world job wo (get-in result [:verdict :work])))
          (and last? (not (loading? wo))) (-> (into (outcome-events world job wo (get-in result [:verdict :work])))
                                              (into (entry-removed world id))))

        (and (= :stopped outcome) (pos? minutes))
        [{:type :works/progressed :visible-to worker
          :data {:id id :phase phase :minutes total :done (min total (+ done minutes))}}]))))

;; ---------------------------------------------------------------------------
;; Views

(defn- phase-entry
  "The current phase, or the last one, and its progress, for the view."
  [{:keys [phases] :as wo}]
  (let [i (or (current-phase wo) (dec (count phases)))
        {:keys [doing minutes done]} (nth phases i)]
    {:phase (str (inc i) " of " (count phases) ": " doing)
     :progress (str done " of " minutes " minutes done")}))

(defn- result-text
  "How a done or failed work came out, for the view."
  [world {:keys [status outcome failure made kind to target place] :as wo}]
  (let [thing #(str (:name (items/item world %) %) " (" % ")")]
    (cond (= :gone failure) "failed: the thing it was for was gone"
          (= :carried failure) "failed: the thing it was for was being carried"
          (= :stocked failure) "failed: the thing it was for still held its stock"
          (= :failed status) "failed: nothing came of it"
          :else (str (if (= :flawed outcome) "done, but with faults" "done as planned")
                     (cond made (str ": " (thing made))
                           (= :install kind) (str ": " (thing target) " fitted in the " (place-name world place))
                           (place-alter? wo) (str ": the " (place-name world place) " (" place ") altered")
                           (= :alter kind) (str ": the " (thing target) " altered")
                           (= :move kind) (str ": now in the " (place-name world to))
                           :else "")))))

(defn- offer-next
  "For an offered work: what `id` is to do, or whom they're waiting for."
  [world id wo]
  (let [to (answerer wo)]
    (if (= id to)
      (str "answer with accept-work, or revise-work with another price"
           (when (= id (:worker wo)) ", or decline-work") " (id \"" (:id wo) "\")")
      (str "waiting for " (n/who (n/names world) to) " to accept or revise the price"))))

(defn earliest-return
  "The earliest time the worker of away work `wo` may give for coming back
  if they leave now: `away-days` from now."
  [world wo]
  (.plusDays (clock/time-of (:clock world) (:round world)) (long (:away-days wo))))

(defn- earliest-text [world wo]
  (str "take-leave with a return time on or after " (clock/when-label world (earliest-return world wo))))

(defn away-next
  "The worker's next step for away work `wo` not yet away: load an alter's
  thing, then leave with a late enough return time; for a fabricate, only
  leave. Nil without a clock."
  [world {:keys [kind target back-at] :as wo}]
  (when (:clock world)
    (let [thing (str "the " (:name (items/item world target) target))
          place (work-place world wo)]
      (cond (loaded? world wo) (str "you have " thing " loaded; " (earliest-text world wo) ", and bring " thing " back done")
            (= :alter kind) (str "load " thing " with do-work id \"" (:id wo) "\""
                                 (when place (str " in the " (place-name world place) " (" place ")"))
                                 "; then " (earliest-text world wo) ", and bring " thing " back done")
            :else (str (earliest-text world wo) "; it will be left at the "
                       (place-name world (or back-at (:place wo))) " when you come back")))))

(defn- away-status
  "How an :away work stands, for anyone who sees it."
  [world {:keys [kind worker target due-label]}]
  (let [who (n/who (n/names world) worker)]
    (if (= :alter kind)
      (str who " has the " (:name (items/item world target) target) " away, due back about " due-label)
      (str who " is making it at their own place, due about " due-label))))

(defn returned-next
  "For a settled work done away whose thing still lies where it was left:
  where it is, and how to put it in place. Nil otherwise."
  [world {:keys [status back-at made target] :as wo}]
  (when (and (away? wo) (#{:done :failed} status))
    (when-let [it (some->> (or made target) (items/item world))]
      (when (and back-at (= back-at (:place it)) (nil? (:in it)))
        (str "the " (:name it) " (" (:id it) "): left at the " (place-name world back-at) " (" back-at ")"
             "; plan an install or a move with plan-work to put it in place")))))

(defn- view-entry
  "A work as `id` sees it under `works`."
  [world id {:keys [orderer worker price status] :as wo}]
  (let [who #(n/who (n/names world) %)
        place (work-place world wo)]
    (cond-> (-> (select-keys wo [:id :kind :summary :who :trade :status])
                (update :kind name) (update :status name)
                (assoc :where (where-text (as-now world wo) (n/names world))))
      (and orderer (not= id orderer)) (assoc :ordered-by (who orderer))
      (and worker (not= id worker)) (assoc :worker (who worker))
      (and worker (= id worker)) (assoc :worker "you")
      price (assoc :price (price-split (n/names world) price (:materials wo) (if (= id worker) "you" (who worker))))
      (and price (:priced-by wo)) (assoc :priced-by (if (= id (:priced-by wo)) "you" (who (:priced-by wo))))
      (:account wo) (assoc :paid-from (if (= "household" (:account wo)) "household" (if (= id (:account wo)) "your purse" (str (who (:account wo)) "'s purse"))))
      (and (#{:accepted :loaded :away :finishing :done :failed} status) (pos? (or price 0)))
      (assoc :paid "in full when accepted; nothing more is owed for it")
      (= :offered status) (assoc :next (offer-next world id wo))
      (#{:done :failed} status) (assoc :result (result-text world wo))
      (returned-next world wo) (assoc :next (returned-next world wo))
      (and (#{:accepted :finishing} status) (not (and (away? wo) (= :fabricate (:kind wo))))) (merge (phase-entry wo))
      (and (= id worker) (= :accepted status) (not (away? wo)))
      (assoc :next (str "use do-work with id \"" (:id wo) "\""
                        (when place (str " in the " (place-name world place) " (" place ")"))))
      (and (= id worker) (#{:accepted :loaded} status) (away? wo)) (assoc :next (away-next world wo))
      (= :away status) (assoc :next (away-status world wo)))))

(defn- public-entry
  "An open work of the home as someone not among its people sees it: what
  it is, where, who planned it and who has it, but not its money; a plan
  not yet given says it may be given with order-work."
  [world {:keys [planner worker status] :as wo}]
  (let [who #(n/who (n/names world) %)]
    (cond-> (-> (select-keys wo [:id :kind :summary :who :trade :status])
                (update :kind name) (update :status name)
                (assoc :where (where-text (as-now world wo) (n/names world)) :planned-by (who planner)))
      worker (assoc :worker (who worker))
      (= :planned status) (assoc :next (str "anyone may give it to someone here, or to themselves, with order-work id \"" (:id wo) "\""))
      (= :away status) (assoc :next (away-status world wo)))))

(defn add-to-view
  "`view` with `works`: the works `id` is one of the people of, except
  cancelled ones, and the other open works of the home while they're in it."
  [view world id]
  (let [shown (filter #(and (not= :cancelled (:status %)) (knows? world id %)) (ordered world))]
    (cond-> view
      (seq shown) (assoc :works (mapv #(if (contains? (:known-to %) id) (view-entry world id %) (public-entry world %))
                                      shown)))))

;; ---------------------------------------------------------------------------
;; For the operator (the panel's scene view): every work, omniscient

(defn operator-entry
  "Work `wo` as the operator sees it: everything, in plain fields. Never
  shown to a character."
  [world {:keys [planner orderer worker price account status] :as wo}]
  (let [who #(n/who (n/names world) %)
        job (job-for world (:id wo))]
    (cond-> {:id (:id wo) :kind (name (:kind wo)) :status (name status) :summary (:summary wo)
             :where (where-text (as-now world wo) (n/names world)) :place (work-place world wo)
             :planner (who planner) :who (:who wo)
             :estimate (show-money-in world (:estimate wo)) :materials (show-money-in world (:materials wo))
             :people (set (remove nil? [planner orderer worker]))}
      (:trade wo) (assoc :trade (:trade wo))
      orderer (assoc :ordered-by (who orderer))
      worker (assoc :worker (who worker))
      price (assoc :price (show-money-in world price))
      (:priced-by wo) (assoc :priced-by (who (:priced-by wo)))
      account (assoc :paid-from (if (= "household" account) "household" (str (who account) "'s purse")))
      (#{:accepted :finishing} status) (merge (phase-entry wo))
      (away? wo) (assoc :away-days (:away-days wo))
      (= :away status) (assoc :due (:due-label wo))
      job (assoc :under-way (str (who (:actor job)) ": " (:doing job)))
      (#{:done :failed} status) (assoc :result (result-text world wo)))))

(defn operator-entries
  "Every work, oldest first, as the operator sees them."
  [world]
  (mapv #(operator-entry world %) (ordered world)))

(def actions [plan-action order-action revise-action accept-action decline-action cancel-action do-work-action])

;; ---------------------------------------------------------------------------
;; Staying on task (docs/fixtures-design.md 5.5)

(defn open-works
  "The works `id` has accepted and not yet finished, oldest first; not
  those away with them, off the map."
  [world id]
  (filter #(and (= id (:worker %)) (#{:accepted :loaded :finishing} (:status %))) (ordered world)))

(defn open-work?
  "Has `id` accepted work not yet finished? It keeps them out of
  hibernation."
  [world id]
  (boolean (seq (open-works world id))))

(defn early-reminder
  "A scenario :early-reminder: for each work `id` has accepted and isn't
  at now, a sentence (agent/reminder-work.md) saying where to carry it
  out; nil if there's none."
  [world id]
  (let [lines (for [wo (open-works world id)
                    :when (and (#{:accepted :loaded} (:status wo)) (nil? (job-for world (:id wo))))
                    :let [place (work-place world wo)]]
                (if (and (away? wo) (:clock world))
                  (prompts/render world "agent/reminder-work-away.md" {:id (:id wo) :next (away-next world wo)})
                  (prompts/render world "agent/reminder-work.md"
                                  {:id (:id wo)
                                   :where (if place (str "the " (place-name world place) " (" place ")") "where its thing is")})))]
    (when (seq lines) (str/join " " lines))))

(defn fixed-hint
  "The end of `take`'s refusal of the fixed thing `it` (the scenario's
  :items :fixed-hint): the open work on it if there is one, otherwise the
  whole way to move it, step by step."
  [world it]
  (if-let [wo (open-work-on world (:id it))]
    (open-work-reason world wo)
    (str "to move it, plan a work here with plan-work {kind \"move\", target \"" (:id it) "\", to, request}, "
         "then give the plan with order-work to someone here or to yourself; "
         "whoever has it moves it with do-work")))

;; ---------------------------------------------------------------------------
;; Holding a loaded thing (docs/works-away-design.md 5.3)

(defn loaded-work-of
  "The :loaded work whose thing is item `id`, held by its worker, or nil."
  [world id]
  (first (filter #(and (= id (:target %)) (loaded? world %)) (ordered world))))

(defn- loaded-reason
  "Why item `id` can't be given, put in something or taken by `actor`, or
  nil: it's loaded for a work done away. Its worker may only keep it or
  put it down."
  [world actor id]
  (when-let [{wid :id worker :worker} (loaded-work-of world id)]
    (let [it-name (:name (items/item world id))]
      (if (= actor worker)
        (str "you have loaded the " it-name " for " wid ": keep hold of your load, or set it down with put-down")
        (str (n/who (n/names world) worker) " has loaded the " it-name " for " wid "; leave the load with them")))))

(defn- refusing-loaded
  "Item action `spec` refusing a loaded thing, `k` its argument naming the
  item; with `others-only?`, only for someone other than its worker (who
  already holds it, and hears the action's own reason)."
  [spec k others-only?]
  (update spec :valid? (fn [valid?]
                         (fn [world actor args]
                           (or (when-not (and others-only? (= actor (:worker (loaded-work-of world (get args k)))))
                                 (loaded-reason world actor (get args k)))
                               (when valid? (valid? world actor args)))))))

(defn- unload-events
  "Work `wo`'s loaded thing set down, fixed, at `place` by its worker: the
  item event and :works/unloaded."
  [world wo place]
  (let [seen (into (space/present world place) [(:worker wo)])
        it (items/item world (:target wo))]
    [{:type :item/put-down :actor (:worker wo) :visible-to seen :data {:item (:target wo) :place place}}
     {:type :works/unloaded :actor (:worker wo) :visible-to (into seen (remove nil? [(:planner wo) (:orderer wo)]))
      :data {:id (:id wo) :worker (:worker wo) :target (:target wo) :target-name (:name it) :place place}}]))

(defn- unloading-put-down
  "`put-down`, followed by :works/unloaded when the thing is loaded for a work."
  [spec]
  (update spec :effect (fn [effect]
                         (fn [world actor args]
                           (let [evs (effect world actor args)
                                 wo (loaded-work-of world (:item args))]
                             (if (and wo (= actor (:worker wo)))
                               (conj (vec evs) (second (unload-events world wo (space/location-of world actor))))
                               evs))))))

(defn item-actions
  "The scenario's item actions (`items`, its :items settings), as works
  hold a loaded thing: `put-down` unloads it, and `give`, `put-in` and
  someone else's `take` refuse it."
  [items]
  (keep (fn [{:keys [name] :as spec}]
          (case name
            :put-down (unloading-put-down spec)
            :give (refusing-loaded spec :item false)
            :put-in (refusing-loaded spec :item false)
            :take (refusing-loaded spec :item true)
            nil))
        (item-actions/actions items)))

;; ---------------------------------------------------------------------------
;; Leaving with a work done away (docs/works-away-design.md 5.2)

(defn going-works
  "The works done away that go with `id` if they leave now: an alter whose
  thing they hold loaded, and an accepted fabricate."
  [world id]
  (filter #(and (= id (:worker %)) (away? %)
                (or (loaded? world %) (and (= :fabricate (:kind %)) (= :accepted (:status %)))))
          (ordered world)))

(defn leave-reason
  "Why `actor`, not dismissed, can't take leave with `args` while works
  done away would go with them, or nil: they need a return time, at least
  the longest such work's `away-days` from now."
  [world actor args]
  (when-let [wo (last (sort-by :away-days (going-works world actor)))]
    (let [at (hiring/return-at args)]
      (when (or (nil? at) (.isBefore at (earliest-return world wo)))
        (str (:id wo) " needs " (days-text (:away-days wo)) " away: give a return-date and return-time on or after "
             (clock/when-label world (earliest-return world wo)))))))

(defn away-events
  "The events taking `actor`'s going works away as they leave with a return
  time `at`: :works/away for each, due back at `at`, and the cancelling
  of each one's calendar entry. Before the leaving, so they're still here
  to be seen going."
  [world actor at]
  (let [here (space/here world actor)]
    (vec (mapcat (fn [wo]
                   (into [{:type :works/away :actor actor
                           :visible-to (into (if (set? here) here #{actor}) (remove nil? [(:planner wo) (:orderer wo)]))
                           :data {:id (:id wo) :kind (:kind wo) :worker actor :target (:target wo)
                                  :target-name (some->> (:target wo) (items/item world) :name)
                                  :due (clock/round-of (:clock world) at) :due-label (clock/when-label world at)}}]
                         (entry-removed world (:id wo))))
                 (going-works world actor)))))

(defn- left-behind-events
  "Events for `who` going with no return time: each thing they hold loaded
  is set down, fixed, where they are (or where its work was planned, if
  they're travelling). An accepted fabricate done away stays accepted."
  [world who]
  (let [place (space/location-of world who)]
    (vec (mapcat #(unload-events world % (or place (:place %)))
                 (filter #(and (= who (:worker %)) (loaded? world %)) (ordered world))))))

(defn- leaving-take-leave
  "Visits' `take-leave`, as works done away go with their worker: refused
  without a late enough return time; with one, :works/away first. Someone
  dismissed, or leaving with no return time allowed, puts loaded things down."
  [spec]
  (-> spec
      (update :valid? (fn [valid?]
                        (fn [world actor args]
                          (or (valid? world actor args)
                              (when-not (visits/dismissed? world actor) (leave-reason world actor args))))))
      (update :effect (fn [effect]
                        (fn [world actor args]
                          (let [at (hiring/return-at args)
                                before (if (and at (not (visits/dismissed? world actor)))
                                         (away-events world actor at)
                                         (left-behind-events world actor))]
                            (into before (effect world actor args))))))))

(defn- leaving-send-away
  "Contacts' `send-away`: whoever is sent away puts loaded things down first."
  [spec]
  (update spec :effect (fn [effect]
                         (fn [world actor args]
                           (into (left-behind-events world (:who args)) (effect world actor args))))))

(defmethod w/apply-event :works/away [world {:keys [data]}]
  (-> world
      (update-in [:state :work-orders (:id data)] assoc :status :away :due (:due data) :due-label (:due-label data)
                 :left (:round world))
      (purchases/work-away (:id data) (:due data))))

(defmethod n/describe :works/away [{:keys [data]} names]
  (let [{:keys [id kind worker target-name due-label]} data]
    (str (n/who names worker) " takes work " id " away"
         (if (= :alter kind) (str ", with the " target-name ",") ", to make it at their own place,")
         " due back about " due-label ".")))

;; ---------------------------------------------------------------------------
;; The return (docs/works-away-design.md 5.2, 6.2): an away work settles when
;; its worker is back on the map, judged once by the return judge

(defn returning-works
  "The :away works whose workers are back on the map (active again: their
  return visit, or any other, has brought them to the meeting place),
  oldest first. They settle now, whatever the due round."
  [world]
  (filter #(and (= :away (:status %)) (w/active? world (:worker %))) (ordered world)))

(defn return-luck
  "The luck of work `id`'s return, 1 to 100, the same for its request and its record."
  [world id]
  (inc (rng/roll world [:works/return id] 100)))

(defn- days-away
  "Days since work `wo` went away, to a tenth of a day."
  [world wo]
  (let [rounds (- (:round world) (:left wo (:round world)))]
    (/ (Math/round (* 10.0 (/ rounds (double (clock/rounds-per-day (:clock world)))))) 10.0)))

(defn return-input
  "What the return judge sees of away work `wo`: the plan (kind, summary,
  who, the planned item, for an alter the thing as it was), the worker
  (name, trade or position, persona), the days planned and spent away, and
  the luck."
  [world {:keys [id kind summary who item target worker away-days] :as wo}]
  (let [a (w/agent world worker)
        it (some->> target (items/item world))]
    (cond-> {:kind (name kind) :summary summary :who who
             :worker (cond-> {:name (:name a worker) :is (worker-fitness world worker)}
                       (:persona a) (assoc :nature (:persona a)))
             :away-days away-days
             :luck (return-luck world id)}
      item (assoc (if (= :alter kind) :as-planned :planned-thing) (select-keys item [:name :desc :aspects]))
      it (assoc :thing-before (select-keys it [:name :desc :aspects]))
      (:clock world) (assoc :days-away (days-away world wo)))))

(defn return-compose
  "The works system's :compose: the return judge's checked verdict for each
  returning work, by id, ({:outcome kw :item?}), or nil for a failed call.
  nil, calling nothing, when no work is returning."
  [world {:keys [adjudicate]}]
  (when-let [wos (seq (returning-works world))]
    (into {} (for [wo wos]
               [(:id wo) (try (adjudicate :works/return {:input (return-input world wo)})
                              (catch Exception _ nil))]))))

(defn- return-place
  "Where away work `wo`'s thing is left: the meeting place it comes back to;
  an alter's thing no longer in its worker's hands stays where it lies."
  [world {:keys [kind target worker back-at]}]
  (let [it (some->> target (items/item world))]
    (if (and (= :alter kind) it (not= worker (:holder it)))
      (or (items/place-of world it) back-at)
      back-at)))

(defn return-events
  "The events settling returning work `wo` from the return judge's
  `verdict` (nil counts as as-planned), through `outcome-events`, at the
  place its thing is left, with the luck recorded."
  [world wo verdict]
  (mapv #(assoc-in % [:data :luck] (return-luck world (:id wo)))
        (outcome-events world {:place (return-place world wo)} wo verdict)))

(defn return-tick
  "The works system's :tick: each returning work settles from its verdict
  in what compose made, oldest first, each on the world the earlier ones
  left (so a fabricate's new thing gets a fresh id)."
  [world {:keys [result]}]
  (second (reduce (fn [[world evs] wo]
                    (let [new (return-events world wo (get result (:id wo)))]
                      [(reduce w/apply-event world new) (into evs new)]))
                  [world []] (returning-works world))))

(def return-system
  "The works system: away works settle as their workers come back. After
  visits' tick, so it sees this round's arrivals."
  {:name :works/returns :compose return-compose :tick return-tick})

(defn- wrapped
  "`actions` with the scenario's leaving tools, if it has them, wrapped for
  works done away."
  [actions]
  (mapv #(if (::wrapped %)
           %
           (case (:name %)
             :take-leave (assoc (leaving-take-leave %) ::wrapped true)
             :send-away (assoc (leaving-send-away %) ::wrapped true)
             %))
        actions))

(defn install
  "Add works to a scenario: its actions, the works judge, the hook that
  records a phase's job ending, the early reminder of accepted work, and
  take's pointer to plan-work for a fixed thing; with items, the item
  actions holding a loaded thing (`item-actions`); `take-leave` and
  `send-away` wrapped for works done away (so install it after visits and
  contacts). Idempotent."
  [scenario]
  (let [names (set (map :name actions))]
    (-> scenario
        (update :actions (fn [as] (into (wrapped (remove #(names (:name %)) as)) actions)))
        (update :adjudicators merge judge/adjudicators return/adjudicators)
        (update :systems #(conj (vec (remove (fn [sys] (= :works/returns (:name sys))) %)) return-system))
        (assoc :early-reminder early-reminder)
        (cond-> (:calendar scenario) (assoc-in [:calendar :managed :works] calendar-owner))
        (cond-> (:items scenario) (update :items assoc :work-brief work-brief :fixed-hint fixed-hint))
        (as-> s (cond-> s (:items s) (update :actions (fn [as] (let [held (vec (item-actions (:items s)))
                                                                       held-names (set (map :name held))]
                                                                   (into (vec (remove #(held-names (:name %)) as)) held))))))
        (update :after-job (fn [hooks] (conj (vec (remove #{after-job} hooks)) after-job))))))
