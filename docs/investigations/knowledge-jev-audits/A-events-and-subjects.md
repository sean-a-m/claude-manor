# A. Events and the hidden subjects they involve (read-only audit)

## 1. How narration names a hidden thing to someone who doesn't know it
- Prompts are built from `knowledge/world-for` (engine/prompt.clj:247-249, engine/ask.clj:122, engine/talk.clj:240), which `conceal`s every hidden subject the viewer doesn't know and records each under `:concealed` (knowledge.clj:92-97, 108-116). Location conceal also conceals the items lying there, recursively (space.clj:403-417). Item conceal also conceals everything inside the item (items.clj:656-666).
- `narrate/names` (narrate.clj:224-238) builds the lookup table. Locations are keyed `[:loc id]`, items `[:item id]` (including `:items-gone`, narrate.clj:198-204), and `concealed-names` is merged after both, so it overrides them: `{:location {:key :loc :template "knowledge/unknown-place.md"} :item {:key :item :template "knowledge/unknown-thing.md"}}` (narrate.clj:207-222). The templates read "somewhere you don't know of" and "something".
- Resolvers: `narrate/place` gives `(get names [:loc loc-id] loc-id)` (narrate.clj:21-24). Items go through `items/the` with `(get names [:item id] id)`, so a concealed item reads "the something" (items.clj:934-935). Place keys read are `:from :to :at :place` and item keys are `:item :from-item :into :in :from`.
- Narrations that bypass `names` and read a name stored in the data. These would leak a hidden name and are not fixed by the projection:
  - `:item/added`: `(:name (:item data))` (items.clj:940-948).
  - `:item/found`: `item-name` (items.clj:1119-1128).
  - `:item/work-done`: the `:name` under `:gone`/`:absorbed` (gone-text, items.clj:1027-1031, 1036-1056) and `(:name it)` under `:made`.
  - `:item/written :made` (items.clj:950-954).
  - `:traversal/stopped` for a between record: its `:name` is stored in the data (traversal.clj:437-439).
- `world-for` leaves a person inside a concealed place "at no place" (`dissoc :location`, space.clj:414). `here`/`present` on a projection therefore lose that place.

## 2. Events an onlooker can see that name a place or an item
Location ids (L) and item ids (I) are the data keys. Sense is the `w/perceived-by` method (nil means anyone in the audience). Audience is the `:visible-to` the event is made with, before the perception filter.

| event | L keys | I keys | :visible-to | sense | made at |
|---|---|---|---|---|---|
| :agent/moved (move) | :from :to | – | `(into (here actor) (present to))` | sight | space.clj:463-464 |
| :agent/moved (walk, travel ≤1 round) | :from :to, :via (vector) | – | `(into (space/here actor) (space/present place))`; :via is not in it | sight | ruleset/actions.clj:124-125, 449-450 |
| :agent/moved / :agent/departed (party) | same plus :with (person), :as | – | the leader's own audience, copied (`assoc move :actor f`) | sight | custody.clj:310-313 |
| :agent/departed (move, travel >1) | :from :to (+ :via) | – | `(here actor)`: origin only | sight | space.clj:465-466; actions.clj:451-452 |
| :agent/arrived (journey ends) | :from :to | – | `(conj (present to) traveller)` | sight | space.clj:324-325 |
| :travel/waypoint | :at :to | – | `#{traveller}` | nil | space.clj:296-299 |
| :agent/placed (operator) | :to | – | `(conj (present to) id)` | sight | engine.clj:367-368 |
| :people/returned | :at | – | present at :at + id (+ also) | sight; done-to id | arrivals.clj:42-44, 60-61 |
| :people/departed | :at inside :returns; :towards is prose | – | `(here actor)` or :system | sight | visits.clj:732, deliveries.clj:344 |
| :traversal/stopped | :at :to, :beyond; :between is a record id | – | the people at :at (`seen-by`) | nil (default) | traversal.clj:426-439 |
| :agent/said, :agent/called | :at | – | here, or within walking distance for a call | hearing | builtins.clj:14; actions.clj:64-68 |
| :agent/following, :agent/stopped-following | – | – | here | sight | custody.clj:247-268 |
| :item/taken | :from-place | :item :from-item; :from-person (person) | `(space/here actor)` | sight; done-to :from-person | item_actions.clj:518-522; items.clj:645-648 |
| :item/put-down | :place | :item | here | sight | item_actions.clj:471-472 |
| :item/put-in | – | :item :into | here | sight | item_actions.clj:239 |
| :item/given | – | :item :from-item; :to (person) | here | sight; done-to :to | item_actions.clj:550-551 |
| :item/found | :place | nested `(:item data)` map (:id :in :place :custodian), :from, :changes[].item | here | sight | find.clj:499-506 |
| :item/not-found | :place | :from, :existing | here | sight | find.clj:472, 509 |
| :item/read | – | :item | here | sight | read.clj:117-119; items.clj:880 |
| :item/written | – | :item, or :made (a full item map) | here | sight | read.clj:175-177 |
| :item/work-done (work-on, spend-time, jobs) | :place, :changes[].place | :changes[].item, :gone[].item, :absorbed[].item/:into, :made[] (item maps, :in), :fetched, :redescribed[].item/:place | `(conj (present job-place) actor)` | sight; done-to :on | work.clj:152-155, 210-221 |
| :item/work-ended | :place | – | the same audience, or :gm | nil | work.clj:157-163 |
| :person/acted-on (act-on, take-hold) | :place, :changes[].place, :moved[].place | :with, :changes[].item, :moved[].item | `(into (here actor) people)` | sight; done-to :on | work.clj:236-252; items.clj:846-853 |
| :item/added (during play) | in the nested :item map: :place, :in | nested :item map | caller's choice (`added`) | nil | items.clj:553-559 |

