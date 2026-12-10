package com.focusharbor.service.accessibility

import com.focusharbor.data.db.entity.TrackedAppEntity
import com.focusharbor.data.repository.AppBlockRulesRepository

enum class AppBlockReason {
    FULL_BLOCK,
    LIMIT_REACHED,
    FOCUS_PROFILE,
}

sealed interface AppBlockDecision {
    data object None : AppBlockDecision
    data class Warning(val remainingMinutes: Int) : AppBlockDecision
    data class Blocked(val reason: AppBlockReason) : AppBlockDecision
}

/**
 * Pure JVM-testable App Blocker policy evaluation (`02_AppFlow.md` §6, `05_Schema.md` §2.2).
 *
 * Agent-chosen threshold (flagged per Task 2.4 spec): warns when `remaining <= 5` minutes.
 */
object AppBlockPolicy {

    const val WARNING_THRESHOLD_MINUTES = 5

    /**
     * App Blocker Temporary Unlock is scoped to its per-app rule. A separate active Focus Profile
     * remains restrictive until its own bypass flow is wired (Task 2.7a).
     */
    fun applyFocusProfileBlock(
        appBlockDecision: AppBlockDecision,
        focusProfileBlocksPackage: Boolean,
    ): AppBlockDecision = when {
        appBlockDecision is AppBlockDecision.Blocked -> appBlockDecision
        focusProfileBlocksPackage -> AppBlockDecision.Blocked(AppBlockReason.FOCUS_PROFILE)
        else -> appBlockDecision
    }

    fun evaluate(
        rule: TrackedAppEntity?,
        usedMinutesToday: Int,
        tempUnlocked: Boolean = false,
    ): AppBlockDecision {
        if (tempUnlocked || rule == null) return AppBlockDecision.None
        if (rule.category == AppBlockRulesRepository.CATEGORY_SYSTEM) return AppBlockDecision.None

        return when (rule.blockMode) {
            AppBlockRulesRepository.BLOCK_MODE_NONE,
            AppBlockRulesRepository.BLOCK_MODE_WHITELIST -> AppBlockDecision.None
            AppBlockRulesRepository.BLOCK_MODE_FULL_BLOCK -> AppBlockDecision.Blocked(AppBlockReason.FULL_BLOCK)
            AppBlockRulesRepository.BLOCK_MODE_TIME_LIMIT -> {
                val limit = rule.dailyLimitMinutes ?: return AppBlockDecision.None
                if (limit <= 0) return AppBlockDecision.None
                val safeUsed = usedMinutesToday.coerceAtLeast(0)
                val remaining = limit - safeUsed
                when {
                    remaining <= 0 -> AppBlockDecision.Blocked(AppBlockReason.LIMIT_REACHED)
                    remaining <= WARNING_THRESHOLD_MINUTES -> AppBlockDecision.Warning(remaining)
                    else -> AppBlockDecision.None
                }
            }
            else -> AppBlockDecision.None
        }
    }
}
