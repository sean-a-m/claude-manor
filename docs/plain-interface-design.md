# The plain interface: acting in plain text through an interpreter

Status: **phases 1 and 2 built and mock-tested** (section 13); phase 3 in part: interpreter cases
and a run report built (docs/plain-harness.md), "a round again" not; phases 4–6 not started. Written on
2026-11-12 from a design conversation with the user; their decisions are in section 11, the open
questions in section 12, and what the builds decided or did differently in sections 14 (phase 1),
15 (phase 2) and 16 (one action per message, the user's decision of 2026-11-12).

## 1. What it is

Today an agent acts by calling tools. Its prompt carries every tool's schema and a long
"How things work" section that explains them, and a human seat fills in the same tools as a form.

With the plain interface, an agent says what they do in ordinary text. A second
model, the **interpreter**, reads that text, makes the tool calls it means, and the engine's
replies go back to the speaker. When the text can't be done as said, the interpreter answers in
text instead: "that is two things in two places; which do you do first?"

What it is for:

- Characters stay in the world. They think about what to do, not about argument names and ids.
- Models that write well but call tools badly can play characters. The interpreter can be a
  different model, chosen only for careful tool calling.
- Later, a human could act the same way, without knowing the tools or the form. Not planned
  now (decision 11).
- The character's prompt can lose the tool schemas and, in time, most of the rules about tools.
- Later, a presentation layer can hide ids and tool names from characters altogether (section 9).

## 2. Two interfaces, three sets of documentation

An agent has one of two interfaces:

| Interface | What the agent gets | How it acts |
|---|---|---|
| `:tools` | what exists now: tool schemas and the present rules | tool calls |
| `:plain` | no tools; rules about what a person can do, written for a character | text, read by the interpreter |

`:tools` stays the default and isn't changed by any of this, and human seats stay on it
(so did the GM, since removed): a human acts only through the panel, whose tool form stays as it is.

There are three audiences for documentation: the two above, and `:interpreter`. The
interpreter's documentation is never an agent's; it is what the interpreter needs to turn text
into calls (section 6).

## 3. How a turn goes

For a model seat on `:plain`:

1. The engine builds the character's request as it does now, with the `:plain` documentation
   and no tools. The character answers in text.
2. The driver gives that text to the interpreter, with the agent's tools.
3. The interpreter's first tool call goes through `turn/handle-call` exactly as an agent's
   does today: decoded, validated, limited per turn, judged, applied. One action per message:
   any further calls in its response are not done.
4. What goes back to the character, as the next user message:
   - the call, accepted or rejected, as the action and its arguments with the engine's reply,
     unchanged, and, when the response held more calls, that the rest was not done;
   - or, when it made no call, the interpreter's own text (a question, or why it can't be
     done); text beside a call is dropped;
   - then, while the turn goes on, a question what they do next (or a turn reminder, which
     asks it already).
5. Steps 1–4 repeat until a turn-ending action is accepted or the turn's step limit is reached.
   A turn that ends without one is forfeited, as now.

Details:

- **`error:` replies stay inside.** A bad argument or an unknown tool is the interpreter's
  mistake; it gets the reply and corrects itself, and the character never sees it. `rejected:`
  replies are the world's answer and go back to the character.
- **One action per message** (decision 12, which reverses decision 6). "Take the lamp, then go
  to the kitchen" is two messages: the lamp is taken, the character is told so and asked what
  next, and says they go to the kitchen. The interpreter is called once per message; again only
  to correct its own mistake (a tool the agent hasn't, arguments that don't decode), up to a
  small cap (`plain/max-attempts`). After a successful call, a world refusal, or a response
  with no calls it isn't called again for that message.
- **`:max-steps` counts the character's and the interpreter's calls together.**
- **Simultaneous groups, conversations started with `converse`, admission checks and judges**
  need nothing new: they all sit below `handle-call`.

The loop could take the speaker as a function from feedback to text, so a human could be put in the
model's place later (not done in phase 1: `run-turn` calls the model itself) (a text box in the panel). That isn't planned now.

## 4. Where it lives

The aim is one contained module with a narrow interface, which the rest of the engine reaches at
two points.

New:

- `manor.engine.plain`: the driver (the loop of section 3) and the interpreter (its request,
  its session, its calls). Split in two namespaces if it grows. Its interface is one function
  for a turn, shaped like `turn/run-calls` and `turn/human-calls`, which it sits beside:
  it returns the same turn state (`:finals`, `:used`, `:done?`).
