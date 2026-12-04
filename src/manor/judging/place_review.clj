(ns manor.judging.place-review
  "The place reviewer: after a work changes a place (a :works/done there,
  or one moving a thing out of it or into it), or when the operator asks for
  one (`review-requested`), a narrow call looks at the place's description, detail
  and aspects beside the things now there and the works just done, and
  rewrites what has become false or repeats what the things say. It never
  changes items: their text is left to the judges of the work done on
  them. Nobody in the world sees it happen; its events are seen by nobody and
  reduced in manor.core.items. See docs/archived/descriptions-design.md."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [malli.json-schema :as mjs]
            [manor.actions :as a]
            [manor.adjudication :as adjudication]
            [manor.core.items :as items]
            [manor.judging.scene :as item-judge]
            [manor.judging.scene.verdict :as scene-verdict]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as n]
            [manor.prompts :as prompts]))

(def max-things
  "At most this many things lying at the place are shown to the reviewer."
  24)

(def max-works
  "At most this many recent works at the place are shown to the reviewer."
  6)

;; ---------------------------------------------------------------------------
;; Which places are due

(defn enabled?
  "Does `scenario` review places: it has items, and not :items :place-review? false?"
  [scenario]
  (boolean (and (:items scenario) (not (false? (get-in scenario [:items :place-review?]))))))

(defn- work-places
  "The places a :works/done event changed: where the work was done, and
  where its thing was brought from. An alter of the place itself
  (:place-alter?, manor.features.works) was judged as the thing altered,
  so its place isn't reviewed again."
  [{:keys [data]}]
  (distinct (remove nil? [(when-not (:place-alter? data) (:place data)) (:from data)])))

(defn- relevant?
  [e]
  (#{:works/done :items/place-review-requested} (:type e)))

(defn- unreviewed
  "The events after the last one reviewed (the world's
  :places-reviewed-through, an event id), at most from the round before
  this one: reviews run every round, so nothing older is left unreviewed.
  Only the record's tail is read."
  [world events]
  (let [after (or (:places-reviewed-through world) 0)
        since (dec (:round world))]
    (reverse (take-while #(and (> (:id %) after) (>= (:round %) since))
                         (if (vector? events) (rseq events) (reverse events))))))

(defn due
  "The places due for review among `events` not yet reviewed (see
  `unreviewed`): those a work changed, and those a review was asked for, each
  once, in the order they came, with the work and request events that made
  each due. Places that no longer exist are left out."
  [world events]
  (let [relevant (filter relevant? (unreviewed world events))
        reasons (for [e relevant
                      place (if (= :works/done (:type e)) (work-places e) [(get-in e [:data :place])])
                      :when (space/location world place)]
                  [place e])]
    (reduce (fn [m [place e]] (update m place (fnil conj []) e)) (array-map) reasons)))

(defn last-relevant-id
  "The id of the last unreviewed event that could make a place due, or nil
  when there is none."
  [world events]
  (:id (last (filter relevant? (unreviewed world events)))))

;; ---------------------------------------------------------------------------
;; The request

(def answer-schema
  [:map
   [:desc {:optional true} [:string {:min 1 :max items/max-desc}]]
   [:detail {:optional true} [:string {:max items/max-detail}]]
   [:changes {:optional true} [:vector [:map [:aspect :string] [:value scene-verdict/aspect-value]]]]
   [:summary [:string {:min 1 :max items/max-summary}]]])

(defn- review-tool [world]
  {:type "function"
   :function {:name "review_place"
              :description (prompts/render world "judges/tools/review-place.md" {})
              :parameters (mjs/transform answer-schema)}})

(defn- thing-json [it]
  (cond-> (select-keys it [:id :name :desc :aspects])
    (:fixed? it) (assoc :fixed true)
    (:in it) (assoc :in (:in it))))

(defn- reason-text
  "What made the place due, for the reviewer: a work's line, or a request
  for a review."
  [world event]
  (if (= :items/place-review-requested (:type event))
    (str "A review was asked for" (when-let [why (get-in event [:data :why])] (str ": " why)))
    (n/describe event (n/names world))))

(defn- named-ids
  "The ids of the things the `reasons` (works done) put in, moved, removed
  or left behind."
  [reasons]
  (set (mapcat (fn [{:keys [data]}] (concat [(get-in data [:item :id]) (:target data)] (:left data))) reasons)))

