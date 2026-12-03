(ns manor.prompts
  "Prompt templates: markdown files under resources/prompts/ on the
  classpath, filled in from parameters.

    (render \"rules/turns.md\" {:turn \"half an hour\" :max-queries 2})

  A template holds text and `{{key}}` placeholders, nothing else: no
  conditionals or loops. Code chooses which templates to render and join,
  and passes the numbers and names they show. A placeholder may be a dotted
  path into nested maps, `{{money.base-name}}`; keys may be keywords or
  strings. A placeholder with no value throws, naming the template and the
  key, so a prompt never shows `{{home}}`.

  A file's one final newline is not part of the template (editors add one),
  so a template renders as the text it holds. Templates are read once and
  kept.

  Templates are looked up by audience (docs/plain-interface-design.md,
  section 6): :tools (agents acting with tool calls, the default), :plain
  (agents saying what they do) and :interpreter (the model that makes a
  :plain agent's calls). A world carries the audience it is rendered for
  (`for-audience`); a template is looked up under the audience's directory
  first (`plain/agent/preamble.md`), then at its present path
  (`agent/preamble.md`), each in the setting pack and then in the shared
  templates. With no variant written, every audience reads what :tools
  reads."
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [manor.settings :as settings]
            [manor.clock :as clock]))

(def ^:private placeholder #"\{\{([^{}]+)\}\}")

(defn- without-final-newline [s]
  (if (str/ends-with? s "\n") (subs s 0 (dec (count s))) s))

(def ^:private cache (atom {}))

(defn- shared-template
  "The text of the shared template at `path`, under prompts/ on the
  classpath, without its final newline, or nil if there's none. Kept once
  read, misses included."
  [path]
  (if (contains? @cache path)
    (get @cache path)
    (let [text (some-> (io/resource (str "prompts/" path)) slurp without-final-newline)]
      (swap! cache assoc path text)
      text)))

(defn template
  "The text of the shared template at `path`, under prompts/ on the
  classpath, without its final newline. Throws if there's none."
  [path]
  (or (shared-template path)
      (throw (ex-info (str "no prompt template " path) {:template path}))))

(def audiences
  "Who a prompt is for: :tools, an agent acting with tool calls; :plain, an
  agent saying in plain text what they do; :interpreter, the model that
  makes a :plain agent's tool calls."
  #{:tools :plain :interpreter})

(defn for-audience
  "`world` to render prompts for `audience` (one of `audiences`). Only
  rendering reads it: the world itself is unchanged, and :tools leaves no
  mark."
  [world audience]
  (assert (audiences audience) (str "unknown prompt audience " audience))
  (if (= :tools audience)
    (dissoc world ::audience)
    (assoc world ::audience audience)))

(defn audience
  "The audience `world` is rendered for: :tools unless `for-audience` said
  otherwise."
  [world]
  (get world ::audience :tools))

(defn- candidate-paths
  "Where to look for `path` for `audience`: under its directory first,
  then at the path itself."
  [audience path]
  (if (= :tools audience)
    [path]
    [(str (name audience) "/" path) path]))

(defn template-for
  "[found-path text] for `path` in `world`: for each of its audience's
  candidate paths in turn, the setting pack's override, then the shared
  template. So an audience's variant wins over a pack's override of the
  present text, which is written for another audience (the interpreter's
  preamble is not an agent's, whatever the pack says); a pack that wants
  its own variant writes it under the audience's directory too. Throws if
  there's none."
  [world path]
  (let [pack-prompts (:prompts (settings/pack world))]
    (or (some (fn [p] (when-let [text (or (get pack-prompts p) (shared-template p))] [p text]))
              (candidate-paths (audience world) path))
        (throw (ex-info (str "no prompt template " path) {:template path})))))

(defn- lookup
  "The value at dotted `key` in `params`, each step a keyword or a string
  key, or nil."
  [params key]
  (reduce (fn [m k]
            (let [v (when (map? m) (get m (keyword k) (get m k)))]
              (if (nil? v) (reduced nil) v)))
          params
          (str/split key #"\.")))

(defn fill
  "`text` with every `{{key}}` replaced by its value in `params`, as `str`
  makes it. `path` names the template in the error for a missing key."
  [path text params]
  (str/replace text placeholder
               (fn [[_ key]]
                 (let [key (str/trim key)
                       v (lookup params key)]
                   (when (nil? v)
                     (throw (ex-info (str "prompt template " path ": no value for {{" key "}}")
                                     {:template path :key key})))
                   (str v)))))

(defn render
  "Render for a world: the template for its audience (`for-audience`), its
  snapshotted pack overriding shared templates, filled with the setting
  parameters. Explicit params win. The shorter arities use England and
  :tools, for callers without a run (including old tooling). Only shared
  templates are cached; pack text is already held in state."
  ([path] (render {} path {}))
  ([path params] (render {} path params))
  ([world path params]
   (let [[found text] (template-for world path)]
     (fill found text (merge (settings/parameters world)
                             (into {} (map (fn [[k v]] [(if (string? k) (keyword k) k) v])) params))))))

(defn score-template
  "A decision model's score question from the template at `path`, rendered
  for `world` with `params`, as {:question :criteria}: lines beginning with
  `- ` are its levels, lowest first; the rest is the question. Throws when
  there is no question, or fewer than two levels, or not `levels` of them
  when that is given."
  ([world path params] (score-template world path params nil))
  ([world path params levels]
   (let [lines (str/split-lines (render world path params))
         level? #(str/starts-with? (str/triml %) "- ")
         question (str/trim (str/join "\n" (remove str/blank? (remove level? lines))))
         criteria (mapv #(str/trim (subs (str/triml %) 2)) (filter level? lines))]
     (when (or (str/blank? question) (< (count criteria) 2) (and levels (not= levels (count criteria))))
       (throw (ex-info (str "Bad decision template " path ": expected a question and "
                            (or levels "at least 2") " levels")
                       {:template path :question question :criteria criteria})))
     {:question question :criteria criteria})))

(def likelihood-levels
  "The likelihood levels of a 5-level likelihood score question, lowest
  first, in its template's order: `find`, `find-person` and uncovering."
  ["impossible" "unlikely" "even" "likely" "certain"])

(def likelihood-odds
  "The chance in 100 of each of `likelihood-levels`, for a seeded roll."
  (zipmap likelihood-levels [0 25 50 75 100]))

(defn most-probable-level
  "The level of `levels` (lowest first) that a decision model's `score`
  answer gives most probability to (its :probabilities, keyed by level
  index), or its score rounded when it has none, clamped to the levels. The
  most probable level, not the mean score rounded: a confident \"certain\"
  still spreads a little probability lower, which would otherwise pull it
  down."
  [levels {:keys [probabilities score]}]
  (let [index (if (seq probabilities)
                (parse-long (name (key (apply max-key val (sort-by key probabilities)))))
                (Math/round (double score)))]
    (nth levels (-> index (max 0) (min (dec (count levels)))))))

(defn doc
  "An action's per-world description, optionally with explicit parameters."
  ([path] (doc path {}))
  ([path params] (fn [world] (render world path params))))

(defn example-date
  "The run's start date, stable across requests: a format example, never
  the machine's current date."
  [world]
  (str (.toLocalDate (clock/time-of (:clock world) 1))))
