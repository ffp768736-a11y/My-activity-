package com.example.core.navigation.dock

import android.graphics.Matrix
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.parseHexColor
import com.example.core.navigation.DockBorderMode
import com.example.core.navigation.LiquidBarConfig
import kotlin.math.PI
import kotlin.math.sin

fun computePerimeterSeekFraction(touchX: Float, barWidthPx: Float): Float {
    if (barWidthPx <= 0f) return 0f
    return (touchX / barWidthPx).coerceIn(0f, 1f)
}

/**
 * GPU-friendly RGB / Neon / Gradient / Comet / Music-Reactive border modifier using drawWithCache.
 * Allocates paths, matrices, and gradient palettes once per bounds/config change.
 */
@Composable
fun Modifier.dockNeonBorder(
    config: LiquidBarConfig,
    shape: Shape,
    primaryColor: Color,
    secondaryColor: Color,
    allowContinuousAnimation: Boolean,
    musicEnergy: Float = 0f,
    musicBeat: Float = 0f,
    musicSeekProgress: Float? = null,
    isMusicSeeking: Boolean = false,
    musicSeekAccent: Color? = null
): Modifier {
    val seekActive = musicSeekProgress != null
    if (!seekActive && (config.borderMode == DockBorderMode.NONE || config.borderThicknessDp <= 0.05f || config.borderOpacity <= 0.02f)) {
        return this
    }

    val needsContinuousPhase = allowContinuousAnimation && when (config.borderMode) {
        DockBorderMode.RGB_CYCLE,
        DockBorderMode.RAINBOW_FLOW,
        DockBorderMode.COMET,
        DockBorderMode.PULSE -> true
        else -> false
    }

    val phase = if (needsContinuousPhase) {
        val durationMs = (2800f / config.borderAnimationSpeed.coerceIn(0.25f, 3.0f)).toInt().coerceIn(700, 9000)
        val transition = rememberInfiniteTransition(label = "dockBorderPhase")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "borderPhaseAngle"
        )
        if (config.borderClockwise) animated else 1f - animated
    } else {
        0f
    }

    val borderPrimary = remember(config.borderPrimaryHex, primaryColor) {
        parseHexColor(config.borderPrimaryHex, primaryColor)
    }
    val borderSecondary = remember(config.borderSecondaryHex, secondaryColor) {
        parseHexColor(config.borderSecondaryHex, secondaryColor)
    }
    val extraStops = remember(config.borderExtraStopsHex) {
        config.borderExtraStopsHex.mapNotNull { hex ->
            runCatching { parseHexColor(hex, Color.Transparent) }.getOrNull()?.takeIf { it.alpha > 0f }
        }
    }

    return this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val cachedPath = outline.toCachedPath()
        val strokePx = config.borderThicknessDp.coerceIn(0.4f, 4f).dp.toPx()
        val glowPx = (config.borderGlowRadiusDp.coerceIn(0f, 24f) * (0.4f + config.glowIntensity * 0.6f)).dp.toPx()
        val opacity = config.borderOpacity.coerceIn(0.05f, 1f)

        val rainbowColors = listOf(
            Color(0xFFFF2E93),
            Color(0xFFF97316),
            Color(0xFFFACC15),
            Color(0xFF34D399),
            Color(0xFF00F5FF),
            Color(0xFF8B5CF6),
            Color(0xFFFF2E93)
        )
        val multiStopColors = buildList {
            add(borderPrimary)
            add(borderSecondary)
            addAll(extraStops)
            add(borderPrimary)
        }

        val cometMatrix = Matrix()
        val cometShader = if (config.borderMode == DockBorderMode.COMET) {
            SweepGradient(
                size.width / 2f,
                size.height / 2f,
                intArrayOf(
                    borderPrimary.copy(alpha = 0.08f * opacity).toArgb(),
                    borderPrimary.copy(alpha = 0.14f * opacity).toArgb(),
                    borderSecondary.copy(alpha = 0.72f * opacity).toArgb(),
                    Color.White.copy(alpha = opacity).toArgb(),
                    borderPrimary.copy(alpha = 0.10f * opacity).toArgb()
                ),
                floatArrayOf(0f, 0.68f, 0.86f, 0.96f, 1f)
            )
        } else null

        val cometBrush = cometShader?.let { shader ->
            object : ShaderBrush() {
                override fun createShader(size: Size): Shader = shader
            }
        }

        val pathMeasure = PathMeasure()
        val seekProgressPath = Path()
        val topSeekPath = if (seekActive) extractTopBorderPath(cachedPath, size.width, size.height) else null
        val topSeekTrackPx = maxOf(strokePx * 1.55f, 3.6.dp.toPx())
        val topSeekActivePx = maxOf(strokePx * 1.95f, 4.4.dp.toPx())

        onDrawWithContent {
            drawContent()

            val beatBoost = if (config.borderMode == DockBorderMode.MUSIC_REACTIVE || config.hasVisualEffect("effect_beat_border")) {
                (musicEnergy * 0.4f + musicBeat * 0.6f).coerceIn(0f, 1f)
            } else 0f

            val dynamicAlpha = when (config.borderMode) {
                DockBorderMode.PULSE -> {
                    val wave = 0.45f + 0.55f * ((sin(phase * 2f * PI.toFloat()) + 1f) / 2f)
                    (opacity * wave).coerceIn(0.1f, 1f)
                }
                DockBorderMode.MUSIC_REACTIVE -> (opacity * (0.45f + beatBoost * 0.55f)).coerceIn(0.15f, 1f)
                else -> opacity
            }

            if (cometShader != null) {
                cometMatrix.setRotate(phase * 360f, size.width / 2f, size.height / 2f)
                cometShader.setLocalMatrix(cometMatrix)
            }

            val brush: Brush? = when (config.borderMode) {
                DockBorderMode.NONE -> null
                DockBorderMode.SINGLE -> Brush.linearGradient(
                    listOf(
                        borderPrimary.copy(alpha = dynamicAlpha),
                        borderPrimary.copy(alpha = (dynamicAlpha * 0.85f))
                    )
                )
                DockBorderMode.DUAL_GRADIENT -> Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.35f * dynamicAlpha).coerceIn(0f, 1f)),
                        borderPrimary.copy(alpha = dynamicAlpha),
                        borderSecondary.copy(alpha = dynamicAlpha)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                DockBorderMode.RGB_CYCLE -> {
                    val idx = (phase * 6f)
                    val c1 = sampleCyclicColor(rainbowColors, idx)
                    val c2 = sampleCyclicColor(rainbowColors, idx + 2f)
                    Brush.linearGradient(
                        colors = listOf(c1.copy(alpha = dynamicAlpha), c2.copy(alpha = dynamicAlpha)),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                }
                DockBorderMode.RAINBOW_FLOW -> {
                    val shift = phase * size.width * 2f
                    Brush.linearGradient(
                        colors = rainbowColors.map { it.copy(alpha = dynamicAlpha) },
                        start = Offset(shift - size.width, 0f),
                        end = Offset(shift + size.width, size.height)
                    )
                }
                DockBorderMode.MULTI_STOP -> Brush.linearGradient(
                    colors = multiStopColors.map { it.copy(alpha = dynamicAlpha) },
                    start = Offset.Zero,
                    end = Offset(size.width, 0f)
                )
                DockBorderMode.COMET -> cometBrush ?: Brush.linearGradient(
                    listOf(borderPrimary.copy(alpha = dynamicAlpha), borderSecondary.copy(alpha = dynamicAlpha))
                )
                DockBorderMode.PULSE -> Brush.linearGradient(
                    colors = listOf(
                        borderPrimary.copy(alpha = dynamicAlpha),
                        borderSecondary.copy(alpha = dynamicAlpha),
                        borderPrimary.copy(alpha = dynamicAlpha)
                    )
                )
                DockBorderMode.MUSIC_REACTIVE -> {
                    val reactiveA = lerp(borderPrimary, Color.White, beatBoost * 0.4f).copy(alpha = dynamicAlpha)
                    val reactiveB = lerp(borderSecondary, borderPrimary, beatBoost * 0.5f).copy(alpha = dynamicAlpha)
                    Brush.linearGradient(
                        colors = listOf(reactiveA, reactiveB, reactiveA),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                }
            }

            if (brush != null && config.borderThicknessDp > 0.05f && config.borderOpacity > 0.02f) {
                if (glowPx > 1f) {
                    val haloWidth = strokePx + glowPx * (0.55f + beatBoost * 0.45f)
                    drawPath(
                        path = cachedPath,
                        brush = brush,
                        alpha = (0.24f * dynamicAlpha).coerceIn(0f, 0.45f),
                        style = Stroke(width = haloWidth, cap = StrokeCap.Round)
                    )
                }
                drawPath(
                    path = cachedPath,
                    brush = brush,
                    style = Stroke(width = strokePx * (1f + beatBoost * 0.35f), cap = StrokeCap.Round)
                )
            }

            if (seekActive && topSeekPath != null) {
                val frac = (musicSeekProgress ?: 0f).coerceIn(0f, 1f)
                val seekPrimary = musicSeekAccent ?: borderPrimary
                val seekBrush = Brush.horizontalGradient(
                    colors = listOf(seekPrimary, borderSecondary, Color.White)
                )
                // Contrast track strictly along the top border of the Liquid Bar
                drawPath(
                    path = topSeekPath,
                    color = Color(0xFF060B18).copy(alpha = 0.50f),
                    style = Stroke(width = topSeekTrackPx + 1.2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = topSeekPath,
                    color = seekPrimary.copy(alpha = 0.34f),
                    style = Stroke(width = topSeekTrackPx, cap = StrokeCap.Round)
                )

                pathMeasure.setPath(topSeekPath, forceClosed = false)
                val topTotalLen = pathMeasure.length
                val targetLen = (topTotalLen * frac).coerceIn(0f, topTotalLen)
                val foregroundStroke = if (isMusicSeeking) topSeekActivePx * 1.28f else topSeekActivePx

                if (targetLen > 1f) {
                    seekProgressPath.rewind()
                    pathMeasure.getSegment(0f, targetLen, seekProgressPath, startWithMoveTo = true)
                    // Glow halo strictly along top progress segment
                    drawPath(
                        path = seekProgressPath,
                        brush = seekBrush,
                        alpha = if (isMusicSeeking) 0.58f else 0.36f,
                        style = Stroke(
                            width = foregroundStroke + (if (isMusicSeeking) 5.5.dp.toPx() else 3.5.dp.toPx()),
                            cap = StrokeCap.Round
                        )
                    )
                    // Crisp, slightly thicker top-border seek trace
                    drawPath(
                        path = seekProgressPath,
                        brush = seekBrush,
                        style = Stroke(
                            width = foregroundStroke,
                            cap = StrokeCap.Round
                        )
                    )
                }
                if (topTotalLen > 1f) {
                    val orbPos = pathMeasure.getPosition(targetLen)
                    val orbRadius = if (isMusicSeeking) 6.8.dp.toPx() else 4.6.dp.toPx()
                    drawCircle(
                        color = seekPrimary.copy(alpha = 0.45f),
                        radius = orbRadius * 1.85f,
                        center = orbPos
                    )
                    drawCircle(
                        color = Color.White,
                        radius = orbRadius,
                        center = orbPos
                    )
                }
            }
        }
    }
}

