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
  uses the accessors below, and only the reducers (in manor.core.items.events,
  which this namespace requires) write items, those for the steward's and
  finding's events too, so replay needs only this namespace. That keeps faster lookups (an index kept by the same reducers,
  say) a change inside this namespace.

  The module's other parts are in manor.core.items.*: events (the
  reducers and narration), access (the accessors they need), views (what
  `look`, `open` and an agent's view show), actions, work (jobs that end),
  judge (what the judge is asked and the checks on its answer), steward
  (the nightly tidy), tidy (the tidy judge) and find."
  (:require [clojure.string :as str]
            [malli.core :as m]
            [malli.error :as me]
            [manor.format :as fmt]
            [manor.core.between :as between]
            [manor.core.items.access :as access]
            [manor.core.items.events :as events]
            [manor.core.space :as space]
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

;; Re-exposed here so callers keep using `items/`: the accessors the
;; reducers need live in manor.core.items.access, and the world-writing
;; helpers and narration other namespaces' reducers use in
;; manor.core.items.events. Both sit below this namespace, which requires
;; them, so the reducers are loaded whenever it is. Docstrings are on the
;; originals.
(def all access/all)
(def item access/item)
(def items-where access/items-where)
(def items-at access/items-at)
(def job access/job)
(def by-name access/by-name)
(def contents access/contents)
(def within access/within)
(def outermost access/outermost)
(def current-place access/current-place)
(def waiting? access/waiting?)
(def containers-at access/containers-at)
(def containers-for access/containers-for)
(def in-scope? access/in-scope?)
(def in-reach access/in-reach)
(def mark-dirty events/mark-dirty)
(def remove-items events/remove-items)
(def place-aspects-changed events/place-aspects-changed)
(def redescribe events/redescribe)
(def lower-first events/lower-first)
(def work-opener events/work-opener)

(defn enabled?
  "Does the world have items?"
  [world]
  (contains? world :items))

(defn held-by [world agent-id] (items-where world #(= agent-id (:custodian %))))

(defn jobs
  "Work in progress, in order of :due, then id."
  [world]
  (sort-by (juxt :due :id) (vals (:item-jobs world))))

(defn place-of
  "The place where `it` lies, directly or inside containers; nil if it's carried."
  [world it]
  (:place (outermost world it)))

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
