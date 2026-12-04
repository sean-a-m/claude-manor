(ns user
  "REPL controls. Start with `clj -M:dev` (or jack in with the :dev alias).

    (start!)                         ; new village run, real models
    (start! :village {:llm :mock :offline? true})   ; free, no network
    (serve!)                         ; control panel on http://localhost:8080
    (step!)  (step! 5)  (auto!)  (pause!)
    (feed)  (feed 40)  (feed 40 \"ana\")   ; recent events, optionally as one agent sees them
    (view \"ana\")  (last-prompt \"ana\")  (world)
    (spawn! {:role :farmer :name \"Eva\" :location \"market\"})  (retire! \"eva\" \"moved away\")
    (place! \"eva\" \"square\")             ; move someone directly
    (change-post! \"nellie\" :cook)  (change-post! \"nellie\" :none {:household nil})  ; a new position
    (afflict! \"hale\" {:faculty :movement :level :disabled :cause \"bound hand and foot\"})  ; :normal clears
    (afflict! \"hale\" {:faculty :consciousness :level :disabled :minutes 60})  ; comes to in an hour
    (afflict! \"hale\" {:impediment :hand :value \"a cut finger\"})  (afflict! \"hale\" {:died \"a fall\"})
    (schedule-visit! {:who \"mrs-bell\" :date \"1904-10-16\" :time \"15:00\" :stay \"to tea\"})  (cancel-visit! \"visit-1\")
    (approve! \"req-63\")  (deny! \"req-63\")
    (commands)  (command! :open-route {:from \"square\" :to \"farm\" :travel 1})  ; any operator command
    (act! \"eva\" :plant {:grain 3})       ; for a seat with :controller :human
    (load! \"village-20261014-...\")  (branch! 3)
    (export-map! \"resources/worlds/grown.edn\")  ; the live map as a world file
    (transcript!)  (transcript! \"claudeworth-...\")  (transcript! id {:test? true})  ; <run-dir>/transcript.md
    (roll-cast! \"worlds/claudeworth.edn\")              ; roll and polish a world file's cast (real model)
    (roll-cast! \"worlds/claudeworth.edn\" {:llm :mock}) ; free: the mock polish
    (start! :village {:llm :mock :offline? true :test? true})  ; under test-runs/
    (clean-test-runs!)                ; delete everything under test-runs/
    (require 'prompt-capture) (prompt-capture/capture! \"before\")  ; every prompt of three mock days, to diff"
  (:require [clojure.pprint :refer [pprint]]
            [manor.engine :as e]
            [manor.io.llm :as llm]
            [manor.io.clients :as clients]
            [manor.io.store :as store]
            [manor.core.worldfile :as worldfile]
            [manor.core.people :as people]
            [manor.narrate :as n]
            [manor.engine.prompt :as prompt]
            [manor.io.transcript :as transcript]
            [manor.tools.scene-preview :as scene-preview]
            [manor.tools.web :as web]
            [manor.world :as w]))

(defonce ^:private current (atom nil))

(defn run [] (or @current (throw (ex-info "no run: call (start!) or (load! id)" {}))))

(defn- use-run! [r]
  (when-let [old @current] (when-not (identical? old r) (e/stop-run old)))
  (reset! current r)
  (web/show! r)
  (:id r))

(defn start!
  ([] (start! :village {}))
  ([scenario] (start! scenario {}))
  ([scenario opts] (use-run! (e/start-run scenario opts))))

(defn load!
  ([id] (load! id {}))
  ([id opts] (use-run! (e/load-run id opts))))

(defn branch!
  "Continue from the end of `round` in a new run (the original is untouched)."
  [round]
  (use-run! (e/branch-run (run) round)))

(defn runs
  ([] (store/list-runs))
  ([test?] (store/list-runs test?)))

(defn clean-test-runs!
  "Manual cleanup of test-runs/. Stop other runs and preserve paid records first.
  Stops the current test run and waits for its final writes before deleting."
  []
  (when-let [r @current]
    (when (:test? (:opts r))
      (e/stop-run r)
      (when-not (.awaitTermination ^java.util.concurrent.ExecutorService (:exec r)
                                  10 java.util.concurrent.TimeUnit/SECONDS)
        (throw (ex-info "Test run is still stopping; cleanup refused" {:run-id (:id r)})))
      (reset! current nil)))
  (store/delete-test-runs!))

(defn serve!
  ([] (serve! 8080))
  ([port] (web/start! (run) port)))

(defn feed
  "Print recent events. `as` restricts to what one agent can see."
  ([] (feed 40))
  ([k] (feed k :operator))
  ([k as]
   (let [world (e/world (run))
         names (n/names world)]
     (doseq [ev (->> (e/events (run))
                     (filter #(and (w/visible-to? % as) (not= :llm/usage (:type %))))
                     (take-last k))]
       (println (format "#%-4d r%-3d %-14s %s" (:id ev) (:round ev)
                        (let [v (:visible-to ev)] (if (set? v) (pr-str v) (name v)))
                        (n/describe ev names)))))))

(defn- wait-and-report []
  (let [r (e/wait-idle (run))]
    (when (= r :awaiting-human)
      (println "Waiting for human input from" (:agent @(:input (run)))
               "- use (act! id action args)"))
    (when-let [p (:pause-reasons (e/status (run)))] (println "Paused:" p))
    r))

(defn step!
  "Run one round (or `n` rounds) and wait for it to finish."
  ([] (e/step! (run)) (wait-and-report))
  ([n] (e/auto! (run) n) (wait-and-report)))

(defn auto!
  "Run continuously in the background until paused or a pause condition fires."
  ([] (e/auto! (run)))
  ([n] (e/auto! (run) n)))

(defn pause! [] (e/pause! (run)))

(defn world [] (e/world (run)))

(defn view
  "Everything an agent is shown about the world."
  [id]
  (pprint (prompt/agent-view (:scenario (run)) (world) id)))

(defn last-prompt [id]
  (let [c (get @(:last-calls (run)) id)]
    (doseq [m (:messages c)]
      (println (str "--- " (:role m)))
      (println (or (:content m) (pr-str (:tool_calls m)))))
    (println "--- response" (:finish-reason c))
    (pprint (:response c))))

(defn command!
  "Run any operator command (manor.engine.commands) on the current run and
  wait for its events: (command! :place {:id \"eva\" :to \"square\"}).
  Throws the refusal's reason."
  ([cmd] (command! cmd {}))
  ([cmd args] @(e/command! (run) cmd args)))

(defn commands
  "The current run's operator commands, each with its doc."
  []
  (doseq [c (e/commands (run))]
    (println (str (name (:name c)) ": " (:doc c)))))

(defn spawn! [spec] (command! :spawn spec))
(defn retire! [id reason] (command! :retire {:id id :reason reason}))
(defn update-agent! [id changes] (command! :update-agent {:id id :changes changes}))
(defn place! [id loc-id] (command! :place {:id id :to loc-id}))
(defn change-post!
  ([id position] (change-post! id position {}))
  ([id position opts] (command! :change-post (merge (select-keys opts [:household :terms]) {:id id :position position}))))
(defn afflict!
  "Change someone's physical status as the operator: a faculty, an
  impediment, or death (see manor.engine/afflict!)."
  [id change]
  (command! :afflict (assoc change :id id)))
(defn add-calendar-entry! [entry] (command! :add-calendar-entry entry))
(defn update-calendar-entry! [id changes] (command! :update-calendar-entry (assoc changes :id id)))
(defn cancel-calendar-entry! [id] (command! :cancel-calendar-entry {:id id}))
(defn schedule-visit! [spec] (command! :schedule-visit spec))
(defn cancel-visit! [id] (command! :cancel-visit {:id id}))
(defn approve! [req-id] (command! :approve {:req-id req-id}))
(defn deny! [req-id] (command! :deny {:req-id req-id}))
(defn act! [id action args] (e/act! (run) id action args))

(defn export-map!
  "Write the current run's live map as a world file to `path`, e.g. to keep
  a grown house as the starting point for new runs. Only for runs started
  from a world file (their map is also kept in <run-dir>/map.edn)."
  [path]
  (if-let [start (store/read-world-start (:dir (run)))]
    (do (spit path (worldfile/->edn-string (worldfile/export (world) start)))
        path)
    (println "This run did not start from a world file.")))

(defn scene-preview!
  "Write an inspectable world-file SVG without starting a run or server."
  ([source] (scene-preview/scene-preview! source))
  ([source output] (scene-preview/scene-preview! source output)))

(defn transcript!
  "Write <run-dir>/transcript.md for the current run, or for the saved run
  `id` (pass {:test? true} for one under test-runs/), and return its path."
  ([] (transcript/write! (:dir (run))))
  ([id] (transcript! id {}))
  ([id {:keys [test?]}] (transcript/write! (store/run-dir id test?))))

(defn roll-cast!
  "Roll every character in the world file at `path` afresh with the people
  server and polish each into a persona, writing the results into the file
  for review with git diff (see manor.core.people/roll-cast!). Uses the run
  defaults' model and the manor key, unless {:llm :mock}. Its log and every
  call go to test-runs/roll-cast-<time>/ (move a real one to old-test-runs/).
  The cast has a default :max-cost of $0.20, checked before each model call.
  Each call uses a fresh seed unless :seed is supplied. No old descriptions
  are reused. Prints and returns the seed, what was rolled and what it cost."
  ([path] (roll-cast! path {}))
  ([path opts]
   (let [dir (store/run-dir (store/new-run-id :roll-cast) true)
         result (people/roll-cast! path (merge {:max-cost 0.20} (select-keys (e/defaults) [:model :max-tokens :reasoning :tool-choice :provider])
                                               (dissoc opts :llm)
                                               {:llm (if (= :mock (:llm opts)) (llm/mock people/mock-polish) (clients/for-run :openrouter nil))
                                                :dir dir}))]
     (println "Rolled" (count (:rolled result)) "people; seed" (:seed result)
              "; cost $" (:cost result) "; record in" (str dir))
     (when (seq (:failed result)) (println "Failed:" (:failed result)))
     result)))
