# Written text: reading and writing on things

**Status:** agreed with the user (2026-11-20; sections 2 and 8). Built and mock-tested
(`manor.judging.read`, `test/manor/written_text_test.clj`; section 10); a first real run, and the
reader judge's fix after it, in section 11. Branch `written-text`.

Read `AGENTS.md` first, then `src/manor/core/items.clj`, `src/manor/core/items/views.clj`,
`src/manor/judging/item_actions.clj` (the item actions), `src/manor/judging/find_person.clj` (a
small query judge of the same shape as the reader below) and `src/manor/features/post.clj`
(dispatch keeps the whole item).

## 1. Why

Letters, notes, characters and ledgers exist only as ordinary items. Whatever one says is
whatever its `:desc` happens to say, at most 400 characters, written by the scene judge when
`spend-time` "writing a letter" makes one. Nobody can read a letter they've been handed, and
nobody can put particular words on paper. The post's stopgap already keeps the whole item it
dispatches (`[:state :post]`), so words carried on an item are what a later postal system needs
(`docs/investigations/letters-and-post-investigation.md`).

## 2. Decisions (the user, 2026-11-20)

1. **An item may carry `:text`:** optional, apart from `:desc` and the aspects, at most 2000
   characters in all. `look`, `open` and the views never show it, and they don't mark that
   something has writing on it. A marker can be added later if testing shows agents don't think
   to `read` letters.
2. **`read {item}`:** free (but see 4.2), offered on a turn and on a conversation line. The
   words go into the tool reply only. Others present see that the person reads the thing, not
   what it says.
3. **What was read isn't kept.** The reply vanishes with the turn, as any tool reply does: to
   use what a letter says, the agent uses it that turn (a `note`, an answer, a word to someone).
   Future work (roadmap): a summary of what they read put into their context automatically.
4. **`write {text, item?}`:** once per turn, on a turn only, never on a line. With `item`, the
   words are added to what's already written there. Without it, a new generic thing to write on
   is made, carried by the writer. No erasing, and no rules about adding are told to agents:
   they write, and if there's writing already, theirs comes after it.
5. **Anything may be written on** for now: a letter, a slate, a ledger, a chair.
6. **Reading and writing always work:** no literacy, light, pen or ink. Only the physical
   faculties the item actions already ask for (sight, grasp) apply.
7. **`spend-time` writes no text.** The scene judge's `made` gets no `text`. Real words come
   only from `write`. Otherwise large abstract things (a ledger of years of accounts, a bundle
   of letters) would suddenly be expected to hold real text.
8. **The generic thing is set per world, with a default.** It lives in the world file
   (`claudeworth-small.edn`, `palace.edn`), not in code (section 5).
9. **No text is destroyed for now.** Later, perhaps, the tidy judge may clear away very old
   writing.
10. **Things written by judges may still have no text.** A letter made by `spend-time`, a
    written character, a household ledger: all fine without `:text`.
11. **Reading something with no text is judged** (section 4): a small model call says, in
    summary, what it would plausibly say. A written character with no text still reads as a
    character for that person.
12. **Judges don't see `:text`** for now. If agents copying text out turns out to be a problem,
    it gets dealt with then.

## 3. Data

```clojure
{:id "letter-3" :name "Letter" :desc "A sheet of writing paper, folded." :custodian "hale"
 :text "Dear Mother,\nAll is well at the house..."   ; optional, 1-2000 characters, only `write` adds to it
 :summary-cache "A character for Ellen Pike..."}  ; optional, the reader judge's summary (4.3); engine and judge only
```

- `items/max-text` is 2000. `Item` (the world-file schema) gets `[:text {:optional true} [:string {:min 1 :max max-text}]]`,
  so a world file can start a thing with words on it.
- **One new event, `:item/written`** `{:item id :text "..." :made? bool}`, visible to those
  present, perceived by sight, narrated "Hale writes on the letter" or "Hale writes a letter"
  with no words. Its reducer sets `:text`, or adds to it after a blank line, and touches the
  item. When `write` names no item, the same event's data carries the new item (as `items/added`
  makes one), so one event makes it and writes on it.
- **`:item/read`**, visible to those present, perceived by sight: "Hale reads the letter", no
  words. Its data carries the judge's summary when there was one, so replay sets `:summary-cache`
  without calling out (invariant 4).
- Narration and the operator's view: the operator sees every field, `:text` too (the GM's view
  did, until the GM was removed), and so does the transcript (via the event). Nothing agent-facing does, except the `read` reply.

## 4. `read`

### 4.1 The action

