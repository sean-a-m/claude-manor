(ns manor.mechanics.works.return
  "The return judge (docs/works-away-design.md 6.2): how a work done away
  came out, judged once when its worker is back on the map, since there's
  no scene to judge it in. One checked narrow call, built like the works
  planning judge (manor.mechanics.works.judge): it sees the setting's era,
  the plan, the worker, the days planned and spent away and a luck roll,
  as data built by manor.mechanics.works (`return-input`). It answers
  {outcome item?}, as the scene judge's `work` entry does. Code checks only
  the answer's structure."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [malli.json-schema :as mjs]
            [manor.actions :as a]
            [manor.mechanics.adjudication :as adjudication]
            [manor.mechanics.items :as items]
            [manor.mechanics.works.judge :as judge]
            [manor.prompts :as prompts]))

(def outcomes ["as-planned" "flawed" "failed"])

(def answer-schema
  [:map
   [:outcome (into [:enum] outcomes)]
   [:item {:optional true} judge/item-schema]])

(defn instructions [world]
  (prompts/render world "judges/works-return.md" {}))

(defn- parsed [raw]
  (let [m (cond (map? raw) raw
                (str/blank? raw) {}
                :else (json/read-value raw json/keyword-keys-object-mapper))]
    (cond-> m (map? (:item m)) (update :item update-keys a/kebab-key))))

(defn- item-problem
  "Why the answer's `item` won't do, or nil. Its name is optional: an
  alter's thing keeps its own, and a fabricate's new thing the planned one
  without it (manor.mechanics.works/outcome-events)."
  [{:keys [desc aspects] :as item}]
  (when item
    (cond (str/blank? desc) "item needs a desc"
          (and aspects (items/aspects-problem aspects)) (str "item: " (items/aspects-problem aspects))
          (some #(contains? (update-keys aspects a/kebab-key) %) items/container-aspects)
          "leave stock and lacking out of item's aspects: a work keeps what a thing holds as it is")))

(defn- checked-item
  "The answer's item, trimmed, without empty aspects; only for a flawed
  outcome (the others keep the planned thing, or make nothing)."
  [{:keys [outcome item]}]
  (when (and item (= "flawed" outcome))
    (-> (select-keys item [:name :desc :aspects])
        (update :desc str/trim)
        (cond-> (some-> (:name item) str/trim not-empty) (assoc :name (str/trim (:name item)))
                (str/blank? (:name item)) (dissoc :name)
                (empty? (:aspects item)) (dissoc :aspects)))))

(defn check-answer
  "The judge's answer: {:outcome kw :item?} (the work entry
  manor.mechanics.works/outcome-events takes), or {:error why}."
  [raw]
  (let [{:keys [args error]} (try (a/decode-args {:args answer-schema} (parsed raw))
                                  (catch Exception e {:error (str "could not parse arguments: " (ex-message e))}))]
    (cond error {:error error}
          (and (= "flawed" (:outcome args)) (item-problem (:item args))) {:error (item-problem (:item args))}
          :else (let [item (checked-item args)]
                  (cond-> {:outcome (keyword (:outcome args))} item (assoc :item item))))))

(defn request
  "The judge's request for the work described by `input`
  (manor.mechanics.works/return-input)."
  [world input]
  {:messages [{:role "system" :content (instructions world)}
              {:role "user" :content (json/write-value-as-string input)}]
   :tools [{:type "function"
            :function {:name "work_return"
                       :description (prompts/render world "judges/tools/work-return.md" {})
                       :parameters (mjs/transform answer-schema)}}]
   :ctx {:world world :input input}
   :check #(adjudication/answer "work_return" % check-answer)})

(defn mock-judge
  "A stand-in judge: every work done away comes back as planned."
  [_]
  {:tool :work_return :args {:outcome "as-planned"}})

(def adjudicators
  {:works/return {:request (fn [world _ {:keys [input]} _] (request world input)) :mock mock-judge}})
