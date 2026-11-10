# Letters and the post: investigation (2026-11-09)

The question: can an agent mail a letter, and what happens when one hands a letter to Mrs Bell
at the post office? Nothing here is decided. This is the evidence for planning.

## What the code supports

- **No posting mechanic exists.** No action sends a letter item anywhere. The only "by post"
  path is `invite {by "post"}` (`manor.mechanics.visits`), which is valid only at a place with
  `:services #{:post-office}`. It emits `:visits/posted` ("X posts a letter", with no contents)
  and schedules a visit to the manor, 3 lead hours later. It is an invitation, not a letter:
  no item is involved and no message is delivered.
- **The post office is a shop.** `post-office` has `:services #{:general-store :post-office}`,
  and its store profile sells stamps and stationery. Mrs Bell's position (`:postmistress`,
  england-1904 `positions.edn`) has only `:shop-clerk`, and its `:about` reads "selling stamps
  and postal stationery… answering postal enquiries".
- **Mail is deliberately out of scope.** claudeworth-design.md §10 says: "No new … mail-transport,
  telegram, postal-order … mechanics were added. Selling a stamp does not dispatch a letter."
  Roadmap B14 and visits-design §14 defer "a larger postal or remote communication system:
  letters as items, postal transport and delivery, telegrams, correspondence with people
  elsewhere". The roadmap also proposes "candidates by letter", which is not built.
- **`send-for` explicitly isn't a letter.** sending-for.md says: "A letter or message of your own
  brings nobody."
- **Letters do exist as items.** `spend-time` "writing a letter" makes one through the scene judge
  (`made`), and arrival belongings can include letters or characters (`:contact-id`). They are
  ordinary items. Nothing reads where they go.

## What happens in runs

`invite` has **never been called** in any run in `runs/` or `old-test-runs/`. There are no
`:visits/posted` events, and no tool call in llm.edn has `"by": "post"`. Every `:visits/scheduled`
comes from authored visits, the GM or `send-for`.

Agents instead write a letter with `spend-time`, walk to the post office and `give` it to Mrs
Bell. That happened about 10 times (`item/given … :to "mrs-bell"`):

| run | letter | what happened afterwards |
|---|---|---|
| claudeworth-20261023-003357 | Hale → mother in Dudley | Mrs Bell `spend-time` weighed and stamped it; the scene judge set aspect `state: "Weighed, penny-stamped and set in the post bag"`. The item stays in her `carrying` for good. |
| claudeworth-medium-20261025-004637 | Mrs Dobbins → sister at Cranbrook (asking that Nancy come up as kitchen maid) | The best-documented case; see below. |
| claudeworth-medium-20261025-004637 | Mrs Thorne → Mrs Barham | Given, then nothing. |
| claudeworth-medium-20261107-005223 | Emily → mother in Cornwall | Given in round 49, then nothing. |
| claudeworth-medium-20261027-000440 | Miss Nash, fair-copied Christmas letters | One `spend-time` by Mrs Bell, then nothing. |
| claudeworth-20261020-190552 | Hale, "mother's sealed letter" | Given, then nothing. |
| works-trial-piano-fireplace-r8 | Pugh → builders' merchants | Given, then nothing (an off-map supplier). |
| made-review-*-job-4647 / medium-20261107-132710 | Ivy Pegg → Mrs Nash in Norwich | Given, then nothing. |
| claudeworth-medium-20261023-152052 | Merrick → Rudge the sweep | Mrs Bell **gave it to Rudge**, who is on the map. That is the only delivery that worked, and only because the addressee was walking distance away. |
| medium-20261031-191616, -20261105-160532 | notes for Lord C / Merrick | Misrouted notes to on-map people. |

### The Cranbrook letter (claudeworth-medium-20261025-004637)

1. Round 9: Mrs Dobbins tells Mrs Bell she will post a letter. Mrs Bell `spend-time`s "keeping the
   mail-bag open for the coach". This is invented scenery: there's no mail-bag item and no coach.
2. Round 10: Mrs Dobbins writes the letter (a `made` item) and `give`s it to Mrs Bell. Mrs Bell
   says: "Penny-halfpenny … the letter goes in the bag now … Cranbrook will have it tomorrow."
   No `pay` happens, and no stamp is bought. Mrs Dobbins notes it as posted.
3. Rounds 11–17: Mrs Bell notices that her view still lists the letter under `carrying`
   ("it came to me, not into the bag"). She spends three `spend-time` jobs putting it into the
   bag, checking it's in the bag, and so on. The judge narrates success each time ("saw the
   Cranbrook letter into the mail-bag, tied it fast"), but `:changes []`, so the item stays
   carried. She `find`s a "Tied mail-bag" (round 17), which conjures that item, then `put-down`s
   the letter on the counter, not into the bag. In round 21 she takes it up again. The letter
   never leaves the post office.
4. Nancy never comes. Hollis later asks Mrs Dobbins "any word yet from Cranbrook?" and gets
   none. The household planned around a hire that the engine had no way to make happen.

## Diagnosis

- **Mailing a letter isn't supported.** A posted letter is an item handed to a shopkeeper and
  nothing more. No event says it has been sent, it doesn't leave the map, nobody receives it,
  and no answer comes back. The one built path, `invite by post`, is never used, probably
  because agents think of "write and post a letter", not "invite", and because it carries no
  content.
