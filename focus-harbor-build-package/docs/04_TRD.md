# 04_TRD.md — Technical Requirements Document (Android, Locked Stack)

> **Status of this document.** The stack below was proposed by the human Principal Architect and has been treated as locked for implementation throughout the project; final architectural sign-off ("Architecture Final Approval") has not been formally declared. Build to it exactly; do not describe the architecture as "finalized" in commit messages or docs.
>
> **Relationship to the prototype.** `prototype/index.html` (a single-file HTML/JS build, source in `prototype/parts/`) is the behavioural reference the human approved screen by screen. It is **not** the product: the product is the native Android app described here and in `02_AppFlow.md` / `05_Schema.md`. Use the prototype to settle questions of behaviour, copy, layout and colour; use this document for technology, permissions, security and storage.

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

## 2. Tech Stack (locked for implementation)

| Layer | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Local DB | Room |
| Icons | Lucide (outline), bundled as local vector assets — plus the human-approved exceptions in `03_UI_Spec.md` §3 / §5 (Tabler outline for the Wave sound tiles and `apps-off`; two Material Design Icons filled glyphs, `mdi-cellphone-lock` and `mdi-sprout`; and one custom glyph drawn in the Lucide style, `vertical-video` for Reels & Shorts — D-115). All 172 prototype glyphs (367 path elements) are in `prototype/parts/icons.js`; copy them verbatim; the two Android-only glyphs (`vertical-video`, `arrow-down-to-line`) are specified in `03_UI_Spec.md` §5. No runtime-fetched icon font. |
| Background work | WorkManager (scheduled blocking windows, daily resets, notification delivery) |
| App-usage / blocking enforcement | AccessibilityService (foreground-app detection; Reels & Shorts, Stories, App Blocker, Focus Profile enforcement) |
| Mindful Scroll | AccessibilityService scroll events (`TYPE_VIEW_SCROLLED`) counted per selected app, triggering a brief `SYSTEM_ALERT_WINDOW` pause overlay at the user's threshold (3–10, default 3). **Not** a literal scroll-velocity reduction — that is not achievable through public Android APIs. Overlay timing and OEM event reliability need real-device validation (`06_Plan.md` Phase 0.5). |
| DNS protection | Android **Private DNS** setting pointed at AdGuard Family DNS; the app only verifies the setting and monitors it for tampering |
| Local VPN | Android VpnService — **optional only**; not required for the core protection to work |
| Device-level lock-down | Device Admin API (Uninstall Protection / Commitment Mode) |
| Audio playback (Wave) | Media3 / ExoPlayer — built-in sounds, the Quran audio stream, the user's own files (via SAF); a foreground `MediaSessionService` for background playback and the media notification (`07_BugFixes.md` §8c / §8e) |
| Adult-content detection | On-device model, AccessibilityService-based screen scanning **scoped to the user-selected apps only** (browsers + presets such as Facebook / YouTube-type apps + any custom app the user adds — never every app on the device), feeding the user-selectable **Blur** or **Exit immediately** response modes, or fully OFF (`02_AppFlow.md` §5). Event-driven (triggered by relevant AccessibilityEvents, throttled / debounced — not continuous polling) and automatically suspended while the screen is off or locked. A separate **Scan Frequency** setting (High / Balanced / Battery Saver) controls throttle aggressiveness, independently of the per-app target list and of Low RAM Mode (§5 item 7, which governs model size / resolution). **Model direction (decided):** an open-source pre-trained model (e.g. a TFLite port of Yahoo's open NSFW classifier) — fast, free, moderate accuracy — rather than a custom-trained model. The exact model version, accuracy threshold and performance benchmarks remain open and are validated in Phase 4 testing (`06_Plan.md`); the architecture must allow swapping the model / pipeline without touching call sites. |
| Localization | English + Bengali as string resources (`values/` and `values-bn/`); generate from the current builder-facing catalogue `strings/strings.json`. `strings/strings.md` is the earlier 1,289-pair prototype extraction and is retained for reference. |

**No cloud backend, remote database or user authentication exists in this phase.** The app is local-first / on-device by default. Do not introduce a cloud sync layer, a login system or a remote API without explicit human approval — that would be a significant, unapproved scope addition.

## 3. Android Project Layout (locked)

```
/focus-harbor
├── /docs                         ← this documentation set (00_START_HERE.md, 01–09, CLAUDE.md)
├── CLAUDE.md
├── .cursorrules
├── /app
│   ├── /src/main
│   │   ├── /java/com/focusharbor
│   │   │   ├── /ui
│   │   │   │   ├── /home
│   │   │   │   ├── /focus          # Focus Hub sub-features (Strict Focus, Keep Me Out, Safety Mode,
│   │   │   │   │                   #   Lock My Phone, Honesty Reminder, Mindful Scroll, Quick Fix) — Pomodoro lives under /study
│   │   │   │   ├── /study          # Study Mode, Pomodoro, Manual Log, subjects, goals, to-do, insights, the session screen
│   │   │   │   ├── /wave           # the ambient-sound engine, presets, mixer, My Audio, Quran audio
│   │   │   │   ├── /settings
│   │   │   │   ├── /protection     # first-time setup, Protection Overview, Reels & Shorts, App Blocker, Focus Profiles, Permissions
│   │   │   │   ├── /reports        # Productivity Overview / Reports
│   │   │   │   ├── /calm           # Calm Space (breathing, grounding, Brain Dump, Worry Time, Thought Labeling, Panic Mode)
│   │   │   │   ├── /clock          # Clock / Timer / Stopwatch (immersive)
│   │   │   │   ├── /tutorial
│   │   │   │   └── /components     # shared Compose components, token-driven (colours, type, badges, cards, pickers)
│   │   │   ├── /data
│   │   │   │   ├── /db             # Room database, DAOs, entities, migrations
│   │   │   │   ├── /repository
│   │   │   │   └── /datastore      # preferences (theme, language, PIN hash reference, app settings)
│   │   │   ├── /service
│   │   │   │   ├── /accessibility  # the AccessibilityService (blocking, Stories, Mindful Scroll, adult-content triggers)
│   │   │   │   ├── /media          # the Wave MediaSessionService
│   │   │   │   ├── /vpn            # optional VpnService
│   │   │   │   └── /workers        # WorkManager jobs (daily reset, schedule enforcement, notifications)
│   │   │   ├── /nsfw               # on-device detection pipeline behind a model-swappable interface
│   │   │   └── /util
│   │   └── /res
│   │       ├── /values             # English strings, theme tokens
│   │       └── /values-bn          # Bengali strings
│   └── build.gradle.kts
├── /tests
│   ├── /unit
│   └── /androidTest                # instrumented tests (Accessibility / blocking behaviour)
└── settings.gradle.kts
```

## 4. Third-Party Services / Dependencies

| Service / Library | Purpose | Notes |
|---|---|---|
| AdGuard Family DNS | Adult-content / DNS-level protection | An external DNS provider, not an SDK dependency; the hostname is in `02_AppFlow.md` §5 |
| Media3 / ExoPlayer | Wave audio: built-in sounds, the Quran audio stream, device audio via SAF (a single file or a whole folder as a playlist) | No YouTube component is approved for this phase (the prototype's YouTube Audio card was retired, `02_AppFlow.md` §10h); folder access uses `ACTION_OPEN_DOCUMENT_TREE` scoped to that one folder only, never broader storage |
| Lucide icon set (+ the approved Tabler / MDI glyphs) | Iconography | Bundled as local vector assets (`03_UI_Spec.md` §5) |
| Moodist sound files | The 60 ambient sounds (`02_AppFlow.md` §10d) | Open-source project `github.com/remvze/moodist`; the recordings are under the Pixabay Content License or CC0 — **each recording's license is verified and recorded before it ships** (`02_AppFlow.md` §10e, `07_BugFixes.md` §8a) |

**No analytics SDK, crash-reporting SDK or ads SDK is approved for this phase.** Do not add Firebase Analytics, Crashlytics, AdMob etc. speculatively — flag to the human if observability tooling is needed.

## 4a. Permissions Summary
Every permission / special access the app requests — nothing beyond this list is approved. The Settings → Permissions screen (`02_AppFlow.md` §15) and the in-app Privacy Policy (`09_PrivacyPolicy.md`) map 1:1 to this table.

| Permission / Access | Why it's needed | How it's requested |
|---|---|---|
| **Accessibility Service** | Reels & Shorts blocking, Stories blocking, App Blocker / Focus Profile enforcement, adult-content scanning (selected apps / browsers only), Mindful Scroll | The user enables it manually in the system Accessibility settings, deep-linked from the seven-step first-time setup (`02_AppFlow.md` §1) after an in-app rationale |
| **Display over other apps** (`SYSTEM_ALERT_WINDOW`) | Block screens, the hard-lock countdown, the adult-content Blur overlay, Mindful Scroll's pause overlay, the Lock My Phone lock screen | Deep-linked system settings screen, after the rationale |
| **Usage access** (`PACKAGE_USAGE_STATS`) | Daily App Usage, Screen Time, Reports via `UsageStatsManager` — without it those numbers cannot be computed at all | `ACTION_USAGE_ACCESS_SETTINGS` (special access, not a manifest runtime permission) |
| **Notification access** (Notification Listener) | Notification Control — silencing other apps' banners when the user asks | `ACTION_NOTIFICATION_LISTENER_SETTINGS` |
| **Device Admin** | Uninstall Protection, Commitment Mode | The standard Device Admin activation flow, after the rationale |
| **POST_NOTIFICATIONS** (Android 13+) | Focus Harbor's own notifications (session / break / timer alerts) | Standard runtime permission dialog |
| **Ignore battery optimisations** (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) | Keeps the AccessibilityService alive in the background on stock Android | A direct system dialog via intent — a real permission, not just a settings link. On OEMs with extra background-kill behaviour (Xiaomi / Oppo / Vivo / Honor-style) this alone may be insufficient; since D-118 the setup step guides only this exemption (one row) and the OEM toggles below are no longer guided in setup |
| **Background running / background activity** (OEM-level toggle) | A separate manufacturer toggle from both Ignore-Battery-Optimisations and Autostart on some skins (name and location vary by OEM and Android version); without it the service can still be throttled | Not guided in setup any more (D-118 — the step keeps only the battery-optimisation row); kept in this table for the Settings → Permissions screen (`02_AppFlow.md` §16, Phase 4), which lists it with its status and a link into the OS settings |
| **Private DNS** (a device setting, not an app permission) | AdGuard Family DNS — the app only *verifies* it is set; it cannot set it for the user | The app reads the system DNS configuration |
| **Per-file audio access via the Storage Access Framework** (`ACTION_OPEN_DOCUMENT` / `ACTION_OPEN_DOCUMENT_TREE`) | Wave's "play audio from this device" — one file or one whole folder through the system file picker | **Not a broad storage / media permission.** The user picks the file or folder; the app receives a scoped, persistable URI permission for only that selection. No `READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE` is requested — a deliberate choice to avoid broad library access for a feature that only needs what the user explicitly chooses |

**Explicitly excluded — never request these:**
- ❌ Camera / Microphone — no feature uses them
- ❌ Location — gone with Calm Space's old emergency framing
- ❌ Phone / Call Log / SMS — no feature uses them
- ❌ Contacts — not needed (no guardian PIN / emergency contacts)
- ❌ Broad storage (`READ_MEDIA_AUDIO`, `READ_EXTERNAL_STORAGE`, legacy `READ/WRITE_EXTERNAL_STORAGE`) — SAF's scoped access covers Wave's need

**Technical manifest permissions (no user grant, not shown on the Permissions screen):** INTERNET — the Quran audio, when the user streams or downloads a surah (§10j), nothing else; FOREGROUND_SERVICE and FOREGROUND_SERVICE_MEDIA_PLAYBACK — Wave background playback and its media notification; RECEIVE_BOOT_COMPLETED — the Self-Lock PIN retry counter / lockout reset after a phone restart (`02_AppFlow.md` §16a). Nothing else. The eight above remain the only user-facing permissions.

## 5. Security Constraints
1. **No subscription / payment SDK of any kind** (PRD Non-Goals) — no Play Billing.
2. **DNS tamper protection:** the app detects when Private DNS is changed away from AdGuard Family DNS or disabled, and immediately reflects Protection as OFF (grey shield on red, `03_UI_Spec.md` §2).
3. **Accessibility permission is security-sensitive:** every blocking / detection feature gated behind it **fails safe and visibly** — if the permission is revoked, blocking stops and the UI says so; it never silently pretends protection is active.
4. **PIN protection:** the Self-Lock PIN is stored **hashed with an Android-Keystore-backed key only** — never in plaintext in Room or DataStore. 5 digits, mandatory. Lockout policy per `02_AppFlow.md` §16a: the 1st–2nd wrong attempt → no lockout; the 3rd–8th → 15 s each; the 9th → the Recovery option. **Deliberate exception (human-approved):** the Set New PIN screen does **not** set `FLAG_SECURE` — screenshots / screen recording are allowed there. Do not "fix" this.
5. **Uninstall Protection / Device Admin:** follows Android's standard Device Admin deactivation flow (Android does not allow fully preventing an uninstall; the app adds meaningful friction — deactivation plus confirmation before an uninstall becomes possible).
6. **On-device adult-content processing:** no image or frame data ever leaves the device — a hard privacy constraint, not a performance choice. Any future cloud-assisted detection needs explicit human approval and a Privacy Policy update.
7. **Low RAM Mode:** a user-selectable runtime configuration (smaller model, lower image resolution, lower frame-processing frequency) — never a separate build variant.
8. **Local data only:** there is no backend; all usage / report data lives in Room; no telemetry leaves the device without explicit future approval. The only two outside connections are the Private DNS lookups made by Android itself and the Quran audio the user streams or downloads a surah from (`09_PrivacyPolicy.md`).
9. **Cache vs data:** Settings → Data & Storage → **Clear cache** deletes only the cache directory (thumbnails, ExoPlayer buffers, recent-list thumbnails, temporary files); it never touches Room, DataStore, the Keystore-backed PIN hash, the user's picked SAF folders or the **Quran audio the user downloaded for offline listening** (`02_AppFlow.md` §10j) — those files are not cache: they sit in `filesDir/quran/` with their own row and their own **Clear Quran audio** button (§16d), which deletes only them. No other "clear" exists. There is **no "clear data" button** — uninstalling is the only full wipe. Sizes come from the app's own cache dir + database files, computed off the main thread.
10. **Privacy Policy:** the in-app page (Settings → Data & Privacy → Privacy Policy, `02_AppFlow.md` §16e) is the complete policy (`09_PrivacyPolicy.md`, English and Bengali, dated 6 December 2026) and lists exactly the permissions of §4a and the third parties of §4. Any change to §4 / §4a / this §5 is a policy change and updates the page in the same build. Any new off-device data flow needs explicit human approval first (item 8) and a dated note on the page.

## 6. Non-Functional Requirements
- **Blocking latency:** Reels & Shorts / App Blocker enforcement must act fast enough that the user cannot meaningfully consume content before interception — target: detection and action within ~1 second of foregrounding a blocked surface where technically feasible through the AccessibilityService.
- **Timer accuracy:** Pomodoro / Study / Clock timers must not drift — compute elapsed time from `System.currentTimeMillis()` / `SystemClock.elapsedRealtime()` deltas, never by naive tick accumulation (accurate time tracking underpins the study reward system, PRD Epics F / G).
- **Rotation override** applies to Clock / Timer / Stopwatch only and must not affect any other screen's orientation behaviour.
- **Low-end devices:** the app stays responsive and usable in Low RAM Mode on devices meeting the min-SDK bar.
- **Localization:** Bengali and English are both complete at launch — no partially localised screen. Layouts must grow with the system font scale (`03_UI_Spec.md` §1c).
- **Background audio:** Wave playback survives screen changes, navigation away and backgrounding (`07_BugFixes.md` §8c), with media-notification controls (`07_BugFixes.md` §8e).
- **Test device:** Honor 400 Lite (the human's device) — OEM-specific behaviour (Autostart, background killing) is validated on it.
