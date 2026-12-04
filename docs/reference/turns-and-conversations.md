# Turns, occupation and conversations

Occupation (sleep and long activities), hibernation, conversations, turn order, operator commands and pausing. Part of the [scenario authoring guide](../scenario-authoring.md).

## Occupation: sleep and other long activities

An agent can be busy until a round. Like a traveller, they skip their turns (no model calls)
and are freed at the start of that round. This makes nights and long activities cheap.

```clojure
:effect (fn [world actor {:keys [until]}]
          [(manor.core.occupation/occupy world actor "asleep" (clock/round-at (:clock world) (:round world) until))])
```

- `(occupation/occupy world id activity until)` is an `:agent/occupied` event, visible to everyone present.
  Its `:busy` keeps `:activity :until :asleep? :hibernating? :job` from the event data (`spend-time`
  adds the `:job`; see [Items](items.md#items-manorcoreitems)). For sleep, pass `{:asleep? true}` as a fifth argument:
  `(occupation/asleep? world id)` is then true until they're roused, and nobody can draw them into a
  conversation. The activity text alone ("asleep") means nothing to the engine.
  Write `activity` to read after "is": "asleep", "reading in the library". The agent's next turn
  is in round `until`.
- `(occupation/free world id by)` frees someone early (e.g. a `rouse` action). `by` is named in the
  narration and also sees the event.
- `(occupation/interrupt world id by)` is the event a `rouse` action returns: it marks the occupation
  interrupted (`:interrupted-by`), visible to everyone present plus `by`. The agent gets a turn
  this round if they have not acted yet (with default schedules), even though busy. In that turn, the built-in `carry-on` returns `(occupation/resume world id)`,
  which keeps the occupation and its original deadline; any other accepted action frees them first
  (the engine does this, so each action needs no rule of its own). A rejected or undecodable call
  does not free them; a forfeit or a failed turn calls `(occupation/resume world id)`, so the occupation
  still ends at its own time.
- An agent can't be interrupted twice: a `rouse` should refuse when `(:interrupted-by (w/busy world
  who))` is set (Claudeworth's and hamlet's do). The interrupted agent's view has `[:you :busy]`
  with the activity, when it ends, and who interrupted them.
- `(manor.world/busy world id)` is `{:activity .. :until ..}` or nil. Occupied agents still
  count as present, so they see what happens in the room, in their window when they wake.

## Hibernation: agents nobody needs

An agent nobody is near (the village architect on a day without clients) can be left out of play
with no end time, and woken when someone comes near. Set `:hibernate` to
`(fn [world agent-id] {:activity "at his drawing board" :location "architects-office"} or nil)`.
At the start of every round, after travellers arrive and occupations end, the engine asks it about
each agent who is free or already hibernating, except anyone whose own occupation just ended:
they get one turn before returning to their routine next round. That turn is given only once:
an occupation an agent starts while `:hibernate` would already put them out of play (nobody near)
is marked `:started-alone? true` on its `:agent/occupied` event and in `w/busy`, and when it ends
the agent goes straight back to their routine. Without this, a woken agent who starts one short
occupation after another stays in play all day with nobody near.

- not nil, for an agent who is free: the engine moves them to `:location` (optional; an
  `:agent/moved` that people at both ends see) and occupies them with `(occupation/hibernate world id
  activity)`: an `:agent/occupied` event with `:hibernating? true` and no `:until`. They skip their
  turns like anyone busy, and people present see what they're doing.
- not nil, for an agent already hibernating: if the activity or the location differs, they're moved
  and occupied again (the day goes on: the office in the morning, home in the evening); otherwise
  nothing happens.
- nil, for an agent who is hibernating: `(occupation/free world id)`. They act this round.

Agents busy on their own account (`sleep`, `spend-time`), travellers, human seats, interrupted
agents, and anyone whose movement is disabled or who is unconscious (see [Physical status](people-state.md#physical-status-manorcorephysical)) are
left alone. `rouse` works on a hibernating agent as on anyone busy; the agent's view and
the narration leave out the end time. `(occupation/hibernating? world id)` tells you whether someone is
hibernating. Agents are decided one at a time, each on the world as the previous one left it.

After an action emits `:agent/moved`, the engine also checks `(occupation/wakings hibernate-fn world)`:
uninterrupted hibernators whose function now returns nil are freed immediately. Nobody is put
out of play mid-round. A customer can therefore walk in and talk to a clerk at once.

Decide in the function who counts as company, and don't count other hibernating agents, or two
idle agents keep each other awake. Claudeworth also doesn't count anyone exactly where their own
routine puts them, so two people who share a workplace (a publican and his barmaid) don't keep
each other in play. Keep it narrow (Claudeworth counts the agent's place and the
place their routine puts them, not the whole village), or one visitor wakes everyone in the area. Placing the agent where they'd be (their office in office hours)
matters: someone woken in the wrong place doesn't know why they were woken. Moving an agent between
areas skips the journey, so only do it when nobody is there to see (Claudeworth checks both areas).
Waking usually means someone has come near, but it may also come from the agent's own plans: a
visit keeps an invited guest in play all that day (Claudeworth's guard, see [Visits](visits-and-contacts.md#visits-manorfeaturesvisits)), with a private
reminder of the engagement. The wake narration names nobody either way; keep that in mind for
scenarios where it matters.

## Conversations (`manor.core.conversation`)

Every scenario has the built-in `converse {with?, text}`, so back-and-forth talk doesn't take a
round per answer. It's free: the conversation runs inside the initiator's turn, who then carries
on with it. It uses nobody else's turn either.

- **Who:** up to 3 others in the initiator's place (`with`, a list of ids; a single id string is
  accepted), or, with `with` left out, everyone here who can talk, if that's at most 3. Not
  people asleep (`occupation/asleep?`), hibernating, travelling or elsewhere. Someone
  busy but awake can talk, and the conversation doesn't touch their occupation: no interrupt, and
  their work ends when it was going to. An interrupted member stays interrupted and decides on
  their own turn. `manor.core.conversation/check` gives the reasons.
- **Order:** the initiator opens with `text`, then everyone speaks in turn, the initiator first
  (then `with`'s order, or spawn order), for up to 2 passes, then the initiator has a last word.
  Each speaking turn is one short model call (at most 3 with retries) with its own prompt (the
  agent's usual view, notes and recent events, plus who is in the conversation and where it has
  got to) and its own tools: members get `reply {text}`, `stay-silent` and `leave`; the
  initiator gets `reply` and `end-conversation`; everyone also has `note`. Someone whose speech
  is disabled has no `reply`, and a gagged member's line is muffled for the others (see [Physical status](people-state.md#physical-status-manorcorephysical)).
  Nobody deaf can start or join one. A speaking turn that
  answers with plain text and no tool call has the text taken as its `reply`, if it has one (normal turns are
  nudged to call a tool instead). These tools exist only
  in speaking turns and can't be overridden. Lines are told 400 characters and accept 1500.
  The prompt also says that a line agrees to things but doesn't do them: nothing is handed over,
  made, mended or moved by talking, only by someone acting (and, in a world with items, that what
  you hold is under `carrying`, and that something you carry is handed over with `give` on your line).
- **`give` on a line:** in every world with items, a speaker who carries something is also offered
  the run's `give`, limited to the conversation's members, before the scenario's extra tools. It's
  free, so the line still ends with a speaking tool. A scenario's own `:give` among its extra
  tools is dropped.
- **Extra tools:** optional `:speaking-actions (fn [world speaker conv] actions)` adds tools after
  the speaking tools and `note`; `conv` has `:id`, `:initiator` and `:members`. The scenario decides
  who gets them. The engine keeps only those that don't end the turn and that a `:speaking` turn
  offers (no `converse`; a `:handoff :react` action such as `ask-along` is allowed), applies their
  `:available?` checks, and drops names reserved for the speaking tools or `note`. Normal argument
  decoding and `:valid?` still apply. Turn-ending actions (including `buy`) aren't offered.
  To offer one of the scenario's own actions on a line, build the hook from the scenario's
  `:actions` (as `ruleset/scenario` does, last), so the line's spec is the turn's.
  A speaking turn may use each tool that calls out (`:run` or the shorthand) once (it gets
  `:per-turn 1` unless it has a limit of its own), within the `:speaking` mode's 10 model calls:
  a keeper of a delivering shop can quote and send goods up on one line, and a clerk can
  recommend someone and quote on one. Usage and appraisal cost are recorded normally; nothing on
  a line touches an occupation (the `:preserve` policy).
  Each speaking turn has fresh limits, separate from the speaker's own turn. Its prompt names
  the extra tools actually offered: use them first if needed, then finish with a speaking tool.
  Speakers without extras keep their usual prompt.
- **Ending:** the initiator ends it, everyone else leaves, nobody else speaks in a pass, the
  passes and the last word are done, the run reaches `:max-cost` (checked between speaking turns), or
  a call fails (the run is asked to pause). It never carries over into another round.
- **Events,** each with `:conversation` (the id, `"conv-<n>"`) in its data and visible to everyone
  present: `:conversation/started {:members :at}`, each line an ordinary `:agent/said`, then
  `:conversation/silent`, `:conversation/left` and `:conversation/ended {:reason}`. Bystanders hear
  every line. The started event records the round in the initiator's `:conversed-round`, which
  limits them to one conversation a round. Nothing else is world state.
- The initiator's tool reply says how it ended and narrates every event visible to them between
  its start and end: lines, silences, departures, and extra-tool effects such as offers (with quote
  ids) and refusals. Start/end markers, usage and system events are omitted; private events stay
  private. Extra-tool events need no `:conversation` tag. Speaking turns are
  logged in the llm log with `:conversation {:id :pass}` (`:pass :last-word` for the last word),
  which the transcript shows next to the agent.
- **Judged afterwards** in a scenario with inner state: once it has ended (and wasn't cut
  short), the conversation judge may change its members' inner state, before the initiator's
  summary is returned. Nobody is told. See [Inner state](people-state.md#inner-state-manorcoreinner).
- **Human seats** take part like anyone else. A human's speaking turn waits for panel input
  (`act!`) with the same tools, its form headed by which line it is, who else is in it and what
  they've heard of it so far; it has no call limit and ends only with a speaking tool. A human
  initiator's `converse` runs inside their own turn, which carries on when it ends. A model's
  conversation that draws a human in waits at each of their lines, as a human turn does.
- Leave it out with `:exclude-actions #{:converse}`.