- Inside it, the step that everything else is built on:
  `(interpret! run agent-id session text)` => `{:session ... :feedback text :understood? bool :done? bool}`.
  This is the "special tool call" of the original idea: text in, feedback out. The harness
  (section 10) calls it directly.
- Templates under `resources/prompts/plain/` and `resources/prompts/interpreter/`.

Changed, each by a few lines:

| Where | Change |
|---|---|
| `engine.seat/activate` | choose the driver by the agent's interface |
| `engine.talk/speaking-turn!` | the same, for a line in a conversation (phase 5) |
| `manor.prompts` | look a template up by audience (section 6) |
| `manor.engine.prompt`, `ruleset.rules` | pass the audience when rendering the rules and the closing |
| `engine.clj` options, `io.worldfile` | `:interface` and `:interpreter` (section 5) |
| `io.llm` Mock | answer a request without tools with text |

Not touched: actions, mechanics, world, events, replay, judges. The interpreter makes no events
of its own; only the actions it calls do. Its calls are logged in the llm log like a judge's,
under their own name, with the agent they were for, so the transcript and the cache report show
them separately.

It isn't a bridge or an MCP server. Those are for the world outside, and their results are
recorded as events; the interpreter runs engine actions inside a turn and needs the run.

## 5. Options

- `:interface` — `:tools` (default) or `:plain`. A run option, and a key on a world-file agent
  that overrides it, like `:model`. So a run can mix both, and one agent can be switched alone.
- `:interpreter` — the interpreter's model, in the same form as an agent's `:model`
  (`docs/archived/agent-models-design.md`): an id, or a map of call settings with the model as `:id`
  (reasoning effort, `:max-tokens`, provider). Default: the run's `:model`.

Both can be overridden when a run is loaded or branched, so one saved state can be played with
different interpreters. This matters: a main gain is an interpreter with higher effort, or one
good at tool calls and poor at prose.

## 6. Documentation

### What exists

| Text | Where | For this work |
|---|---|---|
| The rules, "How things work" (about 21,000 characters) | 15 section templates in `resources/prompts/rules/sections/`, chosen and filled in one function, `ruleset.rules/rules` | easy: one choke point; about 200 tool names in backticks, most in `things`, `sending-for`, `getting-about` and `works` |
| Tool descriptions and hints | `resources/prompts/docs/` | go to the interpreter unchanged |
| Preamble, turn closing, reminders, nudges, journal and goals prompts | 12 files in `resources/prompts/agent/` | easy |
| A speaking turn's "How to answer" | strings in `manor.engine.prompt` | a few strings; phase 5 |
| Situations (sent for, appointed, dismissed) | `resources/prompts/situations/` | not yet read for tool names |
| Rejection reasons, free-action replies, narration that name tools | strings in code, in about 55 files | left alone (below) |

### Looking up by audience

`manor.prompts` gets one more step: a template is looked up under the audience's directory
first (`plain/rules/sections/things.md`), then at its present path. A setting pack's override
is found the same way. So:

- with no variants written, `:plain` and `:interpreter` read exactly what `:tools` reads;
- sections are rewritten one at a time;
- switching an agent between the two sets is its `:interface` and nothing else.

### The three sets

- **`:tools`**: the present files, unchanged.
- **`:interpreter`**: starts as the present rules, which already say how tools combine, with
  its own short preamble: what it is for, to copy speech and described activity word for word,
  to ask when unsure whom or what is meant, to do things in the order said, to stop at a
  rejection. Trimmed later of what only a character needs (why one would send for someone).
- **`:plain`**: new writing, and the real authoring work. Each section says what a person can
  do and what they must know to want it (how hiring goes, what a shop needs to be told), and
  drops argument names and tool names. Until a section is rewritten the character reads the
  present one, which still works: it says "call `walk`", the character says "I walk to the
  kitchen".

### What's left alone

Rejections and replies written in code name tools ("use `put-down`"). They reach a `:plain`
character unchanged. That is tolerable for now, it is what "passed back without intervention"
means, and it is the presentation layer's job later. `docs/prompt-extraction-design.md` already
proposes moving this text into templates, which would let it have audience variants too.

## 7. Prompts the engine pushes

- **Journal and goals.** These are text added to the turn closing: "call `journal` with at most
  two lines … then take your turn". The plain variant says: your first message this turn is the
  journal entry, the goals review a message of its own after it; then you're asked what you do.
  The interpreter calls `journal` or `set-goals` for that message as it does any free action.
  The risk is rewording. Goals must be kept word for word so each keeps its date, so when a
  review is due the interpreter is given the current goals and told to copy.
  If tests show it rewording anyway: the driver asks for the lines in a step of their own and
  calls the tool itself, with no interpreter. Try the simple way first.
