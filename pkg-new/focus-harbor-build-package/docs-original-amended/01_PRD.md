# 01_PRD.md — Product Requirements Document (Android)

> **Supersedes**: an earlier web-MVP version of this PRD. This document reflects the approved native Android direction only. The coding agent must treat the earlier web/Supabase/Next.js direction as void.

## Product Name
Focus Harbor

## Vision
"Protect Your Mind, Reclaim Your Time, Build Your Focus."

## 1. Core Problem
Users lose large amounts of time and attention to:
- Short-form video addiction (Reels, Shorts, TikTok).
- Accidental or compulsive exposure to adult/NSFW content.
- Lack of structure during study/work time (no enforced focus blocks).
- Poor visibility into their own daily app usage and digital habits.

Unlike the earlier "self-reported friction" concept, Focus Harbor on Android takes an **enforcement-first** approach: real OS-level blocking (Accessibility Service + Private DNS), not just a reflection prompt. This is a deliberate, approved pivot from a purely voluntary nudge model to active protection.

## 2. Target Persona

**Primary: "Distracted Student / Early-Career Professional"**
- Uses Android daily, heavy short-form video consumption.
- Wants real blocking, not willpower-only tools — has tried Digital Wellbeing and found it too easy to bypass.
- Studies or works in defined blocks (exam prep, deadlines) and wants both protection *and* a way to see tangible proof of focused time.

**Secondary: "Parent/Self-Guardian Concerned About Adult Content"**
- Wants device-level NSFW/adult content protection without relying on manual willpower.
- Values tamper-resistance (DNS tamper protection, PIN-locked settings, uninstall protection).

## 3. MVP User Stories

### Epic A — Protection Setup
- US-01: As a new user, I complete a guided first-time setup (Tutorial → Private DNS → Display-over-other-apps permission → Accessibility permission → Verification → Enable) so Main Protection is correctly configured before it can be turned on.
- US-02: As a user, if any required permission is missing or DNS is tampered with, Main Protection cannot be enabled, and I'm shown exactly what's missing.
- US-02a: As a new user on an OEM with aggressive battery management (Xiaomi/Oppo/Vivo/Honor and similar), I'm shown manufacturer-specific instructions during setup to exempt Focus Harbor from battery optimization and enable Autostart, since otherwise blocking/detection can silently stop working in the background. This is a strongly-recommended, acknowledged step rather than a hard-verified one (Android provides no reliable way to confirm it was actually done).
- US-03: As a user, I can see Protection Status (ON/OFF) clearly on my Home dashboard at all times.

### Epic B — Reels & Shorts Blocking
- US-04: As a user, I can block Instagram Reels, YouTube Shorts, Facebook short videos, and TikTok (full app) so I stop short-form scrolling. **(Restored 2026-12-01 — briefly moved to App Blocker on 2026-11-16, now back here as a Reels & Shorts Blocker toggle.)**
- US-05: As a user, Facebook videos under 3 minutes are blocked by default (mandatory rule); blocking full-length Facebook video is optional.
- US-05a: As a user, **Facebook Lite is covered by the same short-video blocking rules as the main Facebook app** (3-minute mandatory block, optional full-video block) — Facebook Lite is a separate installed app with its own package, so it must be detected and blocked independently, not assumed to be covered by blocking the main Facebook app alone.
- US-06: As a user, after 3 consecutive attempts to access a blocked surface, I'm removed from the app and shown a 10-second full-screen hard-lock countdown during which no other app is usable.

### Epic C — App Blocker & Usage Limits
- US-07: As a user, I can block any selected app entirely or set a daily usage time limit for it, which resets daily.
- US-08: As a user, I can block distracting or adult websites, with adult-content protection handled primarily via DNS.
- US-08a: As a user, when I visit a blocked website, I'm **redirected in-place** to a safe site rather than being kicked out of the app/browser entirely — default redirect target `https://www.hadithbd.com/`, with the option to set my own custom redirect site instead. Decided 2026-11-15.
- US-09: As a user, I can whitelist specific work/study apps so they're never limited.
- US-09a: **(Retired 2026-12-01 — TikTok moved back to Reels & Shorts Blocker, see US-04. This slot intentionally left noted rather than silently deleted, so the history is traceable.)**
- US-09b: As a user, when my daily limit is about to run out I get a warning first; if I hit the limit and genuinely need more, I can use my Self-Lock PIN for a Temporary Unlock, which draws down my Pause & Emergency Allowance rather than being a free bypass. Added 2026-11-16.

