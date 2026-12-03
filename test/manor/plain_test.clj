(ns manor.plain-test
  "The plain interface (manor.engine.plain): the driver, the interpreter's
  calls and context, the options, and a mock day on :plain."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.engine.plain :as plain]
            [malli.core :as m]
            [manor.format :as fmt]
            [manor.io.llm :as llm]
            [manor.core.worldfile :as worldfile]
            [manor.io.store :as store]
            [manor.engine.turn :as turn]
            [manor.core.goals :as goals]
            [manor.core.spawn :as spawn]
            [manor.engine.prompt :as prompt]
            [manor.prompts :as prompts]
            [manor.ruleset.rules :as rules]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def earl "lord-claudeworth")

(defn- tool-calls
  "A model response calling each [tool args] of `calls`, with `text`."
  [step calls text]
  (let [calls (map-indexed (fn [i [tool args]] {:id (str "c" step "-" i) :name tool :arguments (fmt/->json args)})
                           calls)]
    {:message (cond-> {:role "assistant" :content text}
                (seq calls) (assoc :tool_calls (mapv (fn [{:keys [id name arguments]}]
                                                       {:id id :type "function" :function {:name name :arguments arguments}})
                                                     calls)))
     :content text
     :tool-calls (vec calls)
     :usage {:prompt-tokens 10 :completion-tokens 5 :cost 0.001}}))

(defn- scripted
  "A model for a household run with the earl on :plain. The earl's own
  requests (no tools) answer with `say` (fn [step] text); the interpreter's
  for him follow `interpret` (fn [step] [[tool args] ...] or {:calls :text}),
  its step counting its calls this turn. Everyone else, and the GM, passes
  or is done. Every request goes into `seen`."
  [seen say interpret]
  (reify llm/LLM
    (complete [_ {:keys [ctx tools] :as request}]
      (swap! seen conj (assoc (dissoc request :ctx)
                              :agent (:agent-id ctx) :interpreter? (:interpreter? ctx) :step (:step ctx)))
      (cond
        (= :gm (:role ctx)) (tool-calls 0 [["done" {}]] nil)
        (not= earl (:agent-id ctx)) (tool-calls 0 [["pass" {}]] nil)
        (empty? tools) (let [text (say (:step ctx))] (assoc (tool-calls 0 [] text) :finish-reason "stop"))
        :else (let [r (interpret (:step ctx))
                    {:keys [calls text]} (if (map? r) r {:calls r})]
                (tool-calls (:step ctx) calls text))))))

(defn- household [llm-impl & [opts]]
  (let [run (e/start-run :household (merge {:llm-impl llm-impl :offline? true :test? true :gm :off
                                            :run-id (str (gensym "plain-"))}
                                           opts))]
    @(e/update-agent! run earl {:interface :plain})
    run))

(defn- round! [run]
  (e/step! run)
  (is (= :idle (e/wait-idle run 60000)))
  run)

