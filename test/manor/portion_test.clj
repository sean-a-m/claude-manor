(ns manor.portion-test
  "Moving part of a thing (manor.judging.portion,
  docs/archived/quantity-split-design.md section 13): `amount` on the moving
  actions, the portion judge's mock and check, the split and the draw, the
  re-check, waiting goods, the aspect limit, kinds and lines, narration and
  templates. In the hamlet test world, Ada and Ben in the hall."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.actions :as a]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.engine.talk :as talk]
            [manor.engine.turn :as turn]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.core.worldfile :as wf]
            [manor.core.items :as items]
            [manor.judging.scene.verdict :as scene-verdict]
            [manor.judging.portion :as portion]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)
(use-fixtures :each (partial support/with-structured-attempts 4))

(def geese
  "Three geese bought together, worded as the mock appraisal words them."
  {:id "fat-goose-plucked-and-trussed" :name "Fat goose, plucked and trussed"
   :desc "A fat goose, plucked, drawn and trussed for the oven." :custodian "ada" :owner "household"
   :aspects {:amount "3 × one" :state "fresh"}})

(def larder
  [{:id "larder-shelves" :name "Larder shelves" :desc "Slate shelves on iron brackets." :place "hall"
    :fixed? true :container :open :aspects {:stock "a decent supply of eggs, butter and cheese"}}
   {:id "shelf-goose" :name "Fat goose, plucked and trussed" :desc "Geese hung for Sunday."
    :in "larder-shelves" :aspects {:amount "3 × one"}}])

(def basket
  [{:id "ada-basket" :name "Basket" :desc "A wicker basket." :custodian "ada" :container :open}
   {:id "apples" :name "Apples" :desc "Red apples." :in "ada-basket" :aspects {:amount "6 × one"}}])

(defn- start
  "A hamlet run with `things` added, on the mock (the portion judge's own
  mock) unless `opts` give an :llm-impl."
  [things & [opts]]
  (let [run (e/start-run :hamlet (merge {:llm :mock :test? true :run-id (str (gensym "portion-"))} opts))]
    (e/emit! run (items/init-events things))
    run))

