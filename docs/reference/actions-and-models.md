# Actions and model calls

Scenario actions (kinds, effects, answers within the turn, turn modes, limits, replies and arguments, built-ins), adjudicators, decision models and judge models, and the principles for tool text. Part of the [scenario authoring guide](../scenario-authoring.md).

## `:actions`

Each action is a map. Each role's actions become that role's LLM tools. The full spec is the
docstring of `manor.actions`; `manor.actions/spec-schema` checks it (a closed map: a misspelt
key fails `manor.actions-spec-test`, which checks every action a scenario can offer).

```clojure
{:name    :dig                       ; tool name: plain keyword, [a-z0-9-], unique
 :doc     "Dig for the treasure where you are."   ; or (fn [world] text)
 :args    [:map [:depth [:int {:min 1 :max 3}]]]   ; malli schema, default [:map]
 :roles   #{:explorer}               ; or :all (every role, the default)
 :needs   :shop-clerk                ; optional: a capability the agent's position must give
 :kind    :final                     ; :final (default) | :free | :act | :converse (built in only)
 :available? (fn [world actor] bool) ; optional: leave the tool out of this model step
 :valid?  (fn [world actor args] nil-or-reason-string)
 :admission :your/task               ; optional adjudicator asked before anything happens
 :effect  (fn [world actor args] [events])         ; what a plain action does
 :run     (fn [world actor args services] {:events [...] :result r}) ; or: what it does
                                     ; through the engine's services (below)
 :react   (fn [world actor args result events] askings-or-nil)  ; optional: who answers at once
 :handoff :react                     ; optional: the call's whole point is its :react
 :ends-turn? (fn [world actor args result events] bool)          ; optional: decides per call
 :per-turn  1                        ; optional: at most this many accepted uses per turn, or
                                     ; (fn [world actor]) => n or nil (no limit)
 :limit-key :speech                  ; optional: actions with the same key share :per-turn
 :leaves-occupation? true            ; optional: accepted, it doesn't end an interrupted occupation
 :hint    "..."                      ; optional: replaces the kind's hint ("Ends your turn.")
 :reply   (fn [world actor args] data)}  ; optional: the tool result (see Replies)
```

