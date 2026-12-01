(ns manor.decisions-test
  "Decision models (manor.io.decisions): the request's checks, the wire body,
  the response's checked answers, the mock, and a run's `decide!`, which
  counts the cost and logs the call."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.engine :as e]
            [manor.engine.models :as models]
            [manor.io.decisions :as decisions]
            [manor.io.http :as http]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.io.transcript :as transcript]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(def ^:private questions
  {:safe {:type :noul :instructions "Is this action safe to run without a human approving it first?"
          :criteria {:true "Reversible or low-impact." :false "Destructive or irreversible."}}
   :team {:type :choice :instructions "Which team owns it?"
          :criteria {:payments "Payments." :frontend "Rendering."}}
   :urgency {:type :score :instructions "How urgent?" :criteria ["Can wait" "This week" "Now"]}})

(def ^:private request {:model "~typesafe/jev-latest" :state "A tool call." :questions questions})

(def ^:private response-body
  (json/write-value-as-string
   {:id "gen-dec-1" :model "typesafe/jev-1.14-20261014" :provider "TypeSafe"
    :answers {:safe {:type "noul" :noul 0.12}
              :team {:type "choice" :choice "payments" :probabilities {:payments 0.78 :frontend 0.22} :confidence 0.67}
              :urgency {:type "score" :score 1.99 :legend {"0" "Can wait" "1" "This week" "2" "Now"}
                        :probabilities {"0" 0 "1" 0 "2" 1} :confidence 0.99}}
    :usage {:input_tokens 476 :output_tokens 70 :cost 0.000019992}}))

(defn- bad-request? [req]
  (try (decisions/check-request req) false
       (catch clojure.lang.ExceptionInfo _ true)))

(deftest requests-are-checked-before-sending
  (is (not (bad-request? request)))
  (is (not (bad-request? (assoc-in request [:questions :safe] {:type :noul :instructions "Safe?"})))
      "a noul's criteria are optional")
  (testing "structure the API would refuse"
    (is (bad-request? (dissoc request :model)))
    (is (bad-request? (dissoc request :state)))
    (is (bad-request? (assoc request :questions {})))
    (is (bad-request? (assoc-in request [:questions :safe :type] :box)))
    (is (bad-request? (assoc-in request [:questions :safe :instructions] " ")))
    (is (bad-request? (assoc-in request [:questions :safe :criteria] {:yes "y" :no "n"})))
    (is (bad-request? (assoc-in request [:questions :team :criteria] {:payments "only one"})))
    (is (bad-request? (assoc-in request [:questions :urgency :criteria] {:low "a map"})))))

(deftest the-body-is-the-decisions-api's
  (let [body (json/read-value (decisions/wire-body (assoc request :provider {:order ["TypeSafe"]})))]
    (is (= "~typesafe/jev-latest" (get body "model")))
    (is (= "noul" (get-in body ["questions" "safe" "type"])))
    (is (= "Destructive or irreversible." (get-in body ["questions" "safe" "criteria" "false"])))
    (is (= ["Can wait" "This week" "Now"] (get-in body ["questions" "urgency" "criteria"])))
    (is (= {"order" ["TypeSafe"]} (get body "provider")))
    (is (not (contains? body "ctx")))))

(defn- decide-with
  "Decide `req` on the real client with the HTTP `response`, no network."
  [req response]
  (let [sent (atom nil)
        outcome (with-redefs [http/request (fn [r] (reset! sent r) response)
                              llm/sleep! (fn [_])]
                  (try {:response (decisions/decide (decisions/->OpenRouterDecisions "k" "https://unused.invalid" 1000) req)}
                       (catch clojure.lang.ExceptionInfo ex {:error (ex-message ex)})))]
    (assoc outcome :sent @sent)))

