(ns manor.engine.resolve
  "Applying what an agent calls: `execute!` checks a call against the
  current world (and its :admission) and carries it out: an :act's bridge
  request, a :run (with the engine's services, `query-services`), the
  :bridge or :adjudicate shorthand, or a plain :effect."
  (:require [manor.actions :as a]
            [manor.engine.judges :as judges]
            [manor.engine.models :as models]
            [manor.engine.run :as run]
            [manor.format :as fmt]
            [manor.io.bridge :as bridge]
            [manor.core.occupation :as occupation]
            [manor.recent :as recent]
            [manor.world :as w]))

(defn- bridge-args
  "The arguments an action's :bridge is called with: its :bridge-args, or the call's own."
  [action world actor args]
  ((or (:bridge-args action) (fn [_ _ args] args)) world actor args))

(defn- bridge-request
  "The pending bridge request an :act call becomes, for the operator to approve."
  [action world actor args]
  [{:type :bridge/requested :actor actor :visible-to #{actor}
    :data {:req-id (str "req-" (inc (:seq world)))
           :bridge (:bridge action) :action (:name action)
           :args args :bridge-args (bridge-args action world actor args)}}])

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

(defn- with-actor
  "`events` with `actor` filled in where they name none."
  [actor events]
  (mapv #(cond-> % (not (:actor %)) (assoc :actor actor)) events))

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

(defn query-services
  "Engine-owned I/O for a composed query. Raw intermediate records are operator-only;
  only the query's checked projection is returned to its caller. `(recent)`
  gives the caller's own last few narrated lines, for a judge's context;
  `(events)` the run's events so far, for a query that reads what others
  have seen (each through manor.recent, so by their own visibility);
  `(world)` the live world, for a call that checks again after a model call.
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
     :events (fn [] (run/events run))
     :world (fn [] @(:world run))}))


(defn- judge-job-service
  "The scene judge as a service of `actor`'s call: judge `job` with its
  `work` (judges/prepare-job) and apply it (judges/apply-job!), its
  outcome the events (outcome-events-fn world judged) makes of the live
  world, `judged` being {:verdict .. :failure .. :job .. :work ..}, with
  the actor filled in. A failed judgement still applies, with no verdict.
  Returns `judged` with :events, the outcome's events as emitted."
  [run actor]
  (fn [job work outcome-events-fn]
    (let [prepared (judges/prepare-job run @(:world run) job work)
          judged (assoc (select-keys prepared [:verdict :failure]) :job job :work work)
          emitted (judges/apply-job! run job work prepared
                                     (fn [world]
                                       (mark-started-alone run world (with-actor actor (outcome-events-fn world judged)))))]
      (assoc judged :events emitted))))

(defn services
  "The engine's services for a call's :run: `query-services`, and
  :judge-job (see `judge-job-service`)."
  [run actor]
  (assoc (query-services run actor) :judge-job (judge-job-service run actor)))

(defn- run-adjudication
  "The :adjudicate shorthand: the scenario's adjudicator for its task.
  {:result verdict} or {:error text :failure reason}."
  [run actor action args]
  (let [task (:adjudicate action)
        {:keys [verdict failure]} (judges/adjudicate run task @(:world run) actor args nil)]
    (if failure
      (do (run/emit! run [{:type :adjudication/failed :visible-to :system
                           :data {:task task :caller actor :reason failure}}])
          {:error (or (get-in run [:scenario :adjudicators task :failure-reply])
                      "The enquiry failed; try again later.")
           :failure failure})
      {:result verdict})))

(defn- run-bridge
  "The :bridge shorthand: call it, recorded as a :bridge/called the caller
  sees, its cost counted. {:result r} or {:error text}."
  [run actor action args]
  (let [bargs (bridge-args action @(:world run) actor args)
        {:keys [result error cost]} (bridge/call (:scenario run) (:opts run) (run/bridge-ctx run) (:bridge action) bargs)]
    (run/emit! run [{:type :bridge/called :actor actor :visible-to #{actor}
                     :data {:bridge (:bridge action) :args bargs :result result :error error}}])
    (run/record-bridge-cost! run actor (:bridge action) cost)
    (if error {:error error} {:result result})))

(defn- run-fn
  "The call's :run: {:result r :events [..]}, or {:error text :failure
  reason} when it throws (a failed enquiry, recorded as
  :adjudication/failed)."
  [run actor action args]
  (try ((:run action) @(:world run) actor args (services run actor))
       (catch Exception e
         (run/emit! run [{:type :adjudication/failed :visible-to :system
                          :data {:task (:name action) :caller actor :reason (ex-message e)}}])
         {:error "The enquiry failed; try again later." :failure (ex-message e)})))

