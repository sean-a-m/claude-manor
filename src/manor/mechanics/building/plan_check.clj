(ns manor.mechanics.building.plan-check
  "The plan check: a light judge of `draw-plans`, before the architect's
  server drafts anything. A plan is a scheme of one or more new rooms, each
  joined by doors to rooms of the house or earlier rooms of the scheme, so
  the check refuses only what those rooms can't physically be: one room
  described as several (a kitchen with a bedroom over it), a change to rooms
  that already stand, or a door to a room on another floor with no way up or
  down. It allows the unwise, the ugly and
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

(defn proposal
  "What the judge sees: the scheme's rooms and the house they join. `args` is
  building/check-args's {:rooms :house}; a room's `doors-to` names a house
  room by id, or an earlier room of the scheme by name."
  [world {:keys [rooms house]}]
  (let [by-id (into {} (map (juxt :id identity) house))]
    {:setting (get-in world [:state :setting])
     :rooms (mapv (fn [room]
                    (-> (select-keys room [:name :floor :desc :size])
                        (update :floor floor-name)
                        (assoc :doors-to (mapv #(if-let [r (by-id %)]
                                                  {:id % :name (:name r) :floor (floor-name (:floor r)) :kind (some-> (:kind r) name)}
                                                  {:new-room %})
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
