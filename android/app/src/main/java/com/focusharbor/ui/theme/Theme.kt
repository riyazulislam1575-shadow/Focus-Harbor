package com.focusharbor.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import java.util.Locale

@Immutable
data class FocusHarborColors(
    val isDark: Boolean,
    val primarySage: Color,
    val primaryForest: Color,
    val forestText: Color,
    val sageText: Color,
    val secondaryOlive: Color,
    val tertiaryMoss: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val elevatedSurface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val disabled: Color,
    val outline: Color,
    val clay: Color,
    val softSky: Color,
    val sand: Color,
    val glass: Color,
    val glassBorder: Color,
    val hill1: Color,
    val hill2: Color,
    val hill3: Color,
    val tree: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,
    val waveAccentGreen: Color = FocusHarborPalette.WaveAccentGreen,
    val protectionOffGlyph: Color = FocusHarborPalette.ProtectionOffShieldGlyph,
    val protectionOffBackground: Color = FocusHarborPalette.ProtectionOffShieldBackground,
)

/**
 * Shared layout & surface tokens (`03_UI_Spec.md` §4 & §6, `prototype/parts/app.css`).
 *
 * Keeps the two frosted-glass surfaces strictly separate:
 * - Generic `.glass` (`app.css` L143): blur 18 dp, saturate 1.3f, radius 18 dp
 * - `.bottomnav` (`app.css` L321): blur 22 dp, saturate 1.5f, radius 18 dp (`bottomNavCornerRadius` kept swappable),
 *   1 dp `glassBorder`, shadow `0 12 30 rgba(30,45,35,.16)`
 */
@Immutable
data class FocusHarborMetrics(
    val glassCornerRadius: Dp = 18.dp,
    val glassBlurRadius: Dp = 18.dp,
    val glassSaturation: Float = 1.3f,
    val bottomNavCornerRadius: Dp = 18.dp,
    val bottomNavHeight: Dp = 66.dp,
    val bottomNavHorizontalMargin: Dp = 14.dp,
    val bottomNavBottomMargin: Dp = 20.dp,
    val bottomNavBlurRadius: Dp = 22.dp,
    val bottomNavSaturation: Float = 1.5f,
    val bottomNavBorderWidth: Dp = 1.dp,
    val bottomNavShadowElevation: Dp = 12.dp,
    val cardCornerRadius: Dp = 18.dp,
    val screenHorizontalPadding: Dp = 16.dp,
    val spacingUnit: Dp = 8.dp,
)

private val LightExtendedColors = FocusHarborColors(
    isDark = false,
    primarySage = FocusHarborPalette.PrimarySageLight,
    primaryForest = FocusHarborPalette.PrimaryForestLight,
    forestText = FocusHarborPalette.PrimaryForestLight,
    sageText = FocusHarborPalette.PrimarySageLight,
    secondaryOlive = FocusHarborPalette.SecondaryOliveLight,
    tertiaryMoss = FocusHarborPalette.TertiaryMossLight,
    background = FocusHarborPalette.BackgroundLight,
    surface = FocusHarborPalette.SurfaceLight,
    surfaceVariant = FocusHarborPalette.SurfaceVariantLight,
    elevatedSurface = FocusHarborPalette.ElevatedSurfaceLight,
    primaryText = FocusHarborPalette.PrimaryTextLight,
    secondaryText = FocusHarborPalette.SecondaryTextLight,
    disabled = FocusHarborPalette.DisabledLight,
    outline = FocusHarborPalette.OutlineLight,
    clay = FocusHarborPalette.ClayLight,
    softSky = FocusHarborPalette.SoftSkyLight,
    sand = FocusHarborPalette.SandLight,
    glass = FocusHarborPalette.GlassLight,
    glassBorder = FocusHarborPalette.GlassBorderLight,
    hill1 = FocusHarborPalette.Hill1Light,
    hill2 = FocusHarborPalette.Hill2Light,
    hill3 = FocusHarborPalette.Hill3Light,
    tree = FocusHarborPalette.TreeLight,
    success = FocusHarborPalette.SuccessLight,
    warning = FocusHarborPalette.WarningLight,
    error = FocusHarborPalette.ErrorLight,
    info = FocusHarborPalette.InfoLight,
)

private val DarkExtendedColors = FocusHarborColors(
    isDark = true,
    primarySage = FocusHarborPalette.PrimarySageDark,
    primaryForest = FocusHarborPalette.PrimaryContainerDark,
    forestText = FocusHarborPalette.PrimarySageDark,
    sageText = FocusHarborPalette.SecondaryOliveDark,
    secondaryOlive = FocusHarborPalette.SecondaryOliveDark,
    tertiaryMoss = FocusHarborPalette.TertiaryMossDark,
    background = FocusHarborPalette.BackgroundDark,
    surface = FocusHarborPalette.SurfaceDark,
    surfaceVariant = FocusHarborPalette.SurfaceVariantDark,
    elevatedSurface = FocusHarborPalette.ElevatedSurfaceDark,
    primaryText = FocusHarborPalette.PrimaryTextDark,
    secondaryText = FocusHarborPalette.SecondaryTextDark,
    disabled = FocusHarborPalette.DisabledDark,
    outline = FocusHarborPalette.OutlineDark,
    clay = FocusHarborPalette.ClayDark,
    softSky = FocusHarborPalette.SoftSkyDark,
    sand = FocusHarborPalette.SandDark,
    glass = FocusHarborPalette.GlassDark,
    glassBorder = FocusHarborPalette.GlassBorderDark,
    hill1 = FocusHarborPalette.Hill1Dark,
    hill2 = FocusHarborPalette.Hill2Dark,
    hill3 = FocusHarborPalette.Hill3Dark,
    tree = FocusHarborPalette.TreeDark,
    success = FocusHarborPalette.SuccessDark,
    warning = FocusHarborPalette.WarningDark,
    error = FocusHarborPalette.ErrorDark,
    info = FocusHarborPalette.InfoDark,
)

