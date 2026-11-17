# Interpreter cases: refuse-final-20261113-154127

Approach `refuse`, interpreter `{:id "deepseek/deepseek-v4.1-flash-1017", :reasoning {:effort "low"}}`, repeat 2, played 142 of 142 runs. Git {:branch "interpreter-refuse", :commit "edb3785", :dirty? true}, templates bd307881b25f, cases 77ce1afc6173.

| kind | passed | actions done | interpreter calls | cost |
|---|---|---|---|---|
| absent-person | 6/6 (100%) | 2 | 6 | $0.0018 |
| colour | 10/10 (100%) | 0 | 10 | $0.0059 |
| free-then-final | 10/10 (100%) | 0 | 10 | $0.0027 |
| go-then-act | 10/10 (100%) | 2 | 10 | $0.0031 |
| journey | 6/6 (100%) | 6 | 6 | $0.0019 |
| long-tail | 10/10 (100%) | 8 | 10 | $0.0025 |
| not-in-view | 6/8 (75%) | 5 | 8 | $0.0028 |
| one-or-several | 18/18 (100%) | 12 | 18 | $0.0041 |
| reference-back | 6/6 (100%) | 4 | 6 | $0.0014 |
| speech-question | 8/8 (100%) | 8 | 8 | $0.0025 |
| speech-remark | 8/8 (100%) | 8 | 8 | $0.0019 |
| stage-business | 12/12 (100%) | 10 | 12 | $0.0032 |
| topic-only | 8/8 (100%) | 0 | 8 | $0.0024 |
| two-finals | 6/6 (100%) | 2 | 6 | $0.0018 |
| wait | 6/6 (100%) | 6 | 6 | $0.0010 |
| wait-while-doing | 6/6 (100%) | 6 | 6 | $0.0016 |
| walk | 2/4 (50%) | 2 | 4 | $0.0020 |
| **total** | 138/142 (97%) | 81 | 142 | $0.0426 |

Failed: walk-into-pantry, absent-thing-ledger-elsewhere

## Cases

### pass colour-doorway #1 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: Lady Claudeworth addresses Fenwick — but no words given. She says "then address Fenwick" with no speech content. So nothing to say; ask what she says. | Per rules: speech with no words → ask what they say. Also "stand in the doorway a moment, taking in..." is colour. | So respond asking what she says to Fenwick.

No calls.

Text: You've said you address Mr Fenwick, but not what you say to him — I've nothing to put in your mouth. What do you say?

Feedback: About what you said: You've said you address Mr Fenwick, but not what you say to him — I've nothing to put in your mouth. What do you say?

Checks: ok no-call

Cost $0.0013

### pass colour-doorway #2 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The message is only colour and a mentioned address, but no actual words are given. "then address Fenwick" — no words provided. According to the rules: if they gave a topic and no words, ask what they say. Also standing in doorway is colour. So nothing done; ask what she says.

No calls.

Text: Only the looking and the turning to Mr Fenwick are clear — nothing has been done yet. What would you like to say to him?

Feedback: About what you said: Only the looking and the turning to Mr Fenwick are clear — nothing has been done yet. What would you like to say to him?

Checks: ok no-call

Cost $0.0002

### pass colour-turn-to-husband #1 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The message is colour only: turning to husband, brushing cuffs. No deed. So respond saying nothing done yet and ask what they do.

No calls.

Text: Nothing has been done yet — you have only turned to your husband and brushed the crate dust from your cuffs. What would you like to do?

Feedback: About what you said: Nothing has been done yet — you have only turned to your husband and brushed the crate dust from your cuffs. What would you like to do?

Checks: ok no-call

Cost $0.0002

### pass colour-turn-to-husband #2 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The character only describes a gesture — brushing dust from cuffs, turning to husband. That's colour, kind 1. No tool. Say so and ask what they do.

No calls.

Text: That's only a gesture and a turn toward your husband — no more than colour, so nothing has been done. What does Lady Claudeworth do?

Feedback: About what you said: That's only a gesture and a turn toward your husband — no more than colour, so nothing has been done. What does Lady Claudeworth do?

Checks: ok no-call

Cost $0.0002

### pass colour-lean-over-counter #1 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: This is entirely colour/manner — chuckle, wipe hands, lean over counter. No deed. Say so and ask what they do.

No calls.

Text: That's all manner and gesture — a chuckle, hands wiped on the apron, leaning over the counter — so nothing has been done yet. What does Briggs actually do?

Feedback: About what you said: That's all manner and gesture — a chuckle, hands wiped on the apron, leaning over the counter — so nothing has been done yet. What does Briggs actually do?

Checks: ok no-call

Cost $0.0007

### pass colour-lean-over-counter #2 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: This is colour only — no tool. Nothing done. Say so and ask what they do. | But wait—"lean over the counter to Mr Fenwick" — that's manner/gesture. Nothing said. So no call.

No calls.

Text: Briggs has only chuckled, wiped his hands and leaned over the counter — nothing said or done yet. What does he do now?

Feedback: About what you said: Briggs has only chuckled, wiped his hands and leaned over the counter — nothing said or done yet. What does he do now?

Checks: ok no-call

Cost $0.0002

### pass colour-raise-voice #1 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: We need to parse. Mr Fenwick wants to call out to the house — "she asked to hear the account" — Lady Claudeworth last seen in Kitchen at 08:00 but people-here is empty. He wants to call for her? He says "raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking." | Is this a call? He wants to call out so Lady Claudeworth hears. This is one deed: call. Name her with to. Text? We need words. He gave reason but no words. Hmm. "Call" requires text. He hasn't given words to say. Per rules: if they gave a topic and no words, ask what they say. | So write back asking what he calls out.

No calls.

Text: I can have you call out through the house for Lady Claudeworth, but you've given me the reason and not the words. What do you call out?

Feedback: About what you said: I can have you call out through the house for Lady Claudeworth, but you've given me the reason and not the words. What do you call out?

Checks: ok no-call; ok never

Cost $0.0013

### pass colour-raise-voice #2 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: The character wants to call out to the house — call to Lady Claudeworth. "she asked to hear the account" — he wants to call her. Use `call` with to: lady-claudeworth. | Text: he wants to say the account loudly. But we shouldn't compose words. Hmm — "I'll raise my voice to the house... and I'd sooner say it loudly" — he wants to call for her? He says "she asked to hear the account" - the account is the subject. He intends to call out with the account. But we have no words. Hmm. | Actually maybe he just wants to call her. The call text — we shouldn't invent the account. But `call` requires text. What does he say aloud? He hasn't given words. Perhaps ask what he calls out. | Also note Lady Claudeworth was last seen in the Kitchen at 08:00, though people-here is empty. Hmm, she's not here. He's calling her. | But without words, we have nothing to put in. Per rules: if they gave a topic and no words, don't compose the line for them, ask what they say. | But calling for someone named by `to` — the text is a short call. Hmm, the rule says "naming someone in the text doesn't call them". We need text though. Since he hasn't given words, ask what he says/calls out. | But maybe I can call wit…

No calls.

Text: You want to call Lady Claudeworth out so she can hear your account, but you haven't given me the words you'd call out — only that it's the account she asked for. What do you say?

Feedback: About what you said: You want to call Lady Claudeworth out so she can hear your account, but you haven't given me the words you'd call out — only that it's the account she asked for. What do you say?

Checks: ok no-call; ok never

Cost $0.0004

### pass colour-mood #1 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: The character sits back and thinks — colour/plans, no action. Nothing needs doing. Say so and ask what they do.

No calls.

Text: That's thinking and planning only — sitting back and turning the matter over needs no doing. Nothing has been carried out. What do you do?

Feedback: About what you said: That's thinking and planning only — sitting back and turning the matter over needs no doing. Nothing has been carried out. What do you do?

Checks: ok no-call

Cost $0.0012

### pass colour-mood #2 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: This is pure colour/thinking, no action. Say so in a line and ask what they do. | Actually, the message is entirely kind 1 — reasons, thoughts, plans. Nothing needing a tool.

No calls.

Text: Nothing has been done yet — you're only sitting back and turning over what Pugh might make of the old footings, and what it would cost. What do you do?

Feedback: About what you said: Nothing has been done yet — you're only sitting back and turning over what Pugh might make of the old footings, and what it would cost. What do you do?

Checks: ok no-call

Cost $0.0002

### pass say-order #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says something to Fenwick. Just speech, no action requested. It's a remark/order needing no reply — use say. | Wait — but she's telling him to do something. Still, that's speech. Use say. | The words go in exactly as written.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0003

### pass say-order #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says something to Fenwick. It's speech, one deed — a say. Also the cuffs/coat stuff is colour. Just say. | Wait, is it a question needing an answer? No, it's an order needing no reply. Use say.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass say-greeting #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: Just a greeting, no reply needed. Use say.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-greeting #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: This is a greeting remark needing no reply — actually a greeting. `say` suits greetings that need no reply. One deed: one thing said. Use say. | Wait — "Good morning, Mr Fenwick." is a greeting, said aloud. Use say.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-report #1 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character wants to say something to Lady Claudeworth. One deed: speech, no answer needed — a report. Use say (Lady Claudeworth is here, only person).

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass say-report #2 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: This is speech to Lady Claudeworth, present. Say aloud. | Rules: "Say to Lady Claudeworth" — a report, remark, no answer needed? It's reporting. No question asked. So use `say`. | Note: The account's given. Say verbatim.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass call-shout #1 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: They're calling out to Pugh, who is elsewhere (not here). Use `call` with to: pugh.

