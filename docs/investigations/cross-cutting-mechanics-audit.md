# Why a cross-cutting mechanic is hard to add here (2026-12-03)

Evidence and options, nothing decided. Roadmap B35.

Building `docs/archived/knowledge-jev-design.md` (learning hidden things from talk, reading, sights and
work) needed five read-only audits before the code could be written, and the first three
attempts to have one agent survey and build in one go ran out of time or context without
committing. The audits are kept in `docs/investigations/knowledge-jev-audits/` (A to E; their
file and line references are to the tree of 2026-12-03 and will drift). What they show is that
a rule about "every event", "everything someone is shown" or "every judged activity" has no one
place to live.

## What made it hard

1. **Event data has no convention** (audit A, sections 2 and 3). `:to` is a place in a move and
   a person in a hand-over; `:from` is a place or a container; `:item` is an id in some events
   and a whole item map in others; ids sit inside `:changes[]`, `:gone[]`, `:moved[]`, `:made[]`.
   "The things this event involves" can't be read from keys, so `knowledge/subjects-involved`
   walks every string in the data and tests it by value. That works because subjects are typed,
   and it is the only general answer available.
2. **Some narrations read a name stored in the event** instead of resolving an id for the reader
   (audit A, section 1): `:item/added`, `:item/found`, `:item/work-done`, a between-stop. So
   "what a reader may be told" is decided in two ways, and one of them leaks (roadmap C18).
3. **About fifty `run/emit!` sites** (audit B, section 1), some under the world lock and some
   not, with no point where "what just happened" passes. A check that makes a model call can't
   live in `emit!` (it holds the lock, and the check itself emits), so it needed four call sites
   after actions, a sweep in the round and one after operator commands, placed by a table of
   every site. Nothing tests that the sweep and the per-action checks never see the same event.
4. **The scene judge's input is gathered by many separate reads of the real world** in two
   namespaces (audit D, section 1): the scene's lists, `between/seen-from`, custody lines, recent
   lines, and the verdict checker's own reads. "Show only what this person knows" had seven
   places to change, and `made-review` and `place-review` still read the real world (C19).
5. **A judged activity reaches the judge by two paths** with different rules (audit E, section
   1): a job ending in a later round runs in a future on a snapshot and may not emit; an
   immediate act runs inline. Each mechanic that adds a step before the judge is written twice,
   and needed a deferring form of the decision call (`models/decide-deferred!`).
6. **Who perceives an event is settled in three places**: the constructor's `:visible-to`, the
   perception filter in `emit!` (unconscious, blind, deaf), and each consumer's own check for
   sleep (`attending?`). Audit C and audit A disagreed about whether a move is perceived by
   sight, and only reading the method settled it.

## Options for the refactor

- **A declared shape for event data**: the places, items and people an event involves under
  fixed keys or a registered accessor per type, so narration, visibility and checks like
  `subjects-involved` read one thing. Fixes 1 and 2.
- **One "after events" hook outside the lock**: callers hand the events they emitted to one
  function (or the run collects them and drains at defined points), where knowledge, relations
  and future checks register. Fixes 3 and removes the call-site table.
- **One "view for a judge" built from a projection**: a single function gives the scene, the
  people, what lies between and the recent lines for an actor, and judges take that value
  rather than the world. Fixes 4.
- **One path to the scene judge**: the immediate act as a job that ends at once, prepared and
  applied by the same two functions. Fixes 5.
- **One audience function**: who took an event in, covering consciousness, senses and sleep.
  Fixes 6.
- For agents working here: an index of events (type, data keys, audience, sense) and of emit
  sites, generated or checked by a test, would have replaced audits A and B.
