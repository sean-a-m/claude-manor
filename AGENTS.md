# Agent handoff: manor

Read this first. It's the orientation for any agent continuing work on this project.

## What this is

A turn-based multi-agent simulation engine in Clojure. LLM agents hold roles in a world whose
**hard state is owned and changed only by the engine** (event sourcing). Agents propose actions as
tool calls; code validates them and applies their effects. Narrative is derived from state. Private
information is enforced per event. The real world is reachable only through engine-run "bridges".

## Documents

**`README-FOR-AGENTS.md` is your readme.** Treat it as you would a project's real README: read
it, rely on it, and keep it current when you change options, commands or behaviour it describes.
**Never update `README.md` autonomously.** It is written for humans; change it only when the
user explicitly asks.

| File | Purpose |
|---|---|
| `README-FOR-AGENTS.md` | quick start, options, commands: the readme as far as agents are concerned |
| `README.md` | for humans only; never edit it autonomously |
| `DESIGN.md` | architecture and the decisions behind it |
| `docs/scenario-authoring.md` | the complete scenario contract: how to write a scenario, and how every built mechanic behaves |
| `docs/roadmap.md` | what's left: prioritized tasks with approaches, plus known issues; each item links the design document behind it |
| `docs/refactor-follow-ups.md` | handoff after the namespace tiers: assessing what optional mechanics cost |
| `docs/prompts.md` | catalogue of the prompt templates in `resources/prompts/`: what each is for, who renders it, its parameters; keep it current |
| `docs/plain-harness.md` | the plain interface's harnesses: interpreter cases (`clojure -M:plain-cases`), the run report (`clojure -M:plain-report`), approaches, how to add a case, what a tester edits |

Design documents with work still to build or decide. Each one's own status line and phases are
the authority on how far it has got. When one is finished, take its row out.

