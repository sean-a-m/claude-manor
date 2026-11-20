(ns manor.clock
  "Game time. Every world has a clock, which maps rounds to times:

    {:start \"1904-10-15T08:00\" :minutes-per-round 30}

  Round 1 starts at :start, round 2 one round later, and so on. A scenario's
  :init returns the clock (the engine refuses to start without one) and the
  engine stores it in the world (:clock) through :world/initialized, so it
  is replayed like everything else. Rounds stay the engine's unit (:round,
  :max-rounds, an event's :round); models and people are shown times.

  The functions that take a clock are the arithmetic; those that take the
  world (`now`, `short-time`, `minutes`, `rounds`, `world-label`) are what
  most callers want."
  (:require [manor.settings :as settings])
  (:import (java.time Duration LocalDateTime LocalTime)
           (java.time.format DateTimeFormatter)
           (java.util Locale)))

(defn- fmt [pattern] (DateTimeFormatter/ofPattern pattern Locale/ENGLISH))

(def ^:private long-format (fmt "EEEE d MMMM yyyy, HH:mm"))
(def ^:private default-day-label "EEE HH:mm")
(def ^:private time-format (fmt "HH:mm"))

(defn problems
  "Reasons `clock` is malformed, or nil."
  [{:keys [start minutes-per-round] :as clock}]
  (seq (concat
        (when-not (map? clock) ["the clock must be a map {:start .. :minutes-per-round ..}"])
        (when-not (and (int? minutes-per-round) (<= 1 minutes-per-round 1440))
          [(str ":minutes-per-round must be a whole number from 1 to 1440, not " (pr-str minutes-per-round))])
        (when-not (try (LocalDateTime/parse (str start)) (catch Exception _ nil))
          [(str ":start must look like \"1904-10-15T08:00\", not " (pr-str start))]))))

(defn rounds-per-day [{:keys [minutes-per-round]}]
  (quot 1440 minutes-per-round))

(defn rounds-for
  "Whole rounds needed for `minutes` (at least 1)."
  [{:keys [minutes-per-round]} minutes]
  (max 1 (long (Math/ceil (/ minutes minutes-per-round)))))

(defn time-of
  "When `round` starts, as a LocalDateTime. Round 0 (setup) counts as round 1."
  ^LocalDateTime [{:keys [start minutes-per-round]} round]
  (.plusMinutes (LocalDateTime/parse start) (* minutes-per-round (dec (max 1 round)))))

(defn now
  "The time now in `world`: when its current round starts."
  ^LocalDateTime [world]
  (time-of (:clock world) (:round world)))

(defn minutes
  "How long `rounds` rounds last in `world`, in minutes."
  [world rounds]
  (* rounds (:minutes-per-round (:clock world))))

(defn rounds
  "Whole rounds needed for `minutes` in `world` (at least 1)."
  [world minutes]
  (rounds-for (:clock world) minutes))

(defn day-of
  "Which day `round` falls on, counting from 1 at the start, by the calendar
  date (days turn at midnight)."
  [clock round]
  (inc (.between java.time.temporal.ChronoUnit/DAYS
                 (.toLocalDate (LocalDateTime/parse (:start clock)))
                 (.toLocalDate (time-of clock round)))))

(defn round-of
  "The first round starting at or after the time `t`."
  [clock ^LocalDateTime t]
  (let [minutes (.toMinutes (Duration/between (LocalDateTime/parse (:start clock)) t))]
    (max 1 (inc (long (Math/ceil (/ minutes (double (:minutes-per-round clock)))))))))

(defn label
  "\"Saturday 15 October 1904, 09:30\""
  ([clock round] (label clock round nil))
  ([clock round pattern]
   (.format (time-of clock round) (if pattern (fmt pattern) long-format))))

(defn world-label
  "A time in this world's setting's clock format."
  [world round]
  (label (:clock world) round (settings/parameter world :clock :label)))

(defn short-label
  "\"09:30\" if `round` is on the same day as `today`, else \"Sun 07:00\",
  or in the clock's own :day-label pattern (a setting's, see
  manor.ruleset.init), such as \"d MMM HH:mm\"."
  [clock round today]
  (let [t (time-of clock round)]
    (.format t (if (= (.toLocalDate t) (.toLocalDate (time-of clock today)))
                 time-format
                 (fmt (:day-label clock default-day-label))))))

(defn short-time
  "When `round` is, as someone in `world` now would say it (`short-label`
  against the current round): \"09:30\" today, else \"Sun 07:00\"."
  [world round]
  (short-label (:clock world) round (:round world)))

(defn date-pattern
  "The pattern of a day's date in prose for this world's setting (its
  pack's :clock :date-label), by default \"EEEE d MMMM\" (\"Friday 21 October\")."
  [world]
  (or (settings/parameter world :clock :date-label) "EEEE d MMMM"))

(defn when-label
  "\"Friday 21 October at 19:00\" for `at` (a LocalDateTime), by the world's
  `date-pattern`."
  [world ^LocalDateTime at]
  (.format at (fmt (str (date-pattern world) " 'at' HH:mm"))))

(defn round-when-label
  "When `round` was, in full, so the text never changes as days pass (the
  provider's prompt cache can reuse it): \"Friday 21 October at 19:00\"."
  [world round]
  (when-label world (time-of (:clock world) round)))

(defn round-at
  "The first round after `round` that starts at or after the next `hh:mm`
  (e.g. \"07:00\"): the round in which someone who waits until then acts again."
  [clock round hh-mm]
  (let [now (time-of clock round)
        at (LocalTime/parse hh-mm)
        target (cond-> (.atTime (.toLocalDate now) at)
                 (not (.isAfter (.atTime (.toLocalDate now) at) now)) (.plusDays 1))
        minutes (.toMinutes (Duration/between now target))]
    (+ round (rounds-for clock minutes))))

(defn hh-mm?
  "Is `s` a time of day like \"07:00\"?"
  [s]
  (boolean (try (LocalTime/parse (str s)) (catch Exception _ nil))))

(defn open-now?
  "Is the world's time now within the hours [open close] (\"HH:mm\" each),
  the opening time included and the closing time not?"
  [world [open close]]
  (let [t (.toLocalTime (now world))]
    (and (not (.isBefore t (LocalTime/parse open))) (.isBefore t (LocalTime/parse close)))))
