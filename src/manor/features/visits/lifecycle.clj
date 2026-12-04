(ns manor.features.visits.lifecycle
  "The visit record's lifecycle (manor.features.visits): its queries and times,
  the calendar entries it owns, its events, the tick that moves it on, the
  checks on a visit, and making and cancelling visits."
  (:require [clojure.string :as str]
            [manor.clock :as clock]
            [manor.core.arrivals :as arrivals]
            [manor.core.calendar :as calendar]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.space :as space]
            [manor.core.visitors :as visitors]
            [manor.features.visits.judge :as judge]
            [manor.knowledge :as knowledge]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.world :as w])
  (:import (java.time LocalDate LocalDateTime LocalTime)
           (java.time.format DateTimeFormatter)
           (java.util Locale)))

(def default-config
  "Lead times are the shortest gap between sending an invitation and the
  guest being expected. A guest is kept in play from :wake-from on the
  visit's day, and no longer expected :lapse-hours after its time.
  :from-away-hours is added to an invitation's lead time when the guest is
  away (the letter and their journey). :house names the house in
  invitations; `install` takes it from the world file's :meta :name."
  {:lead-hours {:in-person 0 :messenger 1 :post 3}
   :from-away-hours 24
   :wake-from "06:00"
   :lapse-hours 3})

(def max-stay 200)
(def max-reason 300)

;; ---------------------------------------------------------------------------
;; Queries

(defn config [world] (get-in world [:state :visit-config]))
(defn visits [world] (get-in world [:state :visits] {}))
(defn visit [world id] (get (visits world) id))

(defn ordered-ids [world] (sort-by judge/visit-number (keys (visits world))))

(defn meeting-place [world] (get-in world [:state :meeting-place]))
(defn house
  "The house's name, from the visits config."
  [world]
  (:house (config world) "the house"))

