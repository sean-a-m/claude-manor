# Architecture Simplification & Cross-Cutting Mechanics Refactor

**Status:** Design agreed (2026-12-03); all phases (0–6) done (2026-12-04); archived. Each phase's status line records where the build differs from the plan below. Supersedes the ad-hoc options list in `docs/investigations/cross-cutting-mechanics-audit.md` as the concrete build plan for roadmap **B35**, and folds in **C18**, **C19**, and the remaining cleanup in `docs/refactor-follow-ups.md`.

Each phase in Section 4 is designed to be handed off independently to a coding agent on its own branch/worktree. Update a phase's status line when it lands.

---

## 1. Why the Codebase Currently Trips Up Coding Agents

At ~30.4k lines across 123 Clojure namespaces (with clean namespace tiers enforced by `manor.tiers-test`), raw size is not the problem. The problem is that **cross-cutting questions cannot be answered locally**: whenever a task asks for a general rule over *"every event"*, *"every action"*, *"everything a character sees"*, or *"every judged activity"*, a conscientious agent has to read dozens of files to prove it hasn't missed an edge case or created a double-fire. That triggers long verification spirals and context exhaustion (as happened building `docs/archived/knowledge-jev-design.md`, which required five standalone read-only audits in `docs/investigations/knowledge-jev-audits/`).

Specifically, seven structural tangles cause almost all of the friction:

1. **Dead-weight `:simultaneous` turn machinery warps the engine.** Zero real or example scenarios use simultaneous groups (even `scenarios/quiz.clj` returns 1-agent groups; only `test/manor/scenarios/prize.clj` and a few engine tests use `:schedule :simultaneous`). Yet supporting multi-agent groups is the sole reason for `resolve/prepare-action`, the `:commit` callback threaded through `round` → `seat` → `turn` / `plain` / `ask`, the `:applied?` hack on `:finals`, `simultaneous?` tool-filtering, and ~11 redundant `(locking (:world run) ...)` blocks.
2. **`:kind` conflates three orthogonal axes—and `:max-queries` is the glue holding that conflation together.** An action's `:kind` (`:free`, `:final`, `:query`, `:act`, `:converse`, `:ask`) mixes *(a) ends the turn?*, *(b) calls a model/bridge/judge?*, and *(c) hands control inline to other agents*. That forced `:kind-for` (5 actions + `portion`), dual-arity `:reply` fns, `:judge-job` (`resolve-judged!`), `:ends-turn?` + `:applied?` on `travel`, and `:kind :ask` (`ask/run-ask!`). Meanwhile `:max-queries`—originally a coarse sanity check redundant with `:max-steps` + `:per-turn` + `:max-cost`—is the *only* reason `turn.clj`, `talk.clj` (`may-query?`, `line-queries`, `speaking-turn-steps`), `actions.clj` (`:query-limit?`), `ruleset/rules.clj`, and 8 prompt templates have to distinguish "a free action that calls a model" from one that doesn't.
3. **Round-robin nested turns and occupation interruption are implicit boolean flags smeared across 5 files.** `keep-occupation?` (20 sites), `stop-interrupted!` (6+ sites), `:leaves-occupation?` (`let-pass`, `stop-them`), `resume-left-off!`, and `tools-now` polling `(:begun? turn)` hide what is actually a small, bounded 4-mode state machine.
4. **No single post-commit event boundary outside the world lock.** `run/emit!` holds the world lock, so reactive model checks (knowledge, relations) cannot hook into it. With ~50–60 `emit!` sites across 10 engine files, `knowledge-jev` had to wire manual `before`/`subvec` slices across `resolve.clj`, `ask.clj`, `talk.clj`, `round.clj`, and `engine.clj`, with nothing structurally preventing a missed or double-checked event.
5. **Two separate paths to the scene judge.** Timed jobs ending at round start (`engine/work.clj`, running in `future`s on a snapshot with `defer-records?` and `decide-deferred!`) and immediate `:judge-job` acts (`engine/resolve.clj/resolve-judged!`, running inline) duplicate every pre- and post-judge step (`ask-uncovered`, `ask-judge`, `update-work-relations!`, knowledge checks).
6. **172 unschematized event types with scattered metadata, split perception, and leaky narrations.** Event `:data` keys follow no convention (`:to` is a place or a person; `:item` is an id or a full item map; ids sit in `:changes[]`, `:moved[]`, `:made[]`, `:gone[]`), forcing `knowledge/subjects-involved` to walk every string in an event's data. Four narrations print names baked into event payloads instead of looking up ids via `narrate/names` (C18). Audience perception is split across constructor `:visible-to`, `physical/perceivable` (unconscious/blind/deaf), and ad-hoc consumer sleep/hibernation checks (`attending?` / `listening?`).
7. **Scene-judge input reads the raw world in 7 places (C19), and bloated docs/leaf files inflate baseline context.** `made-review` and `place-review` still read the unprojected real world; ~12–14 mostly-built design docs linger in active `docs/` and in `AGENTS.md` (loaded on every turn); `DESIGN.md` is stale; `docs/scenario-authoring.md` is 4,595 lines; and 4 leaf files (`works.clj` 1,636L, `items.clj` 1,105L, `visits.clj` 958L, `scene.clj` 904L) pack many unrelated concerns together.

