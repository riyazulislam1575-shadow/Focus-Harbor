package com.focusharbor.ui.setup

import android.provider.Settings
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
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_TUTORIAL, emptyEnv))
        assertFalse(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_PRIVATE_DNS, emptyEnv))
        assertEquals(SetupFlowRules.STEP_PRIVATE_DNS, SetupFlowRules.firstFailingVerificationStep(emptyEnv))

        val dnsOnly = emptyEnv.copy(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
        )
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_PRIVATE_DNS, dnsOnly))
        assertFalse(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_OVERLAY, dnsOnly))
        assertEquals(SetupFlowRules.STEP_OVERLAY, SetupFlowRules.firstFailingVerificationStep(dnsOnly))

        // Granted in Settings but killed by OEM must still fail step 4 & Verification
        val accessibilityDead = dnsOnly.copy(
            displayOverOtherAppsGranted = true,
            accessibilityGranted = true,
            accessibilityRunning = false,
        )
        assertFalse(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_ACCESSIBILITY, accessibilityDead))
        assertEquals(SetupFlowRules.STEP_ACCESSIBILITY, SetupFlowRules.firstFailingVerificationStep(accessibilityDead))

        // D-117: Step 5 is informational and allows advancing immediately
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_OEM_BATTERY, accessibilityDead))

        val allPassing = accessibilityDead.copy(accessibilityRunning = true)
        assertNull(SetupFlowRules.firstFailingVerificationStep(allPassing))
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_VERIFICATION, allPassing))
        assertTrue(SetupFlowRules.canAdvanceFromStep(SetupFlowRules.STEP_ENABLE, allPassing))
    }

    @Test
    fun restrictedSettingsHintShowsOnlyAfterFailedReturnPerStepAndHidesOnceGranted() {
        val ungranted = ProtectionEnvironmentStatus(
            privateDnsActive = true,
            privateDnsHostname = "family.adguard-dns.com",
            hasActiveNetwork = true,
            displayOverOtherAppsGranted = false,
            accessibilityGranted = false,
            accessibilityRunning = false,
            ignoringBatteryOptimizations = false,
        )

        // Never shown before the first settings visit
        var visited = emptySet<Int>()
        assertFalse(SetupUiState(environment = ungranted, visitedSettingsSteps = visited).shouldShowRestrictedHintFor(SetupFlowRules.STEP_OVERLAY))
        assertFalse(SetupUiState(environment = ungranted, visitedSettingsSteps = visited).shouldShowRestrictedHintFor(SetupFlowRules.STEP_ACCESSIBILITY))
        assertFalse(SetupUiState(environment = ungranted, visitedSettingsSteps = setOf(SetupFlowRules.STEP_PRIVATE_DNS)).shouldShowRestrictedHintFor(SetupFlowRules.STEP_PRIVATE_DNS))

        // Visiting Display-over settings and returning without permission -> hint shows on Step 3 only
        visited = SetupFlowRules.recordFailedSettingsReturn(visited, SetupFlowRules.STEP_OVERLAY, ungranted)
        assertTrue(SetupUiState(environment = ungranted, visitedSettingsSteps = visited).shouldShowRestrictedHintFor(SetupFlowRules.STEP_OVERLAY))
        assertFalse(SetupUiState(environment = ungranted, visitedSettingsSteps = visited).shouldShowRestrictedHintFor(SetupFlowRules.STEP_ACCESSIBILITY))

        // Once Display-over permission is granted -> Step 3 hint hides immediately
        val overlayGranted = ungranted.copy(displayOverOtherAppsGranted = true)
        assertFalse(SetupUiState(environment = overlayGranted, visitedSettingsSteps = visited).shouldShowRestrictedHintFor(SetupFlowRules.STEP_OVERLAY))

        // Returning from Accessibility settings WITH permission already granted does not trigger hint
        val accGrantedOnly = overlayGranted.copy(accessibilityGranted = true)
        visited = SetupFlowRules.recordFailedSettingsReturn(visited, SetupFlowRules.STEP_ACCESSIBILITY, accGrantedOnly)
        assertFalse(SetupUiState(environment = accGrantedOnly, visitedSettingsSteps = visited).shouldShowRestrictedHintFor(SetupFlowRules.STEP_ACCESSIBILITY))

        // Returning from Accessibility settings WITHOUT permission shows Step 4 hint, then hides once granted
        visited = SetupFlowRules.recordFailedSettingsReturn(visited, SetupFlowRules.STEP_ACCESSIBILITY, overlayGranted)
        assertTrue(SetupUiState(environment = overlayGranted, visitedSettingsSteps = visited).shouldShowRestrictedHintFor(SetupFlowRules.STEP_ACCESSIBILITY))
        assertFalse(SetupUiState(environment = accGrantedOnly, visitedSettingsSteps = visited).shouldShowRestrictedHintFor(SetupFlowRules.STEP_ACCESSIBILITY))
    }

    @Test
    fun appInfoIntentSpecUsesApplicationDetailsSettingsWithPackageUri() {
        val spec = ProtectionStatusChecker.appInfoIntentSpec("com.focusharbor")
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, spec.action)
        assertEquals("package:com.focusharbor", spec.dataUriString)
    }

    @Test
    fun step5IntentCandidatesMatchSystemBatteryDialogAndOemBackgroundSpecs() {
        val actions = ProtectionStatusChecker.batteryOptimizationIntentActions("com.focusharbor")
        assertEquals(
            listOf(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            ),
            actions,
        )

        val honorSpecs = ProtectionStatusChecker.oemBackgroundComponents(OemFamily.HONOR)
        assertEquals(3, honorSpecs.size)
        assertEquals("com.hihonor.systemmanager", honorSpecs[0].packageName)
        assertEquals("com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity", honorSpecs[0].className)

        val xiaomiSpecs = ProtectionStatusChecker.oemBackgroundComponents(OemFamily.XIAOMI)
        assertEquals("com.miui.securitycenter", xiaomiSpecs[0].packageName)
        assertEquals("com.miui.permcenter.autostart.AutoStartManagementActivity", xiaomiSpecs[0].className)

        val samsungSpecs = ProtectionStatusChecker.oemBackgroundComponents(OemFamily.SAMSUNG)
        assertEquals("com.samsung.android.lool", samsungSpecs[0].packageName)
        assertEquals("com.samsung.android.sm.ui.battery.BatteryActivity", samsungSpecs[0].className)

        val genericSpecs = ProtectionStatusChecker.oemBackgroundComponents(OemFamily.GENERIC)
        assertTrue(genericSpecs.isEmpty())
    }
}
