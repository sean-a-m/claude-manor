# D. The scene judge and hidden things (read-only audit, HEAD 184d8d9)

## 1. What `scene` gathers (src/manor/core/items/work.clj:91-122)
| key | source | can hold an unknown hidden thing? |
|---|---|---|
| `:place` | `space/location world place` (:110) | Only if the job's place was re-hidden after the worker left it (stopped job); a person present learns a hidden place from state (`witnesses :location` = `present`, space.clj:420; `due-learned` in `run/emit!`, run.clj:62). |
| `:between` | `between/at world place` (:111) | **Yes, a place**: a record whose other side is a hidden place. Request shows `:to` id via `between/seen-from` (scene.clj:254, between.clj:55-56 `(assoc ... :to (other-side rec place))`). Hidden fixture has no between records. |
| `:focus` | `focus-things` -> `items/in-reach` (work.clj:50-55, items.clj:796-809) | Named items were checked on the actor's projection, but `in-reach` appends `(mapcat #(cons % (within world (:id %))))`: **hidden contents of a known focus container leak**. |
| `:carried` | `carried-things`: `items/held-by actor` + `within` (:81-89); `[]` for acts | Directly held: known (`witnesses :item` = direct custodian only, items.clj:672-675). **Hidden things inside a carried container leak.** |
| `:also-here` | `(take 12 (remove ... (items/visible-at world place)))` (:114) | **Yes**: hidden items lying here (fixture: `dagger` in `library`) and in open containers. `take 12` runs before any later filter. |
| `:containers` | `items/containers-for world place` (:107; items.clj:386-398): every container here + all contents "at any depth, open or closed", plus `:serves` containers lying elsewhere | **Yes**: hidden containers, hidden contents; a `:serves` container lying in a hidden place. |
| `:people` | `space/present` + `physical/dead-at` + `judged-people` (:122) | People are not subjects. But for acts `:carrying` = `(items/held-by world id)` (:75-79) **lists hidden things judged people hold** (fixture: Father Gale's `chalice`). |
Also outside `scene`, in `judge-request` (scene.clj:232-300), all on the real world:
- `- Carrying:` line `(items/held-by world (:actor job))` (:290): worker's direct holdings, known; harmless.
- `people-json` -> `custody/shown-to-others world nil id` (:217) -> `fixed-held` names fixed things a person moves (custody.clj:61-64, 207-215): **hidden fixed thing leaks**.
- `:recent` lines: `recent/scene-lines` / `shared-lines` use `(narrate/names world)` on the real world (recent.clj:59), passed in from `ask-judge` (judges.clj:124-126 at HEAD): lines can name a hidden thing by name; the agent prompt names it with the neutral phrase (narrate.clj:213-221).
- `custody-named` (:224-230): things the act names; already validated on projection.

## 2. `judged-things` and the checker
- work.clj:124-134: `(concat [place] between focus carried also-here containers (filter :person? people))`, deduped. It calls `scene`, so **filtering `scene` filters `judged-things` too**; the engine passes it as `things` (engine/work.clj:21, resolve.clj:72).
- Checks bound to `things`: `change-problem` strays (scene.clj:346-363, "you may change only these things"); `gone-problem` `items-here` from things (:404-441); `absorption-problem` `into` among containers in things (:513-548); `made-problem` `:in` in reach (:479-503); `taken-problem` (:455-471); `redescribed-problem` place/focus (:810-829); physical/inner judged people only.
- Checks that read the real world:
  - `moved-problem` (acts) scene.clj:734-735: `carried (filter #(judged (:custodian %)) (items/all world))`; `bad-item` accepts any item a judged person holds. **A verdict can move a hidden thing not in the scene**, and the retry reply at :740-741 `(ids-or-none carried)` **lists hidden ids to the judge**.
  - `contents-problem` (:365-382) / `absorption-problem` (:533-535) use `items/within world`: with hidden contents filtered out, the reply is the generic "still holds things not shown here" (no names); the container simply can't go. Safe.
- Scene text vs judged-things: same lists, except `:between` is shown from `between/seen-from` (scene.clj:254), not from `scene`'s `:between`. So filtering `scene` alone is **not enough**: `seen-from`, `people-json` custody, `:recent`, and `moved-problem` also need it.

## 3. `world-for` vs filtering by `knows?`
`(knowledge/world-for world actor)` (knowledge.clj:121-129) reduces `conceal` over unknown hidden subjects:
items + all contents removed (items.clj:656-665); a place, its routes, its between records, its items removed, its people's `:location` dissoc'd (space.clj:403-417); `:concealed` recorded.
- Worker inside a hidden place they know: kept. Worker present in a hidden place always knows it after emit (witness). OK.
- Focus item hidden but known: kept. OK.
- People in a concealed place: not the job's place unless the worker no longer knows it (re-hidden while away, stopped job): then `:place` is `{:room? true}` and `- Place:` falls back to the id (scene.clj:281); also judged people there lose `:location`, so `judged-people` drops them. Edge case only.
- `:concealed` readers: only `narrate/concealed-names` (narrate.clj:219) and `knowledge/known-hidden` (knowledge.clj:131-136, rules.clj:60). Nothing in scene/judging reads it, so nothing breaks; if `recent` names were built from the projection it would *help*.
- Results still built on the live world (`work-done`, `made-items`, `fresh-id`, items.clj:479-486), so ids stay deterministic; projected item maps are the same values.
- Filtering by `knows?` is weaker: a non-hidden thing inside a hidden container is "known" (`knows?` is true for non-hidden subjects, knowledge.clj:36-41) and would leak; between records need a `[:location other-side]` test; `take 12` must re-run after filtering. `world-for` covers all of these by construction.
- **Recommend `world-for`**, projected once in `scene` (core may require base `manor.knowledge`).
- Cost: one `world-for` per `scene` call; `judge-request` + `judged-things` call `scene` twice. Cannot settle perf by reading; likely small.

## 4. Others present; effects on the real world
- Effects are applied by reducers to the live world (items.clj:813-820 `:item/work-done`; `acted-on` work.clj:220-246). Every id in `changes`/`gone`/`absorbed`/`redescribed`/`taken`/`made :in` must be in `things`, so filtered things can't be touched, **except act `moved`** (point 2): fix by allowing only items in the judged people's `:carrying` (from the projected scene) or by reading `items/all` from the projection.
- `made-review` (judges.clj ask-judge -> made_review.clj:44 `item-find/finder-candidates world actor`) sees hidden candidates, marked `:hidden`/`:known_to_searcher` (find.clj:69-75), on the real world; a `same` answer drops a made thing and may rewrite the summary (made_review.clj:80-89). Summary prose could then name a hidden thing. Not applied to the item itself. Flag, out of this change's scope.
- `place-review` uses `items/visible-at` on the real world (place_review.clj:119): may write a hidden thing into a place's desc. Out of scope; flag.
- Onlookers: `:item/work-done` is seen by `audience` (work.clj:156-159); narration names per viewer projection, but the `:summary` is free prose. If the worker knows a hidden thing and uses it, the summary can name it to bystanders who don't. Known-hidden things are shown to the judge unmarked; adding `knowledge/mark` (knowledge.clj:138-143) to scene JSON would need a scene.md instruction: a decision for the supervisor (Phase 2c `noticed` may be the intended answer).
- Other workers at the same place: each job is judged on its own scene; `job-scope` (work.clj:136-150) batches by place/containers/between/people, independent of knowledge. Projecting per worker is fine.

## 5. Where to add the uncovered line
scene.clj:276-296:
```clojure
{:role "user"
 :content (str "# The activity\n\n"
               "- Time: " (clock/world-label world (:round world)) "\n"          ; 278 (weather goes after this)
               (when act? "- An immediate act, a few minutes: ...\n")
               (if act? "- Actor: " "- Worker: ") (:name worker) ... "\n"
               "- Place: " (:name (space/location world (:place job)) (:place job)) "\n"
               "- Doing: " (:doing job) "\n"                                      ; 282
               (when (and act? (seq (:people job))) (str "- On: " ...))
```
Smallest spot: right after `"- Doing: " (:doing job) "\n"` (line 282), e.g.
`(when (seq uncovered) (str (prompts/render world "judges/scene-uncovered.md" {:things ...}) "\n"))`, taking `uncovered` from the `work` map (destructured at :240, `{:keys [minutes stopped-early? luck recent]}`). Pattern already used for `judges/custody-*.md` at :286-289. Template under `resources/prompts/judges/`; check `plain/`/`interpreter/` (the judge has no plain variant) and add to `docs/prompts.md`.
Note: things uncovered must also be in the projection the scene is built on (learned events applied to the snapshot first, design doc section 3.6 item 6), else the line names things the JSON lacks.

## 6. How tests inspect the request
- Build the request directly and parse its JSON (test/manor/between_test.clj:224-227):
```clojure
(defn- scene-json [request]
  (let [content (get-in request [:messages 1 :content])
        from (+ (str/index-of content "```json\n") 8)]
    (json/read-value (subs content from (str/index-of content "\n```" from)) json/keyword-keys-object-mapper)))
