(ns manor.judging.tidy
  "The tidy judge (docs/containers-as-stores-design.md, section 5). A
  container whose contents changed with no judge involved is marked dirty
  by the reducers (items/dirty). At the start of the next round one narrow
  call per place with dirty containers may fold minor things into a
  container's `stock`, and correct `stock` and `lacking` on any container
  there, so that what each container says it holds stays true. Its result
  is one event seen by nobody, :items/tidied (reduced in manor.core.items),
  which clears the marks; nothing is narrated to the characters."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [malli.json-schema :as mjs]
            [manor.actions :as a]
            [manor.adjudication :as adjudication]
            [manor.core.items :as items]
            [manor.judging.find :as find]
            [manor.judging.scene :as item-judge]
            [manor.judging.scene.verdict :as scene-verdict]
            [manor.core.items.work :as item-work]
            [manor.core.space :as space]
            [manor.prompts :as prompts]))

(def history-lines
  "How many narrated lines of what was done to things at the place the tidy
  judge gets."
  12)

;; ---------------------------------------------------------------------------
;; Which places are due

(defn due-places
  "The places with dirty containers, each with their ids, in place order: a
  carried container counts where its holder is (items/current-place). One
  whose holder is travelling waits, keeping its mark."
  [world]
  (reduce (fn [m id]
            (if-let [place (items/current-place world (items/item world id))]
              (update m place (fnil conj []) id)
              m))
          (sorted-map) (items/dirty world)))

