Buy goods at firm quoted prices. The seller who quoted them must be here with you, still able to sell from the shop or the thing they quoted from; for a shop's quote, you must be at that shop.

- `quote-ids`: select up to {{max-lines}} unspent quotes made for you from `offers`. Omit unwanted quotes; ask the seller for a new quote if the goods or amount are wrong.
- `from`: pay from {{household-name}}'s funds by default, or set `"own"` to use your own account. The goods belong to the paying account.
- `hand-over` (required): `"take"` puts counter goods in your hands; `"leave"` keeps them paid for at a shop for collection or delivery (see `waiting-at-shops`), or, bought from something else, sets them down where you are.
- Delivery quotes are paid in full and become deliveries, regardless of `hand-over`.
- Every purchase goes into the order book with where its goods are and, for a delivery, when it's due: `household.orders` for the household's account, `orders` for deliveries from your own purse.

Use `converse` to ask the seller for quotes. During a conversation, they can call `quote-goods` before speaking, and you can call `buy` before speaking on your turn.
