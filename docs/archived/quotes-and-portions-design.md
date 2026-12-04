# Shop goods the judges can't see, quotes that look like reservations, and portions

**Status:** decided (section 4). Built on this branch: the scene judge sees a shop's `store-profile`
(`judge-request` adds `store_profile` to the scene's place; a paragraph in `judges/scene.md`;
`shop-test/the-scene-judge-sees-what-a-shop-keeps`). Portions and finding have their own designs.
Branch `selling-split-fixes`.

Evidence: `runs/claudeworth-medium-20261117-222815` in the `goals-experiments` worktree
(`~/development/git-worktrees/claude-manor/goals-experiments/runs/`), rounds 2 to 9 (08:30 to
12:00). Read `docs/archived/selling-design.md` and `src/manor/mechanics/shop.clj` first.

## 1. What happened

### 1.1 The goose that was never there (rounds 2–4)

1. **08:30, poulterer's shop.** Hobbs (the butcher) asks Mrs Garland for a goose "for a customer
   at the Manor". She calls `quote-goods {for: hobbs}`: quote-923, 1 goose, 9s. He doesn't buy.
   He says "set it by… I'll have Mrs Thorne's cook at your door for it" and leaves. Both note
   "set by for Mr Hobbs, quote-923 still open". Her own thoughts already see the gap: "Hobbs
   said set it by — but he didn't buy! The offer quote-923 is still open."
2. **09:00.** Mrs Garland does `spend-time` "trussing and wrapping the Christmas goose laid by for
   Mr Hobbs". The activity check admits it ("a goose is ordinary stock of a poulterer's shop").
   The scene judge then sees no goose: the shop has only the game licence and the slab, no
   containers, and **nothing in the scene says what the shop sells**. Its thoughts: "the goose
   isn't in the scene… the work couldn't be done without the goose". Its summary becomes the
   fact: "The goose laid by for Mr Hobbs was nowhere to hand in the shop."
3. **09:30.** Mrs Thorne comes to buy "the goose laid by for me". Mrs Garland, believing the
   judge, says it's gone (and quote-923 is Hobbs's, so Thorne couldn't have bought it anyway). Thorne buys turkey, fowls
   and rabbits from the same shop's supply without trouble.
4. `find` for the goose (finder: `even`) fails its roll; an hour's search turns up nothing.
5. From there the whole morning is a theft: a drawn bolt invented in conversation, the constable,
   bootmarks, Hobbs suspected, Lady Claudeworth questioning everyone, a dealer sent for.
   quote-923 stays in Hobbs's and Garland's `offers` all morning; Garland reasons from it that
   "the shop can offer a goose" and still can't produce one.

The drama is good, but it rests on a false fact made by the engine, not by a character.

Three separate faults:

- **(a) The judges don't see a shop's supply.** The scene judge (`items/judge.clj`
  `judge-request`, place from `item-work/scene`), the finder (`items/find.clj`) and the activity
  check get the place's `id name desc (detail) aspects`, never its `:store-profile`. A thing's
  `for-sale` is an aspect, so they do see that; a shop's profile they don't. So the activity check
  (told "a place's ordinary things are to hand") and the scene judge (told "something not in the
  scene is out of scope") disagree about a poulterer's goose, and the stricter one wins.
- **(b) A quote looks like a reservation.** Nothing in the tools says a quote sets nothing aside,
  that the goods don't exist until bought, or that the shop can simply quote the same thing to
  the next customer. The stale quote in `offers` kept saying "there is a goose for Hobbs".
- **(c) Buying for someone else has no form.** Hobbs was an intermediary. The only way to have
  goods kept for another person is to buy them yourself (`leave` keeps them waiting *for you*).

### 1.2 Three geese in one lot (round 9)

Ambrose Stone (sent for) quotes Lord Claudeworth 3 × 1 goose at 5s from his basket; the baron
buys them: one item, `fat-goose-plucked-and-trussed`, aspect `amount "3 × 1 goose"`. The plan
said aloud is one goose to Mrs Garland, two to the kitchen. Every holder sees the problem and
can't solve it (thoughts, in turn): the baron "Give two to Mrs Thorne?… Can't split — give as a
lot"; Mrs Thorne "That would hand all 3. Hmm… Maybe I can't split"; then gives all three to Alf
and tells him "that's the three geese in your hands. One… goes straight down to Mrs Garland's".
At the end of the run all three are in Alf's custody, while Mrs Thorne and Mrs Garland both
speak of "two hanging here" in the pantry.

The general fault: **a counted lot can only move whole.** `give`, `put-down`, `put-in` and
`take` move an item; nothing divides one. The same will happen with "2 lb of butter, half to the
still-room", "a dozen eggs", "six candles to each bedroom".

## 2. Proposed fixes

### Fix A: the judges see what a place supplies (fault a)

General principle: **a supply is to a place what `stock` is to a container.** Whatever the judges
are told about a container's `stock` (untracked things that are there and may be used, drawn
from, found) holds for a shop's `store-profile` too, for the people who keep it.

