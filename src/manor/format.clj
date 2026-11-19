(ns manor.format
  "Small text helpers that know nothing of the world: an id from a name, and
  JSON as models and people read it."
  (:require [clojure.string :as str]
            [jsonista.core :as json]))

(defn slug
  "`s` as an id: lower case, runs of anything but letters and digits made
  one hyphen. \"agent\" when nothing is left."
  [s]
  (let [s (-> s str/lower-case (str/replace #"[^a-z0-9]+" "-") (str/replace #"^-|-$" ""))]
    (if (str/blank? s) "agent" s)))

(def ^:private pretty-mapper (json/object-mapper {:pretty true}))

(defn ->json
  "Compact JSON, for what models read: indentation costs tokens."
  [x]
  (json/write-value-as-string x))

(defn ->pretty-json
  "Indented JSON, for people (the control panel)."
  [x]
  (json/write-value-as-string x pretty-mapper))
