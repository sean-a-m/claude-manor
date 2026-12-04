# Finding: make it somewhere, then say where

**Status:** built and mock-tested on branch `find-redesign-design` (2026-11-18), every phase
(section 13), after merging `selling-split-fixes`; every question decided by the user on
2026-11-18 (section 15), and an independent review's findings settled the same day (section
16), none open. As built, see section 17. A real check (section 12's last paragraph) needs the
user's go-ahead. It carries out the user's decision 2 of 2026-11-17
(`docs/archived/quotes-and-portions-design.md`, section 4). Quotes for a unique item are out of scope.
Read `docs/containers-as-stores-design.md` first.

## 1. Why

Today `find {what}` asks the finder (`items/find.clj`, `judges/finder.md`). The finder either
names existing things (`existing`) or rates the odds of a new one (`likelihood` and `found`).
The engine rolls, and on a hit the new thing goes **into the searcher's hands** (unless
`portable: false`). This causes three problems:

1. **Finding is taking.** A new thing is in the searcher's custody before anyone could see it
   taken. The rules text works around this ("`find` will also pick up that item"; "never use
   `find` for goods that are for sale"), and so does `:find-everywhere? false` with
   `rules/find-allowed?`, which turns `find` off at places of trade so that customers can't
   take a shop's goods this way.
2. **What other people carry can only be named, never made.** An existing thing carried by
   someone here is already identified ("Ben has the Pipe (pipe)."). But a new thing can't be
   placed on a person, and `finder.md` says that something a person keeps on them "is not
   here", so the finder rates it `impossible` (the housekeeper's keys, the butler's watch).
3. **A miss at a shop becomes a lasting false fact** (`runs/claudeworth-medium-20261117-222815`
   in the goals-experiments worktree, 09:30). Mrs Garland looked for "the Christmas goose laid by
   for Mr Hobbs" in her own poulterer's shop. The finder couldn't see the shop's
   `store-profile`. It said `even`, with no `from`, and the roll missed. "Mrs Garland looks for
   the Christmas goose…: there's none here" then backed up the scene judge's false "nowhere to
   hand" and started a morning-long theft story.

## 2. The decision, as a rule

**`find` makes a thing exist somewhere at the searcher's place, if it doesn't already, and
tells the searcher where it is. It never moves anything.** Moving the thing is up to the
searcher: `take`, asking for it, `open` and then `take`, or `act-on`. Those actions are seen as
usual, so taking something you shouldn't is seen by whoever is there.

This one rule covers things in containers, things lying about, things a person here carries and
a shop's goods. It needs no special case for any of them.

## 3. What the finder answers

Its tool `finder` keeps its three answers (`person`, `existing`, or `likelihood` with `found`).
Only `found` changes:

| `found` today | after |
|---|---|
| `name`, `desc`, `aspects`, `consumable` | unchanged |
| `from`: the container whose `stock` it is drawn from (`:drawn-from`, and where `lacking` goes) | unchanged |
| `portable` (default true: into the searcher's hands; false: lies here) | **removed** |
| none | **`in`**: the id of a container at the place (`items/containers-at`: one lying here, or inside one that does, open or closed, at any depth) it is in. Defaults to `from` when `from` is at the place |
| none | **`with`**: the id of a person at the place (the searcher, anyone else present, or one of the dead lying here) who has it on them |

An explicit `in` or `with` overrides the `from` default (decisions 10 and 14): a thing drawn from the pantry shelves
may be given `in` the bread crock or `with` the cook. The default applies only when neither is
given, and only when `from` is a container at the place. A `from` lying elsewhere (one that
`:serves` this place, `items/containers-for`) still names the stock it is drawn from, but the
thing is made lying here, since a thing made in another room couldn't be taken here (`take`
needs the container's outermost `:place` to be the searcher's). No bundled world uses `:serves`,
but `find_test`'s fixture does (`shelves` lies in `bedroom` and serves `hall`).

If neither `in` nor `with` is given, and no `from` at the place, it **lies here**. Lying here is not only
the floor: it is right whenever the most sensible place for the thing is anywhere that isn't a
container (on the kitchen table, on the mantelpiece, against the wall). The world doesn't tell
those apart from a thing dropped on the floor, and the finder must not invent a container to
put it in. `in` and `with` together are an error. Code checks only structure:

- **`in`** must be a container in `items/containers-at` at the place (decisions 10 and 11). That list holds only
  containers lying here and what is inside them, so a container someone carries is never in it
  (one carried by someone is reached through `with`), nor one lying elsewhere. The check is
  today's `made-problem`, with this list as its reach: `finder-check` now calls
  `(item-judge/made-problem (items/containers-at world place) sources [] [found])` instead of
  passing an empty reach, which would refuse every `in`. `made-problem`'s message ("in must be
  the id of a container among these: …") is already corrective. `sources` stay as now (the
  containers in `items/containers-for` with a `stock` or `lacking`), so `from` is checked as now.
- **`with`** must be one of the `people` the finder was shown (section 7): someone
  `space/present` at the place, the searcher included, or one of `physical/dead-at` the place.
  Checked in `finder-check` beside `in`, with a message listing the ids allowed.
- **`in` with `with`**, and **`spot`** where it isn't allowed (below), are refused in the same
  place.

In `find-events`, `in` becomes the new item's `:in` and `with` its `:custodian` (see
`items/drawn-item`, section 6). The finder decides where the thing is because it is the one
with the evidence (the place, containers, history, the people here and what they carry). No
other judge is added.

