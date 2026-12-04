# Relations via Jev: Numeric Axes and Belief Notes

**Status:** Phases 1–5 built, mock-tested (`870` tests, `14,818` assertions), calibrated (`dev/relations_eval.clj`, `75/88` checks at `$0.0013`), and verified in an 8-round Haiku real run (`old-test-runs/palace-court-relations-jev-haiku-8r`, section 12). Deferred follow-ups (section 11) remain. Follows up on `docs/investigations/jev-cost-audit.md` and replaces the prose relations design (`docs/archived/relations-design.md`).

---

## 1. The problem

In the 62-round `claudeworth-medium-20261202-131741` audit (`docs/investigations/jev-cost-audit.md`):

- `conversation-judge` cost **$0.3006** (7.6% of the run, 355 calls, 141k completion tokens — more output than the entire scene judge), even with `:reasoning {:effort "none"}`.
- It emitted `relations` on **92.1%** of conversations (`723` entries across `236` pairs: `633` from conversations, `33` from scene-judge jobs/acts), overwhelmingly repetitive warm boilerplate (e.g. four consecutive `[warm, trusting]` entries, occasionally flipping pronouns).
- Dumping `outlook` (6,369 chars/call) into judges did not prevent warm drift, and omniscient prose entries neither reflected the agent's own voice nor reliably shifted agent decisions.
- Because the LLM judge was slow and costly, relations could only run on conversations and judged multi-person jobs, not on other interpersonal events.

Two pre-design experiments validated the replacement approach (~$0.0056 total):

1. **Jev calibration (`dev/relations_eval.clj`, 13 cases, ~$0.0001/interaction):** Using TypeSafe Jev (`~typesafe/jev-latest`) with 5-level continuous `:score` questions and structured `{:perceiver :target :question}` instructions + named criteria eliminated directionality bleed (`niohuru -> xiaoyun` fear dropped from `+1.71` to `-0.03`), separated axes orthogonally (cold competent architect: `warmth -0.77, trust +0.99, respect +1.39`; beating: `warmth -2.00, fear +1.99`), kept routine work near `0`, and worked identically on `act-on`, `spend-time`, `traversal/stopped`, and betrayal events.
2. **Behavioral divergence (`dev/relations_behavior_eval.clj`, 18 DeepSeek Flash calls, $0.0034):** Bare numeric scores (`warmth -3/5, trust -4/5`) were rationalized away (the agent leaked a secret count `42 baskets` in 2/2 trials and still did favors for an untrusted footman). Rendered **belief notes** produced cleanly distinct behaviors across `distrust` (0/2 leaks, sharp refusal, zero favors), `trust` (2/2 open sharing, going out of their way to help), and `fear` (outward deference and cautious hedging without snapping).

---

## 2. Decisions agreed

