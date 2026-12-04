# Visits and sending for people

Visits (`manor.features.visits`) and sending for people through contacts (`manor.features.contacts`). Part of the [scenario authoring guide](../scenario-authoring.md).

## Visits (`manor.features.visits`)

[visits-design.md](../archived/visits-design.md), phases 1 to 3: guests **in the world**
(villagers, someone sent for still about) invited to the house for a date and time, who make their own
way, and guests **from elsewhere** (away agents), who arrive at the meeting place at the time and
go with `take-leave`. Which kind a guest is, is decided when the visit falls due: are they active
or away? An inviter who describes someone (`invite`'s `person`) has them settled by the
invitation judge, which matches someone in the world or writes someone new.

- **Its parts**, listed by `manor.ruleset/scenario` (a scenario of its own lists the same):
  `(visits/actions scenario)`, `invite` and one `take-leave` for anyone from elsewhere (guests and people sent for);
  `visits/adjudicators`, the invitation judge (`:visits/invitee`, with its mock);
  `(visits/system scenario)`, the `:visits/tick` system (after deliveries'); `visits/commands`;
  `visits/authored-hook` in `:on-start`; `visits/calendar-owner`; and the config in
  `[:state :visit-config]`, from `visits/starting-config`. It needs the meeting place. The scenario needs a clock, a `:guest`
  position for people made new (the catalogue has one), and `:calendar` for the guests' and hosts'
  entries (without it, visits still run but nobody's calendar shows them). Its `:observe` should
  call `(visits/add-to-view view world id)`, and its `:hibernate` should leave out anyone
  `visits/keeps-awake?`. Every ruleset scenario has it (Lodge too, without a calendar), and
  the ruleset's `rules` add the invitation paragraph (`visits/rules`) when the config is there;
  its sentence about the calendar is left out when there's no calendar.
- **Config:** `visits/default-config`, then `{:house <world file :meta :name>}`, then the
  scenario's `:visits`, then the run option `:visits`, merged in that order (`:lead-hours` key by
  key):

  ```clojure
  :visits {:lead-hours {:in-person 0 :messenger 1 :post 3}  ; shortest gap from sending to expected
           :from-away-hours 24  ; added to an invitation's lead time when the guest is away
           :wake-from "06:00"   ; a guest is kept in play from this time on the visit's day
           :lapse-hours 3       ; ... and is no longer expected this long after the time
           :house "Claudeworth Manor"}
  ```
- **The record** in `[:state :visits]`, by id (`"visit-1"`, …): `:guest` (an agent id), `:host`
  (nil when arranged by the operator, or authored), `:by` (`:in-person`, `:post`, `:messenger`,
  `:operator`, `:authored`, or `:sent-for` for a contact sent for, below), `:via`, `:at` (the ISO time given), `:arrive` (its round), `:deliver` (the round the
  guest is told), `:wake` (the round from which they're kept in play), `:stay`, `:reason`,
  `:bedroom`, `:known-to` (arranged visits), `:situation` (a visit by `:sent-for` of someone
  from elsewhere: theirs on arriving, in place of `returning-situation`), `:told?`, `:reminded?`, `:arrived` (the round it
  became `:here`), `:from-away?` (they arrived at the meeting place) and `:status`: `:scheduled` →
  `:here` → `:ended`, or `:lapsed` / `:cancelled`. The operator sees it in the world state.
- **`invite {by, who | person, date time stay reason? via? bedroom?}`** is once a turn. With `who`
  (an id) it's free and calls nothing; with `person` (at most 300 characters, who they are in the
  inviter's words) its `:run` asks the invitation judge (see [Actions](actions-and-models.md#actions)). Exactly one of the two. Its tool description and `visits/rules` tell inviters to give
  the person's name whenever they know it, with how they stand to them ("my father, Sir Henry
  Vane", not just "my father"); a description without a name is still accepted. Checks are
  structural, with reasons that say what to do: the guest exists, isn't you, dead, retired, or
  someone of the household who is at home (`positions/household-member?` and active: "they live
  here"; the son away at school can be invited home); `in-person` needs them here with you; `post`
  needs a place with the `:post-office` service (no hours check); `messenger` needs `via` here
  with you, anyone but yourself, the invitee included; `date`/`time` parse and are at least the
  channel's lead time from now, plus `:from-away-hours` when the guest is away ("by post, the
  earliest they can be here is Saturday 15 October, 23:00"); `bedroom`, if given, is a
  location in the household's home area, of any kind (the same rule as hiring).
  `who` isn't checked against whom the inviter knows. With `person`, the checks that
  need the guest (in person, the lead time from away, "they live here") wait for the judge. Its
  reply says who is expected when, or for someone described why nothing is arranged. Events: `:visits/scheduled` (operator-only, the record), the host's calendar entry at once, and
  one per channel: `:visits/invited` (in person, seen by both), `:visits/posted` ("posts a
  letter", seen by those present, no contents) or `:visits/entrusted` (the message, seen by the
  inviter and the messenger).
  In person needs speech and a conscious guest who can hear. With speech impeded, only muffled
  noise is emitted: no visit or calendar entries are made, and the reply says no invitation was
  arranged (with `person`, no judge is called). Disabled speech is refused before the judge is asked.
  Post and messenger retain their existing abstract message handling. In-person invitations are
  heard; posting and entrusting are sight-filtered for their existing audiences.
- **The invitation judge** (`manor.features.visits.judge`, task `:visits/invitee`, tool
  `invitee`) is one checked narrow call, built like the find judge. Its request
  (`invitation-request`) holds the inviter's own context (name; age when known, their `:age` or
  their position's when its `:ages` are fixed; sex; position title; persona as `nature`;
  situation; last 15 notes; and their last ten narrated lines from the `recent` service), the
  description and `reason`, and `people` (`judge/people`), each person once: `your-guests` (the
  inviter's own guests, with situation and `known-as`), `known` (everyone active, the inviter's
  household away members, the away people they've met and the contacts recommended to them:
  id, name, position title, where they live) and `others` (everyone else not retired:
  only id, name, `from` and public `known-as` (plus `dead: true` when applicable), so another inviter's guest is matched without
  anything of who invited them, when or why). It answers `{existing id}` (a listed id), `{new
  {name sex age from known-as situation}}` (`judge/new-person-fields`' limits; a listed person's
  name is refused, "answer existing") or `{impossible reason}` (≤ 300). A bad answer is sent back
  once; a second fails the call neutrally ("The enquiry failed; try again later.", an
  operator-only `:adjudication/failed`, no other events). Its instructions say to decide who is
  meant, never willingness, and to answer impossible only for physical impossibility (dead, or
  the inviter), never for unlikelihood, rank, distance, inconvenience, propriety or
  unwillingness; that's prompt guidance, and code checks only the answer's shape. `existing`
  invites that person (all of `invite`'s checks, on the world when the call's done); `new` is
  checked first (not in person, and the lead time from away), then written in the same call
  (`write-new-person`) and made an away agent (`away-guest-events`) before the visit is
  scheduled, all from the recorded result; `impossible` replies with the reason and schedules
  nothing. `judge/mock-judge` stands in under `--mock`: the inviter's own name is impossible, a
  listed person whose surname or `known-as` the description contains is them, anyone else is new.
- **Telling** is for guests in the world. In person, or when the invitee carries their own
  message, the guest knows at once. Otherwise at `:deliver` (now plus the lead time) the tick sends
  `:visits/delivered` to the guest alone, if they're about ("A letter comes from Lord Claudeworth:
  …", or by messenger "A message comes from Lord Claudeworth (sent with Hale): …", which doesn't
  say the messenger came) with their calendar entry. An away guest is told nothing.
- **Calendar entries** (`<visit-id>-host`, `<visit-id>-guest`) are written from the record and
  managed by visits, which keeps every id starting `visit-` for itself (see [Calendar](time-weather-calendar.md#calendar-manorcorecalendar)): the host
  side goes to the inviter only, or an arranged visit's `known-to` (default nobody); the guest
  side goes to a guest in the world from when they're told, saying where to come (the meeting
  place's id). Nobody else is told. They're never marked reviewed.
- **The tick**, before turns, takes visits in id order, each step on the world the previous left:
  tell at `:deliver`; the first time a visit keeps a guest with a routine in play, free them if
  hibernating and send a private `:visits/reminded` ("You have an engagement: Claudeworth Manor at
  10:00 (Lord Claudeworth's invitation)."); a told guest in the meeting place's walking area
  (`space/area`) from an hour before the time is `:here`; an **away guest** at the time arrives at
  the meeting place (below); a `:here` guest from the village no longer in, or heading to, that
  area has `:ended` (a guest from elsewhere only once they're no longer active); a guest who is
  about and hasn't come `:lapse-hours` after the time, or is dead or retired, has `:lapsed`. An away guest
  never lapses: they wait to arrive. Status events are operator-only.
- **Arriving from elsewhere.** When an away guest's visit is due and the run is under its agent
  cap (`arrivals/room-for-arrival?`; else they wait), and movement and consciousness permit
  (`arrivals/can-arrive?`; disabled movement or unconsciousness waits, impeded movement does not),
  `arrivals/arrival` brings the same agent back to
  the meeting place (`:people/returned`, `:system`) and the tick emits `:visits/arrived`, seen by
  those at the meeting place, the host wherever they are, and the guest: "A visitor arrives at the
  Carriage sweep: Mr Arden (mr-arden), a curate from Ely." (with their public `:known-as`), or for
  someone of the household "Master Claudeworth (master-claudeworth) arrives at the Carriage
  sweep." There's no house-wide bell. A named `bedroom` is theirs (`positions/bedroom-assigned`). A
  contact from elsewhere sent for before, or a courier (known by `visitors/contact-of` or
  `[:state :couriers]`), invited as a guest gets a short situation from their record in place of
  the one they came with before ("You are Pat Ellis, of Ely, cook seeking a place. You have been to
  Claudeworth Manor before." or "…; you carry for the General store."). Someone dismissed (role
  `:none`) gets "You are Pat Ellis. You have been to Claudeworth Manor before."; anyone else keeps
  theirs, as does someone coming back when they said they would (`:by :returning`). A visit by
  `:sent-for` brings its own situation (contacts'), and someone sent for who comes for the first
  time brings their first-arrival belongings (`arrivals/first-arrival-events`). A courier staying as a guest isn't given deliveries' courier situation when a
  delivery comes. A guest in the world who goes away
  before the time arrives this way too. Another visit of theirs falling due while they're here
  from elsewhere (two due in the same round, say) is `:here` at once, with no arrival and no
  letter, and its named bedroom is theirs; they aren't told of it while they stay.
  Death ends a stay and lapses scheduled visits; it never permits another arrival. Arrival and
  departure audiences are sight-filtered (the arriving/leaving person still knows), and departure
  sightings never add memories for blind or unconscious witnesses. `take-leave` also refuses
  disabled movement or unconsciousness. Couriers share these movement constraints. Starting dead overrides `:away?`.
- **Views** (`add-to-view`): while a guest's visit is `:here`, `you.visit` shows their newest
  one, to them alone: `{:host "Lord Claudeworth" :invited-for "a week" :reason … :arrived "Fri
  19:00" :bedroom "blue-room"}` (no `:host` for an arranged visit). A guest from elsewhere who is
  here (`from-elsewhere?`) sees the house's bedrooms under `household.bedrooms`, as the household
  does; all active assigned sleepers are listed, including guests. These lists may reveal even
  secret visitors; invitation and calendar privacy is otherwise unchanged. `away-acquaintances`
  lists the people the viewer has met who are away now, with where they parted (`space/away-acquaintances`), so they can be invited by `who`.
- **`take-leave`** (final) is the one for everyone: for someone dismissed, from anywhere with no
  return (`dismissed-leave-events`); for a guest or someone sent for from elsewhere, anywhere in the house's area, it emits `:people/departed` towards where they
  live (their `:lives`, else their contact's `:based`) and ends their `:here` visits. They're away again and can be invited
  again, coming back as the same agent with their memories. With `return-date` and
  `return-time` (checked by `arrivals/return-reason`), a new visit is scheduled from their newest
  one here: same host, `:by :returning`, `:returning? true`, told at once, with calendar entries
  for both sides; they arrive at the meeting place then like any away guest, keeping their own
  situation. There's no `send-away` for guests; contacts' is for people sent for.
- **Away agents** come from three places (contacts make the third), and only contact records are
  ever evicted, never agents:
  world-file characters with `:away? true` (see [World files](world-files.md#world-files-manorcoreworldfile)), and **someone new**, made from the
  fields `visits/new-person-keys` (`name sex age from known-as situation`). `(write-new-person world
  services fields)` is the I/O, for an action's `:run` or a system's `:compose`: the people server's
  record for that sex and exact age, with the name kept and `:lives` set to `from`, then
  `people/write-person` with `situation` as the polish's notes. `(away-guest-events scenario world
  p fields)` turns its result into events, all `:system`: the spawn as a `:guest` (no household),
  `:agent/updated` with `:lives`, the public `:known-as` and `:age`, and `:people/departed`. Returns
  `{:id :events}`. Everything is recorded from the call's result, so replay never calls out.
- **The operator.** The scenario's commands `schedule-visit {who date time stay reason? bedroom?
  known-to?}` and `cancel-visit {id}`, `(engine/command! run :schedule-visit spec)` (REPL:
  `schedule-visit!`, `cancel-visit!`), queued between rounds; a refusal comes back with the
  reason, the arguments checked by a schema with the invitation's limits on `stay` (1–200
  characters) and `reason` (at most 300). `who` is anyone in the world: someone about is told at
  once (their calendar entry: "You mean to call at …"), except a guest already staying from
  elsewhere, who gets neither `:told?` nor a guest entry. Someone away arrives at the time told
  nothing before. In-person invitations and carrying their own message still tell a staying
  guest at once. The house's side is known only to `known-to` (default nobody). The only lead
  time is the next round. Only a `:scheduled` visit can be cancelled; its entries are cancelled
  with it.
- **Authored visits** are a world file's top-level `:visits`, passed through `load-world` to
  `:init` like `:calendar`:

  ```clojure
  :visits [{:who "master-claudeworth" :date "1904-12-20" :time "14:00" :stay "the Christmas holidays"
            :reason "Home from Eton at the end of the Michaelmas half."   ; optional
            :bedroom "sons-room" :known-to ["lord-claudeworth" "lady-claudeworth"]}]   ; optional
  ```

  At a fresh run's start, after the cast (away characters included), the final `:start` clock and
  the calendar, visits' `:on-start` hook makes each in order (`visits/authored-events`) with the operator's
  checks and events, `:host` nil and `:by :authored`: someone about is told at once in their
  calendar, someone away arrives at the time told nothing before, and `:known-to` (character ids,
  default nobody) get the host's entry. `:who` is a character id, never a name or someone new; the
  keys are only those above. Valid visits strictly before the final start time (after a `:start`
  override) are skipped; equality is allowed. There is no catch-up or reconstruction of a stay,
  even if it would still have continued. All entries are validated before skipping: malformed
  dates, unknown ids or keys, and other invalid fields still fail. Claudeworth's `:leave-out`
  drops visits for left-out characters and removes their ids from `:known-to`; genuinely unknown
  ids and malformed audiences are still errors. Any problem stops
  initialization with every bad visit listed by its place in the vector ("bad :visits in the world
  file:\n- visit 2 (Mrs Bell): no one has the id Mrs Bell"). Load and branch replay the recorded
  events and never make them again. Map export (`map.edn`) leaves `:visits` out, as it leaves out
  `[:state :visits]` and the managed entries: a run started from an exported map has no authored
  visits unless they're added back by hand. The medium household's son comes home this way.
- **Hibernation guard.** `(visits/keeps-awake? world id)` is true from `:wake` (`:wake-from` on the
  visit's day, or the day before when the visit is earlier than `:wake-from` plus their journey to
  the meeting place and an hour, as for a 01:00 visit), once told, until the visit arrives, and
  all the while it's `:here`. Claudeworth's `hibernate` returns nil while it's true, so the
  ordinary `occupation/free` wakes them. Once the visit ends or lapses, hibernation resumes as usual.

## Sending for people (`manor.features.contacts`)

[sending-for-design.md](../archived/sending-for-design.md) (it replaced the candidate pool of
[people-and-hiring-design.md](../archived/people-and-hiring-design.md) and the separate trades path of
[trades-design.md](../archived/trades-design.md)). There is one path for staff, tradespeople, craftsmen,
merchants and anyone else who isn't already in play:

1. **Asking.** Someone asks someone who might know, and they call `recommend {wanted for}`, with
   who or what is wanted in their own words. The **recommendation judge** says whom it means:
   someone on the map, a contact made before, or someone new from elsewhere (written by hiring's
   people writer, with first-arrival belongings in a scenario with items). Both learn a
   **contact**; nothing fixes whether it's for a place or a job.
2. **Sending for them.** `send-for {id about?}` (free, also on speaking turns) is a visit by
   `:sent-for` (Visits, above) expected `lead-hours` (2) later. Someone on the map is told and
   comes if willing; someone from elsewhere arrives at the meeting place through `arrivals/arrival`,
   with the arrival situation `situations/sent-for.md` and, the first time, their belongings (a
   written character carries the reference marker `:contact-id`: see [Hiring](hiring-and-positions.md#hiring-making-people-arrivals-offers-and-posts)).
3. **Settling it** when they're here, whatever was first asked: a place with `engage`
   (`accept-place`, `decline-place`), a work with `order-work` ([Works](works.md)), a small job with
   `spend-time`, or nothing (`send-away`).
4. **Leaving.** The visitor decides, with visits' `take-leave` (optionally with a return time).
   Nothing sends them home by itself; someone staying the night may sleep at the world's lodging
   (`:lodging true` locations; see [Positions, posts and situations](hiring-and-positions.md#positions-posts-and-situations)). Taking a place ends the visit.

The rules section is `contacts/rules` (`rules/sections/sending-for.md`, with `lead-hours`), one
section in every ruleset world, covering all four steps, papers and belongings.

- **Its parts**, listed by `manor.ruleset/scenario` after hiring's and visits': `(contacts/actions scenario)`,
  `recommend`, `send-for`, `engage`, `accept-place`, `decline-place` and `send-away`, and
  `contacts/adjudicators`, the recommendation judge (`:contacts/recommendation`, with its mock). The world's positions need a `:caller` (both setting
  packs' catalogues have one; hiring refuses it as a post). Its `:observe` should call
  `(contacts/add-to-view view world id)`. Every ruleset scenario has it, and the ruleset's
  `rules` add its section (`contacts/rules`).
- **The record** in `[:state :contacts]`, by id (`"contact-1"`, …, numbered by
  `[:state :contact-count]`): `:agent-id`, `:name`, `:line` (what they do or seek, plainly: the
  judge's, or the position title, lower-cased, for someone on the map), `:known-to`, `:wanted`
  (knower id → the latest `wanted` they were recommended this contact for; a later
  recommendation to the same asker replaces it), `:created`, and either `:local? true` with
  `:works-at` (the name of their position's first `:workplace`) for someone on the map, or
  `:based`, `:known-as` and the people server's `:record` for someone from elsewhere (with
  `:pending-belongings` until they first come, in a scenario with items: see [Hiring](hiring-and-positions.md#hiring-making-people-arrivals-offers-and-posts)). At most
  `contacts-limit` (40); a new one evicts the oldest from elsewhere who isn't about or expected
  (`:contacts/evicted`; their away agent stays), and with none to evict a recommendation with
  `wanted` is refused.
- **`recommend {wanted for}`**: `wanted` is 1-120 characters, who or what is wanted in the
  recommender's words ("a servant wanting a place", "a carpenter to mend a door"). The
  person asking (`for`) must be someone else, present (`hiring/recipient-reason`); then its `:run`:
  the recommendation judge, then for someone new `people/person-record` (position = the judge's
  line, the judge's sex and age, living where they're based) and `people/write-person` (the
  judge's situation as notes, and in a scenario with items first-arrival belongings with
  `:arrival-context {:kind :sent-for :line :wanted}`), and for anyone from
  elsewhere the people server's reputation (`acquaintance`, cached per recommender). Events, on
  the world when the call's done: for someone new, their away agent (`:agent/spawned` with role
  `:caller`, `:agent/updated` with `:lives`, `:known-as` and `:age`, `:people/departed`, and
  `:contacts/purse-given {id amount}` when the judge gave a purse, whose reducer sets their account
  to it; all `:system`); `:contacts/made` (`:system`) for someone new or someone on the map the first time;
  `:people/reputation-known` (the recommender only, not for someone on the map); and
  `:contacts/recommended` (both; `:asker` the `for` and `:wanted`, which the reducer records),
  whose narration gives the contact id and how to send for them. `impossible` replies with the
  reason and makes nothing.
- **The recommendation judge** (`manor.features.contacts.judge`, template
  `judges/recommendation.md`, tool `recommendation`) is one checked narrow call built like the
  invitation judge. Its request holds the recommender (`visits.judge/inviter`), `wanted`, `local`
  (active people not of the household whose role isn't `:none`, `:guest` or `:caller`: id,
  name, position title, `works-at`) and `contacts` (contacts from elsewhere whose person isn't
  dead or retired and holds no post other than `:none` or `:caller`: id, name, line, based,
  known-as only, never who knows them). It answers `{existing id}` (an id from either list),
  `{new {line sex age based known-as situation purse?}}` (`judge/new-fields`; the people server
  names them) or `{impossible reason}`. `purse` is optional money text (at most 40 characters) for
  someone who'd carry money to trade with (a seller's change, a dealer's money to buy with): read
  with `money/parse`, it must come to more than nothing and at most `judge/max-purse` (50) authored
  units (£50, 50 taels), and becomes their account when the contact is made
  (docs/archived/selling-design.md 4). Its instructions, not code, read whether `wanted` is a place in
  service or a job: for a place it never picks someone in `local`; it decides who is meant, never
  whether it'll happen. Code checks only the shape; a bad answer is sent back once, then the
  call fails neutrally. `judge/mock-judge`, a stand-in and no reader of prose: a contact whose
  line, or a local person whose position, `wanted` contains is them; if `wanted` contains a
  catalogue position's title, a listed contact with the line "<title> seeking a place", else
  someone new from Ely of that position's sex and youngest age with that line; anyone else is
  new, from Ely, with `wanted` (less an article) as their line, and a purse of one authored unit
  when that line has a word starting "sell" (`people/mock-seller?`).
- **`send-for {id, about?}`** is free (also on speaking turns): `id` is a contact's. The actor
  must know it; `about` (1-300
  characters) defaults to the actor's `:wanted` for that contact, and one of them must be there.
  Refused for themselves, a dead or retired person, someone with a `:sent-for` visit expected or
  under way, someone from elsewhere who is about ("speak to them"), and someone on the map
  `visits/guest-reason` refuses (the household at home). There is no date or time: the effect is `visits/sent-for-events`, a visit by `:sent-for` with `:host` the
  sender, the about as `:stay`, expected `lead-hours` (2) on (for someone from elsewhere, with
  `:situation`, their arrival situation, below), plus `:contacts/sent-for` (with
  `:about`) seen by the sender and the contact if they're about. Someone on the map is told at
  once, gets the guest calendar entry ("You are wanted at …, sent for by …: the about.") and is
  kept awake and reminded as an invited guest is; if they don't come within `:lapse-hours` the
  visit lapses. Someone away arrives at the meeting place at the time, as an away guest does.
  `you.visit` shows `about` and `sent-for-by` for such a visit.
- **Arrival.** Someone from elsewhere arrives with the situation `contacts/arrival-situation`
  renders at `send-for` (`situations/sent-for.md`: who sent for them, what about, their home,
  that they may be offered work with `order-work` or a place with `engage`, or neither, and may
  refuse, and to `take-leave` when done), kept on the visit and given by `visits/coming`. Someone
  on the map keeps their own. The `:visits/arrived` event of a visit by `:sent-for` carries
  `:host` and `:about` (the stay), and its narration says who sent for them and what about, so
  the sender (who sees it wherever they are) and those at the meeting place learn it.
- **Engaging.** `engage {who position terms? bedroom?}`, `accept-place {conditions?}` and
  `decline-place {reason?}` are free (and on speaking turns, `engage` only to someone in the
  conversation); `send-away {who}` is final. `engage` takes only someone sent for
  (`contacts/sent-for-here?`: a contact whose visit by `:sent-for`, or their return by
  `:returning` after `take-leave` with a time, is `:here`, holding no post, `:none` or `:caller`): anyone else, villagers, the household and invited guests among them, is
  refused "only someone sent for, who holds no post, can be offered a place or sent away". The
  other checks are hiring's (`hiring/offer-terms-reason`: not oneself, a post from the catalogue,
  a bedroom in the home area), and they must be present. `accept-place` gives the post as
  hiring's does (`hiring/place-taken`: post, role, situation, bedroom, offer closed) and ends the
  visit (`visits/ended-events`), so they are one of the household: no visitor's `take-leave`, not
  kept awake as a guest, no `you.visit`. `decline-place` closes the offer; they stay on their
  visit; a new offer replaces any earlier one. `send-away {who}` sends someone sent for and unplaced home as `take-leave` without a
  return does, reason "sent away", closing any offer; refused while they're held in place.
  Someone sent for may as well be given a work with `order-work`, whatever they were wanted for.
- **Going home.** The visitor decides: someone from elsewhere goes with visits' `take-leave`
  (`visits/leave-events`), optionally with a return time (a visit `:by :returning`, after which
  they still count as sent for). Nothing sends them home by itself, and nothing rules out two
  people for the same thing: duplicates are allowed by design. A visitor with no bed of their own
  sleeps at the world's lodging, if any; a world without lodging refuses their `sleep` as usual.
- **Papers and belongings.** Someone new from elsewhere is written, at `recommend`, with what
  they'll bring (Hiring's first-arrival belongings: from `:line` and `:wanted`, a box and a
  written character for someone seeking a place, a tradesperson's tools, little for others). They
  are made at the first arrival only; a paper marked `:reference?` gets the contact's id as
  `:contact-id` (`items/identity-bound?`). A character written in play is `spend-time` with
  `contact`.
- **Views:** `contacts`, the contacts `id` knows: id, name, line, then `works-at` and
  `on-the-map` or `based`, `wanted` (what `id` last asked for them for, if they asked), and
  `sent-for` while a visit for them is expected or under way.
