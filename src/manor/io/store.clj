(ns manor.io.store
  "Run persistence. A run is a directory (runs/ or test-runs/, see below):

    runs/<id>/config.edn   scenario, seed, options
    runs/<id>/events.edn   one stamped event per line (append-only; the truth)
    runs/<id>/llm/         the model calls, zstd-compressed (see the llm log below)
    runs/<id>/llm.edn      the same, uncompressed, in runs made before llm/
    runs/<id>/world-start.edn  the world file the run started from, if any
    runs/<id>/map.edn      the live map in world-file format (output only)
    runs/<id>/outbox/      files written by act bridges, if any
    runs/<id>/mcp-<name>.log  stderr of the run's MCP servers, if any
    runs/<id>/pi/          pi MCP server sessions and workspaces, if any

  The world is rebuilt by replaying events.edn, so the model is never called
  during a replay.

  Real runs live under runs/. Runs started with the option :test? true
  (tests, ad-hoc checks, experiments) live under test-runs/. The test runner
  isolates each invocation below test-runs/tests/ and never deletes runs.
  Clean up manually when no runs are active, keeping any paid model evidence.

  The llm log holds one model call per line (prompt, response, usage), as
  EDN, in zstd files llm/day-NNN.PP.edn.zst: one or more parts per game day
  NNN. Each time a run opens a day's log (a new day, or a load) it starts a
  new part PP, since a part cut off by a kill or crash can't be continued.
  Every entry is flushed as it's written, so a kill loses at most the entry
  being written, and readers drop a part's cut-off last line. `zstdcat`
  reads the parts as they are."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str])
  (:import (com.github.luben.zstd ZstdInputStream ZstdOutputStream)
           (java.io BufferedReader InputStreamReader)
           (java.nio.charset StandardCharsets)
           (java.time LocalDateTime)
           (java.time.format DateTimeFormatter)))

(def runs-root "runs")

(def test-runs-root
  "Where :test? runs go. The test runner sets this JVM property for isolation;
  ordinary mock/ad-hoc runs still use test-runs/."
  (System/getProperty "manor.test-runs-root" "test-runs"))

(defn root [test?] (if test? test-runs-root runs-root))

(defn new-run-id [scenario-name]
  (str (name scenario-name) "-"
       (.format (LocalDateTime/now) (DateTimeFormatter/ofPattern "yyyyMMdd-HHmmss"))))

(defn run-dir
  ([id] (run-dir id false))
  ([id test?] (io/file (root test?) id)))

(defn- write-line! [file x]
  (io/make-parents file)
  (binding [*print-length* nil *print-level* nil *print-namespace-maps* false]
    (spit file (str (pr-str x) "\n") :append true)))

(defn- read-lines [file]
  (if (.exists (io/file file))
    (with-open [r (io/reader file)]
      (into [] (comp (remove str/blank?) (map edn/read-string)) (line-seq r)))
    []))

(defn- reduce-lines
  "Reduce `f` over the EDN values of `reader`'s complete lines. Text after
  the last newline is dropped: it was cut off by a kill or is still being
  written."
  [^java.io.Reader reader f init]
  (let [buf (char-array 65536)
        line (StringBuilder.)]
    (loop [acc init]
      (let [n (.read reader buf)]
        (if (neg? n)
          acc
          (recur (loop [acc acc i 0 start 0]
                   (cond
                     (= i n) (do (.append line buf start (- i start)) acc)
                     (= \newline (aget buf i))
                     (let [_ (.append line buf start (- i start))
                           s (.toString line)]
                       (.setLength line 0)
                       (recur (if (str/blank? s) acc (f acc (edn/read-string s))) (inc i) (inc i)))
                     :else (recur acc (inc i) start)))))))))

(defn write-config! [dir config]
  (io/make-parents (io/file dir "config.edn"))
  (binding [*print-namespace-maps* false]
    (spit (io/file dir "config.edn") (pr-str config))))

(defn read-config [dir] (edn/read-string (slurp (io/file dir "config.edn"))))

(defn append-event! [dir event] (write-line! (io/file dir "events.edn") event))

(defn read-events [dir] (read-lines (io/file dir "events.edn")))

;; ---------------------------------------------------------------------------
;; The llm log

(def ^:private window-log
  "zstd long-range window, 2^25 = 32 MB: a call's prompt mostly repeats the
  same caller's last one, often megabytes back. Up to 2^27, `zstdcat` needs
  no --long flag."
  25)

(def ^:private part-name #"day-(\d+)\.(\d+)\.edn\.zst")

(defn- llm-dir [dir] (io/file dir "llm"))

(defn- part-file [dir day part]
  (io/file (llm-dir dir) (format "day-%03d.%02d.edn.zst" day part)))

(defn- parts
  "The llm log's part files in `dir` as [day part file], in order."
  [dir]
  (->> (.listFiles (llm-dir dir))
       (keep #(when-let [[_ day part] (re-matches part-name (.getName ^java.io.File %))]
                [(parse-long day) (parse-long part) %]))
       (sort-by (juxt first second))))

