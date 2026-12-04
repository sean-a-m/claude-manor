# Hidden Knowledge Judging via Jev: Learning from Talk, Text, Work, and Witnessing

**Status:** Phases 0 to 3 built and mock-tested, and a first real run reviewed (Phase 5, section 5): learning from talk seen twice, sights judged twice and both missed, which the run's reworded `noticed.md` fixes on the written cases (`dev/knowledge_eval.clj`, **45/45 checks** across 28 cases at $0.0012 on `typesafe/jev-1.14-20261014`) but not yet in a run; learning from reading and uncovering at work not yet seen with a real model. See "Phase 1 as built", "Phase 2 as built" and "Phase 3 as built" after their specs for where they differ; section 3.6 overrides the phase lists. Extends `docs/archived/hidden-knowledge-design.md` (B32), following the Jev architecture established in `docs/archived/relations-jev-design.md` (B33) and `manor.judging.find-person` (B34).

---

## 1. Problem & Goals

`docs/archived/hidden-knowledge-design.md` built hidden locations and hidden items (`manor.knowledge`), world projection (`world-for`), automatic learning from hard state (`emit!` -> `due-learned`: being in a hidden place or directly holding a hidden item), and `find` rolling for hidden items.

What is still missing — highlighted directly in the second real run (`docs/archived/hidden-knowledge-design.md`, section 14):
- **Learning from talk (`converse`, `say`, `whisper`, `call`, and speech inside `ask-along`/`stop-them`/`let-pass`):** Sun explicitly told Qiuyue about *"a closed room behind your wardrobe"*, and her thoughts reflected it, yet her `:known` table never updated so she still could not see or enter `closed-room`.
- **Learning from written text (`read`):** reading a letter/note describing a hidden room or stash does not update `:known`.
- **Discovering hidden things during `spend-time` / `work-on` / `act-on`:** `item-work/scene` currently passes local hidden items to `scene-judge` unmarked (a latent leak risk) and omits adjacent hidden places completely. We also want to avoid overloading `scene-judge` (an already large ~28k-char LLM prompt with thinking tokens and a 15% retry rate) with hidden-knowledge duties.
- **Witnessing (`walk` into/out of a hidden place, or a knower exposing a hidden item during `spend-time`/`act-on`/bare item moves):** watching someone vanish through a wardrobe into a hidden room in plain sight currently reads oddly (*"goes to somewhere you don't know of"*) without ever revealing the entrance.

### Design goals
1. **Low cost & latency via Jev (`~typesafe/jev-latest`),** with aggressive $0 Clojure pruning so 85–95% of interactions make zero model calls.
2. **Minimal prompt surface:** only **3 decision prompt templates** (`disclosed.md`, `uncovered.md`, `noticed.md`, plus a 1-line `heard-only.md` fragment) cover every trigger in the engine.
3. **Minimal engine surface (no sprinkling special cases into actions):** only **3 engine choke points** (`engine/talk.clj`, `engine/resolve.clj`, `engine/work.clj`), **0 edits to individual action definitions** (`builtins.clj`, `ruleset/actions.clj`, `custody.clj`, `item_actions.clj`, `read.clj`).
4. **Progressive, layered pipeline:** ship Architecture A (direct batched Jev with rich candidate cards) first, with explicit plug-in slots for Layer 2 (coarse Jev gate when a large scenario produces many candidates) and Layer 4 (3-zone small-LLM tiebreaker on borderline scores) without changing any engine caller.
5. **Extensible to future hidden subject kinds (`:between`, `:aspect`, etc.):** candidate card formatting and spatial locality are multimethods in `manor.knowledge`, beside `conceal` and `witnesses`.

---

## 2. Phase 0 Calibration Results (`2026-12-03`)

Harness: `dev/knowledge_eval.clj` + `dev/knowledge_cases.edn` (24 cases, 40 checks).
Templates: `resources/prompts/decisions/knowledge/{disclosed,heard-only,uncovered,noticed}.md`.

Command:
```bash
clojure -M:dev -e "(require 'knowledge-eval) (do (knowledge-eval/evaluate {}) nil)"
```

**Results on `typesafe/jev-1.14-20261014`:**
- **40 / 40 checks matched** (`disclosed`: 22/22, `uncovered`: 11/11, `noticed`: 7/7).
- **24 calls**, avg **1,033 prompt tokens**, total cost **$0.001041** (~$0.000043/call).

### Key empirical findings
1. **3-level `:score` (`0 / 1 / 2`) for `disclosed` and `noticed` gives razor-sharp separation:**
   - All **true disclosures** (including informal aliases like *"the butler's secret pantry"* -> `Butler's wine pantry`, the real-run wardrobe speech, casual references with no *"secret"* word, standalone whispers, written letters, and a 5-candidate batch) scored **`1.93–2.00`** (`P(level=2) = 0.93–1.00`).
   - All **vague hints, coded speech, and location-less mentions** (*"hiding something in her quarters"*, *"the usual spot downstairs"*, *"a letter from the guard officer"* without saying where it is) landed squarely on **level `1`** (`0.96–1.00`, with **`P(level=2) <= 0.03`**). Giving Jev an explicit middle bucket prevented false-positive leaks into level `2`.
   - All **unrelated talk, distractors, and unheard lines** (`:heard_by` after leaving a conversation) scored **`0.00–0.07`** (`P(level=0) = 0.97–1.00`).
   - **5-candidate batch (`multi-candidate-five-batch`):** 2,414 prompt tokens ($0.000101), zero cross-candidate bleed (`0.03, 0.01, 2.00, 0.01, 1.98`).
2. **`noticed` cleanly separated attentive watchers from distracted bystanders:**
   - Watching someone enter/exit a hidden room (`1.55`, `1.53`), openly putting down a hidden dagger (`1.85`), drawing a hidden dagger in `act-on` (`1.98`, `1.97`) vs discreet back-turned pill use (`0.07`) and bystander kneeling with back turned tending hearth (`0.32`).
