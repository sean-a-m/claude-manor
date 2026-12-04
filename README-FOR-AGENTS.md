# README FOR AGENTS - NIGH UNREADABLE FOR HUMANS

A turn-based multi-agent simulation engine in Clojure. LLM agents play roles under rules enforced
in code; the engine owns all state, private information, and access to the real world.

| Doc | |
|---|---|
| [AGENTS.md](AGENTS.md) | orientation for agents (and people) picking up the project |
| [DESIGN.md](DESIGN.md) | architecture and decisions |
| [docs/scenario-authoring.md](docs/scenario-authoring.md) | how to write a scenario |
| [docs/roadmap.md](docs/roadmap.md) | what's left, and known issues |

Bundled scenarios: `village` (economy, weather bridge, locations), `treasure` (small
example), `quiz` (each contestant has a private, persistent pi assistant reached over MCP) and
`claudeworth` (an Edwardian household with a housemaid, cook and scullery maid, plus a village
architect, general store and butcher: half-hour turns, sleep and pastimes, items to carry, inspect,
put away and work on, plans and rooms built over a delay; the architect is a babashka MCP server;
its world is `resources/worlds/claudeworth.edn`). Work on items
changes their aspects (and the room's) when it ends, through a separate judge model call, which may also use up
consumables (food, fuel) and make things from them, and rewrite a description work made plainly false; after
a works job, a place reviewer rewrites the place's description, detail and aspects where they no longer hold
(the operator can ask for one with the `review-place` command; see docs/archived/descriptions-design.md). The kitchen has a pantry
with container shelves and a scullery; the cook and scullery maid sleep in the upstairs servants'
quarters. Mr Briggs at the general store and Mr Hobbs at the butcher's check requested portable
goods with an adjudicator grounded in their own shop's profile and offer firm quotes, a whole
shopping list in one `quote-goods`; the buyer accepts any number of them with one `buy {quote-ids}`. Anyone may sell, at an open shop or from a thing with a `for-sale` aspect where they are (a caller's basket), the money for the latter going to their purse; someone sent for to sell arrives with their goods as a `for-sale` aspect on what they brought, and the recommendation judge may give a new contact a purse (docs/archived/selling-design.md). There is no fixed catalogue or bulk delivery. Claudeworth money
uses old pence internally (£1 = 240d), shown as pounds, shillings and pence. Start a fresh run:
old Claudeworth runs are not compatible with this store/currency change.

`lodge` is Ashby Lodge: a widow, her cook-general and the shopkeeper across the street,
on the same household, containers with stock, shop and work-judge mechanics. All places are a free walk apart;
the maid's room is vacant. Its rolled cast lives in `resources/worlds/lodge.edn`, with a free
scripted day in `lodge-day.edn`. There is no architect or building business; hiring comes later.

`palace` is the Palace of Gathered Fragrance, a skeleton in the Qing imperial palace of the 1780s
on the same ruleset with its own setting pack (`resources/settings/qing-palace/`: taels and cash,
names family name first, palace positions): a consort, a noble lady, a chief eunuch, a maid and a
stall keeper beyond the gate. Hand-written placeholder personas in `resources/worlds/palace.edn`,
a free scripted day in `palace-day.edn`. No architect and no post office.

`palace-court` is the same setting written for intrigue with content only (no mechanics of its
own): the rival Palaces of Jade Splendour and Cloud Brocade, twelve people with conflicting
goals, old grudges, secrets and the things that prove them (some of them hidden: a closed
room with a maid hiding in it, a letter, a consort's pills), a store and charcoal both palaces
want, and dated occasions (a chrysanthemum viewing, an audit, a promotion) on the calendar.
Nothing decides those occasions' outcomes for the off-stage Noble Consort yet (roadmap B38). `resources/worlds/palace-court.edn`, a free
scripted day in `palace-court-day.edn`, a $0.50 default cost cap. Not yet run with a real model;
the baseline it is to be compared with is `docs/investigations/palace-baseline-run-review.md`.

```sh
clojure -M:run palace-court --mock --offline --test --port 8091
```

The Claudeworth worlds, `lodge`, `palace` and `palace-court` have outdoor weather (`:meta :weather`,
docs/archived/weather-design.md): one line of the hour's weather from a committed analog year of real data
(`resources/weather/northants-1950.edn` for the English worlds, `beijing-1953.edn` for the palaces),
in the pack's units (Fahrenheit and inches in England; words only for temperature, cun and fen for
snow, in the palace), under `# Now:` in agent requests and in the scene judge's, with a
"Lately" line a judge-model call writes once a game day (a fixed placeholder in mock runs).
`village`, `treasure` and `quiz` have none.

## MCP bridges

Agents can reach MCP servers through in-game actions: the engine is the MCP client, and each
scenario names the exact tools its actions may call. `mcp-servers/pi/server.mjs` exposes pi as an
MCP tool: one persistent pi session per agent. The safety settings live in that server (which
command starts pi, model, allowed pi tools). Put machine-specific settings, such as a sandboxed pi
command, in `config/mcp.edn` (copy `config/mcp.example.edn`).

```sh
clojure -M:run quiz --max-cost 0.20       # contestants consult their pi assistants
clojure -M:run quiz --mock --offline      # free: scripted contestants, stub assistant
```

See "MCP bridges" in [docs/reference/events-views-and-bridges.md](docs/reference/events-views-and-bridges.md#mcp-bridges).

## Requirements

- Clojure CLI (1.12+) and a JDK
- Node.js and pi for the pi MCP server (the `quiz` scenario and the tests)
- Babashka for the architect MCP server (the `claudeworth` scenario and its tests). The server is
  started lazily per run; without babashka, run Claudeworth with `--offline` for the stub.
  Babashka also runs the people server, which `roll-cast!` uses (and its tests).
- An OpenRouter key in `MANOR_OPENROUTER_API_KEY` for real runs, and an Anthropic key in
  `MANOR_ANTHROPIC_API_KEY` for runs that name `anthropic-direct/...` models (see Models), with
  `MANOR_ANTHROPIC_WORKSPACE_ID` if that key isn't scoped to a workspace. Manor
  reads no other key: it doesn't fall back to `OPENROUTER_API_KEY`, `ANTHROPIC_API_KEY` or pi's
  `~/.pi/agent/auth.json`, so its runs can have their own guardrails and budget. A key is needed
  only when a call uses its API. Mock runs need no key. The pi MCP server runs `pi`, which
  uses pi's own credentials.

## Quick start

Free and offline (scripted agents, synthetic weather, stub architect):

```sh
clojure -M:run treasure --mock
clojure -M:run village --mock --offline
clojure -M:run claudeworth --mock --offline   # the scripted Claudeworth day
clojure -M:run lodge --mock --offline --test # a free day: open the panel, Auto 48 rounds
# open http://localhost:8080
```

With real models (default `deepseek/deepseek-v4.1-flash-1017`, about $0.002 per agent per round) and
real historical weather:

```sh
clojure -M:run village --max-cost 0.50
clojure -M:run village --model openai/gpt-5-mini
clojure -M:run --load smoke-llm            # reopen a saved run
clojure -M:run claudeworth --no-address --max-cost 0.20   # no forms of address in any prompt
```

For a short real feature check:

```sh
clojure -M:run lodge --max-rounds 6 --test
```

Open the panel and click **Auto**. Lodge starts at 08:00 with the vacancy already pressing,
and defaults to a $0.10 cost cap. Three characters for six rounds should take roughly 1–2 minutes
and cost about $0.04–$0.08 including modest conversation/judging; this is an estimate, not a
measured real run. Read `test-runs/<id>/transcript.md` afterwards and keep the paid run by moving
its directory to `old-test-runs/<descriptive-name>` before any manual cleanup. Use `--port N` if
8080 is occupied; never send commands to an unrelated panel.

Claudeworth's architect draws schemes with `draw-plans {for rooms}`: up to six new rooms in
building order, each priced and commissioned separately. Later rooms can join earlier ones by
name and must wait for them to be built. A light judge checks the scheme before drafting,
returning only a verdict and an optional refusal reason; it uses the run's normal judge model
and reasoning effort (default `low`), with no separate reasoning output field.

The architect bridge is an MCP server: with `--offline` the engine uses a stub with the
same three tools. Use `:llm :mock` as well for a free scripted check, including the judge.
`:build-rounds` (a run option, REPL only)
shortens the build delay, and `:start` moves the clock:

```clojure
(start! :claudeworth {:test? true :offline? true :build-rounds 4})  ; a room within a few rounds
(start! :claudeworth {:test? true :start "1904-10-15T21:00"})      ; begin at bedtime
```

From the REPL (`clj -M:dev`):

```clojure
(start! :village {:llm :mock :offline? true})   ; or (start!) for real models
(serve!)                ; control panel
(step!) (step! 5) (auto!) (pause!)
(feed) (feed 40 "ana")  ; events, optionally as one agent sees them
(view "ana") (last-prompt "ana")
(spawn! {:role :farmer :name "Eva" :controller :human :location "market"})
(place! "eva" "square")
(change-post! "nellie" :cook)   ; a new position: brief and tools follow (worlds with positions)
(act! "eva" :plant {:grain 3})
(approve! "req-63")
(commands)                                        ; every operator command of this run, with its doc
(command! :open-route {:from "square" :to "farm" :travel 1})   ; run any of them
(branch! 3)
(transcript!)           ; rewrite <run-dir>/transcript.md now
(transcript! "claudeworth-20261015-101500" {:test? true})   ; any saved run, e.g. an old one
(roll-cast! "worlds/claudeworth.edn")                 ; fresh traits + LLM circumstances/prose; $0.20 cap
(roll-cast! "test-runs/x/claudeworth.edn" {:llm :mock})   ; free, with the mock polish
```

**Operator commands** are data (`manor.engine.commands`): each has a `:name`, a short `:doc`, a
malli `:args` schema and an `:events` function of the world and the arguments, like an action with
no actor. `(engine/command! run :name args)` runs one between rounds; `args` (a map or a JSON
string) are decoded and checked as an action's are, and a refusal comes back through the future
with its reason, changing nothing. Its events are marked `:actor "operator"`. The built-in ones are
`spawn` (refused at the scenario's `:limits :max-agents`), `retire`, `update-agent`, `place`,
`change-post`, `afflict`, `add-calendar-entry`, `update-calendar-entry` and
`cancel-calendar-entry` (with a calendar), `add-location`, `open-route`, `close-route`,
`review-place` (where places are reviewed), `approve` and `deny` (bridge requests); a scenario's
`:commands` add more (visits: `schedule-visit`, `cancel-visit`). `engine/commands` lists them and
`engine/command-tools` gives them as tools (doc and JSON-schema arguments), for a model acting as
operator one day. The REPL helpers above and the panel's **Operator** form (any command, its
arguments as JSON) go through them; `engine/spawn!`, `place!` and the like are shorthands.

Scenarios may opt into an in-world calendar with `:calendar {:lookahead-days 30}`.
Known arrangements appear after the view, before the records, in turns and conversations; an entry is
marked reviewed when its time comes, which is not proof the occasion occurred and changes no
money or presence by itself. In such a scenario the operator can use:

```clojure
(add-calendar-entry! {:id "visit" :at "1904-10-21T14:00"
                      :description "Mr Smith is expected." :visible-to #{"hale"}})
(update-calendar-entry! "visit" {:at "1904-10-22T14:00"})
(cancel-calendar-entry! "visit")
```

Audience values are character IDs; omitted visibility means operator-only. See [the calendar contract](docs/reference/time-weather-calendar.md#calendar-manorcorecalendar)
for startup review, lifecycle and world-file export limitations. New `claudeworth` and
`claudeworth-medium` runs share a public calendar of English holidays, quarter days (including
Lady Day and Michaelmas) and seasonal observances for **1904–1905**. Edit
[`resources/settings/england-1904/calendar.edn`](resources/settings/england-1904/calendar.edn) to extend it;
there is no annual generation. The whole list is stored, but characters see only today through
30 days ahead. These are known occasions, not automatic celebrations, days off or payments.

Claudeworth runs also have visits (characters `invite` guests; see
[the visits contract](docs/reference/visits-and-contacts.md#visits-manorfeaturesvisits)), which the operator
can arrange or cancel too:

```clojure
(schedule-visit! {:who "mrs-bell" :date "1904-10-16" :time "15:00" :stay "to tea" :known-to ["hale"]})
(cancel-visit! "visit-1")
```

`roll-cast!` gives every character in a world file new traits (a level for each of ten personality aspects, rolled on a bell curve; `:spread` and `:coherence` tune it) from the people server
(`mcp-servers/people/`) and persona, manner and appearance written from them, with **no old
character descriptions as input** — only the authored `:situation`, sent as the polish's notes,
so the person written fits the scenario. It keeps names, sex, jobs and situations. Each call uses a
fresh seed, printed and recorded for reproduction; pass `{:seed 1}` for repeatable traits.
It writes the result into the file for review with `git diff`; see "People and traits" in
[docs/reference/people-and-settings.md](docs/reference/people-and-settings.md#people-and-traits). A world may also be a directory of EDN
sub-files joined into one ("World files" in [docs/reference/world-files.md](docs/reference/world-files.md)); `roll-cast!` then edits each character in the
sub-file that holds them.
Positions (a shared catalogue in `resources/settings/england-1904/positions.edn`), posts and situations are described
under "Positions, posts and situations" there.

Whenever a run stops running rounds (it pauses, `auto!`'s rounds are done, a manual step ends,
`pause!` or `stop-run`), the engine writes `<run-dir>/transcript.md`: each round's events with who
saw them, then every model call with its tool calls and the engine's replies.

## Models: OpenRouter, Anthropic or pi

By default model calls go straight to OpenRouter with `MANOR_OPENROUTER_API_KEY`. With `--pi`
(run option `:llm :pi`) they go through pi's model layer instead, using the providers you're
logged in to in pi (`pi /login`, `~/.pi/agent/auth.json`) and pi's prompt caching. Models are then
`<pi provider>/<model id>`; a name that isn't one is an OpenRouter id, still sent with manor's key.
Decision models (`:decision-model`) have no pi route: they always go to OpenRouter with manor's
key, so a `--pi` run needs `MANOR_OPENROUTER_API_KEY` too once something decides.

```sh
clojure -M:run claudeworth --model deepseek/deepseek-v4.1-flash-1017     # OpenRouter (default)
clojure -M:run claudeworth --pi --model openai/gpt-6-luna                # pi: the OpenAI login
```

A run keeps its choice in `config.edn`, so `--load` uses it again. Per-agent `:model`s in a world
file must name models the run's route knows. Costs for subscription providers are pi's estimates
from catalog prices, so `:max-cost` caps notional dollars there. Providers added by pi extensions
work only when `PI_LLM_EXTENSIONS` (set under `:pi-llm :env` in `config/mcp.edn`) names them.
`pi-claude-code`'s `claude-code` provider does, so `--pi --model claude-code/claude-opus-5-5` runs
on a Claude Code subscription via `claude -p`. `pi-claude-bridge` is not a provider and doesn't
work: see `mcp-servers/pi-llm/server.mjs`.

Whatever the run's `:llm`, a model id `anthropic-direct/<Anthropic model>` goes straight to
Anthropic's Messages API with `MANOR_ANTHROPIC_API_KEY` (`manor.io.anthropic`), so any model
setting can use it: `--model`, `:judge-model`, `:interpreter` or one agent's `:model`
in a world file. `anthropic/claude-...` is still OpenRouter's. The engine speaks one format
(OpenAI's chat completions); each API's client translates it, and `manor.io.clients` lists the
routes called directly. On Anthropic, thinking is adaptive with its summary recorded as the
thoughts, `:reasoning`'s effort is Anthropic's effort (`minimal` and `none` count as `low`),
caching is always on (a top-level `cache_control`, `{:type "ephemeral"}` unless an agent's
`:cache-control` replaces it), and a reply's thinking goes back to Anthropic as it came
(signature included) within a turn, except on a call whose tool list differs from the one the
replies were made with (a tool came or went mid-turn): Anthropic ties thinking to the tools, so
that call gets the replies without their thinking. Switching an agent's model between Anthropic
and another API isn't supported. `:tool-choice "required"` is refused on Claude's 5.5 models.
The provider is hard-coded to Anthropic (`manor.io.anthropic/provider`): the run's or an agent's
`:provider` (OpenRouter's routing object) is ignored for `anthropic-direct/` models, and the llm
log's `:provider` for their calls is `"anthropic"` (its `:settings` still show the `:provider`
as configured, not sent).

```sh
clojure -M:run claudeworth --model anthropic-direct/claude-haiku-5-5 --max-cost 0.20
```

**Costs on Anthropic are computed, not reported.** Anthropic's API returns tokens, not money, so
the client prices each call from `resources/pricing.edn` (its `:off-peak` tier, the model id as the
run names it, with the route). A model missing there is counted as **$0**: the panel, the
transcript and `:max-cost` then don't see what it spends, so add an entry before a real run with
a new model. Opus, Sonnet and Haiku 5.5 and Fable 5.2 are priced (November 2026's list prices;
Haiku's are those for prompts up to 100,000 tokens).

## Operator scene and panel

The main page (`/`) draws an automatic room/region plan with people and travellers. Click a
person, room or linked item for its inspector; wheel to zoom, drag to pan, or use Fit and the
region buttons. Step, Auto and Pause are the existing run controls. The scene preserves selection
and viewport across updates. Claudeworth also shows construction ghosts, funds, plans and purses.
Room positions stay fixed within their floor panel; growing panels can shift the outer picture.

The original control panel remains at `/panel`, including `?as=<agent-id>` feed filtering and the
human act form. The feed is paged by in-world day, newest
first, 400 events a page (`manor.tools.feed`): earlier/later day links, a day menu with counts,
newer/older pages, and `?day=1904-10-15&page=2` in the URL. Only the latest day's first page
updates live (trimmed to 400 entries); others stay as loaded, with a "latest (live)" link back.
`/jobs` (linked from the panel and scene headers; `manor.tools.jobs`) lists everything in
progress for debugging: item jobs, busy people, work orders (open first, closed greyed),
building works and plans, deliveries and scheduled or present visits, each with its raw EDN
folded; anything due before the current round is orange. Reload to refresh. When a human-controlled seat is waiting, choose an action/tool to see its
instructions and schema-generated fields: required/optional labels, constrained numbers,
choice menus, text, and lists (one entry per line). Blank optional fields are omitted. Complex
values have a JSON field with their schema; **Advanced: JSON arguments** lets you supply the
whole argument object instead. Live updates preserve drafts and focus until you send an action.
Engine results appear above the form; free actions and queries keep the turn open, while a final
action ends it. The tool list refreshes after each call. Use **See their view** for visible IDs;
the form does not guess IDs from parameter names. Commands still use normal engine validation.

The roster is kept narrow (who, where, controller, cost); each person's page at `/agent/<id>` has
their seat (role, controller, model, aspects, inner state), their judged feelings toward others
(every kept entry) and others' latest toward them, view, notes, tools and last model call. In a
scenario with relations, `/relations` (linked from the panel and scene headers) is a grid of
everyone's latest feeling toward everyone else, with earlier entries on hover.
The **→ human** / **→ llm** button, in the roster and on that page, switches a seat between a
model and you during a run (an `:agent/updated` operator event, seen only by the operator). It lands
between rounds; a seat already waiting for your input stays yours until you take a turn-ending
action.

**The scene and inspectors are omniscient operator views**, including private
inner state, closed-container contents and recorded reasoning. They are not what agents see.
`/agent/<id>` remains the unchanged agent view. Rendering makes no model calls and changes no
simulation state; a scenario without locations still has controls, inspectors and the feed.

For a free offline preview without starting a run or server, in `clj -M:dev`:

```clojure
(scene-preview! "resources/worlds/claudeworth.edn" "/tmp/manor-scene.svg")
```

See [scene web/inspector contracts and checks](docs/scene-web-api.md),
[layout limits](docs/scene-layout-api.md) and [optional presentation hooks](docs/reference/scenario-map.md#scene-operator-presentation-only).
Independent review corrections have regression coverage. Manual visual/touch/cross-browser
acceptance remains; dense connectors may cross and large worlds need region zoom for readable
labels. No simulation commands were added.

## Cache and cost report

`manor.tools.cache-report` reads a run's llm log (it never calls a model) and shows how well its
prompts hit the provider's prompt cache. Prices, peak hours and the cache block size are in
`resources/pricing.edn`. On speaking turns, witnessed events from the current conversation come
*after* the speaker's live view and records, so another line can reuse them; the rest of their
usual event window stays at the start. Ordinary turn and ask prompts keep all events first.

```sh
clojure -M:cache report runs/<id> [--top N]
clojure -M:cache simulate runs/<id> [--order system-first|tools-first] [--tier off-peak|peak] [--top N]
clojure -M:cache compare test-runs/<a> test-runs/<b> [--order ...] [--tier ...]
```

- `report`: prompt, cached, uncached, completion and thinking tokens; the cost split into uncached
  input, cached input and output; cost per price tier and what the run would have cost all
  off-peak; calls, prompt tokens, hit % and uncached cost by kind of call (turn-first,
  turn-follow-up, conversation, judge, tidy, adjudicator, interpreter) and by agent; and the top N misses, each
  with where its prompt first differs from the same agent's previous call of that kind (`system >
  ## Your role`, `tools[0] send-for (added)`, `messages[1] user > ## Your view > json location`).
  Cached tokens and the tier come from the log when it has them (`:usage :cached-tokens`, `:at`),
  else they are inferred from `:cost` (shown as "inferred").
- `simulate`: a model of the cache. Each request is the system message, then each tool, then the
  other messages; its cached prefix is predicted as the longest prefix it shares with any earlier
  request, floored to whole 128-token blocks. It prints the same tables with predicted hit % and
  cost and, when the run has real cached numbers, the error per call. On the real run
  `claudeworth-20261018-205714`, `system-first` fits better (mean error 224 tokens a call, 153 of
  238 calls within one block) than `tools-first` (386, 138). It's a model, not the provider: one
  characters-to-tokens ratio per call, tools sized by name unless the log has `:tool-digests`, and
  no cache expiry or write delay. Use it to compare prompt layouts, not to predict a bill.
- `compare`: two runs simulated side by side: hit % and cost per call by kind, and cost per round.
  For a free comparison of two prompt layouts, make a short mock run of the same scenario and seed
  with each:

  ```sh
  clojure -M -e "(require '[manor.engine :as e]) (let [r (e/start-run :claudeworth {:llm :mock :offline? true :test? true :run-id \"layout-a\"})] (e/auto! r 6) (e/wait-idle r) (e/stop-run r)) (System/exit 0)"
  ```

  Mock runs have no usage, so prompt tokens are estimated at 0.2869 tokens per character (from
  the real run above).

## Plain interface harnesses

Interpreter cases (fixed messages given to the interpreter alone, checked on structure) and a
metrics report of a plain run's llm log; no port. Full instructions: `docs/plain-harness.md`.

```sh
clojure -M:plain-cases run --approach first --repeat 2 --max-cost 0.10 --label x   # ~$0.06 for all 86 cases x2
clojure -M:plain-cases run --approach chain --effort medium --repeat 2 --label y   # the chain mode, as it was tested
clojure -M:plain-cases compare a/results.edn b/results.edn [out.md]
clojure -M:plain-report report runs/<id>                     # read-only; any plain run
clojure -M:plain-report play claudeworth-small --rounds 2 --max-cost 0.10   # real, at most 4 rounds
                                                              # (--plain-calls chain, --effort medium; --long only with the user's go-ahead)
```

A `:plain` run has two ways of handling a message that holds several things, the run option
`:plain-calls`: `:first` (the default: the first thing is done, the character is told the rest
wasn't) and `:chain` (experimental: the steps in order from one interpreter response). Each has
its own templates: the interpreter reads `interpreter/guide.md` and then
`interpreter/several-things.md` or `several-things-chain.md`; the character
`plain/agent/preamble.md` and `turn-closing.md` or their `-chain` variants. A change to the
shared guide or preamble is checked under both approaches. What was tested and found:
`docs/plain-interface-design.md`, section 18.

## Real runs and test runs

Runs are stored under `runs/<id>/`. Pass `:test? true` (CLI: `--test`) to store a run under
`test-runs/` instead. That directory is for tests, checks and experiments. The test suite keeps
its artifacts in unique subdirectories under `test-runs/tests/` and never deletes runs. Cleanup
is manual (`rm -rf test-runs/tests/`, or `(clean-test-runs!)` for the whole test root): stop active
runs first, and preserve any paid model runs or cast-generation records before deleting them.
Loading an ad-hoc test run needs `{:test? true}` too: `(load! id {:test? true})`.

Every model call (prompt, response, thoughts, replies, usage) goes to the run's llm log, a debug
record nothing replays: `llm/day-NNN.PP.edn.zst`, zstd-compressed EDN, one call per line, one file
per game day. Each time a run opens its log (a new day, or a
load) it starts a new part `PP`, because a part cut off by a kill can't be continued. Entries are
flushed as written, so a kill loses at most the one being written, and readers drop a cut-off last
line. Read it with `zstdcat runs/<id>/llm/*.zst | ...` (the glob sorts the parts in order), or `store/read-llm` / `store/reduce-llm`. Runs made before this have
an uncompressed `llm.edn`, which readers read first; once such a run is stopped,
`clojure -M:llm-log compress runs/<id>` converts it, checks the copy reads back the same, and
deletes `llm.edn`.

## Options

Passed to `start-run` / `start!` (defaults in `manor.engine/default-opts`).

**This machine's defaults go in `config/run.edn`** (gitignored; copy `config/run.example.edn`),
not in `default-opts`: any of the options below, at the top level for every run and under
`:scenarios {<scenario> {...}}` for one. The order, last winning: `default-opts`, the scenario's
`:defaults`, `config/run.edn`'s top level, its `:scenarios` entry, then the options a run is
started with (CLI flags). A loaded run's saved `config.edn` goes over `config/run.edn`. The tests
ignore the file (system property `manor.run-config` is `""`); `(e/defaults)` gives the merged
defaults for calls outside a run (`roll-cast!`).

| Option | Default | |
|---|---|---|
| `:llm` | `:openrouter` | `:pi` (CLI `--pi`), or `:mock` (uses the scenario's mock policy). Either real route sends `anthropic-direct/...` models to Anthropic (Models, above) |
| `:model` / `:judge-model` | `deepseek/deepseek-v4.1-flash-1017` | a world file's agent `:model` overrides it, or other call settings, for that agent (docs/reference/world-files.md); `:judge-model` (work and shop adjudicators) defaults to `:model` |
| `:decision-model` | `~typesafe/jev-latest` | (CLI `--decision-model`) the run's decision model, required (`~typesafe/jev-latest` is the alias of TypeSafe's newest Jev; each log entry's `:answered-by` is the build that answered); set to nil, the first decision call throws. Typed answers (yes/no with a probability, one of a set of options, a level on a scale) to closed questions about a state, through OpenRouter's Decisions API (`manor.io.decisions`) with `MANOR_OPENROUTER_API_KEY`, on `:pi` runs too, so every real run needs that key once something decides (the client is made on the first call). Code asks it with `manor.engine.models/decide!` (an action's `:run` through its `services`' `decide`); the ruleset's `walk` asks it when someone where the walker starts, passes or ends might stop them; it judges the full route against what the candidate is trying to prevent (`docs/archived/traversal-design.md`); `find-person` asks it whom the seeker means and how likely they are to be found, and relations changes are scored with it. Its calls are in the llm log as entries with `:decision? true` (`:state`, `:questions`, `:answers` in place of messages), in the transcript as `_decision_` lines, and count towards `:max-cost`. A mock run answers from the scenario's `:mock-decide`. Only the `noul`, `choice` and `score` question types are supported (not Jev's image `box`) |
| `:interface` | `:tools` | `:plain`: agents say in plain text what they do, one action per message, and an interpreter model makes the tool call (`manor.engine.plain`, docs/plain-interface-design.md). A world file's agent `:interface` overrides it for them. Human seats always stay on `:tools`, and so do conversation lines for now. Can be changed on `load-run` and `branch-run` |
| `:interpreter` | the run's `:model` | the interpreter's model, as an agent's `:model`: an id, or a map of call settings (`:id`, `:reasoning`, `:max-tokens`, `:provider`, ...) over the run's. Its calls are in the llm log as agent `"interpreter"` with `:for`, and count towards `:max-cost` |
| `:plain-calls` | `:first` | on `:plain`, the calls of one interpreter response carried out: `:first` (only the first), or `:chain` (experimental: in order until one is refused, is a mistake or ends the turn; docs/plain-interface-design.md section 17) |
| `:provider` | | OpenRouter's provider routing object, sent as is in every call (agents, judges), e.g. `{:order ["inference-net/us"] :allow_fallbacks false}`; keeping one provider keeps cache hits. A world file's agent `:model` map may set its own. The workspace guardrail must allow the provider |
| `:tool-choice` | `"auto"` | or `"required"` (CLI: `--tool-choice required`) to force a tool call on every reply. Not known to help: in a 4-round real run with `"auto"`, every reply called a tool. DeepSeek's own endpoint rejects `"required"` while reasoning is on. Under `"auto"`, a reply without a tool call is nudged once, then the turn ends |
| `:offline?` | `false` | use the scenario's bridge stubs |
| `:test?` | `false` | store the run under `test-runs/` (disposable) instead of `runs/` |
| `:max-cost` | `1.0` | USD; the run pauses when reached |
| `:max-rounds` | | pause at this round (CLI: `--max-rounds N`); use a small cap for real checks |
| `:start` | | start the scenario's clock at this time, e.g. `"1904-10-15T21:00"` (CLI: `--start`). People still start where the world puts them |
| `:build-rounds` | | override the build delay for one run, in rounds (Claudeworth; default one day per build day) |
| `:leave-out` | | Claudeworth: ids of world-file characters to leave out of the run, e.g. `["pugh" "nellie"]` (REPL option) |
| `:addressed-as?` | `true` | positions' forms of address in prompts ("People address you as my lord", and how to address each person present); `false` (CLI: `--no-address`) leaves every form of address out, to compare runs with and without |
| `:max-steps` | 40 | model calls per turn (a guard against an agent spinning, not budgets or game time; on `:interface :plain` the interpreter's calls count towards `:max-steps` too) |
| `:event-window` | 30 | recent events in each prompt: at least this many and fewer than twice as many (the window's start jumps forward every this many events, so the provider's prompt cache can reuse it) |
| `:goals-every` | 16 | rounds between asking each agent to review their private goals with `set-goals` (CLI: `--goals-every`; 0 = never) |
| `:journal-at` | `["12:00" "21:00"]` | times of day a journal entry falls due: each agent's next turn at or after one asks for at most two lines with `journal` on what happened since their last entry (someone asleep or busy is asked on their next turn). CLI: `--journal-at 12:00,21:00`; `[]` = never (`manor.core.journal`) |
| `:reasoning` / `:max-tokens` | `{:effort "low"}` / 4000 | passed to OpenRouter |
| `:mcp-servers` | | per-server overrides, e.g. `{:pi {:env {"PI_MCP_TOOLS" "read"}}}` |

OpenRouter calls retry network errors, HTTP 429/5xx, and HTTP 400 responses that carry
OpenRouter's upstream-provider metadata (`error.metadata.provider_name`). Each call gets at
most three attempts, with 2- then 4-second waits, resending the same request. Other HTTP 4xx
errors fail immediately. An exhausted conversation call still ends the conversation with an
error and requests a run pause; its error message includes the number of attempts.

## Tests

```sh
clojure -M:test                                      # full suite, up to four JVM workers
clojure -M:test --workers 1                          # serial, for comparison or debugging
clojure -M:lint                                      # clj-kondo (.clj-kondo/config.edn); reports nothing when clean
clojure -M:test -n manor.items-test                  # one namespace
clojure -M:test -v manor.engine-test/branching        # one test
clojure -X:test :workers 2 :nses '[manor.items-test]'  # exec API
```

Each worker runs its tests serially. Separate JVMs isolate the suite's global `with-redefs`
mocks; do not parallelize tests inside one JVM. Workers inherit the supervisor's heap limit
(the test alias defaults to 2 GiB per JVM; override with e.g. `-J-Xmx1g`) and share no run directory.
The runner retains manifests, per-worker `output.log`, `summary.edn` and engine run files under
`test-runs/tests/<invocation>/worker-N/`. It prints that path and an aggregate test count and time.
Repeated or concurrent invocations get different directories, with no automatic deletion.
Existing `-d`, `-n`, `-r`, `-v`, `-i` and `-e` selection options are supported; `--test-help` lists them.
A worker crash, failed assertion or selection matching no tests makes the command fail.
Engine tests use `manor.test-support/with-runs` to wait for shutdown and close forgotten runs,
including on assertion errors, without removing evidence. Direct REPL test invocations also get
isolated directories through that fixture. Artifacts can accumulate; cleanup is the operator's choice.

Tests use mocks, HTTP stubs and local MCP subprocesses, not paid models. Node.js and Babashka
are needed for the local MCP coverage.

Namespaces are assigned to workers by estimated cost, not round-robin namespace count.
`test/test-costs.edn` holds scheduling hints; unknown namespaces get weight 1. Summaries include
namespace and test-var wall times, and discovery/loading time; the console lists the five
slowest tests per worker. Namespace times include fixtures and test-var times; do not add
both together. Worker startup precedes these measurements. Update the cost hints from
`:timings :namespaces` when the suite changes substantially.

More workers are not necessarily faster: every JVM loads and compiles the application, and
competes for CPU and memory. Benchmark without other suites running. The current suite has
not been demonstrated to finish below a minute; see roadmap issue 15 for the investigation.

Mechanics tests use the test-only `:household` scenario with fixed world and mock-day data in
`test/fixtures/household.edn` and `household-day.edn`. These preserve controlled test conditions;
do not update them just because the bundled Claudeworth cast or demonstration day changes.
The test-only `:household-containers` uses its own frozen `household-containers*.edn` world and day.
Bundled scenarios get generic offline smoke/replay checks, not cast or room snapshots.
The household fixture reuses production mechanics, but explicitly defaults the maid off;
work/judge tests turn her on.
An isolation regression adds two dozen residents and reorders the production cast while the
fixed mock day and hibernation checks continue to pass.
