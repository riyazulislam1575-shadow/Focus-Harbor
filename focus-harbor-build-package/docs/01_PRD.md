# 01_PRD.md — Product Requirements Document (Android) — FINAL STATE

> **Scope of this document.** The approved native-Android direction only. An earlier web / Supabase / Next.js MVP of this PRD is void. Everything the human decided over the project is folded into the stories below as the current requirement; the directive trail (which decision came from which human instruction) is in `08_DecisionLog.md`. Behavioural detail lives in `02_AppFlow.md`, visual detail in `03_UI_Spec.md`.

## Product Name
Focus Harbor

## Vision
"Protect Your Mind, Reclaim Your Time, Build Your Focus."

## 1. Core Problem
Users lose large amounts of time and attention to:
- short-form video addiction (Reels, Shorts, TikTok);
- accidental or compulsive exposure to adult content;
- lack of structure during study / work time (no enforced focus blocks);
- poor visibility into their own daily app usage and digital habits.

Focus Harbor takes an **enforcement-first** approach: real OS-level blocking (Accessibility Service + Private DNS), not just a reflection prompt — a deliberate, approved pivot from a purely voluntary nudge model to active protection.

## 2. Target Persona
**Primary — "Distracted Student / Early-Career Professional":** on Android daily, heavy short-form consumption; wants real blocking, not willpower-only tools (has tried Digital Wellbeing and found it too easy to bypass); studies or works in defined blocks and wants both protection *and* tangible proof of focused time.

**Secondary — "Parent / Self-Guardian concerned about adult content":** wants device-level adult-content protection without relying on manual willpower; values tamper-resistance (DNS tamper protection, PIN-locked settings, uninstall protection).

## 3. User Stories

### Epic A — Protection Setup
- **US-01** — As a new user, I complete a guided **seven-step first-time setup** (Tutorial → Private DNS → Display-over-other-apps permission → Accessibility permission → the battery-optimisation step → Verification → Enable) so Main Protection is correctly configured before it can be turned on. Every system permission dialog is preceded by an in-app rationale in plain language.
- **US-02** — If any required permission is missing or DNS is tampered with, Main Protection cannot be enabled and I am shown exactly what is missing.
- **US-02a** — On an OEM with aggressive battery management (Xiaomi / Oppo / Vivo / Honor and similar) I am shown how to exempt Focus Harbor from battery optimisation — one instruction row with an Open button to the system dialog — a strongly recommended, informational step rather than a hard-verified one (Android offers no reliable way to confirm it was done); Next unlocks once I have tapped Open and seen the system dialog, whatever I choose there (D-117 – D-119).
- **US-03** — I see the Protection Status (ON / OFF) clearly on my Home dashboard at all times.

### Epic B — Reels & Shorts Blocking
- **US-04** — I can block the short-form surfaces **Instagram Reels, YouTube Shorts, Facebook (Reels and Stories), Facebook Lite, and TikTok (the whole app)**. (TikTok is a Reels & Shorts toggle, not an App Blocker entry.)
- **US-05** — Facebook videos under 3 minutes are blocked by default (a mandatory rule); blocking full-length Facebook video is optional.
- **US-05a** — **Facebook Lite** is covered by the same short-video rules as the main Facebook app (3-minute mandatory block, optional full-video block); it is a separate app with its own package and UI structure, so it is detected and blocked independently.
- **US-06** — After **3 consecutive attempts** to access a blocked surface I am removed from the app and shown a **10-second full-screen hard-lock countdown** during which no other app is usable. (The YouTube "Comments off" surface is the one exception — a single "Got it" and YouTube stays open, `02_AppFlow.md` §4.)
- **US-06a** — On YouTube I can additionally switch **Comments off** (optional): the comments surface is closed with a "YouTube Comments are off" card while videos play normally.

