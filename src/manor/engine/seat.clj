(ns manor.engine.seat
  "One seat's turn: the actions it has, then the model's calls, or a human's
  input through manor.engine/act!. A turn without a turn-ending action is
  forfeited."
  (:require [manor.actions :as a]
            [manor.engine.ask :as ask]
            [manor.engine.run :as run]
            [manor.engine.models :as models]
            [manor.engine.plain :as plain]
            [manor.engine.talk :as talk]
            [manor.engine.turn :as turn]
            [manor.core.goals :as goals]
            [manor.core.journal :as journal]
            [manor.core.occupation :as occupation]
            [manor.core.positions :as positions]
            [manor.engine.prompt :as prompt]
            [manor.knowledge :as knowledge]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(defn turn-actions
  "The actions `agent-id` has on this turn, offered by what they know of
  the world (manor.knowledge/world-for). A conversation isn't offered
  in a simultaneous group, where the others are in their own turns, nor
  is anything else they'd answer within this turn (:ask)."
  [run world agent-id {:keys [role simultaneous?]}]
  (cond->> (a/available (a/for-role (:actions run) role (positions/capabilities world agent-id))
                        (knowledge/world-for world agent-id) agent-id)
    simultaneous? (remove #(#{:converse :ask} (a/kind %)))))

(defn- goals-opts
  "Whether `agent-id` can set goals this turn (`actions` has `set-goals`),
  and if so whether it's time to ask them to review them."
  [opts snapshot agent-id actions]
  (let [offered? (boolean (some #(= :set-goals (:name %)) actions))]
    {:goals? offered?
     :goals-due? (and offered? (goals/due? snapshot agent-id (:goals-every opts)))}))

(defn- journal-opts
  "Whether to ask `agent-id` for a journal entry this turn: they have
  `journal` (`actions`) and an entry is due."
  [opts snapshot agent-id actions]
  {:journal-due? (boolean (and (some #(= :journal (:name %)) actions)
                               (journal/due? snapshot agent-id (:journal-at opts))))})

(defn- activate-llm
  "A model seat's turn: its calls with tools (turn/run-calls), or on the
  plain interface its text, made into calls by the interpreter
  (manor.engine.plain/run-turn)."
  [run snapshot agent-id {:keys [role reasons calendar-due max-finals commit] :as turn}]
  (let [{:keys [scenario opts]} run
        gm? (= role :gm)
        actions (turn-actions run snapshot agent-id turn)
        agent (w/agent snapshot agent-id)
        plain? (= :plain (plain/interface opts agent))
        ;; the world prompts are rendered from: as they know it, for their audience
        for-agent #(-> (knowledge/world-for % agent-id)
                       (prompts/for-audience (if plain? :plain :tools))
                       (prompt/with-calls-mode (when plain? (plain/calls-mode opts))))
        max-steps (if gm? (+ 2 (:gm-max-actions opts)) (:max-steps opts))
        goals (goals-opts opts snapshot agent-id actions)
        journal (journal-opts opts snapshot agent-id actions)
        call-opts {:commit commit :max-finals max-finals :max-queries (:max-queries opts)
                   :converse (fn [action args] (talk/run-conversation! run agent-id action args))
                   :ask (fn [action args] (ask/run-ask! run agent-id action args))
                   :react (fn [action args result before] (ask/run-reactions! run agent-id action args result before))}
        ;; the GM's turn has no forfeit, so only participants are reminded
        remind (fn [st calls-made next-actions]
                 (when (and (not gm?) (empty? (:finals st)))
                   (let [world (for-agent @(:world run))]
                     (turn/turn-reminder world calls-made max-steps
                                         (map (comp name :name) (filter a/ends-turn? next-actions))
                                         (when-let [f (:early-reminder scenario)] (f world agent-id))))))
        messages (if gm?
                   (prompt/gm-messages scenario snapshot @(:events run) reasons (assoc opts :calendar-due calendar-due))
                   (prompt/agent-messages scenario (for-agent snapshot) @(:events run) agent-id
                                          (merge opts goals journal)))]
    (if plain?
      (plain/run-turn run agent-id
                      {:settings (models/call-settings opts agent)
                       :messages messages
                       :actions-fn #(turn-actions run @(:world run) agent-id turn)
                       :max-steps max-steps
                       :call-opts call-opts
                       :remind remind
                       :goals-due? (:goals-due? goals)
                       :journal-due? (:journal-due? journal)
                       :ctx {:role role}})
      (turn/run-calls run agent-id
                      {:settings (models/call-settings opts agent)
                       :messages messages
                       :actions actions
                       :refresh-actions #(turn-actions run @(:world run) agent-id turn)
                       :max-steps max-steps
                       :call-opts call-opts
                       :remind remind
                       :ctx {:role role :reasons reasons}}))))

(defn- activate-human
  "A human holds this seat: wait for `act!` input. Free and query actions
  are applied and the wait continues (a conversation runs its lines, the
  human's included, before it does); a turn-ending action finishes."
  [run agent-id {:keys [max-finals commit] :as turn}]
  (turn/human-calls run agent-id
                    #(turn-actions run @(:world run) agent-id turn)
                    {:commit commit :max-finals max-finals :max-queries (:max-queries (:opts run))
                     :converse (fn [action args] (talk/run-conversation! run agent-id action args))
                   :ask (fn [action args] (ask/run-ask! run agent-id action args))
                   :react (fn [action args result before] (ask/run-reactions! run agent-id action args result before))}
                    nil))

(defn activate
  "One agent's turn. Never throws: failures forfeit the turn and ask the
  run to pause so the operator can look."
  [run snapshot agent-id {:keys [role] :as turn}]
  (run/set-status! run update :acting conj agent-id)
  (try
    (let [controller (:controller (w/agent snapshot agent-id))
          st (if (= :human controller)
               (activate-human run agent-id turn)
               (activate-llm run snapshot agent-id turn))]
      (when (and (empty? (:finals st)) (not= role :gm))
        (run/emit! run [{:type :action/forfeited :actor agent-id :visible-to #{agent-id}
                         :data {:reason "no valid action taken"}}])
        (when (:interrupted-by (w/busy @(:world run) agent-id))
          (run/emit! run [(occupation/resume @(:world run) agent-id)])))
      (assoc st :agent-id agent-id))
    (catch Throwable t
      (run/emit! run [{:type :action/forfeited :actor agent-id :visible-to #{agent-id}
                       :data {:reason "the turn failed"}}
                      {:type :run/pause-requested :visible-to :system
                       :data {:reason (str "error during " agent-id "'s turn: " (ex-message t))}}])
      (when (:interrupted-by (w/busy @(:world run) agent-id))
        (run/emit! run [(occupation/resume @(:world run) agent-id)]))
      {:agent-id agent-id :finals []})
    (finally
      (run/set-status! run update :acting disj agent-id))))
