(ns manor.observers-test
  "The post-commit observer cursor (manor.engine.judges/flush-observers!):
  every event the run emits is observed once, and only once, across a
  query and the reactions to it, a job ending and the round's pre-turn
  phase, and an operator command; a run's starting events and, once it is
  loaded, its history are never observed. The observer is recorded by
  wrapping judges/check-events-knowledge!."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.core.occupation :as occupation]
            [manor.engine :as e]
            [manor.engine.ask :as ask]
            [manor.engine.judges :as judges]
            [manor.engine.resolve :as resolve]
            [manor.engine.round :as round]
            [manor.engine.run :as run]
            [manor.engine.turn :as turn]
            [manor.io.decisions :as decisions]
            [manor.io.llm :as llm]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(defn- observing
  "Call `f` with the knowledge observer recording the ids of the events it
  is given in `seen`, then running as it does."
  [seen f]
  (let [check judges/check-events-knowledge!]
    (with-redefs [judges/check-events-knowledge! (fn [run source events]
                                                   (swap! seen into (map :id events))
                                                   (check run source events))]
      (f))))

(defn- outside-conversations
  "The ids of the run's events from `from` on, without a conversation's
  lines (judged with their whole conversation instead)."
  [run from]
  (vec (keep #(when-not (get-in % [:data :conversation]) (:id %)) (subvec (e/events run) from))))

(defn- once-each?
  "Were the ids `seen` exactly the run's events from `from` on (outside
  conversations), each once, with the cursor at the end?"
  [run seen from]
  (and (= (outside-conversations run from) @seen)
       (= (count (e/events run)) @(:observed-through run))))

(deftest a-query-and-its-reactions-are-observed-once
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true
                                     :world-file "test/fixtures/journey.edn" :leave-out []
                                     :llm-impl (llm/mock (fn [{:keys [asked]}] (if asked {:tool :let-pass} {:tool :pass})))
                                     ;; Wren, keeping the lane, stops whoever travels through it
                                     :decider-impl (decisions/mock (fn [{:keys [ctx]}]
                                                                     (when-let [q (get-in ctx [:question-of "wren"])]
                                                                       {q {:type :noul :noul 0.9}})))
                                     :run-id (str (gensym "observers-"))})
        seen (atom [])]
    (try
      (e/emit! run [(occupation/occupy (e/world run) "wren" "keeping the lane" (+ 10 (:round (e/world run))))])
      (judges/flush-observers! run "test")
      (let [from (count (e/events run))
            react (fn [action args result before] (ask/run-reactions! run "tull" action args result before))]
        (observing seen #(turn/handle-call run "tull" (a/by-name (:actions run)) {:max-queries 0 :react react}
                                           {:finals [] :queries 0 :used [] :replies []}
                                           {:id "t" :name "travel" :arguments {:to "market"}}))
        (is (some #(= :traversal/let-pass (:type %)) (subvec (e/events run) from)) "Wren reacted")
        (is (once-each? run seen from)))
      (finally (e/stop-run run)))))

(deftest a-job-ending-and-the-round-are-observed-once
  (let [run (e/start-run :hidden {:llm :mock :offline? true :test? true
                                  :llm-impl (llm/mock (fn [ctx]
                                                        (case (:role ctx)
                                                          :judge {:tool :judge :args {:summary "Done." :changes []}}
                                                          :adjudicator {:tool :check-activity :args {:allowed true}}
                                                          {:tool :pass})))
                                  :run-id (str (gensym "observers-"))})
        seen (atom [])]
    (try
      (testing "a run's starting events are never observed"
        (is (= (count (e/events run)) @(:observed-through run))))
      @(e/place! run "tom" "library")
      (is (:ok (resolve/resolve! run "tom" (run/action-named run :spend-time) {:doing "dusting the shelves" :hours 0.5})))
      (let [from (count (e/events run))]
        (observing seen #(round/run-round! run))
        (is (some #(= :item/work-done (:type %)) (subvec (e/events run) from)) "the job ended this round")
        (is (once-each? run seen from)))
      (finally (e/stop-run run)))))

(deftest an-operator-command-is-observed-once
  (let [run (e/start-run :hidden {:llm :mock :offline? true :test? true :run-id (str (gensym "observers-"))})
        seen (atom [])]
    (try
      (let [from (count (e/events run))]
        (observing seen #(do @(e/place! run "tom" "library")
                             @(e/place! run "tom" "kitchen")))
        (is (once-each? run seen from)))
      (finally (e/stop-run run)))))

(deftest a-loaded-run-observes-only-what-happens-after
  (let [run (e/start-run :hidden {:llm :mock :offline? true :test? true :run-id (str (gensym "observers-"))})
        id (:id run)]
    @(e/place! run "tom" "library")
    (e/auto! run 1)
    (is (= :idle (e/wait-idle run 60000)))
    (e/stop-run run)
    (let [seen (atom [])
          loaded (e/load-run id {:test? true :llm :mock})]
      (try
        (is (= (count (e/events loaded)) @(:observed-through loaded)) "history is never observed")
        (let [from (count (e/events loaded))]
          (observing seen #(deref (e/place! loaded "tom" "kitchen")))
          (is (once-each? loaded seen from)))
        (finally (e/stop-run loaded))))))
