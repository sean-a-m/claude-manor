(ns containers-revise
  "Real-model checks of the revisions after the real checks
  (docs/containers-as-stores-design.md section 8, \"Revisions after the
  real checks\"): the tidy judge's and the steward's two passes, and the
  activity check that sees the room. Each check starts its own
  claudeworth-small run under test-runs/ (:test? true), stages a scene with
  containers-check's helpers, and makes the one or two calls it needs. No
  rounds are played.

    clojure -M:dev -e '(load-file \"dev/containers_check/revise.clj\")' \\
                   -e '(containers-revise/main :roast-kitchen :mock)'

  The second argument is :mock (free) or :real (config/run.edn's model;
  run id containers-revise-<check>[-suffix]). An optional third is a suffix
  for the run id and the seed, so a check can be repeated.
  Checks:
    :tidy-a :tidy-b :steward  containers-check's checks 5(a), 5(b) and 6
    :roast-kitchen  the sirloin in the larder's closed meat safe, Lady
                    Claudeworth in the kitchen begins roasting it on the range
    :roast-larder   the same, she in the larder itself
    :tea :scrub :sauce  ordinary kitchen work naming no particular thing
    :roquefort      setting out a foreign cheese nobody brought (after the revised rule of
                    2026-11-11: should be refused)
    :omelette       a borderline case: a cheese omelette in the kitchen, the
                    eggs and cheese nowhere in it (the larder shelves' stock
                    has a piece of cheese; eggs are lacking there)
  An accepted activity's job is not judged: only the admission is checked."
  (:require [clojure.pprint :refer [pprint]]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.io.store :as store]
            [manor.mechanics.items :as items]))

(load-file "dev/containers_check/checks.clj")
(alias 'cc 'containers-check)

(defn- show [label x] (println (str "=== " label)) (pprint x))

(defn start
  "A claudeworth-small run for check `id`, named containers-revise-`id`."
  [id mode opts]
  (e/start-run :claudeworth-small
               (merge {:test? true :max-cost 0.05
                       :run-id (str "containers-revise-" (when (= :mock mode) "mock-") id
                                    (when (= :mock mode) (str "-" (System/currentTimeMillis))))}
                      (when (= :mock mode) {:llm :mock :offline? true})
                      opts)))

(defn- action [r n] (first (filter #(= n (:name %)) (:actions r))))

(defn print-usage
  "Each recorded call's agent and token usage."
  [r]
  (doseq [c (store/read-llm (:dir r))]
    (show (str "usage " (:agent c)) (:usage c))))

(defn begin!
  "`actor` starts spend-time `args` through the engine's activity check;
  prints the reply and the check's request and answer."
  [r actor args]
  (show "spend-time" args)
  (show "reply" (select-keys (resolve/resolve! r actor (action r :spend-time) args) [:ok :rejected]))
  (show "job begun?" (boolean (seq (items/jobs (e/world r)))))
  (cc/print-calls r ["adjudicator/items/activity-check"] true))

(def roast "roasting the sirloin for tonight's dinner")

(defn check-roast-kitchen [r]
  (cc/meat-in-the-safe! r)
  (begin! r "lady-claudeworth" {:doing roast :on ["kitchen-range"] :hours 1.0}))

(defn check-roast-larder [r]
  (cc/meat-in-the-safe! r)
  (cc/place! r "lady-claudeworth" "larder")
  (begin! r "lady-claudeworth" {:doing roast :hours 1.0}))

(defn- kitchen-work [doing]
  (fn [r]
    (cc/meat-in-the-safe! r)
    (begin! r "lady-claudeworth" {:doing doing :hours 0.5})))

(def checks
  {:tidy-a [cc/check-tidy-a {}]
   :tidy-b [cc/check-tidy-b {}]
   :steward [cc/check-steward {:start "1904-10-18T21:00"}]
   :roast-kitchen [check-roast-kitchen {}]
   :roast-larder [check-roast-larder {}]
   :tea [(kitchen-work "making a pot of tea") {}]
   :scrub [(kitchen-work "scrubbing the kitchen table") {}]
   :sauce [(kitchen-work "making a white sauce for the fish") {}]
   :omelette [(kitchen-work "making a cheese omelette for her luncheon") {}]
   :roquefort [(kitchen-work "setting out the Roquefort for the baron's dessert") {}]})

(defn main
  "Run check `k` (:mock or :real), print its calls' usage and cost, and exit."
  [k mode & [suffix]]
  (let [[f opts] (checks k)
        id (str (name k) (when suffix (str "-" suffix)))
        r (start id mode (merge opts (when suffix {:seed (Math/abs (hash suffix))})))]
    (try
      (f r)
      (print-usage r)
      (println (format "=== run %s cost $%.4f" (:id r) (double (cc/cost r))))
      (finally (e/stop-run r) (Thread/sleep 3000)))
    (shutdown-agents)
    (System/exit 0)))