### Epic C — App Blocker & Usage Limits
- **US-07** — I can block any selected app entirely or set it a daily usage time limit, which resets daily. The default dialer, contacts, messages and camera are **never** blockable by anything (`02_AppFlow.md` §6).
- **US-08** — I can block distracting or adult websites; adult-content protection is handled primarily via DNS.
- **US-08a** — When I visit a blocked website I am **redirected in place** to a safe site, not kicked out of the browser — default `https://www.hadithbd.com/`, with my own custom redirect site as an option.
- **US-09** — I can whitelist specific work / study apps so they are never limited.
- **US-09b** — When my daily limit is about to run out I get a warning first; if I hit the limit and genuinely need more, I can use my Self-Lock PIN for a **Temporary Unlock** (1 / 5 / 10 min or custom), which draws down my Pause & Emergency Allowance rather than being a free bypass.

### Epic D — Focus Profiles (the schedule blocker)
- **US-10 / US-11** — I create a **Focus Profile**: a name, start and end time, active days (S M T W T F S), a **Regular** or **Temporary** type (a Temporary profile also has one date), the apps it blocks, and its rules — App Block, **Notification Block** (notifications muted while the profile runs) and **Honesty Reminder**. Blocking applies automatically during the chosen window. The feature is called **Focus Profile** everywhere; a profile *is* the schedule — there is no separate template step.
- **US-11a** — The three built-in profiles **Student Focus · Productivity · Night Detox** are always present: their names are fixed and they cannot be deleted; their time, days, apps and rules are editable; they are switched off by default. I can create and delete my own profiles.
- **US-11b** — The list, the edit sheet, the time picker and the date picker follow the reference layout the human approved (`03_UI_Spec.md` §7.3): compact cards with a round clock glyph, a switch, chips (Built-in · Block apps (N) · Temporary · Now / next), START / END cards, day squares, a RULES card and a red Delete button.

### Epic E — Pause & Emergency Allowance
- **US-12** — I have a default daily allowance of **30 minutes** to spend pausing protection, in quick increments (1 / 5 / 10 min or custom); the custom option can be anywhere from 1 up to **180 minutes**.
- **US-12a** — That allowance is **one shared pool** across App Blocker unlock, Focus Profile bypass, Reels & Shorts bypass and Focus Session early exit — not four separate allowances. Only the time I actually use is deducted, not what I selected.
- **US-12b** — I also get **2 extra 10-minute emergency grants per day**, separate from the main allowance; using one does not touch the main pool. Both refill at the daily reset, whose time I can move off midnight.
- **US-13** — I can see my pause history and my remaining daily allowance at any time.
- **US-14** — I can set a Self-Lock PIN so I cannot casually turn protection off on impulse.

### Epic F — Study Timer (Pomodoro)
Pomodoro lives entirely inside **Study Mode** (Epic G) — there is one Pomodoro engine in the app and it is not a Focus Hub item.
- **US-15** — I run Pomodoro-style Focus Sessions from Study Mode with automatic Focus → Short Break → Long Break cycling (a long break every 4 completed focus sessions). Focus lengths are **fixed durations only** (5–90 minutes on the minute ruler, with 25 / 50 / 90 chips) — there is no open-ended "∞" session. Short break 1–14 min, long break 15–30 min; the presets are 25 / 5 / 15 every 4.
- **US-16** — During a Break only whitelisted / selected apps are usable, so breaks do not become scroll sessions.
- **US-17** — Pomodoro is primarily a **tracking and reward tool** for study / work time: it records how long I focused and, when a Subject is chosen, what I focused on, so the time feeds the visible "time studied today" reward.
- **US-15a** — Before a session starts I see a brief **Session Review** of that session's Allowed Apps and break rules and confirm before it begins.
- **US-17a** — Study Mode has no Ambient Sound item of its own: on the full-screen session view a round calm-sound button beside Pause plays a calm sound (tap again = off); the session view shows no player bar (every other Study screen keeps the mini-player).

