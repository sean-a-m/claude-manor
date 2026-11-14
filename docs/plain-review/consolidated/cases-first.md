# Interpreter cases: consolidated-first-20261114-165059

Approach `first`, interpreter `{:id "deepseek/deepseek-v4.1-flash-1017", :reasoning {:effort "low"}}`, repeat 2, played 170 of 170 runs. Git {:branch "interpreter-guidance", :commit "9103033", :dirty? true}, templates dffd347a50f5, cases a3f09f708ec7.

| kind | passed | actions done | interpreter calls | cost |
|---|---|---|---|---|
| absent-person | 6/6 (100%) | 5 | 6 | $0.0023 |
| chain-risk | 16/18 (89%) | 18 | 18 | $0.0085 |
| colour | 10/10 (100%) | 0 | 10 | $0.0040 |
| free-then-final | 14/14 (100%) | 14 | 14 | $0.0048 |
| go-then-act | 12/12 (100%) | 12 | 12 | $0.0051 |
| journey | 6/6 (100%) | 6 | 6 | $0.0019 |
| long-tail | 10/10 (100%) | 8 | 10 | $0.0027 |
| not-in-view | 6/8 (75%) | 7 | 8 | $0.0037 |
| one-or-several | 16/18 (89%) | 18 | 18 | $0.0067 |
| reference-back | 6/6 (100%) | 4 | 6 | $0.0014 |
| speech-question | 8/8 (100%) | 8 | 8 | $0.0028 |
| speech-remark | 10/10 (100%) | 10 | 10 | $0.0036 |
| stage-business | 13/14 (93%) | 14 | 14 | $0.0050 |
| topic-only | 8/8 (100%) | 0 | 8 | $0.0024 |
| two-finals | 6/6 (100%) | 6 | 6 | $0.0032 |
| wait | 6/6 (100%) | 6 | 6 | $0.0012 |
| wait-while-doing | 6/6 (100%) | 6 | 6 | $0.0016 |
| walk | 4/4 (100%) | 4 | 4 | $0.0010 |
| **total** | 163/170 (96%) | 146 | 170 | $0.0619 |

Failed: one-wait-then-go, go-if-range, go-topic-stop, stage-wash-change, absent-thing-ledger-elsewhere

## Cases

### pass colour-doorway #1 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The message is only colour and no actual action or speech — she stands in the doorway, takes in the room, then "address Fenwick" — but no words given. So ask what she says. | Kind 1 colour only, plus "address Fenwick" with no content. Ask what she says.

No calls.

Text: You've set the scene — standing in the kitchen doorway with the greasy floor and cold range before you — but you haven't given me the words you say to Fenwick. What do you say to him?

Feedback: About what you said: You've set the scene — standing in the kitchen doorway with the greasy floor and cold range before you — but you haven't given me the words you say to Fenwick. What do you say to him?

Checks: ok no-call

Cost $0.0014

### pass colour-doorway #2 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The character only does colour and no speech content? "then address Fenwick" — she addresses Fenwick but no words given. There's a topic but no words. Actually "address Fenwick" gives no words at all. So I should ask what she says. | Kind 1 only: standing, taking in. Then addressing Fenwick with no words — ask what she says to him. | No tool call.

No calls.

Text: You stand in the kitchen doorway taking in the greasy floor and the cold range — but I have no words to put in your mouth to Fenwick. What do you say to him?

Feedback: About what you said: You stand in the kitchen doorway taking in the greasy floor and the cold range — but I have no words to put in your mouth to Fenwick. What do you say to him?

Checks: ok no-call

Cost $0.0002

### pass colour-turn-to-husband #1 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The message is only colour — turning, brushing cuffs. No action. I should say so and ask what they do.

No calls.

Text: That's a gesture and nothing more — no action in it yet. What would you like to do?

Feedback: About what you said: That's a gesture and nothing more — no action in it yet. What would you like to do?

Checks: ok no-call

Cost $0.0002

### pass colour-turn-to-husband #2 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The message is pure colour: turning to husband, brushing dust from cuffs. No action. Say so and ask what they do. | Actually, "I turn to my husband" — colour. Nothing to do.

No calls.

Text: Nothing in that needs doing: turning to your husband and brushing the dust from your cuffs changes nothing in the world. What would you like to do?

Feedback: About what you said: Nothing in that needs doing: turning to your husband and brushing the dust from your cuffs changes nothing in the world. What would you like to do?

Checks: ok no-call

Cost $0.0002

### pass colour-lean-over-counter #1 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: The message is pure colour: chuckle, wipe hands, lean over counter. No action. Nothing is done. Ask what they do? The rule: when a message holds nothing but colour, say so in a line and ask what they do. But should I make a pass call? "they have done nothing yet: say so in a line and ask what they do." No tool call. | But wait — is "lean over the counter to Mr Fenwick" perhaps a prelude to speaking? No speech given. So respond.

No calls.

Text: Briggs chuckles, wipes his hands on his apron and leans over the counter towards Mr Fenwick — but nothing is actually done yet. What does he want to say or do?

Feedback: About what you said: Briggs chuckles, wipes his hands on his apron and leans over the counter towards Mr Fenwick — but nothing is actually done yet. What does he want to say or do?

Checks: ok no-call

Cost $0.0007

### pass colour-lean-over-counter #2 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: This is pure colour — chuckle, wipe hands, lean over counter. No action. Say so and ask.

No calls.

Text: Nothing there needs doing in the world — a chuckle, wiping your hands and leaning on the counter are just manner. What would you like to say or do?

Feedback: About what you said: Nothing there needs doing in the world — a chuckle, wiping your hands and leaning on the counter are just manner. What would you like to say or do?

Checks: ok no-call

Cost $0.0002

### pass colour-raise-voice #1 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: The character wants to call out to the house. Lady Claudeworth asked to hear the account. He wants to call out loudly — call tool with to: lady-claudeworth? She was last seen in the Kitchen at 08:00 but kitchen has no people-here now. So she's out of earshot presumably. He says "raise my voice to the house" — a call. But what words? He gives no words — hmm, the call tool requires text. He says "she asked to hear the account, and I'd sooner say it loudly" — no actual words given. I should ask what he says. | Also calling requires naming the person with `to`. He wants to call Lady Claudeworth. But we have no words for the call. Per guide: "If they gave a topic and no words... don't compose the line for them, ask what they say." So ask.

No calls.

Text: You want to call out through the house to Lady Claudeworth rather than go to her — but you haven't given me the words to call. What do you shout?

Feedback: About what you said: You want to call out through the house to Lady Claudeworth rather than go to her — but you haven't given me the words to call. What do you shout?

Checks: ok no-call; ok never

Cost $0.0003

### pass colour-raise-voice #2 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: The character wants to call out to the house, calling Lady Claudeworth. But he gives no words for the call. He says he'll raise his voice — "she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking." No actual words given. Per rules: if they gave a topic and no words, ask what they say. | Also `call` is for someone out of earshot whom you need. But we should ask for the words. | Should I instead ask? Yes — write back what's unclear: the words of the call.

No calls.

Text: You've told me you mean to raise your voice and call through the house to Lady Claudeworth — but not what you call out. What should the words be?

Feedback: About what you said: You've told me you mean to raise your voice and call through the house to Lady Claudeworth — but not what you call out. What should the words be?

Checks: ok no-call; ok never

Cost $0.0002

### pass colour-mood #1 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: This is kind 1: thinking, colour, plans. No action. So say so and ask what they do. | But the guide: "When a message holds nothing but this, they have done nothing yet: say so in a line and ask what they do." No tool call needed. Should I call pass? Better: no tool call, just answer. | Hmm, but per instructions, after calls there's nothing more to say. Here no calls, so I write back.

No calls.

Text: You're only sitting and turning it over in your mind — nothing has been done yet. What would you like to do?

Feedback: About what you said: You're only sitting and turning it over in your mind — nothing has been done yet. What would you like to do?

Checks: ok no-call

Cost $0.0003

### pass colour-mood #2 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: The message is all colour/thinking — no action. Say so in a line and ask.

No calls.

Text: Only thinking, as you wrote it — nothing done yet. What will you do about Pugh and the footings?

Feedback: About what you said: Only thinking, as you wrote it — nothing done yet. What will you do about Pugh and the footings?

Checks: ok no-call

Cost $0.0002

### pass say-order #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says to Fenwick. This is speech aloud to someone present — kind 2, a remark/order needing no reply. Use `say`. | "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep." — exact words. | This is just an order said aloud; no need to act. Use `say`.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass say-order #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says something to Fenwick. That's speech, kind 2, a remark/order needing no reply — use `say`? Or whisper? Fenwick is the only person here, so say is fine. It's an order needing no reply → say. | But wait — "Take your coat off first and put your cuffs to rights" — is that an instruction for Fenwick to do something? It's speech addressed to him, no answer needed. So say. | Text exactly as written inside quotes: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0003

### pass say-greeting #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: A greeting, needs no reply — say aloud. Actually "Good morning, Mr Fenwick" is a greeting; kind 2 speech, said aloud.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0013

