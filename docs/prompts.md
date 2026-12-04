# Prompts: the catalogue

Every prompt template under `resources/prompts/`: what it's for, who renders it, and what it's
filled with. Keep this file current: when you add, rename, split or remove a template, change its
row here in the same commit. The model-facing text that is still in code is listed at the end;
`docs/prompt-extraction-design.md` is the plan for it.

## How templates work

- A template is markdown text with `{{key}}` placeholders (dotted paths like
  `{{money.base-name}}` reach into maps). No conditionals or loops: code chooses which templates
  and fragments to render and join. A placeholder with no value throws. A file's one final newline
  isn't part of the template. See `manor.prompts` and `docs/archived/settings-design.md` 3.3.
- `(prompts/render world "path.md" params)` looks in the run's setting pack first
  (`resources/settings/<id>/prompts/path.md`), then in `resources/prompts/path.md`. The setting
  pack's parameters from `setting.edn` (`{{home}}`, `{{era}}`, `{{household-name}}`,
  `{{everyday-things}}`, `{{money...}}` and the rest; see `docs/scenario-authoring.md`, "Setting
  packs and prompt templates") are always available. Explicit `params` win.
- **Audiences** (docs/plain-interface-design.md, section 6): a template is rendered for one of
  `:tools` (an agent acting with tool calls: the default), `:plain` (an agent on `:interface
  :plain`, saying what they do) or `:interpreter` (the model that makes a `:plain` agent's
  calls). `(prompts/for-audience world :plain)` marks the world rendering reads; then
  `(prompts/render world "agent/preamble.md" ...)` looks under the audience's directory first
  (`plain/agent/preamble.md`), then at the path itself, each in the setting pack and then in
  `resources/prompts/`. So a variant is written by putting a file of the same path under
  `plain/` or `interpreter/` (in the shared templates or a pack); with none, the audience reads
  what `:tools` reads. An audience's shared variant wins over a pack's override of the present
  path; a pack that wants its own variant writes it under the audience's directory too. So when a
  shared variant is added for a path a bundled pack overrides (its `money.md`, say), the pack
  needs its own variant as well, or that audience reads the generic text; `settings-test`'s
  `pack-overrides-have-audience-variants-where-shared-ones-exist` checks this.
  `(prompts/template-for world path)` says which file was found. `manor.engine.seat` renders a
  `:plain` agent's request and reminders for `:plain`; `manor.engine.plain` renders the
  interpreter's preamble, its rules (`ruleset.rules/rules`) and its tool descriptions for
  `:interpreter`. The rules sections and tool descriptions have no variants yet (phase 4).
- An action's `:doc` (and its `:hint`) may be a string or a function of the world;
  `(prompts/doc "docs/x.md" params)` makes one.
- **Fragments** are templates rendered into another template's parameter. They are listed with
  their parent. Mind the whitespace a fragment starts or ends with: several begin with ", " and
  `writers/appearance.md` ends with a space before its newline, which an editor that strips
  trailing spaces would remove.
- **Checking a change:** `dev/prompt_capture.clj` records every request of four mock days, plus
  prompts that a mock day doesn't build (judges, writers, the GM, reminders, every tool), under
  `prompt-baseline/<label>/`. Capture `before`, make the change, capture `after`, and
  `diff -r prompt-baseline/before prompt-baseline/after`. A move with no change in wording must
  diff empty.

Parameters below are the ones code passes. The setting's parameters are noted only where a
template uses them.