(defn- earl-calls [seen] (filterv #(and (= earl (:agent %)) (not (:interpreter? %))) @seen))
(defn- interpreter-calls [seen] (filterv :interpreter? @seen))
(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))
(defn- forfeited? [run] (some #(= earl (:actor %)) (of-type run :action/forfeited)))

(defn- feedback-after
  "What the earl was told after his `n`th message of the round (from the llm log)."
  [run n]
  (:content (first (:replies (nth (filter #(= earl (:agent %)) (store/read-llm (:dir run))) n)))))

(defn- told
  "`path` (a plain-interface template) as the earl is told it."
  ([run path] (told run path {}))
  ([run path params] (prompts/render (e/world run) path params)))

(deftest only-the-first-action-is-done
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I go down to breakfast and wish them good morning.")
                                          (fn [step]
                                            (if (zero? step)
                                              [["walk" {:to "dining-room"}]
                                               ["say" {:text "Good morning."}]
                                               ["pass" {}]]
                                              [["pass" {}]])))))]
    (testing "one action per message: the first call is made, the rest are not"
      (is (= "dining-room" (:location (w/agent (e/world run) earl))))
      (is (not-any? #(= earl (:actor %)) (of-type run :agent/said)))
      (is (not (forfeited? run)) "the next message's action ends the turn"))
    (testing "the calls not made are told so, and the interpreter isn't asked again for that message"
      (let [[_ second-call] (interpreter-calls seen)
            replies (filter #(= "tool" (:role %)) (:messages second-call))]
        (is (= 3 (count replies)))
        (is (every? #(str/starts-with? (:content %) "not done:") (rest replies))))
      (is (= 2 (count (earl-calls seen))))
      (is (= 2 (count (interpreter-calls seen)))))
    (testing "the character's request has no tools"
      (is (empty? (:tools (first (earl-calls seen))))))
    (testing "the feedback: the one action with its arguments and reply, that the rest was not done, and what next"
      (let [fb (feedback-after run 0)]
        (is (str/includes? fb "`walk {\"to\":\"dining-room\"}`"))
        (is (not (str/includes? fb "`say")))
        (is (str/includes? fb (told run "plain/rest-not-done.md")))
        (is (str/ends-with? fb (told run "plain/what-next.md")))))
    (e/stop-run run)))

(deftest text-beside-a-call-is-not-shown
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I wait.")
                                          (constantly {:calls [["pass" {}]] :text "He waits by the window, lost in thought."}))))]
    (testing "the feedback is the action and its reply only; a finished turn isn't asked what next"
      (is (= (told run "plain/feedback-action.md" {:action "`pass {}`: done"}) (feedback-after run 0))))
    (e/stop-run run)))

(deftest stops-at-a-rejection
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I go to the moon and say hello.")
                                          (fn [step]
                                            (if (zero? step)
                                              [["walk" {:to "the-moon"}] ["say" {:text "Hello."}]]
                                              [["pass" {}]])))))]
    (testing "the rejection goes back to the character, and the later call isn't made"
      (let [fb (feedback-after run 0)]
        (is (str/includes? fb "`walk {\"to\":\"the-moon\"}`: rejected:"))
        (is (str/includes? fb (told run "plain/rest-not-done.md"))))
      (is (not-any? #(= earl (:actor %)) (of-type run :agent/said))))
    (testing "the interpreter isn't called again for that message; the character answers"
      (is (= 2 (count (earl-calls seen))))
      (is (= 2 (count (interpreter-calls seen))))
      (is (not (forfeited? run))))
    (e/stop-run run)))

(deftest errors-stay-inside-the-interpreter
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I wait.")
                                          (fn [step] (if (zero? step) [["fly" {}]] [["pass" {}]])))))]
    (is (= 1 (count (earl-calls seen))) "the character is asked once")
    (is (= 2 (count (interpreter-calls seen))) "the interpreter is asked again only after its own mistake")
    (is (= "error: there is no tool called fly"
           (:content (last (:messages (second (interpreter-calls seen))))))
        "it got the error")
    (let [fb (feedback-after run 0)]
      (is (not (str/includes? fb "error")))
      (is (str/includes? fb "`pass {}`: done")))
    (is (not (forfeited? run)))
    (e/stop-run run)))

(deftest the-interpreter-may-answer-back
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I speak to her.")
                                          (constantly {:calls [] :text "Whom do you mean?"}))
                               {:max-steps 6}))]
    (testing "its text goes back when it makes no call, then what next; a turn with no turn-ending action is forfeited"
      (is (= (str (told run "plain/feedback-note.md" {:text "Whom do you mean?"}) "\n\n" (told run "plain/what-next.md"))
             (feedback-after run 0)))
      (is (= 3 (count (earl-calls seen))))
      (is (= 3 (count (interpreter-calls seen))))
      (is (forfeited? run)))
    (e/stop-run run)))

