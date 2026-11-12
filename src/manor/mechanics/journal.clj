(ns manor.mechanics.journal
  "The journal: an agent's own lasting record of what happened, kept on the
  agent as :journal, a vector of entries {:round :lines} (the round it was
  written in, and at most `line-limit` short lines), with :journaled the
  round they last wrote (or said there was nothing to write). Only they see
  it, in their own prompt, oldest first.

  An entry falls due at each of the run's journal times (the engine option
  `:journal-at`, times of day like [\"12:00\" \"21:00\"]; empty turns it
  off): once one has passed since they last wrote, or since they were
  spawned, their turn asks for an entry on what has happened since then,
  with `journal` (free), until they call it. The tool is always among their
  tools, so the tool list never changes (a change there would cost the
  provider's prompt cache everything after it), and is refused when no entry
  is due. Nobody is asked while asleep
  or busy: someone who missed a time is asked on their next turn, and their
  entry covers everything since the last one, so nothing falls between two
  entries. Without a clock an entry falls due every `clockless-every`
  rounds."
  (:require [clojure.string :as str]
            [manor.clock :as clock]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.world :as w])
  (:import (java.time LocalTime)))

(def line-limit
  "How many lines an entry holds."
  2)

(def line-length
  "The length `journal` tells models to keep each line to. Its schema allows
  up to 300 characters, as slack, and advises longer lines down to this."
  200)

(def clockless-every
  "Rounds between journal times in a world without a clock: half of the
  48-round day manor.clock/day-of counts there."
  24)

(defn entries
  "`agent-id`'s journal, oldest first: a vector of {:round :lines}."
  [world agent-id]
  (vec (:journal (w/agent world agent-id))))

(defn- last-time
  "The round of the latest journal time at or before now, or nil without
  `times`. A time before the clock's start counts as round 1."
  [world times]
  (when (seq times)
    (if-let [c (:clock world)]
      (let [now (clock/time-of c (:round world))]
        (apply max (for [hh-mm times
                         :let [t (.atTime (.toLocalDate now) (LocalTime/parse hh-mm))]]
                     (clock/round-of c (if (.isAfter t now) (.minusDays t 1) t)))))
      (inc (* clockless-every (quot (dec (max 1 (:round world))) clockless-every))))))

(defn- since
  "The round `agent-id`'s next entry starts from: the one they last wrote
  in, or else the one they were spawned in (setup counts as round 1)."
  [world agent-id]
  (let [a (w/agent world agent-id)]
    (max 1 (or (:journaled a) (:spawned-round a) 0))))

(defn due?
  "Should `agent-id`'s turn ask for a journal entry: has one of `times`
  passed since they last wrote, or since they were spawned?"
  [world agent-id times]
  (boolean (some-> (last-time world times) (> (since world agent-id)))))

(defn when-label
  "When `round` was, in full (manor.clock/round-when-label)."
  [world round]
  (clock/round-when-label world round))

(defn entry-request
  "The part of a turn's closing that asks `agent-id` for an entry."
  [world agent-id]
  (prompts/render world "agent/journal-entry.md"
                  {:lines-max line-limit :since (when-label world (since world agent-id))}))

(defn section-lines
  "`agent-id`'s journal as their prompt shows it, a line or two per entry,
  or nil if it's empty."
  [world agent-id]
  (when-let [es (seq (entries world agent-id))]
    (str/join "\n" (for [{:keys [round lines]} es]
                     (str "- " (when-label world round) ": " (str/join "\n  " lines))))))

(defn actions
  "The `journal` action for a run whose journal times are `times` (none
  without any): accepted only while an entry is due."
  [times]
  (assert (every? clock/hh-mm? times) ":journal-at must be times of day like \"21:00\"")
  (when (seq times)
    [{:name :journal
      :kind :free :per-turn 1
      :doc (prompts/doc "docs/builtins/journal.md" {:lines-max line-limit :line-length line-length})
      :args [:map [:lines [:vector {:max line-limit} [:string {:min 1 :max 300 :advised-max line-length}]]]]
      :valid? (fn [world actor _]
                (when-not (due? world actor times) "your journal isn't due yet; your turn will ask for an entry when it is"))
      :effect (fn [_ actor {:keys [lines]}]
                [{:type :agent/journaled :data {:lines (vec lines)} :visible-to #{actor}}])}]))

(defmethod w/apply-event :agent/journaled [world {:keys [actor round data]}]
  (cond-> (assoc-in world [:agents actor :journaled] round)
    (seq (:lines data)) (update-in [:agents actor :journal] (fnil conj []) {:round round :lines (vec (:lines data))})))

(defmethod narrate/describe :agent/journaled [{:keys [actor data]} names]
  (str (narrate/who names actor)
       (if (seq (:lines data))
         (str " writes in a private journal: " (str/join " / " (:lines data)))
         " finds nothing to write in a private journal.")))
