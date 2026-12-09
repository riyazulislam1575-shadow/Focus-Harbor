package com.focusharbor.data.repository

import com.focusharbor.data.db.dao.ScheduleDao
import com.focusharbor.data.db.entity.ScheduleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleRepositoryTest {

    @Test
    fun seedsBuiltInsOnceAllSwitchedOffAndRefusesDeletingBuiltIns() = runTest {
        val dao = InMemoryScheduleDao()
        var seeded = false
        val repo = ScheduleRepository(
            dao = dao,
            hasSeededDefaults = { seeded },
            markDefaultsSeeded = { seeded = true },
        )

        val installed = setOf(
            ProfileTemplates.PACKAGE_INSTAGRAM,
            ProfileTemplates.PACKAGE_FACEBOOK,
            ProfileTemplates.PACKAGE_YOUTUBE,
            ProfileTemplates.PACKAGE_WHATSAPP,
            "com.android.dialer",
        )
        val systemPkgs = setOf("com.android.dialer")

        repo.seedDefaultsIfFirstRun(
            installedPackages = installed,
            browserPackages = setOf("com.android.chrome"),
            systemPackages = systemPkgs,
            todayDateKey = "2026-12-09",
        )

        assertTrue(seeded)
        val all = repo.getAll()
        assertEquals(
            listOf(
                ScheduleRepository.ID_STUDENT,
                ScheduleRepository.ID_PRODUCTIVITY,
                ScheduleRepository.ID_NIGHT,
            ),
            all.map { it.id },
        )
        all.forEach { schedule ->
            assertTrue(schedule.fixed)
            assertFalse("Built-in profile ${schedule.id} must arrive off", schedule.isActive)
            assertFalse("com.android.dialer" in ScheduleRepository.decodeApps(schedule.apps))
        }

        val nightApps = ScheduleRepository.decodeApps(
            all.first { it.id == ScheduleRepository.ID_NIGHT }.apps,
        )
        assertTrue("com.android.chrome" in nightApps)
        assertTrue(ProfileTemplates.PACKAGE_WHATSAPP in nightApps)

        // Clearing apps on a built-in must persist across subsequent app starts (seedDefaultsIfFirstRun only seeds once)
        val student = all.first { it.id == ScheduleRepository.ID_STUDENT }
        repo.upsert(student.copy(apps = "[]", name = "Tampered Name"))
        repo.seedDefaultsIfFirstRun(
            installedPackages = installed,
            browserPackages = emptySet(),
            systemPackages = systemPkgs,
            todayDateKey = "2026-12-10",
        )
        val reloadedStudent = repo.getById(ScheduleRepository.ID_STUDENT)!!
        assertEquals("Student Focus", reloadedStudent.name)
        assertTrue(ScheduleRepository.decodeApps(reloadedStudent.apps).isEmpty())

        // Built-in cannot be deleted
        assertFalse(repo.delete(ScheduleRepository.ID_STUDENT))
        assertFalse(repo.delete(ScheduleRepository.ID_PRODUCTIVITY))
        assertFalse(repo.delete(ScheduleRepository.ID_NIGHT))
        assertNotNull(repo.getById(ScheduleRepository.ID_STUDENT))

        // User-created profile sorts after built-ins and can be toggled and deleted
        val custom = ScheduleEntity(
            id = "pf-user-1",
            name = "Exam Prep",
            fixed = false,
            type = ScheduleRepository.TYPE_REGULAR,
            startTime = "14:00",
            endTime = "16:00",
            activeDays = ScheduleRepository.encodeActiveDays(listOf(0, 2, 4)),
            date = null,
            template = ProfileTemplates.TEMPLATE_CUSTOM,
            apps = ScheduleRepository.encodeApps(listOf(ProfileTemplates.PACKAGE_INSTAGRAM, "com.android.dialer"), systemPkgs),
            silenceNotifications = true,
            honesty = true,
            isActive = true,
        )
        repo.upsert(custom)
        val ordered = repo.getAll()
        assertEquals(4, ordered.size)
        assertEquals("pf-user-1", ordered.last().id)
        assertEquals(
            listOf(ProfileTemplates.PACKAGE_INSTAGRAM),
            ScheduleRepository.decodeApps(ordered.last().apps),
        )

        repo.setEnabled("pf-user-1", false)
        assertFalse(repo.getById("pf-user-1")!!.isActive)

        assertTrue(repo.delete("pf-user-1"))
        assertNull(repo.getById("pf-user-1"))
    }

    private class InMemoryScheduleDao : ScheduleDao {
        private val items = linkedMapOf<String, ScheduleEntity>()
        private val flow = MutableStateFlow<List<ScheduleEntity>>(emptyList())

        override fun observeAll(): Flow<List<ScheduleEntity>> = flow
        override suspend fun getAll(): List<ScheduleEntity> = items.values.toList()
        override suspend fun getById(id: String): ScheduleEntity? = items[id]

        override suspend fun upsert(entity: ScheduleEntity) {
            items[entity.id] = entity
            flow.value = items.values.toList()
        }

        override suspend fun insertIfAbsent(entity: ScheduleEntity): Long {
            if (items.containsKey(entity.id)) return -1L
            items[entity.id] = entity
            flow.value = items.values.toList()
            return 1L
        }

        override suspend fun updateEnabled(id: String, enabled: Boolean) {
            val cur = items[id] ?: return
            items[id] = cur.copy(isActive = enabled)
            flow.value = items.values.toList()
        }

        override suspend fun deleteById(id: String) {
            if (items.remove(id) != null) {
                flow.value = items.values.toList()
            }
        }

        override suspend fun enforceFixedMetadata(id: String, name: String) {
            val cur = items[id] ?: return
            items[id] = cur.copy(fixed = true, name = name)
            flow.value = items.values.toList()
        }
    }
}
