(ns manor.tools.jobs
  "An operator page of everything in progress, for inspection and
  debugging: timed item jobs, who is busy, work orders (works), building
  works and plans, deliveries and visits. Each record's raw EDN is folded
  under its row. Read-only: it renders the world and changes nothing."
  (:require [clojure.pprint :as pp]
            [clojure.string :as str]
            [manor.clock :as clock]
            [manor.mechanics.items :as items]
            [manor.mechanics.money :as money]
            [manor.mechanics.space :as space]
            [manor.mechanics.works :as works]
            [manor.world :as w]))

(defn- when-at [world round]
  (cond (not (number? round)) ""
        (:clock world) (str "r" round " · " (clock/short-label (:clock world) round (:round world)))
        :else (str "r" round)))

(defn- who [world id] (when id [:a {:href (str "/agent/" id)} (:name (w/agent world id) id)]))
(defn- place [world id] (when id (:name (space/location world id) id)))
(defn- thing [world id] (when id (or (:name (items/item world id)) (get-in world [:items-gone id :name]) id)))
(defn- show-money [world n]
  (when (number? n) (if-let [m (money/spec world)] (money/display m n) (str n))))

(defn- raw [x] [:details [:summary.vis "raw"] [:pre (with-out-str (pp/pprint x))]])

(defn- section [title rows head row-fn]
  [:section [:h2 title " (" (count rows) ")"]
   (if (seq rows)
     [:div.scroll-x [:table [:tr (for [h head] [:th h])] (for [r rows] (row-fn r))]]
     [:div.vis "None."])])

(defn- due-class [world due] (when (and (number? due) (< due (:round world))) "overdue"))

(defn- item-jobs [world]
  (section "Item jobs · timed work in progress" (items/jobs world)
           ["id" "who" "doing" "where" "things" "started" "due" "work"]
           (fn [{:keys [id actor doing started due work-order] :as job}]
             [:tr {:class (due-class world due)}
              [:td id] [:td (who world actor)] [:td doing (raw job)] [:td (place world (:place job))]
              [:td (str/join ", " (map #(thing world %) (:items job)))]
              [:td (when-at world started)] [:td (when-at world due)]
              [:td (when work-order (str (:id work-order) " phase " (:phase work-order)))]])))

(defn- busy [world]
  (section "Busy people" (filter :busy (w/agents-in-order world))
           ["who" "activity" "until" "job" "flags"]
           (fn [{:keys [id busy]}]
             [:tr {:class (due-class world (:until busy))}
              [:td (who world id)] [:td (:activity busy) (raw busy)] [:td (when-at world (:until busy))]
              [:td (:job busy)]
              [:td (str/join " " (for [k [:asleep? :hibernating? :started-alone?] :when (get busy k)] (name k)))
               (when (:interrupted-by busy) (str " interrupted by " (:interrupted-by busy)))]])))

(defn- phases [ps]
  (str/join "; " (for [{:keys [done minutes]} ps] (str (or done 0) "/" minutes " min"))))

(defn- work-orders [world]
  (let [all (sort-by (juxt #(not (contains? works/open-statuses (:status %))) :n) (vals (works/work-orders world)))]
    (section "Work orders · works (open first)" all
             ["id" "kind" "status" "planner" "orderer" "worker" "place" "target" "price" "phases" "summary"]
             (fn [wo]
               [:tr {:class (when-not (contains? works/open-statuses (:status wo)) "closed")}
                [:td (:id wo)] [:td (some-> (:kind wo) name) (when (:away? wo) " (away)")]
                [:td (some-> (:status wo) name) (when (:due wo) [:div.vis "due " (when-at world (:due wo))])]
                [:td (who world (:planner wo))] [:td (who world (:orderer wo))] [:td (who world (:worker wo))]
                [:td (place world (:place wo))] [:td (or (thing world (:target wo)) (:target-name wo))]
                [:td (show-money world (or (:price wo) (:estimate wo)))]
                [:td (phases (:phases wo))]
                [:td (or (:summary wo) (:request wo)) (raw wo)]]))))

(defn- building [world]
  (list
   (section "Building works" (get-in world [:state :works])
            ["room" "name" "plan" "by" "due"]
            (fn [b] [:tr {:class (due-class world (:due b))}
                     [:td (:room b)] [:td (:name b) (raw b)] [:td (:plan-id b)] [:td (who world (:by b))]
                     [:td (when-at world (:due b))]]))
   (section "Building plans" (sort-by :id (vals (get-in world [:state :plans])))
            ["id" "name" "drawn by" "for" "price" "built?" "holders"]
            (fn [p] [:tr [:td (:id p)] [:td (:name p) (raw p)] [:td (who world (:drawn-by p))] [:td (who world (:for p))]
                     [:td (show-money world (:price p))] [:td (if (:built? p) "yes" "")]
                     [:td (str/join ", " (sort (:holders p)))]]))))

(defn- orders [world]
  (section "Deliveries · orders sent up" (sort-by (juxt :due :id) (vals (get-in world [:state :orders])))
           ["id" "item" "from" "to" "buyer" "due"]
           (fn [o] [:tr {:class (due-class world (:due o))}
                    [:td (:id o)] [:td (or (:item o) (thing world (:item-id o))) (raw o)] [:td (place world (:location o))]
                    [:td (place world (:to o))] [:td (who world (:buyer o))] [:td (when-at world (:due o))]])))

(defn- visits [world]
  (section "Visits · scheduled or here"
           (sort-by (juxt :arrive :id) (filter #(#{:scheduled :here} (:status %)) (vals (get-in world [:state :visits]))))
           ["id" "guest" "host" "status" "arrives" "by" "reason"]
           (fn [v] [:tr [:td (:id v)] [:td (who world (:guest v))] [:td (who world (:host v))] [:td (name (:status v))]
                    [:td (when-at world (:arrive v))] [:td (some-> (:by v) name)] [:td (:reason v) (raw v)]])))

(defn body
  "The page's sections for `world`."
  [world]
  (list
   [:style "tr.overdue td{color:#fc8} tr.closed td{color:#777} td{vertical-align:top}"]
   [:div.vis "Round " (:round world) (when (:clock world) (str " · " (clock/world-label world (:round world))))
    ". Orange: due before this round. Grey: closed works."]
   (item-jobs world) (busy world) (work-orders world) (building world) (orders world) (visits world)))
