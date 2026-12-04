# Moving part of a thing: an `amount` on the moving actions and a narrow portion judge

**Status:** built and mock-tested (2026-11-18; section 18, as built), to the user's decisions
of 2026-11-18 (section 3) and an independent review (section 17); no questions open (option (a)
for a renamed remainder, decision 18; option (b) deferred, section 16). A real check (section
13's last paragraph) and the interpreter case (test 13) wait for the user's go-ahead. Branch
`quantity-split-design`. It carries out decision 1 of 2026-11-17
(`docs/archived/quotes-and-portions-design.md`, section 4). It is kept consistent with
`docs/archived/find-redesign-design.md`, built and merged into this branch first.

Read `AGENTS.md` first, then `src/manor/mechanics/items/actions.clj` (the moving actions),
`src/manor/engine/resolve.clj` (`run-query!`), `src/manor/mechanics/items/find.clj`
(`find-events`, an `:adjudicate` query with `:on-result`), `src/manor/mechanics/shop.clj`
(`mock-appraisal`) and `docs/containers-as-stores-design.md`.

## 1. The problem

A counted lot can only move whole. In the goals-experiments run
`runs/claudeworth-medium-20261117-222815` (round 9, 12:00), Lord Claudeworth bought three geese
from Ambrose Stone's basket as one item, `fat-goose-plucked-and-trussed`, with the aspect
`amount "3 × 1 goose"`. The plan was one goose for Mrs Garland and two for the kitchen. The
baron tried `give` with "fat goose, plucked and trussed" (rejected: not an id), then gave the
lot to Mrs Thorne. She thought "Probably `give` would give the whole item" and gave it to Alf
anyway, telling him one goose was for Mrs Garland. All three geese ended up with Alf. The same
will happen with "2 lb of butter, half to the still-room", "a dozen eggs from the larder" or
"six candles to each bedroom".

## 2. The user's decision of 2026-11-17 (binding)

The moving actions get an **optional freeform amount text**, whatever the agent says ("one",
"two of them", "half", "a pound"). With one, a **very narrow judge** with next to no context
decides whether that part can be had, and how the part and what's left read. The engine then
splits the item (a new item for the part, the original keeping the remainder) and the action
moves the part. Amounts stay freeform text. There are no numeric fields, and code checks only
structure.

## 3. The user's decisions (2026-11-18)

Numbered as the questions they answer.

1. **The argument is `amount`.**
2. **An amount works with a container.** Naming a container with an amount takes the part either
   from one of its contents (split if needed) or, when no tracked thing is meant, from its
   untracked `stock` (a new thing made, as `find`'s `found.from` and the scene judge's `made`
   with `from` do). It works the same way from the agent's side. The existing judgements that
   draw from stock (the finder, the scene judge) are left as they are. Sections 4 and 5.2.
3. **The judge may rename the part and the remainder whenever it sees fit.** The rule stays
   general (section 7.2).
4. **The judge adds an `amount` aspect to a thing that has none.** `amount` isn't counted toward
   the four-aspect limit, so a thing may have four aspects plus an amount (section 9).
5. **`dispatch` takes an `amount` too.** Every moving action goes through one shared path
   (section 8.1).
6. **Only the move is narrated.** The split is recorded for replay and shown to the GM only.
7. **Parts put back together stay separate items.**
8. **No dividing without moving for now** (section 15). The user added: splitting a lot in place
   by the scene judge is a planned follow-up. The split event and the helper that builds a part
   are kept independent of the moving actions and of the portion judge, so a later scene-judge
   verdict can emit the same `:item/split`.
9. **A refused draw sets no `lacking`.** The portion judge stays narrow; a `find` that follows
   records the absence. Revisit only if its absence causes problems.
10. **`put-down` and `dispatch` from a carried container are refused** with "take it out first",
    as a whole thing inside a basket is today (section 5.2): the existing mechanisms stay. The
    moving actions' handling of containers may be streamlined later.

After the independent review (2026-11-18; section 17 lists every finding):

11. **A line counts a move that may become a query as one query.** `dispatch` is on
    conversation lines and shares the gap; `invite` isn't on lines. A move with an amount counts
    as one query on a line, not `dispatch`'s `:per-turn 4` (section 6).
12. **The re-check stays, comparing everything the judge was shown** (section 6). Under the
    default round-robin schedule nothing else changes during the judge call; it matters only for
    the `:simultaneous` schedule.
13. **What the judge saw reaches `:on-result` through the checked verdict:** the request's check
    function closes over the world it was built from and attaches the snapshot (section 6).
14. **`put-down`'s `:on-result` and 4-argument `:reply` branch on the case**, letting go or an
    amount (section 6).
15. **With an amount and a container as `item`, a separate source check replaces the pick-up
    checks** in `take` and `put-in` (section 5.3).
16. **The aspect limit in `judges/works.md` (line 19) is left alone for now.** The user doesn't
    want the aspect-limit area touched beyond decision 4. Deferred, not fixed (section 9).
17. **Renaming happens only in a split**, because one thing becomes two; nothing else renames.
    This overrides decision 1 of `docs/archived/descriptions-design.md` ("Names and ids never change")
    for splits only, and those docs are updated in step (section 7.2). The plan is that the
    remainder keeps the original id (option (a), section 16), accepting that earlier lines about
    it then read with its new name.
18. **Option (a) is chosen (2026-11-18), because it is less code.** The remainder keeps the
    original id. If one item keeping the original id after a split, with earlier lines read under
    its new name, ever confuses agents or readers, implement option (b) (section 16). Under the
    default round-robin schedule nothing changes during the portion judge's call; the re-check
    for `:simultaneous` (decision 12) should stay simple, since that schedule has never been
    used in a real run.

## 4. How containers and `stock` work now

From `docs/containers-as-stores-design.md` and the code, because nothing about stock is counted:

- **What a container holds** (`:container :open` or `:closed`) is its **contents** (tracked
  items whose `:in` is its id, which are exact) plus its **`stock`** aspect: one phrase for what
  it generally holds untracked ("a decent supply of eggs", "dry goods: flour, rice and sugar").
  Its **`lacking`** aspect notes what people would look for there and not find. `stock` and
  `lacking` are ordinary aspects, two of the container's four, and only containers may have them.
- **Nothing is tracked inside `stock`.** Eggs in "a decent supply of eggs" have no count. Taking
  eggs from that stock is always done by a judge making a new item with `:drawn-from` the
  container:
  - **the finder** (`find`, `found.from`): `find-events` makes the item. Today it goes into the
    searcher's hands; after the find redesign it is made `in` that container. On a miss, the
    finder may set `lacking`. **The finder isn't asked to rewrite `stock`.** This is its
    instructions, not a check: a `taken` naming a container's `stock` would pass
    `taken-problem` today, which is the find design's concern and unchanged here.
  - **the scene judge** (`spend-time`/`work-on`, `made` with `from`): its instructions say to
    change the container's `stock` "if taking the thing out makes the phrase untrue".
- **What changes the phrase**, then, is only a judge's rewrite:
  - the scene judge, when it draws or absorbs;
  - the **tidy judge**, at the start of the next round, for containers marked dirty. A container
    is marked when an action without a judge (`take`, `give`, `put-down`, `put-in`) moves a
    thing in or out of it. It keeps `stock` and `lacking` true from what it sees and may fold
    plain things back into stock;
  - the **steward** at night, which folds old drawn and consumable things back into stock and
    keeps every container's `stock` and `lacking` true.

  A draw by the finder, or a scene-judge draw that leaves the phrase alone, changes nothing.
  "A decent supply of eggs" stays the same after ten finds, until one of these judges looks.
- **Drawn things go back.** A drawn thing (`:drawn-from`) is `absorbable?`, so the tidy judge or
  the steward may fold it back into a stock later.

The portion judge (section 7) is one more reader of `stock`, with the scene judge's duty: rewrite
the phrase when the draw makes it untrue. It changes nothing in how the finder or the scene judge
draw.

## 5. The argument and its sources

### 5.1 Which actions

| Action | Where | Schema change |
|---|---|---|
| `give` | items/actions.clj | `[:amount {:optional true} [:string {:min 1 :max 40}]]` |
| `take` | items/actions.clj | same |
| `put-in` | items/actions.clj | same |
| `put-down` | items/actions.clj | same |
| `dispatch` | post.clj | same; expected to be rarely used |

The limit is `shop/max-amount` (40), moved to `items/max-amount` so that both use one value.
`take-hold` and `act-on` take no amount. They move people and fixed things, which are never
divided.

### 5.2 What `item` may name with an amount

- **A thing that isn't a container**: the judge splits it, moves it whole or refuses.
- **A container: the source.** The container itself never moves or divides. The part comes from
  one of its direct contents (split or whole) or is drawn from its `stock`. This is allowed for
  the actions that can already move a thing out of a container: `take` (from a container here
  or carried, at any depth, open or closed), `give` (from a container the giver carries) and
  `put-in`. `put-down` and `dispatch` move only what the actor holds directly, so a container
  with an amount is refused there, as a thing inside a basket is today: "take it out of the …
  first (`take` with `amount`)". This is no new rule: an amount follows the action's own rule
  about where the thing may be. A fixed container (the larder shelves) is a valid source,
  because it doesn't move.

### 5.3 Structural refusals in `:valid?`

These come before any model call, and each reason says what to do instead:

- a person (`put-down` letting go): "a person can't be divided; leave out amount";
- a fixed thing that isn't a container: "the … is moved whole; leave out amount";
- a written character (`:contact-id`): "the … can't be divided". This is the one item identity
  that must never be duplicated. Waiting goods (`:waiting`) *may* be divided (section 8.4);
- a container with no contents and no `stock`: "the … holds nothing";
- a container source the actor couldn't take a thing out of (held by someone else who can keep
  hold of it, not here), for the reasons the action gives a whole thing now;
