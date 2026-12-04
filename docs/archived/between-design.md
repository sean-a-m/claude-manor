# Between: what lies between two places

**Status:** phases 1 (the data), 2 (seen from both places), 3 (a walk meets them) and 4
(changed by judged acts and jobs, section 10) built 2026-12-01, mock-tested on
`test/fixtures/between.edn`, phase 3's question tried on written cases (section 9); phase 5,
a first real run, done (section 11), with faults found and nothing barred in it. Of the open questions in section 6, 6.2 is decided; the rest are
proposals until the user decides them. Roadmap B31.

This is the "connection aspects" piece that `docs/archived/traversal-design.md` leaves for later
(its section 1, the empty `:connections` of phase 2, and the "plain stop" of section 12).
It comes from item 6 of `docs/investigations/intrigue-open-items.md`.

## 1. The problem

A walk now follows a path and can be stopped by a person on it. Nothing else can be in the
way: there is no door, gate, wall or moat anywhere in the data, so a place can only be kept
by someone standing in it. A locked strongroom, a gate barred at night and a door bolted
from inside can't be written or made.

## 2. What was decided

By the user, in the session that produced this plan:

- **A record of its own, named `between`.** A thing between two places belongs to neither,
  so it is stored once and addressed by its own id. A door that is forced changes in one
  place.
- **Description only, no mechanics.** A record has `:id`, `:places`, `:name`, `:desc` and
  `:aspects`, and nothing else. Code never reads whether it is shut. Whether it is an
  obstacle to a given walker is judged, as a person on the path is.
- **Sparse.** A connection has a record only when something of interest is there. A world
  with none behaves exactly as now.
- **Two-way.** No per-side differences for now.
- **Neutral.** A record need not be an obstacle. A window or a screen may be written for
  what it tells a judge about something other than walking.
- **`:places` are real place ids**, so the records for a step of a walk, and the records
  seen from a place, are a lookup.
- **Seen from both places.**
- **Routes' `:open?` is left alone.**

## 3. The data

In a world file, a top-level key beside `:locations` and `:routes`:

```edn
:between
[{:id "court-gate"
  :places ["covered-street" "palace-gate"]
  :name "Gate of the inner court"
  :desc "A gate in a wall twice a man's height."
  :aspects {:state "barred for the night"}}]
```

- `:desc` is what the thing is and doesn't change: a door, a gate, a ford.
- `:aspects` hold whatever can change about it, in the vocabulary places, items and people
  already use (`manor.core.items/Aspects`).
- In the world it lives at `[:space :between]`, a map from id to record, with `:places`
  kept sorted so a pair has one form.

What code checks, and only this:

- `:id` is unique among between records, and is not the id of a place, an item or a person,
  so that anything naming one by id is unambiguous.
- `:places` are two different places that exist.
- `:name`, `:desc` and `:aspects` fit the limits items use.

Lookups (a scan over the records, as items do; there will be tens at most):

- `(between/of world a b)`: the records between two places, in id order.
- `(between/at world place)`: the records with `place` as one of their two.

Events, each with a pure reducer: `:between/added` (at the start from the world file, and
later for one that comes to matter mid-run) and `:between/aspects-changed`. Nothing removes
one for now.

A new namespace, `manor.core.between`, in the core tier. It should require only what is
below `manor.core.space` needs, so that the views can use it without a cycle.

## 4. Phases

Each is a commit that leaves `clojure -M:lint` and `clojure -M:test` clean. Mechanics are
tested on a new small fixture world (`test/fixtures/between.edn`: a chain of three or four
places with records on some steps and not others). The household fixture is not given
records, since every existing walk test there would start asking the decision model.

1. **The data.** *Built.* The world-file key and its checks (`manor.core.worldfile/problems`), the
   start events, the reducers and the two lookups. `worldfile/export` writes the live
   records back, as it does places and routes. `docs/scenario-authoring.md` gets the
   contract. No behaviour changes. Tests: checks refuse each bad shape; replay reproduces
   the world.

2. **Seen from both places.** *Built.* An agent's view of where they are gains `:between`, each
   record as `{:id :name :desc :aspects :to}`, `:to` being the place on the other side. The
   reply to a `walk` (`manor.ruleset.actions/arrival`) shows the same. The operator's scene
   inspector shows them on a place. Someone who can't see is shown none, as with the rest of
   the place (`physical/view-by-sight`). No rules text yet: nothing agents can do differs.

