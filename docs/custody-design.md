# Custody: one rule for what moves together

**Status:** agreed design, from the user's brief and answers of 2026-11-10 (section 9). Each
phase in section 8 has its own status; update it as work lands.

Read `AGENTS.md` first, then `src/manor/mechanics/custody.clj` (`following.clj` before phase 1), "The held fixed thing" (5.3) of
`docs/works-away-design.md`, decision 13 of `docs/fixtures-design.md`, and sections 4.6 and 13 of
`docs/archived/physical-status-design.md`. `docs/containers-as-stores-design.md` (another branch) touches
the same views and judge scenes; section 7 says where the two meet.

## 1. Why

Four mechanics answer the question "what goes with this person when they move", each its own way:

| Case | Today |
|---|---|
| a carried thing | `:holder` on the item; its place is its holder's, with no events |
| a follower | `:following` on the agent; `following/along` adds a move event per follower to `walk` and `travel` |
| a fixed thing being taken away | a work's `:loaded` status puts `:holder` on a fixed item, and wrappers in `works.clj` refuse `give`, `put-in` and `take` for it |
| furniture moved to another room | a work of kind `move`: `plan-work`, `order-work`, `accept-work`, `do-work` |

And four cases have no answer at all, each deferred as a mechanic of its own: carrying or dragging
a person, a dead body that can be moved (planned as "bodies as items"), arrests, and vehicles.
Built separately they would multiply: a follower who is carrying a body, a constable with a
prisoner riding in a cart, a vehicle as a container that holds agents.

## 2. The idea

**Anything, a thing or a person, may be in one person's custody, and whatever is in a person's
custody goes where they go.** Call that person the *custodian*, and a custodian with everything
in their custody, and in the custody of those people in turn, a *party*.

| Case | As custody |
|---|---|
| carrying a watch | the watch is in your custody (as now) |
| following Lady C | you put yourself in her custody, and may leave it |
| hauling a wardrobe | the wardrobe is in your custody; getting it there was a judged act |
| a wheelbarrow and a wardrobe | both in your custody; the judge of the act sees the barrow and weighs it |
| arresting Hale | Hale is in your custody and may not leave it |
| carrying a body, or someone unconscious | the same, and they needn't be able to walk |
| a motor car with three passengers (later) | the car is in the driver's custody; how the passengers are attached is left open (2.1) |

**Nothing here is modelled as a thing inside a thing.** Containers (`:in`) stay as they are and
are the containers branch's subject; a cart may be a container for goods and also be in its
driver's custody.

The word "custody" is for code and these documents. Agents never read it (section 6).

### 2.1 Left open for vehicles

Vehicles don't exist yet. Two things are kept open for them (the user, 2026-11-10):

- **A custodian may one day be a thing.** Agents will try to "get in" a motor car, and letting a
  person follow, or be taken by, a vehicle is a reasonable answer. So the custodian is stored as
  an id, and the code that walks a party doesn't assume every custodian is a person; for now the
  checks allow only people.
- **If that isn't allowed, the attempt is redirected,** with a reason that says what to do
  instead (follow the driver), never just refused.

## 3. The model

### 3.1 Data: one key

Items have `:holder` today and people have `:following`. Both mean "this goes where that person
goes", so they become **one key, `:custodian`, on items and on people alike**, holding an id:

```clojure
;; items: exactly one of :place, :custodian or :in
{:id "pocket-watch" :custodian "hale"}
{:id "wardrobe" :fixed? true :custodian "james"}

;; people: :location as now, and optionally
{:id "nellie" :location "hall" :custodian "lady-c"}              ; following
{:id "hale"   :location "yard" :custodian "rudge" :taken? true}  ; taken: can't leave by himself
```

- `:holder` is renamed everywhere: the code, the tests and every world file (about 45 files,
  mechanical). `:keeper` isn't used because a `:waiting` marker already has a `:keeper` (the
  shopkeeper minding the goods), which is a different thing.
- **`:taken?`** is the one flag: on a person only, it says they didn't choose this and can't end
  it by walking off. Things have no say, so they have no flag. "Held" isn't used for people
  anywhere, in code or in what agents read: it reads as being carried in someone's hands.
