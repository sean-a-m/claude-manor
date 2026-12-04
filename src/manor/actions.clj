(ns manor.actions
  "Actions are data. Each action becomes an LLM tool for the roles allowed
  to use it, and every call is decoded and validated in code before it can
  change anything.

  Action spec:
    {:name    :plant                        ; tool name
     :doc     \"Plant grain in your field.\"  ; string or (fn [world] text)
     :args    [:map [:grain pos-int?]]      ; malli schema (default [:map])
     :roles   #{:farmer} | :all             ; :all = every role
     :needs   :shop-clerk                   ; optional: a capability the agent's
                                            ; position must give (manor.core.positions)
     :leaves-occupation? true               ; optional: accepted while interrupted, it doesn't
                                            ; end the occupation (as carry-on doesn't)
     :kind    :final | :free | :act | :converse
     :handoff :react                        ; optional: the call's whole point is
                                            ; others' answers within the turn
                                            ; (its :react), so a turn mode that
                                            ; allows no :react handoff doesn't
                                            ; offer it (manor.engine.turn/offers?).
                                            ; An action whose :react is incidental
                                            ; leaves it out: it is offered
                                            ; everywhere, and where the mode allows
                                            ; no reactions nobody is asked
     :available? (fn [world actor]) => bool ; optional: offer the tool only when true
     :valid?  (fn [world actor args]) => nil or a reason string
     :effect  (fn [world actor args]) => [events]
     :admission :items/activity-check      ; optional final-action adjudicator:
                                            ; {:allowed true} or {:allowed false :reason text},
                                            ; checked before effects; failure also rejects
     :per-turn  1                           ; optional: accepted uses per turn, or
                                            ; (fn [world actor]) => n or nil (no limit)
     :limit-key :speech                     ; optional: actions with the same key
                                            ; share one :per-turn limit (default:
                                            ; the action's own :name)
     :hint    \"Ends your line.\"            ; optional: replaces the kind's hint
                                            ; in the tool description (a/query-hint
                                            ; for a free action that calls out for
                                            ; information)

     ;; any action, optional: what it does through the engine's services
     ;; (a bridge, an adjudicator, the decision model, the scene judge),
     ;; instead of an :effect (an action may keep an :effect for its plain
     ;; outcome, which its :run gives when it needs no service; the engine
     ;; runs the :run). The engine emits the returned :events (actor
     ;; filled in); services may emit their own records while it runs. A
     ;; thrown exception is a failed enquiry: an :adjudication/failed system
     ;; event, and the reply \"error: The enquiry failed; try again later.\"
     :run (fn [world actor args services]) => {:events [...] :result any}
     ;; services (manor.engine.resolve/services): :bridge (fn [bridge-id args]),
     ;; :adjudicate (fn [task-id args]), :decide (fn [who state questions ctx])
     ;; => checked answers, :recent (fn []), :events (fn []), :world (fn [])
     ;; (the live world, after a model call), and :judge-job
     ;; (fn [job work outcome-events-fn]) => {:verdict .. :failure .. :job ..
     ;; :work .. :events emitted}: the scene judge judges the job and its
     ;; outcome, (outcome-events-fn world judged), is applied at once

     ;; a :free action, optional: shorthand for a :run that calls one
     ;; bridge or adjudicator: the engine calls it (a :bridge/called event
     ;; the actor sees, the bridge's cost counted; an adjudicator's
     ;; :failure-reply on failure), then emits the :on-result events, made
     ;; on the world after the call. An :act uses :bridge and :on-result
     ;; too, once the operator approves.
     :bridge      :open-meteo/daily
     :bridge-args (fn [world actor args]) => bridge args
     :adjudicate  :shop/appraise            ; key in scenario :adjudicators
     :on-result   (fn [world actor args result]) => [events]

     ;; optional: the tool result. Without it: the call's result as JSON
     ;; when it has one, else \"ok\" (free) or \"done\" (turn-ending).
     ;; A string is sent as is, else JSON; `world` is the world after the call.
     :reply   (fn [world actor args]) => data            ; a plain :effect action
     ;; an action with :run, :react or the shorthand: `outcome` is
     ;; {:result r :events [stamped events emitted since the call began;
     ;; for the shorthand, its :on-result events]}
     ;; :reply (fn [world actor args outcome]) => data

     ;; any action, optional: who answers the call at once, within the
     ;; caller's turn (manor.engine.ask/run-reactions!), once it has
     ;; succeeded: askings, or nil for nobody. `events` are the run's
     ;; events from the call's start, then those the last answers made;
     ;; asked again after each round of answers until it gives none, so
     ;; it names people only for the events that call for them. An action
     ;; with :react gets the 4-argument :reply, with the outcome.
     :react (fn [world actor args result events])
            => [{:of id            ; who answers
                 :actions [...]    ; their answer tools, each :final
                 :closing text     ; the end of their request
                 :unanswered [events] ; if they give no answer
                 :mock {:tool ..}     ; the mock's answer, or (fn [ctx])
                 ;; optional: an answer may open a turn of their own.
                 ;; Once (begun? events-since-asked), their tools are
                 ;; these and their ordinary ones (no conversation or
                 ;; :handoff action), with the run's step limit. Free
                 ;; actions leave an interrupted occupation
                 ;; set aside; the turn-ending action that ends the answer
                 ;; ends it, unless it is carry-on or :leaves-occupation?
                 :turn {:begun? (fn [events]) :actions [...]}}] or nil

     ;; any action, optional: does this call end the turn? When an action
     ;; has :ends-turn?, it decides for each call after the call ran and
     ;; everyone named by :react has answered (`events` as :react's, from
     ;; the call's start); otherwise :kind decides (:final and :act end
     ;; it). A call that ends the turn is in the turn's :finals
     ;; (manor.engine.turn/handle-call). Give such an action :kind :final
     ;; so it is named among the turn-ending tools.
     :ends-turn? (fn [world actor args result events]) => bool

  Kinds:
    :final  the agent's action for the round; ends the turn
    :free   does not end the turn (notes, declining an offer, an enquiry
            whose result goes back to the agent)
    :act    a real-world bridge with side effects; ends the turn and waits
            for operator approval, then runs at the next round boundary
    :converse  a conversation the engine runs within the turn, with others
            present taking turns to speak (manor.core.conversation); free

  A check that fails replies \"rejected: <reason>\"; \"error: ...\" is for
  malformed arguments, an unknown tool and a failed enquiry."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [malli.core :as m]
            [malli.error :as me]
            [malli.json-schema :as mjs]
            [malli.transform :as mt]
            [manor.knowledge :as knowledge]
            [manor.prompts :as prompts]))

(def ^:private fn-or-string [:or :string fn?])

(def ^:private spec-map
  [:map
   [:name :keyword]
   [:doc fn-or-string]
   [:args {:optional true} [:fn {:error/message "should be a malli schema"} #(try (m/schema %) true (catch Exception _ false))]]
   [:roles {:optional true} [:or [:= :all] [:set :keyword]]]
   [:needs {:optional true} :keyword]
   [:leaves-occupation? {:optional true} :boolean]
   [:kind {:optional true} [:enum :final :free :act :converse]]
   [:handoff {:optional true} [:= :react]]
   [:available? {:optional true} fn?]
   [:valid? {:optional true} fn?]
   [:effect {:optional true} fn?]
   [:admission {:optional true} :keyword]
   [:per-turn {:optional true} [:or pos-int? fn?]]
   [:limit-key {:optional true} :keyword]
   [:hint {:optional true} fn-or-string]
   [:run {:optional true} fn?]
   [:bridge {:optional true} :keyword]
   [:bridge-args {:optional true} fn?]
   [:adjudicate {:optional true} :keyword]
   [:on-result {:optional true} fn?]
   [:reply {:optional true} fn?]
   [:react {:optional true} fn?]
   [:ends-turn? {:optional true} fn?]])

(def ^:private spec-keys (set (map first (m/children (m/schema spec-map)))))

(defn- unknown-keys [action] (remove #(or (qualified-keyword? %) (spec-keys %)) (keys action)))

(def spec-schema
  "An action spec, as the namespace docstring describes it, with the rules
  that join its keys. Closed: a key it doesn't know (misspelt or removed)
  fails, except a namespace-qualified one, a mechanic's own marker."
  [:and
   spec-map
   [:fn {:error/fn (fn [{:keys [value]} _] (str "unknown keys " (pr-str (vec (unknown-keys value)))))}
    #(empty? (unknown-keys %))]
   [:fn {:error/message "calls out one way only: :run, :bridge or :adjudicate"}
    #(>= 1 (count (filter % [:run :bridge :adjudicate])))]
   [:fn {:error/message ":bridge-args only with :bridge"}
    #(or (not (:bridge-args %)) (:bridge %))]
   [:fn {:error/message ":on-result only with the :bridge or :adjudicate shorthand, or on an :act"}
    #(or (not (:on-result %)) (:bridge %) (:adjudicate %) (= :act (:kind %)))]
   [:fn {:error/message "the :bridge or :adjudicate shorthand only on a :free or :act action"}
    #(or (not (or (:bridge %) (:adjudicate %))) (#{:free :act} (:kind %)))]
   [:fn {:error/message ":handoff :react needs a :react"}
    #(or (not (:handoff %)) (:react %))]])

(defn kind
  "The action's kind: :final unless it says otherwise."
  [action]
  (or (:kind action) :final))

(defn ends-turn?
  "Might a call of `action` end the turn, by its :kind? (An action with
  :ends-turn? decides each call after it ran, manor.engine.resolve/execute!.)"
  [action]
  (#{:final :act} (kind action)))

(defn calls-out?
  "Does `action` call out within the turn: a :run, or the :bridge or
  :adjudicate shorthand?"
  [action]
  (some? (or (:run action) (:bridge action) (:adjudicate action))))

(def query-hint
  "The :hint of a free action that returns information it calls out for."
  (prompts/doc "docs/hints/query.md"))

(defn limit-key
  "The key an action's :per-turn uses are counted under. Actions with the
  same :limit-key share one limit."
  [action]
  (or (:limit-key action) (:name action)))

(defn per-turn
  "How many times `actor` may use `action` in a turn now, or nil for no limit:
  its :per-turn, a number or a function of the world and actor."
  [action world actor]
  (let [n (:per-turn action)]
    (if (fn? n) (n world actor) n)))

(defn args-schema [action] (or (:args action) [:map]))

(defn allowed?
  "May an agent of `role`, whose position gives them `capabilities`, use
  `action`? Its :roles must admit the role, and its :needs, if it has one,
  must be one of the capabilities."
  ([action role] (allowed? action role #{}))
  ([action role capabilities]
   (let [roles (or (:roles action) :all)
         needs (:needs action)]
     (and (or (= roles :all) (contains? roles role))
          (or (nil? needs) (contains? (set capabilities) needs))))))

(defn merge-actions
  "Combine action lists; later lists override earlier ones by name. Each
  action keeps the place its name first had, so the order models see the
  tools in doesn't change from run to run."
  [& action-lists]
  (let [actions (apply concat action-lists)
        latest (into {} (map (juxt :name identity)) actions)]
    (map latest (distinct (map :name actions)))))

(defn for-role
  ([actions role] (for-role actions role #{}))
  ([actions role capabilities] (filter #(allowed? % role capabilities) actions)))

(defn available
  "Actions whose :available? check passes for `actor` right now. Unavailable
  actions are left out of the agent's tools for this model step. Actions with an
  :available? check come after those without, so a tool that comes and goes
  changes only the end of the tool list: what's before it stays the same, and
  the provider's prompt cache can reuse it."
  [actions world actor]
  (->> actions
       (filter #(if-let [f (:available? %)] (f world actor) true))
       (sort-by #(some? (:available? %)))))

(defn by-name [actions]
  (into {} (map (juxt (comp name :name) identity)) actions))

;; ---------------------------------------------------------------------------
;; Tools

(defn- kind-hint
  "What a tool's kind means for the turn, from docs/hints/."
  [world kind]
  (prompts/render world (str "docs/hints/" (name kind) ".md") {}))

(defn- tool-schema
  "The arguments schema as models see it. A string with an :advised-max
  leaves out its :max (still enforced on decoding), so the advised limit in
  the :doc is the only number they're told."
  [schema]
  (m/walk schema (m/schema-walker (fn [s]
                                    (if (and (= :string (m/type s)) (:advised-max (m/properties s)))
                                      (m/-update-properties s dissoc :max)
                                      s)))))

(def ^:private tool-parameters
  ;; Argument schemas are immutable and independent of the world. Compiling
  ;; them for every offered tool at every model step repeats the same work.
  (memoize (fn [schema] (mjs/transform (tool-schema schema)))))

(defn- per-turn-hint
  "The limit in a tool's description; one that depends on the actor isn't
  told there."
  [action world]
  (when-let [n (when (number? (:per-turn action)) (:per-turn action))]
    (str " " (if (= 1 n)
               (prompts/render world "docs/hints/once-per-turn.md" {})
               (prompts/render world "docs/hints/times-per-turn.md" {:n n})))))

(defn description
  "The action's doc in this world; a fixed string or a function of the world."
  [action world]
  (let [doc (:doc action)]
    (if (fn? doc) (doc world) doc)))

(defn- hint
  "The action's own :hint (a string or a function of the world, like :doc),
  or its kind's."
  [action world]
  (if-let [h (:hint action)]
    (if (fn? h) (h world) h)
    (kind-hint world (kind action))))

(defn ->tool
  "A model-facing tool, with its description rendered for this request's world.
  The one-argument arity uses the default setting for tooling without a run."
  ([action] (->tool action {}))
  ([action world]
   {:type "function"
    :function {:name (name (:name action))
               :description (str (description action world) " " (hint action world) (per-turn-hint action world))
               :parameters (tool-parameters (args-schema action))}}))

;; ---------------------------------------------------------------------------
;; Decoding and validation

(defn- parse-json-args [s]
  (cond
    (map? s) s
    (str/blank? s) {}
    :else (json/read-value s json/keyword-keys-object-mapper)))

(defn kebab-key
  "Models often rewrite parameter names as snake_case or camelCase. Also
  used for the names of aspects in the work judge's answers."
  [k]
  (-> (name k)
      (str/replace #"([a-z0-9])([A-Z])" "$1-$2")
      (str/replace "_" "-")
      str/lower-case
      keyword))

(defn- param-names [schema]
  (let [s (m/schema schema)]
    (when (= :map (m/type s))
      (map (comp name first) (m/children s)))))

(def ^:private decoder
  ;; Keys of nested maps are normalised too (a plan's rooms: connects_to),
  ;; before unknown keys are dropped; :map-of keys are data and stay as given.
  (mt/transformer (mt/key-transformer {:decode kebab-key}) mt/strip-extra-keys-transformer mt/json-transformer))

(defn- size-advice
  "For a string or collection outside its schema's :min/:max: how long it is
  and what to do about it. A schema may set :advised-max below :max, as the
  limit to tell the model (the rest is slack); oversize values are then
  advised down to it."
  [{:keys [schema value in]}]
  (let [{:keys [min max advised-max]} (m/properties schema)
        [n size fewer more] (cond (and (= :string (m/type schema)) (string? value))
                                [(count value) " is %d characters" "shorten it by" "lengthen it by"]
                                (and (#{:vector :sequential :set} (m/type schema)) (coll? value))
                                [(count value) " has %d items" "remove" "add"])
        field (str/join "." (map #(if (keyword? %) (name %) (str %)) in))]
    (when n
      (cond (and max (> n max))
            (let [limit (or advised-max max)]
              (str field (format size n) "; the limit is " limit " - " fewer " at least " (- n limit)))
            (and min (< n min))
            (str field (format size n) "; the minimum is " min " - " more " at least " (- min n))))))

(defn- explain-errors
  "Why `args` don't fit `schema`: size advice where it applies, malli's
  humanized errors for the rest."
  [schema args]
  (let [explanation (m/explain schema args)
        advice (map (juxt identity size-advice) (:errors explanation))
        others (vec (keep (fn [[e a]] (when-not a e)) advice))]
    (str/join "; " (concat (keep second advice)
                           (when (seq others)
                             [(pr-str (me/humanize (assoc explanation :errors others)))])))))

(defn decode-args
  "Decode raw tool arguments (a JSON string or a map) against the action's
  schema. Keys the schema doesn't declare are dropped (models invent them,
  especially for tools without parameters). Returns {:args args} or
  {:error reason}."
  [action raw]
  (try
    (let [schema (args-schema action)
          raw-args (update-keys (parse-json-args raw) kebab-key)
          args (m/decode schema raw-args decoder)
          ignored (remove (set (keys args)) (keys raw-args))]
      (if (m/validate schema args)
        {:args args}
        {:error (str "invalid arguments: " (explain-errors schema args)
                     "; expected parameters: " (str/join ", " (param-names schema))
                     (when (seq ignored) (str "; ignored unknown keys: " (str/join ", " (map name ignored)))))}))
    (catch Exception e
      {:error (str "could not parse arguments: " (ex-message e))})))

(defn check
  "Run the action's own precondition, first on the world as `actor` knows it
  (manor.knowledge/world-for), then on the world as it is; the first reason
  wins. So a hidden place or item the actor doesn't know reads as one that
  doesn't exist, and a check that needs the truth (an id that must be free)
  stays honest. Returns nil if allowed, else a reason."
  [action world actor args]
  (when-let [valid? (:valid? action)]
    (let [known (knowledge/world-for world actor)]
      (or (valid? known actor args)
          (when-not (identical? known world) (valid? world actor args))))))

(defn reply
  "The action's :reply for `actor`, made from `world` as they know it
  (manor.knowledge/world-for): what they are told back names only what
  they know of. `more` is the call's outcome, for a 4-argument :reply."
  [action world actor args & more]
  (apply (:reply action) (knowledge/world-for world actor) actor args more))

(defn effect-events
  "Events produced by a valid action, with :actor filled in."
  [action world actor args]
  (let [effect (or (:effect action) (constantly []))]
    (mapv #(cond-> % (not (contains? % :actor)) (assoc :actor actor))
          (effect world actor args))))