3. **`uncovered` (5-level `:score`, matching `find`/`find-person` odds) needed tight level-0 wording — caught and fixed in Phase 0:**
   - Draft v1 put routine sweeping in `unlikely` (`0.68–0.86`), which would have given a 25% RNG discovery chance on every daily chore.
   - Revising level 0 (`Impossible`) to explicitly include routine/unrelated room activities and level 1 (`Unlikely`) to require handling the specific concealing spot/container moved routine sweeping and unrelated hidden items cleanly to **`impossible` (`0.04–0.24`, 0% roll)**, casual dusting of the exact sewing box to **`unlikely` (`1.81`)**, broad room search to **`likely` (`2.77–2.83`)**, and targeted searching of the wardrobe/sewing box/body to **`likely`/`certain` (`3.24–3.68`)**.
4. **Pure Jev (Architecture A) is strong enough to ship Phases 1–3 with zero LLM fallback.** Keep the 4-stage pipeline slots for large scenarios (Layer 2 coarse gate) or borderline scores (Layer 4 tiebreaker) if real runs ever show middle-band ambiguity.

---

## 3. Architecture & Contracts

### 3.1 Namespace Tiers (must pass `manor.tiers-test`)

| Namespace | Tier | Responsibility |
|---|---|---|
| `manor.knowledge` | `:base` | Declare two new multimethods: `describe-subject` and `local-to?`, plus `:knowledge/checked` / `:knowledge/failed` event helpers (if needed). |
| `manor.core.space` | `:core` | Implement `describe-subject` and `local-to?` for `:location`. |
| `manor.core.items` | `:core` | Implement `describe-subject` and `local-to?` for `:item`; add `:knowledge-mentions` text-cache support (Phase 2). |
| `manor.core.items.work` | `:core` | Filter unknown hidden items out of `scene` for the worker (Phase 3) so `scene-judge` never leaks them. |
| `manor.judging.knowledge` | `:judging` | **Pure** pruners, candidate-card builders, request builders (`disclosed-request`, `uncovered-request`, `noticed-request`), answer appliers, deterministic roll logic, mock answers, and the 4-stage pipeline abstraction. Requires only `:base` and `:core` (never `:engine` or `:ruleset`). |
| `manor.engine.judges` | `:assembly` | Imperative orchestrators calling `models/decide!` as `"decision/knowledge"` and emitting `:knowledge/learned` (plus operator-only roll/failure audit events) under `(locking (:world run) ...)`. |
| `manor.engine.talk` | `:assembly` | **Choke Point 1:** call `judges/check-conversation-knowledge!` in `judge!` beside `update-conversation-relations!`. |
| `manor.engine.resolve` | `:assembly` | **Choke Point 2:** call `judges/check-events-knowledge!` outside the world lock after `apply-action!` and `run-query!`. Also **Choke Point 3a** (`resolve-judged!`) for `act-on`/`take-hold`/judged `put-down`. |
| `manor.engine.work` | `:assembly` | **Choke Point 3b:** pre-`scene-judge` `uncovered` check + post-`scene-judge` `noticed` check in `job-result` / `finish-job!`. |
| `manor.engine` | `:assembly` | Register `:knowledge` -> `knowledge-judge/mock-answers` in `mock-decide-policy` (`engine.clj:203-215`). |

### 3.2 New Multimethods in `manor.knowledge`

```clojure
(defmulti describe-subject
  "Compact map describing hidden `subject` for decision models (no raw ids):
  {:kind :name :desc ...} with spatial/ownership cues that let a model
  resolve informal aliases (e.g. :connected_to for places; :where, :owner
  for items; :known_by when callers include knowers). Nil if the subject no
  longer exists. Dispatches on (first subject)."
  (fn [_world subject] (first subject)))

(defmulti local-to?
  "Is hidden `subject` spatially local to `place-id` (could an activity or
  bystander at `place-id` uncover or witness it)? Dispatches on (first subject)."
  (fn [_world place-id subject] (first subject)))
```

Implementations:
- **`:location`** (`manor.core.space`):
  - `describe-subject`: `{:kind "hidden place" :name (:name loc) :desc (:desc loc) :connected_to [adjacent place names]}` (omitting nil/empty fields; callers optionally attach `:known_by` names of active knowers with positions, e.g. `"Mr Merrick (Butler)"`, which helps resolve *"the butler's secret pantry"*).
  - `local-to?`: true iff `loc-id` is directly connected by a route to `place-id` (or `(= loc-id place-id)`).
- **`:item`** (`manor.core.items`):
  - `describe-subject`: `{:kind "hidden item" :name (:name it) :desc (:desc it) :where <human location phrase> :owner <name> :aspects <aspects>}` where `:where` says e.g. `"in the sewing box in Noble Lady Tunggiya's bedchamber"`, `"carried by Father Gale"`, or `"Library"`.
  - `local-to?`: true iff `it`'s outermost host is at `place-id` (lying at `place-id`, inside a container at `place-id`, or carried by a living/dead person currently at `place-id`).

### 3.3 The 4-Stage Pipeline in `manor.judging.knowledge`

Every check flows through the same 4 conceptual stages so later optimizations never change callers:

