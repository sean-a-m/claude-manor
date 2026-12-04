# Scenario authoring guide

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
relations, hibernation, the rules prompt and briefs) installed once. A scenario on it is its world file and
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
`:meta :meeting-place` (see World files). The scripted mock policy is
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

## Mental model

- The engine owns **all state**. The world is one map, and it is changed **only by applying
  events**. Your scenario provides:
  - functions that *propose* events (action effects, system ticks, spawn hooks)
  - reducers that say how each event changes the world (`manor.world/apply-event`)
  - descriptions of events as text (`manor.narrate/describe`)
  - a projection of what each agent can see (`:observe`)
- Agents (LLMs, humans, or the mock policy) only ever *call actions*. The engine decodes the
  arguments, checks `:valid?`, and applies the events returned by `:effect`.
- Narrative never feeds back into state. If something matters, it must be in an event and a
  reducer.
- Privacy is per event (`:visible-to`). Agents see only events visible to them plus their
  `:observe` view. The full world never enters an agent prompt.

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
   :actions       [...]                    ; scenario actions, see below
   :bridges       {...}                    ; optional, real-world calls
   :adjudicators  {...}                    ; optional, narrow internal model queries (see below)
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
   :special-instructions (fn [world agent-id] "..." or nil) ; optional, appended to an agent's own (below)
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
  :circumstances`, a public `:appearance` (see "People and traits" under World files), starting
  `:aspects` (see People's aspects, under Items; checked, so a bad one stops the run), starting
  `:goals` (see `set-goals` under Built-in actions: private, theirs to change, counted as reviewed
  in the round they're spawned), a `:situation` (see "Positions, posts and situations") and
  `:special-instructions` (see "`:reference` and how a request is laid out"). Other keys stay off the agent, but the scenario's `:on-spawn` sees
  them all (Claudeworth's reads `:bedroom`, `:routine` and `:household`).

- `:clock`: required, the game time: `{:start "1904-10-15T08:00" :minutes-per-round 30}` (see Time).
  A run whose `:init` returns none doesn't start.
- `:items`: optional starting items, used only when the scenario has the `:items` key (see Items).
  Holders and agent owners are agent ids here.
- `:calendar`: optional starting entries, only used with scenario `:calendar` (see Calendar).
- `:world-file`: the world file the scenario loaded, if any (see World files). The engine saves a
  copy as `<run-dir>/world-start.edn`.

There is no game master: nothing in the world stands for the operator. Every participant in
`:agents` is a character. Manual changes to a run are operator commands (see Operator commands).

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
  your `:init` put in `:state` from a world file) instead of restating them. See One home per
  fact below; the ruleset's `manor.ruleset.rules` does this.
- `:on-spawn` receives a world that already contains the agent. Return events, e.g. one that sets
  starting holdings privately: `{:type :my/settled :actor id :data {...} :visible-to #{id}}`.
- Besides `:init`, people come into a run through the operator's `spawn` command and the
  mechanics that make people (hiring, visits, contacts).
- A role `:roles` doesn't list gets the scenario's `:agent-brief`, `(fn [world agent-id] string)`.
  With positions (see "Positions, posts and situations"), that's how every role gets its
  brief: Claudeworth has no `:roles`, and `agent-brief` reads the agent's position
  from the world, so a new position needs no code.
- The scenario's own `:on-spawn`, `(fn [world id spec] [events])`, runs after every spawn (from
  `:init`, an operator command or a mechanic), after the role's, and gets the whole spawn spec. Claudeworth's
  is `manor.core.positions/starting-events`: the agent's post, bedroom and routine.

### `:actions`

Each action is a map. Each role's actions become that role's LLM tools. The full spec is the
docstring of `manor.actions`; `manor.actions/spec-schema` checks it (a closed map: a misspelt
key fails `manor.actions-spec-test`, which checks every action a scenario can offer).

```clojure
{:name    :dig                       ; tool name: plain keyword, [a-z0-9-], unique
 :doc     "Dig for the treasure where you are."   ; or (fn [world] text)
 :args    [:map [:depth [:int {:min 1 :max 3}]]]   ; malli schema, default [:map]
 :roles   #{:explorer}               ; or :all (every role, the default)
 :needs   :shop-clerk                ; optional: a capability the agent's position must give
 :kind    :final                     ; :final (default) | :free | :act | :converse (built in only)
 :available? (fn [world actor] bool) ; optional: leave the tool out of this model step
 :valid?  (fn [world actor args] nil-or-reason-string)
 :admission :your/task               ; optional adjudicator asked before anything happens
 :effect  (fn [world actor args] [events])         ; what a plain action does
 :run     (fn [world actor args services] {:events [...] :result r}) ; or: what it does
                                     ; through the engine's services (below)
 :react   (fn [world actor args result events] askings-or-nil)  ; optional: who answers at once
 :handoff :react                     ; optional: the call's whole point is its :react
 :ends-turn? (fn [world actor args result events] bool)          ; optional: decides per call
 :per-turn  1                        ; optional: at most this many accepted uses per turn, or
                                     ; (fn [world actor]) => n or nil (no limit)
 :limit-key :speech                  ; optional: actions with the same key share :per-turn
 :leaves-occupation? true            ; optional: accepted, it doesn't end an interrupted occupation
 :hint    "..."                      ; optional: replaces the kind's hint ("Ends your turn.")
 :reply   (fn [world actor args] data)}  ; optional: the tool result (see Replies)
```

**Which world each function gets** (hidden things, see "Hidden things" under World files): `:valid?`
is called on the actor's projection (`manor.knowledge/world-for`: the world without the hidden
things they don't know) and then on the world as it is, the first reason winning, so it must be
pure. `:reply` receives the actor's projection. `:effect`, `:run` and `:on-result` receive the
world as it is, so events never record a half-seen world; an action that finds a way for its
actor asks for the path on their projection (the ruleset's `walk` and `travel`).

**Roles and capabilities:** an agent gets an action as a tool when its `:roles` admits their role
and, if it has `:needs`, their position gives that capability (`:capabilities` in
`[:state :positions]`, see "Positions, posts and situations"). Use `:needs` for what a holder of
several positions might do: the shop's `send-up` is `:roles :all :needs :shop-clerk`, so a
butcher and a shopkeeper can both send goods up and an earl can't. Code that treats someone as something
should ask the same way, `(manor.core.positions/capable? world id :architect)`, never compare roles.
`:valid?` should still check it, for a call that reaches the action another way.

**Availability within a turn:** agent turns start with the snapshot's tools,
then refresh availability and capabilities from the live world between model steps. A free
`walk`, an enquiry's result or a completed `converse` can therefore add or remove tools for the
next call. Calls in one response still use the tools that response was offered, with current
`:valid?` checks before effects. Refreshing never resets per-turn limits, the step budget or
turn completion. Reminders name the refreshed turn-ending tools. Speaking turns keep their
separate, restricted line tools; Claudeworth's include `engage`, `accept-place` and `decline-place`
(see Hiring), so a bargain can be struck on the lines where it's agreed.
Tool ordering remains stable, with conditional tools last so the unconditional prefix stays
cacheable; a change in availability still changes the conditional tail.

**Kinds:** `:kind` says only whether a call ends the turn and how it is shown to the model.

| Kind | Ends turn? | What happens |
|---|---|---|
| `:final` (default) | yes | the agent's action for the round, applied at once |
| `:free` | no | applied at once; notes, looking, enquiries whose result goes back to the agent |
| `:act` | yes | a real-world bridge with side effects: a pending request, run after operator approval at the next round start; needs `:bridge` |
| `:converse` | no | the built-in `converse` only: the engine runs a conversation within the turn (see Conversations) |

Whatever the kind, an action may call out (`:run` or the shorthand), have others answer it
(`:react`) or decide per call whether it ends the turn (`:ends-turn?`).

**What a call does: `:effect` or `:run`.** A plain action has an `:effect`, a pure function
returning events. An action that needs the engine's I/O within the turn (a bridge, an
adjudicator, the decision model, the scene judge) has a `:run` instead:
`(fn [world actor args services] {:events [...] :result r})`. The engine emits the returned
`:events` (actor filled in) and the result goes to `:reply` (or back as JSON). `services`:

- `(bridge bridge-id args)`: the bridge's data; the call is recorded operator-only.
- `(adjudicate task-id args)`: the registered adjudicator's checked verdict (see "Adjudicators" below).
- `(decide who state questions ctx)`: the run's decision model's checked `:answers` (see
  "Decision models").
- `(recent)`: the caller's own last ten narrated lines (`recent/lines`), for a judge that reads
  what they mean (the invitation judge); `(events)`: the run's events so far, each read through
  `manor.recent` by its own visibility.
