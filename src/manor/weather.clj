(ns manor.weather
  "The outdoor weather, hour by hour, from an analog year of real data
  (docs/archived/weather-design.md). Read only: it changes no state and drives no
  mechanic, and a world without weather has none.

  A world has weather when its state holds the world file's :meta :weather,

    {:source \"weather/northants-1950.edn\" :lat 52.3 :lon -0.9 :utc-offset \"+00:00\"}

  `:source` is a source file (resources/weather/, written by
  dev/weather_fetch.clj): one row of numbers per hour of the analog year in
  UTC, its columns named by `:fields`. `:hours` is a vector from hour 0
  (1 January 00:00), or a map from hour of the year to row for a source that
  holds only some hours (a test fixture). The world's local time, at its fixed
  `:utc-offset`, is turned into UTC and read on the same month, day and hour
  of the analog year; 29 February reads 28 February.

  The words come from the setting pack's :weather (resources/weather.edn with
  the pack's weather.edn merged over it, see manor.settings/load-weather):
  the bands, the units numbers are written in, and the line's templates.
  Prompts show it with `lines`, rendered from templates for their audience,
  with the recent weather (`lately`) when the state has it.

  The recent weather is written once a game day by a model at run time
  (section 6a): `summary-due` says whether today's is still to write,
  `summary-request` and `summary-check` are the checked call the engine
  makes from a seven-day `digest`, and the :weather/summarised and
  :weather/summary-failed events keep it (or its absence) for the day."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [malli.json-schema :as mjs]
            [manor.actions :as a]
            [manor.adjudication :as adjudication]
            [manor.clock :as clock]
            [manor.format :as fmt]
            [manor.narrate :as n]
            [manor.prompts :as prompts]
            [manor.settings :as settings]
            [manor.world :as w])
  (:import (java.time LocalDate LocalDateTime ZoneOffset)
           (java.time.format DateTimeFormatter)
           (java.util Locale)
           (org.shredzone.commons.suncalc SunPosition SunTimes)))

;; ---------------------------------------------------------------------------
;; The source and the world's settings

(defn- source-url
  "Where the source `path` is: a classpath resource, else a file."
  [path]
  (or (io/resource path)
      (let [f (io/file path)] (when (.isFile f) f))))

(def load-source
  "The source file at `path` (a classpath resource or a file) as data, read
  once. Throws if there's none."
  (memoize
   (fn [path]
     (let [url (or (source-url path) (throw (ex-info (str "no weather source " path) {:source path})))]
       (edn/read-string (slurp url))))))

(defn settings
  "The world's weather, {:source :lat :lon :utc-offset}, or nil. Only a map
  with a source counts: a scenario of its own may keep something else under
  [:state :weather] (the village keeps its daily weather there)."
  [world]
  (let [w (get-in world [:state :weather])]
    (when (string? (:source w)) w)))

(defn problems
  "What's wrong with a world file's :meta :weather, readably (empty if fine):
  its shape only, that the source exists, latitude and longitude are in
  range and the offset parses."
  [{:keys [source lat lon utc-offset] :as w}]
  (if-not (map? w)
    [":weather must be a map {:source :lat :lon :utc-offset}"]
    (concat
     (when-not (and (string? source) (source-url source))
       [(str ":weather :source " (pr-str source) " is not a file or on the classpath")])
     (when-not (and (number? lat) (<= -90 lat 90))
       [(str ":weather :lat must be a number from -90 to 90, not " (pr-str lat))])
     (when-not (and (number? lon) (<= -180 lon 180))
       [(str ":weather :lon must be a number from -180 to 180, not " (pr-str lon))])
     (when-not (try (ZoneOffset/of (str utc-offset)) (catch Exception _ nil))
       [(str ":weather :utc-offset must look like \"+00:00\", not " (pr-str utc-offset))]))))

(defn- offset ^ZoneOffset [w] (ZoneOffset/of (str (:utc-offset w))))

;; ---------------------------------------------------------------------------
;; The hour

(defn hour-index
  "The hour of the analog `year` (0 = 1 January 00:00 UTC) that covers the
  local time `t` at the offset `utc-offset`: the same month, day and hour in
  UTC, with 29 February read as 28 February."
  [year utc-offset ^LocalDateTime t]
  (let [utc (.toLocalDateTime (.withOffsetSameInstant (.atOffset t (ZoneOffset/of (str utc-offset))) ZoneOffset/UTC))
        month (.getMonthValue utc)
        day (cond-> (.getDayOfMonth utc) (and (= 2 month) (= 29 (.getDayOfMonth utc))) dec)]
    (+ (* 24 (dec (.getDayOfYear (LocalDate/of (int year) month (int day)))))
       (.getHour utc))))

