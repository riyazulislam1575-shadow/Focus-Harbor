package com.focusharbor.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.focusharbor.R
import kotlinx.coroutines.delay

/**
 * Cold-start Boot Splash overlay (`02_AppFlow.md` §0a, `03_UI_Spec.md` §1a, `prototype/index.html` L722–785):
 * - Takes no input and never blocks or alters the Home start destination underneath.
 * - Contains zero text, tagline, spinner, or buttons.
 * - Uses scene-only dark sky / rain / house colours in scene mode and the raw 128 px bitmap logo
 *   (never tinted or re-drawn) in logo-sweep / reduce-motion modes.
 */
@Composable
fun BootSplashOverlay(
    mode: BootSplashMode,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val holdMs = remember(mode) { BootSplashRules.holdDurationMillis(mode) }
    val fadeMs = remember(mode) { BootSplashRules.fadeOutDurationMillis(mode) }

    var elapsedMs by remember(mode) { mutableFloatStateOf(0f) }
    var splashAlpha by remember(mode) { mutableFloatStateOf(1f) }
    var completed by remember(mode) { mutableStateOf(false) }

    LaunchedEffect(mode) {
        val totalMs = holdMs + fadeMs.toLong()
        if (mode == BootSplashMode.REDUCE_MOTION_LOGO) {
            delay(holdMs)
            completed = true
            onFinished()
            return@LaunchedEffect
        }

        val startNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val currentElapsed = ((nowNanos - startNanos) / 1_000_000L).toFloat()
            elapsedMs = currentElapsed
            if (currentElapsed >= holdMs) {
                if (fadeMs <= 0) {
                    splashAlpha = 0f
                    break
                }
                val fadeFraction = ((currentElapsed - holdMs) / fadeMs.toFloat()).coerceIn(0f, 1f)
                splashAlpha = 1f - fadeFraction
            } else {
                splashAlpha = 1f
            }
            if (currentElapsed >= totalMs) break
        }
        if (!completed) {
            completed = true
            onFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(splashAlpha)
            .background(Color(0xFF1B2B21))
            .semantics { contentDescription = "Focus Harbor" },
        contentAlignment = Alignment.Center,
    ) {
        when (mode) {
            BootSplashMode.STORM_SHELTER_SCENE -> StormToShelterScene(elapsedMs = elapsedMs)
            BootSplashMode.LOGO_SWEEP -> LogoWithSweep(elapsedMs = elapsedMs)
            BootSplashMode.REDUCE_MOTION_LOGO -> StaticLogoMark()
        }
    }
}

@Composable
private fun StaticLogoMark() {
    Image(
        painter = painterResource(id = R.drawable.ic_focus_harbor_logo_128),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(128.dp),
    )
}

@Composable
private fun LogoWithSweep(elapsedMs: Float) {
    val fadeInProgress = (elapsedMs / 400f).coerceIn(0f, 1f)
    val scale = 0.96f + 0.04f * (1f - (1f - fadeInProgress) * (1f - fadeInProgress))
    val sweepProgress = ((elapsedMs - 300f) / 700f).coerceIn(0f, 1f)
    val sweepActive = elapsedMs in 300f..1_050f

    Box(
        modifier = Modifier
            .size(128.dp)
            .graphicsLayer {
                alpha = fadeInProgress
                scaleX = scale
                scaleY = scale
                compositingStrategy = CompositingStrategy.Offscreen
            },
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_focus_harbor_logo_128),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        if (sweepActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bandWidth = size.width * 0.55f
                val travelStart = -bandWidth * 1.6f
                val travelEnd = size.width * 1.65f
                val left = travelStart + (travelEnd - travelStart) * sweepProgress

                withTransform({
                    rotate(degrees = 14f, pivot = center)
                }) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.55f),
                                Color.Transparent,
                            ),
                            startX = left,
                            endX = left + bandWidth,
                        ),
                        topLeft = Offset(left, -size.height * 0.3f),
                        size = Size(bandWidth, size.height * 1.6f),
                        blendMode = BlendMode.SrcAtop,
                    )
                }
            }
        }
    }
}

