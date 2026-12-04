# Works away, fabricate and alter: design proposal

**Status:** proposal, from a discussion with the user on 2026-11-09/10. Phases 1 (the rename to
`do-work`), 2 (`alter` and `fabricate` here, `install` with a target), 3 (away) and the code of
4 (the finder's rule) built and mock-tested; the away flow has not been seen with a real model
(section 8, roadmap B20 and B21). It extends
the works of `docs/fixtures-design.md` (read that first, with its decision 13) and answers item B2
of `docs/investigations/sending-for-run-review-2026-11-09.md` (goods worked on or made off the map).

## 1. The problem

In `runs/claudeworth-small-20261109-064910` Levi Quince, an upholsterer from Ely, agreed to take two
fixed kitchen chairs to his shop to be re-stuffed, and to come back in a fortnight with them, a
carpet and a table. Nothing supports any of it:

- `take` refused the fixed chairs. He planned a works `move` to the front yard (three plans for
  the same chairs), then the finder made him a cart that nobody had seen arrive, and `spend-time`
  "loaded" the chairs onto it, which left only aspects. He left with `take-leave` and no return.
  The chairs are still in the front yard, and the promise exists only in his words.
- No work changes an existing thing (`alter` was left out of fixtures phase 2). No work makes a
  thing anywhere but where it will be fitted. Nothing is done away from the map.

The same urge shows elsewhere: agents reach for carts and barrows when what they want is to
move a load a long way (Alf's barrow was refused three times by the activity check in
`runs/claudeworth-medium-20261107-194412`), and props like a motor car or a brougham draw
agents into working out how to use them.

## 2. Principles (the user's, 2026-11-10)

1. **A few general tools, not a workflow per case.** Taking something away, changing it and
   bringing it back is one case, but making something elsewhere, or only taking something away,
   are others that would each need their own steps. Agents get a small set of general steps
   and are told the **next step** at each point, rather than being locked into one long
   single-purpose flow they must understand from the start.
2. **No vehicles now.** A cart, a barrow or a carriage is a prop the judges weigh, never a
   mechanism. If vehicles come later they're about how fast people get about (and a big load
   might slow someone down); they never become a second way goods leave the map.
3. **One worker, no coordination.** As in works.
4. **Things that are set down stay fixed.** Edge cases can come later.
5. **Agents may choose oddly; that's fine** when the result is only an extra work, not a dead
   end (an install of a chair, fabricating an organ elsewhere).

## 3. Three questions about any change

Every case so far is an answer to three separate questions:

1. **What becomes of things?** Something new comes into being, an existing thing changes, or a
   thing goes.
2. **Where is the labour done?** Here, or away (a workshop off the map).
3. **How does the result come to stand where it is?** Just set there, or fitted: hung, hinged,
   piped, built in.

Today's `install` answers all three at once ("new, here, fitted"), which is right for a pipe
organ, but not for a chandelier bought from a shop (only fitted) or a carpet woven in Ely (new,
away, then just laid). Hence the kinds below. All of them are works: planned by the works judge,
priced, paid on acceptance, the materials assumed to be got, and the outcome judged with luck.
That assumption is what separates a work from `spend-time`, which uses only what's at hand and
makes at most two small loose things: a goldsmith's sword is a work, and a sword out of the
kitchen is not.

## 4. The kinds

| Kind | Takes | Done | Result |
|---|---|---|---|
| `fabricate` (new) | nothing | here or away | a new fixed thing, at the work's place, or at the meeting place when the worker comes back |
| `alter` (new) | a thing | here or away | the same thing (same id) changed; away, it's loaded, taken, and left at the meeting place on return |
| `install` (extended) | optionally a thing anywhere in the home | here | with a target: the thing brought to the work's place and fitted there; without: made and fitted here, as now |
| `move` | a thing and a place | here | as now |
| `remove` | a thing | here | as now |

Every case so far, with these and nothing else:

