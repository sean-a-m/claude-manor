# Selling from anywhere: supplies on places and things

**Status:** agreed with the user (2026-11-11 and 2026-11-16; section 8). Phases 1 and 2 built and
mock-tested (sections 9 to 11); phase 3, a first short real run, done (section 12). Branch `selling-design`.

Read `AGENTS.md` first, then `src/manor/mechanics/shop.clj`, `docs/archived/payments-design.md`,
`docs/custody-design.md` (what moves together) and `docs/containers-as-stores-design.md`
(aspects, `stock`).

## 1. The problem

In `runs/claudeworth-small-20261111-143230` a market gardener (Stanley Parsons) and a dairy
farmer (Albert Ward) were recommended, sent for and came, and could sell nothing:

- Parsons quoted prices in speech; his thoughts: "`quote-goods`? That's for shopkeepers. I'm not
  a shopkeeper with a shop; I'm a market gardener with a cart."
- The butler paid both with `pay` (37d, later 64d). No goods were made.
- The cook's `find` for the potatoes was `impossible`. The household concluded it had been
  robbed, and Ward ended by "owning" that the milk was stolen from his cart.

Selling is tied to three things a visitor has none of (`shop/service-reason`, `quote-reason`,
`quote-problem`):

| Restriction | Where |
|---|---|
| the seller's position has the `:shop-clerk` capability | `quote-goods` `:needs :shop-clerk`, `service-reason` |
| the seller is at a place with `:services #{:general-store}`, a `:store-profile`, open `:hours` | `service-reason` |
| the quote belongs to that place, and the buyer must be there | `quote-problem` |

## 2. The rule

**Goods can be sold wherever there is a supply, by anyone there.** A supply is a text that says
what untracked goods can be had from something. The appraiser grounds every quote in it, as it
does in a shop's profile today. There are two kinds, and the appraiser treats them alike:

| Supply | Where the text is | When it can be sold from |
|---|---|---|
| a place | its `:store-profile` (as now) | the seller is there and it's open (`:hours`) |
| a thing | its `for-sale` aspect | the thing is where the seller is: carried by them or anyone here, or lying here |

- **No capability, no ownership.** Anyone may call `quote-goods`. Two people may sell in one
  shop, and someone may sell from another's cart; if that causes trouble it's dealt with then.
- **The same tools.** `quote-goods` and `buy` are unchanged in shape. The appraiser still sets
  the price.
- **Nothing to sell from, nothing sold.** With no supply here, `quote-goods` is refused with a
  reason that says so. People can't conjure goods.
- **`for-sale` is not `stock`.** `stock` says what a container holds for use; `for-sale` says
  what may be sold out of a thing. A larder isn't a shop. A thing may have both.

A cart or basket with a `for-sale` aspect needs no new mechanic to travel: it's a belonging in
the seller's custody (`:custodian`), so it arrives with them, goes where they go and leaves
with them at `take-leave`. It counts as carried (it comes indoors with them); vehicles proper
are left to the custody design (its section 2.1).

## 3. What changes in `shop.clj`

1. **`supplies world seller`:** the supplies `seller` can sell from now, each
   `{:kind :place|:thing :id :name :profile}`, a place also with its `:delivery-profile`:
   - the place they're at, if it has `:services :general-store` and a `:store-profile` and is open;
   - every item whose `items/current-place` is the seller's place and that has a `for-sale` aspect.
2. **`service-reason`:** no capability check. Nil when there's a supply; otherwise the closed
   message for a closed shop, or a reason that there is nothing here to sell from.
3. **`quote-goods`:** no `:needs`, so everyone is offered it. The docs no longer say "your shop".
4. **The appraisal request:** `:supplies` (a list) replaces `:store`. With more than one, each
   available line names the supply it's from (`from`, an id from the list; checked against the
   list); with one, the code fills it in. A `deliver` line is still only for a place that
   delivers (`deliveries/delivers?`), as now.
5. **The quote** records `:clerk` (who quoted) and `:supply {:kind :id}`, and for a thing
   `:payee`, the clerk.
6. **`buy`:** the buyer must be with the seller, and the quote's supply must still be one the
   seller can sell from (`quote-problem`). "Return to the store" only applies to a place.
7. **The goods:** `take` puts them in the buyer's hands. `leave` at a place supply is as now
   (the `:waiting` marker, kept by the clerk); from a thing it sets them down where the sale is
   made, with no marker.
8. **The money:** a sale from a place still vanishes (payments decision 2). A sale from a
   thing is credited to `:payee`'s purse, opening one if needed: one line in `:shop/bought`'s
   reducer. The `Paid:` line names the seller.
