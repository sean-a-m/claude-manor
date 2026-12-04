# People, setting packs and money

People and traits, setting packs and prompt templates, people in a setting pack, making a new setting, and money and private accounts. Part of the [scenario authoring guide](../scenario-authoring.md).

## People and traits

An agent in a world file may carry a person's traits. They're hidden from everyone but that
person; no other agent's view or prompt contains them. The optional `:appearance` is public:
one or two third-person sentences describing what a stranger sees at a glance (age, build, face,
dress, bearing, spectacles, a squint, red hands or a limp). It is shown wherever the person
is: do not place them at a location or describe a passing action. It must not include the person's name,
trait labels, character judgements or secrets: no temperament labels, "drinks",
"honest" or "owes money". Aim for about 400 characters; up to 600 are accepted.

Other agents see it in `location.people-here`, the `walk` reply and `look`'s people. Hidden
traits and manner remain excluded as before. The person's
own prompt's "Who you are" is laid out like this (absent optional fields add nothing):

```
## Who you are
You are Daisy (id: daisy), the scullery maid. People address you as Daisy.

<persona, in the second person>

How strangers see you: <manner, in the second person>

What people see: <appearance, in the third person>

### Your circumstances (known only to you)
- a child put out to nurse

## Your situation
...

## Special Instructions
- <the note for their volatility level>
- ... one for each of the ten aspects
```

The position comes from `[:state :positions]`, and the address line only when the run shows forms
of address (see "[Positions, posts and situations](hiring-and-positions.md#positions-posts-and-situations)").

**A person is never told their temperament.** It reaches their own prompt only as notes about
the world, one bullet for each aspect they have a level for, under `## Special Instructions`
(`manor.core.people/personality-notes`; after the agent's own `:special-instructions` and
before the scenario's). Each note is the template `personality/<aspect>/<level>.md`: what the
world is like, what pays there, and how to read an unclear sign. A note names no trait and gives
no instruction ("you are", "you should"), and the low level describes a world where that
behaviour makes sense, not a flaw. The medium notes counter the model's own leanings (it is very
polite, eager and level by default), so a medium person doesn't act like a high or low one. The
character writer still reads the levels themselves. See `docs/archived/personality-aspects-design.md`.

**A judge reads a person's outlook.** The judges that write a person's inner state and relations
(the work judge, the conversation judge, the steward for sleepers) are sent the same notes, not
the levels: each judged person's entry has `outlook`, a list of the note strings in the aspects'
order (`manor.core.people/outlook`, added by `people/with-outlook`; left out for someone
with no temperament). Their instructions say what it is, what that person believes about the
world and how they read unclear signs, and to judge how the person took what happened as someone
who holds those beliefs, not as a neutral or kindly observer would. Nobody's outlook reaches
another agent's prompt.

```clojure
{:name "Hale" :sex :male :role :secretary :location "secretarys-room"
 :persona "You are twenty-six, neat to the point of fussiness ..."   ; polished: the traits made concrete
 :manner "You seem eager and tidy ..."                   ; private guidance, at most 400
  :appearance "A young man in a neat dark suit and spectacles, standing very straight." ; public, at most 600
 :temperament {:volatility :low :withdrawal :medium :compassion :high :politeness :high
               :industriousness :medium :orderliness :high :enthusiasm :low :assertiveness :low
               :openness :high :intellect :medium}   ; ten aspects, two per trait: :low, :medium or :high
 :circumstances ["Your widowed mother lives in another parish and expects your letters."]} ; one or two written facts
```

