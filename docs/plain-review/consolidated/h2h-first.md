# Plain interface run report: test-runs/plain-h2h-first-20261114-171119

| metric | value |
|---|---|
| rounds | 8 |
| turns | 34 |
| messages | 126 |
| messages-with-action | 110 |
| messages-per-turn | 3.71 |
| accepted-actions | 110 |
| interpreter-calls | 126 |
| interpreter-calls-per-accepted-action | 1.15 |
| rejections | 9 |
| questions-back | 7 |
| rest-not-done | 45 |
| own-mistakes | 0 |
| forfeits | 0 |

**Cost:** characters $0.0361, interpreter $0.0560, other $0.0585, total $0.1506

**Actions by tool:** call 2, consult-references 3, converse 16, find-person 1, look 3, note 1, open 4, pass 8, price-list 1, put-down 1, say 8, send-for 1, set-goals 2, spend-time 14, take 1, travel 12, walk 31, whisper 1

## By agent

| agent | messages | with an action | questions back |
|---|---|---|---|
| briggs | 8 | 8 | 0 |
| hollis | 7 | 7 | 0 |
| ivy-baker | 16 | 14 | 1 |
| lady-claudeworth | 33 | 28 | 2 |
| lord-claudeworth | 26 | 21 | 2 |
| mr-fenwick | 31 | 28 | 1 |
| mrs-bell | 1 | 1 | 0 |
| pugh | 4 | 3 | 1 |

## Messages

- r1 lord-claudeworth: Good morning! Let me look at that ledger first — I want to know where we stand before I go down to Pugh's office.
  → look; rest not done
- r1 lord-claudeworth: Let me open the ledger and read the accounts.
  → spend-time
- r1 lady-claudeworth: I'll have a word with Fenwick in the kitchen before the day's work begins. Say "Good morning, Mr Fenwick. The range is cold and the floor wants sweeping. Tell m…
  → converse
- r1 lady-claudeworth: While Fenwick takes stock, I'll go through the back room and see what of ours has been unpacked and what is still in crates, so I know what the house actually w…
  → walk; rest not done
- r1 lady-claudeworth: The back room holds little but Fenwick's things and our plate — and no sign of the parlour chairs or the bedroom linen. I'll go and look at the parlour itself, …
  → walk
- r1 lady-claudeworth: My husband is here with the ledger open. I'll speak to him about what the house needs and what we may spend — starting with a cook and the parlour. | Start a co…
  → nothing; 1 refused
- r1 lady-claudeworth: I must take my turn's action elsewhere, then. I'll have a look at the accounts in the ledger myself — the plain truth of what we have to spend — and speak to my…
  → spend-time
- r1 mr-fenwick: Walk to the larder to take stock of what's there.
  → walk
- r1 mr-fenwick: Look at the meat safe to check whether it holds anything.
  → open
- r1 mr-fenwick: Go back to the kitchen, light the range and set the kettle on, then sweep the floor.
  → walk; rest not done
- r1 mr-fenwick: Light the range and set the kettle on.
  → spend-time
- r2 lord-claudeworth: I want to get across to Pugh's office before the day's work is gone. Say to my wife: "I'm off to Pugh's, my dear — let me see what the man can draw for us. And …
  → say; rest not done
- r2 lord-claudeworth: Walk to the architect's office in the village.
  → travel
- r2 lady-claudeworth: The parlour is no place to sit and brood. I'll put the ledger away where it belongs and go through to the kitchen to hear Fenwick's plain truth about the larder…
  → question back
- r2 lady-claudeworth: It can stay open on the table for now; it does no harm there while the house is still all crates and no cupboard to speak of. I'll carry it through with me and …
  → take; rest not done
- r2 lady-claudeworth: Walk to the kitchen, carrying the ledger, and say to Mr Fenwick: "Here's the ledger, and it stays in my keeping. Now let me hear the plain truth of the larder."
  → walk; rest not done
- r2 lady-claudeworth: Put the ledger on the kitchen dresser where I can lay a hand on it, and say to Mr Fenwick: "The ledger stays in my keeping, on this dresser. Now let me hear the…
  → put-down; rest not done
- r2 lady-claudeworth: Say to Mr Fenwick: "The ledger stays in my keeping, on this dresser. Now let me hear the plain truth of the larder — what's there, what's wanting, and what the …
  → converse
- r2 lady-claudeworth: While Fenwick goes to the larder, I'll not stand idle. The range is alight and smoking faintly, and the floor greasy — I'll set to sweeping the kitchen floor an…
  → spend-time