## Agents: framing and turn mechanics (`agent/`)

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `agent/preamble.md` | The start of every agent's system message, turns and conversations alike (so they share the prompt cache) | `prompt/agent-preamble` | |
| `agent/turn-closing.md` | The end of a turn request: how to act, and to act now | `prompt/turn-closing` | `journal-entry`, `goals-review` (each request, or empty) |
| `agent/goals-review.md` | Asks for a review of the agent's goals with `set-goals`, every `:goals-every` rounds; goes into the turn closing | `goals/review-request` | `goals-max` |
| `agent/journal-entry.md` | Asks for a journal entry with `journal`, once a journal time (`:journal-at`) has passed since their last; goes into the turn closing | `journal/entry-request` | `lines-max`, `since` (when their last entry was, or when they arrived) |
| `agent/reminder-early.md` | Reminder after two calls without a turn-ending action | `engine.turn/turn-reminder` | `actions` (an or-list), `wait` (`" "` + `reminder-pass.md`, or `""`) |
| `agent/reminder-last.md` | Reminder before the last call of a turn | ″ | ″ |
| `agent/reminder-work.md` | Fragment added to the early reminder, one per work the agent has accepted and isn't at yet (only then) | `works/early-reminder` (the scenario's `:early-reminder`) | `id`, `where` (the place's name and id) |
| `agent/reminder-work-away.md` | The same, for an accepted work done away: its next step (for an alter, take hold of the thing with take-hold unless they have it; then take-leave with a return time on or after a date) | `works/early-reminder` | `id`, `next` (`works/away-next`) |
| `agent/reminder-pass.md` | Fragment: `pass` is a fine way to wait (only when `pass` is offered) | ″ | |
| `agent/reminder-speaking-last.md` | Reminder before the last call of a speaking turn | `engine.talk/speaking-reminder` | `actions` |
| `agent/asked-along.md` | The closing of the request of someone asked along (`ask-along`): who asks, that it isn't their turn, the two answers. Read by `:tools` and `:plain` agents alike, as speaking turns are | `custody/asking` | `asker`, `them`, `they-go`, `busy`, `words` |
| `agent/stopped-someone.md` | The closing of the request of someone who has just stopped a walker (`walk`'s reaction; docs/traversal-design.md, section 12): whom they stopped and how, that it isn't their turn, and the two answers (`let-pass`; `stop-them`, which sets aside what they are doing and gives them their usual tools), worded neutrally: keeping someone may be to do them a service as well as to turn them away. Read by `:tools` and `:plain` agents alike | `traversal/reaction-closing` | `walker`, `walk`, `place`, `activity`, `name`, `words` |
| `agent/stopped-someone-words.md` | Its optional sentence: that an answer takes a few words (someone who can speak) | ″ | `walker` |
| `agent/asked-along-words.md`, `asked-along-busy.md` | Its optional sentences: that an answer takes a few words (someone who can speak), and that a busy person stops their work if they come | ″ | `activity`, `asker` (busy) |
| `agent/nudge-length.md` | Reply to a response cut off by `:max-tokens` with no tool call | `engine.turn/nudge` | |
| `agent/nudge-no-tool.md` | Reply to a response with no tool call | ″ | |

## The plain interface (`plain/`, `interpreter/`)

For agents on `:interface :plain` (`manor.engine.plain`, docs/plain-interface-design.md).
`plain/agent/...` and `interpreter/agent/...` are audience variants of the `agent/` templates
above, found by the lookup (they're rendered by the same code, under the same path); a template
of `agent/` with no variant here (`nudge-no-tool.md`, which `:plain` never uses, and
`reminder-speaking-last.md`, since conversation lines stay on tools) is read as it is. The rest
are the plain interface's own, addressed directly.

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `plain/agent/preamble.md` | `agent/preamble.md` for `:plain`: they act by saying what they do, one action a message or a few steps in order that lead to one thing (branch `interpreter-chain`), then are told what came of it | `prompt/agent-preamble` | |
| `plain/agent/turn-closing.md` | `agent/turn-closing.md` for `:plain`: say what you do, one action a message or a few steps leading to one thing, done in order until one can't be done, needs what only an earlier one shows, or ends the turn (branch `interpreter-chain`); name what you mean instead of pointing back at what was said | `prompt/turn-closing` | `journal-entry`, `goals-review` |
| `plain/agent/journal-entry.md` | `agent/journal-entry.md` for `:plain`: the first message of the turn is only the journal lines; then they're asked what they do | `journal/entry-request` | `lines-max`, `since` |
| `plain/agent/goals-review.md` | `agent/goals-review.md` for `:plain`: say which goals you keep (word for word) and add, in a message of its own after any journal entry; then they're asked what they do | `goals/review-request` | `goals-max` |
| `plain/agent/reminder-early.md` | `agent/reminder-early.md` for `:plain`: say the one thing you do with your turn | `engine.turn/turn-reminder` | `actions` (unused: tool names), `wait` |
| `plain/agent/reminder-last.md` | `agent/reminder-last.md` for `:plain` | ″ | ″ |
| `plain/agent/reminder-pass.md` | `agent/reminder-pass.md` for `:plain`: waiting is fine | ″ | |
| `plain/agent/reminder-work.md` | `agent/reminder-work.md` for `:plain`: go there, then describe the work | `works/early-reminder` | `id`, `where` |
| `plain/agent/reminder-work-away.md` | `agent/reminder-work-away.md` for `:plain` (its `next`, written in code, still names tools) | ″ | `id`, `next` |
| `plain/agent/nudge-length.md` | An empty answer cut off by `:max-tokens` (`:plain` has no no-tool nudge: text is always an answer) | `plain/character-feedback` | |
| `plain/rules/...` | The rules ("How things work") for `:plain`: every file under `rules/` copied unchanged as a starting point for the rewrite (phase 4), so they still name tools until rewritten. A file deleted here falls back to its `rules/` original | `ruleset.rules/rules` and the mechanics' rules functions | as the originals |
| `plain/agent/preamble-chain.md`, `plain/agent/turn-closing-chain.md` | The plain preamble and closing with `:plain-calls :chain` (experimental): a message may be one action or a few steps in order that lead to one thing. Chosen by `prompt/for-calls-mode` from the world's mark (`prompt/with-calls-mode`, set by the seat); keep them in step with the two they vary | `prompt/agent-preamble`, `prompt/turn-closing` | as those |
| `plain/feedback-action.md` | What the character is told after a message: the one action made, with its arguments and the engine's reply | `plain/feedback` | `action` |
| `plain/rest-not-done.md` | After the action, when the interpreter's response held more calls (under `:first` it marks the rest of the message with further calls, `interpreter/several-things.md`): only that first thing was done, the rest wasn't, say the next part now on its own | ″ | |
| `plain/feedback-chain.md` | With `:plain-calls :chain` (experimental), after a message whose response had several calls carried out: each action with its arguments and reply, in order | `plain/feedback` | `actions` |
| `plain/chain-rest-not-done.md` | With `:plain-calls :chain`: the rest wasn't done, because it came after a step that was refused or ended the turn, or needed what they've only now been told; say it again if still wanted | ″ | |
| `plain/feedback-note.md` | The interpreter's own text (a question, or why it can't be done), only from a response with no call | ″ | `text` |
| `plain/what-next.md` | Ends the feedback while the turn goes on: what do you do next (left out when a turn reminder is added, which asks it already) | `plain/character-feedback` | |
| `plain/nothing-done.md` | Nothing was made of the message, or it was empty | `plain/feedback`, `plain/character-feedback` | |
| `interpreter/agent/preamble.md` | The interpreter's system message, before the rules (the scenario's `:rules`, rendered for `:interpreter`): what it is for, word for word, ask when unsure, only one thing done per message (several-things says how), nothing added, nothing more after the calls, a refusal goes back | `plain/system-message` | |
| `interpreter/guide.md` | The interpreter's guide to reading what a character says, after its preamble: sorting a message into kinds (colour and plans, speech, going somewhere, handling a thing (with `amount`, in their own words, for part of a thing or of what a container holds), spending time, waiting, reading and writing (`write`'s `text` only words they gave), the rest) and what each means for the call. A first draft | `plain/system-message` | |
| `interpreter/several-things.md` | What the interpreter does when a message holds more than one thing to do (now: the first only): the first thing is the one that must happen first in the world (getting there before acting there); one call for it, then one call with empty arguments for each further thing said to be done now, which are never carried out and only mark the rest as not done (plans get none); calls once not done aren't the character's words. Apart from the guide so that it can be changed and tested alone | ″ | |
| `interpreter/several-things-chain.md` | The same place in the system message with `:plain-calls :chain` (experimental): a chain, every call in the one response in the order the steps happen (it isn't called again after results); only steps they said they do now, none added; stop before a step that needs what they didn't give, what only an earlier step will show, or a condition only they can judge; a condition the engine checks is just called; at most one turn-ending action, last; nothing after a conversation; a once-a-turn tool at most once | ″ | |
| `interpreter/context.md` | The interpreter's first user message of a turn: calendar, recent events, journal and goals (when due), the view (without their inner state: `plain/interpreter-view`; their view of others sits outside `agent-view` and is never sent to the interpreter), the character's words | `plain/first-message` | `name`, `calendar`, `recent`, `journal`, `goals`, `view`, `text` |
| `interpreter/journal.md` | Fragment: an entry is due, the first message of the turn and one of its own; their journal lines go into `journal` word for word | `plain/journal-text` | `name` |
| `interpreter/goals.md` | Fragment: the current goals, to copy those kept word for word into `set-goals`, when a review is due (a message of its own, after any journal entry) | `plain/goals-text` | `name`, `goals` |
| `interpreter/next.md` | A later message of the turn: the view if it changed, then the character's words | `plain/next-message` | `name`, `view`, `text` |
| `interpreter/view-changed.md` | Fragment: the fresh view | ″ | `name`, `view` |

## The rules prompt (`rules/`)

The household ruleset's "How things work" section of each role brief (`ruleset.rules/rules`), and
the rules of individual mechanics that it joins in.

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `rules/how-things-work.md` | The section around the parts below | `ruleset.rules/rules` | `sections` (joined by a blank line) |
| `rules/sections/turns.md` | Turns, time, queries (moving part of a thing with `amount` and reading something with no words written on it among them) | ″ | `turn`, `max-queries`, `counted` (`turns-counted-architect.md` or `turns-counted.md`) |
| `rules/sections/getting-about.md` | `walk` (and that someone on the way may stop it, the reply saying where and by whom; that something on the way, a locked door or barred gate, may stop it too, leaving them in the place before it; and what `between` under `here` lists), `travel` (one stage a call, which may be stopped as a walk may; travel again from where you arrive), `call`, following, asking someone along (`ask-along`), and taking people along (`take-hold`, `taken`, `in-your-charge`) | ″ | |
| `rules/sections/sleep.md` | Sleep and being busy | ″ | setting, `lodging` (`sleep-lodging.md` where the world has lodging, else empty) |
| `rules/sections/sleep-lodging.md` | Anyone without a bed may sleep at the world's lodging | ″ | `lodgings` ("Crown's back chamber (crown-chamber)") |
| `rules/sections/speaking.md` | `say`, `whisper`, `converse` | ″ | `speech-limit`, `max-others`, `passes` |
| `rules/sections/work.md` | `spend-time`, and that someone spending time in a place may stop people leaving, passing through or coming into it, so keeping or watching a place is spending time doing so there (docs/traversal-design.md) | ″ | `max-work-hours` |
| `rules/sections/things.md` | Items and `find` (find, take, then give to hand something over; with `amount`, part of a thing or of what a container holds); writing never shown: `read` and `write`, and what's read isn't kept; `between` (`rules/sections/things-between.md` in a world with between records, else empty), `hidden` (`rules/sections/things-hidden.md` for someone who knows of a hidden thing, else empty) | ″ | (its `find-for-sale` fragments, a refusal at places of trade, went in docs/archived/find-redesign-design.md) |
| `rules/sections/things-between.md` | One sentence, in a world with between records only: what lies between your place and another is under `here`'s `between` and changes as the room does, by what you do to it from either side, described in `doing` with no need to name it; its `plain/` variant says the same without tool names | `ruleset.rules/rules`, as `things.md`'s `between` | |
| `rules/sections/things-hidden.md` | Only in the rules of someone who knows of a hidden thing (`knowledge/known-hidden` on their projection, docs/hidden-knowledge-design.md): a place or thing marked `hidden: true` in their view is one not everyone knows of, and how others come to know of it (being there, holding it, finding it, being told plainly what and where it is: docs/knowledge-jev-design.md), so that telling it clearly gives it away, and that going into a hidden place or using or putting down a hidden thing in front of someone who doesn't know of it can too (Phase 2c). Whoever knows of none is told nothing of hidden things, so their rules are those of a world without them. In a world with hidden things the interpreter's system message, which holds the rules, then differs between knowers and the rest and no longer caches across all agents. Its `plain/` variant is the same text (the mark is a view field, named the same for every audience) | `ruleset.rules/rules`, as `things.md`'s `hidden` | |
| `rules/sections/works.md` | Things marked `fixed`: moving one yourself with `take-hold`, `walk` and `put-down` (`heavy` under `carrying`), and someone else the same way: moving a thing is not a work; built-in things put in or taken away only by works (`plan-work`, `order-work`, `do-work`); open works of the home shown to all and given by anyone, one open work per thing; the kinds in a sentence (install, fabricate, alter, remove); an alter done away taken with `take-hold` at `take-leave`; `spend-time` makes only passing changes; on a line, `plan-work` then `order-work` before speaking | ″ | |
| `rules/sections/people.md` | Aspects of people, inner state, `Your view of others` (under `Your records`), the body | ″ | `physical` (`rules/physical.md`) |
| `rules/sections/shopping.md` | Money and shopping: goods sold from an open shop (by its keeper when they're there) or from a thing with `for-sale`, quoted by whoever sells (never the buyer), bought with `buy` while the seller is here; a thing's sale paid to the seller | ″ | `paid` (`shopping-paid[-commissions].md`), `spending-tools` (`shopping-spending-tools[-commissions].md`), `money` (the pack's `money.md`), `order-book` (`shopping-order-book.md` where the world has shops, else empty) |
| `rules/sections/post.md` | The post: `give` to the counter, `dispatch` sends it off for good; posting brings nobody. Only with a post office and a position that dispatches | `post/rules` | none |
| `rules/sections/paying.md` | Paying people: only `pay` moves money between people; agreed wages and prices are paid only with it; what pays for itself and needs no `pay`; `pay` makes no goods (sold goods are bought with `buy`; an existing thing may be given and paid for) | ″ | (`household-name`, from the pack) |
| `rules/sections/shopping-order-book.md` | The order books: what `household.orders` and `shop-orders` show | `ruleset.rules/order-book` | |
| `rules/sections/building.md` | Building, only with an architect | ″ | `sizes`, `fee-percent` |
| `rules/sections/posts.md` | A post already held changes only by appointment (newcomers sent for are taken on with `engage`), and whom to ask; only when some position in the run has `:appoints` | ″ | |
| `rules/sections/sending-for.md` | Finding people and sending for them: `recommend` with `wanted`, `send-for`, settling it at arrival (`engage`, `order-work`, `spend-time` paid with `pay`), goods someone brought sold with `quote-goods`, papers and belongings (a seller's goods in what they can sell from), leaving | `contacts/rules` | `lead-hours` |
| `rules/sections/invitations.md` | Invitations, only with visits | ″ | `visits` (`rules/visits.md`) |
| `rules/physical.md` | Physical status: hindered faculties, impediments | `physical/rules` | |
| `rules/visits.md` | How invitations and guests work | `visits/rules` | `post` (`rules/visits-post.md` or `""`), `calendar` (`rules/visits-calendar.md` or `""`) |

## Tool descriptions (`docs/`)

The `:doc` of each action: the tool description a model reads. `actions/->tool` appends a hint
for the action's kind and its per-turn limit (`docs/hints/`).

| Template | Tool | Defined in | Parameters |
|---|---|---|---|
| `docs/hints/final.md`, `free.md`, `query.md`, `act.md`, `converse.md` | The hint for each action kind | `actions/->tool` | |
| `docs/hints/once-per-turn.md`, `times-per-turn.md` | The per-turn limit | ″ | `n` |
| `docs/hints/speaking-turn.md` | The hint of the speaking-turn tools | `conversation` | |
| `docs/hints/ask.md` | The hint of the `:ask` kind (`ask-along`): free, answered before it returns | `actions/->tool` | |
| `docs/hints/answer.md` | The hint of the answer tools of an `:ask` action (`come-along`, `stay-behind`) | `custody/answer-actions` | |
| `docs/hints/invite.md` | `invite`'s own hint (free, or a query with `person`) | `visits` | |
| `docs/hints/read.md` | `read`'s own hint (free, or a query for a thing nobody has written words on) | `judging.read/read-action` | |
| `docs/builtins/carry-on.md`, `pass.md`, `note.md`, `say.md`, `whisper.md`, `pray.md` | Every scenario's agent actions | `builtins/agent-actions` | `note-limit` (note), `speech-limit` (say, whisper) |
| `docs/builtins/set-goals.md` | The `set-goals` action | `goals/actions` | `goals-max`, `goal-limit` |
| `docs/builtins/journal.md` | The `journal` action | `journal/actions` | `lines-max`, `line-length` |
| `docs/gm/spawn-agent.md`, `retire-agent.md`, `announce.md`, `ask-human.md`, `done.md` | The GM's actions | `builtins/gm-actions` | |
| `docs/gm/add-location.md`, `open-route.md`, `close-route.md` | The GM's map actions | `space/actions` | |
| `docs/gm/add-calendar-entry.md`, `update-calendar-entry.md`, `cancel-calendar-entry.md` | The GM's calendar actions | `calendar/actions` | |
| `docs/gm/review-place.md` | The GM's `review-place`: ask for a place's description to be reviewed | `items.place-review/action` | |
| `docs/space/move.md` | `move` (scenarios without the ruleset's `walk`/`travel`) | `space/actions` | |
| `docs/pass.md`, `walk.md`, `travel.md`, `sleep.md`, `rouse.md`, `call.md` | The household ruleset's actions (its `pass` replaces the builtin); `walk.md` says someone or something on the way may stop the walk, the reply then saying first where and by whom or what (stopped by a thing, they stay in the place before it); `travel.md` that one call goes one stage (a journey and the walking around it), that a long way is travelled again from where they arrive, and that it may be stopped as a walk may | `ruleset.actions` | `max-sleep-hours` (sleep), `max-call` (call) |
| `docs/following/follow.md`, `follow-stop.md` | Following | `custody/actions` | |
| `docs/following/ask-along.md` | `ask-along`: asking people here to come along, answered at once | `custody/actions` | `max-asked` |
| `docs/following/come-along.md`, `stay-behind.md` | The two answers to `ask-along`, offered only to someone asked | `custody/answer-actions` | `asker` |
| `docs/conversation/converse.md` | Starting a conversation | `conversation/converse` | `max-others`, `passes`, `line-limit` |
| `docs/conversation/reply.md`, `end-conversation.md`, `stay-silent.md`, `leave.md` | The speaking-turn tools | `conversation/speaking-actions` | `line-limit` (reply) |
| `docs/items/spend-time.md` | `spend-time` and its old alias `work-on` | `items.actions/timed-activity` | `alias` (`work-on-alias.md` + `" "`, or `""`), `on`, `act-on` (`spend-time-act-on.md` + `" "`, or `""`), `advised-doing`, `max-work-hours`, `max-work-items` |
| `docs/items/act-on.md` | Doing something to people at once (breaking free of someone, pulling someone away from another, pointing to `take-hold` to take someone along) | `items.actions/act-on` | `max-act-on`, `max-act-with`, `advised-doing` |
| `docs/items/take-hold.md` | Taking people into your charge (custody), or taking hold of a fixed thing to move it, judged at once like `act-on` | `items.actions/take-hold` | `max-act-on`, `max-act-with`, `advised-doing` |
| `docs/items/put-down.md` | Putting a thing down, or letting go of a person in your charge or setting down something heavy (judged); `docs/items/portion/amount.md` is appended | `items.actions/put-down` | `advised-doing` |
| `docs/hints/put-down.md` | `put-down`'s own hint (free for a thing, a query with `amount`, turn-ending for a person or something heavy) | `items.actions/put-down` | |
| `docs/hints/amount.md` | The hint of `give`, `take`, `put-in` and `dispatch`: free, a query with `amount` | `items.portion/divisible` | |
| `docs/items/portion/amount.md`, `amount-container.md` | Appended to the docs of `give`, `take`, `put-in`, `put-down` and `dispatch`: `amount`, to move only part of a thing (and for `give`, `take` and `put-in`, with a container as `item`, part of what it holds or its stock) | `items.portion/amount-doc` | |
| `docs/items/portion/moved.md`, `left.md`, `drawn.md`, `whole.md` | The reply to a move with `amount`: the part's amount and id and where it is now (who has it, what it's in, lying here, sent off), then what is left (still under the old id) and where, or the container whose stock it came from; or that all of it was moved, and where. Said once, of this move. An action's own reply (dispatch's) follows | `items.portion/divisible` | moved: `id`, `amount`, `where`, `left`; left: `id`, `amount`, `where`; drawn: `container`; whole: `id`, `where` |
| `docs/items/portion/refused.md`, `changed.md`, `problem.md` | The reply when nothing was moved: the judge's reason, the thing changed while it was being divided, or a check that failed afterwards | `items.portion/divisible` | refused, problem: `reason`; changed: `thing` |
| `docs/items/read.md`, `write.md` | Reading what's written on a thing (not kept: act or `note` now); writing `text` on a thing or a fresh sheet, after what's there, with an optional `name` | `judging.read` | `write`: `max-text`, `max-name` |
| `docs/items/find.md`, `look.md`, `take.md`, `open.md`, `put-in.md`, `give.md` | The item actions (`find` says where a thing is here and never moves it); `take`, `put-in` and `give` get `docs/items/portion/amount.md` and `amount-container.md` appended | `items.actions/actions` | |
| `docs/find-person.md` | `find-person` | `find-person` | `max-who` |
| `docs/hiring/engage.md`, `accept-place.md`, `decline-place.md`, `send-away.md`, `take-leave.md` | Contacts' place tools (and `take-leave`, visits', shared by guests, people sent for and the dismissed) | `contacts`, `visits` | `take-leave`: `max-return-days`, `example-date` |
| `docs/hiring/return-time-format.md` | Fragment: the date format for returns | `arrivals` | `example-date` |
| `docs/hiring/spend-time-contact.md` | Appended to `spend-time`: `contact`, to write the character of someone recommended | `hiring/reference-activity` | |
| `docs/visits/invite.md`, `schedule-visit.md`, `cancel-visit.md` | Invitations; the GM's visits | `visits` | `invite`: `max-person`, `example-date`, `post` (`docs/visits/post.md` or `""`) |
| `docs/visits/time-format.md` | Fragment: the date format for visits | `visits` | `example-date` |
| `docs/contacts/recommend.md` | `recommend {wanted for}` | `contacts` | `max-wanted` |
| `docs/contacts/send-for.md` | `send-for {id about?}` for a contact | `contacts` | `lead-hours` |
| `docs/works/plan-work.md` | `plan-work`: planning a work (install with or without a target, fabricate, alter, remove; moving a thing is take-hold and walk, not a work) | `works` | `max-open-plans` |
| `docs/works/order-work.md` | `order-work`: offering a plan to someone here, or taking it on oneself, at a price, paid from the household or one's own purse | `works` | `money-example` (`money/example`: a price in the setting's money) |
| `docs/works/revise-work.md` | `revise-work`: asking another price for a work on offer (haggling) | `works` | `money-example` (`money/example`: a price in the setting's money) |
| `docs/works/accept-work.md` | `accept-work`: accepting the price the other side set; pays it, labour to the worker | `works` | |
| `docs/post/dispatch.md`, `fate.md`, `reply.md` | `dispatch {item to amount?}`: the postmistress sends off something handed in (with `amount`, part of it: `docs/items/portion/amount.md` is appended and `docs/hints/amount.md` is its hint); the fate in `:items-gone` and the narration ("in the post to …"); what she's told | `post` | dispatch: `max-to`, `post-example` (pack); fate and reply: `to` |
| `docs/money/pay.md` | `pay {to amount for from?}`: handing money to someone, here or not; buys and makes nothing (sold goods with `buy`; an existing thing with `give` and `pay`); what pays for itself | `payments` | `money-example`, `max-for` |
| `docs/works/decline-work.md` | `decline-work`: refusing a work offered | `works` | |
| `docs/works/cancel-work.md` | `cancel-work`: dropping a plan not yet accepted | `works` | |
| `docs/works/do-work.md` | `do-work`: doing an accepted work's current stage as a timed job, resumable, where the work is (a targeted install's place, not where its thing lies); a work done away needs none (an alter's thing taken with `take-hold`, then `take-leave`) | `works` | |
| `docs/appointments/appoint.md`, `dismiss.md`, `assign-bedroom.md` | Changing posts and beds, for positions with `:appoints` | `appointments/actions` | |
| `docs/gm/change-post.md` | The GM's `change-post` | `appointments/actions` | |
| `docs/shop/quote-goods.md`, `buy.md`, `send-up.md` | Selling: `quote-goods` by anyone with something to sell from here (an open shop, a thing with `for-sale`), never by the buyer, who asks the seller and then uses `buy` while the seller is here; `send-up` for a shop's keeper | `shop` | `max-lines`; send-up also `send-up-max-hours` |
| `docs/architect/consult-references.md`, `price-list.md`, `draw-plans.md`, `show-plans.md`, `commission.md` | The architect, only with an office | `building` | setting money names |

## Judges, the steward and adjudicators (`judges/`)

The system messages of the narrow, checked model calls, and the descriptions of the one tool each
must call.

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `judges/activity-check.md` | Small pre-start activity admission check: refuses only a main activity that leaves the place (travel, errands, moving things elsewhere, following, tours) or that is only paying money (pointing to `pay`; moving a fixed thing points to `take-hold` and walking), or one whose main material or object is plainly not in the room and not what such a place has to hand (the reason saying what is missing and to bring it here, never where it is), without predicting work results. Its user message is `doing` and the room as the actor could see it (`activity-check/room`): `place` (id, name, desc, detail, aspects), `loose` things, `containers` with their aspects and all they hold, closed ones too, `carrying`, and the other `people` by name; nothing of other rooms | `items.activity-check/request` | |
| `judges/tools/check-activity.md` | Admission verdict: allowed, or rejected with a correction | ″ | |
| `judges/post-check.md` | The post check: admits `appoint` and `dismiss` unless absurd in the setting | `appointments.post-check/request` | setting (`era`) |
| `judges/tools/check-post.md` | The post check's verdict: allowed, or refused with a reason for the appointer | ″ | |
| `judges/plan-check.md` | The plan check: admits a `draw-plans` scheme unless a room can't be built as described (one entry describing several rooms, a change to standing rooms, a door between floors with no stair); engine-marked cross-floor doors, permissive otherwise; only `allowed` and a refusal `reason` in the answer | `building.plan-check/request` | setting (`era`) |
| `judges/scene.md` | The scene judge: activity types (work over an interval, an immediate act), scene evidence (a shop's `store_profile` on the place, its goods there untracked like a container's stock, for its keeper's work; including how what the worker carries bears on the work, the `containers` and all they hold, closed ones too, to be used where the work would go to them, a container holding its contents and what its `stock` says and nothing else, food, fuel and anything valuable or perishable to hand only if tracked or in a stock, and that what isn't in the scene is out of scope, not proved absent), item representations and effects (a thing marked `written` is never kept as an aspect, only left or destroyed; at most `max-aspects` aspects a thing, not counting `amount`; `stock` and `lacking` for containers only; absorbing gives the container's `stock` and weighs whether anyone would want that particular thing first; a container with stock goes only with it cleared) (with `redescribed`, a fixed description made plainly false, and the naming rule for `made`), people, and summary consistency; no effects for travel-dependent timed activities | `items.judge/judge-instructions` | `between` (`judges/scene-between.md` in a world with between records, else empty), `advised-aspect`, `max-aspects`, `max-made`, `max-impediments`, `max-summary` |
| `judges/scene-between.md` | The scene judge, in a world with between records only: the `between` on its `place` (a door, a gate, a window between the place and another, `to`), seen from both places; its `desc` doesn't change, its aspects change as the place's do, through `changes` with its id | `items.judge/judge-instructions`, as `scene.md`'s `between` | |
| `judges/scene-weather.md` | The scene judge, in a world with weather only: the weather outside now, under `# The activity` after `- Time:` | `weather/lines` (from `items.judge/judge-request`) | `weather` (`weather/line`) |
| `judges/scene-weather-lately.md` | The scene judge: the recent weather after `scene-weather.md`, when `[:state :weather :lately]` holds it | ″ | `lately` |
| `judges/weather-summary.md` | The recent weather's writer, once a game day in a world with weather (docs/weather-design.md, 6a): the weather of the last days only, never what it did to anything; the user message is the seven-day digest as JSON (in code, `weather/summary-request`) | `weather/summary-request` (from `judges/ask-weather-summary`) | `units` (`weather/summary-units`: the pack's `weather.edn` `:summary :units`, filled with its units' names), `max-summary` |
| `judges/tools/weather-summary.md` | Its `summarise_weather` tool | ″ | |
| `judges/scene-uncovered.md` | The scene judge's line after `- Doing:` when the worker has just come on hidden things they didn't know of: names them as found while doing this, and in the scene like anything else (the scene, `between`, people's custody, `:recent` and the `moved` check are all built on the worker's projection, `manor.knowledge/world-for`) | `items.judge/judge-request`, when the work map's `:uncovered` is non-empty (set by `engine.work/job-result` and `engine.resolve/resolve-judged!` from `engine.judges/ask-uncovered`) | `things` (the names, comma-separated) |
| `judges/scene-work.md` | The scene judge on a work's job: weigh the worker's fitness (position or trade against the plan's `who`) with the luck, the outcomes, `work.item` for any flawed work (an alter's the whole thing as it now is; a name only for a new thing, no renames), `work.place-aspects` and optionally `work.place-desc`/`work.place-detail` for a flawed alter of the place (never the same aspects through `changes`), the work happening only through `work` (never `made`, `gone`, `absorbed` or `moved` for it), side effects in the ordinary fields | `works/work-brief` (the scenario's `:items :work-brief`, joined by `items.judge/judge-request`) | |
| `judges/brief.md` | The scene judge's "## The setting": the household's brief | `ruleset.rules/judge-brief` | `setting`, `mechanics` (`brief-architect.md`, `brief-deliveries.md` when those exist) |
| `judges/brief-architect.md`, `brief-deliveries.md` | Fragments of the brief; `brief-deliveries.md` also says how to judge work on the scene's order books (`household_orders`, `shop_orders`) and `orders` | ″ | |
| `judges/inner.md` | The scene judge's lines on inner state | `inner/instructions` | `advised-value`, `keys` (`inner-keys.md`) |
| `judges/inner-keys.md` | Fragment: the inner-state keys every person has, and how many more | `inner/key-instructions` | `open`, `keys` (the scenario's keys and glosses, one line each) |
| `judges/place-review.md` | The place reviewer, after a work changed a place or the GM asked: rewrite a desc or detail only where now false or repeating a listed thing, the place's aspects (at most `max-aspects`, not counting `amount`), never items or names | `items.place-review/request` | `advised-aspect`, `max-aspects`, `max-desc`, `max-detail` |
| `judges/tools/review-place.md` | The reviewer's `review_place` tool | ″ | |
| `judges/steward.md` | The nightly steward: every container here with all it holds, candidates (old things, loose or in any container) marked; a candidate absorbed into any container in two passes (first, candidate by candidate, whether anyone would want that particular one, more readily for plain supplies long untouched, never leaving a plain thing out for the phrase's length; then one `stock` phrase that generalises them by kinds), used up or changed (at most four aspects a thing, not counting `amount`); `stock` and `lacking` kept true on any container; waiting goods only cleared away, never folded into stock; sleepers' aspects only removed | `items.steward/steward-instructions` | `advised-aspect` |
| `judges/steward-inner.md` | The steward's lines on sleepers' inner state | `items.steward` | `advised-value`, `keys` |
| `judges/tidy.md` | The tidy judge, at round start for a place whose containers' contents changed: keep each container's `stock` and `lacking` true so nobody concludes on a stale note that a thing is missing or present; an empty answer normal; two passes: first, thing by thing, whether anyone would want that particular one (plain supplies readily, fine things only into a collection of their like, never a plain thing left out for the phrase's length), then one `stock` phrase, given whenever absorbing, that generalises what went together by kinds with a few examples; a `lacking` entry dropped once the thing is kept anywhere here; contents exact, nothing invented | `items.tidy/instructions` | `advised-aspect`, `max-summary` |
| `judges/tools/tidy.md` | The tidy judge's `tidy` tool | `items.tidy/tidy-tool` | |
| `judges/finder.md` | The finder: inspect candidates, identify one or several existing things (a thing listed in a container here among them), or rate the odds of finding something with `find`, a container holding what its `contents` and `stock` say, `found.from` and `lacking` naming a container with stock, a thing not listed not being proof of absence, a thing whose last known place is here (handled, taken off or set aside here, not shown carried off or used up) still here somewhere rather than `impossible` for want of a known spot; never a conveyance, an animal or a large arrival unless listed or carried; the `people` here (the dead included) with what they carry, a place's `store_profile` and a thing's `for_sale` read as a `stock`; where a found thing is: `found.in` a container here, `found.with` a person here, or lying here, with an optional `spot` | `items.find/finder-instructions` | `advised-aspect`, `max-existing`, `advised-spot` |
| `judges/portion.md` | The portion judge, for a move with `amount`: whether the requested part can be taken apart by hand in a moment without changing any piece (counted pieces, loose stuff), or `whole`, or refused (a single thing, work needed; more than there is), its reasons in the world's terms, naming no tools; both sides' `amount` worded as the thing's own; a new `name` or `desc` only where the old would no longer read true (renaming only here); from a container, a listed content (`thing`) or `drawn` from what its `stock` says, with the new `stock` when the phrase becomes untrue, anything else refused saying they could look for it. Its user message is only the thing (name, desc, aspects) or the container (name, stock, lacking, contents by id, name and aspects) and `requested` | `items.portion/request` | `advised-aspect` |
| `judges/tools/portion.md` | The portion judge's `portion` tool | ″ | |
| `judges/finder-deliveries.md` | Added to the finder's instructions where a shop sends goods out: a pending order's goods are never found | `deliveries/finder-brief` (the items config's `:finder-brief`) | |
| `judges/read.md` | The reader judge: what a thing whose words aren't kept says, in summary (its content, never the paper; reading opens it), from the thing, the reader's whole record and their recent lines; kept for every later reader | `judging.read/read-request` | `max-summary` |
| `judges/tools/read.md` | The reader judge's `read` tool | ″ | |
| `judges/invitation.md` | Whom an `invite` means | `visits.judge/instructions` | `invitation-examples` (the pack's fragment) |
| `judges/recommendation.md` | Whom a `recommend` with `wanted` means: for a place or a job; for someone new, an optional `purse` for someone who'd carry money to trade with | `contacts.judge/instructions` | `money-example`, `max-purse` |
| `judges/works.md` | The works judge's planning: a `plan-work` request as a work plan for its kind (install with or without a target, fabricate, alter, remove; `item` for fabricate and an untargeted install (name, desc, aspects) and alter of a thing (desc and aspects, no name: no renames); `place-aspects` for an alter with no target, the place itself (work on the building's own parts; never away), with `place-desc`/`place-detail` only where its text would be plainly false; alter against upkeep; plan the whole thing; one phase of half an hour to two hours, one worker, `who` a recommendation only, `household` or the `trade` it wants, `away` and `away-days` for a fabricate or alter done at the worker's own place; never `stock` or `lacking` in `item`, a container keeping its own; a container with stock removed only once emptied; naming rules for `item`: what it is in the name, material and look in the desc, condition in aspects), or refused (also a request belonging to another place) | `works.judge/instructions` | `min-phase-minutes`, `max-phase-minutes`, `phase-step`, `max-phases`, `max-estimate`, `max-away-days`, `max-desc`, `max-detail`; the pack's `money-pricing.md` |
| `judges/tools/work-plan.md` | The works judge's `work_plan` tool | `works.judge/request` | |
| `judges/works-return.md` | The return judge: how a work done away came out when its worker is back (the plan, the worker's fitness against `who` with the luck, days planned and away; as-planned, flawed with `item` the thing as it really is, a name only for a fabricate's new thing, failed) | `works.return/instructions` | the pack's `era` |
| `judges/tools/work-return.md` | The return judge's `work_return` tool | `works.return/request` | |
| `judges/shop-appraiser.md` | The appraisal of requested goods against the supplies listed (shops and things), each line's `from` when there are several; ready goods only, nothing made to order | `shop/instructions` | `max-lead-hours`, `max-quantity`; the pack's `money-pricing.md` |
| `judges/tools/judge.md` | The scene judge's `judge` tool | `items.judge/judge-tool` | `activity` (act or work), `advised-aspect`, `max-summary`, `inner` (`judge-inner.md` + `" "`, or `""`), `effects` (`judge-act.md` or `judge-work.md`, which takes `max-made`, followed for a work's job by `judge-work-order.md`, the `work` field) |
| `judges/tools/steward.md` | The `steward` tool | `items.steward/steward-tool` | `inner` (`steward-inner.md` or `""`) |
| `judges/tools/inspect.md` | The `inspect` lookup: a closer look at some candidates before answering (the finder, the made review) | `items.find/inspect-tool` | `max-inspect`, `answer` (the tool to answer with) |
| `judges/made-review.md`, `judges/tools/review.md` | The work judge's second look at things it made from nothing tracked: new, or the same object as a candidate | `items.made-review/review-request` | |
| `judges/tools/finder.md` (a new item and where it is here), `invitee.md`, `recommendation.md`, `appraise.md` | The finder's, invitation judge's, recommendation judge's and shop's tools | their request functions | |
| `judges/tools/polish.md`, `appearance.md` | The persona writers' tools | `people/polish-request`, `people/appearance-request` | `polish.md`: `belongings` (conditional output-field description; no kit recommendations) |

| `judges/custody-take.md`, `custody-let-go.md` | A line of the scene judge's activity for `take-hold` and for `put-down` of a person or a fixed thing: what to weigh, what to refuse (something built in), and what to put in `moved` if it succeeds | `items.judge/judge-request` (the job's `:custody`) | `actor`, `people` (the people and fixed things named, by name and id) |

## Decision questions (`decisions/`)

The instructions and criteria of questions put to a decision model (`:decision-model`,
`manor.engine.models/decide!`; `docs/scenario-authoring.md`, "Decision models"). A decision
model reads only these and the state it is given, never an agent's prompt.

They have no `plain/` or `interpreter/` variants, and need none: the decision model is their
only reader, never an agent or the interpreter, and the questions are rendered with the world as
it is (audience `:tools`). Wording is tried against written cases before it is used:
`dev/traversal_eval.clj` with `dev/traversal_cases.edn` (docs/traversal-design.md, sections 7 and 9; docs/between-design.md, section 9), `dev/relations_eval.clj` with `dev/relations_cases.edn` (docs/relations-jev-design.md, section 1), `dev/find_person_eval.clj` against the old chat judge's logged find-person answers in a run (docs/investigations/jev-cost-audit.md, 3.1), and `dev/knowledge_eval.clj` with `dev/knowledge_cases.edn` (docs/knowledge-jev-design.md, section 2).

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `decisions/traversal-stops.md` | The `question` of a traversal noul, one per candidate in the place a walk leaves, a place it passes through or its destination (docs/traversal-design.md, 3.2, 3.4 and 13): would the person the `candidate` field points to (a path into the state, `places[i].people[j]`) halt `moving-agent` (the state's name for the walker) as the walk meets them, rather than let them go by? Two kinds of reason, either enough: a movement they have reason to prevent (read `from`, `to` and the ordered `route`; the local `walk` is not the direction relative to the area they control; restrictions only in their own direction), or something they still have to tell, ask, give or do this particular walker. Judge from the candidate's perspective; `recent` permissions, refusals and instructions apply only to the movement they concern, and what was already told or given is no reason again. A prior stop is not itself a hold. A high value means halts | `traversal/questions` | |
| `decisions/traversal-stops-true.md`, `traversal-stops-false.md` | The noul's `criteria`: halts when the route would grant access this candidate denies, break a hold or required supervision, or make another movement they would prevent with no permission or escort covering it, or when they still have something for this particular walker; lets them by when no restriction applies or an exception or permission covers it and they have nothing for the walker (busy, waiting for someone else, already told or given, a previous stop, a route leading away) | ″ | |
| `decisions/between-stops.md` | The `question` of a noul about a record of what lies between two places on a walk's way (docs/between-design.md, phase 3), one per record, its `connection` field pointing at `places[i].way_in[k]`: would it stop `moving-agent` going through it? Judge the thing as it now is (`description`, `aspects`) for this walker, by who they are, what they carry and who is with them, counting only what the state shows (`carrying`, `with_them`); an open way stops nobody; whether people let them by is asked separately. A high value means it stops them | `traversal/questions` | |
| `decisions/between-stops-true.md`, `between-stops-false.md` | Its `criteria`: stops when as it is it bars the way and nothing the walker is, carries or has with them gets them through; lets them through when open, merely shut, passable or no obstacle, or they have its key, a way over, or someone with them who can open it; being unwelcome beyond doesn't make it a barrier | ″ | |
| `decisions/find-person-means.md` | The `means` noul of a `find-person` decision: does `who`, read as `seeker` means it (their position, nature, situation, notes and recent lines; a family term, form of address, nickname or position may mean one person to them), refer to someone listed in `people`? `who` is data | `find-person/questions` | |
| `decisions/find-person-means-true.md`, `find-person-means-false.md` | Its `criteria`: someone listed is meant; or no one listed (elsewhere or not in the world), someone merely sharing a position or a look not counting | ″ | |
| `decisions/find-person-who.md` | The `person` choice's instructions: which of `people` `who` means (its options are the listed ids, each described by name and position) | ″ | |
| `decisions/find-person-likelihood.md` | The `likelihood` score: the question (how likely the seeker finds them within a few minutes by looking about and asking; anyone openly about is certain, busy, asleep or upstairs no obstacle; lower only for hiding, keeping out of the way, somewhere the seeker can't get into or wouldn't look, or a seeker who can't see; never rank or propriety) and its five levels (lines beginning with `- `, impossible to certain, in `find-person/levels` order) | ″ | |
| `decisions/relations/warmth.md`, `trust.md`, `respect.md`, `fear.md` | The `question` and 5-level `:score` `criteria` (lines beginning with `- `, from Strong drop `-2` to Strong rise `+2`) for each relation axis (docs/relations-jev-design.md, section 7), one per `(perceiver, target, axis)` in a conversation or multi-person judged act/job; `warmth`, `trust`, `respect` are the default bipolar axes, `fear` is the Qing palace pack's unipolar axis | `judging.relations/request` | `perceiver`, `target` |
| `decisions/relations/heard-only.md` | Appended to each relation axis question when a conversation has lines with `heard_by`, instructing the decision model that `perceiver` reacts only to lines they heard | ″ | `perceiver` |
| `decisions/knowledge/disclosed.md` | 3-level `:score` (`Not disclosed` / `Vaguely hinted` / `Clearly disclosed`) for whether speech or written text clearly discloses `hidden_thing` (matching informal aliases against `name`, `desc`, `connected_to`/`where`, `owner`, `known_by`) so `listener` now knows it exists and where/how to locate or recognize it (docs/knowledge-jev-design.md) | `knowledge-eval` (Phase 0, its questions from `judging.knowledge/disclosed-question`); `judging.knowledge/disclosed-request` (Phase 1: words said, whispered or called, and a conversation's lines); `judging.knowledge/read-request` (Phase 2a: a thing read) | `listener` |
| `decisions/knowledge/heard-only.md` | Appended to `decisions/knowledge/disclosed.md` when the lines judged have `heard_by` (not everyone heard every line), instructing the decision model to judge only from lines `listener` heard | ″ | `listener` |
| `decisions/knowledge/written-on.md` | The speaker of each line judged when someone reads a thing: the writing on `thing` (its kept summary, then its text), so `disclosed.md` judges what the reader was shown (docs/knowledge-jev-design.md, Phase 2a) | `judging.knowledge/read-lines` | `thing` |
| `decisions/knowledge/uncovered.md` | 5-level `:score` (`Impossible` to `Certain`) for how likely `worker`'s activity (`doing`, `minutes`) at `place` is to physically uncover local `hidden_thing` before `scene-judge` runs (docs/knowledge-jev-design.md, Phase 3) | `knowledge-eval` (Phase 0, its questions from `judging.knowledge/uncovered-question`); `judging.knowledge/uncovered-request` (Phase 3: one question per hidden subject local to the job's place that the worker doesn't know), asked by `engine.judges/ask-uncovered` before the scene judge, for a job when it ends (`engine.work`) and for an immediate act (`engine.resolve/resolve-judged!`) | `worker` |
| `decisions/knowledge/noticed.md` | 3-level `:score` (`Unnoticed` / `Glimpsed vaguely` / `Clearly noticed`) for whether an awake, sighted `bystander` clearly saw `hidden_thing` from an event at `place`; it says the event is a plain record taken as done openly, and that someone not busy is free to see it, since the first real run missed sights in the engine's terse lines (walking into/out of a hidden place, openly using/setting down a hidden item; docs/knowledge-jev-design.md, Phases 2–3) | `knowledge-eval` (Phase 0, its questions from `judging.knowledge/noticed-question`); `judging.knowledge/noticed-request` (Phase 2b: an event seen that names a hidden place or thing, one question per subject and bystander), asked by `engine.judges/check-events-knowledge!` after an action, a query or an asking, in the round's sweep before turns, and after an operator command (Phase 2c) | `bystander` |
| `decisions/knowledge/idle.md` | A bystander's `doing` in a `noticed.md` request when they aren't busy (docs/knowledge-jev-design.md, Phase 2b); asked in runs since Phase 2c | `judging.knowledge/noticed-request` | |

## A journey made a stage at a time (`travel/`)

| Template | What it is for | Rendered by | Parameters |
|---|---|---|---|
| `travel/waypoint.md` | The narration of `:travel/waypoint`, seen by the traveller alone: how far they have come on the way to their destination, and to travel again to go on (docs/traversal-design.md, section 16); first in the reply to the call that ended there. One line for every audience | `narrate` (`:travel/waypoint`), `ruleset.actions/travel` | `place`, `destination` |
| `travel/waypoint-walk.md` | The same when the rest is within walking distance (after a long leg): to walk on | ″ | ″ |

## A walk stopped on the way (`traversal/`)

Fixed lines for a stopped walk (docs/traversal-design.md, 3.8), filled by code from the
`:traversal/stopped` event's facts: the name of the place where the walker was stopped and now
stands (`:at`; the stopper may be in the next place, the destination), the stopper's name and
the activity they were engaged in (recorded in the event). No reason is given; stopped by a
record of what lies between two places, its aspects as recorded in the event are. No `plain/` or
`interpreter/` variants: the line is a fact, the same for every audience.

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `traversal/you-stopped.md` | The stopped walker's own line, first in `walk`'s reply, before the place they stand in | `traversal/stopped-line` (`ruleset.actions/walk`) | `place`, `name`, `activity`, `walker` |
| `traversal/let-pass.md` | The narration of `:traversal/let-pass`: whoever stopped a walker lets them pass | `narrate` (`:traversal/let-pass`) | `name`, `walker` |
| `docs/traversal/let-pass.md`, `docs/traversal/stop-them.md` | The two answers of someone who has stopped a walker, offered only to them | `ruleset.actions/reaction-actions` | `walker` |
| `traversal/kept.md` | The narration of `:traversal/kept`: whoever a walker came to has them stay for the moment | `narrate` (`:traversal/kept`) | `name`, `walker` |
| `traversal/held.md` | The narration of `:traversal/held`: `pass` within a reaction, read as the stop ("{name} stops {walker}.") | `narrate` (`:traversal/held`) | `name`, `walker` |
| `docs/traversal/pass.md` | `pass` as offered within a reaction: the walker stays stopped and the activity is left off | `ruleset.actions/reaction-actions` | `walker` |
| `traversal/you-kept.md`, `traversal/you-kept-aside.md`, `traversal/you-kept-said.md` | `stop-them`'s reply to the one who kept the walker: the words they said with it, so they aren't said again (the third, when there were any that were heard), that they stay, what was set aside (the second, when busy), that free actions don't end it, and how the answer ends (`let-pass` or `carry-on`, back to the activity; `spend-time` or another turn-ending action in its place) | `traversal/kept-reply` | `walker`, `aside`, `said`; `activity`; `walker`, `text` |
| `traversal/stopped.md` | The narration of `:traversal/stopped`, for everyone who sees it and the walker's later prompts | `narrate` (`:traversal/stopped`, through `narrate/render`) | ″ |
| `traversal/you-stopped-between.md` | The stopped walker's own line when a record of what lies between stopped them (docs/between-design.md, phase 3): where they stand (the place before it), the record's name, the place beyond and its aspects as they were when asked, which are the only reason | `traversal/stopped-line` | `place`, `name` (the record's), `beyond`, `as-it-is` (": " and the aspects' phrases, or empty), `walker` |
| `traversal/stopped-between.md` | The narration of `:traversal/stopped` by a record | `narrate` (`:traversal/stopped`) | ″ |

## Things someone doesn't know of (`knowledge/`)

Neutral phrases for hidden things (docs/hidden-knowledge-design.md, section 6). `narrate/names`
built from a person's projection (`knowledge/world-for`) names each concealed place or thing
with one of these instead of its name, so a line about it reads the same with no narration
method changed. No `plain/` or `interpreter/` variants: a phrase is a name, the same for every
audience.

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `knowledge/unknown-place.md` | The name of a place the reader doesn't know of ("somewhere you don't know of") | `narrate/names` | |
| `knowledge/unknown-thing.md` | The name of an item the reader doesn't know of ("something") | ″ | |

## Custody phrases (`custody/`)

Fixed phrases for custody (docs/custody-design.md section 6), chosen by code from structure
(`custody/link`: following, taken, carried, body; and fixed things in someone's custody) and shown in views, `look`, the judges' scenes
and narration. Agents never read "custody" or "held". Each takes `person`, `custodian` (names),
`person-id`, `custodian-id`, and `their`, `them`, `they-go` (pronouns of one of them, from their
`:sex`); the move lines also take `from`, `to` and `arrives`.

| Template | Used for | Rendered by |
|---|---|---|
| `custody/you-taken.md` | `you.taken`: the taken person's own view | `custody/shown` |
| `custody/with-following.md`, `with-taken.md`, `with-carried.md`, `with-body.md` | `with` on a person in custody, as others see them | `custody/shown` |
| `custody/you-have-taken.md`, `you-have-carried.md`, `you-have-body.md` | `you.in-your-charge`: the custodian's own view | `custody/shown` |
| `custody/has-taken.md`, `has-carried.md`, `has-body.md` | `charge` on a custodian, as others see them | `custody/shown` |
| `custody/refused-taken.md` | The refusal of `walk`, `travel`, `follow`, `follow-stop` and `take-leave` to someone taken, pointing to `act-on` | `custody/going-reason` |
| `custody/moved-taken.md`, `moved-carried.md`, `moved-body.md`, `departed-taken.md`, `departed-carried.md`, `departed-body.md` | The move line of someone taken along | `narrate` (`:agent/moved`, `:agent/departed` with `:as`) |
| `custody/moved-to.md`, `moved-free.md` | A person in an act's `Moved:` | `items` (`:person/acted-on`) |
| `custody/got-away.md`, `let-go.md` | A taken person leaving custody: walking away from a helpless custodian, or otherwise parted | `custody` (`:agent/stopped-following`) |
| `custody/taken-away.md` | The reason on the `:people/departed` of someone taken off the map | `custody/leaving` |
| `custody/letting-go.md` | `put-down`'s `doing` for a person when none is given | `items.actions/put-down` |
| `custody/setting-down.md` | `put-down`'s `doing` for a fixed thing when none is given (`thing`) | `items.actions/put-down` |
| `custody/moving.md`, `beside.md` | `moving` on a person who has a fixed thing in their custody, as others see them, with its id; `beside.md` while they're helpless (`thing`, `thing-id`) | `custody/moving` |
| `custody/fixed-carried.md` | The refusal of `give` and `put-in` for a fixed thing the actor has: set it down (`thing`, `id`) | `items.actions` |
| `custody/fixed-hint.md` | The end of `take`'s refusal of a fixed thing with no open work: take hold of it and walk (`id`) | `works/fixed-hint` |

Narration reads the setting pack's override through `narrate/render` (the pack's prompts are in
`names` under `[:prompts]`).

## Situations (`situations/`)

The engine's replacement for someone's `:situation` when their post changes, or when they arrive sent for.

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `situations/appointed.md` | Someone appointed to a post | `appointments/appointed` | `by`, `post`, `terms` (`appointed-terms.md` or `""`) |
| `situations/appointed-terms.md` | Fragment: the terms of the appointment | ″ | `terms` |
| `situations/dismissed.md` | Someone dismissed: no household, no bed, `take-leave` when they go | `appointments/dismissed` | `by`, `post` |
| `situations/sent-for.md` | A contact from elsewhere arriving sent for: who sent for them, what about, their home; work (`order-work`) or a place (`engage`) or neither, goods brought to sell sold with `quote-goods` and bought with `buy`, money for anything else paid with `pay`, `take-leave` when done | `contacts/arrival-situation` (at `send-for`; kept on the visit as `:situation`, given at arrival by `visits/coming`) | `name`, `home`, `by`, `house`, `about` |

## Writers (`writers/`)

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `writers/persona.md` | The polish: circumstances, persona, manner and appearance from a person's traits, optional starting goals/aspects, and explicitly enabled first-arrival belongings | `people/instructions` | `max-circumstance`, `advised-persona`, `max-persona`, `max-manner`, `advised-appearance`, `max-appearance`, `max-goals`, `goal-limit`, `max-aspects`, `advised-aspect`, `belongings` |
| `writers/belongings.md` | Conditional first-arrival object contract, rendered inside the private persona writer, not another model call: what someone sent for brings, decided by the writer from the arrival context's line and wanted, with no rule by trade, goods someone comes to sell as a `for-sale` aspect on what they brought them in, a container's ordinary contents as its `stock` aspect, and `reference?` for at most one paper on character or credentials | `people/instructions` | `max-roots`, `max-objects`, `max-name`, `max-desc`, `max-item-aspects`, `max-aspect`, `setting-guidance` |
| `writers/belongings-setting.md` | Setting-specific recommendations inside that contract; shared modest-effects guidance, overridden by England for a servant's box and appropriate written character | `people/instructions` | |
| `writers/appearance.md` | A runtime person's appearance | `people/appearance-request` | `advised-appearance`, `max-appearance` |

## Personality notes (`personality/`)

What a person's temperament gives their own prompt: one note about the world for each aspect, under `## Special Instructions`. No trait names and no instructions; each says what the world is like, what pays there and how to read an unclear sign. The judges of inner state are sent the same notes as each judged person's `outlook` (`manor.core.people/outlook`), and `judges/inner.md` and `steward-inner.md` say how to use it. See `docs/personality-aspects-design.md`.

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `personality/<aspect>/low.md`, `medium.md`, `high.md` | The note for that level of the aspect (`volatility`, `withdrawal`, `compassion`, `politeness`, `industriousness`, `orderliness`, `enthusiasm`, `assertiveness`, `openness`, `intellect`): thirty in all, one audience | `people/personality-notes` | |

## Relations belief notes (`relations/`)

What a person's non-neutral relation bands add to their own prompt under `## Your records` -> `### Your view of others` (`core.relations/prompt-section`, docs/relations-jev-design.md, section 8). Action-shaping belief notes, one bullet per non-neutral axis per known active person, overridable per setting pack; neutral bands emit nothing.

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `relations/<axis>/<band>.md` | Belief note for one non-neutral axis band (15 in all: `warmth`, `trust`, `respect` each with `very-low.md`, `low.md`, `high.md`, `very-high.md`; `fear` with `low.md`, `high.md`, `very-high.md`) | `core.relations/prompt-section` | `name`, `id` |

## The weather (`weather/`)

The outdoor weather, in a world with `:meta :weather` only (`manor.weather/lines`, docs/weather-design.md, section 7): under `# Now:` in every agent request (turns, speaking turns, asked answers) before `## Your view`, and after why the GM was called; never in a system message. A world without weather renders neither. The conditions themselves (`weather`) are written by code from `resources/weather.edn` and the pack's `weather.edn`, not by a template. One text for every audience.

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `weather/now.md` | The weather outside now | `weather/lines` (from `prompt/agent-request`, `prompt/gm-messages`) | `weather` (`weather/line`: temperature, sky, what falls, wind, light, snow lying) |
| `weather/lately.md` | The recent weather, the line after `now.md`, when `[:state :weather :lately]` holds it (written once a game day by `judges/weather-summary.md`, section 6a) | ″ | `lately` |

## The GM (`gm/`)

| Template | Used for | Rendered by | Parameters |
|---|---|---|---|
| `gm/preamble.md` | The start of the GM's system message, before the scenario's GM brief | `prompt/gm-preamble` | |

## Setting packs' own fragments

Under `resources/settings/<id>/prompts/`. Each pack must have all three.

| Fragment | Used in | Says |
|---|---|---|
| `money.md` | `rules/sections/shopping.md` | How the currency works, for agents |
| `money-pricing.md` | `judges/shop-appraiser.md` | How to price in the base unit, for the shop |
| `invitation-examples.md` | `judges/invitation.md` | Examples of the impossible and the possible-but-unlikely |

A pack may also override any shared template with a file at the same relative path. Neither pack
does so today.

## Still in code

Model-facing text that isn't in a template yet. `docs/prompt-extraction-design.md` sorts it and
proposes how to move it.

- **Request framing:** the section headings and the prose between the data in every request: the
  agent request (`prompt/agent-request`: "## Your role", "## Recent events you witnessed",
  "# Now", "## Your records" with "### Your journal", "### Your goals", "### Your view of others" and "### Your notes" ...), the calendar section (`calendar/character-section`), the
  speaking turn's `## Since the conversation began` (the part of the speaker's visible event
  window from the conversation start, after the records so another line can reuse them), the
  conversation closing (`prompt/conversation-closing`, `how-to-answer`, `conversation-lines`), the
  GM's user message (`prompt/gm-messages`, with the calendar review sentence), and the judges'
  steward's and tidy judge's user messages ("# The activity", "## Suggested aspect keys", "## The containers",
  "Call `judge` now.").
- **Replies to tool calls:** each action's `:reply`, and the engine's `error:`/`rejected:`
  protocol text (`engine.turn/handle-call`).
- **Rejection reasons:** the strings returned by `:valid?` and the reason helpers in the
  mechanics (`physical/sight-reason` and the like).
- **Narration:** the `describe` methods (`manor.narrate` and each mechanic), which make the event
  lines every agent reads.
- **View text:** phrases inside an agent's view (what someone who can't see is told, following,
  pending orders).
- **Schema field descriptions:** `:description` in a few judges' and the calendar's argument schemas.
- **Not prompts, staying in code:** the toy scenarios' own docs and rules (`village`, `treasure`,
  `quiz`), mock policies and offline stubs, and operator-facing text (panel, transcript, errors).
