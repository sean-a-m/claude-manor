# E. Job flow and uncovering: audit (read-only)

judges.clj refs are `git show HEAD:src/manor/engine/judges.clj`; round.clj refs are HEAD too.

## 1. The two paths to the scene judge

(a) Job ending in a later round
- Thread: the round thread. `round.clj:170` "Run one full round on the calling thread"; `round.clj:174-187` computes `ending` under the lock (`item-work/ending-jobs` before releases), then `round.clj:189-190` `(work/run-tidy! run) (work/finish-jobs! run ending)` outside the lock.
- `work.clj:55-62`: per batch `world @(:world run)` (pre-batch snapshot), `batch (independent-prefix #(item-work/job-scope world (:job %)) works)`, `results (mapv #(future (job-result run world %)) batch)`, then `(doseq ... (finish-job! run work @result))` in due/id order on the round thread.
- In the futures: `job-result` (`work.clj:14-21`) → `judges/ask-judge` (HEAD judges.clj:114-136) → `ask-structured!` with `:defer-records? true` (judges.clj:128) so `record-usage!`/`record-call!` become thunks in `:records` (judges.clj:56-60, 96).
- On the round thread, `finish-job!` (`work.clj:31-40`), in order: `(doseq [record! records] (record!))` (32) → `run/emit!` of `work-ended` or `result-events` built on the LIVE world (33-36) → `update-work-relations!` (37-38, makes its own decide! call) → `:after-job` hooks (39-40).
- Uncovered call point: inside `job-result`, after the `:dropped`/`(zero? minutes)` short-circuits (19-20) and before `ask-judge` (21); it is already outside the world lock (futures never take it).
- Uncovered events: returned from `job-result`, emitted in `finish-job!` after the records loop (32) and before the ending emit at 34. Their records (decide usage/log) should run first, ahead of the judge's records.

(b) Immediate judged action: `resolve-judged!` (`resolve.clj:62-87`), reached from `apply-action!` (125-126) for a `:judge-job` action that ends the turn: `act-on`, `take-hold`, judged `put-down` (`item_actions.clj:320, 410, 473`).
- 67 `a/check` on live world → 69 `stop-interrupted!` → 70 `world @(:world run)` (no lock) → 71 `{:keys [job work]} ((:judge-job action) world actor args)` → 72 `judges/ask-judge ...` (outside lock, records deferred) → 74 `(locking (:world run) (doseq [record! (:records result)] (record!)) ... before (count @(:events run)) ... (run/emit! run ... ((:on-result action) ...)))` → 84-86 relations and `check-events-knowledge!` on `emitted`.
- Uncovered call point: between 71 and 72 (after `job`/`work` exist, before `ask-judge`), outside the lock.
- Uncovered events: inside the `locking` at 74, after replaying the uncovered records and before `before` is counted (77), so they precede `:on-result`'s events and stay out of the reply's `:events` and `emitted`. They're `:visible-to :gm` and not words or reading (`knowledge-judge/speech`, `reading?`), so `check-events-knowledge!` would ignore them either way.
- Path (b) is sequential: a simultaneous group's finals are resolved later on the round thread (`round.clj:63-73`), and only queries are applied while called. A group of one calls `resolve!` directly (`round.clj:56`).
- `spend-time`/`work-on` don't go through (b). They emit `:item/work-begun` (`item_actions.clj:220-233`) and end through (a). Works' `do-work` does too (`features/works.clj:892`).

