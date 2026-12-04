(ns manor.judging.read
  "Reading and writing on things (docs/archived/written-text-design.md). An item may
  carry :text, the words written on it, which no view or `look` shows.

  - `read {item}`: the words on a thing within reach. Free when it has
    :text or a :summary-cache; for a thing with neither (a written character,
    a ledger, a letter made by work), a query to the reader judge, which says
    in summary what it would plausibly say. Its answer is kept as the
    thing's :summary-cache (engine and judge only), so later reads are free
    and everyone is told the same. Those present see that someone reads it,
    never what it says. Offered on a turn and on a conversation line.
  - `write {text, item?, name?}`: words added to a thing within reach, after
    what's written there; without `item`, a new thing to write on (the
    world's blank, `items/writing-blank`), carried by the writer, named
    `name` if given. Once a turn, never on a line.

  The reader judge sees the reader's whole agent record (decision 8.E), so
  fields added later reach it without changes here."
  (:require [clojure.string :as str]
            [malli.json-schema :as mjs]
            [manor.actions :as a]
            [manor.adjudication :as adjudication]
            [manor.core.items :as items]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.space :as space]
            [manor.format :as fmt]
            [manor.prompts :as prompts]
            [manor.recent :as recent]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; What's within reach

(defn- reach-reason
  "Why `actor` can't get at the item `id` to read or write on it, or nil:
  it must be carried, or lie here (in something here, closed or not)."
  [world actor id verb]
  (let [it (items/item world id)]
    (cond
      (nil? (space/location-of world actor)) (str "you can't " verb " while travelling")
      (nil? it) (str "there's no item with id " id)
      (not (items/reachable? world actor it)) (str "the " (:name it) " isn't here or carried by you"))))

(defn- anything-within-reach?
  "Is there anything `actor` could read: something carried, or lying here?"
  [world actor]
  (let [here (space/location-of world actor)]
    (boolean (and here (or (seq (items/held-by world actor)) (seq (items/items-at world here)))))))

;; ---------------------------------------------------------------------------
;; The reader judge

(def answer-schema
  [:map [:summary [:string {:min 1 :max items/max-summary-cache}]]])

(defn- check-answer [raw]
  (let [{:keys [args error]} (a/decode-args {:args answer-schema} raw)]
    (if error {:error error} {:summary (str/trim (:summary args))})))

(defn- owner-name [world owner] (or (:name (w/agent world owner)) owner))

(defn- thing-json
  "What the reader judge is shown of the thing: what it is, whose, what it's
  in, and for a written character whom it's for (the contact's public
  name and line, never their record)."
  [world it]
  (let [box (some->> (:in it) (items/item world))
        contact (some->> (:contact-id it) (get (get-in world [:state :contacts])))]
    (cond-> (select-keys it [:id :name :desc :aspects])
      (:owner it) (assoc :owner (owner-name world (:owner it)))
      box (assoc :in (:name box))
      (:custodian it) (assoc :carried-by (owner-name world (:custodian it)))
      contact (assoc :character-for (select-keys contact [:name :line :known-as])))))

