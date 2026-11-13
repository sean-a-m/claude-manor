# Plain interface run report: test-runs/plain-refuse-p5-20261113-152523

| metric | value |
|---|---|
| rounds | 4 |
| turns | 18 |
| messages | 70 |
| messages-with-action | 51 |
| messages-per-turn | 3.89 |
| accepted-actions | 51 |
| interpreter-calls | 70 |
| interpreter-calls-per-accepted-action | 1.37 |
| rejections | 5 |
| questions-back | 14 |
| rest-not-done | 0 |
| own-mistakes | 0 |
| forfeits | 1 |

**Cost:** characters $0.0140, interpreter $0.0237, other $0.0195, total $0.0572

**Actions by tool:** converse 7, find-person 1, look 1, open 1, pass 3, put-down 2, put-in 4, say 3, spend-time 8, travel 6, walk 15

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| briggs | 3 | 2 | 0 |
| hobbs | 3 | 3 | 0 |
| lady-claudeworth | 19 | 14 | 3 |
| lord-claudeworth | 15 | 12 | 3 |
| mr-fenwick | 26 | 17 | 7 |
| pugh | 4 | 3 | 1 |

## Messages

- r1 lord-claudeworth: Good morning, my dear. I'm off down to the village to find Pugh and get him started on plans for the house — I can't bear another week in four rooms with the ch…
  → travel
- r1 lady-claudeworth: The state of this kitchen is a disgrace, and Fenwick is doing his best at work no butler should be put to. I'll go down to the village and find a cook — but fir…
  → question back
- r1 lady-claudeworth: Say to Fenwick: "Good morning, Mr Fenwick. Before we go any further this morning, tell me plainly what there is in the larder. I mean to know exactly what we ca…
  → converse
- r1 lady-claudeworth: The business with Fenwick is settled for the morning. I'll walk down to the village myself now — the green is half an hour off — and call at the general store t…
  → travel
- r1 mr-fenwick: I'll get the kitchen fire drawing and set the kettle on before I go out — his lordship shall have something hot at least. Let me look at the range first. | Look…
  → look
- r1 mr-fenwick: The flue's half choked and the oven door warped — no wonder it smokes. I'll rake out the grate, lay and light the fire, and set the kettle on it. If it draws ba…
  → spend-time
- r2 lord-claudeworth: Lady Claudeworth and I are on the green together. I'll ask her where she means to begin this morning — I have a mind to walk into Pugh's office the moment it op…
  → converse
- r2 lord-claudeworth: Walk to the architect's office; I mean to be at Pugh's door as it opens.
  → walk
- r2 lord-claudeworth: Wait at the office door until it opens at nine — my wife warned me not to wait about, but Pugh's door is worth a minute's patience.
  → pass
- r2 lady-claudeworth: Walk to the general store; I mean to see what the shopkeeper can supply and ask after a cook.
  → walk
- r2 lady-claudeworth: Start a conversation with Mr Briggs: "Good morning, Mr Briggs. Fenwick will be down presently on my errand, but I'll speak to you myself. Show me plain househol…
  → converse
- r2 lady-claudeworth: Walk to the butchers-shop; I mean to see about roasting meat for his lordship's dinner.
  → walk
- r2 lady-claudeworth: Start a conversation with Mr Hobbs: "Good morning, Mr Hobbs. Fenwick is out on my errand and will likely call for meat, but I'll order it myself while I'm here.…
  → nothing; 1 refused
- r2 lady-claudeworth: Say to Mr Hobbs: "Good morning, Mr Hobbs. Fenwick is out on my errand and will likely call for meat, but I'll order it myself while I'm here. What have you that…
  → say
- r2 lady-claudeworth: Wait at the butcher's counter to hear Mr Hobbs's answer.
  → pass
- r2 mr-fenwick: I'll step out to the village and lay in the provisions my lady asked for — first stop, the butcher's. | Walk to the village green.
  → travel
- r2 hobbs: I'll answer her straight — I'm not one to be coy about my meat or my prices. | Say 'Good morning to you, my lady. Now you've come to the right shop and no mista…
  → converse
- r2 hobbs: I'll write the sale in my day book while it's fresh — every penny entered, the way I like it.
  → spend-time
- r2 briggs: Send for Selina Venn the cook, about the place at the manor.
  → nothing; 1 refused
- r2 briggs: Right — she's already sent for; she'll be at the yard by half past ten. I'll turn to the shop. Sweep out the shop and set the counter to rights for half an hour…
  → spend-time
- r3 lord-claudeworth: I look about the office for Pugh, calling out warmly: "Mr Pugh? Claudeworth — come to put you to work at last!"
  → find-person
- r3 lord-claudeworth: Walk to the architect's lodgings to find Pugh.
  → walk
- r3 lord-claudeworth: Say "Mr Pugh — Claudeworth. Forgive me for climbing up to you before you'd your coat off, but I've a house half burnt down and a title to fit it to, and I'd soo…
  → converse
- r3 lord-claudeworth: Walk down with Pugh to the architect's office.
  → walk
- r3 lord-claudeworth: Wait in the office for Pugh to come down and set out his books and price list.
  → pass
- r3 lady-claudeworth: I'll carry this meat home to the kitchen before it spoils in my arms. | Walk to the front-yard.
  → nothing; 1 refused
- r3 lady-claudeworth: Travel home to the house; I mean to carry this meat straight into the kitchen.
  → travel
- r3 mr-fenwick: Walk to the general store to lay in the bread, butter, tea and greens.
  → walk
