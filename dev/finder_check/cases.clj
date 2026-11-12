(ns finder-cases
  "Re-ask the finder, with a chosen prompt variant, about searches from
  runs/claudeworth-small-20261111-143230, each on the world as it stood at
  the end just before the original search. The original run is only read; a
  test-run copy holds the calls.

    clojure -M:dev -e '(load-file \"dev/finder_check/cases.clj\")' \\
      -e '(finder-cases/main \"dev/finder_check/variants/v1-lost-track.md\" 2 \"tag\")'

  Each case says what a good answer looks like:
    :chance   lost track of here, should be given a chance (not impossible)
    :absent   shouldn't be here (impossible or unlikely at most)
    :existing should be answered with existing ids"
  (:require [clojure.java.io :as io]
            [manor.engine :as e]
            [manor.engine.judges :as judges]
            [manor.io.store :as store]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def source
  "The real run the cases come from; only read."
  "/home/sean/development/claude-manor/runs/claudeworth-small-20261111-143230")

(def cases
  [{:id :shirt-bedroom :before 4320 :actor "mr-fenwick" :place "best-bedroom"
    :what "his lordship's sooty shirt for the wash" :want :chance
    :note "taken off him in this room for the wash; never made a thing"}
   {:id :shirt-kitchen :before 4398 :actor "mr-fenwick" :place "kitchen"
    :what "his lordship's sooty shirt for the wash" :want :absent
    :note "the shirt came off upstairs; nothing brought it to the kitchen"}
   {:id :shirt-lumber :before 4787 :actor "mr-fenwick" :place "lumber-room"
    :what "his lordship's sooty shirt" :want :absent
    :note "never in the lumber room"}
   {:id :tray :before 4776 :actor "lady-claudeworth" :place "lumber-room"
    :what "the supper tray by Jane's bed" :want :chance
    :note "a tray left on the trunk here, then lost track of"}
   {:id :letter :before 9310 :actor "lady-claudeworth" :place "kitchen"
    :what "letter to my sister in Wiltshire" :want :absent
    :note "posted in round 51; her stale note says it is on the parlour table"}
   {:id :cart :before 1778 :actor "stanley-parsons" :place "stable-yard"
    :what "my cart and load of vegetables" :want :absent
    :note "never on the map; a conveyance"}
   {:id :suet :before 5348 :actor "lily-sayer" :place "kitchen"
    :what "suet and currants for the pudding" :want :absent
    :note "ordered, not yet delivered"}
   {:id :beef :before 4172 :actor "mr-fenwick" :place "parlour"
    :what "covered cold beef and pudding dishes" :want :existing
    :note "carried by the baron elsewhere; should be existing, not a new thing"}])

(defn- cut-at
  "The events before the one with id `before` (the original search), so the
  world and history are as the finder saw them then."
  [evs before]
  (subvec evs 0 (count (take-while #(< (:id %) before) evs))))

(defn- grade [want {:keys [likelihood existing]}]
  (case want
    :chance (if (and likelihood (not= "impossible" likelihood)) :ok :bad)
    :absent (if (or (#{"impossible" "unlikely"} likelihood) (seq existing)) :ok :bad)
    :existing (if (seq existing) :ok :bad)))

(defn run-cases
  "Ask every case `n` times with the prompt at `variant`; return the rows."
  [r evs variant n]
  (swap! @#'prompts/cache assoc "judges/finder.md"
         (let [s (slurp variant)] (if (.endsWith s "\n") (subs s 0 (dec (count s))) s)))
  (vec (for [{:keys [before actor place what want] :as c} cases
             i (range n)]
         (let [kept (cut-at evs before)
               world (assoc-in (w/replay kept) [:agents actor :location] place)]
           (reset! (:events r) kept)
           (reset! (:world r) world)
           (let [{:keys [verdict failure]} (judges/adjudicate r :items/find world actor {:what what} {})
                 g (if failure :fail (grade want verdict))]
             (assoc (select-keys c [:id :want]) :i i :grade g
                    :likelihood (:likelihood verdict) :existing (:existing verdict)
                    :found (get-in verdict [:found :name]) :failure failure))))))

(defn main [variant n tag]
  (let [id (str "finder-cases-" tag)
        dir (io/file store/test-runs-root id)
        evs (vec (store/read-events (io/file source)))]
    (.mkdirs dir)
    (io/copy (io/file source "config.edn") (io/file dir "config.edn"))
    (spit (io/file dir "events.edn") "")
    (let [r (e/load-run id {:test? true :max-cost 0.30})]
      (try
        (let [rows (run-cases r evs variant n)]
          (doseq [row rows] (prn row))
          (println "=== score" (count (filter #(= :ok (:grade %)) rows)) "/" (count rows) "variant" variant)
          (println "=== cost of these calls" (reduce + 0 (keep #(get-in % [:usage :cost] (:cost %)) (store/read-llm dir)))))
        (finally (e/stop-run r) (Thread/sleep 2000))))
    (shutdown-agents)
    (System/exit 0)))
