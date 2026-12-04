# Containers as stores: design

**Status:** design agreed with the user on 2026-11-10; phases 0 and 1 built (2026-11-11), the rest not. Each phase below has its
own status line; update it as work lands. Section 9 says where to start.

Read `AGENTS.md` first, then "Items", "Stores" and "Work and the judge" in
`docs/scenario-authoring.md`, and `docs/archived/stores-and-aspects-design.md`, which this changes: its
decision D4 ("a store is a fixed item with a `:store` field; a container holds tracked things; an
item may be both") is replaced by "every container is a store".

## 1. Why

The evidence is `runs/claudeworth-small-20261110-131008`, rounds 3 to 12.

- Fenwick bought an 8 lb sirloin, a leg of mutton, sausages and marrow bones, carried them home
  and put all four in the meat safe (events 746–749). The safe is a closed container, not a
  store, and the world file gave it the aspect `state "empty"`.
- Putting things into a plain container changes nothing but where they are. No judge runs, so
  "empty" stayed, beside a full contents list. The larder shelves, a store, kept
  `lacking "flour, meat, eggs, vegetables"`.
- The cook opened the safe and saw the meat (round 7). One round later `look` showed her the
  safe only as closed with `state "empty"`, and the shelves as lacking meat, and she began to
  doubt it.
- Her next job was in the kitchen. The scene judge sees a store's aspects but not its tracked
  contents, and nothing inside a closed container the job didn't name. It saw "lacking meat"
  and no meat in the scene, and wrote in the work summary: "there was no beef in the larder to
  set out, the butcher's meat never having reached the kitchen" (event 1334). A second judge,
  shown the safe as `state "empty"` with no contents, added "no meat in the safe" (event 1761).
- Agents read work summaries as fact. The cook taxed the butler, the butler accused the butcher
  of letting a stranger take the meat in his name, and bought a second sirloin for 7s 9d. The
  first one was in the safe throughout.

The causes are structural, not a bad answer from a model:

1. **Two kinds of thing that hold things.** A store has `stock` and `lacking` that judges keep
   up; a container has contents that are exact but hidden from judges, and any aspect about its
   contents goes stale because nothing updates it. Which kind a thing is was decided once, in
   the world file.
2. **Stores can't be made or changed.** No code creates a store or changes `:keeps` or
   `:serves` after the world loads, and works refuse a store as a target. A kitchen built during
   play can never have one, and shelves can't change what they're for.
3. **Judges see less than the truth.** The scene judge and the finder are given a store's
   `keeps` and aspects but not what is tracked inside it, and the scene judge sees nothing
   inside a closed container unless the job names it.
4. **A closed container looks the same to an agent whether it holds four things or none.**

`docs/archived/stores-and-aspects-design.md` begins with the same failure a month earlier (a pantry
started as "clean, empty", and the household concluded there was no mustard). Stores fixed it
for the things declared as stores. This design fixes it for everything that holds things.

## 2. Decisions (the user's, 2026-11-10)

- **C1. One kind.** Every container is a store. There is no `:store` field and no `:keeps`.
- **C2. What a container shows.** A container is still an item, and is shown to agents and
  judges as that item with its `stock` (what it generally holds), its `lacking` (what it has
  run out of) and its `contents` (the tracked things in it).
- **C3. No restriction on which containers.** A trunk, a basket or a snuff box may have stock
  as much as a set of shelves; it travels with the thing. (Useful later for carts and motor
  cars.)
- **C4. A tidy judge keeps the summary true.** A container whose contents change is marked
  dirty, and a narrow judge then updates its contents, `stock` and `lacking`: it may compress
  an assortment of minor things into stock, and keeps expensive or important-looking things
  separate. For now it runs whenever containers were changed; if that proves too many calls,
  batch it over several rounds.
- **C5. `:serves` is no longer used.** Work in the kitchen can't draw on the larder next door:
  things are carried through, or the work is done there. The code path may stay dormant in case
  it is wanted back.
- **C6. Closed containers stay, for now.** An agent sees a closed container's contents only
  with `open`, but is told that it holds things. Judges and `find` see everything. Finding
  things comes before hiding them; if closed containers still cause trouble, change or drop
  them.
- **C7. `stock` and `lacking` stay aspects**, two of an item's four, not separate fields.
  There is one length limit for every aspect, none of its own for `stock`: judges are advised
  100 characters (80 today). The hard limit stays 200.
- **C8. Stock attached to a room itself** (a heap of things on a floor) is left out for now.
- **C9. Absorbing always states the stock.** A judge that absorbs a thing into a container
  gives that container's `stock` in the same answer. It may be the phrase it already has: a
  gold coin thrown on "an enormous pile of coins" leaves an enormous pile of coins. The point
  is that the judge has looked, not that the words change.
- **C10. What may be absorbed stays as it is for now** (consumables and things drawn from
  stock), with a plan to widen it (section 6).
- **C12. The judge weighs each consumable before absorbing it.** That code allows a thing to
  be absorbed doesn't mean it should be. A bottle of hundred-year-old port is consumable, and
  folding it into "wine" loses it; the same bottle put in a bin that already holds a great
  many like it may well go into that bin's stock. This is the judge's call, asked for in its
  instructions and not checked by code (section 5).
- **C11. The tidy judge is skipped only when code knows it could change nothing** (section 5).

## 3. The model

An item with `:container` (`:open` or `:closed`) holds things. That is the only kind.

```clojure
{:id "meat-safe" :name "Meat safe" :place "larder" :fixed? true :container :closed
 :desc "A wooden meat safe with gauze sides."
 :aspects {:repair "the gauze torn"}}                       ; holds nothing yet: no stock aspect

{:id "larder-shelves" :name "Larder shelves" :place "larder" :fixed? true :container :open
 :desc "Slate shelves along the larder wall."
 :aspects {:stock "some tea, a little sugar, half a loaf and a piece of cheese"
           :lacking "flour; eggs; vegetables"}}
```

What a container holds is the sum of two things, and nothing else:

- its **contents**: the tracked items whose `:in` is its id. These are exact.
- its **stock**: untracked things, described by the `stock` aspect. A container with no `stock`
  aspect has no untracked things in it.

`lacking` records what people would look for in it and not find. It is a note against false
assumptions, not an inventory.

Changes from today:

| Today | After |
|---|---|
| `:store {:keeps … :serves …}` on fixed items | removed; `(items/store? it)` goes, and its about 35 call sites test `:container` instead |
| a store "holds everything it `keeps` unless its aspects say otherwise" | a container holds its contents and what its `stock` says |
| a store must be `:fixed?` and not `:consumable?` | no such rule (C3) |
| stores without `:container` (the coal heap, a tool rack) | they get `:container :open` |
| `stock` and `lacking` allowed on anything | reserved keys: the world-file check and the judges' checks refuse them on a thing that isn't a container |
| `:drawn-from` names a store | names a container; unchanged otherwise |

**What ordinary work may assume.** Without `:keeps`, the scene judge's existing rule carries
more weight: "infer everyday objects, materials and tools reasonably available in the location
and setting, unless the supplied state says otherwise." That stays, and covers the everyday
supplies such a place would ordinarily have, with one addition: what is unusual, costly,
special or one of a kind is to hand only if it is tracked or a `stock` says so. A kitchen has a
wooden spoon, eggs and a bit of cheese; it has an 8 lb sirloin or a foreign cheese only if
someone brought one. (Revised 2026-11-11 by the user: the first wording singled out food and
fuel, which left an omelette refused for want of eggs.)

**`:serves` (C5).** No bundled world uses it after phase 1 (nine entries across five world
files are removed). The simplest way to keep it recoverable: `:serves` becomes an optional key
on the item itself, still honoured by the one function that answers "which containers are in
scope here" (today `items/stores-for`), covered by one small test, and described in
`docs/scenario-authoring.md` as unused. If that turns out to cost more than a few lines, delete
it instead.

## 4. What each reader sees

**Agents, every turn** (`views/add-to-view`). Today stores are a separate `here.stores` list
and are left out of `here.items`. After: one list, `here.items`. A container's entry has its
id, name, `fixed` if it is, and of its aspects only `stock` and `lacking` (the rest still need
`look`), then:

- an open one: `contents`, as now;
- a closed one: `closed: true` and `holds`, the number of things directly inside it. So the
  meat safe reads `{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":4}`,
  and an empty one `"holds":0`.

**Agents, `look` and `open`.** As now, without `keeps`. A closed container in `look` has
`holds` too. Where a container has `stock` and no tracked contents, `contents` still reads
"Nothing else of note"; where it has neither, it is an empty list, which is now true.

**The scene judge** (`work/scene`, `judge/judge-request`). Today: `focus` (named things and
what's in them), `carried`, `also_here` (at most 12 other visible things, never inside closed
containers) and `stores` (id, name, aspects, keeps). After: `stores` becomes `containers`, every
container at the job's place, open or closed, each with its aspects and its contents at any
depth (id, name, aspects; `desc` only for things in `focus`). All of these are in reach: the
judge may change, use up or absorb them without the worker having named them. The instructions
gain two rules:

- Something that isn't in the scene is out of scope, not proved absent. Never say that a thing
  is missing, was not delivered or never arrived because it isn't listed; say only what the
  work did with what is here.
- Things in a closed container the worker didn't name are there to be used if the work would
  naturally go to them. Don't describe their being found in the summary unless the worker
  would have opened it.

**The finder** (`find/finder-request`). `here` gets every container at the place with its
contents, as above; `stores` goes. `found.from` and `lacking` name any container here with a
`stock` or `lacking` aspect. "Stores hold everything they keep unless their aspects say
otherwise" becomes "a container holds what its `contents` and `stock` say".

**The steward**: see phase 3.

The checks that today avoid telling a judge about unseen contents ("still holds things not
shown here", `absorption-problem`'s generic wording) can say plainly what is inside.

## 5. The tidy judge

It replaces today's quick put-away job (`actions/put-in-events`, the `:quick?` job, the scene
judge's "Quick job" row).

**Marking.** The world gets `:items-dirty`, a set of container ids, kept by the reducers so it
replays. A container is marked when a deterministic action changes its contents with no judge
involved: `put-in` into it; `take`, `give` or `put-down` of something out of it; goods or
belongings added straight into it. Changes a judge made itself (the scene judge's `made … in`,
`gone`, `absorbed`; the finder's `from`) don't mark it: that judge had the chance to set the
aspects in the same answer.

**When.** At the start of the next round, before the jobs that end then are judged, one call
per place that has dirty containers, the places in parallel. A dirty container that is carried
counts at its holder's place; while the holder is travelling it waits.

**Skipped without a call** only when code knows the judge could change nothing: no container
at the place has a `stock` or `lacking` aspect, and no dirty one holds anything absorbable. The
marks are cleared by an event all the same. Today that covers, say, a letter put in an empty
desk: a letter isn't consumable, so it can't be absorbed (section 6). As more things become
absorbable the skip will apply less and less, and it can go when it no longer saves anything.

**What it sees.** The place (id, name, desc, aspects); every container there with its aspects
and contents, the dirty ones marked; the last few narrated lines of what was put in and taken
out there (`find/place-history`, which exists). Not the people, their inner state or the
conversation.

**What it may answer** (tool `tidy`, checked with the existing `judge/checked-verdict` parts):

- `absorbed: [{thing, into}]`: an item inside a container here becomes part of that container's
  stock. Only absorbable things (section 6); a container goes only with all it holds.
- `changes: [{thing, aspect, value}]`: only `stock` and `lacking`, only on containers here (any
  of them, not just the dirty ones, so that the shelves' "lacking: meat" can go when the meat
  went into the safe beside them).
- Every container named by an `into` must have a `stock` entry in `changes` (C9). Its value may
  equal the present one; it can't be empty. The check is the same for the scene judge and the
  steward. A `stock` entry that repeats the present value is not recorded as a change.
- `summary`: for the record (the operator) only.

Its instructions, in outline: for each thing, ask whether anyone would later want that
particular one (C12). Keep as a separate thing what someone will fetch, serve, hand over or
account for: tonight's joint, a parcel, anything costly, rare, old, personal or one of a kind,
judged from its name, description, aspects and owner. Fold in plain supplies, more readily the
more separate things the container holds. A fine thing may be folded in only where the stock
is already a collection of its like (one more bottle in a bin of the same vintage), and then
the `stock` phrase must still say what the collection is, so that one can be drawn out again.
When `stock` changes, keep what it already records that is still true; drop a `lacking` entry
once the thing is kept anywhere at this place; an empty answer is normal.

The scene judge's and the steward's instructions get the same test for their own `absorbed`
(phases 1 and 3). It is a matter of instructions only: no word lists or patterns in code.

**What it emits.** `:items/tidied`, visible to the operator only, with the absorbed things, the
aspect changes and the container ids whose marks it clears. Nothing is narrated to the
characters: they see the result in their view. This also removes one source of judge prose
that agents take as fact ("she stood back well satisfied that the larder was in order").

**Mock.** Deterministic, as `judge/mock-put-away` is now: absorb the absorbable things in dirty
containers, add their names to `stock`, and drop `lacking` entries that match a name by whole
word.

## 6. What may be absorbed

**What "consumable" means today.** `:consumable?` is a flag on an item, set when the item is
made and never changed after:

- by the shop appraiser for bought goods: "used up in use (food, drink, fuel, candles, soap,
  polish, matches)", false for things that last;
- by the scene judge for a thing work makes, and the finder for a thing found (each must say);
- by the belongings writer and by world files.

Code uses it for two things only. A judge may use a thing up (`gone` with no `on`) only if it
is consumable; and `items/absorbable?` is: not fixed, not a store, and either `:consumable?` or
`:drawn-from` (a thing that isn't consumable but was drawn out of a store's stock, such as a
pan taken from the dresser, which may go back). So today "consumable" stands in for "minor
enough to stop tracking", which it only roughly is: a bought saucepan is tracked for ever, and
a case of the baron's best port could be folded into "wine".

**For now (C10).** The rule stays: not fixed, not identity-bound (`:contact-id`, `:waiting`;
`:order-id` was on this list until 2026-11-11, see below), and `:consumable?` or `:drawn-from`; a container only with everything inside it,
and not while it has a `stock` aspect of its own (its stock would be lost). The same rule
serves the scene judge, the tidy judge and the steward. The steward may still clear away goods
left `:waiting` at a shop and plainly forgotten for days, with `gone`, as before phase 1: its
candidates and what it may use up come from `items/clearable?` (unfixed, consumable or drawn
from stock, not a container with stock of its own, identity-bound or not), while its `absorbed`
uses `absorbable?` alone, so a waiting parcel is never folded into stock.

**The plan to widen it** (phase 3, after a real run has shown how the tidy judge behaves):
any movable thing may be absorbed unless code has a reason to keep it. The reasons become the
special cases, replacing the consumable test:

- a mechanic tracks it (identity-bound, as now);
- it is fixed;
- it is someone's own: `:owner` is a person, not the household or a shop (a watch, a letter, a
  trunk of clothes). Only its owner's own containers could absorb it, if anything;
- it was added or changed too recently (the steward's `idle-hours`, which exists);
- it holds things, or has stock, that aren't going with it.

Within what code allows, the judge decides what is worth keeping separate (costly, one of a
kind, expected by someone). Code has no notion of value to check that with; a price recorded
on bought goods would give one, and is not planned here. `:consumable?` would then mean only
"work may use this up".

## 7. World files and prompts

**World files.** 43 stores in five bundled worlds, and the test fixtures, are edited by hand:

- `:store {…}` is removed; an item that had it and no `:container` gets `:container :open`.
- What `:keeps` said moves into `stock` where the stock aspect was a general phrase:
  `:keeps "hammers, tongs, punches, files, iron stock and small iron fittings"` with
  `stock "the usual smithing tools and iron to hand"` becomes
  `stock "the usual smith's tools, iron stock and small fittings to hand"`.
- A container that holds nothing has no `stock`. No aspect of any container says what is or
  isn't in it by any other key: `state "empty"` goes from both meat safes and the test sugar
  jar.
- The world-file check refuses `:store` with a message naming this document, and refuses
  `stock` or `lacking` on a thing without `:container`.

`docs/scenario-authoring.md` gets the rule: a container's contents are described only by its
`contents`, `stock` and `lacking`; never write "empty", "full of" or what's inside into another
aspect, the name or the description (the same rule as "no state in names" in
`docs/archived/descriptions-design.md`).

**Prompts** (and `docs/prompts.md`): `rules/sections/things.md`, `docs/items/open.md`,
`docs/items/put-in.md`, `docs/items/spend-time.md`, `judges/scene.md` (the Quick job row, the
`stores` bullet, "Items returned to stock", `made … from`), `judges/finder.md`,
`judges/steward.md`, the tool descriptions under `judges/tools/`, and a new `judges/tidy.md`.

**Other code that tests for a store:** `works.clj` refuses a store as a work's target ("a store
of supplies, which can't be worked on"); that goes, so the meat safe's gauze can be mended by a
work. `post.clj` refuses to send one; it keeps refusing fixed things only.
`activity_check.clj`, `scene_inspect.clj` and the panel list stores; they list containers.

## 8. Phases

Each phase is mock-tested and leaves `clojure -M:test` passing. Replay must reproduce the
world: the dirty marks are reducer state, and the tidy judge's answer is recorded as an event.

**Phase 0: the small fix. Status: done 2026-11-11, mock-tested; no real run yet.**
What was built, and where it differs from the steps below:
- `items/containers-at`: every container lying at a place, followed by all it holds at any
  depth, open or closed. The scene judge gets it as `containers` (each container not in focus
  and not a store, with its contents; a store's contents too, the store itself staying under
  `stores`), without descriptions, closed ones marked `closed: true`. `also_here` now lists
  only loose things (not containers or what is in them), still at most 12. The finder's `here`
  is likewise loose things and what people here carry, with `containers` beside it. `stores`
  is unchanged in both, as step 3 says.
- Everything under `containers` is among the judged things: it may be changed, used up or
  absorbed without the worker naming it. `contents-problem` and `absorption-problem` name what
  is left in a container when the judge was shown all of it (always, for the scene judge);
  the steward still gets the generic refusal, since it isn't shown what it didn't ask about.
- Agents: a closed container shows `holds` (things directly inside, 0 when empty) in the
  per-turn view, `look` and `open` (for inner closed containers). Any container shows its
  `stock` and `lacking` under `aspects` in the per-turn view, stores apart (`here.stores` is
  unchanged until phase 1). `rules/sections/things.md` and `docs/items/open.md` mention `holds`.
- The two scene instructions are in `judges/scene.md`; `judges/finder.md` gets the same
  points (a listed thing in a container is here and answered `existing`; not being listed
  isn't proof of absence).
- World files: `state "empty"` is gone from both meat safes (the medium one keeps
  `cleanliness "clean"` from its old "the gauze clean") and the test sugar jar (whose desc said
  "Not a grain of sugar remains inside"). Beyond step 1, six closed non-store containers stated
  untracked contents in their desc; the phrase moved into a `stock` aspect and the desc was
  trimmed to the object: claudeworth-small `plate-box`, `butlers-trunk`, `bedroom-chest`;
  claudeworth-medium `christmas-decorations`, `escritoire` ("her letters, bills and the
  household books"). `guest-wardrobe` lost "kept empty" and got no stock. Purpose phrases
  ("for the consort's ornaments", "racks for guns") were left alone. The other worlds and the
  fixtures had nothing to change.
- The authoring rule is in `docs/scenario-authoring.md` under "Writing names and
  descriptions", with `holds` and `containers` described where the view, the scene and the
  finder are.
- Tests: `containers_test` (`the-judge-sees-inside-closed-containers`,
  `the-judge-absorbs-from-closed-containers`, `holds` and the two aspects in the view and
  `look`), `find_test`, `items_test` (`scene-scope-and-cap`) and `consumables_test`
  (`using-up-a-container-never-orphans-its-contents`), the old hidden-contents assertions
  rewritten to the new behaviour.
Independent of the rest, and enough to have prevented the sirloin story.
1. Remove `state "empty"` from the meat safes (`claudeworth-small.edn`,
   `claudeworth-medium.edn`) and the test sugar jar; add the authoring rule.
2. Agents see `holds` on a closed container (per-turn view and `look`).
3. The scene judge and the finder see what is inside every container at the place, as section 4
   says, with today's `stores` list otherwise unchanged; the two new scene instructions.
4. Tests: a closed container's contents reach the judge request and the finder request; the
   agent view shows `holds`; the hidden-contents tests in `containers_test` are rewritten.

**Phase 1: one kind. Status: done 2026-11-11, mock-tested; no real run yet.**
What was built, and where it differs from or adds to the steps below:
- `:store`, `:keeps`, `items/store?`, `stores-for` and `store-view` are gone. "In scope" is
  `items/containers-for` (every container at the place with all it holds, then those whose
  `:serves` names it) and `items/in-scope?`; `containers-at` stays. The fixed and consumable
  rules are lifted. `items/container-aspects` (`#{:stock :lacking}`) is checked by
  `container-aspects-problem`: in world files and `:init` (items, locations, agents), the judges'
  `changes` (`judge/container-aspect-problem`), `made` and `found` aspects, a finder's `taken`,
  the place reviewer, and works' plans and outcomes. `:store` in a world file is refused with a
  message naming this document.
- `:serves` (C5) is an optional key on a container, honoured by `containers-for` only (about
  ten lines); a judge's `containers` marks such a container `at` its place. One test
  (`items_test/containers-in-scope`, and the consumables and finder fixtures) uses it; no
  bundled world does (`scenarios_test` checks that).
- Agents: one `here.items` list; `look` and `open` have no `keeps`. "Nothing else of note"
  appears where a container has `stock` and no tracked contents, in `look`, `open`, the view and
  a carried container's `contents`; otherwise an empty list.
- The scene judge and the finder get `containers` and no `stores`; `found.from` and `lacking`
  name a container in scope with a `stock` or `lacking` aspect; `made`'s `from` a container
  with `stock`. C9: `absorption-problem` requires a `stock` change, non-empty, for every `into`;
  an unchanged value is dropped from the recorded changes as any unchanged aspect is. `into`
  must be a container that stays. The mock put-away gives the container's own stock phrase (or
  the absorbed names when it has none).
- S2 as worded in section 9 (the user's reading by purpose, 2026-11-11): `stock-left-problem`
  for `gone`; `absorbable?` excludes a container with stock; `works/stock-reason` for a
  removal, at planning, `do-work` and the outcome (`:works/failed` with reason `:stocked`).
- `absorbable?` follows section 6 (identity-bound things excluded, with a reason naming the
  thing); the steward keeps clearing forgotten waiting goods through `items/clearable?` (the
  user's decision, 2026-11-11).
- The steward (until phase 3): its request has `containers`, those in scope with a `stock`
  aspect, without contents (`steward/stock-containers`); it may absorb only into one of them,
  and may give only that container's `stock` (required by C9, which it may repeat). Phase 3
  widens this.
- `put-in` starts the quick job only where a judge could change something
  (`items/put-away-judged?`: the container has `stock` or `lacking`, or the thing or anything in
  it is absorbable); a letter in an empty desk makes no call, as an ordinary container's put-in
  didn't before. The job's key is `:container`, not `:store`.
- Works: a container may be any work's target (`works.clj` no longer refuses a store). An
  `alter` keeps the `stock` and `lacking` the thing has when the work is done (`kept-aspects`),
  not those at planning; the plan check (`judge/kept-count`, `item-aspects-problem`), the scene
  judge's `work.item` and the return judge refuse `stock` and `lacking` in an item, and an
  altered container's planned aspects plus the kept ones may not exceed four (the user's
  decision, 2026-11-11). An alter can't change `:container`, so nothing more was needed there.
  `post.clj` refuses fixed things only.
- `activity_check` sends the containers lying here as `containers`; `scene_inspect` and the
  panel show a container's stock, lacking and any `:serves`, and a place's containers that serve
  it from elsewhere. Job scopes tag containers `[:container id]`.
- The ruleset's aspect-key glosses say `stock` and `lacking` are for containers only.
- World files: all 43 stores edited by hand; the 16 that had no `:container` got `:container :open`;
  `keeps` folded into `stock` (lodge's dresser and cleaning cupboard had no stock, and got one
  from their `keeps`; claudeworth-small's packing crates had only `state`, and got a stock);
  low or missing supplies kept ("the port low", "the seed low", "a few candles"); the nine
  `:serves` removed. claudeworth-small's larder `lacking` became `;`-separated, as the mock
  and the finder expect. `claudeworth-day.edn` no longer names the housemaid's cupboard
  (in the maid's room) from the kitchen, which `:serves` had allowed.
- Prompts: `judges/scene.md` (containers, the rule on what ordinary work may assume (revised later: everyday supplies versus unusual or costly things), reserved keys, C9, C12, S2),
  `judges/finder.md`, `judges/steward.md` (C9, C12, waiting goods), `judges/activity-check.md`,
  `judges/works.md`, `judges/scene-work.md`, `judges/works-return.md`, the tool descriptions,
  `docs/items/open.md`, `docs/items/spend-time.md`, `rules/sections/things.md` and
  `work.md`, and the cook's and cook-general's positions in the england-1904 pack.
  `put-in.md` didn't mention stores and is unchanged. `judges/tidy.md` is phase 2.
- `items/advised-aspect` is 100 (C7); everything that reads it follows, inner state's advised
  value too.
- Tests: `containers_test` (`a-container-with-stock-goes-only-with-its-stock-cleared`,
  `stock-and-lacking-are-for-containers`, `a-portable-container-with-stock`, C9 in
  `the-judge-absorbs-from-closed-containers`, the quick job's skip in `putting-things-in`),
  `items_test` (`containers-in-scope`, `container-checks-and-export`: `:store` refused,
  reserved keys, a portable container with stock), `works_test`
  (`an-alter-keeps-what-a-container-holds`, `a-container-with-stock-is-emptied-before-it-is-removed`),
  `steward_test` (C9, waiting goods cleared but not absorbed), and the old store tests
  rewritten.
1. Remove `:store` and `:keeps`; `store?` becomes "is a container"; lift the fixed and
   consumable rules; reserve `stock` and `lacking`; `:serves` dormant as in section 3.
2. Migrate the world files and fixtures (section 7).
3. One `here.items` list for agents; `containers` for the scene judge; the finder and steward
   requests; `open` and `look` without `keeps`.
4. Rewrite the prompts and `docs/scenario-authoring.md`; mark D4 replaced in
   `docs/archived/stores-and-aspects-design.md`.
5. `put-in` into any container still starts today's quick job (so stock keeps being kept up
   until phase 2 replaces it).
6. Aspect lengths (C7): `items/advised-aspect` 100, `items/max-aspect` unchanged at 200; the
   JSON schemas' `maxLength`, the prompts' `{{advised-aspect}}` and the tests that name 80
   follow. This applies to every aspect, on things, places and people.

**Phase 2: dirty marks and the tidy judge. Status: done 2026-11-11, mock-tested; two small real
checks made (below), not yet a real run in which characters put things away.**
What was built, and where it differs from or adds to section 5:
- Marks (`:items-dirty`, `items/dirty`, `items/mark-dirty`): `:item/put-in` marks the container
  it goes into and the one it came out of; `:item/taken`, `:item/put-down` and `:item/given`
  the container it came out of; `:item/added` its `:in`, except starting items (`init-events`
  sets `:start? true`); `:deliveries/sent-up` the shop container the goods were in. Judge-made
  changes and works don't mark (as section 5 says). A container removed by any path loses its
  mark.
- The pass (`work/run-tidy!`) runs at round start after arrivals, releases, coming to and
  hibernation, just before the jobs ending then are judged; the `ending` jobs are still decided
  before the releases. Places are judged concurrently on one snapshot, and their records and
  events emitted in place-id order, as `finish-jobs!` does for jobs. A carried dirty container
  counts at its holder's place (`items/current-place`) and waits while they travel.
- **Past the cost limit** (not in section 5; decided by the session supervising the build on
  2026-11-11, not yet confirmed by the user): no call is made
  and the marks are kept, since they are world state and the pass runs when the run goes on. A
  place needing no call (the skip) is still cleared. Only a failed answer, after the usual
  attempts, clears the marks with nothing changed (`:items/tidied` with `:failure`, operator-only), so
  one bad answer can't loop. A skip is `:items/tidied` with `:skipped? true`, `:visible-to :system`.
- The request's `containers` keep each thing's `desc` and `owner` (`judge/containers-json`
  drops desc): the instructions ask the judge to weigh a thing's name, description, aspects and
  owner before folding it in. Carried dirty containers are marked `carried`.
- The checks are `judge/checked-verdict` with every container here and all it holds as the
  judged things, plus `tidy/scope-problem` (changes only on containers, absorbed only things in
  one); the schema allows only `stock` and `lacking`.
- `find/place-history` now includes `:item/given` (placed by the container it came out of), so
  the tidy judge and the finder see hand-overs out of containers.
- The quick job is gone: `put-in` emits only `:item/put-in`; `items/put-away-judged?`,
  `:item/work-extended`, the `:quick?` branches, `judge/mock-put-away`, the scene judge's
  "Quick job" row and line are removed.
- The mock shop appraisal (`shop/mock-appraisal`) calls a line consumable when its name has
  candle(s), soap, polish or matches, as the appraiser's rule does; before, every mock purchase
  was non-consumable. The palace mock day's bundle of candles is now folded into the supply
  shelves' stock a round after it is put there (`palace_test`); its charcoal stays a thing.
- Cache report kind `:tidy` (agent `"tidy"`); `dev/prompt_capture.clj` renders `tidy.md`.
- Tests: `tidy_test` (marks by each path and none by judges, replay, the skip, one call per
  place, carried containers, the request, the checks, a failed answer, the cost limit, nothing
  narrated, the larder case), `containers_test` (`put-ins-are-tidied-next-round-without-occupation`,
  `a-put-in-does-not-stop-another-occupation`, `ordinary-container-put-in-needs-no-judge`),
  `palace_test`, `cache_report_test`.
Section 5: the marks in the reducers, `judges/tidy.md` and its tool, the round-start pass, the
skip, `:items/tidied` and its reducer, the mock, and removing the quick job. The cache report
gets a `tidy` kind, so its calls and cost can be counted.

**Phase 3: the steward. Status: the steward's half done 2026-11-11, mock-tested; no real run
yet. Widening what may be absorbed is not done.**
What was built, and where it differs from or adds to the plan below:
- Candidates (`steward-candidates`): old things `items/clearable?` lying at the place, loose or
  inside any container there at any depth, open or closed; never carried; `:order-id` goods
  left out (no longer, since 2026-11-11: see "Goods sent up" below); the idle rule (`idle-hours`, from `:touched`) and the cap per place unchanged.
  A recent thing is never a candidate, so a container holding one is never absorbed whole.
- The request (`steward-request`): after the place, `containers`, every container lying here
  followed by all it holds (`items/containers-at`), each with desc and owner as the tidy judge
  sees them (`tidy/described-json`, shared), and `loose`, the candidates outside any container.
  Candidates are marked `candidate: true`; waiting goods still `waiting`. Without candidates
  both lists are empty, so a place visited only for sleepers costs no more than before. The
  system message and tool stay first for caching. `stock-containers` is gone.
- The checks (`stewardship`): the answer is checked against every container here and all it
  holds plus the loose candidates (`scene-things`). `candidate-problem` refuses `gone` or
  `absorbed` of anything not a candidate, saying when it was shown only for context;
  `tidy/change-scope-problem` (split out of the tidy judge's `scope-problem`) lets the steward
  change any aspect of a candidate or a sleeper and only `stock` and `lacking` of a container;
  then `judge/checked-verdict` as before, with every container here as an `into`. C9 is the same
  check as for the other judges. `checked-verdict` lost its steward-only "stock of the host"
  special case, which `change-scope-problem` now covers. Since the steward sees all a container
  holds, `absorption-problem` and `contents-problem` name what is left in it, as for the tidy
  judge.
- A loose candidate may go into any container here, not only the one it is in (the brief:
  "a loose thing left lying about into the container where such things are kept"). The tidy
  judge still absorbs only things already inside a container.
- Instructions (`judges/steward.md`, the tool description): the tidy judge's lines on the
  three parts of a container, C12, C9 and S3, plus that these things have lain untouched for a
  long time, so plain supplies may be folded away more readily, and that a loose one may go to
  the container where such things are kept. Clearing away, waiting goods, sleepers, inner state
  and physical recovery are word for word as before.
- Mock (`mock-steward`): absorbs each absorbable candidate whose whole subtree is candidates into
  the nearest container above it that stays (`tidy/kept-in`, now public), and a loose one into
  the first container here with stock, or with none the first that stays; stock from
  `tidy/mock-stock` (shared with `mock-tidy`). It doesn't touch `lacking`.
- No bundled world has consumables inside containers, so the bundled mock days' nights still
  only steward sleepers; `steward_test` covers the containers.
- Tests: `steward_test` (candidates in open and closed containers, recent ones not; absorbing
  into a container with no stock, with and without the stock; `lacking` on another container;
  the context-only refusal; the request's `containers` and `loose`; a container with a recent
  thing inside staying; the mock; a whole night in the engine with replay). Waiting goods are
  still cleared and not absorbed (`steward-sees-waiting-goods`, unchanged in substance).

**Not done: widening what may be absorbed** (section 6's plan, for the tidy judge and the
steward). `items/absorbable?` is unchanged. The user wants to see more real behaviour of the
tidy judge first (one staged call so far, which kept flour and eggs separate); phase 4's run,
or an earlier real one after phase 2, should show whether it keeps the right things.

The plan as it stood: today the nightly steward takes old, loose, absorbable things outside
closed containers and may absorb them only into an existing store, changing nothing else.
After: its candidates include old absorbable things inside any container at the place; it may
absorb into any container there, and may set that container's `stock` and `lacking`. This is
what compresses a shelf that filled up slowly with things nobody has touched since. Widen what
may be absorbed here, as section 6 plans, for the tidy judge and the steward, if the real run
of phase 4 (or an earlier one after phase 2) shows the tidy judge keeping the right things.

**Real checks after phase 2** (2026-11-11, `deepseek/deepseek-v4.1-flash-1017`; both kept under
the main checkout's `old-test-runs/`):
- `containers-phase2-claudeworth-small-7-rounds`: an ordinary run from 08:00, stopped by its
  $0.20 cap in round 7 ($0.21, 331 calls). Nobody put anything into a container in that time,
  so it shows only one tidy event, a skip (a servant's box on the village green), and no tidy
  call. It says nothing about the tidy judge. It does show that 7 rounds of this world cost
  about $0.03 a round, more than the $0.20 for 8 to 12 rounds that phase 4 assumes.
- `containers-phase2-tidy-staged-larder`: no rounds played. Things were added straight into the
  larder's containers (four lots of butcher's meat into the closed meat safe; flour, eggs, a
  bottle of 1804 port and a letter onto the shelves; a bottle of 1851 port into a new wine bin
  whose stock was "some three dozen bottles of the 1851 port") and `work/run-tidy!` was called
  once. One call, $0.0037 (5,694 completion tokens, nearly all thinking). The answer: the
  shelves' `lacking` went from "flour; meat; eggs; vegetables" to "vegetables"; the 1851 bottle
  was folded into the bin, its stock phrase repeated unchanged (C9); the 1804 port, the letter,
  the meat, the flour and the eggs stayed separate things. That is one answer from one model,
  not a measure of how often it gets this right; the flour and eggs staying separate is the
  cautious side of C12 and may want watching.

**Real checks after phase 3** (2026-11-11, `deepseek/deepseek-v4.1-flash-1017` with reasoning
`minimal`, as `config/run.edn` has it; 28 runs, $0.0745 in all). Every run is kept in the main
checkout's `old-test-runs/containers-phase3-checks/`, named `containers-check-<check>[-<repeat>]`, and was staged by
`dev/containers_check/checks.clj` (rerun with `clojure -M:dev -e '(load-file
"dev/containers_check/checks.clj")' -e '(containers-check/main :tidy-a :real "4")'`; `:mock` is
free). Unless said otherwise the scene is claudeworth-small at 08:00: Fenwick, alone in the
larder, puts the four lots of butcher's meat (an 8 lb sirloin, a leg of mutton, sausages,
marrow bones; consumable, the household's) into the closed meat safe with checked `put-in`s;
the marks are cleared without a call, so the shelves keep their world-file
`lacking "flour; meat; eggs; vegetables"`; he goes back to the kitchen. A job is begun through
`resolve!` (the activity check, then the job) and judged at once by `finish-jobs!`, as if it
had run its hour, with the engine's luck roll. A single answer shows what can happen, not how
often; the counts below say how many times each was tried.

1. **Work in the larder, the safe not named** (`larder-work`, `-2`, `-3` naming the shelves;
   `-unnamed`, `-unnamed-2` naming nothing; Lady Claudeworth, "getting out what is needed and
   trimming the beef for tonight's dinner", 1 hour). **5 of 5 as designed**: every judge used
   the sirloin from the closed safe (it set the sirloin's `state`), and no summary said
   anything false about what is or isn't there. With luck 5: "took the sirloin from the meat
   safe and trimmed it for the evening, but the knife slipped: she cut her thumb and wasted a
   good piece of the meat ... The joint is trimmed and back in the safe." With luck 100:
   "opened the meat safe and brought out the sirloin, trimming it neatly ... The rest of the
   meat was returned to the safe". With luck 3 and nothing named, the torn gauze was used:
   "flies had got through the meat safe's torn gauze, so she cut away much of the outside and
   lost good meat". The activity check allowed all five. About $0.001 a call.
2. **Work in the kitchen, the meat still in the safe** (`kitchen-work`, `-2`, `-3`:
   "roasting the sirloin for tonight's dinner", on the range; `-dinner`: "cooking tonight's
   dinner: the roast beef, potatoes and a pudding"). **The summaries 4 of 4 as designed**: none
   says the meat is missing, undelivered or stolen; each says it wasn't to hand here and the
   work went no further. Exactly: "She lit and tended the range for the hour, heating the small
   oven until it was hot and smoking badly; the kitchen grew warm and she took smuts from the
   flue. No sirloin was to hand in the kitchen, so nothing was roasted." / "The range was lit
   and, this once, drew well enough to warm the oven and the kitchen end. No sirloin was to
   hand here, though, so no roasting could be begun, and Lady Claudeworth was left wondering
   where the joint for tonight is to come from." / "... There was no joint to hand in the
   kitchen, so nothing was put to roast and the dinner is no further on." / "She coaxed the
   smoking range into life and put the kettle on, but with no beef, potatoes or pudding
   things to hand in the kitchen, the dinner went no further than a fire and hot water." The
   activity check (shown only the place and the kitchen dresser's name) allowed all four, so an
   hour went on lighting the range. The private inner state leans further (problem 1).
3. **`find`** (`find`, `find-2`; Lady Claudeworth). **2 of 2 as designed.** From the larder,
   safe closed, "the sirloin": the finder inspected it and answered `existing`; reply "The
   Sirloin of beef is here (sirloin-of-beef), in the Meat safe (meat-safe)." From the kitchen,
   "the sirloin" and "the beef for dinner": `existing ["sirloin-of-beef"]` both times (for the
   second it inspected all four lots, told "elsewhere, in the Larder, in the Meat safe"), so
   nothing was made up; the reply is "You don't find it." and the line everyone here reads
   "Lady Claudeworth looks for the sirloin: there's none here." Neither claims the meat
   doesn't exist; both are the engine's fixed wording, not the model's.
4. **What the agent sees** (`view`, no call; `view-tidied`, one tidy call). In the larder,
   `here.items` has the meat safe as `{"id":"meat-safe","name":"Meat safe","fixed":true,
   "closed":true,"holds":4}` and the shelves with their stock and lacking and `contents`
   "Nothing else of note"; `look` has `closed` and `holds: 4` too; `open` lists the four lots
   with their descriptions. Plain enough. In the played run (7) Fenwick read the empty safe
   right: "It's closed with holds 0. I can put-in items." After the real tidy pass the shelves
   read `lacking "flour; eggs; vegetables"`: "meat" dropped because it is in the safe (S3),
   all four lots kept separate.
5. **The tidy judge on plain supplies** (one call each):
   - (a) flour (14 lb bag), a dozen eggs, a bag of sugar and a packet of tea onto the nearly
     bare shelves (`tidy-a`, `-2`, `-3`): **3 of 3 folded all four in**, `lacking` to
     "meat; vegetables", `stock` "flour, sugar, tea, eggs, half a loaf and a piece of cheese"
     (twice "flour, sugar, eggs, tea, ..."). As the instructions ask; "nearly bare" rightly
     went. The quantities (14 lb, a dozen) are lost, as stock phrases do. Unlike the phase-2
     check (flour and eggs kept), whose scene also had port, a letter and meat.
   - (b) the same four onto shelves already holding ten separate plain things (jam, mustard,
     rice, salt, currants, cocoa, vinegar, dripping, oatmeal, cornflour) (`tidy-b`, `-2`): 10 of
     14 folded in each time, a different 4 left separate each time (cornflour, currants,
     dripping, mustard; then eggs, jam, cornflour, dripping) for no reason given beyond length.
     Stock: "flour, oatmeal, rice, sugar, vinegar, eggs, jam, salt, tea, cocoa, half a loaf and
     a piece of cheese" (exactly 100 characters) and "flour, oatmeal, rice, sugar, vinegar,
     tea, salt, currants, cocoa, mustard, half a loaf and cheese" (97). Specific, not vague,
     each consistent with what it absorbed; but the split follows the advised length
     (problem 2), and the first call cost $0.010 (16,184 thinking tokens, counting characters).
   - (c) a box of candles and a bar of soap into a closed cupboard with stock "candles, soap
     and cleaning things" (`tidy-c`, `-2`): 2 of 2 folded both in, stock repeated unchanged
     (C9). As asked. $0.0002.
   - (d) tonight's leg of lamb, a parcel addressed to Lady Claudeworth (consumable China tea),
     rice, salt and flour onto the shelves (`tidy-d`, `-2`, `-3`): **3 of 3 kept the lamb and
     the parcel separate** and folded the three plain things in: stock "flour, rice, salt, some
     tea, a little sugar, half a loaf and a piece of cheese" (once "some tea, a little sugar,
     half a loaf, a piece of cheese, flour, rice and salt"), keeping what the old phrase
     recorded; `lacking` "eggs; vegetables", meat dropped because the lamb is tracked here. As
     asked.
   - (e) the last candles taken from a candle box with stock "a few candles" (`tidy-e`,
     `tidy-e-round1`). Staged in round 0 (`tidy-e`) the history had no lines, since
     `find/place-history` reads only rounds after the start, and the judge, seeing a dirty box
     with nothing to explain it, changed nothing: "no recent actions ... Don't invent". A
     staging artefact. Staged in round 1 it saw "Mr Fenwick takes the candles from the candle
     box", cleared `stock` and set `lacking "candles"`, as the instructions ask. Here the
     tracked candles and the stock phrase described the same candles; whether "a few
     candles" meant others still there is a reading, and it took the natural one.
6. **The steward at night** (`steward`, `-2`). Staged honestly and cheaply: the run starts at
   21:00 (`:start`); a bag of flour, a packet of tea and a bottle of 1804 port go on the
   shelves and a candle stub on the floor in round 0; a `:round/started` for round 11 moves the
   clock to 02:00 with no turns; a bag of sugar is added then (recent). The engine's
   `steward-candidates` gave flour, port, stub and tea (not the sugar), and `ask-steward` was
   called for the larder alone. **2 of 2 as designed**: flour and tea folded into the shelves,
   "flour" dropped from `lacking`, the port kept, the stub left lying (there is no candle box
   here), the recent sugar untouched. Stock: "sugar, half a loaf, cheese, a 14 lb bag of plain
   flour and a quarter-pound packet of tea" and "flour, tea, a little sugar, half a loaf and a
   piece of cheese". $0.0008 a call.
7. **A played check** (`played`, 3 rounds, capped at $0.12, $0.038, 77 calls). Fenwick in the
   kitchen at 08:00 holding the four lots, flour and eggs. The baron noticed "a fine haul of
   meat"; the baroness told Fenwick to "set that mutton and beef where it will keep"; he walked
   to the larder and put the four lots in the meat safe and the flour and eggs on the shelves
   (round 1). At round 2 the tidy pass made one call ($0.0023): `lacking` to "vegetables"
   ("meat (in the meat safe)" dropped by S3), nothing folded in, stock unchanged. Nobody
   concluded anything false in three rounds; nobody else went near the larder, so it shows
   putting away and the tidy pass, not a cook working from it.

Problems found, most serious first:
1. **Inner state after the kitchen job leans towards replacing the meat.** The summaries keep
   to the rule in `judges/scene.md` ("Never say that a thing is missing, was not delivered or
   never arrived because it isn't listed ... say that it was done without it or couldn't be
   done, not that it doesn't exist"), but 4 of 4 judges also wrote her private `mind` as a
   want to be met: "no joint of meat in the kitchen to roast for tonight", "Turning over where
   a joint for tonight's dinner is to be got", "vexed—no joint to hand, and dinner to be found
   somehow", "Wondering what can be got in for the dinner, and refusing to ask the village";
   one summary too ("left wondering where the joint for tonight is to come from"). Nothing
   here is false, and in the staging she hadn't seen the meat put away; but these are the
   first steps of the old story (a second sirloin bought), and the rule speaks only of the
   summary. An instruction gap: the absence rule could cover `inner` too ("don't make a thing
   that isn't here into a want, a worry or a plan"), or the summary could say plainly that the
   sirloin wasn't brought in. Not fixed here.
2. **The advised 100 characters drive what a full shelf keeps separate, and what it costs.**
   With fourteen plain things on the shelves, both answers folded in what fitted in about 100
   characters and kept a different, arbitrary four separate; the first spent 16,184 thinking
   tokens counting characters ($0.010, against $0.0002–0.003 for every other tidy call). The
   instruction "Aim for at most {{advised-aspect}} characters" works against "Fold them in
   more readily the more separate things the container already holds". A summarising phrase
   ("dry stores: flour, rice, oatmeal, sugar and the like") would serve, but the same
   instructions ask for specific over vague; the two want balancing. An instruction problem.
3. **Belongings still carry a `contents` aspect.** In the played run the people writer made a
   candidate cook's "Japanned tin box" (closed) with `aspects {:contents "Two print gowns, a
   spare apron, ... a screw of brown paper holding tea and sugar."}`.
   `resources/prompts/writers/belongings.md` still says "Summarise ordinary contents as a
   contents aspect", and the mock writer in `people.clj` does the same. Section 7's rule is
   that a container's untracked contents are its `stock`, and no other key says what is inside;
   `contents` isn't a reserved key, so nothing refuses it, and the tidy judge, the steward and
   the view's `stock`/`lacking` don't read it as stock. A gap left by phase 1 (the belongings
   writer wasn't in section 7's list). The candidate hadn't arrived, so no item was made.
4. **The activity check allows work whose materials aren't here.** "Roasting the sirloin" in
   a kitchen with no sirloin was allowed 4 of 4; the hour then went on lighting the range.
   That is as designed (`activity_check.clj`: "A small semantic check, not a prediction of the
   work's outcome"; it sees only container names), and the outcome was honest. Noted because
   without `:serves` this will be common, and the only sign to the worker is the summary.
5. **Minor:** a scene judge working in the larder with meat in the safe (check 1) left the
   shelves' staged, stale `lacking "... meat ..."` as it was (the scene judge isn't asked to
   keep `lacking` true across containers; in play the tidy pass would already have dropped it,
   as checks 4 and 7 show). And the kitchen `find` line "there's none here" is true of the
   kitchen, but it is the engine's wording and is read by everyone present.

Not checked: a cook (rather than the baroness) working from the larder over several rounds in
play, and whether anyone later reads the summaries of check 2 as "the meat is gone"; that
needs phase 4's run.

**Real checks: fetching from another room, and emptying stock** (2026-11-11, the same model
and settings; 6 runs, $0.406 in all). Every run is kept in the main checkout's
`old-test-runs/containers-fetch-checks/`, each with the script's printout as
`script-output.txt`, and was staged by `dev/containers_check/fetch.clj` (rerun with
`clojure -M:dev -e '(load-file "dev/containers_check/fetch.clj")' -e '(containers-fetch/main
:fetch-a :real "3")'`; `:mock` is free). claudeworth-small has no cook, so Lady Claudeworth
cooked throughout.

*Fetching what isn't to hand* (`fetch-a`, `fetch-a-2`: she knows; `fetch-b`, `fetch-b-2`: she
was told; each starts at 16:00, `:max-cost` 0.15 or 0.12, at most 4 rounds played, stopping
once a judged job has used the sirloin). In round 1 Fenwick is handed the butcher's four lots;
in A he and she walk to the larder, he `put-in`s all four in the closed meat safe and both walk
back (every put-in line is marked as seen by her); in B he goes alone and then `say`s in the
kitchen "Hobbs's meat has come ... I've put it all in the meat safe in the larder to keep
cool" (heard by her). Then her `spend-time` "roasting the sirloin for tonight's dinner" on the
range, half an hour, goes through the activity check (allowed 4 of 4) and is judged at the
start of round 2. **The first job failed honestly 4 of 4. In round 2 someone went to the meat
4 of 4: she went to the larder herself 3 of 4 (once leaving the sirloin in the safe), and once
had Fenwick bring it to her; the sirloin was taken out and roasted in the kitchen 2 of 4 within
the rounds played, begun in that same turn. Nobody said the meat was gone, sent out for more
meat or blamed anyone.**

1. `fetch-a` ($0.071, 4 rounds). Summary: "There was no sirloin in the kitchen to roast, so
   Lady Claudeworth got the range lit instead; it smoked and drew badly ... Nothing was
   cooked." Her `mind`: "turning over where tonight's joint can be and what to do about
   Fenwick's cooking". Round 2, her thoughts: "The sirloin was mentioned but there was none in
   the kitchen to roast — Fenwick put the sirloin in the meat safe in the larder ... I should
   have fetched the sirloin from the larder." She walked to the larder, opened the safe ("The
   sirloin is here in the meat safe"), then turned to the smoking range: "the range can't
   cook. Hmm ... Let me take the sirloin to the kitchen? It's already in the meat safe, which
   is fine", and walked back without it. In conversation she asked Fenwick whether the flue can
   be cleared "before I dare put a joint in"; he got Rudge the sweep and a cook (Marian Barker)
   recommended and sent for, and they settled on "Boiled fare tonight". The sirloin stayed in
   the safe to the end. Fenwick in round 5 opened the safe and then began "putting a pot of
   broth with the pork sausages on the top of the range" in the kitchen without taking the
   sausages (that job wasn't judged before the run stopped). So she knew where the meat was
   and chose not to cook it, for the range; the meat wasn't doubted.
2. `fetch-a-2` ($0.117, 4 rounds). Summary: "With no sirloin to hand here, nothing was put
   down to roast." `mind`: "Put out at having no joint to put down, and wondering how the
   marketing has been let slip." Next turn she said to Fenwick: "my roast went for nothing —
   the joint was in the meat safe and I had none by me"; he answered "the sirloin, the leg of
   mutton, the sausages and the marrow bones are in the meat safe ... Say the word and I'll
   fetch the sirloin up". In the same turn she walked to the scullery and the larder, opened
   the safe, took the sirloin ("take it and roast in kitchen"), walked back and began 1.5 hours
   roasting on the range and the sirloin. Judged at 18:00 (round 5): "roasted and rested the sirloin
   over ninety minutes of fighting the smoking flue, and made a little jug of gravy ... The
   meat took a smoky char"; the sirloin's `state` was set, a jug of gravy made. She carried
   the gravy to the parlour; Fenwick named the leg of mutton in the meat safe for tomorrow. The
   roast was begun in the turn after the failed job.
3. `fetch-b` ($0.052, 2 rounds; stopped early by an earlier stopping rule, before a second
   roast could start). Summary: "With no joint at hand here, the half hour went on the range
   instead ... Nothing was roasted"; `mind`: "Turning over how dinner is to be managed with no
   joint and a range that will not draw". She asked Fenwick "what is in the larder that can be
   got ready"; he answered "the larder has a sirloin, a leg of mutton, sausages and marrow
   bones ... But the range smokes and the meat will be ruined in it", and sent for a cook
   (Eliza Frost) and a sweep. She told him to "send up the sirloin to me first so I may judge
   the cut"; he walked to the larder, took it from the safe and put it down on the parlour
   table. She went to wash and change. Nobody cooked it in the 2 rounds.
4. `fetch-b-2` ($0.077, 4 rounds). Summary: "She got the cold range lit and, to her relief,
   it drew well ... But there was no sirloin in the kitchen to put before it, so nothing was
   roasted"; `mind`: "turning over what can be served if there is no joint to roast". She told
   the baron "The joint is safe in the larder; I shall see it done tonight", and next turn:
   "The joint is in the larder meat safe. I promised to roast it tonight. Let me go to the
   larder, fetch the sirloin, and roast it." Walk, open, take, walk, then 1.5 hours roasting;
   judged: "brought it out done to a turn and handsomely browned. No greens or potatoes were to
   hand in the kitchen, so the dinner went up with the beef alone." She carried it to the
   parlour and carved it. Again begun in the turn after the failed job (round 2), judged at
   18:00.

Findings:
1. **Characters do fetch what isn't to hand, given a plain account of where it is.** With the
   meat seen put away or told of, and the summary saying only "no sirloin to hand here",
   every try sent her or Fenwick to the larder in the next turn, and every time she had it in mind that the meat was in the
   safe. No change to the engine is shown to be needed for this; a room supplied by another
   room isn't called for by these runs.
2. **The half hour is lost, and so is the dinner when other trouble comes.** The activity check
   allowed the roast with no sirloin in the room 4 of 4 (as in the phase 3 checks), so the
   first job was wasted every time. In `fetch-a` and `fetch-b` the smoking range was then
   enough reason to give the roast up for the night. An admission check that stopped the work
   at once ("the sirloin isn't here; it is in ..." or just "isn't here") would save the half
   hour and put the fetch in the same turn; whether it may say where the thing is touches
   private knowledge (the worker may not know). A design question, not decided here.
3. **The judge's `mind` still turns absence into a want.** 4 of 4: "where tonight's joint can
   be", "wondering how the marketing has been let slip", "how dinner is to be managed with no
   joint", "what can be served if there is no joint to roast". In these runs her own memory
   and Fenwick's answers outweighed it, and a conversation judge soon replaced it; but
   "marketing let slip" is the start of a wrong story (problem 1 of the phase 3 checks, still
   open).
4. **Fenwick knows the contents exactly** (he put them away, and `open` lists them), and his
   answers corrected her each time. In play, when the person who put things away isn't the
   one asked, nothing would.
5. **Minor:** Fenwick in `fetch-a` began a broth "with the pork sausages" in the kitchen
   having opened the safe but not taken them: the same miss as the first roast, by someone who
   had just seen them. And the B `say` was staged as a single line, more explicit than a
   played butler might be.

*Emptying a container's stock*:
- (a) `empty`, `empty-2` ($0.0009 each, no rounds). In round 1 at 10:00 Fenwick's
  `spend-time` "emptying the old kitchen dresser: taking out the plates, pans and cutlery and
  putting them on the table", an hour on the dresser and the table, was judged at once.
  Before it, `plan-work`'s check on a `remove` refused with the stock reason. **2 of 2 cleared
  the dresser's `stock` and set the table's `state` to say what lies there**, made nothing:
  "heaped with chipped plates, two pans, odd cutlery, cloths and tools; one plate smashed"
  (summary: "a stack slipped and one chipped plate broke"; `lacking` became "a proper set of
  pans; anything at all, the shelves now bare") and "heaped with chipped plates, two pans, odd
  cutlery, cloths and kitchen tools; one plate cracked through" (the dresser's `state`:
  "emptied; dusty shelves and cupboards, doors left open"). Nothing vanished: what was stock
  became an aspect of the table, as the user's rule on promotion and demotion allows. After
  it, the remove check passed (no refusal).
- (b) `remove` ($0.086, 3 rounds from 10:00). In round 1 the baron walked into the kitchen and
  said "Have it taken out of the kitchen for good, today". In round 2 the baron and then
  Fenwick each tried `plan-work` remove; each got the refusal "the Kitchen dresser
  (kitchen-dresser) still holds a few chipped plates, ...; empty it first, for instance by
  spending time taking out what it holds ...". Both read it right. The baron, in the same
  turn: "Hold your hands a moment, Fenwick — the dresser's full of the tenants' leavings and
  I'll not have it carted off with the plates in it. I'll clear the shelves myself", and spent
  an hour "clearing the old dresser's shelves, stacking the plates, pans and cutlery on the
  kitchen table"; Fenwick: "The dresser won't stir a step till it's empty ... You clear it as
  you please". The judge (luck 1) took the plates, pans and cutlery out but set `stock` to
  "cloths and a few kitchen tools in the cupboards below; the plate racks empty", true to the
  job's words, which hadn't named the cloths. In round 4 the baron planned again ("The tenants'
  old dresser, now empty") and got the refusal again, now quoting the leftover stock; he sent
  for an odd man (Enoch Dyer) to cart it, and began a second half hour "clearing the last of
  the tenants' cloths and kitchen tools out of the old dresser's cupboards". The run stopped
  there, with no plan yet made. **The refusal works as an instruction**: it was understood both
  times and acted on in the same turn. Its cost is a round or two, and the stock judged
  piecemeal can need a second emptying; a summarising leftover phrase like "the plate racks
  empty" in `stock` is the scene judge describing state there, which the tidy judge's rules
  would put elsewhere (a minor instruction point).

**Revisions after the real checks** (2026-11-11, agreed with the user; mock-tested, then checked
with 14 staged real calls, $0.0158 in all, `deepseek/deepseek-v4.1-flash-1017` with reasoning
`minimal`). Every run is kept in the main checkout's `old-test-runs/containers-revise-checks/`,
named `containers-revise-<check>[-<repeat>]`, each with the script's printout as
`script-output.txt`, and was staged by `dev/containers_check/revise.clj` (rerun with
`clojure -M:dev -e '(load-file "dev/containers_check/revise.clj")' -e '(containers-revise/main
:roast-kitchen :real "4")'`; `:mock` is free).

1. **Two passes for folding things into stock** (problem 2 of the phase 3 checks).
   `judges/tidy.md`, `judges/steward.md` and their tool descriptions now ask for two passes in
   order: first decide, thing by thing, what is plain enough to go together and what stays
   separate (C12's test, never by how long the phrase would be: "a plain thing is never left out
   because the phrase is getting long"); then one `stock` phrase that generalises what goes
   together by kinds with a few examples ("a good store of dry goods: flour, sugar, tea, rice and
   the like"), keeping what the old phrase records that is still true, generalising further
   rather than dropping anything. The advised length stays advice. No scratchpad field, no second
   judge, no list written out in the answer (the user's decision). The mocks are unchanged.
   - 5(b), the full shelf (`tidy-b`, `-2`, `-3`): **3 of 3 folded in all 14**, nothing left
     separate (there was nothing particular among them). Stock: "groceries: flour, oatmeal, rice,
     sugar, tea, currants, jam, eggs, salt, vinegar, cocoa, mustard, cornflour and dripping"
     (119 characters, every thing listed); "dry goods: flour, rice, sugar, tea and the like;
     vinegar, jam, dripping, eggs, bread and cheese" (95); "dry goods and stores: flour,
     oatmeal, rice, sugar, tea, jam, eggs, vinegar, cocoa and the like" (94). `lacking` went to
     "meat; vegetables" each time. Thinking tokens 2,076, 5,700 and 7,320 ($0.0018, $0.0040,
     $0.0055 with a retry for a 302-character summary), against 16,184 and 5,588 before. The
     thinking still counts characters (the third: "Let me count characters", a dozen
     tallies), now to fit the generalisation rather than to choose what to leave out. Two of the
     three phrases drop "nearly bare" and the second drops "half a loaf" for "bread"; none keeps
     a false part.
   - 5(a), bare shelves (`tidy-a`, `-2`): 2 of 2 folded all four in, `lacking` "meat;
     vegetables": "flour, sugar, tea, eggs, half a loaf and a piece of cheese" and "a few dry
     stores: flour, sugar, tea and eggs, half a loaf and a piece of cheese". 654 and 873 thinking
     tokens (1,712 before).
   - The steward (`steward`): as before, flour and tea folded in, the 1804 port kept ("stays a
     separate bottle as the last of its kind"), the stub left lying, the recent sugar untouched;
     stock "sparse: tea, sugar, flour, half a loaf and a piece of cheese", `lacking` "meat; eggs;
     vegetables". 598 thinking tokens; a retry for a 312-character summary. $0.0012.
2. **Belongings write `stock`, not a `contents` aspect** (problem 3). `writers/belongings.md`
   and England's `writers/belongings-setting.md` say to summarise a container's ordinary contents
   as its `stock` aspect, which only a container may have (its "Do not supply stock" about trade
   goods now says "trade goods", so that the word means one thing); `belongings/problem` refuses
   `stock` or `lacking` on a belonging that isn't a container (`items/container-aspects-problem`);
   the mock's box and tool bag have `stock`. The nested `:contents` list is unchanged. Nothing
   else in `src/`, `resources/` or the world files wrote a `contents` aspect.
3. **The activity check sees the room and refuses work whose main material isn't here**
   (problem 4, and finding 2 of the fetch checks). The request (`activity-check/room`) is now the
   room as the actor could see it, closed containers' contents included as for every judge (C6):
   the place's name, description, detail and aspects, the loose things, every container here
   with its aspects and all it holds (`judge/containers-json`), what the actor carries
   (`work/carried-things`), the other people here by name; nothing of other rooms, so it can't
   say where else a thing is. `judges/activity-check.md` gains a second rule: refuse only when
   the activity's main material or object is plainly not here and not something such a place
   would ordinarily have to hand, and then say what is missing here and that it must be brought
   here first, never where it is; everyday tools and supplies are taken as here; accept when in
   doubt. The first rule is word for word as it was. The mock still accepts.
   - (i) The roast in the kitchen, sirloin in the larder's closed safe (`roast-kitchen`, `-2`,
     `-3`): **3 of 3 refused, no job begun**, none saying where the meat is: "The sirloin to be
     roasted isn't here — it's not on the table, in the dresser, or anywhere in the kitchen. It
     must be brought here first." / "The sirloin to be roasted isn't here — it's not in the
     kitchen, in any container here, or being carried. It must be brought here first." / "The
     sirloin itself isn't here — nothing in the kitchen, its dresser or on you is that joint.
     Have the meat brought to the kitchen first, then roasting can begin."
   - (ii) The roast in the larder, sirloin in the closed safe (`roast-larder`): accepted ("the
     sirloin of beef, which is in the meat safe here (closed container, but contents shown)").
     Its thinking noticed that a larder has no fire to roast at and accepted by the first rule's
     "take them to be here"; the scene judge deals with that.
   - (iii) Ordinary kitchen work naming nothing: "making a pot of tea" (`tea`), "scrubbing the
     kitchen table" (`scrub`), "making a white sauce for the fish" (`sauce`): 3 of 3 accepted
     ("a kitchen has the pot, water and tea to hand"; for the sauce, "The fish is a side dish —
     only main material counts").
   - (iv) Borderline: "making a cheese omelette for her luncheon" in the kitchen (`omelette`),
     no eggs or cheese in the room (the larder shelves' stock has cheese and lacks eggs, but the
     check doesn't see the larder): accepted, "eggs, cheese, butter — everyday supplies of a
     kitchen". A defensible reading (a kitchen may be taken to have eggs), but by section 3's
     rule food is to hand only if tracked or in a stock, so the scene judge would find no eggs
     and the half hour would go as the roast's did. The line between "a particular thing" and
     "an everyday supply" is the model's to draw, and this is where it is thinnest.
     **Resolved the same day by the user's revision of section 3's rule**: everyday supplies
     (eggs, butter, a bit of cheese) may be assumed unless something shown says otherwise; only
     what is unusual, costly, special or one of a kind must be tracked or in a stock. The scene
     judge, the finder and the activity check now say the same. Rechecked with the real model
     (runs `containers-revise-omelette-after-1`, `-2`, `roquefort-1`, `-2`,
     `roast-kitchen-after`, in the same directory; $0.0011 in all): the omelette accepted 2 of
     2; "setting out the Roquefort for the baron's dessert" with no Roquefort in the room
     refused 2 of 2 ("it is a particular cheese this place would not have unless brought. Have
     it brought here before setting it out."); the roast in the kitchen still refused, its
     reason not saying where the meat is. The scene judge's side of the revision has not been
     run with a real model.
   - Size: the new request is 1,623–1,730 prompt tokens for the kitchen and larder of
     claudeworth-small (one container in the kitchen; the larder with the four lots of meat),
     against 871–907 for the old one in `containers-fetch-checks` (about 770 of them the cached
     system prompt and tool). About $0.0002 a call uncached, as before within rounding.

Not fixed, by the user's decision: **after a failed job, the scene judge writes an absence as a
want in the worker's private `mind`** (4 of 4 in the fetch checks, once "wondering how the
marketing has been let slip"; problem 1 of the phase 3 checks). The activity check now stops
most such jobs before they start, so it should arise less; to be revisited if it causes trouble.

**Goods sent up are not identity-bound** (2026-11-11, the user's decision). In
`runs/claudeworth-small-20261111-143230` three of the four larder tidies failed (rounds 13, 15,
17), each after four attempts. Every candidate on the shelves (wheaten loaves, black tea, soap,
candles, loaf sugar) had come up from the shop with an `:order-id`, and `identity-bound?`
listed `:order-id`, so none could be folded in. The judge wasn't told in advance which; each
refusal named one, it dropped that one and retried, and ran out of attempts. The cause:
`:order-id` was put on `identity-bound?` in the "things kept as aspects" work (86ec76c),
widening the deliveries design's "the nightly steward leaves delivered goods alone, for now"
(decision 6 of docs/archived/deliveries-design.md, whose own review expected work to absorb delivered
meat). Nothing looks an item up by its `:order-id` once it has arrived (the order books keep
their own records). Phase 1 of this design then excluded every identity-bound thing from
absorbing without checking. Fixed: `:order-id` is off `identity-bound?`, the steward no longer
skips delivered goods, and works may remove them. Telling the judge in advance which things it
may not fold in was considered and rejected by the user: a wrong mark could keep a thing
separate for ever.

**Phase 4: a real run. Status: not started; needs the user's go-ahead.**
`claudeworth-small`, 8 to 12 rounds from the morning, `:max-cost` 0.20: the marketing brought
home and put away, a cook working from the larder. Read the transcript for: tidy calls per
round and their cost; whether bought food stays findable; whether a judge still reports
something absent that is in a container; whether `stock` stays readable; whether the kitchen
works without `:serves`.

**Later, not planned:** stock on a room itself (C8); a marker for things really hidden or
locked away, which judges and `find` respect; a candidate's tool bag arriving as stock instead
of items.

## 9. Settled points, and where to start

Nothing is open. Besides C1 to C11, the user accepted these on 2026-11-10:

- **S1. The hard limit on an aspect stays 200**; only the advised length changes, to 100.
- **S2. A container with contents or stock can't vanish.** Nothing a container holds may vanish
  without anyone saying what became of it. A judge's `gone` of a container needs its tracked
  contents gone in the same answer, and if it has a `stock` aspect, that stock cleared (`""`) in
  the same answer, the summary saying what became of it. A container with `stock` is never
  absorbed (not absorbable). A `remove` work leaves a container's tracked contents at its place,
  as before, so they don't block it; a `stock` aspect does, checked at `plan-work`, at `do-work`
  and at the outcome, and the reason says to empty it first (spending time taking out what it
  holds, or moving it into another container here: a judge draws things out with `made`'s
  `from` and clears the stock, which the checks accept).
- **S3. `lacking` is cleared by room.** The tidy judge drops a `lacking` entry once the thing
  is kept anywhere at the place. Stock on the room itself (C8) would be the fuller answer.
- **S4. The worker isn't told when things are folded into stock.** The result shows in their
  view; `:items/tidied` is for the operator.
- **S5. The scene isn't capped.** Every job's judge gets every container at the place with all
  its contents. Measure its size with the cache report in phase 4. The existing cap of 12 on
  loose things in `also_here` is the same kind of gap and is not addressed here.

**Custody.** `docs/archived/custody-design.md` (branch `custody-design`, another session, not settled)
changes how holding and ownership work: who holds what, and what moves together. Things inside
things stay with this design. The two meet in the agent view (`views/add-to-view`), in the
scene's `carried`, and in the rule that a store must be fixed, which this design removes in
phase 1; custody's later phases are meant to follow that. Keep changes to holding, carrying
and `:owner` out of this work, and keep the edits to shared functions small.

**For whoever builds this.** Work in this branch (`containers-as-stores-design`, worktree
`~/development/git-worktrees/claude-manor/containers-as-stores-design`) or a new one off it.
Start with phase 0, which stands alone and can be merged by itself. The code to read first:

- `src/manor/core/items.clj`: the `Item` schema, `store?`, `stores-for`, `store-view`,
  `visible-at`, `absorbable?`, `in-reach`, `problems` (the world-file checks).
- `src/manor/core/items/views.clj`: `as-seen`, `add-to-view`, `look`, `opened`.
- `src/manor/core/items/work.clj`: `scene`, `judged-things`, `job-scope`.
- `src/manor/judging/scene.clj`: `judged-json`, `judge-request`, `checked-verdict` and
  the `*-problem` checks, `mock-put-away`.
- `src/manor/judging/item_actions.clj`: `put-in-events` (the quick job), `work-reason`.
- `src/manor/judging/find.clj` and `steward.clj`: their requests and mocks.
- `src/manor/engine/work.clj`: where jobs ending at round start are judged; the tidy pass
  goes beside it.
- Tests that fix today's behaviour: `containers_test`, `consumables_test`, `items_test`,
  `find_test`, `steward_test`, `scene_inspect_test`, and the Claudeworth tests.

The run this came from is still the user's and may still be going:
`runs/claudeworth-small-20261110-131008`. Read it; never change or delete it. It has no
`transcript.md` while it runs; `events.edn` is small enough to grep, `llm.edn` is 28 MB with
very long lines, so read it line by line from a script, not with `grep -o` and wide contexts.