- r2 mr-fenwick: Walk to the larder to take the tally by docket.
  → walk; rest not done
- r2 mr-fenwick: Open the meat safe to check it's truly empty before I set the tally down.
  → open
- r2 mr-fenwick: Go back to the kitchen and give her ladyship the tally by docket: nearly bare — some tea, a little sugar, half a loaf and a piece of cheese, and the meat safe e…
  → walk; rest not done
- r2 mr-fenwick: Say to Lady Claudeworth: "My lady, the tally by docket, plain and short. The larder shelves hold some tea, a little sugar, half a loaf and a piece of cheese — n…
  → converse
- r2 mr-fenwick: Walk to the village green — I mean to go on to the general store for the chandler's prices, and to ask the shopkeeper for word of a cook wanting a place.
  → travel; rest not done
- r3 lord-claudeworth: Walk to the architect's office.
  → walk
- r3 lord-claudeworth: Say "Good morning, Pugh! I've come straight from the farmhouse — I mean to make it a manor at last. Show me what your reference books have for a proper house, a…
  → say
- r3 lord-claudeworth: Start a conversation with Pugh to hear his recommendations and prices.
  → question back
- r3 lord-claudeworth: Start a conversation with Pugh: "Now then — if a man with thirty thousand pounds and a title wanted to turn a four-room farmhouse into something his grandchildr…
  → converse
- r3 lord-claudeworth: Ask Pugh for a price list — I want to know what the plain, medium and grand plans cost before anything is built.
  → price-list
- r3 lord-claudeworth: Say to Pugh: "Then let's put it in writing while I'm here — a medium room's six hundred and fifty pounds, and a small one three hundred. I'll take four plans to…
  → nothing; 1 refused
- r3 lord-claudeworth: Spend the next while with Pugh at his boards, seeing the footings and going through his reference books for what a kitchen and hall should be.
  → consult-references
- r3 lord-claudeworth: Say to Pugh: "I've had a good look at your books, and I'll put it to you plainly: the old footings under that farmhouse — can they carry new rooms, or must the …
  → nothing; 1 refused
- r3 lord-claudeworth: Walk out to the house's footings with Pugh's books in mind — I'll go and look at the old walls myself, and have Pugh walk over with me.
  → question back
- r3 lord-claudeworth: Walk to the front yard at the house to look over the old footings myself.
  → travel
- r3 lady-claudeworth: I'll wash my hands and make myself decent before Fenwick returns — I won't have the chandler's man or anyone else see the Baroness of Claudeworth grimy from her…
  → spend-time; rest not done
- r3 mr-fenwick: Walk to the general store; I mean to ask Briggs the chandler's prices for oatmeal, eggs, bacon, tea, sugar, cheese and flour, and to put out word for a cook — h…
  → walk; rest not done
- r3 mr-fenwick: Draw Mr Briggs into conversation: "Good morning, Mr Briggs. Her ladyship wants the plain figures before she buys a thing, so I'll have your prices for oatmeal, …
  → converse
- r3 mr-fenwick: Walk back to the house — to the Kitchen, to lay the chandler's figures before her ladyship and tell her plainly that Ivy Baker has been sent for and is expected…
  → travel; rest not done