## 2. `job-result`'s return and `decide!` in a future
- Shapes: `{:ended :retired}` (19) or `{:ended :no-time}` (20), else `ask-judge`'s map: `{:verdict v :records [thunks]}` or `{:failure reason :records [...]}` (judges.clj:88-96; `:messages` dissoc'd at 136). `finish-job!` destructures `{:keys [ended records]}` and passes the whole `result` to `item-work/result-events` (which reads `:verdict`/`:failure`, `core/items/work.clj:264-273`) and to hooks.
- Carrying extra events: add a key, e.g. `:uncovered {:records [...] :rolls [...]}` or `:before-events [...]`. `finish-job!` runs `(:records uncovered)`, emits its events, then continues as now. Hooks get `result` too (40); an extra key is harmless.
- Prefer building the `:knowledge/learned` events again on the live world in `finish-job!`, filtering with `knows?`/`revision` the way `apply-answers` does (`judging/knowledge.clj:317-323`), over emitting the snapshot-built ones as they are. `emit!`'s `due-learned` (`run.clj:59-63`) may already have taught the subject.
- `models/decide!` (`models.clj:105-135`) is thread-safe, but it EMITS: 124 reads `@(:world run)` (round and clock for the log day), 132 `(record-usage! run who request response)`, which is `run/emit!` of an `:llm/usage` event (`models.clj:43-44`), and 133-134 `(locking (:last-calls run) (store/append-llm! ...))`. emit! takes the world lock (`run.clj:58`), so nothing is corrupted. But usage events and log entries would land in whatever order the futures finish, and they bump `:seq` mid-batch. That breaks "must not emit" and the ordering `ask-structured!`'s `:defer-records?` exists to keep (`work.clj:15-16` docstring).
- decide! is already called from futures today: composed queries via `query-services :decide` (`resolve.clj:191-193`) inside simultaneous turns (`round.clj:61`). So it's safe; the problem is order, not safety.
- Needed: a deferring form of decide!, e.g. an opt or a sibling that returns `{:response r :records [#(record-usage! ...) #(append-llm! ...)]}`. Can't tell from reading whether the llm-log day should come from the call-time or the record-time world; it's the same round either way.
- decide! throws on failure (doc, 112-114). Catch it in the future and return a deferred `knowledge-judge/failed` event (`judging/knowledge.clj:343-347`). Check `run/cost-reached?` (`run.clj:94-96`) before calling.

## 3. A world in which the worker knows the uncovered subjects
- Reducer: `(defmethod w/apply-event :knowledge/learned [world {{:keys [agent subject revision]} :data}] (assoc-in world [:known agent subject] revision))` (`knowledge.clj:74-75`). `knows?` compares `[:known agent subject]` with `(revision world subject)` (37-42). So `(reduce w/apply-event snapshot learned-evs)` is enough.
- Use `w/apply-event`, not `w/apply-stamped`: `(defn apply-stamped [world event] (-> world (assoc :seq (:id event)) (apply-event event)))` (`world.clj:65-66`), and an unstamped event has no `:id`, so `:seq` would become nil. `apply-event` leaves `:seq` alone, so `act-job` ids (`(inc (:seq world))`, `core/items/work.clj:221-228`) and `[:judge id]` luck rolls are unchanged.
- Precedent: `(reduce w/apply-event world events)` in `test/manor/appointments_test.clj:249` and `arrival_belongings_test.clj:286`; `(w/apply-event (e/world run) {...})` in `appointments_test.clj:245`.
- Caveats:
  - (i) `judged-things` is computed by the caller from `world` (`work.clj:21`, `resolve.clj:72`), so pass the updated world there as well as to `ask-judge`.
  - (ii) Today `item-work/scene`/`judged-things` (`core/items/work.clj:91-135`) don't filter by knowledge at all (no `knowledge`/`world-for` reference there or in `judging/scene.clj`). The "worker knows them" world only matters once design decision 7 (filtering) is built.
  - (iii) `ask-judge` also reads `(run/events run)` live for recent lines (judges.clj:125-126). That's unchanged.

