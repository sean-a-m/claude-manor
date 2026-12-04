(ns manor.engine.commands
  "Operator commands as data: what someone outside the simulation (the
  person at the REPL or the panel, or later a model acting as operator) may
  do to a run between rounds. Like an action, but with no actor and no
  role: nobody in the world does it.

  Command spec:
    {:name    :place                         ; the command's name
     :doc     \"Put someone at a place ...\"   ; short, for the operator
     :args    [:map [:id :string] [:to :string]] ; malli schema, decoded as
                                             ; actions' args are (manor.actions/decode-args)
     :problem (fn [world args]) => nil or a reason  ; optional, checked first
     :events  (fn [world args]) => [events]} ; may throw (ex-info reason) to refuse

  The built-in commands are `built-in`'s; a scenario adds its own in
  :commands, a vector of specs of the same shape (visits: :schedule-visit,
  :cancel-visit), which win over a built-in of the same name.
  `manor.engine/command!` runs one; `->tool` gives its tool form."
  (:require [malli.json-schema :as mjs]
            [malli.util :as mu]
            [manor.actions :as a]
            [manor.core.calendar :as calendar]
            [manor.core.physical.changes :as physical-changes]
            [manor.core.positions :as positions]
            [manor.core.space :as space]
            [manor.core.spawn :as spawn]
            [manor.core.worldfile :as worldfile]
            [manor.judging.place-review :as place-review]
            [manor.world :as w]))

(defn refuse
  "Throw the refusal `reason`: the command changes nothing."
  [reason]
  (throw (ex-info reason {:refused? true})))

(defn refusal?
  "Is `t` a command's refusal, thrown by `command-events`, rather than a fault?"
  [t]
  (boolean (:refused? (ex-data t))))

(defn- active-problem [world id]
  (when-not (w/active? world id) (str "no active participant with id " id)))

;; ---------------------------------------------------------------------------
;; People

(def ^:private spawn-args
  (-> (mu/dissoc worldfile/Agent :away?)
      (mu/dissoc :relations)
      (mu/dissoc :purse)
      (mu/merge [:map
                 [:name [:string {:min 1 :max 80}]]
                 [:controller {:optional true} [:enum :llm :human]]
                 [:bedroom {:optional true} :string]
                 [:household {:optional true} [:maybe :string]]
                 [:routine {:optional true} [:vector [:map [:from :string] [:at :string] [:doing :string]]]]])))

(defn- spawn-command [scenario]
  (let [max-agents (get-in scenario [:limits :max-agents] spawn/default-max-agents)]
    {:name :spawn
     :doc (str "Add a person to the world. role is their role or position; location their place (default: "
               "the role's start). The rest are optional, as a world file's agent has them; controller "
               "llm or human. Refused at the scenario's limit of active participants.")
     :args spawn-args
     :problem (fn [world {:keys [location]}]
                (cond (>= (count (w/active-agents world)) max-agents)
                      (str "the world is at its limit of " max-agents " active participants")
                      (and location (space/enabled? world) (nil? (space/location world location)))
                      (str "there is no location " location)))
     :events (fn [world spec] (spawn/spawn-events scenario world spec))}))

(def ^:private retire
  {:name :retire
   :doc "Take a person out of the world for good. Everyone sees them go."
   :args [:map [:id :string] [:reason {:optional true} [:string {:max 300}]]]
   :problem (fn [world {:keys [id]}] (active-problem world id))
   :events (fn [_ {:keys [id reason]}]
             [{:type :agent/retired :data (cond-> {:id id} (seq reason) (assoc :reason reason)) :visible-to :all}])})

(def ^:private update-agent
  {:name :update-agent
   :doc (str "Change a person's record directly, e.g. {\"controller\": \"human\"} or {\"model\": \"...\"} or "
             "{\"interface\": \"plain\"}. The changes are merged into the record as given; nobody sees it.")
   :args [:map [:id :string] [:changes [:map-of :keyword :any]]]
   :problem (fn [world {:keys [id]}] (when-not (w/agent world id) (str "no participant with id " id)))
   :events (fn [_ {:keys [id changes]}]
             ;; the values are open, so JSON's strings for the two keyword settings are read here
             (let [changes (reduce (fn [m k] (cond-> m (string? (get m k)) (update k keyword)))
                                   changes [:controller :interface])]
               [{:type :agent/updated :data {:id id :changes changes} :visible-to :operator}]))})

