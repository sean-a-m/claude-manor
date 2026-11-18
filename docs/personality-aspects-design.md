# Personality: ten aspects, shown as notes about the world

Giving agents more distinct personalities. Built, mock-tested and merged into master
(2026-11-17). Real-model use so far: the small and medium Claudeworth casts re-rolled, one
8-round run of the medium household on the first version (before the judges' change below), and
a replay of ten of its conversation-judge calls. No run yet with every change in place; see
"What's next".

## What changed

1. **Ten aspects replace the Big Five levels.** A person's `:temperament` is a level (`:low`,
   `:medium`, `:high`) for each of ten aspects, two to each trait (DeYoung, Quilty and Peterson,
   2007): volatility, withdrawal; compassion, politeness; industriousness, orderliness;
   enthusiasm, assertiveness; openness, intellect.
2. **No phrenological faculties.** They are no longer generated, stored, checked or shown.
   `faculties.edn` is gone; `roll-cast!` removes a leftover `:faculties`. The runtime appearance
   writer no longer gets "small senses" (spectacles came from there).
3. **Bell-curve generation, traits first** (`mcp-servers/people/src/people/generate.clj`,
   `roll-temperament`). Each trait's score is `spread × N(0,1)`; each aspect's is
   `coherence × trait + sqrt(1 − coherence²) × spread × N(0,1)`, so every aspect also has
   standard deviation `spread` and correlates with its trait at `coherence` (and with its sister
   aspect at `coherence²`). A score below `−threshold` is low, above `+threshold` high.
   Every aspect is centred on medium.
4. **Agents aren't told their personality.** The "Your nature" readings are gone from "Who you
   are" (circumstances stay, as "Your circumstances"). Instead each aspect adds one note about
   the world to the agent's `## Special Instructions`
   (`manor.mechanics.people/personality-notes`, templates `resources/prompts/personality/<aspect>/<level>.md`).
5. **The polish** reads ten aspect levels instead of five trait levels and seven faculties; its
   instructions say to show both of two aspects that pull apart.
6. **The agent preamble and turn closings** (`agent/preamble.md`, `agent/turn-closing.md` and
   their `plain/` counterparts) no longer tell agents to embody their given characteristics.
   They say to determine their own goals and decide how to achieve them from what they know and
   have observed, so the notes work as beliefs to act on.

## What the judges see

The judges that write a person's inner state and relations (the work judge, the conversation
judge, the steward for sleepers) used to get the ten levels as bare keywords with one clause of
instruction. In a real run every one of 25 relation entries in 8 rounds was warm, whatever the
person's levels: the judge's own pleasant default decided. Now:

- Each judged person's entry has `outlook`, the same notes that person reads, as a list of
  strings (`manor.mechanics.people/outlook`, `with-outlook`), in place of `temperament`.
- `judges/relations.md`, `conversation.md`, `inner.md` and `steward-inner.md` say that the
  outlook is what the person believes about the world and how they read unclear signs, and to
  judge how they took what happened as someone who holds those beliefs, not as a neutral or
  kindly observer would. Two people in the same exchange can come away differently; civility is
  not by itself a reason for a warm feeling. Most conversations still change little, and an
  empty list is still a normal answer.
- `dev/judge_outlook_check.clj` replays logged conversation-judge requests of a real run with
  the new data and instructions and writes old and new verdicts side by side. Its first use
  (ten conversations on `anthropic-direct/claude-haiku-5-5`, $0.012) moved the feelings a little: a few
  mixed or cool ones ("mildly wary", "satisfied, guarded", "appreciative, wary of cost") where
  all were warm, and fewer inner-state changes; most stayed warm. The conversations themselves
  were civil and agreeable, having been played by agents under the old judging. Someone low in
  politeness and compassion and high in volatility was still "approving".
- The scene judge's and the steward's use of the outlook is covered by tests only, not yet by a
  real-model call.

## Evidence

Gitignored, and kept in the worktree the work was done in
(`~/development/git-worktrees/claude-manor/personality-aspects`), not in the main checkout:

- `runs/claudeworth-medium-20261117-193728`: the 8-round run (Haiku), judged the old way.
- `old-test-runs/roll-cast-personality-aspects-small` and `-medium`: the two rolls (deepseek
  flash, $0.012 and $0.021), with their seeds.
