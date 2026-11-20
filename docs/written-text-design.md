# Written text: reading and writing on things

**Status:** in design with the user (2026-11-20). Decisions so far in section 2; still open in
section 8. Nothing built. Branch `written-text`.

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
 :gist "A character for Ellen Pike, kitchen maid..."} ; optional, the reader judge's summary (4.3, open question A)
```

- `items/max-text` is 2000. `Item` (the world-file schema) gets `[:text {:optional true} [:string {:min 1 :max max-text}]]`,
  so a world file can start a thing with words on it.
- **One new event, `:item/written`** `{:item id :text "..." :made? bool}`, visible to those
  present, perceived by sight, narrated "Hale writes on the letter" or "Hale writes a letter"
  with no words. Its reducer sets `:text`, or adds to it after a blank line, and touches the
  item. When `write` names no item, the same event's data carries the new item (as `items/added`
  makes one), so one event makes it and writes on it.
- **`:item/read`**, visible to those present, perceived by sight: "Hale reads the letter", no
  words. Its data carries the judge's gist when there was one, so replay sets `:gist` without
  calling out (invariant 4).
- Narration and the GM's view: the GM's `gm-view` shows every field, `:text` too, and so does
  the transcript (via the event). Nothing agent-facing does, except the `read` reply.

## 4. `read`

### 4.1 The action

`read {item}`. The item must be reachable (`items/reachable?`: carried, or lying here, or inside
something here, closed or not, since reading it means getting it out). It needs sight
(`physical/sight-reason`). Not while travelling.

The reply:
- **It has `:text`:** the words exactly, under the item's name. If it also has a gist (open
  question A), the gist first, then the words written on it.
- **It has neither:** the reader judge is asked (4.2), and its answer is the reply.
- **It has a gist but no text:** the gist, with no call.

### 4.2 Kind and limits

`read` is free when the item has text or a gist, and a query to the reader judge when it has
neither: `:kind-for` decides from the world and args, as `invite` and the moving actions already
do. Free reads get a generous `:per-turn` (4), so a model can't spin on it. A judged read counts
as a query, so on a conversation line it takes the line's query (one, `engine/talk`).

### 4.3 The reader judge (`:items/read`, manor.judging.read)

A narrow checked call, like `find-person`: never seen by characters, mocked in mock runs.

- **It is given:** the reader (name, position), the place, the item's name, desc, aspects and
  owner, whom it is for if it's a written character (the contact's name and line, never the
  contact's private record), and the thing it's inside, if any. Nothing else of the world.
- **It answers:** `{gist: "..."}`, 1-400 characters, in the setting's words: what it says,
  in summary, as the item's description and kind make plausible ("A character for Ellen Pike
  from Mrs Ward of Cranbrook: honest, clean, an early riser, two years in her kitchen"). For a
  thing that bears no writing (a chair), it says so ("There is nothing written on it"). It must
  invent no facts that change the world (no money owed, no crimes, no names of people who'd
  then be expected to exist) beyond what the thing's description already implies (open
  question C).
- **Checked:** structure only (a string within its length). A failure after the usual retries
  replies "you can't make out what it says" and changes nothing.

## 5. `write`

`write {text, item?}`, free, `:per-turn 1`, on a turn only. Needs grasp and sight.

- `text`: 1-2000 characters. Written on `item` if given, which must be reachable as for `read`.
  Refused if the words would take the thing past 2000 characters, with the room left in the
  reason ("there's room for only 312 more characters on the letter").
- Without `item`: a new thing to write on is made, carried by the writer, from the world's
  blank (below), with `:owner` the writer. Its id is a fresh one from its name, as `items/added`
  gives.
- Reply: "ok" plus the id of what was written on, so a new letter can be given, put in or
  dispatched in the same turn.

**The blank.** A world file sets it under `:meta`:

```clojure
:meta {... :writing-blank {:name "Letter" :desc "A sheet of writing paper, folded."}}
```

`palace.edn` would give a sheet of xuan paper. Without one, the engine's default is
`{:name "Note" :desc "A sheet of paper."}`. A scenario written in code (village, treasure)
sets the same key on what its `:init` returns as `[:state :writing-blank]`, the way
`:meeting-place` reaches the state from the world file (open question D).

## 6. Where text must survive

- **Removal:** a thing with `:text` is never `absorbable?` or `clearable?`, so neither the
  tidy judge nor the steward folds or clears it, and the scene judge's `gone` and left-`on`
  checks refuse it, as they refuse identity-bound things (open question B about burning).
- **Splitting:** a move with `amount` (the portion judge) is refused for a thing with text, so
  words are never divided or copied.
- **Redescription:** `redescribe` changes `:desc` only, so `:text` stays.
- **The post:** `dispatched` keeps the whole item, `:text` and `:gist` with it. Nothing to do.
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

## 8. Open questions

- **A. Is the reader judge's gist kept?** If not, two readers of the same character can be told
  different things, and each read costs a call. Kept as `:gist` (recommended), the item says the
  same thing to everyone, later reads are free, and `write` on a thing with a gist adds below
  it. The gist never becomes `:text`, so it's never treated as real words.
- **B. May a person destroy a written thing on purpose?** "No destroying text" could mean only
  that the tidy judge and steward never clear it (housekeeping), or also that a `spend-time`
  "burning the letter" can't remove it. Recommended: the housekeeping judges never; deliberate
  work may (the scene judge's `gone`), when the activity is plainly destroying that thing.
- **C. How freely may the reader judge invent?** A gist for "a letter from your mother" has to
  say something. Recommended: ordinary, plausible content that fits the desc and the owner's
  known circumstances is fine; anything that would set the world moving (a debt, a summons, a
  named stranger, a crime) is not, and the judge keeps to the vague.
- **D. Can the blank be named?** `write` without `item` gives every new one the blank's name,
  so three letters are three "Letter"s. An optional `name` ("Letter to Mrs Ash") would tell
  them apart. Recommended: allow it, within `max-name`.
- **E. Does the reader judge see the person's own circumstances?** Helpful for "a letter from
  my mother" (it would know she lives in Dudley), but it widens what the judge sees.
  Recommended: only for things the reader owns.

## 9. Later

- A summary of what someone read, kept in their context for a while (decision 3).
- A marker in views that something bears writing, if agents don't think to `read` (decision 1).
- The tidy judge clearing away very old writing (decision 9).
- Judges reading `:text` when an activity copies or acts on a document (decision 12).
- A postal system delivering written things (roadmap B14).
