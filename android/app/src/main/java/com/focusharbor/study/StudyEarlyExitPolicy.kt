package com.focusharbor.study

import com.focusharbor.data.repository.AllowanceFundingSource
import com.focusharbor.data.repository.PauseAllowanceRepository
import kotlin.math.ceil

data class EarlyExitFundingEvaluation(
    val fixedMinutes: Int,
    val poolEligible: Boolean,
    val grantEligible: Boolean,
    val selectedFunding: AllowanceFundingSource,
    val confirmEnabled: Boolean,
    val anyFundingAvailable: Boolean,
)

/**
 * Pure policy for Study Break Early Exit (`02_AppFlow.md` §8b / §9a):
 * - Single fixed draw equal to the remaining break minutes (rounded up to whole minutes).
 * - Shared pool is allowed only when it can fund the full fixed break draw.
 * - Extra Emergency Grant is allowed only when at least one grant remains AND fixedMinutes <= 10.
 * - No duration chips and no Custom option; a grant is never auto-selected silently.
 */
object StudyEarlyExitPolicy {
    const val MAX_FIXED_MINUTES = 180
    const val GRANT_CAP_MINUTES = PauseAllowanceRepository.GRANT_MINUTES

    fun remainingBreakMinutes(remainingSeconds: Int): Int? {
        if (remainingSeconds <= 0) return null
        return ceil(remainingSeconds / 60.0).toInt().coerceIn(1, MAX_FIXED_MINUTES)
    }

    fun isPoolFundedAllowed(availableSecondsToday: Int, fixedMinutes: Int): Boolean {
        if (fixedMinutes !in 1..MAX_FIXED_MINUTES) return false
        return availableSecondsToday >= fixedMinutes * 60
    }

    fun isGrantFundedAllowed(grantsAvailable: Int, fixedMinutes: Int): Boolean {
        if (fixedMinutes !in 1..GRANT_CAP_MINUTES) return false
        return grantsAvailable > 0
    }

    fun evaluate(
        fixedMinutes: Int,
        availableSecondsToday: Int,
        grantsAvailable: Int,
        requestedFunding: AllowanceFundingSource,
    ): EarlyExitFundingEvaluation {
        val poolEligible = isPoolFundedAllowed(availableSecondsToday, fixedMinutes)
        val grantEligible = isGrantFundedAllowed(grantsAvailable, fixedMinutes)
        val confirmEnabled = when (requestedFunding) {
            AllowanceFundingSource.SHARED_POOL -> poolEligible
            AllowanceFundingSource.EXTRA_GRANT -> grantEligible
        }
        return EarlyExitFundingEvaluation(
            fixedMinutes = fixedMinutes,
            poolEligible = poolEligible,
            grantEligible = grantEligible,
            selectedFunding = requestedFunding,
            confirmEnabled = confirmEnabled,
            anyFundingAvailable = poolEligible || grantEligible,
        )
    }
}
