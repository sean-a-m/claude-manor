(ns manor.tiers-test
  "The namespace tiers (AGENTS.md, \"Namespace tiers\"): a namespace under src/
  may require only its own tier and the tiers below it, so whether A may
  require B is read from the two paths and nobody has to trace the graph for
  a cycle. This reads every ns form under src/ and fails on a require that
  points upward."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is]])
  (:import (java.io PushbackReader)))

(def tiers
  "Highest first: [name, what belongs there, the pattern of its namespaces]. A
  namespace is in the first tier whose pattern matches, so the base is last."
  [[:entry "scenarios/, tools/ and main: what a person starts"
    #"^manor\.(scenarios|tools)\..+|^manor\.main$"]
   [:assembly "engine and ruleset: they put the parts together, and never require each other"
    #"^manor\.(engine|ruleset)(\..+)?$"]
   [:features "features/: what a household can do (visits, works, the shop)"
    #"^manor\.features\..+"]
   [:judging "judging/: the checked model calls about the scene, and the item actions that use them"
    #"^manor\.judging\..+"]
   [:core "core/: what exists in the world and its rules"
    #"^manor\.core\..+"]
   [:base "manor/*.clj and io/: knows of no mechanic"
    #"^manor\.(io\.)?[^.]+$"]])

(def ^:private order [:base :core :judging :features :assembly :entry])
(def ^:private level (zipmap order (range)))

(defn- tier [ns-name]
  (some (fn [[k _ pattern]] (when (re-matches pattern (str ns-name)) k)) tiers))

(defn- ns-form
  "The ns form of a source file: its first form."
  [file]
  (with-open [r (PushbackReader. (io/reader file))]
    (binding [*read-eval* false] (read r))))

(defn- required
  "The namespaces an ns form requires."
  [form]
  (for [clause form :when (and (seq? clause) (= :require (first clause)))
        spec (rest clause)]
    (if (sequential? spec) (first spec) spec)))

(defn- sources []
  (for [f (file-seq (io/file "src")) :when (str/ends-with? (.getName f) ".clj")
        :let [form (ns-form f)]]
    {:name (second form) :requires (filter #(str/starts-with? (str %) "manor.") (required form))}))

(defn- group [ns-name] (second (re-find #"^manor\.(engine|ruleset)" (str ns-name))))

(deftest every-namespace-has-a-tier
  (doseq [{:keys [name]} (sources)]
    (is (tier name)
        (str name " is in no tier: put it under core/, judging/, features/, engine/, ruleset/, scenarios/, "
             "tools/ or io/, or directly under manor/ if it knows of no mechanic (manor.tiers-test/tiers)"))))

(deftest requires-point-downward
  (doseq [{:keys [name requires]} (sources)
          to requires
          :when (and (tier name) (tier to))]
    (is (<= (level (tier to)) (level (tier name)))
        (str name " (" (clojure.core/name (tier name)) ") requires " to " (" (clojure.core/name (tier to))
             "), a higher tier. The order is " (str/join " < " (map clojure.core/name order))
             ". Move what is shared down a tier, or have the higher namespace hand it in "
             "(a scenario key, a hook, an argument)."))))

(deftest engine-and-ruleset-stay-apart
  (doseq [{:keys [name requires]} (sources)
          to requires
          :when (and (group name) (group to))]
    (is (= (group name) (group to))
        (str name " requires " to ": the engine runs any scenario and reaches a ruleset only through "
             "the scenario map, and the ruleset builds that map without the engine"))))
