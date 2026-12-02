(ns manor.knowledge-test
  "Hidden things and who knows of them (manor.knowledge, phase 1 of
  docs/hidden-knowledge-design.md), on a small world built from events here:
  a hall, a passage and a hidden priest hole off the passage with a door
  between them, a chest lying in the priest hole with a letter in it, and a
  hidden dagger carried by Ada."
  (:require [clojure.test :refer [deftest is testing]]
            [manor.core.between :as between]
            [manor.core.items :as items]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as n]
            [manor.world :as w]))

(def hole [:location "priest-hole"])
(def dagger [:item "dagger"])

(defn- person [id name loc]
  {:type :agent/spawned :data {:agent {:id id :name name :role :servant :location loc}}})

(def setup
  "The world's events before anything is hidden."
  (concat
   [{:type :world/initialized :data {:state {} :scenario :test :seed 1}}]
   (space/init-events
    {:locations [{:id "hall" :name "Hall"} {:id "passage" :name "Passage"} {:id "priest-hole" :name "Priest hole"}]
     :routes [["hall" "passage" 0] ["passage" "priest-hole" 0]]
     :between [{:id "panel" :places ["passage" "priest-hole"] :name "Sliding panel" :desc "A panel."}]})
   [(person "ada" "Ada" "priest-hole") (person "ben" "Ben" "hall") (person "gm" "GM" nil)
    {:type :agent/updated :data {:id "gm" :changes {:role :gm}}}]
   (items/init-events [{:id "chest" :name "Chest" :desc "An oak chest." :place "priest-hole" :container :closed}
                       {:id "letter" :name "Letter" :desc "A folded letter." :in "chest"}
                       {:id "dagger" :name "Dagger" :desc "A thin blade." :custodian "ada"}
                       {:id "lamp" :name "Lamp" :desc "A brass lamp." :place "hall"}])))

(defn- run-events
  "Stamp and apply `events` in order after [world log]: [world log]."
  ([events] (run-events [(w/new-world) []] events))
  ([start events]
   (reduce (fn [[world log] e]
             (let [s (w/stamp world e)] [(w/apply-stamped world s) (conj log s)]))
           start
           events)))

(defn- world-of [events] (first (run-events events)))

(defn- learn-due
  "[world log] with the :knowledge/learned events now due applied."
  [[world log]]
  (run-events [world log] (knowledge/due-learned world)))

(def hidden-run
  "Both things hidden, and Ada knowing them, as phase 5 would teach her:
  [world log]."
  (learn-due (run-events (concat setup [(knowledge/hidden hole) (knowledge/hidden dagger)]))))

(def hidden-world (first hidden-run))

(deftest knows-by-revision
  (let [world (world-of (concat setup [(knowledge/hidden hole)]))
        rev (knowledge/revision world hole)]
    (is (knowledge/hidden? world hole))
    (is (not (knowledge/hidden? world dagger)))
    (is (knowledge/knows? world "ben" dagger) "what isn't hidden everyone knows")
    (is (not (knowledge/knows? world "ben" hole)))
    (let [learnt (w/apply-stamped world (w/stamp world (knowledge/learned world "ben" hole)))]
      (is (knowledge/knows? learnt "ben" hole))
      (testing "hiding it again makes what Ben knew stale"
        (let [again (w/apply-stamped learnt (w/stamp learnt (knowledge/hidden hole)))]
          (is (< rev (knowledge/revision again hole)))
          (is (= rev (get-in again [:known "ben" hole])))
          (is (not (knowledge/knows? again "ben" hole))))))))

(deftest witnesses-and-due-learned
  (let [world (world-of (concat setup [(knowledge/hidden hole) (knowledge/hidden dagger)]))]
    (is (= #{"ada"} (set (knowledge/witnesses world hole))))
    (is (= ["ada"] (vec (knowledge/witnesses world dagger))))
    (is (= #{["ada" hole] ["ada" dagger]}
           (set (map (juxt (comp :agent :data) (comp :subject :data)) (knowledge/due-learned world)))))
    (is (every? #(= (knowledge/revision world (get-in % [:data :subject])) (get-in % [:data :revision]))
                (knowledge/due-learned world)))
    (is (empty? (knowledge/due-learned hidden-world)) "nothing is due once she knows")))

(deftest a-concealed-place-leaves-nothing-dangling
  (let [world (assoc-in hidden-world [:seen "ben" "ada"] {:place "hall" :round 0 :went "priest-hole"})
        world (assoc-in world [:seen "ada" "ben"] {:place "priest-hole" :round 0})
        concealed (knowledge/conceal world hole)]
    (is (nil? (space/location concealed "priest-hole")))
    (is (not-any? #(or (= "priest-hole" (key %)) (contains? (val %) "priest-hole"))
                  (get-in concealed [:space :routes])))
    (is (= ["hall"] (space/path concealed "passage" "hall")) "other routes stay")
    (is (empty? (between/all concealed)))
    (is (nil? (items/item concealed "chest")))
    (is (nil? (items/item concealed "letter")))
    (is (items/item concealed "lamp"))
    (is (items/item concealed "dagger") "a thing carried by someone inside stays with them")
    (is (contains? (:agents concealed) "ada"))
    (is (nil? (space/location-of concealed "ada")))
    (is (= {:place "hall" :round 0} (get-in concealed [:seen "ben" "ada"])))
    (is (nil? (get-in concealed [:seen "ada" "ben"])))
    (is (= #{hole [:item "chest"] [:item "letter"]} (:concealed concealed)))
    (is (= concealed (knowledge/conceal concealed hole)) "a place no longer there is a no-op")))

(deftest a-concealed-item-takes-its-contents
  (let [concealed (knowledge/conceal hidden-world [:item "chest"])]
    (is (nil? (items/item concealed "chest")))
    (is (nil? (items/item concealed "letter")))
    (is (= #{[:item "chest"] [:item "letter"]} (:concealed concealed)))
    (is (= hidden-world (knowledge/conceal hidden-world [:item "nothing"])))))

(deftest world-for-each-viewer
  (testing "Ada knows both: her world is the world"
    (is (= hidden-world (knowledge/world-for hidden-world "ada"))))
  (testing "the GM and the operator get the world as it is"
    (is (= hidden-world (knowledge/world-for hidden-world "gm")))
    (is (= hidden-world (knowledge/world-for hidden-world :operator)))
    (is (= hidden-world (knowledge/world-for hidden-world nil))))
  (testing "Ben knows neither"
    (let [bens (knowledge/world-for hidden-world "ben")]
      (is (nil? (space/location bens "priest-hole")))
      (is (nil? (items/item bens "dagger")))
      (is (nil? (items/item bens "letter")))
      (is (items/item bens "lamp"))
      (is (= #{hole dagger [:item "chest"] [:item "letter"]} (:concealed bens))))))

(deftest replay-reproduces-knowledge
  (let [[world log] hidden-run
        replayed (w/replay log)]
    (is (seq (:known world)))
    (is (= (:hidden world) (:hidden replayed)))
    (is (= (:known world) (:known replayed)))))

(deftest knowledge-events-are-narrated
  (let [names (n/names hidden-world)]
    (doseq [e [(w/stamp hidden-world (knowledge/hidden hole))
               (w/stamp hidden-world (knowledge/learned hidden-world "ada" dagger))]]
      (is (not= (get-method n/describe :default) (get-method n/describe (:type e))))
      (is (string? (n/describe e names))))))