(deftest one-interpreter-call-after-an-action
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I make a note.")
                                          (constantly [["note" {:text "A note."}]]))
                               {:max-steps 8}))
        plain-world (prompts/for-audience (e/world run) :plain)]
    (testing "a successful action isn't followed by another interpreter call, and :max-steps counts every call"
      (is (= 4 (count (earl-calls seen))))
      (is (= 4 (count (interpreter-calls seen))))
      (is (= 4 (count (filter #(= earl (:actor %)) (of-type run :agent/noted)))))
      (is (forfeited? run)))
    (testing "the feedback asks what next, unless a reminder does: the early one, then the last"
      (is (str/ends-with? (feedback-after run 0) (told run "plain/what-next.md")))
      (is (str/ends-with? (feedback-after run 1) (turn/turn-reminder plain-world 2 8 ["pass"])))
      (is (not (str/includes? (feedback-after run 1) (told run "plain/what-next.md"))))
      (is (str/ends-with? (feedback-after run 2) (turn/turn-reminder plain-world 7 8 ["pass"]))))
    (e/stop-run run)))

(deftest own-mistakes-are-capped
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I fly.") (constantly [["fly" {}]]))))]
    (testing "at most max-attempts interpreter calls for a message, then the character is told nothing was done"
      (is (= (* plain/max-attempts (count (earl-calls seen))) (count (interpreter-calls seen))))
      (is (str/starts-with? (feedback-after run 0) (told run "plain/nothing-done.md")))
      (is (forfeited? run)))
    (e/stop-run run)))

(deftest a-query-refused-by-the-world-goes-back
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I look for Hale.")
                                          (fn [step]
                                            (if (zero? step)
                                              [["find-person" {:who "Hale"}]]
                                              [["pass" {}]])))
                               {:max-queries 0}))]
    (testing "the refusal is shown to the character"
      (is (str/includes? (feedback-after run 0) "`find-person {\"who\":\"Hale\"}`: error: query limit reached")))
    (testing "the interpreter isn't asked again for that message"
      (is (= 2 (count (earl-calls seen))))
      (is (= 2 (count (interpreter-calls seen)))))
    (testing "an unknown tool or bad arguments stay with the interpreter: they are its own mistakes"
      (let [seen (atom [])
            run (round! (household (scripted seen (constantly "I walk.")
                                              (fn [step] (if (zero? step) [["walk" {}]] [["pass" {}]])))))]
        (is (= 1 (count (earl-calls seen))))
        (is (not (str/includes? (feedback-after run 0) "walk")))
        (e/stop-run run)))
    (e/stop-run run)))

