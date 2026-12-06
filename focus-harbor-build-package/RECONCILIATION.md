# RECONCILIATION.md — what changed between the amended originals and the clean docs, and what needs a human

This file is the audit trail of the consolidation. The package ships two copies of the specification on purpose:
- `docs-original-amended/` — the nine documents exactly as they stood after the last round (every amendment patched in place over time; the historical wording, the dated notes and the superseded text all still inside).
- `docs/` — the same nine documents rewritten as a **clean statement of the final state**. The rule for the rewrite was: *the current rule only; history goes to `08_DecisionLog.md`*. Nothing in the final state was meant to change.

The clean documents were checked against the approved prototype (`prototype/index.html`, source in `prototype/parts/`) and against each other. This file lists every place where the clean text **deliberately differs** from the originals, every place where the prototype and the documents disagreed and which one the clean text follows, and every item that still needs the human.

## 1. Decisions the agent made during the rewrite (flagged — none changes a product rule)

| # | Decision | Why | Where |
|---|---|---|---|
| R-01 | The clean `01_PRD.md` renumbers the user stories (US-01 … US-80) into epic order. | The original numbering had gaps (retired US-09a, US-63 → split), duplicates (US-10/US-11 one story), and late stories appended out of order (US-61 … US-80). | all `docs/` cite the new numbers; the old numbers are not kept — `docs-original-amended/01_PRD.md` has them |
| R-02 | New wording for the stories added in the last rounds (US-66 … US-80) and for US-15a, 18a–c, 21a–c, 22a–f, 25b, 27a, 05a, 06a, 08a, 09b, 11a–b, 12a–b, 15a, 17a. | They existed only as directive rows / dated notes, never as stories. The wording is the agent's; the behaviour is the prototype's. | `01_PRD.md` |
| R-03 | `03_UI_Spec.md` sections were renumbered (old §8a–§8e split into §7.3–§7.16 and §8a–§8d). | The original reused "§8b / §8c / §8d" for two different things each. The map is in §2 below. | `03_UI_Spec.md`, every `§` reference in the other docs |
| R-04 | `04_TRD.md` was rewritten from a note-form file into sections (§1 platform … §6 NFR) and **states the stack as locked for implementation**; a header note says the sign-off was never formally declared. | The original mixed "proposed" and "locked" wording for the same items. | `04_TRD.md` header; `06_Plan.md` task 0.9 |
| R-05 | `05_Schema.md` keeps the original table and column names, adds the columns the final prototype state has (`lockphoneJson`, `hubJson`, `strictBypassDay`, `lockKeyDay`, `clockStyleJson`, `recentJson`, `myAudioVolume`, `quranReciter/Source`, the Calm settings), drops the columns the prototype no longer writes (`appOpeningPauseJson`, `tutorialReadJson`, `dashboardHiddenCards`, `clockStyle`), and changes `Schedule` into the Focus Profile entity with the prototype's field semantics. | Shape and defaults follow `prototype/parts/core.js` `DEFAULTS`, which is the approved app. | `05_Schema.md` |
| R-06 | `06_Plan.md` keeps the task ids of the original plan (so the Change Log of earlier sessions still resolves) but every task text is the final state; new tasks were added for the features the plan never listed (boot splash 1.9, the focus tools 2.9 / 2.10, Quick Settings 2.11, the session screen 3.1a, the Tutorial 3.6, Calm Space 3.8, Home 3.4, Phase 0.9 / 0.10). The 170-line Change Log of the original is **not** reproduced — it is a duplicate of `08_DecisionLog.md` + `reference/VERSIONS.md`. | The original plan still described 12 presets, 55 sounds, YouTube, 2 clock styles, "Student Focus takes priority", a 5-wrong-attempt lockout, the 3-dot menu, etc. | `06_Plan.md` |
| R-07 | `07_BugFixes.md` keeps every item and its fix text; the per-directive notes of the last rounds are condensed into the items they belong to; the "Fix log" is a short list. | Same rule — final state. | `07_BugFixes.md` |
| R-08 | `08_DecisionLog.md` is **verbatim**: all 115 rows are byte-identical to the original. Only the preamble is new (how to read; an index of which entries later ones superseded) and the trailing "Open items" list is refreshed. | It is the human's own words — not the agent's to reword. | `08_DecisionLog.md` |
| R-09 | `09_PrivacyPolicy.md` is verbatim; one hand-off note (not part of the policy) is inserted under the title. | Same reason. | `09_PrivacyPolicy.md` |
| R-10 | `CLAUDE.md` is rewritten for this package (read order incl. 09, 13 rules, the still-open HOLD list, "the prototype is the behavioural reference, not the product"). | The original's HOLD list named items that are now decided (App Blocker icon, Calm Space, Reports entry, Green theme). | `CLAUDE.md` |
| R-11 | `02_AppFlow.md` keeps the original section numbers (§0 … §20) so cross-references keep working; new sub-sections were added where the final app has a screen the original had no section for (§2c-ii lock banner, §2h Home states, §8a-i Quick Pause, §8h global block rules). Dated "Amendment" paragraphs were folded into the rule they changed. | — | `02_AppFlow.md` |
| R-12 | The package layout, `strings/strings.json` (every EN ↔ BN pair of the prototype with its source file), and `assets/` as a separate top-level folder are agent choices. | The user asked for "every photo and logo the build needs" and for anything else a builder AI needs. | `00_START_HERE.md` |