(def ^:private place
  {:name :place
   :doc "Put a person at a place at once (ending any journey). Those there see them arrive."
   :args [:map [:id :string] [:to :string]]
   :problem (fn [world {:keys [id to]}]
              (cond (not (w/agent world id)) (str "no participant with id " id)
                    (nil? (space/location world to)) (str "there is no location " to)))
   :events (fn [world {:keys [id to]}]
             [{:type :agent/placed :data {:id id :to to}
               :visible-to (conj (space/present world to) id)}])})

(def ^:private change-post
  {:name :change-post
   :doc (str "Put a person in the post of a position of this run; their role, brief and tools follow it. "
             "household defaults to that of their present post (null for none); terms are free text. "
             "Only they see it.")
   :args [:map [:id :string] [:position :keyword]
          [:household {:optional true} [:maybe :string]]
          [:terms {:optional true} [:string {:max 600}]]]
   :problem (fn [world {:keys [id position]}]
              (or (active-problem world id)
                  (when-not (contains? (get-in world [:state :positions]) position)
                    (str "no position " position " in this run"))))
   :events (fn [world {:keys [id position terms] :as args}]
             [(positions/post-changed world id position
                                      {:household (if (contains? args :household)
                                                    (:household args)
                                                    (:household (positions/post world id)))
                                       :terms terms
                                       :visible-to #{id}})])})

(defn- affliction
  "An afflict command's change as manor.core.physical.changes takes it."
  [{:keys [faculty impediment value died] :as args}]
  (cond faculty {:physical [(select-keys args [:faculty :level :cause :minutes])]}
        impediment {:impediments [{:key impediment :value (or value "")}]}
        died {:died died}
        :else (refuse "give faculty (with level), impediment or died")))

(def ^:private afflict
  {:name :afflict
   :doc (str "Change a person's physical state, with one of: faculty and level (e.g. movement disabled, "
             "with an optional cause; normal clears it; consciousness may take minutes until they come to), "
             "impediment and value (an empty or no value removes it), or died (a cause, or true). "
             "Those present who can see see it. If they're busy, they're interrupted by `by` (default: "
             "themselves), unless it knocks them out or kills them.")
   :args [:map [:id :string]
          [:faculty {:optional true} :keyword]
          [:level {:optional true} :keyword]
          [:cause {:optional true} [:string {:min 1 :max 200}]]
          [:minutes {:optional true} pos-int?]
          [:impediment {:optional true} :keyword]
          [:value {:optional true} :string]
          [:died {:optional true} [:or :boolean :string]]
          [:by {:optional true} :string]]
   :problem (fn [world {:keys [id] :as args}]
              (when-let [p (physical-changes/problem world id (affliction args))] (str "afflict: " p)))
   :events (fn [world {:keys [id by] :as args}]
             (physical-changes/change-events world id (affliction args) (or by id)))})

;; ---------------------------------------------------------------------------
;; The calendar

(def ^:private calendar-commands
  [{:name :add-calendar-entry
    :doc (str "Record an occasion in the calendar: id, date (all day) or at (a time), description and "
              "visible-to (character ids, or all; none means nobody in the world). Ids stay reserved.")
    :args calendar/Entry
    :events (fn [world entry] (calendar/command-events world :add entry))}
   {:name :update-calendar-entry
    :doc "Edit a calendar entry's fields. Setting date replaces at, and the other way round."
    :args (mu/required-keys (mu/optional-keys calendar/Entry) [:id])
    :events (fn [world changes] (calendar/command-events world :update changes))}
   {:name :cancel-calendar-entry
    :doc "Cancel a calendar entry."
    :args [:map [:id :string]]
    :events (fn [world {:keys [id]}] (calendar/command-events world :cancel {:id id}))}])

;; ---------------------------------------------------------------------------
;; The map

(def ^:private map-commands
  [{:name :add-location
    :doc "Add a place to the map, with no routes yet: id (lower-case letters, digits and hyphens), name, desc."
    :args [:map [:id :string] [:name :string] [:desc {:optional true} :string]]
    :problem space/add-location-problem
    :events (fn [_ args] [(space/location-added args)])}
   {:name :open-route
    :doc (str "Open a route between two places, both ways unless one-way; travel is in rounds (0 for next "
              "door; default: the route's present time, or 1). Those at either end see it.")
    :args [:map [:from :string] [:to :string] [:travel {:optional true} [:int {:min 0 :max 20}]]
           [:one-way {:optional true} :boolean]]
    :problem space/route-problem
    :events (fn [world args] [(space/route-opened world args)])}
   {:name :close-route
    :doc "Close the route between two places, both ways unless one-way. Those at either end see it."
    :args [:map [:from :string] [:to :string] [:one-way {:optional true} :boolean]]
    :problem space/close-route-problem
    :events (fn [world args] [(space/route-closed world args)])}])

(def ^:private review-place
  {:name :review-place
   :doc (str "Ask for a review of a place's description, detail and aspects as the next round starts, "
             "e.g. after changing it by hand; why is an optional note for the reviewer.")
   :args [:map [:place :string] [:why {:optional true} [:string {:max 300}]]]
   :problem (fn [world {:keys [place]}] (place-review/review-problem world place))
   :events (fn [_ {:keys [place why]}] [(place-review/review-requested place why)])})

;; ---------------------------------------------------------------------------
;; Bridge requests

(defn- pending-problem [world req-id]
  (when-not (get-in world [:pending-bridges req-id]) (str "no pending bridge request " req-id)))

(def ^:private bridge-commands
  [{:name :approve
    :doc "Approve a pending real-world bridge request; it runs as the next round starts."
    :args [:map [:req-id :string]]
    :problem (fn [world {:keys [req-id]}] (pending-problem world req-id))
    :events (fn [_ {:keys [req-id]}] [{:type :bridge/approved :data {:req-id req-id} :visible-to :operator}])}
   {:name :deny
    :doc "Deny a pending real-world bridge request. The one who asked is told."
    :args [:map [:req-id :string]]
    :problem (fn [world {:keys [req-id]}] (pending-problem world req-id))
    :events (fn [world {:keys [req-id]}]
              (let [{:keys [requester]} (get-in world [:pending-bridges req-id])]
                [{:type :bridge/denied :data {:req-id req-id}
                  :visible-to (if requester #{requester} :operator)}]))}])

;; ---------------------------------------------------------------------------
;; The registry

(defn built-in
  "The engine's own commands for `scenario`: the calendar's only with
  :calendar, `review-place` only where places are reviewed."
  [scenario]
  (concat [(spawn-command scenario) retire update-agent place change-post afflict]
          (when (:calendar scenario) calendar-commands)
          map-commands
          (when (place-review/enabled? scenario) [review-place])
          bridge-commands))

(defn all
  "Every command of a run of `scenario`: the built-in ones, then its
  :commands, which replace a built-in one of the same name."
  [scenario]
  (vec (a/merge-actions (built-in scenario) (:commands scenario))))

(defn by-name
  "The command called `command-name` (a keyword or string) among `commands`, or nil."
  [commands command-name]
  (first (filter #(= (name command-name) (name (:name %))) commands)))

(defn command-events
  "The events of running `command` with `raw` arguments (a map or a JSON
  string) on `world`: decoded as actions' are, then checked. Throws the
  refusal if the arguments don't fit or the command refuses."
  [command world raw]
  (let [{:keys [args error]} (a/decode-args command raw)]
    (when error (refuse error))
    (try
      (when-let [p (when-let [f (:problem command)] (f world args))] (refuse p))
      (vec ((:events command) world args))
      (catch clojure.lang.ExceptionInfo e
        (if (refusal? e) (throw e) (throw (ex-info (ex-message e) (assoc (ex-data e) :refused? true) e)))))))

(defn ->tool
  "`command` as a model-facing tool: its name, doc and the JSON schema of its arguments."
  [command]
  {:type "function"
   :function {:name (name (:name command))
              :description (:doc command)
              :parameters (mjs/transform (:args command))}})
