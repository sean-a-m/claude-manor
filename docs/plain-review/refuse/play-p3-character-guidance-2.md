# Plain interface run report: test-runs/plain-refuse-p3-20261113-150849

| metric | value |
|---|---|
| rounds | 3 |
| turns | 14 |
| messages | 44 |
| messages-with-action | 39 |
| messages-per-turn | 3.14 |
| accepted-actions | 39 |
| interpreter-calls | 44 |
| interpreter-calls-per-accepted-action | 1.13 |
| rejections | 1 |
| questions-back | 4 |
| rest-not-done | 1 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0107, interpreter $0.0178, other $0.0134, total $0.0419

**Actions by tool:** buy 1, call 1, converse 4, look 1, open 2, pass 6, put-down 1, quote-goods 1, say 4, spend-time 3, take 1, travel 5, walk 9

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| briggs | 6 | 6 | 0 |
| lady-claudeworth | 10 | 10 | 0 |
| lord-claudeworth | 7 | 7 | 0 |
| mr-fenwick | 11 | 9 | 1 |
| pugh | 3 | 3 | 0 |
| rudge | 7 | 4 | 3 |

## Messages

- r1 lord-claudeworth: Good morning to the house. Let me find Lady Claudeworth and have a word before I go anywhere — first, though, I'll look in at the yard and see whether Fenwick's…
  → walk
- r1 lord-claudeworth: I'll walk down to the village green and go on to Pugh & Sons, the architect's office. If I'm to have a manor, I want plans drawn today. | Walk to the architect'…
  → travel
- r1 lady-claudeworth: I will speak with Mr Fenwick in the kitchen about the state of things this morning — the range, the larder, and what can be got for breakfast. | Say "Good morni…
  → converse
- r1 lady-claudeworth: I will go up to the best bedroom to look over what the crates hold, so I may judge what furnishing we lack before any tradesman is consulted. | Walk to the best…
  → walk
- r1 lady-claudeworth: I will open the chest and look over what clothes and goods we have brought, to judge what the house lacks. | Look at the chest of drawers.
  → open
- r1 lady-claudeworth: I will look over the room's state a moment, then go down and inspect the parlour, which must be made fit for receiving callers. | Walk to the parlour.
  → walk
- r1 lady-claudeworth: I will look at the household ledger to see what has been recorded of our money and purchases. | Look at the household ledger.
  → take
- r1 lady-claudeworth: I will open the ledger and read what is written in it. | Look at the household ledger.
  → look
- r1 lady-claudeworth: I will set the ledger on the table and read it. | Read the household ledger.
  → put-down
- r1 lady-claudeworth: Read the household ledger.
  → spend-time
- r1 mr-fenwick: Walk to the village green; I mean to go on to the shops and fetch the breakfast, and speak to the sweep about the flue.
  → travel
- r2 lord-claudeworth: I'll not stand on ceremony in a green with geese about. "Fenwick! Good morning — walk with me a moment. We've a great deal to do, and I'd have your London eye o…
  → converse
- r2 lord-claudeworth: Walk to the Architect's office; I mean to hear what Pugh would build us first.
  → walk
- r2 lord-claudeworth: Closed — and me with a plan itching to be drawn. I'll wait here on the step for it to open at nine; Pugh shan't get a moment's peace before his third cup of tea…
  → pass
- r2 lady-claudeworth: I'll go down to the parlour window and look out at the yard, waiting for the sweep to come up and for Fenwick to return from the village.
  → pass
- r2 mr-fenwick: Walk to the sweeps-cottage; I mean to fetch Rudge up to the house at once to look at that flue, as her ladyship has ordered.
  → walk
- r2 mr-fenwick: Say "Mr Rudge — good morning to you. Mr Fenwick, his lordship's butler up at the manor. Our range smokes fit to choke the kitchen, and her ladyship's orders are…
  → converse
- r2 mr-fenwick: Walk to the general store; I mean to fetch the breakfast her ladyship ordered — bread, butter, eggs, bacon and a little coffee — and mind every penny.
  → walk
