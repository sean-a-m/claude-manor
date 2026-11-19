(ns manor.tools.plain-cases
  "Interpreter cases (docs/plain-harness.md): a fixed list of situations and
  what a character says in each, given to the plain interface's interpreter
  through `manor.engine.plain/interpret!`, so its real system message,
  tools and view are used. Only the interpreter's requests go to the
  interpreter model; everything else in the run (setup, conversations,
  judges) is the scenario's mock, free and deterministic.

  Each case is played in a fresh run under test-runs/ (a world-file start
  plus scripted setup), so cases don't affect each other. What is checked
  is structure only (which tools, which ids, whether speech equals the
  character's quoted words): never the interpreter's prose.

  The cases file (dev/plain_cases.edn) holds :situations and :cases; see
  docs/plain-harness.md for the keys. `run-suite` plays them and writes
  results.edn and report.md; `compare-results` compares two results files."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.java.shell :as sh]
            [clojure.string :as str]
            [jsonista.core :as json]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.ask :as ask]
            [manor.engine.plain :as plain]
            [manor.engine.resolve :as resolve]
            [manor.engine.seat :as seat]
            [manor.engine.talk :as talk]
            [manor.engine.turn :as turn]
            [manor.format :as fmt]
            [manor.io.clients :as clients]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.world :as w])
  (:import (java.security MessageDigest)
           (java.time LocalDateTime)
           (java.time.format DateTimeFormatter)))

(def cases-file "dev/plain_cases.edn")