### Where a thing lying here lies: `spot`

The world has no spots, so "lies here" can't say "on the kitchen table" by itself. The finder
may say it in the same answer, with no extra call (decision 8): an optional top-level
**`spot`**, a short phrase of where in the place the thing lies ("on the kitchen table",
"under the window").

- **Schema (structure only):** `[:spot {:optional true} [:string {:min 1 :max 80}]]`, with
  `:json-schema/maxLength 60` as advice (a new `max-spot` 80 and `advised-spot` 60 in
  `items/find.clj`, like `max-aspect` and `advised-aspect`). Nothing checks its wording.
- **When it is allowed:** with a `found` thing that lies here (no `in`, no `with`, no `from`),
  or with an `existing` answer naming exactly one thing that lies loose at the place (it
  has `:place` here: it is in no container and nobody carries it). Given
  with anything else (`in`, `with`, `from`, several `existing` ids, or one that is in a
  container or carried), it is an error with a corrective message, like `in` with `with`:
  a container or a person already says where. It is top-level, not `found.spot`, because the
  one key serves both answers. A `spot` with one `existing` id that turns out to be elsewhere
  is **dropped**, not refused: that thing isn't a hit, the reply is the ordinary miss, and a
  refusal would cost a retry for nothing (only the finder would see it, so neither way leaks).
- **Where it appears:** only in the reply and, for a new thing, in the `:item/found` event's
  data as `:spot` (so narration can say it and replay needs no call). It is **never stored on
  the item**, its `desc` or aspects, so it can't go stale when the thing is moved. On a miss
  it is dropped. For an existing thing it appears in the reply only, since identifying one
  records no event (decision 6).
- **Not a location mechanic:** nothing reads it back. `look`, the judges and later finds
  don't see it; the next search of the same thing may give another spot or none.

`existing` answers are unchanged but for the optional `spot`. An existing thing here, or
carried by someone here, is reported and never moved. An existing thing elsewhere is still
"You don't find it." (section 7).

`taken` (a thing that was only an aspect: "one goose hanging on the third hook") is unchanged
in the schema. Without a given `in`, the new thing lies here, or is `in` the host if the host
is a container. The host's aspect changes as now.

### The odds

**Keep the roll.** It answers "is there such a thing here at all?", which is the question that
is still uncertain. It no longer decides whether the searcher gets the thing, since that was
never in doubt once the thing existed. The five levels, `rng/roll [:find seq]`, the thresholds
and `impossible` (never found) stay. Nothing about the roll's evidence changes. Only its
outcome is now a placement instead of a hand-over.

## 4. Events, reducers, replay

- **`:item/found`** keeps its type and data (`what place likelihood roll roll-key outcome from
  item changes`), adding `spot` when the finder gave one. The `:item` it carries now has one
  of `:in`, `:place` or `:custodian`, as the finder placed it, and never a spot. The reducer is
  unchanged: it adds the item, applies `changes` and touches it. Replay holds, because the item and the roll are in the event.
  - It does **not** mark the container dirty, for the reason in
    `docs/archived/quantity-split-design.md`, section 4: a draw from a container leaves its `stock`
    phrase alone until a judge looks ("a decent supply of eggs" stays the same after ten finds),
    and the finder never rewrites `stock` (it sets `lacking` only on a miss). Nothing has moved
    in or out yet. Taking the thing out later marks the container dirty, as it does today, and
    the tidy judge then sees what is left.
  - `visible-to` stays `space/here`, so those here see it narrated.
  - **`w/done-to :item/found`** (decision 13; new, in `items.clj` beside `:item/given`'s): the item's
    `:custodian` when it is someone other than the actor, else nothing. `:item/found` is
    perceived by sight, and `physical/perceivable` drops anyone who can't see unless the event
    was done to them, so without it a blind person given the keys would not be told they now
    have them. Its code comment says why it exists: a found thing placed on someone present is
    done to them, so they learn of it even when they can't see. (Someone unconscious is still
    not told, which is right; the dead perceive nothing.)
- **`:item/not-found`**: unchanged (`lacking` and its cap, existing-elsewhere misses).
- **Existing things identified here** record nothing, as now: nothing changed (decision 6).

Narration (`n/describe :item/found`) says where the thing was found, from the event alone, in
**fixed forms** built from the ids and the names as written, as `hit-reply` and the other item
narrations (`the`, `n/who`) do now. Code never chooses singular or plural, an article, a pronoun
or a gender from model text (decision 12): `what` is quoted as the searcher wrote it, and the
thing is always "the" and its name.

- `in`: "Ada looks for mustard and finds the mustard in the pantry shelves."
- lying: "Ada looks for a lantern and finds the lantern here." With a `spot`, which is quoted as
  given: "Ada looks for a lantern and finds the lantern here, on the kitchen table."
- `with` anyone (another person, the searcher, one of the dead): "Ada looks for the keys: Mrs
  Thorne has the keys." / "Ada looks for her spectacles: Ada has the spectacles."
- `taken` changes are appended as now.

The **reply** gives the id and where, and no tool names, so one text serves all three
audiences. It uses `hit-reply`'s forms, so a new thing and an existing one read alike:

- `in`: "The Mustard is here (mustard), in the Pantry shelves (shelves)." For a closed container
  it adds ", which is closed".
- lying: "The Lantern is here (lantern)." With a `spot`: "The Lantern is here (lantern), on the
  kitchen table."
