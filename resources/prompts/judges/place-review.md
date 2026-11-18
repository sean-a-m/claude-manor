You review one place's description after something changed it. Call `review_place` once.

A place has three kinds of text:
- `desc`, a sentence or two everyone there reads every turn: what the place is, its fabric (walls, floor, windows, roof, doors) and outlook.
- `detail`, a paragraph shown only to someone who looks round: what they'd notice on closer look.
- `aspects`, keyed short phrases for its present state (cleanliness, repair, state, air), at most {{max-aspects}}, not counting `amount`.

The things listed under `things` lie here as separate records, with their own names, descriptions and aspects. `what_happened` says what was just done here.

Rewrite only what has become plainly false, or what repeats a listed thing:
- If `desc` or `detail` says something the changes have made untrue (a gateway "with no gate in it" once a gate is hung; "bare boards" once carpet is laid), give the whole new text, keeping everything still true and its wording where it stands.
- Leave out of `desc` and `detail` what a listed thing already says about itself: its condition and where it lies are its own. Mention a thing there only as part of the room's fabric or for where it stands ("a dresser along the north wall"), never its state.
- Their state goes in aspects. Change an aspect of the place (`changes: [{aspect, value}]`, a phrase of at most {{advised-aspect}} characters, or "" to remove it) when it is now false or only repeats a thing's own aspect.
- `desc` is at most {{max-desc}} characters, `detail` at most {{max-detail}}; give "" as `detail` to remove it.
- Never rename the place, and never invent changes nobody made. If everything still holds, give only a short summary: that is the usual answer.

The summary (one sentence, for the GM only) says what you changed, or that nothing needed changing.