- `(world)`: the live world, for a `:run` that checks again after a model call.
- `(judge-job job work outcome-events-fn)`: the scene judge judges the job and applies its
  outcome, `(outcome-events-fn world judged)`, at once; returns `{:verdict :failure :job :work
  :events}` (the work judge's `act-on`; see "Immediate acts").

Every service checks the run's cost cap first and throws on failure. A `:run` must not mutate
anything or do I/O itself. Its calls are made outside the world's lock, so the world may have
changed when they return: build the events on `(world)` and check again whatever they rely on
(the ruleset's `walk` checks that the walker is still where they set off from, on the same path).
Services may emit their own records while it runs; its `:agent/moved` events wake hibernators as
any action's do. A thrown exception is a failed enquiry: an operator-only `:adjudication/failed`
event and the reply `error: The enquiry failed; try again later.` (or the adjudicator's
`:failure-reply`), with no events. An action may keep an `:effect` beside its `:run` for a plain
outcome its `:run` gives when it needs no service (`walk` and `travel` do, for a move nobody is
asked about). `manor.features.hiring/recommend!` is a longer example: generate a record, write a
public appearance from visible fields, polish privately, and obtain a private sampled reputation.

```clojure
{:name :consult-almanac
 :kind :free :hint a/query-hint
 :doc "Ask the almanac what the season holds."
 :run (fn [world actor _ {:keys [bridge adjudicate]}]
        (let [raw (bridge :almanac/season {:date (get-in world [:state :date])})
              verdict (adjudicate :almanac/summarise {:raw raw})]
          {:result (:summary verdict)
           :events [{:type :almanac/consulted :visible-to #{actor}}]}))
 :reply (fn [_ _ _ {:keys [result]}] result)}
```

**The shorthand: `:bridge` or `:adjudicate`.** A `:free` action that calls one bridge or one
adjudicator needs no `:run`:

```clojure
{:name :check-forecast
 :kind :free :hint a/query-hint
 :doc "Check the weather forecast for the next three days."
 :bridge      :open-meteo/daily                        ; key in :bridges, or
 ;; :adjudicate :your/task                             ; key in :adjudicators
 :bridge-args (fn [world actor args] bridge-args)      ; default: the action args
 :on-result   (fn [world actor args result] [events])} ; optional, on the world after the call
```

The engine makes the call (a bridge's as a `:bridge/called` event the caller sees, its cost
counted), then emits the `:on-result` events. A failed adjudication replies its `:failure-reply`
or `error: The enquiry failed; try again later.`; a failed bridge replies its error. An action
has at most one way of calling out: `:run`, `:bridge` or `:adjudicate`. An `:act` uses `:bridge`,
`:bridge-args` and `:on-result` too, once the operator approves: `:valid?` runs when the request
is made, not when it is executed, and `:on-result` events should set `:actor` explicitly.

Give a free action that returns information it calls out for `:hint a/query-hint` (the
`docs/hints/query.md` hint text), so the model knows it gets an answer and its turn goes on.
The hint is only text: the kind stays `:free`.

**Answers within the turn (`:react`, `manor.engine.ask`):** any action may name people who
answer it at once, within the caller's turn, once it has succeeded.
`:react (fn [world actor args result events])` returns askings, one per person, in the order
they answer, or nil for nobody; `events` are the run's events from the call's start. Each asking:
`:of` (their id), `:actions` (their answer tools, each `:final`, with ordinary `:valid?` and
`:effect`; they also get `note`), `:closing` (the end of their request: what is asked and how to
answer), `:unanswered` (events recorded when they give no answer in 3 calls, the cost limit is
reached or the call fails; a failed call also asks the run to pause) and `:mock` (the mock's
answer, or a function of the mock's ctx). Each answer is a short model call by the person asked,
with their usual request and only those tools; a human seat answers from the panel. Answers are
logged with `:asked {:by :action}` and shown so in the transcript; in mock runs the answer's
context has `:asked {:by :action :mock}` and goes to the scenario's `:mock-asked`, else the
asking's `:mock`; a policy handed in as `:llm-impl` must answer it itself. `:react` is asked again
about the events those answers made, until it names nobody, so it names people only for the
events that call for them. The answers come before the call's `:reply` is made, so the reply can
say what they did (its `outcome`'s `:events` include theirs).

An asking may carry `:turn {:begun? (fn [events]) :actions [...]}`: once `begun?` is true of the
events since it was put, the person's answer becomes a turn of their own (`:reaction-turn`, below)
whose tools are `:actions` and their ordinary ones (no conversation and no `:handoff` action).
`ask-along` (Custody and following) asks with plain answers; the ruleset's `walk` and `travel`
ask a stopper with a `:turn` (see "Locations").

**`:handoff :react`:** give it to an action whose whole point is others' answers (`ask-along`).
A turn mode that runs no `:react` answers doesn't offer it at all. An action whose `:react` is
incidental (a walk that may meet a stopper) leaves it out: it is offered everywhere, and where
the mode runs no answers nobody is asked. `:handoff` takes only `:react`, and only with a `:react`.

**`:ends-turn?`:** without it, `:kind` decides (`:final` and `:act` end the turn). With it,
`(fn [world actor args result events])` decides for each call, after the call ran and everyone
its `:react` named has answered (`events` from the call's start). A call that ends the turn this
way was applied when made, so the turn isn't forfeited and no reminder is sent; an interrupted
occupation ends as with any turn-ending action. Give such an action `:kind :final`, so its tool's
hint and the reminders name it among the turn-ending tools (the ruleset's `travel`, which ends
the turn unless it was stopped before its leg). An action that ends the turn only in a rare case
may stay `:free` with a `:hint` that says so: `put-down` ends it only when it lets go of a person.

**Turn modes:** every model or human turn runs in one of four modes, data in
`manor.engine.turn/modes`. A mode fixes its step limit, which handoffs (a conversation, others'
answers) may run within it, and its occupation policy:

| Mode | Is | Model calls | Runs within it | Interrupted occupation |
|---|---|---|---|---|
| `:turn` | an agent's own turn | the run's `:max-steps` | `converse`, `:react` answers | `:end-on-action` |
| `:speaking` | one line in a conversation | 10 | `:react` answers | `:preserve` |
| `:answer` | an answer to an asking | 3 | nothing | `:preserve` |
| `:reaction-turn` | an answer to an asking with a `:turn` | the run's `:max-steps` | nothing | `:end-on-final` |

The policies (`manor.engine.resolve/apply-occupation-policy!`): `:end-on-action`, any accepted
action ends an interrupted occupation, and a turn that ends with no accepted turn-ending action
resumes it; `:end-on-final`, only the turn-ending action ends it, and a forfeit resumes it;
`:preserve`, nothing touches it. `carry-on` and actions with `:leaves-occupation? true` never end
it (their own effect resumes it, or they have nothing to do with it).

**Limits:** `:per-turn` and `:max-steps` are the only ones. `:per-turn n` caps how often an
action is used in one turn; it suits non-final actions (a turn has only one turn-ending action
anyway). Only accepted uses count: a call rejected by `:valid?` or with bad arguments leaves the
limit untouched, and a failed enquiry that replies an adjudicator's `:failure-reply` counts as
used. Actions with the same `:limit-key` (by default each action's own `:name`) share one count.
Once it's spent, a further call gets `rejected: you can use say or whisper only once per turn;
take your turn-ending action now, and use them again next turn`. The tool description ends with
"Once per turn." or "At most n times per turn."; say in the `:doc` which other actions share the
limit. The count is turn state, not world state, so it leaves no events and replay is unaffected.
A `:per-turn` function of the world and actor gives a limit that depends on who is acting now
(Claudeworth's `walk` uses `physical/walks-per-turn`: 3 with movement impeded, else none); it
isn't told in the tool description, so say it in the rules.

Every model call in a turn counts towards its mode's step limit (`:max-steps`, default 40, for
an agent's own turn): every call, and retries after an error or rejection. A turn with no
turn-ending action by then is forfeited. To avoid that, the engine reminds an agent with no
turn-ending action yet, after its second call and again before its last, naming the turn-ending
actions it has.

#### Adjudicators

An action reaches an adjudicator through the `:adjudicate :your/task` shorthand, a `:run`'s
`adjudicate` service or `:admission :your/task`. Register its adapter in the scenario:

```clojure
:adjudicators
{:your/task
 {:request (fn [world actor args events] {:messages [...] :tools [...] :ctx {...}})
  :check   (fn [response] {:verdict checked-data :replies [...]}) ; or {:error reason :replies [...]}
  :mock    (fn [ctx] {:tool :answer :args {...}})
  :writer? true}}                                                  ; optional: a character writer (below)
```

These are narrow engine-run LLM calls, not characters and not real-world bridges. `events` is the
run's event log, for an adjudicator that reads history (the finder); most ignore it. Build only the
context needed for that judgement; never dump the world or unrelated private state. `:ctx` is local mock context, not a model message.
The engine adds `:role :adjudicator`, `:task` and `:step` (attempt 0–3) to that context.
A request may return its own `:check` closure (overriding the adapter's checker) to check
against its narrow scene. It may instead return `{:result checked-data}` for a deterministic
answer: no model call is made, and that result is the verdict. With `:items`
enabled the engine registers `item-find/adjudicators` automatically; scenario adapters override
entries with the same key.

### Decision models

A decision model (run option `:decision-model`, CLI `--decision-model`, default
`~typesafe/jev-latest`) answers typed, closed questions about a state instead of writing text:
cheaper and faster than a judge, for questions with a limited number of answers, and able to
feed a judge what it found. Every run has one: it is required. It is always reached through
OpenRouter, `:pi` runs included, so a real run needs `MANOR_OPENROUTER_API_KEY` once something
decides (the client is made on the first call, so a run that never decides needs no key); a
`:mock` run uses the free mock below. The ruleset's `walk` asks one when someone where the walker
is, on the way or where they are going might stop them (see "Locations"; `docs/archived/traversal-design.md`). An action's `:run` asks
through its `services`' `decide`.
Code asks with `(manor.engine.models/decide! run who state questions ctx)`:

- `state` is a string, a map (named fields preferred) or a vector.
- `questions` maps an id to `{:type :noul|:choice|:score :instructions "..." :criteria ...}`: a
  `:noul` is yes or no, its optional `:criteria` exactly `{:true "..." :false "..."}`; a `:choice`
  maps each option to a description; a `:score`'s criteria are a vector of levels, lowest first.
- The answer is `{:answers {id answer}}`: `{:type :noul :noul p}` (p the probability of yes),
  `{:type :choice :choice :option :probabilities {...} :confidence c}` or
  `{:type :score :score x :legend {...} :probabilities {...} :confidence c}`. Every question has
  an answer of its own type, or the call throws: a missing answer is never filled with a default.
  So does a call on a run whose `:decision-model` was set to nil; the caller decides what a
  failure means.
- `who` names the caller in the llm log and the run's usage (say `"decision/traversal"`), and
  `ctx` is for the mock only. In a mock run the scenario's `:mock-decide`, `(fn [request] answers)`
  with the request's `:ctx`, answers what it knows; every other question gets no (0.0), the first
  option or the lowest level (`manor.io.decisions/default-answer`).
- Questions and their instructions are model-facing text: keep them in templates under
  `resources/prompts/decisions/` (catalogued in `docs/prompts.md`), not in code.

### Judge models

The engine uses `:judge-model` (falling back to `:model`), with the run's reasoning, token and
tool-choice options. An adjudicator marked `:writer? true` writes people rather than judging
(hiring's `:people/appearance` and `:people/polish`) and uses the run's `:model` instead, so
writing people doesn't inherit a judge's model. A checked call allows four total attempts (`engine.judges/max-attempts`):
the initial answer plus up to three corrections, each retaining the prior answers and the checker's
replies. Success stops immediately; exceptions and the existing budget checks can stop it sooner.
`manor.adjudication/answer` implements first-tool-call selection and replies; domain code
supplies the tool name and raw-argument checker. The work judge uses the same runner/parser,
but keeps its own prompts and domain checks (round-start work and immediate `act-on`), as does the
conversation judge (see Inner state).

Only a checked `:verdict` (or the request's direct result) reaches the shorthand's `:on-result`,
the `adjudicate` service's caller and the tool reply. Record everything that must persist as
events; replay never calls the model. A valid negative answer is a verdict too.
Repeated invalid output or provider failure gives no verdict: the caller gets a neutral error,
and an operator-only `:adjudication/failed` event records the task/caller/reason. There is no
arbitrary model-to-world patch. An adapter may set `:failure-reply` to neutral in-world text
instead of the default enquiry error. An invocation returning this neutral reply counts as an
accepted use for `:per-turn`.

Every returned model response and its usage are logged under `adjudicator/<namespace>/<task-name>` and
count toward the normal run cost cap. One action call is one use for `:per-turn` even if the
adjudicator needs a correction. In mock runs the registered `:mock` handles these calls,
separately from character `:mock-policy`; supply a responder for every task used offline.

Claudeworth's `manor.features.shop` is an example (see docs/archived/selling-design.md). Goods are sold
from *supplies* (`shop/supplies`): the seller's place, if it's an open shop (`:services
#{:general-store}`, a `:store-profile`, open `:hours`), and every item at the seller's place
(`items/current-place`: carried by anyone there, or lying there) with a `:for-sale` aspect. Anyone
may sell: `quote-goods` has no `:needs`, and there's no ownership check; with no supply where the
seller is, it's refused ("nothing here to sell from", or the shop's closed hours). Every appraisal
receives `:supplies`, each `{kind id name profile}` (a place with its `delivery-profile`; both with
their `desc` and `detail`), and the setting/date and goods/amount. With more than one supply, each
available line must say `from`, the id of the supply it's from (checked; a `deliver` line only from a
supply that delivers); with one, the code fills it in. The quote records `:clerk` (who quoted),
`:supply {:kind :id}` and, from a thing, `:payee`, the clerk. `buy` needs the buyer with the seller
and the quote's supply still one the seller can sell from (for a shop, the buyer at it); a sale from
a thing pays the seller's purse (opened if needed, in `:shop/bought`'s reducer), reads "buys … from
Parsons" and in the household's book names the seller (`:seller` in place of `:shop`); `leave`
sets its goods down where the sale is made, with no `:waiting` marker. A shop sale's money still
leaves the world. `send-up`, deliveries, couriers, the shop books and `kept-shops` still go by the
`:shop-clerk` capability and the position's workplace. It refuses unsuitable stock before pricing. The checked
response creates a buyer-bound quote for each line of a request (`quote-goods {for goods}` takes
up to 10 lines `{item amount deliver?}` in one appraisal and one call; its `:reply` tells the clerk each quote id or
refusal). `amount` is free text, at most 40 characters, the amount as the customer put it ("a stone",
"2 lb", "3"); the appraiser sees `{item amount}` and gives back, for an available line, `qty` (a
whole number, 1 to 20) and `unit` that express it, a stone of sugar as 14 × `1 lb` or 1 × `1 stone`,
counted goods as one named piece (`1 knife`), with `unit-price` for one unit in the pack's
smallest currency unit (`money.base-name`). A missing or
out-of-range `qty` gets the checked-answer correction. The quote's price is `qty` × the unit price,
and the quote, purchase, order and `:amount` aspect all read as `qty` × `unit`, so the clerk can
compare what was quoted with what was asked. A quote's narration gives, for more than one unit,
the price of one and the total, each labelled ("Cabbages, 2 × 1 score at 1s per 1 score, 2s in
all"; one unit, "1 crate for 2s"), and the view's `offers` give `unit-price` and `total-price`.
At an open counter, Claudeworth offers `quote-goods` in the clerk's speaking turn:
a customer can `converse`, the clerk checks the list then replies with prices, and the customer
gets the quote ids and can `buy` on their next line, before speaking (a speaking-turn tool for a
customer with unspent quotes at that shop), or later in that same turn. Anyone's speaking
turn also offers `recommend`, to someone in that conversation, so whoever is asked for someone
can answer with a real one on their line instead of making up a name.
`buy {quote-ids hand-over from?}` is free (it doesn't end the turn) and separately debits money for up to 10 quotes at once, checked as a
whole, and creates for each counter quote one portable item owned by the paying account
(`"household"` by default, the buyer's id with `from "own"`), a parcel of the whole quantity, with two aspects: `:amount`, the amount
bought ("20 × 1 lb"), where work can later say what's left, and `:state`, the appraiser's
`condition` ("fresh, dry"). It is `:consumable?` when the appraiser says the goods are used up in
use (food, fuel, soap; not tools or crockery). The appraiser's `unit` (at most 30 characters) is
short so the amount fits an aspect; its `condition` is at most 80. `hand-over` is required:
"take" puts the parcels in the buyer's hands ("Hale buys … at the General store, and takes the
goods away."); "leave" puts them at the shop, paid for, with a `:waiting` marker for the buyer kept
by the clerk (see Items), "… and leaves the goods there to be collected or sent up." Leaving works
at every shop: someone collects the goods, or the clerk hands them over with `give`, or at a
delivering shop sends them up (below). Only the buyer's view lists them, under `waiting-at-shops
[{item amount at}]` (left out when empty); at the shop `location.here.items` marks each
`waiting-for` the buyer, and `here.service` says such goods are paid for and kept until collected
(or sent up). `buy`'s reply says where the goods are now. No fixed inventory, bulk counters or bargaining; delivery is below. Amounts are integers in the pack's
smallest unit (England: old pence); world-file starting funds/purses and architect bridge prices
use its authored unit (England: whole pounds). See **Money and private accounts** below.
All Claudeworth characters can buy and commission from the shared household account and
see its balance. Both actions take optional `from "household"` (the default) or `from "own"`:
the latter spends only the actor's own account, refusing a missing account or insufficient balance.
Goods bought from it belong to that person, including goods left at the shop, ordered for delivery
or sent up later. No tool can spend another person's account, and there is no `pay` action.
There is no spender-role allowlist: authority to spend is a social decision
for the agents, not an engine permission. Buyer-bound quotes, affordability, plan access,
co-location and opening-hours checks still apply.
Old Claudeworth runs are intentionally unsupported after this contract change.

Claudeworth also reuses this counter service for its draper, publican and postmistress (and the
medium world for its baker, poulterer and fishmonger, whose fish stall is a `:stall`): each
position has `:shop-clerk`, and each location uses `:services #{:general-store}` (the post
office also has `:post-office`) with its own `:store-profile` and `:hours`. Despite the service
name, the profile determines the trade. It covers physical purchases only: cloth, refreshments,
stamps and stationery, not repairs, haircuts, postal orders, telegrams or room hire. Cottage
trades and the forge use their own service markers. Their repairs, sweeping, hairdressing and washing use ordinary
`spend-time` on actual items, places or people; no paid-service or mail-transport contract is
implied. Each resident has a bedroom and routine just like the existing shopkeepers.

**The post, a stopgap** (`manor.features.post`; why in `docs/investigations/letters-and-post-investigation.md`).
Someone whose position has the `:dispatches` capability (England: the postmistress), at a
location with the `:post-office` service, can `dispatch {item to}` something they carry
themselves: free, offered only there and only while they carry something, and on their line
in a conversation. The item and everything inside it leave the map in one `:post/dispatched`
event (seen by those present), recorded under `:items-gone` with the fate "in the post to …".
Nothing arrives anywhere and no reply comes; it exists so a posted letter doesn't stay in the
postmistress's hands forever. Identity-bound items (a written character, goods waiting at a shop) and fixed things can't be
sent. With an `amount`, part of a lot she carries is sent and the rest kept (see Moving part of
a thing); the event's data then has `:amount`, read after the name. The rules get a "The post" section only when
the world has both a post office and a position that dispatches. All its words are templates
(`docs/post/dispatch.md`, `fate.md`, `reply.md`, `rules/sections/post.md`), which a pack may
override; a pack that sends letters some other way (a palace gate, a courier's office) gives
`:dispatches` to that position and `:post-office` to that place. A world's `:roles` entry that
sets `:capabilities` replaces the set, so restate `:dispatches` with it.

**Deliveries** (`manor.features.deliveries`, design in `docs/archived/deliveries-design.md`). A shop
sends goods out when its location has a `:delivery-profile`: at most 400 characters, describing
its delivery scope in general terms, never a list of goods (so it doesn't suggest purchases).
A `quote-goods` line may set `deliver true`; at a shop without a profile such a call is refused
before any model call. A delivery quote is for goods too large or too many to carry away (smaller goods bought at the
counter can be left and sent up, below). The appraiser sees the delivery profile and which lines are for delivery,
judges those against it (larger quantities and goods too big to carry are fine when it covers
them) and gives each available one `lead-hours` (1–120); a delivery line without it gets the
usual correction. The quote records `:deliver {:lead-hours :to}`, where `:to` is the delivery
place, hiring's `:meeting-place`. `buy` takes counter and delivery quotes together: a delivery
quote, whatever `hand-over` says, emits `:deliveries/ordered`, which pays at once and keeps the order under
`[:state :orders]`, due at `deliveries/due-round` (at least next round, moved to the shop's next
opening time when it falls outside its `:hours`). It's entered in the order books (below); the
buyer and the clerk see it under `orders` only when it's in neither book they see. The order's id is the engine's alone: no tool takes it, so neither the view nor
the `:deliveries/ordered` narration shows it (characters shown "order-312" took it up as a
reference number in their talk). With them, `buy` emits `:deliveries/in-hand`, seen only by the
clerk: the buyer's order (goods and due times) is in hand, made up and taken to the delivery
place by the courier when due, with nothing for the clerk to make up, pack or carry.

**Order books** (`manor.core.purchases`). Every purchase is recorded in
`[:state :purchases]` by the reducers of `:shop/bought`, `:deliveries/ordered`, `:sent-out`,
`:sent-up` and `:arrived`, so its status follows its goods: taken away, waiting at the shop,
collected, to be delivered, delivered. Everyone of the household (`positions/household-member?`)
sees `household.orders`, what was bought on the household's account; whoever keeps a shop
(`:shop-clerk`, the shops among their position's `:workplace`) sees `shop-orders`, its sales and
sends on any account. Both are shown even when empty: the latest 6 entries and every delivery
still to come, each entry the lines bought together (`from`, `for`, `bought`, `goods`, `total`,
`status`, and `sent-up-by` for a delivery to come). `orders` keeps only the pending orders a
person is party to that are in no book they see (own-purse deliveries, mostly). The shopping
rules say what the books show (`rules/sections/shopping-order-book.md`). Works paid from the
household's account are in its book too: records of `:kind :work` kept by the reducers of
`:works/accepted` (`purchases/work-accepted`), `:works/done` and `:works/failed`
(`purchases/work-settled`), each its own entry (`work` "work-1: …", `done-by`, `ordered-by`,
`agreed`, `price`, `status`: agreed and paid, done (with faults), or came to nothing), always
shown while accepted. Own-purse works aren't in it. Payments with `pay` from the household's
account are in it as records of `:kind :payment` (`purchases/paid`, from `:money/paid`'s reducer),
each its own entry (`payment` "to <name>, for …", `paid-by`, `paid`, `amount`).

`deliveries/install` also sets hooks, so the judges see what was really ordered.
`:items :orders` (`deliveries/judge-orders`, `(fn [world id] {...})`) gives a map of keys for
the work judge's scene and the finder's `searcher`: the person's books as `household_orders` and
`shop_orders` (each even when empty) and, when there are any, the other pending orders they're
party to under `orders` (goods, shop, buyer, delivery place, due time and `sent_up_by`). The
judge brief's `brief-deliveries.md` has the judge say an order the work touches is in hand, never
leaving a parcel of it here, and say work on an order no book shows has bought and sent nothing.
`:items :finder-brief` (`deliveries/finder-brief`, `judges/finder-deliveries.md` where a shop
sends goods out) has the finder rate a pending order's goods impossible to find. `:order-books`
(`purchases/judge-books`, `(fn [world member-ids] {...})`) adds the members' books to the
conversation judge's scene, and `judges/conversation-orders.md` to its instructions.

**`send-up {items? goods? for? within-hours?}`** is the shop's keeper's tool for sending goods
up whenever they choose: from their own shop (`shop/sending-reason`: someone who can keep a
shop, at a general store with a delivery profile, open or not, since `due-round` moves a late
order to the next opening), with or without the customer there. It's a free action that calls
the `:shop/send-up` adjudicator and returns its result. It takes either or both of:

- `items`, goods bought and left at the shop (up to 10, each once, shown as waiting at this
  shop, with nothing in them), due within `within-hours`, 1 to `deliveries/send-up-max-hours`
  (3, kept low for now; default 1). There's no appraisal and no payment: the goods are paid
  for. Its `:deliveries/sent-up` event, seen by everyone at the shop, removes the items
  (`items/remove-items`, fate "sent up by the shop's courier") and adds an order for each, id
  `order-<item-id>`, for the person it waited for, carrying the item's name, description,
  aspects, owner and consumability: "Briggs sends up tin of silver polish (one) for Hale from
  the General store, to be delivered at the Carriage sweep by 13:30."
- `goods`, new goods (up to 10 lines of item and amount, as `quote-goods` takes them) with
  `for`, the id of the person they're for, anywhere in the world. They're appraised as
  delivery lines (the appraiser gives each its `lead-hours`), and with no lines no call is
  made. Lines it refuses are announced as `:shop/goods-refused`. If the household account
  covers the rest, `:deliveries/sent-out` debits it and adds an order for each (owner
  household), seen by those at the shop and by `for`: "Briggs sends up sugar (3 × 7 lb) for
  4s by 15:00 for Mr Merrick from the General store, charged to the household account, to be
  delivered at the Carriage sweep." If not, every line is refused with "the household
  account can't cover …", never the balance, which a shopkeeper doesn't know. The shopkeeper
  decides what the house asked for, as anyone decides whether to spend the household's money
  (Claudeworth decision 4); the rules say a dispute is between the house and the shop.

The clerk's reply narrates what was sent or refused, and says the courier takes the goods up
when due with nothing to make up, pack or carry. At a shop without a profile it's refused ("…
doesn't send goods out; hand them over when they're collected"). Claudeworth's
`speaking-actions` offers `send-up` on a line to the keeper of a delivering shop at it, as it
offers `buy` to a customer with unspent quotes at the shop, so "he'll have it up within the
hour" can be done as it's said. A line may use each tool that calls out once, so the keeper can quote
the counter goods and send up a line refused as too much to carry before speaking.

The `deliveries/arrivals` system, at round start, adds each due order's parcel
at the delivery place (owner household, the quote's `:amount` and `:state` aspects, or for goods
sent up the item's own owner and aspects under a new id, as the old one is never given out again; `:consumable?`, and
`:order-id`) and emits `:deliveries/arrived`, heard by everyone within walking distance of that
place. Install it with `deliveries/install`, after `hiring/install` (it uses the meeting place,
the people bridges and adjudicators, and the agent cap). Claudeworth's general store,
butcher and draper deliver; the general store uses `:courier :carrier`, while the butcher and
draper use the default errand boy.

Each delivering shop has one **courier**, under `[:state :couriers shop-id]` (`{:person
:position :agent-id :arrived}`; not a contact), using the location's `:courier` position
(default `:errand-boy`; the scenario checks it's in the positions table). The system's
`:compose` names every delivering shop's courier in round 1 with `people/person-record` (the
people server only, no model call), so the shop can say who sends orders up: each entry in
`orders` has `sent-up-by`, "Stephen Dobbs, the General store's carrier" (the shop's own view
doesn't name him, so he isn't taken to be at hand). That is the courier's only presence in prompts
until they first deliver. The first time a shop's order is due, compose writes the person
(`people/write-person`: appearance and polish) and the courier is spawned at the delivery place
with `people/spawn-spec`, its spawn `:system` because it holds a private persona, a post naming
the order's clerk as employer ("carries for the General store (general-store)"), and a
one-entry routine, waiting by the delivery there. With the scenario's `:hibernate`
(Claudeworth's routine rule) that keeps them out of play, with no model calls, whenever nobody
else is at the delivery place: they are put out of play as they arrive if nobody's there, and
wake when someone comes. Later deliveries bring the same agent back (`:people/returned`), or keep one
who is still here; each arrival resets `:arrived` and rewrites their situation with what they
brought. A courier goes home (`:people/departed`) once `courier-leave-after` (2) rounds pass
since they arrived or last conversed (`arrivals/idle-rounds`), except while
they're a guest here (`visitors/visiting?`), who decides for himself. With no room
under the agent cap, or a retired courier, the goods come without one; a person made but not
yet spawned is kept for the next delivery.

#### Replies and arguments

**Replies.** Without a `:reply`, an accepted call replies its result as JSON when it has one
(a `:run` or the shorthand), else `"ok"` for one that doesn't end the turn and `"done"` for one
that does; an `:act` replies that it waits for the operator. `:reply` has one signature per form:

- a plain `:effect` action: `(fn [world actor args] data)`;
- an action with `:run`, `:react` or the shorthand: `(fn [world actor args outcome] data)`, where
  `outcome` is `{:result r :events [...]}`: the stamped events emitted since the call began (for
  the shorthand, its `:on-result` events; with `:react`, the answers' events too).

`world` is the world after the call, as the actor knows it, so a reply can report what changed
(an allocated item id) or simply show something (`look`) without exposing internal odds. A string
is sent as is, anything else as JSON. The reply goes only to the caller and is kept in the llm
log; it isn't an event, so anything that must be remembered or replayed belongs in the events.

Refusals and errors:

- `rejected: <reason>`: the call was refused and nothing happened: a `:valid?` reason, an
  `:admission` that didn't allow it, a spent `:per-turn` limit, a tool not offered in this turn.
- `error: ...`: only for malformed arguments (`invalid arguments: ...`), an unknown tool, and a
  failed enquiry (`error: The enquiry failed; try again later.`, unless the adjudicator has a
  `:failure-reply`).

**Arguments:**
- Use plain malli types that convert to JSON Schema: `:string`, `:int`, `:double`, `:boolean`,
  `[:enum "a" "b"]`, `[:vector :string]`, nested `[:map ...]`, `{:optional true}` entries, and
  `{:min :max}` properties. Avoid arbitrary predicate functions; they don't convert to JSON Schema.
- Prefer string enums and string ids. JSON has no keywords.
- Models often send `snake_case` or `camelCase` keys. The decoder normalizes them to kebab-case and
  silently drops keys the schema doesn't declare. On a validation failure, the model is told the
  error, the expected parameter names, and any ignored keys.
- A string or collection outside its `:min`/`:max` gets a reason that says how to fix it: `text is
  1043 characters; the limit is 1000 - shorten it by at least 43`. To leave slack, set
  `:advised-max` below `:max`, state the advised limit in the `:doc`, and oversize values are
  advised down to it: `say` is `[:string {:min 1 :max 1500 :advised-max 1000}]`. A string with
  an `:advised-max` has no `maxLength` in the tool schema, so the `:doc`'s number is the only one
  the model sees; `:max` is still enforced.
- Keep each `:doc` short and concrete. Say what `give-*` and `want-*` style fields mean.

**Validation:**
- `:valid?` returns `nil` (allowed) or a human-readable reason. The reason is shown to the model,
  which can retry within its step budget, so make it actionable:
  `"you must be at Fields (fields) to plant"`, not `"invalid"`.
- Check everything the effect relies on: holdings, location, existence of the target, and that the
  target is still active.
- Gate by location in `:valid?` (discoverable: the model learns where to go). Use `:available?`
  only when a tool truly makes no sense (e.g. `move` while travelling).

**Effects:**
- Pure: read the world, return a vector of events. Never mutate anything or do I/O.
- `:actor` is filled in automatically if you omit it.
- Randomness: `(manor.rng/roll world [(:round world) actor :purpose] n)` gives an int in `[0, n)`
  determined by the run seed and the key. **Record the outcome in the event data** (e.g.
  `{:yield 15}`). Reducers must never roll.
- Effects may return engine events too: `(manor.core.spawn/spawn-events scenario world spec)`,
  `{:type :agent/retired :data {:id .. :reason ..} :visible-to :all}`,
  `{:type :run/pause-requested :data {:reason ".."} :visible-to :operator}`.
- Ids for new things should be deterministic, e.g. `(str "offer-" (inc (:seq world)))`.

**Built-in actions** (merged before yours; define one with the same `:name` to override it):

| Action | Roles | Kind | Behaviour |
|---|---|---|---|
| `pass` | all | final | does nothing |
| `carry-on` | all | final | only offered to an interrupted agent: keep the occupation and ignore the interruption |
| `note` | all | free | private note, shown to the agent every round (last 15) with the date and time it was written ("Saturday 15 October at 21:30"); told 400 characters, accepts 500 |
| `set-goals` | all | free | replaces the agent's private `:goals` (at most 10, each told 200 characters, accepts 300; empty clears), shown only to them under `### Your goals` with when they last reviewed it and, after each goal, when it was first set (`:goals-since`, by the goal's text: one kept word for word keeps its date, a reworded one counts as new); once per turn. Every `:goals-every` rounds (default 16; 0 = never) and until they first set some, their turn closing asks them to review the list (`manor.core.goals`). A world file or spawn spec may give starting `:goals` (at most 10, each at most 300 characters), counted as reviewed in the round they're spawned; the exported `map.edn` writes the live ones back. Put a character's standing aims there rather than in their situation, persona or circumstances. Drop it with `:exclude-actions [:set-goals]` |
| `journal` | all | free | adds an entry of at most 2 lines (each told 200 characters, accepts 300; none if nothing was notable) to the agent's private `:journal`, shown only to them under `### Your journal`, every entry, oldest first, with the date and time it was written; entries can't be changed. An entry falls due at each of the run's `:journal-at` times (default `["12:00" "21:00"]`; `[]` = no journal and no tool): from then their turn closing asks for one covering the time since their last, until they call it. Nobody is asked while asleep or busy, so the evening's entry is written before bed or on waking, and it covers everything since the last one. The tool is always listed (so the tool list stays the same for the cache) and refused when no entry is due (`manor.core.journal`). Drop it with `:exclude-actions [:journal]` |
| `say` | all | free | heard by everyone in the same place (everyone, without locations); told 1000 characters, accepts 1500; once per turn, shared with `whisper` (`:limit-key :speech`) |
| `whisper` | all | free | private to one agent; requires being together if both have locations; same limits, and shares `say`'s once per turn |
| `converse` | all | converse (free) | draws up to 3 people here into a conversation within the turn (see Conversations); once per turn and per round |
| `move` | all | final | follow a route (see Locations); only offered when the agent has a location |
| `look`, `take`, `put-down`, `give` | all | free | only when the scenario has `:items` (see Items) |
| `spend-time`, `work-on` (alias) | all | final | only when the scenario has `:items` (see Items) |

Override a built-in by defining an action with the same `:name`, or leave it out with
`:exclude-actions #{:move :whisper}`. Exclusion applies to scenario actions too, so a world
reusing a larger scenario can omit tools that make no sense there.

No action speaks for the world from outside it: there is no tool for reaching a game master, no
announcement to characters, and no character-facing tool that changes the map or the cast.
Those are operator commands.

### One home per fact

Every fact about the world (places, distances, opening hours, bedrooms, names, the setting) should
live in exactly one place, and everything agents read should be derived from it. With a world
file, that place is the world file: if the abbey moved farther away, editing its route should be
enough. So:

- Put the setting and each role's flavour in the world file too, read them into `:state` at
  `:init`, and build the brief with a function (see `:roles`). Keep the rules of play in code,
  with their numbers taken from the world and the actions.
- Show places, journeys and opening hours in `:observe`, computed from the map
  (`space/distance`, `space/area`, the locations' own keys), rather than in briefs.
- Build `:valid?` reasons from the current world: look names up (`(:name (space/location world
  id))`), list ids that would work, and never write a place name into a reason.

Mock policies and their tests are exempt: they're scripts for one particular world.

### Tool descriptions are mechanics

A tool's `:doc` should be true for every role that has it and on any map: say how it works, not
where things are. No place names, area names, role names or distances. Point at the view
instead: "Walk to any place listed under `walkable` in your view", "`journeys` in your view shows
how long each takes". The engine appends the kind hint ("Ends your turn." or "Free: does not end
your turn.").

### Events and reducers

Event shape (returned by effects, ticks and hooks; the engine stamps `:id` and `:round`):

```clojure
{:type :treasure/dug                 ; namespace it with your scenario name
 :actor "iris"                       ; optional (filled in for action effects)
 :data {:at "cave" :found? true}     ; plain EDN data only: no functions or objects
 :visible-to #{"iris" "omar"}}       ; :all | #{agent-ids} | :operator | :system
```

- **Visibility:**
  - `:all`: everyone.
  - A set of ids: those agents, plus the operator.
  - `:operator`: the operator only (the panel, the transcript); never in a character's prompt.
  - `:system`: operator only, never in any prompt.

  **The default if you omit it is `:operator`**, which hides the event from agents. Always set it
  deliberately. For things that happen at a place use `(manor.core.space/here world actor)`. For a
  private outcome use `#{actor}`.
- **Reducers:** one per event type that changes state.
  ```clojure
  (defmethod manor.world/apply-event :treasure/dug [world {:keys [actor data]}]
    (assoc-in world [:state :found-by] actor))
  ```
  Reducers must be pure and depend only on the world and the event: no clock, no rng, no I/O.
  Event types without a reducer are informational (e.g. speech).
- Engine-owned world keys: `:round :seq :agents :space :pending-bridges :pause-requests :usage
  :clock`, and `:items` (and `:item-jobs`) once a world has items.
  Scenario reducers should only touch `:state`, unless deliberately using engine semantics via
  engine events.
- **Perception and audience** (`manor.core.audience`, the one place that settles who took an
  event in, in two stages). *Recorded visibility*, once, at `emit!`: an event type may say which
  sense it's perceived by, with
  `(defmethod manor.world/perceived-by :treasure/dug [_] :sight)` (`:sight`, `:hearing`, or nil,
  the default). Before stamping, `run/emit!` (`audience/perceivable`) drops from a set audience
  everyone unconscious, and those who lack the sense (see Physical status); the actor is always kept, and
  `manor.world/done-to` names others never dropped for lack of sight (`:item/given`'s recipient,
  the `:from-person` of an `:item/taken`, and `:person/acted-on`'s `:on` people).
  `:all`, `:operator` and `:system` are never trimmed, and the stored audience is the trimmed one, so
  replay is unaffected. Tagged so far: speech (`:agent/said`, `:agent/whispered`, Claudeworth's
  `:agent/called`) and muffled noises (`:person/muffled`) are heard; moves, departures, arrivals and placings, occupations (work
  starts, falling asleep), items taken, put down, put in, given, found or not found, and status
  changes and immediate acts are seen. Untagged events reach everyone in the audience who is conscious.
  *Attending now*: a sleeper or someone out of play stays in the recorded audience (their prompt
  shows what happened in their room), but a judge or decision model that asks whether someone
  heard, saw or read something asks `audience/attending?` (active, conscious, not asleep, not
  hibernating), `audience/took-in?` (in the recorded audience and attending) or
  `audience/onlookers` (everyone but the actor who took a sight in). Don't repeat those checks.
- **Subjects:** an event type whose data names a place or thing by id declares them, beside its
  reducer, as typed subjects:
  ```clojure
  (defmethod manor.knowledge/subjects :treasure/dug [{:keys [data]}]
    (manor.knowledge/typed :location [(:at data)]))   ; [[:location "cave"]]; [:item id] for things
  ```
  That's how a hidden place or thing seen is noticed (`knowledge/subjects-involved`, below); nothing
  guesses ids from an event's data. `test/manor/events_test.clj` reads `src/` and fails when an
  event seen by a set of people has no method and isn't in its commented allowlist of sights that
  name no place or thing, or when an event someone may read has no narration.
- Multimethods are global. Namespace your event types (`:treasure/...`) so scenarios can't collide.

### Narration

Every event type an agent can see should have a description. That text *is* what agents read in
"Recent events you witnessed".

```clojure
(defmethod manor.narrate/describe :treasure/dug [{:keys [actor data]} names]
  (str (manor.narrate/who names actor) " digs at " (manor.narrate/place names (:at data)) "."))
```

`names` resolves agent ids (`narrate/who`), location ids (`narrate/place`), things
(`(get names [:item id])`), what lies between two places (`[:between id]`) and rounds
(`(narrate/at names round)`: a short time, "09:30" or on another day "Sun 07:00"). Without a method
you get a generic `"Iris: dug {:at ...}"`. Write descriptions so they read correctly for everyone
who can see the event.

**Name places and things by id, never from the event's data.** A reader's `names` are built from
the world as they know it (`manor.knowledge/world-for`), so a hidden place or thing they don't know
of reads as a neutral phrase (`knowledge/unknown-place.md`, `knowledge/unknown-thing.md`), and so does
a record between two places that leads to a hidden place they don't know. A name stored in `:data`
would print the hidden name to everyone. Keep a recorded name only as the fallback for an id the
reader's world never had (`(get names [:item id] recorded-name)`), as the item narrations do for a
thing that has since gone.

### `:observe`

`(fn [world agent-id] map)` returns the agent's private view, sent as JSON every turn. The engine
adds:
- `:time` ("Saturday 15 October 1904, 09:30")
- `:you {:id :name :role}`, merged with whatever you put under `:you`
- `:location {:here .. :exits [{:to :name :travel-minutes}] :people-here [..]}` when the world
  has locations, or `{:travelling {:from :to :to-name :arrives}}` (`:arrives` a time) while in
  transit. People who are occupied have `:doing` ("asleep").
  It also has `:last-seen [{:id :name :place :at :went}]` once the agent has parted from
  someone: for each active person not with them now, where and when they last saw them, most
  recent first, and `:went` (a place name) if they saw
  them go. See Space.

Rules: include only what this agent may know: its own holdings, public facts, and things at its
location. This is the fog of war. Never return another agent's private data. Keep it compact; it
is sent on every model call.

### `:reference` and how a request is laid out

The provider caches prompts: a request that starts the same way as an earlier one pays about 2% of
the input price for the shared start. So requests are laid out with what rarely changes first:

1. the system message: one preamble for turns and conversations alike, the role's `:brief`, who
   they are, their situation, `## Reference`, the agent's `:reference` as JSON, and last
   `## Special Instructions`, when the agent has any;
2. the tools, in declaration order, with actions that have an `:available?` check last;
3. the user message: the recent events (oldest first), then `# Now:` with the time, the
   `:observe` view, `## Your records` (the journal when it has entries, the goals when they have some or can set them, the notes), and last what is asked now (`## Your turn`, or `## The
   conversation` with how to answer).

On a speaking turn the same visible event window is split at the start of the conversation.
Older events stay first; events witnessed since it began (including actions between lines) come
just after the records and before the speaking instructions. That way a new line needn't break
cache reuse of an unchanged view. The view and records are still current on each speaking turn.

The event window shows at least `:event-window` events and fewer than twice that: its start
jumps forward only every `:event-window` events, so between jumps it just grows at the end.

`:reference` is `(fn [world agent-id] map)`: what the agent may know that rarely changes, such as
the places by area or a catalogue of positions. Anything in the system message that changes
makes the provider re-read everything after it (tools, events and view), so keep what changes
often in `:observe`, and don't put it in a `:brief` function either. Claudeworth's `reference`
has its places and hiring's meeting place and positions. The same privacy rule holds as for
`:observe`: only what this agent may know.

`## Special Instructions` holds notes for steering one agent's behaviour in a run: the agent's
own `:special-instructions` (a string in the world file or spawn spec, kept on the agent; no
length limit), then, after a blank line, the notes their `:temperament` gives them (one bullet
an aspect; see "People and traits"), then what the scenario's `:special-instructions`
`(fn [world agent-id])` returns (a string or nil). With none of them, the heading is left out. Only
that agent's own prompt shows them, in its turns and speaking turns alike: not other agents, the
interpreter or the judges. They are meant to stay the same for the whole run (they sit in
the cached system message); the hook must be pure like `:reference`.

### `:systems`

World processes that run at the start of every round, in order, before any agent acts. Each sees
the world as changed by the previous systems.

```clojure
{:name :weather
 :bridge :open-meteo/daily                  ; optional
 :bridge-args (fn [world] args)             ; required if :bridge
 :tick (fn [world bridge-response] [events])}
```

`bridge-response` is `{:result r}`, `{:error msg}`, or `nil` (no bridge). Handle the error case
with a sensible fallback (the village uses neutral weather). Bridge calls made by systems are
recorded as `:bridge/called` events, seen only by the operator.

A system needing several dependent calls out, or model calls, gives `:compose` instead of
`:bridge`:

```clojure
{:name :deliveries/arrivals
 :compose (fn [world {:keys [bridge adjudicate]}] result) ; may call out; changes nothing
 :tick (fn [world compose-response] [events])}           ; pure, as always
```

`services` are those of an action's `:run` (see `:actions`): `bridge` and `adjudicate`,
with the run's budget checked before each call and every call recorded, as agent `"system"`
(adjudicators use `:judge-model`, character writers the run's `:model`). `compose-response` is `{:result r}`, or `{:error msg}`
if compose threw, which also records an operator-only `:adjudication/failed`. Compose runs
every round, so it should return nil without calling anything when there's nothing to do.
Everything it produced must reach the world through tick's events: replay never composes.

Travellers still exist while in transit; systems that iterate agents (upkeep, wages) include them
unless you filter on `(:travel agent)`.

### `:bridges`

The only way to touch the real world.

```clojure
{:open-meteo/daily {:doc "Historical daily weather"
                    :call (fn [args ctx] result)   ; may throw; may block (timeout applies)
                    :timeout-ms 20000              ; default 15000
                    :max-chars 4000}}              ; results over this are truncated to a string
```

- `ctx` is `{:run-id :run-dir :opts :mcp}`. Write files only under `run-dir`.
- Results must be plain data (they are stored in the event log and shown to models as JSON).
  Exceptions and timeouts become `{:error msg}`.
- Use `manor.io.bridge/get-json` (JDK HTTP client) for simple GET APIs. Don't use http-kit's client
  (it broke on gzip responses).
- Provide `:offline-stubs` with the same signature so `{:offline? true}` runs need no network.
- Treat results as untrusted input: keep them small and structured.

#### MCP bridges

A bridge can be a tool on an MCP server instead of a function. The bridge args become the tool's
arguments; the result is the tool's text content (or its structured content, if any). A tool
error becomes `{:error msg}`.

```clojure
:bridges {:pi/send-message {:doc "Message the caller's own pi session"
                            :mcp {:server :pi :tool "send_message"}
                            :timeout-ms 300000
                            :max-chars 3000}}
:mcp-servers {:pi {:command ["node" "mcp-servers/pi/server.mjs"]   ; relative to the repo
                   :env {"PI_MCP_SYSTEM_PROMPT" "..."}}}
```

- Only the stdio transport is supported. Each server is one process per run, started on the
  first call and closed by `stop-run`. Its stderr goes to `<run-dir>/mcp-<name>.log`, and it gets
  `MANOR_RUN_ID` and `MANOR_RUN_DIR` in its environment.
- Server settings merge per server: the scenario's `:mcp-servers`, then `config/mcp.edn`
  (machine-specific, gitignored; see `config/mcp.example.edn`), then the run option
  `:mcp-servers`. `:env` maps are merged.
- **Safety belongs in the server.** The engine only decides *which* tool an action may call (only
  tools named in `:bridges` are reachable) and with what arguments.
- **Choose identity-bearing arguments in `:bridge-args`, never from the model.** For per-agent
  state such as a pi session, pass the actor id: `(fn [_ actor args] {:session actor ...})`.
  Otherwise one agent could address another's session.
- Query results reach only the caller's current turn. The `:bridge/called` event the agent sees
  later doesn't contain the result. If the agent should remember it, emit a private event from
  `:on-result` with a `describe` that includes it (the quiz does this).
- If the server reports `_meta {"manor/cost" usd}` in a tool result, the engine adds it to the
  caller's usage, so it counts towards `:max-cost`.
- Replays and loads read the recorded results; they never start servers. Servers with their own
  memory (pi sessions) keep it across loads; a branch gets a new run directory and therefore
  fresh pi sessions.

#### The pi MCP server

`mcp-servers/pi/server.mjs` (Node, no dependencies) has one tool, `send_message {session,
message}`. Each session is a long-lived `pi --mode rpc` process with its own workspace
(`<run-dir>/pi/<session>/`, also its working directory) and a persisted conversation. Its
settings are environment variables (documented at the top of the file): `PI_MCP_COMMAND` (for
example a sandbox wrapper), `PI_MCP_MODEL` (default `deepseek/deepseek-v4.1-flash-1017` via
OpenRouter), `PI_MCP_TOOLS` (pi tools allowed; default none), `PI_MCP_ISOLATED` (default on: no
extensions, skills, context files or MCP inside pi), `PI_MCP_SYSTEM_PROMPT`, timeouts and limits.

### Locations (`manor.core.space`)

When `:init` returns `:space`, the engine provides:
- agent positions (`:location` on the agent; `nil` while travelling)
- the `move` action. A route with `:travel 1` is immediate (the move is the agent's action for the
  round). `:travel n` > 1 puts the agent in transit: it skips its turns and arrives at the start
  of round current+n. A route with `:travel 0` joins places next door to each other (the rooms of
  a house); `move` along it is immediate too. Places joined by `:travel 0` routes form an
  *area*, and a scenario can offer a free action to walk anywhere in it (see `space/area`).
  The ruleset's `walk` records in its `:agent/moved` the places passed through, `:via` (the
  fewest, `space/walk-path` without the destination, in order; absent when the destination is
  next door), and its party's moves carry the same `:via`. It is a record only: nobody in those
  places sees the move, and the narration doesn't mention them.
- **A walk can be stopped** (docs/archived/traversal-design.md). The ruleset's `walk` is free while it
  meets nobody who could stop the walker, and no record of what lies between two places on its
  way (see "What lies between places" below); with someone (`traversal/asks?`: in the place left, a
  place passed through or the destination, busy, awake, not hibernating or interrupted,
  conscious, alive and not of the walker's party) its `:run` (counted against its own `:per-turn`)
  asks the decision model once (`"decision/traversal"`, one noul per candidate; the ctx gives a
  mock `:question-of`, candidate id to question id). The state names each place's `walk`
  (`"leaving"`, `"passing through"`, `"entering"`) and gives the walker and every candidate
  `recent`: what that person lately saw (this round and the one before, at most 15 lines, the
  narrated lines their own prompt shows; `traversal/recent-rounds`, `recent-cap`), read through
  the `:run`'s `services` `(events)`. The state also gives the walk's `route`, the names
  of its places in the order walked. The judge asks whether the candidate would halt the walker as the
  walk meets them, for either of two kinds of reason: this route makes a movement they have
  reason to prevent (not simply whether the walker is welcome; denying access does not imply
  keeping someone from leaving), or they still have something to tell, ask, give or do this
  particular walker, as their activity or what they lately saw shows (what has already been
  told or given is no reason again). A previous stop isn't itself a
  hold, and permission or refusal is weighed only for the movement it concerns. In the first
  place in the order met (the place left, the
  places passed through, the destination) where anyone is over a half, the likeliest of them
  (`traversal/first-stopper`) stops the
  walker, and they and their party always stand in the stopper's place: in the place left,
  they don't leave (no `:agent/moved`); in a place passed through or the destination, they
  move to it (`:agent/moved` with that `:to` and the places before it as `:via`).
  `:traversal/stopped` follows (`:actor` the walker, data `:by`, `:at` the stopper's place,
  where the walker now stands, `:to` where they were heading, `:activity` the stopper's
  activity when asked, `:probability`), seen by the people there, the walker and their party
  (by sight; the stopper always), with no reducer: the move, if any, changes the world. Nobody stopping them, the walk
  is as a free one. The world is read again after the call: if the walker is no longer where
  they set off from, the way changed, or the stopper left their place, nothing moves and the
  walker is told to walk again. A failed call is a failed enquiry (`:adjudication/failed`, task
  `:walk`), and the walker stays. The reply to a walk that arrives is the arrival view of the
  destination, as JSON. The reply to a stopped walk, moved or not, is one string: first the
  fixed line "Stopped at <place> by <name> who is <activity>." (`<place>` is `:at`, where they
  were stopped and stand; `traversal/you-stopped.md`, filled by `traversal/stopped-line` from the
  event's data; no reason is given), then, on the next line, the arrival view of the place they
  stand in, as JSON; it uses up a walk as any walk does. The walker keeps their turn: they may
  walk again, speak or act. Everyone who sees the event, the walker in later prompts included,
  reads "<walker> is stopped at <place> by <name> who is <activity>." (`traversal/stopped.md`).
  Both read only the event, so they stay true however the world changes later.
  **Whoever stops a walker reacts at once** (`walk`'s `:react`; docs/archived/traversal-design.md,
  section 12): within the walker's turn, in a short call of their own that keeps their
  occupation, they answer `let-pass {text?}` or `stop-them {text?}` (the closing of their
  request is `agent/stopped-someone.md`, worded neutrally: one may keep someone to do them a
  service as well as to turn them away; rendered for `:tools`, as `ask-along`'s answer is).
  `let-pass` ends the answer: it records `:traversal/let-pass` (`:actor` the stopper, data
  `:walker`, `:at`; seen there) and the walker goes on at once, with no further decision
  call: to the next person on the way who would also stop them (`:stoppers` in the
  decision's result, `traversal/stoppers`: the likeliest in each place over a half), who
  reacts in turn, or else to the destination. `stop-them` is free: it records
  `:traversal/kept` (same data) and sets the stopper's activity aside as an interruption
  does (`:agent/interrupted`, `:by` the walker); the answer then goes on as a turn of the
  stopper's own (the asking's `:turn`), with their ordinary tools (no conversation, no
  `:handoff` action), `let-pass` and the reaction's own `pass`, under the run's `:max-steps`.
  `stop-them` stays among those tools though it is spent (a second call is
  refused by its `:per-turn`), and its reply repeats any words said with it and says they were
  heard: a model that no longer finds the tool it just called takes the call for a failure and
  says the words again. Free actions and queries leave the activity set aside; the turn-ending
  action that ends the answer decides it: `carry-on` and `let-pass` return to the activity,
  anything else ends it (`spend-time` to take up something else; `pass`, which here records
  `:traversal/held` and reads "<name> stops <walker>."), and with nothing done they return
  to it. No answer at all leaves the walker stopped. The
  walker's reply then holds every stopped line and, in order with them, what they saw
  others do since (words said, that they were kept or let pass), before the view. The mock
  answers `stop-them`, then `carry-on`; a scenario's `:mock-asked` (ctx `:asked {:by :action :mock}`, action `:walk`)
  or a policy handed in answers otherwise.
  **Keeping a place** is being engaged in an activity there (`spend-time`, or a world file's or
  routine's occupation): the rules tell agents so in one general sentence, and the decision
  model reads the activity's text to judge whom it stops. A person meant to keep a place must
  not be hibernating (decision 3.6): a hibernator is never a candidate, so in a world file or
  mock day, give them a timed activity or keep them out of `:hibernate`'s routines, and an idle
  person stops nobody. Agents' text says only that someone where they are, on the way or where
  they are going may stop them, and nothing of which way a walk goes or of the places it passes
  (docs/archived/traversal-design.md, section 6).
- location-scoped `say`/`whisper`, departure and arrival visibility, and the `:location` view section
- the operator's map commands (`add-location`, `open-route`, `close-route`), its `place`, and
  spawning at a location
- **last seen:** when two people part (one of them moves, sets off on a journey or is placed
  elsewhere), the movement reducers record it under `(:seen world)`: `{observer {other {:place
  :round :went}}}`, `:went` only for the one who stayed. Arriving records nothing, since the
  people there are under `:people-here`. `(space/last-seen world id)` is what the view shows.
  Leaving for elsewhere (`:people/departed`, in `manor.world`) records the parting the same way
  for everyone in the place they leave, so a guest who never left the drawing room before
  `take-leave` is still remembered there. `(space/away-acquaintances world id)` reads the same
  data for the people who are away now (Visits shows it). Every list is shown in full; with many
  agents it may need a cap later.

Helpers for your actions and views:

| Function | Returns |
|---|---|
| `(space/location-of world id)` | location id or nil |
| `(space/present world loc)` | set of active agent ids there |
| `(space/here world actor)` | visibility set for "where actor is" (or `:all` without locations) |
| `(space/together? world a b)` | same location? |
| `(space/in-transit? world id)` | travelling? |
| `(space/exits world loc)` | `[{:to id :travel n} ...]` over open routes |
| `(space/route world from to)` | `{:travel n :open? bool}` or nil |
| `(space/path world from to)` | quickest route by travel time, as locations after `from` |
| `(space/walk-path world from to)` | the fewest places walked through over open `:travel 0` routes, as locations after `from` ending with `to` (ties by id); nil outside the area |
| `(space/distance world from to)` | total travel (rounds) of that route, or nil |
| `(space/area world loc)` | every location reachable from `loc` over `:travel 0` routes, itself included |
| `(space/location world loc)` | `{:id :name :desc}` |
| `(space/last-seen world id)` | where `id` last saw each active person not with them, most recent first |
| `(space/away-acquaintances world id)` | the same, for each person `id` has met who is away now |

**Finding people** (`manor.judging.find-person`, used by Claudeworth): add
`find-person/action` to your actions; it asks the run's decision model, so it needs no adjudicator.
`find-person {who}` is free and returns its result at once (once per turn), offered
wherever the agent has a place. `who` (1-80 characters) describes the person in the seeker's own
words. One decision call (`"decision/find-person"`, `find-person/request`) has as its state the
seeker (name, position, nature, situation, place, sight, last 15 notes and last ten narrated
lines), `who`, and `people`: everyone in the seeker's `space/area` but them, the dead included,
with only what anyone about could see (id, name, position, form of address, appearance, place and
what they're doing). With nobody about, no call is made and nobody is found. Its questions
(templates `decisions/find-person-*.md`): `means`, a noul, does `who` mean someone listed;
`person`, a choice over the listed ids (asked only when two or more are listed); `likelihood`, a
score over five levels (impossible, unlikely, even, likely, certain). Someone is meant when the
noul is over 0.5 and the pick's own probability over 0.7 (`find-person/means?`, set against a
real run's searches: docs/investigations/jev-cost-audit.md, 3.1); the likelihood is the level
with the most probability (`find-person/level`). The engine rolls `[:find-person seq]` against
that level's odds (100, 75, 50, 25, 0, as `find` does) and records `:people/sought`, visible only
to the seeker, with the outcome, the decision's numbers (`:means`, `:picked`, `:score`), the roll
and, when found, the place `:at`. It has no reducer and moves no one. Found, the reply names the
person, their place id and what they're doing ("walk to gallery"); missed, and no one meant, both
reply "You look about for <who> but don't find them.", so a miss gives nothing away. In a mock
run (`find-person/mock-answers`, under the scenario's `:mock-decide`) someone listed whose id,
name or surname `who` contains is meant and certain to be found.

**Custody and following** (`manor.core.custody`, used by Claudeworth; docs/archived/custody-design.md):
anything, a thing or a person, may be in one person's custody, and goes where they go. Both items
and agents record it as `:custodian`, an id: on an item it means carried (see Items); on an agent
it means following. `(custody/custodian world id)` is whom a person follows, `(custody/party world
id)` is `{:people [ids] :things [ids]}`, everyone in their custody and in those people's custody in
turn, and the things any of them carry. Add `custody/actions` (`follow`, `follow-stop`) to your
actions and, so people can follow from a conversation, to your `:speaking-actions`; wrap the
events of each action that moves its actor with `(custody/along world actor travel events)`
(`travel` the journey's rounds, 0 for a walk); and call `(custody/add-to-view view world id)`
from `:observe`. The engine's own `move` is already wrapped (`custody/with-move-along`), so the
village's followers go along too. `follow {who}` (free, once a turn) needs `who` active and in the
same place, not already followed by the actor, not following the actor directly or through others,
and the actor able to move; it records `:agent/following {:custodian id}` (seen by everyone here;
the reducer sets `:custodian` on the agent), after a `:agent/stopped-following` if they followed
someone else. `follow-stop` (free, offered only while following) records
`:agent/stopped-following {:custodian :reason :chose}`. `along` puts `:agent/stopped-following`
(`:own-way`) before the move when the mover was following someone, and after their `:agent/moved`
or `:agent/departed` adds, for each follower and their followers in turn, the same event with the
follower as actor and `:with` the person they went with (narrated "Hale goes with Lord Claudeworth
from ..."), preceded by `:agent/freed` (`:by` the custodian) for one who was busy: their job stops
and is judged on the time done. A follower who isn't in the place the mover leaves gets
`:stopped-following` (`:apart`, seen only by them); one asleep, hibernating, travelling or whose
movement can't make the journey (`physical/movement-reason`) is left behind (`:left-behind`, seen
by everyone there), and so are their followers. `ask-along {who, text?}` (free, `:handoff :react`: its answers are its point; once
a turn, also in `custody/actions` and so on a line) asks up to 3 people here to come along: it
needs each of them able to be drawn into talk (`conversation/reason-not-drawn-in`), not already
following the actor, and not followed by the actor; `text`, if given, is said aloud
(`:agent/said`) and needs speech. It records `:agent/asked-along {:who [ids]}`, then each person
asked answers at once with `come-along {text?}` (checked as `follow` is, and recording the same
`:agent/following`) or `stay-behind {text?}` (`:agent/stayed-behind {:custodian}`, with
`:unanswered? true` when they gave no answer); all are seen by everyone there. The mock stays
behind. Nothing compels anyone: that is `take-hold`. The view gets `you.following {:id :name}` while
they're together and `you.followed-by [{:id :name}]` for followers here. Following counts only
while both are active: once either dies, retires or goes away, `custody/custodian` is nil (the
record stays on the agent), so nobody follows a corpse. Moves made by the engine (hibernation,
operator placing, arrivals) take nobody along.

*Taking people* (phase 2): a person `moved` into someone's custody by a judged act (`take-hold`,
`act-on`, see Immediate acts) has `:taken? true` beside `:custodian`. `(custody/taken? world id)`
holds while they're with their custodian (in one place or on one journey), the custodian active
and the person active or dead (a body); `custody/link` is `:following`, `:taken`, `:carried`
(unconscious) or `:body`. Someone taken goes along whatever their state: asleep (they wake),
bound, unconscious or dead, with `:as` (the link) on their move event, narrated from
`custody/moved-*.md` ("Will takes Slade from Dining room to Entrance hall", "Will carries
Albert's body from ..."); the dead keep what they carry, and a dead traveller arrives
(`space/arrivals`). Their `walk`, `travel`, `follow`, `follow-stop` and `take-leave` are refused
(`custody/refusing-taken`, `custody/going-reason`) with `custody/refused-taken.md`, naming who has
them and pointing to `act-on`; wrap your own moving actions with `custody/taking-along` or
`refusing-taken`. A custodian who is helpless (`physical/helpless?`) doesn't bind them: they may
walk away, which ends the custody (`:agent/stopped-following` with `:taken? true`, `:own-way`,
narrated "Slade gets away from Will."). A sleeping custodian still has them. Someone moved
apart some other way (the operator's `place`) leaves the custody when either next goes
(`:apart`). `custody/leaving-along` wraps `take-leave`: the living taken go off the map with the
leaver (their own `:people/departed`, reason from `custody/taken-away.md`), followers and bodies
are left behind. The ruleset's hibernation keeps anyone taken, or with anyone in their custody,
in play. Views: `you.taken` (a phrase, for someone taken and conscious) and
`you.in-your-charge` (phrases), and on each of `people-here`, in `look` and in the judges'
`people`, `with` and `charge` (`custody/shown-to-others`; add `custody/add-to-people-here` for
a view built outside `prompt/agent-view`). The phrases are templates under `custody/`, which
a setting pack may override.

**Aspects of a place** (with items, see the next section): a location may have `:aspects`, the
same keyed phrases as an item's (`{:cleanliness "swept" :hearth "a fire laid"}`, at most 4,
values 1-200 characters, 100 advised; never `stock` or `lacking`, which are a container's), about the room as a whole: its floor, hearth and air, never the things in
it. A world file may give them (checked like an item's); afterwards only work changes them (see
Work and the judge), and the place reviewer (see Descriptions that change). The per-turn view shows them under `:location :here :aspects`, and `look`
under `:place`; a place with none shows none.

**What lies between places** (`manor.core.between`, docs/archived/between-design.md): a door, a gate, a
ford or a window is a record of its own, between two places and belonging to neither, stored
once and named by its own id. A world file gives them under a top-level `:between`:

```edn
:between [{:id "court-gate" :places ["covered-street" "palace-gate"]
           :name "Gate of the inner court" :desc "A gate in a wall twice a man's height."
           :aspects {:state "barred for the night"}}]          ; :aspects optional
```

- `:desc` says what the thing is and doesn't change; `:aspects` hold what can, as an item's do.
- A record is **description only**: no code reads its aspects or decides anything from it;
  whether it stops a walker is judged (below).
  Records are sparse (a world with none behaves as before) and two-way, with no per-side or
  one-way data. The two places need not be joined by a route: a window between a bedchamber
  and the garden is a record too. Routes' `:open?` is unrelated.
- `worldfile/problems` checks only structure: the record has exactly these keys; `:id` is of an
  item id's form, unique among records and not the id of a place, an item or a person (the id an
  agent's name gives); `:places` are two different places of the file; `:name`,
  `:desc` and `:aspects` keep an item's limits (`items/max-name`, `items/max-desc`,
  `items/Aspects`, never `stock` or `lacking`).
- In the world they are at `[:space :between]`, a map from id to record with `:places` sorted.
  `(between/of world a b)` gives the records between two places and `(between/at world place)`
  those with `place` as one of their two, each in id order. Events: `:between/added` (from the
  world file at the start, and for one added mid-run; `{:between record}`) and
  `:between/aspects-changed` (`{:id :aspects {k phrase} :removed [k]}`, as a place's aspects
  change). Nothing removes a record. Only the operator emits these; a judge changes a
  record through its own act's or job's event (below). `worldfile/export` writes the live records back under `:between`, the file's in
  its order and new ones after.
- **Seen from both places.** The per-turn view shows a place's records under
  `:location :here :between`, each `{:id :name :desc :aspects :to}` in id order, `:to` the id of
  the place on the other side (`:aspects` only when it has some); a place with none has no
  `:between` key, so a world without records gives the same prompts as before. The reply to the
  ruleset's `walk` (`ruleset.actions/arrival`) shows the same under `:here`. Someone who can't see
  is shown none, as with the rest of the place (`physical/view-by-sight` keeps only `:here`'s id
  and name). The operator's place inspector lists them, with the other side linked. The rules'
  "Getting about" (both audiences) says in a sentence what `between` under `here` lists.
- **A walk meets them** (docs/archived/between-design.md, phase 3). Each step of the ruleset's `walk`
  (the place left to the next, and so on to the destination) meets the records between its
  two places (`between/of`); a record whose two places aren't a step of the way is never met.
  `traversal/candidates` gives them under the place entered, `:connections`, each `{:between
  id :place <the place before> :beyond <the place entered> :name :aspects}`, and they are met
  after the people of the place left and before the people of the place entered
  (`traversal/in-order`). **Every walk with a record on its way asks the decision model**,
  whatever the record's aspects say: no code reads them. The state gives each record under its
  place's `way_in` (`name`, `description`, `aspects`), and one noul per record
  (`decisions/between-stops*.md`, keyed `:through-<i>-<k>`, pointing at
  `places[i].way_in[k]`) asks whether it stops this walker going through, given who they are,
  what they carry and who is with them; whether people let them by is asked separately. A
  mock policy finds a record's question under `[:between id]` in the ctx's `:question-of`
  (people stay under their id; `traversal/candidate-key`). Each record that stops the walker
  is a stop of its own, never merged with a place's people (`traversal/stoppers`). **Stopped
  by a record, the walker and their party stand in the place before it** (no move when that
  is where they are), unlike a stop by a person, and **nobody reacts**: `walk`'s `:react`
  names nobody. A walker let pass by a person earlier goes on to the next stopper still on
  the way, a record included, and stops before it. `:traversal/stopped` then has data
  `{:between id :name :aspects :at <place before> :beyond <place entered> :to :probability}`
  (no `:by`; `:aspects` as the record was when asked, left out when it had none), seen by
  sight by the people where the walker stands. The walker's line (`traversal/you-stopped-between.md`,
  "Stopped at <place> by <name> on the way into <beyond>: <aspects>.") and the narration
  (`traversal/stopped-between.md`) are filled from the event alone, so a record changed later
  doesn't change what they say; the aspects are the only reason given. After the call, a
  stop by a record is applied only if the walker is where they set off, the way is the same
  and the record is still between those two places on it. `travel` meets them as a walk does
  (below).
- **`travel` goes one timed leg a call and is checked as a walk is** (docs/archived/traversal-design.md,
  section 16). The way is `space/travel-path` (quickest by total travel, then fewest places,
  then ids from the first; its total is `space/distance`'s), and one call covers
  `space/journey-stage` of it: the walkable stretch to the first timed connection, that leg,
  and when the leg takes at most a round the walkable stretch after it, as far as the
  destination or the next timed leg; a longer leg leaves the traveller in transit to its far
  end. Its candidates are a walk's on that stage's path (people in the place left, places
  passed and the place entered, records on every step including the leg), but nobody at the
  far end of a long leg. With none, `travel` is its plain leg (its `:effect`), with no call; with some, its `:run` asks the decision model once, stops the traveller as a walk
  stops a walker (in a person's place, before a record), has the person who stops them react
  as for a walk (let pass, they go on along the stage, over the leg too), and ends the turn
  (`:ends-turn?`) once they are past the stage's walkable start; stopped before the leg, they
  keep their turn. Their party goes with them through `custody/along`, with the rounds of each
  move. Short of the destination by the one-leg rule, the traveller alone gets
  `:travel/waypoint` (data `{:at :to}`, `:walk?` when the rest is within walking distance):
  "You have come as far as <place> on the way to <destination>; travel again to go on."
  (`travel/waypoint.md`, or `travel/waypoint-walk.md`); a traveller in transit is marked
  `[:travel :bound]` by a `:system` `:travel/bound`, and `space/arrivals` gives the waypoint
  with their arrival. The reply to a call ending at a waypoint begins with the same line. An
  area named is aimed at from where each call starts (its nearest place from there), and is
  reached once the traveller is in it.

**Records changed by what people do** (docs/archived/between-design.md, section 10). A record is judged as
the place is. On every judged act or job (`spend-time`/`work-on` jobs, works' jobs, `act-on`,
`take-hold`, a judged `put-down`) the scene judge's `place` has `between`, the place's records as
the view shows them, and they are among the judged things (`item-work/judged-things`, marked
`:between?`), so the judge changes their aspects through `changes` with the record's id. The
checks are the place's: only a record at the judged place (another is refused and the judge asked
again), well-formed keys, at most `items/max-aspects`, never `stock` or `lacking`. The change is an
entry `{:between id :aspect :from :to}` of the act's `:person/acted-on` or the job's
`:item/work-done`, applied by the same reducer as a place's and narrated by the record's name; it
is seen by whoever sees the act. People on the other side get no line, and see the record as it
now is in their view. A job's scope (`item-work/job-scope`) includes the records at its place, so
jobs on either side of one are judged in turn. A record's id can't be named in `spend-time`'s `on`
or an act's `with`: the reason says to describe it in `doing`. The activity check
(`activity-check/room`) sees the place's `between` too. Only in a world with records do the judge's
instructions gain `judges/scene-between.md` and the rules' Things section
`rules/sections/things-between.md` (and its `plain/` variant), so a world without records sends the
same prompts as before. Ids made during a run step around records' ids: people
(`spawn/unique-id`), things (`items/fresh-id`), built rooms, and the operator's `add-location` refuses
one. The place reviewer, the tidy judge, the steward and finding don't change records.

State that belongs to a location (prices, opening rules) goes in your `:state`, keyed by location
id. Objects people can pick up and carry are items (next section).

### Items (`manor.core.items`)

The core namespace holds the accessors, checks, every item event's reducer and narration; its
parts are in `manor.core.items.*`: `views`, `actions`, `work`, `judge`, `steward`, `tidy` and `find`.

Items are things with a description and a few aspects that lie in a place, are carried by
someone, or are inside another item: a piano, a pocket watch, an umbrella someone bought, the
silver in the sideboard. They need locations. A scenario
turns them on with the key `:items`, a map, possibly empty; its optional configuration includes
`:judge-brief`, `:aspect-keys`, `:act-on?`, `:fixed-hint` and `:steward` (see Finding, Work and the judge,
Immediate acts, and The nightly steward), and `:orders` and `:finder-brief`, which
`deliveries/install` sets (see Deliveries). Scenarios without it are unchanged.

An item:

```clojure
{:id "china-cabinet" :name "China cabinet"
 :desc "A glass-fronted walnut cabinet of Meissen figures."   ; 1-400 characters (see Writing names and descriptions); changed only by a judge's redescription or a works alter
 :aspects {:cleanliness "dusty" :repair "the glass cracked"}  ; optional (see Aspects)
 :place "drawing-room"      ; exactly one of :place (a location id)
 ;; :custodian "hale"       ;   or :custodian (an agent id: who carries it)
 ;; :in "sideboard"         ;   or :in (the id of a container item)
 :owner "household"         ; optional: an agent id or any label; shown, not enforced
 :fixed? true               ; optional: furniture, can't be taken
 :consumable? true          ; optional: food, fuel, soap: work may use it up (see Work and the judge)
 ;; :waiting {:for "hale" :keeper "briggs" :at "general-store" :since 12}  ; optional: goods kept for someone
 ;; :text "Dear Mother, ..." ; optional: words written on it, 1-2000 characters (see Reading and writing)
 :container :open}          ; optional: it holds things (see Containers)
```

Ids are kebab-case and unique; at most 60 characters of name. No other keys are allowed (the
engine adds `:touched` and may add `:drawn-from`, below). A carried item goes wherever its custodian (the person carrying it) goes, and things in a container go wherever it goes, with
no events of their own. Work can remove an item by making it gone (used up, or left on another
thing and kept only as one of its aspects) or absorbing it into stock; the nightly steward by
using it up or absorbing it.
The world retains `:items-gone {id {:name .. :place .. :round .. :fate ..}}`: where it was
(the custodian's place if carried), when it went and what happened to it. `items/names` still
names old lines, and `fresh-id` never gives an old id out again. Old runs are not migrated.

- **Aspects** say what's notable about a thing's state: a map of at most 4 (`items/max-aspects`)
  keys besides an `:amount`, which isn't counted (`items/counted-aspects`; the same for places
  and people, and for every judge's count), to phrases of 1-200 characters (`items/max-aspect`). The judge, steward and finder are
  told at most 100 (`items/advised-aspect`, also the JSON schemas' `maxLength`), so a model that
  runs a little over isn't refused; over 200 is. A world file may use up to 200. Keys are plain keywords of lower-case
  letters and hyphens, at most 24 characters, starting with a letter (`items/aspect-key?`;
  `:cleanliness`, `:glass-eye`). The engine checks only the form and the cap; the keys are the
  scenario's choice. Claudeworth uses `:cleanliness`, `:repair`, `:state` (its present condition
  where no other key fits), `:amount` (how much there is of a single thing, such as a parcel's
  "20 × 1 lb"), and for containers only `:stock` (what it holds untracked) and `:lacking` (what
  it has run out of), the two keys the engine reserves (see Containers), and `:for-sale`, what
  untracked goods may be sold out of the thing (a basket of garden stuff, a stall on the green), which
  makes it a supply anyone with it can sell from (see the shop). `:for-sale` is not `:stock`: a
  larder isn't a shop. A thing with nothing notable has no
  `:aspects`. Work (and the optional steward on its candidates) changes them, one aspect at a time, so unrelated facts survive (see Work
  and the judge). Locations have them too (see Locations), and so do people (see People's aspects).
- **`:touched`** is the round an item was last taken, put down, put in a container, given,
  changed, worked on as named focus (including container contents), added or made. The reducers set it from `(:round world)`; it isn't part of a world
  file, and the exported map leaves it out.
- **`:drawn-from`** is the id of the container a thing was drawn from, out of its stock,
  consumable or not (`items/drawn-item`, used by finding and work's `made`). It lets the judge or steward put the thing back; the exported map retains it.
  **Absorbable** (may be folded into a container's stock, `items/absorbable?`) means not fixed,
  not identity-bound (below), not a container with a `:stock` of its own, and either
  `:consumable?` or `:drawn-from`. A watch or the family's silver cannot be absorbed or used up.
  That code allows it doesn't mean a judge should: the judges' instructions ask them to keep
  costly, rare, old, personal or one-of-a-kind things separate (decision C12).
- **Identity.** An item's identity matters to code only where a mechanic needs it:
  `:contact-id` (a written character, holding the contact id of the person it's for) and `:waiting` (goods kept
  at a shop), checked by `items/identity-bound?`. These are shortcuts that remind agents of
  timelines and ownership. Such items are never turned into aspects or folded into stock (the
  nightly steward may still clear away goods left waiting and plainly forgotten, with `gone`:
  `items/clearable?`). Everything else may
  become an aspect of something and be made again from one, and two similar things getting
  mixed up is acceptable. Don't add mechanics that depend on a particular item's identity
  unless there's no other way (`AGENTS.md`).
- **`:order-id`** marks goods delivered for an order (`manor.features.deliveries`). Nothing
  depends on it once they have arrived: they are not identity-bound, and are used up, folded
  into stock, cleared away by the steward or worked on like anything else. The exported map
  retains it.
- **`:waiting {:for :keeper :at :since}`** marks goods kept for someone: whom they're for and
  who keeps them (agent ids), the location where they wait and the round they were left
  (Claudeworth's `buy` with hand-over "leave"). They're **shown as waiting** (`items/waiting?`)
  only while they're there: the outermost thing lies at `:at`, or the keeper holds it while at
  `:at`. Only then does the view mark them `waiting-for` and the steward see `waiting`; away
  from the shop the marker means nothing. The `:item/taken`, `:item/given`, `:item/put-down` and
  `:item/put-in` reducers, and work's `moved`, drop it from the item and everything in it once it
  no longer shows as waiting: taken by or given to someone other than the keeper, put down or put in
  something away from `:at`. Picked up, packed or put down by the keeper at the shop, it stays
  waiting. A world file gives `:for` and `:keeper` as names; the exported map leaves the marker
  out, as it does `:touched`.
- **Starting items** come from `:init` (`:items`, a vector, custodians and owners as ids), or from a
  world file's `:items` (see World files). The engine checks them and adds each with an
  `:item/added` event, seen only by the operator, after the agents are spawned.
- **Reading items:** never read `(:items world)` yourself; use the accessors, so the storage can
  change later inside the one namespace:

  | Function | Returns |
  |---|---|
  | `(items/item world id)` | the item, or nil |
  | `(items/all world)` | every item, by id |
  | `(items/items-at world loc)` | items lying at a location (not those carried there, or in containers) |
  | `(items/held-by world agent-id)` | what an agent carries |
  | `(items/contents world id)` | the items directly in a container, by name |
  | `(items/within world id)` | everything in a container at any depth, each followed by its own contents |
  | `(items/outermost world item)` | the item it's ultimately inside (itself if in nothing) |
  | `(items/place-of world item)` | where it lies, directly or in containers; nil if carried |
  | `(items/reachable? world agent-id item)` | does it (or what it's in) lie where they are, or do they hold it? |
  | `(items/visible-at world loc)` | what someone there can see: items lying there and what's in open containers |
  | `(items/items-where world pred)` | items matching a predicate |
  | `(items/waiting? world item)` | is it shown as waiting for someone (see `:waiting`)? |
  | `(items/waiting-for world agent-id)` | the items shown as waiting for them, in id order |
  | `(items/enabled? world)` | does the world have items? |
  | `(items/jobs world)`, `(items/job world id)` | work in progress, by `:due` then id; one job |

- **New items** (a purchase, say): `(items/added world fields visible-to)` is an `:item/added`
  event for an item with a fresh id from its name (`umbrella`, `umbrella-2`); `fields` are the
  item's keys without `:id`, and invalid ones throw. `(items/added world fields visible-to
  :amount "20 × 1 lb")` adds the amount to the event, read after the name. `(items/added-events
  world [fields ...] visible-to)` makes several, each with its own id. Don't build item maps or
  events by hand. A scenario reducer that takes items out of the world (goods sent up) uses
  `(items/remove-items world ids fate)`: each is recorded under `:items-gone` with `fate`; they
  must have nothing in them.
- **Events** (reducers in `manor.core.items`; narration looks up the item's name):

  | Event | Data | Visible to | Reads |
  |---|---|---|---|
  | `:item/added` | `{:item {...}}`, plus `:amount` if given | the operator at the start; the room when bought | "Hale now has an umbrella." / "Mrs Finch now has plain household flour (20 × 1 lb)." |
  | `:item/taken` | `{:item :from-place}`, plus `:from-item` out of a container | everyone here | "Lady Claudeworth picks up the silver candlesticks." / "Nellie takes the kettle from the kitchen dresser." |
  | `:item/put-down` | `{:item :place}` | everyone here | "Hale puts down the feather duster." |
  | `:item/put-in` | `{:item :into}` | everyone here | "Nellie puts the silver candlesticks in the sideboard." |
  | `:item/given` | `{:item :to}` | everyone here | "Hale gives the pocket watch to Lord Claudeworth." |
  | `:item/split` | `{:item :part {...the new item...} :remainder {:aspects :name? :desc?}}` | the operator | "The fat goose is divided: 1 goose (fat-goose-2) apart, 2 × 1 goose left." |
  | `:item/drawn` | `{:item {...the new item...} :from :changes?}` (`:changes`, the container's `stock` change) | the operator | "Drawn from the stock of the larder shelves: eggs (a dozen, eggs)." |

  The four moves also set the item's `:touched`. With an `amount` (see Moving part of a thing)
  a move's data has `:amount`, read after the thing ("Lord Claudeworth gives the fat goose (1
  goose) to Mrs Garland."). `:item/split` touches both halves and `:item/drawn` the new thing;
  neither marks a container dirty (the move that follows does).

- **Actions** (not turn-ending, every role; merged before your own actions, so you can
  override or exclude them):
  - `look {}`: replies (see `:reply` under `:actions`) with the place (its name, aspects and
    detail), the items lying here in detail and the other people here with what they carry, and
    records nothing. Empty parts are left out, as are `:aspects`, `:detail`, `:owner`, `:fixed?`
    and `:doing` when absent; agent owners show as names. Refused while travelling. The aspects,
    descriptions and owners of items here come **only** from `look`: the view lists items here by
    name, a fixed one marked `:fixed true` so nobody tries to `take` it (the place's aspects, and
    each container's `stock` and `lacking`, are in the view too). Say in the brief that it is for examining
    something closely, not a routine arrival action (Claudeworth's `rules` does).

    ```clojure
    {:place {:name "Drawing room" :aspects {:cleanliness "dusty"} :detail "..."}
     :items [{:id "piano" :name "Piano" :desc "..." :aspects {:repair "a little out of tune"}
              :owner "household" :fixed? true}]
     :people [{:name "Hale" :doing "dusting the china cabinet"
               :carrying [{:id "pocket-notebook" :name "Pocket notebook" :desc "..." :aspects {:amount "half full"}}]}]}
    ```
  - `find {what}`: once per turn, free, returns its result at once; see Finding below.
  - `take {item}`: the item lies where you are, directly or in a container (at any depth, open
    or closed, without opening it first), and isn't fixed. Taking something you don't own is
    allowed; everyone here sees it.
  - `open {container}` and `put-in {item container}`: see Containers.
  - `put-down {item}`: you carry it; it's left where you are.
  - `give {item to}`: you carry it, or it's inside a container you carry (it comes out as it's
    handed over; the event's `:from-item` names the container), and `to` is someone else here.
  - All four, and the post's `dispatch`, take an optional `amount`: see Moving part of a thing.
- **Moving part of a thing** (`manor.judging.portion`, docs/archived/quantity-split-design.md):
  `give`, `take`, `put-in`, `put-down` and `dispatch` take an optional freeform `amount` (at most
  40 characters, `items/max-amount`: "one", "half", "a dozen eggs"). Without it they are as
  above. With it the call (still free, its `:run`; a refusal by `:valid?` replies
  "rejected: …") is put to the portion judge (`:items/portion`, registered
  in every world with items, on `:judge-model`; templates `judges/portion.md` and
  `judges/tools/portion.md`). It sees only the thing (name, desc, aspects) or, for a container
  named as `item`, the container (name, `stock`, `lacking`, direct contents by id, name and
  aspects) and the amount asked for, and answers `split` (both sides' `amount`, and a new `name`
  or `desc` where the old one would no longer read true), `whole`, `drawn` (a new thing from a
  container's `stock`, with the new `stock` if its phrase changes) or `refused` (a reason the
  asker reads). The check is structure only. The engine then emits `:item/split` (`items/split-part`:
  the part a new item copied from the whole, the remainder keeping the whole's id and its
  `:waiting`, `:order-id` and so on) or `:item/drawn` (`items/drawn-item`, `{:in container}`),
  and the action's own `:valid?` and `:effect` move the part, so no action has code of its own
  for amounts (`portion/divisible` wraps them). Before emitting, it checks that everything the
  judge was shown is unchanged; if not, nothing
  moves and the reply says the thing changed. The reply names the part's id first.
  - **Refused before any call:** a person (put-down letting go), a fixed thing that isn't a
    container, a written character, an empty container (no contents and no `stock`), and for
    `put-down` and `dispatch` any container ("take what you want out of the … first"). A fixed
    container (larder shelves) is a valid source for `take`, `give` and `put-in`, and so is one
    the taker already carries: it isn't picked up, only drawn from.
  - Parts are ordinary things: no merging back, may be absorbed or mixed up with their other half.
- **Views:** the engine adds to every agent's view `:you :carrying [{:id :name :aspects}]`
  (a carried container adds `:contents`, everything inside it, open or closed, nested the same
  way: people know what's in their own things),
  `:location :here :items [{:id :name}]` (names only, every item lying here in one list;
  containers as in Containers, with their stock and lacking; anything with a `:for-sale` aspect
  with that aspect, so a buyer sees what goods are sold from; goods shown
  as waiting add `waiting-for`, the person's name) and
  `:carrying ["Umbrella" ...]` on each of `:people-here` (names only, except a thing with
  `:for-sale`, shown as `{:id :name :aspects {:for-sale ..}}`; nothing else of what others carry). The agent's own `:carrying` is always
  there, `[]` when they hold nothing, so a character told "here, take these" can see whether
  anything was handed over; the others are left out when empty.
- **`:detail`** is an optional location key: a paragraph about the room that only `look` shows,
  never the view (which has `:id :name :desc`, and `:aspects` if the place has any). Keep the `:desc` short and put what someone
  would notice on looking round in `:detail`; in a world file it goes last, after `:desc`. Things
  people could use or carry belong in items, not in either text. The scene judge sees it, and
  it can change (see Descriptions that change).

#### Writing names and descriptions

Each fact about a thing or a place lives in one place, so that when it changes, the change
lands where everyone reads it. World files, and every prompt that writes things (the finder's
`found`, the judge's `made`, belongings, works' `item`, the architect's rooms), follow these rules:

- **A name and id say what a thing is**, never its condition or where it lies: "Wrought-iron
  gate" (`iron-gate`), not "Broken gate" (`broken-gate`). Names and ids never change, so a name
  that holds a state is wrong the moment the state changes. The one exception is a split (see
  Moving part of a thing): one thing becomes two, and either side may get a new name where the
  old would no longer say what it is ("Fat geese" for two left of "Fat goose").
- **A thing's `:desc` says what it is made of and looks like**: what work wouldn't change. Its
  condition goes in its aspects (`:repair "off its hinges, two bars rusted through"`), and
  where it lies is its position; neither goes in the desc ("lying in the nettles").
- **A place's `:desc` and `:detail` describe the place itself**: its fabric (walls, floor,
  windows, roof, doors) and outlook. A thing with its own item record may be mentioned there
  for where it stands ("a dresser along the north wall"), never for its state, which is its own;
  the place's own state goes in its aspects.
- **A container's contents are described only by its contents, `stock` and `lacking`.** What
  is inside is its tracked contents (items whose `:in` names it); untracked things in it go in a
  `stock` aspect, specific enough that one can be drawn out later (the plate box's `:stock "a few
  silver spoons, a silver teapot and a pair of silver candlesticks"`), and what people would look
  for there and not find in `lacking`. Never write "empty", "full of" or what's inside into
  another aspect, the name or the description: nothing updates them when things are put in or
  taken out. A meat safe whose aspect said `state "empty"` while four joints of meat lay in it
  led a judge to report the meat never delivered (docs/containers-as-stores-design.md). A
  container that holds nothing has no `stock`; its purpose may stay in the desc ("for visitors'
  things", "racks for guns").
- **Never say the same thing twice.** The Claudeworth gate was once "Broken gate", "lying in
  the nettles", `:repair "off its hinges"`, the gateposts' `:state "no gate between them"`, the
  yard's desc "a gateway with no gate in it" and its detail "a broken gate lies in the nettles":
  six texts, of which work could change two. Once it was hung, the other four were false.
- **The building's fabric isn't items.** Doors, walls, floors, roofs and windows belong to the
  place: its desc, detail and aspects. Make a fixture an item only when something is done to
  it as a thing (the range, a dresser, the gateposts that hold a gate).

#### Descriptions that change

An item's `:desc`, and a place's `:desc` and `:detail`, may be rewritten when they become
plainly false; names and ids never change (docs/archived/descriptions-design.md), except in a split,
where the portion judge may rename either side (see Moving part of a thing).

- **The scene judge** may answer `redescribed: [{thing, desc?, detail?}]` (at most 3): the
  place (`desc`, `detail`) or a thing in focus (`desc`), with the whole new text. It is refused
  for things not in focus, a person, anything gone or absorbed, and a thing's `detail`.
  An immediate act, the steward and a planned work's job (a job with `:work-order`) have no
  `redescribed`: a work changes things through its `work` entry, and the reviewer below sees
  the place once it's done.
  Unchanged text is left out; `:item/work-done` carries the rest under `:redescribed`
  (`{:item id :desc d :was {:desc old}}` or `{:place id :desc? :detail? :was {...}}`), and its
  reducer applies them with `items/redescribe`.
- **The place reviewer** (`manor.judging.place-review`) runs as each round starts,
  after systems: for each place a `:works/done` changed since the last review (its `:place`,
  and a targeted install's or a removal's `:from`; not the place of an alter of the place itself,
  `:place-alter?`, which was judged as the thing altered) and each the operator asked about with the `review-place`
  command `{place why?}`, one call (agent `place-review` in the llm log) sees the place's desc, detail and
  aspects, the things lying there (at most 24, those the works named first) and what happened
  (at most 6 lines), none of them hidden (see Hidden things), and may
  rewrite the desc or detail (`""` removes the detail) and change or remove the place's aspects,
  never items. Its `:items/place-reviewed` (with `:was`) is operator-only;
  `:items/place-review-ran {:through id}` marks how far events were reviewed, so a place isn't
  reviewed twice for one work; a failed review (`:items/place-review-failed`) isn't retried.
  Only events since the round before are read. `:items :place-review? false` turns it off,
  `review-place` with it; mocks use `:mock-place-review` (default: no change).
- Say in a brief that things are under `items` in the view and what you carry under `carrying`,
  that `look` shows their descriptions, aspects and owners (and the room's `:detail`), so it
  is for examining something closely rather than looking routinely on arrival, that some things
  hold others (open ones list `contents`, closed ones show them only to `open`; `take` works on
  either, `put-in` puts things in), that `look`, `open`, `take`, `put-in`, `put-down` and `give`
  don't end the turn, and that `spend-time` spends time on work or pastimes, with optional
  focus ids under `on` and results when it's over. Containers show what they hold every turn:
  their `contents` and their `stock` and `lacking`, and nothing else. Say too that talking changes nothing:
  things change hands only with the item actions and change only by `spend-time`, so a character
  holds only what's under `carrying`, whatever anyone says; and that characters never speak of
  views, tools or ids. Claudeworth's `rules` has the wording that was tested against
  `runs/claudeworth-20261019-233942` (roadmap C16).
- Any character can be left out of a run: Claudeworth's `:init` drops the world-file agents
  whose ids are in the run option `:leave-out` (`{:leave-out ["pugh" "nellie"]}`), with the items
  they hold. Unknown ids are ignored. Nothing in the world file marks a character as optional.

#### People's aspects

People have aspects too, under `[:agents id :aspects]`, checked as an item's are (at most 4,
well-formed keys, values of 1-200 characters). They say how a person differs now from their
fixed `:appearance`, where it shows and lasts beyond the activity: dress, hair, hands and face,
dirt and wet, a visible injury. Never inner states (hunger, tiredness, moods): those are the
person's private inner state (see Inner state). `:appearance` never changes; word changeable
things in it as habits ("usually in a print frock and apron").

- **Where they come from:** a world-file agent or an `:init` agent spec may give `:aspects`
  (`worldfile/problems` and the engine check them), and the exported `map.edn` writes the live
  ones back to the file's agents. People made during a run start with none, unless the people
  writer gave them some (people sent for, couriers and guests from elsewhere, see People and
  traits), and routines don't change them. Only work changes them (see Work and
  the judge).
- **Who sees them:** everyone present, every turn: `:aspects` beside `:appearance` on each of
  `:location :people-here` and on `look`'s people, and the person's own under `:you :aspects`;
  each is left out when there are none. Each person's
  panel page (`/agent/<id>`) shows them. The system prompt is unchanged ("What people see:" stays the appearance).
  Other adjudicators (shop quotes, hiring interviews) don't see them.
- **Overnight:** the nightly steward, when the scenario has one, removes from people asleep the
  aspects that wouldn't last the night, and never sets one (see The nightly steward), even in a
  scenario with inner state, where it may set that. Nothing else reverts a person's aspects.
- **What the judge does:** the worker is always judged; work changes them only where the activity
  would ("Most work leaves the worker as they were"), and a pastime usually not at all.
  Scenarios can suggest person keys in the same `:aspect-keys` as items' (Claudeworth suggests
  `:dress`, `:hair` and `:grime`).
- **Acting on someone:** `spend-time`'s `on` may name people here, yourself included. Naming
  someone asks nothing of them: they needn't be free, awake or willing. When the job ends they
  are judged if they're active and at the job's place, and not otherwise; they may leave, come
  back, or `rouse` the worker, who then stops early and is judged on the time worked. Consent is
  for the characters to work out, realism for the judge. Only the worker and the people named
  can change: everyone else present stays context. `job-scope` includes `[:person id]` for the
  worker and each person named, so two jobs on one person (her ladyship dressing, her maid doing
  her hair) are judged one after the other, and the second judge sees the first's result.
  People can't be gone, absorbed or made, and a `made` entry's `in` can't name one, but work
  may leave a thing on a judged person (an apron put on), kept as one of their aspects.
- **What to tell agents:** the `spend-time` description says that `on` may name people here,
  that what you do to someone counts only if they're still with you when you finish, and that
  they may walk away or rouse you, so that only the time worked counts. Say in the brief that how
  someone looks now is in their `aspects`, beside their usual `appearance`, with yours under
  `you`, and that when someone is spending time on you (doing your hair), it counts only if you
  stay with them until they finish. Claudeworth's `rules` has the wording. There is no quick
  change: changing yourself takes `spend-time`, at least half an hour.

#### Containers

An item with `:container` holds things. That is the only kind of thing that holds things: every
container is a store (docs/containers-as-stores-design.md). What a container holds is the sum of
two things, and nothing else:

- its **contents**: the tracked items whose `:in` names it. These are exact.
- its **stock**: untracked things, described by its `:stock` aspect, too ordinary to list one by
  one ("pans, tins, cloths, crockery and kitchen tools, well stocked", "nearly bare: some tea, a
  little sugar, half a loaf and a piece of cheese"). A container with no `:stock` has no untracked
  things in it.

Its `:lacking` aspect records what people would look for in it and not find ("flour; meat;
eggs"), `; `-separated: a note against false assumptions, not an inventory.

```clojure
{:id "larder-shelves" :name "Larder shelves" :place "larder" :fixed? true :container :open
 :desc "Slate shelves along the larder wall."
 :aspects {:stock "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"
           :lacking "flour; meat; eggs; vegetables"}}

{:id "meat-safe" :name "Meat safe" :place "larder" :fixed? true :container :closed
 :desc "A wooden meat safe with gauze sides."
 :aspects {:repair "the gauze torn"}}                 ; holds nothing yet: no stock aspect

{:id "butlers-trunk" :name "Butler's trunk" :place "back-room" :owner "Mr Fenwick" :container :closed
 :desc "A battered tin trunk with his initials painted on the lid."
 :aspects {:stock "his clothes and few possessions"}} ; a portable container may have stock too
```

- `:container :open`: what's inside can be seen from the room (shelves, glass). `:closed`: only
  `open` shows it (a cupboard). It's a fixed fact: there are no open or closed states, no locks,
  and no events for opening.
- **Any container may have stock**, fixed or not, consumable or not: shelves, a trunk, a basket
  or a snuff box. It travels with the thing. A carried one's carrier sees it under `carrying`
  with its stock and contents (closed too), `give` can hand over something from inside, and a
  conversation line is offered `open` when the speaker carries a container or one can be seen
  where they are. Others see only that they carry the container.
- **`:stock` and `:lacking` are reserved for containers.** The world-file check (and `:init`,
  `items/added`) refuses them on an item without `:container`, on a location and on a person; the
  judges' answers are checked the same way (see Work and the judge). Each is one of the item's four
  aspects, with the same length limits as any other.
- **Writing stock.** Say what the container holds, specifically enough that one thing can be drawn
  out later ("the household's silver, plate and tea service, counted and locked"), and keep
  anything low or out of stock in the phrase or in `:lacking` ("a modest stock of claret, sherry,
  hock and a little champagne; the port low"). A container that holds nothing has no `:stock`.
  Never describe what's inside anywhere else (see Writing names and descriptions).
- **What ordinary work may assume.** The scene judge infers everyday objects, materials and tools
  reasonably available in the place and setting, and the everyday supplies such a place would
  ordinarily have (a kitchen has a wooden spoon, eggs and a bit of cheese), unless something
  shown says otherwise. What is unusual, costly, special or one of a kind is to hand only if it
  is tracked or a `:stock` says so (a kitchen has an 8 lb sirloin or a foreign cheese only if
  someone brought one). So give a cellar's wine, a larder's joints and anything a household is
  short of a container with stock, or a `lacking`.
- **`:serves`** (a vector of location ids, on a container) puts the container in scope of work
  and finding at those places too, as if it lay there (`items/containers-for`). No bundled world
  uses it: work in the kitchen doesn't draw on the larder next door, things are carried through
  or the work is done there (decision C5 of docs/containers-as-stores-design.md). It is kept, and
  checked (it needs `:container` and known locations), in case it is wanted back.
- `:store` and `:keeps` are gone: the world-file check refuses `:store`, with a message naming
  docs/containers-as-stores-design.md.
- **Checks** (world files, `:init` and `items/added`): exactly one of `:place`, `:custodian` and
  `:in`; `:in` names an existing item (in the same list or already in the world) that has
  `:container`; and no loops ("its containers go round in a loop"). Contents may be listed
  before their container. Nesting is allowed; there are no sizes or capacities.
- **The view** has one list, `:location :here :items`: a container is there with the rest. Its
  entry has its id, name, `:fixed true` if it is, its `:stock` and `:lacking` (when it has them)
  under `:aspects` (its other aspects only in `look`), then for an open one `:contents
  [{:id :name} ...]`, nested the same way for containers inside it, and for a closed one `:closed
  true :holds n`, the number of things directly inside it (0 when empty), so a closed container
  that holds things doesn't look like an empty one:

  ```clojure
  {:id "larder-shelves" :name "Larder shelves" :fixed true
   :aspects {:stock "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"
             :lacking "flour; meat; eggs; vegetables"}
   :contents "Nothing else of note"}
  {:id "meat-safe" :name "Meat safe" :fixed true :closed true :holds 4}
  ```

  Where a container has `:stock` and no tracked contents, `:contents` reads "Nothing else of
  note", since its stock isn't itemised; where it has neither, `:contents []`, which is then
  true. `look` does the same with each item in detail, `holds` included. Every open container's
  contents are listed, however many.
- **`open {container}`** (free, reply-only, records nothing, so nobody else learns anything):
  the container is here, in a container here, or carried, and has `:container`. The reply is
  `{:name :aspects :contents [...]}` (`:aspects` only if it has some, `:stock` and `:lacking`
  among them), each item as `look` shows it, inner closed containers with `:closed true` and
  `:holds`, not their contents. Open containers can be opened too.
- **`put-in {item container}`** (free): the item is carried by you or could be taken here (so not
  fixed); the container is in reach and is one; the item isn't the container, around it, or
  already directly in it. Reasons say which. The item moves at once, and nothing else happens
  in the turn: no job, no occupation, no judge. The container (and the one the item came out
  of) is marked dirty, and the tidy judge looks at it as the next round starts (see The tidy
  judge). `put-down` still puts what you carry on the floor.
- **Hidden contents stay hidden from agents:** reasons that list "items here" list only what can be seen
  (`items/visible-at`), never what's in closed containers. Judges and the finder see everything
  inside every container in scope (`items/containers-for`; see Work and the judge, and Finding). Something inside what another person
  holds is just "not here". But `take` accepts any id in reach, so a guessed id inside a closed
  container works; that's by design for now.
- **Work on a container reaches its contents:** `spend-time` accepts things inside containers here,
  and the items in reach for the judge are each job item plus everything `within` it, at any
  depth, open or closed. The judge sees `in` (the container's id) on an item whose container is
  also listed, and may change the aspects of any of them. A container counts as one of the six items.
- **Nothing a container holds vanishes unaccounted for** (S2). A judge's `gone` of a container
  needs all its contents gone in the same answer, and if it has `:stock`, the stock cleared (`""`)
  in that answer, the summary saying what became of it. A container with `:stock` is never
  absorbed. A `remove` work leaves a container's tracked contents at its place, and is refused
  (at `plan-work`, at `do-work`, and at the outcome, where the work fails with reason
  `:stocked`) while it has `:stock`: the reason says to empty it first, by spending time taking
  out what it holds or moving it to another container here, which a judge records by drawing
  things out (`made` with `from`) and clearing the stock. An `alter` keeps the `:stock` and
  `:lacking` the thing has when the work is done (see Works).
- **Accessors:** `(items/containers-at world place)` is every container lying at a place, each
  followed by all it holds at any depth; `(items/containers-for world place)` adds those whose
  `:serves` names the place; `(items/in-scope? world place id)` asks whether an item is one of
  those or in one. `items/container-aspects` is `#{:stock :lacking}`, and
  `(items/container-aspects-problem what aspects)` the reason they won't do on a non-container.

#### Reading and writing (`manor.judging.read`)

Why and the user's decisions: `docs/archived/written-text-design.md`. An item may carry `:text`, the words
written on it, at most 2000 characters in all (`items/max-text`). No view, `look` or `open`
shows it or marks that it's there; judges are shown `written: true` and never the words.

- **`read {item}`**, offered on a turn and on a conversation line whenever something is carried
  or lying here, needs sight and the thing within reach (`items/reachable?`: carried, or lying
  here, inside something here at any depth). The reply gives what it says; those present see
  `:item/read` ("Ada reads the letter."), never the words. It is free when the thing has `:text`
  or a `:summary-cache`, `:per-turn 4`. A thing with neither (a written character, a ledger, a
  letter made by `spend-time`) is asked through its `:run`
  to the reader judge (`:items/read`), which is shown the reader's whole agent record (every
  field, so new ones reach it), their position and place, the thing (name, desc, aspects, owner,
  what it's in, who carries it, and for a written character the contact's name, line and
  known-as) and their recent lines, and answers `summary` (1-400 characters) of what it
  plausibly says. That is kept on the item as `:summary-cache` (engine and judge only) by the
  `:item/read` event, so later reads are free and everyone is told the same; words written
  after it come after it in the reply. A failed judgement replies "You can't make out what it
  says." and changes nothing. What is read is not kept for the reader.
- **`write {text, item?, name?}`**, free, `:per-turn 1`, on a turn only, needs grasp and sight.
  With `item` (within reach, fixed things too) the words go after what's written there, a blank
  line between, refused when they'd take it past `max-text` (the reason says how much room is
  left). Without it a new thing is made from the world's blank, carried and owned by the writer,
  named `name` if given. One `:item/written` event does both (`:made` holds the new thing),
  narrated "Ada writes on the letter." or "Ben writes the note.", seen by those present. The reply
  names the thing and its id.
- **The blank** is the world file's `:meta :writing-blank {:name .. :desc ..}` (checked), kept in
  `[:state :writing-blank]` by the ruleset's init; a scenario of its own puts it there itself.
  Without one, `items/default-writing-blank` ("Note", "A sheet of paper.").
- **Words are never lost by housekeeping or divided** (`items/written?`): a thing with `:text`
  is never `absorbable?` or `clearable?`, never left `on` something as an aspect, never split
  with `amount`. The scene judge may still give it in `gone` when the work plainly destroys it.
  `spend-time` writes no `:text`: real words come only from `write`.

#### Finding

`find {what}` finds out where a particular thing is here, so the searcher can take it, ask
for it or be sure it's there. **It never moves anything** (docs/archived/find-redesign-design.md): a
thing found is made where the finder places it, in a container here, on a person here or lying
here, and taking it is the searcher's own `take` (free within the turn), seen as usual, so
taking a shop's goods unpaid or another person's things is visible to whoever is there.
Everyday things merely used in work need no finding: name them in `doing` instead. `what` is
1–60 characters. Offered with `:items` wherever you have a place, not while travelling; it does
not end the turn; it calls out through `:run` and has `:per-turn 1`.
It works everywhere, places of trade included (the `:find-allowed?` hook and Claudeworth's
`:find-everywhere?` option were removed with the redesign: they existed only because finding
used to hand things over).
`:items {:fixed-hint ...}` ends `take`'s (and `put-in`'s) refusal of a fixed thing: a string,
or `(fn [world item])` returning one; works set it to `works/fixed-hint`, which names the open
work on the thing or else says to take hold of it (`custody/fixed-hint.md`).

Every find asks the oracle; there is no deterministic name match. (One existed until
2026-10-30: in all real runs it answered 9 of 321 finds, models paraphrase what they look for,
and its replies by fate kept things that were only aspects from ever being found.)

1. the narrow `:items/find` adjudicator sees `what`, the place's id/name/desc/
   aspects, and the
   searcher's own `searcher` context: name, `nature` (persona), carried items (id/name), last 15
   notes (`{round, text}`) and `recent`, the last 20 narrated lines of their own view
   (`recent/lines`). `here` lists id, name and aspects for the loose things lying at this
   place (not containers or what is in them). `people` lists everyone else here, the living
   (`space/present`) and the dead lying here (`physical/dead-at`), by id, each with id, name,
   their position's `title`, `appearance`, `aspects`, `dead: true` for the dead, and
   `carrying` (id, name, aspects, so a `for-sale` too); never their persona, notes, situation,
   inner state or relations (`find/finder-people`). The `place` carries `store_profile` when
   the location has a non-blank `:store-profile`: a shop's goods, read like a container's
   `stock`, as a thing's `for-sale` aspect is.
   `containers` lists every container in scope (`items/containers-for`), open or closed, each
   followed by everything inside it at any depth, as the scene judge sees them
   (`judge/containers-json`: id, name, aspects, `in`, `container`, `closed`, `consumable`, and
   `at` for one lying elsewhere that serves this place). There is no `stores` list. The
   instructions say a container holds what its `contents` and `stock` say and nothing else
   (everyday supplies may be about; anything unusual, costly, special or one of a kind only if
   listed or in a stock), that a thing
   listed there is here and answered with `existing` if it is the one asked for, and that a
   thing not being listed is not proof that it was never brought, and a thing whose last known place is here (handled, taken off or set aside here, and not shown carried off, used up or kept on a person) is still here somewhere: it isn't rated `impossible` for want of a known spot. A thing may be here only as an aspect (a goose "hanging on the third hook" of
   the game hooks), so the aspects are evidence of presence.
   `history` is the last 20 narrated item events at this place after the world began, whoever
   saw them: `:item/added`, `:item/taken`, `:item/put-down`, `:item/put-in` and `:item/given`
   (placed by where the container is now), `:item/work-done`, `:person/acted-on`, `:items/stewarded`, `:item/found`
   and `:item/not-found` (`find/place-history`). It is the evidence of what is really here, so
   a thing another person put away here, unseen by the searcher, can still be found. No other
   person's notes or persona is supplied.
   It also sees `candidates` from the world's tracked, non-fixed items: every one
   here (including inside closed containers and carried by people here), then the 60 most
   recently touched (id breaks ties), id and name only. Before answering, the oracle may call
   `inspect {ids}` once, with up to 8 listed candidates (`find/max-inspect`): the reply gives
   each one's name, the first 200 characters of its description, aspects, owner, where it is
   now ("here", "here, in the Cupboard", "carried by you", "carried by Ben, here", "carried by
   Ben, elsewhere, in the Bedroom", "elsewhere, in the Morning room") and its last 5 narrated item events
   after the world began, whoever saw them (`find/inspect-view`). An unlisted id is an error
   sent back for correction. The inspect call doesn't spend a correction attempt; a second
   one, or one beside the `finder` answer, is ignored (`judges/ask-structured!` `:lookups`).
   The oracle may use all of this to judge whether the thing is here, carried, elsewhere or
   should be rated as another one here; it must never reveal it. Notes and recent lines help identify what the searcher means, not prove its
   presence: belief does not make a thing be here. Presence is judged from the place, its
   history, listed things and containers and their aspects and what the searcher can physically
   know. Recorded `:lacking` is authoritative.
   If `what` asks for a person, the oracle gives `person: true` alone: the reply points the
   searcher to `find-person`, with no roll, item or event.
   If the request refers to the same physical objects as listed candidates (particular
   letters, lists, joints), the oracle gives `existing: [<id> ...]` instead of inventing
   second copies: 1–8 ids (`items.find/max-existing`), with a bare string decoded as a one-id
   list. When a request covers several listed things ("the birds", "what I am carrying"),
   the prompt encourages all their ids rather than a new combined item; combining isn't
   categorically forbidden. A different object that merely shares a name is not a match. For a
   matching candidate elsewhere, the oracle decides whether the searcher means that very object
   (`existing`, a miss) or, on the evidence, something else (another kind of thing, or another
   such thing here; then it rates the odds as usual). A `found` item is never a listed
   candidate.
   This list is for identification only and must never be mentioned. Only listed ids are
   accepted; an unknown or capped-out id anywhere in the list is refused and sent back for
   correction, within the usual four total attempts. Duplicate ids are reported once, in answer order. For each item here (lying,
   in a container here, or carried by someone here), reply on its own line where it is,
   without a new event or moving it. If any are here, ids elsewhere add nothing to the reply
   or events. If all are elsewhere, give the ordinary "You don't find it." and emit an ordinary
   `:item/not-found` with the vector `:existing` in its data, never narrated, and no aspect path/change.
   Its visibility and narration are identical to any ordinary storeless miss; nobody learns
   anything about other rooms. No new item or `:lacking` is recorded; no roll is needed.
   Otherwise its `finder` tool returns `likelihood` (`certain`, `likely`, `even`, `unlikely`,
   `impossible`), `found {name desc aspects? consumable from? in? with?}`, an optional `spot`
   and an optional short
   `lacking` value (advised 100 characters, accepted up to 200). `likelihood` and `found` are optional in the JSON
   schema to allow `existing` alone, but checked as required without it, even for impossible odds:
   the engine, not the model, decides. The oracle supplies `lacking` only for a missing supply
   that a listed container with stock would be expected to hold, naming it in `found.from`.
   `lacking` is that container's complete new `:lacking` value, not a phrase to append: the
   absences already recorded plus this one, `; `-separated. If its `:lacking` already records this absence in any
   wording, the oracle omits `lacking`. Deciding what is already listed is the oracle's
   judgement; code doesn't parse or merge the list. For a particular thing
   (a coat, a letter, a joint bought for dinner), omit `lacking` and rate whether it plausibly
   exists here. No listed container with stock does not mean no particular thing can exist here.
   `from`, when present, must name a container in scope with a `:stock` or `:lacking` aspect;
   `lacking` without it is refused. `found.aspects` may not have `stock` or `lacking`.
   When the thing was only an aspect here, the oracle also gives `taken: {thing, aspect,
   value}`: the place, a thing lying here or a container in scope or something in one, one of its aspects, and that
   aspect's new value once the thing is taken ("" if nothing of it remains there). Code checks
   that the thing is one of those and has the aspect, and that it sets `stock` or `lacking`
   only on a container. A nonexistent aspect is refused with
   the available aspect keys (or an explicit statement that there are none), plus guidance
   that omitting `taken` is valid when no recorded aspect is being extracted.
   Found names/descriptions/aspects
   have the normal item bounds; `consumable` is required.
   Where the thing is: `found.in` must be a container at the place (`items/containers-at`:
   one lying here or inside one that does, open or closed; not one someone carries nor one
   serving here from elsewhere), checked by `judge/made-problem`; `found.with` must be the
   searcher or one of the `people`; both together are refused. With neither, a `from` that is
   a container at the place puts the thing in it, a `taken` host that is a container here puts
   it in the host, and otherwise it lies here (`find/placement`). An explicit `in` or `with`
   wins over those defaults. `spot` (1–80 characters, advised 60, `find/max-spot` and
   `advised-spot`) says where a thing lying here lies ("on the kitchen table"): allowed only
   with a `found` thing that lies here (no `in`, `with` or `from`), or with one `existing` id
   lying loose here; with anything else it is refused, and with one existing id that is
   elsewhere it is dropped (the ordinary miss). It goes only into the reply and the
   `:item/found` event's `:spot`, never onto the item, and nothing reads it back.
2. On the live world the engine rolls `rng/roll world [:find next-event-seq] 100` (0–99)
   against thresholds 100/75/50/25/0. Success emits `:item/found`: a fresh item with `:in`,
   `:custodian` or `:place` as placed; one with a `from` is made by `items/drawn-item` and has
   `:drawn-from` (every drawn thing has it, consumable or not; work's `made` uses the same
   helper). Finding marks no container dirty. With `taken`, its `:changes` hold the change to
   that aspect, as work records changes, and the reducer applies it: the goose leaves the
   hooks as it is made lying here. `w/done-to :item/found` is the item's `:custodian` when that
   isn't the searcher, so a person a thing is placed `with` learns of it without sight.
   Narration is in fixed forms from the ids and names: "Ada looks for mustard and finds the
   mustard in the pantry shelves.", "Ada looks for a lantern and finds the lantern here, on the
   kitchen table.", "Ada looks for the keys: Mrs Thorne has the keys.", with any `taken`
   change appended: "(Game hooks: empty)."
   Failure always emits `:item/not-found`. Only when the oracle supplied both `lacking` and
   a container source, set that container's `:lacking` to it. Never evict an unrelated aspect: a
   container with four non-lacking aspects records no aspect change. Without `lacking` or a source,
   record no aspect change either; never fall back to the place. A later search may disagree
   when an absence could not be recorded.

Both rolled outcome events record `what`, place, likelihood, roll key, roll and outcome,
visible to finder and people here. An existing-item miss records `what`, place, the `:existing` vector
and outcome only. Success records the complete item and source; failure records its
chosen aspect path and resulting aspects. Pure reducers apply them without calling or
rolling; replay equals live state. Replies, for a found thing and an identified one alike, say
where it is: "The Mustard is here (mustard), in the Pantry shelves (shelves)." (adding ",
which is closed" for a closed container), "The Lantern is here (lantern), on the kitchen
table.", "Mrs Thorne has the Keys (keys).", "You have the Spectacles (spectacles).", and for
goods shown as waiting ", waiting for Mrs Thorne"; or "You don't find it." Narration is short: "Daisy looks for mustard: there's none in the
pantry shelves." Bad answers receive up to three corrections (four total attempts); exhaustion emits only
system-visible `:adjudication/failed` (`:task :items/find`), plus usage, and replies neutrally
"you don't find it" without changing items/aspects. Calls log as
`adjudicator/items/find`, counted against cost. The default mock is certain, a plain item
drawn `from` the first container with stock in scope (in it when it is at the place, lying here
when it serves from elsewhere, lying here without one), never in anyone's hands, unless a
candidate name matches: then it gives `existing`. Ordinary mock scripts need not call `find`.

#### Work and the judge

`spend-time {doing, hours?, on?}` (turn-ending, every role, offered only with
`:items`) spends time on work or a pastime:

The tool and scene-judge prompts restrict timed activities to the current location: no travel,
round trips, collection or delivery elsewhere, or work across several rooms. Movement within
one location and use of what the containers listed in the scene hold remain allowed. Writing about or planning work elsewhere is not travel.
Before starting, both `spend-time` and `work-on` run the small `:items/activity-check`
adjudicator through their `:admission` hook. It sees `doing` and the actor's room as they could
see it (`activity-check/room`): the place's id, name, description, detail and aspects; the things
lying loose; every container lying here with its aspects (`stock`, `lacking`) and all it holds,
closed ones too, as the judges see them (`judge/containers-json`); what the actor carries; and the
names of the other people here. Nothing of other rooms, history or private state, so it can't say
where else a thing is. What it allows and refuses is set by its instructions,
`judges/activity-check.md` (with the tool `judges/tools/check-activity.md`; see `docs/prompts.md`
for what they currently say), not by code, which checks only the answer's shape. The mechanism is
general admission, so the criteria can change without a new action path.

An accepted answer is `{:allowed true}`; rejection is `{:allowed false :reason "correction"}`.
Rejection leaves the job unstarted and any interrupted occupation intact, and the agent can
choose another action in the same turn within its usual step budget. Mixed activities are
rejected as a whole. Technical failure also starts nothing and returns a neutral error;
details are recorded as an operator-only `:adjudication/failed` event. The check uses the normal
judge model, checked-answer retries, usage logging and cost cap. It runs after the action's
ordinary validation and before any effect or interruption. Replay makes no check calls. Default mocks accept
scripted activities; tests supply explicit rejection and failure answers, not prose heuristics.

If travel slips through, the completion judge is still instructed to return no changes of any
kind and explain that movement actions are needed first, rather than completing local portions
or making fetched goods. Elapsed time is not refunded. This addresses Bessie's round-trip job
`job-2090` in `claudeworth-medium-20261031-191616`, whose judge created new geese instead of
collecting the existing purchase. The rejection path is mock/offline-tested; real-model
classification has not yet been checked.

- `doing`: advertised as 3–200 characters (`items/advised-doing`), with a soft limit:
  decoding accepts up to 400 (`items/max-doing`); 401 is refused with the usual length reason.
  The tool description says at most 200, and Malli's `:json-schema/maxLength` overrides the
  model-facing JSON schema to 200 while validation keeps `:max 400`. The alias uses the same
  limits. It reads after "is" ("dusting the china cabinet", "resting in the garden").
  `hours`: optional, 0.5–4, default 0.5; rounds as `clock/rounds-for` gives them,
  at least one. `on`: optional list of up to 6 ids: items here (in a container or not) or carried
  by you, the place you're in, a container in scope (one whose `:serves` names this place, though
  no bundled world uses it), or people here, yourself
  included (see People's aspects). Fixed items are fine; duplicates are dropped. A rejected id
  gets an actionable reason; a person elsewhere gets "Mrs Pell is not here; people here: you
  (dawson), Lady Ashby (lady-ashby)". No `on` is normal for a pastime, and most pastimes change
  nothing.
- `work-on {items, doing, hours?}` remains an alias for now: `items` (1–6 ids) means `on`, with
  the same effect. New scripts and briefs should use `spend-time` and `doing`, not `activity`.
  `sleep` in Claudeworth stays separate and unjudged.
- Its effect is a job, `:item/work-begun` (operator-only; data: the job), and an occupation
  (`occupation/occupy`, seen by the room: "Hale is dusting the china cabinet until 15:30") whose `:busy`
  carries the job id as `:job`. The job table is `(:item-jobs world)`, keyed by id (`"job-<seq>"`):
  `{:id :actor :items [..] :doing :place :started round :due round}`, with `:people [..]` when
  `on` named people (an id that is an item's or the place's is a thing, never a person). Read it
  with `items/jobs`.
- **Judged effects wait until the work is over.** At the start of each round, after arrivals,
  releases, hibernation and the tidy judge, and before approved bridges and systems, the engine takes the jobs that
  end, in order of `:due` then id (decided on the world as the round starts, before releases):

  | Situation | What happens |
  |---|---|
  | the worker has been retired | dropped: `:item/work-ended`, operator-only, no call |
  | the worker's `:busy :job` is no longer this job (they stopped after `rouse`, or something replaced the occupation) | stopped early; minutes worked = (this round − 1 − started) × minutes per round |
  | the job's `:due` has come | finished; minutes worked = (due − started) × minutes per round |
  | otherwise | still going on |

  `carry-on` keeps the occupation and its job, so the work runs to its end.
- For a stopped or finished job, **focus** (`item-work/focus-things`) is the named things still
  in reach: the room if named, and items at the job's place or carried by the worker, or a
  container in scope, each followed by everything inside it. `items/in-reach` stays items-only.
  The **scene** (`item-work/scene`) always includes the place, focus, up to 12 other loose
  things lying there (not containers or what is in them), `containers` (every container in
  scope not in focus, open or closed, each followed by everything inside it at any
  depth: `items/containers-for`), and people: those present, and the judged
  people (`item-work/judged-people`: the worker, wherever they are, then the people named in `on` who
  are still at the job's place, alive or dead). Dead people lying at the place are included too.
  **Judged things** (`item-work/judged-things`) are the place, focus, carried things,
  other loose things, the containers and all they hold, and the judged people, once each (a person whose id is also a
  judged thing's isn't judged). With no time worked, the job ends
  with `:item/work-ended`, seen by the worker and people at the place, and no call. Every other
  activity is judged, even one naming nothing at an empty place, because the worker can always
  change. The engine
  asks the scene judge and emits `:item/work-done`, seen by the worker and people at the place:
  `{:job :actor :place :doing :minutes :stopped-early? :luck :summary :changes [..]}`, plus
  `:gone [{:item :name :fate}]`, `:absorbed [{:item :name :into}]`, `:made [item ...]`
  (complete new items), and `:fetched [id ...]` (which made entries were drawn from a container's stock)
  when there are some. The judge is instructed to ensure its summary roughly matches
  `changes`, `gone` and `made` in the structured outcome; code does not judge the prose.
  Each change is `{:item id :aspect k :from s :to s}`, `{:place id ...}` for the room or
  `{:person id ...}` for a person; `:from` is nil for a new aspect and `:to` nil for one removed.
  Its reducer sets or removes each aspect (on the item, on the location under `[:space :locations
  id :aspects]`, or on the agent under `[:agents id :aspects]`), touches the changed
  items and named focus, removes gone and absorbed things (recording their fates), adds the
  made ones (touched too) and removes the job. Jobs with disjoint scopes (place, containers in scope,
  focus items’ places, the worker and the people named) are judged
  concurrently on the pre-batch world; overlapping jobs remain sequential, so a later judge
  sees an earlier one’s result. Events, usage and call logs stay in due/id order; on the same
  aspect the last applied wins. It reads "Nellie
  finishes sweeping the drawing room and dusting the piano. (Drawing room: swept, the hearth clean;
  Piano: dusted)." or "(Lady Claudeworth: hair dressed high, with combs)" (each thing's changes by their new values, which are whole phrases, or "no
  longer lacking" for an aspect `:lacking` removed, hyphens in the key read as spaces;
  "leaves off" when stopped early; the summary is left out when it only repeats the opening),
  followed by each thing gone with its own fate, with no label ("Rib of beef: eaten at supper.
  Goose: hung on the third game hook."), then "Made: Beef stock in the saucepan; Beef bones."
  when something was. A thing left on another shows in that thing's changes too ("(Game hooks:
  one goose hanging on the third hook)"). Absorption and drawing read "Put away: Loaf sugar (in the Pantry shelves).
  Fetched: Dripping tin."
- **Things gone.** `gone: [{thing, fate, on?, aspect?, value?}]` lists the things in focus,
  carried or `also_here` that stop being separate things, each with a required `fate` (1–200
  characters, 100 advised) saying what became of it. The judge asks whether someone could pick
  it up again as it was. If not, it's **used up**: no `on`, and only unfixed items marked
  `:consumable?` (food eaten or cooked into something else, fuel burnt, an ingredient used up).
  If so, or it's now part of something that stays (a goose hung on the game hooks, holly put up
  over the pictures, a note nailed to a door, an apron put on), it's **left on** that thing:
  `on` names the place, a judged thing or a judged person that isn't gone itself, and `aspect`
  and `value` set the aspect that now records it. Any movable thing may be left so, consumable
  or not, but not a fixed thing or one whose identity a mechanic needs
  (`items/identity-bound?`), and only one lying at the job's place or carried by the worker
  while there. The two shade into each other; the instructions say either is fine when it's
  unclear, since what matters is that the fate says what happened and anything still there is
  recorded in an aspect. The host's aspect is an ordinary change, checked and capped with the
  rest (it wins over a `changes` entry for the same aspect). The thing comes back only by a
  judged step: `find` (`taken`), or work making it again (below).
- **Promotion, absorption and fates.** Work may make at
  most two things (`items/max-made`). A `made` entry without `from` may be the activity's
  direct product from everyday supplies, with no tracked source or use-up needed (a letter,
  a list, plans, a dish). Keep `from` for drawing from a container's stock (a listed container
  with a `:stock` aspect), not for making a work product. A made thing may not have `stock` or
  `lacking` aspects (it is no container). Each entry gives `name`, `desc`, optional
  `aspects`, a required boolean `consumable`, optional `from`, `held` and `in`. Writing/drawing
  products are not consumable; dishes are. Make a thing only if someone will carry, hand over,
  serve or keep it; otherwise describe the result as an aspect (the room's table "laid for
  dinner"). Do not promote every utensil used. An everyday object the work used that had no
  record is recorded when the work leaves something in or on it that someone will come back for
  (entries written in a book): a `made` item, as it is now, if someone will carry or fetch it,
  otherwise an aspect of the place or a listed thing; never a particular object the state or
  the worker's account puts elsewhere.
- **The made review** (`manor.judging.made-review`). When a checked work verdict makes
  something with neither `from` nor `taken` (not for acts or hiring references), the judge gets
  one more turn in the same conversation: the new things by index, the finder's candidates
  (things here, then the 60 most recently touched, id and name, as the worker knows them: see
  Hidden things), one optional `inspect`, and a
  `review` tool. For each new thing it says new (fine for things of which there are many: a
  loaf, a duster) or `same: <candidate id>`. A candidate here or carried by the worker is used
  instead of a copy; one elsewhere isn't to hand, so nothing is made and the judge must give a
  new summary. Other effects stand, and aspects of things not to hand are never changed. If the
  review fails, the first verdict stands. Its calls are recorded as `judge`; the mock answers
  every thing new. A made thing gets a fresh id, the consumable flag, and
  the first gone thing's owner if any. A made entry may give `taken: {thing, aspect, value}`
  when it was until now only an aspect of a judged thing (the goose taken down from the game
  hooks): that thing must stay and have that aspect, which gets the new value ("" removes it).
  The judge describes it as it is now (faded garlands, not fresh holly). A drawn thing gets `:drawn-from`, consumable or not (`items/drawn-item`).
  Placement: `in` a named container in reach takes precedence; otherwise explicit `held: true`
  puts it in the worker's hands and `held: false` at the job's place. The judge is instructed
  that things naturally kept about the worker (a letter, a list, a note) are held; dishes and
  large things aren't. Without either option, keep the deterministic default: in the worker's
  hands when no place-bound focus was named, else at the job's place. A place-bound focus is the named
  room or an item lying at a place (including inside a container), rather than carried.
  `absorbed: [{thing, into}]` folds an absorbable thing anywhere in the scene (focus,
  `carried`, `also_here` or `containers`) into the stock of a listed container that stays. It is
  removed, with fate "put away in the <container name>". **The same answer must give that
  container's `stock` in `changes`** (decision C9): the whole phrase for all it now holds
  untracked; it may repeat the present value (then no change is recorded) but can't be empty
  ("absorbing into the Pantry shelves (pantry) changes what it holds: give its stock in changes,
  ..."). An identity-bound thing is refused with a reason saying it must stay separate. All
  real contents of a container must be absorbable and absorbed
  too; the refusal names what is left when the judge was shown it all (the scene judge, the tidy
  judge and the steward, which sees every container here, always are). A thing cannot be both absorbed and
  gone. The judge's instructions ask it, before absorbing, whether anyone would later want that
  particular thing (decision C12): costly, rare, old, personal or one-of-a-kind things stay
  separate; a fine thing goes in only where the stock is already a collection of its like, the
  phrase still saying what the collection is. Code doesn't check this.
  Something partly used is not used up: change its `:amount` ("about 17 lb left").
  An activity happens in one place, and nothing is carried elsewhere by it: carrying something
  to another place doesn't make it gone. Leave it as it is; characters carry things with `take`
  and movement actions, and dishes are used up where eaten. When leftovers or supplies are
  put away into a container here (leftovers set in the pantry, groceries shelved), absorb
  them into that container: they join its stock and get a "put away" fate, and its `stock`
  is given. Never describe a thing as moved, hung up or put away
  in an aspect while leaving it a separate thing where it was: make it gone or absorb it. If
  nothing became of it, leave it as it is. This is judge guidance, not a new effect or semantic validator. Leaving any
  thing untouched is always a valid answer. For ordinary work, the judge may infer everyday
  objects, materials and tools reasonably available in the location and setting unless the
  supplied state says otherwise; separate item records or individually named aspects are not
  required; so are the everyday supplies such a place would ordinarily have, unless something
  shown says otherwise. What is unusual, costly, special or one of a kind is to hand only if it
  is tracked or a container's `stock` says so. Work on a container's stock is recorded in its `stock` and
  `lacking` without making each object a separate item. Dialogue alone does not establish a purchase, delivery, handover
  or movement of a particular object: the judge checks such claims against current state and
  must not endorse an unsupported transaction or invent its specific goods. This restriction
  does not make ordinary supplies unavailable. Judge independent work that remains possible,
  explain a missing prerequisite only when it actually prevents the work, and keep the summary
  in-world rather than referring to the judge's supplied scene.
- **The judge** is a narrow model call, not a character and not a bridge; characters never hear of it.
  `item-judge/judge-request` builds it from the worker's judge view (`item-work/judge-view`,
  the world as the worker knows it; hooks such as the brief, the work brief and the order
  books get that projected world too), from the optional `:items :judge-brief` (`(fn [world] text)`),
  optional suggested aspect keys with short glosses (`:items {:aspect-keys {:cleanliness "how
  clean or dirty it is" :repair "damage, wear or needed repairs" ...}}`), time, worker's name and persona, doing,
  what the worker carries (`- Carrying: Pipe (pipe)`, or `nothing`), minutes worked, whether stopped early, and luck (1–100, 50 ordinary, `rng` key `[:judge job-id]`).
  Claudeworth suggests cleanliness, repair, state, amount, stock and lacking. These aren't a
  closed vocabulary: other well-formed keys are allowed. The user message's scene is:

  ```clojure
  {:place {:id "kitchen" :name "Kitchen" :desc "..." :aspects {...}}
   :focus [{:id "kitchen-range" :name "Kitchen range" :desc "..." :aspects {...}}]
   :carried [{:id "goose" :name "Goose" :desc "..." :consumable true}]  ; only when there are some
   :also_here [...]
   :containers [{:id "larder-shelves" :name "Larder shelves" :container true
                 :aspects {:stock "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"
                           :lacking "flour; meat; eggs; vegetables"}}
                {:id "meat-safe" :name "Meat safe" :aspects {:repair "the gauze torn"} :container true :closed true}
                {:id "sirloin" :name "Sirloin of beef" :in "meat-safe" :consumable true}]
   :people [{:id "mrs-finch" :name "Mrs Finch" :appearance "..." :aspects {:apron "floury"}
             :doing "cooking dinner" :person true}
            {:name "Nellie" :doing "blacking the range"}]
   :recent ["[17:00] Mrs Finch says: ..."]}
  ```

  `people` lists everyone present and the judged people: those the judge may change are marked
  `person: true` and have their id, `appearance` and `aspects`; the others are context, by
  name and what they're doing. All may show `physical` (each faculty as `{level, cause?, set_at}`,
  with `set_at` a short time), `impediments`, and `dead: true`.
  When the scenario has `:inner` (see Inner state), everyone's
  entry also has `inner` (every fixed key, an empty one as `{"value": ""}`, then the open
  ones, each `{"value": "...", "set_at": "18:30"}`), and the judged people's also have their
  `persona`, `situation` and `outlook` (the notes about the world their temperament gives
  them, a list of strings; see "A judge reads a person's outlook").

  Focus includes container contents as above, with `in` only when that container is also in
  focus or in `containers`; entries mark `consumable: true`, `container: true`,
  `closed: true` (a closed container) or `room: true` when appropriate,
  and `drawn_from` names the container a drawn thing came from.
  `carried` (work only, `item-work/carried-things`) has the same shape: what the worker holds
  that the job didn't name, with what's inside it, wherever the worker is, so work can still
  use it or leave it somewhere without the agent having named it.
  `also_here` has the same item shape, at most 12; containers and what is in them are excluded from it.
  `containers` has the same shape without `desc`, `closed: true` marking a closed container,
  `at` a container lying elsewhere that serves this place, and `in` naming the container for
  each thing inside one. There is no `stores` list. All of it is
  in reach: the judge may change, use up or absorb it though the worker didn't name it. The
  instructions say that things in a closed container the worker didn't name may be used where
  the work would naturally go to them, without narrating their discovery unless the worker
  would have opened it, and that something not in the scene is out of scope, not proved absent:
  the summary never says a thing is missing or never arrived because it isn't listed. No other
  rooms or other people's holdings (except the judged people's `carrying` for an act) are added
  to the scene. A focused container still includes its contents, open or closed, as before.
  `recent` is at most 10 narrated lines the worker saw since this job began, excluding events
  only they saw (notes and private replies); it uses `recent/visible-events` and the same
  narration as agent prompts, not a separate visibility rule. Shared whispers may be included.
  Room detail is not sent.
  Instructions say most activities change little and a pastime often nothing: empty answers
  are normal, and the judge must not invent events to make it eventful. A container holds its
  listed contents and what its `stock` says, and nothing else. Change only aspects affected by this activity;
  the place's aspects describe the room itself, not its contents.
  It has one required tool, `judge {changes: [{thing, aspect, value}],
  gone: [{thing, fate, on?, aspect?, value?}], absorbed: [{thing, into}],
  made: [{name, desc, aspects?, consumable, from?, held?, in?, taken?}], summary}`: each change sets one aspect of one
  thing, and `value: ""` removes it. With `:inner`, the tool also has `inner: [{person, key,
  value}]` beside `changes`, and the instructions an "Inner state" section (see Inner state).
  Both work and acts also accept `physical: [{person, faculty, level, cause?, minutes?}]`,
  `impediments: [{person, key, value}]` and `died: [{person, cause?}]` (see Physical status).
  These may change only judged people; faculty levels must fit the faculty, and `minutes`
  applies only to disabled consciousness. Death cannot be reversed: the dead may have only
  aspects and impediments changed (and held things transferred by an act). Impediments have
  their own cap of 3; their phrases and causes are never interpreted by code. Most work
  changes none of these; physical hurts belong in impediments, not outward aspects.
  Checked physical changes follow the work/act result as separate physical events with their
  own stored audiences and interrupts, never as arbitrary patches. The engine sends it through
  the run's LLM with the model `:judge-model` (a run option; nil means `:model`) and the run's
  `:reasoning` and `:max-tokens`, without holding the world lock. Each call is in the llm log as
  agent `"judge"` and its usage is an `:llm/usage` event, so it counts towards `:max-cost`;
  replay uses the recorded events and never calls it.
  **A work's job** (one with `:work-order`, from `do-work`; see `docs/fixtures-design.md`)
  also asks for `work: {outcome: "as-planned" | "flawed" | "failed", item?: {name, desc,
  aspects?}}`, before the summary; only then is `work` in the tool. It's required: an answer
  without it is sent back ("this job carries out a work: give work, ..."), and the item's
  aspects are checked like `made`'s. The verdict's `:work` is `{:outcome kw :item?}`. The
  scenario's `:items :work-brief` (`(fn [world job] {:instructions :section})`, set by
  `works/install`) adds `judges/scene-work.md` to the instructions and a `## The work`
  section (the plan, its `who`, the phase, the planned thing, the target and destination, and
  the worker's position or contact trade) after the activity. The work itself is applied only
  from `work`, by `works/after-job` (`:works/done` or `:works/failed`); side effects come
  from the ordinary fields.
- **Checks on the answer:** a change names a judged thing ("you may change only these things:
  hall, clock; not umbrella"); its aspect's name is normalised as argument names are
  (`glass_eye` and `glassEye` are `:glass-eye`) and must then be a key (`items/aspect-key?`); a
  value is at most 200 characters (100 advised); `stock` and `lacking` may be set only on a
  container ("the Grandfather clock (clock) isn't a container, so it can't have stock: ...");
  no thing may end up with more than 4 aspects besides an `amount`, counting those
  it has less those removed ("the Grandfather clock (clock) would have 5 aspects (...); a thing
  has at most 4, not counting amount: change one it has instead, or remove one with the value \"\""); a summary of 1-300
  characters. When the same aspect of a thing comes twice, the last counts. Other keys (a `desc`,
  a `name`) are dropped, so existing things keep their identity and descriptions, and unchanged
  values (or removing an aspect a thing hasn't got) are left out, as are changes to removed
  items. `gone` names things in focus, `carried` or `also_here` once each ("say what became of
  each thing only once"), each with a fate. One without `on` must be consumable and unfixed ("the
  Saucepan (saucepan) isn't consumable, so it can't be used up: if it's now part of something
  here, give `on`, `aspect` and `value`; otherwise leave it as it is"); one with `on` needs all
  three with a nonblank value, a host that stays, and a movable, untracked thing with the job
  (see Things gone). A container goes only with all its real descendants gone too, and one with
  a `stock` aspect only if the same answer clears it (S2). The check reads the world, not just the scene:
  hidden contents or contents beyond the 12-item cap cannot be orphaned. The rejection names
  no unseen things and suggests naming the container with `on` next time; `made` has at most 2 entries (name 1-60, desc 1-400 characters, optional
  aspects as above, required consumable flag, optional boolean `held`); any `from` must name
  a container with stock among the judged things. Source-free products need no use-up; whether they are the activity's
  direct product is the judge's decision, not a code classifier. An `in` must be a container in reach that is neither gone nor absorbed.
  A `taken` must name a judged thing that stays and an aspect it has.
  With `:inner`, the `inner` list is checked too (see Inner state). Without it, an `inner` list
  is dropped like any unknown key.
  A bad answer is sent back with the reason, up to four total attempts. Exhausting those
  attempts, or an exception, gives `:item/work-done` with no changes and a
  neutral summary ("Hale finishes dusting the china cabinet."), plus an `:item/judge-failed`
  event (`:visible-to :system`) with the reason. The run isn't paused.
- **Mock runs:** a call with role `:judge` goes to the scenario's `:mock-judge` if it has one,
  else to `item-judge/mock-judge` (each focused thing gets cleanliness "just seen to", and each person
  named in `on` who is still here a state "just seen to"; it leaves the worker alone unless named,
  so without `on` it changes nothing and makes nothing, and never changes inner or physical state;
  an immediate act changes nothing by default). Thus `:mock-policy` never sees the judge. Its context has
  `:world :job :things` (all judged things), `:focus` (named things still in reach),
  `:minutes :stopped-early? :luck :step`, and it returns `{:tool :judge :args {..}}`.
  `item-judge/judgement` takes the response, world and judged things, so every check includes real
  container contents.

#### Immediate acts: `act-on`

Opt in with `:items {:act-on? true}` (Claudeworth does). `act-on {on, with?, doing}`
is a final action, judged at once, not an occupation. `on` names 1–3 other people here, alive or
dead; `with` names up to 2 items here or carried by the actor; `doing` has the same bounds
as `spend-time`. The actor must be alive, conscious and at a place. Bound hands, a gag or
blindness do not forbid an act: the judge sees the statuses and decides what is possible.
Use it for immediate acts on people (seizing, binding, freeing, striking, searching, reviving);
use `spend-time` for longer care. Work's effects still wait until it ends.

Its `:run` calls the `judge-job` service with a deterministic `"act-<seq>"` job-like map with
`:act? true`, people from `on`, focus from `with`, and the actor's place. The work judge is
called inside the turn, before the next actor, with "An immediate act, a few minutes", no
time-worked line, and the usual luck roll. The judged people's `carrying` lists item ids and
names. The answer may change aspects, inner state when enabled, statuses, impediments and
deaths, but cannot make, use up or absorb things. Only an act accepts
`moved: [{item, to}]`: an item directly held by the actor or a named person, each item once,
to a judged person's id or `"place"` (dropped here). Container contents stay inside it.
Other people's or loose items cannot be transferred this way; known reachable items still
use `take`. Duplicate transfers or destinations outside the judged people are rejected;
no-op transfers are omitted. An entry's `item` may also be a judged person (the actor or one
named): `to` a living judged person puts them in that person's custody, taken (`:custodian`,
`:taken? true`, see Custody and following); `to: "place"` ends whatever custody they were in. It
is refused for someone moved to themselves or to the dead, for a loop of custody, and for more
than `custody/max-taken` (4) people taken and fixed things together in one person's custody;
freeing someone in nobody's custody, or moving someone to the person who already has them, is
omitted as a no-op. An entry's `item` may also be a **fixed thing** (custody phase 3) when the act
takes hold of it (the job's `:holding`, which only `take-hold` and `put-down` set; a fixed thing
merely used in `with` isn't moved) or a judged person has it, never a store, and only `to` the
actor or `"place"`: in the actor's custody it is still `:fixed?`, with `:custodian` and no
`:place`; set down it stands at the place, still fixed.

**`take-hold {of, with?, doing}`** (offered with `act-on`) is the same judged final act with
`of` in place of `on`: 1–3 other people here, alive or dead, not already taken by the actor,
or **fixed things** standing here (not inside anything, not a store; one held by a helpless person
may be taken hold of too); ordinary things are refused, pointing to `take`. The job puts the people under
`:people`, the fixed things under `:items` with `with` (a barrow) and under `:holding`, and the actor's view plus
`custody/max-taken` caps them before judging. The judge is told (`judges/custody-take.md`,
`judges/scene.md`) to weigh the person, the thing, what they already have and any aid, and to
refuse something built into the house, pointing to a `remove` work; a failed attempt simply
leaves `moved` out. Its job carries `:custody :take`, which adds a line to
the judge's activity (`judges/custody-take.md`) saying to put each in the actor's charge with
`moved` if it succeeds. **`put-down {item, doing?}`** naming a person the actor has taken lets
go of them: that call is judged through its `:run` (the `judge-job` service, job
`:custody :let-go`, `judges/custody-let-go.md`, `doing` defaulting to `custody/letting-go.md`);
a fixed thing in the actor's custody is set down the same way, judged (its job's `:items`,
`doing` defaulting to `custody/setting-down.md`), and stays fixed where it is set down; an
ordinary thing is put down free. Its `:ends-turn?` ends the turn only for the judged call. A follower can't be put down. `give` and `put-in`
refuse a fixed thing someone has with `custody/fixed-carried.md` (set it down with `put-down`),
and `take` refuses any fixed thing, even from a helpless person (whose fixed things may be taken
hold of). In views a fixed thing in someone's custody is in their `you.carrying` with `heavy:
true`; others see `moving: ["moving the wardrobe (wardrobe)"]` on the person (`custody/moving.md`;
`custody/beside.md`, "with the wardrobe (wardrobe) beside them", while they're helpless; in
`people-here`, `look` and the judges' scenes) instead of it in their `carrying`; the judge's
activity line `Carrying` marks it "fixed: they are moving it", and an act's `carrying` marks it
`fixed`. Someone with a fixed thing in their custody doesn't hibernate. Weight never slows anyone
yet. Moving a fixed thing is this and nothing else: works have no `move` kind (custody phase 4),
and an away alter's worker takes its thing with `take-hold` (Works, below). The mock judge succeeds at
both (`:custody` on the job); scenario mock judges should look at `:custody` too.

`:person/acted-on` records `{:act :place :on :with? :doing :luck :summary? :changes :moved?}`,
with the actor as `:actor`. Its reducer applies aspects and transfers (`:moved` entries
have `:item :from` and either `:custodian` or `:place`, or for a person `:person :from?
:custodian?`); physical and private inner changes follow
as their existing events. The act is seen by people here who can see, and always by the
people acted on unless unconscious. It interrupts named busy people even if no status
changed, except those made unconscious or dead. Its tool reply is the summary.
A failed judgement still spends the final action and records an act with no changes, a
neutral reply, and a system-only `:item/judge-failed`; there is no occupation.
Turns run one at a time, so an actor made unconscious or killed by an earlier act in the
round takes no turn. `:mock-judge` handles acts as well as work; inspect `:job :act?`.
The burglary fixture demonstrates both binding and a seizure with a transfer, without
classifying `doing` prose.

#### The tidy judge

Putting a thing in a container, or taking one out, changes what it holds at once, but its
`stock` and `lacking` change only when a judge says so. So the reducers mark a container
**dirty** (`:items-dirty`, a set of ids in the world; `items/dirty`) whenever a deterministic
action changes its contents: `put-in` into it (and out of the container the thing was in),
`take`, `give` or `put-down` out of it, a thing added straight into it during play
(`:item/added` without `:start?`: belongings, not a world file's or `:init`'s items), and goods
a shop sends up out of it (`:deliveries/sent-up`). Changes a judge made itself never mark: the
scene judge's `made … in`, `gone` and `absorbed`, an act's `moved`, the finder's `from`, the
steward's, and works (install, move, remove). A container that is gone loses its mark. The
marks are reducer state, so they replay.

**When.** At the start of each round, after arrivals, releases, coming to and hibernation, and
before the jobs ending then are judged (`work/run-tidy!`). The dirty containers are grouped by
place (`tidy/due-places`): a carried one counts where its holder is (`items/current-place`),
and waits, keeping its mark, while they travel. Each place gets one call, the places
concurrently on one snapshot; then each place's records and its event are emitted in place-id
order. Places can't overlap, since a container is at one place.

**Skipped** without a call when code knows the judge could change nothing (`tidy/skip?`): no
container there has `stock` or `lacking`, and nothing in a dirty one is absorbable (a
notebook put in the sideboard). The marks are cleared all the same, by
`:items/tidied {:place :clears [ids] :skipped? true}`, `:visible-to :system`. **Past the run's
`:max-cost`** no call is made and the marks are kept, so the pass runs when the run goes on.

**What it sees** (`tidy/request`; agent `"tidy"` in the llm log, kind `:tidy` in the cache
report): the place (id, name, desc, aspects); `containers`, every container lying there and
every dirty one carried there, each followed by everything inside it at any depth, open or
closed, as the judges see them (`judge/containers-json`) with each thing's `desc` and `owner`,
dirty ones marked `dirty: true` and carried ones `carried: true`; and `recent`, the last 12
narrated item lines at the place (`find/place-history`). No people.

**What it may answer** (tool `tidy`, `resources/prompts/judges/tidy.md` and
`judges/tools/tidy.md`): `absorbed: [{thing, into}]`, `changes: [{thing, aspect, value}]` with
`aspect` only `stock` or `lacking` and `thing` only a container here (any of them, not just the
dirty ones), and `summary` (for the record, at most 300 characters). The checks are the scene
judge's (`judge/checked-verdict`): only absorbable things inside a container, a container only
with all it holds, `into` a container here that stays, each container absorbed into given its
`stock` in the same answer (C9; a repeated phrase is accepted and not recorded as a change),
identity-bound things refused. A bad answer is sent back with the reason; after the usual
attempts it fails, and `:items/tidied {:place :clears :failure reason}` (operator-only) clears the
marks with nothing changed, so one bad answer can't loop for ever.

**What it emits.** `:items/tidied {:place :summary :changes [..] :absorbed [{:item :name :into}]
:clears [ids]}`, seen only by the operator: nothing is narrated to the characters, who see the
result in their view. Its reducer applies the changes, removes the absorbed things (recorded
under `:items-gone` with the fate "put away in the <container>"), and clears the marks.

**Mock runs.** A call with role `:tidy` goes to the scenario's `:mock-tidy`, else
`tidy/mock-tidy`: it absorbs the absorbable things in the dirty containers (whole subtrees
only) into the nearest container that stays, giving its stock (its own phrase, or with none
the absorbed names), and on every container here drops the `;`-separated `lacking` entries
that name, by whole word, a thing now in a dirty container ("sugar" matches "Loaf sugar", but
"tea" does not match "meat"; meat put in the safe clears "meat" from the shelves beside it).
Its context has `:world :place :dirty`. The mock shop appraisal calls a line consumable when
its name has the word candle(s), soap, polish or matches, as the appraiser's rule does.

#### The nightly steward

Opt in with `:items {:steward {:at "02:00" :idle-hours 6 :max-per-call 8}}`; absent means
no pass. Claudeworth currently uses `:idle-hours 4` for testing (the other values above
are unchanged); it may be raised again later. At round start **after ending jobs**, before approved
bridges and systems, the steward sees leftovers after work and before anyone creates new work.
It runs when the game clock reaches or crosses `:at`: the most recent scheduled time must be
at or after the run's clock start and not already recorded. A run starting at 20:00 skips that
day's already-past 02:00 and runs at the next 02:00; starting exactly at 02:00 runs immediately.
`:items/steward-ran {:day "1904-10-16"}` records the day under `:items-steward-day` in the
world, even with no candidates; replay reproduces the once-per-day decision.

Code selects things it may clear away (`items/clearable?`: unfixed, consumable or drawn from
stock, not a container with stock of its own) lying at the place, loose or inside any container
there at any depth, open or closed, never carried, untouched for at least
`idle-hours` of game time. Starting items age from the clock start. Candidates are grouped by
place (place-id order), oldest `:touched` first, id breaking ties, at most `max-per-call` per
place; excess waits for another night. Goods with a `:waiting` marker stay candidates like any
other: no code keeps them out. While shown as waiting, a candidate's JSON has `waiting: "for
Hale since Wed 12:30"`, and one instruction line says such goods are paid for, to be collected
or sent up, and are left unless plainly forgotten for days, then cleared away with `gone`,
never folded into stock: absorbing an identity-bound thing (`items/identity-bound?`) is
refused for every judge. The steward also sees **sleepers**
(`item-steward/steward-sleepers`): active people whose `:busy` has `:asleep?` or
`:hibernating?` (a routine keeping them out of play, such as Claudeworth's villagers), and who
haven't been roused, each at their location. Without inner state only those who have aspects,
physical statuses or impediments are sleepers; with the scenario's `:inner` (see Inner state)
everyone asleep or hibernating is, aspects or not. **Hindered** people
(`item-steward/steward-hindered`) are other active people here with statuses or impediments,
including the awake, roused and unconscious. The dead are never candidates. A place with
candidates, sleepers or hindered people gets a call; empty places cost nothing. Someone who
stays awake keeps their outward aspects: the steward may change only their physical problems,
not their aspects or inner state.

One narrow `ask-structured!` call per place sees only its place; with candidates, `containers`
(every container lying here, each followed by all it holds at any depth, open or closed, as the
tidy judge sees them: id, name, desc, aspects, owner, `in`, `consumable`, `drawn_from`,
`container`, `closed`) and `loose` (the candidates lying outside any container), each candidate
marked `candidate: true` (`item-steward/scene-things`); without candidates both are empty. Then
`sleepers [{id name appearance aspects physical? impediments?}]`, plus
`hindered [{id name appearance physical? impediments?}]`. Faculties have `level`, optional
`cause`, and `set_at` (a short time). Hindered people have no
private context or inner state in this request. With inner state each sleeper also has their
`outlook` (the notes their temperament gives them), their `inner` state (as the work judge sees it: every fixed key, with when each
entry was set), and how they spend the night: someone asleep has `went_to_sleep` (the round
of their last `:agent/occupied` in the run's events, `item-steward/occupied-since`; left out
when there's none, e.g. after a load that started them asleep) and `wakes` (their `:busy
:until`); someone hibernating has `doing` (their routine's activity) and `since`, from the same
event. Times are short ("Sat 22:30", "07:30"). No recent lines.
The `steward` tool accepts `changes`, `gone` (`[{thing, fate}]`, never `on`: the night leaves
nothing on anything), `absorbed`, `physical`, `impediments`
and required `summary`, never `made`, `moved` or `died`. It may absorb an absorbable candidate
(`items/absorbable?`, unchanged) into any container here, with or without a `stock` yet: the
one it is in, or for a loose one the container where such things are kept. Every container
absorbed into gets its `stock` in the same answer (C9; it may repeat the present phrase, and
then no change is recorded; it can't be empty). It may use up a candidate with a fate, change
any aspect of a candidate, or leave it; even non-consumable drawn candidates may be used up
(discarded). It may set or clear `stock` and `lacking` on any container here, and nothing else of
one (`tidy/change-scope-problem`, shared with the tidy judge). Things shown only for context
can't be used up or absorbed: "fresh-in isn't marked candidate: it is shown only for context,
and stays as it is; you may use up or absorb only these: ...". Never the room. Its instructions
follow the tidy judge's on absorbing, `stock` and `lacking` (C12, and S3: a `lacking` entry goes
once the thing is kept anywhere here), and add that these things have lain untouched for a long
time, so it may be readier to fold plain supplies away. The mock (`item-steward/mock-steward`)
absorbs each absorbable candidate (whole subtrees of candidates only) into the nearest container
above it that stays, and a loose one into the first container here with stock, or the first
container here; with no container here it leaves things alone. A sleeper's aspects may only be
removed: the steward is told to remove those that wouldn't last the night (hair let down,
evening dress taken off) and leave the rest (a grease-stained apron stays stained), which is its
judgement; a change that sets one is refused ("a sleeper's aspects can only be removed, with the
value \"\"; ...") and corrected up to three times, as usual. Container checks use all world
contents as for work. Unknown fields are dropped; they cannot create anything.

With inner state the tool also has `inner: [{person, key, value}]`, and the instructions add
lines in this sense: sleepers have an inner state, which only they know, and each entry says
when it was set; the night passes for them between then and the morning, so update their
inner state to take that time into account, since some things change over a night and some
don't, which is the steward's judgement; an empty entry is a normal state and leaving someone
as they are is a normal answer; a sleeper's outlook is what they believe about the world, and
the steward judges how things sit with them as someone who holds those beliefs, not as a neutral
or kindly observer would; then the keys and the
open-key cap (`inner/key-instructions`). Nothing in them says that anything fades or that rest
eases it: whether it does is the steward's call. The list is checked with
`inner/checked-changes` with the place's sleepers as the judged people ("you may change the
inner state only of these people: mrs-pell; not dawson"), and a bad answer is sent back once.
Outward aspects stay remove-only.

For sleepers and hindered people, `physical: [{person, faculty, level, cause?}]` may clear an
existing faculty (`normal`) or ease `disabled` to `impeded` where that faculty permits it.
`impediments: [{person, key, value}]` may clear or rephrase an existing impediment, never add
a new key. The judge decides whether the new phrase is milder; code does not rank prose.
Instructions say a twisted ankle may ease and someone unconscious come to, but ropes and
gags do not untie themselves. New problems, worsening levels and out-of-scope people are
refused through the usual checked-answer retry.

Calls are logged as agent `"steward"`, use `:judge-model` and count toward cost. The shared
one-correction lifecycle applies; a final failure leaves things alone and records
`:items/steward-failed` (`:system`). Every checked result is `:items/stewarded`, operator-only,
with `{:place :summary :changes}`, plus named `:gone` and `:absorbed` when nonempty. Its
reducer records removals and fates, and touches changed candidates; a sleeper's removal is a
change `{:person id :aspect k :from v :to nil}`. It never holds inner state: the sleepers'
inner changes follow it as operator-only `:person/inner-changed` events with `:source {:steward
"1904-10-16"}` (see Inner state). Its short narration is "Steward at Kitchen:
Idle things were put away.", with its changes after the summary as for work ("(Lady Ashby: no
longer dressed high, with combs)": a person's removed aspect reads by its old value), then
each thing gone with its fate ("Dripping tin: worn out and discarded.").
Physical recovery follows as operator-only `:person/physical-changed` or
`:person/impediments-changed` events (`item-steward/eased-events`), without interrupting or
waking sleepers. Characters see no steward event: they discover the changes in their views.
A call with role `:steward` goes to the scenario's `:mock-steward` if it has one, else to the
default mock (`item-steward/mock-steward`, context
`:world :place :candidates :sleepers :hindered :step`), which absorbs everything it safely can
into the first container with stock in scope, giving its stock unchanged, otherwise leaves it, and removes nothing from sleepers and
changes no inner or physical state. A scenario's `:mock-steward` may return `:inner`,
`:physical` or `:impediments` in its args (the dressing fixture updates inner state; the
burglary fixture eases an ankle but leaves the ropes).

Provisions can also be consumable items, a parcel each, whose `:amount` the judge rewrites as
they are used (Claudeworth's purchases), until a judge folds them into a container's stock.

### Inner state (`manor.core.inner`)

A person's inner state is how they are inside, which only they know: their spirits, how their
body is, what's on their mind, and anything else about them that doesn't show (a headache, an
old knee playing up). It's short keyed phrases under `[:agents id :inner]`, like aspects, with
the round each entry was set under `[:agents id :inner-at]`. Judges change it; the person only
reads it. Opt in with a scenario `:inner` entry:

```clojure
:inner {:keys {:mood "their spirits and emotions now"           ; fixed keys, each with a gloss
               :body "how their body is, as only they know it"
               :mind "what they're preoccupied with, anticipating or dreading"}
        :open 2}                                                ; open keys besides them (default 2)
```

- **Keys and values:** keys are formed as aspects' (`items/aspect-key?`), values 1–200
  characters (100 advised). The fixed keys only mean that judges are always shown every one,
  an empty one as `""`, and that they don't count against `:open`. Nothing is filled in:
  an empty entry is simply absent, and emptying any key removes it (with its `:inner-at`); an
  agent with no entries has no `:inner`. There are no meters or levels and **no automatic
  fading**: an entry stays until a judge changes it, and when it was set is only shown to the
  judges. Code checks only structure, never the wording.
- **Where it comes from:** a world-file agent or an `:init` agent spec may give `:inner` (a
  character who starts the run unsettled). `worldfile/problems` checks keys and values; the
  engine also checks the open keys against the scenario's `:inner`, and refuses `:inner` in a
  scenario without one. Starting entries count as set in the round the agent was spawned.
  Anything left out starts empty, and so do people made during a run. The exported `map.edn`
  writes the live `:inner` back to the file's agents.
- **Who sees it:** the person, under `:you :inner` in their view (only entries with a value),
  the operator (each person's panel page, `/agent/<id>`) and the judges.
  Never `people-here`, `look`, or any other agent's request. Privacy comes from where it's put,
  not from checking text.
- **What changes it:** the work judge and the nightly steward (below,
  and The nightly steward, which updates sleepers' inner state for the night that passes). Conversations do not update `:inner` (the `conversation-judge` was retired in favour of Jev-scored relations; see Relations below). The work judge sees
  everyone present's inner state and may change the judged people's (the worker, and the
  people named in `on` who are still there), never a bystander's. Its answer's `inner: [{person, key, value}]` list is checked in
  `item-judge/judgement` (given the scenario's `:inner`): the person is judged ("you may change
  the inner state only of these people: dawson, lady-ashby; not mrs-pell"), the key is
  well formed (normalised like argument names), the value fits, and nobody ends up with more
  open keys than `:open` ("Mrs Pell (mrs-pell) would have 3 keys besides mood, body (...); at
  most 2: change one they have instead, or clear one with the value \"\""). `""` clears a key;
  the last of a key counts; unchanged ones are left out. A bad answer is sent back once, as for
  the rest of the judge's answer. The judge is told, in this sense: change inner state only
  where the activity would and leave the rest; a judged person's outlook is what they believe
  about the world, and how they took what happened is judged as someone who holds those
  beliefs, not as a neutral or kindly observer would; the summary is read by everyone present, so it says only what they could see or
  hear, never anyone's inner state.
- **The event:** the changes go in operator-only `:person/inner-changed` events, one per changed
  person, emitted right after the job's `:item/work-done` (which holds no inner state) or the place's `:items/stewarded` (which holds none either):
  `{:person id :source {:job id} :changes [{:key k :from v :to v'}]}`, or `:source {:act id}` or `{:steward "1904-10-16"}` (`:to` nil when cleared). Its reducer sets `:inner` and `:inner-at` (the event's round). The person gets no
  line in their event window; the transcript reads `Lady Ashby, inside (job job-12): mood
  "pleased with Dawson's work"; body cleared.`
- **Mock runs:** `item-judge/mock-judge` leaves inner state alone. A scenario's `:mock-judge`
  may return `:inner` in its args (the dressing fixture's does). The default mock steward changes no inner state either (see
  The nightly steward).
- **What to tell agents,** in the brief or rules, in this sense (Claudeworth's `rules` has
  it): *Under `you`, `inner` says how you are inside now: your spirits, how your body is, what's
  on your mind. Nobody else can see it unless you show or say so. It changes with what you do,
  what's said to you and how you sleep. Let it colour what you do and say, as anyone's would.*
  Don't invite them to manage or improve it.

### Relations (`manor.core.relations`, `manor.judging.relations`)

A person's relations track directional numeric scores along fixed axes toward each other person,
updated by the run's decision model (`:decision-model`, `~typesafe/jev-latest`) and rendered to the
holder as belief-framed notes (`docs/archived/relations-jev-design.md`). Opt in with a scenario `:relations`
entry (independent of `:inner`; `true` or `{}` uses the setting pack's axes and tuning, or a map
overrides `:axes`, `:axis-order` and `:tuning`):

```clojure
:relations {}     ; or {:tuning {:deadzone 0.5 ...} :axes {...}}
```

- **Axes and setting packs:** `resources/relations.edn` defines the three default bipolar axes
  (`:warmth`, `:trust`, `:respect`, range `-10.0..+10.0`, default `0.0`) with five bands
  (`:very-low`, `:low`, `:neutral`, `:high`, `:very-high`), hysteresis entry/exit thresholds,
  directional asymmetry (`:trust` harder to gain `0.7` and easier to lose `1.3`), and `:tuning`
  (`:deadzone 0.45`, `:step-scale 1.6`, `:temperament {}`). A setting pack may add an optional
  `relations.edn` merged over the base (e.g. `resources/settings/qing-palace/relations.edn` adds
  unipolar `:fear`, range `0.0..10.0`, bands `:neutral`/`:low`/`:high`/`:very-high`).
- **Shape:** `[:agents id :relations]` is `{other-id {:scores {axis float} :bands {axis band-kw}}}`.
  An entry starts when a score first changes or is given at start. Pure score math (`step-score`,
  `resolve-band`, `apply-pair-scores`) applies deadzone, scale, directional asymmetry, temperament
  multipliers, clamping and hysteresis. There is no automatic overnight decay.
- **Where it comes from:** a world-file agent or `:init` spec may give starting `:relations` as
  `{other-id {axis score}}` (e.g. `{"gao-changlu" {:warmth -5 :fear 7}}`). `worldfile/problems`
  checks the shape; the engine checks targets, axis names and bounds against `(relations/config world (:relations scenario))`
  once the cast is spawned, and emits round-0 `:person/relations-changed` events with `:source {:start true}`.
  The ruleset drops starting entries for people excluded via `:leave-out`. The exported `map.edn`
  writes live scores (`{other-id {axis score}}`) back to the cast.
- **Who sees it:** the holder, as belief notes under `### Your view of others` in `## Your records`
  (`relations/prompt-section`, rendered through `resources/prompts/relations/<axis>/<band>.md` with
  `{{name}}` and `{{id}}`). Neutral axes emit nothing, and neutral/dead/away/unknown people are
  omitted. Non-neutral people appear in order: people currently in `people-here` first, then
  everyone else sorted by max `|score|` descending. Because it lives under `## Your records` (after
  `# Now:`), `:feelings-toward` is not in `agent-view` and never enters `:plain`'s `interpreter-view`.
  The operator sees the
  sticky-header `/relations` matrix, `/agent/<id>` and the scene inspector.
- **What updates it:** `judges/update-relations!` calls `models/decide!` as `"decision/relations"`
  with one batched Jev request covering all directed pairs `(perceiver, target)` (living perceivers
  only) across every configured axis, using structured `{:perceiver :target :question}` prompts from
  `resources/prompts/decisions/relations/<axis>.md`. Two triggers fire it:
  1. **After `converse`** (`engine/talk.clj`): all conversation members (capped at 4 = 12 pairs),
     with lines in order and `:heard_by` when only some members heard a line (adding
     `decisions/relations/heard-only.md`). Skipped on `:cost-limit`/`:error`.
  2. **After multi-person `scene-judge` work or immediate acts** (`engine/work.clj`,
     `engine/resolve.clj`): when a judged job or `act-on` has at least two judged people and a
     non-empty summary; the decision call runs outside the world lock.
  The nightly steward never touches relations, and bystanders/witnesses are not updated.
- **The event:** operator-only `:person/relations-changed {:person id :source src :updates {other-id
  {:scores {axis float} :bands {axis kw} :deltas {axis float}}}}`, one per changed perceiver
  (`src` is `{:conversation id}`, `{:job id}`, `{:act id}` or `{:start true}`). A failed decision
  call leaves scores unchanged and emits a `:system` `:relations/failed` event. The reducer merges
  `:scores` and `:bands` purely so replay needs no config.
- **Mock runs:** `engine/make-run` defaults `"decision/relations"` mock answers to neutral `2.0`
  (`relations-judge/mock-answers`, emitting zero events) and merges any `:mock-decide` overrides on
  top.
- **What to tell agents,** in `rules/sections/people.md` (and `plain/rules/sections/people.md`):
  *Under `Your records`, `Your view of others` says how you see the people you have strong feelings
  about: trust, warmth, respect and the like. They are your own view of them, not theirs of you,
  and nobody else knows them unless you show it.*

### Physical status (`manor.core.physical`)

People's bodies can be hindered, and people can die (docs/archived/physical-status-design.md). Every
scenario has it; nothing is set unless a world file, the operator or a judge sets it.

```clojure
;; on an agent
:physical {:movement      {:level :disabled :cause "bound hand and foot" :since 31}
           :speech        {:level :impeded  :cause "gagged with a napkin" :since 31}
           :consciousness {:level :disabled :cause "struck on the head" :since 31 :until 35}}
:impediments {:hand "a cut finger, bound in a rag"}
:status :dead :died {:round 40 :cause "..."}
```

- **Faculties and levels** (`physical/faculties`): movement, grasp and speech may be `:impeded`
  or `:disabled`; sight, hearing and consciousness only `:disabled` (unconscious). No entry is
  normal. `:cause` is a short phrase shown beside the level, never read by code; `:since` is the
  round it was set; `:until` (consciousness only) the round they come to. While unconscious,
  movement, grasp and speech count as disabled (`physical/level`, `physical/can?`) without
  their entries changing.
- **Impediments** are a subcategory of a person's aspects: keyed phrases, keys and values as
  aspects', at most 3 (`items/Impediments`), separate from the 4 aspects.
- **Death** is `:status :dead` (`manor.world/dead?`). The dead aren't active, so they drop out of
  turns, `present`, conversations, whispers, hibernation and the steward; they stay at their
  `:location`, keep what they hold, and others see them.
- **What code enforces now:** movement disabled: no `walk`, `travel` or `move`, and hibernation
  leaves them alone (routines don't move them); impeded: at most 3 walks a turn, no `travel`, no
  `move` along a route with travel above 0 (`physical/movement-reason`). Grasp disabled: no
  `take`, `give`, `put-in` or `open`; `put-down` is allowed and nothing is dropped. `take` also
  takes what's held by someone here who is dead, unconscious or grasp-disabled
  (`physical/helpless?`), even out of something they carry; the `:item/taken` then has
  `:from-person`. Unconscious: no turns, `rouse` and conversations refuse them, any occupation
  ends, and at the start of the `:until` round the engine emits `:person/came-to`, beside
  releases (they then get a turn before any routine). Death ends any occupation too. Either way
  a job in progress ends early and is judged on the time worked, as when a worker stops.
  The reasons repeat the status: "your grasp is disabled (wrists tied), so you can't open things".
- **Speech:** impeded, `say`, `whisper`, `call` and conversation lines still take text, but
  `physical/spoken` gives the words (marked `:muffled`, narrated "(only muffled noises come
  out)") only to the speaker (the operator sees every event), and the rest of the audience a
  `:person/muffled {:sound :at? :to? :conversation?}` instead (`:sound` `:speech`, `:whisper` or
  `:call`: "Crane makes muffled noises, as if trying to speak"). A muffled whisper's noise reaches
  only its target, and a muffled `call` is heard only in the room. In a conversation the
  relations evaluator sees the muffled line, not the words. Use `spoken` for any new speech
  action. Disabled: `say`, `whisper`, `call` and `converse` aren't offered (`:available?`) and
  refuse ("your speech is disabled (gagged), so you can't speak"); they can still be drawn into
  a conversation, but their speaking turns offer only `stay-silent` and `leave`, and the
  prompt says they can't speak.
- **Hearing** disabled: the perception hook keeps speech and muffled noises from them; they
  can't start a conversation, be drawn into one or be whispered to ("Hale can't hear you
  (deafened)", `physical/hearing-reason`); a named `call` doesn't interrupt them. They can
  still speak.
- **Sight** disabled: seen events pass them by unless they're the actor or it was done to them.
  Their view (and the `walk` reply) keeps only the place's id and name, what they carry, the
  exits and `last-seen`, with `:cant-see` in place of the people and things here
  (`physical/view-by-sight`, applied by `prompt/agent-view`), and they don't record anyone in
  `last-seen` as they part. `look` and `open` refuse; reasons don't list the items or people
  here. `find` is allowed and its judge gets `:sight "can't see (...): searching by touch, only
  within reach"`; `take` works for an id they name.
- **Who sees it:** everyone present who can see, beside aspects in `people-here` and `look`:
  `physical: {"movement": "disabled: bound hand and foot", "consciousness": "unconscious: struck
  on the head"}`, `impediments: {...}`, and `dead: true` for the dead (with their name,
  appearance, aspects and what they carry). The person sees their own under `:you :physical`
  and `:you :impediments`.
- **Events:** `:person/physical-changed {:person :changes [{:faculty :level :cause? :until?}]}`
  (`:level :normal` clears; knocking out ends the occupation), `:person/impediments-changed
  {:person :changes [{:key :from :to}]}` (`:to` nil removes), `:person/died {:person :cause?}`
  and `:person/came-to {:person}`, each with the person as `:actor`, seen by everyone at their
  place who can see. Build them with `manor.core.physical.changes`: `change-events` (world,
  id, `{:physical [{:faculty :level :cause :minutes}] :impediments [{:key :value}] :died cause}`,
  by) also interrupts the person if they're busy (asleep, working, hibernating), so they get a
  turn to decide whether to stop, except when the change knocks them out or kills them;
  `interrupts` does only that, for changes made by other events; `problem` checks a change.
  `:minutes` (consciousness) become `:until` through the clock (at least one round).
- **World files and `:init` agents** may start someone with `:physical` (`{:movement {:level
  :disabled :cause "..."}}`, and for consciousness optionally `:minutes` until they come to),
  `:impediments`, or `:status :dead` with an optional `:died {:cause "..."}`.
  `worldfile/problems` (and the engine, for `:init` agents) checks their shape. The exported
  `map.edn` writes the live levels and causes, impediments and deaths back.
- **The operator** sets and clears them with `manor.engine/afflict!` (and `afflict!` at the
  REPL): `{:faculty :movement :level :disabled :cause "..."}`, `{:faculty :consciousness :level
  :disabled :minutes 60}`, `{:impediment :hand :value "a cut finger"}` (`""` or no value removes),
  `{:died "a fall"}`, with an optional `:by` for whoever interrupts them (default: themselves).
- **Judges:** work and immediate `act-on` may set or clear faculties and impediments, or kill
  judged people. The steward may clear or ease living people's existing problems overnight,
  never set or worsen them. `physical/judge-view` gives each faculty's `level`, optional
  `cause`, and `set_at` from `:since`, as a short time; agent views
  keep the phrases above. `:mock-judge` and `:mock-steward` may return the same physical fields
  as their real counterparts. Neither default mock changes bodies.
- **What to tell agents:** `physical/rules`, plus guidance on `act-on` in scenarios offering it
  (as in Claudeworth's rules).

### World files (`manor.core.worldfile`)

A scenario can keep its starting world in an EDN file instead of code: locations, routes, the
clock, starting agents, and any sections of its own. Put it under `resources/worlds/` and load it
in `:init`:

```clojure
:init (fn [opts]
        (assoc (manor.core.worldfile/load-world (or (:world-file opts) "worlds/my-world.edn"))
               :state {...}))
```

```clojure
{:meta {:name "Hamlet" :start "1904-10-15T21:00" :minutes-per-round 30}   ; :start is optional
 :locations [{:id "hall" :name "Hall" :desc "A small hall."
              :detail "Coats on pegs and a worn rug."  ; optional, shown only by look (see Items)
              :aspects {:cleanliness "muddy"}         ; optional (see Locations)
              :connects-to ["bedroom" "porch"]      ; next door (:travel 0); either side is enough
              :lodging true                         ; optional, ruleset worlds: anyone may sleep here (see Positions, posts and situations)
              :domain :house :kind :hall}           ; other keys are kept on the location
             ...]
 :routes [["porch" "green" 1]]                     ; journeys, as in :space
 :agents [{:name "Ada" :role :resident :location "hall"
           :aspects {:hands "inky"}                 ; optional (see People's aspects)
           :inner {:mind "the unanswered letter"}   ; optional (see Inner state)
           :goals ["Get the lease signed by Lady Day."]   ; optional: starting goals (see set-goals)
           :relations {"cal" [{:feeling "wary" :because "Cal read your letters"}]}  ; optional (see Relations)
           :away? true                            ; optional: away from the start (below)
           :model {:reasoning {:effort "low"}}     ; optional: their own model or call settings (below)
           :interface :plain                      ; optional: :tools or :plain, over the run's (below)
           :physical {:grasp {:level :impeded :cause "a sprained wrist"}}}  ; optional (see Physical status),
          {:name "Cal" :role :resident :status :dead :died {:cause "a fall"}}] ; as are :impediments, :status :dead
 :items [{:id "pipe" :name "Pipe" :custodian "Ben" :owner "Ben"   ; optional, see Items
          :aspects {:state "still warm"} :desc "A briar pipe."}]
 :between [{:id "hall-door" :places ["hall" "porch"]   ; optional: what lies between two places
            :name "Front door" :desc "A stout front door."}]   ; (see Locations)
 :visits [{:who "ada" :date "1904-10-20" :time "14:00" :stay "a week"}]   ; optional (below)
 :knowledge {"Ada" [[:location "cellar"] [:item "pipe"]]}  ; optional: who knows hidden things (below)
 ;; :meta may also hold :weather {:source :lat :lon :utc-offset} (see Weather)
 :shop {...}}                                       ; your own sections, from :world-file
```

- `load-world` takes a file path or a classpath resource name. It checks the file and throws a
  list of readable problems (unknown locations, duplicate ids, bad routes, bad clock, bad items,
  bad agent aspects, inner state or goals). The file must hold exactly one form, the world map: a
  second form after it is refused rather than ignored, because `edn/read-string` would otherwise
  silently drop whole sections (a missing `]` once left `:items` and `:agents` out of a file
  that appeared to load).
  It returns `{:space :clock :agents :items :calendar :visits :knowledge :world-file}` (each of
  the middle ones only if the file has it; `:knowledge` by agent id). Read your own sections from `:world-file`.
- **A world may be a directory of sub-files** instead of one file: name the directory where a
  file would go (`:world-file "worlds/my-world/"`, a path or a classpath resource directory).
  Each of its `*.edn` files holds one map (one form, as above; other files are ignored), and
  they are joined in memory, in file-name order, into one world map before the checks: a section
  that is a list in each file is concatenated (locations from two files, in that order), a
  section that is a map in each is merged. The same key written in two files' maps (`:meta
  :name` twice), or any other section written in two files, is a problem that names the files.
  The run's `world-start.edn` and the exported `map.edn` are single joined files. `roll-cast!`
  edits each agent in the sub-file that holds them and leaves the others alone. A directory
  must be read from the filesystem: the project runs from its source tree, and a directory
  inside a jar is refused with that message.
- An agent with `:away? true` (a boolean, checked) is in the run but **away from the start**: the
  engine spawns them like everyone else at initialization (post, bedroom, situation, held items
  and all), then emits `:people/departed` at once, all of it `:visible-to :system`, so nobody sees
  them come or go. They have no place and no turns until something brings them back with
  `:people/returned` (a visit, see Visits). Unlike `:leave-out`, which keeps a character out of
  the run altogether, an away character is known and can be invited home (the medium
  household's son, at school).
- An agent's optional `:model` puts **their own model calls** (their turns and their lines in
  conversations) on another model or other settings. It's a model id (`"openai/gpt-5-mini"`) or a
  map of the run's settings it replaces, each one whole: `:id` (the model; without it, the run's
  `:model`, so `--model` still changes them), `:reasoning`, `:tool-choice`, `:max-tokens` and
  `:cache-control`, sent as OpenRouter's top-level `cache_control` for providers that cache only
  when asked (Anthropic; DeepSeek and most others cache by themselves and don't need it; an
  `anthropic-direct/` id goes straight to Anthropic, which always caches, and this replaces its
  default `{:type "ephemeral"}`), and
  `:provider`, OpenRouter's provider routing object (the run's `:provider` otherwise). The
  shape is checked (`worldfile/ModelSpec`, a closed map); the id and the combination aren't
  (DeepSeek's endpoint rejects `"required"` with reasoning on). Judges, the steward and
  adjudicators keep the run's settings. Each call's settings are in the llm log (`:settings`).
- An agent's optional `:interface` (`:tools` or `:plain`, checked) overrides the run's
  `:interface` for them: on `:plain` they act by saying in plain text what they do, and the
  interpreter makes the tool calls (`manor.engine.plain`, docs/plain-interface-design.md). It's
  kept on the agent, so `update-agent!` can change it mid-run. A human-controlled agent stays
  on `:tools` whatever it says.
- `:visits` (optional) are **authored visits**, made when a fresh run starts (see Visits): each
  names its guest in `:who` and its `:known-to` by **character id**, as calendar audiences do.
- **Hidden things** (`manor.knowledge`, docs/archived/hidden-knowledge-design.md). `:hidden? true` on a
  location or an item (a boolean, checked) marks it as known only to some people. At the start
  of a run the engine emits a `:knowledge/hidden` event for each, once the places, the cast
  and the items exist; the key isn't kept on the place or item in the world, whose `:hidden`
  (subject → revision) is the source of truth. `:knowledge` (optional) maps a person's **name**
  to the subjects they know at the start, each `[:location id]` or `[:item id]`; each becomes a
  `:knowledge/learned` event after the hidden ones (someone left out with `:leave-out` is
  skipped, as is a hidden item they held). The checks refuse a name that isn't an agent of the
  file, a subject that isn't `[kind id]` of a known kind, names nothing in the file, or isn't
  marked `:hidden?`. Nobody needs an entry for a place they start in or a thing they hold:
  after every event the engine teaches whoever is now in a hidden place, or directly holds a
  hidden thing, with a `:knowledge/learned` event of its own (in `emit!`, logged and replayed
  like any other). `map.edn` writes `:hidden?` back on what is hidden now and `:knowledge` as
  the file's people know it now. Being in a hidden place teaches the place only, not the
  hidden things lying in it.

  **What agents are shown.** Every agent prompt (the turn request, speaking turns, answers
  to an asking, the plain interface's interpreter) is built from the world as that person
  knows it (`knowledge/world-for`): a hidden place or thing they don't know of isn't in it,
  nor are routes to an unknown place or what lies in it. A hidden thing they do know of is
  shown with `hidden: true` (the place they are in, an exit, the place list, a thing here, a
  thing they carry), and their rules gain one sentence saying what the mark means
  (`rules/sections/things-hidden.md`; whoever knows of nothing hidden doesn't get it). In
  narrated lines a place or thing the reader doesn't know of is named with a neutral phrase
  (`knowledge/unknown-place.md`, `knowledge/unknown-thing.md`). The scene judge and the made
  review see the worker's projection and the place reviewer a world with nothing hidden (below);
  other judges, the panel, the transcript and `map.edn` see the world as it is.

  **What agents can do.** An action is checked first on the world as its actor knows it and
  then on the world as it is (`a/check`), so a hidden place or thing they don't know of is
  refused as one that doesn't exist; its reply is made from what they know (`a/reply`). A walk or a travel finds its way on the mover's map: a route
  never goes through a place they don't know, so a known place reachable only through an
  unknown one is listed and can't be walked to (accepted by design). Whoever goes along
  (followers, people taken) goes where their leader goes and learns a hidden place by
  arriving in it. `find-person` finds only people in places the seeker knows. The decision
  model that judges whether a walker is stopped reads the world as it is. `find` comes on
  a hidden thing in the room for certain only for someone who knows of it; for anyone else
  the finder rates it, one seeded roll is recorded (`:item/search-rolled`), a hit teaches
  the searcher (`:knowledge/learned`), and a miss is the ordinary "not found".

  **Learning from talk** (`manor.judging.knowledge`, docs/archived/knowledge-jev-design.md, Phase 1).
  Words heard (any event perceived by hearing that carries its words as `:text`, not
  muffled: something said, whispered or called, including the words said with `ask-along`,
  its answers, and the answers to someone stopped on a walk) can teach a hidden place or
  thing. Who heard them is the event's recorded `:visible-to` (the perception filter has
  already left out whoever couldn't hear), less anyone asleep or hibernating. The run's
  decision model (`decision/knowledge`, `decisions/knowledge/disclosed.md`, a 3-level score)
  is asked only when a hidden subject is known to someone who spoke and unknown to someone
  who heard them: two people who don't know, two who both know, or a world with nothing
  hidden ask nothing. Listeners who heard the same lines are asked about together, one
  question a subject; at a score of 1.4 or more each of them learns it
  (`:knowledge/learned`, re-checked on the live world after the call, so nobody learns twice
  and a thing hidden again since isn't learned). A conversation's lines are judged once, at
  its end, all together (`judges/check-conversation-knowledge!`, beside the relations
  update), and not one by one; other words after the action or asking that made
  them (`judges/check-events-knowledge!`, run by `judges/flush-observers!` on every event
  once), outside the world's lock. Nothing is asked once
  the run's cost limit is reached or when a conversation was cut short; a failed call
  records `:knowledge/failed` (`:system`) and teaches nothing. The mock decider answers 0
  to every question (`knowledge-judge/mock-answers`), so mock runs learn nothing from talk
  unless a scenario's `:mock-decide` says otherwise. The rules sentence for knowers
  (`rules/sections/things-hidden.md`) says that telling someone plainly what and where a
  hidden thing is gives it away.

  **Learning from reading** (`manor.judging.knowledge/read-request`, Phase 2a). A `read`
  (`:item/read`, free or through the reader judge) is judged on exactly what the reader was
  shown: the thing's kept summary, then the words written on it, each a line spoken by the
  writing (`decisions/knowledge/written-on.md`), with the same `disclosed` question and
  threshold, about every hidden subject the reader doesn't know. A reader asleep or out of
  play, a reader who knows every hidden thing, or a world with nothing hidden asks nothing.
  It is checked by `judges/check-events-knowledge!` after the read, outside the lock, with
  the same cost limit and failure handling as talk.

  **Learning from what is seen** (`manor.judging.knowledge/witnessed` and `noticed-request`,
  Phases 2b and 2c). Any event seen by a set of people (not words, which are judged as talk)
  that declares a hidden place or thing among its subjects (`knowledge/subjects`, see Events and
  reducers; `knowledge/subjects-involved` keeps the hidden ones: a walk into, out of or through a
  hidden place, a hidden thing taken, put down or given, a change done to it) is put to the decision model (`decisions/knowledge/noticed.md`, a 3-level score, learned
  at 1.4 or more), one question for each hidden subject it names and each bystander who saw it
  and doesn't know that subject: an onlooker (`audience/onlookers`: not its actor, awake and in
  play), able to see. It is built on
  the world after the event, so whoever learned from state by then (the mover's party, a
  thing's receiver) isn't asked. Bystanders standing in two places (a walk is seen at both
  ends) get a request for each place. Each bystander is described with what they are doing
  (their activity, or `decisions/knowledge/idle.md`). It is checked by
  `judges/check-events-knowledge!` through `judges/flush-observers!`, which gives it every
  event once, from a cursor on the run: after an action or an asking, each job as it
  ends, a turn, once a round over everything else the round emitted before turns (journeys
  arriving, routines, the tidy judge, the steward, approved bridges, systems, place reviews),
  at the round's end, and after each operator command, always outside the lock, with the same cost limit and failure handling as talk.
  The default mock answers 0, so mock runs learn nothing by sight.

  **What a judged job or act sees, and uncovering** (Phase 3). The scene judge is given the
  world as the worker knows it, built once by `item-work/judge-view` (the scene, what lies
  between, custody, what the worker and judged people carry, the weather, recent lines, the
  briefs and order books; and the `moved` check), so it can't see, change or move a hidden
  thing the worker doesn't know of. Its verdict is still checked and applied on the world as
  it is; an id the worker can't see is refused as one that doesn't exist. The made review's
  candidates and `inspect` are read from the same projection, so a hidden thing the worker
  doesn't know of is never offered as "the same object". The place reviewer sees no hidden
  thing at all, whoever did the work (`place-review/public-world`): a place's description is
  read by everyone, so it never reveals a hidden room or thing; a work done on a hidden thing
  is left out of what happened, and a hidden place is still reviewed, without the hidden things
  in it. Before it is asked, whether the worker came on such a thing in the
  course of the work is put to the decision model (`decisions/knowledge/uncovered.md`, five
  levels from impossible to certain), one question for each hidden place or thing local to
  the job's place that the worker doesn't know, unless the worker is dead, unconscious or
  asleep. Each level but "impossible" is rolled at its odds (0, 25, 50, 75, 100), seeded by the
  job and the subject, and recorded (`:knowledge/uncovered-rolled`, operator only); a hit teaches
  the worker (`:knowledge/learned`), and the judge then sees the thing and is told it was just
  come on (`judges/scene-uncovered.md`). This is asked for a job when it ends
  (`spend-time`, `work-on`, a works job) and for an immediate act (`act-on`, `take-hold`, a
  judged `put-down`), with the same cost limit and failure handling as talk; its events come
  before the job's or act's own. The default mock answers "impossible", so mock runs uncover
  nothing. A knower acting with a hidden thing in front of someone (`act-on` `with` it) is a
  sight like any other and is checked as one.

  `test/fixtures/hidden.edn` (scenario `manor.scenarios.hidden`) is the fixture.
- `:items` (optional) lists items as in Items, with `:custodian`, an agent `:owner`
  and a `:waiting` marker's `:for` and `:keeper` given by agent **name**, as `:agents` does; loading turns those into ids (other owners, such as
  `"household"`, are kept). Each item is checked: its fields and lengths, a unique id, exactly one
  of `:place` (a location of the file) and `:custodian` (an agent of the file). A scenario that leaves
  out one of the file's agents should leave out the items that agent holds (Claudeworth's
  `:leave-out` does). A location's `:aspects` are checked the same way
  ("location \"hall\": {:aspects {:hearth [\"should be at least 1 character\"]}}").
- `:domain` groups locations into regions on the operator scene at `/` (house, village, ...).
  The existing control panel and its `?as=` feed filter remain at `/panel`; `/agent/<id>` still
  uses the unchanged agent-view projection. The scene is omniscient, presentation-only, and works
  without space. It derives generic frozen placement from existing location/route history, and
  shows current directed routes without relocating rooms. No scenario fields or events are needed.
  Linked person/place/item inspectors are also omniscient: they include current private inner state,
  closed-container contents and recorded model reasoning, never additional model calls. Recently
  reads the existing llm log and event evidence on live or loaded runs, distinguishing requested tools
  from eventual outcomes. These surfaces are not safe agent-view endpoints. No authoring fields
  are needed; [scene-web-api.md](scene-web-api.md) documents APIs, limits and client checks.
  Optional pure `:scene` callbacks supply scenario-specific overlays and historical construction
  reservations; see the [`:scene` contract](#scene-operator-presentation-only). Do not add simulation
  fields, events or prompt content for the operator UI. Base-comparison and read-only regression
  checks are documented in [scene-web-api.md](scene-web-api.md#integration-and-simulation-boundary-checks-phase-5).
- For an offline automatic room-plan preview, use `(scene-preview! "resources/worlds/my-world.edn"
  "/tmp/my-world.svg")` in the dev REPL. It writes an SVG without a run, server or model call.
  This is presentation-only: it needs no new simulation fields or events. The pure layout contract
  and its limits are in [scene-layout-api.md](scene-layout-api.md). This file-only preview does not
  run scenario hooks or reconstruct construction history; the live scene uses existing run records.
- The file is a **template**: no run writes to it (only the REPL's `roll-cast!` does, see below).
  The engine saves a copy as
  `<run-dir>/world-start.edn`. Whenever the map changes, it writes the live map back in the same
  format to `<run-dir>/map.edn` (output only), and the live items with it (holders and owners as
  names again) whenever an item changes hands, and the file's agents with their live `:aspects`
  and `:inner` (people who came during the run aren't added). A run can start from an exported map
  (`{:world-file "runs/<id>/map.edn"}`), and `(export-map! path)` at the REPL writes one anywhere.
  Generated world files are compact, machine-readable EDN, not pretty-printed documents.
  Whitespace and map-key order are not a contract: inspect them with an EDN parser or the world
  browser. Serialization preserves the data without changing hand-authored templates or the
  comment-preserving cast editor.

A ruleset world (`manor.ruleset`) names its **meeting place** in `:meta :meeting-place`, a
location id: where people sent for, guests from elsewhere and deliveries arrive (`problems` refuses a
world without one, or with an unknown id). Its **home area** is the meeting place's `:domain`
(Claudeworth's `:house`), or `:meta :home-domain` (a keyword, which must be some location's
`:domain`) when the meeting place stands outside it. The home area's bedrooms are the household's
(`household.bedrooms` in views), and plans build onto its rooms, new rooms taking its domain
(`manor.core.space/home-domain` answers it for a world).

A ruleset world with an architect's office names the architect's price list in
`:meta :architect-prices`: a file or classpath resource such as `"architect/prices-1904.edn"`
(`resources/architect/`), `{:sizes [{:size "small" :price 200 :build-days 1} ...]}` with prices in
the setting pack's authored money unit (England: whole pounds). `:init` reads it into
`:state :architect-prices`; `price-list` answers from it, the
rules list its sizes, `draw-plans` accepts only those sizes, and each draft sends it to the
architect server. A world without an office needs none.

Ruleset worlds may omit architect services altogether (as Lodge does). If an
architect service exists, the existing check still requires at least one with opening hours;
all supplied hours are checked. With no architect service, the shared brief omits building-only
instructions, and the five architect actions aren't offered (their `:available?` check,
`building/office?`; like every tool with such a check, they come at the end of the tool list).
Only an agent whose position
has the `:architect` capability is offered `draw-plans`, and draws only for a client with them
at the open office. `draw-plans {for rooms}` draws a scheme of one or more new rooms (at most
six), listed in building order; each room's `connects-to` names house room ids or the name of an
earlier room of the scheme (nested argument keys are normalised like top-level ones). Each room is
stored as a plan of its own, priced from its size and commissioned separately; a plan joined to an
earlier room of its scheme records it under `:after`, and `commission` refuses it until that room
is built (and still only one work at a time). Before the server drafts, the plan check
(`building.plan-check`, an adjudicator on the judge model) allows or refuses the scheme; what it
allows is set by its instructions, `judges/plan-check.md`, not by code. It sees the scheme's
rooms and the house as it stands. The engine marks cross-floor doors `:between-floors`
(outside places count as ground level), including doors to earlier rooms in the scheme, so the
judge needn't work out the floors itself. Its answer has only `allowed`
and an optional refusal `reason`, not a separate reasoning field. It uses the run's normal
reasoning setting (default effort `low`). The architect gets the reason privately
(`:building/plan-refused`); if any room's draft is bad, none is stored. Each starting
character still needs a bedroom, including living-out shopkeepers; the empty maid's room must
remain unassigned if it is to show as free in the household view.

#### People and traits

An agent in a world file may carry a person's traits. They're hidden from everyone but that
person; no other agent's view or prompt contains them. The optional `:appearance` is public:
one or two third-person sentences describing what a stranger sees at a glance (age, build, face,
dress, bearing, spectacles, a squint, red hands or a limp). It is shown wherever the person
is: do not place them at a location or describe a passing action. It must not include the person's name,
trait labels, character judgements or secrets: no temperament labels, "drinks",
"honest" or "owes money". Aim for about 400 characters; up to 600 are accepted.

Other agents see it in `location.people-here`, the `walk` reply and `look`'s people. Hidden
traits and manner remain excluded as before. The person's
own prompt's "Who you are" is laid out like this (absent optional fields add nothing):

```
## Who you are
You are Daisy (id: daisy), the scullery maid. People address you as Daisy.

<persona, in the second person>

How strangers see you: <manner, in the second person>

What people see: <appearance, in the third person>

### Your circumstances (known only to you)
- a child put out to nurse

## Your situation
...

## Special Instructions
- <the note for their volatility level>
- ... one for each of the ten aspects
```

The position comes from `[:state :positions]`, and the address line only when the run shows forms
of address (see "Positions, posts and situations").

**A person is never told their temperament.** It reaches their own prompt only as notes about
the world, one bullet for each aspect they have a level for, under `## Special Instructions`
(`manor.core.people/personality-notes`; after the agent's own `:special-instructions` and
before the scenario's). Each note is the template `personality/<aspect>/<level>.md`: what the
world is like, what pays there, and how to read an unclear sign. A note names no trait and gives
no instruction ("you are", "you should"), and the low level describes a world where that
behaviour makes sense, not a flaw. The medium notes counter the model's own leanings (it is very
polite, eager and level by default), so a medium person doesn't act like a high or low one. The
character writer still reads the levels themselves. See `docs/archived/personality-aspects-design.md`.

**A judge reads a person's outlook.** The judges that write a person's inner state and relations
(the work judge, the conversation judge, the steward for sleepers) are sent the same notes, not
the levels: each judged person's entry has `outlook`, a list of the note strings in the aspects'
order (`manor.core.people/outlook`, added by `people/with-outlook`; left out for someone
with no temperament). Their instructions say what it is, what that person believes about the
world and how they read unclear signs, and to judge how the person took what happened as someone
who holds those beliefs, not as a neutral or kindly observer would. Nobody's outlook reaches
another agent's prompt.

```clojure
{:name "Hale" :sex :male :role :secretary :location "secretarys-room"
 :persona "You are twenty-six, neat to the point of fussiness ..."   ; polished: the traits made concrete
 :manner "You seem eager and tidy ..."                   ; private guidance, at most 400
  :appearance "A young man in a neat dark suit and spectacles, standing very straight." ; public, at most 600
 :temperament {:volatility :low :withdrawal :medium :compassion :high :politeness :high
               :industriousness :medium :orderliness :high :enthusiasm :low :assertiveness :low
               :openness :high :intellect :medium}   ; ten aspects, two per trait: :low, :medium or :high
 :circumstances ["Your widowed mother lives in another parish and expects your letters."]} ; one or two written facts
```

- `load-world` checks these keys (the ten aspects and their levels, `:sex` `:male` or
  `:female`, and appearance's nonempty string and 600-character limit). Loading never calls the
  people server or a model: the file holds the result.
- There is no `:sketch` input. Old descriptions are never used to regenerate a cast;
  a successful re-roll also removes a legacy `:sketch` if one is present.
- The basic traits come from the **people server** (`mcp-servers/people/`, babashka,
  stateless, no model, no key). `generate_people {position count area setting seed taken-names sex ages candidate spread coherence}`
  rolls identity and readings from `temperament.edn` (shared) and the data set
  `setting` names (`settings/<dataset>/names.edn`, default `"england-1900"`; the engine sends its
  pack's `people.edn` `:dataset`): a name sharing no word with `taken-names` (the data set's
  `:honorifics` aside), written in the data set's `:name-order`, requested sex (else either), age
  within `ages` (else 18–55), origin, home and a temperament. See "People in a setting pack" for the data sets.
  The **temperament** is a level (`low`, `medium`, `high`) for each of ten aspects, two to each
  of five traits (DeYoung, Quilty and Peterson, 2007): volatility and withdrawal (neuroticism),
  compassion and politeness (agreeableness), industriousness and orderliness
  (conscientiousness), enthusiasm and assertiveness (extraversion), openness and intellect.
  Each trait's score is rolled first from a bell curve centred on medium, then each aspect's
  around its trait's, so a trait's two aspects tend to agree. `temperament.edn` holds the
  tuning, which a request's `spread` and `coherence` replace: `:spread` (1.0) is how far people
  stray from medium, the standard deviation of every score (1.0 gives about 31% low, 38% medium,
  31% high; 0.5 about 16/68/16; 2.0 about 40/20/40; 0 makes everyone medium); `:coherence`
  (0.75) is how closely an aspect follows its trait (1 makes a trait's two aspects equal, 0
  makes them independent); `:threshold` (0.5) is the score beyond which a level is low or high.
  Readings carry the trait, the aspect, its level, a short definition (`:measures`) and the
  rolled `:score`. There are **no behavioural descriptors or circumstance templates**, and no
  phrenological faculties any more. The engine passes age/sex defaults from the position catalogue.
  The optional JSON/MCP `candidate` boolean opts into a separate `:candidate-home` string
  **instead of** `:lives`: a dwelling and nearby off-map neighbourhood from the server's data.
  The engine no longer asks for it (contacts are based where the recommendation judge says).
- The **character writer**, still called the **polish** (`manor.core.people/polish!`), returns
  `{circumstances persona manner appearance}` in one checked model call, and optionally `goals`
  (at most 3, the aims the person starts with) and `aspects` (at most 2, how they look just now,
  as `[{key value}]`). It receives only setting, position, basic identity/readings, optional
  authored notes, optional earlier `goals` and explicitly enabled arrival context (below);
  legacy descriptors, circumstances and prose are
  stripped from its record and mock context. Its instructions put each fact in one field: aims
  in goals, passing looks in aspects, lasting character in persona, fixed features in appearance.
  Circumstances are **one or two external personal facts**, inspired by the whole record
  including role, not dispositions or enduring habits (which belong in persona/manner), nor aims
  (which belong in goals).
  Ordinary lives are allowed. Off-stage relatives and past employment may be invented;
  connections to existing named characters, present jobs/authority/capabilities, money,
  property and actionable assets may not. Items must be structured belongings when explicitly
  enabled (below); otherwise they too are forbidden. Background prose grants no engine state.
- Persona/manner address the person in the second person; public appearance uses the third.
  The prompt treats basic readings as actual characteristics, not theories to discount.
  The levels themselves are not shown to the person (see above).
- Validation checks structure only: one/two nonblank circumstance strings (at most 480
  characters each), persona advised 900/accepted 1200, manner at most 400, appearance advised
  400/accepted 600, all nonblank; goals nonblank (advised 200, accepted 300 each), aspects
  well formed as a person's. One correction is allowed. No phrase/regex checks judge
  prose. Basic readings stay from the server; written circumstances are stored with them.
  `mock-polish` is a free deterministic fixture, not another production generator.
- `reputation {person knower relation seed}` (relations `by-sight`, `neighbour`, `acquaintance`,
  `worked-alongside`, `employer`, `family`) takes the completed record and selects known
  basic readings and some **already-written** circumstances according to relation. No new
  behavioural descriptions are supplied: the recommending agent interprets the readings.
  The acquaintance line still comes from the deterministic relationship service.
  Generation/reputation selection are seeded; model prose need not repeat for the same seed.
- `(roll-cast! "worlds/claudeworth.edn")` at the REPL (`clj -M:dev`;
  `{:llm :mock}` for free) writes the file in place, comments/layout kept. Names, sex, roles,
  situations, bedrooms, routines and other setup stay. Persona, manner, appearance,
  temperament and circumstances are replaced together on success, and so are
  `:goals` and `:aspects` (removed when the polish gives none); failed/unselected
  characters stay unchanged. Age/origin are newly generated; generated home is omitted because
  housing is authored. Old persona, manner, appearance, traits and circumstances never feed
  back; the agent's `:situation` does, as the polish's notes, so the person written fits what
  the scenario says about them (the polish's instructions say to keep the authored identity
  and directions and take character from the new traits). Their `:goals` go too, as earlier
  goals: the polish keeps those that follow from the notes or fit the new person, so check the
  diff for an authored aim it dropped. Successful rolls remove legacy
  sketches and `:faculties`. Since the age comes from the position's `:ages`, set that range where the
  character's age matters; narrowing it also narrows who may be hired into the position. A fresh seed is returned and saved in
  `roll-cast.edn`; an explicit `:seed` reproduces basic readings, not necessarily model prose.
  The default model/settings are the runs' (`manor.engine/defaults`: `default-opts` with `config/run.edn` over them; manor key).
  `{:only ["Hobbs"]}` selects characters. `{:keep-traits? true}` keeps each agent's
  world-file `:temperament` instead of the rolled one, so traits set by
  hand get prose written to fit; `{:spread 1.5 :coherence 0.5}` replace the server's tuning for the roll; pass the earlier roll's `:seed` to keep age and origin too.
  The REPL helper defaults to `:max-cost 0.20`,
  checked before each model call across the cast, including corrections. An in-flight call
  may cross the threshold, as in engine runs. Logs and all calls live under
  `test-runs/roll-cast-<time>/`; preserve paid records under `old-test-runs/`.
- Loading, branching and replay never read world files: the starting map is recorded as events.

#### Hiring: making people, arrivals, offers and posts

Every ruleset scenario includes `manor.features.hiring`, the parts that finding and placing
people share; finding someone, sending for them, `engage` and the answers are contacts' (the
whole path is under "Sending for people" below; this section is its shared machinery). `(hiring/install scenario)` adds the initial state's agent cap
(`[:state :hiring-max-agents]`), whether people new from elsewhere bring first-arrival belongings
(`[:state :hiring-belongings?]`, true in a scenario with `:items`, even with no starting objects)
and the writing-job extension. People from elsewhere arrive at the meeting place, which the
scenario's `:init` keeps at `[:state :meeting-place]` (the ruleset reads it from the world file's
`:meta :meeting-place`). A scenario not on the ruleset must also include contacts and visits,
`people/adjudicators`, `people/bridges`, `people/offline-stubs`, `people/mcp-servers`,
`positions/starting-events` as `:on-spawn`, and project `hiring/observe` into its own observation
(the ruleset uses `:hiring`). Its positions must include `:none` and `:caller`; its meeting place
must exist. Include `contacts/rules` (`rules/sections/sending-for.md`) in character briefs.

- **Making a person.** `people/person-record` asks the people server for a record
  (`{:name :record :lives}`; `:sex` and `:ages` replace the position's), and
  `(people/write-person services p notes options)` writes the public appearance and the private
  polish (notes go to the polish; `options` may be `{:belongings-mode :first-arrival
  :arrival-context {...}}`). `people/spawn-spec` is what an agent spawned from them is made of,
  their polish `goals` and `aspects` included. Runtime appearance uses
  `people/appearance-request`: **only** age, sex, position and small sense names reach it. The
  private polish sees the approved appearance for consistency; its own appearance output is
  discarded. These calls use the run's default model and normal cost budget, with checked
  lengths/blanks and one correction, never lexical prose checks. Offline bridge fixtures and mock
  adjudicators keep `--mock --offline` free.
- **Reputations.** `:people/reputation-known` (the knower only) keeps what someone knows of a
  person, from the people server's `reputation`; `hiring/observe` shows the viewer's own.
- **First-arrival belongings** (someone new from elsewhere, recommended by contacts, in a scenario
  with items): the polish is asked for `:belongings`, with `:arrival-context {:kind :sent-for
  :line :wanted}` from the recommendation. There is no extra model call. The answer must include
  `:belongings`, even `[]`; writers not asked ignore unsolicited belongings. `writers/persona.md`
  includes the conditional `writers/belongings.md` contract and pack `writers/belongings-setting.md`
  guidance. No interview is assumed: from the line and wanted the writer decides what they'd bring,
  with no rule by trade or kind of visitor (the earlier rules that a tradesperson brings only tools
  and never trade goods were removed on 2026-11-11, as more restrictive than useful). England strongly prefers a written character for appropriate previous service,
  usually a separate letter inside an ordinary servant's box. This is prompt guidance, not a
  compulsory kit. The mock polish (`people/mock-polish`) gives a box with a marked character when
  the line says "seeking a place" (or is blank); a "Market basket", not a container, with a
  `for-sale` aspect when the line has a word starting "sell" (`people/mock-seller?`); otherwise a
  tool bag with two tools and no reference; each container has a `stock` aspect. Someone who comes
  with goods to sell has them as a `for-sale` aspect on what they brought them in (a basket, a
  cart), which makes it a supply they can sell from with `quote-goods` (see the shop); the writer is
  told so in a few general sentences, and only structure is checked.
  Each description has `:name` (1–60 characters) and `:desc` (1–400), optionally `:container`
  (`:open`/`:closed`), `:contents` (the tracked things inside), `:aspects` (a container's ordinary
  untracked contents are its `stock` aspect, "spare linen and mending things", which only a
  container may have, as everywhere), `:consumable` (boolean), and
  `:reference?` (boolean, only with a `:sent-for` arrival context, at most one true: the one paper
  speaking to this person's character or credentials, used only when it fits).
  At most four roots and six total objects; contents require a container, and child
  containers/contents are forbidden. Only structure is checked. The checked descriptions are kept
  on the contact as `:pending-belongings`, never in views, recommendations or reputation requests.
  No item exists until the person first arrives: then `arrivals/first-arrival-events` (called by
  visits' arrival) makes ordinary owner-only `:item/added` events (roots carried by them, children
  inside their parent), a flagged paper gets the contact's id as `:contact-id`, and
  `:people/belongings-brought` removes the descriptions. A cap-blocked or physically blocked
  arrival consumes nothing; returning, replay, loading and branching make nothing more.
- **Offers and posts.** `:people/offered` keeps an offer in `[:state :place-offers]`;
  `hiring/offer-terms-reason` checks its terms (not oneself, a catalogue position that is a post,
  a bedroom in the household's home area, whatever its `:kind`); `hiring/answer-reason` checks an
  answer (an offer, the offerer present, else a reply naming them and pointing to `find-person`);
  `hiring/place-taken` gives the post (role, employer, terms, conditions, situation, bedroom),
  seen by the two of them. `:none`, `:guest` and `:caller` aren't posts ("guest is not a
  post"), and `hiring/reference` doesn't list them.
- **Arrival, shared with deliveries and visits.** `arrivals/arrival scenario world at {:id | :spawn,
  :situation?, :also?, :visible-to?}` is the one arrival at the meeting place: an away agent
  returns there (`:people/returned`, seen by those there, themselves and the ids in `:also`, or by
  `:visible-to`), with their situation replaced if given; with no `:id`, a new agent is spawned
  there from `:spawn`, its events `:system`. `arrivals/room-for-arrival?` is the agent cap it waits
  on, and `arrivals/can-arrive?` refuses someone held in place or dead.
  `:people/departed {id reason towards off-map?}` makes someone `:away`, clears
  location/travel/occupation and stops turns; their notes and history survive.
- **Leaving with a return time** (visits' `take-leave`): `arrivals/return-args`,
  `arrivals/return-reason` (both or neither, later than now, within `arrivals/max-return-days` (7))
  and `arrivals/take-leave-doc`.
- **A written character** is ordinary work: `spend-time {doing hours? contact?}` may name a contact
  the writer knows of (`:known-to`); omit `contact` (or give an empty string) for other activities.
  Its job snapshots only the writer's knowledge (contact id as `:contact-id`, name, line, their
  reputation) into `:reference`, which reaches the scene judge. Everything made by that job carries
  `:contact-id` (the contact id), shown in detailed item views. Give the paper with `give`.

#### Setting packs and prompt templates

The household scenarios name a classpath directory in `:meta :setting-pack`, currently
`"settings/england-1904"`. Omitting it defaults to England. Pack-less test fixtures also use
England; old run money/state/event shapes are not supported. A pack contains:

- `setting.edn`: prompt parameters (`:era`, `:home`, `:household-name`, `:everyday-things`,
  `:measures`, `:unit-examples` and `:amount-examples` for the shop, `:invite-example`,
  `:known-as-example`, `:post-example` for `dispatch`'s `to`), `:clock` and `:courier-position` (England `:errand-boy`, overridable by a
  shop's `:courier`). `:clock {:label "EEEE d MMMM yyyy, HH:mm"}` formats the time now; optional
  `:day-label` (a time on another day, default `"EEE HH:mm"`, copied into the run's clock by the
  ruleset's `init` and used by `clock/short-label`) and `:date-label` (a date in prose, default
  `"EEEE d MMMM"`, used by `clock/when-label` for invitations and returns). The palace uses
  `"d MMMM yyyy, HH:mm"`, `"d MMM HH:mm"` and `"d MMMM"`: no weekdays.
- `money.edn`: the currency spec, available to templates as `{{money.base-name}}`,
  `{{money.authored-name}}`, etc. See below; no `:authored-money` parameter remains.
- `people.edn`: the people server's data set, honorifics, name order and standings (see "People in
  a setting pack" below).
- `positions.edn`: the default positions catalogue; `calendar.edn`: explicitly dated holidays.
- `weather.edn` (optional): how the outdoor weather is written, merged over `resources/weather.edn`
  (see Weather).
- `prompts/money.md`, `prompts/money-pricing.md` and `prompts/invitation-examples.md`: setting-specific
  prose used by the shopping rules, the shop appraiser and the invitation judge. Any other markdown file under `prompts/` may
  override the shared template with the same relative path, e.g. `prompts/decisions/find-person-means.md`.

The ruleset's `init` (`manor.ruleset.init`) loads all this through `manor.settings/for-worldfile` and records it in
`[:state :setting-pack]`. Fragment/override text is snapshotted, so editing pack files does not
change an existing run. `settings/pack` reads that snapshot (England for a pre-pack state), and
`(settings/parameter world :home)` or `(settings/parameter world :clock :label)` reads a parameter.
The loaded pack's `:positions`, `:calendar`, `:people`, `:source` and `:prompts` are not rendering
parameters. Two packs ship: `settings/england-1904` (Claudeworth, the medium household, Lodge) and
`settings/qing-palace` (the palace).

`(manor.prompts/render world "path.md" params)` looks in the pack first, then
`resources/prompts/path.md`, and fills `{{key}}` or dotted paths from the setting parameters with
explicit `params` winning (whether their keys are strings or keywords). Missing values throw;
no conditionals or loops in templates. Code picks fragments. Only shared files are cached. Instructions and rules are rendered for each request.
An action's `:doc` (and an own `:hint`) may be a fixed string or a function of the world; `(prompts/doc "docs/x.md"
params)` constructs one, `(actions/description action world)` resolves it, and `(actions/->tool
action world)` builds its model-facing tool, including kind/limit hints. Pass the world in model
requests and human-seat panel forms. Shorter renderer/tool arities use the default setting for
old callers. `clock/world-label` applies the pack's clock label. Dated tool docs use
`prompts/example-date`: the run's start date, solely as a format example. Judge briefs include architect/delivery paragraphs only with the corresponding places;
visits' post option is described only with a post office. `docs/prompts.md` lists every shared
template, what it's for and its parameters: the paths a pack can override.

#### People in a setting pack

A pack's `people.edn` says how people are named and ranked in its setting:

```clojure
;; settings/qing-palace/people.edn
{:dataset "qing-1780"                 ; the people server's data set (mcp-servers/people/settings/qing-1780/)
 :honorifics ["Lady" "Madam" "Master" "Consort" "Noble" "Eunuch" "Chief"]
 :name-order :family-first            ; or :given-first (England)
 :standings {:imperial {:household? true} :consort {:household? true}
             :eunuch {:household? true} :palace-maid {:household? true}
             :official {} :merchant {} :visitor {}}}
```

- **Standings** are the keys of `:standings`: a position's `:standing` must be one of them
  (`positions/standings`, checked by the ruleset's `problems` against the world file's pack).
  `:household? true` marks the standings whose holders start in the household
  (`positions/household-standing?`); the others keep their own homes. England's are `:family
  :upper-servant :servant :outdoor` (household) and `:tradesman :professional :villager :visitor`.
- **Forms of address** (`positions/fill`) leave the pack's `:honorifics` out of the name, then
  read it by `:name-order`: `:given-first` makes `{first-name}` the first word and `{surname}` the
  last ("Mr {surname}" for "John Hale" is "Mr Hale"); `:family-first` makes `{surname}` the first
  word and `{first-name}` the rest ("Noble Lady {surname}" for "Tan Qiaoyun" is "Noble Lady Tan").
- **The people server's data set** is `mcp-servers/people/settings/<dataset>/names.edn`: its own
  `:name-order` (the server builds "Given Family" or "Family Given"), its `:honorifics` (words
  that are never a name, so a taken "Consort Wang" blocks only "Wang"), first names by sex
  (`:male`, `:female`), `:surnames`, `:origins`, `:dwellings` and `:candidate-home-areas`. A new
  directory there is a new data set; nothing else changes. The data set keeps its own name order
  so the server needs nothing from the engine. `temperament.edn` is shared.

#### A new setting: the palace as the example

The palace (`resources/worlds/palace.edn`, `src/manor/scenarios/palace.clj`) is a skeleton built
to touch every mechanic in a setting that isn't England. A new setting takes these steps:

1. **A pack** under `resources/settings/<id>/`: `setting.edn` (the parameters above; give
   `:clock` labels without English weekdays if the setting shouldn't have them), `money.edn` (the
   palace counts cash, 1,000 to the tael, and authors whole taels), `people.edn`, `positions.edn`
   (every position the world uses, plus `:guest` and `:none`, which visits and hiring rely on,
   and the pack's `:courier-position`), `calendar.edn` (`[]` is fine), and the three fragments
   `prompts/money.md`, `prompts/money-pricing.md` and `prompts/invitation-examples.md`.
2. **A people data set** in `mcp-servers/people/settings/<dataset>/names.edn` for new people
   (contacts, couriers, guests written to order and `roll-cast!`).
3. **A world file** naming the pack (`:meta :setting-pack "settings/<id>"`), the meeting place,
   and `:meta :home-domain` when the meeting place stands outside the home area (the palace gate
   is in `:outside`; the home is `:inner-court`). Starting funds and purses are in the pack's
   authored unit. Leave out an architect's office or a post office and their mechanics don't
   appear. Write personas by hand, or `roll-cast!` once the data set exists (a real-model call).
4. **A mock day** (`resources/worlds/<name>-day.edn`) and **a scenario** of a few lines on
   `manor.ruleset` (see `palace.clj`). Add it to `bundled`, which tests its mock day; a test of its own, if any, is like
   `test/manor/palace_test.clj`.
5. **Read what it sends**: `dev/prompt_capture.clj` captures the palace's mock day and renders
   its judges' and writers' requests under `prompt-baseline/<label>/rendered/palace/`. Look
   for the old setting showing through; fix it in the shared template if the wording can be
   neutral, or in the pack (a parameter, a fragment, or an override at the template's path under
   `prompts/`) if it is the setting's own.

`palace-court` (`resources/worlds/palace-court.edn`, `src/manor/scenarios/palace_court.clj`) is the
same setting written for rivalry with content alone: two consorts' palaces sharing a store, a
stall and the one household account, twelve people with conflicting starting `:goals`, starting
`:relations` holding old grudges, secrets in `:circumstances` with the things that prove them
in closed containers, hidden things with a `:knowledge` section (a closed room behind a
wardrobe where a maid given out as sent away is hiding, a letter and a consort's pills), and dated calendar entries for the off-stage Noble Consort's and the Imperial Household
Department's occasions; nothing decides their outcomes yet (roadmap B38). Its test
(`test/manor/palace_court_test.clj`) checks only structure and values read from the world file
and the mock day, so the content can be rewritten without touching it. The skeleton stays the
example of a new setting; the court is an example of writing for conflict.

#### Money and private accounts

A pack's `money.edn` describes fixed-ratio currency. Every runtime amount is an integer in its
smallest unit, never a float. England's spec is:

```clojure
{:units [{:value 240 :prefix "£"} {:value 12 :suffix "s"} {:value 1 :suffix "d"}]
 :zero "0d" :base-name "old pence" :authored 240 :authored-name "whole pounds (£)"}
```

List units in descending order of positive integer `:value`, ending at `1`. Each unit uses
`:prefix`/`:suffix` (joined directly to its count), or `:singular`/`:plural` (joined with a space).
For example `{:value 1000 :singular "tael" :plural "taels"}` and
`{:value 1 :singular "cash" :plural "cash"}` format `3250` as `3 taels 250 cash`.
Zero uses `:zero`; negative amounts have a leading minus sign. `:base-name` names the integer
unit for pricing, and `:authored` is the integer multiplier for world-file and price-list amounts;
`:authored-name` names that authored unit in docs and validation errors.
`prompts/money.md` explains the currency to agents; `prompts/money-pricing.md` explains realistic
pricing to the appraiser and may use `{{money.base-name}}`. These are distinct fragments.

In household-derived worlds, `:meta :starting-funds` is a non-negative integer in authored units.
An agent may have a non-negative integer `:purse` in those units, e.g. `:purse 2` means £2 for
England. Omission gives no personal account, except that an architect starts at zero for fees;
explicit zero gives anyone an account. The slug `household` is reserved and cannot name a member
of the initial cast. Balances live only in `[:state :accounts {owner amount}]`, with
`"household"` as the shared owner and agent ids as private owners. The shared balance is still
shown as `household.funds`; your own account appears as `you.purse`, and nobody else's does.
The operator can see all balances. Architect fees credit the architect's ordinary account.
`buy` and `commission` select the account with optional `from` (`"household"` default or
`"own"`); there is no restriction by role on shared spending.
Purchases belong to the paying owner, whether carried, left, ordered or sent up. Shop money
leaves the buyer's account and goes to nobody (for now).

**Paying people** (`manor.core.payments`, docs/archived/payments-design.md): `pay {to amount for
from?}` is free, for every role, on turns and speaking turns (`ruleset/speaking-actions`). `to` is
any person, here, elsewhere or away, but not the dead, the retired or oneself; `amount` is
money text, more than nothing; `for` 1-200 characters; `from` as `buy` takes it, checked with
`money/spend-reason`. `:money/paid` (`{:payer :payee :account :amount :for}`, plus `:sent? true`
when the payee wasn't there) is seen by those with the payer and by the payee; its reducer moves the
amount from the account to the payee's account (opened if absent), and records a household payment
in the book. Every payment ends its narration with `payments/paid-line`: "Paid: <amount> from
<account>, …", and "Nothing more is owed …" where something paid for itself (`:shop/bought`,
`:deliveries/ordered`, `:deliveries/sent-out`, `:works/accepted`, `:building/commissioned`, whose
line leaves out the architect's private fee). The rules section is `rules/sections/paying.md`.

The implementation is `manor.money`:
`(money/spec world)`, `(money/display spec n)` and `(money/authored->units spec n)`.
Narration gets the spec from `(get names [:money])`; it does not load current pack files.
Paid events (`:shop/bought`, `:deliveries/ordered`, `:building/commissioned`) record
`:account`, and delivery orders also record `:owner`. Replay uses these, not old balance keys or
`:unit-price-pence`. World-file values and the architect's raw price list remain authored amounts;
convert once at initialization or when storing a draft, never when replaying an event.

#### Positions, posts and situations

Who someone is (their persona and traits) is kept apart from the job they hold (their position)
and from their circumstances in this world (their situation). The code is `manor.core.positions`.

**Positions** come from a catalogue shared between worlds, `resources/settings/england-1904/positions.edn`
(country-house and village positions in 1904, plus `:none`). By default the catalogue comes from
the world's setting pack. An explicit `:meta :positions` path overrides it. A world may add or
override entries in its own `:roles`, merged key by key over the chosen catalogue:

```clojure
{:meta {:positions "settings/england-1904/positions.edn" ...}
 :roles {:secretary {:workplace ["study"]}                ; adds a key to the catalogue's entry
         :ferryman {:title "Ferryman" :standing :villager :sleeps :out
                    :about "You row people across the river."}   ; a new position
```

An entry:

```clojure
:housemaid {:title "Housemaid"
            :about "You are in service to the family. Your day is housework: ..."
            :standing :servant      ; one of the pack's standings (people.edn), England's here
            :sleeps :in-house       ; or :out
            :workplace ["kitchen"]  ; optional location ids; best given in the world file
            :capabilities #{:shop-clerk}   ; optional: what code treats the holder as
            :addressed-as "{first-name}"   ; optional; or {:male "Mr {surname}" :female "Mrs {surname}"}
            :ages [15 30] :sex :female}    ; what the people server rolls for a newcomer
```

- `:about` is the duties only: no names, personality, situation or forms of address. Write it in
  the second person, as a brief. Standing directions (what a butcher sells, whom the cook consults)
  belong here, because the polish rewrites personas and would lose them.
- The scenario keeps the merged table in `[:state :positions]`. Claudeworth's `problems` checks
  every entry (`positions/entry-problems`), that every agent's role is a position with an
  `:about`, and that workplaces are locations.
- Claudeworth's `agent-brief` begins "Your position: Private secretary. You live in. You work at:
  Study (study)." and then gives the `:about`, the setting and the rules. `:standing` decides
  who starts in the household (`positions/household-standing?`, from the pack's `people.edn`). In
  England, `:visitor` is the one standing
  outside every household: the catalogue's `:guest` (someone from elsewhere, see Visits), which
  has no `:sleeps` because they live elsewhere.
- `:capabilities` are what code and tools go by (see `:needs` under `:actions`): `:shop-clerk`
  (quote goods at a shop), `:architect` (draw plans for clients, earn commission fees) and
  `:appoints` (change other people's posts and beds; see "Changing posts") and `:dispatches`
  (send off the post with `dispatch`; see "The post, a stopgap"). The butcher, shopkeeper,
  draper, publican and postmistress are separate positions with the same counter capability;
  the postmistress also dispatches.
- A world file's `:roles` entry is merged over the catalogue's, and `merge` replaces the whole
  `:capabilities` set: a world giving `:appoints` to a shop position must restate `:shop-clerk`
  (`:capabilities #{:shop-clerk :appoints}`), or the holder stops serving at the counter.

**Forms of address** are behind the run option `:addressed-as?` (default true; CLI
`--no-address` turns it off), so runs with and without them can be compared. When it's on, an
agent's own prompt says "People address you as my lord." and the view of the people present gives
each one's `:address-as`. `{first-name}` and `{surname}` are read by the pack's name order, the
pack's honorifics aside (see "People in a setting pack"). When it's off, `positions/table` drops every `:addressed-as`, so no form of
address appears anywhere; keep them out of `:about` texts and situations for the same reason (name
people as the world names them: "Pugh", not "Mr Pugh").

**Posts.** An agent's `:role` is the id of the position they hold. `[:state :posts]` says more:
`{"nellie" {:position :housemaid :household "household" :since 0 :terms nil}}`. One event,
`:people/post-changed`, sets both, so the brief and the tools follow the post; nothing checks who
holds what (two cooks, or none, are fine). `(change-post! "nellie" :cook {:terms "..."})` at the
REPL (`manor.engine/change-post!`) changes a post between rounds; `:household` defaults to their
present post's, and they see the change. Hiring's `accept-place` also changes a post and
records optional `:employer` and `:conditions`.

**Changing posts** (`manor.features.appointments`, installed by the ruleset;
`docs/archived/role-change-design.md`). A position with `:capabilities #{:appoints}` gives its holder
three tools, each `:final` and usable from anywhere, with nobody needing to be present:

- `appoint {who position terms? reason?}` moves `who` to another post at once: a
  `post-changed` with `:employer` the appointer and the household of `who`'s present post (or
  the appointer's), and their `:situation` replaced (`situations/appointed.md`). Refused for
  yourself, someone not active, a position not in the run, `:guest`,
  `:caller` or `:none`, and the post they already hold. The bedroom is unchanged.
- `dismiss {who reason?}` ends `who`'s post: position `:none`, household nil, `:employer` the
  dismisser, their bedroom cleared, and their situation replaced (`situations/dismissed.md`).
  They stay as an ordinary agent until they `take-leave`, which someone dismissed (post `:none`
  with an `:employer`) may use from anywhere their movement allows, without a return time: they
  leave the map towards their `:lives` (or their contact's `:based`), else "elsewhere", and
  become away. Someone who never held a post (`:none` with no employer) isn't caught by this.
- `assign-bedroom {who bedroom}` gives someone of the household, or a guest from elsewhere
  staying with it, any home-area room (yourself included); sharing is allowed. No judge.

`appoint` and `dismiss` go through the post check, the adjudicator `:people/post-check`
(`judges/post-check.md`, on the run's `:judge-model`): it sees only the two people's names,
posts, `:about` and households, the new post, the appointer's reason and the world's
`:meta :setting`, and answers `allowed`, with a reason when it refuses; what it allows is set by
its instructions, not by code. Its reason goes back as the rejection. Mock runs always allow it;
a scenario's `[:adjudicators :people/post-check :mock]` can supply refusals. Every change is visible to the two people
only. The operator has the `change-post {id position household? terms?}` command
(`engine/change-post!`), with `none` allowed and no judge.

Whenever some position in the run has `:appoints`, the rules gain a "Posts" section
(`rules/sections/posts.md`): posts change only by appointment, by those who direct others, so
ask one of them. An appointer's position line adds "You can appoint people to posts, dismiss
them and assign their bedrooms." The bundled appointers are the england-1904 catalogue's
`:earl`, `:countess`, `:mistress`, `:butler`, `:housekeeper`, `:head-housemaid`, `:cook`,
`:head-gardener` and `:coachman`, the qing-palace's `:consort` and `:chief-eunuch`, and
Claudeworth-medium's `:baron`, `:baroness` and `:butler-valet`.

**Bedrooms and routines** are kept by person in `[:state :bedrooms]` and `[:state :routines]`,
set by `:people/bedroom-assigned` and `:people/routine-set`. Claudeworth's `:on-spawn` sets an
agent's post, bedroom and routine from their spawn spec, so `(spawn! {:role :footman :name "James
Ward" :location "entrance-hall" :bedroom "maids-room"})` gets the footman's brief, a post in the
household and a bed. Members of the household see the home area's bedrooms (`:kind :bedroom`)
and other locations assigned to active sleepers, with who sleeps in each, under
`household.bedrooms` in their view. A hidden place is never in that list, even for someone who
knows the place: knowing a hidden room is there doesn't tell you who sleeps in it. Whoever
sleeps there still has it as their own `bedroom`. The home area is `space/home-domain` (not a hard-coded
`:house`). Hiring and guest invitations may assign any existing home-area location, so a box
room need not change its kind to become someone's bedroom. `sleep` permits any `:bedroom`-kind
location, the actor's own assigned sleeping room, or the world's **lodging**: any location with
`:lodging true` (a boolean, checked by `problems`), where anyone may sleep with or without a bed of
their own, and which nobody is assigned, so it holds any number of people. An unassigned ordinary
room is still refused, and where the world has lodging the refusal names it ("go to a bedroom first;
yours is …; anyone without a bed of their own may sleep at Crown's back chamber (crown-chamber)"),
as the rules' sleep section does (`rules/sections/sleep-lodging.md`), so visitors staying the night
know without being told. Lodging is free for now. Claudeworth's three worlds have one, the Crown's
back chamber off the public house.
Starting world-file assignments accept any home-area location too, or a `:bedroom`-kind location
elsewhere (for residents who live out, such as shopkeepers); unknown locations and ordinary
off-home locations are refused. Routines and bedtime already follow the assigned id, not its kind.
The sleepers shown are all active assigned sleepers, guests included: bedroom lists may reveal even secret visitors.
Invitation and calendar privacy is otherwise unchanged. The rules say someone who
lives in needs a bed; nothing enforces it, and sharing is the agents' call.

**Situations.** An agent's `:situation` in the world file is what is neither their job nor their
personality: the earl means to enlarge the house, and Pugh is the man to see; the cook has just
joined. Their own prompt shows it as "## Your situation", after "Who you are"; nobody else's does.
Neither the polish nor `roll-cast!` rewrites it.

### Time (`manor.clock`)

Every world has a clock: `:init` must return a `:clock`, and a run without one doesn't start.
Round 1 starts at `:start`, and each round is `:minutes-per-round` later. Rounds stay the engine's
unit (`:round` on the world and on events, `:max-rounds`, `:build-rounds`, a job's `:due`); models
and people are shown times, never round numbers. A scenario whose round is a day sets
`:minutes-per-round 1440` (`village`, `treasure`).

- Prompts show the time, not the round: the header ("# Saturday 15 October 1904, 09:30"),
  event and note lines (`[09:30]`, or `[Sun 07:00]` on another day), and the view's `:time`.
  Round start and end markers are left out of agent prompts; the operator still sees them.
- Helpers that take the world, which is what most code wants: `(clock/now world)` (a
  `LocalDateTime`), `(clock/short-time world round)` ("09:30", or "Sun 07:00" on another day),
  `(clock/world-label world round)` (in full, in the setting's format), `(clock/minutes world
  rounds)`, `(clock/rounds world minutes)`, `(clock/open-now? world [open close])`.
- The arithmetic underneath takes the clock, `(:clock world)`: `(clock/time-of c round)`,
  `(clock/round-of c time)`, `(clock/round-at c round "07:00")` (the round when someone waiting
  until 07:00 acts again), `(clock/rounds-per-day c)`, `(clock/day-of c round)`, and
  `(clock/hh-mm? s)`.
- The run option `:max-rounds` (CLI: `--max-rounds N`) pauses at that round, independently of
  the clock; use it with `:max-cost` for short real checks.
- The run option `:start` (CLI: `--start 1904-10-15T21:00`) replaces the clock's `:start` for one
  run and keeps its `:minutes-per-round`, so you can begin near what you want to test (bedtime,
  say). It's checked like the clock. Only the time
  changes: people start where the world file puts them (at 21:00 still in their 08:00 places), so
  a late start may need a mock script or world file that makes sense then.

### Weather (`manor.weather`)

A world may have **outdoor weather**, hour by hour, read from a committed year of real data at
its rough location (docs/archived/weather-design.md). It is read only: it changes no state and drives no
mechanic. A world without it has none at all.

- The world file's optional `:meta :weather {:source "weather/northants-1950.edn" :lat 52.3
  :lon -0.9 :utc-offset "+00:00"}` turns it on. The ruleset's `init` copies it into
  `[:state :weather]`; a scenario of its own puts it there itself. The world file checks only the
  structure: the source is a file or on the classpath, `:lat` and `:lon` are in range, and
  `:utc-offset` parses (`weather/problems`).
- **Sources** are under `resources/weather/`, one analog year a file, written by hand with
  `clojure -M:dev -m weather-fetch <lat> <lon> <year> <out>` (`dev/weather_fetch.clj`, Open-Meteo's
  ERA5 archive): `northants-1950.edn` (rural Midlands, a snowy December) and `beijing-1953.edn`
  (a wet autumn); the Claudeworth worlds and `lodge` read the first, `palace` and `palace-court`
  the second (at `"+08:00"`). Each row is one hour in UTC from 1 January 00:00, its columns named by
  `:fields` (temperature °C, precipitation mm, snowfall cm, snow depth m, cloud %, wind and
  gusts km/h, wind direction °, WMO weather code). Several worlds may share one.
- **The hour:** the world's time at its fixed `:utc-offset`, in UTC, read on the same month, day
  and hour of the analog year (`weather/at`); 29 February reads 28 February. Nothing is
  interpolated. **The sun** (`weather/sun`, commons-suncalc): today's sunrise and sunset in local
  time, and whether it is daylight, dawn, dusk (civil twilight) or dark; no times in polar day or
  night.
- **The words** (`weather/line`): the temperature with its band, the sky, what is falling, the
  wind in Beaufort's words with its direction and strong gusts, the light, and the snow lying.
  Bands, wording and units are data: `resources/weather.edn`, with a setting pack's optional
  `weather.edn` merged over it map by map (`settings/load-weather`, in the snapshot as
  `:weather`). A pack's `:units` say how numbers are written: `{:temperature :celsius|:fahrenheit|:none
  :depth :cm|:inch|:cun}`. England writes Fahrenheit and inches, the Qing palace the temperature
  in words only and snow lying in cun and fen, and a pack without `weather.edn` Celsius and
  centimetres.
- **Where it shows** (`weather/lines`): under `# Now:` in every agent request (turns, speaking
  turns and asked answers), before `## Your view`; and in the scene
  judge's activity after `- Time:`. Always in the user message, never the system message, so the
  prompt cache loses nothing. The templates are `weather/now.md` (agents) and
  `judges/scene-weather.md` (the scene judge), each filled with the line. When
  `[:state :weather :lately]` holds a text (the recent weather), a second line follows
  (`weather/lately.md`, `judges/scene-weather-lately.md`). A world without `:weather` shows
  nothing: its requests are what they were before weather existed. Weather is public: everyone
  gets the same line, indoors or out, and reads it as the weather outside.
- **The recent weather** (the "Lately" line): once a game day, on the run's first round and the
  first round of each new day, after the steward and before anyone acts, one checked call to the
  judge model (`:judge-model`, else `:model`; logged as agent `weather`) writes one to three
  sentences of the last days' weather from a digest of the source (`weather/digest`: each of the
  seven days before today the source has, its lowest and highest temperature, rain and snowfall,
  snow lying at noon, strongest wind and gust, and the hours of each kind of weather). Weather
  only: never what it did to roads, ponds or anything else. It is written in the pack's units,
  which the pack's `weather.edn` `:summary :units` tells it (with the units' `:called` names);
  the template is `judges/weather-summary.md`. The text is kept as `{:type :weather/summarised
  :visible-to :operator :data {:date :text}}`, its reducer puts it at `[:state :weather :lately]`, and
  replay reads it from the log without a call. A call that still fails after the usual retries
  is a `:weather/summary-failed` system event: no "Lately" line that day, and the day isn't asked
  again. Mock runs answer with a fixed placeholder (`weather/mock-summary-text`). A world without
  weather makes no call.
- **What counts as weather:** a `[:state :weather]` map with a string `:source`. A scenario of its
  own may keep something else there (the village keeps its daily weather there); that is not
  read as this weather.

### Calendar (`manor.core.calendar`)

Opt in with scenario `:calendar {}` (default `:lookahead-days 30`, a non-negative integer).
It requires a simulation clock. Return a vector of entries in `:init`'s `:calendar`, or pass
through `worldfile/load-world`'s `:calendar` from a world file:

```clojure
[{:id "holiday-1904" :date "1904-11-11"
  :description "A holiday." :visible-to :all}
 {:id "visit-1904" :at "1904-10-21T14:00"
  :description "Mr Smith is expected."
  :visible-to #{"ada"}}]
```

- IDs are unique lowercase letters/digits/underscore/hyphen identifiers, starting with a letter
  or digit. Cancelled IDs remain reserved. Exactly one of `:date` (ISO local date) or `:at`
  (ISO local datetime) is required. No recurrence, ranges, approximate dates or event payloads.
- `:description` is 1–600 characters. Only structure is
  checked, not the meaning of prose. `:visible-to` defaults to `:operator` (no character); other choices are `:all`
  or an explicit set of existing **character IDs**, not names or positions. Unlike item holders,
  calendar audiences are not converted to/from names in world files. Initial validation happens
  after cast creation, so the IDs must match those actually spawned (including collision suffixes).
- Public entries are known by later arrivals too. Restricted entries do not follow a post to its
  replacement. Conversations and notes may convey knowledge but never automatically edit calendars.
- Both turns and conversation requests put `## Your calendar` in the user message after the
  view and before the records (after the recent events, so a change to it leaves the provider's
  cached events alone). It shows only permitted
  descriptions and absolute dates, with times only for `:at`. It is a schedule of known arrangements
  and expectations, **not confirmation they happened**. Never put raw calendar/export data in a
  character `:reference` or `:observe` projection: it includes private entries and audiences.
- The visible window is today through `:lookahead-days` after today, inclusive. Sorting is by
  date, date-only before timed entries, time and ID. With no edits its bytes stay unchanged all
  day. Today's entries remain until midnight even after their appointed time.
- After the pre-turn world systems, before characters act, one `:calendar/reviewed` event marks
  every pending entry whose time has been reached or crossed as `:reviewed`. Date-only entries
  use 05:00 internally; this is not a character-facing start time. Being reviewed changes nothing
  else: nothing decides an occasion's outcome (roadmap B38).
- Fresh-run initialization uses the final `:start` override and marks today's date-only entries
  reviewed at/after 05:00. Before then they wait. Earlier dates and already-past timed starting
  entries are historical, not a backlog. No model is called. Load/branch uses saved
  lifecycle, not this startup exception.
- Operators use the commands `add-calendar-entry`, `update-calendar-entry` and
  `cancel-calendar-entry` (`engine/add-calendar-entry!` and the like, also REPL helpers), decoded
  and checked as any operator command and queued between rounds. Updates take an ID and changed authored fields; setting `:date` replaces `:at`
  and vice versa. Live creation/rescheduling rejects dates before today and past timed appointments.
  A date-only entry added today after 05:00 waits until the next pre-turn boundary.
- Description/audience edits preserve review status. Rescheduling to a future date/time makes
  an entry pending again. Cancellation hides it. The review is revision-aware: it marks only the
  revision that fell due.
- All calendar mutation/review events are operator-only, even for public entries. They never
  tell characters anything. Reducers are pure; calendar data lives under engine-owned `:calendar`
  (`:entries` by ID). Entries store `:lifecycle {:status ... :revision ...}`.
  Authors normally omit it; world-file export retains it to preserve pending/reviewed/historical/cancelled
  state when imported. Calendar changes also refresh the run's live `map.edn`.
- Map export retains exact calendar audience IDs, but existing map export does **not** include
  newly spawned cast members. If an entry names one, supply that cast record before starting
  a new run from the map; otherwise initial validation rejects the missing ID. Nothing is silently
  dropped or made public. Saved **load/branch** is the full-fidelity continuation path.
- **Managed entries.** A mechanic may own entries: `calendar/managed-command-events world op
  args owner` adds, updates or cancels them, marking them `:managed-by owner` (engine-owned:
  `command-events` refuses it as an argument). They're **never marked reviewed**, and the
  operator's update/cancel refuse them ("that entry is managed by visits", followed by
  the owner's hint). Characters see them like any entry; the operator sees the marker. World-file export
  leaves them out, as their owner's records aren't exported. Visits (below) are the owner.
- **Owners name themselves** in the scenario's `:calendar` config, under `:managed`:
  `{:visits {:id-prefix "visit-" :hint "use cancel-visit"}}` (`visits/install` adds its own, and
  `hiring/install` adds `:hiring` with the prefix `hiring-`). It's
  recorded in `:calendar/initialized`. Nobody but the owner may add an entry whose id starts with
  its `:id-prefix` ("calendar IDs starting "visit-" are kept for visits; choose another ID"), so an
  owner's ids never clash with an operator's entry; the `:hint` ends the refusal of an edit.
  The calendar itself names no owner.
- Calendar review never credits money, spawns a visitor or guarantees an outcome. Those need
  separate supported actions. No scheduling schemas are added to work/conversation judges or
  the steward. Scenarios without `:calendar` retain their existing prompts and tools.

Ruleset scenarios opt in (unless `:calendar? false`) and compose the ruleset's init
with `manor.ruleset.init/add-holidays`. It adds the loaded setting pack's explicitly dated
calendar entries (England: `resources/settings/england-1904/calendar.edn`) to the init result's
`:calendar`. A world-file
entry with a matching ID replaces the default completely (including audience and lifecycle);
other entries are retained and normal engine validation still applies. `manor.ruleset.init/init`
loads only the supplied world: a scenario with `:calendar? false`, such as Lodge, uses it alone
and has no scenario `:calendar`. The catalogue is an illustrative period list,
not an exhaustive almanac; it has no recurrence and must be extended by hand beyond 1905.

### Visits (`manor.features.visits`)

[visits-design.md](archived/visits-design.md), phases 1 to 3: guests **in the world**
(villagers, someone sent for still about) invited to the house for a date and time, who make their own
way, and guests **from elsewhere** (away agents), who arrive at the meeting place at the time and
go with `take-leave`. Which kind a guest is, is decided when the visit falls due: are they active
or away? An inviter who describes someone (`invite`'s `person`) has them settled by the
invitation judge, which matches someone in the world or writes someone new.

- **Install** with `(visits/install scenario)` after `hiring/install` (it needs the meeting
  place). It adds `invite`, one `take-leave` for anyone from elsewhere (guests and people sent for),
  the invitation judge (`:visits/invitee`
  in `:adjudicators`, with its mock), the `:visits/tick` system (after deliveries'),
  and the config in `[:state :visit-config]`. It's idempotent. The scenario needs a clock, a `:guest`
  position for people made new (the catalogue has one), and `:calendar` for the guests' and hosts'
  entries (without it, visits still run but nobody's calendar shows them). Its `:observe` should
  call `(visits/add-to-view view world id)`, and its `:hibernate` should leave out anyone
  `visits/keeps-awake?`. Every ruleset scenario installs it (Lodge too, without a calendar), and
  the ruleset's `rules` add the invitation paragraph (`visits/rules`) when the config is there;
  its sentence about the calendar is left out when there's no calendar.
- **Config:** `visits/default-config`, then `{:house <world file :meta :name>}`, then the
  scenario's `:visits`, then the run option `:visits`, merged in that order (`:lead-hours` key by
  key):

  ```clojure
  :visits {:lead-hours {:in-person 0 :messenger 1 :post 3}  ; shortest gap from sending to expected
           :from-away-hours 24  ; added to an invitation's lead time when the guest is away
           :wake-from "06:00"   ; a guest is kept in play from this time on the visit's day
           :lapse-hours 3       ; ... and is no longer expected this long after the time
           :house "Claudeworth Manor"}
  ```
- **The record** in `[:state :visits]`, by id (`"visit-1"`, …): `:guest` (an agent id), `:host`
  (nil when arranged by the operator, or authored), `:by` (`:in-person`, `:post`, `:messenger`,
  `:operator`, `:authored`, or `:sent-for` for a contact sent for, below), `:via`, `:at` (the ISO time given), `:arrive` (its round), `:deliver` (the round the
  guest is told), `:wake` (the round from which they're kept in play), `:stay`, `:reason`,
  `:bedroom`, `:known-to` (arranged visits), `:situation` (a visit by `:sent-for` of someone
  from elsewhere: theirs on arriving, in place of `returning-situation`), `:told?`, `:reminded?`, `:arrived` (the round it
  became `:here`), `:from-away?` (they arrived at the meeting place) and `:status`: `:scheduled` →
  `:here` → `:ended`, or `:lapsed` / `:cancelled`. The operator sees it in the world state.
- **`invite {by, who | person, date time stay reason? via? bedroom?}`** is once a turn. With `who`
  (an id) it's free and calls nothing; with `person` (at most 300 characters, who they are in the
  inviter's words) its `:run` asks the invitation judge (see Actions). Exactly one of the two. Its tool description and `visits/rules` tell inviters to give
  the person's name whenever they know it, with how they stand to them ("my father, Sir Henry
  Vane", not just "my father"); a description without a name is still accepted. Checks are
  structural, with reasons that say what to do: the guest exists, isn't you, dead, retired, or
  someone of the household who is at home (`positions/household-member?` and active: "they live
  here"; the son away at school can be invited home); `in-person` needs them here with you; `post`
  needs a place with the `:post-office` service (no hours check); `messenger` needs `via` here
  with you, anyone but yourself, the invitee included; `date`/`time` parse and are at least the
  channel's lead time from now, plus `:from-away-hours` when the guest is away ("by post, the
  earliest they can be here is Saturday 15 October, 23:00"); `bedroom`, if given, is a
  location in the household's home area, of any kind (the same rule as hiring).
  `who` isn't checked against whom the inviter knows. With `person`, the checks that
  need the guest (in person, the lead time from away, "they live here") wait for the judge. Its
  reply says who is expected when, or for someone described why nothing is arranged. Events: `:visits/scheduled` (operator-only, the record), the host's calendar entry at once, and
  one per channel: `:visits/invited` (in person, seen by both), `:visits/posted` ("posts a
  letter", seen by those present, no contents) or `:visits/entrusted` (the message, seen by the
  inviter and the messenger).
  In person needs speech and a conscious guest who can hear. With speech impeded, only muffled
  noise is emitted: no visit or calendar entries are made, and the reply says no invitation was
  arranged (with `person`, no judge is called). Disabled speech is refused before the judge is asked.
  Post and messenger retain their existing abstract message handling. In-person invitations are
  heard; posting and entrusting are sight-filtered for their existing audiences.
- **The invitation judge** (`manor.features.visits.judge`, task `:visits/invitee`, tool
  `invitee`) is one checked narrow call, built like the find judge. Its request
  (`invitation-request`) holds the inviter's own context (name; age when known, their `:age` or
  their position's when its `:ages` are fixed; sex; position title; persona as `nature`;
  situation; last 15 notes; and their last ten narrated lines from the `recent` service), the
  description and `reason`, and `people` (`judge/people`), each person once: `your-guests` (the
  inviter's own guests, with situation and `known-as`), `known` (everyone active, the inviter's
  household away members, the away people they've met and the contacts recommended to them:
  id, name, position title, where they live) and `others` (everyone else not retired:
  only id, name, `from` and public `known-as` (plus `dead: true` when applicable), so another inviter's guest is matched without
  anything of who invited them, when or why). It answers `{existing id}` (a listed id), `{new
  {name sex age from known-as situation}}` (`judge/new-person-fields`' limits; a listed person's
  name is refused, "answer existing") or `{impossible reason}` (≤ 300). A bad answer is sent back
  once; a second fails the call neutrally ("The enquiry failed; try again later.", an
  operator-only `:adjudication/failed`, no other events). Its instructions say to decide who is
  meant, never willingness, and to answer impossible only for physical impossibility (dead, or
  the inviter), never for unlikelihood, rank, distance, inconvenience, propriety or
  unwillingness; that's prompt guidance, and code checks only the answer's shape. `existing`
  invites that person (all of `invite`'s checks, on the world when the call's done); `new` is
  checked first (not in person, and the lead time from away), then written in the same call
  (`write-new-person`) and made an away agent (`away-guest-events`) before the visit is
  scheduled, all from the recorded result; `impossible` replies with the reason and schedules
  nothing. `judge/mock-judge` stands in under `--mock`: the inviter's own name is impossible, a
  listed person whose surname or `known-as` the description contains is them, anyone else is new.
- **Telling** is for guests in the world. In person, or when the invitee carries their own
  message, the guest knows at once. Otherwise at `:deliver` (now plus the lead time) the tick sends
  `:visits/delivered` to the guest alone, if they're about ("A letter comes from Lord Claudeworth:
  …", or by messenger "A message comes from Lord Claudeworth (sent with Hale): …", which doesn't
  say the messenger came) with their calendar entry. An away guest is told nothing.
- **Calendar entries** (`<visit-id>-host`, `<visit-id>-guest`) are written from the record and
  managed by visits, which keeps every id starting `visit-` for itself (see Calendar): the host
  side goes to the inviter only, or an arranged visit's `known-to` (default nobody); the guest
  side goes to a guest in the world from when they're told, saying where to come (the meeting
  place's id). Nobody else is told. They're never marked reviewed.
- **The tick**, before turns, takes visits in id order, each step on the world the previous left:
  tell at `:deliver`; the first time a visit keeps a guest with a routine in play, free them if
  hibernating and send a private `:visits/reminded` ("You have an engagement: Claudeworth Manor at
  10:00 (Lord Claudeworth's invitation)."); a told guest in the meeting place's walking area
  (`space/area`) from an hour before the time is `:here`; an **away guest** at the time arrives at
  the meeting place (below); a `:here` guest from the village no longer in, or heading to, that
  area has `:ended` (a guest from elsewhere only once they're no longer active); a guest who is
  about and hasn't come `:lapse-hours` after the time, or is dead or retired, has `:lapsed`. An away guest
  never lapses: they wait to arrive. Status events are operator-only.
- **Arriving from elsewhere.** When an away guest's visit is due and the run is under its agent
  cap (`arrivals/room-for-arrival?`; else they wait), and movement and consciousness permit
  (`arrivals/can-arrive?`; disabled movement or unconsciousness waits, impeded movement does not),
  `arrivals/arrival` brings the same agent back to
  the meeting place (`:people/returned`, `:system`) and the tick emits `:visits/arrived`, seen by
  those at the meeting place, the host wherever they are, and the guest: "A visitor arrives at the
  Carriage sweep: Mr Arden (mr-arden), a curate from Ely." (with their public `:known-as`), or for
  someone of the household "Master Claudeworth (master-claudeworth) arrives at the Carriage
  sweep." There's no house-wide bell. A named `bedroom` is theirs (`positions/bedroom-assigned`). A
  contact from elsewhere sent for before, or a courier (known by `visitors/contact-of` or
  `[:state :couriers]`), invited as a guest gets a short situation from their record in place of
  the one they came with before ("You are Pat Ellis, of Ely, cook seeking a place. You have been to
  Claudeworth Manor before." or "…; you carry for the General store."). Someone dismissed (role
  `:none`) gets "You are Pat Ellis. You have been to Claudeworth Manor before."; anyone else keeps
  theirs, as does someone coming back when they said they would (`:by :returning`). A visit by
  `:sent-for` brings its own situation (contacts'), and someone sent for who comes for the first
  time brings their first-arrival belongings (`arrivals/first-arrival-events`). A courier staying as a guest isn't given deliveries' courier situation when a
  delivery comes. A guest in the world who goes away
  before the time arrives this way too. Another visit of theirs falling due while they're here
  from elsewhere (two due in the same round, say) is `:here` at once, with no arrival and no
  letter, and its named bedroom is theirs; they aren't told of it while they stay.
  Death ends a stay and lapses scheduled visits; it never permits another arrival. Arrival and
  departure audiences are sight-filtered (the arriving/leaving person still knows), and departure
  sightings never add memories for blind or unconscious witnesses. `take-leave` also refuses
  disabled movement or unconsciousness. Couriers share these movement constraints. Starting dead overrides `:away?`.
- **Views** (`add-to-view`): while a guest's visit is `:here`, `you.visit` shows their newest
  one, to them alone: `{:host "Lord Claudeworth" :invited-for "a week" :reason … :arrived "Fri
  19:00" :bedroom "blue-room"}` (no `:host` for an arranged visit). A guest from elsewhere who is
  here (`from-elsewhere?`) sees the house's bedrooms under `household.bedrooms`, as the household
  does; all active assigned sleepers are listed, including guests. These lists may reveal even
  secret visitors; invitation and calendar privacy is otherwise unchanged. `away-acquaintances`
  lists the people the viewer has met who are away now, with where they parted (`space/away-acquaintances`), so they can be invited by `who`.
- **`take-leave`** (final) is the one for everyone: for someone dismissed, from anywhere with no
  return (`dismissed-leave-events`); for a guest or someone sent for from elsewhere, anywhere in the house's area, it emits `:people/departed` towards where they
  live (their `:lives`, else their contact's `:based`) and ends their `:here` visits. They're away again and can be invited
  again, coming back as the same agent with their memories. With `return-date` and
  `return-time` (checked by `arrivals/return-reason`), a new visit is scheduled from their newest
  one here: same host, `:by :returning`, `:returning? true`, told at once, with calendar entries
  for both sides; they arrive at the meeting place then like any away guest, keeping their own
  situation. There's no `send-away` for guests; contacts' is for people sent for.
- **Away agents** come from three places (contacts make the third), and only contact records are
  ever evicted, never agents:
  world-file characters with `:away? true` (see World files), and **someone new**, made from the
  fields `visits/new-person-keys` (`name sex age from known-as situation`). `(write-new-person world
  services fields)` is the I/O, for an action's `:run` or a system's `:compose`: the people server's
  record for that sex and exact age, with the name kept and `:lives` set to `from`, then
  `people/write-person` with `situation` as the polish's notes. `(away-guest-events scenario world
  p fields)` turns its result into events, all `:system`: the spawn as a `:guest` (no household),
  `:agent/updated` with `:lives`, the public `:known-as` and `:age`, and `:people/departed`. Returns
  `{:id :events}`. Everything is recorded from the call's result, so replay never calls out.
- **The operator.** The scenario's commands `schedule-visit {who date time stay reason? bedroom?
  known-to?}` and `cancel-visit {id}`, `(engine/command! run :schedule-visit spec)` (REPL:
  `schedule-visit!`, `cancel-visit!`), queued between rounds; a refusal comes back with the
  reason, the arguments checked by a schema with the invitation's limits on `stay` (1–200
  characters) and `reason` (at most 300). `who` is anyone in the world: someone about is told at
  once (their calendar entry: "You mean to call at …"), except a guest already staying from
  elsewhere, who gets neither `:told?` nor a guest entry. Someone away arrives at the time told
  nothing before. In-person invitations and carrying their own message still tell a staying
  guest at once. The house's side is known only to `known-to` (default nobody). The only lead
  time is the next round. Only a `:scheduled` visit can be cancelled; its entries are cancelled
  with it.
- **Authored visits** are a world file's top-level `:visits`, passed through `load-world` to
  `:init` like `:calendar`:

  ```clojure
  :visits [{:who "master-claudeworth" :date "1904-12-20" :time "14:00" :stay "the Christmas holidays"
            :reason "Home from Eton at the end of the Michaelmas half."   ; optional
            :bedroom "sons-room" :known-to ["lord-claudeworth" "lady-claudeworth"]}]   ; optional
  ```

  At a fresh run's start, after the cast (away characters included), the final `:start` clock and
  the calendar, visits' `:on-start` hook makes each in order (`visits/authored-events`) with the operator's
  checks and events, `:host` nil and `:by :authored`: someone about is told at once in their
  calendar, someone away arrives at the time told nothing before, and `:known-to` (character ids,
  default nobody) get the host's entry. `:who` is a character id, never a name or someone new; the
  keys are only those above. Valid visits strictly before the final start time (after a `:start`
  override) are skipped; equality is allowed. There is no catch-up or reconstruction of a stay,
  even if it would still have continued. All entries are validated before skipping: malformed
  dates, unknown ids or keys, and other invalid fields still fail. Claudeworth's `:leave-out`
  drops visits for left-out characters and removes their ids from `:known-to`; genuinely unknown
  ids and malformed audiences are still errors. Any problem stops
  initialization with every bad visit listed by its place in the vector ("bad :visits in the world
  file:\n- visit 2 (Mrs Bell): no one has the id Mrs Bell"). Load and branch replay the recorded
  events and never make them again. Map export (`map.edn`) leaves `:visits` out, as it leaves out
  `[:state :visits]` and the managed entries: a run started from an exported map has no authored
  visits unless they're added back by hand. The medium household's son comes home this way.
- **Hibernation guard.** `(visits/keeps-awake? world id)` is true from `:wake` (`:wake-from` on the
  visit's day, or the day before when the visit is earlier than `:wake-from` plus their journey to
  the meeting place and an hour, as for a 01:00 visit), once told, until the visit arrives, and
  all the while it's `:here`. Claudeworth's `hibernate` returns nil while it's true, so the
  ordinary `occupation/free` wakes them. Once the visit ends or lapses, hibernation resumes as usual.

### Sending for people (`manor.features.contacts`)

[sending-for-design.md](archived/sending-for-design.md) (it replaced the candidate pool of
[people-and-hiring-design.md](archived/people-and-hiring-design.md) and the separate trades path of
[trades-design.md](archived/trades-design.md)). There is one path for staff, tradespeople, craftsmen,
merchants and anyone else who isn't already in play:

1. **Asking.** Someone asks someone who might know, and they call `recommend {wanted for}`, with
   who or what is wanted in their own words. The **recommendation judge** says whom it means:
   someone on the map, a contact made before, or someone new from elsewhere (written by hiring's
   people writer, with first-arrival belongings in a scenario with items). Both learn a
   **contact**; nothing fixes whether it's for a place or a job.
2. **Sending for them.** `send-for {id about?}` (free, also on speaking turns) is a visit by
   `:sent-for` (Visits, above) expected `lead-hours` (2) later. Someone on the map is told and
   comes if willing; someone from elsewhere arrives at the meeting place through `arrivals/arrival`,
   with the arrival situation `situations/sent-for.md` and, the first time, their belongings (a
   written character carries the reference marker `:contact-id`: see Hiring).
3. **Settling it** when they're here, whatever was first asked: a place with `engage`
   (`accept-place`, `decline-place`), a work with `order-work` (Works, below), a small job with
   `spend-time`, or nothing (`send-away`).
4. **Leaving.** The visitor decides, with visits' `take-leave` (optionally with a return time).
   Nothing sends them home by itself; someone staying the night may sleep at the world's lodging
   (`:lodging true` locations; see Positions, posts and situations). Taking a place ends the visit.

The rules section is `contacts/rules` (`rules/sections/sending-for.md`, with `lead-hours`), one
section in every ruleset world, covering all four steps, papers and belongings.

- **Install** with `(contacts/install scenario)` after `hiring/install` and `visits/install`. It
  adds `recommend`, `send-for`, `engage`, `accept-place`, `decline-place` and `send-away`
  (`contacts/actions`, in place of any of the same names) and the recommendation judge (`:contacts/recommendation` in `:adjudicators`, with its mock). It's
  idempotent. The world's positions need a `:caller` (both setting
  packs' catalogues have one; hiring refuses it as a post). Its `:observe` should call
  `(contacts/add-to-view view world id)`. Every ruleset scenario installs it, and the ruleset's
  `rules` add its section (`contacts/rules`).
- **The record** in `[:state :contacts]`, by id (`"contact-1"`, …, numbered by
  `[:state :contact-count]`): `:agent-id`, `:name`, `:line` (what they do or seek, plainly: the
  judge's, or the position title, lower-cased, for someone on the map), `:known-to`, `:wanted`
  (knower id → the latest `wanted` they were recommended this contact for; a later
  recommendation to the same asker replaces it), `:created`, and either `:local? true` with
  `:works-at` (the name of their position's first `:workplace`) for someone on the map, or
  `:based`, `:known-as` and the people server's `:record` for someone from elsewhere (with
  `:pending-belongings` until they first come, in a scenario with items: see Hiring). At most
  `contacts-limit` (40); a new one evicts the oldest from elsewhere who isn't about or expected
  (`:contacts/evicted`; their away agent stays), and with none to evict a recommendation with
  `wanted` is refused.
- **`recommend {wanted for}`**: `wanted` is 1-120 characters, who or what is wanted in the
  recommender's words ("a servant wanting a place", "a carpenter to mend a door"). The
  person asking (`for`) must be someone else, present (`hiring/recipient-reason`); then its `:run`:
  the recommendation judge, then for someone new `people/person-record` (position = the judge's
  line, the judge's sex and age, living where they're based) and `people/write-person` (the
  judge's situation as notes, and in a scenario with items first-arrival belongings with
  `:arrival-context {:kind :sent-for :line :wanted}`), and for anyone from
  elsewhere the people server's reputation (`acquaintance`, cached per recommender). Events, on
  the world when the call's done: for someone new, their away agent (`:agent/spawned` with role
  `:caller`, `:agent/updated` with `:lives`, `:known-as` and `:age`, `:people/departed`, and
  `:contacts/purse-given {id amount}` when the judge gave a purse, whose reducer sets their account
  to it; all `:system`); `:contacts/made` (`:system`) for someone new or someone on the map the first time;
  `:people/reputation-known` (the recommender only, not for someone on the map); and
  `:contacts/recommended` (both; `:asker` the `for` and `:wanted`, which the reducer records),
  whose narration gives the contact id and how to send for them. `impossible` replies with the
  reason and makes nothing.
- **The recommendation judge** (`manor.features.contacts.judge`, template
  `judges/recommendation.md`, tool `recommendation`) is one checked narrow call built like the
  invitation judge. Its request holds the recommender (`visits.judge/inviter`), `wanted`, `local`
  (active people not of the household whose role isn't `:none`, `:guest` or `:caller`: id,
  name, position title, `works-at`) and `contacts` (contacts from elsewhere whose person isn't
  dead or retired and holds no post other than `:none` or `:caller`: id, name, line, based,
  known-as only, never who knows them). It answers `{existing id}` (an id from either list),
  `{new {line sex age based known-as situation purse?}}` (`judge/new-fields`; the people server
  names them) or `{impossible reason}`. `purse` is optional money text (at most 40 characters) for
  someone who'd carry money to trade with (a seller's change, a dealer's money to buy with): read
  with `money/parse`, it must come to more than nothing and at most `judge/max-purse` (50) authored
  units (£50, 50 taels), and becomes their account when the contact is made
  (docs/archived/selling-design.md 4). Its instructions, not code, read whether `wanted` is a place in
  service or a job: for a place it never picks someone in `local`; it decides who is meant, never
  whether it'll happen. Code checks only the shape; a bad answer is sent back once, then the
  call fails neutrally. `judge/mock-judge`, a stand-in and no reader of prose: a contact whose
  line, or a local person whose position, `wanted` contains is them; if `wanted` contains a
  catalogue position's title, a listed contact with the line "<title> seeking a place", else
  someone new from Ely of that position's sex and youngest age with that line; anyone else is
  new, from Ely, with `wanted` (less an article) as their line, and a purse of one authored unit
  when that line has a word starting "sell" (`people/mock-seller?`).
- **`send-for {id, about?}`** is free (also on speaking turns): `id` is a contact's. The actor
  must know it; `about` (1-300
  characters) defaults to the actor's `:wanted` for that contact, and one of them must be there.
  Refused for themselves, a dead or retired person, someone with a `:sent-for` visit expected or
  under way, someone from elsewhere who is about ("speak to them"), and someone on the map
  `visits/guest-reason` refuses (the household at home). There is no date or time: the effect is `visits/sent-for-events`, a visit by `:sent-for` with `:host` the
  sender, the about as `:stay`, expected `lead-hours` (2) on (for someone from elsewhere, with
  `:situation`, their arrival situation, below), plus `:contacts/sent-for` (with
  `:about`) seen by the sender and the contact if they're about. Someone on the map is told at
  once, gets the guest calendar entry ("You are wanted at …, sent for by …: the about.") and is
  kept awake and reminded as an invited guest is; if they don't come within `:lapse-hours` the
  visit lapses. Someone away arrives at the meeting place at the time, as an away guest does.
  `you.visit` shows `about` and `sent-for-by` for such a visit.
- **Arrival.** Someone from elsewhere arrives with the situation `contacts/arrival-situation`
  renders at `send-for` (`situations/sent-for.md`: who sent for them, what about, their home,
  that they may be offered work with `order-work` or a place with `engage`, or neither, and may
  refuse, and to `take-leave` when done), kept on the visit and given by `visits/coming`. Someone
  on the map keeps their own. The `:visits/arrived` event of a visit by `:sent-for` carries
  `:host` and `:about` (the stay), and its narration says who sent for them and what about, so
  the sender (who sees it wherever they are) and those at the meeting place learn it.
- **Engaging.** `engage {who position terms? bedroom?}`, `accept-place {conditions?}` and
  `decline-place {reason?}` are free (and on speaking turns, `engage` only to someone in the
  conversation); `send-away {who}` is final. `engage` takes only someone sent for
  (`contacts/sent-for-here?`: a contact whose visit by `:sent-for`, or their return by
  `:returning` after `take-leave` with a time, is `:here`, holding no post, `:none` or `:caller`): anyone else, villagers, the household and invited guests among them, is
  refused "only someone sent for, who holds no post, can be offered a place or sent away". The
  other checks are hiring's (`hiring/offer-terms-reason`: not oneself, a post from the catalogue,
  a bedroom in the home area), and they must be present. `accept-place` gives the post as
  hiring's does (`hiring/place-taken`: post, role, situation, bedroom, offer closed) and ends the
  visit (`visits/ended-events`), so they are one of the household: no visitor's `take-leave`, not
  kept awake as a guest, no `you.visit`. `decline-place` closes the offer; they stay on their
  visit; a new offer replaces any earlier one. `send-away {who}` sends someone sent for and unplaced home as `take-leave` without a
  return does, reason "sent away", closing any offer; refused while they're held in place.
  Someone sent for may as well be given a work with `order-work`, whatever they were wanted for.
- **Going home.** The visitor decides: someone from elsewhere goes with visits' `take-leave`
  (`visits/leave-events`), optionally with a return time (a visit `:by :returning`, after which
  they still count as sent for). Nothing sends them home by itself, and nothing rules out two
  people for the same thing: duplicates are allowed by design. A visitor with no bed of their own
  sleeps at the world's lodging, if any; a world without lodging refuses their `sleep` as usual.
- **Papers and belongings.** Someone new from elsewhere is written, at `recommend`, with what
  they'll bring (Hiring's first-arrival belongings: from `:line` and `:wanted`, a box and a
  written character for someone seeking a place, a tradesperson's tools, little for others). They
  are made at the first arrival only; a paper marked `:reference?` gets the contact's id as
  `:contact-id` (`items/identity-bound?`). A character written in play is `spend-time` with
  `contact`.
- **Views:** `contacts`, the contacts `id` knows: id, name, line, then `works-at` and
  `on-the-map` or `based`, `wanted` (what `id` last asked for them for, if they asked), and
  `sent-for` while a visit for them is expected or under way.

### Works (`manor.features.works`)

[fixtures-design.md](fixtures-design.md), phases 1 and 2, and
[works-away-design.md](archived/works-away-design.md) phases 2 and 3: lasting changes to the things of a place,
fixed ones included (install, fabricate, alter, remove), planned by anyone, given to anyone and carried out
as an ordinary timed item job whose outcome the scene judge decides. `spend-time` makes only
passing changes. Moving a thing is no work: anyone takes hold of it with `take-hold`, walks and
sets it down with `put-down` (custody, above; the `move` kind went in custody phase 4). Money (estimate, materials,
price) is integers in the setting's smallest unit (England: old pence), paid in full on
acceptance (phase 2a).

- **Install** with `(works/install scenario)`: it adds the actions below, the works judge
  (`:works/plan` in `:adjudicators`, with its mock), `:after-job` `works/after-job`,
  `:early-reminder` `works/early-reminder`, the return judge (`:works/return`, with its mock), the
  system `works/return-system` (`:works/returns`, after `:visits/tick`), under `:items` the `:work-brief` and `:fixed-hint`,
  and with a `:calendar` the managed owner `:works`. It wraps the scenario's `take-leave` for
  works done away, so install it after visits (the ruleset installs it last); it stays idempotent. Its `:observe` should call
  `(works/add-to-view view world id)`. Every ruleset scenario installs it, and the ruleset's rules
  have the `rules/sections/works.md` section after "Things".
- **The record** in `[:state :work-orders]` by id (`"work-1"`, …, numbered by
  `[:state :work-order-count]`; `[:state :works]` is the architect's): `:planner`, `:kind`
  (`:install`, `:fabricate`, `:alter`, `:remove`), `:place` (where it is done: `judge/plan-place` when planned),
  `:target`, `:target-name` (its name when planned), `:from` (a targeted install: where its thing lay when planned), `:request` (the planner's words),
  the judge's `:summary`, `:who` (a recommendation, never enforced), `:household` (true when
  the household's own people can do it), `:trade` (when it wants a tradesperson: "gas fitter";
  advice only), `:item` (an untargeted install or a fabricate: the new thing, name, desc and
  aspects; an alter: the thing's desc and aspects as they will be, no name, since works never
  rename; a targeted install and an alter of the place have none), `:place-aspects` and
  `:place-aspects-before` (an alter with no target, of the place itself: its aspects after the work,
  and as they were when planned), `:place-desc` and `:place-detail` (such an alter, optional: the
  place's text as it will read, only where the work makes it plainly false), `:fate`
  (remove), `:estimate`, `:materials`, `:phases [{:doing :minutes :done}]`, `:known-to`, and
  once given `:orderer`, `:worker`, `:price`, `:priced-by` and `:account` (the paying account:
  `"household"` or the orderer's id); a work done away (fabricate or alter) has `:away? true`,
  `:away-days` and `:back-at` (the meeting place when planned, where it comes back), and once away
  `:due` (the round of the return), `:due-label` and `:left` (the round it went). `:status` goes `:planned` →
  `:offered` → `:accepted` (→ `:away` for a work done away, still open) → `:finishing` → `:done` or `:failed` (with `:outcome`, `:failure`
  and the new thing's `:made` for an untargeted install or a fabricate); `:cancelled` before acceptance; a decline returns it to `:planned`.
- **The works judge** (`manor.features.works.judge`, template `judges/works.md`, tool
  `work_plan` from `judges/tools/work-plan.md`): one checked narrow call per `plan-work`. It sees
  the setting's period and money guidance, the planner, the place and its things, the target and
  the request as data, and answers `{refused}` or a plan (`summary who household trade? item? place-aspects? place-desc? place-detail? fate?
  away? away-days? estimate materials phases`). Code checks only structure: `away` only for a fabricate
  or an alter of a thing (never an alter of the place), with `away-days` from 1 to `judge/max-away-days` (`arrivals/max-return-days`, 7); `household` a boolean and, when it's
  false, a `trade` of at most 80 characters; materials ≤ estimate ≤ £500 (authored
  units), the item's lengths, an item for a fabricate, an alter with a target and an install with no target
  (`judge/needs-item?`; a targeted install's item, if given, is dropped; a name only for a new
  thing, `judge/new-thing?`: an alter's item's name is dropped), for an alter with no
  target (`judge/place-alter?`) `place-aspects` instead, at least one, well-formed aspects (the
  place's whole set after the work; `place` then includes its `detail`), and optionally
  `place-desc` (≤ `items/max-desc`) and `place-detail` (≤ `items/max-detail`), trimmed, blank
  ones dropped, kept only for a place alter, a fate for a removal, exactly one phase
  of 30 to 120 minutes in half hours, as long as the judge thinks one worker needs
    (`judge/min-phase-minutes`, `max-phase-minutes`, `phase-step`). A bad answer gets one retry.
  The template says when a work is done away (the request says at the worker's own shop, or the
  trade would normally take it away); the mock never plans one.
  A targeted install's `target` carries `from`, the name of where it lies when that's not here.
  The template draws the line between `alter` (what a thing is) and upkeep (how it is, refused
  to `spend-time`), steers a fabricate of something built in place towards one install, and
  refuses a request that is only a move (take-hold and walk instead); code
  checks none of it. `judge/mock-judge` plans a removal as
  household work, and an install, fabricate or alter as a gas fitter's, carpenter's or
  upholsterer's, at no cost but their materials, and refuses a request starting with "refuse".
- **Actions** (tool docs in `docs/works/`):
  - `plan-work {kind request target? place?}`, free, returning its result at once, anyone, from anywhere (planning takes
    no time and only starts the work off, so the planner needn't be where it's done): the
    work's place is `judge/plan-place`, where the target lies for an alter or removal of a
    thing, otherwise `place` (an existing location) or, without it, where the planner stands;
    a fabricate takes no
    target, an install optionally a thing anywhere in the home (`space/home-location?` of its
    place), an alter or removal a thing anywhere (an alter with no target works on the place
    itself, its doors, walls, floors, windows: one open place alter per place,
    `works/open-place-alter`, apart from works on its things); a target never carried or inside
    something, and never a written character or goods waiting at a shop
    (`works/bound-against?`); at most 3 plans not yet
    given out; no other open work on the target (`works/open-work-on`: one open work per thing,
    the refusal naming it, its status and who has it, so the planner uses it instead). A
    container is an ordinary target, but a removal of one with a `:stock` aspect is refused until
    it is emptied (`works/stock-reason`, checked again at `do-work` and at the outcome, which then
    fails with reason `:stocked`). An alter keeps the target's `:stock` and `:lacking` as they
    are when the work is done: the plan (and a flawed outcome's `item`) may not give them, and an
    altered container's planned aspects plus the kept ones may not exceed 4
    (`judge/kept-count`).
    `:works/planned`, seen by the planner only (but see Views: open works are shown in the home). When the plan names a trade, its
    narration (`works/trade-hint`) says how to find one: someone `recommend`s with that trade as
    `wanted`, the planner `send-for`s the contact with the work's id in `about`, and `order-work`s
    it to them when they come. Nothing in contacts knows of works: a tradesperson sent for is an ordinary
    contact, and anyone may still be given the plan.
  - `order-work {id worker price? from?}`, free: a plan the actor knows (`works/knows?`: one of
    its people, or anyone in the home while it's an open work of the home), still planned; the
    worker someone here (any living participant, never checked for fitness) or the actor; `price`
    money text in the setting's money as people write it (`"£15 10s"`, `"3 taels 250 cash"`,
    read by `money/parse` against the pack's `:units`; a bare number or anything else is refused
    with an example from `money/example`), from the materials to the bound, the estimate by
    default; `from` `"household"` (default) or
    `"own"` (`money/account`; "own" needs a purse). `:works/offered` (both), or to oneself
    `:works/accepted` at once at the materials' price, paid then (the account must cover them);
    a `price` with an order to oneself is refused, as it would be ignored.
    The orderer and the worker join its `:known-to`. A work done away goes only to someone from
    elsewhere (`visitors/from-elsewhere?`: they can `take-leave` with a return time).
  - `revise-work {id price}`, free, the orderer or the worker while offered, the two together;
    `price` money text as for `order-work`, materials ≤ price ≤ the bound. `:works/revised` (both) sets `:price` and `:priced-by`.
  - `accept-work {id}`, free, whoever didn't set the current price (`works/answerer`: the worker
    after an order or the orderer's revision, the orderer after the worker's), the two together,
    the account able to pay (`money/spend-reason` for the orderer, who may hear the balance; the
    worker hears only "the household account can't cover £2", never a balance).
    `:works/accepted` (both) carries `:account :paid :labour`; its reducer debits `:paid` from
    `[:state :accounts account]` and credits `:labour` (price − materials) to the worker's
    purse (`fnil +`, opened if absent). Ordering to oneself pays the materials only, no labour.
    Paid from the household, the work enters its order book (above), settled by its outcome.
  - `decline-work {id}`, free, the worker only, needing no one present: `:works/declined`
    (both), back to planned.
  - `cancel-work {id}`, free, the planner only, before acceptance (someone who offers another's
    plan can't cancel it; the worker can decline it): `:works/cancelled`, seen by its `:known-to`.
  - `do-work {id}`, final, the worker, at the work's place (`works/work-place`: an install's,
    fabricate's or place alter's place, else where the target lies), the target still there and not carried, no
    job for the work already going (a targeted install's thing may lie elsewhere: the job covers
    bringing it, and nothing checks the way; `works/work-target-reason` is where such a check would go):
    an `:item/work-begun` with `:work-order {:id :phase}`, `:doing` the phase's text, due after
    the phase's minutes not yet worked, and the occupation. The job's item is the target, or the
    place for an install, a fabricate or an alter of the place. A work done away has nothing to
    do here: `do-work` refuses it with the next step (`works/away-next`).
- **An alter done away** needs its thing in the worker's custody when they leave
  (`works/has-target?`): they get it with `take-hold` (or `take`, if it isn't fixed), and it goes
  where they go as anything in custody does. Nothing records that they have it: set down, given
  away or taken from them, it's simply not theirs to take away.
- **Leaving** (`take-leave`, wrapped): someone not dismissed with away works that would go
  (`works/going-works`: an accepted alter whose thing they have, an accepted fabricate) must give a return time at
  least the longest `away-days` ahead (`works/leave-reason`); then `:works/away` for each (status
  `:away`, `:due`, `:due-label`; the thing stays with the now-away worker, on no place), seen
  by those present, the planner and the orderer, and the calendar entry's cancellation, all
  before the leaving's own events. Someone dismissed, or leaving with no return time, takes no
  work away: it stays accepted (and what they carry goes with them, as always).
- **The return** (`works/return-system`, `:works/returns`, after visits' tick so it sees this
  round's arrivals): an `:away` work settles as soon as its worker is active again
  (`works/returning-works`), whatever `:due` says: back early, it settles then. Its compose step
  asks the return judge (`manor.features.works.return`, template `judges/works-return.md`, tool
  `work_return` from `judges/tools/work-return.md`) once per work, with `works/return-input`: the
  era, the plan (kind, summary, who, the planned thing, an alter's thing as it was), the worker
  (name, trade from their contact or position title, persona), `away-days`, `days-away` and a luck
  roll (`works/return-luck`, `rng` keyed on the work). The answer `{outcome item?}` is checked for
  structure only (the item's desc, lengths and aspects, kept only for `flawed`; its name
  optional and used only for a fabricate's new thing), with one retry; a
  failed call counts as as-planned; the mock always answers as-planned. The tick applies it
  through `works/outcome-events` at `:back-at` (`:away? true` and `:luck` in the data): an alter's
  thing (same id) leaves the worker's hands and is set down fixed at the meeting place, as
  planned, as judged (flawed) or unchanged (failed); a fabricate makes a new fixed thing there owned
  by the paying account (failed: nothing). A thing no longer in the worker's hands isn't moved.
  Seen by those at the meeting place, the worker, planner and orderer; narrated "Hale is back with
  work work-1: the Kitchen chairs (kitchen-chairs), altered, left at the Carriage sweep."; its view's `next` (`works/returned-next`) says where the thing is and to take hold of it
  and walk, or plan an install. Replay applies the recorded events and calls nothing.
  - `plan-work`, `order-work`, `revise-work`, `accept-work` and `decline-work` are also
    speaking-turn tools (`works/speaking-actions`; ordering only to someone in the conversation
    or oneself). `plan-work` there has `:per-turn` `works/max-open-plans`, so a line may plan a
    bundle (a line, a `:speaking` turn, has at most 10 model calls; `manor.engine.turn/modes`). A line's tools are fixed when it starts, so `order-work` is offered on
    every line (a plan made earlier on the line can be ordered there); the others only while
    there's something for them to act on.
  - Money as shown: a plan reads "Materials £2, labour £1: estimate £3." (household work:
    "Materials £2; no labour charged (household work)."); an offer, its reply and the `works`
    view's `price` split it ("£9: materials £2, labour £7 to you").
- **The scene judge's `work` entry.** For a job with `:work-order`, `:items :work-brief` adds
  `judges/scene-work.md` and a `## The work` section, and the tool asks for `work: {outcome
  "as-planned"|"flawed"|"failed", item?, place-aspects?, place-desc?, place-detail?}` (an item's
  name optional, used only for a new thing; blank text dropped) (`judges/tools/judge-work-order.md`); see Work and the
  judge. The work itself happens only through `work`, never `made` or `gone`.
- **`:after-job`** (scenario key: fns `[world job work result]`, run by `manor.engine.work` after
  a job's ending is emitted, returning events). `works/after-job`: stopped early with time worked,
  `:works/progressed` adds the minutes to the phase; finished, `:works/phase-done` (status
  `:finishing`) and, on the last phase, `:works/done` or `:works/failed` from the verdict's
  `work`, seen by those at the place, the worker, the planner and the orderer, plus the
  calendar entry's cancellation. Done: an untargeted install's or a fabricate's new fixed thing at
  the work's place, owned by the paying account (the judge's `item` if flawed and given); a
  targeted install's thing moved to the work's place and made fixed (a flawed one's desc and
  aspects from the judge's `item` if given); an alter's thing, same id, name, place, owner and the
  rest, with the planned (or flawed and judged) item's desc (through `items/redescribe`) and
  aspects (a flawed new thing with no name keeps the planned one); an alter of the place,
  the planned (or flawed and judged `work.place-aspects`) aspects set on the place
  (`items/place-aspects-changed`), those it had when planned and the set leaves out removed, ones
  gained since kept, and its `:place-desc`/`:place-detail` (each the flawed judge's if given, else
  the planned) set through `items/redescribe` (the event carries `:place`, `:place-aspects`,
  `:removed`, `:changed`, the phrases narrated, and any `:place-desc`/`:place-detail`; with
  `:place-alter? true` the place reviewer skips its place); or a
  removed target (`items-gone`, what was directly in it left at its place). No verdict counts as
  as-planned; a work whose target has gone fails (`:failure :gone`), and a targeted install whose
  thing is being carried fails (`:failure :carried`). Works never rename a thing (renaming may come later); narration names items as they are when
  read.
- **Staying on task.** `:early-reminder` (scenario key: `(fn [world agent-id] text-or-nil)`,
  added to the early turn reminder by `engine.seat`): one `agent/reminder-work.md` sentence per
  accepted work the agent isn't carrying out now. On acceptance the worker gets an all-day
  calendar entry `works-<id>` for today. `works/open-work?` (accepted or finishing; never
  away) keeps the worker out of hibernation. For a work done away the reminder is
  `agent/reminder-work-away.md`, with the next step.
- **`:items :fixed-hint`** ends `take`'s and `put-in`'s refusal of a fixed thing; works set it to
  `works/fixed-hint`, a function of the world and the thing: the open work on it if there is
  one (as `plan-work`'s refusal says it), otherwise `custody/fixed-hint.md`: take hold of it with
  `take-hold`, `walk`, `put-down` (custody phase 3), or plan a work to take it out.
- **Open works are public in the home.** Someone at a home location sees every open work
  (planned, offered, accepted or finishing) whose place is in the home (`works/public?`): under
  `works`, with id, kind, summary, who, trade, status, where, `planned-by`, `worker` once given,
  and for a plan nobody has taken `next` saying anyone may `order-work` it. No money. Settled
  and cancelled works stay with their `:known-to`. The events stay private as before; only the
  view and `order-work` change.
- **Views:** `works`, the plans `id` is one of the people of except cancelled ones: id, kind, summary, who, trade
  (when wanted), status,
  `ordered-by`, `worker` ("you" for the worker), `price` (in the setting's money), `priced-by`,
  `paid-from` ("household", "your purse" or "<name>'s purse"); once accepted with a price, `paid`
  ("in full when accepted; nothing more is owed for it"); while offered `next`, saying
  whether to answer (accept-work or revise-work, or decline-work for the worker) or whom
  they're waiting for; while accepted or finishing `phase` and
  `progress`, and for the worker `next` (the do-work hint with the place; for a work done away
  `works/away-next`: for an alter, take hold of its thing unless they have it, then take-leave
  with a return time on or after a date); while away
  `next` for everyone who sees it ("Hale has the Kitchen chairs away, due back about …"); once
  settled `result`. The operator's entries add `away-days` and, while away, `due`; the household's
  order book shows an away work as agreed and paid, away, with its due time
  (`purchases/work-away`).
- **Mock days** script works with plain tool entries: ids are deterministic (`"work-1"` for the
  run's first plan), so `[:order-work {:id "work-1" :worker "nellie"}]` follows a `plan-work`.
  `works_test/a-scripted-day-removes-the-cabinet` is the example;
  `a-gas-fitter-is-sent-for-and-fits-the-gasolier` scripts a tradesperson from elsewhere (whose
  id isn't known in advance) with a policy that maps a placeholder to `contact-1`'s person.

### Occupation: sleep and other long activities

An agent can be busy until a round. Like a traveller, they skip their turns (no model calls)
and are freed at the start of that round. This makes nights and long activities cheap.

```clojure
:effect (fn [world actor {:keys [until]}]
          [(manor.core.occupation/occupy world actor "asleep" (clock/round-at (:clock world) (:round world) until))])
```

- `(occupation/occupy world id activity until)` is an `:agent/occupied` event, visible to everyone present.
  Its `:busy` keeps `:activity :until :asleep? :hibernating? :job` from the event data (`spend-time`
  adds the `:job`; see Items). For sleep, pass `{:asleep? true}` as a fifth argument:
  `(occupation/asleep? world id)` is then true until they're roused, and nobody can draw them into a
  conversation. The activity text alone ("asleep") means nothing to the engine.
  Write `activity` to read after "is": "asleep", "reading in the library". The agent's next turn
  is in round `until`.
- `(occupation/free world id by)` frees someone early (e.g. a `rouse` action). `by` is named in the
  narration and also sees the event.
- `(occupation/interrupt world id by)` is the event a `rouse` action returns: it marks the occupation
  interrupted (`:interrupted-by`), visible to everyone present plus `by`. The agent gets a turn
  this round if they have not acted yet (with default schedules), even though busy. In that turn, the built-in `carry-on` returns `(occupation/resume world id)`,
  which keeps the occupation and its original deadline; any other accepted action frees them first
  (the engine does this, so each action needs no rule of its own). A rejected or undecodable call
  does not free them; a forfeit or a failed turn calls `(occupation/resume world id)`, so the occupation
  still ends at its own time.
- An agent can't be interrupted twice: a `rouse` should refuse when `(:interrupted-by (w/busy world
  who))` is set (Claudeworth's and hamlet's do). The interrupted agent's view has `[:you :busy]`
  with the activity, when it ends, and who interrupted them.
- `(manor.world/busy world id)` is `{:activity .. :until ..}` or nil. Occupied agents still
  count as present, so they see what happens in the room, in their window when they wake.

### Hibernation: agents nobody needs

An agent nobody is near (the village architect on a day without clients) can be left out of play
with no end time, and woken when someone comes near. Set `:hibernate` to
`(fn [world agent-id] {:activity "at his drawing board" :location "architects-office"} or nil)`.
At the start of every round, after travellers arrive and occupations end, the engine asks it about
each agent who is free or already hibernating, except anyone whose own occupation just ended:
they get one turn before returning to their routine next round. That turn is given only once:
an occupation an agent starts while `:hibernate` would already put them out of play (nobody near)
is marked `:started-alone? true` on its `:agent/occupied` event and in `w/busy`, and when it ends
the agent goes straight back to their routine. Without this, a woken agent who starts one short
occupation after another stays in play all day with nobody near.

- not nil, for an agent who is free: the engine moves them to `:location` (optional; an
  `:agent/moved` that people at both ends see) and occupies them with `(occupation/hibernate world id
  activity)`: an `:agent/occupied` event with `:hibernating? true` and no `:until`. They skip their
  turns like anyone busy, and people present see what they're doing.
- not nil, for an agent already hibernating: if the activity or the location differs, they're moved
  and occupied again (the day goes on: the office in the morning, home in the evening); otherwise
  nothing happens.
- nil, for an agent who is hibernating: `(occupation/free world id)`. They act this round.

Agents busy on their own account (`sleep`, `spend-time`), travellers, human seats, interrupted
agents, and anyone whose movement is disabled or who is unconscious (see Physical status) are
left alone. `rouse` works on a hibernating agent as on anyone busy; the agent's view and
the narration leave out the end time. `(occupation/hibernating? world id)` tells you whether someone is
hibernating. Agents are decided one at a time, each on the world as the previous one left it.

After an action emits `:agent/moved`, the engine also checks `(occupation/wakings hibernate-fn world)`:
uninterrupted hibernators whose function now returns nil are freed immediately. Nobody is put
out of play mid-round. A customer can therefore walk in and talk to a clerk at once.

Decide in the function who counts as company, and don't count other hibernating agents, or two
idle agents keep each other awake. Claudeworth also doesn't count anyone exactly where their own
routine puts them, so two people who share a workplace (a publican and his barmaid) don't keep
each other in play. Keep it narrow (Claudeworth counts the agent's place and the
place their routine puts them, not the whole village), or one visitor wakes everyone in the area. Placing the agent where they'd be (their office in office hours)
matters: someone woken in the wrong place doesn't know why they were woken. Moving an agent between
areas skips the journey, so only do it when nobody is there to see (Claudeworth checks both areas).
Waking usually means someone has come near, but it may also come from the agent's own plans: a
visit keeps an invited guest in play all that day (Claudeworth's guard, see Visits), with a private
reminder of the engagement. The wake narration names nobody either way; keep that in mind for
scenarios where it matters.

### Conversations (`manor.core.conversation`)

Every scenario has the built-in `converse {with?, text}`, so back-and-forth talk doesn't take a
round per answer. It's free: the conversation runs inside the initiator's turn, who then carries
on with it. It uses nobody else's turn either.

- **Who:** up to 3 others in the initiator's place (`with`, a list of ids; a single id string is
  accepted), or, with `with` left out, everyone here who can talk, if that's at most 3. Not
  people asleep (`occupation/asleep?`), hibernating, travelling or elsewhere. Someone
  busy but awake can talk, and the conversation doesn't touch their occupation: no interrupt, and
  their work ends when it was going to. An interrupted member stays interrupted and decides on
  their own turn. `manor.core.conversation/check` gives the reasons.
- **Order:** the initiator opens with `text`, then everyone speaks in turn, the initiator first
  (then `with`'s order, or spawn order), for up to 2 passes, then the initiator has a last word.
  Each speaking turn is one short model call (at most 3 with retries) with its own prompt (the
  agent's usual view, notes and recent events, plus who is in the conversation and where it has
  got to) and its own tools: members get `reply {text}`, `stay-silent` and `leave`; the
  initiator gets `reply` and `end-conversation`; everyone also has `note`. Someone whose speech
  is disabled has no `reply`, and a gagged member's line is muffled for the others (see Physical
  status). Nobody deaf can start or join one. A speaking turn that
  answers with plain text and no tool call has the text taken as its `reply`, if it has one (normal turns are
  nudged to call a tool instead). These tools exist only
  in speaking turns and can't be overridden. Lines are told 400 characters and accept 1500.
  The prompt also says that a line agrees to things but doesn't do them: nothing is handed over,
  made, mended or moved by talking, only by someone acting (and, in a world with items, that what
  you hold is under `carrying`, and that something you carry is handed over with `give` on your line).
- **`give` on a line:** in every world with items, a speaker who carries something is also offered
  the run's `give`, limited to the conversation's members, before the scenario's extra tools. It's
  free, so the line still ends with a speaking tool. A scenario's own `:give` among its extra
  tools is dropped.
- **Extra tools:** optional `:speaking-actions (fn [world speaker conv] actions)` adds tools after
  the speaking tools and `note`; `conv` has `:id`, `:initiator` and `:members`. The scenario decides
  who gets them. The engine keeps only those that don't end the turn and that a `:speaking` turn
  offers (no `converse`; a `:handoff :react` action such as `ask-along` is allowed), applies their
  `:available?` checks, and drops names reserved for the speaking tools or `note`. Normal argument
  decoding and `:valid?` still apply. Turn-ending actions (including `buy`) aren't offered.
  To offer one of the scenario's own actions on a line, build the hook from the installed
  `:actions` (as `ruleset/scenario` does, last), so the line's spec is the turn's.
  A speaking turn may use each tool that calls out (`:run` or the shorthand) once (it gets
  `:per-turn 1` unless it has a limit of its own), within the `:speaking` mode's 10 model calls:
  a keeper of a delivering shop can quote and send goods up on one line, and a clerk can
  recommend someone and quote on one. Usage and appraisal cost are recorded normally; nothing on
  a line touches an occupation (the `:preserve` policy).
  Each speaking turn has fresh limits, separate from the speaker's own turn. Its prompt names
  the extra tools actually offered: use them first if needed, then finish with a speaking tool.
  Speakers without extras keep their usual prompt.
- **Ending:** the initiator ends it, everyone else leaves, nobody else speaks in a pass, the
  passes and the last word are done, the run reaches `:max-cost` (checked between speaking turns), or
  a call fails (the run is asked to pause). It never carries over into another round.
- **Events,** each with `:conversation` (the id, `"conv-<n>"`) in its data and visible to everyone
  present: `:conversation/started {:members :at}`, each line an ordinary `:agent/said`, then
  `:conversation/silent`, `:conversation/left` and `:conversation/ended {:reason}`. Bystanders hear
  every line. The started event records the round in the initiator's `:conversed-round`, which
  limits them to one conversation a round. Nothing else is world state.
- The initiator's tool reply says how it ended and narrates every event visible to them between
  its start and end: lines, silences, departures, and extra-tool effects such as offers (with quote
  ids) and refusals. Start/end markers, usage and system events are omitted; private events stay
  private. Extra-tool events need no `:conversation` tag. Speaking turns are
  logged in the llm log with `:conversation {:id :pass}` (`:pass :last-word` for the last word),
  which the transcript shows next to the agent.
- **Judged afterwards** in a scenario with inner state: once it has ended (and wasn't cut
  short), the conversation judge may change its members' inner state, before the initiator's
  summary is returned. Nobody is told. See Inner state.
- **Human seats** take part like anyone else. A human's speaking turn waits for panel input
  (`act!`) with the same tools, its form headed by which line it is, who else is in it and what
  they've heard of it so far; it has no call limit and ends only with a speaking tool. A human
  initiator's `converse` runs inside their own turn, which carries on when it ends. A model's
  conversation that draws a human in waits at each of their lines, as a human turn does.
- Leave it out with `:exclude-actions #{:converse}`.

### Turn order: `:schedule`

Turns are sequential: one agent at a time on the run's single thread, each seeing the previous
agents' results.

- `:round-robin` (default): every active agent in spawn order.
- `(fn [world] [id ...])`: a flat, ordered vector of agent ids (empty for no turns). Use
  `(manor.world/active-agents world)`. Inactive, travelling, unconscious and occupied agents are
  skipped when their turn comes.

Whether an agent is due (not travelling or unconscious, and free or interrupted) is checked when
their turn comes, not at round start. After the round-robin, one trailing pass gives a turn in
spawn order to agents now due who have not acted this round. Its candidates are fixed before the
pass: someone woken during it waits until next round. Custom schedule functions keep control of
the order and get no trailing pass.

### Operator commands

What someone outside the simulation may do to a run between rounds is one list of commands,
`manor.engine.commands`: each is data, `{:name :doc :args :problem? :events}`, like an action with
no actor and no role. `(engine/command! run :name args)` runs one on the run's executor; `args`
are decoded and checked as an action's are (`actions/decode-args`), and a refusal (bad arguments,
`:problem`'s reason, or an `ex-info` thrown by `:events`) comes back with its reason and changes
nothing. Their events are marked `:actor "operator"`. The built-in ones change people (`spawn`,
refused at `:limits :max-agents`; `retire`, `update-agent`, `place`, `change-post`, `afflict`), the
calendar, the map (`add-location`, `open-route`, `close-route`), places (`review-place`) and bridge
requests (`approve`, `deny`). A scenario's `:commands` is a vector of specs of the same shape,
replacing a built-in of the same name (visits: `schedule-visit`, `cancel-visit`).
`engine/commands` lists them and `engine/command-tools` gives them as tools, for a model acting as
operator one day (roadmap B37): it would use these commands from outside the world, never a seat.

### Pausing

- `:pause-when`: checked after each round. A non-nil reason pauses auto mode. Use it for end
  conditions.

A scenario never programs a game master: no trigger calls one, and no world-file text tells one
what to do. Something that should happen on its own is a system, a judge or a decision model;
something a person decides from outside the world is an operator command.

### `:mock-policy`

Lets the scenario run for free with `{:llm :mock}`. It's essential for testing.

```clojure
(fn [{:keys [world agent-id role step used]}]
  {:tool :dig :args {} :say "optional text"})   ; nil means pass
```

- `step` is the model-call index within this turn. `used` is the tool names already called this
  turn: after a call that doesn't end the turn, return a turn-ending action next. `say` and `whisper` are
  free and once per turn, so guard them with `(not (used "say"))` and pass afterwards.
- On the plain interface (`:interface :plain`), the character's own request has no tools and the
  mock answers it with fixed text; the interpreter's request reaches this policy instead, with
  `:interpreter? true`, the agent's id and role, `step` counting the interpreter's calls this
  turn and `used` the tools called so far, so a scripted day runs the same on either interface.
- The judge of work on items (`role :judge`) never reaches the policy: the engine sends it to the
  scenario's `:mock-judge`, or `manor.judging.scene/mock-judge` (see Items). Nor does the nightly steward
  (`role :steward`): it goes to `:mock-steward`, or `manor.judging.steward/mock-steward`.
- Internal adjudication calls (`role :adjudicator`) go to the task's registered `:mock`,
  not this policy (see Adjudicators).
- Nor do speaking turns in a conversation (the context has `:conversation {:id :initiator
  :members :pass :final?}`): they go to the scenario's `:mock-conversation`, and when that is
  missing or returns nil, to `manor.core.conversation/mock-default` (the initiator ends it, the others
  stay silent). The conversation judge (`role :conversation-judge`) goes to
  `:mock-conversation-judge` (see Inner state).
- Nor do answers to an asking (an action's `:react`; the context has `:asked {:by :action :mock}`): they go to
  the scenario's `:mock-asked`, and when that is missing or returns nil, to the asking's own
  `:mock` (`ask-along`: stay behind).
- Only choose valid actions. The scenario smoke test fails on forfeited turns.

## Stable test conditions

Keep mechanics tests independent of the bundled scenario's current cast, map and mock script.
Use a small test world or fixed test-owned fixtures, with explicit defaults and choreography.
For example, test-only `manor.scenarios.household` reuses Claudeworth's mechanics with
`test/fixtures/household.edn` and `household-day.edn`; do not sync those fixtures when adding
characters or changing the bundled world. Its fixed day leaves the maid out explicitly;
work/judge tests enable her explicitly. Engine and transcript mechanics tests use it too.

Select actors by identity, not position in a vector. Validation tests should start from valid
fixtures and check the intended diagnostic, not merely that some error occurred. Exact cast,
audience, balance and timing assertions belong in controlled fixtures. Assertions about all
current agents should enumerate the applicable agents rather than a historical cast list.

**Shipped worlds are free to change; fixtures are frozen.** Editing a world under
`resources/worlds/` (funds, names, the order of agents, prose, another room or person) should
need no test edits beyond that world's own mock day. Three rules keep it so:

1. **A mechanic's test stands on a fixture world** under `test/fixtures/`, never a shipped one,
   and may assert it literally. Reach for `household.edn` with `household-day.edn` (scenario
   `manor.scenarios.household`: the ruleset, an English house), `visits.edn` (visits, hiring,
   contacts, works, the post), `household-staff.edn` (through `:household` with `:world-file` and
   `:leave-out []`: a household with staff, an appointer, spare servants' rooms and tradesmen),
   `palace-pack.edn` with its day (`manor.scenarios.palace-pack`: a
   setting pack other than England's, no architect and no post office), `hamlet.edn` (a world file
   without the ruleset), `burglary.edn` (physical status) and `hidden.edn` (hidden places and
   things, `manor.scenarios.hidden`). Extend one of these, or add a small
   one, when a test needs something they lack; not one fixture per test. A setting pack's
   behaviour (money wording, name order, clock labels, which mechanics appear) is a mechanic.
2. **Every shipped scenario gets the same generic checks**, from `bundled` in
   `test/manor/scenarios_test.clj` with nothing to write: its whole mock day runs, with no
   forfeits, no judge, steward or adjudication failures, no unexpected pause, no `error:` or
   `rejected:` replies, and a replay equal to the live world.
3. **Anything more a test says about a shipped world is read from its world file or its mock
   day** and compared, never repeated as a literal: no counts of people, names, ids, starting
   amounts, balances, description or aspect wording, or positions in a vector
   (`test/manor/palace_court_test.clj` is the example). A shipped world's own mock day naming its
   ids is accepted: it sits beside the world and fails loudly.

`docs/investigations/test-coupling-audit.md` has what was measured and what was still coupled.

**Templates are free to change too.** A test never quotes a template's wording (a rules
section, a tool's doc, a judge's instructions, a reminder, a phrase under `custody/`): it
checks that the text is present or absent under its condition, by comparing with the template
rendered with the same parameters (`prompts/render`), and that the parameters are filled, by
looking for a value from the world or the test's own data. So rewording a template needs no
test edits.

**Examples in shared templates are setting-neutral.** A template under `resources/prompts/` is
sent to every setting, so its examples name no one and nothing that belongs to one setting: "the
cook", "a carpenter to mend a door", "a rare old vintage", not a butler, a joiner or a bottle of
port, and never a person's name. An example that must be of the setting comes from the pack
(`{{known-as-example}}`, `{{everyday-things}}`, a fragment such as `invitation-examples.md`).
`prompts-test/shared-templates-name-nobody-in-a-shipped-world` fails when a template contains
the name of anyone in a world file under `resources/worlds/`. The architect's templates
(`judges/plan-check.md`, `rules/sections/building.md`, `docs/architect/`) still speak of English
rooms: they are sent only where there is an architect's office.

## Checklist for a new scenario

A household world on the shared ruleset needs much less: a world file, a mock day and a few lines
of scenario (see "A new setting: the palace as the example"). The steps below are for a scenario
with its own rules.

1. Copy `treasure.clj` to `src/manor/scenarios/<name>.clj` and rename the namespace and `:name`.
2. Define `:state` and (optionally) `:space` in `:init`, plus the starting agents.
3. Write role briefs that explain the rules and goals (functions of the world, if they would
   otherwise restate facts from it).
4. For each action: schema, `:valid?` with actionable reasons, `:effect` returning namespaced events
   with deliberate `:visible-to`.
5. A reducer for every event type that changes state, and a `describe` for every visible one.
6. `:observe` that shows only what the agent may know. Check it by eye with `(view "id")`.
7. A mock policy. Add the scenario to `test/manor/scenarios_test.clj` and run `clojure -M:test`.
8. Run offline at the REPL: `(start! :<name> {:llm :mock :offline? true :test? true}) (step! 5) (feed)`.
   Check `(feed 40 "some-agent")` shows nothing it shouldn't. (`:test? true` keeps experiments
   under `test-runs/`; clean up manually after stopping active runs and preserving paid evidence.)
9. Try real models cheaply and briefly: `(start! :<name> {:max-cost 0.20 :max-rounds 10 :test? true})`
   (a few rounds expose most problems; see "Real runs are short by default" in `AGENTS.md`). To
   check something late in the day, start near it with `:start` (see Time) instead of playing up
   to it. Then read
   `transcript.md` in the run directory (written whenever the run pauses or stops), which shows each
   model call with the character's private thoughts when the model returned any (`thoughts:` lines),
   the llm log (`zstdcat test-runs/<id>/llm/*.zst`), or the agent pages in the panel. Look for rejections, forfeits, and confused tool calls, and fix
   docs, briefs and reasons accordingly.

## Common mistakes

- Forgetting `:visible-to`. The event is then hidden from agents (`:operator`), so nobody learns what
  happened.
- Putting randomness or the clock in a reducer: replay diverges.
- Returning functions or Java objects in event `:data`: the log can't be written or read back.
- Tool names with namespaces (`:my/dig`): only the name part is used, so names can collide.
- Hiding a tool with `:available?` when a `:valid?` reason would teach the model where to go.
- Long `:observe` maps: they are sent, at the full input price, on every model call. Move what
  rarely changes to `:reference`, where the provider's cache makes it cheap.
- Something that changes often in a `:brief` function or `:reference`: everything after it is read
  at the full price again.
- `:on-result` events for act bridges without `:actor`.
- Letting the model choose a session or account id for an MCP tool instead of setting it in
  `:bridge-args`.