- `with`: "Mrs Thorne has the Keys (keys)." / with the searcher: "You have the Spectacles
  (spectacles)."
- Existing hits: as now, adding "waiting for Mrs Thorne" when the thing is shown as waiting
  (`items/waiting?`), so a keeper knows whose it is, and the `spot` when one was given ("The
  Pipe is here (pipe), on the mantelpiece.").

The reply strings stay in code, as `find-reply`'s do now. Moving them is
`docs/prompt-extraction-design.md`'s work.

## 5. Private information

- **The searcher learns** only where the one thing is: here, in what, or on whom. Everything
  in it was already open to them. The view lists what people here carry, and `take` reaches
  closed containers. What `inspect` showed the finder about things elsewhere stays the finder's
  alone, as now.
- **Others here** see the narrated line. This includes the person a thing was placed `with`,
  who then also sees it under `carrying`. Being here, they would have noticed the search. They
  learn nothing about other people's pockets.
- **The finder sees the people here** (`people`, section 7): only what anyone here could see
  of them (name, title, appearance, what they carry, whether they're dead), never their persona,
  notes or inner state. It answers only with a placement, so none of it reaches the searcher.
- **Nothing elsewhere is revealed or changed.** A thing may be made only at the searcher's
  place and only on people present. An existing thing carried by someone elsewhere is still not
  found, with the same reply as any miss.
- **A closed container** gains one more thing, so its `holds` count in everyone's view goes up
  by one. That is true, and they saw the search.
- **A `spot`** says only where at the searcher's own place a thing lies, which anyone here
  could see; it goes to the searcher (reply) and, for a new thing, to those here (narration).
- **No owner** is given to a found thing (decision 7): `look` shows none, as now. Whose it is
  shows when someone takes it in front of others, which was the point of the rule.

## 6. Containers, stock, the tidy judge, the steward, waiting goods

- **Stock and `lacking`:** unchanged. A thing drawn from a container's `stock` is made `in`
  that container (the `from` default, when it is at the place) with `:drawn-from`, so it is
  absorbable again. A miss may set `lacking` as now.
- **One helper for a thing drawn from stock: `items/drawn-item`** (decision 15), the helper
  `docs/archived/quantity-split-design.md` section 8.3 asks for, built by whichever design comes first:

  ```clojure
  (items/drawn-item world fields container placement)
  ;; fields: the judged :name :desc :aspects :consumable? (and any other item keys a caller
  ;;   adds, such as work's :owner or :contact-id)
  ;; container: the id of the container whose stock it is drawn from
  ;; placement: exactly one of {:in id} (that container or another at the place),
  ;;   {:custodian id} (with a person) or {:place id} (lying here); nil means {:in container}
  ;; => (items/new-item world (merge fields {:drawn-from container} placement))
  ```

  **The rule for `:drawn-from`: a thing drawn from a stock always has it, consumable or not.**
  That is what `find-events` does today, and what quantity-split's `:item/drawn` assumes. It is
  the simplest rule: `:drawn-from` then means only "came out of that stock", and
  `absorbable?` and `clearable?` (which accept `:consumable?` or `:drawn-from`) need no change.
  It adds `drawn_from` to what the judges see of a drawn consumable, which is true. The scene
  judge's `made` with `from` (`work/made-items`) **is switched to the helper** in the same
  change, dropping its `(and from (not consumable))` condition; work keeps deciding the
  placement (its `in`, place-bound focus or the worker's hands) and passes it. The assertion in
  `consumables_test/drawing-absorbing-and-fates` that a consumable has no `:drawn-from` becomes
  one that every drawn thing has it. A thing found with no `from` is not drawn and is made with
  `items/new-item` as now. The stock change stays in `taken-change`'s shape, as quantity-split
  says. Beyond the helper, the two designs agree: `find` says where a thing is and never moves
  it; `take {item: container, amount}` draws and moves in one step, but only what the `stock`
  says; and a refused draw sets nothing, leaving the absence for `find` to record.
- **Tidy judge:** not run by finding (no dirty mark). If the thing is left in its container
  and the container later becomes dirty, the tidy judge may fold it back into the stock. That
  is acceptable: it can be found again.
- **Steward:** a thing found and never taken is an ordinary old thing. If it is consumable or
  drawn from stock (`items/clearable?`), the nightly steward may clear it after its idle hours.
  `finder.md` already asks for `from` whenever a thing comes from a stock, so most such leftovers
  can go. A durable thing made lying loose (a spare apron) stays, as a thing put down does.
- **`:waiting` goods** are existing items. The finder answers `existing`, the reply says whom
  they wait for, and `take` settles the marker as now. Nothing about `identity-bound?` changes.
- **Closed containers:** a thing may be made inside one. The reply says it is closed. `take`
  already reaches into closed containers, so no `open` is needed.

## 7. People and things they carry

- **Existing:** unchanged. "Ben has the Pipe (pipe)." Asking for it (`say`, `converse`) or
  taking it (`take` refuses, unless the holder can't keep hold of it; `act-on` for a judged
  snatch) is up to the searcher.
- **What the finder sees of the people here** (decision 9). Today `finder-request` sends no
  people, and `here` flattens what others carry into `{id name aspects}` with no carrier, so the
  finder couldn't give `with` at all. A new top-level **`people`** list fixes that: everyone at
  the place but the searcher (`space/present`, plus `physical/dead-at` as the scene judge's
  people are gathered in `items/work`, decision 17), sorted by id, each with
  - `id`, `name`, their position's `title` (`positions/position`, when they hold one) and
    `appearance` (how they usually look) and `aspects` (how they differ now), as
    `work/person-thing` gives them;
  - `dead: true` for one of the dead;
  - `carrying`: what they carry, by `id`, `name` and `aspects` (and `for_sale` where a thing has
    one, below), replacing those entries in `here`, which becomes the loose things only.
  Never their `persona`, `notes`, `situation`, inner state, relations or goals: those are theirs
  or the judges' of inner state, and the finder judges only where a thing is. The searcher keeps
  their own entry (`searcher`) as now. A test checks that no other person's persona, notes or
  inner state reach the request (section 12).
- **New, `with`** (decision 4): the finder may place a thing on one of the `people` shown, and
  on nobody else, when the evidence says they would have it on them: their position (the
  housekeeper's keys), what they were seen doing or given, the searcher's account. It must not
  do so for something carried off or kept elsewhere. It changes what they carry without their
  action, but they are here and see it narrated, or are told of it if they can't see (`done-to`,
  section 4).
  The line in `finder.md` that something another person keeps on them "is not here" becomes:
  it is here, `with` them, and only they can hand it over.
- **Things on the dead** (decision 17): "search the body for the key" can find one. The dead
  lying here are among the `people`, so the finder may name what they carry as `existing` or
  place a new thing `with` them. `take` from the dead already works (`held-by-helpless`).
- **No rule about planting** (decision 16). A search for "the stolen brooch" with a suspect
  present could, in principle, make the brooch on them. No sentence is added for it: whether
  someone already has a particular thing is exactly what the finder judges from the evidence
  (the searcher's account is not proof, `finder.md` already says, and a thing elsewhere is
  never copied here). A special rule for particular things would be the kind of narrow case
  AGENTS.md warns against.
- `with` the searcher: things they would have about them (spectacles, a pencil). These are
  usually everyday things that need no finding, so this rarely comes up.

## 8. Shops and places of trade

A shop's goods are what the place supplies (`:store-profile`). Under the new rule, a thing found
at a shop is made there, on the slab or on the rail, and is not anyone's to take until it is
bought. Taking it unpaid is a `take` that the keeper and everyone else present see. Settling it
is up to the keeper and the searcher: agents already know shop goods are paid for ("goods for
sale come only from `buy`" in `things.md`, and the shopping rules), so **no new text about it
is added** (decision 2). The goose case works without a special rule: the keeper finds the
goose on her own slab (the supply is visible to the finder, below), and anyone may then be
quoted a goose and buy it.

**The finder sees the place's supply** (decision 3). As the scene judge does on
`selling-split-fixes` (49e06d6), `finder-request` adds `store_profile` to its `place` when
the location has a non-blank `:store-profile`, and `finder.md` gets a sentence like
`scene.md`'s without the part about the keeper's work (finding moves nothing, so anyone's
search, keeper's or customer's, may turn the goods up):

> A `place` with a `store_profile` is a shop, and the profile says what goods it keeps for
> sale. Like a container's `stock`, those goods are there untracked, open or closed: a thing
> it covers is likely here, and one it doesn't cover is rated as for any place.

A good found there lies here (perhaps with a `spot`, "on the slab") or is `in` a container
here, as the finder places it. This branch must merge `selling-split-fixes` before it is built.

**A thing with a `for-sale` aspect is read the same way** (decision 18). A seller's basket or
cart (selling-design phase 2), or a stall in a world file, carries its goods as a `for-sale`
aspect, not a `stock`. The finder already sees its aspects (in `here` when it lies loose, in its
carrier's `carrying` under `people` when carried, or in `containers`). `finder.md`'s sentence
on `store_profile` covers it in the same words: "a thing with a `for_sale` aspect says what goods
it holds for sale, untracked, read as a `stock` is". A good it covers is then placed as the
evidence says: `in` the basket when it lies here as a container, `with` the seller when they
carry it (on them, beside the basket, since a carried container can't take `in`), or lying here
beside a cart. No `from` names it (it has no `stock`, and `for-sale` is not `stock`, so no
`lacking` is set on it); nothing reduces the `for-sale` phrase, as nothing reduces it after a
sale.

A found thing and a bought one are different items. Buying "a goose" after finding one on the
slab makes a second goose from the quote. That fits AGENTS.md ("two similar things getting
mixed up is acceptable"). The steward clears whichever one is left over (it is consumable).
Making a quote name a particular thing is the unique-item quote that is out of scope.

**The refusal at places of trade goes** (decision 2). It existed only because finding handed
the goods over. What is removed:

- `rules/find-allowed?` and the private `find-everywhere?` in `src/manor/ruleset/rules.clj`,
  and the `find-for-sale` parameter of the `things` section there.
- `:find-everywhere?` in `src/manor/ruleset/init.clj` (option and state) and the docstring
  of `src/manor/ruleset.clj`, with its `:find-allowed? rules/find-allowed?` line.
- The generic `:items :find-allowed?` hook in `items/actions.clj` (`actions`' option and the
  call in `find`'s `:valid?`): Claudeworth's was its only use, in no other scenario or test,
  so it goes too. `:valid?` keeps "you can't find things while travelling".
- `rules/sections/things-find-everywhere.md`, `things-find-not-at-trade.md` and both
  `plain/` variants, and `{{find-for-sale}}` in `things.md`. The `plain/` `things.md` has no
  `{{find-for-sale}}` (and none of the "Use `find` only for…" sentence), so its two
  `things-find-*.md` files are already unused; they are deleted all the same. Neither the seller's half ("Sellers sell with `quote-goods` too") nor the customer's needs a
  replacement: `shopping.md` and `things.md` already say goods are bought and quoted.
- `docs/items/find.md` has no shop text; the interpreter texts have none (checked).
- Tests: `claudeworth_test/find-is-refused-at-service-places-unless-everywhere`, the
  "Never use `find` for goods that are for sale" assertion before it, and
  `claudeworth_trades_test` lines 74–75. That test's last check (line 959), that the rules
  say "Carry things such as dishes with `take` and `walk`; …", is about `work.md`, not finding:
  it moves to a test of the rules text that stays (beside the other `rules/rules` checks in
  `claudeworth_test`) rather than being lost.
- `dev/prompt_capture.clj`'s "rules-claudeworth-no-find-at-shops.md".
- Docs: the `:find-everywhere?` row of `README-FOR-AGENTS.md`; in `docs/scenario-authoring.md`
  the hook and option under "Finding", `:find-allowed?` in the `:items` key list, and the
  sentence on cottage trades and the forge; `things.md`'s row in `docs/prompts.md`; in
  `docs/archived/settings-design.md`, the same row of its table (≈442) and its other mentions (≈480,
  the space before `{{find-for-sale}}`; ≈686, `find-allowed?` among the rules' parts; ≈853,
  the "`find` refused at a shop" wording), each as a short note that the refusal went here.
- `dev/finder_check/variants/v0–v3*.md`, copies of older `finder.md` variants for a dev check,
  describe `found.portable`. They are history for that check; each gets a one-line note at the
  top that `portable` was replaced by placement (this design), rather than being rewritten.

Kept: history in `docs/roadmap.md`, `stores-and-aspects-design.md`, `selling-design.md` and
`quotes-and-portions-design.md` (each gets at most a pointer here), and `things.md`'s "goods
for sale come only from `buy`", which is about how things are made, not about `find`.

Two texts now read as conduct rather than mechanics: `things.md`'s "goods for sale come only from
`buy`" and `scene.md`'s "Anyone else gets them only by buying" (on `selling-split-fixes`). After
this change `find` plus `take` can put an unpaid good in someone's hands, so neither is a
mechanical truth any more. That is decision 2: settling it is for the keeper and the searcher,
and both sentences still say what ought to happen. They are left as they are; a real run will
show whether agents read them as a prohibition or a fact.

## 9. Per-turn limits

`find` stays a `:query` with `:per-turn 1`. It now takes one more step to have the thing:
`find`, then a free `take` in the same turn, so a `:tools` agent loses no turn. Under `:plain`
with `:plain-calls :first` it is one more message. Under `:chain` it is one more chain, because
the id is known only after the search; `interpreter/several-things-chain.md` already stops
after a search.

**Taking stays a separate, explicit step** (decision 5): `find` has no `take` flag. With one,
it would be too hard to tell apart the cases where an agent takes something it shouldn't (from
another person, from a shop) without realising it, because the taking would be hidden inside a
search. An explicit `take` is the agent's own choice, refused or seen like any other, so it
cuts down both refusals and special cases.

**Cost.** Under `:tools` the `take` is free within the turn, so nothing is added. Under `:plain`
with `:plain-calls :first`, every find that ends in having the thing costs one more agent call
and one more interpreter call: roughly $0.004 at the default model (AGENTS.md's $0.002 per
agent per round, twice), and only when something is found and then wanted. This is accepted;
how often it happens is not estimated here, and a real check (section 12) will show it.

## 10. Text, in all three audiences

| File | Change |
|---|---|
| `judges/finder.md` | Placement replaces `portable`: give `in` (a container here) or `with` (a person here) or neither (lying here). Choose by evidence and say nothing of it elsewhere. Lying here is right wherever the most sensible place isn't a container (a table, a mantelpiece), not only the floor; never invent a container for it. A thing a person here keeps on them is here, `with` them. `with` names one of the `people` shown (the dead included); `here` now lists only loose things, and what each person carries is under their entry. Nothing is handed to the searcher. An explicit `in` or `with` overrides `from`'s default. A place's `store_profile`, and a thing's `for_sale` aspect, are read as a container's `stock` is (the sentences in section 8). The `here` line about "what other people here carry", the `at` sentence (a container serving this place: a thing drawn from it is made lying here unless placed otherwise) and the "is not here" line about a person's pockets are revised to match. `spot` (section 3): "Give `spot` only for a thing that lies here, not in a container or on a person: a short phrase of where in this place it lies (on the kitchen table, under the window), at most {{advised-spot}} characters, from the evidence. Omit it when nothing shown suggests a spot. It only says where the thing lies, to the searcher and those here; it is not kept and moves nothing." The same holds for one listed candidate lying loose here. |
| `judges/tools/finder.md` | "…supply a new item and where it is here (in a container, on a person here, or lying here, perhaps with a `spot`)…" |
| `docs/items/find.md` (`:tools`, also read by the interpreter) | "Find out where a particular thing is here, so you can take it, ask for it, or be sure it's there. It is never moved: `take` it, or ask whoever has it. …" The "will also pick up" clause goes. |
| `rules/sections/things.md` and `plain/rules/sections/things.md` | "Use `find` only for something you must pick up…" stays. "To hand it over, `find` it first, then `give` it" becomes "`find` it, `take` it, then `give` it" (plain: "find it, take it, then give it"). |
| `rules/sections/things-find-*.md` and their `plain/` variants | Removed, with `{{find-for-sale}}` (section 8). Nothing replaces them. |
| `interpreter/several-things*.md` | Checked; no change expected ("a search is such a step" still holds). |
| `docs/prompts.md` | The finder's row (its new `advised-spot` parameter, `store_profile`), `things.md`'s parameters, the find doc. |
| `docs/scenario-authoring.md` | "Finding": the new `found` keys and `spot`, a shop's `store_profile` shown to the finder, no hand-over, the reply forms; no `find-allowed?` or `:find-everywhere?` (section 8). |
| `README-FOR-AGENTS.md` | The `:find-everywhere?` row goes. |
| `dev/plain_cases.edn` | `take-give`'s note ("walks and `find`s it (which picks it up)") and `find-twice`'s note are updated, and their expectations read again by hand. Re-running `clojure -M:plain-cases run` calls real models, so it costs money and needs the user's go-ahead; it is not part of the build. |

## 11. The mock finder

`mock-finder`: an existing name match gives `existing`, as now. Otherwise `certain` with
`found`: `from` the first container in scope with `stock` (`items/containers-for`), if there is
one (and `lacking` as now), so the default places it `in` that container when it is at the place
and lying here when it lies elsewhere (`find_test`'s `shelves`); with no such container, lying
here. No `spot`, no `with`. Nothing goes into anyone's hands. The scripted
mock policy (`ruleset/mock.clj`) and the mock days don't use `find`, so they don't change.

## 12. Tests

Updated, in `find_test`:

- `find-roll-thresholds-and-placement`: a hit lies here, or is `in` the `from` container, or
  is `in` or `with` as given. It is never the searcher's unless `with` is the searcher.
- The four reply assertions "…; you now carry it." become the new replies.
- `finding-a-thing-kept-as-an-aspect`: the goose is made lying here (or in the host container),
  the hook's aspect changes, and a following `take` gives it to the searcher.
- `finder-correction-and-no-store-mock` and `find-during-a-turn-and-limit-reset`: mock
  placements.
- `claudeworth_test` `find-is-refused-at-service-places-unless-everywhere`, its "Never use
  `find`…" assertion and `claudeworth_trades_test` lines 74–75: removed (section 8). The
  `find` checks at the general store and the public house in `claudeworth_test` stay.
- `finder-actor-context-and-container-contents`: the request's new `people` (id, name, title,
  appearance, aspects, `carrying`), `here` with loose things only.
- `consumables_test/drawing-absorbing-and-fates`: a drawn consumable now has `:drawn-from`
  (section 6, `items/drawn-item`).
- `deliveries_test` and `physical_test`: request-only, expected unchanged. Rerun them.

New:

- `find-makes-things-where-the-finder-says`: `in` an open container, `in` a closed one (the
  reply says closed, and `take` then works without `open`), lying here, `with` another person
  here (the carrier is in `visible-to`, the thing is in their view's `carrying`). Replay
  equals live.
- `finder-placement-checks`: `in` not a container here, `in` a container carried by someone,
  `in` a container lying elsewhere that serves this place, `with` someone elsewhere, and `in`
  with `with` are each refused with a corrective message, and a corrected answer is accepted.
  A valid `in` is accepted (the reach passed to `made-problem` is the place's containers). With
  `from` a container at the place and no `in`, the thing is `in` it; with an explicit `in` or
  `with`, that wins; with `from` the serving `shelves` in another room, it lies here and `take`
  then works.
- `finder-people-are-shown-without-private-state`: the request lists the people here (and a
  dead one lying here, marked dead) with what each carries, and contains no other person's
  `persona`, `notes`, `situation`, inner state or relations, though they have them.
- `found-on-a-person-is-done-to-them`: a thing placed `with` a person who can't see is still in
  that person's audience (`w/done-to :item/found`), while another person here who can't see is
  not; a thing `with` the searcher adds nobody.
- `found-on-the-dead`: a search at a body may name what the dead person carries (`existing`) or
  place a new thing `with` them; `take` then gets it.
- `drawn-item-placements`: `items/drawn-item` gives `:drawn-from` for consumable and
  non-consumable alike, `:in` the container by default, and each explicit placement; `find` and
  work's `made` both use it.
- `finder-reads-for-sale-things`: a basket with a `for-sale` aspect is shown with it (lying
  here and carried), and a good placed `in` it or `with` its carrier is accepted.
- `found-things-take-like-any-other`: after `find`, a `take` emits `:item/taken` visible to
  everyone here. Taking from the person it was placed `with` is refused as for any carried thing.
- `found-thing-left-is-ordinary`: a found thing drawn from stock and left untaken is a steward
  candidate after its idle hours. Finding doesn't mark the container dirty, and a later `take`
  does.
- `finding-elsewhere-reveals-nothing`: an existing thing carried by someone elsewhere gives the
  ordinary miss reply and no event naming them (an extension of
  `finder-existing-identification-and-privacy`).
- `finder-sees-a-shop-supply`: the request at a shop includes `store_profile` on its
  `place` (and not elsewhere), and a scripted answer making a goose on the slab is accepted at
  the keeper's search and at a customer's.
- `found-spot-in-reply-and-narration-only`: a `spot` with a thing lying here appears in the
  reply, the event and its narration, and not on the item (replay equals live); a `spot` with
  one existing loose thing appears in the reply and records no event; a `spot` with `in`,
  `with`, `from`, several `existing` ids or a contained or carried existing thing is refused
  with a corrective message; a `spot` with one existing thing that is elsewhere is dropped
  (the ordinary miss); one over 80 characters is refused by the schema.
- Narration and replies are checked as whole fixed strings (section 4).

`clojure -M:test` before committing. A real check afterwards needs the user's go-ahead (about 8
rounds, `:max-cost` 0.20, staged at the poulterer's with a keeper asked to set something by,
and in a house with a "find the keys" errand).

## 13. Phases (all built, section 17)

1. Schema, checks, events, `done-to`, reply and narration, the `people` list,
   `items/drawn-item` (and work's `made` switched to it), the finder's text, the mock, and the
   test changes (sections 3, 4, 6, 7 and 11).
2. Rules and tool text in the three audiences, the docs, and `plain_cases` notes (section 10).
3. Shops: the refusal and its texts go, and the finder sees the supply (section 8), after
   merging `selling-split-fixes`.

## 14. Open questions for the user

None. Every question asked was decided on 2026-11-18 (section 15), including the review's
findings (decisions 9–18, section 16).

## 15. The user's decisions (2026-11-18)

1. **Placement agreed** (section 3): the finder decides, `in` a container here, `with` a person
   present, or neither, lying in the room. Lying in the room covers any sensible spot that isn't
   a container (a table top, a mantelpiece), not only the floor; the finder's instructions say
   so and it needn't invent a container. Whether a desc or aspect may say the spot was left to
   be considered, with no new location mechanics (decided in 8).
2. **The refusal at places of trade goes** (section 8): `find-allowed?`'s use for it,
   `:find-everywhere?`, `things-find-not-at-trade.md` and its `plain/` variant, and every shop
   restriction in find's texts in all three audiences. A thing found in a shop is for the
   shopkeeper and the searcher to settle; agents already know shop goods aren't taken unpaid,
   so no new prompting is added. (`things-find-everywhere.md` is a shop restriction too and
   goes with it; the generic hook goes because nothing else uses it.)
3. **The finder sees a place's `store_profile`** (section 8), as the scene judge does on
   `selling-split-fixes` since 49e06d6, with a sentence like the scene judge's without the
   part about the keeper's work. This branch merges `selling-split-fixes` before building.
4. **The finder may place a new thing `with` a person** (sections 3 and 7), people present
   only.
5. **Taking stays an extra, explicit step** (section 9): no `take` flag on `find`. Otherwise
   it is too hard to separate the cases where agents try to take things they shouldn't (from
   another person, from a shop) without realising it; an explicit `take` cuts down refusals
   and special cases.
6. **No event or line for identifying an existing thing** (section 4), as now.
7. **No owner on found things** for now (section 5).
8. **An optional `spot`** (section 3): a short phrase of where a thing lying here lies ("on
   the kitchen table"), given in the same finder call, used only in the reply and the
   narration, never stored on the item, so it can't go stale. The finder may give one for an
   existing loose thing it identifies too, in the same call, for the reply only.

### The review's findings (2026-11-18)

An independent review of this design found one blocking gap, six things to fix and nine minor
ones (section 16). The user decided:

9. **The finder is shown the people here** (section 7): a `people` list (id, name, position
   title, appearance and aspects, and what each carries), never their persona, notes, inner
   state or relations, with a privacy test.
10. **`in` is a container at the place** (`items/containers-at`), section 3. The `from`
    default applies only when `from` is at the place; otherwise the thing lies here.
11. **Rejecting every `in` is a bug** to fix: `made-problem` is given the place's containers as
    its reach (section 3).
12. **Narration and replies use fixed forms** built from the item's id and its name as written,
    like today's `hit-reply` (section 4). Code never picks singular or plural, articles,
    pronouns or gender from model text.
13. **A person a thing is placed `with` is told of it** even when they can't see: a
    `w/done-to :item/found` returning the item's `:custodian` when it isn't the actor, with a
    code comment saying why, and a test (section 4).
14. **The other minor findings are fixed as the reviewer suggested** (section 16): an explicit
    `in` or `with` overrides `from`'s default; a `spot` on an existing thing elsewhere is
    dropped; the claim about the plain rules is corrected; the reason for no dirty mark is
    quantity-split's; the stale texts are listed; the two conduct sentences are noted; the
    cost is stated, and re-running `plain_cases` costs money and needs the user's go-ahead.
15. **`items/drawn-item` is part of this design** (section 6): one function for a new item drawn
    from a container's stock, with the placement passed explicitly, and one rule, that every
    drawn thing has `:drawn-from`; work's `made` is switched to it.
16. **No rule about planting evidence** (section 7). It is not an issue: whether someone already
    has a thing is for the finder to judge.
17. **Things on a dead body can be found** (section 7): the people list and `with` include the
    dead lying at the place (`physical/dead-at`), as the scene judge's people do.
18. **The finder reads a thing's `for-sale` aspect** (a basket, a cart), carried or lying here,
    the way it reads a shop's `store_profile` (section 8).

## 16. Review fixes

The independent review of 2026-11-18 (its findings checked against the code before each fix):

| Finding | What was done |
|---|---|
| **Blocking 1:** the finder can't see who is present, so it can't give `with` | Fixed (decision 9): a `people` list in `finder-request` (section 7), `here` loose things only, `with` checked against it (section 3), `finder.md`'s row (section 10), and the tests `finder-actor-context-and-container-contents` and `finder-people-are-shown-without-private-state` (section 12). |
| **2:** a container serving this place from another room; `in` defaulting to it | Fixed (decision 10): `in` must be in `items/containers-at`; the `from` default only when `from` is at the place, otherwise lying here (section 3); the mock (section 11) and `finder-placement-checks` cover `find_test`'s serving `shelves`. |
| **3:** `made-problem` with an empty reach rejects every `in` | Fixed (decision 11): `finder-check` passes `(items/containers-at world place)` as reach; `with` and `spot` checked beside it; `in` and `with` become `:in` and `:custodian` (section 3). |
| **4:** narration and replies that choose articles, number or pronouns from model text | Fixed (decision 12): fixed forms from the id and the name as written, as `hit-reply` (section 4's examples rewritten). |
| **5:** a blind person given a thing `with` isn't told | Fixed (decision 13): `w/done-to :item/found`, with its comment, and `found-on-a-person-is-done-to-them` (sections 4 and 12). |
| **6:** the finder could make evidence on a suspect | Not changed (decision 16): no special rule; the finder judges whether someone has a thing (section 7 says so). |
| **7:** the helper shared with quantity-split is missing | Fixed (decision 15): `items/drawn-item` with an explicit placement and `:drawn-from` on every drawn thing; work's `made` switched to it; consistent with `docs/archived/quantity-split-design.md` 8.3 (section 6). |
| **Minor 1:** `from` with `with` or another `in` unspecified | Fixed: an explicit `in` or `with` overrides the default (section 3). |
| **Minor 2:** a `spot` on an existing thing elsewhere unspecified | Fixed: dropped, the ordinary miss (section 3), tested (section 12). |
| **Minor 3:** the plain `things.md` has no `{{find-for-sale}}` | Corrected (section 8): its `things-find-*.md` files are already unused and still deleted. |
| **Minor 4:** the reason for no dirty mark | Corrected to quantity-split section 4's: a draw leaves the phrase alone until a judge looks (section 4). |
| **Minor 5:** stale texts not listed | Added (section 8): `dev/finder_check/variants/v0–v3*.md` get a note, `docs/archived/settings-design.md`'s other mentions, and `claudeworth_test`'s `work.md` check moved, not lost. |
| **Minor 6:** the dead can't be given things | Fixed (decision 17): the dead lying here are among the `people` and may be `with`; `found-on-the-dead` (sections 7 and 12). |
| **Minor 7:** for-sale baskets left open | Fixed (decision 18): `for-sale` read as `store_profile` is; placed `in` the basket, `with` its carrier or lying here (section 8), `finder-reads-for-sale-things`. |
| **Minor 8:** two texts now read as conduct | Noted and kept (section 8), under decision 2. |
| **Minor 9:** cost not estimated | Stated (section 9); re-running `plain_cases` costs money and needs the user's go-ahead (section 10). |

## 17. As built (2026-11-18)

Built as designed, in `items/find.clj` (`finder-people`, `placement`, the `with`, `spot` and
`in` checks, `hit-reply`), `items.clj` (`drawn-item`, `w/done-to :item/found`, the fixed-form
narration), `items/work.clj` (`made-items` through `drawn-item`), the finder's texts, the find
doc, `things.md` in both audiences, and the removals of section 8. Tests are in `find_test`
(the new ones under section 12's names, `finding-elsewhere-reveals-nothing` as its own test,
and `existing-waiting-goods-say-whom-for`), `consumables_test` and `claudeworth_test`
(`find-works-everywhere`, and `the-rules-say-how-things-are-carried-and-handed-over`, which
keeps the `work.md` check). Where the code needed a choice the design didn't spell out:

- **The `taken` host and `from` together:** `placement` tries `in`, `with`, a `from` at the
  place, a `taken` host that is a container at the place, then lying here, in that order. A
  host that is the room or a thing that isn't a container leaves the thing lying here.
- **`spot` with several `existing` ids** is refused even when only one of them is here, as
  section 3 lists "several `existing` ids" among the refusals.
- **Existing hits** carry `:place` and, for goods shown as waiting, `:waiting-for` inside the
  verdict, so the reply can say whom they wait for; nothing about them is recorded.
- **Narration** lower-cases a name's first letter after "the", as the other item narrations
  (`the`) already do; the reply keeps names as written, as `hit-reply` did.
- **The interpreter texts** were checked and need no change: `guide.md` already says a thing not
  in view is searched for first, and `several-things-chain.md` that nothing that needs a
  search's result follows it in a chain.
- `dev/plain_cases.edn`'s two notes are updated; the cases were not re-run (real models).

### The branch review's findings (2026-11-18)

All taken up; none declined.

- **The conversation rules** (`prompt.clj`'s `how-to-answer`) said a thing not carried "has to
  be found with `find`"; they now say found with `find` and taken with `take`. Speaking turns
  are rendered for `:tools` in both audiences (conversation lines are phase 5 of
  `docs/plain-interface-design.md`), so there is no `plain/` counterpart to change.
  `conversation-rules-say-find-then-take` checks the sentence.
- **A `spot` refused for a thing taken from a container** now says so ("or is taken from a
  container"), and `judges/finder.md`'s `spot` line names a container it is `taken` from.
- **The position title** is covered: `finder-people-are-shown-without-private-state` gives Ben a
  role with a title.
- **Fixed things a person moves** are left out of what they carry in the finder's `people`, as
  agents' views leave them out.
- `mock-finder`'s stray line break is gone.