- These have no event, so no onlooker sees them: `open`, `look` (replies only, item_actions.clj).
- These are `:gm` or `:system` only and need no witnessing: :item/work-begun, :item/split, :item/drawn, :items/tidied, :items/stewarded, :items/place-reviewed, :space/*, :between/*, :knowledge/*.

## 3. Is there one convention for data keys?
No. Partial patterns:
- **Places:** `:from`/`:to` on movement, plus `:at`, `:place`, `:from-place`, `:via`, `:beyond`.
- **Items:** `:item`, `:from-item`, `:into`, `:in`, `:with`.

Where it breaks:
- `:to` is a place in moves and a person in :item/given and :agent/whispered.
- `:from` is a place in moves and an item (the container drawn from) in :item/found, :item/not-found and :item/drawn.
- `:item` is an id in taken, put-down and given, but a full item map in :item/found, :item/added and :item/drawn.
- Ids sit inside vectors of maps: `:changes[]`, `:gone[]`, `:moved[]`, `:made[]`, `:redescribed[]`.
- Nested maps use their own keys (`:item {:in :place :custodian}`, `:returns {:at}`).
- `:with` is a person in moves and a vector of items in :person/acted-on.
- Free text holds no ids: `:towards`, `:what`, `:doing`, `:text`.

A key → kind table would need per-event exceptions. Because subjects are typed, the safe test is by value: is `[:location s]` or `[:item s]` in `(:hidden world)` for a string `s` found anywhere in `:data`?

## 4. Who sees a move
- **Walk, or move of ≤1 round:** everyone at the origin (`here` = present at the origin + actor) plus everyone at the destination (`present to`) (space.clj:464; actions.clj:125, 450). People in the places passed (`:via`) are not included (actions.clj:114-118).
- **Departed (journey >1 round):** the origin only (space.clj:466). The destination's people see the later `:agent/arrived` (space.clj:324-325).
- **Party:** each member gets their own move event carrying `:with`, and it copies the leader's `:visible-to` (custody.clj:310-313). Members stand at the origin, so they are already in it. Each member also sees the leader's event as part of `here`.
- **What is recorded when the origin or destination is hidden:** the event stores the raw ids (`:from`, `:to`, `:via`) and the full audience on both sides. Nothing in the event marks the place as hidden. Only narration hides it, per reader: someone at a known origin reads "X goes from Hall to somewhere you don't know of."
- **Learning on arrival:** after the move, `emit!` runs `due-learned` (run.clj:52-63). `witnesses :location` = `present` (space.clj:419-420), so the mover and their party learn of a hidden destination automatically. The people already there know it, being witnesses too.
- **Departure records:** the `parted` reducer writes `:seen p mover {:place from :went to}` for onlookers at the origin who can see (space.clj:342-355). `conceal` strips sightings at a concealed place and `:went` naming it (space.clj:393-401).

## 5. The perception filter in emit!
- `commit!` applies `physical/perceivable` before stamping (run.clj:40-45; physical.clj:257-274).
- It only acts when `:visible-to` is a set. `:all`, `:gm` and `:system` are left alone.
- It removes:
  - the unconscious (consciousness :disabled);
  - those whose sense, given by the event type's `perceived-by`, is :disabled (blind for sight events, deaf for hearing events). Exception: ids in `w/done-to`.
- The actor is always kept.
- It does not cover:
  - **Sleep.** Being asleep is an occupation (`:busy {:asleep? true}`, occupation.clj:12-18), not a physical faculty, so sleepers stay in the audience of sight events.
  - **Busy people.** They are kept too.
  - **Impeded senses.** Only `:disabled` removes; :sight and :hearing have no :impeded level anyway (physical.clj:36-39).
  - **Event types with nil sense.** Unconsciousness still removes, but blindness does not. Examples: :traversal/stopped, :item/work-ended, :item/added, :travel/waypoint.
  - **Attention.** Nothing judges whether someone noticed; the hidden-knowledge "noticed it?" question is entirely new.

## 6. Recommendation
- **Where:** `subjects-involved` goes in `manor.knowledge` (base tier). Callers in `engine/` already require it, and it needs no mechanic.
- **How:** walk `(:data event)` deep (`tree-seq coll?`), take every string, and keep the typed subjects `[:location s]` and `[:item s]` that are keys of `(:hidden world)`. This uses the world before the event and returns a sorted set. It needs no event-type list and no key table, and it covers nested maps and vectors (:changes, :moved, :made, :item maps, :via).
- **Leave out `:actor`** and person-valued strings: subjects are typed, so an agent id only matches if an item or place shares its id. To make it exact, drop strings that are agent ids.
- **Containment:** an event about a plain item that lies inside a hidden container or hidden place mentions only the plain item's id. Add a `knowledge/enclosing` multimethod (subject → the hidden subjects holding it), registered for `:item` in items.clj beside `conceal`, the same way `conceal` and `witnesses` are. Union it in only if the design wants "a thing taken out of the hidden chest" to count. Otherwise skip it.
- **Who to ask:** per audience member `v`, filter with `(remove #(knows? world v %))`. Exclude:
  - the actor and the party (they already learn through `due-learned` once in the place or holding the thing);
  - people for whom `local-to?` says they are inside the hidden place, since they are witnesses already.
- **Free-text keys:** a free-text value that exactly equals a hidden id is a theoretical false positive (`:text "priest-hole"`). Accept it, or drop strings containing a space; no word lists.
- **Leaks to fix alongside:** `:item/added`, `:item/found`, `:item/work-done` (:gone/:absorbed/:made) and between-stops store names in their data and narrate them unconcealed (§1). An onlooker who doesn't know the thing could read its name there.
