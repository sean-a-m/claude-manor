# Plain interface run report: test-runs/plain-chain-play3-medium-1794602571646

| metric | value |
|---|---|
| rounds | 3 |
| turns | 10 |
| messages | 37 |
| messages-with-action | 30 |
| messages-per-turn | 3.70 |
| accepted-actions | 44 |
| interpreter-calls | 37 |
| interpreter-calls-per-accepted-action | 0.84 |
| rejections | 7 |
| questions-back | 3 |
| rest-not-done | 0 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0077, interpreter $0.0164, other $0.0113, total $0.0353

**Actions by tool:** consult-references 1, converse 4, draw-plans 2, find 1, find-person 1, look 2, open 1, pass 3, price-list 2, say 2, show-plans 3, spend-time 6, travel 1, walk 15

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| lady-claudeworth | 10 | 10 | 0 |
| lord-claudeworth | 16 | 9 | 3 |
| mr-fenwick | 3 | 3 | 0 |
| pugh | 8 | 8 | 0 |

## Messages

- r1 lord-claudeworth: Walk to the kitchen to find Fenwick and my wife, and say: "Good morning! I'm off to Pugh's this morning — I mean to have plans drawn for proper rooms before the…
  → walk, converse
- r1 lord-claudeworth: Walk from the kitchen through the entrance passage and front yard,, and on to the village green and the architect's office.
  → walk, walk, travel
- r1 lady-claudeworth: See Mary Tilley is not expected till ten, so there is a clear hour and a half. I will go and look over the back room myself, to judge whether it is fit for a co…
  → walk, look
- r1 lady-claudeworth: The back room will serve, but it wants airing and a fire before ten. I will go to the parlour and begin unpacking our own things from the crates. | Walk to the …
  → walk, look
- r1 lady-claudeworth: Where are the crates? I will look for them.
  → find
- r1 lady-claudeworth: Perhaps they are in the lumber room. I will go and see.
  → walk
- r1 lady-claudeworth: Here they are. I will open the packing crates and sort through what is in them, to see what will serve for the parlour and the bedroom.
  → open, spend-time
- r1 mr-fenwick: Fill the copper in the scullery and set it to heat, then scrub the kitchen dresser down, sweep the kitchen floor, and coax the range into a decent fire before t…
  → walk, spend-time
- r2 lord-claudeworth: Walk to the architect's office and go in.
  → walk
- r2 lord-claudeworth: The office is shut — it's before nine. I'll wait on the green for half an hour and then go in.
  → walk, pass
- r2 lady-claudeworth: With Mary Tilley due at ten, I want the back room fit to show her. I go down to the kitchen and say to Mr Fenwick: "Fenwick, I have been among the crates and th…
  → walk; 1 refused
- r2 lady-claudeworth: Mr Fenwick is not in the kitchen. I look for him about the house.
  → find-person
- r2 lady-claudeworth: Walk to the scullery and say to Mr Fenwick: "Fenwick, I have been among the crates and there is a deal to do before ten. Is the back room aired, and the range c…
  → walk, converse
- r2 lady-claudeworth: I go through to the kitchen and set to work on the range — opening the vents, clearing the flue with the poker, and banking it down with small coal as we did in…
  → walk, spend-time
- r2 mr-fenwick: I'll set about the dresser and the back room: open the kitchen windows wide, scrub the dresser down, then go up and air and sweep the back room and lay a fire i…
  → walk, spend-time
- r3 lord-claudeworth: I've been pacing the green like a fool instead of getting in to see the man. In with me — Pugh's office. | Walk to the Architect's office.
  → walk
- r3 lord-claudeworth: I'll greet him bluntly, hand out, and get straight to it — plans for the rooms we most lack. | Start a conversation with Mr Pugh.
  → question back
- r3 lord-claudeworth: Say to Pugh: "Good morning, Mr Pugh — Claudeworth, and no ceremony about it. I've thirty thousand pounds and four rooms down and two up that aren't fit for a ba…
  → converse
- r3 lord-claudeworth: Ask Mr Pugh for the price list, then have him draw the plans — offices first, then the dining room — one room at a time, while I'm standing here. | Ask Mr Pugh …
  → price-list
- r3 lord-claudeworth: Say to Pugh: "Now, a kitchen that will serve a manor — call it a large room, and the scullery and larder beside it medium apiece. But before you draw, tell me t…
  → nothing; 1 refused
- r3 lord-claudeworth: Then I'll let the plans speak first and question them after. Have Pugh draw the kitchen — a large room joined to the kitchen as it stands — while I'm here to ta…
  → question back
- r3 lord-claudeworth: Say to Pugh: "Draw me the kitchen first, then, and make it a large room joined to the kitchen we have — for I'll not have the one we've got pulled down while a …
  → nothing; 1 refused
- r3 lord-claudeworth: I've had my talk with him this turn; I'll simply put the commission to him straight — a large kitchen joined to the kitchen we have — and take the plan when it'…
  → question back
- r3 lord-claudeworth: Say to Pugh: "Then draw me the kitchen, Mr Pugh — a large room, joined by a door to the kitchen we have now. That's the first of the scheme, and I'll take the p…
  → nothing; 1 refused
- r3 lord-claudeworth: I'll say it as a plain order to the man and be done with it — no more conversation this turn. | Say to Pugh: "Draw me a plan for a large kitchen, joined by a do…
  → say
- r3 lord-claudeworth: Say to Pugh: "Well? Have you your pencil out, man? I've given you the room and the door — draw it, and name your price for the building, for I mean to commissio…
  → nothing; 1 refused
- r3 lord-claudeworth: I've said my piece for this half hour; I'll wait for Pugh to take up his pencil. | Wait at the Architect's office.
  → pass
- r3 lady-claudeworth: The range draws at last, and my hands are black to the wrist. I'll make myself decent before Mrs Tilley comes — I won't have her see me sooted like a scullery m…
  → walk, spend-time
- r3 mr-fenwick: Sweep the kitchen floor and scrub the scored table, along with fetching coal for the back room grate — all before ten.
  → spend-time
- r3 pugh: Fetch the reference books and the price list, and set them before Lord Claudeworth on the drawing board.
  → consult-references, price-list
- r3 pugh: Lay the plans out and ask him: "My lord, for a kitchen to serve a house of this size — will a large room serve you, at sixteen hundred pounds and a day's buildi…
  → converse
- r3 pugh: Draw the plan for the large kitchen, joined by a door to the existing kitchen, on a large sheet.
  → draw-plans
- r3 pugh: Show the plan to Lord Claudeworth, then draw the rest of the scheme: scullery, larder, dining room and drawing room, each joined to the rooms they must serve.
  → show-plans; 1 refused
- r3 pugh: Draw the scullery and larder behind the kitchen again, this time joined to the existing kitchen by their doors.
  → draw-plans
- r3 pugh: Show both plans to Lord Claudeworth, then draw the dining room and drawing room — the dining room joined to the parlour, the drawing room joined to the dining r…
  → show-plans, show-plans; 1 refused
- r3 pugh: Tell Lord Claudeworth plainly: "The kitchen, scullery and larder are drawn and in your hand, my lord — sixteen hundred, six hundred and fifty, and three hundred…
  → say
- r3 pugh: Wait the half-hour at my drawing board for my hand to be free.
  → pass
