(ns manor.engine.resolve
  "Applying what an agent calls: `resolve!` checks an action against the
  current world and applies its effect (judging it first, for one with
  :judge-job), and `run-query!` runs a query (a bridge, an adjudication or a
  composed query) and its :on-result."
  (:require [manor.actions :as a]
            [manor.engine.judges :as judges]
            [manor.engine.models :as models]
            [manor.engine.run :as run]
            [manor.format :as fmt]
            [manor.io.bridge :as bridge]
            [manor.core.items.work :as item-work]
            [manor.core.occupation :as occupation]
            [manor.recent :as recent]
            [manor.world :as w]))

(defn- action-events
  "Events for a valid action. An :act action becomes a pending bridge request."
  [action world actor args]
  (if (= :act (a/kind action))
    (let [bargs ((or (:bridge-args action) (fn [_ _ args] args)) world actor args)]
      [{:type :bridge/requested :actor actor :visible-to #{actor}
        :data {:req-id (str "req-" (inc (:seq world)))
               :bridge (:bridge action) :action (:name action)
               :args args :bridge-args bargs}}])
    (a/effect-events action world actor args)))

(defn stop-interrupted!
  "An accepted action ends an interrupted occupation first, unless it is
  carry-on or says it leaves the occupation be (:leaves-occupation?: its
  own effect resumes it, or it has nothing to do with it)."
  [run actor action]
  (when-not (or (= :carry-on (:name action)) (:leaves-occupation? action))
    (when-let [by (:interrupted-by (w/busy @(:world run) actor))]
      (run/emit! run [(occupation/free @(:world run) actor by)]))))

(defn- mark-started-alone
  "Mark occupations agents start where the scenario's :hibernate would
  already put them out of play (nobody near) with :started-alone?, so they
  return to their routine when it ends instead of taking another turn."
  [run world events]
  (if-let [hibernate (:hibernate (:scenario run))]
    (mapv #(cond-> %
             (and (= :agent/occupied (:type %)) (get-in % [:data :until])
                  (not (get-in % [:data :hibernating?])) (hibernate world (:actor %)))
             (assoc-in [:data :started-alone?] true))
          events)
    events))

