(ns manor.engine.judges
  "The narrow model calls that answer one checked question: the work judge,
  the nightly steward, scenario adjudicators, the recent weather's writer,
  and the Jev relations updater.
  Each checked LLM call gets up to three correction attempts and a safe
  failure; the domain code (manor.core.items, manor.judging.relations,
  the scenario) owns the prompts and the checks."
  (:require [manor.core.conversation :as conversation]
            [manor.core.items.work :as item-work]
            [manor.core.relations :as relations]
            [manor.engine.models :as models]
            [manor.engine.run :as run]
            [manor.judging.knowledge :as knowledge-judge]
            [manor.judging.made-review :as made-review]
            [manor.judging.place-review :as place-review]
            [manor.judging.relations :as relations-judge]
            [manor.judging.scene :as item-judge]
            [manor.judging.steward :as item-steward]
            [manor.judging.tidy :as tidy]
            [manor.knowledge :as knowledge]
            [manor.recent :as recent]
            [manor.weather :as weather]
            [manor.world :as w]))

(def max-attempts
  "Total attempts for a checked model answer: the initial call plus corrections."
  4)

(defn- lookup-step
  "The replies to a response whose tool calls are all `lookups` (tool name ->
  (fn [raw-args] {:reply text} or {:error reason})), with :error when one
  failed and :used? when one answered."
  [lookups calls]
  (let [results (mapv (fn [{:keys [name arguments]}] ((get lookups name) arguments)) calls)
        error (some :error results)]
    {:replies (mapv (fn [{:keys [id name]} {:keys [reply error]}]
                      {:role "tool" :tool_call_id id
                       :content (if error (str "error: " error ". Call " name " again, or answer.") reply)})
                    calls results)
     :error error
     :used? (boolean (some :reply results))}))

(defn- lookups-spent
  "Replies to lookup calls once none are left, or alongside an answer."
  [calls why]
  (mapv (fn [{:keys [id name]}] {:role "tool" :tool_call_id id :content (str "ignored: " name " " why)}) calls))

