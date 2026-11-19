(ns portion-check
  "A staged real-model check of the find redesign and the quantity split, on
  claudeworth-medium (where the goose went missing in
  goals-experiments/runs/claudeworth-medium-20261117-222815).

  The shop scene: Mrs Thorne starts at the poulterer's to buy a goose, and
  Mrs Garland is to truss a bird for a customer who asks. Checks that the
  shop's goods (its store-profile) are there for its keeper's work and for
  sale, and find and take at a shop if used. (An earlier version also staged
  three geese for Lord Claudeworth to share out with `amount`; checked in
  old-test-runs/portion-check-haiku-2026-11-18 and -2-.)

    clojure -J-Dmanor.run-config=/tmp/portion-check/run.edn -M:dev \\
            -e '(load-file \"dev/portion_check/check.clj\")' \\
            -e '(portion-check/main :real)'

  :mock runs the staging free (the mock policy then just passes)."
  (:require [clojure.pprint :refer [pprint]]
            [manor.engine :as e]
            [manor.mechanics.goals :as goals]
            [manor.mechanics.items :as items]
            [manor.world :as w]))

(def rounds 6)
(def max-cost 0.40)

(def goals*
  {"mrs-thorne" ["You are at Mrs Garland's shop to get the Manor a good goose for Christmas: ask her for one, buy it, and take it back to the pantry."]
   "mrs-garland" ["Sell to whoever comes to buy, and truss and dress a bird for a customer who asks for one."]})

(defn- show [label x] (println (str "=== " label)) (pprint x))
(defn- of-type [r t] (filter #(= t (:type %)) (e/events r)))

(defn stage!
  "Mrs Thorne at the poulterer's (she has no routine to move her), and the
  goals."
  [r]
  @(e/place! r "mrs-thorne" "poulterers-shop")
  (doseq [[id gs] goals*]
    (e/emit! r [{:type :agent/updated :visible-to :system
                 :data {:id id :changes (goals/starting gs (:round (e/world r)))}}])))

(defn report [r]
  (let [world (e/world r)]
    (show "geese and other things now"
          (mapv #(select-keys % [:id :name :aspects :custodian :place :in])
                (items/items-where world #(re-find #"(?i)goose|geese" (:name %)))))
    (show "splits" (mapv :data (of-type r :item/split)))
    (show "draws" (mapv :data (of-type r :item/drawn)))
    (show "found / not found" (mapv #(select-keys (:data %) [:what :place :likelihood :roll :outcome :spot])
                                    (concat (of-type r :item/found) (of-type r :item/not-found))))
    (show "quotes" (mapv #(select-keys (:data %) [:id :item :qty :unit :buyer :clerk]) (of-type r :shop/goods-quoted)))
    (show "bought" (mapv #(select-keys (:data %) [:item :qty :unit :buyer :clerk :hand-over]) (of-type r :shop/bought)))
    (show "forfeited" (count (of-type r :action/forfeited)))))

(defn main [mode & [suffix]]
  (let [r (e/start-run :claudeworth-medium
                       (merge {:test? true :max-cost max-cost :max-rounds rounds
                               :run-id (str "portion-check-" (when (= :mock mode) "mock-")
                                            (or suffix (System/currentTimeMillis)))}
                              (when (= :mock mode) {:llm :mock :offline? true})))]
    (try
      (stage! r)
      (e/auto! r rounds)
      (println "=== wait-idle:" (e/wait-idle r 3600000) (pr-str @(:status r)))
      (report r)
      (println (format "=== run %s round %d cost $%.4f" (:id r) (:round (e/world r)) (double (w/total-cost (e/world r)))))
      (finally (e/stop-run r) (Thread/sleep 3000)))
    (shutdown-agents)
    (System/exit 0)))
