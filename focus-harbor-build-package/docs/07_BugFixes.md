# 07_BugFixes.md — Known Issues & Fix Log

> **What this file is.** The first Android implementation (built from the original six-document spec, tested on an **Honor 400 Lite** in November 2026) surfaced the bugs below. Every item is a **requirement for the new build**: an item is "done" only when it is verified on a real device. Items that were significant enough were promoted into the canonical spec (01 / 02 / 03 / 05 / 06) — where that happened, the item says so and the canonical text is the one to follow; this file keeps the full original context.
>
> **How to use it.** Read after `06_Plan.md` and before `08_DecisionLog.md`. Treat an item that is not yet verified with the same weight as an unchecked `06_Plan.md` task. When you fix one, tick it and add a dated line under "Fix log" at the bottom (device, build, what was verified). Do not deviate from the locked spec while fixing.

---

## 1. App Icon — RESOLVED by the human's logo (use the asset, do not design one)
The first build showed the default Android icon. The app now has a real logo: **`assets/logo/in-use/icon-128.png`** is the master the human approved (a harbour-house mark with one lit window on a dark-green ground — see `03_UI_Spec.md` §1a), and `assets/logo/exports/` holds the 512 px PNG, the SVG and an adaptive-icon preview. Build the launcher icon from these files (adaptive icon: foreground + background layers, plus `ic_launcher_round`), not from the default icon and not from a new design. The icon's colours are the Primary Forest Green / Sage palette of `03_UI_Spec.md` §2.

## 2. Settings Shows Wrong App Name
The first build displayed "Focus Harbor Blocker". The name is **"Focus Harbor"** — exactly that, everywhere (strings.xml, the Settings header, the app label). No variant, no tagline substituted for the name.

## 3. Home Screen Typography and Density
- The "Focus Harbor" wordmark in the header renders as **two colours split across the two words, both bold** — "Focus" in one accent tone, "Harbor" in another, using the tokens of `03_UI_Spec.md` §2 (Primary Forest Green + Primary Sage), never arbitrary colours.
- Font sizes must follow the named tiers of `03_UI_Spec.md` §3 (display 48 / h1 32 / h2 24 / h3 18 / body 16 / body-sm 14 / caption 12, all in `sp`), including the mobile scale-down rule (display → 36 sp, h1 → 26 sp under ~480 dp width). Nothing may override a tier with a larger ad-hoc size.
- The whole UI is **compact**: the 8 dp spacing grid of §4, small default card padding, no wasted vertical space — app-wide, not only on Home. (The prototype in `prototype/index.html` is the reference for the final density; match it.)

## 4. Calm Space Icon
The first build inherited an alarm / "SOS siren" icon from an earlier framing. The Calm Space icon is **decided** — use the one in the icon map of `03_UI_Spec.md` §5 (a soft, calm motif in the Natural & Organic direction). Never the alarm / emergency-style icon.

## 5. Reels & Shorts Blocker — Facebook Lite Not Working
Facebook Lite uses a different package (`com.facebook.lite`, separate from `com.facebook.katana`) **and a different internal UI structure** (Lite's UI is simpler and more WebView-based than the main app). The Accessibility-based detection written for main Facebook does not match Facebook Lite's view hierarchy / node IDs — it needs **its own separate detection rules**, not just a second package name on the same matchers. Log Facebook Lite's actual `AccessibilityNodeInfo` tree on a test device and write matchers specific to it. This is the known technical-feasibility risk flagged in `06_Plan.md` Phase 0.5 — OEM / app-variant fragmentation is expected, not a one-line fix.

## 6. YouTube Browsing Broken
Clarify which of two things was meant before fixing:
- Wave's YouTube playback (see §8b / §14), or
- the Shorts-blocking logic over-triggering on **normal** YouTube browsing (false positives) and kicking the user out of regular videos.
If the latter: the Shorts rule must target the Shorts UI surface only (the vertical full-screen short-form feed), never any YouTube screen; tighten the `AccessibilityNodeInfo` matching so long-form browsing is never affected.

## 7. Facebook Story Blocker — Wrong Behavior
Per `02_AppFlow.md` §4 (Reels & Shorts Blocker), **Stories blocking intercepts the Stories surface only** — it never force-exits the user from the whole Facebook app for unrelated activity. The first build treated too broad a trigger (any Facebook screen, or a false-positive node match) as "Stories detected". Fix: narrow detection to the actual Stories carousel / viewer UI, and confirm the **3-strike-then-exit** rule of `02_AppFlow.md` §4 is applied — a single false match never causes an exit.

## 8. Wave — Sound Source, Naming, and Playback

### 8a. Sound source (IMPORTANT — Moodist, exact names)
The sound library is **Moodist** (open-source ambient sound app by remvze — `https://moodist.mvze.net/`, source `github.com/remvze/moodist`). The library's **60 sounds in 8 categories are listed by name in `02_AppFlow.md` §10d** — every one of them is a genuine Moodist catalogue entry (verified against Moodist's own sound data). Pull the actual sound files from that project and **do not guess or approximate names**; cross-check every file against what it actually sounds like before shipping (a mislabeled sound is a real bug, not a cosmetic one). **License gate:** per `02_AppFlow.md` §10e, no audio asset ships until its individual license is recorded as verified (Moodist's sounds are under the Pixabay Content License or CC0; Moodist's *code* being MIT does not make the recordings MIT) — track each recording in the §10e table and mark it `approved_for_release` before bundling it. The prototype (`prototype/parts/audio.js`) does **not** ship recordings — it synthesises each sound in the browser from a recipe named after the Moodist entry; those recipes are an acceptable **fallback** for a sound whose license check is still pending, never a reason to skip the check.

