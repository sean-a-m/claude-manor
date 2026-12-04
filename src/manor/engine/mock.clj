(ns manor.engine.mock
  "The free mock model and decider a :mock run uses: the scenario's
  character policy, with every judge, writer and decision answered by its
  own mock, so character policies need not know about those calls."
  (:require [manor.core.conversation :as conversation]
            [manor.io.llm :as llm]
            [manor.judging.find-person :as find-person]
            [manor.judging.knowledge :as knowledge-judge]
            [manor.judging.made-review :as made-review]
            [manor.judging.place-review :as place-review]
            [manor.judging.relations :as relations-judge]
            [manor.judging.scene :as item-judge]
            [manor.judging.steward :as item-steward]
            [manor.judging.tidy :as tidy]
            [manor.weather :as weather]))

(defn- conversation-mock
  "`policy`, with speaking turns (ctx :conversation) sent to the scenario's
  :mock-conversation, or else manor.core.conversation/mock-default, and
  answers to an :ask action (ctx :asked) to its :mock-asked, or else the
  answer the asking gives as its :mock."
  [scenario policy]
  (let [converse (:mock-conversation scenario (constantly nil))
        asked (:mock-asked scenario (constantly nil))]
    (fn [ctx]
      (cond (:asked ctx) (or (asked ctx) (let [m (:mock (:asked ctx))] (if (fn? m) (m ctx) m)))
            (:conversation ctx) (or (converse ctx) (conversation/mock-default ctx))
            :else (policy ctx)))))

(defn mock-llm
  "The scenario policy handles characters. Work uses :mock-judge (or the
  default); internal adjudication queries use their registered :mock, never
  a live provider; speaking turns in a conversation use :mock-conversation,
  falling back to manor.core.conversation/mock-default; answers to an :ask
  action use :mock-asked, falling back to the asking's own :mock; the tidy
  judge uses :mock-tidy (or manor.judging.tidy/mock-tidy); the recent
  weather gets manor.weather/mock-summary's fixed placeholder. Character
  policies need not know about these calls."
  [scenario]
  (let [policy (conversation-mock scenario (or (:mock-policy scenario) (constantly nil)))
        judge (or (:mock-judge scenario) item-judge/mock-judge)]
    (llm/mock (fn [ctx]
                (case (:role ctx)
                  :judge (judge ctx)
                  :made-review (made-review/mock-review ctx)
                  :steward ((or (:mock-steward scenario) item-steward/mock-steward) ctx)
                  :tidy ((or (:mock-tidy scenario) tidy/mock-tidy) ctx)
                  :place-review ((or (:mock-place-review scenario) place-review/mock-review) ctx)
                  :weather-summary (weather/mock-summary ctx)
                  :adjudicator (if-let [mock (get-in scenario [:adjudicators (:task ctx) :mock])]
                                 (mock ctx)
                                 (throw (ex-info "adjudicator needs a mock responder" {:task (:task ctx)})))
                  (policy ctx))))))

(defn mock-decide-policy
  "The mock decider's policy: neutral answers (2.0) as the base for
  relations decisions, find-person's mock (a name in `who` is found) and
  the knowledge judge's (nothing disclosed),
  with the scenario's :mock-decide overriding any answered questions."
  [scenario]
  (let [custom (:mock-decide scenario)]
    (fn [request]
      (let [base (case (get-in request [:ctx :kind])
                   :relations (relations-judge/mock-answers request)
                   :find-person (find-person/mock-answers request)
                   :knowledge (knowledge-judge/mock-answers request)
                   nil)
            over (when custom (custom request))]
        (if base (merge base over) over)))))