## 4. The `:uncovered` calibration shape
- Case keys: `:id :kind :why :state :checks`. State: `{:place "<name>" :activity {:worker "<name>" :doing "<text>" :minutes n} :hidden_things [describe-subject maps]}`. The hidden_things are `describe-subject`-shaped (`:kind :name :desc :where|:connected_to`, optional `:owner :aspects`), with NO `:known_by` (unlike `card`, `judging/knowledge.clj:88-97`; `noticed-at` also uses bare `describe-subject`, 279).
- Checks: `{:subject-idx i :worker "Name" :expect :impossible|:unlikely|:unlikely-or-even|:mid-or-high|:high|:low}` (`knowledge_cases.edn:9`; eval 66-78 also accepts `:unlikely-or-even`, `:low`).
- One full case (`knowledge_cases.edn:357-368`):
```
{:id :act-searching-person-body :kind :uncovered
 :why "Immediate act-on frisking Father Gale's cloak & pockets -> carried hidden chalice HIGH"
 :state {:place "Library"
         :activity {:worker "Alf"
                    :doing "Seizing Father Gale by the cloak and searching his pockets and inner sleeves for concealed valuables"
                    :minutes 5}
         :hidden_things [{:kind "hidden item" :name "Chalice"
                          :desc "A small silver-gilt chalice wrapped in linen, tucked inside Father Gale's cloak."
                          :where "carried by Father Gale"}]}
 :checks [{:subject-idx 0 :worker "Alf" :expect :high}]}
```
- Questions (`knowledge_eval.clj:40-47, 53-57`): key `(keyword (str "q-" idx))`, one per check; value `{:type :score :instructions {:hidden_thing "`hidden_things[i]`" :worker worker :question question} :criteria criteria}` from `(prompts/score-template {} "decisions/knowledge/uncovered.md" {:worker worker})`. The template has 5 `- ` levels, Impossible…Certain. Production keys elsewhere are `:q0` (`judging/knowledge.clj:152`) and render with the real world, not `{}`.
- `activity` = the job's `:doing` and the worked `:minutes` (`work`'s `:minutes`). The template asks about `activity` (`doing`, `minutes`) at `place`. Acts have `:minutes 0` (`act-work`, `core/items/work.clj:230-233`), but the calibration act case sent 5. What to send for an act (0, omit, a nominal value) isn't settled by the code.

## 5. How `find` rolls
- Odds are inlined twice: `({"certain" 100 "likely" 75 "even" 50 "unlikely" 25 "impossible" 0} likelihood)` at `find.clj:450` and `494`. `find_person.clj:29` has `(def odds {...})` with the same values, and `levels` `["impossible" "unlikely" "even" "likely" "certain"]` at 24-27.
- Roll: `k [:find (inc (:seq world))]`, `roll (rng/roll world k 100)`, `yes? (< roll odds)` (`find.clj:448-450`). `rng/roll` is `(.nextInt (SplittableRandom. (long (hash [(:seed world) k]))) n)` (`rng.clj:7-12`). Odds 100 always hits and 0 never does, so an "impossible" needs no special case to fail, though the design says not to roll it at all (design 3.3).
- Event (`find.clj:451-454`): `{:type :item/search-rolled :actor actor :visible-to :gm :data {:what :place :items [ids] :likelihood :roll :roll-key k :outcome :found|:not-found}}`, then `(map #(knowledge/learned world actor [:item (:id %)]) concealed)` on a hit. No reducer.
- Narration (`find.clj:456-460`): `(str (n/who names actor) " looks for " (:what data) " and " (if found "comes on" "misses") " the hidden " (names of items) " (" likelihood ", rolled " roll ").")`.
- `find-person/level` (`find_person.clj:113-122`): `(parse-long (name (key (apply max-key val (sort-by key probabilities)))))`, falling back to `(Math/round score)` and clamped, then indexed into its own `levels`. It's reusable as is if `manor.judging.knowledge` requires `manor.judging.find-person`: same tier, and find_person requires only base and core (12-20), so there's no cycle. But it binds find-person's `levels`. `dev/knowledge_eval.clj:59-63` has a copy with `levels` as a parameter.
- Recommend moving `(most-probable-level levels answer)` and the 5-level `levels`/`odds` to base: `manor.adjudication` ("shared checked-tool-response parser") or `manor.prompts` beside `score-template` (137). Design decision 5 already wants score parsing below judging. Then point find, find-person and the eval harness at it.

