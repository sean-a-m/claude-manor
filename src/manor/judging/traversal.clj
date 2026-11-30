(ns manor.judging.traversal
  "A walk can be stopped on the way (docs/traversal-design.md): the walk
  follows a path, a decision model (manor.io.decisions) gives for each
  candidate on it the probability that it stops the walker, and the first
  candidate along the path that does ends the walk there.

  So far only the reading of those probabilities is here. How they become a
  yes or no (`stops?`) and which candidate it is (`first-stopper`) are kept
  apart from everything else so they can change: another threshold, a roll,
  candidates weighed together.")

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
