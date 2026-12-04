# Intrigue and other settings: open items (handoff, 2026-11-20)

What is left open after a session on making the simulation work in settings with more scheming
than the manor, starting with the Qing palace. It records what was found, what the user decided,
and what still needs research. **Nothing here is designed or approved**: each item is a question
for its own session. Read `AGENTS.md` first.

**Updated 2026-12-01:** item 6 is partly built (a walk or journey can be stopped by a person or
by a door); what that changes is noted under items 1, 3, 6 and 13. The other items are as they
were.

## What exists now

- `palace`: the five-person skeleton, the documented example of a new setting.
- `palace-court`: the same setting written for rivalry with content only (two consorts' palaces,
  eleven people, conflicting starting goals, starting grudges, secrets with things that prove
  them, a shared store, dated occasions). No mechanics of its own.
- Two real runs, one each: `old-test-runs/palace-baseline-2026-11-20`
  (`palace-baseline-run-review.md`) and `old-test-runs/palace-court-haiku-2026-11-20`
  (`palace-court-run-review.md`).
- Written text (`read`, `write`, the reader judge) merged the same day: `docs/archived/written-text-design.md`,
  roadmap B29.
- Since then, for item 6 (2026-12-01): a walk or journey follows a path and can be stopped on it
  (`docs/archived/traversal-design.md`, roadmap B30), doors and gates exist as records between two places
  (`docs/archived/between-design.md`, roadmap B31), and `palace-court` has four such records and a key.
  Real runs: `old-test-runs/traversal-palace-court-2026-11-30`, `traversal-keepers-2026-11-30`,
  `traversal-reaction-2026-12-01`, `between-first-run-2026-12-01` and
  `travel-legs-first-run-2026-12-01`.
- Tests no longer assert shipped worlds' content, so these worlds can be rewritten freely
  (`test-coupling-audit.md`; the rule is in `docs/scenario-authoring.md`, "Stable test conditions").

## Open items

### 1. Hidden aspects and concealment

**Found:** nothing can be hidden. Aspects are public; a closed container isn't locked, and `take`
and `find` reach inside without discovery; `look` shows what a person carries. So hiding a thing
in a room or in another thing, a tampered drink, a forged seal or an altered ledger don't exist.
Poison needs nothing else: a `spend-time` judge could already adjudicate eating or drinking
something, if a fact about it could be private.

**The user:** agrees with the assessment; nothing is to be built without more research.

**Start from:** `concealment-and-knowledge-investigation.md` (its options in section 9 and
decisions in section 11). It must not change how the manor behaves where nobody authors a secret.

**Since (2026-12-01):** a room can now be locked (item 6), but a container still can't: `take`
and `find` reach into a closed box as before. A locked box wants the same treatment as a locked
door, on items.

### 2. Overly pro-social agents

**Found:** not significant in itself; mostly downstream of setting and scenario. The skeleton
produced a morning of errands and warm judges; `palace-court` produced rivalry, a bribe attempt,
guarded secrets and cold relations.

**Caveat:** one run each, and both content and model changed (deepseek, then Haiku). The manor's
warm relations were not re-tested. A fair check is the two scenarios on one model, or a manor
world given the same kind of content.

### 3. Private talk, eavesdropping and sneaking

