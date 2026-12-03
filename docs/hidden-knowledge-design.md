# Hidden knowledge: things only some people know of

**Status:** design agreed with the user, 2026-12-02. Phases 1 to 7 are built and
mock-tested: `manor.knowledge` with the place and item methods
(`test/manor/knowledge_test.clj`), the world file's `:hidden?` and `:knowledge` with the
fixture `test/fixtures/hidden.edn` and learning from state in `emit!`
(`test/manor/hidden_world_test.clj`), worlds as directories of sub-files, and every agent
prompt built from the agent's projection, with the neutral phrases, the mark for knowers and
the rules sentence (`test/manor/hidden_prompt_test.clj`, `test/manor/hidden_rules_test.clj`),
and actions on the projection: checks, kinds and replies, routes for `walk` and `travel`, and
`find-person` (`test/manor/hidden_actions_test.clj`), and `find` rolling for a hidden thing
the searcher doesn't know (`test/manor/hidden_find_test.clj`). Phase 8 is done:
`palace-court` has hidden things, and two real runs are reviewed (sections 13 and 14): the
first found two faults, both fixed; the second saw a knower find the person in the hidden
room. A `find` that comes on a hidden thing is still unseen with a real model. Sections 2 to 9 are
the design; section 10 what it leaves for later; section 12 the build order, cut into
pieces for sub-agents.

It comes from item 1 of `docs/investigations/intrigue-open-items.md`. The earlier
`docs/investigations/concealment-and-knowledge-investigation.md` proposed hidden aspects with
a `known-by` set on each thing; this is a narrower and more general first step: whether a
thing exists at all for a given person. Hidden aspects fit the same mechanism later
(section 10).

## 1. The problem

Nothing can be hidden. Every place is in every agent's system prompt, every item in a room
is in every view of it, and `find` and `take` reach anything by id. A priest hole, a letter
under a floorboard and a knife in a sleeve can't be written.

## 2. What was decided

By the user, in the session that produced this proposal:

- **Known by default.** A thing is known to everyone unless it is tagged hidden. A hidden
  thing is known only to the people whose knowledge table has it.
- **Places and items first**, as a proof of concept. The mechanism must take other kinds
  (aspects, records between places, facts about people) without new plumbing.
- **The hidden tag is written on the thing** in the world file; **who knows what is a
  separate section** (later a separate file).
- **A revision, not a boolean.** Hiding a thing again makes what people knew of it stale.
- **Knowledge comes from state where it can:** being in a hidden place or holding a hidden
  thing teaches it, whatever action led there. Learning from talk needs a judge and is
  later work.
- **Judges see the true world**, with hidden things marked, and weigh it. The exception is
  `find-person`, which has no odds to weigh: it uses the seeker's own knowledge.
- **A route is never found through a place the walker doesn't know.** A known place that
  can only be reached through an unknown one is listed and can't be walked to; that is
  accepted.
- **Watching someone go into a hidden place doesn't reveal it.**
- **Knowers are shown that a thing is hidden**, not from whom.
- **No way to hide or reveal a thing during a run** in this version, by anyone. Hidden
  things are authored. The one discovery is a `find` that hits a hidden item.
- **Not adversarial.** Unknown and nonexistent things should behave alike where that is
  cheap, for consistency, but no effort goes into closing every way an agent could probe.
- **Lifecycle left alone.** The tidy judge, the steward and deliveries are not changed;
  what they do to hidden items is a follow-up (section 10).

## 3. The model

Three pieces of state, all changed only by events:

```clojure
;; a subject: a typed key, so an item and a place may share an id
[:location "priest-hole"]   [:item "dagger"]

;; what is hidden, and at which revision (sparse: only hidden things)
(:hidden world)  =>  {[:location "priest-hole"] 412, [:item "dagger"] 431}

;; what each person knows, and the revision they learned
(:known world)   =>  {"li-dehai" {[:location "priest-hole"] 412}}
```

- **A person knows a subject** when it isn't hidden, or when the revision in their table is
  the subject's current one.