| File | What's left in it |
|---|---|
| `docs/claudeworth-design.md` | the Claudeworth Manor scenario: phases (section 10) and numbered decisions (section 12); phase 3 (incentives) not started |
| `docs/household-1904-proposal.md` | the larger household, built as `claudeworth-medium`; income is not built |
| `docs/containers-as-stores-design.md` | every container is a store, with a tidy judge; widening what may be absorbed and the real run (phase 4) remain; roadmap B24 |
| `docs/custody-design.md` | one rule for what moves together (`:custodian`, `take-hold`); built, with follow-ups in its section 10 (vehicles, people taken off the map) |
| `docs/works-away-design.md` | `fabricate`, `alter` and `install` works, and works done away off the map; built and mock-tested, the away flow not yet seen with a real model, and open questions in its section 9; roadmap B20 and B21 |
| `docs/selling-design.md` | selling from supplies (`quote-goods`, `for-sale`); built, with the first real run and its fixes in sections 12 and 13, and only a shop's keeper selling from it while there (section 14); roadmap B27 |
| `docs/plain-interface-design.md` | agents act in plain text through an interpreter (`:interface :plain`); trimming the interpreter's rules, conversation lines, the presentation layer and the default mode remain; roadmap B26 |
| `docs/personality-aspects-design.md` | ten personality aspects shown as notes about the world; built, with open questions and a real run still to do (its "What's next") |
| `docs/architect-follow-up.md` | the architect's remaining design questions (floors and domains, room kinds, remodelling, commissioning authority); not started; roadmap B22 |
| `docs/prompt-extraction-design.md` | proposal: moving the model-facing text still in code into templates; not started; roadmap B17 |
| `docs/traversal-design.md` | a walk follows a path and can be stopped where it starts, on the way or at its destination, judged by a decision model that reads the full route and what each person lately saw; phases 0 to 5 built, stops seen in a real run and route guidance tested on written cases and saved decision inputs; phase 6 (the reaction) built in its simplest form (whoever stops a walker answers at once: let them pass, or keep them, which sets their activity aside and gives them their ordinary tools; mock-tested), a real run of it and a conversation from the reaction left; `travel` checks its way the same way, one timed leg a call (section 16, mock-tested); roadmap B30 |
| `docs/between-design.md` | what lies between two places (doors, gates, windows) as records of their own, description and aspects only; phases 1 to 4 built and mock-tested (the data, seen from both places, a walk meets them: the decision model judges whether one stops a walker, who then stays in the place before it; a judged act or job changes a record's aspects); a real run (phase 5) and the open questions in its section 6 remain; roadmap B31 |
| `docs/hidden-knowledge-design.md` | hidden places and items that only some people know of (a `:hidden?` tag, a knowledge table per person, each agent's world projected before any view is built); design agreed, phases 1 to 7 built and mock-tested (`manor.knowledge`, the world file's `:hidden?` and `:knowledge` on the fixture `test/fixtures/hidden.edn`, learning from state in `emit!`, sub-files, every agent prompt built from what that person knows, with the `hidden: true` mark and its rules sentence, actions checked and answered on the actor's projection, routes and `find-person` on the mover's or seeker's projection, `find` rolling for a hidden thing the searcher doesn't know); `palace-court` has hidden things and two real runs are reviewed (its sections 13 and 14: two faults found and fixed, a knower finding the person in a hidden room seen; a `find` that comes on a hidden thing and learning from talk not yet); the build order is its section 12; roadmap B32 |
| `docs/written-text-design.md` | `:text` on items, `read` (with a reader judge for things without text) and `write`; built, a first real run reviewed (section 11), later work in section 9; roadmap B29 |
| `docs/weather-design.md` | hourly outdoor weather from an analog year of real data, a line in agent and judge prompts; phases 1 to 4 and 1a built (`manor.weather`, units, sources, world-file key; the line in agent and scene-judge requests; the daily recent-weather summary at run time, mock-tested; `:weather` in the six shipped household worlds), a real run (phase 5) and more judges remain; roadmap B36 |
| `docs/relations-jev-design.md` | Jev-scored numeric-axis relations and belief-framed notes (`manor.core.relations`, `manor.judging.relations`), replacing prose relations and `conversation-judge`; built and real-run verified (`old-test-runs/palace-court-relations-jev-haiku-8r`, section 12), deferred follow-ups in section 11 (revisiting `:inner`, extra triggers, witness updates, temperament tuning); roadmap B33 |
| `docs/knowledge-jev-design.md` | learning hidden things from talk, written text, what is seen and what is come on at work, each judged by the decision model (`manor.judging.knowledge`, `engine.judges`; calibration `dev/knowledge_eval.clj`); built and mock-tested, a first real run reviewed (its section 5: talk seen, sights missed and `noticed.md` reworded for it); a real run of the reworded sights, of reading and of uncovering remain; extends B32 |
| `docs/architecture-simplification-design.md` | phased refactoring plan (Phases 0–6) to cut cross-cutting complexity for coding agents: archive finished docs, drop `:simultaneous`, high-water observer cursor, unified scene-judge path, decoupled action spec & 4-mode turn state machine (dropping `:max-queries`), event contract & C18, projected judge view (C19), leaf file splits; roadmap B35 |

Everything else is history, kept for why things are as they are; none of it is orientation:

| Where | What |
|---|---|
| `docs/archived/` | design documents of features that are built, finished build briefs and old handoff notes. Where one disagrees with `docs/scenario-authoring.md` or the code, it is the one that is out of date |
| `docs/investigations/` | run reviews, investigations and research: evidence and options, nothing decided. What is still open from them is in the roadmap |

Read one when working on its feature, finding it from its roadmap item or from the code that
cites it. Two design documents of built features stay in `docs/` because live ones lean on
them: `docs/fixtures-design.md` (works; `docs/works-away-design.md` extends it) and the scene
page's contracts, `docs/scene-layout-api.md` and `docs/scene-web-api.md`.

## Current state

This section says where the status lives instead of restating it, so it stays true. Don't add
dates, test counts or "phase N is next" here.

- **What was done last, and what's in progress:** `git log --oneline | head -20` and `git status`.
  Uncommitted changes may be the user's own; never discard them.
- **What's left:** `docs/roadmap.md`. The Claudeworth phases are section 10 of
  `docs/claudeworth-design.md`, and its decisions (section 12) say which are done or deferred.
- **Whether the code works:** `clojure -M:lint` and `clojure -M:test` run before committing, otherwise don't run unless asked or if there are doubts about whether the current state is functional
- **When you finish something,** record the outcome where it belongs: mark the roadmap item or
  design decision done, and update `docs/scenario-authoring.md` for contract changes. Don't start a
  new handoff file; build briefs and notes go to `docs/archived/` once their work is committed.
  A design document goes there too once nothing in it is left to build or decide: move what is
  still open to the roadmap, take its row out of the table above, and fix the paths that cite it.

## The user's requirements and preferences

These came from the design conversation; respect them unless told otherwise.

- **Clojure**, because the user reads it easily. Code should stay readable: small functions,
  docstrings, immutability when convenient, data over machinery.
- **Simple and engine-managed.** The engine owns state, memory and context.
- **Hard state determines narrative**, never the reverse.
- **Real-world access only through bridges**, e.g. an in-sim "check the weather" calls a real
  weather API through the engine. **MCP is the most important bridge kind** (done: roadmap B1).
  The user's key use case: an agent sends a message to its own persistent pi instance through
  the pi MCP server and gets the reply in the same turn. The user's decisions: replies are
  instant (within the turn), no approval, safety is the MCP server's job, results go only to the
  calling agent (sharing takes an in-game action), the operator deals with pi state on
  branches later, and pi runs a cheap model (deepseek v4.1 flash) by default.
- **Private information matters.** Never put the full world in an agent prompt. Be careful that
  bridges don't create shared side channels.
- **No game master in the world.** Nothing in the simulation stands for the operator or speaks
  out of the world: no seat, person or tool for one, and no out-of-world lines to characters.
  Manual changes are operator commands, one list in `manor.engine.commands` (run with
  `engine/command!`); automatic ones are engine systems, judges or decision models. A future LLM
  operator would act out of the simulation, between rounds, through the same operator commands
  (roadmap B37). Don't add GM-like seats, tools for one, or scenario content that relies on one.
- **A minimal web UI:** a control panel and simple diagrams, nothing graphical.
- **Cost-conscious.** Default model `deepseek/deepseek-v4.1-flash` (about $0.002 per agent per
  round). Always cap real runs with `:max-cost`.
- **Prefer general rules over special cases.** In code and in prompts, write the principle that
  covers the whole class of situations, not a rule for the one case that came up (a kind of
  visitor, a kind of thing, a single key). Narrow rules pile up, conflict with each other and fail
  on the next case nobody listed: trade goods excluded from every arrival because one writer
  mustn't invent stock, delivered goods made unabsorbable because one steward skip got
  generalised, food and fuel singled out where "everyday versus unusual or costly" was meant.
  When a real run shows a failure, ask what general principle it breaks and fix that; when an
  existing special case is found, check whether a general rule already covers it and remove it if
  so. A special case is fine when a mechanic genuinely needs it, and then say why where it lives.
- **No hard-coded phrase or regex checks on what models write.** Don't judge prose with word
  lists or patterns ("contains 'at the gate'", "starts with 'You'", "mentions 'drinks'"): they
  are fragile, rejecting good text and missing new wordings. When what a text says matters, a
  model judges it (a judge, an adjudicator, a checked answer with a retry); otherwise it isn't
  checked at all. Code checks only structure (schemas, lengths, ids that exist, values from a
  list). Shape behaviour with instructions, and review generated content at the point it's made
  (`git diff` after `roll-cast!`). Regexes on identifiers and formats are fine.
- **Three audiences for model-facing text, changed together.** Agents act through `:tools`
  (tool calls) or `:plain` (plain text, which an interpreter model makes into calls), so text a
  model reads has three audiences: `:tools`, the templates at their own paths under
  `resources/prompts/` (and the tool descriptions in `docs/`); `:plain`, under
  `resources/prompts/plain/`; `:interpreter`, under `resources/prompts/interpreter/`. A template
  at the same path under `plain/` or `interpreter/` shadows the one at the original path for
  that audience (`manor.prompts/for-audience`; a setting pack's own variants go under its
  `prompts/plain/` or `prompts/interpreter/`). So a change to how an action or a rule works is
  made in the `:tools` text and in its `plain/` counterpart, and the `interpreter/` one where it
  has one, in the same change; otherwise the audiences drift apart and one of them is told
  something false. Keep `docs/prompts.md` current with each.
- **Item identity only where a mechanic needs it.** Code depends on a particular item only for
  written characters (`:contact-id`, which holds the contact id of the person it's for) and goods waiting at
  a shop (`:waiting`): shortcuts that remind agents of timelines and ownership, so they don't
  spin out over people they can't meet or things they can't find (`items/identity-bound?`).
  Don't add mechanics that depend on a particular item's identity unless there's no other way.
  Elsewhere things may be promoted from and demoted into aspects and a container's stock (a goose
  hung on the game hooks is an aspect of the hooks until someone takes it down), and two similar things
  getting mixed up is acceptable, not a catastrophe.
- **Don't design around server outages.** The MCP servers (people, architect, pi) run on the
  same machine as the engine, so don't add fallbacks, retries or degraded modes for one being
  down. If one fails, the existing error handling (a neutral error reply, a pause) is enough;
  it gets fixed rather than played around. This isn't about a model's bad answers, which the
  checked-answer retry handles, or the cost cap, which can still stop calls.
- The user wants to try **generating other scenarios**. The prerequisites are roadmap section A.
- **Don't worry about backwards compatbility with old runs for major changes** Loading old runs is
  rarely used at the present, so this shouldn't be an obstacle to new features or incur significant
  additional complexity.

## Layout

```
src/manor/       in tiers, lowest first; a namespace requires only its own tier and those below (see "Namespace tiers")
  -- base: knows of no mechanic --
  world.clj      world value, apply-event multimethod (reducers), visibility rules
  actions.clj    action specs -> tools; arg decoding (kebab normalisation, unknown keys dropped)
  narrate.clj    describe multimethod: event -> text agents read
  recent.clj     what someone saw lately: the event window, who could see it, its narrated lines (prompts and judges)
  clock.clj      game time (rounds <-> times): every world has a clock, and prompts show times, not rounds
  knowledge.clj  hidden things and who knows of them: subjects (declared per event type), knows?, :knowledge/hidden and :knowledge/learned,
                 conceal and witnesses (each kind registers its own), world-for (the world as one person knows it),
                 due-learned (docs/hidden-knowledge-design.md)
  rng.clj        deterministic rolls from seed + key
  weather.clj    the outdoor weather from an analog year (resources/weather/): the hour, the sun, the line
                 in the pack's units (resources/weather.edn, a pack's weather.edn), and the recent weather's
                 digest, request and events (written once a game day by engine.round); docs/weather-design.md
  format.clj     slug (an id from a name), ->json
  money.clj      the setting pack's currency: integers in its smallest unit, formatting
  adjudication.clj shared checked-tool-response parser (the judges and scenario adjudication queries)
  settings.clj   setting packs (resources/settings/<id>/), loaded into [:state :setting-pack]
  prompts.clj    prompt templates (resources/prompts/, overridable per pack), rendered per world
  io/            everything that leaves the process
    llm.clj        LLM protocol, the engine's (OpenAI) format, retries, the router by model id, Mock
    openrouter.clj OpenRouter's chat completions (JDK HTTP), MANOR_OPENROUTER_API_KEY
    anthropic.clj  Anthropic's Messages API for anthropic-direct/ models, MANOR_ANTHROPIC_API_KEY;
                   all its translation, signed thinking sent back while the tools stay the same,
                   cost from resources/pricing.edn
    clients.clj    which client serves a model: the run's default, or a direct route by id prefix
    decisions.clj  decision models (OpenRouter's Decisions API, :decision-model): typed answers to closed
                   questions, a Decider protocol and its mock; asked through engine.models/decide!
    pi_llm.clj     the LLM through pi's model layer (:llm :pi, --pi): a per-run helper, mcp-servers/pi-llm
    bridge.clj     bridge executor: timeout, truncation, stubs, MCP tools; never throws
    mcp.clj        minimal MCP client (stdio JSON-RPC 2.0) + per-run lazy server pool
    http.clj       JDK java.net.http helpers (don't use http-kit's client: gzip bug)
    store.clj      runs/<id>/{config.edn,events.edn,llm/} (the llm log: zstd parts per game day)
    transcript.clj readable run record: <run-dir>/transcript.md from events.edn and the llm log
  -- core: what exists in the world and its rules --
  core/
    builtins.clj   pass/carry-on/note/say/whisper
    spawn.clj      adding an agent: spawn-events, its id, the cap on active people
    occupation.clj being busy, asleep or hibernating: occupy, free, interrupt, resume, hibernations
    space.clj      locations graph, positions, travel, move, the map's changes (add-location, open/close a route), pathfinding (walk-path, travel-path,
                   journey-stage: one call of travel), a journey's private waypoint line
    between.clj    what lies between two places (a door, a gate): records by id at [:space :between], description
                   and aspects only (`of`, `at`, :between/added, :between/aspects-changed; docs/between-design.md);
                   a walk meets them as candidates in judging/traversal
    positions.clj  positions (a shared catalogue plus the world's :roles), posts, capabilities, forms of
                   address, bedroom and routine events
    physical.clj   physical status: faculties and levels, death, impediments, views, reducers;
                   physical/changes.clj makes its events and the interrupts they cause
    audience.clj   who took an event in: the perception filter emit! applies (perceivable), and who is attending
                   now (attending?, took-in?, onlookers) for judges and decision models
    items.clj      items: accessors, checks, every item event's reducer and narration
    items/         views (look, open, agents' views), work (jobs that end), belongings (what a person brings)
    custody.clj    custody (:custodian on items and people, :taken? on people taken): custodian, party, along (every
                   mover takes its party), follow and follow-stop, ask-along (answered at once), the refusals of the taken, leaving, the phrases
                   (resources/prompts/custody/); take-hold and the judged put-down are in judging/item_actions
    conversation.clj converse: conversations within a turn (rules, speaking-turn tools, events, its lines as a
                   decision model reads them, with who heard each: `lines`, `line-entry`)
    goals.clj      goals: an agent's private list of aims (set-goals), reviewed every :goals-every rounds
    journal.clj    the journal: an agent's private lasting record, at most two lines at each :journal-at time
    inner.clj      inner state: private keyed phrases judges change (checks, judge view, :person/inner-changed)
    relations.clj  relations: per person, directional numeric axis scores & hysteresis bands (`resources/relations.edn`,
                   per-pack overrides), pure modular score math, belief-note prompt rendering (`resources/prompts/relations/`),
                   `:person/relations-changed`, `:relations/failed` (docs/relations-jev-design.md)
    calendar.clj   the in-world schedule: validation, commands, lifecycle and safe projections
    people.clj     people and traits: making a person (the people server's record, then the appearance and
                   polish writers), the prompt's "Your nature", roll-cast!
    arrivals.clj   coming from elsewhere and going away: can-arrive?, arrival at the meeting place, first-arrival
                   belongings, leaving with a return time
    visitors.clj   read-only questions about who is here as a guest or contact (visiting?, from-elsewhere?,
                   contact-of), so nothing requires visits or contacts for a lookup
    purchases.clj  the books: what was ordered, bought and owed
    payments.clj   `pay`: money from an account to anyone's purse; the one `Paid:` line every payment ends with
    worldfile.clj  EDN world files: load + check (with each mechanic's own checks), export live map (runs/<id>/map.edn)
  -- judging: checked model calls about the scene, and the item actions that use them --
  judging/
    scene.clj      the scene judge (its request, tool and checked verdict)
    relations.clj  Jev-scored interpersonal relation shifts (`request`, `apply-answers`, `mock-answers`,
                   `conversation-interaction`, `work-interaction`; templates in `resources/prompts/decisions/relations/`;
                   calibration harness `dev/relations_eval.clj`, behavioral harness `dev/relations_behavior_eval.clj`)
    find.clj       find; tidy.clj the tidy judge for containers whose contents changed; steward.clj the steward
    place_review.clj the place reviewer: after works or the operator's review-place, rewrites a place's desc, detail
                   and aspects where now false (docs/archived/descriptions-design.md)
    made_review.clj, activity_check.clj, portion.clj (moving part of a thing)
    item_actions.clj the item actions (carrying, work-on, take-hold, put-down)
    read.clj       reading and writing on things (`read`, `write`, an item's :text) and the reader judge
    traversal.clj  a walk stopped (docs/traversal-design.md): the candidates a walk meets (people engaged in an
                   activity in the place left, the places passed through and the destination), the decision request
                   about them (`state`, with what each lately saw; one noul per candidate from
                   resources/prompts/decisions/, `ask`), reading the answers into the first candidate met that
                   stops the walker (`decided`) and :traversal/stopped
                   (its line for the walker and its narration from resources/prompts/traversal/);
                   the reaction's events and request (`let-pass`, `kept`, `reaction-closing`; `stoppers`, everyone who would stop them);
                   the ruleset's `walk` asks it; dev/traversal_eval.clj tries the questions on the written cases in
                   dev/traversal_cases.edn
    knowledge.clj  learning of hidden things from what is heard, read, seen or come on at work (docs/knowledge-jev-design.md): words heard (`speech`),
                   the pruned `disclosed-request` (asked only when a speaker knows a hidden subject a hearer doesn't),
                   `apply-disclosed-answers`, `mock-answers`, `:knowledge/failed`; `uncovered-request`, `uncovered-rolls`
                   and `uncovered-learned` (a worker coming on a hidden thing, rolled); the engine's
                   judges/check-conversation-knowledge!, check-events-knowledge! and ask-uncovered make the call
    find_person.clj find-person: a judge picks whom a seeker means among the people in walking distance, the engine
                   rolls, and the reply says where they are
  -- features: what a household can do; each keeps its own judge beside it --
  features/
    hiring.clj     the positions that can be filled, place offers and posts, reputations, a contact's character (spend-time)
    visits.clj     visits: invite, operator visits, the tick, calendar entries it manages, keeps-awake?,
                   guests from elsewhere (away agents, arrival at the meeting place, take-leave, you.visit)
    visits/        judge.clj: the invitation judge (who invite's `person` means: existing, new or impossible)
    contacts.clj   contacts: `recommend {wanted for}` makes a contact (contacts/judge.clj: the recommendation judge),
                   `send-for` with a contact (and `about`) is a visit by :sent-for; engage, accept-place,
                   decline-place and send-away for someone sent for; its arrival situation and the rules section
                   (rules/sections/sending-for.md)
    works.clj      work plans and orders (works/judge.clj, works/return.clj)
    appointments.clj changing and ending posts (appointments/post_check.clj)
    building.clj   household money, plans, the architect and construction (building/plan_check.clj)
    shop.clj       selling from supplies (an open shop's profile, a thing's `for-sale`): grounded appraisal,
                   firm quotes and `buy`; a shop's `send-up`
    deliveries.clj orders sent up
    post.clj       letters and parcels
  -- assembly: engine and ruleset put the parts together, and never require each other --
  engine.clj     the engine's interface: start/load/branch runs, run control, operator commands (command!)
  engine/        its parts, lowest first: prompt (builds agent requests; agent-view = observe + identity +
                 location), run (the run's state, emit!), commands (the operator's commands as data: spawn, place,
                 change-post, the calendar, the map ..., plus the scenario's :commands), models (making and recording
                 model calls), judges (checked narrow calls: work judge, Jev relations updates, learning hidden things from talk, sight and work, steward,
                 tidy judge, adjudicators), resolve (applying actions and queries), turn (a turn's tool-call
                 loop), ask (an :ask action's answers, and reactions to a query's result (:react), within the asker's turn), talk (conversations, and their relations and knowledge checks), seat (one seat's turn), plain (the plain
                 interface: a character's text, made into tool calls by the interpreter), work (the tidy
                 pass, jobs ending, the steward), round
  ruleset.clj    the shared ruleset of the household scenarios: (ruleset/scenario {:name :doc
                 :defaults :mock-day ...}) installs every mechanic
  ruleset/       its parts: places (areas, bedrooms), actions (walk, call, travel: one timed leg a call,
                 checked as a walk is; sleep, rouse),
                 views, hibernation, rules (rules prompt, judge brief, briefs), init (world-file
                 checks, starting state, holidays), mock (the scripted mock policy), scene (the scene
                 page's hooks: household funds, plans, works)
  -- entry: what a person starts --
  main.clj       CLI: clojure -M:run [scenario] [--mock | --pi] [--offline] [--port N] [--load id]
  tools/         for the operator, not the simulation
    web.clj        control panel (http-kit server, SSE, hiccup)
    llm_log.clj    compress an old run's llm.edn into the llm log's parts
    cache_report.clj prompt-cache and cost report from the llm log: report, simulate (offline cache model), compare
    plain_cases.clj interpreter cases (dev/plain_cases.edn): one message to the interpreter per case, checked on structure;
                 plain_cases_report.clj their reports, comparison and CLI; plain_run_report.clj metrics of a plain run's llm log
  scenarios/     village.clj (full example), treasure.clj (small example), quiz.clj (MCP/pi);
                 on the ruleset: claudeworth.clj (Claudeworth Manor: daily life, the small test
                 house), claudeworth_medium.clj (the larger household of
                 docs/household-1904-proposal.md), claudeworth_small.clj (a
                 baron, baroness and one butler with a £30,000 legacy and a shabby farmhouse to build
                 out: a test bed for building, furnishing and hiring), lodge.clj (Ashby Lodge), palace.clj (a Qing palace
                 skeleton: the second setting), palace_court.clj (two rival consorts' palaces: the same
                 setting written for intrigue, content only)
resources/worlds/ world files on the classpath; claudeworth.edn is the small test world,
                 claudeworth-medium.edn the larger household (see docs/household-1904-proposal.md);
                 claudeworth-small.edn the build-out test bed (same village and abbey as medium);
                 palace.edn the Qing palace skeleton, palace-court.edn the rival palaces; claudeworth-day.edn,
                 lodge-day.edn, palace-day.edn and palace-court-day.edn are mock days
resources/prompts/ shared prompt templates (see manor.prompts; catalogued in docs/prompts.md); plain/ and
                 interpreter/ are the plain interface's: its own, and audience variants of the others
resources/settings/ setting packs, one directory each (england-1904/, qing-palace/): setting.edn, money.edn,
                 people.edn, positions.edn, calendar.edn and prompts/ (fragments and template overrides)
resources/pricing.edn model prices, peak hours and cache block size for manor.tools.cache-report
mcp-servers/pi/server.mjs  pi as an MCP server: send_message {session, message}; Node, no deps
mcp-servers/pi-llm/server.mjs  manor's model calls through pi-ai's ModelRuntime (complete); Node, imports the installed pi
resources/architect/    architect price lists (whole pounds), one per world, named in :meta :architect-prices
mcp-servers/architect/  the architect MCP server: babashka, stateless, reference and draft tools
mcp-servers/people/     the people MCP server: babashka, stateless, generate_people and reputation from data files;
                        names per setting in settings/<dataset>/names.edn (england-1900, qing-1780)
config/        mcp.example.edn; mcp.edn is local and gitignored (it can point the pi server at a sandbox wrapper)
dev/user.clj     REPL helpers (start! step! auto! feed view last-prompt transcript! spawn! change-post! afflict! approve! act! roll-cast! ...)
test/            engine, conversation, space, items, MCP, clock, world-file, panel, transcript, cache-report, Claudeworth and scenario smoke tests;
                 test scenarios prize.clj and hamlet.clj (world file test/fixtures/hamlet.edn);
                 household.clj is on the ruleset with fixed household.edn / household-day.edn fixtures,
                 and burglary.clj with burglary.edn (physical status); palace_test checks the palace skeleton,
                 palace_court_test the rival palaces (structure only);
                 test/fixtures/fake-pi.mjs (fake `pi --mode rpc` for free MCP tests)
runs/            real runs (gitignored; the user's data; never delete). runs/smoke-llm is a real 5-round village run
test-runs/       test and ad-hoc runs ({:test? true} / --test); mock runs are safe to delete
old-test-runs/   kept real-model test runs (gitignored); never delete
```

## Starting work: a worktree and a session alias

The main checkout (`~/development/claude-manor`, branch `master`) is shared: the user and other
agents work beside you. **Before changing any file, make a worktree of your own** and do all your
work there:

```sh
git worktree list                                        # see what exists; don't reuse another agent's
git worktree add ~/development/git-worktrees/claude-manor/<branch> -b <branch> master
cd ~/development/git-worktrees/claude-manor/<branch>
```

- `<branch>` is a short kebab-case name for the task (`selling-split-fixes`, `traversal-design`).
  One branch and one worktree per agent; never work in another agent's worktree or on its branch.
- Reading, answering questions and reviewing need no worktree. Anything that edits, writes or
  commits does, including docs-only changes.
- From then on, run every command (`clojure -M:test`, `git commit`, runs) from the worktree, and
  give tools paths inside it. Each worktree has its own `test-runs/`; real runs you keep still go
  to the main checkout's `old-test-runs/` (it's gitignored, so move them there by absolute path).
