> **Phase 2 was finished on 2026-11-11** in commits 9ddfdf4 (marks), 136d943 (the tidy judge, the quick job removed) and 0e6d1a2 (cache kind, docs); what was built is in the phase 2 status of `docs/containers-as-stores-design.md`. This note is history.

# Containers as stores, phase 2: handoff (2026-11-11)

Phase 2 of `docs/containers-as-stores-design.md` (section 5): dirty marks and the tidy judge.
This is a partial start, all uncommitted, on branch `containers-as-stores-design` (base 732f075).
The engine compiles, and `containers_test` and `items_test` pass (45 tests). The full suite has
not been run on this diff.

## In the diff so far

`src/manor/mechanics/items.clj`:
- Namespace docstring: the `:items-dirty` world key, and a paragraph on marking and the tidy
  judge in place of the quick-job paragraph.
- `dirty` (public: sorted ids), `mark-dirty` (public: marks only an existing `:container`; nil is
  ignored), `clear-dirty` (private: removes the key once the set is empty, so worlds without marks
  are unchanged).
- The reducers mark, using the container the thing was in *before* the move (they read
  `(:in (item world id))` first):
  - `:item/taken`, `:item/put-down` and `:item/given` mark the source container;
  - `:item/put-in` marks both the source and `:into`;
  - `:item/added` marks its `:in` unless `(:start? data)`. `init-events` now sets
    `:start? true`, so starting items don't mark. Belongings (`belongings/arrival-events`, nested
    `:in parent`) do mark. Shop goods and deliveries are added at a place or into a holder's
    hands, never `:in`, so they don't mark.
- `remove-things` clears the marks of removed items, so a container that is gone loses its mark.
  That covers `remove-items` (post, deliveries, works `:remove`), work-done, stewarded and tidied.
- `current-place`: an item's place, or where its holder is (through `outermost` and
  `space/location-of`); nil while the holder travels. It is for grouping dirty containers by
  place, and it doesn't read `:holder` outside items.clj.
- `:items/tidied` reducer: `(reduce changed (:changes data))`, then
  `(remove-things [] (:absorbed data))`, then `(clear-dirty (:clears data))`. There is also an
  `n/describe :items/tidied` for the skipped, failed and judged cases (data keys `:place :summary
  :changes :absorbed :clears :failure :skipped?`).
- The quick job still works: `put-away-judged?`, the `:item/work-extended` reducer and its
  narration are kept, marked "goes in phase 2". Remove them in step 6.

`src/manor/mechanics/deliveries.clj`: `:deliveries/sent-up` marks the shop containers that the
sent-up goods were in, before `remove-items` takes them away.

## Paths deliberately not marked (judge-made changes)

`:item/work-done` (made `in`, gone, absorbed), `:person/acted-on` `moved` (its `moved` reducer
in items.clj; the custody branch is changing it, so leave it alone), `:item/found` (the finder's
`from`), `:items/stewarded`, and works (`works.clj` `apply-done` `:install/:move/:remove`,
`:works/loaded`). The design says works don't mark. Note that a works `:remove` sets the removed
container's contents down at its place, and a `:move` can take a thing out of a container, with
no mark.

Still to decide or check: `post/dispatched` uses `remove-items`, but only on a carried thing, so
there is no source container.

## Plan (agreed shape, not built)

1. **New namespace `manor.mechanics.items.tidy`:**
   - `due-places world` → sorted map of place → dirty container ids, grouped by
     `items/current-place` of each dirty container. Those with nil (holder travelling) wait.
   - `skip? world place dirty-ids` (C11): no container in `items/containers-at place` has a
     `stock` or `lacking`, and nothing in `items/within` a dirty one is `items/absorbable?`.
     Note that a carried container isn't in `containers-at`. Include carried dirty containers and
     those held by people at the place: use `containers-at` plus the dirty ones and their
     `within`.
   - `request world place dirty-ids events`: system message `prompts/render "judges/tidy.md"`
     (stable part first, for caching), then the user JSON `{place (id name desc aspects),
     containers (judge/containers-json place …, each dirty one with :dirty true), recent
     (find/place-history world events place n)}`. No people. The tool is `tidy`, described by
     `judges/tools/tidy.md`.
   - Schema: `[:map [:absorbed opt [:vector [:map thing into]]] [:changes opt [:vector [:map
     thing aspect value(judge/aspect-value)]]] [:summary [:string 1..max-summary]]]`.
   - `tidy-check`: decode with `a/decode-args`, refuse any change whose aspect isn't in
     `items/container-aspects` or whose thing isn't a container here, then
     `(item-judge/checked-verdict world args things containers false nil)`, with `things` = the
     containers here and all they hold. That gives C9 (`absorption-problem`), reserved keys,
     identity-bound and absorbable refusals, and unchanged stock dropped. Wrap it with
     `adjudication/answer "tidy"`.
   - `tidied world place verdict clears` → `{:type :items/tidied :visible-to :gm :data {...
     :absorbed (item-work/removal-data world verdict) :clears}}`. A skip uses `:skipped? true`
     and `:visible-to :system`. A failure has `:failure reason`, no changes, and is `:gm`.
   - `mock-tidy {:keys [world place dirty]}`: absorb the absorbable things inside dirty
     containers (whole subtrees only), stock = the container's own phrase or the joined names
     (as `judge/mock-put-away` does now), and drop `;`-separated `lacking` entries that match an
     absorbed name by whole word, on **every** container at the place (the larder case: meat in
     the safe clears "meat" from the shelves).
