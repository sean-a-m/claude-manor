(ns manor.tools.plain-run-report
  "Metrics of a run on the plain interface, from its llm log and events
  (docs/plain-harness.md): per character message, whether an action was
  done; interpreter calls per accepted action; messages per turn; counts of
  rejections, questions back, \"rest not done\", forfeits and own
  mistakes; actions by tool; cost split between characters, the
  interpreter and the rest. It only reads the run directory, so it works on
  any run, the user's under runs/ included.

    clojure -M:plain-report report <run-dir> [out.md]
    clojure -M:plain-report play <scenario> [--rounds N] [--max-cost USD] [--plain-calls chain] [--label name]

  `play` is a thin wrapper over the engine: a new run under test-runs/ on
  :interface :plain with the reviewed runs' models, at most `max-rounds`
  rounds, then its report. It calls real models and costs money.

  What is read from the log is structure: who called, which tools, and the
  engine's own reply prefixes (`rejected:`, `error:`, `not done:`), never
  what the models wrote."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [manor.engine :as e]
            [manor.engine.plain :as plain]
            [manor.io.store :as store]
            [manor.tools.plain-cases :as pc]))

(defn- reply-kind
  "What the engine's reply to a call says happened: :not-done (a later call
  of a response not carried out), :rejected, :error, or :ok."
  [content]
  (condp re-find (str content)
    #"^(not done|ignored):" :not-done
    #"^rejected:" :rejected
    #"^error:" :error
    :ok))