1. **Stage 1 — Pure Pruning ($0, always on):**
   - If `(empty? (:hidden world))` -> `nil` (zero work).
   - **Speech (`disclosed`):** keep only hidden subjects `s` where:
     - at least one **speaker** who spoke a non-muffled line knows `s` (`knowledge/knows?`), AND
     - at least one **active, living, hearing listener** of a line spoken by a knower of `s` does **not** know `s`.
     - If no `(subject, listener)` pair survives -> `nil` (zero calls).
   - **Written text (`disclosed` for `:item/read`):** keep only hidden subjects unknown to the reader (and consult per-item text cache first — see Phase 2).
   - **Activity discovery (`uncovered`):** keep only hidden subjects `s` where `(local-to? world place s)` and `(not (knowledge/knows? world worker s))`. Also skip if the worker is unconscious/dead.
   - **Bystander witnessing (`noticed`):**
     - Eligible bystanders: living, conscious, **sighted** (`physical/can? world b :sight`), **awake** (not asleep or hibernating), at `place`, excluding the actor, who do **not** know `s`.
     - For `:agent/moved`: single subject `[:location hid]` (whichever of `:from`/`:to` is hidden); bystanders are at the non-hidden endpoint (if both are hidden, check each endpoint's non-knowers).
     - For `spend-time`/`act-on`: only local hidden subjects known to the worker and unknown to at least one eligible bystander at `:place`, **and** where either the job named the item, the worker held/used it, or the `:summary` is non-blank.
     - For bare item moves (`:item/put-down`, `:item/given`, `:item/taken`): single subject `[:item id]` (only if hidden); eligible bystanders at `:place` who don't know it (excluding recipient of `:item/given`, who already learns from state).
2. **Stage 2 — Pre-Filter Gate (Plug-in slot; Phase 1–3: pass-through):**
   - Hook point `(pre-gate-request candidates)` — returns `nil` when `(<= (count candidates) pre-gate-threshold)` (default threshold e.g. `8`, or `:pre-gate? false` initially).
   - In Phase 4 (for large intrigue worlds with 15+ hidden things known by one spymaster): when `|candidates| > 8`, send a tiny Jev call over *only* `:interaction` (no candidate cards) asking 1 `:noul` per distinct candidate kind present (`:mentions_place`, `:mentions_item`, etc.: *"Do the speakers refer to any specific room, place, or hiding spot?"* — intentionally NOT requiring the word *"secret"*!). Filter `candidates` to triggered kinds before Stage 3.
3. **Stage 3 — Core Batched Jev Call (Architecture A):**
   - One `models/decide!` call (`"decision/knowledge"`), passing compact `:state` and batched `:questions`.
   - **Grouping optimization for `disclosed`:** when all non-knower listeners heard the exact same lines (no `:heard_by` differences, e.g. `say`, `whisper`, or normal 2-person `converse`), ask **1 question per candidate subject** (naming the listener(s)), NOT `subjects × listeners`! Only fan out per `(subject, listener)` when partial hearing (`:heard_by`) splits who heard what.
4. **Stage 4 — Verdict Policy (Plug-in slot; Phase 1–3: pure threshold / seeded roll):**
   - **`disclosed` & `noticed` (3-level `:score`, `0..2`):**
     - Accept when `(>= score 1.4)` (calibrated in Phase 0: true hits `1.53–2.00`, level-1 hints `0.95–1.00`, clean misses `0.00–0.32`).
     - *Phase 4 optional upgrade (3-zone band):* if `(<= 1.10 score 1.55)` and `:knowledge-tiebreak?` is enabled, send ONLY the borderline candidate(s) to a tiny no-thinking LLM call (e.g. `deepseek/deepseek-v4.1-flash`, `:reasoning {:effort "none"}`) to confirm yes/no.
   - **`uncovered` (5-level `:score`, `0..4`):**
     - Map most probable level (using `:probabilities`, identical to `manor.judging.find-person/level`) to `["impossible" "unlikely" "even" "likely" "certain"]` and odds `{"impossible" 0 "unlikely" 25 "even" 50 "likely" 75 "certain" 100}`.
     - Perform a deterministic seeded roll `(rng/roll world [:knowledge-uncovered seq idx] 100)` — **never roll if level is `"impossible"` (0%)**.
     - Record a operator-only `:knowledge/uncovered-rolled` audit event (mirroring `:item/search-rolled` in `judging/find.clj`) with `{:worker :place :subject :likelihood :roll :roll-key :outcome}` so replay and debugging are 100% transparent!

### 3.4 Events & Failure Safety

- **Learning events:** standard `(knowledge/learned world agent-id subject)` (`:knowledge/learned`, `:visible-to :operator`). No new reducer needed for learning itself.
- **Discovery roll audit event (Phase 3):** `:knowledge/uncovered-rolled` (`:visible-to :operator`, no reducer, `narrate/describe` method for the operator/transcript).
- **Failure event:** `:knowledge/failed` (`:visible-to :system`, `{:source ... :reason ...}`), matching `:relations/failed` in `engine/judges.clj:153-155`. A failed decision call never crashes a turn or pauses a run; it logs the failure and leaves `:known` unchanged.
- **Cost cap & mock runs:**
  - Skip whenever `(run/cost-reached? run)`.
  - Skip in `talk.clj` when conversation `ending` is `:cost-limit` or `:error`.
  - In `engine.clj/mock-decide-policy`, `:knowledge` returns neutral score `0` for every question (`knowledge-judge/mock-answers`) unless overridden by the scenario's `:mock-decide`, so all existing mock tests stay 100% deterministic and unchanged.

### 3.5 Important Design Decisions Settled

- **Actionable disclosure vs mere rumor:** `disclosed.md` requires knowing *where or how to locate/recognize* the hidden thing, not merely hearing that "something is hidden" or "a letter exists" without its hiding place. That prevents granting X-ray vision into closed containers from casual mentions (the listener still has the mention in their transcript and can go use `find` or `spend-time`).
- **Conversation batching vs standalone speech:** inside `converse`, individual `:reply` calls emit `:agent/said` with `(:conversation (:data event))` set. Choke Point 2 (`check-events-knowledge!`) **skips** `:agent/said` events that carry `:conversation`, because Choke Point 1 (`talk.clj:judge!`) evaluates the entire conversation once at the end (catching multi-turn pronoun references across turns in a single Jev call).
- **Locking discipline:** never call `models/decide!` inside `(locking (:world run) ...)`. Snapshot `@(:world run)` before calling Jev, then re-lock `(locking (:world run) ...)` to re-check `(knowledge/hidden? world s)` and `(not (knowledge/knows? world a s))` before emitting `:knowledge/learned`.
- **No global `:knowledge/revealed` event in Phases 1–3:** all outcomes emit personal `:knowledge/learned` for the listeners/witnesses/worker. Global un-hiding ("Hidden is sticky") remains a clean, orthogonal follow-up if needed later.
- **Prompt caching:** decision calls are completely separate from agent prompts and never touch agent system prompts. In Phase 3, `scene-judge`'s system prompt is unchanged; only `item-work/scene` drops unknown hidden items and adds a 1-line discovery note to the user message on the rare jobs where discovery actually happens.

---

## 3.6 Review amendments (these override anything below that disagrees)

Made on review before the build. Where a phase's file list says otherwise, this section wins.

1. **No plug-in slots.** Stages 2 and 4 are not built, and no hook, option or threshold for them
   is left in the code (`pre-gate-request`, `:pre-gate?`, `:knowledge-tiebreak?`). The pipeline is
   prune, one batched decision call, then a threshold or a seeded roll. Phase 4 stays a note in
   this document, to be designed if a real run shows the need.
2. **No text cache for `read`.** No `:knowledge-cache`, no `:knowledge/text-indexed`. A read by
   someone who knows every hidden thing, or in a world with none, makes no call; any other read
   makes one call of about $0.00004. A cache would add an event, a reducer and an invalidation
   rule to save that.
3. **Who heard or saw is read from the recorded event.** `emit!` already applies the perception
   filter, so a line's listeners and an event's onlookers are the people its stamped
   `:visible-to` names (`world/visible-to?`), less those who are asleep or hibernating where
   that isn't already excluded. Don't re-derive hearing or sight from faculties beside it unless
   the recorded visibility is shown not to cover a case; say so where the extra check lives.
4. **Witnessing is one general rule, not a list of event types.** An event that an onlooker can
   see and that involves a hidden subject they don't know of is a candidate for `noticed`: a
   move into or out of a hidden place, a hidden thing put down, handed over or taken up, and
   whatever comes later. Find or add one function that gives the hidden subjects an event
   involves (beside how `manor.narrate` already names things an onlooker doesn't know), and
   drive the check from that. Item moves are in Phase 2, not optional.
5. **One score-template parser.** `manor.judging.find-person/parse-score-template` and the copy
   in `dev/knowledge_eval.clj` become one shared function below the judging tier (in
   `manor.prompts` or `manor.adjudication`), used by find-person, the knowledge judge and the
   harness.
6. **Uncovering inside a job stays off the live world until the round thread applies it.**
   `job-result` runs in a future on the pre-batch snapshot. It asks `uncovered`, rolls, and
   returns the roll and `:knowledge/learned` events in its result; `finish-job!` emits them
   before the job's ending. The scene the scene judge reads is built from the snapshot with
   those subjects known to the worker (a local value, never the run's world).
7. **`item-work/judged-things` is filtered as `scene` is.** The scene judge must not be able to
   name or change a hidden thing the worker doesn't know of, whichever list it reads it from.
8. **Text the scene judge or an agent reads is a template.** The "uncovered during the activity"
   line goes under `resources/prompts/`, and tests compare with the rendered template, never an
   English phrase. Tests stand on `test/fixtures/hidden.edn` (extend the fixture if a case needs
   more), never on a shipped world.
9. **The agents' rules say how one comes to know a hidden thing.** `rules/sections/things-hidden.md`
   and its `plain/` counterpart are checked against the new behaviour in the phase that changes
   it (told of it, read of it, saw it used, came on it while working), and `docs/prompts.md` and
   `docs/scenario-authoring.md` kept current in the same commit.
10. **Audit events are operator-only** (`:visible-to :operator`; written as `:gm` and renamed
    when the `remove-gm` branch merged).
11. **Margins to watch in the real run.** `noticed` true cases scored 1.53 to 1.55 against a
    threshold of 1.4; that is the thinnest margin in the calibration and the first thing to
    read in Phase 5.

---

## 4. Phased Work Breakdown (for Handoff Agents)

Each phase is self-contained, builds cleanly on the previous one, and must pass `clojure -M:lint`, `clojure -M:test -n manor.tiers-test`, and full `clojure -M:test` before committing.

### Phase 0 — Calibration & Spec *(DONE in this commit)*
- **Files:**
  - `resources/prompts/decisions/knowledge/{disclosed,heard-only,uncovered,noticed}.md`
  - `dev/knowledge_cases.edn`, `dev/knowledge_eval.clj`
  - `docs/archived/knowledge-jev-design.md`, `docs/prompts.md`, `AGENTS.md`, `docs/roadmap.md`
- **Verified:** 40/40 checks on `typesafe/jev-1.14-20261014`, $0.001041 total.

---

### Phase 1 — Core Module, Subject Multimethods, and Speech (`disclosed.md`)

**Goal:** Characters learn hidden places and hidden items when told of them in `converse`, `say`, `whisper`, `call`, or speech inside `ask-along`/`stop-them`/`let-pass`.

**Files to touch:**
1. **`src/manor/knowledge.clj`** (`:base`):
   - Add `defmulti describe-subject` and `defmulti local-to?`.
2. **`src/manor/core/space.clj`** (`:core`):
   - Add `defmethod knowledge/describe-subject :location` and `defmethod knowledge/local-to? :location`.
3. **`src/manor/core/items.clj`** (`:core`):
   - Add `defmethod knowledge/describe-subject :item` and `defmethod knowledge/local-to? :item`.
4. **New `src/manor/judging/knowledge.clj`** (`:judging`):
   - Pure helpers:
     - `subject-card` (wraps `knowledge/describe-subject` + optional `:known_by` names with position titles).
     - `conversation-interaction` (reusing `judging.relations/conversation-lines` or sharing the line-extraction helper cleanly; extracts speakers, lines with `:heard_by`, place name, and non-knower listeners per candidate subject).
     - `speech-event-interaction` (normalizes a standalone `:agent/said` without `:conversation`, `:agent/whispered`, or `:agent/called` into the exact same `{:place :lines :speakers :listeners-by-line}` shape).
     - `disclosed-request` (prunes to knower-speaker -> non-knower-listener asymmetry; groups identical-hearing listeners into 1 question per subject, fans out per `(subject, listener)` when partial hearing splits lines; builds `{:state :questions :meta}`).
     - `apply-disclosed-answers` (threshold `>= 1.4` -> `:knowledge/learned` events, skipping any agent who already knows the subject on the live world).
     - `mock-answers` (returns `{:type :score :score 0 :confidence 1.0}` for every question).
     - `disclosed-threshold` (`1.4`) and clean pipeline entry points so Phases 2–4 slot in cleanly.
5. **`src/manor/engine/judges.clj`** (`:assembly`):
   - Add `check-conversation-knowledge!`, `check-events-knowledge!` (initially handling standalone `:agent/said`, `:agent/whispered`, `:agent/called`), calling `models/decide!` as `"decision/knowledge"` with `{:kind :knowledge :mode :disclosed ...}`, emitting `:knowledge/learned` under `(locking (:world run) ...)` and `:knowledge/failed` on error.
6. **`src/manor/engine/talk.clj`** (`:assembly`):
   - In `judge!`, call `(judges/check-conversation-knowledge! run @(:world run) conv (during run (:id conv)))` (note: do NOT gate on `(get-in run [:scenario :relations])`! Gate only on `(seq (:hidden @(:world run)))`, `(not (#{:cost-limit :error} ending))`, and `(not (run/cost-reached? run))`!).
7. **`src/manor/engine/resolve.clj`** (`:assembly`):
   - In `apply-action!` (after the `locking` block exits, outside the lock), call `(judges/check-events-knowledge! run emitted-events)` whenever `(seq (:hidden @(:world run)))`.
   - In `run-query!` (after `:on-result` and `:react` events are emitted, outside the lock), call `(judges/check-events-knowledge! run new-events)` whenever `(seq (:hidden @(:world run)))` — this also catches speech emitted during traversal reactions (`stop-them`/`let-pass`) and prepares Choke Point 2 for Phase 2 (`read` and query `walk`).
8. **`src/manor/engine.clj`** (`:assembly`):
   - Add `:knowledge (knowledge-judge/mock-answers request)` to `mock-decide-policy`.
9. **Update `dev/knowledge_eval.clj`**:
   - Point `:disclosed` cases at the production `manor.judging.knowledge/disclosed-request` (mirroring how `dev/relations_eval.clj` calls production `manor.judging.relations/request`).
10. **New `test/manor/knowledge_jev_test.clj`**:
    - Unit tests for `describe-subject` and `local-to?` (`:location`, `:item`).
    - Asymmetry pruning tests: empty `:hidden`, two non-knowers, two knowers sharing the secret -> all return `nil` (zero calls).
    - Partial-hearing (`:heard_by`) test: listener who left early does not learn while listener who stayed does.
    - Full engine mock-run tests on `test/fixtures/hidden.edn` (using `:mock-decide`):
      - `converse` between knower and non-knower emits `:knowledge/learned`, and non-knower's next prompt/walk now sees the hidden place!
      - Standalone `whisper`, `say`, and `call` emit `:knowledge/learned` when mock returns `score 2.0`, and do NOT when mock returns `score 0.9` (vague hint).
      - Conversation `:reply` lines do NOT trigger double calls via `resolve.clj` (only 1 batched call at conversation end).
      - Replay reproduces `:known` identically.
      - Existing `hidden_*_test.clj` and full suite remain green (default mock returns `0`).

#### Phase 1 as built

Mock-tested only (`test/manor/knowledge_jev_test.clj`, on `test/fixtures/hidden.edn`); no real
model has made a `decision/knowledge` call in a run yet.

- **Where.** `manor.knowledge`: `describe-subject`, `local-to?` (methods in `core/space`,
  `core/items`). `manor.prompts/score-template`: the one score-template parser (find-person,
  relations, the knowledge judge, the harness). `manor.core.conversation`: `lines`, `heard-by`,
  `line-entry`, moved down from `judging/relations` so both judges read lines the same way.
  `manor.judging.knowledge`: `words?`, `speech`, `disclosed-question`, `disclosed-request`,
  `apply-disclosed-answers`, `mock-answers`, `failed`. `engine/judges`: `check-disclosed!`,
  `check-conversation-knowledge!`, `check-events-knowledge!`.
- **Which events are words.** One rule, not a list: an event perceived by hearing
  (`w/perceived-by`) that carries its words as `:text` and isn't muffled. Today that is
  `:agent/said` (say, a conversation's line, the words with `ask-along`, `come-along`,
  `stay-behind`, `let-pass`, `stop-them`), `:agent/whispered` and `:agent/called`. An
  invitation in person (`:visits/invited`) is heard but carries no `:text`, so it isn't words.
- **A fourth call site.** The design names three choke points; speech also comes from an
  `:ask` action's own effect (the words said with `ask-along`), which `engine/ask/run-ask!`
  applies itself, outside `resolve`. It is checked there, before anyone answers. Answers to an
  asking, and reactions to a walk stopped, are applied through `resolve!`, so `apply-action!`
  checks them; `run-query!` therefore checks only its `:on-result`'s events, not everything
  after `before`, or a reaction's words would be judged twice.
- **A conversation's lines.** Verified: a line's `:agent/said` (and a gagged speaker's
  `:person/muffled`) carry `:conversation`; `speech` leaves those to the end-of-conversation
  check. Words said with an action taken on a line (`ask-along` on a line) don't carry it and
  are checked when that action is applied. `talk/judge!` no longer gates on the scenario's
  `:relations`: the relations update keeps that gate, the knowledge check runs regardless.
- **Answers are applied at the revision asked about.** `disclosed-request`'s `:asked` records
  each subject's revision; a subject hidden again during the call is not learned (the draft
  checked only that it was still hidden).
- **Who heard.** Recorded `:visible-to`, less people asleep or hibernating and anyone
  not active (3.6 item 3; the extra check is `listening?` in `judging/knowledge`).
- **`:knowledge/failed` is `:system`**, as `:relations/failed` is and section 3.4 says; it is an
  operator's record, not an audit event the GM reads.
- **The rules.** `rules/sections/things-hidden.md` (and its `plain/` copy), shown only to
  knowers, now says how others come to know of a hidden thing, so telling it plainly gives it
  away (3.6 item 9).
- **The harness.** `dev/knowledge_eval.clj`'s `:disclosed` questions come from
  `disclosed-question`; its states stay hand-written (the cases are written as decision
  states, not as worlds), so the request builder's pruning and grouping are tested by the
  unit tests, not by the harness. Not re-run after the change.

---

### Phase 2 — Written Text (`read`) and Movement Witnessing (`walk` / `travel`)

**Goal:** Reading written text mentioning a hidden thing teaches it (cached per text revision), and awake sighted bystanders watching someone enter/exit a hidden room can notice the entrance.

**Files to touch:**
1. **`src/manor/core/items.clj`** (`:core`):
   - Add optional `:knowledge-cache` (engine/operator-only, stripped from all views, like `:summary-cache`) on items, updated by a operator-only event `:knowledge/text-indexed {:item id :text-hash h :subjects [...]}` (or `:hidden-rev` map `{subject rev}` so re-hiding or adding new hidden things invalidates stale cache entries cleanly).
   - **Cache invalidation rule:** key the cache by `[text-hash (set (keys (:hidden world)))]` (or simply store `:text-hash` + `:checked-subjects` set, so if a *new* hidden subject is added later only unchecked subjects are asked, and if `write` appends to `:text`, `text-hash` changes!).
2. **`src/manor/judging/knowledge.clj`** (`:judging`):
   - `read-interaction` / `read-request`: builds a `disclosed-request` from an item's `:text` + `:summary-cache` against hidden subjects unknown to the reader (using the exact same `decisions/knowledge/disclosed.md` prompt!).
   - `move-noticed-request`: given an `:agent/moved` event where `:from` or `:to` is a hidden location, finds eligible bystanders (living, conscious, awake, sighted, non-knower, not in mover's party) at the non-hidden endpoint, builds a `noticed.md` Jev request.
   - `apply-noticed-answers`: threshold `>= 1.4` -> `:knowledge/learned` events.
   - *(Optional, toggleable or included here — confirm with user if unsure)*: `item-move-noticed-request` for `:item/put-down` / `:item/given` / `:item/taken` on a hidden item with non-knower bystanders present, reusing `noticed.md`.
3. **`src/manor/engine/judges.clj`** (`:assembly`):
   - Extend `check-events-knowledge!` to handle `:item/read` (checking cache first, emitting `:knowledge/text-indexed` + `:knowledge/learned`) and `:agent/moved` (calling `move-noticed-request`).
4. **Update `dev/knowledge_eval.clj`** to use production `read-request` and `move-noticed-request`.
5. **Tests in `test/manor/knowledge_jev_test.clj`**:
   - Reading an authored or `write`-created letter disclosing `priest-hole` emits `:knowledge/learned` and caches the result; a second reader reuses the cache with **0 Jev calls**; appending with `write` invalidates the cache.
   - Walking into or out of `priest-hole` with an awake sighted bystander in `library` triggers `noticed` and emits `:knowledge/learned` when mock scores `>= 1.4`; sleeping, blind, or absent bystanders trigger **0 calls**.
   - Replay equality for `:knowledge/text-indexed` and `:knowledge/learned`.


#### Phase 2 as built

Mock-tested only (`test/manor/knowledge_jev_test.clj`, on `test/fixtures/hidden.edn`); no real
model has made a `noticed` call in a run yet. Built in three steps: 2a (reading), 2b (the
pure request about a sight), 2c (wiring it into the engine).

- **2a, reading.** No per-text cache (`:knowledge-cache`, `:knowledge/text-indexed`): a
  `read` (`:item/read`) is judged by `read-request` on exactly what the reader was shown (the
  kept summary, then the text, each a line spoken by the writing,
  `decisions/knowledge/written-on.md`) with the `disclosed` question and threshold, about every
  hidden subject the reader doesn't know. A reader judge's read is checked the same way.
- **2b, which events are sights.** One rule, not a list of event types (no
  `move-noticed-request`, no `item-move-noticed-request`): `witnessed` keeps the events seen
  by a set of people, that aren't words, and that name a hidden subject
  (`knowledge/subjects-involved`; a thing inside a hidden container doesn't count). Moves, item
  moves and work done to a hidden thing are therefore all covered. Since the architecture
  simplification's Phase 4 each event type declares its subjects (`knowledge/subjects`, beside its
  reducer) instead of the event's data being walked for ids, and the bystanders are
  `manor.core.audience/onlookers`.
- **2b, bystanders.** The event's audience less its actor, those asleep, hibernating or out of
  play (`attending?`, shared with talk), and the blind (`physical/can? :sight`, checked
  explicitly: the emit! filter keeps whoever an event is done to, and the request may be built
  on events that never passed through it), and those who know the subject. Built on the world
  after the event, so the mover's party and a thing's receiver, who learned from state, drop
  out with no special case. One request per place the bystanders stand in (a walk is seen at
  both ends), in the calibrated shape (`:place :event :bystanders :hidden_things`), one
  question per (subject, bystander). An idle bystander's `:doing` is
  `decisions/knowledge/idle.md`.
- **2c, where it is checked.** `judges/check-events-knowledge!` asks `noticed` for the
  `witnessed` events it is given, each request through the shared `check-knowledge!` (outside
  the lock, applied on the live world at the revision asked about, `:knowledge/failed` on a
  failure, nothing at the cost limit; the call's ctx `:mode` is `:noticed` or `:disclosed`).
  Its four call sites stay (an action, a judged action, a query's result, an asking). Two
  more: `round/run-round!` checks everything the round emitted from `:round/started` up to
  the place reviews (journeys arriving, routines, the tidy judge, jobs ending, the steward,
  approved bridges, systems), once, before the calendar review and the turns, whose actions are
  checked one by one; and `engine/operator!` checks what a command emitted after its lock is
  released (`place!`, `spawn!`, `afflict!`, `command!`). A source that isn't an agent is
  named `:round` or `"operator"`.
- **Not yet seen with a real model.** The calibration's `noticed` cases had invented `:doing`
  phrases for idle bystanders; the production ones say `idle.md`.

**Known, out of scope (not fixed):**
- ~~Four narrations print a name stored in the event's data~~ (`:item/added`, `:item/found`,
  `:item/work-done` and a walk stopped at something between). Fixed (roadmap C18): they name
  things by id through the reader's names.
- An onlooker who learns a place by watching still has the earlier line naming it as
  somewhere they don't know of in their window; later prompts name it.
- An operator's `place!` is seen only where the person lands (`:visible-to` is the people
  there), so placing someone into a hidden place in front of others in the place next to it
  teaches nobody; a walk does.

---

### Phase 3 — Activity Discovery & Bystander Exposure (`spend-time`, `work-on`, `act-on`, `take-hold`)

**Goal:** Searching or working near a local hidden room/item can uncover it via Jev *before* `scene-judge` runs; `scene-judge` stops seeing unknown hidden items (zero thinking-token bloat, zero accidental leaks); and a knower openly using a hidden item in front of bystanders can expose it *after* `scene-judge` finishes.

**Files to touch:**
1. **`src/manor/judging/knowledge.clj`** (`:judging`):
   - `uncovered-request`: given `world` and `job` (`:actor`, `:place`, `:doing`, `minutes`), finds all hidden subjects where `(local-to? world place s)` and `(not (knowledge/knows? world actor s))`. Builds a single batched `uncovered.md` request (5-level `:score`).
   - `apply-uncovered-answers`: maps each candidate's most probable level (`:probabilities`, same helper as `find-person/level`) to `["impossible" "unlikely" "even" "likely" "certain"]` and odds `{0, 25, 50, 75, 100}`. For non-`"impossible"` levels, performs deterministic `(rng/roll world [:knowledge-uncovered seq idx] 100)`, returning `{:events [... :knowledge/uncovered-rolled ... :knowledge/learned ...] :discovered [subject ...]}`.
   - `work-noticed-request`: after `scene-judge` produces `:verdict`, if `(:summary verdict)` is non-blank and there are local hidden subjects known to the worker and unknown to eligible bystanders at `:place`, builds a `noticed.md` request on `{:place :event (:summary verdict) :bystanders [...] :hidden_things [...]}`.
   - `narrate/describe` method for `:knowledge/uncovered-rolled` (operator-only, mirroring `:item/search-rolled`).
2. **`src/manor/core/items/work.clj`** (`:core`):
   - In `scene` (lines 91–122): project `world` through `(knowledge/world-for world (:actor job))` when gathering `also-here`, `containers`, and `carried` (or filter out items where `(not (knowledge/knows? world (:actor job) [:item (:id it)]))`) so `scene-judge` never sees or leaks hidden items the worker doesn't know! *(Verify carefully: `focus` and `carried` of a worker already belong to things they know, because actions validate on the actor's projection and holding an item teaches it; filtering `also-here` and `containers` keeps hidden items in the room/boxes out of `scene-judge`'s view until uncovered!)*
3. **`src/manor/judging/scene.clj`** (`:judging`):
   - Support an optional `:discovered` vector (names/descriptions of hidden things just uncovered during this job) in `work` passed to `judge-request`, rendered as one optional line in the `# The activity` header: `"- Uncovered during the activity: ..."`. Zero changes to `scene-judge`'s system prompt or tool schema!
4. **`src/manor/engine/judges.clj`**, **`src/manor/engine/work.clj`**, and **`src/manor/engine/resolve.clj`** (`:assembly`):
   - Add `check-work-uncovered!` (runs before `ask-judge` in `work.clj:job-result` / `finish-job!` and `resolve.clj:resolve-judged!`; note concurrency in `work.clj:finish-jobs!`: emit any `:knowledge/uncovered-rolled` + `:knowledge/learned` cleanly on the round thread or defer records/events consistently with `job-result` -> `finish-job!`, and pass the updated world snapshot with newly learned subjects + `:discovered` to `ask-judge`!).
   - Add `check-work-noticed!` (runs right beside `update-work-relations!` after `ask-judge` emits `:item/work-done` / `:person/acted-on`).
5. **Optional companion improvement (`src/manor/judging/find.clj`):**
   - Consider whether `find` should also see adjacent hidden `:location`s (or leave location discovery to `spend-time` + `disclosed` + `noticed`). Keep this explicitly scoped or as a small Phase 3b follow-up so Phase 3 stays tight.
6. **Tests in `test/manor/knowledge_jev_test.clj`**:
   - Worker running `spend-time` in `library` with mock `uncovered` returning `"certain"` emits `:knowledge/uncovered-rolled` + `:knowledge/learned`, passes `- Uncovered during the activity:` to `scene-judge`, and makes `dagger`/`priest-hole` visible to the worker.
   - Worker running routine `spend-time` with mock returning `"impossible"` emits no `:knowledge/learned` and `item-work/scene` omits the hidden `dagger` from `scene-judge`'s JSON.
   - Knower running `act-on` with a hidden dagger in front of a non-knower bystander triggers `work-noticed-request` and emits `:knowledge/learned` when mock scores `>= 1.4`.
   - `test/manor/tiers_test.clj`, `test/manor/hidden_*_test.clj`, and full `clojure -M:test` pass.

#### Phase 3 as built

Mock-tested only (`test/manor/knowledge_scene_test.clj` and `test/manor/knowledge_jev_test.clj`,
on `test/fixtures/hidden.edn`); no real model has made an `uncovered` call in a run yet. Built
in three steps: 3a (the scene judge), 3b (the pure request and rolls), 3c (the engine).

- **3a, the scene judge sees what the worker knows.** `item-work/scene` and `judged-things` are
  built on `knowledge/world-for` the worker, and so are the request's `between`, custody lines,
  recent lines and what a judged person carries, and the `moved` check: a hidden thing the
  worker doesn't know of can't be seen, changed or moved by a verdict. Clock, briefs and
  orders stay on the real world. What the worker has just come on is named after `- Doing:`
  (`judges/scene-uncovered.md`).
- **3b, the request and the rolls** (`manor.judging.knowledge`). `uncovered-request` asks one
  `decisions/knowledge/uncovered.md` question (5 levels) for each hidden subject local to the
  job's `:place` (`knowledge/local-to?`) that the worker doesn't know; nil when nothing is
  hidden, there is no candidate, or the worker is dead, unconscious, asleep or out of play. An
  act's activity has no `:minutes`. `uncovered-rolls` takes each answer's most probable level
  (`prompts/most-probable-level`), never rolls "impossible", and rolls the rest against
  `prompts/likelihood-odds` at `[:uncovered job-id subject]` (not `[seq idx]`: jobs in one
  batch share a snapshot), one `:knowledge/uncovered-rolled` (operator only, no reducer) each.
  `uncovered-learned` makes the `:knowledge/learned` for each hit still hidden at the revision
  asked about and still unknown to the worker.
- **3c, the engine.** `models/decide-deferred!` is `decide!` with its usage event and llm-log
  entry returned as thunks (`decide!` now runs them at once). `judges/ask-uncovered` never
  emits: on the snapshot it asks, rolls and returns the records, the rolled events, any
  `:knowledge/failed`, the snapshot with what was learned applied by `w/apply-event` (so
  `:seq`, and the ids and luck rolls made from it, are unchanged) and the names of what was
  come on. A job ending (`work/job-result`, in its future, after the dropped and no-time
  short cuts) asks it before the judge and judges on that world with `:uncovered` in the work;
  `finish-job!` then runs its records and emits the rolled events, the learned events rebuilt
  on the live world (`uncovered-learned`) and any failure (`judges/emit-uncovered!`), before
  the judge's records and the job's end. An immediate act (`resolve/resolve-judged!`: `act-on`,
  `take-hold`, a judged `put-down`) does the same outside the lock and emits them inside it
  before the act's events are counted, so they are neither in the reply nor checked as a
  sight. The call is `decision/knowledge` with ctx `{:kind :knowledge :mode :uncovered}`;
  nothing is asked at the cost limit; a failed call records `:knowledge/failed` and the job
  ends as it would have. The default mock answers "impossible" to everything, so mock runs
  roll nothing.
- **A knower using a hidden thing in front of others** needs nothing new: the act's
  `:person/acted-on` names the thing under `:with`, so `judges/check-events-knowledge!` puts
  it to the `noticed` check like any other sight. No `work-noticed-request` on the judge's
  free-prose summary was built.

**Known, out of scope (not fixed):**
- `made-review` and `place-review` still read the real world, so a hidden thing can reach
  those judges' prompts.
- A job's free-prose summary (`:item/work-done`, `:person/acted-on`) may name a hidden thing,
  and onlookers read it as written.

---

### Phase 4 — Optional Scaling & Precision Layers (Implement Only When Needed)

Already accommodated by Stage 2 and Stage 4 of `manor.judging.knowledge`:
1. **Stage 2 — Coarse Jev Pre-Gate (for worlds with many hidden things):**
   - Trigger when `(> (count candidates) 8)`.
   - 1 cheap Jev call (~400 tokens, no candidate cards) with 1 `:noul` per distinct candidate kind present (`mentions_place`, `mentions_item`), filtering candidates to kinds with `p > 0.35` before Stage 3.
2. **Stage 4 — Three-Zone Small-LLM Tiebreaker (for ambiguous scores):**
   - If real runs reveal false positives/negatives in the middle band `(<= 1.10 score 1.55)` of `disclosed` or `noticed`, route ONLY those borderline candidates to a small, non-reasoning LLM call (`deepseek/deepseek-v4.1-flash`, `:reasoning {:effort "none"}`, tiny checked tool `{:learned [...]}`) while keeping clear rejects (`< 1.10`) and clear accepts (`> 1.55`) 100% Jev.

---

### Phase 5 — Real-Model Verification Run

Run a short capped real run (e.g. `palace-court`, 8–10 rounds, `:max-cost 1.00`, `--test`, matching the setup of `docs/archived/hidden-knowledge-design.md` section 14) and verify:
- When Sun tells Qiuyue about the closed room behind the wardrobe (or Tunggiya slips into it in front of her), `:knowledge/learned` fires cleanly and Qiuyue's subsequent prompt/actions reflect the room.
- Routine conversations between non-knowers or between two knowers produce **0** `decision/knowledge` calls.
- Total `decision/knowledge` spend stays under ~1% of run cost, with 0 `:knowledge/failed` events and clean replay.
- Record results in a new section of this doc, move the run to `old-test-runs/`, and update `docs/scenario-authoring.md`, `docs/roadmap.md`, and `AGENTS.md`.

---

## 5. The first real run (2026-12-03)

`palace-court` on `anthropic-direct/claude-haiku-5-5` (reasoning low), `:tools`, no GM, started at
11:00, 8 rounds, 121 model calls, $0.25 of a $0.60 limit, no forfeits and no failed checks; kept
as `old-test-runs/knowledge-jev-haiku-8r-2026-12-03`. It ran on a temporary copy of the world
(saved in the run as `world-start.edn`), set up as the second run of
`docs/archived/hidden-knowledge-design.md` section 14 was: the Cloud Brocade people only, no calendar,
Tunggiya with the consort, Sun and Qiuyue near her bedchamber with goals to go and look at once.

**Cost.** 11 `decision/knowledge` calls, $0.0007 in all: 0.3% of the run.

**Seen:**

- **Told, and now knowing.** The gap of section 14. In round 2 Sun spoke before Qiuyue of "the
  room behind the wardrobe" and Hongxing answered about it; `disclosed` scored the closed room
  1.73 for Qiuyue and she learned it. In round 3 she told the consort "Hongxing is hidden behind
  the wardrobe" (1.77) and Fuca learned it. From then on Qiuyue's requests name the room (6 of
  6), and she spoke of "the closed room behind the wardrobe" herself.
- **No leak before learning.** No request to Qiuyue or Fuca before they learned held the room's
  id or name (7 calls).
- **Other secrets stayed secret.** The letter, the pills and the handkerchief were asked about
  in the same calls and scored 0.01 to 0.12 each time.
- **Pruning.** Seven conversations and loose lines were judged, each with a knower speaking
  before someone who didn't know; talk among people who all knew, or none of whom knew, made no
  call.

**A fault found and fixed:**

- **Sights were missed.** Qiuyue stood in the bedchamber while Hongxing and then Sun walked out
  of the closed room in front of her. `noticed` scored 0.61 and 0.70: not learned. The
  calibration's cases had hand-written events ("opens the back of the lacquered wardrobe and
  walks...") and activities ("standing idle in the bedchamber"), where the engine sends its own
  terse line ("X goes from A to B.") and `idle.md` for someone not busy. Four cases in the
  engine's shape were added to `dev/knowledge_cases.edn` (they scored 0.52 to 0.94 on the old
  template), and `noticed.md` now says that the event is a plain record taken as done openly
  unless it says otherwise, and that someone doing nothing in particular is free to see it.
  All 12 `noticed` checks pass (the engine-shaped ones 1.65 to 1.85, the busy bystanders 0.27
  and 0.37), with `disclosed` and `uncovered` unchanged. Not yet seen in a run.

**Not seen:** learning from reading (nobody read anything that told of a hidden thing), and
uncovering (no `spend-time`, `work-on` or `act-on` in the run, so no `uncovered` call and no
scene-judge request). Qiuyue again didn't search the bedchamber. Both are covered by the mock
tests and the written cases only. Replay of this run's events was not checked separately (the
mock tests check replay).

**To watch:** with the reworded template an idle person in the room now learns a hidden place
whenever someone uses its entrance. That is what was asked for; if secrets leak too fast in
longer runs, the lever is what `:doing` says of the bystander, not the threshold.