- **The revision is the sequence id of the event that hid it** (`:id`, which every stamped
  event has). It only grows, needs no counter, and a thing hidden again gets a higher one,
  so everyone who knew the old hiding stops knowing it without their tables being touched.
- **Events:** `:knowledge/hidden {:subject s}` sets `[:hidden s]` to its own id;
  `:knowledge/learned {:agent a :subject s :revision n}` writes the table. Both are visible
  to the operator only. The engine reads the current revision when it makes a `learned` event,
  so the reducer reads nothing but the event.
- **Stale and orphaned entries are left where they are.** An entry for an old revision or
  for an item that no longer exists matches nothing. Item ids are never reused
  (`items/fresh-id` also refuses the ids of removed items) and nothing removes a place or a
  person, so an entry can never come to mean a different thing. No cleanup pass is needed.

## 4. The projection

There is no single "view" to filter. Places and items reach an agent through the scenario's
`reference` (the system prompt) and `observe`, `space/view`, the item views, `look`, `open`,
walk replies, error messages that list place ids, narrated events, `last-seen`, the list of
places within walking distance and the journeys. Several of these carry no id to match on
(a carried thing is a bare name, a closed box shows a count).

So the filter is applied one step earlier, to the world:

```clojure
(knowledge/world-for world agent-id)
;; => a world value without the hidden things this person doesn't know
```

Every existing view function then runs unchanged on that value, and counts, lists,
pathfinding and the place list in the system prompt come out right without being touched.

- **One multimethod does the removing:** `(conceal world subject)`, dispatched on the
  subject's kind, as `apply-event` is on an event's type. Each kind registers its own
  method beside its reducers. A new kind of hidden thing is one method.
- **A method removes the thing and what hangs off it**, so the result has no dangling
  references:
  - *a place:* the location, every route to and from it, the records between it and other
    places, and the items lying in it (with their contents). The people in it stay in
    `:agents` with no location, so they are found nowhere. In everyone's `:seen` table, a
    `:went` naming it is dropped, and so is an entry whose `:place` is it.
  - *an item:* the item and everything inside it.
  - A method for a subject that no longer exists does nothing.
- **A person's own place and the things they hold need no special case:** being there or
  holding it is what teaches it (section 7), and the `learned` event is appended in the
  same locked `emit!` as the event that caused it, so no prompt or check is ever built in
  between.
- **The operator gets the world as it is.**
- **The projection records what it removed** (under a key of its own), so anything built
  from it can tell "concealed" from "never existed" (section 6).
- **Where it lives:** `manor.knowledge`, in the base tier beside `manor.world`. It knows of
  no mechanic (kinds register themselves), and `manor.actions` and `manor.narrate`, both
  base, need it.
- **Cost:** one pass over the hidden subjects per call, and a place's method filters the
  items once. Hidden things are few; this is far less than the JSON the prompt is then
  rendered to. No cache to begin with.

## 5. Where the projection is used

| Where | Which world |
|---|---|
| An agent's prompt: `reference`, `observe`, `agent-view`, the tools offered (`:available?`), the event lines' names | the agent's projection |
| The plain interface's interpreter, which is shown the character's view | the character's projection |
| An action's `:valid?` | the projection first, then the true world; the first reason wins |
| An action's `:reply` (`look`, `open`, a walk's reply) | the projection |
| An action's `:effect` and its events | the true world |
| Pathfinding for the actor (`walk`, `travel`, the journeys, the way into an area) | the projection |
| `find-person`: who is about | the seeker's projection |
| Judges and decision models (scene, finder, tidy, steward, traversal, conversation) | the true world, hidden things marked |
| The operator's panel and inspector, the transcript, `map.edn` | the true world |

Notes:

- **Validation on the projection** makes an unknown place read as "not a place" and an
  unknown item as no such thing, with no code in any action. Checking the true world as
  well keeps checks that need the truth honest (an id that must be free).
- **Effects run on the true world**, so an event never records a half-seen world. The few
  effects that choose a path (`walk`, `travel`) ask for the path on the actor's projection.
