(ns manor.mechanics.visitors
  "Questions about the people who come to the house, answered from the
  records their mechanics keep (visits in [:state :visits], contacts in
  [:state :contacts]). Read-only, and here so that anything may ask without
  requiring manor.mechanics.visits or manor.mechanics.contacts.")

(defn contact-of
  "The contact (manor.mechanics.contacts) whose person is `id`, or nil."
  [world id]
  (first (filter #(= id (:agent-id %)) (sort-by :created (vals (get-in world [:state :contacts]))))))

(defn- here-as-guest
  "`id`'s visits (manor.mechanics.visits) that are :here."
  [world id]
  (filter #(and (= id (:guest %)) (= :here (:status %))) (vals (get-in world [:state :visits]))))

(defn visiting?
  "Is `id` a guest here now: one of their visits is :here?"
  [world id]
  (boolean (seq (here-as-guest world id))))

(defn from-elsewhere?
  "Is `id` a guest from elsewhere here now: one of their :here visits began
  with their arrival at the meeting place?"
  [world id]
  (boolean (some :from-away? (here-as-guest world id))))
