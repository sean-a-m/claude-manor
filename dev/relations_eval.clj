(ns relations-eval
  "Calibration harness for Jev-scored interpersonal relation shifts.
  Tests 5-point continuous :score deltas across real conversations from
  Claudeworth & Palace Court plus orthogonality and non-conversation cases
  (act-on, spend-time, traversal stop, betrayal).

    clojure -M:dev -e \"(require 'relations-eval) (relations-eval/evaluate {})\"

  Costs money: one Jev call per case, ~$0.00003 each (~$0.0004 for all 13)."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [manor.io.decisions :as decisions]))

(def cases-file "dev/relations_cases.edn")
(def model "~typesafe/jev-latest")
(def deadzone 0.35)

(defn cases []
  (with-open [r (java.io.PushbackReader. (io/reader cases-file))]
    (vec (take-while #(not= % ::eof) (repeatedly #(edn/read {:eof ::eof} r))))))

(defn- q-key [from to axis]
  (keyword (str from "__" to "__" (name axis))))

(defn- fill [s perceiver target]
  (-> s
      (str/replace "%P" perceiver)
      (str/replace "%T" target)))

(def axis-templates
  {:warmth
   {:question "Judge ONLY from %P's point of view, reacting to what %T did or said to %P (not what %P did to %T). How does %T's conduct here shift %P's personal warmth and goodwill toward %T?"
    :criteria
    ["Strong drop (-2): %T was cruel, hostile, humiliating, or deeply offensive toward %P."
     "Slight drop (-1): %T was rude, cold, annoying, dismissive, or mildly unfair toward %P."
     "Unchanged (0): %T acted with routine politeness, ordinary duty, or gave %P no new personal reason to feel warmer or colder."
     "Slight rise (+1): %T showed genuine kindness, thoughtful backing, or warm personal regard toward %P beyond duty."
     "Strong rise (+2): %T showed deep loyalty, real sacrifice, or heartfelt protection for %P."]}
   :trust
   {:question "Judge ONLY from %P's point of view, reacting to what %T did or said (not what %P did). How does %T's conduct here shift %P's trust in %T's honesty, discretion, and reliability?"
    :criteria
    ["Strong drop (-2): %T deceived, betrayed, stole from, broke a confidence of, or threatened %P."
     "Slight drop (-1): %T was evasive, indiscreet, careless with something sensitive, or gave %P a small reason to doubt them."
     "Unchanged (0): %T gave %P no new evidence for or against trusting them (ordinary duty or routine talk)."
     "Slight rise (+1): %T kept their word, spoke candidly, handled a sensitive matter reliably, or backed %P up."
     "Strong rise (+2): %T proved loyal under real risk, kept a dangerous secret, or protected %P at personal cost."]}
   :respect
   {:question "Judge ONLY from %P's point of view, reacting to what %T did or said (not what %P did). How does %T's conduct here shift %P's respect for %T's competence, judgment, and standing?"
    :criteria
    ["Strong drop (-2): %T showed glaring incompetence, foolishness, cowardice, disgraceful conduct, or pettiness."
     "Slight drop (-1): %T made a noticeable blunder, showed poor judgment, lost composure, or handled things weakly."
     "Unchanged (0): %T acted with ordinary competence or routine conduct that neither raised nor lowered %P's regard."
     "Slight rise (+1): %T showed clear skill, composure, sound judgment, or principled firmness."
     "Strong rise (+2): %T showed impressive mastery, moral courage, sharp insight, or commanding authority."]}
   :fear
   {:question "Judge ONLY from %P's point of view, reacting to what %T did or said (not what %P did). Does %T's conduct here make %P more afraid of harm, punishment, or retaliation from %T?"
    :criteria
    ["Strong drop (-2): %T clearly reassured %P that %T means no harm or cannot punish %P."
     "Slight drop (-1): %T treated %P more gently than feared, easing %P's apprehension."
     "Unchanged (0): %T did not threaten, intimidate, punish, or endanger %P (ignore anything %P did to %T)."
     "Slight rise (+1): %T issued a sharp warning, veiled threat, or harsh display of power against %P."
     "Strong rise (+2): %T struck, severely punished, physically endangered, or directly menaced %P."]}})

(defn build-request [m {:keys [participants interaction axes]}]
  (let [by-id (into {} (map (juxt :id identity)) participants)
        pairs (for [a participants, b participants :when (not= (:id a) (:id b))] [(:id a) (:id b)])
        questions (into {}
                        (for [[from to] pairs
                              axis axes
                              :let [{:keys [question criteria]} (axis-templates axis)
                                    p-name (:name (by-id from))
                                    t-name (:name (by-id to))]]
                          [(q-key from to axis)
                           {:type :score
                            :instructions {:perceiver p-name
                                           :target t-name
                                           :question (fill question p-name t-name)}
                            :criteria (mapv #(fill % p-name t-name) criteria)}]))]
    {:model m
     :state {:participants participants :interaction interaction}
     :questions questions}))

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
                          :let [raw (get-in resp [:answers (q-key from to axis) :score])
                                delta (- (double raw) 2.0)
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