- r3 mr-fenwick: Start a conversation with Mr Briggs. | Say "Good morning, Mr Briggs. Mr Fenwick, of Claudeworth Manor — you'll have had my lady's order earlier, soap and brush …
  → converse
- r3 mr-fenwick: Walk back to the front yard, meaning to be there for Selina Venn at half past ten.
  → travel
- r3 hobbs: I'll stay at the counter and keep an eye out for Fenwick — I mean to be ready for him when he comes for the household's meat, and the morning's stock wants turn…
  → spend-time
- r3 briggs: I'll open up my ledger and finally make a proper start on the day's accounts — marking down Lady Claudeworth's soap and brush and pans, and Mr Fenwick's groceri…
  → spend-time
- r3 pugh: Let me go down to the office and set out my books and the price list before his lordship.
  → question back
- r3 pugh: Walk down to the architect's office.
  → walk
- r3 pugh: Set out my reference books and the price list on the desk for his lordship.
  → spend-time
- r4 lord-claudeworth: "Mr Pugh — the books are out and so am I. Show me the price list, and read it to me plain: what does a small room cost, and what a large one? I'll not have you …
  → converse
- r4 lord-claudeworth: I'll wait for Pugh to write out the figures, then take my leave.
  → question back
- r4 lord-claudeworth: I'll take my leave of Pugh and walk back to the house to find Lady Claudeworth; I mean to tell her the figures I have.
  → question back
- r4 lord-claudeworth: I say to Pugh: "Good day to you, Mr Pugh — I'll have those figures in my pocket and her ladyship at your door by ten tomorrow." Then I'll walk back to the house…
  → question back
- r4 lord-claudeworth: I say to Pugh: "Good day to you, Mr Pugh — I'll have those figures in my pocket and her ladyship at your door by ten tomorrow."
  → say
- r4 lord-claudeworth: Now I walk to the house to find Lady Claudeworth.
  → travel
- r4 lady-claudeworth: I'll go into the house with the mutton and see the kitchen and larder before Fenwick and the cook come. | Walk to the kitchen.
  → walk
- r4 lady-claudeworth: Set the mutton and bacon down on the kitchen table, and look into the larder to see exactly what's there for myself. | Look at the larder.
  → question back
- r4 lady-claudeworth: Set the leg of mutton and the bacon down on the kitchen table.
  → question back
- r4 lady-claudeworth: Set the leg of mutton down on the kitchen table.
  → put-down
- r4 lady-claudeworth: Set the bacon rashers down on the kitchen table beside the mutton.
  → put-down
- r4 lady-claudeworth: Go through into the larder and look it over.
  → walk
- r4 lady-claudeworth: Go back into the kitchen and set about scrubbing it down with the soft soap and scouring brush — the floor swept, the table and dresser scoured, so a cook can w…
  → walk
- r4 lady-claudeworth: Scrub the kitchen down with the soft soap and scouring brush — sweep the floor, scour the table and dresser — for the next half hour.
  → spend-time
- r4 mr-fenwick: Stand at the front door with my parcels and call to his lordship in the yard that his breakfast is laid in and the kitchen fire drawing.
  → say
- r4 mr-fenwick: Take the parcels through to the kitchen and put them away in the larder.
  → question back
- r4 mr-fenwick: Walk to the kitchen.
  → walk
- r4 mr-fenwick: Set the parcels on the kitchen table and put the bacon, butter, eggs and greens away in the larder, leaving out the loaf and a little butter.
  → question back
- r4 mr-fenwick: Put the bacon, butter, eggs and greens away in the larder, keeping out the loaf and a little butter.
  → question back
- r4 mr-fenwick: Carry the bacon and the greens through to the larder and put them away there.
  → question back
- r4 mr-fenwick: Walk to the larder with the bacon and greens.
  → walk
- r4 mr-fenwick: Put the bacon in the meat safe.
  → open
- r4 mr-fenwick: Put the bacon in the meat safe.
  → put-in
- r4 mr-fenwick: Put the cabbages and leeks on the larder shelves.
  → put-in
- r4 mr-fenwick: Return to the kitchen with the butter and eggs.
  → walk
- r4 mr-fenwick: Put the butter and eggs in the larder as well, then say: "My lady, the larder's stocked — bacon, greens, butter, eggs and bread in, and the new pans are down. T…
  → question back
- r4 mr-fenwick: Say to Lady Claudeworth: "My lady, the larder's stocked now but for the butter and eggs in my hands — bacon, greens and bread in. The new pans are down, and the…
  → nothing; 1 refused
- r4 mr-fenwick: Put the butter away in the larder.
  → walk
- r4 mr-fenwick: Put the butter on the larder shelves.
  → put-in
- r4 mr-fenwick: Put the eggs on the larder shelves.
  → put-in
- r4 mr-fenwick: Return to the kitchen to speak to her ladyship.
  → walk
- r4 mr-fenwick: Say to Lady Claudeworth: "My lady, the larder's stocked — bacon and greens in the safe and on the shelf, butter and eggs with them, and the loaf in hand. The ne…
  → nothing; 1 refused
- r4 mr-fenwick: Wait at the kitchen table until half past ten, then go out to the front yard to meet Selina Venn.
  → question back
- r4 mr-fenwick: Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn.
  → question back
- r4 pugh: I'll set the figures in writing for his lordship before anything else — the price list copied out fair, and a line for the kitchen-and-room-above commission, so…
  → spend-time
