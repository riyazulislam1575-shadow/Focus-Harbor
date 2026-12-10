package com.focusharbor.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PauseAllowanceMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FocusHarborDatabase::class.java,
        emptyList(),
    )

    @Test
    @Throws(IOException::class)
    fun migration2To3PreservesAllowanceDataAndAddsClockColumns() {
        val databaseName = "allowance-migration-2-3"
        helper.createDatabase(databaseName, 2).apply {
            execSQL(
                """INSERT INTO pause_logs
                    (id, durationMinutes, actualUsedSeconds, scopeDescription, sourceAction, drawnFrom, startedAt, endedAt)
                    VALUES (41, 10, 120, 'Instagram', 'app_blocker', 'shared_pool', 1764554400000, NULL)""".trimIndent(),
            )
            execSQL(
                """INSERT INTO emergency_allowance_state
                    (id, remainingSecondsToday, extraGrant1UsedToday, extraGrant2UsedToday, lastResetAt)
                    VALUES (1, 777, 1, 0, 1764547200000)""".trimIndent(),
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            3,
            true,
            FocusHarborDatabase.MIGRATION_2_3,
        )
        try {
            migrated.query(
                "SELECT durationMinutes, actualUsedSeconds, startedElapsedRealtimeMs, startedBootCount, targetPackageName FROM pause_logs WHERE id = 41",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(10, cursor.getInt(0))
                assertEquals(120, cursor.getInt(1))
                assertEquals(0L, cursor.getLong(2))
                assertEquals(-1, cursor.getInt(3))
                assertTrue(cursor.isNull(4))
            }
            migrated.query(
                "SELECT remainingSecondsToday, extraGrant1UsedToday, extraGrant2UsedToday, lastMeteredRemainderMs, resetTimeSnapshot FROM emergency_allowance_state WHERE id = 1",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(777, cursor.getInt(0))
                assertEquals(1, cursor.getInt(1))
                assertEquals(0, cursor.getInt(2))
                assertEquals(0, cursor.getInt(3))
                assertEquals("00:00", cursor.getString(4))
            }
            migrated.query(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'index_pause_logs_startedAt'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
            }
            migrated.query("PRAGMA integrity_check").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("ok", cursor.getString(0))
            }
            assertFalse(migrated.inTransaction())
        } finally {
            migrated.close()
        }
    }
}
