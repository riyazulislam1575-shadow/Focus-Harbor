Room schema JSON exports (`exportSchema = true`, configured via `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` in `app/build.gradle.kts`).

Note: Because this workspace container does not have Android SDK/Gradle installed, KSP has not executed yet. On the first build in Android Studio, Room KSP will generate `com.focusharbor.data.db.FocusHarborDatabase/1.json` here; commit that generated JSON before any future schema migration (`05_Schema.md` §4).
