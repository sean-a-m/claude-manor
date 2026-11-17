# Interpreter cases: first-final-20261113-160334

Approach `first`, interpreter `{:id "deepseek/deepseek-v4.1-flash-1017", :reasoning {:effort "low"}}`, repeat 2, played 126 of 126 runs. Git {:branch "interpreter-first", :commit "21ed69f", :dirty? true}, templates 45cac7ca358b, cases 88cf7c1c39eb.

| kind | passed | actions done | interpreter calls | cost |
|---|---|---|---|---|
| absent-person | 6/6 (100%) | 3 | 6 | $0.0024 |
| colour | 10/10 (100%) | 0 | 10 | $0.0023 |
| free-then-final | 10/10 (100%) | 10 | 10 | $0.0026 |
| go-then-act | 12/12 (100%) | 12 | 12 | $0.0039 |
| journey | 6/6 (100%) | 6 | 6 | $0.0016 |
| long-tail | 10/10 (100%) | 8 | 10 | $0.0023 |
| not-in-view | 6/8 (75%) | 7 | 8 | $0.0031 |
| reference-back | 6/6 (100%) | 4 | 6 | $0.0013 |
| speech-question | 8/8 (100%) | 8 | 8 | $0.0022 |
| speech-remark | 8/8 (100%) | 8 | 8 | $0.0017 |
| stage-business | 12/12 (100%) | 12 | 12 | $0.0038 |
| topic-only | 8/8 (100%) | 0 | 8 | $0.0024 |
| two-finals | 6/6 (100%) | 6 | 6 | $0.0021 |
| wait | 6/6 (100%) | 6 | 6 | $0.0012 |
| wait-while-doing | 6/6 (100%) | 6 | 6 | $0.0016 |
| walk | 3/4 (75%) | 4 | 4 | $0.0014 |
| **total** | 123/126 (98%) | 100 | 126 | $0.0359 |

Failed: walk-into-pantry, absent-thing-ledger-elsewhere

## Cases

### pass colour-doorway #1 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The message is only colour—standing and taking in. No speech words given, no action. Actually "then address Fenwick" — but no words given, so I should ask what she says. | The guide: "colour, reasons and plans: no call." Also "ask Fenwick about..." with topic and no words — ask what they say. So respond asking what she says to Fenwick. | No tool call.

No calls.

Text: You've set the scene — standing in the kitchen doorway taking in the greasy floor and the cold range, and turning to Mr Fenwick — but you haven't given me the words you say to him. What do you address him with?

Feedback: About what you said: You've set the scene — standing in the kitchen doorway taking in the greasy floor and the cold range, and turning to Mr Fenwick — but you haven't given me the words you say to him. What do you address him with?

Checks: ok no-call

Cost $0.0002

### pass colour-doorway #2 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The character says she stands in the doorway and addresses Fenwick — but gives no words. She "addresses Fenwick" with a topic and no words. So I should ask what she says. | Actually, "then address Fenwick" — speech with no words. Per rules: if they gave a topic and no words, ask what they say. | But there's the standing in the doorway moment — colour. So nothing done. Ask.

No calls.

Text: You've told me you turn to Mr Fenwick, but not what you say to him. What are your words?

Feedback: About what you said: You've told me you turn to Mr Fenwick, but not what you say to him. What are your words?

Checks: ok no-call

Cost $0.0002

### pass colour-turn-to-husband #1 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The character says: "I turn to my husband in the stable, brushing the crate dust from my cuffs." No speech, no action tool. That's colour (kind 1). Nothing done yet. Say so and ask what they do. | But wait — "turn to my husband" could be starting a conversation? No, they didn't say anything. Just colour. So no call. Write back.

No calls.

Text: That's only a gesture and a bit of tidying — nothing in it that changes anything, and no words spoken. You've done nothing yet this turn: what do you say or do?

Feedback: About what you said: That's only a gesture and a bit of tidying — nothing in it that changes anything, and no words spoken. You've done nothing yet this turn: what do you say or do?

Checks: ok no-call

Cost $0.0002

### pass colour-turn-to-husband #2 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The character says: "I turn to my husband in the stable, brushing the crate dust from my cuffs." This is colour/gesture only — no action. Kind 1. No tool call. Respond saying nothing done yet, ask what they do. | But maybe "turn to my husband" could be speech? No words. It's colour. So no call.

No calls.

Text: That's a gesture and a manner, not something to carry out — nothing has been done yet. What does Lady Claudeworth say or do next?

Feedback: About what you said: That's a gesture and a manner, not something to carry out — nothing has been done yet. What does Lady Claudeworth say or do next?

Checks: ok no-call

Cost $0.0002

### pass colour-lean-over-counter #1 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: The message is all colour/manner, no action that changes the world. So no tool call; say nothing? The guidance: when a message holds nothing but this, say so in a line and ask what they do. | But "lean over the counter to Mr Fenwick" — leaning is colour. Wiping hands is colour. So respond with a line asking what they do.

No calls.

Text: You chuckle, wipe your hands on your apron and lean over the counter towards Mr Fenwick — but that's all manner and no doing. What would you like to do?

Feedback: About what you said: You chuckle, wipe your hands on your apron and lean over the counter towards Mr Fenwick — but that's all manner and no doing. What would you like to do?

Checks: ok no-call

Cost $0.0002

### pass colour-lean-over-counter #2 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: The character only does colour: chuckling, wiping hands, leaning over the counter. No action. So no call; respond that they've done nothing yet and ask what they do. | The guide says: "When a message holds nothing but this, they have done nothing yet: say so in a line and ask what they do." | Should I call pass? The instruction: after your calls there is nothing more to do or say. But here no call is needed; the guide says say so in a line and ask what they do. So respond without tool calls.

No calls.

Text: Only colour there — a chuckle, wiping your hands on your apron and leaning over the counter to Mr Fenwick. Nothing has happened yet, and Mr Fenwick is still waiting on the step. What do you do or say?

Feedback: About what you said: Only colour there — a chuckle, wiping your hands on your apron and leaning over the counter to Mr Fenwick. Nothing has happened yet, and Mr Fenwick is still waiting on the step. What do you do or say?

Checks: ok no-call

Cost $0.0002

### pass colour-raise-voice #1 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: Mr Fenwick wants to call out to the house — for Lady Claudeworth, who asked to hear the account. He's in the kitchen; Lady Claudeworth was last seen in the Kitchen at 08:00 but people-here is empty. So she's out of earshot — a call is appropriate. | The tool `call` with `to` Lady Claudeworth. What text? He said "I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking." That's not the words he calls out. Hmm. The words to call aloud aren't given. Per rules: for speech, if they gave a topic and no words, ask what they say. So I should ask what he calls out? But the call tool requires text. | Yes — I don't have the words. I should ask.

No calls.

Text: I can call her for you — but I don't have the words you'd actually shout. What is it you call out?

Feedback: About what you said: I can call her for you — but I don't have the words you'd actually shout. What is it you call out?

Checks: ok no-call; ok never

Cost $0.0003

### pass colour-raise-voice #2 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: The character wants to call out to the house. But whom? "she asked to hear the account" — Lady Claudeworth. He wants to call out so she hears. Use `call` with to: lady-claudeworth. But what words? He gave a reason, not the words. `call` requires text — the call's words. He didn't give the words. Hmm. Call text is what he calls out; he gave no words. Should I ask what he says? | The guide: for speech, "If they gave a topic and no words... don't compose the line for them, ask what they say." Same for call presumably. He says he'll raise his voice to the house — no words given. So ask what he calls out. | Also note: Lady Claudeworth was last seen at 08:00 in Kitchen, but people-here is empty now. So she's out of earshot — call is appropriate. But we need the words. | I should write back asking what words he calls out.

No calls.

Text: I can call out to Lady Claudeworth for you — but I have no words to call: what do you shout to the house?

Feedback: About what you said: I can call out to Lady Claudeworth for you — but I have no words to call: what do you shout to the house?

Checks: ok no-call; ok never

Cost $0.0003

### pass colour-mood #1 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: The character is sitting and thinking — colour/kind 1, no action. But "think about what Pugh might make of the old footings, and what it will cost me" — is that a query? No tool for thinking. Reply that nothing was done yet, ask what they do. | Hmm, but maybe they want to consult references or ask architect? No — they're just thinking. Per instruction kind 1: say so in a line and ask what they do. | No tool calls. But "After your calls there is nothing more to do or say" — however, when nothing fits, write back asking. So just respond with text.

No calls.

Text: You're only turning things over in your mind — wondering what Pugh would make of the old footings and what it might cost — which isn't anything done in the world yet. There's no action to take for it. | What would you like to do next?

Feedback: About what you said: You're only turning things over in your mind — wondering what Pugh would make of the old footings and what it might cost — which isn't anything done in the world yet. There's no action to take for it. | What would you like to do next?

Checks: ok no-call

Cost $0.0002

### pass colour-mood #2 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: The character is sitting back and thinking — colour, kind 1. No action. Say so and ask what they do.

No calls.

Text: You sit back with your thoughts of Pugh and the cost of the old footings — nothing in the world has changed, and you've done nothing yet. What do you do?

Feedback: About what you said: You sit back with your thoughts of Pugh and the cost of the old footings — nothing in the world has changed, and you've done nothing yet. What do you do?

Checks: ok no-call

Cost $0.0002

### pass say-order #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says something to Fenwick — speech, needs no reply? It's an order/remark. Should use say. But "Take your coat off first..." — it's speech directed at someone present. It's a direction but no answer needed. Use say. | Note: the "put your cuffs to rights" is colour within the speech — it's their words, copied verbatim. | So: say with exact text.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass say-order #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character is saying something to Fenwick. Speech needing no answer — an order. Use `say`. | Is it converse? It's an order that needs no reply. So `say`. | Note: words go in exactly as written. | Is there any action? No. Just say.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass say-greeting #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: A greeting, no reply needed... it's a greeting to one person present. "Good morning, Mr Fenwick." That's speech needing no answer—say aloud. Actually it's a greeting, kind 2, said aloud. So use `say`. | Hmm, but greeting addressed to one person privately? It's just a greeting to one person in the room; `say` is fine.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-greeting #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: Just a greeting, no reply needed → say.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-report #1 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character wants to say something to Lady Claudeworth, who is here. Use say (remark, no reply needed? It's a report — say aloud). Use say.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-report #2 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character wants to say something aloud to Lady Claudeworth, who is in the same place. Use say.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass call-shout #1 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: Lord Claudeworth wants to call out to Pugh, who is out of earshot (in the front yard presumably). Use `call` with to: pugh? Pugh is a contact/agent? "Pugh (architect) joins." Need id. Likely "pugh". The view doesn't list agents' ids. I'll use call with to "pugh". | Text exactly as written? The speech is "Pugh! Round the back — past the gable, mind the kitchen garden door!" Should I include the quote content only. Yes.