private val LightMaterialColorScheme: ColorScheme = lightColorScheme(
    primary = FocusHarborPalette.PrimaryForestLight,
    onPrimary = Color.White,
    primaryContainer = FocusHarborPalette.PrimarySageLight,
    onPrimaryContainer = FocusHarborPalette.PrimaryTextLight,
    secondary = FocusHarborPalette.SecondaryOliveLight,
    onSecondary = Color.White,
    secondaryContainer = FocusHarborPalette.SurfaceVariantLight,
    onSecondaryContainer = FocusHarborPalette.PrimaryTextLight,
    tertiary = FocusHarborPalette.TertiaryMossLight,
    onTertiary = FocusHarborPalette.PrimaryTextLight,
    background = FocusHarborPalette.BackgroundLight,
    onBackground = FocusHarborPalette.PrimaryTextLight,
    surface = FocusHarborPalette.SurfaceLight,
    onSurface = FocusHarborPalette.PrimaryTextLight,
    surfaceVariant = FocusHarborPalette.SurfaceVariantLight,
    onSurfaceVariant = FocusHarborPalette.SecondaryTextLight,
    outline = FocusHarborPalette.OutlineLight,
    error = FocusHarborPalette.ErrorLight,
    onError = Color.White,
)

private val DarkMaterialColorScheme: ColorScheme = darkColorScheme(
    primary = FocusHarborPalette.PrimarySageDark,
    onPrimary = FocusHarborPalette.BackgroundDark,
    primaryContainer = FocusHarborPalette.PrimaryContainerDark,
    onPrimaryContainer = FocusHarborPalette.PrimaryTextDark,
    secondary = FocusHarborPalette.SecondaryOliveDark,
    onSecondary = FocusHarborPalette.BackgroundDark,
    secondaryContainer = FocusHarborPalette.SurfaceVariantDark,
    onSecondaryContainer = FocusHarborPalette.PrimaryTextDark,
    tertiary = FocusHarborPalette.TertiaryMossDark,
    onTertiary = FocusHarborPalette.BackgroundDark,
    background = FocusHarborPalette.BackgroundDark,
    onBackground = FocusHarborPalette.PrimaryTextDark,
    surface = FocusHarborPalette.SurfaceDark,
    onSurface = FocusHarborPalette.PrimaryTextDark,
    surfaceVariant = FocusHarborPalette.SurfaceVariantDark,
    onSurfaceVariant = FocusHarborPalette.SecondaryTextDark,
    outline = FocusHarborPalette.OutlineDark,
    error = FocusHarborPalette.ErrorDark,
    onError = FocusHarborPalette.BackgroundDark,
)

val LocalFocusHarborColors = staticCompositionLocalOf { LightExtendedColors }
val LocalFocusHarborTextTiers = staticCompositionLocalOf {
    buildFocusHarborTextTiers(useBengaliFamily = false)
}
val LocalFocusHarborMetrics = staticCompositionLocalOf { FocusHarborMetrics() }

object FocusHarborTheme {
    val colors: FocusHarborColors
        @Composable get() = LocalFocusHarborColors.current

    val typography: FocusHarborTextTiers
        @Composable get() = LocalFocusHarborTextTiers.current

    val metrics: FocusHarborMetrics
        @Composable get() = LocalFocusHarborMetrics.current
}

/**
 * Root theme driven by `AppPreferences.theme` (`light` / `dark` / `system`) and active language (`en` / `bn` / `system`).
 */
@Composable
fun FocusHarborTheme(
    themeMode: String = "light",
    language: String = "en",
    metrics: FocusHarborMetrics = FocusHarborMetrics(),
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "system" -> isSystemInDarkTheme()
        else -> false
    }

    val isBengali = when (language) {
        "bn" -> true
        "system" -> Locale.getDefault().language.equals("bn", ignoreCase = true)
        else -> false
    }

    val targetLocale = remember(language) {
        when (language) {
            "bn" -> Locale.forLanguageTag("bn")
            "en" -> Locale.ENGLISH
            else -> Locale.getDefault()
        }
    }
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val localizedConfig = remember(baseConfig, targetLocale) {
        Configuration(baseConfig).apply {
            setLocale(targetLocale)
        }
    }
    val localizedContext = remember(baseContext, localizedConfig) {
        val configContext = baseContext.createConfigurationContext(localizedConfig)
        LocalizedContextWrapper(baseContext, configContext.resources)
    }

    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val colorScheme = if (darkTheme) DarkMaterialColorScheme else LightMaterialColorScheme
    val textTiers = buildFocusHarborTextTiers(useBengaliFamily = isBengali)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalFocusHarborColors provides extendedColors,
        LocalFocusHarborTextTiers provides textTiers,
        LocalFocusHarborMetrics provides metrics,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = textTiers.toMaterialTypography(),
            content = content,
        )
    }
}

private class LocalizedContextWrapper(
    base: Context,
    private val localizedResources: Resources,
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