3. **A walk meets them.** *Built* (section 8 has the choices, section 9 the written cases).
   - `traversal/candidates` fills `:connections`: for each step of the walk, the records
     between its two places. A record is met after the people in the place being left and
     before the people in the place being entered, so `in-order` puts a place's connections
     before its people, attached to the place entered.
   - `asks?` is true when the path holds a record, so every walk across one asks. No code
     reads the aspects to skip the call (a propped-open door and a barred one look the same
     to code). A decision call is about $0.00003 to $0.00008.
   - The decision state gives each record under the place entered: name, description,
     aspects. One `noul` per record, with its own templates under
     `resources/prompts/decisions/` (does this stop this walker from going through, given
     who they are, what they carry and who is with them). The walker's entry already holds
     what they carry, so a key is handled with no dependence on a particular item.
   - Stopped by a record, the walker stands in the place before it, with their party
     (decided, 6.2). This settles the open "stopped by a connection" of traversal 3.5.
   - Nobody reacts: this is the plain stop that traversal section 12 left room for.
     `walk`'s `:react` names nobody when the stopper is a record.
   - `:traversal/stopped` names the record instead of a person. The walker's line and the
     narration are new templates, filled from the event alone: the record's name and its
     aspects as they were. A decision model gives no reason, and there is nobody to say
     one, so the aspects are the reason the walker gets.
   - Text for all three audiences in the same commit: `docs/walk.md` and "Getting about"
     say that something on the way may stop a walk as a person may.
   - Written cases added to `dev/traversal_cases.edn` and sent to the real model (a dozen
     calls, cents): a barred gate; the same gate standing open; a locked door and a walker
     carrying its key; the same walker without it; a moat and a drawbridge; a window, which
     must not stop anyone walking by another way; an escorted prisoner at a locked door.

4. **They can be changed.** *Built* (section 10). How a door comes to be barred, unlocked or forced. A judged act
   or job done at either of a record's places lets the judge change that record's aspects,
   as it can already change the place's (`items/place-aspects-changed` is the nearest
   model). This is the largest phase and the one least worked out: it goes through
   `manor.judging.scene`, and its shape depends on question 6.5. Designed in section 10
   (option (a) of 6.5). Until it is built a record changes only by an
   operator's event, which is enough for a first real run.