(defn- carry-out!
  "Carry out a checked, admitted call of `action` (one `a/for-call` made):
  an :act's bridge request; its :run; for an old query (:query?) its :run
  or the :adjudicate or :bridge shorthand, then its :on-result of a
  result; else its :effect. Returns {:result r} or {:error text :failure
  reason}, and :since, the count of the run's events its outcome starts
  from: where the call began, or for an old query where its result was had."
  [run actor action args]
  (let [begun (count @(:events run))
        query? (:query? action)
        ran (cond (:run action) (run-fn run actor action args)
                  (and query? (:adjudicate action)) (run-adjudication run actor action args)
                  query? (run-bridge run actor action args))
        since (if query? (count @(:events run)) begun)
        result (:result ran)
        events (cond
                 (= :act (a/kind action)) (mark-started-alone run @(:world run) (bridge-request action @(:world run) actor args))
                 (:error ran) []
                 query? (when (and result (:on-result action))
                          (with-actor actor ((:on-result action) @(:world run) actor args result)))
                 (:run action) (mark-started-alone run @(:world run) (with-actor actor (:events ran)))
                 :else (mark-started-alone run @(:world run) (a/effect-events action @(:world run) actor args)))]
    (run/emit! run events)
    (wake-after-moves! run events)
    (assoc (select-keys ran [:result :error :failure]) :since since)))

(defn- outcome-reply
  "The call's tool reply from `world` after it: its :reply, given the
  `outcome` ({:result :events}) for a :run or :react action, and for an
  old query its result with the :events; else \"ok\" (free), \"done\"
  (final), the :act's request, or a query's result as JSON."
  [action world actor args {:keys [result events] :as outcome}]
  (let [k (a/kind action)]
    (cond
      (= :act k) "requested; it will happen if the operator approves"
      (:query? action) (if (and (:reply action) result)
                         (reply-text (a/reply action world actor args (assoc result :events events)))
                         (fmt/->json result))
      (and (:reply action) (or (:run action) (:react action))) (reply-text (a/reply action world actor args outcome))
      (:reply action) (reply-text (a/reply action world actor args))
      (= :final k) "done"
      :else "ok")))

(defn execute!
  "Check `actor`'s call of `action` with `args` against the current world
  (a/check, then its :admission) and carry it out. `policy` (default
  :end-on-action) is the turn's occupation policy
  (`apply-occupation-policy!`): a turn-ending call ends an interrupted
  occupation as :turn-ending, any other as :action; for an action with
  :ends-turn?, as :action before the call and as :turn-ending after it,
  if that call ended the turn. `react` (fn [action
  args result before], optional) has the people the action's :react names
  answer a successful call (manor.engine.ask/run-reactions!); the
  post-commit observers see the call (judges/flush-observers!) before the
  reactions and again after them. A turn-ending call's reply (by its
  :kind; not a judged act's :run without :ends-turn?) is made before the
  observers see it, unless others then answered it.
  Returns {:rejected reason} (a query's check: {:error reason}),
  {:error text :failure reason} (a failed enquiry, with :reply when the
  adjudicator has a :failure-reply), or {:ok true :reply text :ends? bool
  :world world-after :result r :events [..]}: :events the run's events
  from the outcome's start, :ends? whether the call ends the turn: when
  the action has :ends-turn?, that decides for each call after it ran
  (given its result and events); otherwise its :kind (:final or :act)."
  ([run actor action args] (execute! run actor action args nil))
  ([run actor action args {:keys [policy react] :or {policy :end-on-action}}]
   (let [action (a/for-call action @(:world run) actor args)
         final? (a/ends-turn? action)
         decides? (some? (:ends-turn? action))]
     (if-let [reason (a/check action @(:world run) actor args)]
       (if (:query? action) {:error reason} {:rejected reason})
       (if-let [reason (admitted run actor action args)]
         {:rejected reason}
         (let [_ (apply-occupation-policy! run actor policy (if (and final? (not decides?)) :turn-ending :action) action)
               {:keys [result error failure since]} (carry-out! run actor action args)
               ;; a turn-ending call's reply is made before the observers see it, as it always was
               ;; (not a judged act's, whose :run the observers follow)
               early (when (and final? (or (not (:run action)) decides?) (not error))
                       (outcome-reply action @(:world run) actor args {:result result :events (subvec @(:events run) since)}))
               _ (judges/flush-observers! run actor)
               flushed (count @(:events run))
               _ (when (and react (:react action) (not error))
                   (react action args result since)
                   (judges/flush-observers! run actor))
               ;; once others have answered, the reply tells of their answers
               early (when (= flushed (count @(:events run))) early)
               events (subvec @(:events run) since)
               ends? (if decides?
                       (boolean (and (not error) ((:ends-turn? action) @(:world run) actor args result events)))
                       (boolean final?))
               world @(:world run)]
           (when (and ends? (or decides? (not final?)))
             (apply-occupation-policy! run actor policy :turn-ending action))
           (if error
             (cond-> {:error error :failure failure}
               (and (:adjudicate action) (get-in run [:scenario :adjudicators (:adjudicate action) :failure-reply]))
               (assoc :reply error))
             {:ok true :world world :result result :events events :ends? ends?
              :reply (or early (outcome-reply action world actor args {:result result :events events}))})))))))
