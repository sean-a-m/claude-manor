(ns manor.engine.prompt
  "Builds every model request from scratch each turn. An agent's prompt is
  made only from: its role brief, its persona and its own traits, how it is
  addressed, its own situation, its own journal, goals and notes, the scenario's `reference` and
  `observe` projections for that agent, and the events visible to it. The
  full world never goes into an agent prompt.

  Requests are laid out for the provider's prompt cache, which reuses the
  longest start a request shares with an earlier one: what rarely changes
  comes first (the system message: one preamble for every kind of call, the
  role, who they are, their situation, the reference and any special
  instructions), then the tools,
  then the recent events (a window that only grows between jumps), and last
  what changes every call: the time, the view, the optional calendar, their
  records (journal, goals, view of others and notes) and what is asked of them now.
  On a speaking turn the part of the event window from this conversation's
  start goes after the records: another line needn't break the cached view."
  (:require [clojure.string :as str]
            [manor.clock :as clock]
            [manor.format :as fmt]
            [manor.core.calendar :as calendar]
            [manor.core.conversation :as conversation]
            [manor.core.custody :as custody]
            [manor.core.goals :as goals]
            [manor.core.items :as items]
            [manor.core.items.views :as item-views]
            [manor.core.journal :as journal]
            [manor.core.people :as people]
            [manor.core.physical :as physical]
            [manor.core.positions :as positions]
            [manor.core.relations :as relations]
            [manor.core.space :as space]
            [manor.knowledge :as knowledge]
            [manor.narrate :as narrate]
            [manor.prompts :as prompts]
            [manor.recent :as recent]
            [manor.weather :as weather]
            [manor.world :as w]))

