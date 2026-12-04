(ns manor.features.works
  "Works (docs/fixtures-design.md): lasting changes to the things of a
  place, planned, given to someone and carried out. A work is an
  engine-owned record in [:state :work-orders], keyed by its id (\"work-N\").
  `plan-work`, a query, asks the works judge (manor.features.works.judge)
  for a plan: `install` (something new made and fitted here, or with a
  target a thing of the home brought here and fitted), `fabricate`
  (something new made here, set down fixed), `alter` (a thing here changed
  in place, keeping its id) or `remove`
  (docs/archived/works-away-design.md 4). Moving a thing is no work: anyone takes
  hold of it with `take-hold`, walks and sets it down (manor.core.custody).
  `order-work` offers a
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
  (manor.core.purchases, :kind :work records)."
  (:require [clojure.string :as str]
            [manor.core.items :as items]
            [manor.features.works.judge :as judge]
            [manor.features.works.record :as record :refer [as-now away? knows? open-work-on ordered place-alter? place-name price-split where-text work-place]]
            [manor.features.works.orders :as orders :refer [accept-action answerer calendar-owner cancel-action decline-action open-work-reason order-action plan-action revise-action show-money-in]]
            [manor.features.works.execution :refer [after-job away-next current-phase do-work-action job-for work-brief]]
            [manor.features.works.away :refer [leaving-take-leave return-system]]
            [manor.features.works.return :as return]
            [manor.narrate :as n]
            [manor.prompts :as prompts]))

;; Re-exposed from the parts for callers that use them through this namespace.
(def work-orders record/work-orders)
(def work-order record/work-order)
(def open-statuses record/open-statuses)
(def planned orders/planned)
(def speaking-actions orders/speaking-actions)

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
  [world {:keys [status outcome failure made kind target place] :as wo}]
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
                           :else "")))))

(defn- offer-next
  "For an offered work: what `id` is to do, or whom they're waiting for."
  [world id wo]
  (let [to (answerer wo)]
    (if (= id to)
      (str "answer with accept-work, or revise-work with another price"
           (when (= id (:worker wo)) ", or decline-work") " (id \"" (:id wo) "\")")
      (str "waiting for " (n/who (n/names world) to) " to accept or revise the price"))))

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
             "; to put it in place, take hold of it with take-hold and walk with it, or plan an install with plan-work")))))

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
      (and (#{:accepted :away :finishing :done :failed} status) (pos? (or price 0)))
      (assoc :paid "in full when accepted; nothing more is owed for it")
      (= :offered status) (assoc :next (offer-next world id wo))
      (#{:done :failed} status) (assoc :result (result-text world wo))
      (returned-next world wo) (assoc :next (returned-next world wo))
      (and (#{:accepted :finishing} status) (not (away? wo))) (merge (phase-entry wo))
      (and (= id worker) (= :accepted status) (not (away? wo)))
      (assoc :next (str "use do-work with id \"" (:id wo) "\""
                        (when place (str " in the " (place-name world place) " (" place ")"))))
      (and (= id worker) (= :accepted status) (away? wo)) (assoc :next (away-next world wo))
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
  (filter #(and (= id (:worker %)) (#{:accepted :finishing} (:status %))) (ordered world)))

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
                    :when (and (= :accepted (:status wo)) (nil? (job-for world (:id wo))))
                    :let [place (work-place world wo)]]
                (if (away? wo)
                  (prompts/render world "agent/reminder-work-away.md" {:id (:id wo) :next (away-next world wo)})
                  (prompts/render world "agent/reminder-work.md"
                                  {:id (:id wo)
                                   :where (if place (str "the " (place-name world place) " (" place ")") "where its thing is")})))]
    (when (seq lines) (str/join " " lines))))

(defn fixed-hint
  "The end of `take`'s refusal of the fixed thing `it` (the scenario's
  :items :fixed-hint): the open work on it if there is one, otherwise how
  to move it: take hold of it and walk (custody/fixed-hint.md)."
  [world it]
  (if-let [wo (open-work-on world (:id it))]
    (open-work-reason world wo)
    (prompts/render world "custody/fixed-hint.md" {:id (:id it)})))

(defn- wrapped
  "`actions` with the scenario's leaving tools, if it has them, wrapped for
  works done away."
  [actions]
  (mapv #(if (::wrapped %)
           %
           (case (:name %)
             :take-leave (assoc (leaving-take-leave %) ::wrapped true)
             %))
        actions))

(defn install
  "Add works to a scenario: its actions, the works judge, the hook that
  records a phase's job ending, the early reminder of accepted work, and
  take's hint for a fixed thing (`fixed-hint`); `take-leave` wrapped for
  works done away (so install it after visits). Idempotent."
  [scenario]
  (let [names (set (map :name actions))]
    (-> scenario
        (update :actions (fn [as] (into (wrapped (remove #(names (:name %)) as)) actions)))
        (update :adjudicators merge judge/adjudicators return/adjudicators)
        (update :systems #(conj (vec (remove (fn [sys] (= :works/returns (:name sys))) %)) return-system))
        (assoc :early-reminder early-reminder)
        (cond-> (:calendar scenario) (assoc-in [:calendar :managed :works] calendar-owner))
        (cond-> (:items scenario) (update :items assoc :work-brief work-brief :fixed-hint fixed-hint))
        (update :after-job (fn [hooks] (conj (vec (remove #{after-job} hooks)) after-job))))))
