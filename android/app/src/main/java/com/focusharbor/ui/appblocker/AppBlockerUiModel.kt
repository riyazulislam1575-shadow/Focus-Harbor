package com.focusharbor.ui.appblocker

import com.focusharbor.data.db.entity.BlockedWebsiteEntity
import com.focusharbor.data.db.entity.TrackedAppEntity
import com.focusharbor.data.repository.AppBlockRulesRepository
import com.focusharbor.data.repository.BlockedWebsiteRepository
import com.focusharbor.platform.LaunchableAppInfo
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.service.accessibility.RedirectUrlValidation
import com.focusharbor.service.accessibility.WebsiteBlockPolicy

enum class AppBlockerSegment {
    APPS,
    WEBSITES,
    WHITELIST,
    RULES,
}

enum class AppBlockerHeaderStatus {
    OFF,
    PERMISSION_REQUIRED,
    ACTIVE,
    INACTIVE,
}

enum class AdultContentDnsBadge {
    DNS_ON,
    DNS_OFF,
}

data class WebsiteItemUi(
    val id: Long,
    val domain: String,
)

data class BlockableAppItemUi(
    val packageName: String,
    val displayName: String,
    val blockMode: String,
    val dailyLimitMinutes: Int?,
    val usedMinutesToday: Int,
    val progressPercent: Int,
    val isLimitReached: Boolean,
    val formattedUsedTime: String,
)

data class SystemAppItemUi(
    val slot: String,
    val packageName: String?,
    val displayName: String,
    val fallbackAbbr: String,
)

data class AppBlockerUiState(
    val searchQuery: String = "",
    val segment: AppBlockerSegment = AppBlockerSegment.APPS,
    val headerStatus: AppBlockerHeaderStatus = AppBlockerHeaderStatus.OFF,
    val accessibilityOperational: Boolean = true,
    val protectionEnabled: Boolean = false,
    val blockableApps: List<BlockableAppItemUi> = emptyList(),
    val systemApps: List<SystemAppItemUi> = emptyList(),
    val whitelistedApps: List<BlockableAppItemUi> = emptyList(),
    val configuredApps: List<BlockableAppItemUi> = emptyList(),
    val blockedWebsites: List<WebsiteItemUi> = emptyList(),
    val adultContentDnsBadge: AdultContentDnsBadge = AdultContentDnsBadge.DNS_OFF,
    val selectedAppForSheet: BlockableAppItemUi? = null,
    val showAddWhitelistPicker: Boolean = false,
    val availablePickerApps: List<LaunchableAppInfo> = emptyList(),
)

object AppBlockerUiBuilder {

    fun determineHeaderStatus(
        accessibilityOperational: Boolean,
        protectionEnabled: Boolean,
        rules: List<TrackedAppEntity>,
    ): AppBlockerHeaderStatus {
        val hasActiveRule = rules.any {
            it.blockMode == AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK ||
                it.blockMode == AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT
        }
        if (!hasActiveRule) return AppBlockerHeaderStatus.OFF
        if (!accessibilityOperational) return AppBlockerHeaderStatus.PERMISSION_REQUIRED
        return if (protectionEnabled) AppBlockerHeaderStatus.ACTIVE else AppBlockerHeaderStatus.INACTIVE
    }

    fun formatUsedTime(usedMinutes: Int): String {
        val safe = usedMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return if (hours > 0) {
            "${hours}h ${mins}m"
        } else {
            "${mins}m"
        }
    }

    fun buildBlockableItem(
        packageName: String,
        displayName: String,
        rule: TrackedAppEntity?,
        usedMinutes: Int,
    ): BlockableAppItemUi {
        val mode = rule?.blockMode ?: AppBlockRulesRepository.BLOCK_MODE_NONE
        val limit = rule?.dailyLimitMinutes
        val isLimit = mode == AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT && limit != null && limit > 0
        val pct = if (isLimit) {
            ((usedMinutes.toFloat() / limit.toFloat()) * 100f).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val limitReached = isLimit && usedMinutes >= limit!!
        return BlockableAppItemUi(
            packageName = packageName,
            displayName = displayName,
            blockMode = mode,
            dailyLimitMinutes = limit,
            usedMinutesToday = usedMinutes,
            progressPercent = pct,
            isLimitReached = limitReached,
            formattedUsedTime = formatUsedTime(usedMinutes),
        )
    }

    fun systemAppLazyKey(item: SystemAppItemUi): String = "sys-${item.slot}"

    fun buildConfiguredApps(
        rules: List<TrackedAppEntity>,
        usageMinutesByPackage: Map<String, Int>,
        searchQuery: String = "",
    ): List<BlockableAppItemUi> {
        val query = searchQuery.trim().lowercase()
        return rules.asSequence()
            .filter {
                it.blockMode == AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK ||
                    it.blockMode == AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT
            }
            .filter { query.isEmpty() || it.displayName.lowercase().contains(query) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })
            .map { rule ->
                buildBlockableItem(
                    packageName = rule.packageName,
                    displayName = rule.displayName,
                    rule = rule,
                    usedMinutes = usageMinutesByPackage[rule.packageName] ?: 0,
                )
            }
            .toList()
    }
}

object WebsiteBlockerUiBuilder {

    fun buildWebsiteList(entities: List<BlockedWebsiteEntity>): List<WebsiteItemUi> =
        entities.map { entity ->
            WebsiteItemUi(
                id = entity.id,
                domain = entity.domainOrUrlPattern,
            )
        }

    fun resolveAdultContentDnsBadge(environment: ProtectionEnvironmentStatus): AdultContentDnsBadge =
        if (environment.isPrivateDnsValid) {
            AdultContentDnsBadge.DNS_ON
        } else {
            AdultContentDnsBadge.DNS_OFF
        }

    fun validateDomainInput(rawInput: String): String? {
        val normalized = BlockedWebsiteRepository.normalizeDomain(rawInput)
        return if (BlockedWebsiteRepository.isValidDomain(normalized)) {
            null
        } else {
            BlockedWebsiteRepository.INVALID_DOMAIN_ERROR
        }
    }

    fun validateRedirectUrlInput(rawInput: String): RedirectUrlValidation =
        WebsiteBlockPolicy.validateRedirectUrl(rawInput)
}
