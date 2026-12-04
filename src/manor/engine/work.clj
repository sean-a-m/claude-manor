(ns manor.engine.work
  "The items side of a round: the tidy judge for containers whose contents
  changed, judging the work that ends as it starts, the nightly steward,
  and reviewing the places works changed."
  (:require [clojure.set :as set]
            [manor.engine.judges :as judges]
            [manor.engine.run :as run]
            [manor.core.inner :as inner]
            [manor.judging.place-review :as place-review]
            [manor.judging.steward :as item-steward]
            [manor.judging.tidy :as tidy]
            [manor.core.items.work :as item-work]))

(defn- job-result
  "Prepare a job's ending on a snapshot, with model calls and their records
  deferred from the world. Applying results stays on the round thread.
  First whether the worker came on a hidden thing in its course
  (judges/ask-uncovered, under :uncovered); the judge then sees the world
  in which they know it, and is told so."
  [run world {:keys [job outcome minutes] :as work}]
  (cond
    (= :dropped outcome) {:ended :retired}
    (zero? minutes) {:ended :no-time}
    :else (let [uncovered (judges/ask-uncovered run world job work)
                world (:world uncovered)]
            (assoc (judges/ask-judge run world job (assoc work :uncovered (:uncovered uncovered))
                                     (item-work/judged-things world job))
                   :uncovered (dissoc uncovered :world)))))

(defn- finish-job!
  "Record and apply a prepared ending in job order: first what the worker
  uncovered (judges/emit-uncovered!), then the judge's records and the
  ending. Build new item ids on
  the live world, so independent jobs making identically named things agree
  with sequential judging too. Changes to inner state and bodies follow the
  public :item/work-done as their own events (item-work/result-events).
  Then the scenario's :after-job hooks, each (fn [world job work result])
  on the world after those events, may add events of their own (works
  record progress on a work order this way)."
  [run {:keys [job] :as work} {:keys [ended records uncovered] :as result}]
  (when uncovered (judges/emit-uncovered! run uncovered))
  (doseq [record! records] (record!))
  (let [world @(:world run)]
    (run/emit! run (if ended
                     [(item-work/work-ended world job ended)]
                     (item-work/result-events world job (item-work/work-done world job work (:verdict result)) result))))
  (when (and (not ended) (:verdict result))
    (judges/update-work-relations! run @(:world run) job (:verdict result)))
  (doseq [hook (get-in run [:scenario :after-job])]
    (run/emit! run (hook @(:world run) job work result))))

(defn- independent-prefix
  "The longest consecutive prefix with disjoint scopes. Never move a job
  past a conflicting predecessor: it must see that predecessor's result."
  [scope xs]
  (loop [batch [] used #{} [x & more] xs]
    (if (and x (empty? (set/intersection used (scope x))))
      (recur (conj batch x) (into used (scope x)) more)
      batch)))

(defn finish-jobs!
  "Judge independent jobs concurrently on the pre-batch world, then emit
  all records and endings in the original due/id order, outside model calls."
  [run works]
  (loop [works (seq works)]
    (when works
      (let [world @(:world run)
            batch (independent-prefix #(item-work/job-scope world (:job %)) works)
            results (mapv #(future (job-result run world %)) batch)]
        (doseq [[work result] (map vector batch results)]
          (finish-job! run work @result))
        (recur (seq (drop (count batch) works)))))))

(defn- tidy-result
  "Prepare one place's tidy on the snapshot `world`: a skip with no call
  when the judge could change nothing (tidy/skip?), else its deferred
  answer."
  [run world place dirty]
  (if (tidy/skip? world place dirty)
    {:skipped? true}
    (judges/ask-tidy run world place dirty)))

(defn- finish-tidy!
  "Record and emit one place's tidy on the live world."
  [run place dirty {:keys [skipped? verdict failure records]}]
  (doseq [record! records] (record!))
  (let [world @(:world run)]
    (run/emit! run [(cond skipped? (tidy/skipped place dirty)
                          failure (tidy/failed place dirty failure)
                          :else (tidy/tidied world place dirty verdict))])))

(defn run-tidy!
  "The tidy judge for every place with dirty containers (tidy/due-places):
  the places judged concurrently on one snapshot (a container is at one
  place, so they don't overlap), then their records and events emitted in
  place order. Past the run's cost limit no call is made and the marks are
  kept, for when the run goes on; a place needing no call is still cleared."
  [run]
  (let [world @(:world run)
        due (tidy/due-places world)
        capped? (run/cost-reached? run)
        due (if capped? (into (sorted-map) (filter (fn [[place dirty]] (tidy/skip? world place dirty))) due) due)
        results (mapv (fn [[place dirty]] [place dirty (future (tidy-result run world place dirty))]) due)]
    (doseq [[place dirty result] results]
      (finish-tidy! run place dirty @result))))

(defn run-steward!
  "After jobs finish, tidy only idle leftovers and take off what sleepers
  wouldn't keep on overnight, before bridges/systems or characters can
  create new work: one call per place with candidates, sleepers or other
  hindered people. With inner state, every sleeper is seen. Inner-state
  changes and physical recovery follow the place's :items/stewarded as
  their own events seen by nobody, without interrupting sleepers. The marker is
  emitted even with none."
  [run]
  (let [world @(:world run)
        config (get-in run [:scenario :items :steward])]
    (when-let [day (item-steward/steward-day world config)]
      (run/emit! run [{:type :items/steward-ran :visible-to :operator :data {:day day}}])
      (let [all-candidates (item-steward/steward-candidates world config)
            all-sleepers (item-steward/steward-sleepers world (get-in run [:scenario :inner]) (run/events run))
            all-hindered (item-steward/steward-hindered world)]
        (doseq [place (sort (distinct (concat (keys all-candidates) (keys all-sleepers) (keys all-hindered))))]
          (let [candidates (get all-candidates place [])
                sleepers (get all-sleepers place [])
                hindered (get all-hindered place [])
                {:keys [verdict failure]} (judges/ask-steward run world place candidates sleepers hindered)]
            (run/emit! run (cond-> [(item-steward/stewarded @(:world run) place verdict)]
                             (seq (:inner verdict)) (into (inner/changed-events {:steward day} (:inner verdict)))
                             (seq (:physical verdict)) (into (item-steward/eased-events @(:world run) (:physical verdict)))
                             failure (conj {:type :items/steward-failed :visible-to :system
                                            :data {:place place :reason failure}})))))))))

(defn run-place-reviews!
  "Review each place a work changed, or a review was asked for, since the last
  review (place-review/due), once each: one call per place, in turn. Then a
  marker records how far events were reviewed, so a place isn't reviewed
  twice for the same work, even when its review failed (a failure isn't
  retried) or the place is gone. Scenarios without items, or with
  :items :place-review? false, have none."
  [run]
  (when (place-review/enabled? (:scenario run))
    (let [world @(:world run)
          events (run/events run)
          due (place-review/due world events)
          through (place-review/last-relevant-id world events)]
      (when through
        (doseq [[place reasons] due]
          (let [{:keys [verdict failure]} (judges/ask-place-review run @(:world run) place reasons)]
            (run/emit! run (cond-> []
                             verdict (conj (place-review/reviewed @(:world run) place verdict))
                             failure (conj {:type :items/place-review-failed :visible-to :system
                                            :data {:place place :reason failure}})))))
        (run/emit! run [{:type :items/place-review-ran :visible-to :system
                         :data {:through through :places (vec (keys due))}}])))))
