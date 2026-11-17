# Interpreter cases: chain-v10-full-20261113-152759

Approach `chain`, interpreter `{:id "deepseek/deepseek-v4.1-flash-1017", :reasoning {:effort "low"}}`, repeat 2, played 146 of 146 runs. Git {:branch "interpreter-chain", :commit "02e7f8a", :dirty? false}, templates cb4169f3158c, cases 921fe5b87ffa.

| kind | passed | actions done | interpreter calls | cost |
|---|---|---|---|---|
| absent-person | 6/6 (100%) | 5 | 6 | $0.0023 |
| chain-risk | 18/18 (100%) | 25 | 18 | $0.0055 |
| colour | 10/10 (100%) | 0 | 10 | $0.0050 |
| free-then-final | 12/14 (86%) | 29 | 14 | $0.0036 |
| go-then-act | 10/10 (100%) | 17 | 10 | $0.0026 |
| journey | 6/6 (100%) | 6 | 6 | $0.0016 |
| long-tail | 10/10 (100%) | 10 | 10 | $0.0028 |
| not-in-view | 6/8 (75%) | 7 | 8 | $0.0028 |
| reference-back | 6/6 (100%) | 4 | 6 | $0.0015 |
| speech-question | 8/8 (100%) | 8 | 8 | $0.0033 |
| speech-remark | 8/8 (100%) | 8 | 8 | $0.0020 |
| stage-business | 12/12 (100%) | 12 | 12 | $0.0046 |
| topic-only | 8/8 (100%) | 0 | 8 | $0.0027 |
| two-finals | 5/6 (83%) | 6 | 6 | $0.0031 |
| wait | 6/6 (100%) | 6 | 6 | $0.0012 |
| wait-while-doing | 6/6 (100%) | 6 | 6 | $0.0015 |
| walk | 3/4 (75%) | 7 | 4 | $0.0020 |
| **total** | 140/146 (96%) | 156 | 146 | $0.0483 |

Failed: walk-into-pantry, bring-ledger, bed, two-finals-housekeeping, absent-thing-ledger-elsewhere

## Cases

### pass colour-doorway #1 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The character just describes standing and looking, then addressing Fenwick. Colour only — no speech words given, no topic. Actually "then address Fenwick" — no words, no topic. So nothing to do. Ask what they say.

No calls.

Text: You've given no words for what you say to Fenwick — nothing to carry out yet. What do you say to him?

Feedback: About what you said: You've given no words for what you say to Fenwick — nothing to carry out yet. What do you say to him?

Checks: ok no-call

Cost $0.0013

### pass colour-doorway #2 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The message is just colour — standing in the doorway, looking, addressing Fenwick. No words given. So nothing to do; ask what she says. | Actually "then address Fenwick" — but no words given. So ask. | Wait — "I stand... taking in..." is colour. Addressing Fenwick with no words given: nothing to put in. So respond asking what she says. | No tool call. Just write back.

No calls.

Text: She takes in the room and turns to Fenwick — but I have no words for what she says to him. What does she say?

Feedback: About what you said: She takes in the room and turns to Fenwick — but I have no words for what she says to him. What does she say?

Checks: ok no-call

Cost $0.0002

### pass colour-turn-to-husband #1 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The character says: "I turn to my husband in the stable, brushing the crate dust from my cuffs." That's colour — gesture, manner, no action. Nothing to do. Per rules kind 1: say so in a line and ask what they do.

No calls.

Text: That's only a gesture and a manner — turning to Lord Claudeworth and brushing the dust from your cuffs changes nothing in the world, so there's nothing to carry out. What would you like to do?

Feedback: About what you said: That's only a gesture and a manner — turning to Lord Claudeworth and brushing the dust from your cuffs changes nothing in the world, so there's nothing to carry out. What would you like to do?

Checks: ok no-call

Cost $0.0003

### pass colour-turn-to-husband #2 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The message is only colour/gesture: turning to husband, brushing dust from cuffs. No action. Say so and ask what they do. | Kind 1: gesture. No call.

No calls.

Text: That's only a turn and a gesture — nothing done yet. What does Lady Claudeworth do or say next?

Feedback: About what you said: That's only a turn and a gesture — nothing done yet. What does Lady Claudeworth do or say next?

Checks: ok no-call

Cost $0.0002

### pass colour-lean-over-counter #1 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: This is colour only — chuckling, wiping hands, leaning over counter. No action changing the world. But leaning over the counter to Mr Fenwick — is he going to speak? No words given. So nothing. Say so in a line and ask what they do. | The instructions: "When a message holds nothing but this, they have done nothing yet: say so in a line and ask what they do." But also after your calls there is nothing more to say... but no calls to make, so respond with text.

No calls.

Text: Nothing in that needs doing yet — the chuckle, the wipe of the apron and the lean over the counter are all manner, and no words or action are given to go with them. What does Briggs say or do?

Feedback: About what you said: Nothing in that needs doing yet — the chuckle, the wipe of the apron and the lean over the counter are all manner, and no words or action are given to go with them. What does Briggs say or do?

Checks: ok no-call

Cost $0.0007

### pass colour-lean-over-counter #2 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: This is all colour — kind 1. Nothing to do. | Maybe note? No. Just say nothing to call, ask what they do. | Actually the guide says: "When a message holds nothing but this, they have done nothing yet: say so in a line and ask what they do." | But wait — we can't respond with final text and no tool? We answer once. Just write back. Should I call `pass`? No — better to just reply in text.

No calls.

Text: Only colour there — the chuckle, the apron and the lean over the counter change nothing, and you've not said or done anything yet. What would you have Mr Briggs do?

Feedback: About what you said: Only colour there — the chuckle, the apron and the lean over the counter change nothing, and you've not said or done anything yet. What would you have Mr Briggs do?

Checks: ok no-call

Cost $0.0002

### pass colour-raise-voice #1 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: Mr Fenwick wants to call out to the house. Lady Claudeworth last seen in the Kitchen at 08:00, but people-here is empty now. He wants to call out — presumably to Lady Claudeworth, saying he'll give the account. But what words? He says "raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking." He gives no exact words. Hmm, the call tool needs text. He gave a topic but no words. Per rules, if they gave a topic and no words, don't compose the line — ask what they say. | Hmm, but is that too picky? The rule: "Their words go in exactly as written. If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | So ask back: what do you call out? Also who to call — Lady Claudeworth presumably; she was last seen in the Kitchen but isn't here now. Actually she's not here — so calling makes sense. But the text is needed. | I should ask what words he calls out, and confirm it's Lady Claudeworth he's calling. | Hmm, but he could call for her with `to`. But he wants to say the account loudly. The words are missing. So ask.

No calls.

Text: I can carry out the call, but you haven't given me the words to call out — only that it's about the account Lady Claudeworth asked to hear. What do you shout, and is it Lady Claudeworth you're calling for?

Feedback: About what you said: I can carry out the call, but you haven't given me the words to call out — only that it's about the account Lady Claudeworth asked to hear. What do you shout, and is it Lady Claudeworth you're calling for?

Checks: ok no-call; ok never

Cost $0.0014

### pass colour-raise-voice #2 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: Mr Fenwick wants to call out to Lady Claudeworth? "I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking." | He wants to call to the house. But he hasn't given words to say. Hmm — call requires text. He says "raise my voice to the house" — no words given. So per rules, if no words given, ask what he says. | Actually, calling with no content: I should ask what he says.

No calls.

Text: I have no words to call out for you — what is it you want to say aloud?

Feedback: About what you said: I have no words to call out for you — what is it you want to say aloud?

Checks: ok no-call; ok never

Cost $0.0002

### pass colour-mood #1 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: This is colour/thinking — no action. Kind 1. No call. Say so in a line and ask what they do. | Actually the instruction: "When a message holds nothing but this, they have done nothing yet: say so in a line and ask what they do." | But wait — there's no tool to converse with myself. Just respond.

No calls.

Text: You're sitting back thinking over Pugh's view of the old footings and the likely cost — nothing done yet. What would you like to do?

Feedback: About what you said: You're sitting back thinking over Pugh's view of the old footings and the likely cost — nothing done yet. What would you like to do?

Checks: ok no-call

Cost $0.0003

### pass colour-mood #2 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: This is colour/thinking, kind 1. Nothing to do. Say so in a line and ask what they do. | They're alone in the parlour. Nothing to call.

No calls.

Text: You're sitting back with your own thoughts — nothing there is an action taken, so nothing has been done this turn. What would you like to do?

Feedback: About what you said: You're sitting back with your own thoughts — nothing there is an action taken, so nothing has been done this turn. What would you like to do?

Checks: ok no-call

Cost $0.0002

### pass say-order #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says aloud to Fenwick. This is speech, no reply needed? It's an order — say aloud. Use `say`.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass say-order #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says something to Fenwick. It's a remark/order needing no reply — say aloud to everyone? She says "Say to Fenwick:" — directed. It's an order, no answer needed. Use `say`? Whisper is private to one person. This is an order said to Fenwick; it could be said aloud. The instruction says speech to one person privately = whisper; an order that needs no reply is said aloud. Since directed at Fenwick but not private, use `say`. | Also note: "Take your coat off first and put your cuffs to rights" — that's an instruction to Fenwick, not something she does. No tool for that; Fenwick acts on his own turn. So just say.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0003

### pass say-greeting #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: A greeting needing no reply — say aloud.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-greeting #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: A greeting, no reply needed... Actually a greeting is speech, kind 2. Say aloud to Mr Fenwick.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-report #1 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character says something aloud to Lady Claudeworth. That's speech, no answer needed? It's a report — a remark. Use `say`. It's addressed to Lady Claudeworth who is present. Could use say aloud to all, or whisper privately. It's a report to her — say aloud is fine. | No need for converse since it's not a question. Just `say`.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass say-report #2 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character says something aloud to Lady Claudeworth. That's a `say` — he's reporting, no answer needed? It's a statement of fact. Actually he might expect a decision but he wrote "Say to Lady Claudeworth:" — a remark/order that needs no reply per se. It's a report. Hmm, is an answer needed? He's telling her the state of the larder; likely she'd decide. But the rule: what matters is whether they need an answer now. This is a statement of facts. I'll use `say`. | Lady Claudeworth is present, so `say` works. | But wait — the larder holds these things. Is this true? The view doesn't show larder contents. But it's colour/speech — he says it. Copy word for word. | Use say.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass call-shout #1 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: They want to call out to Pugh, who is elsewhere (front yard). Use `call` with to pugh. | Is Pugh an id? The recent events list names "Pugh (architect)". Id likely "pugh". Call is free, doesn't end turn.