- **Reminders** (early, last, work, work away, pass): plain variants of four or five short
  files.
- **Nudges** ("you called no tool"): not needed, since text is always an answer. The one for a
  reply cut off by `:max-tokens` stays.
- **Situations and a conversation's "How to answer"**: plain variants; phase 5 for the latter.
- **A line in a conversation.** The engine already takes a model's plain text as `reply`
  (`:text-as`). A plain line needs the interpreter only to tell a line from leaving, staying
  silent, or handing something over first.

## 8. The interpreter's context

It must know who and what the speaker can mean, and nothing of the long history.

- **System message:** its preamble and the `:interpreter` rules. The same for every agent in a
  run, so it caches across all of them.
- **Tools:** the agent's own tools this turn, as built today.
- **First user message:** the agent's view (`prompt/agent-view`: where they are, who and what
  is there, what they carry, ids included), the last few events they saw (5–10, so "answer
  him" and "the letter that just came" resolve), and their goals when a review is due.
- **Then** each message from the character, and the tool replies. The session lasts one turn.
  When an action has changed the view (they walked somewhere), the fresh view goes in with the
  next message.

- **The calendar,** which is its own section of an agent's prompt and not in the view, so that
  "the dinner on the 5th" resolves.

Not given: the persona and private nature, the journal and notes, the 30–60 turns of events.

### What depends on the past

The session lasts one turn, so what an interpretation needs from earlier turns must be in the
view or the few recent events. Checked against the tools and a view from a real run
(`runs/claudeworth-small-20261111-201055`):

- **Pending things with ids are in the view already,** because the engine keeps them as state
  and shows them to agents so they needn't remember: a shop's offers (`offers`, for `buy`),
  plans (`plans`, for `show-plans` and `commission`), works (`works`, for `order-work`,
  `accept-work`, `do-work` and the rest), contacts (`contacts`, for `send-for`), an offered
  place (`hiring`), journeys, bedrooms, where people were last seen. The interpreter reads
  the same view, so it has them.
- **Conversations need no memory.** `converse` runs the whole conversation inside its one
  call, so none is ever open between turns. Within one, a line is a different kind of step
  with its own tools (`reply`, `stay-silent`, `leave`, `end-conversation`): the interpreter
  is given those tools and the conversation so far, as the speaker is. It can't mistake a
  line for a turn.
- **Being busy** (work under way, an interruption, `carry-on`) shows in which tools are
  offered and in the view.
- **What isn't state is what was only said.** "At the price we agreed", "what she asked me
  for this morning", "the same as yesterday": the figure or the thing is in the character's
  memory of events, not in the view. The recent events cover the common case, something said
  a moment ago. Beyond that the interpreter asks, and the character, who has the history,
  says it outright. The plain rules tell characters to name what they mean and not to point
  back at it. This costs one exchange now and then, which is the right trade against giving
  the interpreter the history.
- **Things and people not in view** ("my other coat", someone elsewhere) are what `find` and
  `find-person` are for; the interpreter calls them as an agent would.

The cases harness (section 10) should have utterances of each of these kinds, to find what
else is missing.

**Privacy.** A session belongs to one agent and is built only from what that agent may see: its
view and events where `world/visible-to?` holds. Nothing from one agent's session reaches
another's. This is invariant 3, kept.

**Size.** Measured on one agent turn in `runs/claudeworth-small-20261111-201055`: the prompt was
27,400 tokens with 40 tools; the rules were about 21,000 of the system message's 34,000
characters, the recent events about 23,000 characters, the view 6,000–10,000. Agents made 1.9
model calls a turn on average. The tool schemas aren't in the log; perhaps 6,000–9,000 tokens,
which is a guess. So an interpreter call is perhaps 13,000–16,000 tokens before trimming, most
of it the shared rules and the tools.

**Cost.** Total tokens don't fall: the rules and tools move to the interpreter, and each step
is two calls. With the same model on both sides the cost is about the same or a little more,
and a step takes about twice as long. Money is saved when the character's model is the dear
one, since its prompt loses the schemas and later most of the rules. The gains are the ones in
section 1, not the bill.

## 9. Room for a presentation layer

Not built now. Two places are kept for it:

- **Out:** what goes back to the character passes through one function, `present`, which is
  the identity for now. Later it can drop ids and tool names from replies.
- **In:** the character's view is still the JSON view with ids. Later a `:plain` agent could
  get a view written as prose, while the interpreter keeps the one with ids.

## 10. Testing

**Mock.** The mock model answers a request without tools with canned text, and the
interpreter's request with the scenario's policy, as an agent's request is answered now. So an
existing mock day runs on `:plain` with the same actions, and checks the driver, the limits,
forfeits and replay for free.

**Two harnesses for real models**, after the basics:

1. **Interpreter cases.** Load a saved state, and give a fixed list of things one agent might
   say ("I check the cupboards for gremlins, then wash my clothes in the laundry") straight to
   `interpret!`. Record the calls and the feedback. Only the interpreter is called, so it is
   cheap enough to run on every change to its prompt or model. The state is thrown away after
   each case, so cases don't affect each other.
   `old-test-runs/finder-prompt-checks/` was the same kind of check for the finder.
2. **A round again.** Branch a real run at round N with `:interface :plain`, play one round,
   and compare with what the same agents did on tools in the original (the llm log has it):
   actions taken, rejections, forfeits, cost.

One thing to fix first: `branch-run` writes the branch beside the original, so a branch of a
real run would land in `runs/`. It needs an option to branch into `test-runs/`. As with any
real-model run, the results are moved to `old-test-runs/` and kept.

## 11. Decisions (the user's, 2026-11-12)

1. It is a contained module, separable from what exists; `:tools` stays as it is.
2. The interpreter may answer back in text; this is apart from the existing judges.
3. The interpreter gets enough to resolve people, things and places, not the agent's history.
4. Tool replies go back to the character unchanged for now.
5. The interpreter's model is easy to change, with its own settings.
6. Several actions in one message are tried, within the engine's one turn-ending action.
   *Reversed by decision 12.*
7. The GM is out of scope (it has since been removed).
8. `:tools` is the original documentation, `:plain` the rewrite for agents; the interpreter has
   its own.
9. The character is told what was done by code: each action and its arguments beside the
   engine's reply. Tool names show for now; removing them is a follow-up.
10. The interpreter's session lasts one turn. What it needs from the past comes from the view
    and a few recent events (section 8).
11. Human seats stay on `:tools`, since humans only use the panel. No text box for now.
12. (2026-11-12, after the first real comparison run) **One action per message, on both sides.**
    The character says one thing; the interpreter makes one call; the character is told what
    came of it and says the next thing. Its text reaches the character only when it made no call.
    The run (`old-test-runs/plain-compare-2026-11-12-tools` and `-plain`, kept in the main
    checkout) showed characters writing long narratives with several actions, and the
    interpreter, called again after each tool result until it answered without calls, inventing
    actions on those follow-up calls (walking a butler to a second shop and writing his speech,
    drawn from his inner state in the view) and narrating scenes in its text.

## 12. Open questions and risks

- **Wrong resolution.** The interpreter picks the wrong vase or the wrong Mary. It is told to
  ask; the cases harness measures how often it guesses.
- **Embellishment.** It must pass speech and described activity on word for word. That can only
  be instructed and reviewed, not checked in code (no phrase checks on what models write).
- **Pointing back at what was said** (section 8): how often a character says "as agreed" and
  the interpreter has to ask. To be measured.
- **How many recent events** the interpreter needs. Start at 5–10 and find out with the cases.
- **Per-turn limits** (one speech action a turn) reach the character as rejections. Whether the
  plain rules should say so, or the interpreter explain, is to be seen.

## 13. Phases

1. **The basics.** The driver, the interpreter, `:interface` and `:interpreter`, the mock.
   Characters read the present rules, with no tools. Mock tests; then one short real run
   against a `:tools` run of the same start, comparing rejections, forfeits and cost.
   *Built and mock-tested (section 14); the real comparison run is still to do.*
2. **Documentation by audience.** The lookup; plain variants of the preamble, the closing, the
   reminders, journal and goals; the interpreter's preamble.
   *Built and mock-tested (section 15).*
3. **The harnesses.** Branching into `test-runs/`, interpreter cases, a round again.
   *Interpreter cases (`manor.tools.plain-cases`, `dev/plain_cases.edn`) and the run report
   (`manor.tools.plain-run-report`, with a short real `play`) built, with a baseline in
   `docs/plain-review/cases/`; see docs/plain-harness.md. Branching into `test-runs/` and a
   round again not built.*
4. **The plain rules,** section by section, checked with the harnesses. Trimming the
   interpreter's.
5. **Conversation lines.**
6. **The presentation layer,** when wanted.

## 14. Phase 1 as built

Built: `manor.engine.plain` (one namespace), `seat/activate` choosing the driver,
`:interface` and `:interpreter`, the plain preamble and closing, the mock, and
`test/manor/plain_test.clj`. No real-model run was made; the comparison run of phase 1 is still to
do and needs the user's go-ahead.

Where the build fills a gap or differs:

- **The interpreter's rules** come from a new optional scenario key `:rules` (fn [world] text). The
  rules were only inside each agent's role brief, which is per agent; the ruleset sets `:rules` to
  `ruleset.rules/rules`, so the interpreter's system message (its preamble, then the rules) is the
  same for every agent and caches across them. A scenario without `:rules` gives the interpreter
  only its preamble.
- **The interpreter's first user message** is ordered by how often its parts change, for the
  provider's prompt cache: the calendar, the agent's last 8 events (`plain/recent-events`), their
  goals when a review is due, then their view and last their words (`interpreter/context.md`).
  Later messages of the turn carry the view again only when it changed (`interpreter/next.md`).
  Its tools are the agent's own (`seat`'s `turn-actions`, so `actions/available`'s order), fetched
  from the live world for each call.
- *Superseded by section 16 (one action, `plain/feedback-action.md`):* **What the character is told** (`plain/feedback-actions.md`): a line per call made, the tool and
  its JSON arguments beside the engine's reply, then the interpreter's own text, if any
  (`plain/feedback-note.md`). When the interpreter did nothing and said nothing, or the character's
  answer was empty, they're told nothing was done (`plain/nothing-done.md`); an empty answer cut
  off by `:max-tokens` gets the plain `agent/nudge-length.md` (`plain/agent/nudge-length.md` since
  phase 2). Turn reminders (early and last) are appended
  to the feedback as on `:tools`. Rules, tool descriptions and reasons still name tools (phase 2
  and later).
- **The interpreter's own mistakes** are told from the call's structure, not the reply: a tool
  the agent hasn't, or arguments that don't decode (`actions/decode-args`). Those replies go back
  to the interpreter only, and it calls again. Every other refusal is the world's answer and goes
  to the character: a `rejected:` reply, and also the `error:` replies `turn/handle-call` gives a
  query the world refuses (its `:valid?` reason, a failed enquiry, the query limit).
- *Superseded by section 16 (one call per response, one interpreter call per message unless it
  made its own mistake, no cap of 4):* **Within one interpreter response,** calls are made in order. After an own mistake or a refusal
  the rest are skipped (`ignored: an earlier call in this reply was not done`), and once the turn
  is done they get the engine's `ignored: your turn is already over`. A refusal ends the
  interpretation of that message.
- *Superseded by section 16 (`plain/max-attempts`, for its own mistakes only):* **The cap** was 4 interpreter calls per message (`plain/max-calls-per-message`), and `:max-steps`
  counts every model call of the turn, the character's and the interpreter's together, so it is
  the same cost guard as on `:tools`. A message is asked for only while it and one interpreter call
  fit; the last reminder comes when only one more fits.
- **The llm log and cost:** interpreter calls are logged as agent `"interpreter"` with `:for`, the
  agent's id, and their usage events are under `"interpreter"` (with `:for` in the data), so the
  transcript shows them as one more caller, and the cache report as one more agent and its own kind
  (`:interpreter`). Their cache key is
  `<run>/interpreter`, shared by all agents, which is what keeps the shared system message warm.
- **The interface** is resolved by `plain/interface`: human seats are always `:tools`;
  otherwise the agent's own `:interface` (a world-file key, copied onto the agent at spawn, and
  changeable with `update-agent!`), else the run's. `:interpreter` goes through
  `models/call-settings`, so it takes an agent `:model`'s forms.
