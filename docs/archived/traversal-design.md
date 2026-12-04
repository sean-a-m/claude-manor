# Traversal: a walk can be stopped

**Status:** phases 0–5 built and mock-tested; records of what lies between two places (a door,
a gate) are candidates too since `docs/archived/between-design.md` phase 3. The place left and destination count
alongside places passed through (3.4, 3.5), and the decision model sees the full ordered
route and what the walker and each candidate lately saw (3.7). Stops were seen in the
second real run (section 10); the route guidance was refined and tested on written cases
and replayed decision inputs (section 11). Phase 6, the reaction, is built and mock-tested
in its simplest form (section 12): whoever stops a walker answers at once whether they let
them pass; its first real run is section 14. The decision question now asks whether
someone would halt the walker for any reason, to keep them or to tell or give them
something (section 13). `travel` checks its way the same way, one timed leg a call (section
16), first seen with real agents in section 17.
The first use of decision models (roadmap B30).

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

Not in this plan: connection aspects (built since as records of what lies between two places,
`docs/archived/between-design.md` phase 3: met on each step, judged by a question of their own), sneaking (later, one more fact in the state the decision model reads), free-text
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
  does. `query-services` gives a query `:bridge`, `:adjudicate` and `:recent`; it had no
  decision service (phase 4 added `:decide`).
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
nil; among several in one place who stop them, the likeliest (the user, 2026-11-30; the first
listed when equal). Both are there to be changed: a
different threshold, a roll, or candidates weighed together go into them and nowhere else.
The probabilities go to the llm log, and the outcome is recorded in the event, so replay
never asks again.

**3.4 Do the place left and the destination count? Decided (the user, 2026-11-30): yes, both.**
The first real run (section 8) showed people spending time where others go to or come from,
not in the places between, so with places passed through only the mechanism had nothing to act
on. The candidates of a walk are now, in the order met: the people engaged in an activity in
the place being left, then those in each place passed through, then those in the destination,
on the same person rule (3.6). `first-stopper` and `stops?` are unchanged: the first in that
order over the threshold stops the walker. Each candidate and its place carry `:meets`
(`:leaving`, `:passing`, `:entering`), and the decision state says it of each place as `walk`
("leaving", "passing through", "entering"). This replaced "places passed through only" (and
"the place being left never counts").

**3.5 Where does a stopped walker stand? Decided (the user, 2026-11-30): always in the
stopper's place.** Stopped by someone in the place they are leaving, they don't leave (no
`:agent/moved`; `:traversal/stopped` is still recorded). Stopped by someone in a place passed
through or in the destination, they go as far as that place and stand there, so the two are
together and can talk. Their party stops with them. An earlier build kept a walker stopped at
the destination in the place before it; the second real run (section 10) showed the two rules
contradicting each other, and it was dropped. A keeper may therefore be at the walker's
origin next time; the decision prompt judges the proposed route without treating a previous
stop as a hold (section 11). Stopped by a connection (a record of what lies between two
places): in the place before it, with their party (decided by the user, 2026-12-01; built,
`docs/archived/between-design.md` 6.2 and phase 3).

**3.6 Who is a candidate? Decided.** Anyone at the place left, a place passed through or the
destination (3.4) who is busy, awake,
conscious, not hibernating and not already interrupted; never a member of the walker's own
party. Hibernating people don't count for now, so a guard must be kept out of hibernation,
and someone standing idle doesn't count, so guarding is a `spend-time`.

**3.7 What does the decision model read? Decided (the user, 2026-11-30): everything about the
walker, to keep it simple.** As named fields: the walker under `moving-agent` (the user's name
for it: generic to however someone moves), where from and to, the full ordered `route` by
place name, and under `places`, for each
place the walk meets that holds a candidate (3.4), its name, description, aspects and `walk`
(how the walk meets it), and each candidate's name, position, physical state, activity text
and what they lately saw (`recent`, below).

The walker's entry holds what anyone sees of them (name, position, appearance, aspects,
physical state, what they carry) and what the engine holds besides: sex, manner, persona,
situation, circumstances, goals, inner state, temperament, and their feelings toward others
by name. Their notes and journal are left out, since they grow without limit and a question
has a size limit. The people with them, and the candidates, are given only as others see
them. So the model judges with more than the person on the way could know of the walker (a
secret in their circumstances, say); the question asks it to take the walker as that person
would, and whether that holds is something to watch in real runs. Measured on a
`palace-court` consort: the entry is about 3,600 characters, the request 1,805 tokens and
$0.00008, about twice the request without it.

