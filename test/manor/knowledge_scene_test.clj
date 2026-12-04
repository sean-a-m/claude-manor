(ns manor.knowledge-scene-test
  "The scene judge sees only what the worker knows (Phase 3a of
  docs/archived/knowledge-jev-design.md: manor.core.items.work/scene built on
  manor.knowledge/world-for, and manor.judging.scene/judge-request and its
  `moved` check on the same projection), on test/fixtures/hidden.edn
  (manor.scenarios.hidden): Mrs Ashe knows the priest hole, the dagger and
  the letter; Father Gale holds the hidden chalice; nobody knows the rosary
  in the open linen chest; Tom knows nothing hidden."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.core.items.work :as work]
            [manor.engine :as e]
            [manor.judging.scene :as judge]
            [manor.knowledge :as knowledge]
            [manor.prompts :as prompts]
            [manor.test-support :as support]))

(use-fixtures :once support/with-runs)

(defn- start []
  (e/start-run :hidden {:llm :mock :offline? true :test? true
                        :run-id (str (gensym "knowledge-scene-"))}))

(defn- scene-json [request]
  (let [content (get-in request [:messages 1 :content])
        from (+ (str/index-of content "```json\n") 8)]
    (json/read-value (subs content from (str/index-of content "\n```" from)) json/keyword-keys-object-mapper)))

(defn- request [run job work]
  (judge/judge-request (:scenario run) (e/world run) job (merge {:minutes 30 :luck 50 :recent []} work)))

(defn- job [actor place]
  {:id "j" :actor actor :items [] :doing "dusting" :place place :started 1 :due 2})

(defn- scene-ids
  "Every id the request's scene JSON holds, at any depth."
  [req]
  (set (keep :id (filter map? (tree-seq coll? seq (scene-json req))))))

(defn- judged-ids [run job]
  (set (map :id (work/judged-things (e/world run) job))))

(deftest the-scene-holds-only-what-the-worker-knows
  (let [run (start)]
    (try
      @(e/place! run "tom" "library")
      (testing "Tom in the library: no dagger in the scene or among the judged things"
        (let [j (job "tom" "library")]
          (is (contains? (scene-ids (request run j {})) "lamp"))
          (is (not (contains? (scene-ids (request run j {})) "dagger")))
          (is (not (contains? (judged-ids run j) "dagger")))))
      (testing "Mrs Ashe in the library: the dagger is there"
        (let [j (job "mrs-ashe" "library")]
          (is (contains? (scene-ids (request run j {})) "dagger"))
          (is (contains? (judged-ids run j) "dagger"))))
      (testing "a hidden thing inside a known open container is left out"
        @(e/place! run "mrs-ashe" "mistress-bedroom")
        (let [j (job "mrs-ashe" "mistress-bedroom")]
          (is (contains? (scene-ids (request run j {})) "linen-chest"))
          (is (not (contains? (scene-ids (request run j {})) "rosary")))
          (is (not (contains? (judged-ids run j) "rosary")))))
      (finally (e/stop-run run)))))

(deftest an-act-on-someone-holding-an-unknown-hidden-thing
  (let [run (start)]
    (try
      @(e/place! run "tom" "priest-hole")
      (let [j (assoc (job "tom" "priest-hole") :act? true :people ["father-gale"] :doing "shaking him awake")
            world (e/world run)
            gale (first (filter #(= "father-gale" (:id %)) (:people (scene-json (request run j {})))))
            answer (fn [moved]
                     (judge/judgement {:tool-calls [{:id "j" :name "judge"
                                                     :arguments {:summary "Done." :moved moved}}]}
                                      world (work/judged-things world j) nil j))]
        (is (some? gale))
        (is (not-any? #(= "chalice" (:id %)) (:carrying gale)))
        (is (:error (answer [{:item "chalice" :to "tom"}])) "a verdict moving it is refused")
        (is (= (str/replace (:error (answer [{:item "no-such-thing" :to "tom"}])) "no-such-thing" "chalice")
               (:error (answer [{:item "chalice" :to "tom"}])))
            "its refusal reads as one for a thing that doesn't exist")
        (testing "once Mrs Ashe knows the chalice, her act sees it in his hands"
          @(e/place! run "mrs-ashe" "priest-hole")
          (e/emit! run [(knowledge/learned (e/world run) "mrs-ashe" [:item "chalice"])])
          (let [j (assoc j :actor "mrs-ashe")
                gale (first (filter #(= "father-gale" (:id %)) (:people (scene-json (request run j {})))))]
            (is (some #(= "chalice" (:id %)) (:carrying gale))))))
      (finally (e/stop-run run)))))

(deftest the-uncovered-line
  (let [run (start)
        line #(some #{%2} (str/split-lines (get-in %1 [:messages 1 :content])))]
    (try
      @(e/place! run "tom" "library")
      (let [j (job "tom" "library")
            expected (prompts/render (e/world run) "judges/scene-uncovered.md" {:things "Dagger, Lamp"})
            with (request run j {:uncovered ["Dagger" "Lamp"]})
            content (get-in with [:messages 1 :content])
            lines (str/split-lines content)
            doing (.indexOf ^java.util.List lines "- Doing: dusting")]
        (is (= expected (nth lines (inc doing))) "right after the Doing line")
        (is (nil? (line (request run j {}) expected)))
        (is (= (request run j {}) (request run j {:uncovered []})))
        (is (= (str/replace content (str expected "\n") "")
               (get-in (request run j {}) [:messages 1 :content]))
            "nothing else in the request changes"))
      (finally (e/stop-run run)))))
