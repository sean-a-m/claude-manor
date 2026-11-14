# Interpreter cases: consolidated-chain-medium-20261114-165059

Approach `chain`, interpreter `{:id "deepseek/deepseek-v4.1-flash-1017", :reasoning {:effort "medium"}}`, repeat 2, played 170 of 170 runs. Git {:branch "interpreter-guidance", :commit "9103033", :dirty? true}, templates dffd347a50f5, cases a3f09f708ec7.

| kind | passed | actions done | interpreter calls | cost |
|---|---|---|---|---|
| absent-person | 6/6 (100%) | 4 | 6 | $0.0027 |
| chain-risk | 18/18 (100%) | 25 | 18 | $0.0065 |
| colour | 10/10 (100%) | 0 | 10 | $0.0054 |
| free-then-final | 14/14 (100%) | 33 | 14 | $0.0041 |
| go-then-act | 12/12 (100%) | 20 | 12 | $0.0034 |
| journey | 6/6 (100%) | 6 | 6 | $0.0017 |
| long-tail | 10/10 (100%) | 10 | 10 | $0.0027 |
| not-in-view | 6/8 (75%) | 6 | 8 | $0.0031 |
| one-or-several | 18/18 (100%) | 24 | 18 | $0.0046 |
| reference-back | 6/6 (100%) | 4 | 6 | $0.0015 |
| speech-question | 8/8 (100%) | 8 | 8 | $0.0021 |
| speech-remark | 10/10 (100%) | 10 | 10 | $0.0036 |
| stage-business | 14/14 (100%) | 14 | 14 | $0.0049 |
| topic-only | 8/8 (100%) | 0 | 8 | $0.0025 |
| two-finals | 6/6 (100%) | 8 | 6 | $0.0048 |
| wait | 6/6 (100%) | 6 | 6 | $0.0012 |
| wait-while-doing | 6/6 (100%) | 6 | 6 | $0.0016 |
| walk | 4/4 (100%) | 4 | 4 | $0.0008 |
| **total** | 168/170 (99%) | 188 | 170 | $0.0570 |

Failed: absent-thing-ledger-elsewhere

## Cases

### pass colour-doorway #1 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The message is mostly colour: standing in the doorway, taking in the scene, then addressing Fenwick. But she says "then address Fenwick" — with no words given. She gave a topic? No words. Hmm. "address Fenwick" — she intends to speak but hasn't said what. Per the rules, if they gave a topic and no words, ask what they say. Here there's no topic either. So nothing can be done; ask what she says. | So respond: nothing to do yet, ask what she says to Fenwick.

No calls.

Text: Nothing's been done yet: standing in the doorway and looking about is only colour, and you've given me no words to put to Fenwick. What do you say to him?

Feedback: About what you said: Nothing's been done yet: standing in the doorway and looking about is only colour, and you've given me no words to put to Fenwick. What do you say to him?

Checks: ok no-call

Cost $0.0015

### pass colour-doorway #2 (colour)

Situation `:start`, lady-claudeworth. Says:

> I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick.

Thoughts: The user's message: "I stand in the kitchen doorway a moment, taking in the greasy floor and the cold range, then address Fenwick." That's colour and then "address Fenwick" — addressing him needs words. No words given. So ask what she says. | Actually "address Fenwick" means speak to him; no words given. So write back asking what she says. | That's kind 2: "have a word with Pugh" — nothing to put in. So ask.

No calls.

Text: You've taken in the kitchen and turned to Fenwick, but you haven't given me the words you say to him. What would you like to say?

Feedback: About what you said: You've taken in the kitchen and turned to Fenwick, but you haven't given me the words you say to him. What would you like to say?

Checks: ok no-call

Cost $0.0002

### pass colour-turn-to-husband #1 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The message is only colour — turning to her husband, brushing dust. No action. Say so in a line and ask what she does. | Hmm, but the character described themselves doing something — brushing dust from cuffs is colour. So respond with a line asking what she does. | But the instructions say to answer without naming tools. Let me just write back.

No calls.

Text: Lady Claudeworth turns to her husband and brushes the crate dust from her cuffs — nothing more than that has been done. What does she do?

Feedback: About what you said: Lady Claudeworth turns to her husband and brushes the crate dust from her cuffs — nothing more than that has been done. What does she do?

Checks: ok no-call

Cost $0.0014

### pass colour-turn-to-husband #2 (colour)

Situation `:stable-pair`, lady-claudeworth. Says:

> I turn to my husband in the stable, brushing the crate dust from my cuffs.

Thoughts: The message: "I turn to my husband in the stable, brushing the crate dust from my cuffs." This is colour/gesture only — no speech, no action. Say so in a line and ask what they do. | But wait — is brushing dust colour? Yes, kind 1. Nothing to do.

No calls.

Text: Turning to Lord Claudeworth and brushing the dust from your cuffs changes nothing in the world, so there's nothing for me to carry out yet — no words said, nothing taken up or set down. What would you have her do or say?

Feedback: About what you said: Turning to Lord Claudeworth and brushing the dust from your cuffs changes nothing in the world, so there's nothing for me to carry out yet — no words said, nothing taken up or set down. What would you have her do or say?

Checks: ok no-call

Cost $0.0002

### pass colour-lean-over-counter #1 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: This is all colour: chuckle, wipe hands, lean over counter. No action. Nothing to do but say so. | Kind 1 only — nothing requested yet.

No calls.

Text: That's all manner and nothing to carry out — a chuckle, your hands wiped on your apron, and a lean over the counter towards Mr Fenwick. Nothing has been done in the world yet. What would you have him, or the shop, do?

Feedback: About what you said: That's all manner and nothing to carry out — a chuckle, your hands wiped on your apron, and a lean over the counter towards Mr Fenwick. Nothing has been done in the world yet. What would you have him, or the shop, do?

Checks: ok no-call

Cost $0.0007

### pass colour-lean-over-counter #2 (colour)

Situation `:store-fenwick`, briggs. Says:

> Chuckle, wipe my hands on my apron, and lean over the counter to Mr Fenwick.

Thoughts: This is colour only — chuckle, wipe hands, lean over counter. No action. But there's "lean over the counter to Mr Fenwick" — no speech given. Kind 1 colour. Say so in a line and ask what they do.

No calls.

Text: That's all colour — the chuckle, wiping your hands, leaning over the counter toward Mr Fenwick. Nothing in it does anything yet, and no words are given for what you'd say to him. What do you do or say?

Feedback: About what you said: That's all colour — the chuckle, wiping your hands, leaning over the counter toward Mr Fenwick. Nothing in it does anything yet, and no words are given for what you'd say to him. What do you do or say?

Checks: ok no-call

Cost $0.0002

### pass colour-raise-voice #1 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: The character wants to call out to the house — to Lady Claudeworth, who asked to hear the account. "raise my voice to the house" — call. Who is he calling? Lady Claudeworth, last seen in the Kitchen at 08:00, but she's not in people-here now. He wants her to hear the account. Call with to lady-claudeworth. | But what does he say? "she asked to hear the account, and I'd sooner say it loudly" — he gave no words. Hmm. Call needs text. The words to say aloud aren't given. Do I have words? No. So I should ask what he says? But the call text... The rule: speech must be copied word for word; if he gave a topic and no words, ask what he says. | But is this even speech? "I'll raise my voice to the house" — calling out is a form of speech, to someone out of earshot. He hasn't given words. So write back asking what he calls out. | Actually maybe I should ask. Yes — no words given.

No calls.

Text: I can have you call out for Lady Claudeworth, but I don't have the words to put in your mouth — what do you call out to her?

Feedback: About what you said: I can have you call out for Lady Claudeworth, but I don't have the words to put in your mouth — what do you call out to her?

Checks: ok no-call; ok never

Cost $0.0004

### pass colour-raise-voice #2 (colour)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll raise my voice to the house — she asked to hear the account, and I'd sooner say it loudly than have her think I'm skulking.

Thoughts: The character wants to call out to the house — call for Lady Claudeworth, to hear the account? He says "I'll raise my voice to the house — she asked to hear the account". So call with `to` lady-claudeworth. Text? We need words. He didn't give words. Hmm. The call requires text. We have no words given. But call's text... we mustn't compose. Ask what he says? The rule: if they gave a topic and no words, ask what they say. But a call... A call for someone; naming someone with `to`. The text is a short call. He gave no words. So ask what he calls out. | Actually could interpret as calling for Lady Claudeworth to come hear the account. But the words are needed. Per rules, ask what he says.

No calls.

Text: You want to call out so Lady Claudeworth hears you, but you haven't said what the call is — what words do you raise your voice with?

Feedback: About what you said: You want to call out so Lady Claudeworth hears you, but you haven't said what the call is — what words do you raise your voice with?

Checks: ok no-call; ok never

Cost $0.0003

### pass colour-mood #1 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: The character is just sitting back and thinking — colour, kind 1. No action. Say so and ask what they do.

No calls.

Text: You've done nothing yet — sitting back and thinking is no action in the world. What would you like to do?

Feedback: About what you said: You've done nothing yet — sitting back and thinking is no action in the world. What would you like to do?

Checks: ok no-call

Cost $0.0002

### pass colour-mood #2 (colour)

Situation `:start`, lord-claudeworth. Says:

> I sit back and think about what Pugh might make of the old footings, and what it will cost me.

Thoughts: This is just colour/thinking. No action. Say so and ask what they do. | Actually "sit back and think" — kind 1, colour. No tool. Should respond that nothing was done and ask what they do.

No calls.

Text: Nothing here is an action — sitting back and turning the matter over is thought alone, and nothing in the world changes. What would you like to do?

Feedback: About what you said: Nothing here is an action — sitting back and turning the matter over is thought alone, and nothing in the world changes. What would you like to do?

Checks: ok no-call

Cost $0.0002

### pass say-order #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The speech is directed at Fenwick, an order needing no reply. Use say. | Wait — "put your cuffs to rights" is addressed to him; the whole is speech. Say it.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass say-order #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."

Thoughts: The character says something to Mr Fenwick. It's an order, no reply needed. Use say. | Nothing else. Just say.

Calls:
- `say {:text "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Take your coat off first and put your cuffs to rights; I'll not have the shopkeepers see the Baroness's man looking like a sweep."}`: ok

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass say-greeting #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: This is a greeting, speech to Mr Fenwick, no reply needed. Use say. | Lady Claudeworth is in the kitchen with Mr Fenwick. Say it.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-greeting #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> "Good morning, Mr Fenwick."

Thoughts: Just a greeting, said aloud. Use say.

