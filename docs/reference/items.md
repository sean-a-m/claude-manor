# Items

Items (`manor.core.items`): fields, events and actions, writing names and descriptions, descriptions that change, people's aspects, containers, and reading and writing. Part of the [scenario authoring guide](../scenario-authoring.md).

## Items (`manor.core.items`)

The core namespace holds the accessors, checks, every item event's reducer and narration; its
parts are in `manor.core.items.*`: `views`, `actions`, `work`, `judge`, `steward`, `tidy` and `find`.

Items are things with a description and a few aspects that lie in a place, are carried by
someone, or are inside another item: a piano, a pocket watch, an umbrella someone bought, the
silver in the sideboard. They need locations. A scenario
turns them on with the key `:items`, a map, possibly empty; its optional configuration includes
`:judge-brief`, `:aspect-keys`, `:act-on?`, `:fixed-hint` and `:steward` (see [Finding](work-and-judges.md#finding), Work and the judge,
Immediate acts, and The nightly steward), and `:orders` and `:finder-brief`, which
the ruleset sets from `deliveries/items-hooks` (see [Deliveries](shop-and-deliveries.md)). Scenarios without it are unchanged.

An item:

```clojure
{:id "china-cabinet" :name "China cabinet"
 :desc "A glass-fronted walnut cabinet of Meissen figures."   ; 1-400 characters (see Writing names and descriptions); changed only by a judge's redescription or a works alter
 :aspects {:cleanliness "dusty" :repair "the glass cracked"}  ; optional (see Aspects)
 :place "drawing-room"      ; exactly one of :place (a location id)
 ;; :custodian "hale"       ;   or :custodian (an agent id: who carries it)
 ;; :in "sideboard"         ;   or :in (the id of a container item)
 :owner "household"         ; optional: an agent id or any label; shown, not enforced
 :fixed? true               ; optional: furniture, can't be taken
 :consumable? true          ; optional: food, fuel, soap: work may use it up (see Work and the judge)
 ;; :waiting {:for "hale" :keeper "briggs" :at "general-store" :since 12}  ; optional: goods kept for someone
 ;; :text "Dear Mother, ..." ; optional: words written on it, 1-2000 characters (see Reading and writing)
 :container :open}          ; optional: it holds things (see Containers)
```

Ids are kebab-case and unique; at most 60 characters of name. No other keys are allowed (the
engine adds `:touched` and may add `:drawn-from`, below). A carried item goes wherever its custodian (the person carrying it) goes, and things in a container go wherever it goes, with
no events of their own. Work can remove an item by making it gone (used up, or left on another
thing and kept only as one of its aspects) or absorbing it into stock; the nightly steward by
using it up or absorbing it.
The world retains `:items-gone {id {:name .. :place .. :round .. :fate ..}}`: where it was
(the custodian's place if carried), when it went and what happened to it. `items/names` still
names old lines, and `fresh-id` never gives an old id out again. Old runs are not migrated.

- **Aspects** say what's notable about a thing's state: a map of at most 4 (`items/max-aspects`)
  keys besides an `:amount`, which isn't counted (`items/counted-aspects`; the same for places
  and people, and for every judge's count), to phrases of 1-200 characters (`items/max-aspect`). The judge, steward and finder are
  told at most 100 (`items/advised-aspect`, also the JSON schemas' `maxLength`), so a model that
  runs a little over isn't refused; over 200 is. A world file may use up to 200. Keys are plain keywords of lower-case
  letters and hyphens, at most 24 characters, starting with a letter (`items/aspect-key?`;
  `:cleanliness`, `:glass-eye`). The engine checks only the form and the cap; the keys are the
  scenario's choice. Claudeworth uses `:cleanliness`, `:repair`, `:state` (its present condition
  where no other key fits), `:amount` (how much there is of a single thing, such as a parcel's
  "20 × 1 lb"), and for containers only `:stock` (what it holds untracked) and `:lacking` (what
  it has run out of), the two keys the engine reserves (see Containers), and `:for-sale`, what
  untracked goods may be sold out of the thing (a basket of garden stuff, a stall on the green), which
  makes it a supply anyone with it can sell from (see [the shop](shop-and-deliveries.md)). `:for-sale` is not `:stock`: a
  larder isn't a shop. A thing with nothing notable has no
  `:aspects`. Work (and the optional steward on its candidates) changes them, one aspect at a time, so unrelated facts survive (see [Work and the judge](work-and-judges.md#work-and-the-judge)).
  Locations have them too (see [Locations](locations.md#locations-manorcorespace)), and so do people (see People's aspects).
- **`:touched`** is the round an item was last taken, put down, put in a container, given,
  changed, worked on as named focus (including container contents), added or made. The reducers set it from `(:round world)`; it isn't part of a world
  file, and the exported map leaves it out.
- **`:drawn-from`** is the id of the container a thing was drawn from, out of its stock,
  consumable or not (`items/drawn-item`, used by finding and work's `made`). It lets the judge or steward put the thing back; the exported map retains it.
  **Absorbable** (may be folded into a container's stock, `items/absorbable?`) means not fixed,
  not identity-bound (below), not a container with a `:stock` of its own, and either
  `:consumable?` or `:drawn-from`. A watch or the family's silver cannot be absorbed or used up.
  That code allows it doesn't mean a judge should: the judges' instructions ask them to keep
  costly, rare, old, personal or one-of-a-kind things separate (decision C12).
- **Identity.** An item's identity matters to code only where a mechanic needs it:
  `:contact-id` (a written character, holding the contact id of the person it's for) and `:waiting` (goods kept
  at a shop), checked by `items/identity-bound?`. These are shortcuts that remind agents of
  timelines and ownership. Such items are never turned into aspects or folded into stock (the
  nightly steward may still clear away goods left waiting and plainly forgotten, with `gone`:
  `items/clearable?`). Everything else may
  become an aspect of something and be made again from one, and two similar things getting
  mixed up is acceptable. Don't add mechanics that depend on a particular item's identity
  unless there's no other way (`AGENTS.md`).
- **`:order-id`** marks goods delivered for an order (`manor.features.deliveries`). Nothing
  depends on it once they have arrived: they are not identity-bound, and are used up, folded
  into stock, cleared away by the steward or worked on like anything else. The exported map
  retains it.
- **`:waiting {:for :keeper :at :since}`** marks goods kept for someone: whom they're for and
  who keeps them (agent ids), the location where they wait and the round they were left
  (Claudeworth's `buy` with hand-over "leave"). They're **shown as waiting** (`items/waiting?`)
  only while they're there: the outermost thing lies at `:at`, or the keeper holds it while at
  `:at`. Only then does the view mark them `waiting-for` and the steward see `waiting`; away
  from the shop the marker means nothing. The `:item/taken`, `:item/given`, `:item/put-down` and
  `:item/put-in` reducers, and work's `moved`, drop it from the item and everything in it once it
  no longer shows as waiting: taken by or given to someone other than the keeper, put down or put in
  something away from `:at`. Picked up, packed or put down by the keeper at the shop, it stays
  waiting. A world file gives `:for` and `:keeper` as names; the exported map leaves the marker
  out, as it does `:touched`.
- **Starting items** come from `:init` (`:items`, a vector, custodians and owners as ids), or from a
  world file's `:items` (see [World files](world-files.md#world-files-manorcoreworldfile)). The engine checks them and adds each with an
  `:item/added` event, seen only by the operator, after the agents are spawned.
- **Reading items:** never read `(:items world)` yourself; use the accessors, so the storage can
  change later inside the one namespace:

  | Function | Returns |
  |---|---|
  | `(items/item world id)` | the item, or nil |
  | `(items/all world)` | every item, by id |
  | `(items/items-at world loc)` | items lying at a location (not those carried there, or in containers) |
  | `(items/held-by world agent-id)` | what an agent carries |
  | `(items/contents world id)` | the items directly in a container, by name |
  | `(items/within world id)` | everything in a container at any depth, each followed by its own contents |
  | `(items/outermost world item)` | the item it's ultimately inside (itself if in nothing) |
  | `(items/place-of world item)` | where it lies, directly or in containers; nil if carried |
  | `(items/reachable? world agent-id item)` | does it (or what it's in) lie where they are, or do they hold it? |
  | `(items/visible-at world loc)` | what someone there can see: items lying there and what's in open containers |
  | `(items/items-where world pred)` | items matching a predicate |
  | `(items/waiting? world item)` | is it shown as waiting for someone (see `:waiting`)? |
  | `(items/waiting-for world agent-id)` | the items shown as waiting for them, in id order |
  | `(items/enabled? world)` | does the world have items? |
  | `(items/jobs world)`, `(items/job world id)` | work in progress, by `:due` then id; one job |

- **New items** (a purchase, say): `(items/added world fields visible-to)` is an `:item/added`
  event for an item with a fresh id from its name (`umbrella`, `umbrella-2`); `fields` are the
  item's keys without `:id`, and invalid ones throw. `(items/added world fields visible-to
  :amount "20 × 1 lb")` adds the amount to the event, read after the name. `(items/added-events
  world [fields ...] visible-to)` makes several, each with its own id. Don't build item maps or
  events by hand. A scenario reducer that takes items out of the world (goods sent up) uses
  `(items/remove-items world ids fate)`: each is recorded under `:items-gone` with `fate`; they
  must have nothing in them.
- **Events** (reducers in `manor.core.items`; narration looks up the item's name):

  | Event | Data | Visible to | Reads |
  |---|---|---|---|
  | `:item/added` | `{:item {...}}`, plus `:amount` if given | the operator at the start; the room when bought | "Hale now has an umbrella." / "Mrs Finch now has plain household flour (20 × 1 lb)." |
  | `:item/taken` | `{:item :from-place}`, plus `:from-item` out of a container | everyone here | "Lady Claudeworth picks up the silver candlesticks." / "Nellie takes the kettle from the kitchen dresser." |
  | `:item/put-down` | `{:item :place}` | everyone here | "Hale puts down the feather duster." |
  | `:item/put-in` | `{:item :into}` | everyone here | "Nellie puts the silver candlesticks in the sideboard." |
  | `:item/given` | `{:item :to}` | everyone here | "Hale gives the pocket watch to Lord Claudeworth." |
  | `:item/split` | `{:item :part {...the new item...} :remainder {:aspects :name? :desc?}}` | the operator | "The fat goose is divided: 1 goose (fat-goose-2) apart, 2 × 1 goose left." |
  | `:item/drawn` | `{:item {...the new item...} :from :changes?}` (`:changes`, the container's `stock` change) | the operator | "Drawn from the stock of the larder shelves: eggs (a dozen, eggs)." |

  The four moves also set the item's `:touched`. With an `amount` (see Moving part of a thing)
  a move's data has `:amount`, read after the thing ("Lord Claudeworth gives the fat goose (1
  goose) to Mrs Garland."). `:item/split` touches both halves and `:item/drawn` the new thing;
  neither marks a container dirty (the move that follows does).

- **Actions** (not turn-ending, every role; merged before your own actions, so you can
  override or exclude them):
  - `look {}`: replies (see `:reply` under `:actions`) with the place (its name, aspects and
    detail), the items lying here in detail and the other people here with what they carry, and
    records nothing. Empty parts are left out, as are `:aspects`, `:detail`, `:owner`, `:fixed?`
    and `:doing` when absent; agent owners show as names. Refused while travelling. The aspects,
    descriptions and owners of items here come **only** from `look`: the view lists items here by
    name, a fixed one marked `:fixed true` so nobody tries to `take` it (the place's aspects, and
    each container's `stock` and `lacking`, are in the view too). Say in the brief that it is for examining
    something closely, not a routine arrival action (Claudeworth's `rules` does).

    ```clojure
    {:place {:name "Drawing room" :aspects {:cleanliness "dusty"} :detail "..."}
     :items [{:id "piano" :name "Piano" :desc "..." :aspects {:repair "a little out of tune"}
              :owner "household" :fixed? true}]
     :people [{:name "Hale" :doing "dusting the china cabinet"
               :carrying [{:id "pocket-notebook" :name "Pocket notebook" :desc "..." :aspects {:amount "half full"}}]}]}
    ```
  - `find {what}`: once per turn, free, returns its result at once; see [Finding](work-and-judges.md#finding).
  - `take {item}`: the item lies where you are, directly or in a container (at any depth, open
    or closed, without opening it first), and isn't fixed. Taking something you don't own is
    allowed; everyone here sees it.
  - `open {container}` and `put-in {item container}`: see Containers.
  - `put-down {item}`: you carry it; it's left where you are.
  - `give {item to}`: you carry it, or it's inside a container you carry (it comes out as it's
    handed over; the event's `:from-item` names the container), and `to` is someone else here.
  - All four, and the post's `dispatch`, take an optional `amount`: see Moving part of a thing.
- **Moving part of a thing** (`manor.judging.portion`, docs/archived/quantity-split-design.md):
  `give`, `take`, `put-in`, `put-down` and `dispatch` take an optional freeform `amount` (at most
  40 characters, `items/max-amount`: "one", "half", "a dozen eggs"). Without it they are as
  above. With it the call (still free, its `:run`; a refusal by `:valid?` replies
  "rejected: …") is put to the portion judge (`:items/portion`, registered
  in every world with items, on `:judge-model`; templates `judges/portion.md` and
  `judges/tools/portion.md`). It sees only the thing (name, desc, aspects) or, for a container
  named as `item`, the container (name, `stock`, `lacking`, direct contents by id, name and
  aspects) and the amount asked for, and answers `split` (both sides' `amount`, and a new `name`
  or `desc` where the old one would no longer read true), `whole`, `drawn` (a new thing from a
  container's `stock`, with the new `stock` if its phrase changes) or `refused` (a reason the
  asker reads). The check is structure only. The engine then emits `:item/split` (`items/split-part`:
  the part a new item copied from the whole, the remainder keeping the whole's id and its
  `:waiting`, `:order-id` and so on) or `:item/drawn` (`items/drawn-item`, `{:in container}`),
  and the action's own `:valid?` and `:effect` move the part, so no action has code of its own
  for amounts (`portion/divisible` wraps them). Before emitting, it checks that everything the
  judge was shown is unchanged; if not, nothing
  moves and the reply says the thing changed. The reply names the part's id first.
  - **Refused before any call:** a person (put-down letting go), a fixed thing that isn't a
    container, a written character, an empty container (no contents and no `stock`), and for
    `put-down` and `dispatch` any container ("take what you want out of the … first"). A fixed
    container (larder shelves) is a valid source for `take`, `give` and `put-in`, and so is one
    the taker already carries: it isn't picked up, only drawn from.
  - Parts are ordinary things: no merging back, may be absorbed or mixed up with their other half.
- **Views:** the engine adds to every agent's view `:you :carrying [{:id :name :aspects}]`
  (a carried container adds `:contents`, everything inside it, open or closed, nested the same
  way: people know what's in their own things),
  `:location :here :items [{:id :name}]` (names only, every item lying here in one list;
  containers as in Containers, with their stock and lacking; anything with a `:for-sale` aspect
  with that aspect, so a buyer sees what goods are sold from; goods shown
  as waiting add `waiting-for`, the person's name) and
  `:carrying ["Umbrella" ...]` on each of `:people-here` (names only, except a thing with
  `:for-sale`, shown as `{:id :name :aspects {:for-sale ..}}`; nothing else of what others carry). The agent's own `:carrying` is always
  there, `[]` when they hold nothing, so a character told "here, take these" can see whether
  anything was handed over; the others are left out when empty.
- **`:detail`** is an optional location key: a paragraph about the room that only `look` shows,
  never the view (which has `:id :name :desc`, and `:aspects` if the place has any). Keep the `:desc` short and put what someone
  would notice on looking round in `:detail`; in a world file it goes last, after `:desc`. Things
  people could use or carry belong in items, not in either text. The scene judge sees it, and
  it can change (see Descriptions that change).

### Writing names and descriptions

Each fact about a thing or a place lives in one place, so that when it changes, the change
lands where everyone reads it. World files, and every prompt that writes things (the finder's
`found`, the judge's `made`, belongings, works' `item`, the architect's rooms), follow these rules:

- **A name and id say what a thing is**, never its condition or where it lies: "Wrought-iron
  gate" (`iron-gate`), not "Broken gate" (`broken-gate`). Names and ids never change, so a name
  that holds a state is wrong the moment the state changes. The one exception is a split (see
  Moving part of a thing): one thing becomes two, and either side may get a new name where the
  old would no longer say what it is ("Fat geese" for two left of "Fat goose").
- **A thing's `:desc` says what it is made of and looks like**: what work wouldn't change. Its
  condition goes in its aspects (`:repair "off its hinges, two bars rusted through"`), and
  where it lies is its position; neither goes in the desc ("lying in the nettles").
- **A place's `:desc` and `:detail` describe the place itself**: its fabric (walls, floor,
  windows, roof, doors) and outlook. A thing with its own item record may be mentioned there
  for where it stands ("a dresser along the north wall"), never for its state, which is its own;
  the place's own state goes in its aspects.
- **A container's contents are described only by its contents, `stock` and `lacking`.** What
  is inside is its tracked contents (items whose `:in` names it); untracked things in it go in a
  `stock` aspect, specific enough that one can be drawn out later (the plate box's `:stock "a few
  silver spoons, a silver teapot and a pair of silver candlesticks"`), and what people would look
  for there and not find in `lacking`. Never write "empty", "full of" or what's inside into
  another aspect, the name or the description: nothing updates them when things are put in or
  taken out. A meat safe whose aspect said `state "empty"` while four joints of meat lay in it
  led a judge to report the meat never delivered (docs/containers-as-stores-design.md). A
  container that holds nothing has no `stock`; its purpose may stay in the desc ("for visitors'
  things", "racks for guns").
- **Never say the same thing twice.** The Claudeworth gate was once "Broken gate", "lying in
  the nettles", `:repair "off its hinges"`, the gateposts' `:state "no gate between them"`, the
  yard's desc "a gateway with no gate in it" and its detail "a broken gate lies in the nettles":
  six texts, of which work could change two. Once it was hung, the other four were false.
- **The building's fabric isn't items.** Doors, walls, floors, roofs and windows belong to the
  place: its desc, detail and aspects. Make a fixture an item only when something is done to
  it as a thing (the range, a dresser, the gateposts that hold a gate).

### Descriptions that change

An item's `:desc`, and a place's `:desc` and `:detail`, may be rewritten when they become
plainly false; names and ids never change (docs/archived/descriptions-design.md), except in a split,
where the portion judge may rename either side (see Moving part of a thing).

- **The scene judge** may answer `redescribed: [{thing, desc?, detail?}]` (at most 3): the
  place (`desc`, `detail`) or a thing in focus (`desc`), with the whole new text. It is refused
  for things not in focus, a person, anything gone or absorbed, and a thing's `detail`.
  An immediate act, the steward and a planned work's job (a job with `:work-order`) have no
  `redescribed`: a work changes things through its `work` entry, and the reviewer below sees
  the place once it's done.
  Unchanged text is left out; `:item/work-done` carries the rest under `:redescribed`
  (`{:item id :desc d :was {:desc old}}` or `{:place id :desc? :detail? :was {...}}`), and its
  reducer applies them with `items/redescribe`.
- **The place reviewer** (`manor.judging.place-review`) runs as each round starts,
  after systems: for each place a `:works/done` changed since the last review (its `:place`,
  and a targeted install's or a removal's `:from`; not the place of an alter of the place itself,
  `:place-alter?`, which was judged as the thing altered) and each the operator asked about with the `review-place`
  command `{place why?}`, one call (agent `place-review` in the llm log) sees the place's desc, detail and
  aspects, the things lying there (at most 24, those the works named first) and what happened
  (at most 6 lines), none of them hidden (see [Hidden things](world-files.md)), and may
  rewrite the desc or detail (`""` removes the detail) and change or remove the place's aspects,
  never items. Its `:items/place-reviewed` (with `:was`) is operator-only;
  `:items/place-review-ran {:through id}` marks how far events were reviewed, so a place isn't
  reviewed twice for one work; a failed review (`:items/place-review-failed`) isn't retried.
  Only events since the round before are read. `:items :place-review? false` turns it off,
  `review-place` with it; mocks use `:mock-place-review` (default: no change).
- Say in a brief that things are under `items` in the view and what you carry under `carrying`,
  that `look` shows their descriptions, aspects and owners (and the room's `:detail`), so it
  is for examining something closely rather than looking routinely on arrival, that some things
  hold others (open ones list `contents`, closed ones show them only to `open`; `take` works on
  either, `put-in` puts things in), that `look`, `open`, `take`, `put-in`, `put-down` and `give`
  don't end the turn, and that `spend-time` spends time on work or pastimes, with optional
  focus ids under `on` and results when it's over. Containers show what they hold every turn:
  their `contents` and their `stock` and `lacking`, and nothing else. Say too that talking changes nothing:
  things change hands only with the item actions and change only by `spend-time`, so a character
  holds only what's under `carrying`, whatever anyone says; and that characters never speak of
  views, tools or ids. Claudeworth's `rules` has the wording that was tested against
  `runs/claudeworth-20261019-233942` (roadmap C16).
- Any character can be left out of a run: Claudeworth's `:init` drops the world-file agents
  whose ids are in the run option `:leave-out` (`{:leave-out ["pugh" "nellie"]}`), with the items
  they hold. Unknown ids are ignored. Nothing in the world file marks a character as optional.

### People's aspects

People have aspects too, under `[:agents id :aspects]`, checked as an item's are (at most 4,
well-formed keys, values of 1-200 characters). They say how a person differs now from their
fixed `:appearance`, where it shows and lasts beyond the activity: dress, hair, hands and face,
dirt and wet, a visible injury. Never inner states (hunger, tiredness, moods): those are the
person's private inner state (see [Inner state](people-state.md#inner-state-manorcoreinner)). `:appearance` never changes; word changeable
things in it as habits ("usually in a print frock and apron").

- **Where they come from:** a world-file agent or an `:init` agent spec may give `:aspects`
  (`worldfile/problems` and the engine check them), and the exported `map.edn` writes the live
  ones back to the file's agents. People made during a run start with none, unless the people
  writer gave them some (people sent for, couriers and guests from elsewhere, see [People and traits](people-and-settings.md#people-and-traits)),
  and routines don't change them. Only work changes them (see [Work and the judge](work-and-judges.md#work-and-the-judge)).
- **Who sees them:** everyone present, every turn: `:aspects` beside `:appearance` on each of
  `:location :people-here` and on `look`'s people, and the person's own under `:you :aspects`;
  each is left out when there are none. Each person's
  panel page (`/agent/<id>`) shows them. The system prompt is unchanged ("What people see:" stays the appearance).
  Other adjudicators (shop quotes, hiring interviews) don't see them.
- **Overnight:** the nightly steward, when the scenario has one, removes from people asleep the
  aspects that wouldn't last the night, and never sets one (see [The nightly steward](work-and-judges.md#the-nightly-steward)), even in a
  scenario with inner state, where it may set that. Nothing else reverts a person's aspects.
- **What the judge does:** the worker is always judged; work changes them only where the activity
  would ("Most work leaves the worker as they were"), and a pastime usually not at all.
  Scenarios can suggest person keys in the same `:aspect-keys` as items' (Claudeworth suggests
  `:dress`, `:hair` and `:grime`).
- **Acting on someone:** `spend-time`'s `on` may name people here, yourself included. Naming
  someone asks nothing of them: they needn't be free, awake or willing. When the job ends they
  are judged if they're active and at the job's place, and not otherwise; they may leave, come
  back, or `rouse` the worker, who then stops early and is judged on the time worked. Consent is
  for the characters to work out, realism for the judge. Only the worker and the people named
  can change: everyone else present stays context. `job-scope` includes `[:person id]` for the
  worker and each person named, so two jobs on one person (her ladyship dressing, her maid doing
  her hair) are judged one after the other, and the second judge sees the first's result.
  People can't be gone, absorbed or made, and a `made` entry's `in` can't name one, but work
  may leave a thing on a judged person (an apron put on), kept as one of their aspects.
- **What to tell agents:** the `spend-time` description says that `on` may name people here,
  that what you do to someone counts only if they're still with you when you finish, and that
  they may walk away or rouse you, so that only the time worked counts. Say in the brief that how
  someone looks now is in their `aspects`, beside their usual `appearance`, with yours under
  `you`, and that when someone is spending time on you (doing your hair), it counts only if you
  stay with them until they finish. Claudeworth's `rules` has the wording. There is no quick
  change: changing yourself takes `spend-time`, at least half an hour.

### Containers

An item with `:container` holds things. That is the only kind of thing that holds things: every
container is a store (docs/containers-as-stores-design.md). What a container holds is the sum of
two things, and nothing else:

- its **contents**: the tracked items whose `:in` names it. These are exact.
- its **stock**: untracked things, described by its `:stock` aspect, too ordinary to list one by
  one ("pans, tins, cloths, crockery and kitchen tools, well stocked", "nearly bare: some tea, a
  little sugar, half a loaf and a piece of cheese"). A container with no `:stock` has no untracked
  things in it.

Its `:lacking` aspect records what people would look for in it and not find ("flour; meat;
eggs"), `; `-separated: a note against false assumptions, not an inventory.

```clojure
{:id "larder-shelves" :name "Larder shelves" :place "larder" :fixed? true :container :open
 :desc "Slate shelves along the larder wall."
 :aspects {:stock "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"
           :lacking "flour; meat; eggs; vegetables"}}

{:id "meat-safe" :name "Meat safe" :place "larder" :fixed? true :container :closed
 :desc "A wooden meat safe with gauze sides."
 :aspects {:repair "the gauze torn"}}                 ; holds nothing yet: no stock aspect

{:id "butlers-trunk" :name "Butler's trunk" :place "back-room" :owner "Mr Fenwick" :container :closed
 :desc "A battered tin trunk with his initials painted on the lid."
 :aspects {:stock "his clothes and few possessions"}} ; a portable container may have stock too
```

- `:container :open`: what's inside can be seen from the room (shelves, glass). `:closed`: only
  `open` shows it (a cupboard). It's a fixed fact: there are no open or closed states, no locks,
  and no events for opening.
- **Any container may have stock**, fixed or not, consumable or not: shelves, a trunk, a basket
  or a snuff box. It travels with the thing. A carried one's carrier sees it under `carrying`
  with its stock and contents (closed too), `give` can hand over something from inside, and a
  conversation line is offered `open` when the speaker carries a container or one can be seen
  where they are. Others see only that they carry the container.
- **`:stock` and `:lacking` are reserved for containers.** The world-file check (and `:init`,
  `items/added`) refuses them on an item without `:container`, on a location and on a person; the
  judges' answers are checked the same way (see [Work and the judge](work-and-judges.md#work-and-the-judge)). Each is one of the item's four
  aspects, with the same length limits as any other.
- **Writing stock.** Say what the container holds, specifically enough that one thing can be drawn
  out later ("the household's silver, plate and tea service, counted and locked"), and keep
  anything low or out of stock in the phrase or in `:lacking` ("a modest stock of claret, sherry,
  hock and a little champagne; the port low"). A container that holds nothing has no `:stock`.
  Never describe what's inside anywhere else (see Writing names and descriptions).
- **What ordinary work may assume.** The scene judge infers everyday objects, materials and tools
  reasonably available in the place and setting, and the everyday supplies such a place would
  ordinarily have (a kitchen has a wooden spoon, eggs and a bit of cheese), unless something
  shown says otherwise. What is unusual, costly, special or one of a kind is to hand only if it
  is tracked or a `:stock` says so (a kitchen has an 8 lb sirloin or a foreign cheese only if
  someone brought one). So give a cellar's wine, a larder's joints and anything a household is
  short of a container with stock, or a `lacking`.
- **`:serves`** (a vector of location ids, on a container) puts the container in scope of work
  and finding at those places too, as if it lay there (`items/containers-for`). No bundled world
  uses it: work in the kitchen doesn't draw on the larder next door, things are carried through
  or the work is done there (decision C5 of docs/containers-as-stores-design.md). It is kept, and
  checked (it needs `:container` and known locations), in case it is wanted back.
- `:store` and `:keeps` are gone: the world-file check refuses `:store`, with a message naming
  docs/containers-as-stores-design.md.
- **Checks** (world files, `:init` and `items/added`): exactly one of `:place`, `:custodian` and
  `:in`; `:in` names an existing item (in the same list or already in the world) that has
  `:container`; and no loops ("its containers go round in a loop"). Contents may be listed
  before their container. Nesting is allowed; there are no sizes or capacities.
- **The view** has one list, `:location :here :items`: a container is there with the rest. Its
  entry has its id, name, `:fixed true` if it is, its `:stock` and `:lacking` (when it has them)
  under `:aspects` (its other aspects only in `look`), then for an open one `:contents
  [{:id :name} ...]`, nested the same way for containers inside it, and for a closed one `:closed
  true :holds n`, the number of things directly inside it (0 when empty), so a closed container
  that holds things doesn't look like an empty one:

  ```clojure
  {:id "larder-shelves" :name "Larder shelves" :fixed true
   :aspects {:stock "nearly bare: some tea, a little sugar, half a loaf and a piece of cheese"
             :lacking "flour; meat; eggs; vegetables"}
   :contents "Nothing else of note"}
  {:id "meat-safe" :name "Meat safe" :fixed true :closed true :holds 4}
  ```

  Where a container has `:stock` and no tracked contents, `:contents` reads "Nothing else of
  note", since its stock isn't itemised; where it has neither, `:contents []`, which is then
  true. `look` does the same with each item in detail, `holds` included. Every open container's
  contents are listed, however many.
- **`open {container}`** (free, reply-only, records nothing, so nobody else learns anything):
  the container is here, in a container here, or carried, and has `:container`. The reply is
  `{:name :aspects :contents [...]}` (`:aspects` only if it has some, `:stock` and `:lacking`
  among them), each item as `look` shows it, inner closed containers with `:closed true` and
  `:holds`, not their contents. Open containers can be opened too.
- **`put-in {item container}`** (free): the item is carried by you or could be taken here (so not
  fixed); the container is in reach and is one; the item isn't the container, around it, or
  already directly in it. Reasons say which. The item moves at once, and nothing else happens
  in the turn: no job, no occupation, no judge. The container (and the one the item came out
  of) is marked dirty, and the tidy judge looks at it as the next round starts (see [The tidy](work-and-judges.md#the-tidy-judge)
  judge). `put-down` still puts what you carry on the floor.
- **Hidden contents stay hidden from agents:** reasons that list "items here" list only what can be seen
  (`items/visible-at`), never what's in closed containers. Judges and the finder see everything
  inside every container in scope (`items/containers-for`; see [Work and the judge](work-and-judges.md#work-and-the-judge), and Finding). Something inside what another person
  holds is just "not here". But `take` accepts any id in reach, so a guessed id inside a closed
  container works; that's by design for now.
- **Work on a container reaches its contents:** `spend-time` accepts things inside containers here,
  and the items in reach for the judge are each job item plus everything `within` it, at any
  depth, open or closed. The judge sees `in` (the container's id) on an item whose container is
  also listed, and may change the aspects of any of them. A container counts as one of the six items.
- **Nothing a container holds vanishes unaccounted for** (S2). A judge's `gone` of a container
  needs all its contents gone in the same answer, and if it has `:stock`, the stock cleared (`""`)
  in that answer, the summary saying what became of it. A container with `:stock` is never
  absorbed. A `remove` work leaves a container's tracked contents at its place, and is refused
  (at `plan-work`, at `do-work`, and at the outcome, where the work fails with reason
  `:stocked`) while it has `:stock`: the reason says to empty it first, by spending time taking
  out what it holds or moving it to another container here, which a judge records by drawing
  things out (`made` with `from`) and clearing the stock. An `alter` keeps the `:stock` and
  `:lacking` the thing has when the work is done (see [Works](works.md#works-manorfeaturesworks)).
- **Accessors:** `(items/containers-at world place)` is every container lying at a place, each
  followed by all it holds at any depth; `(items/containers-for world place)` adds those whose
  `:serves` names the place; `(items/in-scope? world place id)` asks whether an item is one of
  those or in one. `items/container-aspects` is `#{:stock :lacking}`, and
  `(items/container-aspects-problem what aspects)` the reason they won't do on a non-container.

### Reading and writing (`manor.judging.read`)

Why and the user's decisions: `docs/archived/written-text-design.md`. An item may carry `:text`, the words
written on it, at most 2000 characters in all (`items/max-text`). No view, `look` or `open`
shows it or marks that it's there; judges are shown `written: true` and never the words.

- **`read {item}`**, offered on a turn and on a conversation line whenever something is carried
  or lying here, needs sight and the thing within reach (`items/reachable?`: carried, or lying
  here, inside something here at any depth). The reply gives what it says; those present see
  `:item/read` ("Ada reads the letter."), never the words. It is free when the thing has `:text`
  or a `:summary-cache`, `:per-turn 4`. A thing with neither (a written character, a ledger, a
  letter made by `spend-time`) is asked through its `:run`
  to the reader judge (`:items/read`), which is shown the reader's whole agent record (every
  field, so new ones reach it), their position and place, the thing (name, desc, aspects, owner,
  what it's in, who carries it, and for a written character the contact's name, line and
  known-as) and their recent lines, and answers `summary` (1-400 characters) of what it
  plausibly says. That is kept on the item as `:summary-cache` (engine and judge only) by the
  `:item/read` event, so later reads are free and everyone is told the same; words written
  after it come after it in the reply. A failed judgement replies "You can't make out what it
  says." and changes nothing. What is read is not kept for the reader.
- **`write {text, item?, name?}`**, free, `:per-turn 1`, on a turn only, needs grasp and sight.
  With `item` (within reach, fixed things too) the words go after what's written there, a blank
  line between, refused when they'd take it past `max-text` (the reason says how much room is
  left). Without it a new thing is made from the world's blank, carried and owned by the writer,
  named `name` if given. One `:item/written` event does both (`:made` holds the new thing),
  narrated "Ada writes on the letter." or "Ben writes the note.", seen by those present. The reply
  names the thing and its id.
- **The blank** is the world file's `:meta :writing-blank {:name .. :desc ..}` (checked), kept in
  `[:state :writing-blank]` by the ruleset's init; a scenario of its own puts it there itself.
  Without one, `items/default-writing-blank` ("Note", "A sheet of paper.").
- **Words are never lost by housekeeping or divided** (`items/written?`): a thing with `:text`
  is never `absorbable?` or `clearable?`, never left `on` something as an aspect, never split
  with `amount`. The scene judge may still give it in `gone` when the work plainly destroys it.
  `spend-time` writes no `:text`: real words come only from `write`.
