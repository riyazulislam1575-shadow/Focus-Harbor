package com.focusharbor.data.repository

import com.focusharbor.data.db.dao.ScheduleDao
import com.focusharbor.data.db.entity.ScheduleEntity
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString

/**
 * Repository owning Focus Profiles (`schedules`, `05_Schema.md` §2.3, `02_AppFlow.md` §7).
 * - Built-ins (`pf-student`, `pf-productivity`, `pf-night`) always appear first, arrive switched off,
 *   retain their canonical names, and cannot be deleted.
 * - Serialises `activeDays` and `apps` via `PrototypeDefaults.json`.
 */
class ScheduleRepository(
    private val dao: ScheduleDao,
    private val ownPackageName: String = "",
    private val hasSeededDefaults: () -> Boolean = { false },
    private val markDefaultsSeeded: () -> Unit = {},
) {
    private val writeMutex = Mutex()
    private val systemPackagesRef = AtomicReference<Set<String>>(emptySet())

    fun observeAll(): Flow<List<ScheduleEntity>> =
        dao.observeAll().map { sortProfiles(it) }

    suspend fun getAll(): List<ScheduleEntity> = sortProfiles(dao.getAll())

    suspend fun getById(id: String): ScheduleEntity? = dao.getById(id)

    fun updateKnownSystemPackages(packages: Set<String>) {
        systemPackagesRef.set(packages.filter { it.isNotBlank() }.toSet())
    }

    suspend fun seedDefaultsIfFirstRun(
        installedPackages: Set<String>,
        browserPackages: Set<String>,
        systemPackages: Set<String>,
        todayDateKey: String = LocalDate.now().toString(),
    ) = writeMutex.withLock {
        if (systemPackages.isNotEmpty()) {
            systemPackagesRef.set(systemPackages.filter { it.isNotBlank() }.toSet())
        }
        if (hasSeededDefaults()) return@withLock

        val knownSystem = systemPackagesRef.get()
        for (spec in PrototypeDefaults.FIXED_FOCUS_PROFILES) {
            val resolvedApps = ProfileTemplates.packagesForTemplate(
                template = spec.template,
                installedPackages = installedPackages,
                browserPackages = browserPackages,
                systemPackages = knownSystem,
                ownPackageName = ownPackageName,
            )
            val encodedApps = encodeApps(resolvedApps, knownSystem, ownPackageName)
            val existing = dao.getById(spec.id)
            if (existing == null) {
                dao.insertIfAbsent(
                    ScheduleEntity(
                        id = spec.id,
                        name = spec.name,
                        fixed = true,
                        type = TYPE_REGULAR,
                        startTime = spec.startTime,
                        endTime = spec.endTime,
                        activeDays = encodeActiveDays(spec.activeDays),
                        date = todayDateKey,
                        template = spec.template,
                        apps = encodedApps,
                        silenceNotifications = false,
                        honesty = false,
                        isActive = false,
                    ),
                )
            } else {
                val decodedExistingApps = decodeApps(existing.apps)
                val isPrototypePlaceholderApps =
                    decodedExistingApps.isNotEmpty() && decodedExistingApps.all { '.' !in it }
                val updated = existing.copy(
                    fixed = true,
                    name = spec.name,
                    apps = if (isPrototypePlaceholderApps) encodedApps else existing.apps,
                )
                if (updated != existing) {
                    dao.upsert(updated)
                }
            }
        }
        markDefaultsSeeded()
    }

    suspend fun upsert(schedule: ScheduleEntity) = writeMutex.withLock {
        val builtIn = BUILTIN_BY_ID[schedule.id]
        val knownSystem = systemPackagesRef.get()
        val sanitizedApps = encodeApps(decodeApps(schedule.apps), knownSystem, ownPackageName)
        val sanitizedDays = encodeActiveDays(decodeActiveDays(schedule.activeDays))
        val sanitizedType = if (schedule.type == TYPE_TEMPORARY) TYPE_TEMPORARY else TYPE_REGULAR
        val normalized = if (builtIn != null) {
            schedule.copy(
                fixed = true,
                name = builtIn.name,
                type = sanitizedType,
                activeDays = sanitizedDays,
                apps = sanitizedApps,
            )
        } else {
            schedule.copy(
                id = schedule.id.ifBlank { newUserProfileId() },
                fixed = false,
                name = schedule.name.trim(),
                type = sanitizedType,
                activeDays = sanitizedDays,
                apps = sanitizedApps,
            )
        }
        dao.upsert(normalized)
    }

    suspend fun setEnabled(id: String, enabled: Boolean) = writeMutex.withLock {
        dao.updateEnabled(id, enabled)
    }

    suspend fun delete(id: String): Boolean = writeMutex.withLock {
        if (id in BUILTIN_IDS) return@withLock false
        val existing = dao.getById(id)
        if (existing?.fixed == true) return@withLock false
        dao.deleteById(id)
        true
    }

    companion object {
        const val ID_STUDENT = "pf-student"
        const val ID_PRODUCTIVITY = "pf-productivity"
        const val ID_NIGHT = "pf-night"

        const val TYPE_REGULAR = "regular"
        const val TYPE_TEMPORARY = "temporary"

        val BUILTIN_IDS: Set<String> = setOf(ID_STUDENT, ID_PRODUCTIVITY, ID_NIGHT)
        private val BUILTIN_ORDER: Map<String, Int> = mapOf(
            ID_STUDENT to 0,
            ID_PRODUCTIVITY to 1,
            ID_NIGHT to 2,
        )
        private val BUILTIN_BY_ID: Map<String, DefaultFocusProfileSpec> =
            PrototypeDefaults.FIXED_FOCUS_PROFILES.associateBy { it.id }

        fun isBuiltInId(id: String): Boolean = id in BUILTIN_IDS

        fun newUserProfileId(): String = "pf-user-${UUID.randomUUID().toString().take(8)}"

        fun sortProfiles(profiles: List<ScheduleEntity>): List<ScheduleEntity> {
            val builtins = BUILTIN_ORDER.keys.mapNotNull { id -> profiles.firstOrNull { it.id == id } }
            val userOwned = profiles.filter { it.id !in BUILTIN_IDS }
            return builtins + userOwned
        }

        fun encodeActiveDays(days: Collection<Int>): String {
            val canonical = days.filter { it in 0..6 }.distinct().sorted()
            return PrototypeDefaults.json.encodeToString(canonical)
        }

        fun decodeActiveDays(raw: String): List<Int> =
            runCatching {
                PrototypeDefaults.json.decodeFromString<List<Int>>(raw)
                    .filter { it in 0..6 }
                    .distinct()
            }.getOrDefault(emptyList())

        fun encodeApps(
            apps: Collection<String>,
            systemPackages: Set<String> = emptySet(),
            ownPackageName: String = "",
        ): String {
            val filtered = apps
                .map { it.trim() }
                .filter { pkg ->
                    pkg.isNotEmpty() &&
                        pkg !in systemPackages &&
                        (ownPackageName.isBlank() || pkg != ownPackageName)
                }
                .distinct()
            return PrototypeDefaults.json.encodeToString(filtered)
        }

        fun decodeApps(raw: String): List<String> =
            runCatching {
                PrototypeDefaults.json.decodeFromString<List<String>>(raw)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            }.getOrDefault(emptyList())
    }
}
