(ns manor.mechanics.building.plan-check
  "The plan check: a light judge of `draw-plans`, before the architect's
  server drafts anything. A plan builds exactly one new room, joined by
  doors to the rooms it names, so the check refuses only what that room
  can't physically be: several rooms in one plan (a kitchen with a bedroom
  over it), a change to rooms that already stand, or a door to a room on
  another floor with no way up or down. It allows the unwise, the ugly and
  the extravagant, which are the characters' business, and leans towards
  allowing when unsure. It sees the request and the house plan, nothing
  private and no money."
  (:require [clojure.string :as str]
            [malli.json-schema :as mjs]
            [manor.actions :as actions]
            [manor.mechanics.adjudication :as adjudication]
            [manor.prompt :as prompt]
            [manor.prompts :as prompts]))

(def answer-schema
  [:map
   [:allowed :boolean]
   [:reason {:optional true} [:string {:min 1 :max 300}]]])

(defn check-answer
  "Require a reason for a refusal; an allowed plan needs none."
  [raw]
  (let [{:keys [args error]} (actions/decode-args {:args answer-schema} raw)]
    (cond
      error {:error error}
      (and (false? (:allowed args)) (str/blank? (:reason args)))
      {:error "A refused plan needs a short reason, addressed to the architect, saying how to redraw it."}
      :else args)))

(defn- floor-name [floor] (if (keyword? floor) (name floor) floor))

(defn proposal
  "What the judge sees: the requested room and the house it joins.
  `house` is building/draft-args's house: [{:id :name :floor :kind :connects-to}]."
  [world {:keys [request house]}]
  (let [rooms (into {} (map (juxt :id identity) house))]
    {:setting (get-in world [:state :setting])
     :plan (-> (select-keys request [:name :floor :desc :size])
               (update :floor floor-name)
               (assoc :doors-to (mapv #(let [r (rooms %)]
                                         {:id % :name (:name r) :floor (floor-name (:floor r)) :kind (some-> (:kind r) name)})
                                      (:connects-to request))))
     :house (mapv #(-> (select-keys % [:id :name :connects-to])
                       (assoc :floor (floor-name (:floor %)) :kind (some-> (:kind %) name)))
                  house)}))

(defn request
  "The judge's request about a plan: `args` is {:request :house}, as
  building/draft-args makes them."
  [world _actor args _events]
  {:messages [{:role "system" :content (prompts/render world "judges/plan-check.md" {})}
              {:role "user" :content (prompt/->json (proposal world args))}]
   :tools [{:type "function"
            :function {:name "check-plan"
                       :description (prompts/render world "judges/tools/check-plan.md" {})
                       :parameters (mjs/transform answer-schema)}}]
   :ctx {:request (:request args)}
   :check #(adjudication/answer "check-plan" % check-answer)})

(def adjudicators
  {:building/plan-check
   {:request request
    ;; Mock plans are allowed. Tests supply refusals as explicit verdicts;
    ;; prose is never classified by keyword or regex heuristics.
    :mock (constantly {:tool :check-plan :args {:allowed true}})}})
