Plan a work: a lasting change to the things where you are, done by someone's labour. The plan says what will be done, how long it takes, what it would cost, and who is best placed to do it.

- `kind`:
  - `install`: something fixed in the room where you stand (go to the room it belongs in first). With no `target`, something new made and fitted here (a range, a gasolier); with a `target`, a thing already in the home (a chandelier delivered at the front door) brought here and fitted.
  - `fabricate`: something new made here and left standing here (a carpenter building a wardrobe in the yard); `install` or `move` it afterwards.
  - `alter`: a thing here changed in what it is, where it stands (chairs re-stuffed, a table cut down); with no `target`, the room itself (its doors, walls, floors, windows: new hinges on the doors), done here.
  - `move`: a thing here, such as one marked `fixed`, taken to another place in the home.
  - `remove`: a thing here taken away for good.
- `request`: what you want, in your words ("a three-light gas chandelier over the dining table").
- `target`: for move and remove, and for alter on a thing, the id of a thing here (not carried); for install, optionally the id of a thing anywhere in the home (not carried, not inside something).
- `to`: for move, the id of a place in the home.

A fabricate or an alter may be done away, at the worker's own shop elsewhere (the plan says so, and for how many days): only someone from elsewhere can be given it, and they take it with them when they `take-leave` with a return time far enough ahead. Mending, cleaning or tuning a thing is not a work: use `spend-time`. A thing has one open work at a time: if one is under `works` in your view already, use it. You can have at most {{max-open-plans}} plans not yet given to anyone. The plan comes back with an id under `works`; open works in the home are shown to everyone in it. Use `order-work` with the id to give it to someone to carry out (or to yourself), and `cancel-work` to let your plan go. If the plan wants a tradesperson, it names the trade: ask someone who might know to `recommend` with that trade as `wanted`, `send-for` the contact with the work's id in `about`, and `order-work` it to them when they come. That is advice only: you may give the plan to anyone. In a conversation, you can call `plan-work` (several times, for several things) before speaking, then `order-work` a plan there, so a work can be agreed and priced as you talk.