### 8b. YouTube link playback not working
Fix YouTube link / playlist playback inside Wave (per `02_AppFlow.md` §10) — non-functional in the first build. Respect the embedded-player constraints of §10 (no download / extraction, no over-promised background playback).

### 8c. Audio stops when leaving the app / navigating away (background playback)
Wave audio — built-in sounds, YouTube, or the user's own files — must keep playing through a proper **foreground `MediaSessionService` / `MediaSession` (Media3)**, detached from the Activity / Composable lifecycle. If it stops when the screen changes or the app goes to the background, the service is still tied to the UI layer.

### 8d. Wave must be controllable from Study Mode too
Per `02_AppFlow.md` §9 ("Ambient Sound" opens Wave on the same engine), the Study Mode screen's play / pause / stop controls are wired to the **same** shared service / ViewModel — not a second instance.

### 8e. System notification media controls (critical — safety / usability)
Whenever Wave audio plays, show Android **media-style notification controls** (`MediaSession` + `MediaStyle`): title, play / pause, ideally seek / progress, and a direct **stop** from the notification shade. Rationale: a user who starts audio by accident and leaves the app must be able to find and stop it immediately — otherwise they may not even know which app is making sound. This is a usability / trust requirement, not a nice-to-have.

## 9. Website Blocker — Wrong Redirect Behavior
**Promoted into the canonical spec (2026-11-15):** `01_PRD.md` US-08a, `02_AppFlow.md` §6, `05_Schema.md` §2.2a (`websiteBlockerRedirectUrl`), `06_Plan.md` task 2.5. Visiting a blocked website must **not** force-exit the user from the browser. Correct behaviour: **redirect in place** to a preset safe website. Preset (decided by the human): **`https://www.hadithbd.com/`**. The user can set a custom redirect website instead of the preset. (This item also surfaced that `BlockedWebsite` had no schema entity — now `05_Schema.md` §2.2a.)

## 10. Uninstall Protection & Battery Optimisation — Unexplained Permission Requests
Device Admin (Uninstall Protection) and "Ignore battery optimisations" were requested with no explanation. Per `02_AppFlow.md` §1 / §15 and `04_TRD.md` §4a: **before** every system permission dialog, show a short in-app rationale (plain language: what the permission does and why Focus Harbor needs it — e.g. "Focus Harbor needs Device Admin access so you can't accidentally uninstall it while trying to beat a craving — you can always remove this later from Settings"), then trigger the system dialog. Never fire a system prompt with zero context. (The seven-step setup in `02_AppFlow.md` §1 is where this lives now.)

## 11. Clock Section — Visual & Immersive Mode
- Clock / Timer / Stopwatch visuals are **modern and minimalist** — in the Natural & Organic direction of `03_UI_Spec.md`, large clean typography, minimal chrome.
- Per `02_AppFlow.md` §12: entering Clock, Stopwatch or Timer hides **both** Focus Harbor's bottom navigation **and** the system navigation bar (clean full-screen); both are restored on leaving.
- Screen rotation still works in this immersive state — this is the one section where rotation responds even if system Auto-Rotate is off (`02_AppFlow.md` §12); do not lose it.

## 13. Device Audio Filename Display (reconfirmed 2026-11-16)
My Audio (`02_AppFlow.md` §10i) shows the **real filename** of the playing device audio file — never blank, garbled or a placeholder. Read the name from the SAF document URI's metadata (the system file picker's display name), not from a cached or mis-parsed value.

## 14. YouTube Playback (reconfirmed 2026-11-16)
YouTube link / playlist playback (`02_AppFlow.md` §10h) was flagged in §6 / §8b and is reconfirmed as still needing a fix. Verify against the embedded-player constraints of §10h while fixing.

## 15. General
- After fixing, **re-audit every item above** — several touch shared code (the AccessibilityService logic is shared by Reels & Shorts, Stories blocking and adult-content scanning; Wave's playback service is shared by the Wave tab and Study Mode).
- Overall UI / UX pass: tighter spacing, consistent component sizing and visual polish on every screen — high priority. The prototype is the target.

*(Item numbering follows the original file: there was never a §12.)*

---

## Fix log (append one dated line per verified fix: item · device · build · what was verified)

- (none yet — the new build starts with every item above open, except §1 whose asset now exists)
