# Cost-Reduction Audit: Replacing & Gating LLM Calls with Jev

Reviewed against `master` at `79465fa`, using empirical data from run `claudeworth-medium-20261202-131741` (from the `scenario-experiments` worktree at `56da702`, which is `master` + one scenario-content commit adding Gregory the Quiet, so all engine/judge code matches `master` 1:1).

**Scope:** Empirical breakdown of the run's LLM/decision logs and `events.edn`, paired with a full audit of every LLM call site in `src/manor/`. This is an investigation and options review, not a change to the simulation contract. Prompt-cache optimization is excluded (handled separately), with brief notes where a Jev change interacts with cache stability.

---

## 1. Run Baseline & Unit Economics

- **Run length:** 62 rounds across 2 game days (`day-002.01.edn.zst` ended with a truncated final entry; 6,574 of 6,575 logged calls recovered).
- **Total cost:** **$3.9574**
- **Models & verified unit pricing in this run:**
  - `deepseek/deepseek-v4.1-flash-1017` (`:reasoning {:effort "none"}`, 0 thinking tokens): **$0.15 / 1M uncached input**, **$0.003 / 1M cached input**, **$0.60 / 1M output** (`6,204` calls, `$3.8677`, `97.7%`).
  - `typesafe/jev-1.14-20261014` (`~typesafe/jev-latest`): **$0.042 / 1M input**, **$0.00 output** (`370` calls, `$0.0898`, `2.3%`).

**Why savings multiply when reasoning or pricier models are enabled:**
Even with `:reasoning {:effort "none"}` on DeepSeek Flash, Jev is **3.6x cheaper per uncached input token** and **free on output** (no JSON schemas, no tool-call retries, zero thinking tokens). When **reasoning is turned on** (where thinking tokens are billed at the 4x output rate of `$0.60/1M`) or when using **Claude Haiku/Sonnet/Opus** (`$0.50–$20/1M` output in `resources/pricing.edn`), replacing or gating high-output judges with Jev yields **10x–50x** greater savings than the DeepSeek no-thinking baseline below.

### Cost Breakdown by Call Category (`claudeworth-medium-20261202-131741`)

| Category | Calls | Cost ($) | % Total | $/Call | Avg Prompt | Avg Comp | Retries / Notes |
|---|---:|---:|---:|---:|---:|---:|---|
| `agent:conversation` | 1,496 | $1.5863 | 40.1% | $0.00106 | 24,124 | 96.5 | 329 conversations (~4.55 calls/conv) |
| `agent:turn-first` | 653 | $0.8017 | 20.3% | $0.00123 | 29,625 | 134.5 | Initial turn call |
| `agent:turn-follow-up` | 2,357 | $0.5363 | 13.6% | $0.00023 | 31,289 | 86.3 | High cache hit rate |
| `judge` (scene judge + `made-review`) | 467 | $0.3192 | 8.1% | $0.00068 | 11,398 | 263.8 | 375 initial ($0.2796) + 65 retries ($0.0162) + 27 `made-review` ($0.0234) |
| `conversation-judge` | 355 | $0.3006 | 7.6% | $0.00085 | 5,891 | **397.3** | 26 retries ($0.0083); **highest output/call of any recurring judge** |
| `decision/traversal` (Jev) | 370 | $0.0898 | 2.3% | $0.00024 | **5,776** | 40.2 | Only 15/370 (4.1%) stopped; state is bloated |
| `adjudicator/items/activity-check` | 453 | $0.0748 | 1.9% | $0.00017 | 1,997 | 61.9 | **87.3% allowed** (393 yes / 57 no) |
| `agent:asked` (`walk` reactions) | 42 | $0.0706 | 1.8% | $0.00168 | 28,453 | 75.7 | 14 `stop-them`, 3 `let-pass`, plus follow-up steps |
| `adjudicator/people/find-person` | 124 | $0.0529 | 1.3% | $0.00043 | 3,738 | 52.5 | 10 retries; **zero prose output** |
| `adjudicator/items/find` | 67 | $0.0456 | 1.2% | $0.00068 | **9,741** | 97.4 | **35.8% retries/lookups**; only **14 new items** created (21%) |
| `agent:asked` (`ask-along`) | 19 | $0.0277 | 0.7% | $0.00146 | 19,320 | 69.0 | **18/19 (94.7%)** answered `come-along` |
| `steward` | 35 | $0.0118 | 0.3% | $0.00034 | 3,978 | 220.0 | 14.3% no-op; **29/35 only refreshed sleepers' `:inner`** |
| `tidy` | 33 | $0.0103 | 0.3% | $0.00031 | 3,402 | 164.6 | **54.5% pure no-op** (18/33); 6 retries |
| `adjudicator/items/read` | 21 | $0.0088 | 0.2% | $0.00042 | 3,953 | 111.1 | Prose summary (cached on item afterwards) |
| `adjudicator/people/polish` + `appearance` | 22 | $0.0079 | 0.2% | $0.00036 | 1,712 | 438.7 | One-shot character creation prose |
| `adjudicator/contacts/recommendation` | 12 | $0.0044 | 0.1% | $0.00037 | 3,027 | 190.7 | Hybrid match-or-create |
| `adjudicator/shop/appraise` + `send-up` | 16 | $0.0044 | 0.1% | $0.00028 | 1,782 | 311.6 | Grounded item pricing/descriptions |
| `adjudicator/items/portion` | 28 | $0.0031 | 0.1% | $0.00011 | 1,415 | 108.9 | 4-way split/whole/drawn/refused |
| `adjudicator/works/plan` | 4 | $0.0013 | 0.0% | $0.00034 | 3,123 | 297.0 | Complex structured + prose plan |

