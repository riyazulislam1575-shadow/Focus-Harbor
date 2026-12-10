package com.focusharbor.ui.settings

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusharbor.R
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.security.PinModalUnlockPolicy
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme

@Composable
fun SettingsRouteScreen(
    preferences: AppPreferencesEntity,
    environment: ProtectionEnvironmentStatus,
    contentPadding: PaddingValues,
    onOpenProtectionOverview: () -> Unit,
    onOpenPauseAllowance: () -> Unit,
    onOpenCommitmentSecurity: () -> Unit,
    onToggleSplashAnimation: (Boolean) -> Unit,
    onShowComingSoon: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val typography = FocusHarborTheme.typography

    val themeLabel = when (preferences.theme) {
        "dark" -> stringResource(R.string.settings_theme_dark)
        "system" -> stringResource(R.string.settings_theme_system)
        else -> stringResource(R.string.settings_theme_light)
    }
    val languageLabel = when (preferences.language) {
        "bn" -> stringResource(R.string.settings_lang_bn)
        "system" -> stringResource(R.string.settings_lang_system)
        else -> stringResource(R.string.settings_lang_en)
    }
    val isProtectionActive = preferences.protectionEnabled && environment.allVerificationChecksPass
    val protectionBadgeLabel = if (isProtectionActive) {
        stringResource(R.string.setup_badge_active)
    } else {
        stringResource(R.string.badge_off)
    }
    val adultBadgeLabel = if (preferences.nsfwDetectionEnabled) {
        stringResource(R.string.setup_badge_active)
    } else {
        stringResource(R.string.badge_off)
    }

    val titleProtSettings = stringResource(R.string.settings_row_prot_settings)
    val titleAdult = stringResource(R.string.settings_row_adult)
    val titleStudy = stringResource(R.string.settings_row_study)
    val titleAppearance = stringResource(R.string.settings_row_appearance)
    val titleLanguage = stringResource(R.string.settings_row_language)
    val titleNotifications = stringResource(R.string.settings_row_notifications)
    val titleDashboard = stringResource(R.string.settings_row_dashboard)
    val titleHub = stringResource(R.string.settings_row_hub)
    val titlePermissions = stringResource(R.string.settings_row_permissions)
    val titleDataStorage = stringResource(R.string.settings_row_data_storage)
    val titlePrivacy = stringResource(R.string.settings_row_privacy)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.screen_settings).uppercase(),
                style = typography.tinyLabel,
                color = colors.secondaryText,
            )
            Text(
                text = stringResource(R.string.app_name),
                style = typography.h2,
                color = colors.primaryText,
            )
        }

        // Section 1: Protection
        SettingsSectionLabel(stringResource(R.string.settings_sec_protection))
        SettingsGroupCard {
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_PROTECTION_OVERVIEW,
                title = stringResource(R.string.settings_row_overview),
                subtitle = stringResource(R.string.settings_row_overview_sub),
                trailingBadge = protectionBadgeLabel,
                trailingBadgePositive = isProtectionActive,
                onClick = onOpenProtectionOverview,
            )
            SettingsDivider()
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_PROTECTION_SETTINGS,
                title = titleProtSettings,
                subtitle = stringResource(R.string.settings_row_prot_settings_sub),
                onClick = { onShowComingSoon(titleProtSettings) },
            )
            SettingsDivider()
            SettingsActionRow(
                iconKey = FocusHarborIcons.TIMER,
                title = stringResource(R.string.settings_row_pause_allowance),
                subtitle = stringResource(R.string.settings_row_pause_allowance_sub),
                onClick = onOpenPauseAllowance,
            )
            SettingsDivider()
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_ADULT_CONTENT,
                title = titleAdult,
                subtitle = stringResource(R.string.settings_row_adult_sub),
                trailingBadge = adultBadgeLabel,
                trailingBadgePositive = preferences.nsfwDetectionEnabled,
                onClick = { onShowComingSoon(titleAdult) },
            )
        }

        // Section 2: Productivity
        SettingsSectionLabel(stringResource(R.string.settings_sec_productivity))
        SettingsGroupCard {
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_STUDY,
                title = titleStudy,
                subtitle = stringResource(R.string.settings_row_study_sub),
                onClick = { onShowComingSoon(titleStudy) },
            )
        }

        // Section 3: App Experience
        SettingsSectionLabel(stringResource(R.string.settings_sec_experience))
        SettingsGroupCard {
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_APPEARANCE,
                title = titleAppearance,
                subtitle = null,
                trailingValue = themeLabel,
                onClick = { onShowComingSoon(titleAppearance) },
            )
            SettingsDivider()
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_LANGUAGE,
                title = titleLanguage,
                subtitle = null,
                trailingValue = languageLabel,
                onClick = { onShowComingSoon(titleLanguage) },
            )
            SettingsDivider()
            SettingsSwitchRow(
                iconKey = "zap",
                title = stringResource(R.string.settings_row_splash),
                subtitle = stringResource(R.string.settings_row_splash_sub),
                checked = preferences.splashAnimationEnabled,
                onCheckedChange = onToggleSplashAnimation,
            )
            SettingsDivider()
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_NOTIFICATIONS,
                title = titleNotifications,
                subtitle = stringResource(R.string.settings_row_notifications_sub),
                onClick = { onShowComingSoon(titleNotifications) },
            )
            SettingsDivider()
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_DASHBOARD,
                title = titleDashboard,
                subtitle = stringResource(R.string.settings_row_dashboard_sub),
                onClick = { onShowComingSoon(titleDashboard) },
            )
            SettingsDivider()
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_CUSTOMIZE_HUB,
                title = titleHub,
                subtitle = stringResource(R.string.settings_row_hub_sub),
                onClick = { onShowComingSoon(titleHub) },
            )
        }

        // Section 4: Account & Security
        SettingsSectionLabel(stringResource(R.string.settings_sec_account_security))
        SettingsGroupCard {
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_PERMISSIONS,
                title = titlePermissions,
                subtitle = stringResource(R.string.settings_row_permissions_sub),
                onClick = { onShowComingSoon(titlePermissions) },
            )
            SettingsDivider()
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_COMMITMENT_SECURITY,
                title = stringResource(R.string.settings_row_commitment),
                subtitle = stringResource(R.string.settings_row_commitment_sub),
                onClick = onOpenCommitmentSecurity,
                modifier = Modifier.testTag("settings_row_commitment"),
            )
        }

        // Section 5: Data & Privacy
        SettingsSectionLabel(stringResource(R.string.settings_sec_data_privacy))
        SettingsGroupCard {
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_DATA_STORAGE,
                title = titleDataStorage,
                subtitle = stringResource(R.string.settings_row_data_storage_sub),
                onClick = { onShowComingSoon(titleDataStorage) },
            )
            SettingsDivider()
            SettingsActionRow(
                iconKey = FocusHarborIcons.SETTINGS_PRIVACY_POLICY,
                title = titlePrivacy,
                subtitle = stringResource(R.string.settings_row_privacy_sub),
                onClick = { onShowComingSoon(titlePrivacy) },
            )
        }

        Spacer(modifier = Modifier.height(metrics.spacingUnit))
    }
}

