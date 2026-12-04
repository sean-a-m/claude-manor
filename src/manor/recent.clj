(ns manor.recent
  "What someone saw lately, as the lines a prompt shows: which events are
  in the window, who could see them, and their narration with its time.
  Shared by agents' prompts (manor.engine.prompt) and by the judges that read what
  a character has just seen."
  (:require [clojure.string :as str]
            [manor.clock :as clock]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.world :as w]))

(def ^:private round-markers #{:round/started :round/ended})

(defn- window
  "The latest of `xs` to show: at least `n` (all of them if there are fewer)
  and fewer than 2n. The first one shown moves on only every `n` new ones, so
  between those jumps the window just grows at its end, and a prompt that
  holds it starts the same way as the last one (the provider's prompt cache
  can reuse it)."
  [n xs]
  (let [extra (- (count xs) n)]
    (cond (not (pos? n)) ()
          (pos? extra) (drop (* n (quot extra n)) xs)
          :else xs)))

(defn visible-events
  "The latest events `viewer` can see, oldest first: at least the last `n`
  and fewer than 2n (see `window`). Usage bookkeeping is never shown to
  agents. With `hide-rounds?`, round start and end markers are left
  out too (every line carries its time)."
  ([events viewer n] (visible-events events viewer n false))
  ([events viewer n hide-rounds?]
   (->> events
        (filter #(and (w/visible-to? % viewer)
                      (not= :llm/usage (:type %))
                      (not (and hide-rounds? (round-markers (:type %))))))
        (window n))))

(defn stamp
  "Line prefix for something that happened in `round`: [09:30]."
  [world round]
  (str "[" (clock/short-time world round) "]"))

(defn event-lines
  "`events` as one text, a stamped narrated line each, or \"(nothing yet)\"."
  [world events names]
  (if (seq events)
    (str/join "\n" (map #(str (stamp world (:round %)) " " (narrate/describe % names)) events))
    "(nothing yet)"))

(defn shared-lines
  "At most ten narrated lines `actor` saw in `events`, excluding events only
  they saw. Use the same visibility and narration as their prompt."
  [world events actor]
  (let [shared (->> (visible-events events actor (count events) true)
                    (remove (fn [{audience :visible-to}]
                              (and (set? audience) (empty? (disj audience actor)))))
                    (take-last 10))]
    (if (seq shared)
      (vec (take-last 10 (str/split-lines (event-lines world shared (narrate/names world)))))
      [])))

(defn scene-lines
  "At most ten narrated lines the worker saw since this job began, excluding
  worker-only events (see `shared-lines`)."
  [world events {:keys [id actor]}]
  (let [since (rest (drop-while #(not (and (= :item/work-begun (:type %))
                                        (= id (get-in % [:data :id])))) events))]
    (shared-lines world (vec since) actor)))

(defn narrated-lines
  "`events` as the stamped lines a prompt shows, whoever saw them."
  [world events]
  (if (seq events)
    (str/split-lines (event-lines world events (narrate/names world)))
    []))

(defn lines
  "At most `n` (default ten) narrated lines `actor` saw last, as their prompt
  shows them: their own view, for a judge reading what they mean (the
  invitation judge, the finder)."
  ([world events actor] (lines world events actor 10))
  ([world events actor n]
   (vec (take-last n (narrated-lines world (take-last n (visible-events events actor n true)))))))

(defn lines-since
  "At most `n` narrated lines `viewer` saw in `events` from round `round`
  on, the latest, as their prompt shows them (their own view, stamped with
  the time, usage and round markers left out): what someone has lately
  seen, for a decision about them (manor.judging.traversal)."
  [world events viewer round n]
  (->> (visible-events events viewer (count events) true)
       (filter #(>= (:round % 0) round))
       (narrated-lines world)
       (take-last n)
       vec))

(defn seen-lines
  "What `viewer` saw others do in `events`: a line each (unstamped) for
  those visible to them and not their own, usage and system records left
  out, named as they know `world` (manor.knowledge/world-for). What an
  asker saw of the answers they were given."
  [world events viewer]
  (let [names (narrate/names (knowledge/world-for world viewer))]
    (->> events
         (filter #(w/visible-to? % viewer))
         (remove #(or (= :llm/usage (:type %)) (= :system (:visible-to %)) (= viewer (:actor %))))
         (mapv #(narrate/describe % names)))))