2. **`engine/judges.clj` `ask-tidy`:** `ask-structured! run "tidy"` with `:label "tidy judge"`,
   `:defer-records? true` and `:ctx {:role :tidy :world :place :dirty}`.
   **`engine.clj` `mock-llm`:** add `:tidy ((or (:mock-tidy scenario) tidy/mock-tidy) ctx)`.
3. **`engine/work.clj` `run-tidy!`:** places in place-id order. For each place, either skip or
   run a `future` on one snapshot; then, in place-id order, run each place's deferred
   `:records`, then emit its `:items/tidied` on the live world. This is the pattern of
   `finish-jobs!` (`job-result` / `finish-job!`). Places don't overlap because a container is at
   one place. Call it with `run/cost-reached?` checked: use `:before-call` as
   `resolve.clj:83` does, so that past the cap it fails as a failure, and the marks are then
   cleared. Alternatively, don't call at all past the cap and keep the marks; decide which.
   **`engine/round.clj` `run-round!`:** call `(work/run-tidy! run)` just before
   `work/finish-jobs!`, after the arrivals and releases. That means splitting the current
   `(work/finish-jobs! run (locking ... ending))` form: compute `ending` inside the locking as
   now, then call tidy, then `finish-jobs!`. Note that `ending-jobs` must be computed before the
   releases.
4. **Prompts:** `resources/prompts/judges/tidy.md`, written from brief item 6 / section 5 / C12
   (the steward.md and scene.md absorption paragraph are the models), and
   `judges/tools/tidy.md`.
5. **Kinds:** in `tools/cache_report.clj` `kind`, `"tidy"` becomes `:tidy`; add it to `kinds`,
   and update `cache_report_test/kinds-of-call` if it lists the fixture. The transcript groups
   calls by agent, so "tidy" shows up by itself. The panel shows usage per agent from
   `[:usage "tidy"]`, which is automatic. `dev/prompt_capture.clj` `rendered-engine`: add a
   `"tidy.md"` request.
6. **Remove the quick job:** `actions.clj` `put-in-events` becomes only the `:item/put-in`
   event (the custody branch touches this file, so keep the edit small).
   `items/work.clj` `job-outcome` `quick?` branch; `engine/work.clj` `job-result`
   `(:quick? job)`; `judge.clj` "Quick job" line in `judge-request`, `mock-put-away` and its
   use in `mock-judge`; `resources/prompts/judges/scene.md` (table row, line 9, and the "For a
   quick job" sentence, line 88); items.clj `put-away-judged?`, `:item/work-extended` and its
   narration; `tools/scene_inspect.clj:127` work-extended. `docs/items/put-in.md` promises
   nothing; leave it.
7. **Tests** (rewrite `containers_test` lines 253–259, `put-ins-merge-…`,
   `quick-store-job-…` and `ordinary-container-put-in-needs-no-judge` to tidy behaviour), plus
   new tests in a `tidy_test.clj`: brief item 11. Mock days: `palace_test` (candles and charcoal
   on the supply shelves; the shop mock appraisal gives `:consumable false`, so they won't be
   absorbed, and the skip may not apply since the shelves have stock), `lodge_test`, and
   `claudeworth` (flour into the pantry shelves). Check that `:item/work-done` is still
   produced, since lodge and palace tests assert it.
8. **Docs** (brief item 12): scenario-authoring (lines about 1339 and 1548–1569, and 1821),
   prompts.md, README-FOR-AGENTS (cache kinds, line about 262), the AGENTS.md layout,
   the design's phase 2 status, and roadmap B24.

## Useful facts

- The checked-call lifecycle and retries are in `judges/ask-structured!`. Records are deferred
  with `:defer-records?` and replayed via `(doseq [r records] (r))` before emitting. Usage
  counts toward `:max-cost` through `models/record-usage!`.
- Mock calls are dispatched on `(:role ctx)` in `engine.clj` `mock-llm`. An unknown role falls
  to the character policy.
- `find/place-history` already includes put-in, taken, put-down and added events at a place
  (the `event-place` of `:item/taken` uses `:from-place`). `:item/given` isn't in
  `history-types`.
- `judge/containers-json place containers` drops desc and marks `closed`. Add `dirty` by mapping
  over it afterwards.
