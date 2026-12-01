(ns manor.judging.scene
  "The judge: what the prompt holds, its one tool, and the checks on its
  answer. The steward and finding share its checks on things made and its
  JSON helpers."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [malli.json-schema :as mjs]
            [manor.actions :as a]
            [manor.clock :as clock]
            [manor.adjudication :as adjudication]
            [manor.core.between :as between]
            [manor.core.custody :as custody]
            [manor.core.inner :as inner]
            [manor.core.items :as items]
            [manor.core.items.work :as item-work]
            [manor.core.people :as people]
            [manor.core.physical :as physical]
            [manor.core.physical.changes :as physical-changes]
            [manor.core.relations :as relations]
            [manor.core.space :as space]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def max-physical
  "Enough entries to change every faculty of the worker and six named people."
  (* (inc items/max-work-items) (count physical/faculties)))

(def physical-entries
  "The judge's answer about bodies (manor.core.physical): statuses set
  or cleared, impediments, and deaths."
  [[:physical {:optional true}
    [:vector {:max max-physical}
     [:map
      [:person :string]
      [:faculty (into [:enum] (keys physical/faculties))]
      [:level [:enum :normal :impeded :disabled]]
      [:cause {:optional true} [:string {:min 1 :max physical/max-cause :json-schema/maxLength items/advised-aspect}]]
      [:minutes {:optional true} [:int {:min 1}]]]]]
   [:impediments {:optional true}
    [:vector {:max max-physical} [:map [:person :string] [:key :string] [:value [:string {:max items/max-aspect :json-schema/maxLength items/advised-aspect}]]]]]
   [:died {:optional true}
    [:vector {:max (inc items/max-work-items)} [:map [:person :string] [:cause {:optional true} [:string {:min 1 :max physical/max-cause :json-schema/maxLength items/advised-aspect}]]]]]])

(def moved-entry
  "An act's things and people moved: each to a judged person's id, or
  \"place\". A person moved to someone is in their charge (custody, with
  :taken?); one moved to \"place\" is in nobody's."
  [:moved {:optional true} [:vector [:map [:item :string] [:to :string]]]])

(def aspect-value
  "An aspect's new value: a phrase, or \"\" to remove it."
  [:string {:max items/max-aspect :json-schema/maxLength items/advised-aspect}])

(def taken-entry
  "Where a thing came from when it was only an aspect: that aspect of a
  judged thing, and its new value."
  [:taken {:optional true} [:map [:thing :string] [:aspect :string] [:value aspect-value]]])

(defn gone-entry
  "Things that stop being separate things, each with its fate. With
  `hosts?`, one may be left `on` a judged thing, kept as one of its aspects."
  [hosts?]
  [:gone {:optional true}
   [:vector (into [:map [:thing :string] [:fate [:string {:min 1 :max items/max-aspect :json-schema/maxLength items/advised-aspect}]]]
                  (when hosts? [[:on {:optional true} :string] [:aspect {:optional true} :string] [:value {:optional true} aspect-value]]))]])

(def max-redescribed
  "At most this many descriptions rewritten in one judgement."
  3)

(def judge-schema
  [:map
   [:changes {:optional true} [:vector [:map [:thing :string] [:aspect :string] [:value aspect-value]]]]
   (gone-entry true)
   [:absorbed {:optional true} [:vector [:map [:thing :string] [:into :string]]]]
   [:made {:optional true} [:vector {:max items/max-made}
                            [:map
                             [:name [:string {:min 1 :max items/max-name}]]
                             [:desc [:string {:min 1 :max items/max-desc}]]
                             ;; value lengths are checked by `made-problem`: decoding drops map-of entries that don't fit
                             ;; how many is checked there too, not counting `amount`
                             [:aspects {:optional true} [:map-of :keyword :string]]
                             [:consumable :boolean]
                             [:from {:optional true} :string]
                             [:held {:optional true} :boolean]
                             [:in {:optional true} :string]
                             taken-entry]]]
   [:redescribed {:optional true} [:vector {:max max-redescribed}
                                   [:map
                                    [:thing :string]
                                    [:desc {:optional true} [:string {:min 1 :max items/max-desc}]]
                                    [:detail {:optional true} [:string {:min 1 :max items/max-detail}]]]]]
   [:summary [:string {:min 1 :max items/max-summary}]]])

(def work-outcomes ["as-planned" "flawed" "failed"])

(def work-entry
  "How a work's phase came out, required when the judged job carries one
  out (a job with :work-order, see manor.features.works): the outcome and,
  for a flawed work, the thing as it really is (a name only for a new
  thing: an altered thing keeps its own), or for a flawed alter of the
  place itself the place's aspects, and its desc and detail where the
  work made them false, as they really are."
  [:work {:optional true}
   [:map
    [:outcome (into [:enum] work-outcomes)]
    [:item {:optional true}
     [:map
      [:name {:optional true} [:string {:min 1 :max items/max-name}]]
      [:desc [:string {:min 1 :max items/max-desc}]]
      ;; value lengths are checked by items/aspects-problem
      [:aspects {:optional true} [:map-of :keyword :string]]]]
    ;; value lengths are checked by items/aspects-problem
    [:place-aspects {:optional true} [:map-of :keyword :string]]
    [:place-desc {:optional true} [:string {:min 1 :max items/max-desc}]]
    [:place-detail {:optional true} [:string {:min 1 :max items/max-detail}]]]])