(defn- action [run tool] (get (a/by-name (:actions run)) (name tool)))
(defn- query! [run actor tool args] (resolve/run-query! run actor (action run tool) args))
(defn- of-type [run t] (filter #(= t (:type %)) (e/events run)))
(defn- item [run id] (items/item (e/world run) id))
(defn- replays? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))

(defn- scripted
  "An LLM answering the portion judge with `answer` (a map, or a fn of the
  call's number from 0); throws for any other call."
  [answer]
  (let [n (atom -1)]
    (llm/mock (fn [ctx]
                (if (= :items/portion (:task ctx))
                  {:tool :portion :args (if (fn? answer) (answer (swap! n inc)) answer)}
                  (throw (ex-info "unexpected call" {:ctx (dissoc ctx :world)})))))))

(def never
  "An LLM that must not be called."
  (reify llm/LLM (complete [_ _] (throw (ex-info "the portion judge must not be called" {})))))

;; ---------------------------------------------------------------------------
;; 1. The geese

(deftest giving-one-of-three-geese
  (let [run (start [geese])]
    (try
      (let [{:keys [reply]} (query! run "ada" :give {:item (:id geese) :to "ben" :amount "one"})
            world (e/world run)
            part "fat-goose-plucked-and-trussed-2"
            [split] (of-type run :item/split)
            [given] (of-type run :item/given)]
        (testing "two items: one goose with Ben, two with Ada under the old id"
          (is (= {:custodian "ben" :aspects {:amount "one" :state "fresh"} :owner "household"}
                 (select-keys (items/item world part) [:custodian :aspects :owner])))
          (is (= {:custodian "ada" :aspects {:amount "2 × one" :state "fresh"}}
                 (select-keys (items/item world (:id geese)) [:custodian :aspects]))))
        (testing "one split seen by nobody, then the give with the part's amount"
          (is (= :operator (:visible-to split)))
          (is (= {:item part :to "ben" :amount "one"} (:data given)))
          (is (< (:id split) (:id given))))
        (testing "the reply names the part and who has it now, then what is left and where"
          (is (str/includes? reply part))
          (is (str/includes? reply "2 × one"))
          (is (str/includes? reply "Ben has it"))
          (is (str/includes? reply "you have it"))
          (is (< (+ (str/index-of reply part) (count part)) (str/last-index-of reply (:id geese)))
              "the part's id comes before the remainder's"))
        (testing "both halves are touched this round"
          (is (= (:round world) (:touched (items/item world part)) (:touched (items/item world (:id geese)))))))
      ;; 3. Replay
      (is (replays? run) "replay reproduces the world, fresh ids and :touched included")
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; 2. From a container

(deftest taking-from-a-container
  (let [run (start (concat larder basket))]
    (try
      (testing "without an amount, the fixed shelves and the carried basket are refused as before"
        (is (str/includes? (a/check (action run :take) (e/world run) "ada" {:item "larder-shelves"}) "fixed in place"))
        (is (str/includes? (a/check (action run :take) (e/world run) "ada" {:item "ada-basket"}) "already carrying")))
      (testing "two of the geese on the shelves: that content is split, the part in Ada's hands"
        (let [{:keys [reply]} (query! run "ada" :take {:item "larder-shelves" :amount "two fat goose"})
              part "fat-goose-plucked-and-trussed"]
          (is (= {:custodian "ada" :aspects {:amount "2 × one"}} (select-keys (item run part) [:custodian :aspects])))
          (is (= {:in "larder-shelves" :aspects {:amount "one"}} (select-keys (item run "shelf-goose") [:in :aspects])))
          (is (str/includes? reply part))
          (is (str/includes? reply "you have it"))
          (is (str/includes? reply "in the larder shelves") "what is left is said to be still in the shelves")
          (is (= ["larder-shelves"] (items/dirty (e/world run))) "the move out marks the shelves dirty")))
      (testing "a dozen eggs from the stock: drawn, then taken"
        (let [before (e/world run)
              {:keys [reply]} (query! run "ada" :take {:item "larder-shelves" :amount "12 eggs"})
              [drawn] (of-type run :item/drawn)
              eggs (get-in drawn [:data :item :id])]
          (is (= {:custodian "ada" :drawn-from "larder-shelves" :consumable? true :aspects {:amount "12 eggs"}}
                 (select-keys (item run eggs) [:custodian :drawn-from :consumable? :aspects])))
          (is (= "a decent supply of eggs, butter and cheese" (get-in (item run "larder-shelves") [:aspects :stock]))
              "the mock leaves the stock as it is")
          (is (= :operator (:visible-to drawn)))
          (is (str/includes? reply eggs))
          (is (str/includes? reply "12 eggs"))
          (testing "the draw alone marks nothing dirty; the move out does"
            (let [cleared (dissoc before :items-dirty)]
              (is (empty? (items/dirty (w/apply-event cleared drawn))))
              (is (= ["larder-shelves"] (items/dirty (e/world run))))))))
      (testing "from the basket Ada carries: not refused as already carrying"
        (query! run "ada" :take {:item "ada-basket" :amount "two apples"})
        (is (= {:in "ada-basket" :aspects {:amount "4 × one"}} (select-keys (item run "apples") [:in :aspects])))
        (is (= "ada" (:custodian (item run "apples-2")))))
      (testing "giving from the carried basket"
        (query! run "ada" :give {:item "ada-basket" :to "ben" :amount "one apples"})
        (is (= {:in "ada-basket" :aspects {:amount "3 × one"}} (select-keys (item run "apples") [:in :aspects])))
        (is (= {:custodian "ben" :aspects {:amount "one"}} (select-keys (item run "apples-3") [:custodian :aspects]))))
      (is (replays? run))
      (finally (e/stop-run run))))
  (testing "a stock change the judge gives is made"
    (let [run (start larder {:llm-impl (scripted {:outcome "drawn" :stock "butter and cheese; no eggs left"
                                                  :drawn {:name "Eggs" :desc "A dozen brown eggs." :consumable true
                                                          :aspects {:amount "a dozen"}}})})]
      (try
        (query! run "ada" :take {:item "larder-shelves" :amount "a dozen eggs"})
        (is (= "butter and cheese; no eggs left" (get-in (item run "larder-shelves") [:aspects :stock])))
        (is (= {:custodian "ada" :aspects {:amount "a dozen"}} (select-keys (item run "eggs") [:custodian :aspects])))
        (is (= [{:item "larder-shelves" :aspect :stock :from "a decent supply of eggs, butter and cheese"
                 :to "butter and cheese; no eggs left"}]
               (get-in (first (of-type run :item/drawn)) [:data :changes])))
        (is (replays? run))
        (finally (e/stop-run run)))))
  (testing "put-down and dispatch move only what's held: a container with an amount is refused, with no call"
    (let [run (start basket {:llm-impl never})]
      (try
        (is (string? (a/check (action run :put-down) (e/world run) "ada" {:item "ada-basket" :amount "two apples"})))
        (is (string? (:error (query! run "ada" :put-down {:item "ada-basket" :amount "two apples"}))))
        (is (string? (:error (query! run "ada" :dispatch {:item "ada-basket" :to "ben" :amount "two apples"}))))
        (is (= "ada" (:custodian (item run "ada-basket"))))
        (is (= "6 × one" (get-in (item run "apples") [:aspects :amount])))
        (finally (e/stop-run run))))))

;; ---------------------------------------------------------------------------
;; 4. Whole and refused

(deftest whole-and-refused
  (let [run (start [geese])]
    (try
      (testing "all three: the whole thing moves, no split"
        (let [{:keys [reply]} (query! run "ada" :give {:item (:id geese) :to "ben" :amount "three"})]
          (is (empty? (of-type run :item/split)))
          (is (= "ben" (:custodian (item run (:id geese)))))
          (is (str/includes? reply (:id geese)))))
      (testing "five of three: refused with the mock's reason, nothing emitted"
        (let [counted #(count (remove (comp #{:llm/usage} :type) (e/events run)))
              before (counted)
              {:keys [reply]} (query! run "ben" :give {:item (:id geese) :to "ada" :amount "five"})]
          (is (= (prompts/render (e/world run) "docs/items/portion/refused.md" {:reason "There are only 3."}) reply))
          (is (= before (counted)))))
      (is (replays? run))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; 5. Structural refusals

(deftest structural-refusals-make-no-call
  (let [letter {:id "character" :name "Character for Ben" :desc "A written character." :custodian "ada" :contact-id "c-1"}
        empty-box {:id "empty-box" :name "Box" :desc "An empty box." :custodian "ada" :container :closed}
        run (start [letter empty-box (assoc geese :custodian "ben")] {:llm-impl never})
        world (e/world run)
        check #(a/check (action run %1) world "ada" %2)]
    (try
      (is (= "a person can't be divided; leave out amount" (check :put-down {:item "ben" :amount "half"})))
      (is (= "the Grandfather clock is moved whole; leave out amount" (check :take {:item "clock" :amount "half"})))
      (is (= "the Character for Ben can't be divided" (check :give {:item "character" :to "ben" :amount "half"})))
      (is (= "the Box holds nothing" (check :take {:item "empty-box" :amount "one"})))
      (is (str/includes? (check :give {:item (:id geese) :to "ben" :amount "one"}) "not carrying")
          "a thing is checked by the action's own :valid?")
      (testing "a blank amount is refused before any call"
        (is (string? (check :give {:item "character" :to "ben" :amount "  "}))))
      (testing "through the query, an error and no call"
        (is (= {:error "the Box holds nothing"} (select-keys (query! run "ada" :take {:item "empty-box" :amount "one"}) [:error]))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; 6. The check

(deftest the-portion-check
  (let [run (start (cons geese larder))
        world (e/world run)
        thing (portion/view world (:id geese))
        shelves (portion/view world "larder-shelves")
        check (fn [shown args] (portion/portion-check world shown {:tool-calls [{:id "p" :name "portion" :arguments args}]}))
        side {:amount "one"}]
    (try
      (testing "good answers come back with what was shown attached"
        (is (= {:outcome "split" :part side :remainder {:amount "2 × one"} :shown thing}
               (:verdict (check thing {:outcome "split" :part side :remainder {:amount "2 × one"}}))))
        (is (= "shelf-goose" (get-in (check shelves {:outcome "whole" :thing "shelf-goose"}) [:verdict :thing]))))
      (testing "bad ones are sent back"
        (doseq [[shown args] [[thing {:outcome "split" :part side}]
                              [thing {:outcome "split" :remainder side}]
                              [thing {:outcome "split" :part {:amount " "} :remainder side}]
                              [thing {:outcome "refused"}]
                              [thing {:outcome "drawn" :drawn {:name "Egg" :desc "An egg." :consumable true :aspects {:amount "1"}}}]
                              [shelves {:outcome "split" :part side :remainder side}]
                              [shelves {:outcome "whole"}]
                              [shelves {:outcome "whole" :thing "fat-goose-plucked-and-trussed"}]
                              [shelves {:outcome "drawn" :drawn {:name "Eggs" :desc "Eggs." :consumable true}}]
                              [shelves {:outcome "drawn" :drawn {:name "Eggs" :desc "Eggs." :consumable true
                                                                 :aspects {:amount "12" :stock "more eggs"}}}]
                              [shelves {:outcome "drawn" :drawn {:name "Eggs" :desc "Eggs." :consumable true
                                                                 :aspects {:amount "12" :lacking "eggs"}}}]]]
          (is (:error (check shown args)) (pr-str args))))
      (testing "a split items/split-part refuses is sent back, so the judge may try again"
        (let [fixed (assoc-in world [:items (:id geese) :fixed?] true)]
          (is (:error (portion/portion-check fixed (portion/view fixed (:id geese))
                                             {:tool-calls [{:id "p" :name "portion"
                                                            :arguments {:outcome "split" :part side :remainder {:amount "2 × one"}}}]})))))
      (testing "drawn from a container with no stock"
        (let [bare (assoc-in world [:items "larder-shelves" :aspects] {})
              shown (portion/view bare "larder-shelves")]
          (is (:error (portion/portion-check bare shown {:tool-calls [{:id "p" :name "portion"
                                                                       :arguments {:outcome "drawn" :drawn {:name "Eggs" :desc "Eggs." :consumable true :aspects {:amount "12"}}}}]})))))
      (finally (e/stop-run run))))
  (testing "a bad first answer is sent back and a correct second one used"
    (let [run (start [geese] {:llm-impl (scripted #(if (zero? %) {:outcome "split" :part {:amount "one"}}
                                                       {:outcome "split" :part {:amount "one"} :remainder {:amount "2 × one"}}))})]
      (try
        (query! run "ada" :give {:item (:id geese) :to "ben" :amount "one"})
        (is (= 2 (count (store/read-llm (:dir run)))))
        (is (= "ben" (:custodian (item run "fat-goose-plucked-and-trussed-2"))))
        (finally (e/stop-run run)))))
  (testing "a failed call gives the failure reply and :adjudication/failed"
    (let [run (start [geese] {:llm-impl (scripted {:outcome "refused"})})]
      (try
        (let [{:keys [reply]} (query! run "ada" :give {:item (:id geese) :to "ben" :amount "one"})]
          (is (= "You couldn't divide it; nothing was moved." reply))
          (is (= 4 (count (store/read-llm (:dir run)))))
          (is (= :items/portion (get-in (last (e/events run)) [:data :task])))
          (is (= :adjudication/failed (:type (last (e/events run)))))
          (is (= "ada" (:custodian (item run (:id geese))))))
        (finally (e/stop-run run))))))

;; ---------------------------------------------------------------------------
;; 7. Changed meanwhile

(defn- meanwhile
  "An LLM that, before answering the portion judge with `answer`, emits
  `events` on the run in `run-ref`: something else happening meanwhile."
  [run-ref events answer]
  (llm/mock (fn [_] (e/emit! @run-ref events) {:tool :portion :args answer})))

(defn- aspect-changed
  "Something else changing an aspect meanwhile (a judged act's change)."
  [id aspect to]
  {:type :person/acted-on :data {:with [] :changes [{:item id :aspect aspect :to to}]}})

(deftest changed-while-dividing
  (doseq [[label things tool args changes answer]
          [["the thing's aspects" [geese] :give {:item (:id geese) :to "ben" :amount "one"}
            [(aspect-changed (:id geese) :state "high")]
            {:outcome "split" :part {:amount "one"} :remainder {:amount "2 × one"}}]
           ["a content's amount under the same id" larder :take {:item "larder-shelves" :amount "two fat goose"}
            [(aspect-changed "shelf-goose" :amount "2 × one")]
            {:outcome "split" :thing "shelf-goose" :part {:amount "2 × one"} :remainder {:amount "one"}}]
           ["the container's contents" larder :take {:item "larder-shelves" :amount "12 eggs"}
            (items/init-events [{:id "butter" :name "Butter" :desc "A pat of butter." :in "larder-shelves"}])
            {:outcome "drawn" :drawn {:name "Eggs" :desc "Eggs." :consumable true :aspects {:amount "12 eggs"}}}]]]
    (testing label
      (let [run-ref (promise)
            run (start things {:llm-impl (meanwhile run-ref changes answer)})]
        (deliver run-ref run)
        (try
          (let [counted #(count (remove (comp #{:llm/usage} :type) (e/events run)))
                before (counted)
                {:keys [reply]} (query! run "ada" tool args)
                world (e/world run)]
            (is (= (prompts/render world "docs/items/portion/changed.md"
                                   {:thing (items/lower-first (:name (items/item world (:item args))))})
                   reply))
            (is (empty? (of-type run :item/split)))
            (is (empty? (of-type run :item/drawn)))
            (is (= (+ before (count changes)) (counted)) "only what happened meanwhile"))
          (is (replays? run))
          (finally (e/stop-run run))))))
  (testing "a remainder that wouldn't be a valid thing is refused the same way, nothing moved"
    (let [run (start [geese] {:llm-impl (scripted {:outcome "split" :part {:amount "one"}
                                                   :remainder {:amount "2 × one" :name (apply str (repeat 61 "x"))}})})]
      (try
        (let [{:keys [reply]} (query! run "ada" :give {:item (:id geese) :to "ben" :amount "one"})]
          ;; the side's own :max catches a long name at the check, so the call
          ;; fails; split-part's own check is tested directly below
          (is (= "You couldn't divide it; nothing was moved." reply)))
        (let [{:keys [problem]} (items/split-part (e/world run) (:id geese) {:amount "one"}
                                                  {:amount "2 × one" :desc ""})]
          (is (str/starts-with? problem "what's left would not be a valid thing")))
        (is (empty? (of-type run :item/split)))
        (finally (e/stop-run run))))))

;; ---------------------------------------------------------------------------
;; 8. Waiting goods

(deftest one-of-three-waiting-geese
  (let [waiting (-> geese (dissoc :custodian)
                    (assoc :place "shop" :waiting {:for "ada" :keeper "ben" :at "shop" :since 0}))
        run (start [waiting])]
    (try
      (e/emit! run [{:type :agent/placed :data {:id "ada" :to "shop"}}])
      (query! run "ada" :take {:item (:id geese) :amount "one"})
      (let [part (item run "fat-goose-plucked-and-trussed-2")
            rest (item run (:id geese))]
        (is (= "ada" (:custodian part)))
        (is (nil? (:waiting part)) "the part Ada took no longer waits")
        (is (= {:for "ada" :keeper "ben" :at "shop" :since 0} (:waiting rest)) "the remainder still does")
        (is (= "2 × one" (get-in rest [:aspects :amount]))))
      (is (replays? run))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; 9. The aspect limit

(deftest amount-is-not-counted-toward-the-aspect-limit
  (let [full {:id "flour" :name "Bag of flour" :desc "A bag of flour." :custodian "ada"
              :aspects {:state "dry" :weight "heavy" :smell "sweet" :origin "the mill"}}
        run (start [full] {:llm-impl (scripted {:outcome "split" :part {:amount "about half the bag"}
                                                :remainder {:amount "about half the bag"}})})]
    (try
      (query! run "ada" :give {:item "flour" :to "ben" :amount "half"})
      (let [world (e/world run)
            halves (map #(items/item world %) ["flour" "bag-of-flour"])
            change-problem #'scene-verdict/change-problem]
        (is (every? #(= 5 (count (:aspects %))) halves))
        (is (empty? (items/problems (map #(dissoc % :touched) halves)
                                    {:places #{"hall"} :holders #{"ada" "ben"}})))
        (is (nil? (change-problem halves [{:thing "flour" :aspect :state :to "damp"}]))
            "a change to one of its other aspects isn't crowded")
        (is (str/includes? (change-problem halves [{:thing "flour" :aspect :colour :to "white"}]) "not counting amount")
            "a fifth counted aspect still is"))
      (testing "a world file with four aspects and an amount loads"
        (let [good (wf/read-file "test/fixtures/hamlet.edn")]
          (is (empty? (wf/problems (assoc-in good [:items 1 :aspects]
                                             {:state "dry" :colour "black" :size "large" :handle "horn" :amount "one"}))))
          (is (seq (wf/problems (assoc-in good [:items 1 :aspects]
                                          {:state "dry" :colour "black" :size "large" :handle "horn" :rib "bent"}))))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; 10. Kinds and lines

(deftest kinds-queries-and-lines
  (let [run (start [geese])
        world (e/world run)
        give (action run :give)]
    (try
      (testing "free without an amount, a query with one; put-down letting go stays final"
        (is (= :free (a/kind give world "ada" {:item (:id geese) :to "ben"})))
        (is (= :query (a/kind give world "ada" {:item (:id geese) :to "ben" :amount "one"})))
        (is (= :final (a/kind (action run :put-down) world "ada" {:item "ben"})))
        (is (= :final (a/kind (action run :put-down) world "ada" {:item "ben" :amount "half"})))
        (is (= :free (a/kind (action run :put-down) world "ada" {:item (:id geese)}))))
      (testing "a move with an amount counts against the turn's queries; a refusal then replies error:"
        (let [by-name (a/by-name (:actions run))
              st {:finals [] :queries 0 :used [] :replies []}
              step #(turn/handle-call run "ada" by-name {:max-queries 1} %1 {:id "g" :name "give" :arguments %2})
              st (step st {:item "clock" :to "ben" :amount "half"})
              again (step (assoc st :replies []) {:item (:id geese) :to "ben" :amount "one"})]
          (is (= "error: the Grandfather clock is moved whole; leave out amount" (:content (last (:replies st)))))
          (is (= 1 (:queries st)))
          (is (str/starts-with? (:content (last (:replies again))) "error: query limit reached"))
          (is (= "ada" (:custodian (item run (:id geese)))))))
      (testing "a tool that may be a query counts as one on a line, whatever its :per-turn"
        (let [line-queries #'talk/line-queries]
          (is (= 1 (line-queries [give] world "ada")))
          (is (= 1 (line-queries [(assoc give :per-turn 4)] world "ada")))
          (is (= 0 (line-queries [(action run :look)] world "ada")))))
      (finally (e/stop-run run)))))

;; ---------------------------------------------------------------------------
;; 12. Narration and templates

(deftest narration-and-templates
  (let [run (start (concat [geese] larder))]
    (try
      (query! run "ada" :give {:item (:id geese) :to "ben" :amount "one"})
      (query! run "ada" :take {:item "larder-shelves" :amount "12 eggs"})
      (let [world (e/world run)
            names (n/names world)
            line #(n/describe (first (of-type run %)) names)]
        (testing "the move's line shows the amount moved; the operator's lines the part's id and what is left"
          (is (str/includes? (line :item/given) "(one)"))
          (is (str/includes? (line :item/taken) "(12 eggs)"))
          (is (str/includes? (line :item/split) "fat-goose-plucked-and-trussed-2"))
          (is (str/includes? (line :item/split) "2 × one"))
          (is (str/includes? (line :item/drawn) (get-in (first (of-type run :item/drawn)) [:data :item :id]))))
        (is (every? #(= :operator (:visible-to %)) (concat (of-type run :item/split) (of-type run :item/drawn))))
        (is (not (w/visible-to? (first (of-type run :item/split)) "ada"))))
      (testing "every new template renders with no parameter left blank (none has a plain/ or interpreter/ variant)"
        (let [params {:id "x" :amount "one" :left "y" :where "you have it" :container "shelves" :thing "goose" :reason "No." :advised-aspect 100}]
          (doseq [path ["docs/hints/amount.md" "docs/items/portion/amount.md" "docs/items/portion/amount-container.md"
                        "docs/items/portion/moved.md" "docs/items/portion/left.md" "docs/items/portion/drawn.md"
                        "docs/items/portion/whole.md" "docs/items/portion/refused.md" "docs/items/portion/changed.md"
                        "docs/items/portion/problem.md" "judges/portion.md" "judges/tools/portion.md"]]
            (let [text (prompts/render {} path params)]
              (is (not (str/blank? text)) path)
              (is (not (str/includes? text "{{")) path)))))
      (testing "the moving actions' docs carry the amount fragment"
        (is (str/includes? (a/description (action run :take) (e/world run)) (portion/amount-doc (e/world run) true)))
        (is (str/includes? (a/description (action run :put-down) (e/world run)) (portion/amount-doc (e/world run) false))))
      (finally (e/stop-run run)))))

(deftest putting-down-and-away-part-of-a-lot
  (let [run (start (cons geese basket))]
    (try
      (testing "put-down with an amount sets down only the part, free and still Ada's turn"
        (is (= :query (a/kind (action run :put-down) (e/world run) "ada" {:item (:id geese) :amount "one"})))
        (query! run "ada" :put-down {:item (:id geese) :amount "one"})
        (is (= {:place "hall" :aspects {:amount "one" :state "fresh"}}
               (select-keys (item run "fat-goose-plucked-and-trussed-2") [:place :aspects])))
        (is (= "2 × one" (get-in (item run (:id geese)) [:aspects :amount]))))
      (testing "put-in with an amount puts only the part in the basket"
        (query! run "ada" :put-in {:item (:id geese) :container "ada-basket" :amount "one"})
        (is (= {:in "ada-basket" :aspects {:amount "one" :state "fresh"}}
               (select-keys (item run "fat-goose-plucked-and-trussed-3") [:in :aspects])))
        (is (= {:custodian "ada" :aspects {:amount "one" :state "fresh"}}
               (select-keys (item run (:id geese)) [:custodian :aspects]))))
      (testing "put-in from a container into itself is refused"
        (is (= "it is already in the Basket"
               (a/check (action run :put-in) (e/world run) "ada" {:item "ada-basket" :container "ada-basket" :amount "two apples"}))))
      (is (replays? run))
      (finally (e/stop-run run)))))

(deftest a-made-thing-may-have-four-aspects-and-an-amount
  (let [four {:state "fresh" :colour "brown" :size "large" :smell "clean"}
        made #(scene-verdict/made-problem [] [] [] [{:name "Eggs" :desc "Eggs." :consumable true :aspects %}])]
    (is (nil? (made (assoc four :amount "a dozen"))))
    (is (string? (made (assoc four :shell "speckled"))))))