(defn at
  "The hour that covers the world's time now, {field value} by the source's
  :fields, or nil when the world has no weather (or the source lacks that hour)."
  [world]
  (when-let [w (settings world)]
    (let [{:keys [year fields hours]} (load-source (:source w))]
      (some->> (get hours (hour-index year (:utc-offset w) (clock/now world)))
               (zipmap fields)))))

;; ---------------------------------------------------------------------------
;; The sun

(def ^:private time-format (DateTimeFormatter/ofPattern "HH:mm"))

(def ^:private visible-horizon
  "The sun's altitude, in degrees, at sunrise and sunset (its upper edge on
  the horizon, with refraction)."
  -0.833)

(def ^:private civil-twilight -6.0)

(defn- altitude [w ^java.time.ZonedDateTime at]
  (.getAltitude (-> (SunPosition/compute) (.on at) (.at (double (:lat w)) (double (:lon w))) (.execute))))

(defn sun
  "Today's sun at the world's place and time: {:light :daylight, :dawn,
  :dusk or :dark, :sunrise \"08:14\" :sunset \"15:53\"}, the times in the
  world's local time and left out when the sun doesn't rise or set today
  (polar day or night). Nil when the world has no weather."
  [world]
  (when-let [w (settings world)]
    (let [zone (offset w)
          now (.atZone (clock/now world) zone)
          times (-> (SunTimes/compute) (.on (.atStartOfDay (.toLocalDate now) zone))
                    (.at (double (:lat w)) (double (:lon w))) (.oneDay) (.execute))
          alt (altitude w now)
          rising? (> (altitude w (.plusMinutes now 10)) alt)
          fmt (fn [^java.time.ZonedDateTime t] (when t (.format (.withZoneSameInstant t zone) time-format)))]
      (cond-> {:light (cond (> alt visible-horizon) :daylight
                            (> alt civil-twilight) (if rising? :dawn :dusk)
                            :else :dark)}
        (.getRise times) (assoc :sunrise (fmt (.getRise times)))
        (.getSet times) (assoc :sunset (fmt (.getSet times)))))))

;; ---------------------------------------------------------------------------
;; The words

(def ^:private default-words (delay (settings/load-weather nil)))

(defn words
  "How the world writes the weather: its setting pack's :weather (England's
  for a world without a pack), or the defaults (Celsius and centimetres) for
  a pack snapshot taken before packs had it."
  [world]
  (or (:weather (settings/pack world)) @default-words))

