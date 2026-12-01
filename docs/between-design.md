# Between: what lies between two places

**Status:** phases 1 (the data) and 2 (seen from both places) built 2026-12-01, mock-tested
on `test/fixtures/between.edn`; phases 3 to 5 not built. Of the open questions in section 6, 6.2 is decided; the rest are
proposals until the user decides them. Roadmap B31.

This is the "connection aspects" piece that `docs/traversal-design.md` leaves for later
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

3. **A walk meets them.** Depends on the traversal work being merged (section 5).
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

4. **They can be changed.** How a door comes to be barred, unlocked or forced. A judged act
   or job done at either of a record's places lets the judge change that record's aspects,
   as it can already change the place's (`items/place-aspects-changed` is the nearest
   model). This is the largest phase and the one least worked out: it goes through
   `manor.judging.scene`, and its shape depends on question 6.5. It gets a short design
   section here before it is built. Until it is built a record changes only by an
   operator's or GM's event, which is enough for a first real run.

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

**6.3 Journeys between areas.** `travel` isn't checked for people either (traversal 3.11).
*Recommended: leave it out with the rest of `travel`.* A record on a journey's route can be
written and is seen from both ends, but stops nobody yet. Authors should put a gate on a
walkable step if it is to matter now.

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
- **"The id of a person"** is the id an agent's name gives (`format/slug`, as spawning does) and
  `gm`, since the engine spawns the GM. People who come during a run get ids of their own
  (`spawn/unique-id`) without looking at records, so a later arrival could share a record's id;
  nothing reads records by id yet, so this is left until something does.
- **Aspects** also refuse `stock` and `lacking`, as a place's and a person's do: a record isn't a
  container.
- **`:between/aspects-changed`** has `{:id :aspects {k phrase} :removed [k]}`, the shape of
  `items/place-aspects-changed`; a record left with no aspects has no `:aspects`, and an
  unknown id changes nothing. Both events are narrated plainly for the GM and the transcript.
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
- **The GM** already sees every record, in the whole `:space` its default view holds.
- **The operator's inspector** lists a place's records under "Between here and elsewhere"
  after its exits, each with its name, id, the other place linked, description and aspects;
  nothing is shown for a place with none.
- **No text for agents**, for any of the three audiences: the key's name and `:to` explain
  themselves, and nothing they can do differs.
