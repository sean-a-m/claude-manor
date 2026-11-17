# Plain interface run report: test-runs/plain-first-p1-20261113-153445

| metric | value |
|---|---|
| rounds | 3 |
| turns | 12 |
| messages | 36 |
| messages-with-action | 32 |
| messages-per-turn | 3.00 |
| accepted-actions | 32 |
| interpreter-calls | 36 |
| interpreter-calls-per-accepted-action | 1.13 |
| rejections | 3 |
| questions-back | 1 |
| rest-not-done | 9 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0064, interpreter $0.0153, other $0.0092, total $0.0308

**Actions by tool:** call 1, converse 3, find-person 1, look 5, open 1, pass 2, say 2, spend-time 5, travel 5, walk 7

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| briggs | 3 | 2 | 0 |
| lady-claudeworth | 13 | 10 | 1 |
| lord-claudeworth | 8 | 8 | 0 |
| mr-fenwick | 8 | 8 | 0 |
| mrs-bell | 1 | 1 | 0 |
| pugh | 3 | 3 | 0 |

## Messages

- r1 lord-claudeworth: Breakfast is done and the day's too short for sitting. Time I saw Pugh. | Walk to the architect's office.
  → find-person
- r1 lord-claudeworth: 01:?? No — walk into the village to Pugh's office and see if the man's in.
  → travel
- r1 lady-claudeworth: Examine the kitchen range.
  → look
- r1 lady-claudeworth: The range is beyond patching by us; I'll want a proper man to it. But first things first — the house must eat. I'll speak to Fenwick about what's in the larder …
  → question back
- r1 lady-claudeworth: Say to Mr Fenwick: "Good morning, Fenwick. Before we think of anything else, what is there in the larder? I'll not have his lordship sit down to scrapings again…
  → converse
- r1 lady-claudeworth: I'll go out to the village green myself and ask at the shops after a cook-general, so I may look the woman over before any is sent up. Walk to the village green…
  → travel
- r1 mr-fenwick: I'll get the range drawing first — inspect the kitchen range to see what's wrong with it.
  → look
- r1 mr-fenwick: The flue's half choked — that's the smoke. I'll take a look up the flue and see if I can sweep the worst of it clear myself, and set the fire going. I'll spend …
  → spend-time
- r2 lord-claudeworth: Good morning, my dear. Pugh's office should be open by now — I mean to catch him before he's off about the county, and put the whole business of the house befor…
  → say; rest not done
- r2 lord-claudeworth: Walk to the architect's office and see whether Mr Pugh is at his desk.
  → walk
- r2 lord-claudeworth: The office is shut and empty — Pugh keeps later hours than I'd hoped. I'll wait here for him; he can't be long, and I want him the moment he sets foot in the pl…
  → pass
- r2 lady-claudeworth: I'll go to the post office and ask Mrs Bell whether she knows of a cook-general wanting a place.
  → walk; rest not done
- r2 lady-claudeworth: Start a conversation with Mrs Bell.
  → converse
- r2 lady-claudeworth: While I'm on the green, I'll step into the general store and ask Briggs what he can let us have to stock the larder — I want an honest notion of what's to be ha…
  → walk; rest not done
- r2 lady-claudeworth: Start a conversation with Mr Briggs: ask him what he can supply to stock the larder, with quantities and prices for the household account.
  → nothing; 1 refused
- r2 lady-claudeworth: I'll hold my errand at the store and go back to the house — the cook comes at half past ten and I mean to be there in the front yard to look her over.
  → nothing; 1 refused
- r2 lady-claudeworth: Travel back to the house, to the front yard.
  → travel
- r2 mr-fenwick: Walk to the larder and make the honest list of what's in it.
  → walk; rest not done
- r2 mr-fenwick: Look at the larder shelves closely and note what's there and what's lacking.
  → look
- r2 mr-fenwick: Open the meat safe to see whether there's anything in it.
  → open
- r2 mr-fenwick: Write out the larder list on the kitchen table, then take it up to the parlour for her ladyship — but first check where she is. Say: I'll leave the written list…
  → walk
- r2 mr-fenwick: Sit at the kitchen table and write out the honest larder list, and a short note of the range troubles beside it, then leave both on the table for nine o'clock.
  → spend-time
- r2 briggs: *[I see Lady Claudeworth has just left my shop and gone up to the manor's front yard. Doubtless she came in on some errand and slipped out while I was in the ba…
  → nothing; 1 refused; rest not done
- r2 briggs: *[I'm at the general store, and the manor's front yard is too far to simply step to — it'd be a half-hour's walk up to the house. Lady Claudeworth will be indoo…
  → say; rest not done
- r2 briggs: *[Right — I'll set the shop to rights while I wait, so it looks fitting if her ladyship comes back. Sweep out, wipe the counter, and bring the ledger up to date…
  → spend-time
- r2 mrs-bell: I'll get back to the counter and see to the morning's post — checking the stamp-book and the money-order book against the cash drawer, so nothing's amiss before…
  → spend-time
- r3 lord-claudeworth: I'll look about the office for Mr Pugh and call out for him. | Say "Mr Pugh? Pugh! Are you here, man? Lord Claudeworth — come to talk about a house that wants a…
  → look; rest not done
- r3 lord-claudeworth: Call out for Mr Pugh. | Say "Mr Pugh? Pugh! Are you here, man? Lord Claudeworth — come to talk about a house that wants a good deal of pulling about!"
  → call
- r3 lord-claudeworth: Wait at the office for Mr Pugh to answer or appear.
  → pass
- r3 lady-claudeworth: Walk into the house and check the larder myself, to see what Fenwick has set out.
  → walk
- r3 lady-claudeworth: Look at the meat safe and the larder shelves.
  → look
- r3 lady-claudeworth: Write a shopping list for Fenwick: flour, meat, eggs, vegetables, tea and sugar, and something more for the larder, and give it to him when I find him.
  → spend-time; rest not done
- r3 mr-fenwick: I'll get out into the village and see to that range before anything else — Rudge the sweep will have a look at the flue, and on the way I'll ask Mrs Bell at the…
  → travel; rest not done
- r3 pugh: I go down from my lodgings to the architect's office to answer Lord Claudeworth.
  → walk
- r3 pugh: I straighten my coat, smooth my brows, and address him with a short bow. | Say "Mr Pugh, my lord — at your service. You spoke of a house that wants pulling abou…
  → converse
- r3 pugh: I gather my tape and pencil and walk up with Lord Claudeworth to the house to survey it.
  → travel
