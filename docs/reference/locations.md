# Locations

The map (`manor.core.space`): walking, travel, last seen, finding people, custody and following, aspects of places, and what lies between places. Part of the [scenario authoring guide](../scenario-authoring.md).

## Locations (`manor.core.space`)

When `:init` returns `:space`, the engine provides:
- agent positions (`:location` on the agent; `nil` while travelling)
- the `move` action. A route with `:travel 1` is immediate (the move is the agent's action for the
  round). `:travel n` > 1 puts the agent in transit: it skips its turns and arrives at the start
  of round current+n. A route with `:travel 0` joins places next door to each other (the rooms of
  a house); `move` along it is immediate too. Places joined by `:travel 0` routes form an
  *area*, and a scenario can offer a free action to walk anywhere in it (see `space/area`).
  The ruleset's `walk` records in its `:agent/moved` the places passed through, `:via` (the
  fewest, `space/walk-path` without the destination, in order; absent when the destination is
  next door), and its party's moves carry the same `:via`. It is a record only: nobody in those
  places sees the move, and the narration doesn't mention them.
- **A walk can be stopped** (docs/archived/traversal-design.md). The ruleset's `walk` is free while it
  meets nobody who could stop the walker, and no record of what lies between two places on its
  way (see "What lies between places" below); with someone (`traversal/asks?`: in the place left, a
  place passed through or the destination, busy, awake, not hibernating or interrupted,
  conscious, alive and not of the walker's party) its `:run` (counted against its own `:per-turn`)
  asks the decision model once (`"decision/traversal"`, one noul per candidate; the ctx gives a
  mock `:question-of`, candidate id to question id). The state names each place's `walk`
  (`"leaving"`, `"passing through"`, `"entering"`) and gives the walker and every candidate
  `recent`: what that person lately saw (this round and the one before, at most 15 lines, the
  narrated lines their own prompt shows; `traversal/recent-rounds`, `recent-cap`), read through
  the `:run`'s `services` `(events)`. The state also gives the walk's `route`, the names
  of its places in the order walked. The judge asks whether the candidate would halt the walker as the
  walk meets them, for either of two kinds of reason: this route makes a movement they have
  reason to prevent (not simply whether the walker is welcome; denying access does not imply
  keeping someone from leaving), or they still have something to tell, ask, give or do this
  particular walker, as their activity or what they lately saw shows (what has already been
  told or given is no reason again). A previous stop isn't itself a
  hold, and permission or refusal is weighed only for the movement it concerns. In the first
  place in the order met (the place left, the
  places passed through, the destination) where anyone is over a half, the likeliest of them
  (`traversal/first-stopper`) stops the
  walker, and they and their party always stand in the stopper's place: in the place left,
  they don't leave (no `:agent/moved`); in a place passed through or the destination, they
  move to it (`:agent/moved` with that `:to` and the places before it as `:via`).
  `:traversal/stopped` follows (`:actor` the walker, data `:by`, `:at` the stopper's place,
  where the walker now stands, `:to` where they were heading, `:activity` the stopper's
  activity when asked, `:probability`), seen by the people there, the walker and their party
  (by sight; the stopper always), with no reducer: the move, if any, changes the world. Nobody stopping them, the walk
  is as a free one. The world is read again after the call: if the walker is no longer where
  they set off from, the way changed, or the stopper left their place, nothing moves and the
  walker is told to walk again. A failed call is a failed enquiry (`:adjudication/failed`, task
  `:walk`), and the walker stays. The reply to a walk that arrives is the arrival view of the
  destination, as JSON. The reply to a stopped walk, moved or not, is one string: first the
  fixed line "Stopped at <place> by <name> who is <activity>." (`<place>` is `:at`, where they
  were stopped and stand; `traversal/you-stopped.md`, filled by `traversal/stopped-line` from the
  event's data; no reason is given), then, on the next line, the arrival view of the place they
  stand in, as JSON; it uses up a walk as any walk does. The walker keeps their turn: they may
  walk again, speak or act. Everyone who sees the event, the walker in later prompts included,
  reads "<walker> is stopped at <place> by <name> who is <activity>." (`traversal/stopped.md`).
  Both read only the event, so they stay true however the world changes later.
  **Whoever stops a walker reacts at once** (`walk`'s `:react`; docs/archived/traversal-design.md,
  section 12): within the walker's turn, in a short call of their own that keeps their
  occupation, they answer `let-pass {text?}` or `stop-them {text?}` (the closing of their
  request is `agent/stopped-someone.md`, worded neutrally: one may keep someone to do them a
  service as well as to turn them away; rendered for `:tools`, as `ask-along`'s answer is).
  `let-pass` ends the answer: it records `:traversal/let-pass` (`:actor` the stopper, data
  `:walker`, `:at`; seen there) and the walker goes on at once, with no further decision
  call: to the next person on the way who would also stop them (`:stoppers` in the
  decision's result, `traversal/stoppers`: the likeliest in each place over a half), who
  reacts in turn, or else to the destination. `stop-them` is free: it records
  `:traversal/kept` (same data) and sets the stopper's activity aside as an interruption
  does (`:agent/interrupted`, `:by` the walker); the answer then goes on as a turn of the
  stopper's own (the asking's `:turn`), with their ordinary tools (no conversation, no
  `:handoff` action), `let-pass` and the reaction's own `pass`, under the run's `:max-steps`.
  `stop-them` stays among those tools though it is spent (a second call is
  refused by its `:per-turn`), and its reply repeats any words said with it and says they were
  heard: a model that no longer finds the tool it just called takes the call for a failure and
  says the words again. Free actions and queries leave the activity set aside; the turn-ending
  action that ends the answer decides it: `carry-on` and `let-pass` return to the activity,
  anything else ends it (`spend-time` to take up something else; `pass`, which here records
  `:traversal/held` and reads "<name> stops <walker>."), and with nothing done they return
  to it. No answer at all leaves the walker stopped. The
  walker's reply then holds every stopped line and, in order with them, what they saw
  others do since (words said, that they were kept or let pass), before the view. The mock
  answers `stop-them`, then `carry-on`; a scenario's `:mock-asked` (ctx `:asked {:by :action :mock}`, action `:walk`)
  or a policy handed in answers otherwise.
  **Keeping a place** is being engaged in an activity there (`spend-time`, or a world file's or
  routine's occupation): the rules tell agents so in one general sentence, and the decision
  model reads the activity's text to judge whom it stops. A person meant to keep a place must
  not be hibernating (decision 3.6): a hibernator is never a candidate, so in a world file or
  mock day, give them a timed activity or keep them out of `:hibernate`'s routines, and an idle
  person stops nobody. Agents' text says only that someone where they are, on the way or where
  they are going may stop them, and nothing of which way a walk goes or of the places it passes
  (docs/archived/traversal-design.md, section 6).
- location-scoped `say`/`whisper`, departure and arrival visibility, and the `:location` view section
- the operator's map commands (`add-location`, `open-route`, `close-route`), its `place`, and
  spawning at a location
- **last seen:** when two people part (one of them moves, sets off on a journey or is placed
  elsewhere), the movement reducers record it under `(:seen world)`: `{observer {other {:place
  :round :went}}}`, `:went` only for the one who stayed. Arriving records nothing, since the
  people there are under `:people-here`. `(space/last-seen world id)` is what the view shows.
  Leaving for elsewhere (`:people/departed`, in `manor.world`) records the parting the same way
  for everyone in the place they leave, so a guest who never left the drawing room before
  `take-leave` is still remembered there. `(space/away-acquaintances world id)` reads the same
  data for the people who are away now (Visits shows it). Every list is shown in full; with many
  agents it may need a cap later.

Helpers for your actions and views:

| Function | Returns |
|---|---|
| `(space/location-of world id)` | location id or nil |
| `(space/present world loc)` | set of active agent ids there |
| `(space/here world actor)` | visibility set for "where actor is" (or `:all` without locations) |
| `(space/together? world a b)` | same location? |
| `(space/in-transit? world id)` | travelling? |
| `(space/exits world loc)` | `[{:to id :travel n} ...]` over open routes |
| `(space/route world from to)` | `{:travel n :open? bool}` or nil |
| `(space/path world from to)` | quickest route by travel time, as locations after `from` |
| `(space/walk-path world from to)` | the fewest places walked through over open `:travel 0` routes, as locations after `from` ending with `to` (ties by id); nil outside the area |
| `(space/distance world from to)` | total travel (rounds) of that route, or nil |
| `(space/area world loc)` | every location reachable from `loc` over `:travel 0` routes, itself included |
| `(space/location world loc)` | `{:id :name :desc}` |
| `(space/last-seen world id)` | where `id` last saw each active person not with them, most recent first |
| `(space/away-acquaintances world id)` | the same, for each person `id` has met who is away now |

**Finding people** (`manor.judging.find-person`, used by Claudeworth): add
`find-person/action` to your actions; it asks the run's decision model, so it needs no adjudicator.
`find-person {who}` is free and returns its result at once (once per turn), offered
wherever the agent has a place. `who` (1-80 characters) describes the person in the seeker's own
words. One decision call (`"decision/find-person"`, `find-person/request`) has as its state the
seeker (name, position, nature, situation, place, sight, last 15 notes and last ten narrated
lines), `who`, and `people`: everyone in the seeker's `space/area` but them, the dead included,
with only what anyone about could see (id, name, position, form of address, appearance, place and
what they're doing). With nobody about, no call is made and nobody is found. Its questions
(templates `decisions/find-person-*.md`): `means`, a noul, does `who` mean someone listed;
`person`, a choice over the listed ids (asked only when two or more are listed); `likelihood`, a
score over five levels (impossible, unlikely, even, likely, certain). Someone is meant when the
noul is over 0.5 and the pick's own probability over 0.7 (`find-person/means?`, set against a
real run's searches: docs/investigations/jev-cost-audit.md, 3.1); the likelihood is the level
with the most probability (`find-person/level`). The engine rolls `[:find-person seq]` against
that level's odds (100, 75, 50, 25, 0, as `find` does) and records `:people/sought`, visible only
to the seeker, with the outcome, the decision's numbers (`:means`, `:picked`, `:score`), the roll
and, when found, the place `:at`. It has no reducer and moves no one. Found, the reply names the
person, their place id and what they're doing ("walk to gallery"); missed, and no one meant, both
reply "You look about for <who> but don't find them.", so a miss gives nothing away. In a mock
run (`find-person/mock-answers`, under the scenario's `:mock-decide`) someone listed whose id,
name or surname `who` contains is meant and certain to be found.

**Custody and following** (`manor.core.custody`, used by Claudeworth; docs/archived/custody-design.md):
anything, a thing or a person, may be in one person's custody, and goes where they go. Both items
and agents record it as `:custodian`, an id: on an item it means carried (see [Items](items.md#items-manorcoreitems)); on an agent
it means following. `(custody/custodian world id)` is whom a person follows, `(custody/party world
id)` is `{:people [ids] :things [ids]}`, everyone in their custody and in those people's custody in
turn, and the things any of them carry. Add `custody/actions` (`follow`, `follow-stop`) to your
actions and, so people can follow from a conversation, to your `:speaking-actions`; wrap the
events of each action that moves its actor with `(custody/along world actor travel events)`
(`travel` the journey's rounds, 0 for a walk); and call `(custody/add-to-view view world id)`
from `:observe`. The engine's own `move` is already wrapped (`custody/with-move-along`), so the
village's followers go along too. `follow {who}` (free, once a turn) needs `who` active and in the
same place, not already followed by the actor, not following the actor directly or through others,
and the actor able to move; it records `:agent/following {:custodian id}` (seen by everyone here;
the reducer sets `:custodian` on the agent), after a `:agent/stopped-following` if they followed
someone else. `follow-stop` (free, offered only while following) records
`:agent/stopped-following {:custodian :reason :chose}`. `along` puts `:agent/stopped-following`
(`:own-way`) before the move when the mover was following someone, and after their `:agent/moved`
or `:agent/departed` adds, for each follower and their followers in turn, the same event with the
follower as actor and `:with` the person they went with (narrated "Hale goes with Lord Claudeworth
from ..."), preceded by `:agent/freed` (`:by` the custodian) for one who was busy: their job stops
and is judged on the time done. A follower who isn't in the place the mover leaves gets
`:stopped-following` (`:apart`, seen only by them); one asleep, hibernating, travelling or whose
movement can't make the journey (`physical/movement-reason`) is left behind (`:left-behind`, seen
by everyone there), and so are their followers. `ask-along {who, text?}` (free, `:handoff :react`: its answers are its point; once
a turn, also in `custody/actions` and so on a line) asks up to 3 people here to come along: it
needs each of them able to be drawn into talk (`conversation/reason-not-drawn-in`), not already
following the actor, and not followed by the actor; `text`, if given, is said aloud
(`:agent/said`) and needs speech. It records `:agent/asked-along {:who [ids]}`, then each person
asked answers at once with `come-along {text?}` (checked as `follow` is, and recording the same
`:agent/following`) or `stay-behind {text?}` (`:agent/stayed-behind {:custodian}`, with
`:unanswered? true` when they gave no answer); all are seen by everyone there. The mock stays
behind. Nothing compels anyone: that is `take-hold`. The view gets `you.following {:id :name}` while
they're together and `you.followed-by [{:id :name}]` for followers here. Following counts only
while both are active: once either dies, retires or goes away, `custody/custodian` is nil (the
record stays on the agent), so nobody follows a corpse. Moves made by the engine (hibernation,
operator placing, arrivals) take nobody along.

*Taking people* (phase 2): a person `moved` into someone's custody by a judged act (`take-hold`,
`act-on`, see [Immediate acts](work-and-judges.md#immediate-acts-act-on)) has `:taken? true` beside `:custodian`. `(custody/taken? world id)`
holds while they're with their custodian (in one place or on one journey), the custodian active
and the person active or dead (a body); `custody/link` is `:following`, `:taken`, `:carried`
(unconscious) or `:body`. Someone taken goes along whatever their state: asleep (they wake),
bound, unconscious or dead, with `:as` (the link) on their move event, narrated from
`custody/moved-*.md` ("Will takes Slade from Dining room to Entrance hall", "Will carries
Albert's body from ..."); the dead keep what they carry, and a dead traveller arrives
(`space/arrivals`). Their `walk`, `travel`, `follow`, `follow-stop` and `take-leave` are refused
(`custody/refusing-taken`, `custody/going-reason`) with `custody/refused-taken.md`, naming who has
them and pointing to `act-on`; wrap your own moving actions with `custody/taking-along` or
`refusing-taken`. A custodian who is helpless (`physical/helpless?`) doesn't bind them: they may
walk away, which ends the custody (`:agent/stopped-following` with `:taken? true`, `:own-way`,
narrated "Slade gets away from Will."). A sleeping custodian still has them. Someone moved
apart some other way (the operator's `place`) leaves the custody when either next goes
(`:apart`). `custody/leaving-along` wraps `take-leave`: the living taken go off the map with the
leaver (their own `:people/departed`, reason from `custody/taken-away.md`), followers and bodies
are left behind. The ruleset's hibernation keeps anyone taken, or with anyone in their custody,
in play. Views: `you.taken` (a phrase, for someone taken and conscious) and
`you.in-your-charge` (phrases), and on each of `people-here`, in `look` and in the judges'
`people`, `with` and `charge` (`custody/shown-to-others`; add `custody/add-to-people-here` for
a view built outside `prompt/agent-view`). The phrases are templates under `custody/`, which
a setting pack may override.

**Aspects of a place** (with items, see the next section): a location may have `:aspects`, the
same keyed phrases as an item's (`{:cleanliness "swept" :hearth "a fire laid"}`, at most 4,
values 1-200 characters, 100 advised; never `stock` or `lacking`, which are a container's), about the room as a whole: its floor, hearth and air, never the things in
it. A world file may give them (checked like an item's); afterwards only work changes them (see
Work and the judge), and the place reviewer (see [Descriptions that change](items.md#descriptions-that-change)). The per-turn view shows them under `:location :here :aspects`, and `look`
under `:place`; a place with none shows none.

**What lies between places** (`manor.core.between`, docs/archived/between-design.md): a door, a gate, a
ford or a window is a record of its own, between two places and belonging to neither, stored
once and named by its own id. A world file gives them under a top-level `:between`:

```edn
:between [{:id "court-gate" :places ["covered-street" "palace-gate"]
           :name "Gate of the inner court" :desc "A gate in a wall twice a man's height."
           :aspects {:state "barred for the night"}}]          ; :aspects optional
```

- `:desc` says what the thing is and doesn't change; `:aspects` hold what can, as an item's do.
- A record is **description only**: no code reads its aspects or decides anything from it;
  whether it stops a walker is judged (below).
  Records are sparse (a world with none behaves as before) and two-way, with no per-side or
  one-way data. The two places need not be joined by a route: a window between a bedchamber
  and the garden is a record too. Routes' `:open?` is unrelated.
- `worldfile/problems` checks only structure: the record has exactly these keys; `:id` is of an
  item id's form, unique among records and not the id of a place, an item or a person (the id an
  agent's name gives); `:places` are two different places of the file; `:name`,
  `:desc` and `:aspects` keep an item's limits (`items/max-name`, `items/max-desc`,
  `items/Aspects`, never `stock` or `lacking`).
- In the world they are at `[:space :between]`, a map from id to record with `:places` sorted.
  `(between/of world a b)` gives the records between two places and `(between/at world place)`
  those with `place` as one of their two, each in id order. Events: `:between/added` (from the
  world file at the start, and for one added mid-run; `{:between record}`) and
  `:between/aspects-changed` (`{:id :aspects {k phrase} :removed [k]}`, as a place's aspects
  change). Nothing removes a record. Only the operator emits these; a judge changes a
  record through its own act's or job's event (below). `worldfile/export` writes the live records back under `:between`, the file's in
  its order and new ones after.
- **Seen from both places.** The per-turn view shows a place's records under
  `:location :here :between`, each `{:id :name :desc :aspects :to}` in id order, `:to` the id of
  the place on the other side (`:aspects` only when it has some); a place with none has no
  `:between` key, so a world without records gives the same prompts as before. The reply to the
  ruleset's `walk` (`ruleset.actions/arrival`) shows the same under `:here`. Someone who can't see
  is shown none, as with the rest of the place (`physical/view-by-sight` keeps only `:here`'s id
  and name). The operator's place inspector lists them, with the other side linked. The rules'
  "Getting about" (both audiences) says in a sentence what `between` under `here` lists.
- **A walk meets them** (docs/archived/between-design.md, phase 3). Each step of the ruleset's `walk`
  (the place left to the next, and so on to the destination) meets the records between its
  two places (`between/of`); a record whose two places aren't a step of the way is never met.
  `traversal/candidates` gives them under the place entered, `:connections`, each `{:between
  id :place <the place before> :beyond <the place entered> :name :aspects}`, and they are met
  after the people of the place left and before the people of the place entered
  (`traversal/in-order`). **Every walk with a record on its way asks the decision model**,
  whatever the record's aspects say: no code reads them. The state gives each record under its
  place's `way_in` (`name`, `description`, `aspects`), and one noul per record
  (`decisions/between-stops*.md`, keyed `:through-<i>-<k>`, pointing at
  `places[i].way_in[k]`) asks whether it stops this walker going through, given who they are,
  what they carry and who is with them; whether people let them by is asked separately. A
  mock policy finds a record's question under `[:between id]` in the ctx's `:question-of`
  (people stay under their id; `traversal/candidate-key`). Each record that stops the walker
  is a stop of its own, never merged with a place's people (`traversal/stoppers`). **Stopped
  by a record, the walker and their party stand in the place before it** (no move when that
  is where they are), unlike a stop by a person, and **nobody reacts**: `walk`'s `:react`
  names nobody. A walker let pass by a person earlier goes on to the next stopper still on
  the way, a record included, and stops before it. `:traversal/stopped` then has data
  `{:between id :name :aspects :at <place before> :beyond <place entered> :to :probability}`
  (no `:by`; `:aspects` as the record was when asked, left out when it had none), seen by
  sight by the people where the walker stands. The walker's line (`traversal/you-stopped-between.md`,
  "Stopped at <place> by <name> on the way into <beyond>: <aspects>.") and the narration
  (`traversal/stopped-between.md`) are filled from the event alone, so a record changed later
  doesn't change what they say; the aspects are the only reason given. After the call, a
  stop by a record is applied only if the walker is where they set off, the way is the same
  and the record is still between those two places on it. `travel` meets them as a walk does
  (below).
- **`travel` goes one timed leg a call and is checked as a walk is** (docs/archived/traversal-design.md,
  section 16). The way is `space/travel-path` (quickest by total travel, then fewest places,
  then ids from the first; its total is `space/distance`'s), and one call covers
  `space/journey-stage` of it: the walkable stretch to the first timed connection, that leg,
  and when the leg takes at most a round the walkable stretch after it, as far as the
  destination or the next timed leg; a longer leg leaves the traveller in transit to its far
  end. Its candidates are a walk's on that stage's path (people in the place left, places
  passed and the place entered, records on every step including the leg), but nobody at the
  far end of a long leg. With none, `travel` is its plain leg (its `:effect`), with no call; with some, its `:run` asks the decision model once, stops the traveller as a walk
  stops a walker (in a person's place, before a record), has the person who stops them react
  as for a walk (let pass, they go on along the stage, over the leg too), and ends the turn
  (`:ends-turn?`) once they are past the stage's walkable start; stopped before the leg, they
  keep their turn. Their party goes with them through `custody/along`, with the rounds of each
  move. Short of the destination by the one-leg rule, the traveller alone gets
  `:travel/waypoint` (data `{:at :to}`, `:walk?` when the rest is within walking distance):
  "You have come as far as <place> on the way to <destination>; travel again to go on."
  (`travel/waypoint.md`, or `travel/waypoint-walk.md`); a traveller in transit is marked
  `[:travel :bound]` by a `:system` `:travel/bound`, and `space/arrivals` gives the waypoint
  with their arrival. The reply to a call ending at a waypoint begins with the same line. An
  area named is aimed at from where each call starts (its nearest place from there), and is
  reached once the traveller is in it.

**Records changed by what people do** (docs/archived/between-design.md, section 10). A record is judged as
the place is. On every judged act or job (`spend-time`/`work-on` jobs, works' jobs, `act-on`,
`take-hold`, a judged `put-down`) the scene judge's `place` has `between`, the place's records as
the view shows them, and they are among the judged things (`item-work/judged-things`, marked
`:between?`), so the judge changes their aspects through `changes` with the record's id. The
checks are the place's: only a record at the judged place (another is refused and the judge asked
again), well-formed keys, at most `items/max-aspects`, never `stock` or `lacking`. The change is an
entry `{:between id :aspect :from :to}` of the act's `:person/acted-on` or the job's
`:item/work-done`, applied by the same reducer as a place's and narrated by the record's name; it
is seen by whoever sees the act. People on the other side get no line, and see the record as it
now is in their view. A job's scope (`item-work/job-scope`) includes the records at its place, so
jobs on either side of one are judged in turn. A record's id can't be named in `spend-time`'s `on`
or an act's `with`: the reason says to describe it in `doing`. The activity check
(`activity-check/room`) sees the place's `between` too. Only in a world with records do the judge's
instructions gain `judges/scene-between.md` and the rules' Things section
`rules/sections/things-between.md` (and its `plain/` variant), so a world without records sends the
same prompts as before. Ids made during a run step around records' ids: people
(`spawn/unique-id`), things (`items/fresh-id`), built rooms, and the operator's `add-location` refuses
one. The place reviewer, the tidy judge, the steward and finding don't change records.

State that belongs to a location (prices, opening rules) goes in your `:state`, keyed by location
id. Objects people can pick up and carry are items (next section).
