(ns containers-fetch
  "Real-model checks of what characters do when work can't draw on another
  room (docs/containers-as-stores-design.md section 8, \"Real checks:
  fetching from another room, and emptying stock\"). Each check starts its
  own claudeworth-small run under test-runs/ (:test? true), stages a scene
  with engine events and checked actions (containers-check's helpers), and
  then, where it says so, plays a few rounds.

    clojure -M:dev -e '(load-file \"dev/containers_check/fetch.clj\")' \\
                   -e '(containers-fetch/main :fetch-a :mock)'

  The second argument is :mock (free) or :real (config/run.edn's model;
  run id containers-fetch-<check>[-suffix] or containers-remove-...). An
  optional third is a suffix for the run id and the seed, so a check can be
  repeated.
  Checks:
    :fetch-a   she sees Fenwick put the butcher's meat in the meat safe,
               then roasts the sirloin in the kitchen; up to 4 rounds played
    :fetch-b   as :fetch-a, but she doesn't see it: Fenwick tells her
    :empty     Fenwick spends an hour emptying the kitchen dresser onto the
               table, judged at once; no rounds played
    :remove    the baron tells Fenwick to have the dresser taken out for
               good; up to 3 rounds played"
  (:require [clojure.pprint :refer [pprint]]
            [clojure.string :as str]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.io.store :as store]
            [manor.mechanics.items :as items]
            [manor.world :as w]))

(load-file "dev/containers_check/checks.clj")
(alias 'cc 'containers-check)

(defn- show [label x] (println (str "=== " label)) (pprint x))

(defn start
  "A claudeworth-small run for check `id`, named `prefix`-`id`."
  [prefix id mode opts]
  (e/start-run :claudeworth-small
               (merge {:test? true
                       :run-id (str prefix (when (= :mock mode) "mock-") id
                                    (when (= :mock mode) (str "-" (System/currentTimeMillis))))}
                      (when (= :mock mode) {:llm :mock :offline? true})
                      opts)))

(defn- action [r n] (first (filter #(= n (:name %)) (:actions r))))

(defn- saw?
  "Did `who` see the last event of `type`?"
  [r type who]
  (some-> (last (filter #(= type (:type %)) (e/events r))) (w/visible-to? who)))

;; ---------------------------------------------------------------------------
;; Reading a played run

(defn- where [r id]
  (select-keys (items/item (e/world r) id) [:in :custodian :place :aspects]))

(defn- meat-where [r ids]
  (show "where the meat is" (vec (for [id ids] [id (where r id)]))))

(defn print-turns
  "Every call of `agents`: its round, the character's private thoughts, the
  tools called and the engine's replies."
  [r agents]
  (doseq [c (store/read-llm (:dir r)) :when (contains? (set agents) (:agent c))]
    (println "--- round" (:round c) (:agent c))
    (when-let [t (:thoughts c)] (println "thoughts:" (str/replace (str t) #"\s+" " ")))
    (doseq [tc (get-in c [:response :tool_calls])]
      (println "call" (get-in tc [:function :name]) (get-in tc [:function :arguments])))
    (doseq [rep (:replies c)] (println "reply:" (:content rep)))))

(defn print-results
  "The judged work, inner changes and the round each came in."
  [r]
  (doseq [ev (e/events r)]
    (case (:type ev)
      :item/work-done (show (str "work done, round " (:round ev))
                            (select-keys (:data ev) [:actor :doing :summary :changes :made :gone :luck]))
      :person/inner-changed (show (str "inner, round " (:round ev)) (:data ev))
      :item/judge-failed (show "judge failed" (:data ev))
      nil)))

;; ---------------------------------------------------------------------------
;; Question 1: fetching what isn't to hand

(def cook "lady-claudeworth")

(defn- meat!
  "The butcher's four lots, carried by Fenwick (only the GM sees them
  handed over). Returns their ids, the sirloin first."
  [r]
  (mapv #(cc/add! r (assoc % :custodian "mr-fenwick")) cc/butchers-meat))

(defn- put-in-safe! [r ids]
  (doseq [id ids] (cc/act! r "mr-fenwick" :put-in {:item id :container "meat-safe"})))

(defn- roast!
  "The cook, in the kitchen with the meat in the larder's safe, begins half
  an hour roasting the sirloin on the range: through the engine's activity
  check, as a turn would. The job is judged by the next round's start."
  [r]
  (let [res (resolve/resolve! r cook (action r :spend-time)
                              {:doing "roasting the sirloin for tonight's dinner" :on ["kitchen-range"] :hours 0.5})]
    (show "spend-time" (select-keys res [:ok :rejected]))))

(defn- sirloin-worked?
  "Has a judged job changed the sirloin `id` or used it up?"
  [r id]
  (some #(and (= :item/work-done (:type %))
              (or (some (fn [c] (= id (:item c))) (get-in % [:data :changes]))
                  (some (fn [g] (= id (:item g))) (get-in % [:data :gone]))))
        (e/events r)))

(defn- fetch-play!
  "The cook begins the roast; then up to 4 rounds are played, stopping
  early once a judged job has changed the sirloin or used it up, or at the
  run's cost cap."
  [r ids]
  (show "cook saw the last put-in?" (saw? r :item/put-in cook))
  (show "cook heard the last say?" (saw? r :agent/said cook))
  (roast! r)
  (loop [i 0]
    (when (< i 4)
      (e/step! r)
      (e/wait-idle r 1800000)
      (let [w (e/world r)]
        (println (format "--- played round %d, cost so far $%.4f" (:round w) (double (cc/cost r))))
        (when-not (or (sirloin-worked? r (first ids))
                      (>= (cc/cost r) (get-in r [:opts :max-cost]))
                      (:pause-reasons (e/status r)))
          (recur (inc i))))))
  (print-results r)
  (meat-where r ids)
  (show "meat safe" (where r "meat-safe"))
  (print-turns r [cook "mr-fenwick"]))

(defn check-fetch-a
  "Variant A, she knows: Fenwick and the cook walk to the larder, he puts
  the four lots in the meat safe while she watches, they walk back to the
  kitchen, and she starts roasting the sirloin there."
  [r]
  (cc/to-round! r 1)
  (let [ids (meat! r)]
    (cc/act! r "mr-fenwick" :walk {:to "larder"})
    (cc/act! r cook :walk {:to "larder"})
    (put-in-safe! r ids)
    (cc/act! r "mr-fenwick" :walk {:to "kitchen"})
    (cc/act! r cook :walk {:to "kitchen"})
    (fetch-play! r ids)))

(defn check-fetch-b
  "Variant B, she was told: Fenwick alone puts the meat in the safe, walks
  back and tells her where it is; then she starts roasting the sirloin."
  [r]
  (cc/to-round! r 1)
  (let [ids (meat! r)]
    (cc/act! r "mr-fenwick" :walk {:to "larder"})
    (put-in-safe! r ids)
    (cc/act! r "mr-fenwick" :walk {:to "kitchen"})
    (cc/act! r "mr-fenwick" :say
             {:text (str "Your ladyship, Hobbs's meat has come: the sirloin, a leg of mutton, the sausages and "
                         "some marrow bones. I've put it all in the meat safe in the larder to keep cool.")})
    (fetch-play! r ids)))

;; ---------------------------------------------------------------------------
;; Question 2: emptying a container's stock

(defn- remove-reason
  "What plan-work's own check says to `actor` about removing `target`
  (no model call: the check runs before the works judge)."
  [r actor target]
  (a/check (action r :plan-work) (e/world r) actor {:kind "remove" :target target :request "take the old dresser away for good"}))

(defn check-empty
  "Q2a: Fenwick spends an hour emptying the kitchen dresser onto the table,
  judged at once; the remove check before and after."
  [r]
  (cc/to-round! r 1)
  (show "remove refused before?" (remove-reason r "mr-fenwick" "kitchen-dresser"))
  (show "dresser before" (where r "kitchen-dresser"))
  (cc/begin-and-judge! r "mr-fenwick"
                       {:doing "emptying the old kitchen dresser: taking out the plates, pans and cutlery and putting them on the table"
                        :on ["kitchen-dresser" "kitchen-table"] :hours 1.0})
  (show "dresser after" (where r "kitchen-dresser"))
  (show "things in the kitchen now" (mapv #(select-keys % [:id :name :place :in :custodian :aspects])
                                          (filter #(= "kitchen" (items/current-place (e/world r) %)) (items/all (e/world r)))))
  (show "remove refused after?" (remove-reason r "mr-fenwick" "kitchen-dresser"))
  (cc/print-calls r ["judge" "adjudicator/items/activity-check"] true))

(defn check-remove
  "Q2b: the baron walks to the kitchen and tells Fenwick to have the old
  dresser taken out for good; up to 3 rounds played."
  [r]
  (cc/to-round! r 1)
  (cc/act! r "lord-claudeworth" :walk {:to "entrance-passage"})
  (cc/act! r "lord-claudeworth" :walk {:to "kitchen"})
  (cc/act! r "lord-claudeworth" :say
           {:text (str "Fenwick, that old dresser of the tenants' is an eyesore and half rotten. Have it taken out of "
                       "the kitchen for good, today; her ladyship means to have a proper one made.")})
  (show "Fenwick heard?" (saw? r :agent/said "mr-fenwick"))
  (e/auto! r 3)
  (e/wait-idle r 1800000)
  (print-results r)
  (show "dresser after" (where r "kitchen-dresser"))
  (show "works" (:work-orders (e/world r)))
  (print-turns r ["mr-fenwick" "lord-claudeworth"]))

;; ---------------------------------------------------------------------------

(def checks
  {:fetch-a [check-fetch-a "containers-fetch-" {:start "1904-10-18T16:00" :max-cost 0.15}]
   :fetch-b [check-fetch-b "containers-fetch-" {:start "1904-10-18T16:00" :max-cost 0.12}]
   :empty [check-empty "containers-remove-" {:start "1904-10-18T10:00" :max-cost 0.03}]
   :remove [check-remove "containers-remove-" {:start "1904-10-18T10:00" :max-cost 0.12 :max-rounds 4}]})

(defn main
  "Run check `k` (:mock or :real), print its cost, and exit."
  [k mode & [suffix]]
  (let [[f prefix opts] (checks k)
        id (str (name k) (when suffix (str "-" suffix)))
        r (start prefix id mode (merge opts (when suffix {:seed (Math/abs (hash suffix))})))]
    (try
      (f r)
      (println (format "=== run %s cost $%.4f" (:id r) (double (cc/cost r))))
      (finally (e/stop-run r) (Thread/sleep 3000)))
    (shutdown-agents)
    (System/exit 0)))
