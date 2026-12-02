(ns manor.people-test
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.java.shell :as shell]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [jsonista.core :as json]
            [manor.engine :as e]
            [manor.test-support :as support]
            [manor.io.llm :as llm]
            [manor.io.mcp :as mcp]
            [manor.io.store :as store]
            [manor.core.worldfile :as wf]
            [manor.core.people :as people]
            [manor.core.positions :as positions]
            [manor.engine.prompt :as prompt]
            [manor.settings :as settings]))

;; Everything here lives under test-runs/.
(use-fixtures :once support/with-runs)

(defn- bb-available? []
  (try (zero? (:exit (shell/sh "bb" "-e" ""))) (catch Exception _ false)))

(defn- scratch-dir [base]
  (doto (store/run-dir (str (gensym (str base "-"))) true) .mkdirs))

(defn- data [file] (edn/read-string (slurp (str "mcp-servers/people/" file))))

;; ---------------------------------------------------------------------------
;; The people server

(defn- with-server [f]
  (let [dir (scratch-dir "people-server")
        conn (mcp/connect :people (:people people/mcp-servers) {:run-id "test" :run-dir (str dir)})]
    (try (f (fn [tool args] (:value (mcp/call-tool conn tool args 20000))))
         (finally (mcp/close! conn)))))

