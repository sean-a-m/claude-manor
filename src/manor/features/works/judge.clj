(ns manor.features.works.judge
  "The works judge's planning call (docs/fixtures-design.md 5.2): what a
  `plan-work` request means as a work plan. One checked narrow call, built
  like the trade judge: it sees the setting's period and money guidance, the
  planner (name, position), the place (name, desc, aspects, the things there
  by name), the target in full, the household's positions, and the request as data. It answers {refused} or a plan. Code
  checks only the answer's structure: amounts, lengths, an item for a
  fabricate, an alter of a thing and an install with no target
  (`needs-item?`; a name only for a new thing, since an alter never renames
  its thing), the place's aspects (and optionally its desc and detail) for
  an alter of the place itself (`place-alter?`), a fate for remove, and exactly `max-phases` phases, each of
  `min-phase-minutes` to `max-phase-minutes` in steps of `phase-step`."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [malli.json-schema :as mjs]
            [manor.actions :as a]
            [manor.adjudication :as adjudication]
            [manor.core.arrivals :as arrivals]
            [manor.core.items :as items]
            [manor.money :as money]
            [manor.core.space :as space]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def max-request 300)
(def max-summary 300)
(def max-who 300)
(def max-doing 200)
;; The trade a plan names when it wants a tradesperson, a short description to
;; pass to `recommend`'s `wanted` (manor.features.contacts.judge/max-wanted).
(def max-trade 80)
;; For now a work has exactly one phase (decision 7), of half an hour to two
;; hours in half hours, as the judge thinks the work needs.
(def max-phases 1)
(def min-phase-minutes 30)
(def max-phase-minutes 120)
(def phase-step 30)
;; The most a work may be estimated at, in whole authored units (£500).
(def max-estimate-authored 500)
;; How long a work done away may keep its worker off the map: as far ahead as
;; anyone taking leave may say they'll be back (docs/archived/works-away-design.md 5.4).
(def max-away-days arrivals/max-return-days)
(def away-kinds #{"fabricate" "alter"})

(defn max-estimate
  "The most an estimate may be, in the setting's smallest unit."
  [world]
  (money/authored->units (money/spec world) max-estimate-authored))

(defn- text [n] [:string {:min 1 :max n}])

(def item-schema
  "The thing a work makes (an untargeted install, a fabricate), or the
  thing an alter leaves, as planned. Only a new thing has a name
  (`new-thing?`): an alter keeps its thing's."
  [:map
   [:name {:optional true} (text items/max-name)]
   [:desc (text items/max-desc)]
   ;; value lengths are checked by items/aspects-problem
   [:aspects {:optional true} [:map-of :keyword :string]]])

(def answer-schema
  [:map
   [:refused {:optional true} (text 300)]
   [:summary {:optional true} (text max-summary)]
   [:who {:optional true} (text max-who)]
   [:household {:optional true} :boolean]
   [:trade {:optional true} (text max-trade)]
   [:item {:optional true} item-schema]
   ;; An alter with no target works on the place itself: its aspects after the
   ;; work (value lengths are checked by items/aspects-problem), and its desc
   ;; and detail as they'll read, only where the work makes them false.
   [:place-aspects {:optional true} [:map-of :keyword :string]]
   [:place-desc {:optional true} (text items/max-desc)]
   [:place-detail {:optional true} (text items/max-detail)]
   [:fate {:optional true} (text items/max-aspect)]
   [:estimate {:optional true} [:int {:min 0}]]
   [:materials {:optional true} [:int {:min 0}]]
   [:away {:optional true} :boolean]
   [:away-days {:optional true} :int]
   [:phases {:optional true} [:vector [:map [:doing (text max-doing)] [:minutes :int]]]]])

(defn instructions [world]
  (prompts/render world "judges/works.md"
                  {:min-phase-minutes min-phase-minutes :max-phase-minutes max-phase-minutes
                   :phase-step phase-step :max-phases max-phases :max-away-days max-away-days
                   :max-desc items/max-desc :max-detail items/max-detail
                   :max-estimate (money/display (money/spec world) (max-estimate world))
                   :money (prompts/render world "money-pricing.md" {})}))

;; ---------------------------------------------------------------------------
;; What the judge sees

(defn- title [world role] (get-in world [:state :positions role :title] (some-> role name)))

(defn planner
  "The planner as the judge sees them: name and position."
  [world actor]
  (let [a (w/agent world actor)]
    (cond-> {:name (:name a)}
      (title world (:role a)) (assoc :position (title world (:role a))))))

(defn place-view
  "The place: name, desc, detail, aspects and the things lying there, by
  name. For an alter with no target it is the thing worked on."
  [world place]
  (let [l (space/location world place)]
    (cond-> {:name (:name l place)}
      (:desc l) (assoc :desc (:desc l))
      (:detail l) (assoc :detail (:detail l))
      (seq (:aspects l)) (assoc :aspects (:aspects l))
      true (assoc :things (mapv :name (items/by-name (items/items-at world place)))))))

(defn household-positions
  "The titles of the positions the household's people hold."
  [world]
  (vec (distinct (keep #(title world (:position %))
                       (filter #(= "household" (:household %)) (vals (get-in world [:state :posts])))))))

(defn plan-place
  "Where a work `actor` plans with `args` is done. An alter or removal of a
  thing is done where the thing lies; anything else in `place` when the
  planner names one, otherwise where they stand. The planner needn't be
  there: planning takes no time and only starts the work off
  (docs/fixtures-design.md)."
  [world actor {:keys [kind target place]}]
  (if (and target (#{"alter" "remove"} kind))
    (some->> (items/item world target) (items/place-of world))
    (or (not-empty place) (space/location-of world actor))))

(defn input
  "The judge's user message for `actor`'s `args`, at the work's place
  (`plan-place`). A targeted install's target says where it lies now
  (`from`), since it's brought from there."
  [world actor {:keys [kind request target] :as args}]
  (let [place (plan-place world actor args)
        it (some->> target (items/item world))
        from (when (and it (= "install" kind)) (items/place-of world it))]
    (cond-> {:kind kind :request request
             :planner (planner world actor)
             :place (place-view world place)
             :household-positions (household-positions world)}
      it (assoc :target (cond-> (select-keys it [:name :desc :aspects :fixed?])
                          (and from (not= from place)) (assoc :from (:name (space/location world from) from)))))))

;; ---------------------------------------------------------------------------
;; The checked answer

(defn- parsed [raw]
  (let [m (cond (map? raw) raw
                (str/blank? raw) {}
                :else (json/read-value raw json/keyword-keys-object-mapper))]
    (cond-> m (map? (:item m)) (update :item update-keys a/kebab-key))))

(defn- phases-problem [phases]
  (cond (not= max-phases (count phases)) (str "give exactly " max-phases " phase in phases")
        (some #(not (and (int? (:minutes %)) (<= min-phase-minutes (:minutes %) max-phase-minutes)
                         (zero? (mod (:minutes %) phase-step))))
              phases)
        (str "each phase takes " min-phase-minutes " to " max-phase-minutes " minutes, in steps of " phase-step)
        (some #(str/blank? (:doing %)) phases) "each phase needs doing, what the worker does"))

(defn place-alter?
  "Is a plan of `kind` with no `target` an alter of the place itself (its
  doors, walls, floors, roof, windows)?"
  [kind target?]
  (and (= "alter" kind) (not target?)))

(defn needs-item?
  "Does a plan of `kind` give `item`: a fabricate, an alter of a thing, and
  an install with no `target` (one with a target fits that thing instead)?
  An alter of the place gives `place-aspects` instead."
  [kind target?]
  (or (= "fabricate" kind) (and (= "alter" kind) target?) (and (= "install" kind) (not target?))))

(defn new-thing?
  "Does a plan of `kind` make a new thing, whose `item` needs a name: a
  fabricate or an install with no `target`? An alter's item has none: the
  thing keeps its name."
  [kind target?]
  (or (= "fabricate" kind) (and (= "install" kind) (not target?))))

(defn- away-problem
  "Why a plan's `away` and `away-days` aren't well formed for `kind`, or
  nil: only a fabricate or an alter of a thing may be away, and then for 1
  to `max-away-days` days."
  [kind target? {:keys [away away-days]}]
  (cond (and (some? away) (not (away-kinds kind))) "only a fabricate or an alter is done away; leave away and away-days out"
        (and away (place-alter? kind target?)) "work on the place itself is done here, never away; leave away and away-days out"
        (and (not away) (some? away-days)) "give away-days only with away true"
        (and away (not (and (int? away-days) (<= 1 away-days max-away-days))))
        (str "a work done away needs away-days, from 1 to " max-away-days)))

(defn- place-aspects-problem
  "Why an alter of the place's `place-aspects` won't do, or nil: at least
  one, well formed."
  [place-aspects]
  (cond (empty? place-aspects) "an alter with no target works on the place itself: give place-aspects, the place's aspects after the work"
        (items/aspects-problem place-aspects) (str "place-aspects: " (items/aspects-problem place-aspects))))

(defn- item-aspects-problem
  "Why a plan's `item` aspects won't do for `kind`, or nil: never `stock`
  or `lacking` (an alter keeps a container's as they are, and a new thing
  is no container), and an alter's, with the `kept` aspects its target
  will keep (its stock and lacking), at most items/max-aspects, never
  counting `amount` (items/counted-aspects)."
  [kind aspects kept]
  (let [ks (set (keys (items/counted-aspects aspects)))]
    (cond
      (some ks items/container-aspects)
      (if (= "alter" kind)
        "leave stock and lacking out of item's aspects: they say what the thing holds, and a work keeps them as they are"
        "leave stock and lacking out of item's aspects: a new thing holds nothing yet")
      (and (= "alter" kind) (> (+ (count ks) kept) items/max-aspects))
      (str "the thing keeps its " kept " aspect" (when (not= 1 kept) "s") " of what it holds (stock, lacking), so item may have at most "
           (- items/max-aspects kept) " aspects; not " (count ks)))))

(defn plan-problem
  "Why the plan `p` for `kind` (on a target if `target?`) isn't well
  formed, or nil. `kept` is how many aspects an alter's target keeps as
  they are (its stock and lacking)."
  ([world kind target? p] (plan-problem world kind target? p 0))
  ([world kind target? {:keys [summary who household trade item fate estimate materials phases place-aspects] :as p} kept]
  (cond (some str/blank? [summary who]) "a plan needs a summary and who"
        (away-problem kind target? p) (away-problem kind target? p)
        (not (boolean? household)) "a plan needs household: true if the household's own people can do it, false if it wants a tradesperson"
        (and (false? household) (str/blank? trade)) "a plan with household false needs trade, the trade it wants (\"gas fitter\")"
        (not (and (int? estimate) (int? materials))) "a plan needs estimate and materials, whole numbers"
        (> materials estimate) "materials can't be more than the estimate, which includes them"
        (> estimate (max-estimate world)) (str "the estimate is at most " (max-estimate world))
        (and (needs-item? kind target?) (nil? item)) (str (if (= "fabricate" kind) "a " "an ") kind " needs item, the thing as it will be")
        (and (needs-item? kind target?) (str/blank? (:desc item))) "item needs a desc"
        (and (new-thing? kind target?) (str/blank? (:name item))) "item needs a name, what the new thing is"
        (and (needs-item? kind target?) (:aspects item) (items/aspects-problem (:aspects item)))
        (str "item: " (items/aspects-problem (:aspects item)))
        (and (needs-item? kind target?) (item-aspects-problem kind (update-keys (:aspects item) a/kebab-key) kept))
        (item-aspects-problem kind (update-keys (:aspects item) a/kebab-key) kept)
        (and (place-alter? kind target?) (some #(contains? (update-keys place-aspects a/kebab-key) %) items/container-aspects))
        "leave stock and lacking out of place-aspects: a place isn't a container"
        (and (place-alter? kind target?) (place-aspects-problem (some-> place-aspects (update-keys a/kebab-key))))
        (place-aspects-problem (update-keys place-aspects a/kebab-key))
        (and (= "remove" kind) (str/blank? fate)) "a remove needs fate, what becomes of the thing"
        :else (phases-problem phases))))

(defn- trimmed [v] (if (string? v) (str/trim v) v))

(defn place-text
  "An alter of the place's new `place-desc` and `place-detail` in `m`,
  trimmed, the blank ones left out."
  [m]
  (into {} (keep (fn [k] (when-let [v (some-> (get m k) str/trim not-empty)] [k v]))) [:place-desc :place-detail]))

(defn- plan-of
  "The parts of a checked plan that `kind` (on a target if `target?`) uses."
  [kind target? args]
  (cond-> (select-keys args [:summary :who :household :estimate :materials])
    true (update-vals trimmed)
    (false? (:household args)) (assoc :trade (str/trim (:trade args)))
    true (assoc :phases (mapv #(-> % (select-keys [:doing :minutes]) (update :doing str/trim)) (:phases args)))
    (needs-item? kind target?) (assoc :item (-> (:item args)
                                                (select-keys (if (new-thing? kind target?) [:name :desc :aspects] [:desc :aspects]))
                                                (update-vals trimmed)
                                                (cond-> (empty? (:aspects (:item args))) (dissoc :aspects))))
    (place-alter? kind target?) (-> (assoc :place-aspects (-> (:place-aspects args) (update-keys a/kebab-key) (update-vals str/trim)))
                                    (merge (place-text args)))
    (= "remove" kind) (assoc :fate (str/trim (:fate args)))
    (:away args) (assoc :away? true :away-days (:away-days args))))

(defn check-answer
  "The judge's answer for `kind` (on a target if `target?`): {:refused
  reason}, {:plan plan}, or {:error why}. A targeted install's `item`, if
  given, is dropped: it fits the thing as it is; so is `item` for an alter
  of the place, an alter's item's `name` (it keeps its thing's), and
  `place-aspects`, `place-desc` and `place-detail` for anything else."
  ([world kind raw] (check-answer world kind false raw))
  ([world kind target? raw] (check-answer world kind target? raw 0))
  ([world kind target? raw kept]
   (let [{:keys [args error]} (try (a/decode-args {:args answer-schema} (parsed raw))
                                   (catch Exception e {:error (str "could not parse arguments: " (ex-message e))}))]
     (cond error {:error error}
           (contains? args :refused) (if (str/blank? (:refused args))
                                       {:error "refused needs a reason"}
                                       {:refused (str/trim (:refused args))})
           :else (if-let [problem (plan-problem world kind target? args kept)]
                   {:error problem}
                   {:plan (plan-of kind target? args)})))))

(defn kept-count
  "How many aspects the thing `target` keeps through a work as they are:
  its stock and lacking (items/container-aspects); 0 without a target."
  [world target]
  (count (select-keys (:aspects (some->> target (items/item world))) items/container-aspects)))

(defn request
  "The judge's request for `actor`'s `plan-work` `args`."
  [world actor args]
  (let [in (input world actor args)]
    {:messages [{:role "system" :content (instructions world)}
                {:role "user" :content (json/write-value-as-string in)}]
     :tools [{:type "function"
              :function {:name "work_plan"
                         :description (prompts/render world "judges/tools/work-plan.md" {})
                         :parameters (mjs/transform answer-schema)}}]
     :ctx {:world world :input in}
     :check #(adjudication/answer "work_plan" %
                                  (fn [raw] (check-answer world (:kind args) (some? (:target args)) raw
                                                          (kept-count world (:target args)))))}))

;; ---------------------------------------------------------------------------
;; The mock, for --mock runs and tests

(def ^:private mock-trades
  "The trade the mock wants for each kind that isn't household work."
  {"install" "gas fitter" "fabricate" "carpenter" "alter" "upholsterer"})

(defn mock-judge
  "A stand-in judge: it plans a remove as household work, and an
  install, a fabricate or an alter as a tradesperson's (a gas fitter, a
  carpenter, an upholsterer), for the request's own words, costing nothing
  but a tradesperson's materials (480 in the smallest unit, £2 in
  England). An untargeted install makes a \"New fitting\", a fabricate a
  \"New piece\", and an alter gives its thing a new desc; an
  alter with no target gives the place a `work` aspect of the request; a
  targeted install gives no item. It never plans a work away. It refuses a request that starts with
  \"refuse\"."
  [{:keys [input]}]
  (let [{:keys [kind request target]} input
        what (or (:name target) request)
        trade (mock-trades kind)]
    {:tool :work_plan
     :args (if (str/starts-with? (str/lower-case request) "refuse")
             {:refused "That is not a work: use spend-time for it."}
             (cond-> {:summary (case kind
                                 "install" (if target (str "Fit the " what " here.") (str "Install " request "."))
                                 "fabricate" (str "Make " request " here.")
                                 "alter" (if target (str "Alter the " what ": " request ".") (str "Alter the place itself: " request "."))
                                 (str "Remove the " what "."))
                      :who (if trade
                             (str "A " trade "; anyone else is likely to botch it.")
                             "A strong servant of the household; no tradesman needed.")
                      :household (nil? trade)
                      :estimate (if trade 480 0)
                      :materials (if trade 480 0)
                      :phases [{:doing (str "working at it: " request) :minutes max-phase-minutes}]}
               trade (assoc :trade trade)
               (and (= "install" kind) (nil? target)) (assoc :item {:name "New fitting" :desc (str "Newly put in: " request)})
               (= "fabricate" kind) (assoc :item {:name "New piece" :desc (str "Newly made: " request)})
               (and (= "alter" kind) target) (assoc :item {:desc (str "Newly altered: " request)})
               (and (= "alter" kind) (nil? target))
               (assoc :place-aspects {:work (let [s (str "newly done: " request)] (subs s 0 (min (count s) items/max-aspect)))})
               (= "remove" kind) (assoc :fate "carted away")))}))

(def adjudicators
  {:works/plan {:request (fn [world actor args _] (request world actor args)) :mock mock-judge}})
