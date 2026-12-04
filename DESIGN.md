# Design

How the engine works and where each kind of thing lives. Read it to answer a question about the
whole engine, such as "every event", "every action" or "everything a character sees", then go to
the one file it names. The file-by-file map is the Layout section of `AGENTS.md`; the scenario
contract is `docs/scenario-authoring.md`.

A function is written here as `alias/name`, where the alias is the last part of its namespace's
name: `resolve/execute!` is `manor.engine.resolve/execute!`, `w/` is `manor.world`, `a/` is
`manor.actions`. Where two namespaces end the same way, more of the name is given
(`items.work/judge-view` is `manor.core.items.work/judge-view`).

## 1. What it is

manor is a turn-based multi-agent simulation engine in Clojure. LLM agents hold roles in a world
whose hard state is owned by the engine:

- **Event sourcing.** The world is a pure value changed only by events. `run/emit!` stamps each
  event and applies it through the reducers (`w/apply-event`); `runs/<id>/events.edn` is the
  truth, and replaying it reproduces the world exactly. An imperative shell (`manor.engine` and
  `manor.engine.*`) runs rounds, calls models and bridges, and persists.
- **Agents propose, code decides.** An agent acts only by calling tools. Each tool is an action
  (data, `manor.actions`); the engine decodes and checks the call, then applies its effect as
  events.
- **Narrative is derived from state.** Every event type describes itself as a line of text
  (`narrate/describe`); agents read those lines. Nothing an agent writes feeds back into state
  except through an action's checked events.
- **Private information is enforced per event.** Every event carries its audience
  (`:visible-to`). A prompt is built only from the agent's own view (`prompt/agent-view`) and the
  events visible to it; the full world never enters a prompt. Hidden places and things are
  removed from everything a person is shown unless they know of them (section 6).
- **Bridges to the real world.** Anything outside the simulation (a weather API, an MCP server
  such as a private pi instance) is reached only through a bridge the engine runs
  (`manor.io.bridge`, `manor.io.mcp`). Results are recorded as events, so replay never calls
  out.
- **No game master in the world.** Nothing in the simulation stands for the operator. Manual
  changes are operator commands: data in `manor.engine.commands`, each with a doc, an argument
  schema and an events function, run between rounds by `engine/command!` (a scenario adds its
  own in `:commands`). Automatic changes are engine systems, judges and decision models.

Models are called in the OpenAI chat format behind the `LLM` protocol (`manor.io.llm`); a router
picks the client by the model id (`manor.io.clients`: OpenRouter, Anthropic direct, or pi's model
layer). The engine builds every prompt from scratch each turn and keeps no chat sessions, so it
alone decides what a model sees, and context and cost stay bounded. Closed questions go to a
decision model (`manor.io.decisions`), which answers with typed values instead of text.

## 2. The round

A run is the map `engine/start-run` builds: the world and event list (atoms), the scenario, the
options, the installed actions, the model clients and a single-thread executor. Rounds and
operator commands are both submitted to that executor, so a command always lands between rounds
and only one thread ever writes. `round/run-round!` runs one round:

```
round/run-round!
  :round/started
  pre-turn phase, in order:
    jobs ending this round are found (before releases, so a worker still holds a job)
    travellers due arrive                        space/arrivals
    occupations due end; the knocked out come to occupation/releases, physical.changes/comings-to
    the scenario's :hibernate puts people out of play or wakes them  occupation/hibernations
    tidy judge on containers changed last round  work/run-tidy!
    jobs ending are judged and applied           work/finish-jobs!
    the steward                                  work/run-steward!
    the recent weather, once a game day
    act-bridges the operator approved
    world systems (:systems; each may call a bridge or compose services first, then :tick)
    place reviews                                work/run-place-reviews!
  judges/flush-observers!   (the pre-turn phase's events)
  calendar entries now due marked reviewed
  turns: for each agent id in the schedule, if due now:   seat/activate  (section 3)
         then one trailing pass for agents who became due during the round
         (only with the default schedule)
  :round/ended
  judges/flush-observers!
  pause conditions: cost limit, max rounds, :pause-when, requests, nobody active
```

The schedule is `:round-robin` (active agents in spawn order) or a function of the world giving a
flat vector of agent ids. An agent is due when active, not travelling, conscious, and not busy
unless its occupation was interrupted. Turns are strictly one at a time: each action is applied
at once and the next agent sees its result. There are no simultaneous turns.

