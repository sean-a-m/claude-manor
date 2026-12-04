(ns manor.features.works.orders
  "Planning and offering works (manor.features.works): plan-work, order-work,
  accept-work, revise-work, decline-work, cancel-work, their events and the
  calendar entry of accepted work."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.core.calendar :as calendar]
            [manor.core.items :as items]
            [manor.money :as money]
            [manor.core.payments :as payments]
            [manor.core.purchases :as purchases]
            [manor.core.space :as space]
            [manor.core.visitors :as visitors]
            [manor.features.works.judge :as judge]
            [manor.features.works.record :refer [as-now away? days-text kinds knows? max-open-plans next-n open-place-alter open-plans open-work-on place-name plan-text price-split show-money work-order work-orders work-place]]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; plan-work

(defn bound-against?
  "Does a mechanic's hold on `it` (items/identity-bound?) keep it from a
  work? A written character or goods waiting at a shop are never worked on."
  [_kind it]
  (items/identity-bound? it))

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
  A targeted install's thing must lie in the home (it's brought to the
  work's place); any other work is done where its thing lies. The planner
  needn't be with it."
  [world _actor kind target]
  (let [it (items/item world target)
        install? (= "install" kind)]
    (cond (nil? it) (str "there is no thing " target "; give the id of a thing" (when install? " in the home"))
          (:custodian (items/outermost world it)) (str "someone is carrying the " (:name it) "; it must be set down first")
          (and install? (not (space/home-location? world (items/place-of world it))))
          (str "the " (:name it) ": not in the home; only a thing in the home can be brought and fitted")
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
  "Why `actor` can't plan this work, or nil. The work is done at its
  `judge/plan-place`, which the planner may name with `place` and needn't
  be in. An alter with no target works on the place itself: one open at a
  time per place."
  [world actor {:keys [kind target request place] :as args}]
  (let [here (judge/plan-place world actor args)]
    (cond (and (not-empty place) (nil? (space/location world place)))
          (str "there is no place " place "; give place the id of the room the work is done in, or leave it out for where you are")
          (and (nil? here) (nil? target)) "you must be somewhere to plan a work there, or name its place"
          (not (kinds kind)) "kind must be install, fabricate, alter or remove"
          (str/blank? request) "say in request what you want done, in your words"
          (and (= "fabricate" kind) target) "a fabricate makes something new: it takes no target"
          (and (= "remove" kind) (nil? target)) "a remove needs target, the id of the thing"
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
  [world actor {:keys [kind request target] :as args} plan]
  (let [n (next-n world)
        place (judge/plan-place world actor args)]
    {:type :works/planned :visible-to #{actor}
     :data (cond-> (merge {:id (str "work-" n) :n n :planner actor :kind (keyword kind)
                           :place place :target target
                           :request request :item nil :fate nil
                           :known-to #{actor} :status :planned}
                          (when target {:target-name (:name (items/item world target))})
                          (update plan :phases (fn [ps] (mapv #(assoc % :done 0) ps))))
             (and (= "alter" kind) (nil? target))
             (assoc :place-aspects-before (or (:aspects (space/location world place)) {}))
             (and (= "install" kind) target)
             (assoc :from (some->> (items/item world target) (items/place-of world)))
             (:away? plan) (assoc :back-at (get-in world [:state :meeting-place])))}))

(defn- plan-events
  "On the world after the query: the plan, if it's still allowed."
  [world actor args result]
  (when (and (:plan result) (nil? (plan-reason world actor args)))
    [(planned world actor args (:plan result))]))

(defn- plan-reply [world _ _ {{:keys [refused]} :result :keys [events]}]
  (cond (seq events) (n/describe (first events) (n/names world))
        refused (str "No plan was made: " refused)
        :else "No plan was made: the work can't be planned now."))

(def plan-action
  {:name :plan-work
   :doc (prompts/doc "docs/works/plan-work.md" {:max-open-plans max-open-plans})
   :roles :all
   :kind :free :hint a/query-hint
   :args [:map
          [:kind [:enum "install" "fabricate" "alter" "remove"]]
          [:request [:string {:min 1 :max judge/max-request}]]
          [:target {:optional true} :string]
          [:place {:optional true} :string]]
   :valid? plan-reason
   :adjudicate :works/plan
   :on-result plan-events
   :reply plan-reply})

;; ---------------------------------------------------------------------------
;; Offering: order-work, accept-work, decline-work, cancel-work

(defn show-money-in [world n] (show-money (n/names world) n))

(defn known-reason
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
                (and (w/active? world worker) (space/together? world actor worker)))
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
  (when (and (away? (work-order world id)) (not (visitors/from-elsewhere? world worker)))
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
  [world actor {:keys [id]}]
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
            :plan (select-keys (as-now world wo) [:summary :who :phases :item :place-aspects :fate :estimate :materials :kind :place :target :target-name :from]))))

(def calendar-owner
  "How works own their calendar entries (see manor.core.calendar): ids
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

(defn entry-removed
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
