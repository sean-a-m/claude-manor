(ns manor.judge-view-test
  "What the scene judge, the made-things review and the place reviewer are
  shown of hidden things (roadmap C19): the scene and made-review on the
  worker's projection (manor.core.items.work/judge-view,
  manor.knowledge/world-for), the place reviewer on a world without any
  hidden thing (manor.judging.place-review/public-world). On
  test/fixtures/hidden.edn (manor.scenarios.hidden); which things are
  hidden, and who knows them, are read from the fixture."
  (:require [clojure.edn :as edn]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.core.items.work :as work]
            [manor.engine :as e]
            [manor.judging.made-review :as made-review]
            [manor.judging.place-review :as place-review]
            [manor.judging.scene :as judge]
            [manor.knowledge :as knowledge]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(def fixture (edn/read-string (slurp "test/fixtures/hidden.edn")))

(defn- hidden-items
  "The fixture's hidden things lying at `place`."
  [place]
  (filter #(and (:hidden? %) (= place (:place %))) (:items fixture)))

(defn- start []
  (e/start-run :hidden {:llm :mock :offline? true :test? true
                        :run-id (str (gensym "judge-view-"))}))

(defn- shows?
  "Does the request (its messages and tools, as text) name the thing `it`,
  by id or by name?"
  [request it]
  (let [text (pr-str (select-keys request [:messages :tools]))]
    (or (str/includes? text (pr-str (:id it)))
        (str/includes? text (str "\\\"" (:id it) "\\\""))
        (str/includes? text (:name it)))))

(defn- job [actor place]
  {:id "j" :actor actor :items [] :doing "dusting the shelves" :place place :started 1 :due 2})

(defn- knower-of
  "The id of someone the fixture says knows `subject` at the start."
  [world subject]
  (first (filter #(knowledge/knows? world % subject) (sort (keys (:known world))))))

(deftest the-scene-judge-sees-the-workers-projection
  (let [run (start)
        [hidden] (hidden-items "library")]
    (try
      (is (some? hidden) "the fixture has a hidden thing in the library")
      @(e/place! run "tom" "library")
      (let [world (e/world run)
            knower (knower-of world [:item (:id hidden)])
            request #(judge/judge-request (:scenario run) (e/world run) (job % "library")
                                          {:minutes 30 :luck 50 :events (e/events run)})]
        (is (not (knowledge/knows? world "tom" [:item (:id hidden)])))
        (is (not (shows? (request "tom") hidden)) "the hidden thing never reaches Tom's scene")
        (is (not-any? #(= (:id hidden) (:id %)) (:things (work/judge-view world (e/events run) (job "tom" "library")))))
        (testing "a knower's scene holds it"
          (is (some? knower))
          @(e/place! run knower "library")
          (is (shows? (request knower) hidden))))
      (finally (e/stop-run run)))))

(deftest made-review-sees-the-workers-projection
  (let [run (start)
        hidden (filter :hidden? (:items fixture))
        verdict {:summary "Done." :changes [] :made [{:name "Duster" :desc "A rag." :consumable false}]}]
    (try
      @(e/place! run "tom" "library")
      (let [world (e/world run)
            unknown (remove #(knowledge/knows? world "tom" [:item (:id %)]) hidden)
            {:keys [candidates lookups] :as review}
            (made-review/review-request world (job "tom" "library") verdict [] (e/events run))]
        (is (seq unknown))
        (doseq [it unknown]
          (is (not (shows? review it)) (str (:id it) " isn't among Tom's candidates"))
          (is (not-any? #(= (:id it) (:id %)) candidates))
          (is (:error ((get lookups "inspect") {:ids [(:id it)]})) (str (:id it) " can't be inspected")))
        (testing "a knower's review may name what they know"
          (let [[it] (hidden-items "library")
                knower (knower-of world [:item (:id it)])]
            @(e/place! run knower "library")
            (is (some #(= (:id it) (:id %))
                      (:candidates (made-review/review-request (e/world run) (job knower "library") verdict [] (e/events run))))))))
      (finally (e/stop-run run)))))

(deftest the-place-reviewer-sees-no-hidden-thing
  (let [run (start)
        [hidden] (hidden-items "library")
        asked (place-review/review-requested "library" "the shelves rearranged")
        work-on-hidden {:id 9999 :round 0 :type :works/done
                        :data {:id "work-9" :kind :alter :worker "mrs-ashe" :place "library" :target (:id hidden)
                               :target-name (:name hidden) :outcome :as-planned}}]
    (try
      (let [world (e/world run)
            request (place-review/request world "library" [asked work-on-hidden])]
        (is (some? (knower-of world [:item (:id hidden)])) "someone knows it, and still it isn't shown")
        (is (not (shows? request hidden)) "neither among the things nor in what happened")
        (is (some #(shows? request %) (remove :hidden? (filter #(= "library" (:place %)) (:items fixture))))
            "the things everyone knows are shown"))
      (testing "a hidden place is still reviewed, without the hidden things in it"
        (let [loc (first (filter :hidden? (:locations fixture)))
              place (:id loc)
              request (place-review/request (e/world run) place [(place-review/review-requested place nil)])]
          (doseq [it (filter #(and (:hidden? %) (= place (:place %))) (:items fixture))]
            (is (not (shows? request it))))
          (is (shows? request loc) "the place itself is shown")))
      (finally (e/stop-run run)))))