@Composable
private fun StormToShelterScene(elapsedMs: Float) {
    val stormAlpha = BootSplashRules.stormIntensityAt(elapsedMs)
    val flashAlpha = BootSplashRules.flashAlphaAt(elapsedMs)
    val boltAlpha = BootSplashRules.boltAlphaAt(elapsedMs)
    val calmAlpha = BootSplashRules.calmAlphaAt(elapsedMs)
    val doorScaleX = BootSplashRules.doorScaleXAt(elapsedMs)
    val windowGlowAlpha = BootSplashRules.windowGlowAlphaAt(elapsedMs)
    val orbTravel = BootSplashRules.orbTravelProgressAt(elapsedMs)
    val orbBobFraction = BootSplashRules.orbBobOffsetFractionAt(elapsedMs)
    val orbEnterAlpha = BootSplashRules.orbEnterAlphaAt(elapsedMs)
    val orbEnterScale = BootSplashRules.orbEnterScaleAt(elapsedMs)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val densityScale = density
        val skyAlpha = (elapsedMs / 300f).coerceIn(0f, 1f)

        // 1. Dark storm sky (#070D0A -> #122019 -> #1B2B21)
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFF070D0A).copy(alpha = skyAlpha),
                0.55f to Color(0xFF122019).copy(alpha = skyAlpha),
                1f to Color(0xFF1B2B21).copy(alpha = skyAlpha),
            ),
        )

        // 2. Three drifting blurred-feel storm clouds (#0A120E)
        val cloudDrift = -70f * densityScale * (elapsedMs / 2_400f).coerceIn(0f, 1f)
        val cloudAlpha = when {
            elapsedMs < 400f -> (elapsedMs / 400f)
            elapsedMs < 2_300f -> 1f
            elapsedMs < 2_800f -> 1f - ((elapsedMs - 2_300f) / 500f)
            else -> 0f
        }.coerceIn(0f, 1f)

        if (cloudAlpha > 0.01f) {
            drawStormCloud(
                left = 0f + cloudDrift,
                top = 10.dp.toPx(),
                width = 200.dp.toPx(),
                height = 54.dp.toPx(),
                alpha = cloudAlpha * 0.92f,
            )
            drawStormCloud(
                left = w * 0.40f + cloudDrift,
                top = 34.dp.toPx(),
                width = 240.dp.toPx(),
                height = 60.dp.toPx(),
                alpha = cloudAlpha * 0.88f,
            )
            drawStormCloud(
                left = w * 0.70f + cloudDrift,
                top = 0f,
                width = 180.dp.toPx(),
                height = 46.dp.toPx(),
                alpha = cloudAlpha * 0.85f,
            )
        }

        // 3. Two slanted rain layers (#D6E8DE @ .42 & .22)
        if (stormAlpha > 0.01f) {
            drawRainLayer(
                elapsedMs = elapsedMs,
                cycleMs = 500f,
                streakLength = 22.dp.toPx(),
                spacingX = 28.dp.toPx(),
                spacingY = 44.dp.toPx(),
                strokeWidth = 1.6.dp.toPx(),
                alpha = 0.42f * stormAlpha,
            )
            drawRainLayer(
                elapsedMs = elapsedMs,
                cycleMs = 380f,
                streakLength = 15.dp.toPx(),
                spacingX = 20.dp.toPx(),
                spacingY = 30.dp.toPx(),
                strokeWidth = 1.1.dp.toPx(),
                alpha = 0.22f * stormAlpha,
            )
        }

        // 4. Jagged lightning bolt
        if (boltAlpha > 0.01f) {
            val boltW = 26.dp.toPx()
            val boltH = 52.dp.toPx()
            val boltLeft = w * 0.82f - boltW
            val boltTop = h * 0.06f
            val boltPath = Path().apply {
                moveTo(boltLeft + boltW * (22f / 40f), boltTop)
                lineTo(boltLeft + boltW * (6f / 40f), boltTop + boltH * (42f / 80f))
                lineTo(boltLeft + boltW * (18f / 40f), boltTop + boltH * (42f / 80f))
                lineTo(boltLeft + boltW * (10f / 40f), boltTop + boltH)
                lineTo(boltLeft + boltW * (34f / 40f), boltTop + boltH * (30f / 80f))
                lineTo(boltLeft + boltW * (20f / 40f), boltTop + boltH * (30f / 80f))
                lineTo(boltLeft + boltW * (30f / 40f), boltTop)
                close()
            }
            drawPath(boltPath, color = Color(0xFFBFE3FF).copy(alpha = 0.45f * boltAlpha))
            drawPath(boltPath, color = Color(0xFFEAF6FF).copy(alpha = boltAlpha))
        }

        // 5. Calm settling scrim (#1B2B21) behind ground & house
        if (calmAlpha > 0f) {
            drawRect(color = Color(0xFF1B2B21).copy(alpha = calmAlpha))
        }

        // 6. Ground band (#132119 -> #0E1813) matching prototype calc(50% + 116dp)
        val stageHeight = 300.dp.toPx()
        val stageTop = (h - stageHeight) * 0.5f
        val groundTop = (h * 0.5f) + 116.dp.toPx()
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF132119), Color(0xFF0E1813)),
                startY = groundTop,
                endY = h,
            ),
            topLeft = Offset(0f, groundTop),
            size = Size(w, (h - groundTop).coerceAtLeast(0f)),
        )

        // 7. Shelter house (viewBox 100 x 90, 100dp x 90dp, right=22dp, bottom=30dp inside stage)
        val houseW = 100.dp.toPx()
        val houseH = 90.dp.toPx()
        val houseLeft = w - 22.dp.toPx() - houseW
        val houseTop = stageTop + stageHeight - 30.dp.toPx() - houseH
        val sx = houseW / 100f
        val sy = houseH / 90f

        // Chimney
        drawRect(
            color = Color(0xFF2E4A3A),
            topLeft = Offset(houseLeft + 70f * sx, houseTop + 14f * sy),
            size = Size(8f * sx, 18f * sy),
        )
        // House body
        drawRoundRect(
            color = Color(0xFF2E4A3A),
            topLeft = Offset(houseLeft + 10f * sx, houseTop + 38f * sy),
            size = Size(80f * sx, 52f * sy),
            cornerRadius = CornerRadius(3f * sx, 3f * sy),
        )
        // Roof triangle
        val roofPath = Path().apply {
            moveTo(houseLeft + 4f * sx, houseTop + 40f * sy)
            lineTo(houseLeft + 50f * sx, houseTop + 6f * sy)
            lineTo(houseLeft + 96f * sx, houseTop + 40f * sy)
            close()
        }
        drawPath(roofPath, color = Color(0xFF3C5E49))

        // Doorway dark interior (#14231B)
        drawRoundRect(
            color = Color(0xFF14231B),
            topLeft = Offset(houseLeft + 42f * sx, houseTop + 56f * sy),
            size = Size(18f * sx, 34f * sy),
            cornerRadius = CornerRadius(2f * sx, 2f * sy),
        )

        // Clay hinged door (#B58B70), hinges at x=43
        drawRoundRect(
            color = Color(0xFFB58B70),
            topLeft = Offset(houseLeft + 43f * sx, houseTop + 57f * sy),
            size = Size(16f * sx * doorScaleX, 33f * sy),
            cornerRadius = CornerRadius(1.5f * sx, 1.5f * sy),
        )

        // Left & right unlit windows (#3A5A48)
        drawRoundRect(
            color = Color(0xFF3A5A48),
            topLeft = Offset(houseLeft + 20f * sx, houseTop + 50f * sy),
            size = Size(14f * sx, 12f * sy),
            cornerRadius = CornerRadius(1.5f * sx, 1.5f * sy),
        )
        drawRoundRect(
            color = Color(0xFF3A5A48),
            topLeft = Offset(houseLeft + 66f * sx, houseTop + 50f * sy),
            size = Size(14f * sx, 12f * sy),
            cornerRadius = CornerRadius(1.5f * sx, 1.5f * sy),
        )

        // Left window mint glow & soft radial halo (#96F6CA) at 2.55s
        if (windowGlowAlpha > 0.01f) {
            val haloCenter = Offset(houseLeft + 27f * sx, houseTop + 56f * sy)
            val haloRadius = 18f * sx
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF96F6CA).copy(alpha = 0.55f * windowGlowAlpha),
                        Color(0xFF96F6CA).copy(alpha = 0f),
                    ),
                    center = haloCenter,
                    radius = haloRadius * 1.4f,
                ),
                center = haloCenter,
                radius = haloRadius * 1.4f,
            )
            drawRoundRect(
                color = Color(0xFF96F6CA).copy(alpha = windowGlowAlpha),
                topLeft = Offset(houseLeft + 20f * sx, houseTop + 50f * sy),
                size = Size(14f * sx, 12f * sy),
                cornerRadius = CornerRadius(1.5f * sx, 1.5f * sy),
            )
        }

        // 8. Drifting glowing mint orb (#E9FFF4 -> #96F6CA -> #55DA99)
        if (orbEnterAlpha > 0.01f && orbEnterScale > 0.01f) {
            val orbRadius = (9.dp.toPx()) * orbEnterScale
            val startX = 8.dp.toPx() + 9.dp.toPx()
            val endX = (w - 80.dp.toPx()) + 9.dp.toPx()
            val orbX = startX + (endX - startX) * orbTravel
            val baseOrbY = stageTop + stageHeight - 44.dp.toPx() - 9.dp.toPx()
            val orbY = baseOrbY + 6.dp.toPx() * orbBobFraction

            val glowRadius = orbRadius * 2.5f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF96F6CA).copy(alpha = 0.48f * orbEnterAlpha),
                        Color(0xFF96F6CA).copy(alpha = 0f),
                    ),
                    center = Offset(orbX, orbY),
                    radius = glowRadius,
                ),
                center = Offset(orbX, orbY),
                radius = glowRadius,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE9FFF4).copy(alpha = orbEnterAlpha),
                        Color(0xFF96F6CA).copy(alpha = orbEnterAlpha),
                        Color(0xFF55DA99).copy(alpha = orbEnterAlpha),
                    ),
                    center = Offset(orbX - orbRadius * 0.2f, orbY - orbRadius * 0.25f),
                    radius = orbRadius * 1.1f,
                ),
                center = Offset(orbX, orbY),
                radius = orbRadius,
            )
        }

        // 9. Sky flash (#DCEFFF)
        if (flashAlpha > 0.01f) {
            drawRect(color = Color(0xFFDCEFFF).copy(alpha = flashAlpha * 0.55f))
        }
    }
}

