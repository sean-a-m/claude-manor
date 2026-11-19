(ns manor.mechanics.hiring
  "Hiring: the positions that can be filled, place offers and the post they
  lead to, the reputations people know each other by, and `spend-time`
  able to write a contact's character. `recommend`, `send-for`, `engage`
  and the answers are contacts' (manor.mechanics.contacts), on these parts.
  Making a new person is manor.mechanics.people; arriving, leaving and
  coming back are manor.mechanics.arrivals.
  I/O runs through the engine's composed-query services; reducers never call out."
  (:require [clojure.string :as str]
            [manor.actions :as a]
            [manor.mechanics.items.actions :as item-actions]
            [manor.mechanics.people :as people]
            [manor.mechanics.positions :as positions]
            [manor.mechanics.space :as space]
            [manor.mechanics.spawn :as spawn]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(defmethod w/apply-event :people/reputation-known [world {:keys [actor data]}]
  (assoc-in world [:state :reputations actor (:id data)] (:reputation data)))
(defmethod w/apply-event :people/offered [world {:keys [data]}]
  (assoc-in world [:state :place-offers (:who data)] data))
(defmethod w/apply-event :people/offer-closed [world {:keys [data]}]
  (update-in world [:state :place-offers] dissoc (:who data)))

(def ^:private not-posts
  "Catalogue positions nobody is hired for: no post at all, the GM, a
  visitor (manor.mechanics.visits) and a caller sent for
  (manor.mechanics.contacts). Recommend and engage refuse them, and
  `reference` doesn't list them."
  #{:none :gm :guest :caller})

(defn not-a-post-reason
  "Why `position` can't be filled by hiring, or nil."
  [world position]
  (let [position (keyword position)]
    (cond (not (get-in world [:state :positions position])) "use a position id from the catalogue"
          (= :guest position) "guest is not a post; use the id of a position to fill"
          (not-posts position) "name a character's position to fill")))

(defn recipient-reason
  "Why `actor` can't recommend anyone to `for`, or nil: they must be someone
  else, here. Shared with contacts (manor.mechanics.contacts). The refusal
  for naming oneself says both ways out, since both mistakes are made: the
  one asked names themselves, and the one who wants someone asks nobody. It
  names no argument, so it reads the same to every audience."
  [world actor for]
  (cond
    (= actor for) "a recommendation is made to someone else here, never to yourself: if someone here asked you whether you know of anyone, recommend to them; if it is you who wants someone, ask a person here whether they know of anyone, and they make the recommendation"
    (not (and (w/active? world for) (not= :gm (:role (w/agent world for)))
              (space/together? world actor for))) "the person asking must be here"))

(defn- known-reading
  "A known basic reading or written circumstance, not a stock behaviour.
  Old event records may still carry descriptor maps; preserve their narration."
  [t]
  (cond
    (string? t) t
    (:text t) (:text t)
    (:axis t) (str (str/capitalize (name (:axis t))) ": " (name (:level t))
                   " (" (people/axis-measures (keyword (:axis t))) ").")
    ;; Faculty readings are only in old event records.
    (:faculty t) (str (:faculty t) ": " (name (:size t)) ".")))

(defmethod n/describe :people/reputation-known [{:keys [data]} _]
  (let [r (:reputation data)]
    (str (:acquaintance r) " " (str/join " " (map known-reading (mapcat val (:knows r)))))))

(defn offer-terms-reason
  "Why `actor` can't offer `who` this place, whoever `who` is, or nil:
  not oneself, a catalogue position, a bedroom in the home area. Shared
  with contacts."
  [world actor {:keys [who position bedroom]}]
  (or (when (= actor who) "you cannot offer yourself a place")
      (when-let [r (not-a-post-reason world position)]
        (if (= :guest (keyword position)) r "use a position id from the catalogue"))
      (when (and bedroom (not (space/home-location? world bedroom)))
        "bedroom must name an existing location in the household's home area; any room there may be assigned")))

(defn- offerer-reason
  "Why `actor` can't answer their offer now: its offerer isn't here."
  [world actor]
  (let [offer (get-in world [:state :place-offers actor])]
    (when-not (and (w/active? world (:employer offer)) (space/together? world actor (:employer offer)))
      (str (:name (w/agent world (:employer offer))) " (" (:employer offer) ") made the offer and must be present to hear your answer. "
           "Use find-person and walk to them, or ask them to come to you; once together, accept-place to take the place or decline-place to refuse it."))))

(defn answer-reason
  "Why `actor` can't answer their offer, given why they aren't someone who
  may be offered one (`unplaced-reason`, nil if they are), or nil. Shared
  with contacts."
  [world actor unplaced-reason]
  (or (when-not (get-in world [:state :place-offers actor]) "nobody has offered you a place")
      unplaced-reason
      (offerer-reason world actor)))

(defn place-taken
  "`actor` takes the place they were offered: the post, the offer closed,
  their situation and any bedroom. Contacts adds the end of their visit."
  [world actor {:keys [conditions]}]
  (let [{:keys [position household terms bedroom employer]} (get-in world [:state :place-offers actor])
        audience #{actor employer}]
    (cond-> [(positions/post-changed world actor position {:household household :terms terms :conditions conditions
                                                           :employer employer :visible-to audience})
             {:type :people/offer-closed :visible-to :system :data {:who actor}}
             {:type :agent/updated :visible-to :system
              :data {:id actor :changes {:situation (str "You have taken the " (name position) " place with "
                                                         (:name (w/agent world employer)) ". Your post records the agreed terms.")}}}]
      bedroom (conj (assoc (positions/bedroom-assigned actor bedroom) :visible-to audience)))))

(defmethod n/describe :people/offered [{:keys [data]} names]
  (str (n/who names (:employer data)) " offers " (n/who names (:who data)) " the " (name (:position data))
       " place" (when (:terms data) (str ": " (:terms data)))
       ". Answer with accept-place (optional conditions) or decline-place while together; you may discuss a different offer. "
       "The offerer must stay with them until they answer; making the offer in a conversation with them lets them accept there."))
(defmethod n/describe :people/declined [{:keys [actor data]} names]
  (str (n/who names actor) " declines the place" (when (:reason data) (str ": " (:reason data))) "."))

(def text-arg [:string {:min 1 :max 1000}])

(defn reference
  "What everyone may need and that rarely changes: the meeting place and the
  positions (anyone may be asked to recommend someone for one). For a
  scenario's :reference, where the prompt cache can reuse it."
  [world]
  {:meeting-place (get-in world [:state :meeting-place])
   :positions (mapv (fn [[id p]] {:id id :title (:title p) :sleeps (:sleeps p)})
                    (sort-by key (apply dissoc (get-in world [:state :positions]) not-posts)))})

(defn observe
  "The viewer's reputations and agreements, never raw records. The meeting
  place and positions are in `reference`; the people they've been told of
  are contacts' (manor.mechanics.contacts/add-to-view)."
  [world id]
  {:reputations (get-in world [:state :reputations id] {})
   :place-offers (filterv (fn [offer] (or (= id (:who offer)) (= id (:employer offer))))
                          (vals (get-in world [:state :place-offers])))
   :posts (into {} (filter (fn [[who post]] (or (= who id) (= id (:employer post))))
                           (get-in world [:state :posts])))})

(defn reference-activity
  "An ordinary writing job may name a contact the writer knows of (a
  character for someone sent for a place). Snapshot only the writer's
  knowledge, never the contact's record, for the scene judge; what's made
  carries the contact's id as its :contact-id. Contacts live in
  [:state :contacts] (manor.mechanics.contacts, which requires this)."
  [spec]
  (let [contact (fn [world args] (when-let [id (not-empty (:contact args))] (get-in world [:state :contacts id])))]
    (-> spec
        (update :doc (fn [doc]
                       (fn [world]
                         (str (a/description {:doc doc} world) " "
                              (prompts/render world "docs/hiring/spend-time-contact.md" {})))))
        (update :args conj [:contact {:optional true} :string])
        (assoc :valid? (fn [world actor args]
                         (or ((:valid? spec) world actor args)
                             (when (not-empty (:contact args))
                               (when-not (contains? (:known-to (contact world args)) actor)
                                 "you must know of that contact through a recommendation before writing their character"))))
               :effect (fn [world actor args]
                         (let [c (contact world args)
                               reference (when c {:contact-id (:id c) :name (:name c) :line (:line c)
                                                  :reputation (get-in world [:state :reputations actor (:id c)])})]
                           (mapv #(if (and reference (= :item/work-begun (:type %)))
                                    (-> % (assoc :visible-to :system) (assoc-in [:data :reference] reference)) %)
                                 ((:effect spec) world actor args))))))))

(defn install
  "Add hiring's shared state to a scenario: the cap on active people for
  arrivals, whether people new from elsewhere bring first-arrival belongings
  (an items-enabled scenario), and `spend-time` able to write a contact's
  character. People arrive at the meeting place, which the scenario's :init
  puts at [:state :meeting-place] (manor.ruleset reads it from the world
  file's :meta :meeting-place)."
  [scenario]
  (let [init (:init scenario)]
    (-> scenario
        (assoc :init (fn [opts]
                       (update (init opts) :state merge
                               {:hiring-max-agents (get-in scenario [:limits :max-agents] spawn/default-max-agents)
                                ;; An items-enabled scenario may have no actual items yet.
                                :hiring-belongings? (boolean (:items scenario))})))
        (cond-> (:items scenario)
          (update :actions (fn [actions]
                             (conj (vec (remove #(= :spend-time (:name %)) actions))
                                   (reference-activity (first (filter #(= :spend-time (:name %)) (item-actions/actions)))))))))))
