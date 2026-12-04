# World files

EDN world files (`manor.core.worldfile`): their keys, sub-file directories, hidden things, checks and loading. Part of the [scenario authoring guide](../scenario-authoring.md).

## World files (`manor.core.worldfile`)

A scenario can keep its starting world in an EDN file instead of code: locations, routes, the
clock, starting agents, and any sections of its own. Put it under `resources/worlds/` and load it
in `:init`:

```clojure
:init (fn [opts]
        (assoc (manor.core.worldfile/load-world (or (:world-file opts) "worlds/my-world.edn"))
               :state {...}))
```

```clojure
{:meta {:name "Hamlet" :start "1904-10-15T21:00" :minutes-per-round 30}   ; :start is optional
 :locations [{:id "hall" :name "Hall" :desc "A small hall."
              :detail "Coats on pegs and a worn rug."  ; optional, shown only by look (see Items)
              :aspects {:cleanliness "muddy"}         ; optional (see Locations)
              :connects-to ["bedroom" "porch"]      ; next door (:travel 0); either side is enough
              :lodging true                         ; optional, ruleset worlds: anyone may sleep here (see Positions, posts and situations)
              :domain :house :kind :hall}           ; other keys are kept on the location
             ...]
 :routes [["porch" "green" 1]]                     ; journeys, as in :space
 :agents [{:name "Ada" :role :resident :location "hall"
           :aspects {:hands "inky"}                 ; optional (see People's aspects)
           :inner {:mind "the unanswered letter"}   ; optional (see Inner state)
           :goals ["Get the lease signed by Lady Day."]   ; optional: starting goals (see set-goals)
           :relations {"cal" [{:feeling "wary" :because "Cal read your letters"}]}  ; optional (see Relations)
           :away? true                            ; optional: away from the start (below)
           :model {:reasoning {:effort "low"}}     ; optional: their own model or call settings (below)
           :interface :plain                      ; optional: :tools or :plain, over the run's (below)
           :physical {:grasp {:level :impeded :cause "a sprained wrist"}}}  ; optional (see Physical status),
          {:name "Cal" :role :resident :status :dead :died {:cause "a fall"}}] ; as are :impediments, :status :dead
 :items [{:id "pipe" :name "Pipe" :custodian "Ben" :owner "Ben"   ; optional, see Items
          :aspects {:state "still warm"} :desc "A briar pipe."}]
 :between [{:id "hall-door" :places ["hall" "porch"]   ; optional: what lies between two places
            :name "Front door" :desc "A stout front door."}]   ; (see Locations)
 :visits [{:who "ada" :date "1904-10-20" :time "14:00" :stay "a week"}]   ; optional (below)
 :knowledge {"Ada" [[:location "cellar"] [:item "pipe"]]}  ; optional: who knows hidden things (below)
 ;; :meta may also hold :weather {:source :lat :lon :utc-offset} (see Weather)
 :shop {...}}                                       ; your own sections, from :world-file
```

- `load-world` takes a file path or a classpath resource name. It checks the file and throws a
  list of readable problems (unknown locations, duplicate ids, bad routes, bad clock, bad items,
  bad agent aspects, inner state or goals). The file must hold exactly one form, the world map: a
  second form after it is refused rather than ignored, because `edn/read-string` would otherwise
  silently drop whole sections (a missing `]` once left `:items` and `:agents` out of a file
  that appeared to load).
  It returns `{:space :clock :agents :items :calendar :visits :knowledge :world-file}` (each of
  the middle ones only if the file has it; `:knowledge` by agent id). Read your own sections from `:world-file`.
