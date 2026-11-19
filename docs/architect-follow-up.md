# Architect: recovered work and follow-up

## Status and sources

Handoff requested by the user on 2026-11-10 after recovering the `architect-changes` session.
The plan judge and multi-room schemes are built. The larger building changes below are **not
started** and still need decisions; this is not an approved implementation specification.
Roadmap: [B22](roadmap.md#b22-the-architect-plan-check-schemes-of-rooms-then-a-wider-structure).

The five core follow-ups were already in B22. The original session subsequently recalled wider
conversation topics that had not been written down: floor semantics, building beyond the home
area, broader remodelling, and an optional personality test. They are preserved here as open
scope, not promoted into settled requirements. Current implementation details below were also
checked against the code. Older speculative ideas are identified separately.

## What is built — preserve this

- `draw-plans {for rooms}` accepts up to six rooms in building order. A later room may join an
  earlier room by name. Each becomes its own priced plan; `:after` prevents commissioning it
  before the rooms it depends on are built. Only one construction is under way at a time.
  The original session recalls that drawing a scheme together but building it room by room was
  deliberate, to draw out construction, not an unfinished attempt at simultaneous building.
- Before drafting, a light judge refuses only an entry describing several rooms, an alteration
  of standing rooms, or a cross-floor door with no way to climb. It is deliberately permissive:
  foolish, extravagant or improper requests are not grounds for refusal.
- The engine annotates cross-floor doors with `:between-floors`, including links to earlier
  rooms in a scheme. Outside counts as ground level for this comparison. The model, not a
  phrase matcher, decides whether stairs or the description make the connection possible.
- The judge's answer has `allowed` and an optional refusal `reason`. **Do not revive the
  separate `reasoning` output field or restart its optimization loop.** Normal provider
  reasoning settings/logging remain unchanged; default effort is `low`. The user accepted
  stopping here rather than pursuing further tuning.
- A bad plan id lists the plan ids the caller holds. Nested argument keys are normalized
  (`connects_to` works within `rooms`); that decoder change applies beyond building too.

Relevant implementation: `src/manor/mechanics/building.clj`,
`src/manor/mechanics/building/plan_check.clj`, `src/manor/actions.clj`,
`resources/prompts/judges/plan-check.md`, and `mcp-servers/architect/`.
Contract: [scenario-authoring](scenario-authoring.md), architect section;
[Claudeworth design](claudeworth-design.md), §§6.4–6.5.

## Remaining work and decisions

### 1. Floors, outbuildings, and where construction is allowed

**Documented core:** allow floors not already present in the house: a known list such as
`:basement` through `:attic`, or arbitrary labels. Perhaps allow `:outside` for outbuildings
and garden buildings. Neither choice is settled.

**Current constraints:** `building/floors` derives the allowed set from existing home-domain
locations and excludes `nil` and `:outside`. Plans join home-domain locations or earlier rooms
of the scheme. Completed rooms are placed in `space/home-domain`. A scheme's first room must
join an existing home-domain location; it cannot simply create an unconnected building.

**Wider discussion to resolve:**

- What should a floor mean mechanically? Currently it labels/group rooms for presentation and
  constrains plan validation. Movement follows routes; it does not derive climb costs or
  permissions from floor labels. Construction opens zero-travel links, and stairs are ordinary
  locations. The judge's cross-floor rule is a plan-time check, not a general movement rule.
- Is widening the floor list enough, or should floors impose further structural rules?
- Should construction support detached buildings, other domains, or links to non-house
  places? These are separate questions: adding `:outside` to the floor list does not remove
  home-domain/connection restrictions. A detached building can still need a path to its yard.
- Check world-file loading/validation and export when changing the contract. Preserve the
  scene layout's treatment of levels: [scene-view-design §3.2](archived/scene-view-design.md#32-structure)
  orders known floors, puts unknown floors after them, and displays outside locations with the
  ground floor. A floor label is not the same thing as a region/domain.

### 2. Room kind from the plan

New rooms are currently always `:kind :room`. Carry a meaningful kind such as bedroom, stair
or kitchen through planning, drafting and completion, so a new bedroom counts for `sleep` and
bedroom discovery. The allowed kinds and their validation still need a design; changing the
room's prose alone is not enough. Check the household bedroom rules and scene/world-file views.

### 3. Remodelling existing rooms and their connections

**Documented core:** change a standing room's description or kind, or remove it.
**Wider discussion:** merge rooms, split rooms, replace rooms, and knock a door through between
two existing rooms. These operations were mentioned, not specified.

[Fixtures design](fixtures-design.md) concerns work on things, not a contract for altering room
identity or topology. Do not assume it already implements this. Before building removal,
merging or splitting, decide what happens to occupants, items, bedroom assignments, routes,
ongoing work and plans referencing affected rooms. The current Claudeworth design explicitly
assumes plans do not go stale because rooms are never removed; that assumption must be revisited.
All changes must remain engine-owned, event-sourced and replayable.

### 4. A reference library per setting

Replace the hard-wired Ashcombe YAML/spec excerpts with curated architectural references per
setting. This is an older deferred task too: Claudeworth design §6.5 and decision 9, and
`docs/archived/next-steps.md` under reference cleanup. B22 adds the per-setting direction.
The current search filters out non-architectural Ashcombe material; this is not a curated
replacement library. Its content, format and setting selection remain to be designed.

### 5. Who may commission and spend household money

A real run showed Pugh commissioning a plan he drew, using household funds and receiving his
fee. B22 marks intervention as **Perhaps**, not a decided restriction.

Claudeworth design decision 4 deliberately permits all characters to spend household funds,
including commissioning plans. Social station and instructions govern who attempts it;
code still checks access to plans, location, hours, funds and construction dependencies.
Do not silently add an architect ban or spender-role list as a bug fix. Ask whether authority
should remain social, become client approval, or use another explicit rule.

## Optional checks and non-requirements

- The original session recalls an agreed-but-skipped grandiose/“mad lord” run to see whether
  the judge allows bad-but-physical plans. The user allowed skipping it. It is optional
  verification, not an unfinished feature or permission for more paid runs.
- Six rooms per scheme is the current implementation limit, not a fundamental world rule.
  The 10% architect fee and `:build-rounds` testing override predate the recovered judge work;
  neither is a newly agreed follow-up task.
- Claudeworth design §6.5 has older **possible later additions**: model-written architect's
  remarks on drafts, floor-plan rendering, and stricter rules if wanted for drama. These are
  not commitments from this session; the current judge is intentionally permissive.

## Recovery and verification evidence

Core commits: `0d4bf1c` (plan check), `2763506` (schemes and nested decoding), `5eaedef`
(neighbour/door guidance and plan-id help). Recovery: `a45f285` (kept cross-floor annotations,
removed the uncommitted separate-reasoning experiment, added regressions and documentation).
The recovery suite passed 628 tests / 11,265 assertions, including local architect MCP,
multi-room construction, mock days and replay. No new paid run was made during recovery.

Paid evidence lives in the main checkout's `old-test-runs/`:

- `claudeworth-small-plan-check-schemes-9-rounds/`: the earlier full feature run, $0.2139;
  produced six plans and built the first room. Its judge false refusals motivated the later
  wording changes. See B22 for the observations and follow-up cases.
- `architect-judge-recovery/`: preserved evaluation runs and
  `uncommitted-before-recovery.patch`. Eval-6 was copied; its original was left untouched.
  These are historical records, not current schema examples. Never delete paid evidence.

Do not rely on the last claimed low/none comparison: both `plan-check-eval-low-1` and
`plan-check-eval-none-1` recorded effort `none`, and each had 60 validation errors involving
the experimental reasoning field's 400-character limit. The original session withdrew its
low-1 result and reported eval-3 as a true low run (22/23 cases), but that was before the
cross-floor annotations; that reported score was not independently re-evaluated in recovery.
The final recovered prompt has offline coverage, not a fresh paid accuracy measurement.

The architect worktree's gitignored `config/run.edn` was changed from effort `none` to `low`.
That local setting is not carried by a Git merge: check the target checkout's effective options
before any real run. The code's default is already `low`. Do not rewrite a user's local config
merely to merge the feature.