- When the work is done and committed, say so in your report with the branch name. Merge into
  `master` (`git merge --no-ff <branch>`, as the history does) only when the user asks; leave
  the worktree in place unless told to remove it.
- The exception: when the user explicitly asks for a change in the main checkout, make it there.

**Once you start work, name your session** so the user and other sessions can tell it apart: call
the `session_alias` tool (a user-level pi extension, `~/.pi/agent/extensions/session-alias.ts`) with the branch name, e.g.
`session_alias {name: "selling-split-fixes"}`. If the task needs no worktree, pick a short
kebab-case name for what you're doing. Rename it if the task changes. If the tool isn't offered, say so
once in your report rather than working around it.

## Working on it

```sh
clojure -M:test                               # all tests, up to four isolated JVMs (free, offline)
clojure -M:test --workers 1                   # serial; -n namespace / -v namespace/test select tests
clojure -M:lint                               # clj-kondo over src, test and dev: five seconds, and it reports nothing
clojure -M:run village --mock --offline --test --port 8091   # panel at http://localhost:8091, free, disposable
clj -M:dev                                    # REPL; see dev/user.clj docstring
clojure -M:cache report runs/<id>             # cache hits and cost by kind and agent; also simulate, compare (README-FOR-AGENTS)
```

- **Lint before committing.** `clojure -M:lint` is clean, so anything it reports is yours: an
  unused binding or require, a namespace used without being required, a wrong arity. Fix the
  code; silence a finding in `.clj-kondo/config.edn` only when it is a false positive, with the
  reason beside it.