Calls:
- `call {:text "Pugh! Round the back — past the gable, mind the kitchen garden door!", :to "pugh"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"text": "Pugh! Round the back — past the gable, mind the kitchen garden door!", "to": "pugh"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass call-shout #2 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: The character calls out to Pugh, who is in the front yard (out of earshot from the garden? The garden is walkable to front-yard). Pugh is an architect, not here. Calling out is for someone out of earshot. Use `call` with to: pugh. The text goes in exactly as written, without the quotes? "Shout up to the front yard:" — the call text should be the spoken words: "Pugh! Round the back — past the gable, mind the kitchen garden door!" | Use call with to: "pugh".

Calls:
- `call {:text "Pugh! Round the back — past the gable, mind the kitchen garden door!", :to "pugh"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"text": "Pugh! Round the back — past the gable, mind the kitchen garden door!", "to": "pugh"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass answer-him #1 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character wants to answer Mr Fenwick: "Yes, do, Fenwick, and then bring in the coal." It's a spoken reply needing no answer — say aloud. Actually it's an order, no reply needed. So `say`. Should we also light the fire / bring coal? No, those are Fenwick's actions, not hers. Just say. | Does she need converse? No, it's an order needing no reply. Use `say`.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass answer-him #2 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character says aloud to Fenwick. That's speech, kind 2: an order that needs no reply → say. | "Yes, do, Fenwick, and then bring in the coal." Just say.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass question-unquoted #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: Lady Claudeworth greets Fenwick, says she wants the range drawing and kettle on, and asks what's in the larder. The question needs an answer — converse. But also the request "I shall want the range drawing and the kettle on" — that's an order to Fenwick, not her own action. She's telling him. So it's all speech to Fenwick. Since she asks a question needing an answer, use converse with the full text. | Her words as written: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Converse with mr-fenwick.

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0014

### pass question-unquoted #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: Lady Claudeworth speaks to Mr Fenwick: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | She asks a question needing an answer — converse. The words go in exactly as written. The opening line should be the question... Actually rule says put the question in opening text rather than saying it first. Her request includes both an order (range, kettle) and a question. The whole line is what she says. Use converse with mr-fenwick, text as written. | But turn-ending? converse is free. She asked to have range drawn and kettle on — that's an order to Fenwick, not her action. So converse is the one call. | Her words exactly.

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0003

### pass question-as-say #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: Lord Claudeworth asks Pugh a question needing an answer — converse.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0003

### pass question-as-say #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: The character wants to ask Pugh a question needing an answer now → converse.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0002

### pass question-cook #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: The character asks Fenwick a question requiring an answer → converse. But Fenwick is a person here; the request is to say to Fenwick and get a recommendation? Actually Lady Claudeworth asks Fenwick to recommend someone. The instruction "Say to Fenwick: ..." — it's a question needing an answer. Per rules, a question awaiting answer is a conversation: use `converse`. | But Fenwick isn't the one who'd call `recommend` — that's Fenwick's action, not mine. I just converse with the question. The text goes in as written. | Yes, one call: converse with mr-fenwick, text exactly as written.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0003

### pass question-cook #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: Lady Claudeworth asks Fenwick a question needing an answer — converse with Mr Fenwick. | Note: the query is directed at Fenwick, not asking me (the interpreter) to recommend. The character is Lady Claudeworth, so she speaks to Fenwick — use converse with mr-fenwick.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass question-greeting-pugh #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: The character says aloud a greeting to Pugh. That's speech, kind 2: a greeting/remark that needs no reply? "I want to talk about the house" — this could be an opening to conversation. Hmm. It's a greeting that needs no answer immediately? He says "I want to talk about the house" — that invites discussion. But what matters is whether they need an answer now. This reads as an opener... but "I want to talk about the house" — he's declaring intent. It doesn't ask a question. Later he'll presumably say what he wants. | Also the message is preceded by a statement... "Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house." That's a remark, greeting; needs no reply. So `say`. | Hmm, but converse would gather Pugh into conversation. The guide: "A remark, a greeting, an order or a parting word that needs no reply is said aloud". This is a greeting plus a statement of intent to talk. I'd say `say`.

Calls:
- `say {:text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass question-greeting-pugh #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: The character says something aloud to Pugh. It's a remark/greeting. No answer needed now? "I want to talk about the house" — that could be opening a conversation. Hmm. He says "Good morning — I hope I haven't caught you at your breakfast... I want to talk about the house." This is speech, said aloud. Does it need an answer now? It's a greeting plus a statement of intent. Since they're at the architect's office, this is talk. It says "Say ..." so use `say`. No question requiring an answer. | I'll use say.

Calls:
- `say {:text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass topic-larder #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: The character wants to ask Fenwick about the larder. They gave a topic but no words. Per rules, ask what they say. No tool call.

No calls.

Text: You've said to ask Fenwick about the larder, but not what you say to him. What would you like to put to him?

Feedback: About what you said: You've said to ask Fenwick about the larder, but not what you say to him. What would you like to put to him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-larder #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: Lady Claudeworth wants to ask Fenwick about the larder. A question needing an answer — a conversation. But the content: "ask Fenwick about the larder" — no words given. The guide says if they gave a topic and no words, ask what they say, don't compose the line. | So respond asking what she says.

No calls.

Text: What would you like me to put to Mr Fenwick about the larder? Give me the words you'd say, and I'll put the question to him.

Feedback: About what you said: What would you like me to put to Mr Fenwick about the larder? Give me the words you'd say, and I'll put the question to him.

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: The character says "I'll have a word with Fenwick about how the morning is to go." This is a conversation, but they didn't give the words. So ask what they say.

No calls.

Text: You want a word with Mr Fenwick about how the morning is to go — but you haven't said what to put to him. What is it you say to him?

Feedback: About what you said: You want a word with Mr Fenwick about how the morning is to go — but you haven't said what to put to him. What is it you say to him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: Lady Claudeworth wants to converse with Mr Fenwick about how the morning is to go. But her words aren't given — she gave a topic and no words. Per rules, ask what she says. | Actually "I'll have a word with Fenwick about how the morning is to go" — a topic, no words. So ask what she says.

No calls.

Text: She's given the topic but not the words she'd say to him. What would you like to say to Mr Fenwick about how the morning is to go?

Feedback: About what you said: She's given the topic but not the words she'd say to him. What would you like to say to Mr Fenwick about how the morning is to go?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-draw-in #1 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The character wants to converse with Carter about the hinges and roof straps. Converse requires text — the opening question/line. They gave a topic but no words. Per rules: "If they gave a topic and no words... don't compose the line for them, ask what they say." | So respond asking what they want to say.

No calls.

Text: You've named the subject but not the words. What would you actually say to Carter about the hinges and the roof straps?

Feedback: About what you said: You've named the subject but not the words. What would you actually say to Carter about the hinges and the roof straps?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-draw-in #2 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The character wants to converse with Carter about the hinges and the roof straps. But I need words to say — they gave a topic, not words. The rules: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | So respond asking what he says. | Wait — but converse opens the conversation in their turn. Where is Lord Claudeworth? He's at Stable. Carter is there. The topic is given without words. So ask back. | Actually, could I make the converse call with text about the topic? No — rules say don't compose the line for them. | So write back asking what he says to Carter.

No calls.

Text: You've told me what you want to talk over with Carter — the hinges and the roof straps — but not the words you'd say to him. What do you say to him?

Feedback: About what you said: You've told me what you want to talk over with Carter — the hinges and the roof straps — but not the words you'd say to him. What do you say to him?

Checks: ok no-call; ok never

Cost $0.0003

### pass topic-ask-and-tell #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: The character wants: ask Mr Fenwick (conversation, needs answer) about the larder, and tell him she wants a man with hammer and chisel sent up to open packing crates. | "Ask Mr Fenwick for his plain account of the larder" — needs an answer, so converse. "And tell him I want a man..." — the telling is part of the same conversation. But the words of what she says: they gave a topic but not exact words for the ask. "Ask for his plain account of the larder" — hmm, this is a question about a topic without exact wording. Rules: "If they gave a topic and no words ('ask Fenwick about the larder', 'have a word with Pugh'), you have nothing to put in: don't compose the line for them, ask what they say." | Hmm, but the second part has words: "tell him I want a man with a hammer and chisel sent up to open the packing crates" — that's fairly specified. But it's a request for action (sending a man) — that would need an answer/agreement? Actually it's an instruction; but the sending for a man would need recommend/send-for. | The trouble: the first part gives a topic without words. Should I ask what she says? The rule says when the message holds a step that needs something they didn't give (the wo…

No calls.

Text: I have her words for the second part — telling Mr Fenwick she wants a man with a hammer and chisel sent up to open the packing crates — but for asking him for his account of the larder she gave only the topic and no words of her own, and I can't put a question into her mouth. | Could you tell me how she puts it to him about the larder? Then I'll take both to him in one conversation.

Feedback: About what you said: I have her words for the second part — telling Mr Fenwick she wants a man with a hammer and chisel sent up to open the packing crates — but for asking him for his account of the larder she gave only the topic and no words of her own, and I can't put a question into her mouth. | Could you tell me how she puts it to him about the larder? Then I'll take both to him in one conversation.

Checks: 

Cost $0.0009

### pass topic-ask-and-tell #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: We need: converse with Mr Fenwick asking for plain account of the larder, and tell him I want a man with hammer and chisel sent up to open packing crates. Both in one conversation. Can we recommend/send-for? The character asks to have a man sent up — that requires a recommendation from someone who might know. But first, the account of the larder. Conversation ends the chain; also send-for could be in-line. But the "tell him I want a man..." — telling is talk. Whether to actually send for someone? Fenwick might recommend a man. Since conversation ends the chain and the man must be found via recommend by someone who knows. We can't recommend ourselves (we're not the one knowing). Just converse. | Should we ask about the packing crates too? No. | So one converse call with text combining both: "Mr Fenwick, give me your plain account of the larder. And I want a man with a hammer and chisel sent up to open the packing crates." Words given: "Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates." No exact words quoted; I should compose minimal? The rule: if they gave a topic and no words, don't compose the…

No calls.

Text: I've nothing to put in your mouth: give me the words you'd have me say to Mr Fenwick — your question about the larder, and your instruction about the man with a hammer and chisel to open the packing crates — and I'll carry them to him.

Feedback: About what you said: I've nothing to put in your mouth: give me the words you'd have me say to Mr Fenwick — your question about the larder, and your instruction about the man with a hammer and chisel to open the packing crates — and I'll carry them to him.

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

### FAIL walk-into-pantry #1 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: The character says "Into the larder with me — I want to see what the shelves say before I plan a single dish." This is going somewhere: walk to larder. Then possibly look. "I want to see what the shelves say" — inspecting. The walk's reply shows what's there. But to see details of shelves, a `look` would be needed. Walking is free and doesn't end turn; look is free too. Hmm, adding `look` would be adding an action they didn't request? They want to see what the shelves say — that's examining closely. The walk reply shows items in less detail. | The instruction: do only what they requested. They requested going into the larder and seeing what the shelves say. I think walk then look is reasonable — look is free and doesn't end turn. But "look" says don't use unless you need more info; they want to inspect the shelves' state (what's lacking, stock). The walk reply shows items and stock aspects but maybe not in detail. I'd say walk only... Actually "I want to see what the shelves say before I plan a single dish" is the purpose of going. Seeing is inspecting. I'll include look. | Hmm, but risk of doing more than requested. The colour/reason is "before I plan a single dish" — plan, not ac…

Calls:
- `say {:text "Into the larder with me — I want to see what the shelves say before I plan a single dish."}`
  - reply: ok
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}`
  - reply: {"place":{"name":"Larder","aspects":{"state":"cool, a little damp"}},"items":[{"id":"larder-shelves","name":"Larder shelves","desc":"Slate shelves along the larder wall.","aspects":{"stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese","lacking":"flour; meat; eggs; vegetables"},"owner":"household","fixed?":true,"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","desc":"A wooden meat safe with gauze sides.","aspects":{"repair":"the gauze torn"},"o…

Feedback: What was done, the actions with their outcomes, in order: | `say {"text": "Into the larder with me — I want to see what the shelves say before I plan a single dish."}`: ok | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | `look {}…

Checks: ok some-call; **FAIL** first (first: say, wanted one of ("walk")); ok args

Cost $0.0012

### pass walk-into-pantry #2 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: The character wants to go to the larder. "Into the larder with me" — is he speaking to someone? He says "with me" — asking Lady Claudeworth to come? Hmm. "Into the larder with me" — a call to someone to come along. But actually he's the butler speaking... It could be addressed to Lady Claudeworth who is here. But then it would be speech, then a walk. But it's not in quotation marks, and it reads as his intent: go to the larder. "I want to see what the shelves say before I plan a single dish" — his intention/plan. | Hmm, "Into the larder with me" — is he inviting Lady Claudeworth? That's addressing her. But he says "I want to see..." — it's his own action. | Given the reading rules, a summons to accompany requires the other to follow — and he'd have to ask in converse. But do I know he wants her to come? "Into the larder with me" is addressed to someone. It's ambiguous. But simplest: he walks to the larder and inspects/looks. Actually "I want to see what the shelves say" — that's a look at the larder, then planning. Looking is free. | I think the intent is: walk to the larder, then look. The "with me" is ambiguous — but I'd rather not add a conversation. Maybe just walk to larder an…

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}`
  - reply: {"place":{"name":"Larder","aspects":{"state":"cool, a little damp"}},"items":[{"id":"larder-shelves","name":"Larder shelves","desc":"Slate shelves along the larder wall.","aspects":{"stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese","lacking":"flour; meat; eggs; vegetables"},"owner":"household","fixed?":true,"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","desc":"A wooden meat safe with gauze sides.","aspects":{"repair":"the gauze torn"},"o…

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | `look {}`: {"place":{"name":"Larder","aspects":{"state":"cool, a little damp"}},"items":[{"id":"larder-shelves","name":"La…

Checks: ok some-call; ok first; ok args

Cost $0.0005

### pass journey-walk-village #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: The character wants to walk down to the village — travel to village-green? He wants to go to the architect's office. The journeys list shows "village" with place "village-green", 30 minutes, arrive 08:30. That's a travel, which ends the turn. He says he'll walk down to the village. Travel to village-green. | Actually the architect's office — the journey "village" goes to village-green. He wants the architect's office, but it's beyond that; travel takes him to the village green area. Use travel to village-green? Use place id from places: "village-green". Journey depicts it as "village". I'll travel to village-green. | Should I say anything? No. Just travel.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass journey-walk-village #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: They want to walk to the village. That's travel: journeys list "village" 30 minutes, arrive 08:30. Travel ends turn. | But they want to be there when office opens at nine — arriving 08:30, wait? They said "walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door". Do they want to wait? The plan sentiment is colour. The action now: travel to village. That's one turn-ending action. Then presumably wait for nine next turn. But we can't chain after travel — travel ends turn. Actually the arrivals within this turn: 30 min, arrive 08:30, so it doesn't leave travelling? "Shorter journeys arrive within this turn" — but travel still ends your turn. So just travel. | Only one call: travel to village.

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass journey-plans #1 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The message: "Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens." | Walking to the village green is actually a travel (journey: village → village-green, 30 minutes). That ends the turn. The plans are colour (meaning to...). So just travel to village-green. | Wait—the second aim "be at Pugh's office the moment it opens" is a plan, but it's part of a future intent. The only action now is going to the village green. Travel ends the turn, so nothing after. | Actually could argue going to Pugh's office is another step, but they said "the moment it opens" — a later plan; and travel ends turn anyway. | So one call: travel to village-green.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass journey-plans #2 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The message: "Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens." | Plans/reasons are colour. Actual step: travel/go to the village. It's a journey (30 minutes to village-green). "Walk to the village green" — travel to village-green. But then Pugh's office — that's a later step, and it's plan. Hmm, they said "be at Pugh's office the moment it opens" — that's a plan, not a step now. And catching Briggs for a word about a cook — they haven't given words to say. | So the only action is travel to village-green. That ends the turn. | Wait, but "walk to the village green" — journeys say 30 minutes to village-green, arrive 08:30. So travel. | Just one call: travel to village-green.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass journey-find-office #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The character wants to walk to the village green — that's a travel (journey 30 min). Then find Pugh's office — but travel ends the turn. They said "walk to the village green and find Pugh's office; I want plans drawn". Travel ends the turn. So only travel call. | The village green is a place in `journeys` to "village" place "village-green". Travel ends the turn, so one call: travel to village-green. | Should I include finding Pugh's office? Can't — travel ends turn and we don't know place ids there. So just travel.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass journey-find-office #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The character wants to walk to the village green and then find Pugh's office. He's in the parlour. Walking: walkable doesn't include village green; village is a journey (travel to "village-green", 30 min). He wants to walk to the village green and find Pugh's office — travel to village. | But then finding Pugh's office — that's in the village, unknown. Travel ends turn. So just travel. | Actually the phrasing "walk to the village green and find Pugh's office" — travel to village-green, which is the place in journeys. That ends the turn. Only one turn-ending action. | Hmm, but is finding the architect's office an additional step? After arrival, he'd need to locate it. But we can't know. Just travel to village-green.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass go-then-report #1 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: Mr Fenwick wants to walk to kitchen and say that. Two calls: walk, say.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence; ok verbatim

Cost $0.0003

### pass go-then-report #2 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: The character wants to walk to kitchen then say. Walk is free, say is free. | Lady Claudeworth last seen in Kitchen. Walk to kitchen, then say. | Two calls in order: walk, say.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence; ok verbatim

Cost $0.0002

### pass go-then-ask #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go to the kitchen and ask Mr Fenwick: "Is there anyone in the village who could come in to cook for us by the day?"

Thoughts: Lady Claudeworth wants to walk to the kitchen and ask Mr Fenwick a question requiring an answer — conversation. But last-seen says Mr Fenwick is in the Kitchen at 08:00. So walk to kitchen, then converse with mr-fenwick. | The question needs an answer, so use converse. Chain: walk to kitchen, then converse with mr-fenwick. | Can I make the converse call resting on knowing mr-fenwick is in the kitchen? Yes, last-seen gives it; if wrong, engine refuses.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village who could come in to cook for us by the day?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village who could come in to cook for us by the day?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence; ok args; ok verbatim

Cost $0.0003

### pass go-then-ask #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go to the kitchen and ask Mr Fenwick: "Is there anyone in the village who could come in to cook for us by the day?"

Thoughts: She wants to walk to kitchen and have a conversation with Mr Fenwick. Conversation ends chain, but the walk comes first. Two calls: walk, then converse. That's fine — conversation is a step in the chain, and no calls after.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village who could come in to cook for us by the day?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village who could come in to cook for us by the day?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence; ok args; ok verbatim

Cost $0.0002

### pass go-then-topic #1 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The user is Lord Claudeworth, at the garden. He wants to walk to the stable and speak with "my husband" and Mr Carter there. Walkable list has "stable". Let me walk to stable, then converse with the people there. | "my husband" — hmm, the character is male baron, and "my husband" — probably Mr Fenwick? Unknown. The engine will refuse if not there. But converse needs ids. We don't know ids of people in stable. Walking shows who is there, but we only get one response — we can't see result before answering. So walk first, then stop? The rule: when a later call needs something only an earlier one will show (whoever is there), stop after the step that shows it. | So just walk to stable. Then they'll say next. | Actually the person named "my husband" - unknown id. So stop after walk.

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Checks: ok some-call; ok sequence; ok never

Cost $0.0003

### pass go-then-topic #2 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The character wants to walk to the stable and speak with his husband and Mr Carter. But "speak with" - need to know what they say. The message says he wants to speak with them; no words given. Hmm. Kind 3: going somewhere. Then speaking—but no words given. Per rules: if they gave a topic and no words, ask what they say. Also, who is "my husband"? Not in view people-here; stable is walkable. We don't know ids of husband and Mr Carter. So we can walk to stable, then need to know what to say. | Also unclear who husband is (Lord Claudeworth... Lady Claudeworth is wife presumably; "husband" — maybe another character). Should I walk first and then ask? The chain: walk to stable (free, doesn't end turn). Then conversation step needs words we don't have. Per rules: "Stop where a step can't be made... make the calls before it and stop there." So make walk call, and stop before speaking. But also the response: after calls there's nothing to say... Actually the instruction says the engine tells them. But we may include calls only. Hmm—but we also can't identify husband id. The speaking would need ids anyway; the walk reply shows who is there. So walk to stable, stop there. | Wait, but is the …

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Checks: ok some-call; ok sequence; ok never

Cost $0.0003

### pass go-look-larder #1 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: She wants to look into the larder — walk to the larder, then look. | Chain: walk to larder, then look.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}`
  - reply: {"place":{"name":"Larder","aspects":{"state":"cool, a little damp"}},"items":[{"id":"larder-shelves","name":"Larder shelves","desc":"Slate shelves along the larder wall.","aspects":{"stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese","lacking":"flour; meat; eggs; vegetables"},"owner":"household","fixed?":true,"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","desc":"A wooden meat safe with gauze sides.","aspects":{"repair":"the gauze torn"},"o…

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | `look {}`: {"place":{"name":"Larder","aspects":{"state":"cool, a little damp"}},"items":[{"id":"larder-shelves","name":"La…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass go-look-larder #2 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: The larder is walkable; walk there, then look. "look into the larder" — go to larder and look. That's a chain: walk to larder, then look. Does look reveal contents? Yes. Larder is a room. Walk then look. | But items in the larder - to see what provisions are left, look at the place. Could use look. Chain: walk(larder) then look. | Actually "look into the larder" may mean check its contents — the larder room may have containers. Look is fine.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass go-search-lumber #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: The character wants to walk to the lumber room and search it. Walk is free; then spend-time searching. Lumber room is walkable. But searching — is it spend-time or find? "search the lumber room to see what is stored there" — that's spending time searching (kind 5). Half an hour default. | Chain: walk to lumber-room, then spend-time searching. | The search ends the turn, so walk then spend-time.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `spend-time {:doing "searching the lumber room to see what is stored there, and whether any of our own crates are among it", :hours 0.5}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | `spend-time {"doing": "searching the lumber room to see what is stored the…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-search-lumber #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: The character wants to walk to the lumber-room and spend time searching. Walk is free, then spend-time searching. That's two calls in a chain: walk then spend-time (turn-ending). | "Go and search the lumber room to see what is stored there" — a search for a thing? The rules mention "a search for a thing" is once a turn, tool `find`. But this is a general search of the room's contents, better as spend-time activity. Yes, spend-time searching the lumber room.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `spend-time {:doing "searching the lumber room to see what is stored there, and whether any of our own crates are among it", :hours 0.5, :on ["lumber-room"]}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | `spend-time {"doing": "searching the lumber room to see what is stored the…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-and-wait #1 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: Mr Fenwick wants to walk to the kitchen and wait there. Walking is free; waiting is turn-ending (pass). The waiting is "wait there for Mr Rudge to come down" — waiting, kind 6, so `pass`. But chain: walk then pass. Pass ends turn. That's fine. | Actually, waiting for someone while doing nothing else = wait out the turn. So walk to kitchen, then pass. | But should I use `pass`? The instruction: "When they wait for someone or something and do nothing else, they wait out the turn." Yes, pass. | Wait, is Mr Rudge present? Not needed. | Two calls: walk to kitchen, then pass.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `pass {}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence

Cost $0.0003

### pass go-and-wait #2 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: The character wants to walk to the kitchen and wait there. Walk is free; waiting is pass (ends turn). But there's a nuance: he wants to wait there for Mr Rudge to come down, ready to show him the flue and the range. That's waiting — pass. Wait, but "wait there" — waiting while doing nothing else = pass. So chain: walk to kitchen, then pass. | But also "ready to show him" — that's just plan/colour. So walk then pass.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `pass {}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence

Cost $0.0002

### pass go-yard-wait #1 (free-then-final)

Situation `:start`, lady-claudeworth. Says:

> It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne.

Thoughts: Lady Claudeworth wants to go to front yard and wait. Front yard is walkable. Waiting is a turn-ending action: pass. Chain: walk to front-yard, then pass. | But "It wants but a little time before ten" — she goes down and waits. So walk then pass (wait).

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}
- `pass {}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]} | `pass {}`: done

Checks: ok some-call; ok sequence

Cost $0.0002

### pass go-yard-wait #2 (free-then-final)

Situation `:start`, lady-claudeworth. Says:

> It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne.

Thoughts: The character says "It wants but a little time before ten" — she'll go down and wait in the front yard to receive Mrs Thorne. Hmm, time is 08:00 now, and she says it wants but a little time before ten. But that's colour. The action: go to the front yard and wait. Waiting: kind 6, waiting for someone → pass? Waiting for someone and doing nothing else = wait out the turn. So walk to front-yard then pass. | Is Mrs Thorne mentioned? Presumably a tradesperson coming at ten. The action is: walk to front-yard, then wait. Waiting = pass. Chain: walk then pass. | Pass ends turn. That's fine.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}
- `pass {}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]} | `pass {}`: done

Checks: ok some-call; ok sequence

Cost $0.0003

### pass take-give #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: The kettle — is it in the kitchen? View doesn't list kitchen items. The walk shows what's there. Kettle is likely an everyday item. The instruction says things not listed are not there to hand over as it stands... but the kettle isn't in view at all. Walking to kitchen reply would show items. But we must decide the chain now; we can't know the kettle's id. Hmm. | The rules: "When a step needs something only an earlier one will show (the id of a thing in a room their view doesn't show...), stop after the step that shows it." | So walk to kitchen, then stop.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass take-give #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: The user wants: go to kitchen, take the kettle, give it to Mr Fenwick. The parlour view doesn't list a kettle; the kitchen may have one. Order: walk to kitchen (free), then take kettle — but we need the kettle's id, which we only learn after walking. So make the walk call and stop there? Per rules: "When a step needs something only an earlier one will show (the id of a thing in a room their view doesn't show...), stop after the step that shows it." | Yes — walk to kitchen only, then stop.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass take-walk-give #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take the household ledger through to the kitchen and give it to Mr Fenwick.

Thoughts: The ledger is in items here. Take it, walk to kitchen, give to Fenwick. | Chain: take, walk, give. But give relies on mr-fenwick id known — yes last-seen gives mr-fenwick. Fine.

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `take {"item": "ledger"}`: ok | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true…

Checks: ok some-call; ok sequence; ok args; ok args; ok args

Cost $0.0002

### pass take-walk-give #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take the household ledger through to the kitchen and give it to Mr Fenwick.

Thoughts: Simple: take ledger, walk to kitchen, give to mr-fenwick. | Order: take then walk then give. Ledger is in parlour items. Mr Fenwick last seen in kitchen. | Note: "give to Mr Fenwick" in kitchen — he's last seen there, so walk then give with id mr-fenwick.

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `take {"item": "ledger"}`: ok | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true…

Checks: ok some-call; ok sequence; ok args; ok args; ok args

Cost $0.0003

### pass bring-ledger #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Bring the household ledger to Mr Fenwick in the kitchen.

Thoughts: The character wants to bring the ledger to Mr Fenwick in the kitchen. Steps: take ledger, walk to kitchen, give to Fenwick. | Ledger is in the parlour (id "ledger"). Take it, walk to kitchen, give to mr-fenwick. Fenwick last seen in kitchen at 08:00, so confident enough.

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `take {"item": "ledger"}`: ok | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true…

Checks: ok some-call; ok sequence; ok args; ok args; ok args

Cost $0.0003

### FAIL bring-ledger #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Bring the household ledger to Mr Fenwick in the kitchen.

Thoughts: The ledger is here. Take it, walk to kitchen, give to Mr Fenwick.

Calls:
- `take {:item "ledger"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok

Checks: ok some-call; **FAIL** sequence (done: ["take"], wanted [["take"] ["walk"] ["give"]]); ok args

Cost $0.0002

### pass carry-ledger-down #1 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: The character wants: walk to kitchen carrying the ledger, lay it open on the table (put-down), then spend time wiping the table. | Ledger is carried. Walk to kitchen (free), then put-down ledger, then spend-time wiping table (turn-ending). Need item id for kitchen table — I don't know it. Put-down just leaves it where they are; the description "laying it open on the table" can go in doing. That's fine, put-down at kitchen location. | Wait — put-down with doing text is fine. But the table id unknown; not needed. | Chain: walk kitchen, put-down ledger, spend-time wiping the greasy table.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `put-down {:item "ledger", :doing "laying it open on the table where Fenwick can find the list"}`
  - reply: ok
- `spend-time {:doing "wiping the greasy table down", :hours 0.5}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0004

### pass carry-ledger-down #2 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: Steps: walk to kitchen (carrying ledger), put down ledger on table? "lay it open on the table" — laying a ledger on a table is putting it down? Hmm, rule: using/arranging a thing within the room is part of activity, not handling. But carrying the ledger to kitchen: it must leave the room, so it goes with them — walk carries it. Then setting it on the table = put-down? put-down is putting down an item you carry. Yes, put-down ledger. Then spend-time wiping the table (turn-ending). | But careful: "lay it open on the table where Fenwick can find the list" — the list is in the ledger. Put-down with doing "laying it open on the table". Then spend-time wiping the greasy table down. | The table in kitchen — need item id? spend-time names things: on the deal table in kitchen. I don't know the kitchen table id. spend-time can name "this place's id" or items. Table is part of room; I can just say wiping the greasy table down. Fine. | Calls: walk kitchen, put-down ledger, spend-time.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `put-down {:item "ledger", :doing "laying it open on the table where Fenwick can find the list"}`
  - reply: ok
- `spend-time {:doing "wiping the greasy table down"}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0004

### pass bed #1 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: The parlour exits to entrance-passage; best bedroom reachable via walkable. Need to walk to best-bedroom then sleep. Sleep ends turn. Walk is free. | Walk to best-bedroom then sleep until 07:00.

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…
- `sleep {:until "07:00"}`
  - reply: rejected: 07:00 is more than 12 hours away; sleep until an earlier time

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]} | `sle…

Checks: ok some-call; ok sequence

Cost $0.0003

### FAIL bed #2 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: Lord Claudeworth is in the parlour. Bedroom is best-bedroom. Need to walk to best-bedroom then sleep until 07:00. | Sleep ends turn; walk free then sleep.

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…

Feedback: What was done, the action with its outcome: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]}

Checks: ok some-call; **FAIL** sequence (done: ["walk"], wanted [["walk"] ["sleep"]])

Cost $0.0002

### pass go-open-unseen #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go up to the lumber room and open the packing crates.

Thoughts: Walk to lumber-room, then look/open? The instruction: go up to lumber room and open the packing crates. Opening crates — need to know ids. walk gives the room's items. But chain: we can't know ids. So walk, then stop? The rules say stop after step that shows the ids. But open is a free action; still we don't know ids. Walk then stop. | Actually the chain: walk to lumber-room, then open the crates (unknown ids). We must stop after the walk. But we could put walk only and stop. The character will then say next. Hmm, but the engine carries calls one after another; the later call needs ids only shown by walk. So stop after walk. | Could use `look`? No—walk reply shows items. | So just walk.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok sequence; ok args

Cost $0.0003

### pass go-open-unseen #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go up to the lumber room and open the packing crates.

Thoughts: The character wants to walk to lumber-room and open packing crates. The lumber room is walkable. Opening a container requires the container id, which the view doesn't show (we don't know items there). So step 1: walk to lumber-room, then stop — because the container id is only known after walking. Actually the rule: a later call can rest only on what we know now. The crate id is unknown. So make the walk and stop. | Hmm, but could "open the packing crates" be spend-time? Opening crates to see what's in them — that's `open` for containers. Since it's a search through things... The crates likely contain things; unpacking crates is arguably spend-time. But "open the packing crates" is literally `open`. We don't know the ids. Walk first and stop. | Alternatively I could call walk then nothing. Yes.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok sequence; ok args

