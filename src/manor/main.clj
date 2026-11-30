(ns manor.main
  "Command line entry point: start or load a run and serve the control panel.

    clojure -M:run                         new village run, real models
    clojure -M:run village --mock --offline
    clojure -M:run --load village-20261014-201500 --port 8081
    clojure -M:run village --model openai/gpt-5-mini --max-cost 0.5
    clojure -M:run claudeworth --pi --model openai-codex/gpt-6-luna   models through pi (manor.io.pi-llm)
    clojure -M:run claudeworth --model anthropic-direct/claude-haiku-5-5   straight to Anthropic (manor.io.anthropic)
    clojure -M:run claudeworth --tool-choice required  force a tool call on every model reply
    clojure -M:run village --mock --offline --test     store under test-runs/ (disposable)
    clojure -M:run claudeworth --mock --test --start 1904-10-15T21:00
    clojure -M:run lodge --max-rounds 6 --test    a short real check (then Auto in the panel)
    clojure -M:run claudeworth --no-address        no forms of address in prompts
    clojure -M:run claudeworth --goals-every 8     ask agents to review their goals every 8 rounds (0: never)
    clojure -M:run claudeworth --journal-at 12:00,21:00   when a journal entry falls due (\"\": never)"
  (:require [clojure.string :as str]
            [manor.engine :as e]
            [manor.tools.web :as web])
  (:gen-class))

(defn- parse-args [args]
  (loop [[a & more :as args] args, acc {:scenario :village :opts {} :port 8080}]
    (cond
      (empty? args) acc
      (= a "--mock") (recur more (assoc-in acc [:opts :llm] :mock))
      (= a "--pi") (recur more (assoc-in acc [:opts :llm] :pi))
      (= a "--offline") (recur more (assoc-in acc [:opts :offline?] true))
      (= a "--test") (recur more (assoc-in acc [:opts :test?] true))
      (= a "--no-address") (recur more (assoc-in acc [:opts :addressed-as?] false))
      (= a "--load") (recur (rest more) (assoc acc :load (first more)))
      (= a "--port") (recur (rest more) (assoc acc :port (parse-long (first more))))
      (= a "--model") (recur (rest more) (assoc-in acc [:opts :model] (first more)))
      (= a "--decision-model") (recur (rest more) (assoc-in acc [:opts :decision-model] (first more)))
      (= a "--max-cost") (recur (rest more) (assoc-in acc [:opts :max-cost] (parse-double (first more))))
      (= a "--max-rounds") (recur (rest more) (assoc-in acc [:opts :max-rounds] (parse-long (first more))))
      (= a "--tool-choice") (recur (rest more) (assoc-in acc [:opts :tool-choice] (first more)))
      (= a "--start") (recur (rest more) (assoc-in acc [:opts :start] (first more)))
      (= a "--journal-at") (recur (rest more) (assoc-in acc [:opts :journal-at]
                                                        (vec (remove str/blank? (str/split (first more) #",")))))
      (= a "--goals-every") (recur (rest more) (assoc-in acc [:opts :goals-every] (parse-long (first more))))
      :else (recur more (assoc acc :scenario (keyword a))))))

(defn -main [& args]
  (let [{:keys [scenario opts port load]} (parse-args args)
        run (if load (e/load-run load opts) (e/start-run scenario opts))]
    (println "Run" (:id run) "in" (str (:dir run)))
    (web/start! run port)
    @(promise)))