... request (item-judge/judge-request (:scenario run) world job {:minutes 0 :luck 50 :recent []})
```
  Same in containers_test.clj:299-304 (`re-find #"(?s)```json\n(.*)\n```"`).
- From a mock run's llm log (consumables_test.clj:257-259): `(first (filter #(= "judge" (:agent %)) (store/read-llm (:dir run))))`, then `(get-in call [:messages 1 :content])`.
- Capturing the judge ctx in a policy (immediate_act_test.clj:152-176: `(fn [ctx] (swap! seen conj ctx) {:tool :judge ...})`, then rebuild with `(judge/judge-request (:scenario run) (:world ctx) (:job ctx) ctx)`).
- Hidden fixture start: hidden_actions_test.clj:23-25 (`(e/start-run :hidden {:llm :mock :offline? true :test? true :gm :off ...})`, `@(e/place! run "tom" "library")`). Minimal assertion: job `{:id "j" :actor "tom" :items [] :doing "dusting" :place "library" :started 1 :due 2}`; `dagger` absent from `(map :id (:also_here (scene-json req)))` and from `(map :id (item-work/judged-things world job))`; present for `"mrs-ashe"` (agent ids: check the run; names are "Mrs Ashe"/"Tom"). Chalice case: act by tom on Father Gale in the priest hole needs tom to know the place; extend the fixture if needed.

## 7. Recommended change
1. `item-work/scene`: `(let [world (knowledge/world-for world (:actor job))] ...)` at the top; `judged-things` follows.
2. `judge-request`: build `between/seen-from`, `people-json` (custody `:moving`) and the `:recent` names from the same projection (`seen` = `world-for world actor`); keep clock, briefs, orders on `world`.
3. `moved-problem` (scene.clj:734): take `carried` from the projection (or from things' `:carrying`), so hidden ids are neither movable nor listed in replies.
4. Uncovered line: new `resources/prompts/judges/scene-uncovered.md`, rendered after `- Doing:` (scene.clj:282) from `(:uncovered work)`; `docs/prompts.md` row.
5. Tests on `test/fixtures/hidden.edn`: dagger absent for Tom, present for Mrs Ashe; uncovered line equals the rendered template; a hidden item in a known open container absent.
6. Decide separately (supervisor): marking known-hidden things `hidden: true` for the judge; `made-review` and `place-review` reading the real world.
