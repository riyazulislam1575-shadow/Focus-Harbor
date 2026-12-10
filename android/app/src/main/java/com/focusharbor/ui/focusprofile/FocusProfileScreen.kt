package com.focusharbor.ui.focusprofile

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusharbor.FocusHarborApplication
import com.focusharbor.R
import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.repository.ScheduleRepository
import com.focusharbor.data.repository.WeekOrder
import com.focusharbor.platform.InstalledAppsResolver
import com.focusharbor.platform.LaunchableAppInfo
import com.focusharbor.ui.components.AppIcon
import com.focusharbor.ui.components.WheelDatePickerDialog
import com.focusharbor.ui.components.WheelTimePickerDialog
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Year
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Focus Profile list & edit sheet screen (`02_AppFlow.md` §7, `03_UI_Spec.md` §7.3,
 * `views2.js` L304-320, `actions.js` L245-310).
 */
@Composable
fun FocusProfileRouteScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onShowToast: (String) -> Unit,
    protectionEnabled: Boolean = true,
    protectionTemporarilyPaused: Boolean = false,
    accessibilityOperational: Boolean = true,
    activeTemporaryBypassProfileIds: Set<String> = emptySet(),
    onRequestTemporaryBypass: (profileId: String, profileName: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val app = context.applicationContext as? FocusHarborApplication
    val scheduleRepository = app?.scheduleRepository

    val schedulesState = scheduleRepository?.observeAll()
        ?.collectAsStateWithLifecycle(initialValue = emptyList())
    val schedules = schedulesState?.value.orEmpty()

    var selectableApps by remember { mutableStateOf<List<LaunchableAppInfo>>(emptyList()) }
    var installedLabels by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var currentNow by remember { mutableStateOf(LocalDateTime.now()) }
    var editingProfile by remember { mutableStateOf<EditProfileDraft?>(null) }

    suspend fun loadAppsSnapshot() {
        val snapshot = withContext(Dispatchers.IO) {
            InstalledAppsResolver.loadSnapshot(context)
        }
        val systemPkgs = snapshot.systemApps.mapNotNullTo(mutableSetOf()) { it.packageName }
        val ownPkg = context.packageName
        val selectable = snapshot.allInstalledLabels.entries
            .filter { (pkg, _) -> pkg != ownPkg && pkg !in systemPkgs }
            .map { (pkg, label) -> LaunchableAppInfo(packageName = pkg, displayName = label) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })
        selectableApps = selectable
        installedLabels = snapshot.allInstalledLabels
    }

    LaunchedEffect(context) {
        loadAppsSnapshot()
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            currentNow = LocalDateTime.now()
            delay(15_000L)
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentNow = LocalDateTime.now()
                coroutineScope.launch {
                    loadAppsSnapshot()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val dayShortNames = listOf(
        stringResource(R.string.fp_day_short_0),
        stringResource(R.string.fp_day_short_1),
        stringResource(R.string.fp_day_short_2),
        stringResource(R.string.fp_day_short_3),
        stringResource(R.string.fp_day_short_4),
        stringResource(R.string.fp_day_short_5),
        stringResource(R.string.fp_day_short_6),
    )
    val monthShortNames = listOf(
        stringResource(R.string.fp_month_short_1),
        stringResource(R.string.fp_month_short_2),
        stringResource(R.string.fp_month_short_3),
        stringResource(R.string.fp_month_short_4),
        stringResource(R.string.fp_month_short_5),
        stringResource(R.string.fp_month_short_6),
        stringResource(R.string.fp_month_short_7),
        stringResource(R.string.fp_month_short_8),
        stringResource(R.string.fp_month_short_9),
        stringResource(R.string.fp_month_short_10),
        stringResource(R.string.fp_month_short_11),
        stringResource(R.string.fp_month_short_12),
    )
    val everyDayLabel = stringResource(R.string.fp_every_day)
    val todayLabel = stringResource(R.string.fp_badge_today)
    val tomorrowLabel = stringResource(R.string.fp_badge_tomorrow)
    val is24Hour = DateFormat.is24HourFormat(context)
    val isBengali = !configuration.locales.isEmpty &&
        configuration.locales[0].language.equals("bn", ignoreCase = true)

    val cards = remember(
        schedules,
        currentNow,
        is24Hour,
        monthShortNames,
        dayShortNames,
        everyDayLabel,
        todayLabel,
        tomorrowLabel,
        isBengali,
    ) {
        FocusProfileUiBuilder.buildCardList(
            schedules = schedules,
            now = currentNow,
            is24Hour = is24Hour,
            monthShortNames = monthShortNames,
            dayShortNames = dayShortNames,
            everyDayLabel = everyDayLabel,
            todayLabel = todayLabel,
            tomorrowLabel = tomorrowLabel,
            isBengali = isBengali,
        )
    }

    val runningCount = remember(cards) {
        cards.count { it.badgeKind == ProfileBadgeKind.NOW }
    }

    val toastOn = stringResource(R.string.fp_toast_on)
    val toastOff = stringResource(R.string.fp_toast_off)
    val toastSaved = stringResource(R.string.fp_toast_saved)
    val toastDeleted = stringResource(R.string.fp_toast_deleted)
    val errEmptyName = stringResource(R.string.fp_err_name_empty)
    val errNoDays = stringResource(R.string.fp_err_no_days)
    val errPastDate = stringResource(R.string.fp_err_past_date)

    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val typography = FocusHarborTheme.typography

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = metrics.screenHorizontalPadding, vertical = 12.dp)
                .testTag("fp_header_row"),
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
                    key = FocusHarborIcons.FOCUS_PROFILE,
                    contentDescription = null,
                    size = 20.dp,
                    tint = colors.forestText,
                )
                Text(
                    text = stringResource(R.string.qa_schedule_title),
                    style = typography.h3,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (runningCount > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.info.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FocusHarborIcon(
                        key = FocusHarborIcons.CLOCK,
                        contentDescription = null,
                        size = 12.dp,
                        tint = colors.info,
                    )
                    Text(
                        text = stringResource(R.string.fp_running_format, runningCount),
                        style = typography.tinyLabel.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.sp,
                        ),
                        color = colors.info,
                        maxLines = 1,
                    )
                }
            } else {
                Text(
                    text = "${cards.size} ${stringResource(R.string.fp_count_profiles_suffix)}",
                    style = typography.xs.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.secondaryText,
                )
            }
        }

        // Scrollable list
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.screenHorizontalPadding)
                .padding(bottom = contentPadding.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.fp_section_profiles).uppercase(),
                    style = typography.tinyLabel,
                    color = colors.secondaryText,
                )

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            editingProfile = EditProfileDraft.newDraft()
                        }
                        .testTag("fp_add_btn"),
                    shape = RoundedCornerShape(999.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        FocusHarborIcon(
                            key = FocusHarborIcons.PLUS,
                            contentDescription = null,
                            size = 14.dp,
                            tint = colors.forestText,
                        )
                        Text(
                            text = stringResource(R.string.fp_add_btn),
                            style = typography.sm.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                            ),
                            color = colors.forestText,
                        )
                    }
                }
            }

            cards.forEach { card ->
                val rawEntity = schedules.firstOrNull { it.id == card.id }
                FocusProfileCard(
                    card = card,
                    onTapCard = {
                        if (rawEntity != null) {
                            editingProfile = EditProfileDraft.fromEntity(rawEntity)
                        }
                    },
                    onToggleSwitch = {
                        coroutineScope.launch {
                            val nextEnabled = !card.isEnabled
                            scheduleRepository?.setEnabled(card.id, nextEnabled)
                            onShowToast(if (nextEnabled) toastOn else toastOff)
                        }
                    },
                    canRequestTemporaryBypass = protectionEnabled && !protectionTemporarilyPaused &&
                        accessibilityOperational && card.badgeKind == ProfileBadgeKind.NOW,
                    temporaryBypassActive = card.id in activeTemporaryBypassProfileIds,
                    onRequestTemporaryBypass = {
                        onRequestTemporaryBypass(card.id, card.name)
                    },
                )
            }
        }
    }

    val activeDraft = editingProfile
    if (activeDraft != null) {
        EditProfileBottomSheet(
            initialDraft = activeDraft,
            selectableApps = selectableApps,
            installedLabels = installedLabels,
            is24Hour = is24Hour,
            isBengali = isBengali,
            dayShortNames = dayShortNames,
            monthShortNames = monthShortNames,
            onShowToast = onShowToast,
            onDismiss = { editingProfile = null },
            onSave = { updated ->
                val err = FocusProfileUiBuilder.validateDraft(
                    name = updated.name,
                    type = updated.type,
                    activeDays = updated.activeDays,
                    dateIso = updated.dateIso,
                )
                when (err) {
                    ProfileValidationError.EMPTY_NAME -> onShowToast(errEmptyName)
                    ProfileValidationError.NO_ACTIVE_DAYS -> onShowToast(errNoDays)
                    ProfileValidationError.PAST_OR_MISSING_DATE -> onShowToast(errPastDate)
                    null -> {
                        coroutineScope.launch {
                            scheduleRepository?.upsert(updated.toEntity())
                            editingProfile = null
                            onShowToast(toastSaved)
                        }
                    }
                }
            },
            onDelete = { profileId ->
                coroutineScope.launch {
                    val deleted = scheduleRepository?.delete(profileId) ?: false
                    if (deleted) {
                        editingProfile = null
                        onShowToast(toastDeleted)
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusProfileCard(
    card: FocusProfileCardUi,
    onTapCard: () -> Unit,
    onToggleSwitch: () -> Unit,
    canRequestTemporaryBypass: Boolean,
    temporaryBypassActive: Boolean,
    onRequestTemporaryBypass: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val typography = FocusHarborTheme.typography

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 94.dp)
            .alpha(if (card.isDimmed) 0.7f else 1f)
            .clip(RoundedCornerShape(metrics.cardCornerRadius))
            .clickable(onClick = onTapCard),
        shape = RoundedCornerShape(metrics.cardCornerRadius),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.primaryText.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    FocusHarborIcon(
                        key = FocusHarborIcons.CLOCK,
                        contentDescription = null,
                        size = 18.dp,
                        tint = colors.forestText,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = card.name,
                        style = typography.profileCardTitle,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = card.compactSubtitle,
                        style = typography.sm.copy(
                            fontFamily = typography.numericFamily,
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                ProfileToggleSwitch(
                    checked = card.isEnabled,
                    onClick = onToggleSwitch,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (card.isBuiltIn) {
                        ProfileChip(
                            iconKey = FocusHarborIcons.STATUS_DNS_LOCK,
                            label = stringResource(R.string.fp_chip_builtin),
                        )
                    }
                    ProfileChip(
                        iconKey = null,
                        label = stringResource(R.string.fp_chip_block_apps_format, card.blockedAppsCount),
                    )
                    if (card.isTemporary) {
                        ProfileChip(
                            iconKey = null,
                            label = stringResource(R.string.fp_chip_temporary),
                        )
                    }
                    if (card.silenceNotifications) {
                        ProfileChip(
                            iconKey = FocusHarborIcons.BELL_OFF,
                            label = stringResource(R.string.fp_chip_notif_block),
                        )
                    }
                    if (card.honestyReminder) {
                        ProfileChip(
                            iconKey = FocusHarborIcons.HONESTY_REMINDER,
                            label = stringResource(R.string.fp_chip_honesty_reminder),
                        )
                    }
                }

                when (card.badgeKind) {
                    ProfileBadgeKind.NOW -> {
                        ProfileStatusBadge(
                            iconKey = FocusHarborIcons.PLAY,
                            label = stringResource(R.string.fp_badge_now),
                            tint = colors.success,
                        )
                    }
                    ProfileBadgeKind.NEXT -> {
                        ProfileStatusBadge(
                            iconKey = FocusHarborIcons.CLOCK,
                            label = card.nextWhenLabel.orEmpty(),
                            tint = colors.info,
                        )
                    }
                    ProfileBadgeKind.NONE -> Unit
                }
                if (canRequestTemporaryBypass) {
                    TextButton(
                        onClick = onRequestTemporaryBypass,
                        enabled = !temporaryBypassActive,
                        modifier = Modifier.testTag("fp_bypass_${card.id}"),
                        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (temporaryBypassActive) R.string.allowance_bypass_active
                                else R.string.allowance_bypass_button,
                            ),
                            style = typography.xs.copy(fontWeight = FontWeight.Bold),
                            color = if (temporaryBypassActive) colors.secondaryText else colors.forestText,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileChip(
    iconKey: String?,
    label: String,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 24.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceVariant.copy(alpha = 0.72f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (iconKey != null) {
            FocusHarborIcon(
                key = iconKey,
                contentDescription = null,
                size = 11.dp,
                tint = colors.secondaryText,
            )
        }
        Text(
            text = label,
            style = typography.xs.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 14.sp,
            ),
            color = colors.secondaryText,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProfileStatusBadge(
    iconKey: String,
    label: String,
    tint: Color,
) {
    val typography = FocusHarborTheme.typography
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 24.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FocusHarborIcon(
            key = iconKey,
            contentDescription = null,
            size = 11.dp,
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
        )
    }
}

@Composable
private fun ProfileToggleSwitch(
    checked: Boolean,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val trackColor = if (checked) colors.primaryForest else colors.outline
    val thumbOffset = if (checked) 22.dp else 3.dp
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 27.dp)
            .clip(RoundedCornerShape(13.5.dp))
            .background(trackColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumbOffset, top = 3.dp)
                .size(21.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

internal data class EditProfileDraft(
    val id: String,
    val isExisting: Boolean,
    val fixed: Boolean,
    val name: String,
    val type: String,
    val startTime: String,
    val endTime: String,
    val activeDays: Set<Int>,
    val dateIso: String,
    val apps: Set<String>,
    val silenceNotifications: Boolean,
    val honesty: Boolean,
    val isActive: Boolean,
    val template: String,
) {
    fun toEntity(): ScheduleEntity = ScheduleEntity(
        id = id,
        name = name.trim(),
        fixed = fixed,
        type = type,
        startTime = startTime,
        endTime = endTime,
        activeDays = ScheduleRepository.encodeActiveDays(activeDays),
        date = dateIso,
        template = template,
        apps = ScheduleRepository.encodeApps(apps),
        silenceNotifications = silenceNotifications,
        honesty = honesty,
        isActive = isActive,
    )

    companion object {
        fun newDraft(): EditProfileDraft = EditProfileDraft(
            id = "",
            isExisting = false,
            fixed = false,
            name = "",
            type = ScheduleRepository.TYPE_REGULAR,
            startTime = "21:00",
            endTime = "23:00",
            activeDays = setOf(6, 0, 1, 2, 3),
            dateIso = LocalDate.now().toString(),
            apps = emptySet(),
            silenceNotifications = false,
            honesty = false,
            isActive = true,
            template = "custom",
        )

        fun fromEntity(entity: ScheduleEntity): EditProfileDraft = EditProfileDraft(
            id = entity.id,
            isExisting = true,
            fixed = entity.fixed || ScheduleRepository.isBuiltInId(entity.id),
            name = entity.name,
            type = if (entity.type == ScheduleRepository.TYPE_TEMPORARY) {
                ScheduleRepository.TYPE_TEMPORARY
            } else {
                ScheduleRepository.TYPE_REGULAR
            },
            startTime = entity.startTime,
            endTime = entity.endTime,
            activeDays = ScheduleRepository.decodeActiveDays(entity.activeDays).toSet(),
            dateIso = entity.date?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString(),
            apps = ScheduleRepository.decodeApps(entity.apps).toSet(),
            silenceNotifications = entity.silenceNotifications,
            honesty = entity.honesty,
            isActive = entity.isActive,
            template = entity.template,
        )
    }
}

private enum class ActiveTimePickerField {
    START,
    END,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun EditProfileBottomSheet(
    initialDraft: EditProfileDraft,
    selectableApps: List<LaunchableAppInfo>,
    installedLabels: Map<String, String>,
    is24Hour: Boolean,
    isBengali: Boolean,
    dayShortNames: List<String>,
    monthShortNames: List<String>,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (EditProfileDraft) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var draft by remember(initialDraft.id) { mutableStateOf(initialDraft) }
    var chipsExpanded by remember(initialDraft.id) {
        mutableStateOf(initialDraft.apps.isEmpty())
    }
    var activeTimeField by remember { mutableStateOf<ActiveTimePickerField?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val errPastDateMsg = stringResource(R.string.fp_err_past_date)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.primaryText,
        contentWindowInsets = { WindowInsets(0) },
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Sticky Header: Back · Title · Green Save pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("fp_sheet_header_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, colors.outline, RoundedCornerShape(10.dp))
                        .clickable(onClick = onDismiss),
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
                    text = if (draft.isExisting) {
                        stringResource(R.string.fp_sheet_edit_title)
                    } else {
                        stringResource(R.string.fp_sheet_new_title)
                    },
                    style = typography.h3.copy(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold),
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Surface(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSave(draft) }
                        .testTag("fp_sheet_save_btn"),
                    shape = RoundedCornerShape(999.dp),
                    color = colors.success,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.fp_action_save),
                            style = typography.btn.copy(fontSize = 13.5.sp),
                            color = if (colors.isDark) colors.background else Color.White,
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.outline.copy(alpha = 0.55f), thickness = 1.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (draft.fixed) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.info.copy(alpha = 0.10f).compositeOver(colors.surface),
                        border = BorderStroke(1.dp, colors.info.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            FocusHarborIcon(
                                key = FocusHarborIcons.STATUS_DNS_LOCK,
                                contentDescription = null,
                                size = 16.dp,
                                tint = colors.info,
                                modifier = Modifier.padding(top = 1.dp),
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.primaryText)) {
                                        append(stringResource(R.string.fp_builtin_banner_bold))
                                    }
                                    append(", ")
                                    withStyle(SpanStyle(color = colors.primaryText)) {
                                        append(stringResource(R.string.fp_builtin_banner_body))
                                    }
                                },
                                style = typography.sm.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // PROFILE NAME
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.fp_label_profile_name).uppercase(),
                        style = typography.tinyLabel,
                        color = colors.secondaryText,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.elevatedSurface)
                            .border(1.dp, colors.outline, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        FocusHarborIcon(
                            key = FocusHarborIcons.FOCUS_PROFILE,
                            contentDescription = null,
                            size = 18.dp,
                            tint = colors.secondaryText,
                        )
                        BasicTextField(
                            value = draft.name,
                            onValueChange = { if (!draft.fixed) draft = draft.copy(name = it) },
                            readOnly = draft.fixed,
                            singleLine = true,
                            cursorBrush = SolidColor(colors.forestText),
                            textStyle = typography.body.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primaryText,
                            ),
                            modifier = Modifier.weight(1f),
                            decorationBox = { innerTextField ->
                                if (draft.name.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.fp_placeholder_name),
                                        style = typography.body.copy(
                                            fontSize = 14.5.sp,
                                            color = colors.secondaryText,
                                        ),
                                    )
                                }
                                innerTextField()
                            },
                        )
                    }
                }

                // DURATION (START -> END)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.fp_label_duration).uppercase(),
                        style = typography.tinyLabel,
                        color = colors.secondaryText,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DurationTimeCard(
                            label = stringResource(R.string.fp_label_start),
                            formattedValue = FocusProfileUiBuilder.formatTimeDisplay(
                                hhmm = draft.startTime,
                                is24Hour = is24Hour,
                            ),
                            iconKey = FocusHarborIcons.CLOCK,
                            onClick = { activeTimeField = ActiveTimePickerField.START },
                            modifier = Modifier.weight(1f),
                        )

                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            FocusHarborIcon(
                                key = FocusHarborIcons.CHEVRON_RIGHT,
                                contentDescription = null,
                                size = 16.dp,
                                tint = colors.secondaryText,
                            )
                        }

                        DurationTimeCard(
                            label = stringResource(R.string.fp_label_end),
                            formattedValue = FocusProfileUiBuilder.formatTimeDisplay(
                                hhmm = draft.endTime,
                                is24Hour = is24Hour,
                            ),
                            iconKey = FocusHarborIcons.CLOCK,
                            onClick = { activeTimeField = ActiveTimePickerField.END },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // ACTIVE DAYS (Regular) OR DATE CARD (Temporary)
                if (draft.type == ScheduleRepository.TYPE_TEMPORARY) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.fp_label_date).uppercase(),
                            style = typography.tinyLabel,
                            color = colors.secondaryText,
                        )
                        DurationTimeCard(
                            label = stringResource(R.string.fp_label_date),
                            formattedValue = FocusProfileUiBuilder.formatDateDisplay(
                                dateIso = draft.dateIso,
                                monthShortNames = monthShortNames,
                                isBengali = isBengali,
                            ),
                            iconKey = FocusHarborIcons.CALENDAR,
                            onClick = { showDatePicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.fp_label_active_days).uppercase(),
                                style = typography.tinyLabel,
                                color = colors.secondaryText,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.elevatedSurface,
                                border = BorderStroke(1.dp, colors.outline),
                            ) {
                                Text(
                                    text = if (draft.activeDays.size == 7) {
                                        stringResource(R.string.fp_every_day)
                                    } else {
                                        stringResource(R.string.fp_days_selected_format, draft.activeDays.size)
                                    },
                                    style = typography.xs.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                    ),
                                    color = colors.secondaryText,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            for (dayIdx in WeekOrder.PROTOTYPE_DAY_ORDER) {
                                val selected = dayIdx in draft.activeDays
                                val bg = if (selected) {
                                    colors.primaryForest.copy(alpha = 0.18f)
                                } else {
                                    colors.elevatedSurface
                                }
                                val borderColor = if (selected) {
                                    colors.primaryForest
                                } else {
                                    colors.outline
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bg)
                                        .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                                        .clickable {
                                            val updatedDays = if (selected) {
                                                draft.activeDays - dayIdx
                                            } else {
                                                draft.activeDays + dayIdx
                                            }
                                            draft = draft.copy(activeDays = updatedDays)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = dayShortNames[dayIdx],
                                        style = typography.btn.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        ),
                                        color = if (selected) colors.forestText else colors.secondaryText,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                    )
                                }
                            }
                        }
                    }
                }

                // RULES CARD
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.fp_label_rules).uppercase(),
                        style = typography.tinyLabel,
                        color = colors.secondaryText,
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.elevatedSurface,
                        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 1. App Block row + preview badges + Edit toggle + foldable app chips
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    RuleIconTile(iconKey = FocusHarborIcons.APP_BLOCKER)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.fp_rule_app_block_title),
                                            style = typography.sm.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                            ),
                                            color = colors.primaryText,
                                        )
                                        Text(
                                            text = stringResource(R.string.fp_rule_apps_blocked_format, draft.apps.size),
                                            style = typography.xs,
                                            color = colors.secondaryText,
                                        )
                                    }
                                }

                                // Sub-row: 24.dp app badges (max 5) + "+N" + "N Selected" + bordered Edit pill
                                val selectedList = remember(draft.apps, selectableApps) {
                                    val orderMap = selectableApps.mapIndexed { idx, info -> info.packageName to idx }.toMap()
                                    draft.apps.sortedBy { orderMap[it] ?: Int.MAX_VALUE }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        selectedList.take(5).forEach { pkg ->
                                            val label = installedLabels[pkg] ?: pkg.substringAfterLast('.')
                                            AppIcon(
                                                packageName = pkg,
                                                size = 24.dp,
                                                cornerRadius = 7.dp,
                                                fallbackAbbr = label.take(2).uppercase(),
                                                contentDescription = label,
                                            )
                                        }
                                        if (selectedList.size > 5) {
                                            Text(
                                                text = "+${selectedList.size - 5}",
                                                style = typography.xs.copy(
                                                    fontFamily = typography.numericFamily,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = colors.secondaryText,
                                            )
                                        }
                                    }

                                    Text(
                                        text = stringResource(R.string.fp_rule_apps_selected_format, draft.apps.size),
                                        style = typography.sm.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            fontFamily = typography.numericFamily,
                                        ),
                                        color = colors.primaryText,
                                    )

                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { chipsExpanded = !chipsExpanded },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (chipsExpanded) {
                                            colors.primaryForest.copy(alpha = 0.14f)
                                        } else {
                                            colors.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (chipsExpanded) colors.primaryForest else colors.outline,
                                        ),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            FocusHarborIcon(
                                                key = FocusHarborIcons.PENCIL,
                                                contentDescription = null,
                                                size = 12.dp,
                                                tint = colors.forestText,
                                            )
                                            Text(
                                                text = stringResource(R.string.fp_action_edit),
                                                style = typography.xs.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                ),
                                                color = colors.forestText,
                                            )
                                        }
                                    }
                                }

                                if (chipsExpanded) {
                                    if (selectableApps.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.no_apps_match),
                                            style = typography.xs,
                                            color = colors.secondaryText,
                                        )
                                    } else {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            selectableApps.forEach { appInfo ->
                                                val isChosen = appInfo.packageName in draft.apps
                                                SelectableAppChip(
                                                    appInfo = appInfo,
                                                    selected = isChosen,
                                                    onClick = {
                                                        val nextApps = if (isChosen) {
                                                            draft.apps - appInfo.packageName
                                                        } else {
                                                            draft.apps + appInfo.packageName
                                                        }
                                                        draft = draft.copy(apps = nextApps)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.outline.copy(alpha = 0.55f), thickness = 1.dp)

                            // 2. Schedule type (Regular / Temporary)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RuleIconTile(iconKey = FocusHarborIcons.CALENDAR)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.fp_rule_schedule_type_title),
                                        style = typography.sm.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                        ),
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = if (draft.type == ScheduleRepository.TYPE_TEMPORARY) {
                                            stringResource(R.string.fp_rule_one_date_only)
                                        } else {
                                            stringResource(R.string.fp_rule_repeats_weekly)
                                        },
                                        style = typography.xs,
                                        color = colors.secondaryText,
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surfaceVariant)
                                        .padding(2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    ScheduleTypeButton(
                                        label = stringResource(R.string.fp_seg_regular),
                                        selected = draft.type == ScheduleRepository.TYPE_REGULAR,
                                        onClick = {
                                            draft = draft.copy(type = ScheduleRepository.TYPE_REGULAR)
                                        },
                                    )
                                    ScheduleTypeButton(
                                        label = stringResource(R.string.fp_seg_temporary),
                                        selected = draft.type == ScheduleRepository.TYPE_TEMPORARY,
                                        onClick = {
                                            draft = draft.copy(type = ScheduleRepository.TYPE_TEMPORARY)
                                        },
                                    )
                                }
                            }

                            HorizontalDivider(color = colors.outline.copy(alpha = 0.55f), thickness = 1.dp)

                            // 3. Notification Block switch
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        draft = draft.copy(silenceNotifications = !draft.silenceNotifications)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RuleIconTile(iconKey = FocusHarborIcons.BELL_OFF)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.fp_rule_notif_block_title),
                                        style = typography.sm.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                        ),
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = if (draft.silenceNotifications) {
                                            stringResource(R.string.fp_rule_notif_on_sub)
                                        } else {
                                            stringResource(R.string.fp_rule_notif_off_sub)
                                        },
                                        style = typography.xs.copy(lineHeight = 15.5.sp),
                                        color = colors.secondaryText,
                                    )
                                }
                                ProfileToggleSwitch(
                                    checked = draft.silenceNotifications,
                                    onClick = {
                                        draft = draft.copy(silenceNotifications = !draft.silenceNotifications)
                                    },
                                )
                            }

                            HorizontalDivider(color = colors.outline.copy(alpha = 0.55f), thickness = 1.dp)

                            // 4. Honesty Reminder switch
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        draft = draft.copy(honesty = !draft.honesty)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                RuleIconTile(iconKey = FocusHarborIcons.HONESTY_REMINDER)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.fp_rule_honesty_title),
                                        style = typography.sm.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                        ),
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = if (draft.honesty) {
                                            stringResource(R.string.fp_rule_honesty_on_sub)
                                        } else {
                                            stringResource(R.string.fp_rule_honesty_off_sub)
                                        },
                                        style = typography.xs.copy(lineHeight = 15.5.sp),
                                        color = colors.secondaryText,
                                    )
                                }
                                ProfileToggleSwitch(
                                    checked = draft.honesty,
                                    onClick = {
                                        draft = draft.copy(honesty = !draft.honesty)
                                    },
                                )
                            }
                        }
                    }
                }

                // Full-width red-outlined Delete button (user's own existing profiles only)
                if (draft.isExisting && !draft.fixed) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showDeleteConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.error.copy(alpha = 0.08f),
                        border = BorderStroke(1.5.dp, colors.error),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                        ) {
                            FocusHarborIcon(
                                key = FocusHarborIcons.TRASH,
                                contentDescription = null,
                                size = 16.dp,
                                tint = colors.error,
                            )
                            Text(
                                text = stringResource(R.string.fp_btn_delete_profile),
                                style = typography.btn.copy(fontSize = 14.sp),
                                color = colors.error,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    val timeField = activeTimeField
    if (timeField != null) {
        val currentValue = when (timeField) {
            ActiveTimePickerField.START -> draft.startTime
            ActiveTimePickerField.END -> draft.endTime
        }
        WheelTimePickerDialog(
            title = if (timeField == ActiveTimePickerField.START) {
                stringResource(R.string.wheel_start_time_title)
            } else {
                stringResource(R.string.wheel_end_time_title)
            },
            initialTime24 = currentValue,
            hoursLabel = stringResource(R.string.wheel_hours_label),
            minutesLabel = stringResource(R.string.wheel_minutes_label),
            cancelLabel = stringResource(R.string.action_cancel),
            doneLabel = stringResource(R.string.wheel_done),
            onDismiss = { activeTimeField = null },
            onConfirm = { picked24 ->
                draft = when (timeField) {
                    ActiveTimePickerField.START -> draft.copy(startTime = picked24)
                    ActiveTimePickerField.END -> draft.copy(endTime = picked24)
                }
                activeTimeField = null
            },
        )
    }

    if (showDatePicker) {
        val currentYear = Year.now().value
        WheelDatePickerDialog(
            title = stringResource(R.string.wheel_pick_date_title),
            initialDateIso = draft.dateIso,
            minYear = currentYear,
            maxYear = currentYear + 5,
            monthShortNames = monthShortNames,
            isBengali = isBengali,
            dayColumnLabel = stringResource(R.string.wheel_day_label),
            monthColumnLabel = stringResource(R.string.wheel_month_label),
            yearColumnLabel = stringResource(R.string.wheel_year_label),
            cancelLabel = stringResource(R.string.action_cancel),
            doneLabel = stringResource(R.string.wheel_done),
            onDismiss = { showDatePicker = false },
            onConfirm = { pickedIso ->
                val parsed = runCatching { LocalDate.parse(pickedIso) }.getOrNull()
                if (parsed == null || parsed.isBefore(LocalDate.now())) {
                    onShowToast(errPastDateMsg)
                } else {
                    draft = draft.copy(dateIso = pickedIso)
                    showDatePicker = false
                }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.elevatedSurface,
            titleContentColor = colors.primaryText,
            textContentColor = colors.secondaryText,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = stringResource(R.string.fp_dialog_delete_title),
                    style = typography.h3,
                    color = colors.primaryText,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.fp_dialog_delete_body),
                    style = typography.sm,
                    color = colors.secondaryText,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(draft.id)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = if (colors.isDark) colors.background else Color.White,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.fp_action_delete),
                        style = typography.btn,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = typography.btn,
                        color = colors.secondaryText,
                    )
                }
            },
        )
    }
}

