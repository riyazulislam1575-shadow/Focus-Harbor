Room schema JSON exports (`exportSchema = true`, configured via `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` in `app/build.gradle.kts`).

Note: Because this workspace container does not have Android SDK/Gradle installed, KSP has not executed yet. On the first build in Android Studio/CI, Room KSP will generate `com.focusharbor.data.db.FocusHarborDatabase/2.json` here (database version 2 adds `app_preferences.pinUnlockFirstMethod TEXT NOT NULL DEFAULT 'pin'` via explicit `FocusHarborDatabase.MIGRATION_1_2`; commit generated schema JSON snapshots when running with KSP enabled per `05_Schema.md` §4).

