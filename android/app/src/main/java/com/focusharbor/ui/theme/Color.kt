package com.focusharbor.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Exact design colour tokens from `docs/03_UI_Spec.md` §2 and `prototype/parts/app.css`.
 * Light and Dark themes only — Green theme is permanently out of scope (`06_Plan.md` 0.7).
 */
object FocusHarborPalette {
    // ---- Light Theme (`03_UI_Spec.md` §2) ----
    val PrimarySageLight = Color(0xFF78947B)
    val PrimaryForestLight = Color(0xFF405D46)
    val SecondaryOliveLight = Color(0xFF87936A)
    val TertiaryMossLight = Color(0xFFA3AD88)
    val BackgroundLight = Color(0xFFF5F3E9)
    val SurfaceLight = Color(0xFFE8E2D3)
    val SurfaceVariantLight = Color(0xFFE8EDE2)
    val ElevatedSurfaceLight = Color(0xFFEFEAD9) // app.css --elev
    val PrimaryTextLight = Color(0xFF344139)
    val SecondaryTextLight = Color(0xFF718171)
    val DisabledLight = Color(0xFFA5AAA2)
    val OutlineLight = Color(0xFFD5DCCF)
    val ClayLight = Color(0xFFB58B70)
    val SoftSkyLight = Color(0xFFA8C3C0)
    val SandLight = Color(0xFFD7C7A7)

    // Light glass & illustration stops (`app.css`)
    val GlassLight = Color(0x8FFFFFFF) // rgba(255,255,255,.56)
    val GlassBorderLight = Color(0xB3FFFFFF) // rgba(255,255,255,.70)
    val Hill1Light = Color(0x61A3AD88)
    val Hill2Light = Color(0x6678947B)
    val Hill3Light = Color(0x4D405D46)
    val TreeLight = Color(0x61405D46)

    // ---- Dark Theme (`03_UI_Spec.md` §2) ----
    val PrimarySageDark = Color(0xFFA6B99D)
    val PrimaryContainerDark = Color(0xFF405D46)
    val SecondaryOliveDark = Color(0xFFB5BE91)
    val TertiaryMossDark = Color(0xFFA3AD88)
    val BackgroundDark = Color(0xFF1B2B21)
    val SurfaceDark = Color(0xFF26392C)
    val ElevatedSurfaceDark = Color(0xFF304535)
    val SurfaceVariantDark = Color(0xFF35483A)
    val PrimaryTextDark = Color(0xFFF1F0E6)
    val SecondaryTextDark = Color(0xFFB8C2B3)
    val DisabledDark = Color(0xFF657268)
    val OutlineDark = Color(0xFF526352)
    val ClayDark = Color(0xFFD0A58A)
    val SoftSkyDark = Color(0xFF9CBAB7)
    val SandDark = Color(0xFFD7C7A7)

    // Dark glass & illustration stops (`app.css`)
    val GlassDark = Color(0x94304535) // rgba(48,69,53,.58)
    val GlassBorderDark = Color(0x1AFFFFFF) // rgba(255,255,255,.10)
    val Hill1Dark = Color(0x1AA6B99D)
    val Hill2Dark = Color(0x2478947B)
    val Hill3Dark = Color(0x6B405D46)
    val TreeDark = Color(0x33A6B99D)

    // ---- Semantic Colours (`03_UI_Spec.md` §2) ----
    val SuccessLight = Color(0xFF347A50)
    val SuccessDark = Color(0xFF8BC99A)
    val WarningLight = Color(0xFF94621F)
    val WarningDark = Color(0xFFE5B96D)
    val ErrorLight = Color(0xFFB54743)
    val ErrorDark = Color(0xFFF08A83)
    val InfoLight = Color(0xFF426F8A)
    val InfoDark = Color(0xFF8DB9D2)

    // ---- Two Special-Case Colours (`03_UI_Spec.md` §2) ----
    /** Used ONLY by the Wave island player (play button, EQ bars) and the floating mixer fill. */
    val WaveAccentGreen = Color(0xFF0F9459)
    val WavePlayGradientStops = listOf(
        Color(0xFF22A86A),
        Color(0xFF0A7F4F),
        Color(0xFF075234),
    )

    /** Locked Protection-OFF indicator composition: grey glyph on red badge/circle. */
    val ProtectionOffShieldGlyph = DisabledLight // #A5AAA2
    val ProtectionOffShieldBackground = ErrorLight // #B54743
}
