package com.focusharbor.service.accessibility

import com.focusharbor.data.db.entity.ScheduleEntity
import com.focusharbor.data.db.entity.TrackedAppEntity
import com.focusharbor.data.repository.PauseAllowanceRepository
import com.focusharbor.ui.allowance.AllowanceRequestUiModel
import java.time.LocalDateTime
import java.util.Locale

sealed interface RuntimeEnforcementAction {
    data object None : RuntimeEnforcementAction

    data class ShowWarningBanner(
        val packageName: String,
        val appLabel: String,
        val remainingMinutes: Int,
        val dailyLimitMinutes: Int,
    ) : RuntimeEnforcementAction

    data class ShowAppBlockCard(
        val packageName: String,
        val appLabel: String,
        val reason: AppBlockReason,
        val usedMinutes: Int = 0,
        val dailyLimitMinutes: Int = 0,
        val profileId: String? = null,
        val profileName: String? = null,
        val profileEndTimeLabel: String? = null,
        val profileEndsTomorrow: Boolean = false,
        val profileMutesNotifications: Boolean = false,
    ) : RuntimeEnforcementAction

    data class ShowReelsBlockCard(
        val packageName: String,
        val appLabel: String,
        val platform: AppPlatform,
        val surface: DetectedSurface,
        val attemptNumber: Int?,
        val maxAttempts: Int,
        val countsTowardLock: Boolean,
        val isFullAppBlock: Boolean,
    ) : RuntimeEnforcementAction

    data class ShowHardLock(
        val remainingSeconds: Int,
        val untilElapsedRealtimeMs: Long,
        val triggeredBySafetyMode: Boolean,
        val sourceLabel: String,
    ) : RuntimeEnforcementAction
}

data class HardLockMeta(
    val triggeredBySafetyMode: Boolean,
    val sourceLabel: String,
)

/**
 * Tracks pre-limit warnings per `(packageName, dayKey, remainingMinutes)` so entering a foreground
 * window near the daily limit warns without repeatedly spamming the user inside the same minute.
 */
class RuntimeWarningDeduplicator {
    private val lock = Any()
    private var trackedDayKey: String? = null
    private val warnedByPackage = mutableMapOf<String, Int>()

    fun shouldWarn(
        packageName: String,
        remainingMinutes: Int,
        dayKey: String,
    ): Boolean = synchronized(lock) {
        if (packageName.isBlank() || remainingMinutes <= 0) return@synchronized false
        if (trackedDayKey != dayKey) {
            trackedDayKey = dayKey
            warnedByPackage.clear()
        }
        val previousRemaining = warnedByPackage[packageName]
        if (previousRemaining != null && previousRemaining <= remainingMinutes) {
            return@synchronized false
        }
        warnedByPackage[packageName] = remainingMinutes
        true
    }

    fun clearPackage(packageName: String) {
        synchronized(lock) {
            warnedByPackage.remove(packageName)
        }
    }

    fun clearAll() {
        synchronized(lock) {
            trackedDayKey = null
            warnedByPackage.clear()
        }
    }
}

data class AllowanceHandoffPayload(
    val sourceAction: String,
    val scopeDescription: String,
    val targetPackageName: String? = null,
    val targetId: String? = null,
) {
    fun toUiModel(): AllowanceRequestUiModel? {
        if (scopeDescription.isBlank()) return null
        return when (sourceAction) {
            PauseAllowanceRepository.SOURCE_APP_BLOCKER -> {
                val pkg = targetPackageName?.takeIf { it.isNotBlank() } ?: return null
                AllowanceRequestUiModel(
                    sourceAction = PauseAllowanceRepository.SOURCE_APP_BLOCKER,
                    scopeDescription = scopeDescription,
                    targetPackageName = pkg,
                )
            }
            PauseAllowanceRepository.SOURCE_FOCUS_PROFILE -> {
                val profileId = targetId?.takeIf { it.isNotBlank() } ?: return null
                AllowanceRequestUiModel.focusProfile(
                    profileId = profileId,
                    profileName = scopeDescription,
                )
            }
            PauseAllowanceRepository.SOURCE_REELS_SHORTS -> {
                AllowanceRequestUiModel.reelsShorts(scopeDescription = scopeDescription)
            }
            else -> null
        }
    }
}