## Turn order: `:schedule`

Turns are sequential: one agent at a time on the run's single thread, each seeing the previous
agents' results.

- `:round-robin` (default): every active agent in spawn order.
- `(fn [world] [id ...])`: a flat, ordered vector of agent ids (empty for no turns). Use
  `(manor.world/active-agents world)`. Inactive, travelling, unconscious and occupied agents are
  skipped when their turn comes.

Whether an agent is due (not travelling or unconscious, and free or interrupted) is checked when
their turn comes, not at round start. After the round-robin, one trailing pass gives a turn in
spawn order to agents now due who have not acted this round. Its candidates are fixed before the
pass: someone woken during it waits until next round. Custom schedule functions keep control of
the order and get no trailing pass.

## Operator commands

What someone outside the simulation may do to a run between rounds is one list of commands,
`manor.engine.commands`: each is data, `{:name :doc :args :problem? :events}`, like an action with
no actor and no role. `(engine/command! run :name args)` runs one on the run's executor; `args`
are decoded and checked as an action's are (`actions/decode-args`), and a refusal (bad arguments,
`:problem`'s reason, or an `ex-info` thrown by `:events`) comes back with its reason and changes
nothing. Their events are marked `:actor "operator"`. The built-in ones change people (`spawn`,
refused at `:limits :max-agents`; `retire`, `update-agent`, `place`, `change-post`, `afflict`), the
calendar, the map (`add-location`, `open-route`, `close-route`), places (`review-place`) and bridge
requests (`approve`, `deny`). A scenario's `:commands` is a vector of specs of the same shape,
replacing a built-in of the same name (visits: `schedule-visit`, `cancel-visit`).
`engine/commands` lists them and `engine/command-tools` gives them as tools, for a model acting as
operator one day (roadmap B37): it would use these commands from outside the world, never a seat.

## Pausing

- `:pause-when`: checked after each round. A non-nil reason pauses auto mode. Use it for end
  conditions.

A scenario never programs a game master: no trigger calls one, and no world-file text tells one
what to do. Something that should happen on its own is a system, a judge or a decision model;
something a person decides from outside the world is an operator command.
