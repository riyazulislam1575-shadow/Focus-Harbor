package com.focusharbor.ui.appblocker

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import com.focusharbor.data.db.entity.TrackedAppEntity
import com.focusharbor.data.repository.AddWebsiteResult
import com.focusharbor.data.repository.AppBlockRulesRepository
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.platform.AccessibilityBlockingGuard
import com.focusharbor.platform.AccessibilityGateState
import com.focusharbor.platform.InstalledDeviceAppsSnapshot
import com.focusharbor.platform.LaunchableAppInfo
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.service.accessibility.RedirectUrlValidation
import com.focusharbor.ui.components.AppIcon
import com.focusharbor.ui.theme.FocusHarborIcon
import com.focusharbor.ui.theme.FocusHarborIcons
import com.focusharbor.ui.theme.FocusHarborTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * App Blocker, Website Blocker & Whitelist screen (`02_AppFlow.md` §6, `03_UI_Spec.md` §8a, `views2.js` L257–302).
 * - Four segments: Apps · Websites · Whitelist · Rules (full-block and daily-limit apps).
 * - Per-app bottom sheet for Block entirely, Daily limit with stepper (5..600, step 5, default 30), Whitelist, Remove rule.
 * - Four system apps rendered as fixed non-tappable rows.
 * - Websites segment: distracting sites list, Adult content DNS card, in-place redirect URL editor.
 */