/**
 * Pure JVM-testable mapper from App Blocker / Focus Profile / Reels & Shorts runtime decisions
 * to Task 2.10 enforcement actions, force-exit rules, and PIN-bypass allowance requests.
 */
object RuntimeEnforcementPolicy {

    const val ACTION_OPEN_ALLOWANCE_FROM_BLOCK = "com.focusharbor.action.OPEN_ALLOWANCE_FROM_BLOCK"
    const val EXTRA_ALLOWANCE_SOURCE_ACTION = "extra_allowance_source_action"
    const val EXTRA_ALLOWANCE_SCOPE = "extra_allowance_scope"
    const val EXTRA_ALLOWANCE_TARGET_PACKAGE = "extra_allowance_target_package"
    const val EXTRA_ALLOWANCE_TARGET_ID = "extra_allowance_target_id"

    fun resolveAppBlockerAction(
        packageName: String,
        appLabel: String,
        decision: AppBlockDecision,
        rule: TrackedAppEntity?,
        usedMinutesToday: Int,
        blockingSchedule: ScheduleEntity?,
        now: LocalDateTime,
        is24Hour: Boolean = false,
        amLabel: String = "AM",
        pmLabel: String = "PM",
        warningDeduplicator: RuntimeWarningDeduplicator? = null,
    ): RuntimeEnforcementAction {
        val safeLabel = appLabel.ifBlank { rule?.displayName?.takeIf { it.isNotBlank() } ?: packageName }
        return when (decision) {
            AppBlockDecision.None -> RuntimeEnforcementAction.None
            is AppBlockDecision.Warning -> {
                val dayKey = now.toLocalDate().toString()
                val shouldWarn = warningDeduplicator?.shouldWarn(
                    packageName = packageName,
                    remainingMinutes = decision.remainingMinutes,
                    dayKey = dayKey,
                ) ?: true
                if (!shouldWarn) {
                    RuntimeEnforcementAction.None
                } else {
                    RuntimeEnforcementAction.ShowWarningBanner(
                        packageName = packageName,
                        appLabel = safeLabel,
                        remainingMinutes = decision.remainingMinutes,
                        dailyLimitMinutes = rule?.dailyLimitMinutes ?: 0,
                    )
                }
            }
            is AppBlockDecision.Blocked -> when (decision.reason) {
                AppBlockReason.FULL_BLOCK -> RuntimeEnforcementAction.ShowAppBlockCard(
                    packageName = packageName,
                    appLabel = safeLabel,
                    reason = AppBlockReason.FULL_BLOCK,
                )
                AppBlockReason.LIMIT_REACHED -> RuntimeEnforcementAction.ShowAppBlockCard(
                    packageName = packageName,
                    appLabel = safeLabel,
                    reason = AppBlockReason.LIMIT_REACHED,
                    usedMinutes = usedMinutesToday.coerceAtLeast(0),
                    dailyLimitMinutes = (rule?.dailyLimitMinutes ?: 0).coerceAtLeast(0),
                )
                AppBlockReason.FOCUS_PROFILE -> {
                    val schedule = blockingSchedule
                    val endFormatted = schedule?.let {
                        formatProfileEndTime(
                            hhmm = it.endTime,
                            is24Hour = is24Hour,
                            amLabel = amLabel,
                            pmLabel = pmLabel,
                        )
                    }
                    val endsTomorrow = schedule?.let {
                        isPreMidnightOvernightWindow(
                            startHhmm = it.startTime,
                            endHhmm = it.endTime,
                            now = now,
                        )
                    } ?: false
                    RuntimeEnforcementAction.ShowAppBlockCard(
                        packageName = packageName,
                        appLabel = safeLabel,
                        reason = AppBlockReason.FOCUS_PROFILE,
                        profileId = schedule?.id,
                        profileName = schedule?.name,
                        profileEndTimeLabel = endFormatted,
                        profileEndsTomorrow = endsTomorrow,
                        profileMutesNotifications = schedule?.silenceNotifications == true,
                    )
                }
            }
        }
    }

