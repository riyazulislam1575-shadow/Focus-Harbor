package com.focusharbor.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.focusharbor.data.repository.PauseAllowanceRepository
import com.focusharbor.service.accessibility.AllowanceHandoffPayload
import com.focusharbor.service.accessibility.AppBlockReason
import com.focusharbor.service.accessibility.AppPlatform
import com.focusharbor.service.accessibility.DetectedSurface
import com.focusharbor.service.accessibility.EnforcementBlockCardOverlay
import com.focusharbor.service.accessibility.EnforcementHardLockOverlay
import com.focusharbor.service.accessibility.EnforcementWarningBannerOverlay
import com.focusharbor.service.accessibility.RuntimeEnforcementAction
import com.focusharbor.ui.theme.FocusHarborTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EnforcementOverlayUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun warningBannerShowsRemainingTimeAndDismissesOnTap() {
        var dismissed = false
        composeRule.setContent {
            FocusHarborTheme(language = "en") {
                EnforcementWarningBannerOverlay(
                    action = RuntimeEnforcementAction.ShowWarningBanner(
                        packageName = "com.instagram.android",
                        appLabel = "Instagram",
                        remainingMinutes = 5,
                        dailyLimitMinutes = 30,
                    ),
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeRule.onNodeWithTag("enforcement_warning_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Instagram · 5 min left today").assertIsDisplayed()
        composeRule.onNodeWithText("25 of 30 min used today · daily limit ends soon").assertIsDisplayed()
        composeRule.onNodeWithTag("enforcement_warning_dismiss").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun appBlockerAndFocusProfileCardsRenderSinglePrimaryPinActionAndGotItSecondary() {
        var capturedPayload: AllowanceHandoffPayload? = null
        var gotItClicks = 0

        composeRule.setContent {
            FocusHarborTheme(language = "en") {
                EnforcementBlockCardOverlay(
                    action = RuntimeEnforcementAction.ShowAppBlockCard(
                        packageName = "com.instagram.android",
                        appLabel = "Instagram",
                        reason = AppBlockReason.FOCUS_PROFILE,
                        profileId = "pf-work",
                        profileName = "Work Focus",
                        profileEndTimeLabel = "5:00 PM",
                        profileEndsTomorrow = false,
                        profileMutesNotifications = true,
                    ),
                    onGotIt = { gotItClicks += 1 },
                    onUnlockOrBypassPin = { capturedPayload = it },
                )
            }
        }

        composeRule.onNodeWithTag("enforcement_block_card").assertIsDisplayed()
        composeRule.onNodeWithText("Blocked by Focus Profile").assertIsDisplayed()
        composeRule.onNodeWithText(
            "“Work Focus” is active until 5:00 PM. Instagram stays closed until the window ends. Notifications are muted while it runs.",
        ).assertIsDisplayed()

        composeRule.onNodeWithTag("enforcement_block_primary_btn").assertIsDisplayed().performClick()
        assertEquals(PauseAllowanceRepository.SOURCE_FOCUS_PROFILE, capturedPayload?.sourceAction)
        assertEquals("pf-work", capturedPayload?.targetId)

        composeRule.onNodeWithTag("enforcement_block_secondary_btn").assertIsDisplayed().performClick()
        assertEquals(1, gotItClicks)
    }

    @Test
    fun blockCardActionsAreDisabledDuringThreeSecondReadingWindow() {
        composeRule.setContent {
            FocusHarborTheme(language = "en") {
                EnforcementBlockCardOverlay(
                    action = RuntimeEnforcementAction.ShowAppBlockCard(
                        packageName = "com.instagram.android",
                        appLabel = "Instagram",
                        reason = AppBlockReason.FULL_BLOCK,
                    ),
                    onGotIt = {},
                    onUnlockOrBypassPin = {},
                    actionsEnabled = false,
                )
            }
        }

        composeRule.onNodeWithTag("enforcement_block_primary_btn").assertIsNotEnabled()
        composeRule.onNodeWithTag("enforcement_block_secondary_btn").assertIsNotEnabled()
    }

    @Test
    fun reelsCardShowsAttemptCounterAndYouTubeCommentsRendersSingleGotItButton() {
        composeRule.setContent {
            FocusHarborTheme(language = "en") {
                EnforcementBlockCardOverlay(
                    action = RuntimeEnforcementAction.ShowReelsBlockCard(
                        packageName = "com.instagram.android",
                        appLabel = "Instagram",
                        platform = AppPlatform.INSTAGRAM,
                        surface = DetectedSurface.INSTAGRAM_REELS,
                        attemptNumber = 2,
                        maxAttempts = 3,
                        countsTowardLock = true,
                        isFullAppBlock = false,
                    ),
                    onGotIt = {},
                    onUnlockOrBypassPin = {},
                )
            }
        }

        composeRule.onNodeWithText("Instagram Reels is paused").assertIsDisplayed()
        composeRule.onNodeWithTag("enforcement_block_attempt_label").assertIsDisplayed()
        composeRule.onNodeWithText("Attempt 2 of 3").assertIsDisplayed()
        composeRule.onNodeWithText("Bypass with PIN").assertIsDisplayed()
        composeRule.onNodeWithTag("enforcement_block_secondary_btn").assertIsDisplayed()
    }

    @Test
    fun youtubeCommentsCardHasNoAttemptLabelAndOnlySingleGotItButton() {
        var gotItTapped = false
        composeRule.setContent {
            FocusHarborTheme(language = "en") {
                EnforcementBlockCardOverlay(
                    action = RuntimeEnforcementAction.ShowReelsBlockCard(
                        packageName = "com.google.android.youtube",
                        appLabel = "YouTube",
                        platform = AppPlatform.YOUTUBE,
                        surface = DetectedSurface.YOUTUBE_COMMENTS,
                        attemptNumber = null,
                        maxAttempts = 3,
                        countsTowardLock = false,
                        isFullAppBlock = false,
                    ),
                    onGotIt = { gotItTapped = true },
                    onUnlockOrBypassPin = {},
                )
            }
        }

        composeRule.onNodeWithText("YouTube Comments are off").assertIsDisplayed()
        composeRule.onAllNodesWithTag("enforcement_block_attempt_label").assertCountEquals(0)
        composeRule.onAllNodesWithTag("enforcement_block_secondary_btn").assertCountEquals(0)
        composeRule.onNodeWithText("Got it").assertIsDisplayed()
        composeRule.onNodeWithTag("enforcement_block_primary_btn").performClick()
        assertTrue(gotItTapped)
    }

    @Test
    fun hardLockOverlayDisplaysCountdownTitleNoDismissNoteAndZeroActionButtons() {
        composeRule.setContent {
            FocusHarborTheme(language = "en") {
                EnforcementHardLockOverlay(
                    action = RuntimeEnforcementAction.ShowHardLock(
                        remainingSeconds = 9,
                        untilElapsedRealtimeMs = 10_000L,
                        triggeredBySafetyMode = true,
                        sourceLabel = "Safety Mode",
                    ),
                )
            }
        }

        composeRule.onNodeWithTag("enforcement_hardlock_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("enforcement_hardlock_countdown").assertIsDisplayed()
        composeRule.onNodeWithText("9").assertIsDisplayed()
        composeRule.onNodeWithText("Safety Mode").assertIsDisplayed()
        composeRule.onNodeWithTag("enforcement_hardlock_no_dismiss").assertIsDisplayed()
        composeRule.onNodeWithText("No skip · no dismiss").assertIsDisplayed()
        composeRule.onAllNodesWithTag("enforcement_block_primary_btn").assertCountEquals(0)
    }
}
