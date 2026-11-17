(ns manor.io.anthropic
  "Anthropic's Messages API, called directly with manor's own Anthropic key
  (MANOR_ANTHROPIC_API_KEY, and MANOR_ANTHROPIC_WORKSPACE_ID for a key not
  scoped to a workspace). It serves the models of the route
  \"anthropic-direct\" (manor.io.clients): \"anthropic-direct/claude-haiku-5-5\"
  is sent as claude-haiku-5-5. Everything Anthropic does differently from
  the engine's format (manor.io.llm) is here:

  - Messages. The leading system messages are `system`; tool replies are
    tool_result blocks in a user message; consecutive messages of one role
    are merged, since roles must alternate. Tools have an input_schema.
  - Thinking. Always adaptive, its summary shown (`display summarized`),
    which is what :thoughts records; the run's :reasoning effort is
    output_config's effort, one Anthropic lacks taken as the nearest it has.
    Anthropic wants a reply's content back as it came, its signed thinking
    included, so the reply's message carries it as :native {:api
    \"anthropic\" :content [...] :prefix <fingerprint>} (other clients leave
    :native out). But a thinking block is tied to the system prompt and
    tools it was made with, and the engine re-renders a turn's tools before
    each call, so a tool can come or go mid-turn. A request whose replies
    were all made with this call's system prompt and tools (the same
    :prefix) sends them back as they came; otherwise none of its thinking
    is sent (all or none, since kept thinking may not have gaps), only each
    reply's text and tool calls, and the model loses that reasoning.
  - Caching. Anthropic caches only when asked: every request has a
    top-level cache_control, {:type \"ephemeral\"} unless the request's own
    :cache-control replaces it.
  - Cost. The API reports tokens, not money, so :cost is worked out from
    resources/pricing.edn's entry for the model id as the run names it.
    A model without one costs 0, which `:max-cost` then doesn't see.

  The run's :provider is OpenRouter's and is ignored here: the provider is
  always Anthropic (`provider`, the response's :provider).

  A forced tool call (:tool-choice \"required\", Anthropic's `any`) is
  refused by the API on models that think, as the 5.5 models always do."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [manor.io.llm :as llm]))

(def route "anthropic-direct")

(def ^:private api-version "2023-06-01")

(def provider
  "Who serves these calls, always: the request's :provider (OpenRouter's
  routing object) is not read, and every response names this instead."
  "anthropic")

(defn api-key
  "MANOR_ANTHROPIC_API_KEY: manor's own Anthropic key. As with OpenRouter's,
  there is deliberately no fallback to another key."
  []
  (not-empty (System/getenv "MANOR_ANTHROPIC_API_KEY")))

(defn workspace-id
  "MANOR_ANTHROPIC_WORKSPACE_ID: the workspace a key that isn't scoped to one
  calls in (Anthropic then wants the anthropic-workspace-id header), or nil."
  []
  (not-empty (System/getenv "MANOR_ANTHROPIC_WORKSPACE_ID")))

(defn model-name
  "The model as Anthropic names it: `model` without its route."
  [model]
  (let [[r m] (str/split model #"/" 2)]
    (if (and m (= r route)) m model)))

;; ---------------------------------------------------------------------------
;; Requests

(defn- text-block [s]
  (when-not (str/blank? s) {:type "text" :text s}))

(defn- parse-arguments
  "A tool call's arguments (a JSON string) as Anthropic's input object."
  [s]
  (try (let [v (json/read-value (or s "{}"))] (if (map? v) v {}))
       (catch Exception _ {})))

(defn prefix
  "A fingerprint of what a reply's thinking is tied to besides the messages
  before it (which the engine only ever adds to): the system prompt and
  the tools."
  [system tools]
  (hash [(mapv :content system) tools]))

(defn- native
  "The content Anthropic returned for `message`, and the :prefix it was made
  with, if it came from Anthropic."
  [message]
  (when (= "anthropic" (get-in message [:native :api]))
    (:native message)))

(defn- message
  "One engine message as an Anthropic message ({:role :content [blocks]}),
  or nil for one with nothing to send. With `thinking?`, a reply from
  Anthropic goes as it came."
  [thinking? {:keys [role content tool_calls tool_call_id] :as m}]
  (case role
    "assistant" (let [blocks (or (when thinking? (:content (native m)))
                                 (into (vec (keep identity [(text-block content)]))
                                       (for [c tool_calls]
                                         {:type "tool_use" :id (:id c) :name (get-in c [:function :name])
                                          :input (parse-arguments (get-in c [:function :arguments]))})))]
                  (when (seq blocks) {:role "assistant" :content blocks}))
    "tool" {:role "user" :content [{:type "tool_result" :tool_use_id tool_call_id :content (str content)}]}
    ;; user, and any system message after the first ones
    (when-let [b (text-block content)] {:role "user" :content [b]})))

(defn- merge-roles
  "Consecutive messages of one role as one, their blocks in order."
  [messages]
  (reduce (fn [acc {:keys [role content] :as m}]
            (if (= role (:role (peek acc)))
              (conj (pop acc) (update (peek acc) :content into content))
              (conj acc m)))
          [] messages))

(defn- tool [{{:keys [name description parameters]} :function}]
  (cond-> {:name name :input_schema (or parameters {:type "object" :properties {}})}
    description (assoc :description description)))

(def ^:private efforts ["low" "medium" "high" "xhigh" "max"])

(defn effort
  "The run's :reasoning effort as Anthropic's: one it has, or \"low\" for
  less than it has (\"minimal\", \"none\"); nil without one."
  [reasoning]
  (when-let [e (:effort reasoning)]
    (if (some #{e} efforts) e "low")))

(def ^:private tool-choices
  {"auto" {:type "auto"} "none" {:type "none"} "required" {:type "any"}})

(defn thinking?
  "Whether a request's replies can go with their thinking: every reply from
  Anthropic among `messages` was made with `prefix`."
  [messages prefix]
  (every? #(= prefix (:prefix %)) (keep native messages)))

(defn body
  "The Messages API request for an engine request."
  [{:keys [model messages tools max-tokens reasoning tool-choice cache-control]}]
  (let [[system others] (split-with #(= "system" (:role %)) messages)
        effort (effort reasoning)
        thinking? (thinking? others (prefix system tools))]
    (cond-> {:model (model-name model)
             :max_tokens (or max-tokens 2000)
             :messages (merge-roles (keep (partial message thinking?) others))
             :thinking {:type "adaptive" :display "summarized"}
             :cache_control (or cache-control {:type "ephemeral"})}
      (seq system) (assoc :system (str/join "\n\n" (map :content system)))
      (seq tools) (assoc :tools (mapv tool tools)
                         :tool_choice (get tool-choices (or tool-choice "auto") {:type "auto"}))
      effort (assoc :output_config {:effort effort}))))

;; ---------------------------------------------------------------------------
;; Responses

(def ^:private finish-reasons
  "Anthropic's stop reasons as the engine's (OpenAI's) finish reasons."
  {"end_turn" "stop" "stop_sequence" "stop" "tool_use" "tool_calls" "max_tokens" "length"})

(defn cost
  "What `usage` (Anthropic's) costs at `price` (a pricing.edn tier: USD per
  token for :input, :cache-write, :cache-write-1h, :cache-read and
  :output), or 0 without one."
  [price {:keys [input_tokens cache_read_input_tokens cache_creation_input_tokens cache_creation output_tokens]}]
  (if-not price
    0
    (let [{:keys [input cache-write cache-write-1h cache-read output]} price
          n #(or % 0)
          hour (n (:ephemeral_1h_input_tokens cache_creation))
          minutes (- (n cache_creation_input_tokens) hour)]
      (+ (* (n input) (n input_tokens))
         (* (n cache-write) minutes)
         (* (n (or cache-write-1h cache-write)) hour)
         (* (n cache-read) (n cache_read_input_tokens))
         (* (n output) (n output_tokens))))))

(defn parse-response
  "The engine's response for Anthropic's reply `resp` to a call of `model`
  (the id as the run names it, for its price) made with `prefix`."
  [resp model prefix]
  (let [blocks (:content resp)
        of-type (fn [t] (filter #(= t (:type %)) blocks))
        text (not-empty (str/join "\n" (map :text (of-type "text"))))
        calls (mapv (fn [b] {:id (:id b) :name (:name b) :arguments (json/write-value-as-string (or (:input b) {}))})
                    (of-type "tool_use"))
        {:keys [input_tokens cache_read_input_tokens cache_creation_input_tokens output_tokens] :as usage} (:usage resp)
        n #(or % 0)
        price (get-in @llm/prices [model :tiers :off-peak])]
    {:message (cond-> {:role "assistant" :content text
                       :native {:api "anthropic" :content blocks :prefix prefix}}
                (seq calls) (assoc :tool_calls (mapv (fn [c] {:id (:id c) :type "function"
                                                              :function {:name (:name c) :arguments (:arguments c)}})
                                                     calls)))
     :content text
     :thoughts (not-empty (str/join "\n" (remove str/blank? (map :thinking (of-type "thinking")))))
     :finish-reason (get finish-reasons (:stop_reason resp) (:stop_reason resp))
     :tool-calls calls
     :usage {:prompt-tokens (+ (n input_tokens) (n cache_read_input_tokens) (n cache_creation_input_tokens))
             :completion-tokens output_tokens
             :thought-tokens (get-in usage [:output_tokens_details :thinking_tokens])
             :cached-tokens (n cache_read_input_tokens)
             :cache-write-tokens (n cache_creation_input_tokens)
             :cost (cost price usage)}
     :provider provider
     :generation-id (:id resp)}))

;; ---------------------------------------------------------------------------
;; The client

(defrecord Anthropic [key workspace base-url timeout-ms]
  llm/LLM
  (complete [_ request]
    (-> (llm/send-with-retries "Anthropic" llm/transient?
                               {:method :post
                                :url (str base-url "/v1/messages")
                                :headers (cond-> {"x-api-key" key
                                                  "anthropic-version" api-version
                                                  "content-type" "application/json"}
                                           workspace (assoc "anthropic-workspace-id" workspace))
                                :body (json/write-value-as-string (body request))
                                :timeout-ms timeout-ms})
        (json/read-value json/keyword-keys-object-mapper)
        (parse-response (:model request)
                        (prefix (take-while #(= "system" (:role %)) (:messages request)) (:tools request))))))

(defn anthropic []
  (let [key (api-key)]
    (when (str/blank? key)
      (throw (ex-info "No Anthropic key: set MANOR_ANTHROPIC_API_KEY" {})))
    (->Anthropic key (workspace-id) "https://api.anthropic.com" 300000)))
