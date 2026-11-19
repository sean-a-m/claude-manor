(ns manor.engine.models
  "Making a model call and recording it: usage events for the run's cost,
  and the call itself in llm.edn."
  (:require [clojure.string :as str]
            [manor.clock :as clock]
            [manor.engine.run :as run]
            [manor.io.llm :as llm]
            [manor.io.store :as store])
  (:import (java.time Instant)))

(defn call-settings
  "The settings of an agent's own model calls: the run's :model (for the
  GM, :gm-model if it's set), :reasoning, :tool-choice and :max-tokens
  (and :provider, if set), with the agent's :model over them. That's a model id, or a map of the
  settings it replaces, whose :id is the model (see
  manor.core.worldfile/ModelSpec). Only an agent's map sets :cache-control."
  [opts agent]
  (let [m (:model agent)
        {:keys [id] :as own} (if (map? m) m (when m {:id m}))]
    (cond-> (merge (cond-> {:model (or (when (= :gm (:role agent)) (:gm-model opts)) (:model opts))
                            :reasoning (:reasoning opts) :tool-choice (:tool-choice opts) :max-tokens (:max-tokens opts)}
                     (:provider opts) (assoc :provider (:provider opts)))
                   (dissoc own :id))
      id (assoc :model id))))

(defn model-label
  "How `agent`'s model reads for the operator: the model, \"run default (...)\"
  if it's the run's, and any settings their :model replaces."
  [opts agent]
  (let [m (:model agent)
        model (:model (call-settings opts agent))
        own (when (map? m) (not-empty (dissoc m :id)))]
    (str (if (or (string? m) (:id m)) model (str "run default (" model ")"))
         (when own (str " " (pr-str own))))))

(defn record-usage!
  "Count a call's usage towards the run's cost, under `agent-id`. `extra` is
  merged into the event's data (the interpreter's :for)."
  ([run agent-id request response] (record-usage! run agent-id request response nil))
  ([run agent-id request response extra]
   (run/emit! run [{:type :llm/usage :actor agent-id :visible-to :system
                    :data (merge (assoc (:usage response) :agent agent-id :model (:model request)) extra)}])))

(defn complete!
  "Make `who`'s model call (an agent id, or a judge's name like \"judge\").
  The request gets :cache-key, the run and `who`, so a provider that groups
  its prompt cache by a key can keep each caller's calls together (see
  manor.io.llm). The response gets :at, the instant (ISO-8601, UTC) the call
  was sent."
  [run who request]
  (let [at (str (Instant/now))]
    (assoc (llm/complete (:llm run) (assoc request :cache-key (str (:id run) "/" (if (keyword? who) (name who) who))))
           :at at)))

(defn record-call!
  "Log a model call to llm.edn. `replies` are the messages the engine added
  after the response (tool replies and any reminder), so a turn's last call
  has its replies too. The character's private :thoughts, if the model
  returned any, are kept here only; they're never sent back to the model.
  :at is when the call was sent (see `complete!`), :settings are the
  request's :reasoning, :tool-choice, :max-tokens and any :cache-control
  and :provider,
  :tool-digests fingerprint
  the tools sent (`llm/tool-digests`), and :provider and :generation-id are
  there when the provider gives them. `extra` is merged into the entry,
  e.g. a speaking turn's :conversation. The log has a file per game day
  (manor.io.store)."
  ([run agent-id request response replies] (record-call! run agent-id request response replies nil))
  ([run agent-id request response replies extra]
   (let [world @(:world run)
         entry (merge (cond-> {:agent agent-id
                               :round (:round world)
                               :at (:at response)
                               :model (:model request)
                               :settings (into {} (remove (comp nil? val))
                                               (select-keys request [:reasoning :tool-choice :max-tokens :cache-control :provider]))
                               :messages (:messages request)
                               :tools (mapv #(get-in % [:function :name]) (:tools request))
                               :tool-digests (llm/tool-digests (:tools request))
                               :response (:message response)
                               :thoughts (:thoughts response)
                               :finish-reason (:finish-reason response)
                               :usage (:usage response)
                               :replies replies}
                        (:provider response) (assoc :provider (:provider response))
                        (:generation-id response) (assoc :generation-id (:generation-id response)))
                      extra)]
     ;; Seats and judges can finish together. A single append can span several
     ;; writer buffers, so serialize the log write and publication per run.
     (locking (:last-calls run)
       (store/append-llm! (:llm-log run) (:dir run) (clock/day-of (:clock world) (:round world)) entry)
       (swap! (:last-calls run) assoc agent-id entry)))))

(defn conj-reply
  "Add the model's reply to the conversation, unless it has neither content
  nor tool calls (e.g. all reasoning, cut off by `:max-tokens`): providers
  reject such an assistant message (DeepSeek: HTTP 400)."
  [messages {:keys [content tool_calls] :as message}]
  (if (or (not (str/blank? content)) (seq tool_calls))
    (conj messages message)
    messages))
