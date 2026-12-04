# The scenario map

Where a scenario starts: the bundled examples, the shared household ruleset, file layout and loading, and the scenario map with its `:scene`, `:init` and `:roles` keys. Part of the [scenario authoring guide](../scenario-authoring.md).

This is the complete contract between a scenario and the engine as it stands today. Bundled
examples include:

- `src/manor/scenarios/treasure.clj`: small, about 100 lines. Start here and copy it.
- `src/manor/scenarios/village.clj`: full-featured. Economy, bridges, an act bridge, systems,
  locations, mock policy.
- `src/manor/scenarios/quiz.clj`: an MCP bridge. Each contestant messages a private,
  persistent pi assistant through the pi MCP server.

The household scenarios (`claudeworth`, `claudeworth-medium`, `claudeworth-small`, `lodge`) are a few lines each over
the **shared ruleset**, `manor.ruleset`: every household mechanic (walk/call/travel/sleep/rouse,
items, hiring, the shop and deliveries, building, visits, physical status, inner state,
relations, hibernation, the rules prompt and briefs), each listed once in `ruleset/scenario`. A scenario on it is its world file and
its mock script:

```clojure
(ns manor.scenarios.my-house
  (:require [manor.ruleset :as ruleset]))

(def scenario
  (ruleset/scenario
   {:name :my-house                                 ; matches the namespace
    :doc "..."
    :defaults {:world-file "worlds/my-house.edn" :max-cost 0.20}   ; the world file is required
    :mock-day "worlds/my-house-day.edn"            ; agent id -> "HH:mm" -> tool calls (or a map)
    :mock-conversation (fn [ctx] ...)}))            ; optional; or :mock-policy for a policy of your own
```

