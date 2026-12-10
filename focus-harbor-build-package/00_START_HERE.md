# Focus Harbor — Build Package: START HERE

This package contains everything an AI builder (or a human engineer) needs to build the **Focus Harbor** Android app exactly as the human approved it in the working prototype. It was assembled on the human's instruction that **no file or document may be left out and nothing may be guessed**.

## What Focus Harbor is (one paragraph)
A native Android focus / digital-wellbeing app in Bengali and English: five tabs (Home · Focus · Study · Wave · Settings). It blocks Reels & Shorts, apps and websites through the Accessibility service; runs Focus Profiles (time windows), Strict Focus, Keep Me Out, Safety Mode, Lock My Phone, Honesty Reminder, Mindful Scroll, Panic Mode; has a Pomodoro Study Mode with subjects, goals and insights; a 60-sound ambient mixer (Wave) with 13 presets, My Audio and Quran audio; a Clock / Timer / Stopwatch; a six-activity Calm Space; a Productivity Overview; a Tutorial; and a Self-Lock PIN that gates every weakening of protection. No account, no cloud, no analytics.

## The package map

| Path | Read it for |
|---|---|
| **`00_START_HERE.md`** | this file — the map and the verification results |
| **`PROMPT_FOR_BUILDER_AI.md`** | the prompt to give the builder AI (also reproduced in the chat reply) |
| **`RECONCILIATION.md`** | what changed between the amended originals and the clean docs; where the prototype and docs disagreed; **the 12 items that need a human** |
| `docs/CLAUDE.md` | the operating instructions for the builder (read order, 18 rules, startup checklist) |
| `docs/01_PRD.md` … `docs/09_PrivacyPolicy.md` | **the clean specification — final state only.** 01 PRD (80 user stories) · 02 AppFlow (every screen, state and rule, §0–§20) · 03 UI Spec (tokens, icons, per-screen metrics) · 04 TRD (stack, services, the 8 permissions, security, NFRs) · 05 Schema (Room entities + JSON shapes + the on-device security model) · 06 Plan (the atomic checklist, Phase 0–4) · 07 BugFixes (every bug found and its fix) · 08 DecisionLog (the 115 original directive rows verbatim, plus later D-112–D-127 updates + interpretation) · 09 Privacy Policy (EN + BN) · 10 Assets (every photo / logo and where it is used) |
| `docs/icon-128.png` | the one logo (quick view; the real files are in `assets/logo/`) |
| `docs-original-amended/` | the same nine documents as they stood before consolidation — every amendment patched in place, dated notes and superseded wording included. **Backup / history only**; read it only to see how a rule evolved. |
| `reference/main-doc-updates.txt` | the directive ledger the prototype rounds were driven from (1,184 lines) |
| `reference/VERSIONS.md` | the per-version history of the prototype |
| `reference/photos-MANIFEST.txt` | the photo / logo manifest with SHA-256 per file |
| `strings/strings-docs-only.json` | EN ↔ BN pairs of the three post-package directives (Quran offline downloads, Clear Quran audio) — features the prototype does not have |
| `reference/icon-options/` | the two Reels & Shorts icon option sheets shown to the human for D-115 (the chosen one is A = `vertical-video`) |
| `reference/sound-sources.md` | the 60 Wave sounds one per row: our id and name ↔ the Moodist catalogue entry (label, id, category, file path) — the source map for the licence tracker (`02` §10e) |
| `prototype/index.html` | **the approved prototype** — open in a browser (desktop: a phone frame with a side panel). It is the approved reference for behaviour, copy and look, subject to explicit later human directives recorded in `docs/08_DecisionLog.md` (including D-126 and D-127). |
| `prototype/parts/` | the prototype's readable source: `core.js` (state `DEFAULTS`, router), `actions.js`, `views1-3.js` (screens), `audio.js` (the 60 sound recipes, 13 presets, surah list), `device.js` (the simulated phone: launcher, Android settings, block screens, the lock screen), `icons.js` (172 glyphs), `app.css`, `art/` (the inline photos as files), `assemble.py` / `split.py` (how `index.html` is built from the parts) |
| `assets/logo/` | `in-use/icon-128.png` + `exports/` (vector, 192/512/1024, adaptive-icon layers, mono) |
| `assets/preset-photos/` | 13 preset photos + the default photo, in 192 / 320 / 640 px builds + `source-full-size/` |
| `assets/proof/` | the 42 images decoded from the prototype (proof set) |
| `strings/strings.json` | current builder-facing EN ↔ BN catalogue (1,360 records), including Android-specific strings and D-126/D-127 copy |
| `strings/strings.md` | earlier 1,289-pair prototype extraction, retained as a historical reference |
| `MANIFEST.txt` | every file in the package with size and SHA-256 |

