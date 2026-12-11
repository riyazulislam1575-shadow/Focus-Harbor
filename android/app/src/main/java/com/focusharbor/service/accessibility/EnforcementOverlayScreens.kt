package com.focusharbor.service.accessibility

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusharbor.R
import com.focusharbor.data.repository.PauseAllowanceRepository
import com.focusharbor.ui.components.AppIcon
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborPalette
import com.focusharbor.ui.theme.FocusHarborTheme

/**
 * Floating non-blocking pre-limit warning banner shown shortly before an App Blocker daily limit runs out
 * (`02_AppFlow.md` §6 Smart Limit Enforcement). Never force-exits or covers user input across the screen.
 */
@Composable
fun EnforcementWarningBannerOverlay(
    action: RuntimeEnforcementAction.ShowWarningBanner,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .shadow(10.dp, RoundedCornerShape(18.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .testTag("enforcement_warning_banner"),
            shape = RoundedCornerShape(18.dp),
            color = colors.elevatedSurface,
            border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.5f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.warning.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    FocusHarborIcon(
                        key = FocusHarborIcons.STATE_WARNING,
                        contentDescription = null,
                        size = 20.dp,
                        tint = colors.warning,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.enforce_warning_title,
                            action.appLabel,
                            action.remainingMinutes,
                        ),
                        style = typography.focusHubCardTitle,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (action.dailyLimitMinutes > 0) {
                        val used = (action.dailyLimitMinutes - action.remainingMinutes).coerceAtLeast(0)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.enforce_warning_body,
                                used,
                                action.dailyLimitMinutes,
                            ),
                            style = typography.xs,
                            color = colors.secondaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("enforcement_warning_dismiss"),
                ) {
                    FocusHarborIcon(
                        key = FocusHarborIcons.X,
                        contentDescription = stringResource(R.string.enforce_warning_dismiss_cd),
                        size = 16.dp,
                        tint = colors.secondaryText,
                    )
                }
            }
        }
    }
}

/**
 * Full-screen `.blockov` overlay for App Blocker, Focus Profile, Reels & Shorts (Attempts 1–2),
 * and YouTube Comments Off (`02_AppFlow.md` §4, §6, §7, §8h, `03_UI_Spec.md`, `app.css` L562–568).
 * Enforces the single-primary-action rule: PIN unlock/bypass is primary when permitted, while "Got it"
 * is primary (and sole action) when no bypass applies (YouTube Comments Off).
 */