**High-level split:** Agent turns & conversations = **$2.9243 (73.9%)** | `agent:asked` (`walk`/`ask-along`) = **$0.0982 (2.5%)** | System LLM judges/adjudicators = **$0.8451 (21.4%)** | Jev decisions = **$0.0898 (2.3%)**.

---

## 2. Tier 1 — Highest-Impact Opportunity: Relations & Conversation Judge

### 2.1 `src/manor/core/relations.clj` + `src/manor/judging/conversation.clj` ($0.3006 direct + scene-judge/prompt ripple)

**What the run data shows:**
- `src/manor/judging/conversation.clj` fired **355 times** (`$0.3006`, 7.6% of the run), averaging **397.3 completion tokens/call**—more total completion tokens (`141,043`) than the entire scene judge (`123,202`).
- **Almost every routine conversation emitted both `inner` and `relations`:**
  - `inner` changed in **351 / 355 calls (98.9%)** -> `40.2%` of output JSON chars (`1,886` field changes across the run: `809 :mood`, `881 :mind`, `194 :body`, only `2` open keys).
  - `relations` added in **327 / 355 calls (92.1%)** -> `35.6%` of output JSON chars (`723` entries across `236` directed pairs: `633` from conversations, `33` from jobs).
  - Pure no-ops (`inner=[]`, `relations=[]`): only **3 / 355 (0.8%)**, despite `resources/prompts/judges/conversation.md` explicitly telling the model *"Most conversations change little."*
- **Relations entries are overwhelmingly repetitive boilerplate (and sometimes garbled):**
  - `bessie -> mrs-thorne` (14 entries): four consecutive rounds of `[warm, trusting]` (even flipping pronouns to *"You gave her your orders"*).
  - `mrs-thorne -> bessie` (14 entries): five consecutive rounds of `[fond, approving]`.
  - `mr-durrant -> alf` (12 entries): five consecutive rounds of `[approving, fond]`.
  - `lord-claudeworth -> lady-claudeworth` (12 entries): `fond and reassured` -> `fond and respectful` -> `fond and admiring` -> `fond and easy`.
- **Prompt bloat:** In a typical `conversation-judge` user message (`14,193` chars), the actual conversation `lines` were only **1,506 chars (10.6%)**. The `members` block was **10,700 chars**, dominated by **`outlook` (`6,369` chars)**—ten personality-aspect paragraphs repeated per member on every single brief exchange.

**Three ways to redesign this with Jev (can be adopted incrementally):**