(def ^:private not-in-acts
  "What an immediate act can't do: make things gone, absorb or make them,
  or rewrite descriptions."
  #{:gone :absorbed :made :redescribed})

(defn answer-schema
  "The judge's answer: `judge-schema` with `physical-entries` before the
  summary, and with inner state (the scenario's :inner, see
  manor.core.inner) an `inner` list beside `changes`, and with
  relations (the scenario's :relations, see manor.core.relations) a
  `relations` list after it. For an immediate act (`act?`), nothing used
  up, absorbed or made, and `moved` instead. For a work's job (`work?`),
  `work-entry` before the summary, and no `redescribed`: what a work
  changes comes through `work`, and the place reviewer
  (manor.judging.place-review) sees the place once it's done. The steward's schema comes from it,
  without relations."
  ([inner-config] (answer-schema inner-config false))
  ([inner-config act?] (answer-schema inner-config act? nil))
  ([inner-config act? relations-config] (answer-schema inner-config act? relations-config false))
  ([inner-config act? relations-config work?]
   (let [[m changes & more] judge-schema
         summary (last more)
         more (cond->> (butlast more)
                act? (remove #(not-in-acts (first %)))
                work? (remove #(= :redescribed (first %))))]
     (into [m changes] (concat (when inner-config [inner/answer-entry])
                               (when relations-config [relations/answer-entry])
                               more physical-entries
                               (when act? [moved-entry])
                               (when work? [work-entry]) [summary])))))

(defn work-job?
  "Does `job` carry out a work's phase (manor.features.works)?"
  [job]
  (boolean (:work-order job)))

(defn- judge-tool [world inner-config act? relations-config work?]
  {:type "function"
   :function {:name "judge"
              :description (prompts/render world "judges/tools/judge.md"
                                           {:activity (if act? "act" "work")
                                            :advised-aspect items/advised-aspect :max-summary items/max-summary
                                            :inner (if inner-config (str (prompts/render world "judges/tools/judge-inner.md" {}) " ") "")
                                            :relations (relations/tool-text world relations-config)
                                            :effects (if act?
                                                       (prompts/render world "judges/tools/judge-act.md" {})
                                                       (str (prompts/render world "judges/tools/judge-work.md" {:max-made items/max-made})
                                                            (when work? (prompts/render world "judges/tools/judge-work-order.md" {}))))})
              :parameters (mjs/transform (answer-schema inner-config act? relations-config work?))}})

(defn judge-instructions
  "The scene judge's instructions, before the suggested aspect keys, inner
  state and the setting. In a world with between records (manor.core.between)
  they say what the place's `between` is (judges/scene-between.md); in one
  without, nothing of them, so its prompts are as they were."
  [world]
  (prompts/render world "judges/scene.md"
                  {:between (if (seq (between/all world)) (str "\n" (prompts/render world "judges/scene-between.md" {})) "")
                   :advised-aspect items/advised-aspect :max-aspects items/max-aspects
                   :max-made items/max-made :max-impediments items/max-impediments
                   :max-summary items/max-summary :max-desc items/max-desc :max-detail items/max-detail}))

(def pretty (json/object-mapper {:pretty true}))

(defn judged-json
  "The judged things as the judge sees them: the room marked :room, and
  items with :in only when the container is among them or `also-ids`,
  :consumable, :written (it has words on it, never shown), :container and
  :fixed when true, and :closed for a closed container."
  ([things] (judged-json things #{}))
  ([things also-ids]
   (let [ids (into (set also-ids) (map :id things))]
     (mapv #(cond-> (select-keys % [:id :name :desc :aspects])
              (:room? %) (assoc :room true)
              (ids (:in %)) (assoc :in (:in %))
              (:consumable? %) (assoc :consumable true)
              (items/written? %) (assoc :written true)
              (:drawn-from %) (assoc :drawn_from (:drawn-from %))
              (:container %) (assoc :container true)
              (= :closed (:container %)) (assoc :closed true)
              (:fixed? %) (assoc :fixed true))
           things))))

(defn containers-json
  "The containers in scope at `place` and all they hold, as the judges see
  them: as `judged-json` without descriptions, a container lying elsewhere
  (one that :serves `place`) with :at naming where."
  [place containers]
  (mapv (fn [it json] (cond-> (dissoc json :desc) (and (:place it) (not= place (:place it))) (assoc :at (:place it))))
        containers (judged-json containers)))

(defn- people-json
  "The scene's people as the judge sees them: judged ones with their id,
  appearance and aspects, marked :person, and for an act what they carry;
  others by name only; everyone with their physical statuses, impediments
  and whether they're dead. With inner state (`inner-config`), everyone's is
  shown, and the judged people's persona, situation and outlook
  (people/outlook) too.
  With relations (`relations-config`), each judged person's feelings toward
  the other judged people. Custody links are shown as others see them
  (:with, :charge; manor.core.custody/shown-to-others)."
  [world inner-config relations-config people]
  (let [judged (map :id (filter :person? people))]
    (mapv (fn [{:keys [id person?] :as p}]
            (cond-> (select-keys p (if person?
                                     [:id :name :appearance :aspects :physical :impediments :dead :doing :carrying]
                                     [:name :physical :impediments :dead :doing]))
              (:physical p) (assoc :physical (physical/judge-view world id))
              (and inner-config person?) (-> (merge (select-keys (w/agent world id) [:persona :situation]))
                                             (people/with-outlook world id))
              inner-config (assoc :inner (inner/judge-view inner-config world id))
              (and relations-config person?) (assoc :feelings_toward (relations/judge-view world id judged))
              true (merge (custody/shown-to-others world nil id))
              person? (assoc :person true)))
          people)))

(defn- custody-named
  "The people and fixed things a custody act (take-hold, a judged
  put-down) is about, by name and id: \"Slade (slade), Wardrobe (wardrobe)\"."
  [world {:keys [people holding]}]
  (str/join ", " (concat (map #(str (:name (w/agent world %)) " (" % ")") people)
                         (for [id holding :let [it (items/item world id)]]
                           (str (:name it) " (" id ")")))))

(defn judge-request
  "The scene judge's request, including only the worker's shared recent lines
  supplied by the engine through recent/scene-lines, the place's
  store-profile when it has one (what a shop keeps for sale), and the worker's
  order books and pending orders from the scenario's :items :orders (a map
  of scene keys, see deliveries/judge-orders), if any. For a work's job,
  the scenario's :items :work-brief, (fn [world job] {:instructions
  :section}), adds its instructions to the system message and its section
  (headed The work) after the activity, and the tool asks for `work`."
  [scenario world job {:keys [minutes stopped-early? luck recent]}]
  (let [act? (:act? job)
        work? (work-job? job)
        work-brief (when work? (when-let [f (get-in scenario [:items :work-brief])] (f world job)))
        worker (w/agent world (:actor job))
        brief (when-let [f (get-in scenario [:items :judge-brief])] (f world))
        suggested (get-in scenario [:items :aspect-keys])
        inner-config (:inner scenario)
        relations-config (:relations scenario)
        {:keys [place focus carried also-here containers people]} (item-work/scene world job)
        loc (space/location world (:place job))
        place (cond-> place
                (:detail loc) (assoc :detail (:detail loc))
                (not (str/blank? (:store-profile loc))) (assoc :store_profile (:store-profile loc))
                (seq (between/at world (:place job))) (assoc :between (between/seen-from world (:place job))))
        scene-json (cond-> {:place (dissoc place :room?)
                            :focus (judged-json focus (map :id containers))}
                     (seq carried) (assoc :carried (judged-json carried)))
        scene-json (assoc scene-json
                          :also_here (judged-json also-here)
                          :containers (containers-json (:place job) containers)
                          :people (people-json world inner-config relations-config people) :recent (vec (take-last 10 recent)))
        orders (when-let [f (get-in scenario [:items :orders])] (f world (:actor job)))
        scene-json (cond-> scene-json
                     (:reference job) (assoc :reference (:reference job))
                     (seq orders) (merge orders))]
    {:tools [(judge-tool world inner-config act? relations-config work?)]
     :messages
     [{:role "system"
       :content (str (judge-instructions world)
                     (when (seq suggested)
                       (str "\n\n## Suggested aspect keys\n"
                            (str/join "\n" (for [[k gloss] (sort-by key suggested)] (str "- " (name k) ": " gloss)))))
                     (when inner-config (str "\n\n" (inner/instructions world inner-config)))
                     (when relations-config (str "\n\n" (relations/instructions world)))
                     (when-not (str/blank? (:instructions work-brief)) (str "\n\n" (:instructions work-brief)))
                     (when-not (str/blank? brief) (str "\n\n## The setting\n" brief)))}
      {:role "user"
       :content (str "# The activity\n\n"
                     "- Time: " (clock/world-label world (:round world)) "\n"
                     (when act? "- An immediate act, a few minutes: done to the people named, judged at once\n")
                     (if act? "- Actor: " "- Worker: ") (:name worker) (when-not (str/blank? (:persona worker)) (str ". " (:persona worker))) "\n"
                     "- Place: " (:name (space/location world (:place job)) (:place job)) "\n"
                     "- Doing: " (:doing job) "\n"
                     (when (and act? (seq (:people job)))
                       (str "- On: " (str/join ", " (map #(str (:name (w/agent world %)) " (" % ")") (:people job))) "\n"))
                     (when-let [c (:custody job)]
                       (str (prompts/render world (str "judges/custody-" (name c) ".md")
                                            {:actor (:actor job)
                                             :people (custody-named world job)})
                            "\n"))
                     "- Carrying: " (let [held (items/by-name (items/held-by world (:actor job)))]
                                      (if (seq held)
                                        (str/join ", " (map #(str (:name %) " (" (:id %) (when (:fixed? %) ", fixed: they are moving it") ")") held))
                                        "nothing"))
                     "\n"
                     (when-not act? (str "- Time worked: " minutes " minutes" (if stopped-early? "; they stopped early" ", as planned") "\n"))
                     "- Luck: " luck "\n\n"
                     (when-not (str/blank? (:section work-brief)) (str (:section work-brief) "\n\n"))
                     "## The scene\n```json\n"
                     (json/write-value-as-string scene-json pretty)
                     "\n```\n\nCall `judge` now.")}]}))

(defn- ids-or-none [items] (if (seq items) (str/join ", " (map :id items)) "none"))

(defn- decoded-changes
  "The judge's changes as [{:thing :aspect :to}]: the aspect's name as a
  key, normalised like argument names (\"glass_eye\" is :glass-eye), and a
  blank value as a nil :to, removing the aspect. When the same aspect of a
  thing comes more than once, the last counts."
  [changes]
  (let [cs (for [{:keys [thing aspect value]} changes]
             {:thing thing :aspect (a/kebab-key aspect) :to (when-not (str/blank? value) value)})
        last-of (into {} (map (juxt (juxt :thing :aspect) identity)) cs)]
    (map last-of (distinct (map (juxt :thing :aspect) cs)))))

(defn- aspects-after
  "Each judged thing's aspects, by id, once `changes` are made."
  [things changes]
  (reduce (fn [m {:keys [thing aspect to]}]
            (if to (assoc-in m [thing aspect] to) (update m thing dissoc aspect)))
          (into {} (map (juxt :id #(or (:aspects %) {}))) things)
          changes))

(defn- key-problem
  "Why the aspect keys `ks` won't do, or nil."
  [ks]
  (when-let [bad (seq (distinct (remove items/aspect-key? ks)))]
    (str "an aspect's key is lower-case letters and hyphens, at most 24 characters, starting with a letter "
         "(cleanliness, glass-eye); not " (str/join ", " (map #(pr-str (name %)) bad)))))

(defn- thing-label
  "\"the Meat safe (meat-safe)\", or the id alone for a thing not known."
  [by-id id]
  (if-let [it (by-id id)] (str "the " (:name it) " (" id ")") id))

(defn container-aspect-problem
  "Why `changes` ([{:thing :aspect :to}]) set `stock` or `lacking` on a
  judged thing that isn't a container (the place, a person, any other
  thing), or nil: those keys are a container's alone (items/container-aspects).
  Removing one is always allowed."
  [things changes]
  (let [by-id (into {} (map (juxt :id identity)) things)]
    (first (for [{:keys [thing aspect to]} changes
                 :when (and to (items/container-aspects aspect) (not (:container (by-id thing))))]
             (items/container-aspects-problem (thing-label by-id thing) {aspect to})))))

(defn- change-problem
  "Why the judge can't make `changes`, or nil: each names one of the judged
  `things`, with a well-formed key, `stock` and `lacking` only on
  containers, and no thing ends up with more than `max-aspects` aspects
  (counting those it has, less those cleared, and never `amount`: see
  items/counted-aspects)."
  [things changes]
  (let [by-id (into {} (map (juxt :id identity)) things)
        strays (distinct (remove by-id (map :thing changes)))
        after (aspects-after things changes)
        crowded (first (filter #(> (count (items/counted-aspects (after %))) items/max-aspects) (distinct (map :thing changes))))]
    (cond
      (seq strays) (str "you may change only these things: " (ids-or-none things) "; not " (str/join ", " strays))
      (key-problem (map :aspect changes)) (key-problem (map :aspect changes))
      (container-aspect-problem things changes) (container-aspect-problem things changes)
      crowded (str "the " (:name (by-id crowded)) " (" crowded ") would have " (count (items/counted-aspects (after crowded))) " aspects ("
                   (str/join ", " (map name (keys (items/counted-aspects (after crowded))))) "); a thing has at most " items/max-aspects
                   ", not counting amount: change one it has instead, or remove one with the value \"\""))))

(defn- contents-problem
  "Why the things in `gone` can't go as a batch, or nil: a container goes
  only with everything inside it. The scene judge sees all a container
  here holds, so it is told what is left; the steward, shown only its
  candidates, isn't told of things it wasn't shown."
  [world reach gone]
  (let [gone? (set gone)
        shown? (set (map :id reach))
        [box left] (first (for [it reach
                                :when (gone? (:id it))
                                :let [left (remove #(gone? (:id %)) (items/within world (:id it)))]
                                :when (seq left)]
                            [it left]))]
    (cond
      (some #(not (shown? (:id %))) left)
      (str "the " (:name box) " (" (:id box) ") still holds things not shown here; leave it, or name it with `on` next time")
      box (str "the " (:name box) " (" (:id box) ") still holds " (ids-or-none left)
               ": say what became of those too, or leave it"))))

(defn- with-job?
  "Is `it` with the job: lying at its place, or carried by its worker while
  they're there?"
  [world {:keys [place actor]} it]
  (let [o (items/outermost world it)]
    (or (= place (:place o))
        (and (= actor (:custodian o)) (= place (space/location-of world actor))))))

(defn- left-on-problem
  "Why the thing `it` can't be left on something, kept only as an aspect,
  or nil: it must be movable, not one a mechanic tracks, and with the job."
  [world job it]
  (cond
    (:fixed? it) (str "the " (:name it) " (" (:id it) ") is fixed in place; leave it as it is and change its aspects instead")
    (items/identity-bound? it) (str "the " (:name it) " (" (:id it) ") must stay a separate thing; leave it as it is")
    ;; its words would be lost in an aspect
    (items/written? it) (str "the " (:name it) " (" (:id it) ") has writing on it and must stay a separate thing; "
                             "leave it as it is, or if the work plainly destroys it, give it in gone without on")
    (and job (not (with-job? world job it))) (str "the " (:name it) " (" (:id it) ") isn't here, so it can't be left on anything here")))

(defn- gone-problem
  "Why the judge's `gone` entries won't do, or nil. Each names a thing in
  the scene once. One without `on` is used up: only `usable` things (the
  consumables, or for the steward its candidates). One with `on` is left on
  a thing that stays, given with its aspect and value (see
  `left-on-problem`, with the `job` when there is one). A container goes
  only with all it holds."
  [world things usable steward? job entries]
  (let [by-id (into {} (map (juxt :id identity)) things)
        items-here (filter #(and (not (:room? %)) (not (:person? %)) (items/item world (:id %))) things)
        ids (map :thing entries)
        gone (set ids)
        ;; a written thing is kept whole or destroyed, never kept as an aspect
        ;; (left-on-problem), so work may destroy it; housekeeping never does
        usable? (set (map :id (filter #(and (not (:fixed? %))
                                            (or (:consumable? %) (and (not steward?) (items/written? %))))
                                      usable)))
        hosted (filter #(some % [:on :aspect :value]) entries)
        stays (remove (comp gone :id) things)]
    (cond
      (not= (count ids) (count gone)) "say what became of each thing only once"
      (seq (remove (set (map :id items-here)) ids))
      (str "gone may name only these things: " (ids-or-none items-here) "; not " (str/join ", " (remove (set (map :id items-here)) ids)))
      :else
      (or (first (for [{:keys [thing]} (remove (set hosted) entries) :when (not (usable? thing))]
                   (cond
                     steward? (str "you may use up only these: " (ids-or-none (filter (comp usable? :id) things)) "; not " thing)
                     (:fixed? (by-id thing)) (left-on-problem world nil (by-id thing))
                     :else
                     (str "the " (:name (by-id thing)) " (" thing ") isn't consumable, so it can't be used up: if it's now part of "
                          "something here, give `on`, `aspect` and `value`; otherwise leave it as it is"))))
          (first (for [{:keys [on aspect value]} hosted
                       :when (not (and on aspect (not (str/blank? value))))]
                   "to leave a thing on something, give `on` (its id), `aspect` (the key) and `value` (the phrase there that records it)"))
          (first (for [{:keys [on]} hosted :when (not (some #(= on (:id %)) stays))]
                   (str "on must name the place, a thing or a judged person that stays: " (ids-or-none stays) "; not " on)))
          (first (keep #(left-on-problem world job (by-id (:thing %))) hosted))
          (contents-problem world things (vec gone))))))

(defn- stock-left-problem
  "Why the things in `removed` (gone or absorbed) can't go, or nil: a
  container with a `stock` aspect holds untracked things, so it goes only
  once `changes` clear that stock (the value \"\"), saying what became of it."
  [things removed changes]
  (let [cleared (set (for [{:keys [thing aspect to]} changes :when (and (= :stock aspect) (nil? to))] thing))]
    (first (for [it things
                 :when (and (removed (:id it)) (get-in it [:aspects :stock]) (not (cleared (:id it))))]
             (str "the " (:name it) " (" (:id it) ") still has stock (" (get-in it [:aspects :stock])
                  "): it can't go while it holds it; leave it, or say in the summary what became of its stock "
                  "and clear its stock with the value \"\" in changes")))))

(defn- taken-problem
  "Why the `taken` of things made won't do, or nil: each names a thing that
  stays and an aspect it has."
  [things removed made]
  (let [by-id (into {} (map (juxt :id identity)) things)
        stays (remove (comp removed :id) things)]
    (first (for [{:keys [taken]} made
                 :when taken
                 :let [{:keys [thing aspect]} taken
                       it (by-id thing)]]
             (cond
               (or (nil? it) (removed thing))
               (str "taken must name the place, a thing or a judged person that stays: " (ids-or-none stays) "; not " thing)
               (not (contains? (:aspects it) (a/kebab-key aspect)))
               (str "taken must name an aspect the " (:name it) " (" thing ") has: "
                    (if (seq (:aspects it)) (str/join ", " (map name (keys (:aspects it)))) "it has none")
                    "; not " aspect))))))

(defn stocked
  "The containers among `things` with a `stock` aspect: those a thing can be
  drawn from."
  [things]
  (filter #(and (:container %) (get-in % [:aspects :stock])) things))

(defn made-problem
  "Why the judge can't make `made`, or nil: optional from names one of the
  `sources` (containers with stock), an :in must be a container in `reach`
  that isn't used up, and aspects need well-formed keys and values of 1 to
  `max-aspect` characters, at most `max-aspects` of them not counting
  `amount` (items/counted-aspects), never `stock` or `lacking`: a thing
  made is no container."
  [reach sources gone made]
  (let [boxes (filter #(and (:container %) (not ((set gone) (:id %)))) reach)
        bad-in (remove (set (map :id boxes)) (keep :in made))
        bad-value (first (for [{item-name :name :keys [aspects]} made
                               [k v] aspects
                               :when (not (<= 1 (count v) items/max-aspect))]
                           (str "made " (pr-str item-name) ": its " (name k) " is " (count v) " characters; give it 1 to " items/max-aspect)))
        crowded (first (for [{item-name :name :keys [aspects]} made
                             :when (> (count (items/counted-aspects aspects)) items/max-aspects)]
                         (str "made " (pr-str item-name) " has " (count (items/counted-aspects aspects)) " aspects; give it at most "
                              items/max-aspects ", not counting amount")))
        reserved (first (keep #(items/container-aspects-problem (str "made " (pr-str (:name %))) (:aspects %)) made))]
    (cond
      (some #(and (:from %) (not ((set (map :id sources)) (:from %)))) made)
      (str "from must name a container here that it is drawn from, one of these: " (ids-or-none sources))
      (seq bad-in) (str "in must be the id of a container among these: " (ids-or-none boxes)
                        "; not " (str/join ", " (distinct bad-in)))
      :else (or (key-problem (mapcat (comp keys :aspects) made)) bad-value crowded reserved))))

(defn made-entries
  "The judge's `made` entries with their aspect keys normalised, and no
  :aspects when there are none."
  [made]
  (mapv #(let [aspects (update-keys (:aspects %) a/kebab-key)]
           (cond-> (dissoc % :aspects) (seq aspects) (assoc :aspects aspects)))
        made))

(defn- absorption-problem
  "Why the `absorbed` entries won't do, or nil. Each thing is absorbable
  (items/absorbable?) and goes `into` one of the `containers` that stays;
  a container goes only with all it holds: what is left in it is named when
  all of it is in `reach`, so things a judge wasn't shown (the steward's)
  are never revealed. Every container absorbed into gets a `stock` in
  `changes` (C9): it may repeat the present phrase, but must be given, so
  that the judge has looked at what the container now holds."
  [world reach containers gone absorbed changes]
  (let [by-id (into {} (map (juxt :id identity)) reach)
        container-ids (set (map :id containers))
        ids (map :thing absorbed)
        removing (set ids)
        stocked (set (for [{:keys [thing aspect to]} changes :when (and (= :stock aspect) to)] thing))
        unstated (first (remove stocked (distinct (map :into absorbed))))
        [box left] (first (for [id ids
                                :let [left (remove #(removing (:id %)) (items/within world id))]
                                :when (seq left)]
                            [(by-id id) left]))]
    (cond
      (not= (count ids) (count removing)) "absorb each thing only once"
      (some (set gone) ids) "a thing cannot be both gone and absorbed"
      (some #(items/identity-bound? (by-id %)) ids)
      (let [it (by-id (first (filter #(items/identity-bound? (by-id %)) ids)))]
        (str "the " (:name it) " (" (:id it) ") must stay a separate thing, so it can't be folded into stock; "
             "leave it" (when (:waiting it) ", or clear it away with gone if it has plainly been forgotten")))
      (some #(not (items/absorbable? (by-id %))) ids)
      "absorb only unfixed consumable or drawn-from things in the scene, never a container with stock of its own"
      (some #(not (container-ids (:into %))) absorbed) (str "into must name a container here: " (ids-or-none containers))
      (some #(or (removing (:into %)) (some #{(:into %)} gone)) absorbed) "into must name a container that stays, not one gone or absorbed itself"
      (and box (every? #(by-id (:id %)) left))
      (str "the " (:name box) " (" (:id box) ") still holds " (ids-or-none left) "; absorb those too, or leave it")
      box "a container still holds things; absorb all its contents too, or leave it"
      unstated (str "absorbing into " (thing-label (into by-id (map (juxt :id identity)) containers) unstated)
                    " changes what it holds: give its stock in changes, the whole phrase for all it now holds "
                    "(the same phrase if that still says it), never empty"))))

(defn checked-verdict
  "Check decoded effects against this narrow scene. Things left on others
  (`gone` with `on`) and things made from an aspect (`taken`) become changes
  to those aspects, checked with the rest. `containers` are those things
  may be absorbed into, among the judged `things`: for the scene judge
  every container among them. The steward (`steward?`, no `job`) may use
  up any clearable thing (items/clearable?) and may only remove sleepers'
  aspects; which of its `things` it may touch at all is checked before
  (manor.judging.steward). A `stock` repeated unchanged isn't
  recorded as a change."
  ([world args things containers steward?] (checked-verdict world args things containers steward? nil))
  ([world args things containers steward? job]
   (let [entries (vec (:gone args))
         made (made-entries (:made args))
         changes (decoded-changes (concat (:changes args)
                                          (keep :taken made)
                                          (for [{:keys [on aspect value]} entries :when (and on aspect)]
                                            {:thing on :aspect aspect :value value})))
         absorbed (:absorbed args)
         by-id (into {} (map (juxt :id identity)) things)
         gone (mapv :thing entries)
         removed (into (set gone) (map :thing absorbed))
         usable (if steward? (map #(assoc % :consumable? (items/clearable? %)) things) things)
         set-on-sleeper (when steward? (first (filter #(and (:to %) (:person? (by-id (:thing %)))) changes)))]
     (if-let [problem (or (gone-problem world things usable steward? job entries)
                          (change-problem things changes)
                          (when set-on-sleeper
                            (str "a sleeper's aspects can only be removed, with the value \"\"; not "
                                 (:thing set-on-sleeper) " " (name (:aspect set-on-sleeper)) " " (pr-str (:to set-on-sleeper))))
                          (absorption-problem world things containers gone absorbed changes)
                          (stock-left-problem things removed changes)
                          (taken-problem things removed made)
                          (made-problem (remove #(some #{(:id %)} (map :thing absorbed)) things)
                                        (stocked (remove #(removed (:id %)) things)) gone made))]
       {:error problem}
       (cond-> {:summary (:summary args)
                :changes (vec (for [{:keys [thing aspect to]} changes
                                    :let [from (get-in by-id [thing :aspects aspect])
                                          kind (cond (:room? (by-id thing)) :place
                                                     (:between? (by-id thing)) :between
                                                     (:person? (by-id thing)) :person
                                                     :else :item)]
                                    :when (and (not= from to) (not (removed thing)))]
                                {kind thing :aspect aspect :from from :to to}))}
         (seq entries) (assoc :gone (mapv #(select-keys % [:thing :fate]) entries))
         (seq absorbed) (assoc :absorbed (vec absorbed))
         (seq made) (assoc :made made))))))

(defn with-inner
  "`v` (a checked verdict) with the checked changes to the inner state of
  the people among `things` (marked :person?) under :inner, or the reason
  they won't do."
  [v inner-config world things answers]
  (let [{:keys [changes error]} (inner/checked-changes inner-config world (map :id (filter :person? things)) answers)]
    (cond error {:error error}
          (seq changes) (assoc v :inner changes)
          :else v)))

(defn physical-changes
  "The answers about bodies in `args` (`physical`, `impediments`, `died`)
  as [[id change] ...] for manor.core.physical.changes/judged-events,
  in the order the people first come."
  [{:keys [physical impediments died]}]
  (let [entries (concat (for [p physical] [(:person p) :physical (dissoc p :person)])
                        (for [i impediments] [(:person i) :impediments (dissoc i :person)])
                        (for [d died] [(:person d) :died (or (:cause d) true)]))]
    (vec (for [id (distinct (map first entries))]
           [id (reduce (fn [change [_ k v]] (if (= :died k) (assoc change k v) (update change k (fnil conj []) v)))
                       {} (filter #(= id (first %)) entries))]))))

(defn- impediments-after
  "`id`'s impediments once `changes` ([{:key :value}]) are made."
  [world id changes]
  (reduce (fn [m {:keys [key value]}]
            (if (str/blank? value) (dissoc m (a/kebab-key key)) (assoc m (a/kebab-key key) value)))
          (or (:impediments (w/agent world id)) {}) changes))

(defn- person-problem
  "Why `change` can't be made to the judged person `id`, or nil."
  [world id {:keys [physical impediments] death :died :as change}]
  (let [after (impediments-after world id impediments)]
    (cond
      (and (w/dead? world id) (or (seq physical) death))
      "is dead: only their aspects and impediments can change, and what they carry be moved"
      (key-problem (map (comp a/kebab-key :key) impediments)) (key-problem (map (comp a/kebab-key :key) impediments))
      (> (count after) items/max-impediments)
      (str "would have " (count after) " impediments (" (str/join ", " (map name (keys after))) "); a person has at most "
           items/max-impediments ": change one they have instead, or remove one with the value \"\"")
      :else (physical-changes/problem world id change))))

(defn physical-problem
  "Why the judge can't make the physical `changes` ([[id change] ...], see
  `physical-changes`), or nil: they may name only the judged people among
  `things`, each change must be one manor.core.physical.changes/problem
  allows, the dead may only have impediments, and nobody may end up with
  more than `items/max-impediments`."
  [world things changes]
  (let [judged (set (map :id (filter :person? things)))
        strays (distinct (remove judged (map first changes)))]
    (if (seq strays)
      (str "you may change the physical state only of the judged people: " (str/join ", " (sort judged))
           "; not " (str/join ", " strays))
      (first (for [[id change] changes
                   :let [p (person-problem world id change)]
                   :when p]
               (str (:name (w/agent world id)) " (" id ") " p))))))

(defn- person-moves
  "The `moved` entries that name a judged person."
  [things moved]
  (let [judged (set (map :id (filter :person? things)))]
    (filter #(judged (:item %)) moved)))

(defn- custody-after
  "Each person's custodian once the person `moves` are made: a map of id
  to custodian id, from the world's records."
  [world moves]
  (reduce (fn [m {:keys [item to]}] (if (= "place" to) (dissoc m item) (assoc m item to)))
          (into {} (keep #(when-let [c (custody/custodian world (:id %))] [(:id %) c])) (vals (:agents world)))
          moves))

(defn- loop-in
  "A person in a loop of custody in `after` (id -> custodian), or nil."
  [after]
  (first (for [start (keys after)
               :when (loop [x (after start) seen #{}]
                       (cond (nil? x) false (= x start) true (seen x) false
                             :else (recur (after x) (conj seen x))))]
           start)))

(defn- fixed-after
  "Each fixed thing's custodian once the `moves` of fixed things are made:
  a map of item id to custodian id."
  [world moves]
  (reduce (fn [m {:keys [item to]}] (if (= "place" to) (dissoc m item) (assoc m item to)))
          (into {} (keep #(when (and (:fixed? %) (:custodian %)) [(:id %) (:custodian %)])) (items/all world))
          (filter #(:fixed? (items/item world (:item %))) moves)))

(defn- person-move-problem
  "Why the person moves of an act won't do, or nil: nobody is moved to
  themselves or to the dead, no loop of custody results, and nobody has
  more than custody/max-taken people taken and fixed things together
  (`fixed-moves`, the act's moves of fixed things, count too)."
  [world moves fixed-moves]
  (let [after (custody-after world moves)
        fixed (fixed-after world fixed-moves)
        named #(str (:name (w/agent world %)) " (" % ")")
        taken-after (-> (set (filter #(custody/taken? world %) (keys after)))
                        (into (keep #(when (not= "place" (:to %)) (:item %)) moves)))
        crowded (first (for [to (distinct (remove #{"place"} (map :to (concat moves fixed-moves))))
                             :when (> (+ (count (filter #(= to (after %)) taken-after))
                                         (count (filter #(= to (val %)) fixed)))
                                      custody/max-taken)]
                         to))]
    (or (first (for [{:keys [item to]} moves]
                 (cond (= item to) (str (named item) " can't be moved to themselves; use \"place\" to let them go")
                       (and (not= "place" to) (not (w/active? world to)))
                       (str (named to) " is dead or not here, and can't take anyone"))))
        (when-let [p (loop-in after)]
          (str "moving " (named p) " so would make a loop: nobody can take someone who, directly or through others, has them"))
        (when crowded (str (named crowded) " would have more than " custody/max-taken
                           " people and fixed things in their charge")))))

(defn- fixed-move-problem
  "Why an act's `moved` entry for the fixed thing `item` won't do, or nil:
  only a fixed thing the act takes hold of (`named`, the job's :holding)
  or one a judged person has goes, and only to the actor
  or \"place\"."
  [world job named judged {:keys [item to]}]
  (let [it (items/item world item)]
    (cond (not (or (named item) (judged (:custodian it))))
          (str "the " (:name it) " (" item ") is fixed: move it only if the act names it or a judged person has it")
          (not (#{(:actor job) "place"} to))
          (str "the " (:name it) " (" item ") is fixed: move it only to the actor (" (:actor job) ") or \"place\"; not " to))))

(defn- moved-problem
  "Why an act can't move things and people as `moved` says, or nil: each
  once, a thing held by a judged person or a judged person, to a judged
  person or \"place\"; a fixed thing only as `fixed-move-problem` allows
  (one the act names, such as take-hold's)."
  [world job things moved]
  (let [judged (set (map :id (filter :person? things)))
        named (set (:holding job))
        fixed? #(:fixed? (items/item world %))
        carried (filter #(judged (:custodian %)) (items/all world))
        bad-item (first (remove #(or (judged %) (judged (:custodian (items/item world %))) (named %)) (map :item moved)))
        bad-to (first (remove #(or (= "place" %) (judged %)) (map :to moved)))
        fixed-moves (filter #(and (not (w/agent world (:item %))) (fixed? (:item %))) moved)]
    (cond
      (not= (count moved) (count (distinct (map :item moved)))) "move each thing or person only once"
      bad-item (str "you may move only the judged people (" (str/join ", " (sort judged)) "), what they carry: "
                    (ids-or-none carried) (when (seq named) (str ", and the fixed things named: " (str/join ", " (sort named))))
                    "; not " bad-item)
      bad-to (str "to must be a judged person's id (" (str/join ", " (sort judged)) ") or \"place\"; not " bad-to)
      :else (or (some #(fixed-move-problem world job named judged %) fixed-moves)
                (person-move-problem world (person-moves things moved) fixed-moves)))))

(defn- moves-anything?
  "Does a `moved` entry change anything: a thing to someone other than
  whoever holds it, a thing someone holds to the place, a person to
  someone who hasn't already taken them, or a person in someone's custody
  to the place?"
  [world {:keys [item to]}]
  (if (w/agent world item)
    (if (= "place" to)
      (some? (custody/recorded-custodian world item))
      (not (and (= to (custody/custodian world item)) (custody/taken? world item))))
    (let [c (:custodian (items/item world item))]
      (if (= "place" to) (some? c) (not= to c)))))

(defn- with-physical
  "`v` (a checked verdict) with the checked changes to bodies under
  :physical (see `physical-changes`) and, for an act, the things and
  people it moves under :moved (leaving out moves that change nothing), or
  the reason they won't do."
  [v world job things args act?]
  (let [changes (physical-changes args)
        moved (vec (filter #(moves-anything? world %) (:moved args)))]
    (if-let [p (or (physical-problem world things changes) (when act? (moved-problem world job things (:moved args))))]
      {:error p}
      (cond-> v (seq changes) (assoc :physical changes) (seq moved) (assoc :moved moved)))))

(defn- with-relations
  "`v` (a checked verdict) with the checked relations entries among the
  people in `things` (marked :person?) under :relations, or the reason they
  won't do."
  [v relations-config world things answers]
  (let [checked (relations/checked-entries relations-config world (map :id (filter :person? things)) answers)]
    (if (:error checked) checked (merge v checked))))

(defn work-problem
  "Why a work's job's `work` entry won't do, or nil: it must be there, its
  item's aspects and its place-aspects well formed, and neither giving
  `stock` or `lacking`: a container's are kept as they are by the work, and
  nothing else may have them."
  [{:keys [item place-aspects] :as work}]
  (cond (nil? work) (str "this job carries out a work: give work, its outcome (" (str/join ", " work-outcomes) ")")
        (and item (str/blank? (:desc item))) "work item needs a desc"
        (and (:aspects item) (items/aspects-problem (:aspects item))) (str "work item: " (items/aspects-problem (:aspects item)))
        (some #(contains? (:aspects item) %) items/container-aspects)
        "leave stock and lacking out of work item's aspects: what a container holds is kept as it is by a work"
        (some #(contains? place-aspects %) items/container-aspects)
        "leave stock and lacking out of work place-aspects: a place isn't a container"
        (and place-aspects (empty? place-aspects)) "work place-aspects, if given, needs at least one aspect; leave it out to keep the planned ones"
        (and place-aspects (items/aspects-problem place-aspects)) (str "work place-aspects: " (items/aspects-problem place-aspects))))

(defn- with-work
  "`v` (a checked verdict) with the work's checked outcome under :work
  ({:outcome kw :item? :place-aspects? :place-desc? :place-detail?}), or
  the reason it won't do. Blank names, descs and details are left out."
  [v {:keys [work]}]
  (let [trimmed #(some-> % str/trim not-empty)
        item (when-let [it (:item work)]
               (let [it (-> (select-keys it [:name :desc :aspects])
                            (update :name trimmed) (update :desc str/trim)
                            (update :aspects update-keys a/kebab-key))]
                 (cond-> it (nil? (:name it)) (dissoc :name) (empty? (:aspects it)) (dissoc :aspects))))
        place-text (into {} (keep (fn [k] (when-let [t (trimmed (get work k))] [k t]))) [:place-desc :place-detail])
        place-aspects (some-> (:place-aspects work) (update-keys a/kebab-key) (update-vals str/trim))
        work (some-> work (assoc :item item) (cond-> (nil? item) (dissoc :item))
                     (cond-> (contains? work :place-aspects) (assoc :place-aspects place-aspects)))]
    (if-let [p (work-problem work)]
      {:error p}
      (assoc v :work (cond-> {:outcome (keyword (:outcome work))}
                       item (assoc :item item)
                       (seq place-aspects) (assoc :place-aspects place-aspects)
                       true (merge place-text))))))

(defn redescribed-problem
  "Why the judge can't rewrite descriptions as `entries` say, or nil: each
  names the place or a focus thing of the job once, not one that's gone or
  absorbed; an item takes a `desc`, the place a `desc` or a `detail`."
  [world job things removed entries]
  (let [by-id (into {} (map (juxt :id identity)) things)
        focus (set (map :id (item-work/focus-things world job)))
        allowed (filter #(or (:room? %) (and (focus (:id %)) (not (:person? %)))) things)
        ids (map :thing entries)]
    (cond
      (not= (count ids) (count (distinct ids))) "rewrite each thing's description only once"
      :else
      (first (for [{:keys [thing desc detail]} entries
                   :let [it (by-id thing)]]
               (cond
                 (not (some #(= thing (:id %)) allowed))
                 (str "redescribed may name only the place or the things worked on: " (ids-or-none allowed) "; not " thing)
                 (removed thing) (str "the " (:name it) " (" thing ") is gone or put away; don't rewrite its description")
                 (and detail (not (:room? it))) "only the place has a detail; give a thing only desc"
                 (and (str/blank? desc) (str/blank? detail)) (str "give " thing " a new desc" (when (:room? it) " or detail"))))))))

(defn- with-redescribed
  "`v` (a checked verdict) with the checked rewritten descriptions under
  :redescribed ([{:item id :desc d :was old} or {:place id :desc? :detail?
  :was {...}}]), leaving out text that doesn't change, or the reason they
  won't do."
  [v world job things {:keys [redescribed]}]
  (let [removed (into (set (map :thing (:gone v))) (map :thing (:absorbed v)))
        by-id (into {} (map (juxt :id identity)) things)
        entries (for [{:keys [thing desc detail]} redescribed]
                  {:thing thing :desc (some-> desc str/trim not-empty) :detail (some-> detail str/trim not-empty)})]
    (if-let [p (redescribed-problem world job things removed entries)]
      {:error p}
      (let [out (vec (for [{:keys [thing desc detail]} entries
                           :let [it (by-id thing)
                                 place? (:room? it)
                                 old (if place? (space/location world thing) it)
                                 desc (when (not= desc (:desc old)) desc)
                                 detail (when (and place? (not= detail (:detail old))) detail)]
                           :when (or desc detail)]
                       (cond-> {(if place? :place :item) thing}
                         desc (assoc :desc desc)
                         detail (assoc :detail detail)
                         true (assoc :was (cond-> {} desc (assoc :desc (:desc old)) detail (assoc :detail (:detail old)))))))]
        (cond-> v (seq out) (assoc :redescribed out))))))

(defn- verdict [world arguments things inner-config job relations-config]
  (let [act? (:act? job)
        work? (work-job? job)
        {:keys [args error]} (a/decode-args {:args (answer-schema inner-config act? relations-config work?)} arguments)
        v (when-not error (checked-verdict world args things (filter :container things) false job))
        v (if (or error (:error v)) v (with-physical v world job things args act?))
        v (if (or error (:error v) act?) v (with-redescribed v world job things args))
        v (if (or error (:error v) (not work?)) v (with-work v args))
        v (if (or error (:error v) (nil? inner-config)) v (with-inner v inner-config world things (:inner args)))]
    (cond error {:error error}
          (or (:error v) (nil? relations-config)) v
          :else (with-relations v relations-config world things (:relations args)))))

(defn judgement
  "Read a judge response: {:verdict v :replies [...]} or {:error reason
  :replies [...]}, where :replies are the messages to send back (a reply to
  each tool call, or a reminder if it made none). Only the first `judge`
  call counts. `things` are the judged things (see `judged-things`). With
  the scenario's :inner as `inner-config`, the verdict's :inner holds the
  checked changes to the judged people's inner state, and with the
  scenario's :relations as `relations-config` its :relations the entries
  added among them ({:keep :entries}, see relations/checked-entries). The
  verdict's :physical holds the changes to bodies (see `physical-changes`),
  and for an immediate act (a `job` with :act?) :moved the things it moved."
  ([response world things] (judgement response world things nil nil))
  ([response world things inner-config] (judgement response world things inner-config nil))
  ([response world things inner-config job] (judgement response world things inner-config job nil))
  ([response world things inner-config job relations-config]
   (adjudication/answer "judge" response #(verdict world % things inner-config job relations-config))))

(defn mock-judge
  "Focused things get cleanliness just seen to, and the people named who are
  still here a state just seen to; the worker is left alone unless named,
  and unfocused pastimes are quiet. An immediate act changes nothing, but
  taking hold of people and fixed things succeeds, and letting go of them
  or setting them down does too. A work's
  job comes out as planned."
  [{:keys [world job stopped-early?]}]
  {:tool :judge
   :args (cond-> (assoc (cond
                  (:custody job) {:moved (vec (for [id (concat (:people job)
                                                               (:holding job))]
                                                {:item id :to (if (= :take (:custody job)) (:actor job) "place")}))}
                  (:act? job) {}
                  :else
                  {:changes (into (mapv (fn [t] {:thing (:id t) :aspect "cleanliness" :value "just seen to"})
                                        (item-work/focus-things world job))
                                  (for [id (item-work/judged-people world job) :when (some #{id} (:people job))]
                                    {:thing id :aspect "state" :value "just seen to"}))})
                :summary (if (:act? job)
                           (str (:name (w/agent world (:actor job))) " acts: " (:doing job) ".")
                           (item-work/neutral-summary world job stopped-early?)))
           (work-job? job) (assoc :work {:outcome "as-planned"}))})
