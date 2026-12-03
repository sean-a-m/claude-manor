(ns manor.core.relations
  "Relations: numeric interpersonal axes and belief notes (docs/relations-jev-design.md).

  Opt-in with a scenario `:relations` entry (`true`, `{}`, or a map overriding
  `:axes`, `:axis-order`, or `:tuning` on top of the setting pack's
  `relations.edn` / `resources/relations.edn`).

  World shape, on the holder:
    :relations {\"fuca-shuying\" {:scores {:warmth -5.0 :trust -6.5 :respect 3.0}
                                  :bands  {:warmth :low  :trust :very-low :respect :high}}}

  Only non-neutral bands are rendered into the holder's prompt as belief notes
  (`prompt-section`), via templates under `resources/prompts/relations/<axis>/<band>.md`.
  Its event, `:person/relations-changed`, is GM-only and self-contained for pure
  replay (no config lookup in the reducer)."
  (:require [clojure.string :as str]
            [malli.core :as m]
            [malli.error :as me]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.settings :as settings]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; Configuration & axis accessors

(defn config
  "Effective relations configuration for `world` given the scenario's
  `:relations` value (`scenario-relations`). Returns nil when relations are
  disabled (nil or false). Merges the setting pack's `:relations` with any
  map overrides (`:axes`, `:axis-order`, `:tuning`) from `scenario-relations`."
  [world scenario-relations]
  (when scenario-relations
    (let [base (:relations (settings/pack world))]
      (if (map? scenario-relations)
        (let [merged (cond-> base
                       (:axes scenario-relations)
                       (update :axes #(merge-with merge % (:axes scenario-relations)))
                       (:axis-order scenario-relations)
                       (assoc :axis-order (vec (:axis-order scenario-relations)))
                       (:tuning scenario-relations)
                       (update :tuning merge (:tuning scenario-relations)))]
          (if (:axis-order scenario-relations)
            merged
            (let [base-order (vec (:axis-order merged))
                  extra (remove (set base-order) (keys (:axes merged)))]
              (assoc merged :axis-order (into base-order extra)))))
        base))))

(defn axes
  "Map of axis keyword -> axis spec in `cfg`."
  [cfg]
  (:axes cfg))

(defn axis-order
  "Ordered vector of axis keywords in `cfg`."
  [cfg]
  (or (:axis-order cfg) (vec (keys (:axes cfg)))))

(defn axis-spec
  "Axis spec map for `axis` in `cfg`, or nil."
  [cfg axis]
  (get-in cfg [:axes axis]))

(defn default-score
  "Default numeric score for an axis `spec` (0.0 if unspecified)."
  [spec]
  (double (or (:default spec) 0.0)))

(defn default-band
  "Default band keyword for an axis `spec` (`:neutral` if unspecified)."
  [spec]
  (or (:default-band spec) :neutral))

;; ---------------------------------------------------------------------------
;; Pure modular score math

(defn- round2 [x]
  (let [r (/ (Math/round (* (double x) 100.0)) 100.0)]
    (if (zero? r) 0.0 r)))

(defn raw-delta
  "Center a Jev 5-level `:score` (`0.0..4.0`) at `0.0` (range `-2.0..+2.0`)."
  [jev-score]
  (- (double jev-score) 2.0))

(defn temperament-multiplier
  "Product of matching temperament multipliers for `temperament`
  (`{aspect level}`) on `axis` in direction `dir` (`:pos` or `:neg`), from
  `(get-in cfg [:tuning :temperament])`. Defaults to 1.0."
  [cfg temperament axis dir]
  (let [table (get-in cfg [:tuning :temperament])]
    (if (and (seq table) (seq temperament))
      (reduce (fn [acc [aspect level]]
                (* acc (double (get-in table [aspect level axis dir] 1.0))))
              1.0
              temperament)
      1.0)))

(defn- partition-bands
  "Split `spec`'s ordered `:bands` around `:neutral` into closest-first `:neg`
  and `:pos` vectors, plus signed rank lookup maps (`:neutral` = 0)."
  [{:keys [bands]}]
  (let [bs (vec bands)
        neutral-idx (or (first (keep-indexed (fn [i b] (when (= :neutral (:id b)) i)) bs)) 0)
        neg-bands (vec (reverse (subvec bs 0 neutral-idx)))
        pos-bands (vec (subvec bs (inc neutral-idx)))
        neutral-band (nth bs neutral-idx {:id :neutral})
        rank-pairs (concat [[0 neutral-band]]
                           (map-indexed (fn [i b] [(- (inc i)) b]) neg-bands)
                           (map-indexed (fn [i b] [(inc i) b]) pos-bands))]
    {:neg neg-bands
     :pos pos-bands
     :rank (into {} (map (fn [[r b]] [(:id b) r]) rank-pairs))
     :by-rank (into {} rank-pairs)}))

(defn- enter-rank-of
  "Signed band rank that `score` enters starting from `:neutral`."
  [{:keys [neg pos]} score]
  (let [s (double score)]
    (cond
      (pos? s)
      (or (last (for [[i b] (map-indexed vector pos)
                      :when (>= s (double (:enter b)))]
                  (inc i)))
          0)
      (neg? s)
      (or (last (for [[i b] (map-indexed vector neg)
                      :when (<= s (double (:enter b)))]
                  (- (inc i))))
          0)
      :else 0)))

(defn resolve-band
  "Resolve the band id for `score` on axis `spec` given `prev-band`, applying
  hysteresis (`:enter` moving away from `:neutral`, `:exit` retreating toward
  `:neutral`) and multi-band jumps on both `:bipolar` and `:unipolar` axes."
  [spec prev-band score]
  (let [s (double score)
        {:keys [neg pos rank by-rank] :as parts} (partition-bands spec)
        r-prev (get rank (or prev-band :neutral) 0)
        r-enter (enter-rank-of parts s)
        r-next
        (cond
          (zero? r-prev) r-enter
          (pos? r-prev)
          (cond
            (neg? s) r-enter
            (>= r-enter r-prev) r-enter
            :else (or (last (for [k (range 1 (inc r-prev))
                                  :let [b (nth pos (dec k))]
                                  :when (> s (double (:exit b)))]
                              k))
                      0))
          :else
          (cond
            (pos? s) r-enter
            (<= r-enter r-prev) r-enter
            :else (or (last (for [k (range 1 (inc (- r-prev)))
                                  :let [b (nth neg (dec k))]
                                  :when (< s (double (:exit b)))]
                              (- k)))
                      0)))]
    (:id (get by-rank r-next {:id :neutral}))))

(defn band-for
  "The band id for `score` on axis `spec` starting from `:neutral` (used for
  starting relations)."
  [spec score]
  (resolve-band spec :neutral score))

