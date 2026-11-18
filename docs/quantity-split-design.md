# Moving part of a thing: an `amount` on the moving actions and a narrow portion judge

**Status:** proposal for the user's decision of 2026-11-17 (`docs/quotes-and-portions-design.md`,
section 4, decision 1). Nothing built. Branch `quantity-split-design`.

Read `AGENTS.md` first, then `src/manor/mechanics/items/actions.clj` (the moving actions),
`src/manor/engine/resolve.clj` (`run-query!`), `src/manor/mechanics/items/find.clj` (an
`:adjudicate` query with `:on-result`) and `src/manor/mechanics/shop.clj` (`request`, `check`,
`mock-appraisal`).

## 1. The problem

A counted lot can only move whole. In the goals-experiments run
`runs/claudeworth-medium-20261117-222815` (round 9, 12:00), Lord Claudeworth bought three geese
from Ambrose Stone's basket as one item, `fat-goose-plucked-and-trussed`, aspect
`amount "3 × 1 goose"`. The plan was one goose for Mrs Garland and two for the kitchen. The
baron tried `give` with "fat goose, plucked and trussed" (rejected: not an id), then gave the
lot to Mrs Thorne. She thought "Giving it would hand all three. Hmm… Probably `give` would give
the whole item" and gave it to Alf anyway, telling him one goose was for Mrs Garland. All three
geese ended up with Alf, while two people spoke of "two hanging in the pantry". The same will
happen with "2 lb of butter, half to the still-room", "a dozen eggs" or "six candles to each
bedroom".

## 2. The user's decision (binding)

The moving actions get an **optional freeform amount text**, whatever the agent says ("one",
"two of them", "half", "a pound"). With one, a **very narrow judge** with next to no context
decides whether that part can be split off, and if so how the part and the remainder read. The
engine then splits the item (a new item for the part, the original keeping the remainder) and the
action moves the part. There are no structured numeric fields and no required units or formats.
Amounts stay freeform text, and code checks only structure.

## 3. The argument

**Name: `amount`.** It is already the word for a freeform quantity: the goods lines of
`quote-goods` and `buy` take an `amount` "as the customer put it", and a bought item's
aspect is `amount`. One spelling per concept.

| Action | Where | Schema change |
|---|---|---|
| `give` | items/actions.clj | `[:amount {:optional true} [:string {:min 1 :max 40}]]` |
| `take` | items/actions.clj | same |
| `put-in` | items/actions.clj | same |
| `put-down` | items/actions.clj | same; refused for a person or a fixed thing (below) |
| `dispatch` | post.clj | same, if the user wants it (question 5): it moves a thing off the map |

The limit is `shop/max-amount` (40), moved to `items/max-amount` so that both use one value.
`take-hold` and `act-on` don't take an amount: they move people and fixed things, which are
never divided.

**Structural refusals in `:valid?`.** These come before any model call, and each reason says
what to do instead:

- a person (`put-down` letting go): "a person can't be divided; leave out amount";
- a fixed thing (`:fixed?`, carried or not): "the … is moved whole; leave out amount";
- a container (`:container`): "the … holds things; to move some of them, `take` them out of it".
  A container is never split, because its contents and `stock` would have to be divided too
  (question 2);
- a written character (`:contact-id`): "the … can't be divided". This is the one item identity
  that must never be duplicated. Waiting goods (`:waiting`) *may* be divided (section 6);
- with `put-in`, the same refusals as now (the part can't go into the container the whole is
  already in).

Everything else, including a thing with no `amount` aspect ("Bag of flour"), goes to the judge.

## 4. The kind: a query when there's an amount

`give`, `take` and `put-in` are `:kind :free` with an `:effect`. `put-down` is free, or final
through `:kind-for` when it lets go of a person or sets down a fixed thing. A call with an
`amount` needs a model call, and the existing way to have a free action make one in the turn is
`invite`'s: **`:kind-for` returns `:query`** for that call, and the action also carries the query's
keys. So no new engine machinery is needed:

```clojure
:kind-for (fn [world args] (if (:amount args) :query :free))   ; put-down: :final first, as now
:adjudicate :items/portion
:on-result portion/moved-events      ; split + the move, or nothing
:reply ...                           ; 3-arity "ok" as now; 4-arity the divided reply
```

