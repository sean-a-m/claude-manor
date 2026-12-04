# Inner state, relations and physical status

A person's private inner state (`manor.core.inner`), relations (`manor.core.relations`) and physical status (`manor.core.physical`). Part of the [scenario authoring guide](../scenario-authoring.md).

## Inner state (`manor.core.inner`)

A person's inner state is how they are inside, which only they know: their spirits, how their
body is, what's on their mind, and anything else about them that doesn't show (a headache, an
old knee playing up). It's short keyed phrases under `[:agents id :inner]`, like aspects, with
the round each entry was set under `[:agents id :inner-at]`. Judges change it; the person only
reads it. Opt in with a scenario `:inner` entry:

```clojure
:inner {:keys {:mood "their spirits and emotions now"           ; fixed keys, each with a gloss
               :body "how their body is, as only they know it"
               :mind "what they're preoccupied with, anticipating or dreading"}
        :open 2}                                                ; open keys besides them (default 2)
```

- **Keys and values:** keys are formed as aspects' (`items/aspect-key?`), values 1–200
  characters (100 advised). The fixed keys only mean that judges are always shown every one,
  an empty one as `""`, and that they don't count against `:open`. Nothing is filled in:
  an empty entry is simply absent, and emptying any key removes it (with its `:inner-at`); an
  agent with no entries has no `:inner`. There are no meters or levels and **no automatic
  fading**: an entry stays until a judge changes it, and when it was set is only shown to the
  judges. Code checks only structure, never the wording.
- **Where it comes from:** a world-file agent or an `:init` agent spec may give `:inner` (a
  character who starts the run unsettled). `worldfile/problems` checks keys and values; the
  engine also checks the open keys against the scenario's `:inner`, and refuses `:inner` in a
  scenario without one. Starting entries count as set in the round the agent was spawned.
  Anything left out starts empty, and so do people made during a run. The exported `map.edn`
  writes the live `:inner` back to the file's agents.
