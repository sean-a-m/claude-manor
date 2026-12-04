(ns manor.features.visits
  "Visits: a guest expected at the house at a date and time (see
  docs/archived/visits-design.md). A visit is one engine-owned record in
  [:state :visits]. Every source (the `invite` action, the operator's `(engine/command! run :schedule-visit spec)`, a world file's
  authored :visits at the start) makes the same record, and a system tick
  moves it on before turns. Whether the guest is in the world or away is
  decided when it falls due. A guest in the world
  is told, makes their own way (:here), goes home (:ended), or doesn't come
  (:lapsed); nobody moves them. An away guest (someone from elsewhere)
  arrives at the meeting place at the time, and goes with `take-leave`.
  Someone described in `invite`'s `person` is settled by the invitation
  judge (manor.features.visits.judge), and someone new is made an away
  agent in the same query.
  Their calendar entries, the host's and the guest's, are written from the
  record and owned by it (:managed-by :visits), so they're never marked
  reviewed and only visits change them. A scenario with :hibernate keeps an expected
  guest in play by asking `keeps-awake?`."
  (:require [manor.actions :as a]
            [manor.clock :as clock]
            [manor.core.arrivals :as arrivals]
            [manor.core.people :as people]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.space :as space]
            [manor.core.spawn :as spawn]
            [manor.core.visitors :as visitors]
            [manor.features.visits.judge :as judge]
            [manor.features.visits.lifecycle :as lifecycle :refer [agent-name apply-all authored-events default-config house-area invite-events invite-reason max-reason max-stay meeting-place muffled-invitation muffled-invitation? newest-here operator-cancel-events operator-events ordered-ids parse-time post-offices resolved-reason scheduled-events sent-for? status-event when-label]]
            [manor.prompts :as prompts]
            [manor.world :as w]))

;; Re-exposed from the lifecycle for callers that use them through this namespace.
(def visits lifecycle/visits)
(def visit lifecycle/visit)
(def config lifecycle/config)
(def keeps-awake? lifecycle/keeps-awake?)
(def house lifecycle/house)
(def guest-reason lifecycle/guest-reason)
(def sent-for-events lifecycle/sent-for-events)
(def tick lifecycle/tick)

;; ---------------------------------------------------------------------------
;; Someone new from elsewhere, made in advance as an away agent

(defn write-new-person
  "Someone new from elsewhere, written to order from `fields` (the
  invitation judge's `new` answer, judge/new-person-fields) by the people writer: the people server's record for
  their sex and exact age, with their name kept and :lives set to `from`,
  then the appearance and polish, with `situation` as the polish's notes.
  I/O, through the engine's `services`: call it from an action's :run or a
  system's :compose, and make the agent from its result with `away-guest-events`."
  [world services {:keys [name sex age from situation]}]
  (let [p (people/person-record world services {:position :guest :area from :sex sex :ages [age age]
                                                :seed (str (:seed world) "/guest/" (inc (:seq world)))
                                                :taken-names (people/taken-names world)})
        p (-> p (assoc :name name :lives from) (update :record assoc :name name :age age :sex sex :lives from))]
    (people/write-person services p situation)))

