(ns manor.events-test
  "The event contract (docs/scenario-authoring.md, \"Events\"), checked from
  the source so nobody has to audit callers by hand: every event someone
  may read has a narration, and every sight (an event seen by a set of
  people) that names a place or thing declares its subjects
  (manor.knowledge/subjects), which is how a hidden thing seen is noticed.

  The event types are found by reading every form under src/ for literal
  maps with a namespaced :type keyword (an event a constructor builds), and
  from the registered reducers (w/apply-event) for types built by a helper
  from a variable, keeping only types written somewhere under src/ (test
  scenarios register their own in the same JVM). An event's audience is read from its literal :visible-to:
  a keyword (:all, :operator, :system), or anything else, a set of people
  computed when it is built. A missing :visible-to is :operator (w/stamp)."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is]]
            [clojure.walk :as walk]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.world :as w])
  (:import (java.io PushbackReader)))

(defn- sources []
  (sort (filter #(str/ends-with? (.getName %) ".clj") (file-seq (io/file "src")))))

(defn- forms
  "Every top-level form of `file`, read in its own namespace (loaded first,
  so its aliases resolve and its multimethods are registered)."
  [file]
  (let [ns-sym (second (with-open [r (PushbackReader. (io/reader file))] (read r)))]
    (require ns-sym)
    (binding [*ns* (the-ns ns-sym) *read-eval* false]
      (with-open [r (PushbackReader. (io/reader file))]
        (doall (take-while #(not= ::eof %) (repeatedly #(read {:eof ::eof} r))))))))

(defn- audience-kind [m]
  (let [v (get m :visible-to :operator)]
    (if (keyword? v) v :people)))

(def ^:private scanned
  "{:built {type #{audience kind}} for every literal event map in src/,
   :keywords #{every qualified keyword written in src/}}."
  (delay
    (let [found (atom {:built {} :keywords #{}})]
      (doseq [f (sources) form (forms f)]
        (walk/postwalk (fn [x]
                         (when (qualified-keyword? x)
                           (swap! found update :keywords conj x))
                         (when (and (map? x) (qualified-keyword? (:type x)))
                           (swap! found update-in [:built (:type x)] (fnil conj #{}) (audience-kind x)))
                         x)
                       form))
      @found)))

(def ^:private built (delay (:built @scanned)))

(def ^:private operator-only #{:operator :system})

(def ^:private built-by-helper-for-the-operator
  "Types no literal map builds (a helper passes the type in) that are only
  ever seen by the operator, so they need no narration."
  #{;; manor.core.calendar's `event`: {:type type :visible-to :operator}
    :calendar/added :calendar/updated :calendar/cancelled :calendar/initialized :calendar/reviewed})

(deftest every-readable-event-has-a-narration
  (let [built @built ; loads every namespace, so every method is registered
        described (set (keys (methods narrate/describe)))
        reduced (filter (:keywords @scanned) (keys (methods w/apply-event)))
        readable (concat (for [[t audiences] built :when (seq (remove operator-only audiences))] t)
                         (remove (into built-by-helper-for-the-operator (keys built)) reduced))]
    (doseq [t (sort (distinct readable))]
      (is (described t)
          (str t " is emitted where someone may read it but has no narrate/describe method: add one beside its "
               "reducer, or make it :visible-to :operator if nobody in the world should read it")))))

(def ^:private sights-naming-no-place-or-thing
  "Sight types with no knowledge/subjects method, because their data names
  no place or thing by id. Add one here only when that's true; an event
  that names a place or thing declares its subjects beside its reducer."
  #{;; seen only by the actor (or the actor and one other): never a sight to judge
    :action/forfeited :action/rejected :agent/noted :agent/goals-set :agent/journaled
    :bridge/called :bridge/completed :bridge/denied :bridge/requested
    :building/consulted :building/prices-quoted :building/draft-refused :building/plan-refused
    ;; people and what they do, with no place or thing in the data
    :agent/occupied :agent/freed :agent/interrupted :agent/resumed :agent/passed :agent/whispered
    :agent/following :agent/stopped-following :agent/asked-along :agent/stayed-behind
    :person/physical-changed :person/came-to :person/died :person/impediments-changed
    :conversation/ended :conversation/left :conversation/silent
    ;; records named by their own ids (a plan, a work order, a visit, an offer, a payment)
    :building/plans-shown :money/paid
    :works/offered :works/accepted :works/revised :works/declined :works/cancelled
    :works/progressed :works/phase-done
    :visits/invited :visits/entrusted :visits/posted :visits/delivered :visits/reminded
    :people/offered :people/declined :people/post-changed :people/reputation-known
    ;; free text, not ids: what was asked for, the house's name, a contact's line
    :shop/goods-refused :contacts/recommended
    ;; the example scenarios' own events (manor.scenarios.village, .quiz): no places or things by id
    :village/crops-grew :village/harvested :village/hungry :village/imported :village/letter-sent
    :village/offer-declined :village/offer-expired :village/offered :village/planted :village/settled
    :village/traded :quiz/answered :quiz/assistant-replied})

(deftest every-sight-declares-its-subjects
  (let [built @built ; loads every namespace, so every method is registered
        declared (set (keys (methods knowledge/subjects)))
        sights (for [[t audiences] built :when (audiences :people)] t)]
    (doseq [t (sort sights)]
      (is (or (declared t) (sights-naming-no-place-or-thing t))
          (str t " is seen by people but declares no knowledge/subjects: add a method beside its reducer "
               "returning the [:location id] and [:item id] it names, or, if it names none, list it in "
               "manor.events-test/sights-naming-no-place-or-thing")))
    (doseq [t (sort sights-naming-no-place-or-thing)]
      (is (not (declared t)) (str t " declares its subjects: take it out of the allowlist"))
      (is (contains? built t) (str t " is no longer emitted: take it out of the allowlist")))))