(deftest people-server-generates
  (if-not (bb-available?)
    (println "Skipping people MCP contracts: bb unavailable")
    (with-server
      (fn [call]
        (let [taken ["Lord Claudeworth" "Mrs Finch" "Hale" "Nellie"]
              args {:position "groom" :count 5 :area "Claudeworth" :seed "s1" :taken-names taken
                    :ages [18 50] :sex "male"}
              people (:people (call "generate_people" args))
              taken-words #{"Claudeworth" "Finch" "Hale" "Nellie"}]
          (testing "deterministic from the seed, and a new seed gives new people"
            (is (= people (:people (call "generate_people" args))))
            (is (not= people (:people (call "generate_people" (assoc args :seed "s2"))))))
          (testing "five basic records, each with its name untaken and a level for each of the ten aspects"
            (is (= 5 (count people)))
            (is (apply distinct? (map :name people)))
            (doseq [{:keys [name sex age position lives temperament] :as person} people]
              (is (not-any? taken-words (str/split name #" ")))
              (is (= "male" sex))                      ; as asked
              (is (<= 18 age 50))
              (is (= "groom" position))
              (is (str/ends-with? lives ", Claudeworth"))
              (is (= ["volatility" "withdrawal" "compassion" "politeness" "industriousness" "orderliness"
                      "enthusiasm" "assertiveness" "openness" "intellect"]
                     (map :axis temperament)))
              (is (= (map clojure.core/name people/axes) (map :axis temperament)))
              (is (every? #{"low" "medium" "high"} (map :level temperament)))
              (is (= #{:name :sex :age :position :origin :lives :temperament} (set (keys person))))
              (is (every? #(= #{:trait :axis :level :measures :score} (set (keys %))) temperament))
              (is (every? (comp number? :score) temperament))
              (is (every? (comp not str/blank? :measures) temperament))))
          (testing "source catalogues contain definitions, not behaviour templates"
            (is (= 5 (count (:traits (data "temperament.edn")))))
            (is (every? #(= 2 (count (:aspects %))) (:traits (data "temperament.edn"))))
            (is (every? #(= #{:axis :measures} (set (keys %))) (mapcat :aspects (:traits (data "temperament.edn")))))
            (is (not (.exists (io/file "mcp-servers/people/faculties.edn"))))
            (is (not (.exists (io/file "mcp-servers/people/circumstances.edn")))))
          (testing "levels centre on medium, and the spread says how far people stray from it"
            (let [levels (fn [spread]
                           (frequencies (for [seed (range 30)
                                              p (:people (call "generate_people" (cond-> {:position "groom" :count 10 :seed seed}
                                                                                   spread (assoc :spread spread))))
                                              t (:temperament p)]
                                          (:level t))))
                  share (fn [counts level] (/ (get counts level 0) (double (reduce + (vals counts)))))
                  default (levels nil) tight (levels 0.3) wide (levels 3)]
              (is (< 0.30 (share default "medium") 0.46))
              (is (< (abs (- (share default "low") (share default "high"))) 0.06))
              (is (> (share tight "medium") 0.85))
              (is (< (share wide "medium") 0.2))
              (is (= {"medium" 3000} (levels 0)))))
          (testing "the two aspects of a trait tend to agree, and more with more coherence"
            (let [agreeing (fn [coherence]
                             (let [pairs (for [seed (range 30)
                                               p (:people (call "generate_people" {:position "groom" :count 10 :seed seed
                                                                                   :coherence coherence}))
                                               pair (partition 2 (:temperament p))]
                                           (map :level pair))]
                               (/ (count (filter #(apply = %) pairs)) (double (count pairs)))))]
              (is (= 1.0 (agreeing 1)))
              (is (> (agreeing 0.9) (+ 0.1 (agreeing 0))))))
          (testing "age and sex come from the request: the catalogue's entry, as the engine passes it"
            (let [catalogue (positions/read-catalogue "settings/england-1904/positions.edn")
                  maids (:people (call "generate_people"
                                       (assoc (people/generate-args :scullery-maid (:scullery-maid catalogue)
                                                                    {:seed 3 :taken-names []})
                                              :count 10)))]
              (is (= #{"female"} (set (map :sex maids))))
              (is (every? #(<= 13 (:age %) 20) maids)))
            (is (= #{"female"} (set (map :sex (:people (call "generate_people" (people/generate-args :groom {:ages [18 50] :sex :male}
                                                                                                      {:sex :female :seed 3})))))))
            (let [anyone (:people (call "generate_people" {:position "groom" :count 10 :seed 4}))]
              (is (= #{"female" "male"} (set (map :sex anyone))))
              (is (every? #(<= 18 (:age %) 55) anyone))))
          (testing "bad requests are tool errors"
            (doseq [bad [{:position "groom"} {:position "groom" :seed 1 :count 11}
                         {:position "groom" :seed 1 :setting "mars-2100"} {:seed 1}
                         {:position "groom" :seed 1 :ages [40 20]} {:position "groom" :seed 1 :ages [18]}
                         {:position "groom" :seed 1 :spread -1} {:position "groom" :seed 1 :coherence 1.5}]]
              (is (thrown? clojure.lang.ExceptionInfo (call "generate_people" bad))))))))))

(deftest candidate-homes-are-separate-and-off-map
  (if-not (bb-available?)
    (println "Skipping candidate home contract: bb unavailable")
    (with-server
      (fn [call]
        (let [args {:position "housemaid" :count 5 :seed "candidate-home" :area "attic-landing"}
              ordinary (:people (call "generate_people" args))
              candidates (:people (call "generate_people" (assoc args :candidate true)))
              homes (set (for [dwelling (:dwellings (data "settings/england-1900/names.edn"))
                               area (:candidate-home-areas (data "settings/england-1900/names.edn"))]
                           (str dwelling ", " area)))]
          (is (= candidates (:people (call "generate_people" (assoc args :candidate true)))))
          (is (= candidates (:people (call "generate_people" (assoc args :candidate true :area "other-internal-id")))))
          (is (= (mapv :origin ordinary) (mapv :origin candidates)) "origin generation is unchanged")
          (doseq [person candidates]
            (is (homes (:candidate-home person)))
            (is (not (contains? person :lives)))
            (is (= (:candidate-home person) (:candidate-home (people/base-record person)))))
          (is (not-any? #(contains? % :candidate-home) ordinary))
          (is (thrown? clojure.lang.ExceptionInfo (call "generate_people" (assoc args :candidate "yes")))))))))

(deftest people-server-data-sets
  (if-not (bb-available?)
    (println "Skipping people MCP data sets: bb unavailable")
    (with-server
      (fn [call]
        (let [england (data "settings/england-1900/names.edn")
              qing (data "settings/qing-1780/names.edn")
              args {:position "maid" :count 10 :seed "sets" :sex "female"}]
          (testing "the engine asks for its pack's data set"
            (is (= "england-1900" (:setting (people/generate-args :groom {} {:dataset (people/dataset (settings/pack {})) :seed 1}))))
            (is (= "test-1" (:setting (people/generate-args :groom {} {:dataset (people/dataset (settings/load-pack "settings/test")) :seed 1})))))
          (testing "England by default, given name first"
            (doseq [p (:people (call "generate_people" args))
                    :let [[given family] (str/split (:name p) #" ")]]
              (is (some #{given} (:female england)))
              (is (some #{family} (:surnames england)))
              (is (some #{(:origin p)} (:origins england)))))
          (testing "a named data set, family name first, with its own origins and homes"
            (is (= :family-first (:name-order qing)))
            (doseq [p (:people (call "generate_people" (assoc args :setting "qing-1780" :area "the inner court")))
                    :let [[family given] (str/split (:name p) #" ")]]
              (is (some #{family} (:surnames qing)))
              (is (some #{given} (:female qing)))
              (is (some #{(:origin p)} (:origins qing)))
              (is (some #(= (:lives p) (str % ", the inner court")) (:dwellings qing)))))
          (testing "no new name shares a word with a taken one, honorifics aside"
            (let [taken ["Consort Wang" "Noble Lady Li"]
                  names (map :name (:people (call "generate_people" (assoc args :setting "qing-1780" :taken-names taken))))]
              (is (not-any? #(re-find #"\b(Wang|Li)\b" %) names))))
          (testing "an unknown data set is a tool error"
            (is (thrown? clojure.lang.ExceptionInfo (call "generate_people" (assoc args :setting "mars-2100"))))))))))

(deftest people-server-reputation
  (if-not (bb-available?)
    (println "Skipping people MCP contracts: bb unavailable")
    (with-server
      (fn [call]
        (let [person (assoc (first (:people (call "generate_people" {:position "chauffeur" :seed 9})))
                            :circumstances ["A written background fact." "A written commitment."])
              ask #(call "reputation" {:person person :knower "Hobbs" :relation % :seed 1})
              subset? (fn [k known] (every? (set (get person k)) (get-in known [:knows k])))]
          (testing "deterministic, and only the person's own traits"
            (is (= (ask "neighbour") (ask "neighbour")))
            (doseq [relation ["by-sight" "neighbour" "acquaintance" "worked-alongside" "employer" "family"]
                    :let [known (ask relation)]]
              (is (str/includes? (:acquaintance known) "Hobbs"))
              (is (str/includes? (:acquaintance known) (:name person)))
              (is (every? #(subset? % known) [:temperament :circumstances]))
              (is (= #{:temperament :circumstances} (set (keys (:knows known)))))))
          (testing "how much is known follows the relation"
            (is (= [1 0] (map #(count (get-in (ask "by-sight") [:knows %])) [:temperament :circumstances])))
            (is (= (:temperament person) (get-in (ask "family") [:knows :temperament]))))
          (testing "an unknown relation is a tool error naming the relations"
            (is (thrown-with-msg? clojure.lang.ExceptionInfo #"by-sight"
                                  (call "reputation" {:person person :knower "Hobbs" :relation "cousin" :seed 1})))))))))

;; ---------------------------------------------------------------------------
;; The polish

(def record
  {:name "Tom Ridding" :sex "male" :age 31 :position "groom"
   :temperament [{:axis "openness" :level "low" :measures (people/axis-measures :openness)}
                 {:axis "volatility" :level "high" :measures (people/axis-measures :volatility)}]})

(defn- polish-response [args]
  {:message {:role "assistant" :tool_calls [{:id "c" :type "function"
                                             :function {:name "polish" :arguments (json/write-value-as-string args)}}]}
   :tool-calls [{:id "c" :name "polish" :arguments (json/write-value-as-string args)}]
   :usage {:cost 0.001}})

(defn- scripted [& responses]
  (let [queue (atom responses)]
    (reify llm/LLM
      (complete [_ _] (let [r (first @queue)] (swap! queue rest) r)))))

(def good {:circumstances ["Your mother lives in another parish and expects a letter each Sunday."]
           :persona "You are a little deaf in the left ear, and you keep a tin of savings under the boards."
           :manner "You seem quiet and wary, and you look a stranger over before you speak."
           :appearance "A broad man of thirty-one in a patched coat, with a weathered face and close-cropped hair."})

(deftest polish-is-checked
  (let [verdict #(:verdict (people/check-polish record (polish-response %)))
        error #(:error (people/check-polish record (polish-response %)))]
    (testing "a good answer is kept, trimmed"
      (is (= good (verdict (-> (update-vals (dissoc good :circumstances) #(str "  " % "  "))
                                (assoc :circumstances (mapv #(str "  " % "  ") (:circumstances good))))))))
    (testing "lengths: the model is asked for less persona than is accepted"
      (is (verdict (assoc good :persona (apply str "You " (repeat 1100 "x")))))
      (is (= 900 (get-in (people/polish-request {:record record}) [:tools 0 :function :parameters :properties :persona :maxLength])))
      (is (error (assoc good :persona (apply str "You " (repeat 1200 "x")))))
      (is (error (assoc good :manner (apply str (repeat 401 "x")))))
      (is (error (assoc good :manner "   "))))
    (testing "appearance is advised at 400 characters but accepted up to 600"
      (is (= 400 (get-in (people/polish-request {:record record}) [:tools 0 :function :parameters :properties :appearance :maxLength])))
      (is (verdict (assoc good :appearance (apply str (repeat 600 "x")))))
      (doseq [bad [nil "" "   " (apply str (repeat 601 "x"))]]
        (is (error (assoc good :appearance bad)) (pr-str bad)))
      (is (error (dissoc good :appearance))))
    (testing "wording is never pattern-checked: period jargon and any point of view pass"
      (is (verdict (assoc good :persona "You have a large Acquisitiveness and a small organ of Hope."
                               :appearance "A man of high colour in a patched coat."))))
    (testing "the mock passes its own check"
      (is (:verdict (people/check-polish record (polish-response (:args (people/mock-polish {:record record})))))))))

(deftest character-writing-input-is-basic-only
  (let [legacy (-> record
                   (assoc :persona "old-persona" :manner "old-manner" :appearance "old-appearance"
                          :circumstances [{:id "old-circumstance" :text "old-biography"}])
                   (assoc-in [:temperament 0 :text] "old-temperament")
                   (assoc-in [:temperament 0 :label] "old-label")
                   (assoc-in [:temperament 0 :score] -1.2)
                   (assoc :faculties [{:faculty "Hearing" :size "small" :text "old-faculty"}]))
        request (people/polish-request {:setting "England, 1904." :position "groom" :record legacy})
        sent (json/read-value (get-in request [:messages 1 :content]) json/keyword-keys-object-mapper)]
    (is (= record (:record sent)))
    (is (= record (get-in request [:ctx :record])))
    (is (= #{:setting :position :record} (set (keys sent))))
    (is (= "low" (get-in sent [:record :temperament 0 :level])))
    (is (not (contains? (:record sent) :faculties)))))

(deftest circumstances-are-written-and-structurally-checked
  (let [check #(:verdict (people/check-polish record (polish-response %)))]
    (doseq [facts [["A personal background fact."] ["A background fact." "An external commitment."]]]
      (is (= facts (:circumstances (check (assoc good :circumstances facts))))))
    (doseq [bad [nil [] ["a" "b" "c"] [""] ["   "] [(apply str (repeat 481 "x"))]
                 [{:text "A map is not a circumstance string."}]]]
      (is (nil? (check (assoc good :circumstances bad))) (pr-str bad)))
    (is (nil? (check (dissoc good :circumstances))))
    ;; A model cannot overwrite the rolled traits through extra output keys.
    (is (= good (check (assoc good :temperament [] :faculties [] :money 100))))))

(deftest goals-and-aspects-are-optional-and-checked
  (let [check #(people/check-polish record (polish-response %))
        verdict (comp :verdict check)
        error (comp :error check)]
    (testing "given, they're kept, trimmed, with aspects as a person's map"
      (is (= (assoc good :goals ["Save enough to buy a cob."] :aspects {:boots "caked with mud"})
             (verdict (assoc good :goals [" Save enough to buy a cob. "]
                                  :aspects [{:key "boots" :value " caked with mud "}])))))
    (testing "empty lists are the same as none"
      (is (= good (verdict (assoc good :goals [] :aspects [])))))
    (testing "only structure is checked"
      (is (error (assoc good :goals ["  "])))
      (is (error (assoc good :goals ["a" "b" "c" "d"])))
      (is (error (assoc good :goals [(apply str (repeat 301 "x"))])))
      (is (error (assoc good :aspects [{:key "Muddy Boots" :value "caked"}])))
      (is (error (assoc good :aspects [{:key "boots" :value "a"} {:key "hands" :value "b"} {:key "face" :value "c"}]))))
    (testing "the schema advises goal and aspect lengths"
      (let [props (get-in (people/polish-request {:record record}) [:tools 0 :function :parameters :properties])]
        (is (= 200 (get-in props [:goals :items :maxLength])))
        (is (= 100 (get-in props [:aspects :items :properties :value :maxLength])))))
    (testing "earlier goals reach the writer only when there are some"
      (let [sent #(json/read-value (get-in (people/polish-request %) [:messages 1 :content]) json/keyword-keys-object-mapper)]
        (is (= ["Mend the gate."] (:goals (sent {:record record :goals ["Mend the gate."]}))))
        (is (not (contains? (sent {:record record :goals []}) :goals)))))))

(deftest character-writing-budget-covers-corrections
  (let [requests (atom [])
        model (reify llm/LLM
                (complete [_ request]
                  (swap! requests conj request)
                  (polish-response (dissoc good :circumstances))))
        result (people/polish! model {:max-cost 0.001} {:record record})]
    (is (:failure result))
    (is (nil? (:polish result)))
    (is (= 1 (count @requests)))
    (is (= 1 (count (:calls result))))
    (is (== 0.001 (:cost result)))))

(deftest appearance-baseline-instructions
  (let [input {:setting "A village." :position "groom" :record record}
        result (people/polish! (llm/mock people/mock-polish) {} input)
        instructions (get-in result [:calls 0 :messages 0 :content])]
    (is (= (people/instructions {}) instructions))
    (is (seq (get-in result [:polish :appearance])))
    (is (= 1 (count (:calls result))))
    (is (zero? (:cost result)))))

(deftest polish-calls-once-and-corrects-once
  (let [input {:setting "A village." :position "groom" :record record}]
    (testing "a bad answer is sent back once with the reason"
      (let [{:keys [polish calls cost]} (people/polish! (scripted (polish-response (assoc good :persona "   "))
                                                                  (polish-response good))
                                                        {:model "m"} input)]
        (is (= good polish))
        (is (= 2 (count calls)))
        (is (str/includes? (:content (last (:messages (second calls)))) "non-blank"))
        (is (== 0.002 cost))))
    (testing "two bad answers fail"
      (is (str/includes? (:failure (people/polish! (scripted (polish-response (assoc good :persona ""))
                                                             (polish-response (assoc good :persona "")))
                                                   {} input))
                         "second bad answer")))
    (testing "a bad appearance gets one correction, or fails without keeping private prose"
      (let [bad (polish-response (assoc good :appearance (apply str (repeat 601 "x"))))
            fixed (people/polish! (scripted bad (polish-response good)) {} input)
            failed (people/polish! (scripted bad bad) {} input)]
        (is (= good (:polish fixed)))
        (is (= 2 (count (:calls fixed))))
        (is (str/includes? (:content (last (:messages (second (:calls fixed))))) "appearance"))
        (is (:failure failed))
        (is (nil? (:polish failed)))
        (is (= 2 (count (:calls failed))))))
    (testing "only the setting, position, record and notes reach the model"
      (let [{:keys [messages]} (people/polish-request (assoc input :notes "Groom to the earl."))
            sent (json/read-value (:content (second messages)) json/keyword-keys-object-mapper)]
        (is (= #{:setting :position :record :notes} (set (keys sent))))))))

;; ---------------------------------------------------------------------------
;; Traits on agents

(def ada-traits
  [[:manner "Brisk with strangers, and plainly busy."]
   [:appearance "A sturdy woman in a faded apron, with red hands and iron-grey hair."]
   [:sex :female]
   [:temperament {:volatility :high :withdrawal :medium :compassion :low :politeness :low
                  :industriousness :high :orderliness :high :enthusiasm :medium :assertiveness :medium
                  :openness :low :intellect :low}]
   [:circumstances ["a gambler (horses, cards)" "owes money"]]])

(defn- system-prompt [run id]
  (:content (first (prompt/agent-messages (:scenario run) (e/world run) (e/events run) id {}))))

(defn- whole-prompt [run id]
  (str (pr-str (prompt/agent-view (:scenario run) (e/world run) id))
       (str/join "\n" (map :content (prompt/agent-messages (:scenario run) (e/world run) (e/events run) id {:event-window 1000})))))

(deftest traits-are-private
  (let [dir (scratch-dir "traits")
        file (io/file dir "hamlet.edn")
        _ (spit file (wf/set-agent-keys (slurp "test/fixtures/hamlet.edn") "Ada" ada-traits))
        start #(e/start-run :hamlet {:llm :mock :test? true :run-id (str (gensym "traits-")) :world-file %})
        run (start (str file))
        plain (start "test/fixtures/hamlet.edn")]
    (try
      (e/step! run)
      (e/wait-idle run)
      (testing "Ada's own prompt shows who she is, her persona, then how strangers see her and her circumstances"
        (is (str/includes? (system-prompt run "ada")
                           (str "## Who you are\nYou are Ada (id: ada).\n\n"
                                "An early riser who likes things orderly.\n\n"
                                "How strangers see you: Brisk with strangers, and plainly busy.\n\n"
                                "What people see: A sturdy woman in a faded apron, with red hands and iron-grey hair.\n\n"
                                "### Your circumstances (known only to you)\n"
                                "- a gambler (horses, cards)\n"
                                "- owes money"))))
      (testing "her temperament reaches her only as notes about the world, one for each aspect in order, last in her system message"
        (let [system (system-prompt run "ada")
              notes (subs system (+ (str/index-of system "## Special Instructions\n") (count "## Special Instructions\n")))
              note (fn [axis level] (str "- " (str/trim (slurp (io/resource (str "prompts/personality/" axis "/" level ".md"))))))]
          (is (= (str/join "\n" [(note "volatility" "high") (note "withdrawal" "medium") (note "compassion" "low")
                                 (note "politeness" "low") (note "industriousness" "high") (note "orderliness" "high")
                                 (note "enthusiasm" "medium") (note "assertiveness" "medium") (note "openness" "low")
                                 (note "intellect" "low")])
                 notes))
          (is (= notes (people/personality-notes (e/world run) (get-in (e/world run) [:agents "ada"]))))
          (testing "and a judge reads the same notes as her outlook"
            (is (= notes (str/join "\n" (map #(str "- " %) (people/outlook (e/world run) (get-in (e/world run) [:agents "ada"]))))))
            (is (= {:id "ada" :outlook (people/outlook (e/world run) (get-in (e/world run) [:agents "ada"]))}
                   (people/with-outlook {:id "ada"} (e/world run) "ada")))
            (is (= {:id "ben"} (people/with-outlook {:id "ben"} (e/world run) "ben")) "nobody without a temperament has one"))
          (testing "and names no aspect or level to her"
            (is (not (str/includes? system "Temperament")))
            (is (not (str/includes? system ":volatility"))))))
      (testing "every aspect has what it measures and a note for each level"
        (is (= 10 (count people/axes)))
        (is (= (set people/axes) (set (keys people/axis-measures))))
        (is (every? (comp not str/blank?) (vals people/axis-measures)))
        (doseq [axis people/axes level people/levels]
          (is (io/resource (str "prompts/personality/" (name axis) "/" (name level) ".md")) (str axis " " level))))
      (testing "nobody else's view or prompt contains them"
        (let [ben (whole-prompt run "ben")]
          (doseq [secret (into ["Brisk with strangers" "owes money" "gambler" "volatility" "outlook"
                                "Letting your frustration show" "Your circumstances" "Special Instructions" "early riser"]
                               (people/outlook (e/world run) (get-in (e/world run) [:agents "ada"])))]
            (is (not (str/includes? ben secret)) secret))))
      (testing "her own view (the JSON) doesn't carry them either; the prompt says them once"
        (is (not (str/includes? (pr-str (prompt/agent-view (:scenario run) (e/world run) "ada")) "owes money"))))
      (testing "a character with no traits is prompted as before: their name, then their persona"
        (is (= (system-prompt plain "ben") (system-prompt run "ben")))
        (is (str/includes? (system-prompt plain "ben") "## Who you are\nYou are Ben (id: ben).\n\nA night owl who hates going to bed."))
        (is (not (str/includes? (system-prompt plain "ada") "Your circumstances")))
        (is (not (str/includes? (system-prompt plain "ada") "Special Instructions")))
        (is (not (str/includes? (system-prompt plain "ada") "How strangers see you")))
        (is (not (str/includes? (system-prompt plain "ada") "What people see"))))
      (finally (e/stop-run run) (e/stop-run plain)))))

;; ---------------------------------------------------------------------------
;; Editing world files and rolling a cast

(deftest set-agent-keys-edits-in-place
  (let [text (slurp "test/fixtures/hamlet.edn")
        edited (wf/set-agent-keys text "Ben" [[:persona "A changed man."] [:manner "Cheerful."] [:sex :male]
                                              [:faculties {"Tune" :large}]])
        before (edn/read-string text)
        after (edn/read-string edited)]
    (testing "the agent gets the keys, and nothing else in the data changes"
      (is (= (assoc-in before [:agents 1] (merge (get-in before [:agents 1])
                                                 {:persona "A changed man." :manner "Cheerful." :sex :male
                                                  :faculties {"Tune" :large}}))
             after)))
    (testing "new keys go on their own lines after :persona; other lines are untouched"
      (is (str/includes? edited (str ":persona \"A changed man.\"\n   :manner \"Cheerful.\"\n   :sex :male\n"
                                     "   :faculties {\"Tune\" :large}}]")))
      (is (= (remove #(str/includes? % "Ben") (str/split-lines text))
             (remove #(or (str/includes? % "Ben") (re-find #"^\s+:(?:manner|sex|faculties) " %)) (str/split-lines edited)))))
    (testing "setting keys again replaces them where they stand"
      (is (= edited (wf/set-agent-keys edited "Ben" [[:persona "A changed man."] [:manner "Cheerful."]]))))
    (testing "an unknown agent is an error"
      (is (thrown-with-msg? clojure.lang.ExceptionInfo #"no agent called Zed" (wf/set-agent-keys text "Zed" [[:manner "x"]]))))))

(deftest multi-key-edits-retain-the-agent-offset
  (let [text ";; keep\n{:agents [{:name \"Ada\" :persona \"Old\"} {:name \"Ben\" :persona \"Unchanged\"}]}\n"
        edited (wf/set-agent-keys text "Ada"
                                 [[:persona "Longer"] [:manner "First"] [:manner "Second"] [:sex :female]])
        removed (wf/remove-agent-keys edited "Ada" [:persona :manner :sex])]
    (is (= [{:name "Ada" :persona "Longer" :manner "Second" :sex :female}
            {:name "Ben" :persona "Unchanged"}]
           (:agents (edn/read-string edited))))
    (is (= (update-in (edn/read-string edited) [:agents 0] dissoc :persona :manner :sex)
           (edn/read-string removed)))
    (is (str/starts-with? edited ";; keep\n"))
    (is (= text (wf/set-agent-keys text "Nobody" [])))
    (is (= text (wf/remove-agent-keys text "Nobody" [])))))

(deftest remove-agent-keys-preserves-other-data-and-layout
  (doseq [text [";; intro\n{:agents [{:name \"Ada\"\n   :sketch \"An old\\\" description\"\n   :persona \"Keep me\"}]}\n"
                "{:agents [{:sketch \"old\" :name \"Ada\" :persona \"Keep me\"}]}"
                "{:agents [{:name \"Ada\"\n   :sketch \"old\" ; keep this comment\n   :persona \"Keep me\"}]}"
                "{:agents [{:name \"Ada\" :sketch \"old\"}]}"
                "{:agents [{:name \"Ada\" :sketch \"a multiline\ndescription\"}]}"
                "{:agents [{:name \"Ada\" :persona \"Keep me\"}]}\n"]]
    (let [edited (wf/remove-agent-keys text "Ada" [:sketch :absent])]
      (is (= (update-in (edn/read-string text) [:agents 0] dissoc :sketch) (edn/read-string edited)))
      (is (= edited (wf/remove-agent-keys edited "Ada" [:sketch])))))
  (let [text "{:agents [{:name \"Ada\"\n   :sketch \"old\"\n   :persona \"Keep me\"}]}\n"]
    (is (= "{:agents [{:name \"Ada\"\n   :persona \"Keep me\"}]}\n" (wf/remove-agent-keys text "Ada" [:sketch])))))

(deftest reroll-never-feeds-back-old-character-descriptions
  (let [dir (scratch-dir "fresh-personality")
        file (io/file dir "world.edn")
        old {:name "Ada" :role :groom :sex :male :location "stable"
             :situation "You serve at the stable." :bedroom "room"
             :persona "old-persona-sentinel" :sketch "original-description-sentinel"
             :manner "old-manner-sentinel" :appearance "old-appearance-sentinel"
             :temperament {:openness :high} :faculties {"Hope" :small}
             :circumstances ["old-circumstance-sentinel"]}
        template {:meta {:setting "England, 1904."} :roles {:groom {:title "Groom"}}
                  :agents [old (assoc old :name "Ben")]}
        requests (atom [])
        calls (atom [])
        model (reify llm/LLM
                (complete [_ request]
                  (swap! requests conj request)
                  (polish-response good)))
        roll (fn [opts] (people/roll-cast! (str file) (merge {:llm model :dir dir :only ["Ada"]} opts)))
        input #(json/read-value (get-in % [:messages 1 :content]) json/keyword-keys-object-mapper)]
    (spit file (pr-str template))
    (with-redefs [mcp/connect (fn [& _] ::fake-connection)
                  mcp/close! (fn [_])
                  mcp/call-tool (fn [_ tool args _]
                                  (swap! calls conj {:tool tool :args args})
                                  {:value {:people [(assoc record :origin "A newly rolled origin" :lives "A generated cottage")]}})]
      (let [result (roll {:seed 7})
            after (edn/read-string (slurp file))
            ;; The authored :situation is sent as notes; no old description is.
            expected {:setting "England, 1904." :position "groom" :notes "You serve at the stable."
                      :record (assoc record :name "Ada" :origin "A newly rolled origin")}]
        (is (= expected (input (first @requests))))
        (is (= (:record expected) (get-in (first @requests) [:ctx :record])))
        (is (= 7 (:seed result)))
        (is (= 7 (:seed (edn/read-string (slurp (io/file dir "roll-cast.edn"))))))
        (is (= "7/Ada" (get-in (first @calls) [:args :seed])))
        (is (= (merge (dissoc old :sketch :faculties) good (people/traits (assoc record :circumstances (:circumstances good))))
               (first (:agents after))))
        (is (= (second (:agents template)) (second (:agents after))))
        (is (= (dissoc template :agents) (dissoc after :agents)))
        (roll {:seed 7})
        (is (= expected (input (second @requests)))))
      (testing "earlier goals go to the writer; its goals and aspects replace the old, or remove them"
        (spit file (pr-str (update template :agents #(mapv (fn [a] (assoc a :goals ["Old aim."] :aspects {:hands "inky"})) %))))
        (let [answer (assoc good :goals ["A new aim."] :aspects [{:key "boots" :value "muddy"}])
              model (reify llm/LLM
                      (complete [_ request] (swap! requests conj request) (polish-response answer)))]
          (people/roll-cast! (str file) {:llm model :dir dir :only ["Ada"] :seed 7})
          (is (= ["Old aim."] (:goals (input (last @requests)))))
          (let [ada (first (:agents (edn/read-string (slurp file))))]
            (is (= ["A new aim."] (:goals ada)))
            (is (= {:boots "muddy"} (:aspects ada)))))
        (roll {:seed 7})
        (let [ada (first (:agents (edn/read-string (slurp file))))]
          (is (not-any? #(contains? ada %) [:goals :aspects]))))
      (testing "absent sketch does not make the existing persona a fallback input"
        (spit file (pr-str (update template :agents #(mapv (fn [a] (dissoc a :sketch)) %))))
        (roll {:seed 7})
        (is (= (input (first @requests)) (input (last @requests)))))
      (testing "each default invocation gets a fresh seed, recorded and returned"
        (let [a (roll {}) b (roll {})]
          (is (string? (:seed a)))
          (is (not= (:seed a) (:seed b)))
          (is (= (:seed b) (:seed (edn/read-string (slurp (io/file dir "roll-cast.edn"))))))))
      (testing "the cast budget is shared across agents and prevents later model calls"
        (spit file (pr-str template))
        (let [before (count @requests)
              result (people/roll-cast! (str file) {:llm model :dir dir :max-cost 0.001 :seed 9})
              after (edn/read-string (slurp file))]
          (is (= ["Ada"] (:rolled result)))
          (is (= #{"Ben"} (set (keys (:failed result)))))
          (is (= 1 (- (count @requests) before)))
          (is (== 0.001 (:cost result)))
          (is (= (second (:agents template)) (second (:agents after))))))
      (testing "a failed polish leaves the selected agent, including legacy keys, untouched"
        (spit file (pr-str template))
        (let [result (people/roll-cast! (str file) {:llm (scripted (polish-response {}) (polish-response {}))
                                                  :dir dir :seed 8 :only ["Ada"]})]
          (is (= template (edn/read-string (slurp file))))
          (is (empty? (:rolled result)))
          (is (= #{"Ada"} (set (keys (:failed result))))))))))

(deftest roll-cast-edits-a-directory-world-in-the-sub-file-that-holds-each-agent
  (let [dir (scratch-dir "roll-cast-dir")
        world (doto (io/file dir "world") .mkdirs)
        agent {:name "Ada" :role :groom :sex :male :location "stable" :situation "You serve at the stable."}
        files {"1-meta.edn" (str ";; kept\n" (pr-str {:meta {:setting "England, 1904."} :roles {:groom {:title "Groom"}}}))
               "2-ada.edn" (pr-str {:agents [agent]})
               "3-ben.edn" (pr-str {:agents [(assoc agent :name "Ben")]})}
        model (reify llm/LLM (complete [_ _] (polish-response good)))]
    (doseq [[f text] files] (spit (io/file world f) text))
    (with-redefs [mcp/connect (fn [& _] ::fake-connection)
                  mcp/close! (fn [_])
                  mcp/call-tool (fn [& _] {:value {:people [record]}})]
      (is (= ["Ada"] (:rolled (people/roll-cast! (str world) {:llm model :dir dir :only ["Ada"] :seed 7})))))
    (is (= (dissoc files "2-ada.edn") (into {} (for [f ["1-meta.edn" "3-ben.edn"]] [f (slurp (io/file world f))]))))
    (is (= (:persona good) (:persona (first (:agents (edn/read-string (slurp (io/file world "2-ada.edn"))))))))))

(deftest roll-cast-with-the-mock-polish
  (if-not (bb-available?)
    (println "Skipping roll-cast: bb unavailable")
    (let [dir (scratch-dir "roll-cast")
          file (io/file dir "household-staff.edn")
          original (slurp "test/fixtures/household-staff.edn")
          _ (spit file original)
          roll #(people/roll-cast! (str file) {:llm (llm/mock people/mock-polish) :dir dir :seed 1})
          result (roll)
          rolled (slurp file)
          before (edn/read-string original)
          after (edn/read-string rolled)]
      (testing "every agent is rolled, at no cost, with the calls on record"
        (is (= (mapv :name (:agents before)) (:rolled result)))
        (is (= {} (:failed result)))
        (is (zero? (:cost result)))
        (is (= (count (:agents before)) (count (:results (edn/read-string (slurp (io/file dir "roll-cast.edn")))))))
        (testing "with each position's ages from the catalogue, and the agent's own sex"
          (let [hobbs (first (filter #(= "Hobbs" (:name %)) (:results (edn/read-string (slurp (io/file dir "roll-cast.edn"))))))]
            (is (= {:position "butcher" :ages [25 65] :sex "male"} (select-keys (:args hobbs) [:position :ages :sex])))
            (is (= "butcher" (:position (:record hobbs)))))))
      (testing "each keeps name, role, sex and the rest; no sketch is saved and the traits are rolled"
        (doseq [[a b] (map vector (:agents before) (:agents after))
                :let [rolled-keys [:persona :sketch :manner :appearance :temperament :faculties :circumstances]]]
          (is (= (apply dissoc a rolled-keys) (apply dissoc b rolled-keys)))
          (is (not (contains? b :sketch)))
          (is (= (:situation a) (:situation b)))
          (is (str/starts-with? (:persona b) "You are the "))
          (is (str/starts-with? (:manner b) "You "))
          (is (= (:appearance (:args (people/mock-polish {:record {}}))) (:appearance b)))
          (is (= (set people/axes) (set (keys (:temperament b)))))
          (is (not (contains? b :faculties)))
          (is (<= 1 (count (:circumstances b)) 2))))
      (testing "traits are taken from the fresh server record, not the bundled cast"
        (let [trait-keys [:sex :temperament :circumstances]
              results (:results (edn/read-string (slurp (io/file dir "roll-cast.edn"))))]
          (doseq [[result agent] (map vector results (:agents after))]
            (is (= (people/traits (:record result)) (select-keys agent trait-keys)) (:name agent)))))
      (testing "the file lists each temperament in the aspects' order"
        (is (= (count (:agents after))
               (count (re-seq (re-pattern (str ":temperament \\{" (str/join " :\\w+ " people/axes) " :\\w+\\}")) rolled)))))
      (testing "the rest of the file, comments included, is as it was"
        (is (= (dissoc before :agents) (dissoc after :agents)))
        (is (str/includes? rolled ";; his day when nobody else is in the village")))
      (testing "the rolled file loads, and loading calls nothing"
        (is (= (count (:agents before)) (count (:agents (wf/load-world (str file)))))))
      (testing "rolling again with the same explicit seed changes nothing with the mock writer"
        (roll)
        (is (= rolled (slurp file))))
      (testing ":only rolls just the agents named"
        (let [{:keys [rolled]} (people/roll-cast! (str file) {:llm (llm/mock people/mock-polish) :dir dir
                                                             :only ["Hobbs"] :seed 2})
              again (edn/read-string (slurp file))]
          (is (= ["Hobbs"] rolled))
          (is (= (remove #(= "Hobbs" (:name %)) (:agents after)) (remove #(= "Hobbs" (:name %)) (:agents again))))
          (is (not= (first (filter #(= "Hobbs" (:name %)) (:agents after)))
                    (first (filter #(= "Hobbs" (:name %)) (:agents again)))))))
      (testing ":keep-traits? keeps the file's temperament and rewrites the prose from it"
        (let [hobbs #(first (filter (comp #{"Hobbs"} :name) (:agents (edn/read-string (slurp file)))))
              traits (select-keys (hobbs) [:temperament])]
          (people/roll-cast! (str file) {:llm (llm/mock people/mock-polish) :dir dir
                                         :only ["Hobbs"] :seed 3 :keep-traits? true})
          (is (= traits (select-keys (hobbs) [:temperament])))
          (is (str/includes? (:persona (hobbs))
                             (str/join "; " (for [[axis level] (:temperament traits)] (str (name axis) ": " (name level))))))
          (is (= (people/record-traits traits)
                 (people/record-traits (people/traits (people/base-record (people/record-traits traits)))))))))))
