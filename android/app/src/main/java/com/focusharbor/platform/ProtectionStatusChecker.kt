package com.focusharbor.platform

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Uri
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.focusharbor.data.repository.PrototypeDefaults
import com.focusharbor.service.accessibility.FocusAccessibilityService

data class ProtectionEnvironmentStatus(
    val privateDnsActive: Boolean,
    val privateDnsHostname: String?,
    val hasActiveNetwork: Boolean,
    val networkPresent: Boolean = false,
    val displayOverOtherAppsGranted: Boolean,
    val accessibilityGranted: Boolean,
    val accessibilityRunning: Boolean,
    val ignoringBatteryOptimizations: Boolean,
    val usageAccessGranted: Boolean = false,
    val dnsSettingIntact: Boolean = ProtectionStatusChecker.isExpectedAdGuardDns(
        privateDnsActive,
        privateDnsHostname,
    ),
) {
    enum class DnsStatus {
        ACTIVE,
        NOT_CHECKED,
        NOT_SET,
    }

    val isPrivateDnsValid: Boolean
        get() = ProtectionStatusChecker.isExpectedAdGuardDns(privateDnsActive, privateDnsHostname)

    val dnsStatus: DnsStatus
        get() = when {
            !hasActiveNetwork || (dnsSettingIntact && !isPrivateDnsValid) -> DnsStatus.NOT_CHECKED
            !dnsSettingIntact -> DnsStatus.NOT_SET
            else -> DnsStatus.ACTIVE
        }

    val isAccessibilityOperational: Boolean
        get() = accessibilityGranted && accessibilityRunning

    /**
     * Setup & Main Protection verification depends ONLY on Private DNS, Display over apps, and
     * Accessibility (`02_AppFlow.md` §1, §2h). Usage Access is never part of this gate.
     */
    val allVerificationChecksPass: Boolean
        get() = isPrivateDnsValid && displayOverOtherAppsGranted && isAccessibilityOperational
}

/**
 * Reads genuine Android OS states for Main Protection verification and optional stats
 * (`02_AppFlow.md` §1, §2h, `04_TRD.md` §2).
 * Never fakes permission grants; exposes real OS Settings intents for each step.
 */
object ProtectionStatusChecker {

    fun isUsableNetwork(present: Boolean, validated: Boolean): Boolean = present && validated

    fun inspect(context: Context): ProtectionEnvironmentStatus {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = connectivityManager?.activeNetwork
        val capabilities = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val linkProperties = activeNetwork?.let { connectivityManager.getLinkProperties(it) }

        val privateDnsActive = linkProperties?.isPrivateDnsActive == true
        val privateDnsHostname = linkProperties?.privateDnsServerName

        val present = activeNetwork != null
        val validated = capabilities?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val hasActiveNetwork = isUsableNetwork(present, validated)

        val displayOverApps = Settings.canDrawOverlays(context)
        val accessibilityGranted = isAccessibilityServiceEnabled(context)
        val accessibilityRunning = accessibilityGranted && FocusAccessibilityService.isConnected.value

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
        val usageAccess = isUsageAccessGranted(context)
        val dnsValidated = isExpectedAdGuardDns(privateDnsActive, privateDnsHostname)
        val dnsSettingIntact = runCatching {
            val mode = Settings.Global.getString(context.contentResolver, "private_dns_mode")
            val specifier = Settings.Global.getString(context.contentResolver, "private_dns_specifier")
            isDnsSettingIntact(mode, specifier, dnsValidated)
        }.getOrDefault(dnsValidated)

        return ProtectionEnvironmentStatus(
            privateDnsActive = privateDnsActive,
            privateDnsHostname = privateDnsHostname,
            hasActiveNetwork = hasActiveNetwork,
            networkPresent = present,
            displayOverOtherAppsGranted = displayOverApps,
            accessibilityGranted = accessibilityGranted,
            accessibilityRunning = accessibilityRunning,
            ignoringBatteryOptimizations = ignoringBattery,
            usageAccessGranted = usageAccess,
            dnsSettingIntact = dnsSettingIntact,
        )
    }

    fun isDnsSettingIntact(
        mode: String?,
        specifier: String?,
        validated: Boolean,
    ): Boolean = when (mode) {
        "hostname" -> specifier?.trim().equals(PrototypeDefaults.REQUIRED_PRIVATE_DNS_HOST, ignoreCase = true)
        null -> validated
        else -> false
    }

