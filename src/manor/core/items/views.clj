(ns manor.core.items.views
  "What can be seen of items: the replies of `look` and `open`, and the
  item parts of each agent's view and the GM's."
  (:require [manor.core.custody :as custody]
            [manor.core.items :as items]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.world :as w]))

(defn- owner-name
  "An owner as shown: an agent's name, or the label as it is."
  [world owner]
  (or (:name (w/agent world owner)) owner))

(defn- look-item [world it]
  (cond-> (select-keys it [:id :name :desc :aspects :contact-id])
    (:owner it) (assoc :owner (owner-name world (:owner it)))
    (:fixed? it) (assoc :fixed? true)))

(def ^:private nothing-else
  "What the empty :contents of a container with a `stock` aspect reads as:
  its stock is untracked, so an empty list would read as an empty container."
  "Nothing else of note")

(defn- contents-seen
  "What's inside container `it`, each shown by `seen`; for one with a
  `stock` aspect and nothing separate inside, `nothing-else` instead of an
  empty list."
  [world seen it]
  (let [inside (mapv seen (items/contents world (:id it)))]
    (if (and (empty? inside) (get-in it [:aspects :stock])) nothing-else inside)))

(defn- as-seen
  "`it` as `shape` shows it, and if it's a container, what can be seen of
  its inside: an open one's :contents, each shown the same way, or for a
  closed one :closed and :holds, the number of things directly inside it,
  so a closed container that holds things doesn't look like an empty one."
  [world shape it]
  (case (:container it)
    :open (assoc (shape it) :contents (contents-seen world #(as-seen world shape %) it))
    :closed (assoc (shape it) :closed true :holds (count (items/contents world (:id it))))
    (shape it)))

(defn opened
  "What `open` shows of a container: its name and aspects (its `stock` and
  `lacking` among them), and its contents in detail, inner containers as
  the room would see them."
  [world box]
  (assoc (select-keys box [:name :aspects])
         :contents (contents-seen world #(as-seen world (partial look-item world) %) box)))

(defn- carried-by
  "What others see `id` carrying: what they hold, except fixed things in
  their custody, which show as `moving` (custody/shown-to-others)."
  [world id]
  (items/by-name (remove :fixed? (items/held-by world id))))

(defn look-person
  "What anyone with `id` sees of them (`look`'s people): name, appearance
  and aspects, physical statuses, what they're doing, their custody links
  as others see them and what they carry. Nothing private: no persona,
  situation, traits or inner state."
  [world id]
  (let [a (w/agent world id)
        carried (carried-by world id)]
    (cond-> (physical/with-status (select-keys a [:name :appearance :aspects]) a)
      (:busy a) (assoc :doing (get-in a [:busy :activity]))
      true (merge (custody/shown-to-others world nil id))
      (seq carried) (assoc :carrying (mapv #(select-keys % [:id :name :desc :aspects :contact-id]) carried)))))

(defn look
  "What `actor` sees on looking around: the place (with its :aspects and
  :detail, if it has them), the items lying here in detail (with what's in
  open containers), and the other people here, the dead among them, with
  their statuses and what they carry. Empty parts are left out."
  [world actor]
  (let [here (space/location-of world actor)
        loc (space/location world here)
        lying (items/by-name (items/items-at world here))
        people (sort (into (disj (space/present world here) actor) (physical/dead-at world here)))]
    (cond-> {:place (select-keys loc [:name :aspects :detail])}
      (seq lying) (assoc :items (mapv #(as-seen world (partial look-item world) %) lying))
      (seq people) (assoc :people (mapv #(look-person world %) people)))))

(defn- viewed-aspects
  "The aspects of `it` the view shows without looking: a container's `stock`
  and `lacking` (items/container-aspects), and anything's `for-sale`, so a
  buyer sees what goods can be bought from (docs/selling-design.md)."
  [it]
  (select-keys (:aspects it) (cond-> [:for-sale] (:container it) (into items/container-aspects))))

(defn- carried-seen-by-others
  "Something another person here carries, as the view lists it: its name,
  or for a thing with goods for sale, its id, name and `for-sale`."
  [it]
  (if-let [for-sale (get-in it [:aspects :for-sale])]
    {:id (:id it) :name (:name it) :aspects {:for-sale for-sale}}
    (:name it)))

(defn- carrying-seen [world id] (mapv carried-seen-by-others (carried-by world id)))

(defn- here-item
  "An item here as the view lists it: its id and name, marked fixed if it
  is (so nobody tries to `take` it), the aspects `viewed-aspects` shows,
  and whom it's waiting for while it's shown as waiting (see items/waiting?),
  and marked if it's hidden (manor.knowledge/mark)."
  [world it]
  (let [aspects (viewed-aspects it)]
    (knowledge/mark world [:item (:id it)]
                    (cond-> (select-keys it [:id :name])
                      (:fixed? it) (assoc :fixed true)
                      (seq aspects) (assoc :aspects aspects)
                      (items/waiting? world it) (assoc :waiting-for (owner-name world (get-in it [:waiting :for])))))))

(defn- carried-seen
  "Something `it` an agent carries, as their own view shows it: its id, name
  and aspects, marked heavy if it's a fixed thing in their custody (a
  wardrobe being moved), and if it's a container, everything inside it,
  open or closed, since they've had time to see what's in their own things;
  marked if it's hidden (manor.knowledge/mark)."
  [world it]
  (knowledge/mark world [:item (:id it)]
                  (cond-> (select-keys it [:id :name :aspects])
                    (:fixed? it) (assoc :heavy true)
                    (:container it) (assoc :contents (contents-seen world #(carried-seen world %) it)))))

(defn add-to-view
  "The item parts of an agent's view: what they carry (with its aspects, and
  what's inside any container of it, closed ones too),
  the items in their place, one list (names only, a container with its
  stock and lacking, anything with goods for sale with its for-sale, what's
  in open ones and how many things closed ones hold, and whom goods are
  waiting for), and what the people here carry (names, and a thing with
  goods for sale with its for-sale). The agent's own
  :carrying is always there, empty when they hold nothing, so a claim to have
  handed them something can be checked against it; the rest is left out
  when empty."
  [view world agent-id]
  (let [carried (items/by-name (items/held-by world agent-id))
        here (when (get-in view [:location :here]) (space/location-of world agent-id))
        lying (items/by-name (items/items-at world here))]
    (cond-> (assoc-in view [:you :carrying] (mapv #(carried-seen world %) carried))
      (seq lying) (assoc-in [:location :here :items] (mapv #(as-seen world (partial here-item world) %) lying))
      (get-in view [:location :people-here])
      (update-in [:location :people-here]
                 (fn [people]
                   (mapv #(let [c (carrying-seen world (:id %))] (cond-> % (seq c) (assoc :carrying c)))
                         people))))))

(defn gm-view
  "Every item, for the GM."
  [world]
  (vec (items/all world)))
