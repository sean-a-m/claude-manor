# Plain interface run report: test-runs/plain-chain-play2-20261113-152307

| metric | value |
|---|---|
| rounds | 3 |
| turns | 15 |
| messages | 35 |
| messages-with-action | 29 |
| messages-per-turn | 2.33 |
| accepted-actions | 37 |
| interpreter-calls | 35 |
| interpreter-calls-per-accepted-action | 0.95 |
| rejections | 5 |
| questions-back | 2 |
| rest-not-done | 2 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0092, interpreter $0.0153, other $0.0175, total $0.0420

**Actions by tool:** converse 6, find 2, find-person 1, look 2, pass 3, spend-time 5, travel 7, walk 11

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| hobbs | 2 | 2 | 0 |
| lady-claudeworth | 8 | 7 | 0 |
| lord-claudeworth | 6 | 5 | 0 |
| mr-fenwick | 12 | 8 | 2 |
| pocock | 1 | 1 | 0 |
| pugh | 2 | 2 | 0 |
| rudge | 4 | 4 | 0 |

## Messages

- r1 lord-claudeworth: Morning already, and a week of it gone with nothing to show but dust in my hair. No more poking at plaster — today I want plans on paper and the house set in mo…
  → travel
- r1 lady-claudeworth: The kitchen is cold and greasy and Fenwick is doing everything badly, and I have decided the first thing must be a cook. I shall walk down to the village and se…
  → travel
- r1 mr-fenwick: The range is cold and the family will want breakfast. I'll light the kitchen range and set the kettle on it. | Light the kitchen range and put the kettle on to …
  → spend-time
- r2 lord-claudeworth: I look about the green and say to my wife: "There's the architect's office straight across the way, and it's open. Let's have Pugh at it before I lose my nerve …
  → converse
- r2 lord-claudeworth: "Rudge is just across the green — I'll step to his cottage first and have him come up, then we'll go in to Pugh." I walk over to the chimney sweep's cottage to …
  → walk
- r2 lord-claudeworth: "Rudge, good morning to you. Lord Claudeworth — we've come into the old farmhouse by the green, and every chimney in it smokes. I want the lot swept out before …
  → nothing; 1 refused
- r2 lord-claudeworth: I spend the rest of this half hour going over the chimney work with Rudge face to face and settling it — the price, and which chimneys first.
  → spend-time
- r2 lady-claudeworth: Walk into the architect's office and find Pugh.
  → walk, find-person
- r2 lady-claudeworth: Wait in the office for Pugh to open at nine — my husband has gone to the sweep anyway, so I may as well be here when the office opens. I'll wait until 09:00. | …
  → walk
- r2 lady-claudeworth: Start a conversation with Pugh: "Mr Pugh, good morning. My husband the baron and I would have a plain parlour built at the manor, and after it a kitchen that dr…
  → converse
- r2 lady-claudeworth: Walk to the architect's office and wait there until it opens at nine.
  → walk, pass
- r2 mr-fenwick: I'll look to the kitchen first — with his lordship and her ladyship's breakfast to think of. Let me check what's in the larder and the scullery, then set about …
  → walk, look
- r2 mr-fenwick: The larder's nearly bare — half a loaf, a bit of cheese, tea and sugar, and not an egg to bless it with. That won't do for a baron and his lady. I'll take what'…
  → find; 1 refused
- r2 mr-fenwick: I have the loaf. Let me take a good piece of the cheese for the breakfast, then I'll be off to the village. | Take the piece of cheese from the larder shelves, …
  → nothing; 1 refused; rest not done
- r2 mr-fenwick: The cheese is there on the shelf before me; I needn't hunt for it with a lookup. I'll simply take it in hand, and then make for the village. | Walk to the larde…
  → question back
- r2 mr-fenwick: Never mind the cheese — I've the loaf, and I mean to buy proper provisions in the village, not scrape together a beggar's breakfast from the shelf. I'll go now …
  → walk, travel
- r2 rudge: Say to Lord Claudeworth: "Now then, my lord — before we fix on a price, tell me plain how many chimneys she's got, and which of 'em you reckon the worst. A farm…
  → converse
- r2 rudge: Take my equipment from the cupboard, then walk up to Claudeworth Manor with it.
  → find, travel
- r2 pugh: Walk to the architect's office and set my reference books to hand for the nine o'clock — then wait there for Lady Claudeworth.
  → walk, pass
- r3 lord-claudeworth: Walk up to the house and find Rudge, then watch him start on the kitchen range and parlour hearth — and lend a hand where I can.
  → travel
- r3 lady-claudeworth: Start a conversation with Pugh: "Mr Pugh, good morning. I've walked over as I said, and my lord is coming with his word on the money. Now, plainly: the parlour …
  → converse
- r3 lady-claudeworth: Walk back to the house — front-yard — and find my lord to tell him Pugh is coming at half past nine for the flue and the footings, and to hear how Rudge took th…
  → nothing; 1 refused; rest not done
- r3 lady-claudeworth: Travel to the house — front-yard.
  → travel
- r3 mr-fenwick: I'll find the baker and see about bread for the household — the loaf I have is stale as stone. Walk into the baker's shop and start a conversation with Pocock.
  → walk
- r3 mr-fenwick: Pocock's shop smells of proper bread — a small mercy. I'll step up to the counter and start a conversation. | "Good morning, Mr Pocock. Fenwick, butler at Claud…
  → converse
- r3 mr-fenwick: That's bread settled and the boy will have it up by eleven. Next the meat. I'll walk over to the butcher's shop and have a word with Hobbs.
  → walk
- r3 mr-fenwick: Good, Hobbs is at his counter. I'll start a conversation with him. | "Morning, Mr Hobbs. Fenwick, butler at the manor house by the footings — we've come into it…
  → nothing; 1 refused
- r3 mr-fenwick: I've done my talking for this turn, then — I'll ask Hobbs straight out for his prices on a joint and a bit of boiling beef.
  → question back
- r3 mr-fenwick: I'll simply wait a moment at Hobbs's counter, letting on I'm considering the joints, until I can put my question to him properly.
  → pass
- r3 hobbs: "Mr Fenwick, is it? From the manor. Step up to the counter, sir, step up — I've no time to waste and neither have you, I'll be bound." | I plant both hands on t…
  → converse
- r3 hobbs: Mr Fenwick has his meat and has taken his leave. I'll turn to the day book and enter the morning's sale neat and square — leg of mutton 2s 6d, bacon 3s, sausage…
  → spend-time
- r3 rudge: Right — I'm up at the house with the rods, so let's be at it. Walk through the entrance passage into the kitchen and have a look at the kitchen range flue befor…
  → walk, walk
- r3 rudge: Look over the kitchen range and its flue closely, then get the cloths and sacks down and start sweeping the kitchen range flue for the next half hour.
  → look, spend-time
- r3 pocock: The morning's baking is done and the manor order is out of my hands; I'll put the shop to rights and see to the day's trade. | Look over the bakehouse and shop,…
  → spend-time
- r3 pugh: I'll walk to the manor to survey the ground — front yard, passage, footings and flue — as I told her ladyship.
  → travel
