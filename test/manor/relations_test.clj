(ns manor.relations-test
  "Unit and engine integration tests for numeric-axis relations
  (manor.core.relations) and their Jev decision evaluator
  (manor.judging.relations): settings loading, score math, band hysteresis,
  validation, events/replay, prompt rendering, decision requests/answers,
  engine conversation + work triggers, prompt placement, and web matrix."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.core.relations :as relations]
            [manor.engine :as e]
            [manor.engine.prompt :as prompt]
            [manor.io.decisions :as decisions]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.judging.relations :as judging-relations]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.settings :as settings]
            [manor.test-support :as support]
            [manor.tools.web :as web]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

;; ---------------------------------------------------------------------------
;; Test fixtures (pure worlds, no engine dependency)

(defn- make-world
  ([pack-path agents] (make-world pack-path agents {}))
  ([pack-path agents {:keys [locations prompts-override]}]
   (let [pack (cond-> (settings/load-pack (or pack-path settings/default-path))
                prompts-override (update :prompts merge prompts-override))]
     (-> (w/new-world)
         (assoc-in [:state :setting-pack] pack)
         (assoc-in [:space :locations]
                   (or locations
                       {"hall" {:id "hall" :name "Great Hall"}
                        "kitchen" {:id "kitchen" :name "Kitchen"}}))
         (assoc :agents
                (into {}
                      (for [[id spec] agents]
                        [id (merge {:id id :status :active :role :servant :location "hall"} spec)])))))))

(def ^:private stub-prompts
  {"relations/warmth/very-low.md"  "Very low warmth toward {{name}} ({{id}})."
   "relations/warmth/low.md"       "Low warmth toward {{name}} ({{id}})."
   "relations/warmth/high.md"      "High warmth toward {{name}} ({{id}})."
   "relations/warmth/very-high.md" "Very high warmth toward {{name}} ({{id}})."
   "relations/trust/very-low.md"   "Very low trust in {{name}} ({{id}})."
   "relations/trust/low.md"        "Low trust in {{name}} ({{id}})."
   "relations/trust/high.md"       "High trust in {{name}} ({{id}})."
   "relations/trust/very-high.md"  "Very high trust in {{name}} ({{id}})."
   "relations/respect/low.md"      "Low respect for {{name}} ({{id}})."
   "relations/respect/high.md"     "High respect for {{name}} ({{id}})."
   "relations/fear/low.md"         "Wary of {{name}} ({{id}})."
   "relations/fear/high.md"        "Afraid of {{name}} ({{id}})."
   "relations/fear/very-high.md"   "Terrified of {{name}} ({{id}})."})

;; ---------------------------------------------------------------------------
;; Settings & config

