# The shop, the post and deliveries

Selling from supplies (`manor.features.shop`), the post, deliveries and their couriers, order books and `send-up`. Part of the [scenario authoring guide](../scenario-authoring.md).

Claudeworth's `manor.features.shop` is an example (see docs/archived/selling-design.md). Goods are sold
from *supplies* (`shop/supplies`): the seller's place, if it's an open shop (`:services
#{:general-store}`, a `:store-profile`, open `:hours`), and every item at the seller's place
(`items/current-place`: carried by anyone there, or lying there) with a `:for-sale` aspect. Anyone
may sell: `quote-goods` has no `:needs`, and there's no ownership check; with no supply where the
seller is, it's refused ("nothing here to sell from", or the shop's closed hours). Every appraisal
receives `:supplies`, each `{kind id name profile}` (a place with its `delivery-profile`; both with
their `desc` and `detail`), and the setting/date and goods/amount. With more than one supply, each
available line must say `from`, the id of the supply it's from (checked; a `deliver` line only from a
supply that delivers); with one, the code fills it in. The quote records `:clerk` (who quoted),
`:supply {:kind :id}` and, from a thing, `:payee`, the clerk. `buy` needs the buyer with the seller
and the quote's supply still one the seller can sell from (for a shop, the buyer at it); a sale from
a thing pays the seller's purse (opened if needed, in `:shop/bought`'s reducer), reads "buys … from
Parsons" and in the household's book names the seller (`:seller` in place of `:shop`); `leave`
sets its goods down where the sale is made, with no `:waiting` marker. A shop sale's money still
leaves the world. `send-up`, deliveries, couriers, the shop books and `kept-shops` still go by the
`:shop-clerk` capability and the position's workplace. It refuses unsuitable stock before pricing. The checked
response creates a buyer-bound quote for each line of a request (`quote-goods {for goods}` takes
up to 10 lines `{item amount deliver?}` in one appraisal and one call; its `:reply` tells the clerk each quote id or
refusal). `amount` is free text, at most 40 characters, the amount as the customer put it ("a stone",
"2 lb", "3"); the appraiser sees `{item amount}` and gives back, for an available line, `qty` (a
whole number, 1 to 20) and `unit` that express it, a stone of sugar as 14 × `1 lb` or 1 × `1 stone`,
counted goods as one named piece (`1 knife`), with `unit-price` for one unit in the pack's
smallest currency unit (`money.base-name`). A missing or
out-of-range `qty` gets the checked-answer correction. The quote's price is `qty` × the unit price,
and the quote, purchase, order and `:amount` aspect all read as `qty` × `unit`, so the clerk can
compare what was quoted with what was asked. A quote's narration gives, for more than one unit,
the price of one and the total, each labelled ("Cabbages, 2 × 1 score at 1s per 1 score, 2s in
all"; one unit, "1 crate for 2s"), and the view's `offers` give `unit-price` and `total-price`.
At an open counter, Claudeworth offers `quote-goods` in the clerk's speaking turn:
a customer can `converse`, the clerk checks the list then replies with prices, and the customer
gets the quote ids and can `buy` on their next line, before speaking (a speaking-turn tool for a
customer with unspent quotes at that shop), or later in that same turn. Anyone's speaking
turn also offers `recommend`, to someone in that conversation, so whoever is asked for someone
can answer with a real one on their line instead of making up a name.
`buy {quote-ids hand-over from?}` is free (it doesn't end the turn) and separately debits money for up to 10 quotes at once, checked as a
whole, and creates for each counter quote one portable item owned by the paying account
(`"household"` by default, the buyer's id with `from "own"`), a parcel of the whole quantity, with two aspects: `:amount`, the amount
bought ("20 × 1 lb"), where work can later say what's left, and `:state`, the appraiser's
`condition` ("fresh, dry"). It is `:consumable?` when the appraiser says the goods are used up in
use (food, fuel, soap; not tools or crockery). The appraiser's `unit` (at most 30 characters) is
short so the amount fits an aspect; its `condition` is at most 80. `hand-over` is required:
"take" puts the parcels in the buyer's hands ("Hale buys … at the General store, and takes the
goods away."); "leave" puts them at the shop, paid for, with a `:waiting` marker for the buyer kept
by the clerk (see [Items](items.md#items-manorcoreitems)), "… and leaves the goods there to be collected or sent up." Leaving works
at every shop: someone collects the goods, or the clerk hands them over with `give`, or at a
delivering shop sends them up (below). Only the buyer's view lists them, under `waiting-at-shops
[{item amount at}]` (left out when empty); at the shop `location.here.items` marks each
`waiting-for` the buyer, and `here.service` says such goods are paid for and kept until collected
(or sent up). `buy`'s reply says where the goods are now. No fixed inventory, bulk counters or bargaining; delivery is below. Amounts are integers in the pack's
smallest unit (England: old pence); world-file starting funds/purses and architect bridge prices
use its authored unit (England: whole pounds). See **Money and private accounts** in [people-and-settings.md](people-and-settings.md#money-and-private-accounts).
All Claudeworth characters can buy and commission from the shared household account and
see its balance. Both actions take optional `from "household"` (the default) or `from "own"`:
the latter spends only the actor's own account, refusing a missing account or insufficient balance.
Goods bought from it belong to that person, including goods left at the shop, ordered for delivery
or sent up later. No tool can spend another person's account, and there is no `pay` action.
There is no spender-role allowlist: authority to spend is a social decision
for the agents, not an engine permission. Buyer-bound quotes, affordability, plan access,
co-location and opening-hours checks still apply.
Old Claudeworth runs are intentionally unsupported after this contract change.

Claudeworth also reuses this counter service for its draper, publican and postmistress (and the
medium world for its baker, poulterer and fishmonger, whose fish stall is a `:stall`): each
position has `:shop-clerk`, and each location uses `:services #{:general-store}` (the post
office also has `:post-office`) with its own `:store-profile` and `:hours`. Despite the service
name, the profile determines the trade. It covers physical purchases only: cloth, refreshments,
stamps and stationery, not repairs, haircuts, postal orders, telegrams or room hire. Cottage
trades and the forge use their own service markers. Their repairs, sweeping, hairdressing and washing use ordinary
`spend-time` on actual items, places or people; no paid-service or mail-transport contract is
implied. Each resident has a bedroom and routine just like the existing shopkeepers.

**The post, a stopgap** (`manor.features.post`; why in `docs/investigations/letters-and-post-investigation.md`).
Someone whose position has the `:dispatches` capability (England: the postmistress), at a
location with the `:post-office` service, can `dispatch {item to}` something they carry
themselves: free, offered only there and only while they carry something, and on their line
in a conversation. The item and everything inside it leave the map in one `:post/dispatched`
event (seen by those present), recorded under `:items-gone` with the fate "in the post to …".
Nothing arrives anywhere and no reply comes; it exists so a posted letter doesn't stay in the
postmistress's hands forever. Identity-bound items (a written character, goods waiting at a shop) and fixed things can't be
sent. With an `amount`, part of a lot she carries is sent and the rest kept (see Moving part of a thing in [items.md](items.md));
the event's data then has `:amount`, read after the name. The rules get a "The post" section only when
the world has both a post office and a position that dispatches. All its words are templates
(`docs/post/dispatch.md`, `fate.md`, `reply.md`, `rules/sections/post.md`), which a pack may
override; a pack that sends letters some other way (a palace gate, a courier's office) gives
`:dispatches` to that position and `:post-office` to that place. A world's `:roles` entry that
sets `:capabilities` replaces the set, so restate `:dispatches` with it.

**Deliveries** (`manor.features.deliveries`, design in `docs/archived/deliveries-design.md`). A shop
sends goods out when its location has a `:delivery-profile`: at most 400 characters, describing
its delivery scope in general terms, never a list of goods (so it doesn't suggest purchases).
A `quote-goods` line may set `deliver true`; at a shop without a profile such a call is refused
before any model call. A delivery quote is for goods too large or too many to carry away (smaller goods bought at the
counter can be left and sent up, below). The appraiser sees the delivery profile and which lines are for delivery,
judges those against it (larger quantities and goods too big to carry are fine when it covers
them) and gives each available one `lead-hours` (1–120); a delivery line without it gets the
usual correction. The quote records `:deliver {:lead-hours :to}`, where `:to` is the delivery
place, hiring's `:meeting-place`. `buy` takes counter and delivery quotes together: a delivery
quote, whatever `hand-over` says, emits `:deliveries/ordered`, which pays at once and keeps the order under
`[:state :orders]`, due at `deliveries/due-round` (at least next round, moved to the shop's next
opening time when it falls outside its `:hours`). It's entered in the order books (below); the
buyer and the clerk see it under `orders` only when it's in neither book they see. The order's id is the engine's alone: no tool takes it, so neither the view nor
the `:deliveries/ordered` narration shows it (characters shown "order-312" took it up as a
reference number in their talk). With them, `buy` emits `:deliveries/in-hand`, seen only by the
clerk: the buyer's order (goods and due times) is in hand, made up and taken to the delivery
place by the courier when due, with nothing for the clerk to make up, pack or carry.

**Order books** (`manor.core.purchases`). Every purchase is recorded in
`[:state :purchases]` by the reducers of `:shop/bought`, `:deliveries/ordered`, `:sent-out`,
`:sent-up` and `:arrived`, so its status follows its goods: taken away, waiting at the shop,
collected, to be delivered, delivered. Everyone of the household (`positions/household-member?`)
sees `household.orders`, what was bought on the household's account; whoever keeps a shop
(`:shop-clerk`, the shops among their position's `:workplace`) sees `shop-orders`, its sales and
sends on any account. Both are shown even when empty: the latest 6 entries and every delivery
still to come, each entry the lines bought together (`from`, `for`, `bought`, `goods`, `total`,
`status`, and `sent-up-by` for a delivery to come). `orders` keeps only the pending orders a
person is party to that are in no book they see (own-purse deliveries, mostly). The shopping
rules say what the books show (`rules/sections/shopping-order-book.md`). Works paid from the
household's account are in its book too: records of `:kind :work` kept by the reducers of
`:works/accepted` (`purchases/work-accepted`), `:works/done` and `:works/failed`
(`purchases/work-settled`), each its own entry (`work` "work-1: …", `done-by`, `ordered-by`,
`agreed`, `price`, `status`: agreed and paid, done (with faults), or came to nothing), always
shown while accepted. Own-purse works aren't in it. Payments with `pay` from the household's
account are in it as records of `:kind :payment` (`purchases/paid`, from `:money/paid`'s reducer),
each its own entry (`payment` "to <name>, for …", `paid-by`, `paid`, `amount`).

The ruleset also sets deliveries' hooks (`deliveries/order-books`, `deliveries/items-hooks`), so the judges see what was really ordered.
`:items :orders` (`deliveries/judge-orders`, `(fn [world id] {...})`) gives a map of keys for
the work judge's scene and the finder's `searcher`: the person's books as `household_orders` and
`shop_orders` (each even when empty) and, when there are any, the other pending orders they're
party to under `orders` (goods, shop, buyer, delivery place, due time and `sent_up_by`). The
judge brief's `brief-deliveries.md` has the judge say an order the work touches is in hand, never
leaving a parcel of it here, and say work on an order no book shows has bought and sent nothing.
`:items :finder-brief` (`deliveries/finder-brief`, `judges/finder-deliveries.md` where a shop
sends goods out) has the finder rate a pending order's goods impossible to find. `:order-books`
(`purchases/judge-books`, `(fn [world member-ids] {...})`) adds the members' books to the
conversation judge's scene, and `judges/conversation-orders.md` to its instructions.

**`send-up {items? goods? for? within-hours?}`** is the shop's keeper's tool for sending goods
up whenever they choose: from their own shop (`shop/sending-reason`: someone who can keep a
shop, at a general store with a delivery profile, open or not, since `due-round` moves a late
order to the next opening), with or without the customer there. It's a free action that calls
the `:shop/send-up` adjudicator and returns its result. It takes either or both of:

- `items`, goods bought and left at the shop (up to 10, each once, shown as waiting at this
  shop, with nothing in them), due within `within-hours`, 1 to `deliveries/send-up-max-hours`
  (3, kept low for now; default 1). There's no appraisal and no payment: the goods are paid
  for. Its `:deliveries/sent-up` event, seen by everyone at the shop, removes the items
  (`items/remove-items`, fate "sent up by the shop's courier") and adds an order for each, id
  `order-<item-id>`, for the person it waited for, carrying the item's name, description,
  aspects, owner and consumability: "Briggs sends up tin of silver polish (one) for Hale from
  the General store, to be delivered at the Carriage sweep by 13:30."
- `goods`, new goods (up to 10 lines of item and amount, as `quote-goods` takes them) with
  `for`, the id of the person they're for, anywhere in the world. They're appraised as
  delivery lines (the appraiser gives each its `lead-hours`), and with no lines no call is
  made. Lines it refuses are announced as `:shop/goods-refused`. If the household account
  covers the rest, `:deliveries/sent-out` debits it and adds an order for each (owner
  household), seen by those at the shop and by `for`: "Briggs sends up sugar (3 × 7 lb) for
  4s by 15:00 for Mr Merrick from the General store, charged to the household account, to be
  delivered at the Carriage sweep." If not, every line is refused with "the household
  account can't cover …", never the balance, which a shopkeeper doesn't know. The shopkeeper
  decides what the house asked for, as anyone decides whether to spend the household's money
  (Claudeworth decision 4); the rules say a dispute is between the house and the shop.

The clerk's reply narrates what was sent or refused, and says the courier takes the goods up
when due with nothing to make up, pack or carry. At a shop without a profile it's refused ("…
doesn't send goods out; hand them over when they're collected"). Claudeworth's
`speaking-actions` offers `send-up` on a line to the keeper of a delivering shop at it, as it
offers `buy` to a customer with unspent quotes at the shop, so "he'll have it up within the
hour" can be done as it's said. A line may use each tool that calls out once, so the keeper can quote
the counter goods and send up a line refused as too much to carry before speaking.

The `deliveries/arrivals` system, at round start, adds each due order's parcel
at the delivery place (owner household, the quote's `:amount` and `:state` aspects, or for goods
sent up the item's own owner and aspects under a new id, as the old one is never given out again; `:consumable?`, and
`:order-id`) and emits `:deliveries/arrived`, heard by everyone within walking distance of that
place. The system is `(deliveries/system scenario)`, listed in the ruleset's `:systems` after
`:construction`; a scenario of its own lists it the same way, and needs what it uses: the meeting place,
the people bridges and adjudicators, and hiring's agent cap (`manor.ruleset/scenario` is the example). Claudeworth's general store,
butcher and draper deliver; the general store uses `:courier :carrier`, while the butcher and
draper use the default errand boy.

Each delivering shop has one **courier**, under `[:state :couriers shop-id]` (`{:person
:position :agent-id :arrived}`; not a contact), using the location's `:courier` position
(default `:errand-boy`; the scenario checks it's in the positions table). The system's
`:compose` names every delivering shop's courier in round 1 with `people/person-record` (the
people server only, no model call), so the shop can say who sends orders up: each entry in
`orders` has `sent-up-by`, "Stephen Dobbs, the General store's carrier" (the shop's own view
doesn't name him, so he isn't taken to be at hand). That is the courier's only presence in prompts
until they first deliver. The first time a shop's order is due, compose writes the person
(`people/write-person`: appearance and polish) and the courier is spawned at the delivery place
with `people/spawn-spec`, its spawn `:system` because it holds a private persona, a post naming
the order's clerk as employer ("carries for the General store (general-store)"), and a
one-entry routine, waiting by the delivery there. With the scenario's `:hibernate`
(Claudeworth's routine rule) that keeps them out of play, with no model calls, whenever nobody
else is at the delivery place: they are put out of play as they arrive if nobody's there, and
wake when someone comes. Later deliveries bring the same agent back (`:people/returned`), or keep one
who is still here; each arrival resets `:arrived` and rewrites their situation with what they
brought. A courier goes home (`:people/departed`) once `courier-leave-after` (2) rounds pass
since they arrived or last conversed (`arrivals/idle-rounds`), except while
they're a guest here (`visitors/visiting?`), who decides for himself. With no room
under the agent cap, or a retired courier, the goods come without one; a person made but not
yet spawned is kept for the next delivery.
