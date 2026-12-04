# Works

Work plans and orders (`manor.features.works`): the record, the works judge, actions, leaving and returning, and mock days. Part of the [scenario authoring guide](../scenario-authoring.md).

## Works (`manor.features.works`)

[fixtures-design.md](../fixtures-design.md), phases 1 and 2, and
[works-away-design.md](../archived/works-away-design.md) phases 2 and 3: lasting changes to the things of a place,
fixed ones included (install, fabricate, alter, remove), planned by anyone, given to anyone and carried out
as an ordinary timed item job whose outcome the scene judge decides. `spend-time` makes only
passing changes. Moving a thing is no work: anyone takes hold of it with `take-hold`, walks and
sets it down with `put-down` (custody, in [locations.md](locations.md); the `move` kind went in custody phase 4). Money (estimate, materials,
price) is integers in the setting's smallest unit (England: old pence), paid in full on
acceptance (phase 2a).

- **Its parts**, listed by `manor.ruleset/scenario` (a scenario of its own lists the same): `works/actions`
  (below), `works/adjudicators` (the works judge `:works/plan` and the return judge `:works/return`,
  each with its mock), `works/after-job` in `:after-job`, `works/early-reminder` as `:early-reminder`, the
  system `works/system` (`:works/returns`, after `:visits/tick`), `works/items-hooks` under `:items`
  (`:work-brief` and `:fixed-hint`), and with a `:calendar` `works/calendar-owner` as the managed owner
  `:works`. The ruleset wraps visits' `take-leave` with `works/wrap-take-leave` for works done away. Its `:observe` should call
  `(works/add-to-view view world id)`. Every ruleset scenario has it, and the ruleset's rules
  have the `rules/sections/works.md` section after "Things".