1. **Replace prose `relations` with Jev scores (removes `relations` from *both* `conversation-judge` and `scene-judge`):**
   - Store 1 or 2 compact numeric axes per directed pair in `src/manor/core/relations.clj` — e.g. `:warmth` and `:trust` (each `-5` to `+5`, rendered to agents via a small band table like `"warm, trusting"` or `"cool, wary"`).
   - After a conversation (or multi-person scene-judge job/act), send one Jev request with a `:score` question per directed pair (`5` ordered levels: *sharply worse `-2` / slightly worse `-1` / unchanged `0` / slightly better `+1` / sharply better `+2`*).
   - Optional hybrid: if concrete grievances/gratitudes should still be remembered for big moments, add a companion `:noul` (`noteworthy_event?`) and keep a short prose `:because` **only** when `|delta| = 2` (roughly 5% of conversations).
   - **Ripple win:** Strips `resources/prompts/judges/relations.md` and `feelings_toward` histories out of both `conversation-judge` and `scene-judge` (where `relations` only triggered on **29 / 467 = 6.2%** of calls anyway), plus shrinks `decision/traversal` (where `:feelings` averaged `1,428` chars on day 1 and kept growing on day 2).

2. **Gate `conversation-judge` (for `inner` state too) behind the same Jev call:**
   - In the same post-conversation Jev request (using a compact state: member name, role, brief persona/current `inner`, and `lines` — ~1,200 tokens ≈ `$0.00005/call`), ask one `:noul` per member: *"Did this conversation meaningfully shift `<member>`'s spirits, worries, or bodily state beyond routine business?"*
   - Apply Jev's `:score` relation deltas directly.
   - **Only call the LLM `conversation-judge`** when at least one member's `inner` `:noul` exceeds threshold (e.g. `> 0.65`, roughly **20–30%** of conversations), and only ask it about the flagged member(s).
   - **Estimated cost:** 328 Jev calls (~`$0.016`) + ~85 LLM calls (~`$0.055`) = **~$0.07** vs **$0.3006** (**~77% savings**; **~90%** with reasoning on).

3. **Full Jev replacement of `conversation-judge` (0 LLM calls):**
   - Represent `:mood` (and optionally `:strain`/`:composure`) as structured Jev `:score`/`:choice` states updated directly by Jev. Agents already track what is on their mind via `set-goals`, `note`, and `journal`, making `:mind` largely redundant with agent-authored memory.
   - **Estimated cost:** ~**$0.016–$0.025** vs **$0.3006** (**>92% savings**).

---

## 3. Tier 2 — Clean, Low-Risk Jev Replacements & Fast-Path Gates

Every item here is a discrete classification, entity-resolution, or binary admission check currently paying for a full LLM call.

### 3.1 `:people/find-person` — 100% Drop-In Jev Replacement ($0.0529 -> ~$0.006, ~89% savings)
- **Code:** `src/manor/judging/find_person.clj:26-98`
- **Run data:** `124` calls (`10` retries), `$0.0529`, avg `3,738` prompt tokens. Outcomes: `34` `nobody`, `90` matched (`83` `certain`, `6` `likely`, `1` `even`).
- **Why it fits Jev directly:** The output schema (`{:nobody true}` or `{:person <id>, :likelihood <5-enum>}`) produces **zero prose**.
- **Jev design (1 call, 0 LLM fallback):**
  - State: compact seeker (`name`, `position`, `place`, `sight`, last 5 `recent` lines — dropping full `nature`/`situation`/15 notes unless needed), `who`, and `people` in walking area.
  - Questions:
    1. `:noul` `matches_anyone`: Companion noul—does `who` refer to someone listed?
    2. `:choice` `person`: Candidate IDs (Jev handles up to 255 options; Claudeworth has ~25–40 people in walking distance).
    3. `:score` `likelihood`: 5 ordered levels (`impossible` -> `certain`).
  - Eliminates 124 LLM calls and all 10 retries completely.

