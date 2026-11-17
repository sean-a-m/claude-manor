(ns manor.io.llm
  "Model access. The engine builds every request itself (messages and tools)
  and keeps no conversation state here, so each call is self-contained.

  The engine speaks one format, OpenAI's chat completions; each API's client
  (manor.io.openrouter, manor.io.anthropic, manor.io.pi-llm) translates it
  to and from its own, so what differs between APIs stays in its client.
  `router` picks the client by the model id's route (its part before the
  first slash; manor.io.clients lists the routes).

  Request:  {:model \"deepseek/deepseek-v4.1-flash-1017\" :messages [...] :tools [...]
             :max-tokens 2000 :reasoning {:effort \"low\"} :tool-choice \"auto\"
             :provider {:order [\"inference-net/us\"]}  ; optional: OpenRouter's provider routing, sent as is
             :cache-control {:type \"ephemeral\"}   ; optional: for providers that cache only when asked
             :cache-key \"<run>/<agent>\"            ; who's calling, for caches grouped by a key; OpenRouter ignores it
             :ctx {...}}
            :ctx is engine context for mock policies; it is never sent anywhere.
  Response: {:message {...assistant message, OpenAI wire format...}
             :content \"...\" :tool-calls [{:id :name :arguments}]
             :thoughts \"...\"                 ; the character's private thoughts, if it returns any
             :usage {:prompt-tokens :completion-tokens :thought-tokens :cost
                     :cached-tokens :cache-write-tokens}   ; the cache counts if the provider gives them
             :provider \"...\" :generation-id \"...\"}     ; OpenRouter's provider and id, if given

  A model may return the character's private thoughts beside its reply. They
  are recorded (llm.edn, the transcript) and not part of the message's
  content. An API that needs its reply sent back exactly as it came
  (Anthropic's signed thinking) puts that on the message as
  :native {:api \"<api>\" ...}: the engine keeps the message whole, the
  client of that API sends :native in place of the message, and every other
  client leaves it out. The run option `:reasoning` is the provider's own
  deliberation setting.

  `tool-digests` fingerprints the tools of a request, so a log can show
  which tool definitions stayed the same from one call to the next (what a
  provider's prompt cache depends on). `prices` are resources/pricing.edn,
  for clients whose API reports no cost."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [jsonista.core :as json]
            [manor.io.http :as http])
  (:import (java.io Closeable)
           (java.nio.charset StandardCharsets)
           (java.security MessageDigest)))

(defprotocol LLM
  (complete [this request]))

(defn tool-digests
  "A fingerprint of each tool in `tools` (tool definitions as sent, e.g.
  {:type \"function\" :function {...}}), in order: {:name :hash :chars}, where
  :hash is the first 16 hex characters of the SHA-256 of the tool's compact
  JSON (as the request body writes it) and :chars is that JSON's length."
  [tools]
  (let [sha (MessageDigest/getInstance "SHA-256")]
    (mapv (fn [tool]
            (let [s (json/write-value-as-string tool)
                  digest (.digest sha (.getBytes s StandardCharsets/UTF_8))]
              {:name (get-in tool [:function :name])
               :hash (subs (apply str (map #(format "%02x" %) digest)) 0 16)
               :chars (count s)}))
          tools)))

(def prices
  "Prices and cache facts by model id, from resources/pricing.edn."
  (delay (edn/read-string (slurp (io/resource "pricing.edn")))))

(defn transient?
  "Whether an HTTP outcome ({:status :body}, or no status for a request that
  failed to send) is worth another try: rate limits, server errors and
  overload."
  [{:keys [status]}]
  (or (nil? status) (= status 429) (>= status 500)))

(defn sleep!
  "Wait between HTTP attempts; separate so offline tests needn't sleep."
  [ms]
  (Thread/sleep ms))

(defn send-with-retries
  "Send the HTTP `request` (manor.io.http/request) up to three times, waiting
  2 and 4 seconds, while `retryable?` holds for the outcome. Returns the body
  of a 200; otherwise throws, naming `api`."
  [api retryable? request]
  (let [send #(try (http/request request) (catch Exception e {:error e}))]
    (loop [attempt 1]
      (let [{:keys [status body error] :as resp} (send)]
        (cond
          (and (= status 200) body) body
          (and (retryable? resp) (< attempt 3))
          (do (sleep! (* 2000 attempt)) (recur (inc attempt)))
          :else (throw (ex-info (str api " request failed after " attempt
                                     (if (= attempt 1) " attempt: " " attempts: ")
                                     (or (some-> error ex-message)
                                         (str "HTTP " status " " (some-> body (subs 0 (min 300 (count body)))))))
                                {:status status :attempts attempt})))))))

(defn without-native
  "`messages` with no message's :native, for a client that sends messages on
  as they are (each API keeps its own :native; see the namespace doc)."
  [messages]
  (mapv #(dissoc % :native) messages))

;; ---------------------------------------------------------------------------
;; Routing by model id

(defn route-of
  "The route a model id names: the part before its first slash."
  [model]
  (when (string? model) (first (str/split model #"/" 2))))

(defrecord Router [default routes]
  LLM
  (complete [_ request]
    (complete (force (or (get routes (route-of (:model request))) default)) request))
  Closeable
  (close [_]
    (doseq [d (cons default (vals routes))
            :when (and (realized? d) (instance? Closeable @d))]
      (.close ^Closeable @d))))

(defn router
  "An LLM that sends each request to the client of its model's route (see
  `route-of`), and every other request to `default`. `default` and the
  values of `routes` (route -> client) are delays, made on first use and
  closed with the router if they're Closeable."
  [default routes]
  (->Router default routes))

;; ---------------------------------------------------------------------------
;; Mock: a scenario policy picks the tool call. Free to run, deterministic.

(def mock-plain-text
  "What the mock answers a request without tools (a character on the plain
  interface, manor.engine.plain): the interpreter's request, which has the
  tools, is the one the policy answers."
  "I do what I had in mind.")

(defrecord Mock [policy]
  LLM
  (complete [_ {:keys [ctx tools]}]
    (if (empty? tools)
      {:message {:role "assistant" :content mock-plain-text}
       :content mock-plain-text
       :tool-calls []
       :finish-reason "stop"
       :usage {:prompt-tokens 0 :completion-tokens 0 :cached-tokens 0 :cost 0}}
    (let [{:keys [tool args say]} (or (policy ctx) {:tool "pass"})
          call {:id (str "mock-" (:step ctx) "-" (name tool))
                :name (name tool)
                :arguments (json/write-value-as-string (or args {}))}]
      {:message {:role "assistant"
                 :content say
                 :tool_calls [{:id (:id call) :type "function"
                               :function {:name (:name call) :arguments (:arguments call)}}]}
       :content say
       :tool-calls [call]
       :usage {:prompt-tokens 0 :completion-tokens 0 :cached-tokens 0 :cost 0}}))))

(defn mock [policy] (->Mock (or policy (constantly nil))))
