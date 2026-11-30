# Traversal: a walk can be stopped on the way

**Status:** draft plan, being built. The user answered questions 3.1, 3.3, 3.6, 3.8 and 3.9
(2026-11-30), and 3.2 after it was checked against Jev's documentation and one real call. Built
so far: phase 0 (a decision model is required), phase 1 (`space/walk-path`), phase 2 (`:via`
on a walk's move, and the candidates on a path), the function that reads the
probabilities (`manor.judging.traversal`) and phase 3 (the decision request, tried on written
cases against the real model: section 7), phase 4 (`walk` asks, mock-tested; no real call
yet) and phase 5 (the stopped walker's message, the narration and the tool text,
mock-tested). Its first real run on `palace-court` is in section 8: the walk asked when it
should, and nobody was stopped, so a stop has still not been seen with a real model.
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

**3.7 What does the decision model read? Decided (the user, 2026-11-30): everything about the
walker, to keep it simple.** As named fields: the walker under `moving-agent` (the user's name
for it: generic to however someone moves), where from and to, and for each place passed
through that holds a candidate its name, description and aspects, and each candidate's name,
position, physical state and activity text.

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

Still not in it: recent events, and anything of what a candidate knows or feels. So "he was
bribed two turns ago" reaches the decision only if the guard's activity or an aspect says it.
The questions' instructions are templates under `resources/prompts/decisions/`.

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