(defn llm-files
  "The files of `dir`'s llm log in order: an old uncompressed llm.edn first,
  if there is one, then the parts."
  [dir]
  (let [legacy (io/file dir "llm.edn")]
    (cond->> (mapv #(nth % 2) (parts dir))
      (.exists legacy) (cons legacy))))

(defn llm-log? [dir] (boolean (seq (llm-files dir))))

(defn- zstd-writer [file]
  (io/make-parents file)
  (doto (ZstdOutputStream. (io/output-stream file) 3)
    (.setLong window-log)
    (.setCloseFrameOnFlush false)))

(defn- write-entry! [^ZstdOutputStream out entry]
  (let [line (binding [*print-length* nil *print-level* nil *print-namespace-maps* false]
               (str (pr-str entry) "\n"))]
    (.write out (.getBytes line StandardCharsets/UTF_8))
    (.flush out)))

(def ^:private open-logs
  "Every open llm log, closed by a shutdown hook so that Ctrl+C leaves whole
  parts. Readers cope without (a crash or kill -9), but zstdcat complains."
  (atom #{}))

(defonce ^:private shutdown-hook
  (delay (.addShutdownHook (Runtime/getRuntime)
                           (Thread. #(doseq [log @open-logs]
                                       (locking log
                                         (when-let [out (:out @log)] (.close ^ZstdOutputStream out))))))))

(defn llm-log
  "A run's llm log writer: no part is open until the first entry."
  []
  (atom nil))

(defn close-llm-log!
  "Close `log`'s open part, if any. Later entries open a new part."
  [log]
  (locking log
    (when-let [out (:out @log)] (.close ^ZstdOutputStream out))
    (reset! log nil)
    (swap! open-logs disj log)))

(defn append-llm!
  "Append `entry` to `dir`'s llm log in game day `day`, through the writer
  `log` (`llm-log`), and flush it. A new day, or a log not yet open, starts
  a new part."
  [log dir day entry]
  (locking log
    (when-not (= day (:day @log))
      (close-llm-log! log)
      @shutdown-hook
      (let [part (inc (reduce max 0 (keep (fn [[d p]] (when (= d day) p)) (parts dir))))]
        (reset! log {:day day :out (zstd-writer (part-file dir day part))})
        (swap! open-logs conj log)))
    (write-entry! (:out @log) entry)))

(defn write-llm-part!
  "Write `entries` to a whole new part of `dir`'s llm log, day `day`,
  part `part`, refusing to replace one. Part 0 sorts before every part
  a run writes (see manor.tools.llm-log)."
  [dir day part entries]
  (let [f (part-file dir day part)]
    (when (.exists f) (throw (ex-info (str f " already exists") {:file (str f)})))
    (with-open [out (zstd-writer f)]
      (doseq [e entries] (write-entry! out e)))
    f))

(defn- llm-reader ^BufferedReader [^java.io.File f]
  (let [in (io/input-stream f)]
    (BufferedReader.
     (InputStreamReader. (if (str/ends-with? (.getName f) ".zst")
                           ;; continuous: a part cut off mid-frame ends where it stops
                           (doto (ZstdInputStream. in) (.setContinuous true))
                           in)
                         StandardCharsets/UTF_8))))

(defn read-llm-file
  "The entries of one file of an llm log (see `llm-files`), as a vector."
  [file]
  (with-open [r (llm-reader file)] (persistent! (reduce-lines r conj! (transient [])))))

(defn reduce-llm
  "Reduce `f` over `dir`'s llm log entries in order, a line at a time."
  [dir f init]
  (reduce (fn [acc file] (with-open [r (llm-reader file)] (reduce-lines r f acc)))
          init (llm-files dir)))

(defn read-llm
  "`dir`'s llm log entries in order, as a vector."
  [dir]
  (persistent! (reduce-llm dir conj! (transient []))))

(defn world-start-file [dir] (io/file dir "world-start.edn"))

(defn read-world-start
  "The world file a run started from, or nil."
  [dir]
  (let [f (world-start-file dir)]
    (when (.exists f) (edn/read-string (slurp f)))))

(defn write-text!
  "Write `text` to <dir>/<file-name>, replacing it."
  [dir file-name text]
  (let [f (io/file dir file-name)]
    (io/make-parents f)
    (spit f text)))

(defn delete-test-runs!
  "Operator-only cleanup of the configured test root. Stop active runs and
  preserve paid model evidence first. Never called by the test suite."
  []
  (letfn [(delete [f]
            (when (.isDirectory f) (run! delete (.listFiles f)))
            (.delete f))]
    (delete (io/file test-runs-root))))

(defn list-runs
  ([] (list-runs false))
  ([test?]
   (->> (.listFiles (io/file (root test?)))
        (filter #(.exists (io/file % "config.edn")))
        (map #(.getName %))
        sort)))
