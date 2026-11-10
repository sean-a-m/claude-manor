# Descriptions that change

Status: built and mock-tested (branch `descriptions`); no real-model check yet. The user's
decisions of 2026-11-09/10.

## The problem

In `runs/claudeworth-small-20261109-223859` Judd hung the Claudeworth gate, and the scene judge
recorded it correctly in the two aspects it could change: the gate's `repair` ("hung true on the
gateposts…") and the gateposts' `state` ("gate hung between them"). Four other texts still said
the gate was broken and lying in the nettles: the item's name "Broken gate" (and id
`broken-gate`), its desc, the yard's desc ("a gateway with no gate in it") and the yard's detail
("a broken gate lies in the nettles"). Nothing could change those.

Two causes:

1. **The world was written with one fact in six places**, four of them fixed text. Most of the
   problem is how descriptions were written, not that they can't change.
2. **Some changes really do make fixed text false**: a room papered or refitted, a thing
   remade. Rooms especially can change a great deal.

## Decisions

1. **No renames.** Names and ids never change; ids are referenced by events and plans, and a
   name that holds a state is a mistake in the writing. (User, 2026-11-10.)
2. **Writing rules** (docs/scenario-authoring.md, "Writing names and descriptions"): a name says
   what a thing is, never its condition or position; a thing's desc says what it is made of and
   looks like; a place's desc and detail describe its fabric and outlook, never the state of
   things that have their own records; each fact in one place; the building's fabric (doors,
   walls, floors, roofs, windows) isn't items. The prompts that write things follow them: the
   finder's `found`, the scene judge's `made`, belongings, the architect's room desc, and (on
   branch goods-off-map) works' `item`.
3. **A place's `:detail` can change as well as its `:desc`.** Both are the place's fixed text;
   detail goes stale more often, since it holds what one notices on looking round.
4. **The scene judge may rewrite descriptions** that work made plainly false:
   `redescribed: [{thing, desc?, detail?}]`, for the place or a thing in focus, never a work's
   target (that changes only through the works outcome). Not for immediate acts or the steward.
5. **A place reviewer** runs after significant changes: a works job finishing (`:works/done`,
   at its place and, for a move or removal, the place the thing went to or came from), and when
   the GM asks with `review-place`. No nightly pass and no dirty-room tracking for now; the
   reviewer is a narrow call that could later be run on a schedule. (User, 2026-11-10.)
6. **The reviewer may change the place's aspects too**, since overlap between aspects and
   descriptions will happen however carefully they're defined. It never changes items: their
   text is left to the judges of the work done on them. (User, 2026-11-10.)

## What was built

- `items/redescribe`: the one function that sets an item's `:desc`, or a place's `:desc` and
  `:detail` (a blank detail removes it). Reducers call it: `:item/work-done` for the judge's
  `:redescribed`, and `:items/place-reviewed`. Works' `altered` (goods-off-map) is to call it too.
- The scene judge: the `redescribed` answer entry (at most 3), its checks
  (`item-judge/redescribed-problem`), the place's detail in the scene, `work_target` marking
  from the scenario's `:items :work-targets` (the ruleset's returns a works job's `:target`),
  and the instructions in `judges/scene.md`.
- The reviewer, `manor.mechanics.items.place-review`: `due` (places from `:works/done` and
  `:items/place-review-requested` since the world's `:places-reviewed-through`), the request
  (`judges/place-review.md`, tool `review_place`), checks, the GM-only `:items/place-reviewed`
  (with `:was`), the marker `:items/place-review-ran`, `:items/place-review-failed`, the mock,
  and the GM's `review-place {place why?}`. `engine.work/run-place-reviews!` runs each round
  after systems, so works finished by a system (goods-off-map's returns) are caught too.
- World fixes in claudeworth-small: the gate is `iron-gate` "Wrought-iron gate" with its state
  in aspects; the yard, passage, larder, back room, best bedroom, lumber room, stable and garden
  no longer repeat in their text what items or aspects say.

## For later

- Works `alter` on a place itself (goods-off-map): the room's aspects and desc/detail through
  `redescribe`, so building-fabric works (new hinges on the stable doors) need no invented item.
- A periodic review on a cadence, if stale rooms turn up that no work explains.
- A real-model check: a short claudeworth-small run with the gate hung by a works job, read for
  how often `redescribed` is used and whether every use was warranted.
- An offline review of world files with the same prompt, before a run.