- **The mock:** a request without tools is answered with fixed text
  (`llm/mock-plain-text`); the interpreter's request (ctx `:interpreter? true`, the agent's id,
  `:step` counting the interpreter's calls this turn and `:used` the tools called so far) goes to
  the scenario policy, so scripted days run unchanged. The household's mock day runs on `:plain`
  with no forfeits and replays exactly.
- **Taken from phase 2:** minimal plain variants of the preamble and the turn closing, and the
  interpreter's preamble, at direct paths (`plain/`, `interpreter/`), so the character isn't told
  to call tools; the interpreter is told to copy goals word for word when a review is due. Phase 2
  moved them onto the lookup and wrote the rest (section 15).
- **The view** given to the interpreter was the agent's whole view (`prompt/agent-view`),
  including their inner state and feelings toward the people there. *Since section 16 they are
  left out* (`plain/interpreter-view`).
- **Speaking turns** in conversations are unchanged: a `:plain` agent's lines are still tool calls
  (phase 5).

## 15. Phase 2 as built

Built: the lookup by audience in `manor.prompts`, the plain variants of the agent templates, the
interpreter's preamble on the lookup, journal and goals on `:plain`, and tests (`prompts-test`'s
`templates-are-looked-up-by-audience` and `a-setting-pack-override-is-looked-up-by-audience`;
`plain-test`'s `a-plain-agent-reads-the-plain-templates` and `a-journal-entry-on-plain`). No
real-model run was made. The templates are catalogued in `docs/prompts.md`.

