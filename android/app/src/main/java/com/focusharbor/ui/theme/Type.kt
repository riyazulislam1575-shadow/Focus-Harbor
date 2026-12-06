package com.focusharbor.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.focusharbor.R

/**
 * Bundled OFL font families (`03_UI_Spec.md` §3, `06_Plan.md` Task 1.4):
 * - Inter v4.1 (`res/font/inter_*.ttf`, SIL OFL 1.1)
 * - Noto Sans Bengali v3.011 (`res/font/noto_sans_bengali_*.ttf`, SIL OFL 1.1)
 */
val InterFontFamily = FontFamily(
    Font(resId = R.font.inter_regular, weight = FontWeight.Normal),
    Font(resId = R.font.inter_medium, weight = FontWeight.Medium),
    Font(resId = R.font.inter_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.inter_bold, weight = FontWeight.Bold),
    Font(resId = R.font.inter_extrabold, weight = FontWeight.ExtraBold),
)

val NotoSansBengaliFontFamily = FontFamily(
    Font(resId = R.font.noto_sans_bengali_regular, weight = FontWeight.Normal),
    Font(resId = R.font.noto_sans_bengali_medium, weight = FontWeight.Medium),
    Font(resId = R.font.noto_sans_bengali_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.noto_sans_bengali_bold, weight = FontWeight.Bold),
    Font(resId = R.font.noto_sans_bengali_extrabold, weight = FontWeight.ExtraBold),
)

val MonospaceFontFamily = FontFamily.Monospace

/**
 * Step-down scale (in sp) for the single-line Protection Card status row (`02_AppFlow.md` §2c,
 * `prototype/parts/core.js` `fitHome()`): starts at 12.sp and shrinks in 0.5.sp steps to 10.5.sp
 * only when the row would otherwise wrap or overflow.
 */
val STATUS_ROW_SHRINK_STEPS_SP: List<Float> = listOf(12f, 11.5f, 11f, 10.5f)

/**
 * Authoritative typography scale derived 1 px = 1 sp directly from `prototype/parts/app.css`
 * (`03_UI_Spec.md` §3: "the prototype's CSS is the de-facto final scale").
 */
@Immutable
data class FocusHarborTextTiers(
    val body: TextStyle,
    val h1: TextStyle,
    val h2: TextStyle,
    val h3: TextStyle,
    val sm: TextStyle,
    val xs: TextStyle,
    val sub: TextStyle,
    val desc: TextStyle,
    val focusHubDesc: TextStyle,
    val btn: TextStyle,
    val tab: TextStyle,
    val chip: TextStyle,
    val tinyLabel: TextStyle,
    val wordmark: TextStyle,
    val tagline: TextStyle,
    val focusHubCardTitle: TextStyle,
    val hubCardTitle: TextStyle,
    val profileCardTitle: TextStyle,
    val statusRow: TextStyle,
    val lockScreenTime: TextStyle,
    val lockScreenTimeAod: TextStyle,
    val strictFocusTimeLeft: TextStyle,
    val sessionTime: TextStyle,
    val pomoBig: TextStyle,
    val clockBigDigits: TextStyle,
    val waveHeroTitle: TextStyle,
    val numericFamily: FontFamily,
    val mono: TextStyle,
) {
    /** Returns a single-line status-row [TextStyle] clamped to [STATUS_ROW_SHRINK_STEPS_SP]. */
    fun statusRowAtSize(fontSizeSp: Float): TextStyle {
        val clamped = fontSizeSp.coerceIn(
            minimumValue = STATUS_ROW_SHRINK_STEPS_SP.last(),
            maximumValue = STATUS_ROW_SHRINK_STEPS_SP.first(),
        )
        return statusRow.copy(
            fontSize = clamped.sp,
            lineHeight = (clamped * 1.25f).sp,
        )
    }
}