(defn read-request
  "The reader judge's request: the reader's whole record, their position
  and place, the thing, and the reader's recent lines."
  [world actor {id :item} events]
  (let [it (items/item world id)
        here (space/location-of world actor)]
    {:messages [{:role "system" :content (prompts/render world "judges/read.md" {:max-summary items/max-summary-cache})}
                {:role "user" :content (fmt/->json {:reader (assoc (w/agent world actor)
                                                                   :position (:title (positions/position world actor)))
                                                    :place (select-keys (space/location world here) [:id :name :desc])
                                                    :thing (thing-json world it)
                                                    :recent (recent/lines world events actor)})}]
     :tools [{:type "function"
              :function {:name "read" :description (prompts/render world "judges/tools/read.md" {})
                         :parameters (mjs/transform answer-schema)}}]
     :ctx {:world world :item it}
     :check #(adjudication/answer "read" % check-answer)}))

(defn mock-reader
  "For mock runs: a plain summary from the thing's name."
  [{:keys [item]}]
  {:tool :read :args {:summary (str "A few lines of ordinary writing on the " (str/lower-case (:name item)) ".")}})

(def adjudicators
  {:items/read {:request read-request :mock mock-reader
                :failure-reply "You can't make out what it says."}})

;; ---------------------------------------------------------------------------
;; read

(defn- judged?
  "Is reading `id` a call to the reader judge: it exists and has neither
  words written on it nor a kept summary?"
  [world {id :item}]
  (let [it (items/item world id)]
    (boolean (and it (not (items/written? it)) (not (:summary-cache it))))))

(defn- read-reason [world actor {id :item}]
  (or (reach-reason world actor id "read")
      (physical/sight-reason world actor "read")))

(defn- read-event [world actor id summary]
  {:type :item/read :visible-to (space/here world actor)
   :data (cond-> {:item id} summary (assoc :summary-cache summary))})

(defn reading
  "What the reader is told of `it`: its kept summary, then the words
  written on it, under its name."
  [it]
  (let [{:keys [text summary-cache]} it]
    (str "The " (str/lower-case (:name it)) " (" (:id it) "): "
         (cond
           (and summary-cache text) (str summary-cache "\n\nWritten on it besides:\n" text)
           text (str "it reads:\n" text)
           summary-cache summary-cache
           :else "you can't make out what it says."))))

(def read-action
  {:name :read
   :kind :free
   :per-turn 4
   :doc (prompts/doc "docs/items/read.md")
   :args [:map [:item :string]]
   :available? anything-within-reach?
   :valid? read-reason
   :effect (fn [world actor {id :item}] [(read-event world actor id nil)])
   ;; an item with neither words nor a kept summary is read by the reader judge
   :run (fn [world actor {id :item :as args} {:keys [adjudicate] :as services}]
          (if (judged? world args)
            (let [{:keys [summary]} (adjudicate :items/read args)]
              {:events [(read-event ((:world services)) actor id summary)]})
            {:events [(read-event world actor id nil)]}))
   :reply (fn [world _ {id :item} _] (reading (items/item world id)))})

;; ---------------------------------------------------------------------------
;; write

(defn- write-reason [world actor {id :item text :text new-name :name}]
  (or (when (nil? (space/location-of world actor)) "you can't write while travelling")
      (physical/disabled-reason world actor :grasp "write")
      (physical/sight-reason world actor "write")
      (when id
        (or (reach-reason world actor id "write on it")
            (when new-name "name is only for a new thing to write on; leave it out when you give item")
            (let [it (items/item world id)
                  ;; what's already there, and the blank line before the new words
                  room (if (:text it) (- items/max-text (count (:text it)) 2) items/max-text)]
              (when (> (count text) room)
                (str "there's room for only " (max 0 room) " more characters on the " (:name it))))))))

(defn- blank-fields
  "A new thing to write on, carried and owned by `actor`: the world's blank,
  named `new-name` if given."
  [world actor new-name]
  (cond-> (assoc (items/writing-blank world) :custodian actor :owner actor)
    (not (str/blank? new-name)) (assoc :name (str/trim new-name))))

(defn- write-events [world actor {id :item text :text new-name :name}]
  (if id
    [{:type :item/written :visible-to (space/here world actor) :data {:item id :text text}}]
    (let [made (items/new-item world (blank-fields world actor new-name))]
      [{:type :item/written :visible-to (space/here world actor) :data {:item (:id made) :text text :made made}}])))

(defn- write-reply
  "Where the words went: the thing's name and id, so it can be handed on.
  A free action's reply sees only the world after it, so a new thing is the
  one the writer carries whose words are exactly these (write is once a
  turn, so there's only one)."
  [world actor {id :item text :text}]
  (let [it (if id
             (items/item world id)
             (last (sort-by :id (filter #(= text (:text %)) (items/held-by world actor)))))]
    (str "Written on the " (str/lower-case (:name it)) " (" (:id it) ").")))

(def write-action
  {:name :write
   :kind :free
   :per-turn 1
   :doc (prompts/doc "docs/items/write.md" {:max-text items/max-text :max-name items/max-name})
   :args [:map
          [:text [:string {:min 1 :max items/max-text}]]
          [:item {:optional true} :string]
          [:name {:optional true} [:string {:min 1 :max items/max-name}]]]
   :available? (fn [world actor] (some? (space/location-of world actor)))
   :valid? write-reason
   :effect write-events
   :reply write-reply})

(def actions [read-action write-action])
