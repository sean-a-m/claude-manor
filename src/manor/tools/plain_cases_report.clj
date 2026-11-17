(ns manor.tools.plain-cases-report
  "Readable reports of interpreter-case results (manor.tools.plain-cases):
  `report`, a suite's results as markdown, and `compare-report`, two
  results files side by side. Also the command line:

    clojure -M:plain-cases run [--approach first|chain|refuse] [--only id,id] [--kinds k,k]
                               [--repeat N] [--max-cost USD] [--label name] [--model id] [--effort low]
    clojure -M:plain-cases compare <a/results.edn> <b/results.edn> [out.md]
    clojure -M:plain-cases list"
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [manor.tools.plain-cases :as cases]))

(defn- trunc [s n]
  (let [s (str s)] (if (> (count s) n) (str (subs s 0 n) "…") s)))

(defn- one-line [s] (str/replace (str s) #"\s*\n\s*" " | "))

(defn- pct [{:keys [runs passed]}]
  (if (pos? runs) (format "%d/%d (%.0f%%)" passed runs (* 100.0 (/ passed runs))) "0/0"))

(defn summary-table
  "The summary as a markdown table: a row per kind, then the total."
  [{:keys [total by-kind]}]
  (str/join "\n"
            (concat ["| kind | passed | actions done | interpreter calls | cost |"
                     "|---|---|---|---|---|"]
                    (for [[k row] (concat by-kind [["**total**" total]])]
                      (format "| %s | %s | %d | %d | $%.4f |" (if (keyword? k) (name k) k) (pct row)
                              (:actions row) (:interpreter-calls row) (double (:cost row)))))))

(defn- call-line [{:keys [tool args reply carried? mistake?]}]
  (str "- `" tool " " (pr-str args) "`"
       (cond mistake? " (own mistake)" (not carried?) " (not carried out)" :else "")
       "\n  - reply: " (trunc (one-line reply) 500)))

(defn- case-section [{:keys [case kind rep situation agent says calls texts thoughts feedback checks pass? cost error]}]
  (str "### " (if pass? "pass" "FAIL") " " case " #" rep " (" (name kind) ")\n\n"
       "Situation `" situation "`, " agent ". Says:\n\n> " (one-line says) "\n\n"
       (when error (str "**Error:** " error "\n\n"))
       (when (seq thoughts) (str "Thoughts: " (trunc (one-line (str/join " || " thoughts)) 1200) "\n\n"))
       (if (seq calls) (str "Calls:\n" (str/join "\n" (map call-line calls)) "\n\n") "No calls.\n\n")
       (when (seq texts) (str "Text: " (trunc (one-line (str/join " || " texts)) 600) "\n\n"))
       "Feedback: " (trunc (one-line feedback) 700) "\n\n"
       "Checks: " (str/join "; " (for [{:keys [check pass? detail]} checks]
                                  (str (if pass? "ok " "**FAIL** ") (name check) (when-not pass? (str " (" detail ")")))))
       (format "\n\nCost $%.4f\n" (double cost))))

(defn report
  "A suite's results (`cases/run-suite`'s value) as markdown."
  [{:keys [suite summary results]}]
  (str "# Interpreter cases: " (:id suite) "\n\n"
       "Approach `" (name (:approach suite)) "`, interpreter `" (pr-str (:interpreter suite)) "`, "
       "repeat " (:repeat suite) ", played " (:played suite) " of " (* (:repeat suite) (:chosen suite)) " runs. "
       "Git " (pr-str (:git suite)) ", templates " (:templates-digest suite) ", cases " (:cases-digest suite) ".\n\n"
       (summary-table summary) "\n\n"
       "Failed: " (str/join ", " (distinct (map :case (remove :pass? results)))) "\n\n"
       "## Cases\n\n"
       (str/join "\n" (map case-section results))))

(defn- by-case
  "Pass counts per case id: {id [passed runs]}."
  [results]
  (into (sorted-map) (map (fn [[id rs]] [id [(count (filter :pass? rs)) (count rs)]])) (group-by :case results)))

(defn compare-report
  "Two results (`cases/read-results` values) as markdown: each suite, the
  summaries side by side, and the cases whose pass counts differ, with
  the tools each made."
  [a b]
  (let [ca (by-case (:results a)) cb (by-case (:results b))
        tools (fn [res id] (str/join " / " (for [r (:results res) :when (= id (:case r))]
                                             (str/join "," (map :tool (cases/effective-calls r))))))
        kinds (sort (distinct (concat (keys (get-in a [:summary :by-kind])) (keys (get-in b [:summary :by-kind])))))]
    (str "# Interpreter cases compared\n\n"
         "- A: " (get-in a [:suite :id]) " " (pr-str (select-keys (:suite a) [:approach :git :templates-digest :cases-digest])) "\n"
         "- B: " (get-in b [:suite :id]) " " (pr-str (select-keys (:suite b) [:approach :git :templates-digest :cases-digest])) "\n\n"
         (when (not= (get-in a [:suite :cases-digest]) (get-in b [:suite :cases-digest]))
           "**The cases files differ**: compare the counts with care.\n\n")
         "| kind | A | B |\n|---|---|---|\n"
         (str/join "\n" (for [k kinds]
                          (str "| " (name k) " | " (pct (get-in a [:summary :by-kind k] {:runs 0}))
                               " | " (pct (get-in b [:summary :by-kind k] {:runs 0})) " |")))
         (format "\n| **total** | %s, $%.4f | %s, $%.4f |\n\n"
                 (pct (get-in a [:summary :total])) (double (get-in a [:summary :total :cost]))
                 (pct (get-in b [:summary :total])) (double (get-in b [:summary :total :cost])))
         "## Cases that differ\n\n| case | A | B | A did | B did |\n|---|---|---|---|---|\n"
         (str/join "\n" (for [id (sort (distinct (concat (keys ca) (keys cb))))
                              :when (not= (ca id) (cb id))]
                          (str "| " id " | " (some->> (ca id) (str/join "/")) " | " (some->> (cb id) (str/join "/"))
                               " | " (tools a id) " | " (tools b id) " |")))
         "\n")))

;; ---------------------------------------------------------------------------
;; Command line

(defn- parse-opts [args]
  (loop [[a v & more :as args] args, acc {}]
    (if (empty? args)
      acc
      (let [list-of #(vec (remove str/blank? (str/split % #",")))]
        (case a
          "--approach" (recur more (assoc acc :approach (keyword v)))
          "--only" (recur more (assoc acc :only (list-of v)))
          "--kinds" (recur more (assoc acc :kinds (mapv keyword (list-of v))))
          "--repeat" (recur more (assoc acc :repeat (parse-long v)))
          "--max-cost" (recur more (assoc acc :max-cost (parse-double v)))
          "--label" (recur more (assoc acc :label v))
          "--cases" (recur more (assoc acc :cases-file v))
          "--model" (recur more (assoc-in acc [:interpreter :id] v))
          "--effort" (recur more (assoc-in acc [:interpreter :reasoning] {:effort v}))
          (throw (ex-info (str "unknown option " a) {})))))))

(defn -main [& [cmd & args]]
  (case cmd
    "run" (let [opts (parse-opts args)
                opts (cond-> opts
                       (:interpreter opts) (update :interpreter #(merge cases/default-interpreter %)))]
            (println (summary-table (:summary (cases/run-suite opts)))))
    "compare" (let [[fa fb out] args
                    text (compare-report (cases/read-results fa) (cases/read-results fb))]
                (if out (spit out text) (println text)))
    "list" (doseq [c (:cases (cases/load-cases))]
             (println (format "%-24s %-14s %s" (:id c) (name (:kind c)) (trunc (one-line (:says c)) 90))))
    (println "usage: clojure -M:plain-cases run|compare|list ... (see docs/plain-harness.md)"))
  (shutdown-agents)
  (System/exit 0))
