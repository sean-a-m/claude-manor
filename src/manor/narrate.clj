(ns manor.narrate
  "Narrative is a view of state: each event type can describe itself as a
  line of text. Agents see these lines for the events visible to them.
  Scenarios add `(defmethod manor.narrate/describe :my/event ...)`."
  (:require [clojure.string :as str]
            [manor.clock :as clock]
            [manor.prompts :as prompts]
            [manor.settings :as settings]))

(defmulti describe
  "One line of text for `event`. `names` maps agent id -> display name."
  (fn [event _names] (:type event)))

(defn who
  "Display name of an agent id."
  [names id]
  (get names id id))

(defn kw-str [k] (if (keyword? k) (subs (str k) 1) (str k)))

(defn place
  "Display name of a location id (names maps [:loc id] -> name)."
  [names loc-id]
  (get names [:loc loc-id] loc-id))

(defn at
  "When `round` starts, as a short time (\"09:30\", or \"Sun 07:00\" on another day)."
  [names round]
  (clock/short-label (get names [:clock]) round (get names [:today])))

(defn render
  "The prompt template at `path` (manor.prompts), filled from `params`, for
  a narrated line: the run's setting pack's text if it replaces it (names
  holds the pack's prompts under [:prompts]), else the shared one."
  [names path params]
  (prompts/fill path (or (get-in names [[:prompts] path]) (prompts/template path)) params))

(defmethod describe :default [{:keys [type actor data]} names]
  (str (when actor (str (who names actor) ": ")) (name type)
       (when (seq data) (str " " (pr-str data)))))

(defmethod describe :round/started [{:keys [data]} _] (str "--- Round " (:round data) " begins ---"))
(defmethod describe :round/ended [{:keys [data]} _] (str "--- Round " (:round data) " ends ---"))

(defmethod describe :adjudication/failed [{:keys [data]} _]
  (str "Adjudication " (:task data) " for " (:caller data) " failed: " (:reason data)))

(defmethod describe :world/initialized [{:keys [data]} _]
  (str "The world is created (scenario " (name (:scenario data)) ", seed " (:seed data) ")."))

(defmethod describe :agent/spawned [{:keys [data]} _]
  (let [a (:agent data)]
    (str (:name a) " (" (name (:role a)) ") joins.")))

(defmethod describe :agent/retired [{:keys [data]} names]
  (str (who names (:id data)) " leaves"
       (when-let [r (:reason data)] (str ": " r)) "."))

(defmethod describe :agent/updated [{:keys [data]} names]
  (str (who names (:id data)) " updated: " (pr-str (:changes data))))

(defn muffled
  "After a speaker's own words, when their speech was impeded (:muffled in
  its data, see manor.core.physical/spoken): what the others heard."
  [data]
  (when (:muffled data) " (only muffled noises come out)"))

(defmethod describe :agent/said [{:keys [actor data]} names]
  (str (who names actor) (when-let [at (:at data)] (str " (" (place names at) ")"))
       " says: \"" (:text data) "\"" (muffled data)))

(defn- with-whom
  "\" with Emily\" for someone who goes along with the person they follow
  (:with, see manor.core.custody), else \"\"."
  [names data]
  (if-let [custodian (:with data)] (str " with " (who names custodian)) ""))

(defn- taken-move
  "The line for someone taken along (:as :taken, :carried or :body, see
  manor.core.custody): \"Constable Rudge takes Hale to the yard.\",
  from the template custody/moved-<as>.md or departed-<as>.md."
  [names actor {:keys [as with from to arrives]} departed?]
  (render names (str "custody/" (if departed? "departed-" "moved-") (name as) ".md")
          {:person (who names actor) :custodian (who names with)
           :from (place names from) :to (place names to)
           :arrives (if departed? (at names arrives) "")}))

(defmethod describe :agent/moved [{:keys [actor data]} names]
  (if (:as data)
    (taken-move names actor data false)
    (str (who names actor) " goes" (with-whom names data) " from " (place names (:from data))
         " to " (place names (:to data)) ".")))

(defmethod describe :agent/departed [{:keys [actor data]} names]
  (if (:as data)
    (taken-move names actor data true)
    (str (who names actor) " leaves " (place names (:from data)) (with-whom names data) " for " (place names (:to data))
         " (arriving " (at names (:arrives data)) ").")))

(defmethod describe :agent/occupied [{:keys [actor data]} names]
  (str (who names actor) " is " (:activity data)
       (when (:until data) (str " until " (at names (:until data)))) "."))

(defmethod describe :agent/interrupted [{:keys [actor data]} names]
  (str (who names (:by data)) " interrupts " (who names actor) " (" (:activity data) ")."))

(defmethod describe :agent/resumed [{:keys [actor data]} names]
  (str (who names actor) " carries on (" (:activity data)
       (when (:until data) (str ", until " (at names (:until data)))) ")."))

(defmethod describe :agent/freed [{:keys [actor data]} names]
  (str (who names actor) " is no longer " (:activity data)
       (when-let [by (:by data)] (str " (interrupted by " (who names by) ")")) "."))

(defmethod describe :agent/arrived [{:keys [actor data]} names]
  (str (who names actor) " arrives at " (place names (:to data)) " from " (place names (:from data)) "."))

(defmethod describe :agent/placed [{:keys [data]} names]
  (str (who names (:id data)) " is placed at " (place names (:to data)) "."))

(defmethod describe :space/location-added [{:keys [data]} _]
  (str "New location: " (get-in data [:location :name]) " (" (get-in data [:location :id]) ")."))