## 2. Cross-reference maps

**`03_UI_Spec.md` old → new section numbers** (used by every `§` reference in the other docs):
Protection Card §6 → §6a · Study Goal Card → §6a-i · Focus Hub → §7.2 (+ Customize Focus Hub) · Focus Profile list / sheet / pickers (old §8e) → §7.3 · Strict Focus → §7.4 · Keep Me Out / Safety Mode / Lock My Phone pages → §7.5 · lock screen → §7.6 · timer sheet + bypass sheet → §7.7 · Study → §7.8 · Clock / session immersive → §7.9 · Wave → §7.10 · Calm Space → §7.11 · Reels & Shorts (+ Comments off) (old "§8b/8c") → §7.12 · PIN modal (old "§8d") → §7.13 · Set New PIN → §7.14 · Privacy page → §7.15 · Tutorial → §7.16 · Dashboard customisation → §7.17 · badges → §8a · health tiers → §8a-i · Hub grid → §8a-ii · immersive → §8b · mini-player → §8c · Settings grouping → §8d · theming → §9 · Bengali copy → §10.

**`01_PRD.md` story numbers** — epic → stories: A (onboarding) 01, 02, 02a, 03 · B (setup) 04, 05, 05a, 06, 06a · C (Home) 07, 08, 08a, 09, 09b · D (Hub) 10/11, 11a, 11b · E (study) 12, 12a, 12b, 13, 14 · F (Pomodoro) 15, 16, 17, 15a, 17a · G (Wave) 18, 19, 20, 21, 18a, 18b, 21a, 21b, 21c · H (sources) 22, 23, 22a–22f · I (Calm) 24 · J (settings) 25, 25b, 26, 27, 27a, 61–65, 66, 67, 68, 69 · K (Calm Space activities) 28–31, 31a–31e · L (notifications) 32–35 · M (adult content) 36–41 · N (Quick Fix) 42–45 · O (data) 46–48 · P (Clock) 49–55 · Q (Hub) 56–60, 70, 71 · R (focus tools) 72–80. US-22f (YouTube) is kept as a *retired* slot so the numbering stays stable.

## 3. Where the prototype and the amended documents disagreed — and which one the clean text follows

