package com.focusharbor.data.db

import androidx.room.Database
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File
import java.lang.reflect.Proxy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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

    @Test
    fun exportedSchemaV2JsonExistsAndIncludesPinUnlockFirstMethod() {
        val schemaFile = resolveModuleFile("schemas/com.focusharbor.data.db.FocusHarborDatabase/2.json")
        assertTrue("Expected Room v2 schema export at ${schemaFile.path}", schemaFile.isFile)

        val root = Json.parseToJsonElement(schemaFile.readText(Charsets.UTF_8)).jsonObject
        val database = root.getValue("database").jsonObject
        assertEquals(2, database.getValue("version").jsonPrimitive.int)

        val entities = database.getValue("entities").jsonArray
        val dbAnnotation = FocusHarborDatabase::class.java.getAnnotation(Database::class.java)!!
        assertEquals(dbAnnotation.entities.size, entities.size)

        val appPrefs = entities
            .map { it.jsonObject }
            .firstOrNull { it.getValue("tableName").jsonPrimitive.content == "app_preferences" }
        requireNotNull(appPrefs) { "Missing app_preferences table in Room v2 schema export" }

        val pinFirstField = appPrefs.getValue("fields").jsonArray
            .map { it.jsonObject }
            .firstOrNull { it.getValue("columnName").jsonPrimitive.content == "pinUnlockFirstMethod" }
        requireNotNull(pinFirstField) { "Missing pinUnlockFirstMethod column in Room v2 schema export" }
        assertEquals("TEXT", pinFirstField.getValue("affinity").jsonPrimitive.content)
        assertTrue(pinFirstField.getValue("notNull").jsonPrimitive.boolean)
    }

    private fun resolveModuleFile(relativePath: String): File {
        val direct = File(relativePath)
        if (direct.isFile) return direct
        return File("android/app", relativePath)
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