(defn step-score
  "Step a single `axis` score from `prev-score` / `prev-band` given `jev-score`
  (`0.0..4.0`) and `temperament`. Returns `{:score :band :delta :changed?}`."
  [cfg temperament axis prev-score prev-band jev-score]
  (let [spec (axis-spec cfg axis)
        prev (round2 (if (some? prev-score) prev-score (default-score spec)))
        p-band (or prev-band (default-band spec))
        raw (raw-delta jev-score)
        deadzone (double (get-in cfg [:tuning :deadzone] 0.45))]
    (if (< (abs raw) deadzone)
      {:score prev :band p-band :delta 0.0 :changed? false}
      (let [dir (if (neg? raw) :neg :pos)
            scale (double (get-in cfg [:tuning :step-scale] 1.6))
            asym (double (get-in spec [:asymmetry dir] 1.0))
            t-mult (temperament-multiplier cfg temperament axis dir)
            step (* raw scale asym t-mult)
            clamped (-> (+ prev step)
                        (max (double (:min spec)))
                        (min (double (:max spec))))
            next-score (round2 clamped)
            applied (round2 (- next-score prev))
            next-band (resolve-band spec p-band next-score)]
        {:score next-score
         :band next-band
         :delta applied
         :changed? (not= next-score prev)}))))

