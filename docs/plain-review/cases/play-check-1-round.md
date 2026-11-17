# Plain interface run report: test-runs/plain-check-20261113-141749

| metric | value |
|---|---|
| rounds | 1 |
| turns | 3 |
| messages | 17 |
| messages-with-action | 15 |
| messages-per-turn | 5.67 |
| accepted-actions | 15 |
| interpreter-calls | 17 |
| interpreter-calls-per-accepted-action | 1.13 |
| rejections | 1 |
| questions-back | 1 |
| rest-not-done | 1 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0044, interpreter $0.0061, other $0.0100, total $0.0204

**Actions by tool:** converse 2, find-person 1, look 1, open 1, pass 1, say 1, travel 2, walk 6

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| lady-claudeworth | 6 | 5 | 0 |
| lord-claudeworth | 9 | 8 | 1 |
| mr-fenwick | 2 | 2 | 0 |

## Messages

- r1 lord-claudeworth: I want to find my wife and take a turn about the house with her, then walk down to the village to see Pugh the architect about the plans. First, let me find Lad…
  → find-person
- r1 lord-claudeworth: Walk to the kitchen.
  → walk
- r1 lord-claudeworth: Say good morning to my wife and Fenwick, and ask my wife whether she'll walk down to the village with me to see Pugh about the plans.
  → question back
- r1 lord-claudeworth: Say "Good morning, my dear — and Fenwick. This house is cold enough to freeze the thoughts in a man's head, and I've a mind to put it right before winter's on u…
  → converse
- r1 lord-claudeworth: Walk out to the stable yard to look at the stable roof before we go.
  → walk
- r1 lord-claudeworth: Look at the stable to see the state of its roof.
  → walk
- r1 lord-claudeworth: Look at the stable's roof and timbers to judge how bad the damage is.
  → look
- r1 lord-claudeworth: Walk back to the front yard to meet Lady Claudeworth and Fenwick for half past nine, then down to the village.
  → walk
- r1 lord-claudeworth: Wait in the front yard until Lady Claudeworth and Fenwick come down.
  → pass
- r1 lady-claudeworth: I'll fetch my shawl from the best bedroom and be ready for the gate at half past nine. | *(Walk to the best bedroom and take my shawl.)*
  → walk
- r1 lady-claudeworth: Look at the room's ceiling and walls a moment, then take my shawl from the chest of drawers. | *(Open the chest of drawers and take out my shawl.)*
  → open
- r1 lady-claudeworth: Wrap my shawl about me and go down to the front yard, ready for the gate at half past nine. | *(Walk to the front yard.)*
  → walk
- r1 lady-claudeworth: Say to Lord Claudeworth as I come through the door: "I am here, my lord, and Fenwick will not be far behind. Before we go down — you have seen the stable roof a…
  → converse
- r1 lady-claudeworth: Say to Lord Claudeworth: "One thing more before we walk — I'd have the architect's own price list, not merely his drawings. We've thirty thousand pounds, and I'…
  → nothing; 1 refused
- r1 lady-claudeworth: Walk down with Lord Claudeworth to the village green. | *(Walk to the village green.)*
  → travel
- r1 mr-fenwick: I'll walk down to the village green to find a cook — but first, one thing. That smoking range is no use to a cook who hasn't come yet. Let me set the sweep on i…
  → say; rest not done
- r1 mr-fenwick: Now I'll walk down to the village green.
  → travel
