# Time, weather and the calendar

Game time (`manor.clock`), the outdoor weather (`manor.weather`) and the in-world calendar (`manor.core.calendar`). Part of the [scenario authoring guide](../scenario-authoring.md).

## Time (`manor.clock`)

Every world has a clock: `:init` must return a `:clock`, and a run without one doesn't start.
Round 1 starts at `:start`, and each round is `:minutes-per-round` later. Rounds stay the engine's
unit (`:round` on the world and on events, `:max-rounds`, `:build-rounds`, a job's `:due`); models
and people are shown times, never round numbers. A scenario whose round is a day sets
`:minutes-per-round 1440` (`village`, `treasure`).

- Prompts show the time, not the round: the header ("# Saturday 15 October 1904, 09:30"),
  event and note lines (`[09:30]`, or `[Sun 07:00]` on another day), and the view's `:time`.
  Round start and end markers are left out of agent prompts; the operator still sees them.
- Helpers that take the world, which is what most code wants: `(clock/now world)` (a
  `LocalDateTime`), `(clock/short-time world round)` ("09:30", or "Sun 07:00" on another day),
  `(clock/world-label world round)` (in full, in the setting's format), `(clock/minutes world
  rounds)`, `(clock/rounds world minutes)`, `(clock/open-now? world [open close])`.
- The arithmetic underneath takes the clock, `(:clock world)`: `(clock/time-of c round)`,
  `(clock/round-of c time)`, `(clock/round-at c round "07:00")` (the round when someone waiting
  until 07:00 acts again), `(clock/rounds-per-day c)`, `(clock/day-of c round)`, and
  `(clock/hh-mm? s)`.
- The run option `:max-rounds` (CLI: `--max-rounds N`) pauses at that round, independently of
  the clock; use it with `:max-cost` for short real checks.
- The run option `:start` (CLI: `--start 1904-10-15T21:00`) replaces the clock's `:start` for one
  run and keeps its `:minutes-per-round`, so you can begin near what you want to test (bedtime,
  say). It's checked like the clock. Only the time
  changes: people start where the world file puts them (at 21:00 still in their 08:00 places), so
  a late start may need a mock script or world file that makes sense then.

## Weather (`manor.weather`)

A world may have **outdoor weather**, hour by hour, read from a committed year of real data at
its rough location (docs/archived/weather-design.md). It is read only: it changes no state and drives no
mechanic. A world without it has none at all.

- The world file's optional `:meta :weather {:source "weather/northants-1950.edn" :lat 52.3
  :lon -0.9 :utc-offset "+00:00"}` turns it on. The ruleset's `init` copies it into
  `[:state :weather]`; a scenario of its own puts it there itself. The world file checks only the
  structure: the source is a file or on the classpath, `:lat` and `:lon` are in range, and
  `:utc-offset` parses (`weather/problems`).
- **Sources** are under `resources/weather/`, one analog year a file, written by hand with
  `clojure -M:dev -m weather-fetch <lat> <lon> <year> <out>` (`dev/weather_fetch.clj`, Open-Meteo's
  ERA5 archive): `northants-1950.edn` (rural Midlands, a snowy December) and `beijing-1953.edn`
  (a wet autumn); the Claudeworth worlds and `lodge` read the first, `palace` and `palace-court`
  the second (at `"+08:00"`). Each row is one hour in UTC from 1 January 00:00, its columns named by
  `:fields` (temperature °C, precipitation mm, snowfall cm, snow depth m, cloud %, wind and
  gusts km/h, wind direction °, WMO weather code). Several worlds may share one.
- **The hour:** the world's time at its fixed `:utc-offset`, in UTC, read on the same month, day
  and hour of the analog year (`weather/at`); 29 February reads 28 February. Nothing is
  interpolated. **The sun** (`weather/sun`, commons-suncalc): today's sunrise and sunset in local
  time, and whether it is daylight, dawn, dusk (civil twilight) or dark; no times in polar day or
  night.
- **The words** (`weather/line`): the temperature with its band, the sky, what is falling, the
  wind in Beaufort's words with its direction and strong gusts, the light, and the snow lying.
  Bands, wording and units are data: `resources/weather.edn`, with a setting pack's optional
  `weather.edn` merged over it map by map (`settings/load-weather`, in the snapshot as
  `:weather`). A pack's `:units` say how numbers are written: `{:temperature :celsius|:fahrenheit|:none
  :depth :cm|:inch|:cun}`. England writes Fahrenheit and inches, the Qing palace the temperature
  in words only and snow lying in cun and fen, and a pack without `weather.edn` Celsius and
  centimetres.
- **Where it shows** (`weather/lines`): under `# Now:` in every agent request (turns, speaking
  turns and asked answers), before `## Your view`; and in the scene
  judge's activity after `- Time:`. Always in the user message, never the system message, so the
  prompt cache loses nothing. The templates are `weather/now.md` (agents) and
  `judges/scene-weather.md` (the scene judge), each filled with the line. When
  `[:state :weather :lately]` holds a text (the recent weather), a second line follows
  (`weather/lately.md`, `judges/scene-weather-lately.md`). A world without `:weather` shows
  nothing: its requests are what they were before weather existed. Weather is public: everyone
  gets the same line, indoors or out, and reads it as the weather outside.