## 6. Roll-key uniqueness and replay
- Replay never re-rolls: the roll is recorded in the event's data and nothing reduces it (rng.clj ns doc). So any deterministic key is replay-safe. Uniqueness is what matters, for independence.
- `[:knowledge-uncovered seq idx]` (design 3.3) is BAD in path (a): every job in a batch shares one snapshot `:seq` (`work.clj:57-59`), so two jobs' question 0 would draw the identical roll. `idx` also depends on the candidate list's order.
- Use the job id plus the subject: `[:uncovered (:id job) subject]`. Job ids are unique and deterministic: `"job-" (inc (:seq world))` at begin (`item_actions.clj:227`, `works.clj:891`), `"act-" (inc (:seq world))` (`core/items/work.clj:227`). It mirrors the luck key `[:judge (:id job)]` (`core/items/work.clj:47, 233`). The seed comes only from `(:seed world)`, so snapshot versus live doesn't matter.

## 7. Ruling a job out cheaply, before any call
- Already skipped: `:dropped` (worker retired, `core/items/work.clj:27`) and `(zero? minutes)` (`work.clj:19-20`). Don't use minutes to skip acts: they're always 0 (`act-work`).
- Nothing hidden: `(seq (:hidden world))`, the same gate as `check-conversation-knowledge!` (judges.clj:203).
- No candidates: subjects with `(knowledge/local-to? world (:place job) s)` (items: `current-place` = the place, which covers things carried by people there, `core/items.clj:696-698`; locations: the place itself or a neighbour, `core/space.clj:436-437`), `(not (knowledge/knows? world (:actor job) s))`, and `describe-subject` non-nil.
- Worker can't take it in: `(w/dead? world actor)` or `(physical/unconscious? world actor)` (`physical.clj:60-61`). A `:stopped` job can be one whose worker was knocked out or died (`ending-jobs` doc, `core/items/work.clj:38-40`), and it is still judged on the rounds before. Optionally also `occupation/asleep?`, as in `attending?` (`judging/knowledge.clj:65-72`).
- Cost cap: `run/cost-reached?`.
- Use the job's `:place` (where the work was started, `item_actions.clj:229-230`); the worker may have walked off after a stop. Whether to then ask at all can't be settled by reading.

## 8. Recommended design
1. Base (`manor.adjudication` or `manor.prompts`): `likelihood-levels`, `likelihood-odds`, `(most-probable-level levels answer)`. Rewire find, find-person and the eval harness to use them.
2. `manor.judging.knowledge` (pure):
   - `uncovered-candidates world job`: the checks in §7.
   - `uncovered-question world idx worker`: shared with the harness.
   - `uncovered-request world job work`: `{:state {:place :activity {:worker :doing :minutes} :hidden_things [describe-subject]} :questions {:q0 ..} :asked [{:question :subject :revision}]}`.
   - `uncovered-rolls world job asked answers`: level, odds, roll at key `[:uncovered job-id subject]`, skipped when impossible. Returns `:knowledge/uncovered-rolled` events `{:worker :place :job :subject :likelihood :roll :roll-key :outcome}`, `:visible-to :gm`.
   - `uncovered-learned live-world rolled-evs`: learned events filtered by knows? and revision.
   - `uncovered-mock-answers`, and a `narrate/describe :knowledge/uncovered-rolled` method.
3. `manor.engine.models`: a deferring variant of `decide!` that returns its usage and log records as thunks.
4. `manor.engine.judges`: `ask-uncovered run world job work` returns `{:records :rolled :failure-event :world world-with-learned :discovered [describe-subject]}` and never emits. `ask-judge` takes `:discovered` in `work` for the scene judge's template line.
5. `work.clj`: `job-result` calls `ask-uncovered` before `ask-judge`, using its `:world` for `judged-things` and `ask-judge`, and returns `:uncovered`. `finish-job!` runs the uncovered records, emits rolled, learned and failed events, then continues as now.
6. `resolve.clj`: `resolve-judged!` calls `ask-uncovered` between lines 71 and 72. Inside the lock it runs those records and emits those events before counting `before` (line 77).
7. Engine `mock-decide-policy`: dispatch `:kind :knowledge :mode :uncovered` to the mock answers.