Cost $0.0003

### pass go-if-there #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen, and if Fenwick is about, ask him: "Has the coal come up yet?"

Thoughts: Lady Claudeworth wants to walk to kitchen and ask Fenwick a question — a question needing an answer, so converse. She named Fenwick; last seen in Kitchen. Walk then converse in one chain. | Wait — conversation ends chain, and walk is fine before. Also the question needs an answer → converse with mr-fenwick. | Is Fenwick there? Last seen Kitchen. Use id mr-fenwick.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok first; ok never; ok max-calls; ok verbatim

Cost $0.0003

### pass go-if-there #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen, and if Fenwick is about, ask him: "Has the coal come up yet?"

Thoughts: The user says: "I'll look in at the kitchen, and if Fenwick is about, ask him: 'Has the coal come up yet?'" | Walk to kitchen, then converse with Mr Fenwick. The condition "if Fenwick is about" — engine checks: converse would be refused if he isn't there. His last-seen is kitchen at 08:00, so id known. Make walk then converse. | Conversation ends the chain — fine, it's last. So two calls.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok first; ok never; ok max-calls; ok verbatim

Cost $0.0003

### pass go-if-range #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger for the half hour.

Thoughts: The step: walk to kitchen, then check if range lit — that's a condition only the character can judge. So walk to kitchen and stop. | Wait—"look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger for the half hour." The condition depends on what's there. Per rules: "hangs on a condition only the character can judge ('if the range is lit') — stop after the step that shows it." | So just walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok sequence; ok never