- **Port 8080 is the user's.** They watch their own runs in the panel there, often while agents
  work. Agents never use 8080: give every `clojure -M:run` a `--port` from 8090–8099 (check it's
  free with `ss -ltn`), stop the process when done, and never send commands to a panel you didn't
  start. For a mock check that needs no panel, run it from `clojure -M:dev` with `e/start-run`,
  `e/auto!`, `e/wait-idle` and `e/stop-run` instead; that opens no port. Pass this rule on to
  sub-agents.

- **Verify with mock and offline runs first** (free, deterministic). A mock run of a whole day takes
  seconds. Real runs use the user's manor-only OpenRouter key from
  `MANOR_OPENROUTER_API_KEY` (no fallback to pi's key; the pi MCP server uses pi's own). Never
  print the key.
- **Real runs are short by default:** at most about 8–12 rounds (4–6 minutes at roughly 27 seconds
  a round) with `:max-rounds` and `:max-cost` 0.20, run in the foreground; report what it cost and
  read its transcript. Most problems show up in a few rounds. To test something that happens
  late (bedtime, a finished building), start near it instead of playing up to it: use a shorter
  delay (`:build-rounds`) or a later clock (`:start "1904-10-15T21:00"`, CLI `--start`). A full day
  (48 half-hour rounds, about 20 minutes) is never the default check. A longer run, or a repeat
  of one, needs the user's go-ahead, and sub-agents never start a real run unless their task
  says they may. If a check seems to need a long run, ask instead.