9. **Narration and the books:** a sale from a thing reads "buys … from Stanley Parsons", and
   its household-book entry names the seller where a shop sale names the shop.

Unchanged: `send-up`, deliveries, couriers, the shop books and `kept-shops` (still by the
`:shop-clerk` capability and the position's workplace), world-file checks.

## 4. Where a seller's supply and money come from

1. **The belongings writer** (`writers/belongings.md`): someone who comes with goods to sell
   has them as a `for-sale` aspect on what they brought them in (a basket, a cart), saying what
   can be bought from it. A few sentences, no rule per trade. Structure only is checked.
2. **The recommendation judge:** an optional `purse` on a `new` answer, money text read by
   `money/parse`, for someone who would carry money (a dealer come to buy, a seller's float).
   It becomes their account when the contact is made. Bounded structurally.
3. **World files:** an authored item may simply have `:aspects {:for-sale "…"}` (a stall on the
   green). No new key.

## 5. Words

All for the three audiences where a variant exists (`resources/prompts/`, `plain/`,
`interpreter/`), and `docs/prompts.md`:

- `docs/shop/quote-goods.md`, `buy.md`: anyone with something to sell from, here.
- `rules/sections/shopping.md`: goods are sold from a shop or from what a seller has brought;
  whoever is selling quotes; the same `buy`.
- `judges/shop-appraiser.md`: "the supplies listed" for "the shop"; one line that ready goods
  are sold and things made to order aren't (it already refuses special orders and services).
- `docs/money/pay.md`: `pay` makes no goods; goods someone sells are bought with `buy`. A thing
  that already exists may be handed over with `give` and paid for with `pay`.
- `rules/sections/sending-for.md`, `situations/sent-for.md`: someone who came with goods to
  sell sells them with `quote-goods`.

## 6. Left out, on purpose

- **The seller naming a price, bargaining.** The appraiser prices.
- **Orders for later from a person** (Ward's standing order). Talk, then a sale when he's back.
- **Running out.** Nothing reduces a `for-sale` aspect after a sale; the appraiser reads its
  wording and refuses implausible amounts. Judges may already rewrite aspects.
- **Vehicles**, and belongings marked fixed.
- **One exchange tool** for sale, barter, `give` and `pay`.
- **Shop tills.**
- **Who may set `for-sale`.** Nothing stops a judge writing one on a thing; observe first.

## 7. Phases

1. **Selling from supplies** (section 3 and 5), **done**: code, prompts, the mock appraiser; tests: a
   caller sells from a basket with `for-sale` in the yard and is credited; someone with no
   shop post sells in a shop; no supply is refused; a quote dies when the seller's thing is
   gone; a shop sale is as before; replay.
2. **Sellers who arrive able to sell** (section 4), **done**: the belongings writer, the judge's
   `purse`, the mock polish and mock judge; a mock day in which someone sent for sells
   (`contacts-test/someone-sent-for-to-sell-arrives-with-a-purse-and-a-basket-and-sells-from-it`).
3. **A short real run** of `claudeworth-small` (about 8 rounds, `:max-cost` 0.20), starting
   with a market gardener sent for. Check: he has a `for-sale` thing, uses `quote-goods`, the
   goods exist after `buy`, nobody uses `pay` for them.

## 8. The user's decisions

1. The appraiser sets prices for now (2026-11-16).
2. A new contact may come with a purse set by the judge (2026-11-16).
3. Made-to-order versus ready goods: a line or two in the appraiser at most (2026-11-16).
4. The tools stay; visiting sellers share shopkeepers' behaviour and tools (2026-11-16).
5. Shop money keeps vanishing; a visiting seller's sales go to their purse (2026-11-16).
6. Selling is enabled by an aspect on a thing, and by the profile on a place as now (2026-11-16).
7. A cart in its seller's custody that goes where they go is close to the final design; judges'
   prompts are adjusted later if it confuses them (2026-11-16).
8. No ownership or holding check on who sells from a place or a thing (2026-11-16).

## 9. As built: phase 1

`manor.mechanics.shop` (`supplies`, `service-reason`, `quote-problem`, the appraisal's `:supplies`),
`manor.mechanics.purchases` (`:seller` records), the tests at the end of `test/manor/shop_test.clj`.
Small choices made while building, beyond the text above:

- **`from` on an appraisal line** is optional in the schema, required (and checked against the
  list) on an available line when more than one supply is listed; a `deliver` line must be from a
  supply with a `delivery-profile`. The mock appraiser takes the first supply (for a delivery
  line, the first that delivers).
- **Nobody sells to themselves:** `quote-reason` refuses `for` the seller's own id. Otherwise
  selling from a thing to oneself on the household account would move household money into one's
  own purse.
- **A supply gone between the appraisal and the offer** (the basket handed away mid-call): that
  line is refused, "what it was to come from is no longer here".
- **`quotes-here`**, which offers `buy` on a line, is now the buyer's quotes that `quote-problem`
  allows (the seller here and still able to sell from it), not the quotes made at this place.
- **The order book:** a purchase from a thing has `:seller` in place of `:shop`, so it's in no
  shop's book; its entry's `from` is the seller's name, and its status "taken away" or "set down
  where it was bought".
- **`send-up`** appraises against the clerk's shop as its one supply, open or not, as before.

## 10. As built: phase 2

`manor.mechanics.contacts.judge` (the `purse` on `new`), `manor.mechanics.contacts`
(`:contacts/purse-given`), `writers/belongings.md`, `manor.mechanics.people` (the mock polish), the
tests at the end of `test/manor/contacts_test.clj` and in `arrival_belongings_test.clj`. Small
choices made while building:

- **The purse's bounds:** money text of at most 40 characters, read by `money/parse`; more than
  nothing and at most `judge/max-purse`, 50 authored units (£50, 50 taels). The number is a
  structural cap only, a little above a dealer's money for a cart-load; the judge's instructions say
  whom a purse is for (a seller's change, a buyer's money), not code.
- **The event:** `:contacts/purse-given {id amount}`, `:system`, among the new contact's events
  before `:contacts/made`; its reducer sets the account (a person new to the world has none).
- **The rules section** already said (phase 1) that someone who came with goods sells them with
  `quote-goods`; phase 2 added the seller's basket to its papers-and-belongings line, in both
  audiences. `situations/sent-for.md` was left as phase 1 wrote it.
- **The mock:** a line with a word starting "sell" (`people/mock-seller?`, shared by the mock polish
  and the mock judge) gets a "Market basket", not a container, with a `for-sale` aspect, and a
  purse of one authored unit. A mock's substring rule, not a reading of prose.
- **No mock day file:** the mock day is a test's day (`contacts-test/seller-day`) on the visits test
  world, as the other sending-for tests are; no bundled scenario's mock day was changed.

## 11. Review fixes

After an independent review of phases 1 and 2:

- **`for-sale` in the view.** `items.views/here-item` shows a thing's `for-sale` aspect on anything
  lying here (beside a container's `stock` and `lacking`), and each of `people-here`'s `carrying`
  shows a thing with `for-sale` as `{id name aspects {for-sale}}`, everything else by name as
  before; nothing else of what others carry (its other aspects, its contents) is shown
  (`items-test/things-for-sale-in-the-view`).
- **The plain `things-find-everywhere.md`** has the seller's half again: someone selling quotes their
  goods rather than finding them, and finding is for the things at home. (Both `things-find-*`
  fragments went in docs/archived/find-redesign-design.md: `find` no longer hands things over.)
- **Docs:** `ruleset/speaking-actions`'s docstring, a row for this design in `AGENTS.md`'s table,
  and `shop.clj`'s line in its Layout.
- **Tests** in `shop_test.clj`: a line whose supply went during the appraisal is refused; a
  `deliver` line with only a thing to sell from is refused; the appraisal of a thing supply has
  neither what's inside it, its other aspects, nor the seller's notes, goals or purse.
- **The scripted mock clerk** (`ruleset.mock/scripted-policy`) serves for anyone with the
  `:shop-clerk` capability, as before, or carrying a thing with `for-sale`, not for everyone who
  could sell (`shop/supplies`): that would make customers at an open counter, or beside a seller's
  basket, quote instead of following their own scripts. The phase 2 mock day
  (`contacts-test/seller-day`) now has the earl ask with `:request-goods` and nothing scripted for
  the seller.

## 12. The first real run (2026-11-17)

`old-test-runs/selling-check-gardener-first-run` (in the main checkout): `claudeworth-small`,
deepseek-v4.1-flash with reasoning low, staged by `dev/selling_check/check.clj`: Jessop's real
`recommend` of a market gardener to Fenwick, Fenwick's `send-for`, the clock moved on to an hour
before he was due, Fenwick given the goal of buying from him, then rounds played. $0.22: the
$0.20 cap stopped it in the seventh played round (12:30), and that round's 14 "activity check
failed" rejections and one "enquiry failed" are the cap, not the code. No forfeits.

What worked:
- **He arrived able to sell.** The judge gave Leonard Merriman a purse of £4 15s, and the writer
  a wicker market basket with `for-sale` "cabbages, leeks, spinach and a few bundles of carrots,
  cut this morning; sold by the crate or by the score", an order book and a purse.
- **He quoted without being told how.** Fenwick was out shopping, so Lady Claudeworth asked what
  he had; on his line he called `quote-goods` for four lines, with no rejection.
- **The appraiser read the aspect as a profile:** cabbages, leeks and spinach quoted from the
  basket; six bundles of carrots refused ("only a few bundles of carrots this morning, not six").
- **She bought with `buy`, not `pay`:** 5s 6d from the household account into his purse; the
  goods were in her hands, she put them on the larder shelves, and the tidy judge folded them
  into the shelves' stock and took "vegetables" off `lacking`. Nobody used `pay`.
- **He left by himself** with `take-leave` and a return time.

Problems seen:
1. **A quote's wording misleads about the price** (fixed: section 13). "offers … 2 cabbages (1 score each) for 2s"
   is 2s for both score, but both sides read it as 2s the score: he said "two shillings the
   score" aloud, she reckoned 9s 6d and noted that sum, and 5s 6d was charged. His thoughts:
   "The quoting system interpreted oddly. Prices are per unit weird." This is the narration of
   `:shop/goods-quoted`, the same for shops; not new, but it should state the unit price and total.
2. **A buyer tried `quote-goods` for himself** (fixed: section 13). Now that everyone is offered it, Fenwick at the
   general store called it with `for` himself, got "you can't sell to yourself; give for: the
   customer's id", and went on to ask Briggs: one wasted call. If it recurs, that refusal
   should say who to ask.
3. **The standing order is still talk** (left out on purpose, section 6): "cart Wednesdays and
   Saturdays", in both their notes. His return visit was set for the next morning at 07:00.
4. **He speaks of a cart**; he has a basket. Nobody looked for the cart in this run.
5. **The basket's `for-sale` is unchanged after the sale**, as designed.

Not seen: a sale from a thing lying somewhere, two supplies at once, `leave`, a seller's return,
someone off the map who comes to buy.

## 13. Fixes after the first real run

- **A quote states the unit price and the total** (problem 1). The narration of
  `:shop/goods-quoted`, which is also what `quote-goods`'s reply tells the seller, gives the amount
  as purchases give it (`amount`), then for more than one unit the price of one and the total, each
  labelled: "Leonard Merriman offers Lady Claudeworth cabbages, 2 × 1 score at 1s per 1 score, 2s
  in all, from the Wicker market basket; quote quote-640." One unit has one price: "… cabbages,
  1 score for 1s; quote …". The delivery clause follows the price as before. The view's `offers`
  give `unit-price` and `total-price` in place of `price`. The purchase and order narrations, the
  order books and `buy`'s reply already give a total beside "qty × unit" or no price at all, and are
  unchanged (`shop-test/a-quote-says-its-unit-price-and-its-total`).
- **`quote-goods` is for the seller** (problem 2). Its description (`docs/shop/quote-goods.md`, read
  by `:tools` agents and, with no `interpreter/` variant, by the plain interface's interpreter) now
  begins by saying it is for whoever is selling, and that a buyer asks the seller with `converse`
  and then uses `buy`; both audiences' `rules/sections/shopping.md` say the buyer never quotes. The
  refusal for naming oneself as the customer adds: "If you meant to buy, ask whoever is selling here
  to quote, then use buy".
- A `deliver` line with only a thing to sell from is refused with "nothing here can send goods out;
  quote those lines without deliver".

## 14. Only the keeper sells from a shop they are at (2026-11-18)

In two real runs of claudeworth-medium (`old-test-runs/portion-check-haiku-2026-11-18` and
`-2-2026-11-18`, main checkout) Mrs Thorne, shopping at the general store, quoted its goods with
`for: briggs`, and Briggs bought them on the household account, so the goods ended in the
shopkeeper's hands. Decision 8 (no check on who sells from a place) allowed it. A small rule for
now (`shop/sells-from-shop?`): a shop's keeper (`purchases/kept-shops`) always sells from it; anyone
else only while none of its keepers is present. Selling from a thing (`for-sale`) is unchanged.
The refusal says the shop's goods are sold by whoever keeps it, who is here. Both audiences'
`rules/sections/shopping.md` and `docs/shop/quote-goods.md` say so
(`shop-test/only-the-keeper-sells-from-a-shop-they-are-at`). It may be made more flexible later.
