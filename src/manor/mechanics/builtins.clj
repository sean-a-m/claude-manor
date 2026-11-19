(ns manor.mechanics.builtins
  "Actions every scenario gets. Scenarios can override any of them by name.
  Adding agents is manor.mechanics.spawn; being busy, asleep or out of play
  is manor.mechanics.occupation."
  (:require [manor.mechanics.occupation :as occupation]
            [manor.mechanics.physical :as physical]
            [manor.mechanics.space :as space]
            [manor.mechanics.spawn :as spawn]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(defn- active-ids [world] (set (map :id (w/active-agents world))))

(defmethod w/perceived-by :agent/said [_] :hearing)
(defmethod w/perceived-by :agent/whispered [_] :hearing)

(def speech-limit
  "The length `say` and `whisper` tell models to keep to. Their schemas allow
  up to 1500 characters, as slack, and advise longer texts down to this."
  1000)

(def ^:private speech [:string {:min 1 :max 1500 :advised-max speech-limit}])

(def note-limit
  "The length `note` tells models to keep to. Its schema allows up to 500
  characters, as slack, and advises longer notes down to this."
  400)

(defn agent-actions []
  [{:name :carry-on
    :kind :final :roles :all
    :doc (prompts/doc "docs/builtins/carry-on.md")
    :available? (fn [world actor] (some? (:interrupted-by (w/busy world actor))))
    :valid? (fn [world actor _]
              (when-not (:interrupted-by (w/busy world actor)) "you are not interrupted"))
    :effect (fn [world actor _] [(occupation/resume world actor)])}

   {:name :pass
    :doc (prompts/doc "docs/builtins/pass.md")
    :effect (fn [_ _ _] [{:type :agent/passed :visible-to :all}])}

   {:name :note
    :kind :free
    :doc (prompts/doc "docs/builtins/note.md" {:note-limit note-limit})
    :args [:map [:text [:string {:min 1 :max 500 :advised-max note-limit}]]]
    :effect (fn [_ actor {:keys [text]}]
              [{:type :agent/noted :data {:text text} :visible-to #{actor}}])}

   {:name :say
    :kind :free :per-turn 1 :limit-key :speech
    :doc (prompts/doc "docs/builtins/say.md" {:speech-limit speech-limit})
    :args [:map [:text speech]]
    :available? (fn [world actor] (physical/can? world actor :speech))
    :valid? (fn [world actor _] (physical/speech-reason world actor))
    :effect (fn [world actor {:keys [text]}]
              (physical/spoken world actor :speech
                               {:type :agent/said :data {:text text :at (space/location-of world actor)}
                                :visible-to (space/here world actor)}))}

   {:name :whisper
    :kind :free :per-turn 1 :limit-key :speech
    :doc (prompts/doc "docs/builtins/whisper.md" {:speech-limit speech-limit})
    :args [:map [:to :string] [:text speech]]
    :available? (fn [world actor] (physical/can? world actor :speech))
    :valid? (fn [world actor {:keys [to]}]
              (or (physical/speech-reason world actor)
                  (cond (= to actor) "you cannot whisper to yourself"
                        (not (contains? (active-ids world) to)) (str "no active participant with id " to)
                        (and (space/location-of world actor) (not (space/together? world actor to)))
                        (str to " is not here")
                        :else (physical/hearing-reason world to))))
    :effect (fn [world actor {:keys [to text]}]
              (physical/spoken world actor :whisper
                               {:type :agent/whispered :data {:to to :text text} :visible-to #{actor to}}))}

   {:name :pray
    :kind :free
    :doc (prompts/doc "docs/builtins/pray.md")
    :args [:map [:text [:string {:min 1 :max 500}]]]
    ;; The diegetic stand-in for reaching the GM; the event still fills the GM's inbox.
    :effect (fn [_ actor {:keys [text]}]
              [{:type :gm/requested :data {:text text} :visible-to #{actor}}])}])

(defn gm-actions
  "The GM's tools. `spawn-agent` is left out when no role is :spawnable?
  (its role enum would be empty, which isn't a valid schema)."
  [scenario]
  (let [spawnable (->> (:roles scenario)
                       (filter (comp :spawnable? val))
                       (map (comp name key)))
        max-agents (get-in scenario [:limits :max-agents] spawn/default-max-agents)]
    (cond->> [{:name :spawn-agent
      :roles #{:gm}
      :doc (prompts/doc "docs/gm/spawn-agent.md")
      :args [:map
             [:role (into [:enum] spawnable)]
             [:name [:string {:min 1 :max 40}]]
             [:persona {:optional true} [:string {:max 1200}]]
             [:location {:optional true} :string]]
      :valid? (fn [world _ {:keys [location]}]
                (cond (>= (count (w/active-agents world)) max-agents)
                      (str "the world is at its limit of " max-agents " participants")
                      (and location (nil? (space/location world location)))
                      (str "there is no location " location)))
      :effect (fn [world _ {:keys [role name persona location]}]
                (spawn/spawn-events scenario world {:role (keyword role) :name name :persona persona
                                              :location location}))}

     {:name :retire-agent
      :roles #{:gm}
      :doc (prompts/doc "docs/gm/retire-agent.md")
      :args [:map [:id :string] [:reason [:string {:max 300}]]]
      :valid? (fn [world _ {:keys [id]}]
                (when-not (contains? (active-ids world) id) (str "no active participant with id " id)))
      :effect (fn [_ _ {:keys [id reason]}]
                [{:type :agent/retired :data {:id id :reason reason} :visible-to :all}])}

     {:name :announce
      :roles #{:gm}
      :doc (prompts/doc "docs/gm/announce.md")
      :args [:map [:text [:string {:min 1 :max 800}]] [:to {:optional true} [:vector :string]]]
      :effect (fn [_ _ {:keys [text to]}]
                [{:type :gm/announced :data {:text text}
                  :visible-to (if (seq to) (set to) :all)}])}

     {:name :ask-human
      :roles #{:gm}
      :doc (prompts/doc "docs/gm/ask-human.md")
      :args [:map [:question [:string {:min 1 :max 800}]]]
      :effect (fn [_ _ {:keys [question]}]
                [{:type :run/pause-requested :data {:reason (str "GM asks: " question)} :visible-to :gm}])}

     {:name :done
      :roles #{:gm}
      :doc (prompts/doc "docs/gm/done.md")
      :effect (fn [_ _ _] [])}]
      (empty? spawnable) (filterv #(not= :spawn-agent (:name %))))))