- One custodian at most. Nobody may be in the custody of someone who is, directly or through
  others, in theirs (as `follow` checks now).
- **People keep their own `:location`.** An item's place is derived from its custodian, and that
  stays. A person in custody still has `:location`, and still gets their own move event when the
  party moves, as followers do today. Deriving it would mean changing `space/present`, the
  remembered sightings (`parted`), per-event visibility and perception, and the many direct
  reads of `:location`, to save a few events. The events are also what the people left behind
  see.

A new namespace, `manor.mechanics.custody`, replaces `following.clj`: `custodian`, `party`
(everyone and everything going with a person), `taken?`, and `along` (3.2).

### 3.2 Moving

`custody/along` is today's `following/along`, used by **every** mover: `walk`, `travel`, the
village's `move`, hibernation's moves, and arrivals. For each person in the mover's custody:

| The person is | They |
|---|---|
| following, and able to go | go, stopping any work, as now |
| following, and can't (asleep, unable to move, not here) | are left behind and stop following, as now |
| taken | go, whatever their state: asleep (they wake), bound, unconscious or dead |

A person in custody who is moved some other way (the operator's `place`, a visit's arrival) just
leaves the custody. Someone who is custodian of other people, or taken, doesn't hibernate.

Journeys work as now: the whole party is in transit and arrives together. **Leaving the map**
(`take-leave`): things go with their custodian, as now; followers are left behind; a taken
person goes away with them (the user, 2026-11-10: allow it, and think about what follows from
it later).

### 3.3 Things that are fixed

`:fixed?` keeps its meaning for judges and `find` (not used up, not turned into an aspect, not
absorbed, never found). What changes is that a fixed thing may be in custody. Taking it up and
setting it down are both **judged** (section 4). In between it goes where its custodian walks,
at no cost for now. It is never `give`n or `put-in`.

This is section 5.3 of works-away made general, so the `:loaded` special case goes (section 5).

### 3.4 People who are taken

Taken is not bound. A taken person speaks, acts, uses their hands and gets their turns, as far
as their physical status allows. Two things differ:

- **They can't go anywhere themselves.** `walk`, `travel` and `follow` are refused with a reason
  that says who has them and what they can do ("Constable Rudge has you in his charge: you go
  where he goes. To get away, use `act-on`").
- **They leave only by being let go or by a judged act**, theirs or someone else's.

A custodian who falls asleep still has them (the user, 2026-11-10). One who is helpless in the
sense items already use (`physical/helpless?`: dead, unconscious or unable to grasp) no longer
binds them: as anyone may `take` what a helpless person carries, a taken person may walk away
from a helpless custodian, and that ends the custody. It's a check where they walk, with no
hook on the status change.

Someone dead or unconscious can be taken like anyone else, which is how a body is carried. That
replaces "bodies as items" (physical-status section 13): the dead stay agents with
`:status :dead`, and now have a way to be moved. The dead keep what they carried, as now.

## 4. Actions

The aim is the fewest new things (the user, 2026-11-10): **one new action, no new judge effect,
no new status.**

| Action | Today | After |
|---|---|---|
| `follow`, `follow-stop` | free | unchanged |
| `take`, `give`, `put-in` | free, ordinary things | unchanged; refuse fixed things and people, pointing to `take-hold` |
| `take-hold` | — | **new**: judged; a fixed thing or a person comes into your custody |
| `put-down` | free, ordinary things | also sets down a fixed thing or lets go of a person you've taken: **judged** for those, free otherwise |
| `act-on` | judged; `moved` passes carried things between the people named | `moved` may also name a person or a fixed thing |

### 4.1 One effect: `moved`

The work judge's verdict for an immediate act already has `moved: [{item, to}]`, which puts a
carried thing in a named person's hands or down at the place. That is a change of custody.
It is widened to name a fixed thing or a person as well, and every judged act uses it:

- `take-hold` of the wardrobe that goes well: `moved [{wardrobe → james}]`
- setting it down: `moved [{wardrobe → place}]`
- Hale breaking free with `act-on`: `moved [{hale → place}]`
- Tom pulling Hale away from the constable: `moved [{hale → tom}]`

So there is no `held`, no `released`, and no escape or rescue action. A person who is `moved`
to someone is `:taken?`; one `moved` to the place is in nobody's custody.

### 4.2 `take-hold`

```
take-hold {of: ["hale"], doing: "seizing him by the collar and marching him to the door"}
take-hold {of: ["wardrobe"], with: ["wheelbarrow"], doing: "tipping it onto the barrow"}
```

Judged at once by the work judge, ending the turn, on `act-on`'s machinery (`:judge-job`, a
luck roll, one model call). The judge sees the actor, what and whom they already have, the
things and people named and everyone's physical status, and may answer everything `act-on`
may, so a struggle can leave a bruise, a dropped lamp or a scratched wardrobe.

