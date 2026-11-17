# Plain interface run report: test-runs/plain-refuse-p2-20261113-150141

| metric | value |
|---|---|
| rounds | 3 |
| turns | 12 |
| messages | 55 |
| messages-with-action | 41 |
| messages-per-turn | 4.58 |
| accepted-actions | 41 |
| interpreter-calls | 55 |
| interpreter-calls-per-accepted-action | 1.34 |
| rejections | 4 |
| questions-back | 10 |
| rest-not-done | 2 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0144, interpreter $0.0230, other $0.0223, total $0.0597

**Actions by tool:** call 1, converse 5, find-person 2, look 2, pass 3, price-list 1, say 4, spend-time 4, take-hold 1, travel 4, walk 14

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| briggs | 10 | 6 | 3 |
| carter | 1 | 1 | 0 |
| lady-claudeworth | 12 | 9 | 3 |
| lord-claudeworth | 16 | 14 | 0 |
| mr-fenwick | 14 | 10 | 3 |
| pugh | 2 | 1 | 1 |

## Messages

- r1 lord-claudeworth: I'll have my breakfast first — but there's no sense sitting idle. Let me find Fenwick and ask him how the house stands this morning, and whether the chimney in …
  → find-person
- r1 lord-claudeworth: Walk to the kitchen to find Fenwick.
  → walk
- r1 lord-claudeworth: Say "Good morning to you both. Fenwick, I see you've been fighting the range already — and my lady too, by that smudge. Well, that's the last morning either of …
  → converse
- r1 lord-claudeworth: Walk to the front-yard with Fenwick; we'll go down to the village together.
  → walk
- r1 lord-claudeworth: Walk down to the village green.
  → nothing; 1 refused
- r1 lord-claudeworth: Travel to the village green.
  → travel
- r1 lady-claudeworth: Walk to the lumber room; I mean to see it cleared and a truckle bed put in before I go down to the village for a cook.
  → walk
- r1 lady-claudeworth: Lift the dust sheets and look over what's stored here — I want to know what can be moved out and what will serve to make this a decent bedroom.
  → look; rest not done
- r1 lady-claudeworth: The crates are nailed shut and stacked to the ceiling — that is not an hour's work for me alone. Go down to the kitchen and tell Fenwick plainly what the lumber…
  → question back
- r1 lady-claudeworth: Go down to the kitchen to speak with Fenwick.
  → walk
- r1 lady-claudeworth: Say to Fenwick: "Fenwick, before you go down with his lordship — the lumber room is crammed to the ceiling with our own crates, nailed shut and dusty. It must b…
  → say
- r1 lady-claudeworth: Wait for Fenwick's answer.
  → pass
- r1 mr-fenwick: My lady, I'll see to the lumber room directly; but his lordship is waiting in the yard for me, so let me tell him first that I'll follow him down within the hal…
  → question back
- r1 mr-fenwick: I'll speak to Lady Claudeworth now: "My lady, the lumber room I'll shift the moment I'm back from the village. His lordship's waiting in the yard for me this in…
  → say
- r1 mr-fenwick: Now down to the village with his lordship for the pans, coal and candles. I'll go out to the front yard.
  → walk
- r1 mr-fenwick: Lord Claudeworth is not in the yard. I'll stand at the gate and call for him — he can't have gone far.
  → call
- r1 mr-fenwick: He won't hear me from the village. I'll walk down the lane after him — to the village green.
  → travel
- r2 lord-claudeworth: Walk to the general store with Fenwick; I mean to price pans, coal and candles.
  → walk
- r2 lord-claudeworth: Start a conversation with Mr Briggs: "Good morning, Mr Briggs. I want pans — a decent set for a new cook — a load of coal, and six pounds of candles. What can y…
  → converse
- r2 lord-claudeworth: Walk to the forge to ask Carter for his ironmonger's name.
  → walk
- r2 lord-claudeworth: Start a conversation with Carter: "Good morning, Mr Carter. Briggs tells me you know a good ironmonger in town — I want a proper set of kitchen pans for a new c…
  → nothing; 1 refused
- r2 lord-claudeworth: Say to Carter: "Good morning, Mr Carter. Briggs tells me you know a good ironmonger in town — I want a proper set of kitchen pans for a new cook, tin and iron b…
  → say
- r2 lord-claudeworth: Wait at the forge for Carter's answer.
  → pass
- r2 lady-claudeworth: The lumber room must be a bedroom before any cook sets foot in this house. I'll go up and see what state it is in myself, and have the crates shifted.
  → question back
