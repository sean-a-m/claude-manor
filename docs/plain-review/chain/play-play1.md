# Plain interface run report: test-runs/plain-chain-play1-20261113-150553

| metric | value |
|---|---|
| rounds | 3 |
| turns | 13 |
| messages | 31 |
| messages-with-action | 29 |
| messages-per-turn | 2.38 |
| accepted-actions | 44 |
| interpreter-calls | 31 |
| interpreter-calls-per-accepted-action | 0.70 |
| rejections | 3 |
| questions-back | 0 |
| rest-not-done | 0 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0119, interpreter $0.0141, other $0.0155, total $0.0415

**Actions by tool:** converse 4, find 1, find-person 1, look 1, pass 4, put-down 1, say 3, spend-time 6, take 1, travel 3, walk 19

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| briggs | 4 | 3 | 0 |
| hobbs | 1 | 1 | 0 |
| lady-claudeworth | 8 | 8 | 0 |
| lord-claudeworth | 12 | 11 | 0 |
| mr-fenwick | 2 | 2 | 0 |
| pocock | 1 | 1 | 0 |
| pugh | 3 | 3 | 0 |

## Messages

- r1 lord-claudeworth: Walk to the front yard, and if Fenwick is about the house, find him and take him along — I want him with me to keep the accounts straight.
  → walk, find-person
- r1 lord-claudeworth: Walk to the kitchen to collect Fenwick, then go with him to the architect's office in the village.
  → walk
- r1 lord-claudeworth: Say to Lady Claudeworth: "My dear, I'm off into the village to see Pugh the architect about plans. Fenwick, fetch the ledger and come with me — we'll want to kn…
  → say
- r1 lord-claudeworth: Take the ledger from the parlour table if it's still there — otherwise ask Fenwick whether he has it — then walk with Fenwick down the lane to the village green…
  → walk
- r1 lord-claudeworth: Take the household ledger from the parlour table, then go back to the kitchen for Fenwick and walk with him down to the village and the architect's office.
  → take, walk, travel
- r1 lady-claudeworth: The kitchen is cold and greasy and there is no one here but Fenwick, who has been run off his feet. I'll not have the village see the house in this state. I loo…
  → look
- r1 lady-claudeworth: I'll step into the larder to see what there is to eat.
  → walk
- r1 lady-claudeworth: Nearly bare — a little tea, sugar, half a loaf and a piece of cheese. That will not feed the house past breakfast, and Fenwick's cooking is poor besides. I'll g…
  → walk, converse
- r1 lady-claudeworth: Fenwick has already sent for the cook-general, so that is one worry off my mind. Now the leather of my purse and the larder both need seeing to; I'll take a bas…
  → find, travel
- r1 mr-fenwick: I'll go to the larder and mark down what's wanted, then set the range to rights. Let me start with the larder. | Go to the larder and look over every shelf, mak…
  → walk, spend-time
- r2 lord-claudeworth: Walk to the architect's office with Lady Claudeworth and greet Pugh: "Pugh! Good morning. I've come about plans — I mean to make this farmhouse a manor, and I w…
  → walk
- r2 lord-claudeworth: The office is shut and Pugh hasn't come down yet. I'll ask Lady Claudeworth to wait a moment; we'll knock at the architect's lodgings to see if he's about.
  → walk
- r2 lord-claudeworth: Say to Pugh: "Pugh — my lord, forgive the hour. I couldn't wait for nine o'clock. My wife and I want this farmhouse made a manor, and I'd have your judgement on…
  → converse
- r2 lord-claudeworth: It's only just gone half past eight and Pugh won't open till nine. I'll say to Lady Claudeworth by the green that we'll bide half an hour — and use it. I'll wal…
  → walk, say, walk
- r2 lord-claudeworth: Say to Briggs: "Morning, Briggs! We've a house half bare and a cold snap coming, so I want the ledger groaning. Candles — a good dozen, and not the tallow that …
  → nothing; 1 refused
- r2 lord-claudeworth: We'll come back to Briggs in a moment — no matter. I'll wait on the green until Pugh opens at nine, and bid my wife to bide with me.
  → walk, pass
- r2 lady-claudeworth: Walk to the general store to see Briggs about the larder.
  → walk
- r2 lady-claudeworth: Start a conversation with Mr Briggs: "Good day, Mr Briggs. Our larder is nearly bare and there's a cook coming at ten — I want the makings of a proper plain din…
  → converse
- r2 lady-claudeworth: Walk back to the house to the kitchen before half past nine, and check on Fenwick's larder list there.
  → travel
- r2 mr-fenwick: I take the larder list to the kitchen, set it on the dresser, and turn to the sulking range — raking out the ashes and coaxing the fire up properly before ten.
  → walk, put-down, spend-time
- r2 briggs: The order's on its way and Lady Claudeworth's custom is a fine thing to have — now I'll pass the word to the trades as I promised. I'll step across the green to…
  → walk, say
- r2 briggs: I'll give Hobbs a moment to take that in, then carry the same word to Pocock at the baker's. | Walk to the baker's shop and say to Pocock: "Morning, Pocock! Wor…
  → walk; 1 refused
- r2 briggs: Well — the words wouldn't come out right the once, but I'll not leave Pocock in the dark. Let me get the greeting out properly. | Say to Pocock: "Morning, Pococ…
  → nothing; 1 refused
- r2 briggs: I've said my piece this turn already, so I'll let Pocock be and mind my own trade. I'll spend the while setting the shop to rights and keeping an eye on the gre…
  → walk, spend-time
- r2 pocock: I'll take stock of the bakehouse and the shop before the day gets away from me — check what's left on the counter and what flour and yeast I have laid by.
  → spend-time
- r2 pugh: I'll go down to the office, lay out the survey book and the price list on the desk, and be ready at nine for Lord and Lady Claudeworth. | (Then, when they come,…
  → walk, spend-time
- r2 hobbs: Briggs's news is worth the hearing, but I'll not have the great house think the butcher's shop waits on a cook's convenience. I'll have my best ready before ten…
  → spend-time
- r3 lord-claudeworth: Walk to the architect's office and wait for Pugh there, and if Lady Claudeworth is not yet there, send word by the office boy — no, simply call at the office an…
  → walk, pass
- r3 lady-claudeworth: I'll wait here in the front yard for the delivery and the cook — there's little sense going back inside only to come out again.
  → pass
- r3 pugh: Good morning, my lord — punctual to the minute, as I'd expect of a soldier. Her ladyship not with you yet?
  → converse
- r3 pugh: I'll wait at the office for her ladyship, with the survey book and price list ready on the desk.
  → pass
