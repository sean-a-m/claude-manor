# Roadmap and known issues

Each item says why it matters, what exists now, a proposed approach, which files to touch, and
how to tell it's done. Proposals are suggestions; check open questions with the user before making
big decisions. When an item is finished, mark it done here (or remove it) in the same commit.

Claudeworth Manor's work is tracked in `docs/claudeworth-design.md`: its phases (section 10) and
decisions (section 12), each marked done or deferred. For scenario generation the recommended
order is **A1 → A2 → A3 → A4 → A6**, then the rest by need (B1a lists MCP follow-ups). Known
issues (section C) are small and can be fixed opportunistically.

---

## A. Prerequisites for generating scenarios

The scenario boundary is already clean: the engine only reads the keys listed in
`docs/scenario-authoring.md`, and three scenarios run on it (`village`, `treasure`, test-only
`prize`). What's missing is the safety rails for scenarios that weren't written by hand.

### A1. Scenario validator

- **Why:** a malformed scenario currently fails mid-round with an obscure error.
- **Now:** no validation at all; `engine/load-scenario` just derefs the var.
- **Approach:** a new `manor.scenario` namespace with `(validate scenario) => [problems]`, called
  from `load-scenario`. Throw with a readable report if any problems are errors.
  - A malli schema for the scenario map (key types, function-valued keys are `fn?`).
  - Cross-reference checks:
    - every role named in `:actions` exists in `:roles`
    - every `:bridge` named by an action or system exists in `:bridges`
    - query/act actions have a `:bridge`
    - tool names match `^[a-z0-9-]{1,64}$`, are unique, and are not namespaced keywords
    - action `:args` schemas convert with `malli.json-schema/transform`
    - `:start-location`s and agent `:location`s exist in `:init`'s `:space`
    - routes reference known locations
  - Run `:init` with default options and check the result's shape.
  - Warnings (not errors): the scenario overrides a built-in action; no `:mock-policy`; no
    `:observe`.
- **Files:** new `src/manor/scenario.clj`, `src/manor/engine.clj` (`load-scenario`), tests.
- **Done when:** a deliberately broken scenario (one fixture per check) produces a clear message
  naming the problem, and `village` and `treasure` validate cleanly.

### A2. Generic random policy and smoke-test harness

- **Why:** generated scenarios won't come with a hand-written mock policy. We want to exercise any
  scenario for free.
- **Now:** `:mock-policy` is per scenario. `test/manor/scenarios_test.clj` smoke-tests bundled
  scenarios using their own policies.
- **Approach:**
  - `manor.io.llm/random-policy`: picks a random *available* tool for the agent and generates
    arguments from its malli schema with `malli.generator`. That needs the
    `org.clojure/test.check` dependency; seed it from the run seed so runs are reproducible.
    Prefer turn-ending tools after a free or query call.
  - Random arguments will mostly be rejected by `:valid?`. That's fine: the purpose is to find
    exceptions, not to play well. Optionally bias string fields toward known ids (agent ids,
    location ids, ids found in the observation).
  - `manor.smoke/check`: run a scenario N rounds offline and report:
    - exceptions (turn failures show up as `:run/pause-requested` events with "error during")
    - replay equality
    - event types emitted with no `describe` method (use `(get-method narrate/describe t)` vs
      `:default`)
    - events emitted without an explicit `:visible-to` (needs a flag: `world/stamp` currently
      applies the default silently; record that it was defaulted, e.g. in metadata, or check in
      `emit!`)
    - state-changing event types with no reducer (hard to detect in general; skip, or compare
      world before/after for events with no reducer)
    - observation size per agent (characters)
- **Files:** `deps.edn` (test.check), `src/manor/io/llm.clj`, new `src/manor/smoke.clj`, tests, and a
  REPL helper in `dev/user.clj` (`(smoke! :name)`).
- **Done when:** `(smoke! :treasure)` and `(smoke! :village)` produce a clean report, and a
  scenario with a throwing effect or a missing describe is flagged.

### A3. Configurable framing

- **Why:** some scenarios need different framing (a debate, a game without speech, a non-human
  world). Today the preamble and built-ins are fixed.
- **Now:**
  - `prompt/agent-preamble`, `prompt/turn-closing` and the conversation
    rules are constants. The agent preamble is shared by turns and conversations so they share the
    prompt cache; keep it so with any override.
  - Built-ins (`builtins/agent-actions`, `space/actions`) are always merged
    in. Scenarios can override them by name, and remove them with `:exclude-actions` (done
    2026-10-15).
  - **Partly done (2026-10-29, `docs/archived/settings-design.md`):** the agent preamble is now the template
    `resources/prompts/agent/preamble.md`, and a setting pack can replace it (or any other shared
    template) with a file at the same path under its `prompts/`. The turn closing
    (`agent/turn-closing.md`) is a template too
    (2026-10-29); the conversation rules are still code in `prompt.clj`
    (`docs/prompt-extraction-design.md` 3.1). The settings design's last phase, a short real
    run of the palace, was done 2026-11-20 (`investigations/palace-baseline-run-review.md`);
    what it and the `palace-court` run leave open is in `investigations/intrigue-open-items.md`.
- **Approach:** optional scenario keys:
  - `:prompts {:agent-preamble "..." :turn-instruction "..."}`

  Keep the defaults identical to today.
- **Files:** `src/manor/engine/prompt.clj`, `src/manor/engine.clj`, the authoring guide, the validator.
- **Done when:** a test scenario with `:exclude-actions #{:say}` produces agent tools without
  `say`, and a custom preamble appears in the recorded prompt.

### A4. Loading scenarios from a path, with reload

- **Why:** generated scenarios shouldn't have to live in `src/`, and iterating needs quick reloads.
- **Now:** `load-scenario` only `require`s `manor.scenarios.<name>` from the classpath.
- **Approach:** add a `scenarios/` directory to `:paths` in `deps.edn` for user and generated
  scenarios (same namespace convention), or support `(load-scenario "path/to/file.clj")` via
  `load-file`. Add `(reload-scenario! :name)` to `dev/user.clj`: `require :reload`, re-validate,
  and offer to restart or reload the current run.
- **Files:** `deps.edn`, `src/manor/engine.clj`, `dev/user.clj`, docs.
- **Done when:** a scenario file in `scenarios/` can be started, edited, and reloaded without
  restarting the JVM.

### A5. Event-type namespacing check

- **Why:** reducers and descriptions are global multimethods, so two scenarios defining
  `:moved` would clash.
- **Approach:** a validator or smoke warning when a scenario emits non-namespaced event types or
  types namespaced with another scenario's name. Engine types (`agent/`, `round/`,
  `bridge/`, `space/`, `item/`, `run/`, `llm/`, `action/`, `world/`) are allowed. Fold this into
  A1/A2.

### A6. LLM-facing authoring prompt and generation workflow

- **Why:** to actually generate scenarios.
- **Now:** `docs/scenario-authoring.md` is complete enough to serve as context. There is no
  generation tooling.
- **Approach:** a prompt or pi skill that gives a model the authoring guide, `treasure.clj` and
  `village.clj` as examples, and the user's scenario description. It writes
  `scenarios/<name>.clj`, then runs validate (A1), smoke (A2) and the tests, iterating on
  failures, and finally runs a short real-model check with `:max-cost 0.20`.
- **Open question (A7):** see below. Generated scenarios are code that runs with full permissions.

### A7. Decision: code scenarios or a data-only format

- **Code scenarios (current):** fully flexible, but generated code must be reviewed before running
  (bridges and effects can do anything the JVM can).
- **A data-only format:** scenarios written as EDN, using a fixed set of generic effects (transfer,
  set, inc, move, spawn, emit with visibility) and declarative checks. Safe to generate and run
  without review, but much less expressive.
- **Recommendation given to the user:** keep code scenarios, gated by validator, smoke harness and
  human review. Revisit a data format if generation becomes routine. **Not decided by the user
  yet.**

---

## B. Engine features

### B1. MCP bridges: done (2026-10-14)

The engine is an MCP client (`manor.io.mcp`, stdio only). A bridge spec `{:mcp {:server :pi :tool
"send_message"}}` calls an MCP tool; servers come from the scenario's `:mcp-servers`,
`config/mcp.edn` and the run option `:mcp-servers`. One server process per run, started lazily and
closed by `stop-run`. Tool costs reported in `_meta "manor/cost"` count towards the run.
`mcp-servers/pi/server.mjs` exposes pi (`send_message {session, message}`; one persistent
`pi --mode rpc` session per caller, sandbox command and tools configurable). The `quiz` scenario
uses it. Tests: `test/manor/mcp_test.clj`, with a fake pi. A real quiz run (3 rounds, two
contestants, pi through a sandbox wrapper) cost $0.003.