## How to build from this package (the short version)
1. Read `docs/CLAUDE.md`, then the nine docs in its read order. Keep `prototype/index.html` open in a browser beside you.
2. Work through `docs/06_Plan.md` top to bottom. Phase 0 first — the open items are listed in `RECONCILIATION.md` §4; stop and ask when a task depends on one.
3. Behaviour = `02_AppFlow.md` + the prototype. Look = `03_UI_Spec.md` + the prototype. Data = `05_Schema.md` (defaults = `prototype/parts/core.js` `DEFAULTS`). Copy = `strings/strings.json` (Bengali copy is agent-written — flagged for human review).
4. Images come from `assets/` (see `docs/10_Assets.md`); icons are glyphs, not files; audio is not shipped (see `docs/10_Assets.md` §5).
5. Nothing in the Android build may add a permission beyond the eight in `04_TRD.md` §4a, an SDK beyond `04_TRD.md` §2, or a feature beyond `01_PRD.md`.

## Verification performed on this package
All checks below were run on the finished package before zipping (scripts in the build log; results recorded here):

| Check | Result |
|---|---|
| every directive id (D-001 … D-111, D-004a/b, D-011a/b) of the original Decision Log present in the clean `08` | **115 / 115** — the original rows are byte-identical; later D-112–D-127 entries follow them |
| every directive id present in `reference/main-doc-updates.txt` | 115 / 115 |
| the 13 preset names + Deep Focus = Brown Noise 55 · Binaural Alpha 30 in `02` §10c | present, verified against `audio.js` `PRESETS` (13 pushes) |
| the 60 sound names in `02` §10d vs `audio.js` `SOUNDS` | 60 / 60, 8 categories with the counts 8 · 10 · 9 · 9 · 6 · 7 · 5 · 6 |
| the six Noise briefs verbatim in `02` §10d | present (the human's exact words) |
| `strings/strings.json` current builder-facing catalogue | 1,360 records; includes post-package Android strings and D-126/D-127 copy. `strings/strings.md` retains the original 1,289-pair prototype extraction. |
| numeric tokens (≥ 2 digits) + URLs + package names, old → new, per document | all surviving product values present; the missing ones are history (directive ids, dates, version numbers, superseded pixel values) — reviewed item by item, see `RECONCILIATION.md` §3 |
| `docs-original-amended/*` byte-identical to the originals | 10 / 10 (`cmp`) |
| `prototype/index.html` SHA-256 | `a4875d8c9483bfa81b3a065a51f37efead4de952d9615254e4c0e01202878a8f` (= the approved final build) |
| the 42 `assets/preset-photos` builds + logo SHA-256 vs the prototype's embedded images | 42 / 42 (per `reference/photos-MANIFEST.txt`, re-verified) |
| every file listed in `MANIFEST.txt` exists; every file in the package is listed | yes |
| `unzip -t` on the final zip | OK |

## Known limitations (stated plainly)
- The prototype is **web code simulating a phone**; the Android side of every feature (the real AccessibilityService, the overlay windows, the Device Admin receiver, WorkManager, Media3, the SAF pickers, the BiometricPrompt) is **not prototyped** — `04_TRD.md` §4 maps each simulated mechanism to its Android API, and the builder implements it. This is the single largest piece of work that the documents can describe but not show.
- The Bengali copy, the Tutorial text and the Privacy Policy were written by the agent; they need the human's review before any store listing.
- The last three directive rows (D-108, D-110, D-111) carry condensed interpretations; the verbatim instruction column is the human's words.
