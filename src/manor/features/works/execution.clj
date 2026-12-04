(ns manor.features.works.execution
  "Carrying out works (manor.features.works): do-work, the scene judge's brief
  for a work's job, and the outcome (:works/done, :works/failed)."
  (:require [clojure.string :as str]
            [manor.clock :as clock]
            [manor.core.items :as items]
            [manor.knowledge :as knowledge]
            [manor.core.occupation :as occupation]
            [manor.core.purchases :as purchases]
            [manor.core.space :as space]
            [manor.features.works.record :refer [aspect-list away? place-alter? place-name targeted-install? with-worker? work-order work-orders work-place]]
            [manor.features.works.orders :refer [entry-removed known-reason stock-reason]]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; do-work: a phase as an ordinary timed item job

(defn current-phase
  "The index of work `wo`'s first phase not yet complete, or nil."
  [wo]
  (first (keep-indexed (fn [i {:keys [minutes done]}] (when (< done minutes) i)) (:phases wo))))

(defn- remaining [phase] (- (:minutes phase) (:done phase)))

(defn job-for
  "The item job carrying out work `id`, or nil."
  [world id]
  (first (filter #(= id (get-in % [:work-order :id])) (items/jobs world))))

(defn- work-target-reason
  "Why the thing of work `wo` can't be worked on now, or nil: it must still
  exist and not be carried. A targeted install brings its thing from
  wherever it lies in the home as part of the job, so the worker needn't
  be with it, nor a way open to it (docs/archived/works-away-design.md 4); a rule
  that they must belongs here, the one place it would be checked."
  [world {:keys [id target kind]}]
  (let [it (items/item world target)]
    (cond (nil? it) (str "the thing work " id " was for is no longer there")
          (:custodian (items/outermost world it))
          (str "someone is carrying the " (:name it) ", which must be set down to be worked on")
          (= :remove kind) (stock-reason it))))

(defn earliest-return
  "The earliest time the worker of away work `wo` may give for coming back
  if they leave now: `away-days` from now."
  [world wo]
  (.plusDays (clock/now world) (long (:away-days wo))))

(defn- earliest-text [world wo]
  (str "take-leave with a return time on or after " (clock/when-label world (earliest-return world wo))))

(defn has-target?
  "Does the worker of work `wo` have its target in their custody (got with
  `take-hold`, or `take` for a thing not fixed), to take away with them?"
  [world {:keys [worker target]}]
  (with-worker? world target worker))

(defn- getting-text
  "How the worker gets work `wo`'s thing into their custody: `take-hold`
  for a fixed thing, `take` for another."
  [world {:keys [target] :as wo}]
  (let [it (items/item world target)
        place (work-place world wo)]
    (str (if (:fixed? it)
           (str "take hold of the " (:name it target) " with take-hold {of: [\"" target "\"]}")
           (str "take the " (:name it target) " with take {item: \"" target "\"}"))
         (when place (str " in the " (place-name world place) " (" place ")")))))

(defn away-next
  "The worker's next step for away work `wo` not yet away: for an alter,
  get its thing into their custody (`getting-text`) unless they have it,
  then leave with a late enough return time; for a fabricate, only leave."
  [world {:keys [kind target back-at] :as wo}]
  (let [thing (str "the " (:name (items/item world target) target))]
    (cond (and (= :alter kind) (has-target? world wo))
          (str "you have " thing "; " (earliest-text world wo) ", and bring " thing " back done")
          (= :alter kind) (str (getting-text world wo) "; then " (earliest-text world wo) ", and bring " thing " back done")
          :else (str (earliest-text world wo) "; it will be left at the "
                     (place-name world (or back-at (:place wo))) " when you come back"))))

(defn do-work-reason
  "Why `actor` can't carry out work `id` now, or nil: they must be its
  worker, it accepted, they at the work's place, its target still there
  and not carried, and nobody already at it. A work done away has nothing
  to do here: the reason says the next step (`away-next`)."
  [world actor {:keys [id]}]
  (let [{:keys [worker status target] :as wo} (work-order world id)
        place (when wo (work-place world wo))]
    (or (known-reason world actor id)
        (when (not= actor worker) (str "work " id " isn't yours to carry out"))
        (when (and (away? wo) (= :accepted status))
          (str "work " id " is done away, not here: " (away-next world wo)))
        (when (not= :accepted status) (str "work " id " is " (name status) "; only an accepted work can be carried out"))
        (when target (work-target-reason world wo))
        (when (not= place (space/location-of world actor))
          (str "work " id " is done in the " (place-name world place) " (" place "); go there first"))
        (when-let [job (job-for world id)]
          (str "work " id " is already being carried out (" (:id job) "); it ends as the next round starts, "
               "then use do-work again to go on")))))

(defn do-work-events
  "The job for the current phase (seen by nobody), with a :work-order
  reference {:id :phase}, its :doing the phase's text and its length the
  phase's minutes not yet worked, and the occupation that carries the job
  id (seen by everyone here). The target is the job's item; an install, a
  fabricate or an alter with no target works on the place itself (a targeted install's thing comes
  from elsewhere, and the work section names it). Job ids come from the
  world's event count, as for spend-time."
  [world actor {:keys [id]}]
  (let [{:keys [kind target phases] :as wo} (work-order world id)
        i (current-phase wo)
        {:keys [doing] :as phase} (nth phases i)
        place (space/location-of world actor)
        job-id (str "job-" (inc (:seq world)))
        due (+ (:round world) (clock/rounds world (remaining phase)))]
    [{:type :item/work-begun :visible-to :operator
      :data {:id job-id :actor actor :items [(if (or (#{:install :fabricate} kind) (place-alter? wo)) place target)] :doing doing
             :place place :started (:round world) :due due :work-order {:id id :phase i}}}
     (assoc-in (occupation/occupy world actor doing due) [:data :job] job-id)]))

(defn- yours-to-do-work? [world actor]
  (boolean (some #(and (= :accepted (:status %)) (= actor (:worker %))) (vals (work-orders world)))))

(def do-work-action
  {:name :do-work
   :doc (prompts/doc "docs/works/do-work.md")
   :roles :all
   :kind :final
   :available? yours-to-do-work?
   :args [:map [:id :string]]
   :valid? do-work-reason
   :effect do-work-events})

;; Ending a phase's job: progress, or the phase done.

(defmethod w/apply-event :works/progressed [world {:keys [data]}]
  (assoc-in world [:state :work-orders (:id data) :phases (:phase data) :done] (:done data)))

(defmethod w/apply-event :works/phase-done [world {:keys [data]}]
  (update-in world [:state :work-orders (:id data)]
             #(-> % (assoc-in [:phases (:phase data) :done] (get-in % [:phases (:phase data) :minutes]))
                  (assoc :status :finishing))))

(defmethod n/describe :works/progressed [{:keys [data]} _]
  (let [{:keys [id done minutes]} data]
    (str "Work " id ": " done " of " minutes " minutes done. Use do-work with id \"" id "\" to go on with it.")))

(defmethod n/describe :works/phase-done [{:keys [data]} _]
  (str "Work " (:id data) ": the work is carried out; what came of it remains to be seen."))

;; ---------------------------------------------------------------------------
;; The scene judge's brief for a work's job

(defn worker-fitness
  "What the worker is, for weighing them against the work: their contact's
  line if they're known as a contact, else their position's title."
  [world worker]
  (let [contact (first (filter #(= worker (:agent-id %)) (vals (get-in world [:state :contacts]))))
        title (get-in world [:state :positions (:role (w/agent world worker)) :title])]
    (cond contact (str "a " (:line contact) " (by trade)")
          title title
          :else "no particular position or trade")))

(defn- aspects-text
  "Aspects as \" (key: value; ...)\", or nothing without any."
  [aspects]
  (when (seq aspects)
    (str " (" (str/join "; " (map (fn [[k v]] (str (name k) ": " v)) aspects)) ")")))

(defn work-section
  "The scene judge's \"## The work\" section for `job`, a phase of work `wo`."
  [world job wo]
  (let [{:keys [kind summary who phases item target place-aspects place-desc place-detail]} wo
        phase (get-in job [:work-order :phase])
        it (some->> target (items/item world))
        from (when (and it (targeted-install? wo)) (items/place-of world it))]
    (str "## The work\n\n"
         "- Kind: " (name kind) "\n"
         "- Plan: " summary "\n"
         "- Who should do it: " who "\n"
         "- This phase: " (get-in phases [phase :doing]) " (phase " (inc phase) " of " (count phases) ")\n"
         (when item (str (if (= :alter kind)
                           (str "- As it will be: " (:name it target) ": ")
                           (str "- Planned thing: " (:name item) ": "))
                         (:desc item) (aspects-text (:aspects item)) "\n"))
         (when target (str (if (targeted-install? wo) "- Fitted here: " "- Worked on: ") (:name it target) " (" target ")"
                           (when it (str ": " (:desc it) (aspects-text (:aspects it))))
                           (when (and from (not= from (:place job))) (str "; brought from the " (place-name world from)))
                           "\n"))
         (when (place-alter? wo)
           (let [loc (space/location world (:place job))]
             (str "- Worked on: the place itself, the " (:name loc) " (" (:place job) ")" (aspects-text (:aspects loc)) "\n"
                  "- As the place will be: its aspects " (aspect-list place-aspects) "\n"
                  (when place-desc (str "- Its desc will read: " place-desc "\n"))
                  (when place-detail (str "- Its detail will read: " place-detail "\n")))))
         "- The worker is: " (worker-fitness world (:worker wo)))))

(defn work-brief
  "The scenario's :items :work-brief: for a work's job, the scene judge's
  instructions on works and the work's section."
  [world job]
  (when-let [wo (work-order world (get-in job [:work-order :id]))]
    {:instructions (prompts/render world "judges/scene-work.md" {})
     :section (work-section world job wo)}))

;; ---------------------------------------------------------------------------
;; The outcome (decision 6): the scene judge's `work` entry applied

(defn- outcome-audience
  "Who sees a work's outcome: everyone at the job's place, the worker, the
  planner and the orderer."
  [world {:keys [place]} wo]
  (into (space/present world place) (remove nil? [(:worker wo) (:planner wo) (:orderer wo)])))

(defn- judged-place-aspects
  "The place's aspects as an alter of the place leaves them: the judge's
  `place-aspects` for a flawed work if it gave them, else the planned ones."
  [wo {:keys [outcome place-aspects]}]
  (if (and (= :flawed outcome) place-aspects) place-aspects (:place-aspects wo)))

(defn- makes-new?
  "Does work `wo` make a new thing: an untargeted install or a fabricate?"
  [{:keys [kind] :as wo}]
  (or (= :fabricate kind) (and (= :install kind) (not (targeted-install? wo)))))

(defn- judged-place-text
  "The place's new desc and detail as an alter of the place leaves them,
  each the judge's for a flawed work if it gave one, else the planned one;
  only those that change (`:place-desc`, `:place-detail`)."
  [wo {:keys [outcome] :as work}]
  (let [flawed (when (= :flawed outcome) (select-keys work [:place-desc :place-detail]))]
    (merge (select-keys wo [:place-desc :place-detail]) flawed)))

(defn- judged-item
  "The thing as the work leaves it: the judge's `item` for a flawed work if
  it gave one, else the planned one (nil for a targeted install, which
  plans none); its desc and aspects, and for a new thing its name (a
  flawed new thing with no name keeps the planned one). An alter's has no
  name: the thing keeps its own."
  [wo {:keys [outcome item]}]
  (let [planned (:item wo)
        judged (if (and (= :flawed outcome) item) item planned)
        named (when (makes-new? wo) {:name (or (:name judged) (:name planned))})]
    (merge (select-keys judged [:desc :aspects]) named)))

(defn- installed-item
  "The new fixed thing an untargeted install or a fabricate leaves at
  `place` (`judged-item`), owned by the paying account. A fresh id on
  `world`."
  [world wo place work]
  (items/new-item world (assoc (judged-item wo work)
                               :place place :fixed? true :owner (:account wo "household"))))

(defn- left-behind
  "Ids of the things directly inside `target`: a removal leaves them at its place."
  [world target]
  (vec (sort (map :id (filter #(= target (:in %)) (items/all world))))))

(defn outcome-events
  "The events that apply work `wo`'s outcome after its last phase's `job`:
  :works/done or :works/failed, from the judge's `work` ({:outcome :item?}).
  With no checked verdict (the judge failed), the work counts as done as
  planned, as the job's neutral summary says. A work whose target is gone
  fails whatever the judge said, and a targeted install whose thing is
  being carried fails too (nobody can fit it)."
  [world job wo work]
  (let [{:keys [id kind target fate]} wo
        {:keys [outcome] :as work} (or work {:outcome :as-planned})
        it (when target (items/item world target))
        place (:place job)
        base (cond-> {:id id :kind kind :worker (:worker wo) :place place :outcome outcome}
               (away? wo) (assoc :away? true))
        ev (fn [type data] {:type type :visible-to (outcome-audience world job wo) :data (merge base data)})]
    (cond
      (and target (nil? it))
      [(ev :works/failed {:target target :reason :gone})]

      (and (targeted-install? wo) (:custodian (items/outermost world it)))
      [(ev :works/failed {:target target :target-name (:name it) :reason :carried})]

      (and (= :remove kind) (stock-reason it))
      [(ev :works/failed {:target target :target-name (:name it) :reason :stocked})]

      (and (place-alter? wo) (= :failed outcome))
      [(ev :works/failed {:reason :judged :place-alter? true})]

      (place-alter? wo)
      (let [after (judged-place-aspects wo work)
            now (:aspects (space/location world place))]
        [(ev :works/done (merge {:place-alter? true :place-aspects after
                                 :removed (vec (sort (remove (set (keys after)) (keys (:place-aspects-before wo)))))
                                 :changed (into {} (remove (fn [[k v]] (= v (get now k)))) after)}
                                (judged-place-text wo work)))])

      (= :failed outcome)
      [(ev :works/failed (cond-> {:reason :judged}
                           it (assoc :target target :target-name (:name it))
                           (makes-new? wo) (assoc :item-name (get-in wo [:item :name]))))]

      (makes-new? wo)
      [(ev :works/done {:item (installed-item world wo place work)})]

      (= :install kind)
      [(ev :works/done (cond-> {:target target :target-name (:name it) :from (items/place-of world it)}
                         (and (= :flawed outcome) (:item work)) (assoc :item (judged-item wo work))))]

      (= :alter kind)
      [(ev :works/done {:target target :target-name (:name it) :item (judged-item wo work)})]

      :else
      [(ev :works/done {:target target :target-name (:name it) :fate fate
                        :from (items/place-of world it) :left (left-behind world target)})])))

(defn- settle
  "Work `id` at `status`, with its outcome recorded."
  [world {:keys [id outcome reason]} status]
  (update-in world [:state :work-orders id]
             #(cond-> (assoc % :status status :outcome outcome) reason (assoc :failure reason))))

(defn- kept-aspects
  "`aspects` (the thing as a work leaves it) with the `stock` and `lacking`
  the thing has now kept as they are: a work on a thing doesn't change
  what is kept in it. An `amount` uses no slot (items/counted-aspects): the
  work's own, if it gives one, else the thing's. Should they leave more than items/max-aspects
  (stock gained after planning), the work's own come in key order until full."
  [now aspects]
  (let [kept (select-keys now (conj items/container-aspects :amount))
        own (apply dissoc aspects :amount items/container-aspects)]
    (cond-> (into kept (take (- items/max-aspects (count (items/counted-aspects kept))) (sort-by key own)))
      (:amount aspects) (assoc :amount (:amount aspects)))))

(defn- altered
  "The world with item `id` as an alter leaves it: the same id, name,
  place, owner and the rest, with `item`'s desc (through
  `items/redescribe`) and aspects (the thing as it now is, with its stock
  and lacking as they are when the work is done, see `kept-aspects`; no
  aspects and no stock leaves it none)."
  [world id item]
  (-> world
      (items/redescribe {:item id :desc (:desc item)})
      (update-in [:items id] #(let [aspects (kept-aspects (:aspects %) (:aspects item))]
                                (cond-> (dissoc % :aspects) (seq aspects) (assoc :aspects aspects))))))

(defn- brought-back
  "Item `id`, if `worker` still has it (`with-worker?`), out of their hands
  and set down fixed at `place`: a thing back from a work done away. A
  thing no longer with them (by some other path) isn't moved."
  [world id worker place]
  (if (with-worker? world id worker)
    (update-in world [:items id] #(-> % (dissoc :custodian :in) (assoc :place place :fixed? true :touched (:round world))))
    world))

(defn- apply-done
  "The structural change of a work done: a new fixed item (an untargeted
  install or a fabricate), a thing brought to the work's place and fixed
  there (a targeted install; a flawed one with the judge's `item` if it
  gave one, since the thing may lie outside the judged scene), a thing changed in place (an alter),
  or a thing removed with what it held left at its place. An alter
  done away also brings its thing back (`brought-back`): its place is
  where it's left. An alter of the place itself sets the judged aspects
  (the whole set after the work, as an alter's item gives the thing's) and
  removes those the place had when planned that the set leaves out
  (`:removed`); aspects it gained since (the scene judge's side effects of
  the work itself, say) stay; a new desc or detail it gives is set through
  `items/redescribe`."
  [world {:keys [kind item target place fate from left away? worker place-aspects removed place-desc place-detail]}]
  (let [round (:round world)]
    (case kind
      (:install :fabricate)
      (if target
        (cond-> (update-in world [:items target] #(-> % (dissoc :custodian :in) (assoc :place place :fixed? true :touched round)))
          item (altered target item))
        (assoc-in world [:items (:id item)] (assoc item :touched round)))
      :alter (if target
               (cond-> (altered world target item)
                 away? (brought-back target worker place))
               (-> (items/place-aspects-changed world place place-aspects removed)
                   (items/redescribe {:place place :desc place-desc :detail place-detail})))
      :remove (-> (reduce (fn [w id] (update-in w [:items id] #(-> % (dissoc :in) (assoc :place from :touched round))))
                          world left)
                  (items/remove-items [target] fate)))))

(doseq [t [:works/done :works/failed]]
  (defmethod knowledge/subjects t [{:keys [data]}]
    (concat (knowledge/typed :location [(:place data) (:from data)])
            (knowledge/typed :item (concat [(:target data) (get-in data [:item :id])] (:left data))))))

(defmethod w/apply-event :works/done [world {:keys [data]}]
  (-> world
      (apply-done data)
      (settle data :done)
      (cond-> (get-in data [:item :id]) (assoc-in [:state :work-orders (:id data) :made] (get-in data [:item :id])))
      (purchases/work-settled (:id data) :done (:outcome data))))

(defmethod w/apply-event :works/failed [world {:keys [data]}]
  (-> world
      (cond-> (:away? data) (brought-back (:target data) (:worker data) (:place data)))
      (settle data :failed)
      (purchases/work-settled (:id data) :failed nil)))

(defn- flaw-note [outcome] (when (= :flawed outcome) ", though not as well as it should be"))

(defn- describe-return
  "A work done away brought back: what is left at the meeting place."
  [{:keys [id kind worker place item target target-name outcome]} names]
  (str (n/who names worker) " is back with work " id ": "
       (if (= :alter kind)
         (str "the " target-name " (" target "), altered")
         (str "the " (:name item) " (" (:id item) ")"))
       (flaw-note outcome) ", left at the " (n/place names place) "."))

(defmethod n/describe :works/done [{:keys [data]} names]
  (let [{:keys [id kind worker place item target target-name from fate left outcome]} data
        who (n/who names worker)]
    (if (:away? data)
      (describe-return data names)
    (str who " finishes work " id ": "
         (case kind
           :install (if target
                      (str "fitting the " target-name " (" target ") in the " (n/place names place)
                           (when (and from (not= from place)) (str ", brought from the " (n/place names from))))
                      (str "putting in the " (:name item) " (" (:id item) "), in the " (n/place names place)))
           :fabricate (str "making the " (:name item) " (" (:id item) "), fixed in the " (n/place names place))
           :alter (if (:place-alter? data)
                    (str "altering the " (n/place names place)
                         (when (seq (:changed data)) (str ": " (str/join "; " (vals (:changed data))))))
                    (str "altering the " target-name " (" target ")"))
           :remove (str "taking away the " target-name " (" fate ")"
                        (when (seq left) (str "; what was in it is left in the " (n/place names place)))))
         (flaw-note outcome) "."))))

(defmethod n/describe :works/failed [{:keys [data]} names]
  (let [{:keys [id kind worker place target target-name item-name reason away?]} data]
    (if (and away? (= :judged reason))
      (str (n/who names worker) " is back with work " id ", but nothing came of it: "
           (if (= :alter kind)
             (str "the " target-name " (" target "), unchanged, left at the " (n/place names place))
             (str "no " item-name " made"))
           ".")
    (str "Work " id " by " (n/who names worker) " comes to nothing: "
         (cond (= :gone reason) (str "what it was for, the " (get names [:item target] target) ", is no longer there")
               (= :carried reason) (str "someone is carrying the " target-name ", which can't be fitted")
               (= :stocked reason) (str "the " target-name " still holds its stock, so it can't be taken away until it is emptied")
               item-name (str "no " item-name " " (if (= :fabricate kind) "made" "put in") ", in the " (n/place names place))
               (:place-alter? data) (str "nothing about the " (n/place names place) " is changed")
               (= :alter kind) (str "nothing about the " target-name " is changed")
               :else (str "it leaves the " target-name " where it was"))
         "."))))

(defn after-job
  "A scenario :after-job hook (manor.engine.work): when the job of a work's
  phase ends, the events that record it. Stopped early, the minutes worked
  add up on the phase (:works/progressed); finished, the phase is complete
  (:works/phase-done) and, for the last phase, the outcome follows from the
  scene judge's `work` (`outcome-events`). Nothing for other jobs, or a job
  dropped or ended with no time worked."
  [world job {:keys [outcome minutes]} result]
  (when-let [{:keys [id phase]} (:work-order job)]
    (let [wo (work-order world id)
          {:keys [done] total :minutes} (get-in wo [:phases phase])
          worker #{(:worker wo)}
          last? (= phase (dec (count (:phases wo))))]
      (cond
        (= :finished outcome)
        (cond-> [{:type :works/phase-done :visible-to worker :data {:id id :phase phase}}]
          last? (-> (into (outcome-events world job wo (get-in result [:verdict :work])))
                    (into (entry-removed world id))))

        (and (= :stopped outcome) (pos? minutes))
        [{:type :works/progressed :visible-to worker
          :data {:id id :phase phase :minutes total :done (min total (+ done minutes))}}]))))