Where the build fills a gap or differs:

- **The audience rides on the world.** `(prompts/for-audience world :plain)` returns the world
  with a namespaced key (`:manor.prompts/audience`) that only `prompts/render` reads; `:tools`
  removes it, so a `:tools` world is exactly what it was. Every template rendered from that world
  is looked up for the audience, the fragments too (the journal and goals requests inside the
  closing, the works reminder from the scenario's `:early-reminder`, the rules sections, tool
  descriptions), so no caller in between needed a new argument: `prompt/agent-preamble`,
  `prompt/turn-closing`, `ruleset.rules/rules`, `turn/turn-reminder` and `works/early-reminder`
  are unchanged in signature (`agent-preamble` and `turn-closing` lost phase 1's `plain?`). The
  world is marked at the two seams: `seat/activate-llm` for a `:plain` agent's request and
  reminders, and `manor.engine.plain` for the interpreter's preamble, rules and tools.
- **The order of the lookup:** for each candidate path, the audience's first, the setting pack's
  override and then the shared template. So a shared audience variant wins over a pack's
  override of the present path. That is the safe way round: the interpreter's preamble must not
  become an agent's because a pack overrides `agent/preamble.md`. A pack that wants its own
  variant writes it under the audience's directory (`<pack>/prompts/plain/agent/preamble.md`).
  Where the audience has no variant, the pack's override is read, as on `:tools`.
- **Paths.** A variant has the same path under the audience's directory: `plain/agent/...`,
  `interpreter/agent/preamble.md`. Phase 1's `plain/preamble.md`, `plain/turn-closing.md`,
  `plain/nudge-length.md` and `interpreter/preamble.md` moved there. The plain interface's own
  templates with no `:tools` counterpart (`plain/feedback-*.md`, `plain/nothing-done.md`,
  `interpreter/context.md` and the rest) stay at their direct paths.
- **The interpreter's tools** are described for `:interpreter` too (`a/->tool` with the marked
  world): the same text today, and the place for trimmed descriptions in phase 4.
