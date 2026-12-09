package com.focusharbor.data.repository

import com.focusharbor.data.db.dao.BlockedWebsiteDao
import com.focusharbor.data.db.entity.BlockedWebsiteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockedWebsiteRepositoryTest {

    @Test
    fun seedsDefaultsOnceAndRespectsUserRemoval() = runTest {
        val dao = FakeBlockedWebsiteDao()
        var seeded = false
        var now = 1_000L
        val repo = BlockedWebsiteRepository(
            dao = dao,
            hasSeededDefaults = { seeded },
            markDefaultsSeeded = { seeded = true },
            clockMillis = { now++ },
        )

        repo.seedDefaultsIfFirstRun()
        assertTrue(seeded)
        assertEquals(listOf("reddit.com", "twitter.com"), repo.getAll().map { it.domainOrUrlPattern })

        // Remove twitter.com -> re-running seedDefaultsIfFirstRun must not re-add it
        val twitterId = repo.getAll().first { it.domainOrUrlPattern == "twitter.com" }.id
        repo.remove(twitterId)
        assertEquals(listOf("reddit.com"), repo.getAll().map { it.domainOrUrlPattern })

        repo.seedDefaultsIfFirstRun()
        assertEquals(listOf("reddit.com"), repo.getAll().map { it.domainOrUrlPattern })
    }

    @Test
    fun normalizesDomainsAndRejectsInvalidInput() = runTest {
        val dao = FakeBlockedWebsiteDao()
        val repo = BlockedWebsiteRepository(dao = dao, clockMillis = { 5_000L })

        val added = repo.add("  HTTPS://News.YCombinator.COM/item?id=1  ")
        assertTrue(added is AddWebsiteResult.Added)
        val entry = (added as AddWebsiteResult.Added).entity
        assertEquals("news.ycombinator.com", entry.domainOrUrlPattern)

        // Adding the same domain again returns alreadyPresent without creating a duplicate row
        val duplicate = repo.add("http://news.ycombinator.com/front")
        assertTrue(duplicate is AddWebsiteResult.Added)
        assertTrue((duplicate as AddWebsiteResult.Added).alreadyPresent)
        assertEquals(1, repo.getAll().size)

        // Invalid inputs
        val invalidInputs = listOf("", "   ", "reddit", "not a domain", "https://", "-bad.com", "bad..com")
        for (input in invalidInputs) {
            val result = repo.add(input)
            assertTrue("Expected invalid for '$input'", result is AddWebsiteResult.Invalid)
            assertEquals(
                BlockedWebsiteRepository.INVALID_DOMAIN_ERROR,
                (result as AddWebsiteResult.Invalid).message,
            )
        }
    }

    private class FakeBlockedWebsiteDao : BlockedWebsiteDao {
        private val rows = MutableStateFlow<List<BlockedWebsiteEntity>>(emptyList())
        private var nextId = 1L

        override fun observeAll(): Flow<List<BlockedWebsiteEntity>> =
            rows.map { list -> list.sortedWith(compareBy({ it.createdAt }, { it.id })) }

        override suspend fun getAll(): List<BlockedWebsiteEntity> =
            rows.value.sortedWith(compareBy({ it.createdAt }, { it.id }))

        override suspend fun getByDomain(domain: String): BlockedWebsiteEntity? =
            rows.value.firstOrNull { it.domainOrUrlPattern == domain }

        override suspend fun count(): Int = rows.value.size

        override suspend fun insert(entity: BlockedWebsiteEntity): Long {
            if (rows.value.any { it.domainOrUrlPattern == entity.domainOrUrlPattern }) return -1L
            val id = nextId++
            rows.value = rows.value + entity.copy(id = id)
            return id
        }

        override suspend fun deleteById(id: Long) {
            rows.value = rows.value.filterNot { it.id == id }
        }
    }
}
