# 05_Schema.md — Local Data Schema (Room / SQLite) — FINAL STATE

> **No cloud backend or auth system exists in this phase** (`04_TRD.md` §2). There is no Row-Level Security and no user-account flow — security is **on-device PIN protection** plus Android's app sandboxing. This document defines Room entities for a single local user / device.
>
> **Where the column list comes from.** The entities below are the Android schema; the column names, defaults and JSON shapes were reconciled with the approved prototype's state object (`prototype/parts/core.js`, `DEFAULTS`), which is the authority for *shape and defaults*. Tables may keep their original names (e.g. the Focus Profile table is still called `Schedule` in code); what matters is the columns and their meaning.

## 1. Entity Overview

```
AppPreferences                (singleton row — every setting, including the focus-tool states as JSON)
TrackedApp                    (App Blocker targets, Reels & Shorts toggles, whitelist flags, scan / scroll targets)
BlockedWebsite                (the user's own distracting-website list)
Schedule                      (= Focus Profile: Regular / Temporary blocking windows with their apps and rules)
PomodoroSession               (Focus / Break segments)
Subject                       (Study Mode)
StudySession                  (linked to Subject, optionally to a PomodoroSession; manual entries too)
StudyGoal                     (daily goal, minutes)
TodoTask
BlockedAttemptLog
PauseLog                      (every pause / unlock / bypass, with the pool it drew from)
EmergencyAllowanceState       (singleton — the live remaining pool and the two extra grants)
SoundAsset                    (bundled catalogue + license tracking — NOT user data)
SoundMix                      (Wave custom mixes, max 3)
DeviceAudioPlaylistState      (singleton — My Audio source + Recent lists)
QuranProgress                 (per-track resume position)
NotificationSilenceRule
WorryJournalEntry             (Calm Space — Brain Dump; local only)
WorryTimeSchedule             (Calm Space — Worry Time; local only)
ReportAggregateDaily          (optional precomputed rollups)
```

Standing rules that cross every table:
- **The default dialer, contacts, messages and camera are never blocked by anything** — no column ever stores them as a blocked / limited / locked / reminded target; the pickers never offer them; the block decision lets them through before any rule.
- **Calm Space's Breathing Exercise, Mindful Pause and Grounding store nothing** — no table, no row, no count, ever. Only Brain Dump entries and the Worry Time schedule persist (local only).
- **The Tutorial keeps no read-tracking.**
- **Brain Dump text and the Worry Time schedule never leave the device and are never read by any analytics event.**

## 2. Entities

### 2.1 `AppPreferences` (singleton — one row, id fixed at 1)

**Appearance, language, boot**
| Column | Type | Notes |
|---|---|---|
| `id` | `Int` | PK, always `1` |
| `theme` | `String` | `light` / `dark` / `system` (green is out of scope) |
| `language` | `String` | `en` / `bn` |
| `splashAnimationEnabled` | `Boolean` | default `true`. `false` → the boot splash shows the logo with the light sweep instead of the storm → shelter scene (`02_AppFlow.md` §0a). Set from Settings → App Experience → Splash animation. |
| `firstBootDone` | `Boolean` | default `false`; set to `true` right after the first boot splash has been shown. While `false` the splash plays the scene regardless of `splashAnimationEnabled`; afterwards the toggle governs. An install that predates the column counts as past its first boot. |

**Setup and protection**
| Column | Type | Notes |
|---|---|---|
| `setupStep` | `Int` | default `1` — how far the seven-step first-time setup got (1 … 7) |
| `setupCompleted` (= `onboardingCompleted`) | `Boolean` | default `false` |
| `protectionEnabled` | `Boolean` | Main Protection's current state |
| `dnsTamperFlag` | `String?` | null, or a note of the detected Private-DNS tamper (shown on the Protection Card) |