**Built (2026-12-03, branch `find-person-jev`).** `find-person` asks the decision model directly
(`manor.judging.find-person/request`, `"decision/find-person"`); the chat judge, its templates and
its adjudicator are gone. The state keeps the seeker's full context (nature, situation, 15 notes,
recent lines), since forms like "my wife" or a nickname depend on it: about 4,800 prompt tokens,
~$0.0002 a call, so the saving is nearer 50–60% than 89% on DeepSeek, and far more against a
pricier judge model.

Compared on the run's 114 well-formed find-person requests (`dev/find_person_eval.clj`, $0.023):
- **The person:** with the noul alone over 0.5, Jev picked a person where the old judge said
  nobody 7 times, nearly always with its pick spread over several people (Merrick, the butler,
  who wasn't there, read as Gregory the odd man; "Lady Claudeworth", not there, as Lord
  Claudeworth). Also requiring the pick's own probability over 0.7 (`means?`) brings agreement to
  **110/114**: the 4 left are fuzzy cases. "Kate Gardner" sought when the old judge said nobody
  but she was listed, which favours Jev. "Bessie and Susan" got one of the two either way. Alf
  "the stable lad" (he is the garden lad) and Merrick sought by Lord Claudeworth (the old judge
  took the odd man) are now nobody.
- **The odds:** both treat nearly everyone as certain. Reading the level with the most
  probability (not the mean score rounded, which pulled 10 certains down to likely) gives the
  same level in 101/114 overall. The differences are certain against likely, in both directions.

