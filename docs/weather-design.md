# Weather: the outdoor conditions, hour by hour

**Status:** proposal, 2026-12-03, revised with the user the same day (numbers and words;
period units per pack; Claudeworth borrows the snowy December of 1950; a daily "lately"
summary written by a model at run time, weather only, section 6a). The source data was checked by hand
(section 3). Phases 1, 1a, 2, 3 and 4 of the build order (section 10) are built: `manor.weather`, the
units, the fetch script, the two sources and the world-file key; the daily summary written at
run time (mock-tested); the line in agent requests and the scene judge's, with the
"Lately" line; `:weather` in the six shipped household worlds (section 4's table). Phases 5
onwards are not done: no real run has shown weather, and no summary has been written by a real
model. Deviations are in section 11.

## 1. What it is

Every agent prompt and the judges that reason about a scene show one short
line with the weather outside now: temperature, sky, precipitation, wind and whether
it is light. It adds character and gives judges something to reason from ("cold enough
for the pond to ice", "too wet to cut hay"). It is an experiment.

What the user decided:

- **Read only.** Weather changes no state and drives no mechanic. Agents and the
  judges read it and draw their own conclusions.
- **Outdoor weather only.** The engine never decides what someone indoors notices. Whether
  rain is heard on the roof, or the cold felt in an unheated room, is left to the model
  reading the line.
- **Optional.** A world with no weather data shows nothing: no line, no empty section and
  no mention that weather exists. Every prompt is then byte-for-byte what it is today.
- **Rough is fine.** Latitude and longitude are a best guess for a fictional place. The time
  offset is fixed and approximate. The goal is plausible weather for the season and region,
  not the real weather of that date.

## 2. Where the data comes from

Real hourly weather, recorded and committed to the repository, not made up and not fetched
during a run:

- **Open-Meteo's Historical Weather API** (`archive-api.open-meteo.com/v1/archive`), which
  serves the ERA5 reanalysis. It gives hourly values for any latitude and longitude from 1940
  to now, with no gaps and no API key. The data is CC BY 4.0. The village scenario already
  uses this API for daily weather (`manor.scenarios.village`).
- **An analog year.** The world borrows one real year at its rough location, taken from the
  1950s where possible: closer to an older climate than recent years, which are about 1°C
  warmer. Dates map by month and day. 29 February, when the world's year has one, reads the
  analog's 28 February, and a leap analog's 29 February is simply skipped.
- **Fetched once, by hand.** A dev script downloads it and writes a resource file. The engine
  never calls out for weather, so replays stay exact, offline and mock runs have the same
  weather as real ones, and the bridge rule ("the real world only through bridges") is
  untouched: this is static data, like a world file or a price list.

Rejected:

- **Weather-station records** (Meteostat, NOAA ISD): more "real", but with gaps, and only
  where a station stands.
- **Reanalyses that reach the period** (20th Century Reanalysis, 1806 onwards): large NetCDF
  files at coarse resolution, they don't reach 1784, and exactness isn't wanted anyway.
- **Generated weather** (a Markov chain over monthly averages): plausible but bland, without
  real fronts, cold snaps and fog. Kept in reserve (section 9) for a world with no real place
  to borrow from.

## 3. The data, checked

Fetched by hand on 2026-12-03:

- One request for a year returns 8,760 hours. 1950 at 52.3°N 0.9°W had no missing values.
- Fields: `temperature_2m` (°C), `precipitation` (mm), `snowfall` (cm), `cloud_cover` (%),
  `wind_speed_10m` and `wind_gusts_10m` (km/h), `wind_direction_10m` (°), and `weather_code`
  (WMO 4677: 0 clear to 3 overcast, 45/48 fog, 51–57 drizzle, 61–67 rain, 71–77 snow,
  80–86 showers, 95–99 thunder).
- Size: about 260 KB as compact EDN for a year with these eight fields, about 65 KB
  compressed. Small enough to commit plain, one file per location.

What the candidate years looked like over the days the shipped worlds open on:

| Place | Window | Picks |
|---|---|---|
| Northamptonshire, 52.3°N 0.9°W | 15–31 December, 1940–1974 | 1950 is the snowiest over the opening days (below); 1962 has the most snow, but all of it from 26 December, the start of the Big Freeze of 1962–63; 1951, 1954, 1959 mild and wet or dry |
| Beijing, 39.9°N 116.4°E | 15–31 October | every year 15–17°C by day, 2–6°C at night; 1951 and 1953 wet, 1957 dry |

December 1950 at the Claudeworth location, day by day: light then moderate snow on the
17th and 18th (about 4 cm), lying under an overcast sky on the 19th and 20th (−2 to 4°C), a
clear hard frost on the 21st (−4.7°C at night, 0.4°C by day), frost every night and barely
above freezing by day through Christmas (Christmas Day −2 to 1.5°C, mostly clear), more snow
from the 30th to 4 January, then a thaw on the 5th. Snow lying is in the data too
(`snow_depth`): 3–4 cm from the 17th to the 22nd.

## 4. The world file

One optional key in `:meta`:

```clojure
:weather {:source "weather/northants-1950.edn" ; on the classpath, under resources/weather/
          :lat 52.3 :lon -0.9                  ; rough; for the sun, and recorded in the file
          :utc-offset "+00:00"}                ; the world clock's fixed offset from UTC
```

- No `:weather` means no weather, anywhere.
- `:utc-offset` is the world's local time, used to read the UTC data and to place the sun.
  England in 1904 ran on GMT all year (summer time began in 1916), so `"+00:00"`. Qing Beijing
  kept local solar time, about UTC+7:46; `"+08:00"` is near enough.
- The worldfile checks (`manor.core.worldfile`) cover the structure only: the source is on
  the classpath, lat and lon are in range, the offset parses.
- Several worlds can share a source: the three Claudeworth worlds and Ashby Lodge are in the
  same rural Midlands.

The proposed sources for the shipped worlds:

| World | Source | Why |
|---|---|---|
| `claudeworth`, `claudeworth-medium` (open 19–21 Dec) | `weather/northants-1950.edn` | fresh snow on the ground at the start and a hard frost through Christmas; 1962 is the alternative for runs that go on past Christmas into a long freeze |
| `claudeworth-small`, `lodge` (open 15–18 Oct) | the same file | one file for the region |
| `palace`, `palace-court` (open 20 Oct) | `weather/beijing-1953.edn` | the wet autumn: rain gives more to work with than a run of clear days |
| `village`, `treasure`, `quiz`, test fixtures | none | the village has its own daily weather; the others don't need it |

## 5. The resource file

```clojure
{:source "Open-Meteo Historical Weather API (ERA5), CC BY 4.0"
 :lat 52.3 :lon -0.9 :year 1956 :fetched "2026-12-03"
 :fields [:temp :precip :snow :snow-depth :cloud :wind :gust :wind-dir :code]
 :hours [[1.2 0.0 0.0 0.03 100 14 27 230 3] ...]} ; 8,760 or 8,784 rows, hour 0 = 1 January 00:00 UTC
```

Values are rounded: temperature to 0.1, precipitation and snow to 0.1, the rest to whole
numbers. A positional vector per hour keeps the file small, and `:fields` names the columns.

The fetch script, `dev/weather_fetch.clj` (`clojure -M:dev -m weather-fetch <lat> <lon> <year>
<out>`), uses `manor.io.http` and is run by hand. It isn't part of the test suite and doesn't
run during runs.

## 6. The engine

A new base namespace, `manor.weather`, which knows no mechanic:

- `load-source` reads the resource file once (memoised by path).
- `at [world]` gives the hour that covers the world's current time, or nil when the world has
  no weather. It converts the clock's time to UTC with the offset, maps it onto the analog
  year and takes that row. With 30-minute rounds, two rounds share an hour. Nothing is
  interpolated.
- `sun [world]` gives sunrise and sunset for today, and whether the sun is up, dawn or dusk
  (civil twilight), or dark. It uses `org.shredzone.commons/commons-suncalc` (3.11, pure Java,
  no other dependencies), so it works for any date and any year, 1784 included.
- `line [world]` gives the text, or nil.

The world value doesn't change, apart from the `:weather` map copied from `:meta` into the
world's state at start (as the clock is). No events, no reducers: the weather at a time is a
pure function of the clock and a fixed file, so replay is unaffected.

### The words

Code turns numbers into words with fixed bands. That is structure, not a judgement of prose,
so it is within the project's rules. The bands are data in a template or EDN file, so they can
be reworded, or overridden per setting pack (a Qing pack may prefer other words):

- **Temperature:** the number and a band: bitter frost below −5°C, freezing to 0, cold to 5,
  chilly to 10, cool to 15, mild to 20, warm to 25, hot above.
- **Sky:** from the weather code, which already includes fog and thunder: clear, a few clouds,
  partly cloudy, overcast, fog.
- **Precipitation:** none, or the kind from the code (drizzle, rain, showers, sleet, snow,
  thunderstorm) with a strength from the amount (light, moderate, heavy).
- **Wind:** a Beaufort band from the speed (calm, a light breeze, a fresh breeze, a strong
  wind, a gale), its compass direction, and the gusts when they are much stronger.
- **Light:** daylight, dawn or dusk, dark, and today's sunrise and sunset.

For example:

> Outside: 2°C (cold), overcast, light snow, a fresh north-easterly breeze; daylight
> (sunrise 08:14, sunset 15:53).

Numbers and words both, as the user agreed: the model reads the number exactly and the
character speaks in the words.

### Units of the period

The setting pack says how the numbers are written (`weather.edn` in the pack, beside
`money.edn`). The engine converts; the pack names the units and their wording. Proposed:

- **england-1904: Fahrenheit and inches.** English thermometers of 1904 read Fahrenheit, and
  rain and snow were measured in inches. "35°F (cold), snow lying an inch and a half deep."
  Wind stays in words: Beaufort's scale was already in use at sea, and nobody on land quoted
  miles per hour.
- **qing-palace: no temperature number; *cun* and *fen* for snow and rain.** There was no
  Chinese temperature scale. Verbiest gave the Kangxi Emperor an air thermometer in 1669 and
  later ones reached the court, but they were curiosities, not something anyone read the
  weather by. So the Qing line gives the temperature band in words only. The court did
  measure precipitation, though: the *Yu-xue fen-cun* (雨雪分寸) reports sent to the
  Emperor gave snow lying as its depth in *cun* (寸, about 3.2 cm) and *fen* (分, a tenth
  of a *cun*). Rain was given as how deep it soaked into the soil, which the data can't give,
  so rain stays in words. The Imperial Observatory also kept the *Qingyu lu* (晴雨录), a
  daily record of clear, overcast, rain and snow by the twelve double-hours. The pack may
  also name today's solar term (节气, e.g. Frost's Descent, 霜降, about 23 October), which
  is computed from the sun's longitude and needs no data. That's a pack prompt fragment, a
  later addition.

The judges get the same line as the agents, so a judge in the palace reasons from "cold, a
few clouds" without a number. If that proves too vague, the judges' line can add Celsius
while the agents' doesn't (open question 1).

### Snow lying

The data includes `snow_depth` (metres of snow on the ground), so snow lying is a plain
number, not an inference: 3–4 cm on 17–22 December 1950. It is added to the fields, and the
line mentions it when there is any.

## 6a. Recent weather: one summary a day, written by a model at run time

The hour's line says what the weather is now. A second line says what the weather has been
lately. Which recent weather is worth mentioning depends on too many combinations to write as
rules, so a small model writes it, as the user asked.

**Only the weather.** The summary describes the weather of the last few days and nothing
else: "Three days of hard frost, with snow on Monday that hasn't thawed; the wind has
dropped." It doesn't describe roads, ponds, crops or any other thing in the world. That is
left to the agents and judges who read it, as with the hour's line. The template says so.

**What the model reads.** For each of the last seven days, a digest computed by code from the
source, numbers only: lowest and highest temperature, rain and snowfall totals, snow lying at
noon, the strongest wind and gust, and the hours of each weather code. That's about 7 rows of
10 values, under 1,000 tokens with the instructions, plus the date and the rough place. It
writes one to three sentences in the pack's units (`weather.edn`, section 6), e.g. *cun* for
snow in the Qing palace.

**When.** At run time, once per game day, at the first round of the day, following the
steward's once-a-day pattern (`manor.engine.work/run-steward!`, which emits a marker event
and then makes its calls). A new step in `run-round!`, before the characters' turns:

