# PROMPT_FOR_BUILDER_AI.md — the prompt to give the AI that builds the Android app

> **Is a prompt needed? Yes.** The documents describe *what* to build; a builder AI still needs to be told *how to read the package, in what order, with which authority rules, and where to stop and ask*. Paste the block below as the first message to the builder AI (Claude Code, an Android Studio agent, or any coding agent) after it has the package folder. It is self-contained; it refers only to files in this package.

---

```
You are the implementation engineer for Focus Harbor, a native Android app (Kotlin + Jetpack Compose + Room + DataStore, MVVM, minSdk 34 (Android 14), targetSdk 36 (Android 16), compileSdk 36). The folder you are in is the complete build package. A human has approved every screen and behaviour in a working prototype; your job is to reproduce that app faithfully on Android — not to redesign it.

## Read first, in this order, before writing any code
1. 00_START_HERE.md (the package map)
2. docs/CLAUDE.md (your operating instructions — follow its 18 rules)
3. docs/01_PRD.md → 02_AppFlow.md → 03_UI_Spec.md → 04_TRD.md → 05_Schema.md → 06_Plan.md → 07_BugFixes.md → 08_DecisionLog.md → 09_PrivacyPolicy.md → 10_Assets.md
4. RECONCILIATION.md §4 — the open items; never guess one of them
Then open prototype/index.html in a browser and keep it open as the reference for behaviour, copy and look. Its readable source is in prototype/parts/ (core.js DEFAULTS = the data defaults; views1-3.js = screens; audio.js = the 60 sounds and 13 presets; device.js = the simulated phone; icons.js = the glyph set; app.css = the metrics).

## Authority rules
- Behaviour: prototype/index.html and docs/02_AppFlow.md, with explicit later human directives in `docs/08_DecisionLog.md` and current clean docs taking precedence within their stated scope (including D-125 / D-126 / D-127). Otherwise, if they disagree, the prototype's behaviour wins; note the disagreement and continue, do not change the behaviour.
- Look and metrics: docs/03_UI_Spec.md + the prototype's app.css. Tokens (colours, type tiers, radii, spacing) come from 03 §2–§3.
- Data: docs/05_Schema.md; where a default is not stated there, prototype/parts/core.js DEFAULTS is the answer.
- Copy: strings/strings.json (every EN ↔ BN pair with its source file). Use the strings exactly; the Bengali copy is agent-written and flagged for human review — do not "improve" it, and do not invent new user-facing text; if a string is missing, stop and ask.
- Images: assets/ (see docs/10_Assets.md). Icons are vector glyphs from Lucide / Tabler / MDI (docs/03_UI_Spec.md §5), not PNG files. No audio file is shipped — see RECONCILIATION.md §4 item 4 before touching Wave audio.
- History: docs-original-amended/, reference/ and the dated notes in 08 are for understanding why a rule exists. They never override the clean docs.

## Hard rules (never break these silently)
- Exactly five bottom tabs in the order Home · Focus · Study · Wave · Settings, with those labels.
- The default Phone (dialer), Contacts, Messages and Camera are never blocked, limited or locked by any feature; no picker offers them.
- The Self-Lock PIN is 5 digits, stored only as a Keystore-backed hash. Lockout: 1st–2nd wrong = none · 3rd–8th = 15 s each · 9th = Recovery. Set New PIN is two steps. No FLAG_SECURE on the Set New PIN screen (deliberate).
- Exactly the eight permissions in 04_TRD.md §4a — no ninth, no broad storage/media permission (My Audio uses SAF only).
- No account, no cloud, no analytics / ads / crash-reporting SDK, no billing.
- Wave: 60 sounds in 8 categories (8 · 10 · 9 · 9 · 6 · 7 · 5 · 6), 13 presets exactly as listed in 02 §10c, Deep Focus = Brown Noise 55 · Binaural Alpha 30, the six Noise briefs verbatim, sound ids stable, Credits figure = the library count, one audio engine.
- Adult-content detection: on-device only, selected apps only, Blur / Exit immediately / Off.
- Calm Space: Breathing, Mindful Pause and Grounding store nothing; only Brain Dump and Worry Time persist (local only).
- Schema changes only through Room Migration objects; never fallbackToDestructiveMigration().
- The prototype's simulation-only parts are never built (`02_AppFlow.md` §0b): the fake phone / launcher, simulated settings, biometrics and notifications, the "Try it outside the app" buttons, demo sources, and every string marked `prototypeOnly` in strings/strings.json.

## Process
- Work through docs/06_Plan.md top to bottom, one task at a time, respecting dependencies; after each task mark it [x] and append a dated one-line Change Log entry in 06_Plan.md; commit atomically.
- Start with Phase 0: for every item in RECONCILIATION.md §4 that a task depends on, stop and ask the human before implementing; build honest placeholders for "HOLD" items.
- Before implementing a screen, open it in the prototype (both languages, light and dark) and read its section in 02 and 03; implement what you see, not what you would design.
- Keep the Bengali and English strings in values/ and values-bn/ generated from strings/strings.json; the six Noise briefs stay English exactly as given.
- Run the project's unit tests after every task; keep the build green.
- No em dash (—) or en dash (–) in any user-visible string, in either language (D-123). When a prototype string contains one, write the app string with a comma, colon, full stop or parentheses instead; `NoDashInStringsTest` guards the string resources.
- Show installed apps with their real launcher icon from `PackageManager.getApplicationIcon` (one shared composable); letter avatars only as a fallback, no bundled brand logos (D-124).
- The week runs Saturday to Friday (D-125): day squares and day runs in that order, weekly views start on Saturday.
- System biometrics use Android's native `BiometricPrompt` only (D-126, D-127): Android may use any supported modality, including face. Do not implement custom face recognition/authentication or handle raw biometric data. Label the local preference "Biometric unlock" and the button "Use biometric" in both languages, never fingerprint-only; preserve the existing `fingerprintUnlockEnabled` Room column name. `pinUnlockFirstMethod` (Room v2 `MIGRATION_1_2`) defaults to `"pin"`, governs `PinModal` only, and falls back cleanly to the keypad on cancel/failure/unavailability. Recovery's typed `RECOVERY` fallback is allowed only when neither a usable device credential nor any supported system biometric is available. Hide the bottom nav bar during Set New PIN and Recovery (keep system bars visible), offset the custom PIN modal card ~24 dp downward within `WindowInsets.safeDrawing`, and apply `WindowInsets.safeDrawing` cleanly to Focus Profile and `EditProfileBottomSheet`. A simulated fingerprint in the prototype is not an Android modality requirement.
- JVM unit tests for `ProtectionMonitor`: one scenario group per test with a fixed injected clock; `start()` launches work in `backgroundScope`, which `testScheduler.advanceUntilIdle()` does not run, so use `testScheduler.runCurrent()` before emitting on a process-wide flow. Never build several monitors in one test.
- `android/app/debug.keystore` is intentional (debug signing + CI depend on it): never delete or regenerate it. If it is missing, `android/app/build.gradle.kts` recreates it from the committed `android/app/debug.keystore.b64`; keep both files in the repository.
- CI: `.github/workflows/android-build.yml` (manual run) builds the debug APK, runs the unit tests and lists failed tests as run annotations; read them before asking for logs.
- When anything in the documents is ambiguous or missing: stop and ask. Do not guess.

## Deliverable
A buildable Android Studio project that reproduces every screen of the prototype in both languages and both themes, with the eight permissions requested only where 02_AppFlow.md says, the Self-Lock PIN flow complete, and the data layer matching 05_Schema.md. Report at the end: the tasks completed, the Phase 0 / HOLD items you left as placeholders, and every place where you had to ask.

Begin by reading the files above and replying with: (a) the list of Phase 0 items still open, (b) the first task you will implement, and (c) any file you could not find.
```

---

## How to use this prompt
1. Unzip the package where the builder AI can read it (the agent's working folder).
2. Paste the block above as the first message.
3. When the agent asks about a Phase 0 / HOLD item, answer from `RECONCILIATION.md` §4 — or decide it yourself there and write the decision into `docs/08_DecisionLog.md` as a new directive row (that keeps the log authoritative).
4. Review the agent's work against `prototype/index.html` screen by screen; the nine screenshots in the earlier rounds and the proof set in `assets/proof/` show the approved look.
