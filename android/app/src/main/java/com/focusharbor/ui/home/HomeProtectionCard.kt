package com.focusharbor.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusharbor.R
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.platform.TamperCause
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme
import com.focusharbor.ui.theme.STATUS_ROW_SHRINK_STEPS_SP

/**
 * Main Protection card + single-line status row (`views1.js` L103–112, `app.css` L261–269, L293–298)
 * and Tamper error alert banner (`views1.js` L113, `app.css` L154–160).
 */
@Composable
fun HomeProtectionSection(
    protectionEnabled: Boolean,
    tamperCause: TamperCause?,
    environment: ProtectionEnvironmentStatus,
    onToggleProtection: () -> Unit,
    onClickDnsStatus: () -> Unit,
    onClickPermissionsStatus: () -> Unit,
    onFixTamper: (TamperCause) -> Unit,
    protectionPaused: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HomeProtectionCard(
            protectionEnabled = protectionEnabled,
            protectionPaused = protectionPaused,
            environment = environment,
            onToggleProtection = onToggleProtection,
            onClickDnsStatus = onClickDnsStatus,
            onClickPermissionsStatus = onClickPermissionsStatus,
        )

        if (tamperCause != null && !protectionEnabled) {
            Spacer(modifier = Modifier.height(8.dp))
            TamperAlertBanner(
                cause = tamperCause,
                onFixNow = { onFixTamper(tamperCause) },
            )
        }
    }
}

@Composable
private fun HomeProtectionCard(
    protectionEnabled: Boolean,
    protectionPaused: Boolean,
    environment: ProtectionEnvironmentStatus,
    onToggleProtection: () -> Unit,
    onClickDnsStatus: () -> Unit,
    onClickPermissionsStatus: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val typography = FocusHarborTheme.typography

    val protectionActive = protectionEnabled && environment.allVerificationChecksPass && !protectionPaused
    val shape = RoundedCornerShape(metrics.cardCornerRadius)

    val badgeBackground by animateColorAsState(
        targetValue = when {
            protectionPaused -> colors.primarySage.copy(alpha = 0.26f)
            protectionActive -> colors.primaryForest
            else -> colors.protectionOffBackground
        },
        label = "prot_badge_bg",
    )
    val badgeTint by animateColorAsState(
        targetValue = when {
            protectionPaused -> colors.forestText
            protectionActive -> Color.White
            else -> colors.protectionOffGlyph
        },
        label = "prot_badge_fg",
    )

    val permsOk = environment.isAccessibilityOperational && environment.displayOverOtherAppsGranted

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = colors.glass,
        border = BorderStroke(1.dp, colors.glassBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleProtection),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    FocusHarborIcon(
                        key = when {
                            protectionPaused -> "pause"
                            protectionActive -> FocusHarborIcons.PROTECTION_ON
                            else -> FocusHarborIcons.PROTECTION_OFF
                        },
                        contentDescription = null,
                        size = 26.dp,
                        tint = badgeTint,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            protectionPaused -> stringResource(R.string.prot_card_title_paused)
                            protectionActive -> stringResource(R.string.prot_card_title_on)
                            else -> stringResource(R.string.prot_card_title_off)
                        },
                        style = typography.h3.copy(fontSize = 17.sp),
                        color = colors.primaryText,
                    )
                    Text(
                        text = when {
                            protectionPaused -> stringResource(R.string.prot_card_sub_paused)
                            protectionActive -> stringResource(R.string.prot_card_sub_on)
                            else -> stringResource(R.string.prot_card_sub_off)
                        },
                        style = typography.sm,
                        color = colors.secondaryText,
                    )
                }

                ProtectionCapsuleToggle(
                    checked = protectionActive,
                    onClick = onToggleProtection,
                )
            }

            HorizontalDivider(
                color = colors.outline.copy(alpha = 0.7f),
                modifier = Modifier.padding(vertical = 10.dp),
            )

            SingleLineStatusRow(
                environment = environment,
                permsOk = permsOk,
                onClickDns = onClickDnsStatus,
                onClickPermissions = onClickPermissionsStatus,
            )
        }
    }
}