- **The recent weather** (the "Lately" line): once a game day, on the run's first round and the
  first round of each new day, after the steward and before anyone acts, one checked call to the
  judge model (`:judge-model`, else `:model`; logged as agent `weather`) writes one to three
  sentences of the last days' weather from a digest of the source (`weather/digest`: each of the
  seven days before today the source has, its lowest and highest temperature, rain and snowfall,
  snow lying at noon, strongest wind and gust, and the hours of each kind of weather). Weather
  only: never what it did to roads, ponds or anything else. It is written in the pack's units,
  which the pack's `weather.edn` `:summary :units` tells it (with the units' `:called` names);
  the template is `judges/weather-summary.md`. The text is kept as `{:type :weather/summarised
  :visible-to :operator :data {:date :text}}`, its reducer puts it at `[:state :weather :lately]`, and
  replay reads it from the log without a call. A call that still fails after the usual retries
  is a `:weather/summary-failed` system event: no "Lately" line that day, and the day isn't asked
  again. Mock runs answer with a fixed placeholder (`weather/mock-summary-text`). A world without
  weather makes no call.
- **What counts as weather:** a `[:state :weather]` map with a string `:source`. A scenario of its
  own may keep something else there (the village keeps its daily weather there); that is not
  read as this weather.

## Calendar (`manor.core.calendar`)

Opt in with scenario `:calendar {}` (default `:lookahead-days 30`, a non-negative integer).
It requires a simulation clock. Return a vector of entries in `:init`'s `:calendar`, or pass
through `worldfile/load-world`'s `:calendar` from a world file:

```clojure
[{:id "holiday-1904" :date "1904-11-11"
  :description "A holiday." :visible-to :all}
 {:id "visit-1904" :at "1904-10-21T14:00"
  :description "Mr Smith is expected."
  :visible-to #{"ada"}}]
```

- IDs are unique lowercase letters/digits/underscore/hyphen identifiers, starting with a letter
  or digit. Cancelled IDs remain reserved. Exactly one of `:date` (ISO local date) or `:at`
  (ISO local datetime) is required. No recurrence, ranges, approximate dates or event payloads.
- `:description` is 1–600 characters. Only structure is
  checked, not the meaning of prose. `:visible-to` defaults to `:operator` (no character); other choices are `:all`
  or an explicit set of existing **character IDs**, not names or positions. Unlike item holders,
  calendar audiences are not converted to/from names in world files. Initial validation happens
  after cast creation, so the IDs must match those actually spawned (including collision suffixes).
- Public entries are known by later arrivals too. Restricted entries do not follow a post to its
  replacement. Conversations and notes may convey knowledge but never automatically edit calendars.
- Both turns and conversation requests put `## Your calendar` in the user message after the
  view and before the records (after the recent events, so a change to it leaves the provider's
  cached events alone). It shows only permitted
  descriptions and absolute dates, with times only for `:at`. It is a schedule of known arrangements
  and expectations, **not confirmation they happened**. Never put raw calendar/export data in a
  character `:reference` or `:observe` projection: it includes private entries and audiences.
