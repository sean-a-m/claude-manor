(ns manor.hidden-find-test
  "`find` and hidden things (phase 6 of docs/archived/hidden-knowledge-design.md,
  manor.judging.find): the finder is shown which things are hidden and
  whether the searcher knows them, a hidden thing unknown to the searcher is
  rolled for, and coming on it teaches it. On test/fixtures/hidden.edn
  (manor.scenarios.hidden): the dagger lies hidden in the library, Mrs Ashe
  knows it, Tom doesn't."
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.engine :as e]
            [manor.engine.resolve :as resolve]
            [manor.engine.run :as run]
            [manor.io.llm :as llm]
            [manor.io.store :as store]
            [manor.judging.find :as item-find]
            [manor.knowledge :as knowledge]
            [manor.rng :as rng]
            [manor.test-support :as support]
            [manor.world :as w]))

(use-fixtures :once support/with-runs)

(def dagger [:item "dagger"])

(defn- start
  "A run of the fixture whose finder always answers `args`."
  [args]
  (e/start-run :hidden {:llm :mock :offline? true :test? true
                        :run-id (str (gensym "hidden-find-"))
                        :llm-impl (llm/mock (constantly {:tool :finder :args args}))}))

(defn- find! [run actor what]
  (resolve/run-query! run actor (run/action-named run :find) {:what what}))

(defn- learned [run actor]
  (filter #(and (= :knowledge/learned (:type %)) (= actor (get-in % [:data :agent]))
                (= dagger (get-in % [:data :subject])))
          (e/events run)))

(defn- replayed? [run] (= (e/world run) (w/replay (store/read-events (:dir run)))))

(deftest coming-on-a-hidden-thing-teaches-it
  (let [run (start {:existing ["dagger"] :likelihood "certain"})]
    (try
      @(e/place! run "tom" "library")
      (let [reply (:reply (find! run "tom" "something behind the books"))]
        (is (re-find #"\(dagger\)" reply) "he is told where it is")
        (is (= 1 (count (learned run "tom"))))
        (is (knowledge/knows? (e/world run) "tom" dagger))
        (is (replayed? run)))
      (finally (e/stop-run run)))))

(deftest missing-a-hidden-thing-reads-as-nothing-here
  (let [miss (start {:existing ["dagger"] :likelihood "impossible"})
        elsewhere (start {:existing ["candle-stub"]})]
    (try
      @(e/place! miss "tom" "library")
      @(e/place! elsewhere "tom" "library")
      (let [missed (:reply (find! miss "tom" "something behind the books"))
            none (:reply (find! elsewhere "tom" "something behind the books"))]
        (is (= none missed))
        (is (empty? (learned miss "tom")))
        (is (not (knowledge/knows? (e/world miss) "tom" dagger)))
        (is (replayed? miss)))
      (finally (e/stop-run miss) (e/stop-run elsewhere)))))

(deftest a-knower-finds-it-without-a-roll
  (let [run (start {:existing ["dagger"]})]
    (try
      (let [reply (with-redefs [rng/roll (fn [& _] (throw (Exception. "no roll for a known thing")))]
                    (:reply (find! run "mrs-ashe" "my dagger")))]
        (is (re-find #"\(dagger\)" reply))
        (is (not-any? #(= :item/search-rolled (:type %)) (e/events run))))
      (finally (e/stop-run run)))))

(defn- request-things
  "Everything the finder's request for `actor` shows, by id: candidates
  and the loose things here."
  [world actor]
  (let [request (item-find/finder-request world actor {:what "a knife"})
        body (json/read-value (get-in request [:messages 1 :content]) json/keyword-keys-object-mapper)]
    (group-by :id (concat (:candidates body) (:here body)))))

(deftest the-finder-is-shown-what-is-hidden
  (let [run (start {:existing ["dagger"]})]
    (try
      @(e/place! run "tom" "library")
      (let [world (e/world run)]
        (testing "the dagger is marked hidden, and whether the searcher knows it"
          (is (every? #(and (:hidden %) (false? (:known_to_searcher %))) (get (request-things world "tom") "dagger")))
          (is (every? #(and (:hidden %) (true? (:known_to_searcher %))) (get (request-things world "mrs-ashe") "dagger"))))
        (testing "a thing that isn't hidden has no mark"
          (is (seq (get (request-things world "tom") "lamp")))
          (is (not-any? #(contains? % :hidden) (get (request-things world "tom") "lamp")))
          (is (not-any? #(contains? % :known_to_searcher) (get (request-things world "tom") "lamp")))))
      (testing "the finder must rate a hidden thing the searcher doesn't know"
        (let [check (:check (item-find/finder-request (e/world run) "tom" {:what "a knife"}))
              response (fn [args] {:tool-calls [{:id "f1" :name "finder" :arguments (json/write-value-as-string args)}]})]
          (is (:error (check (response {:existing ["dagger"]}))))
          (is (:verdict (check (response {:existing ["dagger"] :likelihood "even"}))))))
      (finally (e/stop-run run)))))
