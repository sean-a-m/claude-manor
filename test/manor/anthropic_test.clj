(ns manor.anthropic-test
  "Anthropic's client (manor.io.anthropic) and routing by model id
  (manor.io.llm/router, manor.io.clients), offline: no request leaves."
  (:require [clojure.test :refer [deftest is testing]]
            [jsonista.core :as json]
            [manor.io.anthropic :as anthropic]
            [manor.io.http :as http]
            [manor.io.llm :as llm]
            [manor.io.openrouter :as openrouter]))

(def ^:private walk
  {:type "function" :function {:name "walk" :description "Walk somewhere."
                               :parameters {:type "object" :properties {:to {:type "string"}}}}})

(def ^:private reply
  "An Anthropic reply: thinking, text and a tool call."
  {:id "msg_1" :type "message" :role "assistant" :model "claude-haiku-5-5"
   :content [{:type "thinking" :thinking "Where is everyone?" :signature "sig-1"}
             {:type "text" :text "Very well."}
             {:type "tool_use" :id "toolu_1" :name "walk" :input {:to "study"}}]
   :stop_reason "tool_use"
   :usage {:input_tokens 100 :cache_creation_input_tokens 1000 :cache_read_input_tokens 9000
           :output_tokens 50 :output_tokens_details {:thinking_tokens 20}}})

(def ^:private model "anthropic-direct/claude-haiku-5-5")

(deftest requests-become-messages-api-bodies
  (let [b (anthropic/body {:model model
                           :messages [{:role "system" :content "You are Ann."}
                                      {:role "user" :content "It is morning."}
                                      {:role "assistant" :content nil
                                       :tool_calls [{:id "c1" :type "function"
                                                     :function {:name "walk" :arguments "{\"to\":\"hall\"}"}}]}
                                      {:role "tool" :tool_call_id "c1" :content "You walk to the hall."}
                                      {:role "user" :content "Reminder: two steps left."}]
                           :tools [walk] :max-tokens 4000 :reasoning {:effort "minimal"} :tool-choice "auto"})]
    (is (= "claude-haiku-5-5" (:model b)) "the route is not part of Anthropic's name")
    (is (= "You are Ann." (:system b)))
    (is (= ["user" "assistant" "user"] (map :role (:messages b))) "roles alternate")
    (is (= {:type "tool_use" :id "c1" :name "walk" :input {"to" "hall"}} (-> b :messages second :content first)))
    (is (= [{:type "tool_result" :tool_use_id "c1" :content "You walk to the hall."}
            {:type "text" :text "Reminder: two steps left."}]
           (-> b :messages (nth 2) :content))
        "a tool reply and the reminder after it are one user message")
    (is (= [{:name "walk" :description "Walk somewhere."
             :input_schema {:type "object" :properties {:to {:type "string"}}}}]
           (:tools b)))
    (is (= {:type "auto"} (:tool_choice b)))
    (is (= {:effort "low"} (:output_config b)) "an effort Anthropic lacks is the nearest it has")
    (is (= "summarized" (get-in b [:thinking :display])))
    (is (= {:type "ephemeral"} (:cache_control b)) "caching is always asked for"))
  (testing "a request's own :cache-control replaces the default"
    (is (= {:type "ephemeral" :ttl "1h"}
           (:cache_control (anthropic/body {:model model :messages [{:role "user" :content "Hi."}]
                                            :cache-control {:type "ephemeral" :ttl "1h"}}))))))

(def ^:private system [{:role "system" :content "You are Ann."}])

