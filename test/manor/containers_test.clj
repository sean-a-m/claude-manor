(ns manor.containers-test
  "Containers (manor.mechanics.items): items that hold items, in a variant of the
  hamlet world with an open shelf and a closed cupboard in the hall. World
  files, accessors, views, open, take, put-in, privacy, work and the judge,
  a mock run, replay and the exported map."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.test-support :as support]
            [manor.engine.work :as work]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.io.worldfile :as wf]
            [manor.mechanics.items :as items]
            [manor.mechanics.items.judge :as item-judge]
            [manor.mechanics.items.views :as item-views]
            [manor.mechanics.items.work :as item-work]
            [manor.narrate :as n]
            [manor.prompt :as prompt]
            [manor.scenarios.hamlet :as hamlet]
            [manor.world :as w]))

;; All runs here use {:test? true}, so they live under test-runs/.
(use-fixtures :once support/with-runs)

(def containers
  "In the hall: an open shelf with a cup and an open tray (holding a spoon),
  and a closed cupboard with a candle, a fixed hook and a closed box (holding
  a key)."
  [{:id "shelf" :name "Shelf" :place "hall" :fixed? true :container :open :aspects {:cleanliness "dusty"} :desc "A plank shelf on brackets."}
   {:id "cup" :name "Cup" :in "shelf" :aspects {:state "chipped"} :desc "A tin cup."}
   {:id "tray" :name "Tray" :in "shelf" :container :open :aspects {:state "sticky"} :desc "A japanned tray."}
   {:id "spoon" :name "Spoon" :in "tray" :aspects {:state "bent"} :desc "A pewter spoon."}
   {:id "cupboard" :name "Cupboard" :place "hall" :fixed? true :container :closed :aspects {:state "shut tight"} :desc "A tall painted cupboard."}
   {:id "candle" :name "Candle" :in "cupboard" :aspects {:state "half burnt"} :desc "A tallow candle."}
   {:id "hook" :name "Hook" :in "cupboard" :fixed? true :aspects {:state "firm"} :desc "A brass hook inside the door."}
   {:id "box" :name "Box" :in "cupboard" :container :closed :aspects {:state "dented"} :desc "A small tin box."}
   {:id "key" :name "Key" :in "box" :aspects {:state "rusty"} :desc "An iron key."}])

(def world-file
  (update (wf/read-file "test/fixtures/hamlet.edn") :items into containers))

(defn- file-of
  "`wf` written under test-runs/, as a path."
  [wf]
  (let [file-name (str (gensym "containers-") ".edn")]
    (store/write-text! store/test-runs-root file-name (wf/->edn-string wf))
    (str (io/file store/test-runs-root file-name))))

(defn- start [& [opts]]
  (e/start-run :hamlet (merge {:llm :mock :test? true :run-id (str (gensym "containers-"))
                               :world-file (file-of world-file)}
                              opts)))

(defn- rounds! [run n]
  (e/auto! run n)
  (is (= :idle (e/wait-idle run 60000)))
  run)