(defn containers-here
  "Every container the tidy judge sees at `place`, each followed by all it
  holds: those lying there (items/containers-at), then the `dirty` ones
  carried there, with theirs."
  [world place dirty]
  (let [lying (items/containers-at world place)
        seen (set (map :id lying))
        carried (remove (comp seen :id) (keep #(items/item world %) dirty))]
    (vec (distinct (concat lying (mapcat #(cons % (items/within world (:id %))) carried))))))

(defn skip?
  "Could the tidy judge change nothing at `place` (C11): no container there
  has a `stock` or `lacking` aspect, and nothing in a `dirty` one may be
  absorbed? Then no call is made."
  [world place dirty]
  (and (not-any? (fn [it] (and (:container it) (some #(get-in it [:aspects %]) items/container-aspects)))
                 (containers-here world place dirty))
       (not-any? items/absorbable? (mapcat #(items/within world %) dirty))))

;; ---------------------------------------------------------------------------
;; The request

(def answer-schema
  [:map
   [:absorbed {:optional true} [:vector [:map [:thing :string] [:into :string]]]]
   [:changes {:optional true}
    [:vector [:map [:thing :string] [:aspect [:enum "stock" "lacking"]] [:value scene-verdict/aspect-value]]]]
   [:summary [:string {:min 1 :max items/max-summary}]]])

(defn- tidy-tool [world]
  {:type "function"
   :function {:name "tidy"
              :description (prompts/render world "judges/tools/tidy.md" {})
              :parameters (mjs/transform answer-schema)}})

(defn instructions
  "The tidy judge's system message."
  [world]
  (prompts/render world "judges/tidy.md" {:advised-aspect items/advised-aspect :max-summary items/max-summary}))

(defn described-json
  "The containers at `place` and all they hold as the judges see them
  (item-judge/containers-json), each thing with its description and owner:
  what the tidy judge and the steward weigh before folding a thing in."
  [place containers]
  (mapv (fn [it json]
          (cond-> json
            (:desc it) (assoc :desc (:desc it))
            (:owner it) (assoc :owner (:owner it))))
        containers (item-judge/containers-json place containers)))

(defn- containers-json
  "The containers here and all they hold (`described-json`), the dirty
  containers marked `dirty` and carried ones `carried`."
  [place containers dirty]
  (let [dirty? (set dirty)]
    (mapv (fn [it json]
            (cond-> json
              (dirty? (:id it)) (assoc :dirty true)
              (and (:container it) (:custodian it)) (assoc :carried true)))
          containers (described-json place containers))))

(defn request
  "The tidy judge's request for `place` with its `dirty` containers: the
  place, every container there with its aspects and contents, and the last
  lines of what was done to things there. Not the people."
  [world events place dirty]
  {:tools [(tidy-tool world)]
   :messages [{:role "system" :content (instructions world)}
              {:role "user"
               :content (str "## The containers\n```json\n"
                             (json/write-value-as-string
                              {:place (select-keys (space/location world place) [:id :name :desc :aspects])
                               :containers (containers-json place (containers-here world place dirty) dirty)
                               :recent (find/place-history world events place history-lines)}
                              item-judge/pretty)
                             "\n```\n\nCall `tidy` now.")}]})

;; ---------------------------------------------------------------------------
;; The answer

(defn change-scope-problem
  "Why `changes` ([{thing aspect value}], as the judge gave them) reach
  beyond the `stock` and `lacking` of the containers among `things`, or
  nil. Any aspect of a thing whose id is in `free` may change (the
  steward's candidates and sleepers; none for the tidy judge, whose schema
  allows only those two keys)."
  [things free changes]
  (let [by-id (into {} (map (juxt :id identity)) things)
        containers (filter :container things)]
    (first (for [{:keys [thing aspect]} changes
                 :let [it (by-id thing)]
                 :when (not (free thing))
                 :let [problem (cond
                                 (and (not (:container it)) (empty? free))
                                 (str "changes may name only these containers: " (str/join ", " (map :id containers)) "; not " thing)
                                 (not (:container it))
                                 (str "you may change only these things: " (str/join ", " (sort free))
                                      (when (seq containers)
                                        (str "; and the stock or lacking of these containers: " (str/join ", " (map :id containers))))
                                      "; not " thing)
                                 (not (items/container-aspects (a/kebab-key aspect)))
                                 (str "of the " (:name it) " (" thing ") you may change only its stock and lacking; not " aspect))]
                 :when problem]
             problem))))

(defn- scope-problem
  "Why the answer reaches beyond the containers here, or nil: it changes
  only containers (`change-scope-problem`), and absorbs only things inside
  one."
  [things {:keys [changes absorbed]}]
  (let [by-id (into {} (map (juxt :id identity)) things)]
    (or (change-scope-problem things #{} changes)
        (first (for [{:keys [thing]} absorbed
                     :let [it (by-id thing)]
                     :when (and it (not (:in it)))]
                 (str "the " (:name it) " (" thing ") isn't inside a container; absorb only things inside one"))))))

(defn checked
  "The decoded answer `args` checked against the containers here and all
  they hold (`things`), with the scene judge's checks
  (scene-verdict/checked-verdict): only absorbable things, a container only
  with all it holds, each container absorbed into given its `stock` (C9),
  and an unchanged `stock` not recorded. A verdict, or {:error reason}."
  [world things args]
  (or (some->> (scope-problem things args) (hash-map :error))
      (scene-verdict/checked-verdict world args things (filter :container things) false)))

(defn tidy-check
  "Check a `tidy` response for `place` and its `dirty` containers."
  [world place dirty response]
  (adjudication/answer "tidy" response
                       (fn [raw]
                         (let [{:keys [args error]} (a/decode-args {:args answer-schema} raw)]
                           (if error {:error error} (checked world (containers-here world place dirty) args))))))

;; ---------------------------------------------------------------------------
;; The event

(defn tidied
  "The event, seen by nobody, of a checked answer at `place`, clearing the marks on
  the `dirty` containers."
  [world place dirty verdict]
  {:type :items/tidied :visible-to :operator
   :data (merge {:place place :summary (:summary verdict) :changes (vec (:changes verdict)) :clears (vec dirty)}
                (item-work/removal-data world verdict))})

(defn skipped
  "The event of a place skipped without a call (`skip?`): the marks cleared."
  [place dirty]
  {:type :items/tidied :visible-to :system :data {:place place :clears (vec dirty) :skipped? true}})

(defn failed
  "The event of a failed answer: nothing changed, and the marks cleared all
  the same, so one bad answer isn't asked again for ever."
  [place dirty failure]
  {:type :items/tidied :visible-to :operator :data {:place place :clears (vec dirty) :failure failure}})

;; ---------------------------------------------------------------------------
;; The mock

(defn kept-in
  "The nearest container above `it` that isn't among the `absorbed` ids."
  [world absorbed it]
  (loop [box (items/item world (:in it))]
    (if (and box (absorbed (:id box)) (:in box))
      (recur (items/item world (:in box)))
      box)))

(defn- word-in?
  "Is `phrase` a whole word or phrase of `text`, ignoring case?"
  [phrase text]
  (boolean (re-find (re-pattern (str "(?i)\\b" (java.util.regex.Pattern/quote phrase) "\\b")) text)))

(defn mock-stock
  "For the mocks: the `stock` change each container absorbed into by
  `entries` ([{thing into}]) needs (C9): its own phrase, or with none the
  absorbed names."
  [world entries]
  (vec (for [[into its] (group-by :into entries)
             :let [box (items/item world into)
                   names (str/join "; " (map #(str/lower-case (:name (items/item world (:thing %)))) its))]]
         {:thing into :aspect "stock"
          :value (or (get-in box [:aspects :stock])
                     (if (<= (count names) items/max-aspect) names "assorted things put away"))})))

(defn mock-tidy
  "For mock runs, the mock policy's stand-in for a model: absorb the
  absorbable things in the dirty containers (whole subtrees only) into the
  nearest container that stays, giving its stock (its own phrase, or with
  none the absorbed names), and on every container here drop the `;`-separated
  `lacking` entries that name a thing now in a dirty container by whole
  word (meat put in the safe clears \"meat\" from the shelves)."
  [{:keys [world place dirty]}]
  (let [inside (distinct (mapcat #(items/within world %) dirty))
        candidates (filter items/absorbable? inside)
        ids (set (map :id candidates))
        absorbed (filter #(every? (comp ids :id) (items/within world (:id %))) candidates)
        absorbed-ids (set (map :id absorbed))
        entries (mapv #(hash-map :thing (:id %) :into (:id (kept-in world absorbed-ids %))) absorbed)
        stock (mock-stock world entries)
        lacking (for [box (filter :container (containers-here world place dirty))
                      :let [now (get-in box [:aspects :lacking])]
                      :when now
                      :let [left (str/join "; " (remove (fn [phrase] (some #(word-in? phrase (:name %)) inside))
                                                        (str/split now #"; ")))]
                      :when (not= now left)]
                  {:thing (:id box) :aspect "lacking" :value left})]
    {:tool :tidy
     :args {:absorbed entries
            :changes (vec (concat stock lacking))
            :summary (cond (seq entries) "Things put away were folded into stock."
                           (seq lacking) "What is lacking was brought up to date."
                           :else "Everything was left as it was.")}}))
