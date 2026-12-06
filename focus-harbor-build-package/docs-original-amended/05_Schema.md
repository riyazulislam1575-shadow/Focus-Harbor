# 05_Schema.md — Local Data Schema (Room / SQLite)

> **No cloud backend or auth system exists in this phase** (see `04_TRD.md` §2). There is therefore no Supabase-style Row-Level Security or user-account auth flow — security is handled via **on-device PIN protection** and Android's own app-sandboxing, not multi-tenant RLS. This document defines Room entities for a single local user/device.

## 1. Entity Overview

```
AppPreferences (singleton row)
TrackedApp (blocker targets, Reels/Shorts toggles, whitelist flags)
Schedule (Schedule Blocker rules)
PomodoroSession (Focus/Break segments)
Subject (Study Mode)
StudySession (linked to Subject, optionally linked to a PomodoroSession)
StudyGoal
TodoTask
BlockedAttemptLog
PauseLog
SoundMix (Wave custom mixes, max 3 enforced at repository layer)
QuranProgress (singleton-per-track resume position)
ReportAggregateDaily (precomputed daily rollups, optional perf optimization)
```

## 2. Entities

### 2.1 `AppPreferences` (singleton — one row, id fixed at 1)
| Column | Type | Notes |
|---|---|---|
| `id` | `Int` | PK, always `1` |
| `theme` | `String` | `light` / `dark` / `system` — Green theme removed from scope 2026-11-13 |
| `language` | `String` | `en` / `bn` |
| `splashAnimationEnabled` | `Boolean` | **Added 2026-12-01 (human directive D-007).** default `true`. When `false` the boot splash (`02_AppFlow.md` §0a) shows the logo with option C's light sweep instead of the storm → shelter scene (D-008); the first launch after install plays the scene regardless (see `firstBootDone`). Set from Settings → App Experience → Splash animation. |
| `firstBootDone` | `Boolean` | **Added 2026-12-01 (human directives D-007 + D-009).** default `false`; set to `true` right after the first boot splash has been shown, persisted. While `false` the boot splash (`02_AppFlow.md` §0a) plays the storm → shelter scene regardless of `splashAnimationEnabled`; afterwards the toggle governs. An install that predates this column is treated as past its first boot. |
| `strictFocusDefault` | `Boolean` | **Added 2026-12-02 (human directive D-015, 02_AppFlow §3b).** default `false`. Default state of the Strict Focus switch in the Study Session Review; the running session stores its own `strict` flag. |
| `keepMeOutJson` | `String` | **Added 2026-12-02 (D-015, §3c).** default `[]`. Active Keep Me Out lockouts: `{ id, appPackage, startedAt, until, source: keep_me_out \| panic }`. Expired entries are pruned on read. |
| `safetyModeJson` | `String` | **Added 2026-12-02 (D-015, §3d).** default `{ on: false, until: null, safetyList: [instagram, facebook, facebook_lite, youtube, tiktok, x, reddit, linkedin, snapchat] }`. |
| `honestyReminderJson` | `String` | **Added 2026-12-02 (D-015, §3e). Extended 2026-12-03 (D-044, §3e).** default `{ on: false, frequency: always \| hourly \| study, apps: [instagram, facebook, youtube, tiktok, x, reddit], shownTodayDate, shownTodayCount, lastShownJson, pauseSeconds: 5, afterPause: question, reminderText: "", opensTodayJson: {}, pausesTodayCount: 0, pausedTodayMs: 0 }` — `pauseSeconds` ∈ {3, 5, 10, 20, 30}; `afterPause` ∈ {question, auto} (added 2026-12-03, D-050, §3e) — what happens when the countdown ends: the question card (default) or the app opens by itself; `reminderText` = the line on the pause screen (empty = the default line); `opensTodayJson` = per-app opens that day (drives the auto-lengthening ladder 3 → 5 → 10 → 20 → 30, capped); the counts and `pausedTodayMs` = pauses completed that day and the time spent in them; everything dated resets with `shownTodayDate` at midnight. The typed intention is never stored. Kept on the phone only. |
| `panicModeJson` | `String` | **Added 2026-12-02 (D-015, §3g).** default `{ calmSeconds: 60, blockMinutes: 10, lastAt: null }`. |
| `strictBypassDay` | `String?` | **Added 2026-12-05 (human directive D-100, 02_AppFlow §3b dated note).** default `null`. The calendar day (`YYYY-MM-DD`) on which the once-a-day Strict Focus bypass (biometric or Self-Lock PIN) was used; while it equals today a second bypass is refused ("Today's bypass is already used"), a new day clears it. Prototype: `S.meta.strictBypassDay`. |
| `lockphoneJson` | `String?` | **Added 2026-12-05 (human directive D-101, 02_AppFlow §3i).** default `{"on":false,"until":null,"apps":[],"startedAt":null}`. Lock My Phone: `on`, `until` (epoch ms — the lock ends by itself), `apps` (0–3 package names picked before turning it on; never the dialer / contacts / messages / camera, which are never blocked), `startedAt` (epoch ms, for the progress ring). Prototype `S.tools.lockphone`. |
| `lockKeyDay` | `String?` | **Added 2026-12-05 (human directive D-102, 02_AppFlow §3i dated note).** default `null`. The calendar day (`YYYY-MM-DD`) on which the day's **parachute key** was spent to unlock Lock My Phone; while it equals today no key is left (`lockKeyLeft()` is false — the count shows 0, the SLIDE TO EXIT bar is off); it is never carried over — the next day has its own key. Prototype `S.meta.lockKeyDay`. |
| `hubJson` | `String?` | **Added 2026-12-05 (human directive D-105, 02_AppFlow §3-2).** default `null` (= the preset). Focus Hub's card layout: `order` (all twelve card ids — `profiles` · `strict` · `calm` · `lockphone` · `study` · `clock` · `keepmeout` · `honesty` · `safety` · `mindful` · `appblocker` · `quickfix` — the preset order when absent), `main` (the ids that sit in *Focus tools*; every other id of `order` sits in *More focus tools*; preset = `profiles` · `strict` · `calm` · `lockphone`). Written by Customize Focus Hub (drag / move / Reset); normalised on read (`hubLayout()`): an unknown id is dropped, a missing id is appended in the preset order, `main` keeps only known ids. Prototype `S.hub`. |
| `appOpeningPauseJson` | `String` | **Removed 2026-12-03 (D-044) — merged into `honestyReminderJson`; history only.** Added 2026-12-03 (D-042, §3h). default `{ on: false, seconds: 5, text: "", apps: [instagram, facebook, youtube, tiktok, x, reddit], day: null, opens: {}, pauses: 0, pausedMs: 0 }` — `seconds` ∈ {3, 5, 10, 20, 30}; `text` = the reminder line on the pause screen (empty = the default line); `day` = the date the counters belong to (reset lazily at the first read of a new day); `opens` = per-app opens that day (drives the auto-lengthening ladder 3 → 5 → 10 → 20 → 30, capped); `pauses` / `pausedMs` = pauses completed that day and the total time spent in them. Kept on the phone only. |
| `dailyPauseAllowanceMinutes` | `Int` | default `30` |
| `pinHash` | `String?` | Android Keystore-backed hash; null = no PIN set. **Confirmed 2026-11-30: PIN is always exactly 5 digits.** |
| `fingerprintUnlockEnabled` | `Boolean` | **Added 2026-11-30.** default `false`. When true, Android's native BiometricPrompt is offered as an alternative to typing the PIN; Focus Harbor never stores or touches raw biometric data — the OS/Keystore handles it entirely. Preserved as-is across a PIN Recovery/reset (`02_AppFlow.md` §16b). |
| `pinRetryCount` | `Int` | **Resolved 2026-12-01** (was a placeholder). default `0`. Tracks wrong attempts against the approved policy (`02_AppFlow.md` §16a): first 5 wrong → 15s lockout; next 3 (6th–8th) → 15s lockout each; 9th → Recovery shown. Resets on a correct PIN, a successful fingerprint auth, or a successfully-saved Recovery PIN — never on app close/force-stop; a full phone restart zeroes it. |
| `pinLockoutUntil` | `Long?` | **Added 2026-12-01.** epoch millis; null when not locked out. While `now < pinLockoutUntil`, both PIN entry and fingerprint are disabled (lockout applies to both methods). Persists across app close/reopen; a full phone restart clears it (along with `pinRetryCount`). |
| `uninstallProtectionEnabled` | `Boolean` | default `false` |
| `commitmentModeEnabled` | `Boolean` | default `false` |
| `lowRamModeEnabled` | `Boolean` | default `false` |
| `nsfwDetectionMode` | `String` | `blur` / `exit_immediately` / `off` — default `blur`. Per `02_AppFlow.md` §5; exactly these three values, no others. |
| `nsfwScanFrequency` | `String` | `high` / `balanced` / `battery_saver` — default `balanced`. Revised 2026-11-13: independent of `nsfwDetectionMode` and independent of `lowRamModeEnabled`. |
| `clockStyle` | `String` | **Added 2026-11-16.** `digital` / `analog` — default `digital`. Set via long-press on the clock face (`02_AppFlow.md` §12c), remembered across sessions. |
| `nsfwBrowserScanEnabled` | `Boolean` | default `true` — Browser is a scan target on by default, tracked separately since it isn't an installed "app" in `TrackedApp`. |
| `websiteBlockerRedirectUrl` | `String` | **Added 2026-11-15.** default `"https://www.hadithbd.com/"` — where a blocked-website hit redirects to, in-place, instead of exiting the app/browser (`02_AppFlow.md` §6). User-editable to a custom URL. |
| `scrollDelayEnabled` | `Boolean` | **Added 2026-11-13.** default `false` — opt-in, consistent with other Focus Hub features. |
| `scrollDelayThreshold` | `Int` | default `3`, CHECK (`scrollDelayThreshold` BETWEEN 3 AND 10). |
| `scrollDelayMinDurationSeconds` | `Int` | **Added 2026-11-13 (hybrid trigger finalized).** default `15`, CHECK (`scrollDelayMinDurationSeconds` BETWEEN 10 AND 30). The overlay fires only once both this duration AND `scrollDelayThreshold` are satisfied within the same continuous-scroll window (2-second scroll-inactivity gap resets the window — this 2s is a fixed constant, not user-configurable). |

