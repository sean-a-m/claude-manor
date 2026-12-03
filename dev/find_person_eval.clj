(ns find-person-eval
  "find-person's decision (manor.judging.find-person) against the old chat
  judge's answers: the logged `adjudicator/people/find-person` calls of a
  run (before the decision model replaced it), each request's
  {seeker who people} sent again as the decision state with the questions
  `manor.judging.find-person/questions` builds. Costs money: one call a
  request, about $0.0002 each.

    clojure -M:dev -e \"(require 'find-person-eval) (do (find-person-eval/evaluate {:run \\\"<run-dir>\\\"}) nil)\"
    ;; {:limit 10} for the first ten; {:model \"...\"} for another model

  Prints each disagreement and a summary; returns {:rows :calls :cost}.
  Nothing is written to a run."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [manor.io.decisions :as decisions]
            [manor.io.store :as store]
            [manor.judging.find-person :as fp]))

(def model "~typesafe/jev-latest")

(defn- old-answer
  "The old judge's last answer in a logged call: {:person :likelihood} or {:nobody true}, or nil."
  [entry]
  (some-> (get-in entry [:response :tool_calls 0 :function :arguments])
          (json/read-value json/keyword-keys-object-mapper)))

(defn cases
  "The logged find-person requests of `run-dir` that the old judge answered
  well (its retries, answered with an error, are skipped): {:state :old}."
  [run-dir]
  (vec (for [entry (store/read-llm run-dir)
             :when (= "adjudicator/people/find-person" (:agent entry))
             ;; a retry's messages hold an earlier answer and its error; the first ask has two
             :when (= 2 (count (:messages entry)))
             :let [state (json/read-value (:content (second (:messages entry))) json/keyword-keys-object-mapper)
                   old (old-answer entry)]
             :when (and old (or (:nobody old) (some #{(:person old)} (map :id (:people state)))))]
         {:round (:round entry) :state state :old old})))

(defn- outcome [{:keys [person likelihood nobody]}]
  (if nobody "nobody" (str person " " likelihood)))

(defn evaluate
  [{:keys [run limit] model' :model}]
  (let [decider (decisions/openrouter)
        chosen (cond->> (cases run) limit (take limit))
        rows (vec (for [{:keys [round state old]} chosen]
                    (let [people (:people state)
                          resp (decisions/decide decider {:model (or model' model) :state state
                                                         :questions (fp/questions {} people)})
                          new (fp/verdict people (:answers resp))]
                      {:round round :who (:who state) :seeker (get-in state [:seeker :name])
                       :old old :new new :answers (:answers resp)
                       :same-person? (= (:person old) (:person new))
                       :same? (= (outcome old) (outcome new))
                       :cost (or (get-in resp [:usage :cost]) 0) :tokens (get-in resp [:usage :prompt-tokens])
                       :model (:model resp)})))
        cost (reduce + (map :cost rows))]
    (doseq [{:keys [round who seeker old new answers same?]} rows
            :when (not same?)]
      (println (format "r%-3s %-22s %-34s old: %-28s new: %-28s means %.2f score %.2f%s"
                       round seeker (pr-str who) (outcome old) (outcome new)
                       (double (:means new)) (double (or (get-in answers [:likelihood :score]) -1))
                       (if-let [c (get-in answers [:person :probabilities])]
                         (str " choice " (str/join "," (map (fn [[k v]] (format "%s %.2f" (name k) (double v)))
                                                           (take 3 (sort-by (comp - val) c)))))
                         ""))))
    (let [n (count rows)
          person-agree (count (filter :same-person? rows))
          both (count (filter :same? rows))]
      (println "requests:" n "| same person (or nobody):" person-agree "| same person and likelihood:" both)
      (println "old nobody:" (count (filter (comp :nobody :old) rows)) "| new nobody:" (count (filter (comp :nobody :new) rows)))
      (println "model:" (str/join ", " (distinct (keep :model rows)))
               "| avg prompt tokens:" (when (pos? n) (quot (reduce + (keep :tokens rows)) n))
               "| cost:" (format "$%.6f" (double cost))))
    {:rows rows :calls (count rows) :cost cost}))