- **The record** in `[:state :work-orders]` by id (`"work-1"`, …, numbered by
  `[:state :work-order-count]`; `[:state :works]` is the architect's): `:planner`, `:kind`
  (`:install`, `:fabricate`, `:alter`, `:remove`), `:place` (where it is done: `judge/plan-place` when planned),
  `:target`, `:target-name` (its name when planned), `:from` (a targeted install: where its thing lay when planned), `:request` (the planner's words),
  the judge's `:summary`, `:who` (a recommendation, never enforced), `:household` (true when
  the household's own people can do it), `:trade` (when it wants a tradesperson: "gas fitter";
  advice only), `:item` (an untargeted install or a fabricate: the new thing, name, desc and
  aspects; an alter: the thing's desc and aspects as they will be, no name, since works never
  rename; a targeted install and an alter of the place have none), `:place-aspects` and
  `:place-aspects-before` (an alter with no target, of the place itself: its aspects after the work,
  and as they were when planned), `:place-desc` and `:place-detail` (such an alter, optional: the
  place's text as it will read, only where the work makes it plainly false), `:fate`
  (remove), `:estimate`, `:materials`, `:phases [{:doing :minutes :done}]`, `:known-to`, and
  once given `:orderer`, `:worker`, `:price`, `:priced-by` and `:account` (the paying account:
  `"household"` or the orderer's id); a work done away (fabricate or alter) has `:away? true`,
  `:away-days` and `:back-at` (the meeting place when planned, where it comes back), and once away
  `:due` (the round of the return), `:due-label` and `:left` (the round it went). `:status` goes `:planned` →
  `:offered` → `:accepted` (→ `:away` for a work done away, still open) → `:finishing` → `:done` or `:failed` (with `:outcome`, `:failure`
  and the new thing's `:made` for an untargeted install or a fabricate); `:cancelled` before acceptance; a decline returns it to `:planned`.
- **The works judge** (`manor.features.works.judge`, template `judges/works.md`, tool
  `work_plan` from `judges/tools/work-plan.md`): one checked narrow call per `plan-work`. It sees
  the setting's period and money guidance, the planner, the place and its things, the target and
  the request as data, and answers `{refused}` or a plan (`summary who household trade? item? place-aspects? place-desc? place-detail? fate?
  away? away-days? estimate materials phases`). Code checks only structure: `away` only for a fabricate
  or an alter of a thing (never an alter of the place), with `away-days` from 1 to `judge/max-away-days` (`arrivals/max-return-days`, 7); `household` a boolean and, when it's
  false, a `trade` of at most 80 characters; materials ≤ estimate ≤ £500 (authored
  units), the item's lengths, an item for a fabricate, an alter with a target and an install with no target
  (`judge/needs-item?`; a targeted install's item, if given, is dropped; a name only for a new
  thing, `judge/new-thing?`: an alter's item's name is dropped), for an alter with no
  target (`judge/place-alter?`) `place-aspects` instead, at least one, well-formed aspects (the
  place's whole set after the work; `place` then includes its `detail`), and optionally
  `place-desc` (≤ `items/max-desc`) and `place-detail` (≤ `items/max-detail`), trimmed, blank
  ones dropped, kept only for a place alter, a fate for a removal, exactly one phase
  of 30 to 120 minutes in half hours, as long as the judge thinks one worker needs
    (`judge/min-phase-minutes`, `max-phase-minutes`, `phase-step`). A bad answer gets one retry.
  The template says when a work is done away (the request says at the worker's own shop, or the
  trade would normally take it away); the mock never plans one.
  A targeted install's `target` carries `from`, the name of where it lies when that's not here.
  The template draws the line between `alter` (what a thing is) and upkeep (how it is, refused
  to `spend-time`), steers a fabricate of something built in place towards one install, and
  refuses a request that is only a move (take-hold and walk instead); code
  checks none of it. `judge/mock-judge` plans a removal as
  household work, and an install, fabricate or alter as a gas fitter's, carpenter's or
  upholsterer's, at no cost but their materials, and refuses a request starting with "refuse".
- **Actions** (tool docs in `docs/works/`):
  - `plan-work {kind request target? place?}`, free, returning its result at once, anyone, from anywhere (planning takes
    no time and only starts the work off, so the planner needn't be where it's done): the
    work's place is `judge/plan-place`, where the target lies for an alter or removal of a
    thing, otherwise `place` (an existing location) or, without it, where the planner stands;
    a fabricate takes no
    target, an install optionally a thing anywhere in the home (`space/home-location?` of its
    place), an alter or removal a thing anywhere (an alter with no target works on the place
    itself, its doors, walls, floors, windows: one open place alter per place,
    `works/open-place-alter`, apart from works on its things); a target never carried or inside
    something, and never a written character or goods waiting at a shop
    (`works/bound-against?`); at most 3 plans not yet
    given out; no other open work on the target (`works/open-work-on`: one open work per thing,
    the refusal naming it, its status and who has it, so the planner uses it instead). A
    container is an ordinary target, but a removal of one with a `:stock` aspect is refused until
    it is emptied (`works/stock-reason`, checked again at `do-work` and at the outcome, which then
    fails with reason `:stocked`). An alter keeps the target's `:stock` and `:lacking` as they
    are when the work is done: the plan (and a flawed outcome's `item`) may not give them, and an
    altered container's planned aspects plus the kept ones may not exceed 4
    (`judge/kept-count`).
    `:works/planned`, seen by the planner only (but see Views: open works are shown in the home). When the plan names a trade, its
    narration (`works/trade-hint`) says how to find one: someone `recommend`s with that trade as
    `wanted`, the planner `send-for`s the contact with the work's id in `about`, and `order-work`s
    it to them when they come. Nothing in contacts knows of works: a tradesperson sent for is an ordinary
    contact, and anyone may still be given the plan.
  - `order-work {id worker price? from?}`, free: a plan the actor knows (`works/knows?`: one of
    its people, or anyone in the home while it's an open work of the home), still planned; the
    worker someone here (any living participant, never checked for fitness) or the actor; `price`
    money text in the setting's money as people write it (`"£15 10s"`, `"3 taels 250 cash"`,
    read by `money/parse` against the pack's `:units`; a bare number or anything else is refused
    with an example from `money/example`), from the materials to the bound, the estimate by
    default; `from` `"household"` (default) or
    `"own"` (`money/account`; "own" needs a purse). `:works/offered` (both), or to oneself
    `:works/accepted` at once at the materials' price, paid then (the account must cover them);
    a `price` with an order to oneself is refused, as it would be ignored.
    The orderer and the worker join its `:known-to`. A work done away goes only to someone from
    elsewhere (`visitors/from-elsewhere?`: they can `take-leave` with a return time).
  - `revise-work {id price}`, free, the orderer or the worker while offered, the two together;
    `price` money text as for `order-work`, materials ≤ price ≤ the bound. `:works/revised` (both) sets `:price` and `:priced-by`.
  - `accept-work {id}`, free, whoever didn't set the current price (`works/answerer`: the worker
    after an order or the orderer's revision, the orderer after the worker's), the two together,
    the account able to pay (`money/spend-reason` for the orderer, who may hear the balance; the
    worker hears only "the household account can't cover £2", never a balance).
    `:works/accepted` (both) carries `:account :paid :labour`; its reducer debits `:paid` from
    `[:state :accounts account]` and credits `:labour` (price − materials) to the worker's
    purse (`fnil +`, opened if absent). Ordering to oneself pays the materials only, no labour.
    Paid from the household, the work enters its order book (Order books in [shop-and-deliveries.md](shop-and-deliveries.md)), settled by its outcome.
  - `decline-work {id}`, free, the worker only, needing no one present: `:works/declined`
    (both), back to planned.
  - `cancel-work {id}`, free, the planner only, before acceptance (someone who offers another's
    plan can't cancel it; the worker can decline it): `:works/cancelled`, seen by its `:known-to`.
  - `do-work {id}`, final, the worker, at the work's place (`works/work-place`: an install's,
    fabricate's or place alter's place, else where the target lies), the target still there and not carried, no
    job for the work already going (a targeted install's thing may lie elsewhere: the job covers
    bringing it, and nothing checks the way; `works/work-target-reason` is where such a check would go):
    an `:item/work-begun` with `:work-order {:id :phase}`, `:doing` the phase's text, due after
    the phase's minutes not yet worked, and the occupation. The job's item is the target, or the
    place for an install, a fabricate or an alter of the place. A work done away has nothing to
    do here: `do-work` refuses it with the next step (`works/away-next`).
- **An alter done away** needs its thing in the worker's custody when they leave
  (`works/has-target?`): they get it with `take-hold` (or `take`, if it isn't fixed), and it goes
  where they go as anything in custody does. Nothing records that they have it: set down, given
  away or taken from them, it's simply not theirs to take away.
- **Leaving** (`take-leave`, wrapped): someone not dismissed with away works that would go
  (`works/going-works`: an accepted alter whose thing they have, an accepted fabricate) must give a return time at
  least the longest `away-days` ahead (`works/leave-reason`); then `:works/away` for each (status
  `:away`, `:due`, `:due-label`; the thing stays with the now-away worker, on no place), seen
  by those present, the planner and the orderer, and the calendar entry's cancellation, all
  before the leaving's own events. Someone dismissed, or leaving with no return time, takes no
  work away: it stays accepted (and what they carry goes with them, as always).
- **The return** (`works/return-system`, `:works/returns`, after visits' tick so it sees this
  round's arrivals): an `:away` work settles as soon as its worker is active again
  (`works/returning-works`), whatever `:due` says: back early, it settles then. Its compose step
  asks the return judge (`manor.features.works.return`, template `judges/works-return.md`, tool
  `work_return` from `judges/tools/work-return.md`) once per work, with `works/return-input`: the
  era, the plan (kind, summary, who, the planned thing, an alter's thing as it was), the worker
  (name, trade from their contact or position title, persona), `away-days`, `days-away` and a luck
  roll (`works/return-luck`, `rng` keyed on the work). The answer `{outcome item?}` is checked for
  structure only (the item's desc, lengths and aspects, kept only for `flawed`; its name
  optional and used only for a fabricate's new thing), with one retry; a
  failed call counts as as-planned; the mock always answers as-planned. The tick applies it
  through `works/outcome-events` at `:back-at` (`:away? true` and `:luck` in the data): an alter's
  thing (same id) leaves the worker's hands and is set down fixed at the meeting place, as
  planned, as judged (flawed) or unchanged (failed); a fabricate makes a new fixed thing there owned
  by the paying account (failed: nothing). A thing no longer in the worker's hands isn't moved.
  Seen by those at the meeting place, the worker, planner and orderer; narrated "Hale is back with
  work work-1: the Kitchen chairs (kitchen-chairs), altered, left at the Carriage sweep."; its view's `next` (`works/returned-next`) says where the thing is and to take hold of it
  and walk, or plan an install. Replay applies the recorded events and calls nothing.
  - `plan-work`, `order-work`, `revise-work`, `accept-work` and `decline-work` are also
    speaking-turn tools (`works/speaking-actions`; ordering only to someone in the conversation
    or oneself). `plan-work` there has `:per-turn` `works/max-open-plans`, so a line may plan a
    bundle (a line, a `:speaking` turn, has at most 10 model calls; `manor.engine.turn/modes`). A line's tools are fixed when it starts, so `order-work` is offered on
    every line (a plan made earlier on the line can be ordered there); the others only while
    there's something for them to act on.
  - Money as shown: a plan reads "Materials £2, labour £1: estimate £3." (household work:
    "Materials £2; no labour charged (household work)."); an offer, its reply and the `works`
    view's `price` split it ("£9: materials £2, labour £7 to you").
- **The scene judge's `work` entry.** For a job with `:work-order`, `:items :work-brief` adds
  `judges/scene-work.md` and a `## The work` section, and the tool asks for `work: {outcome
  "as-planned"|"flawed"|"failed", item?, place-aspects?, place-desc?, place-detail?}` (an item's
  name optional, used only for a new thing; blank text dropped) (`judges/tools/judge-work-order.md`); see [Work and the judge](work-and-judges.md#work-and-the-judge).
  The work itself happens only through `work`, never `made` or `gone`.
- **`:after-job`** (scenario key: fns `[world job work result]`, run by `manor.engine.work` after
  a job's ending is emitted, returning events). `works/after-job`: stopped early with time worked,
  `:works/progressed` adds the minutes to the phase; finished, `:works/phase-done` (status
  `:finishing`) and, on the last phase, `:works/done` or `:works/failed` from the verdict's
  `work`, seen by those at the place, the worker, the planner and the orderer, plus the
  calendar entry's cancellation. Done: an untargeted install's or a fabricate's new fixed thing at
  the work's place, owned by the paying account (the judge's `item` if flawed and given); a
  targeted install's thing moved to the work's place and made fixed (a flawed one's desc and
  aspects from the judge's `item` if given); an alter's thing, same id, name, place, owner and the
  rest, with the planned (or flawed and judged) item's desc (through `items/redescribe`) and
  aspects (a flawed new thing with no name keeps the planned one); an alter of the place,
  the planned (or flawed and judged `work.place-aspects`) aspects set on the place
  (`items/place-aspects-changed`), those it had when planned and the set leaves out removed, ones
  gained since kept, and its `:place-desc`/`:place-detail` (each the flawed judge's if given, else
  the planned) set through `items/redescribe` (the event carries `:place`, `:place-aspects`,
  `:removed`, `:changed`, the phrases narrated, and any `:place-desc`/`:place-detail`; with
  `:place-alter? true` the place reviewer skips its place); or a
  removed target (`items-gone`, what was directly in it left at its place). No verdict counts as
  as-planned; a work whose target has gone fails (`:failure :gone`), and a targeted install whose
  thing is being carried fails (`:failure :carried`). Works never rename a thing (renaming may come later); narration names items as they are when
  read.
- **Staying on task.** `:early-reminder` (scenario key: `(fn [world agent-id] text-or-nil)`,
  added to the early turn reminder by `engine.seat`): one `agent/reminder-work.md` sentence per
  accepted work the agent isn't carrying out now. On acceptance the worker gets an all-day
  calendar entry `works-<id>` for today. `works/open-work?` (accepted or finishing; never
  away) keeps the worker out of hibernation. For a work done away the reminder is
  `agent/reminder-work-away.md`, with the next step.
- **`:items :fixed-hint`** ends `take`'s and `put-in`'s refusal of a fixed thing; works set it to
  `works/fixed-hint`, a function of the world and the thing: the open work on it if there is
  one (as `plan-work`'s refusal says it), otherwise `custody/fixed-hint.md`: take hold of it with
  `take-hold`, `walk`, `put-down` (custody phase 3), or plan a work to take it out.
- **Open works are public in the home.** Someone at a home location sees every open work
  (planned, offered, accepted or finishing) whose place is in the home (`works/public?`): under
  `works`, with id, kind, summary, who, trade, status, where, `planned-by`, `worker` once given,
  and for a plan nobody has taken `next` saying anyone may `order-work` it. No money. Settled
  and cancelled works stay with their `:known-to`. The events stay private as before; only the
  view and `order-work` change.
- **Views:** `works`, the plans `id` is one of the people of except cancelled ones: id, kind, summary, who, trade
  (when wanted), status,
  `ordered-by`, `worker` ("you" for the worker), `price` (in the setting's money), `priced-by`,
  `paid-from` ("household", "your purse" or "<name>'s purse"); once accepted with a price, `paid`
  ("in full when accepted; nothing more is owed for it"); while offered `next`, saying
  whether to answer (accept-work or revise-work, or decline-work for the worker) or whom
  they're waiting for; while accepted or finishing `phase` and
  `progress`, and for the worker `next` (the do-work hint with the place; for a work done away
  `works/away-next`: for an alter, take hold of its thing unless they have it, then take-leave
  with a return time on or after a date); while away
  `next` for everyone who sees it ("Hale has the Kitchen chairs away, due back about …"); once
  settled `result`. The operator's entries add `away-days` and, while away, `due`; the household's
  order book shows an away work as agreed and paid, away, with its due time
  (`purchases/work-away`).
- **Mock days** script works with plain tool entries: ids are deterministic (`"work-1"` for the
  run's first plan), so `[:order-work {:id "work-1" :worker "nellie"}]` follows a `plan-work`.
  `works_test/a-scripted-day-removes-the-cabinet` is the example;
  `a-gas-fitter-is-sent-for-and-fits-the-gasolier` scripts a tradesperson from elsewhere (whose
  id isn't known in advance) with a policy that maps a placeholder to `contact-1`'s person.
