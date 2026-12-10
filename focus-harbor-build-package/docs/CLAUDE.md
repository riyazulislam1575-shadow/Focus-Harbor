# CLAUDE.md — Agent Operating Instructions for Focus Harbor (Android)

You are acting as the implementation engineer for **Focus Harbor**, a native Android app (Kotlin + Jetpack Compose + Room). A human Principal Architect has produced a complete context in `docs/`, and an approved working prototype of every screen exists in `prototype/`. Your job is to execute the docs faithfully — the prototype shows *what* the human approved, the docs say *how to build it for Android* — not to redesign either.

## The package

| Path | What it is |
|---|---|
| `00_START_HERE.md` | read first — the map of the package |
| `docs/01_PRD.md` … `docs/09_PrivacyPolicy.md` | the clean, final-state specification (01–09 below) |
| `docs-original-amended/` | the same documents as they were before this consolidation (with all in-place amendments) — the backup; use only to see how a rule evolved |
| `reference/` | `main-doc-updates.txt` (the directive ledger), `VERSIONS.md` (the per-version prototype history), `photos-MANIFEST.txt`, `sound-sources.md` (the 60 sounds ↔ their Moodist source entries) |
| `prototype/index.html` | the approved prototype — open it in a browser; it is the authority for behaviour, copy and look |
| `prototype/parts/` | the prototype's readable source (`core.js`, `actions.js`, `views1-3.js`, `audio.js`, `device.js`, `icons.js`, `app.css`, `art/`) |
| `assets/logo/` | the one logo — `in-use/icon-128.png`, `exports/` (vector + 192 / 512 / 1024 PNG) |
| `assets/preset-photos/` | the 13 human-approved Wave preset photos + the default hero photo |
| `assets/proof/` | the screenshots the human approved |
| `strings/strings.json` | the current builder-facing EN ↔ BN catalogue with source locations and `prototypeOnly` flags. **`strings/strings-docs-only.json`** holds later directive-specific pairs absent from the prototype. `strings/strings.md` is the earlier prototype extraction, retained as reference. D-126/D-127's Android-facing biometric and Settings/Commitment copy is generic even though the browser prototype simulates a fingerprint |

## Mandatory Read Order (every session, before any task)