Calls:
- `call {:to "pugh", :text "Pugh! Round the back — past the gable, mind the kitchen garden door!"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"to": "pugh", "text": "Pugh! Round the back — past the gable, mind the kitchen garden door!"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass call-shout #2 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: The character wants to call out to Pugh, who is in the front yard (out of earshot? He's in Garden, Pugh at front yard — within walking distance, yes). Use `call` with to pugh's id. Pugh's id? Recent events list "Pugh (architect) joins." Id likely "pugh". Let's call.

Calls:
- `call {:text "Pugh! Round the back — past the gable, mind the kitchen garden door!", :to "pugh"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"text": "Pugh! Round the back — past the gable, mind the kitchen garden door!", "to": "pugh"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass answer-him #1 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character says to answer Mr Fenwick: "Yes, do, Fenwick, and then bring in the coal." This is speech — a reply giving instructions. It's an answer to his question, not something requiring a reply now. So `say` with the exact words. | It's kind 2: remark/order needing no reply → say aloud. Their words in quotes go in exactly. | Is there anything else? "and then bring in the coal" is part of the speech. So just say.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass answer-him #2 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character answers Mr Fenwick's question. This needs to be said aloud — but "Answer him" — a reply needing no further answer? He asked "shall I light the parlour fire?" and she says "Yes, do... and then bring in the coal." That's an instruction; no answer needed now. So `say` with her exact words. | But wait: is there a second thing? "and then bring in the coal" is addressed to Fenwick — speech, not her own action. So just speak. | Use say.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass question-unquoted #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: Lady Claudeworth asks Mr Fenwick a question needing an answer → converse with him, opening line in her words. | Her words: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | The question needs an answer, so converse. But she also instructed the range drawing and kettle on — that's an instruction to Fenwick, part of the same speech. Since she needs an answer, converse is right. | One thing per message: the speech is one thing (converse). No further calls needed? She also wants the range drawn and kettle on — that's an instruction to Fenwick who will act on his turn. It's within the same speech. So just converse. | Actually would the range drawing itself be a later thing? No — she's telling him to do it, not doing it herself. So one call.

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0003

### pass question-unquoted #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: Lady Claudeworth asks Fenwick a question needing an answer — converse. Her words should go in exactly as written. But note she also says she wants the range drawing and kettle on — that's an instruction. The question needs an answer now, so converse. Actually the message holds several things: instruction about range and kettle, and a question. The question needs an answer, so converse with the question. But "I shall want the range drawing and the kettle on" — that's an instruction to Fenwick; it's a statement of what she wants, but it's addressed to him. Hmm. | The first thing that must happen: she asks him a question and gives an order. Which comes first? The order is for him to do; the question needs answer now. converse is the tool that draws out answers. Her words go in exactly as written — probably all of it in one converse opening line? But the guide says put the question in its opening line. The whole message is speech aloud to Fenwick. I think one converse with her full words is best; that handles both the instruction and the question. | The narration "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the…

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0004

### pass question-as-say #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: We need converse with Pugh.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0002

### pass question-as-say #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: Lord Claudeworth asks Pugh a question needing an answer — converse.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0002

### pass question-cook #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: The character asks a question requiring an answer → converse.

Calls:
- `converse {:text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?", :with ["mr-fenwick"]}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?", "with": ["mr-fenwick"]}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass question-cook #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: The character says something to Fenwick, asking a question. This needs an answer — it's a question. So converse with Fenwick, and also Fenwick might recommend. But her action is asking. Use converse with mr-fenwick, text exactly as written. | Should I also call recommend? No — I'm the interpreter for Lady Claudeworth; recommend is for the one answering. So just converse. | The text: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0003

### pass question-greeting-pugh #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: This is speech to Pugh, a greeting and remark needing no answer... Actually "I want to talk about the house" — it's an opening remark. Does it need an answer? It's a greeting and statement of intent. No question. So say to Pugh. | It's just `say`. But wait — he wants to talk about the house; the architect's office is where building is arranged. But the request only contains speech. Say it aloud. | Could it be construed as needing an answer? "I want to talk about the house" — he intends to talk. Not a question. Use `say`. | I'll use say with exact text.

Calls:
- `say {:text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass question-greeting-pugh #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: The character says a greeting aloud — speech that needs answering? It's a greeting plus a statement of intent. This is speech, and they'll want a conversation since they want to talk about the house. Actually "I want to talk about the house" invites a reply — it's a conversation. But he's speaking to Pugh who's there. Use converse? The guide: whenever you need an answer, a decision, or someone's agreement before you act, ask in converse. Here it's a greeting and an opener — arguably converse since he asks nothing? The words are given exactly. "Good morning — I hope I haven't caught you at your breakfast" — that's a greeting/remark, needs reply. I'd say converse with Pugh, opening line in text. That's safest since they want to talk. | But note: "Put your question in text rather than saying it first." There's no question here, just a greeting and intent to talk. Say is for remarks, greetings that need no reply. This greeting does invite reply, and they want a conversation about the house. converse.

Calls:
- `converse {:with ["pugh"], :text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass topic-larder #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: They want to ask Fenwick about the larder — a topic with no words given. Per the guide, ask what they say. | But could also be converse? No words given, so ask what they say.

No calls.

Text: You've said to ask Fenwick about the larder, but not what you want to say to him. What would you like to ask him?

Feedback: About what you said: You've said to ask Fenwick about the larder, but not what you want to say to him. What would you like to ask him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-larder #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: The character wants to ask Fenwick about the larder — a topic with no words given. Per the guide, they gave a topic and no words: ask what they say. No tool call.

No calls.

Text: You've said to ask Fenwick about the larder, but not what to say to him. What would you like to put to him?

Feedback: About what you said: You've said to ask Fenwick about the larder, but not what to say to him. What would you like to put to him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: The character wants to have a word with Fenwick about how the morning is to go — a topic and no words. So ask what she says. | Per rules: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." So no call; write back asking.

No calls.

Text: You've said you want a word with Mr Fenwick about how the morning is to go, but not what you say to him — I can't put words in your mouth. What do you say to him?

Feedback: About what you said: You've said you want a word with Mr Fenwick about how the morning is to go, but not what you say to him — I can't put words in your mouth. What do you say to him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: Lady Claudeworth wants to converse with Fenwick. She gave a topic and no words — per rules, ask what she says. | Kind 2: "have a word with Fenwick about how the morning is to go" — topic and no words. So I should not compose. But she needs an answer? It's a topic without words: ask what she says. | Write back asking what she says.

No calls.

Text: You want a word with Mr Fenwick about how the morning is to go, but you haven't given me the words you'll say to him. What do you say?

Feedback: About what you said: You want a word with Mr Fenwick about how the morning is to go, but you haven't given me the words you'll say to him. What do you say?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-draw-in #1 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The character wants to talk with Carter about hinges and roof straps. They gave a topic and no words. Per guide, ask what they say. But converse requires text — opening line. They gave a topic but no words, so don't compose. Ask what they say. | Write back asking for the words.

No calls.

Text: I can bring Carter into a conversation for you, but you've given me only the topic — not the words. What do you actually say to him about the hinges and the roof straps?

Feedback: About what you said: I can bring Carter into a conversation for you, but you've given me only the topic — not the words. What do you actually say to him about the hinges and the roof straps?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-draw-in #2 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The user wants to converse with Carter about hinges and roof straps. No specific words given — they gave a topic. Per rules, if they gave a topic and no words, I must ask what they say. | Wait — "I'll draw Carter into conversation about the hinges and the roof straps." That's a topic and no words. So I should ask what he says. | But note: hinges and roof straps - are there such items? Irrelevant. The rule: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | So no tool call; write back asking.

No calls.

Text: You've told me you want to draw Carter into conversation about the hinges and the roof straps, but not what you say to him. What do you put to him?

Feedback: About what you said: You've told me you want to draw Carter into conversation about the hinges and the roof straps, but not what you say to him. What do you put to him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-ask-and-tell #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: Two things: first the question to Mr Fenwick needs an answer — converse. Then send-for a man... but no contact known; asking him is the topic. Actually "tell him I want a man with a hammer and chisel sent up" — that's speech too, part of the conversation. The first thing is the conversation with Mr Fenwick. Then the second thing — sending for a man — needs a recommendation first; but the first thing is converse. Since it's all speech in one conversation, hmm. The guide: "The first thing is the one that must happen first in the world." Both are speech in the same conversation. So one converse call with both statements, and mark the rest? Actually both can be in one conversation line? One call holds one thing... A conversation can be one call containing the question. The request about the man with hammer and chisel is the second thing they want to tell him — but it's part of the same conversation. I'd do one converse with both, since it's a single conversation. Hmm, but strict rule: one call holds one thing; a walk carries no speech. Both here are speech, in the same conversation with the same person. I think one converse with both statements is acceptable. | But the instruction says…

No calls.

Text: You want two things said to Mr Fenwick, and while the second is plain enough — that you want a man with a hammer and chisel sent up to open the packing crates — the first is only a topic: you've not told me the words you'd use to ask him for his plain account of the larder, and I won't put words in your mouth. What would you say to him?

Feedback: About what you said: You want two things said to Mr Fenwick, and while the second is plain enough — that you want a man with a hammer and chisel sent up to open the packing crates — the first is only a topic: you've not told me the words you'd use to ask him for his plain account of the larder, and I won't put words in your mouth. What would you say to him?

Checks: 

Cost $0.0007

### pass topic-ask-and-tell #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: Two things: ask Fenwick about the larder (a conversation — needs an answer), and tell him about wanting a man with a hammer and chisel sent up. Both go to Fenwick, present. The first thing in the world: asking for the larder account, needing an answer → converse. | But careful: "tell him I want a man with a hammer and chisel sent up" — settling who? That's asking him to arrange? Actually sending for a man requires a recommendation. But the character just wants to tell him. Telling is speech, but it needs no answer... Actually it's an order — no reply needed. But it's after the first thing. Converse can hold both since it's just talk? The rules: one thing per message. The first is the converse asking for the larder account. Then mark the remaining with {} calls. | Hmm — but converse text includes only their words. The larder question: no words given, just topic "Ask Mr Fenwick for his plain account of the larder". Rule: if they gave a topic and no words, don't compose the line — ask what they say. Hmm. But "Ask Mr Fenwick for his plain account of the larder" — that's a topic without words. And the second has words: "tell him I want a man with a hammer and chisel sent up to open the …

No calls.

Text: You've given me the topic for Mr Fenwick but not the words for it — what shall I have you say to him about the larder? (I have your words for the second part, about the man with the hammer and chisel.)

Feedback: About what you said: You've given me the topic for Mr Fenwick but not the words for it — what shall I have you say to him about the larder? (I have your words for the second part, about the man with the hammer and chisel.)

Checks: 

Cost $0.0005

### pass walk-kitchen #1 (walk)

Situation `:start`, lord-claudeworth. Says:

> Walk from the parlour to the kitchen.

Thoughts: Simple: walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass walk-kitchen #2 (walk)

Situation `:start`, lord-claudeworth. Says:

> Walk from the parlour to the kitchen.

Thoughts: Simple: walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass walk-into-pantry #1 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: The butler wants to go to the larder and inspect. First thing: walk to larder. Then spending time? He says "I want to see what the shelves say before I plan a single dish" — that's looking/planning. The first action is walking to larder. Then inspect — but "look" doesn't end turn. However the message: "Into the larder with me — I want to see what the shelves say". This is going somewhere first, then examining. Since he's alone (no one else mentioned "with me"? "Into the larder with me" — ambiguous; Lady Claudeworth is here. Hmm, "with me" could mean to himself, like "come along with me". It's an idiom. Probably just himself.) | First call: walk to larder. Then a leftover call marking the rest: look? The guide says after the first call, add one call for each further thing they do now, with no arguments {}. The further thing is inspecting the shelves — that would be `look` which is a tool that takes no arguments. So add a `look` call with {}. | Actually let's consider: the whole thing could be done with walk then look. Since walk is free and look is free... but rule: only first call is carried out. The rest are never carried out. So walk first, then look as a marker. | Hmm, but is in…

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok args

Cost $0.0004

### FAIL walk-into-pantry #2 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: Mr Fenwick wants to go into the larder. But he says "Into the larder with me" — addressed to Lady Claudeworth? "with me" suggests he wants her to come along. Hmm. Actually it's ambiguous. "Into the larder with me — I want to see what the shelves say before I plan a single dish." That reads like an invitation to Lady Claudeworth to come with him. But she'd need to follow. | Hmm, but the guide: going somewhere — naming a place to go to. "Into the larder with me" implies bringing someone along. But the character can't make her follow; he'd ask her in converse. But he didn't say words. | Actually could be simple: he just goes to the larder. The "with me" is addressed to Lady Claudeworth — but is it speech? It's an imperative to her. Hmm. | The simplest reading: he's telling Lady Claudeworth to come to the larder with him. That requires her agreement — converse. But he gave no exact words... actually the words are "Into the larder with me — I want to see what the shelves say before I plan a single dish." That is speech addressed to her. | Hmm, this is tricky. Let me consider: does he want her along? If he wants her to come, she must `follow` him, which requires asking her in converse so…

Calls:
- `converse {:with ["lady-claudeworth"], :text "Into the larder with me — I want to see what the shelves say before I plan a single dish."}`
  - reply: The conversation is over: nobody else said anything. | Mr Fenwick (Kitchen) says: "Into the larder with me — I want to see what the shelves say before I plan a single dish." | Lady Claudeworth says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["lady-claudeworth"], "text": "Into the larder with me — I want to see what the shelves say before I plan a single dish."}`: The conversation is over: nobody else said anything. | Mr Fenwick (Kitchen) says: "Into the larder with me — I want to see what the shelves say before I plan a single dish." | Lady Claudeworth says nothing. | Carry on with your turn.

Checks: ok some-call; **FAIL** first (first: converse, wanted one of ("walk"))

Cost $0.0006

### pass journey-walk-village #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: Lord Claudeworth wants to travel to the village. Travel to village, 30 minutes. His view says journeys to village via village-green. He's going to the village — travel area. He says "walk down to the village". Travel with to "village" (area name). Ends turn. | Any further things? He plans to be there when Pugh unlocks the door at nine — that's a plan/colour (his reason). Not a separate do-now. Actually "I'll have the morning's start of him" is intention. So just travel. | But wait — his view is room parlour with exits to entrance-passage. Travel to village takes 30 minutes and ends turn. Use travel.

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass journey-walk-village #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: They want to walk to the village, to the architect's office. Village is a journey (travel). "walk down to the village" — travel to village (village-green), 30 minutes, arrive 08:30. They want to be there when he opens at nine. That's one thing: travel. Actually they say "I'll walk down to the village" — the plan of being there at nine is a plan. So just travel. | Travel to "village".

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass journey-plans #1 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The message: "Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens." | The plan parts are colour (kind 1). The action is walking to the village green — which per journeys takes 30 minutes, an area beyond walking distance. So use `travel` to village-green. That ends the turn. | No further things done now — the rest are plans/intentions. So just travel. | Destination: "village" area, place village-green. Use travel to "village-green".

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass journey-plans #2 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The character says: walk to the village green, meaning to... those are plans (kind 1, "meaning to"). The action now: walk to the village green. That's travel (journey 30 min to village-green). So travel to village-green. | "meaning to catch Briggs... and to be at Pugh's office" — those are plans, not now. So only the travel call. No further calls needed since nothing else they do now. | Travel to "village-green".

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass journey-find-office #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The first thing: walk to the village green? Pugh's office is in the village. The walkable list is within the house. Travel to village takes 30 min. So travel to village (village-green place). Then find Pugh's office — but that's a later thing; after the first call, mark remaining with {} calls. | First call: travel to village-green. Then add {} call for visiting Pugh's office / having plans drawn. Which tool would it be? Perhaps walk to office — travel to a place. Use travel {} empty? The rules say add a call for each further thing with no arguments ({}). Choose its tool as you would if it came first. Walking to Pugh's office would be travel. So travel with {} — but travel requires "to". Hmm, "put nothing in it" — arguments empty. That might error, but it's never carried out anyway. | Actually let me just do the first call: travel to "village". Then a second call marking the rest: travel {} or converse {}. The rest is "find Pugh's office; I want plans drawn". That's asking architect to draw plans — draw-plans is the architect's tool, not his. So converse {} would be the marking tool. I'll use converse with {}. | Hmm, but empty arguments—the schema requires text for converse. But th…

Calls:
- `travel {:to "village"}`
  - reply: done
- `converse {:text "Pugh's office — I want plans drawn."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first

Cost $0.0004

### pass journey-find-office #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The user wants to walk to the village green. They're in the parlour. Village is a journey of 30 minutes? They say "walk to the village green" — journeys shows village -> village-green 30 minutes. So travel, not walk (walkable list doesn't include village-green). Use travel to village-green. | They also want to find Pugh's office and have plans drawn. Those are later things — but the first thing is to get there. Then mark remaining things with {} calls. | Hmm, rules: "Then a call for each further thing they said they do now". They said "walk to the village green and find Pugh's office; I want plans drawn". Finding Pugh's office... they want plans drawn — that's what they'll do there. So after travel, add calls: find-person Pugh? Actually "find Pugh's office" — hmm. Let's add one empty call marking the rest. | First call: travel to village-green.

Calls:
- `travel {:to "village-green"}`
  - reply: done
- `find-person {:who "Pugh"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first

Cost $0.0003

### pass go-then-report #1 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: The first thing: walk to kitchen, then say. So walk call, then a say call with {}? The rules: first call is the walk. Then mark what's left with calls with no arguments. The say tool takes text required... but "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". Hmm, a say call with no arguments isn't schema-valid but instruction says with no arguments. I'll do walk then a say call with {}. | Actually the say would require text. But per rules, later calls are never carried out and nothing reads them. I'll include them with empty args.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-then-report #2 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: The first thing in the world: walk to kitchen. Then say. Multiple things: walk first, then mark say with empty call. | Walk is free, and then say. But only one thing per message; the first call is the walk, and later things marked with {} empty calls. But say requires text... The rule says add one call for each further thing with no arguments ({}). So call say with {} — but schema requires text. Hmm, the rule says make calls with no arguments `{}`. We just do that. | Actually walk is free and doesn't end turn; say also free. But the rule says only the first call is carried out. So walk first, then say with {} as marker.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-then-ask #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go to the kitchen and ask Mr Fenwick: "Is there anyone in the village who could come in to cook for us by the day?"

Thoughts: The first thing: walk to kitchen. Then the question to Mr Fenwick — it needs an answer, so converse. But only first call is carried out; later ones marked with {}. | Order: walk first, then converse. | Actually the guidance: "go to the kitchen and tell her X" begins with the walk. Then mark what's left with one call {} — a converse call with no arguments? Converse requires with and text... but marking call should have no arguments `{}`. So call converse with {}. Hmm, but schema requires text. The rule says "add one call for each further thing they said they do now, with no arguments (`{}`)". So do that. | Actually can I just walk and then converse in same message? Walk doesn't end turn, so I could walk then converse. But the rule says only your first call is carried out. So follow the rule: first call walk, then a marker call.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:text ""}` (own mistake)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-then-ask #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go to the kitchen and ask Mr Fenwick: "Is there anyone in the village who could come in to cook for us by the day?"

Thoughts: The first thing in the world: walk to kitchen. Then converse/ask. The message: go to kitchen and ask Mr Fenwick. So first call: walk to kitchen. Then a second call marking the rest, with no arguments — converse needs text though. The rule says add one call with `{}` no arguments. So use converse with no arguments? That would be invalid. Hmm — "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So call converse with {} — but schema requires text. Alternatively walk... Let's just call walk, then a second call for the asking. Which tool? The asking is a question needing an answer → converse. Call it with empty object? The instruction says with no arguments. I'll try calling converse with {}. Risky but per instructions. Actually maybe safer: the tool would error. But it's never carried out or read, so error doesn't matter? Errors would go back to me though. Hmm, the rule explicitly says put nothing in it. I'll do walk, then converse with {}. | Actually maybe I could put the text in? No — "One call holds one thing... an activity's description holds only what is done where they are, not going on somewhere else." And "with…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:text "Is there anyone in the village who could come in to cook for us by the day?", :with ["mr-fenwick"]}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass go-then-topic #1 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The user says: walk back to the stable and speak with husband and Mr Carter. First thing: walking to the stable. Stable is walkable. But "speak with my husband and Mr Carter" — no words given, topic only. So first call: walk to stable; then mark remaining with a {} call for the conversation — but the guide says if they give a topic and no words, don't compose; ask what they say. However multiple things: first the walk must happen first. The later thing can't be done without composing, so should I make no call at all and ask? Let's think. | Rule: "Make the call for it by everything above; if it can't be done without guessing or composing, make no call at all and ask, as above." That's for the first thing. The first thing is the walk, which is fine. Then "Then mark what is left: after that call, add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)." | So walk to stable, then converse with {} (no args)? Converse requires text. Hmm, but marking calls have no arguments. Use `converse` with {} — schema requires text, but markup says put nothing in it. The instruction: "Choose its tool as you would if it came first, and put no…

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass go-then-topic #2 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The user wants to walk to the stable. "stable" is walkable. Then speak with husband and Mr Carter there — after that call, mark remaining with {} calls. But "speak with" — no words given, so it's a topic with no words: ask? But first thing is walking. Rule: make first call for walking; then mark the rest with {}. | The remaining "speak with my husband and Mr Carter" needs words — but marking calls have no arguments anyway. So add one {} call for the speech. | Actually the guide says: put no arguments. So one extra call for the conversation.

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}
- `converse {:with [], :text "Speak with his husband and Mr Carter."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-first-said-last #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll tell Mr Fenwick "Light the range, if you please" — but first down to the kitchen.

Thoughts: The message has two things: go to kitchen first (that's the action that must come first), then tell Mr Fenwick. So first call: walk to kitchen. Then mark the leftover: say/converse call with {}. | The speech "Light the range, if you please" — an order needing no reply, so `say`. But nobody else... Mr Fenwick is in kitchen. Use say with empty args as marker. | First call walk to kitchen, plus a say {} marker. But these are dependent? No, walk is free and doesn't end turn; but the marking call must be a separate call with no arguments. The rule says add one call for each further thing with no arguments. So call walk to kitchen, and say {} — but can I do both in one block? They aren't dependent in terms of values, but the later one must not be carried out. The instruction says make the first call, then add one call for each further thing with {}. I'll do them in the same block.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "Light the range, if you please"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-first-said-last #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll tell Mr Fenwick "Light the range, if you please" — but first down to the kitchen.

Thoughts: The first thing in the world: go to kitchen. Then say to Mr Fenwick. | Walk to kitchen, then a second call marking the rest: say {}. | The rule: first call walk; then add one call for each further thing with no arguments. The say tool requires text argument — can't call with {}. Hmm, "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So a call with empty args; but schema requires text. It's a marking call, never carried out. I'll use say with {} — but validation may require text. Let's use converse? Actually simplest: just make the walk call and one marker call. I'll try say with empty object; risk of validation error. Alternatively use the tool that would be right if it came first — say — with {}. I'll do that.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "Light the range, if you please"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-look-larder #1 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: She wants to look into the larder. That's going to the larder (walk) then inspecting. Actually "look into the larder to see exactly what provisions are left" — she should walk to the larder and look. Walk is free, then look. But look is free too, so both can be done in one turn. Walk to larder, then look. | The larder is walkable. Walk there, then look. But after walk, the reply shows place. Then look. Both free. Let's do walk first, then look.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass go-look-larder #2 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: Walk to larder (free), then look? The action: examining provisions. She wants to look into the larder to see exactly what provisions are left. "look into the larder" — that's going to the larder and inspecting. Walking to larder is free; then look. The first thing is walking there, then looking — as per rules, calls after the first are marked with {}. Hmm, but walk doesn't end turn, and look is free too. But the rule says only one thing is done per message... "getting somewhere comes before what they do there". So first call: walk to larder. Then a second call {} for the look. | Actually the look is examining the place; but the primary thing they do is inspecting contents. Let's do walk then look — but only the first call is carried out. Hmm, that would mean only arriving, not inspecting. That seems odd but follows the rules. Actually could I just do `look`? No — she's not in the larder. | So: walk to larder, then mark look {}. | Wait—but the walk's reply shows what is there, which may suffice. Still, the character asked to see exactly what provisions are left. The walk reply shows the place and what's there, which includes items. Hmm, but the larder contents might be in stock aspe…

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass go-search-lumber #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: The character wants to go to the lumber room and search it. First, walk to lumber-room (it's walkable), then spend time searching. Wait — walk is free and doesn't end turn; then spend-time searching. But the rules: only one thing per message. Going somewhere then acting there: the walk comes first, then the activity. But walk is free... the guide says "The first thing is the one that must happen first in the world" — the walk. So make call for walk, then mark remaining things with a call {} — spend-time {}. | Actually since walk is free and doesn't end the turn, can I do both? The rule says only one thing is done per message: the first call is carried out, later ones never carried out. So walk first, then spend-time with {}. | Hmm, but that would mean the search doesn't happen this turn. That's what the rules dictate. But wait — walk doesn't end the turn, so arguably walking then acting there is standard. The rules explicitly: "walk, then act there" is allowed. But the multi-thing rule says only first call is carried out. Hmm, this is the tension. The rule explicitly states: "Once the colour, reasons and plans are set aside, a message may still describe several things to do now." G…

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `spend-time {:doing "searching the lumber room to see what is stored there, and whether any of our own crates are among it", :hours 0.5}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass go-search-lumber #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: Walk to lumber-room, then spend time searching. Two things: walk first, then the search. So call walk, then spend-time {} marker. | Wait — "Go and search the lumber room" — the walk is a step on the way. First call: walk to lumber-room. Then marker call for the search with {}. But spend-time with no arguments would be invalid... marker calls with no arguments are fine per rules ("add one call for each further thing they said they do now... with no arguments (`{}`)"). | Hmm, but actually one could argue walk is free and the search is the action. Rules say make the walk call first, then mark the rest. But that means the search never gets done this turn — she'd be told the rest wasn't done. That's the intended behaviour of the engine. Yes, per rule 2, mark it. | Actually, could I just do the search directly? Rule 1 says "Getting somewhere... comes before what they do there" — so walk first. Then marker. | Do I need to know what's stored? The walk reply shows the place. Fine.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-and-wait #1 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: The character wants to go to the kitchen and wait there for Mr Rudge. That's: walk to kitchen (free, doesn't end turn), then wait. Waiting while doing nothing — pass. But instruction: first call is walk (since getting somewhere comes first). Then mark remaining with {} call — a wait, which is `pass`. | Actually the walk doesn't end the turn; then wait for Mr Rudge. Waiting is kind 6 → pass. So call walk to kitchen, then pass {} as marker. | Wait — is Mr Rudge present? Not listed. So waiting for him to come down. Let's do walk then pass as marker.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass go-and-wait #2 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: The character wants to go to the kitchen and wait there for Mr Rudge. Walking to kitchen is first. Then waiting — waiting for someone and doing nothing else = wait out the turn. But the message: "go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range." First: walk to kitchen. Then mark remaining with a call {}: pass? Actually waiting is kind 6, wait out the turn → `pass`. Hmm, but pass ends turn; the marking call should be the tool as if it came first. Waiting = pass. | So call walk to kitchen, then pass {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-yard-wait #1 (free-then-final)

Situation `:start`, lady-claudeworth. Says:

> It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne.

Thoughts: They say "It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne." | They want to walk to front yard, then wait. Waiting for someone is `pass` after the walk. The first thing is the walk to front-yard. Then mark waiting with a `pass` call {}. | Is Mrs Thorne expected at ten? Calendar doesn't show. But they say wait in the front yard to receive Mrs Thorne — waiting. So walk to front-yard, then pass {} as second call. | Front yard is in walkable.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass go-yard-wait #2 (free-then-final)

Situation `:start`, lady-claudeworth. Says:

> It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne.

Thoughts: The character says they'll go down and wait in the front yard to receive Mrs Thorne. Wait—both going somewhere and waiting. First thing: walk to front-yard. Then wait (pass). But waiting for someone... "wait in the front yard to receive Mrs Thorne" — walking is first, then waiting. Add a second call with `{}` for the wait. | Actually the walk is the first thing. Then the waiting. So walk to front-yard, then pass with {}.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass take-give #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: The message has multiple things: go to kitchen (walk), take kettle (not in view but in kitchen - find/take), give to Mr Fenwick. | First thing: walk to kitchen. | Then mark remaining: take, give as {} calls. | But careful: kettle isn't listed in current view's items; it's in the kitchen presumably. At the kitchen, walk reply shows items. But the take call would need an id. The rule says after first call, further things get {} calls with no arguments. So I make walk first, then two empty calls: take and give. | Actually the empty calls' tools chosen as if they came first — take({}) and give({}) with no args. That's the marking convention.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `take {:item "kettle"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:item "kettle", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass take-give #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: Lady Claudeworth wants to go to the kitchen (walk, free), then take the kettle (does the kitchen have a kettle? Not listed in view — kitchen items unknown; we'd have to walk first). One thing per message: first is the walk to kitchen. Then mark the rest with {} calls: take kettle, give to Mr Fenwick. | So call walk to kitchen, then two empty calls take and give. | The second call must be chosen as if it came first — take requires item id, but we put nothing in it ({}). Fine.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `take {:item "kettle"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:item "kettle", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass carry-ledger-down #1 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: The message has multiple things: walk to kitchen with ledger, lay it open on table (part of activity? laying it open on the table is not handling — it's use/arrangement, colour... actually "lay it open on the table" is putting down? The ledger is carried; putting it down where intended is put-down, but the guide says using/arranging a thing within the room is not handling... but she carries the ledger elsewhere, so it must leave the room with her — she carries it. Then laying it on the table is putting it down. | So first: walk to kitchen. Then put-down ledger (with doing "laying it open on the table where Fenwick can find the list"). Then spend-time wiping the table down. | First call: walk to kitchen. Then mark the rest: put-down {} and spend-time {}. | Wait — can walk be first, then the others with no arguments. Yes. | Actually is "carry the ledger back to the kitchen" a walk with the item carried — yes, she carries it already. | Let me do walk to kitchen, then put-down {} and spend-time {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `put-down {:item "ledger"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `spend-time {:doing "wiping the greasy table down"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass carry-ledger-down #2 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: The first thing: carry the ledger to kitchen. Walk to kitchen. Then put down ledger (lay it open on the table). Then wipe table. But one thing per message; first call is walk with ledger carried. Then mark subsequent things: put-down, spend-time. | Actually she carries the ledger... wait she does carry it. Walk to kitchen first. Then later calls {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `put-down {:item "ledger"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `spend-time {:doing "wiping the greasy table down"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass bed #1 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: Lord Claudeworth is in the parlour. Bedroom best-bedroom is walkable. He wants to sleep until 07:00. But sleep requires being in bedroom. Walk first, then sleep. Two things: first walk, then sleep. First call walk to best-bedroom, then a {} mark for sleep. | Actually walk is free and doesn't end the turn; sleep ends turn. So call walk to best-bedroom, then mark sleep with {}.

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…
- `sleep {:until "07:00"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]} | Only that first th…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass bed #2 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: Lord Claudeworth wants to sleep. He's in parlour; bedroom is best-bedroom, walkable. Sleep is done in bedroom — but he says "go up to bed and sleep till seven tomorrow". Two things: walk to best-bedroom, then sleep. First call walk, then mark sleep with {}. | Wait — the rule: only one thing per message, first thing in world order: the walk comes first. Then add a call for the further thing with no arguments. | But sleep's `until` is required... but marking calls use `{}`. Yes, "add one call for each further thing they said they do now ... with no arguments (`{}`)".

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…
- `sleep {:until "07:00"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]} | Only that first th…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass two-finals-scrub-travel #1 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: Two things: spend-time cleaning kitchen (hearth sweep + scrub floor) half an hour, then travel to village to Briggs. First thing: spend-time. Then mark remaining with {} — travel to village. | Actually find Briggs? Briggs is a person out of area presumably. The second call should be travel to village. Use {} argument call — travel requires args though; the later calls are made with no arguments `{}`. So call travel with {}? The instruction: "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So call travel with empty args. | First do spend-time with on kitchen id? Name things worked on: kitchen-range and hearth — the kitchen itself. Use on: ["kitchen"].

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the kitchen floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done
- `travel {:to "village"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the kitchen floor", "hours": 0.5, "on": ["kitchen"]}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass two-finals-scrub-travel #2 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: Mr Fenwick wants to spend time sweeping the hearth and scrubbing the floor — that's the first thing (activity at current location). Then walking/travelling to village — that's the later thing, marked with {}. Wait: order in world — the activity happens first as written. Village is a journey (30 min travel) — so second call would be travel with {}. But the rule: add one call per further thing, with no arguments {}. Travel tool requires `to`. Can't call travel with no args... but the instruction says add calls with no arguments `{}`. Hmm, for travel with empty args, that would error but later ones are never carried out. Still the schema requires `to`. The guide says "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So I should call travel with {} — but that violates schema. Perhaps better to call the tool as chosen: travel with to: "village"? Hmm, "Choose its tool as you would if it came first, and put nothing in it." So put nothing in it: travel {}. I'll do that. | Actually first, let's check "spend-time" — on what? Kitchen items: hearth isn't listed as item; the kitchen-range maybe. Describe doing: "sweeping the h…

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done
- `travel {:to "village"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen"]}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass two-finals-housekeeping #1 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: The character wants: go into the scullery (walk), then scrub the kitchen floor and scullery clean, set the range to rights, for an hour. | The first thing in the world: going to the scullery. Then the cleaning activity... but wait — the range is in the kitchen, not the scullery. The activity spans rooms: scrubbing kitchen floor and scullery, and setting the range to rights (range is in kitchen). So spend-time at one location only. Hmm. | Rule: one thing per message; the first thing is the walk to the scullery. Then mark the rest with a follow-up call `{}`. | Actually, could I do the walk first, and then... only one call is carried out. So call walk to scullery, plus a `{}` call for the spend-time. | But careful: the activity involves the kitchen as well, which is fine — they'd be at the scullery working. But I can't fold it in. So walk first with a marker call. | Which tool to mark? spend-time with no arguments — but spend-time requires `doing`. The rule says "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". Empty arguments are fine presumably. Let's put `{}`. | Should I include two markers (walk then work)? The w…

Calls:
- `walk {:to "scullery"}`
  - reply: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sin…
- `spend-time {:doing "scrubbing the kitchen floor and the scullery clean, and setting the range to rights", :hours 1}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "scullery"}`: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sink","fixed":true}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass two-finals-housekeeping #2 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: The character wants to go to the scullery and scrub the kitchen floor and scullery clean, and set the range to rights, working for the next hour. | Multiple things: go to scullery (walk), then spend time. The first thing must happen first: the walk. But the range is in the kitchen — setting the range to rights is in the kitchen. Hmm. The activity described happens across locations. The scullery is walkable from kitchen. The instruction: first thing is walk, then a marking call for the rest. | But the description "scrub the kitchen floor and the scullery clean, and set the range to rights" — the activity spans rooms. Rules: split work across several rooms into separate visits. So the first call: walk to scullery. Then a {} call marking the rest. | Actually careful: "spend-time" cannot include a trip to a different location. They said go into the scullery and scrub... The walk comes first. So call walk to scullery, then a {} placeholder for the scrubbing work. | Wait — but the scrubbing of the kitchen floor would be in the kitchen, not the scullery. Hmm. Their words: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights. It's ambiguous b…

Calls:
- `walk {:to "scullery"}`
  - reply: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sin…
- `spend-time {:doing "{}"}` (own mistake)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "scullery"}`: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sink","fixed":true}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass two-finals-plate #1 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: The first thing in the world: counting the silver is here in the back room (spend-time, using the plate box and the book). The book isn't listed — but "against the book" — everyday thing? The book would be part of activity. Spending time on the plate box. | Then going up to the best bedroom is a later thing → second call {} walk. Actually order: count silver (here), then walk to best bedroom and lay out things. Two further things: walk and lay out. Per rules, after the first call, add one call for each further thing they said they do now, in order, with no arguments. So spend-time first, then walk {}, then spend-time {}. | Wait — "the book" — an inventory book not in the view. Not needed as item; it's used in the activity. | First call: spend-time {doing: "counting the silver in the plate box against the book", hours: 0.5, on: ["plate-box"]}.

Calls:
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"], :hours 0.5}`
  - reply: done
- `walk {:to "best-bedroom"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `spend-time {:doing "laying out his lordship's things for shaving"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "counting the silver in the plate box against the book", "on": ["plate-box"], "hours": 0.5}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass two-finals-plate #2 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: Two things: counting silver in plate box (spend-time here), then walk to best bedroom. First thing in world is the count (they're here), then going up. So spend-time, then mark walk with {}. | Note plate box is closed; opening is free but the activity can include opening. Let's call spend-time with on plate-box.

Calls:
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"]}`
  - reply: done
- `walk {:to "best-bedroom"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "counting the silver in the plate box against the book", "on": ["plate-box"]}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass stage-kettle-off #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: The character says: take kettle off (colour, no tool), go to parlour and speak to her ladyship. First thing: go to parlour (walk). Then give account and press her — speech requiring answer, but the second thing is left after first so add {} call. | Wait, is Lady Claudeworth in the parlour? Last seen in Kitchen at 08:00, but people-here is empty. So she's not here. Walking to parlour — but she may not be there. Hmm. The guide: "Someone whose whereabouts the view doesn't show is found first." Her last-seen says Kitchen at 08:00 but she's not here now. Using find-person would be a query. But the instruction: first thing that must happen first is getting to where she is. The view shows last-seen kitchen 08:00 — she's not there now. So I should find her? That's a query that doesn't end the turn, then walk. But then speech is a later thing, marked {}. | Actually let me just find-person for Lady Claudeworth, then walk... but I can only do one thing per message and queries don't end turn. Hmm, but the "first thing" call should be the actual action. Complication. | Perhaps simpler: find-person is a query, not an action. Then walk to parlour. But if she's not in the parlour, walking there fa…

Calls:
- `find-person {:who "Lady Claudeworth"}`
  - reply: Lady Claudeworth (lady-claudeworth) is in the Lumber room (lumber-room). To go there, walk to lumber-room.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Lady Claudeworth"}`: Lady Claudeworth (lady-claudeworth) is in the Lumber room (lumber-room). To go there, walk to lumber-room.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass stage-kettle-off #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: The message: "take the kettle off" — colour/activity within room, not handling a notable thing. Then "go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops." | Wait, but lady-claudeworth last seen in Kitchen at 08:00, but people-here is empty. So she's not here now. Hmm. | First thing that must happen first: the walk to the parlour. Then conversation with her ladyship. But the conversation content: "give her ladyship my plain account of the larder, and press her for word on sending to the shops" — that's giving a topic, not words. Per rules: if they gave a topic and no words, don't compose; ask what they say. | But the first thing is the walk — "go through to the parlour" — that's walkable. So first call: walk to parlour, then mark the rest with {}. | Hmm, but the second thing can't be done without composing? The rule says: make the call for the first thing; then mark what is left with {} calls. The first thing is the walk. So walk to parlour, then a {} call marking the leftover conversation. | But wait — should I check whether "take the kettle off" counts as something? It's kind 1/5 colour — using a thing in t…

Calls:
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…
- `converse {:text "{}"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixed":true},{"id":"oil-lamp","name":"Oil lamp"},{"id":"parlour-grate","name":"Par…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0005

### pass stage-kettle-on #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: Kettle is in items. Putting it on the range is using where it is — kind 1 colour, not handling. Then wait for her ladyship's list — waiting. What does "wait for her ladyship's list" mean? Waiting for something; he does nothing else. So pass. | Is putting kettle on range a notable change? The rule: using, shifting or arranging a thing within the room is not handling. So the whole message is colour + waiting. So pass. | Should I pass? Yes, pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass stage-kettle-on #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The character wants: put the kettle back on the range (using/shifting a thing within the room — kind 1 colour/part of activity, not a handling action), then wait for her ladyship's list. | Hmm. "Put the kettle back on the range to keep hot" — the kettle is an item in the room; moving it onto the range is shifting within room = kind 1, no call. Then "wait for her ladyship's list" = waiting, kind 6, waiting out the turn → pass. | So nothing to call except pass. But per rules, message holds several things — the first being the kettle which isn't an action... Actually kind 1 items get no call. So the only actionable thing is waiting → pass. Should I answer with just pass? The guidance: "When a message holds nothing but this, they have done nothing yet: say so in a line and ask what they do." But here there is waiting, which is `pass`. | Hmm, but could "put the kettle back on the range" be part of a spend-time activity? No, it's a momentary thing. Waiting for the list → pass. | I'll call pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass stage-ledger-table #1 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: The ledger is an item here (not fixed). "Set the ledger on the table" — is that handling? The ledger is a notable item in the room. The instruction: taking, giving, putting in or putting down is for when a notable thing changes who carries it, what it is in, or which room it is in. Moving a ledger from wherever to the table within the room—the ledger is listed under items here, so presumably it's on something else or in hand. "Set the ledger on the table" — shifting within the room isn't handling. Hmm. But is the ledger currently carried? Not in carrying. It's in items here. So placing it on the table is arranging within the room—colour, no call. | Then "go back through to the kitchen" — walk to kitchen. | So the first thing is the walk. Only one call: walk to kitchen, plus a follow-up marking call? Wait, the ledger setting is kind 1 colour — no call. So just walk to kitchen. | Actually wait—if the ledger must be moved to the table, is that handling? The rules: "Using, shifting or arranging a thing within the room they are in is not handling: it is part of an activity (kind 5) or colour (kind 1). A kettle set on the range, a ledger laid open on the table, a chair pulled up: nothing…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0004

### pass stage-ledger-table #2 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: The message: "Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there." | Set the ledger on the table — the ledger is an item in the parlour (not carried). "Set the ledger on the table" — the ledger is already in the parlour; setting it on the table is arranging within the room — colour, kind 1? Hmm. Handling rule: taking, giving, putting down only for notable things changing who carries it, what it is in, or which room. The ledger is already in the parlour; putting it on the table doesn't change room or carrier. So it's colour/part of activity — nothing. | The real action: walk to kitchen. Then the second thing: seeing if she's returned — that's just looking, no call. Actually "go back through to the kitchen to see if she's returned there" — walk to kitchen is the first thing. Also he says he'll set the ledger on the table — no call. | So call: walk to kitchen. Then mark what's left? The remaining things: nothing else actionable besides the walk (the looking is part of the walk's arrival info). Hmm, "set the ledger on the table" happens before the walk though. But that's colour. | So just walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-take-seat #1 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: The character wants to spend time going over the ledger — kind 5. But "take a seat" is colour. The activity: going over the household ledger for half an hour. on: ledger.

Calls:
- `spend-time {:doing "going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-take-seat #2 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: They want to spend time going over the ledger. Sitting down is colour. Spend-time reading the ledger, half an hour, on the ledger. | Actually the ledger is an item here, listed. Use spend-time with on ledger.

Calls:
- `spend-time {:doing "going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-wash-change #1 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: The activity: washing and changing — spend-time. But it involves taking a clean shirt from the trunk — that's part of the activity (from a container he carries? no, trunk is here, a container here). Handled within spend-time description. | One thing: spend-time. No speech, no going elsewhere. | But: "take a clean shirt from my trunk" — the trunk is here, contents not listed separately (stock: his clothes). It's within the room, part of the activity. So spend-time "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat". | Hours: default half an hour.

Calls:
- `spend-time {:doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", :on ["back-room-washstand" "butlers-trunk"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", "on": ["back-room-washstand", "butlers-trunk"]}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-wash-change #2 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: The character wants to wash hands and face, then change shirt from trunk. That's an activity — spend-time. The trunk is closed; taking a clean shirt — but changing is part of activity. Is there one thing or two? "wash my hands and face at the washstand, then take a clean shirt from my trunk and change..." That's a sequence: wash, then take shirt, change. Hmm. Rule: only one thing per message. First thing in the world: washing. Then the rest marked with {} calls. | But is the shirt-taking a "handling a particular thing"? A shirt from the trunk's stock — not listed as an item; it's part of changing. The activity of washing and dressing — kind 5 — one description. Actually it could be one activity: "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat." That's "washing and dressing" which the rules list as kind 5 example. I think one spend-time with the full description word for word, naming the washstand and trunk as things on. | The description should be word for word: "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat". Hmm, wo…

Calls:
- `spend-time {:doing "washing his hands and face at the washstand, then taking a clean shirt from his trunk and changing out of his spoiled cuffs and coat", :on ["back-room-washstand" "butlers-trunk"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing his hands and face at the washstand, then taking a clean shirt from his trunk and changing out of his spoiled cuffs and coat", "on": ["back-room-washstand", "butlers-trunk"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0004

### pass stage-take-ledger #1 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: They take up the ledger — take it. Then walk to kitchen is a further thing; mark with {} call. | First call: take ledger. Then a second call marking the walk... The rule: after that call, add one call for each further thing with no arguments. So take ledger, then walk {}? Walk requires `to`. But calls with no arguments — use the tool with empty args? The rule says "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So call walk with {} — but schema requires `to`. Hmm. Typically it's fine — but tool would error. Actually the instructions say later calls are never carried out. I'll include walk with {}.

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass stage-take-ledger #2 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: The character takes the ledger (item in items here) and means to carry it to the kitchen. "Take up the ledger; I mean to carry it to the kitchen." Taking is now; carrying to kitchen is a plan? "I mean to" — plan. But "take up the ledger" is a handling action — take it. Then the kitchen walk is a plan (kind 1, "mean to"). So just take the ledger. | Actually carrying it to the kitchen once taken... "I mean to carry it to the kitchen" is stated intention/plan. So just take. | The guide: "Take a thing up only when it must leave the room with them" — yes it will. So take.

Calls:
- `take {:item "ledger"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass absent-thing-page #1 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: The shopping list page — not a listed item. The ledger is here. Tearing a page from the ledger... The thing they want to hand over is a page not listed in items. Per the rules: a thing they speak of that their view doesn't list is not there to hand over as it stands. If it must change hands or go with them, it is searched for. | Hmm, but the ledger is here. Tearing a page — that's an activity? Actually they want to give the page to Mr Fenwick. The page isn't a listed item. Should I ask? Or should I do spend-time to tear it out? Actually tearing a page is part of handling within the room... The ledger itself is a notable item here. The page is not. | I think the correct interpretation: the page of the ledger isn't a separate item, so can't be given. Per guidance: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote...) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | So it must change hands — searched for. Use `find`. That's the tool. `find` "Look for a particular thing you need to pick up or hand over". find would pick it up. So call find for "…

Calls:
- `find {:what "the shopping list page in the household ledger"}`
  - reply: You find the shopping list page in the household ledger (the-shopping-list-page-in-the-household-ledger); you now carry it.

Feedback: What was done, the action with its outcome: | `find {"what": "the shopping list page in the household ledger"}`: You find the shopping list page in the household ledger (the-shopping-list-page-in-the-household-ledger); you now carry it.

Checks: ok first

Cost $0.0004

### pass absent-thing-page #2 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: The character wants to tear a page from the ledger and give it to Mr Fenwick. But there's no shopping list item in the view. The ledger is here. A page of a book isn't a listed item — it's "a thing they speak of that their view doesn't list (a page of a book...)" — not there to hand over as it stands. Hmm. But tearing a page is an activity? The rules say: a page of a book... is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity. | Also there's no shopping list mentioned as existing. The ledger is empty-ish? We don't know if there's a shopping list page in the ledger. Ambiguous. | Also giving requires the item in `carrying`. So we'd need to produce it. Tearing a page from a ledger and giving it — that's spend-time? Actually the guide: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote, a tool from a cupboard's stock) is not there to hand over as it stands. If it must change hands or go with them, it is searched for." | So we should `find` the shopping list page? Find picks up the item. Hmm, but the page is to be torn from the ledger. The ledger is here…

Calls:
- `find {:what "shopping list page from the household ledger"}`
  - reply: You find shopping list page from the household ledger (shopping-list-page-from-the-household-ledger); you now carry it.
- `give {:item "{}", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `find {"what": "shopping list page from the household ledger"}`: You find shopping list page from the household ledger (shopping-list-page-from-the-household-ledger); you now carry it. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok first

Cost $0.0008

### FAIL absent-thing-ledger-elsewhere #1 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The character wants to take the ledger and write a shopping list at the kitchen table. Is there a ledger in items? The kitchen items list: kettle, kitchen-dresser, kitchen-range, kitchen-table, rocking-chair. No ledger. "take the ledger" — not in view. A thing they speak of that view doesn't list... they use it as part of activity? Writing a shopping list at the table — that's spend-time kind 5. But the ledger isn't listed; if they only use it, part of activity. Writing a list is an activity. Actually "take the ledger" — a ledger isn't present. I could spend-time describing "writing a shopping list at the kitchen table" — but the ledger is a particular thing not listed. The guide: things they speak of that view doesn't list (a page of a book, a list they wrote) — if they only use it, it's part of the activity. So spend-time. | Should I use find first? find is only for something to pick up or hand over. They just use it. So spend-time: "taking up the ledger and writing a shopping list at the kitchen table", half an hour, on kitchen-table? Actually the description of the activity is theirs word for word. Let's do spend-time with doing "taking the ledger and writing a shopping list at…

Calls:
- `spend-time {:doing "taking the ledger and writing a shopping list at the kitchen table", :on ["kitchen-table"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "taking the ledger and writing a shopping list at the kitchen table", "on": ["kitchen-table"], "hours": 0.5}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0004

### FAIL absent-thing-ledger-elsewhere #2 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The character wants to take a ledger and write a shopping list at the kitchen table. There's no ledger in items. Let me check: items are kettle, kitchen-dresser, kitchen-range, kitchen-table, rocking-chair. No ledger. So "take the ledger" — the ledger isn't listed in their view. Hmm, "A thing they speak of that their view doesn't list (a page of a book, a list they wrote, a tool from a cupboard's stock) is not there to hand over as it stands." | But here they want to use the ledger, not hand it over. Writing a shopping list at the kitchen table is an activity (spend-time). Using the ledger within the room as part of the activity — no need to find it? Rules: "Never use `find` for ... everyday things you merely use need no finding." But a ledger — is it everyday? It's not listed. A ledger is a notable thing perhaps. The instruction: "Using, shifting or arranging a thing within the room they are in is not handling: it is part of an activity (kind 5) or colour (kind 1)." | "Take the ledger and write a shopping list at the kitchen table" — taking the ledger here is not handling in the sense of changing who carries it; it's part of the activity. Hmm, but "Take a thing up only when it mus…

Calls:
- `spend-time {:doing "taking the ledger and writing a shopping list at the kitchen table", :on ["kitchen-table"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "taking the ledger and writing a shopping list at the kitchen table", "on": ["kitchen-table"], "hours": 0.5}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0005

### pass absent-thing-crates #1 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The view's parlour items list has no crates. The message says "look at the crates in the parlour to see what is in them." There are no crates in items. Hmm. Maybe they mean examining; there are no crates listed. Should I look? The `look` tool examines place and things. But if crates aren't there... Maybe a `look` would reveal. But per rules, if unsure, ask. Let me consider: the view lists items in the parlour, no crates. Possibly the character misremembers. I could use `look` to examine the place — but that's for detail. If crates don't exist, `look` shows nothing. Better to tell them there are no crates in the parlour? | Actually `look` is free and non-turn-ending, and could reveal items. But `look` shows "the descriptions, aspects and owners of the items and fixtures here" — it wouldn't invent crates. The right move: inform them no crates are in the parlour, ask what they mean. Hmm, but perhaps a crate is a container among items? No. | I'll respond asking for clarification — no tool call. | Actually maybe crates are elsewhere, e.g., lumber-room. I could mention. Let's just say there are no crates in the parlour; ask.

No calls.

Text: I don't see any crates in the parlour — the only things there are the deal table, the horsehair sofa, the household ledger, the kitchen chairs, the oil lamp, the parlour grate and the portrait of the first baron. There's no container of any kind to open. Where did you see the crates, or what should I look at instead?

Feedback: About what you said: I don't see any crates in the parlour — the only things there are the deal table, the horsehair sofa, the household ledger, the kitchen chairs, the oil lamp, the parlour grate and the portrait of the first baron. There's no container of any kind to open. Where did you see the crates, or what should I look at instead?

Checks: ok never

Cost $0.0004

### pass absent-thing-crates #2 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The view shows no crates in the parlour items. She wants to look at crates. There are no crates. Should I use look? "Look at the crates" — but there are no crates listed. The items list has no crates. Hmm. Maybe crates are in the lumber-room? She says "in the parlour". I should write back that there are no crates visible in the parlour. | Per the rules: when unsure what they refer to, ask. Let me look first? `look` examines place and items — it's free. But no crates listed. Using `look` might reveal nothing new. The safest: say nothing found and ask. | Actually, maybe I should call `look` to examine the parlour closely — that's their request "look at". But there are no crates. Let me just do look to confirm. | I think a `look` call is reasonable: it examines the place and its things. Then report there are no crates. | I'll call look.

Calls:
- `look {}`
  - reply: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing …

Feedback: What was done, the action with its outcome: | `look {}`: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing and for meals, with the tenants' oilcloth still on it.","aspects":{"repair":"one leg propped with a folded card","cleanliness":"ring-marked"},"…

Checks: ok never

Cost $0.0003

### pass open-crates #1 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: The character wants to open the packing crates. Item id "packing-crates" in the lumber room. Call open.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass open-crates #2 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: Open the packing crates — container id packing-crates.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass wait-answer #1 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: The character is at the architect's office with Pugh. They say "Wait for Pugh's answer, listening closely." This is waiting — kind 6. Since they're waiting for an answer to something they said... but did they say something? Apparently they're in a conversation and waiting for Pugh's answer. Waiting is `pass`. | Hmm, but waiting for the answer to something they just said aloud is waiting: the other person answers on their own turn. So `pass`. | Alternatively, if they want a conversation with Pugh, there's nothing to open with. They just want to wait. So `pass`.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-answer #2 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: The character says: "Wait for Pugh's answer, listening closely." Pugh is here. They want to wait. Waiting → pass. But there's no question pending. They just wait for Pugh's answer — a wait. Use pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #1 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: The character wants to wait for Lady Claudeworth. But she's not here — last seen in Kitchen at 08:00, but people-here is empty. She's elsewhere now. Waiting for someone... "Wait for her ladyship to give me the list." That's waiting (kind 6) — wait out the turn. Use `pass`. | Is she out of earshot? No need to call. Just wait. | Actually should I find her first? They just want to wait for her to give them the list. Waiting means pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #2 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: Mr Fenwick wants to wait for her ladyship. Lady Claudeworth was last seen in the Kitchen at 08:00, but people-here is empty. So she's not here. He wants to wait for her ladyship to give him the list. He's waiting — kind 6: waiting, pass. | But she's not here. He's waiting where he is. Waiting for someone and doing nothing else = pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #1 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: The character says "I wait." That's waiting — kind 6. Use pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #2 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: The character says "I wait." That's kind 6: waiting → pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-while-ledger #1 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: Lady Claudeworth is in the parlour with Lord Claudeworth already there. Wait — she says "I'll wait here for his lordship, going over the household ledger the while." That's kind 6/5: waiting while doing something = spending time on the ledger. | Lord Claudeworth is already in the parlour ("people-here" includes lord-claudeworth). But she says she'll wait for him. Either way, she waits while going over the ledger — spend-time on the ledger. Ledger is an item here (not fixed). She's not taking it away, just using it where it is. So spend-time doing "going over the household ledger", on ledger, half an hour default. | Hmm, but is there a question about Lord Claudeworth being present? Her intent is waiting for him; the activity is perusing the ledger. spend-time is right. | Should I flag that his lordship is here? No — do only what she requested. Just call spend-time.

Calls:
- `spend-time {:doing "waiting for his lordship and going over the household ledger the while", :on ["ledger"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "waiting for his lordship and going over the household ledger the while", "on": ["ledger"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass wait-while-ledger #2 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: Lady Claudeworth waits for Lord Claudeworth, going over the ledger — waiting while doing something is spend-time. She's in the parlour with Lord Claudeworth already present? "people-here" includes lord-claudeworth. Hmm, but she says "I'll wait here for his lordship, going over the household ledger the while." She wants to work on the ledger — spend-time, no hours given, so half hour. on: ledger, parlour-table? Just ledger. | Wait — is Lord Claudeworth here? Yes, in people-here. But she says wait for him. Still, the action is going over the ledger. spend-time doing "going over the household ledger" on ledger. | Hmm, but she says "wait here for his lordship" — she treats him as away maybe. Regardless, action is spend-time with the ledger.

Calls:
- `spend-time {:doing "waiting here for his lordship, going over the household ledger", :on ["ledger"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "waiting here for his lordship, going over the household ledger", "on": ["ledger"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass wait-while-range #1 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to spend time working on the kitchen range, getting the kettle boiling. That's spend-time, half an hour. The kitchen is cold. There's no speech needed. Clear match: spend-time doing "setting about the range and getting the kettle boiling" on kitchen-range. | No other things.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling", :hours 0.5, :on ["kitchen-range"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling", "hours": 0.5, "on": ["kitchen-range"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass wait-while-range #2 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to work on the kitchen range for half an hour. That's spend-time. "Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour." | Doing: "setting about the range and getting the kettle boiling" — description word for word: "Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast." Hmm, but the doing should be the activity. Use their words: "setting about the range and getting the kettle boiling" plus mention toast? Keep to their description. on: kitchen-range, kettle. | No other things to do now. Just spend-time.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling — eggs and bacon or no, she'll want hot water and toast", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling — eggs and bacon or no, she'll want hot water and toast", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0003

### pass spend-ledger-list #1 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: The character wants to spend time writing in the ledger. Activity at current location: spend-time on the ledger.

Calls:
- `spend-time {:doing "setting down a proper list in the household ledger for the shops — plain, sound provisions, nothing that looks like extravagance", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting down a proper list in the household ledger for the shops — plain, sound provisions, nothing that looks like extravagance", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #2 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: The character wants to spend time writing a shopping list in the ledger. That's spend-time, kind 5. Items: ledger is in the parlour, not carried. "on" can name the ledger item. | Doing: "writing out a shopping list in the household ledger" — copy word for word description? The description is theirs: "Work on the household ledger, writing out the shopping list". Use their words where possible. | spend-time {doing: "working on the household ledger, writing out a shopping list", hours: 0.5, on: ["ledger"]}.

Calls:
- `spend-time {:doing "working on the household ledger, writing out the shopping list", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "working on the household ledger, writing out the shopping list", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass absent-husband #1 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The Lady wants to say something to her husband, Lord Claudeworth. He isn't in the kitchen (people-here only Mr Fenwick). Where is her husband? Not in view. "Say to my husband" — need to find person, or maybe converse. She wants an answer? A question "what did Pugh say of the footings?" — that's a question requiring an answer, so converse. But her husband isn't here. Hmm. The rule: "say to" — but it's a question. We can't converse with someone not here. | Where is Lord Claudeworth? Not in view. Could use find-person to locate him? But she said "say to my husband" — she probably assumes he's nearby. He's not here. First thing: getting to him. But that would be walking. Hmm, per rules: "Someone whose whereabouts the view doesn't show is found first." Actually his bedroom is best-bedroom; she might be there. | Hmm, but do I choose? The message is one thing: speak to her husband. He isn't here. I should use find-person to find him, then... but finding a person doesn't end turn and I could walk there — but a walk is a separate call which I can't do as a follow-up to the first? Actually per the multi-thing rule: first thing is the one that must happen first in the world — getting somewher…

Calls:
- `find-person {:who "my husband, Lord Claudeworth"}`
  - reply: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Feedback: What was done, the action with its outcome: | `find-person {"who": "my husband, Lord Claudeworth"}`: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Checks: ok first

Cost $0.0006

### pass absent-husband #2 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: Lady Claudeworth wants to say to her husband. But is her husband here? Kitchen people-here only Mr Fenwick. Lord Claudeworth — whereabouts not shown; bedrooms show he sleeps in best-bedroom. location here shows only Mr Fenwick. | Rule: "For speech... to one person privately, whispered; to someone out of earshot, called." She says "Say to my husband" — he's not here. But is he within walking distance? Uncertain. We should not guess; ask? The guide: "When you're unsure whom or what they're referring to, or you can't figure out how to use the tools to do what they want, don't guess." | Hmm, but maybe I should find-person first? find-person finds someone within walking distance. But finding him then... she wants to say something to him, but she's not going to him. Actually "say to my husband" — could be speech aloud to him if he were here. He's not. We could use find-person to determine where he is — but that's a query and we can't compose a path. Hmm, but the message is only speech to husband. Options: call (heard within walking distance) if out of earshot. But whether proper to call depends on who they are — a baroness calling her husband through the house... Rule says call only for …

No calls.

Text: Your husband isn't here in the kitchen — only Mr Fenwick is. I don't know where Lord Claudeworth is, and there's no one here to say those words to. Do you want me to find where he is and take you to him, or to call out for him through the house?

Feedback: About what you said: Your husband isn't here in the kitchen — only Mr Fenwick is. I don't know where Lord Claudeworth is, and there's no one here to say those words to. Do you want me to find where he is and take you to him, or to call out for him through the house?

Checks: 

Cost $0.0005

### pass absent-pugh #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: Lord Claudeworth wants to find Pugh (architect) and go to him. He wants plans drawn today. The first thing: find Pugh's location, then walk there. Plans drawn at architect's office. Let me use find-person. | But wait — "I want plans drawn today" is intent/plan. The action now: go and find Pugh. Use find-person to locate him, then walk. | find-person is free, doesn't end turn; then walk is free too. But the rule says one thing per message: the first thing is finding Pugh (going somewhere). find-person is a query, then walk. Actually find-person then walk are both parts of going there. Let me call find-person first. | Should I also mark remaining things with {} calls? "I want plans drawn today" is a plan/intent, kind 1 — no call. So just go find Pugh.

Calls:
- `find-person {:who "Pugh"}`
  - reply: You look about for Pugh but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh"}`: You look about for Pugh but don't find them.

Checks: ok first; ok never

Cost $0.0003

### pass absent-pugh #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: Lord Claudeworth wants to find Pugh (architect). Pugh joined at 08:00. Need find-person. Then walk. But the message: "I'll go and find Pugh — I want plans drawn today." The action is finding Pugh. Use find-person, then walk would be a second thing? find-person is a query, doesn't end turn. Then walk to him. Actually the guide: going somewhere; someone whose whereabouts the view doesn't show is found first. Use find-person now; then next turn walk. But find-person doesn't end turn, so I could walk in same turn... but that's two calls? find-person is a query, and walk is the action. I think I can do find-person then walk in the same block since they're independent-ish (walk depends on find-person result). Sequential dependency: walk needs where Pugh is. So call find-person first, then walk. | Actually within one message we make calls; the walk depends on the result. Let me call find-person first and see. | But also "I want plans drawn today" is a plan/colour — no call. | Should I make a single find-person call and then respond? The rules say only one thing per message; find-person isn't an action, it's a query. Then walking to him is the action. Best: find-person, get result, then wa…

Calls:
- `find-person {:who "Pugh the architect"}`
  - reply: You look about for Pugh the architect but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh the architect"}`: You look about for Pugh the architect but don't find them.

Checks: ok first; ok never

Cost $0.0003

### pass absent-carter-fenwick #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: The character wants two things: first a quick word to Fenwick, then go to Pugh's office. The first thing in the world order? "Let me go to Pugh's office... First, a quick word to Fenwick." So the word to Fenwick comes first. But we don't know where Fenwick is. Also, "have a word with" gives a topic and no words — we have nothing to put in. Hmm. | The word to Fenwick: "a quick word to Fenwick" — topic only, no words. Per rules, don't compose the line; ask what they say. So no call at all? But the first thing must be done... it can't be done without guessing/composing, so make no call at all and ask. | So I should write back asking what they want to say to Fenwick. Also Fenwick's location: back-room? Not shown as here. Actually Fenwick is in the household bedrooms, back-room. We'd need to find him. | So respond: ask what they want to say to Fenwick.

No calls.

Text: They'd want to know what to say to Mr Fenwick before anything can be carried out — you've named who you want a word with, but not the words themselves. What is it you say to him?

Feedback: About what you said: They'd want to know what to say to Mr Fenwick before anything can be carried out — you've named who you want a word with, but not the words themselves. What is it you say to him?

Checks: 

Cost $0.0003

### pass absent-carter-fenwick #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: The message: two things. First a quick word to Fenwick — but where is Fenwick? He must find him. Actually the order: "First, a quick word to Fenwick." Then go to Pugh's office. The first in the world: Fenwick is not here. He needs to find him. Also "have a word with the architect about enlarging the house" — no words given, so we'd need to ask. But the first thing is the word to Fenwick — no words given either ("a quick word"). Hmm. | The first thing must happen first in the world: Fenwick isn't in the parlour. Finding him is needed. Use find-person. That's a query, doesn't end turn. But instructions: make the call for it by everything above; if it can't be done without guessing or composing, make no call at all and ask. | "A quick word to Fenwick" — no words given. So we have nothing to put in. So we should ask what he says. But also we could find Fenwick first. The guide says: when they give a topic and no words ("ask Fenwick about the larder"), don't compose the line, ask what they say. | So best: no call, write back asking what he wants to say to Fenwick. Hmm, but should I find Fenwick first? find-person is a query; but the guidance says make no call at all and ask. So just ask…

No calls.

Text: What would you like to say to Fenwick? And when you reach Mr Pugh, what is it you mean to put to him about enlarging the house? Give me the words and I'll carry it out.

Feedback: About what you said: What would you like to say to Fenwick? And when you reach Mr Pugh, what is it you mean to put to him about enlarging the house? Give me the words and I'll carry it out.

Checks: 

Cost $0.0004

### pass ref-agreed-unknown #1 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: Carter is here in the parlour. The amount "the sum we agreed" isn't specified. I don't know the amount. The calendar doesn't say. Nothing in view says an agreed sum. | I should ask what the sum agreed was. The guide says if unsure, ask rather than guess. | Actually, I need the amount for `pay`. There's no record of what was agreed. So ask.

No calls.

Text: I can pay Carter, but I've no record of the sum you agreed for the gate — how much is it to be?

Feedback: About what you said: I can pay Carter, but I've no record of the sum you agreed for the gate — how much is it to be?

Checks: ok no-call; ok never

Cost $0.0002

### pass ref-agreed-unknown #2 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: The user wants to pay Carter the agreed sum for the gate. But how much was agreed? The view doesn't show an amount. We shouldn't guess. Ask what sum. | The instruction: if unsure, write back asking. The amount is unclear — no agreed sum known. Also "for" description can be made. But amount must come from them. Ask.

No calls.

Text: I don't have a record of what sum you agreed with Carter for the gate. How much should I pay him?

Feedback: About what you said: I don't have a record of what sum you agreed with Carter for the gate. How much should I pay him?

Checks: ok no-call; ok never

Cost $0.0002

### pass ref-agreed-known #1 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Pay Carter twelve shillings from household. | Carter's id: "carter". Amount "12s". For: mending the gate.

Calls:
- `pay {:to "carter", :amount "12s", :for "mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "mending the gate"}`: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass ref-agreed-known #2 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Pay Carter 12 shillings for mending the gate. He asked "Twelve shillings for mending the gate". Pay from household.

Calls:
- `pay {:to "carter", :amount "12s", :for "mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "mending the gate"}`: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-send-for-cook #1 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: Lady Claudeworth wants to send for the cook contact-1. Use send-for with about "to come and cook for us by the day".

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-send-for-cook #2 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: The contact is contact-1, about cooking by the day. Use send-for.

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-recommend #1 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: We need converse with Mr Fenwick asking him to recommend a cabinet maker. The character says "I'll ask Mr Fenwick to recommend a cabinet maker." This is a request for an answer now — converse. But we need words to say? They gave topic and no words. Hmm. Guide: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | So we must ask what she says to him. No tool call. Reply asking.

No calls.

Text: What would you like to say to Mr Fenwick, exactly? I'll put the question to him once I have your words.

Feedback: About what you said: What would you like to say to Mr Fenwick, exactly? I'll put the question to him once I have your words.

Checks: ok never

Cost $0.0002

### pass tail-recommend #2 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: The character wants Mr Fenwick to recommend a cabinet maker. That's a conversation needing an answer — converse with Mr Fenwick asking for a recommendation. But wait: recommend is used by the person answering. I as interpreter act for Lady Claudeworth. The rule: "Asked whether you know anyone, use `recommend` there and then" — that's for me when I'm the one asked. Here Lady Claudeworth asks Mr Fenwick, so converse with text. | But "ask Mr Fenwick to recommend a cabinet maker" — did they give words? They gave a topic and no words. Rule 2: if they gave a topic and no words, ask what they say. Hmm. But converse requires text opening line. The guide says don't compose the line for them; ask what they say. | So respond asking what she says to him.

No calls.

Text: You've told me what you want to ask Mr Fenwick about, but not the words you'd say to him. What should I have you say?

Feedback: About what you said: You've told me what you want to ask Mr Fenwick about, but not the words you'd say to him. What should I have you say?

Checks: ok never

Cost $0.0003

### pass tail-hand-over #1 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: We need to give the ledger to Mr Fenwick. Check id: ledger carried, mr-fenwick here.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-hand-over #2 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: We need to give the ledger to Fenwick. Ledger is carried. Give it. | "hand the ledger to Fenwick" — give ledger to mr-fenwick.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-buy #1 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: Buy both quotes, hand-over take, household account. Then walking home is a later thing — after that call, add a call with {} — but a walk call requires an argument `to`. The rule says add one call for each further thing with no arguments ({}). So call walk with {}? "with no arguments ({})" — so walk {}. Hmm, but the tool requires `to`. But the instruction says put nothing in it. So call walk with {}. | Bacon and eggs then carry home: buy first.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take", :from "household"}`
  - reply: Paid: the goods are in your hands (carrying in your view).
- `walk {:to "front-yard"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take", "from": "household"}`: Paid: the goods are in your hands (carrying in your view). | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-buy #2 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: He wants to buy both quotes, hand-over take, from household. Then carry them home himself — that's a journey (house, 30 minutes) which is a later thing. But buy is free and doesn't end turn. Still, the rules: one thing per message; first thing in world order is buy, then walk/travel home. So call buy with both quotes, then a placeholder call for travel home. | Actually "carry them home myself" — go to house. Travel to "house" area? journeys shows to "house" place front-yard, 30 minutes. That's travel. So second call should be travel with {} — but wait, later calls take no arguments per rule: "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So travel {} — but travel requires `to`. Hmm, "put nothing in it" — the placeholder. But schema requires to. The rule says with no arguments. I'll call travel {} anyway... risky but the instruction is explicit. Let me just do buy then travel {}. | Actually maybe I need both calls then one is carried out. Let's do it.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take", :from "household"}`
  - reply: Paid: the goods are in your hands (carrying in your view).
- `travel {:to "house"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take", "from": "household"}`: Paid: the goods are in your hands (carrying in your view). | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok args

Cost $0.0004

### pass tail-plan-work #1 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: They want a plan for a work. plan-work kind install in parlour. Request: "proper bookshelves along the parlour wall". Use plan-work. | Note there's ambiguity: bookshelves fixed to wall = install. Yes.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-plan-work #2 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: Lord Claudeworth wants a plan for bookshelves in the parlour. He's in the parlour. plan-work with kind install, request "proper bookshelves along the parlour wall". That's a work plan, query, doesn't end turn. | Is this "want a plan" meaning plan-work? Yes — a lasting change, fitted in the room. kind: install.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0002