- **Who sees it:** the person, under `:you :inner` in their view (only entries with a value),
  the operator (each person's panel page, `/agent/<id>`) and the judges.
  Never `people-here`, `look`, or any other agent's request. Privacy comes from where it's put,
  not from checking text.
- **What changes it:** the work judge and the nightly steward ([work-and-judges.md](work-and-judges.md),
  and [The nightly steward](work-and-judges.md#the-nightly-steward), which updates sleepers' inner state for the night that passes). Conversations do not update `:inner` (the `conversation-judge` was retired in favour of Jev-scored relations; see Relations below). The work judge sees
  everyone present's inner state and may change the judged people's (the worker, and the
  people named in `on` who are still there), never a bystander's. Its answer's `inner: [{person, key, value}]` list is checked in
  `item-judge/judgement` (given the scenario's `:inner`): the person is judged ("you may change
  the inner state only of these people: dawson, lady-ashby; not mrs-pell"), the key is
  well formed (normalised like argument names), the value fits, and nobody ends up with more
  open keys than `:open` ("Mrs Pell (mrs-pell) would have 3 keys besides mood, body (...); at
  most 2: change one they have instead, or clear one with the value \"\""). `""` clears a key;
  the last of a key counts; unchanged ones are left out. A bad answer is sent back once, as for
  the rest of the judge's answer. The judge is told, in this sense: change inner state only
  where the activity would and leave the rest; a judged person's outlook is what they believe
  about the world, and how they took what happened is judged as someone who holds those
  beliefs, not as a neutral or kindly observer would; the summary is read by everyone present, so it says only what they could see or
  hear, never anyone's inner state.
- **The event:** the changes go in operator-only `:person/inner-changed` events, one per changed
  person, emitted right after the job's `:item/work-done` (which holds no inner state) or the place's `:items/stewarded` (which holds none either):
  `{:person id :source {:job id} :changes [{:key k :from v :to v'}]}`, or `:source {:act id}` or `{:steward "1904-10-16"}` (`:to` nil when cleared). Its reducer sets `:inner` and `:inner-at` (the event's round). The person gets no
  line in their event window; the transcript reads `Lady Ashby, inside (job job-12): mood
  "pleased with Dawson's work"; body cleared.`
- **Mock runs:** `item-judge/mock-judge` leaves inner state alone. A scenario's `:mock-judge`
  may return `:inner` in its args (the dressing fixture's does). The default mock steward changes no inner state either (see
  The nightly steward).
- **What to tell agents,** in the brief or rules, in this sense (Claudeworth's `rules` has
  it): *Under `you`, `inner` says how you are inside now: your spirits, how your body is, what's
  on your mind. Nobody else can see it unless you show or say so. It changes with what you do,
  what's said to you and how you sleep. Let it colour what you do and say, as anyone's would.*
  Don't invite them to manage or improve it.

## Relations (`manor.core.relations`, `manor.judging.relations`)

A person's relations track directional numeric scores along fixed axes toward each other person,
updated by the run's decision model (`:decision-model`, `~typesafe/jev-latest`) and rendered to the
holder as belief-framed notes (`docs/archived/relations-jev-design.md`). Opt in with a scenario `:relations`
entry (independent of `:inner`; `true` or `{}` uses the setting pack's axes and tuning, or a map
overrides `:axes`, `:axis-order` and `:tuning`):

```clojure
:relations {}     ; or {:tuning {:deadzone 0.5 ...} :axes {...}}
```

- **Axes and setting packs:** `resources/relations.edn` defines the three default bipolar axes
  (`:warmth`, `:trust`, `:respect`, range `-10.0..+10.0`, default `0.0`) with five bands
  (`:very-low`, `:low`, `:neutral`, `:high`, `:very-high`), hysteresis entry/exit thresholds,
  directional asymmetry (`:trust` harder to gain `0.7` and easier to lose `1.3`), and `:tuning`
  (`:deadzone 0.45`, `:step-scale 1.6`, `:temperament {}`). A setting pack may add an optional
  `relations.edn` merged over the base (e.g. `resources/settings/qing-palace/relations.edn` adds
  unipolar `:fear`, range `0.0..10.0`, bands `:neutral`/`:low`/`:high`/`:very-high`).
- **Shape:** `[:agents id :relations]` is `{other-id {:scores {axis float} :bands {axis band-kw}}}`.
  An entry starts when a score first changes or is given at start. Pure score math (`step-score`,
  `resolve-band`, `apply-pair-scores`) applies deadzone, scale, directional asymmetry, temperament
  multipliers, clamping and hysteresis. There is no automatic overnight decay.
- **Where it comes from:** a world-file agent or `:init` spec may give starting `:relations` as
  `{other-id {axis score}}` (e.g. `{"gao-changlu" {:warmth -5 :fear 7}}`). `worldfile/problems`
  checks the shape; the engine checks targets, axis names and bounds against `(relations/config world (:relations scenario))`
  once the cast is spawned, and emits round-0 `:person/relations-changed` events with `:source {:start true}`.
  The ruleset drops starting entries for people excluded via `:leave-out`. The exported `map.edn`
  writes live scores (`{other-id {axis score}}`) back to the cast.
- **Who sees it:** the holder, as belief notes under `### Your view of others` in `## Your records`
  (`relations/prompt-section`, rendered through `resources/prompts/relations/<axis>/<band>.md` with
  `{{name}}` and `{{id}}`). Neutral axes emit nothing, and neutral/dead/away/unknown people are
  omitted. Non-neutral people appear in order: people currently in `people-here` first, then
  everyone else sorted by max `|score|` descending. Because it lives under `## Your records` (after
  `# Now:`), `:feelings-toward` is not in `agent-view` and never enters `:plain`'s `interpreter-view`.
  The operator sees the
  sticky-header `/relations` matrix, `/agent/<id>` and the scene inspector.
- **What updates it:** `judges/update-relations!` calls `models/decide!` as `"decision/relations"`
  with one batched Jev request covering all directed pairs `(perceiver, target)` (living perceivers
  only) across every configured axis, using structured `{:perceiver :target :question}` prompts from
  `resources/prompts/decisions/relations/<axis>.md`. Two triggers fire it:
  1. **After `converse`** (`engine/talk.clj`): all conversation members (capped at 4 = 12 pairs),
     with lines in order and `:heard_by` when only some members heard a line (adding
     `decisions/relations/heard-only.md`). Skipped on `:cost-limit`/`:error`.
  2. **After multi-person `scene-judge` work or immediate acts** (`engine/work.clj`,
     `engine/resolve.clj`): when a judged job or `act-on` has at least two judged people and a
     non-empty summary; the decision call runs outside the world lock.
  The nightly steward never touches relations, and bystanders/witnesses are not updated.
- **The event:** operator-only `:person/relations-changed {:person id :source src :updates {other-id
  {:scores {axis float} :bands {axis kw} :deltas {axis float}}}}`, one per changed perceiver
  (`src` is `{:conversation id}`, `{:job id}`, `{:act id}` or `{:start true}`). A failed decision
  call leaves scores unchanged and emits a `:system` `:relations/failed` event. The reducer merges
  `:scores` and `:bands` purely so replay needs no config.
- **Mock runs:** `engine/make-run` defaults `"decision/relations"` mock answers to neutral `2.0`
  (`relations-judge/mock-answers`, emitting zero events) and merges any `:mock-decide` overrides on
  top.
- **What to tell agents,** in `rules/sections/people.md` (and `plain/rules/sections/people.md`):
  *Under `Your records`, `Your view of others` says how you see the people you have strong feelings
  about: trust, warmth, respect and the like. They are your own view of them, not theirs of you,
  and nobody else knows them unless you show it.*

## Physical status (`manor.core.physical`)

People's bodies can be hindered, and people can die (docs/archived/physical-status-design.md). Every
scenario has it; nothing is set unless a world file, the operator or a judge sets it.

```clojure
;; on an agent
:physical {:movement      {:level :disabled :cause "bound hand and foot" :since 31}
           :speech        {:level :impeded  :cause "gagged with a napkin" :since 31}
           :consciousness {:level :disabled :cause "struck on the head" :since 31 :until 35}}
:impediments {:hand "a cut finger, bound in a rag"}
:status :dead :died {:round 40 :cause "..."}
```

- **Faculties and levels** (`physical/faculties`): movement, grasp and speech may be `:impeded`
  or `:disabled`; sight, hearing and consciousness only `:disabled` (unconscious). No entry is
  normal. `:cause` is a short phrase shown beside the level, never read by code; `:since` is the
  round it was set; `:until` (consciousness only) the round they come to. While unconscious,
  movement, grasp and speech count as disabled (`physical/level`, `physical/can?`) without
  their entries changing.
- **Impediments** are a subcategory of a person's aspects: keyed phrases, keys and values as
  aspects', at most 3 (`items/Impediments`), separate from the 4 aspects.
- **Death** is `:status :dead` (`manor.world/dead?`). The dead aren't active, so they drop out of
  turns, `present`, conversations, whispers, hibernation and the steward; they stay at their
  `:location`, keep what they hold, and others see them.
- **What code enforces now:** movement disabled: no `walk`, `travel` or `move`, and hibernation
  leaves them alone (routines don't move them); impeded: at most 3 walks a turn, no `travel`, no
  `move` along a route with travel above 0 (`physical/movement-reason`). Grasp disabled: no
  `take`, `give`, `put-in` or `open`; `put-down` is allowed and nothing is dropped. `take` also
  takes what's held by someone here who is dead, unconscious or grasp-disabled
  (`physical/helpless?`), even out of something they carry; the `:item/taken` then has
  `:from-person`. Unconscious: no turns, `rouse` and conversations refuse them, any occupation
  ends, and at the start of the `:until` round the engine emits `:person/came-to`, beside
  releases (they then get a turn before any routine). Death ends any occupation too. Either way
  a job in progress ends early and is judged on the time worked, as when a worker stops.
  The reasons repeat the status: "your grasp is disabled (wrists tied), so you can't open things".
- **Speech:** impeded, `say`, `whisper`, `call` and conversation lines still take text, but
  `physical/spoken` gives the words (marked `:muffled`, narrated "(only muffled noises come
  out)") only to the speaker (the operator sees every event), and the rest of the audience a
  `:person/muffled {:sound :at? :to? :conversation?}` instead (`:sound` `:speech`, `:whisper` or
  `:call`: "Crane makes muffled noises, as if trying to speak"). A muffled whisper's noise reaches
  only its target, and a muffled `call` is heard only in the room. In a conversation the
  relations evaluator sees the muffled line, not the words. Use `spoken` for any new speech
  action. Disabled: `say`, `whisper`, `call` and `converse` aren't offered (`:available?`) and
  refuse ("your speech is disabled (gagged), so you can't speak"); they can still be drawn into
  a conversation, but their speaking turns offer only `stay-silent` and `leave`, and the
  prompt says they can't speak.
- **Hearing** disabled: the perception hook keeps speech and muffled noises from them; they
  can't start a conversation, be drawn into one or be whispered to ("Hale can't hear you
  (deafened)", `physical/hearing-reason`); a named `call` doesn't interrupt them. They can
  still speak.
- **Sight** disabled: seen events pass them by unless they're the actor or it was done to them.
  Their view (and the `walk` reply) keeps only the place's id and name, what they carry, the
  exits and `last-seen`, with `:cant-see` in place of the people and things here
  (`physical/view-by-sight`, applied by `prompt/agent-view`), and they don't record anyone in
  `last-seen` as they part. `look` and `open` refuse; reasons don't list the items or people
  here. `find` is allowed and its judge gets `:sight "can't see (...): searching by touch, only
  within reach"`; `take` works for an id they name.
- **Who sees it:** everyone present who can see, beside aspects in `people-here` and `look`:
  `physical: {"movement": "disabled: bound hand and foot", "consciousness": "unconscious: struck
  on the head"}`, `impediments: {...}`, and `dead: true` for the dead (with their name,
  appearance, aspects and what they carry). The person sees their own under `:you :physical`
  and `:you :impediments`.
- **Events:** `:person/physical-changed {:person :changes [{:faculty :level :cause? :until?}]}`
  (`:level :normal` clears; knocking out ends the occupation), `:person/impediments-changed
  {:person :changes [{:key :from :to}]}` (`:to` nil removes), `:person/died {:person :cause?}`
  and `:person/came-to {:person}`, each with the person as `:actor`, seen by everyone at their
  place who can see. Build them with `manor.core.physical.changes`: `change-events` (world,
  id, `{:physical [{:faculty :level :cause :minutes}] :impediments [{:key :value}] :died cause}`,
  by) also interrupts the person if they're busy (asleep, working, hibernating), so they get a
  turn to decide whether to stop, except when the change knocks them out or kills them;
  `interrupts` does only that, for changes made by other events; `problem` checks a change.
  `:minutes` (consciousness) become `:until` through the clock (at least one round).
- **World files and `:init` agents** may start someone with `:physical` (`{:movement {:level
  :disabled :cause "..."}}`, and for consciousness optionally `:minutes` until they come to),
  `:impediments`, or `:status :dead` with an optional `:died {:cause "..."}`.
  `worldfile/problems` (and the engine, for `:init` agents) checks their shape. The exported
  `map.edn` writes the live levels and causes, impediments and deaths back.
- **The operator** sets and clears them with `manor.engine/afflict!` (and `afflict!` at the
  REPL): `{:faculty :movement :level :disabled :cause "..."}`, `{:faculty :consciousness :level
  :disabled :minutes 60}`, `{:impediment :hand :value "a cut finger"}` (`""` or no value removes),
  `{:died "a fall"}`, with an optional `:by` for whoever interrupts them (default: themselves).
- **Judges:** work and immediate `act-on` may set or clear faculties and impediments, or kill
  judged people. The steward may clear or ease living people's existing problems overnight,
  never set or worsen them. `physical/judge-view` gives each faculty's `level`, optional
  `cause`, and `set_at` from `:since`, as a short time; agent views
  keep the phrases above. `:mock-judge` and `:mock-steward` may return the same physical fields
  as their real counterparts. Neither default mock changes bodies.
- **What to tell agents:** `physical/rules`, plus guidance on `act-on` in scenarios offering it
  (as in Claudeworth's rules).