**Which world each function gets** (hidden things, see "[Hidden things](world-files.md)" under World files): `:valid?`
is called on the actor's projection (`manor.knowledge/world-for`: the world without the hidden
things they don't know) and then on the world as it is, the first reason winning, so it must be
pure. `:reply` receives the actor's projection. `:effect`, `:run` and `:on-result` receive the
world as it is, so events never record a half-seen world; an action that finds a way for its
actor asks for the path on their projection (the ruleset's `walk` and `travel`).

**Roles and capabilities:** an agent gets an action as a tool when its `:roles` admits their role
and, if it has `:needs`, their position gives that capability (`:capabilities` in
`[:state :positions]`, see "[Positions, posts and situations](hiring-and-positions.md#positions-posts-and-situations)"). Use `:needs` for what a holder of
several positions might do: the shop's `send-up` is `:roles :all :needs :shop-clerk`, so a
butcher and a shopkeeper can both send goods up and an earl can't. Code that treats someone as something
should ask the same way, `(manor.core.positions/capable? world id :architect)`, never compare roles.
`:valid?` should still check it, for a call that reaches the action another way.

**Availability within a turn:** agent turns start with the snapshot's tools,
then refresh availability and capabilities from the live world between model steps. A free
`walk`, an enquiry's result or a completed `converse` can therefore add or remove tools for the
next call. Calls in one response still use the tools that response was offered, with current
`:valid?` checks before effects. Refreshing never resets per-turn limits, the step budget or
turn completion. Reminders name the refreshed turn-ending tools. Speaking turns keep their
separate, restricted line tools; Claudeworth's include `engage`, `accept-place` and `decline-place`
(see [Hiring](hiring-and-positions.md#hiring-making-people-arrivals-offers-and-posts)), so a bargain can be struck on the lines where it's agreed.
Tool ordering remains stable, with conditional tools last so the unconditional prefix stays
cacheable; a change in availability still changes the conditional tail.

**Kinds:** `:kind` says only whether a call ends the turn and how it is shown to the model.

| Kind | Ends turn? | What happens |
|---|---|---|
| `:final` (default) | yes | the agent's action for the round, applied at once |
| `:free` | no | applied at once; notes, looking, enquiries whose result goes back to the agent |
| `:act` | yes | a real-world bridge with side effects: a pending request, run after operator approval at the next round start; needs `:bridge` |
| `:converse` | no | the built-in `converse` only: the engine runs a conversation within the turn (see [Conversations](turns-and-conversations.md#conversations-manorcoreconversation)) |

Whatever the kind, an action may call out (`:run` or the shorthand), have others answer it
(`:react`) or decide per call whether it ends the turn (`:ends-turn?`).

**What a call does: `:effect` or `:run`.** A plain action has an `:effect`, a pure function
returning events. An action that needs the engine's I/O within the turn (a bridge, an
adjudicator, the decision model, the scene judge) has a `:run` instead:
`(fn [world actor args services] {:events [...] :result r})`. The engine emits the returned
`:events` (actor filled in) and the result goes to `:reply` (or back as JSON). `services`:

- `(bridge bridge-id args)`: the bridge's data; the call is recorded operator-only.
- `(adjudicate task-id args)`: the registered adjudicator's checked verdict (see "Adjudicators" below).
- `(decide who state questions ctx)`: the run's decision model's checked `:answers` (see
  "Decision models").
- `(recent)`: the caller's own last ten narrated lines (`recent/lines`), for a judge that reads
  what they mean (the invitation judge); `(events)`: the run's events so far, each read through
  `manor.recent` by its own visibility.
- `(world)`: the live world, for a `:run` that checks again after a model call.
- `(judge-job job work outcome-events-fn)`: the scene judge judges the job and applies its
  outcome, `(outcome-events-fn world judged)`, at once; returns `{:verdict :failure :job :work
  :events}` (the work judge's `act-on`; see "[Immediate acts](work-and-judges.md#immediate-acts-act-on)").

Every service checks the run's cost cap first and throws on failure. A `:run` must not mutate
anything or do I/O itself. Its calls are made outside the world's lock, so the world may have
changed when they return: build the events on `(world)` and check again whatever they rely on
(the ruleset's `walk` checks that the walker is still where they set off from, on the same path).
Services may emit their own records while it runs; its `:agent/moved` events wake hibernators as
any action's do. A thrown exception is a failed enquiry: an operator-only `:adjudication/failed`
event and the reply `error: The enquiry failed; try again later.` (or the adjudicator's
`:failure-reply`), with no events. An action may keep an `:effect` beside its `:run` for a plain
outcome its `:run` gives when it needs no service (`walk` and `travel` do, for a move nobody is
asked about). `manor.features.hiring/recommend!` is a longer example: generate a record, write a
public appearance from visible fields, polish privately, and obtain a private sampled reputation.

```clojure
{:name :consult-almanac
 :kind :free :hint a/query-hint
 :doc "Ask the almanac what the season holds."
 :run (fn [world actor _ {:keys [bridge adjudicate]}]
        (let [raw (bridge :almanac/season {:date (get-in world [:state :date])})
              verdict (adjudicate :almanac/summarise {:raw raw})]
          {:result (:summary verdict)
           :events [{:type :almanac/consulted :visible-to #{actor}}]}))
 :reply (fn [_ _ _ {:keys [result]}] result)}
```

**The shorthand: `:bridge` or `:adjudicate`.** A `:free` action that calls one bridge or one
adjudicator needs no `:run`:

```clojure
{:name :check-forecast
 :kind :free :hint a/query-hint
 :doc "Check the weather forecast for the next three days."
 :bridge      :open-meteo/daily                        ; key in :bridges, or
 ;; :adjudicate :your/task                             ; key in :adjudicators
 :bridge-args (fn [world actor args] bridge-args)      ; default: the action args
 :on-result   (fn [world actor args result] [events])} ; optional, on the world after the call
```

The engine makes the call (a bridge's as a `:bridge/called` event the caller sees, its cost
counted), then emits the `:on-result` events. A failed adjudication replies its `:failure-reply`
or `error: The enquiry failed; try again later.`; a failed bridge replies its error. An action
has at most one way of calling out: `:run`, `:bridge` or `:adjudicate`. An `:act` uses `:bridge`,
`:bridge-args` and `:on-result` too, once the operator approves: `:valid?` runs when the request
is made, not when it is executed, and `:on-result` events should set `:actor` explicitly.

Give a free action that returns information it calls out for `:hint a/query-hint` (the
`docs/hints/query.md` hint text), so the model knows it gets an answer and its turn goes on.
The hint is only text: the kind stays `:free`.

**Answers within the turn (`:react`, `manor.engine.ask`):** any action may name people who
answer it at once, within the caller's turn, once it has succeeded.
`:react (fn [world actor args result events])` returns askings, one per person, in the order
they answer, or nil for nobody; `events` are the run's events from the call's start. Each asking:
`:of` (their id), `:actions` (their answer tools, each `:final`, with ordinary `:valid?` and
`:effect`; they also get `note`), `:closing` (the end of their request: what is asked and how to
answer), `:unanswered` (events recorded when they give no answer in 3 calls, the cost limit is
reached or the call fails; a failed call also asks the run to pause) and `:mock` (the mock's
answer, or a function of the mock's ctx). Each answer is a short model call by the person asked,
with their usual request and only those tools; a human seat answers from the panel. Answers are
logged with `:asked {:by :action}` and shown so in the transcript; in mock runs the answer's
context has `:asked {:by :action :mock}` and goes to the scenario's `:mock-asked`, else the
asking's `:mock`; a policy handed in as `:llm-impl` must answer it itself. `:react` is asked again
about the events those answers made, until it names nobody, so it names people only for the
events that call for them. The answers come before the call's `:reply` is made, so the reply can
say what they did (its `outcome`'s `:events` include theirs).

An asking may carry `:turn {:begun? (fn [events]) :actions [...]}`: once `begun?` is true of the
events since it was put, the person's answer becomes a turn of their own (`:reaction-turn`, below)
whose tools are `:actions` and their ordinary ones (no conversation and no `:handoff` action).
`ask-along` (Custody and following) asks with plain answers; the ruleset's `walk` and `travel`
ask a stopper with a `:turn` (see "[Locations](locations.md#locations-manorcorespace)").

**`:handoff :react`:** give it to an action whose whole point is others' answers (`ask-along`).
A turn mode that runs no `:react` answers doesn't offer it at all. An action whose `:react` is
incidental (a walk that may meet a stopper) leaves it out: it is offered everywhere, and where
the mode runs no answers nobody is asked. `:handoff` takes only `:react`, and only with a `:react`.

**`:ends-turn?`:** without it, `:kind` decides (`:final` and `:act` end the turn). With it,
`(fn [world actor args result events])` decides for each call, after the call ran and everyone
its `:react` named has answered (`events` from the call's start). A call that ends the turn this
way was applied when made, so the turn isn't forfeited and no reminder is sent; an interrupted
occupation ends as with any turn-ending action. Give such an action `:kind :final`, so its tool's
hint and the reminders name it among the turn-ending tools (the ruleset's `travel`, which ends
the turn unless it was stopped before its leg). An action that ends the turn only in a rare case
may stay `:free` with a `:hint` that says so: `put-down` ends it only when it lets go of a person.

**Turn modes:** every model or human turn runs in one of four modes, data in
`manor.engine.turn/modes`. A mode fixes its step limit, which handoffs (a conversation, others'
answers) may run within it, and its occupation policy:

| Mode | Is | Model calls | Runs within it | Interrupted occupation |
|---|---|---|---|---|
| `:turn` | an agent's own turn | the run's `:max-steps` | `converse`, `:react` answers | `:end-on-action` |
| `:speaking` | one line in a conversation | 10 | `:react` answers | `:preserve` |
| `:answer` | an answer to an asking | 3 | nothing | `:preserve` |
| `:reaction-turn` | an answer to an asking with a `:turn` | the run's `:max-steps` | nothing | `:end-on-final` |

The policies (`manor.engine.resolve/apply-occupation-policy!`): `:end-on-action`, any accepted
action ends an interrupted occupation, and a turn that ends with no accepted turn-ending action
resumes it; `:end-on-final`, only the turn-ending action ends it, and a forfeit resumes it;
`:preserve`, nothing touches it. `carry-on` and actions with `:leaves-occupation? true` never end
it (their own effect resumes it, or they have nothing to do with it).

**Limits:** `:per-turn` and `:max-steps` are the only ones. `:per-turn n` caps how often an
action is used in one turn; it suits non-final actions (a turn has only one turn-ending action
anyway). Only accepted uses count: a call rejected by `:valid?` or with bad arguments leaves the
limit untouched, and a failed enquiry that replies an adjudicator's `:failure-reply` counts as
used. Actions with the same `:limit-key` (by default each action's own `:name`) share one count.
Once it's spent, a further call gets `rejected: you can use say or whisper only once per turn;
take your turn-ending action now, and use them again next turn`. The tool description ends with
"Once per turn." or "At most n times per turn."; say in the `:doc` which other actions share the
limit. The count is turn state, not world state, so it leaves no events and replay is unaffected.
A `:per-turn` function of the world and actor gives a limit that depends on who is acting now
(Claudeworth's `walk` uses `physical/walks-per-turn`: 3 with movement impeded, else none); it
isn't told in the tool description, so say it in the rules.

Every model call in a turn counts towards its mode's step limit (`:max-steps`, default 40, for
an agent's own turn): every call, and retries after an error or rejection. A turn with no
turn-ending action by then is forfeited. To avoid that, the engine reminds an agent with no
turn-ending action yet, after its second call and again before its last, naming the turn-ending
actions it has.

### Adjudicators

An action reaches an adjudicator through the `:adjudicate :your/task` shorthand, a `:run`'s
`adjudicate` service or `:admission :your/task`. Register its adapter in the scenario:

```clojure
:adjudicators
{:your/task
 {:request (fn [world actor args events] {:messages [...] :tools [...] :ctx {...}})
  :check   (fn [response] {:verdict checked-data :replies [...]}) ; or {:error reason :replies [...]}
  :mock    (fn [ctx] {:tool :answer :args {...}})
  :writer? true}}                                                  ; optional: a character writer (below)
```

These are narrow engine-run LLM calls, not characters and not real-world bridges. `events` is the
run's event log, for an adjudicator that reads history (the finder); most ignore it. Build only the
context needed for that judgement; never dump the world or unrelated private state. `:ctx` is local mock context, not a model message.
The engine adds `:role :adjudicator`, `:task` and `:step` (attempt 0–3) to that context.
A request may return its own `:check` closure (overriding the adapter's checker) to check
against its narrow scene. It may instead return `{:result checked-data}` for a deterministic
answer: no model call is made, and that result is the verdict. With `:items`
enabled the engine registers `item-find/adjudicators` automatically; scenario adapters override
entries with the same key.

## Decision models

A decision model (run option `:decision-model`, CLI `--decision-model`, default
`~typesafe/jev-latest`) answers typed, closed questions about a state instead of writing text:
cheaper and faster than a judge, for questions with a limited number of answers, and able to
feed a judge what it found. Every run has one: it is required. It is always reached through
OpenRouter, `:pi` runs included, so a real run needs `MANOR_OPENROUTER_API_KEY` once something
decides (the client is made on the first call, so a run that never decides needs no key); a
`:mock` run uses the free mock below. The ruleset's `walk` asks one when someone where the walker
is, on the way or where they are going might stop them (see "[Locations](locations.md#locations-manorcorespace)"; `docs/archived/traversal-design.md`). An action's `:run` asks
through its `services`' `decide`.
Code asks with `(manor.engine.models/decide! run who state questions ctx)`:

- `state` is a string, a map (named fields preferred) or a vector.
- `questions` maps an id to `{:type :noul|:choice|:score :instructions "..." :criteria ...}`: a
  `:noul` is yes or no, its optional `:criteria` exactly `{:true "..." :false "..."}`; a `:choice`
  maps each option to a description; a `:score`'s criteria are a vector of levels, lowest first.
- The answer is `{:answers {id answer}}`: `{:type :noul :noul p}` (p the probability of yes),
  `{:type :choice :choice :option :probabilities {...} :confidence c}` or
  `{:type :score :score x :legend {...} :probabilities {...} :confidence c}`. Every question has
  an answer of its own type, or the call throws: a missing answer is never filled with a default.
  So does a call on a run whose `:decision-model` was set to nil; the caller decides what a
  failure means.
- `who` names the caller in the llm log and the run's usage (say `"decision/traversal"`), and
  `ctx` is for the mock only. In a mock run the scenario's `:mock-decide`, `(fn [request] answers)`
  with the request's `:ctx`, answers what it knows; every other question gets no (0.0), the first
  option or the lowest level (`manor.io.decisions/default-answer`).
- Questions and their instructions are model-facing text: keep them in templates under
  `resources/prompts/decisions/` (catalogued in `docs/prompts.md`), not in code.

## Judge models

The engine uses `:judge-model` (falling back to `:model`), with the run's reasoning, token and
tool-choice options. An adjudicator marked `:writer? true` writes people rather than judging
(hiring's `:people/appearance` and `:people/polish`) and uses the run's `:model` instead, so
writing people doesn't inherit a judge's model. A checked call allows four total attempts (`engine.judges/max-attempts`):
the initial answer plus up to three corrections, each retaining the prior answers and the checker's
replies. Success stops immediately; exceptions and the existing budget checks can stop it sooner.
`manor.adjudication/answer` implements first-tool-call selection and replies; domain code
supplies the tool name and raw-argument checker. The work judge uses the same runner/parser,
but keeps its own prompts and domain checks (round-start work and immediate `act-on`), as does the
conversation judge (see [Inner state](people-state.md#inner-state-manorcoreinner)).

Only a checked `:verdict` (or the request's direct result) reaches the shorthand's `:on-result`,
the `adjudicate` service's caller and the tool reply. Record everything that must persist as
events; replay never calls the model. A valid negative answer is a verdict too.
Repeated invalid output or provider failure gives no verdict: the caller gets a neutral error,
and an operator-only `:adjudication/failed` event records the task/caller/reason. There is no
arbitrary model-to-world patch. An adapter may set `:failure-reply` to neutral in-world text
instead of the default enquiry error. An invocation returning this neutral reply counts as an
accepted use for `:per-turn`.

Every returned model response and its usage are logged under `adjudicator/<namespace>/<task-name>` and
count toward the normal run cost cap. One action call is one use for `:per-turn` even if the
adjudicator needs a correction. In mock runs the registered `:mock` handles these calls,
separately from character `:mock-policy`; supply a responder for every task used offline.

### Replies and arguments

**Replies.** Without a `:reply`, an accepted call replies its result as JSON when it has one
(a `:run` or the shorthand), else `"ok"` for one that doesn't end the turn and `"done"` for one
that does; an `:act` replies that it waits for the operator. `:reply` has one signature per form:

- a plain `:effect` action: `(fn [world actor args] data)`;
- an action with `:run`, `:react` or the shorthand: `(fn [world actor args outcome] data)`, where
  `outcome` is `{:result r :events [...]}`: the stamped events emitted since the call began (for
  the shorthand, its `:on-result` events; with `:react`, the answers' events too).

`world` is the world after the call, as the actor knows it, so a reply can report what changed
(an allocated item id) or simply show something (`look`) without exposing internal odds. A string
is sent as is, anything else as JSON. The reply goes only to the caller and is kept in the llm
log; it isn't an event, so anything that must be remembered or replayed belongs in the events.

Refusals and errors:

- `rejected: <reason>`: the call was refused and nothing happened: a `:valid?` reason, an
  `:admission` that didn't allow it, a spent `:per-turn` limit, a tool not offered in this turn.
- `error: ...`: only for malformed arguments (`invalid arguments: ...`), an unknown tool, and a
  failed enquiry (`error: The enquiry failed; try again later.`, unless the adjudicator has a
  `:failure-reply`).

**Arguments:**
- Use plain malli types that convert to JSON Schema: `:string`, `:int`, `:double`, `:boolean`,
  `[:enum "a" "b"]`, `[:vector :string]`, nested `[:map ...]`, `{:optional true}` entries, and
  `{:min :max}` properties. Avoid arbitrary predicate functions; they don't convert to JSON Schema.
- Prefer string enums and string ids. JSON has no keywords.
- Models often send `snake_case` or `camelCase` keys. The decoder normalizes them to kebab-case and
  silently drops keys the schema doesn't declare. On a validation failure, the model is told the
  error, the expected parameter names, and any ignored keys.
- A string or collection outside its `:min`/`:max` gets a reason that says how to fix it: `text is
  1043 characters; the limit is 1000 - shorten it by at least 43`. To leave slack, set
  `:advised-max` below `:max`, state the advised limit in the `:doc`, and oversize values are
  advised down to it: `say` is `[:string {:min 1 :max 1500 :advised-max 1000}]`. A string with
  an `:advised-max` has no `maxLength` in the tool schema, so the `:doc`'s number is the only one
  the model sees; `:max` is still enforced.
- Keep each `:doc` short and concrete. Say what `give-*` and `want-*` style fields mean.

**Validation:**
- `:valid?` returns `nil` (allowed) or a human-readable reason. The reason is shown to the model,
  which can retry within its step budget, so make it actionable:
  `"you must be at Fields (fields) to plant"`, not `"invalid"`.
- Check everything the effect relies on: holdings, location, existence of the target, and that the
  target is still active.
- Gate by location in `:valid?` (discoverable: the model learns where to go). Use `:available?`
  only when a tool truly makes no sense (e.g. `move` while travelling).

**Effects:**
- Pure: read the world, return a vector of events. Never mutate anything or do I/O.
- `:actor` is filled in automatically if you omit it.
- Randomness: `(manor.rng/roll world [(:round world) actor :purpose] n)` gives an int in `[0, n)`
  determined by the run seed and the key. **Record the outcome in the event data** (e.g.
  `{:yield 15}`). Reducers must never roll.
- Effects may return engine events too: `(manor.core.spawn/spawn-events scenario world spec)`,
  `{:type :agent/retired :data {:id .. :reason ..} :visible-to :all}`,
  `{:type :run/pause-requested :data {:reason ".."} :visible-to :operator}`.
- Ids for new things should be deterministic, e.g. `(str "offer-" (inc (:seq world)))`.

**Built-in actions** (merged before yours; define one with the same `:name` to override it):

| Action | Roles | Kind | Behaviour |
|---|---|---|---|
| `pass` | all | final | does nothing |
| `carry-on` | all | final | only offered to an interrupted agent: keep the occupation and ignore the interruption |
| `note` | all | free | private note, shown to the agent every round (last 15) with the date and time it was written ("Saturday 15 October at 21:30"); told 400 characters, accepts 500 |
| `set-goals` | all | free | replaces the agent's private `:goals` (at most 10, each told 200 characters, accepts 300; empty clears), shown only to them under `### Your goals` with when they last reviewed it and, after each goal, when it was first set (`:goals-since`, by the goal's text: one kept word for word keeps its date, a reworded one counts as new); once per turn. Every `:goals-every` rounds (default 16; 0 = never) and until they first set some, their turn closing asks them to review the list (`manor.core.goals`). A world file or spawn spec may give starting `:goals` (at most 10, each at most 300 characters), counted as reviewed in the round they're spawned; the exported `map.edn` writes the live ones back. Put a character's standing aims there rather than in their situation, persona or circumstances. Drop it with `:exclude-actions [:set-goals]` |
| `journal` | all | free | adds an entry of at most 2 lines (each told 200 characters, accepts 300; none if nothing was notable) to the agent's private `:journal`, shown only to them under `### Your journal`, every entry, oldest first, with the date and time it was written; entries can't be changed. An entry falls due at each of the run's `:journal-at` times (default `["12:00" "21:00"]`; `[]` = no journal and no tool): from then their turn closing asks for one covering the time since their last, until they call it. Nobody is asked while asleep or busy, so the evening's entry is written before bed or on waking, and it covers everything since the last one. The tool is always listed (so the tool list stays the same for the cache) and refused when no entry is due (`manor.core.journal`). Drop it with `:exclude-actions [:journal]` |
| `say` | all | free | heard by everyone in the same place (everyone, without locations); told 1000 characters, accepts 1500; once per turn, shared with `whisper` (`:limit-key :speech`) |
| `whisper` | all | free | private to one agent; requires being together if both have locations; same limits, and shares `say`'s once per turn |
| `converse` | all | converse (free) | draws up to 3 people here into a conversation within the turn (see [Conversations](turns-and-conversations.md#conversations-manorcoreconversation)); once per turn and per round |
| `move` | all | final | follow a route (see [Locations](locations.md#locations-manorcorespace)); only offered when the agent has a location |
| `look`, `take`, `put-down`, `give` | all | free | only when the scenario has `:items` (see [Items](items.md#items-manorcoreitems)) |
| `spend-time`, `work-on` (alias) | all | final | only when the scenario has `:items` (see [Items](items.md#items-manorcoreitems)) |

Override a built-in by defining an action with the same `:name`, or leave it out with
`:exclude-actions #{:move :whisper}`. Exclusion applies to scenario actions too, so a world
reusing a larger scenario can omit tools that make no sense there.

No action speaks for the world from outside it: there is no tool for reaching a game master, no
announcement to characters, and no character-facing tool that changes the map or the cast.
Those are operator commands.

## One home per fact

Every fact about the world (places, distances, opening hours, bedrooms, names, the setting) should
live in exactly one place, and everything agents read should be derived from it. With a world
file, that place is the world file: if the abbey moved farther away, editing its route should be
enough. So:

- Put the setting and each role's flavour in the world file too, read them into `:state` at
  `:init`, and build the brief with a function (see [`:roles`](scenario-map.md#roles)). Keep the rules of play in code,
  with their numbers taken from the world and the actions.
- Show places, journeys and opening hours in `:observe`, computed from the map
  (`space/distance`, `space/area`, the locations' own keys), rather than in briefs.
- Build `:valid?` reasons from the current world: look names up (`(:name (space/location world
  id))`), list ids that would work, and never write a place name into a reason.

Mock policies and their tests are exempt: they're scripts for one particular world.

## Tool descriptions are mechanics

A tool's `:doc` should be true for every role that has it and on any map: say how it works, not
where things are. No place names, area names, role names or distances. Point at the view
instead: "Walk to any place listed under `walkable` in your view", "`journeys` in your view shows
how long each takes". The engine appends the kind hint ("Ends your turn." or "Free: does not end
your turn.").