| Case | Steps |
|---|---|
| Quince's chairs | `alter` (away): `do-work` here loads them; `take-leave` with a return time; back, they're at the meeting place, changed; then `move` (or `install`) them in |
| a carpet from Ely | `fabricate` (away): `take-leave`; back, it's at the meeting place; then `install` it in the parlour |
| a shop's chandelier | delivered as now; then `install` with it as target, in the dining room |
| a grand piano | delivered; `install` it, by a piano mover |
| a pipe organ | `install` with no target, as now |
| a door | `fabricate` and then `install`, or `install` with no target |
| a carpenter building a wardrobe in the yard | `fabricate` here; then `install` or `move` it |
| a dresser carted off for good | `remove`, as now |

**Install with a target** also covers what fixtures-design once wanted `alter` for: setting a
bought loose thing in place. Planned in the room where the thing belongs, it brings the thing
there from anywhere in the home as part of the job (the judge counts the distance in its time).
Movement isn't enforced (the user, 2026-11-10): the job covers the carrying, so a worker may
seem to fetch it through a locked door. Keep the check easy to add: the target's place is known
when the job starts, so a later "the worker must be with it" or "a path must be open" goes in
`do-work`'s reason in one place.

**Fabricate or install with no target.** They overlap, and both are fine. The works judge
steers without refusing: for something built where it stands (an organ) a `fabricate` plan's
summary says one install here with no target does it in one work; and it plans the whole
thing asked for, treating a part (a door, a mantelpiece) as a work only when it's a thing in
its own right, so agents aren't drawn into making pipes and keyboards. There's no way to
combine things, so a stray part is only a lonely fixed item.

**`alter` here** changes the target's desc and aspects (see 6.3), never its name (the user,
2026-11-10: no renames; renaming a thing remains a possible later feature, not allowed now). It keeps the id, so stores, containers and order books aren't disturbed. A target that's
a store, `identity-bound?` or carried is refused, as works refuse now.

## 5. Away

### 5.1 The plan says it