- **Someone in a place the seeker doesn't know has no location in the seeker's world**, so
  `find-person` doesn't find them: it stands for wandering about and coming on someone.
- **`last-seen`** is each person's record of where they last saw each other person: when
  someone leaves a place, the people left behind remember where they were and where they
  saw them go (`:went`), and the one leaving remembers whom they left there
  (`[:seen viewer other]`, written by the move events' reducers and shown in the view as
  "last seen in the hall at 09:30, went to the pantry"). With the projection, someone seen
  going into an unknown place is remembered at the place they left, with no `:went`.

## 6. Narration

An event is narrated when a prompt is built, from a `names` map (`narrate/names`). A person
in the hall sees `:agent/moved` to the priest hole, and its line would name the place.

`narrate/names` built from a projection gives every concealed subject a neutral phrase
instead of its name, from a template per kind (`knowledge/unknown-place.md`, "somewhere you
don't know of"; `knowledge/unknown-thing.md`, "something"). So the line reads "Li Dehai goes
from the Hall to somewhere you don't know of", and no narration method changes. Any text
built from a projected world is covered the same way, tool replies included.

## 7. Learning

**From state.** After each event is applied, the engine asks each hidden subject's kind who
plainly knows it now, and emits `:knowledge/learned` for those who don't yet:

- a place: everyone whose location it is;
- an item: whoever holds it directly.

This covers a follower, someone taken along, an arrival, a placing by the operator, a
thing handed over and a thing delivered, with no code in any of them, and the people who
start in a hidden place or holding a hidden thing need no entry in the world file. Being in
a hidden place teaches the place only, not the hidden things lying in it: those are learned
by holding them, a `find`, or the world file. It is a
second multimethod (`witnesses`), so a new kind says for itself what plainly teaches it.
The derived events are appended in `emit!`, so reducers stay pure and replay reads them from
the log like any other event.

**From `find`.** The finder is shown which candidates are hidden and whether the searcher
knows them. Today a candidate that is here is found for certain; a hidden one the searcher
doesn't know is instead rated (the prompt already says "if someone else has concealed it,
the searcher is unlikely to come on it"), the engine rolls, and a hit emits
`:knowledge/learned` for the searcher. This is the first thing that makes a hidden thing
known to one more person.

As built: the finder sees `hidden: true` and `known_to_searcher` on every hidden thing it is
shown (candidates, `here`, `containers`, what people carry, `inspect`), and nothing on the
rest. A hidden thing the searcher knows is found for certain, as any thing here is. For one
they don't know, the judge gives its id in `existing` with a `likelihood` (the check asks
for it), and the engine makes one seeded roll for all such things in the answer, recorded in
`:item/search-rolled` (the operator's only, no reducer). A hit is reported as any find and followed
by `:knowledge/learned` for the searcher alone; a miss reads exactly as a search for a thing
that isn't here.

**Not in this version:** learning from talk (a judge on conversations and `spend-time`),
being shown something, hiding and revealing.

## 8. What knowers see

A hidden thing a person knows is marked `hidden: true` wherever their view lists it (the
place they are in, an exit, the place list, a thing here, a thing they carry, `look`). One
sentence in the rules says what it means: not everyone knows of this. The rules text is
changed for all three audiences (`rules/`, `plain/rules/`, and the interpreter's where it
has one), with `docs/prompts.md`.

As built: the sentence is `rules/sections/things-hidden.md` (and its `plain/` copy), part of
the things section, and shown only to someone who knows of at least one hidden thing, the
only people who see the mark (`ruleset.rules`, `knowledge/known-hidden` on their
projection); whoever knows of none gets the rules of a world without hidden things. The
interpreter reads the same rules, so in a world with hidden things its system message differs
between knowers and the rest and no longer caches across every agent.

## 9. The world file

```clojure
:locations [{:id "priest-hole" :name "Priest hole" :hidden? true ...}]
:items     [{:id "dagger" :name "Dagger" :hidden? true ...}]

:knowledge {"Li Dehai" [[:location "priest-hole"] [:item "dagger"]]}
```

- `:hidden? true` on a location or an item becomes a `:knowledge/hidden` event at the start.
- `:knowledge` maps a person's name to the subjects they know at the start, as subject keys,
  so a new kind needs no new section.
- **Checks at load:** every name in `:knowledge` is an agent of the file; every subject
  exists and is hidden (knowing something that isn't hidden is a mistake in the file).
  There is no check on bedrooms: someone whose bedroom is a hidden place learns it by
  starting there, or is given it in `:knowledge`.
- **Export** (`map.edn`) writes `:hidden?` and the current `:knowledge` back.

**Sub-files** are a separate piece of work that this doesn't wait for: a world may be a
directory of EDN files, each one a map, joined in memory into one world map before the
checks (sections that are lists are concatenated, maps merged, the same key written twice
is a problem). `roll-cast!` edits a world file's text in place, so it must then find the
file that holds each agent. With that, `:knowledge` goes in a file of its own.

## 10. Known gaps, left for later

- **Hidden is sticky.** A knower who lays a hidden thing on the dining table leaves it
  hidden from everyone else there. The scene judge returning "now hidden" and "now plain"
  among its changes is the fix (the knife drawn in a fight; the treasure moved and hidden
  again, which is where the revision earns its keep).
- **Items that stop being items.** The tidy judge and the steward may absorb a hidden thing
  into stock or an aspect, and `send-up` gives a thing a new id; the tag is lost. Wanted:
  a hidden thing demoted becomes a hidden aspect.
- **Hidden aspects**, records between places, and facts about people: each is a `conceal`
  method and a subject key such as `[:aspect [:item "vase"] :repair]`.
- **Sound.** `call` is heard through the whole area, a hidden place included, and a call made
  from a hidden place is heard outside it (its place named neutrally to those who don't know
  it). Left as it is by the user: someone in hiding hears the house, and calling out from a
  hiding place is the caller's own mistake.
- **Missing things.** Someone who knew where a thing was and now can't see it isn't told
  anything; they see that it isn't there.

## 11. Smaller decisions

Raised while drafting and settled by the user:

1. **Old lines after learning.** Narration is made when the prompt is built, so once someone
   learns of the priest hole, an earlier line in their recent events changes from
   "somewhere you don't know of" to its name. Accepted.
2. **Things done with a hidden item in front of people.** With names replaced, a bystander
   reads "Li Dehai gives something to Qiuyue". Left so for now; such events are not taken
   out of anyone's audience.
3. **Only the direct holder learns.** Someone carrying a closed chest doesn't learn of a
   hidden thing inside it: that is the letter hidden in the chest.
4. **Wording.** The two phrases of section 6 as written; the mark for knowers is
   `hidden: true`, and may be changed by whoever builds it.

## 12. Build order

Each phase is one sub-agent's task, with mock tests on a new frozen fixture
(`test/fixtures/hidden.edn`); no shipped world is needed until phase 8. Phases 1 and 2 come
first, in that order; 3, 4 and 5 touch the same engine files and run one after another; 6
follows 5; 7 is independent and can run beside any of them in its own worktree.

| Phase | What | Where |
|---|---|---|
| 1 (built) | `manor.knowledge`: subjects, `knows?`, the two events and reducers, `conceal` and `witnesses` with the methods for places and items, `world-for` | `knowledge.clj`, `core/space.clj`, `core/items.clj` |
| 2 (built) | The world file: `:hidden?`, `:knowledge`, the checks, the starting events, export; the fixture | `core/worldfile.clj`, `engine.clj`, `core/items.clj` (the item schema) |
| 3 (built) | Prompts on the projection: the agent's request, the interpreter's, names with the neutral phrases, the mark for knowers and the rules sentence | `engine/prompt.clj`, `engine/seat.clj`, `engine/turn.clj`, `engine/talk.clj`, `engine/ask.clj`, `engine/plain.clj`, `narrate.clj`, the views (`knowledge/mark`), `resources/prompts/knowledge/`, `rules/sections/things-hidden.md` with `ruleset/rules.clj`; tests in `test/manor/hidden_prompt_test.clj` and `test/manor/hidden_rules_test.clj` |
| 4 (built) | Actions on the projection: `:valid?` on both worlds, `:reply` on the projection, paths for `walk` and `travel`, `find-person` | `a/check` (the actor's projection first, then the true world), `a/kind`'s `:kind-for` and `a/reply` on the projection (`actions.clj`, `engine/resolve.clj`, `engine/turn.clj`, `engine/ask.clj`, `engine/talk.clj`); paths on the mover's projection (`way-map` in `ruleset/actions.clj` for `walk`, `travel` and their reactions' going on; `walk-path-of` in `judging/traversal.clj`, so the candidates are those on the path taken); `find-person`'s `about` on the seeker's projection (`judging/find_person.clj`); tests in `test/manor/hidden_actions_test.clj`, with the fixture's old chapel beyond the priest hole |
| 5 (built) | Learning from state in `emit!` | `engine/run.clj` |
| 6 (built) | `find`: hidden candidates marked, rated and rolled, a hit teaches the searcher | `judging/find.clj`, `resources/prompts/judges/finder.md` |
| 7 | Worlds as directories of sub-files (built: `read-file` joins a directory, `roll-cast!` edits the sub-file holding each agent) | `core/worldfile.clj`, `core/people.clj` |
| 8 (done, section 13) | Hidden things written into `palace-court`, `docs/scenario-authoring.md`, and one short real run (needs the user's go-ahead) | `resources/worlds/` |

**The tests that carry it** (phases 3 and 4). The fixture is small (a few places, one of
them hidden, a hidden item, a knower and a non-knower), and these three tests are the
whole of what is asked: whoever builds a phase doesn't hunt for every edge case.

- **Two worlds, one prompt.** Take the fixture, and the same world with its hidden things
  left out. For a person who knows none of them, every request the engine would build
  (system prompt, view, tools, the replies of `look` and `open`, the refusal of a walk to
  the hidden place) is identical in both. This checks leaks and dangling references at
  once, without naming a single view.
- **Nothing throws.** For every agent of the fixture, knower or not, every view and reply
  is built and the mock day runs, with people standing in hidden places, holding hidden
  things, following a knower in, and assigned a bedroom others don't know.
- **Replay** reproduces `:hidden` and `:known` exactly.

## 13. The first real run (2026-12-02)

`palace-court` on `anthropic-direct/claude-haiku-5-5`, `:tools`, no GM, 10 rounds (08:00 to
12:30), 387 model calls, $0.97 of a $1.00 limit; kept as
`old-test-runs/hidden-knowledge-first-run-2026-12-02`. The world gained a hidden closed room
behind the wardrobe in Tunggiya's bedchamber with her maid Hongxing hiding in it (a twelfth
person, given out as sent away sick), and three hidden items: the guard officer's letter,
and Fuca's pills and handkerchief. Tunggiya and Hongxing know the room; Sun knows the room
and not who is in it, with a goal to go and look; Qiuyue knows nothing of it, with a goal to
search the bedchamber.

**Held:**

- No request or tool reply to anyone who doesn't know the room contained its id or name
  (every agent call in the llm log checked), nor the ids of the hidden items they don't know.
- Tunggiya walked into the room twice, talked with Hongxing there and handed her a pot of
  tea; only the two of them saw any of it.
- Qiuyue, in Fuca's bedchamber when Tunggiya walked in straight from the room, read
  "Tunggiya Meixiang goes from somewhere you don't know of to Consort Fuca's bedchamber".
- The mark `hidden: true` and the rules sentence reached only people who know something
  hidden. Fuca went into Tunggiya's bedchamber at 12:30 and was shown no exit to the room.
- `find-person` never offered Hongxing to a seeker who doesn't know the room. No action was
  rejected over a hidden thing, and nothing threw.

**Faults:**

- **The bedroom list named who sleeps in a hidden room.** Sun, who knows the room, was shown
  it under the household's bedrooms with "sleeps: Liu Hongxing" from the first round, which
  is the secret his goal was to find out. **Fixed:** a hidden place is never in the
  household's bedroom list, whoever is looking; its sleeper still has it as their own
  bedroom (`ruleset/views.clj`).
- **Everyone was told a hidden person exists.** The starting line "Liu Hongxing (palace-maid)
  joins." went to every agent. **Fixed, for everyone and not only the hidden:** nobody is
  told that someone has been added to the world; `:agent/spawned` is the operator's only
  (`core/spawn.clj`; then called the GM's). A character learns of another by meeting them, being told of them or
  from their own situation.

Not a fault: Hongxing, in the room, heard a `call` made elsewhere in the palace. Someone in
hiding hears the house; nobody outside learned anything from it.

**Not seen:** anyone learning anything in play. All nine `:knowledge/learned` events are
from the start. Sun kept the room in mind for four rounds and never left the charcoal issue
to go there; Qiuyue never searched the bedchamber. So a `find` on a hidden thing
(`:item/search-rolled`), a non-knower led into the room, and a knower meeting the person
inside are still untested with a real model. A second run should start after the charcoal
issue (`:start` at 11:00 or later), or give the two searchers nothing else to do.

## 14. The second real run (2026-12-02)

Made to see what the first didn't, with nothing else for the searchers to do. `palace-court`
on `anthropic-direct/claude-haiku-5-5`, `:tools`, no GM, started at 11:00, 8 rounds (to
14:30), 127 model calls, $0.28 of a $0.60 limit; kept as
`old-test-runs/hidden-knowledge-second-run-2026-12-02`. It ran on a temporary copy of the
world (saved in the run as `world-start.edn`), not the shipped file: the Cloud Brocade people
only (the other seven left out with `:leave-out`), no calendar, Tunggiya starting with the
consort, Sun and Qiuyue starting by the pavilion, and their goals rewritten to go and look at
once (Sun into the closed room, taking Qiuyue as a witness; Qiuyue to search the bedchamber).

**Seen:**

- **A knower found the person inside.** Sun walked into the closed room in the first round and
  met Hongxing there. He learned who she is by meeting her: the room was in no bedroom list,
  and no request held a "joins" line (both fixes of section 13 held; every `:agent/spawned`
  was the GM's only). He swore her to silence, wrote it in his journal as leverage, and
  pressed Tunggiya with it for three rounds.
- **A real judge didn't find someone in an unknown place.** Qiuyue, asked along, followed to
  the bedchamber and looked for Sun twice with `find-person` while he stood in the room behind
  the wardrobe: not found both times, and she waited an hour for him.
- **The neutral phrase, three times**, each to Qiuyue: Sun going "to somewhere you don't know
  of", Sun coming "from somewhere you don't know of" into the bedchamber she stood in, and
  Tunggiya going there from that bedchamber. She took the last as "Noble Lady Tunggiya has gone
  out somewhere" and reported it so to her mistress.
- **No leak.** No request to Fuca or Qiuyue held the room's id or name, Hongxing's name or the
  quilt, and no hidden item's id reached anyone who doesn't know it (all 106 agent calls).

**What it shows of the gaps:**

- **Told, and still not knowing** (section 7, learning from talk). Sun spoke of "a hidden maid"
  and "a room behind your wardrobe" before Qiuyue, and her thoughts had "someone hidden behind
  the wardrobe" from then on. Her table didn't change, so she still couldn't see or enter the
  room. She didn't try, so no turn was lost to it here; a bolder character would have been
  refused a walk to a place she had every reason to believe in.
- **Standing in the room while someone goes through the wardrobe** teaches nothing, as decided
  (section 2). It read oddly once: Qiuyue watched Tunggiya leave the bedchamber for
  "somewhere" with no door but the one she came in by.

**Still not seen:** a `find` that comes on a hidden thing (`:item/search-rolled`). Qiuyue
judged searching a lady's room beneath her and dropped the goal in her second turn, so the
letter was never looked for. Nor a non-knower led into the room: Sun asked Qiuyue to come
with words alone and walked off without her. All the `:knowledge/learned` events of both runs
are from the start. `find` on a hidden thing is covered by the mock tests
(`test/manor/hidden_find_test.clj`) only.