The world's lock (`(locking (:world run) ...)`) appears in exactly two places: `run/emit!`, and
`scene/snapshot` in `manor.tools.scene`, so the web panel reads a matching world and event list.
Nothing else needs it, since nothing else writes. Read-only model calls may run in futures on a
snapshot (`work/finish-jobs!` judges independent jobs concurrently, `work/run-tidy!` tidies
places concurrently); their records and events are applied afterwards on the round thread, in
order.

An occupation (`manor.core.occupation`) makes an agent busy until a round: asleep, reading, at
work. A busy agent or a traveller skips turns at no model cost and is freed at the start of the
round named. Someone present may `rouse` them, which marks the occupation interrupted; the agent
then takes turns again, and what its calls do to the occupation is the turn mode's occupation
policy (section 3). Hibernation is an occupation with no end time (`:hibernating? true`), put on
people nobody needs by the scenario's `:hibernate` and lifted when someone comes near.

Time: every world has a clock (`{:start .. :minutes-per-round ..}`, `manor.clock`). Rounds are the
engine's unit; prompts and the panel show times, never round numbers.

## 3. The turn

`seat/activate` runs one agent's turn. A model seat on the `:tools` interface gets a fresh prompt
(`prompt/agent-messages`) and its tools, and `turn/run-calls` loops over model calls; on the
`:plain` interface `plain/run-turn` sends the prompt without tools and an interpreter model makes
the character's text into tool calls. A human seat (`:controller :human`) waits for input from
`engine/act!` (`turn/human-calls`). All three hand every call to `turn/handle-call`, so nothing
below the turn knows which it was. A turn ends at its first accepted turn-ending action; with
none by the step limit it is forfeited (`:action/forfeited`). An agent with no turn-ending action
yet is reminded after its second call and before its last.