(deftest the-interpreter-context
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I wait.") (constantly [["pass" {}]]))))
        [system user] (:messages (first (interpreter-calls seen)))]
    (testing "its system message is nothing of the agent's"
      (is (not (str/includes? (:content system) "Lord Claudeworth"))))
    (testing "its user message: the agent's view, then their words"
      (let [c (:content user)
            at #(str/index-of c %)]
        (is (< (at "\"id\":\"lord-claudeworth\"") (at "I wait.")))))
    (testing "its tools are the agent's"
      (is (some #{"walk"} (map #(get-in % [:function :name]) (:tools (first (interpreter-calls seen)))))))
    (testing "its calls are logged as the interpreter's, with the agent they were for, and counted"
      (let [logged (filter #(= "interpreter" (:agent %)) (store/read-llm (:dir run)))]
        (is (= 1 (count logged)))
        (is (= earl (:for (first logged)))))
      (is (= 1 (get-in (e/world run) [:usage "interpreter" :calls])))
      (is (pos? (get-in (e/world run) [:usage "interpreter" :cost]))))
    (testing "replay reproduces the world"
      (is (= (e/world run) (w/replay (store/read-events (:dir run))))))
    (e/stop-run run)))

(deftest the-interpreter-view-has-no-inner-state-or-feelings
  (let [seen (atom [])
        run (household (scripted seen (constantly "I wait.") (constantly [["pass" {}]])))
        world (e/world run)
        lady "lady-claudeworth"]
    @(e/update-agent! run lady {:location (:location (w/agent world earl))})
    (e/emit! run [{:type :person/inner-changed :visible-to :gm
                   :data {:person earl :source {:job "job-x"} :changes [{:key :mind :from nil :to "the unpaid bills"}]}}
                  {:type :person/relations-changed :visible-to :gm
                   :data {:person earl :source {:start true}
                          :updates {lady {:scores {:warmth 7.0}
                                          :bands {:warmth :very-high}
                                          :deltas {:warmth 7.0}}}}}])
    (let [world (e/world run)
          scenario (:scenario run)
          agent-view (prompt/agent-view scenario world earl)
          agent-user (:content (second (prompt/agent-messages scenario world (e/events run) earl {})))
          belief-note (prompts/render world "relations/warmth/very-high.md"
                                      {:name (:name (w/agent world lady)) :id lady})
          view (plain/interpreter-view scenario world earl)]
      (testing "the agent's view has inner state, and their prompt carries their view of others"
        (is (contains? (:you agent-view) :inner))
        (is (not (contains? (:you agent-view) :feelings-toward)))
        (is (str/includes? agent-user "### Your view of others"))
        (is (str/includes? agent-user belief-note)))
      (testing "the interpreter's view has no inner state, and the rest is the agent's view"
        (is (not (contains? (:you view) :inner)))
        (is (= (update agent-view :you dissoc :inner) view))))
    (round! run)
    (testing "and the interpreter's prompt carries neither inner state nor any relational belief note"
      (let [c (:content (second (:messages (first (interpreter-calls seen)))))
            belief-note (prompts/render (e/world run) "relations/warmth/very-high.md"
                                        {:name (:name (w/agent (e/world run) lady)) :id lady})]
        (is (not (str/includes? c "the unpaid bills")))
        (is (not (str/includes? c "Your view of others")))
        (is (not (str/includes? c belief-note)))))
    (e/stop-run run)))

(deftest choosing-the-interface-and-the-interpreter
  (testing "an agent's own :interface over the run's; the GM and human seats stay on :tools"
    (is (= :tools (plain/interface {} {:role :earl})))
    (is (= :plain (plain/interface {:interface :plain} {:role :earl})))
    (is (= :tools (plain/interface {:interface :plain} {:role :earl :interface :tools})))
    (is (= :plain (plain/interface {} {:role :earl :interface :plain})))
    (is (= :tools (plain/interface {:interface :plain} {:role :gm})))
    (is (= :tools (plain/interface {:interface :plain} {:role :earl :controller :human}))))
  (testing "a world-file agent's :interface is checked and kept on the agent"
    (is (m/validate worldfile/Agent {:name "Ada" :role :maid :interface :plain}))
    (is (not (m/validate worldfile/Agent {:name "Ada" :role :maid :interface :speech})))
    (is (= :plain (get-in (first (spawn/spawn-events {} (w/new-world) {:name "Ada" :role :maid :interface :plain}))
                          [:data :agent :interface]))))
  (testing ":interpreter is an id or a map of call settings, the run's :model without it"
    (is (= "run/model" (:model (plain/interpreter-settings {:model "run/model"}))))
    (is (= "fast/tools" (:model (plain/interpreter-settings {:model "run/model" :interpreter "fast/tools"}))))
    (is (= {:model "run/model" :reasoning {:effort "high"}}
           (select-keys (plain/interpreter-settings {:model "run/model" :reasoning {:effort "low"}
                                                    :interpreter {:reasoning {:effort "high"}}})
                        [:model :reasoning]))))
  (testing "load-run and branch-run take both as options"
    (let [run (e/start-run :household {:llm :mock :offline? true :test? true :gm :off :run-id (str (gensym "plain-load-"))})]
      (e/auto! run 1)
      (e/wait-idle run 60000)
      (e/stop-run run)
      (let [loaded (e/load-run (:id run) {:test? true :interface :plain :interpreter "x/y"})]
        (is (= [:plain "x/y"] ((juxt :interface :interpreter) (:opts loaded))))
        (e/stop-run loaded)))))

(deftest a-mock-day-on-plain
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :interface :plain
                                     :run-id (str (gensym "plain-day-"))})]
    (e/auto! run 8)
    (is (= :idle (e/wait-idle run 120000)))
    (is (empty? (of-type run :action/forfeited)) "the scripted day plays as on :tools")
    (is (empty? (of-type run :run/pause-requested)))
    (is (pos? (get-in (e/world run) [:usage "interpreter" :calls])))
    (is (empty? (filter #(and (= "gm" (:agent %)) (empty? (:tools %))) (store/read-llm (:dir run))))
        "the GM stays on tools")
    (is (= (e/world run) (w/replay (store/read-events (:dir run)))))
    (e/stop-run run)))

(defn- rendered
  "`path` as `audience` reads it, for the earl's world in `run`."
  [run audience path params]
  (prompts/render (prompts/for-audience (e/world run) audience) path params))

(deftest chain-mode-has-its-own-templates
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I wait.") (constantly [["pass" {}]]))
                               {:plain-calls :chain}))
        [system user] (:messages (first (earl-calls seen)))
        [i-system] (:messages (first (interpreter-calls seen)))]
    (testing "the character reads the chain preamble and closing"
      (is (str/starts-with? (:content system) (prompts/render (prompts/for-audience (e/world run) :plain) "agent/preamble-chain.md" {})))
      (is (str/ends-with? (:content user)
                          (rendered run :plain "agent/turn-closing-chain.md"
                                    {:journal-entry ""
                                     :goals-review (str (rendered run :plain "agent/goals-review.md" {:goals-max goals/limit}) "\n\n")}))))
    (testing "the interpreter reads the chain's several-things"
      (is (str/includes? (:content i-system) (rendered run :interpreter "interpreter/several-things-chain.md" {})))
      (is (not (str/includes? (:content i-system) (rendered run :interpreter "interpreter/several-things.md" {})))))
    (e/stop-run run)))