### 3.2 `:items/activity-check` — Precision-Preserving Jev Fast-Path ($0.0748 -> ~$0.025, ~67% savings)
- **Code:** `src/manor/judging/activity_check.clj:22-76`, `resources/prompts/judges/activity-check.md`
- **Run data:** `453` calls, `$0.0748`. **393 allowed (87.3%)**, **57 refused (12.7%)**. The LLM even wasted completion tokens writing an unused `:reason` on 153 accepted calls.
- **Why it fits Jev:** The prompt literally specifies two binary rules (*Rule 1: main activity stays here and isn't only paying money*; *Rule 2: main material is here*). Prose is only needed when refusing so the agent knows what item is missing or where to go.
- **Jev design (2-stage fast-path):**
  - Stage 1 (Jev, ~800 tokens ≈ `$0.000034/call`): 3 `:noul` questions (`stays_here`, `only_paying`, `material_here`).
  - If `stays_here > 0.5` & `only_paying < 0.5` & `material_here > 0.5` (~87% of calls): **accept immediately (0 LLM calls)**.
  - If `only_paying >= 0.5`: static refusal (*"Paying or settling money is done with `pay`, not a timed activity."*) — **0 LLM calls**.
  - Otherwise (~12% of calls): fall back to the existing LLM `check-activity`, which both writes the specific actionable refusal (e.g., *"No goose is here to truss"*) and can overturn any borderline Jev false positive. Zero quality loss.

### 3.3 `made-review` — Replace Expensive Multi-Turn Continuation with Jev ($0.0234 -> ~$0.001, ~95% savings)
- **Code:** `src/manor/judging/made_review.clj:19-103`, `src/manor/engine/judges.clj:95-109`
- **Run data:** `27` calls, `$0.0234` (**$0.00087/call** — pricier per call than the initial scene judge).
- **Why it's wasteful:** Currently appends a follow-up turn to the entire ~40k-char scene-judge thread (`:keep-messages? true`) plus 60 candidate items just to check whether each newly made item duplicates an existing tracked item (`{:index i, :same <id|nil>}`).
- **Jev design:** Send only `{:made [{:name :desc}], :candidates [{:id :name}]}` (~800 tokens ≈ `$0.000034/call`) with per-item `:noul` (`duplicates_existing_i`) + `:choice` (`candidate_i`).
  - If genuinely new or matched to an in-reach (`to-hand?`) item: **0 LLM calls**.
  - Only if matched to an *out-of-reach* item (rare) invoke a tiny LLM call to rewrite the 1-sentence summary without that item.

### 3.4 `:items/find` — Jev Stage-1 Classifier + Early RNG Roll ($0.0456 -> ~$0.009, ~80% savings)
- **Code:** `src/manor/judging/find.clj:36-384`
- **Run data:** `67` calls, `$0.0456`, avg **9,741 prompt tokens**, **35.8% retries/lookups** (24 calls).
  - `events.edn` shows **only 14 new items were ever created (`:item/found` = 14, i.e. 21% of calls)**.
  - The other **79%** were: existing item hits (`12`), existing-elsewhere misses (`8`), `inspect` lookups (`14`), `:person true` (`1`), `impossible` (`6`, where the LLM *still* wasted tokens fabricating a full `:found` object), and failed RNG rolls (`12`, where the fabricated item was immediately thrown away).
- **Jev design (2-stage):**
  - Stage 1 (Jev, compact state without full 20-line histories when unnecessary, ~2,000 tokens ≈ `$0.000084/call`):
    1. `:noul` `is_person` (redirect to `find-person`?)
    2. `:noul` `matches_existing` + `:choice` `existing_id` (over `candidates`)
    3. `:score` `likelihood` (5 levels: `impossible` -> `certain`)
  - **Roll the engine's RNG immediately after Jev.**
  - If `is_person`, `matches_existing`, `impossible`, or **failed roll**: **done with 0 LLM calls** (~75–79% of all `find` calls).
  - Only on the ~21% of searches where a brand-new item *wins* the roll: call a **stripped-down LLM** (no 60 global candidates, no `inspect` tool, no `existing`/`person` branches) purely to generate `{name, desc, aspects, spot, placement}`.

### 3.5 Rare Adjudicators in `master` (Zero/Low Cost in This Run, High Value in Other Scenarios)
All of these follow the exact same Jev fast-path pattern as 3.1–3.4:

| Adjudicator | File | Current Output | Jev Pattern |
|---|---|---|---|
| `:people/post-check` | `src/manor/features/appointments/post_check.clj` | `{:allowed :boolean, :reason?}` | Jev `:noul` fast-path; LLM only on refusal. |
| `:building/plan-check` | `src/manor/features/building/plan_check.clj` | `{:allowed :boolean, :reason?}` | Jev `:noul` fast-path (code already tags `:between-floors`); LLM only on refusal. |
| `:works/return` | `src/manor/features/works/return.clj` | `{:outcome enum, :item?}` | Jev 3-way `:choice` (`as-planned`/`flawed`/`failed`); LLM **only** when `flawed` to describe the flaw. |
| `:visits/invitee` | `src/manor/features/visits/judge.clj` | `:existing` \| `:new` \| `:impossible` | Jev `:noul`+`:choice` resolves existing guests/cast with 0 LLM calls; LLM only for `:new` bio or `:impossible` reason. |
| `:contacts/recommendation` | `src/manor/features/contacts/judge.clj` | `:existing` \| `:new` \| `:impossible` | Same Stage-1 Jev matcher (`12` calls, `$0.0044` in run). |
| `place-review` | `src/manor/judging/place_review.clj` | Rewritten `:desc`/`:detail`/`:changes` | Jev `:noul` gate (*"Did these works make the place's description, detail, or aspects false/redundant?"*); skip LLM when false. |
| `:items/portion` | `src/manor/judging/portion.clj` | `"whole"` \| `"split"` \| `"drawn"` \| `"refused"` | Jev `:choice` over outcome + container contents handles `"whole"` with 0 LLM calls; LLM for `"split"`/`"drawn"`/`"refused"`. (Only `$0.0031` in run; lower priority.) |

---

## 4. Tier 3 — Bonus Optimization on Existing Jev Usage & Remaining System Judges

### 4.1 Trim `decision/traversal` State — Cut Existing Jev Spend by ~55–60% ($0.0898 -> ~$0.035)
- **Code:** `src/manor/judging/traversal.clj:165-199`
- **Finding:** `decision/traversal` cost **$0.0898 (2.3% of the run)**—*more* than `activity-check`, `find-person`, or `items/find`.
- **Why:** Average prompt size was **5,776 tokens** (`4,781` on day 1, growing on day 2 as `:feelings` accumulated) instead of the ~809 tokens measured in `docs/archived/traversal-design.md`.
  - `moving-agent` alone averaged **~7,300–9,865 chars**: `recent` (`2,711`), `feelings` (`1,428`+), `persona` (`797`), `situation` (`422`), `goals` (`373`), `circumstances` (`358`), `appearance` (`306`), `temperament` (`210`), `inner` (`197`), `manner` (`162`).
  - `places` averaged `4,527` chars, and repeated question text averaged `4,114` chars.
- **Fix:**
  1. Remove the walker's private internal fields (`circumstances`, `goals`, `inner`, `temperament`, `manner`, `persona`, `situation`, and `feelings` toward people not on the path)—the docstring itself notes candidates *cannot even see these*. Keeping only `shown-person` + `position` + `with_them` + short relevant `recent` cuts `moving-agent` by ~70% and improves epistemic isolation.
  2. Tighten `traversal/stops?` threshold from `0.5` to `0.65–0.70` (TypeSafe's recommended starting threshold): in the run, 3 of 17 stoppers immediately clicked `let-pass` after incurring a **28,453-token** `$0.0017` `walk`-reaction LLM call.

### 4.2 `tidy` & `steward` Gating ($0.0221 -> ~$0.006, ~73% savings)
- **`tidy` (`src/manor/judging/tidy.clj`):** `33` calls (`$0.0103`), **54.5% pure no-ops (18/33)**, `18.2%` retry rate.
  - Pre-check with Jev: one `:noul` per absorbable item (*"fold into container stock?"*) and one `:noul` per container (*"is `stock` or `lacking` now inaccurate?"*). Skip the LLM whenever all are false—and if an item *is* absorbed into a container whose `stock` already covers it, emit the absorption directly without an LLM call.
- **`steward` (`src/manor/judging/steward.clj`):** `35` calls (`$0.0118`), `14.3%` pure no-ops, and **29 of 35 calls (83%) ONLY updated sleepers' `:inner` state** to boilerplate like *"Rested, calm"*. Only 8 calls changed any item/aspect, 1 absorbed anything, 1 eased an impediment.
  - Split overnight `:inner` rest updates away from item/aspect cleanup: use Jev `:noul`s to gate whether any idle items, sleeper aspects (mud/dust), or physical ailments actually need overnight cleanup, and handle overnight rest via structured/Jev mood recovery (or deterministic easing when a sleeper had a full night's sleep).

### 4.3 `scene-judge` Slimming & Routing ($0.2958 excl. `made-review` -> ~$0.15–$0.22, ~25–45% savings)
- **Code:** `src/manor/judging/scene.clj`
- **Run data:** `440` calls (`375` initial `$0.2796` + `65` error retries `$0.0162`). System prompt averages **28,053 chars**; user JSON averages **12,336 chars**, of which **`scene.people` is 6,390 chars (52%)**.
- **Field usage across 467 calls:** `changes` `404`, `inner` `265`, `made` `60`, `relations` `29` (6.2%), `gone` `23`, `physical` `7` (1.5%), `impediments` `5` (1.1%), `moved` `2`, `redescribed` `0`, `absorbed` `0`, `died` `0`, `work` `0`.
- **Two clean wins (cache-safe):**
  1. **Remove `relations` and decouple `inner` from `scene-judge`:** Removing `relations` (moved to Jev in Tier 1) and handling `inner` via Jev/separate gate eliminates `persona`, `situation`, `outlook`, and `feelings_toward` from `scene.people` (shrinking user JSON by **~45–50%**) AND eliminates a major class of error retries (*"you may change the inner state only of these people: lord-claudeworth; not lady-claudeworth"*). Because the system prompt is permanently smaller rather than dynamically varying per call, this stays cache-friendly.
  2. **Jev No-Op / Routine-Pastime Gate:** Before running `scene-judge` on a timed `spend-time` job, ask a cheap Jev `:noul` (*"Would this activity plausibly alter any physical object, container, room aspect, or person's body?"*). For passive/mental/waiting activities (waiting, reading, watching, resting — `15` pure no-ops + `19` inner-only = `34` calls in this run, likely higher in intrigue/social scenarios), skip `scene-judge` entirely and emit a lightweight completion event.

---

## 5. Tier 4 — Creative Opportunities on Agent Calls ($3.0225 = 76.4% of Run)

Because 76% of the bill is agent calls, even modest Jev interventions here outweigh almost every adjudicator combined. These involve gameplay/style tradeoffs, so treat them as opt-in design levers:

### 5.1 `ask-along` Replacement/Gate ($0.0277 -> ~$0.005, ~82% savings)
- **Code:** `src/manor/core/custody.clj:486-557`, `src/manor/engine/ask.clj`
- **Run data:** `19` calls averaging **19,320 prompt tokens** (`$0.00146/call`) just to choose `come-along` (**18/19 = 94.7%**) vs `stay-behind` (`1/19`).
- **Idea:** Ask Jev one `:noul` on a compact state (~700 tokens ≈ `$0.00003`): *"Would `<asked>` agree to go along with `<asker>` right now?"*
  - If `p > 0.75` (clear agreement): emit `:agent/following` directly with standard narration (*"Lady Claudeworth falls in behind Lord Claudeworth"*) — **0 LLM calls**.
  - If `p <= 0.75` (refusal or ambiguous): fall back to the full LLM `ask` so refusals and hesitant replies still get authentic in-character dialogue.
  - *Tradeoff:* Loses the one-line banter on routine agreements (e.g. *"Right behind you, my dear"*), while preserving full agency on refusals.

### 5.2 Conversation Early-Stop Gate (Targets $1.5863 = 40.1% of Run)
- **Code:** `src/manor/engine/talk.clj:189-216`
- **Run data:** `1,496` speaking-turn calls across `329` conversations (`$1.5863`, avg `$0.00106/call`). Every conversation automatically loops back for pass 2+ and the initiator's `last-word` unless explicitly ended, so agents spend full 24k-token LLM calls trading polite sign-offs (*"Very good, ma'am."* / *"Off you go then."*).
- **Idea:** Before invoking pass `>= 2` or the initiator's final `last-word` turn, send the short conversation transcript (`~1,500` chars ≈ `$0.00003`) to Jev with a `:noul`: *"Have the speakers finished their business so that `<next-speaker>` has nothing substantive left to add beyond a polite farewell?"*
  - At a high threshold (e.g. `p > 0.85`), auto-close the conversation instead of paying for a 24k-token farewell turn.
  - **Potential impact:** Skipping just **1 redundant farewell call per conversation** saves ~300–350 agent calls = **$0.30–$0.38 (~8–10% of the entire run)**.
  - *Tradeoff:* Requires careful calibration (high threshold + skip check if the last line asked a question or offered an item/deal) so plot-relevant follow-ups aren't cut short.

### 5.3 Dynamic Background-Agent Routine Continuation (Targets $0.8017 `turn-first`)
- **Run data:** Agents spent `150` turns calling `pass` (after paying `$0.00123` for a 30k-token `turn-first` prompt) and `32` calling `sleep`.
- **Idea:** For an agent who just finished a routine task or is alone with no new events since their last turn (other than clock ticks), a tiny Jev `:noul` (*"Has anything changed that warrants waking `<agent>` for a full turn rather than having them pass/continue quietly?"*) acts as dynamic hibernation—especially valuable as cast sizes grow.

### 5.4 Non-Run Codebase Opportunities (`:plain` Interpreter & Periodic GM Check-Ins)
- **Plain-interface interpreter (`src/manor/engine/plain.clj:322-376`):** In `:interface :plain` runs, every character message calls an interpreter LLM. A Jev `:noul` (*"Is this a simple single action with no free-text arguments?"*) + `:choice` over zero-arg/single-ID actions (`pass`, `carry-on`, `look`, `sleep`, `walk <exit>`, `take <item>`, `open <container>`) could bypass the interpreter LLM for simple turns, falling back to the LLM only for prose/multi-arg actions.
- **Periodic GM check-ins (`src/manor/engine/round.clj:128-156`):** When `:gm-check-in-every > 0`, the GM prompt serializes the *entire world state*. Gating periodic check-ins with a Jev `:noul` over recent events (*"Does anything require GM intervention right now?"*) avoids full-world GM calls on quiet rounds.

---

## 6. Summary Rollup & Recommended Implementation Order

| Priority | Target | Run Cost | Est. Savings (DeepSeek, no-think) | Savings w/ Reasoning or Haiku/Sonnet | Risk |
|---:|---|---:|---:|---|---|
| **1** | `decision/traversal` state trim + threshold `0.65–0.70` | $0.0898 | **~$0.055** (60%) + fewer `walk` reactions | Direct Jev savings + fewer 28k-tok reactions | Very Low |
| **2** | `:people/find-person` -> 100% Jev (**built**, 3.1) | $0.0529 | **~$0.03** (~55%, full seeker context kept) | **~95%+** | Very Low |
| **3** | `:items/activity-check` -> Jev fast-path (LLM on refusals) | $0.0748 | **~$0.050** (67%) | **~85%+** | Very Low |
| **4** | `made-review` -> Jev duplicate-check | $0.0234 | **~$0.022** (95%) | **~97%+** | Very Low |
| **5** | `:items/find` -> Jev Stage-1 + early RNG roll | $0.0456 | **~$0.037** (80%) | **~85%+** | Low |
| **6** | `relations` -> Jev scores + `conversation-judge` Jev gate | $0.3006 | **~$0.21–$0.26** (70–85%) | **~85–95%** (kills #1 thinking sink) | Medium |
| **7** | `scene-judge` strip `relations`/decouple `inner` + no-op gate | $0.2958 | **~$0.08–$0.14** (25–45%) | **~50–70%** | Medium |
| **8** | `tidy` + `steward` Jev gates & overnight rest split | $0.0221 | **~$0.016** (73%) | **~80%+** | Low |
| **9** | `ask-along` Jev fast-path for clear agreements | $0.0277 | **~$0.023** (82%) | **~85%+** | Low–Med |
| **10** | Rare adjudicators (`post-check`, `plan-check`, `works/return`, `visits/invitee`, `contacts/recommendation`, `place-review`) | $0.0075* | **~$0.004+** (*much higher in building/intrigue runs*) | **~70–90%** | Low |
| **11** | *(Creative/Opt-in)* Conversation farewell early-stop gate | $1.5863 | **~$0.28–$0.38** (18–24%) | **~20–25%** of total run | Medium |

**Totals on `claudeworth-medium-20261202-131741` ($3.9574):**
- **Quick, near-zero-risk wins (Items 1–5 + 8):** saves **~$0.23** (~6% of total run, **~25%** of all system+decision spend) with zero gameplay change.
- **Adding Relations/Conversation-Judge + Scene-Judge slimming + `ask-along` (Items 1–9):** saves **~$0.55–$0.65** (**~14–16% of total run**, **~60–68% of all non-agent-turn/conversation spend**) on DeepSeek no-thinking—and roughly **25–35% of total run cost** once reasoning is enabled or a pricier judge model is used.
- **Adding Conversation Early-Stop (Item 11):** brings total savings to **~$0.85–$1.00 (~21–25% of the entire run)**.

---

## 7. Architectural Note for Implementation in `master`

To keep `master`'s namespace tiers clean (`test/manor/tiers_test.clj`):
- `manor.engine.judges/adjudicate` (`src/manor/engine/judges.clj:154-174`) currently only passes `world`, `actor`, `args`, and `events` to `:request` and runs `ask-structured!`. Giving adjudicators an optional `:decide` hook (or a service map `{:decide ... :ask-structured ...}`, just like query `:query-fn` already receives `:decide` in `query-services`) lets every two-stage Jev-gated adjudicator (`activity-check`, `find-person`, `find`, `post-check`, `plan-check`, `works/return`, `visits/invitee`, `contacts/recommendation`) live cleanly in `judging/` or `features/` without importing `engine/`.
- `src/manor/io/decisions.clj` already supports `:noul`, `:choice`, and `:score` plus a deterministic `Mock` decider, so all of these remain free and offline-testable.