Every turn runs in one of four **turn modes**, data in `turn/modes`. A mode gives the step limit
(model calls allowed), the handoffs it may run (other people's calls within it) and its
occupation policy:

| Mode | What it is | Max steps | Handoffs | Occupation policy |
|---|---|---|---|---|
| `:turn` | an agent's own turn (`:tools`, `:plain` or human) | the run's `:max-steps` | `:converse`, `:react` | `:end-on-action` |
| `:speaking` | one line in a conversation | 10 | `:react` | `:preserve` |
| `:answer` | a short answer to an asking (`ask-along`) | 3 | none | `:preserve` |
| `:reaction-turn` | an answer to an asking that has a `:turn` (a walker's stopper) | the run's `:max-steps` | none | `:end-on-final` |

The occupation policies (`resolve/apply-occupation-policy!`) say what a call does to an
interrupted occupation:

- `:end-on-action`: any accepted action ends it, unless it is `carry-on` or the action has
  `:leaves-occupation? true`; a forfeited turn resumes it.
- `:end-on-final`: free actions leave it set aside; the accepted turn-ending action ends it, with
  the same exceptions; a forfeit resumes it.
- `:preserve`: nothing touches it.

A **handoff** is a call that runs other people's model calls inside the caller's turn. There are
two kinds, and nesting stops after two levels:

```
:turn  (seat/activate, seat/turn-call-opts)
 ├─ converse  ─▶ talk/run-conversation!
 │                └─ each line: :speaking  (talk: speaking-turn!, round-robin, 2 passes + last word)
 │                     └─ an action with :react ─▶ ask/run-reactions! ─▶ :answer
 └─ an action with :react ─▶ ask/run-reactions!
                    ├─ :answer          an asking without :turn (ask-along's come-along)
                    └─ :reaction-turn   an asking with :turn (a stopped walk or travel:
                                        let-pass, or stop-them and a turn of the stopper's own)
```

- **A conversation** (`converse`, kind `:converse`) is run by `talk/run-conversation!`: it draws
  in up to three people present (`conversation/max-others`), then gives each a speaking turn in
  order, the initiator first, for two passes (`conversation/passes`) and the initiator's last
  word. Each line is a short model call by the speaker in `:speaking` mode; it uses nobody's turn
  and touches nobody's occupation. The lines are ordinary events heard by everyone present, each
  tagged with the conversation's id. When it ends, relations and knowledge are judged once over
  the whole conversation, and the initiator gets a summary as the tool reply and carries on.
- **Reactions** (`:react` on any action) are run by `ask/run-reactions!` after the call succeeds:
  the action's `:react` names the people who answer (askings), each answers at once in a short
  call of their own with only the tools the asking gives, and `:react` is asked again about the
  events the answers made, until it names nobody. An asking with a `:turn` is answered as a
  `:reaction-turn` from its first call: once its `:begun?` test holds, the asked person has their
  ordinary tools too, without the handoffs. `ask-along` (custody) and the stopper of a `walk` or
  `travel` are the two users. `turn/offers?` keeps an action marked `:handoff :react` out of a
  mode that allows no `:react` handoff, since its whole point is the answers.

## 4. An action's life

An action is a map. Its spec, with every key, is the docstring of `manor.actions` in
`src/manor/actions.clj`, checked by `a/spec-schema`; that docstring is the source of truth. In
summary:

- `:name`, `:doc`, `:args` (a malli schema), `:roles`, and optionally `:needs` (a capability of the
  agent's position), `:available?` (offer it only when true), `:valid?` (nil or a reason),
  `:admission` (an adjudicator asked before anything happens), `:per-turn` and `:limit-key`
  (accepted uses per turn, shared by actions with the same key: `say` and `whisper` share one).
- `:kind` is one of four: `:final` (the default; ends the turn), `:free` (doesn't), `:act` (a
  real-world bridge with side effects: it ends the turn and becomes a request the operator
  approves; it runs at the start of a later round), `:converse` (a conversation, section 3).
- What it does: `:effect (fn [world actor args]) => [events]` for a pure action, or
  `:run (fn [world actor args services]) => {:events [..] :result r}` for one that calls out.
  The services (`resolve/services`) are `:bridge`, `:adjudicate`, `:decide` (the decision
  model), `:judge-job` (the scene judge, section 6), `:recent`, `:events` and `:world` (the live
  world after a model call, to check again). An action may keep an `:effect` beside its `:run`
  for its plain outcome (`walk`, `travel`). The `:bridge` or `:adjudicate` shorthand, with
  `:on-result`, is a `:run` that calls one bridge or adjudicator, written as data.
- `:react` names who answers the call within the turn; `:handoff :react` marks an action whose
  whole point is those answers.
- `:ends-turn? (fn [world actor args result events])` decides per call, after it ran, whether it
  ends the turn (`travel`: only once the journey has started); without it, `:kind` decides.
- `:reply` makes the tool reply from the world after the call: `(fn [world actor args])` for an
  `:effect` action, `(fn [world actor args outcome])` for one with `:run`, `:react` or the
  shorthand, `outcome` being `{:result r :events [..]}`. Without it the reply is the result as
  JSON, or `ok` (free) or `done` (turn-ending).

A tool call goes one way, through `turn/handle-call`:

1. Unknown tool: `error:`. Arguments decoded (`a/decode-args`: snake and camel case tolerated,
   unknown keys dropped, closed schema checked): `error:` if malformed. A spent `:per-turn` limit:
   `rejected:`.
2. A `:converse` call goes to the turn's conversation handoff. Any other goes to
   `resolve/execute!`, which:
   1. checks it against the live world (`a/check`: its `:valid?`, first on the world as the actor
      knows it, then on the world as it is) and asks its `:admission`; a failure is
      `rejected: <reason>`, and nothing has happened;
   2. applies the occupation policy for the call (a turn-ending call as `:turn-ending`, any other
      as `:action`);
   3. carries it out: an `:act` becomes a `:bridge/requested`; a `:run` is called with the
      services; the shorthand calls its bridge or adjudicator, then `:on-result`; otherwise the
      `:effect`. The events are emitted (actor filled in), and hibernators someone walked in on
      wake. A `:run` that throws is a failed enquiry: an `:adjudication/failed` system event and
      an `error:` reply;
   4. runs the post-commit observers (`judges/flush-observers!`);
   5. if the action has `:react` and the mode allows it, has those people answer
      (`ask/run-reactions!`), then flushes the observers again;
   6. decides whether the call ends the turn (`:ends-turn?`, or the kind), applying the policy's
      `:turn-ending` moment when that was decided only now;
   7. makes the reply (`:reply`, or the default). A turn-ending call's reply is made before the
      observers run, unless others then answered it.
3. A call that ended the turn goes into the turn state's `:finals`, and the turn is over.

`rejected:` means the call was understood and refused (a failed check, admission or limit); the
model is told why and may try again. `error:` is only for malformed arguments, an unknown tool
and a failed enquiry.

## 5. Events

An event is a map: `{:id :round :type :actor :data :visible-to}`. `:id` and `:round` are stamped
by `w/stamp`. Each event type's reducer (`w/apply-event`, a multimethod on `:type`) lives beside
the code that makes it; reducers are pure (no randomness, clock or I/O), so replay is exact. An
event type with no reducer is informational.

**`run/emit!`** is the only way the world changes. Holding the world's lock, for each event it
fixes the recorded audience (`audience/perceivable`), stamps it, applies it (`w/apply-stamped`),
appends it to the event list and to `events.edn`, and notifies listeners (the panel). If the world
has hidden things, it then emits the `:knowledge/learned` events the change made due
(`knowledge/due-learned`: whoever is now in a hidden place or holds a hidden thing). It writes the
live map to `map.edn` when the space, items or calendar changed.

**Visibility and audience** (`manor.core.audience`) are two stages:

1. Recorded visibility, settled once at `emit!`. The constructor gives `:visible-to`: `:all`, a set
   of ids, `:operator` (the default, so a forgotten audience leaks nothing) or `:system` (never in
   any prompt). A set loses those who couldn't perceive the event: the unconscious, and those
   lacking the sense its type is perceived by (`w/perceived-by`), except the people it was done to
   (`w/done-to`) and the actor. The stored audience is what replay and prompts read
   (`w/visible-to?`).
2. Attending now (`audience/attending?`, `audience/took-in?`, `audience/onlookers`): of that
   recorded audience, who is in a state to take something in when a judge or decision model asks:
   active, conscious, not asleep, not hibernating. A sleeper's prompt still shows what happened in
   their room, but nobody asks whether they noticed it.

Code that asks whether someone heard, saw or read something asks `manor.core.audience` rather than
repeating the checks.

**Subjects.** `knowledge/subjects` (a multimethod on `:type`) gives the places and things an event
names, as typed keys (`[:location id]`, `[:item id]`). Each event type that names one declares
its method beside its reducer, so what an event involves is read from one place and never
guessed from its data.

**Narration.** `narrate/describe` turns an event into a line, given `names`, the display names
built by `narrate/names` from the world as the reader knows it. Events hold ids, and a line names
people, places and things by looking those ids up, so a hidden thing the reader doesn't know of
reads as a neutral phrase ("somewhere you don't know of"), never its name or id. `manor.recent`
picks the window of events a person saw and narrates it, for prompts and for judges.

**The post-commit observer cursor.** Observers are checks that react to committed events: the
knowledge checks (did someone hear, read or see something that tells them of a hidden thing,
`judges/check-events-knowledge!`). They can't run inside `emit!`, which holds the lock, so they
run from a cursor. The run keeps `:observed-through`, the count of events observed;
`judges/flush-observers!` takes the events past it, moves the cursor to the end first, then runs
the observers on them. So every event is observed exactly once: what an observer emits is left to
the next flush, and nothing is missed or seen twice. It is called outside the lock at the engine's
clean boundaries:

- in `resolve/execute!`, after the call's events and again after its reactions;
- in `judges/apply-job!`, after a judged job or act is applied;
- in `round/run-round!`, after each turn, after the pre-turn phase and after `:round/ended`;
- in `engine/command!`, after an operator command.

A run's starting events, and a loaded or branched run's history, are never observed: the cursor
starts at the event count. Conversation lines (tagged with a conversation id) are skipped by the
flush and judged once, with the whole conversation, by `judges/check-conversation-knowledge!`.

## 6. Judges, decision models and hidden knowledge

A **judge** is a narrow checked model call: the engine asks one question with one tool, checks the
answer's structure, and sends a bad answer back with the reason, up to `judges/max-attempts`
attempts in all, with a safe failure after that. `manor.engine.judges` makes the calls; the domain
namespaces own the prompts and the checks (`manor.judging.*`, and a feature's own judge beside
it). Code checks only structure; when what a text says matters, a model judges it.

**The scene judge** decides what work on things did: a timed job ending (`work/finish-jobs!`) and
an immediate judged act (`act-on`, `take-hold`, a carried `put-down`, through the `:judge-job`
service) go through one path:

1. `judges/prepare-job`, read-only on a world snapshot and safe in a future: whether the worker
   came on a hidden thing (`judges/ask-uncovered`, a decision model), then the scene judge
   (`judges/ask-judge`) on the world in which they know it, with a made-things review when needed.
   Every call's records are deferred.
2. `judges/apply-job!`, on the round's or the turn's thread: what was uncovered, the deferred
   records, the outcome's events made on the live world, the relations the verdict shifts
   (`judges/update-work-relations!`), the observers, and for a timed job the scenario's
   `:after-job` hooks.

Any step added before or after the scene judge is written once there.

**The judge view.** Everything the scene judge is shown is built once by `items.work/judge-view`
from the worker's projected world (`knowledge/world-for`): the place, what lies between it and
others, the focus, what is carried, the people and containers present, the judged things, recent
lines and the weather. `judging.scene/judge-request` reads only that view, so no hidden thing the
worker doesn't know of can reach the judge. The made-things review reads the worker's projection
too; the place reviewer works on `place-review/public-world`, which conceals every hidden subject
but the place reviewed.

**Adjudicators** are a scenario's own checked questions (`:adjudicators`, a task key each), asked by
`judges/adjudicate`: for an action's `:admission`, its `:adjudicate` shorthand, or the
`:adjudicate` service inside a `:run`. The parser shared by them is `manor.adjudication`. Other
judges are the tidy judge, the steward, the place reviewer and the weather summary writer.

**The decision model** (`:decision-model`, `manor.io.decisions`) answers closed questions about a
state with typed values (yes/no probabilities, a choice, a score). It is asked through
`models/decide!` (or `models/decide-deferred!` inside a future): what stops a walker
(`manor.judging.traversal`), relation shifts (`manor.judging.relations`), whether something heard,
read, seen or worked on disclosed a hidden thing (`manor.judging.knowledge`), and a `:run`'s
`:decide` service.

**Hidden knowledge** (`manor.knowledge`). A hidden place or thing is a subject in the world's
`:hidden` table, at a revision (the id of the event that hid it); a person knows it when their row
in `:known` holds that revision. `knowledge/world-for` is the world as one person knows it: every
hidden subject they don't know is removed (`knowledge/conceal`, a method per kind of subject) and
recorded under `:concealed`. Prompts, tool descriptions, the tools offered, narration and judge
views are all built from that projection, so hiding is enforced in one function rather than at
each reader. The operator (or no person) gets the world as it is.

## 7. The world value

The world is one map. Its top-level keys, and the namespace whose reducers write each:

| Key | What it holds | Owner |
|---|---|---|
| `:round` | the current round | `manor.world` (`:round/started`) |
| `:seq` | the id of the last event applied | `manor.world` (`w/apply-stamped`) |
| `:scenario`, `:seed` | the scenario's key and the run's seed | `manor.world` (`:world/initialized`) |
| `:clock` | `{:start :minutes-per-round ...}` | `manor.world` (`:world/initialized`); `manor.clock` reads it |
| `:state` | the scenario's state: everything a mechanic keeps that isn't one of these keys (see below) | `manor.world` sets it; each mechanic's reducers update their own key in it |
| `:agents` | id → person: role, name, `:status`, `:location`, `:busy`, `:travel`, `:notes`, and what core mechanics keep on a person (`:physical`, `:inner`, `:relations`, `:goals`, `:journal`, `:custodian`, ...) | `manor.world` (spawn, retire, occupation, notes); `manor.core.*` (space, physical, inner, relations, goals, journal, custody, conversation, items) |
| `:space` | `:locations`, `:routes` and `:between` (what lies between two places) | `manor.core.space`, `manor.core.between` |
| `:items` | id → item | `manor.core.items.events`; also `manor.core.items.work`, `manor.features.works` |
| `:items-gone` | id → the fate of a thing that no longer exists, so it can still be named | `manor.core.items.events` |
| `:item-jobs` | id → timed work in progress on things | `manor.core.items.events` |
| `:items-dirty` | the containers whose contents changed, for the tidy judge | `manor.core.items.events` |
| `:items-steward-day` | the day the steward last ran | `manor.core.items.events` |
| `:places-reviewed-through` | the event up to which changes to places were reviewed (the place reviewer) | `manor.core.items.events` |
| `:hidden`, `:known` | hidden subjects and their revisions; who knows which | `manor.knowledge` |
| `:concealed` | in a projection only: the subjects `knowledge/world-for` removed | `manor.knowledge` |
| `:calendar` | the in-world schedule, when the scenario has one | `manor.core.calendar` |
| `:weather-summary-day` | the day the recent weather was last summarised | `manor.weather` |
| `:pending-bridges` | act-bridge requests awaiting or approved by the operator | `manor.world` |
| `:pause-requests` | reasons the run asked to pause | `manor.world` |
| `:usage` | per-caller model and bridge usage and cost | `manor.world` (`:llm/usage`) |

Keys appear when first written: a new world has `:round :seq :agents :space :state
:pending-bridges :pause-requests :usage` (`w/new-world`); the items keys exist only in a world
with items, `:hidden` and `:known` only once something is hidden or learned.

Under `:state`, the household ruleset's starting state (`manor.ruleset.init`) and the features
keep, among others: `:setting-pack` (the setting pack, `manor.settings`), `:positions`, `:posts`,
`:bedrooms` and `:routines` (`manor.core.positions`), `:accounts` (`manor.core.payments` and the
features that spend), `:plans` and `:works` (`manor.features.building`), `:visits`
(`manor.features.visits`), `:contacts` (`manor.features.contacts`), `:orders` and `:couriers`
(`manor.features.deliveries`), `:quotes` (`manor.features.shop`), `:purchases`
(`manor.core.purchases`) and `:reputations` (`manor.features.hiring`). An example scenario keeps
its own keys there (`manor.scenarios.village`). To find who owns a `:state` key, grep for
`[:state :<key>` in the reducers.

## 8. Namespace tiers

Namespaces are in tiers, lowest first: base (`manor/*.clj`, `io/`), core, judging, features,
assembly (`engine/`, `ruleset/`) and entry (`scenarios/`, `tools/`, `main`). A namespace requires
only its own tier and those below, the engine names no feature (features reach it only through
the scenario map, which `ruleset/scenario` assembles), and engine and ruleset never require each
other. The rules and their reasons are in `AGENTS.md`, "Namespace tiers"; the file-by-file map is
its Layout section. `test/manor/tiers_test.clj` is the definition and checks it in seconds.

## 9. Interfaces and audiences

An agent acts through `:tools` (tool calls) or `:plain` (plain text, which an interpreter model
makes into tool calls, `manor.engine.plain`), per run or per agent; human seats always use
`:tools`. Model-facing text lives in templates under `resources/prompts/`, rendered per world by
`manor.prompts`, and a setting pack may override them. Text a model reads has three audiences:
`:tools` (the templates at their own paths), `:plain` (`resources/prompts/plain/`) and the
interpreter (`resources/prompts/interpreter/`). A template at the same path under `plain/` or
`interpreter/` shadows the original for that audience (`prompts/for-audience`), so a change to how
an action or rule works is made in all of them together. `docs/prompts.md` catalogues every
template: its purpose, who renders it and its parameters.

## 10. Structural tests

These keep the contracts above honest without reading the code, and each runs in seconds
(`clojure -M:test -n <namespace>`):

- `manor.tiers-test` (`test/manor/tiers_test.clj`): every namespace has a tier and requires only
  downward; engine and ruleset stay apart.
- `manor.events-test` (`test/manor/events_test.clj`): every event someone may read has a
  narration, and every sight that names a place or thing declares its subjects.
- `manor.actions-spec-test` (`test/manor/actions_spec_test.clj`): every installed action of every
  bundled scenario, and the speaking and answer tools, fit `a/spec-schema`.
- `manor.observers-test` (`test/manor/observers_test.clj`): every event is observed once, across a
  call and its reactions, a job ending and the round, an operator command, and never again after a
  load.
- Replay: the scenario tests (`test/manor/scenarios_test.clj`, a whole mock day of every bundled
  scenario) and many mechanic tests check that `w/replay` of the stored events equals the live
  world.

## 11. Persistence, runs and the operator

- `runs/<id>/events.edn` is the truth; loading a run is replaying it (`engine/load-run`), and
  branching copies its events up to the end of a round (`engine/branch-run`). The llm log
  (`runs/<id>/llm/`, zstd parts per game day, `manor.io.store`) holds every prompt and response as
  a debug record that nothing replays; `transcript.md` is written from both whenever a run pauses
  or stops (`manor.io.transcript`).
- A scenario's starting world can be an EDN world file (`manor.core.worldfile`); a run keeps a
  copy (`world-start.edn`) and writes its live map to `map.edn`. Replay never reads world files.
- Runs with `:test? true` go to `test-runs/`.
- Run control (`manor.engine`): step, auto with an optional delay, pause, stop. A run pauses on an
  error, its cost limit, max rounds, the scenario's `:pause-when` or an empty world.
- The operator works through the REPL (`dev/user.clj`) and a minimal web panel
  (`manor.tools.web`): operator commands, approvals of act-bridges, and input for human seats.

## 12. Where to read next

- `docs/scenario-authoring.md`: the scenario contract and every built mechanic, as an index to
  topic references.
- `docs/prompts.md`: the prompt templates.
- `docs/roadmap.md`: what's left, and known issues.
- `README-FOR-AGENTS.md`: quick start, options and commands.
- `AGENTS.md`: the project's rules, the file layout and the namespace tiers.