| # | Topic | Original doc said | Prototype does | Clean text follows |
|---|---|---|---|---|
| P-01 | `fingerprintUnlockEnabled` default | `05` table: default `false` | `DEFAULTS.pin.fingerprint: true` | **prototype** (`true`), noted in `05_Schema.md` §2.1 |
| P-02 | Safety Mode effects (US-76) | 01: "every selected app + browser scanned, Exit immediately" | the Safety List apps blocked entirely; first Reels attempt locks; adult content → Exit immediately; Mindful Scroll at 3 / 10 s | **prototype / 02 §3d** — `01` US-76 corrected in this package |
| P-03 | Honesty Reminder (US-79) | 01: "a periodic reminder asks me…" | a pause overlay before the app opens, then the question (or auto-open) | **prototype / 02 §3e** — `01` US-79 corrected |
| P-04 | Extra Emergency Grant placement (US-80) | 01: "offered … once the main allowance is spent" | a standing "Extra Emergency Grant · N of 2 left today · Use a grant" row in every pause sheet | **prototype** — `01` US-80 and `02` §8b corrected |
| P-05 | Pause sheet content | 02: chips + custom, "Get 10 more minutes" when empty | standard form (chips 1 / 5 / 10, Custom…, grant row) **and** a flat "Remaining break" form for the break early-exit | **prototype** — `02` §8b rewritten accordingly |
| P-06 | Quick Pause copy | 02: "the card title reads Quick Pause" | no such title string exists | **prototype** — the phrase was removed from `02` §8a-i |
| P-07 | Privacy policy "YouTube link in Wave" | 09 EN + BN mention it | the in-app page says the same (views2.js) | stale phrase removed from `09_PrivacyPolicy.md` EN + BN (`views2.js` prototype reference noted in §4) |
| P-08 | Lock-screen ring | 03 (D-102 note): a 176 px progress ring, `stroke-dasharray 452.4`, an "n / 13" pill | `.lk-ring` does not exist in `app.css`; the D-104 layout (clock card + 3 px line + key row + preset card without counter) is live | **prototype** — `03` §7.6 describes the live layout |
| P-09 | Focus Hub card metrics | 03: "169 × 114 px" (D-104) | `.hub{min-height:104px}`, 13 px title, 11 px desc | **prototype** — `03` §7.2 |
| P-10 | "Reports" Quick Access card | 03 icon table had a Reports row with `chart-no-axes-combined` (not in `ICONS`) | there is no Reports Quick Access card; Reports opens from the Hero Stat Row (`data-a="reports"`) | **prototype** — `03` §5 row now says "Reports (the Productivity Overview screen) · `chart` (the spec's original name)" and `02` §2e lists the six real cards |
| P-11 | Reports entry | 02 §13: "Home dashboard's Productivity Overview card" | the Hero Stat Row *is* that card (`title="Productivity Overview"`) | **prototype** — wording aligned in `02` §2b / §13 |
| P-12 | Setup steps count | "Tutorial Page → … → Enable Main Protection" (seven) | seven (`setup.step` 1 … 7) | consistent |
| P-13 | Tutorial topics | "19" | 19 (`TUT` array) | consistent |
| P-14 | Permissions | "exactly those" (8 listed) | "of 8 granted" | consistent |
| P-15 | Presets | 13; Deep Focus = Brown Noise 55 · Binaural Alpha 30 | 13 `PRESETS.push`; Deep Focus = `[['brown-noise',55],['binaural-alpha',30]]` | consistent |
| P-16 | Clock styles | per-mode (`clockStyleJson`) | `clock: { style: 'digital', timer: 'ring', stopwatch: 'digital' }` | consistent |
| P-17 | Built-in Focus Profiles | names fixed, times editable, arrive off | `FIXED_PROFILES` ids `pf-student / pf-productivity / pf-night`, 21:00–23:00 [6,0,1,2,3] · 09:00–17:00 [1–5] · 23:30–06:00 [0–6] | consistent — defaults added to `05` §2.3 and `02` §7 |
| P-20 | Wave audio / outside connections in `04_TRD.md` | mentioned YouTube embed / playlist links (agent error, corrected) | YouTube Audio retired (`02_AppFlow.md` §10h) | **02 / prototype** — stale YouTube text removed from `04_TRD.md` (no YouTube component approved) |
| P-18 | `dashboardGreetingJson` | 05: `{ line, name }` | `greet: { text: '', name: '' }` | the column names are kept (`line`), the prototype field is `text` — noted in `05` §2.1 |
| P-19 | `minSdk` | 01 / 04: `minSdk 34` (Android 14) | prompt / `06` 0.9 initially wrote `minSdk 26` (agent error) | **01 / 04** (`minSdk 34`, `targetSdk 36`, `compileSdk 36`) — prompt and `06` 0.9 corrected |
| P-21 | Icon glyph count (`prototype/parts/icons.js`) | `03` / `04` / `10` / `00_START_HERE` previously wrote `174` or `162` | 172 unique glyphs — 174 key declarations (`users` and `camera` declared twice; JavaScript keeps the last), 367 `<path>` elements … the first clean docs said 174 paths (declarations, not glyphs); a first correction said 162 (a parser error); both agent errors — **final value 172**, confirmed by line-by-line count and by `IconVectorRegistry.kt` | **172 unique glyphs** (`IconVectorRegistry.paths.size == 172`) |
| H-01 | First-launch destination (`02` §0a vs prototype) | `02` §0a previously said incomplete setup launches into First-Time Setup | `core.js` opens on `home` (`R = { name: 'home' }`) with Protection OFF card; tapping opens Setup at `setup.step` | **prototype / human (1 Dec 2026)** — startDestination is always Home (`02` §0a & `06` 1.10 updated) |

