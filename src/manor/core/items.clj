(ns manor.core.items
  "Items: objects with a description and a few aspects that lie in a place or
  are carried by an agent. An opt-in engine module, like manor.core.space: a
  scenario turns it on with the key :items (a map, possibly empty), and its
  :init may return starting :items.

  World shape:
    :items {\"china-cabinet\" {:id \"china-cabinet\" :name \"China cabinet\"
                              :desc \"A glass-fronted walnut cabinet.\"   ; 1-400 chars; changed only by `redescribe` (a judge's redescription or a works alter)
                              :aspects {:cleanliness \"dusty\"            ; optional: at most 4 besides an amount, keys
                                        :repair \"the glass cracked\"}    ;   [a-z-], values 1-200 chars (advise 100)
                              :place \"drawing-room\"   ; exactly one of :place (a location id)
                              ;; :custodian \"hale\"       ;   or :custodian (an agent id)
                              ;; :in \"sideboard\"      ;   or :in (the id of a container item)
                              :owner \"household\"      ; optional: an agent id or any label; not enforced
                              :fixed? true            ; optional: furniture, can't be taken
                              :consumable? true       ; optional: food, fuel, soap: work may use it up
                              ;; :drawn-from \"pantry\" ; optional: drawn from that container's stock (see `drawn-item`)
                              :container :open        ; optional: holds things; :open shows them to
                                                      ;   the room, :closed only to `open`; only a
                                                      ;   container may have :stock and :lacking aspects
                              ;; :serves [\"kitchen\"]  ; optional, unused by the bundled worlds: a
                                                      ;   container in scope of work at these places too
                              ;; :waiting {:for \"thorne\" :keeper \"garland\" :at \"poulterer\" :since 12}
                              ;;   optional: goods kept for someone; see `waiting?`
                              ;; :text \"Dear Mother, ...\"  ; optional: words written on it, 1-2000 chars,
                              ;;   only `write` adds to them; never shown but by `read`
                              ;; :summary-cache \"A character for ...\" ; optional: the reader judge's
                              ;;   summary of what it says, kept for later reads; engine and judge only
                              ;;   (manor.judging.read, docs/archived/written-text-design.md)
                              :touched 12}}           ; set by the reducers: the round it was last
                                                      ;   taken, put down or in, given or changed
    :items-dirty #{\"larder-shelves\"}  ; set by the reducers: containers whose contents
                                      ;   changed with no judge, for the tidy judge
    :items-gone {\"beef-stock\" {:name \"Beef stock\" :place \"kitchen\"
                                :round 12 :fate \"eaten at supper\"}}

  A carried item goes wherever its custodian goes (the person carrying it;
  manor.core.custody), and things in a container go
  wherever it goes, with no events. The world has :items once the first item
  is added, so worlds without items are unchanged. Gone items keep their
  names under :items-gone, so older lines still read, and their ids are never
  given out again.

  An item's identity matters to code only where a mechanic needs it (see
  `identity-bound?`); everything else may be turned into an aspect of
  something and made again from one.

  Goods left at a shop for someone are ordinary items with a :waiting
  marker: who they're for, who keeps them, where and since when. They're
  shown as waiting only while they're there (see `waiting?`); the reducers
  drop the marker once they're taken, given, put down or packed away from it.

  Timed activities (`spend-time`, with `work-on` as an alias; clock required) are jobs:
    :item-jobs {\"job-41\" {:id \"job-41\" :actor \"hale\" :items [\"china-cabinet\"]
                           :doing \"dusting the china cabinet\" :place \"drawing-room\"
                           :started 12 :due 15}}
  The worker is occupied until :due, with the job id in their :busy :job.
  Nothing changes until the work is over: at the start of the round it
  ends, the engine asks a judge (a narrow model call, never seen by the
  characters) what the activity did to its local scene (place, focus,
  other visible items and every container here with all it holds), checks
  the answer and records it as :item/work-done: changed aspects, things gone
  as separate things (used up, or kept only as an aspect of what they were
  left on), at most two things made or drawn from a container's stock, and
  things absorbed into a container's stock.

  Every container is a store (docs/containers-as-stores-design.md): it holds
  its tracked contents and the untracked things its `stock` aspect
  describes, and nothing else; its `lacking` aspect records what people
  would look for in it and not find.
  A container whose contents change with no judge involved (something put
  in, taken, given or put down out of it, or added straight into it during
  play) is marked dirty under :items-dirty; at the start of the next round
  the tidy judge (manor.judging.tidy) keeps its `stock` and
  `lacking` true and clears the marks with :items/tidied. Changes a judge
  made itself never mark. A container that is gone loses its mark.
  Locations have :aspects too (the room itself:
  floor, hearth, air), which only work changes. So do people, under
  [:agents id :aspects]: how they differ now from their fixed :appearance
  (dress, hair, dirt), which work changes and the nightly steward may
  remove from sleepers.

  Code outside the items module never reads (:items world) directly: it
  uses the accessors below, and only the reducers here write items, those
  for the steward's and finding's events too, so replay needs only this
  namespace. That keeps faster lookups (an index kept by the same reducers,
  say) a change inside this namespace.

  The module's other parts are in manor.core.items.*: views (what
  `look`, `open` and an agent's view show), actions, work (jobs that end),
  judge (what the judge is asked and the checks on its answer), steward
  (the nightly tidy), tidy (the tidy judge) and find."
  (:require [clojure.string :as str]
            [malli.core :as m]
            [malli.error :as me]
            [manor.format :as fmt]
            [manor.core.between :as between]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as n]
            [manor.world :as w]))

(def max-desc 400)

(def max-aspect 200)

(def advised-aspect 100)

(def max-aspects
  "How many aspects a thing, a place or a person may have, not counting
  `amount` (see `counted-aspects`)."
  4)

(def max-amount
  "The longest freeform amount: a goods line's (\"a stone\", \"2 lb\") and the
  moving actions' `amount` (\"one\", \"half\", \"a dozen eggs\";
  docs/archived/quantity-split-design.md)."
  40)

(def max-name 60)

(def max-text
  "The most words a thing may carry in :text, all writing on it together
  (docs/archived/written-text-design.md)."
  2000)

(def max-summary-cache
  "The longest summary the reader judge may give of what a thing says."
  400)

(def max-detail
  "A place's :detail, the paragraph `look` shows, when a judge rewrites it."
  800)

(def max-summary 300)

(def max-work-items 6)

(def max-work-hours 4)

(def max-doing 400)

(def advised-doing 200)

(def max-made 2)

(def default-work-hours 0.5)