- Add the place's `store-profile` (as `supply`, or `stock`, to reuse the wording the judges
  know) to the place in the scene judge's scene, the finder's request and the activity check's
  room, when the place has one. One helper beside `shop/place-supply`, used by all three.
- One sentence in `judges/scene.md`, `judges/finder.md` and `judges/activity-check.md`: a place's
  supply says what goods are kept there untracked, as a container's `stock` does; its keeper's
  work on them (dressing, weighing out, setting by, displaying) uses them, and a thing made from
  them in the work is a `made` thing (a trussed goose, set by on the shelf), not missing.
- Whether a *customer's* `find` in a shop may take from it stays as it is: `find-allowed?`
  refuses `find` at places of trade unless `:find-everywhere?`, and the shopping rules say goods
  for sale are bought. Should the finder, where allowed, refuse to hand out a shop's goods to
  anyone who isn't selling them? Probably yes: a line in `finder.md` that goods a place sells
  are bought there, not found, except by whoever keeps it. (Superseded: docs/archived/find-redesign-design.md
  removed the refusal; `find` makes a thing where it is and never moves it.)

This alone would have kept the goose: the scene judge would have made a trussed goose on the
shelf, and Mrs Thorne would have been quoted it and bought it.

### Fix B: say what a quote is (fault b)

Text, in all three audiences (`docs/shop/quote-goods.md`, `docs/shop/buy.md`,
`rules/sections/shopping.md` and its `plain/` variant; the interpreter reads the `:tools` docs):

- A quote is an offer to that customer only. It sets nothing aside and makes no goods: until
  bought, the goods aren't anyone's and aren't a thing anyone can find or work on. The seller may
  quote the same goods to anyone else.
- To have goods kept, the customer buys them with `leave` (at a shop they wait, paid for).

And code, one of:

