(ns manor.engine.resolve
  "Applying what an agent calls: `resolve!` checks an action against the
  current world (and its :admission) and applies its effect (judging it first, for one with
  :judge-job), and `run-query!` runs a query (a bridge, an adjudication or a
  composed query) and its :on-result."
  (:require [manor.actions :as a]
            [manor.engine.judges :as judges]
            [manor.engine.models :as models]
            [manor.engine.run :as run]
            [manor.format :as fmt]
            [manor.io.bridge :as bridge]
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

(defn apply-occupation-policy!
  "What `moment` of a turn under occupation `policy` (a turn mode's
  :occupation-policy, manor.engine.turn/modes) does to `actor`'s
  interrupted occupation. `moment` is :action (an accepted action that
  doesn't end the turn), :turn-ending (an accepted one that does) or
  :forfeit (the turn ended with none; `action` is then nil).
  :end-on-action: any accepted action ends it (`stop-interrupted!`: not
  carry-on, nor one with :leaves-occupation?); a forfeit resumes it.
  :end-on-final: only a turn-ending action ends it, as above; a forfeit
  resumes it. :preserve: nothing touches it."
  [run actor policy moment action]
  (case policy
    :preserve nil
    (:end-on-action :end-on-final)
    (case moment
      :forfeit (when (:interrupted-by (w/busy @(:world run) actor))
                 (run/emit! run [(occupation/resume @(:world run) actor)]))
      :action (when (= :end-on-action policy) (stop-interrupted! run actor action))
      :turn-ending (stop-interrupted! run actor action))))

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
  "Have the work judge decide a checked turn-ending action with :judge-job
  at once (judges/prepare-job, then judges/apply-job! with its :on-result
  as the outcome). Its :reply is the tool result. A failed judgement still
  applies, with no verdict. What the actor came on in doing it is emitted
  before the act's own events, so it isn't in the reply."
  [run actor action args policy]
  (apply-occupation-policy! run actor policy :turn-ending action)
  (let [world @(:world run)
        {:keys [job work]} ((:judge-job action) world actor args)
        prepared (judges/prepare-job run world job work)
        result (assoc (select-keys prepared [:verdict :failure]) :job job :work work)
        emitted (judges/apply-job! run job work prepared
                                   (fn [world]
                                     (mark-started-alone run world
                                                         (mapv #(cond-> % (not (:actor %)) (assoc :actor actor))
                                                               ((:on-result action) world actor args result)))))]
    {:ok true :world @(:world run)
     :reply (reply-text (a/reply action @(:world run) actor args (assoc result :events emitted)))}))

(defn- admitted
  "Nil if `action` may start: it has no :admission, or its adjudicator
  allows it; else the reason it is rejected. Asked after the structural
  check and before any effect or interruption."
  [run actor action args]
  (when-let [task (:admission action)]
    (let [{:keys [verdict failure]}
          (judges/adjudicate run task @(:world run) actor args
                             {:before-call #(when (run/cost-reached? run)
                                              (throw (ex-info "The run's cost limit has been reached." {})))})]
      (cond
        failure
        (do (run/emit! run [{:type :adjudication/failed :visible-to :system
                             :data {:task task :caller actor :reason failure}}])
            (get-in run [:scenario :adjudicators task :failure-reply]
                    "The activity check failed; nothing has started."))
        (true? (:allowed verdict)) nil
        :else (or (:reason verdict) "The activity was not approved; nothing has started.")))))

(defn- apply-action!
  "Apply a checked, admitted action. Returns {:ok true :world world-after}.
  `policy` (an occupation policy, `apply-occupation-policy!`) says whether
  it ends an interrupted occupation first. An action with :judge-job is judged first (see `resolve-judged!`),
  and its result has the :reply; a call of it that doesn't end the turn
  (an ordinary thing put down) isn't judged. A turn-ending action with a
  :reply has it as :reply too, made from the world after it (the ruleset's
  travel). Then the post-commit observers see what it emitted
  (judges/flush-observers!)."
  [run actor action args policy]
  (let [world @(:world run)
        ends? (a/ends-turn? action world actor args)]
    (if (and (:judge-job action) ends?)
      (resolve-judged! run actor action args policy)
      (let [_ (apply-occupation-policy! run actor policy (if ends? :turn-ending :action) action)
            events (mark-started-alone run @(:world run) (action-events action @(:world run) actor args))
            _ (run/emit! run events)
            _ (wake-after-moves! run events)
            result (cond-> {:ok true :world @(:world run)}
                     ;; a turn-ending action's own reply (a free one's is made by the turn)
                     (and (:reply action) ends?)
                     (assoc :reply (reply-text (a/reply action @(:world run) actor args))))]
        (judges/flush-observers! run actor)
        result))))

(defn resolve!
  "Check an action against the current world, then its :admission, and
  apply it. Returns {:ok true :world world-after} (with :reply for some
  turn-ending actions, see `apply-action!`) or {:rejected reason}.
  `policy` (default :end-on-action, an agent's own turn) is the turn's
  occupation policy (`apply-occupation-policy!`). Rejections leave any
  existing occupation intact."
  ([run actor action args] (resolve! run actor action args :end-on-action))
  ([run actor action args policy]
   (if-let [reason (or (a/check action @(:world run) actor args)
                       (admitted run actor action args))]
     {:rejected reason}
     (apply-action! run actor action args policy))))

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
  `policy` (default :end-on-action) is the turn's occupation policy
  (`apply-occupation-policy!`), applied to it as to an action that doesn't
  end the turn (one whose :ends-turn? says so is handled by the turn).
  `after` (fn [result before], optional) is called once the :on-result's
  events are recorded and before the :reply is made, with the count of the run's events `before` them: where the people
  an action's :react names answer (manor.engine.ask/run-reactions!).
  With a result, the returned map has :events, the run's events from
  `before` on (the :on-result's and the reactions'), for :ends-turn?.
  The post-commit observers see what the query emitted
  (judges/flush-observers!) before the reactions, and again at its end
  (what the answers left, such as an answer not given)."
  ([run actor action args] (run-query! run actor action args :end-on-action))
  ([run actor action args policy] (run-query! run actor action args policy nil))
  ([run actor action args policy after]
   (let [world @(:world run)]
     (if-let [reason (a/check action world actor args)]
       {:error reason}
       (let [_ (apply-occupation-policy! run actor policy :action action)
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
             _ (if (or task composed)
                 (when error
                   (run/emit! run [{:type :adjudication/failed :visible-to :system
                                    :data {:task (or task (:name action)) :caller actor :reason (:failure res)}}]))
                 (do (run/emit! run [{:type :bridge/called :actor actor :visible-to #{actor}
                                      :data {:bridge (:bridge action) :args bargs :result result :error error}}])
                     (run/record-bridge-cost! run actor (:bridge action) cost)))
             before (count @(:events run))
             _ (when (and result (:on-result action))
                 (let [events (mapv #(cond-> % (not (:actor %)) (assoc :actor actor))
                                    ((:on-result action) @(:world run) actor args result))]
                   (run/emit! run events)
                   (wake-after-moves! run events)))]
         (judges/flush-observers! run actor)
         (when (and result after)
           (after result before)
           (judges/flush-observers! run actor))
         (cond
           (and error (:failure-reply spec)) (assoc res :reply error)
           (and result (:reply action))
           (assoc res :events (subvec @(:events run) before)
                  :reply (reply-text (a/reply action @(:world run) actor args
                                              (assoc result :events (subvec @(:events run) before)))))
           result (assoc res :events (subvec @(:events run) before))
           :else res))))))