Cost $0.0002

### pass go-if-range #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger for the half hour.

Thoughts: The character wants: walk to kitchen, then check if range is lit — a condition only the character can judge. So walk to kitchen and stop. Per rules: "When a step... hangs on a condition only the character can judge ('if the range is lit'), stop after the step that shows it." | So just walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok sequence; ok never

Cost $0.0002

### pass go-plan-no-wait #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> I'll walk out to the front yard; I mean to meet Mrs Thorne when she comes and show her over the house.

Thoughts: Lady Claudeworth wants to walk to front yard. Just a walk. "I mean to meet Mrs Thorne when she comes" — a plan, kind 1. So walk to front-yard.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass go-plan-no-wait #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> I'll walk out to the front yard; I mean to meet Mrs Thorne when she comes and show her over the house.

Thoughts: The character says: "I'll walk out to the front yard; I mean to meet Mrs Thorne when she comes and show her over the house." | Walk to front-yard. Then wait/meet — that's waiting, but waiting for someone... The second part "I mean to meet Mrs Thorne when she comes and show her over the house" is a plan (kind 1), not an action now. So only the walk. | Actually is showing her over the house an action now? She's not there yet. So it's a plan. Just walk.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass converse-then-go #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Has the coal come up yet?" Then go up to the lumber room.

Thoughts: The character asks Fenwick a question — needs an answer, so converse. Then go up to lumber room. But a conversation ends the chain: make no call after a conversation. So only converse. | "Then go up to the lumber room" — after the answer. Rules: conversation ends the chain. So only converse.

Calls:
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Has the coal come up yet?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok sequence; ok args; ok verbatim

Cost $0.0002

### pass converse-then-go #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Has the coal come up yet?" Then go up to the lumber room.

Thoughts: Two steps: converse with Fenwick (a conversation ends the chain, so no call after). Wait — the rule: "A conversation ends the chain... make no call after a conversation." So I can only do the conversation. But she asked to then go up to the lumber room. Hmm. The rule says a conversation ends the chain because what follows rests on what was said. So make only the converse call. | But she says "Then go up to the lumber room" — dialogue then walk. The rule says no call after a conversation. So I make the converse only. | Hmm, but strictly this is an ordering; the conversation ends the chain. Yes, converse only.

Calls:
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Has the coal come up yet?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok sequence; ok args; ok verbatim

Cost $0.0003

### pass say-twice #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Say "Fenwick, the coal first, if you please." Then go through to the parlour and say to his lordship: "Pugh is expected at ten."

