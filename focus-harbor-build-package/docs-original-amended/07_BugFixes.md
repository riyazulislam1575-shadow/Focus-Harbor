# 07_BugFixes.md — Known Issues & Fix Log

> **7th document, added 2026-11-15.** The original architecture was 6 documents; this one was added once real-device testing began surfacing bugs in an implementation built from that spec (via Google AI Studio). Treat this the same as `06_Plan.md`'s Change Log — append new issues here as they're found, and mark each fixed once verified on the designated test device (Honor 400 Lite, per `06_Plan.md`). Several of the decisions below were significant enough to also be promoted into the canonical spec itself (01/02/05/06) — where that happened, it's noted inline below; this file still keeps the full original context for each fix.

---

## Bug Fix Instructions (from Honor 400 Lite real-device testing, 2026-11-15)

Paste this into the same AI Studio project/chat that built the app. Each item references the locked spec in `/docs` — do not deviate from those decisions while fixing.

---

## 1. App Icon
Currently showing the default Android icon. Add a real launcher icon (adaptive icon, foreground + background) representing Focus Harbor — suggest a simple harbor/shield/anchor motif using the Primary Forest Green (#405D46) / Sage (#78947B) palette from `03_UI_Spec.md` §2. Must replace `ic_launcher` and `ic_launcher_round` (or the adaptive icon XML + foreground vector) — not left as the default.

## 2. Settings Shows Wrong App Name
Settings screen displays "Focus Harbor Blocker" instead of "Focus Harbor." Find wherever that string is hardcoded (likely a strings.xml value or a literal in the Settings screen) and correct it to exactly **"Focus Harbor"** — this is the locked name, do not substitute any variant anywhere in the app. (If a more "productive-sounding" tagline/subtitle is wanted *in addition to* the name, that's a separate, optional decision — the app name itself stays Focus Harbor, full stop.)

## 3. Home Screen Typography
- "Focus Harbor" wordmark in the header should render as **two colors** split across the two words, and **bold** — e.g. "Focus" in one accent tone, "Harbor" in another, both bold weight. Use tokens from `03_UI_Spec.md` §2 (e.g. Primary Forest Green + Primary Sage), not arbitrary colors.
- Font sizes across the app are too large for a real device (tested on Honor 400 Lite) — audit every text style against `03_UI_Spec.md` §3's named tiers (display 48/h1 32/h2 24/h3 18/body 16/body-sm 14/caption 12, all in `sp`) and make sure nothing is overriding them with larger ad-hoc sizes. Add the mobile scale-down rule from §3 (display→36sp, h1→26sp under ~480dp width) if it's missing.
- General instruction: **make the whole UI more compact** — tighter spacing using the 8dp grid from `03_UI_Spec.md` §4, smaller default card padding, less wasted vertical space. This applies app-wide, not just Home.

## 4. Calm Space Icon
Change the icon used for Calm Space away from the current one (which was inherited from the old "SOS/siren" framing and doesn't fit a calming breathing feature). Suggest a soft, calm-feeling icon (e.g. a wind/breeze, leaf, or heart-outline icon) consistent with the Natural & Organic brand direction in `03_UI_Spec.md` §1. Do not reuse the alarm/emergency-style icon.

## 5. Reels & Shorts Blocker — Facebook Lite Not Working
Facebook Lite uses a different package (`com.facebook.lite`, separate from main Facebook's `com.facebook.katana`) **and a different internal UI structure** (Lite's UI is simpler/more WebView-based than the main app). The Accessibility-based detection logic written for main Facebook almost certainly doesn't match Facebook Lite's view hierarchy/node IDs at all — it needs its **own separate detection logic**, not just a second package name added to the same matching rules. Investigate Facebook Lite's actual AccessibilityNodeInfo tree (log it on a test device) and write matching rules specific to it. This is a known technical-feasibility risk flagged in `06_Plan.md` Phase 0.5 — OEM/app-variant fragmentation is expected, not a simple one-line fix.

## 6. YouTube Browsing Broken
"YouTube browsing" (presumably within Wave's YouTube link/embed player, or possibly the Reels/Shorts-style blocking misfiring on normal YouTube browsing — clarify which) isn't working. Need more detail to fix precisely — check:
- Is this about Wave's YouTube playback (see item 8 below), or
- Is the Shorts-blocking logic over-triggering on regular YouTube video browsing (false positives), kicking the user out of normal YouTube use?
If it's the latter: the Shorts-detection rule must specifically target the Shorts UI surface (vertical full-screen short-form feed), not any YouTube screen — tighten the AccessibilityNodeInfo matching so normal long-form video browsing is never affected.

## 7. Facebook Story Blocker — Wrong Behavior
Per `02_AppFlow.md` §4 (Reels & Shorts Blocker), **Stories blocking should only intercept the Stories surface specifically** — it should never force-exit the user from the entire Facebook app for unrelated activity. The current implementation is apparently treating too broad a trigger (maybe any Facebook screen, or a false-positive node match) as "Stories detected" and exiting Facebook entirely. Fix: narrow the detection to the actual Stories carousel/viewer UI only, and confirm the 3-strike-then-exit rule (`02_AppFlow.md` §4) is being applied correctly — a single false match should never cause an exit.

## 8. Wave — Sound Source, Naming, and Playback

### 8a. Sound source (IMPORTANT — use this exact open-source library)
Use **Moodist** (open-source ambient sound library) as the sound source: `https://moodist.mvze.net/` (project repo: `github.com/remvze/moodist`). Pull the actual sound files and their exact names from that project's source — **do not guess or approximate sound names**. Cross-check every single sound's filename against what it actually sounds like before shipping; a mislabeled sound (e.g. a file named "Rain" that's actually a different sound) is a real bug, not a cosmetic one. Since this needs a live fetch from the Moodist repo/site, do this fetch directly in AI Studio (where you have the access this chat doesn't) rather than guessing offline.

### 8b. YouTube link playback not working
Fix YouTube link/playlist playback inside Wave (per `02_AppFlow.md` §10) — currently non-functional.

### 8c. Audio stops when leaving the app / navigating away
This is a background-playback bug. Wave audio (whether built-in sounds, YouTube, or device audio) must keep playing via a proper foreground `MediaSessionService`/`MediaSession` setup (Media3), not tied to the Activity/Composable lifecycle. If it stops when the screen changes or the user backgrounds the app, the service isn't correctly detached from the UI layer.

### 8d. Wave needs to be controllable from Study Mode too
Per `02_AppFlow.md` §9 item 7 ("Ambient Sound" opens Wave directly, same engine) — the Study Mode screen needs the same play/pause/stop controls wired to the same shared service/ViewModel, not a separate instance.

### 8e. System notification panel media controls (critical — safety/usability issue)
Add proper Android media-style notification controls (via `MediaSession` + `MediaStyle` notification) whenever Wave audio is playing — showing title, play/pause, and ideally a seek/progress indicator, with the ability to stop playback directly from the notification shade. This matters specifically because: if a user accidentally starts audio and leaves the app, they need an obvious, immediate way to find and stop it from the notification panel — without this, they may not even realize which app is making sound. This is a real usability/trust problem, not a nice-to-have.

## 9. Website Blocker — Wrong Redirect Behavior
**Promoted into canonical spec 2026-11-15** — see `01_PRD.md` US-08a, `02_AppFlow.md` §6, `05_Schema.md` §2.2a/`websiteBlockerRedirectUrl`, `06_Plan.md` task 2.5. Per `02_AppFlow.md` §6 (App Blocker's Website Blocker sub-section), visiting a blocked website should **not** force-exit the user from the entire app/browser. Correct behavior: **redirect in-place** to a preset safe website instead. Preset redirect target (decided by the human): **`https://www.hadithbd.com/`**. The user must also be able to set their own custom redirect website instead of the preset, if they choose. Fix the current "kick the user out entirely" behavior to this redirect-based approach. This also surfaced that `BlockedWebsite` had no schema entity at all — now fixed in `05_Schema.md` §2.2a.

## 10. Uninstall Protection & Battery Optimization — Unclear Permission Requests
Device Admin (for Uninstall Protection) and "Ignore Battery Optimizations" are currently requested in a way that doesn't explain to the user what's being asked or why. Per `02_AppFlow.md` §1 and §15 and `04_TRD.md` §4a: **before** triggering each system permission dialog, show a short in-app rationale screen/card explaining in plain language what the permission does and why Focus Harbor needs it (e.g., "Focus Harbor needs Device Admin access so you can't accidentally uninstall it while trying to beat a craving — you can always remove this later from Settings"). Then trigger the actual system dialog. Never fire a system permission prompt with zero context beforehand.

## 11. Clock Section — Visual & Immersive Mode
- Redesign Clock/Timer/Stopwatch visuals to be **modern and minimalist** (not the current style) — consistent with `03_UI_Spec.md`'s Natural & Organic direction, large clean typography, minimal chrome.
- Per `02_AppFlow.md` §12: when entering Clock, Stopwatch, or Timer, **both Focus Harbor's own bottom nav AND the phone's system navigation bar** should hide, giving a clean full-screen look. Restore both when leaving this section.
- Confirm screen rotation still works correctly in this immersive/hidden-nav state (this section is the only place in the app where rotation should respond even if system Auto-Rotate is off, per `02_AppFlow.md` §12 — don't lose that behavior while adding immersive mode).

## 13. Device Audio Filename Display (reconfirmed 2026-11-16)
My Audio (`02_AppFlow.md` §10i) must show the real filename of the currently-playing device audio file — not blank, garbled, or a placeholder. If the AI Studio build still shows a wrong/garbled name, this is a real bug, not cosmetic — verify the filename is read from the SAF-provided document URI's metadata correctly, not assumed from a cached or mis-parsed value.

## 14. YouTube Playback (reconfirmed 2026-11-16)
YouTube link/playlist playback (`02_AppFlow.md` §10h) was flagged broken in the original bugfix batch (§6 above) and is reconfirmed still needing a fix as of this pass. Re-verify against the embedded-player constraints in §10h (no download/extraction, no overpromising background playback) while fixing.

## 15. General
- Re-audit **every** item above after fixing — confirm none were missed, since several touch shared code (e.g., AccessibilityService logic is shared between Reels/Shorts, Story blocking, and NSFW scanning; Wave's playback service is shared between the Wave tab and Study Mode).
- Overall UI/UX pass: tighter spacing, consistent component sizing, and visual polish across every screen — this was called out as high priority.
