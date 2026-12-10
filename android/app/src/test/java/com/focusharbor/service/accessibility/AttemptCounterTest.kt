package com.focusharbor.service.accessibility

import com.focusharbor.data.db.dao.BlockedAttemptLogDao
import com.focusharbor.data.db.entity.BlockedAttemptLogEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttemptCounterTest {

    @Test
    fun threeAttemptsProduceTwoBlockCardsThenHardLockAndResetCounterToZero() = runTest {
        var now = 1_000L
        val dao = InMemoryBlockedAttemptLogDao()
        val counter = AttemptCounter(blockedAttemptLogDao = dao, clockMillis = { now })

        val first = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
        )
        assertEquals(
            AttemptDecision.BlockCardRequest(
                attemptNumber = 1,
                maxAttempts = 3,
                packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
                platform = AppPlatform.INSTAGRAM,
                surface = DetectedSurface.INSTAGRAM_REELS,
                reason = "ig_clips_view_or_class",
            ),
            first,
        )
        // Survives the block card
        assertEquals(1, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM))

        now = 2_000L
        val second = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
        )
        assertEquals(2, (second as AttemptDecision.BlockCardRequest).attemptNumber)
        assertEquals(2, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM))

        now = 3_000L
        val third = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
        )
        assertEquals(
            AttemptDecision.HardLockRequest(
                packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
                platform = AppPlatform.INSTAGRAM,
                surface = DetectedSurface.INSTAGRAM_REELS,
                attemptNumber = 3,
                lockDurationSeconds = 10,
                triggeredBySafetyMode = false,
                sourceLabel = "Reels & Shorts",
                reason = "ig_clips_view_or_class",
            ),
            third,
        )
        assertEquals(0, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM))
        assertNull(counter.activeAttemptedPackage())

        assertEquals(listOf(1, 2, 3), dao.inserted.map { it.attemptNumber })
        assertEquals(listOf(1_000L, 2_000L, 3_000L), dao.inserted.map { it.occurredAt })
        assertTrue(dao.inserted.all {
            it.packageName == AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM &&
                it.shortFormSubType == "instagram_reels"
        })
    }

    @Test
    fun instagramReelsThenStoriesSharesOnePerAppCount() = runTest {
        var now = 5_000L
        val dao = InMemoryBlockedAttemptLogDao()
        val counter = AttemptCounter(blockedAttemptLogDao = dao, clockMillis = { now })

        val d1 = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
        )
        assertEquals(1, (d1 as AttemptDecision.BlockCardRequest).attemptNumber)

        now = 6_000L
        val d2 = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_STORIES,
            blockEnabled = true,
            reason = "ig_story_viewer",
        )
        assertEquals(2, (d2 as AttemptDecision.BlockCardRequest).attemptNumber)
        assertEquals(2, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM))
        assertEquals(listOf("instagram_reels", "instagram_stories"), dao.inserted.map { it.shortFormSubType })
        assertEquals(listOf(1, 2), dao.inserted.map { it.attemptNumber })
    }

    @Test
    fun facebookAndFacebookLiteKeepSeparateCountsAndResetOnDifferentApp() = runTest {
        val dao = InMemoryBlockedAttemptLogDao()
        val counter = AttemptCounter(blockedAttemptLogDao = dao, clockMillis = { 10_000L })

        val fb1 = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK,
            surface = DetectedSurface.FACEBOOK_SHORT_VIDEO,
            blockEnabled = true,
            reason = "fb_reels_viewer",
        )
        assertEquals(1, (fb1 as AttemptDecision.BlockCardRequest).attemptNumber)
        assertEquals(1, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_FACEBOOK))

        // Different app (Facebook Lite) resets Facebook's count and starts Lite at attempt 1
        val fbl1 = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE,
            surface = DetectedSurface.FACEBOOK_LITE_SHORT_VIDEO,
            blockEnabled = true,
            reason = "fbl_reels_viewer",
        )
        assertEquals(1, (fbl1 as AttemptDecision.BlockCardRequest).attemptNumber)
        assertEquals(0, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_FACEBOOK))
        assertEquals(1, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE))

        // Switching back to Facebook resets Lite and starts Facebook fresh at 1
        val fbFresh = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_FACEBOOK,
            surface = DetectedSurface.FACEBOOK_FULL_VIDEO,
            blockEnabled = true,
            reason = "fb_full_video",
        )
        assertEquals(1, (fbFresh as AttemptDecision.BlockCardRequest).attemptNumber)
        assertEquals(0, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_FACEBOOK_LITE))
        assertEquals(1, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_FACEBOOK))
    }

    @Test
    fun youTubeCommentsNeverCountsNeverWritesLogAndPreservesActiveAppCount() = runTest {
        val dao = InMemoryBlockedAttemptLogDao()
        val counter = AttemptCounter(blockedAttemptLogDao = dao, clockMillis = { 20_000L })

        // Seed an active Instagram attempt first
        counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
        )
        assertEquals(1, dao.inserted.size)

        val commentsDecision = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            surface = DetectedSurface.YOUTUBE_COMMENTS,
            blockEnabled = true,
            reason = "yt_comments_panel",
            safetyModeActive = true,
        )
        assertEquals(
            AttemptDecision.NonCountedBlockCardRequest(
                packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
                platform = AppPlatform.YOUTUBE,
                surface = DetectedSurface.YOUTUBE_COMMENTS,
                reason = "yt_comments_panel",
            ),
            commentsDecision,
        )
        assertEquals(0, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_YOUTUBE))
        assertEquals(1, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM))
        assertEquals(1, dao.inserted.size)
    }

    @Test
    fun disabledToggleNeverCountsNeverWritesLogAndPreservesCount() = runTest {
        val dao = InMemoryBlockedAttemptLogDao()
        val counter = AttemptCounter(blockedAttemptLogDao = dao, clockMillis = { 30_000L })

        val ignored = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_STORIES,
            blockEnabled = false,
            reason = "ig_story_viewer",
        )
        assertEquals(AttemptDecision.Ignored("toggle_off"), ignored)
        assertEquals(0, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM))
        assertTrue(dao.inserted.isEmpty())
    }

    @Test
    fun temporaryBypassActiveNeverCountsNeverWritesLogAndPreservesExistingCount() = runTest {
        val dao = InMemoryBlockedAttemptLogDao()
        val counter = AttemptCounter(blockedAttemptLogDao = dao, clockMillis = { 40_000L })

        counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            surface = DetectedSurface.YOUTUBE_SHORTS,
            blockEnabled = true,
            reason = "yt_reel_view_or_class",
        )
        assertEquals(1, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_YOUTUBE))

        val bypassed = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            surface = DetectedSurface.YOUTUBE_SHORTS,
            blockEnabled = true,
            reason = "yt_reel_view_or_class",
            bypassActive = true,
        )
        assertEquals(AttemptDecision.Ignored("bypass_active"), bypassed)
        assertEquals(1, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_YOUTUBE))
        assertEquals(1, dao.inserted.size)
    }

    @Test
    fun temporaryBypassCannotSkipOrShortenAnAlreadyRunningHardLock() = runTest {
        var wallNow = 100_000L
        var elapsedNow = 10_000L
        val dao = InMemoryBlockedAttemptLogDao()
        val counter = AttemptCounter(
            blockedAttemptLogDao = dao,
            clockMillis = { wallNow },
            elapsedRealtimeMillis = { elapsedNow },
        )

        val locked = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
            safetyModeActive = true,
        )
        assertTrue(locked is AttemptDecision.HardLockRequest)
        assertEquals(10, counter.hardLockRemainingSeconds())

        wallNow += 5_000L
        elapsedNow = 15_500L
        val duringLock = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
            bypassActive = true,
        )
        assertEquals(AttemptDecision.HardLockInProgress(5, 20_000L), duringLock)
        assertEquals(5, counter.hardLockRemainingSeconds())
        assertEquals(1, dao.inserted.size)

        elapsedNow = 20_000L
        assertEquals(0, counter.hardLockRemainingSeconds())
        val afterLock = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
            bypassActive = true,
        )
        assertEquals(AttemptDecision.Ignored("bypass_active"), afterLock)
        assertEquals(1, dao.inserted.size)
    }

    @Test
    fun safetyModeActiveLocksImmediatelyOnFirstAttemptAndNamesSafetyMode() = runTest {
        var now = 50_000L
        val dao = InMemoryBlockedAttemptLogDao()
        val counter = AttemptCounter(blockedAttemptLogDao = dao, clockMillis = { now })

        val decision = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
            surface = DetectedSurface.YOUTUBE_SHORTS,
            blockEnabled = true,
            reason = "yt_reel_view_or_class",
            safetyModeActive = true,
        )
        assertEquals(
            AttemptDecision.HardLockRequest(
                packageName = AccessibilitySurfaceDetector.PACKAGE_YOUTUBE,
                platform = AppPlatform.YOUTUBE,
                surface = DetectedSurface.YOUTUBE_SHORTS,
                attemptNumber = 1,
                lockDurationSeconds = 10,
                triggeredBySafetyMode = true,
                sourceLabel = "Safety Mode",
                reason = "yt_reel_view_or_class",
            ),
            decision,
        )
        assertEquals(0, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_YOUTUBE))
        assertEquals(1, dao.inserted.size)
        assertEquals(1, dao.inserted.single().attemptNumber)
        assertEquals("youtube_shorts", dao.inserted.single().shortFormSubType)
        assertEquals(50_000L, dao.inserted.single().occurredAt)
    }

    @Test
    fun protectionTurnedOffResetsActiveAttemptCounter() = runTest {
        val dao = InMemoryBlockedAttemptLogDao()
        val counter = AttemptCounter(blockedAttemptLogDao = dao, clockMillis = { 60_000L })

        counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
        )
        assertEquals(1, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM))

        counter.onProtectionEnabledChanged(false)
        assertEquals(0, counter.currentAttemptCount(AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM))
        assertNull(counter.activeAttemptedPackage())

        val offEvent = counter.onSurfaceDetected(
            packageName = AccessibilitySurfaceDetector.PACKAGE_INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            blockEnabled = true,
            reason = "ig_clips_view_or_class",
            protectionEnabled = false,
        )
        assertEquals(AttemptDecision.Ignored("protection_off"), offEvent)
        assertEquals(1, dao.inserted.size)
    }

    @Test
    fun safetyModeJsonHelperRespectsOnFlagAndExpirationTimestamp() {
        assertFalse(AttemptCounter.isSafetyModeActive(null, 1_000L))
        assertFalse(AttemptCounter.isSafetyModeActive("""{"on":false,"until":null}""", 1_000L))
        assertTrue(AttemptCounter.isSafetyModeActive("""{"on":true,"until":null}""", 1_000L))
        assertTrue(AttemptCounter.isSafetyModeActive("""{"on":true,"until":5000}""", 4_999L))
        assertFalse(AttemptCounter.isSafetyModeActive("""{"on":true,"until":5000}""", 5_000L))
    }

    private class InMemoryBlockedAttemptLogDao : BlockedAttemptLogDao {
        val inserted = mutableListOf<BlockedAttemptLogEntity>()
        private val flow = MutableStateFlow<List<BlockedAttemptLogEntity>>(emptyList())

        override suspend fun insert(entry: BlockedAttemptLogEntity): Long {
            val saved = entry.copy(id = (inserted.size + 1).toLong())
            inserted.add(saved)
            flow.value = inserted.reversed()
            return saved.id
        }

        override fun observeAll(): Flow<List<BlockedAttemptLogEntity>> = flow

        override suspend fun getSince(sinceEpochMs: Long): List<BlockedAttemptLogEntity> =
            inserted.filter { it.occurredAt >= sinceEpochMs }
    }
}
