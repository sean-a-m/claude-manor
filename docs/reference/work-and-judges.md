# Finding, work and the judges

Finding things, work and the scene judge, immediate acts (`act-on`, `take-hold`), the tidy judge and the nightly steward. Part of the [scenario authoring guide](../scenario-authoring.md).

## Finding

`find {what}` finds out where a particular thing is here, so the searcher can take it, ask
for it or be sure it's there. **It never moves anything** (docs/archived/find-redesign-design.md): a
thing found is made where the finder places it, in a container here, on a person here or lying
here, and taking it is the searcher's own `take` (free within the turn), seen as usual, so
taking a shop's goods unpaid or another person's things is visible to whoever is there.
Everyday things merely used in work need no finding: name them in `doing` instead. `what` is
1–60 characters. Offered with `:items` wherever you have a place, not while travelling; it does
not end the turn; it calls out through `:run` and has `:per-turn 1`.
It works everywhere, places of trade included (the `:find-allowed?` hook and Claudeworth's
`:find-everywhere?` option were removed with the redesign: they existed only because finding
used to hand things over).
`:items {:fixed-hint ...}` ends `take`'s (and `put-in`'s) refusal of a fixed thing: a string,
or `(fn [world item])` returning one; works set it to `works/fixed-hint`, which names the open
work on the thing or else says to take hold of it (`custody/fixed-hint.md`).

Every find asks the oracle; there is no deterministic name match. (One existed until
2026-10-30: in all real runs it answered 9 of 321 finds, models paraphrase what they look for,
and its replies by fate kept things that were only aspects from ever being found.)

