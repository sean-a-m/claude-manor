(ns manor.tools.feed
  "The panel's event feed in pages, so a long run never puts every event in
  the browser at once. Events group into days: in-world dates with a clock,
  else blocks of `block-rounds` rounds. A day's events are shown newest
  first, `page-size` to a page. Pure: it takes the world and the events
  already filtered for the viewer."
  (:require [manor.clock :as clock])
  (:import (java.time.format DateTimeFormatter)
           (java.util Locale)))

(def page-size 400)
(def block-rounds 48)

(defn- day-key-fn
  "A function from a round to its day's key: a LocalDate with a clock, else
  the block number. Memoised per call, since many events share a round."
  [world]
  (memoize (if-let [c (:clock world)]
             #(.toLocalDate (clock/time-of c %))
             #(quot (dec (max 1 %)) block-rounds))))

(defn day-label [world k]
  (if (:clock world)
    (.format k (DateTimeFormatter/ofPattern (str (clock/date-pattern world) " yyyy") Locale/ENGLISH))
    (str "rounds " (inc (* k block-rounds)) "–" (* (inc k) block-rounds))))

(defn- days
  "The events grouped by day, oldest day first: [{:key :label :events}].
  Events are in round order, so each day is one run of them."
  [world events]
  (let [k (day-key-fn world)]
    (vec (for [grp (partition-by #(k (or (:round %) 0)) events)
               :let [dk (k (or (:round (first grp)) 0))]]
           {:key (str dk) :label (day-label world dk) :events grp}))))

(defn- parse-page [s]
  (or (some-> s parse-long (max 1)) 1))

(defn select
  "The page of the feed asked for by `day` (a day's :key, nil for the
  latest) and `page` (1 is the newest of that day). Returns :days (each
  :key, :label, :count), the chosen :day key, :page, :pages, :events
  (newest first) and :live? (the latest day's newest page)."
  [world events {:keys [day page]}]
  (let [ds (days world events)
        i (or (first (keep-indexed (fn [i d] (when (= day (:key d)) i)) ds))
              (dec (count ds)))
        d (get ds i)
        evs (vec (reverse (:events d)))
        pages (max 1 (long (Math/ceil (/ (count evs) (double page-size)))))
        p (min (parse-page page) pages)]
    {:days (mapv #(-> % (assoc :count (count (:events %))) (dissoc :events)) ds)
     :day (:key d)
     :prev-day (:key (get ds (dec i)))
     :next-day (:key (get ds (inc i)))
     :page p
     :pages pages
     :events (subvec evs (min (count evs) (* (dec p) page-size)) (min (count evs) (* p page-size)))
     :live? (and (= i (dec (count ds))) (= 1 p))}))
