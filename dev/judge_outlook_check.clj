(ns judge-outlook-check
  "A real-model before/after check of the conversation judge reading each
  member's outlook (manor.mechanics.people/outlook) in place of their
  temperament's levels. It takes the conversation-judge calls logged by a
  real run made under the old prompt, rebuilds each request as the engine
  makes it now (the logged scene, with every member's `temperament` replaced
  by the `outlook` those levels give, and today's instructions and tool),
  sends it to the model and settings the run used, and writes the old and
  new verdicts side by side. No simulation is run: one call a conversation.
  Costs money; it stops at `:max-cost`.

    clojure -M:dev -e \"(require 'judge-outlook-check) (judge-outlook-check/check! {:run-dir \\\"runs/<id>\\\"})\"

  It never writes to the run's directory. The output goes to
  old-test-runs/judge-outlook-check/ (comparison.md and responses.edn)."
  (:require [clojure.java.io :as io]
            [clojure.pprint :as pp]
            [clojure.string :as str]
            [jsonista.core :as json]
            [manor.engine :as e]
            [manor.io.clients :as clients]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.mechanics.conversation.judge :as conversation-judge]
            [manor.mechanics.people :as people])
  (:import (com.fasterxml.jackson.databind ObjectMapper)
           (java.util LinkedHashMap)))

(def ^:private pretty (json/object-mapper {:pretty true}))

