(ns people.generate
  "Base records for new people, rolled from the data files: name, sex, age,
  origin, where they live and a temperament: a level for each of ten aspects,
  two to each of five traits (temperament.edn). Only basic readings and definitions: the engine's
  character writer supplies circumstances and prose. Deterministic from seed.

  Names, origins and homes come from a data set per setting,
  settings/<setting>/names.edn; temperament is shared."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str])
  (:import (java.util Random)))

(defn- data [file] (edn/read-string (slurp file)))

(def temperament (data "temperament.edn"))

(def default-ages
  "The ages rolled when a request gives none. The engine passes a position's
  own :ages and :sex from its catalogue (resources/settings/<setting>/positions.edn)."
  [18 55])

(def settings
  "The settings this server has data for: each directory under settings/
  with a names.edn. Another setting adds its own directory."
  (into (sorted-set)
        (for [dir (.listFiles (io/file "settings"))
              :when (.exists (io/file dir "names.edn"))]
          (.getName dir))))

(def default-setting
  "The data set of a request that names none."
  "england-1900")

(def names
  "A setting's names.edn: :name-order (:given-first or :family-first),
  :honorifics, first names by sex (:male, :female), :surnames, :origins,
  :dwellings and :candidate-home-areas."
  (memoize (fn [setting] (data (str "settings/" setting "/names.edn")))))

(def max-count 10)

;; ---------------------------------------------------------------------------
;; Dice

(defn rng
  "A random source seeded from `parts` (FNV-1a over their joined text), so the
  same parts always give the same rolls."
  ^Random [& parts]
  (Random. (reduce (fn [h c] (unchecked-multiply (bit-xor h (long c)) 1099511628211))
                   -3750763034362895579
                   (str/join "/" parts))))

(defn pick [^Random r xs] (nth xs (.nextInt r (count xs))))

(defn some-of
  "`n` of `xs` chosen at random, in their original order."
  [^Random r n xs]
  (let [order (java.util.ArrayList. ^java.util.Collection (range (count xs)))]
    (java.util.Collections/shuffle order r)
    (mapv #(nth xs %) (sort (take n order)))))

;; ---------------------------------------------------------------------------
;; Rolling one person

(defn- name-words [honorifics s] (remove (set honorifics) (str/split (str/trim (str s)) #"\s+")))

(defn- roll-name
  "A first name and surname from the data set `ds`, neither of which is a word
  of a taken name, so nobody new shares a name with anyone already about.
  Written in the data set's :name-order."
  [ds r sex taken]
  (let [used (into #{} (mapcat #(name-words (:honorifics ds) %)) taken)]
    (loop [tries 0]
      (let [first-name (pick r (get ds sex))
            surname (pick r (:surnames ds))]
        (cond
          (not (or (used first-name) (used surname)))
          (if (= :family-first (:name-order ds))
            (str surname " " first-name)
            (str first-name " " surname))
          (< tries 500) (recur (inc tries))
          :else (throw (ex-info "no untaken name left" {})))))))

(defn- level
  "A score's level: low below -threshold, high above it, else medium."
  [score]
  (let [t (:threshold temperament)]
    (cond (< score (- t)) :low (> score t) :high :else :medium)))

(defn roll-temperament
  "A level for every aspect. Each trait's score is rolled first from a bell
  curve centred on medium with standard deviation `spread`; each aspect's is
  then `coherence` of its trait's plus its own roll, weighted so an aspect's
  score also has standard deviation `spread` and correlates with its trait at
  `coherence`. Each reading keeps its :score, in standard deviations."
  [^Random r {:keys [spread coherence]}]
  (let [own (Math/sqrt (- 1.0 (* coherence coherence)))]
    (vec (for [{:keys [trait aspects]} (:traits temperament)
               :let [trait-score (* spread (.nextGaussian r))]
               {:keys [axis measures]} aspects
               :let [score (+ (* coherence trait-score) (* own spread (.nextGaussian r)))]]
           {:trait trait :axis axis :level (level score) :measures measures
            :score (/ (Math/round (* 100.0 score)) 100.0)}))))

(defn position-key
  "\"Scullery maid\" or \"scullery-maid\" -> :scullery-maid"
  [position]
  (keyword (str/replace (str/lower-case (str/trim (str position))) #"[^a-z0-9]+" "-")))

(defn- person [r {:keys [position area sex ages candidate setting] :as req} taken]
  (let [ds (names setting)
        sex (or sex (pick r [:male :female]))
        [lo hi] (or ages default-ages)]
    {:name (roll-name ds r sex taken)
     :sex sex
     :age (+ lo (.nextInt r (inc (- hi lo))))
     :position (name position)
     :origin (pick r (:origins ds))
     ;; A hiring home is off-map background, never an internal walking-area id.
     (if candidate :candidate-home :lives)
     (let [dwelling (pick r (:dwellings ds))]
       (if candidate
         (str dwelling ", " (pick r (:candidate-home-areas ds)))
         (cond-> dwelling (not (str/blank? area)) (str ", " area))))
     :temperament (roll-temperament r (select-keys req [:spread :coherence]))}))

;; ---------------------------------------------------------------------------
;; The tool

(defn- checked
  "The request with defaults, or an ex-info saying what is wrong."
  [{:keys [position count setting seed sex ages candidate spread coherence] :as req}]
  (let [n (or count 1)]
    (cond
      (str/blank? (str position)) (throw (ex-info "position is required, such as \"housemaid\"" {}))
      (not (and (integer? n) (<= 1 n max-count))) (throw (ex-info (str "count must be 1 to " max-count) {}))
      (and setting (not (settings setting))) (throw (ex-info (str "unknown setting; known: " (str/join ", " (sort settings))) {}))
      (nil? seed) (throw (ex-info "seed is required" {}))
      (and (contains? req :candidate) (not (boolean? candidate))) (throw (ex-info "candidate must be a boolean" {}))
      (and sex (not (#{"male" "female"} sex))) (throw (ex-info "sex must be \"male\" or \"female\"" {}))
      (and ages (not (and (sequential? ages) (= 2 (clojure.core/count ages)) (every? nat-int? ages) (apply <= ages))))
      (throw (ex-info "ages must be [youngest oldest], whole numbers" {}))
      (and spread (not (and (number? spread) (<= 0 spread)))) (throw (ex-info "spread must be a number, 0 or more" {}))
      (and coherence (not (and (number? coherence) (<= 0 coherence 1)))) (throw (ex-info "coherence must be a number from 0 to 1" {}))
      :else (assoc req :count n :position (position-key position) :sex (some-> sex keyword)
                   :setting (or setting default-setting)
                   :spread (double (or spread (:spread temperament)))
                   :coherence (double (or coherence (:coherence temperament)))))))

(defn generate
  "`count` new people for `position`: basic identity/readings and definitions,
  named so as not to clash with `taken-names` or with each other."
  [req]
  (let [{:keys [count position seed taken-names] :as req} (checked req)]
    (loop [i 0, taken (vec taken-names), people []]
      (if (= i count)
        {:people people}
        (let [p (person (rng seed (name position) i) req taken)]
          (recur (inc i) (conj taken (:name p)) (conj people p)))))))
