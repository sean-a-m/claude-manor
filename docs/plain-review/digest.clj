;; A digest of a plain-interface run from its llm log: what each character said, the
;; interpreter's thoughts and calls, and the feedback. Babashka; the log on stdin:
;;   zstdcat runs/<id>/llm/*.zst | bb docs/plain-review/digest.clj > digest.txt
;; Calls of agents on tools, judges and adjudicators are shown as one line each.
(require '[clojure.edn :as edn] '[clojure.string :as str] '[clojure.java.io :as io])
(def recs (with-open [r (java.io.PushbackReader. (io/reader *in*))]
  (doall (take-while #(not= % ::eof) (repeatedly #(edn/read {:eof ::eof :default (fn [_ v] v)} r))))))
(defn trunc [s n] (let [s (str s)] (if (> (count s) n) (str (subs s 0 n) "…") s)))
(defn one-line [s] (str/replace (str s) #"\s*\n\s*" " | "))
(doseq [{:keys [agent round for messages response thoughts usage]} recs]
  (let [lastm (last messages)
        calls (:tool_calls response)
        content (str (:content lastm))]
    (cond
      (= agent "interpreter")
      (do (println (str "  INTERP[" for "] sees: "
                        (let [i (.lastIndexOf content "## What ")]
                          (if (and (= "user" (:role lastm)) (>= i 0))
                            (subs content i)
                            (str "(" (:role lastm) ") " (trunc content 300))))))
          (when thoughts (println (str "    thoughts: " (trunc (one-line thoughts) 600))))
          (doseq [c calls] (println (str "    CALL " (get-in c [:function :name]) " " (trunc (get-in c [:function :arguments]) 700))))
          (when (seq (:content response)) (println (str "    TEXT: " (trunc (:content response) 600)))))
      (or (seq calls) (re-find #"judge|adjudicator|steward|tidy" (str agent)))
      (println (str "   .. r" round " " agent " (tools/judge): " (str/join ", " (map #(get-in % [:function :name]) calls))))
      :else
      (do (println (str "== r" round " " agent " (" (:prompt-tokens usage) " prompt tokens)"))
          (when (and (= "user" (:role lastm)) (not (str/starts-with? content "## Your calendar")))
            (println (str "  FEEDBACK: " (trunc (one-line content) 650))))
          (when thoughts (println (str "  thoughts: " (trunc (one-line thoughts) 330))))
          (println (str "  SAYS: " (:content response)))))))