(defn- wake-after-moves!
  "After `events` that moved someone (:agent/moved), wake the hibernators
  whose routine no longer applies (the scenario's :hibernate): someone
  walked in on them."
  [run events]
  (when (some #(= :agent/moved (:type %)) events)
    (when-let [hibernate (:hibernate (:scenario run))]
      (run/emit! run (occupation/wakings hibernate @(:world run))))))

(defn- reply-text [data]
  (if (string? data) data (fmt/->json data)))

(defn- resolve-judged!
  "Check a turn-ending action with :judge-job, have the work judge decide
  it at once, outside the lock, and apply its :on-result. Its :reply is
  the tool result. A failed judgement still applies, with no verdict.
  First whether the actor came on a hidden thing in doing it
  (judges/ask-uncovered), emitted before the act's own events, so it is
  neither in the reply nor checked as what the act showed others."
  [run actor action args keep-occupation?]
  (if-let [reason (a/check action @(:world run) actor args)]
    {:rejected reason}
    (let [_ (when-not keep-occupation? (stop-interrupted! run actor action))
          world @(:world run)
          {:keys [job work]} ((:judge-job action) world actor args)
          uncovered (judges/ask-uncovered run world job work)
          world (:world uncovered)
          result (select-keys (judges/ask-judge run world job (assoc work :uncovered (:uncovered uncovered))
                                                (item-work/judged-things world job))
                              [:verdict :failure :records])
          [reply emitted] (locking (:world run)
                            (judges/emit-uncovered! run uncovered)
                            (doseq [record! (:records result)] (record!))
                            (let [result (assoc (dissoc result :records) :job job :work work)
                                  before (count @(:events run))]
                              (run/emit! run (mark-started-alone run @(:world run)
                                                                 (mapv #(cond-> % (not (:actor %)) (assoc :actor actor))
                                                                       ((:on-result action) @(:world run) actor args result))))
                              [(reply-text (a/reply action @(:world run) actor args
                                                    (assoc result :events (subvec @(:events run) before))))
                               (subvec @(:events run) before)]))]
      (when (:verdict result)
        (judges/update-work-relations! run @(:world run) job (:verdict result)))
      (judges/check-events-knowledge! run actor emitted)
      {:ok true :world @(:world run) :reply reply})))

(defn prepare-action
  "Check structure and optional semantic admission before any effect or
  interruption. Return a prepared action without :admission, so queued
  simultaneous finals do not repeat the model call when applied. Ordinary
  validation still runs on the live world at application."
  [run actor action args]
  (if-let [reason (a/check action @(:world run) actor args)]
    {:rejected reason}
    (if-let [task (:admission action)]
      (let [{:keys [verdict failure]}
            (judges/adjudicate run task @(:world run) actor args
                               {:before-call #(when (run/cost-reached? run)
                                                (throw (ex-info "The run's cost limit has been reached." {})))})]
        (cond
          failure
          (do (run/emit! run [{:type :adjudication/failed :visible-to :system
                              :data {:task task :caller actor :reason failure}}])
              {:rejected (get-in run [:scenario :adjudicators task :failure-reply]
                                 "The activity check failed; nothing has started.")})
          (true? (:allowed verdict)) {:action (dissoc action :admission)}
          :else {:rejected (or (:reason verdict) "The activity was not approved; nothing has started.")}))
      {:action action})))

(defn- apply-action!
  "Check and apply an action against the current world, atomically.
  Returns {:ok true :world world-after} or {:rejected reason}. With
  `keep-occupation?` (a speaking turn in a conversation) an interrupted
  occupation goes on: the agent still decides on their own turn. An action
  with :judge-job is judged first (see `resolve-judged!`), and its result
  has the :reply; a call of it that doesn't end the turn (an ordinary
  thing put down) isn't judged. A turn-ending action with a :reply has it
  as :reply too, made from the world after it (the ruleset's travel).
  Once the world's lock is released, words heard among the events it made
  are checked for a hidden thing disclosed (judges/check-events-knowledge!)."
  ([run actor action args] (apply-action! run actor action args false))
  ([run actor action args keep-occupation?]
   (if (and (:judge-job action) (a/ends-turn? action @(:world run) actor args))
     (resolve-judged! run actor action args keep-occupation?)
     (let [[result emitted]
           (locking (:world run)
             (let [world @(:world run)
                   before (count @(:events run))]
               (if-let [reason (a/check action world actor args)]
                 [{:rejected reason}]
                 (do (when-not keep-occupation? (stop-interrupted! run actor action))
                     (let [events (mark-started-alone run @(:world run) (action-events action @(:world run) actor args))]
                       (run/emit! run events)
                       (wake-after-moves! run events))
                     [(cond-> {:ok true :world @(:world run)}
                        ;; a turn-ending action's own reply (a free one's is made by the turn)
                        (and (:reply action) (a/ends-turn? action world actor args))
                        (assoc :reply (reply-text (a/reply action @(:world run) actor args))))
                      (subvec @(:events run) before)]))))]
       (when (seq emitted)
         (judges/check-events-knowledge! run actor emitted))
       result))))

(defn resolve!
  "Admit an action before starting it. Rejections leave any existing
  occupation intact; accepted actions are revalidated and applied."
  ([run actor action args] (resolve! run actor action args false))
  ([run actor action args keep-occupation?]
   (let [{:keys [action rejected]} (prepare-action run actor action args)]
     (if rejected
       {:rejected rejected}
       (apply-action! run actor action args keep-occupation?)))))

(defn free-reply
  "The tool result for an accepted free action: its :reply (a string as is,
  anything else as JSON), computed from the world after its effect, or \"ok\"."
  [action world actor args]
  (if (:reply action)
    (reply-text (a/reply action world actor args))
    "ok"))

