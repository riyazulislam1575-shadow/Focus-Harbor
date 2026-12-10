Room schema JSON exports (`exportSchema = true`, configured via `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` in `app/build.gradle.kts`).

Exported schemas:
- `com.focusharbor.data.db.FocusHarborDatabase/2.json`: Room database version 2 schema snapshot (21 entities; adds `app_preferences.pinUnlockFirstMethod TEXT NOT NULL DEFAULT 'pin'` via explicit `FocusHarborDatabase.MIGRATION_1_2`, keeping existing installs non-destructive and defaulting to `pin`). Note: KSP re-verifies/regenerates this file when `gradle assembleDebug` runs with `room.schemaLocation` enabled.