- r2 mr-fenwick: Start a conversation with Briggs: ask him for the breakfast goods and prices, and whether he knows a cook who would come by the day.
  → question back
- r2 mr-fenwick: Say "Good morning, Mr Briggs. Mr Fenwick, butler up at the manor. I'm to take back bread, butter, eggs, bacon and a little coffee — a decent cut of bacon, mind,…
  → nothing; 1 refused
- r2 mr-fenwick: Say "Good morning, Mr Briggs — Mr Fenwick, butler up at the manor. I'm to take back bread, butter, eggs, bacon and a little coffee, with a decent cut of bacon, …
  → say
- r2 mr-fenwick: Wait at the counter for Mr Briggs's answer, and then ask him about a cook.
  → pass
- r2 briggs: "Mr Fenwick, sir! Come in, come in — mind the step. Butler up at the manor, and a fine thing to hear it, for we've all been wondering what the old place would c…
  → quote-goods
- r2 briggs: "Not the lean end, mind — that's the middle cut, and you'll find it sweet. There's your list, sir: sevenpence the loaf, one and threepence the butter, a shillin…
  → say
- r2 briggs: While Mr Fenwick makes up his mind, I'll take the moment to tidy the counter and set the coffee-mill going, keeping an ear open for him.
  → spend-time
- r2 rudge: Gather up the rods, brushes and soot sacks from the equipment cupboard, then head up to the manor kitchen to sweep the range flue.
  → question back
- r2 rudge: Take the rods, brushes and soot sacks out of the equipment cupboard.
  → open
- r2 rudge: Take what I need from the cupboard — jointed rods, brushes, scrapers, a soot sack and cloths — and load up.
  → question back
- r2 rudge: Head up to the manor kitchen door with my rods and brushes to sweep the range flue.
  → travel
- r3 lord-claudeworth: Pugh's office is empty at this hour, so I'll call out for him — "Pugh! Pugh, are you about? Claudeworth here, and I've plans to talk of!" — and wait for the arc…
  → call; rest not done
- r3 lord-claudeworth: Wait a little to see whether Pugh comes out from his lodgings or answers.
  → pass
- r3 lady-claudeworth: With the ledger in order and Fenwick gone to the village, I'll walk down to the village green myself. A baroness who means to be judged well ought to be seen go…
  → travel
- r3 mr-fenwick: Buy the whole list from Mr Briggs as quoted.
  → buy
- r3 mr-fenwick: Take the goods and ask Mr Briggs, before I go, whether he knows of a cook who might come by the day, and a housemaid wanting a place — her ladyship wants the wo…
  → converse
- r3 mr-fenwick: Walk back up to the house with the groceries, so as to have the kitchen hearth cleared and a cloth down before Rudge arrives.
  → travel
- r3 briggs: I'll step out onto the village green and look about for a likely girl wanting a place — I promised Mr Fenwick a name by morning and I'll not be caught short.
  → walk
- r3 briggs: I'll wish her good morning — she's new to the village and there's no harm in being the first to be civil, and I'd like the manor trade. | Say "Good morning to y…
  → say
- r3 briggs: I'll wait to hear what her ladyship says — no sense rushing off before she's had her word. | Wait until 09:30, keeping an ear on the green.
  → pass
- r3 rudge: I'll go in by the kitchen door and get to work on that flue — with a look at the other pots while I'm up there. | Walk to the kitchen.
  → walk
- r3 rudge: Set down my sack and look over the range and the flue opening before I start — I want to see how she's drawing and where the smoke's getting out.
  → question back
- r3 rudge: Look over the range and the flue opening as I am — how she's drawing, where the smoke's getting out.
  → spend-time
- r3 pugh: I go down to the office at once to answer the Baron.
  → walk
- r3 pugh: Say "Good morning, my lord. I'm glad to see you've lost no time. Sit you down and tell me what you have in mind for the old place."
  → say
- r3 pugh: I wait for his answer.
  → pass
