# 06_Plan.md — Atomic Implementation Checklist (Android) — FINAL STATE

> **Agent instruction:** work top to bottom. Do not start a task whose dependencies (listed above it) are unchecked. After completing each task, mark it `[x]`, add a one-line note to the Change Log, and commit. Never batch unrelated tasks into one commit. If a task touches a Non-Goal, a "HOLD" item, or a "pending spec" item named in `01_PRD.md` or `02_AppFlow.md`, **STOP and ask the human instead of guessing.**
>
> **How this version was made.** The original plan was amended in place over many rounds; this version states every task as it stands *after* all amendments (the superseded wording — 12 presets, 55 sounds, YouTube, two clock styles, "Student Focus takes priority", the 5-wrong-attempt lockout, the 3-dot menu, Ambient Sound under Study, the lock `clockStyle` — is gone). The original text with its full Change Log is kept unchanged in `docs-original-amended/06_Plan.md`. Section references use the current numbering of `02_AppFlow.md` / `03_UI_Spec.md` / `05_Schema.md`.
>
> **Status of the Android build.** Per the original Change Log, tasks **1.1–1.5 were started** (Gradle setup, Room entities, the preferences repository, the Compose theme, the bottom-nav shell) in a separate Android Studio workspace that is **not part of this package** — treat them as "to verify / re-create", not as present. Everything else is unbuilt. The approved prototype (`prototype/index.html`) is the behavioural reference for every screen.

---

## Phase 0 — Outstanding decisions before build
These are not coding tasks — they are decisions that must be closed before the dependent tasks are unblocked. List them, do not guess them:

- [x] 0.1 App Blocker icon — **`apps-off`** (Tabler); Keep Me Out `door-closed`, Lock My Phone `mdi-cellphone-lock`, Calm Space `mdi-sprout` (`03_UI_Spec.md` §5).
- [x] 0.2 Final Home design — approved in the prototype: header (wordmark + locked tagline "Find your calm. Protect your focus." + language / theme toggles, no app-icon box), the Hero Stat Row ⇄ Greeting top card, the horizontal Protection Card (icon badge + toggle + Private DNS / Permissions status row), the Study Goal Card, the 3 × 2 Quick Access grid (icon + title + description, sliders icon), the rolling-hills background, glass cards. `02_AppFlow.md` §2, `03_UI_Spec.md` §6a.
- [x] 0.3 Calm Space — a craving / urge-resistance tool, **not** emergency calling / SMS / location; six activities, the privacy carve-out for Brain Dump / Worry Time. `01_PRD.md` Epic K, `02_AppFlow.md` §11.
- [x] 0.4 Adult-content **model direction** — an open-source pre-trained on-device model (e.g. a TFLite port of Yahoo Open NSFW), not custom-trained (`04_TRD.md` §2). **Remaining:** the exact model version + accuracy / performance benchmarking — validated in Phase 4, not a Phase 0 blocker.
- [ ] **0.5 Technical feasibility review** — Accessibility-based blocking reliability across OEMs and on-device NSFW performance on low-end devices. Partially mitigated: the battery-optimisation onboarding step (`02_AppFlow.md` §1; since D-118 it guides only the battery exemption — one row) and the Honor / MagicOS coverage. **Designated test device: Honor 400 Lite** — real-device testing (task 4.10) is still required to close this item.
- [x] 0.6 Reports entry point — Home's Hero Stat Row only (`02_AppFlow.md` §13).
- [x] 0.7 "Green" theme — out of scope; Light / Dark / System only.
- [x] 0.8 Parent / Guardian PIN — out of scope; the Self-Lock PIN only.
- [ ] **0.9 (added) Architecture sign-off** — `04_TRD.md` §2 states the stack (Kotlin · Jetpack Compose · Room · DataStore · MVVM · AccessibilityService · Media3 · Min SDK 34 (Android 14) · target 36 (Android 16)) as locked for implementation; the original log records it as *not formally declared final*. A one-line confirmation from the human closes it.
- [ ] **0.10 (added) Sound-asset route for Wave** — real Moodist recordings after per-recording licence verification (`05_Schema.md` §2.10b, `02_AppFlow.md` §10e) **or** porting the prototype's in-browser synthesis recipes (`prototype/parts/audio.js`). Both keep the 60 ids / names / categories / briefs; decide before task 3.5.

