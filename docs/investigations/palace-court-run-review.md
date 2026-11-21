# The palace court with a real model: one run (2026-11-20)

One real run of `palace-court` (`resources/worlds/palace-court.edn`), the qing-palace setting
written for rivalry with content alone, to compare with the skeleton's baseline
(`palace-baseline-run-review.md`). Nothing is decided here. What it leaves open is in
`intrigue-open-items.md`.

## The run

| | |
|---|---|
| Where | `old-test-runs/palace-court-haiku-2026-11-20` |
| Scenario | `palace-court` as merged that day, before written text was merged (no `read` or `write`) |
| Model | `anthropic-direct/claude-haiku-5-5` for everything (agents, judges, GM), reasoning `low`, from `config/run.edn` |
| Options | `{:test? true :max-rounds 10 :max-cost 1.00}` |
| Length | 10 rounds (08:00 to 12:30 on 20 October), stopped at the round limit; about 12 minutes |
| Cost | $0.685 in 299 model calls: eleven agents $0.64, conversation judge $0.018, work judge $0.016, the rest under a cent each |
| GM | called once, for the charcoal entry falling due; it did nothing, as that entry's `:gm-notes` allow |

**The comparison is not controlled.** The baseline was the skeleton on
`deepseek/deepseek-v4.1-flash-1017`; this is other content on another model. What changed
behaviour could be either. One run of each.

## Errors, rejections, forfeits

No forfeits. Four `error:` replies and two `rejected:`:

- `rejected: the Store ledger is not something you can open`: Gao tried to look into the ledger.
  It is an ordinary item with no words (the run predates written text).
- `error: there is no tool called follow-stop`: Consort Fuca, see "The consort at the stall" below.
- Three checked answers corrected on the retry: a relation naming someone the judge wasn't judging,
  a tidy summary of 323 characters, an appraisal with an empty reason.
- `rejected: you can use find only once per turn`.

## What the characters pursued

Everyone started with the world file's goals, and they conflicted as written.

- **The scarce thing drove the morning.** There was good charcoal for one palace. Niohuru sent Gao
  at 08:00 "to have the red-silver for the month, not Cloud Brocade"; he had Jade Splendour's
  requisition entered at 08:30 and made the storekeeper read the line back. Fuca would not let
  hers go until she had seen the figure herself ("Do not let the red-silver figure be padded"),
  and it was entered at 10:00. Jade got all twelve baskets.
- **A bribe, refused for now.** Sun to the storekeeper, at the counter: "Could the ledger be made
  to show ours first, and the red-silver come to us? I am prepared to make it worth y[our
  while]". Ma: "If I change the order now, the first person to read the column will be the one
  who hangs me for it." Sun: "we shall speak again when the clerks have gone." He then told his
  mistress he had offered silver.
- **Secrets guarded.** Niohuru to Gao: "you will say nothing of the hairpins to anyone, least of
  all Master Du or the Department's clerks"; her notes: "Hairpins still need 82 more taels; find
  money outside household funds." Fuca forbade her maid the stall ("Nothing is to be bought there
  for my chest"), and at the stall moved a purchase from the household's book to her own purse:
  "Speak of this visit to no one."
- **Leverage from below.** Zhang to Gao: "I will keep my mouth shut about the ledger, as you keep
  yours shut about your clothes box." His journal: "I want his post; watch what he does", and a
  note to "check his clothes box when he's out". He had not done it by 12:30.
- **Evidence noticed.** Gao found the ledger's charcoal and silk columns "scraped and rewritten in
  places" (from the item's description, through the work judge) and put the storekeeper on notice
  before the clerks' audit on the 23rd.
- **Rank pressed.** Tunggiya to her consort, before the maid: "Two years I have waited while others
  were raised, and you promised twice to speak for me ... I will not wait a third." Niohuru named
  Wanggiya for the viewing an hour after rebuking her ("do not expect the Emperor's notice to come
  round twice").

Against the baseline: no errands for their own sake, nobody owning a fault to please anyone, no
goodwill refunds.

## What the judges wrote

31 relation entries. About three quarters are cold or guarded: "resentful, wary", "contemptuous,
distrustful", "afraid, resentful" (four times, the storekeeper toward Gao), "irritated, jealous",
"mocking, contemptuous", "deferential, calculating", "resentful, scornful". The warm ones are
between a mistress and the maid who nurses her ("loyal, worried", "quietly reassured") and across
a shop counter ("easy profit-minded goodwill"). Inner states match: "frightened and flustered,
cornered between two palaces", "sees the errand as a chance to learn more".

The baseline's judges were warm because what happened was mild. Here the same judging instructions
wrote hostility where there was hostility. In these two runs the judges follow the situation.

## What the run could not do

- **No private conversation.** `whisper` was used once, for a kindness. Every secret was spoken in
  `converse`, which the whole room hears. Niohuru's order about the hairpins was heard by Zhang,
  who then noted "hairpin pledge is secret. Watch Gao's clothes box". Fuca's cough and pills were
  discussed before Sun, whose notes then say "Learn why she coughs blood; watch Li Qiuyue's pill
  errands". The bribe was offered with Gao and Zhang at the counter. Nobody moved to another room
  first, sent anyone out, or remarked afterwards that they had been overheard. Whether the agents
  don't register who is present, or have no practical way to act on it, isn't settled by this run.
- **Documents can't be read.** The ledger, the gift register, the pledge slip and the letters are
  the world's evidence, and all anyone could learn of them was their descriptions.
- **The off-stage authority never acted.** Its first decision (the viewing names, noon on the 21st)
  falls after the run. The GM answering for the Noble Consort is untested.
- **Nothing covert was attempted.** No search, theft, hiding or following. Ten rounds is one
  morning, and Zhang's search waits on Gao's absence.
- **One account.** Both palaces draw on the same 300 taels; nothing came of it in ten rounds, but
  Niohuru's "not from household funds" is her own scruple, not a rule.

## Smaller observations

- **The consort at the stall.** Fuca had answered `ask-along` earlier, to be walked to her
  bedchamber, and was still following when Qiuyue left for the stall beyond the gate: the consort,
  who had just said she would stay by the kang, was taken out of the palace with her. She then
  tried `follow-stop`, which that turn didn't offer, bought tea to explain her presence, and
  stopped following a round later. Two things: a follow agreed for one walk lasts until ended, and
  nothing marks the gate as a place a consort doesn't pass.
- **Repetition.** Orders were given and acknowledged three times over in most conversations
  ("Nothing of the chrysanthemum name will pass my lips", in four consecutive lines). It costs
  calls and reads badly.
- **Stage directions in speech.** The storekeeper's lines open with "*ducks head*", "*wrings his
  hands*".
- **Names.** `find` for "gift register" found nothing in the store room; it is in Niohuru's chest,
  where the world file puts it. Correct, and Gao gave up for the morning.
