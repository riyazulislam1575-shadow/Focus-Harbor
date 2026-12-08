package com.focusharbor.ui.health

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusharbor.R
import com.focusharbor.platform.AccessibilityBlockingGuard
import com.focusharbor.platform.AccessibilityGateState
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.platform.ProtectionStatusChecker
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme

/**
 * Protection Health destination (`route = "health"`, `02_AppFlow.md` §15, `views3.js` L335–355).
 * Surfaces live Private DNS, Accessibility (revoked vs stopped-by-system), Display-over-apps,
 * and Main Protection status + real OS repair links until Task 4.2b expands all 7 components.
 */
@Composable
fun ProtectionHealthRouteScreen(
    protectionEnabled: Boolean,
    environment: ProtectionEnvironmentStatus,
    contentBottomPadding: PaddingValues,
    onBack: () -> Unit,
    onRecheck: () -> Unit,
    onRepairAccessibility: () -> Unit,
    onOpenSetupStep: (Int) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val context = LocalContext.current

    val dnsStatus = environment.dnsStatus
    val dnsFailing = dnsStatus == ProtectionEnvironmentStatus.DnsStatus.NOT_SET
    val accGate = AccessibilityBlockingGuard.classifyAccessibilityState(environment)
    val accOk = accGate == AccessibilityGateState.OPERATIONAL
    val overlayOk = environment.displayOverOtherAppsGranted

    val failingCount = listOf(dnsFailing, !accOk, !overlayOk).count { it }
    val tier = when {
        dnsFailing || !accOk -> HealthTier.ERROR
        !overlayOk -> HealthTier.NEEDS_ATTENTION
        else -> HealthTier.HEALTHY
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Subhead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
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

            Text(
                text = stringResource(R.string.health_title),
                style = typography.h3,
                color = colors.primaryText,
            )

            Spacer(modifier = Modifier.size(34.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FocusHarborTheme.metrics.screenHorizontalPadding)
                .padding(bottom = contentBottomPadding.calculateBottomPadding()),
        ) {
            // Overview summary card (3-tier: Healthy / Needs attention / Error)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(FocusHarborTheme.metrics.cardCornerRadius),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val tierColor = when (tier) {
                        HealthTier.HEALTHY -> colors.success
                        HealthTier.NEEDS_ATTENTION -> colors.warning
                        HealthTier.ERROR -> colors.error
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tierColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        FocusHarborIcon(
                            key = FocusHarborIcons.HEALTH,
                            contentDescription = null,
                            size = 22.dp,
                            tint = tierColor,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (tier) {
                                HealthTier.HEALTHY -> stringResource(R.string.health_tier_healthy)
                                HealthTier.NEEDS_ATTENTION -> stringResource(R.string.health_tier_attention)
                                HealthTier.ERROR -> stringResource(R.string.health_tier_error)
                            },
                            style = typography.h3,
                            color = colors.primaryText,
                        )
                        Text(
                            text = if (failingCount == 0) {
                                stringResource(R.string.health_summary_ok)
                            } else {
                                stringResource(R.string.health_summary_issues, failingCount)
                            },
                            style = typography.xs,
                            color = colors.secondaryText,
                        )
                    }
                }
            }

            // Honest repair card specifically for Accessibility granted-but-stopped (`accDead`)
            if (accGate == AccessibilityGateState.SERVICE_STOPPED) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(FocusHarborTheme.metrics.cardCornerRadius),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.55f)),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.health_acc_stopped_title),
                                style = typography.sm.copy(fontWeight = FontWeight.Bold),
                                color = colors.primaryText,
                                modifier = Modifier.weight(1f),
                            )
                            HealthBadge(
                                label = stringResource(R.string.setup_badge_perm_required),
                                tint = colors.warning,
                                iconKey = FocusHarborIcons.STATE_WARNING,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.health_acc_repair_body),
                            style = typography.sm,
                            color = colors.secondaryText,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onRepairAccessibility,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryForest,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                FocusHarborIcon(
                                    key = FocusHarborIcons.QUICK_FIX,
                                    contentDescription = null,
                                    size = 15.dp,
                                    tint = Color.White,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.health_repair),
                                    style = typography.xs.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            OutlinedButton(
                                onClick = { ProtectionStatusChecker.openAccessibilitySettings(context) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.outline),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = stringResource(R.string.setup_open_settings),
                                    style = typography.xs.copy(fontWeight = FontWeight.Bold),
                                    color = colors.primaryText,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                FocusHarborIcon(
                                    key = FocusHarborIcons.ACTION_EXTERNAL,
                                    contentDescription = null,
                                    size = 14.dp,
                                    tint = colors.primaryText,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Core diagnostic rows
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(FocusHarborTheme.metrics.cardCornerRadius),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
            ) {
                Column {
                    HealthDiagnosticRow(
                        iconKey = FocusHarborIcons.SETUP_DNS,
                        title = stringResource(R.string.setup_step_private_dns),
                        subtitle = when (dnsStatus) {
                            ProtectionEnvironmentStatus.DnsStatus.NOT_CHECKED ->
                                stringResource(R.string.prot_status_dns_offline)
                            ProtectionEnvironmentStatus.DnsStatus.ACTIVE ->
                                stringResource(R.string.prot_status_dns_ok)
                            ProtectionEnvironmentStatus.DnsStatus.NOT_SET -> {
                                val host = environment.privateDnsHostname
                                if (host.isNullOrBlank()) {
                                    stringResource(R.string.setup_dns_current_auto)
                                } else {
                                    stringResource(R.string.setup_dns_current_value, host)
                                }
                            }
                        },
                        badgeLabel = when (dnsStatus) {
                            ProtectionEnvironmentStatus.DnsStatus.NOT_CHECKED ->
                                stringResource(R.string.health_badge_inactive)
                            ProtectionEnvironmentStatus.DnsStatus.ACTIVE ->
                                stringResource(R.string.setup_badge_active)
                            ProtectionEnvironmentStatus.DnsStatus.NOT_SET ->
                                stringResource(R.string.setup_badge_perm_required)
                        },
                        badgeTint = when (dnsStatus) {
                            ProtectionEnvironmentStatus.DnsStatus.NOT_CHECKED -> colors.secondaryText
                            ProtectionEnvironmentStatus.DnsStatus.ACTIVE -> colors.success
                            ProtectionEnvironmentStatus.DnsStatus.NOT_SET -> colors.warning
                        },
                        badgeIcon = when (dnsStatus) {
                            ProtectionEnvironmentStatus.DnsStatus.NOT_CHECKED -> null
                            ProtectionEnvironmentStatus.DnsStatus.ACTIVE -> FocusHarborIcons.ACTION_CHECK
                            ProtectionEnvironmentStatus.DnsStatus.NOT_SET -> FocusHarborIcons.STATE_WARNING
                        },
                        onClick = { onOpenSetupStep(2) },
                    )
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.55f))
                    HealthDiagnosticRow(
                        iconKey = FocusHarborIcons.SETUP_ACCESSIBILITY,
                        title = stringResource(R.string.setup_acc_title),
                        subtitle = when (accGate) {
                            AccessibilityGateState.OPERATIONAL -> stringResource(R.string.setup_acc_running)
                            AccessibilityGateState.SERVICE_STOPPED -> stringResource(R.string.setup_acc_stopped)
                            AccessibilityGateState.PERMISSION_REVOKED -> stringResource(R.string.setup_acc_not_granted)
                        },
                        badgeLabel = if (accOk) {
                            stringResource(R.string.setup_badge_active)
                        } else {
                            stringResource(R.string.setup_badge_perm_required)
                        },
                        badgeTint = if (accOk) colors.success else colors.warning,
                        badgeIcon = if (accOk) FocusHarborIcons.ACTION_CHECK else FocusHarborIcons.STATE_WARNING,
                        onClick = { onOpenSetupStep(4) },
                    )
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.55f))
                    HealthDiagnosticRow(
                        iconKey = FocusHarborIcons.SETUP_OVERLAY,
                        title = stringResource(R.string.setup_step_display_over),
                        subtitle = stringResource(R.string.health_overlay_sub),
                        badgeLabel = if (overlayOk) {
                            stringResource(R.string.setup_badge_active)
                        } else {
                            stringResource(R.string.setup_badge_perm_required)
                        },
                        badgeTint = if (overlayOk) colors.success else colors.warning,
                        badgeIcon = if (overlayOk) FocusHarborIcons.ACTION_CHECK else FocusHarborIcons.STATE_WARNING,
                        onClick = { onOpenSetupStep(3) },
                    )
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.55f))
                    HealthDiagnosticRow(
                        iconKey = FocusHarborIcons.PROTECTION_ON,
                        title = stringResource(R.string.health_main_protection),
                        subtitle = if (protectionEnabled && environment.allVerificationChecksPass) {
                            stringResource(R.string.health_main_on_sub)
                        } else {
                            stringResource(R.string.health_main_off_sub)
                        },
                        badgeLabel = if (protectionEnabled && environment.allVerificationChecksPass) {
                            stringResource(R.string.setup_badge_active)
                        } else {
                            stringResource(R.string.health_badge_inactive)
                        },
                        badgeTint = if (protectionEnabled && environment.allVerificationChecksPass) {
                            colors.success
                        } else {
                            colors.secondaryText
                        },
                        badgeIcon = if (protectionEnabled && environment.allVerificationChecksPass) {
                            FocusHarborIcons.ACTION_CHECK
                        } else {
                            null
                        },
                        onClick = onBack,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onRecheck,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.outline),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.ACTION_RECHECK,
                    contentDescription = null,
                    size = 16.dp,
                    tint = colors.forestText,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.health_recheck),
                    style = typography.sm.copy(fontWeight = FontWeight.Bold),
                    color = colors.primaryText,
                )
            }
        }
    }
}

private enum class HealthTier {
    HEALTHY,
    NEEDS_ATTENTION,
    ERROR,
}

@Composable
private fun HealthDiagnosticRow(
    iconKey: String,
    title: String,
    subtitle: String,
    badgeLabel: String,
    badgeTint: Color,
    badgeIcon: String?,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.primarySage.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            FocusHarborIcon(
                key = iconKey,
                contentDescription = null,
                size = 18.dp,
                tint = colors.forestText,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = typography.sm.copy(fontWeight = FontWeight.Bold),
                color = colors.primaryText,
            )
            Text(
                text = subtitle,
                style = typography.xs,
                color = colors.secondaryText,
            )
        }
        HealthBadge(label = badgeLabel, tint = badgeTint, iconKey = badgeIcon)
    }
}

@Composable
private fun HealthBadge(
    label: String,
    tint: Color,
    iconKey: String?,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (iconKey != null) {
            FocusHarborIcon(
                key = iconKey,
                contentDescription = null,
                size = 12.dp,
                tint = tint,
            )
        }
        Text(
            text = label,
            style = FocusHarborTheme.typography.xs.copy(fontWeight = FontWeight.Bold),
            color = tint,
        )
    }
}
