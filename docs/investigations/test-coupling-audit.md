# Test coupling to shipped worlds: audit

Status: done (2026-11-20). The audit below was written before any change; the results of the work
it led to are at the end, under "After". The rule it led to is in `docs/scenario-authoring.md`,
"Stable test conditions".

## The question

Which tests fail when a shipped world (`resources/worlds/*.edn`, a scenario in `bundled` in
`test/manor/scenarios_test.clj`) is edited, and why. The rule aimed for:

1. Mechanic tests stand on fixture worlds under `test/fixtures/`, which are frozen and may be
   asserted literally. Setting-pack behaviour is a mechanic.
2. Each shipped scenario gets generic checks that hold whatever its content.
3. Anything else said about a shipped world is read from its world file or mock day.

## Categories

- **(a) borrows the world**: a mechanic test that starts a shipped scenario as a convenient place
  to stand, naming its ids (`hale`, `nellie`, `sideboard`) as incidental literals. It breaks on a
  rename or a removed person, not on reworded prose.
- **(b) asserts authored content**: counts, names, starting amounts, prose, who is in the
  household, which bedrooms exist. It breaks on ordinary content edits.
- **(c) the scenario's own smoke or mock-day test**: generic checks (no forfeits, replay) mixed
  with literals from the mock day's outcome.

Counts are rough: "literal" is an `(is ...)` line naming a hyphenated id, a capitalised name or a
number of three digits or more, out of all `(is ...)` lines in the file. Files that only start
`:claudeworth` with `:world-file "test/fixtures/visits.edn"` (hiring, works, most of visits,
contacts and post) are on a fixture already, and not counted as coupled.

### Shipped scenarios' own tests

| File | Cat. | Deftests on shipped world | Literal `is` / all | Notes |
|---|---|---|---|---|
| `palace_test.clj` | b, c | 2/2 | 20/40 | five people, household ids, "200 taels", "30 taels", "5 taels", exact balances after purchases (`200000 - 36`), "4 taels 982 cash", the supply shelves' stock string, who holds `jade-hairpin`, visit times. Pack behaviour (taels, family-name-first address, no weekday, no architect) is tested only here, on the shipped cast |
| `claudeworth_medium_test.clj` | b, c | 6/6 | 17/43 | the designed family and nine servants by name and role, `bathroom`/`box-room`, the son's homecoming visit map, four store ids; the starting-funds constant is already gone (1d6ee8b) |
| `claudeworth_small_test.clj` | b, c | 1/2 (2 deftests) | 2/14 | the household's three names and roles, `<= 15` rooms, "Pugh" is in the village, `larder-shelves`; funds already derived (8d46eb9) |
| `lodge_test.clj` | b, c | 3/3 | 8/40 | 3 agents, max-cost 0.10, `maids-room`, the housemaid line, "Sunday afternoons free.", the candlesticks' cleanliness phrase; also a mechanic (the architect's office rules) checked by starting `:claudeworth` |
| `scenarios_test.clj` | c | 2/7 on shipped | 16/61 | `bundled-scenarios-run-offline` is generic but only 8 rounds and no llm-log check; the two `claudeworth-*-mock-day` tests assert generic checks plus the steward config map, the steward round `13`, "no bundled world uses :serves" and the carriage-sweep delivery |
| `mcp_test.clj` (`quiz`) | c | 1/3 | 4/25 | the quiz's questions (3) and two contestants (`ana`, `bo`) are in code, not a world file: content in `quiz.clj`, coupled by design |
| `engine_test.clj`, `space_test.clj`, `custody_test.clj`, `goals_test.clj`, `items_test.clj`, `worldfile_test.clj`, `web_test.clj` (`village`) | a | 9/27, 5/7, 1/11, 2/4, 1/29, 1/6, 1/1 | 24/169, 1/58, few | `village` is defined in code (`village.clj`); the engine's own tests (privacy, branching, bridges, GM) stand on it. Not a world file the user edits |
| `calendar_test.clj`, `model_recording_test.clj`, `test_support_test.clj` (`treasure`) | a | 1/14, 1/1, 3/3 | 6/98, 0/4, 0/9 | only "a scenario without a calendar", or any run at all |

### Mechanic tests on `:claudeworth` (the shipped world, not a fixture)

