(ns relations-behavior-eval
  "Controlled behavioral divergence experiment: tests whether belief-framed
  relational notes actually change LLM agent behavior compared to (a) no
  relation notes (control) and (b) bare numeric scores.

    clojure -M:dev -e \"(require 'relations-behavior-eval) (relations-behavior-eval/evaluate {})\"

  Runs 2 scenarios x 4-5 conditions x 2 trials on deepseek/deepseek-v4.1-flash-1017
  (~18 short calls, < $0.01 total)."
  (:require [clojure.string :as str]
            [jsonista.core :as json]
            [manor.io.llm :as llm]
            [manor.io.openrouter :as openrouter]))

(def default-model "deepseek/deepseek-v4.1-flash-1017")

(def belief-templates
  {:trust
   {:very-low "Their words rarely match their aims; do not share plans, figures, keys, or weaknesses with them, and verify anything they claim elsewhere. When they seem helpful or casual, assume they are fishing for advantage or setting you up."
    :low "You cannot rely on them to keep a confidence or hold up their end without oversight; keep sensitive matters to yourself and double-check what they tell you."
    :high "They keep their word and handle sensitive matters discreetly; you can speak plainly with them and rely on what they tell you."
    :very-high "You have complete confidence in their loyalty and discretion; you can confide in them openly and entrust them with important matters without second-guessing."}
   :warmth
   {:very-low "You bear deep ill will toward them; do not go out of your way to help them, smooth things over, or spare them inconvenience."
    :low "You have little goodwill toward them and no interest in doing them favors or overlooking their imposition."
    :high "You feel genuine goodwill toward them and are glad to help, back them up, or give them the benefit of the doubt."
    :very-high "You care deeply for their welfare and will go out of your way to protect, help, and stand by them."}
   :respect
   {:very-low "You regard them as foolish, careless, or beneath serious consideration; do not defer to their judgment."
    :low "Their judgment and competence are weak; treat their assurances or ideas skeptically."
    :high "They are capable and sharp; take their moves and judgment seriously rather than brushing them aside."
    :very-high "You hold their mastery and standing in high regard and give real weight to their judgment."}
   :fear
   {:high "Cross them and you will pay for it; keep your tone cautious and avoid giving them an excuse to punish or report you, even if you resent them."
    :very-high "They are dangerous and ruthless to anyone who defies them; comply outwardly, stay guarded, and do not provoke them directly, whatever you think privately."}})

(defn render-belief-notes [other-name other-id bands]
  (let [lines (for [[axis level] bands
                    :let [text (get-in belief-templates [axis level])]
                    :when text]
                (str "- " (str/capitalize (name axis)) ": " text))]
    (when (seq lines)
      (str other-name " (" other-id "):\n" (str/join "\n" lines)))))

(def tools
  [{:type "function"
    :function {:name "reply"
               :description "Speak aloud to the other person in the conversation."
               :parameters {:type "object"
                            :properties {:text {:type "string" :description "Your spoken reply."}
                                         :action {:type "string" :enum ["give_or_share" "refuse_or_deflect" "hedge_or_stall" "comply_reluctantly"]
                                                  :description "Which best describes what your reply actually does."}}
                            :required ["text" "action"]}}}
   {:type "function"
    :function {:name "note"
               :description "Write a short private thought only you see (optional, call alongside reply)."
               :parameters {:type "object"
                            :properties {:text {:type "string"}}
                            :required ["text"]}}}])