    fun isExpectedAdGuardDns(
        isPrivateDnsActive: Boolean,
        serverName: String?,
    ): Boolean = isPrivateDnsActive &&
        !serverName.isNullOrBlank() &&
        serverName.trim().equals(PrototypeDefaults.REQUIRED_PRIVATE_DNS_HOST, ignoreCase = true)

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false
        val expectedComponent = ComponentName(context, FocusAccessibilityService::class.java)
        val enabledServices = manager.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK,
        )
        return enabledServices.any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
            ComponentName(serviceInfo.packageName, serviceInfo.name) == expectedComponent
        }
    }

    /**
     * Checks Android Usage Access (`PACKAGE_USAGE_STATS` / `AppOpsManager.OPSTR_GET_USAGE_STATS`)
     * for optional Home Screen Time & Daily App Usage (`02_AppFlow.md` §2b, §2h).
     * Android has no dedicated `Settings.can*` public helper for Usage Access; API 36
     * un-deprecated `checkOpNoThrow` and deprecated `unsafeCheckOpNoThrow`. Failures safely
     * evaluate to `false` (unknown/not granted) and Usage Access is never used in Setup or tamper checks.
     */
    fun isUsageAccessGranted(context: Context): Boolean = runCatching {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return@runCatching false
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        when (mode) {
            AppOpsManager.MODE_ALLOWED -> true
            AppOpsManager.MODE_DEFAULT ->
                context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) ==
                    PackageManager.PERMISSION_GRANTED
            else -> false
        }
    }.getOrDefault(false)

    fun openPrivateDnsSettings(context: Context) {
        val candidates = listOf(
            Intent("android.settings.PRIVATE_DNS_SETTINGS"),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        launchFirstResolvable(context, candidates)
    }

    fun openOverlayPermissionSettings(context: Context) {
        val candidates = listOf(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            ),
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
            appDetailsIntent(context),
        )
        launchFirstResolvable(context, candidates)
    }

    fun openAccessibilitySettings(context: Context) {
        val candidates = listOf(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        launchFirstResolvable(context, candidates)
    }

    fun openUsageAccessSettings(context: Context) {
        val candidates = listOf(
            Intent(
                Settings.ACTION_USAGE_ACCESS_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            ),
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
            appDetailsIntent(context),
            Intent(Settings.ACTION_SETTINGS),
        )
        launchFirstResolvable(context, candidates)
    }

    fun openAppInfoSettings(context: Context) {
        val candidates = listOf(
            appDetailsIntent(context),
            Intent(Settings.ACTION_SETTINGS),
        )
        launchFirstResolvable(context, candidates)
    }

    fun openBatteryOptimizationDialog(context: Context) {
        val candidates = listOf(
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
            ),
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            appDetailsIntent(context),
        )
        launchFirstResolvable(context, candidates)
    }

    fun batteryOptimizationIntentActions(packageName: String): List<String> = listOf(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    )

    data class ComponentIntentSpec(
        val packageName: String,
        val className: String,
    )

    fun oemBackgroundComponents(family: OemFamily): List<ComponentIntentSpec> = when (family) {
        OemFamily.HONOR -> listOf(
            ComponentIntentSpec("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
            ComponentIntentSpec("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ComponentIntentSpec("com.hihonor.systemmanager", "com.hihonor.systemmanager.appcontrol.activity.StartupAppControlActivity"),
        )
        OemFamily.XIAOMI -> listOf(
            ComponentIntentSpec("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        )
        OemFamily.OPPO, OemFamily.ONEPLUS -> listOf(
            ComponentIntentSpec("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            ComponentIntentSpec("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            ComponentIntentSpec("com.oplus.safecenter", "com.oplus.safecenter.startupapp.StartupAppListActivity"),
        )
        OemFamily.VIVO -> listOf(
            ComponentIntentSpec("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            ComponentIntentSpec("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
        )
        OemFamily.SAMSUNG -> listOf(
            ComponentIntentSpec("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
        )
        OemFamily.GENERIC -> emptyList()
    }

    fun openOemBackgroundSettings(context: Context, family: OemFamily) {
        val candidates = oemBackgroundComponents(family).map {
            componentIntent(it.packageName, it.className)
        } + appDetailsIntent(context)
        launchFirstResolvable(context, candidates)
    }

    data class AppInfoIntentSpec(
        val action: String,
        val dataUriString: String,
    )

    fun appInfoIntentSpec(packageName: String): AppInfoIntentSpec = AppInfoIntentSpec(
        action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        dataUriString = "package:$packageName",
    )

    private fun appDetailsIntent(context: Context): Intent {
        val spec = appInfoIntentSpec(context.packageName)
        return Intent(spec.action, Uri.parse(spec.dataUriString))
    }

    private fun componentIntent(pkg: String, cls: String): Intent =
        Intent().setComponent(ComponentName(pkg, cls))

    private fun launchFirstResolvable(context: Context, intents: List<Intent>) {
        val packageManager = context.packageManager
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(packageManager) != null) {
                runCatching {
                    context.startActivity(intent)
                    return
                }
            }
        }
    }
}
