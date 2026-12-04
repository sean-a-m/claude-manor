# Hiring, positions and posts

Hiring (making people, arrivals, offers, written characters) and positions, posts, changing posts, bedrooms, routines and situations. Part of the [scenario authoring guide](../scenario-authoring.md).

## Hiring: making people, arrivals, offers and posts

Every ruleset scenario includes `manor.features.hiring`, the parts that finding and placing
people share; finding someone, sending for them, `engage` and the answers are contacts' (the
whole path is under "[Sending for people](visits-and-contacts.md#sending-for-people-manorfeaturescontacts)"; this section is its shared machinery). The ruleset (`manor.ruleset/scenario`) merges
`(hiring/starting-state scenario)` into the starting state: the agent cap
(`[:state :hiring-max-agents]`) and whether people new from elsewhere bring first-arrival belongings
(`[:state :hiring-belongings?]`, true in a scenario with `:items`, even with no starting objects);
and it offers `hiring/spend-time`, the writing-job extension, in place of the items one. People from elsewhere arrive at the meeting place, which the
scenario's `:init` keeps at `[:state :meeting-place]` (the ruleset reads it from the world file's
`:meta :meeting-place`). A scenario not on the ruleset must also include contacts and visits,
`people/adjudicators`, `people/bridges`, `people/offline-stubs`, `people/mcp-servers`,
`positions/starting-events` as `:on-spawn`, and project `hiring/observe` into its own observation
(the ruleset uses `:hiring`). Its positions must include `:none` and `:caller`; its meeting place
must exist. Include `contacts/rules` (`rules/sections/sending-for.md`) in character briefs.