(deftest responses-are-read-and-checked
  (let [{:keys [response sent]} (decide-with (assoc request :ctx {:x 1}) {:status 200 :body response-body})]
    (is (str/ends-with? (:url sent) "/alpha/decisions"))
    (is (not (str/includes? (:body sent) "ctx")) "ctx is never sent")
    (is (= {:type :noul :noul 0.12} (get-in response [:answers :safe])))
    (is (= :payments (get-in response [:answers :team :choice])))
    (is (= :score (get-in response [:answers :urgency :type])))
    (is (= {:prompt-tokens 476 :completion-tokens 70 :cost 0.000019992} (:usage response)))
    (is (= "typesafe/jev-1.14-20261014" (:model response)))
    (is (= "gen-dec-1" (:generation-id response))))
  (testing "a missing or mistyped answer is an error, not a default"
    (let [body (fn [answers] {:status 200 :body (json/write-value-as-string {:answers answers})})]
      (is (re-find #"safe: no answer" (:error (decide-with (update request :questions select-keys [:safe]) (body {})))))
      (is (re-find #"choice answer to a noul"
                   (:error (decide-with (update request :questions select-keys [:safe])
                                        (body {:safe {:type "choice" :choice "x"}})))))
      (is (re-find #"has no noul"
                   (:error (decide-with (update request :questions select-keys [:safe])
                                        (body {:safe {:type "noul"}}))))))))

(deftest the-mock-answers-every-question
  (let [policy (fn [{:keys [ctx]}] (when (:interrupt? ctx) {:safe {:type :noul :noul 1.0}}))
        decider (decisions/mock policy)]
    (is (= {:safe {:type :noul :noul 0.0}
            :team {:type :choice :choice :payments :confidence 1.0}
            :urgency {:type :score :score 0 :confidence 1.0}}
           (:answers (decisions/decide decider request))))
    (is (= 1.0 (get-in (decisions/decide decider (assoc request :ctx {:interrupt? true})) [:answers :safe :noul]))
        "the policy answers what it knows and sees the ctx")))

(deftest a-run's-decisions-are-counted-and-logged
  (testing "a run has a decision model by default, and a mock run answers from the free mock"
    (let [run (e/start-run :prize {:llm :mock :test? true :gm :off :run-id (str "default-decisions-" (random-uuid))})]
      (is (= (:decision-model e/default-opts) (get-in run [:opts :decision-model])))
      (is (some? (get-in run [:opts :decision-model])))
      (is (instance? manor.io.decisions.Mock (:decider run)))
      (is (= 0.0 (get-in (models/decide! run "decision/test" "A state." (select-keys questions [:safe]))
                         [:answers :safe :noul])))
      (e/stop-run run)))
  (testing "a run with :decision-model nil can't decide: one is required"
    (let [run (e/start-run :prize {:llm :mock :test? true :gm :off :decision-model nil
                                   :run-id (str "no-decisions-" (random-uuid))})]
      (is (thrown-with-msg? clojure.lang.ExceptionInfo #"decision model is required"
                            (models/decide! run "decision/test" "A state." questions)))
      (e/stop-run run)))
  (testing "a real run's decider needs no key until it is first asked"
    (is (some? (decisions/for-run :openrouter nil)))
    (is (some? (decisions/for-run :pi nil))))
  (let [seen (atom nil)
        decider (reify decisions/Decider
                  (decide [_ req]
                    (reset! seen req)
                    {:answers {:safe {:type :noul :noul 0.9}} :usage {:prompt-tokens 10 :completion-tokens 2 :cost 0.25}
                     :model "typesafe/jev-1.14-20261014"}))
        run (e/start-run :prize {:llm :mock :test? true :gm :off :decision-model "~typesafe/jev-latest"
                                 :decider-impl decider
                                 :run-id (str "decisions-" (random-uuid))})
        qs (select-keys questions [:safe])
        _ (e/auto! run 1)
        _ (is (= :idle (e/wait-idle run 60000)))
        result (models/decide! run "decision/test" {:route "hall to stairs"} qs {:who "ada"})]
    (is (= 0.9 (get-in result [:answers :safe :noul])))
    (is (= "~typesafe/jev-latest" (:model @seen)))
    (is (= {:who "ada"} (:ctx @seen)))
    (is (= 0.25 (get-in @(:world run) [:usage "decision/test" :cost]))
        "the cost counts towards the run's")
    (e/stop-run run)
    (let [entry (last (store/read-llm (:dir run)))]
      (is (:decision? entry))
      (is (= {:agent "decision/test" :model "~typesafe/jev-latest" :answered-by "typesafe/jev-1.14-20261014"
              :state {:route "hall to stairs"} :questions qs}
             (select-keys entry [:agent :model :answered-by :state :questions])))
      (is (str/includes? (transcript/render (:dir run)) "**decision/test** _decision_ safe: yes 0.90")))
    (is (not (contains? (:opts (store/read-config (:dir run))) :decider-impl)))))