### Epic G — Study Mode
- **US-18** — I create **Subjects** (name + one of 12 colours) and log Study Sessions against them, so study time is broken down by subject and not just one aggregate number. The subject picker is an in-app sheet (colour dot · name · today's total, "No subject — Freeform session", "+ Add subject").
- **US-19** — I set a **Daily Study Goal** (1 h … 16 h in 15-minute steps, 4 h by default) and see my progress toward it.
- **US-20** — I keep a study **To-Do** list with completion tracking.
- **US-21** — I see a clear daily reward summary — "You studied 3h 15m today" — on the Study tab's hero (with the subject split and a goal ring drawn in the subjects' own colours) and in Home's Study Goal Card, combining Pomodoro-tracked time and Study Mode sessions, broken down by subject / session type where possible.
- **US-18a** — I can **log study time manually** (subject, duration, date) without running a timer; a manual entry is always shown as "Manual" in the Timeline / Insights, never mixed indistinguishably with timer-tracked time. The date is chosen in the in-app wheel date picker (this year − 5 … today; future dates refused).
- **US-18b** — A manual entry can be **edited and deleted only on the day it was added** (edit = subject + minutes with the day fixed to Today; delete = a confirm box) — from the Manual Log screen's "Today's manual entries" card or from the Insights timeline row. Earlier days' manual entries and every timer-tracked session stay read-only.
- **US-21a** — My **study day runs from 4 AM to 4 AM**, so a late-night session is not split across two "days". Other features' daily resets are unaffected.
- **US-21b** — The Study tab is **Insights · Goals · Subjects · To-Do** under the Pomodoro card (the Timeline and the subject-wise breakdown live in Insights; its range is Today / Last 7 days / Last 30 days; Goals shows the ring, a progress bar and a 7-circle "Days you hit your goal" row).
- **US-21c** — Study settings' **Reset** restores only the timer presets (25 / 5 / 15 · every 4) and the Allowed Apps list (Calculator, Notion); the daily goal, subjects, sessions, to-dos and breaks stay.

