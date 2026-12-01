(ns manor.judging.activity-check
  "Admission to a timed activity, before any job or occupation starts: an
  adjudicator run on `spend-time` and `work-on` (the actions' :admission).
  The judge sees the proposal and the actor's room (`room`), and answers
  `allowed`, with a corrective reason when it refuses, which goes back to
  the actor as the rejection. What it allows is up to its instructions
  (judges/activity-check.md); code checks only the answer's shape."
  (:require [clojure.string :as str]
            [malli.json-schema :as mjs]
            [manor.actions :as actions]
            [manor.format :as fmt]
            [manor.adjudication :as adjudication]
            [manor.core.between :as between]
            [manor.core.items :as items]
            [manor.judging.scene :as item-judge]
            [manor.core.items.work :as item-work]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def answer-schema
  [:map
   [:allowed :boolean]
   [:reason {:optional true} [:string {:min 1 :max 300}]]])

(defn check-answer
  "Require a corrective reason for rejection; accepted activities need none."
  [raw]
  (let [{:keys [args error]} (actions/decode-args {:args answer-schema} raw)]
    (cond
      error {:error error}
      (and (false? (:allowed args)) (str/blank? (:reason args)))
      {:error "A rejected activity needs a short reason explaining what to do instead."}
      :else args)))

(defn- people-json
  "The other people at `place`, the dead among them, by name as the actor
  sees them."
  [world actor place]
  (mapv #(hash-map :name (:name (w/agent world %)))
        (sort (into (disj (space/present world place) actor) (physical/dead-at world place)))))

(defn room
  "What the check sees of `actor`'s place, the room as they could see it and
  nothing of other rooms: the place's name, description, detail and aspects;
  the things lying loose here; every container here with its aspects (its
  `stock` and `lacking`) and all it holds, closed ones too, as the judges see
  them (decision C6); what the actor carries; and the other people here.
  The place's `between`, what lies between it and other places
  (manor.core.between), is part of it, so a door can be worked on; a place
  with none has no key."
  [world actor]
  (let [place (space/location-of world actor)
        loose (remove :container (items/by-name (items/items-at world place)))
        records (between/seen-from world place)]
    {:place (cond-> (select-keys (space/location world place) [:id :name :desc :detail :aspects])
              (seq records) (assoc :between records))
     :loose (item-judge/judged-json loose)
     :containers (item-judge/containers-json place (items/containers-at world place))
     :carrying (item-judge/judged-json (item-work/carried-things world {:actor actor :place place}))
     :people (people-json world actor place)}))

(defn request
  "The proposal and the actor's room (`room`), and nothing else: no
  history, other rooms or private state. The system message and tool come
  first, so they are cached."
  [world actor {:keys [doing]} _events]
  {:messages [{:role "system" :content (prompts/render world "judges/activity-check.md" {})}
              {:role "user" :content (fmt/->json (merge {:doing doing} (room world actor)))}]
   :tools [{:type "function"
            :function {:name "check-activity"
                       :description (prompts/render world "judges/tools/check-activity.md" {})
                       :parameters (mjs/transform answer-schema)}}]
   :ctx {:doing doing}
   :check #(adjudication/answer "check-activity" % check-answer)})

(def adjudicators
  {:items/activity-check
   {:request request
    ;; Scripted mock activities are accepted. Tests supply explicit verdicts;
    ;; prose is never classified by keyword or regex heuristics.
    :mock (constantly {:tool :check-activity :args {:allowed true}})
    :failure-reply "The activity check failed; no work has started. Choose another action or try again later."}})
