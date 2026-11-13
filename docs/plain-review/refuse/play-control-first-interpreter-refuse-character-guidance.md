# Plain interface run report: test-runs/plain-control-first-charguide-20261113-152111

| metric | value |
|---|---|
| rounds | 3 |
| turns | 11 |
| messages | 42 |
| messages-with-action | 36 |
| messages-per-turn | 3.82 |
| accepted-actions | 36 |
| interpreter-calls | 42 |
| interpreter-calls-per-accepted-action | 1.17 |
| rejections | 2 |
| questions-back | 4 |
| rest-not-done | 1 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0086, interpreter $0.0140, other $0.0129, total $0.0355

**Actions by tool:** converse 6, find 1, find-person 2, look 2, open 1, pass 4, put-down 1, say 2, spend-time 3, travel 4, walk 10

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| briggs | 1 | 1 | 0 |
| lady-claudeworth | 16 | 13 | 2 |
| lord-claudeworth | 13 | 10 | 2 |
| mr-fenwick | 10 | 10 | 0 |
| pugh | 2 | 2 | 0 |

## Messages

- r1 lord-claudeworth: I'll walk down to the village to Pugh's office — no time like the first morning to get plans drawn for a proper manor.
  → travel
- r1 lady-claudeworth: I'll begin by speaking to Fenwick about the state of the larder, since a decent breakfast must come before anything else. I look over the dresser and the cold r…
  → converse
- r1 lady-claudeworth: With Fenwick gone to the larder, I'll turn to the thing that most shames this kitchen: the smoking range. I'll look it over closely to see what must be done abo…
  → look
- r1 lady-claudeworth: The range wants the chimney sweep before it can be used properly — a half-choked flue is a fire risk and a disgrace. But a sweep cannot be sent for without a re…
  → nothing; 1 refused
- r1 lady-claudeworth: I had forgot the distance — the village lies beyond the gate, not at my door. I'll travel there properly. | "Travel to the village green."
  → travel
- r1 mr-fenwick: Walk to the larder to count what's there.
  → walk
- r1 mr-fenwick: Open the meat safe to check inside it.
  → open
- r1 mr-fenwick: Go back to the kitchen and call out for the lady's attention — she has gone to the village green, so instead I'll make ready to go to the general store. First, …
  → find
- r1 mr-fenwick: Walk to the village green — and on to the general store, to buy bread, tea, sugar and a little butter and charge it to the house.
  → travel
- r2 lord-claudeworth: I'll have a word with my wife before we go our separate ways this morning. | Start a conversation with Lady Claudeworth.
  → question back
- r2 lord-claudeworth: Say "My dear, I'm for Pugh's office this morning to have him draw plans — a proper dining room first, I think, and rooms above it. But before I go: the house is…
  → converse
- r2 lord-claudeworth: Walk with Lady Claudeworth to the Architect's office.
  → walk
- r2 lord-claudeworth: The office is shut until nine, and Pugh is not here. I'll wait with my wife at the door until it opens — it's only half an hour.
  → question back
- r2 lord-claudeworth: Wait at the door of the Architect's office alone until it opens at nine — my wife can follow when she will.
  → pass
- r2 lady-claudeworth: I follow his lordship into the architect's office.
  → walk
- r2 lady-claudeworth: Say "Mind, my lord, Pugh is not yet open — it's not gone nine. We shall wait a little in the street, or come back at the hour. I'd sooner wait than be seen knoc…
  → say
- r2 lady-claudeworth: Start a conversation with Lord Claudeworth: "While we wait on the hour, my lord, let us settle what we ask of Pugh. I'd have a dining room we can furnish plainl…
  → converse
- r2 lady-claudeworth: Wait until the architect's office opens at nine.
  → pass
- r2 mr-fenwick: Walk to the general store; I mean to count the larder stock as I go and charge bread, tea, sugar and a little butter to the house.
  → walk
- r2 mr-fenwick: Say, "Good morning, Mr Briggs. Mr Fenwick, butler at the manor — his lordship and her ladyship moved in a week since. I'll not dress it up: my larder's near bar…
  → converse
- r2 mr-fenwick: Walk back to the house and the kitchen; I mean to lay his lordship's breakfast plainly and get a good fire into that range.
  → travel
- r2 briggs: Write the manor's order in my ledger while it's fresh — and, since my niece's place weighs on me, have a look at what I've noted about it. Let me first take up …
  → spend-time
- r3 lord-claudeworth: Good — nine o'clock, and Pugh's door open. I'll go in and set the whole thing before him.
  → find-person
- r3 lord-claudeworth: Walk to the Architect's lodgings to fetch Pugh.
  → walk
- r3 lord-claudeworth: "Pugh! Good morning to you. I'm Claudeworth — we've not met proper, but every soul in the village points me to you for anything built. Your office is open; will…
  → converse
- r3 lord-claudeworth: Walk back to the Architect's office with Pugh, where my lady waits.
  → walk
- r3 lord-claudeworth: Draw Lady Claudeworth and Pugh into conversation: "My dear, here's Mr Pugh come down with his tape. Now let's settle it properly — you shall name the rooms we l…
  → nothing; 1 refused
- r3 lord-claudeworth: I'll turn to my lady and Pugh and say my piece aloud for both to hear: "My dear, here's Mr Pugh come down with his tape. You name the rooms we lack and the colo…
  → say
- r3 lord-claudeworth: I'll wait while Mr Pugh and my lady take up the question between them.
  → pass
- r3 lady-claudeworth: Say "Mr Pugh, good morning. Before any plan is drawn: my husband and I have agreed between us what we want — a dining room of good but honest size, chambers abo…
  → question back
- r3 lady-claudeworth: Find Mr Pugh; my husband said he had come down with his tape, so he cannot be far.
  → find-person
- r3 lady-claudeworth: Walk to the Architect's lodgings and speak with Mr Pugh there.
  → walk
- r3 lady-claudeworth: Say "Mr Pugh, good morning. My husband is below in your office, and we have agreed between us what we want before a stroke is drawn. A dining room of good but h…
  → converse
- r3 lady-claudeworth: Walk down to the Architect's office with Mr Pugh.
  → walk
- r3 lady-claudeworth: Look at the reference bookshelves for the window and colour books.
  → look
- r3 lady-claudeworth: Say "Mr Pugh, the books, if you please — the windows first, and then the colour plates. And while we look, my lord, let each room be priced on its own line, so …
  → question back
- r3 lady-claudeworth: Wait for Mr Pugh to come down to the office.
  → pass
- r3 mr-fenwick: Carry the provisions into the kitchen, unwrap them on the dresser, and lay a plain breakfast.
  → walk
- r3 mr-fenwick: Put the provisions down and start a fire in the range to warm the cold kitchen.
  → put-down; rest not done
- r3 mr-fenwick: Light a fire in the kitchen range.
  → spend-time
- r3 pugh: I go down to my office to join Lord and Lady Claudeworth.
  → walk
- r3 pugh: I fetch the reference books on windows and colour plates and set them on the drawing board before her ladyship, and set the price list beside them for my lord.
  → spend-time