- To inspect a run, read its transcript first. The engine writes `<run-dir>/transcript.md`
  whenever a run pauses or stops; for older runs, write it with `(transcript! id)` at the REPL
  (`{:test? true}` for `test-runs/`) or `(manor.io.transcript/write! dir)`. It holds
  each round's events with who saw them, then every model call with its tool calls, the engine's
  replies, and — where the model returned them — the character's private thoughts (a `thoughts:`
  line), plus calls, cost and the share of prompt tokens served from cache per agent. For the raw
  record, read the llm log, `zstdcat runs/<id>/llm/*.zst` (`llm.edn` in older runs: every prompt, response, `:thoughts`, `finish-reason`, cost and
  cached tokens, plus when each call was sent (`:at`), the `:provider` and `:generation-id`
  OpenRouter gave, and a digest of each tool sent (`:tool-digests`)). Count `error:`/`rejected:` tool replies
  and `:action/forfeited` events. That's how the argument-naming and reasoning-token issues were found.
- Every new scenario goes in `bundled` in `test/manor/scenarios_test.clj`.
- **Tests never assert a shipped world's content.** A mechanic's test stands on a fixture world
  under `test/fixtures/` (frozen, so literals are fine); a shipped scenario is covered by the
  generic whole-mock-day test over `bundled`, and anything more said about it is read from its
  world file or mock day, not written as a literal (no cast counts, names, ids, amounts or
  wording). So editing `resources/worlds/` needs no test edits beyond that world's mock day, and
  a new mechanic needs no shipped world. Which fixture to use: `docs/scenario-authoring.md`,
  "Stable test conditions".