---

## 2. Target Architecture

### 2.1 Single-Writer Sequential Rounds

- `:schedule` is either `:round-robin` (default) or `(fn [world]) -> [agent-id ...]` returning a flat ordered vector of agent ids (e.g., `quiz.clj` returns `[]` when finished). No multi-agent groups, no `:simultaneous`.
- The run's single-thread executor is the **only writer thread**. (`work/finish-jobs!` and `work/run-tidy!` still run read-only model calls in `future`s on a snapshot and apply all records/events sequentially on the round thread.)
- `(locking (:world run) ...)` exists in only **two places**: `manor.engine.run/emit!` and `manor.tools.scene/snapshot` (so the web UI reads a matching `@world` + `@events` pair).

### 2.2 The 4-Mode Turn State Machine

With the GM role already removed (`7ae20ca`) and `:simultaneous` deleted, every turn—whether LLM (`:tools` or `:plain`) or `:human`—runs in one of **4 explicit modes**, with nesting depth strictly **≤ 2** and acyclic:

```
Round pre-turn phase (arrivals, releases, tidy, finish-jobs, steward, weather, bridges, systems, place-reviews, calendar)
  └─▶ flush-observers!
  └─▶ for each due agent (+ one trailing pass for mid-round wakings):
        │
        ▼
  ┌──────────────────────────────────────────────────────────────────────┐
  │ :turn  (normal participant turn: :tools, :plain, or :human)          │
  │   occupation: :end-on-action  │  handoffs: :converse, :react         │
  │   max-steps: (:max-steps opts)                                       │
  └───────┬──────────────────────────────────────────────┬───────────────┘
          │ converse                                     │ action with :react
          ▼                                              │ (ask-along, walk/travel stop)
  ┌────────────────────────────────────────────┐         │
  │ :speaking  (one speaker's line in talk)    │         │
  │   occupation: :preserve                    │         │
  │   handoffs: :react (ask-along only)        │         │
  │   max-steps: fixed coarse cap (e.g. 10)    │         │
  └───────┬────────────────────────────────────┘         │
          │ ask-along (:react)                           │
          ▼                                              ▼
  ┌──────────────────────────────────────────────────────────────────────┐
  │ :answer  (short inline response: ask-along, or pre-stop-them)        │
  │   occupation: :preserve  │  handoffs: none  │  max-steps: 3          │
  └───────────────────────────┬──────────────────────────────────────────┘
                              │ :turn trigger fires (stop-them → :traversal/kept)
                              ▼
  ┌──────────────────────────────────────────────────────────────────────┐
  │ :reaction-turn  (stopper's nested turn after stop-them)              │
  │   occupation: :end-on-final  │  handoffs: none                       │
  │   max-steps: (:max-steps opts)                                       │
  └──────────────────────────────────────────────────────────────────────┘
```

**Mode table (the single source of truth for `turn.clj`, `resolve.clj`, `ask.clj`, `talk.clj`, `seat.clj`):**

| Mode | Tools | Max steps | Allowed inline handoffs | Occupation policy |
|---|---|---|---|---|
| `:turn` | `turn-actions` (refreshed each step) | `(:max-steps opts)` | `#{:converse :react}` | `:end-on-action` |
| `:speaking` | conversation tools + `note` + `speaking-actions` | fixed coarse cap (e.g. `10`) | `#{:react}` | `:preserve` |
| `:answer` | asking's `:actions` + `note` | `3` | `#{}` | `:preserve` |
| `:reaction-turn` | `:turn`'s `:actions` + `own-tools` (minus `:converse`, `ask-along`) | `(:max-steps opts)` | `#{}` | `:end-on-final` |

**Occupation policies (one small function in `resolve.clj`):**
- `:end-on-action` — any accepted action frees an interrupted occupation unless it is `:carry-on` or marked `:leaves-occupation? true`; forfeiting resumes it.
- `:end-on-final` — free actions leave an interrupted occupation set aside; an accepted turn-ending action frees it unless `:carry-on` or `:leaves-occupation? true`; forfeiting resumes it.
- `:preserve` — never frees an interrupted occupation.

Note: without a GM seat, every turn mode ends on its **first** accepted turn-ending action (`max-finals` is always `1` and can be dropped from `call-opts`).

### 2.3 The Decoupled Action Spec (and Dropping `:max-queries`)

**What we keep for limits:**
- **Simulation-flow limits (kept):** `:per-turn` (and `:limit-key`, e.g. 1 `say`/`whisper`, 1 `converse`, 1 `invite`, 1 `find`, 3 impeded `walk`s), `conversation/passes` (2 passes + last word), and per-line `:per-turn 1` on speaking-line extras where appropriate.
- **Coarse cost/runaway guards (kept):** `:max-steps` per turn/mode (40 for `:turn`/`:reaction-turn`, ~10 for `:speaking`, 3 for `:answer`) and `:max-cost` per run.
- **Dropped completely:** `:max-queries`, `:query-limit?`, `a/query-limited?`, `:queries` in turn state, `talk/may-query?`, `talk/line-queries`, `talk/speaking-turn-steps`, `[:state :max-queries]`, and the query-counting wording across `rules/sections/turns.md` and `docs/hints/{invite,amount,read,put-down}.md` (plus their `plain/` and `interpreter/` counterparts).

