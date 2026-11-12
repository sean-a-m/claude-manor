(ns manor.llm-log-test
  "The compressed llm log (manor.io.store): parts per day, a new part each
  time a log is opened, parts cut off by a kill, and compressing old runs."
  (:require [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [manor.clock :as clock]
            [manor.engine :as e]
            [manor.io.store :as store]
            [manor.test-support :as support]
            [manor.tools.llm-log :as llm-log]))

(use-fixtures :once support/with-runs)

(defn- temp-dir []
  (.toFile (java.nio.file.Files/createTempDirectory "manor-llm-log-" (make-array java.nio.file.attribute.FileAttribute 0))))

(defn- names [dir] (mapv #(.getName ^java.io.File %) (store/llm-files dir)))

(defn- entry [i] {:agent (str "a" i) :round i :messages [{:role "user" :content (apply str (repeat 50 (str "prompt " i " ")))}]})

(deftest days-of-rounds
  (let [c {:start "1904-10-18T08:00" :minutes-per-round 30}]
    (is (= 1 (clock/day-of c 0)))
    (is (= 1 (clock/day-of c 32)) "23:30 on the first day")
    (is (= 2 (clock/day-of c 33)) "midnight starts the second")
    (is (= 2 (clock/day-of c 80)))
    (is (= 3 (clock/day-of c 81))))
  (is (= [1 1 2 2] (map #(clock/day-of nil %) [0 48 49 96]))))

(deftest parts-per-day-and-per-opening
  (let [dir (temp-dir) log (store/llm-log)]
    (store/append-llm! log dir 1 (entry 1))
    (store/append-llm! log dir 1 (entry 2))
    (testing "every entry is readable as soon as it is written"
      (is (= [(entry 1) (entry 2)] (store/read-llm dir))))
    (store/append-llm! log dir 2 (entry 3))
    (store/close-llm-log! log)
    (testing "a log opened again, as on a load, starts a new part of its day"
      (let [log (store/llm-log)]
        (store/append-llm! log dir 2 (entry 4))
        (store/close-llm-log! log)))
    (is (= ["day-001.01.edn.zst" "day-002.01.edn.zst" "day-002.02.edn.zst"] (names dir)))
    (is (= (map entry [1 2 3 4]) (store/read-llm dir)))
    (is (= 4 (store/reduce-llm dir (fn [n _] (inc n)) 0)))))

(deftest a-part-cut-off-by-a-kill
  (let [dir (temp-dir) log (store/llm-log)]
    (doseq [i (range 1 41)] (store/append-llm! log dir 1 (entry i)))
    (let [f (first (store/llm-files dir))
          bytes (java.nio.file.Files/readAllBytes (.toPath f))]
      ;; As if killed: the frame is never ended, and the file stops partway.
      (store/close-llm-log! log)
      (with-open [out (io/output-stream f)]
        (.write out bytes 0 (- (alength bytes) 40)))
      (let [kept (store/read-llm dir)]
        (testing "the cut-off part reads up to its last whole entry"
          (is (< 30 (count kept) 40))
          (is (= (map entry (range 1 (inc (count kept)))) kept)))
        (testing "a resumed run's new part reads after it"
          (let [log (store/llm-log)]
            (store/append-llm! log dir 1 (entry 99))
            (store/close-llm-log! log))
          (is (= (conj kept (entry 99)) (store/read-llm dir))))))))

(deftest old-uncompressed-logs
  (let [dir (temp-dir)]
    (spit (io/file dir "llm.edn") (str (pr-str (entry 1)) "\n" (pr-str (entry 2)) "\n{:agent \"cut"))
    (testing "llm.edn is read first, without its cut-off last line"
      (is (= [(entry 1) (entry 2)] (store/read-llm dir)))
      (let [log (store/llm-log)]
        (store/append-llm! log dir 3 (entry 3))
        (store/close-llm-log! log))
      (is (= (map entry [1 2 3]) (store/read-llm dir))))))

(deftest compressing-an-old-run
  (let [run (e/start-run :household {:llm :mock :offline? true :test? true
                                       :run-id (str (gensym "llm-log-"))})]
    (e/auto! run 2)
    (is (= :idle (e/wait-idle run 60000)))
    (e/stop-run run)
    (let [dir (:dir run)
          calls (store/read-llm dir)]
      (is (seq calls))
      (support/replace-llm-log! dir calls)
      (is (= ["llm.edn"] (names dir)))
      (let [{:keys [entries after before]} (llm-log/compress! dir)]
        (is (= (count calls) entries))
        (is (< after before)))
      (is (= ["day-001.00.edn.zst"] (names dir)))
      (is (= calls (store/read-llm dir)))
      (testing "a run whose log is already compressed is refused"
        (spit (io/file dir "llm.edn") "")
        (is (thrown? clojure.lang.ExceptionInfo (llm-log/compress! dir)))))))