    fun resolveReelsAction(
        decision: AttemptDecision,
        appLabel: String,
        hardLockMeta: HardLockMeta? = null,
    ): RuntimeEnforcementAction {
        return when (decision) {
            is AttemptDecision.Ignored -> RuntimeEnforcementAction.None
            is AttemptDecision.BlockCardRequest -> RuntimeEnforcementAction.ShowReelsBlockCard(
                packageName = decision.packageName,
                appLabel = appLabel.ifBlank { defaultAppDisplayName(decision.platform) },
                platform = decision.platform,
                surface = decision.surface,
                attemptNumber = decision.attemptNumber,
                maxAttempts = decision.maxAttempts,
                countsTowardLock = true,
                isFullAppBlock = decision.surface == DetectedSurface.TIKTOK_FULL,
            )
            is AttemptDecision.NonCountedBlockCardRequest -> RuntimeEnforcementAction.ShowReelsBlockCard(
                packageName = decision.packageName,
                appLabel = appLabel.ifBlank { defaultAppDisplayName(decision.platform) },
                platform = decision.platform,
                surface = decision.surface,
                attemptNumber = null,
                maxAttempts = AttemptDecision.MAX_ATTEMPTS,
                countsTowardLock = false,
                isFullAppBlock = false,
            )
            is AttemptDecision.HardLockRequest -> RuntimeEnforcementAction.ShowHardLock(
                remainingSeconds = decision.lockDurationSeconds,
                untilElapsedRealtimeMs = 0L,
                triggeredBySafetyMode = decision.triggeredBySafetyMode,
                sourceLabel = decision.sourceLabel,
            )
            is AttemptDecision.HardLockInProgress -> RuntimeEnforcementAction.ShowHardLock(
                remainingSeconds = decision.remainingSeconds,
                untilElapsedRealtimeMs = decision.untilElapsedRealtimeMs,
                triggeredBySafetyMode = hardLockMeta?.triggeredBySafetyMode == true,
                sourceLabel = hardLockMeta?.sourceLabel ?: AttemptDecision.SOURCE_REELS_SHORTS,
            )
        }
    }

    fun resolveOngoingHardLockAction(
        remainingSeconds: Int,
        untilElapsedRealtimeMs: Long = 0L,
        hardLockMeta: HardLockMeta? = null,
    ): RuntimeEnforcementAction.ShowHardLock? {
        if (remainingSeconds <= 0) return null
        return RuntimeEnforcementAction.ShowHardLock(
            remainingSeconds = remainingSeconds,
            untilElapsedRealtimeMs = untilElapsedRealtimeMs,
            triggeredBySafetyMode = hardLockMeta?.triggeredBySafetyMode == true,
            sourceLabel = hardLockMeta?.sourceLabel ?: AttemptDecision.SOURCE_REELS_SHORTS,
        )
    }

    /**
     * Only blocked screens (`AppBlocker`, `FocusProfile`, counted `Reels`, `HardLock`) force-exit
     * the app (`GLOBAL_ACTION_HOME`). Pre-limit warnings and YouTube Comments keep the app open
     * so warnings remain informational and YouTube video playback continues (`02_AppFlow.md` §4, §6).
     */
    fun shouldExitAppForAction(action: RuntimeEnforcementAction): Boolean = when (action) {
        RuntimeEnforcementAction.None,
        is RuntimeEnforcementAction.ShowWarningBanner -> false
        is RuntimeEnforcementAction.ShowAppBlockCard,
        is RuntimeEnforcementAction.ShowHardLock -> true
        is RuntimeEnforcementAction.ShowReelsBlockCard -> action.countsTowardLock
    }

