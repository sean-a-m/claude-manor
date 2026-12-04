(ns manor.actions-spec-test
  "Every action a scenario can offer fits manor.actions/spec-schema: the
  installed actions of every bundled scenario (built-ins, the shared
  ruleset's and the scenario's own), the speaking-turn tools of a
  conversation, and the answer tools of an asking (ask-along's and the
  stopped walker's). Checks structure only, never a world's content."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [malli.core :as m]
            [malli.error :as me]
            [manor.actions :as a]
            [manor.core.conversation :as conversation]
            [manor.core.custody :as custody]
            [manor.engine :as e]
            [manor.ruleset.actions :as ruleset-actions]
            [manor.scenarios-test :as scenarios-test]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def ^:private validator (m/validator a/spec-schema))
(def ^:private explainer (m/explainer a/spec-schema))

(defn- problems
  "Why `action` doesn't fit the spec, naming the action and each offending
  key (or the rule it breaks), or nil."
  [action]
  (when-not (validator action)
    (str (pr-str (:name action)) ": " (pr-str (me/humanize (explainer action))))))

(defn- check-all [where actions]
  (testing where
    (is (seq actions))
    (doseq [action actions]
      (is (nil? (problems action))))))

(deftest schema-rejects-malformed-specs
  (let [ok {:name :x :doc "d"}]
    (is (nil? (problems ok)))
    (doseq [bad [(assoc ok :kind :query)
                 (assoc ok :kind-for (fn [_]))
                 (assoc ok :query-fn (fn [_]))
                 (assoc ok :judge-job (fn [_]))
                 (assoc ok :ask (fn [_]))
                 (assoc ok :query-limit? true)
                 (assoc ok :efect (fn [_]))
                 (assoc ok :kind :free :run (fn [_]) :bridge :b)
                 (assoc ok :kind :free :bridge :b :adjudicate :c)
                 (assoc ok :on-result (fn [_]))
                 (assoc ok :run (fn [_]) :on-result (fn [_]))
                 (assoc ok :bridge :b)
                 (assoc ok :handoff :react)
                 (assoc ok :handoff :other :react (fn [_]))
                 (assoc ok :effect "not a function")]]
      (is (some? (problems bad)) (pr-str (keys bad))))
    (is (re-find #":efect" (problems (assoc ok :efect identity))) "the message names the key")
    (is (re-find #":x" (problems (assoc ok :efect identity))) "the message names the action")
    (doseq [good [(assoc ok :kind :free :bridge :b :bridge-args identity :on-result identity)
                  (assoc ok :kind :act :bridge :b :on-result identity)
                  (assoc ok :kind :free :adjudicate :a :reply identity)
                  (assoc ok :run identity :effect identity :ends-turn? identity)
                  (assoc ok :kind :free :handoff :react :react identity)]]
      (is (nil? (problems good))))))

(def ^:private test-scenarios
  "Scenarios beyond `bundled` that tests build, for actions only they install."
  [:household :hamlet :prize])

(deftest every-installed-action-fits-the-spec
  (doseq [k (distinct (concat scenarios-test/bundled test-scenarios))]
    (check-all (name k) (e/all-actions (e/load-scenario k)))))

(deftest speaking-and-answer-tools-fit-the-spec
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true
                                     :run-id (str (gensym "actions-spec-"))})]
    (try
      (let [world (e/world run)
            [x y z] (map :id (w/active-agents world))
            conv {:id "conv-1" :initiator x :members [x y z]}
            scenario (:scenario run)]
        (check-all "speaking turn, initiator" (conversation/speaking-actions world conv x))
        (check-all "speaking turn, member" (conversation/speaking-actions world conv y))
        (check-all "the scenario's speaking actions" ((:speaking-actions scenario) world y conv))
        (check-all "ask-along's answers" (#'custody/answer-actions world x y))
        (check-all "a stopped walker's answers"
                   (vals (#'ruleset-actions/reaction-actions world y x (fn [_ _ _] []) []))))
      (finally (e/stop-run run)))))