`run-query!` already does what's needed: check `:valid?`, call the adjudicator outside the lock,
apply `:on-result` inside it, then `:reply`, and on a failed call emit `:adjudication/failed`
and reply with the spec's `:failure-reply` ("you couldn't divide it; nothing was moved"). What
follows from it:

- **It counts towards the turn's queries** (`:max-queries`, 5). That is right, because it is a model call.
- **The kind's hint.** A new `docs/hints/amount.md` for `give`, `take` and `put-in`: "Free: does not end your turn. With amount, a query
  that counts towards your queries this turn." `docs/hints/put-down.md` gains the same
  sentence.
- **`:on-result` checks again.** The world may have changed while the judge was asked (another
  seat's free action in a simultaneous group). `moved-events` runs the action's `:valid?` again on
  the current world, and checks that the item's `name`, `desc` and `aspects` are still those the
  judge saw (carried in the request's `:ctx`). If anything differs it emits nothing, and the
  reply gives the reason ("the … changed while you were dividing it; nothing was moved"). This
  check is structural: equality of fields.
- **Conversation lines.** `talk/give-on-a-line` offers `give` on a line, but `line-queries` counts
  only actions whose plain `a/kind` is `:query`, so a line's `give` with an amount would hit
  "query limit reached (0)". The fix is general: count an action that *may* be a query (an
  `:adjudicate` or `:query-fn` beside `:kind-for`) as one query. `invite` on a line has the same
  gap today, and this fix closes it too.

## 5. The portion judge

New namespace `manor.mechanics.items.portion`: the request, tool, check, mock, events and reply. It is
registered in `engine/make-run` beside the finder, `(merge (item-find/adjudicators …)
portion/adjudicators activity-check/adjudicators %)`, so every world with items has it:

```clojure
(def adjudicators
  {:items/portion {:request (fn [world actor args _] (request world actor args))
                   :mock mock-portion
                   :failure-reply "You couldn't divide it; nothing was moved."}})
```

### 5.1 What it sees

Only the thing and the request, as JSON. There is no actor, place, history, setting or other
items, so the call is cheap and nothing private leaks:

```json
{"thing": {"name": "Fat goose, plucked and trussed",
           "desc": "A fat goose, plucked, drawn and trussed for the oven.",
           "aspects": {"amount": "3 × 1 goose", "state": "fresh"}},
 "requested": "one"}
```

`aspects` are all the thing's aspects (at most four short phrases). They're needed: an `amount`
or a `state` ("half eaten") is what says whether a part can be had.

### 5.2 Instructions: `resources/prompts/judges/portion.md`

These are the general principle, not a list of kinds of thing:

- Someone moving the thing wants only the requested part of it. Decide whether that part can be
  **taken apart from the rest by hand, in a moment, without changing any piece**. Separate pieces
  counted together (geese, eggs, candles) can be. So can loose stuff that is scooped, poured or
  counted out (flour, coal, apples in a sack). A single whole thing can't be (a goose, a clock, a
  book), and neither can anything that would need work: cutting, carving, butchering, unpicking,
  decanting with tools. Those are refused, with a reason saying it takes `spend-time`.
- If the requested part is all of it ("all three", "the lot", "one" of a single thing), answer
  `whole`.
- If it asks for more than there is, or for something the thing isn't made of ("a pound" of a
  trussed goose, "two" of one clock), refuse and say why.
- When splitting, write both amounts as the thing's `amount` reads, in the same manner ("1
  goose" and "2 × 1 goose"; "about half a stone" and "about half a stone"). Be no more exact than
  the thing's own words allow.
