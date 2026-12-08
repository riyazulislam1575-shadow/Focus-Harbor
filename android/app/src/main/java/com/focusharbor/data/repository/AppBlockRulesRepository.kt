package com.focusharbor.data.repository

import com.focusharbor.data.db.dao.TrackedAppDao
import com.focusharbor.data.db.entity.TrackedAppEntity
import com.focusharbor.service.accessibility.AccessibilitySurfaceDetector
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class SystemAppIdentity(
    val slot: String,
    val packageName: String?,
    val displayName: String,
    val fallbackAbbr: String,
)

/**
 * Repository owning per-app rules in `tracked_apps` (`05_Schema.md` §2.2, `02_AppFlow.md` §6):
 * - Valid `blockMode` values: `none`, `full_block`, `time_limit`, `whitelist`.
 * - Exactly one rule row per package: setting `whitelist` or any rule replaces any previous mode,
 *   and setting `none` deletes the row.
 * - System apps (`category = "system"`) can never receive a blocking, limit, or whitelist rule.
 * - Default whitelist seeds Gmail and Notion once when installed on first initialization.
 */
class AppBlockRulesRepository(
    private val dao: TrackedAppDao,
    private val ownPackageName: String = "",
    private val hasSeededDefaultWhitelist: () -> Boolean = { false },
    private val markDefaultWhitelistSeeded: () -> Unit = {},
) {
    private val writeMutex = Mutex()
    private val systemPackagesRef = AtomicReference<Set<String>>(emptySet())

    val trackedAppsFlow: Flow<List<TrackedAppEntity>> = dao.observeAll()

    fun updateKnownSystemPackages(packages: Set<String>) {
        systemPackagesRef.set(packages.filter { it.isNotBlank() }.toSet())
    }

    fun systemPackagesSnapshot(): Set<String> = systemPackagesRef.get()

    suspend fun getAllRules(): List<TrackedAppEntity> = dao.getAll()

    suspend fun getRule(packageName: String): TrackedAppEntity? = dao.getByPackage(packageName)

    /**
     * Marks resolved device system apps (Phone, Contacts, Messages, Camera) with `category = "system"`
     * and guarantees they stay `blockMode = "none"` with no daily limit.
     */
    suspend fun syncSystemApps(systemApps: List<SystemAppIdentity>) = writeMutex.withLock {
        val resolvedPackages = systemApps.mapNotNull { it.packageName?.takeIf(String::isNotBlank) }.toSet()
        systemPackagesRef.set(resolvedPackages)
        for (item in systemApps) {
            val pkg = item.packageName?.takeIf { it.isNotBlank() } ?: continue
            val existing = dao.getByPackage(pkg)
            if (existing == null || existing.category != CATEGORY_SYSTEM || existing.blockMode != BLOCK_MODE_NONE || existing.dailyLimitMinutes != null) {
                dao.upsert(
                    TrackedAppEntity(
                        packageName = pkg,
                        displayName = item.displayName,
                        blockMode = BLOCK_MODE_NONE,
                        dailyLimitMinutes = null,
                        category = CATEGORY_SYSTEM,
                        shortFormSubType = existing?.shortFormSubType,
                        isNsfwScanTarget = false,
                        isScrollDelayTarget = false,
                    ),
                )
            }
        }
    }

    /**
     * Seeds default whitelist (`gmail`, `notion` per `05_Schema.md` §2.2) at most once when installed.
     * Never overrides an existing rule or re-adds an app the user explicitly removed afterward.
     */
    suspend fun seedDefaultWhitelistIfInstalled(
        installedAppLabels: Map<String, String>,
    ) = writeMutex.withLock {
        if (hasSeededDefaultWhitelist()) return@withLock
        for ((pkg, defaultName) in DEFAULT_WHITELIST_PACKAGES) {
            if (pkg in installedAppLabels && pkg !in systemPackagesRef.get()) {
                val existing = dao.getByPackage(pkg)
                if (existing == null) {
                    dao.insertIfAbsent(
                        TrackedAppEntity(
                            packageName = pkg,
                            displayName = installedAppLabels[pkg]?.takeIf { it.isNotBlank() } ?: defaultName,
                            blockMode = BLOCK_MODE_WHITELIST,
                            dailyLimitMinutes = null,
                            category = CATEGORY_STUDY_WHITELIST,
                        ),
                    )
                }
            }
        }
        markDefaultWhitelistSeeded()
    }

    /**
     * Sets or clears a rule for [packageName].
     * Returns `true` if applied, or `false` if rejected (e.g. system app, TikTok, Focus Harbor itself,
     * or unrecognized mode).
     */
    suspend fun setAppRule(
        packageName: String,
        displayName: String,
        blockMode: String,
        dailyLimitMinutes: Int? = null,
    ): Boolean = writeMutex.withLock {
        if (packageName.isBlank()) return@withLock false
        if (ownPackageName.isNotBlank() && packageName == ownPackageName) return@withLock false
        if (packageName in AccessibilitySurfaceDetector.TIKTOK_PACKAGES) return@withLock false
        if (packageName in systemPackagesRef.get()) return@withLock false

        val existing = dao.getByPackage(packageName)
        if (existing?.category == CATEGORY_SYSTEM) return@withLock false

        if (blockMode == BLOCK_MODE_NONE) {
            dao.deleteByPackage(packageName)
            return@withLock true
        }

        if (blockMode !in VALID_RULE_MODES) return@withLock false

        val normalizedLimit = if (blockMode == BLOCK_MODE_TIME_LIMIT) {
            (dailyLimitMinutes ?: DEFAULT_LIMIT_MINUTES).coerceIn(MIN_LIMIT_MINUTES, MAX_LIMIT_MINUTES)
        } else {
            null
        }

        val resolvedCategory = when {
            blockMode == BLOCK_MODE_WHITELIST && packageName in DEFAULT_WHITELIST_PACKAGES -> CATEGORY_STUDY_WHITELIST
            existing?.category != null && existing.category != CATEGORY_SYSTEM && blockMode == BLOCK_MODE_WHITELIST -> existing.category
            else -> CATEGORY_GENERAL
        }

        dao.upsert(
            TrackedAppEntity(
                packageName = packageName,
                displayName = displayName.ifBlank { existing?.displayName ?: packageName },
                blockMode = blockMode,
                dailyLimitMinutes = normalizedLimit,
                category = resolvedCategory,
                shortFormSubType = existing?.shortFormSubType,
                isNsfwScanTarget = existing?.isNsfwScanTarget ?: false,
                isScrollDelayTarget = existing?.isScrollDelayTarget ?: false,
            ),
        )
        true
    }

    companion object {
        const val BLOCK_MODE_NONE = "none"
        const val BLOCK_MODE_FULL_BLOCK = "full_block"
        const val BLOCK_MODE_TIME_LIMIT = "time_limit"
        const val BLOCK_MODE_WHITELIST = "whitelist"

        const val CATEGORY_GENERAL = "general"
        const val CATEGORY_SYSTEM = "system"
        const val CATEGORY_STUDY_WHITELIST = "study_whitelist"

        const val MIN_LIMIT_MINUTES = 5
        const val MAX_LIMIT_MINUTES = 600
        const val DEFAULT_LIMIT_MINUTES = 30

        val DEFAULT_WHITELIST_PACKAGES: Map<String, String> = linkedMapOf(
            "com.google.android.gm" to "Gmail",
            "notion.id" to "Notion",
        )

        private val VALID_RULE_MODES = setOf(
            BLOCK_MODE_FULL_BLOCK,
            BLOCK_MODE_TIME_LIMIT,
            BLOCK_MODE_WHITELIST,
        )
    }
}