fun buildFocusHarborTextTiers(
    useBengaliFamily: Boolean,
): FocusHarborTextTiers {
    val activeFamily = if (useBengaliFamily) NotoSansBengaliFontFamily else InterFontFamily

    return FocusHarborTextTiers(
        // body { font-size: 15px; line-height: 1.35 } (app.css L29)
        body = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 20.25.sp,
        ),
        // .h1 { font-size: 26px; font-weight: 800; letter-spacing: -.5px; line-height: 1.1 } (app.css L118)
        h1 = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = 28.6.sp,
            letterSpacing = (-0.5).sp,
        ),
        // .h2 { font-size: 21px; font-weight: 800; letter-spacing: -.3px; line-height: 1.15 } (app.css L119)
        h2 = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 21.sp,
            lineHeight = 24.15.sp,
            letterSpacing = (-0.3).sp,
        ),
        // .h3 { font-size: 16px; font-weight: 700; line-height: 1.25 } (app.css L120)
        h3 = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            lineHeight = 20.sp,
        ),
        // .sm { font-size: 13px } (app.css L121)
        sm = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 17.55.sp,
        ),
        // .xs { font-size: 11.5px } (app.css L121)
        xs = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 11.5.sp,
            lineHeight = 15.525.sp,
        ),
        // .sub { font-size: 12px; line-height: 1.45 } (app.css L43)
        sub = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 17.4.sp,
        ),
        // .hub .desc { font-size: 11.5px; line-height: 1.3 } (app.css L359)
        desc = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 11.5.sp,
            lineHeight = 14.95.sp,
        ),
        // .screen.fhub .hub .desc { font-size: 11px; line-height: 1.28 } (app.css L1463)
        focusHubDesc = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 11.sp,
            lineHeight = 14.08.sp,
        ),
        // .btn { font-size: 14px; font-weight: 700 } (app.css L168)
        btn = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 17.5.sp,
        ),
        // .tab { font-size: 10.5px; font-weight: 700 } (app.css L322)
        tab = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
        ),
        // .chip { font-size: 12.5px; font-weight: 600 } (app.css L175)
        chip = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
        ),
        // .tiny-label { font-size: 10.5px; font-weight: 800; letter-spacing: .08em } (app.css L117)
        tinyLabel = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.84.sp,
        ),
        // .body.home .wordmark { font-size: 22px; font-weight: 800; letter-spacing: -.5px; line-height: 1.1 } (app.css L279)
        wordmark = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 22.sp,
            lineHeight = 24.2.sp,
            letterSpacing = (-0.5).sp,
        ),
        // .body.home .tagline { font-size: 11.5px; line-height: 1.3; letter-spacing: -.1px } (app.css L280)
        tagline = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 11.5.sp,
            lineHeight = 14.95.sp,
            letterSpacing = (-0.1).sp,
        ),
        // .screen.fhub .hub b { font-size: 13px; font-weight: 700; line-height: 1.2 } (app.css L1462, L1468)
        focusHubCardTitle = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 15.6.sp,
        ),
        // .hub b { font-size: 13.5px; font-weight: 700 } (app.css L358)
        hubCardTitle = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            lineHeight = 17.5.sp,
        ),
        // .fp-main b { font-size: 15.5px; font-weight: 700 } (app.css L1174)
        profileCardTitle = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.5.sp,
            lineHeight = 20.sp,
        ),
        // .statusrow .stitem (02_AppFlow.md §2c: 12.sp shrinking in 0.5 steps down to 10.5.sp; never wraps)
        statusRow = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            lineHeight = 15.sp,
        ),
        // .blockov.lock .lk-time { font-size: 70px; font-weight: 800; letter-spacing: -2.5px; line-height: 1 } (app.css L1373)
        lockScreenTime = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 70.sp,
            lineHeight = 70.sp,
            letterSpacing = (-2.5).sp,
            fontFeatureSettings = "tnum",
        ),
        // .blockov.lock.aod .lk-time { font-size: 60px; font-weight: 800; letter-spacing: -2.5px; line-height: 1 } (app.css L1405)
        lockScreenTimeAod = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 60.sp,
            lineHeight = 60.sp,
            letterSpacing = (-2.5).sp,
            fontFeatureSettings = "tnum",
        ),
        // .sf-time { font-size: 46px; font-weight: 800; letter-spacing: -1.5px; line-height: 1 } (app.css L1417)
        strictFocusTimeLeft = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 46.sp,
            lineHeight = 46.sp,
            letterSpacing = (-1.5).sp,
            fontFeatureSettings = "tnum",
        ),
        // .sestime { font-size: 76px; font-weight: 800; letter-spacing: -3px; line-height: 1 } (app.css L1020)
        sessionTime = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 76.sp,
            lineHeight = 76.sp,
            letterSpacing = (-3.0).sp,
            fontFeatureSettings = "tnum",
        ),
        // .pomo-big { font-size: 42px; font-weight: 800; letter-spacing: -1.5px; line-height: 1 } (app.css L1252)
        pomoBig = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 42.sp,
            lineHeight = 42.sp,
            letterSpacing = (-1.5).sp,
            fontFeatureSettings = "tnum",
        ),
        // .bigdigits { font-size: 100px; font-weight: 800; letter-spacing: -4px; line-height: 1 } (app.css L452)
        clockBigDigits = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 100.sp,
            lineHeight = 100.sp,
            letterSpacing = (-4.0).sp,
            fontFeatureSettings = "tnum",
        ),
        // .wv-hero.cover .wv-title { font-size: 34px; font-weight: 800; line-height: 1.12; letter-spacing: -.02em } (app.css L997)
        waveHeroTitle = TextStyle(
            fontFamily = activeFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 34.sp,
            lineHeight = 38.08.sp,
            letterSpacing = (-0.68).sp,
        ),
        numericFamily = InterFontFamily,
        // .code { font-size: 12.5px; monospace } (app.css L424)
        mono = TextStyle(
            fontFamily = MonospaceFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
        ),
    )
}

fun FocusHarborTextTiers.toMaterialTypography(): Typography = Typography(
    displayLarge = lockScreenTime,
    displayMedium = strictFocusTimeLeft,
    displaySmall = waveHeroTitle,
    headlineLarge = h1,
    headlineMedium = h2,
    headlineSmall = h3,
    titleLarge = h2,
    titleMedium = profileCardTitle,
    titleSmall = focusHubCardTitle,
    bodyLarge = body,
    bodyMedium = sm,
    bodySmall = sub,
    labelLarge = btn,
    labelMedium = chip,
    labelSmall = tab,
)