> `tutorialReadJson` (added for D-011) was **removed on 2026-12-02 by human directive D-013** — the Tutorial guide keeps no read-tracking. The five focus-tool rows above were added the same day for D-015; their behaviour is specified in `02_AppFlow.md` §3b–§3g.

> **Naming note (added 2026-11-13)**: the user-facing feature name is **Mindful Scroll** (renamed from "Scroll Delay," since nothing is literally delayed — only a periodic pause overlay fires). The internal field/column names above (`scrollDelayEnabled`, `scrollDelayThreshold`, `scrollDelayMinDurationSeconds`, and `TrackedApp.isScrollDelayTarget` below) intentionally keep their original `scrollDelay*` naming — this is an internal identifier choice only, not a user-facing inconsistency, and does not need to be renamed in code.
| `dashboardCardOrder` | `String` | serialized ordered list of card IDs. **Amended 2026-12-05 (human directive D-095):** for Quick Access this is an ORDER only — the six card ids, all of them always shown (reorder-only; the prototype field is `S.dashboard.qa`, default `schedule, reels, clock, appblocker, calm, tutorial`). |
| `dashboardHiddenCards` | `String` | serialized list of hidden card IDs. **Amended 2026-12-05 (human directive D-095):** no longer written for Quick Access — all six cards are always on Home, so the list is empty; a list stored by an older build is ignored. |
| `dashboardTopCard` | `String` | **Added 2026-12-03 (D-053, §2b/§2g).** `hero` \| `greet` — what Home shows under the header: the Hero Stat Row or the Greeting card (swapped in Dashboard Customization). Default `hero`; an older "hero hidden" setting maps to `greet`. |
| `dashboardGreetingJson` | `String` | **Added 2026-12-03 (D-053, §2b).** `{ line: "", name: "রফিক" }` — the greeting line and the user's name shown by the Greeting card; an empty line means the default by language ("আসসালামু আলাইকুম" / "Assalamu Alaikum"). Kept by the Dashboard reset. The small line above the greeting is not stored — it follows the clock (D-055, v56: Good morning 05–12 · Good afternoon 12–16 · Good evening 16–20 · Good night otherwise; শুভ সকাল / শুভ দুপুর / শুভ সন্ধ্যা / শুভ রাত্রি). Kept on the phone only. **Amended 2026-12-05 (human directive D-095):** the default name is empty — the Greeting card shows the preset **"Guest"** (EN) / **"অতিথি"** (BN) until a name is typed (prototype `guestName()`); a stored "রফিক" (the old fixed default) is cleared once at boot (`S.meta.guestName96`), a typed name is kept. |
| `protectionEnabled` | `Boolean` | reflects current Main Protection state |
| `onboardingCompleted` | `Boolean` | default `false` |
| `batteryOptimizationAcknowledged` | `Boolean` | default `false` — user tapped "I've done this" on the OEM battery/autostart guide (`02_AppFlow.md` §1). This is an acknowledgment flag, not a verified system state — Android exposes no reliable API to confirm the setting was actually changed. |

