package com.focusharbor.study

import com.focusharbor.data.repository.AllowanceFundingSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyEarlyExitPolicyTest {

    @Test
    fun remainingBreakMinutesRoundsUpWholeSecondsAndRejectsNonPositive() {
        assertNull(StudyEarlyExitPolicy.remainingBreakMinutes(0))
        assertNull(StudyEarlyExitPolicy.remainingBreakMinutes(-5))
        assertEquals(1, StudyEarlyExitPolicy.remainingBreakMinutes(1))
        assertEquals(1, StudyEarlyExitPolicy.remainingBreakMinutes(60))
        assertEquals(2, StudyEarlyExitPolicy.remainingBreakMinutes(61))
        assertEquals(5, StudyEarlyExitPolicy.remainingBreakMinutes(300))
        assertEquals(6, StudyEarlyExitPolicy.remainingBreakMinutes(301))
    }

    @Test
    fun poolIsAllowedOnlyWhenItCanFundTheFullFixedAmount() {
        assertFalse(StudyEarlyExitPolicy.isPoolFundedAllowed(availableSecondsToday = 299, fixedMinutes = 5))
        assertTrue(StudyEarlyExitPolicy.isPoolFundedAllowed(availableSecondsToday = 300, fixedMinutes = 5))
        assertTrue(StudyEarlyExitPolicy.isPoolFundedAllowed(availableSecondsToday = 900, fixedMinutes = 15))
    }

    @Test
    fun extraGrantIsAllowedOnlyWithinGrantLimitAndWhenGrantsRemain() {
        assertTrue(StudyEarlyExitPolicy.isGrantFundedAllowed(grantsAvailable = 1, fixedMinutes = 10))
        assertFalse(StudyEarlyExitPolicy.isGrantFundedAllowed(grantsAvailable = 2, fixedMinutes = 11))
        assertFalse(StudyEarlyExitPolicy.isGrantFundedAllowed(grantsAvailable = 0, fixedMinutes = 5))
    }

    @Test
    fun evaluateReflectsFullPoolOrGrantFallbackWithoutAutoSelectingGrant() {
        val poolShortGrantReady = StudyEarlyExitPolicy.evaluate(
            fixedMinutes = 5,
            availableSecondsToday = 240,
            grantsAvailable = 1,
            requestedFunding = AllowanceFundingSource.SHARED_POOL,
        )
        assertFalse(poolShortGrantReady.poolEligible)
        assertTrue(poolShortGrantReady.grantEligible)
        assertFalse(poolShortGrantReady.confirmEnabled)
        assertTrue(poolShortGrantReady.anyFundingAvailable)

        val grantSelected = StudyEarlyExitPolicy.evaluate(
            fixedMinutes = 5,
            availableSecondsToday = 240,
            grantsAvailable = 1,
            requestedFunding = AllowanceFundingSource.EXTRA_GRANT,
        )
        assertTrue(grantSelected.confirmEnabled)

        val longBreakBothIneligible = StudyEarlyExitPolicy.evaluate(
            fixedMinutes = 15,
            availableSecondsToday = 600,
            grantsAvailable = 2,
            requestedFunding = AllowanceFundingSource.EXTRA_GRANT,
        )
        assertFalse(longBreakBothIneligible.poolEligible)
        assertFalse(longBreakBothIneligible.grantEligible)
        assertFalse(longBreakBothIneligible.confirmEnabled)
        assertFalse(longBreakBothIneligible.anyFundingAvailable)
    }
}