(defn- weather-text
  "The weather outside under the time, one line a row after a newline
  (manor.weather/lines), or \"\" when the world has no weather."
  [world]
  (apply str (map #(str "\n" %) (weather/lines world "weather/now.md" "weather/lately.md"))))

(defn- heading
  "The time now in full: \"Saturday 15 October 1904, 09:30\"."
  [world]
  (clock/world-label world (:round world)))

(defn with-calls-mode
  "`world` marked, for rendering only, with how a :plain agent's messages
  are carried out (the run's :plain-calls, manor.engine.plain/calls-mode):
  :chain marks it, anything else leaves no mark."
  [world mode]
  (if (= :chain mode) (assoc world ::calls-mode :chain) (dissoc world ::calls-mode)))

(defn- for-calls-mode
  "The template path for the world's calls mode (`with-calls-mode`): under
  :chain (experimental) a :plain agent is told a message may hold a few
  steps, in `<name>-chain.md` beside the template; otherwise `path`."
  [world path]
  (if (= :chain (::calls-mode world))
    (str/replace path #"\.md$" "-chain.md")
    path))

(defn agent-preamble
  "The system message of every agent request, for turns and conversations
  alike, so the two share it in the provider's cache. What differs between
  them goes at the end of the request (`turn-closing`, `conversation-closing`).
  Rendered for the world's audience (manor.prompts/for-audience): a :plain
  agent's doesn't speak of tools. A :plain agent's speaking turns are still
  rendered for :tools (conversation lines are phase 5 of
  docs/plain-interface-design.md), so for them the two don't share it yet."
  [world]
  (prompts/render world (for-calls-mode world "agent/preamble.md") {}))

(defn turn-closing
  "The closing of an agent's turn request: how to act, and to act now.
  With `:goals-due?`, it first asks them to review their goals, and with
  `:journal-due?` (and their id, `:agent-id`) for a journal entry. Rendered
  for the world's audience (manor.prompts/for-audience), the requests too."
  ([world] (turn-closing world {}))
  ([world {:keys [goals-due? journal-due? agent-id]}]
   (prompts/render world (for-calls-mode world "agent/turn-closing.md")
                   {:journal-entry (if journal-due? (str (journal/entry-request world agent-id) "\n\n") "")
                    :goals-review (if goals-due? (str (goals/review-request world) "\n\n") "")})))

(defn agent-view
  "Everything an agent is shown about the world: the scenario's `observe`
  projection, plus identity, their own aspects, inner state (see
  manor.core.inner), physical statuses and impediments (see
  manor.core.physical), (when the world has locations) where they are,
  and (when it has items) what they carry and the things around them.
  Someone who can't see doesn't see the people and things around them
  (physical/view-by-sight). The people here show who has whom in their
  charge (manor.core.custody)."
  [scenario world agent-id]
  (let [a (w/agent world agent-id)
        observe (:observe scenario (fn [_ _] {}))]
    (->> (cond-> (-> (merge {:time (clock/world-label world (:round world))}
                            (observe world agent-id))
                     (update :you #(merge {:id agent-id :name (:name a) :role (name (:role a))} %)))
           (seq (:aspects a)) (assoc-in [:you :aspects] (:aspects a))
           (seq (:inner a)) (assoc-in [:you :inner] (:inner a))
           (seq (:physical a)) (assoc-in [:you :physical] (physical/shown a))
           (seq (:impediments a)) (assoc-in [:you :impediments] (:impediments a))
           (get-in a [:busy :interrupted-by])
           (assoc-in [:you :busy] (cond-> {:activity (get-in a [:busy :activity])
                                           :interrupted-by (:name (w/agent world (get-in a [:busy :interrupted-by])))}
                                    (get-in a [:busy :until])
                                    (assoc :until (narrate/at (narrate/names world) (get-in a [:busy :until])))))
           (space/enabled? world) (assoc :location (space/view world agent-id))
           (items/enabled? world) (item-views/add-to-view world agent-id)
           (get-in a [:location]) (custody/add-to-people-here world agent-id))
         (physical/view-by-sight world agent-id))))

(defn- brief-text
  "A role's :brief: a string, or a function of the world (and, for agents,
  their id) that builds one, so it can fill in facts from the world."
  [brief & args]
  (if (fn? brief) (apply brief args) brief))

(defn- who-you-are
  "Who `agent-id` is, for their own prompt: their name and position (and
  how they're addressed, when the run shows it), then their persona, how
  strangers see them and their nature, each a paragraph of its own."
  [world agent-id]
  (let [a (w/agent world agent-id)
        title (:title (positions/position world agent-id))
        address (positions/addressed-as world agent-id)]
    (str/join "\n\n" (remove str/blank?
                             [(str "You are " (:name a) " (id: " agent-id ")"
                                   (cond (= :none (:role a)) ", with no post at present"
                                         title (str ", the " (str/lower-case title)))
                                   "."
                                   (when address (str " People address you as " address ".")))
                              (:persona a)
                              (when-not (str/blank? (:manner a)) (str "How strangers see you: " (:manner a)))
                              (when-not (str/blank? (:appearance a)) (str "What people see: " (:appearance a)))
                              (people/nature a)]))))

(defn- reference-text
  "The scenario's :reference for `agent-id`, facts that rarely change (a
  map, the places, a catalogue), as a system-prompt section, or nil."
  [scenario world agent-id]
  (when-let [reference (some-> (:reference scenario) (apply [world agent-id]) not-empty)]
    (str "\n\n## Reference\nFacts that rarely change:\n```json\n" (fmt/->json reference) "\n```")))

(defn special-instructions
  "`agent-id`'s special instructions: their own :special-instructions (from
  the world file or spawn spec), then the notes about the world their
  temperament gives them (manor.core.people/personality-notes), then
  what the scenario's :special-instructions, `(fn [world agent-id])`
  returning a string or nil, adds, a blank line between; nil when there are none. They are meant
  not to change during a run, so they sit in the cached system message."
  [scenario world agent-id]
  (let [own (:special-instructions (w/agent world agent-id))
        notes (people/personality-notes world (w/agent world agent-id))
        made (some-> (:special-instructions scenario) (apply [world agent-id]))]
    (not-empty (str/join "\n\n" (remove str/blank? [own notes made])))))

(defn- special-instructions-text
  "\"## Special Instructions\", last in the system message, or nil."
  [scenario world agent-id]
  (when-let [text (special-instructions scenario world agent-id)]
    (str "\n\n## Special Instructions\n" text)))

(defn- goals-section
  "\"### Your goals\", when they have some or (`offered?`) can set them: the
  list, each goal with when it was first set, and when they last reviewed
  it. Dates are in full, like the notes' and the journal's."
  [world agent-id offered?]
  (let [a (w/agent world agent-id)
        gs (goals/goals world agent-id)]
    (when (or (seq gs) offered?)
      (str "\n\n### Your goals\n"
           (if (seq gs)
             (str "Last reviewed " (clock/round-when-label world (:goals-reviewed a)) ".\n"
                  (str/join "\n" (map #(str "- " % (when-let [r (goals/since world agent-id %)]
                                                     (str " (set " (clock/round-when-label world r) ")")))
                                      gs)))
             "(none yet)")))))

(defn- journal-section
  "\"### Your journal\", when they have written in it: every entry, oldest
  first, each with when it was written."
  [world agent-id]
  (when-let [lines (journal/section-lines world agent-id)]
    (str "\n\n### Your journal\n" lines)))

(defn- relations-section
  "\"### Your view of others\", when the scenario has relations and at least
  one active, living, known person has a non-neutral band
  (manor.core.relations/prompt-section)."
  [scenario world agent-id view]
  (when-let [cfg (relations/config world (:relations scenario))]
    (when-let [text (relations/prompt-section cfg world agent-id (map :id (get-in view [:location :people-here])))]
      (str "\n\n### Your view of others\n" text))))

(defn- agent-request
  "An agent's request, from `world` as they know it (the callers project
  it, manor.knowledge/world-for). The system message: the preamble, their role, who
  they are, their situation, the reference and their special instructions
  (`special-instructions`). The user message: the recent
  events, then the time, their view, their calendar, their records (journal,
  goals, view of others and notes) and `closing`. On a speaking turn, events
  after `prior-event` (the last event before the conversation) come between
  the records and `closing`. Their
  role's :brief comes from the scenario's :roles, or else its :agent-brief.
  Opts `:goals?` (they have `set-goals`) shows their goals even when empty."
  [scenario world events agent-id {:keys [event-window] :as opts} prior-event closing]
  (let [a (w/agent world agent-id)
        brief (or (get-in scenario [:roles (:role a) :brief]) (:agent-brief scenario))
        view (agent-view scenario world agent-id)
        notes (:notes a)
        names (narrate/names world)
        visible (recent/visible-events events agent-id (or event-window 30) true)
        [earlier during] (if prior-event (split-with #(<= (:id %) prior-event) visible) [visible nil])]
    [{:role "system"
      :content (str (agent-preamble world)
                    "\n\n## Your role\n" (brief-text brief world agent-id)
                    "\n\n## Who you are\n" (who-you-are world agent-id)
                    (when-not (str/blank? (:situation a)) (str "\n\n## Your situation\n" (:situation a)))
                    (reference-text scenario world agent-id)
                    (special-instructions-text scenario world agent-id))}
     {:role "user"
      :content (str (when (or (seq earlier) (empty? during))
                      (str "## Recent events you witnessed\n" (recent/event-lines world earlier names) "\n\n"))
                    "# Now: " (heading world)
                    (weather-text world)
                    "\n\n## Your view\n```json\n" (fmt/->json view) "\n```\n\n"
                    ;; after the events: a calendar that changed before them
                    ;; would cost the cached events
                    (calendar/character-section world agent-id)
                    "## Your records"
                    (journal-section world agent-id)
                    (goals-section world agent-id (:goals? opts))
                    (relations-section scenario world agent-id view)
                    "\n\n### Your notes\n"
                    (if (seq notes)
                      (str/join "\n" (map #(str "- " (clock/round-when-label world (:round %)) ": " (:text %)) (take-last 15 notes)))
                      "(none)")
                    (when (seq during)
                      (str "\n\n## Since the conversation began\n" (recent/event-lines world during names)))
                    "\n\n" closing)}]))

(defn agent-messages
  "An agent's turn request. Opts `:goals-due?` asks them to review their
  goals, and `:journal-due?` for a journal entry. Every template is
  rendered for the world's audience (manor.prompts/for-audience): a :plain
  agent's world gives the plain interface's request (manor.engine.plain),
  sent without tools. Like every agent request, it is built from the
  world as they know it (manor.knowledge/world-for): hidden things they
  don't know of are not in it, and lines about them name them neutrally."
  [scenario world events agent-id opts]
  (let [world (knowledge/world-for world agent-id)]
    (agent-request scenario world events agent-id opts nil
                   (turn-closing world (assoc (select-keys opts [:goals-due? :journal-due?]) :agent-id agent-id)))))

(defn- how-to-answer-speechless
  "The rules of a speaking turn for someone who can't speak
  (manor.core.physical), for the conversation's closing."
  [initiator?]
  (str "How to answer:\n- You can't speak, so you have no line to say. Call exactly ONE of "
       (if initiator?
         "`end-conversation` (end it now)."
         "`stay-silent` (stay in the conversation) or `leave` (drop out of the conversation; you stay where you are and still hear it).")
       "\n- `note` is free, if you want to remember something."))

(defn- how-to-answer
  "The rules of a speaking turn, for the conversation's closing."
  [initiator? extra-actions items?]
  (str "How to answer:\n"
       (when (seq extra-actions)
         (str "- You may first use " (str/join ", " (map #(str "`" (name (:name %)) "`") extra-actions))
              " before your line. Use their results in your reply. "
              "Then finish this speaking turn with exactly ONE of the speaking tools below.\n"))
       "- Call exactly ONE of "
       (if initiator?
         "`reply` (say your line) or `end-conversation` (end it now)."
         "`reply` (say your line), `stay-silent` (say nothing this time) or `leave` (drop out of the conversation; you stay where you are and still hear it).")
       "
- Your line goes in `reply`'s text. A line written as plain text, outside a tool call, isn't heard.
- `note` is free, if you want to remember something.
- A line can agree to something but doesn't do it: nothing is handed over, made, mended or moved by talking. What was agreed happens only when someone acts"
       (if items?
         (str ". What you hold is under `carrying` in your view, and being told you've been given or lent something "
              "doesn't put it there. A thing changes hands only when someone `give`s it: if you hand over something you carry, "
              "`give` it on your line, before you reply; that includes something inside a box or bag you carry, as listed under its `contents`. "
              "Something you don't carry has to be found with `find` and taken with `take` on your own turn first.")
         " on their turn.")
       "
- Keep each line to a few sentences, at most " conversation/line-limit " characters, spoken as your character would to the people in the conversation.
- Say something new, or don't speak: when the matter is settled, "
       (if initiator? "`end-conversation`" "`stay-silent` or `leave`")
       " rather than repeat it or say goodbye again."))

(defn- and-list [xs]
  (if (next xs) (str (str/join ", " (butlast xs)) " and " (last xs)) (first xs)))

(def conversation-lines
  "The fixed sentences of a speaking turn that differ by who is speaking:
  how the one who started it (:initiator) and everyone else (:member) are
  told about the conversation, and the initiator's closing line at their
  last word. Tests check which is used, not their wording."
  {:initiator "You are in a conversation. You started it during this time period: when it's over, you carry on."
   :member "You are in a conversation. This conversation was started by someone else: you are free to talk, and talking doesn't stop anything you are busy with."
   :last-word "This is your last word: call `reply` with a closing line, or `end-conversation` to end it without one."})

(defn- conversation-closing
  "Who is in the conversation, where it has got to, and whose line it is."
  [world agent-id {:keys [initiator members]} {:keys [pass final? in extra-actions]}]
  (let [names (narrate/names world)
        nm #(narrate/who names %)
        you? (= agent-id initiator)
        others (remove #{agent-id} in)
        gone (remove (set in) members)
        busy (w/busy world agent-id)
        speechless? (not (physical/can? world agent-id :speech))]
    (str "## The conversation\n"
         (conversation-lines (if you? :initiator :member))
         "\n\n"
         (if you? "You started a conversation here with " (str (nm initiator) " started a conversation here with "))
         (and-list (map #(if (= % agent-id) "you" (nm %)) (rest members))) ". "
         "Everyone speaks in turn, " (if you? "you" (nm initiator)) " first, up to " conversation/passes
         " times, and " (if you? "you have" (str (nm initiator) " has")) " the last word."
         (when (seq gone) (str " " (and-list (map nm gone)) (if (next gone) " have" " has") " left it."))
         (when (seq others) (str " Still in it with you: " (and-list (map nm others)) "."))
         (when (and busy (not (:interrupted-by busy)))
           (str "\n\nYou are busy " (:activity busy)
                (when-let [u (:until busy)] (str " until " (narrate/at names u)))
                "; talking doesn't stop it."))
         "\n\n" (if speechless? (how-to-answer-speechless you?) (how-to-answer you? extra-actions (items/enabled? world)))
         "\n\n"
         (cond speechless? (str "Pass " pass " of " conversation/passes ". Your turn: you can't speak; call "
                                (if you? "`end-conversation`" "`stay-silent` or `leave`") ".")
               final? (:last-word conversation-lines)
               you? (str "Pass " pass " of " conversation/passes ". Your turn: call `reply` with your line, or `end-conversation` to end it now.")
               :else (str "Pass " pass " of " conversation/passes ". Your turn: call `reply` with your line, or `stay-silent` or `leave`.")))))

(defn conversation-messages
  "The request for `agent-id`'s speaking turn in conversation `conv`
  ({:id :initiator :members :prior-event}). `turn` is {:pass :final? :in :extra-actions},
  `:in` the members still in it, `:extra-actions` the scenario tools offered."
  [scenario world events agent-id opts conv turn]
  (let [world (knowledge/world-for world agent-id)]
    (agent-request scenario world events agent-id opts (:prior-event conv)
                   (conversation-closing world agent-id conv turn))))

(defn asked-messages
  "The request for `agent-id`'s answer to something asked of them within
  someone else's turn (an :ask action, manor.engine.ask): their usual
  request, ending with the asking's `closing`, which says what is asked and
  how to answer. Rendered for :tools, as speaking turns are. `closing` is
  the caller's, made from the world as it is."
  [scenario world events agent-id opts closing]
  (agent-request scenario (knowledge/world-for world agent-id) events agent-id opts nil closing))

(defn gm-preamble
  "The system message of every GM request, before the GM brief."
  [world]
  (prompts/render world "gm/preamble.md" {}))

(defn- gm-state
  "The world's :state for the default GM view, without what the GM brief
  already carries: a :setting, and the GM's own entry in :roles (and
  :roles, if nothing else is left in it). Of :positions, only those someone
  holds are shown. The :setting-pack (manor.settings) is prompt material,
  not world state, so it's left out, and so is the world's weather (a
  :weather that manor.weather/settings reads; a scenario's own stays):
  the GM reads it as the request's weather lines, and its source path
  would name the analog year."
  [world]
  (let [state (:state world)
        roles (dissoc (:roles state) :gm)
        held (set (map :role (w/active-agents world)))
        positions (select-keys (:positions state) held)]
    (cond-> (dissoc state :setting :setting-pack :roles :positions)
      (weather/settings world) (dissoc :weather)
      (seq roles) (assoc :roles roles)
      (seq positions) (assoc :positions positions))))

(defn default-gm-view
  "What the GM is shown of the world unless a scenario sets :gm-view: with
  each agent's relations as compact numeric scores toward each person."
  [world]
  (cond-> {:state (gm-state world)
           :agents (mapv #(let [rs (relations/gm-view (:relations %))]
                            (cond-> (select-keys % [:id :name :role :status :died :persona :appearance :aspects :impediments :physical :inner :situation :location :travel :busy])
                              rs (assoc :relations rs)))
                         (w/agents-in-order world))}
    (space/enabled? world) (assoc :space (:space world))
    (items/enabled? world) (assoc :items (item-views/gm-view world))
    (seq (items/jobs world)) (assoc :item-jobs (vec (items/jobs world)))))

(defn gm-messages
  [scenario world events reasons {:keys [event-window calendar-due]}]
  (let [gm-view (or (:gm-view scenario) default-gm-view)]
    [{:role "system"
      :content (str (gm-preamble world)
                    (when-let [b (get-in scenario [:roles :gm :brief])] (str "\n\n## This world\n" (brief-text b world))))}
     {:role "user"
      :content (str "## Recent events\n"
                    (recent/event-lines world (recent/visible-events events :gm (or event-window 40)) (narrate/names world))
                    "\n\n# Now: " (heading world)
                    " (round " (:round world) ")"
                    " - you were called because:\n"
                    (str/join "\n" (map #(str "- " %) reasons))
                    (when-let [ls (weather/lines world "weather/now.md" "weather/lately.md")]
                      (str "\n\n" (str/join "\n" ls)))
                    (when (seq calendar-due)
                      (str "\n\n## Due calendar entries\nReview these due calendar entries and decide what, if anything, to do. Calling done is fine. Review does not mean an occasion occurred.\n```json\n"
                           (fmt/->json calendar-due) "\n```"))
                    "\n\n## Requests addressed to you\n"
                    (if-let [inbox (seq (get-in world [:gm :inbox]))]
                      (str/join "\n" (map #(str "- " (recent/stamp world (:round %)) " " (:from %) ": " (:text %)) inbox))
                      "(none)")
                    "\n\n## World state\n```json\n" (fmt/->json (cond-> (gm-view world) (:calendar world) (assoc :calendar (calendar/export-entries world)))) "\n```"
                    "\n\nDecide what, if anything, to do.")}]))
