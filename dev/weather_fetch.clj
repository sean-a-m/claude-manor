(ns weather-fetch
  "Fetch one year of hourly weather from Open-Meteo's Historical Weather API
  (ERA5, CC BY 4.0) and write it as a weather source (manor.weather,
  docs/archived/weather-design.md, section 5). Run by hand; never by the tests or a run:

    clojure -M:dev -m weather-fetch 52.3 -0.9 1950 resources/weather/northants-1950.edn

  Hours are in UTC, hour 0 being 1 January 00:00. Values are rounded:
  temperature, precipitation and snowfall to 0.1, snow depth (metres) to
  0.01, the rest to whole numbers."
  (:require [clojure.string :as str]
            [manor.io.http :as http]))

(def ^:private url "https://archive-api.open-meteo.com/v1/archive")

(def ^:private columns
  "Each field of a source row: its Open-Meteo name and how it is rounded."
  [[:temp "temperature_2m" 1]
   [:precip "precipitation" 1]
   [:snow "snowfall" 1]
   [:snow-depth "snow_depth" 2]
   [:cloud "cloud_cover" 0]
   [:wind "wind_speed_10m" 0]
   [:gust "wind_gusts_10m" 0]
   [:wind-dir "wind_direction_10m" 0]
   [:code "weather_code" 0]])

(defn- rounded [v places]
  (let [v (double (or v 0))]
    (if (zero? places)
      (long (Math/round v))
      (let [f (Math/pow 10 places)]
        (/ (Math/round (* v f)) f)))))

(defn fetch
  "The source for `lat`, `lon` and `year`, as data."
  [lat lon year]
  (let [hourly (:hourly (http/get-json url {:latitude lat :longitude lon
                                            :start_date (str year "-01-01") :end_date (str year "-12-31")
                                            :hourly (str/join "," (map second columns))
                                            :timezone "GMT"}))
        series (for [[_ field places] columns] (map #(rounded % places) (get hourly (keyword field))))]
    {:source "Open-Meteo Historical Weather API (ERA5), CC BY 4.0"
     :lat lat :lon lon :year year :fetched (str (java.time.LocalDate/now))
     :fields (mapv first columns)
     :hours (apply mapv vector series)}))

(defn write!
  "Write `source` to `out`, one hour a line."
  [source out]
  (spit out (str "{:source " (pr-str (:source source)) "\n"
                 " :lat " (:lat source) " :lon " (:lon source) " :year " (:year source)
                 " :fetched " (pr-str (:fetched source)) "\n"
                 " :fields " (pr-str (:fields source)) "\n"
                 " :hours [" (str/join "\n         " (map pr-str (:hours source))) "]}\n")))

(defn -main [lat lon year out]
  (let [source (fetch (parse-double lat) (parse-double lon) (parse-long year))]
    (write! source out)
    (println "wrote" (count (:hours source)) "hours to" out)))
