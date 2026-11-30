(ns manor.judging.traversal
  "A walk can be stopped on the way (docs/traversal-design.md): the walk
  follows a path, a decision model (manor.io.decisions) gives for each
  candidate on it the probability that it stops the walker, and the first
  candidate along the path that does ends the walk there.

  So far: which candidates a path holds (`candidates`, `in-order`), and the
  reading of the probabilities. How they become a yes or no (`stops?`) and
  which candidate it is (`first-stopper`) are kept apart from everything
  else so they can change: another threshold, a roll, candidates weighed
  together."
  (:require [manor.core.custody :as custody]
            [manor.core.occupation :as occupation]
            [manor.core.physical :as physical]
            [manor.core.space :as space]
            [manor.world :as w]))

(defn- person-candidate?
  "Could `id` stop `walker` (rule 3.6): engaged in an activity, awake and
  attending (manor.core.occupation/engaged?), conscious and alive, and
  neither the walker nor in their `party`?"
  [world walker party id]
  (and (not= id walker)
       (not (party id))
       (not (w/dead? world id))
       (not (physical/unconscious? world id))
       (occupation/engaged? world id)))

(defn candidates
  "What could stop `walker` on `path` (what manor.core.space/walk-path
  gives: the places after the one left, ending with the destination): the
  places passed through, neither the one left nor the destination, that
  hold something, in path order, each {:place id :people [...] :connections
  []}. :people are the candidates there by id, each {:id :place :activity};
  :connections is for obstacles on the way, not collected yet. Pure."
  [world walker path]
  (let [party (set (:people (custody/party world walker)))]
    (vec (for [place (butlast path)
               :let [people (vec (for [id (sort (space/present world place))
                                       :when (person-candidate? world walker party id)]
                                   {:id id :place place :activity (:activity (w/busy world id))}))]
               :when (seq people)]
           {:place place :people people :connections []}))))

(defn in-order
  "The candidates of `candidates`'s places as one list, in the order met:
  along the path, and within a place people then connections. What
  `first-stopper` takes."
  [places]
  (vec (mapcat #(concat (:people %) (:connections %)) places)))

(defn stops?
  "Does a candidate stop the walker, given the `probability` (0 to 1) the
  decision model gave that it does? Anything over a half, for now."
  [probability]
  (> probability 0.5))

(defn first-stopper
  "The first of `candidates` that stops the walker, or nil if none does.
  `candidates` are in the order met: along the path, and within one place in
  the order listed. Each is a map with an :id, and `probabilities` maps each
  :id to the probability that it stops the walker. A candidate with no
  probability is an error, never taken as letting the walker by."
  [candidates probabilities]
  (first (filter (fn [{:keys [id] :as candidate}]
                   (let [p (get probabilities id)]
                     (when-not (number? p)
                       (throw (ex-info (str "No probability for the candidate " id) {:candidate candidate})))
                     (stops? p)))
                 candidates)))
