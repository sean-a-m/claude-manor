(ns manor.hidden-rules-test
  "The rules' sentence on the `hidden: true` mark (rules/sections/things-hidden.md,
  manor.ruleset.rules): in the rules of someone who knows of a hidden thing,
  and nowhere else, on test/fixtures/hidden.edn (manor.scenarios.hidden)."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.knowledge :as knowledge]
            [manor.prompts :as prompts]
            [manor.ruleset.rules :as rules]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(defn- sentence [world] (prompts/render world "rules/sections/things-hidden.md" {}))

(deftest the-mark-is-explained-only-to-knowers
  (let [run (e/start-run :hidden {:llm :mock :offline? true :test? true :gm :off
                                  :run-id (str (gensym "hidden-rules-"))})]
    (try
      (let [world (e/world run)]
        (testing "Mrs Ashe knows of hidden things: her rules explain the mark"
          (is (str/includes? (rules/rules (knowledge/world-for world "mrs-ashe")) (sentence world))))
        (testing "Tom knows of none: his rules don't"
          (is (not (str/includes? (rules/rules (knowledge/world-for world "tom")) (sentence world)))))
        (testing "a world with nothing hidden has no such sentence"
          (is (not (str/includes? (rules/rules (dissoc world :hidden)) (sentence world))))))
      (finally (e/stop-run run)))))