| File | Cat. | Deftests | Literal `is` / all | What it uses |
|---|---|---|---|---|
| `appointments_test.clj` | a | 12/12 | 34/96 | `mrs-finch`, `daisy`, `nellie`, `bert`, `briggs` and their posts (`:cook` appoints, `:scullery-maid`), `kitchen-box-room`, the scullery as Daisy's room |
| `positions_test.clj` | a + b | 8/13 | 25/130 | `claudeworths-positions-and-situations` and `the-households-bedrooms` list the whole household and every bedroom (b); forms of address for `hale`, `mrs-finch`, `nellie`; situation text ("intend to enlarge it", "recently joined"); Daisy's appearance via `set-agent-keys` |
| `claudeworth_trades_test.clj` | a | 2/2 | 11/48 | generic over the village's residents, but uses `drapers-shop`, `carriage-sweep` and a draper existing |
| `claudeworth_holidays_test.clj` | a | 4/6 | 10/35 | the calendar's holidays seen from `:claudeworth` and `:claudeworth-medium`; content-free apart from the start dates |
| `claudeworth_test.clj` | a | 1/29 | 129/383 | all on `:household` (fixture) except `claudeworth-worlds-have-lodging-at-the-crown` (b: `crown-chamber` in three shipped worlds) |
| `contacts_test.clj` | a | 1/12 | 36/133 | `one-rules-section-on-sending-for-in-every-household-world` starts `:claudeworth-small`, `:lodge`, `:palace` (generic text checks); the rest is on `visits.edn` |
| `post_test.clj` | a | 1/4 | 25/45 | `no-post-without-a-post-office` starts `:palace` |
| `ruleset_test.clj` | a | 2/2 | 4/13 | lodge's world file and run: `front-gate`, `mistress-bedroom`, `maids-room`, `cooks-room`, `shop-lodgings`, `parlour`, `mrs-ashby` |
| `visits_test.clj` | a | 3/37 | 168/388 (mostly on `visits.edn`) | `the-son-can-be-invited-home` (medium: `master-claudeworth`, the homecoming as `visit-1`), `pugh-the-architect-is-pugh` (`mrs-bell`, `pugh`), `install-is-idempotent` (scenario maps only) |
| `agent_models_test.clj` | a | 2/7 | 3/27 | `an-agent's-model-reaches-their-turns-and-lines-only` needs the earl and countess to speak in a conversation on the shipped mock day |
| `containers_test.clj` | a | 1/17 | 3/133 | `ordinary-container-put-in-needs-no-judge`: `hale`, `pocket-notebook`, `sideboard`, `dining-room` |
| `people_test.clj` | a | 1/17 | 22/202 | `roll-cast-with-the-mock-polish` rolls the shipped cast; generic over it except `Hobbs` is a butcher |
| `settings_test.clj` | a | 1/5 | 2/16 | `init` of the shipped world, to see the pack and catalogue stored |
| `fixture_test.clj` | a | 1/1 | 4/15 | redefines the shipped world to a copy of the fixture; independent of shipped content by construction |
| `scene_layout_test.clj`, `scene_integration_test.clj`, `scene_web_test.clj` | a | 1 each | few | generic over `bundled` or the world file's topology |

## The empirical check, before

Ten throwaway edits, one at a time, each followed by the full suite (`clojure -M:test`) and a revert
(`git checkout resources/worlds`). Scripts: `/tmp/rt-scripts/throwaway.py` and `measure.sh`
(throwaway, not committed). Every edited world loads with no `ruleset-init/problems`.

| Edit | palace | claudeworth |
|---|---|---|
| starting funds (200 → 250 taels; 2900 → 3100 pounds) | 2 failures: `palace-mock-day-and-replay` | none |
| rename a person (Tan Qiaoyun → Tan Meilan; Hale → Hartley, ids too, in world and mock day) | 3 failures: `palace-mock-day-and-replay` | 10 failures, 5 errors in `appointments-test` (2), `positions-test` (4 tests), `containers-test` (1) |
| reword a room's desc and a store's stock aspect | 1 failure: `palace-mock-day-and-replay` | none |
| reorder the agents (the first goes last) | none | 5 failures: `agent-models-test/an-agent's-model-reaches-their-turns-and-lines-only` (3), and `scenarios-test`'s two Claudeworth mock days (a `rejected: Lord Claudeworth is not here` reply: the mock day's choreography depends on turn order) |
| add a room and a person (a eunuch; a kitchen maid) | 2 failures: `palace-mock-day-and-replay` | 2 failures: `positions-test/claudeworths-positions-and-situations`, `the-households-bedrooms` |