- **The background drives demand.** Many personas and circumstances in claudeworth.edn (and
  the generated casts) mention regular letters: a mother's fortnightly letter, a sister's
  quarterly money, letters that "come oftener than you answer them". Agents follow them, which
  is good characterisation, but it leads into a dead end.
- **The failure isn't silent.** Item state stays true (the letter stays carried, as invariants
  require), so the postmistress notices the mismatch and loops, spending several jobs and notes
  on one letter. The scene judge's summaries say the letter went in the bag while nothing
  changed. That contradiction is the most visible symptom.
- **It's also a hiring channel that doesn't work.** Letters asking a relative to come for a
  place (Nancy) look like `send-for` but bring nobody. The roadmap's "candidates by letter" is
  aimed at exactly this case.
- **Money is skipped.** Postage is talked about but never paid, and stamps are never bought.
  Postage costs are deferred (visits-design §14).

## Possible directions (for discussion, not decided)

1. **Minimum:** a `post` action at a post office (or the pillar box) that takes a carried letter
   item off the map with a `:post/sent` event ("X posts a letter to …", contents private),
   perhaps with a `pay` for postage. That ends the mismatch and the postmistress loop, but
   gives no reply.
2. **Letters to people on the map:** deliver by the next round or post (an item appears with
   the addressee, or at their house), as Merrick's note to Rudge did by accident.
3. **Letters to people elsewhere:** merge with `invite` and "candidates by letter". The letter's
   text goes through a judge (like the invitation or recommendation judge) that decides whether
   it amounts to an invitation, a request for someone to be sent for, or plain correspondence.
   A reply letter could come back later (a GM or writer call), which is the deferred "larger
   postal system".
4. **Prompt-only stopgap:** tell agents and the postmistress that a letter handed to her is
   posted and gone, and make the scene judge remove a letter that a job posts. Cheap, but it
   bends the "talking changes nothing" rule and still brings no one.

## The stopgap built (2026-11-09)

Direction 1 without the payment, at the user's request: a black hole the postmistress
controls. `manor.mechanics.post`:

- `dispatch {item to}`, free, `:needs :dispatches`. It is offered only to someone at a
  `:post-office` place who carries something, and on their line in a conversation (most
  hand-offs happen in one). The item and its contents go under `:items-gone` with the fate "in
  the post to …". Her reply tells her it's out of her keeping and that she should tell the sender.
- The flow is the one agents already use: the sender `give`s, the postmistress `dispatch`es.
  Senders don't get the tool, which keeps the counter in the loop and avoids a second path.
- The rules section "The post" says letters go through the counter, that saying a letter is
  posted sends nothing, and that posting brings nobody (`send-for` or `invite` do). That last
  point is aimed at the Nancy case.
- **Across settings:** code knows only a capability (`:dispatches`) and a service
  (`:post-office`). The words are templates under `docs/post/` and `rules/sections/post.md`, and
  the address example is the pack parameter `:post-example`. A pack with another way of sending
  letters (the palace's gate eunuchs, a courier's office) gives `:dispatches` to that position
  and `:post-office` to that place, and overrides the templates' wording if "post" is wrong.
  The service id stays `:post-office` because `invite by post` already keys on it. Without both
  pieces, as in the palace now, nothing is offered and the rules don't mention it.
- Not done: postage isn't charged by code (the doc says a stamp is sold at the counter or paid
  for with `pay`); there's no delivery to people on the map, and no replies. Letters handed over
  in older runs aren't affected.

**Room to grow.** A dispatch isn't only a deletion. Each one is kept in `[:state :post]` as a
record with status `:sent`. The record holds the whole item as it was, including its
description, which holds a written letter's words, and everything inside it. It also holds
`to`, the clerk, the counter, the round, and `from`: the person who handed it in, which the
postmistress gives as an optional argument. A real postal system then needs no change here:
- a tick (a scenario `:system`, like deliveries') reads the `:sent` records and emits its own
  events (`:post/delivered`, `:post/answered`) that move their status on;
- `items/added` re-creates the letter where it arrives, from the record's `:item`;
- a judge can read the letter's words to decide whether it's an invitation, a request to send
  for someone, or plain correspondence, and a writer can draft a reply.

**Real-model check** (`old-test-runs/post-dispatch-contrived-hale-letter`, deepseek-v4.1-flash,
4 of 6 rounds, $0.14). The world was contrived with `dev/post_check.clj`: Claudeworth at 09:00,
Hale at the open post office with a sealed letter to Dudley and a goal to post it. In round 1
Hale asked Mrs Bell for postage. She quoted a penny stamp with `quote-goods`, and Hale bought it
and `give`s her the letter. On the same line Mrs Bell called
`dispatch {item "letter-to-dudley", to "Mrs Hale, Dudley", from "hale"}` and said "It has gone
into the bag … you need not stand over me." Hale noted it as posted and moved on. Mrs Bell's
new goals include "See the mails go out with every collection and nothing sits unsent", and
she never went back to it. There were no errors about the post. The run's 8 rejections were
other tools.

Small leftovers: the bought stamp stays in Hale's `carrying`, as nothing sticks it on.
Harmless, but the dispatch doc could tell her to take the stamp too, or the sender could be
told to give both. Postage still isn't required by code.