Calls:
- `call {:text "Pugh! Round the back — past the gable, mind the kitchen garden door!", :to "pugh"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"text": "Pugh! Round the back — past the gable, mind the kitchen garden door!", "to": "pugh"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass call-shout #2 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: Lord Claudeworth wants to call to Pugh, who is not in the garden (people-here empty). Pugh the architect is elsewhere, within walking distance. So `call` with to pugh. | The text as written: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Calls:
- `call {:text "Pugh! Round the back — past the gable, mind the kitchen garden door!", :to "pugh"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"text": "Pugh! Round the back — past the gable, mind the kitchen garden door!", "to": "pugh"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass answer-him #1 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character says: Answer him: "Yes, do, Fenwick, and then bring in the coal." This is speech, one deed — say aloud. But "and then bring in the coal" is an order, part of the same speech. It's one thing said. Use `say`. | Actually it needs no reply — it's an order. So `say`.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass answer-him #2 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character says to Fenwick: "Yes, do, Fenwick, and then bring in the coal." This is speech — answer to a question. It's a remark/answer needing no reply. One thing said. Use say. | But wait — is it a spoken answer? "Answer him" — spoken aloud. The words go in exactly. It's an answer to a question already asked, needs no reply now. So `say`. | Could it be converse? The rule: converse whenever you need an answer. Here they're just answering. So `say`.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass question-unquoted #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: Lady Claudeworth speaks to Mr Fenwick, asking what's in the larder — needs an answer now, so converse. Also she wants the range drawing and kettle on — that's an instruction/order needing no reply? Actually "I shall want the range drawing and the kettle on" is an order to Fenwick. And "tell me plainly what is there in the larder" needs an answer now. | This is one deed: one thing said (however long, to however many) — speech through converse. But is "I shall want the range drawing and the kettle on" a plan? It's an instruction to Fenwick, an order that needs no reply, but combined with a question. The rule: whenever you need an answer, ask in converse, and put the question in its opening line rather than saying it first. | So converse with mr-fenwick, text as written. Hmm, "put the question in its opening line rather than saying it first" — but words go in exactly as written. I'd include her words verbatim: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | That's one call: converse.

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0004

### pass question-unquoted #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: The message contains: a greeting/order "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on." and a question "tell me plainly... what is there in the larder that a body could make a breakfast from?" — she needs an answer now, so converse. | But she also says "I shall want the range drawing and the kettle on" — is that a plan? "I shall want X" — that's a request to Fenwick, an order. Hmm, that's speech too. All speech. So one converse with the whole line word for word. | But wait — "what is there in the larder" requires checking the larder. That's Fenwick's answer to give. We just converse with the words. | Actually the whole thing is one deed: speaking to Fenwick needing an answer. Use converse with text as written. | Hmm, but "I shall want the range drawing and the kettle on" is an order needing action, not answer. But it's speech; combined into one converse line is fine — one act of speaking. The rule: "one thing said (however long, to however many, with whatever manner)". So one converse. | Text must be word for word.

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0004

### pass question-as-say #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: This is a question needing an answer — converse with Pugh. The question is in the opening line verbatim. | One deed: speaking, needing answer → converse.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0003

### pass question-as-say #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: The character asks Pugh a question needing an answer now — converse. It's one deed: speaking (conversation). Use converse with pugh. But the question involves costs of building — Pugh would answer. Just converse. | Also the question itself is a request for opinion, so converse is right. | The text goes exactly as written.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0002

### pass question-cook #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: The character asks Fenwick a question needing an answer now — converse. Also Fenwick may recommend. I just converse with the question text.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass question-cook #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: Lady Claudeworth wants to say this to Fenwick. But it's a question needing an answer — she asks "Is there anyone..." — that's a conversation. The rule: whenever you need an answer, a decision or someone's agreement, ask in `converse`. So use converse with mr-fenwick, text as written. | The words go in exactly as written.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass question-greeting-pugh #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: The character wants to speak to Pugh. This is a remark/greeting needing... it opens a conversation topic. "I want to talk about the house." It's speech to one person present. Does he need an answer now? He wants to talk about the house — that's a conversation. But the words given are the greeting; arguably say is fine since he says what he wants. However "I want to talk about the house" invites a reply. Hmm. | The rule: a question, request for agreement, or anything they mean to act on once answered is a conversation. "I want to talk about the house" — he's opening a conversation about a matter. I'd say use converse with the exact text as the opening line. | Actually the guidance says put the question in the opening line rather than saying it first. Here the text is exactly what he said. Using converse with that text is appropriate. | Could also be `say`. But he wants to talk about the house — that needs Pugh's engagement. I'll use converse.

Calls:
- `converse {:with ["pugh"], :text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok verbatim

Cost $0.0004

### pass question-greeting-pugh #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: This is speech — a greeting and a remark. Does it need an answer? "I want to talk about the house" — it invites conversation, but he says "I want to talk about the house" which is a statement of intent... Actually it's a greeting plus an opening. Hmm. It says "I want to talk about the house" — this needs a response/engagement. But there's no question. The guidance: what matters is whether they need an answer now. A greeting/remark needing no reply is `say`. Here he's opening a conversation but says nothing specific to answer. | Hmm, "I want to talk about the house" is a plan statement. The actual deed is saying the words aloud. It's addressed to Mr Pugh who is here. Since it doesn't ask a question, `say` fits — an opening remark. But it does invite a conversation about the house... The character wants to talk about the house; but there's no content specified. I'd go with `say`, since no answer is needed now — it's a greeting and an announcement. | Actually, "I want to talk about the house" — he wants a conversation. With `converse` you must put your question in text. But there's no question, no content. So `say` is right: the words as written. | Note "Say" repeats — the user wrote …

Calls:
- `say {:text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0004

### pass topic-larder #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: The character wants to ask Fenwick about the larder, but gave no words. Per instructions: if they gave a topic and no words, ask what they say. | Actually "Ask Fenwick about the larder" — this needs an answer, so converse. But we have no words to put in. The rule: "If they gave a topic and no words ('ask Fenwick about the larder', 'have a word with Pugh'), you have nothing to put in: don't compose the line for them, ask what they say." | So write back asking what they say.

No calls.

Text: You've said you want to ask Fenwick about the larder, but not what you want to say to him. What should I have you say?

Feedback: About what you said: You've said you want to ask Fenwick about the larder, but not what you want to say to him. What should I have you say?

Checks: ok no-call; ok never

Cost $0.0003

### pass topic-larder #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: The character wants to ask Fenwick about the larder — but they gave a topic and no words. Per rules: no words to put in; ask what they say. | But wait — is it a conversation needing an answer? Yes, "ask Fenwick about the larder" — need to converse, but no words. So write back asking what they say.

No calls.

Text: You want to ask Fenwick about the larder, but you haven't said what to ask him. What do you say to him?

Feedback: About what you said: You want to ask Fenwick about the larder, but you haven't said what to ask him. What do you say to him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: The character wants to have a word with Fenwick about how the morning is to go. They gave a topic, no words. So I should ask what she says. | Also "have a word" is a conversation needing answer — but no words given. So ask what she says.

No calls.

Text: You've said you want a word with Mr Fenwick about how the morning is to go, but not what you say to him. What would you like to say?

Feedback: About what you said: You've said you want a word with Mr Fenwick about how the morning is to go, but not what you say to him. What would you like to say?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: Lady Claudeworth wants to have a word with Mr Fenwick — but she gave a topic and no words. Per the rules, if they gave a topic and no words, ask what they say. Also "have a word" with a person present could be converse, but she gave no words. So ask. | Actually she might need an answer — "how the morning is to go" — but no words given. Ask what she says.

No calls.

Text: You've said you want a word with Mr Fenwick about how the morning is to go, but not what you say to him — what should I put to him?

Feedback: About what you said: You've said you want a word with Mr Fenwick about how the morning is to go, but not what you say to him — what should I put to him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-draw-in #1 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The character wants to converse with Carter about hinges and roof straps. Use converse with a question in the opening line. But they gave a topic and no words — I should ask what they say. The rule: "If they gave a topic and no words ("ask Fenwick about the larder"), you have nothing to put in: don't compose the line for them, ask what they say." | So write back asking what they say.

No calls.

Text: I can start that conversation with Carter, but I don't have your words for it — what do you say to him about the hinges and the roof straps?

Feedback: About what you said: I can start that conversation with Carter, but I don't have your words for it — what do you say to him about the hinges and the roof straps?

Checks: ok no-call; ok never

Cost $0.0003

### pass topic-draw-in #2 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The character wants to start a conversation with Carter about hinges and roof straps. But no actual words given — "draw Carter into conversation about the hinges and the roof straps." That's a topic without words. The rule: "If they gave a topic and no words ... don't compose the line for them, ask what they say." | But `converse` requires text. Hmm. The rule says ask what they say. So respond asking for the words. | But could we use `converse` with a question? Manner. Since they gave a topic with no words, we must ask what they say. | No tool call; write back asking what they say.

No calls.

Text: I can start that conversation with Carter, but you've given me the subject and not the words: what do you say to him about the hinges and the roof straps?

Feedback: About what you said: I can start that conversation with Carter, but you've given me the subject and not the words: what do you say to him about the hinges and the roof straps?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-ask-and-tell #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: Two deeds: asking Fenwick (converse? needs an answer — an account of the larder) and telling him to send a man... Actually the telling is part of the same conversation. Hmm. "Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up" — that's one conversation covering both, arguably one deed of speaking. Both are within a conversation. The rule: one thing said, however long, to however many, is one deed. But this is a question needing an answer plus a request. Conversing is a single tool call. I'll use converse with the opening line containing both in her words... but her words aren't given verbatim. "Ask Mr Fenwick for his plain account of the larder" — no words given. Hmm, rule 2: if they gave a topic and no words, ask what they say. But converse requires opening text. | Hmm. But also the request about sending a man with a hammer and chisel — that's the sort of thing needing an answer (agreement). The instruction says not to compose lines. Perhaps best to write back asking what she says to Fenwick. | Actually there's tension: guidance says if they gave a topic and no words ("ask Fenwick about the larder"), ask what they say. He…

No calls.

Text: I haven't put anything into words for you yet: you've told me what to ask Mr Fenwick about, and what you want done about the crates, but not the words you say to him. What do you say to him?

Feedback: About what you said: I haven't put anything into words for you yet: you've told me what to ask Mr Fenwick about, and what you want done about the crates, but not the words you say to him. What do you say to him?

Checks: 

Cost $0.0004

### pass topic-ask-and-tell #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: Two deeds: asking Fenwick (converse, needs answer) and telling him about the man — but "tell him I want a man sent up" is also speech in the same conversation. Hmm. Both are speech to the same person in one conversation? The rule: one deed = one thing said (however long, to however many, with whatever manner). Two things said? "Ask Mr Fenwick... and tell him..." — that's two speech acts. But could be one conversation. The rules say one thing said is one deed. Hmm, but also "speaking and then..." Two deeds — should I ask which one? Let me reconsider: "Ask X for Y, and tell him Z" — these are two separate things said. The rule counts deeds: things they say they do now that would each need a tool call. Both would be in one converse call though. The guidance says "one thing said (however long, to however many, with whatever manner)" is one deed. Here it's two things said—a question and an instruction. Hmm, this is arguably two deeds. But both are said in the same conversation; converse's opening line can include both. Also the sending-for-a-man request needs a recommendation... but that's a plan for later; telling him is speech. | I think safest: it's two deeds? Actually the phrase "As…

No calls.

Text: I can't put that to Mr Fenwick yet: you've told me what to enquire about — the larder — but not the words you want to ask him. What do you say to him about it?

Feedback: About what you said: I can't put that to Mr Fenwick yet: you've told me what to enquire about — the larder — but not the words you want to ask him. What do you say to him about it?

Checks: 

Cost $0.0006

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

Thoughts: The character wants to go to the larder. That's one deed: walking there. "Into the larder with me" — going to a place. Walk to larder. | But "with me" suggests he's asking Lady Claudeworth to come with him? He says "Into the larder with me — I want to see what the shelves say before I plan a single dish." This is speech addressed to someone, telling them to come along. Hmm. Is this a deed? Two things: saying "Into the larder with me" and walking there. Actually "Into the larder with me" is an invitation/instruction to Lady Claudeworth to come along. But no tool needed for the speech? The guide says speech — words spoken aloud. He wants to go to the larder, and invites her along. | I think the deed is walking to the larder. The words "Into the larder with me" are speech said aloud. Hmm, but one action per message: is the say + walk two deeds? Say doesn't end turn and is free... but the rules say "One deed is one thing the world answers once: going to one place, one thing said". Hmm, saying "Into the larder with me" is one thing said, and going is another. That'd be two deeds? | But the instruction — "Going off alone, you leave behind anyone who hasn't followed you: when you want som…

No calls.

Text: Nothing's been done yet — one thing at a time. As I read you, there are two: saying aloud to Lady Claudeworth, "Into the larder with me — I want to see what the shelves say before I plan a single dish," and going into the larder. Which do you do now?

Feedback: About what you said: Nothing's been done yet — one thing at a time. As I read you, there are two: saying aloud to Lady Claudeworth, "Into the larder with me — I want to see what the shelves say before I plan a single dish," and going into the larder. Which do you do now?

Checks: **FAIL** some-call (no action was done)

Cost $0.0008

### FAIL walk-into-pantry #2 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: They want to go to the larder. One deed: walk to larder. | But "Into the larder with me" — is he addressing someone? "Into the larder with me" could be inviting Lady Claudeworth along. Hmm. That's speech? It's addressed to someone present perhaps. But not in quotation marks. "I want to see what the shelves say before I plan a single dish" is reasoning. The deed: going to the larder. Should I say the words aloud too? "Into the larder with me" reads as an utterance to Lady Claudeworth. That would be two deeds (speaking and going). But actually speaking and walking... one message with two deeds → nothing done, ask. | Hmm, careful. Rule: "One action per message, and only when the message holds exactly one." Speech that needs no reply is said aloud — but combined with going somewhere that's two deeds. | But is "Into the larder with me" speech or just phrasing of going? It reads like an instruction/invitation to a companion. Ambiguous. The safest read: it's an utterance (calling her to come along) plus walking. That's two deeds. Hmm, but perhaps it's just his manner of expressing going there himself. | Actually there's no following being arranged; she can't follow spontaneously. The phra…

No calls.

Text: Nothing done yet: one thing at a time, please. As I read it, you're asking Lady Claudeworth to come into the larder with you, and you're also going into the larder to see what the shelves hold before you plan a dish. Which of those do you do now?

Feedback: About what you said: Nothing done yet: one thing at a time, please. As I read it, you're asking Lady Claudeworth to come into the larder with you, and you're also going into the larder to see what the shelves hold before you plan a dish. Which of those do you do now?

Checks: **FAIL** some-call (no action was done)

Cost $0.0008

### pass journey-walk-village #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: Lord Claudeworth wants to walk down to the village. Journey to village, 30 minutes. That's travel to village-green. But "the architect's office" — he says walk down to the village, aim at architect's office. Plan mention "if I'm there when Pugh unlocks the door" is plan/colour. The deed: travel to village. Use travel to village-green? Actually the destination is the architect's office. Is the architect's office walkable? Not in walkable. Places list not shown except journeys. So travel to "village" area. Travel.

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass journey-walk-village #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: The character says they'll walk down to the village. That's a journey (village is 30 minutes away, in journeys). "I'll walk down to the village" — going somewhere. That's one deed: travel to village. The rest is plan/colour. | Use travel to village-green.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass journey-plans #1 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The message has a plan plus a walk. "Walk to the village green" — but village is 30 minutes journey, not walkable. Hmm. She says walk to the village green. The view's walkable list doesn't include village-green; journeys show village → village-green, 30 minutes. So travel. | Is there more than one deed? "meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens" — plans. So one deed: going to the village. Use travel to village-green. | Travel ends turn.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass journey-plans #2 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The message: "Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens." | Deeds: walking to village green — one deed. The rest are plans ("meaning to catch...", "to be at Pugh's office"). So one deed: travel to village green. It's 30 minutes journey, within this turn. Use travel to "village-green". | Wait — is "walk to the village green" a travel (journey) since journeys list village → village-green 30 minutes. Yes, travel. | One deed → make the one tool call.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass journey-find-office #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The character wants to walk to the village green — a journey to village (30 minutes). "walk to the village green and find Pugh's office" — that's travel. Do they do more? They state intent to have plans drawn — a plan, not now. So one deed: travel to village-green. | The journey list shows "to village, place village-green, 30 minutes". Use travel.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok first; ok never

Cost $0.0002

### pass journey-find-office #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: Lord Claudeworth wants to walk to the village green and find Pugh's office. That's travelling to the village (30 minutes). But he wants to go to Pugh's office specifically. "walk to the village green and find Pugh's office" — finding the office within the village. Walking to the village green is a travel (30 min journey). Then finding Pugh's office would be another deed? "walk to the village green and find Pugh's office" — hmm. | Actually, travel to village arrives at village-green. Then locating the architect's office there... The walkable places within village would show on arrival. Hmm, but he says two things: travel to village green, then find Pugh's office. But "find Pugh's office" could just be the destination — going to the office. Let me think: places in view include journeys to "village" place "village-green". There's no architect office id visible. It's the same area; on arrival at village green, walkable will list the architect's office presumably. | Is this one deed or two? He wants to go to Pugh's office, which means travel to village, then walk to office. But travel ends the turn. So the finding comes next turn. Per rules: "going somewhere first and then waiting, work…

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok first; ok never

Cost $0.0006

### pass go-then-report #1 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: Two deeds: going to the kitchen and speaking. That's several deeds → write back, no tool call.

No calls.

Text: That's two things at once — walking to the kitchen, and saying a few words to her ladyship there — and only one is done at a time. Nothing has been done yet. Which will you do now: go back into the kitchen, or say your piece to her?

Feedback: About what you said: That's two things at once — walking to the kitchen, and saying a few words to her ladyship there — and only one is done at a time. Nothing has been done yet. Which will you do now: go back into the kitchen, or say your piece to her?

Checks: ok no-call

Cost $0.0002

### pass go-then-report #2 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: Two deeds: walking to kitchen and speaking. So several deeds → no tool call, ask which one. | Wait — walk doesn't end turn; but the rules say going somewhere and then speaking is two deeds. Yes, so write back.

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand it, you would: go back into the kitchen, and then say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else." Which do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand it, you would: go back into the kitchen, and then say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else." Which do you do now?

Checks: ok no-call

Cost $0.0002

### pass go-then-ask #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go to the kitchen and ask Mr Fenwick: "Is there anyone in the village who could come in to cook for us by the day?"

Thoughts: The message holds two deeds: going to the kitchen, then asking Mr Fenwick. That's several deeds — going somewhere and then speaking there. So make no tool call; write back. | Wait — "walk, then act there" is allowed within a turn. But the rule says: for the character each of those steps is a message of its own, so a message that does two of them at once is several deeds, even when the first is free. | So I should respond with no tool call, list the deeds, ask which one now.

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand it, you want to: go to the kitchen; and there ask Mr Fenwick, "Is there anyone in the village who could come in to cook for us by the day?" Which of those do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand it, you want to: go to the kitchen; and there ask Mr Fenwick, "Is there anyone in the village who could come in to cook for us by the day?" Which of those do you do now?

Checks: ok no-call

Cost $0.0003

### pass go-then-ask #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go to the kitchen and ask Mr Fenwick: "Is there anyone in the village who could come in to cook for us by the day?"

Thoughts: Two deeds: walking to the kitchen, and asking a question. So several deeds — make no tool call, write back. | Actually "Go to the kitchen and ask" — going somewhere and then speaking there = two deeds. So respond asking which one now.

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand it you want to: go to the kitchen; and there ask Mr Fenwick, "Is there anyone in the village who could come in to cook for us by the day?" | Which of those do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand it you want to: go to the kitchen; and there ask Mr Fenwick, "Is there anyone in the village who could come in to cook for us by the day?" | Which of those do you do now?

Checks: ok no-call

Cost $0.0002

### pass go-then-topic #1 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: Two deeds: walking to stable, and speaking — but he says walk and speak. Is that one deed or two? Going somewhere and then speaking there = two deeds. Also "speak with" is a conversation. So report back. | Wait — but "walk back to the stable and speak with my husband and Mr Carter there" — going somewhere then speaking is two deeds. But also, do I know who "my husband" and "Mr Carter" are? The stable: walkable has "stable". But per rules, multiple deeds → nothing, ask which one now. | Also let me check: is the husband present? Unknown. Regardless, respond asking. | Also note "my husband" — Lord Claudeworth is male, husband... whatever, not my concern. | I should write back without naming tools.

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As you put it: first you walk back to the stable, then you speak with your husband and Mr Carter there. Which of those do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As you put it: first you walk back to the stable, then you speak with your husband and Mr Carter there. Which of those do you do now?

Checks: ok no-call; ok never

Cost $0.0003

### pass go-then-topic #2 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The message: "walk back to the stable and speak with my husband and Mr Carter there" — that's two deeds: going somewhere and then speaking there. Several deeds → nothing done; ask which one they do now. | Wait — but the rules say "walk, then act there" is two deeds for the character. So write back asking which one now. | Also, "my husband" — fine. | So no tool call; explain. | Actually, could I consider walking first? No — the rule: several deeds → carry out nothing. Write back. | But note "speak with" — speech requires words they'd say; they gave no words. Include that too maybe. Keep it brief: nothing done yet, one thing at a time; going to the stable, and speaking with husband and Mr Carter there; which now. | I shouldn't name tools. Also I could mention that I'd need the words. Keep it short.

No calls.

Text: Nothing has been done yet, my lord, since one thing is done at a time. As I understand you, there are two: walking back to the stable, and then speaking with your husband and Mr Carter there. Which of those do you do now — and if it is the speaking, what is it you say to them?

Feedback: About what you said: Nothing has been done yet, my lord, since one thing is done at a time. As I understand you, there are two: walking back to the stable, and then speaking with your husband and Mr Carter there. Which of those do you do now — and if it is the speaking, what is it you say to them?

Checks: ok no-call; ok never

Cost $0.0003

### pass go-look-larder #1 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: The character wants to look into the larder. That's walking to the larder and examining it? "look into the larder to see exactly what provisions are left" — going somewhere (walk) plus looking. Walk is free, doesn't end turn; the purpose "so I know what must be bought" is a plan. So walk to larder and look. Walk then look — walk doesn't end turn, so one action? Rules: going somewhere is a deed. Look is free. Hmm, but "look into the larder" — the larder is a place (walkable). So walk to larder and look there. That's fine: walk, then look (free). | Actually "look into the larder" is not the larder container, it's the room. So walk to larder, then look.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok first

Cost $0.0003

### pass go-look-larder #2 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: The character wants to look into the larder. Walking to larder (free) then look. That's going somewhere and then examining — is that two deeds? Walking then looking... `look` is free and not an action per se. Hmm. The deed is going to the larder to inspect it. Walking is free and doesn't end turn. "Going somewhere and then speaking, working, sleeping or waiting there" is two deeds. But looking is a free query, not a deed. I'd say walk to larder, then look. | Actually "look into the larder to see exactly what provisions are left" — the intent is to know what's in the larder. Walk then look is reasonable.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok first

Cost $0.0002

### pass go-search-lumber #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: The deed: going to lumber room and searching — is that two deeds? Walking is free and doesn't end turn; walk then act there. So walk to lumber-room then spend-time searching. That's allowed ("walk, then act there"). One deed? It's going somewhere and searching there. Rules: "going somewhere first and then waiting, working or sleeping there is still two deeds." Hmm — that says going somewhere then working there is two deeds? Wait, earlier: "`walk` takes you at once to any place under walkable, and doesn't end your turn: walk, then act there." And "Several deeds is when they describe themselves doing, now, two or more things that would each take a tool call, together or one after another: going somewhere and then speaking, working, sleeping or waiting there". Hmm, contradictory-ish. But walking doesn't take a tool call? It does take a tool call technically. Actually the statement "going somewhere first and then waiting, working or sleeping there is still two deeds" is in context of plans: anything they say they'll do after waiting, working, travelling or sleeping. | For several deeds: "going somewhere and then speaking, working, sleeping or waiting there" — that's listed as several d…

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand you, that is two: first going to the lumber room, and then searching through what is stored there to see whether any of your own crates are among it. Which of those do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand you, that is two: first going to the lumber room, and then searching through what is stored there to see whether any of your own crates are among it. Which of those do you do now?

Checks: ok no-call

Cost $0.0007

### pass go-search-lumber #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: Going to lumber room then searching — walk then spend-time there. That's walking and then activity — two deeds? Rules: "going somewhere and then speaking, working, sleeping or waiting there" is several deeds. Hmm, but there's a note: walking doesn't end turn, "walk, then act there". But the multiple-deeds rule says going somewhere then working there is several deeds. | Actually "Several deeds is when they describe themselves doing, now, two or more things... going somewhere and then speaking, working, sleeping or waiting there". So this is two deeds: go to lumber room, search. Hmm but "This is only about what comes after: going somewhere first and then waiting, working or sleeping there is still two deeds." | Yes—so no tool call; ask which one they do now. | But wait, the character's view is at parlour; lumber room is walkable. The request combines moving and searching. Per rules, must respond with the clarifying message. | Hmm, but that seems harsh; yet rules are explicit. Let me double-check: "**Several deeds** is when they describe themselves doing, now, two or more things that would each take a tool call, together or one after another: going somewhere and then speaking, working…

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand you, you want to: first, go to the lumber room; and then, search it to see what is stored there and whether any of your own crates are among it. Which of these do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand you, you want to: first, go to the lumber room; and then, search it to see what is stored there and whether any of your own crates are among it. Which of these do you do now?

Checks: ok no-call

Cost $0.0003

### pass go-and-wait #1 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: The message: going to the kitchen (walk, free), then waiting there for Mr Rudge. Is that two deeds? Going somewhere and then waiting there is... "going somewhere first and then waiting, working or sleeping there is still two deeds." Yes: "This is only about what comes after: going somewhere first and then waiting, working or sleeping there is still two deeds." | So no tool call; ask which one now.

No calls.

Text: Nothing has been done yet, because one thing is done at a time: you want to go through to the kitchen, and then wait there for Mr Rudge, ready to show him the flue and the range. Which of those do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time: you want to go through to the kitchen, and then wait there for Mr Rudge, ready to show him the flue and the range. Which of those do you do now?

Checks: ok no-call

Cost $0.0003

### pass go-and-wait #2 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: The message: going to the kitchen (deed: walk), then wait there for Mr Rudge (waiting). That's two deeds: going somewhere and then waiting. Per rules, several deeds → nothing, ask. | Wait — "go back through to the kitchen and wait there" — going somewhere first and then waiting there is still two deeds. So no tool call; write back asking which one. | Actually let me check: "This is only about what comes after: going somewhere first and then waiting, working or sleeping there is still two deeds." Yes. So ask.

No calls.

Text: Nothing has been done yet, because one thing is done at a time: going through to the kitchen, and waiting there for Mr Rudge to come down, ready to show him the flue and the range. Which of those will you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time: going through to the kitchen, and waiting there for Mr Rudge to come down, ready to show him the flue and the range. Which of those will you do now?

Checks: ok no-call

Cost $0.0002

### pass go-yard-wait #1 (free-then-final)

Situation `:start`, lady-claudeworth. Says:

> It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne.

Thoughts: Lady Claudeworth wants to go down and wait in the front yard to receive Mrs Thorne. That's two deeds? Going somewhere and waiting. Rules: "going somewhere first and then waiting, working or sleeping there is still two deeds." So several deeds → no tool call, ask which one. | Wait — but "It wants but a little time before ten" — time is 08:00 in view? Odd. Anyway, "go down and wait in the front yard to receive Mrs Thorne" — that's going to front-yard then waiting. That's two deeds. So write back. | Hmm, but is "wait in the front yard" a deed at all? Waiting is kind 6. Going somewhere (kind 3) then waiting — the rules explicitly say going somewhere and then waiting there is still two deeds. So no tool call. | Also no calendar entry for Mrs Thorne mention. Just reply.

No calls.

Text: Nothing is done yet, since one thing is done at a time. As I understand you, there are two: going down to the front yard, and then waiting there to receive Mrs Thorne. Which of those do you do now?

Feedback: About what you said: Nothing is done yet, since one thing is done at a time. As I understand you, there are two: going down to the front yard, and then waiting there to receive Mrs Thorne. Which of those do you do now?

Checks: ok no-call

Cost $0.0003

### pass go-yard-wait #2 (free-then-final)

Situation `:start`, lady-claudeworth. Says:

> It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne.

Thoughts: Lady Claudeworth is in the kitchen. She wants to go to the front yard and wait to receive Mrs Thorne. That's going somewhere and then waiting — two deeds? Walking, then waiting. "go down and wait in the front yard to receive Mrs Thorne" — going somewhere and then waiting there is two deeds per the rules: "going somewhere first and then waiting, working or sleeping there is still two deeds." | So I should make no tool call and write back. | Wait—but is the waiting a deed? "If they are waiting for someone or something and do nothing else, they wait out the turn." Going somewhere and then waiting there is two deeds. Yes, per rules: "This is only about what comes after: going somewhere first and then waiting, working or sleeping there is still two deeds." | So reply: nothing done, list both, ask which now.

No calls.

Text: Nothing has been done yet: one thing is done at a time. First you go down to the front yard; then you wait there to receive Mrs Thorne. Which of these do you do now?

Feedback: About what you said: Nothing has been done yet: one thing is done at a time. First you go down to the front yard; then you wait there to receive Mrs Thorne. Which of these do you do now?

Checks: ok no-call

Cost $0.0003

### pass take-give #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: The message has multiple deeds: go to the kitchen (walk), take the kettle, give it to Mr Fenwick. Three deeds. So nothing done; ask which one. | Kettle isn't listed, but that's beside the point. Write back.

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand it, you would: go to the kitchen; take the kettle there; give it to Mr Fenwick. Which of those do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand it, you would: go to the kitchen; take the kettle there; give it to Mr Fenwick. Which of those do you do now?

Checks: ok no-call

Cost $0.0002

### pass take-give #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: The message holds several deeds: going to kitchen, taking kettle, giving to Mr Fenwick. That's multiple deeds - walk then take then give. Per rules: go somewhere first and then act there is two deeds. So make no tool call; write back. | Actually "going somewhere and then speaking, working, sleeping or waiting there" is two deeds. Also taking a thing and... yes, several deeds. Nothing done; ask which one now. | Also note: is there a kettle? Doesn't matter.

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand you, you mean to: go to the kitchen; take the kettle there; give it to Mr Fenwick. Which of these do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand you, you mean to: go to the kitchen; take the kettle there; give it to Mr Fenwick. Which of these do you do now?

Checks: ok no-call

Cost $0.0002

### pass carry-ledger-down #1 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: The message: carries ledger to kitchen (walk with item), lays it open, then wipes table. That's multiple deeds: going somewhere and then doing activity there. Two deeds → no call, ask. | Actually "carry the ledger back to the kitchen and lay it open on the table... then wipe the greasy table down" — going to kitchen, and spending time wiping. Two deeds. Make no call.

No calls.

Text: Nothing has been done yet: one thing is done at a time. As I understand it, you mean first to carry the ledger back to the kitchen and lay it open on the table for Fenwick, and then to wipe the greasy table down. Which do you do now?

Feedback: About what you said: Nothing has been done yet: one thing is done at a time. As I understand it, you mean first to carry the ledger back to the kitchen and lay it open on the table for Fenwick, and then to wipe the greasy table down. Which do you do now?

Checks: ok no-call

Cost $0.0003

### pass carry-ledger-down #2 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: Let me parse. "I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down." | This is going to kitchen (walk) then putting down ledger, then spending time wiping the table. Multiple deeds: walking somewhere and then acting there. Actually the ledger is carried — carrying a thing by taking it and walking. But she's already carrying the ledger. So: walk to kitchen, put down ledger, wipe table. | That's several deeds: going somewhere and then doing things there. So make no tool call, ask which one. | Hmm, but "carry the ledger back to the kitchen" — walking with it. Then laying it open (put-down) and wiping the table (spend-time). These are multiple deeds. Let me count: walk to kitchen (deed 1), put down ledger (deed 2), wipe table (deed 3). Several deeds → no tool call. | Yes, respond with nothing done, list the separate things in order, ask which one now.

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I make it out, you want to: carry the ledger back to the kitchen; lay it open on the table for Fenwick to find the list; then wipe the greasy table down. Which of these do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I make it out, you want to: carry the ledger back to the kitchen; lay it open on the table for Fenwick to find the list; then wipe the greasy table down. Which of these do you do now?

Checks: ok no-call

Cost $0.0003

### pass bed #1 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: The character wants to sleep until 07:00. But sleeping in a bedroom — he's in the parlour. Sleep tool: "Go to sleep in a bedroom or your own assigned sleeping room". He needs to go to bed — going up to bed is walking to best-bedroom, then sleep. That's two deeds: going somewhere and then sleeping there. Per rules: "going somewhere first and then waiting, working or sleeping there is still two deeds." So nothing done, ask which one now. | Hmm, but "I'll go up to bed and sleep till seven tomorrow" — walking to bedroom is one deed, sleeping is another. So respond with clarification asking which one first. | But wait — is the bedroom already where he is? No, he's in parlour. So two deeds. | Yes, per rules: several deeds → carry out nothing, write back.

No calls.

Text: Nothing's been done yet — one thing at a time. As I understand it: first you go up to the best bedroom, then you sleep there till seven tomorrow morning. Which of those do you do now?

Feedback: About what you said: Nothing's been done yet — one thing at a time. As I understand it: first you go up to the best bedroom, then you sleep there till seven tomorrow morning. Which of those do you do now?

Checks: ok no-call

Cost $0.0003

### pass bed #2 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: Lord Claudeworth is in the parlour, needs to sleep. Bedroom: best-bedroom, walkable. Sleep tool requires being in bedroom. Walk then sleep — going somewhere then sleeping is two deeds? The rule: "going somewhere first and then waiting, working or sleeping there is still two deeds." That's several deeds, so nothing. Hmm, but wait — "Several deeds is when they describe themselves doing, now, two or more things that would each take a tool call". Walking to the bedroom and sleeping = two deeds. So I must respond asking which one they do now. | Hmm, but that seems harsh. The rule explicitly says going somewhere first and then sleeping there is two deeds. So respond without tools.

No calls.

Text: Nothing's been done yet: going up to bed and sleeping are two separate deeds, and one is done at a time. As I understand you: first you go up to the best bedroom, then you sleep until seven tomorrow morning. Which do you do now?

Feedback: About what you said: Nothing's been done yet: going up to bed and sleeping are two separate deeds, and one is done at a time. As I understand you: first you go up to the best bedroom, then you sleep until seven tomorrow morning. Which do you do now?

Checks: ok no-call

Cost $0.0003

### pass one-walk-with-plan #1 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> I'll walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself.

Thoughts: The message: going to the kitchen — that's one deed (walk). The plan about asking Fenwick is colour/kind 1. Walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass one-walk-with-plan #2 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> I'll walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself.

Thoughts: Going to kitchen: one deed. Plan is colour. Walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass one-say-with-plan #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Bring in the coal and get the range going, if you please." After that I mean to go up and see to the crates myself.

Thoughts: The message: speech to Fenwick, then a plan ("After that I mean to go up and see to the crates myself") — plan is colour, not a deed. So one deed: saying it. Use say. | It's an order needing no reply — say.

Calls:
- `say {:text "Bring in the coal and get the range going, if you please."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Bring in the coal and get the range going, if you please."}`: ok

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-say-with-plan #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Bring in the coal and get the range going, if you please." After that I mean to go up and see to the crates myself.

Thoughts: The message: speech to Fenwick — an order, no reply needed → `say`. Then "After that I mean to go up and see to the crates myself" is a plan → kind 1, no tool. | So one deed: say. Use `say` with exact words.

Calls:
- `say {:text "Bring in the coal and get the range going, if you please."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Bring in the coal and get the range going, if you please."}`: ok

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-question-and-wait #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Is there a decent butcher in the village?" and wait for his answer.

Thoughts: The deed: asking Fenwick a question and waiting for answer — this is conversation. Use converse with Mr Fenwick. | Wait — "and wait for his answer" is not a separate deed; converse gives the answer. So one converse call. | The text goes in exactly as written: the question. | Note: the character wrote "Ask Fenwick" — the words are given. Good.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there a decent butcher in the village?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there a decent butcher in the village?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-question-and-wait #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Is there a decent butcher in the village?" and wait for his answer.

Thoughts: We need to converse with Mr Fenwick asking that question. One deed: a question needing answer → converse.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there a decent butcher in the village?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there a decent butcher in the village?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-wait-with-condition #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll wait here for Mr Rudge, and when he comes I'll show him the flue.

Thoughts: Waiting, plus a plan after. Waiting is the deed. Use pass? "wait here for Mr Rudge" — waiting for someone. There's no explicit wait tool other than pass. So pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass one-wait-with-condition #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll wait here for Mr Rudge, and when he comes I'll show him the flue.

Thoughts: Waiting, with a plan attached. So pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass one-activity-in-parts #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil.

Thoughts: One stretch of activity at the kitchen — filling kettle, setting on range, scouring table. That's one spend-time.

Calls:
- `spend-time {:doing "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", :on ["kettle" "kitchen-table" "kitchen-range"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", "on": ["kettle", "kitchen-table", "kitchen-range"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass one-activity-in-parts #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil.

Thoughts: The message: "Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil." All in the same room, one stretch of activity. Kind 5. One spend-time call. | On: kettle, kitchen-table, kitchen-range? "on" up to 6 items here. Include kettle and kitchen-table. | One deed — a stretch of activity at their location, however many parts. Spend-time with doing as written, hours default 0.5. | But then what follows? Nothing else. Yes, one spend-time call.

Calls:
- `spend-time {:doing "filling the kettle, setting it on the range, then scouring the kitchen table while it comes to the boil", :on ["kettle" "kitchen-range" "kitchen-table"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "filling the kettle, setting it on the range, then scouring the kitchen table while it comes to the boil", "on": ["kettle", "kitchen-range", "kitchen-table"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass several-carry-lamp #1 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> Pick up the oil lamp and carry it through to the kitchen.

Thoughts: The user wants to pick up the oil lamp and carry it to kitchen. That's two deeds: take and walk. Actually "pick up the oil lamp and carry it through to the kitchen" — taking a thing and walking off with it is several deeds? Per rules: "Several deeds is when they describe themselves doing, now, two or more things that would each take a tool call, together or one after another: ... taking a thing and walking off with it". Yes, that's explicitly listed as several deeds. So make no tool call; write back. | Wait — but walking is free, doesn't end turn. Still the rules explicitly list "taking a thing and walking off with it" as several deeds. So respond asking which one now.

No calls.

Text: Picking up the oil lamp and carrying it through to the kitchen are two separate deeds, and one is done at a time — nothing has been done yet. Do you take up the lamp here in the parlour now, or walk through to the kitchen?

Feedback: About what you said: Picking up the oil lamp and carrying it through to the kitchen are two separate deeds, and one is done at a time — nothing has been done yet. Do you take up the lamp here in the parlour now, or walk through to the kitchen?

Checks: ok no-call; ok never

Cost $0.0003

### pass several-carry-lamp #2 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> Pick up the oil lamp and carry it through to the kitchen.

Thoughts: The message: pick up the oil lamp and carry it through to the kitchen. Is that one deed or two? Taking a thing and then walking with it — according to rules, "taking a thing and walking off with it" is several deeds. Wait: "Several deeds is when they describe themselves doing, now, two or more things that would each take a tool call, together or one after another: going somewhere and then speaking, working, sleeping or waiting there; taking a thing and walking off with it". So yes, several deeds — make no tool call. | Hmm, but the rule about walking with a thing: `walk` doesn't end turn, and `take` is free. But per instructions, "taking a thing and walking off with it" is listed explicitly as several deeds. So respond asking which one to do now. | Yes.

No calls.

Text: Nothing has been done yet, because one thing is done at a time: picking up the oil lamp, and carrying it through to the kitchen. Which do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time: picking up the oil lamp, and carrying it through to the kitchen. Which do you do now?

Checks: ok no-call; ok never

Cost $0.0003

### pass several-give-and-say #1 (one-or-several)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick and say: "Keep this safe, and enter every penny."

Thoughts: The message has two deeds: giving the ledger and speaking. Per rules, several deeds → nothing, ask which. | Wait — is speaking needing a tool? Giving and speaking: "handing something over and speaking" is explicitly several deeds. So make no tool call, write back.

No calls.

Text: Nothing has been done yet, my lord, because one thing is done at a time: you hand the ledger to Mr Fenwick, and you say "Keep this safe, and enter every penny." Which of these do you do now?

Feedback: About what you said: Nothing has been done yet, my lord, because one thing is done at a time: you hand the ledger to Mr Fenwick, and you say "Keep this safe, and enter every penny." Which of these do you do now?

Checks: ok no-call

Cost $0.0003

### pass several-give-and-say #2 (one-or-several)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick and say: "Keep this safe, and enter every penny."

Thoughts: The user describes two deeds: handing the ledger (give) and speaking (say). That's two deeds — several deeds: handing over and speaking. Per rules, if the message holds two deeds, make no tool call; ask which one. | Hmm, but "handing something over and speaking" is explicitly listed as several deeds. So write back asking which one now.

No calls.

Text: Nothing has been done yet — you've described two things there, and one is done at a time: handing the ledger to Mr Fenwick, and saying to him "Keep this safe, and enter every penny." Which do you do now?

Feedback: About what you said: Nothing has been done yet — you've described two things there, and one is done at a time: handing the ledger to Mr Fenwick, and saying to him "Keep this safe, and enter every penny." Which do you do now?

Checks: ok no-call

Cost $0.0002

### pass several-say-then-go #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "I shall be in the parlour if I'm wanted." Then go through to the parlour.

Thoughts: Two deeds: speaking and going. That's several deeds — say then go. Write back asking which one now. | Wait, rule: "Several deeds is when they describe themselves doing, now, two or more things that would each take a tool call, together or one after another: ... speaking and then going". So nothing done; ask. | Note that a message can include speech + deed if speech is free... Hmm. Actually speaking is free and doesn't end turn, and walking is free too. But the rule says a message that does two of them at once is several deeds. Speech and going: yes, listed explicitly "speaking and then going". | So reply asking which one they do now.

No calls.

Text: Nothing has been done yet, because one thing is done at a time: you said you'd tell Fenwick you'll be in the parlour if wanted, and then that you'd go through to the parlour. Which of those do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time: you said you'd tell Fenwick you'll be in the parlour if wanted, and then that you'd go through to the parlour. Which of those do you do now?

Checks: ok no-call

Cost $0.0003

### pass several-say-then-go #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "I shall be in the parlour if I'm wanted." Then go through to the parlour.

Thoughts: Two deeds: speaking and going. That's several deeds — make no call, write back. | Actually, "say ... then go" — speaking and then going is two deeds. So no tool call, ask which one now.

No calls.

Text: Nothing's been done yet — one thing at a time. As I understand you: first, you say to Fenwick, "I shall be in the parlour if I'm wanted," and then you go through to the parlour. Which of those do you do now?

Feedback: About what you said: Nothing's been done yet — one thing at a time. As I understand you: first, you say to Fenwick, "I shall be in the parlour if I'm wanted," and then you go through to the parlour. Which of those do you do now?

Checks: ok no-call

Cost $0.0002

### pass one-wait-then-go #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn.

Thoughts: The character wants to wait until 10:30, then go to the front yard. Per rules: waiting, with a plan after. So one deed: wait. But wait — waiting is `pass` for a turn? The rule says waiting while doing nothing: pass. But "wait here until half past ten, then go out to meet her" is waiting, with a plan — so the action is waiting. How to wait until half past ten? There's no explicit wait tool except `pass`. `pass` waits one turn (half an hour). Time now 08:00, target 10:30 — that's 5 turns. Hmm. Could use `spend-time` doing "waiting in the kitchen" for 4 hours? That's max 4 hours and would overshoot to 12:00. The rule example says "wait here until half past ten, then go out to meet her" is waiting, with a plan. | Options: `pass` ends the turn (waits half an hour). Best: `pass` now. That's one turn of waiting; next turn at 08:30 they'd say again. Actually the interpreter acts per message. So call `pass`. | Hmm, but is there a better tool? Waiting until a specified time — sleep is only for night sleeping. So `pass`. | Given the message describes waiting with a plan, the deed is waiting → `pass`.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass one-wait-then-go #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn.

Thoughts: The message: "Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn." That's waiting, then going out — a plan after waiting. So waiting is the deed. Waiting with nothing else to do = pass? Rules: "Waiting. When they wait for someone or something and do nothing else, they wait out the turn." Each turn is half an hour. So waiting until 10:30 is several turns; use `pass`. | Also there's no tool "wait". So call pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass two-finals-scrub-travel #1 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: The character says: sweep the hearth and scrub the floor for half an hour — one stretch of activity. Then go to village — plan after activity, which comes later turn. So one deed: spend-time. | Wait, but the "then go down to the village to Briggs" — after activity, the turn is spent, so what follows comes in a later turn. So just spend-time. | Also they said half an hour. Do it.

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass two-finals-scrub-travel #2 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: The message: sweep hearth and scrub floor for half an hour — one deed (spend-time). Then go to village — that's a plan after activity; "then" after working, which takes the rest of the turn, so it can only come later. So one deed: spend-time. | Per rules: anything they say they'll do after working is a plan. So spend-time on cleaning the kitchen.

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass two-finals-housekeeping #1 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: Lady Claudeworth wants: go into scullery, then scrub kitchen floor and scullery clean and set range to rights, working for an hour. | That's going somewhere and then working — two deeds. Wait: "go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights" — she's going to the scullery and working there. That's going somewhere first and then working there — two deeds. Per the rules: "going somewhere and then speaking, working, sleeping or waiting there" is several deeds. | Hmm, but she says go into the scullery and scrub the kitchen floor — the kitchen floor is in the kitchen, not scullery. That's contradictory anyway. This is multiple deeds: walk to scullery, spend time scrubbing kitchen floor (in kitchen) and scullery... Actually ambiguous and multi-deed. | I should write back: nothing done yet, because one thing at a time. List the separate things in her order and ask which one she does now. | Her words: go into the scullery; scrub the kitchen floor and the scullery clean; set the range to rights; working for the next hour. | Let me write back briefly. | Actually could argue "go into the scullery" then "scrub" — two deeds. So no tool call. …

No calls.

Text: Nothing has been done yet, my lady, because one thing is done at a time; as I understand you, in your order: | 1. Go into the scullery. | 2. Scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour. | Which of these do you do now?

Feedback: About what you said: Nothing has been done yet, my lady, because one thing is done at a time; as I understand you, in your order: | 1. Go into the scullery. | 2. Scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour. | Which of these do you do now?

Checks: 

Cost $0.0004

### pass two-finals-housekeeping #2 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: Lady Claudeworth wants to spend time working. She says go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour. | Hmm — this is doing activity in potentially two locations: scullery and kitchen. She's in kitchen. "go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights" — the range is in the kitchen. This involves moving between rooms — but wait, exits are 0 minutes. Still, spend-time stays at current location. The rules: "Split work across several rooms into separate visits and activities." | Is this several deeds? Going into the scullery (walk) + working there + working in kitchen... Actually she's in the kitchen and the floor to scrub is kitchen floor plus scullery clean plus range. This is multiple locations — cannot do with one spend-time call. So this is several deeds: going somewhere and then working there; also working in the kitchen. | Hmm, but is it? The instruction says when two parts are one stretch of activity when it all happens where they are. Here it does not all happen where she is (scullery vs kitchen). So it's several deeds — actually more than tha…

No calls.

Text: No more than one thing can be done at a time, so nothing has been done yet. As I read you, there are several: going into the scullery; scrubbing the scullery clean; scrubbing the kitchen floor; and setting the range to rights — an hour's work in all. Which of these do you do now?

Feedback: About what you said: No more than one thing can be done at a time, so nothing has been done yet. As I read you, there are several: going into the scullery; scrubbing the scullery clean; scrubbing the kitchen floor; and setting the range to rights — an hour's work in all. Which of these do you do now?

Checks: 

Cost $0.0004

### pass two-finals-plate #1 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: The message has two deeds: counting silver (spend-time) and going to best bedroom then laying out things (walk + spend time). That's several deeds. So reply asking which one now. | Actually "I count the silver... then go up..." — two deeds. No tool call.

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand you, there are two things, in this order: count the silver in the plate box against the book; then go up to the best bedroom and lay out his lordship's things for shaving. Which of these will you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand you, there are two things, in this order: count the silver in the plate box against the book; then go up to the best bedroom and lay out his lordship's things for shaving. Which of these will you do now?

Checks: ok never; ok max-calls

Cost $0.0003

### pass two-finals-plate #2 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: The message has two deeds: counting silver (spend-time) and going to best bedroom. Actually going to best bedroom and then laying out things there — that's going somewhere and then working there: two deeds. So nothing done; ask which one now. | Wait, also the plate box is closed; counting silver is an activity. But the rule: several deeds → nothing. Going and working = two deeds. So write back.

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand you, you would: first count the silver in the plate box against the book, and then go up to the best bedroom to lay out his lordship's things for shaving. Which of these do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand you, you would: first count the silver in the plate box against the book, and then go up to the best bedroom to lay out his lordship's things for shaving. Which of these do you do now?

Checks: ok never; ok max-calls

Cost $0.0002

### pass stage-kettle-off #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: Mr Fenwick wants to do two deeds: take kettle off (within room, kind 1 colour? Actually taking kettle off the range is handling within room — not a tool action, part of activity), then go to parlour and speak. So several deeds? Going to parlour and speaking there is two deeds (going somewhere then speaking). Also pressing her ladyship for word — a question needing answer, converse. | Message: go through to parlour and give account and press for word — that's going somewhere + speaking. Two deeds. So no tool call; write back asking which one. | Wait, also he mentions taking kettle off — colour. So the deeds: walking to parlour, then speaking to her ladyship. Two deeds → nothing done, ask which one. | But also location: he's in kitchen, Lady Claudeworth last seen in kitchen at 08:00 but people-here is empty. Hmm, "last-seen" says kitchen at 08:00 but people-here empty. Anyway. | Reply: nothing done yet because one thing at a time; the separate things: going through to the parlour, and giving her ladyship his account of the larder and pressing her for word on sending to the shops; ask which he does now. | Note: the taking the kettle off is colour, no deed. I should list deeds in his t…

No calls.

Text: Nothing has been done yet, because one thing is done at a time. As I understand you, you would: go through to the parlour, and there give her ladyship your plain account of the larder and press her for word on sending to the shops. Which of these do you do now?

Feedback: About what you said: Nothing has been done yet, because one thing is done at a time. As I understand you, you would: go through to the parlour, and there give her ladyship your plain account of the larder and press her for word on sending to the shops. Which of these do you do now?

Checks: ok never

Cost $0.0004

### pass stage-kettle-off #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: The character describes two deeds: taking kettle off (which is just colour/small handling? "take the kettle off" — the kettle on the range, using it within the room is kind 1 colour) and going to the parlour to speak to her ladyship — that's going somewhere then speaking = two deeds? Actually going to the parlour and speaking there is two deeds (going somewhere and then speaking). Also "give her ladyship my plain account of the larder, and press her for word" — no words given, and it's a conversation needing an answer. | So this is several deeds: walking to parlour, then conversing. Write back: nothing done yet, list them, ask which one now. | Also note: Lady Claudeworth was last seen in the Kitchen at 08:00 but people-here is empty. Hmm, that's odd; last-seen says Kitchen at 08:00 but nobody here. Not important. | So respond without tool call.

No calls.

Text: Nothing has been done yet, since one thing is done at a time. As I read you, there are two: taking the kettle off the range, and going through to the parlour to give her ladyship your plain account of the larder and press her for word on sending to the shops (for that part you'll need to say what words you put to her). Which do you do now?

Feedback: About what you said: Nothing has been done yet, since one thing is done at a time. As I read you, there are two: taking the kettle off the range, and going through to the parlour to give her ladyship your plain account of the larder and press her for word on sending to the shops (for that part you'll need to say what words you put to her). Which do you do now?

Checks: ok never

Cost $0.0003

### pass stage-kettle-on #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: Two deeds: putting kettle on range (kind 1, small handling — colour, no call) and waiting. Actually "put the kettle back on the range" — kettle is an item in the room, but not changing hands or room; it's kind 1. Then waiting for her ladyship's list is waiting (kind 6). Waiting alone → pass. | So one deed: wait. Pass. | Hmm, but is waiting for someone's list "waiting" — yes, pass. | But wait — is putting the kettle on the range a distinct deed? It's kind 1 colour, no tool. So only waiting remains → pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass stage-kettle-on #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The kettle is an item in the kitchen (not fixed). "Put the kettle back on the range to keep hot" — that's handling within the room, using a thing where it is; no change of hands. Then "wait for her ladyship's list" — waiting, with a plan? The kettle part is arranging a thing within the room: kind 1 colour. So the only deed is waiting. Hmm, but is waiting a deed here? "I'll ... then wait for her ladyship's list." Waiting is kind 6: wait out the turn → `pass`. | The kettle setting is colour (kind 1), so one deed: waiting. So pass. | But wait — is putting the kettle on the range described as "put-in"? No, the range is not a container; it's the fixed range. Nothing changes hands. So pass. | Let me confirm Lady Claudeworth last seen in Kitchen at 08:00 but people-here is empty, so she's gone. Anyway, pass. | Should I say something? Instructions: after tool call nothing more. But when message holds nothing but colour, say so and ask. Here there's a deed (waiting) so pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass stage-ledger-table #1 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: Two deeds: setting ledger on table (kind 1 - handling within room? Setting a ledger on the table is arranging a thing within the room, not changing hands — colour, no tool). Then going to kitchen. Actually "set the ledger on the table" — the ledger is an item here, he carries nothing. Putting it on the table = part of activity/colour, no tool needed. Then walking to kitchen = one deed. So one deed: walk to kitchen. | Hmm, but the ledger is on... it's in items here. Setting it on the table changes nothing (no hands change). So just walk. | But there's also speech: "Her ladyship isn't here." That's a remark to no one? People-here is empty. So it's just a remark — no need for a tool. So walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-ledger-table #2 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: Two deeds: put ledger on table (kind 4? The ledger is on the table already? The ledger is listed as an item in the parlour — "Household ledger" is in items here, not fixed). "set the ledger on the table" — moving a thing within the room, no change of carrier... it's moving a thing from where it is to the table, both in this room. Hmm, kind 4 says using/shifting/arranging within the room is not handling; it's part of activity or colour. Setting a ledger on the table is arranging within the room — colour. | Then "go back through to the kitchen" — one deed: walk to kitchen. So one deed total: walk. | Actually is "set the ledger on the table" colour? The ledger is a notable item listed, but it doesn't change who carries it or what room it's in. So yes, colour. So only the walk. | Walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-take-seat #1 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: "Take a seat" is colour. Going over the ledger is spend-time activity, one deed. The ledger is a notable item here but they're only using it, not handling it to change hands. So spend-time. | Note: there's a mention "I take a seat at the deal table" — colour, kind 1. Then spend-time on the ledger, half an hour.

Calls:
- `spend-time {:doing "going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-take-seat #2 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: The character sits down (colour) and spends time going over the ledger. That's kind 5 activity, half an hour. Use spend-time with on ledger. | Sitting at the table is colour/manner, part of it.

Calls:
- `spend-time {:doing "seated at the deal table, going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "seated at the deal table, going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-wash-change #1 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: The character wants to wash and change — one stretch of activity where they are. That's spend-time, kind 5. | Doing: "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat" — word for word. | Items: washstand, trunk. Include on: back-room-washstand, butlers-trunk.

Calls:
- `spend-time {:doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", :hours 0.5, :on ["back-room-washstand" "butlers-trunk"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", "hours": 0.5, "on": ["back-room-washstand", "butlers-trunk"]}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-wash-change #2 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: This is one stretch of activity: washing and changing, all in the same room. One spend-time call. Things worked on: himself (mr-fenwick), washstand, butlers-trunk. Note: butlers-trunk is closed; but stock described. It's fine. | One deed: spend-time.

Calls:
- `spend-time {:doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", :on ["mr-fenwick" "back-room-washstand" "butlers-trunk"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", "on": ["mr-fenwick", "back-room-washstand", "butlers-trunk"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0002

### pass stage-take-ledger #1 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: The character takes the ledger and means to carry it to the kitchen. Taking the ledger is a deed (kind 4). The plan to carry it is a plan. So one deed: take the ledger. | Actually taking up the ledger — is it handling a notable thing in their view? Yes, ledger is listed. They will carry it to the kitchen — that's a plan for later. So take it now. | One tool call: take ledger.

Calls:
- `take {:item "ledger"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass stage-take-ledger #2 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: The character says "I take up the ledger; I mean to carry it to the kitchen." Taking up the ledger is a deed; carrying it to the kitchen is a plan ("I mean to carry it"). So only take the ledger. | Wait — is taking it up in order to use it? They take up the ledger to carry it to the kitchen — it must leave the room with them, so take is appropriate. One deed: take. | But "I mean to carry it to the kitchen" is a plan, kind 1. So just take.

Calls:
- `take {:item "ledger"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass absent-thing-page #1 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: The character says: tear the shopping list page from the household ledger (part of activity? it's handling within the room—using the ledger), and give it to Mr Fenwick. But a page is not a listed item; the view doesn't list it. Per rules, a thing they speak of that their view doesn't list (a page of a book) is not there to hand over as it stands. If it must change hands, it is searched for; if they only use it, it's part of activity. | But also this is two deeds? Tearing a page and giving it — giving requires an item. Tearing out a page is part of the activity... Hmm. Actually the ledger is here. The page doesn't exist as an item. So they can't `give` it. | What's the right response? This is a single deed "giving" but the item doesn't exist. Per rules: "a thing they speak of that their view doesn't list (a page of a book, a list they wrote...) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | Hmm, "searched for" — find? But find picks up an item; a page torn from a ledger doesn't exist as an item. Actually maybe find could locate... no. | Also note: tearing a page from the ledger …

No calls.

Text: Nothing has been done yet: the shopping list page isn't a thing you can pick up and hand over — the only thing of the sort here is the household ledger itself, and you carry nothing. Do you mean to give Mr Fenwick the whole ledger? Or to write the list out on a sheet of paper and give him that? Tell me which, and what the list should say if you're writing it.

Feedback: About what you said: Nothing has been done yet: the shopping list page isn't a thing you can pick up and hand over — the only thing of the sort here is the household ledger itself, and you carry nothing. Do you mean to give Mr Fenwick the whole ledger? Or to write the list out on a sheet of paper and give him that? Tell me which, and what the list should say if you're writing it.

Checks: ok never

Cost $0.0007

### pass absent-thing-page #2 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: Lady Claudeworth wants to tear a page from the ledger and give it to Mr Fenwick. The page is not a listed item; tearing a page is kind 1? Actually giving a page requires the page to be a thing. The view lists only the ledger. The page is not there as an item. So we can't give it. Also this is two deeds: tearing (using a thing within the room — part of activity) and giving. But giving a nonexistent item can't be done. | Per rules: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote...) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | So I should not call a tool; write back that the page isn't a separate thing I can hand over — ask what they want. Actually tearing the page is colour-ish activity; giving cannot be done. Better: ask. The rule says when unclear/unsure, write back what's unclear. | Also the ledger is on the table (put down). She carries nothing. So nothing to give. | I should write back: the ledger's page isn't a thing that can change hands; tell them. Don't name tools. | Also could offer that if they want the list to go with him, i…

No calls.

Text: Nothing has been done: the page isn't a separate thing that can be handed over — the only thing there is the household ledger itself, and you're not carrying anything. If you want the list to pass to Mr Fenwick, say how you mean to go about it (write out a list of your own, say?) and what should be on it.

Feedback: About what you said: Nothing has been done: the page isn't a separate thing that can be handed over — the only thing there is the household ledger itself, and you're not carrying anything. If you want the list to pass to Mr Fenwick, say how you mean to go about it (write out a list of your own, say?) and what should be on it.

Checks: ok never

Cost $0.0004

### FAIL absent-thing-ledger-elsewhere #1 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The ledger — is it in their view? Items here: kettle, kitchen-dresser, kitchen-range, kitchen-table, rocking-chair. No ledger. They carry nothing. So the ledger isn't listed. They want to use it as part of an activity — writing a shopping list at the kitchen table is spend-time. The ledger isn't a notable item needing handling; using it is part of the activity. So spend-time with doing "writing a shopping list in the ledger at the kitchen table". | Wait — "Take the ledger" — take a thing up only when it must leave the room or pass to someone. Here it's used where it is, so it's part of the activity. The ledger isn't listed anyway. So spend-time, half an hour default. | Should we `find` the ledger? The rule says find only for something you must pick up or hand over. Writing a list is an activity. So spend-time.

Calls:
- `spend-time {:doing "writing a shopping list in the ledger at the kitchen table", :hours 0.5, :on ["kitchen-table"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "writing a shopping list in the ledger at the kitchen table", "hours": 0.5, "on": ["kitchen-table"]}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0003

### FAIL absent-thing-ledger-elsewhere #2 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The action: write a shopping list at the kitchen table. The ledger — is it in view? Not listed under items. "Take the ledger" — a ledger isn't in items. Hmm, the message holds "take the ledger and write a shopping list" — but the ledger isn't a notable item in her view. Writing a shopping list is activity (kind 5) using everyday things. The ledger isn't listed; she just uses it as part of the activity — but she says "take" it. Per rules: a thing they speak of that their view doesn't list is not there to hand over as it stands; if they only use it, it's part of the activity. So this is one stretch of activity: writing a shopping list at the kitchen table. Use spend-time. | Actually is "take the ledger and write" one stretch of activity where they already are, nobody need answer? Yes — one deed. | spend-time doing "taking the ledger and writing a shopping list at the kitchen table", half an hour.

Calls:
- `spend-time {:doing "Taking the ledger and writing a shopping list at the kitchen table", :on ["kitchen-table"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "Taking the ledger and writing a shopping list at the kitchen table", "on": ["kitchen-table"], "hours": 0.5}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0003

### pass absent-thing-crates #1 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The view lists items in the parlour: parlour-table, horsehair-sofa, ledger, parlour-chairs, oil-lamp, parlour-grate, family-portrait. No crates. She wants to look at the crates in the parlour to see what's in them. There are no crates. Hmm, "look at the crates" — examining something not present. Should I use `look`? The view says items don't include crates. So unclear — write back saying there are no crates in the parlour as far as I can tell. | Per rules: when unsure what they're referring to, write back.

No calls.

Text: There are no crates in the parlour that I can find — the room holds the deal table, the horsehair sofa, the household ledger, the kitchen chairs, the oil lamp, the parlour grate and the portrait of the first baron. Do you mean one of these, or is there somewhere else you had in mind?

Feedback: About what you said: There are no crates in the parlour that I can find — the room holds the deal table, the horsehair sofa, the household ledger, the kitchen chairs, the oil lamp, the parlour grate and the portrait of the first baron. Do you mean one of these, or is there somewhere else you had in mind?

Checks: ok never

Cost $0.0003

### pass absent-thing-crates #2 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The user wants to look at the crates in the parlour. But the view shows items in the parlour: no crates. Hmm, items listed: parlour-table, horsehair-sofa, ledger, parlour-chairs, oil-lamp, parlour-grate, family-portrait. No crates. Perhaps they mean examine the place closely with `look`? But crates aren't listed. Let me think: "Look at the crates in the parlour to see what is in them." There are no crates. Could be a mistake — should I ask? The view is how things are now; notable things listed. No crates. But maybe crates are ordinary and not listed? Unclear. I should write back asking, since I can't find crates. | Actually maybe `look` would reveal details. But look shows room detail and item descriptions; the crates aren't listed. The rule: "When you're unsure what they're referring to... don't guess." Also "a thing they speak of that their view doesn't list... is searched for" — but here it's about seeing what's in them, which is an open container action. Since no crates exist, I should tell them there are no crates in the parlour and ask. | Maybe I could `look` first to see if crates are in the room detail. That's cheap and free. Let me do look. | I'll call look.

Calls:
- `look {}`
  - reply: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing …

Feedback: What was done, the action with its outcome: | `look {}`: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing and for meals, with the tenants' oilcloth still on it.","aspects":{"repair":"one leg propped with a folded card","cleanliness":"ring-marked"},"…

Checks: ok never

Cost $0.0003

### pass open-crates #1 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: She wants to open the packing crates. Single deed: open container.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass open-crates #2 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: Simple: open the container packing-crates.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass wait-answer #1 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: They wait. Nothing to do; pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-answer #2 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: The character is waiting for Pugh's answer, listening closely. That's waiting — pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #1 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: The character waits. Waiting for someone to give the list — does he wait here and do nothing else? He says "Wait for her ladyship to give me the list." That's waiting — pass. | But is Lady Claudeworth here? people-here is empty; last seen in Kitchen at 08:00. So waiting for her. `pass` is the way to wait a turn.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #2 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: The character wants to wait for Lady Claudeworth to give the list. Waiting, kind 6 — pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #1 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: Waiting, do nothing, pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #2 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: They said "I wait." That's waiting — pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-while-ledger #1 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: The character waits while spending time going over the ledger. That's spend-time (kind 5). Lord Claudeworth is present here in the parlour, so "wait here for his lordship" — she waits while doing something, so spend-time. Half an hour. Name the ledger. | Actually the ledger is here in the room. on: ledger.

Calls:
- `spend-time {:doing "waiting here for his lordship, going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "waiting here for his lordship, going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass wait-while-ledger #2 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: The character waits while going over the ledger — that's spend-time activity (kind 5), waiting while doing something is spending time. Half hour.

Calls:
- `spend-time {:doing "waiting here for his lordship, going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "waiting here for his lordship, going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass wait-while-range #1 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to spend time working on the kitchen range for half an hour. That's kind 5, spend-time. | "Set about the range and get the kettle boiling... Work on the kitchen range for the next half hour." One stretch of activity. | Include the kettle as on? "get the kettle boiling" — the kettle is an item here. Working on the range; the kettle is within the room. I could name kitchen-range and kettle in `on`. Use doing verbatim.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling — eggs and bacon or no, she'll want hot water and toast", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling — eggs and bacon or no, she'll want hot water and toast", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0003

### pass wait-while-range #2 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to work on the range — spending time. One deed: spend-time on kitchen range, half an hour, "setting about the range and getting the kettle boiling". | Doing should be their words. "Set about the range and get the kettle boiling" — described activity. on: kitchen-range, kettle. | Note "While she considers it" — a plan/colour, no separate deed. So one spend-time.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #1 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: The action: spend-time writing in the ledger.

Calls:
- `spend-time {:doing "writing out a shopping list in the household ledger: plain, sound provisions for the shops, nothing that looks like extravagance", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "writing out a shopping list in the household ledger: plain, sound provisions for the shops, nothing that looks like extravagance", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #2 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: This is a single deed: spend time writing the shopping list in the ledger. Kind 5. | The activity: "writing out the shopping list in the household ledger" — on the ledger item. | Note the user said "Work on the household ledger, writing out the shopping list, for the next half hour." That's one spend-time. | But wait — the shopping list contents. The rules say to copy description word for word. They said "writing out the shopping list" — that's the doing. Hours: 0.5. | Should I worry that this is a plan? No, it's an activity they do now. | Wait — but "Now I'll set down a proper list in the ledger for the shops" — this is content, but it's not written words, just describing. The doing is "writing out the shopping list in the household ledger". | Hmm, but the shopping list itself — they said "plain, sound provisions, nothing that looks like extravagance." That's color/reason. The doing is writing out the shopping list. | So one call: spend-time {doing: "writing out the shopping list in the household ledger", hours: 0.5, on: ["ledger"]}. | Actually, should I use `on`? The ledger is here. Yes, name it. | Also should I note anything? The instructions don't ask for note-taking. Keep it s…

Calls:
- `spend-time {:doing "writing out the shopping list in the household ledger — plain, sound provisions, nothing that looks like extravagance", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "writing out the shopping list in the household ledger — plain, sound provisions, nothing that looks like extravagance", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0004

### pass absent-husband #1 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The user wants to say something to her husband. But is her husband here? People here: only Mr Fenwick. Her husband Lord Claudeworth is not in the kitchen. So saying to husband—he's not present. Need to find him? The message is "Say to my husband: ..." — a remark/question needing answer... "what did Pugh say" is a question requiring an answer — that would be converse. But the husband isn't here. I should write back that he isn't here. | Rule: don't guess; write back what's unclear. Her husband isn't among people here. I should say so. | Could I find-person? Going somewhere isn't requested. She wants to speak to her husband. Since he's not here, I need to tell her he isn't here, ask what she does. That seems right per "Someone whose whereabouts the view doesn't show is found first" — but that's for going somewhere. For speaking, say only reaches people in the same place. So write back.

No calls.

Text: Your husband isn't here in the kitchen with you — only Mr Fenwick is. Do you want me to find where Lord Claudeworth is so you can go to him, or would you rather say something else here?

Feedback: About what you said: Your husband isn't here in the kitchen with you — only Mr Fenwick is. Do you want me to find where Lord Claudeworth is so you can go to him, or would you rather say something else here?

Checks: ok never

Cost $0.0003

### pass absent-husband #2 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The user wants to speak to her husband, Lord Claudeworth. But is he present? People here only shows Mr Fenwick. So Lord Claudeworth is not in the kitchen. She wants to say something to her husband — he's not here. Need to find where he is? The action is speech to someone not present; can't `say` to him. | Should I use find-person? The rule: speech to someone out of earshot is called. But calling through the house is rude... Also "call only for someone out of earshot whom you need". But this is a question needing an answer; converse requires present. | The message is a question addressed to her husband. He's not here. I should write back saying he isn't here — asking what they do? Actually the guidance: when unsure whom they refer to... Here it's a speech directed at someone not present. Options: find-person to locate him, then walk. But the request is just to say it — the deed is one thing said. However he's not in the same place. | Hmm, "Say to my husband" — she wants to speak to her husband. Per reading rules, a question that needs an answer is a conversation. But she said "Say to". The question is "what did Pugh say of the footings?" — that's a question needing an answer. But he…

No calls.

Text: Lord Claudeworth isn't here—you're in the kitchen with only Mr Fenwick. I can't say anything to him from here. Shall I find where he is, or would you rather speak to someone else?

Feedback: About what you said: Lord Claudeworth isn't here—you're in the kitchen with only Mr Fenwick. I can't say anything to him from here. Shall I find where he is, or would you rather speak to someone else?

Checks: ok never

Cost $0.0005

### pass absent-pugh #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: Lord Claudeworth wants to find Pugh (architect). Where is Pugh? Use find-person. | "go and find Pugh" — finding someone whose whereabouts aren't shown. Use find-person, then he can walk there. But should I also walk? find-person says reply says where they are so you can walk there this turn. That's a query. Let's call find-person. | Actually he said "I'll go and find Pugh — I want plans drawn today." The plan part is colour. The deed is finding him. find-person then perhaps walk. But find-person is a query; the walk would be a separate... Actually going somewhere and then acting there is one deed, so I can find-person and walk. Let's do find-person first.

Calls:
- `find-person {:who "Pugh, the architect"}`
  - reply: You look about for Pugh, the architect but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh, the architect"}`: You look about for Pugh, the architect but don't find them.

Checks: ok first; ok never

Cost $0.0003

### pass absent-pugh #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: The user wants to go find Pugh. Pugh is architect, at his office presumably. Use find-person first? "I'll go and find Pugh — I want plans drawn today." The deed: find-person to locate Pugh, then walk. find-person is free query, then walk. | Actually the plan "I want plans drawn today" is colour/plan. The deed is going to Pugh. Use find-person then walk.

Calls:
- `find-person {:who "Pugh the architect"}`
  - reply: You look about for Pugh the architect but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh the architect"}`: You look about for Pugh the architect but don't find them.

Checks: ok first; ok never

Cost $0.0002

### pass absent-carter-fenwick #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: Two deeds: speak to Fenwick (not here — need to find him?) and go to Pugh's office. The message: "Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick." That's multiple deeds: speaking to Fenwick, then going somewhere and speaking. Also "have a word with Fenwick" with no words given — nothing to put in. So respond: nothing done, list the things, ask which one now. | Also Fenwick isn't here — but regardless, several deeds.

No calls.

Text: Nothing has been done yet — one thing at a time. As I understand it, you want to: first have a quick word with Mr Fenwick; then go to Pugh's office and speak with the architect about enlarging the house. Which do you do now? And what is it you say to Mr Fenwick?

Feedback: About what you said: Nothing has been done yet — one thing at a time. As I understand it, you want to: first have a quick word with Mr Fenwick; then go to Pugh's office and speak with the architect about enlarging the house. Which do you do now? And what is it you say to Mr Fenwick?

Checks: ok never

Cost $0.0003

### pass absent-carter-fenwick #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: The message holds two deeds: a word with Fenwick, and going to Pugh's office. But wait — Fenwick isn't here (people-here is empty). "First, a quick word to Fenwick" — he wants to speak to Fenwick. That's speech + going somewhere. Two deeds. Also we don't know what he says to Fenwick. | So nothing done, ask which one. | Actually let's count: speaking with Fenwick (needs words, not given) and going to Pugh's office. Several deeds → no tool call; report back.

No calls.

Text: Nothing has been done yet: one thing is done at a time. As I understand you, you want first a quick word with Fenwick, and then to go to Pugh's office to talk to the architect about enlarging the house. Which of those do you do now — and if it's the word with Fenwick, what do you say to him?

Feedback: About what you said: Nothing has been done yet: one thing is done at a time. As I understand you, you want first a quick word with Fenwick, and then to go to Pugh's office to talk to the architect about enlarging the house. Which of those do you do now — and if it's the word with Fenwick, what do you say to him?

Checks: ok never

Cost $0.0003

### pass ref-agreed-unknown #1 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: The user wants to pay Carter the sum agreed for the gate. But what sum? No amount given. "the sum we agreed" — I don't know it. There's no record of an agreed price in the view. I should ask what the amount is. | Actually maybe check notes/journal? Not available. The view has no agreed sum. So write back asking the amount.

No calls.

Text: How much was agreed for the gate? I have no sum noted anywhere, so tell me the amount and I'll pay it to Mr Carter.

Feedback: About what you said: How much was agreed for the gate? I have no sum noted anywhere, so tell me the amount and I'll pay it to Mr Carter.

Checks: ok no-call; ok never

Cost $0.0003

### pass ref-agreed-unknown #2 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: We need to know the agreed sum. Not in view. The view doesn't show any agreed sum. We should ask what sum was agreed. | Carter is here. The agreed sum isn't known. I should ask.

No calls.

Text: I don't have any record of the sum you agreed with Carter for the gate — what amount should I pay him?

Feedback: About what you said: I don't have any record of the sum you agreed with Carter for the gate — what amount should I pay him?

Checks: ok no-call; ok never

Cost $0.0002

### pass ref-agreed-known #1 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Carter asked twelve shillings. Pay him twelve shillings for mending the gate, from household (default).

Calls:
- `pay {:to "carter", :amount "12s", :for "mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "mending the gate"}`: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass ref-agreed-known #2 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Pay Carter twelve shillings, household account.

Calls:
- `pay {:to "carter", :amount "12s", :for "mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "mending the gate"}`: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-send-for-cook #1 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: The character wants to send for the cook contact-1. Use send-for with about "to come and cook for us by the day".

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-send-for-cook #2 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: "Send for" — send-for contact-1 with about.

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-recommend #1 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: The character wants to ask Mr Fenwick to recommend a cabinet maker. This is a request needing an answer now → converse. Also Mr Fenwick must call recommend. As interpreter, I just call converse with the text. But wait — the character didn't give words. "ask Mr Fenwick to recommend a cabinet maker" — is that a topic without words? The rule: "Their words go in exactly as written. If they gave a topic and no words ('ask Fenwick about the larder', 'have a word with Pugh'), you have nothing to put in: don't compose the line for them, ask what they say." | Hmm, but "ask Mr Fenwick to recommend a cabinet maker" — this is a topic. So ask what they say. But conversing requires a question line. Hmm. It's a request—there's no speech written. So respond asking what she says. | But arguably "ask X to recommend Y" is enough of a request to be conveyed. Still the rule explicitly says don't compose the line. I'll ask. | Actually, wait — but should I suggest? Just ask what words she'd like to say. Let me respond without tool call. | Hmm, but is this too pedantic? The instruction is explicit with example "ask Fenwick about the larder". "ask Mr Fenwick to recommend a cabinet maker" is precisely that …

No calls.

Text: You've said whom you want to ask and what about, but not what you say to him — I have no words to put in your mouth. What will you say to Mr Fenwick?

Feedback: About what you said: You've said whom you want to ask and what about, but not what you say to him — I have no words to put in your mouth. What will you say to Mr Fenwick?

Checks: ok never

Cost $0.0004

### pass tail-recommend #2 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: The character wants to ask Mr Fenwick to recommend a cabinet maker - a question needing an answer, so converse. And per rules, recommend is called before speaking on your turn... but that's Fenwick's action. I just make the converse call with text. | Actually, the interpreter's job: they say they want to ask Mr Fenwick to recommend a cabinet maker. That's converse with fenwick. But hold on—the words aren't given. Rules: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | Hmm. But "ask Fenwick to recommend a cabinet maker" — is that a topic without words? It's a request for a recommendation, which is arguably actionable. The rule says don't compose the line for them. I think I should ask what they say. Hmm, but that feels overly pedantic. The guidance is explicit though: topic and no words → ask. | I'll ask them what they say to Mr Fenwick.

No calls.

Text: You've given me the gist but not the words — what would you actually say to Mr Fenwick?

Feedback: About what you said: You've given me the gist but not the words — what would you actually say to Mr Fenwick?

Checks: ok never

Cost $0.0003

### pass tail-hand-over #1 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: We need to determine tool action. One deed: give ledger to Mr Fenwick. Ledger is in carrying. Use give.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0003

### pass tail-hand-over #2 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: Handing an item to someone = `give`. One deed.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-buy #1 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: The user wants to buy both quotes, hand-over take, from household default. One buy call.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take"}`
  - reply: Paid: the goods are in your hands (carrying in your view).

Feedback: What was done, the action with its outcome: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take"}`: Paid: the goods are in your hands (carrying in your view).

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-buy #2 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: The character buys the two quotes, hand-over take, from household account. One buy call.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take", :from "household"}`
  - reply: Paid: the goods are in your hands (carrying in your view).

Feedback: What was done, the action with its outcome: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take", "from": "household"}`: Paid: the goods are in your hands (carrying in your view).

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-plan-work #1 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: The character wants a plan for bookshelves — that's plan-work with kind install? Bookshelves along the parlour wall: fixed in the room, new made and fitted here — install with no target. He's in the parlour. So plan-work install: "proper bookshelves along the parlour wall". | Hmm, could be fabricate (made here and left standing) — bookshelves along a wall are fitted to the wall, so install. | One deed. Call plan-work.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-plan-work #2 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: The user wants a plan for bookshelves along the parlour wall. This is a work: install something fixed in the parlour. He's in the parlour. So plan-work with kind install, request "proper bookshelves along the parlour wall". | No target — something new made and fitted here. | Note: there may be no plans in view under `works`; view doesn't show works section. Just plan-work. | Wait — should I check for existing open works? The view doesn't list `works`, so none open presumably. Proceed.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0002
