# Traversal: a walk can be stopped on the way

**Status:** draft plan, being built. The user answered questions 3.1, 3.3, 3.6, 3.8 and 3.9
(2026-11-30), and 3.2 after it was checked against Jev's documentation and one real call. Built
so far: phase 0 (a decision model is required), phase 1 (`space/walk-path`), phase 2 (`:via`
on a walk's move, and the candidates on a path) and the function that reads the
probabilities (`manor.judging.traversal`). The first use
of decision models (roadmap B30).

## 1. The problem and the rule

Nothing can keep a person out of a place (`docs/investigations/intrigue-open-items.md`, item
6). `walk` takes someone from any place in an area to any other in one step, passing through
nothing, so a guard in a gatehouse is never met.

The rule this plan builds: **a walk follows a path, and the first thing on the path that would
stop the walker ends the walk there.** What can stop a walker is, for now, a person engaged in
an activity; later, an aspect of a connection (barred, a moat). Whether it does stop them is
judged, never coded: one process covers a guard, a locked door the walker may have the key to,
and a moat the walker has a drawbridge for. Code finds the candidates, a decision model
(`manor.engine.models/decide!`) says which stops the walker, and code applies it.

Where the path holds no candidate, a walk is exactly as it is now, with no model call.

Not in this plan: connection aspects (another agent's work; phase 2 leaves the place for
them), sneaking (later, one more fact in the state the decision model reads), free-text
movement such as climbing in by a window, `travel` between areas, and routes round an
obstacle (section 5).

## 2. What the code is like now

- `space/path` gives the quickest route by total travel. Inside an area every connection has
  travel 0, so all routes tie and the one returned is not guaranteed to pass through the
  fewest places. In the three shipped worlds measured it happens to (no pair is longer than
  the fewest), but nothing makes it so.
- `walk` (`manor.ruleset.actions`) is a `:free` action whose `:effect` is one `:agent/moved`
  from here to the destination, seen by the people in both. Nobody in between sees anything.
  `custody/along` adds the walker's party to the same move.
- An effect is pure (world, actor, args to events), so a walk that asks a model can't stay a
  plain `:free` action. `read` and `invite` already change kind by their arguments
  (`:kind-for`): free when nothing needs judging, a `:query` with a `:query-fn` when something
  does. `query-services` gives a query `:bridge`, `:adjudicate` and `:recent`; it has no
  decision service yet.
- Someone engaged in an activity has `:busy {:activity "..." :until n}`, with `:asleep?`,
  `:hibernating?` and `:interrupted-by` where they apply. `spend-time` sets it for up to four
  hours and the person takes no turns meanwhile. So "guarding the gate, admitting only the
  consort's women" is already expressible, costs nothing while nobody comes, and needs no new
  state.
- `manor.engine.ask` has someone answer at once within another's turn, in a short call with
  the tools they are given, keeping their occupation. It is the nearest thing to a reaction.
- A decision model returns typed answers and no prose. Its mock answers no to a `noul` and the
  first option of a `choice`.

How long walks are, over every pair of places within walking distance of each other:

| World | Pairs | Places passed through (count of pairs) | Places passed that have a way round |
|---|---|---|---|
| claudeworth-medium | 2394 | 0: 152, 1: 504, 2: 680, 3: 476, 4: 254, 5: 144, 6: 154, 7: 30 | 18 of 6162 |
| claudeworth | 824 | 0: 84, 1: 202, 2: 292, 3: 178, 4: 52, 5: 16 | 0 of 1608 |
| palace-court | 344 | 0: 38, 1: 72, 2: 104, 3: 82, 4: 40, 5: 8 | 0 of 726 |

Two things follow. Most walks pass through one to three places, so in a busy house most walks
will have a candidate on the path (question 3.1). And the shipped maps are trees or nearly so:
a second route round an obstacle almost never exists, so routing round one can wait.

## 3. Open questions

Each has a recommendation; the phases in section 4 assume it.

**3.1 What switches this on? Decided: always on.** A decision model is required from now on,
so every run checks every walk that has a candidate on its path. `:decision-model` used to
default to nil, and `decide!` threw without one, in mock runs too; phase 0 (built) made it
required: the option defaults to `~typesafe/jev-latest`, and an explicit nil still makes the
first decision call throw, saying a decision model is required. Consequences to accept: every real
run needs `MANOR_OPENROUTER_API_KEY`, `:pi` runs included, and a busy house pays for a call on
most walks (about $0.00003 each at the size measured in 3.2).

**3.2 One choice question, or one yes/no question per candidate? Decided: one yes/no (`noul`)
per candidate, all in one request.** Checked against TypeSafe's documentation (the Choice page saved in
`docs/html-reference/`, and the Noul, State, Primitives, Models, Companion Noul and Advanced
pages at docs.typesafe.ai) and one real call:

- A request holds any number of questions of mixed types; the limit is size, 64k tokens for
  the state plus all questions and 32k for the state plus any one question. Each question is
  answered independently against the same state, and one answer is never context for another.
