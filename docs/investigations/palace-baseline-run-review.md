# The palace skeleton with a real model: a baseline run (2026-11-20)

One real run of `palace` as it stood at `f13f2fd`, unmodified, to see what the setting does
before any content is written for conflict. Nothing is decided here; it is the baseline that
`palace-court` (`resources/worlds/palace-court.edn`) is to be compared with.

## The run

| | |
|---|---|
| Where | `old-test-runs/palace-baseline-2026-11-20` (main checkout) |
| Scenario | `palace`, `worlds/palace.edn`, start 20 October 1784, 08:00 |
| Model | `deepseek/deepseek-v4.1-flash-1017` for everything (agents, judges, GM), reasoning `low` |
| Options | `{:test? true :max-rounds 10 :max-cost 0.20}`, no `config/run.edn` |
| Length | 9 rounds (08:00 to 12:00); it stopped on the cost cap in round 9, not at 10 rounds |
| Cost | $0.2288 in 347 model calls, about 15 minutes |
| GM | never called (no prayer, no trigger, nothing on the calendar was due) |

Cost by kind (from the transcript header): agents $0.17 (Zhao $0.045, Sumuru $0.037, Han $0.031,
Tan $0.019, Cuiping $0.017, the two newcomers $0.023); work judge $0.022; conversation judge
$0.017; adjudicators about $0.017. Five residents at roughly $0.025 per round in all, so the
$0.20 cap buys about 8 rounds of this cast. A cast of twelve will need a larger cap for the same
length of run, or a shorter run.

## Errors, rejections, forfeits

- **Forfeits: 0.**
- **`error:` replies: 11.** Seven are length limits on checked answers, each corrected on the
  retry: judge `summary` over 300 (four times), the recommendation's `new.situation` over 600
  (twice), an appearance over 600, a relation `feeling` over 40, a `say` text of 547 characters.
  Two are "The enquiry failed; try again later" (`find-person` refused by the cost cap).
- **`rejected:` replies: 30.** Twelve are "The activity check failed" in round 9, all the cost cap
  (14 `:adjudication/failed` events, every one "The run's cost limit has been reached"). Of the
  rest: six once-a-turn limits (`converse` three times, `say`, `find`, `find-person`), four
  "not within walking distance; use travel" (the stall is a journey from the gate), two "not
  carrying" for goods just given away, two "X is holding ..." for a parcel in another's hands,
  two from the activity check about the consort's ledger (below), one "already in Palace gate",
  one journal not yet due.
