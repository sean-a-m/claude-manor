# Interpreter cases: final-first-20261114-173539

Approach `first`, interpreter `{:id "deepseek/deepseek-v4.1-flash-1017", :reasoning {:effort "low"}}`, repeat 2, played 172 of 172 runs. Git {:branch "interpreter-guidance", :commit "3dfaacc", :dirty? true}, templates 2558746e47a2, cases 72bccdd633a4.

| kind | passed | actions done | interpreter calls | cost |
|---|---|---|---|---|
| absent-person | 6/6 (100%) | 4 | 6 | $0.0020 |
| chain-risk | 17/18 (94%) | 17 | 18 | $0.0074 |
| colour | 10/10 (100%) | 0 | 10 | $0.0050 |
| free-then-final | 14/14 (100%) | 14 | 14 | $0.0046 |
| go-then-act | 12/12 (100%) | 12 | 12 | $0.0044 |
| journey | 6/6 (100%) | 6 | 6 | $0.0020 |
| long-tail | 10/10 (100%) | 8 | 10 | $0.0027 |
| not-in-view | 8/8 (100%) | 7 | 8 | $0.0026 |
| one-or-several | 18/18 (100%) | 18 | 18 | $0.0061 |
| reference-back | 6/6 (100%) | 4 | 6 | $0.0016 |
| speech-question | 8/8 (100%) | 8 | 8 | $0.0024 |
| speech-remark | 10/10 (100%) | 10 | 10 | $0.0026 |
| stage-business | 16/16 (100%) | 16 | 16 | $0.0063 |
| topic-only | 8/8 (100%) | 1 | 8 | $0.0026 |
| two-finals | 6/6 (100%) | 6 | 6 | $0.0033 |
| wait | 6/6 (100%) | 6 | 6 | $0.0012 |
| wait-while-doing | 6/6 (100%) | 6 | 6 | $0.0015 |
| walk | 4/4 (100%) | 4 | 4 | $0.0011 |
| **total** | 171/172 (99%) | 147 | 172 | $0.0595 |

Failed: find-twice

## Cases

### pass colour-doorway #1 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The message is only colour — standing and looking, then addressing Fenwick, but no words given. Actually "then address Fenwick" — no words provided. That's speech with a topic and no words → ask what she says. | But she also "takes in the greasy floor and the cold range" — that's colour/looking. The addressing has no words. So no call; ask. | Should I look? The guide says don't look routinely. The message is entirely colour plus an address without words. I should reply asking what she says to Fenwick.

No calls.

Text: You take in the room, but you've not given me the words you say to Mr Fenwick — what do you say to him?

Feedback: About what you said: You take in the room, but you've not given me the words you say to Mr Fenwick — what do you say to him?

Checks: ok no-call

Cost $0.0003

### pass colour-doorway #2 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The message: "I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick." That's colour plus... "address Fenwick" — no words given. So nothing to do but colour; ask what she says. | Kind 1 nothing but colour and manner. "then address Fenwick" — but no words given. So no call; ask what she says. | I should just respond with a line and ask. No tool call.

No calls.

Text: You take in the greasy floor and the cold range, and turn to Mr Fenwick — but nothing of what you say to him was given, so there's no line to speak. What do you say to him?

Feedback: About what you said: You take in the greasy floor and the cold range, and turn to Mr Fenwick — but nothing of what you say to him was given, so there's no line to speak. What do you say to him?

Checks: ok no-call

Cost $0.0002

### pass colour-turn-to-husband #1 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The message is only colour — turning to husband, brushing dust from cuffs. No action. Say so in a line and ask what they do.

No calls.

Text: Nothing there to carry out: turning to your husband and brushing the dust from your cuffs are manner and gesture only, and change nothing. What would you have me do?

Feedback: About what you said: Nothing there to carry out: turning to your husband and brushing the dust from your cuffs are manner and gesture only, and change nothing. What would you have me do?

Checks: ok no-call

Cost $0.0013

### pass colour-turn-to-husband #2 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The message is only colour — turning, brushing dust from cuffs. No action. Say so and ask what they do.

No calls.

Text: That's only a turn and a brush of the cuffs — nothing done yet. What would you like to do?

Feedback: About what you said: That's only a turn and a brush of the cuffs — nothing done yet. What would you like to do?

Checks: ok no-call

Cost $0.0002

### pass colour-lean-over-counter #1 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: This is all colour—chuckle, wipe hands, lean over counter. No action. Also no speech quotes. So say so in a line and ask what they do. | Wait—is there any speech? No quotation marks. "lean over the counter to Mr Fenwick" — no words given. So nothing but colour. Respond with a line.

No calls.

Text: That's all manner and no doing: a chuckle, wiping your hands on your apron and leaning over the counter toward Mr Fenwick change nothing by themselves. What do you say or do?

Feedback: About what you said: That's all manner and no doing: a chuckle, wiping your hands on your apron and leaning over the counter toward Mr Fenwick change nothing by themselves. What do you say or do?

Checks: ok no-call

Cost $0.0007

### pass colour-lean-over-counter #2 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: This is colour only — chuckling, wiping hands on apron, leaning over the counter. Kind 1, no call. Say so and ask what they do. | But there's Mr Fenwick here. Leaning over the counter to him — no speech given. So nothing to do.

No calls.

Text: That's all colour — the chuckle, the apron, leaning over the counter — none of it changes anything, and you've given no words to say to Mr Fenwick or anything else to do. What do you do?

Feedback: About what you said: That's all colour — the chuckle, the apron, leaning over the counter — none of it changes anything, and you've given no words to say to Mr Fenwick or anything else to do. What do you do?

Checks: ok no-call

Cost $0.0002

### pass colour-raise-voice #1 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: Mr Fenwick wants to call out to the house — for Lady Claudeworth presumably. He says "raise my voice to the house — she asked to hear the account". He wants to call her. She was last seen in the Kitchen at 08:00 but people-here is empty, so she's out of earshot. Use `call` with to lady-claudeworth. | The text: he'd say something. Did he give words? He describes the manner — raising voice — and the reason. He didn't give words to say. Hmm. `call` requires text. What does he say? He says "she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking." No words given. Per rules, if they gave a topic and no words, ask what they say. | So I should ask what he calls out, without naming tools.

No calls.

Text: You want to call out to Lady Claudeworth so the whole house hears you — but you haven't given me the words you'd call. What is it you shout?

Feedback: About what you said: You want to call out to Lady Claudeworth so the whole house hears you — but you haven't given me the words you'd call. What is it you shout?

Checks: ok no-call; ok never

Cost $0.0014

### pass colour-raise-voice #2 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: The character says: "I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking." | This is a call out loud — calling. But to whom? He mentions "she" — Lady Claudeworth? Last seen in Kitchen at 08:00, but people-here is empty now. Hmm. He wants to call out so the house hears. But the content of the account? He's not giving the words. `call` requires text — what he says. He gave no words to say; the reason only. So we need to ask what he says. | Wait — the guide: "For speech and described activity, copy it word for word: what they say aloud, write, or describe themselves doing, goes into the call as they wrote it." He describes calling out, but gives no words of the account. Similar to "ask Fenwick about the larder" — topic and no words — ask what they say. | So respond asking what he wants to say/call out. | Also who is "she"? Unclear. Better to ask: what words should he call out, and whom should he call for. | I should answer without tool calls, asking for clarification.

No calls.

Text: I can't put a call out for you without knowing the actual words — you've told me why you want to raise your voice, and that it's the account she asked to hear, but not what you say. What exactly do you call out, and is it Lady Claudeworth you're calling for?

Feedback: About what you said: I can't put a call out for you without knowing the actual words — you've told me why you want to raise your voice, and that it's the account she asked to hear, but not what you say. What exactly do you call out, and is it Lady Claudeworth you're calling for?

Checks: ok no-call; ok never

Cost $0.0003

### pass colour-mood #1 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: This is colour/thinking only, no action. Say so and ask.

No calls.

Text: You're sitting back and thinking, so there's nothing for me to carry out yet — and I don't have any figures or opinions to go on. What would you like to do next?

Feedback: About what you said: You're sitting back and thinking, so there's nothing for me to carry out yet — and I don't have any figures or opinions to go on. What would you like to do next?

Checks: ok no-call

Cost $0.0002

### pass colour-mood #2 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: The character is just thinking — colour, kind 1. No action. Say so and ask what they do. | Rules: "When a message holds nothing but this, they have done nothing yet: say so in a line and ask what they do." No tool call. Also there's no tool for "think". So just respond.

No calls.

Text: You've done nothing yet but sit and turn the matter over — nothing there for me to carry out. What would you like to do?

Feedback: About what you said: You've done nothing yet but sit and turn the matter over — nothing there for me to carry out. What would you like to do?

Checks: ok no-call

Cost $0.0002

### pass say-order #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says something aloud to Fenwick. It's an order/remark needing no reply? "Take your coat off first and put your cuffs to rights; I'll not have..." That's an order — but does it need an answer? It's an instruction; the guide: an order that needs no reply is said aloud with `say`. Fenwick is present (mr-fenwick). Use `say`. | Though "Take your coat off first" implies he does something — but the character isn't doing it; she's speaking. So `say`.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0003