- **The plain reminders** don't list turn-ending actions by tool name, as the `:tools` ones do
  (`{{actions}}` is passed and unused); they name the kinds of thing that use a turn. The plain
  work-away reminder still carries `works/away-next`'s text, written in code, which names
  `take-hold` and `take-leave` (left alone, like other strings in code).
- *Superseded by section 16 (the entry is a message of its own):* **Journal on `:plain`.** The character is asked to begin their answer with their journal lines
  and say that they are, or that they write nothing. The interpreter's first message, when an
  entry is due, says so (`interpreter/journal.md`): the lines go into `journal` word for word,
  before their other actions, and "nothing" is `journal` with no lines. The seat passes
  `:journal-due?` to the driver beside `:goals-due?`.
- **Goals on `:plain`.** The character says which goals they keep and add; the interpreter has
  the current list (`interpreter/goals.md`, as in phase 1) and is told to make one `set-goals`
  call, copying kept goals word for word and new ones as written. The separate-step fallback of
  section 7 isn't built.
- **No no-tool nudge on `:plain`:** the driver never renders `agent/nudge-no-tool.md`; a text
  answer is always interpreted. The cut-off one is `agent/nudge-length.md` for `:plain`.
- **The interpreter's preamble** gained two points over phase 1's: its own mistakes are described
  by what they are (a wrong argument, a tool the agent hasn't) rather than by the `error:` prefix,
  which since the review fixes also marks the world's refusal of a query; and its text back to the
  character is in plain words, without tool or argument names.
- **After review:** the plain closing and reminders don't count a conversation among what uses up
  a turn (`converse` is free) and don't say walking is free (only the ruleset's `walk` is; `move`
  ends a turn): they give examples and point to the rules. The interpreter isn't to call
  `set-goals` when the character says nothing about their goals. A test checks that a bundled
  pack overriding a path with a shared audience variant has its own variant too.