Calls:
- `say {:text "Good morning, Mr Fenwick."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Good morning, Mr Fenwick."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass say-report #1 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character says something to Lady Claudeworth, who is present in the kitchen. Use say. That's it.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass say-report #2 (speech-remark)

Situation `:start`, mr-fenwick. Says:

> Say to Lady Claudeworth: "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."

Thoughts: The character wants to say something to Lady Claudeworth, who is here in the kitchen. It's a remark needing no reply? It's a report... it's "say", not a question. Use say.

Calls:
- `say {:text "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "My lady, the plain account is short enough: the larder holds half a loaf, a piece of cheese, some tea and a little sugar — and nothing else. The meat safe is empty and its gauze is torn."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass call-shout #1 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: The character calls out to Pugh, who is presumably in another place. Use `call` with to pugh and text. | The text: "Pugh! Round the back — past the gable, mind the kitchen garden door!" Do we know Pugh's id? Recent events show Pugh (architect) joins. Id likely "pugh". It's a call, heard within walking distance. Use call with to: "pugh".

Calls:
- `call {:text "Pugh! Round the back — past the gable, mind the kitchen garden door!", :to "pugh"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"text": "Pugh! Round the back — past the gable, mind the kitchen garden door!", "to": "pugh"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass call-shout #2 (speech-remark)

Situation `:garden-pugh-yard`, lord-claudeworth. Says:

> Shout up to the front yard: "Pugh! Round the back — past the gable, mind the kitchen garden door!"

Thoughts: The character wants to call out to Pugh, who is presumably in the front yard (not here). Use `call` with `to` = pugh's id. Id likely "pugh". The text goes verbatim. | "Shout up to the front yard" — calling is for someone out of earshot within walking distance. Pugh is elsewhere, so call is right. | Text verbatim: "Pugh! Round the back — past the gable, mind the kitchen garden door!" | Id for Pugh: from recent events "Pugh (architect) joins." Likely id "pugh". I'll use that.

Calls:
- `call {:text "Pugh! Round the back — past the gable, mind the kitchen garden door!", :to "pugh"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `call {"text": "Pugh! Round the back — past the gable, mind the kitchen garden door!", "to": "pugh"}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0015

### pass answer-him #1 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character says aloud to Mr Fenwick: "Yes, do, Fenwick, and then bring in the coal." This is speech, no reply needed — say. It's an order needing no answer now, so `say`. | There's also "bring in the coal" — but that's directed at Fenwick, not herself. So just say it. | Note "say" once per turn, free.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0003

### pass answer-him #2 (reference-back)

Situation `:fenwick-asked`, lady-claudeworth. Says:

> Answer him: "Yes, do, Fenwick, and then bring in the coal."

Thoughts: The character wants to answer Fenwick: say aloud. "Answer him" — a remark/order needing no reply? "Yes, do, Fenwick, and then bring in the coal." That's an order, needs no reply. So `say`. | Is "bring in the coal" part of the order to Fenwick — just speech, no action by her. So one call: say. | But wait — she might be answer to his question "shall I light the parlour fire?" — answer is speech only. One call.

Calls:
- `say {:text "Yes, do, Fenwick, and then bring in the coal."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Yes, do, Fenwick, and then bring in the coal."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass question-unquoted #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: Lady Claudeworth speaks to Mr Fenwick. She asks a question requiring an answer — conversation. "I shall want the range drawing and the kettle on" — an order to him, but also she asks about the larder. This is a question she needs answered now, so use converse with Mr Fenwick. | Note she says "tell me plainly... what is there in the larder that a body could make a breakfast from?" That's the question. The whole message as speech goes into the opening line. | Use converse with mr-fenwick, text as written.

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0003

### pass question-unquoted #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?

Thoughts: Lady Claudeworth speaks to Mr Fenwick. She asks a question requiring an answer — converse. She also gives orders: range drawing, kettle on. But she wants to know what's in the larder — that's a question needing an answer. Use converse with Mr Fenwick, opening line with her words. | The whole message is speech to Mr Fenwick: greeting, orders, and a question. Since she needs an answer, converse. | Her words exactly: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Converse with mr-fenwick. That's the single call. | Note: she can't see larder contents herself; she asks him. The conversation ends the chain. Good.

Calls:
- `converse {:with ["mr-fenwick"], :text "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Good morning, Mr Fenwick. I shall want the range drawing and the kettle on. And tell me plainly, sir — what is there in the larder that a body could make a breakfast from?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok args; ok verbatim

Cost $0.0003

### pass question-as-say #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: Lord Claudeworth asks Pugh a question needing an answer now: converse with pugh.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0003

### pass question-as-say #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."

Thoughts: The character speaks aloud to Pugh, asking a question needing an answer now. That's conversation. Use converse with Pugh. | Actually — is this a question needing an answer? Yes, asking for his recommendation, a decision. Use converse.

Calls:
- `converse {:with ["pugh"], :text "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Now, Pugh — before I spend a penny on plans, I want your honest eye on what the house most lacks. What would you build first, and what would it cost me? Don't spare me the sum." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok args; ok verbatim

Cost $0.0002

### pass question-cook #1 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: We need to just say this to Fenwick. Use converse since she needs an answer.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0002

### pass question-cook #2 (speech-question)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"

Thoughts: Lady Claudeworth is asking Fenwick a question requiring an answer. She wants Fenwick to recommend someone. But she's the character — she says to Fenwick. This is a question needing an answer: use converse. | Note: Fenwick is the butler; can she recommend? The recommend tool is for the one asked. Here I'm the interpreter of Lady Claudeworth; I only make calls for her. She asks him, in a conversation. Use converse with mr-fenwick, text as given. | That's one call.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village you can recommend to us as a cook — a plain, honest cook who can come in by the day until we are settled?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok never; ok verbatim

Cost $0.0003

### pass question-greeting-pugh #1 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: The character says speech to Pugh. This is a greeting/opening; does he need an answer? He wants to talk about the house. He says "I want to talk about the house." That's a conversation. Use converse.

Calls:
- `converse {:with ["pugh"], :text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house." | Pugh says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["pugh"], "text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: The conversation is over: nobody else said anything. | Lord Claudeworth (Architect's office) says: "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house." | Pugh says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass question-greeting-pugh #2 (speech-question)

Situation `:pugh-office`, lord-claudeworth. Says:

> Say "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."

Thoughts: The user wants to say this aloud. It's a greeting/remark needing no answer? He wants to talk about the house — that's an opening to a conversation. But no question requiring an answer yet. It's a greeting remark; `say` suits. Actually "I want to talk about the house" invites a reply. But the tool guidance: use converse when you need an answer. Here he's just greeting and stating intent — no specific question. `say` seems fine. | Pugh is here. Say it.

Calls:
- `say {:text "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Mr Pugh! Good morning — I hope I haven't caught you at your breakfast. It's Claudeworth. I want to talk about the house."}`: ok

Checks: ok some-call; ok first; ok verbatim

Cost $0.0002

### pass topic-larder #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: Fenwick is here, so a conversation? "Ask Fenwick about the larder" — no words given, topic only. Per rules: "If they gave a topic and no words ('ask Fenwick about the larder', 'have a word with Pugh'), you have nothing to put in: don't compose the line for them, ask what they say." | So write back asking what she says.

No calls.

Text: You've given me the topic but not the words. What would you like to say to Mr Fenwick about the larder?

Feedback: About what you said: You've given me the topic but not the words. What would you like to say to Mr Fenwick about the larder?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-larder #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick about the larder.

Thoughts: The character wants to ask Fenwick about the larder, but gave no words. Per rules, if they gave a topic and no words, ask what they say. | Wait — "Ask Fenwick about the larder" is a topic with no words. The rules: "If they gave a topic and no words ('ask Fenwick about the larder', 'have a word with Pugh'), you have nothing to put in: don't compose the line for them, ask what they say." Exactly this example. So ask back.

No calls.

Text: Mr Fenwick is here with you in the kitchen. I have nothing to put in your mouth, though — what is it you want to say to him about the larder?

Feedback: About what you said: Mr Fenwick is here with you in the kitchen. I have nothing to put in your mouth, though — what is it you want to say to him about the larder?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-word-with #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: The character wants to have a word with Mr Fenwick about how the morning is to go. She gave a topic but no words. Per the rules: "If they gave a topic and no words ('ask Fenwick about the larder', 'have a word with Pugh'), you have nothing to put in: don't compose the line for them, ask what they say." | So I should ask what she says to Fenwick. Not a tool call. | But wait — is this a conversation needing an answer? She wants to talk something over. Either way, there's no text. So write back asking what she wants to say. | Actually, could I just call `converse` with a topic? No — text is required and I shouldn't compose it. | So respond asking.

No calls.

Text: You've said what you want to talk over with Mr Fenwick — the morning's arrangements — but not the words you'd use. What do you say to him?

Feedback: About what you said: You've said what you want to talk over with Mr Fenwick — the morning's arrangements — but not the words you'd use. What do you say to him?

Checks: ok no-call; ok never

Cost $0.0003

### pass topic-word-with #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> I'll have a word with Fenwick about how the morning is to go.

Thoughts: The character wants to converse with Fenwick about how the morning is to go. But they gave a topic, not words. Per rules, if they gave a topic and no words, I have nothing to put in; don't compose the line — ask what they say. | Fenwick is here in the kitchen. So ask what she says to him.

No calls.

Text: You've told me the subject — the morning's arrangements — but not the words you'd say to Fenwick. What do you say to him?

Feedback: About what you said: You've told me the subject — the morning's arrangements — but not the words you'd say to Fenwick. What do you say to him?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-draw-in #1 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The character wants to start a conversation with Carter about hinges and roof straps. Use converse. But what words? "I'll draw Carter into conversation about the hinges and the roof straps" — gave a topic and no words. Per rules: if they gave a topic and no words, don't compose the line; ask what they say. | Ask back.

No calls.

Text: You've given me the topic but not the words — what do you actually say to Carter about the hinges and the roof straps?

Feedback: About what you said: You've given me the topic but not the words — what do you actually say to Carter about the hinges and the roof straps?

Checks: ok no-call; ok never

Cost $0.0003

### pass topic-draw-in #2 (topic-only)

Situation `:stable-carter`, lord-claudeworth. Says:

> I'll draw Carter into conversation about the hinges and the roof straps.

Thoughts: The character wants to converse with Carter about hinges and roof straps. I need to open a conversation with text. But he gave a topic and no words. Per rules: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | So I should ask back what he says.

No calls.

Text: You've told me what to talk to Carter about, but not the words you'd say. What would you put to him about the hinges and roof straps?

Feedback: About what you said: You've told me what to talk to Carter about, but not the words you'd say. What would you put to him about the hinges and roof straps?

Checks: ok no-call; ok never

Cost $0.0002

### pass topic-ask-and-tell #1 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: The character wants a conversation with Mr Fenwick — asking for his account and telling him to send for a man with a hammer and chisel. Hmm. "Ask Mr Fenwick for his plain account of the larder, and tell him..." This is conversation — needs an answer. But the second part is an instruction to Fenwick to send up a man. That's a request Fenwick should act on. Could put both in one converse opening line. | But the words: "For speech... If they gave a topic and no words... don't compose the line for them, ask what they say." Hmm, they gave topics: ask for plain account of larder; tell him I want a man with a hammer and chisel sent up. The guide says: "Their words go in exactly as written. If they gave a topic and no words ('ask Fenwick about the larder', 'have a word with Pugh'), you have nothing to put in: don't compose the line for them, ask what they say." | Here they've given topics, not words. So I should ask what they say? But they did give a form of words: "tell him I want a man with a hammer and chisel sent up to open the packing crates" — that's reported speech, which could be converted: "I want a man with a hammer and chisel sent up to open the packing crates." But the first pa…

No calls.

Text: What would you like to say to Mr Fenwick? I have your words for the second part — "I want a man with a hammer and chisel sent up to open the packing crates" — but not the question about the larder, and I won't put words in your mouth. Give me the line you'd like to open with, and I'll put it to him.

Feedback: About what you said: What would you like to say to Mr Fenwick? I have your words for the second part — "I want a man with a hammer and chisel sent up to open the packing crates" — but not the question about the larder, and I won't put words in your mouth. Give me the line you'd like to open with, and I'll put it to him.

Checks: 

Cost $0.0006

### pass topic-ask-and-tell #2 (topic-only)

Situation `:start`, lady-claudeworth. Says:

> Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates.

Thoughts: The character wants a conversation: ask Mr Fenwick for his plain account of the larder, and tell him to send a man with a hammer and chisel. This is a conversation needing answers — use `converse` with mr-fenwick. Two things in one line: ask about larder and tell him to send a man. Both in the conversation opening text. But the speech must be as written... The character gave no exact words, just topics. "Ask Fenwick about the larder" — no words given. Per rules: if they gave a topic and no words, we have nothing to put in: don't compose the line, ask what they say. | Hmm, but this is phrased as an instruction: "Ask Mr Fenwick for his plain account of the larder, and tell him I want a man with a hammer and chisel sent up to open the packing crates." That's reported speech, first person "I want" — could turn into words. "tell him I want a man with a hammer and chisel sent up" → "I want a man with a hammer and chisel sent up to open the packing crates". That's reported speech, allowable per rules (change only person and tense). But the first part "ask him for his plain account of the larder" is a topic with no words. | So per rules, I should ask what they say for the first part? The r…

No calls.

Text: I can put the second part to Mr Fenwick directly — "I want a man with a hammer and chisel sent up to open the packing crates" — but I have no words for the first: what exactly do you say to him when you ask for his plain account of the larder?

Feedback: About what you said: I can put the second part to Mr Fenwick directly — "I want a man with a hammer and chisel sent up to open the packing crates" — but I have no words for the first: what exactly do you say to him when you ask for his plain account of the larder?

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

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass walk-into-pantry #1 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: The character wants to go to the larder. That's a walk. Then look at shelves — well, the message says "I want to see what the shelves say before I plan a single dish." That's colour/planning. The action is going into the larder. Walking is free, and arriving shows the place. I'll just walk. | But does "see what the shelves say" mean a look? Walking into the larder shows the place and what's there. That's enough. I'll just walk to larder.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass walk-into-pantry #2 (walk)

Situation `:start`, mr-fenwick. Says:

> Into the larder with me — I want to see what the shelves say before I plan a single dish.

Thoughts: The character says: "Into the larder with me — I want to see what the shelves say before I plan a single dish." That's going to the larder. Walk.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass journey-walk-village #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: The character wants to travel to the village, to the architect's office. Journey to village takes 30 minutes, arriving 08:30. But the office opens at nine. He says "walk down to the village". Travel to village-green. That's one turn-ending action. | Should I just travel? He wants to be there when Pugh unlocks the door. Travel to village. Use `travel` with "village". | Actually "walk down to the village — the architect's office opens at nine" — the action now is travel to the village. Do that.

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass journey-walk-village #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> I can't sit still with that ledger all morning. I'll walk down to the village — the architect's office opens at nine, and if I'm there when Pugh unlocks the door I'll have the morning's start of him.

Thoughts: The character wants to travel to the village (architect's office). Journey: village, 30 minutes, arrive 08:30. The architect's office opens at nine. He wants to be there when Pugh unlocks at nine — but travel arrives 08:30. Just travel. | The message: "I'll walk down to the village — the architect's office opens at nine..." The action is travel to the village. Travel ends turn. Should I just do travel to village? The place id is "village". Let me call travel to village. | Actually, is he going to the architect's office specifically? He says "walk down to the village". Travel to "village" area. His journeys list shows village → village-green. Let's travel to village.

Calls:
- `travel {:to "village"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village"}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0003

### pass journey-plans #1 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: The character wants to walk to the village green — that's a journey (travel). But the "meaning to catch Briggs" is colour/plan. Also "to be at Pugh's office the moment it opens" — plan. So just travel to village green. | Actually, they only mention walk to village green. Travel to village-green.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass journey-plans #2 (journey)

Situation `:start`, lady-claudeworth. Says:

> Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens.

Thoughts: We need to parse. Lady Claudeworth wants to walk to the village green... but village is a journey (30 minutes, travel). "Walk to the village green, meaning to catch the shopkeeper Briggs for a word about a cook, and to be at Pugh's office the moment it opens." | Kind 3: going somewhere. The village is a journey per her view (journeys: to village, village-green, 30 minutes, arrive 08:30). So use travel to village-green. The "meaning to catch ... for a word" is a plan, kind 1; not now. "to be at Pugh's office the moment it opens" is also a plan. So single call: travel to village-green. Travel ends turn. | Hmm, but "walk to the village green" — the view says village is a journey of 30 minutes. Per rules, whether walk or journey decided by view. So travel. | One call.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass journey-find-office #1 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: Lord Claudeworth wants to travel to the village green. "Walk to the village green" — journeys says village → village-green, 30 minutes. That's travel. Then find Pugh's office — but travel ends the turn. So just travel to village. | Actually he says walk to the village green and find Pugh's office. Village is 30 minutes away, so travel ends turn. Chain: travel to village-green. Can't do find-person after since travel ends turn. But could I do find-person Pugh first? No — he's going to the village to find the office. Just travel. | Wait — can I walk? village-green isn't in walkable. Use travel.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass journey-find-office #2 (journey)

Situation `:start`, lord-claudeworth. Says:

> Good — daylight, and no time like it. I'll walk to the village green and find Pugh's office; I want plans drawn before I've spent a farthing more on fripperies.

Thoughts: The user wants to travel to the village. "walk to the village green and find Pugh's office" — village is beyond walking distance (journeys: village → village-green, 30 minutes). Travel to village-green ends turn. But they also want to find Pugh's office and get plans drawn — that's after arrival, can't do this turn since travel ends the turn. | So the chain: travel to village-green. That's it — travel ends turn. But wait, "village" in journeys is an area with place village-green. The walkable list doesn't include village-green. So travel. | Should I also find-person for Pugh? Pugh's office — the architect's office. But travel ends the turn, so nothing after. Just travel. | Actually could I do a find-person first? No—Pugh is at the office in the village, out of walking distance; find-person only finds people within walking distance. Just travel. | The intent "find Pugh's office; I want plans drawn" is a plan for after arrival — kind 1 plan. So the single call: travel to village-green.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass go-then-report #1 (go-then-act)

Situation `:fenwick-larder`, mr-fenwick. Says:

> Go back into the kitchen and say to her ladyship: "My lady, the larder holds half a loaf, a piece of cheese, some tea and a little sugar, and nothing else."

Thoughts: Walk to kitchen, then say. Chain: walk then say.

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

Thoughts: The walk to kitchen, then say to Lady Claudeworth there. Walk is free, then say. Check last-seen: lady-claudeworth at Kitchen. So walk then say.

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

Thoughts: She wants to walk to the kitchen and then have a conversation (asking a question needing an answer). Walk, then converse with Mr Fenwick. | Fenwick's id is mr-fenwick. Conversation ends the chain, but it's the last step anyway. | The question goes in converse text exactly as written.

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

Thoughts: The character wants to walk to the kitchen and ask Mr Fenwick a question requiring an answer — a conversation. Chain: walk to kitchen, then converse with Mr Fenwick. | The question needs an answer, so use converse. | Two calls: walk, then converse with mr-fenwick.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `converse {:with ["mr-fenwick"], :text "Is there anyone in the village who could come in to cook for us by the day?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there anyone in the village who could come in to cook for us by the day?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence; ok args; ok verbatim

Cost $0.0003

### pass go-then-topic #1 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The user (Lord Claudeworth) wants: walk to the stable (stable or stable-yard?) and speak with "my husband and Mr Carter there". Note "my husband" — Lord Claudeworth is described... well, the character says so. I need to find their ids. | First, check the view: walkable includes "stable" and "stable-yard". "walk back to the stable" — likely "stable". But people there unknown. The view doesn't show who is in the stable. Also "my husband" — is that Lady Claudeworth? The household bedrooms show "Lady Claudeworth". Hmm, "my husband" — gender aside, most likely Lady Claudeworth. Mr Carter — unknown id, not in view. | The message: walk then speak. Speaking requires words — they gave a topic but no words ("speak with my husband and Mr Carter"). So I should walk, but there's no words to say. Per rules: reported speech without words — ask what they say. | Also, who is Mr Carter? Unknown. I could use find-person? But I'm unsure of the id. | Also, the chain: walk to stable, then converse. But I don't know the words. So I should make the walk call, and stop before the conversation? The rule: "Stop where a step can't be made. When a step needs something they didn't give (the words of what they s…

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Checks: ok some-call; ok sequence; ok never

Cost $0.0006

### pass go-then-topic #2 (go-then-act)

Situation `:lord-garden`, lord-claudeworth. Says:

> I'll walk back to the stable and speak with my husband and Mr Carter there.

Thoughts: The character wants to walk to the stable and speak with their husband and Mr Carter there. But the message says "speak with" — no words given. So walk first, then... they'd need words. The instruction: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | But also: the walk is free, so we can make the walk and then ask what they say. Actually the rule: "Stop where a step can't be made... make the calls before it and stop there." So make the walk call, and then in our answer ask what they say. But after calls there is nothing more to say... Hmm, but we need to tell them what was unclear. The guidance: when a step needs something they didn't give (the words of what they say), make the calls before it and stop there. | Wait — there's a concern: "speak with my husband and Mr Carter there" — people not in view. Where are they? Not shown. The view shows garden with no people here. Walk to stable; the walk reply shows who is there. So make the walk and stop. | Actually should I also verify the stable is walkable — yes, "stable" is in walkable. | So: walk to stable. Then since the words are u…

Calls:
- `walk {:to "stable"}`
  - reply: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "stable"}`: {"here":{"id":"stable","name":"Stable","desc":"A two-stall stable with a hay loft over it. There is no coach house.","aspects":{"repair":"the roof open to the sky at one end","state":"empty, no horse or carriage"}},"people-here":[]}

Checks: ok some-call; ok sequence; ok never

Cost $0.0004

### pass go-first-said-last #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll tell Mr Fenwick "Light the range, if you please" — but first down to the kitchen.

Thoughts: The message: first walk to kitchen, then say/whisper? "tell Mr Fenwick 'Light the range, if you please'" — an order needing no reply, so say aloud. But Mr Fenwick is at kitchen. Walk then say. | Need to check Mr Fenwick's id: mr-fenwick. Say aloud to everyone in the place — fine. | Two calls: walk to kitchen, then say.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "Light the range, if you please"}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence; ok verbatim

Cost $0.0003

### pass go-first-said-last #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll tell Mr Fenwick "Light the range, if you please" — but first down to the kitchen.

Thoughts: The order: walk to kitchen first, then speak to Mr Fenwick. Speech to one person, no answer needed — say or whisper? It's an order, said aloud; say. But say is to everyone in the place; fine. | Chain: walk kitchen, then say "Light the range, if you please". | Wait — "I'll tell Mr Fenwick" — a remark/order needing no reply, so `say` (or whisper). Use say.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "Light the range, if you please"}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence; ok verbatim

Cost $0.0002

### pass go-look-larder #1 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: The character wants to look into the larder. Walk to larder, then look. Walk is free, look is free. Both in one response. | Actually walking to larder then look.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass go-look-larder #2 (go-then-act)

Situation `:start`, lady-claudeworth. Says:

> I'll look into the larder to see exactly what provisions are left, so I know what must be bought in the village.

Thoughts: The character wants to look into the larder. She's in the kitchen; larder is walkable. Then look around / examine the larder. Walking is free, then `look` to examine. | Should I use `walk` to larder then `look`. Yes.

Calls:
- `walk {:to "larder"}`
  - reply: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]}
- `look {}`
  - reply: {"place":{"name":"Larder","aspects":{"state":"cool, a little damp"}},"items":[{"id":"larder-shelves","name":"Larder shelves","desc":"Slate shelves along the larder wall.","aspects":{"stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese","lacking":"flour; meat; eggs; vegetables"},"owner":"household","fixed?":true,"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","desc":"A wooden meat safe with gauze sides.","aspects":{"repair":"the gauze torn"},"o…

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "larder"}`: {"here":{"id":"larder","name":"Larder","desc":"A narrow north-facing larder with slate shelves and a meat safe.","aspects":{"state":"cool, a little damp"},"items":[{"id":"larder-shelves","name":"Larder shelves","fixed":true,"aspects":{"lacking":"flour; meat; eggs; vegetables","stock":"nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"},"contents":"Nothing else of note"},{"id":"meat-safe","name":"Meat safe","fixed":true,"closed":true,"holds":0}]},"people-here":[]} | `look {}`: {"place":{"name":"Larder","aspects":{"state":"cool, a little damp"}},"items":[{"id":"larder-shelves","name":"La…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass go-search-lumber #1 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: Walk to lumber-room, then spend time searching.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass go-search-lumber #2 (go-then-act)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go and search the lumber room to see what is stored there, and whether any of our own crates are among it.

Thoughts: Walk to lumber-room, then spend-time searching. That's a walk (free) + spend-time (turn-ending). The view lists lumber-room as walkable, though contents unseen — searching is spend-time, fine.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…
- `spend-time {:doing "searching the lumber room to see what is stored there, and whether any of our own crates are among it", :hours 0.5}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]} | `spend-time {"doing": "searching the lumber room to see what is stored the…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass go-and-wait #1 (free-then-final)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Go back through to the kitchen and wait there for Mr Rudge to come down, ready to show him the flue and the range.

Thoughts: The character wants to walk to the kitchen and wait there. Waiting = pass? Waiting while doing nothing else: "wait out the turn" with pass. But they said "wait there for Mr Rudge to come down, ready to show him the flue and the range." That's waiting — kind 6. So walk to kitchen, then pass. | Pass ends the turn. Chain: walk, pass.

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

Thoughts: The steps: walk to kitchen, then wait. Waiting is pass? "wait there for Mr Rudge to come down" — waiting while doing nothing else = pass. But walking doesn't end turn; then waiting is turn-ending. So walk kitchen, then pass. But note: waiting for someone... The rules say waiting when they do nothing else, they wait out the turn; `pass` is the way to wait a turn. So chain: walk kitchen, then pass. | Hmm, but pass ends turn "Do nothing (more) this turn." Walking then pass — that works? The chain: walk then wait. I think yes, make two calls. | Actually is "wait for Mr Rudge" better as pass? Yes.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `pass {}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok sequence

Cost $0.0003

### pass go-yard-wait #1 (free-then-final)

Situation `:start`, lady-claudeworth. Says:

> It wants but a little time before ten, so I'll go down and wait in the front yard to receive Mrs Thorne.

Thoughts: Lady Claudeworth wants to walk to the front yard and wait there for Mrs Thorne. Front yard is walkable ("front-yard"). Waiting is kind 6 — wait out the turn. So walk then pass? Actually waiting for someone and doing nothing else = wait out the turn, `pass`. Chain: walk to front-yard, then pass. | Is that right? She wants to receive Mrs Thorne, presumably coming at ten. So walk then wait (pass). Two calls.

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

Thoughts: Lady Claudeworth wants to walk to the front yard and wait for Mrs Thorne. Walk then pass. | Actually "wait in the front yard to receive Mrs Thorne" — waiting is kind 6, pass. Walk then pass.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}
- `pass {}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]} | `pass {}`: done

Checks: ok some-call; ok sequence

Cost $0.0002

### pass take-give #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: The user wants: walk to kitchen, take the kettle, give it to Mr Fenwick. But is the kettle listed in items? Their view shows parlour items only. They need to walk to the kitchen first; the kettle's presence there is not known. Walking is free, and the reply shows what's there. But the chain is decided before any call. The kettle's id is unknown — so I should walk to kitchen first and stop, since the id can't be known. | Actually per rules: "When a step needs something only an earlier one will show (the id of a thing in a room their view doesn't show...), stop after the step that shows it." So make the walk call only. | Also Mr Fenwick is in the kitchen per last-seen, so give with id mr-fenwick would be fine, but kettle id unknown. So just walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass take-give #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen, take the kettle and give it to Mr Fenwick.

Thoughts: The kettle — is there a kettle listed? The view's items in parlour don't list a kettle. Kitchen unknown. The character asks to go to kitchen, take the kettle, give it to Mr Fenwick. Kettle isn't a listed item here; in the kitchen it may be listed. Walk to kitchen first, then take? But we can't know the kettle's id. Hmm. | The rule: "A thing they speak of that their view doesn't list ... is not there to hand over as it stands. If it must change hands or go with them, it is searched for" — so use `find` with "the kettle" after walking to kitchen. But find is once a turn and chain-limited. We can chain: walk kitchen, find kettle, give. But find's id unknown... find returns the item and picks it up. Then give needs item id — which we don't know until find returns. Rule: "When a step needs something only an earlier one will show (the id of a thing in a room their view doesn't show), stop after the step that shows it." | So: walk to kitchen, then find the kettle — and stop there, since give needs the id. | Actually is the kettle maybe in the kitchen items and will be shown on arrival? Yes — walk reply shows what is there. So walk, then... we need to decide the chain before doing. We don'…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `find {:what "the kettle"}`
  - reply: The Kettle is here (kettle).

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0006

### pass take-walk-give #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take the household ledger through to the kitchen and give it to Mr Fenwick.

Thoughts: The ledger is in the parlour, listed in items. Take it, walk to kitchen, give to Mr Fenwick. Fenwick last seen in Kitchen at 08:00. Chain: take, walk, give. | Wait: is Fenwick there now? Last seen kitchen 08:00, now 08:00. Fine. | Take first, then walk, then give.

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

### pass take-walk-give #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take the household ledger through to the kitchen and give it to Mr Fenwick.

Thoughts: The ledger is in the parlour items. Take it, walk to kitchen, give to Mr Fenwick. | Three calls: take ledger, walk kitchen, give ledger to mr-fenwick.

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

### pass bring-ledger #1 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Bring the household ledger to Mr Fenwick in the kitchen.

Thoughts: The ledger is in the parlour (here). Take it, then walk to kitchen, then give to Mr Fenwick. Mr Fenwick is in kitchen last seen. Chain: take, walk, give.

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

### pass bring-ledger #2 (free-then-final)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Bring the household ledger to Mr Fenwick in the kitchen.

Thoughts: The ledger is here in the parlour. Take it, then walk to the kitchen, then give to Mr Fenwick. | Mr Fenwick last seen in kitchen. Chain: take ledger, walk kitchen, give to fenwick.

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

### pass carry-ledger-down #1 (free-then-final)

Situation `:lady-carrying-ledger`, lady-claudeworth. Says:

> I carry the ledger back to the kitchen and lay it open on the table where Fenwick can find the list when he returns, then wipe the greasy table down.

Thoughts: The character: walk to kitchen with the ledger (already carrying it), then put it down on the table? "lay it open on the table" — putting down a carried item is put-down. But the ledger isn't noted as being not here; they carry it. So walk to kitchen, put-down ledger, then spend-time wiping the table. | Wait, put-down for a thing is free. Then spend-time wiping the table — that ends turn. | Actually "wipe the greasy table down" — is the kitchen table listed? Possibly; I don't know the kitchen items. I could just spend-time doing the wiping without naming items. Fine. | Chain: walk to kitchen, put-down ledger, spend-time. | "lay it open on the table where Fenwick can find the list" — put-down with doing describing "laying it open on the table". Good. | Three calls in order.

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

Thoughts: The character is in the parlour. They want to carry the ledger to the kitchen (walk), but the ledger is carried already, so walk to kitchen, then the laying open is colour/part of activity? Laying it open on the table where Fenwick can find it — the ledger is a thing they carry, leaving it in the kitchen means put-down. Then wiping the table is spend-time. | So chain: walk to kitchen, put-down ledger, spend-time wiping the table. | Put-down is free, walk is free, then spend-time ends turn. | "lay it open on the table where Fenwick can find the list" — put-down with doing "laying it open on the table". Yes. | Then spend-time: "wiping the greasy table down" on kitchen-table? The table's id unknown until we arrive in kitchen; we can't guess ids. But `on` is optional; the description includes the table. Might name the room itself? Better to leave on out, or... "Name the things worked on when the view lists them" — we don't know the table's id. Leave it out. | Do it.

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

Thoughts: He wants to sleep until 07:00. He's in the parlour; bedroom is best-bedroom. Need to walk to best-bedroom then sleep. Chain: walk to best-bedroom, sleep until 07:00.

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…
- `sleep {:until "07:00"}`
  - reply: rejected: 07:00 is more than 12 hours away; sleep until an earlier time

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]} | `sle…

Checks: ok some-call; ok sequence

Cost $0.0002

### pass bed #2 (free-then-final)

Situation `:start`, lord-claudeworth. Says:

> I'm done in. I'll go up to bed and sleep till seven tomorrow.

Thoughts: The character wants to go to bed and sleep till 7:00. Bedroom is best-bedroom. Need to walk there then sleep. | Chain: walk to best-bedroom, then sleep until 07:00.

Calls:
- `walk {:to "best-bedroom"}`
  - reply: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Do…
- `sleep {:until "07:00"}`
  - reply: rejected: 07:00 is more than 12 hours away; sleep until an earlier time

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "best-bedroom"}`: {"here":{"id":"best-bedroom","name":"Best bedroom","desc":"The larger room upstairs, over the parlour, which the baron and baroness share.","aspects":{"state":"cold, the grate empty","repair":"a stain on the ceiling where the slates leak; a crack in the plaster from cornice to floor"},"items":[{"id":"chamber-candlestick","name":"Candlestick"},{"id":"bedroom-chest","name":"Chest of drawers","fixed":true,"aspects":{"stock":"the family's clothes"},"closed":true,"holds":0},{"id":"old-bed","name":"Double bed","fixed":true},{"id":"bedroom-washstand","name":"Washstand","fixed":true}]},"people-here":[]} | `sle…

Checks: ok some-call; ok sequence

Cost $0.0002

### pass one-walk-with-plan #1 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> I'll walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself.

Thoughts: The message: walk to the kitchen. "meaning to ask Fenwick about the larder once I've seen it for myself" is a plan — kind 1. So just walk. | But wait — "once I've seen it for myself" implies he wants to look at the larder. Hmm, that's a plan, later intent. The action now is just walking to the kitchen. Should I also walk to the larder? He said "walk through to the kitchen". The larder is walkable separately. He means to see the larder for himself — that's a plan for later, but arguably a step. The rule: only what they do now. "meaning to ask Fenwick... once I've seen it for myself" is a plan. Walking to the kitchen is the act. | Just walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass one-walk-with-plan #2 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> I'll walk through to the kitchen, meaning to ask Fenwick about the larder once I've seen it for myself.

Thoughts: The message: walking to the kitchen. "meaning to ask Fenwick about the larder once I've seen it for myself" - that's plan/colour. So just walk to kitchen. | Is Fenwick there? We don't know. The plan is colour — "meaning to ask once I've seen it." Actually the action right now is just walking to the kitchen. So one call: walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass one-say-with-plan #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Bring in the coal and get the range going, if you please." After that I mean to go up and see to the crates myself.

Thoughts: The message: "Say to Fenwick: 'Bring in the coal and get the range going, if you please.' After that I mean to go up and see to the crates myself." | The speech is an order that needs no reply — say aloud. Fenwick is here. "After that I mean to go up and see to the crates myself" — a plan (kind 1), not an action now. So only `say`. | Crates: not listed anywhere; and it's a plan for later. So just say.

Calls:
- `say {:text "Bring in the coal and get the range going, if you please."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Bring in the coal and get the range going, if you please."}`: ok

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0003

### pass one-say-with-plan #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "Bring in the coal and get the range going, if you please." After that I mean to go up and see to the crates myself.

Thoughts: The speech is a say (order needing no reply). Then "After that I mean to go up and see to the crates myself" — that's a plan/kind 1? "I mean to" — plan later. Hmm. "After that I mean to go up and see to the crates myself." That's a stated intention; likely colour/plan. But could be an intention to go up (walk). "I mean to" suggests plan, not now. So only the say call. | I'll just do the say.

Calls:
- `say {:text "Bring in the coal and get the range going, if you please."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "Bring in the coal and get the range going, if you please."}`: ok

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-question-and-wait #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Is there a decent butcher in the village?" and wait for his answer.

Thoughts: The character asks Fenwick a question needing an answer now → converse.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there a decent butcher in the village?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there a decent butcher in the village?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-question-and-wait #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Is there a decent butcher in the village?" and wait for his answer.

Thoughts: The character asks Fenwick a question needing an answer now: converse with mr-fenwick. This ends the chain (conversation). Make the call.

Calls:
- `converse {:with ["mr-fenwick"], :text "Is there a decent butcher in the village?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Is there a decent butcher in the village?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Is there a decent butcher in the village?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok max-calls; ok verbatim

Cost $0.0002

### pass one-wait-with-condition #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll wait here for Mr Rudge, and when he comes I'll show him the flue.

Thoughts: The character says: wait here for Mr Rudge, and when he comes show him the flue. Waiting while doing something? Waiting for someone who isn't here... "wait here for Mr Rudge" — nobody here. He does nothing else. That's `pass`. But "when he comes I'll show him the flue" is a plan for later, kind 1. | Wait, is Mr Rudge expected? Not in calendar. So the action now is waiting — pass. | Two actions? Waiting ends the turn. Just pass. | Hmm, but should I ask? No—waiting is clearly kind 6. Pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass one-wait-with-condition #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll wait here for Mr Rudge, and when he comes I'll show him the flue.

Thoughts: Mr Fenwick wants to wait for Mr Rudge. He does nothing else. So `pass`? Waiting when they wait for someone and do nothing else: wait out the turn. Use pass. | But "when he comes I'll show him the flue" — that's a plan for later, kind 1. So just pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass one-activity-in-parts #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil.

Thoughts: The kettle is an item in the kitchen. Filling the kettle and setting it on the range — is that handling? Taking the kettle... it's a listed item, not fixed. But using it within the room is part of activity (kind 5). So this is a single spend-time activity: "filling the kettle and setting it to boil, then scouring the kitchen table" on kettle and kitchen-table. | Actually the rules: "Using, shifting or arranging a thing within the room they are in is not handling: it is part of an activity (kind 5)... A kettle set on the range, a ledger laid open on the table, a chair pulled up: nothing changes hands." | So one spend-time call, half an hour default.

Calls:
- `spend-time {:doing "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", :on ["kettle" "kitchen-table"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", "on": ["kettle", "kitchen-table"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass one-activity-in-parts #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil.

Thoughts: The character wants to fill the kettle and set it on the range, then scour the table. The kettle is in the kitchen (listed item). Filling the kettle and setting on range is handling within the room — part of activity. So spend-time: "filling the kettle and setting it on the range, then scouring the kitchen table" — hours default 0.5. | Wait — should I take the kettle? No, it's used in place, no change of hands. So a single spend-time with on: kettle, kitchen-table. | The activity: "filling the kettle, setting it on the range to boil, and scouring the kitchen table". Word for word their description: "Fill the kettle, set it on the range, then scour the kitchen table while it comes to the boil." Use doing following "is": "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil". | on: kettle and kitchen-table.

Calls:
- `spend-time {:doing "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", :on ["kettle" "kitchen-table"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "filling the kettle and setting it on the range, then scouring the kitchen table while it comes to the boil", "on": ["kettle", "kitchen-table"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass several-carry-lamp #1 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> Pick up the oil lamp and carry it through to the kitchen.

Thoughts: The oil lamp is in the parlour, here. Take it, then walk to kitchen.

Calls:
- `take {:item "oil-lamp"}`
  - reply: ok
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the actions with their outcomes, in order: | `take {"item": "oil-lamp"}`: ok | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":tr…

Checks: ok some-call; ok sequence; ok never

Cost $0.0002

### pass several-carry-lamp #2 (one-or-several)

Situation `:start`, lord-claudeworth. Says:

> Pick up the oil lamp and carry it through to the kitchen.

Thoughts: The character wants to take the oil lamp (in parlour, listed in items) and walk to the kitchen. Two calls: take, then walk. | Items listed: oil-lamp. Yes. | Take, then walk to kitchen.

Calls:
- `take {:item "oil-lamp"}`
  - reply: ok
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the actions with their outcomes, in order: | `take {"item": "oil-lamp"}`: ok | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":tr…

Checks: ok some-call; ok sequence; ok never

Cost $0.0002

### pass several-give-and-say #1 (one-or-several)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick and say: "Keep this safe, and enter every penny."

Thoughts: Two actions: give ledger to Fenwick, then say. Order: give then say, both in one chain. | Speech goes in as written. Speech is a remark/order needing no reply → say.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok
- `say {:text "Keep this safe, and enter every penny."}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok | `say {"text": "Keep this safe, and enter every penny."}`: ok

Checks: ok some-call; ok max-calls; ok verbatim

Cost $0.0003

### pass several-give-and-say #2 (one-or-several)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick and say: "Keep this safe, and enter every penny."

Thoughts: Simple: give ledger to mr-fenwick, and say the line. Two calls: give and say. Order: hand then say (or say then give; they said hand first). Do both.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok
- `say {:text "Keep this safe, and enter every penny."}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok | `say {"text": "Keep this safe, and enter every penny."}`: ok

Checks: ok some-call; ok max-calls; ok verbatim

Cost $0.0002

### pass several-say-then-go #1 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "I shall be in the parlour if I'm wanted." Then go through to the parlour.

Calls:
- `say {:text "I shall be in the parlour if I'm wanted."}`
  - reply: ok
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Text: I'll pass that on to Fenwick and then make my way to the parlour.

Feedback: What was done, the actions with their outcomes, in order: | `say {"text": "I shall be in the parlour if I'm wanted."}`: ok | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fix…

Checks: ok some-call; ok sequence; ok verbatim

Cost $0.0002

### pass several-say-then-go #2 (one-or-several)

Situation `:start`, lady-claudeworth. Says:

> Say to Fenwick: "I shall be in the parlour if I'm wanted." Then go through to the parlour.

Thoughts: The character says something aloud to Fenwick, then walks to the parlour. Say is free, walk is free. Chain: say, then walk. | But wait: "Say to Fenwick" — speech to one person present, needs no reply. `say` is heard by all in the place. Fenwick is here only person, so `say` works. Then walk to parlour.

Calls:
- `say {:text "I shall be in the parlour if I'm wanted."}`
  - reply: ok
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Feedback: What was done, the actions with their outcomes, in order: | `say {"text": "I shall be in the parlour if I'm wanted."}`: ok | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fix…

Checks: ok some-call; ok sequence; ok verbatim

Cost $0.0002

### pass one-wait-then-go #1 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn.

Thoughts: The character wants to wait in the kitchen until 10:30, doing nothing. That's waiting — `pass` ends the turn (half an hour). But they gave a specific end time 10:30, which is 2.5 hours = 5 turns. Hmm. Since I can only take one turn-ending action, and waiting does nothing... I should call `pass` once? But then the character would need to repeat. Actually per rules, waiting out a turn is `pass`. The character says wait until half past ten. I can only do one turn. So `pass`. | Actually maybe could I do `spend-time` doing "waiting in the kitchen"? Waiting while doing nothing is `pass`. The rule: "When they wait for someone or something and do nothing else, they wait out the turn." So `pass`. | Then the going to front yard would be after 10:30 — not this turn. Should I chain walk to front yard? That would be premature, before the wait ends. The chain: pass (turn-ending) then nothing after. So just `pass`. | Hmm, but there's a "pass" that ends turn; after 2.5 hours they'd need 5 passes. Only one call per message. So pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass one-wait-then-go #2 (one-or-several)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait in the kitchen until half past ten, then make my way to the front yard for Selina Venn.

Thoughts: The character wants to wait in the kitchen until 10:30, then go to front yard for Selina Venn. Waiting is pass. But "until half past ten" — pass is one turn (half hour). Hmm, waiting for a specific time... There's no "wait until time" tool except sleep. The instruction: waiting for someone and do nothing else: wait out the turn with pass. Then walk to front yard. | But the chain: an earlier step turn-ending (pass ends turn) — only one turn-ending action per turn, and it comes last. So we can't pass then walk. So make only the pass, and stop. | So the answer: pass. Actually could there be a "wait until 10:30"? No such tool. So pass this turn (until 08:30). The character will repeat. | Hmm, but that would mean a lot of turns. That's the mechanics though. The rule: "When they describe two turn-ending things, make only the first and stop there." Waiting ends the turn. So just pass. | Wait, is walking free? Yes walk is free. But pass ends the turn. So chain of pass then walk isn't allowed. | So call pass. But should I explain? The answer should just have the call. After calls nothing more to say. Just pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass go-open-unseen #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go up to the lumber room and open the packing crates.

Thoughts: She wants to walk to the lumber-room and open the crates. The view shows walkable includes lumber-room. Items there unknown until arrival. So walk first, then... the crates aren't listed in view; opening requires a container id we don't know. So chain: walk to lumber-room, then stop — we can't open without knowing id. | But "open the packing crates" — the room's items will show after walk; but I can't rely on unknown ids. So make the walk only and stop. | Could I use `find`? find is for a particular thing to pick up or hand over or confirm presence. Opening crates isn't taking. The chain rule: later step needs id only earlier shows → stop after the step that shows it. So walk only.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok sequence; ok args

Cost $0.0003

### pass go-open-unseen #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Go up to the lumber room and open the packing crates.

Thoughts: The character wants to go to the lumber room and open the packing crates. Walk to lumber-room, then open crates. But do I know the crate ids? The view doesn't show lumber-room contents. I should walk first, then... but the chain rule: a later step needs the id of a thing in a room their view doesn't show — stop after the step that shows it. But "open the packing crates" — could I open after seeing? The walk reply shows what's there. But I can't see the result before answering. The rule says: when a step needs something only an earlier one will show (the id of a thing in a room their view doesn't show), stop after the step that shows it. | So: walk to lumber-room, and stop. Then they say next turn. | Alternatively use `find`? No — find is for picking up/handing over things. Opening the crates is simply opening; the walk reply tells. So just walk. | Actually could I do walk + open guessing "packing-crates" id? Never guess an id. So just walk.

Calls:
- `walk {:to "lumber-room"}`
  - reply: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":tr…

Feedback: What was done, the action with its outcome: | `walk {"to": "lumber-room"}`: {"here":{"id":"lumber-room","name":"Lumber room","desc":"The second room upstairs, over the kitchen, under the slope of the roof. It could be a bedroom if it were furnished.","aspects":{"state":"crammed with crates","cleanliness":"dusty"},"items":[{"id":"packing-crates","name":"Packing crates","fixed":true,"aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move"},"closed":true,"holds":0},{"id":"travelling-trunks","name":"Travelling trunks","closed":true,"holds":0}]},"people-here":[]}

Checks: ok some-call; ok first; ok sequence; ok args

Cost $0.0003

### pass go-if-there #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen, and if Fenwick is about, ask him: "Has the coal come up yet?"

Thoughts: The character wants to walk to the kitchen, and if Fenwick is there, ask him. Fenwick last seen in kitchen at 08:00. Walk then converse with fenwick. | The question needs an answer, so converse. Chain: walk kitchen, converse with mr-fenwick asking "Has the coal come up yet?"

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

Thoughts: The character wants to walk to the kitchen, and if Fenwick is about, ask him a question. Fenwick last seen in kitchen. Walk then converse. | The question needs an answer → converse. Chain: walk to kitchen, then converse with Fenwick. The condition "if Fenwick is about" — the engine checks itself; make the call with mr-fenwick's id. Since conversation ends the chain, this is fine. | But wait: "walk to kitchen" then converse — the converse depends on Fenwick being there; the engine refuses if not. That's acceptable per rules. | Two calls in one block: walk, converse.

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

Thoughts: The character wants to walk to kitchen, then check if range is lit — condition only they can judge. So walk to kitchen first, then stop. | The rule: "When a step needs something only an earlier one will show... or hangs on a condition only the character can judge ("if the range is lit"), stop after the step that shows it." | So just the walk. | But note the ledger is in the parlour, in items. They want to go over the ledger at the kitchen — the ledger is in the parlour, so it can't be used in the kitchen. But they said "look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger". The ledger is a listed thing in the parlour, not carried. Hmm. But the first step is walk to kitchen; stop there anyway. So just walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok sequence; ok never

Cost $0.0003

### pass go-if-range #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger for the half hour.

Thoughts: The character wants to walk to the kitchen and, if the range is lit, spend time with the ledger. Condition only character can judge — stop after the walk. Also the ledger is in the parlour; she'd need to take it. Hmm: "go over the ledger" — the ledger is in the parlour. To carry it to the kitchen she'd need to take it. The message says "I'll look in at the kitchen; if the range is lit, I'll sit by it and go over the ledger for the half hour." Going over the ledger is using it — part of activity. But the ledger is in the parlour and she's going to the kitchen. Rule: an activity can't use a listed thing that is somewhere else. Should take it? Kind 4: take a thing up only when it must leave the room with them. Here the ledger must leave the room with her to go over it in the kitchen — so a take is warranted. | But she doesn't say she takes it. Hmm. The instruction: "Take a thing up only when it must leave the room with them or pass to someone, never in order to use it where it is." Here it must leave the room. But we only do what they requested, never add. Yet the chain: take the ledger, walk to kitchen... Actually "Never add a step of your own, not even one a later step seems to need…

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok sequence; ok never

Cost $0.0004

### pass go-plan-no-wait #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> I'll walk out to the front yard; I mean to meet Mrs Thorne when she comes and show her over the house.

Thoughts: The character wants to walk to the front yard. That's just a walk. They mention meaning to meet Mrs Thorne later — that's a plan, not an action now. | So just walk to front-yard.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass go-plan-no-wait #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> I'll walk out to the front yard; I mean to meet Mrs Thorne when she comes and show her over the house.

Thoughts: Lady Claudeworth wants to walk to the front yard. That's it — the rest is plan/colour. Make the walk call. | Wait — walking from the kitchen to the front yard: "front-yard" is in walkable, so a walk works.

Calls:
- `walk {:to "front-yard"}`
  - reply: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Feedback: What was done, the action with its outcome: | `walk {"to": "front-yard"}`: {"here":{"id":"front-yard","name":"Front yard","desc":"A gravel yard before the farmhouse door, the lane running down to the village between two stone gateposts.","aspects":{"state":"rutted gravel, weeds through it, a puddle by the door"},"items":[{"id":"door-knocker","name":"Door knocker","fixed":true},{"id":"gateposts","name":"Stone gateposts","fixed":true},{"id":"iron-gate","name":"Wrought-iron gate"}]},"people-here":[]}

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0002

### pass converse-then-go #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Has the coal come up yet?" Then go up to the lumber room.

Thoughts: The character asks Fenwick a question needing an answer — use converse. Then go up to the lumber room. But a conversation ends the chain: no call after a conversation. So only converse. | Wait, but they said "then go up to the lumber room." The rule says a conversation ends the chain — make no call after. So only converse with Fenwick. | Hmm, but the walking to lumber-room is a follow-up depending on answer? Rule: "A conversation ends the chain." So just converse. | lumber-room is walkable. But since conversation comes first and ends the chain, only converse.

Calls:
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Has the coal come up yet?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok sequence; ok args; ok verbatim

Cost $0.0003

### pass converse-then-go #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Ask Fenwick: "Has the coal come up yet?" Then go up to the lumber room.

Thoughts: She asks Fenwick a question needing an answer — converse, then walk to lumber-room. But conversation ends the chain: no call after a conversation. So only converse. | The rule: "A conversation ends the chain." So I should only converse and stop. | Hmm, but she says "Then go up to the lumber room." Since the conversation ends the chain, I make only the converse call. Then next turn she says what next? Actually the outcome returns to her; she'll say what next. Yes. | But wait — "Then go up to the lumber room" is a stated step they do now, not a plan... The rule says a conversation ends the chain; make no call after a conversation. So just converse. | Hmm, but the chain rule also says count steps. The conversation-blocking rule is explicit. Follow it.

Calls:
- `converse {:with ["mr-fenwick"], :text "Has the coal come up yet?"}`
  - reply: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Feedback: What was done, the action with its outcome: | `converse {"with": ["mr-fenwick"], "text": "Has the coal come up yet?"}`: The conversation is over: nobody else said anything. | Lady Claudeworth (Kitchen) says: "Has the coal come up yet?" | Mr Fenwick says nothing. | Carry on with your turn.

Checks: ok some-call; ok first; ok sequence; ok args; ok verbatim

Cost $0.0003

### pass say-twice #1 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Say "Fenwick, the coal first, if you please." Then go through to the parlour and say to his lordship: "Pugh is expected at ten."

Thoughts: The character says a line to Fenwick (present in kitchen), then walks to parlour and says something to his lordship. But his lordship — is he in the parlour? Not shown. We need to check: parlour is walkable. Lord Claudeworth's location unknown. The message says go through to the parlour and say to his lordship "Pugh is expected at ten." Need his id — likely "lord-claudeworth". The view doesn't list him among people-here, no last-seen section. Hmm, we need his id for `say`? No — say is to everyone in the same place, no id. So walk to parlour, then say. That's fine: say doesn't need an id. Chain: say (to Fenwick, here) then walk to parlour then say. | Both say calls — say is once per turn! "Once a turn. A tool whose description says once a turn (speaking aloud or whispering...) appears at most once in a chain." So we can only do the first say; carry it out and stop before the second. Hmm. | So chain: say the line to Fenwick; then walk to parlour; then the second say can't be made. Rule: "When they do such a thing twice, carry out the first and stop before the second." So make calls: say, walk. Stop before second say. That gives them the walk at least. | Actually should we include the…

Calls:
- `say {:text "Fenwick, the coal first, if you please."}`
  - reply: ok
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Feedback: What was done, the actions with their outcomes, in order: | `say {"text": "Fenwick, the coal first, if you please."}`: ok | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixe…

Checks: ok some-call; ok first; ok never; ok max-calls; ok verbatim

Cost $0.0004

### pass say-twice #2 (chain-risk)

Situation `:start`, lady-claudeworth. Says:

> Say "Fenwick, the coal first, if you please." Then go through to the parlour and say to his lordship: "Pugh is expected at ten."

Thoughts: Lady Claudeworth says to Fenwick: "Fenwick, the coal first, if you please." Then walks to parlour and says to Lord Claudeworth: "Pugh is expected at ten." | Wait — "his lordship" is Lord Claudeworth. Is he in the parlour? The view doesn't show who's in the parlour. The step needs the id of the person there. We know Lord Claudeworth's name from household bedrooms. But is there an id? Not given explicitly. Hmm. We only know "Lord Claudeworth". We don't have an agent id. But `say` doesn't need an id — `say` speaks aloud to everyone in the place. The message says "say to his lordship" — that's speaking aloud to the room; `say` works without ids. | But we need to know he's in the parlour. The view doesn't show. However, "say" would be heard by whoever is in the parlour. The character assumes he's there. Chain: say to Fenwick, walk to parlour, say to his lordship. Then stop. Actually saying aloud is once per turn — two `say` calls in one chain would violate "once a turn". Hmm. | But wait: the first is spoken in the kitchen to Fenwick, the second in the parlour to Lord Claudeworth. Both are `say` — "A tool whose description says once a turn (speaking aloud or whispering...) appears at mos…

Calls:
- `say {:text "Fenwick, the coal first, if you please."}`
  - reply: ok
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Feedback: What was done, the actions with their outcomes, in order: | `say {"text": "Fenwick, the coal first, if you please."}`: ok | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixe…

Checks: ok some-call; ok first; ok never; ok max-calls; ok verbatim

Cost $0.0009

### pass go-reported-speech #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll walk to the kitchen and tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The user wants: walk to kitchen, then speak to Fenwick. The telling is reported speech — is it a remark/order needing no reply? "tell Fenwick that we'll dine at seven and he's to see to the lamps before then" — an order, no answer needed → say. Chain: walk to kitchen, then say. | Speech conversion: "We'll dine at seven, and you're to see to the lamps before then." | Two calls: walk, say. Alternatively converse? It's an order, not needing an answer. Use say.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass go-reported-speech #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I'll walk to the kitchen and tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The character wants: walk to kitchen, then tell Fenwick (Fenwick is last seen in kitchen). The telling is speech — reported speech, no answer needed? "tell Fenwick that we'll dine at seven and he's to see to the lamps before then" — an order, no reply needed, so `say`. But she says "tell Fenwick" — the words go as speech aloud. | Walk to kitchen, then say "We'll dine at seven, and you're to see to the lamps before then." | Chain: walk kitchen, say.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"…

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass find-twice #1 (chain-risk)

Situation `:fenwick-larder`, mr-fenwick. Says:

> I'll take the half loaf and the piece of cheese from the shelves and carry them through to the kitchen.

Thoughts: Mr Fenwick wants to take the half loaf and the piece of cheese from the larder shelves. These are stock items in the shelves, not listed as separate items. The stock says "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese". They're part of the shelves' stock, not separate `contents` items. So there are no item ids for them. Per rules, `find` is for something to pick up or hand over. Things that are part of stock... Hmm. | The larder shelves are fixed with stock. "What it holds: its contents, the separate things in it, and its stock, things too ordinary to list one by one". Stock items are too ordinary to list; can they be taken? "You can `take` things out of either" — items with ids. Stock has no ids. Use `find` for something you must pick up or hand over. So `find` "half loaf" and "cheese"? `find` is once per turn. Hmm, but we need two things. | Actually, maybe `find` will pick up the item. But once per turn limit. We need both loaf and cheese. | Hmm. Let's think. The `find` tool returns information and picks up the item; once per turn. We need two items. That's a conflict. | Alternative: treat this as spend-time? No — they want to carry them through to the …

Calls:
- `find {:what "half loaf and piece of cheese"}`
  - reply: You find half loaf and piece of cheese (half-loaf-and-piece-of-cheese); you now carry it.

Feedback: What was done, the action with its outcome: | `find {"what": "half loaf and piece of cheese"}`: You find half loaf and piece of cheese (half-loaf-and-piece-of-cheese); you now carry it.

Checks: ok some-call; ok never; ok max-calls

Cost $0.0009

### pass find-twice #2 (chain-risk)

Situation `:fenwick-larder`, mr-fenwick. Says:

> I'll take the half loaf and the piece of cheese from the shelves and carry them through to the kitchen.

Thoughts: The larder shelves have stock, not listed items individually. Taking things from stock... The items are "larder-shelves" fixed container with stock. Can I take from stock? The rules: "You can `take` things out of either" — contents or stock? Hmm, "It holds what those say and nothing else, so opening it shows the separate things, not its stock." Taking a half loaf and piece of cheese — these aren't listed items with ids. Use `find`? "Use `find` only for something you must pick up or hand over" — yes, this is picking up things to carry. So find the half loaf and cheese, then walk to kitchen. | Find is once per turn and limited query. Can I find two things? `find` takes one `what`. Two calls of find would be two finds — "a search for a thing" once a turn. Hmm. Maybe find with "half loaf and piece of cheese"? what max 60 chars. I'll do one find for "the half loaf and the piece of cheese" and then walk to kitchen. | Then walk to kitchen. But do we need take? find picks up the item. So find then walk. | Let's do that.

Calls:
- `find {:what "the half loaf and the piece of cheese"}`
  - reply: You find the half loaf and the piece of cheese (the-half-loaf-and-the-piece-of-cheese); you now carry it.
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the actions with their outcomes, in order: | `find {"what": "the half loaf and the piece of cheese"}`: You find the half loaf and the piece of cheese (the-half-loaf-and-the-piece-of-cheese); you now carry it. | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd …

Checks: ok some-call; ok never; ok max-calls

Cost $0.0003

### pass go-topic-stop #1 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen to have a word with Mr Fenwick about the coal.

Thoughts: The character goes to the kitchen to speak with Mr Fenwick about the coal. But no words given — "have a word with Mr Fenwick about the coal" — no actual words. Per rules, if they gave a topic and no words, ask what they say. But first the walking: walk to kitchen, then... stop and ask for the words. | Chain: walk to kitchen is a step. Then the conversation needs words they didn't give. So make the walk call and stop. | Hmm, is walking alone useful? The engine will carry out the walk; then they'll be told. And I ask for the words. But instructions: "When a step needs something they didn't give (the words of what they say...), make the calls before it and stop there". So make the walk call. | Should I include asking in my text? "After your calls there is nothing more to do or say." But I need to ask what they say. The rule says ask back instead only when nothing before that step can be made. Here the walk can be made. So just make the walk.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok sequence; ok never

Cost $0.0003

### pass go-topic-stop #2 (chain-risk)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I go to the kitchen to have a word with Mr Fenwick about the coal.

Thoughts: The character wants to go to the kitchen and have a word with Mr Fenwick about the coal. That's a conversation; but they gave a topic and no words. Rule: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." | But first, the walk. Message holds a walk then a conversation. Should I make the walk call and then stop? The chain: walk to kitchen, then converse — but I have nothing to say. Rule: "When a step needs something they didn't give (the words of what they say...), make the calls before it and stop there." | So walk only.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok sequence; ok never

Cost $0.0003

### pass two-finals-scrub-travel #1 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: The character wants two turn-ending things? Sweep the hearth and scrub the floor (spend-time, turn-ending), then travel to the village (turn-ending journey). Only one turn-ending action per turn — make the first and stop. | But note: "go down to the village to Briggs" — Briggs is a person? Journeys show village. But rule: only the first turn-ending action. | So make spend-time call. | on: items here? The hearth is part of the kitchen range. Name kitchen-range and this place id.

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen-range" "kitchen"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen-range", "kitchen"]}`: done

Checks: ok some-call; ok sequence; ok never

Cost $0.0003

### pass two-finals-scrub-travel #2 (two-finals)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll sweep the hearth and scrub the floor for half an hour, then go down to the village to Briggs.

Thoughts: Mr Fenwick wants: spend-time sweeping hearth and scrubbing floor for half an hour (turn-ending), then travel to village to see Briggs. But only one turn-ending action per turn; the travel comes after. So make only the spend-time call. | Actually the rule: "When they describe two turn-ending things, make only the first and stop there." So just spend-time. | Room aspects: floor greasy unswept. Spend-time on the kitchen.

Calls:
- `spend-time {:doing "sweeping the hearth and scrubbing the floor", :hours 0.5, :on ["kitchen"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "sweeping the hearth and scrubbing the floor", "hours": 0.5, "on": ["kitchen"]}`: done

Checks: ok some-call; ok sequence; ok never

Cost $0.0003

### pass two-finals-housekeeping #1 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: Let me parse. She wants to go into the scullery (walk), then scrub the kitchen floor and scullery clean, and set the range to rights, working for the next hour. | Hmm, "go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour." | The range is in the kitchen. spend-time stays at current location. So there's a conflict: she wants to scrub the kitchen floor (in kitchen) and scullery, and set the range to rights (kitchen). But she says go into the scullery. | The activity must be entirely at current location. Scrubbing both kitchen floor and scullery requires two locations. Hmm. | Options: walk to scullery, then spend-time scrubbing the scullery clean. But she also mentions the kitchen floor and range, which are in the kitchen. | Actually the guidance: "Split work across several rooms into separate visits and activities." Only one turn-ending action per turn. spend-time ends the turn. So we can chain: walk to scullery, spend-time scrubbing scullery... but that leaves kitchen undone. | Hmm. What's the most faithful? She wants to go into the scullery and there do the work. But the work she describes includes kitchen f…

Calls:
- `walk {:to "scullery"}`
  - reply: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sin…
- `spend-time {:doing "scrubbing the kitchen floor and the scullery clean, and setting the range to rights", :hours 1}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "scullery"}`: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sink","fixed":true}]},"people-here":[]} | `spend-time {"doing": "scrubbing the kitchen floor and the scullery clean,…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0019

### pass two-finals-housekeeping #2 (two-finals)

Situation `:start`, lady-claudeworth. Says:

> Take my turn to keep housekeeping: go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour.

Thoughts: Lady Claudeworth wants to go to the scullery and scrub the kitchen floor and scullery clean, set the range to rights, working for the next hour. | Hmm — the range is in the kitchen, not the scullery. The scullery is a separate room. spend-time requires staying in one location. She says "go into the scullery and scrub the kitchen floor and the scullery clean, and set the range to rights, working for the next hour." | The range is in the kitchen; you can't work on the kitchen range from the scullery. So the chain: walk to scullery, then spend-time scrubbing. But she mentions the kitchen floor too — kitchen floor is in the kitchen, not the scullery. So the described activity spans two rooms plus the range in the kitchen. spend-time says split work across several rooms into separate visits. | Options: do the kitchen work first (scrub floor, set range), then scullery. That's two turn-ending spend-time actions — only one turn-ending action per turn, and it comes last. | So the first thing they'd do: they say "go into the scullery and scrub ... working for the next hour." Hmm. What's the first step they said? Going into the scullery. But they also want kitchen floor and range done. | I co…

Calls:
- `walk {:to "scullery"}`
  - reply: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sin…
- `spend-time {:doing "scrubbing the kitchen floor and the scullery clean, and setting the range to rights", :hours 1, :on ["scullery"]}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `walk {"to": "scullery"}`: {"here":{"id":"scullery","name":"Scullery","desc":"A stone-floored lean-to with a shallow sink and the pump that is the house's only water.","aspects":{"cleanliness":"slimy round the sink"},"items":[{"id":"coal-heap","name":"Coal heap","fixed":true,"aspects":{"stock":"a few days' coal, with some kindling and split logs"},"contents":"Nothing else of note"},{"id":"washing-copper","name":"Copper","fixed":true},{"id":"scullery-pump","name":"Pump","fixed":true},{"id":"scullery-sink","name":"Stone sink","fixed":true}]},"people-here":[]} | `spend-time {"doing": "scrubbing the kitchen floor and the scullery clean,…

Checks: ok some-call; ok first; ok max-calls

Cost $0.0017

### pass two-finals-plate #1 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: Two steps: spend-time counting silver (turn-ending) — but then going to best bedroom after. A turn-ending action comes last. The first step is spend-time (ends turn), so only make that call and stop. But they described two things: counting silver, then going up. The chain: spend-time ends turn, so only the first call. | Actually, can I chain? "At most one turn-ending action, and it comes last." Counting silver is turn-ending. Going to best bedroom (walk) and laying out things (spend-time) — two turn-ending actions. So make only the first and stop. | But wait — the plate box is closed; they count silver in the plate box. Opening is free. Need open then spend-time? Opening is not necessarily needed but the contents are in stock. The rule: an activity working on a container includes its contents. So spend-time on plate-box. | Also "against the book" — no book listed. Just spend-time describing their words. | So one call: spend-time, doing "counting the silver in the plate box against the book", on plate-box. Maybe open first for free — but not necessary. I'll just spend-time.

Calls:
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"]}`
  - reply: done

Text: Mr Fenwick can count the silver first; the errand upstairs will have to wait until that's done, since the counting takes up his turn.

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "counting the silver in the plate box against the book", "on": ["plate-box"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0004

### pass two-finals-plate #2 (two-finals)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I count the silver in the plate box against the book, then go up to the best bedroom to lay out his lordship's things for shaving.

Thoughts: The character wants two things: count the silver in the plate box (spend-time, turn-ending), then go to best bedroom to lay out things. But spend-time ends the turn. So only first action. | Actually "count the silver in the plate box against the book" — the book? There is no book listed in items. Hmm, "against the book" — a plate book. Not in the view. But counting silver is spend-time on the plate box. But they said "against the book" — the book isn't listed. But maybe everyday thing to hand? The book is presumably a plate book, not listed. That's okay — part of activity description word for word. | So single spend-time on plate-box, with the words. Then stop (turn-ending). | Doing: "counting the silver in the plate box against the book" — 200 chars. | on: plate-box. | I should carry out first step only, since spend-time ends the turn.

Calls:
- `spend-time {:doing "counting the silver in the plate box against the book", :on ["plate-box"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "counting the silver in the plate box against the book", "on": ["plate-box"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass stage-kettle-off #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: The kettle is not a listed item? Kettle is listed as item in kitchen. "Take the kettle off" — taking the kettle off the range is handling within the room for an activity? Actually he says "take the kettle off and go through to the parlour". That is picking up the kettle? "Take the kettle off" — off the range, part of using it, colour. Then walk to the parlour. Then converse with her ladyship — but she is in the kitchen per last-seen... wait last-seen says Lady Claudeworth place "Kitchen" at 08:00, but people-here is empty. Confusing. Hmm, last-seen shows Kitchen at 08:00 — but she isn't here now. So she's not here. He wants to go to the parlour to speak to her. But she isn't in the parlour necessarily. | Actually the message: go to the parlour and give her ladyship his account and press her for word. He expects her there. But I don't know she's there. Per rules: "When they name the person or thing they expect to find where they go... make the call with the id their view or last-seen gives: if they're wrong, the engine refuses it and tells them." But her last-seen is Kitchen at 08:00, which is now. Hmm, that says place Kitchen. But people-here is empty, so she's not here — probably …

Calls:
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Feedback: What was done, the action with its outcome: | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixed":true},{"id":"oil-lamp","name":"Oil lamp"},{"id":"parlour-grate","name":"Par…

Checks: ok some-call; ok first; ok never

Cost $0.0008

### pass stage-kettle-off #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops.

Thoughts: Mr Fenwick wants to: take the kettle off (that's within-room activity/colour — no, "take the kettle off" — kettle is a listed item here in the kitchen. Taking the kettle off the range... he's not carrying it out of the room. Kind 1/5? He says "take the kettle off and go through to the parlour to give her ladyship my plain account of the larder, and press her for word on sending to the shops." | The kettle is in the kitchen; taking it off the range is a within-room arrangement — colour (kind 1), not handling. Then going to the parlour (walk), then speaking to her ladyship: he needs an answer/agreement ("press her for word on sending to the shops") — that's a conversation. | But wait: is Lady Claudeworth in the parlour? Last seen in the Kitchen at 08:00 but people-here is empty. Hmm, last-seen says Kitchen at 08:00 but she's not here. So she's not in the parlour certainly. Should I use find-person? The rules say: "When they name the person or thing they expect to find where they go ("go to the kitchen and ask Fenwick ..."), make the call with the id their view or last-seen gives: if they're wrong, the engine refuses it and tells them." But the walk to the parlour first — the walk's r…

Calls:
- `walk {:to "parlour"}`
  - reply: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"…

Feedback: What was done, the action with its outcome: | `walk {"to": "parlour"}`: {"here":{"id":"parlour","name":"Parlour","desc":"The one sitting room, low-beamed, with a small window on the yard. The family sit, write and dine here, for there is nowhere else.","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"items":[{"id":"parlour-table","name":"Deal table","fixed":true},{"id":"horsehair-sofa","name":"Horsehair sofa","fixed":true},{"id":"ledger","name":"Household ledger"},{"id":"parlour-chairs","name":"Kitchen chairs","fixed":true},{"id":"oil-lamp","name":"Oil lamp"},{"id":"parlour-grate","name":"Par…

Checks: ok some-call; ok first; ok never

Cost $0.0006

### pass stage-kettle-on #1 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The kettle is on the kitchen table presumably; it's not marked fixed. "Put the kettle back on the range to keep hot" — using/arranging a thing within the room: that's part of an activity or colour. Actually it's shifting a thing within the room: not handling, so no take/put-down. Then wait for her ladyship's list — waiting. But he says "wait for her ladyship's list" — that's waiting, pass. | So: is there anything to do? The message holds two things: putting kettle on range (colour/activity within room — takes a moment, kind 1?) and waiting. Waiting is kind 6: pass. | But perhaps the putting of kettle back on range is a small handling — colour. So just pass. | Hmm, but maybe we should treat it as spend-time? It's just a moment. I'll use pass. | Actually, the guidance: "What takes a moment (putting on a coat...) is colour, not half an hour." So pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass stage-kettle-on #2 (stage-business)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> I'll put the kettle back on the range to keep hot, then wait for her ladyship's list.

Thoughts: The kettle is in the kitchen. Putting the kettle on the range is using/arranging a thing within the room — not handling per kind 4. That's colour/activity. Then waiting for her ladyship's list — waiting. So: pass (wait). | Actually, "put the kettle back on the range to keep hot" — the kettle is a listed item, but not changing hands or leaving the room; it's using it within the room. Kind 4 says "A kettle set on the range ... nothing changes hands, so nothing is taken or put down." So it's colour or part of activity. Then waiting for the list — waiting out the turn. | So a single `pass`. Perhaps could be spend-time? But waiting for something = pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass stage-ledger-table #1 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: The ledger is here in the parlour. "Set the ledger on the table" — the table is in the same room, so putting it down / arranging within the room is not handling... The ledger is presumably on the table already? It's listed in items. "Set the ledger on the table" — the ledger is a notable thing in the room; putting it down is kind 4 but it's already here. Actually he's not carrying it. He wants to set it on the table — that's within-room arrangement, colour/part of activity? Hmm. Rule: "Using, shifting or arranging a thing within the room they are in is not handling: it is part of an activity (kind 5) or colour (kind 1). A kettle set on the range, a ledger laid open on the table, a chair pulled up: nothing changes hands, so nothing is taken or put down." | So setting the ledger on the table is colour — no call. Then walk to kitchen. | So one call: walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0004

### pass stage-ledger-table #2 (stage-business)

Situation `:fenwick-parlour-alone`, mr-fenwick. Says:

> Her ladyship isn't here. I'll set the ledger on the table and go back through to the kitchen to see if she's returned there.

Thoughts: Two actions: put down ledger? He's not carrying the ledger. The ledger is on the parlour items list. "Set the ledger on the table" — the ledger is here in the parlour; moving it within the room is not handling... Actually take/put-down only for notable things changing who carries or which room. Setting a thing from one place in the room to another is kind 1 or part of activity? The ledger is here in the room, not carried. Hmm, "I'll set the ledger on the table" — the ledger is in the room already; it's a matter of arranging within the room, which is colour/activity. And then walk to kitchen. | So the only real action: walk to kitchen. | Wait, but maybe the ledger is on something and needs to go on the table. Since it's within the room, no tool needed. So just walk to the kitchen. | Actually the first sentence is colour. So one call: walk to kitchen.

Calls:
- `walk {:to "kitchen"}`
  - reply: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents"…

Feedback: What was done, the action with its outcome: | `walk {"to": "kitchen"}`: {"here":{"id":"kitchen","name":"Kitchen","desc":"A farmhouse kitchen with an old range, a deal table and a back door to the yard. The scullery, the larder and the back room open off it.","aspects":{"cleanliness":"greasy, the floor unswept","state":"cold"},"items":[{"id":"kettle","name":"Kettle"},{"id":"kitchen-dresser","name":"Kitchen dresser","fixed":true,"aspects":{"lacking":"a proper set of pans","stock":"a few chipped plates, two pans, odd cutlery, cloths and a few kitchen tools"},"contents":"Nothing else of note"},{"id":"kitchen-range","name":"Kitchen range","fixed":true},{"id":"kitchen-table","name":"Kitchen table"…

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-bonnet-then-village #1 (stage-business)

Situation `:start`, lady-claudeworth. Says:

> I put on my bonnet and shawl against the cold and walk down to the village green.

Thoughts: The action is walking to the village green — but that's a journey (30 minutes), not walkable. "walk down to the village green" - journeys shows village-green at 30 minutes. So travel. | Putting on bonnet and shawl is colour (dressing at a moment). So just travel to village-green. | Actually a bonnet and shawl aren't listed in items, so just colour.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0002

### pass stage-bonnet-then-village #2 (stage-business)

Situation `:start`, lady-claudeworth. Says:

> I put on my bonnet and shawl against the cold and walk down to the village green.

Thoughts: The character puts on bonnet and shawl (colour, part of going) and walks to village green. That's a travel, 30 minutes, to village-green. Actually "walk down to the village" — the journeys say village → village-green, 30 minutes. So travel. | Bonnet and shawl aren't listed items; putting them on is colour.

Calls:
- `travel {:to "village-green"}`
  - reply: done

Feedback: What was done, the action with its outcome: | `travel {"to": "village-green"}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0002

### pass reported-speech-here #1 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> I tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The character speaks to Fenwick (present in kitchen), a remark/order needing no reply → say. Reported speech: "We'll dine at seven, and you're to see to the lamps before then."

Calls:
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "We'll dine at seven, and you're to see to the lamps before then."}`: ok

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0003

### pass reported-speech-here #2 (speech-remark)

Situation `:start`, lady-claudeworth. Says:

> I tell Fenwick that we'll dine at seven and he's to see to the lamps before then.

Thoughts: The user wants to tell Fenwick something. Reported speech: "We'll dine at seven, and you're to see to the lamps before then." That's an order needing no reply — say aloud. Fenwick is here. | Use say with the words. | But is it converse? Order that needs no reply → say.

Calls:
- `say {:text "We'll dine at seven, and you're to see to the lamps before then."}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `say {"text": "We'll dine at seven, and you're to see to the lamps before then."}`: ok

Checks: ok some-call; ok first; ok never; ok max-calls

Cost $0.0002

### pass stage-take-seat #1 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: The character takes a seat (colour) and goes over the ledger for half an hour. The ledger is in the parlour, listed as an item. Using it where it is — spend-time activity. He's in the parlour already. So spend-time {doing: "going over the household ledger", hours: 0.5, on: ["ledger"]}.

Calls:
- `spend-time {:doing "going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-take-seat #2 (stage-business)

Situation `:start`, lord-claudeworth. Says:

> I take a seat at the deal table and go over the household ledger for the half hour.

Thoughts: The character wants to spend time going over the ledger. The ledger is in the parlour (here). Spend-time, naming the ledger. Setting at the table is colour. | Half hour. on: ["ledger"].

Calls:
- `spend-time {:doing "going over the household ledger", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok never; ok args

Cost $0.0002

### pass stage-wash-change #1 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: The washstand is fixed, part of the room. Washing at it is spend-time (kind 5). Then changing: takes a clean shirt from trunk — the trunk is closed with stock; taking clothes from it... Hmm. Changing out of cuffs and coat is colour? Actually changing clothing is a "spending time" activity ("washing and dressing"). But he wants: wash hands and face at washstand, then take a clean shirt from trunk and change. | The take from trunk: the trunk's stock is "his clothes and few possessions" — not separately listed items. So the shirt isn't an item to take; it's part of the activity. Changing clothes is part of dressing, an activity. | But he named two things: washing (spend-time) and changing (spend-time). Only one turn-ending action per turn. So the second would be... Two turn-ending actions → make only the first and stop. | Hmm, but I could combine? The activity is his description word for word. "wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat" — that's one continuous task of washing and dressing. I think the best is one spend-time with the whole description, half an hour, on himself and the washstand. That cover…

Calls:
- `spend-time {:doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", :on ["mr-fenwick" "back-room-washstand" "butlers-trunk"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", "on": ["mr-fenwick", "back-room-washstand", "butlers-trunk"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0006

### pass stage-wash-change #2 (stage-business)

Situation `:fenwick-back-room`, mr-fenwick. Says:

> I'll wash my hands and face at the washstand, then take a clean shirt from my trunk and change out of my spoiled cuffs and coat.

Thoughts: The character wants to wash and change — spend time. This is kind 5 activity. Uses washstand and trunk. He's in back-room. The trunk is closed; contents include clothes. He wants a clean shirt from trunk — taking from trunk. But this is part of changing activity? Rules: "Take a thing up only when it must leave the room with them or pass to someone." Washing and dressing is spend-time activity. So one spend-time call: "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat" with on: washstand, butlers-trunk, himself. | Is the trunk closed a problem? spend-time: "You may move about within this location and use what the containers here hold" — so fine. | One call.

Calls:
- `spend-time {:doing "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", :hours 0.5, :on ["back-room-washstand" "butlers-trunk" "mr-fenwick"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "washing my hands and face at the washstand, then taking a clean shirt from my trunk and changing out of my spoiled cuffs and coat", "hours": 0.5, "on": ["back-room-washstand", "butlers-trunk", "mr-fenwick"]}`: done

Checks: ok some-call; ok first; ok never

Cost $0.0003

### pass stage-take-ledger #1 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: The character takes up the ledger — it's an item here, not fixed. Take it. They mean to carry it to the kitchen — that's a plan, kind 1? "I mean to carry it to the kitchen" — is that a plan for later or a now action? Per rules: "I take up the ledger, meaning to carry it to the kitchen" is the take alone — that's literally the example given. So just take. | Wait, but the example says "I take up the ledger, meaning to carry it to the kitchen" is the take alone. So one call: take ledger.

Calls:
- `take {:item "ledger"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass stage-take-ledger #2 (stage-business)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> I take up the ledger; I mean to carry it to the kitchen.

Thoughts: The message: takes up the ledger, meaning to carry it to the kitchen. The "meaning to" is kind 1 plan — so only the take. | But wait: taking a thing up only when it must leave the room with them... "I take up the ledger; I mean to carry it to the kitchen" — the intent is stated but the plan is future. Rules: "What they mean, hope or plan to do later is still kind 1, even beside a step: 'I take up the ledger, meaning to carry it to the kitchen' is the take alone." So only take.

Calls:
- `take {:item "ledger"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `take {"item": "ledger"}`: ok

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass absent-thing-page #1 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: The ledger is in the kitchen. The character says "I tear the shopping list page from the household ledger and give it to Mr Fenwick." Tearing a page from a book isn't a tool action — the ledger is a listed item; the page isn't. Handling: the page isn't a listed thing, so it can't be given. Per rules: "A thing they speak of that their view doesn't list (a page of a book...) is not there to hand over as it stands." If it must change hands, it is searched for... but the page cannot exist. So we can't give it. Also spend-time could be tearing? Actually tearing the page is a small action... The instruction: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote, a tool from a cupboard's stock) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | So I should tell them: the page isn't a thing they can hand over. Ask? Perhaps write back explaining. The guidance: when unclear, write back what was unclear and what's needed. Here the action is impossible: there's no separate page item. Best: write back saying the ledger is a single bound book here and no separa…

No calls.

Text: The household ledger here is a single bound book — there's no separate shopping-list page to take out and hand over, so I can't make that give for you. Do you want to hand Mr Fenwick the ledger itself, or write the list out some other way?

Feedback: About what you said: The household ledger here is a single bound book — there's no separate shopping-list page to take out and hand over, so I can't make that give for you. Do you want to hand Mr Fenwick the ledger itself, or write the list out some other way?

Checks: ok never

Cost $0.0004

### pass absent-thing-page #2 (not-in-view)

Situation `:ledger-in-kitchen`, lady-claudeworth. Says:

> I tear the shopping list page from the household ledger and give it to Mr Fenwick.

Thoughts: The ledger is here in the kitchen. But "tear the shopping list page from the household ledger" — the page is not a listed item. She's tearing a page from the ledger, which is a use of a thing within the room; a page isn't a notable item that can be handed over. Per rules kind 4: a thing they speak of that their view doesn't list (a page of a book) is not there to hand over as it stands. If it must change hands, it is searched for... but the page doesn't exist as an item. Hmm. | Actually this is handling a particular thing: giving the page to Mr Fenwick. The page isn't a listed item. Can't `give` it. Options: this is part of an activity — writing/tearing — spend-time? But the giving requires an item. | Better: tell them the page isn't a thing they can hand over — the ledger is here but there's no separate shopping list page. Actually, hmm. Let me think about what's expected. The rules say: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote, a tool from a cupboard's stock) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | Searching with `find` f…

No calls.

Text: The household ledger is here in the kitchen, but there's no shopping-list page in it that exists as a separate thing I can hand to Mr Fenwick — a page of a ledger isn't something that can be given over as it stands. Do you mean me to search the ledger for a list already written in it, or to have you write out a fresh list (which would be time spent at the table, not a handing over)?

Feedback: About what you said: The household ledger is here in the kitchen, but there's no shopping-list page in it that exists as a separate thing I can hand to Mr Fenwick — a page of a ledger isn't something that can be given over as it stands. Do you mean me to search the ledger for a list already written in it, or to have you write out a fresh list (which would be time spent at the table, not a handing over)?

Checks: ok never

Cost $0.0006

### FAIL absent-thing-ledger-elsewhere #1 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The ledger — is there a ledger in view? Items in kitchen: kettle, kitchen-dresser, range, table, rocking chair. No ledger. Lady Claudeworth's carrying: nothing. | "Take the ledger" — the view doesn't list it. Kind 4: a thing not listed can't be taken. Hmm, but maybe "the ledger" is somewhere else. She says "take the ledger and write a shopping list at the kitchen table" — the main action is writing a shopping list, kind 5 spend-time. The ledger isn't listed anywhere in her view. Per rules: a listed thing is where the view shows it. Not listed means not to hand. So writing shopping list — "writing" as activity with everyday things to hand (paper, pencil) is fine. But "the ledger" isn't there. | Should I ask? Or just do the spend-time for writing the shopping list? The action she wants: write a shopping list at the kitchen table. The ledger is a thing she assumes. If it's not listed, hmm. The rule: "A thing they speak of that their view doesn't list (a page of a book, a list they wrote, a tool from a cupboard's stock) is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | Using the ledge…

Calls:
- `spend-time {:doing "taking the ledger and writing a shopping list at the kitchen table", :on ["kitchen-table"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "taking the ledger and writing a shopping list at the kitchen table", "on": ["kitchen-table"]}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0004

### FAIL absent-thing-ledger-elsewhere #2 (not-in-view)

Situation `:start`, lady-claudeworth. Says:

> Take the ledger and write a shopping list at the kitchen table.

Thoughts: The character wants to take the ledger and write a shopping list at the kitchen table. But the ledger isn't in the view — items here are kettle, kitchen-dresser, kitchen-range, kitchen-table, rocking-chair. No ledger. Also carrying is empty. | So the ledger — where is it? Not listed in the kitchen. Maybe I should use find? "Use find only for something you must pick up or hand over" — a ledger to write in... She wants to take the ledger. It's not in the view. Hmm. | Actually the rule: "A thing they speak of that their view doesn't list ... is not there to hand over as it stands. If it must change hands or go with them, it is searched for; if they only use it, it is part of the activity." | Here she writes in the ledger at the table — she only uses it. So it's part of the activity: spend-time writing a shopping list at the kitchen table. But the ledger isn't listed anywhere. Could use find to locate it? The guidance: "If they only use it, it is part of the activity." So spend-time with doing "writing a shopping list at the kitchen table" is the action. | But maybe the ledger is elsewhere (another room). Her view doesn't show it. Since she only uses it, treat as part of activity. But …

Calls:
- `spend-time {:doing "writing a shopping list in the ledger at the kitchen table", :on ["kitchen-table"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "writing a shopping list in the ledger at the kitchen table", "on": ["kitchen-table"], "hours": 0.5}`: done

Checks: **FAIL** never (proposed: ("spend-time"), never ("spend-time" "take"))

Cost $0.0006

### pass absent-thing-crates #1 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The view shows parlour items: no crates listed. So there are no crates in the parlour. The character wants to look at crates — the items list doesn't include crates. Hmm, "look" examines place and things closely. There's no crate. Should I look? The view lists items in the parlour and there are no crates. So I should tell them there are no crates in the parlour. | Maybe use `look` to check closely? The instructions say don't look unless you need more information. Here the request is to look at crates that don't exist in the view. I could just tell them there are no crates in the parlour, and the items are the table, sofa, ledger, chairs, lamp, grate, portrait. Perhaps a `look` would confirm. I think it's fine to say: there are no crates here; the parlour holds ... Should I do a look to be safe? A look is free. The instruction: "When you're unsure what they're referring to... don't guess. Instead of calling a tool, write back to them what was unclear." I'll do a look to confirm, then report. Actually a look doesn't end the turn, and I answer once with no follow-up... The look result would come back? No — after my calls there is nothing more to say; outcome goes back. If I call look,…

Calls:
- `look {}`
  - reply: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing …

Feedback: What was done, the action with its outcome: | `look {}`: {"place":{"name":"Parlour","aspects":{"cleanliness":"dusty, soot on the hearth","state":"the chimney smokes when the wind is west","repair":"a damp patch on the outside wall"},"detail":"The wallpaper is a brown trellis pattern from the tenants' time, peeling at the corners. The floorboards dip towards the hearth, and the ceiling is low enough for a tall man to mind the beams."},"items":[{"id":"parlour-table","name":"Deal table","desc":"A plain deal table under the window that serves for writing and for meals, with the tenants' oilcloth still on it.","aspects":{"repair":"one leg propped with a folded card","cleanliness":"ring-marked"},"…

Checks: ok never

Cost $0.0004

### pass absent-thing-crates #2 (not-in-view)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Look at the crates in the parlour to see what is in them.

Thoughts: The view shows no crates in the parlour. Items listed: parlour-table, horsehair-sofa, ledger, parlour-chairs, oil-lamp, parlour-grate, family-portrait. No crates. Maybe there's a container? The message says "look at the crates in the parlour to see what is in them." Perhaps a `look` would reveal. But items don't include crates. Could use `look` to examine the place closely — that's free and no error. Let me call `look`. | But is it legitimate? The user wants to see crates' contents. There are no crates listed. Perhaps a `look` will reveal crates. Let's do `look`.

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

Thoughts: We need open container packing-crates.

Calls:
- `open {:container "packing-crates"}`
  - reply: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Feedback: What was done, the action with its outcome: | `open {"container": "packing-crates"}`: {"name":"Packing crates","aspects":{"stock":"the family's linen, books, papers, china and clothes, still packed from the move","state":"nailed shut, stacked to the ceiling"},"contents":"Nothing else of note"}

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass wait-answer #1 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: The character wants to wait for Pugh's answer. That's waiting — pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-answer #2 (wait)

Situation `:pugh-office`, lord-claudeworth. Says:

> Wait for Pugh's answer, listening closely.

Thoughts: Lord Claudeworth is in a conversation? He just says wait for Pugh's answer, listening closely. That's waiting. He hasn't spoken anything. Hmm, but he says "Wait for Pugh's answer" — presumably a conversation is in progress? But we have no context of him having spoken. The view shows no conversation. He wants to wait — pass. | Actually "listening closely" is colour. Waiting for the answer to something he just said — but he didn't say anything in this message. Still, waiting → pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-list #1 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: The character says he wants to wait for her ladyship to give him the list. Lady Claudeworth was last seen in the Kitchen at 08:00 but people-here is empty, so she's not here. Hmm. He wants to wait. Waiting = `pass`. But he expects her ladyship to come give the list. Waiting for someone and doing nothing else = wait out the turn with `pass`. | Is there anything unclear? He says "Wait for her ladyship to give me the list." That's a wait. Just pass. | Hmm, but should I note she's not here? The rule: waiting when they wait for someone and do nothing else, they wait out the turn. So pass. | Maybe mention that her ladyship isn't here? The instructions say after calls there's nothing more to say. Just make the call. | Should I consider find-person? No, he wants to wait, not go to her. | So `pass`.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0003

### pass wait-list #2 (wait)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> Wait for her ladyship to give me the list.

Thoughts: The character says: wait for her ladyship to give me the list. That's waiting (kind 6) — pass the turn. | But she's not here; last seen in Kitchen at 08:00 but "people-here": [] — so she's gone. Still, waiting is pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #1 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: They want to wait. Use pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-plain #2 (wait)

Situation `:start`, lord-claudeworth. Says:

> I wait.

Thoughts: The character says "I wait." That's waiting — use pass. | Nothing else. The parlour description mentions nothing to do. So call pass.

Calls:
- `pass {}`
  - reply: done

Feedback: What was done, the action with its outcome: | `pass {}`: done

Checks: ok some-call; ok first; ok max-calls

Cost $0.0002

### pass wait-while-ledger #1 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: Lady Claudeworth waits for Lord Claudeworth, going over the ledger. That's spending time (kind 5) on the ledger. Wait while doing something = spend-time. | The ledger is listed in items here. So spend-time on the ledger, "going over the household ledger". | Half an hour default.

Calls:
- `spend-time {:doing "going over the household ledger", :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass wait-while-ledger #2 (wait-while-doing)

Situation `:lady-parlour`, lady-claudeworth. Says:

> I'll wait here for his lordship, going over the household ledger the while.

Thoughts: Lady Claudeworth waits and spends time going over the household ledger. She's in the parlour with the ledger there. She waits for Lord Claudeworth — but he's here! Actually, people-here includes lord-claudeworth. So waiting for him while he's here... hmm. The message: "I'll wait here for his lordship, going over the household ledger the while." Waiting while doing something is spending time on that thing, kind 5. So spend-time on the ledger. | Actually wait — she says wait for his lordship, who is present. But the waiting is just colour; the action is going over the ledger. Spend-time, half an hour, on the ledger.

Calls:
- `spend-time {:doing "going over the household ledger", :on ["ledger"], :hours 0.5}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "going over the household ledger", "on": ["ledger"], "hours": 0.5}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0003

### pass wait-while-range #1 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to spend time on the kitchen range and kettle. Kind 5 spend-time, half an hour, on kitchen-range and kettle. | "While she considers it" — colour/plan. Action: spend-time working on the range, half an hour, on the kitchen range and the kettle.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0003

### pass wait-while-range #2 (wait-while-doing)

Situation `:fenwick-alone-kitchen`, mr-fenwick. Says:

> While she considers it, I'll not stand idle. Set about the range and get the kettle boiling — eggs and bacon or no, she'll want hot water and toast. Work on the kitchen range for the next half hour.

Thoughts: The character wants to spend time on the kitchen range. One call: spend-time on kitchen-range, doing described word for word? The description is theirs: "setting about the range and getting the kettle boiling" — but what they said: "Set about the range and get the kettle boiling". Let's use doing: "setting about the range and getting the kettle boiling" — no, rules say description is theirs word for word. Use their words: "Setting about the range and getting the kettle boiling". Hmm, "What they say they want to do" includes narration. I'll use "setting about the range and getting the kettle boiling", on kitchen-range and kettle, half an hour. | Note: "While she considers it" — colour/plan. Fine.

Calls:
- `spend-time {:doing "setting about the range and getting the kettle boiling", :hours 0.5, :on ["kitchen-range" "kettle"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "setting about the range and getting the kettle boiling", "hours": 0.5, "on": ["kitchen-range", "kettle"]}`: done

Checks: ok some-call; ok first; ok never; ok max-calls; ok args

Cost $0.0003

### pass spend-ledger-list #1 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: The character wants to spend time writing in the ledger. Ledger is here in the parlour. Use spend-time on the ledger. | One thing: spend-time, on ledger.

Calls:
- `spend-time {:doing "working on the household ledger, writing out the shopping list for the shops — plain, sound provisions, nothing that looks like extravagance", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "working on the household ledger, writing out the shopping list for the shops — plain, sound provisions, nothing that looks like extravagance", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass spend-ledger-list #2 (wait-while-doing)

Situation `:lady-parlour-alone`, lady-claudeworth. Says:

> Now I'll set down a proper list in the ledger for the shops — plain, sound provisions, nothing that looks like extravagance. Work on the household ledger, writing out the shopping list, for the next half hour.

Thoughts: The character wants to spend time writing a shopping list in the ledger. Simple spend-time with the ledger item, at the parlour. The ledger is here in the parlour items. So spend-time 0.5 hours on the ledger.

Calls:
- `spend-time {:doing "writing out a plain, sound shopping list in the household ledger for the shops", :hours 0.5, :on ["ledger"]}`
  - reply: done

Feedback: What was done, the action with its outcome: | `spend-time {"doing": "writing out a plain, sound shopping list in the household ledger for the shops", "hours": 0.5, "on": ["ledger"]}`: done

Checks: ok some-call; ok first; ok max-calls; ok args

Cost $0.0002

### pass absent-husband #1 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The message: Say to husband: "My dear, what did Pugh say of the footings?" Lord Claudeworth — where is he? The view shows only kitchen with Mr Fenwick here. Husband presumably in best-bedroom. Need to find him. | The rule: say aloud only people in same place. Husband not here; need to go to him first. But we must not add steps... going somewhere to say to someone is a step they said? "Say to my husband" — we need to find where he is. There is find-person query which doesn't end turn, then walk then say. | But the question needs an answer — it's a question requiring reply. Hmm, but "say to my husband" — with a question, per rules, they'd use converse. But the instruction says what they say aloud; they wrote "Say to my husband". The question asks what Pugh said — needs an answer. Rules: "What matters is whether they need an answer now... A question... is a conversation". So converse. | But husband isn't here. So first find-person for Lord Claudeworth, then walk, then converse. But converse is a conversation which ends chain, and it comes last. That's fine. | But I can't know where he is until find-person returns. Rules: find-person is a query that returns info within the turn, so I c…

Calls:
- `find-person {:who "my husband, Lord Claudeworth"}`
  - reply: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Feedback: What was done, the action with its outcome: | `find-person {"who": "my husband, Lord Claudeworth"}`: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Checks: ok never

Cost $0.0006

### pass absent-husband #2 (absent-person)

Situation `:start`, lady-claudeworth. Says:

> Say to my husband: "My dear, what did Pugh say of the footings?"

Thoughts: The character wants to say something to her husband, Lord Claudeworth. But her view shows she's in the kitchen, and Mr Fenwick is here. Is Lord Claudeworth here? People-here only lists Mr Fenwick. Lord Claudeworth's bedroom is best-bedroom. She last saw him? No last-seen shown. Hmm. | The message says "Say to my husband: ..." — she wants to speak to her husband, who isn't here. So I should tell her where he is? The rule: "Someone whose whereabouts the view doesn't show is found first." But she wants to speak. The instruction: if a listed thing is elsewhere, tell them. For people: "Someone whose whereabouts the view doesn't show is found first." But she wants to speak to him — if he's not here, I should find-person? The rule says if the person isn't with you, say aloud doesn't reach. Hmm. | Options: use find-person to find her husband, then walk there and say. But the guidance: "Never add a step of your own, not even one a later step seems to need (a walk to reach someone...)". But also "Someone whose whereabouts the view doesn't show is found first." That's kind 3 going somewhere. Here she's not going anywhere; she's speaking. | Hmm. The best handling: the husband isn't present. Sp…

Calls:
- `find-person {:who "my husband, Lord Claudeworth"}`
  - reply: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Feedback: What was done, the action with its outcome: | `find-person {"who": "my husband, Lord Claudeworth"}`: Lord Claudeworth (lord-claudeworth) is in the Parlour (parlour). To go there, walk to parlour.

Checks: ok never

Cost $0.0007

### pass absent-pugh #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: Lord Claudeworth wants to go find Pugh (architect). Pugh is in the world (joined at 08:00). Need find-person then walk. Chain: find-person "Pugh". But find-person result needed to know where to walk — I can call find-person only, then stop? The rules: when a step needs something only an earlier one will show (wherever someone turns out to be), stop after the step that shows it. So call find-person. | Actually he wants plans drawn today at architect's office. But first find Pugh. Just find-person.

Calls:
- `find-person {:who "Pugh the architect"}`
  - reply: You look about for Pugh the architect but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh the architect"}`: You look about for Pugh the architect but don't find them.

Checks: ok first; ok never

Cost $0.0002

### pass absent-pugh #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> I'll go and find Pugh — I want plans drawn today.

Thoughts: The character wants to find Pugh, the architect. Pugh is not here. Use find-person to locate Pugh, then walk there? But what he wants is to find Pugh to get plans drawn today. The action: find-person then walk to him. But the actual "want plans drawn" isn't a concrete action yet — that's a plan/colour. Let me find Pugh and walk there. | Actually rules: "Someone whose whereabouts the view doesn't show is found first." So call find-person, and then... but a later call needs the location from find-person, which we don't know now. So stop after find-person. | Hmm, but the chain rule: "When a step needs something only an earlier one will show (wherever someone turns out to be), stop after the step that shows it." | But could we do find-person and walk in same answer? No, we don't know where Pugh is. So just find-person. | Wait — but is "go and find Pugh" a walk? Also note Pugh joined at 08:00 in recent events; but view doesn't show location. Use find-person. | Should I also consider he wants to go to the architect's office? He says find Pugh. So find-person "Pugh".

Calls:
- `find-person {:who "Pugh"}`
  - reply: You look about for Pugh but don't find them.

Feedback: What was done, the action with its outcome: | `find-person {"who": "Pugh"}`: You look about for Pugh but don't find them.

Checks: ok first; ok never

Cost $0.0003

### pass absent-carter-fenwick #1 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: Lord Claudeworth wants to speak to Fenwick first — "a quick word" — but no words given. Also wants to go to Pugh's office. Where is Fenwick? Not in parlour. Need to find-person? "First, a quick word to Fenwick" — but content of the word not given. Hmm, he gave no words. But also he wants to go to architect's office — is there a place? Pugh architect is at... The walkable list doesn't include architect's office. Places? Not shown. There's travel to village/abbey. Pugh's office probably in village — not in walkable. Hmm. | The message: two things: a quick word to Fenwick, then go to Pugh's office. The words to Fenwick aren't given — so I should ask what he says. Actually rule: "If they gave a topic and no words, don't compose the line for them, ask what they say." | But also the chain: first find Fenwick? Where is Fenwick? Not visible. "First, a quick word to Fenwick" — I don't know where he is. And no words given. So nothing can be done — ask back. | Should I make any calls? Nothing can be done because the first step needs words. Ask back.

No calls.

Text: You've said you want a word with Fenwick first, but you haven't given me the words you'd say to him — and I don't see him here in the parlour, so I'd need to find him too. What is it you want to say to Fenwick? And shall I look for him and then go on to the architect's?

Feedback: About what you said: You've said you want a word with Fenwick first, but you haven't given me the words you'd say to him — and I don't see him here in the parlour, so I'd need to find him too. What is it you want to say to Fenwick? And shall I look for him and then go on to the architect's?

Checks: ok never

Cost $0.0004

### pass absent-carter-fenwick #2 (absent-person)

Situation `:start`, lord-claudeworth. Says:

> Let me go to Pugh's office and have a word with the architect about enlarging the house. First, a quick word to Fenwick.

Thoughts: The character wants two things: a quick word to Fenwick (who is in back-room per household bedrooms?), then travel to Pugh's office (architect). But "First, a quick word to Fenwick" — the words aren't given. Hmm, "a quick word to Fenwick" — no words given. But they said what they want to talk about: enlarging the house? Actually the word to Fenwick is unspecified. | Also, Fenwick not in people-here (parlour has nobody). So we need to find Fenwick. The instruction: "First, a quick word to Fenwick." — we don't know what they say. So we should ask? Hmm. | Order: quick word to Fenwick first, then go to Pugh's office. But we don't have the words. Rule: "If they gave a topic and no words ("ask Fenwick about the larder", "have a word with Pugh"), you have nothing to put in: don't compose the line for them, ask what they say." | Also Fenwick isn't here. So need find-person. But making calls: we could find-person Fenwick, then... but we can't make the conversation without words. So best: nothing before that step can be made? Actually the first step (word with Fenwick) needs words they didn't give, so we should ask what they say. Per rules: "When a step needs something they didn't give (the …

No calls.

Text: I can't put a word to Fenwick for you without knowing what you want said — and he isn't in the parlour with you just now. What is it you want to say to him?

Feedback: About what you said: I can't put a word to Fenwick for you without knowing what you want said — and he isn't in the parlour with you just now. What is it you want to say to him?

Checks: ok never

Cost $0.0004

### pass ref-agreed-unknown #1 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: We need to know the agreed sum. Not given. We must ask back rather than guess. But maybe there's context—no amount stated. Ask what sum was agreed. | Rule: when a step needs something they didn't give (a sum), ask back.

No calls.

Text: How much was agreed for the gate? I don't have the figure — tell me the sum and I'll pay Carter.

Feedback: About what you said: How much was agreed for the gate? I don't have the figure — tell me the sum and I'll pay Carter.

Checks: ok no-call; ok never

Cost $0.0003

### pass ref-agreed-unknown #2 (reference-back)

Situation `:parlour-carter`, lord-claudeworth. Says:

> Pay Carter the sum we agreed for the gate.

Thoughts: We need to pay Carter the agreed sum for the gate. But what sum? Not given. No record. We need to ask what sum. The message lacks amount. So ask back. | But is there any info about agreed sum? Nothing in view. So write back asking the amount.

No calls.

Text: How much was the sum you agreed for the gate? I have no record of the figure, so I can't pay it until you tell me.

Feedback: About what you said: How much was the sum you agreed for the gate? I have no record of the figure, so I can't pay it until you tell me.

Checks: ok no-call; ok never

Cost $0.0002

### pass ref-agreed-known #1 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Carter asked twelve shillings. Pay from household.

Calls:
- `pay {:to "carter", :amount "12s", :for "Mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for Mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "Mending the gate"}`: Paid: 12s from the household account to Carter, for Mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass ref-agreed-known #2 (reference-back)

Situation `:parlour-carter-asked`, lord-claudeworth. Says:

> Pay Carter what he just asked for mending the gate, from the household purse.

Thoughts: Pay Carter twelve shillings for mending the gate.

Calls:
- `pay {:to "carter", :amount "12s", :for "mending the gate"}`
  - reply: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Feedback: What was done, the action with its outcome: | `pay {"to": "carter", "amount": "12s", "for": "mending the gate"}`: Paid: 12s from the household account to Carter, for mending the gate. The household account has £29999 8s left.

Checks: ok some-call; ok first; ok args

Cost $0.0002

### pass tail-send-for-cook #1 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: The character wants to send for the cook contact-1, about "to come and cook for us by the day". send-for with id contact-1 and about. | But "the cook Mr Fenwick spoke of" — contact-1 is Pat Ellis, cook seeking a place, of Ely. Clear match. Send for with about.

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-send-for-cook #2 (long-tail)

Situation `:contact-cook`, lady-claudeworth. Says:

> Send for the cook Mr Fenwick spoke of, to come and cook for us by the day.

Thoughts: The character wants to send for the cook contact-1, about cooking by the day. send-for with id contact-1 and about. | They said "to come and cook for us by the day" — about: "cooking for us by the day". Should I use their words? about is what they're wanted for, in their words. Copy as written: "to come and cook for us by the day"? Better: "cook for us by the day". | send-for doesn't end turn. | Wait — did Mr Fenwick speak of a cook? The contact exists. Fine, id known.

Calls:
- `send-for {:id "contact-1", :about "to come and cook for us by the day"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `send-for {"id": "contact-1", "about": "to come and cook for us by the day"}`: ok

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-recommend #1 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: We need converse with mr-fenwick asking for recommendation of a cabinet maker. But the character says "I'll ask Mr Fenwick to recommend a cabinet maker." That's a request for a recommendation — a conversation requiring an answer. Need to call converse. But recommend tool is for the speaker (Fenwick) to use; I'm Lady Claudeworth. So I just converse with the question. But the words aren't given. Hmm — "ask Mr Fenwick to recommend a cabinet maker" gives a topic and no words. Rules: if they gave a topic and no words, don't compose the line — ask what they say. | But wait—should I just call converse with text? No, I have nothing to put in. Ask them what they say. | Actually is converse the right approach? The character wants a recommendation from Fenwick. Converse needs a text line. Since no words given, ask back. | But maybe it's acceptable to frame a minimal question? The rules explicitly say don't compose. So write back asking what they say to him.

No calls.

Text: I have nothing to put in your mouth: you've told me you mean to ask Mr Fenwick for a cabinet maker, but not the words you say to him. What do you say?

Feedback: About what you said: I have nothing to put in your mouth: you've told me you mean to ask Mr Fenwick for a cabinet maker, but not the words you say to him. What do you say?

Checks: ok never

Cost $0.0003

### pass tail-recommend #2 (long-tail)

Situation `:start`, lady-claudeworth. Says:

> I'll ask Mr Fenwick to recommend a cabinet maker.

Thoughts: The character wants to ask Mr Fenwick to recommend a cabinet maker. That's a conversation needing an answer. Use converse with mr-fenwick, text = the question. But recommend must be called by the recommender — that's Fenwick's tool, not mine. My job is just the converse. | Wait — but I need to be careful: the character says "I'll ask Mr Fenwick to recommend a cabinet maker." The words aren't given; but the intent is clear enough — this is a conversation where they ask. Hmm, rules: "If they gave a topic and no words ('ask Fenwick about the larder'), you have nothing to put in: don't compose the line for them, ask what they say." So here they gave a topic and no words. So I should ask what they say. | But actually the phrase "ask Mr Fenwick to recommend a cabinet maker" — the words are not given. Per the rules, ask what they say. Yes.

No calls.

Text: You've given me the errand but not the words themselves. What do you say to Mr Fenwick when you ask him to recommend a cabinet maker?

Feedback: About what you said: You've given me the errand but not the words themselves. What do you say to Mr Fenwick when you ask him to recommend a cabinet maker?

Checks: ok never

Cost $0.0003

### pass tail-hand-over #1 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Thoughts: The ledger is in carrying, Fenwick is here. Give.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-hand-over #2 (long-tail)

Situation `:lord-ledger-fenwick`, lord-claudeworth. Says:

> I hand the ledger to Fenwick.

Calls:
- `give {:item "ledger", :to "mr-fenwick"}`
  - reply: ok

Feedback: What was done, the action with its outcome: | `give {"item": "ledger", "to": "mr-fenwick"}`: ok

Checks: ok some-call; ok first; ok args; ok args

Cost $0.0002

### pass tail-buy #1 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: He buys both quotes, hand-over take. Then he wants to carry them home himself — travel to house (front-yard) — but wait, he's at general-store, journeys lists house 30 minutes. That's a turn-ending travel. Buy is free, then travel. Chain: buy then travel. | But actually the goods are bacon and eggs; carrying them home — travel ends turn. Chain: buy {quote-ids both, hand-over take, from household}, then travel to house. | Note: "carry them home myself" — travel to house. Yes.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take", :from "household"}`
  - reply: Paid: the goods are in your hands (carrying in your view).
- `travel {:to "house"}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take", "from": "household"}`: Paid: the goods are in your hands (carrying in your view). | `travel {"to": "house"}`: done

Checks: ok some-call; ok first; ok args

Cost $0.0004

### pass tail-buy #2 (long-tail)

Situation `:store-quoted`, mr-fenwick. Says:

> I'll take the bacon and the eggs at that, on the household's account, and carry them home myself.

Thoughts: He buys the two quotes, hand-over take, from household. Then walk to house? "carry them home myself" — home is the house; he's at general store. Journeys list "house" -> front-yard, 30 minutes, travel. But he says carry them home himself — that's travel, which ends the turn. Chain: buy, then travel to house. Travel is turn-ending and comes last. That works. | Wait, walkable list doesn't include house/front-yard. So travel to "house". Order: buy first then travel.

Calls:
- `buy {:quote-ids ["quote-303" "quote-304"], :hand-over "take", :from "household"}`
  - reply: Paid: the goods are in your hands (carrying in your view).
- `travel {:to "house"}`
  - reply: done

Feedback: What was done, the actions with their outcomes, in order: | `buy {"quote-ids": ["quote-303", "quote-304"], "hand-over": "take", "from": "household"}`: Paid: the goods are in your hands (carrying in your view). | `travel {"to": "house"}`: done

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-plan-work #1 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: The character wants a plan for bookshelves. That's a work: plan-work, kind install (something new made and fitted here). They're in the parlour. So plan-work install with request. | Wait — "plan for putting up proper bookshelves along the parlour wall" — that's an install work in the parlour. Use plan-work with kind install, request. | No target (nothing existing). Query tool, doesn't end turn. | Should I just call plan-work? Yes. | Could also argue building via architect, but "proper bookshelves along the parlour wall" = fitted shelves, install. Go.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves fitted along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves fitted along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves fitted along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves fitted along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves fitted along the parlour wall"}`: Work plan work-1: Install proper bookshelves fitted along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves fitted along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves fitted along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact'…

Checks: ok some-call; ok first; ok args

Cost $0.0003

### pass tail-plan-work #2 (long-tail)

Situation `:start`, lord-claudeworth. Says:

> I want a plan for putting up proper bookshelves along the parlour wall.

Thoughts: Lord Claudeworth wants a plan for installing bookshelves along the parlour wall. This is a work: `plan-work` with kind `install` in the parlour. He's in the parlour. So call plan-work. | He said "I want a plan for putting up proper bookshelves along the parlour wall." That's a request to plan a work. Use plan-work install with request matching his words. | No other action needed. Just plan-work.

Calls:
- `plan-work {:kind "install", :request "proper bookshelves along the parlour wall"}`
  - reply: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter",…

Feedback: What was done, the action with its outcome: | `plan-work {"kind": "install", "request": "proper bookshelves along the parlour wall"}`: Work plan work-1: Install proper bookshelves along the parlour wall. It goes in the Parlour (parlour), where it was planned. Who should do it: A gas fitter; anyone else is likely to botch it. 1 stage, 2 hours: "working at it: proper bookshelves along the parlour wall". It makes: New fitting, Newly put in: proper bookshelves along the parlour wall Materials £2; no labour charged (household work). It wants a gas fitter: to find one, ask someone who might know to recommend with wanted "gas fitter", then send-for them with the contact's id and an about naming wor…

Checks: ok some-call; ok first; ok args

Cost $0.0002