The works judge decides from the request whether the work is done **away** ("at my shop in
Ely") and gives `away-days`, how long the worker needs off the map (1 to `max-away-days`). Only
`fabricate` and `alter` can be away. It's set at planning because the price and time depend on
it, and it shows in the plan's text, the offer and the view. Code checks only that it's a
boolean for those kinds and the days are in bounds.

### 5.2 One record, open throughout

*Superseded in part 2026-11-11 (docs/archived/custody-design.md section 5, phase 4):* there is no
`:loaded` status and no loading phase. An away alter stays `:accepted` until its worker leaves;
the worker gets the target into their custody with `take-hold` (or `take`, if it isn't fixed),
and at their `take-leave` with a late enough return time the work becomes `:away` if they have
it. Put down or given away, it simply isn't theirs to take. Returning is unchanged.

The work stays one record from acceptance until it's settled. Statuses after `:accepted`:

| Status | Means | Got there by |
|---|---|---|
| `:loaded` | (alter away) the worker holds the target | `do-work` here, judged with luck: they load it (a failure leaves it where it was, maybe with damage) |
| `:away` | the worker has left with the work | their `take-leave` while it's `:loaded`, or `:accepted` for a fabricate away |
| `:done` / `:failed` | settled | the worker's return, with one judged call |

Code checks it at only **two moments**:

- **Leaving.** When the worker of an away work goes with `take-leave` while it's `:loaded` and
  they still hold the target (or `:accepted`, for a fabricate), the work becomes `:away`. Their
  `take-leave` must have a return time, and it must be at least `away-days` ahead; otherwise
  it's refused with a reason ("work-3 needs 4 days at Ely: give a return time on or after
  Thursday"). If they've put the target down or given it away, nothing happens to the work: it
  goes back to `:accepted`, to be loaded again.
- **Returning.** When their return visit brings them to the meeting place, the outcome is
  judged once (6.2). The thing, changed or new, is put down **fixed at the meeting place**, as
  deliveries leave goods at the carriage sweep. The worker doesn't hold it.

In between, nothing can happen: away agents don't act. While it's away, the one-open-work rule
(fixtures decision 13) keeps other works off the target, and the target is held by an away
agent, so nobody on the map sees or touches it.

### 5.3 The held fixed thing

*Superseded 2026-11-11 by docs/archived/custody-design.md:* a fixed thing in someone's custody is now
general (custody section 3.3): taken hold of with `take-hold` and set down with a judged
`put-down`, never `give`n or `put-in`. Nothing here is special to works any more.

The one time a fixed thing is held is between loading and leaving. It follows the existing
`:custodian` rules: it goes where the worker walks or travels, and `put-down` sets it down,
still fixed, anywhere. `give` is refused for a fixed thing (keep one hand on it). Walking with
it costs nothing for now; a later rule may slow travel with something big.

### 5.4 Never coming back

A worker who never returns (dismissed elsewhere, dead, the run ending) leaves the work
`:away` for good, with the target held by them off the map. That's fixtures decision 12 (no
refunds or lapsing). Returns are capped at 7 days (`arrivals/max-return-days`), so
`max-away-days` is 7 unless that cap is raised; Quince's fortnight would be planned at 7 or
refused with the judge's reason. Most runs end within a day, so an away work mostly shows as
goods leaving cleanly, with a record and a promise.

## 6. The engine

### 6.1 Renaming `carry-out` to `do-work`

Agents say "carry the chairs out", and Quince's plan did ("carry the two kitchen chairs ...
out"). `carry-out` becomes `do-work` everywhere: the action, `docs/works/carry-out.md`, the
rules' works section, the reminder, the positions' texts, the situation for someone sent for,
the activity-check cases, the tests and the docs (15 files). Old runs aren't kept compatible.

### 6.2 The judges

- **The works judge** (`judges/works.md`, `tools/work-plan.md`): the new kinds; `away` and
  `away-days` for fabricate and alter; `item` for fabricate (as for install); for alter, `item`
  as the thing will be (its desc and aspects after the work; no name, 2026-11-10); for an install with a
  target, no `item` (it fits the target). The steering lines in section 4.
- **The scene judge** judges every phase done here as now (fabricate here makes its item at the
  place like an install; alter here applies its `item`; loading for alter away judges only the
  loading: `work.outcome` `as-planned` means loaded). *Superseded 2026-11-11 (docs/archived/custody-design.md
  phase 4): there is no loading; the worker takes the thing with `take-hold`.*
- **The return**: one checked narrow call for an away work's outcome, since there's no scene.
  It sees the plan, the worker (trade, persona), `away-days` and a luck roll keyed on the work,
  and answers `{outcome, item?}` as the scene judge's `work` entry does. A failed call counts as
  as-planned, as for works now.

### 6.3 Events and reducers

*Superseded in part 2026-11-11 (docs/archived/custody-design.md phase 4):* `:works/loaded`,
`:works/load-failed` and `:works/unloaded` are gone, with the wrappers around `give`, `put-in`,
`take` and `put-down` and the leaving and dismissal hooks that set a loaded thing down.
`:works/away`, `:works/done` and `:works/failed` stand.

- `:works/loaded`: the target held by the worker; status `:loaded`.
- `:works/unloaded`: put down or given away while loaded; status back to `:accepted`. Emitted
  by works from the item events, through an after-event hook or the item's reducers calling a
  works function (as purchases are called from works' reducers).
- `:works/away`: at the worker's `take-leave` (a visits hook, or works adding events to
  `take-leave`'s effect through a scenario hook).
- `:works/done` / `:works/failed` for away works: from the return; the thing set at the meeting
  place. An alter keeps the id and name and gets the planned or judged `item`'s desc and aspects;
  a fabricate gets a fresh id.
- Reducers stay pure: the luck roll and the return call happen before the event, in the tick.

### 6.4 Views and next steps

*Superseded in part 2026-11-11 (docs/archived/custody-design.md phase 4):* an accepted alter away reads
"take hold of the Kitchen chairs with take-hold {of: ["kitchen-chairs"]} in the Parlour
(parlour); then take-leave with a return time on or after Thursday, and bring the Kitchen chairs
back done", and once the worker has them "you have the Kitchen chairs; take-leave ...". A thing
left at the meeting place says to take hold of it and walk, or plan an install; `move` is gone.

Each open work's `next` line in the `works` view says the next step, for every status, so an
agent never needs the whole flow:

- accepted, alter away: "load the Kitchen chairs with `do-work` in the Parlour; then
  `take-leave` with a return time on or after Thursday, and bring them back done"
- loaded: "you have the Kitchen chairs; `take-leave` with a return time on or after Thursday"
- accepted, fabricate away: "`take-leave` with a return time on or after Thursday; it'll be
  left at the Front yard when you come back"
- away, to the household: "Mr Quince has them at Ely, due back about Thursday"
- done: "the Kitchen chairs, re-stuffed, are at the Front yard; `install` or `move` them in"

The household's order book shows an away work as it does an accepted one, with its due date.

### 6.5 Props: the finder

Separate from works but part of the same fix (it made Quince's cart): the finder's template
(`judges/finder.md`) says it never finds a conveyance, an animal, or anything someone would have
seen arrive (a cart, a horse, a crate of goods) unless it's listed or the searcher's own
belongings show it. Someone sent for brings what they carry; the arrival writer gives them their
belongings. A judge instruction, not a word check.

## 7. Not addressed

- Vehicles, and travel slowed by a load (principle 2).
- Moving things to places on the map outside the home (the forge, a cottage).
- Merchants by letter, without a visit (trades-design phase 3).
- Several phases and lead times for long works done here (fixtures phase 4). Until then a
  fabricate here is one phase; the scene judge can show progress in the place's aspects.
- **Renaming a thing** by a work: not allowed now (the user, 2026-11-10); a possible later
  feature. An alter changes only desc and aspects.
- **Altering the building itself** (the user, 2026-11-10: important): *built* (section 8, "Place
  alters, aspects" and "No renames; place alters' desc and detail"). Shape: `alter` with no target alters the place where it's
  planned (its doors, walls, roof, floors, windows): the judge sees the place as the thing worked
  on and gives its changed aspects and, only where the old text would be false, a new desc or
  detail (no renames); the outcome applies them through the shared redescribe and the place's
  aspect events; never away; one open work per place; the judge's "refuse the building's fabric"
  rule becomes "alter with no target". The scene judge's `redescribed` entry is never offered on
  a works job, and the place reviewer skips the place of a place alter (`:place-alter?` on
  `:works/done`).
- Several workers.

## 8. Phases

1. **Rename `carry-out` to `do-work`.** Mechanical, the full suite, nothing else.
   *Done:* the action `:do-work` (`do-work-reason`, `do-work-events`, `do-work-action` in
   `manor.features.works`), the tool doc `docs/works/do-work.md`, the rules' works section, the
   reminder, the views' `next` hints, the positions' texts, the sent-for situation, the tests and
   the docs; no change of behaviour.
2. **`alter` and `fabricate` here; `install` with a target.** The judge's kinds, checks, outcome
   events and reducers, the scene work brief, views, docs. Mock-tested with scripted verdicts:
   chairs re-stuffed here, a wardrobe made in the yard, a delivered chandelier installed in the
   dining room.
   *Done:* the kinds in `works/kinds`, the plan checks (`plan-reason`, `target-reason`), the
   works judge's template, tool, `judge/needs-item?` and mock, the outcomes (`outcome-events`,
   `apply-done`), the scene judge's `scene-work.md` and work section, where-texts, views,
   results, tool docs, the rules' line and the docs; the calendar entry says "Do work". Choices
   where the design was silent:
   - **Goods sent up may be worked on** (the supervisor, 2026-11-09): `:order-id` goods made
     every target identity-bound, so a delivered chandelier couldn't be installed. Targeted
     install, alter and move keep the id, so they may take them (`works/bound-against?`);
     removal still refuses them, and written characters and goods waiting at a shop are refused
     for every kind. `items/identity-bound?` itself is unchanged.
   - **A targeted install's thing** may lie anywhere in the home (`space/home-location?` of its
     place), not carried and not inside something; the plan records `:from`, where it lay, and the
     judge sees it as `target.from`. `do-work` is at the planned place; the only check on the
     thing is `works/work-target-reason` (exists, not carried), the place for a later "with it" or
     "a way open" rule. Carried when the job ends, the work fails (`:failure :carried`); gone,
     `:gone`. Flawed: fitted, damage through the ordinary changes, and if the judge gives
     `work.item` its name, desc and aspects too (it may lie outside the judged scene).
   - **An alter** replaces desc and aspects with the item's (no aspects given: none left),
     keeping id, name, place, owner, `:fixed?`, container and `:order-id`; a loose thing may be
     altered. (Originally it replaced the name too; no renames since 2026-11-10.)
   - **A fabricate** is one phase at the planner's place; its job works on the place, like an install.
   - **Narration:** "altering the Kitchen chairs (kitchen-chairs)" (once "…, now the Upholstered chairs", before no renames);
     "making the Oak wardrobe (oak-wardrobe), fixed in the Carriage sweep"; "fitting the Brass
     chandelier (brass-chandelier) in the Dining room, brought from the Carriage sweep" (reworded in
     phase 4). Where-texts: "On the Kitchen chairs, in place in the Drawing room (drawing-room).",
     "It is made in …", "Bringing the Brass chandelier from the Carriage sweep (carriage-sweep), to
     be fitted in the Dining room (dining-room), where it was planned."
   - **Mock judge:** a fabricate wants a carpenter ("New piece"), an alter an upholsterer (the
     thing's name kept, a new desc), both with £2 of materials; a targeted install a gas fitter, no item.
   - **For phase 3:** `outcome-events` is where an away work's return outcome would be applied
     (it takes the `work` entry, `{outcome item?}`, so the return call can feed it); `work-place`
     and `work-target-reason` are where a loaded thing (held by the worker) would be allowed.
3. **Away.** `away`/`away-days`, loading, the leaving and returning checks, the return call
   and its mock, `next` lines, the order book. A scripted day: Quince loads the chairs, leaves
   with a return time, comes back, the chairs are at the front yard re-stuffed, and Fenwick
   moves them back. Replay and privacy tests.
   *Loading and holding superseded 2026-11-11 (docs/archived/custody-design.md phase 4):* `:loaded`,
   `works/loaded?`, `loading?`, `loading-events`, `item-actions` and the put-down-on-leaving
   hooks are gone; an away alter's worker takes hold of the thing (`works/has-target?`), and
   `works/going-works` asks only that. The notes below on them are history.
   *3a done* (away plans, loading, holding, leaving; the return is 3b): the judge's `away` and
   `away-days` (`judge/away-problem`, `judge/max-away-days` = `arrivals/max-return-days`), the record's
   `:away?`, `:away-days`, `:back-at`; statuses `:loaded` and `:away` in `works/open-statuses`;
   `order-work` only to someone from elsewhere; loading (`works/loading?`, `works/loading-events`,
   `:works/loaded`, `:works/load-failed`), holding (`works/item-actions`, `:works/unloaded`), leaving
   (`works/going-works`, `works/leave-reason`, `works/away-events`, `:works/away`), the next lines
   (`works/away-next`), `agent/reminder-work-away.md`, `purchases/work-away`, docs and tests.
   Choices where the brief was silent:
   - **`works/loaded?` is derived** and applied when reading: `works/work-order` and
     `works/work-orders` return a `:loaded` work whose worker no longer holds its thing as
     `:accepted` with its phase reset (`as-held`), so nothing stays stuck however the thing moved;
     the stored record keeps `:loaded` until an event changes it.
   - **A failed load** is its own event, `:works/load-failed` (accepted again, progress 0), not
     `:works/failed`; a thing gone or carried by someone else still fails the work (`:gone`,
     `:carried`). No verdict counts as loaded.
   - **The worker's own `take`** of the loaded thing gets take's own reason (already carrying it);
     give, put-in and others' take get the loaded refusal. Unloading on leaving with no return is
     an `:item/put-down` by the worker plus `:works/unloaded`, at their place (or the work's
     planned place if travelling).
   - **A dismissed worker** gets no `:works/away` even with a loaded thing: it's put down. A fabricate
     away stays accepted when its worker leaves with no return time allowed.
   - **The earliest return** is now plus `away-days` exactly (same time of day); the refusal names
     the longest going work. `:due` is `clock/round-of` the return time, `:due-label` its
     `clock/when-label`.
   - **`do-work`** refuses a loaded work and an accepted fabricate away with the next step; an
     accepted alter away loads as described. The calendar entry reads "Work work-1, done away (about
     2 days): …" and is cancelled at `:works/away`.
   - **`works/open-work?`** counts `:accepted`, `:loaded` and `:finishing` (not `:away`), so a
     loaded worker isn't hibernated; take-leave was never held back by open work.
   - **Hooks for 3b:** the return should plug into the visit that `take-leave` scheduled (visits'
     `return-visit-events`, `:returning? true`): when that visit's guest arrives at the meeting
     place with works of theirs at `:away` (`(filter #(and (= :away (:status %)) (= guest (:worker %))) ...)`),
     judge each once (the return call) and apply it through `works/outcome-events` with a job-like
     map `{:place (:back-at wo)}`; `apply-done`'s alter/fabricate branches then need the thing
     taken from the worker's hands (`dissoc :custodian`, `:place` `:back-at`, `:fixed? true`). The
     order book's `purchases/work-settled` already settles an `:away` record.
   *3b done* (the return): `manor.features.works.return` (the return judge: `judges/works-return.md`,
   `judges/tools/work-return.md`, `return/check-answer`, `return/mock-judge`), the system
   `works/return-system` (`:works/returns`) with `works/returning-works`, `return-input`, `return-luck`,
   `return-compose`, `return-events`, `return-tick`; `apply-done` and `:works/failed` bring an away alter's
   thing back (`brought-back`); narration of the return; `works/returned-next`; docs and tests. Choices:
   - **When:** a works system after visits' tick (systems run in install order, works last), so it sees
     this round's arrivals. It settles any `:away` work whose worker is `:active` again, by their return
     visit or any other way back, whatever `:due` (back early, it settles then). The model call is in the
     system's compose step (as deliveries' couriers), so the tick is pure and replay calls nothing.
   - **The input:** `kind summary who`, `as-planned` (an alter's planned thing) or `planned-thing` (a
     fabricate's), `thing-before` (an alter's thing as it is, still unchanged when it returns),
     `worker {name is nature?}` (`is` is `worker-fitness`, as the scene judge's), `away-days`,
     `days-away` (rounds since `:works/away`, recorded as `:left`, to a tenth of a day) and `luck`
     (`rng` keyed `[:works/return id]`, also recorded on the outcome event as `:luck`).
   - **The answer:** an `item` is kept only for `flawed` (dropped otherwise); a flawed answer's bad item
     gets the retry. A failed call (no checked verdict, or the call threw) counts as as-planned.
   - **Applying:** through `outcome-events` with `{:place back-at}` and `:away? true` in the data. An
     alter's thing comes out of the worker's hands fixed at `:back-at`, changed as planned or judged, or
     unchanged when failed. If the thing has left the worker's hands by some other path, it isn't moved
     and the outcome applies where it lies (`return-place`).
   - **Views:** a settled away work whose thing still lies at `:back-at` has `next`: "the Upholstered
     chairs (kitchen-chairs): left at the Carriage sweep (carriage-sweep); plan an install or a move with
     plan-work to put it in place". The calendar entry isn't touched again (cancelled at `:works/away`).
4. **The finder's props rule**, and a short real run with the user's go-ahead, started with an
   upholsterer already sent for.
   *Done (the code):* `judges/finder.md` has the rule of 6.5: a conveyance, an animal or anything
   large someone would have seen arrive is here only if listed or in the searcher's `carrying`;
   otherwise `impossible`. The works texts built as "the <name> is …" no longer depend on the
   name's number: refusals name who acts ("someone is carrying the Kitchen chairs; …", "Hale has
   loaded the Kitchen chairs for work-1; leave the load with them") or use a colon ("the Piano:
   not here; …"; the next line "the Upholstered chairs (kitchen-chairs): left at the Carriage
   sweep …"), and narration uses participles ("moving the Piano to the Dining room", "taking away
   the Dresser (carted away)", "no Oak wardrobe made").

   *First real run (2026-11-10):* `old-test-runs/works-away-quince-first-check` (9 rounds, $0.40,
   deepseek-v4.1-flash, capped by cost). Its world is `quince-world.edn` there: claudeworth-small
   with Levi Quince as an away `:caller` and an authored visit at 08:30, standing in for a
   send-for. What it showed:
   - **Works planned by real models, first time:** Lord Claudeworth planned a range `install`
     (judged a range fitter's), a `fabricate` of stall partitions (a carpenter's) and an
     `install` of strap hinges (a blacksmith's). He sent for the trades the plans named. Carter
     took work-3 himself (`order-work` to himself on a speaking line at £9; paid the materials,
     4s) and did it with `do-work`. No errors from the new kinds or the planning judge.
   - **Quince never planned a work.** He agreed £13 5s for the lot (sofa, three chairs, a carpet
     "made and laid", "a week at it") in talk, took the Crown's chamber, laid his tools in the
     lumber room and began with `spend-time`, intending to work here, not at Ely. So nothing done
     away was tried, and the finder wasn't asked for a cart. Several thoughts weighed
     `fabricate`/`alter` and decided a conversation can't order work, and that re-stuffing is
     "mending", so `spend-time`.
   - **Seen, not fixed:** work-3's install of strap hinges was planned in the front yard though
     the doors are the stable's (the judge said so; the plan stood). Payment talk drifted from the
     works' price again (£14 agreed in talk with Carter for the range, unrelated to any plan).
   Not seen yet: loading, leaving with a return, the return judge, the finder's props rule.

   *Follow-up fixes (2026-11-10):*
   - `plan-work` is a speaking-turn tool (`works/speaking-actions`) with `:per-turn`
     `max-open-plans` (3), so a bundle (sofa, chairs, carpet) can be planned on one line;
     `talk/line-queries` now gives a line one query per permitted use of each query tool (the
     tool's `:per-turn`, 1 by default) instead of one per tool. Lines' tools are computed once
     per line, so rather than recomputing after each call, `order-work` on a line drops its
     `:available?` and is always offered: a plan made earlier on the line can be ordered there
     (its check still refuses an unknown or taken plan). Tested: two plans then an order on one line.
   - Money: a plan shows "Materials £2, labour £1: estimate £3." or, for household work,
     "Materials £2; no labour charged (household work)."; an offer, the orderer's reply and the
     `works` view show the price split ("£9: materials £2, labour £7 to you"). `order-work` to
     oneself with a `price` is refused ("ordering a work to yourself pays only its materials
     (£2); leave price out, or have the one who wants it done order it to you at your price");
     without one, unchanged.
   - The works judge (`judges/works.md`), instructions only: refuse a request that plainly
     belongs to another place than `place` (plan it there); refuse work on the building's own
     fabric (doors, walls, floors, roof, windows, a door's hinges) with `spend-time`, until
     rooms' descriptions can change, but a loose thing to be fitted later is still a thing; and
     naming rules for `item` (the name says what it is, not its condition or position; the desc
     its material and look, not its condition or surroundings; condition in aspects; each fact
     once).

   *Place alters, aspects (2026-11-10):* `alter` with no target alters the planner's place
   itself (section 7's item); desc and detail followed (below). Choices:
   - **Plan checks** (`works/plan-reason`): an alter needs no target; one open alter of the place
     per place (`works/open-place-alter`, keyed by `:place`), independent of works on the things
     in it (keyed by `:target`). Never away: the judge's `away-problem` refuses it as structure.
   - **The works judge** sees `place` (now with `detail`) as the thing worked on and answers
     `place-aspects` instead of `item` (`judge/place-alter?`; `needs-item?` no longer counts it):
     the place's whole aspect set after the work, at least one, checked by `items/aspects-problem`,
     keys kebab-cased. No `name`, by the user's decision. The "refuse the building's fabric, use
     spend-time" rule became "work on the building's own parts is an alter with no target, planned
     in that place"; "refuse what plainly belongs in another place" stays. The record keeps
     `:place-aspects` and `:place-aspects-before` (the place's aspects when planned). The mock
     gives one aspect, `work`: "newly done: <request>".
   - **do-work** is at the planned place; the job's item is the place (as an untargeted install).
     (A `works/job-targets` made for the descriptions branch's `:work-targets` hook was removed
     when that hook was dropped.)
   - **The scene judge**: the work section says "Worked on: the place itself, the Stable (stable)"
     with its aspects and "As the place will be: its aspects …"; `work.place-aspects` (optional,
     checked structurally in `items.judge/work-problem`) is the flawed result; `scene-work.md`
     says the change happens only through `work`, never the same aspects through `changes`.
   - **The outcome** (`:works/done` with `:place-alter? true`, `:place`, `:place-aspects`,
     `:removed`, `:changed`): the planned (or flawed and judged) aspects set on the place, the
     aspects it had when planned that the set leaves out removed, aspects gained since kept (so a
     side effect the scene judge wrote through `changes` in the same job, or anything after
     planning, survives). Applied through `items/place-aspects-changed`, the same `changed` path as
     the scene judge's place changes. Failed changes nothing. Narration: "Hale finishes work
     work-1: altering the Stable: on new strap hinges, swinging freely." (the changed phrases);
     where-text "On the Stable (stable) itself, where it was planned."; result "done as planned:
     the Stable (stable) altered". The order book is untouched (it names works by summary).

   *No renames; place alters' desc and detail (the user, 2026-11-10):*
   - **No renames.** An alter's `item` is `{desc aspects?}`: the works judge isn't asked for a
     name (`judges/works.md`, `tools/work-plan.md`), and one given is dropped (`judge/plan-of`,
     which keeps a name only for `judge/new-thing?`, a fabricate or an untargeted install). The
     item schemas (works judge, scene judge's `work.item`, return judge) make `name` optional;
     the works judge requires it for a new thing, and a flawed new thing whose judged item has
     none keeps the planned name (`works/judged-item`). A targeted install's flawed item changes
     desc and aspects only. `works/altered` sets the desc through `items/redescribe` and the
     aspects, keeping the name. Texts: the plan's "As it will be: <desc>", the work section's
     "- As it will be: <current name>: <desc>", "altering the Kitchen chairs (kitchen-chairs).",
     the view's "done as planned: the Kitchen chairs (kitchen-chairs) altered", the return's
     "the Kitchen chairs (kitchen-chairs), altered, left at …".
   - **Place desc and detail.** The works judge may give `place-desc` and `place-detail` for an
     alter with no target (`judges/works.md`: only when the place's text would be plainly false
     after the work; the whole text, keeping what's still true; fabric and outlook, no state;
     each fact in one place; usually left out), trimmed, blank ones dropped, kept only for a place
     alter (`judge/place-text`). The plan's text and the scene judge's work section show them.
     The scene judge's `work.place-desc`/`work.place-detail` (optional, `items.judge/work-entry`)
     replace the planned ones field by field for a flawed work (`works/judged-place-text`). The
     `:works/done` data carries `:place-desc`/`:place-detail`, and `apply-done` sets them through
     `items/redescribe {:place :desc :detail}` beside `place-aspects-changed`. `:place-alter?`
     stays, so the place reviewer skips that place.

**Not yet tested with a real model (the user, 2026-11-10):** the away flow itself: an away plan,
loading, leaving with a return time, the return judge and the thing left at the meeting place. It is
covered only by the mock tests. An away day is a game day (48 rounds at 30 minutes), so a short run
can't reach a return. A contrived 8-round scenario was tried and dropped: making it fit needed
12-hour rounds or a test-only time setting. Test it in a longer scenario, or in a deliberate test
harness, later.

## 9. Open questions

- Is the meeting place right for everything brought back, or should a work name where its
  result is left (the yard for a cart's load)? The meeting place is the simplest.
- `give` of a loaded thing: refused (5.3), or allowed with the work waiting?
- Should `alter` here be allowed on a thing not fixed (re-covering a cushion)? It's fine as a
  work, but `spend-time` might do for loose things.
