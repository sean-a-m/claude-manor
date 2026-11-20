(ns manor.settings-test
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [manor.core.positions :as positions]
            [manor.ruleset.init :as ruleset-init]
            [manor.settings :as settings]))

(deftest england-is-the-default-for-worlds-and-old-states
  (let [pack (settings/load-pack settings/default-path)]
    (is (= "england-1904" (:id pack)))
    (is (= pack (settings/pack {})))
    (is (= pack (settings/for-worldfile {:meta {}})))
    (is (string? (get-in pack [:prompts "money.md"])))
    (is (string? (get-in pack [:prompts "money-pricing.md"])))
    (is (string? (get-in pack [:prompts "invitation-examples.md"])))
    (is (= (:positions pack) (positions/table {} {})))
    (is (= (:calendar pack) (:calendar (ruleset-init/add-holidays {}))))))

(deftest init-stores-the-pack-and-catalogue-overrides-still-work
  (let [init (ruleset-init/init {:world-file "test/fixtures/household-staff.edn"})]
    (is (= (settings/load-pack settings/default-path)
           (get-in init [:state :setting-pack])))
    (is (= (positions/read-catalogue "settings/england-1904/positions.edn")
           (:positions (settings/pack init)))))
  (testing "an explicit catalogue wins, then the world's roles"
    (with-redefs [positions/read-catalogue (fn [source]
                                           (is (= "custom.edn" source))
                                           {:worker {:title "Worker" :about "Work."}})]
      (is (= {:worker {:title "Worker" :about "Local work."}}
             (positions/table {:meta {:positions "custom.edn"}
                               :roles {:worker {:about "Local work."}}} {}))))))

(deftest holidays-read-the-snapshot-not-a-fixed-file
  (let [entry {:id "test-day" :date "2000-01-01" :description "A day." :visible-to :all}
        init {:state {:setting-pack {:id "test" :calendar [entry]}}}]
    (is (= [entry] (:calendar (ruleset-init/add-holidays init))))))

(deftest a-world-files-positions-are-checked-against-its-packs-standings
  (let [wf {:meta {:setting-pack "settings/test" :setting "A test." :meeting-place "gate"}
            :locations [{:id "gate" :name "Gate"}]
            :roles {:guard {:title "Guard" :about "You keep the gate." :standing :servant}}}
        ps (set (ruleset-init/problems wf))]
    (is (contains? ps "position :guard: :standing must be one of :outsider :resident"))
    (is (not-any? #(re-find #"position :worker" %) ps))))

(deftest pack-overrides-have-audience-variants-where-shared-ones-exist
  (testing "a bundled pack that overrides a template the audiences read differently writes their
            variants too, since a shared audience variant wins over the pack's override of the
            present path (manor.prompts/template-for). The test pack is left out: its
            agent/preamble.md override is the fixture for that order."
    (doseq [pack-path ["settings/england-1904" "settings/qing-palace"]
            :let [overrides (:prompts (settings/load-pack pack-path))]
            path (keys overrides)
            audience ["plain" "interpreter"]
            :when (and (not (some #(str/starts-with? path %) ["plain/" "interpreter/"]))
                       (io/resource (str "prompts/" audience "/" path)))]
      (is (contains? overrides (str audience "/" path))
          (str pack-path " overrides " path " but not its shared " audience " variant")))))
