# Audit C: bystanders and tests for `noticed` (read-only; HEAD 3c0c16a)

## 1. Calibration shape (`:noticed`)
- Cases: dev/knowledge_cases.edn:374-437 (5 cases, 7 checks). Check shape documented at :10
  `{:subject-idx i :bystander-idx j :bystander "Name" :expect :yes|:no}`.
- `:state` keys, every case: `:place` (string), `:event` (one narrated sentence, naming the hidden
  thing by its real name), `:bystanders` (vector of `{:name :doing}`, nothing else: no physical,
  position or recent), `:hidden_things` (cards: `{:kind :name :desc :connected_to}` for places,
  `{:kind :name :desc :where}` for items; no `:known_by`, no `:owner`).
- Question (dev/knowledge_eval.clj:50-57): `{:type :score :instructions {:hidden_thing
  "`hidden_things[i]`" :bystander "`bystanders[j]`" :question q} :criteria c}`, `q`/`c` from
  `(prompts/score-template {} "decisions/knowledge/noticed.md" {:bystander "Name"})` (3 levels).
  Note: `:bystander` holds the *path*, while the template's `{{bystander}}` gets the *name*.
  Disclosed instead puts the name in `:listener` (judging/knowledge.clj:104-105).
- One question per (subject, bystander) check; keys `:q-0`, `:q-1` (eval :33, :59-63). Threshold 1.4
  (eval :73-76), same as `disclosed-threshold` (judging/knowledge.clj:30-34).
- Full case (knowledge_cases.edn:374-386):
```
{:id :walk-watched-vanish-into-wardrobe :kind :noticed
 :state {:place "Noble Lady Tunggiya's bedchamber"
         :event "Tunggiya Meixiang opens the back of the lacquered wardrobe and walks from Noble Lady Tunggiya's bedchamber into Closed room behind the wardrobe."
         :bystanders [{:name "Qiuyue" :doing "standing idle in the bedchamber"}
                      {:name "Chen Xiaoyun" :doing "kneeling with her back turned at the far end of the room, tending the hearth fire"}]
         :hidden_things [{:kind "hidden place" :name "Closed room behind the wardrobe"
                          :desc "A narrow dark store-room concealed behind the heavy lacquered wardrobe in Tunggiya's bedchamber."
                          :connected_to ["Noble Lady Tunggiya's bedchamber"]}]}
 :checks [{:subject-idx 0 :bystander-idx 0 :bystander "Qiuyue" :expect :yes}
          {:subject-idx 0 :bystander-idx 1 :bystander "Chen Xiaoyun" :expect :no}]}
```
- Template noticed.md:3 refers to "`bystander` (`doing`, physical state)": the field paths are
  `bystander`/`doing`, but the state uses `bystanders[j]`; physical state is named but no case sent it.
- Calibration `:doing` texts are hand-written ("standing idle", "being confronted by Father Gale");
  the engine has no such text for an idle person (see 2).

## 2. What a person is doing now
- `:busy` on the agent: `w/busy` (world.clj:99-105) → `{:activity :until :asleep? :hibernating?
  :job :started-alone? :interrupted-by}`; reducer world.clj:187-191. Set by `occupation/occupy`
  (occupation.clj:10-18; `activity` "reads after 'is'", e.g. "asleep", "reading in the library").
- Predicates: `occupation/asleep?` (:22, asleep and not roused), `occupation/engaged?` (:28, busy,
  awake, not hibernating, not interrupted), `occupation/hibernating?` (:69).
- Jobs (`spend-time`/`work-on`): `[:item-jobs id]` with `:doing :place :items :started :due`
  (items.clj:55-58, reducer :700-701); worker's `:busy :job` holds the id; `items/job` (:269).
- Conversation: not in the world value. Its state lives only in the engine loop
  (conversation.clj:15-16); lines carry `[:data :conversation]`. No "in a conversation" flag.
