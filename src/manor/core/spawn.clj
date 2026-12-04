(ns manor.core.spawn
  "Adding an agent to the world: the events, the id they get and the cap on
  how many may be active."
  (:require [manor.format :as fmt]
            [manor.core.between :as between]
            [manor.core.goals :as goals]
            [manor.core.physical :as physical]
            [manor.world :as w]))

(defn unique-id
  "An agent id from `base` that no agent has, nor a between record (whose
  ids a judge looks up among people's): \"ada\", then \"ada-2\"."
  [world base]
  (let [taken #(or (contains? (:agents world) %) (between/id? world %))]
    (first (remove taken (cons base (map #(str base "-" %) (iterate inc 2)))))))

(def trait-keys
  "A person's hidden traits (see manor.core.people): only their own prompt shows them."
  [:sex :manner :temperament :circumstances])

(defn spawn-events
  "Events that add an agent of `role` to the world, followed by the role's
  own :on-spawn events (starting holdings and so on), then the scenario's
  :on-spawn events, `(fn [world id spec])`, which see everything the agent
  was spawned with (a post, a bedroom; see manor.core.positions). An agent's
  :situation is kept: only their own prompt shows it, as are their
  :special-instructions (see manor.engine.prompt). The public
  :appearance is kept too, and :aspects if there are any (manor.core.items).
  A starting :inner (manor.core.inner) is private like :situation, and
  its entries count as set in this round. Starting :goals
  (manor.core.goals) are private too, and count as reviewed in this
  round. A starting :physical's entries count as set in it as well, and
  :impediments are kept; with :status :dead (and optionally :died {:cause})
  they start dead (manor.core.physical)."
  [scenario world {:keys [role name persona model interface controller location situation special-instructions appearance aspects inner goals
                          physical impediments status died] :as spec}]
  (let [id (unique-id world (fmt/slug name))
        location (or location (get-in scenario [:roles role :start-location]))
        agent (cond-> (merge {:id id :name name :role role :persona (or persona "")}
                             (select-keys spec trait-keys))
                model (assoc :model model)
                interface (assoc :interface interface)
                controller (assoc :controller controller)
                location (assoc :location location)
                situation (assoc :situation situation)
                special-instructions (assoc :special-instructions special-instructions)
                appearance (assoc :appearance appearance)
                (seq aspects) (assoc :aspects aspects)
                (seq inner) (assoc :inner inner :inner-at (zipmap (keys inner) (repeat (:round world))))
                (seq goals) (merge (goals/starting goals (:round world)))
                (seq physical) (assoc :physical (physical/starting-entries world physical))
                (seq impediments) (assoc :impediments impediments)
                (= :dead status) (assoc :status :dead :died (assoc (or died {}) :round (:round world))))
        ;; Nobody is told that someone has been added to the world: a
        ;; character learns of another by meeting them, being told of them
        ;; or what their own situation says, never from a roll of the cast.
        spawned {:type :agent/spawned :data {:agent agent} :visible-to :operator}
        world' (w/apply-event world spawned)
        on-spawn (get-in scenario [:roles role :on-spawn])
        on-spawn-all (:on-spawn scenario)]
    (-> [spawned]
        (into (when on-spawn (on-spawn world' id)))
        (into (when on-spawn-all (on-spawn-all world' id spec))))))

(def default-max-agents
  "How many active participants hiring may bring the world to (see
  manor.core.arrivals), unless a scenario sets :limits :max-agents. Retired
  agents don't count. It only stops spawning without bound: :max-cost is
  the real guard."
  50)