- Change a name or a description only if it states the quantity itself ("Dozen eggs", "A sack
  holding a hundredweight of potatoes"). Then give the new one for whichever side no longer reads
  true. Otherwise leave both out: names never carry state (docs/descriptions-design.md).
- The reason, when refusing, is read by the person who asked: one plain sentence in the world's
  terms, saying what they could do instead.

### 5.3 The tool: `portion` (`resources/prompts/judges/tools/portion.md`)

```clojure
(def answer-schema
  [:map
   [:outcome [:enum "split" "whole" "refused"]]
   [:reason {:optional true} [:string {:min 1 :max 200}]]
   [:part {:optional true} side]
   [:remainder {:optional true} side]])

(def side
  [:map [:amount item-judge/aspect-value]                       ; 1–200, advise 100
        [:name {:optional true} [:string {:min 1 :max items/max-name}]]
        [:desc {:optional true} [:string {:min 1 :max items/max-desc}]]])
```

The check (`adjudication/answer "portion" …`) looks only at structure:

- `split` needs `part` and `remainder`, each with a non-blank `amount`;
- `refused` needs a `reason`;
- `whole` needs nothing, and anything else given is ignored;
- **aspect room**: the `amount` aspect replaces the thing's `amount`. If the thing has no
  `amount` and already has `items/max-aspects` aspects, the split can't be recorded. Code finds
  this before the call (from the item) and tells the judge in the request (`"amount-room":
  false`): then a split must carry the quantity in `desc` for both sides, and the check requires
  it. This is rare (question 4).

Retries and the four-attempt limit come from `judges/ask-structured!` through `judges/adjudicate`.
The call is on `:judge-model`, recorded as `adjudicator/items/portion`.

### 5.4 Cost

One call only when an agent gives an `amount`. The request is about 400–600 tokens (the
instructions are most of it, and cache well) and the answer is a few dozen tokens. On
`deepseek-v4.1-flash` with reasoning that is roughly $0.0002–0.0005 a call. Moves without
`amount` cost nothing, as now.

## 6. The split

### 6.1 Events

`:on-result` for `split` gives two events in one emit, both visible to those here
(`space/here`, perceived by sight like the moves):

1. **`:item/split`** `{:item id :part {…the whole new item…} :was "3 × 1 goose" :remainder
   {:aspects {…} :name? :desc?}}`. The part is built with `items/new-item` (fresh id, checked
   against `Item`, throws on a bad one) from a copy of the original:
   - copies: `name`, `desc`, `aspects`, `owner`, `consumable?`, `drawn-from`, `order-id`, the
     `:waiting` marker, and its location key (`:place`, `:custodian` or `:in`). The part starts
     where the whole is;
   - replaced: `aspects :amount` with the part's amount, and `name`/`desc` where the judge gave
     them;
   - never present: `fixed?`, `container`, `contact-id` and `serves` (structurally refused, section 3).
     `:touched` is set by the reducer.
   - the remainder: the original's `aspects` with the remainder's amount, and its `name`/`desc`
     where given.
2. **The move**, exactly as the action makes it now, on the part's id (`:item/given`,
   `:item/taken`, `:item/put-in`, `:item/put-down`), with `:amount` (the part's) added to its data
   for narration.

For `whole`, the move alone is emitted, the same as with no `amount`. For `refused`, nothing is
emitted, and the reply is the reason followed by "Nothing was moved."

### 6.2 The reducer (items.clj, so replay needs only this namespace)

```clojure
(defmethod w/apply-event :item/split [world {:keys [data]}]
  (let [{:keys [item part remainder]} data]
    (-> world
        (assoc-in [:items (:id part)] part)
        (update-in [:items item] merge remainder)
        (touch (:id part))
        (touch item))))
```

The reducer is pure: everything decided is in the event (as with `:item/added`). There is no
dirty mark here: the move that follows marks the container it leaves, as now. Both halves stay
in the same container until the move, so the split alone changes nothing a tidy judge needs to
see.

### 6.3 What the rest of the engine sees

- **`:waiting`.** The part copies the marker; the move's `settle-waiting` then drops it if the part
  leaves the shop or the keeper, exactly as `take` does for a whole thing. The remainder keeps
  it. So Mrs Thorne can take one of three geese waiting for her, and two still wait.
- **Identity.** The part is an ordinary thing. It may be absorbed, folded into stock or mixed up
  with its other half like anything else (AGENTS.md: item identity only where a mechanic needs
  it). Two items with the same name ("Fat goose, plucked and trussed") are fine: ids differ and
  the `amount` aspect tells them apart in `carrying` and `look`.
- **Tidy judge.** A part taken out of, or put into, a container marks it dirty through the move's
  reducer. The tidy judge keeps `stock` and `lacking` true from the contents it then sees. There
  is nothing new to tell it.
- **Steward.** Both halves are `:touched` this round, so neither is an idle leftover tonight. Later
  they are judged like any thing. `absorbable?` holds for a part exactly when it held for the
  whole, since `consumable?`/`drawn-from` are copied.
- **Scene judge and finder.** These are unchanged. They see two things where there was one.
- **Merging back.** There is no mechanic for it. Two parts put in the same safe stay two items
  (question 7).
- **World-file export** (`worldfile/export`) writes the part like any item.

## 7. Narration and views

- `:item/split`: "Lord Claudeworth divides the fat goose, plucked and trussed (3 × 1 goose): 1
  goose apart, 2 × 1 goose left." Amounts come from the event data (`:was`, the two sides), so
  the line stays true when the aspects later change; the name is looked up at read time, as for
  every item line.
- The moves: with `:amount` in their data, the item reads as `:item/added` reads it, "gives the fat
  goose, plucked and trussed (1 goose) to Mrs Garland". Without it, as now.
- **Reply** (template `docs/items/divided.md`, filled per action from the events): "You give 1
  goose (fat-goose-plucked-and-trussed-2) to Mrs Garland; you keep 2 × 1 goose
  (fat-goose-plucked-and-trussed)." The new id comes first, so later calls use it. `take`,
  `put-in` and `put-down` have their own sentence in the same template's family
  (`divided-take.md` and so on) or one template with a verb parameter; that is decided when it's
  built.
- **Views.** These are unchanged. `carrying` already shows a carried thing's aspects, `amount`
  among them, so a holder sees "3 × 1 goose". Things lying in the room show only `for-sale`,
  `stock` and `lacking` in the view's `items`; a taker sees a lying thing's `amount` with `look`,
  as now. The judge decides from the thing itself, so an agent who hasn't looked can still say
  "one of the geese".

## 8. Text for the three audiences

All of these change in the same commit, with their rows in `docs/prompts.md`.

- **`:tools`**
  - New fragment `docs/items/amount.md`, rendered into `give.md`, `take.md`, `put-in.md` and
    `put-down.md` (and `docs/post/dispatch.md` if chosen) as `{{amount}}`: "To move only part of
    it (one of several pieces counted together, or some of something loose), say how much in
    `amount`, in your own words ("one", "half", "a pound"). It is divided if it can be, and the
    reply gives the new part's id. Leave `amount` out to move the whole thing."
  - `rules/sections/things.md`: after "Things change hands only with `give`, `take`, `put-in`,
    `put-down` or a judged `act-on`", add "; with `amount`, any of the first four moves only part
    of a thing, if it can be divided by hand".
  - The hints in section 4.
- **`:plain`**: `plain/rules/sections/things.md` gets the plain counterpart: "You can hand over,
  take, put down or put away part of a thing listed as one (one of three geese, half a bag of
  flour): say how much. It is divided if it can be, without any work; cutting or carving a thing
  is an activity."
- **`:interpreter`**: `interpreter/guide.md`, kind 4 (handling) gets one bullet: "When they move
  only part of something listed as one thing ('one of the geese', 'half the flour'), pass their
  own words for how much as `amount`; leave it out when they move the whole thing. Don't work out
  numbers or units for them." The interpreter also reads the `:tools` docs above.
- **The judge's** `judges/portion.md` and `judges/tools/portion.md` (section 5) have no
  audience variants: judges read only the shared text.

## 9. The mock

`portion/mock-portion` is deterministic and free. It reads `:ctx` `{:thing :requested}`. Mocks may
parse text; this mirrors `shop/mock-appraisal`'s `parse-long`.

- the requested count is a leading integer or a number word up to twelve ("one", "2", "two of
  them"), and the thing's `amount` reads "N × unit":
  - count < N: `split`, part "count × unit", remainder "(N − count) × unit";
  - count = N: `whole`;
  - count > N: `refused`, "there are only N";
- "all", "the lot": `whole`;
- anything else: `refused`, "the mock can't divide that".

`ruleset/mock.clj`'s scripted policy needs no change. A scripted-day case using `amount` can be
added to `claudeworth-day.edn` later, if a mock day should show it.

## 10. Tests (`test/manor/portion_test.clj`, plus additions to existing ones)

1. **The geese.** Buy 3 × 1 goose (mock appraisal), `give {item, to, amount "one"}`: two items
   now, the given one with `amount "1 × 1 goose"` held by the recipient, the original "2 × 1
   goose" with the giver; one `:item/split` and one `:item/given`; the reply names the new id;
   then `put-in` the rest into a container with no amount: it moves whole.
2. **Replay.** `events.edn` replayed reproduces the world, including `:touched` and the fresh id.
3. **Whole and refused.** "three" moves the whole (no split event); "five" is refused with the
   mock's reason, no events, and the reply ends "Nothing was moved."
4. **Structural refusals.** An amount on a person (`put-down`), a fixed thing, a container or a
   written character is refused by `:valid?`, and no adjudicator call is made (a scripted LLM that
   throws if called).
5. **The check.** `portion` answers missing `part`/`remainder`/`reason`, over-long amounts and
   `"amount-room": false` without `desc` are sent back, and a correct second answer is used. A
   failed call gives the failure reply and `:adjudication/failed`.
6. **Changed meanwhile.** The item's aspects are changed between the request and `:on-result`
   (a stubbed adjudicator that emits a change first): nothing is moved, and the reply says so.
7. **Waiting goods.** Three geese waiting for Thorne at the poulterer's: she `take`s one. The part
   loses `:waiting` and the remainder keeps it (`items/waiting-for`).
8. **Containers.** Taking part of a thing that lies in a container marks that container dirty,
   and the split alone marks nothing.
9. **Kinds and hints.** `give` without `amount` is `:free`; with it, `:query` and counted against
   `:max-queries`; `put-down` letting go is still `:final`. On a conversation line, `give` with an
   amount is allowed (the `line-queries` fix), and `invite` with `person` too.
10. **Narration.** The split line and the move with `:amount` read as in section 7.
11. **Templates.** Every new template renders for `:tools`, `:plain` and `:interpreter` (the
    existing template tests), and `docs/prompts.md` lists them.
12. **Interpreter case** (`dev/plain_cases.edn`): "I hand one of the geese to Mrs Garland" gives
    `give` with `amount` "one" (checked on structure: the key is present). Run with
    `clojure -M:plain-cases` only with the user's go-ahead, since it calls a model.

A short real run (about 8 rounds, `:max-cost` 0.20) staged with a counted lot carried by someone
who must share it out is the last check, with the user's go-ahead.

## 11. Order of work

1. `items/max-amount`, the `:item/split` reducer, its narration, and `:amount` on the move
   events' narration.
2. `manor.mechanics.items.portion`: request, check, mock, `moved-events`, reply, and
   registration in `make-run`.
3. The arguments, `:kind-for`, `:adjudicate`, `:on-result`, `:reply` and the structural refusals on
   the four actions (and `dispatch` if chosen); the `line-queries` fix.
4. The templates for all three audiences, the hints, `docs/prompts.md`, and
   `docs/scenario-authoring.md` (the new event in its item-events table, the argument).
5. Tests 1–11, `clojure -M:test`, then the roadmap entry marked done.

## 12. Questions for the user

1. **The argument's name**: `amount` (as in `quote-goods`/`buy` lines and the item aspect), or
   something that reads as "part of it", such as `part` or `how-much`?
2. **Containers**: refuse an amount on a container (proposed: take things out of it instead), or
   let "half the apples" from a basket draw on its `stock` the way `find` does? The second is a
   different mechanic, nearer the find redesign.
3. **Name and description tweaks**: allowed only where the name or desc states the quantity
   ("Dozen eggs"), as proposed, or never (amounts only in the `amount` aspect)?
4. **A thing with four aspects and no `amount`**: carry the quantity in `desc` (proposed), refuse
   the split, or let the judge drop the least important aspect?
5. **`dispatch`** (post) moves a thing off the map. Should it take an `amount` too?
6. **Narration**: two lines (the split, then the move), as proposed, or only the move's line,
   with the remainder left to the views?
7. **Merging back**: is it acceptable that parts put back together stay separate items, with
   nothing merging them unless a later judge absorbs one into stock?
8. **Dividing without moving** ("set aside two of the geese" on the same shelf) isn't covered:
   a part always moves. Is that enough for now?