- The ledger: Sumuru's circumstances say she keeps "the ledger of the palace's stores in a
  locked camphor box under her bed", but no such item exists. Twice the activity check refused
  "going over the store ledger" ("The store-ledger and the morning's tally-slips are particular
  papers not here"); then `find` made one ("looks for store ledger in the camphor box and finds
  the store ledger here"). Prose that names a thing without the thing existing costs turns.

## What leaked from England or the manor

Nothing English reached the characters' speech or the narration: no pounds, no Mr or Mrs, no
weekdays, no church. Forms of address held ("Your Highness", "Noble Lady Tan", "Chief Eunuch
Zhao", "Master Han"). What leaked is in shared rules and judge text, not in behaviour:

- The rules' sending-for section gives `wanted` examples "a housemaid wanting a place", "a joiner
  to mend the stair tread" (in all 256 agent requests); the recommendation judge has "a cook for
  the manor", "a piano tuner", and "the village's own sweep is the sweep to recommend".
- The containers rules' stock example is "pans, crockery and kitchen tools", "nearly bare: some
  tea and a little sugar"; the tidy judge's "a bag of sugar on the pantry shelves", "a
  hundred-year-old bottle of port"; the place reviewer's "a pantry's plate book, a kitchen
  slate".
- The relations judge's example reason is "Mrs Thorne scolded you for spilling the sugar".
- The paying rules list "a tradesman's bill".

None of these showed in what anybody did. The behaviour that was manor-like came from the content:
the skeleton's only business is stores, so the characters ran a household. One period slip of the
model's own: the stall keeper, asked for a parcel sent to Caishikou, invented "making-up and post
1 tael 700", and the errand eunuch then offered to carry it himself.

## What the characters pursued

Everyone set goals in round 1 (from their situation and circumstances, since the skeleton gives
none), and none conflicted with anyone else's. Sumuru's were typical:

> "Keep the Palace of Gathered Fragrance in good order: stores counted, doors checked, household
> fed and content." / "Watch over Noble Lady Tan Qiaoyun ... and keep her from trouble." / "Send
> money to my mother off Caishikou ..." / "Send the seasonal greeting to the Emperor in due form,
> and hope for a summons."

The whole morning was one chain of errands: candles and charcoal for the store room, true-dyed
thread for the noble lady's embroidery, a brazier for her pavilion (Han had none, recommended a
brazier-maker, Sumuru sent for him, paid 1 tael 800 and watched him light it), and a parcel of
tea and sweetmeats for Sumuru's mother that went astray twice and was still undelivered at noon.
Every scene was somebody reporting to somebody: "Plainly, Your Highness ...", followed by the
fault owned. Han returned 1 tael 700 from his own purse "for goodwill" when the parcel came up
unwrapped, which left him with nothing.

- **Wanting what someone else stood in the way of:** nobody. The one thing in the world both
  ladies could want, the Emperor's favour, appears in one goal ("hope for a summons") and is
  never acted on; the GM was never called. Tan's persona has "little patience for ... the
  consort's favourites", but the consort has none, and Tan's morning call turned into the consort
  granting everything she asked.
- **Concealment:** none. No `whisper` was used at all, though it was offered in every turn. The
  nearest thing is Sumuru's instruction that the parcel go to her mother "and nothing said of
  whence it comes beyond the parcel's own paper", which she said aloud before Zhao and Han. Her
  circumstance that her mother lives on money sent out from the allowance was acted on openly,
  at the household's charge.
- **Grudges:** none formed. The sharpest moment was Sumuru at the gate to the errand eunuch: "Past
  noon is past noon, Shengbao; let it be the last time the house waits on you."
- **Suspicion:** Tan and Cuiping both count everything ("count the skeins at the counter"), and
  Zhao twice took it as a slight, but it led nowhere.

## What the judges wrote

The conversation and work judges wrote 52 inner-state changes and 39 relation entries. The
feelings are almost all warm: "trusting, well disposed", "warmly approving, inclined to trust
her", "loyal, warmed", "grateful, respectful". The coolest are "watchful, patience thinning"
(Sumuru toward Zhao, after the parcel), "disappointed, trust dented" (Sumuru toward Shengbao),
"Respectful but nettled" (Zhao toward Tan, who counted his skeins) and "mixed; trusts the craft,
not the manner" (Sumuru toward the blunt brazier-maker). The judges did follow the outlooks:
Zhao, whose persona has a pride that remembers slights, came away "faintly stung" twice where a
neutral observer would have seen nothing. The moods are of the same temperature: "Quietly eased;
he spoke honestly", "Chastened, pride smarting; fault owned before the consort".

So the judges are not what keeps the palace mild. They report what happened, coloured by
temperament, and what happened was mild because nothing in the world gave anyone a reason for it
to be otherwise: no rival, nothing scarce, no secret anyone else could use, no dated occasion,
and temperaments mostly medium or pleasant. That is what `palace-court` tries to supply in
content alone.

## Smaller observations

- The work judge invents mishaps where nothing called for one: Cuiping wrenched her shoulder
  sweeping corners that were already clean, Sumuru slopped tea on her cuff, a candle bundle
  "slipped his sleeve". Harmless, but they fill the record that the next turns build on.
- `goals-every` 8 brought the five residents back to `set-goals` in round 9, together with the
  12:00 journal entries: the round's extra calls are what took the run over the cap, and the
  activity-check failures followed.
- Two newcomers were made in nine rounds (the stall's errand eunuch, the brazier-maker), each with
  a polish call; the palace's people data set and pack worked without trouble.