- **Conversation requests** of a `:plain` agent are still rendered for `:tools` (phase 5), so
  their system message has the `:tools` preamble and doesn't share the provider's cache with the
  agent's turns, and the framing differs between the two. Phase 5 marks them for `:plain`.
- **Not touched,** as scoped: the rules sections, conversation lines and their "How to answer",
  situations, and strings in code.

## 16. One action per message (decision 12, 2026-11-12)

Built after the first real comparison run (decision 12). Mock-tested; no real-model run.

- **The driver.** `interpret!` makes one interpreter call per message and carries out only its
  first tool call; the others get the tool reply `not done: one action at a time; ...` and
  aren't shown as done. It calls again only after its own mistake (`own-mistake?`: a tool the
  agent hasn't, arguments that don't decode), up to `plain/max-attempts` (3) calls for the
  message, within what `:max-steps` leaves; past that the character is told nothing was done.
  After a successful call, a world refusal or a response with no calls, it isn't called again.
  The per-message cap of 4 and the reply-order skipping (`ignored: an earlier call ...`) are
  gone.
- **The feedback** is the one action with its arguments and the engine's reply
  (`plain/feedback-action.md`, which replaced `feedback-actions.md`), then
  `plain/rest-not-done.md` when the response held more calls. The interpreter's text goes back
  (`plain/feedback-note.md`) only from a response with no call. While the turn goes on, the
  feedback ends with `plain/what-next.md`, or with a turn reminder instead when one is due
  (both ask the same); the replies that nothing was done and to think briefly ask it already, so
  they get neither question added.
- **The interpreter's view** is `plain/interpreter-view`: `prompt/agent-view` without
  `[:you :inner]` and `[:you :feelings-toward]`. Those drew the invention, and it needs only
  whom and what the character can mean. `agent-view` itself is unchanged for everyone else.
- **Journal and goals** are each one message of their own, the first of the turn when due (the
  journal first); then the character is asked what they do. The plain requests and the
  interpreter's fragments say the same.
