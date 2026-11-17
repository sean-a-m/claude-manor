# The plain interface's harnesses

Two tools for measuring the interpreter (docs/plain-interface-design.md, phase 3): **interpreter
cases**, which give fixed messages to the interpreter alone, and **the run report**, which reads a
whole run's llm log with the character in the loop. Neither opens a port.

## Interpreter cases

```sh
clojure -M:plain-cases list                                   # the cases: id, kind, words
clojure -M:plain-cases run --approach first --repeat 2 --max-cost 0.10 --label my-edit
clojure -M:plain-cases run --only go-then-ask,take-give        # some cases
clojure -M:plain-cases run --kinds go-then-act,free-then-final # some kinds
clojure -M:plain-cases run --model deepseek/deepseek-v4.1-flash-1017 --effort medium
clojure -M:plain-cases compare a/results.edn b/results.edn [out.md]
```

`run` writes `test-runs/plain-cases/<label>-<time>/results.edn` (everything, machine-readable)
and `report.md` (a summary table by kind, then per case: the words, the interpreter's thoughts,
its calls with the engine's replies, its text, the character's feedback, each check), with each
case's run directory beside them. A real suite of 62 cases × 2 costs about $0.035 (the shared
system message caches); `--max-cost` (default $0.25) stops starting cases once it's spent.
These are real-model runs: move the suite's directory to `old-test-runs/` when done and keep it.

Options: `--approach first|chain|refuse` (default `first`), `--repeat N`, `--max-cost USD`,
`--label`, `--only ids`, `--kinds kinds`, `--model id` and `--effort low|medium|high` (over the
default interpreter, `deepseek/deepseek-v4.1-flash-1017` with low reasoning, routed to
inference-net as in the reviewed runs), `--cases file`. From the REPL:
`(manor.tools.plain-cases/run-suite {...})` takes the same as keys (`:interpreter` a full map of
call settings).

### How a case is played

`manor.tools.plain-cases/play-case`: a fresh mock run of `claudeworth-small` under
`test-runs/`, set up by the case's situation (people moved with `place!`, then scripted setup
actions through `turn/handle-call`, which must be accepted), then one message through
`plain/interpret!` with a session built as the seat builds one. So the interpreter gets the real
system message (preamble, guide, several-things, rules), the agent's tools and view, and the
recent events. Only the interpreter's requests go to the real model; conversations it starts,
judges and everyone else are the scenario's mock, free. Each case has its own run, so cases
don't affect each other. One message only: the character isn't asked again.

### Approaches

The three ways of handling a message with several things in it:

| approach | driver | what is expected |
|---|---|---|
| `:first` | `:plain-calls :first` (the default) | only the first thing is done |
| `:chain` | `:plain-calls :chain` (section 17 of the design) | the free steps and one turn-ending action, in order, from one response |
| `:refuse` | `:plain-calls :first` | nothing is done; the interpreter writes back asking for one thing |

`--approach` sets the driver and chooses which expectations are checked. It doesn't change the
guidance: that is what the tester edits.

### The cases file: `dev/plain_cases.edn`

`:situations` are named setups; `:cases` are `{:id :kind :situation :agent :says :quote :src
:expect :expect-by :note}`. The checks are on structure only, never on what the interpreter
wrote:

| key in `:expect` | meaning |
|---|---|
| `:no-call` | `:required` (nothing may be done), `:allowed`, or `:forbidden` (the default: something must be done) |
| `:first` | set of tools; the first action done must be one of them |
| `:sequence` | vector of sets: exactly that many actions done, each in its set |
| `:never` | set of tools that mustn't even be proposed |
| `:max-calls` | the most actions that may be done |
| `:args` | `{"tool" {:key value}}`: equal, one of a set, or containing every element of a vector |
| `:verbatim` | `{"tool" :key}`: that argument equals the case's `:quote` (surrounding quotation marks aside) |

"Done" means carried out by the engine (accepted or refused), not the interpreter's own mistake
and not a call left undone. `:expect` holds for every approach; `:expect-by {:first {...} :chain
{...} :refuse {...}}` is merged over it for the approach under test, for the several-things
cases whose right answer differs.

To add a case: pick or add a situation, write the words (from a digest in `docs/plain-review/`,
with `:src` naming it, or `"new"`), set `:kind` (reuse one, so the table groups it), and the
expectations; then `run --only <id>` with the mock first if the situation is new
(`plain-cases-test/every-situation-sets-up` plays every situation with a scripted interpreter).
If a result shows an expectation is wrong rather than the interpreter, fix the case and say why
in `:note`. Changing the cases file changes its digest, which results and comparisons show.

### What a tester edits

- the interpreter's guidance: `resources/prompts/interpreter/agent/preamble.md`,
  `interpreter/guide.md`, `interpreter/several-things.md` (and `interpreter/rules/...` variants,
  if wanted);
- for `:refuse` (and anything that changes what the character is told or asked):
  `resources/prompts/plain/` (the plain preamble and closing, the feedback templates), checked
  with the character in the loop (below), since cases don't call the character;
- for `:chain`, the mode's own templates: `interpreter/several-things-chain.md` in place of
  `several-things.md`, and the character's `plain/agent/preamble-chain.md` and
  `turn-closing-chain.md`; run with `--approach chain`. The guide and the preamble are shared, so
  check a change to them under both approaches.

Results record the git commit and dirty flag, a digest of `resources/prompts/plain/` and
`interpreter/`, and a digest of the cases file, so a comparison says what differed.

### Baseline (2026-11-13)

`docs/plain-review/cases/`: `baseline-first.md`/`.edn`, the present guidance under `:first`, and
`baseline-chain-present-guidance`, the same guidance with the chain driver (the guidance still
says one call), with `first-vs-chain-present-guidance.md` comparing them. The run directories are
in `old-test-runs/plain-cases-*` of the interpreter-guidance worktree.

## The run report: the character in the loop

```sh
clojure -M:plain-report report runs/<id>             # any run dir, read-only; prints the report
clojure -M:plain-report report <dir> out.md
clojure -M:plain-report play claudeworth-small --rounds 2 --max-cost 0.10 [--plain-calls chain] [--label x]
```

`report` reads a run's llm log and events (`manor.tools.plain-run-report/metrics`): character
messages and how many led to an action; turns and messages per turn; accepted actions and
interpreter calls per accepted action; rejections (`rejected:` and `error:` replies), questions
back (an interpreter answer with no call), messages with calls left undone, own mistakes (extra
interpreter calls for one message), forfeits; actions by tool; cost of characters, interpreter and
the rest; per agent; and a line per message. It works on the user's runs in the main checkout's
`runs/` (it only reads; without `out` it prints). For a test run it writes `plain-report.md` in
the run directory.

`--effort medium` sets the interpreter's reasoning effort; `--long` allows more than 4 rounds, for
a run the user has agreed to.

`play` starts a real run of the scenario on `:plain` under `test-runs/`, with the reviewed runs'
models (characters `deepseek/deepseek-v4.1-flash-1017` without reasoning, the default
interpreter), at most 4 rounds and `--max-cost` (default $0.10), then reports it. One round of
claudeworth-small cost about $0.02. Move the run to `old-test-runs/` afterwards.

## Left out

- "A round again" (branching a real run at round N into `test-runs/` and replaying a round):
  not built; `play` from the world-file start stands in.
- Cases don't continue after the first message (no second message from the character, no
  conversation lines from a real model), and use only `claudeworth-small`'s world.
- The run report counts "own mistakes" as extra interpreter calls per message, which in chain
  mode also covers its single correction, as in `:first`.
