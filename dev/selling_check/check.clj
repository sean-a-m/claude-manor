(ns selling-check
  "A staged check of docs/selling-design.md phase 3: someone sent for to
  sell. It starts a claudeworth-small run under test-runs/ (:test? true),
  has Jessop recommend a market gardener to Fenwick at the fish stall (the
  real `recommend`: its judge, the people server and the writer), has
  Fenwick send for him and go home, moves the round counter on to just
  before he is due, gives Fenwick the goal of buying from him, and plays
  `rounds` rounds.

    clojure -J-Dmanor.run-config=/path/to/config/run.edn -M:dev \\
            -e '(load-file \"dev/selling_check/check.clj\")' \\
            -e '(selling-check/main :real)'

  The argument is :mock (free) or :real (the model of config/run.edn);
  an optional second is a suffix for the run id."
  (:require [clojure.pprint :refer [pprint]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.mechanics.contacts :as contacts]
            [manor.mechanics.goals :as goals]
            [manor.mechanics.items :as items]
            [manor.world :as w]))

(def rounds 8)
(def wanted "a market gardener with greens and vegetables to sell, for the larder")
(def goal "Buy vegetables for the larder from the market gardener you sent for, as soon as he comes to the front yard: ask what he has, have him quote it, and buy it.")

(defn- action [r n] (first (filter #(= n (:name %)) (:actions r))))
(defn- of-type [r t] (filter #(= t (:type %)) (e/events r)))
(defn- show [label x] (println (str "=== " label)) (pprint x))

(defn- act! [r actor n args]
  (let [act (action r n)]
    (when-let [reason (a/check act (e/world r) actor args)]
      (throw (ex-info (str n " refused: " reason) {:args args})))
    (e/emit! r (a/effect-events act (e/world r) actor args))))

(defn stage!
  "The recommendation, the sending for, the goal and the clock; returns the
  seller's agent id."
  [r]
  @(e/place! r "mr-fenwick" "fish-stall")
  (show "recommend" (resolve/run-query! r "jessop" (action r :recommend) {:wanted wanted :for "mr-fenwick"}))
  (let [c (last (sort-by :id (vals (get-in (e/world r) [:state :contacts]))))]
    (show "contact" (select-keys c [:id :name :line :based :agent-id]))
    (act! r "mr-fenwick" :send-for {:id (:id c)})
    @(e/place! r "mr-fenwick" "kitchen")
    (e/emit! r [{:type :agent/updated :visible-to :system
                 :data {:id "mr-fenwick" :changes (goals/starting [goal] (:round (e/world r)))}}])
    (e/emit! r [{:type :round/started :data {:round 3} :visible-to :gm}])
    (:agent-id c)))

(defn report [r seller]
  (let [world (e/world r)]
    (show "seller's purse (smallest units)" (get-in world [:state :accounts seller]))
    (show "what the seller carries" (mapv #(select-keys % [:id :name :aspects :container]) (items/held-by world seller)))
    (show "things with for-sale" (mapv #(select-keys % [:id :name :aspects :custodian :place])
                                       (items/items-where world #(get-in % [:aspects :for-sale]))))
    (show "quotes made" (mapv #(select-keys (:data %) [:id :item :qty :unit :price :buyer :clerk :supply]) (of-type r :shop/goods-quoted)))
    (show "refusals" (mapv :data (of-type r :shop/goods-refused)))
    (show "bought" (mapv #(select-keys (:data %) [:item :qty :unit :price :buyer :clerk :supply :payee :hand-over :item-id]) (of-type r :shop/bought)))
    (show "pay" (mapv :data (of-type r :money/paid)))
    (show "forfeited" (count (of-type r :action/forfeited)))))

(defn main [mode & [suffix]]
  (let [r (e/start-run :claudeworth-small
                       (merge {:test? true :max-cost 0.20 :max-rounds (+ 3 rounds)
                               :run-id (str "selling-check-" (when (= :mock mode) "mock-")
                                            (or suffix (System/currentTimeMillis)))}
                              (when (= :mock mode) {:llm :mock :offline? true})))]
    (try
      (let [seller (stage! r)]
        (println (format "=== staged, cost $%.4f" (double (w/total-cost (e/world r)))))
        (e/auto! r rounds)
        (println "=== wait-idle:" (e/wait-idle r 3600000) (pr-str @(:status r)))
        (report r seller))
      (println (format "=== run %s round %d cost $%.4f" (:id r) (:round (e/world r)) (double (w/total-cost (e/world r)))))
      (finally (e/stop-run r) (Thread/sleep 3000)))
    (shutdown-agents)
    (System/exit 0)))