(defmethod describe :space/route-opened [{:keys [data]} names]
  (str "Route open: " (place names (:from data)) (if (:one-way? data) " -> " " <-> ") (place names (:to data))
       (if (zero? (:travel data))
         " (next door)."
         (str " (" (:travel data) " round" (when (not= 1 (:travel data)) "s") ")."))))

(defmethod describe :space/route-closed [{:keys [data]} names]
  (str "Route closed: " (place names (:from data)) (if (:one-way? data) " -> " " <-> ") (place names (:to data)) "."))

(defmethod describe :agent/whispered [{:keys [actor data]} names]
  (str (who names actor) " whispers to " (who names (:to data)) ": \"" (:text data) "\"" (muffled data)))

(defmethod describe :agent/noted [{:keys [actor data]} names]
  (str (who names actor) " notes privately: " (:text data)))

(defmethod describe :agent/passed [{:keys [actor]} names]
  (str (who names actor) " waits."))

(defmethod describe :gm/requested [{:keys [actor data]} names]
  (str (who names actor) " prays: \"" (:text data) "\""))

(defmethod describe :gm/announced [{:keys [data]} _]
  (str "Announcement: " (:text data)))

(defmethod describe :gm/called [{:keys [data]} _]
  (str "The game master is called (" (str/join "; " (:reasons data)) ")."))

(defmethod describe :gm/intervened [_ _]
  "The game master finishes intervening.")

(defn- subject-name
  "A hidden-knowledge subject (manor.knowledge) as a name: [:location id] or
  [:item id] by its display name, else its id."
  [names [kind id]]
  (case kind
    :location (place names id)
    (get names [kind id] id)))

;; The knowledge events are narrated here, not in manor.knowledge, which
;; this namespace is to require.
(defmethod describe :knowledge/hidden [{:keys [id data]} names]
  (str (kw-str (first (:subject data))) " " (subject-name names (:subject data))
       " is hidden (revision " id ")."))

(defmethod describe :knowledge/learned [{:keys [data]} names]
  (str (who names (:agent data)) " learns of " (kw-str (first (:subject data))) " "
       (subject-name names (:subject data)) " (revision " (:revision data) ")."))

(defmethod describe :action/rejected [{:keys [actor data]} names]
  (str (who names actor) "'s action " (:action data) " was rejected: " (:reason data)))

(defmethod describe :action/forfeited [{:keys [actor data]} names]
  (str (who names actor) " forfeits the turn: " (:reason data)))

(defmethod describe :bridge/called [{:keys [actor data]} names]
  (str (if actor (who names actor) "The world") " consulted " (kw-str (:bridge data))
       (if (:error data) (str " (error: " (:error data) ")") ".")))

(defmethod describe :bridge/requested [{:keys [actor data]} names]
  (str (who names actor) " requested " (kw-str (:bridge data)) " (awaiting operator approval, " (:req-id data) ")."))

(defmethod describe :bridge/approved [{:keys [data]} _] (str "Operator approved " (:req-id data) "."))
(defmethod describe :bridge/denied [{:keys [data]} _] (str "Operator denied " (:req-id data) "."))

(defmethod describe :bridge/completed [{:keys [data]} _]
  (str (kw-str (:bridge data)) " " (:req-id data)
       (if (:error data) (str " failed: " (:error data)) " completed.")))

(defmethod describe :run/pause-requested [{:keys [data]} _] (str "Pause requested: " (:reason data)))
(defmethod describe :run/paused [{:keys [data]} _] (str "Run paused: " (str/join "; " (:reasons data))))

(defmethod describe :llm/usage [{:keys [data]} _]
  (format "LLM call for %s: %d+%d tokens, $%.5f" (:agent data)
          (or (:prompt-tokens data) 0) (or (:completion-tokens data) 0) (double (or (:cost data) 0))))

(defn- item-names
  "Item id -> name as [:item id] keys, gone items included. Read from the
  world's own keys: the items mechanic requires this namespace."
  [world]
  (into {} (map (fn [[id item-name]] [[:item id] item-name]))
        (concat (map (fn [[id fate]] [id (:name fate)]) (:items-gone world))
                (map (juxt :id :name) (sort-by :id (vals (:items world)))))))

(def ^:private unknown
  "For each kind of hidden subject (manor.knowledge): its key in `names`
  and the template of the neutral phrase that stands for it there."
  {:location {:key :loc :template "knowledge/unknown-place.md"}
   :item {:key :item :template "knowledge/unknown-thing.md"}})

(defn- concealed-names
  "A neutral phrase for each subject a projection concealed
  (manor.knowledge/world-for records them under :concealed), by its key in
  `names`, so a line about it reads \"somewhere you don't know of\", never
  its name or id."
  [world]
  (into {} (for [[kind id] (:concealed world)
                 :let [{:keys [key template]} (unknown kind)]
                 :when key]
             [[key id] (prompts/render world template {})])))

(defn names
  "Display names: agent id -> name, [:loc id] -> location name,
  [:item id] -> item name, [:between id] -> a between record's name, [:money] -> the currency spec, and [:clock] and
  [:today] (the current round), for `at`. Built from a person's projection
  (manor.knowledge/world-for), what it concealed is named by a neutral
  phrase instead (`concealed-names`)."
  [world]
  (merge (into {} (map (juxt key (comp :name val))) (:agents world))
         (into {} (map (fn [[id l]] [[:loc id] (:name l)])) (get-in world [:space :locations]))
         (item-names world)
         (concealed-names world)
         (into {} (map (fn [[id rec]] [[:between id] (:name rec)])) (get-in world [:space :between]))
         {[:money] (:money (settings/pack world))
          [:prompts] (:prompts (settings/pack world))
          [:clock] (:clock world)
          [:today] (:round world)}))