(defn away-guest-events
  "Events making person `p` (from `write-new-person`) an away agent, from
  their `fields`: spawned as a :guest with their situation and no household,
  their :lives, public :known-as and :age set, then away towards :lives. All
  :system: a spawn holds a private persona and traits. {:id :events}."
  [scenario world p {:keys [situation known-as age]}]
  (let [spawned (spawn/spawn-events scenario world (merge (people/spawn-spec p)
                                                      {:role :guest :situation situation :household nil}))
        id (get-in (first spawned) [:data :agent :id])]
    {:id id
     :events (into (mapv #(assoc % :visible-to :system) spawned)
                   [{:type :agent/updated :visible-to :system :data {:id id :changes {:lives (:lives p) :known-as known-as :age age}}}
                    {:type :people/departed :visible-to :system
                     :data {:id id :reason "lives elsewhere" :towards (:lives p)}}])}))

;; ---------------------------------------------------------------------------
;; Leaving

(defn- leave-reason [world actor]
  (or (physical/disabled-reason world actor :movement "leave")
      (cond (not (visitors/from-elsewhere? world actor)) "you are not a guest from elsewhere here"
            (not (contains? (house-area world) (space/location-of world actor)))
            (str "take your leave from " (house world) ": go back there first"))))

(defn- return-visit-events
  "A guest from elsewhere leaving with a return time (arrivals/return-at):
  a new visit, from their newest one here, for when they come back. They
  know of it, so their calendar has it, and so does the host's."
  [world actor args]
  (when-let [at (arrivals/return-at args)]
    (let [v (newest-here world actor)]
      (scheduled-events world (cond-> {:guest actor :host (:host v) :at at :deliver (:round world)
                                       :by :returning :stay (:stay v) :returning? true
                                       :reason "Coming back, as they said when they left."}
                                (:known-to v) (assoc :known-to (:known-to v)))))))

(defn ended-events
  "Events ending `guest`'s visits that are :here: they're no longer a
  visitor (they've gone, or taken a place, manor.features.contacts)."
  [world guest]
  (for [v (map #(visit world %) (ordered-ids world))
        :when (and (= guest (:guest v)) (= :here (:status v)))]
    (status-event :visits/ended v)))

(defn leave-events
  "A guest from elsewhere goes home, towards where they live, and their
  visits here end; with a return time, a visit for their return begins."
  [world actor args]
  (let [at (arrivals/return-at args)]
    (into (vec (return-visit-events world actor args))
          (cons {:type :people/departed :visible-to (space/here world actor)
                 :data (cond-> {:id actor :reason "takes leave"
                                :towards (or (:lives (w/agent world actor))
                                             (:based (visitors/contact-of world actor)) "elsewhere")}
                         at (assoc :returns {:at (meeting-place world) :when (clock/when-label world at)}))}
                (ended-events world actor)))))

(defn- dismissed-leave-reason [world actor args]
  (or (physical/disabled-reason world actor :movement "leave")
      (when (or (:return-date args) (:return-time args))
        "you have been dismissed: leave without a return time")))

(defn dismissed-leave-events
  "Someone dismissed goes, from wherever they are, out of the mapped area
  towards their home, with no return; any visit of theirs here ends. A
  contact's person can be sent for again."
  [world actor]
  (mapv #(cond-> % (= :people/departed (:type %)) (assoc-in [:data :off-map?] true))
        (leave-events world actor {})))

(def take-leave
  "One `take-leave` for whoever came from elsewhere: someone dismissed, from
  anywhere and with no return; a guest or someone sent for, anywhere in the
  house's area, going home."
  {:name :take-leave :kind :final :roles :all
   :available? (fn [world actor] (or (positions/dismissed? world actor) (visitors/from-elsewhere? world actor)))
   :doc arrivals/take-leave-doc
   :args arrivals/return-args
   :valid? (fn [world actor args]
             (if (positions/dismissed? world actor)
               (dismissed-leave-reason world actor args)
               (or (leave-reason world actor) (arrivals/return-reason world args))))
   :effect (fn [world actor args]
             (if (positions/dismissed? world actor)
               (dismissed-leave-events world actor)
               (leave-events world actor args)))})

;; ---------------------------------------------------------------------------
;; Views

(defn add-to-view
  "`view` with `you.visit` while `id` is a guest here (their newest visit
  :here: who asked them, for how long and why, when they came, their
  bedroom), and `away-acquaintances`: the people they've met who are away
  now, whom they can invite by id."
  [view world id]
  (let [v (newest-here world id)
        acquaintances (space/away-acquaintances world id)]
    (cond-> view
      v (assoc-in [:you :visit]
                  (cond-> {(if (sent-for? v) :about :invited-for) (:stay v)
                           :arrived (clock/short-time world (:arrived v))}
                    (:host v) (assoc (if (sent-for? v) :sent-for-by :host) (agent-name world (:host v)))
                    (:reason v) (assoc :reason (:reason v))
                    (:bedroom v) (assoc :bedroom (:bedroom v))))
      (seq acquaintances) (assoc :away-acquaintances acquaintances))))

;; ---------------------------------------------------------------------------
;; Actions

(def visit-args
  [[:date :string] [:time :string]
   [:stay [:string {:min 1 :max max-stay}]]
   [:reason {:optional true} [:string {:min 1 :max max-reason}]]
   [:bedroom {:optional true} :string]])

(def max-person 300)

(defn- invitee!
  "`invite` with `person`, a query: the invitation judge says who is meant
  from the inviter's own context, and someone new is written now (I/O,
  through `services`) unless they couldn't be invited anyway."
  [world actor {:keys [person reason] :as args} {:keys [adjudicate recent] :as services}]
  (if (muffled-invitation? world actor args)
    {:muffled? true}
    (let [verdict (adjudicate :visits/invitee (cond-> {:person person :recent (recent)} reason (assoc :reason reason)))]
      (cond-> {:verdict verdict}
        (and (:new verdict) (not (resolved-reason world actor args verdict)))
        (assoc :person (write-new-person world services (:new verdict)))))))

(defn- described-invite-events
  "The invitation of someone described, on the world as it is when the
  query's done: of the person the judge matched, or of someone new, made an
  away agent first from the query's written person. Nothing if it can't go
  (impossible, or a check the judge's answer fails)."
  [scenario world actor args {:keys [verdict person muffled?]}]
  (if muffled?
    (muffled-invitation world actor nil)
    (when-not (resolved-reason world actor args verdict)
      (cond (:existing verdict) (invite-events world actor (assoc args :who (:existing verdict)))
            person (let [{:keys [id events]} (away-guest-events scenario world person (:new verdict))]
                     (into events (invite-events (apply-all world events) actor (assoc args :who id))))))))

(defn- expected [world guest at]
  (str (agent-name world guest) " (" guest ") is expected at " (house world) " on " (when-label world {:at at}) "."))

(defn- invite-reply
  "Who is expected when; for someone described, why nothing is arranged if it isn't."
  [world actor {:keys [who date time person] :as args} {{:keys [verdict muffled?]} :result :keys [events]}]
  (cond
    (not person) (if (muffled-invitation? world actor args)
                   "Only muffled noises come out. No invitation was arranged."
                   (expected world who (str (parse-time date time))))
    muffled? "Only muffled noises come out. No invitation was arranged."
    :else (if-let [v (:data (first (filter #(= :visits/scheduled (:type %)) events)))]
            (expected world (:guest v) (:at v))
            (if-let [impossible (:impossible verdict)]
              (str impossible " Nothing is arranged.")
              (str "Nothing is arranged: " (or (resolved-reason world actor args verdict) "try again") ".")))))

(defn- invite-action
  "`invite`: its plain effect with `who`; with `person`, the invitation
  judge, and perhaps the people writer (its :run)."
  [scenario]
  {:name :invite :kind :free :roles :all :per-turn 1
   :doc (fn [world]
           (prompts/render world "docs/visits/invite.md"
                           {:max-person max-person :example-date (prompts/example-date world)
                            :post (if (seq (post-offices world))
                                    (prompts/render world "docs/visits/post.md" {}) "")}))
   :args (into [:map [:by [:enum "in-person" "post" "messenger"]]
                [:who {:optional true} :string]
                [:person {:optional true} [:string {:min 1 :max max-person}]]
                [:via {:optional true} :string]]
               visit-args)
   :valid? invite-reason
   :effect invite-events
   :run (fn [world actor args services]
          (if (:person args)
            (let [result (invitee! world actor args services)]
              {:result result
               :events (described-invite-events scenario ((:world services)) actor args result)})
            {:events (invite-events world actor args)}))
   :reply invite-reply})

(defn actions
  "`invite` and the shared `take-leave`, for `scenario`."
  [scenario]
  [(invite-action scenario) take-leave])

(defn rules
  "The rules paragraph, from the design's section 9: with the post only
  where there's a post office, and the calendar only where there is one."
  [world]
  (prompts/render world "rules/visits.md"
                  {:post (if (seq (post-offices world))
                           (prompts/render world "rules/visits-post.md" {}) "")
                   :calendar (if (:calendar world)
                               (prompts/render world "rules/visits-calendar.md" {}) "")}))

(defn- merged
  "Configs merged in order, the :lead-hours map key by key."
  [& configs]
  (apply merge-with (fn [a b] (if (map? a) (merge a b) b)) configs))

(def commands
  "The operator's commands (manor.engine.commands): `schedule-visit` for
  someone already in the world, and `cancel-visit`."
  [{:name :schedule-visit
    :doc (str "Arrange a visit by someone in the world (who: their id) on date (YYYY-MM-DD) at time (HH:MM), "
              "at least the next round: stay says how long in words, reason why. Someone about is told at once; "
              "the house's side of it is known only to the ids in known-to.")
    :args (into [:map [:who :string] [:known-to {:optional true} [:vector :string]]] visit-args)
    :events operator-events}
   {:name :cancel-visit
    :doc "Cancel a visit not yet begun, with its calendar entries."
    :args [:map [:id :string]]
    :events (fn [world {:keys [id]}] (operator-cancel-events world id))}])

(def calendar-owner
  "How visits own their calendar entries (see manor.core.calendar): ids
  starting visit- are theirs, and an edit is refused with a pointer to cancel-visit."
  {:id-prefix "visit-" :hint "use cancel-visit"})

(defn install
  "Add visits to a scenario: `invite`, `take-leave` for anyone from
  elsewhere, the operator's `commands` `schedule-visit` and
  `cancel-visit` (:commands, run with `engine/command!`), the world file's authored :visits at the start
  (:on-start), the invitation judge (`:visits/invitee` in :adjudicators;
  it needs the people writer), the tick, and the config in [:state :visit-config]: the
  defaults, the house's name from the world file's :meta :name, the
  scenario's :visits, then the run option :visits. Idempotent. Install it
  after hiring (it needs the meeting place); the scenario needs a clock, a
  :guest position for someone new, and :calendar for the entries (visits
  names itself there as their owner). A scenario with :hibernate should
  leave out anyone `keeps-awake?`, and its :observe should call `add-to-view`."
  [scenario]
  (let [init (:init scenario)
        actions (actions scenario)
        names (set (map :name actions))]
    (-> scenario
        (cond-> (:calendar scenario) (assoc-in [:calendar :managed :visits] calendar-owner))
        (assoc :init (fn [opts]
                       (let [result (init opts)]
                         (assoc-in result [:state :visit-config]
                                   (merged default-config
                                           (when-let [h (get-in result [:world-file :meta :name])] {:house h})
                                           (:visits scenario) (:visits opts))))))
        (update :actions #(into (vec (remove (comp names :name) %)) actions))
        (update :adjudicators merge judge/adjudicators)
        (update :commands #(a/merge-actions % commands))
        (update :on-start #(conj (vec (remove (fn [h] (= :visits/authored (:name h))) %))
                                 {:name :visits/authored
                                  :events (fn [world init]
                                            (when (some? (:visits init)) (authored-events world (:visits init))))}))
        (update :systems #(conj (vec (remove (fn [s] (= :visits/tick (:name s))) %))
                                {:name :visits/tick :tick (fn [world _] (tick scenario world))})))))
