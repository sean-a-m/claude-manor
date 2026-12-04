(ns manor.features.post
  "The post, as a stopgap (docs/investigations/letters-and-post-investigation.md): someone
  whose position `:dispatches` (England: the postmistress) can `dispatch` a
  letter or parcel they carry, at a place with the `:post-office` service.
  It leaves the map at once, recorded under :items-gone with its fate, and
  the holder is told it's on its way, so nobody carries a posted letter
  about. Nothing arrives anywhere and no reply comes: there is no postal
  system behind it yet.

  Room to grow: each dispatch is also kept as a record in [:state :post],
  with the whole item as it was (its description, which for a written
  letter holds its words, its owner and the things inside it), who handed
  it in (`dispatch`'s optional `from`), the counter, where it's addressed and the round.
  Its :status is :sent. A later postal system (delivery to people on the
  map, letters to people elsewhere read by a judge, replies) needs only a
  tick that reads :sent records and moves them on with events of its own
  (:delivered, :answered), re-adding the item with `items/added` where it
  arrives; nothing here has to change.

    [:state :post \"post-1\"] {:id \"post-1\" :item {...the item...} :inside [{...}]
                              :to \"Mrs Hale, Dudley\" :clerk \"mrs-bell\" :from \"hale\"
                              :at \"post-office\" :round 12 :status :sent}

  Generic across settings: the code knows only a capability and a service.
  The words (the tool's doc, the rules section, the fate, the reply) are
  prompt templates under docs/post/ and rules/sections/post.md, which a
  setting pack may override; a pack gives `:dispatches` to whichever
  position sends things off (a palace's gate eunuch, a town's post clerk)
  and marks their office `:post-office`."
  (:require [manor.core.items :as items]
            [manor.judging.portion :as portion]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(def max-to "Characters in `to`: where it's going, in words." 120)

(defn post-office? [world place]
  (contains? (:services (space/location world place)) :post-office))

(defn- dispatchers?
  "Does any position in the run send things off (:dispatches)?"
  [world]
  (boolean (some #(contains? (set (:capabilities %)) :dispatches) (vals (get-in world [:state :positions])))))

(defn applies?
  "Has the world a post: a post office and a position that dispatches?"
  [world]
  (and (dispatchers? world)
       (boolean (some #(contains? (:services %) :post-office) (vals (get-in world [:space :locations]))))))

(defn can-dispatch?
  "Is `dispatch` worth offering `actor` now: they're active, their position
  `:dispatches`, they're at a post office and carry something?"
  [world actor]
  (boolean (and (w/active? world actor)
                (positions/capable? world actor :dispatches)
                (post-office? world (space/location-of world actor))
                (seq (items/held-by world actor)))))

(defn dispatch-reason
  "Why `actor` can't send the item `id` off, or nil: they must be at a post
  office, able to grasp, carrying it themselves, and it must be an ordinary
  portable thing that no mechanic depends on (a written character, goods
  sent up or waiting)."
  [world actor {id :item to :to from :from}]
  (let [it (items/item world id)]
    (cond
      (not (post-office? world (space/location-of world actor))) "you can send things off only at the post office"
      (not (physical/can? world actor :grasp)) (physical/disabled-reason world actor :grasp "handle the post")
      (nil? it) (str "there's no item with id " id)
      (not= actor (:custodian it)) (str "you are not carrying " id "; it must be handed to you first (`give`)")
      (:fixed? it) (str "the " (:name it) " can't be sent")
      (items/identity-bound? it) (str "the " (:name it) " can't be sent by post")
      (not (seq to)) "say where it's going in `to`"
      (and from (or (= from actor) (nil? (w/agent world from)))) "`from` must be the id of the person who handed it in, or left out")))

(defn records
  "Every dispatched thing's record, by id (see the namespace docstring)."
  [world]
  (get-in world [:state :post] {}))

(defn- next-id [world] (str "post-" (inc (count (records world)))))

(defn dispatched
  "The event: the item, and anything inside it, leaves the map, and its
  record is kept, with `from`, the person who handed it in, if given. Those
  here see it. Its fate, rendered now from the setting's template, keeps the
  reducer pure and the wording the pack's."
  [world actor {id :item to :to from :from}]
  (let [it (items/item world id)]
    {:type :post/dispatched :visible-to (space/here world actor)
     :data (cond-> {:id (next-id world) :item id :name (:name it) :to to :place (space/location-of world actor)
                    :record {:item (dissoc it :custodian :touched)
                             :inside (mapv #(dissoc % :touched) (items/within world id))}
                    :inside (mapv :id (items/within world id))
                    :fate (prompts/render world "docs/post/fate.md" {:to to})}
             from (assoc :from from))}))

(defmethod w/apply-event :post/dispatched [world {:keys [actor data]}]
  (-> world
      (items/remove-items (cons (:item data) (:inside data)) (:fate data))
      (assoc-in [:state :post (:id data)]
                (cond-> (merge (:record data)
                               {:id (:id data) :to (:to data) :clerk actor :at (:place data)
                                :round (:round world) :status :sent})
                  (:from data) (assoc :from (:from data))))))

(defmethod w/perceived-by :post/dispatched [_] :sight)
(defmethod knowledge/subjects :post/dispatched [{:keys [data]}]
  (concat (knowledge/typed :item (cons (:item data) (:inside data))) (knowledge/typed :location [(:place data)])))

(defmethod n/describe :post/dispatched [{:keys [actor data]} names]
  (str (n/who names actor) " sends off the " (:name data)
       (when-let [amount (:amount data)] (str " (" amount ")"))
       ": " (:fate data) "."))

(def plain-action
  "`dispatch` without an amount."
  {:name :dispatch
   :kind :free
   :roles :all
   :needs :dispatches
   :per-turn 4
   :available? can-dispatch?
   :doc (prompts/doc "docs/post/dispatch.md" {:max-to max-to})
   :args [:map [:item :string] [:to [:string {:min 1 :max max-to}]] [:from {:optional true} :string]]
   :valid? dispatch-reason
   :effect (fn [world actor args] [(dispatched world actor args)])
   :reply (fn [world _ args] (prompts/render world "docs/post/reply.md" {:to (:to args)}))})

(def action
  "`dispatch`, with an optional `amount` (manor.judging.portion):
  part of a carried lot sent off, the rest kept."
  (portion/divisible plain-action))

(defn rules
  "The rules section on posting things, or nil where the world has no post."
  [world]
  (when (applies? world)
    (prompts/render world "rules/sections/post.md" {})))
