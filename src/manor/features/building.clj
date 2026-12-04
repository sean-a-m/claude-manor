(ns manor.features.building
  "The household's money, plans and construction (the architect). All changes are events."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [manor.actions :as a]
            [manor.clock :as clock]
            [manor.format :as fmt]
            [manor.core.positions :as positions]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.settings :as settings]
            [manor.money :as money]
            [manor.core.payments :as payments]
            [manor.world :as w]))

(def fee-percent 10)
(def query-record-limit 600)

(defn read-price-list
  "An architect's price list, {:sizes [{:size :price :build-days}]} with
  prices in the pack's authored unit: a file path, or a classpath resource such as
  \"architect/prices-1904.edn\". A world file names it in :meta :architect-prices."
  [source]
  (let [f (io/file (str source))
        r (when-not (.exists f) (io/resource (str source)))]
    (when-not (or (.exists f) r)
      (throw (ex-info (str "no architect's price list " source " (looked for a file and a classpath resource)")
                      {:source source})))
    (edn/read-string (slurp (or r f)))))

(defn- price-list [world] (get-in world [:state :architect-prices]))
(defn- sizes [world] (mapv :size (:sizes (price-list world))))
(defn- price-for [price-sizes size] (first (filter #(= size (:size %)) price-sizes)))

(defn- loc-name [world id] (:name (space/location world id) id))
(defn- here [world actor] (space/location world (space/location-of world actor)))
(defn- work-in-progress [world] (first (get-in world [:state :works])))

(defn- floor-key
  "The house floor as a keyword, tolerating \"Ground floor\" as well as \"ground\"."
  [floor]
  (-> (if (keyword? floor) (name floor) (str floor))
      str/lower-case str/trim (str/replace #"\s*floor$" "") keyword))

(defn- plan [world id] (get-in world [:state :plans id]))
(defn- house
  "The rooms of the home area (manor.core.space/home-domain), which plans build onto."
  [world]
  (let [home (space/home-domain world)]
    (filter #(= home (:domain %)) (vals (get-in world [:space :locations])))))
(defn- floors [world] (set (remove #{nil :outside} (map :floor (house world)))))
(defn taken [world]
  (set (concat (keys (get-in world [:state :plans])) (keys (get-in world [:space :locations]))
               (map :room (get-in world [:state :works])))))
(defn fresh-id [base taken]
  (first (remove (set taken) (cons base (map #(str base "-" %) (iterate inc 2))))))

(defn- closed [world loc]
  (when-not (and (:hours loc) (clock/open-now? world (:hours loc)))
    (str "the " (:name loc) " is closed; it is open " (str/join "-" (:hours loc)))))

(defn office?
  "Is there an architect's office (a location with the :architect service)?
  Without one, the architect's actions aren't offered."
  [world]
  (some #(contains? (:services %) :architect) (vals (get-in world [:space :locations]))))

(defn office-reason [world actor]
  (let [loc (here world actor)]
    (if (contains? (:services loc) :architect)
      (closed world loc)
      (str "go to an architect's office first: "
           (str/join ", " (for [l (vals (get-in world [:space :locations]))
                                :when (contains? (:services l) :architect)]
                            (str (:name l) " (" (:id l) ")")))))))

;; Pure reducers. Monetary state is always integer base units.
(defmethod w/apply-event :building/consulted [world _] world)
(defmethod w/apply-event :building/prices-quoted [world _] world)
(defmethod w/apply-event :building/draft-refused [world _] world)
(defmethod w/apply-event :building/plan-refused [world _] world)
(defmethod w/apply-event :building/plans-drawn [world {:keys [data]}]
  (assoc-in world [:state :plans (get-in data [:plan :id])] (:plan data)))
(defmethod w/apply-event :building/plans-shown [world {:keys [data]}]
  (update-in world [:state :plans (:plan-id data) :holders] into (:to data)))
(defmethod w/apply-event :building/commissioned [world {:keys [data]}]
  (cond-> (-> world (update-in [:state :accounts (:account data)] - (:price data))
              (update-in [:state :works] conj (select-keys data [:plan-id :room :name :domain :due :connects-to :by])))
    (:payee data) (update-in [:state :accounts (:payee data)] (fnil + 0) (:fee data))))
(defmethod knowledge/subjects :building/plans-drawn [{:keys [data]}]
  (knowledge/typed :location (get-in data [:plan :connects-to])))
(doseq [t [:building/commissioned :building/works-completed]]
  (defmethod knowledge/subjects t [{:keys [data]}] (knowledge/typed :location (cons (:room data) (:connects-to data)))))
(defmethod w/apply-event :building/works-completed [world {:keys [data]}]
  (-> world (update-in [:state :works] #(vec (remove (fn [work] (= (:room data) (:room work))) %)))
      (update-in [:state :plans (:plan-id data)] assoc :built? true :room (:room data))))

(defn- clip [s] (subs s 0 (min query-record-limit (count s))))
(defn- beside [names ids] (str/join ", " (map #(n/place names %) ids)))
(defmethod n/describe :building/consulted [{:keys [actor data]} names]
  (str (n/who names actor) " consults the reference books about " (:query data) ": "
       (clip (str/join "; " (map #(str (:title %) ": " (:text %)) (:matches data))))))
(defmethod n/describe :building/prices-quoted [{:keys [actor data]} names]
  (str (n/who names actor) " receives the price list (prices in " (:authored-name (get names [:money])) "): " (clip (pr-str (:sizes data)))))
(defmethod n/describe :building/draft-refused [{:keys [data]} _]
  (str "The draft could not be stored: " (:reason data)))
(defmethod n/describe :building/plan-refused [{:keys [actor data]} names]
  (str (n/who names actor) " sees that the " (:name data) " can't be built as asked: " (:reason data)))
(defmethod n/describe :building/plans-drawn [{:keys [actor data]} names]
  (str (n/who names actor) " has plans drawn for " (get-in data [:plan :name])
       " (" (get-in data [:plan :id]) "), " (money/display (get names [:money]) (get-in data [:plan :price])) "; "
       (let [holders (sort (get-in data [:plan :holders]))]
         (str (str/join " and " (map #(n/who names %) holders))
              (if (next holders) " now hold them." " now holds them.")))))
(defmethod n/describe :building/plans-shown [{:keys [actor data]} names]
  (str (n/who names actor) " spreads out the plans for " (:plan-id data) " for the room to see."))
(defmethod n/describe :building/commissioned [{:keys [data]} names]
  (str (n/who names (:by data)) " commissions the " (:name data) ", beside "
       (beside names (:connects-to data)) "; completion " (n/at names (:due data)) ". "
       ;; everyone sees it; the architect's fee stays private (his purse)
       (payments/paid-line names {:amount (:price data) :account (:account data) :to "the architect's firm"
                                  :owed " for this room"})))
(defmethod n/describe :building/works-completed [{:keys [data]} names]
  (str "Builders finish the " (:name data) ", beside " (beside names (:connects-to data)) "."))

;; The offline bridge duplicates the small, deterministic server contract, not its I/O.
(defn- tidy [s] (str/trim (str/replace (str s) #"\s+" " ")))
(defn draft-stub [{:keys [house taken request prices]} _]
  (let [{:keys [name floor desc connects-to size]} request
        name (tidy name)
        quote (price-for prices size)
        rooms (set (map :id house))
        base (-> name str/lower-case (str/replace #"[^a-z0-9]+" "-") (str/replace #"^-|-$" ""))]
    (when (str/blank? name) (throw (ex-info "give the room a non-empty name" {})))
    (when-not quote (throw (ex-info (str "size must be one of: " (str/join ", " (map :size prices))) {})))
    (when-let [bad (first (remove rooms connects-to))]
      (throw (ex-info (str bad " is not in the house; use: " (str/join ", " (sort rooms))) {})))
    {:plan {:id (fresh-id (if (str/blank? base) "room" base) taken) :name name
            :floor (tidy (if (keyword? floor) (clojure.core/name floor) floor))
            :desc (tidy desc) :connects-to (vec connects-to)}
     :price (:price quote) :build-days (:build-days quote)}))

(def bridges
  {:architect/references {:doc "Search the architect's reference books"
                          :mcp {:server :architect :tool "consult_references"} :timeout-ms 20000 :max-chars 4000}
   :architect/draft {:doc "Draft a room and price it"
                     :mcp {:server :architect :tool "draft_plans"} :timeout-ms 20000 :max-chars 6000}})
(def mcp-servers {:architect {:command ["bb" "-m" "architect.server"] :cwd "mcp-servers/architect"}})
(def offline-stubs
  {:architect/references (fn [_ _] {:matches [{:source "offline" :title "Library"
                                              :text "A panelled library beside the study, with shelves and a quiet reading table."}]})
   :architect/draft draft-stub})

(def max-rooms "Rooms in one draw-plans scheme." 6)

(defn- plan-name-key [s] (str/lower-case (tidy s)))

(defn- room-refs
  "Each room's `connects-to` resolved: a house room id as it is, or the name of
  an earlier room of the scheme as {:earlier index}. A reference that is
  neither stays a string, for `draw-reason` to report."
  [world rooms]
  (let [house-ids (set (map :id (house world)))]
    (vec (map-indexed
          (fn [i room]
            (let [earlier (into {} (map-indexed (fn [j r] [(plan-name-key (:name r)) j]) (take i rooms)))]
              (mapv #(cond (contains? house-ids %) %
                           (contains? earlier (plan-name-key %)) {:earlier (earlier (plan-name-key %))}
                           :else {:unknown %})
                    (:connects-to room))))
          rooms))))

(defn draw-reason
  "Why the architect can't draw these plans now, or nil. Only an architect
  draws (the action `:needs :architect`), at an open office, for a client
  who is there with them. Each room of the scheme needs a size from the price
  list, a house floor, a name of its own and doors to rooms of the house or
  to earlier rooms of the scheme."
  [world actor {client :for rooms :rooms}]
  (or (office-reason world actor)
      (when-not (positions/capable? world actor :architect) "only the architect draws plans")
      (when-not (and (not= client actor) (w/active? world client) (space/together? world actor client))
        (str "the client " client " must be present in this office"))
      (when-not (apply distinct? (map (comp plan-name-key :name) rooms))
        "each room of the plan needs a name of its own")
      (first
       (for [[room refs] (map vector rooms (room-refs world rooms))
             :let [reason (or (when-not (price-for (:sizes (price-list world)) (:size room))
                                (str "size must be one of: " (str/join ", " (sizes world))))
                              (when-not (contains? (floors world) (floor-key (:floor room)))
                                (str "floor must be one of: " (str/join ", " (sort (map name (floors world))))))
                              (when-let [bad (some :unknown refs)]
                                (str bad " is neither a room of the house nor an earlier room of this plan; use a room id: "
                                     (str/join ", " (sort (map :id (house world))))
                                     ", or the name of a room listed before it in rooms")))]
             :when reason]
         (str (:name room) ": " reason)))))

(defn- house-rooms [world]
  (mapv (fn [l] {:id (:id l) :name (:name l) :floor (:floor l) :kind (:kind l)
                 :connects-to (mapv :to (filter #(zero? (:travel %)) (space/exits world (:id l))))})
        (sort-by :id (house world))))

(defn room-request
  "One room's request to the server, its connects-to resolved to `ids`
  (the scheme's rooms drafted so far)."
  [room refs ids]
  (-> (select-keys room [:name :floor :desc :size])
      (update :floor floor-key)
      (assoc :connects-to (mapv #(if (map? %) (ids (:earlier %)) %) refs))))

(defn draft-args
  "The server's arguments for a one-room plan, `args` being one room
  ({:name :floor :desc :connects-to :size}, house rooms only)."
  [world _ args]
  {:house (house-rooms world)
   :taken (vec (sort (taken world)))
   :prices (:sizes (price-list world))
   :request (room-request args (:connects-to args) [])})

(defn check-args
  "What the plan check sees: the house, and the scheme's rooms with their doors
  (a house room id, or the name of an earlier room of the scheme)."
  [world {:keys [rooms]}]
  {:house (house-rooms world)
   :rooms (mapv #(-> (select-keys % [:name :floor :desc :size :connects-to]) (update :floor floor-key)) rooms)})

(defn- short-text? [x max-length]
  (and (string? x) (not (str/blank? x)) (<= (count x) max-length)))

(defn draft-reason
  "Validate an entire untrusted one-room draft, including money and delay,
  before storing anything. `siblings` are the ids of the scheme's rooms
  drafted before it, which it may join and must not reuse."
  ([world room result] (draft-reason world room result #{}))
  ([world room result siblings]
   (let [p (:plan (when (map? result) result))
         quote (price-for (:sizes (price-list world)) (:size room))]
     (cond
       (not (map? p)) "expected a structured plan; ask for a fresh draft"
       (not (and (string? (:id p)) (re-matches #"[a-z0-9]+(?:-[a-z0-9]+)*" (:id p))
                 (not (contains? (taken world) (:id p))) (not (contains? siblings (:id p))))) "the draft needs a fresh kebab-case id"
       (not (short-text? (:name p) 60)) "the draft name must be 1–60 characters"
       (not (short-text? (:desc p) 600)) "the draft description must be 1–600 characters"
       (not (and (or (string? (:floor p)) (keyword? (:floor p)))
                 (contains? (floors world) (floor-key (:floor p))))) "the draft floor must be a house floor"
       (not (and (vector? (:connects-to p)) (<= 1 (count (:connects-to p)) 4)
                 (every? (into (set (map :id (house world))) siblings) (:connects-to p)))) "the draft must join 1–4 house rooms or earlier rooms of its plan"
       (not quote) "the draft needs a size from the price list"
       (not (and (integer? (:price result)) (pos? (:price result))
                 (integer? (:build-days result)) (pos? (:build-days result)))) (str "the draft needs positive integer " (:authored-name (money/spec world)) " and build days")))))

(defn- drawn-plan
  "The stored plan of a checked draft: one room, with `after`, the rooms of its
  scheme it joins, which must be built before it."
  [world actor client room result siblings]
  (-> (merge (select-keys (:plan result) [:id :name :floor :desc :connects-to])
             {:price (money/authored->units (money/spec world) (:price result)) :build-days (:build-days result)}
             {:size (:size room) :drawn-by actor :for client :holders (set [actor client])})
      (update :floor floor-key)
      (cond-> (some siblings (:connects-to (:plan result)))
        (assoc :after (filterv siblings (:connects-to (:plan result)))))))

(defn store-drafts
  "The events of a scheme's checked drafts, one :building/plans-drawn per
  room in order, or a single :building/draft-refused (nothing stored) when
  any draft is bad."
  [world actor {client :for rooms :rooms} results]
  (loop [[[room result] & more] (map vector rooms results), siblings #{}, events []]
    (if-not room
      events
      (if-let [reason (or (when (not= (count rooms) (count results)) "the drafts don't match the rooms asked for")
                          (draft-reason world room result siblings))]
        [{:type :building/draft-refused :visible-to #{actor} :data {:reason (str (:name room) ": " reason)}}]
        (recur more (conj siblings (get-in result [:plan :id]))
               (conj events {:type :building/plans-drawn :visible-to (set [actor client])
                             :data {:plan (drawn-plan world actor client room result siblings)}}))))))

(defn store-draft
  "The events of one checked one-room draft for `args` ({:for} and the room)."
  [world actor args result]
  (store-drafts world actor {:for (:for args) :rooms [args]} [result]))

(defn draw
  "`draw-plans`'s query: the plan check (manor.features.building.plan-check)
  allows or refuses the scheme, then, if allowed, the architect's server
  drafts its rooms in order, each seeing the rooms drafted
  before it as part of the house. {:refused reason}, {:drafts results} or
  {:error text} when the server refuses a room (nothing is stored)."
  [world _actor {:keys [rooms] :as args} {:keys [adjudicate bridge]}]
  (let [{:keys [allowed reason]} (adjudicate :building/plan-check (check-args world args))]
    (if-not allowed
      {:refused reason}
      (try
        {:drafts (reduce (fn [drafts [room refs]]
                           (let [ids (mapv #(get-in % [:plan :id]) drafts)
                                 earlier (map-indexed (fn [i d] {:id (ids i) :name (get-in d [:plan :name])
                                                                 :floor (floor-key (get-in d [:plan :floor])) :kind :room
                                                                 :connects-to (get-in d [:plan :connects-to])})
                                                      drafts)]
                             (conj drafts (bridge :architect/draft
                                                  {:house (into (house-rooms world) earlier)
                                                   :taken (vec (sort (into (taken world) ids)))
                                                   :prices (:sizes (price-list world))
                                                   :request (room-request room refs ids)}))))
                         [] (map vector rooms (room-refs world rooms)))}
        (catch clojure.lang.ExceptionInfo e {:error (ex-message e)})))))

(defn drawn-events
  "The events of `draw`'s result: the stored drafts, or the plan check's refusal."
  [world actor args {:keys [refused drafts error]}]
  (cond refused [{:type :building/plan-refused :visible-to #{actor}
                  :data {:name (str/join ", " (map :name (:rooms args))) :reason refused}}]
        error []
        :else (store-drafts world actor args drafts)))

(defn drawn-reply
  "What the architect is told: the refusal or the server's error, or the plans as drawn."
  [world _ _ {{:keys [refused error]} :result :keys [events]}]
  (cond refused (str "refused: " refused)
        error (str "error: " error)
        :else (str/join "\n" (map #(n/describe % (n/names world))
                                  (filter #(#{:building/plans-drawn :building/draft-refused} (:type %)) events)))))

(defn- unbuilt
  "The earlier rooms of its scheme that plan `p` joins and that aren't built yet."
  [world p]
  (remove #(:built? (plan world %)) (:after p)))

(defn- doors
  "The rooms plan `p` is built onto: house rooms as they are, earlier rooms of
  its scheme as the rooms built from them."
  [world p]
  (mapv #(if (some #{%} (:after p)) (:room (plan world %) %) %) (:connects-to p)))

(defn- held-reason [world actor id]
  (let [held (sort (keep #(when (contains? (:holders %) actor) (:id %)) (vals (get-in world [:state :plans]))))]
    (cond (not (plan world id))
          (str "there are no plans " id "; use a plan id from plans"
               (if (seq held) (str ": " (str/join ", " held)) " (you hold none)"))
          (not (contains? (:holders (plan world id)) actor))
          "you have not seen those plans; ask to have them shown to you")))

;; The architect's actions, offered only where there's an office (`office?`).
(def actions
  [{:name :consult-references :kind :free :hint a/query-hint :roles :all :available? (fn [world _] (office? world))
    :doc (prompts/doc "docs/architect/consult-references.md")
    :args [:map [:query [:string {:min 2 :max 200}]]]
    :valid? (fn [world actor _] (office-reason world actor))
    :bridge :architect/references :bridge-args (fn [_ _ args] (select-keys args [:query]))
    :on-result (fn [_ actor args result]
                 [{:type :building/consulted :visible-to #{actor} :data (assoc result :query (:query args))}])}
   {:name :price-list :kind :free :hint a/query-hint :roles :all :available? (fn [world _] (office? world))
    :doc (prompts/doc "docs/architect/price-list.md")
    :args [:map] :valid? (fn [world actor _] (office-reason world actor))
    :run (fn [world actor _ _]
           (let [prices (price-list world)]
             {:result prices
              :events [{:type :building/prices-quoted :visible-to #{actor} :data prices}]}))}
   {:name :draw-plans :kind :free :hint a/query-hint :roles :all :needs :architect :available? (fn [world _] (office? world))
    :doc (prompts/doc "docs/architect/draw-plans.md")
    :args [:map [:for :string]
           [:rooms [:vector {:min 1 :max max-rooms}
                    [:map [:name [:string {:min 1 :max 60}]] [:floor :string]
                     [:desc [:string {:min 1 :max 600}]] [:connects-to [:vector {:min 1 :max 4} :string]]
                     [:size [:string {:min 1 :max 40}]]]]]]
    :valid? draw-reason
    :run (fn [world actor args services]
           (let [result (draw world actor args services)]
             {:result result :events (drawn-events ((:world services)) actor args result)}))
    :reply drawn-reply}
   {:name :show-plans :kind :free :roles :all :available? (fn [world _] (office? world))
    :doc (prompts/doc "docs/architect/show-plans.md")
    :args [:map [:plan-id :string]]
    :valid? (fn [world actor {:keys [plan-id]}]
              (or (held-reason world actor plan-id)
                  (when (empty? (disj (space/here world actor) actor)) "someone else must be here to see the plans")))
    :effect (fn [world actor {:keys [plan-id]}]
              [{:type :building/plans-shown :visible-to (space/here world actor)
                :data {:plan-id plan-id :to (vec (sort (space/here world actor)))}}])}
   {:name :commission :kind :final :roles :all :available? (fn [world _] (office? world))
    :doc (prompts/doc "docs/architect/commission.md")
    :args [:map [:plan-id :string] [:from {:optional true} [:enum "household" "own"]]]
    :valid? (fn [world actor {:keys [plan-id from]}]
              (or (office-reason world actor) (held-reason world actor plan-id)
                  (when-let [missing (seq (unbuilt world (plan world plan-id)))]
                    (str "the " (:name (plan world plan-id)) " joins the " (str/join " and the " (map #(str (:name (plan world %)) " (" % ")") missing))
                         ", not built yet: commission " (if (next missing) "those" "that") " first"))
                  (when-let [work (work-in-progress world)]
                    (str "the " (:name work) " is already being built; it will be finished "
                         (clock/short-time world (:due work))
                         ". Only one room is built at a time: commission the "
                         (:name (plan world plan-id)) " then."))
                  (when-let [reason (money/spend-reason world actor from (:price (plan world plan-id)))]
                    (str "the " (:name (plan world plan-id)) " would cost " (money/display (money/spec world) (:price (plan world plan-id)))
                         "; " reason))))
    :effect (fn [world actor {:keys [plan-id from]}]
              (let [p (plan world plan-id) price (:price p)
                    delay (or (get-in world [:state :build-rounds]) (* (clock/rounds-per-day (:clock world)) (:build-days p)))
                    payee (when (positions/capable? world (:drawn-by p) :architect) (:drawn-by p))
                    ;; never a between record's id: a judge looks the place up among them
                    room (fresh-id plan-id (concat (keys (get-in world [:space :locations]))
                                                    (keys (get-in world [:space :between]))
                                                    (map :room (get-in world [:state :works]))))]
                [{:type :building/commissioned :visible-to :all
                  :data {:plan-id plan-id :room room :name (:name p) :domain (space/home-domain world) :by actor :price price
                         :account (money/account actor from)
                         :due (+ (:round world) delay) :fee (if payee (quot (* price fee-percent) 100) 0)
                         :payee payee :connects-to (doors world p)}}]))}])

(def construction
  {:name :construction
   :tick (fn [world _]
           (mapcat (fn [{:keys [plan-id room name domain due connects-to]}]
                     (when (<= due (:round world))
                       (let [p (plan world plan-id)]
                         (concat
                          [{:type :building/works-completed :visible-to :all
                            :data {:plan-id plan-id :room room :name name :domain domain :connects-to connects-to}}
                           {:type :space/location-added
                            :data {:location {:id room :name name :desc (:desc p) :domain domain
                                              :floor (:floor p) :kind :room
                                              :aspects {:cleanliness "new, smelling of plaster and paint"}}}}]
                          (for [to connects-to]
                            {:type :space/route-opened :data {:from room :to to :travel 0 :one-way? false}})))))
                   (get-in world [:state :works])))})

(defn observe [world id]
  (let [works (get-in world [:state :works])]
    (cond-> {:household {:funds (money/display (money/spec world) (get-in world [:state :accounts "household"]))}}
      (contains? (get-in world [:state :accounts]) id)
      (assoc :you {:purse (money/display (money/spec world) (get-in world [:state :accounts id]))})
      (seq works) (assoc :building (mapv (fn [work] {:name (:name work)
                                                    :beside (mapv #(loc-name world %) (:connects-to work))
                                                    :finish (clock/short-time world (:due work))}) works))
      true (assoc :plans (vec (for [p (sort-by :id (vals (get-in world [:state :plans])))
                                   :when (contains? (:holders p) id)]
                               (assoc (select-keys p [:id :name :size :floor :connects-to :after])
                                      :price (money/display (money/spec world) (:price p))
                                      :status (cond (some #(= (:id p) (:plan-id %)) works) "being built"
                                                    (:built? p) "built" :else "drawn"))))))))

(defn initial-state
  "Money, plans, works and the architect's price list at the start.
  `positions` say who is an architect; they have a zero account for fees
  unless the world gives them a starting :purse, in authored units."
  [wf agents positions opts]
  (let [spec (:money (settings/for-worldfile wf))]
    {:accounts (into {"household" (money/authored->units spec (get-in wf [:meta :starting-funds]))}
                     (for [a agents
                           :when (or (contains? a :purse)
                                     (contains? (get-in positions [(:role a) :capabilities]) :architect))]
                       [(fmt/slug (:name a)) (money/authored->units spec (:purse a 0))]))
     :architect-prices (some-> (get-in wf [:meta :architect-prices]) read-price-list)
     :plans {} :works [] :build-rounds (:build-rounds opts)}))

(defn- price-list-problems
  "What's wrong with the price list a world file names, or nil."
  [spec source]
  (let [{:keys [sizes] :as pl} (try (read-price-list source) (catch Exception e (ex-message e)))]
    (cond
      (string? pl) [pl]
      (not (and (vector? sizes) (seq sizes)
                (every? #(and (string? (:size %)) (not (str/blank? (:size %)))
                              (pos-int? (:price %)) (pos-int? (:build-days %))) sizes)
                (apply distinct? (map :size sizes))))
      [(str "price list " source " must be {:sizes [{:size \"small\" :price 200 :build-days 1} ...]}"
            " with distinct sizes and positive " (:authored-name spec) " and days")])))

(defn problems [{:keys [locations meta] :as wf}]
  (concat
   (for [a (:agents wf) :when (= "household" (fmt/slug (:name a)))]
     (str "agent " (pr-str (:name a)) ": household is reserved for the shared account; choose another name"))
   (when (some #(and (set? (:services %)) (contains? (:services %) :architect)) locations)
     (if-let [source (:architect-prices meta)]
       (price-list-problems (:money (settings/for-worldfile wf)) source)
       [":meta :architect-prices must name a price list, such as \"architect/prices-1904.edn\", when there is an architect's office"]))
   (when-not (and (integer? (:starting-funds meta)) (<= 0 (:starting-funds meta)))
     [(str ":meta :starting-funds must be non-negative integer " (:authored-name (:money (settings/for-worldfile wf))))])
   (for [loc locations :when (and (contains? loc :services)
                                  (not (and (set? (:services loc)) (every? keyword? (:services loc)))))]
     (str "location " (:id loc) ": :services must be a set of keywords"))
   (when (and (some #(and (set? (:services %)) (contains? (:services %) :architect)) locations)
              (not (some #(and (set? (:services %)) (contains? (:services %) :architect) (:hours %)) locations)))
     ["at least one architect service needs :hours"])))