What the judge weighs is prose, not code: a footman and a wardrobe, a maid and a piano, a
constable and a man who doesn't want to come, a body and a flight of stairs, a barrow already
in hand. A thing built into the house (the range) is refused by the judge with a reason that
points to a `remove` work.

It stays a separate action for now rather than a wider `act-on` (the user: try it, though the
direction is fewer special actions). Since it differs from `act-on` only in what `of` may name,
folding the two together later is a small change.

### 4.3 `put-down`

`put-down {item, doing?}` works on anything in your custody. For an ordinary thing it's free, as
now. For a fixed thing or a taken person it's the same judged act as 4.2 (the action's
`:kind-for` picks by what's named), so a piano can be set down badly. A follower isn't put
down: they stop with `follow-stop`, or are told to.

## 5. What it replaces

| Today | After |
|---|---|
| `following.clj` | folded into `custody.clj`; behaviour the same |
| a work's `:loaded` status, `:works/loaded`, `:works/unloaded`, `refusing-loaded`, `put-down-unloading` and the leaving and dismissal hooks (a section of `works.clj`, and section 5.3 of works-away) | an away `alter` asks only "does the worker have the target when they leave"; they got it with `take-hold` |
| the `move` kind of works | `take-hold`, `walk`, `put-down`; the kind goes |
| an `install` that fetches its target from another room without anyone moving | unchanged for now; could later require the worker to have brought it |
| "bodies as items", "dragging or carrying people", "arrests" (deferred in physical-status) | instances of taking a person |
| the activity check's "to move a fixed thing, plan a work" | "take hold of it and walk" |

