package com.focusharbor.platform

import android.os.Build

enum class OemFamily {
    HONOR,
    XIAOMI,
    OPPO,
    VIVO,
    SAMSUNG,
    ONEPLUS,
    GENERIC,
}

data class OemGuideSpec(
    val family: OemFamily,
    val badgeLabel: String,
    val isRecognizedOem: Boolean,
    val skinName: String,
    val autostartSupported: Boolean,
    val backgroundRunningSupported: Boolean,
)

/**
 * Maps `Build.MANUFACTURER` / `Build.BRAND` to OEM battery / autostart / background-running instructions
 * (`02_AppFlow.md` §1, `views2.js` L220–238), always falling back cleanly on unknown devices.
 */
object OemBatteryGuide {

    fun detectCurrentDevice(): OemGuideSpec =
        detectOemProfile(Build.MANUFACTURER.orEmpty(), Build.BRAND.orEmpty())

    fun detectOemProfile(manufacturer: String, brand: String = ""): OemGuideSpec {
        val raw = "${manufacturer.trim()} ${brand.trim()}".lowercase()
        val displayVendor = manufacturer.trim().ifEmpty { brand.trim() }

        return when {
            "honor" in raw || "huawei" in raw -> OemGuideSpec(
                family = OemFamily.HONOR,
                badgeLabel = if ("huawei" in raw) "Huawei" else "Honor",
                isRecognizedOem = true,
                skinName = "MagicOS",
                autostartSupported = true,
                backgroundRunningSupported = true,
            )
            "xiaomi" in raw || "redmi" in raw || "poco" in raw -> OemGuideSpec(
                family = OemFamily.XIAOMI,
                badgeLabel = "Xiaomi",
                isRecognizedOem = true,
                skinName = "MIUI / HyperOS",
                autostartSupported = true,
                backgroundRunningSupported = true,
            )
            "oppo" in raw || "realme" in raw -> OemGuideSpec(
                family = OemFamily.OPPO,
                badgeLabel = if ("realme" in raw) "Realme" else "Oppo",
                isRecognizedOem = true,
                skinName = "ColorOS",
                autostartSupported = true,
                backgroundRunningSupported = true,
            )
            "vivo" in raw || "iqoo" in raw -> OemGuideSpec(
                family = OemFamily.VIVO,
                badgeLabel = if ("iqoo" in raw) "iQOO" else "Vivo",
                isRecognizedOem = true,
                skinName = "FuntouchOS",
                autostartSupported = true,
                backgroundRunningSupported = true,
            )
            "samsung" in raw -> OemGuideSpec(
                family = OemFamily.SAMSUNG,
                badgeLabel = "Samsung",
                isRecognizedOem = true,
                skinName = "One UI",
                autostartSupported = false,
                backgroundRunningSupported = true,
            )
            "oneplus" in raw -> OemGuideSpec(
                family = OemFamily.ONEPLUS,
                badgeLabel = "OnePlus",
                isRecognizedOem = true,
                skinName = "OxygenOS",
                autostartSupported = true,
                backgroundRunningSupported = true,
            )
            else -> OemGuideSpec(
                family = OemFamily.GENERIC,
                badgeLabel = displayVendor.ifEmpty { "Android" },
                isRecognizedOem = false,
                skinName = "Android",
                autostartSupported = false,
                backgroundRunningSupported = true,
            )
        }
    }
}
