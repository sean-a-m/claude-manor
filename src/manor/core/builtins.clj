(ns manor.core.builtins
  "Actions every scenario gets. Scenarios can override any of them by name.
  Adding agents is manor.core.spawn; being busy, asleep or out of play
  is manor.core.occupation."
  (:require [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.prompts :as prompts]
            [manor.world :as w]))

(defn- active-ids [world] (set (map :id (w/active-agents world))))

(defmethod w/perceived-by :agent/said [_] :hearing)
(defmethod w/perceived-by :agent/whispered [_] :hearing)
(defmethod knowledge/subjects :agent/said [{:keys [data]}] (knowledge/typed :location [(:at data)]))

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
                               {:type :agent/whispered :data {:to to :text text} :visible-to #{actor to}}))}])
