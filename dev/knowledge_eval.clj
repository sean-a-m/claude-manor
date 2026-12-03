(ns knowledge-eval
  "Phase 0 calibration harness for Jev hidden-knowledge evaluation.
  Tests the three decision prompt templates under resources/prompts/decisions/knowledge/
  (disclosed.md, uncovered.md, noticed.md) across 22 hand-crafted cases covering
  informal aliases, real-run scenarios, vague hints, coded talk, partial hearing,
  written text, activity discovery, and bystander witnessing.

    clojure -M:dev -e \"(require 'knowledge-eval) (knowledge-eval/evaluate {})\"
    ;; {:ids #{:alias-wine-pantry :palace-real-run-wardrobe}} for a subset

  Costs money: one Jev call per case, ~$0.00005 each (~$0.0012 for all 22)."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [manor.io.decisions :as decisions]
            [manor.prompts :as prompts]))

(def cases-file "dev/knowledge_cases.edn")
(def model "~typesafe/jev-latest")

(def uncovered-levels ["impossible" "unlikely" "even" "likely" "certain"])

(defn cases []
  (with-open [r (java.io.PushbackReader. (io/reader cases-file))]
    (vec (take-while #(not= % ::eof) (repeatedly #(edn/read {:eof ::eof} r))))))

(defn- parse-score-template
  "Split a rendered score template into {:question :criteria} from lines starting with '- '."
  [path text]
  (let [lines (str/split-lines text)
        criteria-lines (filter #(str/starts-with? (str/triml %) "- ") lines)
        question-lines (remove #(str/starts-with? (str/triml %) "- ") lines)
        question (str/trim (str/join "\n" (remove str/blank? question-lines)))
        criteria (mapv #(str/trim (subs (str/triml %) 2)) criteria-lines)]
    (when (or (str/blank? question) (< (count criteria) 2))
      (throw (ex-info (str "Bad knowledge decision template " path) {:path path})))
    {:question question :criteria criteria}))

(defn- check-key [idx] (keyword (str "q-" idx)))

(defn- build-question [kind {:keys [subject-idx listener worker bystander bystander-idx partial-hearing?]}]
  (let [path (str "hidden_things[" subject-idx "]")]
    (case kind
      :disclosed
      (let [{:keys [question criteria]}
            (parse-score-template "decisions/knowledge/disclosed.md"
                                  (prompts/render {} "decisions/knowledge/disclosed.md" {:listener listener}))
            full-q (if partial-hearing?
                     (str question "\n\n"
                          (prompts/render {} "decisions/knowledge/heard-only.md" {:listener listener}))
                     question)]
        {:type :score
         :instructions {:hidden_thing (str "`" path "`")
                        :listener listener
                        :question full-q}
         :criteria criteria})

      :uncovered
      (let [{:keys [question criteria]}
            (parse-score-template "decisions/knowledge/uncovered.md"
                                  (prompts/render {} "decisions/knowledge/uncovered.md" {:worker worker}))]
        {:type :score
         :instructions {:hidden_thing (str "`" path "`")
                        :worker worker
                        :question question}
         :criteria criteria})

      :noticed
      (let [{:keys [question criteria]}
            (parse-score-template "decisions/knowledge/noticed.md"
                                  (prompts/render {} "decisions/knowledge/noticed.md" {:bystander bystander}))]
        {:type :score
         :instructions {:hidden_thing (str "`" path "`")
                        :bystander (str "`bystanders[" bystander-idx "]`")
                        :question question}
         :criteria criteria}))))

(defn build-request [m {:keys [kind state checks]}]
  {:model m
   :state state
   :questions (into (sorted-map)
                    (map-indexed (fn [idx ch] [(check-key idx) (build-question kind ch)]) checks))})

(defn- most-probable-level [levels {:keys [probabilities score]}]
  (let [idx (if (seq probabilities)
              (parse-long (name (key (apply max-key val (sort-by key probabilities)))))
              (Math/round (double score)))]
    (nth levels (-> idx (max 0) (min (dec (count levels)))))))

(defn- score-agrees? [kind expect {:keys [score] :as ans}]
  (case kind
    (:disclosed :noticed)
    (case expect
      :yes (>= score 1.4)
      :no  (< score 1.4))

    :uncovered
    (let [lvl (most-probable-level uncovered-levels ans)]
      (case expect
        :high            (boolean (#{"likely" "certain"} lvl))
        :mid-or-high     (boolean (#{"even" "likely" "certain"} lvl))
        :unlikely-or-even (boolean (#{"unlikely" "even"} lvl))
        :impossible      (= "impossible" lvl)
        :low             (boolean (#{"impossible" "unlikely"} lvl))))))

(defn- format-probs [{:keys [probabilities]}]
  (when (seq probabilities)
    (str "[" (str/join " " (for [[k v] (sort-by key probabilities)]
                             (format "%s:%.2f" (name k) (double v)))) "]")))

(defn evaluate
  "Run the Phase 0 calibration cases against Jev. Options:
    :ids   set of case keywords to run (default: all)
    :model decision model id (default: ~typesafe/jev-latest)"
  [{:keys [ids] m :model}]
  (let [decider (decisions/openrouter)
        chosen (filter #(or (nil? ids) (ids (:id %))) (cases))
        results (vec (for [c chosen]
                       (let [req (build-request (or m model) c)
                             resp (decisions/decide decider req)]
                         {:case c :resp resp})))
        total-cost (reduce + 0.0 (map #(or (get-in % [:resp :usage :cost]) 0.0) results))
        total-pt (reduce + 0 (map #(or (get-in % [:resp :usage :prompt-tokens]) 0) results))
        counts (atom {:ok 0 :total 0 :by-kind {}})]
    (doseq [{:keys [case resp]} results]
      (let [{:keys [id kind why state checks]} case]
        (println (format "=== %s (%s) | pt=%d cost=$%.6f ==="
                         (name id) (name kind)
                         (or (get-in resp [:usage :prompt-tokens]) 0)
                         (double (or (get-in resp [:usage :cost]) 0.0))))
        (println "  Why:" why)
        (doseq [[idx {:keys [subject-idx listener worker bystander expect]}] (map-indexed vector checks)
                :let [ans (get-in resp [:answers (check-key idx)])
                      score (double (:score ans))
                      ok? (score-agrees? kind expect ans)
                      thing-name (get-in state [:hidden_things subject-idx :name])
                      who (or listener worker bystander)
                      extra (if (= :uncovered kind)
                              (str " lvl=" (most-probable-level uncovered-levels ans))
                              "")]]
          (swap! counts (fn [st]
                          (-> st
                              (update :total inc)
                              (cond-> ok? (update :ok inc))
                              (update-in [:by-kind kind :total] (fnil inc 0))
                              (cond-> ok? (update-in [:by-kind kind :ok] (fnil inc 0))))))
          (println (format "  %-4s %-28s -> %-14s score=%.2f%s %s (exp:%s)"
                           (if ok? "OK" "MISS")
                           thing-name who score extra
                           (or (format-probs ans) "")
                           (name expect))))))
    (println)
    (doseq [[k {:keys [ok total]}] (sort-by key (:by-kind @counts))]
      (println (format "  %-10s: %d/%d" (name k) ok total)))
    (println (format "TOTAL: %d/%d checks matched | %d calls | avg prompt=%.0f tok | total cost=$%.6f | model=%s"
                     (:ok @counts) (:total @counts) (count results)
                     (/ (double total-pt) (max 1 (count results)))
                     total-cost
                     (str/join ", " (distinct (keep #(get-in % [:resp :model]) results)))))
    {:results results :counts @counts :cost total-cost}))
