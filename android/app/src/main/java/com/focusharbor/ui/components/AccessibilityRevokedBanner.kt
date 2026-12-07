package com.focusharbor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusharbor.R
import com.focusharbor.platform.AccessibilityBlockingGuard
import com.focusharbor.platform.AccessibilityGateState
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme

/**
 * Shared fail-safe blocking banner (`06_Plan.md` Task 1.8, `02_AppFlow.md` §20, `views2.js` L248 & L272).
 * Shown on blocking-dependent screens whenever Accessibility is revoked or granted-but-stopped (`accDead`).
 */
@Composable
fun AccessibilityRevokedBanner(
    environment: ProtectionEnvironmentStatus,
    onFixAction: (AccessibilityGateState) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gateState = AccessibilityBlockingGuard.classifyAccessibilityState(environment)
    if (gateState == AccessibilityGateState.OPERATIONAL) return

    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    val title = stringResource(R.string.banner_blocking_not_working_title)
    val body = when (gateState) {
        AccessibilityGateState.PERMISSION_REVOKED -> stringResource(R.string.banner_acc_revoked_body)
        AccessibilityGateState.SERVICE_STOPPED -> stringResource(R.string.banner_acc_stopped_body)
        AccessibilityGateState.OPERATIONAL -> ""
    }
    val actionText = when (gateState) {
        AccessibilityGateState.PERMISSION_REVOKED -> stringResource(R.string.action_fix_in_setup)
        AccessibilityGateState.SERVICE_STOPPED -> stringResource(R.string.action_fix_now)
        AccessibilityGateState.OPERATIONAL -> ""
    }

    val bannerBg = colors.error.copy(alpha = 0.10f).compositeOver(colors.surface)
    val bannerBorder = colors.error.copy(alpha = 0.35f)
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bannerBg)
            .border(1.dp, bannerBorder, shape)
            .clickable { onFixAction(gateState) }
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
                    append(title)
                }
                append(" ")
                withStyle(SpanStyle(color = colors.primaryText)) {
                    append(body)
                }
                append(" ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.forestText)) {
                    append(actionText)
                }
            },
            style = typography.sm.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
            modifier = Modifier.weight(1f),
        )
    }
}