(def approaches
  "The ways of handling a message with several things in it that cases can
  expect differently (docs/plain-harness.md): :first, only the first thing
  is done (the present driver); :chain, the calls of one response in order
  (the driver's :plain-calls :chain); :refuse, nothing is done and the
  interpreter asks for one thing (the :first driver, with guidance saying so)."
  #{:first :chain :refuse})

(def default-interpreter
  "The interpreter of the reviewed runs
  (docs/investigations/plain-interface-run-review-2026-11-13.md)."
  {:id "deepseek/deepseek-v4.1-flash-1017" :reasoning {:effort "low"}})

(def default-provider
  "The provider routing of the reviewed runs, so costs compare."
  {:order ["inference-net"] :allow_fallbacks true})

(defn load-cases
  "The cases file: {:scenario :situations {id situation} :cases [case ...]}."
  ([] (load-cases cases-file))
  ([file] (edn/read-string (slurp file))))

;; ---------------------------------------------------------------------------
;; Making a situation

(defn- turn-opts
  "The call options `turn/handle-call` takes, as a seat's sequential turn
  makes them: turn-ending actions applied at once."
  [run agent-id]
  {:commit (fn [action args] (resolve/resolve! run agent-id action args))
   :max-finals 1
   :max-queries (:max-queries (:opts run))
   :converse (fn [action args] (talk/run-conversation! run agent-id action args))
   :ask (fn [action args] (ask/run-ask! run agent-id action args))})

(defn- actions-of [run agent-id]
  (seat/turn-actions run @(:world run) agent-id {:role (:role (w/agent @(:world run) agent-id))}))

(defn act!
  "Carry out `tool` with `args` for `agent-id` as a tool call of its own
  turn (scripted setup). Returns the engine's reply; throws when it is
  refused, so a situation that no longer fits the world is noticed."
  [run agent-id tool args]
  (let [st (turn/handle-call run agent-id (a/by-name (actions-of run agent-id)) (turn-opts run agent-id)
                             {:finals [] :queries 0 :used [] :replies []}
                             {:id "setup" :name tool :arguments (fmt/->json args)})
        reply (:content (last (:replies st)))]
    (when (re-find #"^(rejected|error):" (str reply))
      (throw (ex-info (str "setup " agent-id " " tool " was refused: " reply) {:agent agent-id :tool tool})))
    reply))

(defn- start-situation
  "A fresh mock run of the cases' scenario in `situation`: started at its
  :start, people moved by :place {agent location}, then each [agent tool
  args] of :setup carried out in order."
  [scenario {:keys [start place setup]} run-id]
  (let [run (e/start-run scenario (cond-> {:llm :mock :offline? true :test? true :gm :off
                                           :interface :plain :run-id run-id}
                                    start (assoc :start start)))]
    (doseq [[id loc] place] @(e/place! run id loc))
    (doseq [[id tool args] setup] (act! run id tool args))
    run))

(defn- routed-llm
  "An LLM that sends the interpreter's requests to `interpreter` and every
  other request to `mock`."
  [interpreter mock]
  (reify llm/LLM
    (complete [_ request]
      (llm/complete (if (get-in request [:ctx :interpreter?]) interpreter mock) request))))

;; ---------------------------------------------------------------------------
;; Playing a case

(defn- digest
  "The first 12 hex characters of the SHA-256 of `s`."
  [^String s]
  (let [d (.digest (MessageDigest/getInstance "SHA-256") (.getBytes s "UTF-8"))]
    (subs (apply str (map #(format "%02x" %) d)) 0 12)))

(defn- not-carried? [reply]
  (boolean (re-find #"^(not done|ignored):" (str reply))))

(defn- calls-of
  "The calls of the interpreter's logged `entries` for one message, in
  order: {:tool :args :reply :carried? :mistake?}. :mistake? is the
  interpreter's own mistake (a tool the agent hasn't, arguments that don't
  decode), judged as the driver judges it, against `by-name`."
  [by-name entries]
  (vec (for [{:keys [response replies]} entries
             :let [reply-of (into {} (map (juxt :tool_call_id :content)) replies)]
             {:keys [id function]} (:tool_calls response)
             :let [{:keys [name arguments]} function
                   reply (get reply-of id)]]
         {:tool name
          :args (try (update-keys (json/read-value (if (str/blank? arguments) "{}" arguments) json/keyword-keys-object-mapper)
                                  a/kebab-key)
                     (catch Exception _ arguments))
          :reply reply
          :carried? (not (not-carried? reply))
          :mistake? (plain/own-mistake? by-name {:name name :arguments arguments})})))

(defn- usage-total [entries k]
  (reduce + 0 (keep #(get-in % [:usage k]) entries)))

(defn play-case
  "Play `case` once in a fresh run with id `run-id`: its situation, then
  the character's words through `plain/interpret!`. `opts`: :interpreter
  (call settings, as the run option), :provider, :plain-calls, and
  :interpreter-llm (an LLM for the interpreter's requests; when absent
  the run's real client, manor.io.clients/for-run, so a model on a route
  manor calls directly works too). Returns what happened, unchecked."
  [{:keys [scenario situations]} {:keys [situation agent says] :as case} run-id opts]
  (let [run (start-situation scenario (get situations situation) run-id)
        run (-> run
                (update :opts merge (select-keys opts [:interpreter :provider :plain-calls]))
                (assoc :llm (routed-llm (or (:interpreter-llm opts) (clients/for-run :openrouter {})) (:llm run))))
        session (plain/session run agent {:actions-fn #(actions-of run agent) :call-opts (turn-opts run agent)})
        by-name (a/by-name (:actions run))
        before (count (filter #(= plain/interpreter (:agent %)) (store/read-llm (:dir run))))
        result (try (plain/interpret! run agent session says)
                    (catch Throwable t {:error (ex-message t)}))
        _ (e/stop-run run)
        _ (.awaitTermination ^java.util.concurrent.ExecutorService (:exec run) 30 java.util.concurrent.TimeUnit/SECONDS)
        entries (drop before (filter #(= plain/interpreter (:agent %)) (store/read-llm (:dir run))))]
    {:case (:id case)
     :kind (:kind case)
     :situation situation
     :agent agent
     :says says
     :run-dir (str (:dir run))
     :error (:error result)
     :calls (calls-of by-name entries)
     :texts (vec (keep #(some-> (get-in % [:response :content]) str/trim not-empty) entries))
     :thoughts (vec (keep :thoughts entries))
     :feedback (:feedback result)
     :done? (:done? result)
     :interpreter-calls (count entries)
     :prompt-tokens (usage-total entries :prompt-tokens)
     :cached-tokens (usage-total entries :cached-tokens)
     :completion-tokens (usage-total entries :completion-tokens)
     :cost (double (usage-total entries :cost))}))

;; ---------------------------------------------------------------------------
;; Checking a case (structure only)

(defn expectations
  "`case`'s expectations for `approach`: its :expect with its :expect-by
  entry for the approach merged over it."
  [case approach]
  (merge (:expect case) (get-in case [:expect-by approach])))

(defn effective-calls
  "The calls that were carried out and weren't the interpreter's own
  mistakes: what the character's words were taken to do."
  [{:keys [calls]}]
  (filterv #(and (:carried? %) (not (:mistake? %))) calls))

(defn- arg-matches?
  "Does `actual` meet `expected`: equal; for a set expected, one of its
  elements; for a vector expected, an actual collection holding every one
  of its elements."
  [expected actual]
  (cond
    (set? expected) (contains? expected actual)
    (vector? expected) (and (coll? actual) (every? (set actual) expected))
    :else (= expected actual)))

(defn- check [id pass? detail] {:check id :pass? (boolean pass?) :detail detail})

(defn- unquote-text
  "`s` trimmed, without one pair of surrounding quotation marks."
  [s]
  (let [s (str/trim (str s))]
    (if-let [[_ inner] (re-matches #"^[\"“'‘](.*)[\"”'’]$" s)] inner s)))

(defn check-result
  "The checks of `result` against `expect` (see docs/plain-harness.md):
  each {:check :pass? :detail}. `quote` is the case's own quoted words, for
  :verbatim."
  [expect quote result]
  (let [{:keys [no-call sequence never args verbatim max-calls] first-tools :first} expect
        done (effective-calls result)
        tools (mapv :tool done)
        proposed (set (map :tool (:calls result)))
        no-call (or no-call :forbidden)
        call-of (fn [tool] (first (filter #(= tool (:tool %)) done)))]
    (cond-> []
      (:error result) (conj (check :error false (:error result)))
      (= :required no-call) (conj (check :no-call (empty? done) (str "done: " (pr-str tools))))
      (= :forbidden no-call) (conj (check :some-call (seq done) "no action was done"))
      (and first-tools (seq done)) (conj (check :first (contains? first-tools (first tools))
                                                (str "first: " (first tools) ", wanted one of " (pr-str (sort first-tools)))))
      (and sequence (seq done)) (conj (check :sequence (and (= (count sequence) (count tools))
                                                            (every? true? (map contains? sequence tools)))
                                             (str "done: " (pr-str tools) ", wanted " (pr-str (mapv (comp vec sort) sequence)))))
      (seq never) (conj (check :never (not-any? never proposed)
                               (str "proposed: " (pr-str (sort proposed)) ", never " (pr-str (sort never)))))
      max-calls (conj (check :max-calls (<= (count done) max-calls) (str (count done) " done, at most " max-calls)))
      (seq args) (into (for [[tool want] args
                             :let [c (call-of tool)]
                             :when c
                             [k v] want]
                         (check :args (arg-matches? v (get (:args c) (keyword k)))
                                (str tool " " (name k) ": " (pr-str (get (:args c) (keyword k))) ", wanted " (pr-str v)))))
      (seq verbatim) (into (for [[tool k] verbatim
                                 :let [c (call-of tool)]
                                 :when c]
                             (check :verbatim (= (unquote-text quote) (unquote-text (get (:args c) (keyword k))))
                                    (str tool " " (name k) " differs from the quoted words")))))))

(defn checked
  "`result` with its :checks against `case` for `approach`, and :pass?."
  [case approach result]
  (let [checks (check-result (expectations case approach) (:quote case) result)]
    (assoc result :checks checks :pass? (every? :pass? checks))))

;; ---------------------------------------------------------------------------
;; The suite

(defn- now-stamp []
  (.format (LocalDateTime/now) (DateTimeFormatter/ofPattern "yyyyMMdd-HHmmss")))

(defn- git-info
  "The checkout's branch, commit and whether it has changes."
  []
  (let [git #(str/trim (:out (apply sh/sh "git" %&)))]
    {:branch (git "rev-parse" "--abbrev-ref" "HEAD")
     :commit (git "rev-parse" "--short" "HEAD")
     :dirty? (not (str/blank? (git "status" "--porcelain")))}))

(defn- templates-digest
  "A digest of the plain interface's templates (resources/prompts/plain/
  and interpreter/), so results say which guidance they were made with."
  []
  (let [files (->> ["resources/prompts/plain" "resources/prompts/interpreter"]
                   (mapcat #(file-seq (io/file %)))
                   (filter #(.isFile ^java.io.File %))
                   (sort-by str))]
    (digest (apply str (map #(str % "\n" (slurp %)) files)))))

(defn select-cases
  "The cases chosen by :only (ids) and :kinds, all when neither is given."
  [cases {:keys [only kinds]}]
  (cond->> cases
    (seq only) (filter #((set only) (:id %)))
    (seq kinds) (filter #((set kinds) (:kind %)))))

(defn summary
  "Pass counts by kind and in total, with calls and cost."
  [results]
  (let [row (fn [rs] {:runs (count rs)
                      :passed (count (filter :pass? rs))
                      :interpreter-calls (reduce + (map :interpreter-calls rs))
                      :actions (reduce + (map (comp count effective-calls) rs))
                      :cost (reduce + (map :cost rs))})]
    {:total (row results)
     :by-kind (into (sorted-map) (map (fn [[k rs]] [k (row rs)])) (group-by :kind results))}))

(defn run-suite
  "Play the cases and write results.edn and report.md under
  test-runs/plain-cases/<suite-id>/ (each case's run beside them). opts:
  :approach (:first, :chain or :refuse; :chain sets the driver's
  :plain-calls :chain), :only, :kinds, :repeat (each case N times),
  :interpreter (call settings, default `default-interpreter`), :provider,
  :max-cost (USD for the suite: no case starts once it is spent),
  :label, :cases-file, :interpreter-llm (for tests). Returns the results."
  [{:keys [approach repeat max-cost label] :or {approach :first repeat 1 max-cost 0.25} :as opts}]
  (when-not (approaches approach)
    (throw (ex-info (str "approach must be one of " (pr-str approaches)) {:approach approach})))
  (let [file (or (:cases-file opts) cases-file)
        cases-data (load-cases file)
        chosen (select-cases (:cases cases-data) opts)
        suite-id (str (or label (name approach)) "-" (now-stamp))
        dir (io/file store/test-runs-root "plain-cases" suite-id)
        play-opts {:interpreter (or (:interpreter opts) default-interpreter)
                   :provider (if (contains? opts :provider) (:provider opts) default-provider)
                   :plain-calls (if (= :chain approach) :chain :first)
                   :interpreter-llm (:interpreter-llm opts)}
        results (loop [todo (for [c chosen, r (range 1 (inc repeat))] [c r]), spent 0.0, acc []]
                  (if-let [[[c r] & more] (seq todo)]
                    (if (>= spent max-cost)
                      (do (println (format "max-cost $%.2f spent: %d runs not played" (double max-cost) (count todo)))
                          acc)
                      (let [res (-> (play-case cases-data c (str "plain-cases/" suite-id "/" (:id c) "-" r) play-opts)
                                    (assoc :rep r :quote (:quote c))
                                    (->> (checked c approach)))]
                        (println (format "%-28s %s  $%.4f" (str (:id c) " #" r) (if (:pass? res) "pass" "FAIL") (:cost res)))
                        (recur more (+ spent (:cost res)) (conj acc res))))
                    acc))
        out {:suite {:id suite-id :approach approach :repeat repeat :max-cost max-cost
                     :interpreter (:interpreter play-opts) :provider (:provider play-opts)
                     :cases-file file :cases-digest (digest (slurp file))
                     :templates-digest (templates-digest) :git (git-info)
                     :played (count results) :chosen (count chosen)}
             :summary (summary results)
             :results results}]
    (.mkdirs dir)
    (spit (io/file dir "results.edn") (with-out-str (binding [*print-length* nil *print-level* nil] (prn out))))
    (spit (io/file dir "report.md") ((requiring-resolve 'manor.tools.plain-cases-report/report) out))
    (println (str "results: " (io/file dir "results.edn") "\nreport:  " (io/file dir "report.md")))
    out))

(defn read-results [file] (edn/read-string (slurp (io/file file))))