@Composable
fun AppBlockerRouteScreen(
    environment: ProtectionEnvironmentStatus,
    protectionEnabled: Boolean,
    redirectUrl: String = PrototypeDefaults.WEBSITE_BLOCKER_REDIRECT_URL,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenSetupAccessibility: () -> Unit,
    onSaveRedirectUrl: (String) -> Unit = {},
    onShowToast: (String) -> Unit,
    onRequestTemporaryUnlock: (packageName: String, displayName: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val app = context.applicationContext as? FocusHarborApplication

    var searchQuery by remember { mutableStateOf("") }
    var activeSegment by remember { mutableStateOf(AppBlockerSegment.APPS) }
    val listState = rememberLazyListState()
    LaunchedEffect(activeSegment) {
        listState.scrollToItem(0)
    }
    val rulesRepo = app?.appBlockRulesRepository
    val websiteRepo = app?.blockedWebsiteRepository
    val usageMeter = app?.dailyUsageMeter

    val catalogSnapshotState = app?.installedAppsCatalog?.snapshot?.collectAsStateWithLifecycle(initialValue = null)
    val installedSnapshot = catalogSnapshotState?.value ?: EMPTY_INSTALLED_SNAPSHOT
    var rules by remember { mutableStateOf<List<TrackedAppEntity>>(emptyList()) }
    var usageMap by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var selectedAppPackageForSheet by remember { mutableStateOf<String?>(null) }
    var showTemporaryUnlockPicker by remember { mutableStateOf(false) }
    var showAddWhitelistSheet by remember { mutableStateOf(false) }
    var showAddWebsiteSheet by remember { mutableStateOf(false) }

    val rulesState = rulesRepo?.trackedAppsFlow?.collectAsStateWithLifecycle(initialValue = emptyList())
    val websiteState = websiteRepo?.observeAll()?.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(rulesState?.value) {
        if (rulesState != null) {
            rules = rulesState.value
        }
    }

    LaunchedEffect(usageMeter) {
        val usage = withContext(Dispatchers.IO) {
            usageMeter?.usedMinutesByPackageToday() ?: emptyMap()
        }
        usageMap = usage
    }

    DisposableEffect(lifecycleOwner, usageMeter) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                coroutineScope.launch {
                    val usage = withContext(Dispatchers.IO) {
                        usageMeter?.usedMinutesByPackageToday() ?: emptyMap()
                    }
                    usageMap = usage
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val gateState = AccessibilityBlockingGuard.classifyAccessibilityState(environment)
    val isOperational = gateState == AccessibilityGateState.OPERATIONAL

    val rulesMap = remember(rules) { rules.associateBy { it.packageName } }
    val temporaryUnlockApps = remember(installedSnapshot.launchableApps, rulesMap) {
        installedSnapshot.launchableApps.filter { appInfo ->
            when (rulesMap[appInfo.packageName]?.blockMode) {
                AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
                AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT -> true
                else -> false
            }
        }
    }
    val headerStatus = remember(isOperational, protectionEnabled, rules) {
        AppBlockerUiBuilder.determineHeaderStatus(
            accessibilityOperational = isOperational,
            protectionEnabled = protectionEnabled,
            rules = rules,
        )
    }

    val q = searchQuery.trim().lowercase()

    val blockableApps = remember(installedSnapshot.launchableApps, rulesMap, usageMap, q) {
        installedSnapshot.launchableApps
            .filter { appInfo -> q.isEmpty() || appInfo.displayName.lowercase().contains(q) }
            .map { appInfo ->
                val rule = rulesMap[appInfo.packageName]
                val used = usageMap[appInfo.packageName] ?: 0
                AppBlockerUiBuilder.buildBlockableItem(
                    packageName = appInfo.packageName,
                    displayName = appInfo.displayName,
                    rule = rule,
                    usedMinutes = used,
                )
            }
    }

    val systemApps = remember(installedSnapshot.systemApps, q) {
        installedSnapshot.systemApps
            .filter { sys -> q.isEmpty() || sys.displayName.lowercase().contains(q) }
            .map { sys ->
                SystemAppItemUi(
                    slot = sys.slot,
                    packageName = sys.packageName,
                    displayName = sys.displayName,
                    fallbackAbbr = sys.fallbackAbbr,
                )
            }
    }

    val whitelistedApps = remember(rules, usageMap, q) {
        rules.filter { it.blockMode == AppBlockRulesRepository.BLOCK_MODE_WHITELIST }
            .filter { rule -> q.isEmpty() || rule.displayName.lowercase().contains(q) }
            .map { rule ->
                val used = usageMap[rule.packageName] ?: 0
                AppBlockerUiBuilder.buildBlockableItem(
                    packageName = rule.packageName,
                    displayName = rule.displayName,
                    rule = rule,
                    usedMinutes = used,
                )
            }
    }
    val configuredApps = remember(rules, usageMap, q) {
        AppBlockerUiBuilder.buildConfiguredApps(
            rules = rules,
            usageMinutesByPackage = usageMap,
            searchQuery = q,
        )
    }

    val pickerApps = remember(installedSnapshot.launchableApps, rulesMap) {
        installedSnapshot.launchableApps.filter { appInfo ->
            val rule = rulesMap[appInfo.packageName]
            rule?.blockMode != AppBlockRulesRepository.BLOCK_MODE_WHITELIST
        }
    }

    val websiteItems = remember(websiteState?.value) {
        WebsiteBlockerUiBuilder.buildWebsiteList(websiteState?.value.orEmpty())
    }
    val adultDnsBadge = remember(environment) {
        WebsiteBlockerUiBuilder.resolveAdultContentDnsBadge(environment)
    }

    val colors = FocusHarborTheme.colors
    val metrics = FocusHarborTheme.metrics
    val typography = FocusHarborTheme.typography

    val toastRuleRemoved = stringResource(R.string.toast_rule_removed)
    val toastBlockedEntirely = stringResource(R.string.toast_blocked_entirely)
    val toastDailyLimitPrefix = stringResource(R.string.toast_daily_limit_set)
    val noUnlockableAppsText = stringResource(R.string.allowance_no_unlockable_apps)
    val toastWebsiteAddedSuffix = stringResource(R.string.toast_website_added_suffix)
    val toastWebsiteRemoved = stringResource(R.string.toast_website_removed)
    val toastWebsiteAlreadyBlocked = stringResource(R.string.toast_website_already_blocked)
    val toastRedirectSaved = stringResource(R.string.toast_redirect_saved)
    val redirectInvalidUrlMsg = stringResource(R.string.redirect_invalid_url)
    val websiteInvalidDomainMsg = stringResource(R.string.website_invalid_domain)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Fixed Top Header Bar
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
                    key = if (activeSegment == AppBlockerSegment.WEBSITES) {
                        FocusHarborIcons.GLOBE
                    } else {
                        FocusHarborIcons.APP_BLOCKER
                    },
                    contentDescription = null,
                    size = 20.dp,
                    tint = colors.forestText,
                )
                Text(
                    text = if (activeSegment == AppBlockerSegment.WEBSITES) {
                        stringResource(R.string.website_blocker_title)
                    } else {
                        stringResource(R.string.app_blocker_title)
                    },
                    style = typography.h3,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            when (activeSegment) {
                AppBlockerSegment.APPS -> AppBlockerHeaderStatusBadge(status = headerStatus)
                AppBlockerSegment.WEBSITES -> {
                    Text(
                        text = "${websiteItems.size} ${stringResource(R.string.websites_count_suffix)}",
                        style = typography.xs.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.secondaryText,
                    )
                }
                AppBlockerSegment.WHITELIST,
                AppBlockerSegment.RULES -> Spacer(modifier = Modifier.width(34.dp))
            }
        }

        // Scrollable Body (one LazyColumn so only visible rows compose)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = metrics.screenHorizontalPadding,
                end = metrics.screenHorizontalPadding,
                bottom = contentPadding.calculateBottomPadding() + 12.dp,
            ),
        ) {
            item(key = "top_controls") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!isOperational) {
                        AppBlockerAccessibilityBanner(
                            onOpenSetup = onOpenSetupAccessibility,
                        )
                    }

                    if (activeSegment == AppBlockerSegment.APPS || activeSegment == AppBlockerSegment.RULES) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FocusHarborIcon(
                                key = FocusHarborIcons.SEARCH,
                                contentDescription = null,
                                size = 16.dp,
                                tint = colors.secondaryText,
                            )
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                textStyle = typography.body.copy(color = colors.primaryText, fontSize = 13.5.sp),
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.search_installed_apps),
                                            style = typography.body.copy(color = colors.secondaryText, fontSize = 13.5.sp),
                                        )
                                    }
                                    innerTextField()
                                },
                            )
                        }
                    }

                    // Segmented Control (Apps · Websites · Whitelist · Rules)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AppBlockerSegmentButton(
                            title = stringResource(R.string.segment_apps),
                            isSelected = activeSegment == AppBlockerSegment.APPS,
                            onClick = { activeSegment = AppBlockerSegment.APPS },
                            modifier = Modifier.weight(1f),
                        )
                        AppBlockerSegmentButton(
                            title = stringResource(R.string.segment_websites),
                            isSelected = activeSegment == AppBlockerSegment.WEBSITES,
                            onClick = { activeSegment = AppBlockerSegment.WEBSITES },
                            modifier = Modifier.weight(1f),
                        )
                        AppBlockerSegmentButton(
                            title = stringResource(R.string.segment_whitelist),
                            isSelected = activeSegment == AppBlockerSegment.WHITELIST,
                            onClick = { activeSegment = AppBlockerSegment.WHITELIST },
                            modifier = Modifier.weight(1f),
                        )
                        AppBlockerSegmentButton(
                            title = stringResource(R.string.segment_rules),
                            isSelected = activeSegment == AppBlockerSegment.RULES,
                            onClick = { activeSegment = AppBlockerSegment.RULES },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            when (activeSegment) {
                AppBlockerSegment.APPS -> {
                    val totalRows = blockableApps.size + systemApps.size
                    if (totalRows == 0) {
                        item(key = "apps_empty") {
                            GroupedCardRow(
                                isFirst = true,
                                isLast = true,
                                showTopDivider = false,
                                cornerRadius = metrics.cardCornerRadius,
                            ) {
                                Text(
                                    text = stringResource(R.string.no_apps_match),
                                    style = typography.sm,
                                    color = colors.secondaryText,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = blockableApps,
                            key = { _, item -> item.packageName },
                        ) { index, item ->
                            GroupedCardRow(
                                isFirst = index == 0,
                                isLast = index == blockableApps.lastIndex && systemApps.isEmpty(),
                                showTopDivider = index > 0,
                                cornerRadius = metrics.cardCornerRadius,
                            ) {
                                BlockableAppRow(
                                    item = item,
                                    onClick = { selectedAppPackageForSheet = item.packageName },
                                    onToggleSwitch = {
                                        coroutineScope.launch {
                                            val newMode = if (item.blockMode == AppBlockRulesRepository.BLOCK_MODE_NONE) {
                                                AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK
                                            } else {
                                                AppBlockRulesRepository.BLOCK_MODE_NONE
                                            }
                                            rulesRepo?.setAppRule(
                                                packageName = item.packageName,
                                                displayName = item.displayName,
                                                blockMode = newMode,
                                            )
                                            onShowToast(if (newMode == AppBlockRulesRepository.BLOCK_MODE_NONE) toastRuleRemoved else toastBlockedEntirely)
                                        }
                                    },
                                )
                            }
                        }

                        itemsIndexed(
                            items = systemApps,
                            key = { _, sys -> AppBlockerUiBuilder.systemAppLazyKey(sys) },
                        ) { index, sys ->
                            val isFirstSys = index == 0
                            GroupedCardRow(
                                isFirst = blockableApps.isEmpty() && isFirstSys,
                                isLast = index == systemApps.lastIndex,
                                showTopDivider = blockableApps.isNotEmpty() || index > 0,
                                dividerAlpha = if (isFirstSys && blockableApps.isNotEmpty()) 0.7f else 0.55f,
                                cornerRadius = metrics.cardCornerRadius,
                            ) {
                                SystemAppRow(item = sys)
                            }
                        }
                    }

                    item(key = "apps_footer") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Temporary Unlock Card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(metrics.cardCornerRadius),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.primarySage.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            FocusHarborIcon(
                                                key = FocusHarborIcons.LOCK_SCREEN_LOCK,
                                                contentDescription = null,
                                                size = 15.dp,
                                                tint = colors.forestText,
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.temp_unlock_title),
                                            style = typography.h3.copy(fontSize = 14.sp),
                                            color = colors.primaryText,
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.temp_unlock_body),
                                        style = typography.xs.copy(lineHeight = 16.5.sp),
                                        color = colors.secondaryText,
                                    )
                                    if (temporaryUnlockApps.isEmpty()) {
                                        Text(
                                            text = noUnlockableAppsText,
                                            style = typography.xs,
                                            color = colors.secondaryText,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                                            .clickable(
                                                enabled = temporaryUnlockApps.isNotEmpty(),
                                                onClick = { showTemporaryUnlockPicker = true },
                                            ),
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.surfaceVariant.copy(alpha = 0.6f),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 11.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.temp_unlock_btn),
                                                style = typography.btn.copy(fontSize = 13.sp),
                                                color = colors.forestText,
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.app_blocker_footer_note),
                                style = typography.xs.copy(lineHeight = 16.5.sp),
                                color = colors.secondaryText,
                            )
                        }
                    }
                }

                AppBlockerSegment.RULES -> {
                    if (configuredApps.isEmpty()) {
                        item(key = "rules_empty") {
                            GroupedCardRow(
                                isFirst = true,
                                isLast = true,
                                showTopDivider = false,
                                cornerRadius = metrics.cardCornerRadius,
                            ) {
                                Text(
                                    text = stringResource(R.string.block_rules_empty),
                                    style = typography.sm,
                                    color = colors.secondaryText,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = configuredApps,
                            key = { _, item -> item.packageName },
                        ) { index, item ->
                            GroupedCardRow(
                                isFirst = index == 0,
                                isLast = index == configuredApps.lastIndex,
                                showTopDivider = index > 0,
                                cornerRadius = metrics.cardCornerRadius,
                            ) {
                                BlockableAppRow(
                                    item = item,
                                    onClick = { selectedAppPackageForSheet = item.packageName },
                                    onToggleSwitch = {
                                        coroutineScope.launch {
                                            rulesRepo?.setAppRule(
                                                packageName = item.packageName,
                                                displayName = item.displayName,
                                                blockMode = AppBlockRulesRepository.BLOCK_MODE_NONE,
                                            )
                                            onShowToast(toastRuleRemoved)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                AppBlockerSegment.WEBSITES -> {
                    if (websiteItems.isEmpty()) {
                        item(key = "websites_empty") {
                            GroupedCardRow(
                                isFirst = true,
                                isLast = false,
                                showTopDivider = false,
                                cornerRadius = metrics.cardCornerRadius,
                            ) {
                                Text(
                                    text = stringResource(R.string.website_empty_list),
                                    style = typography.sm,
                                    color = colors.secondaryText,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = websiteItems,
                            key = { _, site -> "site-${site.id}" },
                        ) { index, site ->
                            GroupedCardRow(
                                isFirst = index == 0,
                                isLast = false,
                                showTopDivider = index > 0,
                                cornerRadius = metrics.cardCornerRadius,
                            ) {
                                BlockedWebsiteRow(
                                    item = site,
                                    onRemove = {
                                        coroutineScope.launch {
                                            websiteRepo?.remove(site.id)
                                            onShowToast(toastWebsiteRemoved)
                                        }
                                    },
                                )
                            }
                        }
                    }

                    item(key = "websites_tail") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            GroupedCardRow(
                                isFirst = false,
                                isLast = true,
                                showTopDivider = true,
                                dividerAlpha = 0.7f,
                                cornerRadius = metrics.cardCornerRadius,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showAddWebsiteSheet = true }
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(colors.primarySage.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        FocusHarborIcon(
                                            key = FocusHarborIcons.PLUS,
                                            contentDescription = null,
                                            size = 18.dp,
                                            tint = colors.forestText,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.website_add_title),
                                            style = typography.h3.copy(fontSize = 13.5.sp),
                                            color = colors.primaryText,
                                        )
                                        Text(
                                            text = stringResource(R.string.website_add_caption),
                                            style = typography.xs,
                                            color = colors.secondaryText,
                                        )
                                    }
                                }
                            }

                            // Adult content DNS card
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(metrics.cardCornerRadius),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.adult_content_title),
                                            style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                                            color = colors.primaryText,
                                        )
                                        Text(
                                            text = stringResource(R.string.adult_content_caption),
                                            style = typography.xs.copy(lineHeight = 16.5.sp),
                                            color = colors.secondaryText,
                                        )
                                    }
                                    AppStatusBadge(
                                        label = if (adultDnsBadge == AdultContentDnsBadge.DNS_ON) {
                                            stringResource(R.string.badge_dns_on)
                                        } else {
                                            stringResource(R.string.badge_dns_off)
                                        },
                                        tint = if (adultDnsBadge == AdultContentDnsBadge.DNS_ON) {
                                            colors.success
                                        } else {
                                            colors.disabled
                                        },
                                    )
                                }
                            }

                            // Redirect card ("When a blocked site is opened")
                            var draftRedirectUrl by remember(redirectUrl) { mutableStateOf(redirectUrl) }
                            var redirectError by remember(redirectUrl) { mutableStateOf<String?>(null) }

                            fun submitRedirectUrl() {
                                when (val validation = WebsiteBlockerUiBuilder.validateRedirectUrlInput(draftRedirectUrl)) {
                                    is RedirectUrlValidation.Valid -> {
                                        redirectError = null
                                        onSaveRedirectUrl(validation.normalizedUrl)
                                        focusManager.clearFocus()
                                        onShowToast(toastRedirectSaved)
                                    }
                                    RedirectUrlValidation.Invalid -> {
                                        redirectError = redirectInvalidUrlMsg
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(metrics.cardCornerRadius),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.7f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.redirect_card_title),
                                        style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = stringResource(R.string.redirect_card_caption),
                                        style = typography.xs.copy(lineHeight = 16.5.sp),
                                        color = colors.secondaryText,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.background)
                                            .border(
                                                1.dp,
                                                if (redirectError != null) colors.error else colors.outline,
                                                RoundedCornerShape(12.dp),
                                            )
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        FocusHarborIcon(
                                            key = FocusHarborIcons.GLOBE,
                                            contentDescription = null,
                                            size = 16.dp,
                                            tint = colors.secondaryText,
                                        )
                                        BasicTextField(
                                            value = draftRedirectUrl,
                                            onValueChange = {
                                                draftRedirectUrl = it
                                                if (redirectError != null) redirectError = null
                                            },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            textStyle = typography.body.copy(color = colors.primaryText, fontSize = 13.5.sp),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Uri,
                                                imeAction = ImeAction.Done,
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = { submitRedirectUrl() },
                                            ),
                                            decorationBox = { innerTextField ->
                                                if (draftRedirectUrl.isEmpty()) {
                                                    Text(
                                                        text = "https://",
                                                        style = typography.body.copy(color = colors.secondaryText, fontSize = 13.5.sp),
                                                    )
                                                }
                                                innerTextField()
                                            },
                                        )
                                        if (draftRedirectUrl.trim() != redirectUrl) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(colors.primarySage.copy(alpha = 0.2f))
                                                    .clickable { submitRedirectUrl() },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                FocusHarborIcon(
                                                    key = FocusHarborIcons.ACTION_CHECK,
                                                    contentDescription = null,
                                                    size = 14.dp,
                                                    tint = colors.forestText,
                                                )
                                            }
                                        }
                                    }
                                    if (redirectError != null) {
                                        Text(
                                            text = redirectError!!,
                                            style = typography.xs.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.error,
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.redirect_field_caption),
                                        style = typography.xs.copy(lineHeight = 16.5.sp),
                                        color = colors.secondaryText,
                                    )
                                }
                            }
                        }
                    }
                }

                AppBlockerSegment.WHITELIST -> {
                    item(key = "whitelist_banner") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Whitelist Info Banner
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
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
                                        key = FocusHarborIcons.INFO,
                                        contentDescription = null,
                                        size = 16.dp,
                                        tint = colors.info,
                                        modifier = Modifier.padding(top = 1.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.whitelist_info_banner),
                                        style = typography.sm.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                                        color = colors.primaryText,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            if (whitelistedApps.isEmpty()) {
                                GroupedCardRow(
                                    isFirst = true,
                                    isLast = false,
                                    showTopDivider = false,
                                    cornerRadius = metrics.cardCornerRadius,
                                ) {
                                    Text(
                                        text = stringResource(R.string.whitelist_empty),
                                        style = typography.sm,
                                        color = colors.secondaryText,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = whitelistedApps,
                        key = { _, item -> "wl-${item.packageName}" },
                    ) { index, item ->
                        GroupedCardRow(
                            isFirst = index == 0,
                            isLast = false,
                            showTopDivider = index > 0,
                            cornerRadius = metrics.cardCornerRadius,
                        ) {
                            WhitelistedAppRow(
                                item = item,
                                onRemove = {
                                    coroutineScope.launch {
                                        rulesRepo?.setAppRule(
                                            packageName = item.packageName,
                                            displayName = item.displayName,
                                            blockMode = AppBlockRulesRepository.BLOCK_MODE_NONE,
                                        )
                                        onShowToast(toastRuleRemoved)
                                    }
                                },
                            )
                        }
                    }

                    item(key = "whitelist_tail") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            GroupedCardRow(
                                isFirst = false,
                                isLast = true,
                                showTopDivider = whitelistedApps.isNotEmpty(),
                                dividerAlpha = 0.7f,
                                cornerRadius = metrics.cardCornerRadius,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showAddWhitelistSheet = true }
                                        .padding(horizontal = 14.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(colors.primarySage.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        FocusHarborIcon(
                                            key = FocusHarborIcons.PLUS,
                                            contentDescription = null,
                                            size = 18.dp,
                                            tint = colors.forestText,
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.whitelist_add_btn),
                                        style = typography.h3.copy(fontSize = 13.5.sp),
                                        color = colors.primaryText,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.whitelist_footer_note),
                                style = typography.xs.copy(lineHeight = 16.5.sp),
                                color = colors.secondaryText,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTemporaryUnlockPicker) {
        AppPickerBottomSheet(
            title = stringResource(R.string.allowance_unlock_picker_title),
            apps = temporaryUnlockApps,
            onDismiss = { showTemporaryUnlockPicker = false },
            onSelectApp = { appInfo ->
                showTemporaryUnlockPicker = false
                onRequestTemporaryUnlock(appInfo.packageName, appInfo.displayName)
            },
        )
    }

    // Per-App Bottom Sheet
    val targetAppPkg = selectedAppPackageForSheet
    if (targetAppPkg != null) {
        val appInfo = installedSnapshot.launchableApps.firstOrNull { it.packageName == targetAppPkg }
        val currentRule = rulesMap[targetAppPkg]
        if (appInfo != null) {
            AppBottomSheet(
                appName = appInfo.displayName,
                packageName = appInfo.packageName,
                currentRule = currentRule,
                onDismiss = { selectedAppPackageForSheet = null },
                onApplyMode = { mode, limit ->
                    coroutineScope.launch {
                        rulesRepo?.setAppRule(
                            packageName = appInfo.packageName,
                            displayName = appInfo.displayName,
                            blockMode = mode,
                            dailyLimitMinutes = limit,
                        )
                        selectedAppPackageForSheet = null
                        val msg = when (mode) {
                            AppBlockRulesRepository.BLOCK_MODE_NONE -> toastRuleRemoved
                            AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK -> "${appInfo.displayName} $toastBlockedEntirely"
                            AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT -> "${appInfo.displayName} · $toastDailyLimitPrefix ${limit ?: 30} min"
                            AppBlockRulesRepository.BLOCK_MODE_WHITELIST -> "${appInfo.displayName} whitelisted"
                            else -> toastRuleRemoved
                        }
                        onShowToast(msg)
                    }
                },
            )
        }
    }

    // Add App to Whitelist Picker Sheet
    if (showAddWhitelistSheet) {
        AppPickerBottomSheet(
            title = stringResource(R.string.whitelist_picker_title),
            apps = pickerApps,
            onDismiss = { showAddWhitelistSheet = false },
            onSelectApp = { appInfo ->
                coroutineScope.launch {
                    rulesRepo?.setAppRule(
                        packageName = appInfo.packageName,
                        displayName = appInfo.displayName,
                        blockMode = AppBlockRulesRepository.BLOCK_MODE_WHITELIST,
                    )
                    showAddWhitelistSheet = false
                    onShowToast("${appInfo.displayName} whitelisted")
                }
            },
        )
    }

    // Add Website Bottom Sheet
    if (showAddWebsiteSheet) {
        AddWebsiteBottomSheet(
            invalidDomainError = websiteInvalidDomainMsg,
            onDismiss = { showAddWebsiteSheet = false },
            onAddDomain = { rawInput, onError ->
                if (WebsiteBlockerUiBuilder.validateDomainInput(rawInput) != null) {
                    onError(websiteInvalidDomainMsg)
                } else {
                    coroutineScope.launch {
                        when (val result = websiteRepo?.add(rawInput)) {
                            is AddWebsiteResult.Added -> {
                                showAddWebsiteSheet = false
                                val msg = if (result.alreadyPresent) {
                                    toastWebsiteAlreadyBlocked
                                } else {
                                    "${result.entity.domainOrUrlPattern} $toastWebsiteAddedSuffix"
                                }
                                onShowToast(msg)
                            }
                            is AddWebsiteResult.Invalid -> {
                                onError(websiteInvalidDomainMsg)
                            }
                            null -> showAddWebsiteSheet = false
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun AppBlockerHeaderStatusBadge(status: AppBlockerHeaderStatus) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    val (tint, labelRes, iconKey) = when (status) {
        AppBlockerHeaderStatus.ACTIVE -> Triple(colors.success, R.string.setup_badge_active, FocusHarborIcons.ACTION_CHECK)
        AppBlockerHeaderStatus.OFF -> Triple(colors.disabled, R.string.badge_off, FocusHarborIcons.STATE_WARNING)
        AppBlockerHeaderStatus.PERMISSION_REQUIRED -> Triple(colors.warning, R.string.setup_badge_perm_required, FocusHarborIcons.STATE_WARNING)
        AppBlockerHeaderStatus.INACTIVE -> Triple(colors.secondaryText, R.string.badge_inactive, FocusHarborIcons.STATE_WARNING)
    }

    val bg = tint.copy(alpha = 0.16f)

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
            text = stringResource(labelRes),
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
private fun AppBlockerSegmentButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val bg = if (isSelected) colors.surface else Color.Transparent
    val tint = if (isSelected) colors.primaryText else colors.secondaryText

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            style = typography.sm.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.5.sp,
            ),
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
private fun AppBlockerAccessibilityBanner(onOpenSetup: () -> Unit) {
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
                    append(stringResource(R.string.banner_blocking_not_working_title))
                }
                append(" ")
                withStyle(SpanStyle(color = colors.primaryText)) {
                    append(stringResource(R.string.banner_acc_revoked_body))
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
private fun BlockableAppRow(
    item: BlockableAppItemUi,
    onClick: () -> Unit,
    onToggleSwitch: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    val isWhitelisted = item.blockMode == AppBlockRulesRepository.BLOCK_MODE_WHITELIST
    val isBlocked = item.blockMode == AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK
    val isLimit = item.blockMode == AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT

    val subtitle = when {
        isWhitelisted -> stringResource(R.string.app_status_whitelisted_exempt)
        isBlocked -> stringResource(R.string.app_status_blocked_entirely)
        isLimit -> {
            val limitStr = "${item.dailyLimitMinutes} min"
            val usageStr = if (item.isLimitReached) {
                stringResource(R.string.app_status_limit_reached)
            } else {
                "${item.formattedUsedTime} ${stringResource(R.string.app_status_used)}"
            }
            "Daily limit $limitStr · $usageStr"
        }
        else -> stringResource(R.string.app_status_not_limited)
    }

    val switchChecked = item.blockMode != AppBlockRulesRepository.BLOCK_MODE_NONE

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIcon(
            packageName = item.packageName,
            size = 38.dp,
            cornerRadius = 11.dp,
            fallbackAbbr = item.displayName.take(2).uppercase(),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.displayName,
                style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = typography.xs.copy(lineHeight = 15.5.sp),
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isLimit) {
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.outline.copy(alpha = 0.5f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = (item.progressPercent / 100f).coerceIn(0f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (item.isLimitReached) colors.error else colors.forestText),
                    )
                }
            }
        }

        if (isWhitelisted) {
            AppStatusBadge(label = stringResource(R.string.badge_whitelisted), tint = colors.info)
        } else if (isBlocked) {
            AppStatusBadge(label = stringResource(R.string.badge_blocked), tint = colors.error)
        } else {
            ReelsCapsuleSwitch(checked = switchChecked, onClick = onToggleSwitch)
        }
    }
}

@Composable
private fun SystemAppRow(item: SystemAppItemUi) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIcon(
            packageName = item.packageName,
            size = 38.dp,
            cornerRadius = 11.dp,
            fallbackAbbr = item.fallbackAbbr,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.displayName,
                style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.system_app_subtitle),
                style = typography.xs.copy(lineHeight = 15.5.sp),
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        AppStatusBadge(label = stringResource(R.string.badge_always_open), tint = colors.success)
    }
}

@Composable
private fun WhitelistedAppRow(
    item: BlockableAppItemUi,
    onRemove: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIcon(
            packageName = item.packageName,
            size = 38.dp,
            cornerRadius = 11.dp,
            fallbackAbbr = item.displayName.take(2).uppercase(),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.displayName,
                style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.whitelist_row_sub),
                style = typography.xs.copy(lineHeight = 15.5.sp),
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            FocusHarborIcon(
                key = FocusHarborIcons.X,
                contentDescription = stringResource(R.string.quran_offline_remove),
                size = 16.dp,
                tint = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun AppStatusBadge(label: String, tint: Color) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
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
private fun ReelsCapsuleSwitch(checked: Boolean, onClick: () -> Unit) {
    val colors = FocusHarborTheme.colors
    val trackColor = if (checked) colors.primarySage else colors.outline
    val thumbOffset = if (checked) 21.dp else 3.dp
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 26.dp)
            .clip(RoundedCornerShape(13.dp))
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
                .size(20.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color.White),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppBottomSheet(
    appName: String,
    packageName: String,
    currentRule: TrackedAppEntity?,
    onDismiss: () -> Unit,
    onApplyMode: (mode: String, limit: Int?) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val currentMode = currentRule?.blockMode ?: AppBlockRulesRepository.BLOCK_MODE_NONE
    var draftLimitMinutes by remember(currentRule) {
        mutableIntStateOf(currentRule?.dailyLimitMinutes ?: AppBlockRulesRepository.DEFAULT_LIMIT_MINUTES)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.primaryText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = appName,
                style = typography.h3.copy(fontSize = 17.sp),
                color = colors.primaryText,
            )
            Text(
                text = stringResource(R.string.app_sheet_subtitle),
                style = typography.xs.copy(lineHeight = 15.5.sp),
                color = colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(4.dp))

            // Block entirely row
            SheetOptionRow(
                iconKey = FocusHarborIcons.LOCK_SCREEN_LOCK,
                title = stringResource(R.string.sheet_block_entirely),
                isSelected = currentMode == AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK,
                onClick = { onApplyMode(AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK, null) },
            )

            // Daily limit row with stepper
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FocusHarborIcon(
                        key = FocusHarborIcons.TIMER,
                        contentDescription = null,
                        size = 18.dp,
                        tint = colors.forestText,
                    )
                    Text(
                        text = stringResource(R.string.sheet_daily_limit),
                        style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                        color = colors.primaryText,
                        modifier = Modifier.weight(1f),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StepperButton(
                            text = "-",
                            onClick = {
                                draftLimitMinutes = (draftLimitMinutes - 5).coerceIn(
                                    AppBlockRulesRepository.MIN_LIMIT_MINUTES,
                                    AppBlockRulesRepository.MAX_LIMIT_MINUTES,
                                )
                            },
                        )
                        Text(
                            text = "$draftLimitMinutes min",
                            style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                            color = colors.primaryText,
                        )
                        StepperButton(
                            text = "+",
                            onClick = {
                                draftLimitMinutes = (draftLimitMinutes + 5).coerceIn(
                                    AppBlockRulesRepository.MIN_LIMIT_MINUTES,
                                    AppBlockRulesRepository.MAX_LIMIT_MINUTES,
                                )
                            },
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.primarySage)
                            .clickable {
                                onApplyMode(AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT, draftLimitMinutes)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.setup_continue),
                            style = typography.xs.copy(fontWeight = FontWeight.Bold, color = Color.White),
                        )
                    }
                }
            }

            // Whitelist row
            SheetOptionRow(
                iconKey = FocusHarborIcons.ACTION_CHECK,
                title = stringResource(R.string.sheet_whitelist),
                isSelected = currentMode == AppBlockRulesRepository.BLOCK_MODE_WHITELIST,
                onClick = { onApplyMode(AppBlockRulesRepository.BLOCK_MODE_WHITELIST, null) },
            )

            // Remove rule row (if rule exists)
            if (currentMode != AppBlockRulesRepository.BLOCK_MODE_NONE) {
                SheetOptionRow(
                    iconKey = FocusHarborIcons.X,
                    title = stringResource(R.string.sheet_remove_rule),
                    isSelected = false,
                    tint = colors.error,
                    onClick = { onApplyMode(AppBlockRulesRepository.BLOCK_MODE_NONE, null) },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SheetOptionRow(
    iconKey: String,
    title: String,
    isSelected: Boolean,
    tint: Color = FocusHarborTheme.colors.primaryText,
    onClick: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) colors.primarySage.copy(alpha = 0.15f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FocusHarborIcon(
            key = iconKey,
            contentDescription = null,
            size = 18.dp,
            tint = tint,
        )
        Text(
            text = title,
            style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
            color = tint,
            modifier = Modifier.weight(1f),
        )
        if (isSelected) {
            FocusHarborIcon(
                key = FocusHarborIcons.ACTION_CHECK,
                contentDescription = null,
                size = 16.dp,
                tint = colors.forestText,
            )
        }
    }
}

@Composable
private fun StepperButton(text: String, onClick: () -> Unit) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(colors.outline.copy(alpha = 0.6f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
            color = colors.primaryText,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppPickerBottomSheet(
    title: String,
    apps: List<LaunchableAppInfo>,
    onDismiss: () -> Unit,
    onSelectApp: (LaunchableAppInfo) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var pickerQuery by remember { mutableStateOf("") }

    val filtered = remember(apps, pickerQuery) {
        val q = pickerQuery.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter { it.displayName.lowercase().contains(q) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.primaryText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = typography.h3.copy(fontSize = 17.sp),
                color = colors.primaryText,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceVariant)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.SEARCH,
                    contentDescription = null,
                    size = 16.dp,
                    tint = colors.secondaryText,
                )
                androidx.compose.foundation.text.BasicTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = typography.body.copy(color = colors.primaryText, fontSize = 13.5.sp),
                    decorationBox = { innerTextField ->
                        if (pickerQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_installed_apps),
                                style = typography.body.copy(color = colors.secondaryText, fontSize = 13.5.sp),
                            )
                        }
                        innerTextField()
                    },
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
            ) {
                if (filtered.isEmpty()) {
                    item(key = "picker_empty") {
                        Text(
                            text = stringResource(R.string.no_apps_match),
                            style = typography.sm,
                            color = colors.secondaryText,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    items(
                        items = filtered,
                        key = { it.packageName },
                    ) { appInfo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectApp(appInfo) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AppIcon(
                                packageName = appInfo.packageName,
                                size = 36.dp,
                                cornerRadius = 10.dp,
                                fallbackAbbr = appInfo.displayName.take(2).uppercase(),
                            )
                            Text(
                                text = appInfo.displayName,
                                style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                                color = colors.primaryText,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockedWebsiteRow(
    item: WebsiteItemUi,
    onRemove: () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.primarySage.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            FocusHarborIcon(
                key = FocusHarborIcons.GLOBE,
                contentDescription = null,
                size = 18.dp,
                tint = colors.forestText,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.domain,
                style = typography.sm.copy(fontWeight = FontWeight.Bold, fontSize = 13.5.sp),
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.website_row_caption),
                style = typography.xs.copy(lineHeight = 15.5.sp),
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            FocusHarborIcon(
                key = FocusHarborIcons.X,
                contentDescription = stringResource(R.string.website_remove_cd),
                size = 16.dp,
                tint = colors.secondaryText,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWebsiteBottomSheet(
    invalidDomainError: String,
    onDismiss: () -> Unit,
    onAddDomain: (rawInput: String, onError: (String) -> Unit) -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val typography = FocusHarborTheme.typography
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var domainInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun submit() {
        onAddDomain(domainInput) { msg ->
            errorText = msg.ifBlank { invalidDomainError }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.primaryText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.website_add_title),
                style = typography.h3.copy(fontSize = 17.sp),
                color = colors.primaryText,
            )
            Text(
                text = stringResource(R.string.website_add_caption),
                style = typography.xs.copy(lineHeight = 15.5.sp),
                color = colors.secondaryText,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.background)
                    .border(
                        1.dp,
                        if (errorText != null) colors.error else colors.outline,
                        RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FocusHarborIcon(
                    key = FocusHarborIcons.GLOBE,
                    contentDescription = null,
                    size = 16.dp,
                    tint = colors.secondaryText,
                )
                BasicTextField(
                    value = domainInput,
                    onValueChange = {
                        domainInput = it
                        if (errorText != null) errorText = null
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = typography.body.copy(color = colors.primaryText, fontSize = 14.sp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { submit() },
                    ),
                    decorationBox = { innerTextField ->
                        if (domainInput.isEmpty()) {
                            Text(
                                text = "example.com",
                                style = typography.body.copy(color = colors.secondaryText, fontSize = 14.sp),
                            )
                        }
                        innerTextField()
                    },
                )
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = typography.xs.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.error,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.primarySage)
                    .clickable { submit() }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.website_add_btn),
                    style = typography.btn.copy(fontSize = 14.sp),
                    color = Color.White,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private val EMPTY_INSTALLED_SNAPSHOT = InstalledDeviceAppsSnapshot(
    launchableApps = emptyList(),
    systemApps = emptyList(),
    allInstalledLabels = emptyMap(),
)

@Composable
private fun GroupedCardRow(
    isFirst: Boolean,
    isLast: Boolean,
    showTopDivider: Boolean,
    cornerRadius: androidx.compose.ui.unit.Dp,
    dividerAlpha: Float = 0.55f,
    content: @Composable () -> Unit,
) {
    val colors = FocusHarborTheme.colors
    val outlineColor = colors.outline.copy(alpha = 0.7f)
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(cornerRadius)
        isFirst -> RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
        isLast -> RoundedCornerShape(bottomStart = cornerRadius, bottomEnd = cornerRadius)
        else -> RectangleShape
    }

    val containerModifier = when {
        isFirst && isLast -> Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, outlineColor, shape)
        isFirst -> Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .drawBehind {
                val r = cornerRadius.toPx()
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height + r),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(stroke),
                )
            }
        isLast -> Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .drawBehind {
                val r = cornerRadius.toPx()
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(stroke / 2f, -r),
                    size = Size(size.width - stroke, size.height + r - stroke / 2f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(stroke),
                )
            }
        else -> Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawLine(
                    color = outlineColor,
                    start = Offset(stroke / 2f, 0f),
                    end = Offset(stroke / 2f, size.height),
                    strokeWidth = stroke,
                )
                drawLine(
                    color = outlineColor,
                    start = Offset(size.width - stroke / 2f, 0f),
                    end = Offset(size.width - stroke / 2f, size.height),
                    strokeWidth = stroke,
                )
            }
    }

    Column(modifier = containerModifier) {
        if (showTopDivider) {
            HorizontalDivider(
                color = colors.outline.copy(alpha = dividerAlpha),
                thickness = 1.dp,
            )
        }
        content()
    }
}