Baseline before any of this: 799 tests, 14138 assertions, 0 failures (about 50 s).

What it shows:

- For the palace, every failure is in `palace_test`; four of five edits break it.
- For Claudeworth, a rename breaks mechanic tests (appointments, positions, containers) that only
  borrow ids; adding a person breaks the two that list the whole household; funds and prose edits
  break nothing (the user's two commits already took the funds constant out of the medium and
  small tests, and the Claudeworth mechanics tests are mostly on the `:household` fixture).
- Reordering Claudeworth's agents breaks its own mock day (a scripted turn assumes the earl has
  already walked to the dining room). That is the accepted coupling of a mock day to its world:
  it fails loudly, beside the world. The agent-models test fails because it relies on that mock
  day's conversation.

A probe of all ten bundled scenarios over a whole day (48 rounds where a round is half an hour,
8 where it is a day) with the strict generic checks (no forfeits, no judge, steward, adjudication,
conversation-judge or place-review failures, no unexpected pause, no `error:`/`rejected:` replies,
replay equal) passes for every one today; `treasure` and `quiz` pause only on their own
`:pause-when` (the game is won, the quiz is over). The longest is `claudeworth-medium`, about 5 s.

## Plan, in order

1. Palace: a fixture world on the `qing-palace` pack (`test/fixtures/palace-pack.edn`, with a small
   mock day) for the pack's behaviour and the mechanics the palace test covered only there
   (purchase from a private purse, an invitation by messenger via someone, absorbing a consumable
   into stock, a gift); `palace_test` reduced to rules 2 and 3; `post_test`, `contacts_test` and
   `ruleset_test` checked.
2. One data-driven generic test over `bundled` in `scenarios_test` (a whole mock day, strict checks),
   replacing the shorter smoke run; the per-scenario mock-day tests then keep only what is derived.
3. The other shipped scenarios' tests: medium, small, lodge; then the category (b) parts of
   `positions_test` and `claudeworth_test`.
4. Category (a) on `:claudeworth`: appointments, positions, containers, agent-models onto
   `household.edn` (extended where needed).

## After

The same ten throwaway edits, each followed by the full suite on master at `3fa00d1` (802 tests).

| Edit | palace | claudeworth |
|---|---|---|
| starting funds | none | none |
| rename a person (ids too, in world and mock day) | none | none |
| reword a room's desc and a store's stock aspect | none | none |
| reorder the agents | none | 3 failures: `every-bundled-mock-day` and `scenarios-test`'s two Claudeworth mock days |
| add a room and a person | none | none |

The one remaining failure is the accepted coupling: Claudeworth's mock day is choreographed for
its turn order (a scripted turn assumes the earl has already walked to the dining room), so it
fails beside the world, on the mock day's own tests and nowhere else.

What was done:

- **Palace:** the pack's behaviour and the day's mechanics are on `test/fixtures/palace-pack.edn`
  (`manor.palace-pack-test`); `palace_test` compares the run with its world file.
- **One generic test over `bundled`** (`every-bundled-mock-day`) runs each scenario's whole mock day
  with the strict checks, in place of the 8-round smoke run.
- **Medium, small, lodge:** their tests read people, rooms, visits, stores and funds from the world
  file and the mock day. Authored visits and leaving people out of them are tested on an in-test
  copy of `visits.edn` (`visits_test/son-away-world`); the office and home-area checks are on
  `household.edn` (`ruleset_test`).
- **Mechanic tests that borrowed `:claudeworth`** (appointments, positions, agent-models, one each
  in containers, trades, people and settings) are on a new fixture,
  `test/fixtures/household-staff.edn`: a household with staff, an appointer, spare servants' rooms
  and tradesmen, run through the `:household` scenario with `:world-file`.
- **Deleted as content only:** the medium and Claudeworth worlds having the same village and abbey;
  room counts, absent rooms and named residents; a literal `crown-chamber`; the medium world's own
  whole-day test (the generic one covers it).

Still naming a shipped world, by audit category (a) and reading from the world rather than
asserting it: `claudeworth_holidays_test`, `install-is-idempotent` in `visits_test`, the residents
test in `claudeworth_trades_test`, the lodging test over three worlds in `claudeworth_test`, the
scene-layout tests over `bundled`, and the engine's own tests on `village`, `treasure` and `quiz`,
which are defined in code. Medium's arrival and after-the-visits tests pass without checking
anything if every authored visit is removed from its world file; the mechanic is on the fixture.

