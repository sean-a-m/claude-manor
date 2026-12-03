(ns manor.weather
  "The outdoor weather, hour by hour, from an analog year of real data
  (docs/weather-design.md). Read only: it changes no state and drives no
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
  with the recent weather (`lately`) when the state has it."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [manor.clock :as clock]
            [manor.prompts :as prompts]
            [manor.settings :as settings])
  (:import (java.time LocalDate LocalDateTime ZoneOffset)
           (java.time.format DateTimeFormatter)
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
  :lately] (written once a game day, docs/weather-design.md section 6a), or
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
