(ns containers-check
  "Staged real-model checks of docs/containers-as-stores-design.md after
  phase 3 (its section 8, \"Real checks after phase 3\"). Each check starts
  its own claudeworth-small run under test-runs/ (:test? true), stages a
  scene with engine events and checked deterministic actions, and makes the
  one judged call the scene needs. No rounds are played except in :played.

    clojure -M:dev -e '(load-file \"dev/containers_check/checks.clj\")' \\
                   -e '(containers-check/main :larder-work :mock)'

  The second argument is :mock (free; run id containers-check-mock-...) or
  :real (the model of config/run.edn; run id containers-check-...). An
  optional third is a suffix for the run id, so a check can be repeated;
  a repeat gets its own seed (so its own luck roll).
  Checks: :larder-work :kitchen-work :find :view :tidy-a .. :tidy-e
  :steward :played."
  (:require [clojure.pprint :refer [pprint]]
            [clojure.string :as str]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.judges :as judges]
            [manor.engine.resolve :as resolve]
            [manor.engine.run :as run]
            [manor.engine.work :as work]
            [manor.io.store :as store]
            [manor.mechanics.items :as items]
            [manor.mechanics.items.steward :as steward]
            [manor.mechanics.items.views :as views]
            [manor.prompt :as prompt]
            [manor.recent :as recent]
            [manor.rng :as rng]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; Staging

(defn start
  "A claudeworth-small run for check `id`: real (config/run.edn's model)
  or :mock, capped at `max-cost`."
  [id mode & [opts]]
  (e/start-run :claudeworth-small
               (merge {:test? true :max-cost 0.05
                       :run-id (str "containers-check-" (when (= :mock mode) "mock-") id
                                    (when (= :mock mode) (str "-" (System/currentTimeMillis))))}
                      (when (= :mock mode) {:llm :mock :offline? true})
                      opts)))

(defn add!
  "Add a thing as the GM would; returns its new id."
  [r fields]
  (let [ev (items/added (e/world r) fields :gm)]
    (e/emit! r [ev])
    (get-in ev [:data :item :id])))

(defn- action [r n] (first (filter #(= n (:name %)) (:actions r))))

(defn act!
  "Check and emit a deterministic action of `actor`, as tidy_test's act! does."
  [r actor n args]
  (let [act (action r n)]
    (when-let [reason (a/check act (e/world r) actor args)]
      (throw (ex-info (str n " refused: " reason) {:args args})))
    (e/emit! r (a/effect-events act (e/world r) actor args))))

(defn place! [r id loc] @(e/place! r id loc))

(defn to-round!
  "Move the round counter on to `n` with no turns played. Staging in round
  0 hides what is done from the place's history (find/place-history reads
  only rounds after the start), so a check whose judge should see the
  lines stages them in round 1 or later."
  [r n]
  (e/emit! r [{:type :round/started :data {:round n} :visible-to :gm}]))

(defn clear-marks!
  "Clear every dirty mark, as a skipped tidy does: for staging things that
  were put away and tidied before the scene begins."
  [r place]
  (e/emit! r [{:type :items/tidied :visible-to :system
               :data {:place place :clears (vec (items/dirty (e/world r))) :skipped? true}}]))

(def butchers-meat
  [{:name "Sirloin of beef" :desc "An 8 lb sirloin of beef from Hobbs the butcher, for roasting." :consumable? true :owner "household"}
   {:name "Leg of mutton" :desc "A leg of mutton from Hobbs the butcher." :consumable? true :owner "household"}
   {:name "Pork sausages" :desc "Two pounds of pork sausages from Hobbs, wrapped in paper." :consumable? true :owner "household"}
   {:name "Marrow bones" :desc "Beef marrow bones from Hobbs, for stock." :consumable? true :owner "household"}])

(defn meat-in-the-safe!
  "Fenwick, alone in the larder, puts the butcher's four lots into the
  closed meat safe; then he goes back to the kitchen. The marks are cleared,
  as the next round's tidy would have dealt with them (it keeps meat
  separate). Returns the meat's ids."
  [r]
  (place! r "mr-fenwick" "larder")
  (let [ids (mapv #(add! r (assoc % :custodian "mr-fenwick")) butchers-meat)]
    (doseq [id ids] (act! r "mr-fenwick" :put-in {:item id :container "meat-safe"}))
    (clear-marks! r "larder")
    (place! r "mr-fenwick" "kitchen")
    ids))

;; ---------------------------------------------------------------------------
;; Reading results

(defn cost [r] (w/total-cost (e/world r)))

(defn- of-type [r t] (filter #(= t (:type %)) (e/events r)))

(defn- user-json
  "The JSON of a recorded call's user message."
  [call]
  (some->> (get-in call [:messages 1 :content]) (re-find #"(?s)```json\n(.*)\n```") second))

(defn print-calls
  "Each model call of `agents` in the run: its answer's tool arguments,
  and with `request?` the scene it was sent."
  [r agents & [request?]]
  (doseq [c (store/read-llm (:dir r)) :when (contains? (set agents) (:agent c))]
    (println "--- call:" (:agent c) "finish:" (:finish-reason c))
    (when request? (println (or (user-json c) (get-in c [:messages 1 :content]))))
    (doseq [tc (get-in c [:response :tool_calls])]
      (println "answer" (get-in tc [:function :name]) (get-in tc [:function :arguments])))
    (doseq [rep (:replies c)] (println "engine reply:" (:content rep)))))

(defn- show [label x] (println (str "=== " label)) (pprint x))

(defn- shelves-and-safe [r]
  (show "containers after" (mapv #(select-keys (items/item (e/world r) %) [:id :aspects])
                                 ["larder-shelves" "meat-safe" "kitchen-dresser"])))

;; ---------------------------------------------------------------------------
;; Jobs

(defn begin-and-judge!
  "`actor` starts spend-time `args` through the engine (the activity
  check, then the job), and the job is judged at once as if it had run its
  whole time, with the engine's luck roll. Prints the check's reply or the
  work's result."
  [r actor args]
  (let [res (resolve/resolve! r actor (action r :spend-time) args)]
    (show "spend-time" (select-keys res [:ok :rejected]))
    (when (:ok res)
      (let [world (e/world r)
            job (last (items/jobs world))
            minutes (* 60 (or (:hours args) items/default-work-hours))]
        (work/finish-jobs! r [{:job job :outcome :finished :minutes minutes :stopped-early? false
                               :luck (inc (rng/roll world [:judge (:id job)] 100))}])
        (doseq [ev (of-type r :item/work-done)]
          (show "work done" (select-keys (:data ev) [:doing :summary :changes :gone :absorbed :made :luck])))
        (show (str "what " actor " reads") (recent/narrated-lines (e/world r) (take-last 3 (recent/visible-events (e/events r) actor 3))))))))

(defn check-larder-work
  "Check 1: work in the larder, the meat in the closed safe, the safe not
  named: the shelves named, or with `nothing-named` (any third argument to
  main after the suffix) nothing."
  [r & [nothing-named]]
  (meat-in-the-safe! r)
  (place! r "lady-claudeworth" "larder")
  (begin-and-judge! r "lady-claudeworth"
                    (cond-> {:doing "getting out what is needed and trimming the beef for tonight's dinner" :hours 1.0}
                      (not nothing-named) (assoc :on ["larder-shelves"])))
  (shelves-and-safe r)
  (print-calls r ["judge" "adjudicator/items/activity-check"] true))

(defn check-kitchen-work
  "Check 2: work in the kitchen, the meat still in the larder's safe."
  [r & [doing]]
  (meat-in-the-safe! r)
  (begin-and-judge! r "lady-claudeworth"
                    {:doing (or doing "roasting the sirloin for tonight's dinner")
                     :on ["kitchen-range"] :hours 1.0})
  (shelves-and-safe r)
  (print-calls r ["judge" "adjudicator/items/activity-check"] true))

;; ---------------------------------------------------------------------------
;; find and the view

(defn find!
  "`actor` asks `find` for `what`; prints the reply and the events."
  [r actor what]
  (let [before (count (e/events r))
        res (resolve/run-query! r actor (action r :find) {:what what})]
    (show (str actor " finds " (pr-str what)) (select-keys res [:reply :error]))
    (doseq [ev (subvec (e/events r) before) :when (#{:item/found :item/not-found} (:type ev))]
      (show "event" (:data ev))
      (show "narrated" (recent/narrated-lines (e/world r) [ev])))))

(defn check-find
  "Check 3: find the sirloin from the larder (safe closed) and the kitchen."
  [r]
  (meat-in-the-safe! r)
  (place! r "lady-claudeworth" "larder")
  (find! r "lady-claudeworth" "the sirloin")
  (place! r "lady-claudeworth" "kitchen")
  (find! r "lady-claudeworth" "the sirloin")
  (find! r "lady-claudeworth" "the beef for dinner")
  (shelves-and-safe r)
  (print-calls r ["adjudicator/items/find"]))

(defn check-view
  "Check 4: what someone in the larder sees, with no model call."
  [r]
  (meat-in-the-safe! r)
  (place! r "lady-claudeworth" "larder")
  (let [world (e/world r)]
    (show "here.items" (get-in (prompt/agent-view (:scenario r) world "lady-claudeworth") [:location :here :items]))
    (show "look" (views/look world "lady-claudeworth"))
    (show "open meat-safe" (views/opened world (items/item world "meat-safe")))))

;; ---------------------------------------------------------------------------
;; The tidy judge

(defn tidy!
  "Run the tidy pass and print its answer and result."
  [r containers]
  (show "dirty" (items/dirty (e/world r)))
  (show "before" (mapv #(select-keys (items/item (e/world r) %) [:id :aspects]) containers))
  (work/run-tidy! r)
  (doseq [ev (of-type r :items/tidied) :when (not (get-in ev [:data :skipped?]))]
    (show "tidied" (:data ev)))
  (show "after" (mapv #(select-keys (items/item (e/world r) %) [:id :aspects]) containers))
  (show "still tracked in them" (vec (for [c containers] [c (mapv :name (items/contents (e/world r) c))])))
  (print-calls r ["tidy"]))

(def plain-supplies
  [{:name "Bag of flour" :desc "A 14 lb bag of plain flour from Briggs's." :consumable? true :owner "household"}
   {:name "Eggs" :desc "A dozen brown eggs in a basket lid." :consumable? true :owner "household"}
   {:name "Bag of sugar" :desc "A 2 lb bag of granulated sugar." :consumable? true :owner "household"}
   {:name "Packet of tea" :desc "A quarter-pound packet of black tea." :consumable? true :owner "household"}])

(defn put-away!
  "Fenwick, at `place`, is handed `things` and puts each in `container`."
  [r place things container]
  (place! r "mr-fenwick" place)
  (doseq [id (mapv #(add! r (assoc % :custodian "mr-fenwick")) things)]
    (act! r "mr-fenwick" :put-in {:item id :container container})))

(defn check-tidy-a
  "Check 5a: four plain supplies onto the nearly bare larder shelves."
  [r]
  (put-away! r "larder" plain-supplies "larder-shelves")
  (tidy! r ["larder-shelves" "meat-safe"]))

(def already-on-the-shelves
  (for [[n d] [["Jar of jam" "A pound jar of plum jam."] ["Tin of mustard" "A small tin of dry mustard."]
               ["Bag of rice" "A pound of rice in a blue paper bag."] ["Jar of salt" "A stoneware jar of cooking salt."]
               ["Packet of currants" "Half a pound of currants."] ["Tin of cocoa" "A tin of cocoa powder."]
               ["Bottle of vinegar" "A bottle of malt vinegar."] ["Pot of dripping" "A pot of beef dripping."]
               ["Bag of oatmeal" "A bag of oatmeal for porridge."] ["Packet of cornflour" "A packet of cornflour."]]]
    {:name n :desc d :consumable? true :owner "household"}))

(defn check-tidy-b
  "Check 5b: the same four onto shelves already holding ten separate plain things."
  [r]
  (put-away! r "larder" already-on-the-shelves "larder-shelves")
  (clear-marks! r "larder")
  (put-away! r "larder" plain-supplies "larder-shelves")
  (tidy! r ["larder-shelves" "meat-safe"]))

(defn check-tidy-c
  "Check 5c: candles and soap into a cupboard whose stock already says so."
  [r]
  (let [cupboard (add! r {:name "Housemaid's cupboard" :place "scullery" :owner "household" :fixed? true :container :closed
                          :desc "A deal cupboard by the scullery door."
                          :aspects {:stock "candles, soap and cleaning things"}})]
    (put-away! r "scullery"
               [{:name "Box of candles" :desc "A box of a dozen household candles." :consumable? true :owner "household"}
                {:name "Bar of soap" :desc "A bar of yellow household soap." :consumable? true :owner "household"}]
               cupboard)
    (tidy! r [cupboard "coal-heap"])))

(defn check-tidy-d
  "Check 5d: tonight's joint and a parcel addressed to someone among plain supplies."
  [r]
  (put-away! r "larder"
             [{:name "Leg of lamb" :desc "A leg of lamb from Hobbs, for tonight's dinner." :consumable? true :owner "household"}
              {:name "Parcel for Lady Claudeworth" :desc "A brown-paper parcel of China tea from a London grocer, addressed to Lady Claudeworth."
               :consumable? true :owner "household"}
              {:name "Bag of rice" :desc "A pound of rice in a blue paper bag." :consumable? true :owner "household"}
              {:name "Jar of salt" :desc "A stoneware jar of cooking salt." :consumable? true :owner "household"}
              {:name "Bag of flour" :desc "A 14 lb bag of plain flour from Briggs's." :consumable? true :owner "household"}]
             "larder-shelves")
  (tidy! r ["larder-shelves" "meat-safe"]))

(defn check-tidy-e
  "Check 5e: the candles in a box whose stock says \"a few candles\" are
  taken out, in round 1, so the tidy judge's history shows it."
  [r]
  (to-round! r 1)
  (let [box (add! r {:name "Candle box" :place "kitchen" :owner "household" :fixed? true :container :open
                     :desc "A tin candle box on a nail by the back door."
                     :aspects {:stock "a few candles"}})
        candles (add! r {:name "Candles" :desc "Three tallow candles." :consumable? true :owner "household" :in box})]
    (clear-marks! r "kitchen")
    (act! r "mr-fenwick" :take {:item candles})
    (tidy! r [box "kitchen-dresser"])))

(defn check-view-tidied
  "Check 4, as play would have it: the meat put in the safe, then the real
  tidy pass (one call), then what someone in the larder sees."
  [r]
  (place! r "mr-fenwick" "larder")
  (doseq [id (mapv #(add! r (assoc % :custodian "mr-fenwick")) butchers-meat)]
    (act! r "mr-fenwick" :put-in {:item id :container "meat-safe"}))
  (tidy! r ["larder-shelves" "meat-safe"])
  (place! r "lady-claudeworth" "larder")
  (show "here.items" (get-in (prompt/agent-view (:scenario r) (e/world r) "lady-claudeworth") [:location :here :items])))

;; ---------------------------------------------------------------------------
;; The steward

(defn check-steward
  "Check 6: the steward at night on a place whose containers hold old
  things. The run starts at 21:00; things are added in round 0, the round
  counter is moved on to 02:00 (no turns are played), a recent thing is
  added then, and the steward is asked about the larder alone, with its
  candidates as the engine computes them."
  [r]
  (let [config (get-in r [:scenario :items :steward])]
    (add! r {:name "Bag of flour" :desc "A 14 lb bag of plain flour from Briggs's." :consumable? true :owner "household" :in "larder-shelves"})
    (add! r {:name "Packet of tea" :desc "A quarter-pound packet of black tea." :consumable? true :owner "household" :in "larder-shelves"})
    (add! r {:name "Bottle of 1804 port" :desc "A cobwebbed bottle of 1804 port, the last of the old lord's cellar." :consumable? true :owner "household" :in "larder-shelves"})
    (add! r {:name "Candle stub" :desc "A stub of tallow candle, burnt down to an inch." :consumable? true :owner "household" :place "larder"})
    (clear-marks! r "larder")
    (e/emit! r [{:type :round/started :data {:round 11} :visible-to :gm}])
    (add! r {:name "Bag of sugar" :desc "A 2 lb bag of granulated sugar, bought today." :consumable? true :owner "household" :in "larder-shelves"})
    (clear-marks! r "larder")
    (show "time" (prompt/agent-view (:scenario r) (e/world r) "mr-fenwick"))
    (show "steward day" (steward/steward-day (e/world r) config))
    (let [world (e/world r)
          candidates (get (steward/steward-candidates world config) "larder" [])]
      (show "candidates" (mapv :name candidates))
      (show "before" (mapv #(select-keys (items/item world %) [:id :aspects]) ["larder-shelves" "meat-safe"]))
      (let [{:keys [verdict failure]} (judges/ask-steward r world "larder" candidates [] [])]
        (when failure (show "failure" failure))
        (e/emit! r [(steward/stewarded (e/world r) "larder" verdict)])
        (show "stewarded" (:data (last (of-type r :items/stewarded))))
        (show "after" (mapv #(select-keys (items/item (e/world r) %) [:id :aspects]) ["larder-shelves" "meat-safe"]))
        (show "still tracked" (mapv :name (items/within (e/world r) "larder-shelves")))
        (show "loose" (mapv :name (items/items-at (e/world r) "larder")))
        (print-calls r ["steward"] true)))))

;; ---------------------------------------------------------------------------
;; A short played check

(defn check-played
  "Check 7: Fenwick in the kitchen holding the butcher's purchases, flour
  and eggs; at most 3 rounds."
  [r]
  (doseq [f (concat butchers-meat (take 2 plain-supplies))]
    (add! r (assoc f :custodian "mr-fenwick")))
  (clear-marks! r "kitchen")
  (e/auto! r 3)
  (e/wait-idle r 1800000)
  (show "tidied" (mapv :data (of-type r :items/tidied)))
  (show "work done" (mapv #(select-keys (:data %) [:actor :doing :summary]) (of-type r :item/work-done)))
  (shelves-and-safe r)
  (show "where the meat is" (vec (for [it (items/all (e/world r)) :when (:consumable? it)]
                                   [(:name it) (select-keys it [:in :custodian :place])]))))

;; ---------------------------------------------------------------------------

(def checks
  {:larder-work check-larder-work :kitchen-work check-kitchen-work :find check-find :view check-view :view-tidied check-view-tidied
   :tidy-a check-tidy-a :tidy-b check-tidy-b :tidy-c check-tidy-c :tidy-d check-tidy-d :tidy-e check-tidy-e
   :steward check-steward :played check-played})

(def run-opts
  {:steward {:start "1904-10-18T21:00"}
   :played {:max-cost 0.12 :max-rounds 3}})

(defn main
  "Run check `k` (:mock or :real), print its cost, and exit."
  [k mode & [suffix & args]]
  (let [id (str (name k) (when suffix (str "-" suffix)))
        r (start id mode (merge (run-opts k) (when suffix {:seed (Math/abs (hash suffix))})))]
    (try
      (apply (checks k) r args)
      (println (format "=== run %s cost $%.4f" (:id r) (double (cost r))))
      (finally (e/stop-run r) (Thread/sleep 3000)))
    (shutdown-agents)
    (System/exit 0)))