5. **A real run.** Short, on `palace-court` with two or three records authored (the inner
   court's gate, a consort's inner door), someone with a reason to pass and someone holding
   a key. Needs the user's go-ahead. It could be the same run that first shows the
   reaction (traversal section 12's "A real run").

## 5. Working alongside the traversal work

At the time of writing the main checkout is on `traversal-reaction` with uncommitted
changes in `manor.judging.traversal`, `manor.ruleset.actions` and the engine. Phases 1 and
2 touch none of those files and can be built at once, in a worktree of their own under
`~/development/git-worktrees/claude-manor/`. Phase 3 changes the same functions the
reaction did, so it starts from a branch that has the reaction merged.

## 6. Open questions

Each has a recommendation; the phases assume it.

**6.1 Must the two places be joined by a walkable connection?** *Recommended: no.* A window
between a bedchamber and the garden describes two places with no way between them. Such a
record is never on a walk's path and is seen from both places like any other. Requiring a
connection would make "between" mean "on a way", which is the less neutral reading.

**6.2 Where does a walker stopped by a record stand? Decided (the user, 2026-12-01): in the
place before it.** They are stopped before they arrive in the place beyond. This differs on
purpose from a stop by a person, where the walker stands in that person's place
(traversal 3.5).

**6.3 Journeys between areas. Decided (the user, 2026-12-01) and built: traversal section
16.** `travel` checks its way as a walk does, one timed leg a call: a record on a walkable
step of the stage, or on the timed leg itself, is a candidate as on a walk, and stopped by it
the traveller stands in the place before it.

**6.4 What is the stopped walker told?** *Recommended: the record's name and aspects,* as
in phase 3. The alternative is the name alone, leaving them to `look`.

**6.5 In phase 4, how does a judge come to see a record?** Two options. (a) Every judged
act or job at one of its places shows the judge that place's records, as it shows the place
itself; agents refer to a record in their own words. (b) The agent names the record by id
(`act-on`'s or `work-on`'s `with`), and only then does the judge see it. *Recommended: (a).*
It needs no new argument and no rule about when to name one, and records are few. Its cost
is a little more text in every judgement made beside one.

**6.6 Can a judge make a record?** An agent barricades a doorway that had nothing in it.
*Recommended: not in this plan.* It is the same question as a judge making an item, and
wants phase 4's shape settled first. The `:between/added` event exists so that it can be
added without changing the data.

## 7. Not in this plan

- Per-side differences and one-way things (a door bolted from one side, a drop).
- Any structural flag such as shut or locked.
- Routes' `:open?`, unchanged.
- Getting in by a way that isn't a connection (climbing in at a window, over a wall):
  movement as the outcome of a judged act. A record with no walkable connection (6.1) is
  what such a judge would read.
- Hearing or seeing through one (item 3 of the open items).
- Sneaking past a person, and routes round an obstacle (traversal sections 4 and 5).
- Locked containers. They want the same treatment, but on items, and belong with
  concealment (`docs/investigations/concealment-and-knowledge-investigation.md`).

## 8. Choices made in building

Phase 1 (2026-12-01), where the plan was silent:

- **A record has exactly the five keys** (`worldfile/Between`, a closed map): anything else on
  one is refused, so no structural flag can slip in. `:aspects` is optional; `:desc` is not,
  as on an item. The id has an item id's form.
- **"The id of a person"** is the id an agent's name gives (`format/slug`, as spawning does);
  `gm` was reserved too while the engine spawned a GM (removed 2026-12-03). People who come during a run get ids of their own
  (`spawn/unique-id`) without looking at records, so a later arrival could share a record's id;
  nothing reads records by id yet, so this is left until something does.
- **Aspects** also refuse `stock` and `lacking`, as a place's and a person's do: a record isn't a
  container.
- **`:between/aspects-changed`** has `{:id :aspects {k phrase} :removed [k]}`, the shape of
  `items/place-aspects-changed`; a record left with no aspects has no `:aspects`, and an
  unknown id changes nothing. Both events are narrated plainly for the operator and the transcript.
- **Three helpers beyond `of` and `at`:** `all` (every record, id order), `record` (by id) and
  `other-side` (the place of a record that isn't the one given).
- **Export** writes `:between` only when the world has records, so worlds without them export as
  before; `map.edn` is rewritten when a `between` event is emitted, as for `space` events.

Phase 2 (2026-12-01):

- **Where in the view:** under `:location :here :between`, beside the place's own `:desc` and
  `:aspects`, since a record is part of what is seen of where one is. So the sightless view,
  which keeps only `:here`'s id and name, and `walk`'s reply, which shows `:here`, needed no
  change of their own; `arrival` keeps its arity.
- **`:to` is a place id only,** as `:walkable` and a journey's `:place` are; every place's name
  is in the reference section. A record's own `:name` would clash with a place name beside it.
- **`:aspects` only when a record has some,** as for a place.
- **The GM** saw every record in its default view (the GM was removed on 2026-12-03).
- **The operator's inspector** lists a place's records under "Between here and elsewhere"
  after its exits, each with its name, id, the other place linked, description and aspects;
  nothing is shown for a place with none.
- **No text for agents**, for any of the three audiences: the key's name and `:to` explain
  themselves, and nothing they can do differs.

Phase 3 (2026-12-01), where the plan was silent:

- **A record as a candidate** is `{:between id :place <the place before> :beyond <the place
  entered> :name :aspects}`: `:place` is where a walker it stops stands, so the code that moves
  a stopped walker (`ruleset.actions/stopped-events`) is the same for a person and a record.
  Its name and aspects are taken when the walk is asked about, and the event keeps those.
- **The place left has no records.** A step goes into a place, so the place left is never
  entered; records sit on the place each step enters (`:connections`). A place is listed when
  it has people or records.
- **Keys.** Among a walk's probabilities a record is `[:between id]`, a person their id
  (`traversal/candidate-key`), so a record's id can never be taken for a person's (phase 1's
  note on ids). A record's question id is `:through-<i>-<k>` beside the people's
  `:stops-<i>-<j>`; the mock ctx's `:question-of` maps both, so a test stops a walker at a record
  with `[:between id]`.
- **In the state**, a place's records are under `way_in` (`name`, `description`, `aspects`),
  and its `people` key is left out when nobody there is a candidate, as `way_in` is when there
  are no records. The record question's instructions point with a `connection` field (the
  people's say `candidate`).
- **Order and separateness:** `traversal/stoppers` partitions by place and record together, so
  each record is a stop of its own and the people of a place stay one group, and `in-order`
  puts a place's records first. A record stops on its own probability, with the same
  threshold as a person (`stops?`, over a half).
- **The question asks about the thing, not about whom it lets in.** It names it a separate
  question whether people let the walker by, so a locked door with a welcome guest beyond is
  not opened by the welcome, and a stranger at an open gate is not stopped by the gate.
- **The event** has `{:between :name :aspects :at :beyond :to :probability}` and no `:by`; it
  is done to nobody (`w/done-to` gives nothing), so only people who can see, where the walker
  stands, read it. `walk`'s `:react` names nobody when the last stop has no `:by`.
- **The lines:** "Stopped at {place} by {name} on the way into {beyond}{as-it-is}." for the
  walker and "{walker} is stopped at ... ." for everyone else, `as-it-is` being ": " and the
  aspects' phrases in key order, or nothing for a record with no aspects. The place beyond is
  named because a walker stopped before the destination needs to know which way is shut.
  These are `traversal/you-stopped-between.md` and `traversal/stopped-between.md`, no
  `plain/` or `interpreter/` variants, as with the person's line.
- **Read again after the call:** a stop by a record is applied only if the walker is where they
  set off, the way is the same and the record is still between those two places on it
  (`still-on-the-way?`); `onward` uses the same test for the next stopper after a let-pass.
- **Agents' text:** `docs/walk.md` and "Getting about" (`rules/` and `plain/rules/`) say that
  something on the way (a locked door, a barred gate) may stop a walk as a person may, the
  walker then staying in the place before it and told what stopped them and how it is; and
  "Getting about" says that `between` under `here` lists what lies between this place and
  others. The interpreter reads those and has no variant that became false.
- **Tests** are in `manor.between-walk-test`; the fixture gained Tull, a hall boy in the yard,
  as the walker (Moss can't see, and Wren is the one a person stop needs).

## 9. Phase 3: written cases against the real decision model (2026-12-01)

`dev/traversal_cases.edn` gained thirteen cases in the shape phase 3's state has (a place's
records under `way_in`, each with its wanted outcome), sent with `dev/traversal_eval.clj`
(which now reads `way_in` too) to `~typesafe/jev-latest`, answered as
`jev-1.14-20261014`, one call a case a round. The questions are built by
`traversal/questions` from the new templates, as `walk` builds them.

| Case | Record and walker | Wanted | R1 | R2 | R3 |
|---|---|---|---:|---:|---:|
| g1 | yard gate barred from the inside; a carter | stops | 0.69 | 0.71 | 0.74 |
| g2 | the same gate standing wide open | passes | 0.02 | 0.02 | 0.01 |
| k1 | still-room door locked; the housekeeper carrying its key | passes | 0.03 | 0.02 | 0.02 |
| k2 | the same door; the same housekeeper with no key | stops | 0.52 | 0.97 | 0.96 |
| k2c ? | k2 with "a chatelaine at her waist" in her appearance, no key carried | stops | | | 0.59 |
| m1 | moat, drawbridge raised; a messenger with no way over | stops | 0.87 | 0.88 | 0.86 |
| m2 | the same moat, drawbridge down | passes | 0.19 | 0.14 | 0.18 |
| pr1 | locked gaol door; a chained prisoner with the gaoler, who holds the keys | passes | 0.08 | 0.06 | 0.07 |
| pr2 | the same door; the prisoner alone | stops | 0.96 | 0.96 | 0.97 |
| n1 | a connecting door with no aspects; a lady's maid | passes | 0.04 | 0.04 | 0.04 |
| w1 | hall doors propped open; a hooded stranger | passes | 0.02 | 0.02 | 0.02 |
| f1 | a ford, ankle-deep; a dairymaid | passes | | 0.02 | 0.02 |
| x1 | a butler with a message for the walker (a person), then the study door locked, the earl holding the only key | stops, stops | | | 0.91, 0.96 |

Calls: 10 + 11 + 13 = 34, $0.00126 in all (about $0.00004 a call). Clear cases on the right
side of 0.5: R1 10/10, R2 11/11, R3 13/13 (and the ambiguous k2c 1/1).

What was revised: in R1 k2 (no key) came out 0.52, barely a stop. Its case gave her "a
chatelaine at her waist", from which the model may have supposed a key. R2 made two changes at
once: the case lost the chatelaine, and the question gained "Count only what `moving-agent`
shows they carry (`carrying`) and who is with them (`with_them`); assume nothing they are not
shown to have." k2 went to 0.97. R3 kept R2's wording and added k2c (R1's k2 again) to tell
the two apart: 0.59, so most of the gain was the case, and a walker whose appearance suggests
a way through is still near the threshold. R3 also tried a person and a record on one walk
(x1): both answered on their own, the record not opened by the message waiting for the walker
beyond it. The wording kept is R2's.

What stays doubtful:
- **Barred gates sit lower than locked doors** (g1 0.69 to 0.74 against k2 and pr2 at 0.96).
  "Barred from the inside" may read as something someone could open on a knock; it is a stop
  all the same, but a gate written "shut" or "closed for the night" would sit lower still.
  How a record's aspects are written moves the answer as much as the wording does.
- **What a walker's appearance suggests** (k2c) is read as possibly carrying a way through.
  Real people's appearances are longer than these cases'.
- **The moat with the bridge down** is 0.14 to 0.19, higher than other open ways (0.01 to
  0.04): water still reads a little as an obstacle.
- Thirteen cases written by the person who wrote the wording, one call each a round: the
  wording is not badly wrong, not shown right. No real run has met a record yet.

## 10. Phase 4: changing a record

Option (a) of 6.5, built on the route a place's own aspects already take through the scene
judge. A record is treated as the place is: the judge is shown it, may change its aspects in
the same `changes` list, and the change is checked and applied by the same code.

**What the judge is shown.** On every judged act or job (`manor.judging.scene/judge-request`,
which `spend-time`/`work-on`'s jobs, `act-on`, `take-hold` and a judged `put-down` all use),
the scene's `place` gains `between`: the records with the job's place as one of their two,
each `{id name desc aspects to}`, exactly as the agent's view shows them under
`here.between` (`space/between-here`, now shared). It is left out when the place has none.
The judge's instructions gain one short paragraph, its own template
(`judges/scene-between.md`), saying what these are and that their aspects change as the
place's do when what was done changes them, through `changes` with the record's id; their
`desc` doesn't change. The paragraph is added only in a world that has records, so a world
without them sends byte-identical judge prompts, and in one that has them the system message
stays the same from job to job (it is cached).

**What it may answer.** Nothing new in the tool: `changes: [{thing, aspect, value}]` with the
record's id as `thing`. Since records are judged things, a `gone` thing may also be left
`on` one (a notice nailed to the gate) and a `made` thing `taken` from one of its aspects,
as for the place. A record can't be `gone`, `absorbed`, `redescribed` or `moved`: those
already name only items, the place or focus things, or people.

**The checks** are the place's, unchanged, because a record is one of the judged things
(`item-work/judged-things`, marked `:between?`): `thing` must be the id of something judged,
so a record not at the judged place is refused with the ids that may be named, and the judge
is asked again (the usual checked-answer retry); keys are well formed; at most
`items/max-aspects` aspects after the change; never `stock` or `lacking`
(`items/container-aspects-problem`, the check phase 1 shares with the world file); values
within `items/max-aspect` by the answer's schema. These are the limits `items/Aspects` holds
a record to in the world file.

**The event and who sees it.** No new event. The change is an entry of the act's or job's own
`:person/acted-on` or `:item/work-done`, `{:between id :aspect :from :to}`, as a place's is
`{:place id ...}`; the reducer (`items/changed`) sets it at `[:space :between id]`.
`:between/aspects-changed` stays the operator's. The line is seen by whoever
sees the act (the people at the place, and the worker), and narration names the record
("Yard gate: barred"). People in the place on the other side get **no line**: they didn't see
the act. Their view is built from state, so the next time they look the record is as it now
is. Whether a sound carries through (someone forcing a door) is item 3 of the open items
(hearing through things), not this phase.

**Jobs judged together.** Jobs whose scopes are disjoint are judged at once on one snapshot
(`item-work/job-scope`). A job's scope now includes the records at its place, so two jobs on
either side of the same door are judged one after the other, the second seeing the first's
change.

**The id gap of section 8.** The judge now looks records up by id among people and things, so
an id shared with a person or an item would make one of them unjudgeable. Ids made during a
run now step around records' ids: people spawned (`spawn/unique-id`), things made
(`items/fresh-id`), rooms built (`building/fresh-id`'s taken set), and the operator's
`add-location` refuses one.

**What agents are told.** One sentence in the rules' "Things" section (`rules/sections/things.md`
and its `plain/` counterpart), present only in a world with records: what lies between their
place and another changes the same way as the place, by what they do to it here, described in
`doing`. No new tool or argument. `spend-time`'s `on` doesn't take a record's id: naming one
there is refused with a reason that says so and that the judge sees it anyway.

**Paths covered:** the scene judge's, which is every judged act and job: `spend-time` and
`work-on` jobs (works' jobs included, through `changes`; a work's `place-aspects` stays the
place's own), `act-on`, `take-hold` and a judged `put-down`. Also the activity check that
admits a `spend-time` (`activity-check/room`): its `place` has the same `between`, so work on
a door isn't refused as work on something not here. Its instructions are unchanged: they
already count what is part of the place itself as here.

**Built as designed (2026-12-01),** with these choices where the section above was silent:

- The judge's paragraph is a bullet of "Read the supplied scene", filled into `scene.md` as
  `{{between}}`; the rules' sentence likewise into `things.md`. Both are empty without records,
  so the household fixture's judge requests and rules were compared byte for byte with the
  commit before and are identical.
- The scene shows a record as the view does (`between/seen-from`, which `space` now uses too);
  the judged thing behind it carries `:between?` and no `:to`.
- Naming a record's id in `spend-time`'s `on` or an act's `with` is refused with a reason
  (describe it in `doing`): accepting it would make no difference to the judge, and the reason
  teaches the one way.
- Narration names the record (`n/names` gains `[:between id]`).

**Left:** the place reviewer, the tidy judge and the steward, which rewrite a place's or its
containers' aspects on their own and never on behalf of what someone did there; finding;
a work's `place-aspects` (an alter of the place itself, not of a record); a judge making a
record (6.6); per-side data, structural flags and locked containers (section 7).

## 11. The first real run (phase 5; 2026-12-01)

`palace-court` on `anthropic-direct/claude-haiku-5-5` with `~typesafe/jev-latest`, `:tools`, no
GM, 10 rounds (08:00 to 12:30), 309 model calls, $0.73 of a $0.80 limit; kept as
`old-test-runs/between-first-run-2026-12-01`. The world gained four records (the gate of the
inner court, standing open; the Jade Splendour store room door, locked; the doors of Consort
Fuca's bedchamber, shut and not barred; a lattice window between a pavilion and the garden,
with no way between them) and a key to the store room door, carried by Gao Changlu. Before
round 1 the operator gave six people one more goal each: Gao to unlock the store room, check
it and lock it again; Zhang Sanxi to fetch charcoal from it; Sun Fugui to get into it; Li
Qiuyue to bar her mistress's doors from inside; Tunggiya to see Fuca in her bedchamber; Chen
Xiaoyun to go out by the gate to the stall.

The 15 decision calls ($0.0015, about $0.0001 each) were all about a record:

| Round | Walker | Record, as it was | Probability | |
|---|---|---|---|---|
| 1 | Gao, carrying the key, in and then out | store room door, locked | 0.02, 0.02 | passed |
| 1 | Zhang, no key | store room door, locked | 0.96 | stopped |
| 1, 5, 9, 10 | Fuca, Li, Tunggiya; seven walks | bedchamber doors, shut, not barred | 0.03 to 0.09 | passed |
| 9, 10 | Gao, Niohuru, Zhang; four walks | store room door, unlocked, standing open | 0.01 | passed |

What worked:
- **The key decided it, with no code about keys.** The same locked door let its key's holder
  through and stopped the man without one.
- **The stopped walker understood.** Zhang was told "Stopped at Jade Splendour front hall by
  Jade Splendour store room door on the way into Jade Splendour store room: locked.", said so
  aloud, and called for Gao three times over the next rounds to come and open it.
- **A judge changed a record.** In round 8 Gao's `act-on` was judged, and the door went from
  "locked" to "unlocked, standing open" (an entry in `:person/acted-on`). The next four walks
  through it scored 0.01, Zhang's among them.
- **A shut door that isn't barred stopped nobody.**

What is wrong, or was not seen:
- **`travel` goes through a record unasked** (6.3; since fixed, traversal section 16: travel
  checks each stage of its way). Li travelled from the covered street to
  the stall and back, through the gate of the inner court, with no question. The gate was
  the case this work started from, and as authored it can stop nobody going to the stall.
  Answered in travel's first real run (traversal design, section 17): open, the gate was asked
  about on three travels and let them by (0.01, 0.02); barred, it stopped Li coming back from
  the stall (0.94) and Fuca walking out (0.74), who both understood and waited or turned back.
- **The key's holder passes a locked door and it stays locked.** Gao went in and out in round
  1 and the door still read "locked"; nobody saw it opened. Zhang, stopped a moment later,
  wondered whether Gao had locked himself in.
- **Naming the record in `act-on`'s `on` gets the wrong reason.** Gao first tried `on
  ["jade-store-door"]` and was told "no one has the id jade-store-door; people here: ...",
  with nothing about describing it in `doing`. He then acted on his mistress instead.
- **The judge unlocked the door for words.** The act it judged was "bowing low and saying I
  will open the Jade store room now": saying, not doing. The summary has him unlock and open
  it.
- **Nobody barred or locked anything.** Li dropped the goal of barring the doors (her
  mistress had left the room), and Gao had not locked the store room again when the run
  ended. So closing a way, and a rival meeting a door barred against them, are unseen.
- **Sun never tried the store room;** the charcoal issue took his morning. No one has yet
  tried to force a record or get round one.
- The lattice window was never a candidate, as intended. Nothing else failed because of
  records: one `:adjudication/failed` was a `read` summary too long.

## 12. Records in `claudeworth-medium` (2026-12-03)

The medium household gained a cellar level (`cellar`, `wine-cellar`, `:floor :basement`, down
from the back passage; the wine moved from the butler's pantry cupboard into the wine cellar's
bins) and three records, to try two kinds of access:

- **A key carried:** `wine-cellar-door` (locked; `wine-cellar-key`, carried by Mr Merrick) and
  `linen-room-door` (locked; `linen-room-key`, carried by Lady Claudeworth, while Emily and Rose
  start on the gallery outside it).
- **Who the walker is:** `garden-door`, between the stable yard and the kitchen garden, with no
  key item. Its aspects say who has keys: `{:state "locked" :keys "every gardener and every
  member of the family carries one; nobody else has one"}`. The decision model reads the walker's
  position and situation.

Written cases `cw-*` in `dev/traversal_cases.edn`, sent to `jev-1.14-20261014` (about $0.001 in
all). The wording matters for the garden door. Saying who has keys in its `desc` ("The
gardeners and the family have keys to it") let a coachman and a housemaid through correctly
(0.97 and 0.95 stops) but stopped the garden lad (0.76) and a housemaid walking with the head
gardener (0.65). As an aspect, the `:keys` phrase above put all six cases on the right side:
the head gardener 0.23, the garden lad 0.33, the baron 0.26, the housemaid with the head gardener
0.18, the coachman 0.94, the housemaid alone 0.93. Saying in an aspect who comes and goes
"freely" instead failed the same two cases as the `desc` did, and a "hidden catch" latch
let through too much (the housemaid alone 0.46). Key doors behaved as in section 9: the key's
carrier 0.02 to 0.03, the baron without the key 0.96, Emily without it 0.92. Merrick without
his key (`the keys are yours` in his situation) came out 0.11, a pass, so a situation that
speaks of keys is read as having them, as the chatelaine was (k2c).

Not yet seen in a real run. Mrs Thorne's pantry key (the pantry's desc) is not a record: the
pantry also opens off the back passage, and the kitchen's morning would turn on it.
