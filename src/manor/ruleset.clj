(ns manor.ruleset
  "The shared ruleset of the household scenarios (Claudeworth, its medium
  household, Ashby Lodge): every mechanic, composed in `scenario`. A scenario is
  its world file and its mock script:

    (ruleset/scenario {:name :claudeworth
                       :doc \"Claudeworth Manor, 1904: ...\"
                       :defaults {:world-file \"worlds/claudeworth.edn\"}
                       :mock-day \"worlds/claudeworth-day.edn\"})

  The world file holds the map, the clock, the agents with their personas
  and situations, the things there (:items, see manor.core.items), the
  setting (:meta :setting), its setting pack, and the positions they hold
  (see manor.core.positions). Briefs and tool docs say nothing a world
  file could make false. Areas are the locations' :domains. `walk` (free)
  goes anywhere in the current area; `travel` (a turn) goes to another area.
  `sleep` and `spend-time` occupy an agent for several rounds without turns;
  activities are judged when they end. `rouse` asks someone busy whether to
  stop. Run options: :leave-out leaves any of the world file's characters out
  of a run, by id. An agent with a :routine in the world
  file hibernates whenever nobody else is near (manor.ruleset.hibernation).

  Its parts, under ruleset/: places (areas and bedrooms), actions (walk,
  call, travel, sleep, rouse), views, hibernation, rules (the rules prompt,
  the judge brief and the briefs), init (the world file's checks, the
  starting state, holidays) and mock (the scripted mock policy)."
  (:require [manor.features.appointments :as appointments]
            [manor.features.building :as building]
            [manor.features.building.plan-check :as plan-check]
            [manor.features.contacts :as contacts]
            [manor.features.deliveries :as deliveries]
            [manor.judging.find-person :as find-person]
            [manor.core.custody :as custody]
            [manor.features.hiring :as hiring]
            [manor.core.payments :as payments]
            [manor.core.people :as people]
            [manor.core.positions :as positions]
            [manor.features.post :as post]
            [manor.features.shop :as shop]
            [manor.features.visits :as visits]
            [manor.features.works :as works]
            [manor.ruleset.actions :as actions]
            [manor.ruleset.hibernation :as hibernation]
            [manor.ruleset.init :as init]
            [manor.ruleset.mock :as mock]
            [manor.ruleset.rules :as rules]
            [manor.ruleset.views :as views]
            [manor.ruleset.scene :as scene]))

(defn- named [actions action-name] (first (filter #(= action-name (:name %)) actions)))

(defn- to-a-member
  "The `action-name` of `actions` for a line in a conversation, with the
  person its argument `k` names limited to the conversation's `members`:
  `refusal` otherwise."
  [actions action-name k refusal members]
  (update (named actions action-name) :valid?
          (fn [valid?]
            (fn [world actor args]
              (or (when-not (some #{(get args k)} members) refusal)
                  (valid? world actor args))))))

(defn speaking-actions
  "Tools for a line, before speaking: anyone can recommend someone to
  someone in the conversation, send for someone recommended to them, offer
  someone sent for in it a place, or accept or decline a place offered;
  anyone with a supply where they are (an open shop, a thing with a
  `for-sale` aspect; shop/supplies) can quote goods; the keeper of a shop
  that sends goods out can send goods up from it, open or not; a customer
  with quotes they can buy now (the seller with them and still able to sell
  from the quote's supply; shop/quotes-here) can buy; whoever keeps the post can dispatch what they
  were just handed; anyone can order a work to someone in it, or
  accept or decline one offered. The contacts tools are taken from `actions`,
  the scenario's actions (so `recommend` and `send-for` are the
  ones its turns offer); without it, contacts' own, as a scenario with no
  roles of its own would have them."
  ([world speaker conv] (speaking-actions (contacts/actions {}) world speaker conv))
  ([actions world speaker {:keys [members] :as conv}]
   (cond-> (into [(to-a-member actions :recommend :for "recommend to someone in this conversation" members)
                  (named actions :send-for)
                  (to-a-member actions :engage :who "offer a place to someone in this conversation" members)
                  (named actions :accept-place)
                  (named actions :decline-place)]
                 (works/speaking-actions world speaker conv))
     (not (shop/service-reason world speaker))
     (into (filter #(= :quote-goods (:name %)) shop/actions))
     (nil? (shop/sending-reason world speaker))
     (into (filter #(= :send-up (:name %)) shop/actions))
     (seq (shop/quotes-here world speaker))
     (into (filter #(= :buy (:name %)) shop/actions))
     (post/can-dispatch? world speaker)
     (conj post/action))))

(defn- speaking-actions-and-following
  "The scenario's :speaking-actions hook, over its `actions`:
  `speaking-actions` after `follow` and `follow-stop`, as anyone can start or
  stop following someone while they talk, so agreeing to come along takes
  them along; and `pay`, so money can change hands on a line."
  [actions]
  (fn [world speaker conv]
    (-> custody/actions (conj payments/action) (into (speaking-actions actions world speaker conv)))))

(def items
  "The items mechanic's settings: the nightly steward, the
  immediate `act-on`, the judge brief and the aspect keys judges may use."
  {:steward {:at "02:00" :idle-hours 4 :max-per-call 8}
   :act-on? true
   :judge-brief rules/judge-brief
   :aspect-keys {:cleanliness "how clean or dirty it is" :repair "damage, wear or needed repairs"
                 :state "its present condition, where no other key fits"
                 :amount "how much there is of a single thing"
                 :stock "a container's things not kept separately (containers only)"
                 :lacking "what a container has run out of (containers only)"
                 :dress "what a person is wearing, where it differs from usual"
                 :hair "how a person's hair is done, where it differs from usual"
                 :grime "dirt or stains on a person, where they show"}})

(def inner
  "Inner state: the keys judges may change, and how many are open at once."
  {:keys {:mood "their spirits and emotions now"
          :body "how their body is, as only they know it"
          :mind "what they're preoccupied with, anticipating or dreading"}
   :open 2})

(defn- mock-policy
  "The scripted policy for `mock-day`: a map, or a classpath EDN resource."
  [mock-day]
  (let [day (if (string? mock-day) (mock/read-day mock-day) (or mock-day {}))]
    (fn [ctx] (mock/scripted-policy day ctx))))

(defn- init-with-features
  "The scenario's :init: `base-init`, then hiring's starting state and the
  visits config. `scenario` is the ruleset's own map, before the features."
  [base-init scenario]
  (fn [opts]
    (let [result (update (base-init opts) :state merge (hiring/starting-state scenario))]
      (assoc-in result [:state :visit-config] (visits/starting-config scenario result opts)))))

(defn scenario
  "A full scenario on the ruleset: every action, judge, bridge and system,
  appointments among them (manor.features.appointments), with hiring,
  deliveries, visits, contacts and works composed in, in that order. `opts`:
  - :name, :doc, :defaults (its :world-file names the world)
  - :mock-day, a day for the scripted mock policy (a map, or a classpath EDN
    file such as \"worlds/claudeworth-day.edn\"); or :mock-policy, a policy
    of the scenario's own (manor.ruleset.mock/scripted-policy helps).
    Without either, everyone passes.
  - :mock-conversation, the mock's speaking turns (default: the initiator
    ends it, the others stay silent)
  - :calendar? false for no calendar: no holidays, and calendar entries in
    the world file are ignored
  Lodge has no calendar.

  The features' systems and actions that spawn people (deliveries' couriers,
  visits' guests, contacts' recommendations) are given `base`, the map
  before the features, for its roles, :on-spawn and :hibernate."
  [{:keys [name doc defaults mock-day mock-conversation calendar?]
    :or {calendar? true} :as opts}]
  (let [base (cond-> {:name name
                      :doc doc
                      :defaults defaults
                      :scene scene/hooks
                      :init (if calendar? (comp init/add-holidays init/init) init/init)
                      :agent-brief rules/agent-brief
                      :rules rules/rules
                      :on-spawn positions/starting-events
                      :items items
                      :inner inner
                      :relations {}
                      :exclude-actions #{:move :work-on}
                      :hibernate hibernation/hibernate
                      :reference views/reference
                      :observe views/observe
                      :mock-policy (or (:mock-policy opts) (mock-policy mock-day))}
               calendar? (assoc :calendar {:lookahead-days 30})
               mock-conversation (assoc :mock-conversation mock-conversation))
        actions (-> (vec (concat actions/actions [find-person/action payments/action post/action] custody/actions
                                 building/actions shop/actions appointments/actions
                                 ;; in place of the items mechanic's spend-time (merged by name, engine/all-actions)
                                 [hiring/spend-time]
                                 (visits/actions base)
                                 (contacts/actions base)
                                 works/actions))
                    ;; works done away leave with take-leave; then a taken person goes away
                    ;; with whoever takes leave (manor.core.custody)
                    (->> (mapv #(if (= :take-leave (:name %))
                                  (custody/leaving-along (works/wrap-take-leave %))
                                  %))))]
    (-> base
        (assoc :init (init-with-features (:init base) base)
               :actions actions
               :adjudicators (merge shop/adjudicators people/adjudicators appointments/adjudicators
                                    plan-check/adjudicators visits/adjudicators contacts/adjudicators
                                    works/adjudicators)
               :bridges (merge building/bridges people/bridges)
               :offline-stubs (merge building/offline-stubs people/offline-stubs)
               :mcp-servers (merge building/mcp-servers people/mcp-servers)
               :systems [building/construction (deliveries/system base) (visits/system base) works/system]
               :commands visits/commands
               :on-start [visits/authored-hook]
               :after-job [works/after-job]
               :early-reminder works/early-reminder
               :order-books deliveries/order-books
               ;; a line's tools are the turns' own
               :speaking-actions (speaking-actions-and-following actions))
        (update :items merge deliveries/items-hooks works/items-hooks)
        (cond-> calendar? (update-in [:calendar :managed] assoc
                                     :visits visits/calendar-owner
                                     :works works/calendar-owner)))))