(defn- band
  "The first of `bands` whose :below `v` is under, or the last."
  [bands v]
  (or (first (filter #(and (:below %) (< v (:below %))) bands)) (last bands)))

(defn- fill [template params] (prompts/fill "weather.edn" template params))

(defn- whole [x] (long (Math/round (double x))))

(defn temperature
  "The temperature `celsius` in the world's words: the number in its units
  and the band, or the band alone when its units are :none."
  [words celsius]
  (let [word (:word (band (:temperature words) celsius))
        unit (get-in words [:units :temperature])]
    (if-let [{:keys [scale offset text]} (get-in words [:temperature-units unit])]
      (fill (get-in words [:text :temperature]) {:number (fill text {:n (whole (+ offset (* scale celsius)))})
                                                 :band word})
      word)))

(defn sky
  "The sky: from the weather code where it names one (clear to overcast,
  fog), else from the cloud cover."
  [words {:keys [code cloud]}]
  (or (get-in words [:sky :codes code])
      (:word (band (get-in words [:sky :cloud]) (or cloud 0)))))

(defn precipitation
  "What is falling, from the weather code, with its strength from the
  amount (mm in the hour), or nil when nothing is."
  [words {:keys [code precip]}]
  (let [p (:precipitation words)]
    (when-let [kind (first (filter (fn [{[from to] :codes}] (and code (<= from code to))) (:kinds p)))]
      (fill (or (:text kind) (:text p)) {:kind (:word kind)
                                         :strength (:word (band (:strength p) (or precip 0)))}))))

(defn wind
  "The wind in Beaufort's words, from where it blows, with the gusts when
  they are much stronger."
  [words {:keys [wind gust wind-dir]}]
  (let [{:keys [bands directions gusts]} (:wind words)
        n (count directions)
        direction (nth directions (mod (whole (/ (or wind-dir 0) (/ 360.0 n))) n))
        text (fill (:text (band bands (or wind 0))) {:direction direction})]
    (if (and gust (>= gust (:min gusts)) (>= gust (* (:ratio gusts) (or wind 0))))
      (fill (:text gusts) {:wind text :gusts (:word (band (:bands gusts) gust))})
      text)))

(defn- halves
  "`x` (a whole number of halves over two) written with ½: \"1½\", \"½\", \"3\"."
  [x]
  (let [n (long (Math/floor x))
        half? (not= x (double n))]
    (str (when (or (pos? n) (not half?)) n) (when half? "½"))))

(defn depth
  "`cm` centimetres in the world's depth units: a number of the unit
  (rounded to its :step, at least one step) or its components, largest
  first (at least one of the smallest)."
  [words cm]
  (let [{:keys [per-cm step singular plural components]} (get-in words [:depth-units (get-in words [:units :depth])])
        amount (* cm per-cm)]
    (if components
      (let [total (max 1 (whole amount))]
        (str/join " " (second (reduce (fn [[left parts] {:keys [value name]}]
                                        (let [q (quot left value)]
                                          [(rem left value) (cond-> parts (pos? q) (conj (str q " " name)))]))
                                      [total []] components))))
      (let [x (* step (max 1 (Math/round (double (/ amount step)))))]
        (str (if (= step 0.5) (halves x) (whole x)) " " (if (<= x 1) singular plural))))))

(defn light
  "Whether it is light, and today's sunrise and sunset when the sun has them."
  [words {:keys [sunrise sunset] :as sun}]
  (let [word (get-in words [:light :words (:light sun)])]
    (if (and sunrise sunset)
      (fill (get-in words [:light :times]) {:light word :sunrise sunrise :sunset sunset})
      word)))

(defn describe
  "The line for the hour `hour` and the sun `sun` in `words`: the
  conditions and the light, and the snow lying when there is any."
  [words hour sun]
  (let [{:keys [temp snow-depth]} hour
        cm (* 100 (or snow-depth 0))
        conditions (remove nil? [(temperature words temp) (sky words hour)
                                 (precipitation words hour) (wind words hour)])]
    (str (fill (get-in words [:text :line]) {:conditions (str/join ", " conditions) :light (light words sun)})
         (when (pos? cm) (str " " (fill (get-in words [:text :snow-lying]) {:depth (depth words cm)}))))))

(defn line
  "The weather outside now, as the line prompts show, or nil when the world
  has no weather."
  [world]
  (when-let [hour (at world)]
    (describe (words world) hour (sun world))))

(defn lately
  "The recent weather in a few sentences, the text at [:state :weather
  :lately] (written once a game day, docs/archived/weather-design.md section 6a), or
  nil when the world has no weather or none is written."
  [world]
  (when (settings world)
    (let [text (get-in world [:state :weather :lately])]
      (when (and (string? text) (not (str/blank? text))) text))))

(defn lines
  "The weather as a prompt shows it: the line now rendered with the template
  at `now-path` ({{weather}}), then the recent weather with the template at
  `lately-path` ({{lately}}) when there is any; each in the world's audience
  (manor.prompts/render). Nil when the world has no weather, so a prompt
  without weather is what it was before weather existed."
  [world now-path lately-path]
  (when-let [now (line world)]
    (cond-> [(prompts/render world now-path {:weather now})]
      (lately world) (conj (prompts/render world lately-path {:lately (lately world)})))))

;; ---------------------------------------------------------------------------
;; The recent weather: one summary a game day (docs/archived/weather-design.md, 6a)

(def summary-days
  "How many whole days before today the recent weather looks back over."
  7)

(def max-summary
  "The longest summary, in characters: one to three sentences."
  400)

(defn- today ^LocalDate [world] (.toLocalDate (clock/now world)))

(defn summary-due
  "Today's date (\"1904-12-21\") when the world has weather and today's
  recent weather is still to write, else nil. A day is written once,
  whether the call succeeded (:weather/summarised) or not
  (:weather/summary-failed), so it is due on a run's first round and on
  the first round of each new day."
  [world]
  (when (settings world)
    (let [date (str (today world))]
      (when-not (= date (:weather-summary-day world))
        date))))

(defn- row-at
  "The source's hour covering the local time `t`, {field value}, or nil."
  [w {:keys [year fields hours]} ^LocalDateTime t]
  (some->> (get hours (hour-index year (:utc-offset w) t)) (zipmap fields)))

(defn- round1 [x] (/ (Math/round (* 10.0 x)) 10.0))

(defn- what-fell-or-sky
  "An hour's weather in a word: the kind of what fell, else the sky."
  [words {:keys [code] :as hour}]
  (or (:word (first (filter (fn [{[from to] :codes}] (and code (<= from code to)))
                            (get-in words [:precipitation :kinds]))))
      (sky words hour)))

(defn- day-digest
  "One local day's numbers, from the hours the source has of it, or nil
  when it has none. Metric, as the source is: the model writes them in the
  pack's units."
  [world w source words ^LocalDate date]
  (let [rows (keep #(row-at w source (.atTime date (int %) 0)) (range 24))
        noon (row-at w source (.atTime date 12 0))
        most (fn [k] (apply max (map #(or (k %) 0) rows)))
        total (fn [k] (round1 (reduce + 0.0 (map #(or (k %) 0) rows))))]
    (when (seq rows)
      ;; an array map keeps the keys in this order in the JSON the model reads
      (apply array-map
             (concat [:date (.format date (DateTimeFormatter/ofPattern (clock/date-pattern world) Locale/ENGLISH))
                      :temp_min_c (apply min (map :temp rows))
                      :temp_max_c (apply max (map :temp rows))
                      :precipitation_mm (total :precip)
                      :snowfall_cm (total :snow)]
                     (when noon [:snow_lying_noon_cm (Math/round (* 100.0 (or (:snow-depth noon) 0)))])
                     [:wind_max_kmh (most :wind)
                      :gust_max_kmh (most :gust)
                      :hours (into (sorted-map) (frequencies (map #(what-fell-or-sky words %) rows)))])))))

(defn digest
  "The numbers the recent weather is written from: today's date, the rough
  place and, oldest first, each of the `summary-days` whole days before
  today that the source has, with its lowest and highest temperature,
  precipitation and snowfall, the snow lying at noon, the strongest wind
  and gust, and how many hours each kind of weather lasted. Nil when the
  world has no weather."
  [world]
  (when-let [w (settings world)]
    (let [source (load-source (:source w))
          words (words world)
          day (today world)]
      (array-map
       :today (.format day (DateTimeFormatter/ofPattern (clock/date-pattern world) Locale/ENGLISH))
       :lat (:lat w) :lon (:lon w)
       :days (vec (keep #(day-digest world w source words (.minusDays day (long %)))
                        (range summary-days 0 -1)))))))

(defn summary-units
  "How the recent weather's writer is told to write numbers: the words'
  :summary :units, filled with the names of their temperature and depth
  units (:summary :temperature-none when the temperature is in words only)."
  [words]
  (let [{:keys [temperature depth]} (:units words)]
    (fill (get-in words [:summary :units])
          {:temperature (or (get-in words [:temperature-units temperature :called])
                            (get-in words [:summary :temperature-none]))
           :depth (get-in words [:depth-units depth :called])})))

(def ^:private summary-schema
  [:map [:text [:string {:min 1 :max max-summary}]]])

(def ^:private summary-tool-name "summarise_weather")

(defn summary-request
  "The checked call that writes today's recent weather from the `digest`:
  {:messages :tools}. Weather only, in the pack's units (`summary-units`),
  from judges/weather-summary.md."
  [world digest]
  {:tools [{:type "function"
            :function {:name summary-tool-name
                       :description (prompts/render world "judges/tools/weather-summary.md" {})
                       :parameters (mjs/transform summary-schema)}}]
   :messages [{:role "system"
               :content (prompts/render world "judges/weather-summary.md"
                                        {:units (summary-units (words world))
                                         :max-summary max-summary})}
              {:role "user"
               :content (str "## The weather\n```json\n" (fmt/->json digest) "\n```\n\n"
                             "Call `" summary-tool-name "` now.")}]})

(defn summary-check
  "Check a `summarise_weather` response: {:text} or {:error reason}."
  [response]
  (adjudication/answer summary-tool-name response
                       (fn [raw]
                         (let [{:keys [args error]} (a/decode-args {:args summary-schema} raw)]
                           (cond error {:error error}
                                 (str/blank? (:text args)) {:error "text is blank"}
                                 :else {:text (str/trim (:text args))})))))

(def mock-summary-text
  "What the mock writes for the recent weather, the same every day."
  "Recent days have been unremarkable.")

(defn mock-summary
  "For mock runs: the fixed placeholder."
  [_ctx]
  {:tool (keyword summary-tool-name) :args {:text mock-summary-text}})

(defn summarised
  "The operator-only event that keeps today's recent weather."
  [date text]
  {:type :weather/summarised :visible-to :operator :data {:date date :text text}})

(defn summary-failed
  "The system event for a day whose recent weather wasn't written: that day
  has no \"Lately\" line."
  [date reason]
  {:type :weather/summary-failed :visible-to :system :data {:date date :reason reason}})

(defmethod w/apply-event :weather/summarised [world {{:keys [date text]} :data}]
  (-> world
      (assoc-in [:state :weather :lately] text)
      (assoc :weather-summary-day date)))

(defmethod w/apply-event :weather/summary-failed [world {{:keys [date]} :data}]
  (-> world
      (update-in [:state :weather] dissoc :lately)
      (assoc :weather-summary-day date)))

(defmethod n/describe :weather/summarised [{{:keys [date text]} :data} _]
  (str "The recent weather, written for " date ": " text))

(defmethod n/describe :weather/summary-failed [{{:keys [date reason]} :data} _]
  (str "The recent weather for " date " was not written: " reason))