Decisions from the user: replies come back instantly (within the turn); no approval (safety is
the MCP server's job); results go to the calling agent only (sharing takes an in-game action);
pi state on branches is for the operator to handle later; no cost limits for pi yet.

### B1a. MCP follow-ups (by need)

- **Streamable HTTP transport** for remote MCP servers (`{:url ...}` in a server config).
- **Deferred replies.** All MCP calls block the agent's turn (and so the round) until the reply
  or `:timeout-ms`. If slow tools become a problem, add a bridge mode whose reply arrives as an
  event in a later round. The user explicitly deferred this.
- **pi state on branch and load.** pi sessions live in `<run-dir>/pi/`, outside the event log, so
  they can't be rewound: `load-run` resumes them as they are, and a branch starts fresh sessions
  (new run directory). Options: copy or fork session files on branch (pi has `--fork`), or an
  operator command to reset or seed a session.
- **Validator (A1):** check that every `:mcp` bridge names a configured server, and optionally
  that the tool exists (`tools/list`) when a run starts.
- **Per-server cost limits**, if pi spending needs a cap separate from `:max-cost`.
- **More pi tools in the server**, e.g. `reset_session`, or a per-call model choice. Keep anything
  identity-bearing set by the engine through `:bridge-args`.

### B2. Memory beyond notes

- **Partly done (2026-11-11): the journal.** Agents write their own record, at most two lines
  twice a day (`journal`, `:journal-at`, `manor.core.journal`), and every entry is shown
  under `## Your records`. Left: a limit on the entries shown and an action to look up the
  older ones, once journals grow long; and a first real-model check of what gets written.

- **Why:** long runs. Agents currently see the last 15 notes and the last 30 visible events
  (`:event-window`); older context is lost.
- **Approach:** a per-agent rolling summary. Every N rounds (or when the visible event count since
  the last summary exceeds K), a cheap model summarizes **only that agent's own visible events,
  notes and previous summary**. Store it as an event `{:type :agent/summarized :visible-to #{id}}`
  with a reducer setting `[:agents id :summary]`, and show it in the prompt above the events.
  Never feed one agent's summary into another's prompt.
- **Files:** `src/manor/engine.clj` (when to summarize), `src/manor/engine/prompt.clj`,
  `src/manor/world.clj` (reducer), options (`:summary-every`, `:summary-model`).
- **Done when:** a 30-round mock run with a scripted summarizer shows summaries in the prompts,
  and a privacy test shows no cross-agent leakage.

### B3. Scenario versioning

- **Why:** event logs replay through the *current* reducers. Changing scenario code silently
  changes old runs on load or branch.
- **Approach:** record `{:scenario-version (:version scenario) :scenario-hash <sha of source file>}`
  in `config.edn` at `start-run`. Warn on mismatch in `load-run` and `branch-run`. Optionally add a
  `:version` key to scenarios.
- **Files:** `src/manor/engine.clj`, `src/manor/io/store.clj`.

### B4. Calendar events — done

Implemented; see [the calendar design and outcome](archived/events-design.md) and the scenario-authoring
contract. Parent validation and independent review passed, including the incomplete-review regression.
Focused offline calendar tests and the full suite pass; no real-model run was made.

- **Why:** an in-world schedule of holidays, expected visitors, rent dates and private events,
  distinct from the engine's event log and from confirmation that an outcome happened.
- **Agreed scope:** one-off specific dates/times; public, explicit selected-agent or
  operator-only knowledge; scenario and operator management. No recurrence, approximate
  dates, character scheduling or judge scheduling in the first version.
- **Context:** a date-refreshed calendar before recent events, defaulting to today through 30 days
  ahead, with only permitted descriptions/dates/times. Date-only entries never display 05:00.
- **Review:** an entry is marked reviewed by one `:calendar/reviewed` event when its time comes
  (at the start of that round, or at a fresh run's initialization); date-only entries use 05:00
  internally. Being reviewed changes nothing else and is no proof the occasion happened. (The
  first version batched due entries into a GM call before turns; the GM was removed on
  2026-12-03, and deciding an occasion's outcome is B38.) Preserve lifecycle state through
  replay/load/branch. Existing requests stay after
  turns. Calendar entries do not directly emit arbitrary state-changing payloads.
- **Bundled holiday seed:** both Claudeworth scenarios initialize the shared, explicitly dated
  `resources/settings/england-1904/calendar.edn` catalogue: English holidays, quarter days and seasonal
  observances, public to all characters. The normal rolling view and review apply; no annual
  generation or automatic holiday effects. Other worlds and the fixed household fixture opt out.
- **Separate work:** household income/account credits (B7 below). Existing travel, delivery and
  work timing remain on their current paths, rather than migrating to a universal scheduler.
- **Files:** `core/calendar.clj`, `engine.clj`, `engine/round.clj`, `prompt.clj`, world-file
  support, operator/REPL helpers and focused fixtures/tests; scenario-authoring and README updated.
- **Export limitation:** audiences remain exact IDs. Existing map export excludes spawned people;
  supply their cast records before starting that map, or use saved load/branch for full continuation.

### B6. Cost and context controls

- Prompt caching hints for providers that support them. Requests are laid out for prefix caching
  (stable system message with `:reference`, fixed tool order, a jumping event window, the volatile
  view last), which DeepSeek's automatic cache uses; Anthropic models via OpenRouter would also need
  `cache_control` on content blocks. Through pi (`--pi`, `manor.io.pi-llm`) pi-ai adds its own
  cache hints, so Anthropic caching needs no manor code there. Done: each request carries a
  per-caller `:cache-key` (run and agent), which pi sends as `sessionId` (OpenAI's
  `prompt_cache_key`, session affinity on OpenRouter and Anthropic); the direct OpenRouter client
  ignores it. In 10-round `openai/gpt-6-luna` runs it raised cached prompt tokens from 37%
  (`old-test-runs/pi-bridge-gpt-6-luna-10-rounds`) to 69% (`...-cache-key`).
- Done: on speaking turns, keep earlier witnessed events first but put the part of the window
  since the conversation started after the live view and records. In an offline comparison on
  the first 61 rounds of `scenario-experiments`' `claudeworth-medium-20261202-131741`, moving
  just this text in the 1,446 speaking requests reduced estimated uncached input by 1.67M tokens
  (~$0.25 at the run's logged rates). This compares shared prefixes of the recorded calls, not
  two bills: the unchanged layout estimated 18.41M misses against 19.42M logged. A live check remains.
- Per-agent token or cost budgets (pause or switch to a cheaper model when exceeded).
- A fallback model on provider errors.

### B7. State held by locations: largely done

`manor.core.items` is an opt-in engine module: items at places, carried by people or inside
containers, keyed aspects on items and places (stores design phase 1), `take`, `put-down`,
`give`, `look`, `open`, `put-in`, and timed `work-on` jobs. A separate judge decides
aspect changes when work ends, using the time actually worked. Claudeworth has starting
items, shop purchases and a mock day that uses them. Resources and prices remain the scenario's
job (`:state` keyed by location id).

Claudeworth's general store now has a shopkeeper and adjudicated, buyer-accepted quotes rather
than a fixed inventory. Counter purchases create portable items only; larger orders can be
delivered from shops with a `:delivery-profile` ([deliveries design](archived/deliveries-design.md):
done, with per-shop couriers, and checked in a real run). **Hand-over and `send-up`: done**
(branch `shop-hand-over`, mock-checked): `buy` is free and usable on a line, and takes or leaves
the goods; goods left at a shop carry a `:waiting` marker until collected, and a delivering
shop's clerk sends them up within 1–3 hours. Next, with the user's go-ahead: a short real run
to count goods left and never collected or sent, and whether clerks still promise deliveries
they don't make (the design's Not addressed). **Order books: done** (mock-checked): every
purchase is recorded with where its goods are now, the household sees `household.orders` and a
shopkeeper `shop-orders`, each even when empty, and the work, finder and conversation judges see
the same, so a promise or a wrong summary can be checked against what was bought (deliveries
design, Order books). Next: a short real run to see whether characters read the book and correct
themselves. Internal appraisal queries share the work judge's bounded LLM-call machinery.
Sterling uses integer old pence. Store mechanics tests own a tiny cast; household choreography
and exact container contents use fixed test-owned worlds and scripts. Bundled content gets generic
smoke/replay checks. Claudeworth now also has a cook, scullery maid, pantry shelves, servants'
quarters and a butcher reusing the profile-grounded shop service (design decision 38).
See [the store brief](archived/general-store-brief.md) and Claudeworth design decision 36. Old-run compatibility is intentionally not maintained.

**Village trades content: done** (Claudeworth design decision 44). A draper, public house,
sub-post office, forge and sweep's, barber's and laundress's cottages have resident agents,
bedrooms and quiet routines. Portable counter goods reuse quotes/buy; the draper joins the
general store and butcher in sending larger orders up to houses, with the default errand-boy
courier. Service work reuses `spend-time` on actual items, places or people. No new mechanics.
Tradespeople, phases 1 and 2 done (2026-10-31, mock-tested; [trades-design.md](archived/trades-design.md)):
`recommend` with a `trade` makes a contact, on the map or from elsewhere, and `send-for` with the
contact and a job is a visit expected 3 hours later. Next: a short real run; then merchants by
letter (phase 3).
Remaining, only if requested: paid-service quotes/payments, appointments and automatic trade
visits, collection/return of washing, postal transport, postal orders/savings/telegrams, and
public-house guest rooms or paid hospitality. Buying stamps is not sending mail, and discussing
a job does not schedule or perform it. No service charges or bills are implemented.

Consumables: done (Claudeworth design decision 39). A purchase is one parcel with its amount as
an aspect; items may be `:consumable?`; the work judge may use them up and make at most two
things from them.

Follow-ups, by need:

- **Bills and tradesmen's accounts** (the user, 2026-10-19: come back to this later, in a more
  realistic manner). Today every purchase and order is paid in full from the household account
  at `buy`, and the rules say there are no bills to settle later, but the characters keep asking
  for things "put on the account" and making out reckonings
  (`runs/claudeworth-20261019-210747`), and Hale, who sees only the balance, hunted a "missing
  pound" that was an order (`old-test-runs/deliveries-first-check`). Candidates: a household
  account book listing each purchase and order for the household's members; tradesmen's
  accounts that run up and are settled weekly or quarterly, with a bill the shop sends; credit
  for some customers and not others.
  Since 2026-10-30 a shopkeeper can charge the household for goods they send up without a sale at
  the counter (`send-up` with `goods`; deliveries-design), still paid at once.

- **Household income / account credits.** The account has starting funds and spending reducers,
  but no supported action for crediting rent, royalties or other income. Add an engine-validated,
  event-recorded way to credit it, with an amount and reason, and decide who may invoke it.
  Calendar entries may describe expected payments before this exists; neither a due date nor
  anything a character says should be treated as money received. Income mechanics remain separate
  from the calendar/timed-events work.

**[Stores, aspects and the scene judge](archived/stores-and-aspects-design.md): phases 0–7 done**
(phase 7 mock-tested; its next real-model check needs the user's go-ahead). It answers the meals, room-conditions and item-tools
follow-ups below, replaces item conditions with keyed aspects (done), and removes the unused
provisions counter (done). Its open questions, none pressing: the finder's likelihood thresholds
(100/75/50/25/0) are a guess; the steward's `:idle-hours` and whether it should also rewrite room
aspects overnight; whether `find`'s deterministic match should be fuzzier than a substring.

- **Intrigue and other settings — open items (2026-11-20):**
  [handoff](investigations/intrigue-open-items.md) from the palace work: concealment, private talk
  and eavesdropping, off-stage groups, stakes, access to places, separate households, English
  examples in shared prompts. Each is a question for research; nothing is designed or approved.
- **Concealment and knowledge — investigation only:**
  [discussion proposal](investigations/concealment-and-knowledge-investigation.md) explores hidden aspects,
  concealed items, confirmed discoveries and stale knowledge across household and palace
  scenarios. It identifies interactions with judges, event privacy, finding, access and item
  lifecycle. No implementation or design decisions approved yet.
- **Meals aren't linked to items.** Food served at table and eaten during a meal occupation
  ("dining on the rib of beef") is never used up, because a meal is an occupation, not work on
  items, so leftovers can stay in the world. Candidates: a deterministic `use-up`/`eat` action
  for consumables in reach, and a nightly steward pass (a narrow judge call) that retires spent
  consumables and rewrites what's left of the rest.
- The shop appraiser's `consumable` flag isn't yet seen against a real model; check its choices
  in the next real run with purchases.
- Items getting dirty or wearing out over time: not automatic decay yet (the steward or a judge, later).
- Room conditions: places have `:aspects` and work on the room is judged (stores design phase 1,
  done); Claudeworth's rooms get starting aspects in phase 5. The earlier
  [room-conditions brief](archived/room-conditions-brief.md) is superseded.
- Containers: done (see [the containers brief](archived/containers-brief.md)). Follow-ups:
  locked containers, and perhaps needing to `open` before taking (today a guessed id inside a
  closed container can be taken); carried containers (a basket) aren't forbidden but are
  unsupported and untested (their contents don't show in `carrying`); views list every open
  container's contents, which may need a count instead if shelves fill up; narration always says
  "puts X in the Y", which reads oddly for shelves.
- **Deferred, low priority: expose item restrictions to the scene judge.** Project existing
  fixed-item and identity-preservation restrictions so the judge can avoid invalid removals.
  No mechanic changes; review the shared steward projection too. The user prefers leaving this
  until needed. Proposal and separate open questions about fixed furniture are in
  [the stores design](archived/stores-and-aspects-design.md#deferred-expose-item-restrictions-in-the-judges-scene).
- **Promoting things outside the `made` route.** `made` is the only way the work judge creates
  an item, and the instructions scope it to things really produced by the activity or fetched
  from a store; a particular thing that is neither in the scene nor carried "only such a thing
  doesn't exist". So a plausible household object a job assumes — Hale's day-book, which ended up
  as prose in the study's state aspect (`runs/claudeworth-20261022-212429`) — can never become
  real, and `find` is left hunting a phantom. Code would accept such a `made` entry
  (`made-problem` checks only `from`, `in` and aspect bounds); it is the instructions that forbid
  it. Decide later whether work may promote a named, plausible object, and, more generally, let a
  thing described in a room's, item's or person's aspects be promoted to an item (and demoted
  back), now that promotion/demotion may become frequent. Related: known issue 16, and
  [the find-context design](archived/find-context-design.md).
- Judge `error:` replies currently count in the transcript's overall error total; distinguish
  them from character errors.
- The panel's per-agent usage table has no judge row, although judge cost is in the run total.
- Judging at round start adds latency before agents can act (not yet measured per call).
- `look` is still about a third of all model calls: the 2026-10 wording change did not reduce it.

The completed briefs are [Items](archived/items-brief.md) and its follow-up
[items-followup.md](archived/items-followup.md). The follow-up added Nellie the housemaid to
Claudeworth (now on by default; `:housemaid? false` leaves her out) and rewrote the `look` guidance. Its
real run (10 rounds, $0.131, 169 calls) put `work-on` and the judge in front of a real model for
the first time: six jobs, sensible partial work and low-luck mishaps, $0.0034 of judge calls, no
forfeits. The wording alone did **not** cut looking: 54 of 169 calls (32%), against 33% before.
Agents look to search for people, not only to inspect conditions. The untried, engine-changing
options are a "nothing has changed" reply to a repeat `look` and a `walk` reply that shows what
`look` would; the user has deferred both.

### B8. Control panel improvements

A graphical scene page as the new main page (an automatic plan of rooms and regions, clickable
people, rooms and items) is tracked in [scene-view-design.md](archived/scene-view-design.md). Phases 1–5
are implemented and integration-checked: pure historical layout and offline preview, the scene at `/` and retained panel at
`/panel`, and linked, omniscient person/place/item inspectors. The scene has directed routes,
people/travellers, run controls, bounded feed, coherent SSE refresh and navigation. Inspectors show
private inner state and durable recorded calls/replies, including rejected attempts on loaded runs;
requested tools are distinguished from event outcomes. See [scene-layout-api.md](scene-layout-api.md)
and [scene-web-api.md](scene-web-api.md) for APIs, checks and evidence limits. Presentation-only
hooks now supply Claudeworth funds/plans/purses, replayable construction ghosts and built-room
size evidence; generic hours shading and evidence-based busy arcs are implemented. Cross-seam
regressions and a same-options mock/offline comparison against `0f7eae9` verify unchanged worlds,
events, agent views and complete model requests, with rendering and optional hooks enabled/removed.
Actual Chromium checks cover village, Claudeworth, no-space quiz and both pages. Manual visual,
touch/cross-browser checks remain. Independent review confirmed the simulation boundary and
identified four presentation defects, corrected with regression tests: connection visibility,
shared-wall doors, encoded agent links and retained-panel live-feed behaviour.

- Charts of chosen state values over rounds. A scenario could declare `:metrics (fn [world] {..})`,
  sampled at round end.
- Run switcher (list `runs/`, load, branch from the UI).
- Automatic scene layout is implemented at `/` (domains, floors and domainless components);
  `/panel` retains its original grid/circle map. Dense-graph connector/tooltip polish and manual
  legibility checks remain, rather than a promise that all graphs can share walls.
- **Done:** schema-generated human-seat action forms at `/panel`, with tool instructions,
  required/optional fields, numeric bounds, enums/booleans, text and string lists, plus JSON for
  complex values and an advanced whole-object editor. Drafts/focus survive live refreshes; engine
  replies and stale-form errors are visible. Fixed submission to the wrong URL (the `action`
  dropdown shadowed the form URL), and human tool availability now refreshes after each call.
  Mock/offline engine/HTTP tests and actual Chromium commands cover free/query/final actions.
- **Done:** a roster button switches a seat between `:llm` and `:human` mid-run (`e/update-agent!`).
  The roster was cut to four narrow columns so it fits the panel's 420px column; aspects, inner
  state and model moved to a Seat section on `/agent/<id>`, which has the switch too.
- **Done:** human seats converse: they can start a conversation and be drawn into one, and each
  of their lines waits for panel input, headed by the line, the others in it and what's been said.
- Releasing a seat that's already waiting for human input straight back to the model: the switch
  queues behind the blocked round, so today the human must end that turn first.
- Showing a human player their own view inline, not only via the agent page link.

### B9. Snapshots

`load-run` replays the whole log. Add periodic snapshots (`snapshot-<round>.edn`), loading from the
latest snapshot plus subsequent events. Only needed once logs get long.

A snapshot must be the whole world value plus the id of the last event it includes, not the
world-file form of `map.edn`. `map.edn` only knows the starting agents. It names item holders by
name, so an agent spawned during a run (who may carry items), or a name that got a `-2` id, doesn't
round-trip through it. `map.edn` stays an output for reading; nothing resumes from it (the user
confirmed on 2026-10-16 that runs are never started fresh from exported world data for now).

### B10. Turn simulation

- **Why:** in the full-day run (`runs/claudeworth-20261016-194011`) 45% of agent calls only
  walked or looked; agents searched room by room for each other, and counted their per-turn call
  budget. Rounds run one agent after another, so time per round grows with the number of calls;
  the aim is about 200 agents.
- **Stage 1 (fewer wasted calls): done.** See [the turns brief](archived/turns-brief.md): last
  seen in the view, `walk` replying with the new place, `call` across the area, reminders that
  don't count calls. Over the same 10 rounds, calls fell from 163 to 116, walk-or-look-only calls
  from 64% to 33%, `look` from 54 to 8, and call counting in thoughts from 21 to 0. Follow-ups:
  `last-seen` is empty at the start, so the first turn still searches; Nellie walks room to room
  looking for work; `call` hasn't yet been seen answered.
- **Conversations within a turn: done.** `converse`, separately from stage 2 and for today's
  one-after-another rounds; see [the converse brief](archived/converse-brief.md).
- **Stage 2 (simultaneous rounds and conversations), not started:** every free agent plans in
  parallel on one snapshot, engine code resolves the plans in a fixed order, and only agents
  whose situation changed get a short follow-up call; conversations happen as exchanges within a
  round. The research is in [turn-resolution-research.md](investigations/turn-resolution-research.md), with its
  recommended design and open questions. The user wants to see how far stage 1 goes first. The
  old `:simultaneous` schedule was removed for good (B35, phase 1): rounds are sequential, so
  stage 2 would be designed anew.

### B11. People, positions and hiring

- **Why:** in `runs/claudeworth-20261018-111357` the earl had Hale find a driver; Hobbs named
  a man who doesn't exist and wrote him a character, and nobody could be met or engaged.
- **Design:** [people-and-hiring-design.md](archived/people-and-hiring-design.md), with the user's
  decisions of 2026-10-18. Four phases: (1) a people server that rolls Big Five temperament and
  faculties and a model polish, tried on the existing casts; (2) positions
  separated from people, a shared catalogue, situations and a higher agent cap (C13 stays separate); (3) a small
  test world (Ashby Lodge) for short real runs; (4) hiring: `recommend`, `send-for`, `engage`,
  and an away status. **Phases 1–4 implemented**; see the design's section 6.6 for hiring.
  Lodge's mock/offline day completes an interview and hire with conditions and a bedroom;
  tests cover privacy, pool bounds, refusal/return, departure timing, caps, failures and replay.
  **Candidate waiting/home fix implemented:** a full 24-hour grace since arrival or latest
  conversation, with briefs to wait locally while hiring is
  pending. Potential hires get a dedicated generated off-map `:candidate-home`; no internal
  area ids are presented as their addresses and `:origin` is unchanged. Explicit departure
  remains possible, and courier/other visitor timing and homes are unchanged.
  **Descriptor-free generation implemented:** the server rolls basic traits/definitions only;
  the writer supplies one or two external circumstances with persona, manner and appearance.
  Raw readings stay in private prompts under **Faculties**; reputation selects readings and
  written facts. See design section 3.7. Clearer period wording remains future work, without
  dropping or replacing the basic data.
  Real simulation acceptance runs remain with the user; outdoor housing is deferred.
- **Generated arrival belongings (built, independently reviewed, full-suite offline-tested):** [arrival-belongings-design.md](archived/arrival-belongings-design.md).
  In `runs/claudeworth-medium-20261107-132710`, Edith Gates promised a reference at off-map
  lodgings, could not reach them, and returned empty-handed even after `take-leave`. In the
  next run, Mabel's generated background granted a bundle and reference absent from inventory.
  Extend the existing people writer with a small structured carried kit, materialised once
  through item events on first arrival. User decisions agreed: candidates first with reusable
  plumbing; prompt-level strong default for references and a period-appropriate box with usual
  contents summarised as an aspect, a separate letter when needed. Retrieval on return and
  new leave mechanics are excluded for now. The existing private polish now supplies checked
  pending descriptions only for new candidates in items-enabled scenarios; successful first
  arrival creates owner-private ordinary item events once and clears pending state. Regression
  coverage includes container/reference handling, privacy, blocked arrival, return persistence,
  replay/load/branch, empty kits and disabled callers. Correctness and contract/test reviews
  found no issues; final focused validation passed 81 tests / 1,549 assertions and the complete
  `clojure -M:test` passed 573 tests / 10,617 assertions, all with zero failures/errors.
  Evidence paths and review dispositions are in design section 9. No paid-model assessment,
  cast refresh, retrieval feature or new leave mechanics were added.
- **Changing posts (built, mock-tested):** `docs/archived/role-change-design.md`. Appointers (a
  position capability, `:appoints`) can `appoint` and `dismiss` through a light judge that
  refuses only the absurd, and `assign-bedroom` without one; the operator has `change-post`; the
  dismissed `take-leave` from anywhere; everyone's rules say the mechanism exists. The short
  real run of the design's phase 4 waits for the user's go-ahead.
- **Dismissal's edge cases (later):** dismissal is supported simply: post `:none`, household
  and bedroom cleared, and `take-leave` from anywhere. Not handled: a dismissed person with
  nowhere to sleep who never leaves, a dismissed villager's shop, workplace and routine left
  behind, bringing an authored character back once they've left (they have no candidate
  record), and any notice period. Come back to these if dismissals happen in real runs.
- **Hire existing villagers (deferred):** allow an established village character to take a manor
  job only once in-world profession changes and filling the village jobs they leave vacant are
  supported. Recruitment must keep the same agent, identity, memories and relationships, not
  generate or summon a second person. Review the old post's workplace, routine and services
  when someone leaves, and provide a way to recruit a replacement for the village vacancy.
  Until then, the shared hiring prompt and `recommend` tool description tell characters not to
  recruit or recommend established villagers. New candidates may still live locally, and
  characters may describe knowing them through local acquaintances; `recommend` supplies
  their actual names and details before anyone is named or promised.
- **Recommending in conversations: done.** In `runs/claudeworth-medium-20261025-134639` the
  people asked for a kitchen girl (Mrs Dobbins, Briggs) were asked in conversations, where they
  had no `recommend`, so they made up "young Jenny at the labourer's cottage" and "my niece in
  Norfolk". Claudeworth's speaking turns now offer `recommend` (to someone in the conversation),
  and the hiring rules are steps for each side: looking for staff, being asked, looking out on
  another's behalf, bringing, engaging, waiting.
- **Leaving with a return time; bargains struck in conversation: done.** In
  `runs/claudeworth-medium-20261025-145921` Levi Baker, agreed with but never engaged, took leave
  to fetch his things meaning to be back at six, and as an away agent he never could. `take-leave`
  now takes an optional `return-date` and `return-time`: a candidate comes back to the meeting
  place then (status `:returning`), a guest from elsewhere through a new visit, with calendar
  entries for them and those expecting them. `engage`, `accept-place` and `decline-place` are free
  and offered on speaking turns, and the hiring rules say talk engages nobody.
- **Hiring as an errand (proposed):** in that run the Claudeworths asked Hollis to "send her
  up" while they were away. `send-for` could take an optional person to ask for, who gets a
  calendar entry for the arrival at the meeting place, so a go-between can send someone up and
  the household expects them.
- **Candidates by letter (proposed, lower priority):** let `invite` carry an optional position
  applied for, so a letter to "my niece in Norfolk" brings a real candidate through the
  invitation judge. It overlaps with `send-for`.
- **Making invented people real (if invention persists):** the conversation judge could report a
  named outsider put forward for a post, and the engine would create that candidate under the
  given name. Needs the people server to accept a name; a stated home on the map clashes with
  the candidate's off-map home.
- **Open questions left in the design** (its section 8), none decided:
  - The polish invents facts the record doesn't give (an age, a former place, wages sent home).
    Tell it to add nothing, or is the colour wanted?
  - One form of address for everyone: the countess is shown "my lord" for her husband. Should
    the form depend on who is speaking?
  - Situations don't change: the cook is "recently joined" for ever, and the earl still means
    to enlarge the house after it is enlarged.
  - Outdoor servants who live out have nowhere to live (deferred by the user).
  - Appearance is static; temporary visible changes might be derived from state instead.

### B12. Person aspects

- **Why:** characters' state never changes. A judge's summary said Lady Claudeworth was "evening
  gown on, hair done", but only the room's aspects could be recorded
  (`old-test-runs/claudeworth-stores-phase6`), and a cook sweeping the flue stays clean.
- **Design:** [person-aspects-design.md](archived/person-aspects-design.md), with the user's decisions of
  2026-10-20. People get open, keyed aspects that everyone present sees; `spend-time` changes
  the worker and the people named in `on` who are there at the end; the nightly steward removes
  sleepers' aspects that wouldn't last the night. Three phases, tested with a fixture world.
  **Done (all three phases), mock-tested only:** the fixture is `test/fixtures/dressing.edn`
  with `test/manor/scenarios/dressing.clj` and `test/manor/person_aspects_test.clj`. The design's
  defaults were taken as written (the name aspects, the cap of 4, only the judge, steward, views
  and operator see them, people made during a run start with none). Every activity with time worked is
  now judged, even at an empty place, because the worker can change. Not yet seen: how a real
  judge and steward handle people (a short real run of the fixture or Claudeworth, with the
  user's go-ahead).
- Follow-ups, from the same decisions:
  - **Private states:** moved to B13 (inner state), with the user's decisions of 2026-10-22.
  - **Fixed keys alongside open ones:** some keys always present for everyone (`:dress`, say),
    with the rest open as now. It would give the views a stable order and let the steward or
    code treat known keys predictably.
  - **Appearance worded as habit:** the people writer (`manor.core.people` polish and appearance)
    may need to write changeable things as what's usual ("usually in a print frock and
    apron"), so the fixed baseline doesn't contradict aspects. Check what it writes for
    clothing first.
  - **Bystanders:** whether the judge may change people present who weren't named (soot over
    everyone in the kitchen while the flue is swept), and how to keep that from becoming a
    licence to change everyone in the room.
  - **Quick changes:** a free or short way to change your own state ("taking off my apron")
    instead of half an hour of `spend-time`, perhaps like quick put-away jobs. Deferred as too
    complex for the first build.

### B13. Inner state

- **Why:** characters have no inner state. Nothing records that a rebuke stung, that a day at
  the copper left someone aching, or that a worry kept them up.
- **Design:** [inner-state-design.md](archived/inner-state-design.md), with the user's decisions of
  2026-10-22. A private `inner` state per person, deliberately generic (moods, preoccupations,
  physical things that don't show): a few fixed keys (`mood`, `body`, `mind` for Claudeworth)
  plus up to 2 open ones, as short judged phrases with no meters, levels or automatic fading.
  The work judge, a new conversation judge (one call per conversation) and the nightly steward
  change it; the person only reads it. About 5% more per run. Three phases. **All three
  built** (data, views, the work judge, Claudeworth's `:inner` and rules; the conversation
  judge; the nightly steward, which now sees everyone asleep or hibernating and updates their inner
  state for the night that passes),
  first checked in a 13-round real evening run (`old-test-runs/claudeworth-inner-state-evening`:
  no failures or leaks; the steward's instructions and hibernators were revised after it). Next:
  a morning run, to see the conversation judge on a full day's talk and whether characters act
  on their inner state. The defaults in its section 4 were taken as written.
- Follow-ups, from the same decisions:
  - **Do characters act to improve their state?** The hoped-for result is that they do,
    through ordinary actions (resting when tired, seeking company when low, keeping away from
    someone who upset them), with no "improve my state" action and no instruction to manage
    it. Investigate after the first real runs with inner state: have a model read the
    transcripts' thoughts and actions beside the inner state shown at the time (no phrase
    matching), and report examples and whether the rules' wording needs a nudge.
  - **Periodic reflection** (the design's option C), only if the judges leave gaps: overheard
    remarks, news, long waits, states that never change, people who never sleep. A few times a
    day, one cheap call per agent over only their own visible events since the last pass sets
    their inner state. It has the same shape as B2's rolling summary, so one call could do
    both, and later update situations (people open question 7) or suggest small goals. About
    4% more per run at once every 6 rounds per agent.
  - **How people regard each other:** B18 (relations).
  - **Overhearing:** whether the conversation judge should also change people present who
    weren't members.
  - **Serious harm** (plots, fights, injury, illness, death): no special guidance or limits for
    now. If a judge decides something grave happened, it stands. Revisit only if it causes
    problems in the simulation.

### B14. Visits and guests

- **Why:** nobody could come to the manor except candidates and couriers. The household couldn't
  have anyone to dine or to stay, and the medium household's son had no way to come home
  (household proposal, decision 6).
- **Design:** [visits-design.md](archived/visits-design.md), written and revised with the user's
  answers on 2026-10-23. **Phase 1 is done** (guests in the world: `invite` with `who`,
  operator visits, managed calendar entries, the all-day hibernation guard), and so is **phase 2
  part A** (guests from elsewhere: world-file `:away?` characters and the son, the operator's new people,
  arrival at the meeting place, `you.visit`, the shared `take-leave`, `away-acquaintances`) and
  **part B** (`invite`'s `person` and the invitation judge), and **phase 3** (authored visits: a
  world file's `:visits`, made at a fresh run's start; the medium household's son comes home from
  Eton on 20 December). **All three phases are done, mock-tested only:** a short real-model check,
  including the design's one look at a judge-made guest, waits for the user's go-ahead. It covers:
  - an `invite` action for anyone (in person, by post from the post office, or by any
    messenger present) and an operator `schedule-visit` for secret visits, making one visit record,
    scheduled by code with configurable lead times;
  - an invitation judge that settles who a description means ("my father, Baron von
    Visitsworth"): an existing person, or a new one written and spawned `:away`;
  - away characters in world files (the son), never evicted, and authored visits in world files
    (the son's homecoming); valid past visits are skipped after the final `:start` override,
    with no catch-up, and `:leave-out` drops omitted guests and trims their audiences;
  - villagers kept awake all day when invited, coming by themselves;
  - guests from elsewhere appearing at the meeting place, seen only there and by the host;
  - guests leaving when they choose with `take-leave` (no timeout, no `send-away`).
  Final user fixes are implemented and covered offline: scheduling a guest already staying from
  elsewhere sends no guest calendar entry; a three-round medium-household homecoming replays
  exactly. Bedroom lists intentionally show all active assigned sleepers, even secret guests;
  invitation/calendar privacy otherwise stays unchanged.
  Physical-status integration is mock-tested: disabled movement/unconsciousness blocks automatic
  arrival and departure, death ends/lapses visits without a return, sight filters arrivals and
  departure memories, and in-person invitations cannot transmit muffled speech.
  It shares hiring's arrival and departure code but keeps separate tools. Three phases; section
  13 records the decisions; none are open.
- **Deferred, by the user's decision:**
  - **Coherent comings and goings:** a railway station, a hired fly or the guest's own
    carriage, timetabled arrivals, luggage and attendants. Until then guests from elsewhere
    appear at the meeting place and vanish when they leave.
  - **Replies and refusals:** an invitee who declines, proposes another day or doesn't answer.
    Until then every invitation is accepted, whoever is invited, and anyone may invite.
  - **A larger postal or remote communication system:** letters as items, postal transport
    and delivery, telegrams, correspondence with people elsewhere, with invitations as one kind
    of message. A stopgap is built: the postmistress's `dispatch` takes a letter off the map
    so it isn't carried about forever (`manor.features.post`,
    `docs/investigations/letters-and-post-investigation.md`); nothing arrives and no reply comes.
- **Also deferred (design section 14):**
  - cancelling invitations in-world;
  - invitations to places other than the manor;
  - a `recommend`-like query for guests;
  - postage costs;
  - per-place travel distances for people from elsewhere.

### B15. Physical status

- **Why:** nothing physical holds anyone. A bound butler can walk away, a gagged one can still
  talk, nobody can die, and an act on someone (`spend-time` with `on`) lands only when the job
  ends, so a fleeing burglar can't be stopped. Murders, burglaries and the like need it.
- **Design:** [physical-status-design.md](archived/physical-status-design.md), written with the user's
  decisions of 2026-10-24. **Phases 1–2 built and mock/offline-tested:** statuses, death,
  impediments, faculty enforcement and perception, the work judge, immediate `act-on` with
  held-item transfers, and nightly recovery. The burglary mock night covers binding/gagging,
  silver theft, a footman's seizure and recovery of jewels, coming to, an ankle easing without
  ropes untying, replay equality and no muffled-word/blind-view leaks. The contract is in
  `scenario-authoring.md`. It covers:
  - fixed faculties with levels that code enforces: movement, grasp, speech (impeded or
    disabled), sight, hearing and consciousness (disabled only), each with an optional cause;
  - death as `:status :dead`;
  - open impediments as a new subcategory of person aspects;
  - `act-on`, an immediate act on other people, judged within the turn, which may move held
    items;
  - the work judge setting all of it, and the steward clearing or easing it overnight;
  - one perception hook in `emit!` for sight, hearing and the unconscious.

  **Real-model compatibility smoke check passed:** the user's requested four ordinary
  Claudeworth rounds, 121 calls ($0.04536), nine work judgements and seven conversation
  judgements, no engine errors/forfeits/failed judgements, exact replay. Bridge calls were
  stubbed; ordinary argument/limit rejections were handled and play continued. Preserved in
  the physical-status worktree at `old-test-runs/physical-status-4round-real-1792872662451/`.
  **Optional follow-up, requiring fresh go-ahead:** a targeted real-model burglary/overnight
  check for sensible physical outcomes, immediate versus timed actions, steward recovery and
  behaviour/privacy. Those were covered by mock tests, not this ordinary morning run.
- **Deferred (design section 13):**
  - dead bodies as items that can be carried, hidden and found: replaced by custody phase 2
    (docs/archived/custody-design.md): the dead stay agents and are carried with `take-hold`; hiding and
    finding a body aren't built;
  - arrests (a constable, a lockup): taking someone is custody phase 2 (`take-hold`); a lockup
    isn't built;
  - impeded sight and hearing;
  - the posts of the dead;
  - dragging people: custody phase 2 (`take-hold`, judged `put-down`), mock-tested;
  - combat resolution beyond the judge.

### B16. Following: done

- **Why:** someone told "follow me" couldn't. Turns run one after another, so by the time they
  acted the other had gone, and they chased each other round the house (Emily and Dorothy Smith
  in `runs/claudeworth-medium-20261024-235343`, 19 Dec 09:00-10:00).
- **Built:** `follow {who}` and `follow-stop`, free, also offered in conversations' speaking
  turns, so someone asked to come along can follow in the same line. Followers go with the
  person they follow on every `walk` and `travel`, at once and within that person's turn; a
  busy follower stops their work to go, and one who can't (asleep, unable to move, no longer
  with them) is left behind and stops following. Contract under Locations in
  `scenario-authoring.md` (`manor.core.custody`, formerly `manor.mechanics.following`). Mock-tested only so far.
- **Asking along, built:** `ask-along {who, text?}`, free, on a turn and on a line: each person
  asked answers at once, within the asker's turn, with `come-along` (they follow) or
  `stay-behind`, so someone setting off knows who is coming instead of weighing whether to go
  alone. It is the first `:ask` action (`manor.engine.ask`; "Asking within a turn" in
  `scenario-authoring.md`). Mock-tested only; an interpreter case for it (`dev/plain_cases.edn`)
  isn't written.
- **Not done:** a real-model check of whether agents use `follow` when asked to come along, and
  `ask-along` before setting off. (The
  village scenario's `move` takes followers along since custody phase 1, docs/archived/custody-design.md.)
- **Custody** (docs/archived/custody-design.md, section 8): phase 1 (the key) and phase 2 (taking people:
  `take-hold`, `moved` naming people, judged `put-down` of a person, carrying the unconscious
  and the dead) and phase 3 (taking fixed things: `take-hold` and judged `put-down` of a fixed
  thing, `heavy` in `carrying`, "moving the wardrobe" to others) and phase 4 (works: the `move`
  kind and `:loaded` gone, an away alter's thing taken with `take-hold`) built and mock-tested;
  short real runs of phases 2 and 3 done (design section 10). Left (design archived):
  - A real run of phase 4 (an away alter's thing taken with `take-hold`).
  - Someone taken off the map with `take-leave`: whether they can be sent for, invited or come
    back, what their visit and post become, whether the leaver's return brings them.
  - Furniture taken off the map by someone who leaves: set it down, or refuse the leaving?
  - Taken people still talk in `converse`; custody isn't consulted there.
  - Hiding and finding a body (`find-person` finds the living only).
  - Handing a bound person to another needs `put-down` then the other's `take-hold`; a helper's
    own `take-hold` of a thing being moved is refused, so help is only words in `doing`.
  - Whether `take-hold` folds into `act-on` (design decision 5); vehicles, and a custodian that
    is a thing (design 2.1: `custody/party` walks only through people).

### B17. The rest of the prompts in templates

- **Why:** to read and tune every prompt in one place, and let a setting pack reword any of it.
- **Now:** every block of instructions and every tool description of the household mechanics
  and builtins is a template (`docs/prompts.md`). Request framing (section headings, the
  conversation rules), replies, rejection reasons, narration and view text are still code.
- **Approach:** `docs/prompt-extraction-design.md`: the framing as templates first, then
  message catalogues for short strings if wanted. It has open questions for the user.

### B18. Relations

- **Why:** nothing records how one person feels toward another. A rebuke can set someone's
  `mood`, but not who it was toward or why, and that fades from view once the events window
  moves on.
- **Design:** [relations-design.md](archived/relations-design.md), with the user's decisions of
  2026-10-29. Each person keeps, per other person, a queue of the last 20 judged feelings
  (`{feeling, because}`), added (never edited) by the conversation judge and the work judge
  among the people they already judge. The view shows the latest 3 toward each person present,
  under `you.feelings-toward`. No new calls. **Built;** first real run
  `old-test-runs/claudeworth-relations-morning` (6 rounds): no leaks or failures, about 80
  tokens a view. Open from it: the judges add an entry for nearly every civil exchange, and
  `because` sometimes calls the holder "her" instead of "you" (3 of 26) or mixes the two up
  (1 of 26). See the design's "The first real run".
- Follow-ups:
  - **`recall`:** a tool for looking up more about someone: at first every entry toward them,
    later more (where they were last seen, what was said). It would cover people who aren't
    present, whom the view doesn't show.
  - **Cleaning up descriptions:** once starting relations exist, move feelings toward
    particular people out of personas and situations into them.
  - **Third parties and overhearing:** feelings toward people only talked about, or from
    witnessing others (a quarrel in the next room), are out of scope for now (B13's periodic
    reflection would be the natural place).

### B19. Finding and recording inferred things (possible additions)

- **Why:** `runs/claudeworth-medium-20261107-132710`. Mr Merrick's timed work in the pantry used
  "the household book", which wasn't in the scene; the work judge accepted it as an inferred
  everyday object but recorded nothing ("it doesn't seem to be listed, so I can't change it"), so
  the copied plate tally lived only in narration, and later finds matched the only tracked
  household book, carried off by Lord Claudeworth elsewhere. The finder's `inspect`
  (`docs/archived/find-context-design.md` phase 3) now lets it see that; these would go further.
- **Work-judge rule: done (2026-11-07).** `scene.md` has a fourth `made` source: an everyday
  object the work used that had no record, when the work leaves something in or on it that
  someone will come back for. Checked on Merrick's two jobs, 3 samples each
  (`old-test-runs/scene-b19-*`): counting against the book recorded nothing (right); copying the
  tally into it gave Haiku a pantry aspect 2/3 and DeepSeek a made "Household book" 3/3. The
  judge can't see things elsewhere, so a made item may duplicate one (DeepSeek's would, beside
  the account book Lord Claudeworth carried): next, a duplicate check (below).
- **Duplicate check for made items: built (2026-11-07).** When a work answer makes an item with no
  `from` or `taken` (about 8 of 104 jobs in that run), the judge reviews it once with the
  finder's candidates and one `inspect` (`manor.judging.made-review`): new (fine for
  things of which there are many, a loaf), or the same as a candidate; if that's not to hand
  nothing is made and the summary says so. Aspects of things not to hand are never changed.
  Checked on Merrick's job-3123 and Ivy's loaf, 3 samples per model
  (`old-test-runs/made-review-*`): every loaf reviewed stayed new; DeepSeek's household book was
  kept new twice (it reasoned the pantry's book is a different one from the baroness's) and
  dropped as the account book once, with a fitting summary. Open: when a thing is dropped, other
  effects of the work stand (an ink stain from copying that didn't happen).
- **Finder candidate search:** a lookup tool (`ask-structured!` `:lookups`) that searches all
  items by keywords the finder proposes, to build its candidate list instead of the 60 most
  recently touched.

---

### B20. Works: installing, moving and removing things

*Since custody phase 4 (2026-11-11, docs/archived/custody-design.md) there is no works `move` kind:
moving a thing is `take-hold`, walking and `put-down`. Notes below on moves are history.*

- **Why:** fixed things (a piano, a range, a gasolier) could never change: `take` refuses them
  and `spend-time` makes only passing changes. A household that means to improve its house
  needs lasting changes, done by the right hands or botched by the wrong ones.
- **Design:** [fixtures-design.md](fixtures-design.md), with the user's decisions of
  2026-11-07. **Phase 1 is done, mock-tested only** (no real-model check yet): `plan-work` and
  the works judge, `order-work`/`accept-work`/`decline-work`/`cancel-work`, `do-work` as a
  timed item job, the scene judge's `work` entry deciding install, move and removal, the early
  reminder, a calendar entry, hibernation and tradespeople staying, the rules and `take`'s
  pointer, and a scripted day moving the china cabinet end to end. Contract under Works in
  `scenario-authoring.md`.
- **Phase 2a** (mock-tested): `from` on `order-work`, `revise-work` haggling, payment
  on acceptance with the labour to the worker's purse.
- **Phase 2 is done** (mock-tested, no real-model check yet): 2b the order book, 2c
  tradespeople: the works judge's `household`/`trade`, the plan's hint to `recommend` that trade
  and `send-for` with the work's id, a tradesperson from elsewhere staying while a work is offered
  to them, mock days with a gas fitter sent for and paid, and a housemaid botching the gasolier.
- **Phase 3 is done** as far as the user wants it: works in the panel's scene view (a works
  panel, room badges, inspectors). Operator tools are left out.
- **First real runs (2026-11-08):** works were planned, tradespeople found and sent for, and a
  work ordered, haggled and paid; nothing carried out yet. Two guidance fixes followed (where a
  work goes, prices agreed in talk). The problems found are listed in
  [works-run-review-2026-11-08.md](investigations/works-run-review-2026-11-08.md), for planning fixes.
- **Works away phase 2 is done** (mock-tested): `alter` and `fabricate` here, `install` with a
  target (a delivered thing brought and fitted), per
  [works-away-design.md](archived/works-away-design.md) section 8; away (its phase 3) next.
- **Works away phase 3 is done** (mock-tested): works done away at the worker's own place
  (loading, leaving with a return time, the return judged once and the thing left fixed at the
  meeting place); the finder's props rule and a short real run (its phase 4) next.
- **Works away phase 4's code is done** (mock-tested): the finder makes no conveyance, animal or
  large arrival unless listed or carried; works texts no longer depend on a name's number. Its
  short real run waits for the user's go-ahead.
- **Still open from that review** (as it recorded them on 2026-11-08; not rechecked against the
  work since, so confirm each before fixing):
  - The worker isn't told the materials are there (item 4): only `order-work`'s doc says a paid
    work's materials are supplied, and the worker went looking for bricks with `find`.
  - Building done with `spend-time` outside works (item 5): the scene judge records a laid
    course of bricks as aspects, so the record and the story drift apart.
  - The planning judge's prices are inconsistent, and an install's materials leave out the
    thing installed (item 6): three plans for one range at £115, £12 and £21.
  - Duplicate plans for the same job (item 7): plans are private, so two people plan one job.
  - One phase of two hours and one worker per work (items 8 and 9), as designed for now.
  - No judged `do-work` outcome seen on a real model (item 10): whether the scene judge weighs
    the worker's fitness against the luck sensibly.
  - Judge answers over their length limits, each costing a retry (item 16); also seen in the
    sending-for run (its 12 errors).
- **Next:** fixes chosen from that list; phase 4 (several phases and workers, lead times) later.
- **Open from works away** (archived/works-away-design.md section 9): whether everything
  brought back belongs at the meeting place or a work should name where its result is left; and
  whether `alter` here should be allowed on a thing that isn't fixed.

### B21. Sending for people: one path for staff and tradespeople

- **Why:** `recommend` with `position` and with `trade` made two kinds of record that arrived and
  were dealt with differently, so one wrong choice in a conversation sent everything after it down
  the wrong path (works review items 11 and 14). Visitors staying the night had nowhere to sleep
  (item 13).
- **Design:** [sending-for-design.md](archived/sending-for-design.md), with the user's decisions of
  2026-11-08: `recommend {wanted for}` and a judge for who is meant, one contact record, `send-for`
  for everyone (2 hours, not turn-ending, offered on speaking turns), arrival as a `:caller`
  settled by `engage` or `order-work`, belongings that suit the person, visitors who decide when
  to go, and lodging marked in world files. Phase 0 done: speaking turns take `recommend`,
  `send-for` and the place tools from the scenario's installed actions, and `send-for` is free
  (mock-tested). Phase 1.1 done: `manor.features.contacts`, the recommendation judge,
  `recommend {wanted}` beside `position`, `:wanted` per knower, `send-for {id about?}` (2 hours),
  the `:caller` role (mock-tested). Phase 1.2a done: the arrival situation from
  `situations/sent-for.md`, the arrival event and `you.visit` saying what about, the `:caller`
  text, no idle departure (mock-tested). Phase 1.2b done: `engage`, `accept-place`, `decline-place`
  and `send-away` take contacts here by `:sent-for` with no post, refusing everyone else; accepting
  ends the visit (mock-tested). Phase 1.3 done: the candidate pool is gone; `recommend {wanted for}`
  only, contacts own all six tools, new contacts bring first-arrival belongings (mock-tested).
  Phase 1b done: locations with `:lodging true` where anyone may `sleep`, named in the refusal and
  the rules; the Crown's back chamber in the three Claudeworth worlds (mock-tested). Phase 2
  done: the writer decides belongings from line and wanted (a box and marked character for
  someone seeking a place, tools for a tradesperson), the marker is `:reference?` and the item key
  `:contact-id`, the mock polish varies with the line (mock-tested). Phase 3
  done: one rules section (`rules/sections/sending-for.md`, `contacts/rules`) in every ruleset world,
  the docs, worlds' comments and (then) GM texts, `scenario-authoring.md` ("Sending for people") and
  `prompts.md` brought into line (mock-tested). Merged to master 2026-11-09.
- **First real run (2026-11-09):** the path worked end to end (four recommendations, two hired, a
  tradesperson came and left by himself). Problems found, with the user's first thoughts, are in
  [sending-for-run-review-2026-11-09.md](investigations/sending-for-run-review-2026-11-09.md).
  Not yet seen in a run (its B4): someone staying the night in lodging, the judge picking
  someone on the map for a job, `appoint` tried on a caller, a caller leaving and coming back
  with a return time.
- **Paying people:** [payments-design.md](archived/payments-design.md), with the user's decisions of
  2026-11-09: `pay {to amount for from?}` to anyone, here or not, also on lines; every payment,
  `pay` or automatic, narrated with one `Paid:` line; household payments in its book; shop money
  still vanishes; no double-payment guard. Phases 1 and 2 done; a first real run (8 rounds) used `pay`
  for wages, a sweep's fee and a job, with no rejections and no paying twice (design section 9).
- **Moving fixed things (review B3):** done and mock-tested, merged 2026-11-09
  (fixtures-design decision 13; since custody phases 3 and 4, by `take-hold` and walking, not a work): `fixed` in the view, `take`'s refusal giving the steps, open
  works public in the home and given by anyone, one open work per thing, the judge setting a
  work's length (30–120 minutes). A real-model check is next.
- **Goods taken or made off the map: built** ([works-away-design.md](archived/works-away-design.md), phases
  1-4 and follow-up fixes, mock-tested; one real run in `old-test-runs/works-away-quince-first-check`
  that didn't reach the away path; since custody phase 4 an away alter's thing is taken with
`take-hold`, not loaded by `do-work`). **The away flow itself (taking, leaving, the return) is not
  yet tested with a real model:** an away day is 48 rounds, so it needs a longer scenario or a
  deliberate test harness, later. **Altering the building itself: built** (`alter` with no target
  changes the place's aspects, and its desc and detail through `items/redescribe`, merged from the
  `descriptions` branch; 2026-11-10, mock-tested; design section 8, "Place alters"); no real
  model has planned one yet. Descriptions' first real check: `old-test-runs/descriptions-gate-first-check`.

### B21a. The activity check: less strict (done, 2026-11-09)

- **Why:** in the two claudeworth-small runs of 2026-11-09 the activity check
  (`judges/activity-check.md`) refused much ordinary work done here with a small step elsewhere
  (serving at table then washing up, raking a grate then taking the ash down) and parts of a place
  it guessed were elsewhere (a public house's cellar, a bed, a cart), and its corrections told
  agents to "collect goods with item actions", as if those could move fixed things.
- **Change (prompt only):** judge the *main* activity; refuse only travel and errands, moving
  things to another room or place, following someone, beats or laps that leave the place, tours of
  several rooms, and work set in another named room; accept a small step elsewhere before or after
  (the agent does it separately), spots the proposal doesn't place elsewhere, a beat about this
  place and listed stores. A refusal's correction says to go to each place with movement actions,
  and to plan a work to move a fixed thing; it asks for under 250 characters (the schema's limit is
  300). No code change: an accepted answer's `reason` is not shown to the agent
  (`resolve/admit`), and the prompt doesn't ask for one.
- **Evaluation:** `dev/activity_check_eval.clj` with `dev/activity_check_cases.edn` (64 cases: 48
  from the two runs, 16 written by hand; 8 marked ambiguous), the real judge model, 3 calls a
  case. Before: clear cases 81/112 at 2 calls (accept 45/72, refuse 36/40). After, two runs of 3:
  clear 167/168 both times (accept 107/108 and 108/108, refuse 60/60 and 59/60), no malformed
  answers. The ambiguous cases still split (9/24), mostly multi-room cleaning read either way.
- **Merged with informal pay's rule:** the check also refuses an activity that is only paying
  money (counting out coin, settling a bill or wages), pointing to `pay`; a ledger entry is not
  paying. Four paying cases (`p1`–`p4`) were added, and `r35` (counting £8 2s into his own hand,
  then the cart) relabelled to refuse. On the merged prompt, 3 calls a case: clear 177/180 (accept
  111/114, all three misses `r35` before relabelling; refuse 66/66), the paying cases 12/12;
  $0.03.

### B22. The architect: plan check, schemes of rooms, then a wider structure

[Architect follow-up](architect-follow-up.md) preserves the recovered conversation's wider
scope, open decisions, implementation limits and verification caveats. The list below is the
summary, not an implementation specification.

Building added one room per plan, checked only for structure, so agents described several rooms
in one plan ("Offices with cook's bed over", a "Kitchen wing" with a scullery and larder behind),
built as a single location whose description promised rooms the map didn't have.

- **Done (2026-11-09): the plan check and one-room guidance.** A light judge of `draw-plans`
  (`building.plan-check`, `judges/plan-check.md`) refuses only what can't be built as described:
  one room described as several, a change to rooms that stand, a door between floors with no
  stair; it allows the unwise and leans towards allowing. Ten cases from the small house's runs,
  judged by deepseek-v4.1-flash: `old-test-runs/plan-check-judge-*` (about $0.02 in all; one
  borderline miss, a "kitchen wing" whose scullery and larder "lie behind", allowed once).
- **Done (2026-11-09): schemes of rooms.** `draw-plans {for rooms}` draws up to six rooms in
  building order, later rooms joining earlier ones by name; each is its own plan, priced and
  commissioned separately, and waits for the rooms of its scheme it joins (`:after`). Argument
  decoding now normalises nested keys too.
- **First real run (2026-11-09, `old-test-runs/claudeworth-small-plan-check-schemes-9-rounds`,
  9 rounds, $0.21 at the cap, deepseek-v4.1-flash-1017 on inference-net).** Pugh drew a six-room
  scheme (kitchen, scullery, larder, back stair, landing, cook's chamber) as six plans, and the
  kitchen was commissioned and built onto the passage. The judge was too strict at first: it
  refused three sound schemes because a description named the rooms its doors led to, which
  cost Pugh four tries over two turns and two hours of game time. The prompt now says doors go both
  ways and that naming neighbours is fine; Pugh's refused calls and the earlier cases then
  passed (`old-test-runs/plan-check-judge-run-cases-*`). The one remaining refusal is defensible
  (a larder "kept off the kitchen by a lobby" with no lobby entry). Also seen: Pugh commissioned
  the kitchen himself from household funds (item 5), and Lord Claudeworth guessed a plan id
  (`kitchen`); `commission` now lists the plan ids you hold.
- **Recovery (2026-11-10):** kept the permissive prompt and engine-marked cross-floor doors
  (outside counts as ground), removed the experimental `reasoning` answer field and its prompt
  instructions. The answer is just `allowed` and an optional refusal `reason`; normal run
  reasoning remains configurable, default `low`. The worktree's local config was still `none`
  and is now `low`. Do not rely on the last low/none comparison: both `plan-check-eval-low-1`
  and `plan-check-eval-none-1` recorded effort `none`, and each had 60 invalid-answer replies
  involving the experimental field's 400-character limit. Paid evaluation logs and the
  pre-recovery patch are preserved in the main checkout's
  `old-test-runs/architect-judge-recovery/` (eval-6 was copied, its original left untouched).
  No new paid run during recovery. Full offline suite: 628 tests, 11,265 assertions, no
  failures/errors, including the real local architect MCP and multi-room construction checks;
  added schema and cross-floor regression tests, and restored an unrelated replay assertion
  dropped by the earlier patch. Further judge tuning is deferred, not a prerequisite to use.
- **Next, not started:**
  1. Floors: allow a known list (`:basement` … `:attic`) or any floor, not only those the house
     has; perhaps `:outside` for outbuildings and garden buildings. Also resolve floor semantics
     and, separately, detached buildings, other domains and connections outside the home area.
  2. The new room's `:kind` from the plan (bedroom, stair, kitchen…), so a new bedroom counts as
     one for `sleep` and the household's bedrooms.
  3. Remodelling: works that change a standing room's description or kind, or remove it.
     Merging, splitting, replacing and changing connections were also discussed, not specified.
  4. The reference library: replace the Ashcombe documents with a curated, per-setting one.
  5. Perhaps restrict the architect commissioning his own plans from household money for a fee.
     This needs a decision: all characters may currently spend household funds by design.
  The grandiose/“mad lord” permissiveness test was optional and skipped with the user's assent;
  it is not a prerequisite to proceeding.
- **Spending the whole account on one scheme — investigation only:**
  [claudeworth-spending-investigation.md](investigations/claudeworth-spending-investigation.md) found that the
  `grand` size is priced at exactly the starting household account, and that characters persist
  with a commission they can't afford, narrating deposits that change nothing. Options it lists,
  none approved: a top price below the whole balance, a building budget apart from household
  money, a refusal that names the remedy (a cheaper size or a redraft), and a matched comparison
  of models.

### B23. Descriptions that change: built (2026-11-10)

- **Done (branch `descriptions`, mock-tested):** [descriptions-design.md](archived/descriptions-design.md).
  Writing rules (no state in names; each fact in one place); the scene judge's `redescribed`;
  the place reviewer after works and on the operator's `review-place`; claudeworth-small's gate and
  rooms rewritten. Next: a short real-model check, and works `alter` on a place (goods-off-map).

### B24. Containers as stores: phases 0 to 2, the steward's half of 3 and the revisions after the real checks done, the rest designed

- **Design:** [containers-as-stores-design.md](containers-as-stores-design.md). Every container
  is a store: no `:store`, `:keeps` or `:serves`; judges and `find` see what is in every
  container at the place; agents are told how many things a closed one holds; a tidy judge
  keeps `stock` and `lacking` true after things are put in or taken out. From the missing
  sirloin of `runs/claudeworth-small-20261110-131008`. Agreed with the user (2026-11-10), on
  branch `containers-as-stores-design`. Phase 0 (the small fix) is built and mock-tested:
  judges and the finder see inside every container here, closed ones show `holds`, and no
  container's aspect or description states its contents. Phase 1 (one kind) is built and
  mock-tested: no `:store` or `:keeps`, `stock` and `lacking` for containers only, one
  `here.items` list, `containers` for the judges, absorbing gives the container's `stock`, a
  container with stock never vanishes unaccounted for, works may target containers, the 43
  bundled stores migrated. Phase 2 is built and mock-tested: the reducers mark a container
  dirty when a deterministic action changes its contents, and at the next round start a tidy
  judge (one call per place, operator-only `:items/tidied`, nothing narrated) may fold minor things
  into `stock` and correct `stock` and `lacking` on any container there; the quick put-away job
  is gone. Phase 3's steward half is built and mock-tested: the nightly steward sees every
  container at the place with all it holds, takes old things inside any of them as candidates,
  may fold a candidate into any container there (giving its `stock`), and keeps `stock` and
  `lacking` true on all of them. After the real checks (2026-11-11): the tidy judge and the
  steward fold in two passes (what goes together first, then one generalising `stock`), arrival
  belongings write `stock`, and the activity check sees the room and refuses work whose main
  material isn't here, without saying where it is (design doc, section 8, "Revisions after the
  real checks"). Next: phase 4's real run (needs the user's go-ahead), which
  also shows whether widening what may be absorbed (phase 3's other half, not built) is wanted.

### B25. Compressed llm log: done (2026-11-11)

The llm log is zstd-compressed in `llm/day-NNN.PP.edn.zst`, one file per game day and a new part
each time a run opens its log (78x smaller on a 65-round run); `store/read-llm` and
`store/reduce-llm` read it, `clojure -M:llm-log compress <run-dir>` converts an old `llm.edn`.

Not done: the transcript and cache report still read the whole log (parsing, not decompressing, is
the cost: about 25 s for 245 MB). If that grows painful, write the transcript per day too.

### B26. The plain interface: a smaller interpreter prompt, then the default mode

The interpreter guide, the two modes (`:plain-calls :first`, the default, and `:chain`) and the
harnesses are built (docs/plain-interface-design.md, section 18; docs/plain-harness.md). Next:

- **Cut down the interpreter's prompt** (phase 4 of the design). Measured on a 4-round first-only
  play (38 interpreter calls, 18.3K prompt tokens on average, 96% from cache): the tool
  descriptions of 39 tools about 8K tokens (31,000 characters), the rules about 6K (23,000
  characters; the largest sections are Money and shopping 3,500, Finding people and sending for
  them 3,400, Things 2,800, Building 2,000, Getting about 1,900), the preamble, guide and
  several-things about 2K, the agent's own part (calendar, recent events, view, words) about 1K at
  the first message, and about 0.6K more with each later message of a turn (tool replies, the view
  sent again when it changed). The character's own prompt was 10.9K. So about 86% is the same for
  every agent, and the rules and the tool descriptions largely say the same things twice, the
  rules to a character ("you"). Approach: write the rules for the interpreter alone as
  `interpreter/rules/...` variants (the audience lookup reads them with no code change; a file
  missing there falls back to the `:tools` one), keeping only what decides a call (which tool,
  what combines, what an argument means) and dropping what only a character needs (why one would
  send for someone, how to behave); consider trimmed tool descriptions for `:interpreter`
  (`a/->tool` already renders them for that audience, and `prompts/docs/` has no `interpreter/`
  variants yet); and consider whether a walk's long JSON reply needs to stay in the session after
  the fresh view is sent. Check each cut with the cases under both approaches
  (`clojure -M:plain-cases run --approach first` and `--approach chain --effort medium`, results
  to compare in `docs/plain-review/consolidated/`), since a rule that looks like character advice
  may be what picks the tool. Cost matters less than it looks (the prefix caches, about $0.0004 a
  call); the gains are latency, attention, and room for a dearer interpreter model.
- **Which mode is the default.** `:first` for now. In the one 8-round head to head, `:chain` (the
  interpreter at medium effort) did the same work a turn in about a quarter fewer messages but
  spoke words the character hadn't given more often (3 of 44 lines against 1 of 34). Repeat it
  after the prompt is trimmed, with the same effort on both sides, before changing the default.
- **Known and left:** the once-a-turn limits on `say` and `converse` caused most rejections in
  both head-to-head runs (an engine rule, untouched); under `:first` the interpreter sometimes
  writes "placeholder" or a composed line into its marking calls (dropped by the driver, harmless,
  but a sign the empty-arguments instruction fights the tools' required arguments: a structured
  field would be cleaner); characters still give a topic without words; the feedback to the
  character is still the raw call and JSON reply (the presentation layer, phase 6); "a round
  again" isn't built; cases use only claudeworth-small and stop after one message.

### B27. Selling from anywhere: phases 1 and 2 built, a first real run reviewed (2026-11-17)

Design, the user's decisions and the run: [selling-design.md](archived/selling-design.md). Anyone sells
with `quote-goods` from a supply where they are: an open shop's `:store-profile`, or a thing with
a `for-sale` aspect (a basket in its seller's custody). The appraiser reads either as a profile
and sets the price; a thing's sales go to the seller's purse, a shop's still vanish. Someone sent
for to sell arrives with a `for-sale` thing (the belongings writer) and may have a purse (the
recommendation judge). First real run: `old-test-runs/selling-check-gardener-first-run`, staged by
`dev/selling_check/check.clj`; a market gardener quoted from his basket and the household bought
with `buy`, nobody using `pay` for goods. After it, a quote states its unit price and its total,
and `quote-goods` says it is for whoever is selling. Since (2026-11-18): only a shop's keeper sells
from it while they are there (selling-design section 14), after customers quoted the shop's goods
to the shopkeeper in real runs; `find` places things and never moves them, and part of a counted
lot moves with `amount` ([archived/find-redesign-design.md](archived/find-redesign-design.md),
[archived/quantity-split-design.md](archived/quantity-split-design.md); staged real checks in
`old-test-runs/portion-check-haiku-*-2026-11-18`, by `dev/portion_check/check.clj`).

Left, none started:
- **A real-model check of the new quote wording** (design section 13): whether seller and buyer
  now read the same price.
- **Not yet seen in a run:** a seller coming back, a sale from a thing lying somewhere, two
  supplies at once, `leave`, someone from off the map who comes to buy.
- **Not yet seen with a real model:** the reworded reply to a move with `amount`, a keeper's
  timed work making a thing from the shop's `store-profile`, `find` making something at a shop.
- **Follow-ups decided but not built:** a scene-judge split of a lot in place, and option (b) for a
  renamed remainder if keeping the original id confuses (archived/quantity-split-design.md
  sections 15 and 16).
- **Left out on purpose** (design section 6), to revisit with the user: orders for later from a
  person (a standing order is still talk), the seller naming a price, `for-sale` running down
  after sales, vehicles (a seller speaks of a cart and has a basket), shop tills, one exchange
  tool for sale, barter, `give` and `pay`, and who may set `for-sale` (nothing stops a judge
  writing one; observe first).
- **The keeper rule** (design section 14): only a shop's keeper sells from it while there; may
  be made more flexible later.

### B28. Namespace tiers: done (2026-11-18); one follow-up to assess

`src/manor/mechanics/` became `core/`, `judging/` and `features/`, with the rule that a namespace
requires only its own tier and those below (AGENTS.md, "Namespace tiers";
`test/manor/tiers_test.clj` checks it). `builtins` and `hiring` were split, the engine names no
feature (`:commands`, `:on-start`), and helpers that caused one-function requires moved down.
Behaviour is unchanged.

**Linting: done.** `clojure -M:lint` runs clj-kondo (pinned in `deps.edn`) over `src`, `test`
and `dev` and reports nothing; `.clj-kondo/config.edn` silences only the engine's emit lock, the
`with-run` test macro and the namespace names of the `dev/*_check/` scripts. Getting there fixed
`dev/replay.clj`'s call of `speaking-actions` (an argument short), five tests that used a
namespace they never required, an assertion in `deliveries_test` whose second comparison was
passed as its message and so never checked, and one in `find_test` on a key the request never
has; and it removed the unused requires, bindings and one private function. Offered and not asked
for: `clojure-lsp diagnostics`, which finds public vars nothing uses (kondo sees only private
ones), and a report from kondo's analysis output of the longest functions and largest files.

**The clock is required: done.** It was optional only so that a scenario could run on bare round
numbers ("Round 3", `[r3]`), and `(:clock world)` was tested about ninety times in thirty-odd
files for it. Now every scenario's `:init` returns a clock and a run without one doesn't start
(`engine/init!`); `village`, `treasure`, `quiz` and the test scenario `prize` were given one (a
round is a day in the first two). Every no-clock branch is gone, with the mechanics that refused
to work without one, the journal's every-24-rounds fallback and the feed's blocks of 48 rounds.
`manor.clock` gained helpers that take the world (`now`, `short-time`, `minutes`, `rounds`), so
most callers no longer reach for `(:clock world)`: it is read eighteen times outside
`manor.clock`, each passing the clock on to its arithmetic. Rounds stay the engine's unit;
only showing them to models and people went. The prompts and tools of the mock days of
`claudeworth`, `lodge`, `claudeworth-medium` and `palace` (`dev/prompt_capture.clj`) differ in
one way only: `spend-time` lost its `:available?` check (it asked for a clock), and tools with
one are listed after those without, so the tool now comes second in the tool list and in the
turn reminder, after `pass`, instead of near the end.

**The `install` wrappers: done (B35, Phase 6).** `hiring`, `deliveries`, `visits`, `contacts` and
`works` no longer rewrite the scenario map; each exposes its parts as data or small functions
(actions, adjudicators, a system, hooks, starting state), and `manor.ruleset/scenario` lists them
all in one place, with the replacements and wrappings of `spend-time` and `take-leave` as
explicit steps. The scenario map it builds is unchanged.

Not done (the handoff, now history: [refactor-follow-ups.md](archived/refactor-follow-ups.md)):

- **Optional mechanics.** Every real scenario is on the shared ruleset and has every mechanic;
  only the test scenarios choose. An investigation for the user to decide on, not code:
  - What code exists only for a mechanic's absence: the "does this scenario have X" checks,
    `items/enabled?`, `space/enabled?`, `place-review/enabled?`, nil-tolerant accessors, and
    tests of the "without X" case?
  - What do the small test scenarios (`prize`, `hamlet`) need, and how much slower is a test on
    the `household` fixture than on `prize`?
  - What does generating other scenarios (section A) need: a generated scenario on the shared
    ruleset needs no optionality; a generated ruleset would.
  - Then keep things as they are, or make the ruleset's mechanics unconditional among
    themselves inside `core/`, `judging/` and `features/`.

After the refactor, features require each other in four places only: `contacts` → `visits` (sending for
someone is a visit) and → `hiring` (place offers), `shop` → `deliveries` (goods sent up), and
`appointments` → `hiring` for `not-a-post-reason`.

### B29. Written text: built, a first real run reviewed (2026-11-20)

Design and the user's decisions: [written-text-design.md](archived/written-text-design.md). Items may carry
`:text` (at most 2000 characters), which no view shows; `read` shows it (free), and for a thing
with none asks a reader judge once, keeping its summary (`:summary-cache`) for every later
reader; `write` (once a turn, never on a line) adds words to a thing within reach or makes the
world's blank (`:meta :writing-blank`), with an optional `name`. Written things are never folded,
cleared, divided or kept as an aspect, but may be destroyed on purpose. `:max-queries` is now 20.

Left:
- **First real run done** (design section 11, `old-test-runs/written-text-check-haiku-2026-11-20`):
  characters read and wrote unprompted, and written letters went through the post with their
  text. The reader judge called a sealed letter blank; its instructions are fixed and a probe
  gave plausible content. Still to see in a run: a judged read with the fixed instructions, a
  second reader of a kept summary, something destroyed on purpose.
- **Later** (design section 9): a summary of what someone read kept in their context; naming a
  new written thing from its text with a very small model; a view marker for written things if
  agents don't think to read; the tidy judge clearing very old writing; judges reading `:text`
  when work copies a document; a postal system delivering written things (B14).

### B30. Decision models: the option and the call built (2026-11-30), first used by `walk`

`:decision-model` (CLI `--decision-model`, default `~typesafe/jev-latest`) gives every run a
decision model through OpenRouter's
Decisions API (`manor.io.decisions`); `manor.engine.models/decide!` asks it typed questions
(noul, choice, score), checks every answer's type, counts the cost and logs the call
(docs/reference/actions-and-models.md, "Decision models"). Question templates go under
`resources/prompts/decisions/`. A decision model is required (traversal design, phase 0): an
explicit nil makes the first decision call throw, and every real run, `:pi` included, needs
`MANOR_OPENROUTER_API_KEY` once something decides; mock runs use the free mock.

Left:
- **First use, traversal: built** (`docs/archived/traversal-design.md`, phases 0–6,
  `manor.judging.traversal`, written cases in `dev/traversal_eval.clj`). A walk, and `travel`
  one timed leg a call (section 16), asks whether anyone or anything on the route stops the
  walker; whoever stops them reacts at once (`let-pass`, `stop-them`, or their ordinary tools;
  sections 12, 13, 15). Real runs: stops seen (sections 10, 14, 17); the stopper's words said
  twice was fixed (section 18). Left:
  - A real run of the reaction since sections 15 and 18 (free actions keep the activity set
    aside, `pass` reads as the stop, `stop-them` stays offered).
  - A conversation from the reaction (put off by the user).
  - A pass over the reaction prompts: `carry-on` takes no words (words passed with it are
    dropped), a resumed activity that is no longer true, cases near the threshold.
  - The reaction's tools grow between its first and later calls, so with Anthropic models none
    of its thinking is sent back (accepted for now; revisit if words are repeated again).
  - The view's `journeys` hides a two-leg journey's length; a waypoint line names the area's
    nearest place rather than the area asked for.
  - Movement within the bounds of a hold is borderline in the written cases.
  - Not yet seen in a run: a reaction ending in `let-pass`, a record on a timed leg, a person
    stopping a traveller after a one-round leg, a party travelling together, `:plain`.
- **Later:** a judge given a decision model's findings; agents asking one (never named to them).
- **Not built, by decision (2026-11-30):** one decision model per run, no per-call settings
  beyond `:provider`; no `box` questions or image states, since manor sends no images. A failed
  call throws, like any other failed model call.

### B31. What lies between places: phases 1 to 4 built, a first real run reviewed (2026-12-01)

Doors, gates, fords and windows as records of their own between two places
(`manor.core.between`, `docs/archived/between-design.md`): description and aspects only, no mechanics,
sparse and two-way. Built: phase 1, the world file's `:between`, its checks, the events, the
lookups and export; phase 2, each place's records in the view, `walk`'s reply and the
operator's inspector; phase 3, a walk meets them: every walk with a record on its way asks the
decision model whether it stops the walker, who then stands in the place before it, with no
reaction (written cases in the design's section 9); phase 4, a judged act or job at either of
a record's places lets the scene judge change its aspects as it changes the place's, with no
new tool or argument (the design's section 10). All mock-tested; no real agent model has met
a record. A first real run on `palace-court` (the design's section 11,
`old-test-runs/between-first-run-2026-12-01`): a locked door stopped the man without its key and
let its holder by, and a judged act unlocked it. `travel` now meets records as `walk` does
(traversal design, section 16). Left (design archived):
- A key's holder passes a locked door and it stays locked.
- Naming a record in `act-on`'s `on` gets "no one has the id", with nothing about describing it
  in `doing`.
- The scene judge unlocked a door for words alone ("I will open it now").
- Nobody has yet barred or locked anything themselves (an operator-barred gate did stop people,
  traversal design section 17), nor forced a record or got round one.
- `claudeworth-medium`'s records (wine cellar, linen room and garden doors; design section 12)
  not yet seen in a real run.
- Open questions (design section 6): what a stopped walker is told (6.4: name and aspects, as
  built), and whether a judge may make a record (6.6: not in this plan).
- Not in the plan (design section 7): per-side or one-way records, getting in by a way that
  isn't a connection, hearing or seeing through one, locked containers.

### B32. Hidden knowledge: built, two real runs reviewed (2026-12-02)

Places and items that only some people know of (`docs/archived/hidden-knowledge-design.md`): a
`:hidden?` tag, a knowledge table per person, and each agent's world projected (`world-for`)
before any view, check or reply is made from it. Learned by being in a hidden place, holding a
hidden thing, or a `find` that hits one; and, through the decision model, from talk, reading,
what is seen and what is come on at work (`docs/archived/knowledge-jev-design.md`,
`manor.judging.knowledge`). All phases built and mock-tested. Real runs on `palace-court`
(`old-test-runs/hidden-knowledge-first-run-2026-12-02`, `-second-run-2026-12-02`,
`knowledge-jev-haiku-8r-2026-12-03`): no leaks, two faults fixed, a knower finding the hidden
maid, learning from talk seen twice, two sights missed and `noticed.md` reworded so it passes
the written cases. Left (both designs archived):
- A real run of the reworded sights (`noticed.md`), and of learning from reading and from
  uncovering at work, which the first run didn't reach. Watch whether an idle bystander now
  learns too fast; the lever is what `:doing` says, not the threshold.
- Not yet seen with a real model: a `find` that comes on a hidden thing (`:item/search-rolled`),
  a non-knower led into a hidden place.
- Hidden is sticky: a hidden thing laid on a table stays hidden from everyone; the scene judge
  returning "now hidden"/"now plain" is the proposed fix (hidden-knowledge section 10).
- A hidden thing absorbed into stock or an aspect, or given a new id by `send-up`, loses its tag;
  wanted: it becomes a hidden aspect.
- Hidden aspects, records between places and facts about people (a `conceal` method each).
- Someone who knew where a thing was and now can't see it isn't told anything.
- Optional scaling layers (knowledge-jev Phase 4: a coarse pre-gate past 8 candidates, a
  small-model tiebreaker for borderline scores), only if real runs need them.
- Narration and review leaks of hidden names: known issues C18–C20.

### B33. Relations via Jev (numeric axes and belief notes): built and real-run verified (2026-12-02)

Design, calibration, and real-run results: [relations-jev-design.md](archived/relations-jev-design.md)
(originating from `docs/investigations/jev-cost-audit.md`). Replaced the prose relations queues and
the `conversation-judge` LLM call with Jev-scored directional numeric axes (`resources/relations.edn`,
overridable per setting pack such as `resources/settings/qing-palace/relations.edn`'s unipolar
`:fear`), pure modular score math (deadzone, scaling, directional asymmetry, band hysteresis,
temperament multiplier hook, no overnight decay), and belief-framed notes rendered under
`### Your view of others` in `## Your records` (`resources/prompts/relations/<axis>/<band>.md`).
Triggered after `converse` and multi-person `scene-judge` work/`act-on` (outside the world lock).
`/relations` redesigned as a compact sticky-header score matrix; `:feelings` dropped from
`traversal.clj`; `palace-court.edn` migrated to starting numeric scores. Verified in an 8-round
Haiku run (`old-test-runs/palace-court-relations-jev-haiku-8r`, $0.7682 total): 24 `decision/relations`
calls cost $0.0055 (0.71% of run cost, $0.00023/call), 0 `conversation-judge` calls, 0 failures, 27
organic band crossings including `:fear`.

Left (design section 11):
- **Revisit `:inner` (`mood`, `mind`, `body`):** no longer updated from conversations (still active
  on `scene-judge` and `steward`); decide later whether to move `:inner` to Jev axes or retire it.
- **Additional triggers:** hook `update-relations!` into `traversal/stopped` (`stop-them`),
  `appoint`/`dismiss`, `engage`/`send-away`, and `ask-along` refusals.
- **Witness reactions:** optional `(witness -> actor)` updates on dramatic public acts.
- **Tuning:** populate the `:temperament` multiplier matrix and tune deadzone/band thresholds from
  multi-day runs.

### B34. Jev cost audit: replacing and gating judges (`docs/investigations/jev-cost-audit.md`)

The audit's ranked list (its section 6) of LLM calls a decision model could replace or gate. Done:
relations (B33) and **`find-person`** (2026-12-03, its 3.1): one decision call, no chat judge,
110 of 114 of a real run's searches meaning the same person as the old judge
(`dev/find_person_eval.clj`). Not yet seen in a real run of its own: watch `decision/find-person`
entries and `:people/sought`'s `:means`/`:picked` for misses on family terms and nicknames.

Left, in the audit's order: trimming the traversal state, `activity-check` fast path,
`made-review`, `find` stage 1, `scene-judge` slimming, `tidy`/`steward` gates, `ask-along`, the
rare adjudicators, and the conversation early stop.

### B35. Making cross-cutting mechanics cheap to add: done (2026-12-04)

The refactor of `docs/archived/architecture-simplification-design.md`, all seven phases:
sequential rounds with one writer (`:simultaneous` deleted), a post-commit observer cursor
(`judges/flush-observers!`), one path to the scene judge (`judges/prepare-job`, `apply-job!`),
the decoupled action spec through `resolve/execute!` (`:run` and services, `:react`, four turn
modes, no `:max-queries`), declared event subjects and one audience helper (C18), one projected
judge view (C19), the large files split, the `install` wrappers replaced by composition in
`manor.ruleset/scenario`, `DESIGN.md` rewritten and `docs/scenario-authoring.md` split into
`docs/reference/`. Each phase's status line in the design document records where the build
differs from the plan. Structural tests that take seconds keep the contracts: `tiers_test`,
`events_test`, `actions_spec_test`, `observers_test`.

A 6-round real run after phase 3 (`old-test-runs/arch-phase3-palace-court-haiku-6r`) and one of
the finished branch (`old-test-runs/arch-final-claudeworth-haiku-6r`) had no errors or forfeits.
Left:
- Not yet seen with a real model on the new paths: a walker stopped and the stopper's reaction
  turn, `act-on`, `take-hold`, the judged `put-down`, moving part of a thing with an amount,
  `invite`.
- No test covers an adjudicator failing inside a `:run` (the reply is then its `:failure-reply`).
- The splits made about 35 helpers in `features/works/*` and `features/visits/*` public so the
  parts can use each other.
- Whether optional mechanics should go (the `enabled?` guards): B28.

### B36. Weather: phases 1 to 4 and the daily summary built (2026-12-03)

The outdoor weather each hour, read from a committed year of real ERA5 data (Open-Meteo) at the
world's rough location, shown as one line beside the time in agent and scene-judge prompts;
nothing at all when a world has none. Read only: no mechanic uses it. Design, data checks and
build order: [weather-design.md](archived/weather-design.md). Phases 1 to 3 (`manor.weather`, the units,
the sources and the world-file key; the line in agent and scene-judge requests) and the daily
summary written at run time (1a, mock-tested) are built, and the six shipped household worlds
have `:weather` (phase 4: the Claudeworth worlds and `lodge` on Northants 1950, `palace` and
`palace-court` on Beijing 1953). Left (design archived):
- A short real run on `claudeworth` and `palace-court` (phase 5): whether agents and the judge
  use the weather or are distracted, and the first daily summary written by a real model.
- More judges after it (the steward and the works judges), as the run shows (phase 6).
- Open questions (design section 9): Celsius for the Qing palace's judges; showing the line
  every turn or only on change; fictional calendars (map by share of year); generated weather
  for a fictional climate; forecasts.

### B37. An LLM operator

- **Why:** the user wants a model that steers a run from outside it, given operator instructions
  ("make more conflict every five rounds", "clean up the stray things in the hall").
- **Now:** nothing in the simulation stands for the operator (the GM seat, `pray` and
  announcements were removed on 2026-12-03). Every manual change is an operator command in one
  list, `manor.engine.commands`; `engine/commands` lists them, `engine/command-tools` gives them
  as tools (doc and JSON-schema arguments), and `engine/command!` runs one between rounds,
  refusing bad arguments with a reason.
- **Approach:** a model called between rounds (every N rounds, or when the operator asks) with
  its instructions, a read-only view of the world and the command tools; its calls go through
  `command!` as a person's would. It is never an agent: not in `:agents`, no seat, nothing
  characters can address, and nothing it decides reaches them except through a command's events.
  It has its own cost cap, separate from the characters'.
- **Files:** `src/manor/engine.clj` (when to call it), a new `engine/` part, the panel, docs.
- **Done when:** a mock run with an operator model following a scripted instruction changes the
  world only through commands, and replay reproduces it.

### B38. Off-stage decisions for calendar entries

- **Why:** some dated occasions have an outcome nobody in the world decides by acting:
  palace-court's chrysanthemum viewing (which lady is chosen), the audit, the rank decree.
  Palace-court lost its GM-driven decisions when the GM was removed (2026-12-03): the GM read the
  entries' notes and posted out-of-world announcements, which the user considers wrong. Now the
  entries only come and go.
- **Approach (to decide with the user):** an entry lists its possible outcomes, each one's events
  defined in code; when the entry falls due, a judge or a decision model chooses one from what the
  world holds, or the run pauses for the operator to choose with a command. The chosen outcome's
  events are in-world (a decree delivered, a summons), never an out-of-world line.
- **Files:** `src/manor/core/calendar.clj`, the round start, `resources/worlds/palace-court.edn`,
  docs.

### B39. Personality aspects: built (2026-11-17), a real run with everything in place left

Ten personality aspects shown to an agent as notes about the world, and to the judges of inner
state as an `outlook` (`docs/archived/personality-aspects-design.md`, `manor.core.people`).
Left:
- A short capped real run with everything in place: do feelings and behaviour diverge?
- If relations or inner state still come out uniformly warm, consider agents writing their own
  (asked after a conversation, or at their next turn like the goals review); relations have since
  moved to Jev axes (B33), so re-check the concern first.
- Only `claudeworth-small` and `claudeworth-medium` are re-rolled; `claudeworth`, `lodge` and
  `palace` have copied levels and old personas (`roll-cast!`, a paid call).
- Personas still state character outright; whether the polish should write less disposition.
- The judges' ten notes per person (about 700 tokens, uncached): would non-medium ones do?
- The notes say "agents" and "here" in a 1904 household (packs may override them).
- Faculties back in reputations only, for period flavour: not planned.

## C. Known issues and small fixes

1. **Act bridges aren't re-checked when executed.** `:valid?` runs when the request is made; the
   bridge runs after approval at a later round start, when the world may have changed.
   *Fix:* re-run the action's `:valid?` against the current world in
   `engine/run-approved-bridges!` and emit `:bridge/completed` with an error if it now fails.
2. ~~**Operator `spawn!` ignores `:limits :max-agents`.**~~ Done: the operator's `spawn` command
   (`manor.engine.commands`) refuses at the limit.
3. ~~**GM triggers fire every round while true.**~~ Gone with the GM (2026-12-03).
4. **Simultaneous arrivals don't see each other.** `space/arrivals` computes everyone's visibility
   from the same world, so two agents arriving at the same place in the same round don't see each
   other's arrival events (they do see each other in `:people-here` afterwards). *Fix:* compute
   arrivals sequentially, applying each before the next.
5. **Tool order isn't stable.** `actions/merge-actions` builds an `array-map` that becomes a hash
   map beyond 8 entries. Harmless, but tool order in prompts varies. Use a vector plus an index
   instead.
6. **Pausing waits for the round to finish.** `pause!` stops auto mode after the current round,
   and a waiting human seat blocks the round until `act!`. There's no mid-round abort.
7. **Travellers can't do anything,** not even notes, while in transit. This is by design for now;
   a scenario wanting "act while travelling" would need a change in `engine/schedule`. The same
   holds for occupied agents (asleep, busy) until they are freed or roused.
8. **`:on-result` events from act bridges** don't get `:actor` filled in automatically (query
   bridge results do). Make them consistent.
9. **The web panel shows one run at a time,** binds to 127.0.0.1, and has no authentication or
   CSRF protection. Fine on localhost only.
10. **Reasoning models can hit `:max-tokens`** (`finish_reason "length"`) with no tool call. The
    engine nudges once, then the step budget runs out. Watch `:finish-reason` in the llm log; tune
    `:max-tokens` or `:reasoning` per model.
11. **Cost tracking relies on the provider reporting `usage.cost`** (OpenRouter does); other
    providers would report 0.
12. **The control panel's map** draws routes between grid cells as straight lines, which can
    cross labels in a busy area. Fine for now; a real layout algorithm is B8.
13. **No optional characters, and cast changes that don't break things.** Nellie and Mr Pugh are
    always in Claudeworth. Remove `:housemaid?` and `:architect?`: the `:optional?` marker, the
    `:init` filtering (which also drops the items an absent agent holds), `remove-absent-cast` in
    the mock day, the household fixture's defaults, the tests that use them, and the docs. The
    architect is required, so the "clerk path" (the earl drawing plans himself when there's no
    architect) goes too.

    *Done (2026-10-23):* `:housemaid?`, `:architect?` and the `:optional?` marker are gone.
    Instead the run option `:leave-out` drops any world-file characters by id, with what they
    hold; `remove-absent-cast` stays, so the mock day skips calls to anyone left out, and the
    earl's script skips commissioning when no plan was drawn. The clerk path is gone:
    `draw-plans` needs the `:architect` capability. The wider "cast changes that don't break
    things" check below is still open.

    The bigger concern is that adding or removing a character like the housemaid in the world
    file risks breaking things. Find what depends on the exact cast and make it safe. Known
    places:
    - the mock day, keyed by agent id, with calls naming other agents;
    - ~~`building/spenders`, a fixed list of roles~~ — removed: all characters can buy and
      commission from the household account; social authority is left to the agents;
    - Pugh's hibernation, which depends on who else is around;
    - tests that assume exactly who is in the house.

    Store follow-up: the new clerk has no optional-character flag. Store mechanics use a
    small test-owned world and explicitly cover extra/reordered/removed unrelated agents and
    multiple routine-driven villagers. The bundled store smoke test has no exact cast snapshot.
    The broader optional-character cleanup and old mock-script coupling above remain open.

    Done when a character can be added to or removed from the world file with no code change,
    and the tests prove it. Part 1 of B11 does this work.

    More evidence for removing the clerk path: in `runs/claudeworth-20261018-111357` the earl
    drew four plans and the countess two at the empty office while Pugh was at the house. That
    left duplicates (`morning-room` and `morning-room-2`, `dining-room-for-fourteen` and `-2`),
    Pugh truthfully denied holding a morning room plan ("your office has been drawing behind
    your back"), and the earl and countess argued over whose plan stands.
14. **Shop quotes inside conversations.** A shopkeeper's speaking turns in a `converse` run with
    `:max-queries 0` (`engine.clj`, the speaking-turn call options), so Briggs can name prices in
    a conversation but can't `quote-goods` until his own turn; customers then wait a turn for
    the offers (seen in `runs/claudeworth-20261018-100848`, rounds 13–14). Now that one
    `quote-goods` prices a whole list, consider letting a shopkeeper's speaking turn make one
    query (a per-role or per-action exemption), or having the conversation's end prompt the
    clerk to quote what was asked for. Watch the cost: each quote is a judge call.

    The same limit stops handovers: in `runs/claudeworth-20261018-111357` Hobbs said "Here it
    is" of the sealed character he'd written and Hale said "I have it safe", but speaking turns
    can't `give`, and the item stayed with Hobbs.
15. **Phrase and regex checks on model prose: done.** Removed from the polish, with the
    instruction against period jargon; the instructions now welcome it. These broke the user's guideline (AGENTS.md: no
    hard-coded phrase or regex checks on what models write). All are in the polish
    (`src/manor/core/people.clj`): the phrenology jargon list on persona and manner (which also
    works against the user's wish to keep period jargon), the third-person check (subject He, She
    or the name; must begin "You"), and `appearance-problem` (begins "You", contains the name,
    trait words like "drinks" or "honest"). Remove them, keeping the schema and length checks;
    the instructions and review at roll time remain. Note that the appearance's trait-word check
    is the only automatic guard against leaking hidden traits into public text.
16. **Talk treated as action, and how salient `carrying` has become (follow up).** In
    `runs/claudeworth-20261019-233942` (round 14) Dobbs told Nellie "take them and welcome, here,
    all seven" of sugar packets he never held (his thoughts noticed his `carrying` had only a
    letter), Nellie took them as received, and the judge's summary of her "counting the seven
    packets against Daisy's seven" said the tally came square. She then searched for them, the
    find failed, and "seven packets came in and vanished" ran through the house for a day.
    Briggs, never told his order went out, insisted his "packets under the ledge" were still
    there. Separately, the order's engine id (`order-312`) reached his notes and then everyone's
    talk.

    *Done (branch `talk-is-not-action`):* Claudeworth's rules say talking never changes
    anything (things change hands only with the item actions and change only by `spend-time`;
    you hold what's under `carrying`; never speak of views, tools or ids); the speaking turn's
    "How to answer" and `give`'s doc say the same briefly; the agent's own `:you :carrying` is
    always in the view, `[]` when empty; the scene judge is told what the worker carries and
    that an assumed particular thing (brought, handed over, set aside) that isn't there didn't
    happen; order ids are no longer shown.

    *Evidence (prompt replay, `dev/replay.clj`, 5–10 samples per moment, about $0.10):* Dobbs
    asked for the packets "hands them over" 5/5 before, 0/5 after; Briggs insists on his
    packets 3/5 before, 0/5 after; Nellie claims to hold them 5/5 before, 0–1/5 after (the 1 in her
    next turn, once she already believed it), but only once `carrying: []` was shown (without it her thoughts said "my view doesn't show
    `carrying`"); the judge says the packets weren't there 0/5 before, 9/15 after, and wrote
    the phantom packets into the pantry's stock aspect 2/5 before, 0/15 after. No replayed line
    spoke of views, tools or ids. A replay can't show what happens over many turns.

    *Follow-up research:* does this make "carrying" too salient? `carrying` lists notable items
    only, so it is fuzzy at the edges, and the new texts lean on it. Watch for:
    - worn clothes and everyday things treated as absent: a character saying she isn't carrying
      a cap, or refusing to use an apron, needle or basket because it isn't listed. An earlier
      judge wording refused Nellie's apron mending ("her torn apron and Mrs Finch's work basket
      were not there") once in 5; the shipped wording, which names clothes and everyday things,
      didn't in 10, though one summary still remarked that "the work basket and apron were not
      among the things to hand";
    - things inside a carried container, which don't show in `carrying` (a basket's contents);
    - the judge denying a store's supplies: 4–5 of 10 summaries said "neither the packets nor the
      sugar" were in the pantry, when the pantry keeps sugar and the stock text happened not to
      mention it (it had been rewritten by an unrelated stocktake);
    - entrenched beliefs: given `carrying: []` after already believing she held the packets,
      Nellie once decided she had "dropped them on the way up", a new vanishing story;
    - more `look` and `find` calls spent checking what they hold, or "carrying" turning up in
      speech in a mechanical sense.

    Method: read a real run's transcript for these, count `look`/`find` per turn against older
    runs, and replay the moments that go wrong with `dev/replay.clj` (it rebuilds the tools and
    checks them against the recorded digests). Fixes to consider if it's a problem: describe
    worn and everyday things in the rules rather than leaning on `carrying`; give the judge the
    worker's carried things only when the activity names one; or drop the judge rule and keep
    only the agent-side texts.

    *Follow-up (the lantern, `runs/claudeworth-20261020-200100`):* at the Crown, Turner and Polly
    offered the Earl "the good lantern" in a conversation. No lantern existed, and both sides
    believed it had been lent for a whole night. Turner couldn't have made it real: Claudeworth
    refused `find` at every place with `:services`, the keepers' own premises included. *Done:*
    `find` now works everywhere unless the option `:find-everywhere? false` (the old refusal;
    the option went in docs/archived/find-redesign-design.md, where `find` no longer hands things over);
    the rules say goods for sale are bought, never found, and that to hand over or lend something
    you don't carry you `find` it, then `give` it; the speaking-turn rules say being told you were
    given something doesn't put it under `carrying`. A conversation's end now says, to everyone
    present, when nothing changed hands in it, and the initiator's summary adds how to hand
    something over. Not yet checked in a real run: watch for promised things being found and
    given after the talk, and for `find` used for stock at a shop or the bar.

    *Follow-up (Mrs Thorne's groceries, `runs/claudeworth-medium-20261107-125427`, Haiku):* she
    bought tea, candles and meat to carry, told Bessie in two conversations to take the meat to the
    meat safe, and never handed it over or put it away; Bessie kept asking. Lines had no `give`, and
    the hand-over hint went only to the initiator, who here held nothing. *Done:* every world with
    items now offers `give` on a line to a speaker who carries something, limited to the
    conversation's members, and the speaking-turn rules say to `give` on the line. The ending's
    "nothing changed hands" sentence and the initiator's hand-over hint are gone: with buying,
    sending up and giving all possible inside a conversation, counting hand-overs said little.
    The scene judge is also told to weigh what the worker carries: whether it helps, hinders or
    makes no difference to the activity. Not yet checked in a real run.

15. **Tests no longer wipe `roll-cast!` records or other runs.** Done: the wholesale deletion
    fixtures are removed. The test runner retains each invocation and JVM worker under
    `test-runs/tests/<invocation>/worker-N/`; engine fixtures wait for final writes and stop
    forgotten runs, without deleting evidence. Cleanup is manual, after stopping active runs
    and preserving paid records. This removes the race with asynchronous shutdown as well as
    the earlier loss of two paid cast-generation records. The suite uses up to four isolated
    JVMs, not in-process parallelism (`with-redefs` mocks are global). Generated world files
    now use plain EDN serialization, with semantic round-trip/export tests rather than
    formatting assertions; repeated live-map pretty printing was the largest serialization
    bottleneck. Concurrent model-call log writes are also serialized per run, preventing
    multi-buffer EDN entries from interleaving when seats or judges finish together; a
    concurrent-writer regression covers it. See README's Tests section for serial/parallel
    commands and retained logs.

    **Speed investigation:** the runner now records namespace/test-var timings and balances
    namespaces using the checked-in estimates in `test/test-costs.edn`. Production fixes avoid
    compiling identical tool argument schemas on every step, rescanning the entire world
    for each cast field, and reading model logs for non-agent inspectors. Agent inspectors
    reuse parsed calls for an unchanged log (one-entry cache, invalidated by file identity,
    size or high-resolution modification time); completed-line/partial-append semantics remain.

    Measurements in the `test-speed` worktree on JDK 27, including CLI startup:
    - Original four-worker suite: 193s; a second instrumented/JFR run: 152s.
      Original worker times were 73/175/97/101s: a substantial imbalance.
    - Updated four-worker suite: 120s, workers 103/95/103/96s; serial: 113s.
      Both final checks passed with 552 tests and 10,299 assertions.
    - Eight workers regressed (156s in one intermediate configuration). C1-only compilation
      reduced startup but slowed the heavier tests. No JVM tuning flags or higher worker
      default were retained.
    - Other concurrent suites made later comparisons noisy and triggered the existing
      layout performance ceiling in two experimental runs. A final two-worker attempt
      timed out at 180s under competing load; it is not a usable benchmark.

    Retained evidence under this worktree's `test-runs/tests/`: original
    `60f4e688-2592-485f-9a8e-3cecb2dea749`, profiled
    `6dc60bc1-b17f-4020-9379-dbdb32fedfe2`, final four-worker
    `ec344d73-2fea-417c-a422-2e259c729e92`, final serial
    `45ad367e-3950-4a5f-a378-2882df05a283`. All runs were free/offline.

    **Under one minute remains open.** The major costs are JVM loading/compilation, full-day
    simulations and scene boundary/rendering checks, not external network waits. Explicit
    test sleeps are 300ms, 200ms and a few 2ms timestamp checks; `wait-idle` polls every 50ms,
    and timeout/termination waits normally return immediately on completion. Retry backoff
    tests stub the sleep. MCP coverage starts local Node/Babashka processes and deliberately
    exercises one 500ms cancellation. No sleeps or timeout coverage were removed.
    Next: benchmark on an otherwise idle machine, profile the remaining scene/layout work
    and persistence, and investigate reusable isolated worker JVMs or AOT loading to avoid
    paying repeated cold-start costs. Do not parallelize global mocks within one JVM or
    skip integration assertions to reach the target.

16. **A world file with more than one form is now refused.** Done with the `claudeworth-medium`
    work: `read-file` reads a second form and throws, instead of letting `edn/read-string`
    silently ignore everything after the first. Before, a missing or stray bracket dropped
    `:items` and `:agents` from a file that still looked as though it loaded. `worldfile_test`
    covers both a trailing map and a stray bracket.

17. **Provider HTTP 400s no longer pause on the first failure.** Done: OpenRouter responses
    with `error.metadata.provider_name` now use the existing bounded retry policy (three
    attempts, 2- then 4-second waits), alongside network errors, 429 and 5xx. Plain request
    validation 400s and other 4xx still fail immediately. This covers the reported Baidu
    `invalid_argument` response without trying to interpret provider prose. Exhaustion still
    follows the existing error/pause path, now with the attempt count in the error. Offline
    HTTP-stub tests cover recovery, unchanged requests, exhaustion and non-retryable errors;
    no paid calls were needed.
18. ~~**Some narrations name a hidden thing to an onlooker who doesn't know it.**~~ Done
    (architecture simplification, Phase 4): `:item/added`, `:item/found`, `:item/work-done`
    (`:gone`, `:absorbed`, `:made`, and what was fetched) and a walk stopped at something between
    name things by id through the reader's `narrate/names`; a record between places that leads to
    a hidden place the reader doesn't know reads as a neutral phrase. The name an event recorded
    is only the fallback for an id the reader's world never had. Tested on
    `test/fixtures/hidden.edn` (`test/manor/hidden_narration_test.clj`).
19. ~~**`made-review` and `place-review` read the real world.**~~ Done (architecture
    simplification, Phase 5): the scene judge's request is built from one projected view,
    `manor.core.items.work/judge-view` on the worker's `knowledge/world-for`; the made review's
    candidates and `inspect` read the same projection; the place reviewer sees a world without
    any hidden subject (`place-review/public-world`, the hidden place under review kept), and a
    reason naming one is left out of what happened. Verdicts are still applied to the world as
    it is. Tested on `test/fixtures/hidden.edn` (`test/manor/judge_view_test.clj`).
20. **A job's summary can name a hidden thing to onlookers.** The judge writes a free-prose
    summary (`:item/work-done`, `:person/acted-on`) that onlookers read as written; when the
    worker knows a hidden thing and the judge names it, someone who doesn't know it reads its
    name (docs/archived/knowledge-jev-design.md, "Phase 3 as built"). The judge is not told who is
    watching. *Fix:* left open; a model would have to judge the summary, or onlookers be shown
    a narration built from ids.