**Self-Lock PIN**
| Column | Type | Notes |
|---|---|---|
| `pinHash` | `String?` | Android-Keystore-backed hash; null = no PIN set. The PIN is always exactly **5 digits** |
| `fingerprintUnlockEnabled` | `Boolean` | legacy column name for the system biometric preference; when true Android's BiometricPrompt is offered beside the keypad and may use any enrolled system modality, including face. Focus Harbor never stores or touches biometric data and builds no face recognition or authentication. Preserved across PIN recovery / reset. *(Default: the earlier spec said `false`; the approved prototype ships with it on — see `RECONCILIATION.md`.)* |
| `pinUnlockFirstMethod` | `String` | default `"pin"` (`"pin"` / `"biometric"`, added in Room v2 via `MIGRATION_1_2`). Governs `PinModal` only: `"pin"` opens the PIN keypad immediately; `"biometric"` auto-launches Android's generic `BiometricPrompt` once if biometric unlock is on, hardware biometric is usable, and the PIN is not locked out, falling back cleanly to the keypad on cancel, failure, or unavailability without mutating retries or overwriting the setting. Never affects Set New PIN or Recovery (`02_AppFlow.md` §16, §16a). |
| `pinRetryCount` | `Int` | default `0`. Wrong attempts per `02_AppFlow.md` §16a: 1st–2nd → no lockout; **3rd–8th → a 15 s lockout each; 9th → Recovery**. Resets on a correct PIN, a successful system biometric authentication or a successfully saved Recovery PIN — never on app close / force-stop; a full phone restart zeroes it |
| `pinLockoutUntil` | `Long?` | epoch millis; null when not locked out. While `now < pinLockoutUntil` both PIN entry and system biometric authentication are disabled. Persists across app close / reopen; a full phone restart clears it together with `pinRetryCount` |

**Commitment / device**
| Column | Type | Notes |
|---|---|---|
| `uninstallProtectionEnabled` | `Boolean` | default `false` |
| `commitmentModeEnabled` | `Boolean` | default `false` |
| `lowRamModeEnabled` | `Boolean` | default `false` |