- `put-in` into the container that is the source, or that the whole is already in: refused as
  now ("already in the …").

Everything else goes to the judge, including a thing with no `amount` aspect ("Bag of flour").

**A container as the source needs its own check.** Without an amount, `take {item: basket}`
means "pick up the basket itself", so `take-reason` rightly refuses a fixed container ("the
larder shelves are fixed in place") and one already carried ("you are already carrying the
basket"), and `put-in-reason` reaches the same refusals through `take-reason`. With an amount
the container isn't picked up at all; it is only where the part comes from. So when `amount` is
given and `item` is a container, `take`'s and `put-in`'s `:valid?` use a separate source check
instead of those pick-up checks: the actor can grasp and isn't travelling, and the container is
reachable (here or carried, at any depth, open or closed, and not inside what someone else
keeps hold of, as `take-reason` already says "not here" for). `give` from a carried container
needs the same: the container is carried, directly or inside something carried, instead of
`carrying-reason` on the item itself. `put-in`'s destination checks stay as they are. This is not
a bug in the existing checks; they answer a different question.

**Privacy.** A refusal's reason may tell what a closed container holds ("there are only two
geese in the cupboard"). That is acceptable: `take` already reaches into closed containers, and
the actor named the container and is able to take from it.

## 6. The kind: a query when there's an amount

The moving actions are `:kind :free` with an `:effect` (`put-down` is final through `:kind-for`
when it lets go of a person or sets down a fixed thing). A call with an `amount` needs a model
call. The existing way for a free action to make one in the turn is `invite`'s:
**`:kind-for` returns `:query`** for that call, and the action carries the query's keys. No new
engine machinery is needed:

```clojure
:kind-for (fn [world args] (if (:amount args) :query :free))   ; put-down: :final first, as now
:adjudicate :items/portion
:on-result (portion/moved-events action)   ; the action's own :valid? and :effect, section 8.1
:reply ...                                 ; 3-arity as now; 4-arity the divided reply
```

`moved-events` takes the action (it needs both its `:valid?`, for the re-check, and its
`:effect`), so each action's map is built in two steps: the plain action first, then the query
keys added with `(portion/moved-events plain-action)`.

**`put-down` already has both slots.** Its judged letting go of a person or setting down of a
fixed thing uses `:on-result act-on-events` and the 4-argument `:reply act-on-reply`, called by
`resolve-judged!` for the `:final` kind. Those calls never carry an amount (an amount on a
person is refused, section 5.3; a fixed thing that isn't a container is refused too). So each
slot branches: `:on-result` is `act-on-events` when the call is letting go
(`letting-go?`) and `moved-events` when it has an amount; the 4-argument `:reply` is
`act-on-reply` for letting go and the divided reply for an amount. The 3-argument `:reply`
("ok") is unchanged.

`run-query!` already checks `:valid?`, calls the adjudicator outside the lock, applies
`:on-result` inside it, then `:reply`. On a failed call it emits `:adjudication/failed` and
replies with the spec's `:failure-reply` ("You couldn't divide it; nothing was moved."). What
follows from this:

- **It counts towards the turn's queries** (`:max-queries`, 5), because it is a model call.
  `dispatch` (`:per-turn 4`) is no different. As for every query, a refusal by `:valid?` in
  this branch still uses up one of the turn's queries and is replied as "error: …", not
  "rejected: …" (`engine/turn.clj`, the `:query` branch). A refusal is still read as one, and
  the reasons say what to do instead, so nothing more is needed; tests say which prefix to expect.
- **The agents are told.** `rules/sections/turns.md` and `plain/rules/sections/turns.md` list
  what counts towards the queries (`recommend`, `find`, `find-person`); both add a move with an
  amount ("moving part of a thing with `amount`"; in the plain text "moving part of a thing").
- **The kind's hint.** A new `docs/hints/amount.md` for the five actions: "Free: does not end your
  turn. With amount, a query that counts towards your queries this turn." `docs/hints/put-down.md`
  gains the same sentence.
- **`:on-result` checks again.** `run-query!` calls the judge outside the lock, so the world
  may have changed by the time `:on-result` runs inside it. Under the default round-robin
  schedule nothing else changes during the call: one seat acts at a time, and the call is that
  seat's. It matters only under the `:simultaneous` schedule (`engine/round.clj`, `run-group!`),
  where seats act on one snapshot in parallel futures and another seat's free action may move
  the same thing meanwhile. `moved-events` runs the action's `:valid?` again on the current
  world, and checks that **everything the judge was shown** is unchanged: for a thing, its
  `name`, `desc` and `aspects`; for a container, its `name`, `stock` and `lacking`, and each
  listed content's id, `name` and `aspects` (and no content added or gone). So a lot taken from
  meanwhile ("3 × 1 goose" become "2 × 1 goose" under the same id) is caught, and the judge's
  stale remainder is never written over the real count. If anything differs it emits nothing.
  This is a structural check: equality of fields.
- **How the snapshot reaches `:on-result`.** `judges/adjudicate` returns only `{:verdict …}`,
  and `:ctx` goes to the model call and the mock, not to `:on-result`. So the portion request's
  `:check` function closes over the world the request was built from (as `find`'s
  `finder-check` closes over its world) and attaches what the judge was shown to the checked
  verdict, under `:shown` (the same map the request rendered as JSON, with the ids).
  `:on-result` and `:reply` receive the verdict as `result`, so both can compare `(:shown
  result)` with the current world. No engine change is needed.
- **Conversation lines.** `talk/give-on-a-line` offers `give` on a line, and
  `ruleset/speaking-actions` offers `dispatch` there (`post/can-dispatch?`), but `line-queries`
  counts only actions whose plain `a/kind` is `:query`. A line's `give` or `dispatch` with an
  amount would hit "query limit reached (0)". The general fix: count an action that *may* be a
  query (an `:adjudicate` or `:query-fn` beside `:kind-for`) as **one** query, not its
  `:per-turn` (for `dispatch`, 4): a line moves part of a thing once at most, and each counted
  query adds a model step to the line (`speaking-turn-steps`). (`invite` isn't offered on lines,
  so it isn't affected.)

## 7. The portion judge

The new namespace `manor.mechanics.items.portion` holds the request, tool, check, mock, events
and reply. It is registered in `engine/make-run` beside the finder, so every world with items
has it:

```clojure
(def adjudicators
  {:items/portion {:request (fn [world actor args _] (request world actor args))
                   :mock mock-portion
                   :failure-reply "You couldn't divide it; nothing was moved."}})
```

### 7.1 What it sees

Only the source and the request, as JSON. There is no actor, place, history or setting, so the
call is cheap and nothing private leaks. For a thing:

```json
{"thing": {"name": "Fat goose, plucked and trussed",
           "desc": "A fat goose, plucked, drawn and trussed for the oven.",
           "aspects": {"amount": "3 × 1 goose", "state": "fresh"}},
 "requested": "one"}
```

For a container: its name, `stock` and `lacking`, and its direct contents by id, name and
aspects (no descriptions; the container's other aspects are left out):

```json
{"container": {"name": "Larder shelves",
               "stock": "a decent supply of eggs, butter and cheese",
               "contents": [{"id": "fat-goose-plucked-and-trussed", "name": "Fat goose, plucked and trussed",
                             "aspects": {"amount": "2 × 1 goose"}}]},
 "requested": "a dozen eggs"}
```

### 7.2 Instructions: `resources/prompts/judges/portion.md`

These state the general principle, not a list of kinds of thing:

- Someone moving the thing wants only the requested part. Decide whether that part can be
  **taken apart from the rest by hand, in a moment, without changing any piece**. Separate pieces
  counted together (geese, eggs, candles) can be. So can loose stuff scooped, poured or counted
  out (flour, coal, apples in a sack). A single whole thing can't be (a goose, a clock, a book),
  and neither can anything needing work (cutting, carving, unpicking, decanting with tools).
  Refuse those, with a reason saying it takes `spend-time`.
- If the requested part is all of it ("all three", "the lot", "one" of a single thing), answer
  `whole`.
- If it asks for more than there is, or for something the thing isn't made of ("a pound" of a
  trussed goose), refuse and say why.
- When splitting, give both sides an `amount`, worded as the thing's own `amount` is if it has
  one ("1 goose" and "2 × 1 goose"), and no more exact than its words allow. A thing without an
  `amount` gets one on both sides ("about half the bag").
- Give a side a new `name` or `desc` whenever its old one would no longer read true or clear for
  it. Names say what a thing is, never its state (docs/archived/descriptions-design.md).
- **From a container:** if the request means one of the listed contents, name it in `thing`
  and answer `split` or `whole` for it as above. Otherwise, if the `stock` phrase covers it,
  answer `drawn` with the new thing as it is (name, desc, aspects with its `amount`,
  `consumable`). If the stock phrase is no longer true once it has gone ("a decent supply of
  eggs" after the last dozen), give the new `stock`, or "" when nothing is left. Draw only what
  the `stock` says. Anything else is refused with a reason pointing to `find`. `lacking` is the
  tidy judge's next round.
- A refusal's reason is read by the person who asked: one plain sentence in the world's terms,
  saying what they could do instead.

**Renaming happens only here** (decision 17). `docs/archived/descriptions-design.md` decision 1 says
"Names and ids never change", and so do `docs/scenario-authoring.md` (~1207 and ~1237) and the
comment above `items/redescribe` (items.clj ~606). A split is the one exception, because one
thing becomes two and "Fat goose" may no longer say what either half is; no other judge or
action renames. Step 4 of section 14 updates those three places in the same commit: the decision
gets "except in a split (docs/archived/quantity-split-design.md)", and the other two say the same.

**The side effect on earlier lines.** Narration looks names up when a line is read
(`items/names` builds id → name from the current world), not when it was written. The
remainder keeps the original id (section 8.2: order books and `:waiting` refer to it), so if it
is renamed, every earlier line about that id reads with the new name (the line of the purchase
then names "Two fat geese" where "Fat goose, plucked and trussed" was bought). This is
cosmetic. The plan accepts it (option (a)); section 16 asks the user to confirm.

### 7.3 The tool: `portion` (`resources/prompts/judges/tools/portion.md`)

```clojure
(def side
  [:map [:amount item-judge/aspect-value]
        [:name {:optional true} [:string {:min 1 :max items/max-name}]]
        [:desc {:optional true} [:string {:min 1 :max items/max-desc}]]])

(def answer-schema
  [:map
   [:outcome [:enum "split" "whole" "drawn" "refused"]]
   [:thing {:optional true} :string]                     ; a content's id, from a container
   [:part {:optional true} side]
   [:remainder {:optional true} side]
   [:drawn {:optional true} [:map [:name …] [:desc …] [:aspects …] [:consumable :boolean]]]   ; as the finder's found
   [:stock {:optional true} item-judge/aspect-value]
   [:reason {:optional true} [:string {:min 1 :max 200}]]])
```

The check (`adjudication/answer "portion" …`) looks only at structure:

- `split` needs `part` and `remainder`, each with a non-blank `amount`. From a container it
  needs `thing`, one of the listed contents that isn't a container, fixed or a written character;
- `whole` from a container needs `thing`, a listed content the action could move whole;
- `drawn` needs a container with `stock` and a `drawn` entry, checked as `made` is
  (`item-judge/made-problem`: well-formed aspect keys and values, no `stock` or `lacking`) and
  with an `amount` aspect;
- `stock` only with `drawn`;
- `refused` needs a `reason`. Anything else given with an outcome is ignored.

The check closes over the request's world and returns the checked verdict with `:shown`
attached (section 6). The answers are checked against that world, which is the one the judge
was shown.

Retries and the four-attempt limit come from `judges/ask-structured!` through
`judges/adjudicate`. The call is on `:judge-model`, recorded as `adjudicator/items/portion`.

### 7.4 Cost

One call happens only when an agent gives an `amount`. The request is about 400–700 tokens,
mostly instructions that cache well, and the answer is a few dozen tokens. On
`deepseek-v4.1-flash` with reasoning that is roughly $0.0002–0.0005 a call.

## 8. The effects

### 8.1 One shared path for every moving action

`portion/moved-events` takes the action and wraps its own `:valid?` and `:effect`. It first
re-checks (section 6). It then makes the part (the split or the draw), applies those events to
a scratch world, runs the action's `:valid?` on the part there (with `amount` left out, so the
ordinary pick-up and carrying checks apply to the part itself), then calls the action's
`:effect` on that world with `:item` set to the part's id. It also adds `:amount` (the part's)
to the move's data. `give`, `take`, `put-in`, `put-down` and
`dispatch` (`post/dispatched` reads the part from that world) all go through it, and none has
code of its own for amounts. `whole` calls the `:effect` with `:item` the whole thing (from a
container, the content named), and `refused` emits nothing; its reply is the reason followed by
"Nothing was moved."

### 8.2 Splitting: `:item/split`, visible to the GM only

`{:item id :part {…the whole new item…} :remainder {:aspects … :name? :desc?}}`. The part is
built by `items/split-part` (world, item, part side) with `items/new-item` (fresh id, checked
against `Item`), from a copy of the original:

- copied: `name`, `desc`, `aspects`, `owner`, `consumable?`, `drawn-from`, `order-id`, the
  `:waiting` marker and its location key (`:place`, `:custodian` or `:in`). The part starts
  where the whole is;
- replaced: `aspects :amount` with the part's amount, and `name`/`desc` where the judge gave
  them;
- never present: `fixed?`, `container`, `contact-id` (refused, section 5.3).

The remainder is the original's `aspects` with its amount, plus `name`/`desc` where given.
Its name and desc are already bounded by `side`, but `split-part` also checks the original with
the remainder merged against `Item` (`m/explain Item`), as `new-item` checks the part, and a
failure is a refused split ("you couldn't divide it"), never a bad item in the world. The
reducer lives in items.clj, so replay needs only that namespace:

```clojure
(defmethod w/apply-event :item/split [world {:keys [data]}]
  (let [{:keys [item part remainder]} data]
    (-> world
        (assoc-in [:items (:id part)] part)
        (update-in [:items item] merge remainder)
        (touch (:id part))
        (touch item))))
```

It is pure, and it sets no dirty mark: both halves are where the whole was, and the move that
follows marks the container it leaves. Neither the event nor `split-part` knows about the moving
actions or the portion judge (decision 8's follow-up).

### 8.3 Drawing from stock: `:item/drawn`, visible to the GM only

`{:item {…the new item…} :from container-id :changes [stock change]?}`. The item is made `in`
the container with `:drawn-from` it, `consumable?` as judged, and its aspects with the
`amount`. The stock change has the shape of the finder's `taken-change`
(`{:item id :aspect :stock :from … :to …}`, `:to nil` for ""). The reducer adds the item,
applies the changes and touches the item, as `:item/found`'s reducer does. The
draw sets no dirty mark, since the judge already set the stock (containers design, section 5).
The move out of the container then marks it dirty, so next round the tidy judge sees it and
may correct `stock` and `lacking`.

**Shared with the find redesign.** After that redesign, `find` makes a thing drawn from stock
`in` that container (its `found.from` default), which is exactly where a draw here starts.
Whichever is built first should put that construction in one helper, `items/drawn-item`, with
the stock change in `taken-change`'s shape. Its contract is the same in both designs: it takes
the judged fields, the container it is drawn from, and **the placement explicitly** (one of
`:in`, `:place` or `:custodian`), and gives a new item there with `:drawn-from` the container.
The finder's `in` may differ from its `from`, so the helper never assumes it; a draw here always
passes `{:in container}`. (`docs/archived/find-redesign-design.md` is being revised to name the helper
with the same contract.) The finder's `find-events`, this draw and (if later wanted) the scene
judge's `made` with `from` would all use it. The two designs stay consistent: `find` says where
a thing is and never moves it; `take {item: container, amount}` draws and moves in one step,
but only what the `stock` phrase says. Anything else is left to `find`, which keeps its roll.

### 8.4 What the rest of the engine sees

- **`:waiting`.** The part copies the marker, and the move's `settle-waiting` drops it if the
  part leaves the shop or keeper, exactly as for a whole thing. The remainder keeps it. So Mrs
  Thorne can take one of three geese waiting for her, and two still wait.
- **Identity.** A part or a drawn thing is an ordinary thing: it may be absorbed, folded into
  stock or mixed up with its other half (AGENTS.md: item identity only where a mechanic needs
  it). Two items with the same name are fine, since ids differ and `amount` tells them apart.
- **The finder's history.** `find.clj`'s `history-types` and `event-items` don't list
  `:item/split` or `:item/drawn`, so the finder's history of a place won't show them. That is
  fine: both are GM-only bookkeeping, and the move that follows (`:item/taken`, `:item/given`,
  …) is in the history, under the part's id.
- **Tidy judge, steward, scene judge, finder.** These are unchanged. Both halves are `:touched`
  this round. `absorbable?` holds for a part exactly when it held for the whole, and always for
  a drawn thing.
- **Merging back.** There is none (decision 7). Two parts put in the same safe stay two items,
  unless a judge later folds them into stock.
- **World-file export** writes parts like any item.

## 9. The aspect limit: `amount` isn't counted

**Rule:** a thing has at most `items/max-aspects` (4) aspects, **not counting `amount`**. This
is defined once, `items/counted-aspects` (the aspects without `:amount`), and holds for items,
places and people alike, because a single rule is simpler than one for items only and an amount
on a place does no harm. Every place that counts aspects uses it:

| Place | Change |
|---|---|
| `items/Aspects` (items.clj ~131), used by `Item`, so by `new-item`, `items/problems` (world files, `engine` adding items), `aspects-problem` (places and people in world files, belongings, works, people) | `:max` on the `map-of` becomes a `:fn` over `counted-aspects`, with the same readable message |
| `item-judge/change-problem`'s `crowded` (judge.clj ~356) and its message | count `counted-aspects` of `after`; the message says "not counting amount" |
| `place_review/plan-problem` (~162) | the same count |
| `works/kept-aspects` (works.clj ~1095) | `amount` is kept with `stock` and `lacking` and doesn't use up a slot |
| `works.judge/item-aspects-problem` (~194–204) | count without `amount` |
| `find/room-for-lacking?` (find.clj ~316) | the same count |
| `resources/prompts/judges/scene.md` (~63), `steward.md` (~12), `place-review.md` (~6) | "at most {{max-aspects}} aspects, not counting `amount`" |

**Deferred (decision 16):** `resources/prompts/judges/works.md` (line 19) tells the works
planner that an altered container keeps its `stock` and `lacking` and gets "only as many other
aspects as leave room for them (four in all)", without excepting `amount`. It is left alone for
now, as the user doesn't want the aspect-limit area touched beyond decision 4. The planner is
then stricter than the rule, which refuses nothing valid. Likewise, which `amount` wins when an
alter's planned aspects carry one of their own beside the kept one in `works/kept-aspects` is
left for that later change.

**Deliberately unchanged:** the decoding caps `[:map-of {:max items/max-aspects} …]` on a new
thing's aspects in the finder's `found` (find.clj ~31), the scene judge's `made` (judge.clj ~80)
and the belongings writer (belongings.clj ~16), and the writers' prompts that say "at most four".
A new thing with four aspects, an amount among them, is valid. Only a split (or a later change)
reaches five, so these need no change. The views show all aspects and don't count them.
`people.clj`'s polish has its own limit and is untouched.

## 10. Narration, replies and views

- **Narration (decision 6):** only the move's line. `:item/split` and `:item/drawn` are visible
  to the GM only and narrated for the GM's log ("The fat goose, plucked and trussed is divided:
  1 goose apart, 2 × 1 goose left."; "A dozen eggs are drawn from the larder shelves' stock.").
  The moves carry `:amount` in their data and read as `:item/added` does: "Lord Claudeworth
  gives the fat goose, plucked and trussed (1 goose) to Mrs Garland." "Mrs Thorne takes the
  eggs (a dozen) from the larder shelves." Without it, they read as now.
- **Telling "changed" from "refused" in the reply.** Both reach the 4-argument `:reply` with no
  events. The reply runs inside the same lock as `:on-result`, on the same world, so it repeats
  the re-check (section 6) with `(:shown result)`: if what was shown differs, it says "the …
  changed while you were dividing it; nothing was moved"; otherwise, for a `refused` outcome,
  the judge's reason followed by "Nothing was moved." The re-check is one function, used by
  both.
- **Replies** (template `docs/items/divided.md`, with a verb and a phrase per action): "You give
  1 goose (fat-goose-plucked-and-trussed-2) to Mrs Garland; you keep 2 × 1 goose
  (fat-goose-plucked-and-trussed)." "You take a dozen eggs (eggs) from the Larder shelves." The
  new id comes first, so later calls use it.
- **Views** are unchanged. `carrying` shows a carried thing's aspects, `amount` among them.
  Things lying in a room show their `amount` with `look`. A container's `stock` and `lacking` are
  in every view. The judge decides from the thing itself, so an agent who hasn't looked can still
  say "one of the geese".

## 11. Text for the three audiences

All of these change in the same commit, with their rows in `docs/prompts.md`.

- **`:tools`**
  - `rules/sections/turns.md`: the list of what counts towards the queries adds "moving part
    of a thing with `amount`" (section 6); `plain/rules/sections/turns.md` adds "moving part of
    a thing".
  - A new fragment, `docs/items/amount.md`, is rendered into `give.md`, `take.md`, `put-in.md`,
    `put-down.md` and `docs/post/dispatch.md` as `{{amount}}`: "To move only part of it (one of
    several pieces counted together, or some of something loose), say how much in `amount`, in
    your own words ("one", "half", "a pound"). It is divided if it can be, and the reply gives
    the new part's id. Leave `amount` out to move the whole thing." `take`, `give` and `put-in`
    add: "With a container as `item`, `amount` says what and how much to take out of it ("a
    dozen eggs"), from what it holds or its stock."
  - `rules/sections/things.md`: after "Things change hands only with `give`, `take`, `put-in`,
    `put-down` or a judged `act-on`", add "; with `amount`, they move only part of a thing, or
    some of what a container holds, if it can be had by hand".
  - The hints (section 6).
- **`:plain`**: `plain/rules/sections/things.md` gets the plain counterpart: "You can hand over,
  take, put down, put away or send part of a thing listed as one (one of three geese, half a bag
  of flour), or take some of what a cupboard or shelf holds (a dozen eggs from the larder): say
  how much. It is divided if it can be, without any work; cutting or carving a thing is an
  activity."
- **`:interpreter`**: `interpreter/guide.md`, kind 4 (handling), gets one bullet: "When they move
  only part of something listed as one thing ('one of the geese', 'half the flour'), or take
  some of what a container holds ('a dozen eggs from the larder shelves'), pass their own words
  for how much (and, from a container, what) as `amount`, with the thing or the container as
  `item`; leave it out when they move the whole thing. Don't work out numbers or units for
  them." The interpreter also reads the `:tools` docs above.
- **The judge's** `judges/portion.md` and `judges/tools/portion.md` (section 7) have no
  audience variants, because only the judge reads them.

## 12. The mock

`portion/mock-portion` is deterministic and free. It reads `:ctx`. Mocks may parse text, as
`shop/mock-appraisal` does.

- A thing: the requested count is a leading integer or a number word up to twelve ("a" or
  "an" counts as one), and the thing's `amount` reads "N × unit" (or, for one, just "unit").
  Both sides are worded with `purchases/amount`, so one reads "1 goose", not "1 × 1 goose". If
  count < N: `split` (`(amount count unit)`, `(amount (- N count) unit)`). If count = N, or the
  request is "all" or "the lot": `whole`. If count > N: `refused`, "there are only N". Anything
  else: `refused`, "the mock can't divide that".
- A container: a content is meant when its name contains the request's words after the count
  (as `find`'s `mock-match?` does, case-insensitively), and is handled as a thing. Otherwise,
  with a `stock`: `drawn`, named from the words after the count, consumable, `amount` the
  request's own words, stock unchanged. Otherwise `refused`.

The mock appraisal (`shop/mock-appraisal`) gives every line the unit "one", so three bought
geese read "3 × one" and one of them "one". The tests use wordings the mock parses: a request
"two" or "one" of a thing, and from a container, the content's own name after the count ("two
fat goose", matching "Fat goose, plucked and trussed") or, for stock, a count and a noun ("12
eggs").

`ruleset/mock.clj`'s scripted policy needs no change.

## 13. Tests (`test/manor/portion_test.clj`, plus additions to existing ones)

1. **The geese.** Buy three geese (mock appraisal: `amount "3 × one"`), then `give {item, to,
   amount "one"}`: two items, the given one `amount "one"` held by the recipient, "2 × one" with
   the giver; one
   `:item/split` (GM only) and one `:item/given` with `:amount`; the reply names the new id.
2. **From a container.** `take {item: larder-shelves, amount "two fat goose"}` with a goose lot
   among its contents splits that content. `take {item: larder-shelves, amount "12 eggs"}` with
   egg `stock` draws an item `:drawn-from` the shelves into the taker's hands, and a given
   `stock` is changed (a scripted judge answer). The shelves are fixed and that isn't refused;
   `take` from a basket the taker carries isn't refused as "already carrying"; without an
   amount, both refusals stand. The container is dirty after the move and not after the draw
   alone. `give` from a carried basket works; `put-down` and `dispatch` with a container are
   refused with the "take it out first" reason and no call.
3. **Replay.** Replaying `events.edn` reproduces the world, fresh ids and `:touched` included.
4. **Whole and refused.** "three" moves the whole thing (no split); "five" is refused with the
   mock's reason, no events, and the reply ends "Nothing was moved."
5. **Structural refusals.** An amount on a person, a fixed thing that isn't a container, a
   written character or an empty container is refused by `:valid?`, with no adjudicator call (a
   scripted LLM that throws if called).
6. **The check.** Answers missing `part`/`remainder`/`reason`/`thing`, a `thing` not among the
   contents, `drawn` from a container with no stock, and `drawn` with `stock` or `lacking`
   aspects are sent back, and a correct second answer is used. A failed call gives the failure
   reply and `:adjudication/failed`.
7. **Changed meanwhile.** The thing's aspects, the container's contents, or a content's
   `amount` under the same id change between the request and `:on-result` (an event emitted
   from the scripted judge's call): nothing is moved, and the reply says it changed, not the
   judge's reason. The remainder of a split that fails `Item` is refused the same way.
8. **Waiting goods.** Of three geese waiting for Thorne, she `take`s one: the part loses
   `:waiting` and the remainder keeps it.
9. **The aspect limit.** A thing with four aspects and no `amount` splits into two with five
   each. Both then pass `items/problems`, a scene-judge change to one of their other aspects
   isn't `crowded`, a fifth counted aspect still is, and a world file with four aspects plus
   `amount` loads.
10. **Kinds and lines.** `give` without `amount` is `:free`; with it, `:query` and counted
    against `:max-queries`, and a structural refusal then replies "error: …"; `put-down` letting
    go is still `:final` and still judged by `act-on-events`. On a conversation line, `give` with
    an amount is allowed, and `dispatch` on a line counts as one query in `line-queries`, not
    four.
11. **`dispatch`.** Part of a carried lot is sent off, and the remainder stays carried.
12. **Narration and templates.** The moves with `:amount` read as in section 10, and the split
    and the draw are GM-only. Every new template renders for all three audiences, and
    `docs/prompts.md` lists them.
13. **Interpreter case** (`dev/plain_cases.edn`): "I hand one of the geese to Mrs Garland" gives
    `give` with an `amount`. Run `clojure -M:plain-cases` only with the user's go-ahead.

A short real run (about 8 rounds, `:max-cost` 0.20), staged with a counted lot someone must
share out and a larder with stock, is the last check, with the user's go-ahead.

## 14. Order of work

1. `items/max-amount`, `items/counted-aspects` and its uses (section 9); `items/split-part`, the
   `:item/split` and `:item/drawn` reducers and their GM narration; `:amount` on the moves'
   narration; `items/drawn-item` (shared with the find redesign).
2. `manor.mechanics.items.portion`: request, check, mock, `moved-events`, replies, and
   registration in `make-run`.
3. The argument, `:kind-for`, `:adjudicate`, `:on-result`, `:reply` and the refusals on the five
   actions; the `line-queries` fix.
4. The templates for all three audiences (`turns.md` in both), the hints, `docs/prompts.md` and
   `docs/scenario-authoring.md` (the new events, the argument, the aspect rule). The rename
   exception (decision 17) in `docs/archived/descriptions-design.md` decision 1,
   `docs/scenario-authoring.md` (~1207, ~1237) and the comment above `items/redescribe`.
5. Tests 1–12, `clojure -M:test`, then the roadmap entry marked done.

## 15. Dividing without moving

The user asked how dividing in place would even happen. Almost every real case is a move: part
of a lot is taken, handed over, put away or set down somewhere, and that is covered. What's left:

- **Putting part back where it already is** ("set two geese aside on the same shelf"): `put-in`
  into the container the thing is already in is refused, as now. Nothing would change but the
  item count, so no one needs it.
- **Work that divides a lot** ("portion the flour into three bags"): `spend-time` and `work-on`
  are judged by the scene judge, whose verdict has `changes`, `gone`, `absorbed`, `made`
  (`from` a stock or `taken` from an aspect) and `redescribed`, but **no split** (checked in
  `items/judge.clj`, `judge-schema` and `checked-verdict`). It can change the lot's `amount`
  aspect or make new things, but it can't turn one tracked item into two that keep its
  identity. So nothing divides a lot in place today.

Recommendation: leave it out (decision 8).

**Follow-up: splitting in place** (planned, the user's addition to decision 8). The scene
judge's verdict may later get `split: [{thing, part, remainder}]` (the same `side` schema),
checked like its other entries. It would emit the same `:item/split`, built by the same
`items/split-part`. Section 8.2 keeps both independent of the moving actions and of the portion
judge's tool for this reason. The part stays where the whole is, and nothing else is needed.

## 16. Open questions for the user (none) and the deferred option

None. The last, below, was answered on 2026-11-18 (decision 18): option (a). Kept here as the
record of option (b), to implement if one item keeping the original id causes confusion.

**What a renamed remainder does to earlier lines** (decision 17, section 7.2). Narration looks a
name up from the id when a line is read, so renaming the remainder, which keeps the original
id, changes how earlier lines about it read.

- **(a) Accept it** (the plan). The remainder keeps the original id, so order books,
  `:order-id` and `:waiting` go on referring to it unchanged; only old lines read with the new
  name. Cosmetic.
- **(b) Both halves are new items and the original is retired.** Past lines keep the old name,
  but every reference to the original id (order books, `:waiting`, a plan or job naming it)
  must be carried to one of the new ids, which is more machinery and a new kind of identity
  bookkeeping.

## 17. Review fixes (2026-11-18)

An independent review found no blockers, seven things to fix before building (P1) and seven
minor ones (P2). Each was checked against the code.

| Finding | What was done |
|---|---|
| P1.1 `invite` isn't on conversation lines; `dispatch` is | Corrected (section 6, test 10): `dispatch` named; a may-be-query action counts as one query on a line, not its `:per-turn` (decision 11). |
| P1.2 The re-check misses a content's changed `amount` under the same id | The re-check compares everything the judge was shown; said that it matters only for the `:simultaneous` schedule (section 6, test 7; decision 12). |
| P1.3 What the judge saw never reaches `:on-result` | The check closes over the request's world and attaches `:shown` to the checked verdict (sections 6, 7.3; decision 13). |
| P1.4 `put-down` already uses `:on-result` and the 4-argument `:reply` | Both slots branch on letting go versus an amount (section 6; decision 14). |
| P1.5 The existing `:valid?` refuses a container as the source | A separate source check replaces the pick-up checks when there's an amount and a container; `moved-events` takes the whole action (sections 5.3, 6, 8.1, test 2; decision 15). |
| P1.6 `judges/works.md` line 19 and `kept-aspects`' amount | Deferred, not fixed, at the user's wish (section 9; decision 16). |
| P1.7 Renaming clashes with descriptions-design decision 1 | The split overrides it for splits only; the docs to update are listed in step 4; the effect on earlier lines is described and left as the open question (sections 7.2, 14, 16; decision 17). |
| P2.8 `turns.md`; "error:" not "rejected:" | Both `turns.md` files gain the move with an amount; the reply prefix is stated (sections 6, 11, test 10). |
| P2.9 `items/drawn-item` one-sided; finder may rewrite `stock` | The helper takes the placement explicitly, the same contract as the find redesign (section 8.3). The finder writing `stock` through `taken` is the find design's concern and unchanged here; section 4 describes the finder's instructions, not an enforced rule. |
| P2.10 Mock and tests disagree | The mock words amounts with `purchases/amount`; the tests use wordings it parses and the appraisal's "one" unit (sections 12, 13). |
| P2.11 The reply can't tell "changed" from "refused" | The reply repeats the re-check on the same world (section 10). |
| P2.12 The remainder isn't checked against `Item` | `split-part` checks it; a failure is a refused split (section 8.2, test 7). |
| P2.13 Split and drawn events missing from the finder's history | Left out on purpose; the move that follows is there (section 8.4). |
| P2.14 Refusals may reveal a closed container's contents | A privacy note says why that is acceptable (section 5.3). |

## 18. As built (2026-11-18)

Built as designed, in `manor.mechanics.items.portion` (registered in `engine/make-run`), with
`items/split-part`, `items/split`, `items/drawn` and their reducers and GM lines in
`manor.mechanics.items`, and tests 1–12 in `test/manor/portion_test.clj` (plus additions to
`post_test` and `conversation_test`). Where it differs from the sections above:

- **One wrapper, `portion/divisible`,** instead of `moved-events` added by hand to each action
  (sections 6 and 8.1). It takes the plain action (and, for `take`, `put-in` and `give`, the
  source check of section 5.3) and adds `amount`, `:kind-for`, `:adjudicate`, `:on-result`, both
  `:reply` arities and the hint; an action's own `:on-result` and 4-argument `:reply` (put-down's
  letting go) still serve calls without an amount. One pure function, `plan`, makes the part on a
  scratch world, re-checks and runs the action's `:valid?` and `:effect`; `:on-result` and the
  reply both call it, so the reply tells "changed" from "refused" on the same world (section 10).
  A call that is `:final` without an amount stays final with one, so an amount there is refused,
  not queried.
- **Replies** are not one `docs/items/divided.md` with a verb per action (section 10) but
  `docs/items/portion/moved.md` with `left.md` or `drawn.md` ("You moved one, now a thing of its
  own with the id …; what is left is 2 × one, still …"), `whole.md`, and for nothing moved
  `refused.md`, `changed.md` and `problem.md`; an action's own reply (dispatch's) follows.
- **The doc fragment** is `docs/items/portion/amount.md` (and `amount-container.md`), appended to
  each action's doc by `portion/amount-doc` rather than rendered into each template as
  `{{amount}}` (section 11), so the action templates are unchanged.
- **The GM lines** name the part's id ("… is divided: one (fat-goose-plucked-and-trussed-2)
  apart, 2 × one left."; "Drawn from the stock of the larder shelves: eggs (12 eggs, eggs).").
- **A whole from a container** is refused by the check when the content named is fixed, and a
  `stock` given with any outcome but `drawn` is dropped.
- **Docs:** `docs/scenario-authoring.md` ("Moving part of a thing", the events, the aspect rule),
  `docs/prompts.md`, and the rename exception in `docs/archived/descriptions-design.md` decision 1 and
  scenario-authoring's naming rules. `README-FOR-AGENTS.md` has no option or command for it.

Not done: the interpreter case of test 13 and the short real run, both needing the user's
go-ahead; the deferred `judges/works.md` wording (decision 16); splitting in place by the scene
judge (section 15's follow-up). `works/kept-aspects` keeps `amount` outside the slot count, as
section 9's table says; only which `amount` wins when an alter plans its own (the work's) stays
for the later change.

After three independent reviews of the build (2026-11-18):

- **The decoding caps went** from the scene judge's `made` and the finder's `found` (section 9's
  "deliberately unchanged" is superseded for these two): a `[:map-of {:max 4}]` refused a made or
  found thing with four aspects and an `amount`, which decision 4 allows. `made-problem` counts
  `counted-aspects` instead, with a message the judge can act on. The belongings writer's cap
  stays: it never writes an `amount` beside four others.
- **A split `items/split-part` refuses is caught by the check,** so the judge is asked again,
  instead of failing later as "you couldn't divide it".
- **A blank `amount`** is refused before any call.
- **The reply takes the part's id from the split or draw event,** not from the first move.
- **Texts:** the `:tools` rules put `amount` with the moving actions, not after `act-on`, and say
  what the plain rules say (no work; cutting or carving is `spend-time`); the interpreter's guide
  passes a container as `item` only for taking, giving or putting in; the portion judge's
  refusals name no tools.
- **Tests** check the replies and narration by the ids and amounts in them, not their wording.
- **Declined:** put-down keeps its own hint, which already says what an amount costs, so the
  generic amount hint isn't appended to it. The code's own structural refusals ("`take` with
  `amount`", "leave out amount") still name tools and arguments: they answer a call whose
  arguments were wrong, and the plain interface's presentation layer is where tool names would be
  hidden for every reply alike.

### After the first real runs (2026-11-18)

In both staged runs (`old-test-runs/portion-check-haiku-2026-11-18` and `-2-`, main checkout) Lord
Claudeworth gave part of the lot, then tried to give the part again, reading "You moved 1 goose,
now a thing of its own with the id fat-goose" as a split only. The reply now says where the part
is after the move, from the world after it (`portion/whereabouts`: "Alf has it", "you have it",
"it is in the meat safe", "it lies here", "sent off"), and where the rest is: "You moved 1 goose
(fat-goose): Alf has it. What is left, 2 × 1 goose, is still fat-goose-plucked-and-trussed: you
have it." It is said once, of this move, so it can't go stale.