### Epic H — Wave (Ambient Sound)
The complete specification is `02_AppFlow.md` §10; the catalogue is §10d.
- **US-22** — I play and mix **60 ambient sounds in 8 categories** (Rain 8 · Nature 10 · Animals 9 · Places 9 · Transport 6 · Things 7 · City 5 · Noise 6) simultaneously, save up to **3 custom mixes**, and control playback from the notification / lock screen. The six Noise tiles carry a one-line brief under the name (the human's exact words); a sound in the mix shows "in mix · N %" instead.
- **US-23** — I listen to **Quran audio** (a live stream or the demo reciter) with the playback position resumed automatically, even after an app restart.
- **US-22a** — I load one of **13 ready-made photo presets** (Deep Focus, Rainy Café, Late-night Coding, Monsoon Night, Thunderstorm, Forest Walk, Beach, Cozy Cabin, … — the list is `02_AppFlow.md` §10c) and can turn on **Shuffle** so a multi-sound preset's mix varies over time instead of feeling identical for the whole session. Deep Focus = Brown Noise 55 · Binaural Alpha 30.
- **US-22b** — Wherever I navigate while Wave audio plays, a thin persistent **mini-player** appears so I always know something is playing and can stop it from anywhere.
- **US-22c** — Every sound in the library has had its actual license checked before it ships — Focus Harbor never claims a recording is freely usable just because a similarly named one is (`02_AppFlow.md` §10e). The Credits line says "60 recordings come from Moodist …".
- **US-22d** — I play **my own audio** (MP3 / WAV / M4A / OGG — one file or one whole folder through the system picker) and see its real filename; the My Audio sheet keeps a **Recent** list (up to 10 audios and, separately, up to 3 folders by name — tapping one plays it) and a **Clear recent** button.
- **US-22e** — The mini-player's badge tells me what is playing: the **book** icon while Quran audio plays, the **music** icon while my own audio plays — never both, never neither.
- **US-22f** — *(retired — YouTube Audio was removed from Wave; kept so the numbering stays stable. If it ever returns: embedded player only, no download / extraction, background playback only where the embed allows it.)*

### Epic I — Reports & Insights (the Productivity Overview)
- **US-24** — I view **Daily / Weekly / Monthly** reports covering screen time, per-app usage, blocked attempts, focus time and study time, so I can see trends over time.

### Epic J — Settings & Commitment
- **US-25** — I customise my Home dashboard: the six Quick Access cards (Focus Profile · Reels & Shorts · Clock · App Blocker · Calm Space · Tutorial) are **reorder-only** — all six always stay on Home, there is no hide toggle.
- **US-25b** — The Home greeting calls me "Guest" / "অতিথি" until I type my own name in Customize Home ("Assalamu Alaikum, {name}").
- **US-26** — I can enable **Commitment Mode** and **Uninstall Protection** so I cannot easily abandon my own goals mid-relapse.
- **US-27** — I switch between **Dark, Light and System** themes and between **English and Bengali**. (A green theme is out of scope.)
- **US-27a** — Every toggleable feature shows a clear status badge (Active / Off / Scheduled / Paused / Permission / Error) rather than a bare toggle, so I am never confused about why something is or isn't blocking right now.
- **US-61** — My Self-Lock PIN is exactly **5 digits**, and I can optionally unlock with an Android system biometric instead of typing it, as well as choose whether PIN verification opens the **PIN keypad first** (default) or **Android's system biometric prompt first** (with clean fallback to the keypad on cancel, failure, or unavailability). Android may use any enrolled system modality, including face; Focus Harbor builds no face recognition or authentication.
- **US-62** — If I forget my PIN I recover access through my phone's own system biometric or device credential (never a second person's Guardian PIN), set a new 5-digit PIN, and my system biometric preference carries over automatically. Android may use any enrolled system modality, including face; Focus Harbor builds no face recognition or authentication. Cancelling or failing that authentication never silently changes my security state — I always land on a clear retry screen.
- **US-63** — Wrong PIN attempts follow a defined lockout: the **1st–2nd wrong attempt → "Incorrect PIN", no lockout; the 3rd–8th → a 15-second lockout each ("Too many attempts · try again in N s"); the 9th → the Recovery option**. A full phone restart clears the lockout and the counter; closing or force-stopping the app does not.
- **US-64** — If the device has neither a usable device credential nor any biometric modality supported by Android's system prompt, Recovery falls back to typing **RECOVERY** as an intent confirmation, not an identity check. Never offer the fallback while either system authentication method is available.
- **US-65** — The Set New PIN screen allows screenshots / screen recording (no `FLAG_SECURE`) — an explicit approved choice.
- **US-66** — **Set New PIN is two steps on one box at a time**: step 1 = the New PIN box + Next, step 2 = the Confirm PIN box + Save; Backspace on an empty Confirm box goes back to step 1 with the PIN kept; a mismatch clears both and restarts at step 1 (`02_AppFlow.md` §16c).
- **US-67** — Settings is grouped into **Protection · Productivity · App Experience · Account & Security · Data & Privacy**; under Data & Privacy I find **Data & Storage** (how much room the app takes, and a **Clear cache** button that removes only temporary files) and the **Privacy Policy** page (the complete policy, English and Bengali, `09_PrivacyPolicy.md`).
- **US-68** — Under Account & Security I find **Permissions** (every permission the app uses, each with its current state and a deep link to the system setting, 8 in total) and **Commitment & Security** (Commitment Mode, Uninstall Protection, Self-Lock PIN management, Biometric unlock, First unlock method, and Forgot PIN).
- **US-69** — A **Tutorial** (19 topics, English and Bengali, a plain human voice) explains every feature, and each topic has a button that takes me straight to its screen.

### Epic K — Craving Support (Calm Space)
Calm Space is **not** an emergency-calling / location feature. It is a craving / urge-resistance tool for the moment a user feels tempted to view adult content or to disable Main Protection / uninstall the app to reach it.
- **US-28** — I enter Calm Space with a single tap on its card — no confirmation step; it is a supportive action, not a destructive one.
- **US-29** — Inside, I am guided through a fixed **Breathing Exercise** (4-second inhale / 4-second exhale, looping).
- **US-30** — Each Calm Space session runs for a fixed **10 minutes**; when it ends I can start another immediately; I can exit at any time.
- **US-31** — My use of Breathing Exercise, Mindful Pause and Grounding is completely private — never tracked, counted or shown anywhere in the app.
- **US-31a** — Calm Space offers **6 activities**: Breathing Exercise, Mindful Pause (1 / 3 / 5 min), Grounding Exercise (5-4-3-2-1), Brain Dump / Worry Journaling, Thought Labeling / Reality Check, and Worry Time — plus **Panic Mode** for the worst moment (`02_AppFlow.md` §11).
- **US-31b** — Brain Dump and Worry Time save my entries / schedule **locally on my device only, never cloud-synced** — a deliberate, narrow exception to Calm Space's otherwise strict zero-persistence rule, because saving entries and scheduling reminders is the whole point of those two activities.
- **US-31c** — I can turn Thought Labeling and Worry Time on / off independently; turning Worry Time off also cancels its reminder. Its time of day is chosen in the in-app wheel time picker on a centred, icon-less TIME card in Calm Space settings.
- **US-31d** — No Calm Space activity is presented as a guaranteed anxiety cure or medical treatment, and none has a streak, score or mandatory goal.
- **US-31e** — In Grounding every step has "Found one" and a button that reads **"Skip this step" until I have found ALL n things of that step, then "Next step"** — and **"Done"** on the last step; a five-dot row shows the steps and the footer reads "1 / 5 · …". The fifth step ends in a quiet, theme-matched completion screen (a soft sage ring, no confetti); opening Grounding again starts a fresh session.

