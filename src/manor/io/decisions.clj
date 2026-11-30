(ns manor.io.decisions
  "Decision models: typed answers to questions about a state, instead of
  generated text (OpenRouter's Decisions API, e.g. ~typesafe/jev-latest, the
  alias of TypeSafe's newest Jev; the response's :model is the build that
  answered). They
  suit questions with a limited number of answers, cheaply and quickly; a
  judge on a chat model can then work from what they found.

  Request:  {:model \"~typesafe/jev-latest\"
             :state \"...\"                     ; a string, a map or a vector (named fields preferred)
             :questions {:safe? {:type :noul :instructions \"...\"
                                 :criteria {:true \"...\" :false \"...\"}}     ; criteria optional
                         :team {:type :choice :instructions \"...\"
                                :criteria {:payments \"...\" :none \"...\"}}  ; option -> description
                         :urgency {:type :score :instructions \"...\"
                                   :criteria [\"lowest\" \"...\" \"highest\"]}} ; ordered, lowest first
             :provider {...}                    ; optional: OpenRouter's provider routing, sent as is
             :ctx {...}}                        ; for the mock only; never sent
  Response: {:answers {:safe? {:type :noul :noul 0.96}            ; the probability of yes
                       :team {:type :choice :choice :payments
                              :probabilities {:payments 0.78 ...} :confidence 0.67}
                       :urgency {:type :score :score 1.99 :legend {...}
                                 :probabilities {...} :confidence 0.99}}
             :model \"...\" :provider \"...\" :generation-id \"...\"  ; the build that answered
             :usage {:prompt-tokens :completion-tokens :cost}}

  `check-request` checks a request's structure before it is sent, and
  `check-answers` that every question has an answer of its type: a missing
  or mistyped answer is an error, never a default."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [manor.io.llm :as llm]
            [manor.io.openrouter :as openrouter]))

(defprotocol Decider
  (decide [this request]))

(def question-types #{:noul :choice :score})

(defn- question-problem
  "Why question `id` (`q`) can't be sent, or nil."
  [id {:keys [type instructions criteria]}]
  (cond
    (not (question-types type)) (str id ": :type must be one of " (str/join ", " (sort question-types)))
    (str/blank? (str instructions)) (str id ": no :instructions")
    (and (= :noul type) (some? criteria) (not= #{:true :false} (set (keys criteria))))
    (str id ": a noul's :criteria are exactly :true and :false")
    (and (= :choice type) (not (and (map? criteria) (<= 2 (count criteria)))))
    (str id ": a choice's :criteria map at least two options to descriptions")
    (and (= :score type) (not (and (sequential? criteria) (<= 2 (count criteria)))))
    (str id ": a score's :criteria are at least two levels, lowest first")))

(defn check-request
  "Throw if `request` isn't a decision request this namespace can send."
  [{:keys [model state questions]}]
  (when-let [problem (cond (str/blank? model) "no :model"
                           (nil? state) "no :state"
                           (not (and (map? questions) (seq questions))) "no :questions"
                           :else (some (fn [[id q]] (question-problem id q)) questions))]
    (throw (ex-info (str "Bad decision request: " problem) {:questions questions}))))

(defn- answer-problem
  "Why `answer` isn't an answer to question `id` (`q`), or nil."
  [id {:keys [type]} answer]
  (let [got (some-> (:type answer) keyword)
        value (get answer type)]
    (cond (nil? answer) (str id ": no answer")
          (not= type got) (str id ": a " (some-> got name) " answer to a " (name type) " question")
          (if (= :choice type) (nil? value) (not (number? value))) (str id ": the answer has no " (name type)))))

(defn check-answers
  "The `answers` of a response to `questions`, with :type a keyword and a
  choice's :choice the keyword of its option; throws when one is missing or
  isn't of its question's type."
  [questions answers]
  (when-let [problem (some (fn [[id q]] (answer-problem id q (get answers id))) questions)]
    (throw (ex-info (str "Bad decision response: " problem) {:answers answers})))
  (into {} (for [[id q] questions
                 :let [a (get answers id)]]
             [id (cond-> (assoc a :type (:type q))
                   (= :choice (:type q)) (update :choice keyword))])))

(defn- parse-response [questions body]
  (let [resp (json/read-value body json/keyword-keys-object-mapper)
        usage (:usage resp)]
    (when-let [err (:error resp)]
      (throw (ex-info (str "OpenRouter decision error: " (or (:message err) (pr-str err))) {:error err})))
    (cond-> {:answers (check-answers questions (:answers resp))
             :usage {:prompt-tokens (:input_tokens usage)
                     :completion-tokens (:output_tokens usage)
                     :cost (:cost usage)}}
      (:model resp) (assoc :model (:model resp))
      (:provider resp) (assoc :provider (:provider resp))
      (:id resp) (assoc :generation-id (:id resp)))))

(defn wire-body
  "The JSON body of `request`."
  [{:keys [model state questions provider]}]
  (json/write-value-as-string
   (cond-> {:model model :state state
            :questions (update-vals questions #(update % :type name))}
     provider (assoc :provider provider))))

(defrecord OpenRouterDecisions [key base-url timeout-ms]
  Decider
  (decide [_ request]
    (check-request request)
    (parse-response (:questions request)
                    (llm/send-with-retries "OpenRouter decisions" llm/transient?
                                           {:method :post
                                            :url (str base-url "/alpha/decisions")
                                            :headers {"Authorization" (str "Bearer " key)
                                                      "Content-Type" "application/json"
                                                      "X-Title" "claude-manor"}
                                            :body (wire-body request)
                                            :timeout-ms timeout-ms}))))

(defn openrouter
  "Decisions through OpenRouter, with manor's own key (manor.io.openrouter/api-key)."
  []
  (let [key (openrouter/api-key)]
    (when (str/blank? key)
      (throw (ex-info "No OpenRouter key: set MANOR_OPENROUTER_API_KEY" {})))
    (->OpenRouterDecisions key "https://openrouter.ai/api" 60000)))

;; ---------------------------------------------------------------------------
;; Mock: free and deterministic.

(defn default-answer
  "The mock's answer to `q` when its policy gives none: no (0.0) to a noul,
  the first option of a choice, the lowest level of a score."
  [{:keys [type criteria]}]
  (case type
    :noul {:type :noul :noul 0.0}
    :choice {:type :choice :choice (ffirst criteria) :confidence 1.0}
    :score {:type :score :score 0 :confidence 1.0}))

(defrecord Mock [policy]
  Decider
  (decide [_ {:keys [questions] :as request}]
    (check-request request)
    (let [given (or (policy request) {})]
      {:answers (into {} (for [[id q] questions] [id (or (get given id) (default-answer q))]))
       :usage {:prompt-tokens 0 :completion-tokens 0 :cost 0}})))

(defn mock
  "A mock decider. `policy`, (fn [request] answers-by-question-id), may answer
  some questions; the rest get `default-answer`."
  [policy]
  (->Mock (or policy (constantly nil))))

(defn for-run
  "The run's decider for `kind` (its :llm): the mock for :mock (with the
  scenario's `mock-policy`), else OpenRouter, made on its first call so a run
  that never decides needs no key. Decisions go to OpenRouter on :pi runs
  too: pi has no decision models."
  [kind mock-policy]
  (if (= :mock kind)
    (mock mock-policy)
    (let [client (delay (openrouter))]
      (reify Decider
        (decide [_ request] (decide @client request))))))