- **Templates.** The user's wording kept: the interpreter's preamble (one call per message,
  only the first thing, nothing added, nothing more after the call; the lines about free
  actions then a turn-ending one and about answering after everything was done removed), the
  plain preamble and closing (one action per message as the rule, with the user's examples),
  the journal and goals requests on both sides. `plain/agent/reminder-work.md` says "go
  there, then describe", so it reads as two messages.
- **Tests** (`plain-test`): `only-the-first-action-is-done`, `text-beside-a-call-is-not-shown`,
  `stops-at-a-rejection`, `one-interpreter-call-after-an-action`, `own-mistakes-are-capped`,
  `the-interpreter-view-has-no-inner-state-or-feelings`, and the answer-back and journal tests
  updated. The household mock day on `:plain` still runs with no forfeits or pauses and replays
  exactly: its scripted policy gives one call per interpreter request.
- **Marking the rest (2026-11-13, tester of the first-only approach).** So that the character is
  told reliably what was left undone, `interpreter/several-things.md` asks the interpreter, after
  its one call for the first thing (the one that must happen first in the world: getting there
  before acting there), for one further call per further thing said to be done now, with empty
  arguments; the driver doesn't carry them out and the feedback adds `plain/rest-not-done.md`.
  `rest-not-done?` is unchanged. The session keeps those undone calls without their arguments
  (`plain/without-undone-arguments`; the llm log keeps the response as given), because in a real
  play the interpreter read the words it had guessed for an undone `converse` back as the
  character's on the next message. Test: `calls-not-done-keep-no-arguments`. Results in
  `docs/plain-review/first/`.

## 17. Chain mode (experimental, 2026-11-13)

For comparing ways of handling a message with several things in it (the review's three ways),
the run option `:plain-calls` chooses how many calls of one interpreter response are carried
out: `:first` (the default, section 16) or `:chain`. Nothing else changes by default.

With `:chain`, `plain/handle-chain` carries out the calls of the one response in order through
`turn/handle-call`, each on the world the earlier ones left (the agent's tools are fetched again
before each, so a `converse` after a `walk` finds the people of the new room). It stops after
the first call that is refused (a `rejected:` or `error:` reply), is the interpreter's own
mistake, or ends the turn (adds a final); the calls after it get the tool reply `not done: an
earlier call in this reply was refused, was a mistake, or ended the turn`. The interpreter is
still never called again after the results; only when the *first* call was its own mistake is
it asked again, as in `:first`. A later own mistake just stops the chain. The character is told
every action done with its reply (`plain/feedback-chain.md`, or `plain/feedback-action.md` for
one), then `plain/chain-rest-not-done.md` when calls were left. The mode has its own guidance
(section 18): the interpreter reads `interpreter/several-things-chain.md` in place of
`several-things.md`, and the character `plain/agent/preamble-chain.md` and
`turn-closing-chain.md`.
Tests: `plain-test`'s `a-chain-carries-out-the-calls-in-order`,
`a-chain-stops-at-a-refusal-or-a-turn-ending-action`, `the-default-is-the-first-call-only`.

## 18. The interpreter's guide, and three ways with several things (2026-11-13/14)

After the first real runs (`docs/investigations/plain-interface-run-review-2026-11-13.md`) the interpreter got
a document of its own, and three ways of handling a message that holds several things were
tested by three agents with the harness (`docs/plain-harness.md`). Results and run reports:
`docs/plain-review/` (`cases/`, `first/`, `chain/`, `refuse/`, `consolidated/`).

**The interpreter's system message** is now its preamble, `interpreter/guide.md`, one of
`interpreter/several-things.md` (`:first`) or `several-things-chain.md` (`:chain`), then the
rules. The guide sorts what a character wrote into kinds and says what each means for the call:
colour, reasons and plans (no call; what takes a moment is colour); speech (a conversation when
an answer is needed, whatever verb they used; their words exactly; a topic with no words is
asked back; reported speech changes only person and tense; narration of their own doings is not
speech); going somewhere; handling a particular thing (only when a listed thing changes carrier,
container or room; a named thing is only where the view shows it and is searched for first);
spending time (one activity in one place is one thing); waiting; the rest. Other people are not
handled: taking hold of someone is for force. Without the guide the first suite passed 83%, with
it 98% (`docs/plain-review/cases/control-no-guide.md`).

**Refuse** (nothing is done when a message holds several things; the character must say one)
was not adopted: the interpreter can do it (97% of the suite), but with the character in the
loop fewer messages led to an action (73–89% against 95%), characters went back to several
things at the start of every turn, and one forfeited a turn after three refusals.

**First only** (`:plain-calls :first`, the default). The first thing is the one that must happen
first in the world. After its one call the interpreter adds a call with no arguments for each
further thing said to be done now; the driver never carries these out, and their presence is what
tells the character the rest wasn't done (`plain/rest-not-done.md`). The session keeps undone
calls without their arguments (`plain/without-undone-arguments`), since what the interpreter
wrote in them was later read back as the character's words.

**Chain** (`:plain-calls :chain`, experimental). Every call of the chain goes in the one
response, in the order the steps happen; only steps they said, none added; stop before a step
that needs what they didn't give or what only an earlier step will show; at most one turn-ending
action, last; nothing after a conversation; a once-a-turn tool once. At low reasoning effort the
interpreter sometimes planned a chain and made only its first call; medium effort removed that
in the suite at no more cost.

**Head to head** (claudeworth-small, 8 rounds each, the consolidated guidance; first-only with
the interpreter at low effort, chain at medium; `docs/plain-review/consolidated/h2h-*.md`, the
runs in `old-test-runs/plain-h2h-*` of the interpreter-guidance worktree):

| | first only | chain |
|---|---|---|
| turns / messages | 34 / 126 | 40 / 114 |
| messages per turn | 3.71 | 2.85 |
| accepted actions per turn | 3.2 | 3.1 |
| interpreter calls per accepted action | 1.15 | 0.92 |
| rejections | 9 | 19 |
| questions back | 7 | 2 |
| rest reported not done | 45 | 2 |
| forfeits, own mistakes | 0, 0 | 0, 0 |
| characters' and interpreter's cost per turn | $0.0027 | $0.0024 |

Chain does the same amount in a turn with about a quarter fewer messages. What it cost: at least 13 of
its 19 rejections were once-a-turn limits (characters asking to speak or converse again), and three
followed from one wrong call, a guiding hand on a willing man made into `take-hold`, which put
him in the baron's charge until he broke free (the guide's "other people are not handled" came
of this). Chain also wrote or carried out more that the character hadn't: of the 44 spoken lines
it made, 3 were not their words (a line composed for a purchase, a reported question with a
clause added, and a plan, "I mean to tell Fenwick ...", said aloud), against 1 of the 34 carried
out under first only (a reported question, turned into direct speech). Under first only 4 of the
7 questions back were for a topic given without words. One run of each, and the two runs diverge
after the first round, so these are indications, not measurements.

**Not decided:** which of the two becomes the default.