@Composable
fun EnforcementBlockCardOverlay(
    action: RuntimeEnforcementAction,
    onGotIt: () -> Unit,
    onUnlockOrBypassPin: (AllowanceHandoffPayload) -> Unit,
    actionsEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val reelsScope = stringResource(R.string.reels_title)
    val allowancePayload = remember(action, reelsScope) {
        RuntimeEnforcementPolicy.toAllowancePayload(
            action = action,
            reelsScopeLabel = reelsScope,
        )
    }

    val iconKey: String
    val titleText: String
    val bodyText: String
    val attemptLabel: String?

    when (action) {
        is RuntimeEnforcementAction.ShowAppBlockCard -> {
            attemptLabel = null
            when (action.reason) {
                AppBlockReason.FULL_BLOCK -> {
                    iconKey = FocusHarborIcons.APP_BLOCKER
                    titleText = stringResource(R.string.enforce_app_full_title)
                    bodyText = stringResource(R.string.enforce_app_full_body, action.appLabel)
                }
                AppBlockReason.LIMIT_REACHED -> {
                    iconKey = FocusHarborIcons.CLOCK
                    titleText = stringResource(R.string.enforce_app_limit_title)
                    bodyText = stringResource(
                        R.string.enforce_app_limit_body,
                        action.appLabel,
                        action.usedMinutes,
                        action.dailyLimitMinutes,
                    )
                }
                AppBlockReason.FOCUS_PROFILE -> {
                    iconKey = FocusHarborIcons.FOCUS_PROFILE
                    titleText = stringResource(R.string.enforce_profile_title)
                    val baseBody = if (!action.profileName.isNullOrBlank() && !action.profileEndTimeLabel.isNullOrBlank()) {
                        val endLabel = if (action.profileEndsTomorrow) {
                            stringResource(R.string.enforce_profile_end_tomorrow, action.profileEndTimeLabel)
                        } else {
                            action.profileEndTimeLabel
                        }
                        stringResource(
                            R.string.enforce_profile_body,
                            action.profileName,
                            endLabel,
                            action.appLabel,
                        )
                    } else {
                        stringResource(R.string.enforce_profile_body_fallback, action.appLabel)
                    }
                    bodyText = if (action.profileMutesNotifications) {
                        baseBody + stringResource(R.string.enforce_profile_notif_muted)
                    } else {
                        baseBody
                    }
                }
            }
        }
        is RuntimeEnforcementAction.ShowReelsBlockCard -> {
            if (!action.countsTowardLock) {
                iconKey = "message"
                titleText = stringResource(R.string.enforce_yt_comments_title)
                bodyText = stringResource(R.string.enforce_yt_comments_body)
                attemptLabel = null
            } else {
                iconKey = FocusHarborIcons.REELS_SHORTS
                val surfaceTitle = localizedSurfaceLabel(action.surface)
                titleText = stringResource(R.string.enforce_reels_paused_title, surfaceTitle)
                bodyText = if (action.isFullAppBlock) {
                    stringResource(R.string.enforce_tiktok_paused_body)
                } else {
                    stringResource(R.string.enforce_reels_paused_body, action.appLabel)
                }
                attemptLabel = action.attemptNumber?.let { n ->
                    stringResource(R.string.enforce_attempt_counter, n, action.maxAttempts)
                }
            }
        }
        else -> return
    }

    val pinButtonLabel = when (allowancePayload?.sourceAction) {
        PauseAllowanceRepository.SOURCE_APP_BLOCKER -> stringResource(R.string.enforce_unlock_with_pin)
        PauseAllowanceRepository.SOURCE_FOCUS_PROFILE,
        PauseAllowanceRepository.SOURCE_REELS_SHORTS -> stringResource(R.string.enforce_bypass_with_pin)
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                    }
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp)
            .testTag("enforcement_block_card"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (action is RuntimeEnforcementAction.ShowAppBlockCard) {
                AppIcon(
                    packageName = action.packageName,
                    size = 84.dp,
                    cornerRadius = 26.dp,
                    fallbackAbbr = action.appLabel.take(2).uppercase(),
                    contentDescription = action.appLabel,
                    modifier = Modifier.testTag("enforcement_block_app_icon"),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(colors.protectionOffBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    FocusHarborIcon(
                        key = iconKey,
                        contentDescription = null,
                        size = 44.dp,
                        tint = colors.protectionOffGlyph,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = titleText,
                style = typography.h2.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 27.sp,
                ),
                color = colors.primaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 300.dp),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = bodyText,
                style = typography.sm.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 19.6.sp,
                ),
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 280.dp),
            )

            if (attemptLabel != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = attemptLabel,
                    style = typography.xs.copy(fontWeight = FontWeight.Bold),
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("enforcement_block_attempt_label"),
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (allowancePayload != null && pinButtonLabel != null) {
                    Button(
                        onClick = { onUnlockOrBypassPin(allowancePayload) },
                        enabled = actionsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enforcement_block_primary_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Text(
                            text = pinButtonLabel,
                            style = typography.btn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = onGotIt,
                        enabled = actionsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("enforcement_block_secondary_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.outline),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.enforce_got_it),
                            style = typography.btn,
                            color = colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Button(
                        onClick = onGotIt,
                        enabled = actionsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enforcement_block_primary_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.enforce_got_it),
                            style = typography.btn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen high-contrast non-dismissible 10-second Hard Lock screen (`02_AppFlow.md` §3d & §4,
 * `03_UI_Spec.md` §8, `app.css` L470–477 & L572–578). Zero skip or dismiss controls exist.
 */
@Composable
fun EnforcementHardLockOverlay(
    action: RuntimeEnforcementAction.ShowHardLock,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val backgroundColor = if (colors.isDark) Color(0xFF2E4A37) else FocusHarborPalette.PrimaryForestLight
    val textColor = FocusHarborPalette.PrimaryTextDark

    val titleText = if (action.triggeredBySafetyMode) {
        stringResource(R.string.enforce_hardlock_title_safety)
    } else {
        stringResource(R.string.enforce_hardlock_title_reels)
    }
    val bodyText = if (action.triggeredBySafetyMode) {
        stringResource(R.string.enforce_hardlock_body_safety)
    } else {
        stringResource(R.string.enforce_hardlock_body_reels)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent()
                    }
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .testTag("enforcement_hardlock_screen"),
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FocusHarborIcon(
                key = FocusHarborIcons.PROTECTION_OFF,
                contentDescription = null,
                size = 44.dp,
                tint = textColor.copy(alpha = 0.9f),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = action.remainingSeconds.coerceAtLeast(0).toString(),
                style = typography.lockScreenTime.copy(
                    fontFamily = typography.numericFamily,
                    fontSize = 150.sp,
                    lineHeight = 150.sp,
                    letterSpacing = (-6).sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                ),
                color = textColor,
                modifier = Modifier.testTag("enforcement_hardlock_countdown"),
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = titleText,
                style = typography.h2.copy(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold),
                color = textColor,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = bodyText,
                style = typography.sm.copy(fontSize = 13.5.sp, lineHeight = 18.9.sp),
                color = textColor.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 270.dp),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 44.dp)
                .alpha(0.65f)
                .testTag("enforcement_hardlock_no_dismiss"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            FocusHarborIcon(
                key = FocusHarborIcons.LOCK_SCREEN_LOCK,
                contentDescription = null,
                size = 14.dp,
                tint = textColor,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.enforce_hardlock_no_dismiss),
                style = typography.sub.copy(fontSize = 12.sp),
                color = textColor,
            )
        }
    }
}

@Composable
private fun localizedSurfaceLabel(surface: DetectedSurface): String = when (surface) {
    DetectedSurface.FACEBOOK_SHORT_VIDEO -> stringResource(R.string.enforce_surface_fb_short)
    DetectedSurface.FACEBOOK_FULL_VIDEO -> stringResource(R.string.enforce_surface_fb_full)
    DetectedSurface.FACEBOOK_STORIES -> stringResource(R.string.enforce_surface_fb_stories)
    DetectedSurface.FACEBOOK_LITE_SHORT_VIDEO -> stringResource(R.string.enforce_surface_fbl_short)
    DetectedSurface.FACEBOOK_LITE_FULL_VIDEO -> stringResource(R.string.enforce_surface_fbl_full)
    DetectedSurface.INSTAGRAM_REELS -> stringResource(R.string.enforce_surface_ig_reels)
    DetectedSurface.INSTAGRAM_STORIES -> stringResource(R.string.enforce_surface_ig_stories)
    DetectedSurface.YOUTUBE_SHORTS -> stringResource(R.string.enforce_surface_yt_shorts)
    DetectedSurface.YOUTUBE_COMMENTS -> stringResource(R.string.enforce_yt_comments_title)
    DetectedSurface.TIKTOK_FULL -> stringResource(R.string.enforce_surface_tiktok)
}