---

## Phase 1 — Project setup, core data layer & Main Protection

- [x] 1.1 Android project — `build.gradle.kts`, `settings.gradle.kts`, `app/build.gradle.kts`, `AndroidManifest.xml` (permissions mapped 1:1 to `04_TRD.md` §4a — exactly the eight). **Launcher icon:** the adaptive / legacy mipmaps generated from `assets/logo/exports/` (the vector source `icon-128.png` + 192 / 512 / 1024 PNGs), not a Studio wizard. *(Started earlier in a separate workspace — verify.)*
- [x] 1.2 Room database + every entity of `05_Schema.md` §2 with `exportSchema = true` and the JSON committed under `/app/schemas`. DAOs come with their feature's repository (not pre-built). *(Started earlier — verify against the final schema: `Schedule` is the Focus Profile, `lockphoneJson` / `hubJson` / `strictBypassDay` / `lockKeyDay` / `recentJson` / `clockStyleJson` are present, the retired history rows are absent.)*
- [x] 1.3 `AppPreferencesRepository` with an `ensureDefaultRow()` bootstrap, called once from `FocusHarborApplication.onCreate()`. The row's defaults must equal the prototype's `DEFAULTS` (`prototype/parts/core.js` L81).
- [x] 1.4 Compose theme — `Color.kt` (the exact hex tokens of `03_UI_Spec.md` §2, Light / Dark), `Type.kt` (the named type tiers), `Theme.kt` (`FocusHarborTheme`, driven by `AppPreferences.theme`). **Fonts:** Inter and Noto Sans Bengali / Hind Siliguri as bundled font resources (the prototype declares no `@font-face` — it relies on the system; the app must bundle them). *(Started earlier — verify.)*
- [x] 1.5 Bottom Navigation shell — 5 tabs, fixed order (Home · Focus · Study · Wave · Settings), the Lucide / Tabler / MDI glyph set of `03_UI_Spec.md` §5, the 18 dp-radius frosted-glass bar with no dividers. *(Started earlier — verify.)*
- [x] 1.6 First-Time Setup flow (incl. the D-116 restricted-settings hint on the Display-over / Accessibility steps) — Tutorial page → Private DNS → Display over apps → Accessibility → Battery optimisation (informational — one row + Open, no checkboxes, D-117; Autostart / Background Running rows removed, D-118; Next unlocks after Open has been tapped once, result ignored, D-119) → Verification → Enable Main Protection (`02_AppFlow.md` §1); manufacturer detection with a generic fallback; a rationale before every system permission dialog.
- [x] 1.7 Private DNS verification + tamper detection (DNS = AdGuard Family DNS; flips `protectionEnabled` false + the Home OFF composition + the alert banner on tamper).
- [x] 1.8 Accessibility permission check + fail-safe (blocking no-ops with a visible banner if the permission is revoked; boot-race fix 7 Dec 2026: 20 s start grace for an enabled-but-unbound service, offline is not DNS tamper).
- [x] **1.8b (added, D-120)** Repair card on the Accessibility step when the service is **enabled but stopped** (title · body · Open Accessibility settings · OEM background-start row for recognised OEMs only · Re-check; shown only in that state) — `02_AppFlow.md` §1 subsection "Accessibility service enabled but stopped"; strings `access_repair_*` in `strings/strings-docs-only.json`. **Accepted 8 Dec 2026** (built in 9f84546 as a three-step card; CI run #20 green on 4199d03; device pass on the Honor 400 Lite).
- [x] 1.8a Usage Access check + the lazy request on Home (`02_AppFlow.md` §2h) — not part of the setup gate.
- [x] 1.9 **Boot splash** (`02_AppFlow.md` §0a): the storm → shelter scene (inline vector / Compose animation per the approved timing) when Splash animation is ON, the logo + light sweep when OFF, the first-launch rule, reduce-motion, the destination rule.
- [x] 1.10 **Checkpoint:** fresh install → splash → Home with the Protection OFF card → tap it → setup → Protection enabled → Home; then revoke a permission → the OFF state and the banner show.

---

## Phase 2 — Blocking, usage limits & Focus Profiles

- [x] 2.1 `AccessibilityService` for foreground-app / surface detection — Instagram Reels, YouTube Shorts, Facebook and Facebook Lite short videos (< 3 min) and full videos, Instagram / Facebook Stories, TikTok as a full-app block, the YouTube comments section (§4).
- [ ] 2.2 Attempt counting (per app, survives the block card) + the 10-second hard-lock screen (§4); Safety Mode's first-attempt lock (§3d).
- [ ] 2.3 Reels & Shorts settings screen — the toggles grouped by app in the fixed order Facebook · Facebook Lite · Instagram · YouTube · TikTok with the defaults of `05_Schema.md` §2.1, the Accessibility banner (the prototype's "Try it" button is prototype-only — not built, `02_AppFlow.md` §0b).
- [ ] 2.4 App Blocker — full block / daily time limit / whitelist per app; the four system apps as fixed no-control rows; TikTok absent; daily reset at midnight via WorkManager (§6); Smart Limit Enforcement (pre-limit warning, block, PIN-gated Temporary Unlock drawing from the Allowance).
- [ ] 2.5 Website Blocker — custom list on `BlockedWebsite`; adult sites DNS-driven; **redirect in place** to `websiteBlockerRedirectUrl` (default `https://www.hadithbd.com/`), never a force-exit (§6).
- [ ] 2.6 Focus Profiles — list (built-ins first, On / Off switch, chips), the edit sheet (START / END cards, wheel time and date pickers, Active Days, App Block, Schedule type, Notification Block, Honesty Reminder), "Most Restrictive Rule Wins", Temporary Bypass (§7; `05_Schema.md` §2.3).
- [ ] 2.7 Pause & Emergency Allowance — one pool (30 min default, 180 cap) across the four actions; Quick Pause 1 / 5 / 10 / Custom; the pause sheet; actual-usage metering; the configurable reset time; two separate 10-minute Extra Emergency Grants; PIN-gated Complete Off; Pause History (`PauseLog`, `EmergencyAllowanceState`); the §8f edge cases.
- [ ] 2.7a Wire the bypass into Focus Profiles, Reels & Shorts and the Study Early Exit — all PIN-gated through the same pool / grants.
- [ ] 2.8 Self-Lock PIN setup / verification (5 digits, Keystore-backed hash) with the optional fingerprint preference (BiometricPrompt); the Set New PIN two-step screen (§16c); no Google Sign-In, no Face Auth.
- [ ] 2.8a The Lockout Policy of §16a — **1st–2nd wrong: no lockout · 3rd–8th: 15 s each · 9th: Recovery**; fingerprint disabled during lockout; persists across app close; a phone restart clears it.
- [ ] 2.8b The Recovery flow of §16b (Android device auth; the `RECOVERY` typed fallback only when no device auth exists; 2 s error; Try Again; straight to Set New PIN; atomic save; no `FLAG_SECURE` on the Set New PIN screen).
- [ ] 2.9 **The focus tools** (§3b–§3e, §3i; the prototype's *Try it outside the app* buttons are prototype-only — not built, `02_AppFlow.md` §0b): Strict Focus (the sessions default, the standalone mode with its timer sheet, the once-a-day biometric / PIN bypass, the rule tiles, the abandoned-session log) · Keep Me Out (timer sheet 15 m … 24 h, lockouts, Release with PIN) · Safety Mode (timer sheet 30 m … 8 h + 6 AM, the four effects, PIN + confirmation to end) · Honesty Reminder (the pause overlay with the ring / ripple / countdown / reminder line, the ladder, the question card or the automatic open, the 30-second turn-off breath) · Lock My Phone (5 min … 3 h, the lock screen with the clock card, parachute key, Wave preset card, SLIDE TO EXIT, the apps grid, the always-on display, no notifications, the way back) · Panic Mode (inside Calm Space) · the shared **timer sheet** (minute ruler, range card, understanding checkbox, Slide to start). The **four system apps are never blocked** by any of them — enforce in one place (`blockingAllowed()` in the prototype).
- [ ] 2.10 **The block screens** — one per tool plus the generic App Blocker / Focus Profile / Reels cards ("Attempt n of 3"), each with exactly one primary action where the rule allows it (§8h).
- [ ] 2.11 **Quick Settings tiles** (Focus Harbor, Safety Mode) and the notification action "Calm me down" (§3f).
- [ ] 2.12 **Checkpoint:** every tool blocks, releases and logs as §3 / §8 say; whitelist and the system apps are exempt from all.

---

## Phase 3 — Focus Hub, Study Mode, Wave, Clock, Calm Space, Home

- [ ] 3.1 Pomodoro state machine (§9a) under Study Mode: Focus → Break auto-cycle, the long-break rule (every 2–6, default 4), pause / resume, break-time app restriction, the Session Review, Strict Focus per session, the Early Exit → Allowance rule.
- [ ] 3.1a The **running session screen** (§9a; `03_UI_Spec.md` §7.9): full-screen dark view, the header rule under Strict Focus, the desk-and-lamp drawing, the countdown + progress line + two live stats, the bars' 6 s auto-fade, the bottom bar (rotate · X on a 3-second hold · minimize), the calm-sound icon (Forest Walk through Wave's engine), no player bar, rotation + the landscape two-column layout.
- [ ] 3.2 Focus Hub (§3): the two card groups in the preset order, 12 cards with status badges of one height, the hybrid card interaction (Mindful Scroll plain), "Focus Hub" head, the global search entry, the sliders icon → **Customize Focus Hub** (§3-2; `hubJson`).
- [ ] 3.2a Mindful Scroll (§3a): the hybrid trigger (count 3–10 · duration 10–30 s · the 2 s reset), its own app list, the pause overlay with the locked copy, the technical-feasibility honesty rule.
- [ ] 3.2b Protection Overview (§3-0) — lives in Settings → Protection; hybrid status display, real verified state only.
- [ ] 3.2c The Universal Feature Status System (§17; `03_UI_Spec.md` §8a) app-wide.
- [ ] 3.3 Study Mode (§9): the hero ("TODAY · RESETS AT 4 AM", the subject-coloured ring), the Pomodoro card (the dense minute ruler, the chips, the Subject sheet, Allowed apps, Notification Block, Start), the four tabs (Insights · Goals · Subjects · To-Do), Manual Log (with the wheel date picker and today's editable entries), Study settings (the goal ruler, break ranges, Reset), the 4 AM study-day boundary, the "Keep" placeholder (HOLD — resume-last-session only).
- [ ] 3.3a The daily reward summary on Home's Study Goal Card and atop Study (the 4 AM boundary).
- [ ] 3.4 Home (§2; `03_UI_Spec.md` §6a): the fixed no-scroll layout, header, Hero Stat Row ⇄ Greeting, the lock banner, Protection Card, Study Goal Card, Quick Access (reorder-only), the hills background, glass cards, the alert-banner exception, Dashboard Customization (§2g), the first-run and Usage-Access states.
- [ ] 3.5 Wave (§10; `03_UI_Spec.md` §7.10, §8c): the header + tint, the Now Playing hero with the preset photo set (`assets/preset-photos/`), the 13 preset tiles, the 60-sound library with its chip order and tile sub-lines (briefs for Noise), Loved, the floating "In this mix" mixer, saved mixes at the end of the row (max 3), Shuffle = surprise mix, My Audio (SAF; File / Folder / Recent; Clear recent), Quran Audio (surah list, reciter, source, the Audio-source expander; × My Audio exclusivity), the island player with its single badge, Credits (the Moodist line, figure = library count), background playback via Media3 / MediaSession. **One engine.** Sound ids stable. The licence-tracking rows (§10e) — nothing ships unapproved.
- [ ] 3.5a **Quran audio — offline downloads (D-113, `02_AppFlow.md` §10j; `05_Schema.md` §2.12b)** — the download glyph on each of the 114 Live-stream rows (per surah + reciter), progress → check, failure handling, the Live stream · Offline source segment, the Offline list (play / remove / empty state), local-first playback, `QuranOfflineAudio` + `filesDir/quran/`, no demo source. Strings from `strings/strings-docs-only.json`.
- [ ] 3.6 The Tutorial & Guide (§2e item 6): 19 accordion topics, one open at a time, searchable in both languages, "Open …" buttons, no read-tracking. The copy is agent-written — human review before ship.
- [ ] 3.7 Clock / Timer / Stopwatch (§12; `03_UI_Spec.md` §7.9 shares the immersive rules): immersive mode, the shared 2 s auto-hide controls, three styles per mode (`clockStyleJson`), the Timer's single instance and completion exception, the Stopwatch laps, rotation only here and on the session screen, the wake-lock rule, **separate from the Pomodoro engine**.
- [ ] 3.8 Calm Space (§11): the Panic Mode card, six activities with their exact rules (Grounding's button states and completion screen), Calm Space settings (two toggles, the TIME card wheel picker), "Play Calm Sound" (Forest Walk in place), the privacy carve-out (`WorryJournalEntry`, `WorryTimeSchedule` only).
- [ ] 3.9 **Checkpoint:** a full Pomodoro session gives the right reward number on Home and Study; Wave mixing + Quran resume survive a forced kill; a strict session cannot be ended except by timer or the once-a-day bypass.

---

## Phase 4 — Reports, Settings, adult-content detection & edge cases

- [ ] 4.1 Reports / Productivity Overview (§13) — Daily / Weekly / Monthly tabs, the charts and counters, the empty state; wired to `BlockedAttemptLog`, `StudySession`, `PomodoroSession`, the usage aggregates (`05_Schema.md` §2.15).
- [ ] 4.2 Settings (§16; `03_UI_Spec.md` §8d) — the five groups with exactly the rows of the §16 table; Appearance / Language screens (System default included); the Splash animation switch; Dashboard Customization; Customize Focus Hub; Permissions (exactly the eight); Commitment & Security (Uninstall Protection / Device Admin / Commitment Mode / Self-Lock PIN); **Data & Storage** (§16d) and the **Privacy Policy** page (§16e — EN + BN, the text of `09_PrivacyPolicy.md`, date 6 Dec 2026).
- [ ] 4.2da Data & Storage (§16d; D-114) — the storage card with three segments, the App data / Quran audio / Cache rows, **Clear cache** and **Clear Quran audio** as two separate buttons with their own confirm texts; neither touches Room / DataStore / the PIN hash.
- [ ] 4.2a Notification Control (§14) — per-app silence list, Silence during Focus Session, the three own-notification sound / vibrate pairs; held back while Lock My Phone is on.
- [ ] 4.2b Protection Health & Quick Fix (§15) — the 3-tier overview, per-component diagnostics, Grant / Repair with honest framing, re-check on return.
- [ ] 4.2c Global Feature Search (§18) — app-wide index incl. the Wave sounds / presets, both languages, ranking, filters, navigate-only, local history of 10.
- [ ] 4.2d Accessibility / font-scaling pass (§19) — on the Honor 400 Lite.
- [ ] 4.3 Commitment & Security (see 4.2).
- [ ] 4.4 Adult-content detection (§5) — the app-selection screen with its presets, event-driven throttled scanning on selected targets only, suspended on screen-off, Scan Frequency (High / Balanced / Battery Saver), the model-swappable pipeline (§2 of the TRD), the two response modes + Off. Integrate the real model after the Phase 0.4 benchmarking; until then the pipeline stays behind a flag that defaults off, while the Settings UI and plumbing are built now.
- [ ] 4.5 Low RAM Mode toggle affecting the NSFW pipeline configuration at runtime.
- [ ] 4.7 Full localisation pass — every user-facing string in `values/` and `values-bn/` (the complete pair list is `strings/strings.json`); no partially localised screen. The six Noise briefs stay exactly as given (English).
- [ ] 4.8 Accessibility / QA pass — the hard-lock and calm-down screens cannot be dismissed or bypassed via Back, Recents or any OS escape.
- [ ] 4.9 Edge-case tests — overlapping profiles (union, no error), Allowance exhaustion, DNS tamper mid-session, Accessibility revoked mid-session, a 4th saved mix refused with a message, Strict Focus bypass once a day, Lock My Phone key once a day, process-death reconciliation of pauses.
- [ ] 4.10 Device / OEM smoke test for the AccessibilityService on the **Honor 400 Lite (MagicOS)** — the battery-optimisation step and the NSFW model benchmark on the same device.
- [ ] 4.11 Final review against `01_PRD.md` §Out of Scope — no Non-Goal silently implemented (payments, VPN, guardian PIN, cloud, a second sound engine, renamed tabs).
- [ ] 4.12 **Checkpoint:** full manual click-through of every screen in `02_AppFlow.md`; human sign-off before any release build.

---

## Change Log
*(Append a dated one-line entry after each completed task.)*

- 2026-12-07 · Phase 1 tasks 1.1 – 1.9 implemented and accepted through CI runs #6 and #9 (commits 84ea411, 682f4fd, b073614, 13409c5; directives D-116 – D-119 applied); 1.10 checkpoint passed on the Honor 400 Lite (fresh install → splash → Home OFF card → setup → Protection ON → Home; DNS tamper → OFF + banner; Protection stays ON across a reboot after the fail-safe fix 71589a2). 1.8b added (D-120) and open; Phase 2 starts after it. The dated history of the design / prototype work (every directive D-001 … D-120 with the files it touched) is in `08_DecisionLog.md`; the per-version prototype history is in `reference/VERSIONS.md`.
- 2026-12-08 · 1.8b accepted (D-120 repair card in 9f84546) and Phase 1 complete. Also landed: the perf fixes of 9f84546 (accessibility event flood, `inspect()` on IO, NavHost fade 180 / 120 ms) and the setting-based DNS check of 607a597 with the DNS-offline chip (D-121). Device pass on the Honor 400 Lite with the run-18 APK: tab switching fast; Protection ON across a reboot; data off → Home card OFF-looking + *DNS offline*, back to ON by itself when the network returns; Private DNS set to Off → Protection OFF + banner; DNS restored → stays OFF until the card is tapped. CI runs #10 – #19 were red for test-only / config reasons (see `07_BugFixes.md` §16c); run #20 (4199d03) is the first green run since #9: 47 unit tests. Phase 2 starts at 2.1.
- 2026-12-08 · Task 2.1 implemented: `AccessibilitySurfaceDetector`, `DurationParser`, `AccessibilityNodeExtractor`, throttled in-app event listening (`typeWindowStateChanged|typeWindowContentChanged|typeViewClicked`), per-surface `Log.d` logging gated behind `AccessibilityBlockingGuard`, and JVM tests in `SurfaceDetectorTest`.