- **Axes:** 3 default bipolar axes (`:warmth`, `:trust`, `:respect`) plus setting-configurable extras (supporting both `:bipolar` and `:unipolar` axes, e.g. unipolar `:fear` in `qing-palace`).
- **Presentation:** Pure belief notes (no engine-generated shift receipts). Neutral axes emit nothing. Show all non-neutral relations (not just `people-here`) to start, and monitor prompt size on large casts.
- **Note style:** Action-shaping belief notes (inspired by `docs/archived/personality-aspects-design.md`, without a rigid ban on imperatives where useful), stored as setting-overridable prompt templates.
- **Score dynamics:** Modularize deadzone, scaling, directional asymmetry, hysteresis, and a temperament multiplier matrix (initialized to `1.0` across the board so it's ready to tune later). **No overnight score decay** (avoids adding another hidden mutation mechanism). Accept that long-run score attractors may appear and can be tuned from real runs.
- **Conversation `:inner` updates:** Stop calling `conversation-judge` altogether — stop updating `:inner` from conversations for now, keeping `:inner` intact on `scene-judge` and `steward`, with a follow-up note to revisit `:inner` later. Delete dead `conversation-judge` code and prompt templates cleanly.
- **Triggers:** Replace the two places that currently update relations (`converse` and multi-person `scene-judge` jobs/acts) with one shared Jev pipeline. **No witness updates in Phase 1** (defer to avoid extra pair fan-out). Group conversations (capped at `1 + conversation/max-others = 4` people, max 12 pairs) are batched in a single Jev request.
- **World files & compatibility:** No backwards compatibility with the old prose queue format. Convert `resources/worlds/palace-court.edn`'s 11 starting entries to numeric maps and fold their 1-sentence backstories into `:situation`.
- **Other cleanup:** Drop `:feelings` from `moving-agent` in `traversal.clj` (removes code and cuts Jev traversal token bloat). Redesign `/relations` in `web.clj` as a compact sticky-header score matrix. Keep `dev/relations_eval.clj` and `dev/relations_behavior_eval.clj` as permanent calibration harnesses.

---

## 3. Clarification: what currently triggers relation changes

In `master`, only **two** places modify `:relations`:

1. **`converse` (`src/manor/engine/talk.clj:218-231`):** Calls `judges/ask-conversation-judge` after every conversation ends (633 relation events in `claudeworth-medium-20261202-131741`).
2. **`scene-judge` (`src/manor/judging/scene.clj` + `src/manor/core/items/work.clj:273`):** Whenever an immediate act (`act-on`, `take-hold`, judged `put-down`) or timed job (`spend-time`, `work-on`) has **≥2 judged people** (the actor plus at least one other person named in `:people`), `scene-judge` can emit `:relations` alongside physical/item/inner outcomes (33 events in `claudeworth-medium-20261202-131741`).

Moving relations to Jev simplifies **both**:

- `talk.clj` replaces `ask-conversation-judge` with a single Jev call (`update-relations!`).
- `scene-judge` still runs as usual for items, aspects, physical state, and `:inner`, **with `:relations` stripped completely** from its system prompt, tool schema, and `scene.people` JSON. Immediately after a judged act or job finishes, **if it had ≥2 judged people**, the engine calls the exact same `update-relations!` function with `{:participants ... :interaction {:place ... :event (:summary verdict)}}`.

No other action needs changes in Phase 1, and adding future triggers (`traversal/stopped`, `appoint`/`dismiss`, `engage`/`send-away`, `ask-along` refusals) later is a 3-line call to the same `update-relations!` function.

---

## 4. Axes & setting-pack configuration

Axes are defined as data in `resources/relations.edn` (shared defaults) and optionally extended/overridden in a setting pack's `resources/settings/<id>/relations.edn` (loaded in `manor.settings/load-pack` if the resource exists, merged into `[:state :setting-pack :relations]`). A scenario's `:relations` map may also override axes or tuning parameters.

```edn
;; resources/relations.edn (defaults: england-1904 and pack-less worlds)
{:axes
 {:warmth  {:kind :bipolar  :min -10.0 :max 10.0 :default 0.0
            :bands [{:id :very-low  :enter -6.0 :exit -5.0}
                    {:id :low       :enter -2.5 :exit -1.8}
                    {:id :neutral}
                    {:id :high      :enter  2.5 :exit  1.8}
                    {:id :very-high :enter  6.0 :exit  5.0}]
            :asymmetry {:neg 1.0 :pos 1.0}}
  :trust   {:kind :bipolar  :min -10.0 :max 10.0 :default 0.0
            :bands [{:id :very-low  :enter -6.0 :exit -5.0}
                    {:id :low       :enter -2.5 :exit -1.8}
                    {:id :neutral}
                    {:id :high      :enter  2.5 :exit  1.8}
                    {:id :very-high :enter  6.0 :exit  5.0}]
            :asymmetry {:neg 1.3 :pos 0.7}}
  :respect {:kind :bipolar  :min -10.0 :max 10.0 :default 0.0
            :bands [{:id :very-low  :enter -6.0 :exit -5.0}
                    {:id :low       :enter -2.5 :exit -1.8}
                    {:id :neutral}
                    {:id :high      :enter  2.5 :exit  1.8}
                    {:id :very-high :enter  6.0 :exit  5.0}]
            :asymmetry {:neg 1.0 :pos 1.0}}}
 :axis-order [:warmth :trust :respect]
 :tuning {:deadzone 0.45
          :step-scale 1.6
          :temperament {}}}  ; aspect -> level -> axis -> {:pos mult :neg mult}, default 1.0
```

`resources/settings/qing-palace/relations.edn` adds `:fear` (unipolar):

```edn
{:axes
 {:fear {:kind :unipolar :min 0.0 :max 10.0 :default 0.0
         :bands [{:id :neutral}
                 {:id :low       :enter 2.5 :exit 1.8}   ; wary
                 {:id :high      :enter 5.0 :exit 4.2}   ; afraid
                 {:id :very-high :enter 7.5 :exit 6.5}]  ; terrified
         :asymmetry {:neg 0.8 :pos 1.2}}}
 :axis-order [:warmth :trust :respect :fear]}
```

Each axis also has its Jev question/criteria templates under `resources/prompts/decisions/relations/<axis>.edn` (or `.md` templates rendered via `manor.prompts`, so setting packs can adjust criteria wording if ever needed).

---

## 5. World state, events, and world files

### World state (on each agent)

```clojure
:relations
{"fuca-shuying" {:scores {:warmth -5.0 :trust -6.5 :respect 3.0}
                 :bands  {:warmth :low  :trust :very-low :respect :high}}}
```

- Storing `:bands` alongside `:scores` makes hysteresis pure and replay-safe: computing the next band only needs the previous band and new score, and prompt rendering never re-runs hysteresis logic.
- Omitted axes default to the axis's `:default` (`0.0`) and `:neutral`. A target whose axes are all neutral/default still keeps its `:scores` so gradual accumulation across rounds is preserved.

### Event (`:person/relations-changed`)

Remains operator-only (`:visible-to :operator`) and self-contained for pure replay (no config lookup in the reducer):

```clojure
{:type :person/relations-changed
 :visible-to :operator
 :data {:person "xiaoyun"
        :source {:act "act-4"}       ; {:conversation id}, {:job id}, {:act id}, or {:start true}
        :updates [{"niohuru-yuzhen" {:scores {:warmth -3.5 :trust -2.3 :fear 3.8}
                                     :bands  {:warmth :low  :trust :neutral :fear :low}
                                     :deltas {:warmth -3.5 :trust -2.3 :fear 3.8}}}]}}
```

- Only emitted when at least one axis score actually changes after deadzone + clamping (so routine interactions emit **zero** `:person/relations-changed` events).
- `:deltas` is recorded for transcript narration, debugging, and the operator panel; the reducer simply merges `:scores` and `:bands` into `[:agents person :relations toward]`.

### World files (`resources/worlds/*.edn`)

Starting `:relations` on an agent becomes a flat map of target id → initial axis scores (validated against the world's configured axes and bounds; initial `:bands` are derived at startup from the scores):

```edn
:relations {"niohuru-yuzhen" {:warmth -5 :trust -4 :fear 7}}
```

For `resources/worlds/palace-court.edn`, all 11 starting prose entries are converted to starting score maps, and their 1-sentence backstories are folded into each character's `:situation`.

In `src/manor/engine.clj:478`, remove the check requiring `:inner` whenever `:relations` is set: the two mechanics are now completely independent.

---

## 6. Modular score math (`manor.core.relations`)

All numeric update logic lives in one pure, unit-tested block in `manor.core.relations`:

1. **Raw delta from Jev's 5-level `:score` (`0.0..4.0`):**
   `raw = score - 2.0` (centered at `0.0`, range `-2.0..+2.0`).
   This naturally distinguishes minor (`±0.6..1.1`) from major (`±1.5..2.0`) shifts using Jev's continuous expected value.
2. **Deadzone:**
   If `(|raw| < deadzone)` → `0.0` (no change).
   Otherwise rescale smoothly past the deadzone or keep `raw` directly (simplest: keep `raw` once `|raw| >= deadzone`, multiplied by `step-scale`).
3. **Axis asymmetry:**
   Multiply by `(:neg asymmetry)` when `raw < 0`, `(:pos asymmetry)` when `raw > 0`.
4. **Temperament multiplier (hook ready for tuning):**
   Look up the perceiver's `:temperament` levels in `(:temperament tuning)` (an aspect × level × axis × `{:pos :neg}` matrix, defaulting to `1.0` everywhere for now) and multiply.
5. **Clamp:**
   `next-score = clamp(prev-score + delta, axis.min, axis.max)` rounded to 2 decimal places for clean logs/EDN.
6. **Band resolution with hysteresis:**
   Given `prev-band` and `next-score`:
   - To move **away from `:neutral`** (into `:low`/`:high` or `:very-low`/`:very-high`), `next-score` must cross the band's `:enter` threshold.
   - To move **back toward `:neutral`**, `next-score` must cross the current band's `:exit` threshold.
   - If `next-score` jumps directly across multiple bands (e.g. `+3.0` to `-3.5`), resolve directly to the band containing `next-score`.

Because every step is a small pure function over config data, tuning later is strictly data edits in `relations.edn`—never code rewrites.

---

## 7. Jev evaluation (`manor.judging.relations`)

New namespace in the `judging` tier (no dependency on `engine/`):

- **Input:** `world`, `config` (merged setting + scenario relations config), `interaction`:
  - `participants`: ordered vector of active living participant ids (at least 2).
  - `place`: place name.
  - `lines` (for conversations, each `{:speaker :says/:does :heard_by?}`) OR `event` (for acts/jobs, `{:doing :summary :physical?}`).
- **State sent to Jev:** Compact map `{:participants [{:id :name :position}] :interaction ...}` — no `outlook`, no `appearance`, no `persona`, no order books, no history (~300–600 tokens for a 2-person interaction).
- **Questions:** One `:score` per `(perceiver, target, axis)` where `perceiver ≠ target` and `perceiver` is alive:
  - Uses the structured `{:perceiver <name> :target <name> :question "..."}` format and explicit names in all 5 criteria (proven in `dev/relations_eval.clj` v2 to eliminate directionality bleed).
  - Tighten `:respect`'s `+1` criterion vs. v2 (*"notable skill, composure under pressure, or sound judgment beyond routine duty"*) so ordinary work orders stay at `0`.
  - For conversations where a line has `:heard_by`, state in the question/interaction that a perceiver only reacts to lines they heard.
- **Batch size:** Conversations are capped at `1 + conversation/max-others = 4` participants (`max 12` directed pairs × 3–4 axes = `36–48` questions in one batch call). Most conversations are 2 people (`6–8` questions, ~`$0.00008/call`).
- **Mock behavior:** `manor.io.decisions/default-answer` returns `{:score 0}` for `:score` questions (the lowest level, which would register as `-2` strong drop on every mock interaction!). For mock runs:
  - `decisions/default-answer` keeps its general behavior (or we pass a relations mock handler in `engine/mock-decider` that returns `{:type :score :score 2.0 :confidence 1.0}` for `"decision/relations"` calls unless a test's `:mock-decide` overrides it). That way every existing mock test stays neutral and deterministic, while relations tests can inject exact mock scores.

---

## 8. Prompt presentation & caching

### Prompt placement (cache-safe)

In `src/manor/engine/prompt.clj:216-232`, the user message order is:
1. `## Recent events you witnessed` *(cached prefix)*
2. `# Now: <timestamp>` *(changes every round)*
3. `## Your view` JSON
4. Calendar
5. `## Your records` (`### Your journal`, `### Your goals`, `### Your notes`)

Moving relations out of `:you :feelings-toward` JSON and adding **`### Your view of others`** under `## Your records` (right before or after `### Your notes`):
- Sits **after `# Now: <timestamp>`**, so it has **zero negative impact on prompt caching**.
- Keeps `## Your view` JSON cleaner and makes belief notes much more salient to the model.
- Naturally keeps private relations out of `engine/plain.clj`'s interpreter view (which sends `interpreter-view` + calendar/goals/journal, not `### Your view of others`).

### Who is shown & ordering

- Include every other person in `(:relations agent)` who:
  1. Has **at least one non-neutral band**,
  2. Is **active and alive** (not dead or retired), and
  3. Is **known** to the agent (already projected through `manor.knowledge/world-for`, which also filters out hidden agents they don't know of).
- Order: people currently in the same place (`people-here`) **first**, then everyone else sorted by strongest intensity (`max |score|`, ties broken by name). No hard cap initially; monitor prompt size in real runs.
- If no one has any non-neutral band, omit the section entirely.

### Templates & three audiences

- Belief-note templates live at `resources/prompts/relations/<axis>/<band>.md` (overridable per setting pack at `resources/settings/<id>/prompts/relations/<axis>/<band>.md`), parameterized with `{{name}}` if desired or written cleanly under a `**Name (id):**` heading:
  ```markdown
  ### Your view of others
  **Ma Jinbao (ma-jinbao):**
  - Their words rarely match their aims; do not share plans, figures, keys, or weaknesses with them, and verify what they claim elsewhere. When they seem helpful or casual, assume they are fishing for advantage or setting you up.
  - You have little goodwill toward them and no interest in doing them favors or overlooking their imposition.
  - They are capable and sharp; take their moves and judgment seriously rather than brushing them aside.
  ```
- Update rules templates for **all audiences** (`AGENTS.md` three-audiences rule):
  - `resources/prompts/rules/sections/people.md`
  - `resources/prompts/plain/rules/sections/people.md`
  - Update `docs/prompts.md` catalogue to remove deleted judge templates and document the new `relations/` and `decisions/relations/` templates.

---

## 9. Cleanup & downstream consumers

- **Delete dead conversation-judge code & prompts:**
  - Delete `src/manor/judging/conversation.clj` and `ask-conversation-judge` in `src/manor/engine/judges.clj` (and `:mock-conversation-judge` handling in `engine.clj`).
  - Delete `resources/prompts/judges/conversation.md`, `judges/conversation-orders.md`, `judges/tools/react.md`, `judges/relations.md`, `judges/tools/relations.md`.
  - Remove `:relations` schema, prompt text, `feelings_toward` in `people-json`, and `with-relations` from `src/manor/judging/scene.clj` and `src/manor/core/items/work.clj:273`.
  - Remove `:conversation/judged` / `:conversation/judge-failed` emission from `src/manor/engine/talk.clj` (keep `narrate/describe` stubs only if needed for reading old transcripts, or remove cleanly since backwards compatibility isn't required).
- **Traversal (`src/manor/judging/traversal.clj:171-199`):** Delete the `feelings` helper and stop attaching `:feelings` to `moving-agent`. Removes code and cuts ~1,400+ chars from every traversal Jev request.
- **GM view:** (as built: compact `{target-id {:warmth -5.0 ...}}` via `relations/gm-view`; removed with the GM on 2026-12-03.)
- **Operator Web UI (`src/manor/tools/web.clj` `/relations`) & Scene Inspector (`src/manor/tools/scene_inspect.clj`):**
  - Replace the sprawling prose matrix with a compact sticky-header (`position: sticky`) table where each cell shows terse axis scores/bands (e.g. `W:-5 T:-6 R:+3` or color-coded badges, tooltip with exact floats & band names).
  - Show compact axis scores + band labels in `scene_inspect.clj` (folded under private section).
- **`manor.knowledge` (`world-for`) & `ruleset/init.clj`:** Ensure `world-for` drops `:relations` keys pointing to hidden agents the viewer doesn't know, and `ruleset/init.clj` continues pruning dropped agents.

---

## 10. Phased build plan

1. **Phase 1 — Core data, settings, and pure math (`core/relations.clj`, `settings.clj`):**
   - Add `resources/relations.edn` and `resources/settings/qing-palace/relations.edn`, load in `manor.settings/load-pack`.
   - Rewrite `manor.core.relations` with bipolar/unipolar axis specs, pure score update math (deadzone, scale, asymmetry, temperament multiplier hook, clamp, hysteresis), starting-score validation, reducer, and narration.
   - Unit tests for all math edge cases (deadzone, asymmetry, hysteresis entry/exit/jump, unipolar clamping, temperament multiplier hook, replay purity).
2. **Phase 2 — Jev judging & mock plumbing (`judging/relations.clj`, `engine/judges.clj`):**
   - Implement `manor.judging.relations` (`request`, `apply-answers`, Jev decision templates under `resources/prompts/decisions/relations/`).
   - Add `update-relations!` in `engine/judges.clj` (calling `models/decide!` as `"decision/relations"`, emitting `:person/relations-changed` only on actual score changes).
   - Ensure mock decider returns neutral `2.0` for `"decision/relations"` unless overridden by `:mock-decide`.
   - Update `dev/relations_eval.clj` to call the real `manor.judging.relations/request` (like `dev/traversal_eval.clj` calls `traversal/questions`) and re-verify on the 13 cases (~$0.001).
3. **Phase 3 — Prompt presentation & rules (`engine/prompt.clj`, `resources/prompts/`):**
   - Author belief-note templates in `resources/prompts/relations/<axis>/<band>.md` (including unipolar `:fear` bands).
   - Add `### Your view of others` under `## Your records` in `prompt.clj`, remove `:feelings-toward` from `agent-view`, verify `engine/plain.clj` excludes it from interpreter, update `rules/sections/people.md`, `plain/rules/sections/people.md`, and `docs/prompts.md`.
4. **Phase 4 — Engine wiring, cleanup, world files, and Web UI:**
   - Wire `update-relations!` into `engine/talk.clj` (after `converse`) and into `engine/work.clj` / `engine/resolve.clj` (after `scene-judge` on acts/jobs with ≥2 judged people).
   - Strip `:relations` from `judging/scene.clj` and delete `judging/conversation.clj` + obsolete judge templates.
   - Drop `:feelings` from `judging/traversal.clj`.
   - Convert `resources/worlds/palace-court.edn` starting relations to numeric scores + `:situation` sentences.
   - Update `tools/web.clj` (`/relations` sticky-header compact matrix), `tools/scene_inspect.clj`, and (then) `prompt.clj`'s GM view.
   - Update affected tests, run `clojure -M:lint`, `clojure -M:test -n manor.tiers-test`, and full `clojure -M:test`.
5. **Phase 5 — Short real-model verification run:**
   - Run a short capped run (e.g. 8–10 rounds, `:max-cost 1.00`, `--test`) on Anthropic Haiku (`anthropic-direct/claude-haiku-5-5`, matching `run.edn`) on `palace-court` or `claudeworth-medium` to inspect actual score trajectories, verify zero `conversation-judge` calls, confirm belief notes influence dialogue, and move the run to `old-test-runs/`.
   - Update `docs/scenario-authoring.md`, `docs/roadmap.md`, and `AGENTS.md`.

---

## 11. Deferred / future work

- **Revisit `:inner` (`mood`, `mind`, `body`):** Currently still updated by `scene-judge` and `steward`, no longer updated by conversations. Later: evaluate whether `:inner` should also move to structured Jev axes or be retired in favor of agent-written `note`/`journal` entries.
- **Additional triggers (Phase 2):** Hook `update-relations!` into `traversal/stopped` (`stop-them`), `appoint`/`dismiss`, `engage`/`send-away`, and `ask-along` refusals.
- **Witness reactions:** Optionally update `(witness -> actor)` on dramatic public acts (e.g. `act-on` violence).
- **Tuning:** Populate the `:temperament` multiplier matrix and tune deadzone/band thresholds based on multi-day run trajectories (watching for terminal score attractors).

---

## 12. Phase 5 real-model verification run (`2026-12-02`)

Run preserved at `old-test-runs/palace-court-relations-jev-haiku-8r` (`:palace-court`, `anthropic-direct/claude-haiku-5-5`, `:reasoning {:effort "low"}`, 8 rounds, `:max-cost 1.00`, stopped at `max rounds reached`, `:error nil`, 0 forfeits).

- **Cost & reliability:** Total run cost **$0.7682** across 320 model calls. `decision/relations` ran **24 times** (8–48 questions/call across 2-, 3-, and 4-person conversations plus one `act-on`) for **$0.005473 total (0.712% of run cost, $0.000228/call avg, 5,430 prompt tokens avg)** — roughly an order of magnitude below `conversation-judge`'s 7.6% share in the audit run. Zero `conversation-judge` calls, zero `:relations/failed` events, clean replay.
- **Both triggers fired:** 52 live `:person/relations-changed` events from `:conversation`, 1 from `:act` (`act-588`, where Xiaoyun quietly slipped Consort Fuca's secret note to Noble Lady Wanggiya; `scene-judge` updated `:inner` for both women while `decision/relations` updated `wanggiya-lanxin -> chen-xiaoyun` to `warmth 7.47, trust 7.15, respect 1.22` outside the world lock).
- **Trajectories & orthogonality:** 27 organic band crossings over 8 rounds, including unipolar `:fear` (`ma-jinbao -> gao-changlu` fear `high -> very-high` at 7.86 and 10.0 as Gao pressed him on the scraped ledger; `wanggiya-lanxin -> niohuru-yuzhen` fear `high -> very-high` at 7.92, trust `low -> very-low` at -7.56). Axes stayed orthogonal in live play (e.g. `ma-jinbao -> gao-changlu` ended at `warmth -7.4 (very-low), fear 10.0 (very-high), respect 5.2 (high)`; `fuca-shuying -> niohuru-yuzhen` at `warmth -7.0, trust -6.0, respect 3.0`).
- **Prompt size & behavioral influence:** `### Your view of others` appeared in all 260 agent calls at **838–2,036 chars (avg 1,456 chars)**. Agent reasoning explicitly reflected the rendered belief notes (e.g. Niohuru noting Gao is capable yet not fully trusted; Ma Jinbao keeping his replies brief and cautious under Gao's pressure).