### Epic L — Notification Control
- **US-32** — I silence notification banners from specific apps I choose, so distracting notifications do not pull at my attention even when I am not scrolling.
- **US-33** — "Silence during Focus Session" suppresses all non-whitelisted apps' notifications automatically while a Pomodoro Focus Session or an active Focus Profile window runs (the Pomodoro card and the Focus Profile rules both have a **Notification Block** switch).
- **US-34** — Focus Harbor's own notifications (session segment transitions, Study Session completion, Timer completion) are never silenced by the above — a separate, always-on category with its own toggle.
- **US-35** — I toggle sound and / or vibration for Focus Harbor's own completion notifications independently of the app-silencing rules.

### Epic M — Adult Content Protection (on-device detection)
The feature's behaviour and scope are final; only the detection model / pipeline remains a technical decision (`04_TRD.md` §2, `06_Plan.md` Phase 0.4 / 0.5).
- **US-36** — I am protected from adult content by a real-time, **on-device** scanning layer that works (a) in the browser as an additional layer above DNS-level blocking and (b) **in the specific apps I select** (Browser, Facebook / YouTube-type apps pre-checked as presets, plus any app I add) — a user-selected list, never a blanket system-wide scan.
- **US-37** — I choose how detections are handled: **Blur** (content blurred in place, tap to reveal) or **Exit immediately** (force-exit the app the moment content is detected, no countdown). Exactly these two modes exist.
- **US-38** — I can turn detection fully off.
- **US-39** — Gallery / local-storage photos and videos are **not** proactively scanned — detection runs only on content rendered on-screen in real time, within my selected targets.
- **US-40** — I set a **Scan Frequency** (High / Balanced / Battery Saver), independent of the selected apps and of Low RAM Mode.
- **US-41** — Scanning pauses automatically whenever the screen is off or locked.