(defn- logged-calls
  "The run's conversation-judge calls that were a first attempt (a system
  and a user message), in order."
  [run-dir]
  (->> (store/read-llm (io/file run-dir))
       (filter #(and (= "conversation-judge" (:agent %)) (= 2 (count (:messages %)))))))

(defn- split-scene
  "[before json after] of a logged user message, around its scene."
  [content]
  (let [open "```json\n"
        start (+ (str/index-of content open) (count open))
        end (str/last-index-of content "\n```")]
    [(subs content 0 start) (subs content start end) (subs content end)]))

(defn- temperament
  "A logged member's temperament ({\"politeness\" \"low\"}) as the world holds it."
  [member]
  (into {} (map (fn [[axis level]] [(keyword axis) (keyword level)])) (get member "temperament")))

(defn- new-scene
  "The logged scene (JSON text) as the judge is sent it now: each member
  without `temperament` and with their `outlook`. Key order is kept."
  [world scene]
  (let [^LinkedHashMap parsed (.readValue (ObjectMapper.) ^String scene LinkedHashMap)]
    (doseq [^java.util.Map member (get parsed "members")]
      (let [notes (people/outlook world {:temperament (temperament member)})]
        (.remove member "temperament")
        (when notes (.put member "outlook" notes))))
    (json/write-value-as-string parsed pretty)))

(defn- members
  "The logged scene's members: [{:id :name :levels}], the levels only those
  that aren't medium."
  [scene]
  (for [member (get (json/read-value scene) "members")]
    {:id (get member "id") :name (get member "name")
     :levels (into (sorted-map) (remove (comp #{:medium} val)) (temperament member))}))

(defn- verdict
  "The `react` answer of a response's (or a logged entry's) tool calls, or nil."
  [calls]
  (some (fn [call]
          (let [{:keys [name arguments]} (or (:function call) call)]
            (when (= "react" name) (json/read-value arguments json/keyword-keys-object-mapper))))
        calls))

(defn- rebuilt
  "The request for logged call `entry` as the engine makes it now, with the
  run's own model and settings."
  [world scenario entry]
  (let [[before scene after] (split-scene (get-in entry [:messages 1 :content]))
        relations-config (:relations scenario)]
    (merge {:model (:model entry)
            :tools [(#'conversation-judge/react-tool world relations-config)]
            :messages [{:role "system"
                        :content (conversation-judge/instructions world (:inner scenario) relations-config
                                                                  (some? (:order-books scenario)))}
                       {:role "user" :content (str before (new-scene world scene) after)}]}
           (select-keys (:settings entry) [:reasoning :tool-choice :max-tokens :provider]))))

(defn- relation-lines [answer]
  (or (seq (for [{:keys [person toward feeling because]} (:relations answer)]
             (str "- " person " → " toward ": **" feeling "** (" because ")")))
      ["- (none)"]))

(defn- inner-lines [answer]
  (or (seq (for [{:keys [person key value]} (:inner answer)]
             (str "- " person " " key ": " (if (str/blank? value) "(cleared)" value))))
      ["- (none)"]))

(defn- section [{:keys [entry old new cost]}]
  (let [[before scene] (split-scene (get-in entry [:messages 1 :content]))]
    (str/join
     "\n"
     (concat [(str "## Round " (:round entry) ": " (str/join ", " (map :name (members scene)))) ""
              (str/trim (str/replace before #"(?s)# The conversation|```json" "")) ""]
             (for [{:keys [id levels]} (members scene)]
               (str "- " id ": " (if (seq levels) (str/join ", " (map (fn [[a l]] (str (name a) " " (name l))) levels)) "all medium")))
             ["" "### Relations, old"] (relation-lines old)
             ["" "### Relations, new"] (relation-lines new)
             ["" "### Inner state, old"] (inner-lines old)
             ["" "### Inner state, new"] (inner-lines new)
             ["" (str "Old summary: " (:summary old)) "" (str "New summary: " (:summary new)) ""
              (format "Cost of the new call: $%.4f" (double cost)) ""]))))

(defn check!
  "Replay up to `:limit` (default 10) of `:run-dir`'s logged conversation-judge
  calls with the new data and instructions, stopping before the total cost
  can reach `:max-cost` (default 0.10), and write the comparison under
  `:out` (default old-test-runs/judge-outlook-check). Returns the total cost."
  [{:keys [run-dir limit max-cost out] :or {limit 10 max-cost 0.10 out "old-test-runs/judge-outlook-check"}}]
  (let [{:keys [scenario]} (store/read-config (io/file run-dir))
        ;; a mock run of the same scenario, only for its world (the setting
        ;; pack the prompts render with) and its judge configuration
        mock (e/start-run scenario {:llm :mock :offline? true :test? true})
        world (e/world mock)
        client (clients/for-run :openrouter {})]
    (try
      (let [results (loop [entries (take limit (logged-calls run-dir)), total 0.0, dearest 0.0, done []]
                      (if (or (empty? entries) (>= (+ total (* 2 dearest)) max-cost))
                        done
                        (let [entry (first entries)
                              request (rebuilt world (:scenario mock) entry)
                              response (llm/complete client request)
                              cost (or (get-in response [:usage :cost]) 0.0)]
                          (println (format "round %d: $%.4f" (:round entry) (double cost)))
                          (recur (rest entries) (+ total cost) (max dearest cost)
                                 (conj done {:entry entry :request request :cost cost
                                             :old (verdict (get-in entry [:response :tool_calls]))
                                             :new (verdict (:tool-calls response))
                                             :usage (:usage response)})))))
            total (reduce + 0.0 (map :cost results))]
        (io/make-parents (io/file out "x"))
        (spit (io/file out "comparison.md")
              (str "# The conversation judge, before and after it read each member's outlook\n\n"
                   "Logged calls of `" run-dir "` (old), and the same conversations sent again with each member's "
                   "`outlook` in place of `temperament` and today's instructions (new). Model `"
                   (:model (:entry (first results))) "`, the run's settings. "
                   (count results) " calls, " (format "$%.4f" total) " in all.\n\n"
                   (str/join "\n" (map section results))))
        (spit (io/file out "responses.edn")
              (with-out-str (pp/pprint (mapv #(-> (select-keys % [:old :new :usage :cost])
                                                  (assoc :round (get-in % [:entry :round])
                                                         :system (get-in % [:request :messages 0 :content])
                                                         :user (get-in % [:request :messages 1 :content])))
                                             results))))
        (println (format "%d calls, $%.4f, written to %s" (count results) total out))
        total)
      (finally
        (when (instance? java.io.Closeable client) (.close ^java.io.Closeable client))
        (e/stop-run mock)))))