Agreed by the user (2026-11-10). This reverses the last line of fixtures decision 13 ("a
separate judged move action ... set aside for now"). The chairs of the 2026-11-09 run review
(B3) were the cost of that: four tool calls and two people to move a chair. The works kinds that
change what a thing *is* (`install`, `alter`, `fabricate`, `remove`) are untouched.

## 6. Presentation

Agents and judges are shown custody in ordinary words, chosen by code from the structure
(agreed: fixed phrases). One function, `custody/shown`, gives the phrase for a link from a point
of view; the views, the move narration and the judges' scenes call it. The phrases are prompt
templates, so a setting pack can replace them.

| Link | To the person | To others |
|---|---|---|
| following | `you.following` (as now) | "with Lady Claudeworth" |
| taken, conscious | "Constable Rudge has you in his charge: you go where he goes" | "in Constable Rudge's charge" |
| taken, unconscious or dead | (nothing) | "carried by Hale" |
| custodian of a taken person | "you have Hale in your charge: he goes where you go" | "has Hale in his charge" |
| an ordinary thing | `you.carrying` (as now) | `carrying` (as now) |
| a fixed thing | listed in `you.carrying`, marked `heavy` | "moving the wardrobe" |
| a vehicle (later) | "you are driving the motor car" | "driving the motor car" |

Move lines use the same link: "Hale follows Lady Claudeworth to the hall", "Constable Rudge takes
Hale to the yard", "Tom carries Mr Finch's body to the cellar".

That is about ten fixed phrases chosen by structure (the kind of member, taken or not, conscious
or not, fixed or not), with no checks on what any model wrote. It is a function and a few
templates, not a general layer that rewrites views; a wider layer can wait until a second
feature needs one.

## 7. Edge cases, and where this meets other work

- **Taken people and turns.** A model whose character is taken may keep trying to walk. The
  refusal says what to do, and `you` shows it every turn.
- **Limits.** No coded limit on what one person can have beyond a structural cap (say four
  fixed things or people). The judge sees what the actor already has and refuses a second
  piano.
- **Conversations.** Someone taken away mid-conversation leaves it, as when anyone leaves.
- **Perception.** A taken person who can't see is still told they were moved (`w/done-to`).
- **Weight never slows anyone** for now. `physical/movement-reason` and `walks-per-turn` are
  the one place a later rule goes ("with the wardrobe you can go next door, twice a turn").
- **Vehicles, later.** A vehicle is a fixed item, with a flag, in its driver's custody; how
  passengers attach is open (2.1). Travel time can then come from the flag (code, no model call
  per journey). The car in the house (agreed in outline): members of a party who can't enter a
  place are **left behind**, with an event, as a follower who can't come is now. How such
  restrictions work, if at all, is decided when vehicles are.
- **Containers as stores.** The line between the two designs: things in things are containers,
  things and people with a person are custody. Both change `items/views.clj` (`carrying`,
  `people-here`) and the scene judge's scene (`carried`), and both touch the rule "a store must
  be fixed". The rename of `:holder` (phase 1) touches most files that branch will edit. It is
  mechanical, so whichever side lands second repeats it with a search and replace; it should
  still be agreed with that session before it's merged.
- **Item identity.** Nothing new depends on a particular item beyond what `:holder` already
  does today.

## 8. Phases

1. **The key and the namespace, no change in behaviour.** *Status: done (2026-11-10), mock-tested.*
   `:holder` and `:following` renamed to
   `:custodian` everywhere (code, tests, world files, docs); `custody.clj` in place of
   `following.clj`, with `party`, `custodian` and `along` used by every mover (which also gives
   the village's `move` its followers, a known gap); the phrases for following. The suite passes.
   *Built:* `manor.mechanics.custody` with `custodian`, `people-in-custody`, `party`
   (`{:people :things}`), `along`, `taking-along` and `with-move-along`, `follow`/`follow-stop`
   and `add-to-view`; `walk` and `travel` use `along`, and the engine wraps its built-in `move`
   with `with-move-along` in `engine/all-actions` (space.clj doesn't require custody.clj, which
   requires space). The events' leader key is now `:custodian` too (`:agent/following
   {:custodian id}`, `:agent/stopped-following {:custodian :reason}`); `:with` on move events is
   unchanged. A custodian that is an item is read as an id by `custodian` and `party`;
   `follow` still allows only people. Phrases shown to agents are unchanged. Tests:
   `test/manor/custody_test.clj` (renamed from following_test), with the village `move` and
   `party`. *Choices the design left open:* the world-file check option `:holders` of
   `items/problems` keeps its name, as it also covers a `:waiting` marker's `:for` and `:keeper`;
   hibernation's moves (`builtins/hibernation-events`), the operator's `place` and arrivals do
   **not** go through `along`: routing hibernation through it would make a hibernator stop
   following and take followers along, a change the design doesn't describe for this phase (and
   a follower present is company, so it rarely arises); section 3.2's "a custodian of other
   people doesn't hibernate" belongs with phase 2.
2. **Taking people.** *Status: built (2026-11-11), mock-tested; a short real run done (section 10).*
   `:taken?`, `take-hold` for people, `moved` widened, judged `put-down`, the
   refusals, moving the unconscious and the dead, the helpless custodian, leaving the map. Test
   bed: the burglary scenario. A short real run.
   *Built:* in `custody.clj`, `taken?` (custody of someone taken counts while they're with their
   custodian: one place or one journey), `link` (`:following`, `:taken`, `:carried`, `:body`),
   `taken-by`, `going-reason` and `refusing-taken` (walk, travel, follow, follow-stop and
   take-leave refused with `custody/refused-taken.md`), `along` taking the taken whatever their
   state (`:as` on their move event), `leaving`/`leaving-along` for `take-leave`, `shown` and
   `shown-to-others` with the phrases as templates under `resources/prompts/custody/` (narration
   through a new `narrate/render`, which reads a pack's override), `add-to-view` (`you.taken`,
   `you.in-your-charge`) and `add-to-people-here`; `with`/`charge` on people in views, `look`
   and the judges' scenes. `take-hold {of, with?, doing}` in `items/actions.clj` on act-on's
   machinery, its job marked `:custody :take`; `put-down` of a taken person judged
   (`:custody :let-go`) through `:kind-for`, which now takes `(world args)` and which `resolve`
   uses to judge only the call that ends the turn. The judge's `moved` takes people (checks:
   judged, not to themselves or the dead, no loops, at most `custody/max-taken` = 4 taken each),
   the reducer sets or clears `:custodian`/`:taken?`. The dead taken count as in play for
   custody, and arrive from journeys. Hibernation keeps the taken and anyone with people in
   their custody in play. Tests: `test/manor/taking_people_test.clj`.
   *Choices the design left open:* the phrases use the person's `:sex` for pronouns ("their"
   without one); the unconscious and the dead both read "carried by" to others, and the
   custodian is told "you are carrying Hale" / "Hale's body"; an unconscious or dead person is
   told nothing (`you.taken` only for the conscious). Someone moved apart from their custodian
   by the operator isn't taken any more (no link is shown, nor is `follow-stop` offered) and
   leaves the custody (`:apart`) when either next goes. Someone returning from elsewhere
   (`:people/returned`) comes back out of anyone's custody, and nobody is in theirs. Only the
   dead who are taken arrive from journeys; someone who died on the road doesn't.
   Getting away from a helpless custodian is `:agent/stopped-following` (`:own-way`, with
   `:taken? true`); no new event type. The judge's job gets a `:custody` line telling it what
   `moved` means for this act, since the actor's `doing` alone doesn't say. A taken person is
   refused `take-leave`; one taken off the map gets a `:people/departed` of their own (no return
   time). Hibernation's moves, the operator's `place` and arrivals still don't go through
   `along` (as in phase 1); only the hibernation check changed.
3. **Taking fixed things.** *Status: built (2026-11-11), mock-tested; two short real runs done
   (section 10).* `take-hold` and judged `put-down` for fixed items, `take`'s hint, the
   scene judge's view of the worker's party, the activity check's text. A short real run with a
   wardrobe and a barrow.
   *Built:* `take-hold`'s `of` accepts fixed things standing here, not stores (and one a helpless
   person has); they go under the act's `:items` with `with` and under `:holding`, the people
   under `:people`. The judge's `moved` may name a fixed thing in the job's `:holding` (set only by
   `take-hold` and `put-down`, so a fixed thing used in `with` isn't moved) or one a judged person
   has, never a store, to the actor or `"place"` only;
   `judges/custody-take.md` and `scene.md` tell it to weigh the person, the thing, what they
   already have and any aid, and to refuse something built in, pointing to a `remove` work.
   `put-down` of a fixed thing in your custody is judged (`:kind-for`, job `:custody :let-go`,
   `custody/setting-down.md`) and it stays `:fixed?` where it's set down. `give` and `put-in`
   refuse it (`custody/fixed-carried.md`); `take` refuses any fixed thing, even from a helpless
   person, and works' `fixed-hint` now names `take-hold` (`custody/fixed-hint.md`) unless a work
   is open on it. Views: `you.carrying` marks it `heavy: true`; others see `moving: ["moving the
   wardrobe (wardrobe)"]` (`custody/moving`, `custody/moving.md`; while the person is helpless,
   when anyone may take hold of it, "with the wardrobe (wardrobe) beside them",
   `custody/beside.md`) on the person in `people-here`, `look` and
   judges' scenes, and not in their `carrying`; the judge's `Carrying` line says "fixed: they are
   moving it" and an act's `carrying` marks it `fixed`. `custody/max-taken` (4) now caps people
   taken and fixed things together, checked before judging and on the verdict. Someone moving a
   fixed thing doesn't hibernate. The activity check, rules (`works.md`) and tool docs (`take`,
   `take-hold`, `put-down`, `give`, `put-in`, `spend-time`) say to take hold and walk. Tests:
   `test/manor/taking_fixed_things_test.clj`.
   *Choices the design left open:* a fixed thing can be taken hold of only when it stands at the
   place itself (not inside anything). Setting down a thing loaded for a work (`:loaded`) stayed
   free until phase 4 removed `:loaded`; the works `move` kind stayed until phase 4. The
   world-file checks needed no change: a fixed thing may already give `:custodian` instead of
   `:place`. The scene judge's work scene (`work/scene`) was not changed: the worker's fixed
   things already appear in `carried` (as `carried-things`), now marked `fixed`. The act's
   narration reads "Will acts: ..." when only things are named.
4. **Works.** *Status: built (2026-11-11), mock-tested; no real run.* Remove `:loaded` and its wrappers and the `move` kind; update the works judge, the
   prompts and the three design documents.
   *Built:* the works kinds are `install`, `fabricate`, `alter` and `remove`: `plan-work` has no
   `to` (a stray one is dropped as an unknown key) and refuses `kind "move"` through its enum;
   the record, where-text, outcome, reducer, narration, view result and the works judge's input
   have no destination. The works judge's template (`judges/works.md`) says moving a thing is not
   a work, whatever kind it's asked as, and to refuse a request that is only a move, pointing to
   `take-hold`; the scene judge's `scene-work.md` and `custody-take.md` no longer mention moves or
   loading. `:loaded`, `:works/loaded`, `:works/load-failed`, `:works/unloaded`, `loaded?`,
   `as-held`, `loading?`, `loading-events`, `loaded-work-of`, `refusing-loaded`, the
   `put-down` wrapper (`unloading-put-down`), `item-actions`, `left-behind-events` and the
   `send-away` wrapper are gone; `work-order(s)` read the record as stored. An away alter stays
   `:accepted` until its worker leaves; `works/has-target?` asks whether the target's
   `:custodian` is the worker, and `works/going-works` takes an accepted alter away only then
   (a fabricate as before). `do-work` refuses any accepted work done away with the next step;
   `works/away-next` reads "take hold of the Kitchen chairs with take-hold {of:
   ["kitchen-chairs"]} in the Drawing room (drawing-room); then take-leave with a return time on
   or after …", and "you have the Kitchen chairs; take-leave …" once they have them. A returned
   thing's `next` says to take hold of it and walk, or plan an install. The place reviewer's due
   places drop a move's `:to`. Rules (`works.md`), tool docs (`plan-work`, `do-work`,
   `take-leave`) and the docs say the same. Tests: `works_test` (the piano and cabinet works are
   removals now; the chairs taken hold of, the next lines, leaving, an alter away without its thing,
   the run that takes hold with the mock scene judge, leaves and comes back, and replay),
   `descriptions_test` (a targeted install from another room for the two reviewed places).
   *Choices the design left open:* the `next` line names `take` instead of `take-hold` for an
   alter's thing that isn't fixed (any thing in the worker's custody goes with them). Someone
   dismissed, or leaving with no return time, now simply takes no work away: what they have goes
   with them as anything carried does (before, a loaded thing was set down first); the work stays
   accepted. The judge's `phases` for an alter away are as usual (no loading phase), though none
   of it is done here. Old runs with `:loaded` works or `move` works aren't kept compatible.
5. **Vehicles.** Not planned here.

## 9. Decisions (the user's, 2026-11-10)

1. Nothing is modelled as a thing inside a thing beyond today's containers. Whether a person may
   be in a vehicle's custody is left open; an attempt that isn't allowed is redirected (2.1).
2. One shared key for items and people, not two with the same meaning (3.1).
3. "Held" isn't used for people (3.1).
4. Fewer special actions and effects: no `let-go`, no `released` (section 4).
5. `take-hold` is tried as a separate action for now (4.2).
6. Setting a fixed thing down is judged (4.3).
7. A sleeping custodian still has the people they've taken (3.4).
8. A taken person may be taken off the map; the consequences are a follow-up (3.2).
9. The works `move` kind and `:loaded` go (section 5).
10. Fixed phrases for presentation (section 6).
11. No vehicle in a house: agreed in outline, settled when vehicles are (section 7).

12. The key is `:custodian` (3.1). A new flag (`:taken?`) is fine: what's to be kept few is
    actions and fields.
13. Letting go of a taken person is judged, like setting down a fixed thing (4.3). A short cut
    can come later if it proves tedious or costly; rules stay general where they can.
14. A helpless custodian no longer binds a taken person, as with `take` from a helpless person
    (3.4).
15. The rename is coordinated with the containers session before it merges (section 7).

### Agreed with the containers session (2026-11-10)

- Whichever branch merges to master second redoes the `:holder` → `:custodian` rename on its
  side. Neither merges without the user's say-so.
- In `views/add-to-view` and `work/scene`, custody phase 1 changes only the renamed key; the
  containers branch changes only the container entries.
- A fixed thing in custody is still never absorbed (`items/absorbable?`).
- The containers branch removes the rule that a store must be fixed; custody adds no code that
  relies on it.
- The containers branch's tidy judge asks where a carried container is; custody keeps
  `items/outermost` and the custodian's location as the answer, and says so if that changes.
- `:owner` is untouched by custody.

## 10. Still open

Nothing blocks phase 1. Follow-ups: what becomes of a person taken off the map (decision 8);
whether `take-hold` folds into `act-on` (decision 5); vehicles (2.1): `custody/party` walks
custody only through people, so a driver's party includes the car but not people in the car's
custody; settle that with how passengers attach. Phase 2 kept hibernation, the operator's `place`
and arrivals out of `along`, adding only "a custodian of other people, or someone taken, doesn't
hibernate".

Left open by phase 2:
- **Taken off the map** (decision 8): someone taken away with `take-leave` is `:away` with no
  return, like anyone gone; whether they can be sent for, invited or come back on their own, what
  their visit and post become, and whether the leaver's return brings them, aren't settled. A
  body (someone dead) is left behind rather than taken off.
- **Taken people in conversations:** `converse` and speaking turns don't look at custody; a
  taken person still talks, and is taken out of a conversation only as anyone who leaves.
- **Hiding and finding a body** (the rest of "bodies as items") aren't built: `find-person`
  finds the living only.
- **Real run of phase 2, done** (2026-11-11, burglary, 6 rounds, $0.10,
  `old-test-runs/custody-phase2-burglary-take-hold`): Will took hold of Slade, bound him with
  `act-on`, walked him from the dining room to the potting shed ("Will takes Slade from Dining
  room to Potting shed") and handed him over with a judged `put-down`; Slade's two attempts to
  break free were `act-on`, and the judge kept him "in his charge". No rejected `take-hold` or
  `put-down`. Seen: the judge once gave `moved` a place id for `to` and was corrected by the
  check; an agent with a bound person in their charge has no way to hand them to another person
  except `put-down` and the other's `take-hold`.

Left open by phase 3:
- **Furniture taken off the map:** someone who `take-leave`s with a fixed thing in their custody
  takes it with them (things go with their custodian, 3.2). Since phase 4 nothing is set down on
  leaving: that includes an away alter's thing taken by a worker who is dismissed or leaves with
  no return time (the work stays accepted). Whether a fixed thing is set down, or the leaving
  refused, is still open.
- **Stores** can't be taken hold of (code refuses them, as works do), since a moved store would
  keep its `:serves`.
- **Real runs of phase 3, done** (2026-11-11, Ashby Lodge with a wardrobe in the hall and a
  barrow at the gate, 5 rounds each). In the first ($0.04,
  `old-test-runs/custody-phase3-lodge-wardrobe-1-judge-refused-fixed`) the judge read the mark
  `fixed` as "fastened to the house" and refused the wardrobe twice, a barrow and a second pair
  of hands notwithstanding; the household sent for a labourer, and the works judge rightly
  refused an `install` that was only a move. `judges/custody-take.md` now says what `fixed`
  means (too big to pick up, usually free-standing). In the second ($0.04,
  `old-test-runs/custody-phase3-lodge-wardrobe-2-moved`) the mistress took hold of it with the
  cook helping, walked it to the maid's room and set it down with a judged `put-down`. Seen: a
  helper's own `take-hold` of the same thing is refused ("Mrs Ashby is moving the Oak
  wardrobe"), so help is only what the first person's `doing` says; nobody used the barrow in
  `with`.