- The visible window is today through `:lookahead-days` after today, inclusive. Sorting is by
  date, date-only before timed entries, time and ID. With no edits its bytes stay unchanged all
  day. Today's entries remain until midnight even after their appointed time.
- After the pre-turn world systems, before characters act, one `:calendar/reviewed` event marks
  every pending entry whose time has been reached or crossed as `:reviewed`. Date-only entries
  use 05:00 internally; this is not a character-facing start time. Being reviewed changes nothing
  else: nothing decides an occasion's outcome (roadmap B38).
- Fresh-run initialization uses the final `:start` override and marks today's date-only entries
  reviewed at/after 05:00. Before then they wait. Earlier dates and already-past timed starting
  entries are historical, not a backlog. No model is called. Load/branch uses saved
  lifecycle, not this startup exception.
- Operators use the commands `add-calendar-entry`, `update-calendar-entry` and
  `cancel-calendar-entry` (`engine/add-calendar-entry!` and the like, also REPL helpers), decoded
  and checked as any operator command and queued between rounds. Updates take an ID and changed authored fields; setting `:date` replaces `:at`
  and vice versa. Live creation/rescheduling rejects dates before today and past timed appointments.
  A date-only entry added today after 05:00 waits until the next pre-turn boundary.
- Description/audience edits preserve review status. Rescheduling to a future date/time makes
  an entry pending again. Cancellation hides it. The review is revision-aware: it marks only the
  revision that fell due.
- All calendar mutation/review events are operator-only, even for public entries. They never
  tell characters anything. Reducers are pure; calendar data lives under engine-owned `:calendar`
  (`:entries` by ID). Entries store `:lifecycle {:status ... :revision ...}`.
  Authors normally omit it; world-file export retains it to preserve pending/reviewed/historical/cancelled
  state when imported. Calendar changes also refresh the run's live `map.edn`.
- Map export retains exact calendar audience IDs, but existing map export does **not** include
  newly spawned cast members. If an entry names one, supply that cast record before starting
  a new run from the map; otherwise initial validation rejects the missing ID. Nothing is silently
  dropped or made public. Saved **load/branch** is the full-fidelity continuation path.
- **Managed entries.** A mechanic may own entries: `calendar/managed-command-events world op
  args owner` adds, updates or cancels them, marking them `:managed-by owner` (engine-owned:
  `command-events` refuses it as an argument). They're **never marked reviewed**, and the
  operator's update/cancel refuse them ("that entry is managed by visits", followed by
  the owner's hint). Characters see them like any entry; the operator sees the marker. World-file export
  leaves them out, as their owner's records aren't exported. [Visits](visits-and-contacts.md) are the owner.
- **Owners name themselves** in the scenario's `:calendar` config, under `:managed`:
  `{:visits {:id-prefix "visit-" :hint "use cancel-visit"}}` (the ruleset lists `visits/calendar-owner`
  and `works/calendar-owner` there, as `:visits` and `:works`). It's
  recorded in `:calendar/initialized`. Nobody but the owner may add an entry whose id starts with
  its `:id-prefix` ("calendar IDs starting "visit-" are kept for visits; choose another ID"), so an
  owner's ids never clash with an operator's entry; the `:hint` ends the refusal of an edit.
  The calendar itself names no owner.
- Calendar review never credits money, spawns a visitor or guarantees an outcome. Those need
  separate supported actions. No scheduling schemas are added to work/conversation judges or
  the steward. Scenarios without `:calendar` retain their existing prompts and tools.

Ruleset scenarios opt in (unless `:calendar? false`) and compose the ruleset's init
with `manor.ruleset.init/add-holidays`. It adds the loaded setting pack's explicitly dated
calendar entries (England: `resources/settings/england-1904/calendar.edn`) to the init result's
`:calendar`. A world-file
entry with a matching ID replaces the default completely (including audience and lifecycle);
other entries are retained and normal engine validation still applies. `manor.ruleset.init/init`
loads only the supplied world: a scenario with `:calendar? false`, such as Lodge, uses it alone
and has no scenario `:calendar`. The catalogue is an illustrative period list,
not an exhaustive almanac; it has no recurrence and must be extended by hand beyond 1905.
