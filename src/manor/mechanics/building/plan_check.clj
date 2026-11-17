(ns manor.mechanics.building.plan-check
  "The plan check: an adjudicator run on `draw-plans` before the architect's
  server drafts anything. A plan is a scheme of one or more new rooms, each
  joined by doors to rooms of the house or earlier rooms of the scheme. The
  judge sees the scheme's rooms and the house plan, with doors between
  floors marked by code, nothing private and no money, and answers
  `allowed`, with a reason when it refuses, which goes to the architect
  alone. What it allows is up to its instructions (judges/plan-check.md);
  code checks only the answer's shape."
  (:require [clojure.string :as str]
            [malli.json-schema :as mjs]
            [manor.actions :as actions]
            [manor.mechanics.adjudication :as adjudication]
            [manor.prompt :as prompt]
            [manor.prompts :as prompts]))

(def answer-schema
  [:map
   [:allowed :boolean]
   [:reason {:optional true} [:string {:min 1 :max 500}]]])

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

(defn- level
  "A floor's height for comparing doors: outside places are at ground level."
  [floor]
  (let [f (some-> floor floor-name)] (if (= "outside" f) "ground" f)))

(defn proposal
  "What the judge sees: the scheme's rooms and the house they join. `args` is
  building/check-args's {:rooms :house}; a room's `doors-to` names a house
  room by id, or an earlier room of the scheme by name. A door between
  rooms on different floors (outside counting as ground) is marked
  `:between-floors`, a structural fact the judge needn't work out."
  [world {:keys [rooms house]}]
  (let [by-id (into {} (map (juxt :id identity) house))
        by-name (into {} (map (juxt (comp str/lower-case str/trim :name) identity) rooms))]
    {:setting (get-in world [:state :setting])
     :rooms (mapv (fn [room]
                    (-> (select-keys room [:name :floor :desc :size])
                        (update :floor floor-name)
                        (assoc :doors-to
                               (mapv #(let [r (by-id %)
                                            other (or r (by-name (str/lower-case (str/trim %))))
                                            door (if r
                                                   {:id % :name (:name r) :floor (floor-name (:floor r)) :kind (some-> (:kind r) name)}
                                                   {:new-room % :floor (some-> (:floor other) floor-name)})]
                                        (cond-> door
                                          (and other (not= (level (:floor room)) (level (:floor other))))
                                          (assoc :between-floors true)))
                                     (:connects-to room)))))
                  rooms)
     :house (mapv #(-> (select-keys % [:id :name :connects-to])
                       (assoc :floor (floor-name (:floor %)) :kind (some-> (:kind %) name)))
                  house)}))

(defn request
  "The judge's request about a scheme: `args` is building/check-args's {:rooms :house}."
  [world _actor args _events]
  {:messages [{:role "system" :content (prompts/render world "judges/plan-check.md" {})}
              {:role "user" :content (prompt/->json (proposal world args))}]
   :tools [{:type "function"
            :function {:name "check-plan"
                       :description (prompts/render world "judges/tools/check-plan.md" {})
                       :parameters (mjs/transform answer-schema)}}]
   :ctx {:rooms (:rooms args)}
   :check #(adjudication/answer "check-plan" % check-answer)})

(def adjudicators
  {:building/plan-check
   {:request request
    ;; Mock plans are allowed. Tests supply refusals as explicit verdicts;
    ;; prose is never classified by keyword or regex heuristics.
    :mock (constantly {:tool :check-plan :args {:allowed true}})
    :failure-reply "The plans could not be checked; nothing was drawn. Try again."}})