- **A world may be a directory of sub-files** instead of one file: name the directory where a
  file would go (`:world-file "worlds/my-world/"`, a path or a classpath resource directory).
  Each of its `*.edn` files holds one map (one form, as above; other files are ignored), and
  they are joined in memory, in file-name order, into one world map before the checks: a section
  that is a list in each file is concatenated (locations from two files, in that order), a
  section that is a map in each is merged. The same key written in two files' maps (`:meta
  :name` twice), or any other section written in two files, is a problem that names the files.
  The run's `world-start.edn` and the exported `map.edn` are single joined files. `roll-cast!`
  edits each agent in the sub-file that holds them and leaves the others alone. A directory
  must be read from the filesystem: the project runs from its source tree, and a directory
  inside a jar is refused with that message.
- An agent with `:away? true` (a boolean, checked) is in the run but **away from the start**: the
  engine spawns them like everyone else at initialization (post, bedroom, situation, held items
  and all), then emits `:people/departed` at once, all of it `:visible-to :system`, so nobody sees
  them come or go. They have no place and no turns until something brings them back with
  `:people/returned` (a visit, see [Visits](visits-and-contacts.md#visits-manorfeaturesvisits)). Unlike `:leave-out`, which keeps a character out of
  the run altogether, an away character is known and can be invited home (the medium
  household's son, at school).
- An agent's optional `:model` puts **their own model calls** (their turns and their lines in
  conversations) on another model or other settings. It's a model id (`"openai/gpt-5-mini"`) or a
  map of the run's settings it replaces, each one whole: `:id` (the model; without it, the run's
  `:model`, so `--model` still changes them), `:reasoning`, `:tool-choice`, `:max-tokens` and
  `:cache-control`, sent as OpenRouter's top-level `cache_control` for providers that cache only
  when asked (Anthropic; DeepSeek and most others cache by themselves and don't need it; an
  `anthropic-direct/` id goes straight to Anthropic, which always caches, and this replaces its
  default `{:type "ephemeral"}`), and
  `:provider`, OpenRouter's provider routing object (the run's `:provider` otherwise). The
  shape is checked (`worldfile/ModelSpec`, a closed map); the id and the combination aren't
  (DeepSeek's endpoint rejects `"required"` with reasoning on). Judges, the steward and
  adjudicators keep the run's settings. Each call's settings are in the llm log (`:settings`).
- An agent's optional `:interface` (`:tools` or `:plain`, checked) overrides the run's
  `:interface` for them: on `:plain` they act by saying in plain text what they do, and the
  interpreter makes the tool calls (`manor.engine.plain`, docs/plain-interface-design.md). It's
  kept on the agent, so `update-agent!` can change it mid-run. A human-controlled agent stays
  on `:tools` whatever it says.
- `:visits` (optional) are **authored visits**, made when a fresh run starts (see [Visits](visits-and-contacts.md#visits-manorfeaturesvisits)): each
  names its guest in `:who` and its `:known-to` by **character id**, as calendar audiences do.
- **Hidden things** (`manor.knowledge`, docs/archived/hidden-knowledge-design.md). `:hidden? true` on a
  location or an item (a boolean, checked) marks it as known only to some people. At the start
  of a run the engine emits a `:knowledge/hidden` event for each, once the places, the cast
  and the items exist; the key isn't kept on the place or item in the world, whose `:hidden`
  (subject → revision) is the source of truth. `:knowledge` (optional) maps a person's **name**
  to the subjects they know at the start, each `[:location id]` or `[:item id]`; each becomes a
  `:knowledge/learned` event after the hidden ones (someone left out with `:leave-out` is
  skipped, as is a hidden item they held). The checks refuse a name that isn't an agent of the
  file, a subject that isn't `[kind id]` of a known kind, names nothing in the file, or isn't
  marked `:hidden?`. Nobody needs an entry for a place they start in or a thing they hold:
  after every event the engine teaches whoever is now in a hidden place, or directly holds a
  hidden thing, with a `:knowledge/learned` event of its own (in `emit!`, logged and replayed
  like any other). `map.edn` writes `:hidden?` back on what is hidden now and `:knowledge` as
  the file's people know it now. Being in a hidden place teaches the place only, not the
  hidden things lying in it.

  **What agents are shown.** Every agent prompt (the turn request, speaking turns, answers
  to an asking, the plain interface's interpreter) is built from the world as that person
  knows it (`knowledge/world-for`): a hidden place or thing they don't know of isn't in it,
  nor are routes to an unknown place or what lies in it. A hidden thing they do know of is
  shown with `hidden: true` (the place they are in, an exit, the place list, a thing here, a
  thing they carry), and their rules gain one sentence saying what the mark means
  (`rules/sections/things-hidden.md`; whoever knows of nothing hidden doesn't get it). In
  narrated lines a place or thing the reader doesn't know of is named with a neutral phrase
  (`knowledge/unknown-place.md`, `knowledge/unknown-thing.md`). The scene judge and the made
  review see the worker's projection and the place reviewer a world with nothing hidden (below);
  other judges, the panel, the transcript and `map.edn` see the world as it is.

  **What agents can do.** An action is checked first on the world as its actor knows it and
  then on the world as it is (`a/check`), so a hidden place or thing they don't know of is
  refused as one that doesn't exist; its reply is made from what they know (`a/reply`). A walk or a travel finds its way on the mover's map: a route
  never goes through a place they don't know, so a known place reachable only through an
  unknown one is listed and can't be walked to (accepted by design). Whoever goes along
  (followers, people taken) goes where their leader goes and learns a hidden place by
  arriving in it. `find-person` finds only people in places the seeker knows. The decision
  model that judges whether a walker is stopped reads the world as it is. `find` comes on
  a hidden thing in the room for certain only for someone who knows of it; for anyone else
  the finder rates it, one seeded roll is recorded (`:item/search-rolled`), a hit teaches
  the searcher (`:knowledge/learned`), and a miss is the ordinary "not found".

  **Learning from talk** (`manor.judging.knowledge`, docs/archived/knowledge-jev-design.md, Phase 1).
  Words heard (any event perceived by hearing that carries its words as `:text`, not
  muffled: something said, whispered or called, including the words said with `ask-along`,
  its answers, and the answers to someone stopped on a walk) can teach a hidden place or
  thing. Who heard them is the event's recorded `:visible-to` (the perception filter has
  already left out whoever couldn't hear), less anyone asleep or hibernating. The run's
  decision model (`decision/knowledge`, `decisions/knowledge/disclosed.md`, a 3-level score)
  is asked only when a hidden subject is known to someone who spoke and unknown to someone
  who heard them: two people who don't know, two who both know, or a world with nothing
  hidden ask nothing. Listeners who heard the same lines are asked about together, one
  question a subject; at a score of 1.4 or more each of them learns it
  (`:knowledge/learned`, re-checked on the live world after the call, so nobody learns twice
  and a thing hidden again since isn't learned). A conversation's lines are judged once, at
  its end, all together (`judges/check-conversation-knowledge!`, beside the relations
  update), and not one by one; other words after the action or asking that made
  them (`judges/check-events-knowledge!`, run by `judges/flush-observers!` on every event
  once), outside the world's lock. Nothing is asked once
  the run's cost limit is reached or when a conversation was cut short; a failed call
  records `:knowledge/failed` (`:system`) and teaches nothing. The mock decider answers 0
  to every question (`knowledge-judge/mock-answers`), so mock runs learn nothing from talk
  unless a scenario's `:mock-decide` says otherwise. The rules sentence for knowers
  (`rules/sections/things-hidden.md`) says that telling someone plainly what and where a
  hidden thing is gives it away.

  **Learning from reading** (`manor.judging.knowledge/read-request`, Phase 2a). A `read`
  (`:item/read`, free or through the reader judge) is judged on exactly what the reader was
  shown: the thing's kept summary, then the words written on it, each a line spoken by the
  writing (`decisions/knowledge/written-on.md`), with the same `disclosed` question and
  threshold, about every hidden subject the reader doesn't know. A reader asleep or out of
  play, a reader who knows every hidden thing, or a world with nothing hidden asks nothing.
  It is checked by `judges/check-events-knowledge!` after the read, outside the lock, with
  the same cost limit and failure handling as talk.

  **Learning from what is seen** (`manor.judging.knowledge/witnessed` and `noticed-request`,
  Phases 2b and 2c). Any event seen by a set of people (not words, which are judged as talk)
  that declares a hidden place or thing among its subjects (`knowledge/subjects`, see Events and
  reducers; `knowledge/subjects-involved` keeps the hidden ones: a walk into, out of or through a
  hidden place, a hidden thing taken, put down or given, a change done to it) is put to the decision model (`decisions/knowledge/noticed.md`, a 3-level score, learned
  at 1.4 or more), one question for each hidden subject it names and each bystander who saw it
  and doesn't know that subject: an onlooker (`audience/onlookers`: not its actor, awake and in
  play), able to see. It is built on
  the world after the event, so whoever learned from state by then (the mover's party, a
  thing's receiver) isn't asked. Bystanders standing in two places (a walk is seen at both
  ends) get a request for each place. Each bystander is described with what they are doing
  (their activity, or `decisions/knowledge/idle.md`). It is checked by
  `judges/check-events-knowledge!` through `judges/flush-observers!`, which gives it every
  event once, from a cursor on the run: after an action or an asking, each job as it
  ends, a turn, once a round over everything else the round emitted before turns (journeys
  arriving, routines, the tidy judge, the steward, approved bridges, systems, place reviews),
  at the round's end, and after each operator command, always outside the lock, with the same cost limit and failure handling as talk.
  The default mock answers 0, so mock runs learn nothing by sight.

  **What a judged job or act sees, and uncovering** (Phase 3). The scene judge is given the
  world as the worker knows it, built once by `item-work/judge-view` (the scene, what lies
  between, custody, what the worker and judged people carry, the weather, recent lines, the
  briefs and order books; and the `moved` check), so it can't see, change or move a hidden
  thing the worker doesn't know of. Its verdict is still checked and applied on the world as
  it is; an id the worker can't see is refused as one that doesn't exist. The made review's
  candidates and `inspect` are read from the same projection, so a hidden thing the worker
  doesn't know of is never offered as "the same object". The place reviewer sees no hidden
  thing at all, whoever did the work (`place-review/public-world`): a place's description is
  read by everyone, so it never reveals a hidden room or thing; a work done on a hidden thing
  is left out of what happened, and a hidden place is still reviewed, without the hidden things
  in it. Before it is asked, whether the worker came on such a thing in the
  course of the work is put to the decision model (`decisions/knowledge/uncovered.md`, five
  levels from impossible to certain), one question for each hidden place or thing local to
  the job's place that the worker doesn't know, unless the worker is dead, unconscious or
  asleep. Each level but "impossible" is rolled at its odds (0, 25, 50, 75, 100), seeded by the
  job and the subject, and recorded (`:knowledge/uncovered-rolled`, operator only); a hit teaches
  the worker (`:knowledge/learned`), and the judge then sees the thing and is told it was just
  come on (`judges/scene-uncovered.md`). This is asked for a job when it ends
  (`spend-time`, `work-on`, a works job) and for an immediate act (`act-on`, `take-hold`, a
  judged `put-down`), with the same cost limit and failure handling as talk; its events come
  before the job's or act's own. The default mock answers "impossible", so mock runs uncover
  nothing. A knower acting with a hidden thing in front of someone (`act-on` `with` it) is a
  sight like any other and is checked as one.

  `test/fixtures/hidden.edn` (scenario `manor.scenarios.hidden`) is the fixture.
- `:items` (optional) lists items as in Items, with `:custodian`, an agent `:owner`
  and a `:waiting` marker's `:for` and `:keeper` given by agent **name**, as `:agents` does; loading turns those into ids (other owners, such as
  `"household"`, are kept). Each item is checked: its fields and lengths, a unique id, exactly one
  of `:place` (a location of the file) and `:custodian` (an agent of the file). A scenario that leaves
  out one of the file's agents should leave out the items that agent holds (Claudeworth's
  `:leave-out` does). A location's `:aspects` are checked the same way
  ("location \"hall\": {:aspects {:hearth [\"should be at least 1 character\"]}}").
- `:domain` groups locations into regions on the operator scene at `/` (house, village, ...).
  The existing control panel and its `?as=` feed filter remain at `/panel`; `/agent/<id>` still
  uses the unchanged agent-view projection. The scene is omniscient, presentation-only, and works
  without space. It derives generic frozen placement from existing location/route history, and
  shows current directed routes without relocating rooms. No scenario fields or events are needed.
  Linked person/place/item inspectors are also omniscient: they include current private inner state,
  closed-container contents and recorded model reasoning, never additional model calls. Recently
  reads the existing llm log and event evidence on live or loaded runs, distinguishing requested tools
  from eventual outcomes. These surfaces are not safe agent-view endpoints. No authoring fields
  are needed; [scene-web-api.md](../scene-web-api.md) documents APIs, limits and client checks.
  Optional pure `:scene` callbacks supply scenario-specific overlays and historical construction
  reservations; see the [`:scene` contract](scenario-map.md#scene-operator-presentation-only). Do not add simulation
  fields, events or prompt content for the operator UI. Base-comparison and read-only regression
  checks are documented in [scene-web-api.md](../scene-web-api.md#integration-and-simulation-boundary-checks-phase-5).
- For an offline automatic room-plan preview, use `(scene-preview! "resources/worlds/my-world.edn"
  "/tmp/my-world.svg")` in the dev REPL. It writes an SVG without a run, server or model call.
  This is presentation-only: it needs no new simulation fields or events. The pure layout contract
  and its limits are in [scene-layout-api.md](../scene-layout-api.md). This file-only preview does not
  run scenario hooks or reconstruct construction history; the live scene uses existing run records.
- The file is a **template**: no run writes to it (only the REPL's `roll-cast!` does, see [people-and-settings.md](people-and-settings.md#people-and-traits)).
  The engine saves a copy as
  `<run-dir>/world-start.edn`. Whenever the map changes, it writes the live map back in the same
  format to `<run-dir>/map.edn` (output only), and the live items with it (holders and owners as
  names again) whenever an item changes hands, and the file's agents with their live `:aspects`
  and `:inner` (people who came during the run aren't added). A run can start from an exported map
  (`{:world-file "runs/<id>/map.edn"}`), and `(export-map! path)` at the REPL writes one anywhere.
  Generated world files are compact, machine-readable EDN, not pretty-printed documents.
  Whitespace and map-key order are not a contract: inspect them with an EDN parser or the world
  browser. Serialization preserves the data without changing hand-authored templates or the
  comment-preserving cast editor.

A ruleset world (`manor.ruleset`) names its **meeting place** in `:meta :meeting-place`, a
location id: where people sent for, guests from elsewhere and deliveries arrive (`problems` refuses a
world without one, or with an unknown id). Its **home area** is the meeting place's `:domain`
(Claudeworth's `:house`), or `:meta :home-domain` (a keyword, which must be some location's
`:domain`) when the meeting place stands outside it. The home area's bedrooms are the household's
(`household.bedrooms` in views), and plans build onto its rooms, new rooms taking its domain
(`manor.core.space/home-domain` answers it for a world).

A ruleset world with an architect's office names the architect's price list in
`:meta :architect-prices`: a file or classpath resource such as `"architect/prices-1904.edn"`
(`resources/architect/`), `{:sizes [{:size "small" :price 200 :build-days 1} ...]}` with prices in
the setting pack's authored money unit (England: whole pounds). `:init` reads it into
`:state :architect-prices`; `price-list` answers from it, the
rules list its sizes, `draw-plans` accepts only those sizes, and each draft sends it to the
architect server. A world without an office needs none.

Ruleset worlds may omit architect services altogether (as Lodge does). If an
architect service exists, the existing check still requires at least one with opening hours;
all supplied hours are checked. With no architect service, the shared brief omits building-only
instructions, and the five architect actions aren't offered (their `:available?` check,
`building/office?`; like every tool with such a check, they come at the end of the tool list).
Only an agent whose position
has the `:architect` capability is offered `draw-plans`, and draws only for a client with them
at the open office. `draw-plans {for rooms}` draws a scheme of one or more new rooms (at most
six), listed in building order; each room's `connects-to` names house room ids or the name of an
earlier room of the scheme (nested argument keys are normalised like top-level ones). Each room is
stored as a plan of its own, priced from its size and commissioned separately; a plan joined to an
earlier room of its scheme records it under `:after`, and `commission` refuses it until that room
is built (and still only one work at a time). Before the server drafts, the plan check
(`building.plan-check`, an adjudicator on the judge model) allows or refuses the scheme; what it
allows is set by its instructions, `judges/plan-check.md`, not by code. It sees the scheme's
rooms and the house as it stands. The engine marks cross-floor doors `:between-floors`
(outside places count as ground level), including doors to earlier rooms in the scheme, so the
judge needn't work out the floors itself. Its answer has only `allowed`
and an optional refusal `reason`, not a separate reasoning field. It uses the run's normal
reasoning setting (default effort `low`). The architect gets the reason privately
(`:building/plan-refused`); if any room's draft is bad, none is stored. Each starting
character still needs a bedroom, including living-out shopkeepers; the empty maid's room must
remain unassigned if it is to show as free in the household view.
