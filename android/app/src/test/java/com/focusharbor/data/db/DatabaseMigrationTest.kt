package com.focusharbor.data.db

import androidx.room.Database
import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseMigrationTest {

    @Test
    fun databaseVersionIsTwoAndRegistersMigration1To2() {
        val dbAnnotation = FocusHarborDatabase::class.java.getAnnotation(Database::class.java)
        requireNotNull(dbAnnotation) { "Missing @Database annotation on FocusHarborDatabase" }
        assertEquals(2, dbAnnotation.version)
        assertTrue(dbAnnotation.exportSchema)

        val migrations = FocusHarborDatabase.MIGRATIONS
        assertTrue(
            "Expected MIGRATION_1_2 (1 -> 2) in FocusHarborDatabase.MIGRATIONS",
            migrations.any { it.startVersion == 1 && it.endVersion == 2 },
        )
    }

    @Test
    fun migration1To2AddsPinUnlockFirstMethodWithPinDefault() {
        val executedSql = mutableListOf<String>()
        val proxyDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    val sql = args?.firstOrNull() as? String
                    if (sql != null) {
                        executedSql += sql
                    }
                    Unit
                }
                "isOpen" -> true
                "inTransaction" -> false
                else -> defaultReturnValue(method.returnType)
            }
        } as SupportSQLiteDatabase

        FocusHarborDatabase.MIGRATION_1_2.migrate(proxyDb)

        assertEquals(1, executedSql.size)
        assertEquals(
            "ALTER TABLE app_preferences ADD COLUMN pinUnlockFirstMethod TEXT NOT NULL DEFAULT 'pin'",
            executedSql.single().trim(),
        )
    }

    private fun defaultReturnValue(returnType: Class<*>): Any? = when (returnType) {
        Boolean::class.javaPrimitiveType -> false
        Int::class.javaPrimitiveType -> 0
        Long::class.javaPrimitiveType -> 0L
        Double::class.javaPrimitiveType -> 0.0
        Float::class.javaPrimitiveType -> 0f
        else -> null
    }
}