- Idle (not busy): nothing at all. No function produces "standing idle".
- Existing renderers of current activity for a judge:
  - `item-views/look-person` (core/items/views.clj:59-70): name, appearance, aspects,
    `physical/with-status`, `:doing` = `(:activity busy)`, custody links, carried things.
  - traversal `candidate-entry` (judging/traversal.clj:186-198): `(physical/with-status {:name}
    a)` + `:position` title + `:activity` (from `candidates`, :100, = `(:activity (w/busy ..))`) +
    `:recent` via `seen-lately` → `recent/lines-since` (traversal.clj:134-140, recent.clj:85-96).
    Candidates are only `engaged?` people (traversal.clj:35-44), so idle never arises there.
  - scene for the work judge: items/work.clj:117-121, `with-status {:id :name}` + `:doing`.
- Physical: `physical/with-status` (physical.clj:177-184) adds `:physical` (`physical/shown`,
  :168-175, e.g. `{:sight "disabled"}`), `:impediments`, `:dead true`. Predicates: `physical/can?`
  (:71, faculty not disabled), `physical/unconscious?` (:60). Faculties: physical.clj:32-40
  (`:sight` only `:disabled`). `physical/judge-view` (:186-196) is the work-judge variant with times.
- Eligibility precedent: judging/knowledge.clj:61-68 `listening?` (active, not GM, not asleep,
  not hibernating). Design §3.3 (docs/archived/knowledge-jev-design.md:161-165): onlookers = recorded
  `:visible-to` less asleep/hibernating; sight/unconsciousness already filtered by
  `physical/perceivable` (physical.clj:261-275) for `:sight` events.

## 3. Describing an event as an onlooker would
- `narrate/describe` multimethod (narrate.clj:10-12) takes `[event names]`; `names` from
  `narrate/names world` (narrate.clj:224-238). Built on a person's projection (`knowledge/world-for`)
  a concealed place/item reads as a neutral phrase (narrate.clj:207-222); built on the full world it
  names the hidden thing. Calibration events name it, so use the full world's names.
- Stamped/visible variants: `recent/event-lines`, `recent/narrated-lines` (recent.clj:43-75).
- Relevant narrations: `:agent/moved` narrate.clj:88-92 ("X goes [with Y] from A to B."; with `:as`,
  a taken move); `:item/taken` items.clj:965-973; `:item/put-down` :978-979 ("X puts down the dagger.");
  `:item/given` :981-984; `:item/put-in` :975.
- Sight: all item moves are `:sight` (items.clj:644-645); `:agent/moved` has no `perceived-by`
  (default nil, world.clj:56), so a blind onlooker stays in its `:visible-to` — the filter does
  not remove them for moves.
- Walk visibility: ruleset/actions.clj:112-125: `(into (space/here world actor) (space/present world
  place))`, both endpoints; places in `:via` see nothing. Walking library→old-chapel *through* the
  priest hole is one event naming only Library and Old chapel (`:via ["priest-hole"]`).
- `:item/put-down` effect: judging/item_actions.clj:470-472, `{:item id :place ..}` seen by
  `space/here`; `:free` unless the thing is fixed or a person (:416-420).

## 4. Test pattern (git show HEAD:test/manor/knowledge_jev_test.clj)
- Fixture: `(use-fixtures :once support/with-runs)` (:26). Subjects as defs `hole`, `dagger`, `letter` (:28-30).
- Start: `start` (:47-52): `(e/start-run :hidden (merge {:llm :mock :offline? true :test? true :gm :off
  :run-id (str (gensym "knowledge-jev-"))} opts))`; always `(try ... (finally (e/stop-run run)))`.
- Decider: `scoring` (:32-45) wraps `decisions/mock`; dispatches on `(:kind (:ctx request))`,
  `:knowledge` requests are `swap!`ed into atom `seen` and every question gets `{:type :score :score s
  :confidence 1.0}`; `:throw` throws; `:relations` uses `relations-judge/mock-answers`. Passed as
  `{:decider-impl (scoring seen 2.0)}`; calls counted with `(count @seen)`.
- Acting: `try!` (:54-55) = `(resolve/resolve! run actor (run/action-named run action) args)`,
  result `{:ok ..}` or `{:rejected reason}`. Placing: `@(e/place! run "tom" "library")` (engine.clj:362).
