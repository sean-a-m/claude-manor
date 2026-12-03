(ns manor.weather-test
  "The outdoor weather (manor.weather, docs/weather-design.md, phase 1): the
  hour for a time, the sun, the words in each pack's units, and the world
  file's :meta :weather. On test/fixtures/weather-source.edn and
  test/fixtures/weather.edn; the words are read from the packs' data, never
  written here."
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.core.items.work :as item-work]
            [manor.core.worldfile :as worldfile]
            [manor.engine :as e]
            [manor.engine.prompt :as prompt]
            [manor.format :as fmt]
            [manor.judging.scene :as item-judge]
            [manor.prompts :as prompts]
            [manor.settings :as settings]
            [manor.test-support :as support]
            [manor.weather :as weather])
  (:import (java.time LocalDateTime)))

(use-fixtures :once support/with-runs)

(def source "test/fixtures/weather-source.edn")

(def fixture-weather {:source source :lat 52.3 :lon -0.9 :utc-offset "+00:00"})

(defn- world
  "A bare world at `start` with `minutes` rounds, at `round`, with the
  fixture's weather (`w` merged over it) and the pack at `pack-path`, if any."
  [start & [{:keys [minutes round w pack-path]}]]
  (cond-> {:clock {:start start :minutes-per-round (or minutes 30)}
           :round (or round 1)
           :state {:weather (merge fixture-weather w)}}
    pack-path (assoc-in [:state :setting-pack] (settings/load-pack pack-path))))

(defn- hour-of [t utc-offset] (weather/hour-index 1950 utc-offset (LocalDateTime/parse t)))

(defn- temp-at
  "The fixture's temperature at hour `i` of the year."
  [i]
  (first (get-in (weather/load-source source) [:hours i])))

(deftest the-hour-for-a-time
  (testing "the same month, day and hour of the analog year, in UTC"
    (is (= 0 (hour-of "1904-01-01T00:00" "+00:00")))
    (is (= (+ (* 24 352) 8) (hour-of "1904-12-19T08:59" "+00:00")))
    (is (= (+ (* 24 352) 0) (hour-of "1904-12-19T08:00" "+08:00")) "eight hours ahead of UTC"))
  (testing "29 February reads 28 February; 1 March follows it"
    (is (= (hour-of "1903-02-28T10:00" "+00:00") (hour-of "1904-02-29T10:00" "+00:00")))
    (is (= (+ (* 24 59) 10) (hour-of "1904-03-01T10:00" "+00:00")) "a leap year's 1 March is the analog's"))
  (testing "the change of year: an offset that crosses midnight on 1 January reads 31 December"
    (is (= (+ (* 24 364) 23) (hour-of "1905-01-01T07:00" "+08:00")))
    (is (= (- 8760 1) (hour-of "1904-12-31T23:30" "+00:00"))))
  (testing "a leap analog year: 29 February reads its 28 February, and its own 29 February is skipped"
    (is (= (+ (* 24 58) 10) (weather/hour-index 1952 "+00:00" (LocalDateTime/parse "1904-02-29T10:00"))))
    (is (= (+ (* 24 60) 10) (weather/hour-index 1952 "+00:00" (LocalDateTime/parse "1905-03-01T10:00"))))))

(deftest the-hour-the-world-reads
  (testing "no :weather, no hour, no sun and no line"
    (let [bare {:clock {:start "1904-12-19T08:00" :minutes-per-round 30} :round 1 :state {}}]
      (is (nil? (weather/at bare)))
      (is (nil? (weather/sun bare)))
      (is (nil? (weather/line bare)))))
  (testing "rounds of 30 minutes: two rounds share an hour"
    (let [r1 (weather/at (world "1904-12-19T08:00"))
          r2 (weather/at (world "1904-12-19T08:00" {:round 2}))
          r3 (weather/at (world "1904-12-19T08:00" {:round 3}))]
      (is (= (temp-at (+ (* 24 352) 8)) (:temp r1)))
      (is (= r1 r2))
      (is (= (temp-at (+ (* 24 352) 9)) (:temp r3)))))
  (testing "rounds of 10 minutes: six rounds share an hour"
    (is (= (temp-at (+ (* 24 352) 8)) (:temp (weather/at (world "1904-12-19T08:00" {:minutes 10 :round 6})))))
    (is (= (temp-at (+ (* 24 352) 9)) (:temp (weather/at (world "1904-12-19T08:00" {:minutes 10 :round 7}))))))
  (testing "rounds of a day: each round reads the next day at the same hour"
    (is (= (temp-at (+ (* 24 364) 12)) (:temp (weather/at (world "1904-12-19T12:00" {:minutes 1440 :round 13})))))
    (is (= (temp-at 12) (:temp (weather/at (world "1904-12-19T12:00" {:minutes 1440 :round 14}))))
        "round 14 is 1 January of the next year"))
  (testing "the fields are named by the source's :fields"
    (is (= (set (:fields (weather/load-source source)))
           (set (keys (weather/at (world "1904-12-19T08:00")))))))
  (testing "an hour the source lacks reads as none"
    (is (nil? (weather/at (world "1904-06-01T12:00"))))))