- One `noul` per item, built in code with the item in a structured `instructions` object
  (`{candidate: {...}, question: "..."}`), is a documented pattern: the Noul page checks a
  resume against each of several records this way. The Companion Noul page recommends one
  `noul` per option when more than one may apply or none may.
- A `choice` takes up to 255 options and always picks one. The documentation says a "none"
  option competes with the others for probability and often works badly, and recommends
  pairing the choice with a `noul` asking whether any option fits.
- A `noul` is the probability of yes; the documentation suggests 0.7 as a first threshold.

One call (a stall keeper walking past a cook chopping vegetables and a gate eunuch "admitting
only the consort's own women"), asking both shapes at once, 809 tokens, $0.000034:

| Question | Answer |
|---|---|
| `noul`: does the cook stop the walker? | 0.08 |
| `noul`: does the guard stop the walker? | 0.86 |
| `choice`: who is first to stop the walker? | guard 0.69, none 0.27, cook 0.04 (confidence 0.53) |

One case proves nothing about accuracy, but it shows the documented weakness: "none" took
probability from the guard. Per-candidate `noul`s also need no model reasoning about order,
and independence costs little since every question sees every candidate in the state.

**3.3 Is there a roll? Decided: no roll for now; built.** A candidate stops the walker when
its probability is over 50%, from the behaviour seen in 3.2 (0.08 against 0.86).
`traversal/stops?` is that one test, and `traversal/first-stopper` takes the candidates in the
order of the path and their probabilities and returns the first that stops the walker, or
nil; among several in one place, the first in the list. Both are there to be changed: a
different threshold, a roll, or candidates weighed together go into them and nowhere else.
The probabilities go to the llm log, and the outcome is recorded in the event, so replay
never asks again.

**3.4 Does the destination count?** A guard may stand beside the thing guarded, in the place
walked to, not in a place before it. But being "stopped" in the destination changes nothing by
itself: the walker is there either way. It matters only once a reaction exists (phase 6),
where the guard acts before the walker's next action. *Recommended: places passed through
only in phases 3 to 5; the destination's people become candidates for a reaction in phase 6.*
The place being left never counts: holding someone there is custody's business already.

**3.5 Where does a stopped walker stand?** *Recommended: stopped by a person, in that person's
place (they must be together to talk); stopped by a connection, later, in the place before
it.* The walker's party stops with them: the move simply goes to the stopping place.

**3.6 Who is a candidate? Decided.** Anyone at a place passed through who is busy, awake,
conscious, not hibernating and not already interrupted; never a member of the walker's own
party. Hibernating people don't count for now, so a guard must be kept out of hibernation,
and someone standing idle doesn't count, so guarding is a `spend-time`.

**3.7 What does the decision model read?** *Recommended, as named fields:* the walker (name,
position, appearance, aspects, physical state, what they visibly carry, who and what goes
with them), where from and to, and for each place passed through that holds a candidate its
name and description, and each candidate's name, position, physical state and activity text.
Not in the first version: recent events, relations, inner state. So "he was bribed two turns
ago" reaches the decision only if the guard's activity or an aspect says it. That is the
cheap end; the first real run shows whether it is enough. The questions' instructions are
templates under `resources/prompts/decisions/`.

**3.8 What is the stopped walker told? Decided: a fixed line,** "Stopped at {place} by {name}
who is {activity}", from a template. No reason is given; the reaction of phase 6 is where one
comes from.

**3.9 Do people in the places passed through see the walker pass? Decided: no; a separate
matter for later.** Only a walk that is stopped is seen in the place it stops, as any arrival
is.

**3.10 What does a failed decision call do?** *Recommended: as a failed query does now: the
walk doesn't happen, the walker is told to try again, and `:adjudication/failed` is recorded.*
The server-outage rule in AGENTS.md applies: no fallback.

**3.11 Other ways of moving.** `travel`, following, the hibernation move and GM moves don't go
through `walk`. *Recommended: `walk` only for now.* A follower goes with a leader's walk, so
that case is covered by the party. `travel` between areas needs its own thinking (a journey
of several rounds has no place to stop in) and is left out.

**3.12 The reaction (phase 6), in outline only.** The plan as given is a second decision call
choosing between a plain stop and a reaction turn. A request holds several questions, so this
can be a second question in the first call. The reaction itself is nearest to
`manor.engine.ask`: a short call for the person who stopped the walker, keeping their
occupation, with a few tools (speak, start a conversation, `act-on`, `take-hold`, or let them
pass). `ask` today allows only final answer tools and no queries, so it needs widening, and
that design is a document section of its own once phases 1 to 5 have run.

## 4. Phases

Each is a commit that leaves the tests and lint clean. Mechanics are tested on a fixture world
under `test/fixtures/` that has a chain of three or more connected places (check `burglary.edn`
and `household.edn` first; add a small one if neither has it).

0. **A decision model is required. Built.** `:decision-model` defaults to `~typesafe/jev-latest`
   (3.1); README-FOR-AGENTS, `docs/scenario-authoring.md` and `config/run.example.edn` say so.
   A mock run keeps the free mock decider; a real run makes its OpenRouter client on the first
   decision, so a run that never decides needs no key.
1. **A walk's path.** `space/walk-path`: the places from here to the destination over open
   travel-0 connections, fewest places first, ties broken by id so it is deterministic.
   No behaviour changes. **Built:** breadth-first over `exits` (sorted by id); nil outside the
   area, `[]` from a place to itself as `path` gives; tested on small maps built in
   `manor.space-test`. Nothing calls it yet.
2. **The move records its path, and candidates are collected.** `:agent/moved` gains `:via`
   (the places passed through), recorded only: nobody new sees the move (3.9). A new
   `manor.judging.traversal` has `candidates`: for a walker and a path, the places passed
   through that hold a candidate, each with its people (rule 3.6) and an empty `:connections`
   for the other agent's work. Pure; tests on the fixture. `walk` still always arrives.
   **Built:** `:via` is `(butlast (space/walk-path ...))` as a vector, left out when the
   destination is next door; the party's moves copy the walker's `:data`, so they carry the
   same `:via`. Other makers of `:agent/moved` don't record it. `traversal/candidates` gives
   `[{:place :people [{:id :place :activity}] :connections []}]` for the places passed
   through that hold a candidate, people sorted by id; `traversal/in-order` flattens it for
   `first-stopper` (a place's people, then its connections). "Busy, awake, not hibernating,
   not interrupted" is `occupation/engaged?` (asleep read from `:asleep?`); the ruleset's
   `call` keeps its own test, which reads asleep from the activity text "asleep". Tests on
   `test/fixtures/household.edn` (secretary's room to study passes gallery, staircase, hall).
3. **The decision request.** In `manor.judging.traversal`: `state` (3.7), `questions` (3.2)
   from templates in `resources/prompts/decisions/`; `first-stopper` (3.3, built) reads the
   answers.
   `docs/prompts.md` catalogues the templates.
   A small cases file and a REPL helper send written cases to the real model, to see the
   probabilities against the threshold; a dozen calls, reported with their cost.
4. **`walk` asks.** `query-services` gains `:decide`. `walk` gets a `:kind-for`: free, as now,
   when the path has no candidate; otherwise a query whose
   `:query-fn` asks and whose `:on-result` emits the move, to the destination or to the
   stopping place, with a `:traversal/stopped` event naming who stopped whom. Things to check
   while doing it: the walk still counts against `:per-turn` and not against a tight query
   limit (a speaking turn allows one query); `custody/along` and the hibernation wakings after
   a move still run; replay reproduces the world without a call. Mock tests with
   `:mock-decide`.
5. **The stopped walker is told and carries on.** The reply and narration of 3.8; the walker
   keeps their turn and may walk again, speak, or do anything else. The walk's tool text
   changes for all three audiences in the same commit (`docs/walk.md`, its `plain/`
   counterpart, and the interpreter's where it has one), since "you arrive at once" is no
   longer always true; the rules say in general terms that someone occupied at a place may
   stop those who pass. `docs/scenario-authoring.md` gets the contract. Then the experiment:
   a short real run (8 to 12 rounds, `:max-cost` 0.20, with the user's go-ahead) on
   `palace-court` with one person told to keep a gate and one with a reason to pass it.
6. **The reaction.** Designed after that run (3.12, 3.4).

Phase 5 changes nothing about how agents choose their way: see section 6.

Later, each its own piece: connection aspects as candidates; a route round an obstacle;
sneaking; movement as the outcome of a judged free-text act; `travel`.

## 5. Routes round an obstacle

Left out of the first build because the shipped maps almost never have one (section 2). When
it is wanted, per-candidate answers make it a loop in code: ask about the candidates on the
shortest path; if one stops the walker and a path avoiding it exists, ask only about the
candidates on that path not yet asked, and so on, each answer kept for the round under walker
and candidate. A walker who doesn't know of the obstacle arguably shouldn't avoid it, so
whether to reroute at all, and for whom, is a question for then.

## 6. Walks through places the walker wouldn't choose: left alone

A walk follows the fewest-places path, so a character may pass through, and be stopped in, a
place they would not have chosen or didn't know was on the way. Decided (the user,
2026-11-30): nothing is done about it for now. Agents' instructions say nothing about the way
a walk takes, about choosing a route, or about avoiding places, and phase 5 adds none of it:
agents working out their own routes walk by walk is the cost to avoid. The engine doesn't
pick a route by judgement either.

If it proves a problem in real runs, the idea to look at first is an optional way for a
walker to name places to avoid. An investigation of the options (one place per action, a
decision-model precheck with least-inappropriate routing, confirming the route with the
agent, telling the walker the way taken) found that on the shipped maps over 99% of places
passed have no way round, and that Jev ranks places for a walker sensibly but scores ordinary
duty between 0.5 and 0.83 on "out of place here", so it could rank routes but not gate them
(19 calls, one wording). None of it is built.