(deftest settings-load-relations-and-merge-pack-overrides
  (let [eng (settings/load-pack settings/default-path)
        qing (settings/load-pack "settings/qing-palace")]
    (testing "england-1904 gets default bipolar axes and tuning"
      (is (= [:warmth :trust :respect] (get-in eng [:relations :axis-order])))
      (is (= #{:warmth :trust :respect} (set (keys (get-in eng [:relations :axes])))))
      (is (= {:deadzone 0.45 :step-scale 1.6 :temperament {}} (get-in eng [:relations :tuning]))))
    (testing "qing-palace adds unipolar :fear while preserving base axes and tuning"
      (is (= [:warmth :trust :respect :fear] (get-in qing [:relations :axis-order])))
      (is (= :unipolar (get-in qing [:relations :axes :fear :kind])))
      (is (= 0.0 (get-in qing [:relations :axes :fear :min])))
      (is (= :bipolar (get-in qing [:relations :axes :warmth :kind])))
      (is (= 0.45 (get-in qing [:relations :tuning :deadzone]))))
    (testing "settings/parameters omits :relations"
      (is (not (contains? (settings/parameters {:state {:setting-pack eng}}) :relations))))
    (testing "relations/config handles disabled, boolean, empty, and map overrides"
      (let [w (make-world settings/default-path {})]
        (is (nil? (relations/config w nil)))
        (is (nil? (relations/config w false)))
        (is (= [:warmth :trust :respect] (relations/axis-order (relations/config w true))))
        (is (= [:warmth :trust :respect] (relations/axis-order (relations/config w {}))))
        (let [over (relations/config w {:tuning {:deadzone 0.6}
                                        :axes {:trust {:asymmetry {:neg 1.5 :pos 0.5}}
                                               :awe {:kind :unipolar :min 0.0 :max 10.0 :default 0.0
                                                     :bands [{:id :neutral} {:id :high :enter 4.0 :exit 3.0}]}}})]
          (is (= 0.6 (get-in over [:tuning :deadzone])))
          (is (= 1.6 (get-in over [:tuning :step-scale])))
          (is (= 1.5 (get-in over [:axes :trust :asymmetry :neg])))
          (is (= :bipolar (get-in over [:axes :trust :kind])))
          (is (= [:warmth :trust :respect :awe] (relations/axis-order over))))))))

;; ---------------------------------------------------------------------------
;; Band resolution & hysteresis

(deftest band-resolution-and-hysteresis
  (let [qing-cfg (relations/config (make-world "settings/qing-palace" {}) true)
        warmth (relations/axis-spec qing-cfg :warmth)
        fear (relations/axis-spec qing-cfg :fear)]
    (testing "bipolar band-for (from :neutral)"
      (is (= :very-low (relations/band-for warmth -6.0)))
      (is (= :low (relations/band-for warmth -5.99)))
      (is (= :low (relations/band-for warmth -2.5)))
      (is (= :neutral (relations/band-for warmth -2.49)))
      (is (= :neutral (relations/band-for warmth 0.0)))
      (is (= :neutral (relations/band-for warmth 2.49)))
      (is (= :high (relations/band-for warmth 2.5)))
      (is (= :high (relations/band-for warmth 5.99)))
      (is (= :very-high (relations/band-for warmth 6.0))))
    (testing "bipolar hysteresis retention and exit"
      (is (= :high (relations/resolve-band warmth :high 2.0)))
      (is (= :high (relations/resolve-band warmth :high 1.81)))
      (is (= :neutral (relations/resolve-band warmth :high 1.8)))
      (is (= :low (relations/resolve-band warmth :low -2.0)))
      (is (= :low (relations/resolve-band warmth :low -1.81)))
      (is (= :neutral (relations/resolve-band warmth :low -1.8)))
      (is (= :very-high (relations/resolve-band warmth :very-high 5.01)))
      (is (= :high (relations/resolve-band warmth :very-high 5.0)))
      (is (= :very-low (relations/resolve-band warmth :very-low -5.01)))
      (is (= :low (relations/resolve-band warmth :very-low -5.0))))
    (testing "bipolar multi-band jumps"
      (is (= :very-high (relations/resolve-band warmth :neutral 6.5)))
      (is (= :low (relations/resolve-band warmth :high -3.0)))
      (is (= :very-low (relations/resolve-band warmth :high -6.5)))
      (is (= :very-high (relations/resolve-band warmth :low 6.5)))
      (is (= :high (relations/resolve-band warmth :very-high 2.0)))
      (is (= :neutral (relations/resolve-band warmth :very-high 1.5)))
      (is (= :neutral (relations/resolve-band warmth :very-low -1.5))))
    (testing "unipolar band-for, hysteresis, and multi-band jumps"
      (is (= :neutral (relations/band-for fear 0.0)))
      (is (= :neutral (relations/band-for fear 2.49)))
      (is (= :low (relations/band-for fear 2.5)))
      (is (= :high (relations/band-for fear 5.0)))
      (is (= :very-high (relations/band-for fear 7.5)))
      (is (= :low (relations/resolve-band fear :low 2.0)))
      (is (= :neutral (relations/resolve-band fear :low 1.8)))
      (is (= :high (relations/resolve-band fear :high 4.5)))
      (is (= :low (relations/resolve-band fear :high 4.2)))
      (is (= :very-high (relations/resolve-band fear :very-high 6.6)))
      (is (= :high (relations/resolve-band fear :very-high 6.5)))
      (is (= :low (relations/resolve-band fear :very-high 4.2)))
      (is (= :neutral (relations/resolve-band fear :very-high 1.8)))
      (is (= :very-high (relations/resolve-band fear :neutral 8.0)))
      (is (= :very-high (relations/resolve-band fear :low 7.6))))))

;; ---------------------------------------------------------------------------
;; Pure score math

(deftest step-score-and-pair-math
  (let [qing-world (make-world "settings/qing-palace"
                               {"a" {:name "Alice" :temperament {:volatility :high :withdrawal :high}}
                                "b" {:name "Bob"}})
        cfg (relations/config qing-world true)]
    (testing "raw-delta centers 0..4 at -2..+2"
      (is (= -2.0 (relations/raw-delta 0)))
      (is (= 0.0 (relations/raw-delta 2.0)))
      (is (= 2.0 (relations/raw-delta 4))))
    (testing "deadzone suppresses small shifts"
      (is (= {:score 0.0 :band :neutral :delta 0.0 :changed? false}
             (relations/step-score cfg nil :warmth 0.0 :neutral 2.44)))
      (is (= {:score 0.0 :band :neutral :delta 0.0 :changed? false}
             (relations/step-score cfg nil :warmth 0.0 :neutral 1.56)))
      (is (= {:score 0.72 :band :neutral :delta 0.72 :changed? true}
             (relations/step-score cfg nil :warmth 0.0 :neutral 2.45))))
    (testing "asymmetry on :trust (harder to gain, easier to lose)"
      (is (= {:score -2.08 :band :neutral :delta -2.08 :changed? true}
             (relations/step-score cfg nil :trust 0.0 :neutral 1.0)))
      (is (= {:score 1.12 :band :neutral :delta 1.12 :changed? true}
             (relations/step-score cfg nil :trust 0.0 :neutral 3.0))))
    (testing "clamping on bipolar and unipolar axes"
      (is (= {:score 0.0 :band :neutral :delta 0.0 :changed? false}
             (relations/step-score cfg nil :fear 0.0 :neutral 0.5))
          "negative fear delta at 0.0 clamps with no change")
      (is (= {:score 10.0 :band :very-high :delta 0.5 :changed? true}
             (relations/step-score cfg nil :warmth 9.5 :very-high 3.5)))
      (is (= {:score 10.0 :band :very-high :delta 0.0 :changed? false}
             (relations/step-score cfg nil :warmth 10.0 :very-high 4.0))))
    (testing "temperament multiplier hook multiplies matching factors"
      (let [tuned (relations/config qing-world
                                    {:tuning {:temperament {:volatility {:high {:warmth {:neg 1.5 :pos 0.8}}}
                                                            :withdrawal {:high {:warmth {:neg 1.2}}}}}})
            temp {:volatility :high :withdrawal :high}]
        (is (= 1.0 (relations/temperament-multiplier cfg temp :warmth :neg)))
        (is (< (abs (- 1.8 (relations/temperament-multiplier tuned temp :warmth :neg))) 1e-9))
        (is (= 0.8 (relations/temperament-multiplier tuned temp :warmth :pos)))
        (is (= 1.0 (relations/temperament-multiplier tuned temp :trust :neg)))
        ;; raw -1.0 * step-scale 1.6 * asym 1.0 * temp 1.8 = -2.88 -> crosses :low (-2.5)
        (is (= {:score -2.88 :band :low :delta -2.88 :changed? true}
               (relations/step-score tuned temp :warmth 0.0 :neutral 1.0)))))
    (testing "apply-pair-scores preserves untouched axes and records only changed deltas"
      (let [world-with-rel (assoc-in qing-world [:agents "a" :relations "b"]
                                     {:scores {:warmth 3.0 :trust -4.0}
                                      :bands {:warmth :high :trust :low}})
            res (relations/apply-pair-scores cfg world-with-rel "a" "b"
                                             {:warmth 2.1 :fear 3.5})]
        (is (:changed? res))
        (is (= {:warmth 3.0 :trust -4.0 :fear 2.88} (:scores res)))
        (is (= {:warmth :high :trust :low :fear :low} (:bands res)))
        (is (= {:fear 2.88} (:deltas res))))
      (let [unchanged (relations/apply-pair-scores cfg qing-world "a" "b"
                                                   {:warmth 2.0 :trust 2.2 :respect 1.8 :fear 1.0})]
        (is (false? (:changed? unchanged)))
        (is (= {} (:deltas unchanged)))))))

;; ---------------------------------------------------------------------------
;; Validation, starting events, reducer, replay & narration

(deftest validation-events-reducer-and-replay
  (let [world (make-world settings/default-path
                          {"dawson" {:name "Dawson"}
                           "lady-ashby" {:name "Lady Ashby"}
                           "gm" {:name "GM" :role :gm}})
        eng-cfg (relations/config world true)
        qing-world (make-world "settings/qing-palace"
                               {"xiaoyun" {:name "Xiaoyun"}
                                "niohuru" {:name "Consort Niohuru"}})
        qing-cfg (relations/config qing-world true)]
    (testing "shape-problem checks structure without a scenario"
      (is (nil? (relations/shape-problem {"lady-ashby" {:warmth -3 :trust 2.5}})))
      (is (some? (relations/shape-problem {"lady-ashby" {}})))
      (is (some? (relations/shape-problem {"lady-ashby" {:warmth "cold"}})))
      (is (some? (relations/shape-problem {"lady-ashby" {"warmth" 1}})))
      (is (some? (relations/shape-problem {:lady-ashby {:warmth 1}}))))
    (testing "problem checks config, targets, axis names, and bounds"
      (is (= "this scenario has no relations" (relations/problem nil world "dawson" {"lady-ashby" {:warmth 1}})))
      (is (nil? (relations/problem eng-cfg world "dawson" {"lady-ashby" {:warmth -5 :trust -4}})))
      (is (str/includes? (relations/problem eng-cfg world "dawson" {"dawson" {:warmth 1}}) "\"dawson\""))
      (is (str/includes? (relations/problem eng-cfg world "dawson" {"gm" {:warmth 1}}) "\"gm\""))
      (is (str/includes? (relations/problem eng-cfg world "dawson" {"stranger" {:warmth 1}}) "\"stranger\""))
      (is (str/includes? (relations/problem eng-cfg world "dawson" {"lady-ashby" {:fear 5}}) "unknown axis :fear"))
      (is (nil? (relations/problem qing-cfg qing-world "xiaoyun" {"niohuru" {:warmth -5 :fear 7}})))
      (is (str/includes? (relations/problem qing-cfg qing-world "xiaoyun" {"niohuru" {:fear -1}}) "between 0.0 and 10.0"))
      (is (str/includes? (relations/problem eng-cfg world "dawson" {"lady-ashby" {:warmth 12}}) "between -10.0 and 10.0")))
    (testing "starting-events, reducer, replay purity, export, gm-view, and narration"
      (let [spawn-evs [{:id 1 :round 0 :type :agent/spawned :visible-to :all
                        :data {:agent {:id "xiaoyun" :name "Xiaoyun" :role :maid :status :active :spawned-at 1}}}
                       {:id 2 :round 0 :type :agent/spawned :visible-to :all
                        :data {:agent {:id "niohuru" :name "Consort Niohuru" :role :consort :status :active :spawned-at 2}}}]
            start-evs (relations/starting-events qing-cfg [["xiaoyun" {"niohuru" {:warmth -5 :trust -2 :fear 7}}]])
            update-evs (relations/changed-events {:act "act-4"}
                                                 [{:person "xiaoyun"
                                                   :updates {"niohuru" {:scores {:warmth -6.5 :trust -2.0 :fear 8.2}
                                                                        :bands {:warmth :very-low :trust :neutral :fear :very-high}
                                                                        :deltas {:warmth -1.5 :fear 1.2}}}}
                                                  {:person "niohuru" :updates {}}])
            stamped (loop [w (w/replay spawn-evs)
                           evs (concat start-evs update-evs)
                           acc (vec spawn-evs)]
                      (if-let [ev (first evs)]
                        (let [s (w/stamp w ev)]
                          (recur (w/apply-stamped w s) (rest evs) (conj acc s)))
                        acc))
            replayed (w/replay stamped)
            rel (get-in replayed [:agents "xiaoyun" :relations])]
        (is (= 1 (count start-evs)))
        (is (= :gm (:visible-to (first start-evs))))
        (is (= 1 (count update-evs)) "people with empty :updates emit no event")
        (is (= {"niohuru" {:scores {:warmth -6.5 :trust -2.0 :fear 8.2}
                           :bands {:warmth :very-low :trust :neutral :fear :very-high}}}
               rel))
        (is (= {"niohuru" {:warmth -6.5 :trust -2.0 :fear 8.2}} (relations/exported rel)))
        (is (= {"niohuru" {:warmth -6.5 :trust -2.0 :fear 8.2}} (relations/gm-view rel)))
        (is (nil? (relations/gm-view nil)))
        (is (nil? (relations/gm-view {})))
        (let [names {"xiaoyun" "Xiaoyun" "niohuru" "Consort Niohuru"}
              start-line (n/describe (first start-evs) names)
              upd-line (n/describe (first update-evs) names)]
          (is (str/includes? start-line "Xiaoyun"))
          (is (str/includes? start-line "Consort Niohuru"))
          (is (str/includes? start-line "fear 7.00 (high)"))
          (is (str/includes? upd-line "act act-4"))
          (is (str/includes? upd-line "warmth -1.50 -> -6.50 (very-low)"))
          (is (str/includes? upd-line "fear +1.20 -> 8.20 (very-high)")))))))

;; ---------------------------------------------------------------------------
;; Prompt section rendering, ordering & filtering

(deftest prompt-section-ordering-filtering-and-rendering
  (let [world (make-world
               "settings/qing-palace"
               {"me" {:name "Sun Fugui"
                      :relations {"here-b"  {:scores {:warmth -3.0} :bands {:warmth :low}}
                                  "here-a"  {:scores {:fear 6.0 :trust -7.0} :bands {:fear :high :trust :very-low}}
                                  "far-hi"  {:scores {:warmth 8.0} :bands {:warmth :very-high}}
                                  "far-mid" {:scores {:respect 3.5} :bands {:respect :high}}
                                  "neutral" {:scores {:warmth 1.5} :bands {:warmth :neutral}}
                                  "dead-x"  {:scores {:fear 9.0} :bands {:fear :very-high}}
                                  "away-x"  {:scores {:warmth 7.0} :bands {:warmth :very-high}}
                                  "ghost-x" {:scores {:warmth 7.0} :bands {:warmth :very-high}}}}
                "here-a"  {:name "Consort Niohuru"}
                "here-b"  {:name "Ma Jinbao"}
                "far-hi"  {:name "Consort Fuca" :location "kitchen"}
                "far-mid" {:name "Zhang Sanxi" :location "kitchen"}
                "neutral" {:name "Li" :location "kitchen"}
                "dead-x"  {:name "Dead Guard" :status :dead}
                "away-x"  {:name "Away Guest" :status :away}}
               {:prompts-override stub-prompts})
        cfg (relations/config world true)]
    (testing "nil when disabled or no non-neutral active known relations"
      (is (nil? (relations/prompt-section nil world "me" ["here-a"])))
      (is (nil? (relations/prompt-section cfg world "here-a" ["me"]))))
    (testing "filters out neutral, dead, away, and unknown agents; orders here-ids first then by intensity"
      (let [section (relations/prompt-section cfg world "me" ["here-b" "here-a"])
            blocks (str/split section #"\n\n")
            headings (mapv #(first (str/split-lines %)) blocks)]
        (is (= ["**Ma Jinbao (here-b):**"
                "**Consort Niohuru (here-a):**"
                "**Consort Fuca (far-hi):**"
                "**Zhang Sanxi (far-mid):**"]
               headings))
        (testing "axes rendered in axis-order through prompts/render"
          (let [niohuru-lines (rest (str/split-lines (second blocks)))]
            (is (= [(str "- " (prompts/render world "relations/trust/very-low.md"
                                              {:name "Consort Niohuru" :id "here-a"}))
                    (str "- " (prompts/render world "relations/fear/high.md"
                                              {:name "Consort Niohuru" :id "here-a"}))]
                   niohuru-lines))))))))

;; ---------------------------------------------------------------------------
;; Jev relations judge (manor.judging.relations)

(deftest judging-relations-conversations-and-work
  (let [world (make-world "settings/qing-palace"
                          {"fuca" {:name "Consort Fuca" :role :consort :position "Consort"}
                           "sun" {:name "Sun Fugui" :role :eunuch :position "Chief Eunuch"}
                           "maid" {:name "Xiaoyun" :role :maid :position "Palace Maid"}
                           "dead-guard" {:name "Old Guard" :status :dead :position "Guard"}})
        cfg (relations/config world true)]
    (testing "conversation-interaction extracts lines and :heard_by"
      (let [conv {:id "conv-1" :initiator "fuca" :members ["fuca" "sun" "maid"]}
            events [{:type :conversation/started :actor "fuca" :visible-to #{"fuca" "sun" "maid"}
                     :data {:conversation "conv-1" :members ["fuca" "sun" "maid"]}}
                    {:type :agent/said :actor "fuca" :visible-to #{"fuca" "sun" "maid"}
                     :data {:conversation "conv-1" :text "Count the braziers."}}
                    {:type :agent/said :actor "sun" :visible-to #{"fuca" "sun"}
                     :data {:conversation "conv-1" :text "Quietly, Your Highness."}}
                    {:type :agent/said :actor "maid" :visible-to #{"maid"}
                     :data {:conversation "conv-1" :text "Hidden gagged words" :muffled true}}
                    {:type :person/muffled :actor "maid" :visible-to #{"fuca" "sun"}
                     :data {:conversation "conv-1"}}
                    {:type :conversation/left :actor "maid" :visible-to #{"fuca" "sun" "maid"}
                     :data {:conversation "conv-1"}}]
            inter (judging-relations/conversation-interaction world events conv)]
        (is (= ["fuca" "sun" "maid"] (:participants inter)))
        (is (= "Great Hall" (:place inter)))
        (is (= [{:speaker "Consort Fuca" :says "Count the braziers."}
                {:speaker "Sun Fugui" :says "Quietly, Your Highness."
                 :heard_by ["Consort Fuca" "Sun Fugui"]}
                {:speaker "Xiaoyun" :does "tries to speak, but only muffled noises come out"}
                {:speaker "Xiaoyun" :does "leaves the conversation, staying within hearing"}]
               (:lines inter)))
        (testing "request includes partial-hearing guidance when :heard_by is present"
          (let [req (judging-relations/request world cfg inter)
                sample-q (val (first (:questions req)))]
            (is (some? req))
            (is (nil? (decisions/check-request (assoc req :model "~typesafe/jev-latest"))))
            (is (= 24 (count (:questions req))) "3 people = 6 directed pairs x 4 axes")
            (is (str/includes? (get-in sample-q [:instructions :question])
                               (prompts/render world "decisions/relations/heard-only.md"
                                               {:perceiver (get-in sample-q [:instructions :perceiver])})))))))
    (testing "work-interaction requires >= 2 judged people and a summary"
      (let [solo-job {:id "job-1" :actor "fuca" :place "hall" :people [] :doing "reading"}
            act-job {:id "act-2" :act? true :actor "fuca" :place "hall" :people ["maid"]
                     :doing "striking Xiaoyun"}
            verdict {:summary "Consort Fuca struck Xiaoyun across the face."
                     :physical [["maid" {:physical [{:faculty :mobility :level :impeded :cause "bruised"}]}]]}
            inter (judging-relations/work-interaction world act-job verdict)]
        (is (nil? (judging-relations/work-interaction world solo-job verdict)))
        (is (nil? (judging-relations/work-interaction world act-job {:summary ""})))
        (is (= {:participants ["fuca" "maid"]
                :place "Great Hall"
                :doing "striking Xiaoyun"
                :summary "Consort Fuca struck Xiaoyun across the face."
                :physical ["Xiaoyun: mobility impeded (bruised)"]}
               inter))))
    (testing "dead participants cannot be perceivers, but can be targets"
      (let [req (judging-relations/request world cfg
                                           {:participants ["fuca" "dead-guard"]
                                            :place "Great Hall"
                                            :event "Consort Fuca stood over the fallen guard."})]
        (is (= [["fuca" "dead-guard"]] (get-in req [:meta :pairs])))
        (is (= 4 (count (:questions req))))))
    (testing "mock-answers returns neutral 2.0 and apply-answers emits zero events"
      (let [req (judging-relations/request world cfg
                                           {:participants ["fuca" "maid"]
                                            :place "Great Hall"
                                            :event "Routine exchange."})
            mock (judging-relations/mock-answers req)]
        (is (map? (decisions/check-answers (:questions req) mock)))
        (is (every? #(= 2.0 (:score %)) (vals mock)))
        (is (= [] (judging-relations/apply-answers world cfg {:act "act-1"} (:meta req) mock)))))
    (testing "apply-answers emits events only for changed pairs and updates world on replay"
      (let [req (judging-relations/request world cfg
                                           {:participants ["fuca" "maid"]
                                            :place "Great Hall"
                                            :event "Consort Fuca struck Xiaoyun."})
            answers (-> (judging-relations/mock-answers req)
                        (assoc (judging-relations/question-key "maid" "fuca" :warmth)
                               {:type :score :score 0.2 :confidence 0.95})
                        (assoc (judging-relations/question-key "maid" "fuca" :fear)
                               {:type :score :score 3.8 :confidence 0.95}))
            evs (judging-relations/apply-answers world cfg {:act "act-9"} (:meta req) answers)
            after (reduce w/apply-event world evs)]
        (is (= 1 (count evs)) "only maid changed; fuca stayed neutral")
        (is (= "maid" (get-in (first evs) [:data :person])))
        (is (= {:act "act-9"} (get-in (first evs) [:data :source])))
        (let [entry (get-in after [:agents "maid" :relations "fuca"])]
          (is (= :low (get-in entry [:bands :warmth])))
          (is (= :low (get-in entry [:bands :fear])))
          (is (= -2.88 (get-in entry [:scores :warmth])))
          (is (= 3.46 (get-in entry [:scores :fear]))))))))

;; ---------------------------------------------------------------------------
;; Engine integration: conversation + act-on triggers, prompt placement, web UI

(deftest engine-conversation-and-act-on-update-relations-via-jev
  (let [decider (decisions/mock
                 (fn [{:keys [ctx] :as req}]
                   (let [base (judging-relations/mock-answers req)]
                     (if (= :relations (:kind ctx))
                       (merge base
                              {(judging-relations/question-key "lady-claudeworth" "lord-claudeworth" :warmth)
                               {:type :score :score 0.2 :confidence 0.9}
                               (judging-relations/question-key "lady-claudeworth" "lord-claudeworth" :trust)
                               {:type :score :score 0.0 :confidence 0.9}})
                       base))))
        policy (fn [{:keys [agent-id role step conversation]}]
                 (cond (= role :gm) {:tool :done}
                       conversation (if (= "lord-claudeworth" agent-id)
                                      {:tool :end-conversation}
                                      {:tool :reply :args {:text "Indeed."}})
                       (and (= agent-id "lord-claudeworth") (zero? step))
                       {:tool :converse :args {:with ["lady-claudeworth"] :text "A word, my dear."}}
                       :else {:tool :pass}))
        run (e/start-run :household {:llm-impl (llm/mock policy)
                                     :decider-impl decider
                                     :offline? true :test? true
                                     :run-id (str (gensym "rel-int-"))})]
    (try
      @(e/place! run "lord-claudeworth" "dining-room")
      @(e/place! run "lady-claudeworth" "dining-room")
      (e/step! run)
      (is (= :idle (e/wait-idle run 60000)))
      (let [world (e/world run)
            calls (store/read-llm (:dir run))
            rel-calls (filter #(= "decision/relations" (:agent %)) calls)
            convo-judge-calls (filter #(= "conversation-judge" (:agent %)) calls)
            rel (get-in world [:agents "lady-claudeworth" :relations "lord-claudeworth"])]
        (testing "conversation calls decision/relations and never conversation-judge, leaving :inner untouched"
          (is (= 1 (count rel-calls)))
          (is (true? (:decision? (first rel-calls))))
          (is (empty? convo-judge-calls))
          (is (empty? (filter #(= :person/inner-changed (:type %)) (e/events run)))))
        (testing "scores and bands update and replay identically"
          (is (= :low (get-in rel [:bands :warmth])))
          (is (= :low (get-in rel [:bands :trust])))
          (is (= -2.88 (get-in rel [:scores :warmth])))
          (is (= -4.16 (get-in rel [:scores :trust])))
          (is (= world (w/replay (store/read-events (:dir run))))))
        (testing "belief notes appear under Your records, never in agent-view"
          (let [view (prompt/agent-view (:scenario run) world "lady-claudeworth")
                msgs (prompt/agent-messages (:scenario run) world (e/events run) "lady-claudeworth" {})
                user-text (:content (second msgs))
                records-idx (str/index-of user-text "## Your records")
                rel-idx (str/index-of user-text "### Your view of others")
                expected-note (prompts/render world "relations/warmth/low.md"
                                              {:name "Lord Claudeworth" :id "lord-claudeworth"})]
            (is (not (contains? view :feelings-toward)))
            (is (some? records-idx))
            (is (some? rel-idx))
            (is (< records-idx rel-idx))
            (is (str/includes? user-text expected-note))))
        (testing "/relations web route renders numeric scores in a sticky matrix"
          (web/show! run)
          (let [resp (#'web/handler {:uri "/relations" :request-method :get})]
            (is (= 200 (:status resp)))
            (is (str/includes? (:body resp) "table class=\"relations\""))
            (is (str/includes? (:body resp) "position:sticky"))
            (is (str/includes? (:body resp) "W -2.9"))
            (is (str/includes? (:body resp) "T -4.2")))))
      (finally (e/stop-run run)))))
