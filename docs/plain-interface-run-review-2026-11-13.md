# The plain interface: a review of the first real runs (2026-11-13)

What the interpreter did with what characters said, read from the llm logs of the first runs on
`:interface :plain`. Nothing is decided here; it is the starting point for the interpreter's
guide (`resources/prompts/interpreter/guide.md`) and the cases harness.

## The runs

| Run (under `runs/`) | State |
|---|---|
| `claudeworth-small-20261112-194503` (2 rounds), `-193933` (6 rounds) | the present code: one action per message |
| `claudeworth-small-20261112-191229`, `-181343`, `claudeworth-medium-20261112-183053` | before decision 12: several calls per message, the interpreter called again after each result |
| `claudeworth-small-20261112-190932`, `claudeworth-medium-20261112-190837` | stopped in round 1: `:interpreter {:reasoning "low"}` (a string) gave HTTP 400 |

Digests of each (what a character said, the interpreter's thoughts and calls, the feedback) are in
`docs/plain-review/c-<run>.txt`, made from the llm log by `docs/plain-review/x.clj` (babashka, the
log on stdin) and `compact.py`. So the present code rests on 8 rounds and 96 interpreted messages.

## What works

Ids were resolved rightly throughout, and "walk to the village green" became `travel`. Quoted
speech was copied word for word. The present code had no forfeits and no mistakes of the
interpreter's own; its two rejections were once-a-turn speech limits. When it wrote back instead
of calling, it was right to ("the ledger is still in the parlour", "Pugh isn't with you").

## What goes wrong

1. **Stage business becomes item handling.** The interpreter has no outcome for "this needs no
   doing", so verbs in prose become item tools. "Take the kettle off" was `take kettle`, which the
   butler then carried about the house; it was put down with an invented "behind the kitchen
   dresser", then taken and put down again to "hang it over the fire". "Set the ledger on the
   table" was `take` then `put-down`. Handing over a shopping list took rounds 3 to 6 of `-193933`,
   with half an hour's `spend-time` "tearing the page out"; in `-194503` the list was simply spoken.
2. **One action per message against how characters write.** Nearly every message is "go there and
   do X". In 26 of the 82 interpreter calls of `-193933` its reasoning weighs that rule against the
   rules' "walk, then act there". The half not done is reported only when the interpreter itself
   made a second call (twice). Each small step is two model calls.
3. **`say` or `converse` by the character's verb, not their need.** A question put with "Say ..."
   is `say`, and "wait for the answer" is `pass`: one line each half hour. Given a topic and no
   words, the interpreter writes the opening line itself.
4. **Waiting** is sometimes `pass` and sometimes two hours of `spend-time`.
5. **The interpreter had no document of its own**, only the `:tools` rules, written to a character.
6. **Characters learn the tools anyway.** The feedback is the raw call and a JSON reply, and the
   plain rules still name tools; by round 2 they write "Say to Fenwick: ...". The raw feedback also
   tells them the interpreter's inventions as fact.
7. **Cost.** The interpreter was 47% of the spend of `-193933`, and 61 of its 82 calls were `walk`,
   `say`, `spend-time`, `pass`, `converse`, `travel` or `look`.

## Before decision 12 (several calls, called again after results)

In `-191229` and `-183053` the interpreter, called again after each tool result with no new words
from the character, went on by itself: it walked a butler to a second shop and wrote his speech,
sent for a cook the character hadn't asked for, wrote notes, and narrated scenes back. What it did
within its first response was mostly what the character had said.

## Three ways to handle several things in one message, to be tested

1. Carry out a short chain: the free steps that lead to one action, in one response, stopping at
   the first refusal, never called again after results.
2. Do the first thing only, then the character is asked what next (the present way).
3. Refuse a message with several things, and have the character say one.
