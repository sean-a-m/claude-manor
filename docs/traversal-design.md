# Traversal: a walk can be stopped on the way

**Status:** draft plan, nothing built. Open questions in section 3 need the user's answers
before phase 3. The first use of decision models (roadmap B30).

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

**3.1 What switches this on?** With "every busy person on the path is a candidate", a walk
through the kitchen at ten in the morning asks the decision model every time, in the manor
too. The answer will be "nobody" and the call is cheap, but it is a call on most walks, where
the constraint was no cost where nobody authors a restriction. Options: (a) accept it;
(b) checks run only when the run has a `:decision-model`, so it is the operator's choice per
run; (c) a scenario switch. *Recommended: (b) to start, since `decide!` throws without one
anyway, then measure calls per round in the first real run before deciding whether a narrower
candidate rule is needed.* A narrower rule would have to be structural (code can't read an
activity's text to tell guarding from peeling potatoes), and none suggests itself yet.

**3.2 One choice question, or one yes/no question per candidate?** The plan as given is one
`choice` over the candidates plus "none", the model picking the first that stops the walker.
The alternative is one `noul` per candidate in the same request ("does this stop the
walker?"), with code taking the first along the path. The second has three advantages: order
along the path is a fact code already knows, so the model isn't asked to work it out; each
candidate gets its own probability, which is what a roll needs (3.3); and an answer belongs to
one walker and one candidate, so a later reroute can reuse it without a cache of whole
decisions. Its risk is that candidates are judged separately when they act together (two
guards). *Recommended: per-candidate `noul`s, but settle it by trying both on a handful of
written cases against the real model before phase 4 is wired in (a dozen calls). I haven't
seen how Jev behaves on either shape, so this is a guess until then.*

**3.3 Is there a roll?** A decision model gives probabilities. Three choices: take the likeliest
answer; roll against the probability with `rng/roll` keyed by round, walker and candidate
(deterministic, and the same on a retry within the round); or ask a `score` question for the
chance and roll against that. The catch is that a model's probability is its uncertainty about
the right answer, which is not the same as the chance of the event: 0.6 may mean "I can't tell"
and not "slips past four times in ten". *Recommended: likeliest answer first, with the
probabilities in the log, and decide on rolling after reading them in a real run.* Either way
the outcome is recorded in the event, so replay never asks again.

**3.4 Does the destination count?** A guard may stand beside the thing guarded, in the place
walked to, not in a place before it. But being "stopped" in the destination changes nothing by
itself: the walker is there either way. It matters only once a reaction exists (phase 6),
where the guard acts before the walker's next action. *Recommended: places passed through
only in phases 3 to 5; the destination's people become candidates for a reaction in phase 6.*
The place being left never counts: holding someone there is custody's business already.

**3.5 Where does a stopped walker stand?** *Recommended: stopped by a person, in that person's
place (they must be together to talk); stopped by a connection, later, in the place before
it.* The walker's party stops with them: the move simply goes to the stopping place.

**3.6 Who is a candidate?** *Recommended: anyone at a place passed through who is busy, awake,
conscious, not hibernating and not already interrupted; and never a member of the walker's
own party.* Two doubts. Someone standing idle at a gate (they passed their turn) is not a
candidate under this rule, so guarding must be a `spend-time`; that seems right, and the rules
text should say so in general terms. And a hibernating person is by definition someone nobody
needs, kept busy by routine with no turns: a gate guard who hibernates would never stop
anyone. Leaving hibernators out is the simple rule, and scenario authors keep guards out of
hibernation; say if a guard's routine should count.

**3.7 What does the decision model read?** *Recommended, as named fields:* the walker (name,
position, appearance, aspects, physical state, what they visibly carry, who and what goes
with them), where from and to, and for each place passed through that holds a candidate its
name and description, and each candidate's name, position, physical state and activity text.
Not in the first version: recent events, relations, inner state. So "he was bribed two turns
ago" reaches the decision only if the guard's activity or an aspect says it. That is the
cheap end; the first real run shows whether it is enough. The questions' instructions are
templates under `resources/prompts/decisions/`.

**3.8 What is the stopped walker told?** There is no prose from a decision model, so the line
is built by code from facts: where they are, who stopped them and what that person is doing
("You got as far as the Gatehouse: Wang, who is guarding the gate, stopped you."). The people
present see a narrated line of the same event. No reason is given because none exists; the
reaction of phase 6 is where a reason comes from. Is that enough for phase 5?

**3.9 Do people in the places passed through see the walker pass?** Today they don't. The
general rule would be that you see who walks through the room you are in, which also lets
characters police a threshold themselves; the cost is one more line in those people's
prompts per passer, in the manor too. *Recommended: yes, as part of phase 2 (the event names
the places passed, and the people there see it), since otherwise a candidate who lets someone
by never knew they came. Sneaking later narrows it per observer.* Say no if the extra lines
are unwelcome and only candidates should see.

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

1. **A walk's path.** `space/walk-path`: the places from here to the destination over open
   travel-0 connections, fewest places first, ties broken by id so it is deterministic.
   Tests on the fixture. No behaviour changes.
2. **The move records its path, and candidates are collected.** `:agent/moved` gains `:via`
   (the places passed through), narrated and seen as question 3.9 decides. A new
   `manor.judging.traversal` has `candidates`: for a walker and a path, the places passed
   through that hold a candidate, each with its people (rule 3.6) and an empty `:connections`
   for the other agent's work. Pure; tests on the fixture. `walk` still always arrives.
3. **The decision request.** In `manor.judging.traversal`: `state` (3.7), `questions` (3.2)
   from templates in `resources/prompts/decisions/`, and `stopped-by`, which reads checked
   answers into the first stopper or nil (3.3). `docs/prompts.md` catalogues the templates.
   A small cases file and a REPL helper send written cases to the real model, to settle 3.2
   and see the probabilities; a dozen calls, reported with their cost.
4. **`walk` asks.** `query-services` gains `:decide`. `walk` gets a `:kind-for`: free, as now,
   when the run has no decision model or the path has no candidate; otherwise a query whose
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

Later, each its own piece: connection aspects as candidates; a route round an obstacle;
sneaking; movement as the outcome of a judged free-text act; `travel`.

## 5. Routes round an obstacle

Left out of the first build because the shipped maps almost never have one (section 2). When
it is wanted, per-candidate answers make it a loop in code: ask about the candidates on the
shortest path; if one stops the walker and a path avoiding it exists, ask only about the
candidates on that path not yet asked, and so on, each answer kept for the round under walker
and candidate. A walker who doesn't know of the obstacle arguably shouldn't avoid it, so
whether to reroute at all, and for whom, is a question for then.