### Epic D — Schedule Blocker
- US-10: As a user, I can create a Temporary or Regular schedule with a name, start time, end time, and active days (toggle S M T W T F S) so blocking applies automatically during chosen windows.
- US-11: As a user, I can select a Focus Profile (Student Focus / Productivity / Night Detox / Custom) as a starting template for a schedule.
  - **v85 amendment (D-080, 2026-12-04):** the feature is named **Focus Profile** everywhere (was "Schedule Blocker"); a profile IS the schedule (name + start/end + Active Days + the apps it blocks — no separate template step); the three built-ins (Student Focus · Productivity · Night Detox) are always present and fixed — name fixed, cannot be deleted, time/days/apps editable, switched off by default; the user creates and deletes their own profiles.

### Epic E — Pause & Emergency Allowance
- US-12: As a user, I have a default daily allowance of 30 minutes I can spend pausing protection, in quick increments (1/5/10 min or custom). The custom option can be set anywhere from 1 up to 180 minutes (3 hours) — decided 2026-11-13.
- US-12a: As a user, that allowance is **one shared pool** across App Blocker unlock, Schedule Blocker bypass, Reels & Shorts bypass, and Focus Session early exit — not four separate allowances. Only my actual time used is deducted, not whatever I originally selected. Added 2026-12-01.
- US-12b: As a user, I also get **2 extra 10-minute emergency grants per day**, separate from the main allowance — using one doesn't touch my main pool. Both refill at the next daily reset, which I can move off midnight if I want. Added 2026-12-01.
- US-13: As a user, I can see my pause history and remaining daily allowance at any time.
- US-14: As a user, I can set a Self-Lock PIN so I cannot casually turn off protection on impulse.

### Epic F — Study Timer (Pomodoro)
**Revised 2026-11-13: Pomodoro moved from Focus Hub into Study Mode entirely** — there is only one Pomodoro engine in the app, and it lives under Study Mode (Epic G), not Focus Hub.
- US-15: As a user, I can run Pomodoro-style Focus Sessions, from within Study Mode, with automatic Focus → Short Break → Long Break cycling (long break every 4 completed focus sessions).
- US-16: As a user, during a Break, only whitelisted/selected apps are usable, so breaks don't become scroll sessions.
- US-17: As a user, **Pomodoro is primarily a tracking and reward tool for study/work time, not a scroll-replacement mechanism.** It should record how long I focused and, where linked to a Subject, what I focused on, so this time contributes to a visible "time studied today" reward.
- US-17a: As a user, Study Mode has no Ambient Sound item of its own; on the full-screen session view a calm-sound icon beside the Pause button plays the calm sound (tap again = off), and Study Mode shows no sound player bar. Added 2026-12-05 (human directive D-096; `02_AppFlow.md` §9 item 7 + §9a + §10k). *D-098 (2026-12-05):* the player bar is absent on the session view only — the Study tab, Manual Log and Study settings keep the mini-player.

### Epic G — Study Mode
- US-18: As a user, I can create Subjects and log Study Sessions against them so my study time is broken down by subject, not just a single aggregate number.
- US-19: As a user, I can set a Daily Study Goal and see my progress toward it.
- US-20: As a user, I can maintain a study To-Do list with completion tracking.
- US-21: As a user, I see a clear daily reward summary — e.g., "You studied 3h 15m today" — surfaced on the Home dashboard and/or Study tab, combining Pomodoro-tracked focus time and Study Mode session time, broken down by how (which subject/session type) where possible.
- US-18a: As a user, I can log study time manually (subject, duration, date) without running a timer — always shown as "Manual" in Timeline/Insights, never mixed indistinguishably with timer-tracked time. Added 2026-11-16.
- US-15a: As a user, before a Study Timer session actually starts, I see a brief review of that session's Allowed Apps and break rules, and confirm before it begins. Added 2026-11-16.
- US-21a: As a user, my "study day" runs from 4 AM to 4 AM (not midnight to midnight) — decided 2026-11-16 — so a late-night study session isn't awkwardly split across two different "days." This boundary is specific to Study Mode; other features' daily resets are unaffected.