**Focus tools** (behaviour in `02_AppFlow.md` §3)
| Column | Type | Notes |
|---|---|---|
| `strictFocusDefault` | `Boolean` | default `false` — the sessions default: whether Study sessions start strict; a running session stores its own `strict` flag |
| `keepMeOutJson` | `String` | default `[]` — active Keep Me Out lockouts `{ id, appPackage, startedAt, until, source: keep_me_out \| panic }`; expired entries are pruned on read |
| `safetyModeJson` | `String` | default `{ on: false, until: null, apps: [instagram, facebook, fblite, youtube, tiktok, x, reddit, linkedin, snapchat] }` |
| `honestyReminderJson` | `String` | default `{ on: false, frequency: always \| hourly \| study, apps: [instagram, facebook, youtube, tiktok, x, reddit], day: null, count: 0, lastShown: {}, seconds: 5, after: question, text: "", opens: {}, pauses: 0, pausedMs: 0 }` — `seconds` ∈ {3, 5, 10, 20, 30} (the ladder lengthens automatically 3 → 5 → 10 → 20 → 30 with the day's opens per app); `after` ∈ {question, auto} = what happens when the countdown ends (the question card, or the app opens by itself); `text` = the line on the pause screen (empty = the default line); the counters reset with `day` at midnight. **The typed intention is never stored.** Kept on the phone only |
| `panicModeJson` | `String` | default `{ calmSeconds: 60, blockMinutes: 10, lastAt: null }` |
| `strictBypassDay` | `String?` | default `null` — the calendar day (`YYYY-MM-DD`) on which the once-a-day Strict Focus bypass (biometric or Self-Lock PIN) was used; while it equals today a second bypass is refused; a new day clears it |
| `lockphoneJson` | `String?` | default `{ on: false, until: null, apps: [], startedAt: null }` — Lock My Phone: `until` epoch ms (the lock ends by itself), `apps` 0–3 package names picked before turning it on (never the four system apps), `startedAt` epoch ms for the progress bar |
| `lockKeyDay` | `String?` | default `null` — the day the **parachute key** was spent; while it equals today no key is left (count 0, SLIDE TO EXIT off); never carried over |
| `hubJson` | `String?` | default `null` (= the preset) — Focus Hub's card layout `{ order: [12 ids], main: [ids in Focus tools] }`; ids `profiles · strict · calm · lockphone · study · clock · keepmeout · honesty · safety · mindful · appblocker · quickfix`; preset main = `profiles · strict · calm · lockphone`. Written by Customize Focus Hub; normalised on read (unknown ids dropped, missing ids appended in preset order) |

**Blocking features**
| Column | Type | Notes |
|---|---|---|
| `nsfwDetectionMode` | `String` | `blur` / `exit_immediately` / `off` — default `blur`; exactly these three values |
| `nsfwScanFrequency` | `String` | `high` / `balanced` / `battery_saver` — default `balanced`; independent of the mode and of Low RAM Mode |
| `nsfwDetectionEnabled` | `Boolean` | default `true` |
| `nsfwBrowserScanEnabled` | `Boolean` | default `true` — the browser is a scan target on by default (not an installed app row) |
| `nsfwScanTargetApps` | `String` | default presets on: facebook, instagram, youtube (stored on each `TrackedApp.isNsfwScanTarget`) |
| `websiteBlockerRedirectUrl` | `String` | default `"https://www.hadithbd.com/"` — where a blocked-website hit redirects in place; user-editable |
| `reelsShortsToggles` | `String` | the Reels & Shorts switches (`TrackedApp` rows of category `reels_shorts`): defaults **Instagram Reels ON · YouTube Shorts ON · Facebook short videos ON · Facebook full videos OFF · Facebook Lite short videos ON · Facebook Lite full videos OFF · TikTok (full app) ON · Instagram Stories OFF · Facebook Stories OFF · YouTube Comments off OFF** |
| `scrollDelayEnabled` | `Boolean` | Mindful Scroll — default `false` (opt-in). The internal `scrollDelay*` names are kept on purpose (the user-facing name is Mindful Scroll) |
| `scrollDelayThreshold` | `Int` | default `3`, CHECK between 3 and 10 |
| `scrollDelayMinDurationSeconds` | `Int` | default `15`, CHECK between 10 and 30. The overlay fires only once both the count and this duration are met within one continuous-scroll window; a 2-second inactivity gap resets the window (a fixed constant) |

**Notifications** (Epic L)
| Column | Type | Notes |
|---|---|---|
| `silenceDuringFocusSessionEnabled` | `Boolean` | default `true` — non-whitelisted apps' notifications are suppressed during a Focus Session or an active Focus Profile window |
| `focusHarborNotifSoundFocusSession` / `…VibrateFocusSession` | `Boolean` | default `true` / `true` |
| `focusHarborNotifSoundStudyComplete` / `…VibrateStudyComplete` | `Boolean` | default `true` / `true` |
| `focusHarborNotifSoundTimerComplete` / `…VibrateTimerComplete` | `Boolean` | default `true` / `true` |

**Clock**
| Column | Type | Notes |
|---|---|---|
| `clockStyleJson` | `String` | default `{ clock: digital, timer: ring, stopwatch: digital }` — each Clock-screen mode keeps its own style: the Clock `digital` / `analog` / `flip`, the Timer `digital` / `ring` / `flip`, the Stopwatch `digital` / `analog` / `flip`; set by long-press on the face or in Clock settings |

**Pause & Emergency Allowance** (see also §2.10 / §2.10a)
| Column | Type | Notes |
|---|---|---|
| `dailyPauseAllowanceMinutes` | `Int` | default `30` — the configured daily default (custom pauses 1 … 180 min) |
| `emergencyAllowanceResetTime` | `String` | `HH:mm`, default `"00:00"` — the daily reset of the allowance pool. Independent of Study Mode's 4 AM boundary and of App Blocker's fixed-midnight usage reset (three distinct "daily reset" concepts) |

**Dashboard / Home**
| Column | Type | Notes |
|---|---|---|
| `dashboardCardOrder` | `String` | Quick Access order — the six ids `schedule, reels, clock, appblocker, calm, tutorial`, all always shown (reorder-only) |
| `dashboardTopCard` | `String` | `hero` / `greet` — what Home shows under the header: the Hero Stat Row or the Greeting card; default `hero` |
| `dashboardGreetingJson` | `String` | `{ line: "", name: "" }` — the greeting line (empty = the default by language: "Assalamu Alaikum" / "আসসালামু আলাইকুম") and the user's name; an empty name shows the preset **"Guest"** / **"অতিথি"**. The small line above the greeting is not stored — it follows the clock (Good morning 05–12 · Good afternoon 12–16 · Good evening 16–20 · Good night otherwise; শুভ সকাল / শুভ দুপুর / শুভ সন্ধ্যা / শুভ রাত্রি). Kept on the phone only |

**Study settings** (per-user defaults; sessions live in their tables)
| Column | Type | Notes |
|---|---|---|
| `pomodoroFocusMinutes` / `pomodoroShortBreakMinutes` / `pomodoroLongBreakMinutes` / `pomodoroLongBreakEvery` | `Int` | defaults `25` / `5` / `15` / `4`; focus 5–90, short 1–14, long 15–30. Study settings' **Reset** restores exactly these four and the Allowed Apps list |
| `studyAllowedAppsJson` | `String` | default `["calculator", "notion"]` |
| `subjectColors` | — | the 12-colour subject palette is a constant (not stored per user); a subject stores its colour |

**Wave preferences** (user mixes, loved sounds and recents are data; see `SoundMix`, `DeviceAudioPlaylistState`)
| Column | Type | Notes |
|---|---|---|
| `waveMasterVolume` | `Int` | default `80` |
| `waveLovedJson` | `String` | default `[]` — the sound ids the user hearted (the "Loved" chip) |
| `waveShuffle` | `Boolean` | default `false` |
| `waveCrossfade` | `Boolean` | default `true` |
| `myAudioVolume` | `Int` | default `80` |
| `quranReciter` / `quranSource` | `String` | default `alafasy` / `stream` (`stream` = the Live-stream segment, `offline` = the Offline segment of downloaded surahs, D-113; the prototype's `demo` value is prototype-only and never written on Android — `02_AppFlow.md` §0b) |

**Calm Space settings** (see §2.14)
| Column | Type | Notes |
|---|---|---|
| `calmSpaceThoughtLabelingEnabled` | `Boolean` | default `true` |
| `calmSpaceWorryTimeEnabled` | `Boolean` | default `true` — turning it off also cancels the pending Worry Time reminder |
| `worryTime` / `worryDurationMinutes` / `worryReminderEnabled` | `String` / `Int` / `Boolean` | default `"18:00"` / `15` / `true` |

### 2.2 `TrackedApp`
| Column | Type | Notes |
|---|---|---|
| `packageName` | `String` | PK |
| `displayName` | `String` | |
| `blockMode` | `String` | `none` / `full_block` / `time_limit` / `whitelist` |
| `dailyLimitMinutes` | `Int?` | null unless `blockMode = time_limit` |
| `category` | `String` | `reels_shorts` / `general` / `study_whitelist` / `focus_whitelist` / `system` (the four never-blocked apps) |
| `shortFormSubType` | `String?` | `instagram_reels` / `youtube_shorts` / `facebook_shorts` / `facebook_lite_shorts` / `tiktok_full` / `instagram_stories` / `facebook_stories` / `youtube_comments`; null for general apps. `facebook_shorts` and `facebook_lite_shorts` are distinct rows (`com.facebook.katana` vs `com.facebook.lite`) sharing the same 3-minute mandatory-block rule. `tiktok_full` is a Reels & Shorts toggle (full-app block). `youtube_comments` has **no 3-strike lock of its own** (a single "Got it" card) |
| `isNsfwScanTarget` | `Boolean` | default `false`, except the presets (Facebook, Instagram, YouTube) on first load. Independent of `blockMode` / `category` |
| `isScrollDelayTarget` | `Boolean` | Mindful Scroll target — default `false`, except the presets (Facebook, Instagram, Twitter/X, TikTok, Reddit, LinkedIn, Snapchat). A third independent dimension on the same row |

The default whitelist is `gmail`, `notion`.

### 2.2a `BlockedWebsite`
The user's own distracting-website list (adult-site protection stays DNS-driven). Default list: `reddit.com`, `twitter.com`.

| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `domainOrUrlPattern` | `String` | the site the user added |
| `createdAt` | `Long` | epoch millis |

### 2.3 `Schedule` — the Focus Profile
| Column | Type | Notes |
|---|---|---|
| `id` | `String` | PK — the three built-ins have fixed ids `pf-student` / `pf-productivity` / `pf-night`; the user's own get a generated id |
| `name` | `String` | the built-ins' names are fixed: **Student Focus · Productivity · Night Detox** (cannot be deleted; everything else editable; they arrive switched off) |
| `type` | `String` | `regular` / `temporary` |
| `startTime` / `endTime` | `String` | `HH:mm`. Built-in defaults: Student Focus 21:00–23:00 Sat–Wed; Productivity 09:00–17:00 Mon–Fri; Night Detox 23:30–06:00 every day |
| `activeDays` | `String` | serialised set of day indices (0 = Sunday … 6 = Saturday). Display order is Saturday first, the week runs Saturday to Friday (D-125); the stored indices do not change |
| `date` | `String?` | `YYYY-MM-DD` — only for `type = temporary`; a past date is refused |
| `template` | `String` | `student` / `productivity` / `night` / `custom` — the app-template the profile was created from |
| `apps` | `String` | serialised list of blocked package ids (the App Block rule); the templates pre-fill it — student = social + video + ludo; productivity = social + video; night = social + video + ludo + whatsapp + browser; custom = empty |
| `notif` (`silenceNotifications`) | `Boolean` | default `false` — the **Notification Block** switch; while such a profile is active, non-whitelisted apps' notifications are suppressed |
| `honesty` | `Boolean` | default `false` — the **Honesty Reminder** rule for this profile |
| `isActive` (`enabled`) | `Boolean` | the card's switch |

### 2.4 `PomodoroSession`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `segmentType` | `String` | `focus` / `short_break` / `long_break` |
| `plannedDurationSeconds` | `Int` | |
| `actualDurationSeconds` | `Int?` | set on completion / early stop |
| `status` | `String` | `running` / `paused` / `completed` / `stopped_early` |
| `strict` | `Boolean` | whether the session ran strict (no early end, no pause, no other apps) |
| `linkedSubjectId` | `Long?` | FK → `Subject.id`, nullable |
| `startedAt` | `Long` | epoch millis |
| `endedAt` | `Long?` | epoch millis |
| `cycleIndex` | `Int` | position within the long-break cycle |

**Index** `(startedAt)` for timeline / report queries; a partial lookup on `(status)` for "currently running" (one running segment at a time, enforced at repository layer). A **standalone Strict Focus mode is not a row** — it runs as a strict block for its minutes, ends silently and is never logged; only a strict *Study* session is a row.

### 2.5 `Subject`
| Column | Type | Notes |
|---|---|---|
| `id` | `String` | PK |
| `name` | `String` | |
| `color` | `String` | one of the 12-colour palette (`#405D46` forest, `#78947B` sage, `#B58B70` clay, …) — drives the hero ring arcs, the Insights donut and the dots |
| `createdAt` | `Long` | epoch millis |
| `archived` | `Boolean` | default `false` |

### 2.6 `StudySession`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `subjectId` | `Long?` | FK → `Subject.id` (null = "No subject — Freeform session") |
| `pomodoroSessionId` | `Long?` | FK → `PomodoroSession.id`, set when the Study Timer produced it |
| `durationSeconds` | `Int` | |
| `startedAt` | `Long` | epoch millis |
| `endedAt` | `Long` | epoch millis |
| `source` | `String` | `pomodoro` / `freeform_timer` / `manual`. Manual entries have no `pomodoroSessionId` and are **always rendered with a visible "Manual" tag**, never merged indistinguishably with timer rows. A manual entry may be edited / deleted only while its date is the current study day |

**Index** `(subjectId, startedAt)` for the Insights breakdown; `(startedAt)` for the daily reward summary ("studied Xh Ym today" = the sum of `durationSeconds` whose `startedAt` falls in today's **study day, 4 AM → 4 AM device local time**). The 4 AM boundary applies only to Study "today" queries — `TrackedApp` daily limits and the Pause Log's allowance stay on their own resets.

### 2.7 `StudyGoal`
| Column | Type | Notes |
|---|---|---|
| `id` | `Int` | PK, singleton |
| `dailyGoalMinutes` | `Int` | default `240` (4 h); range 1 h … 16 h in 15-minute steps |
| `updatedAt` | `Long` | epoch millis |

### 2.8 `TodoTask`
| Column | Type | Notes |
|---|---|---|
| `id` | `String` | PK |
| `subjectId` | `Long?` | FK → `Subject.id`, nullable |
| `title` | `String` | |
| `isCompleted` | `Boolean` | default `false` |

### 2.9 `BlockedAttemptLog`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `packageName` | `String` | which app / surface |
| `shortFormSubType` | `String?` | matches `TrackedApp.shortFormSubType` when applicable |
| `attemptNumber` | `Int` | 1, 2, 3 — the 3rd triggers the hard lock (`02_AppFlow.md` §4) |
| `occurredAt` | `Long` | epoch millis |

**Index** `(occurredAt)` for daily / weekly / monthly Reports aggregation.

### 2.10 `PauseLog`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `durationMinutes` | `Int` | the **originally selected** duration, CHECK between 1 and 180 |
| `actualUsedSeconds` | `Int` | what is actually deducted — less than `durationMinutes * 60` when the user returns early |
| `scopeDescription` | `String` | what was paused ("All Protection", a specific profile, an app …) |
| `sourceAction` | `String` | `app_blocker` / `schedule_blocker` (Focus Profile) / `reels_shorts` / `focus_session_early_exit` — the four actions that share the pool |
| `drawnFrom` | `String` | `shared_pool` / `extra_grant_1` / `extra_grant_2` |
| `startedAt` | `Long` | epoch millis |
| `endedAt` | `Long?` | null while the pause is still active; set when it ends (naturally or by running out) |

### 2.10a `EmergencyAllowanceState` (singleton)
The live remaining state — distinct from `AppPreferences.dailyPauseAllowanceMinutes`, which is only the configured default.

| Column | Type | Notes |
|---|---|---|
| `id` | `Int` | PK, always `1` |
| `remainingSecondsToday` | `Int` | starts each day at `dailyPauseAllowanceMinutes * 60`; decremented by `actualUsedSeconds` across all four actions |
| `extraGrant1UsedToday` / `extraGrant2UsedToday` | `Boolean` | default `false` / `false` — the two extra 10-minute grants |
| `lastResetAt` | `Long` | epoch millis of the last daily reset; compared with `emergencyAllowanceResetTime` to detect the next due reset |

### 2.10b `SoundAsset` — bundled catalogue data (not user data)
| Column | Type | Notes |
|---|---|---|
| `id` | `String` | stable slug, e.g. `rain-on-a-window` |
| `displayName` | `String` | e.g. "Rain on Window" |
| `category` | `String` | `rain` / `nature` / `animals` / `places` / `transport` / `things` / `urban` / `noise` |
| `brief` | `String?` | the one-line brief shown under the name — only the six Noise sounds carry one (`02_AppFlow.md` §10d) |
| `originalSource` | `String` | "Moodist" |
| `originalCreator` | `String?` | |
| `sourceUrl` | `String` | |
| `licenseName` | `String` | Pixabay Content License or CC0 — recorded per recording |
| `attributionRequired` / `commercialUsePermitted` / `redistributionPermitted` | `Boolean` | |
| `verificationStatus` | `String` | `pending_verification` / `license_verified` / `approved_for_release` / `rejected` |
| `isNearMatch` | `Boolean` | internal tracking for the entries that were matched by name to the catalogue — never shown to the user |

> **Hard rule:** no audio file is bundled into a release build until its row is `approved_for_release`. The two pending bonus candidates (**Forest**, **Tin roof**) get rows starting at `pending_verification` and are not exposed in the library until approved. The prototype's in-browser recipes (`prototype/parts/audio.js`) are the fallback for a sound whose check is pending.
>
> **Presets** are static bundled content too — the 13 named combinations of `02_AppFlow.md` §10c, each a named list of `SoundAsset` ids with default volumes. Only `SoundMix` is user data.

### 2.11 `SoundMix`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate; **max 3 rows, enforced at repository layer** (a clear UI message rather than a silent DB failure) |
| `name` | `String` | |
| `soundLayers` | `String` | serialised list of `{ soundId, volume }` |
| `createdAt` | `Long` | epoch millis |

### 2.12a `DeviceAudioPlaylistState` (singleton)
| Column | Type | Notes |
|---|---|---|
| `id` | `Int` | PK, always `1` |
| `sourceType` | `String` | `single_file` / `folder` |
| `sourceUri` | `String` | persisted SAF URI — the single file's, or the folder tree's (`ACTION_OPEN_DOCUMENT_TREE`) |
| `currentFileName` | `String?` | in folder mode: the playing file's name, so playback resumes at the right track after a restart |
| `positionMs` | `Long` | last playback position, resumed on reopen |
| `updatedAt` | `Long` | epoch millis |
| `recentJson` | `String?` | the My Audio **Recent** lists `{ files: [{ name, at }], folders: [{ name, at, count }] }` — audios newest first, capped at 10; folders capped at 3; deduped by name; **names and times only, no URI** (a row plays only while its file is available in the session). "Clear recent" empties both lists |

### 2.12 `QuranProgress`
| Column | Type | Notes |
|---|---|---|
| `trackId` | `String` | PK (surah + reciter identifier) |
| `positionMs` | `Long` | last playback position |
| `updatedAt` | `Long` | epoch millis |

### 2.12b `QuranOfflineAudio` — the surahs downloaded for offline listening (D-113)
One row per complete download. A download in progress or a failed one has **no row** (its partial file is deleted); the live progress is in-memory state only.

| Column | Type | Notes |
|---|---|---|
| `trackId` | `String` | PK — the same surah + reciter identifier as `QuranProgress.trackId` |
| `surahNumber` | `Int` | 1–114 |
| `reciterId` | `String` | `alafasy` · `husary` · `minshawi` · `abdulbasit` (the prototype's four) |
| `fileName` | `String` | relative path under `filesDir/quran/` — `quran/<reciterId>/<NNN>.mp3` |
| `bytes` | `Long` | file size at completion (shown in the Offline list and the Data & Storage row) |
| `downloadedAt` | `Long` | epoch millis |
| `sourceUrl` | `String` | the exact URL the file came from (for the record; never re-fetched automatically) |

Cleared as a whole by Settings → Data & Storage → **Clear Quran audio** (`02_AppFlow.md` §16d); removed one by one from the Offline list. Deleting a row does not touch `QuranProgress` (the position is simply unused once the file is gone).

### 2.13 `NotificationSilenceRule`
| Column | Type | Notes |
|---|---|---|
| `packageName` | `String` | PK |
| `isSilenced` | `Boolean` | default `false` — the manual per-app silence toggle (default silenced: reddit, x) |

The effective "silence during Focus Session / Focus Profile" behaviour is computed as `silenceDuringFocusSessionEnabled AND NOT (packageName is whitelisted)` — there is **no per-app override** in this phase; do not build one.

### 2.14 Calm Space — almost no persistence
Breathing Exercise, Mindful Pause and Grounding store nothing: their timers and state are in-memory only, discarded on exit (the Grounding step labels and the progress dots follow in-memory state; a step moved on with nothing found is not scored or stored). The two exceptions, **local-device-only, never cloud-synced, never read by analytics**:

#### 2.14a `WorryJournalEntry` (Brain Dump)
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `text` | `String` | free-form, no mandatory format |
| `createdAt` | `Long` | epoch millis |
| `updatedAt` | `Long` | epoch millis |

#### 2.14b `WorryTimeSchedule`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `scheduledTime` | `String` | `HH:mm` (default 18:00) |
| `durationMinutes` | `Int` | default 15 |
| `reminderEnabled` | `Boolean` | default `true`; turning Worry Time off in settings cancels the pending reminder |
| `savedWorryText` | `String?` | the worry saved for this slot, if any |
| `createdAt` | `Long` | epoch millis |

No sync and no export of journal content (no auto-export / share feature exists; do not add one without asking).

### 2.15 Usage aggregates behind the Reports (Productivity Overview)
The reports are computed from the logs above plus the device's usage data; the prototype keeps the following per-day aggregates, which the Android build derives from `UsageStatsManager` and the logs (precomputing them nightly is optional):

| Aggregate | Meaning |
|---|---|
| per-app usage minutes per day (`usage`) and per hour of the day (`usageHourly`) | screen time and the hourly distribution |
| blocked-attempt counts per app / surface (`blocked`) | the Blocked Attempts report |
| "time saved" minutes (`saved`) | the estimated minutes the blocks gave back |
| notifications silenced counts (`notifSilenced`) | Notification Control's effect |
| focus days (`focusDays`) | the days the study goal was hit — the streak |

### 2.16 `ReportAggregateDaily` *(optional — defer unless profiling shows it is needed)*
| Column | Type | Notes |
|---|---|---|
| `date` | `String` | PK, `YYYY-MM-DD` |
| `screenTimeMinutes` / `focusMinutes` / `studyMinutes` / `blockedAttempts` / `timeSavedMinutes` | `Int` | the day's rollups |

## 3. On-Device Security Model (replaces cloud RLS / auth)
- **The Self-Lock PIN gates:** turning Main Protection off, Complete Off, deleting / editing an active Focus Profile, Commitment Mode changes, Uninstall Protection changes, every Temporary Unlock / bypass, ending a lock tool early.
- **PIN storage:** hash only, via Android-Keystore-backed hashing — never plaintext, never reversible encryption.
- **Device Admin API** provides the uninstall-protection friction — an OS mechanism, not a database concern.
- **No row-level access control is needed** — the whole Room database belongs to one on-device user; Android's app sandbox isolates it.
- If a future cloud-sync or multi-device feature is approved, this section is revisited then — **do not build speculative auth scaffolding now.**

## 4. Migration Convention
Room schema changes go through Room's standard `Migration` objects, one per version bump, with exported schema JSON committed under `/app/schemas`. Never `fallbackToDestructiveMigration()` in a shipped build — every schema change needs an explicit migration path. Current migrations:
- **`MIGRATION_1_2` (v1 -> v2, D-127):** adds `pinUnlockFirstMethod TEXT NOT NULL DEFAULT 'pin'` to `app_preferences` so both fresh installs and existing installs default to `"pin"` without touching `pinHash`, `fingerprintUnlockEnabled`, or lockout state.

User data that a new version interprets differently is migrated once at boot (the prototype's pattern: a stored pre-change shape is converted, never dropped).