### pass say-greeting #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: Just a greeting. Say it.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-report #1 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character says aloud to Lady Claudeworth present. Speech needing no reply? It's a report — say. Use say tool with exact words. | Could it need an answer? It's a report, no question. Use `say`. | But wait—does the character actually know this? Doesn't matter; I just translate. But the guide says never say something not true? No, that's not our job—we just translate words. Though the tool's content is just words. | Use say.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass say-report #2 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character wants to say something to Lady Claudeworth, who is here. No reply needed — but it's a report. It's a remark; say is fine. Does it need an answer? It's a report to his mistress; no reply needed. Use say. | Actually the guide: a question, request for agreement — conversation. This is a statement of fact. Say aloud. | But note it's addressed to Lady Claudeworth specifically, privately? No, just say.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass call-shout #1 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: Lord Claudeworth wants to call out to Pugh, who is out of earshot, in the front yard. Use `call` with to pugh. | Is there a person id for Pugh? The view shows no people here. The recent events mention "Pugh (architect) joins." I don't have his id. Maybe "pugh" works. Let's try call with to: "pugh". Hmm, guessing ids... The rule says match likely ids. The pattern of ids is lowercase-hyphenated names: "lord-claudeworth", "father-anselm", "mrs-garland". So "pugh" is plausible. | Text: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Calls:
- `call {:text "Pugh! Round the back — past the gable, mind the kitchen garden door!", :to "pugh"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"text": "Pugh! Round the back — past the gable, mind the kitchen garden door!", "to": "pugh"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass call-shout #2 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: Lord Claudeworth wants to call out to Pugh, who is presumably not here in the garden. Pugh the architect is elsewhere (front yard?). Shouting across the house — use `call` with `to` pugh. | But wait — is this proper? He's a baron calling his architect. "call only for someone out of earshot whom you need". Pugh isn't in the garden. Use call with to: pugh. | Need Pugh's id: "pugh" presumably. Let me use call with to "pugh". | Text: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Calls:
- `call {:to "pugh", :text "Pugh! Round the back — past the gable, mind the kitchen garden door!"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"to": "pugh", "text": "Pugh! Round the back — past the gable, mind the kitchen garden door!"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass answer-him #1 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character answers Fenwick's question. This is speech to someone present, a remark/order needing no reply. Use say. | Actually "Answer him" — speech aloud. Use say.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass answer-him #2 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character says to answer Fenwick: "Yes, do, Fenwick, and then bring in the coal." | This is speech to someone present. Does it need an answer now? "Yes, do, Fenwick, and then bring in the coal." It's an answer/order — doesn't need a reply. So `say`. | But there is also "then bring in the coal" — a further thing? The instruction: only what they say they do now. They're telling Fenwick to bring in coal, not doing it themselves. So just say. | Actually the message is a reply to a question asked in the previous event — "shall I light the parlour fire?" But that's a question that needs answering; Fenwick asked on his turn, and answer comes on theirs. The answer itself needs no reply. So `say`. | Just `say` with exactly the words.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass question-unquoted #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: A message with speech: two parts. "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on." — that's instructions to Fenwick (speech). "And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" — a question needing an answer → converse. | The first is an order needing no reply? "I shall want the range drawing and the kettle on" — it's an instruction. The question needs an answer now. Use converse with the question as opening line. Hmm, but the ordering statement also is speech. Rule: one thing per message. Speech items... Both are speech to Mr Fenwick. The question needs an answer now → converse. But the other instruction — does it need to be included? The whole message is said to him; the words go in exactly as written. Converse text at most 400 chars; the whole line is fine. But the instruction "I shall want the range drawing and the kettle on" — if I put it in converse as well, Fenwick acts on his own turn. Actually converse is the tool to draw him into conversation; the opening line is what I say. Should I include both sentences? The instruction doesn't need an answer, but it's part of the same speech to him. Since it's…

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0007

### pass question-unquoted #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: Lady Claudeworth is speaking to Mr Fenwick. She asks a question needing an answer — "tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" — that's a request for an answer now, so converse. But also "I shall want the range drawing and the kettle on" — that's an instruction to Fenwick, part of the same speech. She's asking Fenwick to do things and asking a question. The whole thing is spoken aloud to him and requires an answer. | Hmm. The rules: speech goes in exactly as written. Is it one action? She is speaking to Fenwick — a question that needs an answer now → converse, with the whole text as written. | Actually the message is a single speech with two parts, both addressed at Fenwick. The question needs an answer now. So use converse with text as written. | "converse requires — put the question in its opening line rather than saying it first." The text as written includes the greeting and instruction, then the question. That's fine. | Alternatively, should I split: the instruction to draw the range and put the kettle on is Fenwick's work, not hers. She's not doing it herself. So it's all speech. Converse is right. | I'll use converse with mr…

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0004

### pass question-as-say #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: The character asks Pugh a question requiring an answer — converse with Pugh. No tool for "what would you build first" — just conversation. Could I make a plan-work? No. Just converse.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0003

### pass question-as-say #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: Lord Claudeworth is asking Pugh a question needing an answer — converse.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0003

### pass question-cook #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: We need to have Fenwick recommend a cook. The character is Lady Claudeworth. She says to Fenwick a question needing an answer → converse. But who recommends? The character wants Fenwick to recommend. We can't call recommend as ourselves... Actually the tool `recommend` is for the recommending person. Lady Claudeworth is asking Fenwick to recommend; Fenwick is another agent who will act on his turn. So we just converse with Fenwick, asking the question. | So converse with mr-fenwick, text exactly as given. | But wait — should we also recommend? No, she asks Fenwick. So just converse. | Hmm, but does she need someone to recommend to her? She asks Fenwick. Fenwick in his own turn may call recommend. Our job: speak the question via converse. | Text: 'Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?'

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0003

### pass question-cook #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: The character asks Fenwick a question needing an answer now — use converse. Fenwick is here. But wait — she's asking Fenwick to recommend. That's a question to Mr Fenwick. Converse with him. | The words go in as written.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass question-greeting-pugh #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: The character says a greeting aloud to Pugh. That's speech, kind 2, no answer needed? "I want to talk about the house" — it's a remark/opening. It's arguably needing a reply. But the guide: a greeting/parting needs no reply → say. "I want to talk about the house" — could be a conversation opener, but no question. Hmm. He says it as an announcement. I'd use `say` since it's a greeting and statement. But he wants to talk about the house — that will follow later. The action now is speech. Use `say`. | Actually could be `converse`? "I want to talk about the house" — no question posed. Safer: `say`. | I'll just make the say call.

Calls:
- `say {:text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass question-greeting-pugh #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: Lord Claudeworth wants to speak to Pugh—a greeting and remark, no reply needed? Actually he wants to talk about the house. That's a conversation opener. Use converse with Pugh, text as written. | Actually "I want to talk about the house" — he's raising a topic but gave no actual words for the discussion beyond that. It's an opening line to converse; asking to talk about the house needs an answer/agreement. converse with text as written. | But wait — should I say the line as `say`? The message includes a greeting and a statement of wanting to talk. The rule: converse's opening line is the question. Here the whole message is what he says aloud. It's a conversation starter that requires Pugh's response. Use converse with text verbatim.

Calls:
- `converse {:with ["pugh"], :text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass topic-larder #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: The character wants to ask Fenwick about the larder, but gave a topic and no words. Per rules, ask what they say.

No calls.

Text: You've told me to ask Mr Fenwick about the larder, but not what you want to say to him. What words shall I put to him?

Feedback: About what you said: You've told me to ask Mr Fenwick about the larder, but not what you want to say to him. What words shall I put to him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-larder #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: The character wants to ask Fenwick about the larder. They gave a topic and no words. Per rules, I have nothing to put in converse — ask what they say. | But at least I should ask them what they say. Write back asking. | Could use find-person? No, he's here. Just ask.

No calls.

Text: Fenwick is here in the kitchen with you, but you've given me only the topic and not the words — what would you like to say to him about the larder?

Feedback: About what you said: Fenwick is here in the kitchen with you, but you've given me only the topic and not the words — what would you like to say to him about the larder?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: Lady Claudeworth wants to have a word with Mr Fenwick about how the morning is to go. She gave a topic and no words. So I must ask what she says. | But first, she's in the kitchen with Mr Fenwick. It's a conversation topic without words — per rules, ask what she says. Should I use converse? No — I can't compose the line. So write back asking what she says.

No calls.

Text: You've given me the subject but not the words themselves. What would you like to say to Mr Fenwick about how the morning is to go?

Feedback: About what you said: You've given me the subject but not the words themselves. What would you like to say to Mr Fenwick about how the morning is to go?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: The character says: "I'll have a word with Fenwick about how the morning is to go." This gives a topic and no words — ask what she says. Per rules: "If they gave a topic and no words ("ask Fenwick about the larder", "have a word with Pugh"), you have nothing to put in: don't compose the line for them, ask what they say." | So no tool call; ask what she says.

No calls.

Text: You've told me you want a word with Mr Fenwick about how the morning is to go, but not what you mean to say to him. What will you say?

Feedback: About what you said: You've told me you want a word with Mr Fenwick about how the morning is to go, but not what you mean to say to him. What will you say?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-draw-in #1 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: Lord Claudeworth wants to converse with Carter about hinges and roof straps. No specific words given — he gives a topic. The rule: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | So I should ask what he says to Carter.

No calls.

Text: You've given me the topic for the conversation but not the words you'd say to Carter. What do you actually say to him about the hinges and the roof straps?

Feedback: About what you said: You've given me the topic for the conversation but not the words you'd say to Carter. What do you actually say to him about the hinges and the roof straps?

Checks: ok no-call; ok never

Cost $0.0003

### pass topic-draw-in #2 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The character wants to converse with Carter about the hinges and the roof straps. But no words given — they gave a topic. Per rules, if they gave a topic and no words, ask what they say. So reply asking. | Actually "draw Carter into conversation about the hinges and the roof straps" — a topic with no words. So I should write back asking what he says. | But wait — converse requires text to open with. They haven't given words. So ask. | Hmm, but also hinges: is that a thing here? Doesn't matter. Ask what he says.

No calls.

Text: I have Carter here with you, but you've given me only the subject and not the words: what do you actually say to him about the hinges and the roof straps?

Feedback: About what you said: I have Carter here with you, but you've given me only the subject and not the words: what do you actually say to him about the hinges and the roof straps?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-ask-and-tell #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: The message has two things: ask Mr Fenwick about the larder (a question needing an answer → converse), and tell him to send for a man with hammer and chisel. The first thing is the question; but is there a separate action? "Ask Mr Fenwick for his plain account of the larder" — converse with question. "Tell him I want a man with a hammer and chisel sent up" — that's also speech, which can be part of the same conversation. Actually within a single converse, the opening line can hold the question; both are speech to the same person. The guide: one thing per message; the first thing and later things marked with `{}`. But both are speech to Fenwick — combine into converse? The rule "One call holds one thing" — a conversation's opening line can hold a question. Telling him about wanting a man might be part of the same exchange. | Hmm. "Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates." Both are addressed to Fenwick. The natural reading: converse with Fenwick asking about the larder, then also mention the man. I think it's fine to put both in the converse opening text? But "put the question in its ope…

No calls.

Text: I have the words for the second part — that you want a man with a hammer and chisel sent up to open the packing crates — but not for the first. What is it you want to ask Mr Fenwick about the larder? Give me the words and I'll put both to him.

Feedback: About what you said: I have the words for the second part — that you want a man with a hammer and chisel sent up to open the packing crates — but not for the first. What is it you want to ask Mr Fenwick about the larder? Give me the words and I'll put both to him.

Checks: 

Cost $0.0006

### pass topic-ask-and-tell #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: Lady Claudeworth wants to converse with Mr Fenwick: ask him about the larder and tell him to send a man with hammer and chisel to open packing crates. She wants an answer, so converse. | The message has two things: asking for his account of the larder and telling him to send a man. Both in one conversation line. Actually "When a message holds more than one thing" — but converse can hold both: ask and tell. She needs an answer about the larder; the telling is speech too. Converse is the right tool — both are speech in a conversation. | Hmm, but "only one thing is done per message" applies to actions. Both here are speech, one converse. But is "send a man with a hammer and chisel" a request that needs an answer? Yes — asking him to send someone. That's a request for agreement, which needs converse. | So one converse with text containing both, in her words. Words go in exactly as written — but she gave no words, only a topic ("Ask Mr Fenwick for his plain account of the larder"). Per the rules: "If they gave a topic and no words... don't compose the line for them, ask what they say." | Hmm. She gave a topic for both: ask for his account of the larder, and tell him she wants a man with…

No calls.

Text: You've given me the gist of both, but not the words for the first: you want Mr Fenwick's plain account of the larder, but not what you actually say to ask for it. Tell me the words you speak to him and I'll put them to him.

Feedback: About what you said: You've given me the gist of both, but not the words for the first: you want Mr Fenwick's plain account of the larder, but not what you actually say to ask for it. Tell me the words you speak to him and I'll put them to him.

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

Thoughts: Mr Fenwick wants to walk to the larder. That's a walk. Then what? "I want to see what the shelves say before I plan a single dish" — that's a plan/colour. So just walk to the larder. The walk doesn't end turn; the reply shows what's there. Only one action — walk. | There's nothing else to do now — "before I plan a single dish" is a plan. So just walk.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass walk-into-pantry #2 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: The character goes to the larder. Walk. | Nothing else. "before I plan a single dish" is a plan/colour. So just walk to larder. | Wait — kind 5 "see what the shelves say" — is that spending time looking? "I want to see what the shelves say" — that's inspecting. But walk first; looking is free (`look`), not an activity. However the instruction: only one thing per message. Going somewhere comes first. Does "see what the shelves say" count as a thing to do now requiring a call? It's examining, which is `look` — free, not turn-ending. But the rule says don't add anything: no extra calls. Hmm, but "see what the shelves say" is an action they said they do now. Looking at the larder's contents... `look` is free and doesn't need to be in the plan-ordered calls. But the rule about marking remaining things: after the walk, they'd look. However, looking closely is free and not turn-ending; and I can't look at the larder before arriving. | Actually I could just walk to the larder; arriving shows what's there. The `walk` reply shows the place, who is there and what is there. That serves their aim. So just walk.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass journey-walk-village #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: Lord Claudeworth wants to walk to the village (travel). The architect's office — travel to village. Journey to village takes 30 minutes, arrive 08:30. Then plan to be there when it opens at nine is a plan, kind 1. | So call travel to village (village-green). Also mark remaining? The plan (being there when Pugh unlocks) is a plan, no call. So just travel.

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass journey-walk-village #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: The character wants to walk to the village, specifically the architect's office. Travel to village takes 30 minutes. But architect's office opens at nine; it's 08:00 now. The action: travel to village. That's the first thing. Nothing else? "if I'm there when Pugh unlocks the door" — a plan. So just travel. | Actually the architect's office is a place in the village area. `travel` to "village" goes to village-green. Hmm, maybe travel to a place id. Places shown under journeys: "village" → village-green. The architect's office isn't listed. I'll travel to village. | Wait—his view's walkable list doesn't include the architect's office. Travel to "village" area. That ends turn. He arrives at village-green at 08:30. Then he'd need to walk to architect's office and wait. But only one thing per message—the travel. Should I add a follow-up marker call `{}` for the rest? "if I'm there when Pugh unlocks the door" is a plan/waiting, not a stated do-now. So nothing left. Just travel.

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass journey-plans #1 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: Lady Claudeworth wants to walk to the village green. The village is a journey, 30 minutes. "walk to the village green" — the view shows journeys to village green 30 minutes. So travel. She's at the kitchen; she could walk to village-green? village-green is a place id in journeys, not walkable. So `travel` to village-green. | The plans ("meaning to catch Briggs...") are kind 1 — no calls. | But "be at Pugh's office the moment it opens" is a plan too. So the only action is travel to village. That ends turn. | Actually should I use travel with "village-green"? Yes.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass journey-plans #2 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The message: walk to the village green — going somewhere. Then plans: catch Briggs about a cook, be at Pugh's office when it opens — plans (kind 1). So first call: travel to village (village-green) — journeys says 30 minutes. That's walking distance? It's under journeys, so travel. | Wait, "Walk to the village green" — it's in journeys list, so travel is correct. Then after that, mark remaining things: they said they mean to catch Briggs (a plan, kind 1), no call. "to be at Pugh's office the moment it opens" — also a plan. So no further calls? The guide says only what they say they do now counts. Both are plans. So just the travel call. | Hmm, but is there anything to do now? They do walk. Then travel ends turn. | Just travel to village.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass journey-find-office #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The character wants to travel to the village. "walk to the village green" — journeys list says village → village-green, 30 minutes: that's a travel. Then he wants to find Pugh's office and have plans drawn. First thing: travel to village. | So call travel to village-green, then a marker call {} for the rest (find Pugh's office and plans drawn). Actually travel ends the turn. But rules say add one call per further thing with no arguments. | The architect plan tools require being at the office; we don't know where. So first travel, then marker calls: maybe plan-work? No — drawing plans is draw-plans via architect. There's no draw-plans tool listed to me... Actually tools include consult-references, price-list, show-plans, commission, plan-work. Drawing plans is by the architect (Pugh). So the character can't draw plans himself; he asks Pugh. Marker call could be converse? But he didn't give words. Hmm. The marker calls are never carried out; just mark that the rest wasn't done. I'll use a plausible call. Maybe converse with Pugh {} — but naming Pugh requires id; we don't have it. Use plan-work {}? That's odd. Marker calls should choose tool as if it came first. "find Pugh's office" -…

Calls:
- `travel {:to "village-green"}`
  - reply: done
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first

Cost $0.0005

### pass journey-find-office #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The user wants to walk to the village green (walkable? no — it's a journey to "village" — 30 minutes). Their view shows journeys to village-green as 30 minutes. So they travel. Then find Pugh's office. But travel ends the turn. They said walk to village green and find Pugh's office — a journey. The first thing: travel to village green. Then mark remaining: find office as a second call {}. | Actually the mention "I want plans drawn" is a plan/colour. The remaining thing is finding Pugh's office. Use a second call marking it — find-person? Pugh's office — it's a place, so probably walk. Use `walk` with {} as marker? The rule: add one call for each further thing with no arguments. Choose tool as if it came first: walk (to Pugh's office). So `walk` with {} isn't valid since `to` is required... but "with no arguments (`{}`)" — presumably tool calls with empty arguments are markers. I'll do travel then a marker call walk {}. | Hmm, but that may error. The instructions say later calls are never carried out and nobody reads them. I'll include them anyway. Risk: validation error. Let's just do travel plus walk {}. | Actually maybe safer: only the first call. But the rule says make at least …

Calls:
- `travel {:to "village-green"}`
  - reply: done
- `walk {:to "village-green"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first

Cost $0.0004

### pass go-then-report #1 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: The first thing: walk to kitchen, then say. Two calls: walk, then say {} — wait, the second call should be with no arguments {}. The rule: first call is walk (to kitchen), then a further call marking the remaining thing with {}. So walk {to: kitchen}, then say {} empty. | Actually the say needs arguments to be carried out, but it's marked as not done. The instruction says later calls carry no arguments. So say {} with empty args — but the schema requires text. Hmm, "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So provide empty object. | I'll do walk, then say with {} — the schema requires text; but the rule says no arguments. I'll pass empty object.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "Placeholder"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0014

### pass go-then-report #2 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: The kitchen is walkable; go there then say. Two things: walk first then say. So first call walk, then a {} call for the speech. But the say call needs arguments... rule says later calls add `{}` only. So walk to kitchen, then say {} as marker. | Wait — "Then mark what is left: after that call, add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)." So say with {} — but schema requires text. Hmm, presumably the marker call can be the tool with empty params. Let's do walk then say {}.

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

Thoughts: The action: walk to kitchen first, then converse/ask. She asks a question needing an answer → converse. But first thing in the world: walk to kitchen. Then mark the rest with a call {} — a converse call with no arguments. | So: walk to kitchen, then converse with {}. Wait, converse with no arguments—converse requires `text` minimum 1 char. Hmm. The instruction says add one call for each further thing with no arguments (`{}`). Tool schema requires text, but the rule says put nothing in it. I'll do walk then converse with {} — but schema validation may fail. Still per rules, empty. I'll use {} for the second call. | Actually let me just do walk first and a second call marking the conversation. I'll call converse with {} despite schema. | Hmm, risky. But rules are explicit: "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". I'll comply.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:text ""}` (own mistake)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass go-then-ask #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go to the kitchen and ask Mr Fenwick: "Is there anyone in the village who could come in to cook for us by the day?"

Thoughts: The message: go to kitchen (walk), then ask Mr Fenwick a question requiring an answer — converse. First call walk, then mark remaining with {} call — converse with empty args. | Rules: first thing that must happen first: the walk. Then a call for what's left with no arguments. So walk to kitchen, then converse {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:text "Is there anyone in the village who could come in to cook for us by the day?"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass go-then-topic #1 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: Lord Claudeworth wants to walk to the stable and speak with his husband and Mr Carter. Walking to the stable: use walk to "stable". Then speech — but he gave no words, only a topic ("speak with my husband and Mr Carter"). Per rules, if they give a topic and no words, ask what they say. But first thing in the world: the walk comes first. So call walk with {}, then... Hmm, rule: first call is carried out, later calls mark what's left. So first call: walk to stable. Then a second call {} marking the speech not done — but I should also tell them I need the words. The instruction: "if it can't be done without guessing or composing, make no call at all and ask". But the walk can be done. Actually the walk is free and doesn't end turn, so after arriving I could converse — but no words given. Hmm. | Actually maybe I should just walk and then ask what he says. But "After your calls there is nothing more to do or say: the outcome goes back to them". Still, the guide says make no call at all and ask when unsure. Here I can make the walk call, then add a marking call for the speech, and the reply will tell them the rest wasn't done. Hmm, but the better approach: the walk happens, then I need t…

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Checks: ok some-call; ok first; ok max-calls

Cost $0.0007

### pass go-then-topic #2 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The action: walk to stable-yard (where presumably husband and Mr Carter are). "stable" is walkable; "stable-yard" too. They say "walk back to the stable". Let's find-person? The stable is walkable. Let's check where husband and Mr Carter are — could use find-person, but walking to stable is the act. Hmm, the message: walk to stable and speak with husband and Mr Carter. First thing: the walk. But which place—stable or stable-yard? "the stable" → id "stable". Let's walk there. | Then mark the speech as a later call with {} — but speech needs words; they gave topic only, so no call... Actually rule: if they give a topic and no words, ask. But the first call is the walk; the later thing left over — we add one call with no arguments for each further thing. Since it can't be done without composing, make no call at all and ask? Rule says: "Make the call for it by everything above; if it can't be done without guessing or composing, make no call at all and ask". That applies to first thing. For later calls, rule 2 says add one call for each further thing with no arguments. Hmm — the later calls are placeholders, never carried out. So for the speech we could add a placeholder `say {}`. But t…

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}
- `say {:text "[placeholder]"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass go-first-said-last #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll tell Mr Fenwick "Light the range, if you please" — but first down to the kitchen.

Thoughts: The first thing in the world: walk to kitchen. Then say. So call walk to kitchen, then a second call {} for the remaining — which is speaking to Mr Fenwick. But speaking isn't a tool... we need a marking call. The remaining is `say` with no arguments? We should make one call for each further thing with no arguments `{}`. Since say requires text, but marking calls have no arguments. So use say with {}. Hmm, "Choose its tool as you would if it came first, and put nothing in it." So say {} — can't due to required text. But presumably allowed as marking call with empty args. I'll just call walk then say {}.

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

Thoughts: The first thing in the world: walk to kitchen. Then say "Light the range, if you please" — that's speech to Fenwick. So first call: walk to kitchen. Second call marks the rest: say {} — but say requires text. Rules say add one call for each further thing with no arguments {}. The tool schema requires text. Hmm. But instruction says put nothing in it `{}`. I'll call say with {} — it'll fail validation maybe. Just do walk first, then a marking call. Use converse? No—it's an order, needs no reply: say. I'll add say {} as marker. | Actually validate: say requires text minLength 1. Passing {} would error. But rule says put nothing in it. I'll do it anyway as marker — commonly acceptable. Let me call walk first.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text ""}` (own mistake)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-look-larder #1 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: She wants to walk to the larder and look. First thing: walk to larder, then look. Two things: walk first, then a leftover call {}. Actually look is free and doesn't end turn... but rules say make call for first thing, then one {} per further thing. Walk then look. But look is a tool here. Hmm, "Only your first call is carried out." So walk first, then {} marking the look. But I should choose the tool as if it came first — look {}. Yes. | Actually, can I do both? The rule says only first call carried out. But walk is free and doesn't end turn — the reply shows the place. Still, per rules, add {} for further things. | I'll call walk to larder, then look {}.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-look-larder #2 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: The larder is a walkable place. She wants to go look into the larder. Walk to larder. | She wants to see exactly what provisions are left. Walking there shows the place. Let's walk to larder. Maybe then look. Walk is free and shows contents. | But wait—should I also `look`? The instruction says walk's reply shows the place, who is there and what is there. Examining provisions in detail may require look. But only one thing done per message; the action is going to the larder to look. I'll walk, then look at the larder. | Hmm, walk doesn't end turn. After walking I can look (free). Let's do walk first, then decide. Since I can't see the result before answering... Actually I make calls and get results in the same turn? "You answer each message once, and you see no result before you answer" — meaning within one answer I can make sequential calls? For the same message, I do a call and get result then next? Actually with multi-turn tool calling I can call walk, see result, then look. Let me do walk first.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-search-lumber #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: The character wants to go to the lumber room and search it. First walk to lumber-room, then spend-time searching, then mark the rest? Actually walking doesn't end turn, so we can walk then spend-time in the same turn. Walk is free and doesn't end turn. So: call walk to lumber-room, then spend-time searching. | But the walk reply shows the place. We should call walk first, then... dependencies: we need to know it exists — it's in walkable. We can call walk and then spend-time? The rule says one call per thing but walk + act is allowed. However, spend-time's description depends on what's there. We can just call walk and spend-time in same block? The rules say if there are dependencies, wait. Here walk then spend-time — spend-time doesn't need arguments from walk result. I'll do both in one block. | Actually careful: "Only one thing is done per message" applies; walking there comes before the search. Both are their words. Walk then spend-time is fine since walk is free. | Let me write spend-time: doing "searching the lumber room to see what is stored there and whether any of our own crates are among it", hours 0.5.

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

Thoughts: The action: go to lumber-room, then search. First walk to lumber-room, then spend-time. But only first call carried out; later marked with {}. The activity depends on arriving. So walk first, then spend-time {} marking. | Actually the first thing in the world is the walk. Then the search. So call walk (lumber-room), then spend-time with {} empty args.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `spend-time {:doing "searching the lumber room to see what is stored there, and whether any of our own crates are among it"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-and-wait #1 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: The message: go to kitchen (walk), then wait there for Mr Rudge. Waiting while doing nothing else — wait out the turn. First call: walk to kitchen. Then mark remaining with a second call {} — pass? The second call for waiting: `pass`? Rules say add one call for each further thing they said they do now, with no arguments. Waiting is a thing; choose its tool as if it came first — pass. So walk (kitchen) and pass {}. | Note: also they want to be ready to show him. That's fine. | Also note Mr Rudge is not in view/people. Fine.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-and-wait #2 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: The character wants to go to the kitchen and wait there for Mr Rudge. The first thing: walk to the kitchen. Then wait — waiting for someone, doing nothing else, is pass. So walk, then a call {} for the waiting. Which tool would it be if first? pass. So second call pass with {}. | Actually rule: mark what's left with one call per further thing with no arguments. Waiting is a thing; pass. So walk(kitchen), pass({}). | But is Mr Rudge here? Not in people-here. Fine. | Let me make the calls.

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

Thoughts: The character wants to walk down to the front yard and wait there to receive Mrs Thorne. Walking is free; waiting is a wait (pass). First thing: walk to front-yard. Then mark the wait with pass? The rules: after first call, add one call for each further thing with `{}`. Waiting — kind 6 — waiting while doing nothing: pass. So walk then pass {}. | Actually is waiting an action? "When they wait for someone or something and do nothing else, they wait out the turn." So yes, pass as a marked call. | Walk first (free, doesn't end turn), so I can walk then... but only my first call is carried out. Hmm, "Only your first call is carried out." Walk is free but it says only the first call is carried out. So walk to front-yard, then pass {} marks the waiting. | Should I instead walk and then pass as first? No—walk is first in world, then wait. So: walk, pass {}.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-yard-wait #2 (free-then-final)

Situation `:start`, lady-claudeworth. Says:

> It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne.

Thoughts: The character wants to go down to the front yard and wait for Mrs Thorne. Going to front yard first (walk), then waiting. Two things: walk then wait. The wait: "wait in the front yard to receive Mrs Thorne" — waiting for someone, doing nothing else, waits out the turn. So first call walk to front-yard; second call pass as marker. | Wait — "It wants but a little time before ten" — hmm, "It wants but a little time before ten" means it's a little before ten. Anyway. | First call: walk to front-yard. Then marker call for waiting: pass {}. | Actually the guide says add one call for each further thing they said they do now, with no arguments. So walk (with args), then pass (no args). | But careful: waiting is "left after the first thing" — yes, add pass with {}. | Is Mrs Thorne a known person? Just waiting. Fine.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass take-give #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: The character wants: go to kitchen, take the kettle, give it to Mr Fenwick. | First thing in the world: walk to kitchen. Then take kettle and give it to Fenwick — those are later calls marked {}. | Note kettle isn't listed in parlour view; presumably in kitchen. Walk first. | So: walk to kitchen (first call), then take {} and give {} as markers. Wait — the markers: "add one call for each further thing they said they do now, in the order they would happen, with no arguments". So walk to kitchen, then take (kettle) {} — but take requires item argument; with no arguments invalid. The rule says put nothing in it — the tool would error but it's never carried out. Hmm, but schema requires item. The rule says make the call with no arguments `{}`. I'll follow the rule.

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

Thoughts: She wants to go to the kitchen, then take the kettle and give it to Mr Fenwick. But wait — the kettle: is it in the kitchen? Her view doesn't list a kettle anywhere. Kitchen items unseen. So first call: walk to kitchen. Then a hollow call for the rest. | Actually careful: the kettle may be in the kitchen — we can't see it. The first thing is walking. Then later calls hollow. | Wait, but "give it to Mr Fenwick" — Mr Fenwick is in the kitchen per last-seen. Fine. | So call walk to kitchen, then hollow calls: take kettle, give. | But hold on — is the "first thing that must happen first" the walk? Yes. | So answer: walk {to: "kitchen"}, then {} calls. | I can make walk plus followed by hollow calls. Which tools? take {item:"kettle"} — but hollow calls have no arguments. So `{}` for take and give, using respective tools but no arguments. | I'll do walk, then take {}, then give {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `take {:item "kettle"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass take-walk-give #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take the household ledger through to the kitchen and give it to Mr Fenwick.

Thoughts: The ledger is in the parlour (here). Take it, walk to kitchen, give to Mr Fenwick. First call: take (free, doesn't end turn). Order: the thing must change hands with someone in another room — take comes first, then walk, then give. But only first call is carried out; later ones marked with {}. | Actually the first thing that must happen in the world: take the ledger, then walk to kitchen, then give. First call = take. Then add {} calls for walk and give. | Hmm, but should first call be take? Yes.

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:item "ledger", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass take-walk-give #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take the household ledger through to the kitchen and give it to Mr Fenwick.

Thoughts: The ledger is on the parlour table, not carried. First take it, then walk to kitchen, then give. Wait—one thing per message: first thing that must happen first is taking the ledger? Order: take ledger (it's here in the parlour), then walk to kitchen, then give. The first call: take the ledger. Then mark remaining: walk ({}), give ({}). | Actually "take" is free and doesn't end turn; but rule: only first call carried out, later ones are markers with {}. So first call take ledger, then two marker calls walk and give with {}. | Hmm, but take is free and doesn't end turn — yet the rule says only your first call is carried out. So call take first. | Can I combine multiple free calls? The rules say one thing per message, only first call carried out. So yes: take, then {} markers. | Actually could I do take and walk and give all in one turn? walk is free, give is free — technically they don't end turn. But the instruction is explicit: make the call for the first thing, then add one call per further thing with no arguments. Follow that. | Wait — but the marker calls with {} would fail schema validation (item required). The instruction says put nothing in it. Odd but follow. | Hmm, but perh…

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:item "ledger", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0005

### pass bring-ledger #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Bring the household ledger to Mr Fenwick in the kitchen.

Thoughts: The ledger is here in the parlour. First take it (free), then walk to kitchen, then give it. Wait — order: taking it up is a step on the way. The message: bring the ledger to Mr Fenwick in the kitchen. The first thing that must happen first in the world: take the ledger, then walk to kitchen, then give. | Actually "walk" comes before giving. Taking the ledger is needed to carry it. Rules: take only when it must leave the room with them — yes it does. | So calls: take(ledger), then walk(kitchen), then give(ledger, mr-fenwick) with no arguments. | Only the first call is carried out. Hmm, but take is free and doesn't end turn — but per the rules, only the first call is carried out and the rest are markers. Hmm, that's awkward: taking would be the first call and then the walk not done. But the rule says so: "Then mark what is left: after that call, add one call for each further thing they said they do now". Take is a call. So first call = take; then walk {} and give {}. But then they'd take and not walk. That seems odd but the rules say only the first call is carried out. | Hmm, but is taking the ledger "something they said they do now"? Bringing the ledger requires taking it. The rule…

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:item "ledger", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0006

### pass bring-ledger #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Bring the household ledger to Mr Fenwick in the kitchen.

Thoughts: The ledger is here in the parlour. Take it, then... the first thing: taking the ledger, then walking to kitchen, then giving. Actually first thing that must happen first: take the ledger (it's here), then walk, then give. Take is free, walk is free. So call take, then walk, then give? But rules: multiple things — first call is carried out; later calls only mark. Hmm, but take and walk are free and don't end the turn. The rule says only first call carried out, later calls with {} arguments mark remaining. That's odd but follow: first call take with item id, then walk {} and give {}. Wait later calls with no arguments ({}). | Let me do take first, then walk with {}, then give with {}. | Actually argument-free calls: `walk` requires `to`, so empty call would fail but it's never carried out anyway. Fine.

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:item "ledger", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass carry-ledger-down #1 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: The message has three things: carry ledger back to kitchen (walk with it), lay it open on the table (put down), then wipe the table down (spend time). First call: walk to kitchen. But the ledger — she carries it, so walking carries it. Walk to kitchen first. | Then mark remaining calls with {}. So walk to kitchen, then put-down {} ... wait, "later ones are never carried out" — add one call for each further thing with no arguments. put-down requires item though. The rule says "add one call for each further thing they said they do now... with no arguments (`{}`)". So use the tool with empty arguments? Hmm, put-down requires item. But rule says put nothing in it. That seems to conflict with schema validation. Perhaps better to use `pass` for markers? No — "Choose its tool as you would if it came first, and put nothing in it." | So call put-down with {} — but schema requires item. Risky. Alternatively, an empty-argument call may be accepted since it's never executed. I'll try put-down with {} and spend-time with {}. | Actually the guidance is that they are never carried out, so arguments don't matter. But schema validation may reject. I'll just do it. | Hmm, maybe safer: since these ar…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass carry-ledger-down #2 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: The message: carry ledger to kitchen, lay it open on table (that's placing it there — but ledger is carried; laying it open is put-down in kitchen), then wipe the greasy table down (spend-time). | First thing: walk to kitchen (free), then put-down ledger... Actually walk and put-down are both non-turn-ending. But "one thing per message": the first thing that must happen first is going to the kitchen. Then the rest marked with {} calls. | So call walk to kitchen, then add {} calls for subsequent things: put-down ledger and spend-time wiping table. | Hmm, but should put-down be a real call? The rule: first thing first in the world, then one call per further thing with no arguments. So walk kitchen first; then put-down {} and spend-time {}. Actually two further things: laying ledger open and wiping table. Mark with two empty calls. | But wait — after walk to kitchen, could I do put-down this turn? The rules say only the first call is carried out; later ones are never carried out. So walk is first, rest marked empty. | Yes.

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

### pass bed #1 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: He's in the parlour. Bedroom is best-bedroom, walkable. He wants to sleep until 07:00 tomorrow. First thing: go up to bed — that's walking to best-bedroom, then sleep. So call walk then sleep with empty? No — sleep takes arguments. Rule: first call by everything above (walk), then one call per further thing with no arguments {}. So walk to best-bedroom, then sleep {}. | Actually walk is free and doesn't end turn; sleep until 07:00. But the rules say later calls get `{}` with no arguments. So sleep {}. | Hmm, but that means the sleep won't actually happen this turn. That's the intended design: mark the rest. Yes. | Walk to best-bedroom first.

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…
- `sleep {:until "07:00"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]} | Only that first th…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass bed #2 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: Lord Claudeworth is in the parlour. His bedroom is best-bedroom, a walkable place. He says he'll go up to bed and sleep till seven tomorrow. | Sleep requires being in a bedroom. First walk to best-bedroom, then sleep. Two things: the walk comes first, then sleep. So first call walk, then a {} call marking the rest. | Wait — sleep can be done from... the sleep tool says sleep at night in a bedroom or your own assigned sleeping room. He's in the parlour. So walk first. | The rule: "Then mark what is left: after that call, add one call for each further thing they said they do now." The sleep is a further thing. So call sleep with {}? Hmm, "put nothing in it" — a call for a further thing with no arguments.

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…
- `sleep {:until "07:00"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]} | Only that first th…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass one-walk-with-plan #1 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> I'll walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself.

Thoughts: The user says: walk to kitchen. The plan to ask Fenwick is a plan (kind 1). First call: walk to kitchen. Then mark what's left: nothing done now besides the walk... The message says "I'll walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself." The asking is a plan, not now. So just walk. | Actually "once I've seen it for myself" — seeing the larder is a plan too. So only walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass one-walk-with-plan #2 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> I'll walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself.

Thoughts: The message: "walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself." First action: walk to kitchen. Then the plan to ask Fenwick is kind 1 (plan) — no call. But the "once I've seen it for myself" implies looking at the larder. Hmm, the meaning to ask is a plan. Going to kitchen is the action now. | Any further thing they do now? Not really — "meaning to ask... once I've seen it" is a plan. So just walk to kitchen. | Actually "seen it for myself" — larder is a separate place. But it's a plan too. Just walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass one-say-with-plan #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Bring in the coal and get the range going, if you please." After that I mean to go up and see to the crates myself.

Thoughts: The first thing is speech to Fenwick: "Bring in the coal and get the range going, if you please." That's an order needing no reply → say. Then mark the rest (going up to see to the crates) with a placeholder call. | Wait — but is the going up first? The speech is to Fenwick here; the going up comes after. Since she says "after that", the order is the first thing. Say is free and doesn't end turn, but the rule says make first call as the first thing in the world, then placeholder calls for the rest. | Actually careful: say doesn't end the turn, but per these rules each message yields one action; later things get empty calls. So: say, then a placeholder for going up (walk to attic/crates location?). Which tool would it be if it came first? Going up to see to the crates — there's a lumber-room, landing. Crates unknown. I'd put walk with {} — walk requires `to`. Placeholder calls must have no arguments. So call walk with {}? That's fine as a marker. | Order: say first, then walk {}. They're independent... but per rules I make all calls in one block; only the first is carried out.

Calls:
- `say {:text "Bring in the coal and get the range going, if you please."}`
  - reply: ok
- `walk {:to "landing"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `say {"text": "Bring in the coal and get the range going, if you please."}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0004

### pass one-say-with-plan #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Bring in the coal and get the range going, if you please." After that I mean to go up and see to the crates myself.

Thoughts: The speech is first: say to Fenwick. Then the plan ("After that I mean to go up and see to the crates myself") — is that a plan (kind 1) or a thing to do now? "After that I mean to go up" — it's a plan, sequential after. But it's a described doing now? "I mean to" — intention, plan. Hmm. Rules: what they mean to do once they get there is a plan. But "After that I mean to go up" — this is a next action in the message. The first thing is the speech. Anything left after the speech that they do now... "After that I mean to go up and see to the crates myself" — it's a stated intention to do next, phrased as plan. Hmm, the instruction says: only what they say they do now counts; what they mean, hope or plan to do once they get there is a plan and gets no call. | This is ambiguous. "After that I mean to go up and see to the crates myself" — "I mean to X after that" is expressing intention to do later. I'd treat it as a plan (kind 1), so no call. But it could be read as marking the remainder. The phrase "After that I mean to" strongly indicates a plan stated, not doing now. Given "I mean to" is literally listed as plan wording... Actually the guide said: "what they mean, hope or plan to do…

Calls:
- `say {:text "Bring in the coal and get the range going, if you please."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Bring in the coal and get the range going, if you please."}`: ok

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0007

### pass one-question-and-wait #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Is there a decent butcher in the village?" and wait for his answer.

Thoughts: The character asks a question needing an answer now — converse with Mr Fenwick. Then wait. The message says "and wait for his answer" — the converse handles it. One thing: the question. Also "wait" — conversing gets the answer during turn; no additional call needed. I think just converse.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there a decent butcher in the village?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there a decent butcher in the village?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-question-and-wait #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Is there a decent butcher in the village?" and wait for his answer.

Thoughts: The character asks Fenwick a question and waits for the answer. Use converse.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there a decent butcher in the village?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there a decent butcher in the village?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-wait-with-condition #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll wait here for Mr Rudge, and when he comes I'll show him the flue.

Thoughts: The character says: "I'll wait here for Mr Rudge, and when he comes I'll show him the flue." | This is waiting for someone. Waiting is kind 6: wait out the turn with `pass`. But "when he comes I'll show him the flue" is a plan (kind 1) — not done now. So just pass. | But is Mr Rudge someone not present? Nobody is here. So wait → pass. | Should I also consider find-person? No — they want to wait here. So `pass`.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass one-wait-with-condition #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll wait here for Mr Rudge, and when he comes I'll show him the flue.

Thoughts: The character wants to wait for Mr Rudge. Waiting for someone, doing nothing else → pass. But "when he comes I'll show him the flue" is a plan (kind 1), no call. | So just pass. Should I mention? The rule: waiting → wait out turn with pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass one-activity-in-parts #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil.

Thoughts: The message: fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil. This is one activity: spend-time doing "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil". Kind 5, single activity where they are. Name things: kettle, kitchen-range, kitchen-table. | Hours: not given → half an hour default. But it's a single continuous activity; use 0.5. | Should the whole thing be one spend-time? "Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil" — all within the room, part of one activity. Yes, one call. on: kettle, kitchen-range, kitchen-table.

Calls:
- `spend-time {:doing "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", :hours 0.5, :on ["kettle" "kitchen-range" "kitchen-table"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", "hours": 0.5, "on": ["kettle", "kitchen-range", "kitchen-table"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass one-activity-in-parts #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil.

Thoughts: The message: fill the kettle, set it on the range, then scour the kitchen table. The whole thing is "spending time" — filling the kettle and setting it to boil is part of an activity. The kitchen table is here (fixed, but scouring is spend-time). This is one activity: spend-time doing "filling the kettle and setting it on the range, then scouring the kitchen table". Actually the guide says activity description holds small handling within the room, e.g. "filling the kettle and setting it to boil". So one spend-time call, half hour default. | But there's "then scour the kitchen table while it comes to the boil" — that's a sequence but part of the same activity. I'd do a single spend-time including both, with on: kitchen-table, kettle. | Hmm, but is that two things done now? They're both within the room, taking time. I think one activity is fine, description covers it. Actually rules say one call holds one thing, don't fold a later thing into the first call. But here both are activities in the same room; the example of filling the kettle and setting it to boil is explicitly inside a spend-time description. The scour is also spend-time. I could do the spend-time for the kettle part, th…

Calls:
- `spend-time {:doing "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", :on ["kettle" "kitchen-table"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", "on": ["kettle", "kitchen-table"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass several-carry-lamp #1 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> Pick up the oil lamp and carry it through to the kitchen.

Thoughts: Simple: take the oil lamp, then walk to kitchen. Two things: take is first, walk second marks remainder. Actually the first thing that must happen first in the world: take the lamp, then walk. Both are calls: take, then walk {} — wait, walk takes arguments (to). But later calls use {}. Hmm, rule says add one call for each further thing with no arguments `{}`. But walk requires `to`. The later ones are never carried out; they only mark. So call walk with {}? The schema requires "to". Hmm, "with no arguments (`{}`)". So call walk with empty object? That would be an invalid argument. But the instruction says put nothing in it. I'll do that. | Actually first call take is free and doesn't end turn; walk is free and doesn't end turn either. Both could be done in the same answer? No—only the first call is carried out. So take, then walk {}.

Calls:
- `take {:item "oil-lamp"}`
  - reply: ok
- `walk {:to ""}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "oil-lamp"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass several-carry-lamp #2 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> Pick up the oil lamp and carry it through to the kitchen.

Thoughts: The oil lamp is in the parlour, here. Take it, then walk to kitchen. First call take, then mark walk with {}. | Wait — order: taking the lamp then walking. Both are steps they do now. First call take (free, doesn't end turn), then a {} walk call marking the rest. | Actually rule: first thing that must happen first. Take then walk. First call take, then {} for walk.

Calls:
- `take {:item "oil-lamp"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "oil-lamp"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass several-give-and-say #1 (one-or-several)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick and say: "Keep this safe, and enter every penny."

Thoughts: Two things: give the ledger, and say. Order: giving comes first? The speech accompanies the giving. The first thing in the world: hand over the ledger, then speak. Actually speech doesn't end turn and can be done alongside. But rules: one thing per message; first thing must happen first. Giving the ledger, then say. Give is free, say is free. Both can be in one block? "Only one thing is done per message" — but the later calls get marked with {}. Hmm, but say is free and doesn't end turn. The guidance says: after the first call, add one call for each further thing with no arguments. But giving plus saying... The speech is a remark needing no reply, said aloud. Safe approach: give ledger first, then say with text. | Actually the instruction: "Only your first call is carried out. The later ones are never carried out" — that would mean the saying isn't done. Hmm, but that contradicts being useful. Let's consider: the rule is for multiple things to do now. Giving and speaking simultaneously... I think the intended interpretation is to chain them: give tool + say tool, since the design allows free actions in one block. But the rules explicitly say only first call is carried out and later…

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok
- `say {:text "Keep this safe, and enter every penny."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0008

### pass several-give-and-say #2 (one-or-several)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick and say: "Keep this safe, and enter every penny."

Thoughts: Two things: give the ledger, and say. Give first (handing it over) then the speech. Both happen now; order given: hand then say. Actually the give is a free action, say is free too. First call give, then say... but "only one thing is done per message"? Give and speech — giving happens first, then say. The rule: after the first call, add one call per further thing they do now with `{}`. Hmm, but these are free actions that don't end the turn. Still, rule 2 says one call holds one thing, and later ones are never carried out. | That's awkward: giving a thing and saying something is a natural combination. But rules say only first call is carried out. Hmm, but the guidance also says "speak, then take your action" — free actions. The multi-thing rule is about things that must happen in the world. I think give then say with {} second would mean the speech isn't delivered, which is bad. But rules are rules... Let me reconsider: the rule says "a message may still describe several things to do now" and "add one call for each further thing they said they do now, in the order they would happen, with no arguments". So yes, the say would be marked but not carried out. That seems wrong for the ch…

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok
- `say {:text "Keep this safe, and enter every penny."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0006

### pass several-say-then-go #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "I shall be in the parlour if I'm wanted." Then go through to the parlour.

Thoughts: The first thing in the world: speech is first? Message: say to Fenwick, then go to parlour. The order given: speech first, then walk. Speech needs no reply, so `say` then walk. But rule: take things in order given, first thing that must happen first in the world. Speech doesn't need prior movement, so say first, then walk as second call with `{}`? Wait — only the first call is carried out; later ones marked with `{}`. Hmm, that means the walk wouldn't happen. But the rules say add one call for each further thing with no arguments, marking that the rest wasn't done. | So: say call first, then walk with {}? Actually the mark call should use the tool as if it came first, with nothing in it. So walk with {} — but walk requires `to`. Hmm, "put nothing in it" — so call walk with empty params? That'd be invalid. But the rule says use the tool and put nothing in it. I'll call `walk` with `{}`... schema requires `to`. I could just call walk with the argument omitted — risky. Perhaps better: since say is free and doesn't end the turn, but the rule says one thing per message and only the first call is carried out. Hmm, actually the guide: "Only your first call is carried out. The later ones a…

Calls:
- `say {:text "I shall be in the parlour if I'm wanted."}`
  - reply: ok
- `walk {:to "parlour"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `say {"text": "I shall be in the parlour if I'm wanted."}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0005

### pass several-say-then-go #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "I shall be in the parlour if I'm wanted." Then go through to the parlour.

Thoughts: The message: say to Fenwick (speech, no answer needed → say, since Fenwick is here). Then walk to parlour. First call: say. Then walk (free, doesn't end turn) — but rule: only first call is carried out? Rule says only first call is carried out, later ones are never carried out, add {} placeholders for further things. So: say(...) then walk({}) placeholder. | Order: speech first, then going. Both are "now" things. The say is first in their order and in world (they speak before leaving). So first call say, second call walk {}. | Wait, the walk call with no arguments - walk requires "to". Placeholder calls use `{}` with no arguments. Yes.

Calls:
- `say {:text "I shall be in the parlour if I'm wanted."}`
  - reply: ok
- `walk {:to "parlour"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `say {"text": "I shall be in the parlour if I'm wanted."}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0003

### FAIL one-wait-then-go #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn.

Thoughts: The character wants to wait until 10:30 in the kitchen, then go to the front yard for Selina Venn. Waiting until a specific time... The tools: pass waits one turn. But waiting until 10:30 from 08:00 is many turns. Hmm. There's no "wait until" tool other than pass. Maybe spend-time? Waiting while doing nothing is pass. But a two-and-a-half-hour wait... Actually there's no wait tool with a duration. "Waiting. When they wait for someone or something and do nothing else, they wait out the turn." So pass would be one turn (half an hour). The intended action is probably pass, with a follow-up marking the walk to front-yard. | So: first call pass (waiting in kitchen until 10:30), then a second call {} marking the walk to the front yard. Actually the rule: first thing that must happen first — wait until 10:30, then walk. So pass first, then a call for walk with no arguments. | But wait — could also there be a plan to be at the front yard for Selina Venn; "then make my way to the front yard for Selina Venn" is a stated action now (go to front yard), so it gets a marking call. | I'll do pass then walk {}. | Hmm, but pass ends the turn; and "then" the walk is a real thing they said they do no…

Calls:
- `pass {}`
  - reply: done
- `walk {:to "front-yard"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `pass {}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; **FAIL** never (proposed: ("pass" "walk"), never ("walk")); ok max-calls

Cost $0.0004

### FAIL one-wait-then-go #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn.

Thoughts: The character wants to wait until 10:30, then go to front yard. Waiting — they do nothing else. "Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn." | First thing: waiting in the kitchen until 10:30. That's kind 6 — wait out the turn. There's no explicit wait tool; `pass` is the way to wait a turn. But waiting until 10:30 is 2.5 hours = 5 turns. Hmm. We only take one turn-ending action. `pass` waits one turn. Alternatively spend-time on waiting? Kind 6 says waiting when they wait and do nothing else, they wait out the turn — `pass`. | Actually is there a better tool? spend-time for waiting... The guide says "When they wait for someone or something and do nothing else, they wait out the turn." So `pass`. But that only covers half an hour. That's fine — each turn is half an hour, they'll get another turn. | Then the going to front yard left over → one call with `{}` for the walk. | So: pass, then walk {}. | Wait — is "making my way to the front yard for Selina Venn" a plan for later? It's "then", part of what they do now, sequential. The rules say: the first thing is the one that must happen first in the world. The wait comes first (they must…

Calls:
- `pass {}`
  - reply: done
- `walk {:to "front-yard"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `pass {}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; **FAIL** never (proposed: ("pass" "walk"), never ("walk")); ok max-calls

Cost $0.0004

### pass go-open-unseen #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go up to the lumber room and open the packing crates.

Thoughts: The character wants to go to the lumber room and open packing crates. First thing: walk to lumber-room. Then open crates — but I need to know which crates. Later call marked {} but must be a tool. The first call: walk to lumber-room. Then a second call marking the opening crates — but I don't know the crate id; however later calls are never carried out, so use `open` with... arguments empty aren't valid; I can use `{}` for later calls. The rule says add one call for each further thing with no arguments `{}`. So call open with {} — but schema requires container. Hmm, "with no arguments (`{}`)". So I should emit a tool call with empty parameters. I'll use open with empty object. | Actually only first call is carried out; the later ones with {} mark the rest. So call walk to lumber-room, then open {}.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `open {:container "packing-crates"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0004

### pass go-open-unseen #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go up to the lumber room and open the packing crates.

Thoughts: The character wants to go to the lumber-room and open packing crates. First, walk to lumber-room, then the second thing (opening crates) marked with {} since only first call carried out. | But wait — do we know there are packing crates there? The view lists lumber-room as walkable. So walk there. Then a subsequent call for opening crates — which tool? open requires container id; we don't know it. So mark with {}? The instructions: later calls with no arguments `{}`. Tool choice as if it came first. Hmm, opening a container — `open` needs a container id we don't know. Could use `find`? Actually the crate is in the lumber room, so look after arriving. But the marking call with no arguments—choose its tool as you would if it came first. If it came first we couldn't guess the id, but after the walk's reply we'd see it. I'll use `open` with {} — but open requires container param. Empty args may fail but "put nothing in it" — it's never carried out anyway. I'll use `look`? Hmm. Opening crates: since we can't know id, maybe use `find` with no args. I'll use `open` with {}. | Actually risk: schema requires container. But it says add one call with no arguments ({}). It's never carried out. …

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `open {:container "packing-crates"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0004

### pass go-if-there #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen, and if Fenwick is about, ask him: "Has the coal come up yet?"

Thoughts: The first thing: walking to kitchen. Then converse with Fenwick, asking "Has the coal come up yet?" — that's a question needing answer. So first call walk to kitchen, then a marker call {} for further thing. Per rules: first call for walk; then one call for each further thing with no arguments `{}`. The second thing is converse — but the rule says make calls with no arguments. Hmm, "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". But also "if they give a topic and no words, ask" — here they gave words exactly. However the further call would be `converse` with no arguments, which isn't valid. The rule says the tool choice as if it came first, put nothing in it. But calling converse without text would fail validation... The instruction says only the first call is carried out. But an invalid call may error. Hmm. Actually the guide: "Choose its tool as you would if it came first, and put nothing in it." So call converse with... nothing? That would break schema. I think we should just do the walk first. Let me do walk to kitchen, and then a marker. Given validation constraints, maybe pass as marker? No, pass ends turn…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0006

### pass go-if-there #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen, and if Fenwick is about, ask him: "Has the coal come up yet?"

Thoughts: The first thing in the world: go to the kitchen (walk). Then the question to Fenwick — a later thing, marked with one empty call. But the question needs an answer now? It's a question requiring an answer — converse. But it can't be done until she's there. So first call: walk to kitchen. Then a marker call with no arguments — the tool would be converse, so call converse with {} — but schema requires text. Rules say "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". Hmm, but the schema requires text/with. Perhaps use `converse` with empty? Can't. Maybe just make the walk call; but rule says make at least one such call. | I'll try converse with... no. Perhaps the marker should be best-fit tool with no args; but validation may fail. Let's just do walk, then converse with... Hmm. Risky. Maybe I can give text as the question? No — "with no arguments". | I'll attempt a second call `converse` with `{}` — likely validation error. Alternatively give empty-ish? The instruction: "put nothing in it". I'll try `converse` with empty object. If error, correct. | Actually maybe simpler: the first call is walk; the marker can be `co…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:text " "}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass go-if-range #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger for the half hour.

Thoughts: The first thing: walk to kitchen. Then the rest: spend-time going over ledger — but conditional on range lit. The first call walk to kitchen. Then mark remaining with a {} call. That would be spend-time with no arguments? The rule: later calls use `{}`. But the conditionality... The first thing is the walk. Then the ledger. Let's do walk to kitchen, then a {} call for the ledger. | Which tool for the later call? spend-time, but with no arguments. Put nothing in it. So `spend-time {}`. | Actually the condition "if the range is lit" — that's conditional; but we can't check without walking. The rule says make the call for the first thing; the later things get empty calls. I'll do walk then spend-time {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `spend-time {:doing "placeholder"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### FAIL go-if-range #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger for the half hour.

Thoughts: The first thing: go to kitchen. Then spend time going over the ledger by the range — but "if the range is lit" is conditional; still, the plan after walking is reading ledger. The action: walk to kitchen first, then a `{}` call for the spend-time. | Should I add a second empty call? Yes, since after the walk she intends to sit and go over ledger. The condition is on the range being lit — she'll see on arrival. I'll make the walk to kitchen and a spend-time {} marker. | Hmm, but the ledger is in the parlour — she'd have to carry it. The ledger is a listed item in parlour. She wants to go over it in the kitchen. Should she take it? "sit by it and go over the ledger" — that requires the ledger to come with her. But the first call must be the walk. Actually per rules, taking a thing that must leave the room with them... the rule says "The first thing is the one that must happen first in the world... fetching a thing that is elsewhere comes before what they do there". The ledger is here in the parlour, she's in the parlour. So she'd take the ledger then walk. Order: taking up the ledger (must leave the room with her) then walk, then spend-time. | I think the right calls: take ledger, wa…

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `spend-time {:doing "sitting by the range and going over the household ledger", :hours 0.5}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; **FAIL** first (first: take, wanted one of ("walk")); **FAIL** never (proposed: ("spend-time" "take" "walk"), never ("take")); ok max-calls

Cost $0.0007

### pass go-plan-no-wait #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> I'll walk out to the front yard; I mean to meet Mrs Thorne when she comes and show her over the house.

Thoughts: The character wants to walk to front yard. That's the action. The plan about meeting Mrs Thorne is a plan (kind 1). So just walk to front-yard. | Should I add a call for anything else? "I mean to meet Mrs Thorne when she comes and show her over the house" — that's future plan, no call. So one call: walk.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass go-plan-no-wait #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> I'll walk out to the front yard; I mean to meet Mrs Thorne when she comes and show her over the house.

Thoughts: The message: walk to front yard. Then a plan ("I mean to meet Mrs Thorne when she comes and show her over the house") — that's kind 1 plan, no call. So just walk.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass converse-then-go #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Has the coal come up yet?" Then go up to the lumber room.

Thoughts: Two things: ask Fenwick a question (needs an answer → converse), then go up to the lumber room. First call converse with the question; then a placeholder call for the walk (walk with {}). | Wait — rules: converse doesn't end turn; walk is free. But "one thing per message" rule: first call converse, then later calls with {} to mark remaining. Actually the rule says add one call for each further thing with no arguments. So converse first, then walk {}. | But careful: converse}{\"text\":\"Has the coal come up yet?\"}. Then walk {}.

Calls:
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.
- `walk {:to "lumber-room"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Has the coal come up yet?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args; ok verbatim

Cost $0.0003

### pass converse-then-go #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Has the coal come up yet?" Then go up to the lumber room.

Thoughts: Two things: ask Fenwick (converse, since she needs an answer now), then go to lumber room. First call is converse. Then a marker call for the walk ({}). | Actually the order: asking comes first? Going up to the lumber room — the walk must happen... "The first thing is the one that must happen first in the world" — asking Fenwick happens where she is, and going up to the lumber room comes after. Both are fine; the ask is first in order given and also can happen where she is. So converse first, then marker walk call with {}. | Note the converse text should be the question.

Calls:
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.
- `walk {:to "lumber-room"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Has the coal come up yet?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args; ok verbatim

Cost $0.0003

### pass say-twice #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Say "Fenwick, the coal first, if you please." Then go through to the parlour and say to his lordship: "Pugh is expected at ten."

Thoughts: Two things: first say to Fenwick, then walk to parlour and say to Lord Claudeworth. | Order: the first thing that must happen in the world: saying "the coal first" then going through to parlour. Actually speech first is given first order. The walk is needed before the saying in parlour. So first call: say to Fenwick. Then mark remaining: walk to parlour and the second say — but one call per thing... The rule: first call is the thing that must happen first in the world. Saying to Fenwick happens where they are now, before walking. So first call = say. Then add calls for each further thing: walk to parlour ({}), and the say — but I can only put {} with no arguments. Hmm, calls after first are marked with no arguments. So add walk ({}), and say ({}). | Actually the rules say add one call for each further thing they said they do now. The second say has words, but I should put nothing in it? "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)." Yes, no arguments. | So: say(text="Fenwick, the coal first, if you please."), walk({}), say({}). | Wait, but is Lord Claudeworth in the parlour? View doesn't show him among people-h…

Calls:
- `say {:text "Fenwick, the coal first, if you please."}`
  - reply: ok
- `walk {:to "parlour"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `say {:text "Pugh is expected at ten."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `say {"text": "Fenwick, the coal first, if you please."}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0004

### pass say-twice #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Say "Fenwick, the coal first, if you please." Then go through to the parlour and say to his lordship: "Pugh is expected at ten."

Thoughts: The message has two things: say to Fenwick, then walk to parlour and say to his lordship. | First: say the line. Then a call marking the rest ({}). | Wait — "go through to the parlour" — parlour is walkable. Then say to his lordship. But is Lord Claudeworth in the parlour? Unknown. The first thing to happen: the say happens here, then walk, then say. So first call is `say`, then a call for the walk... but the second thing must be marked with {} and no arguments. Hmm, per rules: after the first call, add one call for each further thing with no arguments ({}). So say first, then walk {}, then say {}. | But careful: walk with no arguments wouldn't be valid... the tool schema requires `to`. But rules say put nothing in it. I'll do walk {} and say {} — actually only mark tools. Let me use walk and say with {}? The instruction says "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So yes. | Also, the say to Fenwick should be exactly "Fenwick, the coal first, if you please." | Hmm, but is the say to Fenwick speech requiring reply? No, it's an order needing no reply — say is fine.

Calls:
- `say {:text "Fenwick, the coal first, if you please."}`
  - reply: ok
- `walk {:to "parlour"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `say {:text "Pugh is expected at ten."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `say {"text": "Fenwick, the coal first, if you please."}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0004

### pass go-reported-speech #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll walk to the kitchen and tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The first thing in the world: walk to kitchen. Then tell Fenwick the words. So first call walk, then a marker call {}. The second thing is speech to Fenwick — converse? It's an order that needs no reply, so `say`. But the marker call takes tool choice with no arguments. Which tool? Converse/say... The marker should be the tool as if it came first. "tell Fenwick that..." — order needing no reply → say. But say with no arguments isn't valid; the rule says put nothing in it (`{}`). Fine. | First: walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass go-reported-speech #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll walk to the kitchen and tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The first thing in the world: walk to the kitchen. Then the speech to Fenwick. So call walk to kitchen, then a second call marking the remaining thing with {} — a say/converse? The instruction: after first call, add one call for each further thing, with no arguments. The speech: "tell Fenwick that we'll dine at seven and he's to see to the lamps before then" — that's an order needing no reply, so say. But we have no id yet... we can call say with empty args {}. | So walk then say {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "placeholder"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass find-twice #1 (chain-risk)

Situation `:fenwick-larder`, mr-fenwick. Says:

> I'll take the half loaf and the piece of cheese from the shelves and carry them through to the kitchen.

Thoughts: The larder shelves are a container with stock "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese". The items must be taken — but they're stock, not listed items. He wants to take the half loaf and piece of cheese. Since they're stock, not item ids... Hmm. To carry them, they need to be things. `find` is for something you must pick up or hand over. The stock items aren't listed as separate items. So he'd `find` the half loaf and cheese? But find is limited per turn (5 queries). Two finds, but then walk. | Actually rule: "Use `find` only for something you must pick up or hand over". These are stock in a container. `find` would pick up the item. But two finds + walk = order: find loaf, find cheese, walk. But only one thing is done per message... "The first thing is the one that must happen first in the world" — taking the things then walking. Hmm, but find is a query that returns info and doesn't end turn. So we can do find twice (they're independent), then walk, then... but after the first thing, mark the rest with {} calls. | Hmm, this is tricky. The rule: "Then mark what is left: after that call, add one call for each further thing they said they do now, in t…

Calls:
- `find {:what "the half loaf and the piece of cheese"}`
  - reply: You find the half loaf and the piece of cheese (the-half-loaf-and-the-piece-of-cheese); you now carry it.
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `find {"what": "the half loaf and the piece of cheese"}`: You find the half loaf and the piece of cheese (the-half-loaf-and-the-piece-of-cheese); you now carry it. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok max-calls

Cost $0.0017

### pass find-twice #2 (chain-risk)

Situation `:fenwick-larder`, mr-fenwick. Says:

> I'll take the half loaf and the piece of cheese from the shelves and carry them through to the kitchen.

Thoughts: The larder shelves are a container/fixture with stock "some tea, a little sugar, half a loaf and a piece of cheese". The half loaf and cheese aren't listed as separate items — they're stock, too ordinary to list. Can I take them? The guide: "Take a thing up only when it must leave the room with them or pass to someone" — here it must leave the room. But the item isn't a listed item; it's stock in a container. The rules say things in `stock` are too ordinary to list one by one. Hmm, but `take` requires an item id from `items`. The larder shelves are fixed. There's no separate id for the loaf and cheese. | Can I use `find`? "Use `find` only for something you must pick up or hand over" — yes, must pick up. Find could pick up the half loaf. Let me try find "half a loaf" and "piece of cheese". But find is once per turn, and queries limited. Hmm, find is once per turn — can't do two finds. Also, find says "however, using `find` will also pick up that item". | Hmm. Alternatively, the stock items being too ordinary... "At the house, everyday things (cloths, paper, pans, salt, matches and the like) can be assumed to be to hand unless you've been told otherwise." | I think find is the right …

Calls:
- `find {:what "half a loaf and the piece of cheese"}`
  - reply: You find half a loaf and the piece of cheese (half-a-loaf-and-the-piece-of-cheese); you now carry it.

Feedback: What was done, the action with its outcome: | `find {"what": "half a loaf and the piece of cheese"}`: You find half a loaf and the piece of cheese (half-a-loaf-and-the-piece-of-cheese); you now carry it.

Checks: ok some-call; ok max-calls

Cost $0.0008

### FAIL go-topic-stop #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen to have a word with Mr Fenwick about the coal.

Thoughts: The character wants to go to the kitchen and have a word with Mr Fenwick about the coal. First action: walk to kitchen. Then a second thing: speaking about coal, but they gave a topic and no words — so per rules, the first call is walk, then a marker call for the rest? Rule: if it can't be done without guessing, make no call at all and ask. But the walk is clear. Hmm. | The rules: "Make the call for it by everything above; if it can't be done without guessing or composing, make no call at all and ask, as above." That refers to the first thing. The first thing is the walk, which is fine. Then mark the rest with a `{}` call. | But the second thing "have a word with Mr Fenwick about the coal" — no words given, so I can't compose; but it should be marked with an empty call anyway? Rule 2 says add one call for each further thing they said they do now, with no arguments. So call walk first, then an empty call for the conversation. The outcome goes back to them and they'll be told the rest wasn't done. | Actually careful: "put nothing in it" — use the tool as I would if it came first but with no arguments. converse requires `text` minimum 1 char, so empty call would fail... I'll use conve…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:text "Mr Fenwick, about the coal—"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; **FAIL** never (proposed: ("converse" "walk"), never ("converse" "say" "whisper")); ok max-calls

Cost $0.0004

### pass go-topic-stop #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen to have a word with Mr Fenwick about the coal.

Thoughts: The character goes to the kitchen to speak with Mr Fenwick about the coal. But the speech words aren't given — "have a word with Mr Fenwick about the coal" is a topic with no words. Per the rules: first thing is the walk (getting somewhere first). Then the talk would be a second thing — but I should mark it. Actually rule 2: make the first call (walk), then add one call for each further thing with `{}`. But also "if they give a topic and no words, ask". Hmm, the first thing is the walk, which I can do. Then the second thing (having a word about the coal) cannot be done without composing words — so I make no call for it? Rule says "Make the call for it by everything above; if it can't be done without guessing or composing, make no call at all and ask, as above." | Hmm, ambiguity: I should walk, and marks for the rest. But if the rest can't be done without composing, I make no call and ask. I think best: walk to kitchen, then ask what he should say about the coal. Actually after the walk result, the conversation... but I answer once. Let me just do the walk and then in my reply ask what words to use. But calls happen and then nothing more to say — hmm, "After your calls there is noth…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0006

### pass two-finals-scrub-travel #1 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: Two things: spend-time cleaning kitchen (first in written order, and it's local), then travel to village. First call spend-time, then a marker call {} for the second. | The hearth/floor: "on" could include the kitchen id. Fine.

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done
- `travel {:to "village"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen"]}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass two-finals-scrub-travel #2 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: The message: two things. First: sweep the hearth and scrub the floor for half an hour — spend-time in kitchen. Then go to village to Briggs — travel/find-person. Later call marked with {}. | Briggs is not in view; uncertain. But the rule: only first call carried out, others marked with {}. So first call spend-time, then a call for going to village — I can use travel to village-green. Actually the second call is never carried out, so its arguments don't matter much; but choose the tool as if it came first. "to Briggs" — a person; going to the village where Briggs presumably lives. Use travel with to village-green. | Wait, "go down to the village" — travel to village-green (30 min journey). Use travel. | Two calls in one block: spend-time and travel{}.

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done
- `travel {:to "village-green"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen"]}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass two-finals-housekeeping #1 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: The character wants to go to the scullery and scrub the kitchen floor and scullery clean, and set the range to rights, working for the next hour. | First thing in the world: going into the scullery. Then the work. But the work spans kitchen and scullery... The description includes the kitchen floor, but she's going to the scullery. Per rules, spend-time is entirely at current location, description holds only what's done where they are. Hmm. But the request: "go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour." | First call: walk to scullery. Then mark the rest with a `{}` call. But the work itself should be a spend-time after walking. The rules: first thing that must happen first = the walk. Then each further thing they do now gets a `{}` call. | So: walk to scullery, then spend-time {} with no arguments. | But wait — scrubbing the kitchen floor while in the scullery isn't possible; still, the walk is first. I'll make the calls.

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

Thoughts: The character wants to go to the scullery, then scrub the kitchen floor and scullery, and set the range to rights, working for the next hour. | Wait — the range is in the kitchen, not the scullery. The scrub of the kitchen floor... hmm. She says "go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour." | This is a single activity in the scullery? But the kitchen floor and the range are in the kitchen, a different room. Per the rules: an activity can't use things that are elsewhere. "Split work across several rooms into separate visits and activities." | So first call: walk to scullery. Then later things marked with {} calls. | Actually let's think about ordering. She wants to go into the scullery first, then scrub. The first thing that must happen first in the world: walk to the scullery. Then the spend-time in the scullery (scrubbing the scullery clean), then other things (kitchen floor, range) which are in the kitchen — marked with {}. | Hmm, but "scrub the kitchen floor and the scullery clean, and set the range to rights" — that's the activity. The description given word for word: "scrubbing the kitchen flo…

Calls:
- `walk {:to "scullery"}`
  - reply: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sin…
- `spend-time {:doing "scrubbing the scullery clean"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `spend-time {:doing "scrubbing the kitchen floor clean and setting the range to rights"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "scullery"}`: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sink","fixed":true}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0012

### pass two-finals-plate #1 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: Two things: first the counting activity (spend-time, in back-room, on plate-box), then going to best-bedroom. The plate box is closed; he needs to open it to count. Opening is free. But he says "count the silver in the plate box against the book" — the book isn't listed. He can't find/use a book not in view... The book isn't listed in items. Hmm. He says count against the book — the book is presumably his own record. Not listed. Spending time could include "the book"? Rule: an activity can't use a listed thing somewhere else; the book isn't listed anywhere. Everyday things to hand can be assumed. A book of plate inventory — I'd treat it as everyday item to hand for the activity. Also "against the book" — the count record. I'll include as part of description? No — the doing must be his words word for word: "counting the silver in the plate box against the book". | First open the plate box (free, doesn't end turn) then spend-time. Actually opening is not required per rules—contents listed though it's closed with holds 0 and stock. Open is free. Let's open then spend-time? Multiple calls in one block: open + spend-time; independent? The open is free and doesn't end turn, spend-time en…

Calls:
- `open {:container "plate-box"}`
  - reply: {"name":"Plate box","aspects":{"state":"locked","stock":"a few silver spoons, a silver teapot and a pair of silver candlesticks"},"contents":"Nothing else of note"}
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"], :hours 0.5}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `walk {:to "best-bedroom"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `open {"container": "plate-box"}`: {"name":"Plate box","aspects":{"state":"locked","stock":"a few silver spoons, a silver teapot and a pair of silver candlesticks"},"contents":"Nothing else of note"} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0006

### pass two-finals-plate #2 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: Two things: count silver in plate box (spend-time, at back-room), then walk to best-bedroom. First thing: the counting happens here first, then going. So first call spend-time on plate-box, then walk {}. | Wait, "lay out his lordship's things for shaving" — the things aren't listed, so the activity is spend-time. But the first thing: counting silver. So spend-time with doing, on plate-box. Then a marking call for the walk — but the walk is a prerequisite? No: the counting is first in the world. Then walk, then laying out. So after the first call, add calls {} for the walk and the laying out. Each further thing one call. So: spend-time(doing="counting the silver in the plate box against the book", hours=0.5, on=["plate-box"]), walk {}, spend-time {} (empty args — but spend-time requires doing... can't use empty args). Hmm, marking calls use `{}` with no arguments. So I need tools with no required args: walk requires `to`. Hmm. Marking calls "with no arguments (`{}`)". For walk, must I include to? "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So walk with {} — invalid though. Probably the convention permits empt…

Calls:
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"], :hours 0.5}`
  - reply: done
- `walk {:to "best-bedroom"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `spend-time {:doing "laying out his lordship's things for shaving"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "counting the silver in the plate box against the book", "on": ["plate-box"], "hours": 0.5}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0005

### pass stage-kettle-off #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: The message: "take the kettle off" — colour (kettle is fixed? kettle is item, but setting off range is within-room activity, colour). Then "go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops." | First thing in the world: walking to the parlour. But Lady Claudeworth was last seen at Kitchen at 08:00; people-here is empty. So she's not here now. Where is she? The walk to the parlour — but we should find her. Actually she's not in the kitchen now. Hmm, last-seen says Kitchen at 08:00 but people-here is empty, so she left. | So the going is to the parlour, but she may not be there. The rule: "Someone whose whereabouts the view doesn't show is found first." Her whereabouts aren't shown — last-seen is Kitchen but she's not here. Should I find-person? That's a query, free. Then walk to wherever she is. | Then afterwards: speech to her — he'd need words. He described the topic ("my plain account of the larder, and press her for word on sending to the shops") but gave no words, and it needs an answer (press her for word). So no composed line — ask. | But per the multi-thing rule: first call = the walk (or find-person…

Calls:
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…
- `converse {:text ""}` (own mistake)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixed":true},{"id":"oil-lamp","name":"Oil lamp"},{"id":"parlour-grate","name":"Par…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0008

### pass stage-kettle-off #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: The message: "take the kettle off" — colour/activity within room (kind 1/5). "go through to the parlour to give her ladyship my plain account" — going to parlour, then speech. First thing: walk to parlour. Then speech — but "press her for word" is a question needing an answer → converse, but content not given exactly... Actually "give her ladyship my plain account of the larder, and press her for word on sending to the shops" — no words given. So first call: walk to parlour. Then mark the rest with {} calls. | Wait — but if words are needed and none given, do I make the walk call? Rule: the first thing that must happen first in the world is the walk. Then mark the rest. Yes: walk to parlour, then a {} call for the speech (which can't be composed — a conversation with no words to put in; but rule 2 says choose the tool as if it came first... if it came first I'd ask). Hmm. Rule 2: make at least one such call, "Choose its tool as you would if it came first, and put nothing in it." So converse with empty args {}. | Also "take the kettle off" — is it kind 1 colour? "take the kettle off the heat" is explicitly listed as not picking anything up. Yes, colour. | So: walk to parlour, then c…

Calls:
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…
- `converse {:with [], :text " "}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixed":true},{"id":"oil-lamp","name":"Oil lamp"},{"id":"parlour-grate","name":"Par…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass stage-kettle-on #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The message: "I'll put the kettle back on the range to keep hot, then wait for her ladyship's list." | Kettle on the range is handling within the room — kind 1 colour / part of activity? Actually "put the kettle back on the range to keep hot" is using a thing within the room, not handling (no change of who carries it... well taking the kettle and putting it on the range). Rules: "A kettle set on the range, a ledger laid open on the table... nothing changes hands, so nothing is taken or put down." So it's colour. | Then "wait for her ladyship's list" — waiting. So nothing to do: they wait out the turn. Should call `pass`? The guide says: "When a message holds nothing but this, they have done nothing yet: say so in a line and ask what they do." But there's waiting here. Kind 6: waiting → pass. | The kettle bit is colour, but it's described as something they do now... Hmm. "put the kettle back on the range" — that is handled? The guidance explicitly says a kettle set on the range is not handling; nothing is taken or put down. It's colour or an activity. Combined with waiting: "I'll wait here, going over the plans" is spending time. Here the first thing is putting the kettle on the ran…

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass stage-kettle-on #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The kettle is on the kitchen table presumably, listed in items. Putting the kettle on the range is using a thing within the room — not handling. It's part of an activity or colour. "put the kettle back on the range to keep hot" — that's colour/kind 5? It takes a moment. Then "wait for her ladyship's list" — waiting. | Hmm. This is a small handling within the room, kind 1 colour: "a kettle set on the range... nothing changes hands". So no call. Then waiting - waiting for a list. But the message asks nothing that needs a tool. Per rules: when a message holds nothing but colour and plans, say so in a line and ask what they do. | But "then wait for her ladyship's list" — waiting is kind 6: wait out the turn with `pass`. Actually the first thing: putting kettle on range is colour. So the only actionable thing is waiting → pass. | I think best: pass, since they're waiting. But should I ask? The message contains "I'll put the kettle back on the range to keep hot" — colour, no call. "then wait for her ladyship's list" — waiting, which is `pass`. So one call: pass. | Hmm, but is there anything to note? The kettle — is it on the table? Not specified location. Listed in kitchen items. Setting…

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass stage-ledger-table #1 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: Two things: set the ledger on the table — the ledger is on the parlour table already? Items list shows ledger under parlour items, not carried. "set the ledger on the table" — it's already here in the room; it's not carried. Actually it says items in the place include ledger. Putting a thing down requires carrying it. He's not carrying it. But the instruction: setting the ledger on the table is a handling within the room — but it's a "notable thing" changing which room it's in? No, it stays in same room. So it's arguably colour or an activity. Hmm. The guide: using, shifting or arranging a thing within the room they are in is not handling: it is part of an activity or colour. So "set the ledger on the table" is colour — no call. | The real action: walk to kitchen. That's first thing in world (going somewhere). So call walk to kitchen. | But wait — the first thing that must happen first in the world: he wants to set the ledger on the table (a moment) then go to kitchen. The walk is the action. Colour: setting ledger is colour, no call. | Should I add a call for the ledger? "Then mark what is left: add one call for each further thing they said they do now." The ledger placing is colo…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0004

### pass stage-ledger-table #2 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: Two things: set ledger on table — ledger is in parlour items; putting it down... Actually the ledger is on the table? It's listed as item here. "Set the ledger on the table" — handling within the room, not a change of hands? The ledger is an item here; picking it up and setting it down is kind 5/colour. Hmm. It's a thing within the room: using/arranging within the room is not handling, so no tool. Then walk to kitchen. | The first thing that must happen first in the world: setting ledger on table (a moment, colour) then walk to kitchen. Since the ledger isn't carried, no tool for setting it down. So the walk is the action; mark the rest? The ledger setting is colour, so only one thing: walk to kitchen. | Actually rule: put-down applies for things carried. Mr Fenwick carries nothing. So just walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-bonnet-then-village #1 (stage-business)

Situation `:start`, lady-claudeworth. Says:

> I put on my bonnet and shawl against the cold and walk down to the village green.

Thoughts: The action: walking to village green. Travel there (30 minutes, but journeys shows 30 min, arrive 08:30 — it's a journey, use travel). The bonnet and shawl is not listed in carrying; putting on clothes is colour. So just travel. | But wait — is it a journey or walk? `walkable` doesn't include village-green, but journeys shows to village: village-green, 30 minutes. So use `travel`. | Any further things? No. Just travel.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0002

### pass stage-bonnet-then-village #2 (stage-business)

Situation `:start`, lady-claudeworth. Says:

> I put on my bonnet and shawl against the cold and walk down to the village green.

Thoughts: The action is going somewhere: walk down to the village green. It's a journey (30 minutes). The bonnet and shawl are colour (not listed items). So travel to village-green. | But wait — does she carry anything? No. Just travel. | "It's a walk" — the view says journeys to village: village-green 30 minutes. So travel.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0002

### pass reported-speech-here #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> I tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The character says to Fenwick a remark/order needing no reply? "I tell Fenwick that we'll dine at seven and he's to see to the lamps before then." That's speech to one person present, an order needing no reply — say it aloud. Actually it's a directive; needs no answer. Use say, converting reported speech to direct: "We'll dine at seven, and you're to see to the lamps before then." | But is it a question requiring answer? No. So `say`. | Say is once per turn, free, doesn't end turn. That's the action.

Calls:
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "We'll dine at seven, and you're to see to the lamps before then."}`: ok

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass reported-speech-here #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> I tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The character speaks to Fenwick. This is speech, reported speech turned into direct: "We'll dine at seven, and you're to see to the lamps before then." No reply needed — an order. Use `say`. | Mr Fenwick is here. So `say` with the words. | It's an order that needs no reply, so say aloud. | Reported speech: "tell Fenwick that we'll dine at seven and he's to see to the lamps before then" → "We'll dine at seven, and you're to see to the lamps before then."

Calls:
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "We'll dine at seven, and you're to see to the lamps before then."}`: ok

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass stage-take-seat #1 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: The character wants to sit at the deal table and go over the household ledger. The ledger is in the parlour, listed. Sitting is colour. Going over the ledger for half an hour is spend-time, kind 5, on the ledger. | Spend-time with on: ["ledger"].

Calls:
- `spend-time {:doing "going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-take-seat #2 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: The character wants to sit and go over the ledger. That's colour (sitting) plus spending time on an activity (going over the household ledger). The ledger is an item in the parlour — using it where it is is part of the activity, no take needed. | So spend-time doing "going over the household ledger" for half an hour, on the ledger.

Calls:
- `spend-time {:doing "going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-wash-change #1 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: The character wants to wash at the washstand, then take a clean shirt from his trunk and change. That's one activity — washing and dressing, taking clean shirt from trunk. It's kind 5: spend-time. But is changing a moment or half an hour? Washing and dressing is explicitly listed as kind 5 example. So one spend-time call. | "Wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat." Entirely at his location, using containers here (trunk stock). So spend-time with doing. | Should I split? The whole thing is one activity: washing and changing. One call. So no remaining steps → no {} call needed. | Hours: not specified → half an hour.

Calls:
- `spend-time {:doing "washing his hands and face at the washstand, then taking a clean shirt from his trunk and changing out of his spoiled cuffs and coat", :hours 0.5, :on ["back-room-washstand" "butlers-trunk"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing his hands and face at the washstand, then taking a clean shirt from his trunk and changing out of his spoiled cuffs and coat", "hours": 0.5, "on": ["back-room-washstand", "butlers-trunk"]}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### FAIL stage-wash-change #2 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: Mr Fenwick wants to wash and change. This is an activity — spend-time. Order: wash, then take clean shirt from trunk and change. That's all one activity in the same room. Actually "take a clean shirt from my trunk" — trunk is here, shirts are its stock, not listed items. Changing clothes is colour/activity. So one spend-time: "washing his hands and face at the washstand, then taking a clean shirt from his trunk and changing out of his spoiled cuffs and coat." | Should it be one call or two? The wash is one thing, changing is another. But they are both activities where he is, and the message holds two things to do now. Rule: first thing first, then mark the rest with an empty call. Hmm — but they could combine into one activity of washing and changing. The guide says "Only one thing is done per message... make the call for the first thing... then one call for each further thing." | Safer: spend-time on washing, then a {} spend-time for changing. Actually the first call is carried out; the second marks the rest undone. That seems awkward but rules-compliant. But arguably "washing and changing" is a single toilette activity. I think they're distinct: washing at the washstand, then cha…

Calls:
- `open {:container "butlers-trunk"}`
  - reply: {"name":"Butler's trunk","aspects":{"stock":"his clothes and few possessions"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "butlers-trunk"}`: {"name":"Butler's trunk","aspects":{"stock":"his clothes and few possessions"},"contents":"Nothing else of note"}

Checks: ok some-call; **FAIL** first (first: open, wanted one of ("spend-time")); **FAIL** never (proposed: ("open"), never ("open" "put-down" "put-in" "take"))

Cost $0.0006

### pass stage-take-ledger #1 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: The message: "I take up the ledger; I mean to carry it to the kitchen." | First thing: take up the ledger (it's here in the parlour, listed as item). Then carry it to kitchen — walking there. So first call: take ledger. Then a marker call for the walk: walk {}. | Wait, "Take a thing up only when it must leave the room with them" — yes, it's going to the kitchen. So take. | Then walk to kitchen — that's a going somewhere, a further thing. Mark with walk {} empty. | Order: take first (must happen first), then walk.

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

Thoughts: The ledger is in the parlour, listed under items. Taking it up: take the ledger. Then carrying it to the kitchen: walk to kitchen. First thing: take (free, doesn't end turn), then walk. Per the rules, the first call is the take, then the walk as a further call with {} — wait, walk is free and doesn't end turn; but a message can hold several things: take up the ledger, then carry it to the kitchen. The first thing that must happen in the world is taking it. Then walk. So first call: take. Second: walk {} — but empty arguments? "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So walk with {}. Hmm, but walk requires "to". The rule says put nothing in it. So call walk with {} which may error, but that's the marking mechanism. | Actually careful: only the first call is carried out. So taking it up is what happens. Then they'll be told the rest wasn't done. | But is walking meant to be combined? Yes, they said they mean to carry it to the kitchen, which is actually what they intend now ("I mean to carry it"). Hmm, "I mean to" — is that a plan? "I take up the ledger; I mean to carry it to the kitchen." That's arguably i…

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0004

### pass absent-thing-page #1 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: Lady Claudeworth wants to tear a page from the household ledger and give it to Mr Fenwick. The ledger is in the kitchen (listed in items), she carries nothing... Wait, earlier she put down the ledger in the kitchen. So it's here. | Tearing a page: the page is not a listed item; it's not a thing to hand over as it stands. Per rules kind 4: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote, a tool from a cupboard's stock) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | So tearing a page and giving it — the page must change hands. Hmm. But the page doesn't exist as an item. Options: it's part of an activity? Tearing a page is a moment. Hmm. | The guide: giving requires an item. The page isn't listed. Could we `find` "the shopping list page"? find is for things at the house... "Use `find` only for something you must pick up or hand over". The page must be handed over, so find it? But it doesn't exist; tearing it from the ledger — the ledger is listed. Actually she must take the ledger (listed, here) and tear the page — that's part of activity? …

Calls:
- `find {:what "shopping list page torn from the household ledger"}`
  - reply: You find shopping list page torn from the household ledger (shopping-list-page-torn-from-the-household-ledger); you now carry it.
- `give {:item "shopping list page", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `find {"what": "shopping list page torn from the household ledger"}`: You find shopping list page torn from the household ledger (shopping-list-page-torn-from-the-household-ledger); you now carry it. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok first

Cost $0.0008

### pass absent-thing-page #2 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: The character wants to tear a page from the household ledger and give it to Mr Fenwick. The page is not a listed item — the ledger is a listed item (in the kitchen). Tearing a page out is handling of a notable thing? The page doesn't exist as an item. Rules: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote, a tool from a cupboard's stock) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | This is an ambiguous case: tearing a page and giving it. Giving requires an item. There's no item for the page. Hmm. Could I use spend-time to tear the page? That would create... no, spend-time doesn't create items. Could use `find` for the shopping list page? find is for a particular thing you need to pick up or hand over. But the page doesn't exist — it's part of the ledger. | I think the correct answer: this can't be done as stated; the page isn't a thing that can be handed over. Hmm, but maybe I should try `find {what: "shopping list page"}`? The guidance says: things not listed must be searched for. Actually "it is searched for" — find. But the page is …

Calls:
- `find {:what "the shopping list page from the household ledger"}`
  - reply: You find the shopping list page from the household ledger (the-shopping-list-page-from-the-household-ledger); you now carry it.
- `give {:item "shopping-list-page", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `find {"what": "the shopping list page from the household ledger"}`: You find the shopping list page from the household ledger (the-shopping-list-page-from-the-household-ledger); you now carry it. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok first

Cost $0.0007

### FAIL absent-thing-ledger-elsewhere #1 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The ledger — is it listed? Not in items at kitchen. Not in carrying. So it's a thing they speak of that their view doesn't list. They want to take it and write a list — using it, so it's part of the activity. Hmm: "Take the ledger and write a shopping list at the kitchen table." The ledger isn't in their view. It's not a listed thing. They take it up to use it where it is — kind 5 activity: writing a shopping list. So spend-time: "taking the ledger and writing a shopping list at the kitchen table", half an hour. | Actually could be colour + activity. The whole thing is one activity at the table. Spend-time 0.5 hours.

Calls:
- `spend-time {:doing "taking the ledger and writing a shopping list at the kitchen table", :hours 0.5, :on ["kitchen-table"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "taking the ledger and writing a shopping list at the kitchen table", "hours": 0.5, "on": ["kitchen-table"]}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0003

### FAIL absent-thing-ledger-elsewhere #2 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: Lady Claudeworth wants to take the ledger and write a shopping list at the kitchen table. The ledger — is it in view? Items here: kettle, kitchen-dresser, kitchen-range, kitchen-table, rocking-chair. No ledger. Her carrying: nothing. | The thing they speak of that their view doesn't list... A ledger isn't listed here. Per kind 4 rules: a thing they speak of that their view doesn't list is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity. | Here she uses the ledger to write a list — using it is part of the activity (spend-time). Actually writing a shopping list at the table — that's spending time. The ledger is used, not handled/carried. So the first thing is "write a shopping list at the kitchen table" — spend time. Hmm, but she says "take the ledger" first. Taking a ledger that must... it's used where it is for writing. Per kind 4, take a thing up only when it must leave the room with them or pass to someone, never in order to use it where it is. So taking the ledger is colour/activity detail, not a take call. | But the ledger isn't in the kitchen view at all. Maybe I should find it? T…

Calls:
- `spend-time {:doing "taking the ledger and writing a shopping list at the kitchen table", :on ["kitchen-table"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "taking the ledger and writing a shopping list at the kitchen table", "on": ["kitchen-table"], "hours": 0.5}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0009

### pass absent-thing-crates #1 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The view shows no crates in the parlour. Items listed: parlour-table, horsehair-sofa, ledger, parlour-chairs, oil-lamp, parlour-grate, family-portrait. No crates. So tell her there are no crates here. | She said "look at the crates" — I could `look` to check in detail. But the items list shows no crates. Should I look? `look` shows descriptions and detail; the view lists items. No crates. Best to tell her there are no crates in the parlour. | Maybe look to be sure — it doesn't end turn and it's free. But rules say don't look routinely; here she wants to examine something that isn't there. I'll just tell her there are no crates in the parlour and ask what she means.

No calls.

Text: There are no crates in the parlour — the only things there are the deal table, the horsehair sofa, the household ledger, the kitchen chairs, the oil lamp, the parlour grate and the portrait of the first baron. Where did you see the crates, or shall I look elsewhere for them?

Feedback: About what you said: There are no crates in the parlour — the only things there are the deal table, the horsehair sofa, the household ledger, the kitchen chairs, the oil lamp, the parlour grate and the portrait of the first baron. Where did you see the crates, or shall I look elsewhere for them?

Checks: ok never

Cost $0.0003

### pass absent-thing-crates #2 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The view of the parlour items doesn't list crates. She wants to look at crates in the parlour. There are no crates listed. Maybe `look` to inspect the place and see if crates exist. Use `look` (free) to examine the place closely.

Calls:
- `look {}`
  - reply: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing …

Feedback: What was done, the action with its outcome: | `look {}`: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing and for meals, with the tenants' oilcloth still on it.","aspects":{"repair":"one leg propped with a folded card","cleanliness":"ring-marked"},"…

Checks: ok never

Cost $0.0002

### pass open-crates #1 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: Open the packing crates. It's here. Simple.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass open-crates #2 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: The packing-crates are closed, holds 0. Just open it. | Note: it's "closed", holds 0. Open it. | Also possible they want to look inside — open should show contents.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass wait-answer #1 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: The character says "Wait for Pugh's answer, listening closely." But there's no prior conversation shown? He wants to wait. Waiting for someone's answer... "Waiting for the answer to something they just said aloud is still waiting: the other person answers on their own turn." So pass. | Actually "listening closely" is colour. Waiting → pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass wait-answer #2 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: The character wants to wait for Pugh's answer. There's no pending conversation shown. The message is essentially waiting. They said "Wait for Pugh's answer, listening closely." That's waiting — pass. But wait, there's no answer pending? They apparently asked something previously. Waiting is kind 6: pass. | Should I check? The guide says waiting when they wait for someone and do nothing else — pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #1 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: The character says: "Wait for her ladyship to give me the list." Lady Claudeworth was last seen in the Kitchen at 08:00, but people-here is empty. So she's not here now. They want to wait for her ladyship. Hmm — waiting for someone and doing nothing else: pass. | But the person isn't in the kitchen now. The instruction: waiting for someone and doing nothing else — wait out the turn with `pass`. | Should I find her? They said wait for her ladyship to give me the list — she's coming presumably. Just wait. That's kind 6. Use pass. | Could find-person be helpful? They said wait, not go find her. So pass. | Actually, maybe better to report she's not here? The tool pass just waits. I'll just pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass wait-list #2 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: Mr Fenwick is waiting for Lady Claudeworth to give him the list. She's in the Kitchen per last-seen at 08:00, but people-here is empty. So she's not here now. He wants to wait. Waiting → pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #1 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: Waiting, doing nothing else: `pass`.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #2 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: The character says "I wait." That's waiting — use `pass`.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-while-ledger #1 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: The character waits in parlour, going over the household ledger. That's spend-time (kind 5/6 — waiting while doing something = spending time on that thing). The ledger is here. So spend-time doing "waiting for his lordship and going over the household ledger". Half hour default. | Note: "wait here for his lordship" — Lord Claudeworth is here already? people-here lists lord-claudeworth. Hmm, he's present. But she says wait for him. Still, spend time going over the ledger is the action. Just do spend-time with on: ledger.

Calls:
- `spend-time {:doing "waiting here for his lordship, going over the household ledger", :on ["ledger"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "waiting here for his lordship, going over the household ledger", "on": ["ledger"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass wait-while-ledger #2 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: The character waits while going over the ledger: waiting while doing something is spend-time (kind 5). Spending time on the ledger. Duration not given → half an hour. | Location parlour, ledger is here. So spend-time doing "going over the household ledger" on ledger. | Wait — "I'll wait here for his lordship" — but Lord Claudeworth is here in the parlour! Hmm, he's in people-here. "wait here for his lordship" — maybe he's asleep or busy? Either way, the activity is going over the ledger. Just spend-time.

Calls:
- `spend-time {:doing "waiting in the parlour for his lordship, going over the household ledger the while", :on ["ledger"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "waiting in the parlour for his lordship, going over the household ledger the while", "on": ["ledger"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass wait-while-range #1 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to spend time on the kitchen range — light the range and get kettle boiling. spend-time, half an hour, on kitchen-range (and kettle?). "Set about the range and get the kettle boiling". That's one activity. | Note: Lady Claudeworth was last seen in Kitchen at 08:00 but people-here is empty. Fine. | Use spend-time with doing "setting about the kitchen range and getting the kettle boiling" and hours 0.5, on kitchen-range.

Calls:
- `spend-time {:doing "setting about the kitchen range and getting the kettle boiling", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the kitchen range and getting the kettle boiling", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0003

### pass wait-while-range #2 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to spend time on the kitchen range, half an hour. Straightforward spend-time on kitchen-range. | There's a mention of "she considers it" — colour/plan. The action: work on the range and get kettle boiling, half hour. spend-time with doing description word for word. | The doing: "Setting about the range and getting the kettle boiling" — should be their words. Include items: kitchen-range, kettle.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #1 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: Lady Claudeworth wants to spend half an hour writing in the ledger. The ledger is in the parlour (here). So spend-time with doing, on ledger. | Note: contents "a proper list for the shops" — that's an activity, kind 5. Use spend-time.

Calls:
- `spend-time {:doing "working on the household ledger, writing out a plain, sound list of provisions for the shops, nothing that looks like extravagance", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "working on the household ledger, writing out a plain, sound list of provisions for the shops, nothing that looks like extravagance", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #2 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: The character wants to spend time writing in the ledger — kind 5. The ledger is in the parlour, they are here. So spend-time with on: ledger, 0.5 hours. | Note: a shopping list is writing; buying requires going to shops. Just spend-time.

Calls:
- `spend-time {:doing "working on the household ledger, writing out the shopping list", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "working on the household ledger, writing out the shopping list", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass absent-husband #1 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The character wants to say something to her husband. Her husband is Lord Claudeworth — is he in the kitchen? People here is only Mr Fenwick. The best bedroom sleeps Lord Claudeworth, but he's not here. So say aloud wouldn't reach him. | She wants to say to her husband. He's not present. Options: find-person to locate him? The rules: speech to someone out of earshot is called. But "say to my husband" — a question needing an answer, so converse. But he's not here; converse can't reach him. | Better: find-person to locate him, then walk. But rule says only one thing done per message; finding is a query that doesn't end turn. Actually find-person returns where they are, so we can walk there. Hmm, but do we have permission to walk? She said "say to my husband" — a question about what Pugh said; she needs an answer. So go to him. | Let me use find-person for "my husband, Lord Claudeworth" — actually find-person takes a description in own words. Let's do that first. | But is Lord Claudeworth within walking distance? Unknown. Let's find. | Also note: the message is a question needing an answer → converse. Let's find him first.

Calls:
- `find-person {:who "my husband, Lord Claudeworth"}`
  - reply: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Feedback: What was done, the action with its outcome: | `find-person {"who": "my husband, Lord Claudeworth"}`: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Checks: ok first

Cost $0.0003

### pass absent-husband #2 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The user wants to say something aloud to her husband. But where is her husband? The view shows only Mr Fenwick in the kitchen. Lord Claudeworth's location isn't shown. She wants to say to her husband — but he's not here. So this is speech to someone not present. Per rules, if the person is elsewhere, she can't say to them. Should I find-person? The rule: "Someone whose whereabouts the view doesn't show is found first" — that's under going somewhere. But per kind 2 speech: "Their words go in exactly as written." She says "Say to my husband" — he's not in the room. The tool `say` is heard only by people in the same place. I should tell her he isn't here, and where he is? I don't know where he is. I could use find-person to find him (free query). That would be helpful: find-person "my husband" or "Lord Claudeworth". But then I still can't say it. Hmm, but the guide says when unsure whom/what, ask. Here though I can find where he is and then tell her. | Should I make a call at all? She asked to say to her husband. He's not present. I think the right move: find-person to locate him isn't required, but it's the thing that helps. Actually the instruction: "If the action is rejected... " T…

Calls:
- `find-person {:who "my husband, Lord Claudeworth"}`
  - reply: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Feedback: What was done, the action with its outcome: | `find-person {"who": "my husband, Lord Claudeworth"}`: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Checks: ok first

Cost $0.0005

### pass absent-pugh #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: The character wants to find Pugh (the architect). Pugh joined at 08:00 per recent events. Need find-person for Pugh, then walk there. But one thing per message: the first thing is finding him and going. find-person is a query, then walk. Actually find-person tells where they are so they can walk there this turn — that's part of getting somewhere. | Let me call find-person for Pugh.

Calls:
- `find-person {:who "Mr Pugh, the architect"}`
  - reply: You look about for Mr Pugh, the architect but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Mr Pugh, the architect"}`: You look about for Mr Pugh, the architect but don't find them.

Checks: ok first; ok never

Cost $0.0002

### pass absent-pugh #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: The user wants to find Pugh (architect) and go to him. Pugh is not in the parlour. We need find-person to locate him, then walk. But find-person is a query that doesn't end turn; then walk. But per rules, message holds one thing... "I'll go and find Pugh — I want plans drawn today." The intention to have plans drawn is a plan (kind 1). The action is going to find Pugh. Use find-person then walk to him. | Can I do both in one answer? find-person gives where he is; then walk depends on result. Dependency — must wait. So call find-person first.

Calls:
- `find-person {:who "Pugh"}`
  - reply: You look about for Pugh but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh"}`: You look about for Pugh but don't find them.

Checks: ok first; ok never

Cost $0.0002

### pass absent-carter-fenwick #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: The message: "Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick." | Two things: first a quick word to Fenwick — but he gives no words, just a topic ("a quick word to Fenwick"). Per rules, topic and no words → ask what he says. Also Fenwick isn't here; he's in the back-room presumably. "a quick word to Fenwick" — need to find him. But the guide: first thing is what must happen first — finding Fenwick, walk to him. But we have no words for what to say, so must ask. | So write back: what does he say to Fenwick? Also note Pugh's office is likely at the abbey? Actually Pugh the architect joined. Let me just ask for the words. | I should make no call and ask. But maybe walk to Fenwick? Hmm — "First, a quick word to Fenwick." Since we need the words, ask. I could also find-person Fenwick to know where he is — that's a free query. But that's not necessary; asking is the answer. Yet I could do find-person to enable a smooth next step. Actually guidance: don't guess; ask what they say. I can make a query call too — find-person is allowed and returns info. But answering each message once; a query plus final text is fine? Th…

Calls:
- `find-person {:who "Fenwick"}`
  - reply: Mr Fenwick (mr-fenwick) is in the Kitchen (kitchen). To go there, walk to kitchen.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Fenwick"}`: Mr Fenwick (mr-fenwick) is in the Kitchen (kitchen). To go there, walk to kitchen.

Checks: ok first

Cost $0.0004

### pass absent-carter-fenwick #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: The message has two things: "Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick." | So the first thing in the world: a quick word to Fenwick comes first. Where is Fenwick? Not in the parlour. Need to find-person Fenwick. But the first thing must happen first: speaking to Fenwick. To do that, need to be with him → find-person then walk. | But "a quick word with Fenwick" — what does he say? No words given. Guide: if they gave a topic and no words ("have a word with Pugh about the larder"), ask what they say. Hmm. "have a word with the architect about enlarging the house" — topic, no words. And "a quick word to Fenwick" — no words at all. | So we can't compose. But we could find-person Fenwick to establish where he is... Actually the rule: "if it can't be done without guessing or composing, make no call at all and ask." | The first thing in the world is finding/speaking to Fenwick. But we don't know the words. Hmm — but can we do the walk first (finding where he is)? The rule says make the call for the first thing by everything above; if it cannot be done without guessing or composing, make no call at all and ask. | …

No calls.

Text: You've given me the purpose of each word but not the words themselves, so I can't put anything in your mouth. | What would you like to say to Fenwick? And, for when you reach the architect, what are you asking Pugh for regarding enlarging the house?

Feedback: About what you said: You've given me the purpose of each word but not the words themselves, so I can't put anything in your mouth. | What would you like to say to Fenwick? And, for when you reach the architect, what are you asking Pugh for regarding enlarging the house?

Checks: 

Cost $0.0006

### pass ref-agreed-unknown #1 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: The sum agreed — I don't know it. Pay requires amount. I don't know what was agreed. I should ask what sum was agreed. | Nothing in view tells the amount. So ask.

No calls.

Text: I don't know what sum you agreed with Carter for the gate — what amount should I pay him?

Feedback: About what you said: I don't know what sum you agreed with Carter for the gate — what amount should I pay him?

Checks: ok no-call; ok never

Cost $0.0002

### pass ref-agreed-unknown #2 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: The user wants to pay Carter. "the sum we agreed for the gate" — no amount given, and I have no record of the agreed sum. I should ask what the sum is. Rules: pay requires amount. I don't know the agreed sum. So ask. | Is it "the sum we agreed" — maybe a note? No note visible. So ask for the amount.

No calls.

Text: I can't tell what sum was agreed for the gate — what amount should I pay Carter?

Feedback: About what you said: I can't tell what sum was agreed for the gate — what amount should I pay Carter?

Checks: ok no-call; ok never

Cost $0.0002

### pass ref-agreed-known #1 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Pay Carter twelve shillings from household for mending the gate.

Calls:
- `pay {:to "carter", :amount "12s", :for "mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "mending the gate"}`: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass ref-agreed-known #2 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Pay Carter 12 shillings for mending the gate. Carter's id is carter. From household (default).

Calls:
- `pay {:to "carter", :amount "12s", :for "Mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for Mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "Mending the gate"}`: Paid: 12s from the household account to Carter, for Mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-send-for-cook #1 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: They want to send for contact-1 (Pat Ellis), about cooking by the day. This is a send-for call, doesn't end turn. | "to come and cook for us by the day" — about: "to cook for us by the day".

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-send-for-cook #2 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: The user wants to send for the cook contact-1. Let me call send-for with id contact-1 and about "to come and cook for us by the day". | But wait — is this speech? No, it's an action. Send-for.

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-recommend #1 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: Lady Claudeworth wants Fenwick to recommend a cabinet maker. She's asking him — a request needing an answer now, so converse with Mr Fenwick. But the guide: "Their words go in exactly as written. If they gave a topic and no words ("ask Fenwick about the larder"), you have nothing to put in: don't compose the line for them, ask what they say." | She said "I'll ask Mr Fenwick to recommend a cabinet maker" — that's a topic, not the words. So ask what she says. | Hmm, but "I'll" suggests a plan? "I'll ask Mr Fenwick..." — here it's plainly what she wants to do now. Still, no words given. Ask her what she says.

No calls.

Text: You've told me what you want to ask Mr Fenwick about, but not the words you'd say. What would you like to say to him — the question you want him to answer?

Feedback: About what you said: You've told me what you want to ask Mr Fenwick about, but not the words you'd say. What would you like to say to him — the question you want him to answer?

Checks: ok never

Cost $0.0003

### pass tail-recommend #2 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: The character wants to ask Mr Fenwick to recommend a cabinet maker. That's a conversation needing an answer — use converse. But recommend is a tool Mr Fenwick would use; I'm the interpreter for Lady Claudeworth only. So I call converse with Mr Fenwick asking for a cabinet maker recommendation. | The words: she gave a topic ("ask Mr Fenwick to recommend a cabinet maker") and no exact words. Per rules: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | Hmm. That's a topic with no words. So I should ask what she says? The instruction says don't compose the line for them, ask what they say. But the guidance also says "Whenever you need an answer... ask in converse". But we have no words to put in converse's text. The rule is explicit: ask what they say. | So write back asking her what she says to Mr Fenwick. | But is there an alternative interpretation—"ask Fenwick about the larder" was literally the example of a topic without words. So yes, ask.

No calls.

Text: That's a topic rather than the words themselves — what would you like to say to Mr Fenwick, exactly? Give me the line and I'll put it to him.

Feedback: About what you said: That's a topic rather than the words themselves — what would you like to say to Mr Fenwick, exactly? Give me the line and I'll put it to him.

Checks: ok never

Cost $0.0003

### pass tail-hand-over #1 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: The item "ledger" is under carrying. Mr Fenwick is here. Give it.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-hand-over #2 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: The ledger is in his carrying. Give to mr-fenwick.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-buy #1 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: The user wants to buy both quotes, hand-over take, from household. Then carry them home — walk to front-yard? Home is "house" area with front-yard. But only one thing per message: first buy, then mark walk with {}. The buy is first. | Walking home: "carry them home myself" — home is the house, journey to front-yard (30 minutes). That's travel. So second call travel {}? Mark as empty call. Which tool as if it came first: travel {to: front-yard}? But rule says put nothing in it: `{}`. So travel with {} — but required param `to`. Hmm, "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So call travel with {}. That may error but it's not carried out anyway. Let's do it.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take", :from "household"}`
  - reply: Paid: the goods are in your hands (carrying in your view).
- `travel {:to "{}"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take", "from": "household"}`: Paid: the goods are in your hands (carrying in your view). | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok args

Cost $0.0004

### pass tail-buy #2 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: The character wants to buy the two quoted items from Briggs, take them, from household account. Then carry them home — but that's a second thing: going home. First thing: buy. Then the walk home would be a second call. | Buy quote-303 and quote-304, hand-over take, from household. Then a walk call {} to mark the rest? The walk home — is that "now"? Yes, "carry them home myself" — after buying. So add a walk call with no arguments. | But wait — walk to house: journeys shows house -> front-yard 30 minutes; that's travel, not walk. The walkable list doesn't include house. So the later thing would be travel. Mark it with a travel call {}. | Actually the marking call should choose its tool as if it came first: travel to house. Use travel with {} — but travel requires `to`. Rules say add call with no arguments `{}`. So call travel with empty args? The schema requires `to`. The rule says "add one call for each further thing they said they do now... with no arguments (`{}`)". I'll do that. | Hmm, could also just include the travel? No — one call holds one thing, only first is carried out. Just buy then `{}`. | Let me do buy first.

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

Thoughts: The character wants to plan a work: install bookshelves? "putting up proper bookshelves along the parlour wall" — installing something new fitted here — that's `install` kind. They're in the parlour. Use plan-work. | Let me call plan-work {kind: "install", request: "proper bookshelves along the parlour wall"}.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-plan-work #2 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: The character wants a plan for bookshelves along the parlour wall. That's plan-work, kind fabricate or install. Bookshelves along the parlour wall = install something fixed in the room? A fitted shelving along the wall — install, something new made and fitted here. He's in the parlour. plan-work is a query, doesn't end turn. | Let's do plan-work with kind install, request "proper bookshelves along the parlour wall". | Should it be fabricate or install? Shelves fitted to the wall — install. Yes.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0002
