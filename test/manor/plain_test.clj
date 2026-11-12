(ns manor.plain-test
  "The plain interface (manor.engine.plain): the driver, the interpreter's
  calls and context, the options, and a mock day on :plain."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.engine.plain :as plain]
            [malli.core :as m]
            [manor.io.llm :as llm]
            [manor.io.worldfile :as worldfile]
            [manor.mechanics.builtins :as b]
            [manor.io.store :as store]
            [manor.engine.turn :as turn]
            [manor.mechanics.goals :as goals]
            [manor.prompt :as prompt]
            [manor.prompts :as prompts]
            [manor.ruleset.rules :as rules]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def earl "lord-claudeworth")

(defn- tool-calls
  "A model response calling each [tool args] of `calls`, with `text`."
  [step calls text]
  (let [calls (map-indexed (fn [i [tool args]] {:id (str "c" step "-" i) :name tool :arguments (prompt/->json args)})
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

(deftest several-actions-in-one-message
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I go down to breakfast and wish them good morning.")
                                          (constantly [["walk" {:to "dining-room"}]
                                                       ["say" {:text "Good morning."}]
                                                       ["pass" {}]]))))]
    (testing "the three calls are made in order, and the turn ends"
      (is (= "dining-room" (:location (w/agent (e/world run) earl))))
      (is (some #(and (= earl (:actor %)) (= "Good morning." (get-in % [:data :text]))) (of-type run :agent/said)))
      (is (not (forfeited? run))))
    (testing "one message, one interpretation: no call is wasted on a finished turn"
      (is (= 1 (count (earl-calls seen))))
      (is (= 1 (count (interpreter-calls seen)))))
    (testing "the character's request has no tools and the plain closing"
      (let [req (first (earl-calls seen))]
        (is (empty? (:tools req)))
        (is (str/includes? (:content (last (:messages req))) "say what you do"))))
    (testing "the feedback is each action with its arguments beside the engine's reply"
      (let [fb (feedback-after run 0)]
        (is (str/includes? fb "`walk {\"to\":\"dining-room\"}`"))
        (is (str/includes? fb "`say {\"text\":\"Good morning.\"}`: ok"))
        (is (str/includes? fb "`pass {}`: done"))))
    (e/stop-run run)))

(deftest stops-at-the-first-rejection
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I go to the moon and say hello.")
                                          (fn [step]
                                            (if (zero? step)
                                              [["walk" {:to "the-moon"}] ["say" {:text "Hello."}]]
                                              [["pass" {}]])))))]
    (testing "the rejection goes back to the character, and the later call isn't made"
      (let [fb (feedback-after run 0)]
        (is (str/includes? fb "`walk {\"to\":\"the-moon\"}`: rejected:"))
        (is (not (str/includes? fb "say"))))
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
    (is (= 2 (count (interpreter-calls seen))) "the interpreter corrects itself")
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
    (testing "its text goes back, and a turn with no turn-ending action is forfeited"
      (is (str/includes? (feedback-after run 0) "Whom do you mean?"))
      (is (= 3 (count (earl-calls seen))))
      (is (= 3 (count (interpreter-calls seen))))
      (is (forfeited? run)))
    (e/stop-run run)))

(deftest interpreter-calls-are-capped
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I make a note.")
                                          (constantly [["note" {:text "A note."}]]))
                               {:max-steps 7}))]
    (testing "at most max-calls-per-message for a message, and :max-steps counts every call of the turn"
      (is (= 2 (count (earl-calls seen))))
      (is (= (inc plain/max-calls-per-message) (count (interpreter-calls seen))) "4 for the first message, the 1 left for the second")
      (is (forfeited? run)))
    (testing "the last reminder, the plain one, comes when only one more message fits"
      (is (str/includes? (feedback-after run 0)
                         (turn/turn-reminder (prompts/for-audience (e/world run) :plain) 6 7 ["pass"]))))
    (e/stop-run run)))

(deftest a-query-refused-by-the-world-goes-back
  (let [seen (atom [])
        run (round! (household (scripted seen (constantly "I look for Hale, then wait.")
                                          (fn [step]
                                            (if (zero? step)
                                              [["find-person" {:who "Hale"}] ["pass" {}]]
                                              [["pass" {}]])))
                               {:max-queries 0}))]
    (testing "the refusal is shown to the character, and the later call isn't made"
      (let [fb (feedback-after run 0)]
        (is (str/includes? fb "`find-person {\"who\":\"Hale\"}`: error: query limit reached"))
        (is (not (str/includes? fb "pass")))))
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
    (testing "its system message is its preamble and the rules, nothing of the agent's"
      (is (str/starts-with? (:content system) "You are the interpreter."))
      (is (str/includes? (:content system) "## How things work"))
      (is (not (str/includes? (:content system) "Lord Claudeworth"))))
    (testing "its user message: recent events first, then the agent's view, then their words"
      (let [c (:content user)
            at #(str/index-of c %)]
        (is (< (at "## Recent events") (at "## Lord Claudeworth's view now") (at "I wait.")))
        (is (str/includes? c "\"id\":\"lord-claudeworth\""))))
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
    (is (= :plain (get-in (first (b/spawn-events {} (w/new-world) {:name "Ada" :role :maid :interface :plain}))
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
    (testing "the interpreter's system message is its own preamble, then the rules"
      (is (str/starts-with? (:content i-system) (rendered run :interpreter "agent/preamble.md" {})))
      (is (= (str (rendered run :interpreter "agent/preamble.md" {}) "\n\n"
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
        run (household (scripted seen (constantly "I write in my journal: \"A quiet morning.\" Then I wait.")
                                 (fn [step] (if (zero? step)
                                              [["journal" {:lines ["A quiet morning."]}] ["pass" {}]]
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
    (testing "the interpreter is told an entry is due, and its journal call is made"
      (is (str/includes? i-user (rendered run :interpreter "interpreter/journal.md" {:name "Lord Claudeworth"})))
      (is (= [{:round 2 :lines ["A quiet morning."]}] (get-in (e/world run) [:agents earl :journal]))))
    (e/stop-run run)))
