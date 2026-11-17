(ns manor.plain-run-report-test
  "The plain-interface run report (manor.tools.plain-run-report): metrics
  from a mock run's llm log, and from a written log with refusals,
  questions back and own mistakes."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.tools.plain-run-report :as rr]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(defn- interp [for calls replies text]
  {:agent "interpreter" :for for :round 1 :tools ["walk" "say"]
   :response {:role "assistant" :content text
              :tool_calls (vec (map-indexed (fn [i t] {:id (str "c" i) :function {:name t :arguments "{}"}}) calls))}
   :replies (vec (map-indexed (fn [i r] {:role "tool" :tool_call_id (str "c" i) :content r}) replies))
   :usage {:cost 0.002}})

(defn- says [agent text] {:agent agent :round 1 :tools [] :response {:role "assistant" :content text} :usage {:cost 0.001}})

(deftest metrics-from-a-written-log
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :gm :off :run-id (str "rr-" (random-uuid))})
        _ (e/stop-run run)
        _ (support/replace-llm-log! (:dir run)
                                    [(interp "a" ["walk" "say"] ["ok" "not done: one action at a time"] nil)
                                     (says "a" "I go and speak.")
                                     (interp "a" [] [] "Whom do you mean?")
                                     (says "a" "I speak.")
                                     (interp "a" ["fly"] ["error: there is no tool called fly"] nil)
                                     (interp "a" ["say"] ["rejected: once per turn"] nil)
                                     (says "a" "I say hello.")
                                     {:agent "judge" :round 1 :tools ["verdict"] :usage {:cost 0.01}}])
        m (rr/metrics (:dir run))]
    (is (= 3 (:messages m)))
    (is (= 1 (:messages-with-action m)))
    (is (= 1 (:questions-back m)))
    (is (= 1 (:rest-not-done m)))
    (is (= 1 (:rejections m)))
    (is (= 1 (:own-mistakes m)))
    (is (= {"walk" 1} (:actions-by-tool m)))
    (is (= 4.0 (:interpreter-calls-per-accepted-action m)))
    (is (= 3.0 (:messages-per-turn m)) "the three are one turn: agent a, round 1")
    (is (< (Math/abs (- 0.008 (get-in m [:cost :interpreter]))) 1e-9))
    (is (< (Math/abs (- 0.01 (get-in m [:cost :other]))) 1e-9))
    (is (str/includes? (rr/report m) "| questions-back | 1 |"))))

(deftest metrics-of-a-mock-day-on-plain
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :interface :plain
                                     :run-id (str "rr-day-" (random-uuid))})]
    (e/auto! run 3)
    (e/wait-idle run 120000)
    (e/stop-run run)
    (let [m (rr/metrics (:dir run))]
      (is (= 3 (:rounds m)))
      (is (pos? (:messages m)))
      (is (= (:messages m) (:interpreter-calls m)) "one interpreter call a message on the mock")
      (is (zero? (:forfeits m))))))