private fun DrawScope.drawStormCloud(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    alpha: Float,
) {
    val center = Offset(left + width * 0.5f, top + height * 0.5f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF0A120E).copy(alpha = alpha),
                Color(0xFF0A120E).copy(alpha = 0f),
            ),
            center = center,
            radius = width * 0.55f,
        ),
        topLeft = Offset(left, top),
        size = Size(width, height),
    )
}

private fun DrawScope.drawRainLayer(
    elapsedMs: Float,
    cycleMs: Float,
    streakLength: Float,
    spacingX: Float,
    spacingY: Float,
    strokeWidth: Float,
    alpha: Float,
) {
    val rainColor = Color(0xFFD6E8DE).copy(alpha = alpha)
    val offsetFraction = ((elapsedMs % cycleMs) / cycleMs)
    val yOffset = offsetFraction * spacingY
    val skewSlope = -0.32f // ~ -18 deg slant

    val cols = (size.width / spacingX).toInt() + 4
    val rows = (size.height / spacingY).toInt() + 3

    for (col in -1..cols) {
        val baseX = col * spacingX + (col % 2) * (spacingX * 0.45f)
        for (row in -1..rows) {
            val topY = row * spacingY + yOffset
            val start = Offset(baseX + topY * skewSlope * -0.15f, topY)
            val end = Offset(start.x + streakLength * skewSlope, topY + streakLength)
            drawLine(
                color = rainColor,
                start = start,
                end = end,
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
    }
}
