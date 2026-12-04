(ns manor.core.worldfile
  "World files: a scenario's starting world as EDN data instead of code.

    {:meta {:name \"Claudeworth Manor\"
            :start \"1904-10-15T08:00\"       ; the clock (manor.clock)       
            :minutes-per-round 30
            :writing-blank {:name \"Letter\" :desc \"A sheet of writing paper.\"} ; optional: what `write`
                                                    ;   makes (manor.judging.read)
            :weather {:source \"weather/northants-1950.edn\"  ; optional: the outdoor weather
                      :lat 52.3 :lon -0.9 :utc-offset \"+00:00\"}} ;   (manor.weather)
     :locations [{:id \"entrance-hall\" :name \"Entrance hall\" :desc \"...\"
                  :connects-to [\"study\" \"drawing-room\"]   ; next door: :travel 0
                  :aspects {:cleanliness \"dusty\"}          ; optional, see manor.core.items
                  :domain :house :floor :ground}            ; any other keys are kept
                 ...]
     :routes [[\"carriage-sweep\" \"village-green\" 1]       ; journeys, as in :space
              [\"cliff\" \"beach\" 1 :one-way]]
     :agents [{:name \"Hale\" :role :secretary :location \"study\"
               :inner {:mind \"the unanswered letter\"}      ; optional, see manor.core.inner
               :goals [\"Get the lease signed by Lady Day\"]  ; optional, see manor.core.goals
               :relations {\"albert\" [{:feeling \"wary\"        ; optional, by character id,
                                        :because \"Albert read your letters\"}]}  ;   see manor.core.relations
               :physical {:grasp {:level :impeded}}}       ; optional, see manor.core.physical,
              {:name \"Albert\" :role :footman :status :dead}] ;   as are :impediments and :died {:cause}
     :items [{:id \"pocket-watch\" :name \"Pocket watch\" :custodian \"Hale\"   ; optional, see manor.core.items
              :owner \"Hale\" :aspects {:state \"keeping good time\"} :desc \"...\"}]
     ...}                                                   ; anything else is the scenario's

  `:connects-to` is undirected: listing a neighbour on either side is enough.
  Calendar audiences stay explicit character IDs and are checked after cast
  creation by the engine; unlike item custodians they are not name-converted.
  Authored visits (:visits, see manor.features.visits/authored-events) name
  their guest and :known-to by character ID too, and are made and checked
  by the engine at a fresh run's start.
  Items name their :custodian (and an :owner who is an agent) by agent name;
  loading turns those into agent ids, and exporting turns them back.
  `load-world` reads and checks a file and returns the parts a scenario's
  :init needs. The file is a template: no run writes to it (`set-agent-keys`
  is for the REPL's roll-cast!, see manor.core.people). The engine keeps
  a copy of it in the run directory (world-start.edn) and writes the live map
  back in the same format (map.edn) whenever the map changes, see `export`."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [malli.core :as m]
            [malli.error :as me]
            [manor.clock :as clock]
            [manor.format :as fmt]
            [manor.core.between :as between]
            [manor.core.calendar :as calendar]
            [manor.core.goals :as goals]
            [manor.core.inner :as inner]
            [manor.core.items :as items]
            [manor.core.physical :as physical]
            [manor.core.relations :as relations]
            [manor.knowledge :as knowledge]
            [manor.settings :as settings]
            [manor.weather :as weather]
            [manor.world :as w]))

(def Location
  [:map
   [:id [:re #"^[a-z0-9][a-z0-9_-]*$"]]
   [:name [:string {:min 1}]]
   [:desc {:optional true} :string]
   [:aspects {:optional true} :any]          ; checked by `problems`, for a readable message
   [:connects-to {:optional true} [:vector :string]]
   [:hidden? {:optional true} :boolean]])

(def ModelSpec
  "An agent's own model calls (turns and conversation lines): a model id, or
  a map of the run's settings it replaces, each whole. :id is the model (the
  run's :model without it); :reasoning, :tool-choice and :max-tokens are sent
  as the run's are, and :cache-control as OpenRouter's top-level
  cache_control, for providers that cache only when asked (Anthropic; an
  anthropic-direct/ model caches anyway, and it replaces the default), and
  :provider as OpenRouter's provider routing object.
  Neither the id nor the combination is checked."
  [:or :string
   [:map {:closed true}
    [:id {:optional true} :string]
    [:reasoning {:optional true} [:map-of :keyword :any]]
    [:tool-choice {:optional true} :string]
    [:max-tokens {:optional true} pos-int?]
    [:cache-control {:optional true} [:map-of :keyword :any]]
    [:provider {:optional true} [:map-of :keyword :any]]]])

(def Agent
  "An agent of a world file. The trait keys (see manor.core.people) are optional;
  `roll-cast!` writes them. A :situation is shown only in their own prompt,
  and nothing rewrites it. Optional :special-instructions are shown only
  in their own prompt too, under their own heading (see manor.engine.prompt).
  An optional :appearance is public at a glance,
  and optional :aspects (see manor.core.items) say how they differ from it at
  the start. An optional :inner (see manor.core.inner) is how they are
  inside at the start, private like :situation, optional :goals (see
  manor.core.goals) the aims they start with, private too and theirs to
  change, and optional :relations
  (see manor.core.relations) how they feel toward others of the cast
  (by character id), oldest first. Optional :physical and
  :impediments, and :status :dead with an optional :died {:cause}, are their
  physical state at the start (see manor.core.physical). With :away? true
  they are spawned, then away (elsewhere, with no place) until something brings
  them back (visits). Starting dead takes precedence over :away?.
  An optional :purse is a non-negative integer in the setting's authored
  money unit; household scenarios turn it into a private account. An optional
  :model (ModelSpec) puts their own calls on another model or settings, and
  an optional :interface (:tools or :plain) overrides the run's for them
  (manor.engine.plain)."
  [:map
   [:name :string]
   [:role :keyword]
   [:location {:optional true} :string]
   [:away? {:optional true} :boolean]
   [:persona {:optional true} :string]
   [:model {:optional true} ModelSpec]
   [:interface {:optional true} [:enum :tools :plain]]
   [:situation {:optional true} :string]
   [:special-instructions {:optional true} :string]
   [:purse {:optional true} :any]          ; authored money; checked below for a readable message
   [:manner {:optional true} :string]
   [:appearance {:optional true} [:string {:min 1 :max 600}]]
   [:aspects {:optional true} :any]          ; checked by `problems`, for a readable message
   [:inner {:optional true} :any]            ; checked by `problems`, and its open keys when a run starts
   [:goals {:optional true} goals/Goals]
   [:relations {:optional true} :any]        ; checked by `problems`, and whom they name when a run starts
   [:physical {:optional true} :any]         ; checked by `problems`, for a readable message
   [:impediments {:optional true} :any]      ; checked by `problems`, for a readable message
   [:status {:optional true} [:enum :dead]]
   [:died {:optional true} physical/Died]
   [:sex {:optional true} [:enum :male :female]]
   [:temperament {:optional true}
    [:map-of [:enum :volatility :withdrawal :compassion :politeness :industriousness :orderliness
              :enthusiasm :assertiveness :openness :intellect]
     [:enum :low :medium :high]]]
   [:circumstances {:optional true} [:vector :string]]])

(def WorldFile
  [:map
   [:meta {:optional true} :map]
   [:locations [:vector {:min 1} Location]]
   [:routes {:optional true} [:vector [:vector :any]]]
   [:agents {:optional true} [:vector Agent]]
   [:items {:optional true} [:vector :map]]
   [:between {:optional true} [:vector :map]]
   [:calendar {:optional true} [:vector :map]]
   [:visits {:optional true} [:vector :map]]
   [:knowledge {:optional true} :any]])     ; checked by `knowledge-problems`, for a readable message

;; ---------------------------------------------------------------------------
;; Reading and checking

(defn- read-one
  "The one EDN form in `readable` (a file or a URL), named `source` in errors."
  [source readable]
  (try
    (with-open [reader (java.io.PushbackReader. (io/reader readable))]
      (let [form (edn/read {:eof ::eof} reader)]
        ;; A second form means the file has more than the one world map. Without
        ;; this check `edn/read-string` reads the first form and silently ignores
        ;; the rest, so a stray or missing bracket drops whole sections (:items,
        ;; :agents) and the file still looks as though it loaded.
        (when-not (= ::eof (edn/read {:eof ::eof} reader))
          (throw (ex-info "there is more than one form in the file; it must hold one world map"
                          {:source source})))
        form))
    (catch Exception e
      (throw (ex-info (str "world file " source " is not valid EDN: " (ex-message e)) {:source source} e)))))

(defn- jar-directory?
  "Whether classpath resource `url` is a directory inside a jar."
  [^java.net.URL url]
  (let [conn (.openConnection url)]
    (and (instance? java.net.JarURLConnection conn)
         (boolean (some-> ^java.net.JarURLConnection conn .getJarEntry .isDirectory)))))

(defn world-dir
  "The directory `source` names, a path or a classpath resource, if it names
  one: a world written as sub-files. Nil for a single file."
  [source]
  (let [f (io/file (str source))
        r (when-not (.exists f) (io/resource (str source)))]
    (cond
      (.isDirectory f) f
      (nil? r) nil
      (= "file" (.getProtocol r)) (let [d (io/file r)] (when (.isDirectory d) d))
      ;; The project runs from its source tree (deps.edn), never from a jar, so
      ;; listing a directory inside one isn't supported.
      (jar-directory? r) (throw (ex-info (str "world directory " source " is inside a jar; a world written as"
                                              " sub-files must be read from the filesystem")
                                         {:source source})))))

(defn dir-files
  "The sub-files of a world directory: its *.edn files, sorted by name."
  [dir]
  (vec (sort-by #(.getName ^java.io.File %)
                (filter #(and (.isFile ^java.io.File %) (str/ends-with? (.getName ^java.io.File %) ".edn"))
                        (.listFiles (io/file dir))))))

(defn join-problems
  "What stops `parts`, [file-name map] pairs, from being joined into one world
  map, as readable strings (empty if nothing): a file that isn't a map, a
  section written in two files that isn't a list or map in each, and the same
  key written in two files' maps."
  [parts]
  (let [maps (filter (comp map? second) parts)
        files #(str/join ", " (map first %))]
    (concat
     (when (empty? parts) ["the directory has no .edn files"])
     (for [[file m] parts :when (not (map? m))] (str file ": a sub-file must hold one map"))
     (for [k (distinct (mapcat (comp keys second) maps))
           :let [writers (filter #(contains? (second %) k) maps)
                 vs (map #(get (second %) k) writers)]
           :when (> (count writers) 1)
           p (cond
               (every? vector? vs) []
               (every? map? vs) (for [inner (distinct (mapcat keys vs))
                                      :let [in (filter #(contains? (get (second %) k) inner) writers)]
                                      :when (> (count in) 1)]
                                  (str (pr-str k) " " (pr-str inner) " is written in more than one file: " (files in)))
               :else [(str (pr-str k) " is written in more than one file (" (files writers)
                           "); only a list or a map can be split across files")])]
       p))))

(defn join-parts
  "One world map from `parts`, [file-name map] pairs in order: a section that
  is a list in each file is concatenated, a map merged. Check `join-problems` first."
  [parts]
  (apply merge-with (fn [a b] (if (and (vector? a) (vector? b)) (into a b) (merge a b)))
         (map second parts)))

(defn read-file
  "Read a world map from a file path, or else a classpath resource of that
  name. A directory (such as \"worlds/my-world/\") is a world written as
  sub-files: each of its *.edn files holds one map, and they are joined in
  name order (`join-parts`); what stops them joining throws, as a list."
  [source]
  (if-let [dir (world-dir source)]
    (let [parts (mapv (fn [^java.io.File f] [(.getName f) (read-one (str (io/file (str source) (.getName f))) f)])
                      (dir-files dir))]
      (when-let [ps (seq (join-problems parts))]
        (throw (ex-info (str "world directory " source " has problems:\n- " (str/join "\n- " ps)) {:problems (vec ps)})))
      (join-parts parts))
    (let [f (io/file (str source))
          r (when-not (.exists f) (io/resource (str source)))]
      (when-not (or (.exists f) r)
        (throw (ex-info (str "no world file " source " (looked for a file and a classpath resource)") {:source source})))
      (read-one source (or r f)))))

(defn ->clock
  "The clock from :meta, if the file sets a :start time."
  [{:keys [meta]}]
  (when (:start meta) (select-keys meta [:start :minutes-per-round])))

(defn- route-problems [known [from to travel one-way :as r]]
  (let [where (str "route " (pr-str r) ": ")]
    (cond
      (not (<= 3 (count r) 4)) [(str where "routes look like [from to rounds] or [from to rounds :one-way]")]
      :else (concat
             (for [id [from to] :when (not (known id))] (str where "unknown location " (pr-str id)))
             (when (= from to) [(str where "a route needs two different locations")])
             (when-not (nat-int? travel) [(str where "rounds must be a whole number, 0 or more")])
             (when (and (= 4 (count r)) (not= :one-way one-way)) [(str where "the fourth element can only be :one-way")])))))

(def Between
  "A record of what lies between two places (manor.core.between), as written
  in a world file: its own id, the two places' ids, and a name, description
  and aspects within the limits an item's have."
  [:map {:closed true}
   [:id [:re #"^[a-z0-9]+(-[a-z0-9]+)*$"]]
   [:places [:vector {:min 2 :max 2} :string]]
   [:name [:string {:min 1 :max items/max-name}]]
   [:desc [:string {:min 1 :max items/max-desc}]]
   [:aspects {:optional true} items/Aspects]])

(defn- between-problems
  "What's wrong with the file's :between records: each one's shape, an id
  that another record, a place, an item or a person (by the id their name
  gives) already has, and two places that are different and exist. The
  places need not be joined by a route (docs/between-design.md, 6.1)."
  [{:keys [locations items agents] :as wf} known]
  (let [records (:between wf)
        ;; the engine spawns the GM as a person too, with the id "gm"
        taken (merge (zipmap (cons "gm" (map (comp fmt/slug :name) agents)) (repeat "a person"))
                     (zipmap (keep :id items) (repeat "an item"))
                     (zipmap (map :id locations) (repeat "a place")))]
    (concat
     (for [[id n] (frequencies (keep :id records)) :when (> n 1)]
       (str "between " (pr-str id) " is defined " n " times"))
     (mapcat
      (fn [{:keys [id places aspects] :as rec}]
        (let [where (str "between " (pr-str (or id (:name rec))) ": ")]
          (if-let [e (m/explain Between rec)]
            [(str where (pr-str (me/humanize e)))]
            (concat
             (when-let [what (taken id)] [(str where "the id is also " what "'s; give it an id of its own")])
             (for [place places :when (not (known place))] (str where "unknown location " (pr-str place)))
             (when (apply = places) [(str where ":places needs two different locations")])
             (some->> (items/container-aspects-problem "it" aspects) (str where) vector)))))
      records))))

(def subject-kinds
  "The kinds of hidden thing a world file may write (manor.knowledge): a
  subject is [kind id]."
  #{:location :item})

(defn- marked-hidden
  "The subjects `wf` marks :hidden?: its locations and its items."
  [wf]
  (set (concat (for [l (:locations wf) :when (:hidden? l)] [:location (:id l)])
               (for [it (:items wf) :when (:hidden? it)] [:item (:id it)]))))

(defn- knowledge-problems
  "What's wrong with the file's :knowledge, a map from a person's name to
  the subjects they know at the start: each name is an agent of the file,
  and each subject a [kind id] of a known kind that the file has and marks
  :hidden? (knowing what isn't hidden is a mistake in the file)."
  [{:keys [knowledge agents locations items] :as wf}]
  (when (contains? wf :knowledge)
    (if-not (and (map? knowledge) (every? string? (keys knowledge)) (every? vector? (vals knowledge)))
      [":knowledge must map a person's name to a vector of subjects, such as {\"Ada\" [[:location \"priest-hole\"]]}"]
      (let [names (set (map :name agents))
            exists {:location (set (map :id locations)) :item (set (keep :id items))}
            hidden (marked-hidden wf)]
        (concat
         (for [n (keys knowledge) :when (not (names n))]
           (str ":knowledge " (pr-str n) ": not an agent of the file"))
         (for [[n subjects] knowledge
               s subjects
               :let [[kind id] (when (vector? s) s)
                     where (str ":knowledge " (pr-str n) ": " (pr-str s) " ")
                     p (cond
                         (not (and (vector? s) (= 2 (count s)) (subject-kinds kind) (string? id)))
                         (str "is not a subject: write [kind id], kind one of "
                              (str/join " " (sort subject-kinds)))
                         (not (contains? (exists kind) id)) (str "names an unknown " (name kind))
                         (not (hidden s)) "is not marked :hidden?: everyone knows of it")]
               :when p]
           (str where p)))))))

(defn problems
  "Everything wrong with a world file, as readable strings (empty if fine)."
  [wf]
  (if-let [e (m/explain WorldFile wf)]
    [(str "malformed: " (pr-str (me/humanize e)))]
    (let [ids (map :id (:locations wf))
          known (set ids)]
      (vec (concat
            (for [[id n] (frequencies ids) :when (> n 1)]
              (str "location " (pr-str id) " is defined " n " times"))
            (for [{:keys [id connects-to]} (:locations wf)
                  to connects-to
                  :when (or (not (known to)) (= to id))]
              (str "location " (pr-str id) ": :connects-to "
                   (if (= to id) "names the location itself" (str "names unknown location " (pr-str to)))))
            (for [{:keys [id] :as loc} (:locations wf)
                  :when (contains? loc :aspects)
                  :let [e (m/explain items/Aspects (:aspects loc))]
                  :when e]
              (str "location " (pr-str id) ": " (pr-str {:aspects (me/humanize e)})))
            (for [{:keys [id aspects]} (:locations wf)
                  :let [p (items/container-aspects-problem "a place" aspects)]
                  :when p]
              (str "location " (pr-str id) ": " p))
            (for [{:keys [name aspects]} (:agents wf)
                  :let [p (items/container-aspects-problem "a person" aspects)]
                  :when p]
              (str "agent " (pr-str name) ": " p))
            (mapcat #(route-problems known %) (:routes wf))
            (for [{:keys [name location]} (:agents wf)
                  :when (and location (not (known location)))]
              (str "agent " (pr-str name) ": unknown location " (pr-str location)))
            (for [{:keys [name] :as a} (:agents wf)
                  :when (and (contains? a :purse) (not (nat-int? (:purse a))))]
              (str "agent " (pr-str name) ": :purse must be non-negative integer "
                   (get-in (settings/for-worldfile wf) [:money :authored-name])))
            (for [{:keys [name] :as a} (:agents wf)
                  :when (contains? a :aspects)
                  :let [p (items/aspects-problem (:aspects a))]
                  :when p]
              (str "agent " (pr-str name) ": " p))
            (for [{:keys [name] :as a} (:agents wf)
                  :when (contains? a :inner)
                  :let [p (inner/shape-problem (:inner a))]
                  :when p]
              (str "agent " (pr-str name) ": " p))
            (for [{:keys [name] :as a} (:agents wf)
                  :when (contains? a :relations)
                  :let [p (relations/shape-problem (:relations a))]
                  :when p]
              (str "agent " (pr-str name) ": " p))
            (for [{:keys [name] :as a} (:agents wf)
                  p [(when (contains? a :physical) (physical/shape-problem (:physical a)))
                     (when (contains? a :impediments) (items/impediments-problem (:impediments a)))
                     (when (and (:died a) (not= :dead (:status a))) ":died needs :status :dead")]
                  :when p]
              (str "agent " (pr-str name) ": " p))
            (when-let [c (->clock wf)] (map #(str ":meta clock: " %) (clock/problems c)))
            (when (contains? (:meta wf) :weather)
              (map #(str ":meta " %) (weather/problems (get-in wf [:meta :weather]))))
            (when-let [blank (get-in wf [:meta :writing-blank])]
              (some->> (items/writing-blank-problem blank) (str ":meta ") vector))
            (items/problems (:items wf) {:places known :holders (set (map :name (:agents wf)))})
            (between-problems wf known)
            (knowledge-problems wf))))))

(defn ->space
  "The :space for a scenario's :init: locations (without :connects-to) and
  routes, with each :connects-to pair as a :travel 0 route, and the
  :between records if the file has any (manor.core.between)."
  [{:keys [locations routes between]}]
  (cond-> {:locations (mapv #(dissoc % :connects-to) locations)
           :routes (concat (distinct (for [{:keys [id connects-to]} locations
                                           to connects-to]
                                       (conj (vec (sort [id to])) 0)))
                           routes)}
    (seq between) (assoc :between between)))

(defn ->items
  "The file's items for a scenario's :init: a :custodian, an :owner that
  names an agent of the file, and a :waiting marker's :for and :keeper
  become agent ids. Other owners (\"household\") are kept as they are."
  [{:keys [agents] :as wf}]
  (let [ids (into {} (map (juxt :name (comp fmt/slug :name))) agents)]
    (mapv (fn [it]
            (cond-> it
              (:custodian it) (update :custodian ids)
              (contains? ids (:owner it)) (update :owner ids)
              (:waiting it) (update :waiting #(-> % (update :for ids) (update :keeper ids)))))
          (:items wf))))

(defn ->knowledge
  "The file's :knowledge for a scenario's :init: each person's name as the
  agent id it gives, {agent-id [subject ...]}."
  [wf]
  (into {} (map (fn [[n subjects]] [(fmt/slug n) subjects])) (:knowledge wf)))

(defn load-world
  "Read and check a world file (a path, or a classpath resource such as
  \"worlds/claudeworth.edn\"). Throws with a list of problems if it is
  wrong. Returns {:space :clock :agents :items :calendar :visits :knowledge :world-file};
  all but the last are ready for a scenario's :init (:clock, :agents, :items, :calendar,
  :visits and :knowledge only if the file has them), and :world-file is the data as read
  (the scenario reads its own sections from it; the engine saves a copy). Locations and
  items keep their :hidden?, which the engine turns into events at the start."
  [source]
  (let [wf (read-file source)]
    (when-let [ps (seq (problems wf))]
      (throw (ex-info (str "world file " source " has problems:\n- " (str/join "\n- " ps)) {:problems (vec ps)})))
    (cond-> {:space (->space wf) :world-file wf}
      (->clock wf) (assoc :clock (->clock wf))
      (:agents wf) (assoc :agents (:agents wf))
      (:items wf) (assoc :items (->items wf))
      (:calendar wf) (assoc :calendar (:calendar wf))
      (:visits wf) (assoc :visits (:visits wf))
      (seq (:knowledge wf)) (assoc :knowledge (->knowledge wf)))))

;; ---------------------------------------------------------------------------
;; Exporting the live map

(defn- export-routes
  "Journeys (and one-way routes) of the live map, as route vectors. Routes
  that were in `start` keep their place and direction; new ones follow."
  [routes start two-way?]
  (let [route-key (fn [a b two?] (if two? #{a b} [a b]))
        orig (into {} (map-indexed (fn [i [from to _ one-way]]
                                     [(route-key from to (not= :one-way one-way)) [i from to]])
                                   (:routes start)))
        current (for [[a tos] (sort-by key routes)
                      [b r] (sort-by key tos)
                      :when (:open? r)
                      :let [two? (two-way? a b)]
                      :when (not (and two? (or (zero? (:travel r)) (pos? (compare a b)))))]
                  (let [[i from to] (get orig (route-key a b two?) [Long/MAX_VALUE a b])]
                    [i (if two? [from to (:travel r)] [from to (:travel r) :one-way])]))]
    (mapv second (sort-by first current))))

(defn- export-items
  "The live items, in `start`'s order with new ones after, custodians and agent
  owners as names again, and without :touched or :waiting (their rounds are
  the run's, not the map's)."
  [world start]
  (let [agent-name #(:name (w/agent world %))
        live (into {} (map (juxt :id identity)) (items/all world))
        orig (map :id (:items start))
        order (concat (filter live orig) (sort (remove (set orig) (keys live))))]
    (vec (for [id order
               :let [it (live id)]]
           (cond-> (dissoc it :touched :waiting)
             (:custodian it) (update :custodian #(or (agent-name %) %))
             (agent-name (:owner it)) (update :owner agent-name)
             (knowledge/hidden? world [:item id]) (assoc :hidden? true))))))

(defn- export-agents
  "`start`'s agents, each with the live :aspects, :inner, :goals, :impediments,
  :relations (feelings and reasons only, see relations/exported) and
  :physical (levels and causes) of the agent of that name, or none if they
  have none now, and dead if they've died. People who came during the run
  aren't added, and nor are relations toward them."
  [world start]
  (let [cast (map (comp fmt/slug :name) (:agents start))]
    (mapv (fn [{agent-name :name :as a}]
            (let [live (w/agent world (fmt/slug agent-name))
                  physical (some-> (:physical live) (update-vals #(select-keys % [:level :cause])))
                  related (not-empty (relations/exported (select-keys (:relations live) cast)))]
              (cond-> (reduce (fn [a k] (if-let [v (get live k)] (assoc a k v) (dissoc a k)))
                              (dissoc a :physical :relations) [:aspects :inner :goals :impediments])
                physical (assoc :physical physical)
                related (assoc :relations related)
                (= :dead (:status live)) (assoc :status :dead :died (select-keys (:died live) [:cause])))))
          (:agents start))))

(defn- export-between
  "The live :between records, in `start`'s order with new ones after."
  [world start]
  (let [orig (map :id (:between start))
        live (into {} (map (juxt :id identity)) (between/all world))]
    (mapv live (concat (filter live orig) (sort (remove (set orig) (keys live)))))))

(defn- export-knowledge
  "What `start`'s people know now of the hidden subjects that are in the
  world: {name [subject ...]}, only entries that hold the subject's current
  revision. People who came during the run aren't exported, so neither is
  what they know."
  [world start]
  (into {}
        (for [{agent-name :name} (:agents start)
              :let [id (fmt/slug agent-name)
                    subjects (sort (for [[subject revision] (get-in world [:known id])
                                         :when (and (= revision (knowledge/revision world subject))
                                                    (case (first subject)
                                                      :location (get-in world [:space :locations (second subject)])
                                                      :item (items/item world (second subject))
                                                      false))]
                                     subject))]
              :when (seq subjects)]
          [agent-name (vec subjects)])))

(defn export
  "The world file `start` with its :locations and :routes replaced by the
  live world's map, its :between by the live records if there are any,
  its :items by the live items if the world has items,
  and its agents' :aspects, :inner, :goals, :relations and physical state by theirs now, without :visits.
  Hidden places and items are marked :hidden? and :knowledge is what the
  file's people know of them now (`export-knowledge`).
  Locations, routes and items keep their original order; new ones follow.
  Closed routes are left out."
  [world start]
  (let [locs (get-in world [:space :locations])
        routes (get-in world [:space :routes])
        orig (map :id (:locations start))
        order (concat (filter locs orig) (sort (remove (set orig) (keys locs))))
        travel (fn [a b] (let [r (get-in routes [a b])] (when (:open? r) (:travel r))))
        two-way? (fn [a b] (and (travel a b) (= (travel a b) (travel b a))))
        connects (fn [id] (vec (sort (for [[to r] (get routes id)
                                           :when (and (= 0 (:travel r)) (two-way? id to))]
                                       to))))
        known (export-knowledge world start)]
    ;; Authored :visits were made at the start and live on in [:state :visits], which isn't exported.
    (cond-> (assoc (dissoc start :visits :knowledge)
                   :locations (vec (for [id order
                                         :let [c (connects id)]]
                                     (cond-> (get locs id)
                                       (seq c) (assoc :connects-to c)
                                       (knowledge/hidden? world [:location id]) (assoc :hidden? true))))
                   :routes (export-routes routes start two-way?))
      (seq (between/all world)) (assoc :between (export-between world start))
      (items/enabled? world) (assoc :items (export-items world start))
      (seq known) (assoc :knowledge known)
      ;; Entries a mechanic manages (visits) belong to records that aren't exported.
      (:calendar world) (assoc :calendar (vec (remove :managed-by (calendar/export-entries world))))
      (:agents start) (assoc :agents (export-agents world start)))))

;; ---------------------------------------------------------------------------
;; Editing a world file's text in place, so its comments and layout survive

(defn- skip-blank
  "The index of the next form at or after `i`: past whitespace, commas and comments."
  [^String s i]
  (loop [i i]
    (cond
      (>= i (count s)) i
      (or (Character/isWhitespace (.charAt s i)) (= \, (.charAt s i))) (recur (inc i))
      (= \; (.charAt s i)) (recur (let [j (.indexOf s "\n" (int i))] (if (neg? j) (count s) j)))
      :else i)))

(def ^:private closing #{\} \] \)})

(defn- form-end
  "The index just past the form that starts at `i`: a string, a collection
  (whose strings and comments are skipped) or a token."
  [^String s i]
  (let [c (.charAt s i)]
    (cond
      (= c \") (loop [j (inc i)]
                 (case (.charAt s j) \\ (recur (+ j 2)) \" (inc j) (recur (inc j))))
      (= c \#) (form-end s (inc i))
      (#{\{ \[ \(} c) (loop [j (skip-blank s (inc i))]
                       (if (closing (.charAt s j)) (inc j) (recur (skip-blank s (form-end s j)))))
      :else (loop [j i]
              (if (or (= j (count s))
                      (let [d (.charAt s j)]
                        (or (Character/isWhitespace d) (closing d) (#{\, \; \" \{ \[ \(} d))))
                j
                (recur (inc j)))))))

(defn- children
  "[start end] of each form in the collection whose opening bracket is at `open`."
  [^String s open]
  (loop [i (skip-blank s (inc open)), acc []]
    (if (closing (.charAt s i))
      acc
      (let [j (form-end s i)] (recur (skip-blank s j) (conj acc [i j]))))))

(defn- entries
  "[[key-start key-end] [value-start value-end]] for each entry of the map at `open`."
  [s open]
  (partition 2 (children s open)))

(defn- agent-open
  "Where the map of the agent called `agent-name` starts in world file text `s`."
  [^String s agent-name]
  (let [[_ [agents-open]] (first (filter (fn [[[a b]]] (= ":agents" (subs s a b))) (entries s (skip-blank s 0))))]
    (or (when agents-open
          (ffirst (filter (fn [[a b]] (= agent-name (:name (edn/read-string (subs s a b)))))
                          (children s agents-open))))
        (throw (ex-info (str "no agent called " agent-name " in the world file") {:agent agent-name})))))

(defn- value-str
  "`v` as EDN, with a map's entries on one line and no commas."
  [v]
  (if (map? v)
    (str "{" (str/join " " (for [[k x] v] (str (pr-str k) " " (pr-str x)))) "}")
    (pr-str v)))

(defn- set-agent-key
  "Set one key of an agent: replace its value where it stands, or else add it
  on a line of its own after the key `after` (or the agent's last key)."
  [^String s open after k v]
  (let [es (entries s open)
        entry (fn [k] (first (filter (fn [[[a b]]] (= (pr-str k) (subs s a b))) es)))]
    (if-let [[_ [a b]] (entry k)]
      (str (subs s 0 a) (value-str v) (subs s b))
      (let [[[key-start] [_ value-end]] (or (entry after) (last es))
            line-start #(inc (.lastIndexOf s "\n" (int %)))
            indent (if (= (line-start key-start) (line-start open))
                     (inc (- open (line-start open)))
                     (- key-start (line-start key-start)))]
        (str (subs s 0 value-end) "\n" (apply str (repeat indent \space))
             (pr-str k) " " (value-str v) (subs s value-end))))))

(defn remove-agent-keys
  "World file text with the named agent's keys removed, leaving other data
  and comments untouched. Whole entry lines are removed when possible."
  [s agent-name ks]
  (if (empty? ks)
    s
    (let [open (agent-open s agent-name)]
      (reduce
       (fn [^String s k]
         (if-let [[[a _] [_ b]] (first (filter (fn [[[a b]]] (= (pr-str k) (subs s a b)))
                                              (entries s open)))]
           (let [line-start (inc (.lastIndexOf s "\n" (int a)))
                 newline (.indexOf s "\n" (int b))
                 line-end (if (neg? newline) (count s) newline)
                 own-line? (and (str/blank? (subs s line-start a))
                                (str/blank? (subs s b line-end)))]
             (str (subs s 0 (if own-line? line-start a))
                  (subs s (if own-line? (min (count s) (inc line-end)) b))))
           s))
       s ks))))

(defn set-agent-keys
  "World file text `s` with the agent called `agent-name` given each [key
  value] of `kvs`. A key the agent has keeps its place; new keys go on lines
  of their own after its :persona (or its last key), in the order given.
  Everything else in the text, comments and layout included, is untouched."
  [s agent-name kvs]
  ;; Edits are inside this map, so its opening offset stays valid. Locate it
  ;; once, rather than rescanning the whole world several times for every key.
  (if (empty? kvs)
    s
    (let [open (agent-open s agent-name)
          original (edn/read-string (subs s open (form-end s open)))]
      (first (reduce (fn [[s after present] [k v]]
                       [(set-agent-key s open after k v)
                        (if (contains? present k) after k)
                        (conj present k)])
                     [s :persona (set (keys original))]
                     kvs)))))

(defn edit-agent-text
  "`texts`, a map of world file texts (a single file's, or each sub-file's of
  a directory) with `f` applied to the one whose :agents holds the agent
  called `agent-name`, as (f text agent-name). The others are untouched."
  [texts agent-name f]
  (let [holds? (fn [s] (some #(= agent-name (:name %)) (:agents (edn/read-string s))))
        k (or (some (fn [[k s]] (when (holds? s) k)) texts)
              (throw (ex-info (str "no agent called " agent-name " in the world file") {:agent agent-name})))]
    (update texts k f agent-name)))

(defn ->edn-string
  "Serialize a world file as EDN. Generated files have no formatting contract."
  [wf]
  (binding [*print-length* nil *print-level* nil *print-meta* false
            *print-readably* true *print-namespace-maps* false]
    (str (pr-str wf) "\n")))
