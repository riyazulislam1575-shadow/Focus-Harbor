package com.focusharbor.ui.splash

import android.content.Context
import android.provider.Settings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class BootSplashMode {
    STORM_SHELTER_SCENE,
    LOGO_SWEEP,
    REDUCE_MOTION_LOGO,
}

/**
 * Pure resolution and timeline rules for the cold-start boot splash (`02_AppFlow.md` §0a,
 * `03_UI_Spec.md` §1a, `prototype/index.html` L722–785 & L4777).
 *
 * - Shown on every cold start (never only on first run).
 * - First boot after install ALWAYS plays the storm -> shelter scene regardless of toggle,
 *   unless OS reduce-motion is enabled.
 * - OS reduce-motion overrides both `firstBootDone` and `splashAnimationEnabled`.
 */
object BootSplashRules {
    const val SCENE_HOLD_MS = 3_600L
    const val LOGO_SWEEP_HOLD_MS = 1_300L
    const val REDUCE_MOTION_HOLD_MS = 1_200L
    const val FADE_OUT_MS = 280 // <= 300 ms per 02_AppFlow.md §0a

    fun resolveMode(
        firstBootDone: Boolean,
        splashAnimationEnabled: Boolean,
        reduceMotionEnabled: Boolean,
    ): BootSplashMode = when {
        reduceMotionEnabled -> BootSplashMode.REDUCE_MOTION_LOGO
        !firstBootDone || splashAnimationEnabled -> BootSplashMode.STORM_SHELTER_SCENE
        else -> BootSplashMode.LOGO_SWEEP
    }

    fun holdDurationMillis(mode: BootSplashMode): Long = when (mode) {
        BootSplashMode.STORM_SHELTER_SCENE -> SCENE_HOLD_MS
        BootSplashMode.LOGO_SWEEP -> LOGO_SWEEP_HOLD_MS
        BootSplashMode.REDUCE_MOTION_LOGO -> REDUCE_MOTION_HOLD_MS
    }

    fun fadeOutDurationMillis(mode: BootSplashMode): Int = when (mode) {
        BootSplashMode.REDUCE_MOTION_LOGO -> 0
        BootSplashMode.STORM_SHELTER_SCENE,
        BootSplashMode.LOGO_SWEEP -> FADE_OUT_MS
    }

    fun isReduceMotionEnabled(context: Context): Boolean = runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        scale == 0f
    }.getOrDefault(false)

    // ---- Normalized timeline helpers (0f..1f over 3600 ms for the storm -> shelter scene) ----

    fun stormIntensityAt(elapsedMs: Float): Float = when {
        elapsedMs <= 0f -> 0f
        elapsedMs < 256f -> elapsedMs / 256f
        elapsedMs < 2_368f -> 1f
        elapsedMs < 2_944f -> 1f - ((elapsedMs - 2_368f) / 576f)
        else -> 0f
    }.coerceIn(0f, 1f)

    fun flashAlphaAt(elapsedMs: Float): Float {
        // Matches spFlash (1600 ms cycle): spikes near 448 ms (0.50), 512 ms (0.35), and 1248 ms (0.45)
        val p = elapsedMs / 1_600f
        return when {
            p < 0.26f || p > 0.81f -> 0f
            p < 0.28f -> lerp(0f, 0.50f, (p - 0.26f) / 0.02f)
            p < 0.30f -> lerp(0.50f, 0.05f, (p - 0.28f) / 0.02f)
            p < 0.32f -> lerp(0.05f, 0.35f, (p - 0.30f) / 0.02f)
            p < 0.35f -> lerp(0.35f, 0f, (p - 0.32f) / 0.03f)
            p < 0.76f -> 0f
            p < 0.78f -> lerp(0f, 0.45f, (p - 0.76f) / 0.02f)
            else -> lerp(0.45f, 0f, (p - 0.78f) / 0.03f)
        }.coerceIn(0f, 1f)
    }

    fun boltAlphaAt(elapsedMs: Float): Float {
        // Matches spBolt (1600 ms): flashes between 1216 ms (0.76) and 1376 ms (0.86)
        val p = elapsedMs / 1_600f
        return when {
            p < 0.76f || p > 0.86f -> 0f
            p < 0.78f -> lerp(0f, 1f, (p - 0.76f) / 0.02f)
            p < 0.80f -> lerp(1f, 0.20f, (p - 0.78f) / 0.02f)
            p < 0.82f -> lerp(0.20f, 0.90f, (p - 0.80f) / 0.02f)
            else -> lerp(0.90f, 0f, (p - 0.82f) / 0.04f)
        }.coerceIn(0f, 1f)
    }

    fun doorScaleXAt(elapsedMs: Float): Float = when {
        elapsedMs < 2_000f -> 1f
        elapsedMs < 2_300f -> lerp(1f, 0.12f, easeOut((elapsedMs - 2_000f) / 300f))
        elapsedMs < 2_500f -> 0.12f
        elapsedMs < 2_850f -> lerp(0.12f, 1f, easeIn((elapsedMs - 2_500f) / 350f))
        else -> 1f
    }.coerceIn(0.12f, 1f)

    fun windowGlowAlphaAt(elapsedMs: Float): Float = when {
        elapsedMs < 2_550f -> 0f
        elapsedMs < 2_950f -> easeOut((elapsedMs - 2_550f) / 400f)
        else -> 1f
    }.coerceIn(0f, 1f)

    fun calmAlphaAt(elapsedMs: Float): Float = when {
        elapsedMs < 2_400f -> 0f
        elapsedMs < 3_000f -> easeInOut((elapsedMs - 2_400f) / 600f)
        else -> 1f
    }.coerceIn(0f, 1f)

    fun orbTravelProgressAt(elapsedMs: Float): Float {
        if (elapsedMs <= 300f) return 0f
        if (elapsedMs >= 2_050f) return 1f
        return easeInOut((elapsedMs - 300f) / 1_750f).coerceIn(0f, 1f)
    }

    fun orbBobOffsetFractionAt(elapsedMs: Float): Float {
        if (elapsedMs < 300f || elapsedMs > 2_050f) return 0f
        val cycles = ((elapsedMs - 300f) / 500f) * PI
        return -abs(sin(cycles)).toFloat()
    }

    fun orbEnterAlphaAt(elapsedMs: Float): Float = when {
        elapsedMs < 2_050f -> 1f
        elapsedMs < 2_400f -> 1f - easeIn((elapsedMs - 2_050f) / 350f)
        else -> 0f
    }.coerceIn(0f, 1f)

    fun orbEnterScaleAt(elapsedMs: Float): Float = when {
        elapsedMs < 2_050f -> 1f
        elapsedMs < 2_400f -> lerp(1f, 0.35f, easeIn((elapsedMs - 2_050f) / 350f))
        else -> 0f
    }.coerceIn(0f, 1f)

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    private fun easeOut(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return 1f - (1f - c) * (1f - c)
    }

    private fun easeIn(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c
    }

    private fun easeInOut(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }
}
