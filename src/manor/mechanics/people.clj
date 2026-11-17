(ns manor.mechanics.people
  "People: the people server's base records (mcp-servers/people), the
  writer that turns basic readings into circumstances and character prose,
  and `roll-cast!`, which refreshes a world file's cast.

  A person knows all their traits; others learn only selected knowledge. On an agent
  (and in a world file) they are:

    :sex :female
    :persona \"...\"                 ; polished: the traits made concrete
    :manner \"...\"                  ; how they come across to a stranger
    :temperament {:openness :high :conscientiousness :average ...}   ; the Big Five
    :faculties {\"Acquisitiveness\" :large \"Cautiousness\" :small ...}  ; one per group
    :circumstances [\"Your mother lives in another parish and expects your letters.\"]

  A public :appearance describes only what a stranger can see, and always.
  The polish may also give the person starting :goals (manor.mechanics.goals),
  the aims they hold, and :aspects (manor.mechanics.items), how they look
  just now unlike their appearance.
  The agent knows all its traits; a recommender may know a sampled subset. The
  polish is one narrow checked model call, like the shop's appraiser; the server makes no
  model calls and has no key."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.pprint :as pp]
            [clojure.string :as str]
            [jsonista.core :as json]
            [malli.json-schema :as mjs]
            [manor.actions :as a]
            [manor.io.llm :as llm]
            [manor.io.mcp :as mcp]
            [manor.io.worldfile :as worldfile]
            [manor.mechanics.adjudication :as adjudication]
            [manor.mechanics.goals :as goals]
            [manor.mechanics.items :as items]
            [manor.mechanics.items.belongings :as belongings]
            [manor.mechanics.positions :as positions]
            [manor.prompts :as prompts]
            [manor.settings :as settings]))

(def mcp-servers {:people {:command ["bb" "-m" "people.server"] :cwd "mcp-servers/people"}})

(def axes [:openness :conscientiousness :extraversion :agreeableness :neuroticism])

;; ---------------------------------------------------------------------------
;; Traits

(defn traits
  "The trait keys an agent carries, from basic readings and written circumstances.
  Legacy circumstance maps remain readable when loading/replaying old candidates."
  [record]
  {:sex (keyword (:sex record))
   :temperament (into (array-map) (map (juxt (comp keyword :axis) (comp keyword :level))) (:temperament record))
   :faculties (into (array-map) (map (juxt :faculty (comp keyword :size))) (:faculties record))
   :circumstances (mapv #(if (string? %) % (:label %)) (:circumstances record))})

;; What each term means, read from the people server's own data files (static
;; data), so there's one source.
(def ^:private server-data #(edn/read-string (slurp (str "mcp-servers/people/" %))))

(def axis-measures
  "Big Five axis -> what it measures: {:openness \"curiosity, ...\"}."
  (into {} (map (juxt :axis :measures)) (:axes (server-data "temperament.edn"))))

(def faculty-means
  "Faculty -> what the reading measures: {\"Alimentiveness\" \"appetite for food\"}."
  (into {} (for [g (:groups (server-data "faculties.edn")) f (:faculties g)] [(:faculty f) (:means f)])))

(def ^:private faculty-group
  "Faculty -> its group: {\"Alimentiveness\" \"Propensities\"}."
  (into {} (for [g (:groups (server-data "faculties.edn")) f (:faculties g)] [(:faculty f) (:group g)])))

(defn record-traits
  "An agent's world-file :temperament and :faculties in the people server's
  record form, the inverse of `traits` for those two keys."
  [{:keys [temperament faculties]}]
  {:temperament (mapv (fn [[axis level]] {:axis (name axis) :level (name level)}) temperament)
   :faculties (mapv (fn [[faculty size]] {:group (faculty-group faculty) :faculty faculty :size (name size)})
                    faculties)})

(defn base-record
  "Only basic identity and trait readings may reach the character writer.
  Strip legacy descriptors, circumstances and prose, including from mock context.
  Definitions come from the shared data, never a prior character's interpretation."
  [record]
  (-> (select-keys record [:name :age :sex :position :origin :lives :candidate-home])
      (assoc :temperament (mapv (fn [{:keys [axis] :as t}]
                                 (assoc (select-keys t [:axis :level])
                                        :measures (axis-measures (keyword axis))))
                               (:temperament record))
             :faculties (mapv (fn [{:keys [faculty] :as f}]
                               (assoc (select-keys f [:group :faculty :size])
                                      :means (faculty-means faculty)))
                             (:faculties record)))))

(defn- reading
  "\"- Openness: average (curiosity, ...)\": a term, its level and what it means."
  [term level meaning]
  (str "- " term ": " (name level) (when meaning (str " (" meaning ")"))))

(defn nature
  "An agent's own traits for their prompt, one reading a line, each term with
  what it means, or nil if they have none."
  [{:keys [temperament faculties circumstances]}]
  (let [sections (cond-> []
                   (seq temperament)
                   (conj (str/join "\n" (cons "Temperament:"
                                              (for [[axis level] temperament]
                                                (reading (str/capitalize (name axis)) level (axis-measures axis))))))
                   (seq faculties)
                   (conj (str/join "\n" (cons "Faculties:"
                                              (for [[faculty size] faculties]
                                                (reading faculty size (faculty-means faculty))))))
                   (seq circumstances)
                   (conj (str/join "\n" (cons "Circumstances:" (map #(str "- " %) circumstances)))))]
    (when (seq sections)
      (str "### Your nature (known only to you)\n" (str/join "\n" sections)))))

;; ---------------------------------------------------------------------------
;; The polish: a base record (plus the setting, the position, any authored
;; notes and earlier goals) -> {:circumstances :persona :manner :appearance},
;; with :goals and :aspects when it gives them, checked before storage.

(def max-circumstance 480)
(def max-persona 1200)
;; The persona length the model is asked for. It overshoots a stated limit,
;; so it is asked for less than code accepts.
(def advised-persona 900)
(def max-manner 400)
(def advised-appearance 400)
(def max-appearance 600)
;; Starting goals and aspects: optional, and few.
(def max-goals 3)
(def max-polish-aspects 2)

(def polish-schema
  [:map
   [:circumstances [:vector {:min 1 :max 2} [:string {:min 1 :max max-circumstance}]]]
   [:persona [:string {:min 1 :max max-persona :json-schema/maxLength advised-persona}]]
   [:manner [:string {:min 1 :max max-manner}]]
   [:appearance [:string {:min 1 :max max-appearance :json-schema/maxLength advised-appearance}]]
   [:goals {:optional true} [:vector {:max max-goals} [:string {:min 1 :max 300 :json-schema/maxLength goals/goal-limit}]]]
   [:aspects {:optional true} [:vector {:max max-polish-aspects}
                               [:map [:key :string] [:value [:string {:min 1 :max items/max-aspect :json-schema/maxLength items/advised-aspect}]]]]]])

(defn- answer-schema [belongings-mode]
  (cond-> polish-schema
    (= :first-arrival belongings-mode) (conj [:belongings belongings/schema])))

(defn instructions
  ([world] (instructions world nil))
  ([world belongings-mode]
   (prompts/render world "writers/persona.md"
                  {:max-circumstance max-circumstance :advised-persona advised-persona :max-persona max-persona
                   :max-manner max-manner :advised-appearance advised-appearance :max-appearance max-appearance
                   :max-goals max-goals :goal-limit goals/goal-limit
                   :max-aspects max-polish-aspects :advised-aspect items/advised-aspect
                   :belongings (if (= :first-arrival belongings-mode)
                                 (prompts/render world "writers/belongings.md"
                                                 {:max-roots belongings/max-roots :max-objects belongings/max-objects
                                                  :max-name items/max-name :max-desc items/max-desc
                                                  :max-item-aspects items/max-aspects :max-aspect items/max-aspect
                                                  :setting-guidance (prompts/render world "writers/belongings-setting.md" {})})
                                 "Do not supply belongings. Background and appearance grant no items.")})))

(defn- answer-aspects
  "The polish's aspects list ([{:key :value}]) as a person's aspects map, or nil."
  [entries]
  (not-empty (into {} (for [{k :key v :value} entries]
                        [(keyword (str/trim k)) (str/trim v)]))))

(defn- checked-polish
  "Raw tool arguments -> character prose and one or two circumstances, trimmed,
  with any :goals and :aspects, or {:error}. Basic traits stay from input;
  circumstances come from this answer. Only structure is checked (counts,
  lengths, nothing blank, aspect keys): point of view, wording and what an
  appearance may say are left to the instructions and to review, never to
  phrase or pattern checks (AGENTS.md)."
  [belongings-mode arrival-context raw]
  (let [enabled? (= :first-arrival belongings-mode)
        ;; Nested tool argument names get the same normalisation as top-level ones.
        raw (if enabled?
              (try
                (let [parsed (if (map? raw) raw (json/read-value raw json/keyword-keys-object-mapper))
                      parsed (update-keys parsed a/kebab-key)]
                  (cond-> parsed (contains? parsed :belongings) (update :belongings belongings/normalise-arguments)))
                (catch Exception _ raw))
              raw)
        {:keys [args error]} (a/decode-args {:args (answer-schema belongings-mode)} raw)
        belongings-problem (when (and enabled? (not error))
                             (belongings/problem (:belongings args) (= :sent-for (:kind arrival-context))))
        {:keys [persona manner appearance circumstances goals aspects] :as answer}
        (when-not error
          (cond-> (-> (select-keys args [:persona :manner :appearance])
                      (update-vals str/trim)
                      (assoc :circumstances (mapv str/trim (:circumstances args))))
            (seq (:goals args)) (assoc :goals (mapv str/trim (:goals args)))
            (seq (:aspects args)) (assoc :aspects (answer-aspects (:aspects args)))
            enabled? (assoc :belongings (:belongings args))))]
    (cond
      error {:error error}
      (some str/blank? (concat [persona manner appearance] circumstances goals))
      {:error "give non-blank circumstances, persona, manner, appearance and goals"}
      (and aspects (items/aspects-problem aspects))
      {:error (str "aspects: each key a word of lower-case letters and hyphens (dress, hands), each value a short phrase, no key twice: "
                   (items/aspects-problem aspects))}
      belongings-problem {:error belongings-problem}
      :else (cond-> answer enabled? (update :belongings belongings/descriptions)))))

(defn check-polish
  "The checked polish of `record`, with optional explicit arrival context."
  ([record response] (check-polish record {} response))
  ([_ {:keys [belongings-mode arrival-context]} response]
   (adjudication/answer "polish" response (partial checked-polish belongings-mode arrival-context))))

(defn polish-request
  "The polish call for one person. Only the setting, the position, the base
  record, any authored notes and any earlier goals (`goals`, to keep those
  that still fit) reach the model. Explicit :belongings-mode :first-arrival
  also supplies :arrival-context and requires a checked belongings answer."
  ([input] (polish-request {} input))
  ([world {:keys [setting position record notes goals belongings-mode arrival-context]}]
  (let [record (base-record record)
        data (cond-> {:setting setting :position position :record record}
               (not (str/blank? notes)) (assoc :notes notes)
               (seq goals) (assoc :goals (vec goals))
               (= :first-arrival belongings-mode) (assoc :belongings-mode belongings-mode :arrival-context arrival-context))]
    {:messages [{:role "system" :content (instructions world belongings-mode)}
                {:role "user" :content (json/write-value-as-string data)}]
     :tools [{:type "function"
              :function {:name "polish"
                         :description (prompts/render world "judges/tools/polish.md"
                                                      {:belongings (if (= :first-arrival belongings-mode)
                                                                     " Required belongings: ordinary first-arrival objects, including [] when none."
                                                                     "")})
                         :parameters (mjs/transform (answer-schema belongings-mode))}}]
     :ctx (cond-> {:role :adjudicator :task :people/polish :record record}
            (= :first-arrival belongings-mode) (assoc :belongings-mode belongings-mode :arrival-context arrival-context))
     :check #(check-polish record {:belongings-mode belongings-mode :arrival-context arrival-context} %)})))

(defn mock-seller?
  "Does a line say its person sells (\"market gardener selling vegetables\")?
  The mock polish and the mock recommendation judge share this rule: a
  mock's, not a reading of prose."
  [line]
  (boolean (and line (re-find #"(?i)\bsell" line))))

(defn- mock-belongings
  "The mock's first-arrival things, by the arrival context's line: someone
  seeking a place (or a line the mock can't place) brings a box with a
  written character, marked as their reference when sent for; someone who
  sells (`mock-seller?`), a basket with a `for-sale` aspect of what the line
  says; anyone else, a bag of tools. A substring rule is fine here: it's a
  mock, not a judge."
  [{:keys [kind line]}]
  (cond
    (or (str/blank? line) (str/includes? (str/lower-case line) "seeking a place"))
    [{:name "Travelling box" :desc "A small worn wooden box." :container :closed
      :aspects {:stock "spare linen and a few mending things"}
      :contents [(cond-> {:name "Written character" :desc "A signed character from a former employer."}
                   (= :sent-for kind) (assoc :reference? true))]}]
    (mock-seller? line)
    (let [goods (str "Fresh goods of a " line ", a few pounds of each.")]
      [{:name "Market basket" :desc "A deep wicker basket with a cloth over it."
        :aspects {:for-sale (subs goods 0 (min items/max-aspect (count goods)))}}])
    :else
    [{:name "Tool bag" :desc "A stout canvas bag with leather handles." :container :closed
      :aspects {:stock "rags, a tin of grease and a few small fittings"}
      :contents [{:name "Spanner" :desc "A heavy adjustable spanner."}
                 {:name "Hammer" :desc "A small hammer with a worn ash handle."}]}]))

(defn mock-polish
  "A free deterministic fixture for tests and --mock, not a production writer.
  It reads basic levels, never stock descriptors. Circumstances and visible prose
  are plain fixtures; real characters are written by the model."
  [{:keys [record belongings-mode arrival-context]}]
  (let [persona (str "You are the " (:position record) ". "
                     (str/join "; " (map #(str (:axis %) ": " (:level %)) (:temperament record))))]
    {:tool :polish
     :args (cond-> {:circumstances ["Has a cousin living some way off."]
                    :persona (subs persona 0 (min max-persona (count persona)))
                    :manner "You seem civil and plain to strangers."
                    :appearance "A slight figure in plain, well-worn clothes, standing with shoulders drawn back."}
             (= :first-arrival belongings-mode)
             (assoc :belongings (mock-belongings arrival-context)))}))

(defn visible-record
  "The only input allowed to the runtime appearance writer. Small senses
  are physical facts; no temperament, history, manner or private prose."
  [record]
  (assoc (select-keys record [:age :sex :position])
         :small-senses (mapv :faculty (filter #(and (= "small" (name (:size %)))
                                                    (#{"Feeling" "Taste" "Smell" "Hearing" "Sight"} (:faculty %)))
                                              (:faculties record)))))

(def appearance-schema [:map [:appearance [:string {:min 1 :max max-appearance}]]])

(defn appearance-request
  "Write a runtime person's public appearance from a whitelisted record."
  ([record] (appearance-request {} record))
  ([world record]
  (let [visible (visible-record record)]
    {:messages [{:role "system" :content (prompts/render world "writers/appearance.md" {:advised-appearance advised-appearance :max-appearance max-appearance})}
                {:role "user" :content (json/write-value-as-string visible)}]
     :tools [{:type "function" :function {:name "appearance" :description (prompts/render world "judges/tools/appearance.md" {})
                                         :parameters (mjs/transform appearance-schema)}}]
     :ctx {:record visible}
     :check #(adjudication/answer "appearance" %
               (fn [raw]
                 (let [{:keys [args error]} (a/decode-args {:args appearance-schema} raw)]
                   (cond error {:error error}
                         (str/blank? (:appearance args)) {:error "appearance must not be blank"}
                         :else (update args :appearance str/trim)))))})))

(defn- conj-reply
  "Add the model's reply, unless it has neither content nor tool calls
  (providers reject such a message; see manor.engine)."
  [messages {:keys [content tool_calls] :as message}]
  (if (or (not (str/blank? content)) (seq tool_calls)) (conj messages message) messages))

(defn polish!
  "Make the polish call for `input` (see `polish-request`) with `llm`, with
  one correction attempt. `opts` gives :model, :max-tokens, :reasoning and
  :tool-choice, plus optional :provider and :max-cost. Returns a :polish containing circumstances,
  persona, manner and appearance, and any goals and aspects, or {:failure reason},
  with :calls (each call's messages, response and replies) and :cost (USD)."
  [llm opts input]
  (let [{:keys [messages tools ctx check]} (polish-request (:world opts {}) input)
        cost-of #(reduce + 0 (keep (comp :cost :usage :response) %))]
    (loop [messages messages, attempt 0, calls []]
      (if (and (:max-cost opts) (>= (cost-of calls) (:max-cost opts)))
        {:failure "The character-writing cost limit has been reached." :calls calls :cost (cost-of calls)}
        (let [request (merge (select-keys opts [:model :max-tokens :reasoning :tool-choice :provider])
                             {:messages messages :tools tools})
              response (llm/complete llm (assoc request :ctx (assoc ctx :step attempt)))
              {:keys [verdict error replies]} (check response)
              calls (conj calls {:messages messages :response (dissoc response :message) :replies replies})
              done #(assoc % :calls calls :cost (cost-of calls))]
          (cond
            verdict (done {:polish verdict})
            (zero? attempt) (recur (into (conj-reply messages (:message response)) replies) 1 calls)
            :else (done {:failure (str "a second bad answer: " error)})))))))

;; ---------------------------------------------------------------------------
;; Rolling a world file's cast

(defn- world-file-path
  "A world file to write: a path, or a classpath resource name such as
  \"worlds/claudeworth.edn\" found under resources/."
  [path]
  (let [f (io/file path)]
    (cond (.exists f) f
          (.exists (io/file "resources" path)) (io/file "resources" path)
          :else (throw (ex-info (str "no world file " path) {:path path})))))

(defn dataset
  "The people server's data set for a setting pack (its people.edn's
  :dataset), such as \"england-1900\"."
  [pack]
  (get-in pack [:people :dataset]))

(defn generate-args
  "The people server's generate_people request for one new holder of
  `position-id`, whose catalogue entry is `entry`, from the server's data set
  `dataset` (the setting's, by the function `dataset`): its ages unless
  `ages` ([youngest oldest]) is given, and its sex unless `sex` is."
  [position-id entry {:keys [dataset sex ages seed taken-names]}]
  (let [sex (or sex (:sex entry))
        ages (or ages (:ages entry))]
    (cond-> {:position (name position-id) :count 1 :setting dataset
             :seed seed :taken-names (vec taken-names)}
      ages (assoc :ages ages)
      sex (assoc :sex (name sex)))))

(defn- roll-one
  "Roll and polish one agent of the world file `wf`, whose positions are
  `table`. Returns what happened, with the :edits to write if it worked."
  [conn llm opts wf table {agent-name :name :keys [role sex situation goals] :as agent} seed]
  (let [entry (get table role)
        position (or (some-> (:title entry) str/lower-case) (str/replace (name role) "-" " "))
        args (generate-args role entry {:dataset (dataset (settings/for-worldfile wf))
                                        :sex sex :seed (str seed "/" agent-name)
                                        :taken-names (map :name (:agents wf))})
        record (cond-> (-> (mcp/call-tool conn "generate_people" args 20000) :value :people first)
                 (:keep-traits? opts) (merge (record-traits agent))
                 true base-record)
        ;; Keep identity and the world's existing home, not old descriptions.
        ;; Age, origin and all traits come from the freshly generated record.
        authored (-> record (assoc :name agent-name) (dissoc :lives))
        ;; The authored :situation is the one thing the author wrote about this
        ;; person, so the polish is told it as notes (see `instructions`): the
        ;; persona and circumstances must fit it. Old descriptions still don't.
        ;; Earlier :goals go too: the author may have written some, and the
        ;; polish keeps those that fit the person it writes.
        result (try (polish! llm (assoc opts :world {:state {:setting-pack (settings/for-worldfile wf)}}) {:setting (get-in wf [:meta :setting])
                                       :position position
                                       :record authored
                                       :notes situation
                                       :goals goals})
                    (catch Exception e {:failure (str "the polish call failed: " (ex-message e))}))
        record (cond-> record (:polish result) (assoc :circumstances (get-in result [:polish :circumstances])))
        t (traits record)]
    (cond-> {:name agent-name :args args :record record :cost (:cost result) :calls (:calls result)}
      (:failure result) (assoc :failure (:failure result))
      (:polish result) (assoc :edits (concat [[:persona (get-in result [:polish :persona])]]
                                             [[:manner (get-in result [:polish :manner])]
                                              [:appearance (get-in result [:polish :appearance])]
                                              [:sex (:sex t)]
                                              [:temperament (:temperament t)]
                                              [:faculties (:faculties t)]
                                              [:circumstances (:circumstances t)]]
                                             (for [k [:aspects :goals]
                                                   :let [v (get-in result [:polish k])]
                                                   :when v]
                                               [k v]))
                              :dropped (remove #(contains? (:polish result) %) [:aspects :goals])))))

(defn roll-cast!
  "Roll every agent in the world file at `path` afresh with the people
  server, have the polish write each a persona, and write the results into
  the file in place (comments and layout kept), for review with git diff.

  Basic traits are rolled and circumstances written; nothing is pinned. Names, sex (or the position's
  default), positions, situations and other setup stay. Age and origin come
  from the new record; the world's homes stay, so generated :lives is omitted.
  No previous persona, sketch, manner, appearance, aspects or traits reach the polish;
  the agent's :situation does, as the polish's notes, so the person written
  fits what the scenario says about them, and so do their :goals, of which
  the polish keeps those that fit. The polish's :goals and :aspects replace
  the old ones, and an agent it gives none loses theirs.
  A successful roll removes any legacy :sketch rather than preserving it.

  opts: :llm (a manor.io.llm/LLM), :model, :max-tokens, :reasoning,
  :tool-choice, :max-cost (checked before each model call across the cast),
  :seed (fresh UUID by default; pass a seed to reproduce basic traits),
  :keep-traits? (keep each agent's world-file :temperament and :faculties
  instead of the rolled ones, so the polish rewrites the prose to fit
  traits set by hand; with the earlier roll's :seed, age and origin stay too),
  :only (agent names to roll; default
  all), and :dir, where the server's log (mcp-people.log) and every call
  (roll-cast.edn) are written. An agent whose polish fails is left as it
  was. Returns {:seed seed :rolled [names] :failed {name reason} :cost usd}."
  [path {:keys [llm seed dir only] :as opts}]
  (when-not dir (throw (ex-info "roll-cast! needs a :dir for its log and record" {})))
  (let [seed (or seed (str (java.util.UUID/randomUUID)))
        file (world-file-path path)
        text (slurp file)
        wf (edn/read-string text)
        conn (mcp/connect :people (:people mcp-servers) {:run-id "roll-cast" :run-dir (str dir)})
        agents (cond->> (:agents wf) only (filter (comp (set only) :name)))
        table (positions/table wf {})
        results (try
                  (loop [[agent & more] agents, results [], spent 0]
                    (if-not agent
                      results
                      (let [remaining (when (:max-cost opts) (- (:max-cost opts) spent))
                            result (if (and remaining (<= remaining 0))
                                     {:name (:name agent) :failure "The cast cost limit has been reached."}
                                     (roll-one conn llm (cond-> opts remaining (assoc :max-cost remaining))
                                               wf table agent seed))]
                        (recur more (conj results result) (+ spent (or (:cost result) 0))))))
                  (finally (mcp/close! conn)))
        rolled (filter :edits results)]
    (spit file (reduce (fn [text {:keys [name edits dropped]}]
                         (-> text
                             (worldfile/remove-agent-keys name (cons :sketch dropped))
                             (worldfile/set-agent-keys name edits)))
                       text rolled))
    (spit (io/file dir "roll-cast.edn") (with-out-str (pp/pprint {:path (str file) :seed seed :max-cost (:max-cost opts) :results results})))
    {:seed seed
     :rolled (mapv :name rolled)
     :failed (into {} (for [r results :when (:failure r)] [(:name r) (:failure r)]))
     :cost (reduce + 0 (keep :cost results))}))
