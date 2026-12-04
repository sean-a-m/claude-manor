# Events, views and bridges

Events and reducers, visibility, perception, narration, `:observe`, `:reference` and request layout, `:systems`, and bridges (MCP and the pi server). Part of the [scenario authoring guide](../scenario-authoring.md).

## Events and reducers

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
  everyone unconscious, and those who lack the sense (see [Physical status](people-state.md#physical-status-manorcorephysical)); the actor is always kept, and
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

## Narration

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

## `:observe`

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
  them go. See [Space](locations.md#locations-manorcorespace).

Rules: include only what this agent may know: its own holdings, public facts, and things at its
location. This is the fog of war. Never return another agent's private data. Keep it compact; it
is sent on every model call.

## `:reference` and how a request is laid out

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
an aspect; see "[People and traits](people-and-settings.md#people-and-traits)"), then what the scenario's `:special-instructions`
`(fn [world agent-id])` returns (a string or nil). With none of them, the heading is left out. Only
that agent's own prompt shows them, in its turns and speaking turns alike: not other agents, the
interpreter or the judges. They are meant to stay the same for the whole run (they sit in
the cached system message); the hook must be pure like `:reference`.

## `:systems`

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

`services` are those of an action's `:run` (see [`:actions`](actions-and-models.md#actions)): `bridge` and `adjudicate`,
with the run's budget checked before each call and every call recorded, as agent `"system"`
(adjudicators use `:judge-model`, character writers the run's `:model`). `compose-response` is `{:result r}`, or `{:error msg}`
if compose threw, which also records an operator-only `:adjudication/failed`. Compose runs
every round, so it should return nil without calling anything when there's nothing to do.
Everything it produced must reach the world through tick's events: replay never composes.

Travellers still exist while in transit; systems that iterate agents (upkeep, wages) include them
unless you filter on `(:travel agent)`.

## `:bridges`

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

### MCP bridges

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

### The pi MCP server

`mcp-servers/pi/server.mjs` (Node, no dependencies) has one tool, `send_message {session,
message}`. Each session is a long-lived `pi --mode rpc` process with its own workspace
(`<run-dir>/pi/<session>/`, also its working directory) and a persisted conversation. Its
settings are environment variables (documented at the top of the file): `PI_MCP_COMMAND` (for
example a sandbox wrapper), `PI_MCP_MODEL` (default `deepseek/deepseek-v4.1-flash-1017` via
OpenRouter), `PI_MCP_TOOLS` (pi tools allowed; default none), `PI_MCP_ISOLATED` (default on: no
extensions, skills, context files or MCP inside pi), `PI_MCP_SYSTEM_PROMPT`, timeouts and limits.
