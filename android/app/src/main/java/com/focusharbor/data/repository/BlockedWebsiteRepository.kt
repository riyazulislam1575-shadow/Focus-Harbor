package com.focusharbor.data.repository

import com.focusharbor.data.db.dao.BlockedWebsiteDao
import com.focusharbor.data.db.entity.BlockedWebsiteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface AddWebsiteResult {
    data class Added(
        val entity: BlockedWebsiteEntity,
        val alreadyPresent: Boolean = false,
    ) : AddWebsiteResult

    data class Invalid(
        val message: String,
    ) : AddWebsiteResult
}

/**
 * Repository managing the custom distracting-website blocklist (`blocked_websites`, `05_Schema.md` §2.2a).
 * Seeds `reddit.com` and `twitter.com` once on first run; normalises domains like the prototype.
 */
class BlockedWebsiteRepository(
    private val dao: BlockedWebsiteDao,
    private val hasSeededDefaults: () -> Boolean = { false },
    private val markDefaultsSeeded: () -> Unit = {},
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
) {
    private val writeMutex = Mutex()

    fun observeAll(): Flow<List<BlockedWebsiteEntity>> = dao.observeAll()

    suspend fun getAll(): List<BlockedWebsiteEntity> = dao.getAll()

    suspend fun seedDefaultsIfFirstRun() = writeMutex.withLock {
        if (hasSeededDefaults()) return@withLock
        if (dao.count() == 0) {
            val now = clockMillis()
            PrototypeDefaults.DEFAULT_BLOCKED_WEBSITES.forEachIndexed { index, domain ->
                val normalized = normalizeDomain(domain)
                if (isValidDomain(normalized)) {
                    dao.insert(
                        BlockedWebsiteEntity(
                            domainOrUrlPattern = normalized,
                            createdAt = now + index,
                        ),
                    )
                }
            }
        }
        markDefaultsSeeded()
    }

    suspend fun add(domain: String): AddWebsiteResult = writeMutex.withLock {
        val normalized = normalizeDomain(domain)
        if (!isValidDomain(normalized)) {
            return@withLock AddWebsiteResult.Invalid(INVALID_DOMAIN_ERROR)
        }
        val existing = dao.getByDomain(normalized)
        if (existing != null) {
            return@withLock AddWebsiteResult.Added(existing, alreadyPresent = true)
        }
        val entry = BlockedWebsiteEntity(
            domainOrUrlPattern = normalized,
            createdAt = clockMillis(),
        )
        val insertedId = dao.insert(entry)
        val saved = dao.getByDomain(normalized) ?: entry.copy(id = insertedId.coerceAtLeast(0L))
        AddWebsiteResult.Added(saved, alreadyPresent = false)
    }

    suspend fun remove(id: Long) = writeMutex.withLock {
        dao.deleteById(id)
    }

    companion object {
        const val INVALID_DOMAIN_ERROR = "Enter a domain like example.com"

        private val SCHEME_PREFIX_REGEX = Regex("^https?://")
        private val TRAILING_PATH_REGEX = Regex("/.*$")
        private val VALID_DOMAIN_REGEX = Regex("^[a-z0-9.-]+\\.[a-z]{2,}$")

        fun normalizeDomain(raw: String): String =
            raw.trim()
                .lowercase()
                .replace(SCHEME_PREFIX_REGEX, "")
                .replace(TRAILING_PATH_REGEX, "")

        fun isValidDomain(normalized: String): Boolean =
            normalized.isNotEmpty() &&
                VALID_DOMAIN_REGEX.matches(normalized) &&
                !normalized.startsWith('.') &&
                !normalized.startsWith('-') &&
                !normalized.contains("..")
    }
}
