# Scenario authoring guide

This is the complete contract between a scenario and the engine as it stands today: how to write a
scenario, and how every built mechanic behaves. It is split into topic files under
[`docs/reference/`](reference/); read the one that answers your question.

## Mental model

- The engine owns **all state**. The world is one map, and it is changed **only by applying
  events**. Your scenario provides:
  - functions that *propose* events (action effects, system ticks, spawn hooks)
  - reducers that say how each event changes the world (`manor.world/apply-event`)
  - descriptions of events as text (`manor.narrate/describe`)
  - a projection of what each agent can see (`:observe`)
- Agents (LLMs, humans, or the mock policy) only ever *call actions*. The engine decodes the
  arguments, checks `:valid?`, and applies the events returned by `:effect`.
- Narrative never feeds back into state. If something matters, it must be in an event and a
  reducer.
- Privacy is per event (`:visible-to`). Agents see only events visible to them plus their
  `:observe` view. The full world never enters an agent prompt.

## Topic files

- [`reference/scenario-map.md`](reference/scenario-map.md): the bundled examples, the shared household ruleset, file layout and loading, the scenario map's keys, `:scene`, `:init` and `:roles`.
- [`reference/actions-and-models.md`](reference/actions-and-models.md): scenario actions (kinds, `:effect`/`:run`, answers within the turn, turn modes, limits, replies, arguments, built-ins), adjudicators, decision models, judge models, one home per fact, tool descriptions.
- [`reference/events-views-and-bridges.md`](reference/events-views-and-bridges.md): events and reducers, visibility, perception, subjects, narration, `:observe`, `:reference` and request layout, `:systems`, bridges and MCP.
- [`reference/locations.md`](reference/locations.md): the map and walking, stopped walks, travel, last seen, finding people, custody and following, aspects of places, what lies between places.
- [`reference/items.md`](reference/items.md): items: fields, identity, events, actions, moving part of a thing, views, writing names and descriptions, descriptions that change, people's aspects, containers, reading and writing.
- [`reference/work-and-judges.md`](reference/work-and-judges.md): finding, work and the scene judge, the made review, immediate acts (`act-on`, `take-hold`), the tidy judge, the nightly steward.
- [`reference/people-state.md`](reference/people-state.md): inner state, relations and physical status.
- [`reference/world-files.md`](reference/world-files.md): EDN world files: keys, sub-file directories, hidden things, checks and loading.
- [`reference/people-and-settings.md`](reference/people-and-settings.md): people and traits, setting packs and prompt templates, people in a setting pack, a new setting (the palace), money and private accounts, paying people.
- [`reference/hiring-and-positions.md`](reference/hiring-and-positions.md): hiring (making people, reputations, first-arrival belongings, offers, arrivals, written characters), positions, forms of address, posts, changing posts, bedrooms and routines, situations.
- [`reference/shop-and-deliveries.md`](reference/shop-and-deliveries.md): selling from supplies, quotes and `buy`, the post, deliveries and couriers, order books, `send-up`.
- [`reference/visits-and-contacts.md`](reference/visits-and-contacts.md): visits (invite, the invitation judge, the tick, guests from elsewhere, `take-leave`) and sending for people through contacts.
- [`reference/works.md`](reference/works.md): work plans and orders: the record, the works judge, actions, away works and their return, `:after-job`, mock days.
- [`reference/time-weather-calendar.md`](reference/time-weather-calendar.md): game time, the outdoor weather and the in-world calendar.
- [`reference/turns-and-conversations.md`](reference/turns-and-conversations.md): occupation (sleep and long activities), hibernation, conversations, turn order, operator commands, pausing.
- [`reference/testing.md`](reference/testing.md): `:mock-policy`, stable test conditions, the checklist for a new scenario, common mistakes.
