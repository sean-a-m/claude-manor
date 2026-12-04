# B. `run/emit!` call sites and knowledge-check coverage

Read at HEAD of `knowledge-jev` (uncommitted judges.clj/knowledge.clj changes ignored).
"Lock" = inside `(locking (:world run) ...)` at the call site (emit! itself always locks, run.clj:58).
"Checked" = the events reach `judges/check-events-knowledge!` (CEK) or `check-conversation-knowledge!` (CCK).
Kinds: M = movement (:agent/moved, :agent/arrived, :agent/placed, :people/returned, spawns), I = item changes,
S = speech, O = other (occupation, system markers, relations, calendar, usage).

## 1. Call sites

| file:line | fn | kinds | lock | checked? |
|---|---|---|---|---|
| run.clj:89 | record-bridge-cost! | O (:llm/usage) | caller's | no (irrelevant) |
| models.clj:43 | record-usage! | O (:llm/usage), every model call | no | no (irrelevant) |
| resolve.clj:35 | stop-interrupted! | O (:agent/freed) | caller's (yes in apply-action!, no in resolve-judged!/run-query!/run-ask!/talk) | inside apply-action!'s window only |
| resolve.clj:57 | wake-after-moves! | O (:agent/freed of hibernators) | yes (called at :137, :247) | yes, in the enclosing window |
| resolve.clj:78 | resolve-judged! | M/I/S (judged action's :on-result: work-done, acted-on, physical) | yes (:74) | CEK resolve.clj:86 |
| resolve.clj:104 | prepare-action | O (:adjudication/failed) | no | no (irrelevant) |
| resolve.clj:135 | apply-action! | M/I/S (any action effect: walk, put-down, give, take, say...) | yes (:128) | CEK resolve.clj:143 |
| resolve.clj:179 | query-services :bridge | O (:bridge/called) | no | no (irrelevant) |
| resolve.clj:236 | run-query! | O | yes (:233) | no (irrelevant) |
| resolve.clj:238 | run-query! | O (:bridge/called) | yes | no (irrelevant) |
| resolve.clj:245 | run-query! | M/I/S (query :on-result, e.g. traversal walk) | yes | CEK resolve.clj:249 |
| ask.clj:96 | resume-left-off! | O (:agent/resumed) | no | no |
| ask.clj:107 | answer! | asking's :unanswered (custody :agent/stayed-behind; O) | no | no |
| ask.clj:110 | answer! | same + :run/pause-requested | no | no |
| ask.clj:147 | run-ask! | S/O (asking's effect: :agent/asked-along etc.) | yes (:141) | CEK ask.clj:151 |
| talk.clj:183 | speaking-turn! | O (:conversation/silent) | no | no |
| talk.clj:186 | speaking-turn! | O (pause) | no | no |
| talk.clj:254 | start-conversation! | O (:conversation/started) | yes (:250) | in CCK window (talk.clj:234 via `during`) |
| talk.clj:255 | start-conversation! | S (opening line) | yes | CCK talk.clj:234 |
| talk.clj:268 | run-conversation! | O (:conversation/ended) | no | no |
| seat.clj:123,126,129,134 | activate | O (forfeit, resume, pause) | no | no |
| round.clj:73 | run-group! | O (:action/rejected) | no | no |
| round.clj:83 | run-approved-bridges! | O (:bridge/completed) | yes (:82) | no |
| round.clj:87 | run-approved-bridges! | any (act-bridge :on-result) | yes (:82) | **no** |
| round.clj:95 | composed! | O | no | no |
| round.clj:106 | run-systems! | O (:bridge/called) | no | no |
| round.clj:112 | run-systems! | M/I (system :tick: visits/tick -> :people/returned, spawns, first-arrival belongings; deliveries/tick -> parcels `items/added-events`, :people/departed; works returns; building :space/location-added) | yes (:111) | **no** |
| round.clj:131,142,146 | run-gm! | O (gm markers, calendar reviewed) | no | no (GM's own actions go via resolve! -> CEK) |
| round.clj:154 | review-calendar! | O (calendar due) | no | no |
| round.clj:173,208 | run-round! | O (round markers) | no | no |
| round.clj:177 | run-round! | M (:agent/arrived, journey waypoint; also dead :taken? carried) | yes (:174) | **no** |
| round.clj:182 | run-round! | O (:agent/freed, occupations ending) | yes | no |
| round.clj:183 | run-round! | O (physical comings-to) | yes | no |
| round.clj:185 | run-round! | M (hibernation :agent/moved + :agent/occupied, occupation.clj:78-87) | yes | **no** |
| work.clj:34 | finish-job! | I (:item/work-done/:item/work-ended; result-events: inner, physical) | no | **no** |
| work.clj:40 | finish-job! | I? (:after-job hooks, works progress) | no | **no** |
| work.clj:78 | finish-tidy! | I (:items/tidied, removals/changes; :gm) | no | **no** |
| work.clj:109 | run-steward! | O (marker) | no | no |
| work.clj:118 | run-steward! | I (:items/stewarded removals; inner; physical) | no | **no** |
| work.clj:140 | run-place-reviews! | place desc/aspects (:items/place-reviewed); item effect unsure | no | no |
| work.clj:144 | run-place-reviews! | O (marker) | no | no |
| judges.clj:154,156 | update-relations! | O (relations) | yes/no | no (irrelevant) |
| judges.clj:189,191 | check-disclosed! | :knowledge/learned, :knowledge/failed | yes/no | is the check itself |
| engine.clj:263 | emit! (public, dev/REPL) | any | no | no (dev scripts only, e.g. dev/containers_check) |
| engine.clj:284 | do-round! | O (:run/paused) | no | no |
| engine.clj:346 | operator! | M/I/O: spawn!, place! (:agent/placed), afflict!, command! (scenario :commands, e.g. visits), retire!, approve!/deny! | yes (:344) | **no** |
| engine.clj:588-610 | init (start-run) | everything initial; learned-at-start handles starting knowledge | no | no (start state) |

Windows today are disjoint: apply-action! (:129-140), resolve-judged! (:76-83), run-query! (:250 `applied`,
reactions excluded and checked through their own resolve!), run-ask! (:146-148, answers excluded). No CEK window
contains another CEK window, so per-action coverage is exactly-once. resolve-judged!'s stop-interrupted! (:71)
falls outside its window (O only).

## 2. Uncovered sites that can emit M or I

| site | cause | where a check could go outside the lock |
|---|---|---|
| round.clj:177 | journey arriving (`space/arrivals`) | after the locked block ends at round.clj:187, before `work/run-tidy!` (:189) |
| round.clj:185 | routine move (hibernation) | same point as above |
| work.clj:34,40 | job ending (+ :after-job hooks) | after `finish-job!`'s emits (work.clj:40), or after `finish-jobs!` returns (round.clj:190) |
| work.clj:78 | tidy | after `run-tidy!` (round.clj:189) |
| work.clj:118 | steward | after `run-steward!` (round.clj:191) |
| work.clj:140 | place review (item effect unsure) | after `run-place-reviews!` (round.clj:194) |
| round.clj:87 | approved act-bridge :on-result | after the `locking` in run-approved-bridges! (:88) or after the call (round.clj:192) |
| round.clj:112 | system ticks: visits arriving (:people/returned, spawn, belongings), deliveries (parcels added, departures), works returns, building | after the `locking` in run-systems! (:112) or after the call (round.clj:193) |
| engine.clj:346 | operator command (place!, spawn!, afflict!, command!) | in `operator!` after `locking` returns, still inside the submit! fn (exec thread, between rounds) |

Not M/I and safe to leave: ask.clj:96/107/110, talk.clj:183/268, seat.clj:*, resolve.clj:35/57 (:agent/freed only).

## 3. Round structure (round.clj:169-209)

All of run-round! runs on the run's single executor thread (engine.clj:247 ThreadPoolExecutor 1/1; submit!
engine.clj:338; do-round! :277). Operator commands queue on the same thread, so they land between rounds.
Order:
1. :round/started (:173).
2. One locked block (:174-188): ending-jobs decided, arrivals, releases, comings-to, hibernations.
3. `run-tidy!` (:189): model calls in futures on one snapshot; emits on round thread in place order.
4. `finish-jobs!` (:190): judge calls in futures per independent batch; emits on round thread.
5. `run-steward!` (:191): sequential calls, round thread.
6. `run-approved-bridges!` (:192), `run-systems!` (:193): round thread, emits under lock.
7. `run-place-reviews!` (:194): round thread.
8. `review-calendar!` (:195): may run a GM seat (actions via resolve! -> CEK).
9. Groups (:196-205): `run-group!` per schedule group. Groups of one: seat/activate on the round thread.
   Simultaneous groups (`:schedule :simultaneous` or custom): seat/activate in futures, concurrently
   (round.clj:60); their free actions, queries, asks and conversations apply at once from those futures; deferred
   finals resolved afterwards on the round thread (:63-74). Then a trailing pass of late agents, one at a time.
10. `maybe-run-gm!` (:206), :round/ended (:208).

One place per round: yes for the pre-turn phase. Steps 2-7 contain no CEK call and no concurrent emitter
except futures that only make model calls; a sweep over `(subvec events n0 n1)`, with n0 taken before
:173 and n1 after `run-place-reviews!` (:194), on the round thread, outside the lock, covers every
uncovered round site except operator commands. Steps 8-10 already go through CEK per action, so a
sweep over them would double-check. Per seat's turn: only sequential seats run on the round thread;
a "since X" window around a simultaneous seat (futures) would include other seats' concurrent events. A per-group
sweep after `run-group!` returns (:198) is clean for "since the group began", but overlaps the per-action CEKs.

## 4. Checking inside or just after `run/emit!`

- emit! always holds the world lock (run.clj:58), and many callers already hold it, re-entrantly (resolve.clj:74/128/233,
  ask.clj:141, talk.clj:250, round.clj:82/111/174, engine.clj:344, judges.clj:152/187). A model call there would
  block every other thread (simultaneous seats, futures) for its duration.
- Recursion: the check emits (judges.clj:189/191), and every model call emits :llm/usage (models.clj:43); a
  hook in emit! would re-enter itself.
- Ordering: callers take `(subvec @(:events run) before)` after emit! to build replies and windows (resolve.clj:80-82,
  :139, :248; ask.clj:148). Learned events made in the middle would land inside those windows and in action replies.
  Effects emitted in several emit! calls (apply-action!: effect + wakings) would be judged piecemeal.
- Replay is NOT a blocker: replay reduces the log (world.clj:68, engine.clj:639) without calling emit!; learned
  events are logged like the existing due-learned ones (run.clj:59-64).
- Workable variant: emit! records nothing new; callers drain "events since n" themselves. That is the call-site
  approach.

## 5. Recommendation

- Keep the 4 existing CEK sites (resolve.clj:86, :143, :249; ask.clj:151) and extend CEK to witnessing; their
  windows are disjoint, so actions, queries, reactions (via resolve!), answers and GM actions are covered once.
- Add one round sweep: in run-round!, `n0 = (count events)` before :173; after `run-place-reviews!` (:194) call
  CEK on `(subvec events n0)` with a system source. Covers arrivals, hibernation, tidy, jobs, steward,
  approved bridges and system ticks (visits, deliveries) once. CEK must accept a non-agent actor/source.
- Add one in `operator!` (engine.clj:343): return evs from the `locking` and call CEK on what was emitted, still
  inside submit!'s fn. Covers place!/spawn!/afflict!/command!.
- Missed: dev-only `e/emit!` (engine.clj:263); start-run init (handled by learned-at-start). Speech emitted
  in steps 2-7 would be checked only by the sweep, which is once.
- Double-checked: nothing under this set, provided the sweep window ends before review-calendar! (:195),
  whose GM actions go through resolve!. Moving the sweep later would double-check GM and agent actions.
- Delay: things witnessed in steps 2-7 are learned before turns; operator events before the next round.
- Unsettled by reading: whether :items/place-reviewed or :after-job hooks ever move a hidden item; the
  sweep covers them either way.
