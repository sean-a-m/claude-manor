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
| `docs/scenario-authoring.md` | the complete scenario contract: how to write a scenario |
| `docs/roadmap.md` | what's left: prioritized tasks with approaches, plus known issues |
| `docs/claudeworth-design.md` | design, phases and numbered decisions for the Claudeworth Manor scenario |
| `docs/architect-follow-up.md` | architect recovery and remaining design questions: floors/domains, room kinds, remodelling, references and commissioning authority; roadmap B22 |
| `docs/stores-and-aspects-design.md` | phased plan: stores, keyed aspects, the scene judge, `find`, the steward |
| `docs/containers-as-stores-design.md` | design: every container is a store (no `:store`, `:keeps` or `:serves`), judges and `find` see all contents, a tidy judge keeps `stock` and `lacking` true; replaces D4 of stores-and-aspects-design.md; agreed with the user; phases 0 (judges and `find` see inside every container, `holds` on closed ones), 1 (one kind: no `:store`, one `here.items` list, `stock` and `lacking` for containers only), 2 (dirty marks and the tidy judge, replacing the quick put-away job) and the steward's half of 3 (it sees every container, takes old things inside them, keeps `stock` and `lacking` true) built, with revisions after the real checks (two-pass folding, belongings' `stock`, an activity check that sees the room); widening what may be absorbed and phase 4 not |
| `docs/people-and-hiring-design.md` | phased plan: the people server and traits, positions, a small test world, hiring |
| `docs/personality-aspects-design.md` | personality: ten Big Five aspects rolled on a tunable bell curve from five traits, no phrenological faculties, a person's temperament shown to them only as notes about the world under `## Special Instructions`, and the judges of inner state and relations sent the same notes as each person's `outlook`; built, mock-tested and merged, the small and medium casts re-rolled; a real run with every change in place and the still-warm relations are next (its "What's next") |
| `docs/arrival-belongings-design.md` | agreed design: the people writer generates first-arrival belongings for candidates, using containers/aspects; retrieval on return excluded for now |
| `docs/scene-view-design.md` | graphical scene page: phases 1–5 implemented and integration-checked; independent review pending |
| `docs/inner-state-design.md` | proposal: private inner state, changed by the work judge, a conversation judge and the steward |
| `docs/relations-design.md` | per-person relations: a capped queue of judged feelings toward each other person, the user's decisions of 2026-10-29; built and mock-tested |
| `docs/events-design.md` | in-world calendar contract and outcome: private/public entries and pre-turn GM review |
| `docs/visits-design.md` | guests and visits (invitations by post, messenger or in person, GM visits, guests from the village or elsewhere, authored visits in world files); phases 1–3 implemented |
| `docs/sending-for-design.md` | one `recommend {wanted}` and `send-for` for staff and tradespeople, a judge for who is meant, settled at arrival by `engage` or `order-work`; replaced the candidate/contact split; phases 0–3 implemented and mock-tested, a first real run reviewed |
| `docs/payments-design.md` | `pay` and one `Paid:` line for every payment, the user's decisions of 2026-11-09; phases 1–2 built, a first real run reviewed |
| `docs/selling-design.md` | selling from supplies: anyone sells with `quote-goods` from an open shop (only its keeper while they are there, section 14) or a thing with a `for-sale` aspect where they are, a thing's sales paid to the seller's purse; sellers sent for arrive with a `for-sale` basket and a judged purse; the user's decisions of 2026-11-16; phases 1 and 2 built and mock-tested, a first real run reviewed (its section 12) |
| `docs/quotes-and-portions-design.md` | proposal: from a real run's false goose theft and three geese that could only move together: judges shown a shop's `store-profile`, what a quote is (and quotes lapsing when buyer and seller part), buying for someone else, and moving part of a counted lot; the user's decisions (section 4): the scene judge sees a shop's `store-profile` (built), portions and finding redesigned in their own docs, the rest not taken up |
| `docs/quantity-split-design.md` | design, revised to the user's decisions of 2026-11-18 (its section 3) and an independent review (its section 17): an optional freeform `amount` on `give`, `take`, `put-in`, `put-down` and `dispatch` (a query then, through `:kind-for`, one shared path), a very narrow portion judge (`judges/portion.md`: split, whole, drawn from a container's `stock`, or refused), GM-only `:item/split`/`:item/drawn` events before the move, `amount` not counted toward the four-aspect limit, splitting in place by the scene judge a planned follow-up; renaming only in a split (overriding descriptions-design decision 1 for splits); kept consistent with the find redesign (`items/drawn-item` takes the placement explicitly); no questions open (a renamed remainder keeps the original id; option (b) deferred, its section 16); built and mock-tested (`manor.mechanics.items.portion`, one wrapper `portion/divisible` for the five actions; its section 18, as built), an interpreter case and a real check next, with the user's go-ahead |
| `docs/find-redesign-design.md` | design: `find` makes a thing exist at the searcher's place (in a container, lying here, or on a person here) and says where; it never moves it, so taking is the searcher's own visible act; things others carry found without leaving their custody; the roll kept; the refusal at places of trade (`find-allowed?`, `:find-everywhere?`, the `things-find-*` rules) removed, no new shop text; the finder sees a place's `store_profile`, may place a new thing on a person present and may say a loose thing's `spot` (reply and narration only); taking stays an explicit `take`, no owner on found things; the finder shown the people here (the dead included) and a thing's `for-sale`, `in` only a container at the place, fixed-form narration, `done-to` for a thing placed on someone, `items/drawn-item` shared with quantity-split; the user's decision 2 of 2026-11-17 and decisions of 2026-11-18 (its section 15, with the review's findings and their fixes in section 16), none open; built and mock-tested after merging `selling-split-fixes` (its section 17, as built), a real check next |
| `docs/sending-for-run-review-2026-11-09.md` | the first real run of sending for people: what worked, and the problems found (no informal `pay`, goods taken or made off the map, moving things across rooms), with the user's first thoughts; the starting point for the next session |
| `docs/trades-design.md` | tradespeople and merchants found through `recommend` with a `trade`, contacts and `send-for`; phases 1–2 implemented, superseded in part by sending-for-design.md (one `recommend {wanted}`, `:caller`, no idle departure) |
| `docs/physical-status-design.md` | physical status (bound, gagged, blind, deaf, unconscious, dead), impediments, the immediate `act-on`; built and mock/offline-tested, ordinary real-model compatibility smoke checked |
| `docs/custody-design.md` | proposal: custody, one rule for what moves together (carried things, followers, people taken along, bodies, fixed things, later vehicles); one `:custodian` key replacing `:holder` and `:following`, a judged `take-hold`; replaces following, the works `move` kind and `:loaded`; agreed, phases 1 (the key), 2 (taking people), 3 (taking fixed things) and 4 (works: no `move` kind, no `:loaded`) built, phases in its section 8 |
| `docs/settings-design.md` | one ruleset for many settings: setting packs, prompt templates, money specs and private accounts, `manor.ruleset`, a palace skeleton; progress in its section 8 |
| `docs/fixtures-design.md` | design: work plans (`plan-work`, then `order-work` to anyone) to install, remove (and perhaps alter) things, fixed ones included (its `move` kind replaced by custody's `take-hold`); the outcome judged with luck by the scene judge; phases 1 and 2 (money and trades) done and mock-tested (roadmap B20), a real-model check next |
| `docs/works-away-design.md` | proposal: `fabricate` and `alter` works, `install` of an existing thing, works done away off the map (taken with `take-hold`, brought back; its loading superseded by custody), `carry-out` renamed `do-work` (phase 1, done), the finder making no props; the rest not built |
| `docs/works-run-review-2026-11-08.md` | problems found in the first real runs of works (and the hiring, trades and visits around them), for planning fixes; nothing decided |
| `docs/household-1904-proposal.md` | proposal: a second Claudeworth scenario, a modest household with new ironstone income that means to expand; not started |
| `docs/descriptions-design.md` | descriptions that change: writing rules (no state in names), the scene judge's `redescribed`, the place reviewer after works and on the GM's `review-place`; built and mock-tested |
| `docs/agent-models-design.md` | per-agent models: a world-file agent's `:model`, an id or a map of call settings; built (the minimum) |
| `docs/prompts.md` | catalogue of the prompt templates in `resources/prompts/`: what each is for, who renders it, its parameters; keep it current |
| `docs/plain-harness.md` | the plain interface's harnesses: interpreter cases (`clojure -M:plain-cases`), the run report (`clojure -M:plain-report`), approaches, how to add a case, what a tester edits |
| `docs/prompt-extraction-design.md` | proposal: moving the model-facing text still in code (request framing, replies, reasons, narration) |
| `docs/plain-interface-design.md` | agents act in plain text, an interpreter model makes the tool calls (`:interface :plain`, `:interpreter`), documentation by audience, test harnesses; phases 1 and 2 built, then one action per message (decision 12, section 16), the harnesses of phase 3 (not "a round again"), and the interpreter's own guide with two ways of handling several things in one message, `:plain-calls :first` (the default) and `:chain` (experimental): section 18, with the head-to-head results; trimming the interpreter's rules (phase 4, roadmap B26), conversation lines and the presentation layer not started |
| `docs/plain-interface-run-review-2026-11-13.md` | what the first real runs on `:plain` showed (stage business made into item handling, say against converse, long turns), with digests in `docs/plain-review/` and each tested approach's results beside them |
| `docs/archived/` | finished build briefs and old handoff notes: history, not the present state |

## Current state

This section says where the status lives instead of restating it, so it stays true. Don't add
dates, test counts or "phase N is next" here.

- **What was done last, and what's in progress:** `git log --oneline | head -20` and `git status`.
  Uncommitted changes may be the user's own; never discard them.
- **What's left:** `docs/roadmap.md`. The Claudeworth phases are section 10 of
  `docs/claudeworth-design.md`, and its decisions (section 12) say which are done or deferred.
- **Whether the code works:** `clojure -M:test` run before committing, otherwise don't run unless asked or if there are doubts about whether the current state is functional
- **When you finish something,** record the outcome where it belongs: mark the roadmap item or
  design decision done, and update `docs/scenario-authoring.md` for contract changes. Don't start a
  new handoff file; build briefs and notes go to `docs/archived/` once their work is committed.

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
  calling agent (sharing takes an in-game action), the GM/orchestrator deals with pi state on
  branches later, and pi runs a cheap model (deepseek v4.1 flash) by default.
- **Private information matters.** Never put the full world in an agent prompt. Be careful that
  bridges don't create shared side channels.
- **The GM is an LLM by default but hands-off:** it's only called when triggered, and it is unseen
  by the characters (agents reach it only through the diegetic `pray`, not a named GM tool).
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
src/manor/
  main.clj       CLI: clojure -M:run [scenario] [--mock | --pi] [--offline] [--port N] [--load id]
  engine.clj     the engine's interface: start/load/branch runs, run control, operator commands
  engine/        its parts, lowest first: run (the run's state, emit!), models (making and recording
                 model calls), judges (checked narrow calls: work and conversation judges, steward,
                 tidy judge, adjudicators), resolve (applying actions and queries), turn (a turn's tool-call
                 loop), talk (conversations and their judge), seat (one seat's turn), plain (the plain
                 interface: a character's text, made into tool calls by the interpreter), work (the tidy
                 pass, jobs ending, the steward), round
  world.clj      world value, apply-event multimethod (reducers), visibility rules
  actions.clj    action specs -> tools; arg decoding (kebab normalisation, unknown keys dropped)
  narrate.clj    describe multimethod: event -> text agents read
  prompt.clj     builds agent/GM requests; agent-view = observe + identity + location
  clock.clj      optional game time (rounds <-> times); prompts show times when a scenario has one
  rng.clj        deterministic rolls from seed + key
  mechanics/     rules that scenarios combine: actions, events and checks, narration
    builtins.clj   pass/carry-on/note/say/whisper/pray + GM spawn/retire/announce/ask-human/done
    conversation.clj converse: conversations within a turn (rules, speaking-turn tools, events)
    conversation/  judge.clj: the conversation judge (its request, tool, checked verdict and events)
    space.clj      locations graph, positions, travel, move + GM route tools, pathfinding
    items.clj      items: accessors, checks, every item event's reducer and narration
    items/         its parts: views (look, open, agents' views), actions (carrying, work-on), work (jobs
                   that end, the judged scene), judge (its request, tool and checked verdict), steward,
                   tidy (the tidy judge for containers whose contents changed), find, portion (moving part
                   of a thing: `amount` on the moving actions and the portion judge)
    adjudication.clj shared checked-tool-response parser (the judges and scenario adjudication queries)
    people.clj     people and traits: the polish (checked persona call), the prompt's "Your nature", roll-cast!
    positions.clj  positions (a shared catalogue plus the world's :roles), posts, capabilities, forms of
                   address, bedroom and routine events
    hiring.clj     what finding and placing people share: making people, reputations, arrival, first-arrival
                   belongings, place offers and posts, return times, a contact's character (spend-time)
    goals.clj      goals: an agent's private list of aims (set-goals), reviewed every :goals-every rounds
    journal.clj    the journal: an agent's private lasting record, at most two lines at each :journal-at time
    inner.clj      inner state: private keyed phrases judges change (checks, judge view, :person/inner-changed)
    relations.clj  relations: per person, a capped queue of judged feelings toward each other person (checks,
                   views, :person/relations-changed)
    physical.clj   physical status: faculties and levels, death, impediments, views, reducers, the perception
                   filter emit! applies; physical/changes.clj makes its events and the interrupts they cause
    visits.clj     visits: invite, GM/operator visits, the tick, calendar entries it manages, keeps-awake?,
                   guests from elsewhere (away agents, arrival at the meeting place, take-leave, you.visit)
    contacts.clj   contacts: `recommend {wanted for}` makes a contact (contacts/judge.clj: the recommendation judge),
                   `send-for` with a contact (and `about`) is a visit by :sent-for; engage, accept-place,
                   decline-place and send-away for someone sent for; its arrival situation and the rules section
                   (rules/sections/sending-for.md)
    items/place_review.clj the place reviewer: after works or the GM's review-place, rewrites a place's desc, detail
                   and aspects where now false (docs/descriptions-design.md)
    find_person.clj find-person: a judge picks whom a seeker means among the people in walking distance, the engine
                   rolls, and the reply says where they are
    custody.clj    custody (:custodian on items and people, :taken? on people taken): custodian, party, along (every
                   mover takes its party), follow and follow-stop, the refusals of the taken, leaving, the phrases
                   (resources/prompts/custody/); take-hold and the judged put-down are in items/actions
    visits/        judge.clj: the invitation judge (who invite's `person` means: existing, new or impossible)
    building.clj   household money, plans, the architect and construction
    shop.clj       selling from supplies (an open shop's profile, a thing's `for-sale`): grounded appraisal,
                   firm quotes and `buy`; a shop's `send-up`
    deliveries.clj orders sent up
    money.clj      the setting pack's currency: integers in its smallest unit, formatting
    payments.clj   `pay`: money from an account to anyone's purse; the one `Paid:` line every payment ends with
  ruleset.clj    the shared ruleset of the household scenarios: (ruleset/scenario {:name :doc
                 :defaults :mock-day ...}) installs every mechanic
  ruleset/       its parts: places (areas, bedrooms), actions (walk, call, travel, sleep, rouse),
                 views, hibernation, rules (rules prompt, judge brief, briefs), init (world-file
                 checks, starting state, holidays), mock (the scripted mock policy)
  settings.clj   setting packs (resources/settings/<id>/), loaded into [:state :setting-pack]
  prompts.clj    prompt templates (resources/prompts/, overridable per pack), rendered per world
  io/            everything that leaves the process
    llm.clj        LLM protocol, the engine's (OpenAI) format, retries, the router by model id, Mock
    openrouter.clj OpenRouter's chat completions (JDK HTTP), MANOR_OPENROUTER_API_KEY
    anthropic.clj  Anthropic's Messages API for anthropic-direct/ models, MANOR_ANTHROPIC_API_KEY;
                   all its translation, signed thinking sent back while the tools stay the same,
                   cost from resources/pricing.edn
    clients.clj    which client serves a model: the run's default, or a direct route by id prefix
    pi_llm.clj     the LLM through pi's model layer (:llm :pi, --pi): a per-run helper, mcp-servers/pi-llm
    bridge.clj     bridge executor: timeout, truncation, stubs, MCP tools; never throws
    mcp.clj        minimal MCP client (stdio JSON-RPC 2.0) + per-run lazy server pool
    http.clj       JDK java.net.http helpers (don't use http-kit's client: gzip bug)
    store.clj      runs/<id>/{config.edn,events.edn,llm/} (the llm log: zstd parts per game day)
    worldfile.clj  EDN world files: load + check, export live map (runs/<id>/map.edn)
  tools/         for the operator, not the simulation
    web.clj        control panel (http-kit server, SSE, hiccup)
    transcript.clj readable run record: <run-dir>/transcript.md from events.edn and the llm log
    llm_log.clj    compress an old run's llm.edn into the llm log's parts
    cache_report.clj prompt-cache and cost report from the llm log: report, simulate (offline cache model), compare
    scene_ruleset.clj the ruleset's scene hooks (household funds, plans, works)
    plain_cases.clj interpreter cases (dev/plain_cases.edn): one message to the interpreter per case, checked on structure;
                 plain_cases_report.clj their reports, comparison and CLI; plain_run_report.clj metrics of a plain run's llm log
  scenarios/     village.clj (full example), treasure.clj (small example), quiz.clj (MCP/pi);
                 on the ruleset: claudeworth.clj (Claudeworth Manor: daily life, the small test
                 house), claudeworth_medium.clj (the larger household of
                 docs/household-1904-proposal.md), claudeworth_small.clj (a
                 baron, baroness and one butler with a £30,000 legacy and a shabby farmhouse to build
                 out: a test bed for building, furnishing and hiring), lodge.clj (Ashby Lodge), palace.clj (a Qing palace
                 skeleton: the second setting)
resources/worlds/ world files on the classpath; claudeworth.edn is the small test world,
                 claudeworth-medium.edn the larger household (see docs/household-1904-proposal.md);
                 claudeworth-small.edn the build-out test bed (same village and abbey as medium);
                 palace.edn the Qing palace skeleton; claudeworth-day.edn, lodge-day.edn and palace-day.edn
                 are mock days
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
                 and burglary.clj with burglary.edn (physical status); palace_test checks the palace skeleton;
                 test/fixtures/fake-pi.mjs (fake `pi --mode rpc` for free MCP tests)
runs/            real runs (gitignored; the user's data; never delete). runs/smoke-llm is a real 5-round village run
test-runs/       test and ad-hoc runs ({:test? true} / --test); mock runs are safe to delete
old-test-runs/   kept real-model test runs (gitignored); never delete
```

## Working on it

```sh
clojure -M:test                               # all tests, up to four isolated JVMs (free, offline)
clojure -M:test --workers 1                   # serial; -n namespace / -v namespace/test select tests
clojure -M:run village --mock --offline --test --port 8091   # panel at http://localhost:8091, free, disposable
clj -M:dev                                    # REPL; see dev/user.clj docstring
clojure -M:cache report runs/<id>             # cache hits and cost by kind and agent; also simulate, compare (README-FOR-AGENTS)
```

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
  (`{:test? true}` for `test-runs/`) or `(manor.tools.transcript/write! dir)`. It holds
  each round's events with who saw them, then every model call with its tool calls, the engine's
  replies, and — where the model returned them — the character's private thoughts (a `thoughts:`
  line), plus calls, cost and the share of prompt tokens served from cache per agent. For the raw
  record, read the llm log, `zstdcat runs/<id>/llm/*.zst` (`llm.edn` in older runs: every prompt, response, `:thoughts`, `finish-reason`, cost and
  cached tokens, plus when each call was sent (`:at`), the `:provider` and `:generation-id`
  OpenRouter gave, and a digest of each tool sent (`:tool-digests`)). Count `error:`/`rejected:` tool replies
  and `:action/forfeited` events. That's how the argument-naming and reasoning-token issues were found.
- Every new scenario goes in `bundled` in `test/manor/scenarios_test.clj`.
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

## Invariants: don't break these

1. The world changes only via `engine/emit!` → `world/apply-stamped` → `apply-event` reducers.
   Reducers are pure (no rng, clock or I/O).
2. Replaying `events.edn` must reproduce the live world exactly. The tests check this.
3. Events default to `:visible-to :gm`. Agent prompts are built only from `prompt/agent-view` plus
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
