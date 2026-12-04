(ns traversal-eval
  "Written cases for the traversal decision (docs/archived/traversal-design.md,
  sections 7, 9, 11 and 13; docs/archived/between-design.md, section 9, for records
  of what lies between two places, under a place's :way_in) against the
  real decision model. Costs money: one
  call a case, about $0.00004 each.

    clojure -M:dev -e \"(require 'traversal-eval) (do (traversal-eval/evaluate {}) nil)\"
    ;; a route contrast: {:ids #{\"p1-on\" \"p1-back\"}}; another model: {:model \"...\"}

  The cases, dev/traversal_cases.edn, are one map a line, each a state in
  the shape `manor.judging.traversal/state` gives (:moving-agent, :from, :to,
  :route, :places, each place with :walk saying whether it is left, passed
  through or entered). Cases with no explicit route infer it from their
  listed places. The cases span invented settings, with each candidate's wanted
  outcome (:expect :stops or :passes), a one-line :why and :ambiguous? where
  it could be read either way. The questions are built by
  `manor.judging.traversal/questions` from the shared templates, so a
  wording change is tried here before it is used. The expectations are
  stripped from the state sent. Nothing is written to a run; results are
  printed and returned."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [manor.io.decisions :as decisions]
            [manor.judging.traversal :as traversal]))

(def cases-file "dev/traversal_cases.edn")

(def model "~typesafe/jev-latest")

(defn cases []
  (with-open [r (io/reader cases-file)]
    (mapv edn/read-string (remove str/blank? (line-seq r)))))

(def ^:private labels [:expect :why :ambiguous?])

(defn- route
  "A case's :route when it gives none: the place left, the places it says
  the walk passes through, and the destination, in that order."
  [{:keys [from to places]}]
  (vec (concat [from] (map :name (filter #(= "passing through" (:walk %)) places)) [to])))

(defn sent-state
  "The state of `case` as the model reads it: without the id and the
  labels, and with its :route (its own, or `route`)."
  [case]
  (-> (dissoc case :id)
      (assoc :route (or (:route case) (route case)))
      (update :places (fn [places]
                        (mapv (fn [p] (cond-> p
                                        (:people p) (update :people (fn [ps] (mapv #(apply dissoc % labels) ps)))
                                        (:way_in p) (update :way_in (fn [ws] (mapv #(apply dissoc % labels) ws)))))
                              places)))))

(defn request
  "The decision request for `case`: its state and one question per
  candidate, as `manor.judging.traversal/questions` makes them (rendered
  with the default setting)."
  [model case]
  (let [state (sent-state case)]
    {:model model :state state :questions (traversal/questions {} state)}))

(defn- rows
  "One row per candidate of `case`, people and records on the way in,
  with the probability from `answers`."
  [case answers]
  (for [[i place] (map-indexed vector (:places case))
        [k c] (concat (map-indexed (fn [j c] [(traversal/question-key i j) c]) (:people place))
                      (map-indexed (fn [j c] [(traversal/connection-key i j) c]) (:way_in place)))
        :let [p (get-in answers [k :noul])
              stops? (traversal/stops? p)]]
    {:case (:id case) :candidate (:name c) :place (:name place) :walk (:walk place) :p p :expect (:expect c)
     :ambiguous? (boolean (:ambiguous? c)) :agrees? (= (:expect c) (if stops? :stops :passes))
     :why (:why c)}))

(defn evaluate
  "Send every case (or those in `ids`) once to `model`; print per candidate
  the probability, the expectation and whether `stops?` agrees, then calls
  and cost. Returns {:rows :calls :cost}."
  [{:keys [ids] model' :model}]
  (let [decider (decisions/openrouter)
        chosen (filter #(or (nil? ids) (ids (:id %))) (cases))
        results (vec (for [c chosen]
                       (let [resp (decisions/decide decider (request (or model' model) c))]
                         {:rows (rows c (:answers resp)) :cost (or (get-in resp [:usage :cost]) 0)
                          :model (:model resp)})))
        all (mapcat :rows results)
        cost (reduce + (map :cost results))]
    (doseq [{:keys [case candidate place walk p expect ambiguous? agrees? why]} all]
      (println (format "%-4s %-22s %-24s %-15s %.2f %-6s%s %s | %s" case candidate place walk p (name expect)
                       (if ambiguous? "?" " ") (if agrees? "ok  " "MISS") why)))
    (let [clear (remove :ambiguous? all)]
      (println "agreement: clear" (count (filter :agrees? clear)) "/" (count clear)
               "| ambiguous" (count (filter :agrees? (filter :ambiguous? all))) "/" (count (filter :ambiguous? all))))
    (println "model:" (str/join ", " (distinct (keep :model results))) "| calls:" (count results)
             "| cost:" (format "$%.6f" (double cost)))
    {:rows (vec all) :calls (count results) :cost cost}))