(defn apply-pair-scores
  "Compute `{:scores :bands :deltas :changed?}` for `perceiver` toward `target`
  in `world` from `axis->jev-score` (`{axis jev-score}`). Preserves existing
  scores and bands for untouched axes; `:deltas` contains only axes whose score
  changed."
  [cfg world perceiver target axis->jev-score]
  (let [agent (w/agent world perceiver)
        temperament (:temperament agent)
        existing (get-in agent [:relations target])
        ordered (filter #(and (axis-spec cfg %) (contains? axis->jev-score %))
                        (distinct (concat (axis-order cfg) (keys axis->jev-score))))]
    (reduce (fn [{:keys [scores bands deltas] :as acc} axis]
              (let [spec (axis-spec cfg axis)
                    prev-score (get scores axis (default-score spec))
                    prev-band (get bands axis (default-band spec))
                    {:keys [score band delta changed?]}
                    (step-score cfg temperament axis prev-score prev-band (get axis->jev-score axis))]
                (if changed?
                  {:scores (assoc scores axis score)
                   :bands (assoc bands axis band)
                   :deltas (assoc deltas axis delta)
                   :changed? true}
                  acc)))
            {:scores (or (:scores existing) {})
             :bands (or (:bands existing) {})
             :deltas {}
             :changed? false}
            ordered)))

;; ---------------------------------------------------------------------------
;; Validation & starting events

(def Starting
  "Starting `:relations` in a world file or `:init`: target id -> non-empty map
  of axis keyword -> numeric score."
  [:map-of :string [:map-of {:min 1} :keyword number?]])

(defn shape-problem
  "Why a starting `relations` isn't well formed (see `Starting`), readably,
  or nil. World files are checked this way, without a scenario or the cast."
  [relations]
  (when-let [e (m/explain Starting relations)]
    (pr-str {:relations (me/humanize e)})))

