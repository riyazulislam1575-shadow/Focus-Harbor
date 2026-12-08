package com.focusharbor.data.repository

import com.focusharbor.data.db.dao.TrackedAppDao
import com.focusharbor.data.db.entity.TrackedAppEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppBlockRulesRepositoryTest {

    @Test
    fun setAppRuleReplacesPreviousModeNeverBothAndDeletesOnNone() = runTest {
        val dao = FakeTrackedAppDao()
        val repo = AppBlockRulesRepository(
            dao = dao,
            ownPackageName = "com.focusharbor",
        )

        // Full block
        assertTrue(
            repo.setAppRule(
                packageName = "com.instagram.android",
                displayName = "Instagram",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
            ),
        )
        val afterFull = repo.getRule("com.instagram.android")!!
        assertEquals(AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK, afterFull.blockMode)
        assertNull(afterFull.dailyLimitMinutes)

        // Switch same package to time_limit -> replaces full_block
        assertTrue(
            repo.setAppRule(
                packageName = "com.instagram.android",
                displayName = "Instagram",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT,
                dailyLimitMinutes = 45,
            ),
        )
        val afterLimit = repo.getRule("com.instagram.android")!!
        assertEquals(AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT, afterLimit.blockMode)
        assertEquals(45, afterLimit.dailyLimitMinutes)
        assertEquals(1, repo.getAllRules().size)

        // Switch same package to whitelist -> replaces time_limit and clears dailyLimitMinutes
        assertTrue(
            repo.setAppRule(
                packageName = "com.instagram.android",
                displayName = "Instagram",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_WHITELIST,
            ),
        )
        val afterWhitelist = repo.getRule("com.instagram.android")!!
        assertEquals(AppBlockRulesRepository.BLOCK_MODE_WHITELIST, afterWhitelist.blockMode)
        assertNull(afterWhitelist.dailyLimitMinutes)

        // Setting none deletes the row completely
        assertTrue(
            repo.setAppRule(
                packageName = "com.instagram.android",
                displayName = "Instagram",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_NONE,
            ),
        )
        assertNull(repo.getRule("com.instagram.android"))
        assertTrue(repo.getAllRules().isEmpty())
    }

    @Test
    fun systemAppsSelfAndTikTokRejectAnyRule() = runTest {
        val dao = FakeTrackedAppDao()
        val repo = AppBlockRulesRepository(
            dao = dao,
            ownPackageName = "com.focusharbor",
        )

        repo.syncSystemApps(
            listOf(
                SystemAppIdentity("phone", "com.android.dialer", "Phone", "PH"),
                SystemAppIdentity("contacts", "com.android.contacts", "Contacts", "CT"),
                SystemAppIdentity("messages", "com.google.android.apps.messaging", "Messages", "MS"),
                SystemAppIdentity("camera", "com.android.camera2", "Camera", "CM"),
            ),
        )

        assertFalse(
            repo.setAppRule(
                packageName = "com.android.dialer",
                displayName = "Phone",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
            ),
        )
        assertFalse(
            repo.setAppRule(
                packageName = "com.android.camera2",
                displayName = "Camera",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_WHITELIST,
            ),
        )
        val dialer = repo.getRule("com.android.dialer")!!
        assertEquals(AppBlockRulesRepository.CATEGORY_SYSTEM, dialer.category)
        assertEquals(AppBlockRulesRepository.BLOCK_MODE_NONE, dialer.blockMode)

        assertFalse(
            repo.setAppRule(
                packageName = "com.focusharbor",
                displayName = "Focus Harbor",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
            ),
        )
        assertFalse(
            repo.setAppRule(
                packageName = "com.zhiliaoapp.musically",
                displayName = "TikTok",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
            ),
        )
        assertNull(repo.getRule("com.zhiliaoapp.musically"))
    }

    @Test
    fun defaultWhitelistSeedsGmailAndNotionOnceWhenInstalledAndRespectsRemoval() = runTest {
        val dao = FakeTrackedAppDao()
        var seeded = false
        val repo = AppBlockRulesRepository(
            dao = dao,
            ownPackageName = "com.focusharbor",
            hasSeededDefaultWhitelist = { seeded },
            markDefaultWhitelistSeeded = { seeded = true },
        )

        val installedLabels = mapOf(
            "com.google.android.gm" to "Gmail",
            "notion.id" to "Notion",
            "com.instagram.android" to "Instagram",
        )

        repo.seedDefaultWhitelistIfInstalled(installedLabels)

        assertTrue(seeded)
        assertEquals(
            AppBlockRulesRepository.BLOCK_MODE_WHITELIST,
            repo.getRule("com.google.android.gm")?.blockMode,
        )
        assertEquals(
            AppBlockRulesRepository.BLOCK_MODE_WHITELIST,
            repo.getRule("notion.id")?.blockMode,
        )
        assertNull(repo.getRule("com.instagram.android"))

        // User removes Gmail from whitelist -> later launches must NOT re-seed Gmail
        assertTrue(
            repo.setAppRule(
                packageName = "com.google.android.gm",
                displayName = "Gmail",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_NONE,
            ),
        )
        repo.seedDefaultWhitelistIfInstalled(installedLabels)
        assertNull(repo.getRule("com.google.android.gm"))
    }

    @Test
    fun timeLimitClampsDailyLimitBetweenMinAndMax() = runTest {
        val dao = FakeTrackedAppDao()
        val repo = AppBlockRulesRepository(dao = dao, ownPackageName = "com.focusharbor")

        assertTrue(
            repo.setAppRule(
                packageName = "com.example.low",
                displayName = "Low",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT,
                dailyLimitMinutes = 1,
            ),
        )
        assertEquals(AppBlockRulesRepository.MIN_LIMIT_MINUTES, repo.getRule("com.example.low")?.dailyLimitMinutes)

        assertTrue(
            repo.setAppRule(
                packageName = "com.example.high",
                displayName = "High",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT,
                dailyLimitMinutes = 900,
            ),
        )
        assertEquals(AppBlockRulesRepository.MAX_LIMIT_MINUTES, repo.getRule("com.example.high")?.dailyLimitMinutes)
    }

    private class FakeTrackedAppDao : TrackedAppDao {
        private val rows = MutableStateFlow<LinkedHashMap<String, TrackedAppEntity>>(linkedMapOf())

        override fun observeAll(): Flow<List<TrackedAppEntity>> = rows.map { it.values.toList() }

        override suspend fun getAll(): List<TrackedAppEntity> = rows.value.values.toList()

        override suspend fun getByPackage(packageName: String): TrackedAppEntity? = rows.value[packageName]

        override suspend fun upsert(entity: TrackedAppEntity) {
            val next = LinkedHashMap(rows.value)
            next[entity.packageName] = entity
            rows.value = next
        }

        override suspend fun insertIfAbsent(entity: TrackedAppEntity): Long {
            if (entity.packageName in rows.value) return -1L
            upsert(entity)
            return 1L
        }

        override suspend fun deleteByPackage(packageName: String) {
            if (packageName !in rows.value) return
            val next = LinkedHashMap(rows.value)
            next.remove(packageName)
            rows.value = next
        }
    }
}
