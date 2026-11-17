# Plain interface run report: test-runs/plain-refuse-p1-20261113-145227

| metric | value |
|---|---|
| rounds | 3 |
| turns | 16 |
| messages | 69 |
| messages-with-action | 53 |
| messages-per-turn | 4.31 |
| accepted-actions | 53 |
| interpreter-calls | 69 |
| interpreter-calls-per-accepted-action | 1.30 |
| rejections | 7 |
| questions-back | 9 |
| rest-not-done | 3 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0158, interpreter $0.0237, other $0.0291, total $0.0685

**Actions by tool:** call 2, converse 6, draw-plans 1, look 1, open 1, pass 5, put-in 6, say 4, show-plans 2, spend-time 5, travel 6, walk 14

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| briggs | 5 | 5 | 0 |
| lady-claudeworth | 23 | 19 | 4 |
| lord-claudeworth | 7 | 7 | 0 |
| mr-fenwick | 17 | 9 | 4 |
| mrs-bell | 1 | 1 | 0 |
| pocock | 4 | 4 | 0 |
| pugh | 11 | 7 | 1 |
| turner | 1 | 1 | 0 |

## Messages

- r1 lord-claudeworth: I'll walk down to the village and see Pugh the architect at his office.
  → travel
- r1 lady-claudeworth: The range is smoking and Fenwick is struggling with it. I'll go down to the kitchen and have him fetch me a proper cook — I'll send for one at once. | Say "Fenw…
  → converse
- r1 lady-claudeworth: While Fenwick is gone, I'll take stock of the larder myself — I'll not have a cook come into a house and find me ignorant of what's in it. | Walk to the larder …
  → walk
- r1 lady-claudeworth: Nearly bare — just as I thought. Before a cook sets foot here, we'll need flour, eggs, meat and vegetables in the house. I'll go down to the village and see to …
  → travel
- r1 mr-fenwick: I'll walk to the village green, and from there to the Crown, to hear who in the village might take a cook's place.
  → question back
- r1 mr-fenwick: Walk to the village green.
  → travel
- r2 lord-claudeworth: Walk to the architects-office.
  → walk
- r2 lord-claudeworth: Call out for Pugh to see if he's in his lodgings or about yet.
  → call
- r2 lord-claudeworth: Wait at the office door for Pugh to come.
  → pass
- r2 lady-claudeworth: Walk to the general store and start a conversation with Briggs, the shopkeeper.
  → question back
- r2 lady-claudeworth: Walk to the general store.
  → walk
- r2 lady-claudeworth: Start a conversation with Mr Briggs, opening with: "Good morning, Mr Briggs. I am Lady Claudeworth, newly come to the manor. I want plain household goods, and I…
  → converse
- r2 lady-claudeworth: Walk back to the manor — to the front yard.
  → travel
- r2 mr-fenwick: Walk to The Crown public house and find Turner the publican.
  → walk
- r2 mr-fenwick: Call out to Mr Turner at the door, since the house is not yet open: "Turner! Mr Turner! Fenwick, Lord Claudeworth's man — I'd have a word with you, if you'll op…
  → say
- r2 mr-fenwick: Start a conversation with Turner.
  → question back
- r2 mr-fenwick: Start a conversation with Turner, opening: "Turner, I'll not keep you — I'm after a cook. Is there a woman in the village wanting a cook's place, or one you'd p…
  → converse
- r2 mr-fenwick: Walk to the baker's shop and find Pocock the baker.
  → walk
- r2 mr-fenwick: Start a conversation with Pocock, opening: "Mr Pocock — Fenwick, Lord Claudeworth's man. My lady bids me find a cook, and quickly. Have you a woman in mind want…
  → nothing; 1 refused
- r2 mr-fenwick: Ask Pocock plainly: "Mr Pocock — Fenwick, Lord Claudeworth's man. My lady bids me find a cook, and quickly. Have you a woman in mind wanting a place? I only wan…
  → nothing; 1 refused
- r2 mr-fenwick: Wait at the baker's counter a moment, then take up the question with Pocock once I can speak.
  → pass
- r2 briggs: I'll have a look at the ledger and square the morning's takings while the shop's quiet.
  → spend-time
- r2 turner: I'll finish what I started — take the rag to the taproom tables and get the room fit before eleven.
  → spend-time
- r2 pocock: Mr Fenwick is waiting at my counter — a London butler, by the look of him, and from the manor. I straighten my apron and nod to him. | "Mr Fenwick. What can I d…
  → converse
- r2 pocock: Fenwick is gone and I've let myself say more than I'm wont to say. Still, a household up at the manor buying bread of a morning would be worth a good deal. I go…
  → spend-time
- r3 lord-claudeworth: I'll step inside properly and have a look round the office while I wait for Pugh. | Look at the architect's office.
  → look
- r3 lord-claudeworth: Wait for Pugh to arrive, and call out again if I hear nothing. | Say "Pugh? Lord Claudeworth! I've come about building — plans for the house!"
  → call
- r3 lord-claudeworth: Wait in the office for Pugh.
  → pass
- r3 lady-claudeworth: Carry the basket of goods into the kitchen and put the flour, oatmeal, tea, salt, soap and candles away in the larder and kitchen, then look over the larder to …
  → question back
- r3 lady-claudeworth: Carry the basket of goods into the kitchen.
  → walk
- r3 lady-claudeworth: Put the flour, oatmeal, tea, salt, soap and candles away in the larder and kitchen.
  → question back
