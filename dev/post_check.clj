(ns post-check
  "A contrived real-model check of the post (manor.features.post): Claudeworth
  starting at 09:00 with Hale at the open post office, Mrs Bell at her counter,
  a sealed letter to Dudley in his hands and a goal to post it. The hand-over
  and `dispatch` happen in the first round or two. Costs money (about $0.03 a
  round); always capped.

    clojure -M -i dev/post_check.clj -e \"(post-check/check! {:rounds 3})\"

  The run goes under test-runs/; move it to old-test-runs/ afterwards
  (AGENTS.md). The first such run is old-test-runs/post-dispatch-contrived-hale-letter."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [manor.engine :as e]
            [manor.core.worldfile :as worldfile]
            [manor.features.post :as post]))

(def letter
  {:id "letter-to-dudley" :name "Letter to Mother in Dudley" :custodian "Hale" :owner "Hale"
   :aspects {:state "sealed, addressed, unstamped"}
   :desc "A folded, sealed letter in Hale's tight hand, addressed to Mrs Hale, 14 Wolverhampton Street, Dudley; his fortnightly news of the estate."})

(defn world
  "The bundled Claudeworth world, changed for the check."
  []
  (-> (edn/read-string (slurp (io/resource "worlds/claudeworth.edn")))
      (assoc-in [:meta :start] "1904-12-21T09:00")
      (update :agents (fn [as] (mapv #(cond-> %
                                        (= "Hale" (:name %))
                                        (assoc :location "post-office"
                                               :goals ["Post my fortnightly letter to my mother in Dudley at the post office this morning, before the coach."]))
                                     as)))
      (update :items conj letter)))

(defn check!
  "Write the world to a temp file, run `rounds` real rounds (cost-capped), and
  print what became of the letter."
  [{:keys [rounds max-cost] :or {rounds 3 max-cost 0.20}}]
  (let [f (doto (java.io.File/createTempFile "post-check" ".edn") (spit (worldfile/->edn-string (world))))
        run (e/start-run :claudeworth {:test? true :max-cost max-cost :max-rounds rounds :gm :off
                                       :world-file (str f) :run-id (str "post-check-" (System/currentTimeMillis))})]
    (try
      (e/auto! run rounds)
      (e/wait-idle run (* rounds 5 60 1000))
      (println "run" (str (:dir run)))
      (println "post records" (post/records (e/world run)))
      (println "letter still on the map?" (some? (get-in (e/world run) [:items "letter-to-dudley"])))
      (finally (e/stop-run run)))))