- **Making a person.** `people/person-record` asks the people server for a record
  (`{:name :record :lives}`; `:sex` and `:ages` replace the position's), and
  `(people/write-person services p notes options)` writes the public appearance and the private
  polish (notes go to the polish; `options` may be `{:belongings-mode :first-arrival
  :arrival-context {...}}`). `people/spawn-spec` is what an agent spawned from them is made of,
  their polish `goals` and `aspects` included. Runtime appearance uses
  `people/appearance-request`: **only** age, sex, position and small sense names reach it. The
  private polish sees the approved appearance for consistency; its own appearance output is
  discarded. These calls use the run's default model and normal cost budget, with checked
  lengths/blanks and one correction, never lexical prose checks. Offline bridge fixtures and mock
  adjudicators keep `--mock --offline` free.
- **Reputations.** `:people/reputation-known` (the knower only) keeps what someone knows of a
  person, from the people server's `reputation`; `hiring/observe` shows the viewer's own.
- **First-arrival belongings** (someone new from elsewhere, recommended by contacts, in a scenario
  with items): the polish is asked for `:belongings`, with `:arrival-context {:kind :sent-for
  :line :wanted}` from the recommendation. There is no extra model call. The answer must include
  `:belongings`, even `[]`; writers not asked ignore unsolicited belongings. `writers/persona.md`
  includes the conditional `writers/belongings.md` contract and pack `writers/belongings-setting.md`
  guidance. No interview is assumed: from the line and wanted the writer decides what they'd bring,
  with no rule by trade or kind of visitor (the earlier rules that a tradesperson brings only tools
  and never trade goods were removed on 2026-11-11, as more restrictive than useful). England strongly prefers a written character for appropriate previous service,
  usually a separate letter inside an ordinary servant's box. This is prompt guidance, not a
  compulsory kit. The mock polish (`people/mock-polish`) gives a box with a marked character when
  the line says "seeking a place" (or is blank); a "Market basket", not a container, with a
  `for-sale` aspect when the line has a word starting "sell" (`people/mock-seller?`); otherwise a
  tool bag with two tools and no reference; each container has a `stock` aspect. Someone who comes
  with goods to sell has them as a `for-sale` aspect on what they brought them in (a basket, a
  cart), which makes it a supply they can sell from with `quote-goods` (see [the shop](shop-and-deliveries.md)); the writer is
  told so in a few general sentences, and only structure is checked.
  Each description has `:name` (1–60 characters) and `:desc` (1–400), optionally `:container`
  (`:open`/`:closed`), `:contents` (the tracked things inside), `:aspects` (a container's ordinary
  untracked contents are its `stock` aspect, "spare linen and mending things", which only a
  container may have, as everywhere), `:consumable` (boolean), and
  `:reference?` (boolean, only with a `:sent-for` arrival context, at most one true: the one paper
  speaking to this person's character or credentials, used only when it fits).
  At most four roots and six total objects; contents require a container, and child
  containers/contents are forbidden. Only structure is checked. The checked descriptions are kept
  on the contact as `:pending-belongings`, never in views, recommendations or reputation requests.
  No item exists until the person first arrives: then `arrivals/first-arrival-events` (called by
  visits' arrival) makes ordinary owner-only `:item/added` events (roots carried by them, children
  inside their parent), a flagged paper gets the contact's id as `:contact-id`, and
  `:people/belongings-brought` removes the descriptions. A cap-blocked or physically blocked
  arrival consumes nothing; returning, replay, loading and branching make nothing more.
- **Offers and posts.** `:people/offered` keeps an offer in `[:state :place-offers]`;
  `hiring/offer-terms-reason` checks its terms (not oneself, a catalogue position that is a post,
  a bedroom in the household's home area, whatever its `:kind`); `hiring/answer-reason` checks an
  answer (an offer, the offerer present, else a reply naming them and pointing to `find-person`);
  `hiring/place-taken` gives the post (role, employer, terms, conditions, situation, bedroom),
  seen by the two of them. `:none`, `:guest` and `:caller` aren't posts ("guest is not a
  post"), and `hiring/reference` doesn't list them.
- **Arrival, shared with deliveries and visits.** `arrivals/arrival scenario world at {:id | :spawn,
  :situation?, :also?, :visible-to?}` is the one arrival at the meeting place: an away agent
  returns there (`:people/returned`, seen by those there, themselves and the ids in `:also`, or by
  `:visible-to`), with their situation replaced if given; with no `:id`, a new agent is spawned
  there from `:spawn`, its events `:system`. `arrivals/room-for-arrival?` is the agent cap it waits
  on, and `arrivals/can-arrive?` refuses someone held in place or dead.
  `:people/departed {id reason towards off-map?}` makes someone `:away`, clears
  location/travel/occupation and stops turns; their notes and history survive.
- **Leaving with a return time** (visits' `take-leave`): `arrivals/return-args`,
  `arrivals/return-reason` (both or neither, later than now, within `arrivals/max-return-days` (7))
  and `arrivals/take-leave-doc`.
- **A written character** is ordinary work: `spend-time {doing hours? contact?}` may name a contact
  the writer knows of (`:known-to`); omit `contact` (or give an empty string) for other activities.
  Its job snapshots only the writer's knowledge (contact id as `:contact-id`, name, line, their
  reputation) into `:reference`, which reaches the scene judge. Everything made by that job carries
  `:contact-id` (the contact id), shown in detailed item views. Give the paper with `give`.

## Positions, posts and situations

Who someone is (their persona and traits) is kept apart from the job they hold (their position)
and from their circumstances in this world (their situation). The code is `manor.core.positions`.

**Positions** come from a catalogue shared between worlds, `resources/settings/england-1904/positions.edn`
(country-house and village positions in 1904, plus `:none`). By default the catalogue comes from
the world's setting pack. An explicit `:meta :positions` path overrides it. A world may add or
override entries in its own `:roles`, merged key by key over the chosen catalogue:

```clojure
{:meta {:positions "settings/england-1904/positions.edn" ...}
 :roles {:secretary {:workplace ["study"]}                ; adds a key to the catalogue's entry
         :ferryman {:title "Ferryman" :standing :villager :sleeps :out
                    :about "You row people across the river."}   ; a new position
```

An entry:

```clojure
:housemaid {:title "Housemaid"
            :about "You are in service to the family. Your day is housework: ..."
            :standing :servant      ; one of the pack's standings (people.edn), England's here
            :sleeps :in-house       ; or :out
            :workplace ["kitchen"]  ; optional location ids; best given in the world file
            :capabilities #{:shop-clerk}   ; optional: what code treats the holder as
            :addressed-as "{first-name}"   ; optional; or {:male "Mr {surname}" :female "Mrs {surname}"}
            :ages [15 30] :sex :female}    ; what the people server rolls for a newcomer
```

- `:about` is the duties only: no names, personality, situation or forms of address. Write it in
  the second person, as a brief. Standing directions (what a butcher sells, whom the cook consults)
  belong here, because the polish rewrites personas and would lose them.
- The scenario keeps the merged table in `[:state :positions]`. Claudeworth's `problems` checks
  every entry (`positions/entry-problems`), that every agent's role is a position with an
  `:about`, and that workplaces are locations.
- Claudeworth's `agent-brief` begins "Your position: Private secretary. You live in. You work at:
  Study (study)." and then gives the `:about`, the setting and the rules. `:standing` decides
  who starts in the household (`positions/household-standing?`, from the pack's `people.edn`). In
  England, `:visitor` is the one standing
  outside every household: the catalogue's `:guest` (someone from elsewhere, see [Visits](visits-and-contacts.md#visits-manorfeaturesvisits)), which
  has no `:sleeps` because they live elsewhere.
- `:capabilities` are what code and tools go by (see `:needs` under `:actions`): `:shop-clerk`
  (quote goods at a shop), `:architect` (draw plans for clients, earn commission fees) and
  `:appoints` (change other people's posts and beds; see "Changing posts") and `:dispatches`
  (send off the post with `dispatch`; see "[The post, a stopgap](shop-and-deliveries.md)"). The butcher, shopkeeper,
  draper, publican and postmistress are separate positions with the same counter capability;
  the postmistress also dispatches.
- A world file's `:roles` entry is merged over the catalogue's, and `merge` replaces the whole
  `:capabilities` set: a world giving `:appoints` to a shop position must restate `:shop-clerk`
  (`:capabilities #{:shop-clerk :appoints}`), or the holder stops serving at the counter.

**Forms of address** are behind the run option `:addressed-as?` (default true; CLI
`--no-address` turns it off), so runs with and without them can be compared. When it's on, an
agent's own prompt says "People address you as my lord." and the view of the people present gives
each one's `:address-as`. `{first-name}` and `{surname}` are read by the pack's name order, the
pack's honorifics aside (see "[People in a setting pack](people-and-settings.md#people-in-a-setting-pack)"). When it's off, `positions/table` drops every `:addressed-as`, so no form of
address appears anywhere; keep them out of `:about` texts and situations for the same reason (name
people as the world names them: "Pugh", not "Mr Pugh").

**Posts.** An agent's `:role` is the id of the position they hold. `[:state :posts]` says more:
`{"nellie" {:position :housemaid :household "household" :since 0 :terms nil}}`. One event,
`:people/post-changed`, sets both, so the brief and the tools follow the post; nothing checks who
holds what (two cooks, or none, are fine). `(change-post! "nellie" :cook {:terms "..."})` at the
REPL (`manor.engine/change-post!`) changes a post between rounds; `:household` defaults to their
present post's, and they see the change. Hiring's `accept-place` also changes a post and
records optional `:employer` and `:conditions`.

**Changing posts** (`manor.features.appointments`, in the ruleset;
`docs/archived/role-change-design.md`). A position with `:capabilities #{:appoints}` gives its holder
three tools, each `:final` and usable from anywhere, with nobody needing to be present:

- `appoint {who position terms? reason?}` moves `who` to another post at once: a
  `post-changed` with `:employer` the appointer and the household of `who`'s present post (or
  the appointer's), and their `:situation` replaced (`situations/appointed.md`). Refused for
  yourself, someone not active, a position not in the run, `:guest`,
  `:caller` or `:none`, and the post they already hold. The bedroom is unchanged.
- `dismiss {who reason?}` ends `who`'s post: position `:none`, household nil, `:employer` the
  dismisser, their bedroom cleared, and their situation replaced (`situations/dismissed.md`).
  They stay as an ordinary agent until they `take-leave`, which someone dismissed (post `:none`
  with an `:employer`) may use from anywhere their movement allows, without a return time: they
  leave the map towards their `:lives` (or their contact's `:based`), else "elsewhere", and
  become away. Someone who never held a post (`:none` with no employer) isn't caught by this.
- `assign-bedroom {who bedroom}` gives someone of the household, or a guest from elsewhere
  staying with it, any home-area room (yourself included); sharing is allowed. No judge.

`appoint` and `dismiss` go through the post check, the adjudicator `:people/post-check`
(`judges/post-check.md`, on the run's `:judge-model`): it sees only the two people's names,
posts, `:about` and households, the new post, the appointer's reason and the world's
`:meta :setting`, and answers `allowed`, with a reason when it refuses; what it allows is set by
its instructions, not by code. Its reason goes back as the rejection. Mock runs always allow it;
a scenario's `[:adjudicators :people/post-check :mock]` can supply refusals. Every change is visible to the two people
only. The operator has the `change-post {id position household? terms?}` command
(`engine/change-post!`), with `none` allowed and no judge.

Whenever some position in the run has `:appoints`, the rules gain a "Posts" section
(`rules/sections/posts.md`): posts change only by appointment, by those who direct others, so
ask one of them. An appointer's position line adds "You can appoint people to posts, dismiss
them and assign their bedrooms." The bundled appointers are the england-1904 catalogue's
`:earl`, `:countess`, `:mistress`, `:butler`, `:housekeeper`, `:head-housemaid`, `:cook`,
`:head-gardener` and `:coachman`, the qing-palace's `:consort` and `:chief-eunuch`, and
Claudeworth-medium's `:baron`, `:baroness` and `:butler-valet`.

**Bedrooms and routines** are kept by person in `[:state :bedrooms]` and `[:state :routines]`,
set by `:people/bedroom-assigned` and `:people/routine-set`. Claudeworth's `:on-spawn` sets an
agent's post, bedroom and routine from their spawn spec, so `(spawn! {:role :footman :name "James
Ward" :location "entrance-hall" :bedroom "maids-room"})` gets the footman's brief, a post in the
household and a bed. Members of the household see the home area's bedrooms (`:kind :bedroom`)
and other locations assigned to active sleepers, with who sleeps in each, under
`household.bedrooms` in their view. A hidden place is never in that list, even for someone who
knows the place: knowing a hidden room is there doesn't tell you who sleeps in it. Whoever
sleeps there still has it as their own `bedroom`. The home area is `space/home-domain` (not a hard-coded
`:house`). Hiring and guest invitations may assign any existing home-area location, so a box
room need not change its kind to become someone's bedroom. `sleep` permits any `:bedroom`-kind
location, the actor's own assigned sleeping room, or the world's **lodging**: any location with
`:lodging true` (a boolean, checked by `problems`), where anyone may sleep with or without a bed of
their own, and which nobody is assigned, so it holds any number of people. An unassigned ordinary
room is still refused, and where the world has lodging the refusal names it ("go to a bedroom first;
yours is …; anyone without a bed of their own may sleep at Crown's back chamber (crown-chamber)"),
as the rules' sleep section does (`rules/sections/sleep-lodging.md`), so visitors staying the night
know without being told. Lodging is free for now. Claudeworth's three worlds have one, the Crown's
back chamber off the public house.
Starting world-file assignments accept any home-area location too, or a `:bedroom`-kind location
elsewhere (for residents who live out, such as shopkeepers); unknown locations and ordinary
off-home locations are refused. Routines and bedtime already follow the assigned id, not its kind.
The sleepers shown are all active assigned sleepers, guests included: bedroom lists may reveal even secret visitors.
Invitation and calendar privacy is otherwise unchanged. The rules say someone who
lives in needs a bed; nothing enforces it, and sharing is the agents' call.

**Situations.** An agent's `:situation` in the world file is what is neither their job nor their
personality: the earl means to enlarge the house, and Pugh is the man to see; the cook has just
joined. Their own prompt shows it as "## Your situation", after "Who you are"; nobody else's does.
Neither the polish nor `roll-cast!` rewrites it.
