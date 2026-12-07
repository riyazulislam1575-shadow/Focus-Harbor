package com.focusharbor.platform

/**
 * Accessibility operational classification (`02_AppFlow.md` §15 / `core.js` `serviceRunning()`).
 * Distinguishes between OS permission revoked vs granted-but-stopped by the OS/OEM (`accDead`).
 */
enum class AccessibilityGateState {
    OPERATIONAL,
    PERMISSION_REVOKED,
    SERVICE_STOPPED,
}

enum class BlockingNoOpReason {
    SYSTEM_APP_EXEMPT,
    ACCESSIBILITY_REVOKED,
    ACCESSIBILITY_STOPPED,
    PROTECTION_OFF,
    PROTECTION_PAUSED,
}

sealed interface BlockingGateDecision {
    data object Enforce : BlockingGateDecision
    data class NoOp(val reason: BlockingNoOpReason) : BlockingGateDecision
}

/**
 * Central fail-safe gate for Accessibility-dependent blocking (`06_Plan.md` Task 1.8, `02_AppFlow.md` §20).
 *
 * Guarantees:
 * - Standing system apps (Dialer, Contacts, Messages, Camera) are never blocked.
 * - If Accessibility permission is revoked OR granted-but-stopped (`accDead`), blocking strictly no-ops
 *   instead of throwing or showing broken/stale lock screens.
 * - While Main Protection is OFF or paused, standard blocking also no-ops.
 */
object AccessibilityBlockingGuard {

    fun classifyAccessibilityState(env: ProtectionEnvironmentStatus): AccessibilityGateState = when {
        !env.accessibilityGranted -> AccessibilityGateState.PERMISSION_REVOKED
        !env.accessibilityRunning -> AccessibilityGateState.SERVICE_STOPPED
        else -> AccessibilityGateState.OPERATIONAL
    }

    fun evaluateBlockingGate(
        protectionEnabled: Boolean,
        env: ProtectionEnvironmentStatus,
        isPaused: Boolean = false,
        packageName: String? = null,
        systemExemptPackages: Set<String> = emptySet(),
    ): BlockingGateDecision {
        if (!packageName.isNullOrBlank() && packageName in systemExemptPackages) {
            return BlockingGateDecision.NoOp(BlockingNoOpReason.SYSTEM_APP_EXEMPT)
        }
        return when (classifyAccessibilityState(env)) {
            AccessibilityGateState.PERMISSION_REVOKED ->
                BlockingGateDecision.NoOp(BlockingNoOpReason.ACCESSIBILITY_REVOKED)
            AccessibilityGateState.SERVICE_STOPPED ->
                BlockingGateDecision.NoOp(BlockingNoOpReason.ACCESSIBILITY_STOPPED)
            AccessibilityGateState.OPERATIONAL -> when {
                !protectionEnabled -> BlockingGateDecision.NoOp(BlockingNoOpReason.PROTECTION_OFF)
                isPaused -> BlockingGateDecision.NoOp(BlockingNoOpReason.PROTECTION_PAUSED)
                else -> BlockingGateDecision.Enforce
            }
        }
    }

    fun canEnforceBlocking(
        protectionEnabled: Boolean,
        env: ProtectionEnvironmentStatus,
        isPaused: Boolean = false,
        packageName: String? = null,
        systemExemptPackages: Set<String> = emptySet(),
    ): Boolean = evaluateBlockingGate(
        protectionEnabled = protectionEnabled,
        env = env,
        isPaused = isPaused,
        packageName = packageName,
        systemExemptPackages = systemExemptPackages,
    ) is BlockingGateDecision.Enforce
}