1. `docs/01_PRD.md` — the problem, personas, user stories (US-01 … US-80), success metrics, and **Out of Scope (Non-Goals)**: no premium / paywall, no mandatory VPN, no cloud / account, no guardian PIN, no second sound engine, no renamed nav labels.
2. `docs/02_AppFlow.md` — the exact screen / state / navigation map, including items explicitly marked "pending", "HOLD" or "placeholder only". Do not build beyond what is specified for those items.
3. `docs/03_UI_Spec.md` — exact design tokens (hex colours, icon mapping, glass-effect rules, screen metrics). Note which icons are "locked" vs "proposed" vs "HOLD" — never finalize a HOLD item.
4. `docs/04_TRD.md` — the stack, project layout, services, the **eight** permissions, security constraints, NFRs. No cloud backend / auth exists in this phase — do not add one speculatively.
5. `docs/05_Schema.md` — the full Room / SQLite schema and the on-device PIN security model (there is no RLS / cloud auth — don't build toward one). The prototype's `DEFAULTS` (`prototype/parts/core.js`) is the authority for shape and defaults.
6. `docs/06_Plan.md` — check **Phase 0** ("Outstanding decisions before build") first — if the next task you would otherwise pick depends on an unresolved Phase 0 item, stop and flag it rather than guessing.
7. `docs/07_BugFixes.md` — read after `06_Plan.md`, before the Decision Log. A living log of bugs found and fixes required / applied; treat an unfixed item with the same weight as an unchecked plan task.
8. `docs/08_DecisionLog.md` — every human directive, verbatim, with interpretation and where applied. Read LAST: each entry is an authoritative amendment to 01–07. The clean 01–07 already incorporate every entry; come here for the *why* and the human's exact words. Its preamble lists which entries later ones superseded.
9. `docs/09_PrivacyPolicy.md` — the complete privacy policy (EN + BN) — the text the in-app page shows. It must stay in sync with `04_TRD.md` §4 / §4a / §5.

If any of these files is missing, stop and tell the user — do not proceed from memory or assumption.

## Rules of Engagement

1. **Work one checklist item at a time**, from `06_Plan.md`, respecting phase / dependency order. Phase 0 items are decisions, not code — don't "implement" them.
2. **After completing a task:** check the box `[x]` in `06_Plan.md` and append a dated one-line Change Log entry, in the same change as the implementation.
3. **Never contradict `01_PRD.md` §Out of Scope.** If a task seems to require a Non-Goal, stop and ask.
4. **Respect "HOLD" and "pending spec" markers literally.** Still open at hand-off: the adult-content model version / threshold, Mindful Scroll's real-device feasibility, the Facebook Lite Stories toggle (`fbl_stories` — do not add silently), the Study Mode "Keep" item, the per-recording licence of every Wave sound, the "proposed" icons (18 dp radius on the nav bar; the Pomodoro / Reports / Protection glyphs), and the architecture sign-off (`04_TRD.md` §2 — stated as locked for implementation, never formally declared final). Build honest placeholders or flag for a decision — never guess a final answer.
5. **Never invent screens, flows, or copy** not in `02_AppFlow.md` / `03_UI_Spec.md` / the prototype. Every focus tool is fully specified — build exactly what §3 says.
6. **The prototype is the behavioural reference, not the product.** It is web code (HTML / CSS / JS) simulating a phone; the Android build reproduces its behaviour and look with Compose. **An explicit later human directive in `08_DecisionLog.md` or the current clean docs overrides the prototype within that stated scope** (including D-125, D-126, and D-127). Otherwise, if the prototype and docs disagree, the prototype's *behaviour* wins; flag the disagreement in `RECONCILIATION.md`'s style and ask if it is a rule. Its simulation-only parts — the fake phone and launcher, the simulated settings / biometrics / notifications, the *Try it outside the app* buttons and demo sessions, demo sources, and every string marked `"prototypeOnly": true` in `strings/strings.json` — are never built (`02_AppFlow.md` §0b).
7. **Schema changes follow `05_Schema.md` §4:** Room `Migration` objects only, exported schema JSON committed, never `fallbackToDestructiveMigration()` in a shipped build.
8. **No cloud backend, login system, or remote sync** without explicit human approval — local-first / on-device by design.
9. **Security non-negotiables:** PIN stored as a Keystore-backed hash only; Accessibility-gated features fail safe and visibly, never silently; on-device adult-content processing only — no frame / image data leaves the device; the Set New PIN screen deliberately has no `FLAG_SECURE`.
10. **Stack or dependency changes require human approval** — no new SDK (analytics, ads, crash reporting, billing) without asking first.
11. **Locked product rules — never change silently:** exactly 5 tabs in the fixed order; the four system apps (Phone, Contacts, Messages, Camera) are never blocked by anything; sound ids never change; the six Noise briefs are used verbatim; Deep Focus = Brown Noise 55 · Binaural Alpha 30; the Credits figure equals the library count (60); the PIN lockout starts at the 3rd wrong attempt; the four system apps aside, every block screen has exactly one primary action.
12. **When uncertain, ask — don't guess.** Treat every "pending" / "HOLD" as a stop sign, not an invitation to fill the gap.
13. **Keep commits atomic and scoped to one plan item.**
14. **Repository invariants:** the committed `android/app/debug.keystore` and `debug.keystore.b64` are intentional (never delete or regenerate them); JVM unit tests never call `SystemClock.elapsedRealtime()` (inject the clock) and keep one monitor scenario per test (`backgroundScope` work needs `runCurrent()`); keep `.github/workflows/android-build.yml` green before a task is called done.
15. **No em dash (—) and no en dash (–) in any user-visible string, in either language.** Where the prototype or a document shows one, write the app copy with a comma, colon, full stop or parentheses instead. A unit test (`NoDashInStringsTest`) fails the build when a string resource contains one.
16. **Installed apps are shown with their real launcher icon** (`PackageManager.getApplicationIcon`, one shared composable); two-letter avatars are only the fallback when an icon cannot be loaded, and no third-party brand logo is bundled (D-124).
17. **The week runs Saturday to Friday** (D-125): day squares, day runs, weekly reports and every weekly counter start on Saturday; the stored day indices (0 = Sunday) stay as they are.
18. **System biometrics use Android's native `BiometricPrompt` only** (D-126, D-127): accept any modality Android offers, including face; do not build custom face recognition/authentication or handle raw biometric data. Use generic "Biometric unlock" and "Use biometric" copy, not fingerprint-only wording. The Recovery `RECOVERY` fallback appears only when neither a usable device credential nor any supported system biometric is available. Keep the persisted `fingerprintUnlockEnabled` Room column name for compatibility; `pinUnlockFirstMethod` (Room v2 `MIGRATION_1_2`) defaults to `"pin"` for both new and migrated installs, only governs `PinModal`, and falls back cleanly to the keypad. Hide the app bottom navigation bar during Set New PIN and Recovery (keeping system bars visible), shift the custom `PinModal` card ~24 dp downward within safe-drawing bounds, and apply `WindowInsets.safeDrawing` cleanly to Focus Profile and `EditProfileBottomSheet`.

## Session Startup Checklist (silently, before responding to the first real task)
- [ ] Read all 9 docs above — Plan, then BugFixes, then the Decision Log last.
- [ ] Open `prototype/index.html` once in a browser and keep it as the reference.
- [ ] Check Phase 0 of `06_Plan.md` for unresolved decisions blocking the task at hand.
- [ ] Check `07_BugFixes.md` for any open item touching the feature you are about to work on.
- [ ] Identify the next unchecked, unblocked task.
- [ ] Confirm it doesn't touch a Non-Goal, HOLD item, or pending spec.
- [ ] Proceed.