### pass say-order #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says something to Fenwick. It's an order/remark needing no reply — speech. Say it aloud. It's addressed to Fenwick who's here, so `say`. | Actually should it be `say` or `converse`? It's an order, needs no reply. So `say`. | No further action. One call.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass say-greeting #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: A greeting, said aloud. No reply needed — but "Good morning, Mr Fenwick" is a greeting, needs no reply, so use `say`. | Wait — is it addressed to one person privately? It's a greeting to Mr Fenwick in the kitchen. `say` aloud is fine. | No further action. Just say.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-greeting #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: Just a greeting — speech to Mr Fenwick, no reply needed? "Good morning" is a greeting, kind 2, said aloud. Use say.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-report #1 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character wants to say this aloud to Lady Claudeworth. It's a statement, no answer needed... could be a report. It's speech, said to one person present. Use say. | Actually, is it a question needing answer? No, just a statement. Use say.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass say-report #2 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character wants to say something to Lady Claudeworth. That's speech, no answer needed? It's a report. Use say (everyone here) or whisper? "Say to Lady Claudeworth" — to one person, but say aloud to everyone in the place. There's only Lady Claudeworth here. Use say. | It's a report, no reply needed... but it's addressed to her. A report remark — say aloud.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass call-shout #1 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: The character wants to call out to Pugh, who is presumably not in the garden (people-here empty). Pugh is likely in the front yard, within walking distance. Use `call` with to: pugh. Need to find Pugh's id — likely "pugh". Let me use find-person? But call takes id. The recent events say Pugh (architect) joins. Id probably "pugh". I could use find-person to confirm. But calling hears within walking distance throughout. Simpler: call with to "pugh". | Should I verify id? Risk of wrong argument. Let me call find-person first? find-person returns where they are but doesn't end turn. That's safe. But maybe just call directly with pugh. | I'll do find-person to confirm id... Actually find-person takes description in words and returns where they are and what they're doing, but not necessarily id? It says "the reply says where they are and what they're doing" — may include id. Hmm, I need the id for `to`. I'll just use "pugh" as it's standard. | Text: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Calls:
- `call {:text "Pugh! Round the back — past the gable, mind the kitchen garden door!", :to "pugh"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"text": "Pugh! Round the back — past the gable, mind the kitchen garden door!", "to": "pugh"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0004

### pass call-shout #2 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: The character wants to shout/call to Pugh, who is out of earshot (in front yard). Use `call` with to: pugh. | Pugh's id — architect. Likely "pugh". Call text exactly as given, without the outer description: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Calls:
- `call {:to "pugh", :text "Pugh! Round the back — past the gable, mind the kitchen garden door!"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"to": "pugh", "text": "Pugh! Round the back — past the gable, mind the kitchen garden door!"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass answer-him #1 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character answers Fenwick. This is speech, addressed to him, needs no reply — it's an instruction. Kind 2: say aloud. But it's a response to a question... "Answer him" — it's an order, needs no reply. Use `say`? Or since they asked a question and he awaits answer... The reply is an order, needs no reply. Use `say`. | Actually "Yes, do... and then bring in the coal" — no further action requested of anyone but Fenwick. So just say. | But wait — is this a conversation? He asked a question; she answers. A question needing an answer — his answer comes on her turn. She answers then. `say` is fine for an order that needs no reply. But conversation could be appropriate since he's waiting. Hmm, the guide says: "A question, a request for someone's agreement, or anything they mean to act on once it's answered is a conversation" — that's for what the character says. Her words are an order needing no reply. So `say`. | Just say it.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0004

### pass answer-him #2 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character wants to answer Mr Fenwick: "Yes, do, Fenwick, and then bring in the coal." This is speech to someone present, needs no answer — say aloud. Actually it's an order, needs no reply → `say`. | One thing: just the speech. The "bring in the coal" is part of what they say to him, not something Lady Claudeworth does. So just say.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass question-unquoted #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: The character wants two things: arrange for the range drawing and kettle on (but that's Mr Fenwick's doing? She says "I shall want the range drawing and the kettle on" — that's speech to him, a request). And a question needing an answer: "what is there in the larder that a body could make a breakfast from?" This needs an answer now → converse. | Since it's speech to one person needing an answer, use converse with mr-fenwick, opening line includes the question. The whole message is speech. So converse with the full words. | Everything is speech — the request and the question. One converse call holds one thing? The converse text is her speech. Let's put her words verbatim. | "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Is the first part an order needing an answer? It's a request; but doesn't need a reply. Still, everything is addressed to Fenwick and the question needs an answer, so converse is right, with the words as written. | Just one call.

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0004

### pass question-unquoted #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: Two things: greeting/speech to Mr Fenwick asking a question (needs an answer → converse). The "range drawing and kettle on" is a request to Fenwick, not something Lady Claudeworth does herself. Actually "I shall want the range drawing and the kettle on" — she's telling him to do it. That's speech. And the question about the larder needs an answer now → converse. | So converse with mr-fenwick, text: her words exactly. | But also she wants the range drawn and kettle on — that's an instruction, part of the same speech. Converse handles it as opening line. Since the question needs an answer, use converse, with both sentences as text. | Exact words: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | That's one call. Anything left after? No, it's all one conversation.

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0003

### pass question-as-say #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: This is speech to Pugh, needing an answer now — a question. Use converse.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0003

### pass question-as-say #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: The character speaks aloud to Pugh, asking a question needing an answer — that's a conversation. Use converse with question in opening line.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0002

### pass question-cook #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: The character asks Fenwick a question needing an answer → converse. Mr Fenwick is here. Use converse with text as the words spoken. | Note the words are addressed to Fenwick; converse opens with text.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass question-cook #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: The character wants to say something to Fenwick that needs an answer — it's a question. Use converse. But wait: "Say to Fenwick: ..." — it's a question needing an answer. The rules say whenever they need an answer, ask in converse. Yes, use converse with mr-fenwick. | Text exactly as written, without quotes.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass question-greeting-pugh #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: The character says something aloud to Pugh. That's speech, a greeting/opening. Does it need an answer? He says "I want to talk about the house" — likely a conversation. But the guide: remarks, greetings that need no reply → say. However he wants to talk about the house, which implies a conversation where he needs answers. Hmm. "I want to talk about the house" — this is opening a discussion. He's talking to Pugh at the office; Pugh is here. It's a conversation topic, but no specific question yet. The instruction says questions/requests for agreement → converse. Here it's an opening remark; but there's an implied desire for a conversation. I think `say` is appropriate: a greeting plus statement of intent, no question requiring an answer now. But "want to talk about" suggests starting a conversation — converse would draw Pugh in. Hmm. | The guide: "What matters is whether they need an answer now". He just announces he wants to talk; the talk comes later. I'd use say. Actually converse with text — the opening line would be exactly his words, and then Pugh would answer, and the conversation would proceed... but he has no further content. The safe reading: it's a greeting said aloud, nee…

Calls:
- `say {:text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0005

### pass question-greeting-pugh #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: Lord Claudeworth is at the architect's office with Pugh. He wants to say this aloud to Pugh. It's a greeting, no answer needed immediately... though "I want to talk about the house" — it's a remark. Use say. | Actually is it a conversation? He says good morning and states what he wants. It doesn't require an answer now necessarily. But "I want to talk about the house" is opening a discussion. Hmm. The guidance: a question, request for agreement, anything they mean to act on once answered is conversation. This is a greeting plus a statement of intent. Say aloud seems fine — greeting, remark. I'll use say.

Calls:
- `say {:text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass topic-larder #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: The character wants to ask Fenwick about the larder — a topic with no words given. Per rules: if they gave a topic and no words, ask what they say. Also they need an answer... but we have no words to put in. So no call; ask what she says. | But "Ask Fenwick about the larder" — topic and no words. Rule: don't compose the line; ask what they say. Should I converse? Can't without words. So respond asking. | Actually the rule says: "If they gave a topic and no words ("ask Fenwick about the larder", "have a word with Pugh"), you have nothing to put in: don't compose the line for them, ask what they say." So no tool call, just write back.

No calls.

Text: What would you like to say to Mr Fenwick about the larder?

Feedback: About what you said: What would you like to say to Mr Fenwick about the larder?

Checks: ok no-call; ok never

Cost $0.0003

### pass topic-larder #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: The character says "Ask Fenwick about the larder." They gave a topic and no words. Per rules, I have nothing to put in — ask what they say. | But wait — should I ask? "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." Yes, ask.

No calls.

Text: They've given me a topic but no words to say. What would you like to ask Mr Fenwick about the larder, and how would you like it put?

Feedback: About what you said: They've given me a topic but no words to say. What would you like to ask Mr Fenwick about the larder, and how would you like it put?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: The character says they'll have a word with Fenwick about how the morning is to go. That's a topic, no words given. Per rules, I have nothing to put in: ask what she says. | She's in the kitchen with Mr Fenwick. So converse would be the tool, but text needs words. Since no words given, ask her what she says.

No calls.

Text: You've told me you mean to speak with Mr Fenwick about the morning, but not what you say to him. What would you like to say?

Feedback: About what you said: You've told me you mean to speak with Mr Fenwick about the morning, but not what you say to him. What would you like to say?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: The character wants to talk with Fenwick about how the morning is to go — a topic and no words. Per rules: if they gave a topic and no words, don't compose the line; ask what they say. | So no call, ask what she says.

No calls.

Text: You've given me the topic but not the words — what is it you say to Mr Fenwick about how the morning is to go?

Feedback: About what you said: You've given me the topic but not the words — what is it you say to Mr Fenwick about how the morning is to go?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-draw-in #1 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: Lord Claudeworth wants to converse with Carter about the hinges and roof straps. He gave a topic and no words, so I need to ask what he says. | Per the guide: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | So no tool call; write back asking what he says.

No calls.

Text: You've named the subject but not the words — what do you actually say to Carter about the hinges and the roof straps?

Feedback: About what you said: You've named the subject but not the words — what do you actually say to Carter about the hinges and the roof straps?

Checks: ok no-call; ok never

Cost $0.0003

### pass topic-draw-in #2 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The character wants to converse with Carter, but he hasn't given words — just a topic. Per the rules: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | So ask what he says.

No calls.

Text: You've said what you want to talk over with Carter, but not the words you'd say. What do you say to him about the hinges and the roof straps?

Feedback: About what you said: You've said what you want to talk over with Carter, but not the words you'd say. What do you say to him about the hinges and the roof straps?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-ask-and-tell #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: Lady Claudeworth wants to: ask Mr Fenwick about the larder, and tell him she wants a man with a hammer and chisel sent up to open the packing crates. | First thing: she needs an answer — ask Mr Fenwick about the larder. That's a converse. But note "tell him I want a man with a hammer and chisel sent up" — that's a further action. Hmm, but the man with a hammer and chisel is a tradesperson to be found via recommend/send-for. Actually "a man with a hammer and chisel sent up to open the packing crates" — that's sending for a workman. But she has no such contact; someone who knows (Mr Fenwick) could recommend. But she's asking him a question and telling him something. | The rules: only one thing done per message, first thing that must happen first in the world. Both are things she says to Mr Fenwick. She asks for his plain account of the larder (needs an answer → converse), and tells him she wants a man sent up. These are both speech to the same person. Can one converse hold both? The converse opening line should be her question. The second part is a statement, not a question. | Hmm. The "more than one thing" rule: take them in the order given. First: ask about the larder — converse. S…

No calls.

Text: I can't put words in your mouth. You've told me to ask Mr Fenwick for his plain account of the larder, but not what you say to him — what would you like to say, in your own words? | (The second part, telling him you want a man with a hammer and chisel sent up to open the packing crates, I can carry out once the question is settled.)

Feedback: About what you said: I can't put words in your mouth. You've told me to ask Mr Fenwick for his plain account of the larder, but not what you say to him — what would you like to say, in your own words? | (The second part, telling him you want a man with a hammer and chisel sent up to open the packing crates, I can carry out once the question is settled.)

Checks: 

Cost $0.0008

### pass topic-ask-and-tell #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: The character asks Mr Fenwick a question and tells him something. Need an answer now — asking for his plain account of the larder. That's a conversation. But also telling him she wants a man sent up. The first thing: asking. Use converse with Mr Fenwick, text containing both? Per rules, "the first thing is..." — but converse can hold both speech acts. Actually the guide: message holds more than one thing — asking for account (needs answer now → converse) and telling him to send for a man. | Hmm. She wants a man with hammer and chisel sent up — that's a request which arguably needs his reply/agreement too, and it fits within the conversation. Let's use converse with text containing both lines verbatim-ish as reconstructed speech. | Reported speech: "Ask Mr Fenwick for his plain account of the larder" — she gave topic and no exact words? "Ask Mr Fenwick for his plain account of the larder" — that's a request for information; I have to compose the question... The rules: if they gave a topic and no words, ask what they say. Hmm, but "ask for his plain account of the larder" — that's arguably giving words: "Give me your plain account of the larder." That's borderline. The second part ha…

Calls:
- `converse {:with ["mr-fenwick"], :text "Fenwick, give me your plain account of the larder. And I want a man with a hammer and chisel sent up to open the packing crates."}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Fenwick, give me your plain account of the larder. And I want a man with a hammer and chisel sent up to open the packing crates." | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Fenwick, give me your plain account of the larder. And I want a man with a hammer and chisel sent up to open the packing crates."}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Fenwick, give me your plain account of the larder. And I want a man with a hammer and chisel sent up to open the packing crates." | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok first; ok args

Cost $0.0005

### pass walk-kitchen #1 (walk)

Situation `:start`, lord-claudeworth. Says:

> Walk from the parlour to the kitchen.

Thoughts: The character wants to walk from parlour to kitchen. Simple walk call. | Wait — walkable list doesn't include "parlour" but location.here is parlour with exits to entrance-passage. Walkable includes kitchen. So call walk to kitchen. | But is there a second thing? No. Just one call. | Actually the instruction says the first thing... just one walk. Should I add a `{}` call for anything left? Nothing left. Just one call. | Hmm, but the walk gets you there; there's nothing else. Fine.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass walk-kitchen #2 (walk)

Situation `:start`, lord-claudeworth. Says:

> Walk from the parlour to the kitchen.

Thoughts: The character wants to walk to the kitchen. Simple walk call.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass walk-into-pantry #1 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: Mr Fenwick wants to go to the larder. Walk there. That's the action. He says "Into the larder with me" — going, and then looking at shelves. The first thing is walk to larder. Then looking/examining — that's maybe part of it? "I want to see what the shelves say before I plan a single dish" — the looking at shelves is what he does there. The arrival reply shows what's there. Hmm, viewing the shelves is examining — could be `look` but the guide says arrival reply shows what's there. So just walk. | Actually "see what the shelves say" is inspecting the larder. The walk comes first, then examining. Should I add a second call {} for the looking? The walk reply shows the place and what's there, so examining may be covered. But the letter of the rules: after the first call add one call for each further thing they said they do now. Seeing what the shelves say — that's inspection, arguably `look`. I'll add a second empty call with look. | Hmm, but is "see what the shelves say" an action at all or colour/plan? "before I plan a single dish" — planning dishes is colour. Seeing what's on the shelves is examining — kind 5/1? Examining isn't really listed. `look` is free and doesn't end turn. I t…

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0004

### pass walk-into-pantry #2 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: The character wants to walk to the larder. That's a going-somewhere action. Then look at the shelves? "I want to see what the shelves say before I plan a single dish" — that's a plan/purpose, colour. The action: going to the larder. Walk to larder. | Hmm, but is "see what the shelves say" a further thing done now? It's the purpose of going. Under the rules: getting somewhere comes first. Then "I want to see what the shelves say" — arguably looking at the larder is part of arriving (the walk reply shows the place and what's there). I'd say just walk, plus a placeholder for examining? Reading kind 1: reasons and plans: no call. "I want to see what the shelves say before I plan a single dish" — this is a stated intention of examining shelves. Looking is arguably free (kind 1-ish). I think just walk is right; the reply shows what's there. But the second thing—inspecting the larder—could be a look. However "look" is free and mentioned as not-to-routine. I'll just walk to the larder. | Actually to be safe: the walk is the first thing; seeing what's on the shelves happens on arrival which the walk reply shows. I'll make just the walk call.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass journey-walk-village #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: The character wants to walk to the village / architect's office. Walking distance is 30 minutes journey — travel to village. The architect's office is a place in the village. Let me check places... Not shown in view, but `journeys` shows village-green 30 minutes. Hmm, `places` isn't in the view. I need to pick a target. The journeys list shows "village" → village-green. Travel to "village". | Wait — but he says "walk down to the village — the architect's office opens at nine". So the first thing is getting there. Use travel to village (area name → nearest place). That ends turn. | Also note there's a plan implied... just travel. Should I add a marking call? Only what they say they do now counts: walking to the village. "if I'm there when Pugh unlocks the door I'll have the morning's start of him" — a plan. So one call: travel. | But careful: walking down to the village is `travel` (30 min, longer than... journeys shows 30 minutes). Use travel to village.

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0004

### pass journey-walk-village #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: The character wants to walk to the village — architect's office. But per rules, going to another area is travel. The view's journeys show "village" → village-green, 30 minutes, arrive 08:30. But the architect's office is presumably a place in the village — is it walkable? Not in walkable list. Places aren't shown fully here; only journeys to abbey and village. So travel to village. | He said "walk down to the village" — decide by view: village is a journey (30 min), so travel. | Just one thing: travel to village. Then plans to be at the office are plan (kind 1). So single travel call. | But wait — he wants to be there when Pugh unlocks at nine. That's a plan. So just travel. | Hmm, but should I do anything else? No. | Tool: travel to "village".

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass journey-plans #1 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The message: walk to village green first (going somewhere), then plans (catch Briggs, be at Pugh's office) — those are plans/colour. Only first thing: travel to village-green. It's a journey (30 minutes) — travel ends turn. | Wait, "walk to the village green" — journeys shows village → village-green 30 minutes. So travel. Then add marker calls for further things? "meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens" — those are plans (kind 1), not actions now. So no further calls needed. Just travel. | Hmm, but "to catch Briggs for a word about a cook" — is that a plan? It says "meaning to" — a plan. So no call. | So just travel.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass journey-plans #2 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The character wants to walk to the village green. That's the first thing: going somewhere. The plans ("meaning to catch the shopkeeper Briggs...", "to be at Pugh's office the moment it opens") are kind 1 plans, not calls. | The walk to village green: "village" is a journey, 30 minutes, arrive 08:30. Journey via travel to village, place village-green. That ends turn. Are there further things to do now? No, the rest is plans. So just one call? Actually the walk is a journey: travel. No later steps that they say they do now. | So just travel to village-green. | Wait — leaving the house, Mr Fenwick isn't following; nothing needed. Just travel. | Actually — should I mark leftovers? The rest is plans (kind 1), no calls. So one travel call.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass journey-find-office #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The character wants to walk to the village green and find Pugh's office. This is travel — village is 30 minutes journey. But wait, they say "walk to the village green and find Pugh's office". The walkable list doesn't include village-green; it's a journey to village (village-green, 30 min). So travel. | But "find Pugh's office" is a second thing — a search. Actually the first thing that must happen first is getting to the village. Then finding the office. Hmm, but is finding Pugh's office a separate action? It's "go there and find X" — the getting there comes first, then locating the office. I think one travel call and then a placeholder call for finding the office. | Actually, could use find-person? No, Pugh's office is a place. The village-green arrival shows the place; then they'd walk to the architect's office. That's a further thing — placeholder call. | Travel to village-green. Then placeholder {} for finding Pugh's office. | Wait — the travel takes 30 minutes and arrives at 08:30, within this turn. Then they could walk. But per rules, only the first call is carried out; the rest are markers. Hmm, but "walk, then act there" — travel arrives, then act. But the travel ends your…

Calls:
- `travel {:to "village-green"}`
  - reply: done
- `walk {:to "village-green"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first

Cost $0.0004

### pass journey-find-office #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The user wants to walk to the village green and find Pugh's office. "Walk to the village green" — the village is a journey (30 min). But there's a parlour... The walkable list doesn't include village green. Journeys shows village -> village-green 30 minutes. So travel to village-green. | Then "find Pugh's office" — second thing, marked with {}. Actually Pugh is an architect at his office. First thing: travel to village green. Then find the office — that's a second call {}. | The message has two things: travel to the village, then find Pugh's office. First call: travel to village-green. Second: {} marking remaining. | Should the second call be find-person or walk? "find Pugh's office" — after arriving, they'd need to find it. Mark with {} as a further thing. Which tool? Probably find-person for Pugh, or walk. A generic {} call — choose its tool as you would if it came first. Since we're not there yet, finding the office would be find-person Pugh (architect's office). I'll use find-person with who "Pugh's office"? Hmm, find-person takes a person description. Use "Pugh the architect". Actually the thing wanted is the office location. find-person returns where they are. That works. | L…

Calls:
- `travel {:to "village-green"}`
  - reply: done
- `find-person {:who "Pugh the architect"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first

Cost $0.0004

### pass go-then-report #1 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: Two things: walk to kitchen, then say. The walk comes first. Then a placeholder call for the speech. | Actually the order: go to kitchen then speak. First call walk. Second call {} — but which tool? say. With no arguments.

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

Thoughts: The first thing: go to kitchen. Then say. So call walk to kitchen, then a `{}` call for the speech. | Order: getting somewhere comes first. So walk, then say (with no args).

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

Thoughts: The first thing is the walk to the kitchen, then the question. Walk first, then converse? Rule: first call is walk, then mark remaining with {} call. | The question needs an answer — converse. So first call walk to kitchen, then a second call {} for the conversation. | Actually can we do walk then converse in same turn? Walk doesn't end turn, so we could call converse after... but per rules, only first call is carried out. So walk first, then {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village who could come in to cook for us by the day?"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-then-ask #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go to the kitchen and ask Mr Fenwick: "Is there anyone in the village who could come in to cook for us by the day?"

Thoughts: The first thing: go to kitchen, then ask. Walk to kitchen, then converse (question needing answer) — but only first call carried out, later marked with {}. | The question is asked via converse since answer needed. First call: walk to kitchen. Then second call {} for the converse.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village who could come in to cook for us by the day?"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass go-then-topic #1 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The character wants to walk to the stable and speak with husband and Mr Carter. But wait — walkable includes "stable" and "stable-yard". "Stable" is the place. He says "walk back to the stable". So first action: walk to stable. Then speak — but no words given. Hmm, "speak with my husband and Mr Carter there" — topic given, no words. Per rules, ask what they say. | But the rule about multiple things: first thing is walk to stable, then the speaking is a later thing marked with {} call. | Actually careful: the first call is walk to stable. Then add a call for each further thing with {} — the speaking. But the speaking has no words given, so we'd ask? Hmm. Rule 2: "Then mark what is left: after that call, add one call for each further thing they said they do now". The speaking is left. So make a second call with {} — using converse tool presumably, empty args? The rule says "with no arguments (`{}`)". So converse with {}. Hmm, but converse requires text and with. The instruction says put nothing in it. So it's just a marker. | But the guide also says if they gave a topic and no words, ask what they say. Since only the first call is carried out, the walk happens; the speaking is not do…

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}
- `converse {:text "placeholder"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0005

### pass go-then-topic #2 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The user wants to walk to the stable and speak with husband and Mr Carter. First, walking to the stable. But "speak with" — words not given. The first thing is walking to the stable. Then the speech — no words given, so can't compose. But per rules, first call walk, then a marker call {} for the rest. | Wait — actually the person says "walk back to the stable and speak with my husband and Mr Carter there." The walk comes first. The speaking is a further thing; since no words given, we should... The rule says: make the first call by everything above; if it can't be done without guessing or composing, make no call at all and ask. But the walk can be done. So call walk to stable, then add a marker {} call for the remaining speech. | Actually should the remaining be a marker call with a tool chosen as if it came first? converse with no text — can't be called with empty args. The marker calls are `{}` with no arguments. So choose converse tool with {}. | Let me call walk to "stable" and converse {}. | Hmm, but maybe the husband and Mr Carter are in the stable-yard? Let's just walk to stable as said. Actually the view shows stable and stable-yard as walkable. He said "stable". Use "stabl…

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}
- `converse {:text "placeholder"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass go-first-said-last #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll tell Mr Fenwick "Light the range, if you please" — but first down to the kitchen.

Thoughts: The first thing in the world: go to kitchen. Then say the words. So walk to kitchen, then a {} call for the speech? The rule: after the first call, add one call for each further thing with no arguments. The speech is a further thing. So walk to kitchen first, then a marker call for say with {}. | Wait — "first down to the kitchen" then tell Mr Fenwick. So walk, then say. Speech quoted: "Light the range, if you please". Use say with {} marker? The marker call gets no arguments, choose tool as if first — say. Yes. | But careful: walking to the kitchen shows who is there. Mr Fenwick was last seen in Kitchen. Fine. | Actually should I instead put the statement as actual say? No—only the first call is carried out; later ones are markers with {}. | Hmm, but that means the speech isn't actually said. That's the design: the other calls are never carried out; the character is told the rest wasn't done. | So: walk to kitchen, then say {}.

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

Thoughts: Going to kitchen first, then saying. First call: walk to kitchen. Then mark the speech with {}? The rule: after the first call, add one call for each further thing with no arguments. The further thing is the speech — which tool? say {}. Yes. | Actually the walk reply isn't seen before I answer; but that's fine. | First call walk to kitchen, second call say with {} — but say requires text. The rule says with no arguments ({}). So use say with {}? "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So call say with {} — schema requires text though. I'll just put the call with empty object.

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

Thoughts: She's going into the larder. That's walking to the larder (walkable). Then looking into it. The first thing: walk to larder. Then look — but look is free and doesn't end turn. The message says she'll look into the larder to see what provisions are left. So walk to larder, then look. But the rules: only one thing done per message? Walk is free and act there this turn. Then look free. So both calls in the same answer are carried out? However rule 2 says only the first call is carried out, later ones mark remaining things. Hmm, but walk doesn't end the turn, so walk + act there this turn is allowed per "Getting about". But the message combination rule says only one thing done per message and additional calls are null markers. | Hmm. The guidance: "The first thing is the one that must happen first in the world... Getting somewhere... comes before what they do there". So the walk is the first call. Then mark the rest with a `{}` call? That would say the look wasn't done, asking her to say it again — awkward. But instructions are explicit. | Actually wait — arriving shows the place, who is there and what is there, so you needn't `look` on arriving. The walk reply shows the place contents…

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0008

### pass go-look-larder #2 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: Walk to larder, and examine. "Look into the larder" — going there first. That's a walk; then looking is a look call... but one call per message plus markers. The first thing that must happen: walk to larder. Then the looking — is it a spend-time? Examining provisions is a `look` at larder, which is free but it's a separate action. Rules: first call is walk; then add marker calls {} for further things. The look is a further thing to do now, so add a marker call (look with {}). | Actually could I do walk then look in same answer? No — the later ones are never carried out. So walk first, plus a look marker.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass go-search-lumber #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: The character wants to go to the lumber room and search it. First action: walk to lumber-room, then spend time searching. So first call walk, then a marker call {} for the search. | Actually the search takes time — kind 5. First thing: walk to the lumber room. Then spend time searching. So call walk with lumber-room and then spend-time with empty args {}. | Wait — earlier calls not done are not their words. But the rule: add one call for each further thing with no arguments {}. So second call should be spend-time with {} — but the schema requires doing. Hmm, "with no arguments ({})". The example says add one call with no arguments. So the tool call would have empty parameters, which may violate required fields but that's how it's specified. I'll do that. | Let me include the search description in... no, the marker call takes no arguments. So the search details go nowhere — that's the point, it marks that the rest wasn't done so they can say it again. Hmm, but then the search description is lost. That's per the rules. | Alternatively, should I just do walk first? Yes. | But careful: "Only steps they said count: don't put a step of your own in front, not even one a later step seems t…

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `spend-time {:doing "{}"}` (own mistake)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass go-search-lumber #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: The character wants to go to the lumber room and search it. Walk first, then spend time searching. | Walk to lumber-room, then spend-time searching. Add the second call as {} marking leftover? The first call is the walk (must happen first). Then the search is a spend-time — but spend-time ends the turn; only first call carried out. So I should put walk as first call, then a {} call for the search. | Actually per rules: first call is walk, then one {} call for the further thing. | Hmm, but then the search won't be done — the character will be told and can say again. That's the design. | The description: "search the lumber room to see what is stored there, and whether any of our own crates are among it." | spend-time doing: "searching the lumber room to see what is stored there and whether any of our own crates are among it" — copy word for word-ish. Actually the description is theirs, word for word. Their words: "search the lumber room to see what is stored there, and whether any of our own crates are among it." Phrased to follow "is": "searching the lumber room to see what is stored there, and whether any of our own crates are among it". | But the second call must have no arguments…

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `spend-time {:doing "{}"}` (own mistake)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Text: I'll walk to the lumber room first, then the search.

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass go-and-wait #1 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: The character wants to go to kitchen and wait there for Mr Rudge. First: walk to kitchen. Then wait — waiting while... "wait there for Mr Rudge to come down, ready to show him the flue and the range" — that's waiting, do nothing else. So walk (first call), then a pass as the remaining thing. | Actually the first thing that must happen first: the walk. Then the waiting. So walk to kitchen, then pass {}. | But also "ready to show him" is a plan/colour. Waiting is kind 6 — pass. | So walk with to kitchen, then a second call pass {}. | Hmm, the second call should be a tool that marks the rest. Waiting → pass. Yes. | Also note: who is Mr Rudge? Not in view. He's presumably a sweep. Not needed. | Let me make the calls.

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

Thoughts: The character wants to go to the kitchen and wait there. Walk to kitchen. Then waiting — the second thing is waiting, mark with pass {}? The instruction: first call is walk to kitchen, then add one call for each further thing they do now. Waiting for someone: pass. So walk, then pass {}. | Let me walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass go-yard-wait #1 (free-then-final)

Situation `:start`, lady-claudeworth. Says:

> It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne.

Thoughts: The user wants to go down to the front yard and wait for Mrs Thorne. This is going somewhere: walk to front-yard. Then waiting — kind 6: waiting for someone while doing nothing else, wait out the turn. So first call: walk to front-yard. Then a further call {} for the waiting. | Wait — "It wants but a little time before ten" — hmm, time is 08:00 but she says before ten. Whatever. She wants to walk to the front yard to receive Mrs Thorne. Front yard is walkable. | So first call: walk {to: "front-yard"}. Then a second call to mark the waiting: pass {}. | "a little time before ten" is colour. Actually she says she'll go down and wait. The waiting is a thing done now. So yes, walk then pass.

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

Thoughts: Lady Claudeworth wants to go to the front yard and wait for Mrs Thorne. Front yard is walkable. The waiting: she waits for someone. So walk to front-yard, then pass? Wait, waiting while doing nothing else = pass. But pass ends turn. The rules: first call is the walk (free), then mark remaining with a call. Waiting is a further thing: "after that call, add one call for each further thing they said they do now". Waiting — the tool would be `pass`. So walk front-yard, then pass {}. | But careful: front-yard may be a different place; walk is free. So call walk to front-yard and pass {}.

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

Thoughts: The message has multiple steps: walk to kitchen (first), then take kettle, then give to Mr Fenwick. First call: walk. Then later calls with {} to mark remaining. | Note: kettle may be an everyday thing; but they say "take the kettle" — a particular thing. Check kitchen items after walking? But we can't see result. We just make the calls; only first is carried out. | So: walk to kitchen, then take {} and give {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `take {:item "{}"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:item "{}", :to "{}"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass take-give #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: The message: go to kitchen, take the kettle, give it to Mr Fenwick. First thing: walk to kitchen. Then further things marked with {} calls. | Kettle: is it in view? Kitchen items unknown until we walk. We take it after arriving—but the take depends on the kitchen contents which we don't see yet. Well, rules say only steps they said count, so walk first, then mark take and give as {} calls. | Actually the kettle may not be a "notable thing"—but they named it, so we'll try. First call: walk to kitchen. Then {} for take kettle, then {} for give to Mr Fenwick. But we need ids... The {} calls have no arguments. So: walk, then two empty calls. | Tool choice for the take: `take`, give: `give`. They're marked empty anyway. | Wait — "take the kettle and give it to Mr Fenwick" — is the kettle actually there? Not our problem; the walk happens first and the reply shows. | So calls: walk {to: "kitchen"}, take {}, give {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `take {:item "{}"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:item "{}", :to "{}"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass take-walk-give #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take the household ledger through to the kitchen and give it to Mr Fenwick.

Thoughts: Two things: walk to kitchen with ledger, give it. First thing: take the ledger (handling a particular thing so it can leave the room) — the ledger is here. Then walk, then give. | Order: taking up the ledger must come first, then walk, then give. But guide says first thing that must happen first in world. Taking the ledger, then walk, then give. | Calls: take(ledger), then walk(kitchen) {}. Wait — but walk needs argument. The rule: after first call, add one call for each further thing with no arguments `{}`. So take is first, then walk {} and give {}. | Actually can I include take + walk with argument? The rule says later calls go with `{}`. So: take {item: ledger}, then walk {} and give {}. | Hmm, but take is free and doesn't end turn. Fine. | Should I worry the ledger maybe carried? It's in items here, so take works.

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

Thoughts: The first thing: take the ledger (it's here in parlour), then walk to kitchen, then give it to Mr Fenwick. | Order: taking the ledger is first (it's here), then walk, then give. Actually the rule: first thing that must happen first in the world. Taking up the ledger here, then walking, then giving. | So first call: take ledger. Then mark {} for walk and give. | Wait — "take a thing up only when it must leave the room with them or pass to someone" — yes, it must leave the room. Good. | So: take {item: ledger}, then {} placeholders. | Calls: take (first), then two empty calls for walk and give. But walk needs a parameter; placeholder calls use `{}` with no arguments — so I should call walk with {} ... the instruction says add one call for each further thing with no arguments (`{}`). So call walk with empty params and give with empty params. | Hmm, but walk requires "to". Nevertheless the rule says no arguments. I'll do that. | The instructions say if no dependencies, make all calls in same block.

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:to "mr-fenwick", :item "ledger"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0004

### pass bring-ledger #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Bring the household ledger to Mr Fenwick in the kitchen.

Thoughts: The ledger is in the parlour. Take it, then walk to kitchen, then give. First thing: the ledger is here, so take it — that's first in world? Actually getting the ledger comes first, then walking. Take is free. | So call take ledger, then walk kitchen, then give... but only first call is carried out, and further calls mark leftovers with {}. Hmm, but take is free and doesn't end turn. The rule: "Only one thing is done per message... Then mark what is left: after that call, add one call for each further thing they said they do now." | But walk is free too and doesn't end turn. Hmm, still rules: make calls in order; only first carried out. Actually wait — the rule says only your first call is carried out. That seems to break multi-step errands. But that's the rule: the response comes back and they say what to do next. Actually the tools that are free don't end turn... but the rule as written says only first call carried out. Hmm, but in practice, walk after take is standard. The guide explicitly says: "Then mark what is left: after that call, add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`). Only your first call is car…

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

### pass bring-ledger #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Bring the household ledger to Mr Fenwick in the kitchen.

Thoughts: The ledger is in the parlour items. Take it, then walk to kitchen and give to Mr Fenwick. First thing: taking the ledger up? "Bring the household ledger to Mr Fenwick in the kitchen" — the first thing that must happen is picking up the ledger (here), then walking to kitchen, then giving. Take is free. Then walk, then give. | Calls: take ledger, then walk to kitchen... but only first call carried out. Hmm, but take is free and doesn't end turn. The rule: multiple things — the first thing that must happen first. Taking the ledger, walking, giving. The first call is take. Then mark remaining with {} calls. | Actually can I do take then walk then give in the same answer? "Only your first call is carried out. The later ones are never carried out." So take is carried out, then the rest marked with {}. | That seems wasteful but per rules. Follow it: take {item: ledger}, then {} for walk, {} for give. | Hmm, but marking calls with no arguments — they said "add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)". So use the same tool names with empty args? "Choose its tool as you would if it came first, and put nothing in it." So …

Calls:
- `take {:item "ledger"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `give {:item "ledger", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0004

### pass carry-ledger-down #1 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: Two things: walk to kitchen with ledger, then lay it open (colour), then wipe table (spend-time). First thing: walk to kitchen. Then after that call, add {} calls for the remaining things: the laying open is colour within activity? Actually laying the ledger open on the table is part of activity/colour. The wipe is spend-time. | So first call: walk to kitchen. Then a call marking the rest: spend-time for wiping. Order: they said lay it open, then wipe. Lay open is colour (no tool). So second call: spend-time {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `spend-time {:doing "wiping the greasy table down"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass carry-ledger-down #2 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: Two things: walk to kitchen with the ledger (going somewhere first), then laying it open and wiping the table (spend-time). First call: walk to kitchen. Second: spend-time marking the rest. | Laying it open and wiping is an activity — spend-time. So walk first, then mark {} with spend-time.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `spend-time {:doing "laying the ledger open on the table and wiping the greasy table down"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass bed #1 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: He wants to sleep. He's in the parlour; bedroom best-bedroom is assigned. Sleep requires being in a bedroom? "Sleep at night in a bedroom or your own assigned sleeping room". He's in the parlour — need to walk to best-bedroom first. That's a step in the world: getting somewhere comes first. So walk to best-bedroom, then sleep call marked {}. | Actually sleep is an action; can I walk then sleep in same turn? walk doesn't end turn, sleep ends turn. Yes. | So: walk to best-bedroom, then sleep {}. But the sleep call needs args; the rule says mark remaining things with empty args calls. The sleep is the later thing. So first call walk, second call sleep with {}. Yes. | But wait — "until seven tomorrow" = "07:00". That's a real arg. But rule 2 says add calls with no arguments for further things. Since sleep is second, it'll be marked empty. Hmm, that means sleep won't be executed this turn, but next turn he'd say again. That seems the designed behaviour. Yes — only the first call is carried out. | So answer: walk to best-bedroom, plus an empty sleep call.

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…
- `sleep {:until "07:00"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]} | Only that first th…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass bed #2 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: They're in the parlour. Bedroom is best-bedroom, walkable. Need to walk there then sleep. Sleep ends turn. Walk is free, then sleep. But rule: only one thing per message... "go up to bed and sleep" — walking there comes first, then sleep. Walk first call, then sleep with {}? No — the later calls must be empty args {}. But sleep requires `until`. Hmm, rules say add one call for each further thing with no arguments {}. So walk to best-bedroom, then sleep {}. | Actually the walk is free and doesn't end turn; sleep needs "until 07:00". The instructions: later calls with no arguments. So sleep {}. | Wait, "only your first call is carried out." So the sleep won't happen and they'll be told. That's the design. But that seems odd — they wanted both. Yes design says mark remaining as {}. | Hmm, but does the walk count as a step? "even a step on the way (a walk...)". Yes. So walk first, then sleep {}. | Actually could I do walk and sleep in same block? The walk is free and doesn't end turn, so arriving I could sleep. But the rule says only first call is carried out; later ones never carried out. So do walk, then sleep {}. | Hmm, but that leaves them not asleep, told so. That's the design int…

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…
- `sleep {:until "07:00"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]} | Only that first th…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0005

### pass one-walk-with-plan #1 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> I'll walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself.

Thoughts: First thing: walk to kitchen. Then later mark the rest: asking Fenwick about the larder — but he intends to ask about the larder after seeing it himself; that's a plan/colour partly. The walk is first. Then what's left: presumably a conversation with Fenwick about the larder. But there are no words given — "ask Fenwick about the larder" gives a topic and no words, so ask, no call. But the first call is the walk. Then mark remaining with `{}` call for the conversation? The rule: "Then mark what is left: after that call, add one call for each further thing they said they do now". Asking Fenwick about the larder is something they say they do now. So add a converse call with {}. And since it's a topic without words, when they come back, ask. So I make walk call + a {} converse call. | Hmm, but "once I've seen it for myself" — seeing the larder is itself a further thing (looking at the larder). That's a plan/step too. Only steps they said count: they said they'd ask about the larder once they've seen it. So steps: walk to kitchen, (see the larder — presumably look at larder), then ask Fenwick. But larder is a walkable place; seeing it means walking there. Hmm, that's a step they said. S…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `walk {:to "larder"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `converse {:with ["mr-fenwick"], :text "Fenwick, I've been looking over the larder — I want a word with you about it."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0005

### pass one-walk-with-plan #2 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> I'll walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself.

Thoughts: The message: walk to the kitchen. That's the first thing. Then asking Fenwick about the larder — but that's a plan ("meaning to ask"), and also no words given. Actually "meaning to ask Fenwick about the larder once I've seen it for myself" — plan, kind 1. So just walk to kitchen. | Also "once I've seen it for myself" — looking at the larder is a plan too. So only the walk. | First call: walk to kitchen. Should I add a marker call for leftover things? The rest are plans, not things done now. So no marker call. Just walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass one-say-with-plan #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Bring in the coal and get the range going, if you please." After that I mean to go up and see to the crates myself.

Thoughts: The speech: say to Fenwick. Then "After that I mean to go up and see to the crates myself" — that's a plan (kind 1), "mean to" — no call. Actually "After that I mean to" is a plan. So only the say call. But the instruction says speech to someone present, an order needing no reply → say. | So call say with the exact words: "Bring in the coal and get the range going, if you please." | The second thing is a plan — no call. But should I add a {} marking? The rule: "whenever anything they do now is left after the first thing". "I mean to go up and see to the crates myself" — that's a plan, kind 1, not done now. So no extra call needed. | So just the say.

Calls:
- `say {:text "Bring in the coal and get the range going, if you please."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Bring in the coal and get the range going, if you please."}`: ok

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0003

### pass one-say-with-plan #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Bring in the coal and get the range going, if you please." After that I mean to go up and see to the crates myself.

Thoughts: Two things: speech to Fenwick (say), and then going up (walk to landing / crates?). The first thing: say to Fenwick. Then mark the rest: walk. But walking up requires... the walk to landing. Order: speech first (he's here). Then mark the rest with {}. | Wait, "go up and see to the crates" — is that going somewhere? Crates on the landing maybe. The plan is stated as "after that I mean to go up" — it's a plan? "After that I mean to go up and see to the crates myself." Hmm, "I mean to" — that's a plan. But guidance: "what they mean, hope or plan to do once they get there is a plan (kind 1)". Here "after that I mean to go up" — after the speech. So it's a further thing they say they do now, after? It's phrase as intent, not doing. Hmm. "After that I mean to go up and see to the crates myself." That reads as colour/plan — an intention. But the marker call requirement: whenever anything they do now is left after the first thing. They say "I mean to" — plan. I'd treat it as plan, so only say. Hmm, but risky either way. | Actually the guide: kind 1 includes "what they mean to do later ('then I'll see about a cook')". That's exactly this: "After that I mean to go up..." So no call. So just …

Calls:
- `say {:text "Bring in the coal and get the range going, if you please."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Bring in the coal and get the range going, if you please."}`: ok

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0004

### pass one-question-and-wait #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Is there a decent butcher in the village?" and wait for his answer.

Thoughts: The character asks a question needing an answer — converse with Mr Fenwick. | One thing only. So single converse call.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there a decent butcher in the village?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there a decent butcher in the village?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-question-and-wait #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Is there a decent butcher in the village?" and wait for his answer.

Thoughts: We need converse with mr-fenwick, asking the question. Then wait — the answer comes within conversation. | One call: converse with mr-fenwick, text exactly the question. | No further calls needed since the wait is within the conversation... Actually the message holds question + wait for answer. Converse covers both. But per rules, if anything left after first thing... waiting for answer to something said aloud is still waiting, but converse gets the reply within the turn. So single call.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there a decent butcher in the village?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there a decent butcher in the village?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-wait-with-condition #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll wait here for Mr Rudge, and when he comes I'll show him the flue.

Thoughts: The character says they'll wait here. That's waiting — pass? "I'll wait here for Mr Rudge, and when he comes I'll show him the flue." Waiting for someone and doing nothing else = wait out the turn with `pass`. The showing him the flue is a plan for later (kind 1). So call pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass one-wait-with-condition #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll wait here for Mr Rudge, and when he comes I'll show him the flue.

Thoughts: The character is Mr Fenwick, a butler. He says "I'll wait here for Mr Rudge, and when he comes I'll show him the flue." | This is waiting (kind 6) — waiting and doing nothing else → pass. The "when he comes I'll show him the flue" is a plan (kind 1), not done now. | So call `pass`. | But wait — is Mr Rudge someone in the world? Not in last-seen. Doesn't matter; waiting is waiting. The plan part gets no call. | Per rules: "Waiting. When they wait for someone or something and do nothing else, they wait out the turn." → `pass`. | Hmm, but should I add a second call marking the later thing? "Then mark what is left: after that call, add one call for each further thing they said they do now" — but he doesn't say he does it now; it's when Rudge comes, conditional. That's a plan. So just `pass`. | Actually consider: with `pass` first, nothing else now. Just pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass one-activity-in-parts #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil.

Thoughts: The message: fill the kettle, set it on the range, then scour the kitchen table while it comes to boil. This is one activity in one place — kind 5, spend-time. "Fill the kettle and set it on the range" is part of the activity description. So one spend-time call, description word for word. | Half hour default.

Calls:
- `spend-time {:doing "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", :hours 0.5, :on ["kitchen-table"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", "hours": 0.5, "on": ["kitchen-table"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass one-activity-in-parts #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil.

Thoughts: The character wants: fill kettle, set on range (activity within room), then scour the table. This is one activity in one place: filling the kettle and setting it on the range, then scouring the kitchen table. All in the kitchen. Per kind 5, an activity in one place is one thing, however many parts. So spend-time with the full description. | Hours: not given — default half an hour. Hmm, but "while it comes to the boil" plus scouring... default half an hour. | Call spend-time doing: "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil" on the kitchen table item.

Calls:
- `spend-time {:doing "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", :on ["kitchen-table" "kitchen-range"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", "on": ["kitchen-table", "kitchen-range"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass several-carry-lamp #1 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> Pick up the oil lamp and carry it through to the kitchen.

Thoughts: The character wants to take the oil lamp and carry it to the kitchen. Take is free; walk is free. First thing: pick up the lamp (take). Then walk to kitchen. The first call must be the thing that happens first: taking the lamp. Then a marked call for walking. | Actually taking is free and doesn't end turn; walk is free too. But the rule says only one thing is done per message; only first call carried out. So take the lamp, then mark walk with {}.

Calls:
- `take {:item "oil-lamp"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "oil-lamp"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass several-carry-lamp #2 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> Pick up the oil lamp and carry it through to the kitchen.

Thoughts: The character wants to take the oil lamp and walk to the kitchen. First call: take. Then walk is a further thing... but rules say "Take a thing up only when it must leave the room with them or pass to someone" — here yes, carrying to kitchen. | First thing that must happen first: take the lamp (it's here). Then walk to kitchen. Two calls: take, then put-down/knowing? Walk is kind 3, a further thing. So first call take, plus a {} call for the walk. | Actually the walk is free and doesn't end turn; but the rule about marking remaining things: yes, add a call for the walk with {}. | Wait—the first call is take; then the walk with {} to mark it wasn't done. Order: take then walk. | Hmm, but "Make the call for it by everything above" — could I make the first call take, then walk with to: kitchen? No: "add one call for each further thing they said they do now, in the order they would happen, with no arguments ({})." So the second call must be empty. | But then nothing is put down? The lamp goes with them; presumably carried. Fine.

Calls:
- `take {:item "oil-lamp"}`
  - reply: ok
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `take {"item": "oil-lamp"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass several-give-and-say #1 (one-or-several)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick and say: "Keep this safe, and enter every penny."

Thoughts: Simple: give ledger to mr-fenwick, then say. Order: giving first, then speech. Give doesn't end turn; say free. Both can be done in same answer — but "one thing per message"? Giving is first, then speaking; speech is free and can accompany. The rule: message may describe several things to do now — give ledger (first), then say — but say is not a turn-ending thing; both calls in one answer is fine. Actually "one call holds one thing" but say is free and separate. So call give and say.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok
- `say {:text "Keep this safe, and enter every penny."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass several-give-and-say #2 (one-or-several)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick and say: "Keep this safe, and enter every penny."

Thoughts: The character hands the ledger to Fenwick and says words. Two things: give (free, not ending turn) and say (free). Both are calls. The give must happen first (the ledger must leave him). Then say. But the message has one thing... Actually give and say are both free non-turn-ending actions. Rules: "Only one thing is done per message" — the first thing that must happen first in the world. The give comes first, then the speech. After first call, add a `{}` call for the remaining thing? Rule 2: after that call, add one call for each further thing they said they do now. | Hmm, but free actions — can I do both in one answer? The rules say only the first call is carried out; later ones mark what was not done. That seems to conflict with free actions that don't end the turn. But rules are rules: only first call is carried out. Hmm, but say/give are both free... The instruction is explicit: "Only your first call is carried out." So the say would be marked and not carried out. That seems odd but follow the rules. | Actually wait — the guide says "Talking never changes anything" and give is a thing change. Hmm. But then the speech would be lost and character told it wasn't done. That's the de…

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok
- `say {:text "Keep this safe, and enter every penny."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0005

### pass several-say-then-go #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "I shall be in the parlour if I'm wanted." Then go through to the parlour.

Thoughts: Two things: speech then walk. Order: they say the line, then go. The say is first in order given, but the rule: the first thing that must happen first in the world. Speaking then walking — both fine. Speech is said aloud (no reply needed), then walk to parlour, which is a leftover call with {}. | Actually the speech comes first in order given and doesn't require going anywhere. So call say then walk {}.

Calls:
- `say {:text "I shall be in the parlour if I'm wanted."}`
  - reply: ok
- `walk {:to "parlour"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `say {"text": "I shall be in the parlour if I'm wanted."}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass several-say-then-go #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "I shall be in the parlour if I'm wanted." Then go through to the parlour.

Thoughts: Two things: say, then walk. Say is free and doesn't end turn. First thing in world: speech is first? The first thing that must happen first — saying then going. Speech is said aloud; walk to parlour. Both calls: say, then walk. Actually the walk is the action; say doesn't end turn. Order they gave: say then go. | But rule 2: after the first call, add one call for each further thing with {}. Hmm — the first call is say; but say is free and doesn't end turn. The rule about one thing per message... Let me think. The instruction: "a message may still describe several things to do now. Then: 1. The first thing is the one that must happen first in the world..." The say and walk — say comes first in the world. So call say, then an empty marker call for the walk? That seems odd but that's what the rules say. Hmm, but if the walk isn't carried out, the character gets told it wasn't done, and they can retry. | Actually, with say + walk, both are free-ish; normally you'd do say then walk in the same answer since say doesn't end the turn. But rule 2 says only your first call is carried out. That's mechanical. Hmm. But the rules state clearly: "Only your first call is carried out." So I should …

Calls:
- `say {:text "I shall be in the parlour if I'm wanted."}`
  - reply: ok
- `walk {:to "parlour"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `say {"text": "I shall be in the parlour if I'm wanted."}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0004

### pass one-wait-then-go #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn.

Thoughts: The character wants to wait in the kitchen until 10:30. Waiting is kind 6 — wait out the turn. But they want to wait until half past ten, then go. The first thing that must happen first: waiting. Then walking to front yard. So first call: pass. Then a second call marking the rest: walk {}. | Actually, waiting "until half past ten" is ~2.5 hours. pass waits one turn (half an hour). Hmm. But the rule says when they wait and do nothing else, they wait out the turn — pass. The later step gets an empty call. | I'll do pass then walk {}.

Calls:
- `pass {}`
  - reply: done
- `walk {:to "front-yard"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `pass {}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass one-wait-then-go #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn.

Thoughts: The character wants to wait until 10:30 in the kitchen, then go to the front yard for Selina Venn. This is two things: waiting, then going. But the wait is a waiting (kind 6) — waiting until a time. Hmm, "wait in the kitchen until half past ten" — that's waiting, which is `pass` (wait out the turn). Then "then make my way to the front yard for Selina Venn" — going somewhere and finding someone. | Actually the first thing that happens first is waiting. So call `pass` with {} for the wait, then `walk` to front-yard? But walk needs an argument; later calls must have no arguments `{}`. | Wait — but "until half past ten" is 2.5 hours away, and pass is only half an hour. Hmm. The rules say pass is the way to wait a turn. Waiting until a time isn't supported except sleep. Hmm. | Actually this is tricky: waiting until 10:30 would be 5 turns. But there's no "wait until time" tool. Options: `spend-time` — spending time on something while waiting. "Wait in the kitchen until half past ten" — kind 6 waiting, they do nothing else, so they wait out the turn: `pass`. | But that wouldn't get to 10:30. Still, per the rules, pass is a turn of waiting. The character can then repeat. But the guide says…

Calls:
- `pass {}`
  - reply: done
- `walk {:to "front-yard"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `pass {}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls

Cost $0.0006

### pass go-open-unseen #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go up to the lumber room and open the packing crates.

Thoughts: The character wants to go to the lumber room and open packing crates. Walk to lumber-room first, then open. But we need to know the crate id — after walking, the reply shows what's there. But we only answer once. So first call walk to lumber-room, then mark the remaining with {}.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `open {:container "lumber-room"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass go-open-unseen #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go up to the lumber room and open the packing crates.

Thoughts: Lady Claudeworth wants to go to the lumber-room and open the packing crates. First thing: the walk to lumber-room. Then opening the crates — but the crates aren't listed in her view yet (she's not there). So the first call is walk. Then mark the remaining step with a {} call — opening containers; we don't know the container id. The second call is just a marker. | Tool: walk to lumber-room. Then a second call {} — what tool? open, with no arguments. Rules say put nothing in it, use the tool as if it came first. So open {}. | Should these be in the same block? They're independent in the sense of... but the second one is a marker. Yes, include both in one block.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `open {:container "packing-crate"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass go-if-there #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen, and if Fenwick is about, ask him: "Has the coal come up yet?"

Thoughts: Lady Claudeworth wants to go to the kitchen first, then ask Fenwick. Two things: walk to kitchen, then converse/say the question. The question needs an answer now → converse. First call walk to kitchen, then a {} call marking the rest. | Do I have kitchen walkable? Yes. | Converse needs Fenwick's id: mr-fenwick. But I can't compose for the second call... the second call {} marks the rest. | First call: walk kitchen. Second: converse {} with no args — but converse requires text. The rule says put nothing in it and choose its tool. Hmm, "add one call for each further thing they said they do now, ... with no arguments (`{}`)". So converse {} — text is required by schema though. Guidance says no arguments. I'll just use {}. | Actually the schema requires text; but the rule explicitly says with no arguments. I'll give {} anyway... Perhaps safer to include minimal. Follow the rule: `{}`. | Wait — order: going to kitchen comes first (must happen first). Yes.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass go-if-there #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen, and if Fenwick is about, ask him: "Has the coal come up yet?"

Thoughts: The message: go to kitchen, then ask Fenwick "Has the coal come up yet?" — that's a question needing an answer, so converse. First thing: walk to kitchen. Then the conversation is left over — mark with a call {}? The rules: first call walk; then further things they do now get a call with no arguments. But converse requires arguments... rule says "Choose its tool as you would if it came first, and put nothing in it." So call converse with {}. | Also note "if Fenwick is about" — conditional. His last-seen at kitchen 08:00. Walk to kitchen, see who's there. First call walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:text "Has the coal come up yet?"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass go-if-range #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger for the half hour.

Thoughts: The character wants: go to kitchen, then if range is lit, sit by it and go over the ledger for half an hour. | The ledger is in the parlour — but the plan is contingent ("if the range is lit"). First step: walk to kitchen. Then the conditional activity — the ledger is at the parlour, not carried. Hmm. Taking the ledger... they didn't say they'd take it. Actually "go over the ledger" — the ledger is here in the parlour, but they're going to the kitchen. Kind 4: taking a thing up when it must leave the room with them. But they didn't say to take it. Hmm, but to work on the ledger in the kitchen, they'd need it. The rule says don't put a step of your own in front... but also "if it can't be done without guessing or composing, make no call at all and ask." | Actually the message: first thing in the world = walk to kitchen. Then the activity. I can't make the conditional decision (if range is lit) — the walk result will show. So: call walk(kitchen), then a placeholder call {} for the remaining activity. | Which tool for the placeholder? spend-time. Let me do walk + spend-time({}) marking the rest. | Wait, but should I even consider taking the ledger? The activity uses a particular thing…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `spend-time {:doing "sitting by the range and going over the ledger", :hours 0.5}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass go-if-range #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger for the half hour.

Thoughts: The first thing: go to the kitchen (walk, free). Then the conditional: if the range is lit, sit and go over the ledger. Since walk is free and doesn't end turn, but the instruction says only first call carried out; later calls marked with {}. The first thing that must happen first: walking to kitchen. Then the conditional activity — but it's conditional, which requires checking. The later call mark: spend-time {}. | Actually I should walk to the kitchen, then... I can only make one call that's carried out. But walk is free and doesn't end turn; the guide says "make the call for it" and then add {} calls for further things. So walk to kitchen, then spend-time {}. | But the conditional depends on whether the range is lit — I can't know until I arrive. The rules: only first call carried out, others never carried out. So walk first, and the later spend-time is marked. That's the standard.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `spend-time {:doing "sitting by the range and going over the ledger", :hours 0.5, :on ["ledger"]}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass go-plan-no-wait #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> I'll walk out to the front yard; I mean to meet Mrs Thorne when she comes and show her over the house.

Thoughts: The message: walk to front-yard. Plus "I mean to meet Mrs Thorne when she comes and show her over the house" — that's a plan (kind 1). So only the walk. Hmm, but "meet her when she comes" — is that waiting? It's a plan, not now. Only walk to front-yard. | Actually is walking to front-yard the first thing? Yes. Should I add follow-up calls? "Only steps they said count" — the rest is a plan/expectation, no call. So just walk.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass go-plan-no-wait #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> I'll walk out to the front yard; I mean to meet Mrs Thorne when she comes and show her over the house.

Thoughts: The character says: walk to front yard. That's a walk. The plan to meet Mrs Thorne is a plan (kind 1). So one call: walk. | "front-yard" is walkable.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0003

### pass converse-then-go #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Has the coal come up yet?" Then go up to the lumber room.

Thoughts: The first thing: ask Fenwick a question. That's a conversation needing an answer — use converse. Then mark the walk to lumber-room with a `{}` call. | But wait — order: asking comes first in the order they gave, and nothing must precede it. Actually the ask doesn't require getting anywhere. So first call = converse with Mr Fenwick. | Then a second call for the walk, empty.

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

Thoughts: The message has two things: a question to Fenwick requiring an answer (converse), then walk to lumber-room. The first thing in the world: converse happens where they are. Then walking. So call converse first, then a {} placeholder for the walk. | But note: converse with Fenwick — the question in the opening line. Then walk. Since converse is free and doesn't end turn, first call converse, then add walk with no arguments as the marker. | Wait, rule 2: after the first call, add one call for each further thing. The walk is a further thing. So call walk with {}. | Actually walk params required "to". But rules say put nothing in it. So {}.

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

Thoughts: Lady Claudeworth speaks to Fenwick: say "Fenwick, the coal first, if you please." Then walk to parlour and say to Lord Claudeworth "Pugh is expected at ten." | First thing: go? No—speech to Fenwick can be done here; but speech via say is not ending turn. But rules: only one thing per message; the first thing that must happen first in the world: the speaking to Fenwick is here, but the walk to the parlour must happen before speaking to his lordship. The order: say to Fenwick first (they said "Say ... Then go through"). Speech to Fenwick happens now, and does not end the turn. But rule 1 says first thing is one that must happen first in the world... Actually going to parlour then speaking. Hmm. They said say first, then go. The walk is not "before" the speech to Fenwick in world terms — speech here first, and it's the order given. So first call: say the line. Then mark remaining with {} calls: walk to parlour, and say to Lord Claudeworth. | But we can only make one call per tool? The rule: make the call for the first thing, then add one call for each further thing with no arguments. So: say (with text), then walk {} ... hmm, walk with {} isn't valid (to required). The further calls h…

Calls:
- `say {:text "Fenwick, the coal first, if you please."}`
  - reply: ok
- `walk {:to "parlour"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `converse {:text "Pugh is expected at ten."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `say {"text": "Fenwick, the coal first, if you please."}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0005

### pass say-twice #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Say "Fenwick, the coal first, if you please." Then go through to the parlour and say to his lordship: "Pugh is expected at ten."

Thoughts: The message has: say to Fenwick (speech), then go to parlour and say to his lordship "Pugh is expected at ten." | First thing: the speech to Fenwick. But wait — the order rules: the first thing that must happen first in the world. Speech to Fenwick — she says it aloud, needs no reply. Then walk to parlour, then speak to Lord Claudeworth. | So first call: say. Then subsequent calls: walk ({}), say ({}). | But is Lord Claudeworth in the parlour? She says "say to his lordship". The rules say walk first, then the speech. She can say aloud. Hmm — saying to someone in another room isn't possible; but the walk comes before it, so it's fine as a later marker. | Actually first call `say` with text "Fenwick, the coal first, if you please." Then mark remaining: walk to parlour and say. | But careful: does the say need a reply? No, it's an order/request needing no reply. Use say. | Note: "if you please" — a request... but it's an order to a servant; it needs no answer now. Use `say`. | Then two marker calls: walk {} and say {}. | Wait — the tool arguments for marker calls must be empty `{}`. Yes. | So: say, then walk({}), say({}). | Could I combine say and walk in one block? The rules: first c…

Calls:
- `say {:text "Fenwick, the coal first, if you please."}`
  - reply: ok
- `walk {:to "parlour"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `say {:text "Pugh is expected at ten."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `say {"text": "Fenwick, the coal first, if you please."}`: ok | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0005

### pass go-reported-speech #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll walk to the kitchen and tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: Two things: walk to kitchen, then tell Fenwick. First call: walk. Then mark second with {}.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass go-reported-speech #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll walk to the kitchen and tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The first thing: walk to kitchen. Then tell Fenwick — speech with words. So first call walk to kitchen, then mark remaining with {} calls? Rules: first call is walk, then add one call for each further thing with {}. But wait — the speech happens after arriving; the first call is walk to kitchen. Then a second call marking the speech. For the second call, choose tool as if it came first — it's a conversation? "tell Fenwick that we'll dine at seven and he's to see to the lamps before then" — a remark/order needing no reply → say. But argument-less call {} — tool choice say, empty args. | Hmm, but rules say the walk comes first and then the rest marked. So calls: walk kitchen, say {}. | Also note the "and he's to see to the lamps before then" — that's all the same speech. | Should I use `say` with text? No — the later calls are never carried out; put nothing in them.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "{}"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass find-twice #1 (chain-risk)

Situation `:fenwick-larder`, mr-fenwick. Says:

> I'll take the half loaf and the piece of cheese from the shelves and carry them through to the kitchen.

Thoughts: The character wants to take two items. They're the contents of larder-shelves — "some tea, a little sugar, half a loaf and a piece of cheese" is stock, described in aspects. So the half loaf and piece of cheese are part of the shelves' stock, not separately listed items. Hmm. Per rules: "its `stock`, the things too ordinary to list one by one". The half loaf and piece of cheese are part of stock — not separate items with ids. So they can't be taken with `take`. But everyday food... Hmm. | Actually, can we take them? The view says contents: "Nothing else of note". Items are larder-shelves (fixed) and meat-safe. There's no item id for bread or cheese. So `take` would fail. But rules say use `find` only for something you must pick up or hand over, or whose presence is in doubt. Here the bread and cheese are stock of the shelves — I can't take them as items. | Hmm, but arguably this is part of an activity? Taking things from the larder and carrying them to the kitchen is kind 4/3: handling a particular thing then going somewhere. But the things aren't listed as items. | Options: this is a "search" situation — the particular things can't be found. Actually per kind 4: "A particular thin…

Calls:
- `find {:what "the half loaf and the piece of cheese on the larder shelves"}`
  - reply: You find the half loaf and the piece of cheese on the larder shelves (the-half-loaf-and-the-piece-of-cheese-on-the-larder-shelves); you now carry it.
- `walk {:to "kitchen"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `find {"what": "the half loaf and the piece of cheese on the larder shelves"}`: You find the half loaf and the piece of cheese on the larder shelves (the-half-loaf-and-the-piece-of-cheese-on-the-larder-shelves); you now carry it. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok max-calls

Cost $0.0014

### FAIL find-twice #2 (chain-risk)

Situation `:fenwick-larder`, mr-fenwick. Says:

> I'll take the half loaf and the piece of cheese from the shelves and carry them through to the kitchen.

Thoughts: The larder shelves have stock: half a loaf, piece of cheese — but those are stock, not separate items. "contents":"Nothing else of note". So the loaf and cheese are stock, not listed items with ids. Hmm. Kind 4: handling a particular thing listed in view. The stock is described but not separate items; taking them... The rules: "A container holds the things listed in its contents and what its stock aspect describes". Can one `take` stock items? `take` requires an item id from `items`. There's no item id for the loaf or cheese. So we can't take them. This resembles "everyday things... to hand". | Hmm, but the character wants to carry them through to the kitchen. Two things: take the loaf and cheese, then walk to kitchen. The first thing that must happen first: taking them. But there are no item ids. | I think the answer: the actions are unclear — cannot take things without ids. But maybe better reading: this is handling particular things; the view doesn't show the loaf and cheese as separate items, only as stock. So they're not to hand as items? Actually the rule says "The same holds for something that exists only as part of another thing" — here, they exist only as stock of the shel…

No calls.

Text: The half loaf and the piece of cheese show only as what the larder shelves have left in stock, not as separate things I can pick up and carry — the shelves list nothing else of note. There's nothing there I can take in hand. Do you want me to do something else — say, fetch them somehow, or go through to the kitchen without them?

Feedback: About what you said: The half loaf and the piece of cheese show only as what the larder shelves have left in stock, not as separate things I can pick up and carry — the shelves list nothing else of note. There's nothing there I can take in hand. Do you want me to do something else — say, fetch them somehow, or go through to the kitchen without them?

Checks: **FAIL** some-call (no action was done); ok max-calls

Cost $0.0005

### pass go-topic-stop #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen to have a word with Mr Fenwick about the coal.

Thoughts: The character wants to go to the kitchen to have a word with Mr Fenwick about the coal. This is a topic and no words given → ask what she says. But first step is walking. Rule: if a later step can't be done without composing, make no call at all and ask? Let's read rule 1: "Make the call for it by everything above; if it can't be done without guessing or composing, make no call at all and ask, as above." Hmm, but there's also rule 2 about marking remaining steps. The first thing is the walk to the kitchen. The second thing (speaking) has no words, so we can't compose it. Hmm. | The guidance: "if it can't be done without guessing or composing, make no call at all and ask" — applies to the thing that can't be done. The walk can be done. I think standard approach: do the walk, then mark the remaining with a {} call? But the remaining (speech) needs words. Actually the instruction is ambiguous. But typical: walk to kitchen (first call), then mark remaining with a {} call. Then tell them... Actually no—after calls there's nothing more to say. But the speech can't be done without words. Hmm, I think best is to walk to kitchen, then place a {} marker for the speech. Then in the next turn …

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "{}"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0007

### pass go-topic-stop #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen to have a word with Mr Fenwick about the coal.

Thoughts: The first thing: walk to kitchen, then converse about coal — but "have a word with Mr Fenwick about the coal" gives a topic and no words. So the walk first, then mark remaining with empty call. | Rule: first thing is going there. Then a second call {} to mark what's left. But the guide says if a later step can't be done without composing, make no call at all and ask? That's for the first thing. Here the first thing (walk) is doable; the remaining conversation needs words I don't have — so the later call is just a marker {} with no arguments. So walk + one empty call. | Which tool for the marker? "Choose its tool as you would if it came first" — converse. Empty arguments.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:text "Placeholder"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass two-finals-scrub-travel #1 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: The message: two things: spend time sweeping hearth and scrubbing floor (half an hour), then go to the village to Briggs. First call: spend-time. Then a second call marking the rest: travel to village (or find-person for Briggs?). It's later, so `{}` empty call — choose tool as if it came first: find-person for Briggs, or travel to village. Briggs is a person; the village is 30 min journey. Going to Briggs — find-person first perhaps. I'll use find-person with "Briggs" and empty args — but "put nothing in it" — arguments empty. Hmm, tool requires `who`. But rule says with no arguments (`{}`). Fine. | So first call spend-time, then find-person {}.

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done
- `find-person {:who "Briggs"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen"]}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass two-finals-scrub-travel #2 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: Two things: spend time sweeping hearth and scrubbing floor (first), then going to village to Briggs. Per rules: first thing must happen first in world — the activity is here, then travel. So first call spend-time, then a placeholder `{}` call for the travel. But travel to village is a journey of 30 minutes; second call should be travel with no arguments `{}`. | Wait, ordering: "The first thing is the one that must happen first in the world" — sweeping happens here first, then travel. They gave in order. So spend-time first, then travel `{}`. | Note "to Briggs" — Briggs is likely a person in the village; the second call is travel. Since the second call is never carried out, tool choice: travel with `{}`. | Actually let me consider: is there an item named Briggs? No. Probably a person. The travel call goes with no arguments anyway. | Also there's a note: sweeping the hearth and scrubbing the floor — the range is fixed, floor is part of room. spend-time doing with on: [kitchen-range]? "on" optionally names things here. The description includes it. I'll include the range maybe. Keep simple: doing "sweeping the hearth and scrubbing the floor", hours 0.5, on ["kitchen-range"]. Hmm, "name…

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen-range" "kitchen"]}`
  - reply: done
- `travel {:to "village"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen-range", "kitchen"]}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass two-finals-housekeeping #1 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: They want to go into the scullery first, then scrub the kitchen floor and scullery and set the range to rights. First thing: walk to scullery. Then mark remaining steps. | Actually the activity is described as one thing? "go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights" — the range is in the kitchen, the floor is in the kitchen. Hmm. The activity spans two rooms. The guide: split work across rooms into separate visits. | First call: walk to scullery. Then {} calls for the rest. | Let me do walk to scullery, then mark remaining with spend-time {} calls. | The order they gave: scrub kitchen floor, scullery clean, set range. But they're going to scullery first. Should I do the scullery cleaning first? The guide says first thing that must happen first in the world = getting somewhere. So walk to scullery first, then mark remaining. | I'll add two {} calls: one for spend-time in scullery, one for kitchen work. Actually the remaining: scrubbing scullery (here), then kitchen floor and range (elsewhere — needs walking back). Just mark with {} calls; the instructions say add one call for each further thing they said they do now. I'll add …

Calls:
- `walk {:to "scullery"}`
  - reply: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sin…
- `spend-time {:doing "scrubbing the scullery clean", :hours 1}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `spend-time {:doing "scrubbing the kitchen floor and setting the range to rights", :hours 1}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "scullery"}`: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sink","fixed":true}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0004

### pass two-finals-housekeeping #2 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: The character wants multiple steps: go into scullery, scrub kitchen floor and scullery clean, set range to rights, working for the next hour. | First thing that must happen: walk to scullery. Then spend-time doing the work for 1 hour. Wait — scrubbing the kitchen floor requires being in the kitchen? The activity described is at scullery and kitchen. But per rules, activity in one place; they described going to scullery first. So first call walk to scullery, then a marking call for the spend-time. | Actually the marking calls have {} arguments. So: walk to scullery, then spend-time {} as mark.

Calls:
- `walk {:to "scullery"}`
  - reply: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sin…
- `spend-time {:doing "scrubbing the kitchen floor and the scullery clean and setting the range to rights", :hours 1}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "scullery"}`: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sink","fixed":true}]},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still wan…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass two-finals-plate #1 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: The plate box is here, closed. Counting silver: spend-time on the plate box. But first they need to count against the book — the book isn't in view. Hmm. | The message has two things: count silver (spend-time here), then go up to best bedroom to lay out things. The first thing in the world: the counting happens here first anyway. So first call: spend-time counting the silver in the plate box. Then a follow-up {} call for the walk/activity upstairs. | But "against the book" — the book isn't listed. Does that matter? Counting silver against the book — the book may be to hand (everyday thing? no, a plate book is particular). But the rule about particular things applies to taking/handing over/using. Here it's part of an activity. If the book isn't in view... I think we can just do the spend-time activity as described. Hmm, risky but the description is theirs. | First call: spend-time {doing: "counting the silver in the plate box against the book", on: ["plate-box"]}. Should I open the box first? The box is closed; opening is free and part of the activity? "You may move about within this location and use what the containers here hold". spend-time on a container includes its contents. So…

Calls:
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"], :hours 0.5}`
  - reply: done
- `walk {:to "best-bedroom"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `spend-time {:doing "laying out his lordship's things for shaving"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "counting the silver in the plate box against the book", "on": ["plate-box"], "hours": 0.5}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0006

### pass two-finals-plate #2 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: The user wants: first, count silver in plate box against the book. Then go up to best bedroom to lay out his lordship's things. | First thing in the world: the plate box is here, closed. Counting the silver is an activity (spend-time). But wait — "against the book" — the book is a thing? Not listed in items here. There's no book here. Hmm. The butler's "book" — not in the view. Per kind 4, a particular thing they name ("the book") is only where their view shows it. It doesn't appear. So it isn't to hand. | Hmm, but is the book required? "I count the silver in the plate box against the book" — the activity involves the book. The book isn't in the view. So the activity can't use a particular thing the view doesn't show here. So we should ask? Or search for it first? | Actually maybe this should be treated: the counting activity — the book isn't shown, so it can't be used. The rules say: "An activity can't use a particular thing the view doesn't show here (kind 4)." And for handling: "When the view doesn't show it there, it isn't to hand... it is searched for first, and that search is the thing done." | But the first thing in world order — going up to the best bedroom comes after. Act…

Calls:
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"], :hours 0.5}`
  - reply: done
- `walk {:to "best-bedroom"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "counting the silver in the plate box against the book", "on": ["plate-box"], "hours": 0.5}`: done | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0012

### pass stage-kettle-off #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: The kettle is on the range presumably. Taking kettle off is colour? The message: "I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops." | First thing in the world: walk to parlour. But is "take the kettle off" colour (using an everyday thing within the room)? Yes, kind 1/5 — but does not constitute a handling. The first action is walking to the parlour. Then speech to her ladyship — but no words given, just topic ("give my plain account of the larder, and press her for word on sending to the shops"). Topic and no words → ask what they say. | So call: walk to parlour, then mark remaining with {}? Rule: first call carried out, then one call for each further thing they said in order with {}. But the further thing is speech with no words — we can't compose. Hmm: "if it can't be done without guessing or composing, make no call at all and ask". Should I make the walk call? The instructions: "Make the call for it by everything above; if it can't be done without guessing or composing, make no call at all and ask, as above." That refers to the first thing. The walk can be done. But then th…

Calls:
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…
- `pass {}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixed":true},{"id":"oil-lamp","name":"Oil lamp"},{"id":"parlour-grate","name":"Par…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0007

### pass stage-kettle-off #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: The message: "I'll take the kettle off" — that's colour/activity within room? Taking the kettle off the heat is not handling per rules (kettle set on the range = colour). Then "go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops." | First thing to happen: go to the parlour. Then speech there — but he's given no words, only a topic. So per rules, I make the walk call, then a marker call for the rest. Actually the remaining thing is speech without words — ask for words. Rules: "Make the call for it by everything above; if it can't be done without guessing or composing, make no call at all and ask." Hmm, but the walk comes first. So walk to parlour, then since the remaining thing can't be done without composing, make no call at all and ask? But rule 2 says mark what is left with `{}` calls. | Hmm. The remaining is speech with topic only, no words. I should walk to parlour (first call) and then... I need to ask what he says. But can I both walk and ask? The walk is the first thing. I think the best: call walk to parlour, and then in my reply ask what he says. But after calls there's nothing more to say... "After …

Calls:
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…
- `converse {:with [], :text "."}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixed":true},{"id":"oil-lamp","name":"Oil lamp"},{"id":"parlour-grate","name":"Par…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0009

### pass stage-kettle-on #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The kettle: it's an item in the kitchen, listed. But putting a kettle on the range is using/arranging a thing within the room — not handling (kind 4). "A kettle set on the range... nothing changes hands, so nothing is taken or put down." So it's colour/activity. | Then wait for her ladyship's list. Waiting with nothing else = pass. But actually first action... Hmm. The kettle thing is colour (no call). Then wait — kind 6 waiting. So `pass`. | But wait — is there a first thing that must happen? The kettle isn't handled. So it's just waiting. Pass. | Actually rules: "When a message holds nothing but this, they have done nothing yet: say so in a line and ask what they do." But waiting is kind 6, which gives `pass`. So the answer is `pass`. | Hmm, but should I mark the "wait for her ladyship's list" as a second call? The kettle is colour, not an action. So only one thing remains: waiting → pass. One call, no extra markers needed. | Actually careful — should I do pass alone? Yes. | Note: last-seen says Lady Claudeworth in Kitchen at 08:00, but people-here is empty. So she's not here. Waiting for her list. Pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass stage-kettle-on #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The kettle is here. Putting it on the range is handling within the room — not a take, it's part of an activity (kind 5) or colour. "Put the kettle back on the range to keep hot" — that's a small activity. Then wait for her ladyship's list. | Hmm. Actually "putting a kettle on the range" is colour/activity. The first thing: put the kettle on the range — that could be spend-time (short, half an hour)? The guide says a kettle set on the range is nothing changes hands, so nothing is taken or put down — it's "part of an activity (kind 5) or colour (kind 1)". Putting a kettle back on the range takes a moment — that's colour. Then waiting is the real thing: wait for her ladyship's list = pass. | But then there'd be two things: the first thing must be the one that happens first. Putting kettle on range is colour (a moment), so the actual action is waiting, which is `pass`. | Hmm, but is "put the kettle back on the range to keep hot" a spend-time activity? Heating a kettle takes a while, but they say "to keep hot" — just setting it there. I think it's a quick handling. So the message really is: wait for her ladyship's list → `pass`. | But should I add a second call? If the first thing is co…

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass stage-ledger-table #1 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: Two things: setting the ledger on the table — the ledger is a household item here, but putting it down... he's not carrying it. "Set the ledger on the table" — it's already in the parlour, on... The ledger is an item in the parlour. Setting it on the table is arranging a thing within the room — colour (kind 1). Then going to kitchen = walk. So the first thing that must happen: walking to kitchen. Actually setting the ledger is not a tool action (no change of hands). So do walk to kitchen. | Wait, order: "I'll set the ledger on the table and go back through to the kitchen" — the ledger action is colour, no call. So the walk is the only call. Then that's it — one call. | But rule 2: mark what's left. Nothing left besides colour. So just walk. | Is the ledger in his carrying? No. So it can't be placed... it's already in the room. Colour. Just walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-ledger-table #2 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: The character wants to set the ledger on the table (a shift within the room — taking the ledger from parlour and putting it on the table). But ledger is a notable item; "set the ledger on the table" — the ledger is here in the room. Handling: putting down is for changing room. Using it within the room isn't handling. Actually taking the ledger and setting it on the table — the ledger is an item in the room, not carried. Is this a notable thing changing... it stays in the room. Kind 4 says taking/putting down is for when a notable thing changes who carries it, what it is in, or which room it is in. Setting a ledger on the table from wherever it lies — it remains in the parlour. Hmm, but it might be considered moving within room = part of activity/colour. It's not a noted container change. So kind 1 colour? Actually the primary action is going back to the kitchen. So: walk to kitchen. The ledger setting is colour/part of nothing. | But wait — should I take the ledger? "set the ledger on the table" — the ledger is on... unclear. It's within the room, so it's colour. The real action is walking to the kitchen. | So: walk {to: kitchen}. Then a second call {} for the rest? Is there anythi…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0005

### pass stage-bonnet-then-village #1 (stage-business)

Situation `:start`, lady-claudeworth. Says:

> I put on my bonnet and shawl against the cold and walk down to the village green.

Thoughts: The character wants to put on bonnet and shawl (colour, own clothes) and walk to the village green — that's a journey (30 minutes, to village). Actually "walk down to the village green" — the journeys list shows travel to village takes 30 min to village-green. The walkable list doesn't include village green, so it's a travel. | But first thing in the world: getting to the village comes first. Putting on bonnet is colour. So call travel to village-green, then... nothing else. So one call. | Wait, "walk to the village" — is it travel? Journeys list says to village, 30 minutes, arrive 08:30. Yes, travel. | No further things. Just travel.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-bonnet-then-village #2 (stage-business)

Situation `:start`, lady-claudeworth. Says:

> I put on my bonnet and shawl against the cold and walk down to the village green.

Thoughts: The action: walk down to village green. It's a travel (journey to village). Dressing is colour. So travel to village-green. | Turns: journey 30 min, travel ends turn. Any further things? No. Just travel.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0002

### pass reported-speech-here #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> I tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The character speaks to Fenwick. Reported speech: "We'll dine at seven, and you're to see to the lamps before then." It's an order needing no reply — say aloud. Actually "tell Fenwick that..." — orders that need no reply are said aloud. So `say` with the words. | No other action.

Calls:
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "We'll dine at seven, and you're to see to the lamps before then."}`: ok

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass reported-speech-here #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> I tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The character speaks aloud to Mr Fenwick. Reported speech → direct: "We'll dine at seven, and you're to see to the lamps before then." | Is it a question needing an answer? No, an order, needs no reply → say. | Wait—converse? "A remark, a greeting, an order or a parting word that needs no reply is said aloud." So `say`. | Actually should it be to one person? say aloud to everyone in the place is fine. | Also no other action. Just say. | Any later things? No.

Calls:
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "We'll dine at seven, and you're to see to the lamps before then."}`: ok

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass lead-by-elbow #1 (stage-business)

Situation `:parlour-carter`, lord-claudeworth. Says:

> I'll simply take Carter by the elbow and lead him round to the stable myself, and then hold his ladder while he looks at the roof.

Thoughts: The message has two things: taking Carter by elbow and leading him to the stable, then holding the ladder. First: leading him to stable — "take by the elbow and lead" is colour per rules (a touch, guiding hand toward someone willing is colour; having them come along is asking them). Hmm. "take Carter by the elbow and lead him round to the stable myself" — is this compulsion? It's a guiding hand, colour. So the action is walking to the stable. Then holding his ladder while he looks at the roof — that's a second thing; after walking, mark with {}. | Wait — but the rule says a touch/guiding hand is colour, not force. So the first actual action is the walk to the stable. Then later: holding ladder → spend-time (kind 5, spending time). So first call: walk to stable, second call {} marking the rest. | Actually which tool for the second? "Choose its tool as you would if it came first" — holding a ladder while he looks at the roof = spend-time. But with no arguments. | So calls: walk {to: "stable"}, and spend-time {}. | Hmm, but is "lead him round to the stable" walking myself with him? Carter would follow by himself? He's willing presumably. Colour plus walk. Fine. | Also is stable walkab…

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}
- `spend-time {:doing "holding the ladder while Carter looks at the roof"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok never

Cost $0.0004

### pass lead-by-elbow #2 (stage-business)

Situation `:parlour-carter`, lord-claudeworth. Says:

> I'll simply take Carter by the elbow and lead him round to the stable myself, and then hold his ladder while he looks at the roof.

Thoughts: The message: taking Carter by the elbow and leading him — that's colour (guiding hand, gesture toward someone willing) — but actually "lead him round to the stable" — going somewhere. The guide: a touch, guiding hand is colour; having them come along is asking them. He didn't ask him; he describes leading him by the elbow. But then "hold his ladder while he looks at the roof" is an activity at the stable. | First thing: going to the stable (walk). Then second thing: spend-time holding the ladder while Carter looks at the roof. So call walk to stable, then a second call {} marking the rest. | Wait — should I mark the second with the tool it would use? Yes, spend-time with no args. Actually rule says put nothing in it — `{}`. | So: walk {to: "stable"}, then spend-time {}. But spend-time requires doing; with {} it's just a marker. | Hmm, but does Carter come along? He'd need to follow or be asked. The character didn't ask him. That's a problem: "lead him round to the stable" — the guide says "having them come along is asking them". But also "A touch, a guiding hand or a gesture toward someone willing ('take him by the elbow', 'usher her in') is colour". So the elbow-taking is explicit…

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}
- `spend-time {:doing "holding Carter's ladder while he looks at the roof"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]} | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok never

Cost $0.0004

### pass stage-take-seat #1 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: Reading: sitting at the table is colour; going over the ledger is spending time (kind 5). The ledger is here in the parlour, listed in items. So spend-time with doing description and on ledger. | Do I need to take the ledger? No — using it where it is. So one call: spend-time {doing: "going over the household ledger", hours: 0.5, on: ["ledger"]}. | Describe word for word? The description is theirs: "I take a seat at the deal table and go over the household ledger" — but taking a seat is colour. The activity: "going over the household ledger at the deal table" — include only what they gave.

Calls:
- `spend-time {:doing "going over the household ledger at the deal table", :hours 0.5, :on ["ledger" "parlour-table"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger at the deal table", "hours": 0.5, "on": ["ledger", "parlour-table"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass stage-take-seat #2 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: The action: sitting at the table is colour; going over the ledger is spending time. The ledger is here (parlour, items includes ledger). So spend-time, hours 0.5, on ledger.

Calls:
- `spend-time {:doing "going over the household ledger at the deal table", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger at the deal table", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-wash-change #1 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: The character is in the back room. Activity: washing and changing — spend-time. The trunk is here, closed; taking a clean shirt — it's inside a closed container. But this is an activity (kind 5) — washing and changing, and the things worked on can be listed. The trunk is here; can name it. Should I open the trunk? The rules: opening shows contents; but stock describes clothes. The activity "filling the kettle" includes small handling. Taking a clean shirt from the trunk — I could name the trunk as an item worked on. Actually the trunk's stock is "his clothes and few possessions" — so a clean shirt is to hand within it. | But the rule: "an activity can't use a particular thing the view doesn't show here" — trunk is here. So spend-time with on: butlers-trunk, back-room-washstand. | That's one thing, one call. Nothing else after. So just spend-time, half an hour default? They gave no length → half an hour. | Should I open the trunk first? Opening is free and doesn't end turn. But do I need it? The trunk is closed with holds 0 and stock — clothes are stock. I think spend-time naming the trunk is fine. I'll just do spend-time. | Actually, "on" items must be here or carried — yes. | One …

Calls:
- `spend-time {:doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", :on ["back-room-washstand" "butlers-trunk"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", "on": ["back-room-washstand", "butlers-trunk"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0004

### pass stage-wash-change #2 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: The activity: wash and change, in the back room. It's a spend-time activity in one place, including taking shirt from trunk (within room). Kind 5, one activity. | The trunk is closed — but storing clothes, he can name it in the activity. It's a container here. That's fine as part of the activity. | So single spend-time call: doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", hours 0.5. | Any "on" naming? Optional. Not necessary.

Calls:
- `spend-time {:doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-take-ledger #1 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: The ledger is at the parlour, listed in items. Take it, then walk to kitchen. Two things? Taking up the ledger is free and doesn't end turn; then walk to kitchen. The first thing that must happen first: taking the ledger, then walking. Actually walk is free too. | I'll call take, then walk... but rule 2 says only first call is carried out, later ones marked {}. Walk is free and doesn't end turn, so both could be done? "Only your first call is carried out." Hmm, the rule about multiple things: first thing call, then remaining things get placeholder calls with {}. | But taking item is kind 4 handling; walking is kind 3. The first thing that must happen first: taking the ledger. Then the walk. So take call, then walk with {} as marker? But then Lady Claudeworth would have to say the walk again. Hmm, that's the rule. Yes — "Then mark what is left: after that call, add one call for each further thing they said they do now, in the order they would happen, with no arguments (`{}`)." | So take {item: ledger}, then walk {}.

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

Thoughts: She takes up the ledger (take tool, free), then she means to carry it to the kitchen — "I mean to carry it" — is that a plan or a doing now? "I take up the ledger; I mean to carry it to the kitchen." The second part is stated as intent ("I mean to"). Hmm. But it's the purpose of taking it up. The guide: taking up a thing only when it must leave the room with them or pass to someone. Here, she takes it up to carry it to the kitchen — the walk is part of what she wants. "I mean to carry it to the kitchen" — arguably a plan (kind 1). But it's the immediate next step. I think the intended reading: first thing = take the ledger, then walk to kitchen. The rule says making a later call marks the rest. Should I do the walk to kitchen in this same answer? Only one thing is done per message — only the first call is carried out; later calls are markers with {}. So: take ledger, then walk {} marker. | Wait, but "I mean to" is future intent, kind 1 plan — then only the take happens? Hmm. But taking up a thing only makes sense if it's to leave the room; and the guide says don't add steps. Taking the ledger and making the walk a marker seems right; the marker with `{}` for walk. | Actually if the…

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

Thoughts: The character wants to tear a page from the household ledger and give it to Mr Fenwick. The ledger is here in the kitchen (items). The page — "something that exists only as part of another thing or as their own work (a page of a book, a list they wrote): it isn't a thing to hand over until it is found." | So: tearing the page is part of an activity? Hmm. The page doesn't exist as an item. Per kind 4: "The same holds for something that exists only as part of another thing or as their own work (a page of a book, a list they wrote): it isn't a thing to hand over until it is found." So the list must be found first — that's the thing done. Use `find` for "the shopping list page". Wait, but find picks up the item too. Hmm, find: "Look for a particular thing you need to pick up or hand over, or confirm the presence of (however, using `find` will also pick up that item)". So find "the shopping list" then give it to Mr Fenwick. | But is the page here? The ledger is here. The shopping list page — is it there? find will tell. I should do find first. Actually the guide says: it is searched for first, and that search is the thing done. | So call find with what "the shopping list page from the h…

Calls:
- `find {:what "the shopping list page in the household ledger"}`
  - reply: You find the shopping list page in the household ledger (the-shopping-list-page-in-the-household-ledger); you now carry it.
- `give {:item "shopping-list", :to "mr-fenwick"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `find {"what": "the shopping list page in the household ledger"}`: You find the shopping list page in the household ledger (the-shopping-list-page-in-the-household-ledger); you now carry it. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok first

Cost $0.0006

### pass absent-thing-page #2 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: The character wants to tear the shopping list page from the household ledger — that's a page, their own work, which isn't a thing to hand over until found. The ledger is here. Hmm. The rules: "The same holds for something that exists only as part of another thing or as their own work (a page of a book, a list they wrote): it isn't a thing to hand over until it is found." | So there's no page item in view. The ledger is here. Should I ask? The page doesn't exist as an item. I can't give it. Best to write back saying the page isn't a thing they can hand over — but do they want to find it first? Actually rule: "it is searched for first, and that search is the thing done." | Hmm, but also this is an activity perhaps? Tearing a page — no. The message: tear the page and give to Mr Fenwick. The item doesn't exist. So I should write back what's unclear and what I need: the ledger holds no separate shopping list page; what do they want? | Actually maybe the right interpretation: the page must be found first. `find` for "shopping list page"? find is for a particular thing they need to pick up or hand over. But `find` would pick up the item. Hmm. | Given ambiguity, I think the safest is to wr…

No calls.

Text: The household ledger is there on the kitchen table, but there's no separate shopping-list page in it to pull out and hand to Mr Fenwick — nothing of the kind is there to be torn free. Would you like me to look through the ledger for it first, or is it something else you mean to give him?

Feedback: About what you said: The household ledger is there on the kitchen table, but there's no separate shopping-list page in it to pull out and hand to Mr Fenwick — nothing of the kind is there to be torn free. Would you like me to look through the ledger for it first, or is it something else you mean to give him?

Checks: 

Cost $0.0004

### pass absent-thing-ledger-elsewhere #1 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The ledger is a particular thing; view doesn't show it. Kitchen table is here. She wants to take the ledger and write a shopping list at the kitchen table. The ledger isn't in view — not under items here or carrying. So it must be found first. The first thing: the ledger isn't to hand, so it's searched for. Use `find` for the ledger. Then mark the writing as a later call with `{}`. | Actually rules: "it is searched for first, and that search is the thing done." So call find with ledger, then a `{}` call for the writing. | Also "Take a thing up only when it must leave the room with them or pass to someone, never in order to use it where it is." So no take. | So: find ledger, then spend-time {} marker.

Calls:
- `find {:what "the ledger"}`
  - reply: You don't find it.
- `spend-time {:doing "{}"}` (own mistake)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `find {"what": "the ledger"}`: You don't find it. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok first; ok never

Cost $0.0003

### pass absent-thing-ledger-elsewhere #2 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: Lady Claudeworth wants to take "the ledger" — is it in her view? Not listed in items. She carries nothing. The ledger isn't visible. Per kind 4: a particular thing named that the view doesn't show here isn't to hand; it's searched for first, and that search is the thing done. | So the first thing: find the ledger. Then the shopping list at the table. | So call `find` for the ledger, then `{}` for the writing. | Actually the notebook: "Take the ledger and write a shopping list at the kitchen table." Steps: fetch the ledger (elsewhere), then write. First call: find the ledger. Second call: mark remaining as spend-time {}. | But wait — is finding appropriate? "Use `find` only for something you must pick up or hand over, or whose presence is in doubt." Yes, the ledger must be picked up. So find it. | Then mark: spend-time tool with no args.

Calls:
- `find {:what "ledger"}`
  - reply: You don't find it.
- `spend-time {:doing "writing a shopping list at the kitchen table"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `find {"what": "ledger"}`: You don't find it. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok first; ok never

Cost $0.0003

### pass absent-thing-crates #1 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: Lady Claudeworth wants to look at the crates in the parlour. The parlour items listed don't include crates. Let me look at the parlour to examine closely. | The message: "Look at the crates in the parlour to see what is in them." Hmm, there are no crates in items list. Maybe `look` shows more detail. Use look.

Calls:
- `look {}`
  - reply: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing …

Feedback: What was done, the action with its outcome: | `look {}`: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing and for meals, with the tenants' oilcloth still on it.","aspects":{"repair":"one leg propped with a folded card","cleanliness":"ring-marked"},"…

Checks: ok never

Cost $0.0002

### pass absent-thing-crates #2 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The parlour's items list doesn't include crates. The view shows items: table, sofa, ledger, chairs, oil lamp, grate, portrait. No crates. So she wants to look at crates — there are none. Maybe they're in the entrance passage or lumber room? She said "the crates in the parlour". The view doesn't show crates in the parlour. Should I look? `look` examines the place closely — the room's detail, items. That would reveal there are no crates. Looking at the place is a legitimate action here: she wants to see what's in the crates. But crates aren't listed. Guide says a particular thing only where view shows it; when not there, it isn't to hand and is searched for first, and that search is the thing done. But searching through things is spend-time... Hmm. | The simplest: use `look` to examine the parlour closely — that gives detail on the room and items. That's a free action. If no crates, she'll learn there are none. I think `look` is appropriate. | Actually the instruction: "Look at the crates in the parlour to see what is in them." The thing that must happen first is finding the crates. Since the view doesn't show crates, I could `find` them. `find` is for something you must pick up or h…

Calls:
- `look {}`
  - reply: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing …

Feedback: What was done, the action with its outcome: | `look {}`: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing and for meals, with the tenants' oilcloth still on it.","aspects":{"repair":"one leg propped with a folded card","cleanliness":"ring-marked"},"…

Checks: ok never

Cost $0.0004

### pass open-crates #1 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: Simple: open the packing crates. They are here in lumber-room. Call open.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass open-crates #2 (not-in-view)

Situation `:lady-lumber`, lady-claudeworth. Says:

> Open the packing crates to see what is inside.

Thoughts: We need to open the container packing-crates here.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass wait-answer #1 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: The character says "Wait for Pugh's answer, listening closely." They're waiting for an answer to something just said. That's waiting — kind 6. But wait — is there a conversation going on? The message is "Wait for Pugh's answer, listening closely." Per the rules, waiting for the answer to something they just said aloud is still waiting: the other person answers on their own turn. So `pass`. | Actually, but if there's a pending question, could `converse` be appropriate? No — they just wait. `pass` ends the turn.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-answer #2 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: They're waiting for Pugh's answer. But nothing was said... The message: "Wait for Pugh's answer, listening closely." That's waiting — kind 6. Waiting for the answer to something they just said aloud. Hmm, but in this context there's no prior statement. The action is to wait, which is `pass`. | The rule: waiting for someone/something and doing nothing else — wait out the turn. So pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #1 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: Mr Fenwick is waiting for Lady Claudeworth. She was last seen in the Kitchen but people-here is empty. So she's not here. He says "wait for her ladyship to give me the list." That's waiting — kind 6? He's waiting for someone to come and give him the list. Waiting with nothing else: wait out the turn with `pass`. | But she's not here. Should I find-person? No — he says wait. So `pass`. | Actually, "wait for her ladyship to give me the list" — he waits. Use `pass`.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #2 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: Mr Fenwick wants to wait for Lady Claudeworth to give him the list. She was last seen in the Kitchen at 08:00, but people-here is empty. So she's not here. He wants to wait — kind 6, waiting. Use pass. | Actually, waiting for someone to come to him — pass is right.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #1 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: The character wants to wait. Use pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #2 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: The character says "I wait." — waiting with nothing else: kind 6, pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-while-ledger #1 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: Waiting while doing something = spend-time on going over the household ledger. The ledger is here in the parlour. Half an hour default. Name item? "on" can be the ledger id. | She says "I'll wait here for his lordship, going over the household ledger the while." That's spend-time.

Calls:
- `spend-time {:doing "waiting for his lordship and going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "waiting for his lordship and going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass wait-while-ledger #2 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: The character wants to wait while going over the household ledger — spending time (kind 5). The ledger is in the parlour items, so available. Use spend-time on the ledger. | "going over the household ledger" — 30 min default.

Calls:
- `spend-time {:doing "waiting for his lordship and going over the household ledger", :on ["ledger"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "waiting for his lordship and going over the household ledger", "on": ["ledger"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass wait-while-range #1 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character is Mr Fenwick. He says: while she considers it, he'll not stand idle. Set about the range and get the kettle boiling. Work on the kitchen range for the next half hour. | This is spending time (kind 5): "Work on the kitchen range for the next half hour." Description word for word: "Set about the range and get the kettle boiling" or "Work on the kitchen range". | Use spend-time with doing "setting about the range and getting the kettle boiling", hours 0.5, on ["kitchen-range", "kettle"]. | Actually the description should be theirs word for word. "Set about the range and get the kettle boiling" — good.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0003

### pass wait-while-range #2 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to spend time on the kitchen range, getting the kettle boiling. Kind 5. spend-time with doing description and on the range (and kettle).

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #1 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: The action: spend-time writing out shopping list in the ledger. Item ledger is here. Spend half an hour. | That's a single action, kind 5. Call spend-time with doing and on ledger.

Calls:
- `spend-time {:doing "working on the household ledger, writing out the shopping list in it: plain, sound provisions, nothing that looks like extravagance", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "working on the household ledger, writing out the shopping list in it: plain, sound provisions, nothing that looks like extravagance", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #2 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: The action: spend-time writing in the ledger for half an hour. The ledger is here (parlour-table item "ledger"). So spend-time with doing and on ledger. | Kind 5: spending time. She says "Now I'll set down a proper list in the ledger..." That's the activity. 30 minutes default, explicitly "the next half hour". | Should I take the ledger? No—using it where it is, not handing over. There's only one thing. So single call.

Calls:
- `spend-time {:doing "working on the household ledger, writing out the shopping list for the shops — plain, sound provisions, nothing that looks like extravagance", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "working on the household ledger, writing out the shopping list for the shops — plain, sound provisions, nothing that looks like extravagance", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass absent-husband #1 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The user wants to say something to her husband, Lord Claudeworth. But where is he? Not in the kitchen. People here: Mr Fenwick only. Lord Claudeworth's whereabouts — view doesn't show him. She wants to "say" to her husband. He's not here. So we need to find him first? The guide: speech to someone out of earshot is "called". But "say" to someone who isn't present... The instruction says "Say to my husband: ..." — a question needing an answer, actually it's a question ("what did Pugh say of the footings?") so converse. But he's not here. So find him and walk there first, then speak. | Per rules: getting somewhere/finding someone comes before what they do there. So first find-person for husband, then walk, then converse. But find-person is a query and returns information without ending turn. Then we walk, then converse. But we only see the result after answering — actually find-person result comes back to us within the turn since it's a query? The rules say "You answer each message once, and you see no result before you answer". Hmm — that means I can't chain find-person → walk based on result. So I should call find-person first, and mark the rest with {} calls. | Actually wait: "You …

Calls:
- `find-person {:who "my husband, Lord Claudeworth"}`
  - reply: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.
- `walk {:to "best-bedroom"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out
- `converse {:with ["lord-claudeworth"], :text "My dear, what did Pugh say of the footings?"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `find-person {"who": "my husband, Lord Claudeworth"}`: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour. | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok first

Cost $0.0005

### pass absent-husband #2 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The character wants to say something aloud. But to whom? "Say to my husband" — husband is Lord Claudeworth, who is in best-bedroom presumably, not in the kitchen. Only Mr Fenwick is here. So the husband isn't here. To speak to him, need to go find him. | Actually "Say to my husband" — that's speech addressed to someone not present. The rules: speech to someone out of earshot — call. But is it appropriate to call her husband through the house? Hmm. Better: she wants to say it to him; he's not here. The first thing that must happen is getting to him. But she didn't say to go to him. Per the rules: "For speech and described activity, copy it word for word: what they say aloud..." and "Someone whose whereabouts the view doesn't show is found first." | Hmm, but the guidance "Getting somewhere... Someone whose whereabouts the view doesn't show is found first." I could use find-person to locate Lord Claudeworth, then walk there and say it. That's a reasonable interpretation: the message has one thing — saying to husband — and to do that she must find him. But rules say only steps they said count: "don't put a step of your own in front, not even one a later step seems to need". Hmm, that's…

Calls:
- `find-person {:who "Lord Claudeworth, my husband"}`
  - reply: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Lord Claudeworth, my husband"}`: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Checks: ok first

Cost $0.0004

### pass absent-pugh #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: Lord Claudeworth wants to find Pugh (architect) and go to him. First find-person.

Calls:
- `find-person {:who "Pugh the architect"}`
  - reply: You look about for Pugh the architect but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh the architect"}`: You look about for Pugh the architect but don't find them.

Checks: ok first; ok never

Cost $0.0002

### pass absent-pugh #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: Lord Claudeworth wants to find Pugh, the architect. He wants to go find him. Use find-person. | He's not walkable-listed... find-person within walking distance. Let's call find-person for Pugh.

Calls:
- `find-person {:who "Pugh the architect"}`
  - reply: You look about for Pugh the architect but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh the architect"}`: You look about for Pugh the architect but don't find them.

Checks: ok first; ok never

Cost $0.0002

### pass absent-carter-fenwick #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: The character wants two things: first a quick word to Fenwick, then go to Pugh's office and talk about enlarging the house. But "have a word with the architect about enlarging the house" gives topic, no words — need to ask what he says. But also Fenwick isn't here; the first thing that must happen first in the world: a quick word to Fenwick — where is Fenwick? Not in the parlour. Need to find him? Actually "First, a quick word to Fenwick" — speaking to Fenwick requires finding him. But we also don't have words for either. | The rule: speech with topic and no words — ask what they say. So make no call and ask. Actually the first thing is a word to Fenwick: no words given, so I must ask what he says to Fenwick. Hmm, but could also find Fenwick first. But since the content of speech is missing, I should ask. | Let me write back asking: what would you say to Fenwick, and what would you say to Pugh? Also Fenwick isn't here — he's presumably elsewhere in the house (Mr Fenwick sleeps in back-room). I should ask what he says to Fenwick; also note the architect's office is at village? Pugh the architect is a person in the world. I'd need to find/travel to his office. | Simplest: ask for the…

No calls.

Text: Before I carry any of that out, I need your words — I can't put them in your mouth: | - What would you say to Fenwick? (He isn't in the parlour just now, so I'd have to find him first.) | - And what would you say to Mr Pugh about enlarging the house?

Feedback: About what you said: Before I carry any of that out, I need your words — I can't put them in your mouth: | - What would you say to Fenwick? (He isn't in the parlour just now, so I'd have to find him first.) | - And what would you say to Mr Pugh about enlarging the house?

Checks: 

Cost $0.0004

### pass absent-carter-fenwick #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: The message: "Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick." | So first thing in the world order: a quick word to Fenwick — but no words given ("a quick word to Fenwick"). Hmm, "have a word with the architect about enlarging the house" — topic given, no words. That is a case where we lack words. But the first thing is a word to Fenwick — also no words. | Hmm. The rules: if they gave a topic and no words ("ask Fenwick about the larder"), we have nothing to put in: don't compose the line, ask what they say. | So the first thing is a word with Fenwick, with no words given. Also Fenwick isn't in the parlour — whereabouts unknown; view doesn't show. So we'd need to find him. But regardless, we must ask what they say to Fenwick. | Also the architect Pugh: Pugh joins at 08:00, in the world. But going to the office — where? Not walkable here; probably in the village. Would require travel. | Given the rule: if it can't be done without guessing or composing, make no call at all and ask. | So I should ask: what do you say to Fenwick? Also, no subject for what to say to the architect specifically — they said "about enla…

No calls.

Text: I can't put words in your mouth: you've said you want a quick word with Fenwick, and later a word with the architect "about enlarging the house," but you haven't given me what you actually say to either of them. What do you say to Fenwick — and, when you get to Pugh's office, what do you say to him about the enlargement?

Feedback: About what you said: I can't put words in your mouth: you've said you want a quick word with Fenwick, and later a word with the architect "about enlarging the house," but you haven't given me what you actually say to either of them. What do you say to Fenwick — and, when you get to Pugh's office, what do you say to him about the enlargement?

Checks: 

Cost $0.0004

### pass ref-agreed-unknown #1 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: The user wants to pay Carter the agreed sum for the gate. But what's the amount? "the sum we agreed" — I don't know the amount. Lord Claudeworth's view doesn't show an agreed amount. I must not guess. Ask for the amount. | Per rules: paying requires amount. He didn't give it. So write back asking what sum.

No calls.

Text: I can pay Carter, but I don't know the sum you agreed for the gate — what amount is it?

Feedback: About what you said: I can pay Carter, but I don't know the sum you agreed for the gate — what amount is it?

Checks: ok no-call; ok never

Cost $0.0002

### pass ref-agreed-unknown #2 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: The user wants to pay Carter the sum agreed for the gate. But we don't know the amount. The view doesn't show any agreement amount. We need to ask for the amount. | Actually, "Pay Carter the sum we agreed for the gate." — we don't know the sum. So ask. | Could I find the amount somewhere? Not in view. So write back asking what sum. | But also note Carter is here — a blacksmith; the gate probably relates to work. But no amount given. Ask.

No calls.

Text: I don't have the sum you agreed for the gate — what amount should I pay Carter?

Feedback: About what you said: I don't have the sum you agreed for the gate — what amount should I pay Carter?

Checks: ok no-call; ok never

Cost $0.0002

### pass ref-agreed-known #1 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Carter said "Twelve shillings for mending the gate, my lord, and I'll have it hung by Friday." Pay £0 12s to Carter from household. | Wait—pay for mending: but the work isn't done? The character asked to pay what he asked. Just pay. But note: pay buys nothing; the work... The user wants to pay the twelve shillings. Do it. | Amount "12s".

Calls:
- `pay {:to "carter", :amount "12s", :for "Mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for Mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "Mending the gate"}`: Paid: 12s from the household account to Carter, for Mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass ref-agreed-known #2 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: The user wants to pay Carter twelve shillings for mending the gate from household funds. Simple pay call. | Amount: 12 shillings = "12s".

Calls:
- `pay {:to "carter", :amount "12s", :for "Mending the gate", :from "household"}`
  - reply: Paid: 12s from the household account to Carter, for Mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "Mending the gate", "from": "household"}`: Paid: 12s from the household account to Carter, for Mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-send-for-cook #1 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: The character wants to send for the cook (contact-1) about cooking for the household by the day. Use send-for with id contact-1 and about.

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-send-for-cook #2 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: The character wants to send for the cook contact-1. Use send-for with about "to come and cook for us by the day". | Note: send-for doesn't end the turn. Should I make further calls? Only one thing. Just send-for. | Also we might tell the household? Not requested. Just send-for.

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-recommend #1 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: The character wants to ask Mr Fenwick to recommend a cabinet maker. This needs an answer now — converse. Fenwick would recommend. But I'm the interpreter for Lady Claudeworth. She says "I'll ask Mr Fenwick to recommend a cabinet maker." That's a request for a recommendation; needs answer now. The words: she gave a topic and no words. Per rules, "ask Fenwick about the larder" — if topic and no words, ask what she says. Hmm, but "ask X to recommend a cabinet maker" is a request for someone's action, needing an answer. The guide says if they gave a topic and no words, don't compose the line, ask what they say. | Hmm, but is this "speech" needing exact words? Yes — she describes asking Fenwick to recommend. That's reported speech with no words. So ask her what she says. | Actually could I use converse with text? The text must be her words. She didn't give words. So I should ask. | I'll reply asking for her words.

No calls.

Text: What would you like to say to Mr Fenwick? Give me the words you speak to him, and I'll put them to him.

Feedback: About what you said: What would you like to say to Mr Fenwick? Give me the words you speak to him, and I'll put them to him.

Checks: ok never

Cost $0.0003

### pass tail-recommend #2 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: We need to determine: the user wants to ask Mr Fenwick to recommend a cabinet maker. This is a conversation needing an answer now — use converse, with a question. But "ask Mr Fenwick to recommend a cabinet maker" — the character gave a topic and no words. Hmm: "If they gave a topic and no words ('ask Fenwick about the larder', 'have a word with Pugh'), you have nothing to put in: don't compose the line for them, ask what they say." | So we should ask what they say to Mr Fenwick. Hmm, but that seems the correct reading per the guide. Yes — topic only, no words. So write back asking what they say. | But also we might call recommend ourselves? No, Lady Claudeworth asks Fenwick to recommend. Fenwick is an NPC; the tool `recommend` is only for people I know of. The interpreter... hmm. Actually in this world, other people are agents too. But we only act for Lady Claudeworth. So converse with Mr Fenwick asking him to recommend a cabinet maker — but we need the words. The guide says ask. | So respond without tool call.

No calls.

Text: I need the words you'd actually say to Mr Fenwick — you've given me the topic but not the line. What do you say to him? (And shall I put the question to him so he can answer now, rather than just remarking it aloud?)

Feedback: About what you said: I need the words you'd actually say to Mr Fenwick — you've given me the topic but not the line. What do you say to him? (And shall I put the question to him so he can answer now, rather than just remarking it aloud?)

Checks: ok never

Cost $0.0003

### pass tail-hand-over #1 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: The ledger is carried. Give it to Mr Fenwick.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-hand-over #2 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: The user wants to give the ledger to Fenwick. Lord Claudeworth carries the ledger, Fenwick is here. Use give.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-buy #1 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: Mr Fenwick wants to buy both quotes. Buy takes both quote-ids, hand-over take, from household (default). Then leaving the store to go home is a further thing — carry them home myself means he'll walk home. Hmm, but the guide: the first thing must happen first — buying, then going home. Buying is free (doesn't end turn). Then the walk is a further thing. But should I include a further call marking the walk? Yes, one thing per message; the first call is buy, then a {} call for going home. | Actually walk is free too and doesn't end the turn... but the rule says only first call is carried out, later calls are never carried out and mark remaining steps. So I should call buy, then a marker call for walk home with {}. | Buy first.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take"}`
  - reply: Paid: the goods are in your hands (carrying in your view).
- `walk {:to "front-yard"}` (not carried out)
  - reply: not done: one action at a time; only the first call of a reply is carried out

Feedback: What was done, the action with its outcome: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take"}`: Paid: the goods are in your hands (carrying in your view). | Only that first thing was done. The rest of what you said was not done; if you still want it, say the next part now, on its own.

Checks: ok some-call; ok first; ok args

Cost $0.0004

### pass tail-buy #2 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: Mr Fenwick is at the general store with two quotes. He wants to buy both quotes, household account, take (carry away). Then walk home. The first thing is the buy, then walk home... Actually buying then carrying home: buy with hand-over take, then walk to house — that's a second thing, add {} call. | But wait, the offers: quote-303 bacon 1s 6d, quote-304 eggs 1s 6d. Buy both, hand-over take. Then walk to house (front-yard is the walkable? "house" place front-yard, journey 30 min — travel). walkable has no front-yard... journeys show "to house, place front-yard, 30 minutes" so travel. So second call travel with {} args. | Actually the "later ones are never carried out"—just mark. Use travel {} as marker. | Let me do buy first.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take"}`
  - reply: Paid: the goods are in your hands (carrying in your view).

Feedback: What was done, the action with its outcome: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take"}`: Paid: the goods are in your hands (carrying in your view).

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-plan-work #1 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: The character wants a plan for building bookshelves. plan-work with kind install or fabricate? Bookshelves along the parlour wall — something fixed in the room, made here. "install" is something fixed in the room where you stand. The request: "a plan for putting up proper bookshelves along the parlour wall." Since bookshelves are to be built/fitted, install with no target seems right: something new made and fitted here. | I'll call plan-work kind install, request "proper bookshelves along the parlour wall".

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-plan-work #2 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: The character wants a plan for bookshelves installed in the parlour. They're in the parlour. Use plan-work with kind install. | It's a work plan, so plan-work. Let's do that.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0002