- **B1 (recommended): a quote lapses when its buyer and seller part.** `quote-problem` already
  refuses a quote unless the seller is here; drop the quote from `[:state :quotes]` (an event,
  `:shop/quote-lapsed`, or folded into the round's tidy-up) when the buyer leaves the seller's
  place, so `offers` never carries a stale one. This undoes "return to the store that made this
  offer" (a shop quote surviving a trip out): a returning buyer asks again, which costs one
  appraisal. Per selling decision 4, sellers and shops behave alike.
- **B2: leave quotes alone, but show their age.** `offers` gives each quote's time and "nothing is
  set aside until bought". Smaller, but the stale quote still reads as a reservation.

### Fix C: buying for someone else (fault c)

Optional, and smaller than it looks: `buy {…, hand-over "leave", for?}`: with `leave` at a shop,
`for` names who the waiting goods are for (`:waiting :for`), defaulting to the buyer. Hobbs could
then have paid for the goose from his own purse and left it waiting for Mrs Thorne. It doesn't
give him "set by, pay on collection": that is credit, which the shopping rules rule out ("no
bills, reckonings or accounts"). If the user wants reservations without payment, that is a new
mechanic (a hold that lapses) and should be decided, not slipped in. My lean: B1 plus the text,
and C only if intermediaries recur.

### Fix D: portions of a counted lot (section 1.2)

General principle: **anything bought by count can be moved in part.** Options:

- **D1 (recommended): a structured count, split by code.** An item made from a purchase keeps the
  appraiser's `qty` and `unit` as item keys (`:qty 3 :unit "1 goose"`), beside the `amount`
  aspect it already gets. `give`, `put-down`, `put-in` and `take` gain an optional `qty` (an
  integer). With `qty` less than the item's, the action splits it: one `:item/split` event makes
  a new item (same name, desc, aspects, owner, `consumable?`; its own `qty` and `amount`) and
  reduces the original's, then the move applies to the new one. No `qty`, or the whole `qty`,
  moves the whole as now. The reply names the new id.
  - When a judge rewrites the `amount` aspect (partial use: "two left"), the structured count is
    no longer trusted: the reducer drops `:qty`/`:unit` if the aspect no longer equals what code
    wrote, and the item can no longer be split by code. (Alternatively the scene judge's change
    may set a `qty`; more work, and not needed yet.)
  - Identity: the split part is an ordinary thing, may be absorbed, merged or mixed up as any
    other (AGENTS.md: item identity only where a mechanic needs it). A `:waiting` marker stays on
    the remainder, the part taken loses it as `take` does now.
  - Views: `carrying` shows `amount` already; add `qty` where an item has one, and one line in
    `docs/items/give.md` (and the others) on giving part of a lot.
- **D2: buy separate lines.** Tell the appraiser/customer to quote things meant for different
  people as separate lines. Free, but it relies on foresight nobody had here, and doesn't help
  with anything already bought.
- **D3: one item per piece** when the unit is a single piece and `qty` is small. No new action,
  but clutter (a dozen eggs as twelve things), and the appraiser would have to say which units
  are pieces.
- **D4: a judged split** for text amounts ("half the flour"), a narrow call when `qty` isn't an
  integer count. Covers what D1 can't, at the cost of a model call on a free action. Later, if
  D1 proves too narrow.

D1 covers the geese, eggs, candles and pounds of butter that shops sell (the appraiser always
gives `qty × unit`), with code checking only structure: an integer below the item's own.

## 3. Order and checks

1. Fix A (judges see a place's supply): the cause of the false theft. Test: a mock scene at a shop
   whose request includes the profile; a scripted judge answer that makes the trussed goose is
   accepted.
2. Fix B text and B1 (quotes lapse on parting). Tests: a quote is gone after the buyer walks out;
   `buy` of it then says to ask for a new quote.
3. Fix D1 (`qty` on the four moving actions). Tests: buy 3 × 1 goose, give 1 to one person and
   put 2 in the meat safe; replay; a judge's rewritten `amount` stops a split.
4. A short real run (about 8 rounds, `:max-cost` 0.20) staged at a shop: a keeper asked to set
   something by, then a seller with a counted lot for two people.

## 4. The user's decisions (2026-11-17)

1. **Portions:** not D1. Moving actions (`give`, `take`, `put-down`, `put-in`, …) take an optional
   freeform quantity text, whatever the agent says. With one, a very narrow judge with next to no
   context decides whether that part can be split off and how the two amounts read, and the engine
   splits. No structured numeric fields or units. Design: `docs/archived/quantity-split-design.md`
   (branch `quantity-split-design`; built and mock-tested, its section 18).
2. **Finding:** overhaul `find` so it materialises the thing somewhere (if it doesn't already exist)
   and tells the agent where it is; taking it is then their choice, seen by others. This may let
   agents find things other people carry: asking for or taking them is up to them. Quotes for a
   unique item are left for later. Design: `docs/archived/find-redesign-design.md` (branch
   `find-redesign-design`).
3. **Show the place's `store-profile` to the scene judge.** No other changes for now: fixes B and C
   are not taken up.

## 5. Questions put to the user

1. A: should a shop's goods be findable only by its keeper (customers buy them), as proposed?
2. B: B1 (quotes lapse when buyer and seller part) or B2 (keep them, show their age)?
3. C: wanted now, later, or never? And are reservations without payment ever wanted?
4. D: D1 as described? And `qty` on all four moving actions, or only `give` and `put-down`?
