package com.focusharbor.service.accessibility

import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.db.entity.TrackedAppEntity
import com.focusharbor.data.repository.AppBlockRulesRepository
import com.focusharbor.data.repository.PauseAllowanceRepository
import com.focusharbor.data.repository.ProfileTemplates
import com.focusharbor.data.repository.ReelsShortsToggles
import com.focusharbor.data.repository.ScheduleRepository
import com.focusharbor.platform.BlockingGateDecision
import com.focusharbor.platform.BlockingNoOpReason
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimeEnforcementPolicyTest {

    private fun rule(
        packageName: String = "com.instagram.android",
        displayName: String = "Instagram",
        blockMode: String = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
        dailyLimitMinutes: Int? = null,
    ) = TrackedAppEntity(
        packageName = packageName,
        displayName = displayName,
        blockMode = blockMode,
        dailyLimitMinutes = dailyLimitMinutes,
        category = AppBlockRulesRepository.CATEGORY_GENERAL,
    )

    private fun schedule(
        id: String = "pf-1",
        name: String = "Deep Work",
        startTime: String = "09:00",
        endTime: String = "17:00",
        silenceNotifications: Boolean = true,
    ) = ScheduleEntity(
        id = id,
        name = name,
        fixed = false,
        type = ScheduleRepository.TYPE_REGULAR,
        startTime = startTime,
        endTime = endTime,
        activeDays = ScheduleRepository.encodeActiveDays(listOf(0, 1, 2, 3, 4, 5, 6)),
        date = null,
        template = ProfileTemplates.TEMPLATE_CUSTOM,
        apps = ScheduleRepository.encodeApps(listOf("com.instagram.android")),
        silenceNotifications = silenceNotifications,
        honesty = false,
        isActive = true,
    )

    @Test
    fun idleHardLockCheckDoesNotClaimOrClearOtherBlockingOverlays() {
        assertFalse(
            RuntimeEnforcementPolicy.shouldProcessHardLock(
                remainingSeconds = 0,
                hardLockMetadataPresent = false,
                hardLockOverlayVisible = false,
            ),
        )
        assertTrue(
            RuntimeEnforcementPolicy.shouldProcessHardLock(
                remainingSeconds = 10,
                hardLockMetadataPresent = false,
                hardLockOverlayVisible = false,
            ),
        )
        assertTrue(
            RuntimeEnforcementPolicy.shouldProcessHardLock(
                remainingSeconds = 0,
                hardLockMetadataPresent = true,
                hardLockOverlayVisible = false,
            ),
        )
        assertTrue(
            RuntimeEnforcementPolicy.shouldProcessHardLock(
                remainingSeconds = 0,
                hardLockMetadataPresent = false,
                hardLockOverlayVisible = true,
            ),
        )
    }

    @Test
    fun warningDecisionProducesNonBlockingBannerAndDeduplicatesWithinSameMinuteAndDay() {
        val dedup = RuntimeWarningDeduplicator()
        val time = LocalDateTime.of(2026, 12, 11, 14, 0)
        val tracked = rule(
            blockMode = AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT,
            dailyLimitMinutes = 30,
        )

        val first = RuntimeEnforcementPolicy.resolveAppBlockerAction(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            decision = AppBlockDecision.Warning(remainingMinutes = 5),
            rule = tracked,
            usedMinutesToday = 25,
            blockingSchedule = null,
            now = time,
            warningDeduplicator = dedup,
        )
        assertTrue(first is RuntimeEnforcementAction.ShowWarningBanner)
        first as RuntimeEnforcementAction.ShowWarningBanner
        assertEquals(5, first.remainingMinutes)
        assertEquals(30, first.dailyLimitMinutes)
        assertFalse(RuntimeEnforcementPolicy.shouldExitAppForAction(first))
        assertNull(RuntimeEnforcementPolicy.toAllowancePayload(first))

        // Repeating at 5 remaining minutes on the same day is suppressed
        val repeatedSameMinute = RuntimeEnforcementPolicy.resolveAppBlockerAction(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            decision = AppBlockDecision.Warning(remainingMinutes = 5),
            rule = tracked,
            usedMinutesToday = 25,
            blockingSchedule = null,
            now = time.plusSeconds(20),
            warningDeduplicator = dedup,
        )
        assertEquals(RuntimeEnforcementAction.None, repeatedSameMinute)

        // When remaining drops further (5 -> 1) or the day rolls over, warn again
        val droppedMinute = RuntimeEnforcementPolicy.resolveAppBlockerAction(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            decision = AppBlockDecision.Warning(remainingMinutes = 1),
            rule = tracked,
            usedMinutesToday = 29,
            blockingSchedule = null,
            now = time.plusMinutes(4),
            warningDeduplicator = dedup,
        )
        assertTrue(droppedMinute is RuntimeEnforcementAction.ShowWarningBanner)

        val nextDay = RuntimeEnforcementPolicy.resolveAppBlockerAction(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            decision = AppBlockDecision.Warning(remainingMinutes = 5),
            rule = tracked,
            usedMinutesToday = 25,
            blockingSchedule = null,
            now = time.plusDays(1),
            warningDeduplicator = dedup,
        )
        assertTrue(nextDay is RuntimeEnforcementAction.ShowWarningBanner)
    }

    @Test
    fun appBlockerFullBlockAndLimitReachedExitAppAndMapToAllowancePayload() {
        val fullAction = RuntimeEnforcementPolicy.resolveAppBlockerAction(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            decision = AppBlockDecision.Blocked(AppBlockReason.FULL_BLOCK),
            rule = rule(blockMode = AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK),
            usedMinutesToday = 0,
            blockingSchedule = null,
            now = LocalDateTime.of(2026, 12, 11, 10, 0),
        )
        assertTrue(fullAction is RuntimeEnforcementAction.ShowAppBlockCard)
        assertTrue(RuntimeEnforcementPolicy.shouldExitAppForAction(fullAction))
        val fullPayload = RuntimeEnforcementPolicy.toAllowancePayload(fullAction)
        assertNotNull(fullPayload)
        assertEquals(PauseAllowanceRepository.SOURCE_APP_BLOCKER, fullPayload!!.sourceAction)
        assertEquals("com.instagram.android", fullPayload.targetPackageName)
        val fullUiModel = fullPayload.toUiModel()
        assertNotNull(fullUiModel)
        assertEquals("Instagram", fullUiModel!!.scopeDescription)
        assertEquals("com.instagram.android", fullUiModel.targetPackageName)

        val limitAction = RuntimeEnforcementPolicy.resolveAppBlockerAction(
            packageName = "com.youtube.app",
            appLabel = "",
            decision = AppBlockDecision.Blocked(AppBlockReason.LIMIT_REACHED),
            rule = rule(
                packageName = "com.youtube.app",
                displayName = "YouTube",
                blockMode = AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT,
                dailyLimitMinutes = 45,
            ),
            usedMinutesToday = 45,
            blockingSchedule = null,
            now = LocalDateTime.of(2026, 12, 11, 19, 0),
        )
        limitAction as RuntimeEnforcementAction.ShowAppBlockCard
        assertEquals(AppBlockReason.LIMIT_REACHED, limitAction.reason)
        assertEquals("YouTube", limitAction.appLabel)
        assertEquals(45, limitAction.usedMinutes)
        assertEquals(45, limitAction.dailyLimitMinutes)
        assertTrue(RuntimeEnforcementPolicy.shouldExitAppForAction(limitAction))
    }

    @Test
    fun focusProfileBlockFormatsWindowOvernightFlagNotificationMutingAndBypassPayload() {
        val overnight = schedule(
            id = "pf-night",
            name = "Night Detox",
            startTime = "23:30",
            endTime = "06:00",
            silenceNotifications = true,
        )
        val preMidnight = LocalDateTime.of(2026, 12, 11, 23, 45)
        val preAction = RuntimeEnforcementPolicy.resolveAppBlockerAction(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            decision = AppBlockDecision.Blocked(AppBlockReason.FOCUS_PROFILE),
            rule = null,
            usedMinutesToday = 0,
            blockingSchedule = overnight,
            now = preMidnight,
            is24Hour = false,
        ) as RuntimeEnforcementAction.ShowAppBlockCard

        assertEquals(AppBlockReason.FOCUS_PROFILE, preAction.reason)
        assertEquals("pf-night", preAction.profileId)
        assertEquals("Night Detox", preAction.profileName)
        assertEquals("6:00 AM", preAction.profileEndTimeLabel)
        assertTrue(preAction.profileEndsTomorrow)
        assertTrue(preAction.profileMutesNotifications)
        assertTrue(RuntimeEnforcementPolicy.shouldExitAppForAction(preAction))

        val payload = RuntimeEnforcementPolicy.toAllowancePayload(preAction)
        assertNotNull(payload)
        assertEquals(PauseAllowanceRepository.SOURCE_FOCUS_PROFILE, payload!!.sourceAction)
        assertEquals("Night Detox", payload.scopeDescription)
        assertEquals("pf-night", payload.targetId)
        val uiModel = payload.toUiModel()
        assertNotNull(uiModel)
        assertEquals("pf-night", uiModel!!.targetId)

        // After midnight, the same 06:00 end time is no longer labeled "(tomorrow)".
        val postMidnight = LocalDateTime.of(2026, 12, 12, 0, 30)
        val postAction = RuntimeEnforcementPolicy.resolveAppBlockerAction(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            decision = AppBlockDecision.Blocked(AppBlockReason.FOCUS_PROFILE),
            rule = null,
            usedMinutesToday = 0,
            blockingSchedule = overnight,
            now = postMidnight,
            is24Hour = true,
        ) as RuntimeEnforcementAction.ShowAppBlockCard
        assertEquals("06:00", postAction.profileEndTimeLabel)
        assertFalse(postAction.profileEndsTomorrow)
    }

    @Test
    fun reelsDecisionsMapCountedAttemptsNonCountedCommentsAndHardLockRules() {
        val counted = RuntimeEnforcementPolicy.resolveReelsAction(
            decision = AttemptDecision.BlockCardRequest(
                attemptNumber = 2,
                maxAttempts = 3,
                packageName = "com.instagram.android",
                platform = AppPlatform.INSTAGRAM,
                surface = DetectedSurface.INSTAGRAM_REELS,
                reason = "reel_pager",
            ),
            appLabel = "Instagram",
        ) as RuntimeEnforcementAction.ShowReelsBlockCard
        assertTrue(counted.countsTowardLock)
        assertEquals(2, counted.attemptNumber)
        assertFalse(counted.isFullAppBlock)
        assertTrue(RuntimeEnforcementPolicy.shouldExitAppForAction(counted))
        val reelsPayload = RuntimeEnforcementPolicy.toAllowancePayload(counted, reelsScopeLabel = "Reels & Shorts")
        assertNotNull(reelsPayload)
        assertEquals(PauseAllowanceRepository.SOURCE_REELS_SHORTS, reelsPayload!!.sourceAction)
        assertNotNull(reelsPayload.toUiModel())

        val tiktok = RuntimeEnforcementPolicy.resolveReelsAction(
            decision = AttemptDecision.BlockCardRequest(
                attemptNumber = 1,
                maxAttempts = 3,
                packageName = "com.zhiliaoapp.musically",
                platform = AppPlatform.TIKTOK,
                surface = DetectedSurface.TIKTOK_FULL,
                reason = "pkg_tiktok",
            ),
            appLabel = "",
        ) as RuntimeEnforcementAction.ShowReelsBlockCard
        assertTrue(tiktok.isFullAppBlock)
        assertEquals("TikTok", tiktok.appLabel)
        assertTrue(RuntimeEnforcementPolicy.shouldExitAppForAction(tiktok))

        val comments = RuntimeEnforcementPolicy.resolveReelsAction(
            decision = AttemptDecision.NonCountedBlockCardRequest(
                packageName = "com.google.android.youtube",
                platform = AppPlatform.YOUTUBE,
                surface = DetectedSurface.YOUTUBE_COMMENTS,
                reason = "yt_comments_panel",
            ),
            appLabel = "YouTube",
        ) as RuntimeEnforcementAction.ShowReelsBlockCard
        assertFalse(comments.countsTowardLock)
        assertNull(comments.attemptNumber)
        // YouTube Comments stays inside YouTube (no exit) and has no PIN bypass.
        assertFalse(RuntimeEnforcementPolicy.shouldExitAppForAction(comments))
        assertNull(RuntimeEnforcementPolicy.toAllowancePayload(comments))

        val safetyLock = RuntimeEnforcementPolicy.resolveReelsAction(
            decision = AttemptDecision.HardLockRequest(
                packageName = "com.instagram.android",
                platform = AppPlatform.INSTAGRAM,
                surface = DetectedSurface.INSTAGRAM_REELS,
                attemptNumber = 1,
                lockDurationSeconds = 10,
                triggeredBySafetyMode = true,
                sourceLabel = AttemptDecision.SOURCE_SAFETY_MODE,
                reason = "reel_pager",
            ),
            appLabel = "Instagram",
        ) as RuntimeEnforcementAction.ShowHardLock
        assertEquals(10, safetyLock.remainingSeconds)
        assertTrue(safetyLock.triggeredBySafetyMode)
        assertTrue(RuntimeEnforcementPolicy.shouldExitAppForAction(safetyLock))
        assertNull(RuntimeEnforcementPolicy.toAllowancePayload(safetyLock))

        val inProgressLock = RuntimeEnforcementPolicy.resolveReelsAction(
            decision = AttemptDecision.HardLockInProgress(
                remainingSeconds = 7,
                untilElapsedRealtimeMs = 17_000L,
            ),
            appLabel = "Instagram",
            hardLockMeta = HardLockMeta(
                triggeredBySafetyMode = true,
                sourceLabel = AttemptDecision.SOURCE_SAFETY_MODE,
            ),
        ) as RuntimeEnforcementAction.ShowHardLock
        assertEquals(7, inProgressLock.remainingSeconds)
        assertTrue(inProgressLock.triggeredBySafetyMode)
        assertNull(RuntimeEnforcementPolicy.resolveOngoingHardLockAction(remainingSeconds = 0))
    }

    @Test
    fun handoffPayloadRejectsMissingIdsOrUnknownSources() {
        assertNull(
            AllowanceHandoffPayload(
                sourceAction = PauseAllowanceRepository.SOURCE_APP_BLOCKER,
                scopeDescription = "Instagram",
                targetPackageName = "",
            ).toUiModel(),
        )
        assertNull(
            AllowanceHandoffPayload(
                sourceAction = PauseAllowanceRepository.SOURCE_FOCUS_PROFILE,
                scopeDescription = "Work",
                targetId = null,
            ).toUiModel(),
        )
        assertNull(
            AllowanceHandoffPayload(
                sourceAction = "unknown_source",
                scopeDescription = "Scope",
            ).toUiModel(),
        )
    }

    @Test
    fun systemUiAndTargetDispositionsDuringHardLockAvoidHomeLoopsAndProtectExemptApps() {
        val launchers = setOf("com.google.android.apps.nexuslauncher")

        // System UI notification shade / volume / power events keep Hard Lock visible without firing Home
        assertEquals(
            HardLockTargetDisposition.KEEP_OVERLAY_WITHOUT_HOME_ACTION,
            RuntimeEnforcementPolicy.resolveHardLockDisposition(
                targetPackage = RuntimeEnforcementPolicy.SYSTEM_UI_PACKAGE,
                gate = BlockingGateDecision.Enforce,
                launcherPackages = launchers,
                remainingSeconds = 8,
            ),
        )

        // Launcher keeps user on Home with Hard Lock overlay visible
        assertEquals(
            HardLockTargetDisposition.KEEP_AT_HOME_AND_SHOW_OVERLAY,
            RuntimeEnforcementPolicy.resolveHardLockDisposition(
                targetPackage = "com.google.android.apps.nexuslauncher",
                gate = BlockingGateDecision.Enforce,
                launcherPackages = launchers,
                remainingSeconds = 8,
            ),
        )

        // Any other non-exempt app triggers GLOBAL_ACTION_HOME + Hard Lock overlay
        assertEquals(
            HardLockTargetDisposition.FORCE_HOME_AND_SHOW_OVERLAY,
            RuntimeEnforcementPolicy.resolveHardLockDisposition(
                targetPackage = "com.instagram.android",
                gate = BlockingGateDecision.Enforce,
                launcherPackages = launchers,
                remainingSeconds = 8,
            ),
        )

        // Standing exempt system apps (Dialer, Contacts, Messages, Camera) stay unobstructed
        assertEquals(
            HardLockTargetDisposition.ALLOW_SYSTEM_EXEMPT_APP,
            RuntimeEnforcementPolicy.resolveHardLockDisposition(
                targetPackage = "com.android.dialer",
                gate = BlockingGateDecision.NoOp(BlockingNoOpReason.SYSTEM_APP_EXEMPT),
                launcherPackages = launchers,
                remainingSeconds = 8,
            ),
        )

        // Fail-safe / Protection OFF / Paused abort Hard Lock even for System UI events
        assertEquals(
            HardLockTargetDisposition.ABORT_HARD_LOCK_AND_CLEAR_OVERLAY,
            RuntimeEnforcementPolicy.resolveHardLockDisposition(
                targetPackage = RuntimeEnforcementPolicy.SYSTEM_UI_PACKAGE,
                gate = BlockingGateDecision.NoOp(BlockingNoOpReason.ACCESSIBILITY_REVOKED),
                launcherPackages = launchers,
                remainingSeconds = 8,
            ),
        )
        assertEquals(
            HardLockTargetDisposition.ABORT_HARD_LOCK_AND_CLEAR_OVERLAY,
            RuntimeEnforcementPolicy.resolveHardLockDisposition(
                targetPackage = RuntimeEnforcementPolicy.SYSTEM_UI_PACKAGE,
                gate = BlockingGateDecision.Enforce,
                launcherPackages = launchers,
                remainingSeconds = 0,
            ),
        )
    }

    @Test
    fun reconcileBlockingOverlayRespondsToAllowancesTogglesGatesAndHardLockRules() {
        val appBlockCard = RuntimeEnforcementAction.ShowAppBlockCard(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            reason = AppBlockReason.FULL_BLOCK,
        )
        assertEquals(
            ActiveOverlayReconcileResult.KEEP,
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = appBlockCard,
                gate = BlockingGateDecision.Enforce,
                appBlockerDecision = AppBlockDecision.Blocked(AppBlockReason.FULL_BLOCK),
            ),
        )
        assertEquals(
            ActiveOverlayReconcileResult.DISMISS_BLOCK_CARD,
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = appBlockCard,
                gate = BlockingGateDecision.Enforce,
                appBlockerDecision = AppBlockDecision.None,
            ),
        )

        val reelsCard = RuntimeEnforcementAction.ShowReelsBlockCard(
            packageName = "com.instagram.android",
            appLabel = "Instagram",
            platform = AppPlatform.INSTAGRAM,
            surface = DetectedSurface.INSTAGRAM_REELS,
            attemptNumber = 1,
            maxAttempts = 3,
            countsTowardLock = true,
            isFullAppBlock = false,
        )
        assertEquals(
            ActiveOverlayReconcileResult.DISMISS_BLOCK_CARD,
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = reelsCard,
                gate = BlockingGateDecision.Enforce,
                reelsShortsBypassActive = true,
                reelsToggles = ReelsShortsToggles(ig_reels = true),
            ),
        )
        assertEquals(
            ActiveOverlayReconcileResult.DISMISS_BLOCK_CARD,
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = reelsCard,
                gate = BlockingGateDecision.Enforce,
                reelsShortsBypassActive = false,
                reelsToggles = ReelsShortsToggles(ig_reels = false),
            ),
        )

        val commentsCard = RuntimeEnforcementAction.ShowReelsBlockCard(
            packageName = "com.google.android.youtube",
            appLabel = "YouTube",
            platform = AppPlatform.YOUTUBE,
            surface = DetectedSurface.YOUTUBE_COMMENTS,
            attemptNumber = null,
            maxAttempts = 3,
            countsTowardLock = false,
            isFullAppBlock = false,
        )
        assertEquals(
            ActiveOverlayReconcileResult.DISMISS_BLOCK_CARD,
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = commentsCard,
                gate = BlockingGateDecision.Enforce,
                reelsToggles = ReelsShortsToggles(yt_comments = false),
            ),
        )

        val hardLock = RuntimeEnforcementAction.ShowHardLock(
            remainingSeconds = 6,
            untilElapsedRealtimeMs = 16_000L,
            triggeredBySafetyMode = false,
            sourceLabel = AttemptDecision.SOURCE_REELS_SHORTS,
        )
        // Hard Lock cannot be bypassed by temporary allowances or surface toggle edits
        assertEquals(
            ActiveOverlayReconcileResult.KEEP,
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = hardLock,
                gate = BlockingGateDecision.Enforce,
                reelsShortsBypassActive = true,
                reelsToggles = ReelsShortsToggles(ig_reels = false),
                hardLockRemainingSeconds = 6,
            ),
        )
        assertEquals(
            ActiveOverlayReconcileResult.DISMISS_VISUAL_ONLY,
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = hardLock,
                gate = BlockingGateDecision.NoOp(BlockingNoOpReason.SYSTEM_APP_EXEMPT),
                hardLockRemainingSeconds = 6,
            ),
        )
        assertEquals(
            ActiveOverlayReconcileResult.CLEAR_ALL_AND_RESET_HARD_LOCK,
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = hardLock,
                gate = BlockingGateDecision.NoOp(BlockingNoOpReason.PROTECTION_OFF),
                hardLockRemainingSeconds = 6,
            ),
        )
        assertEquals(
            ActiveOverlayReconcileResult.CLEAR_ALL_AND_RESET_HARD_LOCK,
            RuntimeEnforcementPolicy.reconcileBlockingOverlay(
                currentAction = hardLock,
                gate = BlockingGateDecision.Enforce,
                hardLockRemainingSeconds = 0,
            ),
        )
    }

    @Test
    fun blockCardUserActionsAreHeldForOneSecondThenRemainAvailable() {
        assertFalse(RuntimeEnforcementPolicy.isBlockCardUserActionAllowed(0L))
        assertFalse(RuntimeEnforcementPolicy.isBlockCardUserActionAllowed(999L))
        assertTrue(RuntimeEnforcementPolicy.isBlockCardUserActionAllowed(1_000L))
        assertTrue(RuntimeEnforcementPolicy.isBlockCardUserActionAllowed(5_000L))
    }

    @Test
    fun warningBannerDismissesOnLauncherOrOtherAppSwitchButNotTransientSystemUi() {
        assertTrue(
            RuntimeEnforcementPolicy.shouldDismissWarningOnPackageSwitch(
                warningPackageName = "com.instagram.android",
                newForegroundPackage = "com.google.android.apps.nexuslauncher",
            ),
        )
        assertFalse(
            RuntimeEnforcementPolicy.shouldDismissWarningOnPackageSwitch(
                warningPackageName = "com.instagram.android",
                newForegroundPackage = "com.instagram.android",
            ),
        )
        assertFalse(
            RuntimeEnforcementPolicy.shouldDismissWarningOnPackageSwitch(
                warningPackageName = "com.instagram.android",
                newForegroundPackage = RuntimeEnforcementPolicy.SYSTEM_UI_PACKAGE,
            ),
        )
    }
}