(defn problem
  "Why `id`'s starting `relations` won't do in `world` (the cast spawned)
  for effective config `cfg`, or nil: `cfg` present, well formed, targets are
  other people of the cast, every axis exists in `cfg`, and every score is
  within the axis's `[:min :max]` bounds."
  [cfg world id relations]
  (let [other? #(and (not= id %) (w/agent world %) (not= :gm (:role (w/agent world %))))]
    (or (when (nil? cfg) "this scenario has no relations")
        (shape-problem relations)
        (when-let [strays (seq (remove other? (keys relations)))]
          (str "its relations name " (str/join ", " (map pr-str strays))
               ", who aren't other people of the cast (use their ids)"))
        (first
         (for [[toward score-map] relations
               [axis v] score-map
               :let [spec (axis-spec cfg axis)]
               :when (or (nil? spec)
                         (not (<= (double (:min spec)) (double v) (double (:max spec)))))]
           (if (nil? spec)
             (str "its relations toward " toward " use unknown axis " axis
                  "; allowed: " (str/join ", " (map pr-str (axis-order cfg))))
             (str "its relations toward " toward " has " axis " " v
                  "; must be between " (:min spec) " and " (:max spec))))))))

;; ---------------------------------------------------------------------------
;; Events & reducer

(defn changed-events
  "One GM-only `:person/relations-changed` event per person with non-empty
  `:updates` in `updates-by-person` (`[{:person id :updates {toward {:scores :bands :deltas}}}]`).
  `source` names what caused them (`{:conversation id}`, `{:job id}`, `{:act id}`,
  or `{:start true}`)."
  [source updates-by-person]
  (vec (for [{:keys [person updates]} updates-by-person
             :when (seq updates)]
         {:type :person/relations-changed
          :visible-to :gm
          :data {:person person
                 :source source
                 :updates updates}})))

(defn starting-events
  "The `:person/relations-changed` events that give the cast their starting
  relations once spawned. `holders` is `[[id relations-map] ...]`; initial
  `:bands` are derived via `band-for`."
  [cfg holders]
  (changed-events
   {:start true}
   (for [[id relations-map] holders
         :when (seq relations-map)]
     {:person id
      :updates (into {}
                     (for [[toward score-map] relations-map
                           :let [scores (update-vals score-map round2)
                                 bands (into {} (for [[axis s] scores]
                                                  [axis (band-for (axis-spec cfg axis) s)]))
                                 deltas (into {} (for [[axis s] scores
                                                       :let [d (round2 (- s (default-score (axis-spec cfg axis))))]
                                                       :when (not (zero? d))]
                                                   [axis d]))]]
                       [toward {:scores scores :bands bands :deltas deltas}]))})))

(defmethod w/apply-event :person/relations-changed [world {:keys [data]}]
  (let [{:keys [person updates]} data]
    (reduce-kv (fn [w toward {:keys [scores bands]}]
                 (update-in w [:agents person :relations toward]
                            (fn [prev]
                              {:scores (merge (:scores prev) scores)
                               :bands (merge (:bands prev) bands)})))
               world updates)))

(defn exported
  "`relations` (an agent's) as a world file gives them: `{toward {:axis score}}`,
  omitting empty entries."
  [relations]
  (into {} (for [[toward {:keys [scores]}] relations
                 :when (seq scores)]
             [toward scores])))

(defn- source-text [source]
  (str/join ", " (for [[k v] source] (if (true? v) (name k) (str (name k) " " v)))))

(defn- fmt-signed [x]
  (format "%+.2f" (double x)))

(defmethod n/describe :person/relations-changed [{:keys [data]} names]
  (let [start? (true? (get-in data [:source :start]))]
    (str (n/who names (:person data)) ", toward others (" (source-text (:source data)) "): "
         (str/join "; "
                   (for [[toward {:keys [scores bands deltas]}] (:updates data)
                         :let [shown (if (and (not start?) (seq deltas)) deltas scores)]]
                     (str (n/who names toward) ": "
                          (str/join ", "
                                    (for [[axis v] shown
                                          :let [band (get bands axis :neutral)
                                                score (get scores axis v)]]
                                      (if (and (not start?) (contains? deltas axis))
                                        (str (name axis) " " (fmt-signed v) " -> "
                                             (format "%.2f" (double score)) " (" (name band) ")")
                                        (str (name axis) " " (format "%.2f" (double score))
                                             " (" (name band) ")")))))))
         ".")))

(defmethod n/describe :relations/failed [{:keys [data]} _]
  (str "Relations update (" (source-text (:source data)) ") failed: " (:reason data)))

;; ---------------------------------------------------------------------------
;; Views

(defn non-neutral-axes
  "Ordered vector of `[axis band score]` for each axis in `cfg` whose band in
  `entry` (`{:scores :bands}`) is not `:neutral`."
  [cfg {:keys [scores bands]}]
  (vec (for [axis (axis-order cfg)
             :let [spec (axis-spec cfg axis)
                   band (get bands axis (default-band spec))]
             :when (and spec (not= :neutral band))]
         [axis band (get scores axis (default-score spec))])))

(defn intensity
  "Strongest absolute axis score in `entry` (`{:scores :bands}`), for sorting."
  [{:keys [scores]}]
  (apply max 0.0 (map #(abs (double %)) (vals scores))))

(defn- render-person [world {:keys [other non-neutral]}]
  (let [toward (:id other)
        other-name (:name other)
        bullets (for [[axis band _] non-neutral]
                  (str "- " (prompts/render world
                                            (str "relations/" (name axis) "/" (name band) ".md")
                                            {:name other-name :id toward})))]
    (str "**" other-name " (" toward "):**\n" (str/join "\n" bullets))))

(defn prompt-section
  "Render the markdown body for `### Your view of others` for `agent-id` in
  `world` (already projected to what `agent-id` knows), or nil when no active,
  living, known agent has any non-neutral band. Orders `here-ids` first (in
  order), then remaining non-neutral people by strongest `intensity` descending
  and name ascending."
  [cfg world agent-id here-ids]
  (when cfg
    (let [relations (:relations (w/agent world agent-id))
          valid (into {}
                      (for [[toward entry] relations
                            :let [other (w/agent world toward)
                                  nn (when (and other
                                                (not= toward agent-id)
                                                (w/active? world toward)
                                                (not= :gm (:role other)))
                                       (non-neutral-axes cfg entry))]
                            :when (seq nn)]
                        [toward {:other other :entry entry :non-neutral nn}]))]
      (when (seq valid)
        (let [here-ordered (vec (keep valid (distinct here-ids)))
              here-set (set (map #(get-in % [:other :id]) here-ordered))
              rest-ordered (sort-by (fn [{:keys [entry other]}]
                                      [(- (intensity entry)) (:name other) (:id other)])
                                    (remove #(here-set (get-in % [:other :id])) (vals valid)))
              ordered (concat here-ordered rest-ordered)]
          (str/join "\n\n" (map #(render-person world %) ordered)))))))

(defn gm-view
  "Compact GM view of an agent's `relations`: `{toward {:axis score}}`, or nil
  when empty."
  [relations]
  (not-empty (exported relations)))