(defn ask-structured!
  "Shared narrow model-call lifecycle: checked answer, up to three corrections,
  usage/transcript logging and safe failure. The domain owns prompts/checks.
  A request may offer `:lookups`, tools the model may call before answering
  (name -> (fn [raw-args] {:reply text} or {:error reason})), at most
  `:max-lookups` (default 1) answered calls in all. A response that only
  calls lookups gets their replies and doesn't spend an attempt, unless one
  of them fails; lookup calls beside an answer, or beyond the limit, are
  ignored. With `:keep-messages?`, a verdict comes with the conversation's
  :messages, for a follow-up in the same conversation."
  [run identity {:keys [messages tools ctx label defer-records? model before-call lookups max-lookups keep-messages?]
                 :or {label "adjudicator" max-lookups 1}} check]
  (let [records (atom [])
        record! (fn [f & args]
                  (if defer-records?
                    (swap! records conj #(apply f args))
                    (apply f args)))
        opts (:opts run)
        model (or model (:judge-model opts) (:model opts))
        result
        (try
          (loop [messages messages, attempt 0, step 0, looked 0]
            (when before-call (before-call))
            (let [request (cond-> {:model model :messages messages :tools tools
                                   :max-tokens (:max-tokens opts) :reasoning (:reasoning opts)
                                   :tool-choice (:tool-choice opts)}
                            (:provider opts) (assoc :provider (:provider opts)))
                  response (models/complete! run identity (assoc request :ctx (assoc ctx :step step :looked looked)))
                  _ (record! models/record-usage! run identity request response)
                  calls (:tool-calls response)
                  lookup-calls (filter #(contains? lookups (:name %)) calls)
                  only-lookups? (and (seq calls) (= (count lookup-calls) (count calls)))
                  {:keys [verdict error replies used?]}
                  (try (cond
                         (and only-lookups? (< looked max-lookups)) (lookup-step lookups lookup-calls)
                         only-lookups? {:error "no lookups left"
                                        :replies (lookups-spent lookup-calls "(none left): answer now")}
                         :else (let [answer (check (update response :tool-calls #(vec (remove (set lookup-calls) %))))]
                                 (update answer :replies #(into (lookups-spent lookup-calls "(only an answer counts here)") %))))
                       (catch Throwable t
                         (record! models/record-call! run identity request response [])
                         (throw t)))
                  next-messages (into (models/conj-reply messages (:message response)) replies)]
              (record! models/record-call! run identity request response replies)
              (cond verdict {:verdict verdict :messages next-messages}
                    used? (recur next-messages attempt (inc step) (inc looked))
                    (< (inc attempt) max-attempts) (recur next-messages (inc attempt) (inc step) looked)
                    :else {:failure (str "no valid answer after " max-attempts " attempts: " error)})))
          (catch Throwable t
            {:failure (str "the " label " call failed: " (ex-message t))}))]
    (cond-> result
      (not keep-messages?) (dissoc :messages)
      defer-records? (assoc :records @records))))

(defn- review-made
  "The judge's `result` after its second look at the new things it made
  (manor.judging.made-review), in the same conversation. If the
  review fails, the verdict stands as it was."
  [run world job {:keys [verdict messages records] :as result} request]
  (let [{:keys [candidates made] :as review} (made-review/review-request world job verdict messages (run/events run))
        reviewed (ask-structured! run "judge"
                                  (assoc (select-keys review [:messages :tools :lookups :max-lookups])
                                         :label "judge" :defer-records? true
                                         :ctx (assoc (:ctx request) :role :made-review :made made))
                                  #(made-review/review-check world job verdict candidates %))]
    (-> result
        (dissoc :messages)
        (assoc :records (into (vec records) (:records reviewed)))
        (cond-> (:verdict reviewed) (assoc :verdict (:verdict reviewed))))))

(defn ask-judge
  "Ask the judge what `job` did to the judged `things` (see
  items/judged-things): {:summary :changes}, with :inner when the scenario
  has inner state and it changed, :physical for changes to bodies and, for
  an immediate act (a job with :act?), :moved, or {:failure reason}. An
  act's recent lines are the actor's last, not those since a job began. A bad
  answer is sent back with the reason, up to four total attempts. Each call is
  recorded in llm.edn as agent \"judge\", and its usage counts towards the
  run's cost. The recent lines name things as the worker knows them
  (manor.knowledge/world-for)."
  [run world job work things]
  (let [seen (knowledge/world-for world (:actor job))
        work (assoc work :recent (if (:act? job)
                                   (recent/shared-lines seen (run/events run) (:actor job))
                                   (recent/scene-lines seen (run/events run) job)))
        request (assoc (item-judge/judge-request (:scenario run) world job work)
                       :label "judge" :defer-records? true :keep-messages? true
                       :ctx (assoc (select-keys work [:minutes :stopped-early? :luck])
                                   :role :judge :world world :job job :things things
                                   :focus (item-work/focus-things world job)))
        {:keys [verdict] :as result} (ask-structured! run "judge" request
                                                      #(item-judge/judgement % world things (get-in run [:scenario :inner]) job))]
    (if (made-review/needed? job verdict)
      (review-made run world job result request)
      (dissoc result :messages))))

(defn update-relations!
  "Evaluate interpersonal relation shifts for `interaction` with the run's
  decision model (\"decision/relations\", manor.judging.relations) and emit
  any resulting `:person/relations-changed` events. Skips when the scenario
  has no `:relations`, the run's cost limit is reached, or no questions
  apply. A failed decision call records a `:relations/failed` system event
  and leaves relations unchanged."
  [run world source interaction]
  (when-let [cfg (and (not (run/cost-reached? run))
                      (relations/config world (get-in run [:scenario :relations])))]
    (when-let [{:keys [state questions meta]} (relations-judge/request world cfg interaction)]
      (try
        (let [resp (models/decide! run "decision/relations" state questions
                                   {:kind :relations :source source :interaction interaction})
              evs (relations-judge/apply-answers @(:world run) cfg source meta (:answers resp))]
          (when (seq evs) (run/emit! run evs)))
        (catch Throwable t
          (run/emit! run [{:type :relations/failed :visible-to :system
                           :data {:source source :reason (or (ex-message t) (str t))}}]))))))

(defn update-conversation-relations!
  "Update interpersonal relations after conversation `conv` from its `events`."
  [run world conv events]
  (when-let [interaction (relations-judge/conversation-interaction world events conv)]
    (update-relations! run world {:conversation (:id conv)} interaction)))

(defn update-work-relations!
  "Update interpersonal relations after a judged act or job (`job`, `verdict`)."
  [run world job verdict]
  (when-let [interaction (relations-judge/work-interaction world job verdict)]
    (update-relations! run world {(if (:act? job) :act :job) (:id job)} interaction)))

(defn- check-knowledge!
  "Ask the run's decision model (\"decision/knowledge\", manor.judging.knowledge)
  the request `request-for` makes of the world (nil: nothing to ask), and
  emit a :knowledge/learned for each person it teaches, by `apply-answers`
  (knowledge-judge/apply-disclosed-answers or apply-noticed-answers); `mode`
  (:disclosed or :noticed) names the question for the call's record. Asks
  nothing when the run's cost limit is reached. The call is made on a
  snapshot; the answers are applied on the live world, so a subject hidden
  again or learned meanwhile isn't learned twice. A failed
  call records :knowledge/failed and changes nothing."
  [run source mode apply-answers request-for]
  (when-not (run/cost-reached? run)
    (try
      (when-let [{:keys [state questions asked]} (request-for @(:world run))]
        (let [resp (models/decide! run "decision/knowledge" state questions
                                   {:kind :knowledge :mode mode :source source :asked asked})
              evs (apply-answers @(:world run) asked (:answers resp))]
          (when (seq evs) (run/emit! run evs))))
      (catch Throwable t
        (run/emit! run [(knowledge-judge/failed source (or (ex-message t) (str t)))])))))

(defn ask-uncovered
  "Whether the worker on `job` came on a hidden thing in its course
  (knowledge-judge/uncovered-request, `work` its outcome), on the snapshot
  `world`, asked as \"decision/knowledge\" and rolled
  (knowledge-judge/uncovered-rolls). Never emits, so a job's future may
  call it: {:records [thunks] :events [rolled] :failed event-or-nil :world
  world' :uncovered [names]}, where `world'` is `world` with what was
  uncovered learned (applied with w/apply-event, so :seq is unchanged and
  ids made from it stay the same) and :uncovered the names of those
  things. The caller runs the records, emits the rolled events and the
  :knowledge/learned events rebuilt on the live world
  (knowledge-judge/uncovered-learned), and any failure. Nothing is asked
  at the run's cost limit; a failed call gives :failed and leaves the world
  as it was."
  [run world job work]
  (let [nothing {:records [] :events [] :failed nil :world world :uncovered []}]
    (if (run/cost-reached? run)
      nothing
      (if-let [{:keys [state questions asked]} (knowledge-judge/uncovered-request world job work)]
        (try
          (let [{:keys [response records]}
                (models/decide-deferred! run "decision/knowledge" state questions
                                         {:kind :knowledge :mode :uncovered :source {:job (:id job)} :asked asked})
                rolled (knowledge-judge/uncovered-rolls world job asked (:answers response))
                learned (knowledge-judge/uncovered-learned world rolled)]
            {:records records :events rolled :failed nil
             :world (reduce w/apply-event world learned)
             :uncovered (mapv #(:name (knowledge/describe-subject world (get-in % [:data :subject]))) learned)})
          (catch Throwable t
            (assoc nothing :failed (knowledge-judge/failed {:job (:id job)} (or (ex-message t) (str t))))))
        nothing))))

(defn emit-uncovered!
  "Apply `uncovered` (from `ask-uncovered`) to the live run: its records,
  then its rolled events, the :knowledge/learned events they give on the
  live world, and any failure, in that order."
  [run {:keys [records events failed]}]
  (doseq [record! records] (record!))
  (when (seq events)
    (run/emit! run events)
    (let [learned (knowledge-judge/uncovered-learned @(:world run) events)]
      (when (seq learned) (run/emit! run learned))))
  (when failed (run/emit! run [failed])))

(defn check-disclosed!
  "Whether `lines` (events: a conversation's lines, or words heard outside
  one) disclosed a hidden thing to someone who heard them and didn't know
  of it (`disclosed-request`), by `check-knowledge!`."
  [run source lines]
  (check-knowledge! run source :disclosed knowledge-judge/apply-disclosed-answers
                    #(knowledge-judge/disclosed-request % lines)))

(defn check-conversation-knowledge!
  "After conversation `conv`, whether its lines (among `events`, the
  conversation's own) disclosed a hidden thing to someone who heard them:
  all of them at once, so a later line can lean on an earlier one."
  [run conv events]
  (when (seq (:hidden @(:world run)))
    (check-disclosed! run {:conversation (:id conv)} (conversation/lines events (:id conv)))))

(defn- check-noticed!
  "Whether bystanders who saw `event` (a sight, knowledge-judge/witnessed)
  noticed a hidden thing it names: one call for each place they stand in
  (knowledge-judge/noticed-request, on the world as it is now, after the
  event), each by `check-knowledge!`."
  [run event]
  (let [source {:sight (:actor event) :events [(:id event)]}]
    (doseq [request (or (knowledge-judge/noticed-request @(:world run) event) [])]
      (check-knowledge! run source :noticed knowledge-judge/apply-noticed-answers
                        (constantly request)))))

(defn check-events-knowledge!
  "After `events` were emitted (by an action or a query of `actor`, or with
  no agent behind them: the round's own changes, an operator's command,
  `actor` then naming that source), whether the words heard among them
  outside a conversation (knowledge-judge/speech: something said, whispered
  or called) disclosed a hidden thing to someone who heard them, whether
  what each reader among them was shown (an :item/read,
  knowledge-judge/read-request) disclosed one to them, and whether someone
  who saw one of them (knowledge-judge/witnessed) noticed a hidden thing it
  names. A conversation's lines are left to `check-conversation-knowledge!`."
  [run actor events]
  (when (seq (:hidden @(:world run)))
    (let [heard (knowledge-judge/speech events)]
      (when (seq heard)
        (check-disclosed! run {:speech actor :events (mapv :id heard)} heard))
      (doseq [ev (filter knowledge-judge/reading? events)]
        (check-knowledge! run {:read (:actor ev) :events [(:id ev)]} :disclosed
                          knowledge-judge/apply-disclosed-answers
                          #(knowledge-judge/read-request % ev)))
      (doseq [ev (knowledge-judge/witnessed @(:world run) events)]
        (check-noticed! run ev)))))

(defn- conversation-line?
  "Is `event` part of a conversation (tagged :conversation)? Those are
  judged once, with the whole conversation (manor.engine.talk)."
  [event]
  (some? (get-in event [:data :conversation])))

(defn flush-observers!
  "Run the post-commit observers on every event emitted since the last
  flush: the run's events from its :observed-through cursor on. The cursor
  is moved to the end first, so what the observers emit (a
  :knowledge/learned, a failure) is left to the next flush and no event is
  observed twice or missed. The only observer is
  `check-events-knowledge!`, given `source` (an agent id, :round or
  \"operator\") and the events outside a conversation. Called outside the
  world's lock at the engine's clean boundaries: after an action, a query's
  result or an asking, an answer, a judged job, a turn, the round's
  pre-turn phase and an operator command."
  [run source]
  (let [events @(:events run)
        from @(:observed-through run)]
    (when (< from (count events))
      (reset! (:observed-through run) (count events))
      (check-events-knowledge! run source (filterv (complement conversation-line?) (subvec events from))))))

;; ---------------------------------------------------------------------------
;; The scene judge's one path: timed jobs ending (manor.engine.work) and
;; immediate judged acts (manor.engine.resolve) alike

(defn prepare-job
  "Judge `job` with its `work` (its outcome) on the snapshot `world`,
  emitting nothing, so a job's future may call it: first whether the worker
  came on a hidden thing in its course (`ask-uncovered`), then the scene
  judge (`ask-judge`) on the world in which they know it, told so. Every
  call's records are deferred. {:verdict v} or {:failure reason}, with
  :records and :uncovered, for `apply-job!`."
  [run world job work]
  (let [uncovered (ask-uncovered run world job work)
        world (:world uncovered)]
    (assoc (select-keys (ask-judge run world job (assoc work :uncovered (:uncovered uncovered))
                                   (item-work/judged-things world job))
                        [:verdict :failure :records])
           :uncovered (dissoc uncovered :world))))

(defn apply-job!
  "Apply `prepared` (from `prepare-job`, or {:ended reason} for a job ended
  unjudged) on the live run, on the round's or the turn's thread: what the
  worker uncovered (`emit-uncovered!`), the deferred records, then the
  events `outcome-events-fn` makes of the live world (a job's
  :item/work-done or :item/work-ended, an act's :person/acted-on), the
  relations a verdict shifts (`update-work-relations!`), and the
  post-commit observers (`flush-observers!`). Last, for a timed job (not
  an act), the scenario's :after-job hooks, each (fn [world job work
  prepared]) on the world after those events, may add events of their own
  (works record progress on a work order this way). Returns the outcome's
  events as emitted."
  [run job work {:keys [uncovered records verdict] :as prepared} outcome-events-fn]
  (when uncovered (emit-uncovered! run uncovered))
  (doseq [record! records] (record!))
  (let [before (count @(:events run))
        _ (run/emit! run (outcome-events-fn @(:world run)))
        emitted (subvec @(:events run) before)]
    (when verdict
      (update-work-relations! run @(:world run) job verdict))
    ;; an act is its actor's; a timed job ending is the round's own change
    (flush-observers! run (if (:act? job) (:actor job) :round))
    (when-not (:act? job)
      (doseq [hook (get-in run [:scenario :after-job])]
        (run/emit! run (hook @(:world run) job work prepared))))
    emitted))

(defn adjudicate
  "Ask the scenario's adjudicator for `task` about `args`, on `world`:
  {:verdict v}, or {:failure reason}. The request also gets the run's
  events, for adjudicators that read history. A request that already holds a
  :result needs no call. It's on :judge-model (or :model), unless its
  adjudicator is a character writer (:writer? true, e.g. hiring's appearance
  and polish), which is on the run's :model so that writing people doesn't
  inherit a judge's model. `call-opts` add to the call, e.g. :before-call
  (see `ask-structured!`)."
  [run task world actor args call-opts]
  (let [spec (get-in run [:scenario :adjudicators task])
        {:keys [messages tools ctx result check] :as request} ((:request spec) world actor args (run/events run))]
    (if (contains? request :result)
      {:verdict result}
      (ask-structured! run (str "adjudicator/" (subs (str task) 1))
                       (merge {:messages messages :tools tools
                               :ctx (assoc ctx :role :adjudicator :task task)}
                              (select-keys request [:lookups :max-lookups])
                              (when (:writer? spec) {:model (get-in run [:opts :model])})
                              call-opts)
                       (or check (:check spec))))))

(defn ask-steward
  "Ask the nightly steward what to do with the `candidates` (idle
  leftovers), `sleepers` and other `hindered` people at `place`:
  {:verdict v}, with checked recovery under :physical and the sleepers'
  inner-state changes under :inner when the scenario has inner state, or
  {:failure reason}."
  [run world place candidates sleepers hindered]
  (let [config (get-in run [:scenario :inner])
        request (assoc (item-steward/steward-request world place candidates sleepers config hindered)
                       :label "steward" :ctx {:role :steward :world world :place place
                                              :candidates candidates :sleepers sleepers :hindered hindered})]
    (ask-structured! run "steward" request #(item-steward/stewardship % world place candidates sleepers config hindered))))

(defn ask-place-review
  "Ask the place reviewer about `place`, due for the `reasons` (events):
  {:verdict v} (see place-review/checked) or {:failure reason}. Recorded in
  llm.edn as agent \"place-review\"."
  [run world place reasons]
  (ask-structured! run "place-review"
                   (assoc (place-review/request world place reasons)
                          :label "place review" :ctx {:role :place-review :world world :place place})
                   #(place-review/review-check world place %)))

(defn ask-tidy
  "Ask the tidy judge about the `dirty` containers at `place` (see
  manor.judging.tidy), on the snapshot `world`: {:verdict v} or
  {:failure reason}, with the call's records deferred under :records, to
  be run in place order before its event. Recorded in llm.edn as agent
  \"tidy\"."
  [run world place dirty]
  (ask-structured! run "tidy"
                   (assoc (tidy/request world (run/events run) place dirty)
                          :label "tidy judge" :defer-records? true
                          :ctx {:role :tidy :world world :place place :dirty dirty})
                   #(tidy/tidy-check world place dirty %)))

(defn ask-weather-summary
  "Ask for the recent weather from the `digest` (manor.weather/digest):
  {:verdict {:text}} or {:failure reason}. On the judge model; recorded in
  llm.edn as agent \"weather\"."
  [run world digest]
  (ask-structured! run "weather"
                   (assoc (weather/summary-request world digest)
                          :label "weather summary" :ctx {:role :weather-summary :world world :digest digest})
                   weather/summary-check))