@Composable
private fun DurationTimeCard(
    label: String,
    formattedValue: String,
    iconKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primaryText.copy(alpha = 0.05f))
            .border(1.dp, colors.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = typography.tinyLabel.copy(fontSize = 10.5.sp),
                color = colors.secondaryText,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = formattedValue,
                    style = typography.h3.copy(
                        fontFamily = typography.numericFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = colors.primaryText,
                    maxLines = 1,
                )
                FocusHarborIcon(
                    key = iconKey,
                    contentDescription = null,
                    size = 15.dp,
                    tint = colors.secondaryText,
                )
            }
        }
    }
}

@Composable
private fun RuleIconTile(iconKey: String) {
    val colors = FocusHarborTheme.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.success.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        FocusHarborIcon(
            key = iconKey,
            contentDescription = null,
            size = 17.dp,
            tint = colors.success,
        )
    }
}

@Composable
private fun SelectableAppChip(
    appInfo: LaunchableAppInfo,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val bg = if (selected) colors.primaryForest.copy(alpha = 0.16f) else colors.surface
    val borderColor = if (selected) colors.primaryForest else colors.outline

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        AppIcon(
            packageName = appInfo.packageName,
            size = 18.dp,
            cornerRadius = 5.dp,
            fallbackAbbr = appInfo.displayName.take(2).uppercase(),
            contentDescription = appInfo.displayName,
        )
        Text(
            text = appInfo.displayName,
            style = typography.xs.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) colors.forestText else colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            FocusHarborIcon(
                key = FocusHarborIcons.ACTION_CHECK,
                contentDescription = null,
                size = 12.dp,
                tint = colors.forestText,
            )
        }
    }
}

@Composable
private fun ScheduleTypeButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.surface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = typography.xs.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) colors.primaryText else colors.secondaryText,
            maxLines = 1,
        )
    }
}
