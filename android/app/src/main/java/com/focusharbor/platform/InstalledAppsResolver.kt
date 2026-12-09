package com.focusharbor.platform

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Telephony
import android.telecom.TelecomManager
import com.focusharbor.data.repository.SystemAppIdentity
import com.focusharbor.service.accessibility.AccessibilitySurfaceDetector

data class LaunchableAppInfo(
    val packageName: String,
    val displayName: String,
)

data class InstalledDeviceAppsSnapshot(
    val launchableApps: List<LaunchableAppInfo>,
    val systemApps: List<SystemAppIdentity>,
    val allInstalledLabels: Map<String, String>,
)

/**
 * Queries launchable installed apps and the four never-blocked system apps (`02_AppFlow.md` §6):
 * Phone (TelecomManager.defaultDialerPackage), Messages (Telephony.Sms.getDefaultSmsPackage),
 * Contacts (`ACTION_PICK` on Phone URI), and Camera (`MediaStore.ACTION_IMAGE_CAPTURE`).
 */
object InstalledAppsResolver {

    fun loadSnapshot(
        context: Context,
        systemGenericNames: Map<String, String> = DEFAULT_SYSTEM_GENERIC_NAMES,
    ): InstalledDeviceAppsSnapshot {
        val packageManager = context.packageManager
        val systemApps = resolveSystemApps(
            context = context,
            packageManager = packageManager,
            genericNames = systemGenericNames,
        )
        val systemPackages = systemApps.mapNotNullTo(mutableSetOf()) { it.packageName }

        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = runCatching {
            packageManager.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        }.getOrDefault(emptyList())

        val labelsByPackage = linkedMapOf<String, String>()
        for (info in resolveInfos) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg.isBlank()) continue
            val label = runCatching {
                info.loadLabel(packageManager)?.toString()?.trim()
            }.getOrNull().orEmpty().ifBlank { pkg }
            labelsByPackage.putIfAbsent(pkg, label)
        }

        val launchable = labelsByPackage.entries
            .filter { (pkg, _) ->
                pkg != context.packageName &&
                    pkg !in AccessibilitySurfaceDetector.TIKTOK_PACKAGES &&
                    pkg !in systemPackages
            }
            .map { (pkg, label) ->
                LaunchableAppInfo(packageName = pkg, displayName = label)
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })

        return InstalledDeviceAppsSnapshot(
            launchableApps = launchable,
            systemApps = systemApps,
            allInstalledLabels = labelsByPackage,
        )
    }

    /**
     * Resolves all installed browser packages dynamically by querying handlers of `ACTION_VIEW` for `http://`
     * (`02_AppFlow.md` §6, Task 2.5 — avoids hard-coding browser package names).
     */
    fun resolveBrowserPackages(context: Context): Set<String> {
        val packageManager = context.packageManager
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse("http://example.com"))
        val resolveInfos = runCatching {
            packageManager.queryIntentActivities(
                viewIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
        }.getOrDefault(emptyList())

        val ownPackage = context.packageName
        return resolveInfos.mapNotNullTo(linkedSetOf()) { info ->
            val pkg = info.activityInfo?.packageName
            pkg?.takeIf { it.isNotBlank() && it != "android" && it != ownPackage }
        }
    }

    fun resolveSystemApps(
        context: Context,
        packageManager: PackageManager = context.packageManager,
        genericNames: Map<String, String> = DEFAULT_SYSTEM_GENERIC_NAMES,
    ): List<SystemAppIdentity> {
        val phonePkg = resolveDialerPackage(context, packageManager)
        val contactsPkg = resolveContactsPackage(packageManager)
        val messagesPkg = resolveMessagesPackage(context, packageManager)
        val cameraPkg = resolveCameraPackage(packageManager)

        return listOf(
            buildSystemIdentity(
                packageManager = packageManager,
                slot = "phone",
                packageName = phonePkg,
                genericName = genericNames["phone"] ?: "Phone",
                fallbackAbbr = "PH",
            ),
            buildSystemIdentity(
                packageManager = packageManager,
                slot = "contacts",
                packageName = contactsPkg,
                genericName = genericNames["contacts"] ?: "Contacts",
                fallbackAbbr = "CT",
            ),
            buildSystemIdentity(
                packageManager = packageManager,
                slot = "messages",
                packageName = messagesPkg,
                genericName = genericNames["messages"] ?: "Messages",
                fallbackAbbr = "MS",
            ),
            buildSystemIdentity(
                packageManager = packageManager,
                slot = "camera",
                packageName = cameraPkg,
                genericName = genericNames["camera"] ?: "Camera",
                fallbackAbbr = "CM",
            ),
        )
    }

    private val DEFAULT_SYSTEM_GENERIC_NAMES: Map<String, String> = mapOf(
        "phone" to "Phone",
        "contacts" to "Contacts",
        "messages" to "Messages",
        "camera" to "Camera",
    )

    private fun buildSystemIdentity(
        packageManager: PackageManager,
        slot: String,
        packageName: String?,
        genericName: String,
        fallbackAbbr: String,
    ): SystemAppIdentity {
        val label = if (!packageName.isNullOrBlank()) {
            runCatching {
                val appInfo = packageManager.getApplicationInfo(
                    packageName,
                    PackageManager.ApplicationInfoFlags.of(0L),
                )
                packageManager.getApplicationLabel(appInfo).toString().trim()
            }.getOrNull()?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        return SystemAppIdentity(
            slot = slot,
            packageName = packageName,
            displayName = label ?: genericName,
            fallbackAbbr = fallbackAbbr,
        )
    }

    private fun resolveDialerPackage(
        context: Context,
        packageManager: PackageManager,
    ): String? {
        val telecomPackage = runCatching {
            (context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)?.defaultDialerPackage
        }.getOrNull()
        if (!telecomPackage.isNullOrBlank()) return telecomPackage

        return resolveActivityPackage(
            packageManager = packageManager,
            intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:0")),
            systemOnlyFirst = true,
            ownPackageName = context.packageName,
        )
    }

    private fun resolveMessagesPackage(
        context: Context,
        packageManager: PackageManager,
    ): String? {
        val defaultSms = runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()
        if (!defaultSms.isNullOrBlank()) return defaultSms

        return resolveActivityPackage(
            packageManager = packageManager,
            intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:0")),
            systemOnlyFirst = true,
            ownPackageName = context.packageName,
        )
    }

    private fun resolveContactsPackage(packageManager: PackageManager): String? {
        val pickIntent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        return resolveActivityPackage(
            packageManager = packageManager,
            intent = pickIntent,
            systemOnlyFirst = true,
        )
    }

    private fun resolveCameraPackage(packageManager: PackageManager): String? {
        val captureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        return resolveActivityPackage(
            packageManager = packageManager,
            intent = captureIntent,
            systemOnlyFirst = true,
        )
    }

    private fun resolveActivityPackage(
        packageManager: PackageManager,
        intent: Intent,
        systemOnlyFirst: Boolean,
        ownPackageName: String = "",
    ): String? {
        if (systemOnlyFirst) {
            val sysResolved = runCatching {
                packageManager.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_SYSTEM_ONLY.toLong()),
                )?.activityInfo
            }.getOrNull()
            val sysPkg = sysResolved?.packageName
            if (!sysPkg.isNullOrBlank() && sysPkg != "android" && sysPkg != ownPackageName) {
                return sysPkg
            }
        }

        val candidates = runCatching {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        }.getOrDefault(emptyList())

        val preferredSystem = candidates.firstOrNull { info ->
            val appInfo = info.activityInfo?.applicationInfo
            val pkg = info.activityInfo?.packageName
            !pkg.isNullOrBlank() &&
                pkg != "android" &&
                pkg != ownPackageName &&
                appInfo != null &&
                (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        }?.activityInfo?.packageName
        if (!preferredSystem.isNullOrBlank()) return preferredSystem

        return candidates.firstOrNull { info ->
            val pkg = info.activityInfo?.packageName
            !pkg.isNullOrBlank() && pkg != "android" && pkg != ownPackageName
        }?.activityInfo?.packageName
    }
}
