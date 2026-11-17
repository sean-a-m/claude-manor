# Tester 1: chain (2026-11-13)

The interpreter carries out a message's free steps and one turn-ending action as a chain of calls
from one response (`:plain-calls :chain`, docs/plain-interface-design.md section 17).

## Guidance

- `resources/prompts/interpreter/several-things.md`: the chain. Every call in the one response,
  side by side, in their order, because the interpreter isn't called again after the results; only
  the steps they say they do now (plans beside a step are still colour), none added (no walk to
  reach someone or the place of a later step, no take they didn't say); stop before a step that
  needs what they didn't give (words, a sum, a step) or what only an earlier step will show (an id
  in a room the view doesn't show, who is there, what is inside), or a condition only they can
  judge; a condition the engine checks itself ("if Fenwick is about") is just called and refused if
  false; at most one turn-ending action, last; nothing after a conversation; a once-a-turn tool at
  most once.
- `interpreter/agent/preamble.md`: "tool calls", and one line: one response a message, every call
  it needs side by side.
- What the character reads: `plain/agent/preamble.md` and `plain/agent/turn-closing.md` (a message
  may be one action or a few steps in order that lead to one thing; when the steps stop),
  `plain/chain-rest-not-done.md` (why the rest wasn't done, say it again).

## Files

- `chain-v10-full.{edn,md}`: the final guidance at the default interpreter (low reasoning), 73
  cases × 2.
- `chain-final-medium.{edn,md}`: the same guidance with `--effort medium`.
- `play-play1.md`, `play-play2.md`: 3-round plays at low effort (after the first and second
  revisions); `play-play3-medium.md`: 3 rounds, the final guidance, interpreter at medium. The
  runs are in this worktree's `old-test-runs/plain-chain-*`, the suites in
  `old-test-runs/plain-cases-chain-*`.