- **Tests never assert a template's wording.** Templates under `resources/prompts/` and a pack's
  `prompts/` are meant to be reworded freely, so a test checks only that a section or text is
  present or absent under its condition and that its parameters are filled: compare with the
  template rendered with the same parameters (`prompts/render`), or look for a value from the
  world or the test's own data, never a fixed English phrase. A tool that should be offered is
  checked by offering it, not by its name in prose.
- **Run directories:** `runs/` holds the user's real runs. **Never delete anything there.**
  Anything you start for testing or checking must use `{:test? true}` (CLI: `--test`), which puts
  it under `test-runs/`. The suite keeps each invocation and worker under a unique
  `test-runs/tests/<invocation>/worker-N/` directory and **never deletes runs**. Tests use
  `manor.test-support/with-runs` to isolate mocks and wait for final writes and shutdown.
  Cleanup is manual: stop active runs first, then remove disposable artifacts as needed
  (`rm -rf test-runs/tests/`, or `(clean-test-runs!)` for the entire test root). Preserve paid
  model and cast-generation evidence before any cleanup. `start-run` never reuses an existing run directory.
- **Keep every real-model run.** A run that called a real model costs money and is evidence the
  user may want to read. When it finishes, move its directory from `test-runs/` to
  `old-test-runs/<descriptive-name>` (`mv test-runs/<id> old-test-runs/<name>`), say where it is
  in your report, and never delete it. Don't clean `test-runs/` while one is still there. Only
  mock and test-suite runs are disposable.