@Composable
fun CommitmentSecurityRouteScreen(
    preferences: AppPreferencesEntity,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onSetOrChangePin: () -> Unit,
    onToggleBiometricUnlock: (Boolean) -> Unit,
    onSelectUnlockFirstMethod: (String) -> Unit,
    onForgotPin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val isPinSet = !preferences.pinHash.isNullOrBlank()
    val currentFirstMethod = PinModalUnlockPolicy.normalizeFirstMethod(preferences.pinUnlockFirstMethod)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Sub-screen header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, colors.outline, RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack)
                    .testTag("cs_back_btn"),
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
                text = stringResource(R.string.cs_title),
                style = typography.h3,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Phase 4 deferred placeholders (kept non-interactive until Tasks 2.7 / 4.2 / 4.3)
            SettingsGroupCard {
                SettingsStaticInfoRow(
                    iconKey = FocusHarborIcons.SETTINGS_COMMITMENT_SECURITY,
                    title = stringResource(R.string.cs_uninstall_title),
                    subtitle = stringResource(R.string.cs_uninstall_sub),
                    badge = stringResource(R.string.cs_badge_phase4),
                )
                SettingsDivider()
                SettingsStaticInfoRow(
                    iconKey = FocusHarborIcons.NAV_FOCUS,
                    title = stringResource(R.string.cs_commitment_title),
                    subtitle = stringResource(R.string.cs_commitment_sub),
                    badge = stringResource(R.string.cs_badge_phase4),
                )
            }

            // Self-Lock PIN + Biometric unlock + First unlock method + Forgot PIN
            SettingsSectionLabel(stringResource(R.string.cs_self_lock_pin_title))
            SettingsGroupCard {
                SettingsActionRow(
                    iconKey = "key-round",
                    title = stringResource(R.string.cs_self_lock_pin_title),
                    subtitle = if (isPinSet) {
                        stringResource(R.string.cs_self_lock_pin_set)
                    } else {
                        stringResource(R.string.cs_self_lock_pin_unset)
                    },
                    onClick = onSetOrChangePin,
                    modifier = Modifier.testTag("cs_self_lock_pin_row"),
                )
                SettingsDivider()
                SettingsSwitchRow(
                    iconKey = "fingerprint",
                    title = stringResource(R.string.cs_biometric_title),
                    subtitle = stringResource(R.string.cs_biometric_sub),
                    checked = preferences.fingerprintUnlockEnabled,
                    onCheckedChange = onToggleBiometricUnlock,
                    switchTag = "cs_biometric_switch",
                )
                SettingsDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.cs_unlock_first_title),
                        style = typography.tinyLabel,
                        color = colors.secondaryText,
                    )

                    UnlockMethodRadioOption(
                        title = stringResource(R.string.cs_unlock_first_pin),
                        subtitle = stringResource(R.string.cs_unlock_first_pin_sub),
                        selected = currentFirstMethod == PinModalUnlockPolicy.METHOD_PIN,
                        onSelect = { onSelectUnlockFirstMethod(PinModalUnlockPolicy.METHOD_PIN) },
                        modifier = Modifier.testTag("cs_first_method_pin"),
                    )

                    UnlockMethodRadioOption(
                        title = stringResource(R.string.cs_unlock_first_biometric),
                        subtitle = stringResource(R.string.cs_unlock_first_biometric_sub),
                        selected = currentFirstMethod == PinModalUnlockPolicy.METHOD_BIOMETRIC,
                        onSelect = { onSelectUnlockFirstMethod(PinModalUnlockPolicy.METHOD_BIOMETRIC) },
                        modifier = Modifier.testTag("cs_first_method_biometric"),
                    )

                    Text(
                        text = stringResource(R.string.cs_unlock_first_helper),
                        style = typography.xs,
                        color = colors.secondaryText,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                SettingsDivider()
                SettingsActionRow(
                    iconKey = FocusHarborIcons.ACTION_RECHECK,
                    title = stringResource(R.string.cs_forgot_pin_title),
                    subtitle = stringResource(R.string.cs_forgot_pin_sub),
                    onClick = onForgotPin,
                    modifier = Modifier.testTag("cs_forgot_pin_row"),
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.elevatedSurface,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = stringResource(R.string.cs_single_pin_note),
                    style = typography.xs,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                )
            }
        }
    }
}

