# Testing a scenario

The mock policy, stable test conditions, the checklist for a new scenario and common mistakes. Part of the [scenario authoring guide](../scenario-authoring.md).

### `:mock-policy`

Lets the scenario run for free with `{:llm :mock}`. It's essential for testing.

```clojure
(fn [{:keys [world agent-id role step used]}]
  {:tool :dig :args {} :say "optional text"})   ; nil means pass
```

- `step` is the model-call index within this turn. `used` is the tool names already called this
  turn: after a call that doesn't end the turn, return a turn-ending action next. `say` and `whisper` are
  free and once per turn, so guard them with `(not (used "say"))` and pass afterwards.
- On the plain interface (`:interface :plain`), the character's own request has no tools and the
  mock answers it with fixed text; the interpreter's request reaches this policy instead, with
  `:interpreter? true`, the agent's id and role, `step` counting the interpreter's calls this
  turn and `used` the tools called so far, so a scripted day runs the same on either interface.
- The judge of work on items (`role :judge`) never reaches the policy: the engine sends it to the
  scenario's `:mock-judge`, or `manor.judging.scene/mock-judge` (see [Items](items.md#items-manorcoreitems)). Nor does the nightly steward
  (`role :steward`): it goes to `:mock-steward`, or `manor.judging.steward/mock-steward`.