- `old-test-runs/judge-outlook-check/`: the replay's `comparison.md` and `responses.edn`.

## Tuning

`mcp-servers/people/temperament.edn`, or `spread` and `coherence` on a `generate_people`
request (`roll-cast!` takes `:spread` and `:coherence`):

| spread | low | medium | high |
|---|---|---|---|
| 0.5 | 16% | 68% | 16% |
| 1.0 (default) | 31% | 38% | 31% |
| 2.0 | 40% | 20% | 40% |

`coherence` 0.75 (default) correlates a trait's two aspects at about 0.56; 1 makes them equal,
0 independent. `threshold` (0.5) widens or narrows the medium band at a given spread.

## The notes

- **Three layers a note:** what the world is like, what pays off, and how to read ambiguous
  signals (the "When…" sentence). The last keeps a trait from fading when an agent sees evidence
  against its beliefs.
- **No trait names, no instructions.** Notes say what is true and what works, never "you are" or
  "you should".
- **Every pole has a reason.** Low poles describe a world where that behaviour makes sense, not a
  flaw.
- **Medium notes** counteract the base model's own leanings. All ten are used for now. The table
  says where they matter most, and which pole needs the strongest push; it is guidance for
  writing the notes, not for generation.

| Aspect | Typical LLM default | Medium note needed? | Pole needing the strongest push |
|---|---|---|---|
| Volatility | Very low | Yes | High |
| Withdrawal | Low–medium | Optional | High |
| Compassion | High | Yes | Low |
| Politeness | Very high | Yes | Low |
| Industriousness | High | Yes | Low |
| Orderliness | Medium–high | Optional | Low |
| Enthusiasm | High (eager, upbeat) | Yes | Low |
| Assertiveness | Low–medium (deferential) | Optional | High |
| Openness | Medium–high | Optional | Low |
| Intellect | High | Optional | Low |

## Open questions

- **Only two casts are re-rolled:** `claudeworth-small.edn` and `claudeworth-medium.edn`. In
  `claudeworth.edn`, `lodge.edn` and `palace.edn` the old five levels were copied onto both
  aspects of each trait (`:average` became `:medium`), so no one there has aspects that differ
  within a trait, and their personas were written from the old traits and faculties.
  `roll-cast!` gives them proper aspects and fresh prose (a paid call).
- **The notes say "agents" and "here" in a 1904 household.** They are the drafts as supplied.
  A setting pack can override any of them at `prompts/personality/<aspect>/<level>.md`.
- **Persona against notes.** The persona still states character outright ("you would rather be
  right than liked"), so the agent is still partly told who they are. Whether the polish should
  write less disposition, now that the notes carry it, wants a real run to judge.
- **Judges and the outlook.** Ten notes for each judged person lengthen a judge's request
  (about 700 tokens a person, uncached). Whether fewer would do (only the aspects that aren't
  medium, say) is untested.
- **Reputation** now samples only temperament readings and circumstances; a recommender hears
  "Politeness: low (deference, respect for rank and manners)". How many each relation knows was
  rescaled for ten readings.
- **Ten bullets cost about 700 tokens** of each agent's system message, cached.
- Dropping the optional medium notes, and per-pole strength, are untested.
- **Bringing faculties back**, for period-flavoured reputations in the 1904 setting: about a
  dozen map onto an aspect (Cautiousness to withdrawal, Veneration to politeness, Order to
  orderliness) and could be rolled around its score; the rest (senses, Number, Tune) are
  abilities and could be rolled freely. Simplest is to show them only in reputations, never to
  the agent or the polish, so they can't conflict with the notes. Not planned.

## What's next

1. A short capped real run with everything in place, to see whether feelings and behaviour
   diverge once agents act on cooler feelings and on the new preamble.
2. If relations still come out uniformly warm, have agents write their own: either asked after
   each conversation in their own prompt (one call a member; the work judge's relations need
   deciding too, and it reverses "judges, not agents, change private state"), or asked at their
   next turn like the goals review (no extra call, a turn late).
3. The same question for inner state (`mood`, `mind`), which the same judges set; it gets the
   outlook now too, and is the smaller concern.

Found on the way: `recommend` was often refused because the caller named themselves in `for`
(seven of eight calls in the run above, and in earlier runs on master). Its refusal now says
both ways out.