(deftest the-sun
  (testing "sunrise before sunset, roughly where expected in an English December"
    (let [{:keys [sunrise sunset light]} (weather/sun (world "1904-12-19T12:00"))]
      (is (= :daylight light))
      (is (neg? (compare sunrise sunset)))
      (is (str/starts-with? sunrise "08:"))
      (is (str/starts-with? sunset "15:"))))
  (testing "dark at midnight, dawn before sunrise, dusk after sunset"
    (is (= :dark (:light (weather/sun (world "1904-12-19T00:00")))))
    (is (= :dawn (:light (weather/sun (world "1904-12-19T07:45")))))
    (is (= :dusk (:light (weather/sun (world "1904-12-19T16:15"))))))
  (testing "the offset moves the times: the same instant, local clock eight hours on"
    (let [utc (weather/sun (world "1904-06-21T12:00" {:w {:lat 39.9 :lon 116.4}}))
          beijing (weather/sun (world "1904-06-21T12:00" {:w {:lat 39.9 :lon 116.4 :utc-offset "+08:00"}}))]
      (is (= :daylight (:light beijing)))
      (is (not= (:sunrise utc) (:sunrise beijing)))))
  (testing "polar night and polar day give no times and don't fail"
    (let [night (weather/sun (world "1904-12-19T12:00" {:w {:lat 80}}))
          day (weather/sun (world "1904-06-21T00:00" {:w {:lat 80}}))]
      (is (= {:light :dark} night))
      (is (= {:light :daylight} day))))
  (testing "1784 works as well as any other year"
    (is (:sunrise (weather/sun (world "1784-10-20T12:00" {:w {:lat 39.9 :lon 116.4 :utc-offset "+08:00"}}))))))

(defn- line-at
  "The line at the fixture's 19 December, 08:00, in the pack at `pack-path`
  (none: the defaults)."
  [pack-path]
  (weather/line (world "1904-12-19T08:00" {:pack-path pack-path})))

