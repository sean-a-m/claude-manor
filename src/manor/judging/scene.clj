(ns manor.judging.scene
  "The scene judge: what the prompt holds, its one tool, the judged things
  as JSON and its mock. The checks on its answer, and the answer's schema,
  are in manor.judging.scene.verdict; `judgement`, which reads an answer, is
  re-exposed here beside `judge-request`. The other judges share its JSON
  helpers (`judged-json`, `containers-json`, `pretty`)."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [malli.json-schema :as mjs]
            [manor.clock :as clock]
            [manor.core.between :as between]
            [manor.core.custody :as custody]
            [manor.core.inner :as inner]
            [manor.core.items :as items]
            [manor.core.items.work :as item-work]
            [manor.core.people :as people]
            [manor.core.physical :as physical]
            [manor.judging.scene.verdict :as verdict]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def judgement
  "Read a judge response (manor.judging.scene.verdict/judgement)."
  verdict/judgement)

(defn- judge-tool [world inner-config act? work?]
  {:type "function"
   :function {:name "judge"
              :description (prompts/render world "judges/tools/judge.md"
                                           {:activity (if act? "act" "work")
                                            :advised-aspect items/advised-aspect :max-summary items/max-summary
                                            :inner (if inner-config (str (prompts/render world "judges/tools/judge-inner.md" {}) " ") "")
                                            :effects (if act?
                                                       (prompts/render world "judges/tools/judge-act.md" {})
                                                       (str (prompts/render world "judges/tools/judge-work.md" {:max-made items/max-made})
                                                            (when work? (prompts/render world "judges/tools/judge-work-order.md" {}))))})
              :parameters (mjs/transform (verdict/answer-schema inner-config act? work?))}})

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
  (people/outlook) too. Custody links are shown as others see them
  (:with, :charge; manor.core.custody/shown-to-others)."
  [world inner-config people]
  (mapv (fn [{:keys [id person?] :as p}]
          (cond-> (select-keys p (if person?
                                   [:id :name :appearance :aspects :physical :impediments :dead :doing :carrying]
                                   [:name :physical :impediments :dead :doing]))
            (:physical p) (assoc :physical (physical/judge-view world id))
            (and inner-config person?) (-> (merge (select-keys (w/agent world id) [:persona :situation]))
                                           (people/with-outlook world id))
            inner-config (assoc :inner (inner/judge-view inner-config world id))
            true (merge (custody/shown-to-others world nil id))
            person? (assoc :person true)))
        people))

(defn- custody-named
  "The people and fixed things a custody act (take-hold, a judged
  put-down) is about, by name and id: \"Slade (slade), Wardrobe (wardrobe)\"."
  [world {:keys [people holding]}]
  (str/join ", " (concat (map #(str (:name (w/agent world %)) " (" % ")") people)
                         (for [id holding :let [it (items/item world id)]]
                           (str (:name it) " (" id ")")))))

(defn judge-request
  "The scene judge's request, built from the worker's judge view
  (manor.core.items.work/judge-view on `world` and the run's `events`):
  the scene, what lies between, people and their custody, what the worker
  carries, the weather and their shared recent lines, all as the worker
  knows them (manor.knowledge/world-for); also the place's store-profile
  when it has one (what a shop keeps for sale), and the worker's order
  books and pending orders from the scenario's :items :orders (a map of
  scene keys, see deliveries/judge-orders), if any. For a work's job, the
  scenario's :items :work-brief, (fn [world job] {:instructions :section}),
  adds its instructions to the system message and its section (headed The
  work) after the activity, and the tool asks for `work`. The scenario's
  hooks are given the projected world too. `uncovered`, the names of
  hidden things the worker has just come on, adds a line after what
  they're doing."
  [scenario world job {:keys [minutes stopped-early? luck events uncovered]}]
  (let [act? (:act? job)
        {seen :world :keys [location seen-from held weather recent
                            place focus carried also-here containers people]} (item-work/judge-view world events job)
        work? (verdict/work-job? job)
        work-brief (when work? (when-let [f (get-in scenario [:items :work-brief])] (f seen job)))
        worker (w/agent seen (:actor job))
        brief (when-let [f (get-in scenario [:items :judge-brief])] (f seen))
        suggested (get-in scenario [:items :aspect-keys])
        inner-config (:inner scenario)
        place (cond-> place
                (:detail location) (assoc :detail (:detail location))
                (not (str/blank? (:store-profile location))) (assoc :store_profile (:store-profile location))
                (seq seen-from) (assoc :between seen-from))
        scene-json (cond-> {:place (dissoc place :room?)
                            :focus (judged-json focus (map :id containers))}
                     (seq carried) (assoc :carried (judged-json carried)))
        scene-json (assoc scene-json
                          :also_here (judged-json also-here)
                          :containers (containers-json (:place job) containers)
                          :people (people-json seen inner-config people) :recent recent)
        orders (when-let [f (get-in scenario [:items :orders])] (f seen (:actor job)))
        scene-json (cond-> scene-json
                     (:reference job) (assoc :reference (:reference job))
                     (seq orders) (merge orders))]
    {:tools [(judge-tool seen inner-config act? work?)]
     :messages
     [{:role "system"
       :content (str (judge-instructions seen)
                     (when (seq suggested)
                       (str "\n\n## Suggested aspect keys\n"
                            (str/join "\n" (for [[k gloss] (sort-by key suggested)] (str "- " (name k) ": " gloss)))))
                     (when inner-config (str "\n\n" (inner/instructions seen inner-config)))
                     (when-not (str/blank? (:instructions work-brief)) (str "\n\n" (:instructions work-brief)))
                     (when-not (str/blank? brief) (str "\n\n## The setting\n" brief)))}
      {:role "user"
       :content (str "# The activity\n\n"
                     "- Time: " (clock/world-label seen (:round seen)) "\n"
                     (apply str (map #(str % "\n") weather))
                     (when act? "- An immediate act, a few minutes: done to the people named, judged at once\n")
                     (if act? "- Actor: " "- Worker: ") (:name worker) (when-not (str/blank? (:persona worker)) (str ". " (:persona worker))) "\n"
                     "- Place: " (:name location (:place job)) "\n"
                     "- Doing: " (:doing job) "\n"
                     (when (seq uncovered)
                       (str (prompts/render seen "judges/scene-uncovered.md" {:things (str/join ", " uncovered)}) "\n"))
                     (when (and act? (seq (:people job)))
                       (str "- On: " (str/join ", " (map #(str (:name (w/agent seen %)) " (" % ")") (:people job))) "\n"))
                     (when-let [c (:custody job)]
                       (str (prompts/render seen (str "judges/custody-" (name c) ".md")
                                            {:actor (:actor job)
                                             :people (custody-named seen job)})
                            "\n"))
                     "- Carrying: " (if (seq held)
                                      (str/join ", " (map #(str (:name %) " (" (:id %) (when (:fixed? %) ", fixed: they are moving it") ")") held))
                                      "nothing")
                     "\n"
                     (when-not act? (str "- Time worked: " minutes " minutes" (if stopped-early? "; they stopped early" ", as planned") "\n"))
                     "- Luck: " luck "\n\n"
                     (when-not (str/blank? (:section work-brief)) (str (:section work-brief) "\n\n"))
                     "## The scene\n```json\n"
                     (json/write-value-as-string scene-json pretty)
                     "\n```\n\nCall `judge` now.")}]}))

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
           (verdict/work-job? job) (assoc :work {:outcome "as-planned"}))})
