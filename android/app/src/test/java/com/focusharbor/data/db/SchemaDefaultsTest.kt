package com.focusharbor.data.db

import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.db.entity.EmergencyAllowanceStateEntity
import com.focusharbor.data.db.entity.QuranOfflineAudioEntity
import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.db.entity.SoundAssetEntity
import com.focusharbor.data.db.entity.StudyGoalEntity
import com.focusharbor.data.db.entity.WorryTimeScheduleEntity
import com.focusharbor.data.repository.PrototypeDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchemaDefaultsTest {
    @Test
    fun appPreferencesDefaultsMatchPrototypeAndSchema() {
        val prefs = AppPreferencesEntity()
        assertEquals(1, prefs.id)
        assertEquals("light", prefs.theme)
        assertEquals("en", prefs.language)
        assertTrue(prefs.splashAnimationEnabled)
        assertFalse(prefs.firstBootDone)
        assertEquals(1, prefs.setupStep)
        assertFalse(prefs.setupCompleted)
        assertTrue(prefs.fingerprintUnlockEnabled)
        assertEquals(0, prefs.pinRetryCount)
        assertNull(prefs.pinHash)
        assertEquals("blur", prefs.nsfwDetectionMode)
        assertEquals("balanced", prefs.nsfwScanFrequency)
        assertEquals("https://www.hadithbd.com/", prefs.websiteBlockerRedirectUrl)
        assertFalse(prefs.scrollDelayEnabled)
        assertEquals(3, prefs.scrollDelayThreshold)
        assertEquals(15, prefs.scrollDelayMinDurationSeconds)
        assertEquals(30, prefs.dailyPauseAllowanceMinutes)
        assertEquals("00:00", prefs.emergencyAllowanceResetTime)
        assertEquals("schedule,reels,clock,appblocker,calm,tutorial", prefs.dashboardCardOrder)
        assertEquals("hero", prefs.dashboardTopCard)
        assertEquals(25, prefs.pomodoroFocusMinutes)
        assertEquals(5, prefs.pomodoroShortBreakMinutes)
        assertEquals(15, prefs.pomodoroLongBreakMinutes)
        assertEquals(4, prefs.pomodoroLongBreakEvery)
        assertEquals(80, prefs.waveMasterVolume)
        assertEquals("alafasy", prefs.quranReciter)
        assertEquals("stream", prefs.quranSource)
        assertEquals("18:00", prefs.worryTime)
        assertEquals(15, prefs.worryDurationMinutes)
        assertTrue(prefs.worryReminderEnabled)
    }

    @Test
    fun studyGoalAndAllowanceDefaultsMatchSchema() {
        val goal = StudyGoalEntity(updatedAt = 0L)
        assertEquals(1, goal.id)
        assertEquals(240, goal.dailyGoalMinutes)

        val allowance = EmergencyAllowanceStateEntity(lastResetAt = 0L)
        assertEquals(1, allowance.id)
        assertEquals(1800, allowance.remainingSecondsToday)
        assertFalse(allowance.extraGrant1UsedToday)
        assertFalse(allowance.extraGrant2UsedToday)

        val worry = WorryTimeScheduleEntity(createdAt = 0L)
        assertEquals("18:00", worry.scheduledTime)
        assertEquals(15, worry.durationMinutes)
        assertTrue(worry.reminderEnabled)
    }

    @Test
    fun fixedProfileAndSoundAssetDefaultsMatchSchema() {
        val blankSchedule = ScheduleEntity(
            id = "custom-1",
            name = "Custom",
            startTime = "09:00",
            endTime = "10:00",
            activeDays = "[1]",
        )
        assertFalse(blankSchedule.fixed)
        assertFalse(blankSchedule.isActive)
        assertEquals("custom", blankSchedule.template)
        assertEquals("[]", blankSchedule.apps)

        val fixed = PrototypeDefaults.defaultFixedScheduleEntities("2026-12-06")
        assertEquals(3, fixed.size)
        assertEquals(listOf("Student Focus", "Productivity", "Night Detox"), fixed.map { it.name })
        assertTrue(fixed.all { it.fixed && !it.isActive && it.date == "2026-12-06" })

        val sampleAsset = SoundAssetEntity(
            id = "light-rain",
            displayName = "Light Rain",
            category = "rain",
        )
        assertEquals("Moodist", sampleAsset.originalSource)
        assertEquals("", sampleAsset.licenseName)
        assertEquals("pending_verification", sampleAsset.verificationStatus)
        assertFalse(sampleAsset.attributionRequired)
        assertFalse(sampleAsset.commercialUsePermitted)
        assertFalse(sampleAsset.redistributionPermitted)

        assertEquals(60, PrototypeDefaults.WAVE_SOUND_ASSETS.size)
        assertTrue(PrototypeDefaults.WAVE_SOUND_ASSETS.all {
            it.originalSource == "Moodist" &&
                it.licenseName.isEmpty() &&
                it.verificationStatus == "pending_verification"
        })
        assertEquals(
            setOf("rain-on-a-window", "frogs", "village-at-night", "vinyl-crackle"),
            PrototypeDefaults.WAVE_SOUND_ASSETS.filter { it.isNearMatch }.map { it.id }.toSet(),
        )

        val offlineAudio = QuranOfflineAudioEntity(
            trackId = "alafasy_067",
            surahNumber = 67,
            reciterId = "alafasy",
            fileName = "quran/alafasy/067.mp3",
            bytes = 1_234_567L,
            downloadedAt = 100L,
            sourceUrl = "https://everyayah.com/data/Alafasy_128kbps/067.mp3",
        )
        assertEquals(67, offlineAudio.surahNumber)
        assertEquals("quran/alafasy/067.mp3", offlineAudio.fileName)
    }
}