1. the narrow `:items/find` adjudicator sees `what`, the place's id/name/desc/
   aspects, and the
   searcher's own `searcher` context: name, `nature` (persona), carried items (id/name), last 15
   notes (`{round, text}`) and `recent`, the last 20 narrated lines of their own view
   (`recent/lines`). `here` lists id, name and aspects for the loose things lying at this
   place (not containers or what is in them). `people` lists everyone else here, the living
   (`space/present`) and the dead lying here (`physical/dead-at`), by id, each with id, name,
   their position's `title`, `appearance`, `aspects`, `dead: true` for the dead, and
   `carrying` (id, name, aspects, so a `for-sale` too); never their persona, notes, situation,
   inner state or relations (`find/finder-people`). The `place` carries `store_profile` when
   the location has a non-blank `:store-profile`: a shop's goods, read like a container's
   `stock`, as a thing's `for-sale` aspect is.
   `containers` lists every container in scope (`items/containers-for`), open or closed, each
   followed by everything inside it at any depth, as the scene judge sees them
   (`judge/containers-json`: id, name, aspects, `in`, `container`, `closed`, `consumable`, and
   `at` for one lying elsewhere that serves this place). There is no `stores` list. The
   instructions say a container holds what its `contents` and `stock` say and nothing else
   (everyday supplies may be about; anything unusual, costly, special or one of a kind only if
   listed or in a stock), that a thing
   listed there is here and answered with `existing` if it is the one asked for, and that a
   thing not being listed is not proof that it was never brought, and a thing whose last known place is here (handled, taken off or set aside here, and not shown carried off, used up or kept on a person) is still here somewhere: it isn't rated `impossible` for want of a known spot. A thing may be here only as an aspect (a goose "hanging on the third hook" of
   the game hooks), so the aspects are evidence of presence.
   `history` is the last 20 narrated item events at this place after the world began, whoever
   saw them: `:item/added`, `:item/taken`, `:item/put-down`, `:item/put-in` and `:item/given`
   (placed by where the container is now), `:item/work-done`, `:person/acted-on`, `:items/stewarded`, `:item/found`
   and `:item/not-found` (`find/place-history`). It is the evidence of what is really here, so
   a thing another person put away here, unseen by the searcher, can still be found. No other
   person's notes or persona is supplied.
   It also sees `candidates` from the world's tracked, non-fixed items: every one
   here (including inside closed containers and carried by people here), then the 60 most
   recently touched (id breaks ties), id and name only. Before answering, the oracle may call
   `inspect {ids}` once, with up to 8 listed candidates (`find/max-inspect`): the reply gives
   each one's name, the first 200 characters of its description, aspects, owner, where it is
   now ("here", "here, in the Cupboard", "carried by you", "carried by Ben, here", "carried by
   Ben, elsewhere, in the Bedroom", "elsewhere, in the Morning room") and its last 5 narrated item events
   after the world began, whoever saw them (`find/inspect-view`). An unlisted id is an error
   sent back for correction. The inspect call doesn't spend a correction attempt; a second
   one, or one beside the `finder` answer, is ignored (`judges/ask-structured!` `:lookups`).
   The oracle may use all of this to judge whether the thing is here, carried, elsewhere or
   should be rated as another one here; it must never reveal it. Notes and recent lines help identify what the searcher means, not prove its
   presence: belief does not make a thing be here. Presence is judged from the place, its
   history, listed things and containers and their aspects and what the searcher can physically
   know. Recorded `:lacking` is authoritative.
   If `what` asks for a person, the oracle gives `person: true` alone: the reply points the
   searcher to `find-person`, with no roll, item or event.
   If the request refers to the same physical objects as listed candidates (particular
   letters, lists, joints), the oracle gives `existing: [<id> ...]` instead of inventing
   second copies: 1–8 ids (`items.find/max-existing`), with a bare string decoded as a one-id
   list. When a request covers several listed things ("the birds", "what I am carrying"),
   the prompt encourages all their ids rather than a new combined item; combining isn't
   categorically forbidden. A different object that merely shares a name is not a match. For a
   matching candidate elsewhere, the oracle decides whether the searcher means that very object
   (`existing`, a miss) or, on the evidence, something else (another kind of thing, or another
   such thing here; then it rates the odds as usual). A `found` item is never a listed
   candidate.
   This list is for identification only and must never be mentioned. Only listed ids are
   accepted; an unknown or capped-out id anywhere in the list is refused and sent back for
   correction, within the usual four total attempts. Duplicate ids are reported once, in answer order. For each item here (lying,
   in a container here, or carried by someone here), reply on its own line where it is,
   without a new event or moving it. If any are here, ids elsewhere add nothing to the reply
   or events. If all are elsewhere, give the ordinary "You don't find it." and emit an ordinary
   `:item/not-found` with the vector `:existing` in its data, never narrated, and no aspect path/change.
   Its visibility and narration are identical to any ordinary storeless miss; nobody learns
   anything about other rooms. No new item or `:lacking` is recorded; no roll is needed.
   Otherwise its `finder` tool returns `likelihood` (`certain`, `likely`, `even`, `unlikely`,
   `impossible`), `found {name desc aspects? consumable from? in? with?}`, an optional `spot`
   and an optional short
   `lacking` value (advised 100 characters, accepted up to 200). `likelihood` and `found` are optional in the JSON
   schema to allow `existing` alone, but checked as required without it, even for impossible odds:
   the engine, not the model, decides. The oracle supplies `lacking` only for a missing supply
   that a listed container with stock would be expected to hold, naming it in `found.from`.
   `lacking` is that container's complete new `:lacking` value, not a phrase to append: the
   absences already recorded plus this one, `; `-separated. If its `:lacking` already records this absence in any
   wording, the oracle omits `lacking`. Deciding what is already listed is the oracle's
   judgement; code doesn't parse or merge the list. For a particular thing
   (a coat, a letter, a joint bought for dinner), omit `lacking` and rate whether it plausibly
   exists here. No listed container with stock does not mean no particular thing can exist here.
   `from`, when present, must name a container in scope with a `:stock` or `:lacking` aspect;
   `lacking` without it is refused. `found.aspects` may not have `stock` or `lacking`.
   When the thing was only an aspect here, the oracle also gives `taken: {thing, aspect,
   value}`: the place, a thing lying here or a container in scope or something in one, one of its aspects, and that
   aspect's new value once the thing is taken ("" if nothing of it remains there). Code checks
   that the thing is one of those and has the aspect, and that it sets `stock` or `lacking`
   only on a container. A nonexistent aspect is refused with
   the available aspect keys (or an explicit statement that there are none), plus guidance
   that omitting `taken` is valid when no recorded aspect is being extracted.
   Found names/descriptions/aspects
   have the normal item bounds; `consumable` is required.
   Where the thing is: `found.in` must be a container at the place (`items/containers-at`:
   one lying here or inside one that does, open or closed; not one someone carries nor one
   serving here from elsewhere), checked by `judge/made-problem`; `found.with` must be the
   searcher or one of the `people`; both together are refused. With neither, a `from` that is
   a container at the place puts the thing in it, a `taken` host that is a container here puts
   it in the host, and otherwise it lies here (`find/placement`). An explicit `in` or `with`
   wins over those defaults. `spot` (1–80 characters, advised 60, `find/max-spot` and
   `advised-spot`) says where a thing lying here lies ("on the kitchen table"): allowed only
   with a `found` thing that lies here (no `in`, `with` or `from`), or with one `existing` id
   lying loose here; with anything else it is refused, and with one existing id that is
   elsewhere it is dropped (the ordinary miss). It goes only into the reply and the
   `:item/found` event's `:spot`, never onto the item, and nothing reads it back.
2. On the live world the engine rolls `rng/roll world [:find next-event-seq] 100` (0–99)
   against thresholds 100/75/50/25/0. Success emits `:item/found`: a fresh item with `:in`,
   `:custodian` or `:place` as placed; one with a `from` is made by `items/drawn-item` and has
   `:drawn-from` (every drawn thing has it, consumable or not; work's `made` uses the same
   helper). Finding marks no container dirty. With `taken`, its `:changes` hold the change to
   that aspect, as work records changes, and the reducer applies it: the goose leaves the
   hooks as it is made lying here. `w/done-to :item/found` is the item's `:custodian` when that
   isn't the searcher, so a person a thing is placed `with` learns of it without sight.
   Narration is in fixed forms from the ids and names: "Ada looks for mustard and finds the
   mustard in the pantry shelves.", "Ada looks for a lantern and finds the lantern here, on the
   kitchen table.", "Ada looks for the keys: Mrs Thorne has the keys.", with any `taken`
   change appended: "(Game hooks: empty)."
   Failure always emits `:item/not-found`. Only when the oracle supplied both `lacking` and
   a container source, set that container's `:lacking` to it. Never evict an unrelated aspect: a
   container with four non-lacking aspects records no aspect change. Without `lacking` or a source,
   record no aspect change either; never fall back to the place. A later search may disagree
   when an absence could not be recorded.

Both rolled outcome events record `what`, place, likelihood, roll key, roll and outcome,
visible to finder and people here. An existing-item miss records `what`, place, the `:existing` vector
and outcome only. Success records the complete item and source; failure records its
chosen aspect path and resulting aspects. Pure reducers apply them without calling or
rolling; replay equals live state. Replies, for a found thing and an identified one alike, say
where it is: "The Mustard is here (mustard), in the Pantry shelves (shelves)." (adding ",
which is closed" for a closed container), "The Lantern is here (lantern), on the kitchen
table.", "Mrs Thorne has the Keys (keys).", "You have the Spectacles (spectacles).", and for
goods shown as waiting ", waiting for Mrs Thorne"; or "You don't find it." Narration is short: "Daisy looks for mustard: there's none in the
pantry shelves." Bad answers receive up to three corrections (four total attempts); exhaustion emits only
system-visible `:adjudication/failed` (`:task :items/find`), plus usage, and replies neutrally
"you don't find it" without changing items/aspects. Calls log as
`adjudicator/items/find`, counted against cost. The default mock is certain, a plain item
drawn `from` the first container with stock in scope (in it when it is at the place, lying here
when it serves from elsewhere, lying here without one), never in anyone's hands, unless a
candidate name matches: then it gives `existing`. Ordinary mock scripts need not call `find`.

## Work and the judge

`spend-time {doing, hours?, on?}` (turn-ending, every role, offered only with
`:items`) spends time on work or a pastime:

The tool and scene-judge prompts restrict timed activities to the current location: no travel,
round trips, collection or delivery elsewhere, or work across several rooms. Movement within
one location and use of what the containers listed in the scene hold remain allowed. Writing about or planning work elsewhere is not travel.
Before starting, both `spend-time` and `work-on` run the small `:items/activity-check`
adjudicator through their `:admission` hook. It sees `doing` and the actor's room as they could
see it (`activity-check/room`): the place's id, name, description, detail and aspects; the things
lying loose; every container lying here with its aspects (`stock`, `lacking`) and all it holds,
closed ones too, as the judges see them (`judge/containers-json`); what the actor carries; and the
names of the other people here. Nothing of other rooms, history or private state, so it can't say
where else a thing is. What it allows and refuses is set by its instructions,
`judges/activity-check.md` (with the tool `judges/tools/check-activity.md`; see `docs/prompts.md`
for what they currently say), not by code, which checks only the answer's shape. The mechanism is
general admission, so the criteria can change without a new action path.

An accepted answer is `{:allowed true}`; rejection is `{:allowed false :reason "correction"}`.
Rejection leaves the job unstarted and any interrupted occupation intact, and the agent can
choose another action in the same turn within its usual step budget. Mixed activities are
rejected as a whole. Technical failure also starts nothing and returns a neutral error;
details are recorded as an operator-only `:adjudication/failed` event. The check uses the normal
judge model, checked-answer retries, usage logging and cost cap. It runs after the action's
ordinary validation and before any effect or interruption. Replay makes no check calls. Default mocks accept
scripted activities; tests supply explicit rejection and failure answers, not prose heuristics.

If travel slips through, the completion judge is still instructed to return no changes of any
kind and explain that movement actions are needed first, rather than completing local portions
or making fetched goods. Elapsed time is not refunded. This addresses Bessie's round-trip job
`job-2090` in `claudeworth-medium-20261031-191616`, whose judge created new geese instead of
collecting the existing purchase. The rejection path is mock/offline-tested; real-model
classification has not yet been checked.

- `doing`: advertised as 3–200 characters (`items/advised-doing`), with a soft limit:
  decoding accepts up to 400 (`items/max-doing`); 401 is refused with the usual length reason.
  The tool description says at most 200, and Malli's `:json-schema/maxLength` overrides the
  model-facing JSON schema to 200 while validation keeps `:max 400`. The alias uses the same
  limits. It reads after "is" ("dusting the china cabinet", "resting in the garden").
  `hours`: optional, 0.5–4, default 0.5; rounds as `clock/rounds-for` gives them,
  at least one. `on`: optional list of up to 6 ids: items here (in a container or not) or carried
  by you, the place you're in, a container in scope (one whose `:serves` names this place, though
  no bundled world uses it), or people here, yourself
  included (see [People's aspects](items.md#peoples-aspects)). Fixed items are fine; duplicates are dropped. A rejected id
  gets an actionable reason; a person elsewhere gets "Mrs Pell is not here; people here: you
  (dawson), Lady Ashby (lady-ashby)". No `on` is normal for a pastime, and most pastimes change
  nothing.
- `work-on {items, doing, hours?}` remains an alias for now: `items` (1–6 ids) means `on`, with
  the same effect. New scripts and briefs should use `spend-time` and `doing`, not `activity`.
  `sleep` in Claudeworth stays separate and unjudged.
- Its effect is a job, `:item/work-begun` (operator-only; data: the job), and an occupation
  (`occupation/occupy`, seen by the room: "Hale is dusting the china cabinet until 15:30") whose `:busy`
  carries the job id as `:job`. The job table is `(:item-jobs world)`, keyed by id (`"job-<seq>"`):
  `{:id :actor :items [..] :doing :place :started round :due round}`, with `:people [..]` when
  `on` named people (an id that is an item's or the place's is a thing, never a person). Read it
  with `items/jobs`.
- **Judged effects wait until the work is over.** At the start of each round, after arrivals,
  releases, hibernation and the tidy judge, and before approved bridges and systems, the engine takes the jobs that
  end, in order of `:due` then id (decided on the world as the round starts, before releases):

  | Situation | What happens |
  |---|---|
  | the worker has been retired | dropped: `:item/work-ended`, operator-only, no call |
  | the worker's `:busy :job` is no longer this job (they stopped after `rouse`, or something replaced the occupation) | stopped early; minutes worked = (this round − 1 − started) × minutes per round |
  | the job's `:due` has come | finished; minutes worked = (due − started) × minutes per round |
  | otherwise | still going on |

  `carry-on` keeps the occupation and its job, so the work runs to its end.
- For a stopped or finished job, **focus** (`item-work/focus-things`) is the named things still
  in reach: the room if named, and items at the job's place or carried by the worker, or a
  container in scope, each followed by everything inside it. `items/in-reach` stays items-only.
  The **scene** (`item-work/scene`) always includes the place, focus, up to 12 other loose
  things lying there (not containers or what is in them), `containers` (every container in
  scope not in focus, open or closed, each followed by everything inside it at any
  depth: `items/containers-for`), and people: those present, and the judged
  people (`item-work/judged-people`: the worker, wherever they are, then the people named in `on` who
  are still at the job's place, alive or dead). Dead people lying at the place are included too.
  **Judged things** (`item-work/judged-things`) are the place, focus, carried things,
  other loose things, the containers and all they hold, and the judged people, once each (a person whose id is also a
  judged thing's isn't judged). With no time worked, the job ends
  with `:item/work-ended`, seen by the worker and people at the place, and no call. Every other
  activity is judged, even one naming nothing at an empty place, because the worker can always
  change. The engine
  asks the scene judge and emits `:item/work-done`, seen by the worker and people at the place:
  `{:job :actor :place :doing :minutes :stopped-early? :luck :summary :changes [..]}`, plus
  `:gone [{:item :name :fate}]`, `:absorbed [{:item :name :into}]`, `:made [item ...]`
  (complete new items), and `:fetched [id ...]` (which made entries were drawn from a container's stock)
  when there are some. The judge is instructed to ensure its summary roughly matches
  `changes`, `gone` and `made` in the structured outcome; code does not judge the prose.
  Each change is `{:item id :aspect k :from s :to s}`, `{:place id ...}` for the room or
  `{:person id ...}` for a person; `:from` is nil for a new aspect and `:to` nil for one removed.
  Its reducer sets or removes each aspect (on the item, on the location under `[:space :locations
  id :aspects]`, or on the agent under `[:agents id :aspects]`), touches the changed
  items and named focus, removes gone and absorbed things (recording their fates), adds the
  made ones (touched too) and removes the job. Jobs with disjoint scopes (place, containers in scope,
  focus items’ places, the worker and the people named) are judged
  concurrently on the pre-batch world; overlapping jobs remain sequential, so a later judge
  sees an earlier one’s result. Events, usage and call logs stay in due/id order; on the same
  aspect the last applied wins. It reads "Nellie
  finishes sweeping the drawing room and dusting the piano. (Drawing room: swept, the hearth clean;
  Piano: dusted)." or "(Lady Claudeworth: hair dressed high, with combs)" (each thing's changes by their new values, which are whole phrases, or "no
  longer lacking" for an aspect `:lacking` removed, hyphens in the key read as spaces;
  "leaves off" when stopped early; the summary is left out when it only repeats the opening),
  followed by each thing gone with its own fate, with no label ("Rib of beef: eaten at supper.
  Goose: hung on the third game hook."), then "Made: Beef stock in the saucepan; Beef bones."
  when something was. A thing left on another shows in that thing's changes too ("(Game hooks:
  one goose hanging on the third hook)"). Absorption and drawing read "Put away: Loaf sugar (in the Pantry shelves).
  Fetched: Dripping tin."
- **Things gone.** `gone: [{thing, fate, on?, aspect?, value?}]` lists the things in focus,
  carried or `also_here` that stop being separate things, each with a required `fate` (1–200
  characters, 100 advised) saying what became of it. The judge asks whether someone could pick
  it up again as it was. If not, it's **used up**: no `on`, and only unfixed items marked
  `:consumable?` (food eaten or cooked into something else, fuel burnt, an ingredient used up).
  If so, or it's now part of something that stays (a goose hung on the game hooks, holly put up
  over the pictures, a note nailed to a door, an apron put on), it's **left on** that thing:
  `on` names the place, a judged thing or a judged person that isn't gone itself, and `aspect`
  and `value` set the aspect that now records it. Any movable thing may be left so, consumable
  or not, but not a fixed thing or one whose identity a mechanic needs
  (`items/identity-bound?`), and only one lying at the job's place or carried by the worker
  while there. The two shade into each other; the instructions say either is fine when it's
  unclear, since what matters is that the fate says what happened and anything still there is
  recorded in an aspect. The host's aspect is an ordinary change, checked and capped with the
  rest (it wins over a `changes` entry for the same aspect). The thing comes back only by a
  judged step: `find` (`taken`), or work making it again (below).
- **Promotion, absorption and fates.** Work may make at
  most two things (`items/max-made`). A `made` entry without `from` may be the activity's
  direct product from everyday supplies, with no tracked source or use-up needed (a letter,
  a list, plans, a dish). Keep `from` for drawing from a container's stock (a listed container
  with a `:stock` aspect), not for making a work product. A made thing may not have `stock` or
  `lacking` aspects (it is no container). Each entry gives `name`, `desc`, optional
  `aspects`, a required boolean `consumable`, optional `from`, `held` and `in`. Writing/drawing
  products are not consumable; dishes are. Make a thing only if someone will carry, hand over,
  serve or keep it; otherwise describe the result as an aspect (the room's table "laid for
  dinner"). Do not promote every utensil used. An everyday object the work used that had no
  record is recorded when the work leaves something in or on it that someone will come back for
  (entries written in a book): a `made` item, as it is now, if someone will carry or fetch it,
  otherwise an aspect of the place or a listed thing; never a particular object the state or
  the worker's account puts elsewhere.
- **The made review** (`manor.judging.made-review`). When a checked work verdict makes
  something with neither `from` nor `taken` (not for acts or hiring references), the judge gets
  one more turn in the same conversation: the new things by index, the finder's candidates
  (things here, then the 60 most recently touched, id and name, as the worker knows them: see
  Hidden things), one optional `inspect`, and a
  `review` tool. For each new thing it says new (fine for things of which there are many: a
  loaf, a duster) or `same: <candidate id>`. A candidate here or carried by the worker is used
  instead of a copy; one elsewhere isn't to hand, so nothing is made and the judge must give a
  new summary. Other effects stand, and aspects of things not to hand are never changed. If the
  review fails, the first verdict stands. Its calls are recorded as `judge`; the mock answers
  every thing new. A made thing gets a fresh id, the consumable flag, and
  the first gone thing's owner if any. A made entry may give `taken: {thing, aspect, value}`
  when it was until now only an aspect of a judged thing (the goose taken down from the game
  hooks): that thing must stay and have that aspect, which gets the new value ("" removes it).
  The judge describes it as it is now (faded garlands, not fresh holly). A drawn thing gets `:drawn-from`, consumable or not (`items/drawn-item`).
  Placement: `in` a named container in reach takes precedence; otherwise explicit `held: true`
  puts it in the worker's hands and `held: false` at the job's place. The judge is instructed
  that things naturally kept about the worker (a letter, a list, a note) are held; dishes and
  large things aren't. Without either option, keep the deterministic default: in the worker's
  hands when no place-bound focus was named, else at the job's place. A place-bound focus is the named
  room or an item lying at a place (including inside a container), rather than carried.
  `absorbed: [{thing, into}]` folds an absorbable thing anywhere in the scene (focus,
  `carried`, `also_here` or `containers`) into the stock of a listed container that stays. It is
  removed, with fate "put away in the <container name>". **The same answer must give that
  container's `stock` in `changes`** (decision C9): the whole phrase for all it now holds
  untracked; it may repeat the present value (then no change is recorded) but can't be empty
  ("absorbing into the Pantry shelves (pantry) changes what it holds: give its stock in changes,
  ..."). An identity-bound thing is refused with a reason saying it must stay separate. All
  real contents of a container must be absorbable and absorbed
  too; the refusal names what is left when the judge was shown it all (the scene judge, the tidy
  judge and the steward, which sees every container here, always are). A thing cannot be both absorbed and
  gone. The judge's instructions ask it, before absorbing, whether anyone would later want that
  particular thing (decision C12): costly, rare, old, personal or one-of-a-kind things stay
  separate; a fine thing goes in only where the stock is already a collection of its like, the
  phrase still saying what the collection is. Code doesn't check this.
  Something partly used is not used up: change its `:amount` ("about 17 lb left").
  An activity happens in one place, and nothing is carried elsewhere by it: carrying something
  to another place doesn't make it gone. Leave it as it is; characters carry things with `take`
  and movement actions, and dishes are used up where eaten. When leftovers or supplies are
  put away into a container here (leftovers set in the pantry, groceries shelved), absorb
  them into that container: they join its stock and get a "put away" fate, and its `stock`
  is given. Never describe a thing as moved, hung up or put away
  in an aspect while leaving it a separate thing where it was: make it gone or absorb it. If
  nothing became of it, leave it as it is. This is judge guidance, not a new effect or semantic validator. Leaving any
  thing untouched is always a valid answer. For ordinary work, the judge may infer everyday
  objects, materials and tools reasonably available in the location and setting unless the
  supplied state says otherwise; separate item records or individually named aspects are not
  required; so are the everyday supplies such a place would ordinarily have, unless something
  shown says otherwise. What is unusual, costly, special or one of a kind is to hand only if it
  is tracked or a container's `stock` says so. Work on a container's stock is recorded in its `stock` and
  `lacking` without making each object a separate item. Dialogue alone does not establish a purchase, delivery, handover
  or movement of a particular object: the judge checks such claims against current state and
  must not endorse an unsupported transaction or invent its specific goods. This restriction
  does not make ordinary supplies unavailable. Judge independent work that remains possible,
  explain a missing prerequisite only when it actually prevents the work, and keep the summary
  in-world rather than referring to the judge's supplied scene.
- **The judge** is a narrow model call, not a character and not a bridge; characters never hear of it.
  `item-judge/judge-request` builds it from the worker's judge view (`item-work/judge-view`,
  the world as the worker knows it; hooks such as the brief, the work brief and the order
  books get that projected world too), from the optional `:items :judge-brief` (`(fn [world] text)`),
  optional suggested aspect keys with short glosses (`:items {:aspect-keys {:cleanliness "how
  clean or dirty it is" :repair "damage, wear or needed repairs" ...}}`), time, worker's name and persona, doing,
  what the worker carries (`- Carrying: Pipe (pipe)`, or `nothing`), minutes worked, whether stopped early, and luck (1–100, 50 ordinary, `rng` key `[:judge job-id]`).
  Claudeworth suggests cleanliness, repair, state, amount, stock and lacking. These aren't a
  closed vocabulary: other well-formed keys are allowed. The user message's scene is:

  ```clojure
  {:place {:id "kitchen" :name "Kitchen" :desc "..." :aspects {...}}
   :focus [{:id "kitchen-range" :name "Kitchen range" :desc "..." :aspects {...}}]
   :carried [{:id "goose" :name "Goose" :desc "..." :consumable true}]  ; only when there are some
   :also_here [...]
   :containers [{:id "larder-shelves" :name "Larder shelves" :container true
                 :aspects {:stock "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"
                           :lacking "flour; meat; eggs; vegetables"}}
                {:id "meat-safe" :name "Meat safe" :aspects {:repair "the gauze torn"} :container true :closed true}
                {:id "sirloin" :name "Sirloin of beef" :in "meat-safe" :consumable true}]
   :people [{:id "mrs-finch" :name "Mrs Finch" :appearance "..." :aspects {:apron "floury"}
             :doing "cooking dinner" :person true}
            {:name "Nellie" :doing "blacking the range"}]
   :recent ["[17:00] Mrs Finch says: ..."]}
  ```

  `people` lists everyone present and the judged people: those the judge may change are marked
  `person: true` and have their id, `appearance` and `aspects`; the others are context, by
  name and what they're doing. All may show `physical` (each faculty as `{level, cause?, set_at}`,
  with `set_at` a short time), `impediments`, and `dead: true`.
  When the scenario has `:inner` (see [Inner state](people-state.md#inner-state-manorcoreinner)), everyone's
  entry also has `inner` (every fixed key, an empty one as `{"value": ""}`, then the open
  ones, each `{"value": "...", "set_at": "18:30"}`), and the judged people's also have their
  `persona`, `situation` and `outlook` (the notes about the world their temperament gives
  them, a list of strings; see "A judge reads a person's outlook").

  Focus includes container contents as above, with `in` only when that container is also in
  focus or in `containers`; entries mark `consumable: true`, `container: true`,
  `closed: true` (a closed container) or `room: true` when appropriate,
  and `drawn_from` names the container a drawn thing came from.
  `carried` (work only, `item-work/carried-things`) has the same shape: what the worker holds
  that the job didn't name, with what's inside it, wherever the worker is, so work can still
  use it or leave it somewhere without the agent having named it.
  `also_here` has the same item shape, at most 12; containers and what is in them are excluded from it.
  `containers` has the same shape without `desc`, `closed: true` marking a closed container,
  `at` a container lying elsewhere that serves this place, and `in` naming the container for
  each thing inside one. There is no `stores` list. All of it is
  in reach: the judge may change, use up or absorb it though the worker didn't name it. The
  instructions say that things in a closed container the worker didn't name may be used where
  the work would naturally go to them, without narrating their discovery unless the worker
  would have opened it, and that something not in the scene is out of scope, not proved absent:
  the summary never says a thing is missing or never arrived because it isn't listed. No other
  rooms or other people's holdings (except the judged people's `carrying` for an act) are added
  to the scene. A focused container still includes its contents, open or closed, as before.
  `recent` is at most 10 narrated lines the worker saw since this job began, excluding events
  only they saw (notes and private replies); it uses `recent/visible-events` and the same
  narration as agent prompts, not a separate visibility rule. Shared whispers may be included.
  Room detail is not sent.
  Instructions say most activities change little and a pastime often nothing: empty answers
  are normal, and the judge must not invent events to make it eventful. A container holds its
  listed contents and what its `stock` says, and nothing else. Change only aspects affected by this activity;
  the place's aspects describe the room itself, not its contents.
  It has one required tool, `judge {changes: [{thing, aspect, value}],
  gone: [{thing, fate, on?, aspect?, value?}], absorbed: [{thing, into}],
  made: [{name, desc, aspects?, consumable, from?, held?, in?, taken?}], summary}`: each change sets one aspect of one
  thing, and `value: ""` removes it. With `:inner`, the tool also has `inner: [{person, key,
  value}]` beside `changes`, and the instructions an "Inner state" section (see [Inner state](people-state.md#inner-state-manorcoreinner)).
  Both work and acts also accept `physical: [{person, faculty, level, cause?, minutes?}]`,
  `impediments: [{person, key, value}]` and `died: [{person, cause?}]` (see [Physical status](people-state.md#physical-status-manorcorephysical)).
  These may change only judged people; faculty levels must fit the faculty, and `minutes`
  applies only to disabled consciousness. Death cannot be reversed: the dead may have only
  aspects and impediments changed (and held things transferred by an act). Impediments have
  their own cap of 3; their phrases and causes are never interpreted by code. Most work
  changes none of these; physical hurts belong in impediments, not outward aspects.
  Checked physical changes follow the work/act result as separate physical events with their
  own stored audiences and interrupts, never as arbitrary patches. The engine sends it through
  the run's LLM with the model `:judge-model` (a run option; nil means `:model`) and the run's
  `:reasoning` and `:max-tokens`, without holding the world lock. Each call is in the llm log as
  agent `"judge"` and its usage is an `:llm/usage` event, so it counts towards `:max-cost`;
  replay uses the recorded events and never calls it.
  **A work's job** (one with `:work-order`, from `do-work`; see `docs/fixtures-design.md`)
  also asks for `work: {outcome: "as-planned" | "flawed" | "failed", item?: {name, desc,
  aspects?}}`, before the summary; only then is `work` in the tool. It's required: an answer
  without it is sent back ("this job carries out a work: give work, ..."), and the item's
  aspects are checked like `made`'s. The verdict's `:work` is `{:outcome kw :item?}`. The
  scenario's `:items :work-brief` (`(fn [world job] {:instructions :section})`, set by
  the ruleset from `works/items-hooks`) adds `judges/scene-work.md` to the instructions and a `## The work`
  section (the plan, its `who`, the phase, the planned thing, the target and destination, and
  the worker's position or contact trade) after the activity. The work itself is applied only
  from `work`, by `works/after-job` (`:works/done` or `:works/failed`); side effects come
  from the ordinary fields.
- **Checks on the answer:** a change names a judged thing ("you may change only these things:
  hall, clock; not umbrella"); its aspect's name is normalised as argument names are
  (`glass_eye` and `glassEye` are `:glass-eye`) and must then be a key (`items/aspect-key?`); a
  value is at most 200 characters (100 advised); `stock` and `lacking` may be set only on a
  container ("the Grandfather clock (clock) isn't a container, so it can't have stock: ...");
  no thing may end up with more than 4 aspects besides an `amount`, counting those
  it has less those removed ("the Grandfather clock (clock) would have 5 aspects (...); a thing
  has at most 4, not counting amount: change one it has instead, or remove one with the value \"\""); a summary of 1-300
  characters. When the same aspect of a thing comes twice, the last counts. Other keys (a `desc`,
  a `name`) are dropped, so existing things keep their identity and descriptions, and unchanged
  values (or removing an aspect a thing hasn't got) are left out, as are changes to removed
  items. `gone` names things in focus, `carried` or `also_here` once each ("say what became of
  each thing only once"), each with a fate. One without `on` must be consumable and unfixed ("the
  Saucepan (saucepan) isn't consumable, so it can't be used up: if it's now part of something
  here, give `on`, `aspect` and `value`; otherwise leave it as it is"); one with `on` needs all
  three with a nonblank value, a host that stays, and a movable, untracked thing with the job
  (see Things gone). A container goes only with all its real descendants gone too, and one with
  a `stock` aspect only if the same answer clears it (S2). The check reads the world, not just the scene:
  hidden contents or contents beyond the 12-item cap cannot be orphaned. The rejection names
  no unseen things and suggests naming the container with `on` next time; `made` has at most 2 entries (name 1-60, desc 1-400 characters, optional
  aspects as above, required consumable flag, optional boolean `held`); any `from` must name
  a container with stock among the judged things. Source-free products need no use-up; whether they are the activity's
  direct product is the judge's decision, not a code classifier. An `in` must be a container in reach that is neither gone nor absorbed.
  A `taken` must name a judged thing that stays and an aspect it has.
  With `:inner`, the `inner` list is checked too (see [Inner state](people-state.md#inner-state-manorcoreinner)). Without it, an `inner` list
  is dropped like any unknown key.
  A bad answer is sent back with the reason, up to four total attempts. Exhausting those
  attempts, or an exception, gives `:item/work-done` with no changes and a
  neutral summary ("Hale finishes dusting the china cabinet."), plus an `:item/judge-failed`
  event (`:visible-to :system`) with the reason. The run isn't paused.
- **Mock runs:** a call with role `:judge` goes to the scenario's `:mock-judge` if it has one,
  else to `item-judge/mock-judge` (each focused thing gets cleanliness "just seen to", and each person
  named in `on` who is still here a state "just seen to"; it leaves the worker alone unless named,
  so without `on` it changes nothing and makes nothing, and never changes inner or physical state;
  an immediate act changes nothing by default). Thus `:mock-policy` never sees the judge. Its context has
  `:world :job :things` (all judged things), `:focus` (named things still in reach),
  `:minutes :stopped-early? :luck :step`, and it returns `{:tool :judge :args {..}}`.
  `item-judge/judgement` takes the response, world and judged things, so every check includes real
  container contents.

## Immediate acts: `act-on`

Opt in with `:items {:act-on? true}` (Claudeworth does). `act-on {on, with?, doing}`
is a final action, judged at once, not an occupation. `on` names 1–3 other people here, alive or
dead; `with` names up to 2 items here or carried by the actor; `doing` has the same bounds
as `spend-time`. The actor must be alive, conscious and at a place. Bound hands, a gag or
blindness do not forbid an act: the judge sees the statuses and decides what is possible.
Use it for immediate acts on people (seizing, binding, freeing, striking, searching, reviving);
use `spend-time` for longer care. Work's effects still wait until it ends.

Its `:run` calls the `judge-job` service with a deterministic `"act-<seq>"` job-like map with
`:act? true`, people from `on`, focus from `with`, and the actor's place. The work judge is
called inside the turn, before the next actor, with "An immediate act, a few minutes", no
time-worked line, and the usual luck roll. The judged people's `carrying` lists item ids and
names. The answer may change aspects, inner state when enabled, statuses, impediments and
deaths, but cannot make, use up or absorb things. Only an act accepts
`moved: [{item, to}]`: an item directly held by the actor or a named person, each item once,
to a judged person's id or `"place"` (dropped here). Container contents stay inside it.
Other people's or loose items cannot be transferred this way; known reachable items still
use `take`. Duplicate transfers or destinations outside the judged people are rejected;
no-op transfers are omitted. An entry's `item` may also be a judged person (the actor or one
named): `to` a living judged person puts them in that person's custody, taken (`:custodian`,
`:taken? true`, see Custody and following); `to: "place"` ends whatever custody they were in. It
is refused for someone moved to themselves or to the dead, for a loop of custody, and for more
than `custody/max-taken` (4) people taken and fixed things together in one person's custody;
freeing someone in nobody's custody, or moving someone to the person who already has them, is
omitted as a no-op. An entry's `item` may also be a **fixed thing** (custody phase 3) when the act
takes hold of it (the job's `:holding`, which only `take-hold` and `put-down` set; a fixed thing
merely used in `with` isn't moved) or a judged person has it, never a store, and only `to` the
actor or `"place"`: in the actor's custody it is still `:fixed?`, with `:custodian` and no
`:place`; set down it stands at the place, still fixed.

**`take-hold {of, with?, doing}`** (offered with `act-on`) is the same judged final act with
`of` in place of `on`: 1–3 other people here, alive or dead, not already taken by the actor,
or **fixed things** standing here (not inside anything, not a store; one held by a helpless person
may be taken hold of too); ordinary things are refused, pointing to `take`. The job puts the people under
`:people`, the fixed things under `:items` with `with` (a barrow) and under `:holding`, and the actor's view plus
`custody/max-taken` caps them before judging. The judge is told (`judges/custody-take.md`,
`judges/scene.md`) to weigh the person, the thing, what they already have and any aid, and to
refuse something built into the house, pointing to a `remove` work; a failed attempt simply
leaves `moved` out. Its job carries `:custody :take`, which adds a line to
the judge's activity (`judges/custody-take.md`) saying to put each in the actor's charge with
`moved` if it succeeds. **`put-down {item, doing?}`** naming a person the actor has taken lets
go of them: that call is judged through its `:run` (the `judge-job` service, job
`:custody :let-go`, `judges/custody-let-go.md`, `doing` defaulting to `custody/letting-go.md`);
a fixed thing in the actor's custody is set down the same way, judged (its job's `:items`,
`doing` defaulting to `custody/setting-down.md`), and stays fixed where it is set down; an
ordinary thing is put down free. Its `:ends-turn?` ends the turn only for the judged call. A follower can't be put down. `give` and `put-in`
refuse a fixed thing someone has with `custody/fixed-carried.md` (set it down with `put-down`),
and `take` refuses any fixed thing, even from a helpless person (whose fixed things may be taken
hold of). In views a fixed thing in someone's custody is in their `you.carrying` with `heavy:
true`; others see `moving: ["moving the wardrobe (wardrobe)"]` on the person (`custody/moving.md`;
`custody/beside.md`, "with the wardrobe (wardrobe) beside them", while they're helpless; in
`people-here`, `look` and the judges' scenes) instead of it in their `carrying`; the judge's
activity line `Carrying` marks it "fixed: they are moving it", and an act's `carrying` marks it
`fixed`. Someone with a fixed thing in their custody doesn't hibernate. Weight never slows anyone
yet. Moving a fixed thing is this and nothing else: works have no `move` kind (custody phase 4),
and an away alter's worker takes its thing with `take-hold` ([Works](works.md)). The mock judge succeeds at
both (`:custody` on the job); scenario mock judges should look at `:custody` too.

`:person/acted-on` records `{:act :place :on :with? :doing :luck :summary? :changes :moved?}`,
with the actor as `:actor`. Its reducer applies aspects and transfers (`:moved` entries
have `:item :from` and either `:custodian` or `:place`, or for a person `:person :from?
:custodian?`); physical and private inner changes follow
as their existing events. The act is seen by people here who can see, and always by the
people acted on unless unconscious. It interrupts named busy people even if no status
changed, except those made unconscious or dead. Its tool reply is the summary.
A failed judgement still spends the final action and records an act with no changes, a
neutral reply, and a system-only `:item/judge-failed`; there is no occupation.
Turns run one at a time, so an actor made unconscious or killed by an earlier act in the
round takes no turn. `:mock-judge` handles acts as well as work; inspect `:job :act?`.
The burglary fixture demonstrates both binding and a seizure with a transfer, without
classifying `doing` prose.

## The tidy judge

Putting a thing in a container, or taking one out, changes what it holds at once, but its
`stock` and `lacking` change only when a judge says so. So the reducers mark a container
**dirty** (`:items-dirty`, a set of ids in the world; `items/dirty`) whenever a deterministic
action changes its contents: `put-in` into it (and out of the container the thing was in),
`take`, `give` or `put-down` out of it, a thing added straight into it during play
(`:item/added` without `:start?`: belongings, not a world file's or `:init`'s items), and goods
a shop sends up out of it (`:deliveries/sent-up`). Changes a judge made itself never mark: the
scene judge's `made … in`, `gone` and `absorbed`, an act's `moved`, the finder's `from`, the
steward's, and works (install, move, remove). A container that is gone loses its mark. The
marks are reducer state, so they replay.

**When.** At the start of each round, after arrivals, releases, coming to and hibernation, and
before the jobs ending then are judged (`work/run-tidy!`). The dirty containers are grouped by
place (`tidy/due-places`): a carried one counts where its holder is (`items/current-place`),
and waits, keeping its mark, while they travel. Each place gets one call, the places
concurrently on one snapshot; then each place's records and its event are emitted in place-id
order. Places can't overlap, since a container is at one place.

**Skipped** without a call when code knows the judge could change nothing (`tidy/skip?`): no
container there has `stock` or `lacking`, and nothing in a dirty one is absorbable (a
notebook put in the sideboard). The marks are cleared all the same, by
`:items/tidied {:place :clears [ids] :skipped? true}`, `:visible-to :system`. **Past the run's
`:max-cost`** no call is made and the marks are kept, so the pass runs when the run goes on.

**What it sees** (`tidy/request`; agent `"tidy"` in the llm log, kind `:tidy` in the cache
report): the place (id, name, desc, aspects); `containers`, every container lying there and
every dirty one carried there, each followed by everything inside it at any depth, open or
closed, as the judges see them (`judge/containers-json`) with each thing's `desc` and `owner`,
dirty ones marked `dirty: true` and carried ones `carried: true`; and `recent`, the last 12
narrated item lines at the place (`find/place-history`). No people.

**What it may answer** (tool `tidy`, `resources/prompts/judges/tidy.md` and
`judges/tools/tidy.md`): `absorbed: [{thing, into}]`, `changes: [{thing, aspect, value}]` with
`aspect` only `stock` or `lacking` and `thing` only a container here (any of them, not just the
dirty ones), and `summary` (for the record, at most 300 characters). The checks are the scene
judge's (`judge/checked-verdict`): only absorbable things inside a container, a container only
with all it holds, `into` a container here that stays, each container absorbed into given its
`stock` in the same answer (C9; a repeated phrase is accepted and not recorded as a change),
identity-bound things refused. A bad answer is sent back with the reason; after the usual
attempts it fails, and `:items/tidied {:place :clears :failure reason}` (operator-only) clears the
marks with nothing changed, so one bad answer can't loop for ever.

**What it emits.** `:items/tidied {:place :summary :changes [..] :absorbed [{:item :name :into}]
:clears [ids]}`, seen only by the operator: nothing is narrated to the characters, who see the
result in their view. Its reducer applies the changes, removes the absorbed things (recorded
under `:items-gone` with the fate "put away in the <container>"), and clears the marks.

**Mock runs.** A call with role `:tidy` goes to the scenario's `:mock-tidy`, else
`tidy/mock-tidy`: it absorbs the absorbable things in the dirty containers (whole subtrees
only) into the nearest container that stays, giving its stock (its own phrase, or with none
the absorbed names), and on every container here drops the `;`-separated `lacking` entries
that name, by whole word, a thing now in a dirty container ("sugar" matches "Loaf sugar", but
"tea" does not match "meat"; meat put in the safe clears "meat" from the shelves beside it).
Its context has `:world :place :dirty`. The mock shop appraisal calls a line consumable when
its name has the word candle(s), soap, polish or matches, as the appraiser's rule does.

## The nightly steward

Opt in with `:items {:steward {:at "02:00" :idle-hours 6 :max-per-call 8}}`; absent means
no pass. Claudeworth currently uses `:idle-hours 4` for testing (the other values above
are unchanged); it may be raised again later. At round start **after ending jobs**, before approved
bridges and systems, the steward sees leftovers after work and before anyone creates new work.
It runs when the game clock reaches or crosses `:at`: the most recent scheduled time must be
at or after the run's clock start and not already recorded. A run starting at 20:00 skips that
day's already-past 02:00 and runs at the next 02:00; starting exactly at 02:00 runs immediately.
`:items/steward-ran {:day "1904-10-16"}` records the day under `:items-steward-day` in the
world, even with no candidates; replay reproduces the once-per-day decision.

Code selects things it may clear away (`items/clearable?`: unfixed, consumable or drawn from
stock, not a container with stock of its own) lying at the place, loose or inside any container
there at any depth, open or closed, never carried, untouched for at least
`idle-hours` of game time. Starting items age from the clock start. Candidates are grouped by
place (place-id order), oldest `:touched` first, id breaking ties, at most `max-per-call` per
place; excess waits for another night. Goods with a `:waiting` marker stay candidates like any
other: no code keeps them out. While shown as waiting, a candidate's JSON has `waiting: "for
Hale since Wed 12:30"`, and one instruction line says such goods are paid for, to be collected
or sent up, and are left unless plainly forgotten for days, then cleared away with `gone`,
never folded into stock: absorbing an identity-bound thing (`items/identity-bound?`) is
refused for every judge. The steward also sees **sleepers**
(`item-steward/steward-sleepers`): active people whose `:busy` has `:asleep?` or
`:hibernating?` (a routine keeping them out of play, such as Claudeworth's villagers), and who
haven't been roused, each at their location. Without inner state only those who have aspects,
physical statuses or impediments are sleepers; with the scenario's `:inner` (see [Inner state](people-state.md#inner-state-manorcoreinner))
everyone asleep or hibernating is, aspects or not. **Hindered** people
(`item-steward/steward-hindered`) are other active people here with statuses or impediments,
including the awake, roused and unconscious. The dead are never candidates. A place with
candidates, sleepers or hindered people gets a call; empty places cost nothing. Someone who
stays awake keeps their outward aspects: the steward may change only their physical problems,
not their aspects or inner state.

One narrow `ask-structured!` call per place sees only its place; with candidates, `containers`
(every container lying here, each followed by all it holds at any depth, open or closed, as the
tidy judge sees them: id, name, desc, aspects, owner, `in`, `consumable`, `drawn_from`,
`container`, `closed`) and `loose` (the candidates lying outside any container), each candidate
marked `candidate: true` (`item-steward/scene-things`); without candidates both are empty. Then
`sleepers [{id name appearance aspects physical? impediments?}]`, plus
`hindered [{id name appearance physical? impediments?}]`. Faculties have `level`, optional
`cause`, and `set_at` (a short time). Hindered people have no
private context or inner state in this request. With inner state each sleeper also has their
`outlook` (the notes their temperament gives them), their `inner` state (as the work judge sees it: every fixed key, with when each
entry was set), and how they spend the night: someone asleep has `went_to_sleep` (the round
of their last `:agent/occupied` in the run's events, `item-steward/occupied-since`; left out
when there's none, e.g. after a load that started them asleep) and `wakes` (their `:busy
:until`); someone hibernating has `doing` (their routine's activity) and `since`, from the same
event. Times are short ("Sat 22:30", "07:30"). No recent lines.
The `steward` tool accepts `changes`, `gone` (`[{thing, fate}]`, never `on`: the night leaves
nothing on anything), `absorbed`, `physical`, `impediments`
and required `summary`, never `made`, `moved` or `died`. It may absorb an absorbable candidate
(`items/absorbable?`, unchanged) into any container here, with or without a `stock` yet: the
one it is in, or for a loose one the container where such things are kept. Every container
absorbed into gets its `stock` in the same answer (C9; it may repeat the present phrase, and
then no change is recorded; it can't be empty). It may use up a candidate with a fate, change
any aspect of a candidate, or leave it; even non-consumable drawn candidates may be used up
(discarded). It may set or clear `stock` and `lacking` on any container here, and nothing else of
one (`tidy/change-scope-problem`, shared with the tidy judge). Things shown only for context
can't be used up or absorbed: "fresh-in isn't marked candidate: it is shown only for context,
and stays as it is; you may use up or absorb only these: ...". Never the room. Its instructions
follow the tidy judge's on absorbing, `stock` and `lacking` (C12, and S3: a `lacking` entry goes
once the thing is kept anywhere here), and add that these things have lain untouched for a long
time, so it may be readier to fold plain supplies away. The mock (`item-steward/mock-steward`)
absorbs each absorbable candidate (whole subtrees of candidates only) into the nearest container
above it that stays, and a loose one into the first container here with stock, or the first
container here; with no container here it leaves things alone. A sleeper's aspects may only be
removed: the steward is told to remove those that wouldn't last the night (hair let down,
evening dress taken off) and leave the rest (a grease-stained apron stays stained), which is its
judgement; a change that sets one is refused ("a sleeper's aspects can only be removed, with the
value \"\"; ...") and corrected up to three times, as usual. Container checks use all world
contents as for work. Unknown fields are dropped; they cannot create anything.

With inner state the tool also has `inner: [{person, key, value}]`, and the instructions add
lines in this sense: sleepers have an inner state, which only they know, and each entry says
when it was set; the night passes for them between then and the morning, so update their
inner state to take that time into account, since some things change over a night and some
don't, which is the steward's judgement; an empty entry is a normal state and leaving someone
as they are is a normal answer; a sleeper's outlook is what they believe about the world, and
the steward judges how things sit with them as someone who holds those beliefs, not as a neutral
or kindly observer would; then the keys and the
open-key cap (`inner/key-instructions`). Nothing in them says that anything fades or that rest
eases it: whether it does is the steward's call. The list is checked with
`inner/checked-changes` with the place's sleepers as the judged people ("you may change the
inner state only of these people: mrs-pell; not dawson"), and a bad answer is sent back once.
Outward aspects stay remove-only.

For sleepers and hindered people, `physical: [{person, faculty, level, cause?}]` may clear an
existing faculty (`normal`) or ease `disabled` to `impeded` where that faculty permits it.
`impediments: [{person, key, value}]` may clear or rephrase an existing impediment, never add
a new key. The judge decides whether the new phrase is milder; code does not rank prose.
Instructions say a twisted ankle may ease and someone unconscious come to, but ropes and
gags do not untie themselves. New problems, worsening levels and out-of-scope people are
refused through the usual checked-answer retry.

Calls are logged as agent `"steward"`, use `:judge-model` and count toward cost. The shared
one-correction lifecycle applies; a final failure leaves things alone and records
`:items/steward-failed` (`:system`). Every checked result is `:items/stewarded`, operator-only,
with `{:place :summary :changes}`, plus named `:gone` and `:absorbed` when nonempty. Its
reducer records removals and fates, and touches changed candidates; a sleeper's removal is a
change `{:person id :aspect k :from v :to nil}`. It never holds inner state: the sleepers'
inner changes follow it as operator-only `:person/inner-changed` events with `:source {:steward
"1904-10-16"}` (see [Inner state](people-state.md#inner-state-manorcoreinner)). Its short narration is "Steward at Kitchen:
Idle things were put away.", with its changes after the summary as for work ("(Lady Ashby: no
longer dressed high, with combs)": a person's removed aspect reads by its old value), then
each thing gone with its fate ("Dripping tin: worn out and discarded.").
Physical recovery follows as operator-only `:person/physical-changed` or
`:person/impediments-changed` events (`item-steward/eased-events`), without interrupting or
waking sleepers. Characters see no steward event: they discover the changes in their views.
A call with role `:steward` goes to the scenario's `:mock-steward` if it has one, else to the
default mock (`item-steward/mock-steward`, context
`:world :place :candidates :sleepers :hindered :step`), which absorbs everything it safely can
into the first container with stock in scope, giving its stock unchanged, otherwise leaves it, and removes nothing from sleepers and
changes no inner or physical state. A scenario's `:mock-steward` may return `:inner`,
`:physical` or `:impediments` in its args (the dressing fixture updates inner state; the
burglary fixture eases an ankle but leaves the ropes).

Provisions can also be consumable items, a parcel each, whose `:amount` the judge rewrites as
they are used (Claudeworth's purchases), until a judge folds them into a container's stock.