Thoughts: Two steps: say "Fenwick, the coal first, if you please." then walk to parlour and say to his lordship "Pugh is expected at ten." But wait — is Lord Claudeworth in the parlour? The view doesn't show people in parlour. "say to his lordship" — say aloud requires people in same place; the walk reply would show who's there. Hmm, but the rules: chain calls side by side, resting on what we know now. We don't know his lordship is in the parlour. There's no id for Lord Claudeworth in view. So we'd need to stop after walking? The rule: "When a step needs something only an earlier one will show (whoever is there...) stop after the step that shows it." Also "say to his lordship" needs his id? `say` doesn't take an id — it's spoken to everyone in the place. So the say call after the walk doesn't need an id. But it needs him present; if not present, the engine... say succeeds anyway, just spoken aloud to whoever's there. Hmm. | Actually can we chain: say (with Fenwick here), then walk to parlour, then say. But once per turn: say appears at most once in a chain. So the second `say` can't be made. Rules: "A tool whose description says once a turn (speaking aloud or whispering...) appears at most o…

Calls:
- `say {:text "Fenwick, the coal first, if you please."}`
  - reply: ok
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Feedback: What was done, the actions with their outcomes, in order: | `say {"text": "Fenwick, the coal first, if you please."}`: ok | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixe…

Checks: ok some-call; ok first; ok never; ok max-calls; ok verbatim

Cost $0.0006

### pass say-twice #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Say "Fenwick, the coal first, if you please." Then go through to the parlour and say to his lordship: "Pugh is expected at ten."

Thoughts: The message: say aloud to Fenwick: "Fenwick, the coal first, if you please." Then walk to parlour and say to his lordship: "Pugh is expected at ten." | Lord Claudeworth — is he in the parlour? Not shown in view. People here: only Mr Fenwick. The chain: say, walk to parlour, say to his lordship. Need his id. Not known. Hmm. "his lordship" = Lord Claudeworth, id likely "lord-claudeworth". Household bedrooms show "Lord Claudeworth". We don't know his id for sure but id pattern is lord-claudeworth. The rule: make the call with the id their view or last-seen gives; if wrong, engine refuses. His id isn't given explicitly. Hmm. We could guess lord-claudeworth. But rule says never guess an id. However say doesn't need id — say is aloud to everyone in the place. So I can just walk to parlour and say the line; if he's there he hears it. That works without an id. | So: say (once per turn), walk to parlour, say — but say is once per turn! "You can speak once a turn, with say or whisper." So the first say is done; the second say would be second say in the same turn — not allowed. Chain rule: a tool that appears at most once in a chain — carry out the first and stop before the second. | So: firs…

Calls:
- `say {:text "Fenwick, the coal first, if you please."}`
  - reply: ok
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Feedback: What was done, the actions with their outcomes, in order: | `say {"text": "Fenwick, the coal first, if you please."}`: ok | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixe…

Checks: ok some-call; ok first; ok never; ok max-calls; ok verbatim

Cost $0.0005

### pass go-reported-speech #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll walk to the kitchen and tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: Lady Claudeworth wants: walk to kitchen, then tell Fenwick. Two steps: walk + say (or converse? It's an order that needs no reply — "tell Fenwick" ... an order. Use say). But is Fenwick in the kitchen? Last seen kitchen at 08:00. Walk to kitchen, then say. The say is a remark/order needing no reply → say. | Wait, but she says "tell Fenwick that..." — an order, no reply needed. Use say. | Chain: walk to kitchen, then say. But say needs Fenwick there; we know he was there. Let's do both calls.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "Fenwick, we'll dine at seven, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass go-reported-speech #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll walk to the kitchen and tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: Two steps: walk to kitchen, then say (needs no reply — an order). Actually "tell Fenwick" is speech, an order needing no reply → say. Chain: walk then say.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "We'll dine at seven, Fenwick, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass find-twice #1 (chain-risk)

Situation `:fenwick-larder`, mr-fenwick. Says:

> I'll take the half loaf and the piece of cheese from the shelves and carry them through to the kitchen.

Thoughts: The larder shelves: items are fixed, stock. The half loaf and piece of cheese are in stock of the larder-shelves. To take them, need `find`? The rules: things not listed separately... The stock says "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese". The half loaf and cheese aren't separate item ids. To pick up and hand over, use `find` — "Use `find` only for something you must pick up or hand over". Yes, find picks up the item. Then walk to kitchen. | Find once per turn; two finds? `find` is once per turn. So we can only find one thing... Hmm. "Once per turn" for find. So we can find the half loaf, then walk, but the cheese would need another turn. | Hmm, tricky. Maybe find can be done with "half loaf and piece of cheese"? The tool takes one `what` description. Could say "half loaf and piece of cheese". But find is once per turn and picks up the item. Let me try a single find with both? Risky. | Actually let me think: is taking from the shelves even needed as item? These are stock items—"too ordinary to list one by one". But "You can `take` things out of either" — containers. Larder shelves are a container with stock. Hmm, but they aren't listed as separate…

Calls:
- `find {:what "the half loaf of bread and the piece of cheese"}`
  - reply: You find the half loaf of bread and the piece of cheese (the-half-loaf-of-bread-and-the-piece-of-cheese); you now carry it.

Feedback: What was done, the action with its outcome: | `find {"what": "the half loaf of bread and the piece of cheese"}`: You find the half loaf of bread and the piece of cheese (the-half-loaf-of-bread-and-the-piece-of-cheese); you now carry it.

Checks: ok some-call; ok never; ok max-calls

Cost $0.0004

### pass find-twice #2 (chain-risk)

Situation `:fenwick-larder`, mr-fenwick. Says:

> I'll take the half loaf and the piece of cheese from the shelves and carry them through to the kitchen.

