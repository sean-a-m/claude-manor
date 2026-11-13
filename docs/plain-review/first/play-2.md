# Plain interface run report: test-runs/plain-first-p2-20261113-155026

| metric | value |
|---|---|
| rounds | 4 |
| turns | 16 |
| messages | 39 |
| messages-with-action | 36 |
| messages-per-turn | 2.44 |
| accepted-actions | 36 |
| interpreter-calls | 39 |
| interpreter-calls-per-accepted-action | 1.08 |
| rejections | 2 |
| questions-back | 1 |
| rest-not-done | 11 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0103, interpreter $0.0160, other $0.0164, total $0.0427

**Actions by tool:** converse 6, find 1, find-person 2, look 1, pass 4, say 2, spend-time 6, travel 6, walk 8

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| hobbs | 5 | 5 | 0 |
| lady-claudeworth | 12 | 11 | 0 |
| lord-claudeworth | 13 | 12 | 1 |
| mr-fenwick | 5 | 5 | 0 |
| pocock | 1 | 1 | 0 |
| pugh | 3 | 2 | 0 |

## Messages

- r1 lord-claudeworth: I'll start the day as I mean to go on — down to the village to see Pugh at his office and set him to drawing plans. But first, a word with my wife. Let me find …
  → find-person; rest not done
- r1 lord-claudeworth: Walk to the kitchen to find my wife.
  → walk
- r1 lord-claudeworth: Good morning to you both, in the cold. My dear — I'm off to Pugh's this morning to have plans drawn for the new rooms. Will you come with me to the village, or …
  → converse
- r1 lord-claudeworth: While my wife readies herself, I'll put Fenwick to a useful morning and take a look at that smoking range with my own hands — it's been plaguing her. | Say to F…
  → say; rest not done
- r1 lord-claudeworth: Examine the kitchen range to see what's wrong with it.
  → look
- r1 lord-claudeworth: That flue wants sweeping before the oven door's worth mending. Noted — I'll get Rudge the sweep up here this week. For now, my wife and I have a walk to make. I…
  → walk
- r1 lord-claudeworth: Wait here in the yard for Lady Claudeworth to come out with her bonnet, then we'll walk down to the village together.
  → pass
- r1 lady-claudeworth: Let me put on my bonnet and shawl and go out to the front yard, ready for nine o'clock.
  → spend-time; rest not done
- r1 mr-fenwick: I'll set to that kitchen range at once — his lordship wants it drawing better before they're back at nine, and I'll not have it smoking in her ladyship's face a…
  → spend-time
- r2 lord-claudeworth: I'll wait here in the front yard for Lady Claudeworth to come down so we can walk to the village together.
  → pass
- r2 lady-claudeworth: I'll go out to the front yard to find my husband, and we'll walk down to the village together.
  → walk; rest not done
- r2 lady-claudeworth: Good morning, my lord — I'm ready. Shall we walk down to the green before the mud gets any worse?
  → converse; rest not done
- r2 lady-claudeworth: I'll walk down the lane to the village green.
  → travel
- r2 mr-fenwick: The kitchen's warm and the fire draws, but I've soot to my elbows. Let me wash at the scullery and put myself to rights before the master comes back with his pl…
  → walk; rest not done
- r2 mr-fenwick: Wash the soot from my hands, face and cuffs at the pump, then dry myself.
  → spend-time
- r3 lord-claudeworth: Walk down the lane to the village green, looking for Pugh's office.
  → travel
- r3 lady-claudeworth: I'll step into the baker's shop and see what Pocock has to sell. | Walk to the Baker's shop.
  → walk; rest not done
- r3 lady-claudeworth: I'll start a conversation with Pocock about what bread and flour I need for the house. | Start a conversation with Pocock: "Good morning, Mr Pocock. I'm Lady Cl…
  → converse
- r3 lady-claudeworth: Next, the butcher's — I'll call at Hobbs's shop for a joint worth the name. | Walk to the Butcher's shop.
  → walk
- r3 lady-claudeworth: I'll speak to Hobbs about meat for the house. | Start a conversation with Hobbs: "Good morning, Mr Hobbs. Lady Claudeworth, of the manor house. We're new in and…
  → nothing; 1 refused
- r3 lady-claudeworth: I'll spend a little time at the counter choosing the meat by eye before I speak to him again. | Wait at the butcher's counter, looking over the joints, until th…
  → pass
- r3 mr-fenwick: Now the hands are clean and the house is quiet, I'll walk down to the village green and speak to whoever's about — a cook and a housemaid are what this house is…
  → travel; rest not done
- r3 hobbs: I straighten my apron, square my shoulders, and boom out a greeting to Lady Claudeworth. | "Good morning, my lady! Mr Hobbs, at your service. Now then — a week …
  → converse
- r3 hobbs: With her ladyship gone, I take up my day book and enter the morning's sale in my immaculate hand — date, customer, weights, prices, delivery — and rule it off. …
  → say; rest not done
- r3 hobbs: I open the day book and enter the manor sale — rib, neck, bacon, bones, eight and sevenpence, delivered by ten — and rule it off smartly.
  → spend-time
- r3 pocock: I'll check the bakehouse and see the day's baking through — the morning's trade is done and I'd sooner know what's left on the shelves. | Work in my bakehouse b…
  → spend-time
- r4 lord-claudeworth: Walk to the architect's office and ask Pugh to draw up plans for the house — beginning with a proper kitchen and a new parlour.
  → walk; rest not done
- r4 lord-claudeworth: Start a conversation with Pugh: "Good morning to you, Pugh. I mean to make this farmhouse a manor fit for the title, and I want your drawings for it — beginning…
  → converse
- r4 lord-claudeworth: Plan the work: I ask Pugh to draw the plans for the new kitchen and new parlour after he has measured the house this morning — planning the enlargement work thr…
  → question back
- r4 lord-claudeworth: Walk back to the house with Pugh, so he can measure the old walls and chimney before he draws anything.
  → travel
- r4 lady-claudeworth: Walk from the Butcher's shop to the Village green to meet Lord Claudeworth and the drawings.
  → walk
- r4 lady-claudeworth: Say to Mr Fenwick: "Fenwick — what brings you down to the green? Is all well at the house?"
  → converse
- r4 lady-claudeworth: Wait on the green for Lord Claudeworth, looking out for him with the drawings.
  → pass
- r4 mr-fenwick: Walk back to the house with Lady Claudeworth, to be at the front door for the bread and meat at ten.
  → travel
- r4 hobbs: Say "Richard! Richard Dunn! Is that parcel gone up to the manor yet? I'll not have the baroness waiting at her door for her beef while you dawdle about the gree…
  → find-person
- r4 hobbs: Wait — I'll not chase the boy about the village. The delivery's booked for ten and my book's ruled off clean, and if he's not back by the time I've trimmed the …
  → spend-time
- r4 pugh: I collect my tape, rule and pencil, then walk up to Claudeworth Manor (to the front-yard) with Lord Claudeworth.
  → find; rest not done
- r4 pugh: Walk to the front yard at Claudeworth Manor to take my measurements.
  → nothing; 1 refused
- r4 pugh: Travel to Claudeworth Manor, the front yard.
  → travel