### Epic N — Mindful Scroll
- **US-42** — I turn Mindful Scroll on for any social app I choose (Facebook, Instagram, Twitter/X, TikTok, Reddit, LinkedIn, Snapchat pre-checked; any app can be added or removed).
- **US-43** — The trigger uses **both** a scroll count (3–10, default 3) **and** a minimum continuous-scroll duration (10–30 s, default 15). A 2-second scroll-inactivity gap resets both.
- **US-44** — When both thresholds are met I see a brief (1–2 s) calm pause overlay with the locked question **"Still looking for something, or just scrolling?"** — a nudge, not a block; the window resets and can trigger again.
- **US-45** — The app never overstates this: it is a pause-based nudge, not a literal slowing of scroll speed (Android does not allow throttling another app's touch input).

### Epic O — Quick Fix
- **US-46** — When a blocking feature stops working, Quick Fix shows in one place the live status of every permission / special access the app uses (Granted / Not Granted / Needs Repair).
- **US-47** — Tapping **Repair** attempts an in-app soft reset (re-registering listeners, clearing stuck state) — it fixes Focus Harbor's own stuck state, not an OS permission or the phone's battery policy.
- **US-48** — If Repair does not help, I am shown the fallback: toggle the feature off / on, or restart the phone.

### Epic P — Clock, Timer & Stopwatch
- **US-49** — Clock, Timer and Stopwatch each open as a distraction-free, **full-screen** utility — no header, no bottom navigation, no status bar.
- **US-50** — Tapping the screen reveals the controls (Clock / Timer / Stopwatch, Settings, Back / Exit), which auto-hide after 2 seconds of no interaction and never hide mid-interaction.
- **US-51** — I switch the clock face between styles (digital / analog / flip — per section) and the app remembers my choice.
- **US-52** — When a Timer reaches zero I hear a sound and see how long it was originally set for — the one case where controls stay visible until I dismiss / reset.
- **US-53** — Only one Timer runs at a time.
- **US-54** — Timer and Stopwatch keep running accurately through control auto-hide, orientation changes and the screen turning off; this is the one section that rotates even with Auto-Rotate off.
- **US-55** — This Timer / Stopwatch is a **separate utility from the Study Timer** — no shared engine, no mutual effect.

### Epic Q — Focus Hub, Protection Health & Global Search
- **US-56** — Focus Hub shows a **Protection Overview** (Main Protection, App Blocker, Focus Profiles, Reels & Shorts, Protection Health) in a compact two-column grid where each item's status always reflects the real system state — never just a toggle's position, never blanket-hidden because Main Protection is off.
- **US-57** — Tapping a Hub card's main surface opens the feature's full screen; the card's quick control expands basic controls inline.
- **US-58** — When something is wrong I get a richer **Protection Health** view — an overall Healthy / Needs Attention / Error tier, per-component diagnostics (Active / Inactive / Permission Required / Service Not Running / Configuration Error / Checking) and a **Fix Now** action per problem that deep-links to the right setting and re-checks on my return.
- **US-59** — Every feature uses the same status vocabulary (Active / Inactive / Scheduled / Paused / Permission Required / Error).
- **US-60** — I search the entire app (Focus Hub, Study, Wave, sounds, presets, Settings, Tutorial) in Bengali or English, see ranked results, filter by category and jump straight to a result — search never changes a setting. My last 10 searches are kept locally and can be cleared.
- **US-70** — Focus Hub has two preset card groups — *Focus tools* (Focus Profile · Strict Focus · Calm Space · Lock My Phone) and *More focus tools* (Study Mode · Clock · Keep Me Out · Honesty Reminder · Safety Mode · Mindful Scroll · App Blocker · Quick Fix) — and **Customize Focus Hub** lets me drag to reorder, move a card between the groups and Reset to the preset.
- **US-71** — While a Strict Focus session runs, the Strict Focus card's badge reads **"On · ends hh:mm"**; otherwise it shows the sessions default ("Default on" / "Off").

### Epic R — Focus tools: Strict Focus, Keep Me Out, Safety Mode, Lock My Phone, Honesty Reminder
All four lock modes start through **one timer sheet** (`03_UI_Spec.md` §7.7): the duration, the end time ("now → ends hh:mm"), an "**I understand**" checkbox that gates the start, and **SLIDE TO START**. Running modes show a countdown and end by themselves.
- **US-72 Strict Focus (Study sessions)** — With the sessions default on, every Study session is strict: no early end, no pause (the Pause button is dimmed and only explains), no other apps. A strict session goes Session Review → **Continue** → the timer sheet (the Study timer's own length, no picker) → the box ticked → Slide to start.
- **US-73 Strict Focus mode (standalone)** — I can turn on a standalone **timed Strict Focus mode** (5 min … 4 h, 30 min default) that ends by itself and logs nothing as study. While it runs, no other app is usable.
- **US-74 One bypass a day** — A running Strict Focus (session or mode) can be ended **once a day** by a biometric check or the Self-Lock PIN (the bypass sheet: "It would end by itself in hh:mm. After this, the next bypass is tomorrow."). This is separate from the Pause & Emergency Allowance.
- **US-75 Keep Me Out** — I lock myself out of the phone (except the never-blocked system apps and Focus Harbor) for a chosen time, with the same sheet and the same self-ending countdown.
- **US-76 Safety Mode** — For a chosen window (30 min … 8 h or until 6 AM) every app on my Safety List is blocked entirely, the first Reels & Shorts attempt locks at once, adult content responds with Exit immediately, and Mindful Scroll runs at its lowest thresholds; ending it early needs my Self-Lock PIN and a confirmation — the Emergency Allowance cannot lift it (`02_AppFlow.md` §3d).
- **US-77 Lock My Phone** — For 5 min … 3 h only the four system apps, up to three apps I choose while turning it on, and Focus Harbor open; everything else meets the **lock screen** (`03_UI_Spec.md` §7.6) — the only screen of the phone while the lock lasts: the clock with the remaining time and "unlocks hh:mm", **one parachute key a day** (spending it with the slide unlocks; unused keys are not carried over), "End early · Self-Lock PIN", a **Wave preset card** (tap = play / pause, swipe = next / previous of the 13 presets — nothing else can be started from there), the apps that still open as one even grid, and an **always-on display** (the dim clock only) after 10 s without a touch. No notification is shown while the phone is locked. From inside the app the lock screen is reachable through Home's "Phone locked · until hh:mm · Lock screen" banner and the Lock My Phone page's "Lock screen" button.
- **US-78 Never blocked** — The default dialer, contacts, messages and camera are **never blocked by anything**: every blocker, the four lock tools, the Honesty Reminder and Lock My Phone leave them open.
- **US-79 Honesty Reminder** — When I open a habit app on the reminder list, a full-screen pause counts down first (its ring filling, a breathing ripple, my own reminder line, a longer pause each time I reopen the same app that day) and then asks "What are you opening this for?" — or opens the app by itself if I chose that; nothing is blocked and nothing is typed or stored (`02_AppFlow.md` §3e; a Focus Profile can force it on while it runs, §7).
- **US-80 Emergency Allowance** — The 2 extra daily 10-minute grants (US-12b) appear as an "**Extra Emergency Grant — up to 10 min · N of 2 left today**" row with **Use a grant** in every pause / bypass sheet, beside the shared-allowance chips, so I can still take a pause when the shared allowance is spent (`02_AppFlow.md` §8b).

## 4. Success Metrics (MVP)

| Metric | Target |
|---|---|
| D1 retention | ≥ 40 % |
| D7 retention | ≥ 20 % |
| Main Protection enabled within the first session | ≥ 60 % of new users |
| Avg. blocked attempts / active user / day | tracked, no fixed target (baseline metric) |
| Avg. daily study / focus time logged / active user | ≥ 45 min |
| % users with a focus streak ≥ 3 days | ≥ 25 % |
| Crash-free session rate | ≥ 99.5 % |

## 5. Out of Scope (Non-Goals) — MVP
- ❌ **No premium / subscription system, no paywall UI of any kind** — the app is fully free in this phase.
- ❌ **No mandatory Local VPN** — Main Protection works via DNS + Accessibility; VPN is optional only.
- ❌ No copying another app's design directly — Focus Harbor has its own identity (reference screenshots were used for *layout* only).
- ❌ No renaming of approved navigation labels, section names or feature names without explicit human approval.
- ❌ Calm Space never becomes an emergency-calling / SMS / location-sharing feature — no telephony, SMS or location permissions or logic under any circumstance.
- ❌ No logging, counting or surfacing of Calm Space usage anywhere in the app — no database table, analytics event or Reports metric for Calm Space sessions (Brain Dump entries and the Worry Time schedule are the only stored things, on-device).
- ❌ No finalising the adult-content model / algorithm, its accuracy characteristics or performance claims — the feature's behaviour and scope are final; only the detection model / pipeline is open (Phase 0.4 / 0.5).
- ❌ No proactive gallery / local-storage scanning for adult content — real-time, on-screen content only.
- ❌ No inventing features, screens or design decisions not present in this documentation set without flagging them to the human first.
- ❌ No treating a value marked "proposed" in the docs as final / locked.
- ❌ No iOS version — Android only (min SDK Android 14, target Android 16).
- ❌ No Parent / Guardian PIN — the Self-Lock PIN is the only PIN mechanism.
- ❌ No WebView / HTML wrapper of the prototype — the product is the native Kotlin + Jetpack Compose app (`04_TRD.md`); the prototype is a reference only.

Any task that touches the above must be flagged back to the human before implementation, not silently built.