**Found:** `whisper` is one line to one person and can't be combined with `say` in a turn;
`converse` is always heard by everyone in the room. A secret conversation is nearly impossible, and
nothing can be heard from another room. In the `palace-court` run every secret was spoken before
bystanders, who noted it; nobody moved rooms or sent anyone away first (the review's "No private
conversation"). Whether agents register who is listening is not settled.

**The user:** needs significant exploration and design. Disagrees with the suggestion of authored
listening places (screens, thin doors). Listening in probably needs a judge and a roll (can this
be heard from there, and how likely is being noticed), but what is possible and desirable is to be
explored. Sneaking (moving or acting unseen) has not been discussed at all.

**Since (2026-12-01):** moving now has a path, and someone engaged in something on it may stop
the mover (item 6), so there is something to sneak past. Sneaking itself is not built: it is
left as one more fact for the decision model to weigh (`docs/archived/traversal-design.md`, section 1).
People in the places a walk passes through still don't see the walker go by unless they stop
them (its 3.9). A record between two places with no way between them (a window) can be written
and is seen from both; nothing is heard or seen through one.

### 4. Groups that are not a collection of agents

**Found:** an off-stage family, board, office or court can only be a line in the setting paragraph
or a GM instruction. The manor wants this too (a neighbouring house, a county body).

**The user:** agreed it would be useful to other mechanisms; needs significant exploration.

### 5. External motivations and stakes

**Found:** the manor lacks goal-directed behaviour for want of anything to gain or lose; the
skeleton palace the same. `palace-court` got stakes from authored scarcity and dated calendar
entries the GM is to decide, but its first such decision fell after the run, so an authority that
acts is untested.

**The user:** did not like the proposed mechanism (a party holding judged regard, deciding outcomes
at calendar dates); to be studied further. The user's own starting idea for the manor: hosting
guests to gain favour in abstracted business or political dealings.

### 6. Access to places: partly built (2026-12-01)

**The user:** wants to pursue telling agents where they should and shouldn't be. Three cases to
keep apart: allowed; not allowed but possible; possible only by breaking in or subterfuge. Locked
and barred places need more research, and there are further issues here to explore in detail.

**Evidence:** in the mock day a stall keeper walks into a consort's hall; in the real run a consort
was led out of the gate to a market stall (the review's "The consort at the stall").

**Built**, with no access lists and nothing that reads a door's state in code: whether someone is
stopped is judged each time, from who they are, what they carry and who is with them.

- **A walk follows a path and can be stopped on it** (`docs/archived/traversal-design.md`). The people
  engaged in something in the place left, the places passed and the destination are put to a
  decision model, which says for each whether they would halt this walker. A stopped walker
  stands in the stopper's place, and the stopper answers at once: `let-pass` or `stop-them`. A
  walk with nobody and nothing on its way is as it was, with no model call. Keeping a place is
  a `spend-time` there ("keeping the hall against Cloud Brocade's people"); nothing new is
  authored.
- **Doors and gates** (`docs/archived/between-design.md`): a record between two places with a
  description and aspects and no mechanics, written only where something turns on it, and seen
  from both places. One on a walk's way is asked about like a person; stopped by one, the walker
  stays in the place before it and nobody reacts. A key is simply carried: the decision model
  reads what the walker has. A judged act or job at either place can change a record's aspects
  (unlock, bar), with no new tool.
- **`travel` checks its way the same way, one timed journey a call** (traversal design, section
  16). It used to go anywhere reachable with nothing asked, which is how the gate was passed.
  On a way of several journeys the traveller stands at each stage and travels again.

**Seen with real models:** keepers put in place stopped the people they were keeping out and let
their own household by; a locked door stopped the man without its key and let its holder
through; a judged act unlocked it and the next walkers passed; people who had a message for
someone stopped that person and nobody else. Stopped walkers understood and changed course.
On a journey (`travel`): the gate of the inner court was asked about and passed while open; once
barred it stopped a maid coming back in and her mistress going out, and the maid waited and came
in when it opened; a man waiting for her on the way stopped her before she set out, and let her
go once she had answered; a way of two journeys was made in two calls each way.
**Not seen:** anyone barring or locking a way, or meeting one barred against them; anyone forcing
a door or getting round one; a judged action (`take-hold`) used on someone stopped. In the
journey run the gate was barred by the operator, not by a character.

**Of the three cases:**

- *Allowed*, and *possible only by getting past something or someone*: covered by the above, as
  far as a door or a keeper goes.
- *Not allowed but possible* (improper, with nobody and nothing in the way): unchanged. Nothing
  tells an agent where they belong beyond the scenario's own text, and a place nobody keeps
  stops nobody. By the user's choice this is left to the agents and the scenario; whether that
  is enough has not been looked at.
- *Breaking in or subterfuge*: not built. See below.

**Still open:**

- **Ways in that aren't on the map** (a window, over a wall): movement as the outcome of a
  judged act. A record between two places with no way between them is what such a judge would
  read; nothing uses it yet.
- **Forcing or working on a door alone.** `act-on` needs a person to act on, so someone alone
  at a door has only `spend-time` (half an hour at least). Left as it is by the user for now;
  `act-on` may take other things later.
- **Sneaking past a keeper**, and going round an obstacle by another way (the shipped maps are
  nearly trees, so there is rarely one).
- **Who counts as a keeper.** Only someone engaged in an activity: a guard standing idle, asleep
  or hibernating stops nobody, so a guard has to be kept out of hibernation, and in the first
  run the man asked to keep a hall left it at once for other business.
- **Doors that differ by side or go one way** (bolted from within, a drop), and a judge making
  a record where there was none (a barricaded doorway).
- **Other ways of moving** aren't checked: arrivals from elsewhere, the operator's and GM's
  placing, the hibernation routine. Followers and people taken go with their leader, so they
  are covered by the leader's check.
- **What crosses a shut door anyway:** `call` is heard through the whole area, and
  `find-person` says where anyone within walking distance is.
- **No trace.** Someone who got in and out unseen leaves nothing to find later.
- **Locked containers** (item 1).
- The smaller faults and doubts from each real run are in the two design documents (traversal
  sections 10, 14 and 15; between section 11): a few keeping cases near the decision threshold,
  a stopper's activity after a reaction, a wrong reason when a record is named as a person.

### 7. Judges of conversations

**Found:** in the two runs the relations and inner-state judges follow the situation: warm where
events were mild, cold where they weren't. Folds into item 2. Ideas raised and not tested, probably
not needed unless a manor run still reads too warm: showing judges each person's goals, judging
each member separately, a judge model of another family.

### 8. Written text follow-ups

Roadmap B29 has the list. For intrigue: reading and writing are seen by everyone present; what was
read isn't remembered unless noted that turn; judges don't see `:text`; the fixed reader judge
hasn't been seen in a full run. `palace-court`'s ledger, register, pledge slip and letters have no
`:text`, so a `read` of them is answered by the reader judge; giving them real words is content
work.

### 9. A longer `palace-court` run

Ten rounds was one morning. Not reached: the authority's first decision (noon on the 21st), a
search of someone's box, anything at night. Start later (`:start`) rather than play up to it; an
eleven-person cast on Haiku cost about $0.07 a round. Needs the user's go-ahead.

### 10. Separate households

Both palaces share one account and one set of appointers (`docs/archived/settings-design.md`,
decision 2). Related to item 4, but a structural job of its own.

### 11. English examples in shared prompts: done, except the architect's

Shared judge and rules templates illustrated with English household examples, some using names of
characters in shipped worlds. Made setting-neutral the same day (the user's choice of option 1
below); the table is what they were. Left: the architect's templates, sent only where there is an
architect's office; code docstrings and `dev/plain_cases.edn`, which no setting's model reads as
instructions. If more turns up, it is a clean-up of its own.

### 12. Things named in prose that don't exist

A situation or circumstance that names a particular thing ("the ledger in a locked camphor box")
with no item behind it costs rejected turns until `find` makes one (the baseline review). An
authoring check, not a mechanic.

### 13. Smaller

- Following agreed for one walk lasts until ended, and took a consort out of the palace. Still
  so: a follower goes with the leader and is judged as part of the leader's party (item 6), so
  a gate would now be asked about, but the follow itself still lasts.
- Conversations repeat the same order and acknowledgement three or four times.
- The Opus worker's list of what content alone couldn't express in `palace-court` was never
  written (it ran out of time); items 1, 3, 5, 6 and 10 are what the run showed instead.
- `:max-queries` now defaults to 20 (with written text).

## Examples in shared prompts

Templates under `resources/prompts/` that every setting is sent, as they were before the
clean-up: the English examples they had.
Those marked * reached the palace runs (the `:tools` interface); the `plain/` and `interpreter/`
ones reach only `:plain` runs.

| Template | Example |
|---|---|
| `judges/relations.md` * | "Mrs Thorne scolded you for spilling the sugar" (Mrs Thorne is a character of `claudeworth-medium`) |
| `judges/recommendation.md` * | "a cook for the manor", "a piano tuner", "the village's own sweep is the sweep to recommend", "the town or village they live or work from" |
| `rules/sections/sending-for.md` *, `docs/contacts/recommend.md` * | "a housemaid wanting a place", "a joiner to mend the stair tread", "someone to sweep the chimneys" |
| `judges/scene.md` *, `judges/tidy.md` * | "a bag of sugar on the pantry shelves", "a hundred-year-old bottle of port", "a pantry's plate book, a kitchen slate", "soap in the scullery" |
| `judges/activity-check.md` * | "serving at table, then washing up in the scullery; raking the grate" |
| `judges/post-check.md` * | "the master may move the butler", "the cook dismissing the vicar", "the earl made scullery maid by the footman" |
| `judges/works.md` * | "a strong manservant, such as a footman" |
| `docs/items/write.md` * (new) | "Letter to Mrs Ash" (no such character; `lodge` has a Mrs Ashby) |
| `judges/plan-check.md`, `rules/sections/building.md`, `docs/architect/draw-plans.md` | sculleries, larders, parlours (sent only where there is an architect's office, so not in the palace) |
| `plain/rules/sections/sending-for.md` | "recommend a housemaid wanting a place for Lord Baronsworth" (no such character) |
| `interpreter/guide.md`, `interpreter/several-things*.md`, `plain/agent/turn-closing*.md`, `plain/agent/preamble-chain.md` | Fenwick (the butler of `claudeworth-small`), Briggs and Pugh (tradesmen of the Claudeworth worlds), the kitchen, the larder, the range |

Why they are there, and the options:

**Why.** `docs/archived/settings-design.md` section 4 sorted every prompt into three groups and
put the judges' instructions in group A, "already neutral: no change", on the ground that their
examples "are illustrations, not assumptions"; only text that *assumed* England was reworded or
parameterised. Templates written since (relations, recommendation, the plain interface, written
text) followed the same habit, and some borrowed a name from the world being tested at the time.
The planned check, reading the palace's prompts and a short real run, was done only now.

**What is and isn't known.** No palace character or judge used an English example in either run.
That is two short runs: an example can still pull a judge's sense of what is ordinary. The names
are a different matter from the flavour: in the world whose character it is, a judge or the
interpreter reads an example about a real person ("Mrs Thorne scolded you") beside the true record
of that person.

**Options; (a) was chosen and done, with the test.** (a) Setting-neutral examples in the shared templates, with no proper
names. (b) Examples as pack fragments or `setting.edn` parameters, as `invitation-examples.md`,
`{{invite-example}}` and `{{everyday-things}}` already are. (c) Leave the flavour and remove only
the names of shipped characters. A test could keep names out: no template under
`resources/prompts/` contains the name of an agent in a shipped world file (a check of structure,
not of prose).