    /**
     * Enforces the single-primary-action & bypass eligibility rules (`02_AppFlow.md` §4, §6, §7, §8h):
     * - App Blocker (`FULL_BLOCK` / `LIMIT_REACHED`) -> `SOURCE_APP_BLOCKER`
     * - Focus Profile (`FOCUS_PROFILE`, when profile id & name known) -> `SOURCE_FOCUS_PROFILE`
     * - Reels & Shorts (counted attempt cards 1..2) -> `SOURCE_REELS_SHORTS`
     * - Non-counted YouTube Comments, Hard Lock, and Warning Banner -> `null` (no PIN bypass offered)
     */
    fun toAllowancePayload(
        action: RuntimeEnforcementAction,
        reelsScopeLabel: String = AttemptDecision.SOURCE_REELS_SHORTS,
    ): AllowanceHandoffPayload? = when (action) {
        is RuntimeEnforcementAction.ShowAppBlockCard -> when (action.reason) {
            AppBlockReason.FULL_BLOCK,
            AppBlockReason.LIMIT_REACHED -> AllowanceHandoffPayload(
                sourceAction = PauseAllowanceRepository.SOURCE_APP_BLOCKER,
                scopeDescription = action.appLabel,
                targetPackageName = action.packageName,
            )
            AppBlockReason.FOCUS_PROFILE -> {
                val id = action.profileId?.takeIf { it.isNotBlank() }
                val name = action.profileName?.takeIf { it.isNotBlank() }
                if (id != null && name != null) {
                    AllowanceHandoffPayload(
                        sourceAction = PauseAllowanceRepository.SOURCE_FOCUS_PROFILE,
                        scopeDescription = name,
                        targetId = id,
                    )
                } else {
                    null
                }
            }
        }
        is RuntimeEnforcementAction.ShowReelsBlockCard -> if (action.countsTowardLock) {
            AllowanceHandoffPayload(
                sourceAction = PauseAllowanceRepository.SOURCE_REELS_SHORTS,
                scopeDescription = reelsScopeLabel.ifBlank { AttemptDecision.SOURCE_REELS_SHORTS },
            )
        } else {
            null
        }
        is RuntimeEnforcementAction.ShowWarningBanner,
        is RuntimeEnforcementAction.ShowHardLock,
        RuntimeEnforcementAction.None -> null
    }

    fun formatProfileEndTime(
        hhmm: String,
        is24Hour: Boolean,
        amLabel: String = "AM",
        pmLabel: String = "PM",
    ): String {
        val totalMinutes = ActiveProfilePolicy.parseMinutes(hhmm) ?: return hhmm
        val hour24 = (totalMinutes / 60) % 24
        val minute = totalMinutes % 60
        if (is24Hour) {
            return String.format(Locale.US, "%02d:%02d", hour24, minute)
        }
        val h12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        val suffix = if (hour24 >= 12) pmLabel else amLabel
        return String.format(Locale.US, "%d:%02d %s", h12, minute, suffix)
    }

    fun isPreMidnightOvernightWindow(
        startHhmm: String,
        endHhmm: String,
        now: LocalDateTime,
    ): Boolean {
        val startMin = ActiveProfilePolicy.parseMinutes(startHhmm) ?: return false
        val endMin = ActiveProfilePolicy.parseMinutes(endHhmm) ?: return false
        if (endMin > startMin) return false
        val currentMin = now.hour * 60 + now.minute
        return currentMin >= startMin
    }

    fun defaultAppDisplayName(platform: AppPlatform): String = when (platform) {
        AppPlatform.FACEBOOK -> "Facebook"
        AppPlatform.FACEBOOK_LITE -> "Facebook Lite"
        AppPlatform.INSTAGRAM -> "Instagram"
        AppPlatform.YOUTUBE -> "YouTube"
        AppPlatform.TIKTOK -> "TikTok"
    }
}
