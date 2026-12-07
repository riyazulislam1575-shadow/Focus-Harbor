package com.focusharbor.platform

import com.focusharbor.data.repository.PrototypeDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityFailSafeTest {

    private fun healthyEnv(
        accessibilityGranted: Boolean = true,
        accessibilityRunning: Boolean = true,
    ) = ProtectionEnvironmentStatus(
        privateDnsActive = true,
        privateDnsHostname = PrototypeDefaults.REQUIRED_PRIVATE_DNS_HOST,
        hasActiveNetwork = true,
        displayOverOtherAppsGranted = true,
        accessibilityGranted = accessibilityGranted,
        accessibilityRunning = accessibilityRunning,
        ignoringBatteryOptimizations = true,
    )

    @Test
    fun classifyAccessibilityStateDistinguishesOperationalRevokedAndStopped() {
        assertEquals(
            AccessibilityGateState.OPERATIONAL,
            AccessibilityBlockingGuard.classifyAccessibilityState(
                healthyEnv(accessibilityGranted = true, accessibilityRunning = true),
            ),
        )
        assertEquals(
            AccessibilityGateState.PERMISSION_REVOKED,
            AccessibilityBlockingGuard.classifyAccessibilityState(
                healthyEnv(accessibilityGranted = false, accessibilityRunning = false),
            ),
        )
        assertEquals(
            AccessibilityGateState.PERMISSION_REVOKED,
            AccessibilityBlockingGuard.classifyAccessibilityState(
                healthyEnv(accessibilityGranted = false, accessibilityRunning = true),
            ),
        )
        assertEquals(
            AccessibilityGateState.SERVICE_STOPPED,
            AccessibilityBlockingGuard.classifyAccessibilityState(
                healthyEnv(accessibilityGranted = true, accessibilityRunning = false),
            ),
        )
    }

    @Test
    fun blockingStrictlyNoOpsWhenAccessibilityIsRevokedOrStopped() {
        val revoked = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = true,
            env = healthyEnv(accessibilityGranted = false, accessibilityRunning = false),
            packageName = "com.instagram.android",
        )
        assertEquals(
            BlockingGateDecision.NoOp(BlockingNoOpReason.ACCESSIBILITY_REVOKED),
            revoked,
        )
        assertFalse(
            AccessibilityBlockingGuard.canEnforceBlocking(
                protectionEnabled = true,
                env = healthyEnv(accessibilityGranted = false, accessibilityRunning = false),
                packageName = "com.instagram.android",
            ),
        )

        val stopped = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = true,
            env = healthyEnv(accessibilityGranted = true, accessibilityRunning = false),
            packageName = "com.instagram.android",
        )
        assertEquals(
            BlockingGateDecision.NoOp(BlockingNoOpReason.ACCESSIBILITY_STOPPED),
            stopped,
        )
        assertFalse(
            AccessibilityBlockingGuard.canEnforceBlocking(
                protectionEnabled = true,
                env = healthyEnv(accessibilityGranted = true, accessibilityRunning = false),
                packageName = "com.instagram.android",
            ),
        )
    }

    @Test
    fun blockingNoOpsWhenProtectionOffPausedOrSystemAppExempt() {
        val systemExempt = setOf("com.android.dialer", "com.android.camera2")
        assertEquals(
            BlockingGateDecision.NoOp(BlockingNoOpReason.SYSTEM_APP_EXEMPT),
            AccessibilityBlockingGuard.evaluateBlockingGate(
                protectionEnabled = true,
                env = healthyEnv(),
                packageName = "com.android.dialer",
                systemExemptPackages = systemExempt,
            ),
        )

        assertEquals(
            BlockingGateDecision.NoOp(BlockingNoOpReason.PROTECTION_OFF),
            AccessibilityBlockingGuard.evaluateBlockingGate(
                protectionEnabled = false,
                env = healthyEnv(),
                packageName = "com.instagram.android",
            ),
        )

        assertEquals(
            BlockingGateDecision.NoOp(BlockingNoOpReason.PROTECTION_PAUSED),
            AccessibilityBlockingGuard.evaluateBlockingGate(
                protectionEnabled = true,
                env = healthyEnv(),
                isPaused = true,
                packageName = "com.instagram.android",
            ),
        )
    }

    @Test
    fun blockingEnforcesOnlyWhenOperationalProtectedUnpausedAndNotExempt() {
        val decision = AccessibilityBlockingGuard.evaluateBlockingGate(
            protectionEnabled = true,
            env = healthyEnv(),
            isPaused = false,
            packageName = "com.instagram.android",
            systemExemptPackages = setOf("com.android.dialer"),
        )
        assertEquals(BlockingGateDecision.Enforce, decision)
        assertTrue(
            AccessibilityBlockingGuard.canEnforceBlocking(
                protectionEnabled = true,
                env = healthyEnv(),
                isPaused = false,
                packageName = "com.instagram.android",
                systemExemptPackages = setOf("com.android.dialer"),
            ),
        )
    }
}
