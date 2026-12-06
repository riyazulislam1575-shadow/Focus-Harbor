package com.focusharbor.ui.setup

import com.focusharbor.platform.OemBatteryGuide
import com.focusharbor.platform.OemFamily
import com.focusharbor.platform.ProtectionEnvironmentStatus
import com.focusharbor.platform.ProtectionStatusChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupFlowTest {

    @Test
    fun privateDnsValidationRequiresAdGuardFamilyHostname() {
        assertFalse(ProtectionStatusChecker.isExpectedAdGuardDns(false, "family.adguard-dns.com"))
        assertFalse(ProtectionStatusChecker.isExpectedAdGuardDns(true, null))
        assertFalse(ProtectionStatusChecker.isExpectedAdGuardDns(true, ""))
        assertFalse(ProtectionStatusChecker.isExpectedAdGuardDns(true, "dns.google"))
        assertTrue(ProtectionStatusChecker.isExpectedAdGuardDns(true, "family.adguard-dns.com"))
        assertTrue(ProtectionStatusChecker.isExpectedAdGuardDns(true, "FAMILY.ADGUARD-DNS.COM"))
    }

    @Test
    fun oemDetectorIdentifiesSupportedVendorsAndFallsBackCleanly() {
        val honor = OemBatteryGuide.detectOemProfile("HONOR", "HONOR")
        assertEquals(OemFamily.HONOR, honor.family)
        assertTrue(honor.isRecognizedOem)
        assertEquals("MagicOS", honor.skinName)

        val xiaomi = OemBatteryGuide.detectOemProfile("Xiaomi", "Redmi")
        assertEquals(OemFamily.XIAOMI, xiaomi.family)
        assertTrue(xiaomi.isRecognizedOem)

        val oppo = OemBatteryGuide.detectOemProfile("OPPO", "OPPO")
        assertEquals(OemFamily.OPPO, oppo.family)

        val vivo = OemBatteryGuide.detectOemProfile("vivo", "iQOO")
        assertEquals(OemFamily.VIVO, vivo.family)

        val samsung = OemBatteryGuide.detectOemProfile("samsung", "samsung")
        assertEquals(OemFamily.SAMSUNG, samsung.family)
        assertFalse(samsung.autostartSupported)

        val generic = OemBatteryGuide.detectOemProfile("Fairphone", "FP5")
        assertEquals(OemFamily.GENERIC, generic.family)
        assertFalse(generic.isRecognizedOem)
        assertTrue(generic.backgroundRunningSupported)
    }

    @Test
    fun setupStepsGateLinearProgressionAndJumpDirectlyToFailingStep() {
        val emptyEnv = ProtectionEnvironmentStatus(
            privateDnsActive = false,
            privateDnsHostname = null,
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = false,
            accessibilityGranted = false,
            accessibilityRunning = false,
            ignoringBatteryOptimizations = false,
        )
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_TUTORIAL, emptyEnv, false))
        assertFalse(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_PRIVATE_DNS, emptyEnv, false))
        assertEquals(SetupFlowRules.STEP_PRIVATE_DNS, SetupFlowRules.firstFailingVerificationStep(emptyEnv))

        val dnsOnly = emptyEnv.copy(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
        )
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_PRIVATE_DNS, dnsOnly, false))
        assertFalse(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_OVERLAY, dnsOnly, false))
        assertEquals(SetupFlowRules.STEP_OVERLAY, SetupFlowRules.firstFailingVerificationStep(dnsOnly))

        // Granted in Settings but killed by OEM must still fail step 4 & Verification
        val accessibilityDead = dnsOnly.copy(
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = false,
        )
        assertFalse(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_ACCESSIBILITY, accessibilityDead, false))
        assertEquals(SetupFlowRules.STEP_ACCESSIBILITY, SetupFlowRules.firstFailingVerificationStep(accessibilityDead))

        // Step 5 relies solely on acknowledgment checkbox, never OS battery API alone
        assertFalse(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_OEM_BATTERY, accessibilityDead, batteryAck = false))
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_OEM_BATTERY, accessibilityDead, batteryAck = true))

        val allPassing = accessibilityDead.copy(accessibilityRunning = true)
        assertNull(SetupFlowRules.firstFailingVerificationStep(allPassing))
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_VERIFICATION, allPassing, true))
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_ENABLE, allPassing, true))
    }
}