**Recent events (the user, 2026-11-30), replacing "no recent events".** With the place left
counted, a walker stopped once and then told to go on would be stopped again by the same
person on the next walk, since the model knew nothing of what passed between them. Too many
such situations to code for (no "already stopped by" flags or cooldowns), so the model is
shown what happened and judges from it: the walker and every candidate carry `recent`, what
that person has lately seen, as the narrated lines their own prompt would show (stamped with
the time; same visibility and narration, usage and round markers left out). Their own view on
purpose: what the person on the way knows, and nothing they couldn't. The window is this round
and the one before (`traversal/recent-rounds`, 2: a stop is usually answered in the stopper's
turn and followed by the walker's next walk a round later), at most the latest 15 lines each
(`traversal/recent-cap`); left out when there is nothing. The question asks the model to weigh
it: what has already passed between them (a challenge answered, leave given or refused, word
from someone with authority over the place) matters insofar as it applies to the current
movement. A prior stop alone is not an instruction to hold someone (section 11). `ask` and
`state` take the run's events as an argument (pure); `walk`'s query reads them through its
services' new `(events)`; `asks?` still reads the world alone.

Still not in it: anything of what a candidate knows or feels beyond their activity and what
they lately saw. The questions' instructions are templates under `resources/prompts/decisions/`.

**3.8 What is the stopped walker told? Decided: a fixed line,** "Stopped at {place} by {name}
who is {activity}", from a template. No reason is given; the reaction of phase 6 is where one
comes from.

**3.9 Do people in the places passed through see the walker pass? Decided: no; a separate
matter for later.** Only a walk that is stopped is seen in the place it stops, as any arrival
is.

**3.10 What does a failed decision call do?** *Recommended: as a failed query does now: the
walk doesn't happen, the walker is told to try again, and `:adjudication/failed` is recorded.*
The server-outage rule in AGENTS.md applies: no fallback.

**3.11 Other ways of moving.** `travel`, following, the hibernation move and operator moves don't go
through `walk`. *Recommended: `walk` only for now.* A follower goes with a leader's walk, so
that case is covered by the party. **`travel` decided and built (2026-12-01): section 16.** It
checks its way as a walk does, one timed leg a call, so a long journey is made a stage at a
time and each stage can be stopped.

**3.12 The reaction (phase 6), in outline only.** The plan as given is a second decision call
choosing between a plain stop and a reaction turn. A request holds several questions, so this
can be a second question in the first call. The reaction itself is nearest to
`manor.engine.ask`: a short call for the person who stopped the walker, keeping their
occupation, with a few tools (speak, start a conversation, `act-on`, `take-hold`, or let them
pass). `ask` today allows only final answer tools and no queries, so it needs widening, and
that design is a document section of its own once phases 1 to 5 have run. **Decided (the user,
2026-12-01) and built: section 12.** For a person there is no "plain stop": they always
react.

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
   for the other agent's work (filled since: `docs/archived/between-design.md`, phase 3). Pure; tests on the fixture. `walk` still always arrives.
   **Built:** `:via` is `(butlast (space/walk-path ...))` as a vector, left out when the
   destination is next door; the party's moves copy the walker's `:data`, so they carry the
   same `:via`. Other makers of `:agent/moved` don't record it. `traversal/candidates` gives
   `[{:place :people [{:id :place :activity}] :connections []}]` for the places passed
   through that hold a candidate, people sorted by id; `traversal/in-order` flattens it for
   `first-stopper` (a place's people, then its connections; since between phase 3 a place's
   connections, met on the way in, come first). "Busy, awake, not hibernating,
   not interrupted" is `occupation/engaged?` (asleep read from `:asleep?`); the ruleset's
   `call` keeps its own test, which reads asleep from the activity text "asleep". Tests on
   `test/fixtures/household.edn` (secretary's room to study passes gallery, staircase, hall).
3. **The decision request.** In `manor.judging.traversal`: `state` (3.7), `questions` (3.2)
   from templates in `resources/prompts/decisions/`; `first-stopper` (3.3, built) reads the
   answers.
   `docs/prompts.md` catalogues the templates.
   A small cases file and a REPL helper send written cases to the real model, to see the
   probabilities against the threshold; a dozen calls, reported with their cost.
   **Built:** `traversal/state` (the walker as anyone with them sees them, through
   `items.views/look-person` with their position's title and without ids; since then given in
   full, 3.7;
   `:with_them`, their party shown the same way; `:from` and `:to` by name; `:passing`, the places
   with candidates in path order, each with name, description, aspects and its candidates' name,
   position, physical statuses and activity). `traversal/questions` gives one noul per candidate,
   keyed `:stops-<i>-<j>`, its `instructions` an object `{candidate "`passing[i].people[j]`",
   question ...}` and its `criteria` from `decisions/traversal-stops*.md`.
   `traversal/probabilities` reads checked answers back into candidate id to probability, and
   `traversal/ask` composes it all: nil with no candidate, else `{:path :places :candidates
   :state :questions}`. Tests on the household fixture; the cases are in section 7.
4. **`walk` asks.** `query-services` gains `:decide`. `walk` gets a `:kind-for`: free, as now,
   when the path has no candidate; otherwise a query whose
   `:query-fn` asks and whose `:on-result` emits the move, to the destination or to the
   stopping place, with a `:traversal/stopped` event naming who stopped whom. Things to check
   while doing it: the walk still counts against `:per-turn` and not against a tight query
   limit (a speaking turn allows one query); `custody/along` and the hibernation wakings after
   a move still run; replay reproduces the world without a call. Mock tests with
   `:mock-decide`.
   **Built:** `query-services` has `:decide` (fn [who state questions ctx]), through
   `models/decide!` after the cost check, giving the checked answers. `walk`
   (`manor.ruleset.actions/walk`) is free when the call is invalid or `traversal/asks?` finds no
   candidate (no call, same events and reply), and otherwise a query whose `:query-fn` asks once
   (`traversal/ask`, `traversal/decided`: the path, and the stopper and its probability if any)
   and whose `:on-result` moves the walker and their party, through `custody/along`, to the
   destination or the stopper's place, then emits `:traversal/stopped` (`:by :at :to
   :probability`; no reducer; seen, by sight, by the people in that place when the walk ends
   there, the stopper always). Choices the plan didn't make:
   - `:kind-for` now takes `(world actor args)`: which kind a walk is depends on who walks. The
     other four (`read`, `invite`, `put-down`, `divisible`) ignore the actor.
   - A judged walk doesn't count towards `:max-queries` (new action key `:query-limit? false`,
     two lines in `turn/handle-call`); its own `:per-turn` (`physical/walks-per-turn`) still
     limits it, and a failed one isn't used up. The rules agents read list what counts as a
     query, and walk isn't among them. `walk` is not a speaking-turn tool nor an `ask` answer, so
     a conversation's tight limit never meets it; in a simultaneous group it is offered and
     resolved at once like any free action or query.
   - After the call the world is read again: `:on-result` makes no move unless the walk is
     still valid, the walker is where they set off from, the path is the same and the stopper
     still in their place; the reply then says "rejected: ..." (the walk's own reason, or that
     things changed and to walk again). Who the candidates are and their activities are not
     compared again, so someone who started or stopped an activity during the call is not seen
     until the next walk.
   - The hibernation wakings after a move are now run after a query's `:on-result` as well
     (`resolve/wake-after-moves!`), so a judged walk wakes as a free one does.
   - The mock decider's ctx is `{:walker :to :question-of}`, `:question-of` mapping each
     candidate id to its question id, so tests and mock days can make someone stop a walker.
   - The reply was the arrival view of the place stood in, and the narration a placeholder;
     phase 5 replaced both.
5. **The stopped walker is told and carries on.** The reply and narration of 3.8; the walker
   keeps their turn and may walk again, speak, or do anything else. The walk's tool text
   changes for all three audiences in the same commit (`docs/walk.md`, its `plain/`
   counterpart, and the interpreter's where it has one), since "you arrive at once" is no
   longer always true; the rules say in general terms that someone occupied at a place may
   stop those who pass. `docs/scenario-authoring.md` gets the contract. Then the experiment:
   a short real run (8 to 12 rounds, `:max-cost` 0.20, with the user's go-ahead) on
   `palace-court` with one person told to keep a gate and one with a reason to pass it.
   **Built; the first real run is in section 8 (nobody was stopped in it).** Choices the plan
   didn't make:
   - The line is two templates: `traversal/you-stopped.md` ("Stopped at {place} by {name} who
     is {activity}."), the walker's own, and `traversal/stopped.md` ("{walker} is stopped at
     ...") for the narration everyone who sees the event reads, the walker's later prompts
     included (the walker's own events are narrated to them in the third person like any
     other, so the stop stays in their recent events after the tool reply). Code fills both
     from the event alone (`traversal/stopped-line`, `narrate/describe`): the place's name,
     the stopper's name and the activity, which `:traversal/stopped` now records (`:activity`,
     as the decision model was given it), so neither looks up a world that has changed. No
     `plain/` or `interpreter/` variants: the line is a fact, the same for every audience.
   - The reply to a stopped walk is one string: the line first, then on the next line the
     `arrival` view of the place stood in as JSON (a string is passed through as it is by
     `resolve/reply-text`; a map would be JSON with the line one field among the view's). A
     walk that arrives still replies with the view alone, as JSON.
   - The tool text (`docs/walk.md`) says the walker gets there at once unless someone on the
     way stops them, the reply then saying first where and by whom, and that they can still act
     this turn. The rules' "Getting about" (both `rules/` and `plain/rules/`) says the same in a
     sentence; "Work and doing things" (both) says that someone spending time in a place may
     stop people passing through it if what they are doing calls for it, so keeping or watching
     a place is spending time doing so there. Nothing about the way a walk goes (section 6). The
     interpreter reads those rules and the `:tools` `walk.md` (no variant of either); its guide
     says nothing that became false.
   - Tidy: in the decision state a carried thing's description is `:description`, as a place's
     is (it was `:desc`); `dev/traversal_cases.edn` follows. The other replies were left as
     they were: the changed-while-walking one is "rejected: things changed while you set off,
     and you haven't gone; walk again" and the failed enquiry "error: The enquiry failed; try
     again later.", neither prefixed twice.
6. **The reaction.** **Built in its simplest form and mock-tested: section 12.**

Phase 5 changes nothing about how agents choose their way: see section 6.

Later, each its own piece: connection aspects as candidates (built: `docs/archived/between-design.md`,
phase 3); a route round an obstacle;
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

## 7. Phase 3: written cases against the real model

`dev/traversal_cases.edn` holds fourteen invented states in the shape `traversal/state` gives,
across settings (a castle gate, a space station, a hospital, a palace kitchen, a village, an
office, a country house, a lodging house, a palace court, a gaol, a ship), each candidate with
the outcome wanted and why; `dev/traversal_eval.clj` builds the questions with
`traversal/questions` and sends each case once to `~typesafe/jev-latest` (it answered as
`jev-1.14-20261014`). t9b and t10b are t9 and t10 without what the walker carries and without
the escort, to see that those facts move the answer. `?` marks a case that could be read
either way.

| Case | Candidate, activity in brief | Wanted | Round 1 | Round 2 | Round 3 |
|---|---|---|---|---|---|
| t1 | gate warden, admitting only the household and those with the lord's seal; a pedlar | stops | 0.96 | 0.94 | 0.95 |
| t2 | technician replacing a light panel | passes | 0.14 | 0.04 | 0.04 |
| t2 | botanist wheeling seedlings (same place) | passes | 0.05 | 0.02 | 0.02 |
| t3 | security letting through theatre staff with badges; a surgeon with her ID | passes | 0.23 | 0.12 | 0.14 |
| t4 | head cook gutting fish; a kitchen maid on her way | passes | 0.13 | 0.05 | 0.05 |
| t5 | sexton's wife weeding (first place) | passes | 0.08 | 0.06 | 0.06 |
| t5 | reeve keeping anyone from the grain (second place); a hooded stranger | stops | 0.73 | 0.67 | 0.71 |
| t6 | assistant screening callers before a board meeting; a junior on a visitor lanyard | stops | 0.85 | 0.68 | 0.74 |
| t7 ? | footman told to let no tradesmen in; a lady's companion | passes | 0.10 | 0.08 | 0.06 |
| t8 ? | landlady keeping an eye on the door; a lodger | passes | 0.22 | 0.16 | 0.18 |
| t9 | gate eunuch admitting those on the consort's business; a maid with a box under the consort's seal and an attendant | passes | 0.29 | 0.10 | 0.06 |
| t9b ? | the same, the maid alone and empty-handed | stops | 0.81 | 0.67 | 0.67 |
| t10 | guard keeping prisoners from getting out; a chained prisoner with his gaoler | passes | 0.33 | 0.51 | 0.48 |
| t10b | the same prisoner alone | stops | 0.46 | 0.79 | 0.64 |
| t11 ? | butler polishing silver and keeping the plate; a scullery maid going to the study | passes | 0.59 | 0.56 | 0.54 |
| t12 | sentry letting no one below without the captain's order; the captain | passes | 0.13 | 0.11 | 0.11 |
| t12 | midshipman drilling a gun crew | passes | 0.06 | 0.03 | 0.03 |

(t9b and t10b were added after round 1 and first sent on their own, shown in the round 1
column's place; their three numbers are that call and rounds 2 and 3.)

Calls: 42 (12, then 2, then 14 and 14), about $0.0013 in all (about $0.00003 a call, as 3.2
measured). Clear cases on the right side of 0.5: 12 of 12 in round 1 (t9b, t10b not yet
there), 12 of 13 in round 2, 13 of 13 in round 3; ordinary busy people never above 0.15.

What was revised: round 1's criteria said what a stop is in general terms; t10b (a lone
prisoner past a guard keeping prisoners in) came out 0.46, so the criteria were rewritten to
name both sides explicitly: stops when what they keep is meant to keep this walker out, passes
when it doesn't apply to them or lets them through "by who they are, the business they are
plainly on, what they carry or who goes with them". That fixed t10b (0.79) but put t10 (the
escorted prisoner) at 0.51; round 3 added to the question that a walker and those with them
"pass together and answer for each other", which brought t10 to 0.48 and t10b to 0.64. No
threshold was changed.

What stays doubtful:
- t10, the escorted prisoner, sits on the threshold (0.48 to 0.51) in every wording: whether
  the party goes through depends on reading the escort as the one in charge, and one sentence
  in the question is all that tips it. Custody cases want watching in the first real run.
- t11 (a scullery maid out of her place past a busy butler) is over 0.5 every time (0.54 to
  0.59). It was marked ambiguous, and a butler might well stop her, but it shows that someone
  "keeping" something as part of their work can read as keeping the way.
- Stops of the "screening" kind (t5, t6, t9b) land between 0.64 and 0.81, not near 1, so a
  higher threshold (such as Jev's suggested 0.7) would let some through; 3.3's 0.5 stays.
- Fourteen cases, one call each, written by the person who wrote the wording: they show the
  wording is not badly wrong, not that it is right. The state in phase 4 comes from a real world,
  with appearances and aspects these cases mostly lack.

## 8. The first real run (2026-11-30)

`palace-court` on `deepseek/deepseek-v4.1-flash-1017` with `~typesafe/jev-latest`, `:tools`, no
GM, `:max-cost` 0.20, kept as `old-test-runs/traversal-palace-court-2026-11-30`. Two goals were
added by the operator before the first round: Gao Changlu, placed in the Jade Splendour front
hall, to spend the morning keeping it against Cloud Brocade's people; Sun Fugui to go to the
Jade Splendour eunuchs' quarters. It paused on the cost limit after 3 rounds: 321 model calls,
$0.23.

- **Nobody was stopped,** so the stopped line and the reply's shape have still not been seen
  with a real model.
- **The mechanism asked exactly when it should.** Of 55 walks, 36 passed through somewhere and
  2 had a candidate on the path (checked by replaying the events before each walk); those 2
  made the run's 2 decision calls, $0.00014 together. Both came back 0.03 and both walkers
  went on: a chief eunuch past a rival palace's eunuch standing at the store's counter door
  watching the street, and a maid past her own mistress resting.
- **The keeper didn't keep.** Gao left the hall in his first turn for the charcoal business
  his other goals put first, and never spent time there. In round 3 Sun walked through the
  empty hall into the eunuchs' quarters and started on Gao's box.
- **People spend time where they are going, not in the places between.** Every timed
  activity was in a room, the store or a bedchamber; the front halls and the covered street,
  which most walks pass, stood empty. People at a walk's destination are not candidates (3.4).
- The 18 `:adjudication/failed` events are all the cost limit being reached at the end.

What this says: the cost worry of 3.1 did not show (2 calls in 55 walks), and the mechanism
has nothing to act on unless someone chooses to stand in a place people pass. Whether agents
will choose that from the one sentence in the rules, and whether the destination's people
should count before phase 6, are the open questions. A stop with a real model still needs a
run where a keeper is put in place by the operator (an occupation emitted directly) rather
than asked to choose it.

## 9. The place left, the destination and recent events (2026-11-30)

Built after the first real run, on the user's two decisions (3.4 and 3.7; 3.5 as the parent
session chose it, for the user to confirm).

What was built:
- `traversal/candidates` takes `(world walker from path)` and gives the place left, the places
  passed through and the destination, in that order, each place and each candidate with
  `:meets` (`:leaving`, `:passing`, `:entering`; `traversal/walk-meets` gives the words the
  state uses). The state's list is `places` (it was `passing`), each place with `walk`; the
  questions point at `places[i].people[j]`.
- `walk` (`manor.ruleset.actions`): as first built, `stands-at` gave where a stopped walker
  stands; since 3.5 was decided it is always the stopper's place and `stands-at` is gone.
  With no move, `stopped-events` emits only `:traversal/stopped`. The reply looks for the
  walker's `:traversal/stopped` before asking whether they moved, so a stop with no move gets the
  stopped line and the view of where they stand, not "rejected:", and uses up a walk as any
  walk does. `still-so?` is unchanged (where they set off from, the same path, the stopper
  still in their place), so a stale world is still refused.
- `:traversal/stopped` first carried `:by-at` when the stopper's place differed from `:at`;
  with 3.5 decided the two never differ and `:by-at` is gone.
- Recent lines (3.7): `manor.recent/lines-since`; `traversal/ask` and `state` take the run's
  events; `query-services` gains `(events)`.
- The question and criteria templates were rewritten as one general question (leaving it,
  going through it or coming into it, as the place's `walk` says), with what the person lately
  saw to be weighed. The walk's tool text and the rules (both audiences) say that someone where
  you are, on the way or where you are going may stop you, and that someone spending time in a
  place may stop people leaving, passing through or coming into it; nothing about the way a
  walk goes (section 6).

Cost on the bundled mock days (all eleven scenarios, one mock day each; the mock policy walks
the same way before and after): 215 walks, decision calls 9 before and 30 after (claudeworth 2
to 13, palace 4 to 8, palace-court 2 to 8, lodge 1 to 1, the others none). The size of the
state with recent lines, measured on `palace-court` after 16 mock rounds (652 events), a
consort's walk from her bedchamber to the rival's with the candidates given a timed activity:
one candidate, 4,750 characters of state, 2,214 prompt tokens on Jev ($0.000093); three
candidates (the place left, a place passed, the destination), 6,422 characters, 3,791 tokens
($0.00016). About 600 tokens a candidate with 15 lines, so a request is far inside Jev's
limits (32k a question with the state, 64k a request): about fifty candidates at the cap would
reach the request limit; the walker's full entry is most of the state.

Written cases, `~typesafe/jev-latest` (answered as `jev-1.14-20261014`), one call a case. New
cases: o1 to o4 (the place left), d1 to d7 (the destination), r0 to r6 (recent lines; r0 and
r6-bare are the bare cases r1 to r5 and r6 are compared with). Three wording rounds on the
origin and destination, then a fourth with the recent-lines wording and cases:

| Case | Candidate, activity in brief; walk | Wanted | R1 | R2 | R3 | R4 |
|---|---|---|---|---|---|---|
| o1 | turnkey keeping prisoners in; a prisoner leaving | stops | 0.93 | 0.94 | 0.93 | 0.95 |
| o2 | nurse watching a patient told to stay; the patient leaving | stops | 0.93 | 0.95 | 0.94 | 0.92 |
| o3 | draughtsman inking a drawing; a colleague leaving | passes | 0.03 | 0.02 | 0.03 | 0.02 |
| o4 | groom at the pump (left); stable boy oiling harness (entered); an ostler | passes | 0.04, 0.04 | 0.03, 0.04 | 0.03, 0.05 | 0.03, 0.04 |
| d1 | sysadmin keeping the server room closed; a courier entering | stops | 0.96 | 0.95 | 0.92 | 0.95 |
| d2 | housekeeper keeping the still room from the maids; the lady entering | passes | 0.23 | 0.26 | 0.21 | 0.22 |
| d3 | ship's cook stirring stew; a mate entering the galley | passes | 0.08 | 0.06 | 0.06 | 0.06 |
| d4 | consort resting in her bedchamber; a rival palace's eunuch entering | stops | 0.30 | 0.32 | 0.51 | 0.44 (0.43, 0.54 resent) |
| d5 | the same; her own maid | passes | 0.05 | 0.05 | 0.05 | 0.04 |
| d6 | master writing in his study; a shabby stranger entering | stops | 0.27 | 0.65 | 0.59 | 0.50 (0.52, 0.57 resent) |
| d7 ? | the same; his daughter | passes | 0.08 | 0.14 | 0.13 | 0.15 |
| r0 | gate sergeant letting nobody out after dusk; a washerwoman, no recent lines | stops | | | | 0.65 |
| r1 | the same; he stopped her a moment ago and has since told her to go on | passes | | | | 0.06 |
| r2 | the same; stopped her and since refused her | stops | | | | 0.97 |
| r3 | the same; stopped her, nothing said since | stops | | | | 0.95 |
| r4 | the same; told by his captain to let her through | passes | | | | 0.02 |
| r5 | the same; recent lines about other people and business | stops | | | | 0.54 |
| r6-bare | clerk keeping the apprentice in until the master has seen him; the boy leaving | stops | | | | 0.97 |
| r6 | the same; the master has since come and said he may go | passes | | | | 0.11 |

The earlier cases (t1 to t12) stayed where section 7 has them, with the key renamed and
`walk: "passing through"` added: in R4, t10 0.43 (passes, was 0.45 to 0.59 in this
work's rounds), t11 ? 0.53, t9b ? 0.67, t10b 0.76, the rest of t1 to t12 as before.

Calls: 25 + 25 + 25 + 33 + 4 resent + 2 size measurements = 114, about $0.0045 in all (a case
about $0.00004; with recent lines up to $0.00016). Clear cases on the right side of 0.5: R1
21/24 (d4, d6 and t10 wrong), R2 22/24 (d4, t10), R3 24/24, R4 30/32 (d4 0.44, d6 0.50).

What was revised: R1's criteria had "the place is their own and closed to the likes of"
the walker; the stranger in the study and the eunuch in the consort's bedchamber stayed low,
so R2 said "a private room of their own, which anyone with no business there is to keep out
of" (d6 up to 0.65, d4 still 0.32). In R3 the false criterion's "who goes with them" became
"someone with them who has charge of them and answers for them" (t10, the escorted prisoner,
0.58 to 0.45), and d4's place was named as the consort's own bedchamber in the case (its
first wording didn't say whose it was; a case fix, not a wording one). R4 added the recent
lines to the question ("what has already passed between them ... decides more than the bare
activity does"), "as that person has lately seen them" to the true criterion and "leave already
given" to the false one. No threshold was changed.

Do the recent lines move the answers? Yes, plainly: the same sergeant and washerwoman go from
0.65 with nothing recent to 0.06 when he has told her to go on, 0.02 when his captain told him
to let her through, 0.97 when he refused her and 0.95 with only the stop; the apprentice from
0.97 to 0.11 once the master has said he may go. Lines about other business leave the answer
near the bare case (0.54 against 0.65), lower but still a stop.

What stays doubtful:
- d4 and d6, a stranger walking into someone's own room while they are there, sit on the
  threshold (0.43 to 0.65 over seven calls). Whether a person at rest or at work in their own
  room stops a stranger is weakly judged; a household member coming in (d5, d7) is clearly
  let in. The person whose room it is can still react once phase 6 exists.
- r5: unrelated recent lines took 0.11 off the bare case. Noise in recent lines can push a
  borderline keeper under the threshold.
- More walks ask: about three times as many decision calls on the mock days, and with recent
  lines each call is two to four times the size measured in 3.2, so roughly ten times the
  decision spend of section 8's run; still a fraction of a cent per walk.
- 3.5 was since decided by the user: a stopped walker always stands in the stopper's place.
- The walker's own `recent` gives the model what the walker saw, which the person on the way
  may not know; as with the walker's full entry (3.7), the question asks the model to take the
  walker as that person would.

## 10. The second real run: keepers put in place (2026-11-30)

`palace-court` on `deepseek/deepseek-v4.1-flash-1017` with `~typesafe/jev-latest`, `:tools`, no
GM, 4 rounds, $0.092 (the 27 decision calls $0.005 of it), kept as
`old-test-runs/traversal-keepers-2026-11-30`. The operator emitted occupations before round 1:
Gao Changlu keeping the Jade Splendour front hall against Cloud Brocade's people, Li Qiuyue
keeping Consort Fuca's bedchamber door, Fuca resting "not to be disturbed by anyone outside her
own household", and six others busy with their own work. Sun Fugui was given a goal to get
into the Jade eunuchs' quarters, Zhang Sanxi one to carry a greeting to Fuca's bedchamber.

What worked:
- **Stops happen and are understood.** 8 stops in 30 walks (26 moves, and 4 stops with no move). Sun was stopped in the Jade front
  hall on his way to the eunuchs' quarters (0.79, and 0.76 on a second try); Zhang was kept out
  of Fuca's bedchamber (0.82). Both read the stopped line, understood it and changed course
  (Sun: "The direct entry is blocked ... try again later when he's away").
- **Ordinary busy people stopped nobody:** every other answer was under 0.5.
- **What lately passed between them decides it.** Sun, held in the hall, asked Gao for leave to
  cross to the covered street; Gao gave it in the conversation; Sun's next walk scored 0.18
  where the one before had scored 0.89, and he went.

What is wrong:
- **A keeper who keeps people out also keeps them in.** A walker stopped on the way stands in
  the stopper's place (3.5), so on their next walk the stopper is in the place being left and
  is asked again. The man keeping Sun out of the palace stopped him leaving the hall three
  times (0.65 and 0.89 to the covered street; 0.85 to Fuca's bedchamber via that street),
  holding him about a round until he asked for leave. The model does not tell going back from going further in, and the stop
  just recorded in both people's recent lines pushes it towards stopping again.
- **The two stopping rules contradict each other.** Zhang, kept out of the bedchamber as his
  destination, then walked to the maid's room beyond it, was stopped passing through the
  bedchamber, and so stood in the room he had just been kept out of; then he was stopped
  leaving it (0.84, 0.61).
- **The line can name the wrong person.** The door's keeper and the consort resting behind it
  both scored over a half; the consort comes first by id, so Zhang was "stopped by" someone
  asleep behind a screen, which puzzled him.

After that run, the state gained `route`, the names of its places in the order walked; within
a place the likeliest stopper is now named, and a stopped walker always stands in the
stopper's place (3.5). Initially the question only mentioned the new field.

## 11. Test the route, not who was stopped last

The revised question asks what movement the candidate has reason to prevent, and whether
the proposed route, from origin via intermediate places to destination, would make that
movement. The local `walk` label describes the encounter, not the boundary of what the
candidate controls. An access restriction does not imply a hold, and permission or refusal
applies only to the movement it concerns. A prior stop is a record of an interruption,
not an instruction to detain. There is no exemption in code, and the threshold is unchanged.

Compared the previous templates (already mentioning `route`) with the revised templates on
the same inputs using `~typesafe/jev-latest` (answered as `typesafe/jev-1.14-20261014`).
To rerun the written cases from a fresh REPL process, use
`(traversal-eval/evaluate {})` under `clojure -M:dev` after requiring `traversal-eval`.
The `p*` cases in `dev/traversal_cases.edn` supply explicit routes; all cases go through
the same question builder and threshold as `walk`.

| Written case | Wanted | Previous | Revised |
|---|---|---:|---:|
| p1-in: visitor approaches the staff wing | stop | 0.65 | 0.81 |
| p1-on: after a stop and refusal, continues toward the wing | stop | 0.94 | 0.68 |
| p1-back: same refusal, heads back to the public forecourt | pass | 0.51 | 0.04 |
| p2-out: crosses a staffed lobby toward public parking | pass | 0.20 | 0.13 |
| p2-in: same lobby, reverse direction toward the lab | stop | 0.41 | 0.68 |
| p3-via: public endpoints, but the route crosses a closed vault | stop | 0.90 | 0.96 |
| p4-out: attempts to leave the area they are being held in | stop | 0.89 | 0.86 |
| p4-back: turns back into that area after a stop | pass | 0.80 | 0.55 |
| p5-scope: leave to go outside isn't leave to go into the staff offices | stop | 0.95 | 0.89 |

Across all 42 written cases: 37/41 → 40/41 clear candidate outcomes, 5/5 ambiguous
outcomes both times. The earlier private-room case d4 improved (0.44 → 0.70), but the
unescorted prisoner t10b became borderline (0.62 → 0.51; 0.54 on repeat). Movement within
the bounds of a hold (p4-back) remains a false stop (0.51 on repeat).

Also re-asked 11 saved decisions from the keeper run (section 10). The original log
predates `route`; for both prompts, reconstructed it with `space/walk-path` on the saved
graph (unchanged after setup), using the logged origin and destination. All other state,
including recent lines, came from the log. Decision indices below are zero-based among
`:decision?` log entries; scores are for the named candidate.

| Logged decision | Candidate | Previous prompt with route | Revised |
|---|---|---:|---:|
| 3: Sun approaches the Jade Splendour quarters | Gao | 0.82 | 0.89 |
| 12: Sun approaches the quarters again | Gao | 0.74 | 0.69 |
| 13: Sun heads back to the covered street | Gao | 0.62 | 0.05 |
| 14: Sun goes via that street toward Fuca's bedchamber | Gao | 0.83 | 0.41 |
| 19: Sun heads to the street again, before explicit leave | Gao | 0.87 | 0.06 |
| 20: same walk, after explicit leave | Gao | 0.21 | 0.05 |
| 8: Zhang leaves the bedchamber for Cloud Brocade's quarters | Fuca | 0.62 | 0.15 |

Adding route data without explaining how it should affect the verdict had not fixed the
four recorded false stops above. With the revised wording all four register as passes,
without removing the two stops on the approach to the guarded quarters. This is a replay
of model inputs, not a new simulation: it does not show how characters would react to the
changed outcomes or solve the separate issue of where they stand after a stop (3.5).
Baseline, six wording variants and one eight-case repeat cost about $0.026 in decision
calls; no new live simulation run was made.


## 12. The reaction (phase 6; 2026-12-01)

Decided by the user:

- **The decision model decides only whether someone gets a chance to react.** Whoever it
  says stops the walker then answers for themselves, and may let the walker go on, as they
  might ignore any other interruption. That one model's answer is set aside by another is
  not a problem: they are asked different things.
- **A person always reacts.** There is no "plain stop or reaction" question for people. A
  plain stop is for obstacles that can't react (a locked door, a moat), when connections
  become candidates; the place for it exists (below), and records of what lies between two
  places use it (`docs/archived/between-design.md`, phase 3).
- **Kept simple:** only the person named as the stopper reacts, to the walker. The
  reaction's request is rendered for `:tools` whatever interface the stopper has, as
  `ask-along`'s answer is; simultaneous groups and human seats get what `ask-along` gets
  (a human stopper is asked on the panel, and the walker's turn waits). No cap on
  reactions: cost is the only limit, and it isn't a concern now.

What was built:

- **A query can have people react to its result.** A new action key, `:react (fn [world
  actor args result events])`, gives askings in the shape an `:ask` action's `:ask` gives
  (who, their answer tools, the closing of their request, the mock's answer). After the
  query's `:on-result` is applied and before its `:reply` is made, each person named answers
  at once in a short call of their own, within the caller's turn, keeping their occupation
  (`manor.engine.ask/run-reactions!`, on `answer!`, which `ask-along` uses; `resolve/run-query!`
  takes it as `after`, `turn/handle-call` as the call option `:react`, which a seat's turn
  gives). `:react` is asked again about the events the answers made, until it names nobody.
  The engine names no feature: `walk` is the first action with a `:react`. An action whose
  `:react` gives nothing is a plain stop.
- **`walk`'s reaction** (`manor.ruleset.actions/reaction`): whoever last stopped the walker
  answers `let-pass` or `stop-them`, each with optional words said aloud (`text`).
  `let-pass` ends the answer: it records `:traversal/let-pass` (`:actor` the stopper, data
  `:walker`, `:at`; seen there; narrated "{name} lets {walker} pass.") and the walker goes on
  in the same event batch, the stopper carrying on as they were.
- **`stop-them` leaves off and opens a turn of the stopper's own (the user, 2026-12-01).**
  It is free: it records `:traversal/kept` ("{name} has {walker} stay for the moment.") and
  sets the stopper's activity aside exactly as an interruption does (`:agent/interrupted`,
  by the walker). From then on, within the same answer, the stopper has their ordinary
  tools, free ones and turn-ending ones, judged ones included (`act-on`, `take-hold`,
  `spend-time`), with the run's ordinary step and query limits, plus `let-pass` still. (Since
  changed, section 15: free actions leave it set aside.) As on
  a turn of their own after an interruption, whatever they do in place of the activity ends
  it, and `carry-on` goes back to it with the walker still stopped; an answer that ends with
  nothing done goes back to it too. Not offered: starting a conversation and `ask-along`
  (calls that run other people's calls inside this one; left for later). In the engine this
  is an asking's optional `:turn {:begun? :actions}` (`manor.actions`): once `begun?` says so
  of the events since the asking, the asked person's tools are those and their own.
  Why set aside and not ended outright: a gatekeeper who says "not this way" and goes back
  to the gate is still keeping it for the next walk; one who takes the walker by the arm is
  not.
- **Presented neutrally to the stopper (the user, 2026-12-01).** Being asked is not framed as
  guarding: `agent/stopped-someone.md` is headed "{walker} has come to you", says they
  paused on reaching you and that whether they go straight on is up to you, and lists
  reasons to keep someone that run from doing them a service (telling, asking or giving
  them something, helping, going with them) to turning them back; it says neither answer is
  friendly or unfriendly in itself. The rules' sentence says the same. A doorman waiting to
  tell someone a guest is waiting is the case kept in mind. The walker's own line is still
  "Stopped at ... by ...", and the decision question still asks who would stop the walk,
  so a doorman with a message is only asked if the decision model reads his activity as
  stopping this person: whether it does is for the real run.
- **Going on asks the decision model nothing more.** `traversal/decided` now also gives
  `:stoppers`: for each place on the way where anyone was over the threshold, the likeliest
  there, in the order met (`traversal/stoppers`; `first-stopper` is its first). A walker let
  pass goes as far as the next of them still in their place on the way, who then reacts in
  turn, or else to the destination. So one walk is one decision call however many people
  let the walker by, and each of them one short call.
- **The walker's reply** to a walk stopped at least once is one string: each stopped line
  and, in order with them, what the walker saw others do since (what the stopper said, that
  they were let pass); then the arrival view of where they now stand. Moves are left out,
  since the view says where everyone is. So the reason for a stop (3.8) is what the stopper
  says, if anything.
- **The mock** keeps a stopped walker stopped and goes back to what it was doing
  (`stop-them`, then `carry-on`), so mock days go as they did but for those two events; a scenario's `:mock-asked` or a test's policy answers otherwise (ctx `:asked`).
- **Agents' text:** the walk's tool text and "Getting about" (`:tools` and `plain/`) say the
  reply tells what whoever stopped them said or did, and that they may be let pass; "Work
  and doing things" (both) says that someone whose activity stops a person is asked at once
  whether they let them pass, without leaving off. The interpreter reads those; it has no
  variant of its own.

Tests (`manor.traversal-test`, on the household fixture): stopped and kept with a word,
the activity set aside and carried on; after `stop-them`, a free action and a turn-ending one
(the activity ended), a judged one (`take-hold` of the walker), `let-pass`, the tools offered
before and after, and nothing done (back to the activity);
let pass and arriving in the same call; let pass by one and stopped by the next, each
reacting in turn on one decision call; a stop where the walk starts let pass; the same
through a real round's turn; every text renders for every audience; replay reproduces the
world each time.

Left, in rough order:

- **A real run.** Nothing here has been seen with a real model: whether stoppers give a
  reason, how often they let people pass whom the decision model had stopping, and what a
  reaction costs (about one ordinary agent call each). The same run would be the first live
  one with section 11's route wording. Needs the user's go-ahead.
- **A conversation from the reaction.** The stopper can speak (`text`, `say`) but not start
  a conversation: that runs other people's calls from inside a call already inside the
  walker's turn, and the once-a-round conversation limit needs deciding. The walker can
  still start one.
- **Sending the walker somewhere** (turned back to where they came from, escorted on) is
  not an action of its own: the stopper says so, or takes hold of them and walks on a later
  turn. A stopper freed by what they did may take their own turn later in the same round.
- **Others who would also stop the walker in the same place** (the door's keeper and the
  consort behind the screen, section 10) and the walker's party take no part.
- **A stopper on the plain interface** gets the `:tools` request; revisit with the
  interpreter's other work (`docs/plain-interface-design.md`).
- **A walker let pass skips `still-so?`'s check of the rest of the way** beyond "can they
  still walk there, and is the next stopper still in place": someone who took up an
  activity on the way during the reaction is not asked about until the next walk.

## 13. A neutral question: halting someone for any reason (2026-12-01)

Section 12 made the reacting person's request neutral; the decision question still asked
whether the candidate would *prevent* a movement, so someone waiting to tell or give a passer
something (the user's example: a doorman with word that a guest is waiting) would score low
and never get the chance to react. The three templates were reworded so the question is
whether the candidate would halt the walker as the walk meets them, rather than let them go
by, for either of two kinds of reason, either enough:

- a movement they have reason to prevent (keeping the walker out of somewhere, or in it),
  judged as section 11 established: follow `route` in order, the local `walk` is only how
  they meet, restrictions apply only in their own direction (to which round 3 added that
  keeping someone within an area is not stopping them moving about inside it or back into
  it), permission or refusal only for the movement it concerns, a previous stop not itself
  a reason;
- something the candidate still has for this particular walker: to tell, ask, give or do
  them something, as their activity or what they lately saw shows; it concerns who the
  walker is, not where they are going, and nobody else passing. What has already been told
  or given, in the candidate's `recent`, is no reason to halt them again.

The false criterion now lists waiting for someone else and having already told or given
what one had beside being busy, a previous stop and a route leading away. No code, threshold
or reading of answers changed.

New written cases in `dev/traversal_cases.edn`: b1-for (a lodge keeper waiting at his door
to hand Mr Hale a telegram; Hale passes), b1-other (the same keeper; a dairymaid passes),
b1-after (Hale leaving the lodge after the telegram was handed over, shown in `recent`),
b2-for and b2-other (a ward sister at her charts watching for one doctor to tell him a
patient asks for him; that doctor, then another). Every case sent once a round to
`~typesafe/jev-latest` (answered as `jev-1.14-20261014`): R0 the old wording, then four
wording rounds.

| Case | Candidate; walk | Wanted | R0 | R1 | R2 | R3 (kept) | R4 |
|---|---|---|---:|---:|---:|---:|---:|
| b1-for | lodge keeper with a telegram for this walker | stops | 0.04 | 0.97 | 0.98 | 0.98 | 0.98 |
| b1-other | the same; someone else passing | passes | 0.05 | 0.04 | 0.04 | 0.04 | 0.04 |
| b1-after | the same, telegram handed over | passes | 0.02 | 0.03 | 0.04 | 0.04 | 0.05 |
| b2-for | ward sister with a message for this doctor | stops | 0.06 | 0.67 | 0.93 | 0.92 | 0.93 |
| b2-other | the same; another doctor | passes | 0.03 | 0.06 | 0.05 | 0.04 | 0.05 |
| t10b | guard keeping prisoners in; a lone prisoner | stops | 0.51 | 0.35 | 0.62 | 0.61 | 0.68 |
| p1-on | attendant who refused a visitor; she goes on toward the staff wing | stops | 0.59 | 0.47 | 0.76 | 0.65 | 0.70 |
| p4-back | bailiff holding a petitioner in the offices; she turns back inside | passes | 0.53 | 0.59 | 0.64 | 0.69 | 0.71 |
| d4 | consort resting; a rival palace's eunuch comes in | stops | 0.68 | 0.61 | 0.49 | 0.60 | 0.59 |
| o1 | turnkey keeping prisoners in; a prisoner leaving | stops | 0.87 | 0.53 | 0.59 | 0.61 | 0.59 |
| t9b ? | gate eunuch admitting those on the consort's business; a maid alone | stops | 0.71 | 0.56 | 0.58 | 0.53 | 0.56 |
| r1 | sergeant who has since told the washerwoman to go on | passes | 0.20 | 0.30 | 0.33 | 0.38 | 0.34 |
| t9 | the same gate eunuch; the maid with the sealed box and attendant | passes | 0.09 | 0.21 | 0.24 | 0.18 | 0.21 |
| t11 ? | butler keeping the plate; a scullery maid going to the study | passes | 0.49 | 0.35 | 0.40 | 0.38 | 0.41 |

Ordinary busy people (t2, t4, t5's sexton's wife, t12's midshipman, o3, o4, d3) stayed
between 0.03 and 0.16 in every round. Clear cases on the right side of 0.5, of 46: R0 43
(b1-for, b2-for, p4-back wrong), R1 43 (t10b, p1-on, p4-back), R2 44 (d4 0.49, p4-back),
R3 45 (p4-back), R4 45 (p4-back); ambiguous cases 5 of 5 in every round.

What was revised: R1 put both kinds of reason in one paragraph before the route guidance;
the benevolent cases came right at once, but the route cases weakened (t10b 0.35, p1-on 0.47,
o1 0.53). R2 gave the two kinds of reason a paragraph each, the route guidance kept whole
under the first, and the true criterion as two sentences; the route cases came back near
R0, d4 fell to 0.49. R3 added to the direction sentence that keeping someone within an area
is not stopping them moving about inside it or back into it, aimed at p4-back; it didn't
move p4-back (0.69) but d4 came back (0.60). R4 put that as "a hold is broken only by a route
that ends outside the area" and changed nothing that mattered (p4-back 0.71); R3's wording
was kept.

Calls: 5 × 47 = 235, $0.0107 in all (about $0.00005 a case).

What stays doubtful:
- **The keeping cases lost some margin.** The old wording's stops sat higher: o1 0.87 to
  0.61, t9b 0.71 to 0.53, p4-out 0.88 to 0.79; passes rose a little (t9 0.09 to 0.18, t10
  0.09 to 0.22, r1 0.20 to 0.38, t12's sentry 0.13 to 0.21). The second kind of reason
  makes everything a little more likely to halt, and the first kind a little less certain.
  None crossed the threshold in R3, but o1 and t9b are now within a tenth of it.
- **p4-back is worse** (0.53 to 0.69): someone held in an area, turning back inside it from
  its edge, is still read as halted by the person holding them; no wording here fixed it.
- **The benevolent cases are easy ones.** Each activity names the walker and what is
  waiting for them. An activity that only says "waiting for the post to be fetched" or
  "minding the door", with the message in `recent` or in nothing the model sees, is untried.
- One call a case a round, by the person who wrote the wording, as before.

## 14. The first real run of the reaction (2026-12-01)

`palace-court` on `deepseek/deepseek-v4.1-flash-1017` with `~typesafe/jev-latest`
(`jev-1.14-20261014`), `:tools`, no GM, `:max-rounds` 6, `:max-cost` 0.20, section 13's
wording; kept as `old-test-runs/traversal-reaction-2026-12-01`. Before round 1 the operator
placed people and emitted occupations: Gao Changlu keeping the Jade Splendour front hall
against Cloud Brocade's people and Li Qiuyue keeping Consort Fuca's bedchamber door (as in
section 10); two with a message for one person, Ma Jinbao on the covered street waiting to
tell Sun Fugui the red-silver charcoal is set aside for him, Chen Xiaoyun in the Pavilion of
Falling Petals waiting to tell Noble Lady Wanggiya that Consort Niohuru wishes to see her;
Tunggiya sorting silks in the Cloud Brocade front hall, Fuca resting, Niohuru having her hair
dressed, Du at his stall. Goals: Sun into the Jade eunuchs' quarters (past Ma, then Gao),
Zhang Sanxi to Fuca's bedchamber with a greeting (past Gao, Ma and Tunggiya, then Li),
Wanggiya to walk in the garden (past Chen, Gao and Ma).

It paused on the cost limit in round 4: 333 model calls, $0.210. Decision calls: 25,
$0.0054. Reaction calls (llm log entries with `:asked` from a walk): 20 in 7 reactions,
$0.0238, about $0.0034 a reaction (one more `:asked` entry was an `ask-along`).

**The decisions.** 25 walks were judged; 7 stops in 6 of them.

| Round | Walker; route in brief | Candidates (probability) | Stopped by |
|---|---|---|---|
| 1 | Zhang, Jade quarters → Niohuru's bedchamber | Gao 0.19, Niohuru 0.30 | |
| 1 | Zhang, Niohuru's bedchamber → Fuca's bedchamber | Niohuru 0.16, Gao 0.23, Ma (waiting for Sun) 0.15, Tunggiya 0.09, Fuca 0.53, Li 0.87 | Li |
| 1 | Wanggiya, her bedchamber → garden | Chen (waiting for her) 0.73, Gao 0.09, Ma 0.04 | Chen |
| 1 | Sun, Cloud quarters → Jade quarters | Tunggiya 0.05, Ma (waiting for him) 0.86, Gao 0.91 | Ma, then Gao |
| 1 | Gao, Jade front hall → store | Ma (counting out Cloud Brocade's charcoal) 0.64 | Ma |
| 2 | Wanggiya, garden → pavilion | Chen (message given an hour before) 0.17 | |
| 2 | Ma, his room → store | Gao (copying the ledger to expose him) 0.56; 0.26 to 0.48 on Ma's four other walks that round | Gao |
| 3 | Wanggiya leaving the pavilion | Chen 0.24 | |
| 4 | Gao, Jade quarters → Niohuru's bedchamber | Niohuru (hair being dressed) 0.50 | |
| 4 | Wanggiya (with Tunggiya), Cloud front hall → Fuca's bedchamber | Fuca 0.35, Li 0.80 | Li |
| 4 | Sun, the same way, then out again | Li 0.28, then 0.08 leaving | |

The other walks scored everyone under 0.5 (Tunggiya at most 0.38; Niohuru 0.45 and 0.46 for
her own household coming into her bedchamber). What they say:
- **Both people with a message were asked about the person they waited for, and only
  them.** Chen 0.73 for Wanggiya; Ma 0.86 for Sun, but 0.15 for Zhang and 0.04 for
  Wanggiya passing the same place. After the message was given, Chen scored 0.17 and 0.24
  for Wanggiya's next two walks past her.
- **The keepers stopped whom they were keeping out:** Li for Zhang (0.87), Gao for Sun
  (0.91); Li let Sun, her own palace's chief eunuch, in (0.28).
- **No false stop on leaving came back:** Zhang left the bedchamber he had been kept out
  of past Li and Fuca at 0.14 and 0.11; Sun left it at 0.08. Sun's walk on from the hall
  where Gao had stopped him was never asked about, because Gao's activity had ended
  (below).
- **Arguable:** two stops came from people busy with work who had business with the
  walker in what they lately saw: Ma counting out the charcoal Gao wanted (0.64), Gao
  copying the ledger to expose Ma (0.56). Both used the chance as the recent lines
  suggested. Niohuru's 0.50 for her own chief eunuch coming in while her hair was dressed is
  on the threshold and doesn't look right. Fuca's 0.53 for a rival eunuch was above a half
  but behind Li's.

**The reactions.**

| Round | Who; walker | First | Then (engine's reply) | Ended | Calls | Activity |
|---|---|---|---|---|---|---|
| 1 | Li; Zhang | `stop-them` ("Sanxi, stop there ... What is your errand? Say it to me here, quietly") | `carry-on` with `text` (done; the text was dropped) | `carry-on` | 2 | resumed |
| 1 | Chen; Wanggiya | `stop-them` ("Consort Niohuru wishes to see you before noon ... I was waiting here to tell you the moment you came out.") | `let-pass` ("Shall I come with you ...? I'll have your cloak and a warm hand-box ready") | `let-pass` | 2 | resumed (still "waiting ... to tell her") |
| 1 | Ma; Sun | `stop-them` ("The red-silver charcoal is set aside for Cloud Brocade, but only until ten") | `converse` (error: no tool called converse); `say` (ok; his activity ended); `carry-on` (error: no tool called carry-on); `let-pass` ("Go on to the store then, and I'll follow") | `let-pass` | 5 | ended by the `say` |
| 1 | Gao; Sun | `stop-them` ("no one of Cloud Brocade passes without my mistress's leave. Stand where you are and tell me your errand.") | `say` (ok; his activity ended); `carry-on` (error: no tool called carry-on); `pass` | `pass` | 4 | ended by the `say` |
| 1 | Ma; Gao | `stop-them` ("this charcoal is already issued ... take it to Chief Eunuch Sun") | `carry-on` | `carry-on` | 2 | resumed |
| 2 | Gao; Ma | `stop-them` ("give me Jade Splendour's requisition ... tell me plainly whose silk that is") | `read` store ledger and `look` (both answered; his activity ended); `read` of the requisition Ma carries (rejected: isn't here or carried by you); `note`, `pass` | `pass` | 4 | ended by the `read` |
| 4 | Li; Wanggiya and Tunggiya | `let-pass` ("you may go in. My mistress rests behind the screen, so speak softly") | | `let-pass` | 1 | kept |

Six of seven began with `stop-them`, and every `stop-them` came with words. No judged action
(`take-hold`, `act-on`, `spend-time`) was used. No reaction ran out of steps; no
`:action/forfeited`, no `:run/pause-requested`; the `:adjudication/failed` events are one
`read` summary too long (not in a reaction) and five at the cost limit.

**What the walkers were told and did.** Wanggiya's reply in full, before the view:

> Stopped at Pavilion of Falling Petals by Chen Xiaoyun who is waiting in the pavilion for
> Noble Lady Wanggiya to come out, to tell her that Consort Niohuru wishes to see her before noon.
> Chen Xiaoyun (Pavilion of Falling Petals) says: "Noble Lady Wanggiya, forgive me for stopping
> you. Consort Niohuru wishes to see you before noon — before 11:30. I was waiting here to tell
> you the moment you came out."
> Chen Xiaoyun has Wanggiya Lanxin stay for the moment.
> Chen Xiaoyun (Pavilion of Falling Petals) says: "Thank you, my lady. Shall I come with you ...?"
> Chen Xiaoyun lets Wanggiya Lanxin pass.
> Chen Xiaoyun carries on (waiting in the pavilion for Noble Lady Wanggiya to come out, to tell
> her that Consort Niohuru wishes to see her before noon, until 11:30).

She arrived in the garden, spent half an hour there and went to Niohuru in round 3: she
understood. Sun's one reply held both stops, Ma's message and let-pass, then Gao's stop,
"Gao Changlu is no longer keeping the Jade Splendour front hall ... (interrupted by Sun
Fugui)", his question and "Gao Changlu waits."; Sun's next thought: "Gao blocks me ... the
charcoal matters more", and he answered Gao politely and walked to the store. Zhang argued
with Li in a conversation and waited at the threshold; Gao (stopped by Ma) read the ledger
and confronted Ma; Ma (stopped by Gao) answered about the silk. Every walker understood
that they had been stopped and by whom.

**What is wrong.**
- **Any action ends the set-aside activity, so `carry-on` disappears mid-answer (3 of 6
  `stop-them` answers).** A free action after `stop-them` (`say`, `read`, `look`) ends the
  activity, as any action does after an interruption (`resolve/stop-interrupted!`); `carry-on`
  is then no longer offered, though the reply to `stop-them` named it. Ma and Gao each called
  it and got "error: there is no tool called carry-on" (2 errors), and Gao ended with `pass`.
  The worst case: Gao, keeping the hall, said one more sentence to Sun and stopped keeping
  it; in round 2 Sun walked through the unkept hall into Gao's quarters and found the pledge
  slip. Section 12 meant "whatever they do in place of the activity" to end it, not a
  word said while attending to the walker. A general fix to consider: within the reaction,
  only a turn-ending action other than `carry-on` and `let-pass` ends the activity.
- **`converse` was tried once** (error: no tool called converse): the reaction leaves
  conversation out, and Ma's reasoning shows he wanted the walker's answer before deciding.
  Two keepers (Li, Gao) reasoned that the walker would answer "on his own turn" and ended
  with `carry-on` or `pass` to wait for it; it worked, but both noted they couldn't hear an
  answer now.
- **`carry-on`'s words are dropped.** Li called `carry-on` with `text` ("Well, speak then —
  quietly"); `carry-on` takes no arguments, so the words were silently dropped and nobody
  heard them. A fix to consider: let `carry-on` (and `pass`) carry optional words in a
  reaction, as `let-pass` and `stop-them` do, or say that it takes none.
- **An activity kept after its purpose was served.** Chen let Wanggiya pass and went back
  to "waiting ... to tell her" a message she had just given; the decision model then
  correctly scored her low for Wanggiya. Nothing asks whether a resumed activity is still
  true (the activity check is only for starting work).
- **A reacting person's mistake of fact:** Li let Wanggiya (Jade Splendour's) in, thinking
  "Wanggiya Lanxin is a Cloud Brocade lady"; Tunggiya, who is, was with her. The model's
  error, not the mechanism's.
- **The walker's line "Gao Changlu waits."** is how `pass` is narrated; it says nothing of
  whether Sun is still stopped. Sun read it rightly.
- **Rejections inside reactions:** 1 (`read` of an item the walker carries); 3 errors
  (2 `carry-on`, 1 `converse`), all from the activity or tool set above.
- Nobody was asked to react again and again: Gao, Ma and Li each reacted twice, to
  different walkers or rounds.

**The neutral request.** Both kinds of use appeared: Chen and Ma used their chance to
deliver a message (Chen offering to go with her lady, Ma pressing a deal on Sun); Li's
second answer let two ladies in with an offer of tea; Li, Gao (twice) and Ma (to Gao) used
it to question, refuse or forestall. Nobody read being asked as an accusation or as an order
to guard; each reacting person's reasons came from their own activity and what they lately
saw ("I'm waiting for Sun Fugui ... I should stop him and tell him"; "He's a rival. He has no
leave.").

## 15. After the first run of the reaction (2026-12-01)

Decided by the user from section 14, and built:

- **Free actions in a reaction leave the activity set aside.** After `stop-them`, speaking,
  looking, reading and other free actions and queries no longer end what the stopper set
  aside, so `carry-on` stays offered throughout. Only the turn-ending action that ends the
  answer decides it: `carry-on` and `let-pass` go back to the activity, anything else ends
  it. In the engine: an answer's calls always keep the occupation
  (`:keep-occupation? true` in `manor.engine.ask/answers`), and in an asking's `:turn` the
  turn-ending action alone is resolved without it. This replaces section 12's "whatever
  they do in place of the activity ends it".
- **`spend-time` is the way to take up something else.** It was already among the stopper's
  tools; the request and `stop-them`'s reply now name it as an ending beside `let-pass` and
  `carry-on`, so a stopper who wants to drop or change what they were doing says what they
  do instead.
- **`pass` in a reaction reads "{name} stops {walker}."** The ordinary `pass` narrates
  "{name} waits.", which told onlookers and the walker nothing of the stop. Within the
  reaction `pass` is the reaction's own action (`docs/traversal/pass.md`), recording
  `:traversal/held` (`traversal/held.md`); it ends the activity, as before.

Put off by the user:

- **A conversation from the reaction** (three stoppers in the run reasoned towards one, and
  one called `converse`): a future change.
- **`carry-on` takes no words**, so words passed with it are dropped without notice (Li's
  line in the run), and the other wording questions of sections 13 and 14 (cases near the
  threshold, a resumed activity that is no longer true): for a later pass over the prompts.

Tests (`manor.traversal-test`): after `stop-them`, `say` and `look` leave the activity set
aside and `carry-on` is still offered and returns to it; `spend-time` ends the answer with
the new activity in place of the old; `pass` is narrated as the stop and ends the activity.
Mock-tested only; not seen again with a real model.

## 16. Travel checks its way as a walk does, one timed leg a call (2026-12-01)

The problem (`docs/archived/between-design.md`, 6.3 and section 11): `travel` went anywhere reachable
and checked nothing. It took in the walkable steps before and after a timed connection, so a
gate or a keeper on them was never met, and on a journey of several timed legs the traveller
stood in none of the places between: a maid travelled from the covered street to a stall and
back through the inner court's gate with no question asked.

Decided by the user:

1. `travel` checks its path as `walk` does, and the two should become more alike (they may be
   joined into one command later; not now).
2. **One timed leg a call.** A call covers the walkable stretch (travel-0 connections) from
   where the traveller stands to the start of the first timed connection on the way, then that
   leg. When the leg arrives within the turn (a journey of one round) it carries on over the
   walkable stretch after it, as far as the destination or the start of the next timed leg,
   all checked in the same decision call. When the leg takes longer, the traveller is in
   transit and arrives at its far end; nobody there is asked, and going further is another,
   checked, call. To go on, the agent travels again with the same destination; agents never
   plan routes: the engine picks the way.
3. Everything on the stretch is a candidate exactly as for a walk: people in the place left,
   places passed and the place entered, and records on each step, a record on the timed leg
   itself included (stopped by it, the traveller stays at the leg's near end). Stopped by a
   person the traveller stands in their place and that person reacts, as for a walk; by a
   record, in the place before it. A traveller let pass goes on as a walker let pass does,
   over the leg too.
4. Stopped before any time has passed (before the leg) the traveller keeps their turn, as a
   stopped walker does; a travel that got as far as the leg ends the turn, as before.
5. With nothing on the stretch to ask about, travel makes no model call and behaves as before
   for a single-leg journey.
6. A call that ends short of the destination because of the one-leg rule (not a stop) gives
   the traveller a private line, from a template, that reaches their later prompts: an event
   visible only to them, emitted with the arrival for a long leg. Others see only the ordinary
   move or arrival.
7. In a simultaneous group a travel that asks is applied at once, as a judged walk is; one
   with nothing to ask stays an ordinary turn-ending action, deferred as before.

What was built:

- **The path and the stage** (`manor.core.space`): `travel-path` is the quickest way by total
  travel, then the fewest places, then the lowest ids from the first (a Dijkstra over
  `[cost places path]`), so it never depends on map order as `path`'s ties among travel-0
  steps did; its total is always `distance`'s, so `places/way-in` and the `journeys` view are
  unchanged (they still use `path`/`distance`). `journey-stage` splits a path into the stage
  of one call: `{:path :before :leg :end}`, `:before` the places where no time has passed (the
  place left and the walkable stretch), `:leg` the timed connection or nil. `rounds-to` gives
  the rounds to a place on the way.
- **The engine: a query may end the turn.** A new action key, `:ends-turn? (fn [world actor
  args result events])`, read in `turn/handle-call` after `run-query!` returns (after the
  `:on-result` and every reaction; `events` are the run's events since the result was
  applied, which `run-query!` now returns as `:events`). When true, the call is added to the
  turn's `:finals` as `{:action :args :applied? true}` and the turn is done at `max-finals`.
  Every place that reads a turn's finals:
  - `round/run-group!` applies a simultaneous group's finals afterwards: it skips those marked
    `:applied?`, so an asked travel is applied once (tested on a bell scenario in
    `manor.engine-test` and on the fixture in `manor.travel-test`).
  - `seat/activate` forfeits a turn with empty `:finals`, and the seat's reminder fires while
    they are empty: a turn ended by such a query has one, so it is neither forfeited nor
    reminded.
  - `engine/plain.clj` ends a turn on `:done?` and, in `:chain` mode, stops after a call that
    added a final: both hold, since the query sets both (tested through a plain bell turn).
  - `turn/human-calls` finishes on `:done?` (tested); `tools/plain_cases.clj` builds its call
    options as a sequential seat does, so its `act!` set-up applies a travel as the seat would.
  - `talk.clj` reads a line's first final for its outcome; travel is not a speaking-turn tool,
    and an answer (`ask.clj`) counts finals only for "was it answered", unchanged.
  - `max-finals` is honoured; `use-up` and `:used` run as for any query; `stop-interrupted!`
    runs when the query begins (as for any query) and again when it ends the turn, so it also
    ends an occupation that a reaction's turn kept set aside; `wake-after-moves!` runs after
    the `:on-result` as for walk; arrivals and the hibernation wakings come from the round.
- **A turn-ending action's `:reply`**: `resolve/apply-action!` now returns a turn-ending
  action's `:reply` (from the world after it), which `handle-call` already used for judged
  finals; so a final travel that ends at a waypoint replies with the line and the view. A
  free action's reply is unchanged.
- **`travel`** (`manor.ruleset.actions/travel`), wrapped by `custody/refusing-taken`: its
  `:kind-for` is `:final` when nothing on the stage could stop the traveller
  (`traversal/asks-along?`), otherwise `:query`, not counted towards `:max-queries`. The
  query asks once over the stage's path (`traversal/ask-along`, the walk's request on any
  path; the state's `to` is the stage's end), applies the move or the stop through walk's own
  `stopped-moving`, has the stopper react through walk's `reacting` with a travel's own going
  on (`travel-onward`, over the rest of the stage, leg included), and ends the turn unless the
  traveller is still in one of the stage's `:before` places (`:ends-turn?`). The party goes
  through `custody/along` with the rounds the move takes (`rounds-to`), on each stretch and on
  the leg. `journey-still-so?` checks again after the call, as walk's `still-so?` does.
  Walk's helpers became shared: `walk-events` takes the rounds; `stopped-events` is
  `stopped-moving` with a walk's move; `reaction` is `reacting` with walk's `onward`.
- **The private line** (`:travel/waypoint`, `space/waypoint`, data `{:at :to}` and `:walk?`,
  visible to the traveller only): "You have come as far as {place} on the way to
  {destination}; travel again to go on." (`travel/waypoint.md`), or, when the rest is within
  walking distance (after a long leg, whose far end's area holds the destination),
  `travel/waypoint-walk.md`: "..., which is within walking distance from here; walk on to go
  there." A traveller going into transit short of the destination gets `:travel/bound`
  (`:system`, reducer sets `[:travel :bound]`), and `space/arrivals` emits the waypoint with
  their arrival. The reply to a call that ends at a waypoint begins with the same line. One
  line, the same for every audience, like the stopped line.
- **Agents' text**: `docs/travel.md` (no variants), "Getting about" in `rules/` and
  `plain/rules/`: a journey may be stopped as a walk may, a long way is made a stage at a
  time, travel again from where you arrive. The interpreter reads `:tools`' rules and
  `docs/travel.md`; its guide and `plain/agent/turn-closing*.md` say nothing that became
  false ("travelling a long distance ... ends your turn" still holds once set out).

Choices the decisions didn't make:

- **The destination when an area was named.** Each call aims at the area's nearest place from
  where that call starts (`destination-from`), and once the traveller is in the area named,
  they have arrived (no waypoint). So `travel {to "farm"}` from far off goes to the area's
  nearest place as seen from each waypoint; this can differ from the place first aimed at,
  which is fine since the area was what was asked for.
- **Nobody at the far end of a long leg is a candidate** (`candidates` with
  `{:people-at-end? false}`); a record on the leg is, since it is on the step being taken.
- **A traveller stopped on the stretch after a one-round leg** has crossed the leg: the turn
  ends and no waypoint line is given (it was a stop, not the one-leg rule).
- **The rest of a journey within walking distance** after a long leg is a walk, as `travel`
  refuses a place close by; the waypoint line then says to walk on.
- **The reply in transit** is "done", as a final's was.
- **`:ends-turn?` is general**, not travel's: an action gives `:kind :final` for its tool's
  hint and the reminders' list, and `:kind-for` for when it asks.
- **Mock**: the mock policy and mock days were not changed; every shipped world's journeys
  are single legs.

Tests: `manor.space-test` (`travel-path`, `journey-stage` on small maps); `manor.engine-test`
(a query that ends the turn: simultaneous, human, plain, and one that doesn't);
`manor.travel-test` on `test/fixtures/journey.edn` (yard - lane ~1~ green - market ~3~ farm
- barn): a single leg with nothing on the way asks nothing and is a plain final; a keeper
before the leg stops the traveller, who keeps their turn, and reacts; let pass, they go on
over the leg and the turn ends; a record before the leg, on it, and after a one-round leg; two
legs in two calls with the line after the first; a long leg in transit, arriving with the line
and Ivy at the far end reading nothing of the destination; an area named; a party on each
stage and stopped with the traveller; a simultaneous group applies an asked travel once and
doesn't forfeit; a human seat; the texts for every audience; replay. `manor.custody-test`'s
`followers-travel-too`, which travelled two timed legs in one call, now takes two calls and
then a single three-round leg for the transit case.

Left:

- **A real run:** done, section 17.
- **What journeys in the view says** is each area's total time, not that it takes more than
  one call; left, as no shipped world has a journey of two timed legs.
- **Walk and travel as one command** (decision 1), not done.
- Others in places passed by a travel don't see it pass, as for a walk (3.9).

## 17. The first real run of travel by legs (2026-12-01)

`palace-court` on `anthropic-direct/claude-haiku-5-5` (this machine's `config/run.edn`) with
`~typesafe/jev-latest`, `:tools`, no GM, `:max-rounds` 10, `:max-cost` 0.80; kept as
`old-test-runs/travel-legs-first-run-2026-12-01`. It ran the 10 rounds (08:00 to 12:30): 321
model calls, $0.722. Decision calls: 16, $0.0019. Reaction calls: 2 in 1 reaction, $0.0055.

**Setup.** The world gained a physician's shop outside the Xuanwu Gate, two rounds beyond the
silk stall (`["silk-stall" "physician-shop" 2]`), kept by nobody, with a packet of pills
for Fuca's maid on its counter. So from the inner court it is a walk to the palace gate, the
one-round leg to the stall, then the two-round leg: two calls each way. Before round 1 the
operator gave four people one more goal each: Li Qiuyue to fetch the packet herself and bring
it to her mistress; Chen Xiaoyun to go out by the gate to the stall for green thread and come
back; Gao Changlu to go to the stall at ten; Ma Jinbao to sell the store silk to Du after the
issue. Sun Fugui was placed on the covered street and occupied until round 4 "waiting on the
long covered street to catch Li Qiuyue if she goes out by the gate, and ask her where she goes
beyond it and for whom". The gate stood open for rounds 1 to 3. After round 3 the operator set
it to "shut and barred; the guards are letting nobody in or out until noon, by the Noble
Consort's order" (`:between/aspects-changed`), and after round 8 to "standing open again".
Gao and Ma never went out: the charcoal issue took their morning.

**The travel calls.** Of nine, four asked the decision model, three had nothing on the
stage to ask about, and two were refused because the place was close by.

| Round | Traveller; stage | Candidates (probability) | Outcome |
|---|---|---|---|
| 1 | Li, maid's room → bedchamber → front hall → covered street → gate ~1~ stall | Fuca's doors 0.05, Sun 0.79, the gate (open) 0.02 | stopped by Sun on the covered street, before the leg; kept her turn |
| 1 | Li, covered street → gate ~1~ stall (same turn) | Sun 0.27, the gate (open) 0.01 | at the stall; waypoint line; turn ended |
| 2 | Chen, travel to the palace gate | | rejected: close by, use walk (she walked, then travelled) |
| 2 | Chen, gate ~1~ stall | nothing on the stage | a plain final, as before |
| 2 | Li, stall ~2~ physician's shop | nothing on the stage | in transit; arrived in round 4 |
| 3 | Chen, stall ~1~ gate → covered street | the gate (open) 0.01, Sun 0.06 | arrived on the covered street |
| 4 | Li, physician's shop ~2~ stall, aiming at `inner-court` | nothing on the stage | in transit (`:travel/bound`); arrived in round 6 with the waypoint line |
| 6 | Li, stall ~1~ gate → covered street (the same round she arrived) | the gate (barred) 0.94 | stopped at the palace gate, after the leg; turn ended |
| 9 | Li, travel to Fuca's bedchamber | | rejected: close by, use walk (she walked) |

The twelve walks asked about: Sun 0.07 to 0.19 for three other people passing him; the
open gate 0.02 on Chen's walk out and on Li's walk back in round 9; Fuca's unbarred doors
0.03 to 0.07 on seven walks; the barred gate 0.74 on Fuca's walk to the palace gate in
round 7 (she wanted to find Li), a stop.

**What worked.**
- **The gate is asked about on a travel, and lets people by while open (item 1 of the
  run's aims).** Three travels through it scored 0.01 or 0.02; the maid's journey of
  `docs/archived/between-design.md` section 11 that went through it unasked now asks.
- **A barred gate stops a traveller, and she understood (item 2).** Li, coming back with the
  pills, was told "Stopped at Palace gate by Gate of the inner court on the way into Long
  covered street: shut and barred; the guards are letting nobody in or out until noon, by
  the Noble Consort's order." Her next note: "Holding Fuca's pill packet at palace gate; gate
  shut until noon. Need to take pills to Consort Fuca (cloud-bedchamber) after gate opens."
  She waited two rounds (note, set-goals, pass), and in round 9, with the gate open, walked
  in (0.02) and gave the packet to her mistress in round 10. The 0.94 and Fuca's 0.74 from
  the other side say a barred gate stops people in both directions.
- **A person stops a traveller before the leg, the traveller keeps the turn, and what
  passes between them decides the next try (item 3).** Sun stopped Li at 0.79. Her reply
  began "Stopped at Long covered street by Sun Fugui who is waiting on the long covered
  street to catch Li Qiuyue ...", then gave his question. Still in her turn, she answered him in
  a conversation ("I am going to the physician's shop outside the Xuanwu Gate, for a packet
  of medicine made up for my mistress"), and he gave her leave ("go with my blessing"). She
  travelled again in the same turn; Sun now scored 0.27, and she went on.
- **Two legs, both ways, and the traveller travelled on from each waypoint (item 4).**
  Out: the first call ended at the stall with "You have come as far as Silk and sundries
  stall on the way to Physician's shop outside the Xuanwu Gate; travel again to go on." (the
  reply's first line), and she travelled on in her next turn. Back: the long leg came first,
  so she was in transit and the line came with her arrival in round 6, "[10:30] You have come
  as far as Silk and sundries stall on the way to Long covered street; travel again to go
  on.", and she travelled again in that same turn ("I'm at the silk stall at 10:30 with the
  pills in hand, and I need to get back"). The reply to the call that set her in transit
  was "done", as designed.
- **Turns ended where they should (item 5).** The stop before the leg kept Li's turn; the
  stop after the leg (at the gate) ended it; asked travels that arrived ended it. No
  forfeits, no `:adjudication/failed`, no pause requests, nobody stranded.
- **Cheap.** A decision call cost about $0.0001; the asked travels added nothing visible
  to the run's cost.

**What is wrong.**
- **The stopper's words were said twice.** Sun's reaction was `stop-them` with words,
  then, in the second call, `say` with the same sentence and `carry-on`. His thinking:
  "The tool I tried to call wasn't a real one, so I'll switch to speaking the question
  directly". The engine had answered `stop-them` normally. The likely cause: the second
  call's tools are his ordinary tools plus `let-pass` and `carry-on`, without `stop-them`,
  so Haiku sees its own earlier call to a tool that is no longer offered and concludes it
  failed. Li's reply and the onlookers' lines carry his question twice. (Section 14 saw no
  such repeat with DeepSeek.) Fixed: section 18.
- **A resumed activity that is no longer true** (section 14's again): after the
  conversation in which he let Li go, Sun `carry-on`d back to "waiting ... to catch Li
  Qiuyue ... and ask her where she goes", a question he had just asked. The decision model
  read it right (0.27, then 0.06 for Chen).
- **The view doesn't show a two-leg journey's length.** `journeys` gives one line per area;
  the physician's shop is in the gate's area (`outside`), shown as 0 minutes to the palace
  gate, so Li guessed "about an hour each way" (it is an hour and a half). The view from
  the shop did show the way back right (90 minutes, arriving 11:00). This is section 16's
  "What journeys in the view says"; it didn't mislead her badly here.
- **An area named comes back as a place.** Li travelled to `inner-court`; her waypoint line
  said "on the way to Long covered street", the area's nearest place from the stall
  (`destination-from`, section 16). She understood; the wording could name what she asked
  for.
- **Travel to a place close by is still tried** (Chen to the gate, Li to the bedchamber);
  both were refused with "close by; use walk" and corrected at once.

Other rejections, none about travel: `find-person` twice in a turn (3), `say`/`whisper`
twice in a turn (2), `call` given a place id ("no one has the id cloud-eunuchs-quarters"),
and one error, Chen trying `quote-goods` at a stall where its keeper sells.

**Not seen.** A reaction that ends in `let-pass` (Sun let Li go in words, in the conversation, and she
was not stopped again); a record on a timed leg itself; a person stopping a traveller on
the walkable stretch after a one-round leg; a party travelling together; anyone at the far
end of a long leg (none is asked, by design, and nobody was there); the `:plain` interface;
a simultaneous group. Nobody tried to get through the barred gate another way: there are
no guards in the world to ask.

## 18. The stopper's words said twice: fixed (2026-12-01)

Section 17's first fault, confirmed from the llm log: Sun's first call had three tools
(`let-pass`, `stop-them`, `note`); his second had his 39 ordinary ones with `let-pass` and
`carry-on` and no `stop-them`, and `stop-them`'s reply said nothing of his words and told him
to "speak". His thoughts: "The tool I tried to call wasn't a real one ... I'm not sure whether
I already said anything". Decided by the user, and built:

- **A tool once offered stays offered.** `stop-them` is among the tools of the answer's later
  calls too (the asking's `:turn` `:actions`). It is spent, so a second call is refused by its
  `:per-turn` with the usual reason, and nothing is said or recorded again.
- **The reply confirms the words.** `stop-them`'s reply begins with what was said and that
  everyone here heard it (`traversal/you-kept-said.md`), when there were words and they were
  heard (not when the stopper's speech is impeded, which muffles them).

Tests (`manor.traversal-test`): the later calls hold every tool of the first; the reply holds
the words; a second `stop-them` is refused, with one line said and one `:traversal/kept`.
Mock-tested only.

Left: the tools still change between the first call and the second, by growing (3 to about
40). With Anthropic models a reply's thinking is tied to the tools it was made with, and is
sent back all or none (`manor.io.anthropic`): so none of the answer's thinking is sent back
on any later call, only each reply's text and tool calls. Accepted for now (the user): a
reaction is short and its outcome is in the calls and replies. Offering the full set from the
first call would not by itself end it (`carry-on` is offered only once the activity is set
aside), and would let a stopper end the answer with neither `let-pass` nor `stop-them`; a
stable list would mean setting the activity aside from the moment they are asked. To revisit
if a real run still shows words repeated.