@Composable
private fun ProtectionCapsuleToggle(
    checked: Boolean,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primarySage else colors.outline,
        label = "prot_toggle_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        label = "prot_toggle_thumb",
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

@Composable
private fun SingleLineStatusRow(
    environment: ProtectionEnvironmentStatus,
    permsOk: Boolean,
    onClickDns: () -> Unit,
    onClickPermissions: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val dnsLabel = when (environment.dnsStatus) {
        ProtectionEnvironmentStatus.DnsStatus.ACTIVE -> stringResource(R.string.prot_status_dns_ok)
        ProtectionEnvironmentStatus.DnsStatus.NOT_SET -> stringResource(R.string.prot_status_dns_bad)
        ProtectionEnvironmentStatus.DnsStatus.NOT_CHECKED -> stringResource(R.string.prot_status_dns_offline)
    }
    val dnsColor = when (environment.dnsStatus) {
        ProtectionEnvironmentStatus.DnsStatus.ACTIVE -> colors.success
        ProtectionEnvironmentStatus.DnsStatus.NOT_SET -> colors.warning
        ProtectionEnvironmentStatus.DnsStatus.NOT_CHECKED -> colors.secondaryText
    }
    val dnsIcon = when (environment.dnsStatus) {
        ProtectionEnvironmentStatus.DnsStatus.ACTIVE -> FocusHarborIcons.STATUS_DNS_LOCK
        ProtectionEnvironmentStatus.DnsStatus.NOT_SET -> FocusHarborIcons.STATE_WARNING
        ProtectionEnvironmentStatus.DnsStatus.NOT_CHECKED -> FocusHarborIcons.STATUS_DNS_LOCK
    }

    val permLabel = if (permsOk) {
        stringResource(R.string.prot_status_perm_ok)
    } else {
        stringResource(R.string.prot_status_perm_bad)
    }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val availableWidthPx = constraints.maxWidth
        val fixedDecorPx = with(density) { (14.dp + 5.dp + 12.dp + 14.dp + 5.dp).roundToPx() }
        val chosenStepSp = remember(dnsLabel, permLabel, availableWidthPx, typography.statusRow) {
            STATUS_ROW_SHRINK_STEPS_SP.firstOrNull { stepSp ->
                val style = typography.statusRowAtSize(stepSp)
                val dnsWidth = textMeasurer.measure(dnsLabel, style = style, maxLines = 1).size.width
                val permWidth = textMeasurer.measure(permLabel, style = style, maxLines = 1).size.width
                dnsWidth + permWidth + fixedDecorPx <= availableWidthPx
            } ?: STATUS_ROW_SHRINK_STEPS_SP.last()
        }
        val itemStyle = typography.statusRowAtSize(chosenStepSp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onClickDns),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FocusHarborIcon(
                    key = dnsIcon,
                    contentDescription = null,
                    size = 14.dp,
                    tint = dnsColor,
                )
                Text(
                    text = dnsLabel,
                    style = itemStyle,
                    color = dnsColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onClickPermissions),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FocusHarborIcon(
                    key = if (permsOk) FocusHarborIcons.ACTION_CHECK else FocusHarborIcons.STATE_WARNING,
                    contentDescription = null,
                    size = 14.dp,
                    tint = if (permsOk) colors.success else colors.warning,
                )
                Text(
                    text = permLabel,
                    style = itemStyle,
                    color = if (permsOk) colors.success else colors.warning,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TamperAlertBanner(
    cause: TamperCause,
    onFixNow: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    val causeTitle = when (cause) {
        TamperCause.DNS -> stringResource(R.string.tamper_banner_dns_title)
        TamperCause.ACCESSIBILITY -> stringResource(R.string.tamper_banner_acc_title)
        TamperCause.DISPLAY -> stringResource(R.string.tamper_banner_display_title)
    }
    val body = stringResource(R.string.tamper_banner_body)
    val fixLabel = stringResource(R.string.action_fix_now)

    val bannerBg = colors.error.copy(alpha = 0.10f).compositeOver(colors.surface)
    val bannerBorder = colors.error.copy(alpha = 0.35f)
    val bannerShape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(bannerShape)
            .background(bannerBg)
            .border(1.dp, bannerBorder, bannerShape)
            .clickable(onClick = onFixNow)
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
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = colors.primaryText)) {
                    append(causeTitle)
                }
                append(" ")
                withStyle(SpanStyle(color = colors.primaryText)) {
                    append(body)
                }
                append(" ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.forestText)) {
                    append(fixLabel)
                }
            },
            style = typography.sm.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
            modifier = Modifier.weight(1f),
        )
    }
}
