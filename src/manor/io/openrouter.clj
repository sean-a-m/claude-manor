(ns manor.io.openrouter
  "OpenRouter's chat completions (the OpenAI wire format, which is also the
  engine's own: see manor.io.llm), with manor's own key. Each message is
  sent with only the fields that format has, so what another API keeps on
  a message (its :native form) never reaches OpenRouter.

  A model's private thoughts come back as the message's `reasoning`; they
  are recorded and not sent back, since OpenRouter's models don't need them
  between calls."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [manor.io.http :as http]
            [manor.io.llm :as llm]))

(defn api-key
  "MANOR_OPENROUTER_API_KEY: manor's own OpenRouter key, kept apart from pi's
  so it can carry its own guardrails and budget. There is deliberately no
  fallback to another key."
  []
  (not-empty (System/getenv "MANOR_OPENROUTER_API_KEY")))

(def ^:private message-keys
  "The fields of a chat-completions message."
  [:role :content :tool_calls :tool_call_id :name])

(defn- parse-response
  "Read one chat-completions response. Any private thoughts the model returns
  are kept apart from `:message`, so they are never sent back to the model."
  [body]
  (let [resp (json/read-value body json/keyword-keys-object-mapper)
        msg (get-in resp [:choices 0 :message])
        usage (:usage resp)]
    (when-let [err (:error resp)]
      (throw (ex-info (str "OpenRouter error: " (or (:message err) (pr-str err))) {:error err})))
    (cond->
     {:message (select-keys msg [:role :content :tool_calls])   ; what goes back to the model
      :content (:content msg)
      :thoughts (not-empty (:reasoning msg))                   ; the wire field; recorded, never sent back
      :finish-reason (get-in resp [:choices 0 :finish_reason])
      :tool-calls (mapv (fn [tc] {:id (:id tc)
                                  :name (get-in tc [:function :name])
                                  :arguments (get-in tc [:function :arguments])})
                        (:tool_calls msg))
      :usage (let [{:keys [cached_tokens cache_write_tokens]} (:prompt_tokens_details usage)]
               (cond-> {:prompt-tokens (:prompt_tokens usage)
                        :completion-tokens (:completion_tokens usage)
                        :thought-tokens (get-in usage [:completion_tokens_details :reasoning_tokens])
                        :cost (:cost usage)}
                 cached_tokens (assoc :cached-tokens cached_tokens)
                 cache_write_tokens (assoc :cache-write-tokens cache_write_tokens)))}
      (:provider resp) (assoc :provider (:provider resp))
      (:id resp) (assoc :generation-id (:id resp)))))

(defn- provider-error?
  "OpenRouter identifies upstream rejections in structured error metadata.
  These can be transient even when the provider reports HTTP 400."
  [body]
  (try
    (some? (get-in (json/read-value body json/keyword-keys-object-mapper)
                   [:error :metadata :provider_name]))
    (catch Exception _ false)))

(defn- retryable? [{:keys [status body] :as resp}]
  (or (llm/transient? resp)
      (and (= status 400) (provider-error? body))))

(defrecord OpenRouter [key base-url timeout-ms]
  llm/LLM
  (complete [_ {:keys [model messages tools max-tokens reasoning tool-choice cache-control provider]}]
    (let [body (json/write-value-as-string
                (cond-> {:model model
                         :messages (mapv #(select-keys % message-keys) messages)
                         :max_tokens (or max-tokens 2000)
                         :usage {:include true}}
                  (seq tools) (assoc :tools tools :tool_choice (or tool-choice "auto"))
                  reasoning (assoc :reasoning reasoning)
                  cache-control (assoc :cache_control cache-control)
                  provider (assoc :provider provider)))]
      (parse-response
       (llm/send-with-retries "OpenRouter" retryable?
                              {:method :post
                               :url (str base-url "/chat/completions")
                               :headers {"Authorization" (str "Bearer " key)
                                         "Content-Type" "application/json"
                                         "X-Title" "claude-manor"}
                               :body body
                               :timeout-ms timeout-ms})))))

(defn openrouter []
  (let [key (api-key)]
    (when (str/blank? key)
      (throw (ex-info "No OpenRouter key: set MANOR_OPENROUTER_API_KEY" {})))
    (->OpenRouter key "https://openrouter.ai/api/v1" 180000)))
