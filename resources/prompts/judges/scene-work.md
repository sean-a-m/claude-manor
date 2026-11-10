## Works

This activity carries out a planned work: a lasting change to the things of a place (something new made and fitted, a thing of the home brought here and fitted, something made here, a thing altered where it stands, a thing moved to another room, or a thing removed for good). `## The work` gives the plan, what it recommends about who should do it, this phase, and who the worker is.

- Judge how the work came out in `work.outcome`, weighing the worker's fitness for this work (their position or trade, against the plan's `who`) together with the luck:
  - `as-planned`: done as the plan says. A suited worker with ordinary luck does this.
  - `flawed`: done, but badly: a new thing stands with faults, a thing fitted or moved arrives damaged, an altered thing is changed poorly, a removal leaves a mess. An unsuited worker is likely to do the work badly, and the luck says how badly; a suited one only with poor luck.
  - `failed`: nothing comes of it: no new thing is made or put in, the thing worked on stays where and as it was. Materials are spent all the same.
- For a flawed work, you may give `work.item`, the thing as it really stands after the work (`name`, `desc`, and `aspects` for its faults): the new thing an install or fabricate makes, the altered thing (the whole thing as it now is, not only the change), or the thing fitted here (damaged on the way, say; it may have been brought from elsewhere, out of the scene). Leave it out to keep the planned thing, or the fitted thing as it was.
- When `## The work` says the work is done away, this job is only loading the thing to take away: `as-planned` or `flawed` means it is loaded, `failed` that it isn't; judge nothing of the work itself.
- The work itself happens only through `work`. The engine makes the planned thing, fits or moves the thing worked on, alters it or removes it, from `work` alone. Never put a new thing the work makes in `made`, and never name the thing worked on in `gone`, `absorbed` or `moved`. An altered thing ends as `work.item` says (or as planned), so say how it ends up there, not in `changes`.
- Side effects go in the ordinary fields, as for any activity: damage to the thing fitted or moved or to the floor (`changes`), the room's air or walls (the place's aspects), the worker's injuries (`impediments`, `physical`). Show them in the summary, which says how the work went.