**Decoupled action spec:**
1. **Turn semantics (`:kind` + optional `:ends-turn?`):**
   - `:kind` is one of `:free`, `:final` (default), `:act` (operator-approved bridge), or `:converse` (the single multi-speaker conversation loop).
   - For the 2 actions whose turn-ending depends on args or outcome (`put-down`, `travel`), an optional `:ends-turn? (fn [world actor args result events]) -> bool` decides after execution.
   - **Deleted:** `:kind :query`, `:kind :ask`, `:kind-for`.
2. **Execution (`:effect` for pure actions; `:run` for service-calling actions):**
   - Pure actions (~55 of 80) stay untouched: `:valid?`, `:effect (fn [world actor args] [events])`, optional `:reply (fn [world actor args] data)`.
   - Actions that may call a bridge, adjudicator, decision model, or scene judge (~20 of 80) use `:run (fn [world actor args services] {:events [...] :result ...})` (with `:bridge` and `:adjudicate` kept as thin declarative sugar that compiles to `:run` in `resolve.clj`, so simple bridge/adjudicator actions stay concise data maps).
   - `:reply` always has **one** signature: `(fn [world actor args])` for pure `:effect` actions, or `(fn [world actor args outcome])` where `outcome` is `{:result ... :events ...}` for `:run`/`:react` actions. No dual-arity `:reply` fns.
   - `services` provides `:bridge`, `:adjudicate`, `:decide`, `:judge-job` (using the unified scene-judge pipeline in 2.5), `:recent`, and `:events`.
   - `:admission` stays a single pre-check inside `resolve/execute!` right after `a/check` (no `prepare-action`, no `dissoc :admission`).
3. **Inline responses (`:react` absorbs `:ask`):**
   - `ask-along` becomes a `:free` action with `:effect` + `:react` + `:reply`.
   - `ask/run-ask!` is deleted; every inline-response action (`ask-along`, `walk`, `travel`) goes through `resolve/execute!` → commit → `flush-observers!` → `ask/run-reactions!` → `:reply`.

**Verification against the complex actions:**
- `read`, `invite`, `portion/divisible` (`take`/`give`/`put-in`/`put-down`), `walk`, `travel`: each becomes one `:run` (calling a service only when needed) + one `:reply`, zero `:kind-for`.
- `act-on`, `take-hold`, carrying `put-down`: call `(:judge-job services)`, deleting `:judge-job` as a top-level action key and deleting `resolve-judged!`.
- `ask-along`: `:free` + `:effect` + `:react` + `:reply`, deleting `:kind :ask` and `ask/run-ask!`.

### 2.4 High-Water Post-Commit Observer Cursor (`flush-observers!`)

