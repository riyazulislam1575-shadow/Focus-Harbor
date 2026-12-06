# 04_TRD.md — Technical Requirements Document (Android, Locked Stack)

> **Agent rule**: versions/choices below marked "proposed" are the working default but not yet under final architectural sign-off per the source spec ("Architecture Final Approval হয়নি"). Treat them as locked for implementation purposes unless a human says otherwise, but do not claim in commit messages or docs that architecture is "finalized."

## 1. Platform & Environment

| Item | Value |
|---|---|
| Platform | Android (native) |
| Minimum SDK | Android 14 (API 34) |
| Target SDK | Android 16 |
| Development machine | Windows PC |
| IDE | Android Studio |
| Language | Kotlin |
| UI Toolkit | Jetpack Compose |
| Local Persistence | Room (SQLite) |

## 2. Tech Stack (proposed, per source spec)

| Layer | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Local DB | Room |
| Icons | Lucide (Outline set, bundled as vector assets) |
| Background work | WorkManager (for scheduled blocking windows, daily resets, notification delivery) |
| App usage/blocking enforcement | AccessibilityService (foreground-app detection, Reels/Shorts/App Blocker enforcement) |
| Mindful Scroll | **Added 2026-11-13.** AccessibilityService scroll-event (`TYPE_VIEW_SCROLLED`) counting per selected app, triggering a brief `SYSTEM_ALERT_WINDOW` pause overlay at the user's threshold (3–10, default 3). **Not** a literal scroll-velocity reduction — that isn't achievable via public Android APIs. Feasibility (overlay timing, OEM event reliability) still needs real-device validation, joining the existing Phase 0.5 bucket in `06_Plan.md`. |
| DNS protection | Android Private DNS setting, pointed at AdGuard Family DNS; app monitors for tamper |
| Local VPN | Android VpnService — **optional only**, not required for core protection to function |
| Device-level lock-down | Device Admin API (for uninstall protection / commitment mode) |
| Audio playback (Wave) | Media3/ExoPlayer (handles built-in files, YouTube embed/link where permitted, user uploads, background + lock-screen controls) |
| NSFW/Adult content detection | On-device AI model, AccessibilityService-based screen scanning **scoped to user-selected apps only** (Browser + presets like Facebook/YouTube-type apps + any custom app added by the user — not every app on the device), feeding into user-selectable **Blur** or **Exit-immediately** response modes, or fully OFF (`02_AppFlow.md` §5). Event-driven (triggers on relevant AccessibilityEvents, throttled/debounced, not continuous polling) and automatically suspended while the screen is off/locked. A separate **Scan Frequency** setting (High/Balanced/Battery Saver) controls throttle aggressiveness, independent of the per-app target list and independent of Low RAM Mode (§5.7, which governs model size/resolution rather than scan frequency). **Model direction decided 2026-11-13**: an open-source, pre-trained model (e.g., a TFLite port of Yahoo's Open NSFW) — fast, free, moderate accuracy — rather than training a custom model. Exact model version, accuracy threshold, and performance benchmarking are still open and must be validated during Phase 4 testing (`06_Plan.md` 0.4/4.x); architecture must allow swapping the model/pipeline without touching call sites regardless. |
| Localization | English + Bengali (string resources, `values/` and `values-bn/`) |

No cloud backend, remote database, or user authentication system is specified in the source document. **Treat the app as local-first/on-device by default** for this phase; do not introduce a cloud sync layer, login system, or remote API without explicit human approval — this would be a significant, unapproved scope addition.

## 3. Folder Structure (proposed Android project layout)

```
/focus-harbor
├── /docs
├── CLAUDE.md
├── .cursorrules
├── /app
│   ├── /src/main
│   │   ├── /java/com/focusharbor
│   │   │   ├── /ui
│   │   │   │   ├── /home
│   │   │   │   ├── /focus          # Focus Hub sub-features only (Strict Focus, Keep Me Out, etc.) — Pomodoro lives under /study, not here (moved 2026-11-13)
│   │   │   │   ├── /study
│   │   │   │   ├── /wave
│   │   │   │   ├── /settings
│   │   │   │   ├── /protection     # First-time setup flow, status screens
│   │   │   │   ├── /blocker        # Reels/Shorts + App Blocker + Schedule Blocker (Focus Profile since v85, D-080) UI
│   │   │   │   ├── /reports
│   │   │   │   ├── /sos            # Placeholder only per 02_AppFlow.md §10
│   │   │   │   └── /components     # Shared Compose components (tokens-driven)
│   │   │   ├── /data
│   │   │   │   ├── /db             # Room database, DAOs, entities
│   │   │   │   ├── /repository
│   │   │   │   └── /datastore      # Preferences (theme, language, PIN hash, etc.)
│   │   │   ├── /service
│   │   │   │   ├── /accessibility  # AccessibilityService implementation
│   │   │   │   ├── /vpn            # Optional VpnService
│   │   │   │   └── /workers        # WorkManager jobs (daily reset, schedule enforcement)
│   │   │   ├── /nsfw               # On-device detection pipeline (model-swappable interface)
│   │   │   └── /util
│   │   └── /res
│   │       ├── /values             # English strings, theme tokens
│   │       └── /values-bn          # Bengali strings
│   └── build.gradle.kts
├── /tests
│   ├── /unit
│   └── /androidTest                # Instrumented tests (Accessibility/blocking behavior)
└── settings.gradle.kts
```

## 4. Third-Party Services / Dependencies

| Service/Library | Purpose | Notes |
|---|---|---|
| AdGuard Family DNS | Adult-content/DNS-level protection | External DNS provider, not an SDK dependency |
| Media3/ExoPlayer | Wave audio playback incl. YouTube embed/link **and YouTube playlist links (added 2026-11-13)**, plus device audio via SAF (single file or whole folder-as-playlist, added 2026-11-13) | Licensing of YouTube embed/playlist usage must be verified before implementation (flagged in source spec); folder access uses `ACTION_OPEN_DOCUMENT_TREE`, scoped to that one folder only, not broader storage |
| Lucide icon set | Iconography | Bundle as local vector assets, not a runtime-fetched icon font |

No analytics SDK, crash-reporting SDK, or ads SDK is approved for this phase. Do not add Firebase Analytics, Crashlytics, AdMob, etc. speculatively — flag to the human if observability tooling is needed.

## 4a. Permissions Summary (added 2026-11-13)
Consolidated list of every permission/special-access the app requests — nothing beyond this list is approved. The Settings → Permissions screen (`02_AppFlow.md` §15) must map 1:1 to this table.

| Permission / Access | Why it's needed | How it's requested |
|---|---|---|
| **Accessibility Service** | Reels/Shorts blocking, App Blocker, NSFW scanning (selected apps/browser only) | User enables manually in OS Accessibility settings, deep-linked from First-Time Setup (§1) |
| **Display Over Other Apps** (`SYSTEM_ALERT_WINDOW`) | Hard-lock countdown screen, NSFW Blur overlay, **Mindful Scroll's pause overlay (added 2026-11-13, no new permission needed — reuses this one)** | Deep-linked system settings screen |
| **Usage Access** (`PACKAGE_USAGE_STATS`) | **Added 2026-11-13** — powers Daily App Usage, Screen Time, and usage-based Reports via `UsageStatsManager`; without this, those stats cannot be computed at all | Deep-linked via `ACTION_USAGE_ACCESS_SETTINGS`, special access (not a manifest runtime permission) |
| **Notification Access / Notification Listener** | Notification Control feature (silencing other apps' notification banners) | Deep-linked via `ACTION_NOTIFICATION_LISTENER_SETTINGS` |
| **Device Admin** | Uninstall Protection, Commitment Mode | Standard Device Admin activation flow |
| **POST_NOTIFICATIONS** (Android 13+) | Focus Harbor's own notifications (Pomodoro/Timer/Study completion) | Standard runtime permission dialog |
| **Ignore Battery Optimizations** (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) | Keeps the AccessibilityService alive in the background on stock Android | Direct system dialog via intent — **this is a real permission/intent, not just a settings link**. On OEMs with additional background-kill behavior (Xiaomi/Oppo/Vivo/Honor-style), this dialog alone is insufficient — paired with the manual OEM Autostart guidance already in `02_AppFlow.md` §1 |
| **Background Running / Background Activity** | **Added 2026-11-16**, found via cross-checking a reference app's own permissions doc — a **separate** OEM-level toggle from both Ignore-Battery-Optimizations and Autostart on some manufacturer skins (exact name/location varies by OEM and Android version). Without it, the background service can still be throttled even with the other two granted. | Manual settings link, same manufacturer-detected guide as the Battery/Autostart step in `02_AppFlow.md` §1 — add this as a third item in that same guided step, not a separate flow |
| **Private DNS** (device-level setting, not an app permission) | AdGuard Family DNS — app only *verifies* this is set correctly, cannot set it on the user's behalf | App checks system DNS config; cannot be requested/granted like a permission |
| **Per-file audio access via Storage Access Framework** (`ACTION_OPEN_DOCUMENT`) | Wave's "play audio from this device" feature | **Not a broad storage/media permission.** The user picks one file via the system file picker; the app receives a scoped, persistable URI permission for only that file. No `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` permission is requested — this was a deliberate design choice to avoid broad library access for a feature that only needs individual files the user explicitly chooses. |

**Explicitly excluded — do not request these:**
- ❌ Camera / Microphone — no feature uses them
- ❌ Location — removed along with Calm Space's old emergency framing
- ❌ Phone / Call Log / SMS — no feature uses them (Calm Space has no calling logic)
- ❌ Contacts — not needed (no Guardian PIN / emergency contacts)
- ❌ Broad storage (`READ_MEDIA_AUDIO`, `READ_EXTERNAL_STORAGE`, or legacy `READ/WRITE_EXTERNAL_STORAGE`) — SAF's per-file access (above) covers Wave's need without it

## 5. Security Constraints

1. **No subscription/payment SDK of any kind** (ties to PRD Non-Goals) — do not integrate Play Billing.
2. **DNS Tamper Protection**: the app must detect when Private DNS is changed away from AdGuard Family DNS or disabled, and immediately reflect Protection as OFF (grey shield / red circle state per `03_UI_Spec.md`).
3. **Accessibility permission is security-sensitive**: all blocking/detection logic gated behind it must fail safe (i.e., if permission is revoked, blocking stops and the UI clearly says so — never silently pretend protection is active).
4. **PIN protection**: Self-Lock PIN must be stored hashed (e.g., via Android Keystore-backed hashing), never in plaintext in Room or DataStore. 5-digit, mandatory; lockout policy per `02_AppFlow.md` §16a (amended 2026-12-05, human directive D-109: 1st–2nd wrong → no lockout, 3rd–8th → 15 s each, 9th → Recovery). **Deliberate exception, confirmed 2026-12-01**: the Set New PIN screen does **not** apply `FLAG_SECURE` — screenshots/screen recording are explicitly allowed there, unlike the usual convention for PIN-entry screens. This was an explicit approved decision, not an oversight — don't "fix" it by adding `FLAG_SECURE`.
5. **Uninstall Protection / Device Admin**: must follow Android's standard Device Admin deactivation flow (cannot fully prevent uninstall — Android doesn't allow that — but can add meaningful friction, e.g., requiring deactivation + confirmation before uninstall is possible).
6. **On-device NSFW processing**: no image/frame data leaves the device; this is a hard privacy constraint, not just a performance choice. Any future cloud-assisted detection would require explicit human approval and a privacy-policy update.
7. **Low RAM Mode**: user-selectable; when enabled, use a smaller model, lower image resolution, lower frame processing frequency — architecture must support this as a runtime-swappable configuration, not a separate build variant.
8. **Local data only**: since there's no backend in this phase, all usage/report data lives in Room; no telemetry is transmitted off-device without explicit future approval.
9. **Cache vs data (added 2026-12-05 — human directive D-109/9)**: Settings → Data & Storage → Clear cache deletes only the cache directory (thumbnails, ExoPlayer buffers, recent-list thumbnails, temporary files); it must never touch Room, DataStore, the Keystore-backed PIN hash or the user's picked SAF folders. No "clear data" button exists — uninstall is the only full wipe. Sizes come from the app's own cache dir + database files, computed off the main thread.
10. **Privacy Policy (added 2026-12-05 — human directive D-109/10)**: the in-app page (Settings → Privacy Policy — `02_AppFlow.md` §16e, `uploads/09_PrivacyPolicy.md`) is the complete policy and must list exactly the permissions of §4a and the third parties of §4; any change to §4 / §4a / this §5 is a policy change and updates the page in the same build. Any new off-device data flow needs explicit human approval first (item 8) and a dated note on the page.

## 6. Non-Functional Requirements
- Blocking enforcement (Reels/Shorts/App Blocker) must respond fast enough that a user cannot meaningfully consume content before interception — target: detection and action within ~1 second of foregrounding a blocked surface where technically feasible via AccessibilityService.
- Pomodoro/Study timers must not drift — use elapsed-time calculation anchored to `System.currentTimeMillis()` deltas, not naive tick accumulation, consistent with the no-drift requirement implied by accurate time tracking for the study reward system (PRD Epic F/G).
- Rotation override (Clock/Timer/Stopwatch only) must not affect any other screen's orientation behavior.
- App must remain responsive/usable in Low RAM Mode on lower-end devices meeting the min-SDK bar.
- Bengali and English must both be fully supported at launch — no partially-localized screens.
