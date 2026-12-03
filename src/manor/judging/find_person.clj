(ns manor.judging.find-person
  "Finding someone within walking distance: `find-person {who}`, a query.
  The seeker describes who they want in their own words; the run's decision
  model (manor.io.decisions) says, from the people about (everyone in the
  seeker's walking area), whether `who` means one of them, which, and how
  likely they are to be found, and the engine rolls. Found, the reply says
  where they are, so the seeker can walk there; it moves no one. The
  decision model sees only what anyone could see of the people about (name,
  position, appearance, where they are and what they're doing), and the
  seeker's own context. Not found and no one meant get the same reply, so a
  failed roll gives nothing away."
  (:require [clojure.string :as str]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.rng :as rng]
            [manor.world :as w]))

(def max-who 80)

(def levels
  "The likelihood levels, lowest first: the score question's levels, in its
  template's order."
  ["impossible" "unlikely" "even" "likely" "certain"])

(def odds {"certain" 100 "likely" 75 "even" 50 "unlikely" 25 "impossible" 0})

(defn means?
  "Does `who` mean someone listed, given the probability `p` (0 to 1) the
  decision model gave that it does and `picked`, the probability its choice
  gave the person it picked (1.0 when only one is listed)? Both must be
  clear: the noul over a half and the pick over 0.7. Against the old chat
  judge's answers on a real run's 114 searches, the noul alone often said
  yes where the pick was spread over several people and the person meant
  wasn't about (docs/investigations/jev-cost-audit.md, 3.1)."
  [p picked]
  (and (> p 0.5) (> picked 0.7)))

;; ---------------------------------------------------------------------------
;; Who is about

(defn- title [world id] (:title (positions/position world id)))

(defn about
  "Everyone in `actor`'s walking area but them, the dead included, in id
  order, as the seeker knows the world (manor.knowledge/world-for): someone
  in a place they don't know is nowhere to them, so never found."
  [world actor]
  (let [known (knowledge/world-for world actor)
        area (space/area known (space/location-of known actor))]
    (sort (disj (into #{} (mapcat #(concat (space/present known %) (physical/dead-at known %))) area) actor))))

(defn- entry
  "What the judge is shown of `id`: only what anyone about could see or be told."
  [world id]
  (let [a (w/agent world id)
        place (:location a)
        busy (:busy a)]
    (into {} (remove (comp nil? val))
          {:id id :name (:name a) :position (title world id) :address-as (positions/addressed-as world id)
           :appearance (:appearance a) :place (:name (space/location world place) place)
           :doing (when-not (w/dead? world id) (:activity busy))
           :dead (when (w/dead? world id) true)})))

(defn- seeker
  "What the judge knows of the seeker: their own context, as their prompt has it."
  [world actor recent]
  (let [a (w/agent world actor)]
    (into {} (remove (comp nil? val))
          {:name (:name a) :position (title world actor) :nature (:persona a) :situation (:situation a)
           :place (:name (space/location world (:location a)))
           :sight (when-not (physical/can? world actor :sight) "can't see: searching by voice and touch")
           :notes (mapv #(select-keys % [:round :text]) (take-last 15 (:notes a)))
           :recent (vec recent)})))

;; ---------------------------------------------------------------------------
;; The decision

(defn- parse-score-template
  "A rendered score template as {:question :criteria}: lines beginning
  with `- ` are the levels, lowest first; the rest is the question."
  [path text]
  (let [lines (str/split-lines text)
        level? #(str/starts-with? (str/triml %) "- ")
        question (str/trim (str/join "\n" (remove str/blank? (remove level? lines))))
        criteria (mapv #(str/trim (subs (str/triml %) 2)) (filter level? lines))]
    (when (or (str/blank? question) (not= (count levels) (count criteria)))
      (throw (ex-info (str "Bad decision template " path ": expected a question and "
                           (count levels) " levels")
                      {:template path :question question :criteria criteria})))
    {:question question :criteria criteria}))

(defn questions
  "The questions about a `state` listing `people` (`entry`s): whether `who`
  means one of them (`:means`, a noul), which (`:person`, a choice over
  their ids, asked only when there are two or more), and how likely they
  are to be found (`:likelihood`, a score over `levels`)."
  [world people]
  (let [{:keys [question criteria]} (parse-score-template "decisions/find-person-likelihood.md"
                                                          (prompts/render world "decisions/find-person-likelihood.md" {}))]
    (cond-> {:means {:type :noul
                     :instructions (prompts/render world "decisions/find-person-means.md" {})
                     :criteria {:true (prompts/render world "decisions/find-person-means-true.md" {})
                                :false (prompts/render world "decisions/find-person-means-false.md" {})}}
             :likelihood {:type :score :instructions question :criteria criteria}}
      (< 1 (count people))
      (assoc :person {:type :choice
                      :instructions (prompts/render world "decisions/find-person-who.md" {})
                      :criteria (into (sorted-map)
                                      (for [{:keys [id name position]} people]
                                        [(keyword id) (str name (when position (str ", " position)))]))}))))

(defn request
  "The decision request for `actor`'s description `who`, with their `recent`
  lines: {:state :questions :people}, or nil when nobody is about (nobody
  can be meant, so nothing is asked). :people (the `entry`s) is for the
  mock and for reading the answers; it isn't sent."
  [world actor {:keys [who recent]}]
  (let [people (mapv #(entry world %) (about world actor))]
    (when (seq people)
      {:state {:seeker (seeker world actor recent) :who who :people people}
       :questions (questions world people)
       :people people})))

(defn level
  "The likelihood level the decision model's `score` answer gives most
  probability to (its :probabilities, keyed by level index). The most
  probable level, not the mean score rounded: a confident \"certain\" still
  spreads a little probability lower, which would otherwise pull it down."
  [{:keys [probabilities score]}]
  (let [index (if (seq probabilities)
                (parse-long (name (key (apply max-key val (sort-by key probabilities)))))
                (Math/round (double score)))]
    (nth levels (-> index (max 0) (min (dec (count levels)))))))

(defn verdict
  "What the checked `answers` mean, for the `people` asked about:
  {:person id :likelihood level :means p :picked q :score s} when `who`
  means one of them (`means?`), else {:nobody true :means p}."
  [people answers]
  (let [p (get-in answers [:means :noul])
        {:keys [choice probabilities]} (:person answers)
        id (if (= 1 (count people)) (:id (first people)) (some-> choice name))
        picked (if (= 1 (count people)) 1.0 (double (or (get probabilities choice) 0)))]
    (if (and (means? p picked) (some #{id} (map :id people)))
      {:person id :likelihood (level (:likelihood answers)) :means p :picked picked
       :score (get-in answers [:likelihood :score])}
      {:nobody true :means p})))

(defn- bare [s] (str/replace (str/trim (str/lower-case (str s))) #"^(a|an|the)\s+" ""))

(defn mock-answers
  "A stand-in decision model's answers to a find-person request (its :ctx
  holding :who and :people): someone listed whose id, name or surname `who`
  contains is meant and certain to be found; otherwise nobody."
  [{:keys [ctx]}]
  (let [{:keys [who people]} ctx
        text (bare who)
        mentions? #(and (not (str/blank? %)) (str/includes? text (str/lower-case %)))
        surname #(last (str/split (str/trim (str %)) #"\s+"))
        match (first (filter #(or (mentions? (:id %)) (mentions? (:name %)) (mentions? (surname (:name %)))) people))]
    (cond-> {:means {:type :noul :noul (if match 1.0 0.0)}
             :likelihood {:type :score :score (if match (dec (count levels)) 0) :confidence 1.0
                          :probabilities {(keyword (str (if match (dec (count levels)) 0))) 1.0}}}
      (and match (< 1 (count people)))
      (assoc :person {:type :choice :choice (keyword (:id match)) :confidence 1.0
                      :probabilities {(keyword (:id match)) 1.0}}))))

;; ---------------------------------------------------------------------------
;; The action

(defn- seek!
  "Ask the decision model whom `who` means and how likely they are to be
  found (`request`, `verdict`): nobody about means nobody, with no call."
  [world actor {:keys [who]} {:keys [decide recent]}]
  (if-let [{:keys [state questions people]} (request world actor {:who who :recent (recent)})]
    (verdict people (decide "decision/find-person" state questions {:kind :find-person :who who :people people}))
    {:nobody true}))

(defn- sought-events
  "The search, decided: the decision model's odds, the seeded roll and the
  outcome. Someone no longer about when it's decided isn't found. The
  decision's own numbers (`:means`, the probability `who` means someone,
  `:picked`, the pick's probability, and the likelihood's `:score`) are
  kept for reading runs."
  [world actor {:keys [who]} {:keys [person likelihood means picked score]}]
  (let [seq (inc (:seq world))
        roll (rng/roll world [:find-person seq] 100)
        found? (and person (some #{person} (about world actor)) (< roll (odds likelihood)))]
    [{:type :people/sought :actor actor :visible-to #{actor}
      :data (cond-> {:who who :outcome (if found? :found :not-found)}
              (number? means) (assoc :means means)
              person (assoc :person person :likelihood likelihood :picked picked :score score
                            :roll roll :roll-key [:find-person seq])
              found? (assoc :at (space/location-of world person)))}]))

(defmethod narrate/describe :people/sought [{:keys [actor data]} names]
  (if (= :found (:outcome data))
    (str (narrate/who names actor) " looks for " (narrate/who names (:person data))
         " and finds them in the " (str/lower-case (narrate/place names (:at data))) ".")
    (str (narrate/who names actor) " looks about for " (:who data) " but doesn't find them.")))

(defn- sought-reply
  [world actor {:keys [who]} {:keys [events]}]
  (let [{:keys [outcome person at]} (:data (last events))
        here (space/location-of world actor)]
    (cond
      (not= :found outcome) (str "You look about for " who " but don't find them.")
      (= at here) (str (:name (w/agent world person)) " (" person ") is here with you.")
      :else (let [doing (when-not (w/dead? world person) (:activity (w/busy world person)))]
              (str (:name (w/agent world person)) " (" person ") is in the "
                   (:name (space/location world at)) " (" at ")"
                   (cond (w/dead? world person) ", dead"
                         doing (str ", " doing))
                   ". To go there, walk to " at ".")))))

(def action
  {:name :find-person
   :kind :query :per-turn 1
   :doc (prompts/doc "docs/find-person.md" {:max-who max-who})
   :args [:map [:who [:string {:min 1 :max max-who}]]]
   :available? (fn [world actor] (some? (space/location-of world actor)))
   :valid? (fn [world actor _]
             (when-not (space/location-of world actor) "you can't look for anyone while travelling"))
   :query-fn seek!
   :on-result sought-events
   :reply sought-reply})