**Study screen structure — v91, 2026-12-05, human directive D-090** (prototype `index-v91.html`, after five reference screenshots the human supplied; layout only — the user stories above are unchanged): the Study tab is a compact "You studied … m today" hero (the daily reward summary of US-21, with the subject split and a small goal ring) → the Pomodoro card (big time, a minute ruler and 25 / 50 / 90-minute chips — **fixed durations only, no open-ended "∞" session**; rows Subject · Allowed apps · Notification Block = US-33; ▶ Start session, still followed by the US-15a review) → Ambient Sound and Manual Log (US-18a) rows → tabs **Insights / Goals / Subjects / To-Do** (US-18, US-19, US-20; the Timeline and the subject-wise breakdown live in Insights, the Insights range is Today / Last 7 days / Last 30 days). Nothing is stacked on one page any more.
**Study screen — v92, 2026-12-05, human directive D-091** (prototype `index-v92.html`; user stories unchanged): the Pomodoro minute ruler is a **scrollable dial** (snap strip 5–90 min; the tick under the centre highlight is the focus length); the Subject row opens an **in-app subject picker sheet** (colour dot · name · today's total, "No subject", "+ Add subject" — no native select popup); the Add and Edit subject sheets offer **12 colours**; Study settings has a **Reset** that restores only the timer presets (25 / 5 / 15 · every 4) and the Allowed Apps list (Calculator, Notion) — the daily goal, subjects, sessions, to-dos and breaks stay; the hero's circular ring is drawn in **the subjects' own colours**, each arc sized by that subject's share of today's study (the same colours as the Insights "Subject share" donut), so the most-studied subject is visible at a glance.
**Study screen — v93, 2026-12-05, human directive D-092** (prototype `index-v93.html`; user stories unchanged): the Pomodoro minute ruler is a **dense ruler** (a tick every minute 5–90, a label every 5, a centre needle); the **daily goal** has its own ruler in Study settings — **1 h … 16 h** in 15-minute steps, **4 h by default and after Reset** (US-19); the short break is 1–14 min and the long break 15–30 min. Wave: the photo-matched **gradient sits above the hero photo** (the heading band), not on the photo (Epic H note in `02_AppFlow.md` §10b).
**Study screen — v94, 2026-12-05, human directive D-093** (prototype `index-v94.html`; user stories unchanged): a **manual** study entry can be **edited and deleted only on the day it was added** (study days run 4 AM–4 AM) — from the Manual Log screen's "Today's manual entries" card and from the Insights timeline row (edit = subject + minutes, the day fixed to Today; delete = confirm box); manual entries of earlier days and every timer-tracked session stay read-only; **nothing else in Study changes**. Wave: the heading tint above the hero photo is **lighter** (30 % of the photo's top tone, normal heading colour) and **disappears once the hero is scrolled away** (Epic H note in `02_AppFlow.md` §10b).
**Study screen — v95, 2026-12-05, human directive D-094** (prototype `index-v95.html`; user stories unchanged): the Manual Log screen's date is chosen in the **Focus Profile's wheel date picker** (DAY / MONTH / YEAR, the chosen date large on top, Cancel / Done) instead of the native date input; the year column runs this year − 5 … this year and a **future date is refused** — a study log may be for today or any earlier day. Nothing else in Study changes.
**Strict Focus, Keep Me Out, Safety Mode — v100, 2026-12-05, human directive D-100** (prototype `index-v100.html`, after two reference screenshots; user stories unchanged): the three lock modes and a strict Study session start through one **timer sheet** — a dial, the end time ("now → ends hh:mm"), an "I understand" checkbox that gates the start, "SLIDE TO START" (`02_AppFlow.md` §3b–§3d dated notes, §9 amendment); **Strict Focus becomes a standalone timed mode too** (a "Strict Focus mode" card on its page, 5 m … 4 h, 30 m default — it ends by itself, nothing is logged as study); and a running Strict Focus can be **ended once a day** by a biometric check or the Self-Lock PIN (the US-15a review row says "one bypass a day"; `05_Schema.md` §2.1 `strictBypassDay`).
**Lock My Phone · the never-blocked system apps · the Study timer in every lock — v101, 2026-12-05, human directive D-101** (prototype `index-v101.html`, after one reference screenshot of a lock screen; user stories unchanged): (1) the timer sheet that gates Strict Focus mode / Keep Me Out / Safety Mode shows **the Study session's timer — the minute ruler** — instead of the half dial, and a strict Study session needs no timer of its own (Begin starts it); (2) a standing rule — **the default dialer, contacts, messages and camera are never blocked by anything** (every blocker, the lock tools, the Honesty Reminder, Lock My Phone); (3) a new Focus Hub tool **Lock My Phone**: for a set time only the four system apps, up to three apps chosen while turning it on and Focus Harbor open; everything else meets a lock screen with the remaining time and the apps that still open — designed from the photo's spirit, not copied.
**The strict Study sheet without the dial · the Strict Focus page redesigned · Lock My Phone 5 min … 3 h and its lock screen — v102, 2026-12-05, human directive D-102** (prototype `index-v102.html`, after two reference screenshots of a lock screen; user stories unchanged): (1) a Study session started with Strict Focus on goes through the Session Review → **Continue** → the timer sheet above it → the box ticked → Slide to start, as the human liked it in v100, but the sheet has **no dial** — it shows the Study minute ruler; (2) the Strict Focus screen has a new layout (a dark hero card for the mode — off / on with the seconds left — four rule tiles, the sessions default, the steps, Open Study); (3) Lock My Phone offers **5 min … 3 h** and **the lock screen comes up at once** — it is the only screen of the phone while the lock lasts (no home screen): Focus Harbor on top, the clock card with seconds and "ends hh:mm", **one parachute key a day** (the slide with the parachute knob spends it and unlocks; unused keys are not carried over), End early · Self-Lock PIN, the chosen apps with the dialer beside them at the bottom (they open from there), and after 10 s without a touch the **always-on display** (the dim clock only). The never-blocked rule of D-101 stands.
**The strict Study sheet without any time picker · the Wave preset card on the lock screen — v103, 2026-12-05, human directive D-103** (prototype `index-v103.html`; user stories unchanged): (1) the sheet a strict Study session goes through (Continue → the sheet above the Session Review → the box ticked → Slide to start) has **no time picker at all** — the length is the Study timer's own value, set on the Study tab; the from–to card, the checkbox and Slide to start stay; (2) the standalone Strict Focus mode's sheet is untouched (its time picker with the ruler stays as it is); (3) on the Lock My Phone lock screen a **Wave preset card** plays the 13 presets — tap = play, swipe left / right = the next / previous preset — and nothing else (no mix, My Audio, Quran or any other sound option) can be started from that screen.
**Strict Focus without the centre line · the Focus Hub cards a bit more compact · the lock screen's preset card in the key row, the small PIN button, a silent lock and one even grid of app tiles — v104, 2026-12-05, human directive D-104** (prototype `index-v104.html`; user stories unchanged): (1) while Strict Focus is on (the standalone mode or a strict Study session) the running session shows no "Today · ongoing …" line under the title — the standalone Strict Focus mode shows its name once, as the "Strict Focus" badge at the top left (the centre title, which repeated the same words, is gone with the line); a strict Study session keeps its subject as the title next to the badge; a normal session keeps its line; (2) the Focus Hub's cards are a bit more compact (smaller padding, gaps, icon tiles and min-height — the same cards in the same order; the Protection Overview's cards are unchanged); (3) on the Lock My Phone lock screen the Wave preset card takes the Self-Lock PIN card's place in the key row — the preset's photo fills the card and there is **no control button**: a light reduced opacity while the shown preset is not playing, full opacity while it plays; a tap on the card = play (a second tap = pause), a swipe left / right = the 13 presets one by one; (4) End early · Self-Lock PIN becomes a small dimmed button of its own (same action); (5) **no notification shows while Lock My Phone is on** — the "Lock My Phone on" notification is gone, every in-app notification is held back during the lock, and the "Lock My Phone ended" notifications after the key slide / the timer are dropped (the toasts stay); (6) the apps that still open are one even grid of same-size tiles — Phone · Contacts · Messages · Camera + the chosen apps + Focus Harbor — and the "Open while locked" label is removed from the lock screen.
**The lock screen's Wave card without the counter · the slide bar's radius matched to the cards · the lock screen reachable again · a customizable Focus Hub with the new preset order — v105, 2026-12-05, human directive D-105** (prototype `index-v105.html`; user stories unchanged): (1) the Wave preset card on the lock screen shows no "n / 13" counter any more (the 13 dots stay); (2) SLIDE TO EXIT takes the app cards' corner radius (24 px, was the 29 px pill); (3) while the phone is locked the lock screen is reachable from inside the app — Home's "Phone locked · until hh:mm · Lock screen" banner and the Lock My Phone page's "Lock screen" button; (4) the Focus Hub's two groups are preset as *Focus tools* = Focus Profile · Strict Focus · Calm Space · Lock My Phone and *More focus tools* = Study Mode · Clock · Keep Me Out · Honesty Reminder · Safety Mode · Mindful Scroll · **App Blocker** (the home feature, one screen) · Quick Fix, and the sliders icon on *More focus tools* opens **Customize Focus Hub** — reorder by dragging the handle, move a card between the two groups, Reset = the preset (`02_AppFlow.md` §3-2).


### Epic H — Wave (Ambient Sound)
**Fully redesigned 2026-11-16** — see `02_AppFlow.md` §10 for the complete spec; the catalogue below supersedes the earlier 40-sound figure.
- US-22: As a user, I can play and mix ambient sounds (now 60 sounds across Rain/Nature/Animals/Places/Transport/Things/Urban-City/Noise-Tones — Transport restored as its own category and five sounds added by D-111) simultaneously, save up to 3 custom mixes, and control playback from the notification/lock screen.
- US-23: As a user, I can listen to Quran audio with playback position resumed automatically, even after an app restart.
- US-22a: As a user, I can load one of 12 ready-made Presets, and turn on Shuffle so a multi-sound preset's mix varies over time instead of feeling identical for the whole session. Added 2026-11-16.
- US-22b: As a user, wherever I navigate in the app while Wave audio is playing, a thin persistent mini-player appears so I always know something's playing and can stop it from anywhere, without hunting for which app is making sound. Added 2026-11-16.
- US-22c: As a user, I trust that every sound in the library has had its actual license checked before being shipped — Focus Harbor doesn't claim a recording is freely usable just because a similarly-named one is. Added 2026-11-16 (`02_AppFlow.md` §10e).
- US-22d: As a user, while my own audio is loaded in Wave I see an audio badge on the mini player (where the Quran badge appears for Quran audio) and can open My Audio from it; in the My Audio sheet a **Recent** list shows up to 10 recently played audios and, separately, up to 3 recently played folders by name — tapping one plays it — and a **Clear recent** button empties the list. Added 2026-12-05 (human directive D-094; `02_AppFlow.md` §10b + §10i).
- US-22e: As a user, the mini player's badge tells me what is playing — the book icon while Quran audio plays and the music icon while my own audio plays, never both and never neither (the D-094 regression that dropped the book badge is fixed). Added 2026-12-05 (human directive D-095; `02_AppFlow.md` §10b).

### Epic I — Reports & Insights
- US-24: As a user, I can view Daily/Weekly/Monthly reports covering screen time, per-app usage, blocked attempts, focus time, and study time, so I can see trends over time.

### Epic J — Settings & Commitment
- US-25: As a user, I can customize my Home dashboard (reorder/show/hide cards).
- US-25a: As a user, I can reorder the six Quick Access cards and all six always stay on Home — there is no hide toggle (reorder only). Added 2026-12-05 (human directive D-095; `02_AppFlow.md` §2g).
- US-25b: As a user, the Home greeting calls me "Guest" (English) / "অতিথি" (Bengali) until I type my own name in Customize Home. Added 2026-12-05 (human directive D-095; `02_AppFlow.md` §2b).
- US-26: As a user, I can enable Commitment Mode and uninstall protection so I can't easily abandon my own goals mid-relapse.
- US-27a: As a user, every toggleable feature shows a clear status badge (Active/Off/Scheduled/Paused) rather than just a bare toggle, so I'm never confused about why something is or isn't blocking right now. Added 2026-11-16.
- US-27: As a user, I can switch between Dark, Light, and System theme, and between English and Bengali. (Green theme removed from scope 2026-11-13 — closing Phase 0.7 by dropping it rather than deciding its differentiation.)
- US-61: As a user, my Self-Lock PIN is exactly 5 digits, and I can optionally unlock with my fingerprint instead of typing it. Added 2026-11-30.
- US-62: As a user, if I forget my PIN, I can recover access via my phone's own biometric/device authentication (never a second person's Guardian PIN), set a new 5-digit PIN, and have my fingerprint preference carried over automatically. Cancelling or failing that authentication never silently changes my security state — I always land back on a clear retry screen. Added 2026-11-30.
- US-63: As a user, wrong PIN attempts follow a defined lockout (5 attempts → 15s lockout, next 3 → 15s each, 9th → Recovery offered) — resolved 2026-12-01, was previously undefined. A full phone restart clears the lockout and counter; just closing/force-stopping the app doesn't.
- US-64: As a user, if my device has no usable biometric or device-credential authentication at all, Recovery falls back to typing the word RECOVERY as an intent confirmation — not an identity check, and never offered when real device authentication is actually available. Added 2026-12-01.
- US-65: As a user, the Set New PIN screen deliberately allows screenshots/screen recording (no FLAG_SECURE) — an explicit approved choice, not an oversight. Added 2026-12-01.

### Epic K — Craving Support (Calm Space)
**Clarified 2026-11-13: Calm Space is NOT an emergency-calling/location feature.** It is a craving/urge-resistance tool for the moment a user feels tempted to view adult content, or to disable Main Protection/uninstall the app in order to reach adult content.
- US-28: As a user, I can enter Calm Space with a single direct tap on its Quick Access card — no confirmation step, since this is a supportive action, not a destructive one.
- US-29: As a user, inside Calm Space I'm guided through a fixed breathing exercise (4-second inhale / 4-second exhale, looping) to help me ride out the urge, similar to a simple yoga-style breathing practice.
- US-30: As a user, each Calm Space session runs for a fixed 10 minutes; when it ends, I can immediately start another 10-minute session if I still need it. I can exit at any time before that.
- US-31: As a user, my use of **Breathing Exercise, Mindful Pause, and Grounding Exercise** is completely private — never tracked, counted, or shown anywhere. (Scope narrowed 2026-11-16 — see US-31a below for the two activities now exempted.)
- US-31a: As a user, Calm Space now offers 6 activities total: Breathing Exercise, Mindful Pause (1/3/5 min), Grounding Exercise (5-4-3-2-1), Brain Dump/Worry Journaling, Thought Labeling/Reality Check, and Worry Time. Added 2026-11-16.
- US-31b: As a user, Brain Dump and Worry Time save my entries/schedule **locally on my device only, never cloud-synced** — a deliberate, narrow exception to Calm Space's otherwise-strict zero-persistence rule, because saving entries and scheduling reminders are the whole point of those two activities. Added 2026-11-16.
- US-31c: As a user, I can independently turn Thought Labeling and Worry Time on/off; turning Worry Time off also cancels its reminder. Added 2026-11-16.
- US-31d: As a user, no Calm Space activity is ever presented as a guaranteed anxiety cure or medical treatment, and none of them have a streak, score, or mandatory goal. Added 2026-11-16.
- US-31e: As a user, in the Grounding exercise every step offers "Next step" (nothing is skipped or scored), the fifth step ends in a quiet, theme-matched completion screen, and opening Grounding again starts a fresh session; the Worry Time's time of day is chosen in the Focus Profile's wheel time picker. Added 2026-12-05 (human directive D-095; `02_AppFlow.md` §11).
- US-31f: As a user, in Grounding the step button reads "Skip this step" until I have found something on that step, then "Next step" — and "Done" on the last step; in Calm Space settings the worry-time card sits centred without an icon. Added 2026-12-05 (human directive D-096; `02_AppFlow.md` §11). *D-098 (2026-12-05):* the button changes only once ALL n things of the step are found — one "Found one" is not enough.

### Epic L — Notification Control
**Added 2026-11-13** — present in the source specification (Notification Control) but missed in the initial PRD pass; filling the gap now.
- US-32: As a user, I can silence notification banners from specific apps I choose, so distracting notifications don't pull my attention even when I'm not actively scrolling.
- US-33: As a user, I can enable "Silence during Focus Session" so all non-whitelisted app notifications are suppressed automatically while a Pomodoro Focus Session (Study Mode's Study Timer) or an active Schedule Blocker window is running.
- US-34: As a user, Focus Harbor's own notifications (Focus Session segment transitions, Study Session completion, Timer completion) are never silenced by the above — they're a separate, always-on category I can only control via their own toggle.
- US-35: As a user, I can individually toggle sound and/or vibration for Focus Harbor's own completion notifications (Focus/Study/Timer), independent of the app-silencing rules above.

### Epic M — Adult Content Protection (NSFW Detection)
**Scope finalized 2026-11-13** (model/algorithm selection remains open — see Non-Goals and Phase 0.4/0.5 in `06_Plan.md`).
- US-36: As a user, I'm protected from adult content by a real-time, on-device scanning layer that works (a) in the browser as an additional layer above DNS-level website blocking, and (b) **in specific apps I select** (with Facebook/YouTube-type apps and the Browser pre-checked as presets, plus any other app I add myself) — **revised 2026-11-13**: this is a user-selected app list, not a blanket system-wide scan of every app, to keep battery/performance impact manageable.
- US-37: As a user, I choose how detections are handled in Settings: **Blur** (content blurred in place, tap to reveal) or **Exit immediately** (force-exit the app/browser the moment content is detected, no countdown). Exactly these two modes exist — no others.
- US-38: As a user, I can fully turn NSFW detection off from Settings if I choose.
- US-39: As a user, gallery/local-storage photos and videos are **not** proactively scanned in MVP — detection only runs on content actively rendered on-screen in real time, within my selected scan targets.
- US-40: As a user, I can set a Scan Frequency (High/Balanced/Battery Saver) so I can trade off detection responsiveness against battery usage, independent of which apps I've selected and independent of Low RAM Mode.
- US-41: As a user, scanning automatically pauses whenever my screen is off or locked, so it isn't running when there's nothing on-screen to scan.

### Epic N — Mindful Scroll (Focus Hub)
**Fully specified 2026-11-13** (was previously just a named placeholder under Epic focus-hub features).
- US-42: As a user, I can turn Mindful Scroll on for any social media app I choose (not limited to short-form video apps) — Facebook, Instagram, Twitter/X, TikTok, Reddit, LinkedIn, Snapchat are pre-checked presets, and I can add or remove any app.
- US-43: As a user, the friction trigger uses **both** a scroll count (3–10, default 3) **and** a minimum continuous-scroll duration (10–30 seconds, default 15) — **finalized 2026-11-13** as a hybrid signal, since count alone can't distinguish a quick deliberate flick-burst from genuine extended doomscrolling. A 2-second scroll-inactivity gap resets both.
- US-44: As a user, when both thresholds are met, I see a brief (1–2 second) calm pause overlay with the reflective question **"Still looking for something, or just scrolling?"** (locked copy, 2026-11-13) rather than being blocked outright — it's a nudge to notice I've been scrolling, not a hard stop. The window resets and can trigger again if I keep scrolling.
- US-45: As a user, I understand (and the app never overstates) that this is a brief pause-based nudge, not a literal slowing of scroll speed — Android doesn't allow directly throttling another app's touch input, so the overlay-pause is the real mechanism, not marketing spin on top of something that doesn't exist.

### Epic O — Quick Fix (added 2026-11-16, inspired by a reference app's diagnostic tool)
- US-46: As a user, when a blocking feature stops working, I can open Quick Fix and see, in one place, the live status of every permission/special-access the app uses (Granted / Not Granted / Needs Repair).
- US-47: As a user, I can tap Repair on a stuck item, and the app attempts an in-app soft-reset (re-registering internal listeners, clearing stuck state) — I understand this fixes Focus Harbor's own stuck state, not an OS permission or my phone's battery policy, which I'd still need to fix in system settings if that's the actual cause.
- US-48: As a user, if Repair doesn't help, I'm shown the fallback: toggle the feature off/on, or restart my phone.

### Epic P — Clock, Timer & Stopwatch (gap fix, added 2026-11-16)
**No epic existed for this feature at all before now**, despite it being in `02_AppFlow.md` since the first pass — found and fixed during this redesign.
- US-49: As a user, each of Clock, Timer, and Stopwatch opens as a distraction-free, full-screen utility — no header, no bottom nav, no status bar, by default.
- US-50: As a user, tapping the screen briefly reveals controls (navigation between Clock/Timer/Stopwatch, Settings, Back/Exit), which auto-hide again after 2 seconds of no further interaction; interacting with a visible control doesn't hide it mid-interaction.
- US-51: As a user, I can long-press the clock face to switch between Digital and Analog styles, and the app remembers my choice.
- US-52: As a user, when a Timer reaches zero, I hear a sound and see how long it was originally set for — this is the one case where controls stay visible rather than auto-hiding, until I dismiss/reset.
- US-53: As a user, I can only run one Timer at a time (no multi-timer in this phase).
- US-54: As a user, Timer and Stopwatch keep running accurately through control auto-hide, orientation changes, and the screen turning off.
- US-55: As a user, I understand this Timer/Stopwatch is a **separate, general-purpose utility from the Study Timer (Pomodoro, Epic F)** — they don't share an engine, and using one doesn't affect the other.

### Epic Q — Focus Hub Restructure, Protection Health & Global Search (added 2026-11-16)
- US-56: As a user, Focus Hub shows a Protection Overview (Main Protection, App Blocker, Schedule Blocker, Reels & Shorts Blocker, Protection Health) in a compact two-column grid, where each item's status always reflects real system state — never just a toggle's position, and never blanket-hidden just because Main Protection is off.
- US-57: As a user, tapping a Focus Hub card's main surface opens that feature's full screen; tapping its quick-action/expand control instead inline-expands basic controls without leaving Focus Hub.
- US-58: As a user, I get a richer Protection Health view when something's wrong — an overall Healthy/Needs Attention/Error tier, per-component diagnostics (Active/Inactive/Permission Required/Service Not Running/Configuration Error/Checking), and a Fix Now action per problem that deep-links to the right settings and re-checks on my return. Supersedes the earlier simpler Quick Fix (Epic O).
- US-59: As a user, every applicable feature across the whole app uses the same status vocabulary (Active/Inactive/Scheduled/Paused/Permission Required/Error), so status always means the same thing wherever I see it.
- US-60: As a user, I can search the entire app (Focus Hub, Study, Wave, Settings, Help) in Bengali or English, see ranked results, filter by category, and jump straight to a result — search never changes a setting for me. My last 10 searches are saved locally (no cloud/account history) and I can clear them.
- **Dated note 2026-12-05 — human directive D-105 (v105):** Focus Hub's card groups are preset (*Focus tools* = Focus Profile · Strict Focus · Calm Space · Lock My Phone; *More focus tools* = Study Mode · Clock · Keep Me Out · Honesty Reminder · Safety Mode · Mindful Scroll · App Blocker · Quick Fix) and **customizable** — the sliders icon on *More focus tools* opens Customize Focus Hub (drag to reorder, move a card between the two groups, Reset = the preset); **App Blocker** is a Hub card now (the same screen as Home → Quick Access → App Blocker, §6 of `02_AppFlow.md` — nothing about App Blocker changes). Full text in `02_AppFlow.md` §3-2.

## 4. Success Metrics (MVP)

| Metric | Target |
|---|---|
| D1 Retention | ≥ 40% |
| D7 Retention | ≥ 20% |
| Main Protection enabled within first session | ≥ 60% of new users |
| Avg. blocked attempts / active user / day | tracked, no fixed target (baseline metric) |
| Avg. daily study/focus time logged / active user | ≥ 45 min |
| % users with Focus Streak ≥ 3 days | ≥ 25% |
| Crash-free session rate | ≥ 99.5% |

## 5. Out of Scope (Non-Goals) — MVP

- ❌ **No Premium/Subscription system, no paywall UI of any kind.** The app is fully free in this phase.
- ❌ **No mandatory Local VPN.** Main Protection must function via DNS + Accessibility without requiring VPN; VPN is optional only.
- ❌ No copying Social Sentry's design directly — Focus Harbor must have its own identity.
- ❌ No renaming of approved navigation labels, section names, or feature names without explicit human approval.
- ❌ No finalizing the App Blocker icon — it remains on HOLD until the human decides.
- ❌ Calm Space must never become an emergency-calling/SMS/location-sharing feature. That earlier framing is explicitly rejected (see Epic K) — do not add telephony, SMS, or location permissions/logic to Calm Space under any circumstance.
- ❌ No logging, counting, or surfacing of Calm Space usage anywhere in the app (Epic K, US-31) — do not add a database table, analytics event, or Reports metric for Calm Space sessions.
- ❌ No finalizing the NSFW AI model/algorithm choice, its accuracy characteristics, or performance claims — flagged as a pending technical-feasibility decision (Phase 0.4/0.5). Note: the *feature's behavior and scope* (Epic M) is finalized; only the underlying detection model/pipeline is still open.
- ❌ No proactive gallery/local-storage scanning for adult content in MVP (Epic M, US-39) — detection is real-time, on-screen content only.
- ❌ No inventing new features, screens, or design decisions not present in the approved spec (`/docs` files) without flagging to the human first.
- ❌ No treating a "proposed" value (marked as such in `03_UI_Spec.md` or elsewhere) as final/locked.
- ❌ No iOS version in this phase — Android only (min SDK Android 14, target Android 16).
- ❌ No Parent/Guardian PIN. Decided 2026-11-12: Self-Lock PIN is the only PIN mechanism in MVP.

Any task that touches the above must be flagged back to the human architect before implementation, not silently built.