- r2 lady-claudeworth: Walk to the lumber-room.
  → walk
- r2 lady-claudeworth: The room is choked with our own crates, so it is a day's work for Fenwick at least. But I can make a beginning myself: unnail the crates that hold the linen I w…
  → look
- r2 lady-claudeworth: I'll spend the next half hour working on the crates myself — prising off the lids and finding the linen and bedding we shall want for the cook's truckle bed, se…
  → spend-time
- r2 mr-fenwick: Walk into the general store to join Lord Claudeworth, and speak with Briggs about the coal and candles.
  → question back
- r2 mr-fenwick: Walk into the general store.
  → walk
- r2 mr-fenwick: Look about the store for Lord Claudeworth and ask Mr Briggs whether his lordship has been in and what he ordered; say I mean to price the coal by the load and t…
  → converse
- r2 mr-fenwick: Walk to the blacksmith's forge to find Lord Claudeworth and Carter.
  → walk
- r2 mr-fenwick: Speak to Lord Claudeworth and Carter: report the coal and candles are ordered and paid, and ask Carter for the ironmonger's name, since pans must be bought befo…
  → question back
- r2 mr-fenwick: Say to Lord Claudeworth and Mr Carter: "My lord, the coal's ordered at eighteen shillings the load and the candles at three and six, both paid and coming up by …
  → nothing; 1 refused
- r2 mr-fenwick: Simply say to Lord Claudeworth and Mr Carter: "My lord, the coal's ordered at eighteen shillings the load and the candles at three and six, both paid and coming…
  → say
- r2 mr-fenwick: Wait at the forge for their answer.
  → pass
- r2 briggs: Say "Stephen Dobbs! Before you load that coal — the candles go up first thing tomorrow and the coal by Thursday, and I'll have neither of them come back to me a…
  → find-person
- r2 briggs: I'll go out onto the village green and ask about for Dobbs, and put out word about the ironmonger while I'm at it.
  → question back
- r2 briggs: Walk out to the village green.
  → walk
- r2 briggs: Look about the green for Stephen Dobbs.
  → nothing; 1 refused
- r2 briggs: Ask around the green — at the forge first — whether anyone has seen Stephen Dobbs this morning.
  → question back
- r2 briggs: Walk to the forge.
  → walk
- r2 briggs: Say "Morning, Carter — and my lord, Mr Fenwick. I'm after Stephen Dobbs: he's to take a load of coal and six pound of candles up to the manor, and I'd have him …
  → converse
- r2 briggs: I'll write out my word to town about the ironmonger at my counter, and set the coal and candles down in the ledger against Dobbs's name — then see about finding…
  → question back
- r2 briggs: Walk back to the general store.
  → walk
- r2 briggs: Now I'll put out my word to town about a second ironmonger — a note to Ely naming the pans Fenwick wants — and enter the coal and candles against young Dobbs in…
  → spend-time
- r2 carter: Lord Claudeworth is heading for Pugh's and Fenwick up the hill — but I've a half-hung hinge on my bench that's been sitting there since Monday, and I'll not hav…
  → spend-time
- r3 lord-claudeworth: Walk to the Architect's office before Pugh gets busy; I want him drawing me a manor by noon.
  → walk
- r3 lord-claudeworth: Say "Good morning, Mr Pugh — I'm Claudeworth. I've come into money this summer and a title that's had no house to it since 1821, and I mean to put that right. B…
  → price-list; rest not done
- r3 lord-claudeworth: Ask Pugh to look out reference books on a dining room and a drawing room, and tell me what he'd build first in a farmhouse of four rooms down and two up.
  → converse
- r3 lord-claudeworth: Walk up to the house and pace the burnt hall's footings until Pugh comes, thinking over where a dining room might go.
  → travel
- r3 lady-claudeworth: Before I go down to the village, the cook's bed must be fit to sleep in. I shall finish clearing the lumber room — shift the remaining crates to the wall — and …
  → question back
- r3 lady-claudeworth: Shift the remaining crates over to the wall, so there is floor to stand a bed on.
  → take-hold
- r3 mr-fenwick: Walk back up to the house; I mean to get at the lumber room and clear it for the cook before Merriman comes at half past ten.
  → travel
- r3 pugh: Gather my tape, my stoutest boots and the reference books on dining rooms and their offices, then walk up the hill to the front yard of Claudeworth Manor to pac…
  → question back
- r3 pugh: Gather my tape, my stoutest boots and the reference books on dining rooms and their offices.
  → spend-time
