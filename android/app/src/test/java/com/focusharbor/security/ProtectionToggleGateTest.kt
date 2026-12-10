package com.focusharbor.security

import org.junit.Assert.assertEquals
import org.junit.Test

class ProtectionToggleGateTest {

    @Test
    fun offWithoutPinSetRequiresPinSetup() {
        val decision = ProtectionToggleGate.decide(targetOff = true, hasPinSet = false)
        assertEquals(ProtectionGateDecision.NeedsPinSetup, decision)

        val evalDecision = ProtectionToggleGate.evaluate(isCurrentlyEnabled = true, hasPinSet = false)
        assertEquals(ProtectionGateDecision.NeedsPinSetup, evalDecision)
    }

    @Test
    fun offWithPinRequiresPin() {
        val decision = ProtectionToggleGate.decide(targetOff = true, hasPinSet = true)
        assertEquals(ProtectionGateDecision.NeedsPin, decision)

        val evalDecision = ProtectionToggleGate.evaluate(isCurrentlyEnabled = true, hasPinSet = true)
        assertEquals(ProtectionGateDecision.NeedsPin, evalDecision)
    }

    @Test
    fun onProceedsWithoutPin() {
        val decisionWithoutPin = ProtectionToggleGate.decide(targetOff = false, hasPinSet = false)
        assertEquals(ProtectionGateDecision.Proceed, decisionWithoutPin)

        val decisionWithPin = ProtectionToggleGate.decide(targetOff = false, hasPinSet = true)
        assertEquals(ProtectionGateDecision.Proceed, decisionWithPin)

        val evalDecision = ProtectionToggleGate.evaluate(isCurrentlyEnabled = false, hasPinSet = false)
        assertEquals(ProtectionGateDecision.Proceed, evalDecision)
    }

    @Test
    fun cancelledPinStaysInCurrentState() {
        val decision = ProtectionToggleGate.onPinCancelled()
        assertEquals(ProtectionGateDecision.Stay, decision)
    }
}
