# Focus Harbor

**Protect your mind. Reclaim your time. Build your focus.**

Focus Harbor is a native Android focus and digital-wellbeing app in English and Bengali, built around five tabs: Home, Focus, Study, Wave and Settings. Its feature set: blocking of short-form video (Reels and Shorts), apps and websites through the Accessibility service; Focus Profiles and focus tools; screen-time measurement; Study Mode with Pomodoro; Wave with ambient sound mixes and Quran audio. The table below shows what is built already. The app is local-first: no account, no cloud, nothing of the user leaves the phone.

> **Status: in development, not released.** The app is built in four phases from a written specification and an approved browser prototype. Phase 1 (project, data layer, first-time setup, Main Protection, boot splash) is implemented and tested on a real device; Phases 2 to 4 follow from the build plan in the package. The APKs produced by CI are debug builds for testing only.

## What the app does

| Area | Content | Phase |
|---|---|---|
| Setup and Main Protection | 7-step first-time setup (Private DNS, Display over apps, Accessibility, battery exemption, verification, enable). Protection turns itself off when Private DNS is changed or a permission is revoked, and says why. | 1 (done) |
| Blocking | Reels and Shorts blocking, App Blocker (full block, daily limit, whitelist), Website Blocker, Focus Profiles (time windows), Strict Focus, Keep Me Out, Safety Mode, Lock My Phone, Mindful Scroll, Pause and Emergency Allowance, Self-Lock PIN with lockout and recovery, Quick Settings tiles. | 2 |
| Focus, Study, Wave | Focus Hub, Pomodoro with rewards, Home dashboard, Wave (13 presets, 60 ambient sounds, mixer, Quran audio with offline downloads, My Audio), Tutorial and Guide, Clock, Timer, Stopwatch, Calm Space. | 3 |
| Reports, Settings, safety | Productivity Overview (daily, weekly, monthly), Settings (appearance, language, protection, notifications, data and storage), Protection Health, adult-content detection with an on-device model, Low RAM mode, full English and Bengali localisation. | 4 |

## Tech stack

- Kotlin, Jetpack Compose (Material 3), MVVM, coroutines and Flow
- Room (local database, 21 tables) and DataStore (preferences)
- AccessibilityService for blocking enforcement; WorkManager for scheduled work (daily resets, scheduled blocking windows); Media3 / ExoPlayer for audio
- Android Private DNS (AdGuard Family DNS) for DNS protection; the app only verifies and monitors it
- minSdk 34 (Android 14), compileSdk and targetSdk 36, JDK 17, Gradle 8.13, Android Gradle Plugin 8.10.1, Kotlin 2.1.21
- English and Bengali string resources (`values/` and `values-bn/`)

## Repository layout

| Path | What it is |
|---|---|
| `android/` | The Android Studio project (module `app`, package `com.focusharbor`). |
| `android/app/debug.keystore` | The debug signing key committed so that every CI build can be installed over the previous one. Debug only; never used for release builds. |
| `focus-harbor-build-package.zip` | The hand-off package: product requirements, app flow, UI spec, technical design, database schema, build plan, bug log, decision log, privacy policy and asset list, plus the approved browser prototype, the complete EN and BN string tables, sound source list, icons and photos. Start with `00_START_HERE.md` after extracting. |
| `pkg-new/` | The builder's working copy of the package with the plan's task boxes ticked as work is accepted. |
| `.github/workflows/android-build.yml` | CI workflow "Android compile check": compiles the app, runs the unit tests and uploads the debug APK and the build log. |
| `server.mjs`, `package.json`, `metadata.json` | A small Node preview server for the browser prototype. Not part of the app. |
| `focus-harbor-build-package/`, `fh-package.zip`, `focus-harbor-build-package old*.zip` | Older copies of the package kept for history. The current one is `focus-harbor-build-package.zip`. |
| `LICENSE` | MIT License. |

## Building

**Requirements:** Android Studio Narwhal (2025.1.1) or newer with an Android SDK platform 36, or JDK 17 plus the SDK for command-line builds.

**Option 1, Android Studio:** clone the repository, open the `android/` folder, let Gradle sync, then choose *Run* or *Make Project*.

**Option 2, GitHub Actions:** open the *Actions* tab, choose **Android compile check**, click *Run workflow*. When the run is green, download the `app-debug-apk` artifact, unzip it and install `app-debug.apk` on the phone.

**Installing a debug APK on Android 13 or newer:** an APK installed from a file is blocked from Display over other apps and Accessibility until you allow it once: Settings > Apps > Focus Harbor > ⋮ > *Allow restricted settings*. Apps installed from the Play Store are not affected.

**Tested on:** Honor 400 Lite (MagicOS). On phones with aggressive background management the Accessibility service can be stopped by the system; the app then turns Protection off by itself and shows a Fix now banner.

## Permissions

The app asks only for what its features need: Accessibility service, Display over other apps, Usage access, Notification access, Device admin, Notifications, Ignore battery optimisations, and file access for the user's own audio files through the system file picker. Private DNS is a device setting that the app verifies. It never uses the camera, microphone, location, contacts, calls or messages.

## Privacy

Everything stays on the phone. The only network use is the Private DNS lookups needed by adult-site blocking and the Quran audio stream the user presses play on. The full policy is in the package (`docs/09_PrivacyPolicy.md`).

## Documentation

All documents are inside `focus-harbor-build-package.zip` under `docs/`: `01_PRD.md`, `02_AppFlow.md`, `03_UI_Spec.md`, `04_TRD.md`, `05_Schema.md`, `06_Plan.md`, `07_BugFixes.md`, `08_DecisionLog.md`, `09_PrivacyPolicy.md`, `10_Assets.md`. The approved prototype is `prototype/index.html` in the same package; it runs in a browser and synthesises all sounds, no audio files are shipped.

## License

MIT License, Copyright (c) 2026 riyazulislam1575-shadow. The ambient sound recordings listed in the package (`reference/sound-sources.md`) come from third-party libraries with their own licences and are not part of this repository.
