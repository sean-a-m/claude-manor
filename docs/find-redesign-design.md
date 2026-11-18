# Finding: make it somewhere, then say where

**Status:** design, nothing built. Branch `find-redesign-design`. It carries out the user's
decision 2 of 2026-11-17 (`docs/quotes-and-portions-design.md`, section 4). Quotes for a unique
item are out of scope. Read `docs/containers-as-stores-design.md` first.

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
| none | **`in`**: the id of a container here (any container, open or closed, at any depth) it is in. Defaults to `from` when `from` is given |
| none | **`with`**: the id of a person here (the searcher included) who has it on them |

If neither `in` nor `with` is given (and no `from`), it **lies here**. `in` and `with` together
are an error. Code checks only structure. `in` must be a container in `items/containers-for`
at the place and must not be a container carried by someone (one carried by someone is reached
through `with`). `with` must be someone `space/present` at the place. `from` is checked as now.
The finder decides where the thing is because it is the one with the evidence (the place,
containers, history, people's positions). No other judge is added.

`existing` answers are unchanged. An existing thing here, or carried by someone here, is
reported and never moved. An existing thing elsewhere is still "You don't find it."
(section 7).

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
  item changes`). Only the `:item` it carries is new: it has one of `:in`, `:place` or
  `:custodian`, as the finder placed it. The reducer is unchanged: it adds the item, applies
  `changes` and touches it. Replay holds, because the item and the roll are in the event.
  - It does **not** mark the container dirty. The finder could already set `lacking` in the
    same answer (the rule of the containers design, section 5). Taking the thing out later
    marks it dirty, as it does today.
  - `visible-to` stays `space/here`, so a person given the thing (`with`) sees it, since they
    are here.
- **`:item/not-found`**: unchanged (`lacking` and its cap, existing-elsewhere misses).
- **Existing things identified here** record nothing, as now: nothing changed. (See question 5.)

Narration (`n/describe :item/found`) says where the thing was found, from the event alone:

- `in`: "Ada looks for mustard and finds some in the pantry shelves."
- lying: "Ada looks for a lantern and finds one here."
- `with` someone else: "Ada looks for the keys: Mrs Thorne has them."
- `with` the searcher: "Ada looks for her spectacles and finds them on her."

The **reply** gives the id and where, and no tool names, so one text serves all three
audiences:

- "Mustard (mustard) is here, in the Pantry shelves (shelves)." For a closed container it adds
  ", which is closed".
- "A lantern (lantern) lies here."
- "Mrs Thorne has the Keys (keys)." / "You have the Spectacles (spectacles) on you."
- Existing hits: as now, adding "waiting for Mrs Thorne" when the thing is shown as waiting
  (`items/waiting?`), so a keeper knows whose it is.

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
- **Nothing elsewhere is revealed or changed.** A thing may be made only at the searcher's
  place and only on people present. An existing thing carried by someone elsewhere is still not
  found, with the same reply as any miss.
- **A closed container** gains one more thing, so its `holds` count in everyone's view goes up
  by one. That is true, and they saw the search.

## 6. Containers, stock, the tidy judge, the steward, waiting goods

- **Stock and `lacking`:** unchanged. A thing drawn from a container's `stock` is made `in`
  that container (the `from` default) with `:drawn-from`, so it is absorbable again. A miss may
  set `lacking` as now.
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
- **New, `with`:** the finder may place a thing on a person here when the evidence says they
  would have it on them: their position (the housekeeper's keys), what they were seen doing or
  given, the searcher's account. It must not do so for something carried off or kept elsewhere.
  The line in `finder.md` that something another person keeps on them "is not here" becomes:
  it is here, `with` them, and only they can hand it over.
- `with` the searcher: things they would have about them (spectacles, a pencil). These are
  usually everyday things that need no finding, so this rarely comes up.

## 8. Shops and places of trade

A shop's goods are what the place supplies (`:store-profile`). Under the new rule, a thing found
at a shop is made there, on the slab or on the rail, and is not anyone's to take until it is
bought. Taking it unpaid is a `take` that the keeper and everyone else present see. The goose
case now works without a special rule: the keeper finds the goose on her own slab (with the
supply visible, question 1), and anyone may then be quoted a goose and buy it.

A found thing and a bought one are different items. Buying "a goose" after finding one on the
slab makes a second goose from the quote. That fits AGENTS.md ("two similar things getting
mixed up is acceptable"). The steward clears whichever one is left over (it is consumable).
Making a quote name a particular thing is the unique-item quote that is out of scope.

**`find-allowed?`'s refusal at places of trade** existed only because finding handed the goods
over. Under the new rule it isn't needed. Proposal (question 2): remove Claudeworth's use of it
and the `:find-everywhere?` option, merge the two `things-find-*` rule sections into one
`find-for-sale` sentence, and keep the generic `:items :find-allowed?` hook for scenarios:

> `find` shows you where a thing is; it doesn't make it yours. Goods for sale, in a shop or
> from what a seller has brought, are bought: ask whoever is selling, and `buy` what they quote.

## 9. Per-turn limits

`find` stays a `:query` with `:per-turn 1`. It now takes one more step to have the thing:
`find`, then a free `take` in the same turn, so a `:tools` agent loses no turn. Under `:plain`
with `:plain-calls :first` it is one more message. Under `:chain` it is one more chain, because
the id is known only after the search; `interpreter/several-things-chain.md` already stops
after a search. Question 4 asks whether a `take` flag on `find` is wanted.

## 10. Text, in all three audiences

| File | Change |
|---|---|
| `judges/finder.md` | Placement replaces `portable`: give `in` (a container here) or `with` (a person here) or neither (lying here). Choose by evidence and say nothing of it elsewhere. A thing a person here keeps on them is here, `with` them. Nothing is handed to the searcher. With question 1, a place's supply is evidence of presence, read as a container's `stock` is. |
| `judges/tools/finder.md` | "…supply a new item and where it is here (in a container, on a person here, or lying here)…" |
| `docs/items/find.md` (`:tools`, also read by the interpreter) | "Find out where a particular thing is here, so you can take it, ask for it, or be sure it's there. It is never moved: `take` it, or ask whoever has it. …" The "will also pick up" clause goes. |
| `rules/sections/things.md` and `plain/rules/sections/things.md` | "Use `find` only for something you must pick up…" stays. "To hand it over, `find` it first, then `give` it" becomes "`find` it, `take` it, then `give` it" (plain: "find it, take it, then give it"). |
| `rules/sections/things-find-*.md` and their `plain/` variants | Merged into one (section 8), or reworded if the option stays. |
| `interpreter/several-things*.md` | Checked; no change expected ("a search is such a step" still holds). |
| `docs/prompts.md` | The finder's row, `things.md`'s parameters, the find doc. |
| `docs/scenario-authoring.md` | "Finding": the new `found` keys, no hand-over, the reply forms, `find-allowed?` as a generic hook only. |
| `README-FOR-AGENTS.md` | The `:find-everywhere?` row, if it goes. |
| `dev/plain_cases.edn` | `take-give`'s note ("walks and `find`s it (which picks it up)") and `find-twice`'s note are updated. Their expectations are checked again. |

## 11. The mock finder

`mock-finder`: an existing name match gives `existing`, as now. Otherwise `certain` with
`found`: `from` and `in` the first container with `stock`, if there is one (and `lacking` as
now), otherwise lying here. Nothing goes into anyone's hands. The scripted mock policy
(`ruleset/mock.clj`) and the mock days don't use `find`, so they don't change.

## 12. Tests

Updated, in `find_test`:

- `find-roll-thresholds-and-placement`: a hit lies here, or is `in` the `from` container, or
  is `in` or `with` as given. It is never the searcher's unless `with` is the searcher.
- The four reply assertions "…; you now carry it." become the new replies.
- `finding-a-thing-kept-as-an-aspect`: the goose is made lying here (or in the host container),
  the hook's aspect changes, and a following `take` gives it to the searcher.
- `finder-correction-and-no-store-mock` and `find-during-a-turn-and-limit-reset`: mock
  placements.
- `claudeworth_test` `find-is-refused-at-service-places-unless-everywhere` and
  `claudeworth_trades_test` (line 74): removed or rewritten as question 2 decides. The same
  goes for `rules` text assertions on "Never use `find`…".
- `deliveries_test` and `physical_test`: request-only, expected unchanged. Rerun them.

New:

- `find-makes-things-where-the-finder-says`: `in` an open container, `in` a closed one (the
  reply says closed, and `take` then works without `open`), lying here, `with` another person
  here (the carrier is in `visible-to`, the thing is in their view's `carrying`). Replay
  equals live.
- `finder-placement-checks`: `in` not a container here, `in` a container carried by someone,
  `with` someone elsewhere, and `in` with `with` are each refused with a corrective message, and
  a corrected answer is accepted.
- `found-things-take-like-any-other`: after `find`, a `take` emits `:item/taken` visible to
  everyone here. Taking from the person it was placed `with` is refused as for any carried thing.
- `found-thing-left-is-ordinary`: a found thing drawn from stock and left untaken is a steward
  candidate after its idle hours. Finding doesn't mark the container dirty, and a later `take`
  does.
- `finding-elsewhere-reveals-nothing`: an existing thing carried by someone elsewhere gives the
  ordinary miss reply and no event naming them (an extension of
  `finder-existing-identification-and-privacy`).
- With question 1: `finder-sees-a-shop-supply`, where the request at a shop includes its
  profile, and a scripted answer making a goose on the slab is accepted at the keeper's search
  and at a customer's.

`clojure -M:test` before committing. A real check afterwards needs the user's go-ahead (about 8
rounds, `:max-cost` 0.20, staged at the poulterer's with a keeper asked to set something by,
and in a house with a "find the keys" errand).

## 13. Phases

1. Schema, checks, events, reply and narration, the finder's text, the mock, and the
   `find_test` changes (sections 3, 4, 7 and 11).
2. Rules and tool text in the three audiences, the docs, and `plain_cases` notes (section 10).
3. Shops: the finder sees the supply and the refusal goes, if the user agrees (questions 1 and
   2).

## 14. Open questions for the user

1. **Should the finder see a place's `store-profile`?** Decision 3 shows it only to the scene
   judge. Without it, the keeper's own `find` for a goose still can't see that geese are sold
   there. Lean: yes, with the same helper and the same sentence as the scene judge.
2. **Remove the refusal at places of trade** (`:find-everywhere?`, Claudeworth's
   `find-allowed?` and the second rules section), now that finding hands nothing over? Lean:
   yes, keeping the generic hook.
3. **May the finder place a new thing on another person (`with`)?** The user's decision covers
   existing things people carry. Making a new one on someone (the housekeeper's keys) changes
   what they carry without their action, though they are present and see it. Lean: yes, only
   for people here, with the instruction in section 7.
4. **One more step to have a thing.** Accept the extra `take` (one more message under `:plain`)?
   Or add an optional `take: true` to `find`, which, once the thing is placed, runs an ordinary
   `take` (validated by `take-reason`, emitted and seen as any other)? Lean: accept the extra
   step for now. Add the flag only if plain runs show it costs.
5. **Should identifying an existing thing here be recorded** (a line "Ada looks for the pipe:
   Ben has it", seen by those here)? Today nothing is recorded because nothing changes. Lean:
   no, as now.
6. **Ownership of found things.** Found things have no `:owner`. Should the finder give one (a
   shop's goods its keeper's, a thing at the house the household's), so that `look` shows whose
   it is before someone takes it? Lean: not now. Others seeing a `take` was the point, and an
   owner is one more field to get wrong.