- Learned since a point: `learned` (:57-63) over `(subvec (e/events run) from)`; `knows?` (:65).
- Asleep: `(e/emit! run [(occupation/occupy (e/world run) "tom" "asleep" 99 {:asleep? true})])` (:222);
  pure variant via `w/apply-stamped` (:119). An engaged activity: same with a text and no `:asleep?`.
- Blind: `@(e/afflict! run "tom" {:faculty :sight :level :disabled})` (engine.clj:399-411; used in
  test/manor/immediate_act_test.clj:170). Unconscious: `{:faculty :consciousness :level :disabled}`.
- Pure request tests build events by hand (`line`, :100-104) and call the builder on `(e/world run)`.
- Walking into the priest hole (test/manor/hidden_actions_test.clj:89-94):
```
(is (:ok (try! run "mrs-ashe" :walk {:to "priest-hole"})))   ; Mrs Ashe starts in the library
```
  Minimal witnessing setup: `@(e/place! run "tom" "library")`, then the walk above; Tom is in the
  `:agent/moved` audience. Take/put-down: `(try! run "mrs-ashe" :take {:item "dagger"})`
  (hidden_actions_test.clj:51), then `:put-down {:item "dagger"}`.
- Engine-level count of default-mock calls: `(store/read-llm (:dir run))` filtered on
  `(= "decision/knowledge" (:agent %))` (:286).

## 5. Hidden fixture (test/fixtures/hidden.edn; scenario test/manor/scenarios/hidden.clj, empty mock day)
- Places: library (:23-25) joins priest-hole (:26-27, hidden); old-chapel (:28-30) reached only
  through the hole; kitchen, servants-room, entrance-hall, mistress-bedroom.
- Items: dagger (hidden, in library, :45), letter (hidden, in hole, :47), chalice (hidden, carried by
  Father Gale, :48), lamp and candle stub (not hidden).
- People: Mrs Ashe (library; knows hole, dagger, letter: :51, :60); Tom (kitchen; knows nothing, :53);
  Father Gale (in hole; knows hole and chalice from state, not dagger or letter, :55).
- Usable as-is:
  - non-knower in the library while a knower walks in: place Tom in library, Mrs Ashe walks to
    priest-hole → bystander Tom, subject hole. Out of the hole: Father Gale walks to library with Tom
    there (Gale knows hole).
  - hidden item put down/taken in front of someone: Mrs Ashe takes/puts down the dagger with Tom
    (and/or Father Gale placed in library: he doesn't know the dagger) present.
  - asleep/blind/absent bystander: `occupy`/`afflict!`/Tom left in kitchen.
  - two non-knowers of one subject with different states: dagger with Tom and Father Gale both
    placed in library (one occupied, one idle).
- Working tree (uncommitted, other agent): hidden.edn adds a non-hidden `note` in the kitchen with `:text`.
- Missing:
  - a second non-knower of the priest hole (only Tom); adding one (e.g. a maid) is needed for
    grouping/different-activity tests on the hole.
  - nobody starts with an activity; tests must `occupy` someone.
  - `:item/given` of a hidden item teaches the recipient from state (items.clj:668-671); a third person
    present is needed for a given-bystander case (fixture can do it with Father Gale placed).
  - Unclear by reading: whether a mover's party (custody `:with`) should be excluded beyond the
    actor; design §Phase 2 (design.md:309) says "not in mover's party".

## 6. Recommended production `noticed` state (match calibration)
```
{:state {:place "<place name where the bystanders are>"
         :event "<narrate/describe event (narrate/names world)>"   ; full world: names the hidden thing
         :bystanders [{:name "Tom" :doing "<busy :activity, or omitted when idle>"
                       :physical {...} :impediments [...]}]          ; via physical/with-status, only when set
         :hidden_things [(knowledge/describe-subject world s) ...]}  ; no :known_by, as calibrated
 :questions {:q0 {:type :score
                  :instructions {:hidden_thing "`hidden_things[i]`" :bystander "`bystanders[j]`" :question q}
                  :criteria c}}}   ; q,c = prompts/score-template world "decisions/knowledge/noticed.md" {:bystander name} 3
```
Decision needed: idle bystanders have no `:doing` text in the world; calibration sent invented ones.
