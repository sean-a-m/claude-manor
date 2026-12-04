(ns manor.judging.portion
  "Moving part of a thing (docs/archived/quantity-split-design.md): an optional
  freeform `amount` on `give`, `take`, `put-in`, `put-down` and `dispatch`
  makes the call a query, put to a very narrow judge that sees only the
  thing (or the container it comes from) and the amount asked for. It
  answers `split`, `whole`, `drawn` (from a container's untracked `stock`)
  or `refused`; the engine then makes the part (items/split-part, or
  items/drawn-item) and the action moves it, through its own :valid? and
  :effect. `divisible` adds all of this to a moving action, so no action
  has code of its own for amounts."
  (:require [clojure.string :as str]
            [malli.json-schema :as mjs]
            [manor.actions :as a]
            [manor.format :as fmt]
            [manor.adjudication :as adjudication]
            [manor.core.items :as items]
            [manor.judging.scene.verdict :as scene-verdict]
            [manor.core.purchases :as purchases]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def amount-arg
  "The moving actions' optional `amount`: how much of the thing, in the
  agent's own words."
  [:amount {:optional true} [:string {:min 1 :max items/max-amount}]])

;; ---------------------------------------------------------------------------
;; What the judge sees

(defn view
  "What the judge is shown of the source `id`, with ids: for a thing, its
  name, desc and aspects; for a container, its name, `stock` and `lacking`
  and its direct contents by id, name and aspects. The re-check compares it
  with the same view of the world as it is then."
  [world id]
  (when-let [it (items/item world id)]
    (if (:container it)
      {:container (cond-> {:id id :name (:name it)
                           :contents (mapv #(select-keys % [:id :name :aspects]) (items/contents world id))}
                    (get-in it [:aspects :stock]) (assoc :stock (get-in it [:aspects :stock]))
                    (get-in it [:aspects :lacking]) (assoc :lacking (get-in it [:aspects :lacking])))}
      {:thing (select-keys it [:id :name :desc :aspects])})))

(defn- shown-json
  "The `view` as the judge reads it, with the amount asked for: no id for
  the source itself, which it needn't name."
  [shown requested]
  (assoc (update shown (if (:container shown) :container :thing) dissoc :id) :requested requested))

(def side
  "One side of a split: its amount, and a new name or desc where the old
  one would no longer read true for it."
  [:map
   [:amount scene-verdict/aspect-value]
   [:name {:optional true} [:string {:min 1 :max items/max-name}]]
   [:desc {:optional true} [:string {:min 1 :max items/max-desc}]]])

(def answer-schema
  [:map
   [:outcome [:enum "split" "whole" "drawn" "refused"]]
   [:thing {:optional true} :string]
   [:part {:optional true} side]
   [:remainder {:optional true} side]
   [:drawn {:optional true} [:map
                             [:name [:string {:min 1 :max items/max-name}]]
                             [:desc [:string {:min 1 :max items/max-desc}]]
                             [:aspects {:optional true} [:map-of :keyword :string]]
                             [:consumable :boolean]]]
   [:stock {:optional true} scene-verdict/aspect-value]
   [:reason {:optional true} [:string {:min 1 :max 200}]]])

(defn- source-id [shown] (:id (or (:container shown) (:thing shown))))

(defn- divisible-content?
  "May the content `id` of a container be split: not a container, fixed,
  a written character or a thing with writing on it?"
  [world id]
  (let [it (items/item world id)]
    (not (or (some it [:container :fixed? :contact-id]) (items/written? it)))))

(defn- side-problem [k {:keys [amount]}]
  (when (str/blank? amount) (str k " needs a non-blank amount")))

(defn- drawn-problem
  "Why the `drawn` entry won't do from the container `box`, or nil: checked
  as the scene judge's `made` is, with an `amount` aspect, and making a
  valid item in it."
  [world box drawn]
  (or (when-not (get-in box [:aspects :stock]) "drawn needs a container with a stock; this one has none, so refuse")
      (when-not drawn "drawn needs a drawn entry: the new thing's name, desc, aspects with its amount, and consumable")
      (scene-verdict/made-problem [] [box] [] [(assoc drawn :from (:id box))])
      (when (str/blank? (get-in drawn [:aspects :amount])) "drawn needs an amount aspect: how much was drawn")
      (try (items/drawn-item world (assoc (select-keys drawn [:name :desc :aspects]) :consumable? (:consumable drawn))
                             (:id box) nil)
           nil
           (catch clojure.lang.ExceptionInfo e (ex-message e)))))

(defn- outcome-problem
  "Why the decoded answer `args` won't do for the source shown, or nil:
  structure only."
  [world shown {:keys [outcome thing part remainder drawn reason]}]
  (let [box (when (:container shown) (items/item world (source-id shown)))
        listed (set (map :id (get-in shown [:container :contents])))]
    (case outcome
      "refused" (when (str/blank? reason) "refused needs a reason: one plain sentence saying why and what they could do instead")
      "split" (or (when-not (and part remainder) "split needs part and remainder")
                  (side-problem "part" part)
                  (side-problem "remainder" remainder)
                  (when box
                    (cond (not (listed thing)) (str "from a container, split needs thing, one of the contents listed: "
                                                    (str/join ", " (sort listed)))
                          (not (divisible-content? world thing)) (str thing " can't be divided: answer whole or refused")))
                  (:problem (items/split-part world (if box thing (source-id shown)) part remainder)))
      "whole" (when box
                (cond (not (listed thing)) (str "from a container, whole needs thing, one of the contents listed: "
                                                (str/join ", " (sort listed)))
                      (:fixed? (items/item world thing)) (str thing " is fixed in place and can't be moved: answer refused")))
      "drawn" (if box
                (drawn-problem world box drawn)
                "drawn is only for a container's stock; answer split, whole or refused"))))

(defn- normalised
  "The answer with its drawn aspects' keys normalised, `stock` kept only
  with `drawn`, and the fields no outcome uses dropped."
  [{:keys [outcome] :as args}]
  (let [keep-keys (case outcome
                    "refused" [:outcome :reason]
                    "split" [:outcome :thing :part :remainder]
                    "whole" [:outcome :thing]
                    "drawn" [:outcome :drawn :stock])
        kept (select-keys args keep-keys)]
    (cond-> kept
      (:drawn kept) (update :drawn #(first (scene-verdict/made-entries [%]))))))

(defn portion-check
  "The checked answer, on the `world` the request was built from, with
  what the judge was `shown` attached under :shown (the re-check compares
  it later): structure only."
  [world shown response]
  (adjudication/answer
   "portion" response
   (fn [raw]
     (let [{:keys [args error]} (a/decode-args {:args answer-schema} raw)
           args (when args (normalised args))
           problem (or error (outcome-problem world shown args))]
       (if problem
         {:error problem}
         (assoc args :shown shown))))))

(defn request
  "The portion judge's request: only the source (`view`) and the amount
  asked for, as JSON, nothing of the actor, the place or the history."
  [world _actor {id :item amount :amount}]
  (let [shown (view world id)]
    {:messages [{:role "system" :content (prompts/render world "judges/portion.md" {:advised-aspect items/advised-aspect})}
                {:role "user" :content (fmt/->json (shown-json shown amount))}]
     :tools [{:type "function"
              :function {:name "portion" :description (prompts/render world "judges/tools/portion.md" {})
                         :parameters (mjs/transform answer-schema)}}]
     :ctx {:shown shown :requested amount}
     :check #(portion-check world shown %)}))

;; ---------------------------------------------------------------------------
;; The mock

(def ^:private number-words
  {"a" 1 "an" 1 "one" 1 "two" 2 "three" 3 "four" 4 "five" 5 "six" 6 "seven" 7
   "eight" 8 "nine" 9 "ten" 10 "eleven" 11 "twelve" 12})

(defn- mock-request
  "For the mock only: a request read as [count words], the count a leading
  integer or number word (nil if none), the words what follows."
  [requested]
  (let [[head & more] (str/split (str/trim (str/lower-case requested)) #"\s+")
        n (or (parse-long head) (number-words head))]
    [n (str/join " " (if n more (cons head more)))]))

(defn- mock-lot
  "For the mock only: a thing's amount as [count unit], from \"3 × one\" or
  a lone unit (one of it)."
  [amount]
  (if-let [[_ n unit] (re-matches #"(\d+) × (.+)" (str amount))]
    [(parse-long n) unit]
    [1 (or amount "one")]))

(defn- mock-thing
  "The mock's answer for a thing `it` and a request of `n`."
  [it n whole?]
  (let [[total unit] (mock-lot (get-in it [:aspects :amount]))]
    (cond
      (or whole? (= n total)) {:outcome "whole"}
      (nil? n) {:outcome "refused" :reason "The mock can't divide that."}
      (< n total) {:outcome "split" :part {:amount (purchases/amount n unit)}
                   :remainder {:amount (purchases/amount (- total n) unit)}}
      :else {:outcome "refused" :reason (str "There are only " total ".")})))

(defn mock-portion
  "A deterministic free portion judge, reading its :ctx: see
  docs/archived/quantity-split-design.md, section 12."
  [{:keys [shown requested]}]
  (let [[n words] (mock-request requested)
        whole? (#{"all" "the lot" "all of it"} (str/lower-case (str/trim requested)))
        {:keys [container thing]} shown]
    {:tool :portion
     :args (if container
             (let [meant (when-not (str/blank? words)
                           (first (filter #(str/includes? (str/lower-case (:name %)) words) (:contents container))))]
               (cond
                 meant (assoc (mock-thing meant n whole?) :thing (:id meant))
                 (and (:stock container) (not (str/blank? words)))
                 {:outcome "drawn" :drawn {:name (str (str/upper-case (subs words 0 1)) (subs words 1))
                                           :desc (str "Some " words ".") :aspects {:amount requested} :consumable true}}
                 :else {:outcome "refused" :reason "The mock finds nothing like that in it."}))
             (mock-thing thing n whole?))}))

(def adjudicators
  {:items/portion {:request (fn [world actor args _] (request world actor args))
                   :mock mock-portion
                   :failure-reply "You couldn't divide it; nothing was moved."}})

;; ---------------------------------------------------------------------------
;; The structural refusals, before any call

(defn- amount-reason
  "Why a call of the plain `action` with an amount can't go to the judge,
  or nil. A person, a fixed thing that isn't a container or a written
  character is never divided. A container is the source the part comes
  from, checked by `source-reason` (fn [world actor args]); an action
  without one (`put-down`, `dispatch`) moves only what's held directly. A
  thing is checked by the action's own :valid?."
  [action source-reason world actor {id :item amount :amount :as args}]
  (let [it (items/item world id)]
    (cond
      (str/blank? amount) "amount needs some words saying how much; leave it out to move the whole thing"
      (w/agent world id) "a person can't be divided; leave out amount"
      (nil? it) (a/check action world actor (dissoc args :amount))
      (or (:contact-id it) (items/written? it)) (str "the " (:name it) " can't be divided")
      (and (:container it) (nil? source-reason))
      (str "take what you want out of the " (:name it) " first (`take` with `amount`), then " (name (:name action)) " it")
      (:container it) (or (source-reason world actor args)
                          (when-not (or (seq (items/contents world id)) (get-in it [:aspects :stock]))
                            (str "the " (:name it) " holds nothing")))
      (:fixed? it) (str "the " (:name it) " is moved whole; leave out amount")
      :else (a/check action world actor (dissoc args :amount)))))

;; ---------------------------------------------------------------------------
;; The effects

(defn- with-amount
  "A move event for the part `id` with its `amount` in its data, which the
  narration shows after the thing."
  [id amount e]
  (cond-> e (= id (get-in e [:data :item])) (assoc-in [:data :amount] amount)))

(defn- stock-change
  "The container's stock change for a draw, in the finder's shape, or nil
  when the judge gave none or the same phrase."
  [box stock]
  (let [from (get-in box [:aspects :stock])
        to (when-not (str/blank? stock) stock)]
    (when (and (some? stock) (not= from to))
      {:item (:id box) :aspect :stock :from from :to to})))

(defn- making
  "What the judge's verdict makes on `world`: {:setup [events] :part id
  :amount text?}, or {:problem text}."
  [world {:keys [outcome thing part remainder drawn stock shown]}]
  (let [id (if (and (:container shown) (not= "drawn" outcome)) thing (source-id shown))]
    (case outcome
      "whole" {:setup [] :part id}
      "split" (let [{p :part problem :problem :as made} (items/split-part world id part remainder)]
                (if problem
                  {:problem "you couldn't divide it"}
                  {:setup [(items/split id made)] :part (:id p) :amount (:amount part)}))
      "drawn" (let [box (items/item world id)
                    it (items/drawn-item world (assoc (select-keys drawn [:name :desc :aspects]) :consumable? (:consumable drawn))
                                         id nil)]
                {:setup [(items/drawn it id (keep identity [(stock-change box stock)]))]
                 :part (:id it) :amount (get-in drawn [:aspects :amount])}))))

(defn- plan
  "What a call of the plain `action` with an amount comes to on `world`,
  after the judge's `verdict`: {:events [...]}, or {:problem reason},
  {:changed name} when what the judge was shown has changed since, or
  {:refused reason}. The part is made on a scratch world, then checked and
  moved there by the action's own :valid? and :effect, with :item the
  part and no amount. Pure."
  [action source-reason world actor args {:keys [outcome reason shown] :as verdict}]
  (let [now (amount-reason action source-reason world actor args)]
    (cond
      now {:problem now}
      (not= shown (view world (source-id shown))) {:changed (:name (or (:container shown) (:thing shown)))}
      (= "refused" outcome) {:refused reason}
      :else
      (let [{:keys [setup part amount problem]} (making world verdict)]
        (if problem
          {:problem problem}
          (let [scratch (reduce w/apply-event world setup)
                move-args (assoc (dissoc args :amount) :item part)]
            (if-let [r (a/check action scratch actor move-args)]
              {:problem r}
              {:events (into setup (cond->> (a/effect-events action scratch actor move-args)
                                     amount (mapv #(with-amount part amount %))))})))))))

(defn- capitalised [s] (if (str/blank? s) s (str (str/upper-case (subs s 0 1)) (subs s 1))))

(defn- part-id
  "The id of the thing moved, from the `events` emitted: the part a split or
  a draw made, or for a whole, the thing of the first move."
  [events]
  (let [setup (first (filter #(#{:item/split :item/drawn} (:type %)) events))]
    (case (:type setup)
      :item/split (get-in setup [:data :part :id])
      :item/drawn (get-in setup [:data :item :id])
      (get-in (first events) [:data :item]))))

(defn- whereabouts
  "Where the thing `id` is now, as the mover is told it: who has it (\"you\"
  for the mover), what it's in, or that it lies here; \"sent off\" once it
  has left the map (dispatch)."
  [world actor id]
  (let [it (items/item world id)
        name-of #(:name (w/agent world %) %)]
    (cond
      (nil? it) "sent off"
      (= actor (:custodian it)) "you have it"
      (:custodian it) (str (name-of (:custodian it)) " has it")
      (:in it) (str "it is in the " (items/lower-first (:name (items/item world (:in it)) (:in it))))
      :else "it lies here")))

(defn- moved-reply
  "The reply once something was moved, from the `events` emitted and the
  world after them: the part with its amount and id and where it is now,
  then what is left and where that is, or where it was drawn from. Said
  once, of this move only, so it can't go stale."
  [world actor events]
  (let [setup (first (filter #(#{:item/split :item/drawn} (:type %)) events))
        part (part-id events)
        moved #(prompts/render world "docs/items/portion/moved.md"
                               {:id part :amount %1 :where (whereabouts world actor part) :left %2})]
    (case (:type setup)
      :item/split (let [rest-id (get-in setup [:data :item])]
                    (moved (get-in setup [:data :part :aspects :amount])
                           (prompts/render world "docs/items/portion/left.md"
                                           {:id rest-id
                                            :amount (get-in setup [:data :remainder :aspects :amount])
                                            :where (whereabouts world actor rest-id)})))
      :item/drawn (moved (get-in setup [:data :item :aspects :amount])
                         (prompts/render world "docs/items/portion/drawn.md"
                                         {:container (items/lower-first (:name (items/item world (get-in setup [:data :from]))))}))
      (prompts/render world "docs/items/portion/whole.md" {:id part :where (whereabouts world actor part)}))))

(defn- own-move-reply
  "The action's own reply to the move of the part, after the divided
  reply (dispatch's \"Sent: …\"), or nothing when it has none but \"ok\".
  Only a plain :effect action's 3-argument :reply is asked."
  [action world actor args events]
  (when-let [f (when-not (or (:run action) (:react action)) (:reply action))]
    (let [part (part-id events)
          r (f world actor (assoc (dissoc args :amount) :item part))]
      (when (and (string? r) (not= "ok" r)) (str " " r)))))

(defn- unmoved-reply
  "The reply when nothing was moved: why, from the :run's `plan`."
  [world {:keys [problem changed refused]}]
  (cond
    changed (prompts/render world "docs/items/portion/changed.md" {:thing (items/lower-first changed)})
    refused (prompts/render world "docs/items/portion/refused.md" {:reason refused})
    :else (prompts/render world "docs/items/portion/problem.md" {:reason (capitalised (str problem))})))

(defn amount-doc
  "The `{{amount}}` of a moving action's doc: how to move only part of a
  thing, and with `container?`, part of what a container holds."
  [world container?]
  (str (prompts/render world "docs/items/portion/amount.md" {})
       (when container? (str " " (prompts/render world "docs/items/portion/amount-container.md" {})))))

(defn divisible
  "The moving `action` with an optional `amount`. Without one, a call does
  what the action does (its own :run, else its :effect); with one, its
  :run asks the portion judge (:items/portion), whose verdict `plan`
  carries out with the action's own :valid? and :effect. `source-reason`
  (fn [world actor args]), if given, says why a container named as `item`
  can't be the source of the part; without it, a container with an amount
  is refused (only what's held directly is moved). The action's :kind,
  :react and :ends-turn? (never true with an amount) stay; an amount on a
  call that would let go of a person or a fixed thing is refused by its
  :valid?."
  ([action] (divisible action nil))
  ([action source-reason]
   (let [own-run (:run action)
         own-reply (:reply action)
         outcome-reply? (or own-run (:react action))
         own-ends? (:ends-turn? action)]
     (cond->
      (assoc action
             :args (conj (a/args-schema action) amount-arg)
             :doc (fn [world] (str (a/description action world) " " (amount-doc world (some? source-reason))))
             :valid? (fn [world actor args]
                       (if (:amount args)
                         (amount-reason action source-reason world actor args)
                         (a/check action world actor args)))
             :run (fn [world actor args {:keys [adjudicate] :as services}]
                    (cond
                      (:amount args) (let [verdict (adjudicate :items/portion args)
                                           world ((:world services))
                                           planned (plan action source-reason world actor args verdict)]
                                       ;; :after, so the reply tells only of the move, not of what
                                       ;; happened while the judge was asked
                                       {:result {:verdict verdict :planned planned :after (:seq world)}
                                        :events (:events planned)})
                      own-run (own-run world actor args services)
                      :else {:events (a/effect-events action world actor args)}))
             :reply (fn [world actor args {:keys [result] :as outcome}]
                      (let [{:keys [planned after]} result
                            events (filter #(> (:id %) after) (:events outcome))]
                        (cond
                          (not (:amount args)) (cond (nil? own-reply) "ok"
                                                     outcome-reply? (own-reply world actor args outcome)
                                                     :else (own-reply world actor args))
                          (seq (:events planned)) (str (moved-reply world actor events)
                                                       (own-move-reply action world actor args events))
                          :else (unmoved-reply world planned)))))
       own-ends? (assoc :ends-turn? (fn [world actor args result events]
                                      (and (not (:amount args)) (own-ends? world actor args result events))))))))