(defn house-area
  "The meeting place's walking area: the carriage sweep and every room."
  [world]
  (if-let [place (meeting-place world)] (space/area world place) #{}))

(defn- now ^LocalDateTime [world] (clock/now world))

(defn newest-here
  "`guest`'s newest visit that is :here, or nil."
  [world guest]
  (last (filter #(and (= guest (:guest %)) (= :here (:status %))) (map #(visit world %) (ordered-ids world)))))

(def round-of
  "The first round starting at or after a time (manor.clock/round-of)."
  clock/round-of)

(defn- rounds-for-hours [world hours] (clock/rounds world (* 60 hours)))

(defn parse-time [date time]
  (try (LocalDateTime/of (LocalDate/parse (str date)) (LocalTime/parse (str time)))
       (catch Exception _ nil)))

(defn- fmt [pattern] (DateTimeFormatter/ofPattern pattern Locale/ENGLISH))
(defn when-label
  "\"Friday 21 October at 19:00\" for a visit's :at, in the world's setting."
  [world v]
  (clock/when-label world (LocalDateTime/parse (:at v))))

(defn agent-name [world id] (:name (w/agent world id) id))

(defn- awake-for?
  "Is visit `v` keeping its guest in play now: told, and from its :wake round
  until it arrives, then all the while it's :here?"
  [world v]
  (or (= :here (:status v))
      (and (= :scheduled (:status v)) (:told? v) (>= (:round world) (:wake v)))))

(defn keeps-awake?
  "Is a visit keeping `id` in play now? For a scenario's :hibernate: an
  invited guest in the world is kept out of hibernation all day from
  :wake-from (or the day before, for a visit too early to reach from
  then), once told, through the visit, until it ends or lapses."
  [world id]
  (boolean (some #(and (= id (:guest %)) (awake-for? world %)) (vals (visits world)))))

;; ---------------------------------------------------------------------------
;; Times

(defn- lead-minutes [world by]
  (long (Math/ceil (* 60 (get-in (config world) [:lead-hours by] 0)))))

(defn- away? [world id] (= :away (:status (w/agent world id))))

(defn- earliest
  "The earliest time a guest invited now `by` a channel can be expected, with
  :from-away-hours more for a guest who is away (`away?`)."
  ^LocalDateTime [world by away?]
  (.plusMinutes (now world) (+ (lead-minutes world by)
                               (if away? (long (* 60 (:from-away-hours (config world)))) 0))))

(defn- next-round-time
  "The time of the next round: the operator's only lead time."
  ^LocalDateTime [world]
  (clock/time-of (:clock world) (inc (:round world))))

(defn- journey-minutes
  "How long `guest` takes from where they are (or are going) to the house."
  [world guest]
  (let [a (w/agent world guest)
        from (or (:location a) (get-in a [:travel :to]))
        rounds (when (and from (meeting-place world)) (space/distance world from (meeting-place world)))]
    (clock/minutes world (or rounds 0))))

(defn- wake-round
  "From when a visit at `at` keeps `guest` in play: :wake-from on its day, or
  the day before if that leaves too little time to get there (their journey
  and an hour)."
  [world guest ^LocalDateTime at]
  (let [day (.atTime (.toLocalDate at) (LocalTime/parse (:wake-from (config world))))
        late? (.isBefore at (.plusMinutes day (+ (journey-minutes world guest) 60)))]
    (round-of (:clock world) (if late? (.minusDays day 1) day))))

;; ---------------------------------------------------------------------------
;; Calendar entries, owned by the visit

(defn- entry-id [v side] (str (:id v) "-" (name side)))

(defn- clip
  "`s` cut to the calendar's 600 characters."
  [s]
  (if (<= (count s) 600) s (str (subs s 0 599) "…")))

(defn- with-reason [s v] (str s (when (:reason v) (str " " (:reason v)))))

(defn- host-audience
  "Who the host side's entry is for: the inviter, or an arranged visit's known-to."
  [v]
  (if (:host v) #{(:host v)} (set (:known-to v))))

(defn- entry-events [world v side audience description]
  (when (and (:calendar world) (seq audience)
             (not (.isBefore (LocalDateTime/parse (:at v)) (now world))))
    (calendar/managed-command-events world :add {:id (entry-id v side) :at (:at v) :visible-to audience
                                                  :description (clip description)}
                                     :visits)))

(defn sent-for? [v] (= :sent-for (:by v)))

(defn- host-entry [world v]
  (entry-events world v :host (host-audience v)
                (with-reason (str (agent-name world (:guest v)) " (" (:guest v) ") "
                                  (if (:returning? v) "is coming back to " "is expected at ") (house world)
                                  (cond (sent-for? v) ", sent for by you: "
                                        (and (:host v) (not (:returning? v))) ", invited by you: "
                                        :else ": ")
                                  (:stay v) ".")
                  v)))

(defn- guest-entry [world v]
  (let [place (meeting-place world)
        where (str (house world) ", at the " (:name (space/location world place) place) " (" place ")")]
    (entry-events world v :guest #{(:guest v)}
                  (with-reason (cond (:returning? v) (str "You mean to come back to " where ": " (:stay v) ".")
                                     (sent-for? v) (str "You are wanted at " where ", sent for by " (agent-name world (:host v)) ": " (:stay v) ".")
                                     (:host v) (str "You are expected at " where ", invited by " (agent-name world (:host v)) ": " (:stay v) ".")
                                     :else (str "You mean to call at " where ": " (:stay v) "."))
                    v))))

(defn- cancelled-entries [world v]
  (for [side [:host :guest]
        :let [id (entry-id v side)
              entry (get-in world [:calendar :entries id])]
        :when (and entry (not= :cancelled (get-in entry [:lifecycle :status])))
        e (calendar/managed-command-events world :cancel {:id id} :visits)]
    e))

;; ---------------------------------------------------------------------------
;; Events

(defn apply-all [world events] (reduce w/apply-event world events))

(defn scheduled-events
  "The new visit's record, as an event seen by nobody, and the calendar entries due
  now: the host's at once, and the guest's if they're told now (`:deliver`
  is this round)."
  [world {:keys [guest at deliver known-to by via] :as spec}]
  (let [v (cond-> (merge (select-keys spec [:guest :host :by :via :stay :reason :bedroom :returning? :situation])
                         {:id (str "visit-" (inc (count (visits world))))
                          :at (str at) :arrive (round-of (:clock world) at) :deliver deliver
                          :wake (wake-round world guest at) :status :scheduled
                          ;; Someone away hears of it only if they come back before it's due.
                          :told? (and (<= deliver (:round world)) (w/active? world guest)
                                       (or (not (visitors/from-elsewhere? world guest))
                                           (= :in-person by) (= guest via) (= :returning by)))})
            (seq known-to) (assoc :known-to (set known-to)))
        scheduled {:type :visits/scheduled :visible-to :operator :data v}
        world' (w/apply-event world scheduled)]
    (vec (concat [scheduled] (host-entry world' v) (when (:told? v) (guest-entry world' v))))))

(defn status-event [type v] {:type type :visible-to :operator :data {:visit (:id v)}})

(defmethod w/apply-event :visits/scheduled [world {:keys [data]}]
  (assoc-in world [:state :visits (:id data)] data))
(defmethod w/apply-event :visits/delivered [world {:keys [data]}]
  (assoc-in world [:state :visits (:visit data) :told?] true))
(defmethod w/apply-event :visits/reminded [world {:keys [data]}]
  (assoc-in world [:state :visits (:visit data) :reminded?] true))
(defmethod w/apply-event :visits/arrived [world {:keys [round data]}]
  (update-in world [:state :visits (:visit data)]
             #(cond-> (assoc % :status :here :arrived round) (or (:at data) (:from-away? data)) (assoc :from-away? true))))
(doseq [[type status] {:visits/ended :ended :visits/lapsed :lapsed :visits/cancelled :cancelled}]
  (defmethod w/apply-event type [world {:keys [data]}]
    (assoc-in world [:state :visits (:visit data) :status] status)))

(defn- invitation-data [world v]
  (merge (select-keys v [:guest :host :via :stay :reason])
         {:visit (:id v) :house (house world) :expected (when-label world v)}))

(defn- invitation-text [{:keys [house expected stay reason]}]
  (str house " on " expected ": " stay "." (when reason (str " " reason))))

(defmethod n/describe :visits/invited [{:keys [data]} names]
  (str (n/who names (:host data)) " invites " (n/who names (:guest data)) " to " (invitation-text data)))
(defmethod n/describe :visits/posted [{:keys [data]} names]
  (str (n/who names (:host data)) " posts a letter."))
(defmethod n/describe :visits/entrusted [{:keys [data]} names]
  (str (n/who names (:host data)) " gives " (n/who names (:via data)) " a message for "
       (n/who names (:guest data)) ": an invitation to " (invitation-text data)))
(defmethod n/describe :visits/delivered [{:keys [data]} names]
  (cond (nil? (:host data)) (str "You mean to call at " (invitation-text data))
        (:via data) (str "A message comes from " (n/who names (:host data)) " (sent with " (n/who names (:via data))
                         "): you are invited to " (invitation-text data))
        :else (str "A letter comes from " (n/who names (:host data)) ": you are invited to " (invitation-text data))))
(defmethod n/describe :visits/reminded [{:keys [data]} names]
  (str "You have an engagement: " (:house data) " at " (n/at names (:arrive data))
       (when (:host data) (str " (" (n/who names (:host data)) "'s invitation)")) "."))
(defmethod n/describe :visits/scheduled [{:keys [data]} names]
  (str "Visit " (:id data) ": " (n/who names (:guest data)) " is expected at " (:at data)
       (cond
         (:returning? data) ", coming back as they said when they left"
         (= :sent-for (:by data)) (str ", sent for by " (n/who names (:host data)))
         (:host data)
         (str ", invited by " (n/who names (:host data)) " (" (name (:by data)) ")")
         :else (if (= :authored (:by data)) ", from the world file" (str ", arranged by the " (name (:by data)))))
       ": " (:stay data) "."))
(defmethod n/describe :visits/arrived [{:keys [data]} names]
  (let [{:keys [guest at known-as visitor? about]} data]
    (cond (nil? at) (str "The guest of " (:visit data) " has come.")
          visitor? (str "A visitor arrives at the " (n/place names at) ": " (n/who names guest) " (" guest ")"
                        (when known-as (str ", " known-as))
                        (when about (str ", sent for by " (n/who names (:host data)) " about this: " about)) ".")
          :else (str (n/who names guest) " (" guest ") arrives at the " (n/place names at) "."))))
(defmethod n/describe :visits/ended [{:keys [data]} _] (str (:visit data) " has ended: the guest has gone."))
(defmethod n/describe :visits/lapsed [{:keys [data]} _] (str (:visit data) " has lapsed: the guest didn't come."))
(defmethod n/describe :visits/cancelled [{:keys [data]} _] (str (:visit data) " is cancelled."))

(doseq [t [:visits/posted :visits/entrusted :visits/arrived]]
  (defmethod w/perceived-by t [_] :sight))
(defmethod w/perceived-by :visits/invited [_] :hearing)
(defmethod knowledge/subjects :visits/arrived [{:keys [data]}] (knowledge/typed :location [(:at data)]))
(defmethod w/done-to :visits/arrived [{:keys [data]}] [(:guest data)])

(defn- channel-event
  "What people see of the invitation being sent: the invitation itself (in
  person), a letter posted (no contents), or the message given to the messenger."
  [world actor v]
  (case (:by v)
    :in-person {:type :visits/invited :visible-to #{actor (:guest v)} :data (invitation-data world v)}
    :post {:type :visits/posted :visible-to (space/here world actor) :data {:visit (:id v) :host actor}}
    :messenger {:type :visits/entrusted :visible-to #{actor (:via v)} :data (invitation-data world v)}))

;; ---------------------------------------------------------------------------
;; The tick: before turns, a visit at a time in id order, each step on the
;; world the previous one left.

(defn- staying
  "A visit falling due while its guest is here from elsewhere already (come
  for another visit, this round or before) is :here at once, with no arrival
  and no letter, and its named bedroom is theirs."
  [world v]
  (when (and (= :scheduled (:status v)) (>= (:round world) (:arrive v))
             (w/active? world (:guest v)) (visitors/from-elsewhere? world (:guest v)))
    (cond-> [{:type :visits/arrived :visible-to :operator :data {:visit (:id v) :from-away? true}}]
      (:bedroom v) (conj (positions/bedroom-assigned (:guest v) (:bedroom v))))))

(defn- telling
  "A guest invited by post or messenger learns of it at :deliver, if they're
  about. One here from elsewhere isn't: the word went to where they live, and
  the visit is theirs when it falls due (`staying`)."
  [world v]
  (when (and (= :scheduled (:status v)) (not (:told? v)) (>= (:round world) (:deliver v))
             (w/active? world (:guest v)) (not (visitors/from-elsewhere? world (:guest v))))
    (into [{:type :visits/delivered :visible-to #{(:guest v)} :data (invitation-data world v)}]
          (guest-entry world v))))

(defn- reminding
  "When a visit first keeps a guest who has a routine in play, wake them if
  they're hibernating and remind them privately of the engagement."
  [world v]
  (let [guest (:guest v)
        busy (w/busy world guest)]
    (when (and (= :scheduled (:status v)) (not (:reminded? v)) (w/active? world guest)
               (seq (get-in world [:state :routines guest])) (awake-for? world v))
      (conj (if (and (:hibernating? busy) (not (:interrupted-by busy))) [(occupation/free world guest)] [])
            {:type :visits/reminded :visible-to #{guest}
             :data {:visit (:id v) :house (house world) :arrive (:arrive v) :host (:host v)}}))))

(defn- arriving
  "A told guest in the house's area, from an hour before the time, has come."
  [world v]
  (when (and (= :scheduled (:status v)) (:told? v) (w/active? world (:guest v))
             (contains? (house-area world) (space/location-of world (:guest v)))
             (>= (:round world) (- (:arrive v) (rounds-for-hours world 1))))
    [(status-event :visits/arrived v)]))

(defn- returning-situation
  "A short situation for someone sent for once, or a courier, arriving as
  a guest, in place of the one they came with before (\"…sent for you to
  come about…\"). Someone once of a household and dismissed (role :none)
  gets a plain one. Nil for anyone else, who keeps their own."
  [world guest]
  (let [c (visitors/contact-of world guest)
        [shop courier] (first (filter #(= guest (:agent-id (val %))) (sort-by key (get-in world [:state :couriers]))))
        lives (or (:lives (w/agent world guest)) (:based c) (get-in courier [:person :lives]))
        you (str "You are " (agent-name world guest) (when lives (str ", of " lives)))]
    (cond (and c (not (:local? c))) (str you ", " (:line c) ". You have been to " (house world) " before.")
          courier (str you "; you carry for the " (:name (space/location world shop) shop) ".")
          (= :none (:role (w/agent world guest))) (str you ". You have been to " (house world) " before."))))

(defn- coming
  "An away guest, once the visit is due, arrives at the meeting place, if
  there's room for another active person (else they wait): seen by those
  there, the host wherever they are, and themselves, and for a visit by
  :sent-for with what about. Their situation is the visit's own, if it has
  one (contacts gives it), else `returning-situation`; coming back when they
  said they would, they keep their own. Someone sent for who
  comes for the first time brings what was written for them
  (arrivals/first-arrival-events). The named bedroom is theirs."
  [scenario world v]
  (let [guest (:guest v)
        at (meeting-place world)]
    (when (and (= :scheduled (:status v)) (>= (:round world) (:arrive v)) (arrivals/can-arrive? world guest)
               (space/location world at) (arrivals/room-for-arrival? world))
      (let [{:keys [events]} (arrivals/arrival scenario world at {:id guest :visible-to :system
                                                               :situation (or (:situation v)
                                                                              (when-not (= :returning (:by v))
                                                                                (returning-situation world guest)))})
            events (into events (when-let [c (visitors/contact-of world guest)]
                                  (arrivals/first-arrival-events (apply-all world events) guest c)))]
        (cond-> (conj events {:type :visits/arrived
                              :visible-to (into (conj (space/present world at) guest) (remove nil?) [(:host v)])
                              :data (cond-> {:visit (:id v) :guest guest :at at
                                             :visitor? (not (positions/household-member? world guest))}
                                      (:known-as (w/agent world guest)) (assoc :known-as (:known-as (w/agent world guest)))
                                      (sent-for? v) (assoc :host (:host v) :about (:stay v)))})
          (:bedroom v) (conj (positions/bedroom-assigned guest (:bedroom v))))))))

(defn- ending
  "A guest from the village no longer in, or heading to, the house's area
  has gone home. A guest from elsewhere goes with `take-leave`, which ends
  the visit itself; here, only if they've gone some other way."
  [world v]
  (let [a (w/agent world (:guest v))
        area (house-area world)]
    (when (and (= :here (:status v))
               (not (and (= :active (:status a))
                         (or (:from-away? v)
                             (contains? area (:location a)) (contains? area (get-in a [:travel :to]))))))
      [(status-event :visits/ended v)])))

(defn- lapsing
  "A guest who is retired, or is about and hasn't come :lapse-hours after
  the time, isn't expected. An away guest waits to arrive instead."
  [world v]
  (let [status (:status (w/agent world (:guest v)))]
    (when (and (= :scheduled (:status v))
               (or (#{:retired :dead} status)
                   (and (= :active status)
                        (>= (:round world) (+ (:arrive v) (rounds-for-hours world (:lapse-hours (config world))))))))
      [(status-event :visits/lapsed v)])))

(defn- visit-steps [scenario world id]
  (reduce (fn [[world events] step]
            (let [evs (step world (visit world id))]
              [(apply-all world evs) (into events evs)]))
          [world []] [staying telling reminding arriving (partial coming scenario) ending lapsing]))

(defn tick
  "Every visit's events this round. `scenario` is for arrivals at the meeting place."
  [scenario world]
  (second (reduce (fn [[world events] id]
                    (let [[world evs] (visit-steps scenario world id)] [world (into events evs)]))
                  [world []] (ordered-ids world))))

;; ---------------------------------------------------------------------------
;; Checks

(defn guest-reason
  "Why `guest` can't be invited, or nil. Someone away can be: they come from
  elsewhere. Someone of the household can't while they're at home."
  [world guest]
  (let [a (w/agent world guest)]
    (cond (nil? a) (str "no one has the id " guest)
          (#{:retired :dead} (:status a)) (str (:name a) " cannot come")
          (and (= :active (:status a)) (positions/household-member? world guest)) (str (:name a) " lives here"))))

(defn- time-reason [world ^LocalDateTime earliest channel {:keys [date time]}]
  (let [at (parse-time date time)]
    (cond (nil? at) (prompts/render world "docs/visits/time-format.md"
                                         {:example-date (prompts/example-date world)})
          (.isBefore at earliest) (str channel "the earliest they can be here is " (.format earliest (fmt (str (clock/date-pattern world) ", HH:mm")))))))

(defn- text-reason
  "The action schema's limits on stay and reason, for a world file's
  authored visits, which aren't decoded by a schema."
  [{:keys [stay reason]}]
  (cond (not (and (string? stay) (<= 1 (count stay) max-stay)))
        (str "stay must be 1 to " max-stay " characters: how long, in your words (\"to dine\", \"a week\")")
        (and (some? reason) (not (and (string? reason) (<= 1 (count reason) max-reason))))
        (str "reason must be 1 to " max-reason " characters")))

(defn- bedroom-reason [world bedroom]
  (when (and bedroom (not (space/home-location? world bedroom)))
    "bedroom must be the id of an existing location in the household's home area; any room there may be assigned"))

(defn post-offices [world]
  (sort-by :id (filter #(contains? (:services %) :post-office) (vals (get-in world [:space :locations])))))

(defn- channel-reason
  "Why the invitation can't go `by` this channel. In person needs the guest
  here, which waits for the judge when they're described (`person`)."
  [world actor {:keys [by who via]}]
  (case by
    "in-person" (or (physical/speech-reason world actor)
                     (when who
                       (cond (not (space/together? world actor who))
                             (str (agent-name world who) " must be here with you to be invited in person; otherwise send it by post or messenger")
                             (physical/unconscious? world who) (str (agent-name world who) " is unconscious; revive them first")
                             :else (physical/hearing-reason world who))))
    "post" (when-not (contains? (:services (space/location world (space/location-of world actor))) :post-office)
             (str "go to a post office to send it by post"
                  (when-let [p (first (post-offices world))] (str ": " (:name p) " (" (:id p) ")"))))
    "messenger" (cond (str/blank? via) "name who carries the message with via: the id of someone here"
                      (= via actor) "you can't be your own messenger; invite them in person, by post, or give the message to someone here"
                      (not (and (w/active? world via) (space/together? world actor via)))
                      (str via " is not here to carry it"))))

(def ^:private channel-names {"in-person" "in person, " "post" "by post, " "messenger" "by messenger, "})

(defn invite-reason
  "Why `actor` can't send this invitation, or nil: structural checks only.
  For someone described (`person`), what can be checked before the judge
  says who they are; `resolved-reason` checks the rest."
  [world actor {:keys [by who person bedroom] :as args}]
  (or (when-not (config world) "visits are not enabled here")
      (cond (and who person) "give who (their id) or person (who they are, in your words), not both"
            (not (or who person)) "say whom you're inviting: who (their id) or person (who they are, in your words)")
      (when who
        (or (when (= who actor) "you can't invite yourself")
            (guest-reason world who)))
      (channel-reason world actor args)
      (time-reason world (earliest world (keyword by) (and who (away? world who))) (channel-names by) args)
      (bedroom-reason world bedroom)))

(defn- new-guest-reason
  "Why someone new from elsewhere, `fields` from the judge, can't be invited
  so, or nil: they can't be here to be asked in person, and they come from
  away. Checked before they're written."
  [world {:keys [by] :as args} fields]
  (or (when-not (get-in world [:state :positions :guest]) "this world has no :guest position for someone new")
      (when (= "in-person" by)
        (str (:name fields) " is not here to be invited in person; send it by post or messenger"))
      (time-reason world (earliest world (keyword by) true) (channel-names by) args)))

(defn- name-taken?
  "Is `person-name` someone's in the world already, other than the retired?"
  [world person-name]
  (some #(and (= person-name (:name %)) (not= :retired (:status %))) (w/agents-in-order world)))

(defn resolved-reason
  "Why `actor`'s invitation of someone described can't go, now the judge's
  `verdict` says who they are, or nil."
  [world actor args verdict]
  (cond (:impossible verdict) (:impossible verdict)
        (:existing verdict) (invite-reason world actor (-> args (dissoc :person) (assoc :who (:existing verdict))))
        (:new verdict) (or (new-guest-reason world args (:new verdict))
                           (when (name-taken? world (get-in verdict [:new :name]))
                             (str "someone called " (get-in verdict [:new :name]) " is in the world already; say more exactly whom you mean")))))

(defn- arranged-reason-from
  "Shared checks with a chosen lower time bound; authored visits allow past times."
  [world {:keys [who bedroom known-to] :as spec} earliest]
  (or (when-not (config world) "visits are not enabled in this run")
      (if who (guest-reason world who) "give who: the id of someone in the world")
      (text-reason spec)
      (time-reason world earliest "" spec)
      (bedroom-reason world bedroom)
      (when-let [bad (seq (remove #(w/agent world %) known-to))]
        (str "known-to must be character ids; unknown: " (str/join ", " bad)))))

(defn arranged-reason
  "Why the operator can't arrange this visit for `who`, an existing person,
  or nil. Its only lead time is the next round."
  [world spec]
  (arranged-reason-from world spec (next-round-time world)))

(defn cancel-reason [world id]
  (let [v (visit world id)]
    (cond (nil? v) (str "there is no visit " id)
          (not= :scheduled (:status v)) (str id " is " (name (:status v)) "; only a visit not yet begun can be cancelled"))))

;; ---------------------------------------------------------------------------
;; Making and cancelling visits

(defn muffled-invitation? [world actor args]
  (and (= "in-person" (:by args)) (physical/impeded? world actor :speech)))

(defn muffled-invitation [world actor guest]
  [{:type :person/muffled :actor actor :visible-to (if guest #{guest} (disj (space/here world actor) actor))
    :data {:sound :speech :at (space/location-of world actor)}}])

(defn invite-events
  "An invitation `actor` sends: the record, their calendar entry, and what's
  seen of it being sent. In person, or carried by the invitee themselves,
  the guest knows at once; otherwise at the end of the channel's lead time."
  [world actor {:keys [by who via date time stay reason bedroom] :as args}]
  (if (muffled-invitation? world actor args)
    (muffled-invitation world actor who)
    (let [by (keyword by)
          via (when (= :messenger by) via)
          deliver (if (or (= :in-person by) (= via who))
                    (:round world)
                    (round-of (:clock world) (earliest world by false)))
          scheduled (scheduled-events world {:guest who :host actor :by by :via via :at (parse-time date time)
                                             :deliver deliver :stay stay :reason reason :bedroom bedroom})]
      (into [(channel-event world actor (:data (first scheduled)))] scheduled))))

(defn sent-for-events
  "`actor` sends for `guest` (manor.features.contacts) `about` something,
  expected at the meeting place `at`: a visit by :sent-for with `about` as
  its stay. Someone about is told now and makes their own way, as an invited
  guest does; someone away arrives at the meeting place then, with
  `situation` (if given) as theirs."
  [world actor {:keys [guest about at situation]}]
  (scheduled-events world (cond-> {:guest guest :host actor :by :sent-for :at at :deliver (:round world) :stay about}
                            situation (assoc :situation situation))))

(defn arranged-events
  "A visit the operator or the world file (`source`) arranges for an existing person: if
  they're about, told at once with their calendar entry, so they come;
  guests already here from elsewhere and away guests are told nothing.
  The host's entry goes to `known-to` only (default nobody)."
  [world source {:keys [who date time stay reason bedroom known-to]}]
  (scheduled-events world {:guest who :host nil :by source :via nil :at (parse-time date time)
                           :deliver (:round world) :stay stay :reason reason :bedroom bedroom
                           :known-to known-to}))

(defn cancel-events [world id]
  (into [(status-event :visits/cancelled (visit world id))] (cancelled-entries world (visit world id))))

(defn operator-events
  "Events of the operator's schedule-visit, for an existing person (`who`).
  Throws with the reason if it can't be arranged."
  [world spec]
  (when-let [r (arranged-reason world spec)]
    (throw (ex-info r {:spec spec})))
  (arranged-events world :operator spec))

(defn operator-cancel-events
  "Events of the operator's cancel-visit. Throws with the reason if it can't be cancelled."
  [world id]
  (when-let [r (cancel-reason world id)] (throw (ex-info r {:id id})))
  (cancel-events world id))

(def ^:private authored-keys #{:who :date :time :stay :reason :bedroom :known-to})

(defn- authored-reason
  "Why the world file's visit `spec` can't be made at the start, or nil: an
  existing character's id in :who, no other keys than an arranged visit's,
  known-to a vector of ids; then the operator's checks, without
  their lead time (valid past visits are skipped after validation)."
  [world {:keys [who date time known-to] :as spec}]
  (let [at (parse-time date time)]
    (or (when-let [extra (seq (remove authored-keys (keys spec)))]
          (str "unknown keys " (str/join ", " (map pr-str extra)) "; a visit has " (str/join ", " (map pr-str (sort authored-keys)))))
        (when-not (string? who) ":who must be the id of a character in the world")
        (when-not (or (nil? known-to) (and (vector? known-to) (every? string? known-to)))
          ":known-to must be a vector of character ids")
        (arranged-reason-from world spec (or at (now world))))))

(defn authored-events
  "The world file's :visits, made at a fresh run's start (after the cast,
  away characters included, and the calendar): each the same record and
  events as the operator's (`arranged-events`), with no host and
  :by :authored, on the world the one before left. Throws with every
  problem, each naming its visit, if any is invalid. Valid visits before
  the final start time are skipped, with no catch-up. Load and branch
  replay these events instead."
  [world specs]
  (when-not (vector? specs) (throw (ex-info "the world file's :visits must be a vector" {:visits specs})))
  (let [[_ events problems]
        (reduce (fn [[world events problems] [i spec]]
                  (if-let [r (if (map? spec) (authored-reason world spec) "a visit must be a map")]
                    [world events (conj problems (str "visit " (inc i) (when (and (map? spec) (:who spec)) (str " (" (:who spec) ")")) ": " r))]
                    (if (.isBefore (parse-time (:date spec) (:time spec)) (now world))
                      [world events problems]
                      (let [evs (arranged-events world :authored spec)]
                        [(apply-all world evs) (into events evs) problems]))))
                [world [] []] (map-indexed vector specs))]
    (when (seq problems)
      (throw (ex-info (str "bad :visits in the world file:\n- " (str/join "\n- " problems)) {:problems problems})))
    events))
