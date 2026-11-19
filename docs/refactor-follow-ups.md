# Follow-ups to the namespace tiers refactor

A handoff for a new session, written 2026-11-18 after the namespace tiers were merged to master
(roadmap B28; the rule is in AGENTS.md, "Namespace tiers"). Three pieces of work are left, each
independent of the others. The user's aim behind all of it: agents were taking a long time to
reason through changes, so cut what they have to read and check.

Suggested order: linting (small, mechanical), then the clock (decided, mechanical but wide),
then the optional-features assessment (an investigation that ends in a recommendation, not code).

When a piece is done, record it in roadmap B28 and delete its section here; move this file to
`docs/archived/` when all three are.

## 1. clj-kondo linting

**State.** clj-kondo is not installed and the repo has no config of its own (`.clj-kondo/` holds
only a cache and imports, probably from the IDE). It runs through the JVM with nothing installed:

```sh
clojure -Sdeps '{:deps {clj-kondo/clj-kondo {:mvn/version "RELEASE"}}}' -M -m clj-kondo.main --lint src test dev
```

It takes about seven seconds and today reports 11 errors and 72 warnings. Nothing serious is in
`src`. The findings fall into three groups.

**False positives, to silence in a new `.clj-kondo/config.edn`:**

- 11 "Suspicious lock object" warnings: all are `(locking (:world run) ...)`, the engine's
  intended emit lock.
- 2 "Unresolved symbol" errors in `test/manor/calendar_test.clj` (`run`, `imported`): kondo
  doesn't know the `with-run` macro binds a name. A `:lint-as` entry for it fixes this.
- 6 "Namespace name does not match file name" errors: the scripts under `dev/*_check/`. Exclude
  those directories or that linter for them.

**Real problems:**

- `dev/replay.clj:43-44` calls `conversation/speaking-actions` with 2 arguments; it takes 3. The
  helper would throw if used.
- Five test files use a namespace they never require, so they pass only because something else
  loaded it first: `descriptions_test` (`manor.io.llm`), `items_test` and `person_aspects_test`
  (`manor.io.transcript`), `prompts_test` (`clojure.string`), `relations_test`
  (`manor.core.items.views`).
- `test/manor/lodge_test.clj` requires `manor.features.visits` twice.
- `test/manor/find_test.clj` reads a `:result` key kondo believes the map doesn't have, which may
  make an assertion vacuous. Not checked.

**Dead code:**

- One unused private function, `visits/position-title`.
- About a dozen unused requires, in `src` (`io/openrouter`, `tools/plain_cases_report`, two in
  `tools/scene_inspect`), in tests and in `dev/`.
- 34 unused bindings. Most are an unused `c` or `actor` argument in a handler with a fixed
  signature and can be renamed `_c`; some look like leftovers (`clock.clj` `minutes-per-round`,
  `building.clj` `result-args`, `works.clj` `args`, `web.clj` `awaiting`).
- Two redundant `let`s and four `(str "literal")` calls.

**To do.**

1. Add `.clj-kondo/config.edn` silencing the false positives. Check `.gitignore` keeps the cache
   out and lets the config in.
