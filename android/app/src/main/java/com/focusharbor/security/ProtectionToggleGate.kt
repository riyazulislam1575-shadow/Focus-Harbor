package com.focusharbor.security

enum class ProtectionGateDecision {
    Proceed,
    NeedsPin,
    NeedsPinSetup,
    Stay,
}

/**
 * Pure evaluation gate for toggling Main Protection on Home (`02_AppFlow.md` §2c, §8a):
 * - OFF without a PIN set -> NeedsPinSetup (open SetNewPinScreen first, then PinModal)
 * - OFF with a PIN -> NeedsPin (open PinModal directly)
 * - ON -> Proceed (turning protection ON needs no PIN or allowance)
 * - Cancelled PIN -> Stay (leaves protection ON)
 */
object ProtectionToggleGate {

    fun decide(
        targetOff: Boolean,
        hasPinSet: Boolean,
    ): ProtectionGateDecision {
        if (!targetOff) {
            return ProtectionGateDecision.Proceed
        }
        return if (hasPinSet) {
            ProtectionGateDecision.NeedsPin
        } else {
            ProtectionGateDecision.NeedsPinSetup
        }
    }

    fun evaluate(
        isCurrentlyEnabled: Boolean,
        hasPinSet: Boolean,
    ): ProtectionGateDecision = decide(targetOff = isCurrentlyEnabled, hasPinSet = hasPinSet)

    fun onPinCancelled(): ProtectionGateDecision = ProtectionGateDecision.Stay
}