- When the world has weather and no `:weather/summarised` event exists for today's date, one
  call to the run's judge model (a cheap model; about 1,000 tokens in and 60 out, about
  $0.0002 a game day).
- The text is recorded as an event, `{:type :weather/summarised :visible-to :operator :data {:date
  "1904-12-21" :text "..."}}`, so a replay reads it and never calls out (invariant 4's rule
  for bridges, applied here too). The reducer keeps the latest at `[:state :weather :lately]`.
- The prompt line reads that state. A run started or loaded mid-day writes the summary on its
  next round.
- **Failure:** a checked answer with the usual retry. If it still fails, a
  `:weather/summary-failed` system event, and no "Lately" line that day. The hour's line is
  unaffected.

Nothing is precomputed or committed, so changing the template, the dates, the source or the
pack takes effect on the next run.

**Mock runs.** The mock LLM answers the summary call with a fixed placeholder ("Recent days
have been unremarkable."), the same every day. The hour's line still reads the source file,
since that costs nothing and is deterministic. Tests use the fixture source.

In the prompt, right after the hour's line:

> Outside: 35°F (cold), overcast, a light north-easterly breeze; daylight (sunrise 08:14,
> sunset 15:53). Snow lying about an inch and a half deep.\
> Lately: Snow fell on Sunday and Monday and hasn't thawed, and every night since has been
> frosty. The wind has been light.

## 7. Where it goes

The line changes at most every hour, so it goes where the request already changes every round:
**after the cached part, beside the time.** It never goes in a system message.

- **Agent turns, speaking turns and asked answers** (`manor.engine.prompt/agent-request`): a
  line under `# Now: <time>`, before `## Your view`. That part of the user message already
  changes each round, so the cache loses nothing. All three requests go through
  `agent-request`, so one change covers them, and it renders for the audience as everything else
  does: `agent/weather.md`, with its `plain/` counterpart only if the wording needs to differ.
- **The GM** (`gm-messages`): the same line after `# Now:`. (The GM was removed on 2026-12-03.)
- **The scene judge** (`manor.judging.scene`): under `# The activity`, after `- Time:`, as
  `- Weather outside: ...`. This is where it matters most.
- **The other judges**, which have no time line today (tidy, find, find-person, read,
  portion, place-review, activity-check, steward, works and others): only those for which the
  outside might matter. The steward and the works judges probably; tidy and find-person
  probably not. Each one gets it with the same helper, the template-rendered line or nothing.
  Which ones is open (section 9); the first phase does only the scene judge.
- **Decision models** (traversal, between, relations): not at first. Their state is a
  structured record. Weather could be one field of it later, if a rule wants it ("a gate left
  open in a gale").

Knowledge and visibility: weather is public. Everyone sees the same line, and someone
indoors reads it as the weather outside. Someone who can't see (manor.core.physical) still
gets it: they can feel the cold and hear the rain, and the line is about the world, not their
view. Someone away from the map (travelling, a contact elsewhere) gets the weather at the
world's location, which is wrong when they are far away and acceptable for now.

## 8. Tests

On a fixture world, never a shipped one (`test/fixtures/weather.edn` with a small source file
of a few days, also under `test/fixtures/`):

- No `:weather`: the agent and scene-judge requests are exactly what they were. Compare
  with the request built from the same world without the key.
- With `:weather`: the line is present, in the user message and not in the system message,
  and filled in with values from the fixture source (temperature, the band from the same
  rendered template).
- Mapping: the hour chosen for a given clock time and offset; 29 February; the change of year;
  rounds of 30 minutes, 10 minutes and a day.
- Sun: sunrise and sunset fall in the right order and roughly where expected for a fixture
  date and place; the polar day and night case gives no times but doesn't fail.
- Worldfile checks: a missing source, latitude out of range and a bad offset are reported.
- The daily summary: written once a game day, on its first round and not again that day;
  replay reproduces it without a call; a failed call gives no "Lately" line and no error; a
  world without weather makes no call. The digest for a fixture date has the fixture's values.

## 9. Open questions

1. **Numbers in the Qing palace.** Words only for temperature (section 6). Whether judges
   there also get Celsius is decided after a real run.
2. **Which judges besides the scene judge.** Proposed: the scene judge first, then the
   steward and the works judges after a real run shows it helps.
3. **Change only.** Show the line every turn (proposed, simple and short), or only when it
   changes, with a "still" otherwise? The cache doesn't care either way.
4. **Fictional calendars.** None of the shipped worlds has one. When one does, map by the
   share of the year gone (day 100 of 360 reads day 101 of 365) and let the world name its
   season. Not built until needed.
5. **Generated weather** for a fictional climate with nowhere real to borrow from: a Markov
   chain over sky and precipitation classes, with monthly temperature means and a daily
   curve. Not built until needed.
6. **Forecasts.** A character could guess tomorrow's weather. A judge-given or engine-given
   forecast is a later idea; the data is there.
7. **Recent weather.** Settled: section 6a.

## 10. Build order

1. **Built.** `manor.weather` with the mapping and the words, the pack's `weather.edn` units, the fetch
   script, the two source files (with snow depth), suncalc in `deps.edn`, and the worldfile
   key and checks. Tests on the fixture (`test/manor/weather_test.clj`).
1a. **Built.** The daily summary: the digest, the template (and its pack variants), the step in
   `run-round!`, the `:weather/summarised` event and reducer, the mock's placeholder, and the
   "Lately" line.
2. **Built.** The line in agent requests (and the GM's, since removed); `agent/weather.md` and its `plain/` counterpart if
   needed; `docs/prompts.md` and `docs/scenario-authoring.md` updated.
3. **Built.** The scene judge.
4. **Built.** `:weather` in the six shipped worlds, and their mock days still pass.
5. A short real run (8 rounds, `:max-cost` 0.20) on `claudeworth` and on `palace-court`:
   read whether agents and the judge use the weather, and whether it distracts them.
6. More judges, according to the run.

## 11. As built

Phase 1, where it differs from or adds to the sections above:

- **Where the words live.** The bands, wording and units are `resources/weather.edn`, an EDN
  file, not a prompt template, with each pack's optional `weather.edn` merged over it map by map
  (`manor.settings/load-weather`, kept in the pack snapshot as `:weather`). Its short `{{key}}`
  texts (the line, the temperature, the wind bands, the snow lying) are filled the way templates
  are (`manor.prompts/fill`). Phase 2 may move the line's outer text into `agent/weather.md`.
- **The line ends with the snow lying,** as its own sentence after the light, in the pack's depth
  units: "Outside: 36°F (cold), overcast, a light north-westerly breeze; dawn (sunrise 08:09,
  sunset 15:51). Snow lying about 2 inches deep."
- **The sky when precipitation falls.** A precipitation code says nothing of the sky, so the
  sky then comes from the cloud cover in bands; codes 0–3, 45 and 48 name it directly. Freezing
  drizzle, freezing rain, freezing fog and snow showers have words of their own.
- **Gusts** are mentioned when they reach 40 km/h and are at least 1.6 times the wind.
- **Depth units:** inches are rounded to the half inch (written with ½), cun and fen to the
  whole fen (about 3.2 mm), centimetres to the whole centimetre; any snow at all shows as at
  least the smallest step.
- **Snow depth** is rounded to 0.01 m in the source files (the other fields as section 5 says).
- **A test source may hold only some hours,** as a map from hour of the year to row
  (`test/fixtures/weather-source.edn`); the shipped sources are vectors of the whole year. An
  hour the source lacks reads as no weather.
- **Pack-less worlds** read England's words, as they read England's everything else
  (`manor.settings/pack`); a pack without `weather.edn` reads Celsius and centimetres.

Phases 2 and 3:

- **The templates** are `weather/now.md` and `weather/lately.md` (agents, and then the GM; not under
  `agent/`, since the GM reads them too) and `judges/scene-weather.md` and
  `judges/scene-weather-lately.md` (the scene judge's list item). Each wraps the line, which
  `resources/weather.edn`'s `:text :line` writes without its "Outside:" now: the label is the
  template's. One text serves every audience; no `plain/` or `interpreter/` variant was needed.
- **One helper,** `weather/lines world now-template lately-template`, gives the rendered lines
  or nil. The "Lately" line reads `[:state :weather :lately]` (phase 1a's reducer fills it) and
  renders nothing when it is absent or blank.
- **In the GM's request** the lines go after the list of why it was called, as their own
  paragraph: "after `# Now:`" taken as after that heading's paragraph, since the reasons follow
  the heading on its line. The GM's world state already showed `[:state :weather]` (its settings)
  from phase 1; that is left as it is. (The GM and its request were removed on 2026-12-03.)
- **What counts as weather** is a `[:state :weather]` map with a string `:source`
  (`weather/settings`). The village scenario already keeps its own daily weather at
  `[:state :weather]` (a map with no source), which phase 1's `settings` took for this weather
  and on which the line threw; now it is ignored.
- **The test** (`weather-test/the-line-in-agent-and-scene-judge-requests`) builds each request
  from the fixture world and from the same world without `:weather`, and checks that the one
  without equals the one with its lines taken out (and, for the GM while it existed, the settings in its world
  state), so nothing else differs.

Phase 1a:

- **Where it lives.** The digest, the request, its check, the mock's placeholder, the two events
  and their reducers are in `manor.weather` (base: it knows no mechanic). The engine's part is
  `judges/ask-weather-summary` (the checked call, `ask-structured!`, on `:judge-model` or the
  run's model, logged as agent `"weather"`, role `:weather-summary` for the mock) and
  `run-weather-summary!` in `manor.engine.round`, right after the steward and before bridges,
  systems, the calendar and the turns.
- **Once a day, either way.** Both `:weather/summarised` (`:visible-to :operator`) and
  `:weather/summary-failed` (`:system`, with the reason) mark the day done, at the world's
  top-level `:weather-summary-day` as the steward's marker is kept: a failed day is not asked
  again, and has no "Lately" line (the failure also takes the previous day's text away, so a
  stale summary never stands for today). The text is at `[:state :weather :lately]` as section 6a
  says. Not skipped at the cost cap: like the steward, it is one small call a day.
- **The digest** (`weather/digest`) is metric, as the source is, and JSON in the user message:
  `today` and each day's `date` in the pack's prose date pattern (`clock/date-pattern`, so with
  the weekday in England), `lat`, `lon`, then per day `temp_min_c`, `temp_max_c`,
  `precipitation_mm`, `snowfall_cm`, `snow_lying_noon_cm`, `wind_max_kmh`, `gust_max_kmh` and
  `hours` (each kind of precipitation, or else the sky, in the pack's words, with its hours). Days
  the source lacks are left out (a test source has only some).
- **The units** are said by the words: `resources/weather.edn`'s `:summary :units`, filled with
  the temperature and depth units' `:called` names (`weather/summary-units`); the Qing pack writes
  its own (temperature and rain in words only, snow in cun and fen). The model converts. The
  template is `judges/weather-summary.md` with its tool `judges/tools/weather-summary.md`; one
  text for every audience, since only the judge model reads it.
- **The GM's world state** shows `[:state :weather]`, so the GM reads the summary there as well
  as in its "Lately" line. Left as it is, as phase 2 left the settings.
- **The transcript** needed nothing: the call shows as agent `weather`, and the events narrate.

Phase 4:

- **As section 4's table says,** with no deviation: `claudeworth`, `claudeworth-medium`,
  `claudeworth-small` and `lodge` read `weather/northants-1950.edn` at 52.3, -0.9, `"+00:00"`;
  `palace` and `palace-court` read `weather/beijing-1953.edn` at 39.9, 116.4, `"+08:00"`. No mock
  day needed changing: the mock policy ignores the line, and the summary's mock answer is the
  placeholder.
- **Checked by a mock run** of four rounds of each of `claudeworth` and `palace-court`. Claudeworth
  at 08:00 on 21 December 1904: "Outside: 24°F (freezing), clear, a light south-easterly breeze;
  dawn (sunrise 08:11, sunset 15:52). Snow lying about 1 inch deep." The palace at 08:00 on
  20 October 1784: "Outside: chilly, clear, calm; daylight (sunrise 06:30, sunset 17:27)." Both
  showed in agent requests, and as "- Weather outside: ..." in the scene judge's.

