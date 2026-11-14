# Tester 2: the first-only approach (branch `interpreter-first`)

Results of refining `:first` (one call per message is carried out). Files here:
`results.edn` / `report.md` (the final suite, 63 cases × 2), `baseline-vs-first.md` (against
`../cases/baseline-first`), `play-1..3.md` (run reports) and `play-*-digest.txt` (digests). The
run directories are in this worktree's `old-test-runs/` (`plain-first-play1..3`,
`plain-cases-first-*`).

## What changed

- `interpreter/several-things.md`: the first thing is the one that must happen first in the
  world (getting somewhere, finding someone or fetching a thing elsewhere before acting there),
  not the first in the sentence; one call for it, then one call with empty arguments for each
  further thing they said they do now: never carried out, they only mark the rest as not done so
  the driver tells the character. Plans ("meaning to …", "to be there when it opens") get no
  mark. Calls once not done are not the character's words.
- `interpreter/agent/preamble.md`: its last line no longer says "your tool call" (singular).
- `plain/rest-not-done.md`: "Only that first thing was done. The rest of what you said was not
  done; if you still want it, say the next part now, on its own."
- `plain.clj` (`without-undone-arguments`, test `calls-not-done-keep-no-arguments`): the session
  keeps the undone calls with `{}` arguments. Play 1 showed why: an undone `converse` with words
  the interpreter had guessed was read back on the next message ("Start a conversation with Mrs
  Bell") as if the character had said them.
- `dev/plain_cases.edn`: `:first` expectations allow a marking call where `:never` was there to
  catch a done action (go-then-topic, absent-thing-page, absent-husband, absent-carter-fenwick,
  journey-find-office); new case `go-first-said-last`.

## Numbers

Suite (repeat 2): 123/126 (98%), baseline 122/124 (98%). In the several-things kinds the rest
was marked in 25/28 runs (baseline guidance: none asked for; the earliest draft of this one 18/26).

| metric | 193933 (baseline) | play 1 (3 r) | play 2 (4 r) | play 3 (4 r) |
|---|---|---|---|---|
| messages per turn | 3.90 | 3.00 | 2.44 | 3.80 |
| interpreter calls per accepted action | 1.05 | 1.13 | 1.08 | 1.09 |
| rejections | 2 | 3 | 2 | 1 |
| questions back | 2 | 1 | 1 | 2 |
| messages with the rest reported | 2 / 82 | 9 / 36 | 11 / 39 | 11 / 38 |
| forfeits | 0 | 0 | 0 | 0 |
| cost per round | $0.0113 | $0.0103 | $0.0107 | $0.0077 |

Play 1 ran before the `{}` marks and the session fix; plays 2 and 3 are the final guidance.