- Internal adjudication calls (`role :adjudicator`) go to the task's registered `:mock`,
  not this policy (see [Adjudicators](actions-and-models.md#adjudicators)).
- Nor do speaking turns in a conversation (the context has `:conversation {:id :initiator
  :members :pass :final?}`): they go to the scenario's `:mock-conversation`, and when that is
  missing or returns nil, to `manor.core.conversation/mock-default` (the initiator ends it, the others
  stay silent). The conversation judge (`role :conversation-judge`) goes to
  `:mock-conversation-judge` (see [Inner state](people-state.md#inner-state-manorcoreinner)).
- Nor do answers to an asking (an action's `:react`; the context has `:asked {:by :action :mock}`): they go to
  the scenario's `:mock-asked`, and when that is missing or returns nil, to the asking's own
  `:mock` (`ask-along`: stay behind).
- Only choose valid actions. The scenario smoke test fails on forfeited turns.

## Stable test conditions

Keep mechanics tests independent of the bundled scenario's current cast, map and mock script.
Use a small test world or fixed test-owned fixtures, with explicit defaults and choreography.
For example, test-only `manor.scenarios.household` reuses Claudeworth's mechanics with
`test/fixtures/household.edn` and `household-day.edn`; do not sync those fixtures when adding
characters or changing the bundled world. Its fixed day leaves the maid out explicitly;
work/judge tests enable her explicitly. Engine and transcript mechanics tests use it too.

Select actors by identity, not position in a vector. Validation tests should start from valid
fixtures and check the intended diagnostic, not merely that some error occurred. Exact cast,
audience, balance and timing assertions belong in controlled fixtures. Assertions about all
current agents should enumerate the applicable agents rather than a historical cast list.

**Shipped worlds are free to change; fixtures are frozen.** Editing a world under
`resources/worlds/` (funds, names, the order of agents, prose, another room or person) should
need no test edits beyond that world's own mock day. Three rules keep it so:

1. **A mechanic's test stands on a fixture world** under `test/fixtures/`, never a shipped one,
   and may assert it literally. Reach for `household.edn` with `household-day.edn` (scenario
   `manor.scenarios.household`: the ruleset, an English house), `visits.edn` (visits, hiring,
   contacts, works, the post), `household-staff.edn` (through `:household` with `:world-file` and
   `:leave-out []`: a household with staff, an appointer, spare servants' rooms and tradesmen),
   `palace-pack.edn` with its day (`manor.scenarios.palace-pack`: a
   setting pack other than England's, no architect and no post office), `hamlet.edn` (a world file
   without the ruleset), `burglary.edn` (physical status) and `hidden.edn` (hidden places and
   things, `manor.scenarios.hidden`). Extend one of these, or add a small
   one, when a test needs something they lack; not one fixture per test. A setting pack's
   behaviour (money wording, name order, clock labels, which mechanics appear) is a mechanic.
2. **Every shipped scenario gets the same generic checks**, from `bundled` in
   `test/manor/scenarios_test.clj` with nothing to write: its whole mock day runs, with no
   forfeits, no judge, steward or adjudication failures, no unexpected pause, no `error:` or
   `rejected:` replies, and a replay equal to the live world.
3. **Anything more a test says about a shipped world is read from its world file or its mock
   day** and compared, never repeated as a literal: no counts of people, names, ids, starting
   amounts, balances, description or aspect wording, or positions in a vector
   (`test/manor/palace_court_test.clj` is the example). A shipped world's own mock day naming its
   ids is accepted: it sits beside the world and fails loudly.

`docs/investigations/test-coupling-audit.md` has what was measured and what was still coupled.

**Templates are free to change too.** A test never quotes a template's wording (a rules
section, a tool's doc, a judge's instructions, a reminder, a phrase under `custody/`): it
checks that the text is present or absent under its condition, by comparing with the template
rendered with the same parameters (`prompts/render`), and that the parameters are filled, by
looking for a value from the world or the test's own data. So rewording a template needs no
test edits.

**Examples in shared templates are setting-neutral.** A template under `resources/prompts/` is
sent to every setting, so its examples name no one and nothing that belongs to one setting: "the
cook", "a carpenter to mend a door", "a rare old vintage", not a butler, a joiner or a bottle of
port, and never a person's name. An example that must be of the setting comes from the pack
(`{{known-as-example}}`, `{{everyday-things}}`, a fragment such as `invitation-examples.md`).
`prompts-test/shared-templates-name-nobody-in-a-shipped-world` fails when a template contains
the name of anyone in a world file under `resources/worlds/`. The architect's templates
(`judges/plan-check.md`, `rules/sections/building.md`, `docs/architect/`) still speak of English
rooms: they are sent only where there is an architect's office.

## Checklist for a new scenario

A household world on the shared ruleset needs much less: a world file, a mock day and a few lines
of scenario (see "[A new setting: the palace as the example](people-and-settings.md#a-new-setting-the-palace-as-the-example)"). The steps below are for a scenario
with its own rules.

1. Copy `treasure.clj` to `src/manor/scenarios/<name>.clj` and rename the namespace and `:name`.
2. Define `:state` and (optionally) `:space` in `:init`, plus the starting agents.
3. Write role briefs that explain the rules and goals (functions of the world, if they would
   otherwise restate facts from it).
4. For each action: schema, `:valid?` with actionable reasons, `:effect` returning namespaced events
   with deliberate `:visible-to`.
5. A reducer for every event type that changes state, and a `describe` for every visible one.
6. `:observe` that shows only what the agent may know. Check it by eye with `(view "id")`.
7. A mock policy. Add the scenario to `test/manor/scenarios_test.clj` and run `clojure -M:test`.
8. Run offline at the REPL: `(start! :<name> {:llm :mock :offline? true :test? true}) (step! 5) (feed)`.
   Check `(feed 40 "some-agent")` shows nothing it shouldn't. (`:test? true` keeps experiments
   under `test-runs/`; clean up manually after stopping active runs and preserving paid evidence.)
9. Try real models cheaply and briefly: `(start! :<name> {:max-cost 0.20 :max-rounds 10 :test? true})`
   (a few rounds expose most problems; see "Real runs are short by default" in `AGENTS.md`). To
   check something late in the day, start near it with `:start` (see [Time](time-weather-calendar.md#time-manorclock)) instead of playing up
   to it. Then read
   `transcript.md` in the run directory (written whenever the run pauses or stops), which shows each
   model call with the character's private thoughts when the model returned any (`thoughts:` lines),
   the llm log (`zstdcat test-runs/<id>/llm/*.zst`), or the agent pages in the panel. Look for rejections, forfeits, and confused tool calls, and fix
   docs, briefs and reasons accordingly.

## Common mistakes

- Forgetting `:visible-to`. The event is then hidden from agents (`:operator`), so nobody learns what
  happened.
- Putting randomness or the clock in a reducer: replay diverges.
- Returning functions or Java objects in event `:data`: the log can't be written or read back.
- Tool names with namespaces (`:my/dig`): only the name part is used, so names can collide.
- Hiding a tool with `:available?` when a `:valid?` reason would teach the model where to go.
- Long `:observe` maps: they are sent, at the full input price, on every model call. Move what
  rarely changes to `:reference`, where the provider's cache makes it cheap.
- Something that changes often in a `:brief` function or `:reference`: everything after it is read
  at the full price again.
- `:on-result` events for act bridges without `:actor`.
- Letting the model choose a session or account id for an MCP tool instead of setting it in
  `:bridge-args`.