(deftest a-plain-agent-reads-the-plain-templates
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I wait.") (constantly [["pass" {}]]))))
        [system user] (:messages (first (earl-calls seen)))
        [i-system i-user] (:messages (first (interpreter-calls seen)))
        goals-review (rendered run :plain "agent/goals-review.md" {:goals-max goals/limit})]
    (testing "the character's preamble and closing are the :plain variants"
      (is (= "plain/agent/preamble.md" (first (prompts/template-for (prompts/for-audience {} :plain) "agent/preamble.md"))))
      (is (str/starts-with? (:content system) (rendered run :plain "agent/preamble.md" {})))
      (is (not (str/starts-with? (:content system) (rendered run :tools "agent/preamble.md" {}))))
      (is (str/ends-with? (:content user)
                          (rendered run :plain "agent/turn-closing.md"
                                    {:journal-entry "" :goals-review (str goals-review "\n\n")}))
          "a goals review is due on the first turn, and it is the plain request"))
    (testing "the interpreter's system message is its own preamble, its guide, then the rules"
      (is (str/starts-with? (:content i-system) (rendered run :interpreter "agent/preamble.md" {})))
      (is (= (str (rendered run :interpreter "agent/preamble.md" {}) "\n\n"
                  (rendered run :interpreter "interpreter/guide.md" {}) "\n\n"
                  (rendered run :interpreter "interpreter/several-things.md" {}) "\n\n"
                  (rules/rules (prompts/for-audience (e/world run) :interpreter)))
             (:content i-system))))
    (testing "the interpreter has the current goals to copy when a review is due"
      (is (str/includes? (:content i-user)
                         (rendered run :interpreter "interpreter/goals.md" {:name "Lord Claudeworth" :goals "(none yet)"}))))
    (testing "an agent on :tools still reads the present templates"
      (let [other (first (filter #(and (not= earl (:agent %)) (seq (:tools %)) (not= "gm" (:agent %))) @seen))]
        (is (str/starts-with? (get-in other [:messages 0 :content]) (rendered run :tools "agent/preamble.md" {})))
        (is (str/ends-with? (get-in other [:messages 1 :content])
                            (rendered run :tools "agent/turn-closing.md"
                                      {:journal-entry ""
                                       :goals-review (str (rendered run :tools "agent/goals-review.md" {:goals-max goals/limit})
                                                          "\n\n")})))))
    (e/stop-run run)))

(deftest a-journal-entry-on-plain
  (let [seen (atom [])
        ;; the household starts at 08:00 with half-hour rounds: an entry falls due in round 2
        run (household (scripted seen (fn [step] (if (zero? step) "A quiet morning." "I wait."))
                                 (fn [step] (if (zero? step)
                                              [["journal" {:lines ["A quiet morning."]}]]
                                              [["pass" {}]])))
                       {:journal-at ["08:30"] :goals-every 0})
        _ (round! run)
        _ (reset! seen [])
        _ (round! run)
        user (:content (second (:messages (first (earl-calls seen)))))
        i-user (:content (second (:messages (first (interpreter-calls seen)))))]
    (testing "the character is asked for the entry with the plain request"
      (is (str/includes? user (rendered run :plain "agent/journal-entry.md"
                                        {:lines-max 2 :since "Saturday 15 October at 08:00"})))
      (is (not (str/includes? user (rendered run :tools "agent/journal-entry.md"
                                             {:lines-max 2 :since "Saturday 15 October at 08:00"})))))
    (testing "the interpreter is told an entry is due, and the entry is a message of its own"
      (is (str/includes? i-user (rendered run :interpreter "interpreter/journal.md" {:name "Lord Claudeworth"})))
      (is (= [{:round 2 :lines ["A quiet morning."]}] (get-in (e/world run) [:agents earl :journal]))))
    (testing "after it the character is asked what they do, and their next message is their action"
      (is (str/ends-with? (feedback-after run 2) (told run "plain/what-next.md")))
      (is (= 2 (count (earl-calls seen))))
      (is (not (forfeited? run))))
    (e/stop-run run)))

;; ---------------------------------------------------------------------------
;; :plain-calls :chain (experimental): the calls of one response in order

(deftest a-chain-carries-out-the-calls-in-order
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I go down to the dining room and wish them good morning, then wait.")
                                          (fn [step]
                                            (if (zero? step)
                                              [["walk" {:to "dining-room"}]
                                               ["say" {:text "Good morning."}]
                                               ["pass" {}]]
                                              [["pass" {}]])))
                               {:plain-calls :chain}))]
    (testing "every call is made, each on the world the earlier ones left: he speaks in the dining room"
      (is (= "dining-room" (:location (w/agent (e/world run) earl))))
      (is (= ["dining-room"] (map #(get-in % [:data :at]) (filter #(= earl (:actor %)) (of-type run :agent/said))))))
    (testing "the turn-ending pass ends the turn: one message, one interpreter call"
      (is (= 1 (count (earl-calls seen))))
      (is (= 1 (count (interpreter-calls seen))))
      (is (not (forfeited? run))))
    (testing "the feedback lists each action with its outcome"
      (let [fb (feedback-after run 0)]
        (is (str/starts-with? fb (str/trim (first (str/split (told run "plain/feedback-chain.md" {:actions ""}) #"\n")))))
        (is (str/includes? fb "`walk {\"to\":\"dining-room\"}`"))
        (is (str/includes? fb "`say {\"text\":\"Good morning.\"}`: "))
        (is (str/includes? fb "`pass {}`: done"))
        (is (not (str/includes? fb (told run "plain/chain-rest-not-done.md"))))))
    (e/stop-run run)))

(deftest a-chain-stops-at-a-refusal-or-a-turn-ending-action
  (testing "a refusal stops it; the rest are not done, and the character answers"
    (let [seen (atom [])
          run (round! (household (scripted seen (constantly "I go to the moon and say hello.")
                                            (fn [step]
                                              (if (zero? step)
                                                [["walk" {:to "the-moon"}] ["say" {:text "Hello."}]]
                                                [["pass" {}]])))
                                 {:plain-calls :chain}))
          fb (feedback-after run 0)
          replies (filter #(= "tool" (:role %)) (:messages (second (interpreter-calls seen))))]
      (is (not-any? #(= earl (:actor %)) (of-type run :agent/said)))
      (is (str/includes? fb "`walk {\"to\":\"the-moon\"}`: rejected:"))
      (is (str/includes? fb (told run "plain/chain-rest-not-done.md")))
      (is (str/starts-with? (:content (second replies)) "not done:"))
      (is (= 2 (count (earl-calls seen))))
      (is (= 2 (count (interpreter-calls seen))) "not called again after the results")
      (e/stop-run run)))
  (testing "nothing after an accepted turn-ending action is done"
    (let [seen (atom [])
          run (round! (household (scripted seen (constantly "I wait, then go to the dining room.")
                                            (constantly [["pass" {}] ["walk" {:to "dining-room"}]]))
                                 {:plain-calls :chain}))]
      (is (not= "dining-room" (:location (w/agent (e/world run) earl))))
      (is (str/includes? (feedback-after run 0) (told run "plain/chain-rest-not-done.md")))
      (is (= 1 (count (interpreter-calls seen))))
      (e/stop-run run)))
  (testing "a first call that is its own mistake is corrected as in :first; a later one stops the chain"
    (let [seen (atom [])
          run (round! (household (scripted seen (constantly "I go to the dining room and wait.")
                                            (fn [step] (case step
                                                         0 [["fly" {}]]
                                                         1 [["walk" {:to "dining-room"}] ["fly" {}] ["pass" {}]]
                                                         [["pass" {}]])))
                                 {:plain-calls :chain}))
          fb (feedback-after run 0)]
      (is (= "dining-room" (:location (w/agent (e/world run) earl))))
      (is (not (str/includes? fb "fly")) "its mistake isn't shown")
      (is (str/includes? fb (told run "plain/chain-rest-not-done.md")))
      (is (= 2 (count (earl-calls seen))))
      (is (= 3 (count (interpreter-calls seen))))
      (is (not (forfeited? run)))
      (e/stop-run run))))

(deftest the-default-is-the-first-call-only
  (is (= :first (plain/calls-mode {})))
  (is (= :first (plain/calls-mode (e/defaults))))
  (is (= :chain (plain/calls-mode {:plain-calls :chain}))))

(deftest calls-not-done-keep-no-arguments
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I go down to breakfast and wish them good morning.")
                                          (fn [step]
                                            (if (zero? step)
                                              [["walk" {:to "dining-room"}] ["say" {:text "Good morning."}]]
                                              [["pass" {}]])))))]
    (testing "the session keeps a call that wasn't done without the arguments the interpreter wrote for it"
      (let [[_ second-call] (interpreter-calls seen)
            calls (mapcat :tool_calls (filter #(= "assistant" (:role %)) (:messages second-call)))]
        (is (= ["walk" "say"] (mapv #(get-in % [:function :name]) calls)))
        (is (str/includes? (get-in (first calls) [:function :arguments]) "dining-room"))
        (is (= "{}" (get-in (second calls) [:function :arguments])))))
    (testing "the llm log keeps the response as the interpreter gave it"
      (let [logged (first (filter #(= plain/interpreter (:agent %)) (store/read-llm (:dir run))))]
        (is (str/includes? (get-in logged [:response :tool_calls 1 :function :arguments]) "Good morning."))))
    (e/stop-run run)))
