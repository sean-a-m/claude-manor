# Tester 3: refuse (branch `interpreter-refuse`)

When a message holds more than one deed, the interpreter does nothing and writes back naming the
deeds and asking which one now. Driver `:plain-calls :first`; harness `--approach refuse`.

## Files

- `results.edn`, `report.md`: the final suite, `refuse-final-20261113-154127`, 71 cases × 2 (the
  `walk-into-pantry` expectation for `:refuse` was loosened afterwards; see its `:note`).
- `play-p1-present-character-guidance.md`: refuse interpreter, the character guidance unchanged (3 rounds).
- `play-p2-character-guidance-1.md`: plus the first character guidance (3 rounds).
- `play-p3-character-guidance-2.md`: plus "say only the first", "the one thing you do first" (3 rounds).
- `play-p4-character-guidance-2-4-rounds.md`: the same guidance, 4 rounds; its forfeit led to the
  last guidance change ("what follows a turn-ending action is a plan"), which no play has tested.
- `play-control-first-interpreter-refuse-character-guidance.md`: the control, the baseline
  `first` interpreter guidance with the refuse character guidance (3 rounds).

Run directories: `old-test-runs/plain-refuse-p*`, `old-test-runs/plain-control-*`,
`old-test-runs/plain-cases-refuse-*` in this worktree.

## Play metrics

| play | rounds | messages | with action | share | msgs/turn | interp calls/accepted | questions back | rejections | forfeits | $/round |
|---|---|---|---|---|---|---|---|---|---|---|
| baseline 193933 (`first`, old guidance) | 5 | 82 | 78 | 95% | 3.90 | 1.05 | 2 | 2 | 0 | 0.0113 |
| p1 refuse, old character guidance | 3 | 69 | 53 | 77% | 4.31 | 1.30 | 9 | 7 | 0 | 0.0228 |
| p2 refuse, character guidance 1 | 3 | 55 | 41 | 75% | 4.58 | 1.34 | 10 | 4 | 0 | 0.0199 |
| p3 refuse, character guidance 2 | 3 | 44 | 39 | 89% | 3.14 | 1.13 | 4 | 1 | 0 | 0.0140 |
| p4 refuse, character guidance 2 | 4 | 70 | 51 | 73% | 3.89 | 1.37 | 14 | 5 | 1 | 0.0143 |
| control: `first` + character guidance 2 | 3 | 42 | 36 | 86% | 3.82 | 1.17 | 4 | 2 | 0 | 0.0118 |

The baseline's turns ran 5 rounds and the others 3 or 4, and round 1 is cheaper (few agents
are awake), so compare $/round only roughly.