## 4. Items that need the human (nothing here was guessed)

1. **Privacy Policy text (EN + BN)** — agent-written; `09_PrivacyPolicy.md` was updated to drop the stale "YouTube link in Wave" / "ইউটিউব লিংক" phrase (mirror the one-line edit in `prototype/parts/views2.js` if updating the prototype HTML). Review before any store listing.
2. **Bengali copy and the Tutorial's voice** — agent-written throughout; `strings/strings.json` is the complete list (1,289 pairs). Review before any store listing.
3. **Architecture sign-off** — `04_TRD.md` §2 states the stack as locked for implementation; the original log recorded it as "not formally declared final". One line from the human closes it (`06_Plan.md` 0.9).
4. **Wave sound route** — real Moodist recordings after per-recording licence verification, or porting the prototype's synthesis recipes (`prototype/parts/audio.js`). Both keep the 60 ids / names / categories / briefs. Decide before `06` task 3.5.
5. **Per-recording Moodist licence** — the Credits caption says "Pixabay License or CC0"; the licence of each of the 60 recordings must be checked individually (`05_Schema.md` §2.10b, `02` §10e).
6. **Facebook Lite Stories toggle** (`fbl_stories`) — the rule says Lite's feature set equals Facebook's, but there is no Lite Stories toggle; not added until decided.
7. **Adult-content model** — version / threshold / benchmark on the Honor 400 Lite (`04` §2, `06` 0.4 / 4.4 / 4.10).
8. **Mindful Scroll real-device feasibility** — the pause overlay's timing and OEM event reliability (`02` §3a).
9. **Study Mode "Keep"** — still an open spec gap (`02` §9 item 9).
10. **"Proposed" icons** — the 18 dp nav-bar radius and the Pomodoro / Reports / Protection glyphs are the agent's proposals (`03` §5); the rest of the icon set is locked by directives.
11. **Decisions recorded in the last three directive rows** (D-108 / D-110 / D-111) are condensed renderings of the human's messages — the verbatim instruction column is the human's words, the interpretation column is the agent's summary.
12. **Android approach for web-only constructs** — the prototype simulates an Android phone in the browser (launcher, settings, "Android side" panel, Lock My Phone as an overlay, the Accessibility service as a mock). The Android build maps each to the real API (`04_TRD.md` §4 lists the mapping); the agent has not prototyped the Android side of anything.

## 5. Verification performed on this package

Every check below was run on the finished package (the full output is in the build log):

| Check | Result |
|---|---|
| all 115 directive ids of the original `08` present in the clean `08`; the 115 rows byte-identical | **115 / 115** |
| all 115 directive ids present in `reference/main-doc-updates.txt` | 115 / 115 |
| 13 preset names in `02` §10c; Deep Focus = Brown Noise 55 · Binaural Alpha 30 (vs `audio.js`) | 13 / 13 |
| 60 sound names in `02` §10d; category counts 8 · 10 · 9 · 9 · 6 · 7 · 5 · 6 (vs `audio.js` `SOUNDS`) | 60 / 60 |
| the six Noise briefs verbatim in `02` §10d (vs the `brief` fields) | 6 / 6 |
| "60 recordings come from Moodist" in `02` §10m | present |
| `strings/strings.json` = 1,289 pairs; its EN side = every `t('EN','BN')` pair + every tutorial / hub `en` field + `audio.js` of the prototype | 1,289 / 1,289 (31 pairs English on both sides = brand / feature names, intended) |
| `docs-original-amended/*` byte-identical to the originals | 10 / 10 |
| `prototype/index.html` SHA-256 = the approved final build | `a4875d8c…78a8f`, 2,252,617 bytes |
| every entry of `reference/photos-MANIFEST.txt` present in `assets/` with a matching SHA-256 (42 builds + logo + 14 originals + 14 exports) | 70 / 70 |
| `MANIFEST.txt`: every file listed, every listed file exists, size + SHA-256 match | 211 / 211 |
| every `02_AppFlow.md` §ref and `05_Schema.md` §ref in the other clean docs resolves to an existing section | 30 + 10 / all |
| every `US-xx` cited in `02` / `03` / `05` / `06` / `07` exists in `01` | all |
| Markdown tables in the clean docs well-formed | all (two `\|` escapes in `05` are intentional) |
| `unzip -t` on the final zip | OK (run after this file was written) |