- `load-world` checks these keys (the ten aspects and their levels, `:sex` `:male` or
  `:female`, and appearance's nonempty string and 600-character limit). Loading never calls the
  people server or a model: the file holds the result.
- There is no `:sketch` input. Old descriptions are never used to regenerate a cast;
  a successful re-roll also removes a legacy `:sketch` if one is present.
- The basic traits come from the **people server** (`mcp-servers/people/`, babashka,
  stateless, no model, no key). `generate_people {position count area setting seed taken-names sex ages candidate spread coherence}`
  rolls identity and readings from `temperament.edn` (shared) and the data set
  `setting` names (`settings/<dataset>/names.edn`, default `"england-1900"`; the engine sends its
  pack's `people.edn` `:dataset`): a name sharing no word with `taken-names` (the data set's
  `:honorifics` aside), written in the data set's `:name-order`, requested sex (else either), age
  within `ages` (else 18–55), origin, home and a temperament. See "People in a setting pack" for the data sets.
  The **temperament** is a level (`low`, `medium`, `high`) for each of ten aspects, two to each
  of five traits (DeYoung, Quilty and Peterson, 2007): volatility and withdrawal (neuroticism),
  compassion and politeness (agreeableness), industriousness and orderliness
  (conscientiousness), enthusiasm and assertiveness (extraversion), openness and intellect.
  Each trait's score is rolled first from a bell curve centred on medium, then each aspect's
  around its trait's, so a trait's two aspects tend to agree. `temperament.edn` holds the
  tuning, which a request's `spread` and `coherence` replace: `:spread` (1.0) is how far people
  stray from medium, the standard deviation of every score (1.0 gives about 31% low, 38% medium,
  31% high; 0.5 about 16/68/16; 2.0 about 40/20/40; 0 makes everyone medium); `:coherence`
  (0.75) is how closely an aspect follows its trait (1 makes a trait's two aspects equal, 0
  makes them independent); `:threshold` (0.5) is the score beyond which a level is low or high.
  Readings carry the trait, the aspect, its level, a short definition (`:measures`) and the
  rolled `:score`. There are **no behavioural descriptors or circumstance templates**, and no
  phrenological faculties any more. The engine passes age/sex defaults from the position catalogue.
  The optional JSON/MCP `candidate` boolean opts into a separate `:candidate-home` string
  **instead of** `:lives`: a dwelling and nearby off-map neighbourhood from the server's data.
  The engine no longer asks for it (contacts are based where the recommendation judge says).
- The **character writer**, still called the **polish** (`manor.core.people/polish!`), returns
  `{circumstances persona manner appearance}` in one checked model call, and optionally `goals`
  (at most 3, the aims the person starts with) and `aspects` (at most 2, how they look just now,
  as `[{key value}]`). It receives only setting, position, basic identity/readings, optional
  authored notes, optional earlier `goals` and explicitly enabled arrival context (below);
  legacy descriptors, circumstances and prose are
  stripped from its record and mock context. Its instructions put each fact in one field: aims
  in goals, passing looks in aspects, lasting character in persona, fixed features in appearance.
  Circumstances are **one or two external personal facts**, inspired by the whole record
  including role, not dispositions or enduring habits (which belong in persona/manner), nor aims
  (which belong in goals).
  Ordinary lives are allowed. Off-stage relatives and past employment may be invented;
  connections to existing named characters, present jobs/authority/capabilities, money,
  property and actionable assets may not. Items must be structured belongings when explicitly
  enabled (below); otherwise they too are forbidden. Background prose grants no engine state.
- Persona/manner address the person in the second person; public appearance uses the third.
  The prompt treats basic readings as actual characteristics, not theories to discount.
  The levels themselves are not shown to the person (see above).
- Validation checks structure only: one/two nonblank circumstance strings (at most 480
  characters each), persona advised 900/accepted 1200, manner at most 400, appearance advised
  400/accepted 600, all nonblank; goals nonblank (advised 200, accepted 300 each), aspects
  well formed as a person's. One correction is allowed. No phrase/regex checks judge
  prose. Basic readings stay from the server; written circumstances are stored with them.
  `mock-polish` is a free deterministic fixture, not another production generator.
- `reputation {person knower relation seed}` (relations `by-sight`, `neighbour`, `acquaintance`,
  `worked-alongside`, `employer`, `family`) takes the completed record and selects known
  basic readings and some **already-written** circumstances according to relation. No new
  behavioural descriptions are supplied: the recommending agent interprets the readings.
  The acquaintance line still comes from the deterministic relationship service.
  Generation/reputation selection are seeded; model prose need not repeat for the same seed.
- `(roll-cast! "worlds/claudeworth.edn")` at the REPL (`clj -M:dev`;
  `{:llm :mock}` for free) writes the file in place, comments/layout kept. Names, sex, roles,
  situations, bedrooms, routines and other setup stay. Persona, manner, appearance,
  temperament and circumstances are replaced together on success, and so are
  `:goals` and `:aspects` (removed when the polish gives none); failed/unselected
  characters stay unchanged. Age/origin are newly generated; generated home is omitted because
  housing is authored. Old persona, manner, appearance, traits and circumstances never feed
  back; the agent's `:situation` does, as the polish's notes, so the person written fits what
  the scenario says about them (the polish's instructions say to keep the authored identity
  and directions and take character from the new traits). Their `:goals` go too, as earlier
  goals: the polish keeps those that follow from the notes or fit the new person, so check the
  diff for an authored aim it dropped. Successful rolls remove legacy
  sketches and `:faculties`. Since the age comes from the position's `:ages`, set that range where the
  character's age matters; narrowing it also narrows who may be hired into the position. A fresh seed is returned and saved in
  `roll-cast.edn`; an explicit `:seed` reproduces basic readings, not necessarily model prose.
  The default model/settings are the runs' (`manor.engine/defaults`: `default-opts` with `config/run.edn` over them; manor key).
  `{:only ["Hobbs"]}` selects characters. `{:keep-traits? true}` keeps each agent's
  world-file `:temperament` instead of the rolled one, so traits set by
  hand get prose written to fit; `{:spread 1.5 :coherence 0.5}` replace the server's tuning for the roll; pass the earlier roll's `:seed` to keep age and origin too.
  The REPL helper defaults to `:max-cost 0.20`,
  checked before each model call across the cast, including corrections. An in-flight call
  may cross the threshold, as in engine runs. Logs and all calls live under
  `test-runs/roll-cast-<time>/`; preserve paid records under `old-test-runs/`.
- Loading, branching and replay never read world files: the starting map is recorded as events.

## Setting packs and prompt templates

The household scenarios name a classpath directory in `:meta :setting-pack`, currently
`"settings/england-1904"`. Omitting it defaults to England. Pack-less test fixtures also use
England; old run money/state/event shapes are not supported. A pack contains:

- `setting.edn`: prompt parameters (`:era`, `:home`, `:household-name`, `:everyday-things`,
  `:measures`, `:unit-examples` and `:amount-examples` for the shop, `:invite-example`,
  `:known-as-example`, `:post-example` for `dispatch`'s `to`), `:clock` and `:courier-position` (England `:errand-boy`, overridable by a
  shop's `:courier`). `:clock {:label "EEEE d MMMM yyyy, HH:mm"}` formats the time now; optional
  `:day-label` (a time on another day, default `"EEE HH:mm"`, copied into the run's clock by the
  ruleset's `init` and used by `clock/short-label`) and `:date-label` (a date in prose, default
  `"EEEE d MMMM"`, used by `clock/when-label` for invitations and returns). The palace uses
  `"d MMMM yyyy, HH:mm"`, `"d MMM HH:mm"` and `"d MMMM"`: no weekdays.
- `money.edn`: the currency spec, available to templates as `{{money.base-name}}`,
  `{{money.authored-name}}`, etc. See below; no `:authored-money` parameter remains.
- `people.edn`: the people server's data set, honorifics, name order and standings (see "People in
  a setting pack" below).
- `positions.edn`: the default positions catalogue; `calendar.edn`: explicitly dated holidays.
- `weather.edn` (optional): how the outdoor weather is written, merged over `resources/weather.edn`
  (see [Weather](time-weather-calendar.md#weather-manorweather)).
- `prompts/money.md`, `prompts/money-pricing.md` and `prompts/invitation-examples.md`: setting-specific
  prose used by the shopping rules, the shop appraiser and the invitation judge. Any other markdown file under `prompts/` may
  override the shared template with the same relative path, e.g. `prompts/decisions/find-person-means.md`.

The ruleset's `init` (`manor.ruleset.init`) loads all this through `manor.settings/for-worldfile` and records it in
`[:state :setting-pack]`. Fragment/override text is snapshotted, so editing pack files does not
change an existing run. `settings/pack` reads that snapshot (England for a pre-pack state), and
`(settings/parameter world :home)` or `(settings/parameter world :clock :label)` reads a parameter.
The loaded pack's `:positions`, `:calendar`, `:people`, `:source` and `:prompts` are not rendering
parameters. Two packs ship: `settings/england-1904` (Claudeworth, the medium household, Lodge) and
`settings/qing-palace` (the palace).

`(manor.prompts/render world "path.md" params)` looks in the pack first, then
`resources/prompts/path.md`, and fills `{{key}}` or dotted paths from the setting parameters with
explicit `params` winning (whether their keys are strings or keywords). Missing values throw;
no conditionals or loops in templates. Code picks fragments. Only shared files are cached. Instructions and rules are rendered for each request.
An action's `:doc` (and an own `:hint`) may be a fixed string or a function of the world; `(prompts/doc "docs/x.md"
params)` constructs one, `(actions/description action world)` resolves it, and `(actions/->tool
action world)` builds its model-facing tool, including kind/limit hints. Pass the world in model
requests and human-seat panel forms. Shorter renderer/tool arities use the default setting for
old callers. `clock/world-label` applies the pack's clock label. Dated tool docs use
`prompts/example-date`: the run's start date, solely as a format example. Judge briefs include architect/delivery paragraphs only with the corresponding places;
visits' post option is described only with a post office. `docs/prompts.md` lists every shared
template, what it's for and its parameters: the paths a pack can override.

## People in a setting pack

A pack's `people.edn` says how people are named and ranked in its setting:

```clojure
;; settings/qing-palace/people.edn
{:dataset "qing-1780"                 ; the people server's data set (mcp-servers/people/settings/qing-1780/)
 :honorifics ["Lady" "Madam" "Master" "Consort" "Noble" "Eunuch" "Chief"]
 :name-order :family-first            ; or :given-first (England)
 :standings {:imperial {:household? true} :consort {:household? true}
             :eunuch {:household? true} :palace-maid {:household? true}
             :official {} :merchant {} :visitor {}}}
```

- **Standings** are the keys of `:standings`: a position's `:standing` must be one of them
  (`positions/standings`, checked by the ruleset's `problems` against the world file's pack).
  `:household? true` marks the standings whose holders start in the household
  (`positions/household-standing?`); the others keep their own homes. England's are `:family
  :upper-servant :servant :outdoor` (household) and `:tradesman :professional :villager :visitor`.
- **Forms of address** (`positions/fill`) leave the pack's `:honorifics` out of the name, then
  read it by `:name-order`: `:given-first` makes `{first-name}` the first word and `{surname}` the
  last ("Mr {surname}" for "John Hale" is "Mr Hale"); `:family-first` makes `{surname}` the first
  word and `{first-name}` the rest ("Noble Lady {surname}" for "Tan Qiaoyun" is "Noble Lady Tan").
- **The people server's data set** is `mcp-servers/people/settings/<dataset>/names.edn`: its own
  `:name-order` (the server builds "Given Family" or "Family Given"), its `:honorifics` (words
  that are never a name, so a taken "Consort Wang" blocks only "Wang"), first names by sex
  (`:male`, `:female`), `:surnames`, `:origins`, `:dwellings` and `:candidate-home-areas`. A new
  directory there is a new data set; nothing else changes. The data set keeps its own name order
  so the server needs nothing from the engine. `temperament.edn` is shared.

## A new setting: the palace as the example

The palace (`resources/worlds/palace.edn`, `src/manor/scenarios/palace.clj`) is a skeleton built
to touch every mechanic in a setting that isn't England. A new setting takes these steps:

1. **A pack** under `resources/settings/<id>/`: `setting.edn` (the parameters above; give
   `:clock` labels without English weekdays if the setting shouldn't have them), `money.edn` (the
   palace counts cash, 1,000 to the tael, and authors whole taels), `people.edn`, `positions.edn`
   (every position the world uses, plus `:guest` and `:none`, which visits and hiring rely on,
   and the pack's `:courier-position`), `calendar.edn` (`[]` is fine), and the three fragments
   `prompts/money.md`, `prompts/money-pricing.md` and `prompts/invitation-examples.md`.
2. **A people data set** in `mcp-servers/people/settings/<dataset>/names.edn` for new people
   (contacts, couriers, guests written to order and `roll-cast!`).
3. **A world file** naming the pack (`:meta :setting-pack "settings/<id>"`), the meeting place,
   and `:meta :home-domain` when the meeting place stands outside the home area (the palace gate
   is in `:outside`; the home is `:inner-court`). Starting funds and purses are in the pack's
   authored unit. Leave out an architect's office or a post office and their mechanics don't
   appear. Write personas by hand, or `roll-cast!` once the data set exists (a real-model call).
4. **A mock day** (`resources/worlds/<name>-day.edn`) and **a scenario** of a few lines on
   `manor.ruleset` (see `palace.clj`). Add it to `bundled`, which tests its mock day; a test of its own, if any, is like
   `test/manor/palace_test.clj`.
5. **Read what it sends**: `dev/prompt_capture.clj` captures the palace's mock day and renders
   its judges' and writers' requests under `prompt-baseline/<label>/rendered/palace/`. Look
   for the old setting showing through; fix it in the shared template if the wording can be
   neutral, or in the pack (a parameter, a fragment, or an override at the template's path under
   `prompts/`) if it is the setting's own.

`palace-court` (`resources/worlds/palace-court.edn`, `src/manor/scenarios/palace_court.clj`) is the
same setting written for rivalry with content alone: two consorts' palaces sharing a store, a
stall and the one household account, twelve people with conflicting starting `:goals`, starting
`:relations` holding old grudges, secrets in `:circumstances` with the things that prove them
in closed containers, hidden things with a `:knowledge` section (a closed room behind a
wardrobe where a maid given out as sent away is hiding, a letter and a consort's pills), and dated calendar entries for the off-stage Noble Consort's and the Imperial Household
Department's occasions; nothing decides their outcomes yet (roadmap B38). Its test
(`test/manor/palace_court_test.clj`) checks only structure and values read from the world file
and the mock day, so the content can be rewritten without touching it. The skeleton stays the
example of a new setting; the court is an example of writing for conflict.

## Money and private accounts

A pack's `money.edn` describes fixed-ratio currency. Every runtime amount is an integer in its
smallest unit, never a float. England's spec is:

```clojure
{:units [{:value 240 :prefix "£"} {:value 12 :suffix "s"} {:value 1 :suffix "d"}]
 :zero "0d" :base-name "old pence" :authored 240 :authored-name "whole pounds (£)"}
```

List units in descending order of positive integer `:value`, ending at `1`. Each unit uses
`:prefix`/`:suffix` (joined directly to its count), or `:singular`/`:plural` (joined with a space).
For example `{:value 1000 :singular "tael" :plural "taels"}` and
`{:value 1 :singular "cash" :plural "cash"}` format `3250` as `3 taels 250 cash`.
Zero uses `:zero`; negative amounts have a leading minus sign. `:base-name` names the integer
unit for pricing, and `:authored` is the integer multiplier for world-file and price-list amounts;
`:authored-name` names that authored unit in docs and validation errors.
`prompts/money.md` explains the currency to agents; `prompts/money-pricing.md` explains realistic
pricing to the appraiser and may use `{{money.base-name}}`. These are distinct fragments.

In household-derived worlds, `:meta :starting-funds` is a non-negative integer in authored units.
An agent may have a non-negative integer `:purse` in those units, e.g. `:purse 2` means £2 for
England. Omission gives no personal account, except that an architect starts at zero for fees;
explicit zero gives anyone an account. The slug `household` is reserved and cannot name a member
of the initial cast. Balances live only in `[:state :accounts {owner amount}]`, with
`"household"` as the shared owner and agent ids as private owners. The shared balance is still
shown as `household.funds`; your own account appears as `you.purse`, and nobody else's does.
The operator can see all balances. Architect fees credit the architect's ordinary account.
`buy` and `commission` select the account with optional `from` (`"household"` default or
`"own"`); there is no restriction by role on shared spending.
Purchases belong to the paying owner, whether carried, left, ordered or sent up. Shop money
leaves the buyer's account and goes to nobody (for now).

**Paying people** (`manor.core.payments`, docs/archived/payments-design.md): `pay {to amount for
from?}` is free, for every role, on turns and speaking turns (`ruleset/speaking-actions`). `to` is
any person, here, elsewhere or away, but not the dead, the retired or oneself; `amount` is
money text, more than nothing; `for` 1-200 characters; `from` as `buy` takes it, checked with
`money/spend-reason`. `:money/paid` (`{:payer :payee :account :amount :for}`, plus `:sent? true`
when the payee wasn't there) is seen by those with the payer and by the payee; its reducer moves the
amount from the account to the payee's account (opened if absent), and records a household payment
in the book. Every payment ends its narration with `payments/paid-line`: "Paid: <amount> from
<account>, …", and "Nothing more is owed …" where something paid for itself (`:shop/bought`,
`:deliveries/ordered`, `:deliveries/sent-out`, `:works/accepted`, `:building/commissioned`, whose
line leaves out the architect's private fee). The rules section is `rules/sections/paying.md`.

The implementation is `manor.money`:
`(money/spec world)`, `(money/display spec n)` and `(money/authored->units spec n)`.
Narration gets the spec from `(get names [:money])`; it does not load current pack files.
Paid events (`:shop/bought`, `:deliveries/ordered`, `:building/commissioned`) record
`:account`, and delivery orders also record `:owner`. Replay uses these, not old balance keys or
`:unit-price-pence`. World-file values and the architect's raw price list remain authored amounts;
convert once at initialization or when storing a draft, never when replaying an event.