(deftest replies-are-read-and-sent-back-as-they-came
  (let [r (anthropic/parse-response reply model (anthropic/prefix system [walk]))]
    (is (= "Very well." (:content r)))
    (is (= "Where is everyone?" (:thoughts r)))
    (is (= "tool_calls" (:finish-reason r)))
    (is (= "anthropic" (:provider r)) "the provider is always Anthropic")
    (is (= [{:id "toolu_1" :name "walk" :arguments "{\"to\":\"study\"}"}] (:tool-calls r)))
    (is (= "walk" (get-in r [:message :tool_calls 0 :function :name])))
    (is (= {:prompt-tokens 10100 :completion-tokens 50 :thought-tokens 20
            :cached-tokens 9000 :cache-write-tokens 1000}
           (dissoc (:usage r) :cost)))
    (is (< (Math/abs (- (+ (* 100 1e-7) (* 1000 1.25e-7) (* 9000 1e-8) (* 50 5e-7)) (get-in r [:usage :cost]))) 1e-12)
        "priced from pricing.edn")
    (testing "with the same system prompt and tools, the reply goes back exactly as it came, thinking and signature included"
      (let [b (anthropic/body {:model model :tools [walk]
                               :messages (into system [{:role "user" :content "Go."} (:message r)
                                                       {:role "tool" :tool_call_id "toolu_1" :content "Done."}])})]
        (is (= (:content reply) (-> b :messages second :content)))))
    (testing "when a tool has come or gone since, its thinking is left out"
      (let [say {:type "function" :function {:name "say" :parameters {:type "object"}}}
            b (anthropic/body {:model model :tools [walk say]
                               :messages (into system [{:role "user" :content "Go."} (:message r)
                                                       {:role "tool" :tool_call_id "toolu_1" :content "Done."}])})]
        (is (= [{:type "text" :text "Very well."}
                {:type "tool_use" :id "toolu_1" :name "walk" :input {"to" "study"}}]
               (-> b :messages second :content)))))
    (testing "and to OpenRouter without it"
      (let [sent (atom nil)
            ok (json/write-value-as-string {:choices [{:message {:role "assistant" :content "Yes."}}]
                                            :usage {:prompt_tokens 1 :completion_tokens 1 :cost 0}})]
        (with-redefs [http/request (fn [{:keys [body]}] (reset! sent (json/read-value body)) {:status 200 :body ok})]
          (llm/complete (openrouter/->OpenRouter "k" "https://unused.invalid" 1000)
                        {:model "m" :messages [{:role "user" :content "Go."} (:message r)]}))
        (is (not (contains? (second (get @sent "messages")) "native")))))))

(deftest unpriced-models-cost-nothing
  (is (zero? (:cost (:usage (anthropic/parse-response reply "anthropic-direct/claude-unknown-9" 0))))))

(deftest thinking-goes-back-all-or-none
  (let [old {:role "assistant" :content "a" :native {:api "anthropic" :content [] :prefix 1}}
        new {:role "assistant" :content "b" :native {:api "anthropic" :content [] :prefix 2}}]
    (is (anthropic/thinking? [new new] 2))
    (is (not (anthropic/thinking? [old new] 2)) "one reply made with other tools stops all of it")
    (is (anthropic/thinking? [{:role "assistant" :content "c"}] 2) "replies from elsewhere don't count")))

(deftest one-hour-cache-writes-have-their-price
  (is (== (+ (* 400 5e-6) (* 600 8e-6))
          (anthropic/cost {:cache-write 5e-6 :cache-write-1h 8e-6}
                          {:cache_creation_input_tokens 1000 :cache_creation {:ephemeral_1h_input_tokens 600}}))))

(deftest the-client-posts-to-the-messages-api
  (let [sent (atom nil)]
    (with-redefs [http/request (fn [req] (reset! sent req) {:status 200 :body (json/write-value-as-string reply)})]
      (is (= "Very well." (:content (llm/complete (anthropic/->Anthropic "test-key" "ws-1" "https://unused.invalid" 1000)
                                                  {:model model :messages [{:role "user" :content "Go."}]})))))
    (is (= "https://unused.invalid/v1/messages" (:url @sent)))
    (is (= "test-key" (get-in @sent [:headers "x-api-key"])))
    (is (= "ws-1" (get-in @sent [:headers "anthropic-workspace-id"])))))

(defrecord Named [n]
  llm/LLM
  (complete [_ request] {:by n :model (:model request)}))

(deftest the-router-picks-a-client-by-route
  (let [made (atom [])
        client (fn [n] (delay (swap! made conj n) (->Named n)))
        r (llm/router (client :default) {"anthropic-direct" (client :anthropic)})]
    (is (= :default (:by (llm/complete r {:model "deepseek/deepseek-v4.1-flash"}))))
    (is (= :default (:by (llm/complete r {:model "anthropic/claude-haiku-5-5"}))) "OpenRouter's Anthropic models stay there")
    (is (= :anthropic (:by (llm/complete r {:model model}))))
    (is (= [:default :anthropic] @made) "each client is made on its first call"))
  (testing "a run that names no direct model needs no key for one"
    (let [r (llm/router (delay (->Named :default)) {"anthropic-direct" (delay (throw (ex-info "no key" {})))})]
      (is (= :default (:by (llm/complete r {:model "x/y"})))))))
