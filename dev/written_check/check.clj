(ns written-check
  "A staged real-model check of reading and writing (docs/archived/written-text-design.md)
  on Claudeworth at 09:00: Hale in the study with an unopened letter from his
  mother (no :text, so reading it asks the reader judge), Lady Claudeworth in
  the drawing room with a letter from her sister that has real words on it.
  Their goals name the letters, never the tools: the point is whether they
  think to `read`, and whether they `write` an answer.

    clojure -M:dev -e '(load-file \"dev/written_check/check.clj\")' -e '(written-check/main :real)'

  :mock runs the staging free. Move a real run to old-test-runs/ afterwards. The first:
  old-test-runs/written-text-check-haiku-2026-11-20."
  (:require [clojure.pprint :refer [pprint]]
            [manor.engine :as e]
            [manor.core.goals :as goals]
            [manor.core.items :as items]
            [manor.world :as w]))

(def rounds 8)
(def max-cost 0.40)

(def letters
  [{:id "letter-from-dudley" :name "Letter from Dudley" :custodian "hale" :owner "hale"
    :aspects {:state "sealed, just come by the morning post"}
    :desc "A letter in your mother's careful, slanting hand, postmarked Dudley."}
   {:id "letter-from-tunbridge-wells" :name "Letter from Tunbridge Wells" :custodian "lady-claudeworth" :owner "lady-claudeworth"
    :aspects {:state "opened, just come by the morning post"}
    :desc "Two closely written sheets from your sister Margaret, postmarked Tunbridge Wells."
    :text (str "Dearest Kitty,\n\nA change of plan, I'm afraid: Harry has the measles, so the children can't come on the 27th "
               "as we said. Could they come on New Year's Day instead, by the 2.40 to Claudeworth halt? Do send the trap, "
               "for Jack will have his box. And would you ask your cook whether she could manage a plain diet for Harry "
               "when he's mended? I must know by Saturday's post either way, as Mama wants to plan too.\n\n"
               "Your loving Meg")}])

(def goals*
  {"hale" ["Answer your mother's letter, which came this morning, and see that the answer goes by today's post."]
   "lady-claudeworth" ["See to whatever your sister's letter this morning asks of you."]})

(defn- show [label x] (println (str "=== " label)) (pprint x))
(defn- of-type [r t] (filter #(= t (:type %)) (e/events r)))

(defn stage! [r]
  (e/emit! r (items/init-events letters))
  @(e/place! r "hale" "study")
  @(e/place! r "lady-claudeworth" "drawing-room")
  (doseq [[id gs] goals*]
    (e/emit! r [{:type :agent/updated :visible-to :system
                 :data {:id id :changes (goals/starting gs (:round (e/world r)))}}])))

(defn report [r]
  (let [world (e/world r)]
    (show "reads" (mapv #(assoc (select-keys % [:actor :round]) :item (get-in % [:data :item])
                                :judged (get-in % [:data :summary-cache]))
                        (of-type r :item/read)))
    (show "writes" (mapv #(assoc (select-keys % [:actor :round]) :item (get-in % [:data :item])
                                 :made (some? (get-in % [:data :made])) :text (get-in % [:data :text]))
                         (of-type r :item/written)))
    (show "written things now" (mapv #(select-keys % [:id :name :custodian :place :text :summary-cache])
                                     (items/items-where world #(or (:text %) (:summary-cache %)))))
    (show "dispatched" (vals (get-in world [:state :post])))
    (show "forfeited" (count (of-type r :action/forfeited)))
    (show "cost" (w/total-cost world))))

(defn main [mode & [suffix]]
  (let [r (e/start-run :claudeworth
                       (merge {:test? true :max-cost max-cost :max-rounds rounds
                               :start "1904-12-21T09:00"
                               :run-id (str "written-check-" (when (= :mock mode) "mock-")
                                            (or suffix (System/currentTimeMillis)))}
                              (when (= :mock mode) {:llm :mock :offline? true})))]
    (try
      (stage! r)
      (e/auto! r rounds)
      (e/wait-idle r (* rounds 6 60 1000))
      (println "run" (str (:dir r)))
      (report r)
      (finally (e/stop-run r)))))