Mechanics switch themselves off by the world, not by lists: with no location offering the
`:architect` service the architect's five tools aren't offered and the rules and judge brief say
nothing of building; without a post office `invite` has no post. `:calendar? false` leaves the
calendar out (and so the setting pack's holidays): Lodge does this. The world file must name its
`:meta :meeting-place` (see [World files](world-files.md#world-files-manorcoreworldfile)). The scripted mock policy is
`manor.ruleset.mock/scripted-policy`: Lodge's `mock-policy` wraps it to fill in its first contact (`"@contact"`, `"@caller"`).
A seller with nothing scripted for the turn (someone with the `:shop-clerk` capability, or carrying
a thing with a `for-sale` aspect) is the scripted clerk (`shop/scripted-clerk`): they quote what
customers where they are ask for with the mock-only `:request-goods` marker, which
`:accept-offer` then buys.
`src/manor/scenarios/lodge.clj` is the small example: its own world (`resources/worlds/lodge.edn`)
and mock day (`lodge-day.edn`). Its missing maid is each character's `:situation`, not starting
notes. The shared catalogue includes `:mistress` (of a small house) and `:cook-general` for this
sort of household.

`test/manor/scenarios/prize.clj` is a 22-line minimal scenario used by the tests (no locations,
one prize claimed in turn order). `test/manor/scenarios/hamlet.clj` is a small test scenario loaded from a
world file (`test/fixtures/hamlet.edn`), with a clock and a `sleep` action.

## File layout and loading

- File: `src/manor/scenarios/<name>.clj`
- Namespace: `manor.scenarios.<name>`
- It must define a var named `scenario` holding the scenario map.
- Start it with `(e/start-run :<name> opts)`, `(start! :<name> opts)` at the REPL, or
  `clojure -M:run <name>`.
- Loading uses `require`, so reloading after edits needs `(require 'manor.scenarios.<name> :reload)`.
  A running run keeps the scenario map it started with, so reload the run too: `(load! id)`. Old
  event logs replay through your *current* reducers. Changing a reducer can make old runs diverge.
- Add the scenario keyword to `bundled` in `test/manor/scenarios_test.clj` so it is smoke-tested.

## The scenario map

```clojure
(def scenario
  {:name          :treasure                ; must match the file/namespace name
   :doc           "..."                    ; optional, informational
   :init          (fn [opts] {...})        ; required, see below
   :roles         {...}                    ; required, see below
   :agent-brief   (fn [world agent-id] "...")  ; optional: the brief of a role :roles doesn't list
   :rules         (fn [world] "...")        ; optional: the rules alone, for the plain interface's interpreter
   :on-spawn      (fn [world id spec] [events])  ; optional: after every spawn (posts, bedrooms)
   :actions       [...]                    ; scenario actions, see actions-and-models.md
   :bridges       {...}                    ; optional, real-world calls
   :adjudicators  {...}                    ; optional, narrow internal model queries (see actions-and-models.md)
   :mcp-servers   {...}                    ; optional, MCP servers that bridges call
   :systems       [...]                    ; optional, per-round world processes
   :on-start      [{:name :k :events (fn [world init] [events])}]  ; optional: at a fresh run's start, after the cast and the calendar (visits: a world file's :visits)
   :commands      [{:name :k :doc "..." :args [:map ...] :events (fn [world args] [events])}]  ; optional: the scenario's own operator commands (manor.engine.commands), run with (engine/command! run :k args) (visits: :schedule-visit, :cancel-visit)
   :items         {:judge-brief (fn [world] "...")}   ; optional, turns on items (see Items)
   :after-job     [(fn [world job work result] [events])]  ; optional: after each item job's ending is emitted (works use it)
   :early-reminder (fn [world agent-id] "..." or nil)  ; optional: added to the early turn reminder (works: accepted work not yet done)
   :calendar      {:lookahead-days 30}     ; optional, in-world schedule
   :inner         {:keys {:mood "gloss" ...} :open 2}  ; optional, turns on inner state (see Inner state)
   :relations     {:keep 20}               ; optional, needs :inner: turns on relations (see Relations)
   :hibernate     (fn [world agent-id] {:activity .. :location ..} or nil)  ; optional, see Hibernation
   :reference     (fn [world agent-id] {...})   ; optional: facts that rarely change, in the system prompt
   :special-instructions (fn [world agent-id] "..." or nil) ; optional, appended to an agent's own (events-views-and-bridges.md)
   :observe       (fn [world agent-id] {...})   ; strongly recommended
   :scene         {...}                    ; optional, operator presentation only (below)
   :schedule      :round-robin             ; or (fn [world] [id ...])
   :pause-when    (fn [world] reason-or-nil)
   :limits        {:max-agents 8}          ; active participants hiring and the operator's spawn may reach (default 50)
   :exclude-actions #{:move}               ; actions to leave out (built-in or scenario)
   :defaults      {:model "..." ...}       ; overrides engine default options for this scenario
   :mock-policy   (fn [ctx] {:tool :dig :args {}})
   :mock-judge    (fn [ctx] {:tool :judge :args {..}})  ; optional, the judge in mock runs (see Items)
   :mock-steward  (fn [ctx] {:tool :steward :args {..}})  ; optional, the nightly steward in mock runs
   :mock-tidy     (fn [ctx] {:tool :tidy :args {..}})     ; optional, the tidy judge in mock runs (see Items)
   :speaking-actions (fn [world speaker conv] actions)    ; optional tools for a line in conversations (not turn-ending)
   :mock-conversation (fn [ctx] {:tool :reply :args {..}})  ; optional, speaking turns in mock runs (see Conversations)
   :mock-asked (fn [ctx] {:tool :come-along})               ; optional, answers to an asking (:react) in mock runs (see "Answers within the turn")
   :mock-conversation-judge (fn [ctx] {:tool :react :args {..}})  ; optional, the conversation judge in mock runs (see Inner state)
   :mock-decide (fn [request] {:question-id answer})           ; optional, decision models in mock runs (see Decision models)
   :offline-stubs {:bridge/name (fn [args ctx] result)}})
```

The engine reads no other keys. The web scene, not the simulation, consumes `:scene`.

### `:scene` (operator presentation only)

The scene at `/` is an **omniscient operator surface**, not an agent view. All callbacks are
optional and pure: no events, world mutation, model/bridge calls, I/O or persistence changes.
Removing `:scene` must not change simulation behaviour or what agents see. Return ordinary
Hiccup/text (escaped by rendering), never raw HTML. Generic scenarios need no hooks.

```clojure
:scene {:toolbar (fn [world] [:div "Household funds: ..."])
        :badges  (fn [world location-id] ["extra room badge"])
        :inspect (fn [world kind id] [:section ...]) ; kind is "agent", "place" or "item"
        :history (fn [events] {commission-index {:reservation room-record}
                              location-index {:location {:size :large}}})}
```

`:history` receives the matching ordered, stamped event prefix. Return a map keyed by **zero-based
index in that vector**, not event id or round. A `:reservation` is a display-only normalized record
with stable `:id` (the future room id), `:name`, `:domain`, `:floor`, `:size` and `:connects-to`.
Size may be `:small`, `:medium`, `:large`, `:grand` or `[positive-width positive-height]`; missing
size uses kind/default sizing. Optional `:due` labels completion time. Reservation connections
are explicitly planned display links, never real routes. A later location event completes the
reservation with that id; `:location` annotations enrich that event's display record only. Do not
change ids or annotate unrelated events. Keep annotations' historical metadata immutable: use
only evidence known **at that boundary**, never current state or future plan values.

The generic projection uses full pre-round-1 topology for initial placement, then freezes local
room geometry at each location/reservation boundary with only then-known routes. Every boundary
is processed even when no browser observed it. Later route changes update styles/connectors only.
Outer region/panel packing may shift as the picture grows. The UI cache is disposable, not a
source of geometry. There are no cancellation/deletion events in this adapter contract.

The ruleset's `manor.ruleset.scene/hooks` captures existing `plans-drawn` evidence when
`commissioned` arrives, using the commissioned **room id**, not the plan id, and the home domain
the event records (`:domain`, which construction gives the finished room). On location creation
it carries that size forward. Existing `works-completed` plus prior plan evidence can size a room
when commissioning evidence is absent; it cannot fabricate a historical ghost. Unknown custom
size names use generic sizing. No size is added to simulation locations/events/state. Current
funds, held plans, purse amounts and adjoining-works badges are world-only overlays. The original
world-only `:ghosts` sketch is deliberately replaced by `:history`, because current works cannot
recover completed reservations on reload.

Generic closed-hours shading uses the existing same-day inclusive-open/exclusive-close hours and
clock; unknown hours make no closure claim. Busy arcs use existing job `:started`/`:due`, or the
current occupation's recorded start event and `:until`. They show scheduled elapsed time, not a
claim that work effects have succeeded. Missing timing and indefinite hibernation get status
marks, never invented percentages. None of these displays gates actions or changes scheduling.

### `:init`

`(fn [opts] {:state map, :space map, :agents [spec ...], :clock map, :items [item ...], :calendar [entry ...], :world-file map})`
(only `:state` is required), where `opts` are the run
options (engine defaults, merged with your `:defaults`, merged with the caller's options). Custom
option keys pass through, e.g. the village reads `:start-date`.

- `:state`: your scenario's state. It lives at `(:state world)` and is entirely yours.
- `:space`: optional locations graph:
  ```clojure
  {:locations [{:id "camp" :name "Camp" :desc "Tents and a fire."} ...]
   :routes    [["camp" "forest" 1]               ; [from to travel-rounds], two-way
               ["forest" "cave" 1 :one-way]]}     ; one-way edge
  ```
- `:agents`: starting agents, as spawn specs:
  `{:name "Iris" :role :explorer :persona "..." :location "camp" :model "..." :controller :human}`.
  Only `:name` and `:role` are required. The id is derived from the name (`"Iris"` → `"iris"`,
  with a `-2` suffix on collisions). `:location` defaults to the role's `:start-location`.
  A spec may also carry a person's hidden traits, `:sex :manner :temperament
  :circumstances`, a public `:appearance` (see "[People and traits](people-and-settings.md#people-and-traits)" under World files), starting
  `:aspects` (see [People's aspects](items.md#peoples-aspects), under Items; checked, so a bad one stops the run), starting
  `:goals` (see `set-goals` under Built-in actions: private, theirs to change, counted as reviewed
  in the round they're spawned), a `:situation` (see "[Positions, posts and situations](hiring-and-positions.md#positions-posts-and-situations)") and
  `:special-instructions` (see "[`:reference` and how a request is laid out](events-views-and-bridges.md#reference-and-how-a-request-is-laid-out)"). Other keys stay off the agent, but the scenario's `:on-spawn` sees
  them all (Claudeworth's reads `:bedroom`, `:routine` and `:household`).

- `:clock`: required, the game time: `{:start "1904-10-15T08:00" :minutes-per-round 30}` (see [Time](time-weather-calendar.md#time-manorclock)).
  A run whose `:init` returns none doesn't start.
- `:items`: optional starting items, used only when the scenario has the `:items` key (see [Items](items.md#items-manorcoreitems)).
  Holders and agent owners are agent ids here.
- `:calendar`: optional starting entries, only used with scenario `:calendar` (see [Calendar](time-weather-calendar.md#calendar-manorcorecalendar)).
- `:world-file`: the world file the scenario loaded, if any (see [World files](world-files.md#world-files-manorcoreworldfile)). The engine saves a
  copy as `<run-dir>/world-start.edn`.

There is no game master: nothing in the world stands for the operator. Every participant in
`:agents` is a character. Manual changes to a run are operator commands (see [Operator commands](turns-and-conversations.md#operator-commands)).

### `:roles`

```clojure
{:explorer {:brief "Role description and rules, shown in the agent's system prompt."
            :start-location "camp"               ; default location for new agents
            :on-spawn (fn [world id] [events])}} ; starting holdings etc.
```

- `:brief` is the main way to explain the rules to models. Say what the role can do, where, and
  what matters. Restate rules the engine enforces so models don't waste turns.
- `:brief` is a string, or a function that builds one from the current world:
  `(fn [world agent-id] string)`. It's called for
  every model call, so it can fill in facts from the world (minutes per turn from the clock, text
  your `:init` put in `:state` from a world file) instead of restating them. See [One home per
  fact](actions-and-models.md#one-home-per-fact); the ruleset's `manor.ruleset.rules` does this.
- `:on-spawn` receives a world that already contains the agent. Return events, e.g. one that sets
  starting holdings privately: `{:type :my/settled :actor id :data {...} :visible-to #{id}}`.
- Besides `:init`, people come into a run through the operator's `spawn` command and the
  mechanics that make people (hiring, visits, contacts).
- A role `:roles` doesn't list gets the scenario's `:agent-brief`, `(fn [world agent-id] string)`.
  With positions (see "[Positions, posts and situations](hiring-and-positions.md#positions-posts-and-situations)"), that's how every role gets its
  brief: Claudeworth has no `:roles`, and `agent-brief` reads the agent's position
  from the world, so a new position needs no code.
- The scenario's own `:on-spawn`, `(fn [world id spec] [events])`, runs after every spawn (from
  `:init`, an operator command or a mechanic), after the role's, and gets the whole spawn spec. Claudeworth's
  is `manor.core.positions/starting-events`: the agent's post, bedroom and routine.
