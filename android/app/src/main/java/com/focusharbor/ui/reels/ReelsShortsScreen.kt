package com.focusharbor.ui.reels

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusharbor.R
import com.focusharbor.platform.AccessibilityBlockingGuard
import com.focusharbor.platform.AccessibilityGateState
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.service.accessibility.ReelsShortsConfigParser
import com.focusharbor.ui.components.AppIcon
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Reels & Shorts settings screen (`02_AppFlow.md` §4, `03_UI_Spec.md` §7.12, `views2.js` L241–254).
 *
 * - Groups appear strictly in order: Facebook -> Facebook Lite -> Instagram -> YouTube -> TikTok,
 *   filtered to installed apps via [InstalledPackageChecker].
 * - Mandatory rows render as the prototype's non-switchable "Always" lock pill.
 * - Optional rows render switches that persist `reelsShortsToggles` JSON to Room immediately.
 * - Prototype "Try it" button is omitted (`02_AppFlow.md` §0b).
 */
@Composable
fun ReelsShortsRouteScreen(
    reelsShortsTogglesJson: String?,
    environment: ProtectionEnvironmentStatus,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenProtectionSetupAccessibility: () -> Unit,
    onToggleOptionalSurface: (ReelsSurfaceRowKey, Boolean) -> Unit,
    protectionEnabled: Boolean = true,
    protectionTemporarilyPaused: Boolean = false,
    temporaryBypassActive: Boolean = false,
    onRequestTemporaryBypass: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var installedPackages by remember { mutableStateOf<Set<String>>(emptySet()) }
    var packagesLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        installedPackages = withContext(Dispatchers.IO) {
            InstalledPackageChecker.queryInstalledReelsPackages(context.packageManager)
        }
        packagesLoaded = true
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                coroutineScope.launch {
                    installedPackages = withContext(Dispatchers.IO) {
                        InstalledPackageChecker.queryInstalledReelsPackages(context.packageManager)
                    }
                    packagesLoaded = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val toggles = remember(reelsShortsTogglesJson) {
        ReelsShortsConfigParser.parseToggles(reelsShortsTogglesJson)
    }
    val groups = remember(toggles, installedPackages) {
        ReelsShortsUiBuilder.buildGroups(toggles = toggles, installedPackages = installedPackages)
    }

    val gateState = AccessibilityBlockingGuard.classifyAccessibilityState(environment)
    val isOperational = gateState == AccessibilityGateState.OPERATIONAL

    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val typography = FocusHarborTheme.typography

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Subhead: Back button · vertical-video glyph + Reels & Shorts · Status badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = metrics.screenHorizontalPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, colors.outline, RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.ACTION_BACK,
                    contentDescription = stringResource(R.string.setup_back),
                    size = 18.dp,
                    tint = colors.primaryText,
                )
            }

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.REELS_SHORTS,
                    contentDescription = null,
                    size = 20.dp,
                    tint = colors.forestText,
                )
                Text(
                    text = stringResource(R.string.reels_title),
                    style = typography.h3,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            ReelsHeaderStatusBadge(isOperational = isOperational)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.screenHorizontalPadding)
                .padding(bottom = contentPadding.calculateBottomPadding()),
        ) {
            if (!isOperational) {
                ReelsAccessibilityBlockingBanner(
                    onOpenSetup = onOpenProtectionSetupAccessibility,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            ReelsThreeStrikeInfoBanner()

            if (protectionEnabled && !protectionTemporarilyPaused && isOperational && groups.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRequestTemporaryBypass,
                    enabled = !temporaryBypassActive,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reels_temporary_bypass"),
                ) {
                    Text(
                        text = stringResource(
                            if (temporaryBypassActive) R.string.allowance_bypass_active
                            else R.string.allowance_bypass_button,
                        ),
                        style = typography.sm.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(
                    text = stringResource(R.string.reels_bypass_hard_lock_note),
                    style = typography.xs.copy(lineHeight = 15.5.sp),
                    color = colors.secondaryText,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            if (packagesLoaded && groups.isEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(metrics.cardCornerRadius),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.reels_no_apps_title),
                            style = typography.h3.copy(fontSize = 14.5.sp),
                            color = colors.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.reels_no_apps_body),
                            style = typography.xs.copy(lineHeight = 16.5.sp),
                            color = colors.secondaryText,
                        )
                    }
                }
            } else {
                groups.forEach { groupUi ->
                    val installedPackageName = remember(groupUi.group, installedPackages) {
                        ReelsShortsUiBuilder.resolveInstalledPackageName(
                            group = groupUi.group,
                            installedPackages = installedPackages,
                        )
                    }
                    ReelsGroupSectionHeader(group = groupUi.group)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(metrics.cardCornerRadius),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            groupUi.rows.forEachIndexed { index, rowUi ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = colors.outline.copy(alpha = 0.55f),
                                        thickness = 1.dp,
                                    )
                                }
                                ReelsSurfaceRow(
                                    group = groupUi.group,
                                    installedPackageName = installedPackageName,
                                    row = rowUi,
                                    onToggle = {
                                        if (!rowUi.isMandatory) {
                                            onToggleOptionalSurface(rowUi.rowKey, !rowUi.enabled)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.reels_footer_note),
                style = typography.xs.copy(lineHeight = 16.5.sp),
                color = colors.secondaryText,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun ReelsHeaderStatusBadge(
    isOperational: Boolean,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    val tint = if (isOperational) colors.success else colors.warning
    val bg = tint.copy(alpha = if (isOperational) 0.14f else 0.16f)
    val iconKey = if (isOperational) FocusHarborIcons.ACTION_CHECK else FocusHarborIcons.STATE_WARNING
    val label = if (isOperational) {
        stringResource(R.string.setup_badge_active)
    } else {
        stringResource(R.string.setup_badge_perm_required)
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FocusHarborIcon(
            key = iconKey,
            contentDescription = null,
            size = 12.dp,
            tint = tint,
        )
        Text(
            text = label,
            style = typography.tinyLabel.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.sp,
                lineHeight = 13.sp,
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun ReelsAccessibilityBlockingBanner(
    onOpenSetup: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val bannerBg = colors.error.copy(alpha = 0.10f).compositeOver(colors.surface)
    val bannerBorder = colors.error.copy(alpha = 0.35f)
    val shape = RoundedCornerShape(14.dp)

    val message = stringResource(R.string.reels_error_banner_body)
    val actionLabel = stringResource(R.string.action_fix_in_setup)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bannerBg)
            .border(1.dp, bannerBorder, shape)
            .clickable(onClick = onOpenSetup)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        FocusHarborIcon(
            key = FocusHarborIcons.STATE_WARNING,
            contentDescription = null,
            size = 16.dp,
            tint = colors.error,
            modifier = Modifier.padding(top = 1.dp),
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.primaryText)) {
                    append(message)
                }
                append(" ")
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = colors.forestText)) {
                    append(actionLabel)
                }
            },
            style = typography.sm.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ReelsThreeStrikeInfoBanner() {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val bannerBg = colors.info.copy(alpha = 0.10f).compositeOver(colors.surface)
    val bannerBorder = colors.info.copy(alpha = 0.35f)
    val shape = RoundedCornerShape(14.dp)

    val prefix = stringResource(R.string.reels_info_prefix)
    val boldPart = stringResource(R.string.reels_info_bold)
    val suffix = stringResource(R.string.reels_info_suffix)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bannerBg)
            .border(1.dp, bannerBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        FocusHarborIcon(
            key = "info",
            contentDescription = null,
            size = 16.dp,
            tint = colors.info,
            modifier = Modifier.padding(top = 1.dp),
        )
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.primaryText)) {
                    append(prefix)
                    append(" ")
                }
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = colors.primaryText)) {
                    append(boldPart)
                }
                withStyle(SpanStyle(color = colors.primaryText)) {
                    append(" ")
                    append(suffix)
                }
            },
            style = typography.sm.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ReelsGroupSectionHeader(
    group: ReelsGroupId,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, end = 2.dp, top = 18.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = group.brandName,
            style = typography.hubCardTitle.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.5.sp,
            ),
            color = colors.primaryText,
        )
        if (group.hasSeparateAppLabel) {
            Text(
                text = stringResource(R.string.reels_separate_app),
                style = typography.xs.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                ),
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun ReelsSurfaceRow(
    group: ReelsGroupId,
    installedPackageName: String?,
    row: ReelsSurfaceRowUi,
    onToggle: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    val rowModifier = if (row.isMandatory) {
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIcon(
            packageName = installedPackageName,
            size = 38.dp,
            cornerRadius = 11.dp,
            fallbackAbbr = group.avatarAbbr,
            fallbackColorArgb = group.avatarColorArgb,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val suffix = row.rowKey.titleSuffix
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.primaryText)) {
                        append(row.rowKey.title)
                    }
                    if (!suffix.isNullOrBlank()) {
                        append(" ")
                        withStyle(
                            SpanStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = colors.secondaryText,
                            ),
                        ) {
                            append(suffix)
                        }
                    }
                },
                style = typography.sm.copy(fontSize = 13.sp, lineHeight = 17.sp),
            )
            Text(
                text = stringResource(row.rowKey.descriptionRes),
                style = typography.xs.copy(lineHeight = 15.5.sp),
                color = colors.secondaryText,
            )
        }

        if (row.isMandatory) {
            ReelsMandatoryAlwaysPill()
        } else {
            ReelsCapsuleSwitch(
                checked = row.enabled,
                onClick = onToggle,
            )
        }
    }
}

@Composable
private fun ReelsMandatoryAlwaysPill() {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(colors.success.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FocusHarborIcon(
            key = FocusHarborIcons.STATUS_DNS_LOCK,
            contentDescription = null,
            size = 12.dp,
            tint = colors.success,
        )
        Text(
            text = stringResource(R.string.reels_badge_always),
            style = typography.tinyLabel.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.sp,
                lineHeight = 13.sp,
            ),
            color = colors.success,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun ReelsCapsuleSwitch(
    checked: Boolean,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primarySage else colors.outline,
        label = "reels_toggle_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        label = "reels_toggle_thumb",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(trackColor)
            .semantics {
                role = Role.Switch
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset, y = 3.dp)
                .size(20.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}