### 2.2 `TrackedApp`
| Column | Type | Notes |
|---|---|---|
| `packageName` | `String` | PK |
| `displayName` | `String` | |
| `blockMode` | `String` | `none` / `full_block` / `time_limit` / `whitelist` |
| `dailyLimitMinutes` | `Int?` | null unless `blockMode = time_limit` |
| `category` | `String` | `reels_shorts` / `general` / `study_whitelist` / `focus_whitelist` |
| `shortFormSubType` | `String?` | `instagram_reels` / `youtube_shorts` / `facebook_shorts` / `facebook_lite_shorts` / `tiktok_full` / `instagram_stories` / `facebook_stories` / `youtube_comments` *(added 2026-12-05, human directive D-109: YouTube's Comments-off surface — `reels_shorts` category, no 3-strike lock of its own)*, null for general apps. **`tiktok_full` restored 2026-12-01** — briefly removed on 2026-11-16, now back: TikTok is a Reels & Shorts Blocker toggle again (full-app block), not a plain App Blocker target. `facebook_shorts` and `facebook_lite_shorts` are distinct rows (distinct `packageName`: `com.facebook.katana` vs `com.facebook.lite`) sharing the same 3-minute mandatory-block rule. |
| `isNsfwScanTarget` | `Boolean` | **Added 2026-11-13** (`02_AppFlow.md` §5 scope revision). default `false`, except presets (Facebook, Instagram, other Facebook/YouTube-type apps) default `true` on first app-list load. Independent of `blockMode`/`category` — an app can be App-Blocker-whitelisted and still be an NSFW scan target, or vice versa; these are two separate dimensions on the same row. |
| `isScrollDelayTarget` | `Boolean` | **Added 2026-11-13** (`02_AppFlow.md` §3a). default `false`, except presets (Facebook, Instagram, Twitter/X, TikTok, Reddit, LinkedIn, Snapchat) default `true` on first load of this feature's app list. A third independent dimension on the same row, alongside `blockMode`/`category` and `isNsfwScanTarget` — the same app can be targeted by any combination of App Blocker, NSFW scanning, and Mindful Scroll simultaneously. |

### 2.2a `BlockedWebsite` — **gap fix, added 2026-11-15**
Was missing entirely despite `02_AppFlow.md` §6 describing a custom distracting-website list. This table backs that list (adult-site protection stays DNS-driven, per that same section — this table is only for the user's own custom distracting-site entries).

| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `domainOrUrlPattern` | `String` | the site the user added |
| `createdAt` | `Long` | epoch millis |

### 2.3 `Schedule`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `name` | `String` | |
| `type` | `String` | `temporary` / `regular` |
| `startTime` | `String` | `HH:mm` |
| `endTime` | `String` | `HH:mm` |
| `activeDays` | `String` | serialized set of `{S,M,T,W,T,F,S}` indices |
| `focusProfile` | `String?` | `student_focus` / `productivity` / `night_detox` / `custom` / null |
| `isActive` | `Boolean` | default `true` |
| `createdAt` | `Long` | epoch millis |
| `silenceNotifications` | `Boolean` | default `false` — **added 2026-12-04 (human directive D-089):** the profile's Notification Block switch (prototype field `notif`); while such a profile is active, non-whitelisted apps' notifications are suppressed (Notification Control reads it). Rows stored before the change count as `false`. |

### 2.4 `PomodoroSession`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `segmentType` | `String` | `focus` / `short_break` / `long_break` |
| `plannedDurationSeconds` | `Int` | |
| `actualDurationSeconds` | `Int?` | set on completion/early-stop |
| `status` | `String` | `running` / `paused` / `completed` / `stopped_early` |
| `linkedSubjectId` | `Long?` | FK → `Subject.id`, nullable (US-17: tracking, not required) |
| `startedAt` | `Long` | epoch millis |
| `endedAt` | `Long?` | epoch millis |
| `cycleIndex` | `Int` | position within the 4-session long-break cycle |

**Index**: `(startedAt)` for timeline/report queries; `(status)` partial lookup for "currently running" check (app should prevent more than one concurrently running segment, enforced at repository layer).
**D-100 (2026-12-05) note:** a standalone Strict Focus mode (Strict Focus page → Turn on, `02_AppFlow.md` §3b dated note) is **not** a `PomodoroSession` row — it runs as a strict block for its minutes, ends silently and is never logged; only a strict *Study* session is a row like any other focus segment.
**D-101 (2026-12-05) note — the standing rule:** the default dialer, contacts, messages and camera are never blocked by anything: no column ever stores them as a blocked / limited / locked / reminded target (the App Blocker's per-app modes, the profile app lists, `keepMeOutJson`, `safetyModeJson.apps`, `honestyReminderJson.apps`, `lockphoneJson.apps` — the pickers do not offer them) and the block decision lets them through before any rule. The simulated phone lists them as `cat: 'system'`.
**D-102 (2026-12-05) note — the parachute key:** `S.meta.lockKeyDay` (above) is the only new field; the lock screen, the always-on display and the Strict Focus page redesign store nothing (the lock screen's state lives in `lockphoneJson` and `UI.lkTouch` / `UI.lkId` in memory only). `lockphoneJson.apps` keeps its 0–3 meaning (the dialer is shown beside them on the lock screen by itself, never stored).
**D-103 (2026-12-05) note — nothing new is stored:** the strict Study sheet reads its length from the Study timer's focus minutes (already stored with the Study settings) and writes nothing; the lock screen's Wave preset card goes through Wave's existing preset / playing state (`waveLoadPreset` — the preset name, its sounds and volumes, the playing flag), the browse position is `UI.lkPreset` in memory only. No row changes.

### 2.5 `Subject`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `name` | `String` | |
| `colorTag` | `String?` | optional UI color tag |
| `createdAt` | `Long` | epoch millis |
| `archived` | `Boolean` | default `false` |

### 2.6 `StudySession`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `subjectId` | `Long` | FK → `Subject.id` |
| `pomodoroSessionId` | `Long?` | FK → `PomodoroSession.id`, nullable — set when Study Timer is the same engine as Pomodoro |
| `durationSeconds` | `Int` | |
| `startedAt` | `Long` | epoch millis |
| `endedAt` | `Long` | epoch millis |
| `source` | `String` | `pomodoro` / `freeform_timer` / **`manual`** (added 2026-11-16) — manual entries have no `pomodoroSessionId`; UI must always render `source = manual` rows with a visibly distinct "Manual" tag, never merged indistinguishably with timer-sourced rows (`02_AppFlow.md` §9 item 2a) |

**Index**: `(subjectId, startedAt)` for Insights breakdown; `(startedAt)` for the daily reward summary query ("studied Xh Ym today" = sum of `durationSeconds` for `startedAt` within today, across all subjects, per US-21).

### 2.7 `StudyGoal`
| Column | Type | Notes |
|---|---|---|
| `id` | `Int` | PK, singleton-per-day pattern or rolling default |
| `dailyGoalMinutes` | `Int` | |
| `updatedAt` | `Long` | epoch millis |

> **Study-day boundary — decided 2026-11-16**: any "today" computation for `StudyGoal` progress or the daily reward summary must use a day that starts at **4:00 AM device local time**, not midnight — e.g. `effectiveStudyDate = if (localTime < 04:00) yesterday's calendar date else today's calendar date`. This applies only to `StudyGoal`/`StudySession` "today" queries (`02_AppFlow.md` §9) — it does **not** change the day boundary used by `TrackedApp` daily limits, `PauseLog`'s daily allowance, or any other feature, which stay on standard midnight.

### 2.8 `TodoTask`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `subjectId` | `Long?` | FK → `Subject.id`, nullable |
| `title` | `String` | |
| `isCompleted` | `Boolean` | default `false` |
| `createdAt` | `Long` | epoch millis |
| `completedAt` | `Long?` | epoch millis |

### 2.9 `BlockedAttemptLog`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `packageName` | `String` | which app/surface |
| `shortFormSubType` | `String?` | matches `TrackedApp.shortFormSubType` if applicable |
| `attemptNumber` | `Int` | 1, 2, 3 (3 triggers hard-lock per `02_AppFlow.md` §4) |
| `occurredAt` | `Long` | epoch millis |

**Index**: `(occurredAt)` for daily/weekly/monthly Reports aggregation.

### 2.10 `PauseLog` — **extended 2026-12-01** for the shared-pool/Extra-Grant system
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate |
| `durationMinutes` | `Int` | the **originally selected** duration. CHECK (`durationMinutes` BETWEEN 1 AND 180) — custom is capped at 180 minutes, decided 2026-11-13 |
| `actualUsedSeconds` | `Int` | **Added 2026-12-01.** what's actually deducted (`02_AppFlow.md` §8c, usage metering) — can be less than `durationMinutes * 60` if the user returned early |
| `scopeDescription` | `String` | what was paused (e.g., "All Protection", a specific schedule) |
| `sourceAction` | `String` | **Added 2026-12-01.** `app_blocker` / `schedule_blocker` / `reels_shorts` / `focus_session_early_exit` — which of the 4 shared actions this was |
| `drawnFrom` | `String` | **Added 2026-12-01.** `shared_pool` / `extra_grant_1` / `extra_grant_2` |
| `startedAt` | `Long` | epoch millis |
| `endedAt` | `Long?` | **Added 2026-12-01.** null while still active; set once the unlock/bypass ends (naturally or by running out) |

### 2.10a `EmergencyAllowanceState` (singleton, added 2026-12-01)
Real-time remaining state for the shared pool and the two Extra Grants — distinct from `AppPreferences.dailyPauseAllowanceMinutes`, which is just the user's *configured daily default*, not the live remaining amount.

| Column | Type | Notes |
|---|---|---|
| `id` | `Int` | PK, always `1` |
| `remainingSecondsToday` | `Int` | starts each day at `dailyPauseAllowanceMinutes * 60`, decremented by `actualUsedSeconds` across all 4 actions |
| `extraGrant1UsedToday` | `Boolean` | default `false` |
| `extraGrant2UsedToday` | `Boolean` | default `false` |
| `lastResetAt` | `Long` | epoch millis of the last Daily Reset — compared against `AppPreferences.emergencyAllowanceResetTime` (below) to detect when the next reset is due |

Add to `AppPreferences` (§2.1):

| Column | Type | Notes |
|---|---|---|
| `emergencyAllowanceResetTime` | `String` | **Added 2026-12-01.** `HH:mm`, default `"00:00"` (midnight) — user-configurable per `02_AppFlow.md` §8d. Independent of Study Mode's separate 4 AM boundary and of App Blocker's own fixed-midnight daily-usage-limit reset — three distinct "daily reset" concepts in the app, not one shared clock. |

### 2.10a `SoundAsset` — **added 2026-11-16** (not user data — build-time/catalogue data, see note below)
| Column | Type | Notes |
|---|---|---|
| `id` | `String` | stable slug, e.g. `rain-on-a-window` |
| `displayName` | `String` | e.g. "Rain on Window" |
| `category` | `String` | `rain`/`nature`/`animals`/`places`/`transport`/`things`/`urban_city`/`noise_tones` |
| `originalSource` | `String` | e.g. "Moodist" |
| `originalCreator` | `String?` | |
| `sourceUrl` | `String` | |
| `licenseName` | `String` | |
| `attributionRequired` | `Boolean` | |
| `commercialUsePermitted` | `Boolean` | |
| `redistributionPermitted` | `Boolean` | |
| `verificationStatus` | `String` | `pending_verification` / `license_verified` / `approved_for_release` / `rejected` |
| `isNearMatch` | `Boolean` | true for the 5 sounds merged into categories from the original separate near-match list (`02_AppFlow.md` §10d) — internal tracking only, never shown to the end user as a label |

> **This is catalogue/build-time data, not per-user Room data** — it ships as a bundled JSON/resource file (or a read-only seeded table), not something the app writes to at runtime. **Hard rule**: no audio file is bundled into a release build until its row's `verificationStatus = approved_for_release`. The 2 pending bonus candidates (Forest, Tin roof) get rows here too, starting at `pending_verification`, and are not exposed in the library UI until approved.

> **Presets** (the 12 named combinations, `02_AppFlow.md` §10c) are similarly static bundled content — a preset is just a named list of `SoundAsset` ids with default volumes, not a user-data table. Only `SoundMix` (below) is user-created/editable data.

### 2.11 `SoundMix`
| Column | Type | Notes |
|---|---|---|
| `id` | `Long` | PK, autogenerate, **max 3 rows enforced at repository layer, not DB constraint** (allows a clear UI error rather than a silent DB failure) |
| `name` | `String` | |
| `soundLayers` | `String` | serialized list of `{soundId, volume}` |
| `createdAt` | `Long` | epoch millis |

### 2.12a `DeviceAudioPlaylistState` (singleton — added 2026-11-13)
Tracks the user's chosen device-audio source (single file or folder-as-playlist) for Wave.

| Column | Type | Notes |
|---|---|---|
| `id` | `Int` | PK, always `1` |
| `sourceType` | `String` | `single_file` / `folder` |
| `sourceUri` | `String` | persisted SAF URI — either the single file's URI, or the folder tree's URI (`ACTION_OPEN_DOCUMENT_TREE`) |
| `currentFileName` | `String?` | for folder mode: the currently-playing file within the folder, so playback can resume at the right track after an app restart |
| `positionMs` | `Long` | last playback position, resumed on reopen (consistent with `QuranProgress`'s resume pattern) |
| `updatedAt` | `Long` | epoch millis |
| `recentJson` | `String?` | **added 2026-12-05 (human directive D-094):** the My Audio **Recent** lists — `{ files: [{ name, at }], folders: [{ name, at, count }] }`, audios newest first capped at 10, folders capped at 3, deduped by name; names and times only (no URI — the row plays only when the file is in the session; prototype field `S.wave.myRecent`). "Clear recent" sets it to empty lists. |

### 2.12 `QuranProgress` (singleton or per-track row)
| Column | Type | Notes |
|---|---|---|
| `trackId` | `String` | PK (surah/reciter identifier) |
| `positionMs` | `Long` | last playback position |
| `updatedAt` | `Long` | epoch millis |

### 2.13 `NotificationSilenceRule`
**Added 2026-11-13** (Epic L, `01_PRD.md`).

| Column | Type | Notes |
|---|---|---|
| `packageName` | `String` | PK |
| `isSilenced` | `Boolean` | default `false` — manual per-app silence toggle |
| `silenceDuringFocusSession` | `Boolean` | default `true` when `isSilenced=false` but app is non-whitelisted — the effective "silence during Focus Session / Schedule Blocker window" behavior is computed as: `AppPreferences.silenceDuringFocusSessionEnabled AND NOT (packageName is in a TrackedApp whitelist category)`; this column is not a separate per-app override in MVP, kept here only as a placeholder in case a future per-app override is approved — **do not build per-app override UI in MVP**, the global toggle (`AppPreferences.silenceDuringFocusSessionEnabled`) plus the existing whitelist is sufficient per the approved spec. |

Add to `AppPreferences` (§2.1):

| Column | Type | Notes |
|---|---|---|
| `silenceDuringFocusSessionEnabled` | `Boolean` | default `false` |
| `focusHarborNotifSoundFocusSession` | `Boolean` | default `true` |
| `focusHarborNotifVibrateFocusSession` | `Boolean` | default `true` |
| `focusHarborNotifSoundStudyComplete` | `Boolean` | default `true` |
| `focusHarborNotifVibrateStudyComplete` | `Boolean` | default `true` |
| `focusHarborNotifSoundTimerComplete` | `Boolean` | default `true` |
| `focusHarborNotifVibrateTimerComplete` | `Boolean` | default `true` |

### 2.14 Calm Space — **revised 2026-11-16**: mostly still no persistence, with two scoped exceptions
Per `01_PRD.md` Epic K (US-31) and `02_AppFlow.md` §11: **Breathing Exercise, Mindful Pause, and Grounding Exercise** remain fully non-persisted — no table, no row, no count, ever, for those three. Their timer/state live entirely in in-memory/Compose state, discarded on exit. **D-096 (2026-12-05) note:** the Grounding step button's three labels ("Skip this step" → "Next step" → "Done") follow in-memory state only (`UI.groundMark` / `UI.groundStep`; the prototype keeps the previous steps' marks in `UI.groundMarks` for its progress dots) — nothing new is persisted, and a step that was moved on with nothing found is not scored or stored.

**Brain Dump and Worry Time are the sole, deliberate exceptions** (US-31b) — local-only, never cloud-synced:

#### 2.14a `WorryJournalEntry`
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
| `scheduledTime` | `String` | `HH:mm` |
| `durationMinutes` | `Int` | |
| `reminderEnabled` | `Boolean` | default `true` |
| `savedWorryText` | `String?` | the worry saved for this scheduled slot, if any |
| `createdAt` | `Long` | epoch millis |

Both tables are **local-device-only** — no sync, no export beyond an explicit user-initiated action (none specified yet; do not build an auto-export/share feature without asking). Treat this journal content with particular privacy care — no analytics events read or reference its text.

Add to `AppPreferences` (§2.1):

| Column | Type | Notes |
|---|---|---|
| `calmSpaceThoughtLabelingEnabled` | `Boolean` | default `true` |
| `calmSpaceWorryTimeEnabled` | `Boolean` | default `true` — turning this `false` must also disable any pending `WorryTimeSchedule` reminder notification |

### 2.15 `ReportAggregateDaily` *(optional perf optimization, defer unless profiling shows it's needed)*
| Column | Type | Notes |
|---|---|---|
| `date` | `String` | PK, `YYYY-MM-DD` |
| `screenTimeMinutes` | `Int` | |
| `focusMinutes` | `Int` | |
| `studyMinutes` | `Int` | |
| `blockedAttempts` | `Int` | |
| `timeSavedMinutes` | `Int` | |

Populate via a nightly WorkManager job or compute on-the-fly from raw logs for MVP — **defer this table unless performance profiling shows raw-query aggregation is too slow**, consistent with the TRD's "don't over-engineer ahead of need" posture.

## 3. On-Device Security Model (replaces cloud RLS/Auth)

Since there is no multi-user cloud backend:
- **PIN protection** (`AppPreferences.pinHash`) gates: disabling Main Protection, Complete-Off, deleting/editing active Schedules, Commitment Mode changes, Uninstall Protection changes.
- **PIN storage**: hash only, via Android Keystore-backed hashing (never plaintext, never reversible encryption only).
- **Device Admin API**: used for uninstall-protection friction; this is an OS-level mechanism, not a database concern.
- **No row-level access control is needed** — the entire Room database belongs to a single on-device user by definition of the platform (standard Android app sandboxing already isolates this app's data from other apps).
- If a future cloud-sync or multi-device feature is approved, this section must be revisited and a proper auth/RLS model designed then — **do not build speculative auth scaffolding now.**

## 4. Migration Convention
Room schema changes go through Room's standard `Migration` objects, one per version bump, with exported schema JSON committed under `/app/schemas`. Never silently use `fallbackToDestructiveMigration()` in a shipped build — every schema change needs an explicit migration path.