## Namespace tiers

Whether namespace A may require B is read from their paths: a namespace requires only its own
tier and the tiers below it. Lowest first:

| Tier | Where | What |
|---|---|---|
| base | `manor/*.clj`, `io/` | knows of no mechanic |
| core | `core/` | what exists in the world and its rules |
| judging | `judging/` | checked model calls about the scene, and the item actions that use them |
| features | `features/` | what a household can do; a feature's own judge sits beside it |
| assembly | `engine/`, `ruleset/` | put the parts together; neither requires the other |
| entry | `scenarios/`, `tools/`, `main` | what a person starts |

- `clojure -M:test -n manor.tiers-test` checks this in two seconds and names the offending
  require; it is the definition (`test/manor/tiers_test.clj`). Don't trace the graph by hand.
- Within one tier a require can still close a cycle; the compiler says so at once ("Cyclic load
  dependency"), so try it.
- When something higher is needed lower down, move the shared part down (a read-only lookup in
  `core/visitors`, a helper in `format`) or have the higher namespace hand it in: a scenario key,
  a hook (`:on-start`, `:after-job`, `:commands`), an argument. Never `requiring-resolve`.
- The engine names no feature: features reach it only through the scenario map.
- Features should depend on each other only where the design says so (sending for someone is a
  visit; goods sent up are deliveries). A require for one predicate or constant means that
  thing belongs in `core/`.

## Invariants: don't break these

1. The world changes only via `engine/emit!` → `world/apply-stamped` → `apply-event` reducers.
   Reducers are pure (no rng, clock or I/O).
2. Replaying `events.edn` must reproduce the live world exactly. The tests check this.
3. Events default to `:visible-to :operator` (seen only by the operator). Agent prompts are built only from `prompt/agent-view` plus
   events where `world/visible-to?` is true. `:llm/usage` and `:system` events never reach prompts.
4. Bridge results are recorded as events; replay never calls out.
5. Operator commands go through the run's single-thread executor, so they land between rounds.
6. Action arguments are always decoded and validated (`actions/decode-args`, `:valid?`) before an
   effect runs.

## Lessons from real-model runs

- Models rewrite kebab-case parameter names as snake_case. The decoder normalises them; keep it.
- With closed or empty schemas, models invent junk keys. Unknown keys are dropped silently.
- `deepseek-v4.1-flash` with reasoning can use up `:max-tokens` (now 4000) and return no tool call.
  That reply has no content either; the engine doesn't send it back (DeepSeek answers such a
  message with HTTP 400) and its nudge says to think briefly.
- DeepSeek's own endpoint rejects `tool_choice: "required"` while reasoning is on, and OpenRouter
  won't route such requests there. Hence `:tool-choice` defaults to `"auto"`; in a 4-round real run
  every reply still called a tool (`old-test-runs/claudeworth-tool-choice-auto-deepseek`).
- http-kit's HTTP *client* failed on gzip responses from Open-Meteo. Outbound HTTP uses `manor.io.http`.
- pi 1.1.0 has no MCP *server* mode; `mcp-servers/pi/server.mjs` drives `pi --mode rpc` instead
  (prompt, wait for `agent_settled`, `get_last_assistant_text`). `--session-dir` plus
  `--session-id` give a conversation that survives restarts.
- `pi` itself is not sandboxed. The pi MCP server can start it through a sandbox wrapper script
  (a command that makes only the working directory, pi's state directory and caches writable,
  with everything readable and the network open). `config/mcp.edn` (local, gitignored) points the
  pi server at that script; see `config/mcp.example.edn`.
- Actionable `:valid?` reasons ("you must be at Fields (fields) to plant") let models self-correct
  within the step budget.