@Composable
private fun UnlockMethodRadioOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onSelect,
            ),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) colors.primarySage.copy(alpha = 0.14f) else colors.elevatedSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primarySage else colors.outline.copy(alpha = 0.6f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(
                    selectedColor = colors.forestText,
                    unselectedColor = colors.secondaryText,
                ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = typography.sm.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                )
                Text(
                    text = subtitle,
                    style = typography.xs,
                    color = colors.secondaryText,
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(label: String) {
    Text(
        text = label.uppercase(),
        style = FocusHarborTheme.typography.tinyLabel,
        color = FocusHarborTheme.colors.secondaryText,
        modifier = Modifier.padding(horizontal = 2.dp),
    )
}

@Composable
private fun SettingsGroupCard(
    content: @Composable () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = FocusHarborTheme.colors.outline.copy(alpha = 0.45f),
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 14.dp),
    )
}

@Composable
private fun SettingsActionRow(
    iconKey: String,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingValue: String? = null,
    trailingBadge: String? = null,
    trailingBadgePositive: Boolean = false,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsIconBadge(iconKey = iconKey)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = typography.sm.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = typography.xs,
                    color = colors.secondaryText,
                )
            }
        }
        if (!trailingBadge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (trailingBadgePositive) {
                    colors.success.copy(alpha = 0.14f)
                } else {
                    colors.elevatedSurface
                },
            ) {
                Text(
                    text = trailingBadge,
                    style = typography.tinyLabel.copy(fontSize = 10.sp),
                    color = if (trailingBadgePositive) colors.success else colors.secondaryText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        if (!trailingValue.isNullOrBlank()) {
            Text(
                text = trailingValue,
                style = typography.xs,
                color = colors.secondaryText,
            )
        }
        FocusHarborIcon(
            key = FocusHarborIcons.CHEVRON_RIGHT,
            contentDescription = null,
            size = 16.dp,
            tint = colors.secondaryText,
        )
    }
}

@Composable
private fun SettingsStaticInfoRow(
    iconKey: String,
    title: String,
    subtitle: String,
    badge: String,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsIconBadge(iconKey = iconKey)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = typography.sm.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
            Text(
                text = subtitle,
                style = typography.xs,
                color = colors.secondaryText,
            )
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.elevatedSurface,
            border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
        ) {
            Text(
                text = badge,
                style = typography.tinyLabel.copy(fontSize = 10.sp),
                color = colors.secondaryText,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    iconKey: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String? = null,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingsIconBadge(iconKey = iconKey)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = typography.sm.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
            Text(
                text = subtitle,
                style = typography.xs,
                color = colors.secondaryText,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTag != null) Modifier.testTag(switchTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (colors.isDark) colors.background else colors.surface,
                checkedTrackColor = colors.primarySage,
                uncheckedTrackColor = colors.elevatedSurface,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }
}

@Composable
private fun SettingsIconBadge(iconKey: String) {
    val colors = FocusHarborTheme.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.elevatedSurface),
        contentAlignment = Alignment.Center,
    ) {
        FocusHarborIcon(
            key = iconKey,
            contentDescription = null,
            size = 18.dp,
            tint = colors.forestText,
        )
    }
}
