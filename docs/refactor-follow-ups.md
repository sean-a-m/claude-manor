# Follow-ups to the namespace tiers refactor

A handoff for a new session, written 2026-11-18 after the namespace tiers were merged to master
(roadmap B28; the rule is in AGENTS.md, "Namespace tiers"). One piece of work is left. Two
others are done and recorded in roadmap B28: clj-kondo linting (`clojure -M:lint`) and making the
clock required. The user's aim behind all of it: agents were taking a long time to reason through
changes, so cut what they have to read and check.

What is left is the optional-features assessment: an investigation that ends in a recommendation,
not code. When it is done, record it in roadmap B28 and move this file to `docs/archived/`.

## Assessment: what do optional features cost?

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
  counts suggest optional mechanics cost much less than the optional clock did (about ninety
  tests of `(:clock world)`, all gone now).

**Related, noticed during the refactor.** After it, features require each other in four places:
`contacts` → `visits` (sending for someone is a visit), `contacts` → `hiring` (place offers),
`shop` → `deliveries` (goods sent up), and `appointments` → `hiring` for one function,
`not-a-post-reason`, which could move to `core/positions`. The user suspected more entanglement
in this tier than is easy to see; the first three look like the design, but nobody has read the
bodies to check.

## Tools left from the refactor

Useful here, and not in the repo (they were scratch files; rewrite as needed):

- kondo's analysis output gives every var definition and usage with file, row and column. A
  short babashka script over it answers "who uses this var", "which requires exist for one
  function" and "what does this namespace reach". That is how the tiers were derived.
- Moving a function between namespaces by rewriting each usage at its recorded position is
  reliable; `sed` on alias prefixes is not, because aliases differ between files.
- After any move, `clojure -M:lint` should still report nothing. Then run `clojure -M:test`.
- `clojure -M:test -n manor.tiers-test` checks the tier rule in two seconds.
