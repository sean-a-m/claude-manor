(ns manor.scenarios.dressing
  "Test scenario for person aspects (manor.core.items), inner state
  (manor.core.inner) and relations (manor.core.relations): a lady, her maid and a cook in a small house
  loaded from test/fixtures/dressing.edn, starting at 18:00, with the
  hamlet's sleep, rouse and check-time. Its mock judge changes people: work
  on others dresses their hair and pleases them, work on nothing else
  changes the worker's dress, and the worker is tired from it; its mock
  steward lets sleepers' hair down overnight, and they wake stiff with
  their mood cleared.
  With the mock policy Dawson does her ladyship's hair, Mrs Pell cooks, and
  Lady Ashby changes for dinner, has a word with Dawson (who answers) and
  goes to bed.

    clojure -M:dev:run dressing --mock --test --port 8091"
  (:require [manor.core.worldfile :as worldfile]
            [manor.judging.scene :as item-judge]
            [manor.judging.steward :as item-steward]
            [manor.core.items.work :as item-work]
            [manor.scenarios.hamlet :as hamlet]
            [manor.world :as w]))

(def world-file "test/fixtures/dressing.edn")

(defn- spend [on doing hours]
  {:tool :spend-time :args (cond-> {:doing doing :hours hours} (seq on) (assoc :on on))})

(def mock-day
  "Agent id -> round -> the call of that turn."
  {"dawson" {1 (spend ["lady-ashby"] "dressing her ladyship's hair" 1.0)}
   "mrs-pell" {1 (spend ["range"] "cooking dinner at the range" 2.0)}
   "lady-ashby" {3 (spend [] "changing for dinner" 0.5)
                 5 {:tool :converse :args {:with ["dawson"] :text "Is my blue silk pressed, Dawson?"}}
                 6 {:tool :sleep :args {:until "07:00"}}}})

(defn mock-policy [{:keys [world agent-id role used]}]
  (cond
    (= role :gm) {:tool :done}
    (:interrupted-by (w/busy world agent-id)) {:tool :carry-on}
    (some #{"converse"} used) {:tool :pass}
    :else (get-in mock-day [agent-id (:round world)] {:tool :pass})))

(defn mock-conversation
  "Speaking turns: the others answer in the first pass; otherwise
  conversation/mock-default (the initiator ends it, the others stay silent)."
  [{:keys [agent-id conversation]}]
  (when (and (not= agent-id (:initiator conversation)) (= 1 (:pass conversation)))
    {:tool :reply :args {:text "Yes, my lady, and laid out."}}))

(defn- cap [s] (subs s 0 (min 80 (count s))))

(defn mock-judge
  "items/mock-judge for things; for people, each other person named and
  still here gets their hair done by the worker and is pleased with it, and
  when nobody else was named the worker's own dress changes. The worker's
  body is tired from the work, and the people whose hair was done are
  pleased with the worker."
  [{:keys [world job] :as ctx}]
  (let [{:keys [actor doing]} job
        worker-name (:name (w/agent world actor))
        named (remove #{actor} (:people job))
        here (filter (set named) (item-work/judged-people world job))
        people (if (seq named)
                 (for [id here] {:thing id :aspect "hair" :value (str "dressed by " worker-name)})
                 [{:thing actor :aspect "dress" :value (cap (str "changed: " doing))}])
        inner (cons {:person actor :key "body" :value (cap (str "tired from " doing))}
                    (for [id here] {:person id :key "mood" :value (str "pleased with " worker-name "'s work")}))]
    (-> (item-judge/mock-judge ctx)
        (update-in [:args :changes] #(into (vec (remove (fn [c] (w/agent world (:thing c))) %)) people))
        (assoc-in [:args :inner] (vec inner)))))

(defn mock-steward
  "items/mock-steward for things; each sleeper's hair is let down, and
  their other aspects stay. Each sleeper wakes stiff (their body) and with
  their mood cleared."
  [{:keys [sleepers] :as ctx}]
  (-> (item-steward/mock-steward ctx)
      (update-in [:args :changes] (fnil into [])
                 (for [{:keys [id aspects]} sleepers :when (:hair aspects)]
                   {:thing id :aspect "hair" :value ""}))
      (assoc-in [:args :inner] (vec (for [{:keys [id]} sleepers
                                          [k v] [["body" "stiff from the night"] ["mood" ""]]]
                                      {:person id :key k :value v})))))

(def scenario
  {:name :dressing
   :init (fn [opts] (assoc (worldfile/load-world (or (:world-file opts) world-file)) :state {}))
   :roles {:lady {:brief "You are the lady of the house. Dinner is at eight."}
           :maid {:brief "You are her ladyship's maid: you dress her and do her hair."}
           :cook {:brief "You are the cook. Dinner is at eight."}
           :gm {:brief "Test GM."}}
   :actions hamlet/actions
   :items {:steward {:at "02:00" :idle-hours 4 :max-per-call 8}}
   :inner {:keys {:mood "their spirits now" :body "how their body is, as only they know it"} :open 2}
   :relations {}
   :mock-policy mock-policy
   :mock-judge mock-judge
   :mock-steward mock-steward
   :mock-conversation mock-conversation})
