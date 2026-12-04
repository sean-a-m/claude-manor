(ns manor.core.audience
  "Who took an event in. Two stages, kept apart on purpose:

  1. Recorded visibility (`perceivable`), settled once at `emit!`: the
     audience an event's constructor gives (:visible-to, a set of ids, or
     :all, :operator or :system) loses those who couldn't perceive it at
     all: anyone unconscious, and those lacking the sense its type is
     perceived by (w/perceived-by), except the people it was done to
     (w/done-to). The actor is always kept. The stored :visible-to is this
     trimmed set, so replay and prompts read it as it was.

  2. Attending now (`attending?`, `took-in?`, `onlookers`): of that recorded
     audience, who is in a state to take something in when a judge or a
     decision model asks: an active person, conscious, not asleep and not
     out of play (hibernating). Sleep and hibernation don't trim the
     recorded audience: a sleeper's prompt still shows what happened in
     their room, but nobody asks whether they noticed or learned from it.

  Code that asks whether someone heard, saw or read something asks here
  rather than repeating the checks."
  (:require [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.world :as w]))

;; ---------------------------------------------------------------------------
;; 1. Recorded visibility, at emit!

(defn- perceives? [world id sense done-to]
  (and (not (physical/unconscious? world id))
       (or (nil? sense) (contains? done-to id) (physical/can? world id sense))))

(defn perceivable
  "`event` with its audience, when that's a set of ids, left without those
  who can't perceive it (see the namespace doc, stage 1). :all, :operator
  and :system are left alone. `run/emit!` applies it before stamping."
  [world event]
  (let [v (:visible-to event)]
    (if (set? v)
      (let [sense (w/perceived-by event)
            done-to (set (w/done-to event))]
        (assoc event :visible-to (set (filter #(or (= % (:actor event)) (perceives? world % sense done-to)) v))))
      event)))

;; ---------------------------------------------------------------------------
;; 2. Attending now

(defn attending?
  "Can `id` take in what goes on around them now: an active person,
  conscious, not asleep and not out of play (hibernating)."
  [world id]
  (boolean (and (w/agent world id)
                (w/active? world id)
                (not (physical/unconscious? world id))
                (not (occupation/asleep? world id))
                (not (occupation/hibernating? world id)))))

(defn took-in?
  "Did `id` take in the stamped `event`: in its recorded audience
  (w/visible-to?, which already left out whoever couldn't perceive it) and
  attending now (`attending?`)."
  [world event id]
  (and (string? id) (w/visible-to? event id) (attending? world id)))

(defn onlookers
  "The people other than its actor who took in `event` (`took-in?`), in
  spawn order. An event seen by :all, :operator or :system has none: it is
  nobody's sight in particular."
  [world event]
  (if (set? (:visible-to event))
    (filterv #(and (not= % (:actor event)) (took-in? world event %)) (map :id (w/active-agents world)))
    []))