(defn query-services
  "Engine-owned I/O for a composed query. Raw intermediate records are operator-only;
  only the query's checked projection is returned to its caller. `(recent)`
  gives the caller's own last few narrated lines, for a judge's context;
  `(events)` the run's events so far, for a query that reads what others
  have seen (each through manor.recent, so by their own visibility).
  `(decide who state questions ctx)` asks the run's decision model
  (models/decide!) and gives its checked answers."
  [run actor]
  (let [budget! #(when-let [cap (get-in run [:opts :max-cost])]
                   (when (>= (w/total-cost @(:world run)) cap)
                     (throw (ex-info "The run's cost limit has been reached." {}))))]
    {:bridge (fn [bridge-name args]
               (budget!)
               (let [{:keys [result error cost]} (bridge/call (:scenario run) (:opts run) (run/bridge-ctx run) bridge-name args)]
                 (run/emit! run [{:type :bridge/called :actor actor :visible-to :system
                                  :data {:bridge bridge-name :args args :result result :error error}}])
                 (run/record-bridge-cost! run actor bridge-name cost)
                 (when error (throw (ex-info error {})))
                 result))
     :adjudicate (fn [task args]
                   (budget!)
                   (let [{:keys [verdict failure]}
                         (judges/adjudicate run task @(:world run) actor args
                                            {:before-call budget!})]
                     (when failure (throw (ex-info failure {})))
                     verdict))
     :decide (fn [who state questions ctx]
               (budget!)
               (:answers (models/decide! run who state questions ctx)))
     :recent (fn [] (recent/lines @(:world run) (run/events run) actor))
     :events (fn [] (run/events run))}))

(defn run-query!
  "Run a bridge or internal adjudication query during a turn. Only checked
  adjudication results reach :on-result; technical failures have no effects.
  Speaking-turn queries keep the caller's occupation, even if interrupted.
  `after` (fn [result before], optional) is called once the :on-result's
  events are recorded and before the :reply is made, outside the world's
  lock, with the count of the run's events `before` them: where the people
  an action's :react names answer (manor.engine.ask/run-reactions!).
  With a result, the returned map has :events, the run's events from
  `before` on (the :on-result's and the reactions'), for :ends-turn?.
  Words heard among the :on-result's events are checked for a hidden thing
  disclosed (judges/check-events-knowledge!) before the reactions, outside
  the lock; each reaction's are checked as its answer is applied."
  ([run actor action args] (run-query! run actor action args false))
  ([run actor action args keep-occupation?] (run-query! run actor action args keep-occupation? nil))
  ([run actor action args keep-occupation? after]
   (let [world @(:world run)]
     (if-let [reason (a/check action world actor args)]
       {:error reason}
       (let [_ (when-not keep-occupation? (stop-interrupted! run actor action))
             world @(:world run)
             task (:adjudicate action)
             spec (get-in run [:scenario :adjudicators task])
             composed (:query-fn action)
             bargs (when-not (or task composed) ((or (:bridge-args action) (fn [_ _ args] args)) world actor args))
             {:keys [result error cost] :as res}
             (cond
               composed (try {:result (composed world actor args (query-services run actor))}
                             (catch Exception e {:error "The enquiry failed; try again later." :failure (ex-message e)}))
               task
               (let [{:keys [verdict failure]} (judges/adjudicate run task world actor args nil)]
                 (if failure
                   {:error (or (:failure-reply spec) "The enquiry failed; try again later.") :failure failure}
                   {:result verdict}))
               :else (bridge/call (:scenario run) (:opts run) (run/bridge-ctx run) (:bridge action) bargs))
             [before applied]
             (locking (:world run)
               (if (or task composed)
                 (when error
                   (run/emit! run [{:type :adjudication/failed :visible-to :system
                                    :data {:task (or task (:name action)) :caller actor :reason (:failure res)}}]))
                 (do (run/emit! run [{:type :bridge/called :actor actor :visible-to #{actor}
                                      :data {:bridge (:bridge action) :args bargs :result result :error error}}])
                     (run/record-bridge-cost! run actor (:bridge action) cost)))
               (let [before (count @(:events run))]
                 (when (and result (:on-result action))
                   (let [events (mapv #(cond-> % (not (:actor %)) (assoc :actor actor))
                                      ((:on-result action) @(:world run) actor args result))]
                     (run/emit! run events)
                     (wake-after-moves! run events)))
                 [before (subvec @(:events run) before)]))]
         ;; the :on-result's own; reactions are checked as each answer is applied
         (judges/check-events-knowledge! run actor applied)
         (when (and result after) (after result before))
         (locking (:world run)
           (cond
             (and error (:failure-reply spec)) (assoc res :reply error)
             (and result (:reply action))
             (assoc res :events (subvec @(:events run) before)
                    :reply (reply-text (a/reply action @(:world run) actor args
                                                (assoc result :events (subvec @(:events run) before)))))
             result (assoc res :events (subvec @(:events run) before))
             :else res)))))))
