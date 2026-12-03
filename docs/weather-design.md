# Weather: the outdoor conditions, hour by hour

**Status:** proposal, 2026-12-03. Not built. The source data was checked by hand (section 3).

## 1. What it is

Every agent prompt, the GM's and the judges that reason about a scene show one short
line with the weather outside now: temperature, sky, precipitation, wind and whether
it is light. It adds character and gives judges something to reason from ("cold enough
for the pond to ice", "too wet to cut hay"). It is an experiment.

What the user decided:

- **Read only.** Weather changes no state and drives no mechanic. Agents, the GM and the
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
from the 30th to 4 January, then a thaw on the 5th. The ERA5 data doesn't say how deep it
lies: the line reports what is falling, and a judge infers snow on the ground from the recent
weather (open question 7).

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
 :fields [:temp :precip :snow :cloud :wind :gust :wind-dir :code]
 :hours [[1.2 0.0 0.0 100 14 27 230 3] ...]} ; 8,760 or 8,784 rows, hour 0 = 1 January 00:00 UTC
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

Whether the numbers are shown as well as the words is open (section 9): a model reads "2°C"
easily, but a character in 1904 doesn't think in Celsius. Showing both and letting the agent
use the words is the default proposed.

## 7. Where it goes

The line changes at most every hour, so it goes where the request already changes every round:
**after the cached part, beside the time.** It never goes in a system message.

- **Agent turns, speaking turns and asked answers** (`manor.engine.prompt/agent-request`): a
  line under `# Now: <time>`, before `## Your view`. That part of the user message already
  changes each round, so the cache loses nothing. All three requests go through
  `agent-request`, so one change covers them, and it renders for the audience as everything else
  does: `agent/weather.md`, with its `plain/` counterpart only if the wording needs to differ.
- **The GM** (`gm-messages`): the same line after `# Now:`.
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

- No `:weather`: the agent, GM and scene-judge requests are exactly what they were. Compare
  with the request built from the same world without the key.
- With `:weather`: the line is present, in the user message and not in the system message,
  and filled in with values from the fixture source (temperature, the band from the same
  rendered template).
- Mapping: the hour chosen for a given clock time and offset; 29 February; the change of year;
  rounds of 30 minutes, 10 minutes and a day.
- Sun: sunrise and sunset fall in the right order and roughly where expected for a fixture
  date and place; the polar day and night case gives no times but doesn't fail.
- Worldfile checks: a missing source, latitude out of range and a bad offset are reported.

## 9. Open questions

1. **Numbers or words only?** Proposed: both (section 6).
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
7. **Snow on the ground.** The hour's line says what falls, not what lies. A judge given
   only "overcast, −1°C" the day after a snowfall doesn't know about the snow. One option:
   a second phrase from the last few days of data ("snow has fallen in the last two days";
   "hard frost for a week"), still computed from the file and still outdoor weather only.
   Proposed for phase 1, since the snowy year is chosen for it.

## 10. Build order

1. `manor.weather` with the mapping and the words, the fetch script, the two source files,
   suncalc in `deps.edn`, and the worldfile key and checks. Tests on the fixture.
2. The line in agent requests and the GM's; `agent/weather.md` and its `plain/` counterpart if
   needed; `docs/prompts.md` and `docs/scenario-authoring.md` updated.
3. The scene judge.
4. `:weather` in the six shipped worlds, and their mock days still pass.
5. A short real run (8 rounds, `:max-cost` 0.20) on `claudeworth` and on `palace-court`:
   read whether agents and the judge use the weather, and whether it distracts them.
6. More judges, according to the run.