(defn public-world
  "The world the reviewer is shown for `place`: without any hidden subject
  (manor.knowledge/conceal), so a description everyone reads never reveals
  a hidden room or thing. A hidden `place` itself stays, so works there are
  still reviewed, without the hidden things in it."
  [world place]
  (reduce knowledge/conceal world
          (sort (remove #{[:location place]} (keys (:hidden world))))))

(defn things-shown
  "The things lying at `place` the reviewer sees: those the works named
  first, then the rest, at most `max-things`."
  [world place reasons]
  (let [named (named-ids reasons)
        here (items/visible-at world place)]
    (vec (take max-things (concat (filter #(named (:id %)) here) (remove #(named (:id %)) here))))))

(defn- names-concealed?
  "Does `event` name a subject `public` (see `public-world`) concealed?"
  [public event]
  (boolean (some (set (:concealed public)) (knowledge/subjects event))))

(defn request
  "The reviewer's request for `place`, with the `reasons` (events) that made
  it due, built on `public-world`: no hidden thing is shown, and a reason
  that names one (manor.knowledge/subjects) is left out of what happened."
  [world place reasons]
  (let [world (public-world world place)
        loc (space/location world place)
        told (remove #(names-concealed? world %) reasons)]
    {:tools [(review-tool world)]
     :messages [{:role "system"
                 :content (prompts/render world "judges/place-review.md"
                                          {:advised-aspect items/advised-aspect :max-aspects items/max-aspects
                                           :max-desc items/max-desc :max-detail items/max-detail})}
                {:role "user"
                 :content (str "## The place\n```json\n"
                               (json/write-value-as-string
                                {:place (select-keys loc [:id :name :desc :detail :aspects])
                                 :things (mapv thing-json (things-shown world place reasons))
                                 :what_happened (mapv #(reason-text world %) (take-last max-works told))}
                                item-judge/pretty)
                               "\n```\n\nCall `review_place` now.")}]}))

;; ---------------------------------------------------------------------------
;; The answer

(defn- aspects-after [aspects changes]
  (reduce (fn [m {:keys [aspect to]}] (if to (assoc m aspect to) (dissoc m aspect))) (or aspects {}) changes))

(defn checked
  "The reviewer's answer for `place` as {:desc? :detail? :changes :summary},
  leaving out what doesn't change, or {:error reason}. An empty detail
  removes it."
  [world place {:keys [desc detail changes summary]}]
  (let [loc (space/location world place)
        cs (vals (into (array-map) (for [{:keys [aspect value]} changes]
                                     [(a/kebab-key aspect) {:aspect (a/kebab-key aspect) :to (when-not (str/blank? value) value)}])))
        after (aspects-after (:aspects loc) cs)
        desc (some-> desc str/trim not-empty)
        detail (some-> detail str/trim)]
    (cond
      (some #(not (items/aspect-key? (:aspect %))) cs)
      "an aspect's key is lower-case letters and hyphens, at most 24 characters, starting with a letter"
      (some #(and (:to %) (items/container-aspects (:aspect %))) cs)
      (items/container-aspects-problem "the place" (select-keys after items/container-aspects))
      (> (count (items/counted-aspects after)) items/max-aspects)
      (str "the place would have " (count (items/counted-aspects after)) " aspects; it has at most " items/max-aspects
           ", not counting amount: remove one with the value \"\"")
      :else
      (cond-> {:summary summary
               :changes (vec (for [{:keys [aspect to]} cs
                                   :let [from (get-in loc [:aspects aspect])]
                                   :when (not= from to)]
                               {:place place :aspect aspect :from from :to to}))}
        (and desc (not= desc (:desc loc))) (assoc :desc desc)
        (and (some? detail) (not= (not-empty detail) (:detail loc))) (assoc :detail detail)))))

(defn review-check
  "Check a `review_place` response for `place`."
  [world place response]
  (adjudication/answer "review_place" response
                       (fn [raw]
                         (let [{:keys [args error]} (a/decode-args {:args answer-schema} raw)]
                           (if error {:error error} (let [v (checked world place args)] (if (string? v) {:error v} v)))))))

(defn reviewed
  "The event of a checked review, seen by nobody: its summary, the aspects it
  changed, and the place's new desc and detail with the old ones under :was."
  [world place verdict]
  (let [loc (space/location world place)]
    {:type :items/place-reviewed :visible-to :operator
     :data (cond-> {:place place :summary (:summary verdict) :changes (:changes verdict)}
             (:desc verdict) (assoc :desc (:desc verdict))
             (contains? verdict :detail) (assoc :detail (:detail verdict))
             (or (:desc verdict) (contains? verdict :detail))
             (assoc :was (cond-> {}
                           (:desc verdict) (assoc :desc (:desc loc))
                           (contains? verdict :detail) (assoc :detail (:detail loc)))))}))

(defn mock-review
  "For mock runs: the place is left as it is."
  [_]
  {:tool :review_place :args {:summary "The place's description still holds."}})

;; ---------------------------------------------------------------------------
;; Asking for a review (the operator's, between rounds)

(defn review-problem
  "Why `place` can't be reviewed, or nil."
  [world place]
  (when-not (space/location world place) (str "there is no location " place)))

(defn review-requested
  "Event: a review of `place` is asked for, with an optional `why`, done as
  the next round starts."
  [place why]
  {:type :items/place-review-requested :visible-to :operator
   :data (cond-> {:place place} (not (str/blank? why)) (assoc :why why))})