(deftest the-words-in-each-packs-units
  (let [hour (weather/at (world "1904-12-19T08:00"))
        celsius (:temp hour)
        cm (* 100 (:snow-depth hour))]
    (testing "a pack without weather.edn: Celsius and centimetres"
      (let [words (weather/words (world "1904-12-19T08:00" {:pack-path "settings/test"}))
            line (line-at "settings/test")]
        (is (= :celsius (get-in words [:units :temperature])))
        (is (str/includes? line (prompts/fill "t" (get-in words [:temperature-units :celsius :text])
                                              {:n (Math/round (double celsius))})))
        (is (str/includes? line (weather/depth words cm)))
        (is (str/includes? line (get-in words [:depth-units :cm :plural])))))
    (testing "england-1904: Fahrenheit and inches"
      (let [words (weather/words (world "1904-12-19T08:00" {:pack-path "settings/england-1904"}))
            line (line-at "settings/england-1904")]
        (is (str/includes? line (prompts/fill "t" (get-in words [:temperature-units :fahrenheit :text])
                                              {:n (Math/round (+ 32 (* 1.8 celsius)))})))
        (is (str/includes? line (weather/depth words cm)))
        (is (some #(str/includes? line %) (vals (select-keys (get-in words [:depth-units :inch]) [:singular :plural]))))))
    (testing "qing-palace: the temperature in words only, snow lying in cun and fen"
      (let [words (weather/words (world "1904-12-19T08:00" {:pack-path "settings/qing-palace"}))
            line (line-at "settings/qing-palace")
            band (:word (first (filter #(< celsius (:below % ##Inf)) (:temperature words))))]
        (is (= band (weather/temperature words celsius)))
        (is (str/includes? line band))
        (doseq [{:keys [text scale offset]} (vals (:temperature-units words))]
          (is (not (str/includes? line (prompts/fill "t" text {:n (Math/round (double (+ offset (* scale celsius))))})))
              "no number in any scale"))
        (is (str/includes? line (weather/depth words cm)))
        (is (some #(str/includes? (weather/depth words cm) (:name %))
                  (get-in words [:depth-units :cun :components])))))
    (testing "a world without a pack snapshot is England's, as every pack-less world is"
      (is (= (weather/words {}) (settings/load-weather settings/default-path))))
    (testing "a pack snapshot from before weather words reads the defaults"
      (is (= (settings/load-weather nil) (weather/words {:state {:setting-pack {:id "old"}}}))))))

(deftest the-words-from-the-bands
  (let [words (settings/load-weather nil)
        band-word (fn [bands v] (some #(when (< v (:below % ##Inf)) %) bands))]
    (testing "temperature: the first band the value is below, the last one above them all"
      (doseq [c [-12 -3 2 8 13 18 23 31]]
        (is (str/includes? (weather/temperature words c) (:word (band-word (:temperature words) c))))))
    (testing "sky from the code, or from the cloud when the code is precipitation"
      (is (= (get-in words [:sky :codes 45]) (weather/sky words {:code 45 :cloud 100})))
      (is (= (:word (band-word (get-in words [:sky :cloud]) 95)) (weather/sky words {:code 71 :cloud 95}))))
    (testing "precipitation: none for a dry code; the kind and strength otherwise"
      (is (nil? (weather/precipitation words {:code 3 :precip 0.0})))
      (let [p (weather/precipitation words {:code 63 :precip 5.0})]
        (is (str/includes? p (:word (last (get-in words [:precipitation :strength])))))))
    (testing "wind: its band, its compass direction and the gusts only when much stronger"
      (let [dirs (get-in words [:wind :directions])]
        (is (str/includes? (weather/wind words {:wind 12 :gust 15 :wind-dir 45}) (nth dirs 1)))
        (is (str/includes? (weather/wind words {:wind 12 :gust 15 :wind-dir 350}) (nth dirs 0)))
        (is (= (weather/wind words {:wind 12 :gust 15 :wind-dir 45})
               (weather/wind words {:wind 12 :gust 18 :wind-dir 45}))
            "gusts not much stronger aren't mentioned")
        (is (not= (weather/wind words {:wind 30 :gust 60 :wind-dir 45})
                  (weather/wind words {:wind 30 :gust 31 :wind-dir 45})))))
    (testing "snow lying: only when there is any, and at least one unit when there is"
      (let [dry (weather/describe words {:temp 1.0 :snow-depth 0.0 :code 3 :wind 3} {:light :dark})
            snowy (weather/describe words {:temp 1.0 :snow-depth 0.001 :code 3 :wind 3} {:light :dark})]
        (is (not (str/includes? dry (weather/depth words 1))))
        (is (str/includes? snowy (weather/depth words 0.1)))))))

(deftest a-pack-can-reword-the-bands
  (let [words (#'settings/deep-merge (settings/load-weather nil)
                                     {:temperature [{:below 0 :word "nippy"} {:word "balmy"}]})]
    (is (str/includes? (weather/temperature words -3) "nippy"))
    (is (str/includes? (weather/temperature words 30) "balmy"))
    (is (= (get-in (settings/load-weather nil) [:units]) (:units words)) "the rest is kept")))

(deftest the-world-files-weather
  (let [wf (worldfile/read-file "test/fixtures/weather.edn")
        problems (fn [w] (worldfile/problems (assoc-in wf [:meta :weather] w)))]
    (testing "the fixture is fine, and a world without :weather has nothing to check"
      (is (empty? (worldfile/problems wf)))
      (is (empty? (worldfile/problems (update wf :meta dissoc :weather)))))
    (testing "a missing source, a latitude out of range, a bad offset and a malformed key are reported"
      (is (= 1 (count (problems (assoc fixture-weather :source "weather/nowhere.edn")))))
      (is (= 1 (count (problems (assoc fixture-weather :lat 95)))))
      (is (= 1 (count (problems (assoc fixture-weather :lon "west")))))
      (is (= 1 (count (problems (assoc fixture-weather :utc-offset "GMT+eight")))))
      (is (= 1 (count (problems "weather/northants-1950.edn")))))))

(deftest a-run-carries-the-weather-and-reads-the-line
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :gm :off
                                     :world-file "test/fixtures/weather.edn" :leave-out []
                                     :run-id (str (gensym "weather-"))})]
    (try
      (let [w (e/world run)
            meta-weather (get-in (worldfile/read-file "test/fixtures/weather.edn") [:meta :weather])]
        (is (= meta-weather (weather/settings w)) "copied into state at start")
        (is (= (temp-at (+ (* 24 352) 8)) (:temp (weather/at w))))
        (is (string? (weather/line w))))
      (finally (e/stop-run run)))))

(deftest the-shipped-sources-are-whole-years
  (doseq [path ["weather/northants-1950.edn" "weather/beijing-1953.edn"]
          :let [{:keys [fields hours year]} (weather/load-source path)]]
    (testing path
      (is (= (* 24 (.length (java.time.Year/of year))) (count hours)))
      (is (every? #(= (count fields) (count %)) hours))
      (is (some #{:snow-depth} fields)))))

;; ---------------------------------------------------------------------------
;; The line in prompts (phase 2)

(defn- without
  "`text` with each of `parts` taken out once."
  [text parts]
  (reduce #(str/replace-first %1 %2 "") text parts))

(deftest the-line-in-agent-gm-and-scene-judge-requests
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true :gm :off
                                     :world-file "test/fixtures/weather.edn" :leave-out []
                                     :run-id (str (gensym "weather-prompts-"))})]
    (try
      (let [world (e/world run)
            sc (:scenario run)
            evs (e/events run)
            bare (update world :state dissoc :weather)
            now (prompts/render world "weather/now.md" {:weather (weather/line world)})
            agent (fn [w] (prompt/agent-messages sc w evs "tull" {}))
            gm (fn [w] (prompt/gm-messages sc w evs ["test"] {}))
            job (item-work/act-job world "tull" {:on [] :doing "sweeping the yard"})
            judge (fn [w] (:messages (item-judge/judge-request sc w job {:minutes 0 :luck 50 :recent []})))
            judge-now (prompts/render world "judges/scene-weather.md" {:weather (weather/line world)})]
        (testing "the line is filled from the fixture source"
          (is (str/includes? now (weather/temperature (weather/words world) (:temp (weather/at world))))))
        (testing "agents: in the user message, after the time and before the view; never in the system message"
          (let [[system user] (agent world)]
            (is (not (str/includes? (:content system) now)))
            (is (str/includes? (:content user) now))
            (is (< (str/index-of (:content user) "# Now: ")
                   (str/index-of (:content user) now)
                   (str/index-of (:content user) "## Your view")))))
        (testing "the GM: in the user message, after the time"
          (let [[system user] (gm world)]
            (is (not (str/includes? (:content system) now)))
            (is (< (str/index-of (:content user) "# Now: ") (str/index-of (:content user) now)))))
        (testing "the scene judge: after the time, in the user message"
          (let [[system user] (judge world)]
            (is (not (str/includes? (:content system) judge-now)))
            (is (< (str/index-of (:content user) "- Time: ") (str/index-of (:content user) judge-now)))))
        (testing "a world without weather: the requests are those with the line taken out, nothing else"
          (is (= (agent bare) (update-in (agent world) [1 :content] without [(str "\n" now)])))
          (is (= (gm bare) (update-in (gm world) [1 :content] without
                                      [(str "\n\n" now)
                                       ;; the GM's world state shows the state, :weather too
                                       (str "\"weather\":" (fmt/->json (weather/settings world)) ",")])))
          (is (= (judge bare) (update-in (judge world) [1 :content] without [(str judge-now "\n")]))))
        (testing "the recent weather follows the line when the state has it, and nowhere without weather"
          (let [text "LATELY-TEXT"
                lately (assoc-in world [:state :weather :lately] text)
                lately-line (prompts/render world "weather/lately.md" {:lately text})
                judge-lately (prompts/render world "judges/scene-weather-lately.md" {:lately text})]
            (is (str/includes? (:content (second (agent lately))) (str now "\n" lately-line)))
            (is (str/includes? (:content (second (gm lately))) (str now "\n" lately-line)))
            (is (str/includes? (:content (second (judge lately))) (str judge-now "\n" judge-lately)))
            (is (= (agent bare) (agent (assoc-in bare [:state :weather :lately] text))))))
        (testing "a scenario's own :weather state without a source is not weather"
          (let [other (assoc-in bare [:state :weather] {:tmax 18.0 :desc "fair"})]
            (is (nil? (weather/line other)))
            (is (= (:content (second (agent bare))) (:content (second (agent other))))))))
      (finally (e/stop-run run)))))
