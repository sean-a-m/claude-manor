(ns portion-check
  "A staged real-model check of the find redesign and the quantity split, on
  claudeworth-medium (where the goose went missing in
  goals-experiments/runs/claudeworth-medium-20261117-222815).

  Two scenes, both staged with goals, then `rounds` rounds played:
  - At the poulterer's: Hobbs is asked by Mrs Thorne to get a goose set by
    for the Manor; Mrs Garland is told to truss one and set it by. Checks the
    scene judge now makes a goose from the shop's store-profile, and that
    find and take work at a shop.
  - In the pantry: Lord Claudeworth holds a lot of three geese (bought, as
    in that run) and is to give one to Alf for Mrs Garland's shop and two to
    Mrs Thorne. Checks give with an amount.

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
  {"hobbs" ["Mrs Thorne asked you to get the Manor a good goose for Christmas from Mrs Garland. You are at the poulterer's shop now: ask Mrs Garland and see it done: she is to set one by for the Manor's cook to collect and pay for."]
   "mrs-garland" ["Truss and set by a good goose for the Manor's cook as soon as anyone asks for one, and sell to whoever comes to buy."]
   "lord-claudeworth" ["You are carrying three fat geese you bought this morning. Give one to Alf, to carry down to Mrs Garland's shop as a present for her, and give the other two to Mrs Thorne for the Manor's table."]
   "alf" ["Take the goose his lordship gives you down to Mrs Garland's shop and hand it to her."]
   "mrs-thorne" ["Have two geese hung in the pantry for the Manor's Christmas table."]})

(defn- show [label x] (println (str "=== " label)) (pprint x))
(defn- of-type [r t] (filter #(= t (:type %)) (e/events r)))

(defn stage!
  "Places, the lot of geese in his lordship's hands, the goals."
  [r]
  @(e/place! r "hobbs" "poulterers-shop")
  @(e/place! r "lord-claudeworth" "pantry")
  @(e/place! r "mrs-thorne" "pantry")
  @(e/place! r "alf" "pantry")
  (e/emit! r [(items/added (e/world r)
                           {:name "Fat goose, plucked and trussed"
                            :desc "Plump table geese, plucked clean and trussed with string."
                            :owner "household" :consumable? true :custodian "lord-claudeworth"
                            :aspects {:amount "3 × 1 goose" :state "Fresh, plucked and trussed"}}
                           #{"lord-claudeworth" "mrs-thorne" "alf"} :amount "3 × 1 goose")])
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