- Each run holds `(:observed-through run)` (an atom initialized to `0`, and set to `(count events)` on load/replay so replay never re-runs observers).
- `run/emit!` stays small and pure-shell: acquires the UI-snapshot lock, stamps, filters via audience, applies, persists, runs `due-learned`, notifies listeners.
- `engine/flush-observers! [run source]` (called outside locks at clean boundaries: end of `resolve/execute!`, end of `work/apply-job!`, end of `round.clj`'s pre-turn phase, end of `engine/command!`):
  1. Reads `(subvec @(:events run) @(:observed-through run))`.
  2. Advances `observed-through` to `(count @(:events run))` **before** calling observers (preventing re-entrancy loops if an observer emits `:knowledge/learned` or failure events).
  3. Runs registered post-commit observers (`judges/check-events-knowledge!`, future observers) on that exact slice.
- Conversation lines keep their `:conversation` tag so per-action flush skips them and `talk/judge!` evaluates the whole conversation once.
- **Invariant:** it is structurally impossible for an event to be missed or double-checked, eliminating manual `before`/`subvec` slicing across `resolve.clj`, `ask.clj`, `round.clj`, and `engine.clj`.

### 2.5 One Path to the Scene Judge

Both timed jobs ending at round start (`engine/work.clj`) and immediate judged acts (`act-on`, `take-hold`, carrying `put-down`) share two functions:
1. **`prepare-job [run world job work]`** — read-only on `world`, safe to run in a `future`: runs `ask-uncovered` (deferred) and `ask-judge` on `(:world uncovered)` (deferred), returning `{:uncovered ... :verdict ... :failure ... :records [...]}`.
2. **`apply-job! [run job work prepared outcome-events-fn]`** — runs sequentially on the round/turn thread: emits uncovered events, replays `:records`, emits the outcome events (`work-done`/`work-ended` or immediate act events), runs `update-work-relations!`, flushes observers (`flush-observers!`), and runs `:after-job` hooks (for timed jobs).

Every future pre-judge or post-judge mechanic is written **once**.

### 2.6 Declared Event Contract, Unified Audience, & Non-Leaking Narration (C18)

- **Event subjects multimethod:** add `(defmulti subjects ...)` in `manor.knowledge` (alongside `w/perceived-by` and `w/done-to`), implemented right next to each event's reducer/perception methods, returning the typed subjects (`[:location id]`, `[:item id]`, etc.) involved in that event. Replaces `knowledge/subjects-involved`'s walk-all-strings heuristic.
- **Unified audience function:** one function settling who actually took an event in—covering `:visible-to`, consciousness, senses (`perceived-by`, `done-to`), and sleep/hibernation (`asleep?`, `hibernating?`)—replacing split checks across `physical/perceivable`, `attending?`, and `listening?`.
- **Non-leaking narration (C18):** fix `:item/added`, `:item/found`, `:item/work-done` (`:gone`, `:absorbed`, `:made`), and between-stops so they resolve display names by id through `narrate/names` (respecting `concealed-names`) rather than printing names baked into `:data`.
- **Fast structural test (like `tiers_test.clj`):** machine-checks event invariants (e.g., every emitted event has a `narrate/describe` or is `:operator`/`:system`; every `:sight` event touching locations/items declares `knowledge/subjects` or an explicit exemption) so agents never need multi-file manual audits.

### 2.7 Single Projected Judge View (C19)

One function builds a projected scene/judge view from `(knowledge/world-for world actor)` containing items, people, `between` records, custody lines, and recent lines. `judging/scene`, `judging/made-review`, and `judging/place-review` take that projected view instead of making 7+ separate reads of raw `world`.

### 2.8 Clean Docs & Leaf File Boundaries

- Archive finished design docs (moving open bullets to `docs/roadmap.md`) and slim `AGENTS.md` upfront (**Phase 0**) so every subsequent agent starts with minimal baseline context.
- Update contract docs incrementally during code phases; rewrite `DESIGN.md` (with the 4-mode diagram and 22-key world map), split `docs/scenario-authoring.md` (4,595 lines) into topic reference files, split the 4 oversized leaf files (`works.clj`, `items.clj`, `visits.clj`, `scene.clj`), and flatten `ruleset.clj`'s 5 `install` wrappers at the end (**Phase 6**).

---

## 3. Handoff Protocol for Agents

When picking up a phase from Section 4:

1. **Create your own worktree from `master`** (`git worktree add ~/development/git-worktrees/claude-manor/<branch> -b <branch> master`). Never reuse another agent's worktree.
2. **Do exactly one phase per branch/PR** (unless the user explicitly asks to combine two).
3. **Read only the files listed in your phase's scope** plus `AGENTS.md` and this document. Respect the **Non-Goals** list strictly—do not audit or "fix while here" concerns owned by later phases.
4. **Prompt audience parity:** any change to model-facing text must update `:tools`, `plain/`, and `interpreter/` variants together and keep `docs/prompts.md` current (`AGENTS.md`).
5. **Before committing:** run `clojure -M:lint`, `clojure -M:test -n manor.tiers-test`, and `clojure -M:test`. Update this document's status line for your phase (and `docs/roadmap.md` if an item closes). Do not merge to `master` unless asked.

---

## 4. Phased Work Plan

### Dependency Overview

```
Phase 0 (Docs cleanup / slim AGENTS.md)   ── independent; recommended FIRST to reduce context load
Phase 1 (Delete :simultaneous)
   └─▶ Phase 2 (flush-observers! cursor + unified scene-judge path + engine/mock.clj)
          └─▶ Phase 3 (Decoupled action spec + drop :max-queries + 4-mode turn frames)
Phase 4 (Event contract + unified audience + C18 + event test)  ── independent of Phases 1–3
          └─▶ Phase 5 (Projected judge view / C19; benefits from Phases 2 & 4)
                 └─▶ Phase 6 (Split giant leaf files + flatten ruleset/install + DESIGN.md + split scenario-authoring.md)
```

---

### Phase 0 — Archive Completed Design Docs & Slim `AGENTS.md`

- **Status:** Done (2026-12-03, branch `arch-phase-0-docs`): eleven built design docs archived with their leftovers in `docs/roadmap.md` (B16, B20, B27, B30–B32, B36, new B39), `AGENTS.md`'s table and Layout trimmed, the archiving rule reworded.
- **Depends on:** None (recommended first; pure docs PR)
- **Goal:** Cut baseline agent context noise by archiving design docs whose features are already built and trimming `AGENTS.md`'s document table.
- **Scope:**
  - Review the 17 design docs in `AGENTS.md`'s table (`between`, `claudeworth`, `containers-as-stores`, `custody`, `fixtures`, `hidden-knowledge`, `household-1904`, `knowledge-jev`, `personality-aspects`, `plain-interface`, `prompt-extraction`, `relations-jev`, `selling`, `traversal`, `weather`, `works-away`, `written-text`).
  - For each doc whose implementation phases are done (keeping only genuinely active/unbuilt proposals like `plain-interface-design.md`, `containers-as-stores-design.md`, `prompt-extraction-design.md`, `architect-follow-up.md`, and this doc):
    1. Ensure any remaining open questions, real-run checks, or follow-ups are captured as crisp bullets under its existing `docs/roadmap.md` entry.
    2. Move the doc to `docs/archived/` (`git mv`).
    3. Remove its row from `AGENTS.md`'s active-design table and update any cross-links in `docs/` or code comments that point to its old path.
  - Trim verbose multi-sentence status paragraphs in `AGENTS.md`'s remaining table rows to 1 short line each.
  - Collapse or trim clearly finished historical prose in `docs/roadmap.md` where safe without losing open items.
- **Non-Goals:** Do not edit `README.md`. Do not rewrite `DESIGN.md` or split `docs/scenario-authoring.md` yet (that's Phase 6). No code changes.
- **Verification:** `grep -rn` for broken `docs/` paths across `src/`, `docs/`, and `AGENTS.md`; confirm `clojure -M:test` is untouched (no code edits).

---

### Phase 1 — Delete `:simultaneous` Turns & Multi-Agent Schedule Groups

- **Status:** Done (branch `arch-phase-1-sequential`). Rounds run `round/run-turn!` one agent at a time; `resolve/resolve!` does the structural check and `:admission` itself; `turn/handle-call` applies a final at once (an answer's own turn ends its occupation through `:final-keeps-occupation?`). `(locking (:world run) ...)` remains only in `run/emit!` and `tools.scene/snapshot`.
- **Depends on:** None (Phase 0 recommended first)
- **Goal:** Make rounds strictly sequential (single writer thread), removing two-phase action commits, `:commit` callbacks, `:applied?`, and redundant world locks.
- **Scope:**
  - `src/manor/engine/round.clj`:
    - Simplify `schedule` to return a flat vector of agent ids (`:round-robin` default, or `(fn [world]) -> [id ...]`). Update `src/manor/scenarios/quiz.clj` if its `:schedule` returns nested vectors.
    - Replace `run-group!` with `run-turn!` (single agent at a time; no `simultaneous?`, no `future`, no deferred final loop, no `:applied?` check).
    - Drop unnecessary `(locking (:world run) ...)` wrappers in `round.clj` (keep `run/emit!`'s lock).
  - `src/manor/engine/resolve.clj`:
    - Collapse `prepare-action` into `resolve!`; remove `dissoc :admission` gymnastics.
    - Remove redundant `(locking (:world run) ...)` blocks in `resolve.clj`, `ask.clj`, `talk.clj`, `judges.clj`, `engine.clj` (verify only `run/emit!` and `tools/scene/snapshot` still lock `:world`).
  - `src/manor/engine/seat.clj` & `src/manor/engine/turn.clj` & `src/manor/engine/plain.clj` & `src/manor/engine/ask.clj`:
    - Remove `simultaneous?` filtering in `seat/turn-actions`.
    - Remove the `:commit` callback from `call-opts` (call `resolve/resolve!` directly) and remove `:applied?` on `:finals`.
    - Remove `:max-finals` from `call-opts` (always 1 without GM).
  - `src/manor/actions.clj`: remove `:applied?` documentation note.
  - Tests & docs:
    - Update `test/manor/scenarios/prize.clj`, `test/manor/travel_test.clj`, `test/manor/activity_check_test.clj`, `test/manor/engine_test.clj`, and any other test referencing `:schedule :simultaneous` or group-nested `:schedule` fns.
    - Update the `:schedule` / simultaneous turn bullets in `docs/scenario-authoring.md` and `DESIGN.md`.
- **Non-Goals:** Do not change `:kind`, `:kind-for`, `:max-queries`, `:judge-job`, or `emit!` observers yet (those are Phases 2–3). Keep `work/finish-jobs!` and `work/run-tidy!` read-only `future` batching intact.
- **Verification:** `clojure -M:lint`, `clojure -M:test -n manor.tiers-test`, full `clojure -M:test`. Confirm `grep -rn "simultaneous\|prepare-action\|:applied?" src/` returns nothing.

---

### Phase 2 — High-Water Post-Commit Observer Cursor, Unified Scene-Judge Path, & `engine/mock.clj`

- **Status:** Done (branch `arch-phase-2-observers`). `manor.engine.mock` holds the mock model and decider. `judges/flush-observers!` runs the knowledge observer from the run's `:observed-through` cursor (set to the event count on start, load and branch) after an action, a query's result and its reactions, an asking and its answers, `judges/apply-job!`, each turn, the round's pre-turn phase and its end, and `engine/command!`; `test/manor/observers_test.clj` checks once-each. `judges/prepare-job` / `judges/apply-job!` are the one scene-judge path for `work/finish-jobs!` and `resolve/resolve-judged!` (now a thin wrapper); `:after-job` hooks run only for timed jobs, as before.
- **Depends on:** Phase 1
- **Goal:** Guarantee every emitted event is seen by post-commit observers exactly once (audit #3), unify timed jobs and immediate judged acts onto one scene-judge pipeline (audit #5), and reduce `engine.clj` fan-out.
- **Scope:**
  - **High-water observer cursor (`src/manor/engine/run.clj`, `judges.clj`, `resolve.clj`, `ask.clj`, `talk.clj`, `work.clj`, `round.clj`, `engine.clj`):**
    - Add `:observed-through (atom 0)` to the run map in `engine/make-run` (initialized to `(count events)` when loading/branching a run).
    - Add `flush-observers! [run source]` (e.g., in `engine/judges.clj` or `engine/run.clj`): takes `(subvec @(:events run) @(:observed-through run))`, advances `:observed-through` to `(count @(:events run))` first, and runs post-commit observers (`check-events-knowledge!`, skipping `:conversation`-tagged lines which `talk/judge!` handles).
    - Replace all manual `before`/`(subvec @(:events run) before)` knowledge-check wiring across `resolve.clj`, `ask.clj`, `round.clj`, and `engine.clj` with `flush-observers!`.
    - Add a unit/engine test verifying that no event is seen twice across `run-query!` + `:react`, `work/finish-job!` + `round.clj`, and `engine/command!`, and that loading/replaying a run does not re-trigger observers on historical events.
  - **Unified scene-judge pipeline (`src/manor/engine/work.clj`, `src/manor/engine/resolve.clj`):**
    - Extract `prepare-job [run world job work]` and `apply-job! [run job work prepared outcome-events-fn]` in `work.clj` (or `judges.clj`).
    - Route both `work/finish-jobs!` (calling `prepare-job` in `future`s, then `apply-job!` in order) and `resolve/resolve-judged!` (calling `prepare-job` then `apply-job!` inline) through those exact two functions.
    - Verify `models/decide-deferred!` / `defer-records?` works uniformly for both.
  - **Extract `src/manor/engine/mock.clj`:**
    - Move `conversation-mock`, `mock-llm`, `mock-decide-policy`, and their `judging/*` requires out of `src/manor/engine.clj` into `src/manor/engine/mock.clj` (reduces `engine.clj` fan-out from ~38 to ~20).
- **Non-Goals:** Do not redesign the action spec (`:kind`, `:judge-job`, `:ask`) or turn modes yet (that is Phase 3—`resolve-judged!` still exists as a thin 10-line wrapper calling `prepare-job`/`apply-job!` until Phase 3 folds it into `:run`).
- **Verification:** `clojure -M:lint`, `clojure -M:test -n manor.tiers-test`, full `clojure -M:test` (especially `knowledge_jev_test`, `work_test`, `traversal_test`, `replay` assertions).

---

### Phase 3 — Decoupled Action Spec, Drop `:max-queries`, & Explicit 4-Mode Turn Frames

- **Status:** Done (branch `arch-phase-3-actions`): no `:max-queries`; four turn modes with occupation policies (`turn/modes`, `resolve/apply-occupation-policy!`); `:kind` is only `:free`, `:final`, `:act` or `:converse`; `:run` with the engine's services (`resolve/execute!`) and the `:bridge`/`:adjudicate` shorthand; `:react` on any action; `:ends-turn?`; one `:reply` signature per form; the spec checked by `actions/spec-schema` (`test/manor/actions_spec_test.clj`). Where it differs from the design as written: a stopped walker's whole answer runs as a `:reaction-turn` (not a 3-step `:answer` first); `:handoff :react` was added to the spec, so modes that run no answers don't offer an action whose point is answers; `walk` and `travel` keep a plain `:effect` beside `:run`, for the move nobody is asked about; a `:world` service gives a `:run` the live world after a model call; a refused check or admission replies `rejected:` (`error:` is only for malformed arguments, an unknown tool and a failed enquiry).
- **Depends on:** Phase 2
- **Goal:** Simplify `actions.clj`, `turn.clj`, `resolve.clj`, `ask.clj`, `talk.clj`, and `seat.clj` to the decoupled action model and 4-mode turn state machine in Sections 2.2–2.3.
- **Scope:**
  - **Drop `:max-queries`:**
    - Remove `:max-queries` from `engine/default-opts`, `ruleset/init.clj`, `ruleset/rules.clj`, `turn.clj` (`:queries` state + check), `seat.clj`, `ask.clj`, `talk.clj` (`may-query?`, `line-queries`, `speaking-turn-steps` — give `:speaking` a simple fixed coarse `max-steps`, e.g. `10`, while preserving `:per-turn 1` on speaking-line extras), `actions.clj` (`:query-limit?`, `query-limited?`), `ruleset/actions.clj` (`walk`, `travel`), `tools/plain_cases.clj`, and tests asserting query limits.
    - Update all 3 prompt audiences (`:tools`, `plain/`, `interpreter/`): `rules/sections/turns.md`, `plain/rules/sections/turns.md`, `agent/reminder-early.md`, `interpreter/several-things-chain.md`, and remove/simplify `docs/hints/{invite,amount,read,put-down}.md`. Keep `docs/prompts.md` and `README-FOR-AGENTS.md` current.
  - **Explicit 4-mode turn frames:**
    - Define the 4 modes (`:turn`, `:speaking`, `:answer`, `:reaction-turn`) as explicit data maps with `:max-steps`, `:handoffs`, and `:occupation-policy` (`:end-on-action` | `:end-on-final` | `:preserve`).
    - Replace `keep-occupation?` booleans across `seat.clj`, `talk.clj`, `ask.clj`, `turn.clj`, and `resolve.clj` with `:occupation-policy`.
  - **Decoupled action spec:**
    - Replace `:kind :query`, `:kind :ask`, `:kind-for`, `:judge-job`, and dual-arity `:reply` with `:kind` (`:free` | `:final` | `:act` | `:converse`), optional `:ends-turn?`, `:effect` or `:run` (keeping `:bridge`/`:adjudicate` as thin sugar in `resolve.clj`), and `:react`.
    - Add `:judge-job` to `resolve/query-services` (calling Phase 2's `prepare-job`/`apply-job!`) and delete `resolve-judged!`.
    - Migrate `ask-along` (`core/custody.clj`) to `:free` + `:effect` + `:react` + `:reply`; delete `ask/run-ask!`.
    - Migrate the `:kind-for` / `:judge-job` actions: `read` (`judging/read.clj`), `invite` (`features/visits.clj`), `portion/divisible` (`judging/portion.clj`), `walk` & `travel` (`ruleset/actions.clj`), `act-on`, `take-hold`, `put-down` (`judging/item_actions.clj`), plus any `:query-fn` actions (`find-person`, `schedule-visit`, `building`, `contacts`, `works`, `shop`, `find`).
    - Update `engine/plain.clj` and `turn/human-calls` to use the simplified `turn/handle-call` + mode frame.
  - **Action-spec schema test:**
    - Add a Malli schema in `actions.clj` (or `test/manor/actions_test.clj`) validating every action registered in `ruleset` and built-in actions against the allowed shapes.
  - Update the Actions & Turns sections of `docs/scenario-authoring.md`.
- **Non-Goals:** Do not change event shapes, `narrate/describe`, `knowledge/subjects-involved`, or `judge-view` (Phases 4–5). Do not split large feature files (Phase 6).
- **Verification:** `clojure -M:lint`, `clojure -M:test -n manor.tiers-test`, full `clojure -M:test` (including plain-interface, traversal, custody, portion, read, visits, and full-day mock scenario tests). Confirm `grep -rn ":kind-for\|:judge-job\|run-ask!\|max-queries\|keep-occupation?" src/` returns nothing.

---

### Phase 4 — Declared Event Contract, Unified Audience, & Non-Leaking Narration (C18)

- **Status:** Done (branch `arch-phase-4-events`): `knowledge/subjects` declared beside each event's reducer, `manor.core.audience` (recorded visibility at `emit!` and attending now), C18 closed, `test/manor/events_test.clj`
- **Depends on:** None (independent of Phases 1–3; can be run before or after them)
- **Goal:** Eliminate string-walking heuristics and scattered perception/narration checks by giving events a declared metadata contract, one audience function, and a fast test invariant (audit #1, #2, #6).
- **Scope:**
  - **Declared event subjects (`src/manor/knowledge.clj` + event-owning namespaces):**
    - Add `(defmulti subjects (fn [event] (:type event)))` (default `nil`) returning the typed subjects (`[:location id]`, `[:item id]`, etc.) an event involves.
    - Implement `knowledge/subjects` beside each relevant event's `apply-event` / `perceived-by` across `core/space.clj`, `core/items.clj`, `core/between.clj`, `judging/traversal.clj`, `judging/read.clj`, `judging/find.clj`, `features/*`, etc.
    - Replace `knowledge/subjects-involved`'s walk-all-strings scan with `knowledge/subjects`.
  - **Unified audience perception (`src/manor/core/physical.clj`, `src/manor/world.clj`, `src/manor/judging/knowledge.clj`):**
    - Provide one clear audience/perception helper covering `:visible-to`, consciousness, senses (`w/perceived-by`, `w/done-to`), and wakefulness (`occupation/asleep?`, `occupation/hibernating?`)—clearly separating "recorded visibility in `emit!`" from "actively attending onlookers" in one documented place rather than repeating `listening?`/`attending?` ad hoc.
  - **Fix C18 leaky narrations:**
    - Update `:item/added`, `:item/found`, `:item/work-done` (`:gone`, `:absorbed`, `:made`), and between-stops so `narrate/describe` resolves ids through `narrate/names` (using `concealed-names` for unknown hidden things) rather than printing raw names stored in `:data`.
    - Add tests on `test/fixtures/hidden.edn` proving a non-knower onlooker never sees a hidden thing's name in those four narrations.
  - **Fast structural event-invariant test (e.g. `test/manor/events_test.clj`):**
    - Checks that every `:sight` event whose narration references a location or item either defines a `knowledge/subjects` method or is listed in an explicit, commented allowlist.
    - Checks that every non-`:system`/`:operator` event type emitted in `src/` has a `narrate/describe` method.
  - Close roadmap **C18** and update `docs/scenario-authoring.md`'s Events section.
- **Non-Goals:** Do not change turn execution or action specs (Phases 1–3) or scene-judge projection (Phase 5).
- **Verification:** `clojure -M:lint`, `clojure -M:test -n manor.tiers-test`, `clojure -M:test -n manor.events-test`, full `clojure -M:test`.

---

### Phase 5 — Single Projected Judge View (C19)

- **Status:** Done (2026-12-04, branch `arch-phase-5-judge-view`): `manor.core.items.work/judge-view [world events job]` builds the scene judge's whole view on `knowledge/world-for`; `judging/scene/judge-request` reads only it (the engine passes `:events` instead of `:recent`); `made-review` reads candidates and `inspect` from the worker's projection; `place-review/public-world` conceals every hidden subject but the reviewed place, and drops reasons naming one. Tests: `test/manor/judge_view_test.clj`.
- **Depends on:** Phases 2 and 4 recommended (can run after Phase 2 independently)
- **Goal:** Eliminate the 7 separate raw-world reads feeding the scene judge and close C19 (`made-review` and `place-review` reading unprojected world state) (audit #4).
- **Scope:**
  - Introduce a single projected-view builder (e.g., `manor.core.items.work/judge-view [world events job]` or a small dedicated helper in `core/items/work.clj`) built from `(knowledge/world-for world (:actor job))` that produces all scene inputs in one place: room & container items, `judged-things`, people & custody lines, `between` records, weather line, and recent lines.
  - Refactor `src/manor/judging/scene.clj` to consume that projected view instead of re-reading raw `world` across multiple helpers.
  - Refactor `src/manor/judging/made_review.clj` to read from the worker's projection (same `knowledge/world-for` as the scene judge).
  - Refactor `src/manor/judging/place_review.clj` so hidden things are excluded from place descriptions/aspects (or explicitly decided with the user if place reviews should be omniscient—check Section 5).
  - Add regression tests on `test/fixtures/hidden.edn` verifying hidden things never leak into `scene`, `made-review`, or `place-review` prompts.
  - Close roadmap **C19**.
- **Non-Goals:** Do not split `judging/scene.clj` into multiple files yet (Phase 6).
- **Verification:** `clojure -M:lint`, `clojure -M:test -n manor.tiers-test`, full `clojure -M:test`.

---

### Phase 6 — Leaf Cleanup, `ruleset/install` Flattening, & Reference Docs Overhaul

- **Status:** Done (2026-12-04, branches `arch-phase-6a-splits`, `-6b-feature-splits`, `-6c-install`, `-6d-reference-docs`, `-6e-design-md`). `core/items` split into `items/access` and `items/events`, `judging/scene` into `scene/verdict`, `features/works` into `works/{record,orders,execution,away}`, `features/visits` into `visits/lifecycle`; the five `install` wrappers replaced by composition in `manor.ruleset/scenario`; `DESIGN.md` rewritten against the code (the world has 21 possible top-level keys, not 22); `docs/scenario-authoring.md` is an index over 16 topic files in `docs/reference/`. Not done: removing `items/enabled?`/`space/enabled?` guards, which waits on the optional-mechanics assessment left open in roadmap B28 (`features/` has none).
- **Depends on:** Phases 1–5 (run last, once action and event conventions are settled)
- **Goal:** Cut everyday file-read context load by splitting the 4 oversized leaf files, removing mutating `install` wrappers, updating `DESIGN.md`, and breaking up `docs/scenario-authoring.md`.
- **Scope:**
  - **Split oversized files along existing seams (keeping public facades clean so callers barely change):**
    - `src/manor/features/works.clj` (1,636L) → `works/{record,orders,execution,away}.clj` (with `works.clj` as the thin entry/facade).
    - `src/manor/core/items.clj` (1,105L) → move reducers + narration (~600L) into `core/items/events.clj` (required by `core/items.clj` so existing callers need zero require changes).
    - `src/manor/features/visits.clj` (958L) → split lifecycle tick + calendar sync from actions/views.
    - `src/manor/judging/scene.clj` (904L) → split prompt/view formatting from verdict validation/normalization.
  - **Flatten `ruleset.clj`'s 5 `install` wrappers (`docs/archived/refactor-follow-ups.md`):**
    - Replace `hiring/install`, `deliveries/install`, `visits/install`, `contacts/install`, `works/install` (and their fragile ordering rules) with explicit data composition in `ruleset.clj`.
    - Clean up redundant `items/enabled?`/`space/enabled?` guards inside `features/` where the ruleset guarantees them (if still warranted). The follow-ups file is now `docs/archived/refactor-follow-ups.md`; the optional-mechanics assessment is under roadmap B28.
  - **Architecture & reference docs overhaul:**
    - Rewrite `DESIGN.md` to accurately reflect the post-refactor engine (no GM, no simultaneous turns, the 4-mode turn state machine diagram, the 22 top-level `world` keys with owning namespaces, the high-water observer pipeline, and current `src/` layout).
    - Split `docs/scenario-authoring.md` (4,595L) into focused topic files under `docs/reference/` (e.g., `world-files.md`, `actions-and-turns.md`, `events-and-visibility.md`, `items-and-judging.md`, `household-features.md`, `testing.md`), keeping `docs/scenario-authoring.md` as a short index with links.
  - Close roadmap **B35** and move this design doc to `docs/archived/` when complete.
- **Non-Goals:** No new simulation mechanics or behavior changes.
- **Verification:** `clojure -M:lint`, `clojure -M:test -n manor.tiers-test`, full `clojure -M:test`.

---

## 5. Minor Decisions / Defaults for Phase Agents

- **Phase 3 — `:speaking` step cap:** default to a fixed coarse cap of `10` steps (enough for a couple of speaking-line actions like `open` + `give` + `reply` plus retries, without `speaking-turn-steps` arithmetic).
- **Phase 3 — `:bridge` and `:adjudicate` sugar:** keep them as thin declarative shorthand in `resolve.clj` alongside `:run`, so simple one-call actions (`consult-references`, `plan-work`, `find`, `quote-goods`) don't need boilerplate lambdas.
- **Phase 5 — `place-review` and hidden things:** default to filtering out all hidden subjects (`(reduce knowledge/conceal world (keys (:hidden world)))`) so a public place description never reveals a hidden room or stash. Confirm with the user only if a scenario explicitly wants a hidden clue written into a public room description.