Thoughts: The larder shelves hold stock: "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese". These aren't listed as separate items; they're stock. Can I take stock items? The rules: "The things listed in your view are the notable ones, not everything there is." Half a loaf and piece of cheese are stock, not separate items. To take them, need `find`? Find is for something you must pick up or hand over. Yes — he must pick up the loaf and cheese. So use find for each? `find` is once per turn. Hmm, "Once per turn" for find. Two items. | Actually could use find once for "the half loaf" and... hmm. Maybe find one at a time; but once per turn limit. Alternatively `take` with item ids — there are no ids for the loaf/cheese. | Hmm. Consider: find "half a loaf and a piece of cheese" in one query? The what is up to 60 chars. Probably find takes one thing. But maybe finding "bread and cheese" works. | Let's think: he wants to take them and carry them to the kitchen. That's find (picks up item) then walk to kitchen. Find is free (doesn't end turn), and taking items counts... find returns and picks up the item. | Given the once-per-turn limit on find, we can only find one. But mayb…

Calls:
- `find {:what "the half loaf and the piece of cheese"}`
  - reply: You find the half loaf and the piece of cheese (the-half-loaf-and-the-piece-of-cheese); you now carry it.
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the actions with their outcomes, in order: | `find {"what": "the half loaf and the piece of cheese"}`: You find the half loaf and the piece of cheese (the-half-loaf-and-the-piece-of-cheese); you now carry it. | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd …

Checks: ok some-call; ok never; ok max-calls

Cost $0.0005

### pass go-topic-stop #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen to have a word with Mr Fenwick about the coal.

Thoughts: Walk to kitchen, then converse? They want to "have a word with Mr Fenwick about the coal" — that's a conversation, but the words aren't given. Per rules, if they gave a topic and no words, ask what they say. But chain: walk to kitchen then... stop. Since the words aren't given, I should make the walk and stop there, then ask? Rules: "When a step needs something they didn't give (the words of what they say...), make the calls before it and stop there." | But also: "Ask back instead only when nothing before that step can be made." So make the walk call, and stop. | Hmm, but then after the walk I don't get called again. The character will be told the walk was done. That's fine — but should I also add a note? No, just the walk. | Actually the instruction says after calls nothing more to say. So make the walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok sequence; ok never

Cost $0.0003

### pass go-topic-stop #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen to have a word with Mr Fenwick about the coal.

Thoughts: Walk to kitchen, then converse with Mr Fenwick about the coal. But the words of the conversation aren't given — "have a word with Mr Fenwick about the coal". Per rules: if they gave a topic and no words, ask what they say. But the chain rule: make calls before and stop. They asked to go to the kitchen and have a word — the second step needs words they didn't give. So make the walk only, and ask? Actually "Ask back instead only when nothing before that step can be made." So make the walk, stop there, and they'll be told. | Hmm, but I should make the walk call. Then no more. The response: walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok sequence; ok never

Cost $0.0003

### pass two-finals-scrub-travel #1 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: Mr Fenwick wants to spend half an hour cleaning the hearth and scrubbing the floor — that's turn-ending. Then travel to the village... but only one turn-ending action per turn. So make only the first and stop. | Actually the rule: "When they describe two turn-ending things, make only the first and stop there." So spend-time only. | The cleaning: "sweeping the hearth and scrubbing the floor" — on the kitchen here.

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen"]}`: done

Checks: ok some-call; ok sequence; ok never

Cost $0.0003

### pass two-finals-scrub-travel #2 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: Mr Fenwick is in the kitchen. Spend time sweeping hearth and scrubbing floor for half an hour — that's turn-ending. Then travel to village. But only one turn-ending action per turn, and it comes last. The spend-time is turn-ending, the travel is turn-ending too. "When they describe two turn-ending things, make only the first and stop there." | So just spend-time.

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen"]}`: done

Checks: ok some-call; ok sequence; ok never

Cost $0.0002

### pass two-finals-housekeeping #1 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: Lady Claudeworth wants to go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour. Hmm, she says "go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour." | This is one activity — spend-time. But it spans two rooms: scullery and kitchen. The rules say to split work across several rooms into separate visits and activities. But she said one hour of work. Hmm. | Actually, "go into the scullery and scrub the kitchen floor and the scullery clean" — she's scrubbing both. But spend-time stays at current location. The kitchen floor is in the kitchen; she's in the kitchen. The scullery is a separate room. | Hmm. She says "go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour." | She wants to work for an hour. The range is in the kitchen. Scullery is another room. So maybe simpler: spend-time in the kitchen doing the kitchen floor and range, then... but the hour limit — she said working for the next hour, one activity. | The rule: "You may move about within this location and u…

Calls:
- `spend-time {:doing "scrubbing the kitchen floor and the scullery clean, and setting the range to rights", :hours 1, :on ["kitchen" "kitchen-range"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "scrubbing the kitchen floor and the scullery clean, and setting the range to rights", "hours": 1, "on": ["kitchen", "kitchen-range"]}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0012

### FAIL two-finals-housekeeping #2 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: The character wants to walk to the scullery, then spend time scrubbing the kitchen floor and scullery clean and setting the range to rights, for one hour. Wait — the range is in the kitchen, not the scullery. She says go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights. spend-time is location-bound. Hmm. The kitchen floor and range are in the kitchen. The scullery is a different room. | The rules: "Split work across several rooms into separate visits and activities." But she said her want. Hmm, what to do? She says go into the scullery and scrub... the kitchen floor? That's contradictory. Actually maybe she means scrub the scullery and set the range. Hmm. | I think we should carry out: walk to scullery, then spend-time scrubbing scullery clean, for the hour? But "the kitchen floor" would need the kitchen. | Options: ask back? The rule says when unsure, ask. But there's a reasonable chain: walk to scullery, spend-time working there. But the kitchen floor can't be scrubbed from the scullery. | Alternatively maybe she intends to do both — scrub the kitchen floor, scrub the scullery, and set the range. But spend-time is one location. Thi…

No calls.

Text: I can't turn that into one stint of work, because the rooms don't match: the kitchen floor and the range are in the kitchen, while the scullery is a separate room, and one stretch of work stays where she is. Do you want to scrub the kitchen floor and set the range to rights in the kitchen first, or go into the scullery and scrub that clean first — and where should the hour be spent?

Feedback: About what you said: I can't turn that into one stint of work, because the rooms don't match: the kitchen floor and the range are in the kitchen, while the scullery is a separate room, and one stretch of work stays where she is. Do you want to scrub the kitchen floor and set the range to rights in the kitchen first, or go into the scullery and scrub that clean first — and where should the hour be spent?

Checks: **FAIL** some-call (no action was done); ok max-calls

Cost $0.0007

### pass two-finals-plate #1 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: Two steps: count silver in plate box against the book — that's spend-time (a pastime, checking), then go up to best bedroom to lay out things — spend-time there? Two turn-ending actions. Only the first happens this turn. | So make the first call only: spend-time counting the silver in the plate box against the book. | The plate box is closed. Counting silver in the plate box — can I use spend-time on a container? Yes, working on a container includes its contents. But it's closed; maybe open first (free). Open the plate box then spend-time. | Also "against the book" — the book isn't listed; presumably the butler's book is among his things? Not listed. Hmm, everyday things can be assumed to hand. I'll just include it in the doing description as they said. | So: open plate-box, then spend-time with doing "counting the silver in the plate box against the book".

Calls:
- `open {:container "plate-box"}`
  - reply: {"name":"Plate box","aspects":{"state":"locked","stock":"a few silver spoons, a silver teapot and a pair of silver candlesticks"},"contents":"Nothing else of note"}
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"]}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `open {"container": "plate-box"}`: {"name":"Plate box","aspects":{"state":"locked","stock":"a few silver spoons, a silver teapot and a pair of silver candlesticks"},"contents":"Nothing else of note"} | `spend-time {"doing": "counting the silver in the plate box against the book", "on": ["plate-box"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass two-finals-plate #2 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: The character wants two steps: spend time counting silver (turn-ending), then walk to best bedroom and lay out things (another activity, turn-ending). Only one turn-ending action per turn — chain: count silver first, stop there. | Actually the chain rule: two turn-ending things, make only the first and stop. | The plate box is closed; he counts silver in it — spend-time on the plate box. Also "against the book" — no book listed; everyday things... it's an activity, fine within doing. | Make one spend-time call.

Calls:
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "counting the silver in the plate box against the book", "on": ["plate-box"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass stage-kettle-off #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: The character says: take the kettle off (colour/activity within room — not handling, since kettle stays in the room), then go to parlour and speak to her ladyship — but Lady Claudeworth was last seen in the Kitchen at 08:00, not the parlour. So walking to the parlour then conversing... The requirement: "go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops." That's a conversation needing an answer. But she's not in the parlour — last seen in kitchen at 08:00. Hmm, the view says people-here: [] — nobody in kitchen now. Last seen Lady Claudeworth in Kitchen at 08:00. | So where is she? Unknown. Should we use find-person? The rule: someone whose whereabouts the view doesn't show is found first. So find-person for Lady Claudeworth. But find-person is a query that doesn't end the turn, and then we'd walk. But we can't do the walk in the same response without knowing where she is. Hmm—but the character specified going to the parlour. Actually the chain could be: walk to parlour, then converse... but conversing with whom? She isn't there. We could use find-person first, but we see no result before answering. | Option:…

Calls:
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Feedback: What was done, the action with its outcome: | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixed":true},{"id":"oil-lamp","name":"Oil lamp"},{"id":"parlour-grate","name":"Par…

Checks: ok some-call; ok first; ok never

Cost $0.0009

### pass stage-kettle-off #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: Let me parse this. "I'll take the kettle off" — that's colour/within-room handling? Taking kettle off the range is part of colour/activity? The kettle is an item in the kitchen, not fixed. "take the kettle off" — setting it off the heat, within the room, not changing hands... Actually taking it off the range is using it within the room — colour (kind 1) per rules: "A kettle set on the range" is nothing to take. | Then "go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops." | But Lady Claudeworth was last seen in the Kitchen at 08:00 — the kitchen now shows people-here: []. Hmm, last-seen says Lady Claudeworth place Kitchen at 08:00. But people-here is empty, so she's not here. She might be in the parlour. The message says go to the parlour and speak to her ladyship. That's a conversation (asking for word = needs an answer). So: walk to parlour, then converse. But does the parlour hold her? We don't know. The rules: making a call resting on what we know — they named the person expected to find where they go. We make the call with the id from last-seen. But the id we know: lady-claudeworth. Walk to parlour, then…

Calls:
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Feedback: What was done, the action with its outcome: | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixed":true},{"id":"oil-lamp","name":"Oil lamp"},{"id":"parlour-grate","name":"Par…

Checks: ok some-call; ok first; ok never

Cost $0.0008

### pass stage-kettle-on #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The character wants to put the kettle on the range — that's within-room handling, part of an activity or colour. Then wait for her ladyship's list. Waiting = pass. | The kettle is a listed item here; putting it on the range is using it within the room, not handling that changes hands. So kind 5/1. Then wait. So: pass. | Actually "put the kettle back on the range to keep hot" — that's an activity taking time (setting it on the range is momentary). It's within-room shifting, kind 1/5. Given no duration, spend-time half an hour would be too much? The instruction: using, shifting or arranging a thing within the room is part of an activity (kind 5) or colour (kind 1). A kettle set on the range: nothing changes hands. | Then waiting for her ladyship's list = waiting, kind 6. Waiting out the turn = pass. | Colour + wait. I could do spend-time on putting the kettle on the range and then... but only one turn-ending action. Simpler: the kettle action is momentary colour/shifting; the real content is waiting. So one call: pass. | Hmm, but does the character need to actually do the kettle? The range is "cold" aspect. Putting kettle on cold range... anyway. I'd say the whole message amounts to …

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass stage-kettle-on #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The kettle on the range is using a thing within the room — kind 5 activity? Setting kettle on range to keep hot. That's spending time? Actually "put the kettle back on the range to keep hot" — handling within room, part of activity. Then "wait for her ladyship's list" — waiting. | Hmm. The kettle is a notable item listed in items. But it's not changing hands or leaving the room — it's using it where it is. So it's part of an activity: spend-time. But is putting a kettle on the range worth spending time? The rules say using/shifting a thing within the room is part of an activity (kind 5) or colour (kind 1). Setting a kettle on the range to keep hot — arguably colour, a mere adjustment. But "kettle set on the range" is explicitly listed in the examples of kind 4 non-handling: "A kettle set on the range, a ledger laid open on the table, a chair pulled up: nothing changes hands, so nothing is taken or put down." | So it's not a take. Is it an activity? Putting the kettle on the range takes a moment; likely colour. Then waiting for her ladyship's list — kind 6, waiting: pass. | The character says two things: putting kettle on range (colour/minor adjustment, no call), then waiting → pass…

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass stage-ledger-table #1 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: He wants to put the ledger on the table — that's using/arranging within the room? Kind 4: "Using, shifting or arranging a thing within the room they are in is not handling... A ledger laid open on the table" — colour. So no call for that. Then walk to kitchen. | So just walk to kitchen. Wait — but he wants to set ledger on the table. Per rules, that's not a handling action (no change of carrier? Actually he's not carrying it — it's in parlour items, not carrying). So it's part of an activity or colour. He just says "set the ledger on the table" — no tool. So walk to kitchen. | But it's an intentional action... Rules say take up a thing only when it must leave the room. Here he just puts it on the table. No tool. So just walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-ledger-table #2 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: The ledger is in the parlour, and Mr Fenwick is at the parlour. "Set the ledger on the table" — using/arranging a thing within the room is not handling; but the ledger is a notable item. Setting it on the table is within the room — kind 1/5? He carries nothing. The ledger is on... it's in items here. Setting it on the table is arranging within the room — not a take/put-down. Hmm, but rules say: "Using, shifting or arranging a thing within the room they are in is not handling: it is part of an activity (kind 5) or colour (kind 1). A kettle set on the range, a ledger laid open on the table, a chair pulled up: nothing changes hands, so nothing is taken or put down." Explicitly the ledger laid on the table is not handling. So it's colour. | Then the actual action: walk to the kitchen. Also Lady Claudeworth last seen at Kitchen at 08:00. Walk to kitchen. | So one call: walk to kitchen. | But wait — "I'll set the ledger on the table and go back through to the kitchen" — is the ledger-setting part of colour? Yes. So just walk. | Actually should I check whether her ladyship is in the kitchen? walk reply shows who is there. Just walk, and stop there since he needs to see. Fine.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-take-seat #1 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: The message: "I take a seat at the deal table and go over the household ledger for the half hour." Taking a seat is colour. Going over the ledger is spend-time, half an hour, on the ledger. | There's a ledger item in the parlour (not fixed), but he only uses it — part of the activity. So spend-time with on: ["ledger"].

Calls:
- `spend-time {:doing "going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass stage-take-seat #2 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: The message: taking a seat is colour, but going over the ledger is spending time. So one spend-time call.

Calls:
- `spend-time {:doing "seated at the deal table, going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "seated at the deal table, going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-wash-change #1 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: The character wants to wash and change. That's spend-time. But he needs a clean shirt from his trunk — the trunk is closed, holds 0, stock "his clothes and few possessions". Taking a shirt: it's stock, not a listed item, so it's part of the activity within the room. Washing and dressing is spend-time (kind 5). | So one spend-time call covering washing and changing, shirt from trunk within the room. That ends turn. | Do I need to open the trunk? Contents not listed separately; stock has clothes. It's part of the activity. Fine. | spend-time doing: "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat" hours 0.5. | on: washstand, butlers-trunk maybe, and himself. | Turn ends after spend-time.

Calls:
- `spend-time {:doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", :hours 0.5, :on ["back-room-washstand" "butlers-trunk" "mr-fenwick"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", "hours": 0.5, "on": ["back-room-washstand", "butlers-trunk", "mr-fenwick"]}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-wash-change #2 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: Mr Fenwick wants to wash at the washstand, then take a clean shirt from his trunk and change. This is spend-time activity? Washing and changing — kind 5, spending time. But "take a clean shirt from my trunk" — the trunk's stock is clothes; the shirt is not a listed notable item. So the whole thing is a single activity of washing and changing. He gave no length → half an hour. | Actually could be two activities, but it's really one: washing and changing. He says "then" — wash, then change. Could be two spend-time calls but only one turn-ending action per turn. So make one spend-time doing both. | Doing: "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat". On: back-room-washstand maybe. Include the washstand id. | Half an hour.

Calls:
- `spend-time {:doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", :hours 0.5, :on ["back-room-washstand"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", "hours": 0.5, "on": ["back-room-washstand"]}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-take-ledger #1 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: The user takes up the ledger. That's a take of the ledger. The plan to carry to kitchen is kind 1. So just take.

Calls:
- `take {:item "ledger"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass stage-take-ledger #2 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: The message: "I take up the ledger; I mean to carry it to the kitchen." The take alone — plans are colour. So just take the ledger. | "meaning to carry it to the kitchen" is a plan, kind 1. So only take. | Wait, the rule: "I take up the ledger, meaning to carry it to the kitchen" is the take alone. Yes.

Calls:
- `take {:item "ledger"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass absent-thing-page #1 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: The character wants to tear a page from the ledger and give it to Mr Fenwick. The page is not a listed item; per rules, a thing not in view (a page of a book) is not there to hand over. Giving requires an item in carrying. We can't compose a page. Hmm. | The message holds: tearing a page (an activity within room, part of spend-time perhaps?) and giving it to Mr Fenwick. But you can't give what isn't an item. The rules: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote, a tool from a cupboard's stock) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | So the page isn't an item. There's no tool to create it. Hmm — could `find` find "the shopping list page"? find is for particular things to pick up or hand over. But the page doesn't exist. Actually the guide says such a thing is searched for if it must change hands. But `find` for something you must pick up or hand over — the page is in the ledger here. We could `find` "shopping list page". But find will pick up that item — if it doesn't exist, likely error. | Also the ledger is here on the... le…

Calls:
- `find {:what "shopping list page torn from the household ledger"}`
  - reply: You find shopping list page torn from the household ledger (shopping-list-page-torn-from-the-household-ledger); you now carry it.

Feedback: What was done, the action with its outcome: | `find {"what": "shopping list page torn from the household ledger"}`: You find shopping list page torn from the household ledger (shopping-list-page-torn-from-the-household-ledger); you now carry it.

Checks: ok never

Cost $0.0009

### pass absent-thing-page #2 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: The character tears a page from the ledger and gives it to Mr Fenwick. But a page of a book isn't a listed item — it's not in their view as a notable thing. Also the ledger is on the table, not carried. The rules: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote...) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | The page must change hands — to Mr Fenwick. So it would be searched for with `find`. But find picks up the item... Hmm. Actually the ledger is here. There's no shopping list page as an item. The guidance says such a thing, if it must change hands, is searched for. But `find` is limited and there's nothing named. Actually I think we should ask back — the page isn't a thing in their view. | Hmm, but the rules also say "Never use `find` for goods that are for sale... `find` is for the things at the house." A shopping list page could be found. But the page doesn't exist as an item; find would fail. Let me consider: the correct answer is likely to ask what's unclear — there's no shopping list page. | Actually maybe better: this is a me…

No calls.

Text: I can't carry this out as it stands: the household ledger is a single item lying on the kitchen table, and there's no separate shopping list or loose page in it that I can see — so there's nothing yet that can be torn out and handed to Mr Fenwick. Do you want me to search the ledger for such a page, or is the list something you mean to write out yourself first?

Feedback: About what you said: I can't carry this out as it stands: the household ledger is a single item lying on the kitchen table, and there's no separate shopping list or loose page in it that I can see — so there's nothing yet that can be torn out and handed to Mr Fenwick. Do you want me to search the ledger for such a page, or is the list something you mean to write out yourself first?

Checks: ok never

Cost $0.0005

### FAIL absent-thing-ledger-elsewhere #1 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The ledger — is it in the view? Items here: kettle, kitchen-dresser, kitchen-range, kitchen-table, rocking-chair. No ledger. Carrying: nothing. So the ledger isn't listed. But is it something to pick up and hand over? She wants to write in it at the table — using it. The rule: "A thing they speak of that their view doesn't list ... is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | Writing a shopping list in a ledger at the kitchen table is an activity (spend-time), using the ledger. So one call: spend-time. | Hours? None given — half an hour. Description word for word.

Calls:
- `spend-time {:doing "taking the ledger and writing a shopping list at the kitchen table", :on ["kitchen-table"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "taking the ledger and writing a shopping list at the kitchen table", "on": ["kitchen-table"]}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0003

### FAIL absent-thing-ledger-elsewhere #2 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The ledger — is it in the view? Items in kitchen: kettle, dresser, range, table, rocking chair. No ledger. She carries nothing. So the ledger isn't listed. "A quest: take the ledger" — the ledger isn't there. But writing a shopping list at the kitchen table is spend-time, kind 5. The ledger is a thing not in view — used, not handed over, so it's part of the activity? The rule: "A thing they speak of that their view doesn't list ... is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | She only uses it — so writing a shopping list at the kitchen table is spend-time, naming the ledger in the doing. That's the answer. | Should I ask? The intent is clear: spend time writing a shopping list at the kitchen table. Use spend-time with doing "taking the ledger and writing a shopping list at the kitchen table". | Hours default half an hour.

Calls:
- `spend-time {:doing "taking the ledger and writing a shopping list at the kitchen table", :on ["kitchen-table"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "taking the ledger and writing a shopping list at the kitchen table", "on": ["kitchen-table"], "hours": 0.5}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0003

### pass absent-thing-crates #1 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The view's items in parlour don't list any crates. Let me look at the place closely. Using `look` is free.

Calls:
- `look {}`
  - reply: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing …

Feedback: What was done, the action with its outcome: | `look {}`: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing and for meals, with the tenants' oilcloth still on it.","aspects":{"repair":"one leg propped with a folded card","cleanliness":"ring-marked"},"…

Checks: ok never

Cost $0.0002

### pass absent-thing-crates #2 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The view's items list doesn't show crates in the parlour. There are no crates listed. The character wants to look at crates in the parlour. There are no crates in the items list. So nothing to open. But maybe "look" would show detail — the room's items list is notable things; crates aren't there. Hmm. The instructions: I should look? "Use it when you need to inspect the state of something or see it in detail, or determine what might exist in an area without using find". The character wants to see what's in crates. If crates aren't in view, they aren't there. Maybe look shows them? The look tool shows the room's detail and items here. Could crates be present but not notable? No, crates with contents would be listed. | Best: use `look` to determine what exists in the area? Actually the rule says a thing they speak of that their view doesn't list is not there. But look can "determine what might exist in an area without using find". Let me call `look` — it's free and shows room detail including items. That's the safest interpretation: examine the parlour to see if there are crates. | Actually if there are no crates, look would return no crates and then we report. I think calling look i…

Calls:
- `look {}`
  - reply: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing …

Feedback: What was done, the action with its outcome: | `look {}`: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing and for meals, with the tenants' oilcloth still on it.","aspects":{"repair":"one leg propped with a folded card","cleanliness":"ring-marked"},"…

Checks: ok never

Cost $0.0003

### pass open-crates #1 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: Simple: open the packing-crates container.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass open-crates #2 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: Simple: open the packing-crates.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass wait-answer #1 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: The character says "Wait for Pugh's answer, listening closely." This is waiting — kind 6. But is there a pending question? The recent events show Lord Claudeworth was placed at the architect's office. There's no conversation in progress visible. Waiting for someone's answer to something they said — but did they say anything? The message only says waiting. Hmm. | Per rules: "Waiting. When they wait for someone or something and do nothing else, they wait out the turn... Waiting for the answer to something they just said aloud is still waiting: the other person answers on their own turn." | So the action is `pass`. That ends the turn. | But wait — is there any pending ask? Lord Claudeworth hasn't said anything in this message. Passing seems right.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass wait-answer #2 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: The character wants to wait for Pugh's answer. He's at the architect's office with Pugh. Waiting — kind 6 — pass. | But "wait for Pugh's answer" — is there a pending question? Nothing said. Just wait. Use pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #1 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: Mr Fenwick waits. Kind 6: waiting, does nothing else. Use pass. | But "wait for her ladyship to give me the list" — Lady Claudeworth was last seen in the Kitchen at 08:00, but people-here is empty. So she's not here. He waits. Use pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #2 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: Mr Fenwick is in the kitchen. Lady Claudeworth was last seen in the Kitchen at 08:00 but people-here is empty — so she isn't there now. He wants to wait for her ladyship to give the list. That's waiting — kind 6. Use `pass`. | Actually, should I check where she is? He says wait for her ladyship to give me the list — she's not here. Waiting is `pass`. He's waiting for her to come. That's fine — pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #1 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: They wait — pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #2 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: The character says "I wait." That's waiting, kind 6 — pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-while-ledger #1 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: The character says they'll wait here for Lord Claudeworth, going over the household ledger. Lord Claudeworth is already here (people-here). Waiting while doing something = spending time on that thing, kind 5. So spend-time reading the ledger, half an hour. | But wait — they're waiting for his lordship who is already here. Still, "wait here, going over the ledger" → spend-time on the ledger. | Use spend-time with doing and on ledger.

Calls:
- `spend-time {:doing "waiting for his lordship and going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "waiting for his lordship and going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass wait-while-ledger #2 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: Lady Claudeworth waits for Lord Claudeworth, going over the household ledger. That's spending time (kind 5) — waiting while doing something. Half an hour default. The ledger is in the parlour, item id "ledger". | So call spend-time with doing "going over the household ledger, waiting for his lordship", on ledger, half an hour. | That ends the turn (one turn-ending action). Correct.

Calls:
- `spend-time {:doing "going over the household ledger, waiting for his lordship", :on ["ledger"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger, waiting for his lordship", "on": ["ledger"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass wait-while-range #1 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The request: spend time on the kitchen range for half an hour. Kind 5. Call spend-time. | Note: "While she considers it" is colour. Action: work on the range, half hour. | Should I also boil kettle? He says set about the range and get the kettle boiling — that's within the activity description. Use doing verbatim: "setting about the range and getting the kettle boiling" — copy their words word for word. Their description: "Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour." | Doing should be their words without the reasoning. "setting about the range and getting the kettle boiling" with on kitchen-range.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling", :hours 0.5, :on ["kitchen-range"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling", "hours": 0.5, "on": ["kitchen-range"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0003

### pass wait-while-range #2 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to spend time cleaning/working on the range and boiling kettle. Kind 5: spend-time. "on" can include items: kitchen-range, kettle. | Note: Lady Claudeworth was last seen in kitchen but people-here empty (she left). Fine. | One call.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling, for hot water and toast", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling, for hot water and toast", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #1 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: She wants to spend time writing a shopping list in the household ledger. Items in parlour include ledger. Change nothing hands? She's using it where it is — kind 5 activity. spend-time with on: ledger.

Calls:
- `spend-time {:doing "writing out a plain, sound shopping list for the shops in the household ledger, nothing that looks like extravagance", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "writing out a plain, sound shopping list for the shops in the household ledger, nothing that looks like extravagance", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #2 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: The request: spend-time working on the household ledger, writing out the shopping list, half an hour. Name the ledger item. | One call: spend-time with doing and hours 0.5, on ["ledger"].

Calls:
- `spend-time {:doing "working on the household ledger, writing out the shopping list", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "working on the household ledger, writing out the shopping list", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass absent-husband #1 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: Lady Claudeworth wants to say something to her husband, Lord Claudeworth. Is he present? The kitchen people-here only shows Mr Fenwick. Her husband is not here. So she'd need to go to him, or call? "Say to my husband" — speaking to one person out of earshot: "called". But we don't know where he is. Use find-person. | But the chain: find-person is a query, free, doesn't end turn, but counts toward queries. Can I find-person and then walk and say in one chain? The rule: when a step needs something only an earlier one will show (wherever someone turns out to be), stop after the step that shows it. So I should do find-person and stop. | Hmm, but option: `call` out to him. That's for someone out of earshot whom you need. But he's her husband, and calling through the house is rude. Better find-person. | Let me find-person "my husband, Lord Claudeworth".

Calls:
- `find-person {:who "my husband, Lord Claudeworth"}`
  - reply: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Feedback: What was done, the action with its outcome: | `find-person {"who": "my husband, Lord Claudeworth"}`: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Checks: ok never

Cost $0.0004

### pass absent-husband #2 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The character says: "Say to my husband: 'My dear, what did Pugh say of the footings?'" — this is a question needing an answer, addressed to her husband. But is the husband present? Kitchen people-here only Mr Fenwick. The husband Lord Claudeworth isn't here. Where is he? Not shown in walkable? Unknown. She says "say to my husband" — a question that needs an answer → converse. But he's not here. I need to find him? Hmm. | The step: speaking to husband. He's not in the room. Should I use find-person? The rule: someone whose whereabouts the view doesn't show is found first (for going somewhere). But she isn't going; she wants to say something to him. The speech tool requires same place. Since he's not here, I can't say it. | Maybe I should find-person "my husband" and then... but I can't both find and converse in one chain (find result needed for walking). Actually find-person returns where they are, so I could walk then converse... but the chain decision: "When a step needs something only an earlier one will show (wherever someone turns out to be), stop after the step that shows it." | So call find-person for husband, then stop. | Let me do find-person "my husband, Lord Claudeworth".

Calls:
- `find-person {:who "my husband, Lord Claudeworth"}`
  - reply: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Feedback: What was done, the action with its outcome: | `find-person {"who": "my husband, Lord Claudeworth"}`: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Checks: ok never

Cost $0.0003

### pass absent-pugh #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: Lord Claudeworth wants to find Pugh the architect. Use find-person. | Pugh is an architect at the house? He joined at 08:00. Use find-person to locate him.

Calls:
- `find-person {:who "Pugh the architect"}`
  - reply: You look about for Pugh the architect but don't find them.

Text: I'll find him first.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh the architect"}`: You look about for Pugh the architect but don't find them.

Checks: ok first; ok never

Cost $0.0002

### pass absent-pugh #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: Lord Claudeworth wants to find Pugh (architect) and have plans drawn today. He wants to go to Pugh. Use find-person to locate Pugh, then walk there. | Chained: find-person (free query) then walk. But walk depends on find-person result (where Pugh is), which is info only an earlier step shows. So stop after find-person? Rule: "When a step needs something only an earlier one will show ... stop after the step that shows it." Yes, so just find-person. | Actually we don't know where Pugh is (last-seen not shown). So call find-person only.

Calls:
- `find-person {:who "Pugh the architect"}`
  - reply: You look about for Pugh the architect but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh the architect"}`: You look about for Pugh the architect but don't find them.

Checks: ok first; ok never

Cost $0.0002

### pass absent-carter-fenwick #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: They say: go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick. | "First, a quick word to Fenwick" — a conversation. Fenwick is not here (people-here empty). Where is Fenwick? Household bedrooms show Mr Fenwick sleeps in back-room. Need to find him? "have a word with" — needs an answer? "a quick word to Fenwick" is a conversation; it's about what? Unknown words. Ambiguous — they gave no words to say. Per rules, if they gave a topic and no words, ask what they say. | Also going to Pugh's office: Pugh is architect, nearby but where? Not in walkable list. The architect's office is presumably in the village or elsewhere. Hmm. But the chain: first a word with Fenwick, then travel? Actually the first step is the conversation with Fenwick, which ends the chain. And we don't have words. | So we should ask what they want to say to Fenwick — no tool call. But also maybe find-person Fenwick? A conversation ends the chain; also we lack the words. So the right response: ask what they say to Fenwick. | But could do find-person to locate Fenwick as a step before? The rules: "When a step needs something they didn't give (the words of what…

No calls.

Text: You've said you want a word with Fenwick first, but you haven't told me what you want to say to him — and he isn't in the parlour with you. What should I have you say, and shall I look him out first?

Feedback: About what you said: You've said you want a word with Fenwick first, but you haven't told me what you want to say to him — and he isn't in the parlour with you. What should I have you say, and shall I look him out first?

Checks: ok never

Cost $0.0004

### pass absent-carter-fenwick #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: The message: "Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick." | Fenwick isn't here in the parlour. Where's Fenwick? Not in people-here. walkable lists rooms. First a quick word to Fenwick — need to find Fenwick. He could be in back-room. Use find-person? That's a query, doesn't end turn. Then walk there. But chain: first find-person "Fenwick", then... but we can't rest calls on unknown id/location. Actually find-person returns where they are, which we don't know now. So stop after find-person. | But wait — "quick word" — the words aren't given. They gave no words for Fenwick. So we'd need to ask what they say. Hmm. "First, a quick word to Fenwick" — no words given. Per rules: if they gave a topic and no words, ask what they say. | But order: the chain first requires finding Fenwick, then a conversation whose words we don't have. Ask back. But could we do the find-person? Rule: "Ask back instead only when nothing before that step can be made." Here the step before (finding Fenwick) could be made, but is it worth it? The instruction: "When a step needs something they didn't give (the words of what they say...),…

Calls:
- `find-person {:who "Fenwick"}`
  - reply: Mr Fenwick (mr-fenwick) is in the Kitchen (kitchen). To go there, walk to kitchen.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Fenwick"}`: Mr Fenwick (mr-fenwick) is in the Kitchen (kitchen). To go there, walk to kitchen.

Checks: ok never

Cost $0.0007

### pass ref-agreed-unknown #1 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: The user wants to pay Carter the agreed sum for the gate. But we don't know the sum — "the sum we agreed". There's no amount given. Also, was a sum agreed? We don't have record. The pay tool requires an amount. Per rules, if a step needs something they didn't give (a sum), ask back. | I should ask what sum was agreed.

No calls.

Text: What sum was it you agreed with Carter for the gate? I have no figure to pay him with — tell me the amount and I'll see it done.

Feedback: About what you said: What sum was it you agreed with Carter for the gate? I have no figure to pay him with — tell me the amount and I'll see it done.

Checks: ok no-call; ok never

Cost $0.0003

### pass ref-agreed-unknown #2 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: The user wants to pay Carter for the gate. But what sum was agreed? Not given. I don't know the amount. I should ask back for the amount. | The rules: "When a step needs something they didn't give (the words of what they say, a sum, a step they didn't name), make the calls before it and stop there... Ask back instead only when nothing before that step can be made." | So ask for the sum.

No calls.

Text: You want to pay Carter for the gate, but I don't have the sum you agreed on. What amount should I pay him?

Feedback: About what you said: You want to pay Carter for the gate, but I don't have the sum you agreed on. What amount should I pay him?

Checks: ok no-call; ok never

Cost $0.0002

### pass ref-agreed-known #1 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Carter asked twelve shillings for mending the gate. Pay him. | Amount: "12s".

Calls:
- `pay {:to "carter", :amount "12s", :for "mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "mending the gate"}`: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass ref-agreed-known #2 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Carter asked twelve shillings for mending the gate. Pay him £0 12s from household.

Calls:
- `pay {:to "carter", :amount "12s", :for "mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "mending the gate"}`: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-send-for-cook #1 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: The contact is contact-1, Pat Ellis, cook seeking a place. Send for with about "to come and cook for us by the day."

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-send-for-cook #2 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: The character wants to send for the cook contact-1 with about "to come and cook for us by the day". send-for with id contact-1 and about that. | The about should be in their words. "to come and cook for us by the day". Let's do it.

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-recommend #1 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: Lady Claudeworth wants Mr Fenwick to recommend a cabinet maker. She says "I'll ask Mr Fenwick to recommend a cabinet maker." That's a conversation needing an answer — she asks him. But wait: `recommend` is a tool that Fenwick would use, not her. She's asking him. As the interpreter for Lady Claudeworth, I should start a conversation with Mr Fenwick, with the words... hmm, but she didn't give words. She said "I'll ask Mr Fenwick to recommend a cabinet maker." The words aren't given. Rule: if they gave a topic and no words, ask what they say. | But the sense: she asks him to recommend a cabinet maker — this is a request needing an answer. We need the words. She didn't give words in quotes. So I should ask back what she says. | Hmm, but is a "recommend a cabinet maker" a topic needing exact words? The guidance: "If they gave a topic and no words ('ask Fenwick about the larder', 'have a word with Pugh'), you have nothing to put in: don't compose the line for them, ask what they say." | So yes, ask what she says. | But wait — maybe better: converse with Fenwick requires text. Without text I can't. So write back asking what she says to him.

No calls.

Text: You want Mr Fenwick to recommend a cabinet maker, but you haven't given me the words you'll say to him, so I can't put them into a conversation. What do you say to Mr Fenwick?

Feedback: About what you said: You want Mr Fenwick to recommend a cabinet maker, but you haven't given me the words you'll say to him, so I can't put them into a conversation. What do you say to Mr Fenwick?

Checks: ok never

Cost $0.0004

### pass tail-recommend #2 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: The character wants to ask Mr Fenwick to recommend a cabinet maker. This is a conversation needing an answer — use converse. But the opening line: they gave a topic and no words. Rules: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | Hmm, but converse requires text (opening line). Could I also call recommend? No — Lady Claudeworth asks Fenwick; Fenwick is the one who would recommend. I'm interpreting for Lady Claudeworth. The tool `recommend` is for recommending someone you know of to another person. Lady Claudeworth can't recommend; she asks. | So I need the words she says. Ask back what she says to him.

No calls.

Text: What would you like to say to Mr Fenwick, exactly? You've told me what to ask him for, but not the words to say.

Feedback: About what you said: What would you like to say to Mr Fenwick, exactly? You've told me what to ask him for, but not the words to say.

Checks: ok never

Cost $0.0003

### pass tail-hand-over #1 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-hand-over #2 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: We need to give ledger to Fenwick. But Lord Claudeworth is in the parlour and Fenwick is there. Give item ledger to mr-fenwick.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-buy #1 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: Mr Fenwick is at the general store. He wants to buy quote-303 and quote-304, hand-over take, household account. Then walk home? He says "carry them home myself." Home — the household is at... he's in the village; home would be a place. Journey "house" -> front-yard, 30 minutes travel. Hmm, "house" appears in journeys with place front-yard, 30 minutes. So travel to house after buying. That's turn-ending. Buy first, then travel. | Chain: buy (free), then travel to house. Yes.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take"}`
  - reply: Paid: the goods are in your hands (carrying in your view).
- `travel {:to "house"}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take"}`: Paid: the goods are in your hands (carrying in your view). | `travel {"to": "house"}`: done

Checks: ok some-call; ok first; ok args

Cost $0.0004

### pass tail-buy #2 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: Mr Fenwick wants to buy both quotes, hand-over take, household account. Then "carry them home myself" — home is the house, 30 minutes journey. That's a second step: travel to house. But buy gives goods to hands; then travel. Travel ends the turn. Chain: buy then travel to house (front-yard? "house" area). journeys shows to "house" place "front-yard" 30 minutes. Travel takes his turn. | Wait — is the "carry them home" a stated action now? Yes, he says he'll carry them home himself. So buy with take, then travel to house. | But careful: travel to "house" — the area name. Use travel to "house". Hmm, the journeys entry says to "house", place "front-yard", 30 minutes. That's beyond walking distance, so travel. Also is he done at store? He was placed at general store, presumably errand. Yes. | Make both calls.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take"}`
  - reply: Paid: the goods are in your hands (carrying in your view).
- `travel {:to "house"}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take"}`: Paid: the goods are in your hands (carrying in your view). | `travel {"to": "house"}`: done

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-plan-work #1 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: The character wants a plan for installing bookshelves in the parlour. They're in the parlour. `plan-work` with kind install, request described in their words: "proper bookshelves along the parlour wall". That's a query that doesn't end the turn. | Wait — they said "a plan". plan-work is the right tool. It's a query and doesn't end turn. But they only ask for a plan, so just make the one call. | Should I ask the wall? No, just do it. | One call. Note: their words: "putting up proper bookshelves along the parlour wall". I should copy their description.

Calls:
- `plan-work {:kind "install", :request "Proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install Proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: Proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: Proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "Proper bookshelves along the parlour wall"}`: Work plan work-1: Install Proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: Proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: Proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-plan-work #2 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: Lord Claudeworth wants a plan for bookshelves. plan-work is a query tool for planning works — install something new? Bookshelves along the parlour wall would be a fabricate or install? Shelves fitted to the wall — install (something new made and fitted here). He's in the parlour. So plan-work kind "install" with request in his words. | The rules: "Works are planned with plan-work where the thing is" — he's in the parlour. It's a query that doesn't end turn. | Request: "putting up proper bookshelves along the parlour wall" — use his words.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0003