- r3 briggs: Sweep out the shop and tidy the counter, keeping an eye on the green for word from the manor. | (While I work: I'll keep the oatmeal and the rest of Fenwick's l…
  → spend-time
- r3 pugh: I'll consult my reference books for the proper ordering of kitchen, scullery and larder, and for a hall of good proportion.
  → consult-references; rest not done
- r3 pugh: Now I'll look at the reference book for a hall of good proportion suited to a small manor.
  → consult-references
- r3 pugh: The references don't settle the proportions for me; I know my trade. I'll set pencil to paper and draw the four plans — kitchen, scullery, larder, and hall — wo…
  → question back
- r3 pugh: I'll rough out my own working drawings at the board — layout and proportion for the four rooms — so that when his lordship returns, the proper plans are but a c…
  → spend-time
- r4 lord-claudeworth: Walk to the architects' office — I mean to see Pugh about that hall plan, and put the draughtsman question to him before the morning's gone.
  → travel; rest not done
- r4 lady-claudeworth: Walk to the lumber room; I mean to see what the tenants left us and what of our own crates might be turned to use.
  → walk
- r4 lady-claudeworth: Look at the packing crates to see what may be got at first — the linen and china we shall want downstairs.
  → look
- r4 lady-claudeworth: The crates are nailed shut and I haven't the strength in my wrists for an afternoon's prizing. I'll leave them and see to what I can manage: work half an hour a…
  → walk; rest not done
- r4 lady-claudeworth: Work half an hour at the parlour: dust it over, sweep the soot from the hearth, and set the chairs and the portrait decently.
  → spend-time
- r4 mr-fenwick: Walk to the kitchen; I mean to lay Briggs's prices before her ladyship and tell her plainly that Ivy Baker is sent for and due at eleven.
  → walk; rest not done
- r4 mr-fenwick: Her ladyship isn't here. I'll step through to the back room and parlour to find her and lay Briggs's prices before her.
  → find-person
- r4 mr-fenwick: Walk to the parlour and lay the figures before her ladyship.
  → walk; rest not done
- r4 mr-fenwick: Draw her ladyship into conversation and lay the figures before her.
  → question back
- r4 mr-fenwick: Draw Lady Claudeworth into conversation and say: "My lady, Mr Briggs's figures, plain and short. Oatmeal, seven pound, one and twopence — this year's, he says, …
  → converse
- r4 mr-fenwick: Walk to the general store and tell Briggs the lot's taken, to have it up before dinner.
  → travel; rest not done
- r5 lord-claudeworth: Say to Pugh: "Pugh, before you set another line down — I mean to see those old footings with my own eyes, and I'd have you there with your tape. Will you walk d…
  → converse
- r5 lord-claudeworth: Walk to the front yard at the house, to meet Pugh at twelve.
  → travel
- r5 lady-claudeworth: Time enough before Ivy Baker comes at eleven to make myself presentable — I won't be seen in a soot-greyed apron by a cook who served at a bishop's palace. A wa…
  → walk; rest not done
- r5 lady-claudeworth: Wash and change out of the sooted apron into a decent gown, and tidy my hair plainly — until 10:30.
  → spend-time
- r5 mr-fenwick: Walk to the general store; I mean to send word to Mr Briggs that her ladyship has taken the lot at thirteen and six, and it's to be up at the house before dinne…
  → walk; rest not done
- r5 mr-fenwick: Draw Mr Briggs into conversation. Say "Mr Briggs, her ladyship's seen your figures and she'll take the lot — thirteen and six the whole of it. Oatmeal, eggs, ba…
  → converse
- r5 mr-fenwick: Say "And the oatmeal this year's — I'll tell her so. Good morning to you, Mr Briggs; I'll be at the yard gate at eleven for the cook."
  → say
- r5 mr-fenwick: Leave the general store and walk back toward the house — I'll be needed at the yard gate for eleven, and there's the meat safe's gauze to see to before then.
  → nothing; 1 refused; rest not done
- r5 mr-fenwick: Travel to the front yard at the house.
  → travel; rest not done
- r5 briggs: With the manor's order won and sent up, I turn to the matter of my niece's place — the baroness has come into a fortune and a bare house, and a word in the righ…
  → call; rest not done
- r5 briggs: Say "Dobbs — the manor's order, up to the front yard by one: oatmeal, eggs and bacon first, then the sugar, and the tea, cheese and flour by two. Mind the oatme…
  → say
- r5 briggs: Walk to the post office to see Mrs Bell about a place for my niece.
  → walk
- r5 briggs: Start a conversation with Mrs Bell: "Morning, Mrs Bell! A fine sharp morning for it. Now then — you hear everything that passes on this green before the rest of…
  → converse
- r5 briggs: Send for Jane Vine, the girl of sixteen wanting a place in service, to come to the front yard.
  → send-for
- r5 briggs: Walk back to the general store to mind the counter until the girl is due at noon.
  → walk; rest not done
- r5 briggs: Tend the shop at the counter, keeping an eye out for the girl and for word from the manor, until noon.
  → spend-time
- r5 mrs-bell: Attend to the post office counter again, and while serving it, count the stamp-book and enter the morning's postal orders to the last farthing.
  → spend-time
- r5 hollis: Overhearing Briggs calling for Dobbs, I step to the door of the police cottage and look out over the green to see what's afoot at the general store. | Say "Now …
  → walk; rest not done
- r5 hollis: Say "Now then, Briggs — what's this load for the manor? Who's carrying it up?"
  → converse
- r5 hollis: Walk up the lane to the manor's front yard, taking my time about the green so I'm there when Dobbs brings the van in.
  → travel
- r6 lord-claudeworth: Let me look at the footings by the yard gate myself while I wait for Pugh — and have a word with Hollis, since he's standing here. I'll say: "Constable! Good mo…
  → spend-time; rest not done
- r6 lady-claudeworth: I'll go down to the front yard and wait for Ivy Baker to arrive at eleven, so I may see her myself before terms are spoken.
  → walk; rest not done
- r6 lady-claudeworth: I'll draw Mr Fenwick aside in the yard and ask him, quietly, whether the housemaid question has been thought of, and what word he has had of a cook besides Ivy …
  → converse
- r6 lady-claudeworth: I'll tell Fenwick plainly what I expect of the housemaid, then wait in the yard for Ivy Baker to come at eleven.
  → question back
- r6 lady-claudeworth: Say to Mr Fenwick: "A decent girl, sober and willing, who can sweep and dust and wait at table — and not one who'll gossip at the gate. Ask Mrs Bell or the publ…
  → say; rest not done
- r6 lady-claudeworth: Now I'll wait in the front yard until eleven, to see Ivy Baker when she comes.
  → pass
- r6 mr-fenwick: Walk to the village green — I mean to ask Mrs Bell at the post office and Turner at the Crown about a decent sober girl wanting a place as housemaid, and be bac…
  → travel; rest not done
- r6 hollis: I'll wait here in the front yard for Dobbs and the grocer's van to come up the lane, so I can see the load go in with my own eyes and enter it in the book.
  → pass
- r7 lord-claudeworth: The cook Fenwick sent for has arrived. I'll greet her warmly and walk her through the house myself — a cook should see the kitchen she'll have to work in before…
  → say; rest not done
- r7 lord-claudeworth: Walk to the kitchen, expecting Ivy Baker and Lady Claudeworth to come along.
  → walk
- r7 lord-claudeworth: I've walked ahead alone — the others haven't followed yet. I'll go back to the door and call them in. | Call out "This way, Mrs Baker — the kitchen's through he…
  → call
- r7 lord-claudeworth: Wait in the kitchen for Ivy Baker and Lady Claudeworth to come through.
  → pass
- r7 lady-claudeworth: Walk through to the kitchen to see Ivy Baker, since my husband has called me to hear what she makes of it.
  → walk
- r7 lady-claudeworth: Ivy Baker has not come into the kitchen yet, it seems. Fetch her in from the front yard myself.
  → walk; rest not done
- r7 lady-claudeworth: Speak to Ivy Baker: "Mrs Baker. I am Lady Claudeworth. You come well spoken of — eleven years at Ely, and a written character in your hand, I'm told. Before we …
  → converse
- r7 lady-claudeworth: Wait here in the front yard for Ivy Baker to come back with her verdict.
  → pass
- r7 mr-fenwick: Walk to the front yard to meet Ivy Baker.
  → travel
- r7 hollis: Wait in the front yard for the general store's van, watching the lane for Dobbs and his load.
  → pass
- r7 ivy-baker: I'll walk into the kitchen and look it over — the range, the dresser, the larder and the meat safe — before I give my lady the truth of it.
  → walk; rest not done
- r7 ivy-baker: I'll have a proper look at the range and the dresser, the larder and the meat safe, before I judge. First, look at the kitchen range.
  → look; rest not done
- r7 ivy-baker: I'll look over the dresser's cupboards and the larder before I judge. Let me look at the larder.
  → walk
- r7 ivy-baker: Nearly bare — as I expected. I'll open the meat safe and see what's in it.
  → open
- r7 ivy-baker: Empty, and the gauze torn to let the flies in. I'll go back to Lady Claudeworth in the front yard and give her the truth of it.
  → walk
- r7 ivy-baker: I'll start a conversation with Lady Claudeworth and give her my verdict plainly.
  → question back
- r7 ivy-baker: I'll start the conversation and give her the truth of it: "My lady, you asked for the truth and here it is. The range is old and half choked, the oven door's wa…
  → converse
- r7 ivy-baker: I'm taken on. I'll present myself to Mr Fenwick now and ask him to show me to my room — and press him on the flue and the larder. | I'll start a conversation wi…
  → nothing; 1 refused
- r7 ivy-baker: Then I'll say it to him straight, no drawing him into talk yet: "Mr Fenwick — I'm your new cook, hired at twenty-four pound a year, and her ladyship says you're…
  → say
- r7 ivy-baker: Now I'll get to work: I'll scrub down the table and the hearth with sand while I'm waiting on Fenwick's answer — a kitchen's no use to anyone greasy. | I'll spe…
  → walk
- r7 ivy-baker: I'm in the kitchen now. I'll scrub the table and the hearth with sand and hot water from the kettle, the next half hour, to make a clean start of it. | I'll spe…
  → spend-time
- r8 lord-claudeworth: My wife has gone back out to the yard, and Mrs Baker stands in my kitchen with her hands chapped from honest work. I'll speak to her now — she's come all the wa…
  → converse
- r8 lord-claudeworth: The flue, the range, the larder — a man could spend all day on such things, and Pugh will be at the footings by twelve. I'll walk out and wait for him there. | …
  → walk; rest not done
- r8 lord-claudeworth: Best to speak to my lady while she's here — she's had a hand in hiring Mrs Baker and should hear what the kitchen wants. | Say to my lady: "There you are, my de…
  → nothing; 1 refused
- r8 lord-claudeworth: Then I'll wait at the gate footings myself for Pugh, and hear what the old stone has to say. | Wait by the yard gate footings until Pugh comes at twelve.
  → pass
- r8 lady-claudeworth: I smile to myself and write the morning down in my journal before I forget the plain truth of it. | "Tuesday, 18 October. The cook is hired: Ivy Baker, of Ely, …
  → nothing; 1 refused; rest not done
- r8 lady-claudeworth: Very well — I'll put my goals in order, at least. | "Let these stand: first, put the kitchen and larder to rights — flue swept, meat safe mended, the chandler's…
  → set-goals; rest not done
- r8 lady-claudeworth: Start a conversation with Lord Claudeworth: "My lord, the cook is hired and the kitchen's in her hands. But the flue wants sweeping and the oven door is warped,…
  → converse
- r8 lady-claudeworth: Draw Mr Fenwick aside to ask him to find me a chimney-sweep. | Say "Mr Fenwick — my lord and I are agreed: the flue wants sweeping before the smith touches the …
  → whisper
- r8 lady-claudeworth: Ask Mr Fenwick to recommend a chimney-sweep, so I have a proper contact to send for. | Say "Then do it now, Mr Fenwick — recommend me a sweep, that I may send f…
  → nothing; 1 refused
- r8 lady-claudeworth: Then I'll wait here in the yard for Fenwick and the cook's list, and for the sweep's name. | Wait until 12:00.
  → pass
- r8 mr-fenwick: Her ladyship whispered her orders — a sweep named in the village, and Ivy's larder list before a scrap is bought. Ivy's gone into the kitchen; I'll follow her a…
  → walk; rest not done
- r8 mr-fenwick: Speak to Ivy Baker: "Mrs Baker — her ladyship bids me carry your larder list to her before a scrap's bought, and she's set on a sweep for that flue this morning…
  → converse
- r8 mr-fenwick: Walk to the front yard, carrying Ivy's list to her ladyship before I stir a step further.
  → walk; rest not done
- r8 mr-fenwick: Draw Lady Claudeworth into conversation with Ivy Baker's larder list: "My lady, Mrs Baker's list, plain as she gave it: a stone of flour, two dozen eggs, six po…
  → nothing; 1 refused; rest not done
- r8 mr-fenwick: Say to Lady Claudeworth: "My lady, Mrs Baker's list, plain as she gave it: a stone of flour, two dozen eggs, six pound of bacon — them's already coming from Bri…
  → say
- r8 mr-fenwick: Walk down to the village green and on to the post office to ask Mrs Bell for a sweep.
  → travel; rest not done
- r8 hollis: I'll keep both my goals as they stand. The quarry men and my books are still what matter, and neither is done with. | - Keep the quarry men in order before they…
  → set-goals; rest not done
- r8 hollis: I'll wait in the front yard, keeping an eye on the lane, for Briggs's van to come up with the manor's load.
  → pass
- r8 ivy-baker: Check the larder's stock and the torn meat safe gauze with my own eyes, so I know exactly what Briggs's delivery must cover.
  → walk; rest not done
- r8 ivy-baker: Open the meat safe and look over its gauze.
  → open
- r8 ivy-baker: The meat safe's gauze is torn — note it, and it wants mending or a new one bought from the village. Meanwhile, walk to the scullery and look it over before the …
  → note; rest not done
- r8 ivy-baker: Walk to the scullery and look it over.
  → walk; rest not done
- r8 ivy-baker: Scrub the slimy sink and scullery floor with sand and hot water, and set the copper to rights — I'll have this place clean before any maid is hired to dirty it.
  → spend-time