(defn aspect-key?
  "Is `k` an aspect's key: a plain keyword of at most 24 lower-case letters
  and hyphens, starting with a letter (:cleanliness, :glass-eye)?"
  [k]
  (and (keyword? k) (nil? (namespace k)) (boolean (re-matches #"^[a-z][a-z-]{0,23}$" (name k)))))

(defn counted-aspects
  "The aspects that count toward `max-aspects`: all but `amount`, so a
  thing may have four aspects and an amount (docs/archived/quantity-split-design.md,
  decision 4)."
  [aspects]
  (dissoc aspects :amount))

(def Aspects
  "What's notable about an item, a place or a person: at most `max-aspects`
  keyed facets besides an `amount` (see `counted-aspects`), each a short
  phrase ({:cleanliness \"dusty\" :repair \"one glass eye loose\"})."
  [:and
   [:map-of
    [:fn {:error/message "should be a key of lower-case letters and hyphens, at most 24 characters"} aspect-key?]
    [:string {:min 1 :max max-aspect}]]
   [:fn {:error/message (str "should have at most " max-aspects " aspects, not counting amount")}
    #(or (not (map? %)) (<= (count (counted-aspects %)) max-aspects))]])

(defn aspects-problem
  "Why `aspects` aren't well formed (see `Aspects`), readably, or nil."
  [aspects]
  (when-let [e (m/explain Aspects aspects)]
    (pr-str {:aspects (me/humanize e)})))

(def max-impediments 3)

(def Impediments
  "A person's open physical hindrances, a subcategory of their aspects
  (manor.core.physical): keyed phrases as aspects are, at most
  `max-impediments` of them ({:hand \"a cut finger, bound in a rag\"})."
  [:map-of {:max max-impediments}
   [:fn {:error/message "should be a key of lower-case letters and hyphens, at most 24 characters"} aspect-key?]
   [:string {:min 1 :max max-aspect}]])

(defn impediments-problem
  "Why `impediments` aren't well formed (see `Impediments`), readably, or nil."
  [impediments]
  (when-let [e (m/explain Impediments impediments)]
    (pr-str {:impediments (me/humanize e)})))

(def Item
  "An item as written in a world file or returned by :init (custodian and owner
  are agent names in a world file, agent ids elsewhere)."
  [:map {:closed true}
   [:id [:re #"^[a-z0-9]+(-[a-z0-9]+)*$"]]
   [:name [:string {:min 1 :max max-name}]]
   [:desc [:string {:min 1 :max max-desc}]]
   [:aspects {:optional true} Aspects]
   [:place {:optional true} :string]
   [:custodian {:optional true} :string]
   [:in {:optional true} :string]
   [:owner {:optional true} :string]
   [:fixed? {:optional true} :boolean]
   [:consumable? {:optional true} :boolean]
   [:drawn-from {:optional true} :string]
   [:contact-id {:optional true} :string]
   [:order-id {:optional true} :string]
   [:container {:optional true} [:enum :open :closed]]
   [:waiting {:optional true} [:map {:closed true}
                               [:for :string]
                               [:keeper :string]
                               [:at :string]
                               [:since :int]]]
   [:serves {:optional true} [:vector :string]]
   [:text {:optional true} [:string {:min 1 :max max-text}]]
   [:summary-cache {:optional true} [:string {:min 1 :max max-summary-cache}]]
   ;; only as written: the engine makes it a :knowledge/hidden event at the
   ;; start, and the item in the world has no such key (manor.knowledge)
   [:hidden? {:optional true} :boolean]])

(def container-aspects
  "The aspect keys only a container may have: `stock`, what it holds that
  isn't tracked as separate things, and `lacking`, what it has run out of."
  #{:stock :lacking})

(defn container-aspects-problem
  "Why `aspects` won't do on a thing that isn't a container (or on a place
  or a person), or nil: `container-aspects` are a container's alone.
  `what` names the thing in the reason."
  [what aspects]
  (when-let [ks (seq (filter #(contains? aspects %) (sort container-aspects)))]
    (str what " isn't a container, so it can't have " (str/join " or " (map name ks))
         ": those keys say what a container holds untracked or has run out of; use another key")))

;; ---------------------------------------------------------------------------
;; Accessors. For now they scan the map; with tens of items that's trivial.

(defn enabled?
  "Does the world have items?"
  [world]
  (contains? world :items))

(defn all
  "Every item, by id."
  [world]
  (sort-by :id (vals (:items world))))

(defn item [world id] (get-in world [:items id]))

(defn items-where [world pred] (filter pred (all world)))

(defn items-at
  "Items lying at `place` (not those carried by people there)."
  [world place]
  (if place (items-where world #(= place (:place %))) []))

(defn held-by [world agent-id] (items-where world #(= agent-id (:custodian %))))

(defn jobs
  "Work in progress, in order of :due, then id."
  [world]
  (sort-by (juxt :due :id) (vals (:item-jobs world))))

(defn job [world id] (get-in world [:item-jobs id]))

(defn by-name [items] (sort-by (juxt :name :id) items))

(defn contents
  "The items directly inside the container `id`, by name."
  [world id]
  (by-name (items-where world #(= id (:in %)))))

(defn within
  "Every item inside the container `id` at any depth, each followed by its
  own contents."
  [world id]
  (mapcat #(cons % (within world (:id %))) (contents world id)))

(defn outermost
  "The item that `it` is ultimately inside, or `it` itself if it's in
  nothing: the one that lies at a place or is held."
  [world it]
  (loop [it it seen #{}]
    (if-let [c (when-not (seen (:id it)) (some->> (:in it) (item world)))]
      (recur c (conj seen (:id it)))
      it)))

(defn place-of
  "The place where `it` lies, directly or inside containers; nil if it's carried."
  [world it]
  (:place (outermost world it)))

(defn current-place
  "The place where `it` is now: where it lies (directly or inside
  containers), or where whoever carries it, or what it's in, is; nil while
  they are at no place (travelling)."
  [world it]
  (let [o (outermost world it)]
    (or (:place o) (some->> (:custodian o) (space/location-of world)))))

(defn waiting?
  "Is `it` shown as waiting for someone: has it a :waiting marker, and does
  it (or the container it's in) lie at the marker's :at, or is it held by
  the :keeper while they're there?"
  [world it]
  (boolean (when-let [{:keys [at keeper]} (:waiting it)]
             (let [o (outermost world it)]
               (or (= at (:place o))
                   (and (= keeper (:custodian o)) (= at (space/location-of world keeper))))))))

(defn identity-bound?
  "Does a mechanic depend on this particular item: a written character
  (:contact-id, which holds the contact id of the person it's for), or
  goods waiting for someone at a shop (:waiting)? Such things are never
  turned into aspects. Goods sent up by a shop (:order-id) are not: once
  they have arrived nothing looks for them, and they are folded into stock
  like anything else. Don't add to this list unless there's no other way
  (AGENTS.md)."
  [it]
  (boolean (some #(contains? it %) [:contact-id :waiting])))

(def default-writing-blank
  "What `write` makes when it names no thing to write on, in a world that
  sets none."
  {:name "Note" :desc "A sheet of paper."})

(def WritingBlank
  "A world's thing to write on (a world file's :meta :writing-blank, kept in
  [:state :writing-blank]): its name and description."
  [:map {:closed true}
   [:name [:string {:min 1 :max max-name}]]
   [:desc [:string {:min 1 :max max-desc}]]])

(defn writing-blank-problem
  "Why `blank` won't do as a world's :writing-blank, readably, or nil."
  [blank]
  (when-let [e (m/explain WritingBlank blank)]
    (str ":writing-blank " (pr-str (me/humanize e)))))

(defn writing-blank
  "The fields of a new thing to write on in this world: its
  [:state :writing-blank], or `default-writing-blank`."
  [world]
  (or (get-in world [:state :writing-blank]) default-writing-blank))

(defn written?
  "Does `it` carry words someone wrote on it (:text)? Such things are
  never folded into stock, cleared by housekeeping, left on something as an
  aspect or divided, so the words are never lost or copied; they may still
  be destroyed on purpose (docs/archived/written-text-design.md, 8.B)."
  [it]
  (contains? it :text))

(defn waiting-for
  "The items shown as waiting for `agent-id` (see `waiting?`), in id order."
  [world agent-id]
  (items-where world #(and (= agent-id (get-in % [:waiting :for])) (waiting? world %))))

(defn reachable?
  "Can `actor` get at `it`: does it (or the container it's in) lie where they
  are, or do they hold it?"
  [world actor it]
  (let [o (outermost world it)
        here (space/location-of world actor)]
    (boolean (or (= actor (:custodian o)) (and here (= here (:place o)))))))

(defn visible-at
  "The items someone at `place` can see: those lying there, each followed by
  the contents of open containers at any depth; never what's in closed ones."
  [world place]
  (letfn [(seen [it] (cons it (when (= :open (:container it)) (mapcat seen (contents world (:id it))))))]
    (mapcat seen (by-name (items-at world place)))))

(defn containers-at
  "What the judges see of the containers at `place`: each container lying
  there, by name, followed by everything inside it at any depth, open or
  closed. What agents see is `visible-at`."
  [world place]
  (mapcat #(cons % (within world (:id %))) (filter :container (by-name (items-at world place)))))

(defn containers-for
  "The containers in scope of work and finding at `place`, each followed by
  all it holds: `containers-at`, then any container lying elsewhere whose
  :serves names `place`. No bundled world uses :serves (it is kept so that
  work in one room could again draw on a container in another; see
  docs/containers-as-stores-design.md, C5)."
  [world place]
  (if place
    (distinct (concat (containers-at world place)
                      (mapcat #(cons % (within world (:id %)))
                              (filter #(and (:container %) (:place %) (not= place (:place %)) (some #{place} (:serves %)))
                                      (all world)))))
    []))

(defn in-scope?
  "Is the item `id` one of the containers in scope at `place`, or in one
  (see `containers-for`)?"
  [world place id]
  (boolean (some #(= id (:id %)) (containers-for world place))))

;; ---------------------------------------------------------------------------
;; Checks

(defn- label [it] (pr-str (or (:id it) (:name it))))

(defn- loops?
  "Does following :in from `it` (through `by-id`) come back round?"
  [by-id it]
  (loop [it it seen #{}]
    (cond (nil? (:in it)) false
          (seen (:id it)) true
          :else (recur (by-id (:in it)) (conj seen (:id it))))))

(defn problems
  "Everything wrong with a list of items, as readable strings naming the item.
  `places` and `holders` are the known location ids and agents who may be
  custodians or a waiting marker's people (agent names
  in a world file, agent ids otherwise); `existing` is the items already in
  the world, by id, which an :in may also name."
  [items {:keys [places holders existing]}]
  (let [by-id (merge existing (into {} (map (juxt :id identity)) items))]
    (vec (concat
          (for [[id k] (frequencies (keep :id items)) :when (> k 1)]
            (str "item " (pr-str id) " is defined " k " times"))
          (mapcat
           (fn [it]
             (let [where (str "item " (label it) ": ")
                   box (by-id (:in it))]
               (cond
                 (contains? it :store)
                 [(str where ":store is gone: every container is a store. Remove :store, give the thing "
                       ":container :open (or :closed) if it has none, and fold what :keeps said into its stock aspect "
                       "(docs/containers-as-stores-design.md)")]
                 (m/explain Item it)
                 [(str where (pr-str (me/humanize (m/explain Item it))))]
                 :else
                 (concat
                  (when-not (= 1 (count (filter #(contains? it %) [:place :custodian :in])))
                    [(str where "give exactly one of :place, :custodian and :in")])
                  (when (and (:place it) (not (contains? places (:place it))))
                    [(str where "unknown location " (pr-str (:place it)))])
                  (when-not (:container it)
                    (some->> (container-aspects-problem "it" (:aspects it)) (str where) vector))
                  (when (and (:serves it) (not (:container it)))
                    [(str where ":serves needs :container")])
                  (for [place (:serves it) :when (not (contains? places place))]
                    (str where "serves unknown location " (pr-str place)))
                  (when (and (:custodian it) (not (contains? holders (:custodian it))))
                    [(str where "unknown custodian " (pr-str (:custodian it)))])
                  (when-let [{:keys [at] :as waiting} (:waiting it)]
                    (concat
                     (for [k [:for :keeper] :when (not (contains? holders (k waiting)))]
                       (str where "waiting " (name k) " unknown person " (pr-str (k waiting))))
                     (when-not (contains? places at)
                       [(str where "waiting at unknown location " (pr-str at))])))
                  (when (and (:in it) (nil? box))
                    [(str where "unknown container " (pr-str (:in it)))])
                  (when (and box (not (:container box)))
                    [(str where (pr-str (:in it)) " is not a container")])
                  (when (and box (loops? by-id it))
                    [(str where "its containers go round in a loop")])))))
           items)))))

;; ---------------------------------------------------------------------------
;; Events

(defn init-events
  "Events adding the starting items (from a scenario's :init), seen by
  nobody. Marked :start?, so a starting item in a container doesn't make it dirty."
  [items]
  (for [it items]
    {:type :item/added :data {:item it :start? true} :visible-to :operator}))

(defn fresh-id
  "An item id from `item-name` that no item has or had, nor a between
  record (a judge looks both up among the things it judges): \"umbrella\",
  then \"umbrella-2\"."
  [world item-name]
  (let [base (fmt/slug item-name)
        taken? #(or (item world %) (contains? (:items-gone world) %) (between/id? world %))]
    (first (remove taken? (cons base (map #(str base "-" %) (iterate inc 2)))))))

(defn new-item
  "`fields` (an item's keys without :id) with a fresh id; throws if they
  don't make a valid item."
  [world fields]
  (let [it (assoc fields :id (fresh-id world (:name fields)))]
    (when-let [ps (seq (problems [it] {:places (set (keys (get-in world [:space :locations])))
                                       :holders (set (keys (:agents world)))
                                       :existing (:items world)}))]
      (throw (ex-info (str "bad new item: " (str/join "; " ps)) {:item it})))
    it))

(defn drawn-item
  "A new item drawn from the stock of the container `container`, with a
  fresh id: `fields` (the judged :name :desc :aspects :consumable?, and any
  other item keys a caller adds) with :drawn-from `container`, consumable or
  not, so it may be absorbed or cleared again. `placement` is exactly one of
  {:in id}, {:custodian id} or {:place id}; nil means {:in container}.
  Shared by finding and work's `made` (and docs/archived/quantity-split-design.md)."
  [world fields container placement]
  (new-item world (merge fields {:drawn-from container} (or placement {:in container}))))

(def split-kept
  "The keys a part keeps from the whole it is split from: what it is, whose,
  where it came from and where it is (docs/archived/quantity-split-design.md, 8.2).
  Never :fixed?, :container or :contact-id: such things aren't divided."
  [:name :desc :aspects :owner :consumable? :drawn-from :order-id :waiting :place :custodian :in])

(defn split-part
  "Dividing the item `id`: {:part item :remainder changes} for an
  `:item/split` event, or {:problem reason}. `part` and `remainder` are
  sides ({:amount text, :name? text, :desc? text}): the part is a new item
  with a fresh id, a copy of the whole (see `split-kept`) with the part's
  amount, name and desc, lying where the whole is; the remainder is the
  whole's aspects with its amount, and its name and desc where given, kept
  under the whole's id. Both must make valid items (`Item`). Independent of
  who divides it and why: a move with an amount, or later a judge."
  [world id part remainder]
  (let [whole (item world id)
        side-fields (fn [aspects {:keys [amount] :as side}]
                      (merge (select-keys side [:name :desc]) {:aspects (assoc aspects :amount amount)}))
        part-item (merge (select-keys whole split-kept) (side-fields (:aspects whole) part))
        changes (side-fields (:aspects whole) remainder)
        left-problem (when whole (m/explain Item (dissoc (merge whole changes) :touched)))]
    (cond
      (nil? whole) {:problem (str "there is no item " id)}
      ;; written words are never divided or copied (written?)
      (or (some whole [:fixed? :container :contact-id]) (written? whole)) {:problem (str "the " (:name whole) " can't be divided")}
      left-problem {:problem (str "what's left would not be a valid thing: " (pr-str (me/humanize left-problem)))}
      :else (try {:part (new-item world part-item) :remainder changes}
                 (catch clojure.lang.ExceptionInfo e {:problem (ex-message e)})))))

(defn split
  "The `:item/split` event for a `split-part` result: seen by nobody,
  since only the move that follows is narrated to anyone."
  [id {:keys [part remainder]}]
  {:type :item/split :visible-to :operator :data {:item id :part part :remainder remainder}})

(defn drawn
  "The `:item/drawn` event: `it` (made with `drawn-item`, in the container
  `from`) is drawn from that container's stock, with `changes` (the stock's
  change, in the finder's shape: {:item from :aspect :stock :from old :to
  new-or-nil}) if any. Seen by nobody."
  [it from changes]
  {:type :item/drawn :visible-to :operator :data (cond-> {:item it :from from} (seq changes) (assoc :changes (vec changes)))})

(defn added
  "An :item/added event for a new item with a fresh id. `fields` are the
  item's keys without :id; throws if they don't make a valid item. An
  `:amount` (\"20 × 1 lb\") is shown after the name when the line is read."
  [world fields visible-to & {:keys [amount]}]
  {:type :item/added :visible-to visible-to
   :data (cond-> {:item (new-item world fields)} amount (assoc :amount amount))})

(defn added-events
  "`added` events for several new items, each with its own fresh id."
  [world fields-list visible-to]
  (second (reduce (fn [[world evs] fields]
                    (let [e (added world fields visible-to)]
                      [(w/apply-event world e) (conj evs e)]))
                  [world []]
                  fields-list)))

(defn dirty
  "The ids of the containers marked dirty: their contents changed with no
  judge involved, so the tidy judge is due to keep their `stock` and
  `lacking` true (manor.judging.tidy). In id order."
  [world]
  (sort (:items-dirty world)))

(defn mark-dirty
  "The world with the container `id` marked dirty (see `dirty`); anything
  else, or nil, is left alone. For the reducers of moves no judge made:
  here, and goods a shop sends up (manor.features.deliveries)."
  [world id]
  (if (and id (:container (item world id)))
    (update world :items-dirty (fnil conj #{}) id)
    world))

(defn- clear-dirty
  "The world without dirty marks on `ids`, and without :items-dirty once
  none are left."
  [world ids]
  (let [left (apply disj (set (:items-dirty world)) ids)]
    (if (seq left) (assoc world :items-dirty left) (dissoc world :items-dirty))))

(defmethod w/apply-event :item/added [world {:keys [data]}]
  ;; added straight into a container during play (belongings), not at the start
  (cond-> (assoc-in world [:items (get-in data [:item :id])] (assoc (:item data) :touched (:round world)))
    (not (:start? data)) (mark-dirty (get-in data [:item :in]))))

(defn- touch
  "The item `id` marked as handled or changed this round."
  [world id]
  (assoc-in world [:items id :touched] (:round world)))

(defn- settle-waiting
  "The world with the :waiting marker dropped from the item `id`, and from
  everything inside it, that no longer shows as waiting where it's been
  moved (see `waiting?`): taken or given to someone other than the keeper,
  or put down or in something away from the shop."
  [world id]
  (reduce (fn [world it]
            (cond-> world
              (and (:waiting it) (not (waiting? world it))) (update-in [:items (:id it)] dissoc :waiting)))
          world
          (cons (item world id) (within world id))))

(defmethod w/apply-event :item/taken [world {:keys [actor data]}]
  (-> world
      (mark-dirty (:in (item world (:item data))))
      (update-in [:items (:item data)] #(-> % (dissoc :place :in) (assoc :custodian actor)))
      (settle-waiting (:item data))
      (touch (:item data))))

(defmethod w/apply-event :item/put-down [world {:keys [data]}]
  (-> world
      (mark-dirty (:in (item world (:item data))))
      (update-in [:items (:item data)] #(-> % (dissoc :custodian :in) (assoc :place (:place data))))
      (settle-waiting (:item data))
      (touch (:item data))))

(defmethod w/apply-event :item/put-in [world {:keys [data]}]
  (-> world
      (mark-dirty (:in (item world (:item data))))
      (mark-dirty (:into data))
      (update-in [:items (:item data)] #(-> % (dissoc :place :custodian) (assoc :in (:into data))))
      (settle-waiting (:item data))
      (touch (:item data))))

(defmethod w/apply-event :item/given [world {:keys [data]}]
  (-> world
      (mark-dirty (:in (item world (:item data))))
      (update-in [:items (:item data)] #(-> % (dissoc :in) (assoc :custodian (:to data))))
      (settle-waiting (:item data))
      (touch (:item data))))

(doseq [t [:item/taken :item/put-down :item/put-in :item/given :item/found :item/not-found]]
  (defmethod w/perceived-by t [_] :sight))

(defn- change-subjects
  "The places and things a list of aspect changes names ({:item} or {:place};
  a person's or a record's change names none)."
  [changes]
  (concat (knowledge/typed :item (map :item changes))
          (knowledge/typed :location (map :place changes))))

;; What each item event names (manor.knowledge/subjects): the thing moved,
;; where from and where to
(defmethod knowledge/subjects :item/taken [{:keys [data]}]
  (concat (knowledge/typed :item [(:item data) (:from-item data)])
          (knowledge/typed :location [(:from-place data)])))

(defmethod knowledge/subjects :item/put-down [{:keys [data]}]
  (concat (knowledge/typed :item [(:item data)]) (knowledge/typed :location [(:place data)])))

(defmethod knowledge/subjects :item/put-in [{:keys [data]}]
  (knowledge/typed :item [(:item data) (:into data)]))

(defmethod knowledge/subjects :item/given [{:keys [data]}]
  (knowledge/typed :item [(:item data) (:from-item data)]))

(defmethod knowledge/subjects :item/found [{:keys [data]}]
  (let [it (:item data)]
    (concat (knowledge/typed :item [(:id it) (:in it) (:from data) (:drawn-from it)])
            (knowledge/typed :location [(:place data) (:place it)])
            (change-subjects (:changes data)))))

(defmethod knowledge/subjects :item/not-found [{:keys [data]}]
  (concat (knowledge/typed :item (cons (:from data) (:existing data)))
          (knowledge/typed :location [(:place data)])))

(defmethod knowledge/subjects :item/added [{{it :item} :data}]
  (concat (knowledge/typed :item [(:id it) (:in it)]) (knowledge/typed :location [(:place it)])))

(defmethod knowledge/subjects :item/written [{:keys [data]}]
  (knowledge/typed :item [(:item data) (get-in data [:made :in])]))

(defmethod knowledge/subjects :item/read [{:keys [data]}]
  (knowledge/typed :item [(:item data)]))

(defmethod w/done-to :item/given [{:keys [data]}] [(:to data)])
(defmethod w/done-to :item/taken [{:keys [data]}] (some-> (:from-person data) vector))
;; A found thing placed on someone present (the finder's `with`) is done to
;; them, so they learn of it even when they can't see: :item/found is
;; perceived by sight, and audience/perceivable keeps only those it was done to.
(defmethod w/done-to :item/found [{:keys [actor data]}]
  (let [custodian (get-in data [:item :custodian])]
    (when (and custodian (not= custodian actor)) [custodian])))

(defmethod knowledge/conceal :item [world [_ id]]
  ;; The thing and everything inside it at any depth. A thing gone keeps its
  ;; name under :items-gone for old lines, so that goes too.
  (cond
    (item world id)
    (let [ids (cons id (map :id (within world id)))]
      (-> (reduce #(knowledge/concealed %1 [:item %2]) world ids)
          (update :items #(apply dissoc % ids))))
    (contains? (:items-gone world) id)
    (-> world (update :items-gone dissoc id) (knowledge/concealed [:item id]))
    :else world))

(defmethod knowledge/witnesses :item [world [_ id]]
  ;; Only the direct holder: whoever carries a closed chest doesn't learn of
  ;; a hidden letter inside it.
  (keep :custodian [(item world id)]))

(defn- whereabouts
  "Where `it` is, for a decision model: the place it lies in, or who carries
  it, after the thing it's directly inside, if any. Nil while its carrier is
  at no place and has no name."
  [world it]
  (let [container (some->> (:in it) (item world))
        o (outermost world it)
        at (cond (:custodian o) (str "carried by " (:name (w/agent world (:custodian o)) (:custodian o)))
                 (:place o) (:name (space/location world (:place o)) (:place o)))]
    (cond (and container at) (str "in " (:name container) ", " at)
          container (str "in " (:name container))
          :else at)))

(defmethod knowledge/describe-subject :item [world [_ id]]
  (when-let [it (item world id)]
    (let [where (whereabouts world it)
          owner (some-> (:owner it) (as-> o (:name (w/agent world o) o)))]
      (cond-> {:kind "hidden item" :name (:name it id)}
        (:desc it) (assoc :desc (:desc it))
        where (assoc :where where)
        owner (assoc :owner owner)
        (seq (:aspects it)) (assoc :aspects (:aspects it))))))

(defmethod knowledge/local-to? :item [world place-id [_ id]]
  (boolean (when-let [it (item world id)]
             (= place-id (current-place world it)))))

(defmethod w/apply-event :item/work-begun [world {:keys [data]}]
  (assoc-in world [:item-jobs (:id data)] data))

(defn absorbable?
  "May this thing be folded into a container's stock? Only a consumable or
  a thing drawn from stock, never a fixed thing, one a mechanic tracks
  (see `identity-bound?`), or a container with a `stock` of its own, which
  would be lost. A container goes only with everything inside it, which the
  judges' checks see to."
  [it]
  (boolean (and it (not (:fixed? it)) (not (identity-bound? it)) (not (written? it))
                (not (get-in it [:aspects :stock]))
                (or (:consumable? it) (:drawn-from it)))))

(defn clearable?
  "May the nightly steward clear this thing away (use it up, or absorb it if
  it's also `absorbable?`): an unfixed consumable or a thing drawn from
  stock, identity-bound or not, so that goods left waiting at a shop and
  plainly forgotten can still go. Never a container with stock of its own,
  nor a thing with writing on it (`written?`)."
  [it]
  (boolean (and it (not (:fixed? it)) (not (get-in it [:aspects :stock])) (not (written? it))
                (or (:consumable? it) (:drawn-from it)))))

(defn- remove-things
  "Remove a batch, recording fates from the pre-removal world so descendants
  retain their place even when their container is removed first. A removed
  container loses its dirty mark."
  [world used absorbed]
  (-> (reduce (fn [after {id :item :keys [name fate into]}]
                (let [it (item world id)
                      outer (outermost world it)]
                  (-> after
                      (update :items dissoc id)
                      (assoc-in [:items-gone id]
                                {:name name :place (or (:place outer) (space/location-of world (:custodian outer)))
                                 :round (:round world)
                                 :fate (if into (str "put away in the " (:name (item world into))) fate)}))))
              world (concat used absorbed))
      (cond-> (:items-dirty world) (clear-dirty (map :item (concat used absorbed))))))

(defn remove-items
  "The world without the items `ids`, each recorded under :items-gone with
  `fate` (\"sent up by the shop's courier\"), so older lines still read its
  name. For reducers: the items must have nothing in them."
  [world ids fate]
  (remove-things world (for [id ids] {:item id :name (:name (item world id)) :fate fate}) []))

(defn- set-aspect
  "The thing at `path` with aspect `k` set to `to`, or removed if `to` is
  nil; a thing with no aspects left has no :aspects."
  [world path k to]
  (update-in world path (fn [thing]
                          (let [aspects (if to (assoc (:aspects thing) k to) (dissoc (:aspects thing) k))]
                            (if (seq aspects) (assoc thing :aspects aspects) (dissoc thing :aspects))))))

(defn- changed
  "Apply one change of an aspect: of an item (which is then touched), of a
  place, of a person or of what lies between two places (`:between`, a
  record's id, manor.core.between). A record that doesn't exist is left
  alone."
  [world {:keys [item place person between aspect to]}]
  (cond
    item (touch (set-aspect world [:items item] aspect to) item)
    person (set-aspect world [:agents person] aspect to)
    between (cond-> world (between/record world between) (set-aspect [:space :between between] aspect to))
    :else (set-aspect world [:space :locations place] aspect to)))

(defn place-aspects-changed
  "Place `place` with the aspect keys `removed` taken away and `aspects`
  set (each key to its phrase), through the same path as the scene judge's
  changes to a place; for reducers (an alter of the place itself,
  manor.features.works)."
  [world place aspects removed]
  (as-> world w
    (reduce #(changed %1 {:place place :aspect %2 :to nil}) w removed)
    (reduce (fn [w [k v]] (changed w {:place place :aspect k :to v})) w aspects)))

;; Descriptions: an item's :desc, and a place's :desc and :detail, change only
;; when a judge finds them plainly false (docs/archived/descriptions-design.md). Names
;; and ids never change, except in a split (`split-part`), where one thing
;; becomes two and each side may need a new name (docs/archived/quantity-split-design.md).

(defn redescribe
  "The world with one thing's description rewritten: `{:item id :desc d}`,
  or `{:place id :desc d? :detail d?}`, where a blank detail removes it.
  For reducers; an item is touched. A thing that doesn't exist is left alone."
  [world {:keys [item place desc detail]}]
  (cond
    item (cond-> world (and desc (get-in world [:items item])) (-> (assoc-in [:items item :desc] desc) (touch item)))
    (nil? (get-in world [:space :locations place])) world
    :else (cond-> world
      desc (assoc-in [:space :locations place :desc] desc)
      (and detail (str/blank? detail)) (update-in [:space :locations place] dissoc :detail)
      (and detail (not (str/blank? detail))) (assoc-in [:space :locations place :detail] detail))))

(defn in-reach
  "The job's items still to hand (lying at the job's place, in a container or
  not, or carried by the worker, or a container in scope, see
  `containers-for`), each followed by everything inside it."
  [world {:keys [items place actor]}]
  (->> items
       (keep #(let [it (item world %)
                    o (some->> it (outermost world))]
                (when (and it (or (= actor (:custodian o))
                                  (and place (= place (:place o)))
                                  (in-scope? world place (:id it))))
                  it)))
       (mapcat #(cons % (within world (:id %))))
       distinct))

(defmethod w/perceived-by :item/work-done [_] :sight)
(defmethod w/done-to :item/work-done [{:keys [data]}] (:on data))

(defmethod knowledge/subjects :item/work-done [{:keys [data]}]
  (concat (knowledge/typed :location [(:place data)])
          (change-subjects (:changes data))
          (knowledge/typed :item (map :item (:gone data)))
          (knowledge/typed :item (mapcat (juxt :item :into) (:absorbed data)))
          (knowledge/typed :item (mapcat (juxt :id :in :drawn-from) (:made data)))
          (knowledge/typed :location (map :place (:made data)))
          (knowledge/typed :item (map :item (:redescribed data)))
          (knowledge/typed :location (map :place (:redescribed data)))))

(defmethod w/apply-event :item/work-done [world {:keys [data]}]
  (as-> world world
    (reduce touch world (keep :id (in-reach world (job world (:job data)))))
    (reduce changed world (:changes data))
    (remove-things world (:gone data) (:absorbed data))
    (reduce (fn [world it] (touch (assoc-in world [:items (:id it)] it) (:id it))) world (:made data))
    (reduce redescribe world (:redescribed data))
    (update world :item-jobs dissoc (:job data))))

(defmethod w/apply-event :item/work-ended [world {:keys [data]}]
  (update world :item-jobs dissoc (:job data)))

(defmethod knowledge/subjects :item/work-ended [{:keys [data]}]
  (knowledge/typed :location [(:place data)]))

(defn- moved
  "Move one thing or person as an act's `moved` says: a thing into
  someone's hands (:custodian) or down at a place (:place); a person into
  someone's charge (:custodian, taken, see manor.core.custody) or out
  of anyone's."
  [world {:keys [item person custodian place]}]
  (if person
    (update-in world [:agents person] #(if custodian
                                         (assoc % :custodian custodian :taken? true)
                                         (dissoc % :custodian :taken?)))
  (-> world
      (update-in [:items item] #(if custodian
                                  (-> % (dissoc :place :in) (assoc :custodian custodian))
                                  (-> % (dissoc :custodian :in) (assoc :place place))))
      (settle-waiting item)
      (touch item))))

;; An immediate act on people (manor.judging.item-actions `act-on`): its
;; event is built in manor.core.items.work, its statuses follow as their
;; own events (manor.core.physical)
(defmethod w/apply-event :person/acted-on [world {:keys [data]}]
  (as-> world world
    (reduce touch world (filter #(item world %) (:with data)))
    (reduce changed world (:changes data))
    (reduce moved world (:moved data))))

(defmethod w/perceived-by :person/acted-on [_] :sight)
(defmethod w/done-to :person/acted-on [{:keys [data]}] (:on data))

(defmethod knowledge/subjects :person/acted-on [{:keys [data]}]
  (concat (knowledge/typed :location [(:place data)])
          (knowledge/typed :item (:with data))
          (change-subjects (:changes data))
          (knowledge/typed :item (map :item (:moved data)))
          (knowledge/typed :location (map :place (:moved data)))))

;; Dividing (docs/archived/quantity-split-design.md): a part made beside the whole,
;; or a thing drawn from a container's stock. Neither marks anything dirty:
;; both are where the whole (or the stock) was, and the move that follows
;; marks the container it leaves.
(defn with-text
  "`old` text with `added` written after it, a blank line between; `added`
  alone when there was none."
  [old added]
  (if (str/blank? old) added (str old "\n\n" added)))

(defmethod w/apply-event :item/written [world {:keys [data]}]
  ;; a new thing to write on comes in the same event (:made), so one event
  ;; makes it and writes on it
  (let [{:keys [item text made]} data
        world (cond-> world made (assoc-in [:items (:id made)] made))]
    (if (get-in world [:items item])
      (-> world (update-in [:items item :text] with-text text) (touch item))
      world)))

(defmethod w/apply-event :item/read [world {:keys [data]}]
  (let [{:keys [item summary-cache]} data]
    (cond-> world
      (and summary-cache (get-in world [:items item])) (assoc-in [:items item :summary-cache] summary-cache))))

(defmethod w/perceived-by :item/written [_] :sight)
(defmethod w/perceived-by :item/read [_] :sight)

(defmethod w/apply-event :item/split [world {:keys [data]}]
  (let [{:keys [item part remainder]} data]
    (-> world
        (assoc-in [:items (:id part)] part)
        (update-in [:items item] merge remainder)
        (touch (:id part))
        (touch item))))

(defmethod w/apply-event :item/drawn [world {:keys [data]}]
  (-> (reduce changed world (:changes data))
      (assoc-in [:items (get-in data [:item :id])] (:item data))
      (touch (get-in data [:item :id]))))

;; The steward's and finding's events (manor.judging.steward, .find)
(defmethod w/apply-event :items/steward-ran [world {:keys [data]}]
  (assoc world :items-steward-day (:day data)))

(defmethod w/apply-event :items/stewarded [world {:keys [data]}]
  (remove-things (reduce changed world (:changes data)) (:gone data) (:absorbed data)))

(defmethod w/apply-event :item/found [world {:keys [data]}]
  (-> (reduce changed world (:changes data))
      (assoc-in [:items (get-in data [:item :id])] (:item data))
      (touch (get-in data [:item :id]))))

(defmethod w/apply-event :item/not-found [world {:keys [data]}]
  (if-let [path (:path data)]
    (cond-> (assoc-in world (conj path :aspects) (:aspects data))
      (= :items (first path)) (touch (second path)))
    world))

(defmethod w/apply-event :items/place-reviewed [world {:keys [data]}]
  (as-> world world
    (reduce changed world (:changes data))
    (redescribe world (assoc (select-keys data [:desc :detail]) :place (:place data)))))

;; The tidy judge's event (manor.judging.tidy): its checked changes
;; and things absorbed, or none when it was skipped or failed, and the marks
;; it clears
(defmethod w/apply-event :items/tidied [world {:keys [data]}]
  (-> (reduce changed world (:changes data))
      (remove-things [] (:absorbed data))
      (clear-dirty (:clears data))))

(defmethod w/apply-event :items/place-review-ran [world {:keys [data]}]
  (assoc world :places-reviewed-through (:through data)))

;; ---------------------------------------------------------------------------
;; Narration: names are looked up when the line is written.

(defn lower-first [s] (str (str/lower-case (subs s 0 1)) (subs s 1)))

(defn- named
  "The thing `id`'s name as the reader knows it (`names`, which holds a
  neutral phrase for a hidden thing they don't know of). `fallback`, the
  name an event recorded, only when the reader's world never had the id."
  [names id fallback]
  (get names [:item id] (or fallback id)))

(defn- the [names id]
  (str "the " (lower-first (named names id nil))))

(defn- a-or-an [s]
  (str (if (re-find #"(?i)^[aeiou]" s) "an " "a ") (lower-first s)))

(defmethod n/describe :item/added [{:keys [data]} names]
  (let [{:keys [id custodian place in] :as it} (:item data)
        item-name (named names id (:name it))
        {:keys [amount]} data
        named (str item-name (when amount (str " (" amount ")")))]
    (cond
      custodian (str (n/who names custodian) " now has "
                  (if amount (lower-first named) (a-or-an item-name)) ".")
      in (str "Item added to " (the names in) ": " named ".")
      :else (str "Item added in " (n/place names place) ": " named "."))))

(defmethod n/describe :item/written [{:keys [actor data]} names]
  (if-let [made (:made data)]
    ;; "the": a writer's name may be anything ("Household needs")
    (str (n/who names actor) " writes the " (lower-first (named names (:id made) (:name made))) ".")
    (str (n/who names actor) " writes on " (the names (:item data)) ".")))

(defmethod n/describe :item/read [{:keys [actor data]} names]
  (str (n/who names actor) " reads " (the names (:item data)) "."))

(defn- moved-thing
  "The thing a move names: \"the fat goose\", with its `:amount` after it
  when only part was moved (\"the fat goose (1 goose)\")."
  [names {:keys [item amount]}]
  (str (the names item) (when amount (str " (" amount ")"))))

(defmethod n/describe :item/taken [{:keys [actor data]} names]
  (let [{box :from-item person :from-person} data
        thing (moved-thing names data)]
    (cond
      (and box person) (str (n/who names actor) " takes " thing " from " (the names box)
                            " " (n/who names person) " holds.")
      person (str (n/who names actor) " takes " thing " from " (n/who names person) ".")
      box (str (n/who names actor) " takes " thing " from " (the names box) ".")
      :else (str (n/who names actor) " picks up " thing "."))))

(defmethod n/describe :item/put-in [{:keys [actor data]} names]
  (str (n/who names actor) " puts " (moved-thing names data) " in " (the names (:into data)) "."))

(defmethod n/describe :item/put-down [{:keys [actor data]} names]
  (str (n/who names actor) " puts down " (moved-thing names data) "."))

(defmethod n/describe :item/given [{:keys [actor data]} names]
  (str (n/who names actor) " gives " (moved-thing names data)
       (when-let [box (:from-item data)] (str " from " (the names box)))
       " to " (n/who names (:to data)) "."))

(defmethod n/describe :item/split [{:keys [data]} names]
  (let [{:keys [item part remainder]} data]
    (str "The " (lower-first (get names [:item item] item)) " is divided: "
         (get-in part [:aspects :amount]) " (" (:id part) ") apart, "
         (get-in remainder [:aspects :amount]) " left.")))

(declare changes-text)

(defmethod n/describe :item/drawn [{:keys [data]} names]
  (str "Drawn from the stock of " (the names (:from data)) ": "
       (lower-first (get-in data [:item :name])) " (" (get-in data [:item :aspects :amount]) ", " (get-in data [:item :id]) ")"
       (when (seq (:changes data)) (str "; " (changes-text names (:changes data))))
       "."))

(defn work-opener
  "\"Hale finishes dusting the china cabinet.\", or \"leaves off\" when they stopped early."
  [worker-name doing stopped-early?]
  (str worker-name (if stopped-early? " leaves off " " finishes ") doing "."))

(defmethod n/describe :item/work-begun [{:keys [actor data]} names]
  (str (n/who names actor) " starts " (:doing data) " (" (:id data)
       (when-let [on (seq (concat (:items data) (:people data)))] (str ", on " (str/join ", " on)))
       ", until " (n/at names (:due data)) ")."))

(defn- aspect-name [k] (str/replace (name k) "-" " "))

(defn- change-text
  "The new value (\"swept\"), or \"no longer lacking\" for an aspect removed:
  values are whole phrases, so the key isn't repeated. A person's removed
  aspect reads by its old value: \"no longer spattered with grease\"."
  [{:keys [person aspect from to]}]
  (or to (str "no longer " (if (and person from) from (aspect-name aspect)))))

(defn- changes-text
  "\"Drawing room: swept; Piano: dusted; Ada: hair dressed high\": the
  changes, thing by thing, in the order they come."
  [names changes]
  (let [thing (fn [{:keys [item place person between]}]
                (cond item [:item item] person person between [:between between] :else [:loc place]))
        thing-name (fn [k] (if (vector? k) (get names k (second k)) (n/who names k)))
        by-thing (group-by thing changes)]
    (str/join "; " (for [k (distinct (map thing changes))]
                     (str (thing-name k) ": " (str/join ", " (map change-text (by-thing k))))))))

(defn- gone-text
  "\" Rib of beef: eaten at supper. Goose: hung on the third game hook.\":
  what became of each thing gone, by its own fate."
  [names gone]
  (str/join (for [{:keys [item name fate]} gone] (str " " (named names item name) ": " fate "."))))

(defmethod n/describe :item/work-done [{:keys [actor data]} names]
  (let [{:keys [doing stopped-early? summary changes gone absorbed made fetched]} data
        fetched-items (filter #(some #{(:id %)} fetched) made)
        made (remove #(some #{(:id %)} fetched) made)
        opener (work-opener (n/who names actor) doing stopped-early?)]
    (str opener
         (when (and summary (not= summary opener)) (str " " summary))
         (when (seq changes)
           (str " (" (changes-text names changes) ")."))
         (gone-text names gone)
         (when (seq absorbed)
           (str " Put away: " (str/join "; " (for [{:keys [item name into]} absorbed]
                                               (str (named names item name) " (in the " (named names into nil) ")"))) "."))
         (when (seq fetched-items)
           (str " Fetched: " (str/join "; " (map #(named names (:id %) (:name %)) fetched-items)) "."))
         (when (seq made)
           (str " Made: " (str/join "; " (for [it made] (str (named names (:id it) (:name it))
                                                             (when (:in it) (str " in " (the names (:in it)))))))
                ".")))))

(defn- moved-text
  "\"the jewel case to Will\", \"the poker put down\", and for a person
  (custody/moved-to.md, custody/moved-free.md) \"Hale in Will's charge\",
  \"Hale free of Will\"."
  [names {:keys [item person custodian from]}]
  (if person
    (n/render names (if custodian "custody/moved-to.md" "custody/moved-free.md")
              {:person (n/who names person) :custodian (n/who names (or custodian from))})
    (str (the names item) (if custodian (str " to " (n/who names custodian)) " put down"))))

(defmethod n/describe :person/acted-on [{:keys [actor data]} names]
  (let [{:keys [on doing summary changes moved]} data]
    (str (n/who names actor) (if (seq on) (str " acts on " (str/join ", " (map #(n/who names %) on))) " acts") ": " doing "."
         (when summary (str " " summary))
         (when (seq changes) (str " (" (changes-text names changes) ")."))
         (when (seq moved) (str " Moved: " (str/join "; " (map #(moved-text names %) moved)) ".")))))

(defmethod n/describe :item/work-ended [{:keys [actor data]} names]
  (if (= :retired (:reason data))
    (str (n/who names actor) "'s work (" (:doing data) ", " (:job data) ") is dropped.")
    (str (n/who names actor) " leaves off " (:doing data) " before getting anywhere.")))

(defmethod n/describe :item/judge-failed [{:keys [data]} _]
  (str "The judge's answer for " (:job data) " was not used: " (:reason data)))

;; The steward's and finding's events
(defmethod n/describe :items/steward-ran [{:keys [data]} _]
  (str "The nightly steward ran for " (:day data) "."))

(defmethod n/describe :items/stewarded [{:keys [data]} names]
  (str "Steward at " (n/place names (:place data)) ": " (:summary data)
       (when (seq (:changes data)) (str " (" (changes-text names (:changes data)) ")."))
       (gone-text names (:gone data))))

(defmethod n/describe :items/tidied [{:keys [data]} names]
  (let [{:keys [place summary changes absorbed failure skipped?]} data
        boxes (str/join ", " (map #(get names [:item %] %) (:clears data)))]
    (cond
      skipped? (str "Tidy at " (n/place names place) ": nothing to judge (" boxes ").")
      failure (str "The tidy judge's answer at " (n/place names place) " was not used: " failure
                   " Nothing changed; the marks on " boxes " are cleared.")
      :else (str "Tidy at " (n/place names place) ": " summary
                 (when (seq changes) (str " (" (changes-text names changes) ")."))
                 (when (seq absorbed)
                   (str " Put away: " (str/join "; " (for [{:keys [name into]} absorbed]
                                                       (str name " (in the " (get names [:item into] into) ")"))) "."))))))

(defmethod n/describe :items/place-reviewed [{:keys [data]} names]
  (let [{:keys [place desc detail changes summary]} data
        rewritten (cond-> [] desc (conj "description") detail (conj "detail"))]
    (str "Place review at " (n/place names place) ": " summary
         (when (seq rewritten) (str " (" (str/join " and " rewritten) " rewritten)"))
         (when (seq changes) (str " (" (changes-text names changes) ")"))
         ".")))

(defmethod n/describe :items/place-review-requested [{:keys [data]} names]
  (str "A review of " (n/place names (:place data)) " is asked for" (when (:why data) (str ": " (:why data))) "."))

(defmethod n/describe :items/place-review-failed [{:keys [data]} _]
  (str "The place review's answer at " (:place data) " was not used: " (:reason data)))

(defmethod n/describe :items/steward-failed [{:keys [data]} _]
  (str "The steward's answer at " (:place data) " was not used: " (:reason data)))

(defmethod n/describe :item/found [{:keys [actor data]} names]
  (let [{:keys [id in custodian] :as it} (:item data)
        thing (str "the " (lower-first (named names id (:name it))))]
    (str (n/who names actor) " looks for " (:what data)
         (cond
           custodian (str ": " (n/who names custodian) " has " thing)
           in (str " and finds " thing " in " (the names in))
           :else (str " and finds " thing " here" (when (:spot data) (str ", " (:spot data)))))
         "."
         (when (seq (:changes data)) (str " (" (changes-text names (:changes data)) ").")))))

(defmethod n/describe :item/not-found [{:keys [actor data]} names]
  (str (n/who names actor) " looks for " (:what data) ": there's none"
       (if (:from data) (str " in " (the names (:from data))) " here") "."))
