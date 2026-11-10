(ns manor.mechanics.post
  "The post, as a stopgap (docs/letters-and-post-investigation.md): someone
  whose position `:dispatches` (England: the postmistress) can `dispatch` a
  letter or parcel they carry, at a place with the `:post-office` service.
  It leaves the map at once, recorded under :items-gone with its fate, and
  the holder is told it's on its way, so nobody carries a posted letter
  about. Nothing arrives anywhere and no reply comes: there is no postal
  system behind it yet.

  Generic across settings: the code knows only a capability and a service.
  The words (the tool's doc, the rules section, the fate, the reply) are
  prompt templates under docs/post/ and rules/sections/post.md, which a
  setting pack may override; a pack gives `:dispatches` to whichever
  position sends things off (a palace's gate eunuch, a town's post clerk)
  and marks their office `:post-office`."
  (:require [manor.mechanics.items :as items]
            [manor.mechanics.physical :as physical]
            [manor.mechanics.positions :as positions]
            [manor.mechanics.space :as space]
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
  [world actor {id :item to :to}]
  (let [it (items/item world id)]
    (cond
      (not (post-office? world (space/location-of world actor))) "you can send things off only at the post office"
      (not (physical/can? world actor :grasp)) (physical/disabled-reason world actor :grasp "handle the post")
      (nil? it) (str "there's no item with id " id)
      (not= actor (:holder it)) (str "you are not carrying " id "; it must be handed to you first (`give`)")
      (or (:fixed? it) (items/store? it)) (str "the " (:name it) " can't be sent")
      (items/identity-bound? it) (str "the " (:name it) " can't be sent by post")
      (not (seq to)) "say where it's going in `to`")))

(defn dispatched
  "The event: the item, and anything inside it, leaves the map. Those here
  see it. Its fate, rendered now from the setting's template, keeps the
  reducer pure and the wording the pack's."
  [world actor {id :item to :to}]
  (let [it (items/item world id)]
    {:type :post/dispatched :visible-to (space/here world actor)
     :data {:item id :name (:name it) :to to :place (space/location-of world actor)
            :inside (mapv :id (items/within world id))
            :fate (prompts/render world "docs/post/fate.md" {:to to})}}))

(defmethod w/apply-event :post/dispatched [world {:keys [data]}]
  (items/remove-items world (cons (:item data) (:inside data)) (:fate data)))

(defmethod w/perceived-by :post/dispatched [_] :sight)

(defmethod n/describe :post/dispatched [{:keys [actor data]} names]
  (str (n/who names actor) " sends off the " (:name data) ": " (:fate data) "."))

(def action
  {:name :dispatch
   :kind :free
   :roles :all
   :needs :dispatches
   :per-turn 4
   :available? can-dispatch?
   :doc (prompts/doc "docs/post/dispatch.md" {:max-to max-to})
   :args [:map [:item :string] [:to [:string {:min 1 :max max-to}]]]
   :valid? dispatch-reason
   :effect (fn [world actor args] [(dispatched world actor args)])
   :reply (fn [world actor args] (prompts/render world "docs/post/reply.md" {:to (:to args)}))})

(defn rules
  "The rules section on posting things, or nil where the world has no post."
  [world]
  (when (applies? world)
    (prompts/render world "rules/sections/post.md" {})))
