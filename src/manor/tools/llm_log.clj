(ns manor.tools.llm-log
  "Compress an old run's uncompressed llm.edn into the llm log's zstd parts
  (see manor.io.store), for runs made before the log was compressed:

    clojure -M:llm-log compress <run-dir>

  Only for a stopped run. The entries go to llm/day-NNN.00.edn.zst, one part
  per game day, by the clock in the run's events; part 0 sorts before any
  part the run writes later. The parts are read back and compared with
  llm.edn before llm.edn is deleted; a cut-off last line in llm.edn is
  dropped, as readers drop it. Refuses a run whose log already has parts."
  (:require [clojure.java.io :as io]
            [manor.clock :as clock]
            [manor.io.store :as store]))

(defn- run-clock
  "The clock in `dir`'s :world/initialized event, or nil."
  [dir]
  (some #(when (= :world/initialized (:type %)) (get-in % [:data :clock]))
        (store/read-events dir)))

(defn compress!
  "Compress `dir`'s llm.edn into parts and delete it. Returns a summary."
  [dir]
  (let [legacy (io/file dir "llm.edn")]
    (when-not (.exists legacy)
      (throw (ex-info (str "no llm.edn in " dir) {:dir (str dir)})))
    (when (not= [legacy] (store/llm-files dir))
      (throw (ex-info (str dir " already has a compressed llm log") {:dir (str dir)})))
    (let [entries (store/read-llm-file legacy)
          c (run-clock dir)
          by-day (partition-by #(clock/day-of c (:round %)) entries)
          files (mapv #(store/write-llm-part! dir (clock/day-of c (:round (first %))) 0 %) by-day)]
      (when-not (= entries (into [] (mapcat store/read-llm-file) files))
        (run! io/delete-file files)
        (throw (ex-info "the compressed log doesn't read back the same; llm.edn kept" {:dir (str dir)})))
      (let [before (.length legacy)]
        (io/delete-file legacy)
        {:entries (count entries) :files (mapv str files)
         :before before :after (reduce + (map #(.length ^java.io.File %) files))}))))

(defn -main [& args]
  (let [[command dir] args]
    (if (and (= "compress" command) dir (= 2 (count args)))
      (let [{:keys [entries files before after]} (compress! (io/file dir))]
        (println (format "%d entries, %d bytes -> %d bytes in %d files" entries before after (count files)))
        (run! println files)
        (shutdown-agents))
      (do (println "usage: clojure -M:llm-log compress <run-dir>")
          (System/exit 1)))))
