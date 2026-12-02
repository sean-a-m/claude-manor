(ns manor.hidden-prompt-test
  "What an agent is shown comes from the world as they know it (phase 3 of
  docs/hidden-knowledge-design.md, manor.knowledge/world-for), on
  test/fixtures/hidden.edn (manor.scenarios.hidden): every request the
  engine sends for a turn is recorded and read for the hidden things' ids
  and names."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.engine :as e]
            [manor.engine.prompt :as prompt]
            [manor.format :as fmt]
            [manor.io.llm :as llm]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(defrecord ^:private Recording [requests inner]
  llm/LLM
  (complete [_ request]
    (swap! requests conj request)
    (llm/complete inner request)))

(defn- recorded-run
  "The hidden fixture with every model call recorded in the run's
  :recorded (an atom of requests); everyone passes, no GM."
  []
  (let [requests (atom [])
        run (e/start-run :hidden {:llm :mock :offline? true :test? true :gm :off
                                  :llm-impl (->Recording requests (llm/mock (constantly {:tool :pass})))
                                  :run-id (str (gensym "hidden-prompt-"))})]
    (assoc run :recorded requests)))

(defn- request-text
  "The last request recorded for `agent-id`'s own turn, as text: its
  messages' contents and its tools as JSON."
  [run agent-id]
  (when-let [request (last (filter #(= agent-id (get-in % [:ctx :agent-id])) @(:recorded run)))]
    (str (str/join "\n" (map :content (:messages request)))
         "\n" (fmt/->json (:tools request)))))

(defn- round! [run] (reset! (:recorded run) []) @(e/step! run))

(defn- names-of
  "The id and the name of a hidden `subject` in the world as it is."
  [world [kind id]]
  [id (:name (case kind
               :location (get-in world [:space :locations id])
               :item (get-in world [:items id])))])

(defn- mentions?
  "Does `text` hold the id or the name of `subject`, quoted as JSON gives
  them? (A bare name may be an everyday word in the rules: \"Letter\".)"
  [text world subject]
  (boolean (some #(str/includes? text (pr-str %)) (names-of world subject))))

(defn- hidden-map?
  "Does `text` hold the shown map of `id` (as :id or :to) marked hidden?"
  [text id]
  (boolean (re-find (re-pattern (str "\\{[^{}]*\"(id|to)\" *: *\"" id "\"[^{}]*\"hidden\" *: *true"))
                    text)))

(deftest tom-is-shown-nothing-hidden
  (let [run (recorded-run)]
    (try
      (let [world (e/world run)
            hidden (keys (:hidden world))]
        (round! run)
        (let [text (request-text run "tom")]
          (is (some? text))
          (testing "his request has no id and no name of anything hidden"
            (doseq [subject hidden]
              (is (not (mentions? text world subject)) (str subject)))))
        (testing "a move into the hidden place he sees is narrated with the neutral phrase"
          @(e/place! run "tom" "library")
          (e/emit! run [{:type :agent/moved :actor "mrs-ashe" :visible-to #{"mrs-ashe" "tom"}
                         :data {:from "library" :to "priest-hole"}}])
          (round! run)
          (let [text (request-text run "tom")
                phrase (prompts/render world "knowledge/unknown-place.md" {})]
            (is (str/includes? text phrase))
            (is (not (str/includes? text (second (names-of world [:location "priest-hole"])))))
            (doseq [subject hidden]
              (is (not (mentions? text world subject)) (str subject))))))
      (finally (e/stop-run run)))))

(deftest knowers-are-shown-what-they-know-marked
  (let [run (recorded-run)]
    (try
      (let [world (e/world run)]
        (round! run)
        (testing "Mrs Ashe, in the library: the priest hole (an exit) and the dagger, marked hidden"
          (let [text (request-text run "mrs-ashe")]
            (is (mentions? text world [:location "priest-hole"]))
            (is (mentions? text world [:item "dagger"]))
            (is (hidden-map? text "priest-hole"))
            (is (hidden-map? text "dagger"))))
        (testing "Father Gale: his own place and the chalice, never the letter"
          (let [text (request-text run "father-gale")]
            (is (mentions? text world [:location "priest-hole"]))
            (is (mentions? text world [:item "chalice"]))
            (is (hidden-map? text "priest-hole"))
            (is (hidden-map? text "chalice"))
            (is (not (mentions? text world [:item "letter"]))))))
      (finally (e/stop-run run)))))

(deftest nobody-is-told-who-is-in-a-hidden-place
  (let [run (recorded-run)]
    (try
      (let [world (e/world run)
            hole "priest-hole"
            hider (first (for [[id a] (:agents world) :when (= hole (:location a))] id))
            hider-name (:name (get-in world [:agents hider]))]
        (round! run)
        (testing "someone who doesn't know the place is never told its occupant exists"
          (is (some? hider))
          (is (not (str/includes? (request-text run "tom") hider-name))))
        (testing "the household's bedroom list leaves a hidden place out, even for someone who knows it"
          (doseq [id ["mrs-ashe" "tom"]
                  :let [view (prompt/agent-view (:scenario run) (knowledge/world-for world id) id)]]
            (is (seq (get-in view [:household :bedrooms])) id)
            (is (not-any? #(= hole (:id %)) (get-in view [:household :bedrooms])) id)))
        (testing "whoever sleeps there still has it as their own bedroom"
          (is (= hole (get-in (prompt/agent-view (:scenario run) (knowledge/world-for world hider) hider)
                              [:you :bedroom])))))
      (finally (e/stop-run run)))))

(deftest every-request-builds
  (let [run (recorded-run)]
    (try
      (round! run)
      (doseq [[id a] (:agents (e/world run)) :when (not= :gm (:role a))]
        (is (some? (request-text run id)) id))
      (is (empty? (filter #(= :action/forfeited (:type %)) (e/events run))))
      (finally (e/stop-run run)))))

(deftest the-projection-names-concealed-things-neutrally
  (let [run (recorded-run)]
    (try
      (let [world (e/world run)
            names (narrate/names (knowledge/world-for world "tom"))]
        (is (= (prompts/render world "knowledge/unknown-place.md" {}) (get names [:loc "priest-hole"])))
        (is (= (prompts/render world "knowledge/unknown-thing.md" {}) (get names [:item "letter"]))))
      (finally (e/stop-run run)))))