(defn- character-entry?
  "A plain character's own message: a call with no tools by someone other
  than the interpreter (and not a decision model's)."
  [{:keys [agent tools decision?]}]
  (and (not= plain/interpreter agent) (not decision?) (empty? tools)))

(defn messages
  "The character messages of llm log `entries`, each with the interpreter
  calls made for it: {:agent :round :text :interpreted [entry ...] :usage}.
  The driver logs a message's interpreter calls before the message itself."
  [entries]
  (first
   (reduce (fn [[acc pending] {:keys [agent for] :as en}]
             (cond
               (= plain/interpreter agent) [acc (update pending for (fnil conj []) en)]
               (character-entry? en) [(conj acc {:agent agent :round (:round en)
                                                 :text (get-in en [:response :content])
                                                 :finish-reason (:finish-reason en)
                                                 :usage (:usage en)
                                                 :interpreted (get pending agent [])})
                                      (dissoc pending agent)]
               :else [acc pending]))
           [[] {}] entries)))

(defn- calls-of
  "The calls of an interpreter entry with the engine's replies: [{:tool :kind}]."
  [{:keys [response replies]}]
  (let [reply-of (into {} (map (juxt :tool_call_id :content)) replies)]
    (vec (for [{:keys [id function]} (:tool_calls response)]
           {:tool (:name function) :kind (reply-kind (get reply-of id))}))))

(defn message-outcome
  "What came of one message: the calls of its last interpreter call (the
  earlier ones were corrected own mistakes, on the present driver), and
  counts. :accepted are those the engine carried out without refusing."
  [{:keys [interpreted] :as m}]
  (let [last-entry (last interpreted)
        calls (when last-entry (calls-of last-entry))
        accepted (filterv #(= :ok (:kind %)) calls)]
    (assoc m
           :interpreter-calls (count interpreted)
           :own-mistakes (max 0 (dec (count interpreted)))
           :question-back? (boolean (and last-entry (empty? calls)
                                         (not (str/blank? (get-in last-entry [:response :content])))))
           :accepted (mapv :tool accepted)
           :rejected (count (filter #(#{:rejected :error} (:kind %)) calls))
           :rest-not-done? (boolean (some #(= :not-done (:kind %)) calls))
           :action? (boolean (seq accepted)))))

(defn- cost-of [entries] (reduce + 0.0 (keep #(get-in % [:usage :cost]) entries)))

(defn- ratio [a b] (if (pos? b) (/ (double a) b) 0.0))

(defn metrics
  "The plain-interface metrics of the run in `dir` (see the namespace doc)."
  [dir]
  (let [entries (store/read-llm dir)
        events (store/read-events dir)
        ms (mapv message-outcome (messages entries))
        turns (group-by (juxt :agent :round) ms)
        n (count ms)
        accepted (mapcat :accepted ms)
        interp (filter #(= plain/interpreter (:agent %)) entries)
        chars (filter character-entry? entries)]
    {:dir (str dir)
     :rounds (count (filter #(= :round/ended (:type %)) events))
     :messages n
     :messages-with-action (count (filter :action? ms))
     :turns (count turns)
     :messages-per-turn (ratio n (count turns))
     :interpreter-calls (count interp)
     :interpreter-calls-per-accepted-action (ratio (count interp) (count accepted))
     :accepted-actions (count accepted)
     :rejections (reduce + (map :rejected ms))
     :questions-back (count (filter :question-back? ms))
     :rest-not-done (count (filter :rest-not-done? ms))
     :own-mistakes (reduce + (map :own-mistakes ms))
     :forfeits (count (filter #(= :action/forfeited (:type %)) events))
     :actions-by-tool (into (sorted-map) (frequencies accepted))
     :cost {:characters (cost-of chars)
            :interpreter (cost-of interp)
            :other (- (cost-of entries) (cost-of chars) (cost-of interp))
            :total (cost-of entries)}
     :by-agent (into (sorted-map)
                     (for [[agent ams] (group-by :agent ms)]
                       [agent {:messages (count ams) :with-action (count (filter :action? ams))
                               :questions-back (count (filter :question-back? ams))}]))
     :per-message ms}))

(defn- trunc [s n] (let [s (str/replace (str s) #"\s*\n\s*" " | ")] (if (> (count s) n) (str (subs s 0 n) "…") s)))

(defn report
  "The metrics as markdown, with a line per message."
  [{:keys [cost per-message] :as m}]
  (str "# Plain interface run report: " (:dir m) "\n\n"
       "| metric | value |\n|---|---|\n"
       (str/join "\n" (for [k [:rounds :turns :messages :messages-with-action :messages-per-turn :accepted-actions
                               :interpreter-calls :interpreter-calls-per-accepted-action :rejections :questions-back
                               :rest-not-done :own-mistakes :forfeits]]
                        (let [v (get m k)] (str "| " (name k) " | " (if (float? v) (format "%.2f" v) v) " |"))))
       "\n\n**Cost:** " (format "characters $%.4f, interpreter $%.4f, other $%.4f, total $%.4f"
                                (:characters cost) (:interpreter cost) (:other cost) (:total cost))
       "\n\n**Actions by tool:** " (str/join ", " (for [[t c] (:actions-by-tool m)] (str t " " c)))
       "\n\n## By agent\n\n| agent | messages | with an action | questions back |\n|---|---|---|---|\n"
       (str/join "\n" (for [[a {:keys [messages with-action questions-back]}] (:by-agent m)]
                        (str "| " a " | " messages " | " with-action " | " questions-back " |")))
       "\n\n## Messages\n\n"
       (str/join "\n" (for [{:keys [agent round text accepted rejected question-back? rest-not-done? own-mistakes]} per-message]
                        (str "- r" round " " agent ": " (trunc text 160) "\n  → "
                             (cond (seq accepted) (str/join ", " accepted)
                                   question-back? "question back"
                                   :else "nothing")
                             (when (pos? rejected) (str "; " rejected " refused"))
                             (when rest-not-done? "; rest not done")
                             (when (pos? own-mistakes) (str "; " own-mistakes " own mistakes")))))
       "\n"))

(defn write-report!
  "Write `dir`'s report to `out` (default: plain-report.md beside the
  run's own files, only for runs under test-runs/; elsewhere print it)."
  [dir out]
  (let [text (report (metrics dir))]
    (cond out (spit out text)
          (str/starts-with? (str dir) (str store/test-runs-root)) (spit (io/file dir "plain-report.md") text)
          :else (println text))
    text))

(def max-rounds
  "The most rounds `play` runs (real-run rule: short checks only)."
  4)

(defn play!
  "Play `rounds` rounds (at most `max-rounds`) of `scenario` on :plain under
  test-runs/, with the reviewed runs' settings: characters on
  deepseek-v4.1-flash-1017 without reasoning, the interpreter with low
  reasoning (`pc/default-interpreter`; `effort` sets another). More
  rounds than `max-rounds` only with `long?`, for a run the user agreed
  to. Returns the run's directory."
  [scenario {:keys [rounds max-cost plain-calls label effort long?] :or {rounds 2 max-cost 0.10}}]
  (when (and (> rounds max-rounds) (not long?))
    (throw (ex-info (str "at most " max-rounds " rounds; ask for a longer run") {:rounds rounds})))
  (let [run (e/start-run scenario (cond-> {:test? true :interface :plain
                                           :model "deepseek/deepseek-v4.1-flash-1017" :reasoning {:effort "none"}
                                           :interpreter (cond-> pc/default-interpreter
                                                          effort (assoc :reasoning {:effort effort}))
                                           :provider pc/default-provider
                                           :max-rounds rounds :max-cost max-cost
                                           :run-id (str "plain-" (or label (name scenario)) "-"
                                                        (.format (java.time.LocalDateTime/now)
                                                                 (java.time.format.DateTimeFormatter/ofPattern "yyyyMMdd-HHmmss")))}
                                    plain-calls (assoc :plain-calls plain-calls)))]
    (e/auto! run rounds)
    (e/wait-idle run 3600000)
    (e/stop-run run)
    (.awaitTermination ^java.util.concurrent.ExecutorService (:exec run) 60 java.util.concurrent.TimeUnit/SECONDS)
    (:dir run)))

(defn- parse-play [args]
  (loop [[a v & more :as args] args, acc {}]
    (if (empty? args) acc
        (case a
          "--rounds" (recur more (assoc acc :rounds (parse-long v)))
          "--max-cost" (recur more (assoc acc :max-cost (parse-double v)))
          "--plain-calls" (recur more (assoc acc :plain-calls (keyword v)))
          "--label" (recur more (assoc acc :label v))
          "--effort" (recur more (assoc acc :effort v))
          "--long" (recur (rest args) (assoc acc :long? true))
          (throw (ex-info (str "unknown option " a) {}))))))

(defn -main [& [cmd x & args]]
  (case cmd
    "report" (write-report! (io/file x) (first args))
    "play" (let [dir (play! (keyword x) (parse-play args))]
             (write-report! dir nil)
             (println (str "run: " dir "\nreport: " (io/file dir "plain-report.md"))))
    (println "usage: clojure -M:plain-report report <run-dir> [out.md] | play <scenario> [--rounds N] [--max-cost USD] [--plain-calls chain] [--effort low|medium|high] [--long]"))
  (shutdown-agents)
  (System/exit 0))