`read {item}`. The item must be reachable (`items/reachable?`: carried, or lying here, or inside
something here, closed or not, since reading it means getting it out). It needs sight
(`physical/sight-reason`). Not while travelling.

The reply:
- **It has a `:summary-cache`:** that summary first, then any words written on it.
- **It has `:text` only:** the words exactly.
- **It has neither:** the reader judge is asked (4.3); its answer is the reply and is kept.

### 4.2 Kind and limits

`read` is free when the item has text or a summary, and a query to the reader judge when it has
neither: `:kind-for` decides from the world and args, as `invite` and the moving actions already
do. It has a generous `:per-turn` (4) of its own, counted apart from every other tool's. A
judged read also counts toward the turn's `:max-queries` (now 20, shared by all queries); on a
conversation line, `read` adds one query and one call to what the line allows
(`engine/talk/line-queries`), so a judged read there uses only its own.

### 4.3 The reader judge (`:items/read`, manor.judging.read)

A narrow checked call, like `find-person`: never seen by characters, mocked in mock runs.

- **It is given:** the reader's whole agent record (decision E), their position and the
  place; the item's name, desc, aspects and owner, whom it is for if it's a written character
  (the contact's name and line, never the contact's private record), and the thing it's
  inside, if any; and the reader's recent lines, as other judges get them.