internal fun extractTopBorderPath(
    perimeterPath: Path,
    width: Float,
    height: Float,
    sampleCount: Int = 180
): Path {
    if (width <= 2f || height <= 2f) {
        return Path().apply {
            moveTo(0f, 0f)
            lineTo(width.coerceAtLeast(1f), 0f)
        }
    }
    val pm = PathMeasure().apply { setPath(perimeterPath, forceClosed = true) }
    val totalLen = pm.length
    if (totalLen <= 2f) {
        return Path().apply {
            moveTo(0f, 0f)
            lineTo(width, 0f)
        }
    }
    val maxTopY = (height * 0.28f).coerceAtLeast(10f)
    val upperPoints = ArrayList<Offset>(sampleCount)
    for (i in 0..sampleCount) {
        val dist = totalLen * (i.toFloat() / sampleCount)
        val pos = pm.getPosition(dist)
        if (pos.y <= maxTopY) {
            upperPoints.add(pos)
        }
    }
    if (upperPoints.size < 2) {
        return Path().apply {
            moveTo(0f, 0f)
            lineTo(width, 0f)
        }
    }
    upperPoints.sortBy { it.x }
    val topPath = Path()
    var lastX = Float.NEGATIVE_INFINITY
    upperPoints.forEach { pt ->
        if (lastX == Float.NEGATIVE_INFINITY) {
            topPath.moveTo(pt.x, pt.y)
            lastX = pt.x
        } else if (pt.x - lastX >= 0.4f) {
            topPath.lineTo(pt.x, pt.y)
            lastX = pt.x
        }
    }
    val lastPt = upperPoints.last()
    if (lastPt.x > lastX) {
        topPath.lineTo(lastPt.x, lastPt.y)
    }
    return topPath
}

private fun Outline.toCachedPath(): Path = when (this) {
    is Outline.Generic -> path
    is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
    is Outline.Rectangle -> Path().apply { addRect(rect) }
}

private fun sampleCyclicColor(palette: List<Color>, position: Float): Color {
    if (palette.isEmpty()) return Color.Cyan
    if (palette.size == 1) return palette.first()
    val wrapped = ((position % (palette.size - 1)) + (palette.size - 1)) % (palette.size - 1)
    val i0 = wrapped.toInt().coerceIn(0, palette.lastIndex)
    val i1 = (i0 + 1).coerceIn(0, palette.lastIndex)
    val frac = wrapped - i0
    return lerp(palette[i0], palette[i1], frac)
}