2. Fix the real problems and remove the dead code, so the lint is clean.
3. Add a `:lint` alias to `deps.edn` with a pinned version, and a line in AGENTS.md ("Working on
   it") telling agents to run it before committing. A clean baseline is what makes a new warning
   mean something.

**Offered to the user, not yet asked for:**

- `clojure-lsp diagnostics`, which finds public vars nothing uses across the project (kondo only
  sees unused private ones).
- A babashka report from kondo's analysis output (`--config '{:analysis true :output {:format
  :edn}}'`) of the longest functions and largest files. The largest are `features/works.clj`
  (about 1,600 lines), then `features/visits.clj`, `judging/scene.clj` and `core/items.clj`
  (about 900 each). Linters say nothing about complexity; this would.

## 2. The clock is no longer optional

**Decided by the user:** if the optional clock is only there to allow bare round numbers, take it
out. It is. `manor.clock` is the Gregorian `java.time` clock in every scenario that has one, the
Qing palace included (its `calendar.edn` says there are no lunar dates yet). A different calendar
would be a different piece of work and is not a reason to keep this.

**State.** `(:clock world)` appears 90 times in 35 files under `src`. Many are a branch between
a time and a round number: `[09:30]` or `[r3]`, "Saturday 15 October 1904, 09:30" or "Round 3",
"30 min" or "2 rounds". The rest just read the clock to pass it on, and stay. The files with the
most: `features/works`, `features/visits`, `features/deliveries`, `tools/scene`, `core/purchases`,
`engine/prompt`, `judging/steward`, `tools/web`. Some mechanics refuse to work without one
(`calendar` throws; `arrivals/return-reason` says "there is no clock here").

**Who has no clock.** The scenarios `village`, `treasure` and `quiz` under `src/manor/scenarios/`
and the test scenario `prize`. Tests may also start runs or build worlds with no clock inline
(`engine_test`, `prompt_test` and others): find them by making the clock required and running the
suite. The roadmap entry B28 was first written naming `hamlet` too; that was wrong (its fixture
has a clock) and is corrected.

**Approach.**

1. Give the four clockless scenarios a clock in their `:init` (`{:start "..."
   :minutes-per-round 30}`), and fix the tests that assert on `[r3]` or "Round 3" text.
2. Make a missing clock an error at start-up, in `engine/init!` beside the existing
   `clock/problems` check, and say so in `docs/scenario-authoring.md` (`:init`'s `:clock` becomes
   required).
3. Delete each no-clock branch. A good half-way step is helpers in `manor.clock` that take the
   world, so call sites stop destructuring the clock at all.
4. Update the docstring of `manor.clock` ("for scenarios that want it") and the docs that call
   the clock optional (AGENTS.md's layout line, DESIGN.md, scenario-authoring).

**Watch for.**

- Replay must still reproduce old events (invariant 2), but old runs needn't load (AGENTS.md:
  don't keep backwards compatibility with old runs for major changes).
- Narration and prompt text change for the four scenarios only. Check the prompt-cache layout in
  `engine/prompt` isn't disturbed for the others: their text should be byte-identical. The
  `prompt-baseline/` directory at the repo root may help; I haven't looked at what it holds.
- `:max-rounds`, `:build-rounds` and the like stay in rounds. Rounds remain the engine's unit;
  only showing them to models and people goes.

## 3. Assessment: what do optional features cost?

**The question, from the user:** every real scenario uses the shared ruleset (`manor.ruleset`)
and gets every mechanic. `village`, `treasure` and `quiz` are test scenarios too, and the user
has never looked at them. So how much complexity exists only so that a hypothetical scenario can
have no hiring, no shop, no items? This is an investigation: report findings and a
recommendation, and change nothing until the user decides.

**First counts** (rough, from grep, to be redone properly):

- 23 places test a scenario key such as `(:items scenario)` or `(:calendar scenario)`, a third
  of them in `engine.clj`.
- 27 `enabled?` calls in 11 files (`items/enabled?`, `space/enabled?`, `place-review/enabled?`).
- Five `install` functions (`hiring`, `visits`, `contacts`, `works`, `deliveries`), each wrapping
  the scenario map, with ordering rules in their docstrings ("install after hiring and visits")
  that `manor.ruleset` has to honour.
- The scenario map itself: about twenty optional keys in `docs/scenario-authoring.md`.

**What to find out.**

1. For each optional mechanic, what code exists only for its absence: the checks above, plus
   `nil`-tolerant accessors and tests of the "without X" case.
2. What the `install` pattern costs against a ruleset that simply lists its parts: the ordering
   rules, the idempotence code ("remove then conj"), the wrapped `:init` functions.
3. What the test scenarios need. `prize` and `hamlet` are small on purpose so engine tests stay
   fast and readable; a mandatory full ruleset would cost that. Measure rather than guess: how
   much slower is a test on the `household` fixture than on `prize`?
4. What the user's goal of generating other scenarios (roadmap section A) needs. A generated
   scenario on the shared ruleset needs no optionality; a generated ruleset would.

**Likely shapes of the answer,** to test against the findings, not to assume:

- Keep the engine generic (it already names no feature) and make the *ruleset's* mechanics
  unconditional among themselves: inside `core/`, `judging/` and `features/`, stop asking whether
  items, space, positions or a calendar exist. This is where most of the checks are.
- Or keep things as they are, if the count of absence-only code turns out small. The first
  counts suggest optional mechanics cost much less than the optional clock did.

**Related, noticed during the refactor.** After it, features require each other in four places:
`contacts` → `visits` (sending for someone is a visit), `contacts` → `hiring` (place offers),
`shop` → `deliveries` (goods sent up), and `appointments` → `hiring` for one function,
`not-a-post-reason`, which could move to `core/positions`. The user suspected more entanglement
in this tier than is easy to see; the first three look like the design, but nobody has read the
bodies to check.

## Tools left from the refactor

Useful for all three, and not in the repo (they were scratch files; rewrite as needed):

- kondo's analysis output gives every var definition and usage with file, row and column. A
  short babashka script over it answers "who uses this var", "which requires exist for one
  function" and "what does this namespace reach". That is how the tiers were derived.
- Moving a function between namespaces by rewriting each usage at its recorded position is
  reliable; `sed` on alias prefixes is not, because aliases differ between files.
- After any move, lint before and after and diff the two with line numbers stripped: the only
  differences should be the ones intended. Then run `clojure -M:test`.
- `clojure -M:test -n manor.tiers-test` checks the tier rule in two seconds.
