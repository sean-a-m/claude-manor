For whoever is selling, not the one shopping: to buy, ask the seller (with `converse`) to quote, then use `buy`. Check availability and quote firm prices for goods to a customer here, from what you can sell from: an open shop where you are (one you keep, or any whose keeper isn't here), or anything here with goods for sale (a `for-sale` aspect, such as a basket or cart you've brought). This does not charge them. With nothing here to sell from, nothing can be quoted.

- `for`: the customer's id; they must be present.
- `goods`: up to {{max-lines}} lines. Each line describes one kind of goods with `item` and `amount`, using the amount the customer requested ({{amount-examples}}).
- `deliver`: set to `true` within a goods line to quote delivery to {{home}} instead of collection, if the shop here offers delivery.

Each line produces a quote with a `quote-id` or a refusal, announced to those here. Quote the shopping list in one call, before promising goods or stating prices. There is no fixed catalogue, bargaining, or credit.

The customer accepts quotes with `buy`, while you are both still here and what you sell from is still here: goods can be taken or left paid for (at a shop, for collection; otherwise set down where you are); delivery goods are paid in full and sent by the shop's courier, with nothing for you to prepare, pack, or carry. Money for goods sold from a shop goes to the shop; for goods sold from something else, into your own purse. If you keep a shop, use `send-up` to send paid goods left at the shop or new goods charged directly to the household; your shop's sales and what it still has to send are in `shop-orders` in your view: nothing is sold or sent that isn't there.

During a conversation, call `quote-goods` before speaking on your turn, then tell the customer the prices.