- r3 lady-claudeworth: Put the flour, oatmeal, tea and salt away in the larder.
  → walk
- r3 lady-claudeworth: Set the flour, oatmeal, tea and salt on the larder shelves, then take the soap and candles to the kitchen dresser.
  → question back
- r3 lady-claudeworth: Set the flour, oatmeal, tea and salt on the larder shelves.
  → put-in; rest not done
- r3 lady-claudeworth: Put the oatmeal, tea and salt on the larder shelves.
  → put-in
- r3 lady-claudeworth: Put the tea on the larder shelves.
  → put-in
- r3 lady-claudeworth: Put the good kitchen salt on the larder shelves.
  → put-in
- r3 lady-claudeworth: Carry the soap and candles to the kitchen dresser.
  → walk
- r3 lady-claudeworth: Put the soap on the kitchen dresser.
  → put-in
- r3 lady-claudeworth: Put the candles on the kitchen dresser.
  → put-in
- r3 lady-claudeworth: Look over the larder closely to see what is in it before the cook comes.
  → walk
- r3 lady-claudeworth: Open the meat safe and look at what it holds.
  → open
- r3 lady-claudeworth: Wait in the kitchen until the cook Lavinia Gates arrives, keeping an eye on Fenwick's return.
  → walk
- r3 lady-claudeworth: Wait in the kitchen until the cook arrives at half past ten.
  → pass
- r3 mr-fenwick: I've a name in hand and a promise to keep — I'll send for Lavinia Gates of Ely now, before another minute slips, that she's at the house by half past ten as I t…
  → nothing; 1 refused
- r3 mr-fenwick: She's already sent for — very good, nothing more to do there. I'll thank Mr Pocock for the name and be off back up to the house to see the kitchen fit for her l…
  → question back
- r3 mr-fenwick: Say "Mr Pocock, I'm obliged to you — Lavinia Gates is sent for, and she'll be at the house by half past ten. If she's the cook you say, there's a weekly bread o…
  → say
- r3 mr-fenwick: Now back up to the house — I'll walk to the kitchen and set it to rights before her ladyship or the new cook sets eyes on it.
  → walk
- r3 mr-fenwick: The general store — not where I meant to go, but no matter; Briggs is here and I'd a mind to see what her ladyship bought this morning, that I know what's in my…
  → question back
- r3 mr-fenwick: Say "Mr Briggs — Fenwick, Lord Claudeworth's man. Her ladyship was in this morning for flour, candles, soap and the like, and I'm the one who'll be carrying it …
  → nothing; 1 refused
- r3 mr-fenwick: No matter — I'll not stand on ceremony. I'll walk up to the house and set the kitchen to rights before anyone comes.
  → travel
- r3 briggs: I'll step out onto the village green and see who's about — a bit of news to trade, and I want to hear how Fenwick got on at the baker's.
  → walk
- r3 briggs: A fine morning and not a soul about — well, the shops will be stirring soon enough. I'll call in at the post office and see what Mrs Bell has to say about the d…
  → walk
- r3 briggs: Morning, Mrs Bell! Bitter sort of damp in the air, isn't it — enough to set a man thinking of his fire. And how's the post this morning? I hear there's grand do…
  → converse
- r3 briggs: Now then — that letter to my niece won't write itself. I'll sit me down here at Mrs Bell's counter with the pen and ink and get it off to her this morning.
  → spend-time
- r3 mrs-bell: Let Briggs finish his letter in peace; I'll not stand over him. I attend to the counter and count the stamp-book and the postal-stationery stock, entering every…
  → spend-time
- r3 pocock: I'll take my slate with the manor's bread price on it and walk over to the house to see Mr Fenwick about a weekly order. | Say "The shop can bide a quarter of a…
  → say; rest not done
- r3 pocock: Walk to the front yard of Claudeworth Manor.
  → travel
- r3 pugh: Walk down to the architect's office and open the door to Lord Claudeworth, saying "My lord — I beg your pardon, I was at my breakfast. Come in, come in."
  → question back
- r3 pugh: Walk down to the architect's office.
  → walk
- r3 pugh: Say "My lord — I beg your pardon, I was at my breakfast. Come in, come in. Sit yourself down."
  → say
- r3 pugh: Start a conversation with Lord Claudeworth, opening with "Now then, my lord — you spoke of plans for the house. What is it you have in mind?"
  → converse
- r3 pugh: Set my board out and spend the morning drawing the plans — the great hall first, then the kitchen — at medium size, each with a wide door between them.
  → nothing; 1 refused
- r3 pugh: Draw the plans again: the great hall joined to the existing kitchen (back-room side), and the new kitchen joined to the great hall.
  → draw-plans
- r3 pugh: Say "There, my lord — the hall and the kitchen drawn, and both in your hand. £650 apiece the firm's price. Come Thursday at ten and we'll commission the hall fi…
  → nothing; 1 refused
- r3 pugh: Show the plans to Lord Claudeworth.
  → show-plans; rest not done
- r3 pugh: Show the plans for the kitchen to Lord Claudeworth.
  → show-plans
- r3 pugh: Say "There, my lord — the hall and the kitchen drawn, and both in your hand. £650 apiece is the firm's price. Come Thursday at ten and we'll commission the hall…
  → nothing; 1 refused
- r3 pugh: Wait, receiving Lord Claudeworth's reply.
  → pass