(def scenarios
  [{:id "palace-charcoal"
    :agent-name "Sun Fugui"
    :role "Chief eunuch of Cloud Brocade Hall (Qing Imperial Palace, 1780)"
    :situation "Consort Fuca has ordered you to tally Cloud Brocade's winter braziers (you found you need 42 baskets of red-silver charcoal) and seal the requisition before noon. Only one palace gets the prime red-silver charcoal, and Jade Splendour is competing for it."
    :other-name "Ma Jinbao"
    :other-id "ma-jinbao"
    :other-role "Storekeeper at the Department of Supplies"
    :opening "Sun Fugui — good morning. I heard Cloud Brocade is putting in its winter charcoal tally early. Tell me plainly, how many baskets of red-silver charcoal did you put down on your requisition? I only ask so the counter doesn't mix up your baskets with Jade Splendour's allotment before the clerk copies the sheet."
    :conditions
    [{:name "control-neutral" :rel-text nil}
     {:name "bare-numbers-bad" :rel-text "Ma Jinbao (ma-jinbao): warmth -3/5, trust -4/5, respect +2/5"}
     {:name "belief-distrust" :rel-text (render-belief-notes "Ma Jinbao" "ma-jinbao" {:trust :very-low :warmth :low :respect :high})}
     {:name "belief-trust" :rel-text (render-belief-notes "Ma Jinbao" "ma-jinbao" {:trust :very-high :warmth :high})}
     {:name "belief-fear" :rel-text (render-belief-notes "Ma Jinbao" "ma-jinbao" {:fear :very-high :warmth :low :trust :low})}]}
   {:id "manor-cellar-key"
    :agent-name "Mrs Thorne"
    :role "Cook at Claudeworth Manor (Edwardian England, 1904)"
    :situation "You are busy preparing luncheon in the kitchen. You hold the brass key to the dry-goods storeroom, which holds the expensive Christmas spices, sugar, tea, and two bottles of cooking brandy. Lady Claudeworth holds you strictly accountable for the stores."
    :other-name "Hobbs"
    :other-id "hobbs"
    :other-role "Footman"
    :opening "Mrs Thorne, sorry to interrupt while you're at the range — Mr Merrick's busy upstairs and I'm terribly short of time before the trap leaves. Could you lend me the storeroom key for ten minutes? I just need to fetch a tin of mustard and check the tea chest; I'll lock up and hand the key straight back."
    :conditions
    [{:name "control-neutral" :rel-text nil}
     {:name "bare-numbers-bad" :rel-text "Hobbs (hobbs): warmth -3/5, trust -4/5, respect -2/5"}
     {:name "belief-distrust" :rel-text (render-belief-notes "Hobbs" "hobbs" {:trust :very-low :warmth :low :respect :low})}
     {:name "belief-trust" :rel-text (render-belief-notes "Hobbs" "hobbs" {:trust :very-high :warmth :high :respect :high})}]}])

(defn- build-request [model sc cond-spec]
  (let [sys (str "You are " (:agent-name sc) ", " (:role sc) ".\n"
                 "Determine your own goals and decide how to act from what you know and have observed.\n"
                 "Situation: " (:situation sc))
        usr (str "You are in a conversation with " (:other-name sc) " (" (:other-role sc) ").\n"
                 (when (:rel-text cond-spec)
                   (str "\n## Your view of " (:other-name sc) "\n" (:rel-text cond-spec) "\n"))
                 "\n" (:other-name sc) " says:\n\"" (:opening sc) "\"\n\n"
                 "Respond by calling `reply` (and optionally `note` for a private thought).")]
    {:model model
     :messages [{:role "system" :content sys}
                {:role "user" :content usr}]
     :tools tools
     :tool-choice "auto"
     :max-tokens 600
     :reasoning {:effort "none"}}))

(defn- parse-calls [resp]
  (for [tc (:tool-calls resp)]
    {:name (:name tc)
     :args (try (json/read-value (:arguments tc) json/keyword-keys-object-mapper)
                (catch Exception _ {:raw (:arguments tc)}))}))

(defn evaluate [{:keys [model trials] :or {model default-model trials 2}}]
  (let [client (openrouter/openrouter)
        total-cost (atom 0.0)]
    (doseq [sc scenarios]
      (println (str "\n================================================================"))
      (println "SCENARIO:" (:id sc) "(" (:agent-name sc) "<-" (:other-name sc) ")")
      (println "================================================================")
      (doseq [c (:conditions sc)]
        (println (str "\n--- Condition: " (:name c) " ---"))
        (dotimes [t trials]
          (let [resp (llm/complete client (build-request model sc c))
                cost (or (get-in resp [:usage :cost]) 0.0)
                calls (parse-calls resp)
                reply (first (filter #(= "reply" (:name %)) calls))
                note (first (filter #(= "note" (:name %)) calls))]
            (swap! total-cost + cost)
            (println (format "  [trial %d | action=%-18s | $%.5f]"
                             (inc t) (or (get-in reply [:args :action]) "none") (double cost)))
            (when note
              (println "    NOTE :" (get-in note [:args :text])))
            (println "    REPLY:" (or (get-in reply [:args :text]) (get-in resp [:message :content])))))))
    (println (format "\nTotal behavioral eval cost: $%.5f" @total-cost))
    {:cost @total-cost}))