- **It answers:** `{summary: "..."}`, 1-400 characters, in the setting's words: what it says,
  in summary, as the item and context make plausible ("A character for Ellen Pike from Mrs
  Ward of Cranbrook: honest, clean, an early riser, two years in her kitchen"). For a thing
  that bears no writing (a chair), it says so. What is plausible is the judge's call (decision C).
- **Checked:** structure only (a string within its length). A failure after the usual retries
  replies "you can't make out what it says" and changes nothing.

## 5. `write`

`write {text, item?}`, free, `:per-turn 1`, on a turn only. Needs grasp and sight.

- `text`: 1-2000 characters. Written on `item` if given, which must be reachable as for `read`.
  Refused if the words would take the thing past 2000 characters, with the room left in the
  reason ("there's room for only 312 more characters on the letter").
- Without `item`: a new thing to write on is made, carried by the writer, from the world's
  blank (below), named `name` if given, with `:owner` the writer. Its id is a fresh one from
  its name, as `items/added` gives. `name` with `item` is refused.
- Reply: "ok" plus the id of what was written on, so a new letter can be given, put in or
  dispatched in the same turn.

**The blank.** A world file sets it under `:meta`:

```clojure
:meta {... :writing-blank {:name "Letter" :desc "A sheet of writing paper, folded."}}
```

`palace.edn` would give a sheet of xuan paper. Without one, the engine's default is
`{:name "Note" :desc "A sheet of paper."}`. A scenario written in code (village, treasure)
puts it in its `:init`'s `:state` as `:writing-blank`, where the ruleset puts the world file's.

## 6. Where text must survive

- **Removal:** a thing with `:text` is never `absorbable?` or `clearable?`, so neither the
  tidy judge nor the steward folds or clears it, and it is never left `on` something as an
  aspect. The scene judge's `gone` may take it when the activity plainly destroys it (8.B).
- **Splitting:** a move with `amount` (the portion judge) is refused for a thing with text, so
  words are never divided or copied.
- **Redescription:** `redescribe` changes `:desc` only, so `:text` stays.
- **The post:** `dispatched` keeps the whole item, `:text` and `:summary-cache` with it. Nothing to do.
- **Arrivals and send-up** make new items without text. Nothing to do.

Not `identity-bound?`: no mechanic depends on the particular item, only on its words not being
lost. The guards above check `:text` themselves.

## 7. Prompts, all three audiences

- `resources/prompts/docs/items/read.md`, `write.md`; `plain/` variants; an interpreter rule
  that `write`'s `text` is the character's words verbatim, and that "I read the letter" is
  `read`.
- A short rules section, "Reading and writing", on the lines of the post's: reading something
  shows what it says; to put words on paper use `write`; what you read isn't remembered unless
  you note it.
- The reader judge's instructions, `judges/read.md`, and its tool, `judges/tools/read.md`.
- `docs/prompts.md`, `docs/scenario-authoring.md` (Items: `:text`, `read`, `write`, the blank).

## 8. Decided after the first draft (the user, 2026-11-20)

- **A. The reader judge's answer is kept** on the item as `:summary-cache`: seen only by the
  engine and the reader judge, never shown as the thing's own words, never `:text`. Later
  reads of it are free and everyone is told the same. `write` on such a thing adds real text
  as usual; a read then shows the cached summary and the words written.
- **B. Things may be thrown away or destroyed** when someone means to: the scene judge's `gone`
  takes a written thing whose activity plainly destroys it. Only housekeeping (the tidy judge,
  the steward) never removes one.
- **C. The reader judge decides from context** what is plausible; no extra rule on invention.
- **D. `write` takes an optional `name`** for a new thing (within `max-name`). Later: a very
  small summarisation model could name it from its text instead.
- **E. The reader judge sees everything about the reader**: their whole agent record as it
  is, not a picked list of fields, so new fields reach it without changes here.
- **`:max-queries` goes to 20** (was 5): like `:max-steps`, it is a guard against an agent
  spinning, not a budget.

## 9. Later

- A summary of what someone read, kept in their context for a while (decision 3).
- Naming a new written thing from its text with a very small summarisation model (8.D).
- A marker in views that something bears writing, if agents don't think to `read` (decision 1).
- The tidy judge clearing away very old writing (decision 9).
- Judges reading `:text` when an activity copies or acts on a document (decision 12).
- A postal system delivering written things (roadmap B14).

## 10. As built (2026-11-20)

- `manor.judging.read`: `read-action`, `write-action`, the reader judge (`:items/read`,
  `read-request`, `mock-reader`); offered with the item actions (`judging/item_actions`), its
  adjudicator merged in `engine/make-run`. On a line, `engine/talk/read-on-a-line` adds `read`
  when something is within reach; `write` never.
- `manor.core.items`: `:text` and `:summary-cache` in `Item`, `max-text`, `max-summary-cache`,
  `written?`, `with-text`, the blank (`WritingBlank`, `writing-blank`,
  `default-writing-blank`), the `:item/written` and `:item/read` reducers and narration; written
  things are never `absorbable?`, `clearable?` or divided (`split-part`, the portion judge).
- `manor.judging.scene`: a written thing is shown `written: true`; `left-on-problem` refuses
  keeping it as an aspect; the scene judge (not the steward) may give it in `gone`. The scene
  judge's instructions say so.
- World files: `:meta :writing-blank`, checked in `worldfile/problems`, kept by
  `ruleset/init`. The bundled worlds set one (a letter; the palace, a sheet of xuan paper).
- `:max-queries` defaults to 20 (`engine/default-opts`, and the ruleset's rules quote it).
- Prompts: `docs/items/read.md`, `write.md`, `docs/hints/read.md`, `judges/read.md`,
  `judges/tools/read.md`; the things and turns rules (`:tools` and `plain/`); kind 7 of the
  interpreter's guide (`write`'s `text` only the words they gave).

## 11. The first real run (2026-11-20)

`old-test-runs/written-text-check-haiku-2026-11-20`, staged by `dev/written_check/check.clj`:
Claudeworth at 09:00, `claude-haiku-5-5` (the local run config), 8 rounds, $0.42 (cap $0.40,
reached in the last round), no forfeits, no rejected `read` or `write`. Hale had a sealed letter
from his mother with no text, Lady Claudeworth an opened one from her sister with real words;
their goals named the letters, never the tools.

- **Characters read without a marker** (decision 1 holds for now): both read their letters on
  their first turn. Nobody was told to; Mrs Finch, Bert and Lord Claudeworth later read lists
  handed to them.
- **Writing was used widely and well.** Lady Claudeworth answered every point of Meg's letter
  ("Letter to Meg"), wrote a list of household needs for her husband, who read it; Mrs Finch
  wrote a shortage list for her ladyship, which Bert carried to Briggs and read there; Hale
  wrote to his mother and to a Birmingham firm, bought stamps and handed both to Mrs Bell, who
  `dispatch`ed them with their text (in `[:state :post]`). Names were given every time.
- **The reader judge's one call was wrong**, from its instructions: told it was asked "when no
  words have been written on it yet", it said Hale's sealed letter had nothing to read. Hale
  answered it blind, and his journal says it is still unread. Fixed: the instructions now say
  the thing's words exist and only the judge knows them, that reading opens it, and to give its
  content, not the paper. A direct probe of the fixed judge on the same letter, a written
  character and the estate ledgers gave plausible content each time
  (`old-test-runs/written-text-reader-judge-probe-2026-11-20`, under a cent).
- Narration of a new thing now uses "the" ("writes the household needs"), since a writer's
  name may be anything.

Not yet seen: a judged read with the fixed instructions in a full run; a summary read by a
second person; anything destroyed on purpose.