(defn- action [run n] (first (filter #(= n (:name %)) (:actions run))))

(defn- perform
  "Check and apply an action purely. Returns [world events] or a rejection reason."
  [run world actor n args]
  (let [act (action run n)]
    (or (a/check act world actor args)
        (let [evs (a/effect-events act world actor args)]
          [(reduce w/apply-event world evs) evs]))))

(defn- at [world actor location]
  (w/apply-event world {:type :agent/placed :data {:id actor :to location}}))

(defn- ids [items] (mapv :id items))

(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))

(def hall-list
  "What Ada can see in the hall: never the cupboard's contents."
  "items here: cup (Cup), cupboard (Cupboard), clock (Grandfather clock), shelf (Shelf), spoon (Spoon), tray (Tray), umbrella (Umbrella)")

;; ---------------------------------------------------------------------------
;; World files

(deftest world-file-checks
  (let [problems-of #(str/join "\n" (wf/problems %))
        change (fn [id f] (update world-file :items (fn [its] (mapv #(if (= id (:id %)) (f %) %) its))))]
    (is (empty? (wf/problems world-file)))
    (doseq [[wf expected]
            [[(change "cup" #(assoc % :place "hall")) "item \"cup\": give exactly one of :place, :holder and :in"]
             [(change "cup" #(assoc % :in "attic")) "item \"cup\": unknown container \"attic\""]
             [(change "cup" #(assoc % :in "umbrella")) "item \"cup\": \"umbrella\" is not a container"]
             [(change "cup" #(assoc % :container :ajar)) "item \"cup\": {:container"]
             [(change "shelf" #(-> % (dissoc :place) (assoc :in "tray"))) "item \"shelf\": its containers go round in a loop"]
             [(change "box" #(assoc % :in "box")) "item \"box\": its containers go round in a loop"]]]
      (is (str/includes? (problems-of wf) expected) expected))
    (testing "contents may come before their container"
      (is (empty? (wf/problems (update world-file :items #(vec (reverse %)))))))))

(deftest new-items-in-containers
  (let [run (start)
        world (e/world run)
        e (items/added world {:name "Candle" :desc "Another candle." :aspects {:state "new"} :in "cupboard"} :gm)]
    (is (= "candle-2" (get-in e [:data :item :id])))
    (is (= "Item added to the cupboard: Candle." (n/describe e (n/names world))))
    (is (thrown-with-msg? clojure.lang.ExceptionInfo #"\"umbrella\" is not a container"
                          (items/added world {:name "Candle" :desc "x" :aspects {:state "new"} :in "umbrella"} :gm)))
    (e/stop-run run)))

;; ---------------------------------------------------------------------------
;; Accessors, views and look

(deftest accessors
  (let [run (start)
        world (e/world run)]
    (is (= ["cup" "tray"] (ids (items/contents world "shelf"))))
    (is (= ["box" "key" "candle" "hook"] (ids (items/within world "cupboard"))) "contents follow their container")
    (is (= "cupboard" (:id (items/outermost world (items/item world "key")))))
    (is (= "hall" (items/place-of world (items/item world "key"))))
    (is (= ["clock" "cupboard" "shelf" "umbrella"] (sort (ids (items/items-at world "hall")))) "items-at is what lies there")
    (is (= ["cupboard" "clock" "shelf" "cup" "tray" "spoon" "umbrella"] (ids (items/visible-at world "hall"))))
    (testing "a carried container's contents go with its holder"
      (let [[moved] (perform run (at (assoc world :round 1) "ben" "hall") "ben" :take {:item "box"})]
        (is (= "ben" (:holder (items/outermost moved (items/item moved "key")))))
        (is (nil? (items/place-of moved (items/item moved "key"))))))
    (e/stop-run run)))

(deftest views-and-look
  (let [run (start)
        world (assoc (e/world run) :round 1)]          ; Ada and Ben in the hall
    (testing "the view: open containers with their contents nested, closed ones marked with how many things they hold"
      (is (= [{:id "cupboard" :name "Cupboard" :fixed true :closed true :holds 3}
              {:id "clock" :name "Grandfather clock" :fixed true}
              {:id "shelf" :name "Shelf" :fixed true
               :contents [{:id "cup" :name "Cup"}
                          {:id "tray" :name "Tray" :contents [{:id "spoon" :name "Spoon"}]}]}
              {:id "umbrella" :name "Umbrella"}]
             (get-in (prompt/agent-view (:scenario run) world "ada") [:location :here :items]))))
    (testing "an empty open container shows empty contents"
      (let [[taken] (perform run world "ada" :take {:item "cup"})
            [emptied] (perform run taken "ada" :take {:item "tray"})]
        (is (= {:id "shelf" :name "Shelf" :fixed true :contents []}
               (nth (get-in (prompt/agent-view (:scenario run) emptied "ada") [:location :here :items]) 2)))))
    (testing "look: the same, in detail"
      (let [seen (:items (item-views/look world "ada"))]
        (is (= {:id "cupboard" :name "Cupboard" :desc "A tall painted cupboard." :aspects {:state "shut tight"}
                :fixed? true :closed true :holds 3}
               (first seen)))
        (is (= {:id "tray" :name "Tray" :desc "A japanned tray." :aspects {:state "sticky"}
                :contents [{:id "spoon" :name "Spoon" :desc "A pewter spoon." :aspects {:state "bent"}}]}
               (get-in (nth seen 2) [:contents 1])))))
    (testing "an empty closed container holds 0"
      (let [emptied (reduce (fn [w id] (first (perform run w "ben" :take {:item id}))) world ["candle" "box"])]
        (is (= {:id "cupboard" :name "Cupboard" :fixed true :closed true :holds 1}
               (first (get-in (prompt/agent-view (:scenario run) emptied "ada") [:location :here :items]))) "the fixed hook stays")
        (is (= 0 (:holds (first (:items (item-views/look (assoc-in emptied [:items "hook" :in] "shelf") "ada"))))))))
    (testing "a container's stock and lacking show beside holds; its other aspects only in look"
      (let [stocked (assoc-in world [:items "cupboard" :aspects] {:state "shut tight" :stock "old candles" :lacking "matches"})]
        (is (= {:id "cupboard" :name "Cupboard" :fixed true :aspects {:stock "old candles" :lacking "matches"}
                :closed true :holds 3}
               (first (get-in (prompt/agent-view (:scenario run) stocked "ada") [:location :here :items]))))
        (is (= {:state "shut tight" :stock "old candles" :lacking "matches"}
               (:aspects (first (:items (item-views/look stocked "ada"))))))))
    (testing "nothing in the cupboard reaches a view or look"
      (doseq [s [(pr-str (prompt/agent-view (:scenario run) world "ada")) (pr-str (item-views/look world "ada"))]
              word ["candle" "key" "hook" "\"box\""]]
        (is (not (str/includes? s word)) word)))
    (e/stop-run run)))

;; ---------------------------------------------------------------------------
;; open

(deftest opening
  (let [run (start)
        world (assoc (e/world run) :round 1)
        open (action run :open)
        reply #((:reply open) %1 "ada" {:container %2})]
    (testing "free, for everyone but the GM, and changing nothing"
      (is (= :free (a/kind open)))
      (is (not (a/allowed? open :gm)))
      (is (empty? (a/effect-events open world "ada" {:container "cupboard"}))))
    (testing "the contents in detail; an inner closed container stays closed"
      (is (= {:name "Cupboard" :aspects {:state "shut tight"}
              :contents [{:id "box" :name "Box" :desc "A small tin box." :aspects {:state "dented"} :closed true :holds 1}
                         {:id "candle" :name "Candle" :desc "A tallow candle." :aspects {:state "half burnt"}}
                         {:id "hook" :name "Hook" :desc "A brass hook inside the door." :aspects {:state "firm"} :fixed? true}]}
             (reply world "cupboard")))
      (is (= [{:id "key" :name "Key" :desc "An iron key." :aspects {:state "rusty"}}]
             (:contents (reply world "box"))) "a known id inside a closed container opens too"))
    (testing "open containers can be opened as well"
      (is (= ["cup" "tray"] (ids (:contents (reply world "shelf"))))))
    (testing "refusals"
      (is (= "the Umbrella is not something you can open" (a/check open world "ada" {:container "umbrella"})))
      (is (= (str "basket is not here; " hall-list) (a/check open world "ada" {:container "basket"})))
      (is (= "you can't open things while travelling"
             (a/check open (first (perform run (at world "ada" "green") "ada" :move {:to "farm"})) "ada" {:container "cupboard"}))))
    (e/stop-run run)))

;; ---------------------------------------------------------------------------
;; take and put-in

(deftest taking-from-containers
  (let [run (start)
        world (assoc (e/world run) :round 1)
        check (fn [world actor n args] (a/check (action run n) world actor args))]
    (testing "from an open container, nested, and from a closed one (no need to open it first)"
      (doseq [[id from] [["cup" "shelf"] ["spoon" "tray"] ["candle" "cupboard"] ["key" "box"]]]
        (let [[taken [e]] (perform run world "ben" :take {:item id})]
          (is (= {:item id :from-place "hall" :from-item from} (:data e)))
          (is (= #{"ada" "ben"} (:visible-to e)))
          (is (= {:holder "ben"} (select-keys (items/item taken id) [:holder :in :place]))))))
    (testing "narration"
      (let [[taken [e]] (perform run world "ben" :take {:item "key"})]
        (is (= "Ben takes the key from the box." (n/describe e (n/names taken))))))
    (testing "fixed things stay put, wherever they are"
      (is (= "the Hook is fixed in place" (check world "ben" :take {:item "hook"}))))
    (testing "not from another room, or from what someone else holds"
      (is (= "key is not here; items here: none" (check (at world "ada" "porch") "ada" :take {:item "key"})))
      (let [[held] (perform run world "ben" :take {:item "box"})]
        (is (= "Ben is holding the Box" (check held "ada" :take {:item "box"})))
        (is (= (str "key is not here; " hall-list) (check held "ada" :take {:item "key"})))
        (is (nil? (check held "ben" :take {:item "key"})) "out of a box you carry")))
    (e/stop-run run)))

(deftest putting-things-in
  (let [run (start)
        world (assoc (e/world run) :round 1)
        check (fn [world actor args] (a/check (action run :put-in) world actor args))]
    (testing "free, and from your hand"
      (is (= :free (a/kind (action run :put-in))))
      (let [[stowed [e]] (perform run world "ben" :put-in {:item "pipe" :container "cupboard"})]
        (is (= {:item "pipe" :into "cupboard"} (:data e)))
        (is (= #{"ada" "ben"} (:visible-to e)))
        (is (= {:in "cupboard"} (select-keys (items/item stowed "pipe") [:holder :in :place])))
        (is (= "Ben puts the pipe in the cupboard." (n/describe e (n/names stowed))))
        (is (not (str/includes? (pr-str (prompt/agent-view (:scenario run) stowed "ada")) "pipe")) "out of sight")))
    (testing "straight from the room, from one container to another, and into a nested one"
      (doseq [[id to] [["umbrella" "shelf"] ["cup" "cupboard"] ["candle" "box"] ["spoon" "box"]]]
        (let [[moved] (perform run world "ben" :put-in {:item id :container to})]
          (is (= to (:in (items/item moved id)))))))
    (testing "refusals"
      (is (= "you can't put the Box inside itself" (check world "ben" {:item "box" :container "box"})))
      (let [[world] (perform run world "ben" :put-in {:item "tray" :container "box"})]
        (is (= "you can't put the Box inside itself" (check world "ben" {:item "box" :container "tray"}))))
      (is (= "the Cup is already in the Shelf" (check world "ben" {:item "cup" :container "shelf"})))
      (is (= "the Umbrella is not something you can put things in" (check world "ben" {:item "cup" :container "umbrella"})))
      (is (= (str "attic is not here; " hall-list) (check world "ben" {:item "cup" :container "attic"})))
      (is (= "the Hook is fixed in place" (check world "ben" {:item "hook" :container "shelf"})))
      (is (= "the Shelf is fixed in place" (check world "ben" {:item "shelf" :container "cupboard"})))
      (is (= (str "basket is not here; " hall-list) (check world "ben" {:item "basket" :container "shelf"}))))
    (testing "a put-in starts a quick put-away job only where a judge could change something (put-away-judged?)"
      (let [quick? (fn [world id to] (some #(= :item/work-begun (:type %)) (second (perform run world "ben" :put-in {:item id :container to}))))
            consumable (assoc-in world [:items "umbrella" :consumable?] true)
            stocked (assoc-in world [:items "cupboard" :aspects :stock] "old candles")]
        (is (not (quick? world "umbrella" "cupboard")) "nothing to absorb, no stock or lacking")
        (is (quick? consumable "umbrella" "cupboard") "something absorbable")
        (is (quick? stocked "umbrella" "cupboard") "a container with stock")))
    (testing "put-down still empties your hands onto the floor, not into containers"
      (let [[taken] (perform run world "ben" :take {:item "key"})
            [down] (perform run taken "ben" :put-down {:item "key"})]
        (is (= {:place "hall"} (select-keys (items/item down "key") [:holder :in :place])))))
    (e/stop-run run)))

;; ---------------------------------------------------------------------------
;; Work and the judge

(deftest working-on-a-container
  (let [run (start)
        world (assoc (e/world run) :round 4)
        job {:id "job-9" :actor "ben" :items ["cupboard" "candle"] :doing "cleaning out the cupboard"
             :place "hall" :started 1 :due 4}
        reach (items/in-reach world job)
        user (:content (second (:messages (item-judge/judge-request (:scenario run) world job {:minutes 60 :luck 50}))))
        judged (:focus (json/read-value (second (re-find #"(?s)```json\n(.*)\n```" user)) json/keyword-keys-object-mapper))]
    (testing "the judge's reach is the container and everything inside it, once each"
      (is (= ["cupboard" "box" "key" "candle" "hook"] (ids reach))))
    (testing "the judge sees what's in what"
      (is (= [nil "cupboard" "box" "cupboard" "cupboard"] (map :in judged)))
      (is (str/includes? (:content (first (:messages (item-judge/judge-request (:scenario run) world job {:minutes 60}))))
                         "A thing listed with `in` is inside another")))
    (testing "an item named alone shows its :in, since its container is among the scene's containers"
      (is (= [{:id "key" :name "Key" :desc "An iron key." :aspects {:state "rusty"} :in "box"}]
             (-> (item-judge/judge-request (:scenario run) world (assoc job :items ["key"]) {:minutes 30})
                 :messages second :content (->> (re-find #"(?s)```json\n(.*)\n```") second)
                 (json/read-value json/keyword-keys-object-mapper) :focus))))
    (testing "the judge may change what's inside"
      (let [{:keys [verdict]} (item-judge/judgement {:tool-calls [{:id "j" :name "judge"
                                                                   :arguments (json/write-value-as-string
                                                                               {:changes [{:thing "key" :aspect "state" :value "oiled"}]
                                                                                :summary "Ben cleaned it out."})}]}
                                                    world reach)]
        (is (= [{:item "key" :aspect :state :from "rusty" :to "oiled"}] (:changes verdict)))))
    (testing "work-on accepts things inside containers here"
      (is (nil? (a/check (action run :work-on) world "ben" {:items ["key" "cup"] :doing "oiling the key"}))))
    (e/stop-run run)))

;; ---------------------------------------------------------------------------
;; The scene judge sees inside every container here

(defn- scene-json
  "The scene the judge is shown for `job`, read back from its request."
  [run world job]
  (-> (item-judge/judge-request (:scenario run) world job {:minutes 30 :luck 50})
      :messages second :content (->> (re-find #"(?s)```json\n(.*)\n```") second)
      (json/read-value json/keyword-keys-object-mapper)))

(deftest the-judge-sees-inside-closed-containers
  (let [run (start)
        world (-> (e/world run) (assoc :round 4) (assoc-in [:items "candle" :consumable?] true))
        job {:id "job-9" :actor "ben" :items ["shelf"] :doing "dusting the shelf" :place "hall" :started 1 :due 4}
        scene (scene-json run world job)
        things (item-work/judged-things world job)
        judge (fn [answer]
                (item-judge/judgement {:tool-calls [{:id "j" :name "judge" :arguments (json/write-value-as-string
                                                                                       (assoc answer :summary "Ben dusted."))}]}
                                      world things nil job))]
    (testing "every container here not in focus, with all it holds at any depth, closed ones marked, without descriptions"
      (is (= [{:id "cupboard" :name "Cupboard" :aspects {:state "shut tight"} :container true :closed true}
              {:id "box" :name "Box" :aspects {:state "dented"} :in "cupboard" :container true :closed true}
              {:id "key" :name "Key" :aspects {:state "rusty"} :in "box"}
              {:id "candle" :name "Candle" :aspects {:state "half burnt"} :in "cupboard" :consumable true}
              {:id "hook" :name "Hook" :aspects {:state "firm"} :in "cupboard"}]
             (:containers scene)))
      (is (= ["clock" "umbrella"] (map :id (:also_here scene))) "loose things only")
      (is (= ["shelf" "cup" "tray" "spoon"] (map :id (:focus scene)))))
    (testing "the instructions say the list is out of scope, not proof of absence"
      (is (str/includes? (get-in (item-judge/judge-request (:scenario run) world job {:minutes 30}) [:messages 0 :content])
                         "Something that isn't in the scene is out of scope, not proved absent")))
    (testing "the judge may change, use up or leave a thing in a closed container the job didn't name"
      (is (= [{:item "key" :aspect :state :from "rusty" :to "oiled"}]
             (get-in (judge {:changes [{:thing "key" :aspect "state" :value "oiled"}]}) [:verdict :changes])))
      (is (= [{:thing "candle" :fate "burnt down"}]
             (get-in (judge {:gone [{:thing "candle" :fate "burnt down"}]}) [:verdict :gone]))))
    (testing "a container goes only with all it holds, and the judge is told what is left"
      (is (= "the Box (box) still holds key: say what became of those too, or leave it"
             (:error (judge {:gone [{:thing "box" :fate "thrown out" :on "shelf" :aspect "state" :value "a box on it"}]})))))
    (e/stop-run run)))

;; ---------------------------------------------------------------------------
;; A short mock run: Ben rummages in the cupboard, stocks the shelf and cleans
;; the cupboard out; Ada goes to bed.

(defn- policy [{:keys [world agent-id role step] :as ctx}]
  (cond
    (= :items/activity-check (:task ctx)) {:tool :check-activity :args {:allowed true}}
    (= :judge role) (item-judge/mock-judge ctx)
    (not= agent-id "ben") (hamlet/mock-policy ctx)
    :else (get-in {1 [{:tool :open :args {:container "cupboard"}}
                      {:tool :take :args {:item "candle"}}
                      {:tool :put-in :args {:item "candle" :container "shelf"}}
                      {:tool :put-in :args {:item "pipe" :container "box"}}
                      {:tool :pass}]
                   2 [{:tool :work-on :args {:items ["cupboard"] :doing "cleaning out the cupboard" :hours 0.5}}]}
                  [(:round world) step]
                  {:tool :pass})))

(deftest a-run-with-containers
  (let [run (rounds! (start {:llm-impl (llm/mock policy)}) 4)
        world (e/world run)
        evs (e/events run)
        replies (into {} (for [entry (store/read-llm (:dir run))
                               :when (= "ben" (:agent entry))
                               r (:replies entry)
                               :when (= "tool" (:role r))]
                           [(:tool_call_id r) (:content r)]))]
    (testing "no forfeits or bad replies"
      (is (empty? (of-type run :action/forfeited)))
      (is (not-any? #(re-find #"^(error:|rejected:)" %) (vals replies))))
    (testing "open replied with the contents, and recorded nothing"
      (is (= ["box" "candle" "hook"]
             (ids (:contents (json/read-value (replies "mock-0-open") json/keyword-keys-object-mapper))))))
    (testing "the candle is on the shelf and the pipe in the box"
      (is (= "shelf" (:in (items/item world "candle"))))
      (is (= "box" (:in (items/item world "pipe")))))
    (testing "the cleaning reached the cupboard's contents, the pipe included"
      (let [[done] (of-type run :item/work-done)]
        (is (= #{"cupboard" "box" "key" "hook" "pipe"} (set (map :item (get-in done [:data :changes])))))))
    (testing "replay gives the same world"
      (is (= world (w/replay (store/read-events (:dir run))))))
    (testing "Ada, upstairs, saw none of it"
      (is (empty? (filter #(= "item" (namespace (:type %))) (prompt/visible-events evs "ada" 1000)))))
    (testing "the exported map keeps :in and :container, and starts a run with the same items"
      (let [path (str (io/file (:dir run) "map.edn"))
            m (wf/read-file path)
            by-id (into {} (map (juxt :id identity)) (:items m))]
        (is (= {:in "box"} (select-keys (by-id "pipe") [:in :holder :place])))
        (is (= :closed (:container (by-id "cupboard"))))
        (is (= {:id "shelf" :name "Shelf" :place "hall" :fixed? true :container :open}
               (select-keys (by-id "shelf") [:id :name :place :fixed? :container])))
        (let [r2 (start {:world-file path})]
          (is (= (map #(dissoc % :touched) (items/all world)) (map #(dissoc % :touched) (items/all (e/world r2)))))
          (e/stop-run r2))))
    (e/stop-run run)))

(def restocking
  [{:id "pantry" :name "Pantry shelves" :desc "Shelves of provisions." :place "hall"
    :fixed? true :container :closed :aspects {:stock "well stocked" :lacking "sugar; salt"}}
   {:id "sugar" :name "Loaf sugar" :desc "A sugar loaf." :holder "ben" :consumable? true}
   {:id "salt" :name "Salt" :desc "A packet of salt." :place "hall" :consumable? true}])

(deftest the-judge-absorbs-from-closed-containers
  (let [run (start)
        _ (e/emit! run (items/init-events restocking))
        world (-> (e/world run) (assoc :round 4) (assoc-in [:items "candle" :consumable?] true))
        job {:id "job-9" :actor "ben" :items ["shelf"] :doing "tidying the hall" :place "hall" :started 1 :due 4}
        scene (scene-json run world job)
        things (item-work/judged-things world job)
        judge (fn [answer]
                (item-judge/judgement {:tool-calls [{:id "j" :name "judge" :arguments (json/write-value-as-string
                                                                                       (assoc answer :summary "Ben tidied."))}]}
                                      world things nil job))]
    (testing "every container is under containers, and there is no stores list"
      (is (not (contains? scene :stores)))
      (is (some #(= {:id "pantry" :name "Pantry shelves" :aspects {:stock "well stocked" :lacking "sugar; salt"}
                     :container true :closed true} %)
                (:containers scene))))
    (testing "a consumable in a closed container may be absorbed into another container, its stock given (C9)"
      (is (= [{:thing "candle" :into "pantry"}]
             (get-in (judge {:absorbed [{:thing "candle" :into "pantry"}]
                             :changes [{:thing "pantry" :aspect "stock" :value "well stocked"}]})
                     [:verdict :absorbed]))))
    (testing "absorbing without the container's stock is refused; the same phrase is accepted and records no change"
      (is (str/starts-with? (:error (judge {:absorbed [{:thing "candle" :into "pantry"}]}))
                            "absorbing into the Pantry shelves (pantry) changes what it holds: give its stock in changes"))
      (is (:error (judge {:absorbed [{:thing "candle" :into "pantry"}]
                          :changes [{:thing "pantry" :aspect "stock" :value ""}]}))
          "an empty stock is not a stock")
      (is (= [] (get-in (judge {:absorbed [{:thing "candle" :into "pantry"}]
                                :changes [{:thing "pantry" :aspect "stock" :value "well stocked"}]})
                        [:verdict :changes]))))
    (testing "a container can absorb a thing even with no stock of its own yet, which it then gets"
      (is (= [{:item "cupboard" :aspect :stock :from nil :to "a candle end"}]
             (get-in (judge {:absorbed [{:thing "candle" :into "cupboard"}]
                             :changes [{:thing "cupboard" :aspect "stock" :value "a candle end"}]})
                     [:verdict :changes]))))
    (testing "a closed container with things left in it can't be absorbed, and the judge is told what is left"
      (let [world (assoc-in world [:items "box" :consumable?] true)]
        (is (= "the Box (box) still holds key; absorb those too, or leave it"
               (:error (item-judge/judgement {:tool-calls [{:id "j" :name "judge"
                                                            :arguments (json/write-value-as-string
                                                                        {:absorbed [{:thing "box" :into "pantry"}]
                                                                         :changes [{:thing "pantry" :aspect "stock" :value "well stocked"}]
                                                                         :summary "x"})}]}
                                             world (item-work/judged-things world job) nil job))))))
    (e/stop-run run)))

(deftest a-container-with-stock-goes-only-with-its-stock-cleared
  (let [run (start)
        _ (e/emit! run (items/init-events restocking))
        ;; a movable crate of provisions, which work may use up
        world (-> (e/world run) (assoc :round 4)
                  (update-in [:items "pantry"] #(-> % (dissoc :fixed?) (assoc :consumable? true))))
        job {:id "job-9" :actor "ben" :items ["pantry"] :doing "clearing out the pantry shelves" :place "hall" :started 1 :due 4}
        things (item-work/judged-things world job)
        judge (fn [answer]
                (item-judge/judgement {:tool-calls [{:id "j" :name "judge" :arguments (json/write-value-as-string
                                                                                       (assoc answer :summary "Ben cleared the shelves."))}]}
                                      world things nil job))
        broken-up [{:thing "pantry" :fate "broken up for firewood"}]]
    (testing "gone is refused while it has stock (S2), and accepted once the same answer clears it"
      (is (str/starts-with? (:error (judge {:gone broken-up}))
                            "the Pantry shelves (pantry) still has stock (well stocked): it can't go while it holds it"))
      (is (:verdict (judge {:gone broken-up :changes [{:thing "pantry" :aspect "stock" :value ""}]}))))
    (testing "absorbing a container with stock of its own is refused outright"
      (is (:error (judge {:absorbed [{:thing "pantry" :into "cupboard"}]
                          :changes [{:thing "cupboard" :aspect "stock" :value "the pantry's provisions"}]}))))
    (testing "it can be emptied: things drawn from its stock and the stock cleared, in one answer"
      (let [v (:verdict (judge {:made [{:name "Provisions" :desc "Packets and jars from the shelves." :consumable true :from "pantry"}]
                                :changes [{:thing "pantry" :aspect "stock" :value ""}]}))]
        (is (= [{:item "pantry" :aspect :stock :from "well stocked" :to nil}] (:changes v)))
        (is (= "pantry" (:from (first (:made v)))))))
    (e/stop-run run)))

(deftest stock-and-lacking-are-for-containers
  (let [run (start)
        world (e/world run)
        job {:id "job-9" :actor "ben" :items ["clock" "hall"] :doing "winding the clock" :place "hall" :started 1 :due 4}
        things (item-work/judged-things world job)
        judge (fn [answer]
                (item-judge/judgement {:tool-calls [{:id "j" :name "judge" :arguments (json/write-value-as-string
                                                                                       (assoc answer :summary "Done."))}]}
                                      world things nil job))]
    (doseq [[thing k] [["clock" "stock"] ["hall" "lacking"] ["ben" "stock"]]]
      (is (str/includes? (:error (judge {:changes [{:thing thing :aspect k :value "some"}]}))
                         (str "isn't a container, so it can't have " k))
          thing))
    (is (:verdict (judge {:changes [{:thing "shelf" :aspect "stock" :value "a few jars"}]})) "a container may have stock")
    (is (str/includes? (:error (judge {:made [{:name "Jar" :desc "A jar." :consumable true :aspects {:stock "jam"}}]}))
                       "isn't a container"))
    (e/stop-run run)))

(deftest a-portable-container-with-stock
  (let [run (start)
        _ (e/emit! run (items/init-events [{:id "basket" :name "Picnic basket" :desc "A wicker basket." :holder "ben"
                                            :container :closed :aspects {:stock "sandwiches, cake and a flask of tea"}}]))
        world (e/world run)
        view (prompt/agent-view (:scenario run) world "ben")]
    (is (= {:id "basket" :name "Picnic basket" :aspects {:stock "sandwiches, cake and a flask of tea"}
            :contents "Nothing else of note"}
           (first (filter #(= "basket" (:id %)) (get-in view [:you :carrying]))))
        "its owner knows what it holds, untracked stock and all")
    (testing "set down, it is one of the items here, with its stock and how many things it holds"
      (let [[down] (perform run world "ben" :put-down {:item "basket"})
            here (get-in (prompt/agent-view (:scenario run) down "ben") [:location :here :items])]
        (is (some #(= {:id "basket" :name "Picnic basket" :aspects {:stock "sandwiches, cake and a flask of tea"}
                       :closed true :holds 0} %)
                  here))
        (is (some #(= "basket" (:id %)) (:containers (scene-json run down {:id "j" :actor "ada" :items [] :doing "x"
                                                                           :place "hall" :started 1 :due 2}))))))
    (e/stop-run run)))

(deftest put-ins-merge-and-are-judged-next-round-without-occupation
  (let [policy (fn [{:keys [world agent-id step role] :as ctx}]
                 (cond (= role :judge) (item-judge/mock-judge ctx)
                       (and (= "ben" agent-id) (= 1 (:round world)))
                       (get [{:tool :put-in :args {:item "sugar" :container "pantry"}}
                             {:tool :put-in :args {:item "salt" :container "pantry"}}] step {:tool :pass})
                       :else {:tool :pass}))
        run (start {:llm-impl (llm/mock policy)})]
    (try
      (e/emit! run (items/init-events restocking))
      (rounds! run 1)
      (let [world (e/world run)
            [job] (items/jobs world)]
        (is (= 1 (count (items/jobs world))))
        (is (= {:quick? true :container "pantry" :started 1 :due 2 :items ["sugar" "pantry" "salt"]}
               (select-keys job [:quick? :container :started :due :items])))
        (is (= "putting the loaf sugar and the salt away in the pantry shelves" (:doing job)))
        (is (nil? (w/busy world "ben")))
        (is (empty? (item-work/ending-jobs world)) "never judged in the put-in round")
        (is (every? #(= "pantry" (:in (items/item world %))) ["sugar" "salt"]))
        (is (empty? (filter #(= "judge" (:agent %)) (store/read-llm (:dir run)))))
        (is (= 1 (count (of-type run :item/work-begun))))
        (is (= 1 (count (of-type run :item/work-extended))))
        (is (= world (w/replay (store/read-events (:dir run)))))
        (is (str/includes? (get-in (item-judge/judge-request (:scenario run) (dissoc world :clock) job {:minutes 0})
                                   [:messages 1 :content]) "- Time: round 1")))
      (rounds! run 1)
      (let [world (e/world run)
            [done] (of-type run :item/work-done)
            calls (store/read-llm (:dir run))
            [judge] (filter #(= "judge" (:agent %)) calls)
            text (get-in judge [:messages 1 :content])
            scene (json/read-value (second (re-find #"(?s)```json\n(.*)\n```" text)) json/keyword-keys-object-mapper)]
        (is (= 1 (count (filter #(= "judge" (:agent %)) calls))))
        (is (str/includes? text "- Quick job: putting things away; no occupation or time needed"))
        (is (str/includes? text "- Time worked: 0 minutes, as planned"))
        (is (= #{"sugar" "salt" "pantry"} (set (map :id (:focus scene)))))
        (is (= {:minutes 0 :stopped-early? false} (select-keys (:data done) [:minutes :stopped-early?])))
        (is (= "Ben finishes putting the loaf sugar and the salt away in the pantry shelves. (Pantry shelves: no longer lacking). Put away: Loaf sugar (in the Pantry shelves); Salt (in the Pantry shelves)."
               (n/describe done (n/names world))))
        (is (every? #(nil? (items/item world %)) ["sugar" "salt"]))
        (is (= {:stock "well stocked"} (:aspects (items/item world "pantry"))))
        (is (= "put away in the Pantry shelves" (get-in world [:items-gone "sugar" :fate])))
        (is (empty? (items/jobs world)))
        (is (nil? (w/busy world "ben")))
        (is (= #{1 2} (set (map :round (filter #(and (= "ben" (:actor %)) (= :agent/passed (:type %))) (e/events run))))))
        (is (empty? (of-type run :item/work-ended)))
        (is (empty? (of-type run :item/judge-failed)))
        (is (= world (w/replay (store/read-events (:dir run)))))
        (is (not-any? #(re-find #"^(error:|rejected:)" (:content % "")) (mapcat :replies calls))))
      (finally (e/stop-run run)))))

(deftest quick-store-job-does-not-stop-another-occupation
  (let [run (start)]
    (try
      (e/emit! run (items/init-events restocking))
      (let [act (action run :put-in)]
        (e/emit! run (a/effect-events act (e/world run) "ben" {:item "sugar" :container "pantry"})))
      (let [act (action run :spend-time)]
        (e/emit! run (a/effect-events act (e/world run) "ben" {:doing "reading a book" :hours 2})))
      (rounds! run 1)
      (let [[done] (of-type run :item/work-done)]
        (is (= "reading a book" (:activity (w/busy (e/world run) "ben"))))
        (is (= 0 (get-in done [:data :minutes])))
        (is (false? (get-in done [:data :stopped-early?])))
        (is (= "salt" (get-in (items/item (e/world run) "pantry") [:aspects :lacking])))
        (is (empty? (of-type run :item/work-ended)))
        (is (= (e/world run) (w/replay (store/read-events (:dir run))))))
      (finally (e/stop-run run)))))

(deftest ordinary-container-put-in-needs-no-judge
  (let [run (e/start-run :claudeworth {:llm :mock :offline? true :test? true :gm :off
                                       :run-id (str (gensym "sideboard-no-judge-"))})]
    (try
      (e/emit! run [{:type :agent/placed :data {:id "hale" :to "dining-room"}}])
      (let [act (first (filter #(= :put-in (:name %)) (:actions run)))
            args {:item "pocket-notebook" :container "sideboard"}]
        (is (nil? (a/check act (e/world run) "hale" args)))
        (e/emit! run (a/effect-events act (e/world run) "hale" args)))
      (is (= "sideboard" (:in (items/item (e/world run) "pocket-notebook"))))
      (is (empty? (items/jobs (e/world run))))
      (is (empty? (store/read-llm (:dir run))))
      (let [before (e/world run)]
        (work/finish-jobs! run (item-work/ending-jobs before))
        (is (= before (e/world run)))
        (is (empty? (store/read-llm (:dir run)))))
      (is (= (e/world run) (w/replay (store/read-events (:dir run)))))
      (finally (e/stop-run run)))))
