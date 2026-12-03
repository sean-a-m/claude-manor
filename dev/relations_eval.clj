(ns relations-eval
  "Calibration harness for Jev-scored interpersonal relation shifts.
  Tests the production decision templates and `manor.judging.relations/request`
  across real conversations from Claudeworth & Palace Court plus orthogonality
  and non-conversation cases (act-on, spend-time, traversal stop, betrayal).

    clojure -M:dev -e \"(require 'relations-eval) (relations-eval/evaluate {})\"

  Costs money: one Jev call per case, ~$0.00003 each (~$0.0004 for all 13)."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [manor.core.relations :as relations]
            [manor.io.decisions :as decisions]
            [manor.judging.relations :as judging-relations]
            [manor.settings :as settings]))

(def cases-file "dev/relations_cases.edn")
(def model "~typesafe/jev-latest")
(def deadzone (get-in (relations/config {} true) [:tuning :deadzone]))

(defn cases []
  (with-open [r (java.io.PushbackReader. (io/reader cases-file))]
    (vec (take-while #(not= % ::eof) (repeatedly #(edn/read {:eof ::eof} r))))))

(defn- stub-world [{:keys [setting participants]}]
  (let [pack-path (if (= :palace setting) "settings/qing-palace" settings/default-path)]
    {:state {:setting-pack (settings/load-pack pack-path)}
     :agents (into {}
                   (for [{:keys [id name position]} participants]
                     [id {:id id :name name :role :npc :status :active :position position}]))}))

(defn build-request
  "Build a Jev decision request for calibration case `c` via the production
  `manor.judging.relations/request` builder and templates."
  [m {:keys [participants interaction axes] :as c}]
  (let [world (stub-world c)
        cfg (relations/config world {:axis-order (vec axes)})
        req (judging-relations/request world cfg (assoc interaction :participants (mapv :id participants)))]
    (-> req
        (dissoc :meta)
        (assoc :model m))))

(defn- bucket [delta]
  (cond
    (<= delta (- deadzone)) :neg
    (>= delta deadzone) :pos
    :else :zero))

(defn- agrees? [expect delta]
  (let [b (bucket delta)]
    (case expect
      :zero (= b :zero)
      :pos (= b :pos)
      :neg (= b :neg)
      :zero-or-pos (boolean (#{:zero :pos} b))
      :zero-or-neg (boolean (#{:zero :neg} b))
      true)))

(defn evaluate [{:keys [ids] m :model}]
  (let [decider (decisions/openrouter)
        chosen (filter #(or (nil? ids) (ids (:id %))) (cases))
        first-legend (atom nil)
        results (vec (for [c chosen]
                       (let [req (build-request (or m model) c)
                             resp (decisions/decide decider req)]
                         (when (nil? @first-legend)
                           (reset! first-legend (select-keys (val (first (:answers resp))) [:score :legend :probabilities :confidence])))
                         {:case c :resp resp})))
        total-cost (reduce + 0.0 (map #(or (get-in % [:resp :usage :cost]) 0.0) results))
        total-pt (reduce + 0 (map #(or (get-in % [:resp :usage :prompt-tokens]) 0) results))
        checks (atom {:ok 0 :total 0})]
    (println "Sample score payload:" (pr-str @first-legend))
    (println)
    (doseq [{:keys [case resp]} results]
      (println (format "=== %s (%s) | pt=%d cost=$%.6f ==="
                       (:id case) (name (:kind case))
                       (or (get-in resp [:usage :prompt-tokens]) 0)
                       (double (or (get-in resp [:usage :cost]) 0.0))))
      (println "  Why:" (:why case))
      (doseq [[[from to] exp-map] (:expect case)]
        (let [parts (for [axis (:axes case)
                          :let [q-id (judging-relations/question-key from to axis)
                                raw (get-in resp [:answers q-id :score])
                                delta (relations/raw-delta raw)
                                exp (get exp-map axis)
                                ok? (agrees? exp delta)]]
                      (do
                        (swap! checks #(-> % (update :total inc) (cond-> ok? (update :ok inc))))
                        (format "%s=%+.2f(%s%s)" (name axis) delta (name (bucket delta))
                                (if ok? "" (str "!exp:" (name exp))))))]
          (println (format "  %-18s -> %-18s : %s" from to (str/join "  " parts))))))
    (println)
    (println (format "TOTAL: %d/%d axis checks matched (deadzone=%.2f) | %d calls | avg prompt=%.0f tok | total cost=$%.6f"
                     (:ok @checks) (:total @checks) deadzone (count results)
                     (/ (double total-pt) (max 1 (count results))) total-cost))
    {:results results :checks @checks :cost total-cost}))
