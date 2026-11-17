(ns manor.io.clients
  "Which client serves a model: the run's default (OpenRouter, or pi with
  :llm :pi), unless the model id's route (its part before the first slash)
  names an API manor calls directly. Adding an API is a client namespace
  and an entry in `direct`."
  (:require [manor.io.anthropic :as anthropic]
            [manor.io.llm :as llm]
            [manor.io.openrouter :as openrouter]
            [manor.io.pi-llm :as pi-llm]))

(def direct
  "Route -> a function making that API's client, for the routes manor calls
  directly whatever the run's :llm."
  {anthropic/route anthropic/anthropic})

(defn for-run
  "The run's LLM for `kind` (:openrouter or :pi): a router over the direct
  routes, each client made on its first call (so a run needs a key only for
  the APIs its models use). `ctx` ({:run-id :run-dir}) is pi's."
  [kind ctx]
  (llm/router (case kind
                :openrouter (delay (openrouter/openrouter))
                :pi (delay (pi-llm/pi-llm ctx)))
              (update-vals direct #(delay (%)))))
