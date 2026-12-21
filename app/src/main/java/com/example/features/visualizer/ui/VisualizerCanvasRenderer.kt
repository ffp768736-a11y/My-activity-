package com.example.features.visualizer.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.example.features.visualizer.model.AnimationDirection
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.features.visualizer.model.EffectLayerConfig
import com.example.features.visualizer.model.VisualizerBackgroundEffect
import com.example.features.visualizer.model.VisualizerSettings
import com.example.features.visualizer.model.VisualizerStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private class ParticleNode(
    var xNorm: Float,
    var yNorm: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var life: Float,
    var colorMix: Float
)

private class ShockwaveRing(
    var radiusNorm: Float,
    var alpha: Float,
    var strokeScale: Float
)

private class ReusableVisualizerScratch {
    val pathA = Path()
    val pathB = Path()
    val pathC = Path()
    val fillPath = Path()
    val waterfallHistory = ArrayDeque<FloatArray>(14)
}

@Composable
fun VisualizerBackgroundCanvas(
    spectrum: AudioSpectrumFrame,
    settings: VisualizerSettings,
    isMiniMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val globalColors = settings.resolvedColors()
    Canvas(modifier = modifier.fillMaxSize()) {
        drawBackgroundEffect(
            effect = settings.backgroundEffect,
            spectrum = spectrum,
            c1 = globalColors.first,
            c2 = globalColors.second,
            c3 = globalColors.third,
            glow = settings.glowIntensity,
            isMiniMode = isMiniMode
        )
    }
}

@Composable
fun NeonCyberpunkVisualizerCanvas(
    spectrum: AudioSpectrumFrame,
    settings: VisualizerSettings,
    isMiniMode: Boolean,
    modifier: Modifier = Modifier,
    activeStyles: List<VisualizerStyle> = settings.resolveActiveStyles(emptyList()),
    transparentOverlay: Boolean = false
) {
    val globalColors = settings.resolvedColors()

    var basePhase by remember { mutableFloatStateOf(0f) }
    val peakHold = remember { FloatArray(96) }
    val particles = remember { mutableListOf<ParticleNode>() }
    val rings = remember { mutableListOf<ShockwaveRing>() }
    val scratch = remember { ReusableVisualizerScratch() }
    var lastFrameNanos by remember { mutableStateOf(0L) }

    // Smooth per-effect layer opacity transitions prevent flicker when shuffling or toggling effects
    val activeSet = remember(activeStyles) { activeStyles.toSet() }
    val animatedAlphas = VisualizerStyle.entries.associateWith { style ->
        val layerCfg = settings.layerFor(style)
        val isOn = style in activeSet && layerCfg.enabled
        val targetAlpha = if (isOn) {
            val baseOpacity = layerCfg.opacity.coerceIn(0.10f, 1.0f)
            if (transparentOverlay) (baseOpacity * settings.overlayOpacity).coerceIn(0.05f, 1.0f) else baseOpacity
        } else {
            0f
        }
        val alpha by animateFloatAsState(
            targetValue = targetAlpha,
            animationSpec = tween(durationMillis = 560),
            label = "layerAlpha_${style.name}"
        )
        alpha
    }

    // Record real FFT history frames for Spectrum Waterfall without fake data
    LaunchedEffect(spectrum) {
        if (spectrum.overallEnergy > 0.004f || scratch.waterfallHistory.isEmpty()) {
            val snapshot = FloatArray(32) { idx ->
                val bandIdx = ((idx / 31f) * (spectrum.bands.size - 1)).toInt()
                    .coerceIn(0, spectrum.bands.lastIndex.coerceAtLeast(0))
                spectrum.bands.getOrElse(bandIdx) { 0f }
            }
            scratch.waterfallHistory.addFirst(snapshot)
            while (scratch.waterfallHistory.size > 12) {
                scratch.waterfallHistory.removeLast()
            }
        }
    }

    // Continuous 60fps audio-driven simulation loop (strictly driven by real audio energy)
    LaunchedEffect(settings.animationSpeed, settings.particleDensity, settings.particleSizeScale, settings.smoothing, settings.barCount) {
        lastFrameNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastFrameNanos == 0L) 0.016f else ((nanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastFrameNanos = nanos

                val speed = settings.animationSpeed.coerceIn(0.25f, 2.5f)
                val energyDrive = spectrum.overallEnergy
                if (energyDrive > 0.004f) {
                    basePhase += dt * speed * (1.15f + energyDrive * 3.85f)
                }

                // Peak hold decay
                val count = settings.barCount.coerceIn(16, 96)
                for (i in 0 until count) {
                    val bandVal = spectrum.bands.getOrElse(i) { 0f }
                    if (bandVal >= peakHold[i]) {
                        peakHold[i] = bandVal
                    } else {
                        peakHold[i] = max(0f, peakHold[i] - dt * (0.45f + (1f - settings.smoothing) * 0.65f))
                    }
                }

                // Real beat-driven particle emission
                val maxParticles = (70 * settings.particleDensity).toInt().coerceIn(12, 130)
                if (spectrum.beatPulse > 0.12f || spectrum.overallEnergy > 0.18f) {
                    val spawnCount = ((spectrum.beatPulse * 5f + spectrum.overallEnergy * 2.2f) * settings.particleDensity)
                        .toInt().coerceIn(0, 5)
                    for (s in 0 until spawnCount) {
                        if (particles.size < maxParticles) {
                            val angle = ((basePhase * 3.7f + s * 1.13f) % (2f * PI.toFloat()))
                            val vel = (0.14f + spectrum.bassEnergy * 0.45f + spectrum.trebleEnergy * 0.28f) * speed
                            particles.add(
                                ParticleNode(
                                    xNorm = 0.5f + cos(angle) * 0.04f,
                                    yNorm = 0.5f + sin(angle) * 0.04f,
                                    vx = cos(angle) * vel,
                                    vy = sin(angle) * vel,
                                    radius = (2.5f + spectrum.bassEnergy * 5.2f) * settings.particleSizeScale.coerceIn(0.4f, 2.2f),
                                    life = 1f,
                                    colorMix = (s / 5f + spectrum.trebleEnergy).coerceIn(0f, 1f)
                                )
                            )
                        }
                    }
                }

                val pIter = particles.iterator()
                while (pIter.hasNext()) {
                    val p = pIter.next()
                    p.xNorm += p.vx * dt
                    p.yNorm += p.vy * dt
                    p.life -= dt * (0.55f + (1f - spectrum.overallEnergy) * 0.5f)
                    if (p.life <= 0f || p.xNorm !in -0.1f..1.1f || p.yNorm !in -0.1f..1.1f) {
                        pIter.remove()
                    }
                }

                // Bass shockwave rings for Radial Explosion
                if (spectrum.beatPulse > 0.18f && rings.size < 8) {
                    rings.add(
                        ShockwaveRing(
                            radiusNorm = 0.06f,
                            alpha = (0.52f + spectrum.beatPulse * 0.48f).coerceIn(0f, 1f),
                            strokeScale = 1f + spectrum.bassEnergy
                        )
                    )
                }
                val rIter = rings.iterator()
                while (rIter.hasNext()) {
                    val r = rIter.next()
                    r.radiusNorm += dt * speed * (0.36f + spectrum.bassEnergy * 0.65f)
                    r.alpha -= dt * 0.72f
                    if (r.alpha <= 0f || r.radiusNorm > 0.95f) {
                        rIter.remove()
                    }
                }
            }
        }
    }

    val activeLayerCount = animatedAlphas.values.count { it > 0.01f }.coerceAtLeast(1)

    Canvas(modifier = modifier.fillMaxSize()) {
        if (!transparentOverlay) {
            drawBackgroundEffect(
                effect = settings.backgroundEffect,
                spectrum = spectrum,
                c1 = globalColors.first,
                c2 = globalColors.second,
                c3 = globalColors.third,
                glow = settings.glowIntensity,
                isMiniMode = isMiniMode
            )
        }

        val globalScale = if (transparentOverlay) settings.overlayScale.coerceIn(0.55f, 1.50f) else 1f
        val globalDx = if (transparentOverlay) settings.overlayOffsetX * size.width else 0f
        val globalDy = if (transparentOverlay) settings.overlayOffsetY * size.height else 0f

        VisualizerStyle.entries.forEach { style ->
            val layerAlpha = animatedAlphas[style] ?: 0f
            if (layerAlpha > 0.01f) {
                val layer = settings.layerFor(style)
                val (c1, c2, c3) = layer.resolvedLayerColors(globalColors)
                val effPhase = computeDirectedPhase(
                    basePhase = basePhase * layer.speedScale.coerceIn(0.3f, 2.5f),
                    direction = layer.resolvedDirection(settings.animationDirection)
                )
                val layerScale = (globalScale * layer.scale).coerceIn(0.4f, 1.8f)
                val tx = globalDx + layer.offsetX * size.width
                val ty = globalDy + layer.offsetY * size.height

                withTransform({
                    translate(left = tx, top = ty)
                    scale(scaleX = layerScale, scaleY = layerScale, pivot = center)
                }) {
                    drawSingleEffect(
                        style = style,
                        spectrum = spectrum,
                        settings = settings,
                        layer = layer,
                        alpha = layerAlpha,
                        phase = effPhase,
                        peakHold = peakHold,
                        particles = particles,
                        rings = rings,
                        scratch = scratch,
                        c1 = c1,
                        c2 = c2,
                        c3 = c3,
                        isMiniMode = isMiniMode,
                        multiLayerBudget = activeLayerCount > 3
                    )
                }
            }
        }
    }
}

private fun computeDirectedPhase(basePhase: Float, direction: AnimationDirection): Float {
    return when (direction) {
        AnimationDirection.FORWARD -> basePhase
        AnimationDirection.REVERSE -> -basePhase
        AnimationDirection.MIRROR -> sin(basePhase * 0.65f) * 3.14159f
    }
}

private fun DrawScope.drawSingleEffect(
    style: VisualizerStyle,
    spectrum: AudioSpectrumFrame,
    settings: VisualizerSettings,
    layer: EffectLayerConfig,
    alpha: Float,
    phase: Float,
    peakHold: FloatArray,
    particles: List<ParticleNode>,
    rings: List<ShockwaveRing>,
    scratch: ReusableVisualizerScratch,
    c1: Color,
    c2: Color,
    c3: Color,
    isMiniMode: Boolean,
    multiLayerBudget: Boolean
) {
    val intensity = (settings.visualIntensity * layer.intensity).coerceIn(0.25f, 2.5f)
    val heightScale = (settings.barHeightScale * layer.heightScale * intensity).coerceIn(0.35f, 2.6f)
    val barCountBase = (settings.barCount * layer.barCountScale).toInt().let {
        if (multiLayerBudget) it.coerceIn(16, 48) else it.coerceIn(16, 96)
    }
    val barWidthScale = (settings.barWidthScale * layer.barWidthScale).coerceIn(0.35f, 2.0f)
    val barSpacingScale = (settings.barSpacingScale * layer.barSpacingScale).coerceIn(0.15f, 2.0f)
    val glow = (settings.glowIntensity * layer.glowScale).coerceIn(0.05f, 2.0f)
    val bloom = (settings.bloomIntensity * layer.bloomIntensity).coerceIn(0f, 1.5f)
    val reflections = settings.reflectionsEnabled && layer.reflectionsEnabled && !isMiniMode
    val depth3d = (settings.depth3d * layer.depth3d).coerceIn(0.1f, 1.8f)

    when (style) {
        VisualizerStyle.LIQUID_RIVER -> drawLiquidRiver(
            spectrum, heightScale, phase, alpha, glow, bloom, reflections, depth3d, scratch, c1, c2, c3
        )
        VisualizerStyle.NEON_AURORA -> drawNeonAurora(
            spectrum, barCountBase, heightScale, barWidthScale, phase, alpha, glow, bloom, reflections, scratch, c1, c2, c3
        )
        VisualizerStyle.PARTICLE_FLOW -> drawParticleFlow(
            spectrum, particles, layer.particleSizeScale, alpha, glow, bloom, intensity, c1, c2, c3
        )
        VisualizerStyle.COSMIC_RING -> drawCosmicRing(
            spectrum, barCountBase, heightScale, barWidthScale, phase, alpha, glow, bloom, isMiniMode, c1, c2, c3
        )
        VisualizerStyle.NEON_SNAKE -> drawNeonSnake(
            spectrum, barCountBase, heightScale, barWidthScale, phase, alpha, glow, bloom, reflections, scratch, c1, c2, c3
        )
        VisualizerStyle.MIRROR_SPECTRUM_3D -> draw3DMirrorSpectrum(
            spectrum, barCountBase, heightScale, barWidthScale, barSpacingScale, alpha, glow, bloom, depth3d, reflections, scratch, c1, c2, c3
        )
        VisualizerStyle.LIQUID_MORPH -> drawLiquidMorph(
            spectrum, heightScale, phase, alpha, glow, bloom, depth3d, scratch, c1, c2, c3
        )
        VisualizerStyle.OSCILLOSCOPE_WAVE -> drawOscilloscopeWave(
            spectrum, heightScale, barWidthScale, phase, alpha, glow, bloom, reflections, scratch, c1, c2, c3
        )
        VisualizerStyle.RADIAL_EXPLOSION -> drawRadialExplosion(
            spectrum, rings, barCountBase, heightScale, barWidthScale, phase, alpha, glow, bloom, c1, c2, c3
        )
        VisualizerStyle.SPECTRUM_WATERFALL -> drawSpectrumWaterfall(
            spectrum, scratch, heightScale, phase, alpha, glow, depth3d, c1, c2, c3
        )
        VisualizerStyle.NEON_TUNNEL -> drawNeonTunnel(
            spectrum, phase, alpha, glow, bloom, depth3d, intensity, scratch, c1, c2, c3
        )
        VisualizerStyle.ELECTRIC_FLAME -> drawElectricFlame(
            spectrum, peakHold, barCountBase, heightScale, barWidthScale, barSpacingScale, phase, alpha, glow, bloom, reflections, scratch, c1, c2, c3
        )
    }
}

private fun DrawScope.drawBackgroundEffect(
    effect: VisualizerBackgroundEffect,
    spectrum: AudioSpectrumFrame,
    c1: Color,
    c2: Color,
    c3: Color,
    glow: Float,
    isMiniMode: Boolean
) {
    val bass = spectrum.bassEnergy
    val treble = spectrum.trebleEnergy
    when (effect) {
        VisualizerBackgroundEffect.CYBER_GRID -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF050712), Color(0xFF0A1026), Color(0xFF070A18))
                )
            )
            if (!isMiniMode) {
                val horizonY = size.height * 0.62f
                val gridAlpha = (0.08f + bass * 0.14f) * glow.coerceIn(0.2f, 1.3f)
                val gridColor = c1.copy(alpha = gridAlpha.coerceIn(0f, 0.35f))
                val cols = 10
                for (i in 0..cols) {
                    val t = i.toFloat() / cols
                    val topX = size.width * (0.25f + t * 0.5f)
                    val bottomX = size.width * (t * 1.4f - 0.2f)
                    drawLine(gridColor, Offset(topX, horizonY), Offset(bottomX, size.height), strokeWidth = 1f)
                }
                for (r in 1..6) {
                    val p = (r / 6f) * (r / 6f)
                    val y = horizonY + (size.height - horizonY) * p
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c2.copy(alpha = (0.14f + bass * 0.22f) * glow.coerceAtMost(1f)), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.maxDimension * (0.42f + bass * 0.12f)
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.5f, size.height * 0.45f)
            )
        }
        VisualizerBackgroundEffect.DEEP_NEBULA -> {
            drawRect(Color(0xFF050610))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c1.copy(alpha = (0.18f + bass * 0.24f).coerceAtMost(0.55f)), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.3f),
                    radius = size.maxDimension * 0.5f
                ),
                radius = size.maxDimension * 0.5f,
                center = Offset(size.width * 0.22f, size.height * 0.3f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c3.copy(alpha = (0.15f + treble * 0.25f).coerceAtMost(0.5f)), Color.Transparent),
                    center = Offset(size.width * 0.8f, size.height * 0.72f),
                    radius = size.maxDimension * 0.55f
                ),
                radius = size.maxDimension * 0.55f,
                center = Offset(size.width * 0.8f, size.height * 0.72f)
            )
        }
        VisualizerBackgroundEffect.PULSE_HALO -> {
            drawRect(Color(0xFF04060E))
            val r = size.minDimension * (0.28f + bass * 0.28f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(c1.copy(alpha = (0.12f + bass * 0.35f).coerceAtMost(0.6f)), c2.copy(alpha = 0.08f), Color.Transparent),
                    center = center,
                    radius = r.coerceAtLeast(10f)
                ),
                radius = r.coerceAtLeast(10f),
                center = center
            )
        }
        VisualizerBackgroundEffect.MINIMAL_VOID -> {
            drawRect(Color(0xFF03050C))
        }
    }
}

// 1. Liquid River
private fun DrawScope.drawLiquidRiver(
    spectrum: AudioSpectrumFrame,
    heightScale: Float,
    phase: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    reflections: Boolean,
    depth3d: Float,
    scratch: ReusableVisualizerScratch,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val bands = spectrum.bands
    val layers = listOf(
        Triple(c1, 0.52f, spectrum.bassEnergy),
        Triple(c2, 0.64f, spectrum.midEnergy),
        Triple(c3, 0.76f, spectrum.trebleEnergy)
    )
    val steps = 38
    layers.forEachIndexed { idx, (color, baseFrac, bandEnergy) ->
        val fill = scratch.fillPath.apply { reset() }
        val rim = scratch.pathA.apply { reset() }
        val baseY = size.height * (baseFrac + idx * 0.03f * (depth3d - 0.8f))
        val amp = size.height * (0.04f + bandEnergy * 0.24f) * heightScale
        fill.moveTo(0f, size.height)
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * size.width
            val bIdx = (t * (bands.size - 1)).toInt().coerceIn(0, bands.lastIndex.coerceAtLeast(0))
            val local = bands.getOrElse(bIdx) { 0f }
            val tide = sin(t * 5.2f + phase * (1.0f + idx * 0.32f) + idx * 1.1f) * 0.5f + 0.5f
            val y = (baseY - tide * amp * (0.35f + local * 0.95f)).coerceIn(8f, (size.height - 4f).coerceAtLeast(8f))
            fill.lineTo(x, y)
            if (i == 0) rim.moveTo(x, y) else rim.lineTo(x, y)
        }
        fill.lineTo(size.width, size.height)
        fill.close()

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.42f * alpha), color.copy(alpha = 0.06f * alpha)),
                startY = (baseY - amp).coerceAtLeast(0f),
                endY = size.height
            )
        )
        if (bloom > 0.05f && glow > 0.05f) {
            drawPath(
                path = rim,
                color = color.copy(alpha = (0.28f * bloom * glow * alpha).coerceIn(0f, 0.65f)),
                style = Stroke(width = 10f * glow.coerceIn(0.5f, 1.6f), cap = StrokeCap.Round)
            )
        }
        drawPath(
            path = rim,
            color = lerp(color, Color.White, 0.42f).copy(alpha = 0.88f * alpha),
            style = Stroke(width = 2.6f, cap = StrokeCap.Round)
        )
        if (reflections && idx == 0) {
            drawLine(
                brush = Brush.horizontalGradient(listOf(c1.copy(alpha = 0.25f * alpha), c3.copy(alpha = 0.25f * alpha))),
                start = Offset(0f, size.height * 0.94f),
                end = Offset(size.width, size.height * 0.94f),
                strokeWidth = 2f
            )
        }
    }
}

// 2. Neon Aurora
private fun DrawScope.drawNeonAurora(
    spectrum: AudioSpectrumFrame,
    count: Int,
    heightScale: Float,
    widthScale: Float,
    phase: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    reflections: Boolean,
    scratch: ReusableVisualizerScratch,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val bands = spectrum.bands
    val auroraTop = scratch.pathA.apply { reset() }
    val auroraArea = scratch.fillPath.apply { reset() }
    val horizonY = size.height * 0.82f
    val maxH = size.height * 0.68f * heightScale

    auroraArea.moveTo(0f, horizonY)
    for (i in 0 until count) {
        val t = i.toFloat() / (count - 1).coerceAtLeast(1)
        val x = t * size.width
        val bIdx = (t * (bands.size - 1)).toInt().coerceIn(0, bands.lastIndex.coerceAtLeast(0))
        val energy = bands.getOrElse(bIdx) { 0f }
        val shimmer = (sin(t * 7f + phase * 1.4f) * 0.5f + 0.5f) * 0.18f * spectrum.overallEnergy
        val h = ((energy * 0.85f + shimmer) * maxH).coerceAtLeast(size.height * 0.04f)
        val y = (horizonY - h).coerceAtLeast(8f)
        auroraArea.lineTo(x, y)
        if (i == 0) auroraTop.moveTo(x, y) else auroraTop.lineTo(x, y)

        if (i % 2 == 0 && energy > 0.06f) {
            val rayCol = if (t < 0.5f) lerp(c1, c2, t * 2f) else lerp(c2, c3, (t - 0.5f) * 2f)
            drawLine(
                brush = Brush.verticalGradient(listOf(rayCol.copy(alpha = 0.05f * alpha), rayCol.copy(alpha = 0.34f * alpha * glow.coerceAtMost(1.3f)), Color.Transparent), startY = y, endY = horizonY),
                start = Offset(x, y),
                end = Offset(x, horizonY),
                strokeWidth = (size.width / count) * widthScale * 1.4f,
                cap = StrokeCap.Round
            )
        }
    }
    auroraArea.lineTo(size.width, horizonY)
    auroraArea.close()

    drawPath(
        path = auroraArea,
        brush = Brush.horizontalGradient(
            listOf(c1.copy(alpha = 0.38f * alpha), c2.copy(alpha = 0.42f * alpha), c3.copy(alpha = 0.38f * alpha))
        )
    )
    if (bloom > 0.05f) {
        drawPath(
            path = auroraTop,
            brush = Brush.horizontalGradient(listOf(c1.copy(alpha = 0.30f * bloom * alpha), c3.copy(alpha = 0.30f * bloom * alpha))),
            style = Stroke(width = 11f * widthScale, cap = StrokeCap.Round)
        )
    }
    drawPath(
        path = auroraTop,
        brush = Brush.horizontalGradient(listOf(c1.copy(alpha = alpha), Color.White.copy(alpha = 0.9f * alpha), c3.copy(alpha = alpha))),
        style = Stroke(width = 3.2f * widthScale, cap = StrokeCap.Round)
    )
    if (reflections) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(c2.copy(alpha = 0.16f * alpha), Color.Transparent),
                startY = horizonY,
                endY = size.height
            ),
            topLeft = Offset(0f, horizonY),
            size = Size(size.width, size.height - horizonY)
        )
    }
}

// 3. Particle Flow
private fun DrawScope.drawParticleFlow(
    spectrum: AudioSpectrumFrame,
    particles: List<ParticleNode>,
    particleSizeScale: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    intensity: Float,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val coreRadius = size.minDimension * (0.06f + spectrum.bassEnergy * 0.14f * intensity)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.55f * alpha), c1.copy(alpha = 0.38f * alpha), Color.Transparent),
            center = center,
            radius = coreRadius.coerceAtLeast(10f)
        ),
        radius = coreRadius.coerceAtLeast(10f),
        center = center
    )

    val sizeMul = particleSizeScale.coerceIn(0.4f, 2.2f)
    particles.forEach { p ->
        val px = p.xNorm * size.width
        val py = p.yNorm * size.height
        val color = if (p.colorMix < 0.5f) lerp(c1, c2, p.colorMix * 2f) else lerp(c2, c3, (p.colorMix - 0.5f) * 2f)
        val r = p.radius * sizeMul * (0.6f + spectrum.overallEnergy * 0.8f)
        if (glow > 0.1f && bloom > 0.05f) {
            drawCircle(
                color = color.copy(alpha = (p.life * 0.32f * glow * bloom * alpha).coerceIn(0f, 0.65f)),
                radius = r * 2.5f,
                center = Offset(px, py)
            )
        }
        drawCircle(
            color = color.copy(alpha = (p.life * alpha).coerceIn(0f, 1f)),
            radius = r,
            center = Offset(px, py)
        )
    }
}

// 4. Cosmic Ring
private fun DrawScope.drawCosmicRing(
    spectrum: AudioSpectrumFrame,
    count: Int,
    heightScale: Float,
    widthScale: Float,
    phase: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    isMiniMode: Boolean,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val ringCount = count.coerceIn(20, 84)
    val baseRadius = size.minDimension * (if (isMiniMode) 0.23f else 0.29f) + spectrum.bassEnergy * 18f
    val maxSpike = size.minDimension * 0.22f * heightScale
    val strokeW = ((2f * PI.toFloat() * baseRadius / ringCount) * 0.55f * widthScale).coerceIn(2f, 12f)

    if (bloom > 0.05f) {
        drawCircle(
            brush = Brush.sweepGradient(listOf(c1.copy(alpha = 0.26f * bloom * alpha), c2.copy(alpha = 0.26f * bloom * alpha), c3.copy(alpha = 0.26f * bloom * alpha), c1.copy(alpha = 0.26f * bloom * alpha))),
            radius = baseRadius,
            center = center,
            style = Stroke(width = 10f + spectrum.bassEnergy * 8f)
        )
    }
    drawCircle(
        brush = Brush.sweepGradient(listOf(c1.copy(alpha = alpha), c2.copy(alpha = alpha), c3.copy(alpha = alpha), c1.copy(alpha = alpha))),
        radius = baseRadius,
        center = center,
        style = Stroke(width = 3f + spectrum.bassEnergy * 5f)
    )

    for (i in 0 until ringCount) {
        val sym = if (i < ringCount / 2) i else ringCount - 1 - i
        val band = spectrum.bands.getOrElse((sym * 2).coerceIn(0, spectrum.bands.lastIndex.coerceAtLeast(0))) { 0f }
        val angle = (i.toFloat() / ringCount) * 2f * PI.toFloat() - (PI.toFloat() / 2f) + phase * 0.20f
        val len = size.minDimension * 0.03f + band * maxSpike
        val cosA = cos(angle)
        val sinA = sin(angle)
        val start = Offset(center.x + cosA * (baseRadius + 4f), center.y + sinA * (baseRadius + 4f))
        val end = Offset(center.x + cosA * (baseRadius + 4f + len), center.y + sinA * (baseRadius + 4f + len))

        val t = i.toFloat() / ringCount
        val color = (if (t < 0.5f) lerp(c1, c2, t * 2f) else lerp(c2, c3, (t - 0.5f) * 2f)).copy(alpha = alpha)

        if (glow > 0.1f && band > 0.05f) {
            drawLine(color.copy(alpha = (0.28f * glow * alpha).coerceAtMost(0.6f)), start, end, strokeWidth = strokeW + 5f, cap = StrokeCap.Round)
        }
        drawLine(color, start, end, strokeWidth = strokeW, cap = StrokeCap.Round)
    }
}

// 5. Neon Snake
private fun DrawScope.drawNeonSnake(
    spectrum: AudioSpectrumFrame,
    count: Int,
    heightScale: Float,
    widthScale: Float,
    phase: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    reflections: Boolean,
    scratch: ReusableVisualizerScratch,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val bands = spectrum.bands
    val midY = size.height * 0.50f
    val ampScale = size.height * 0.36f * heightScale
    val layers = listOf(Triple(c1, 0f, 1.0f), Triple(c2, 1.4f, 0.76f), Triple(c3, 2.8f, 0.56f))
    val steps = max(28, count)

    layers.forEachIndexed { idx, (color, offsetPhase, weight) ->
        val path = scratch.pathA.apply { reset() }
        var lastX = 0f
        var lastY = midY
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * size.width
            val bandIdx = (t * (bands.size - 1)).toInt().coerceIn(0, bands.lastIndex.coerceAtLeast(0))
            val energy = bands.getOrElse(bandIdx) { 0f }
            val wave = sin(t * 9.5f + phase * (1.2f + idx * 0.3f) + offsetPhase)
            val y = (midY + wave * (size.height * 0.045f + energy * ampScale * weight)).coerceIn(8f, (size.height - 8f).coerceAtLeast(8f))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            lastX = x
            lastY = y
        }
        if (glow > 0.05f && bloom > 0.05f) {
            drawPath(
                path = path,
                color = color.copy(alpha = (0.28f * glow * bloom * alpha).coerceAtMost(0.60f)),
                style = Stroke(width = 11f * widthScale, cap = StrokeCap.Round)
            )
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.92f * alpha),
            style = Stroke(width = 3.4f * widthScale, cap = StrokeCap.Round)
        )
        if (spectrum.overallEnergy > 0.02f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.85f * alpha),
                radius = (3.5f + spectrum.beatPulse * 4f) * widthScale,
                center = Offset(lastX, lastY)
            )
        }
        if (reflections && idx == 0) {
            drawPath(
                path = path,
                color = color.copy(alpha = 0.16f * alpha),
                style = Stroke(width = 2.0f * widthScale, cap = StrokeCap.Round)
            )
        }
    }
}

// 6. 3D Mirror Spectrum
private fun DrawScope.draw3DMirrorSpectrum(
    spectrum: AudioSpectrumFrame,
    count: Int,
    heightScale: Float,
    widthScale: Float,
    spacingScale: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    depth3d: Float,
    reflections: Boolean,
    scratch: ReusableVisualizerScratch,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val barCount = count.coerceIn(16, 64)
    val midY = size.height * 0.50f
    val slotW = size.width / barCount
    val gap = (slotW * 0.28f * spacingScale).coerceIn(1.5f, (slotW * 0.65f).coerceAtLeast(1.5f))
    val barW = ((slotW - gap) * widthScale).coerceIn(3f, (slotW * 0.88f).coerceAtLeast(3f))
    val depth = (barW * 0.40f * depth3d).coerceIn(2f, 16f)
    val maxHalf = midY * 0.82f * heightScale

    drawLine(
        brush = Brush.horizontalGradient(listOf(c1.copy(alpha = 0.35f * alpha), c2.copy(alpha = 0.7f * alpha), c3.copy(alpha = 0.35f * alpha))),
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 1.4f
    )

    val topFace = scratch.pathA
    val sideFace = scratch.pathB
    for (i in 0 until barCount) {
        val sym = if (i < barCount / 2) (barCount / 2 - 1 - i) * 2 else (i - barCount / 2) * 2
        val raw = spectrum.bands.getOrElse(sym.coerceIn(0, spectrum.bands.lastIndex.coerceAtLeast(0))) { 0f }
        val h = (raw * maxHalf).coerceAtLeast(size.height * 0.032f)
        val x = i * slotW + (slotW - barW - depth) * 0.5f
        val top = (midY - h).coerceAtLeast(10f)
        val bottom = (midY + h).coerceAtMost(size.height - 8f)
        val t = i.toFloat() / (barCount - 1).coerceAtLeast(1)
        val baseColor = if (t < 0.5f) lerp(c1, c2, t * 2f) else lerp(c2, c3, (t - 0.5f) * 2f)

        if (bloom > 0.05f && raw > 0.04f) {
            drawRoundRect(
                color = baseColor.copy(alpha = (0.20f * glow * bloom * alpha).coerceAtMost(0.55f)),
                topLeft = Offset(x - 2f, top - 2f),
                size = Size(barW + 4f, bottom - top + 4f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // Front extruded mirror bar
        drawRect(
            brush = Brush.verticalGradient(
                listOf(baseColor.copy(alpha = alpha), Color.White.copy(alpha = 0.72f * alpha), baseColor.copy(alpha = (if (reflections) 0.75f else 0.45f) * alpha)),
                startY = top,
                endY = bottom
            ),
            topLeft = Offset(x, top),
            size = Size(barW, bottom - top)
        )
        // Isometric top cap
        topFace.reset()
        topFace.moveTo(x, top)
        topFace.lineTo(x + depth, top - depth * 0.65f)
        topFace.lineTo(x + barW + depth, top - depth * 0.65f)
        topFace.lineTo(x + barW, top)
        topFace.close()
        drawPath(topFace, color = lerp(baseColor, Color.White, 0.52f).copy(alpha = alpha))

        // Isometric side face
        sideFace.reset()
        sideFace.moveTo(x + barW, top)
        sideFace.lineTo(x + barW + depth, top - depth * 0.65f)
        sideFace.lineTo(x + barW + depth, bottom - depth * 0.65f)
        sideFace.lineTo(x + barW, bottom)
        sideFace.close()
        drawPath(sideFace, color = baseColor.copy(alpha = 0.48f * alpha))
    }
}

// 7. Liquid Morph
private fun DrawScope.drawLiquidMorph(
    spectrum: AudioSpectrumFrame,
    heightScale: Float,
    phase: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    depth3d: Float,
    scratch: ReusableVisualizerScratch,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val points = 48
    val outer = scratch.pathA.apply { reset() }
    val inner = scratch.pathB.apply { reset() }
    val baseR = size.minDimension * (0.20f + spectrum.bassEnergy * 0.08f)
    val morphSpan = size.minDimension * 0.14f * heightScale

    for (i in 0 until points) {
        val angle = (i.toFloat() / points) * 2f * PI.toFloat()
        val sym = if (i < points / 2) i else points - i
        val band = spectrum.bands.getOrElse((sym * 2).coerceIn(0, spectrum.bands.lastIndex.coerceAtLeast(0))) { 0f }
        val lobe = sin(angle * 3f + phase) * (0.04f + spectrum.midEnergy * 0.08f) * size.minDimension
        val r = (baseR + band * morphSpan + lobe).coerceAtLeast(16f)
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) outer.moveTo(x, y) else outer.lineTo(x, y)

        val rInner = r * (0.64f + 0.12f * depth3d)
        val ix = center.x + cos(angle - phase * 0.25f) * rInner
        val iy = center.y + sin(angle - phase * 0.25f) * rInner
        if (i == 0) inner.moveTo(ix, iy) else inner.lineTo(ix, iy)
    }
    outer.close()
    inner.close()

    drawPath(
        path = outer,
        brush = Brush.radialGradient(
            listOf(c2.copy(alpha = 0.42f * alpha), c1.copy(alpha = 0.22f * alpha), c3.copy(alpha = 0.08f * alpha)),
            center = center,
            radius = (baseR + morphSpan).coerceAtLeast(24f)
        )
    )
    if (bloom > 0.05f) {
        drawPath(
            path = outer,
            brush = Brush.sweepGradient(listOf(c1.copy(alpha = 0.35f * glow * bloom * alpha), c2.copy(alpha = 0.35f * glow * bloom * alpha), c3.copy(alpha = 0.35f * glow * bloom * alpha), c1.copy(alpha = 0.35f * glow * bloom * alpha))),
            style = Stroke(width = 10f)
        )
    }
    drawPath(
        path = outer,
        brush = Brush.sweepGradient(listOf(c1.copy(alpha = alpha), c2.copy(alpha = alpha), c3.copy(alpha = alpha), c1.copy(alpha = alpha))),
        style = Stroke(width = 3.2f)
    )
    drawPath(
        path = inner,
        color = Color.White.copy(alpha = 0.35f * alpha),
        style = Stroke(width = 1.8f)
    )
}

// 8. Oscilloscope Wave
private fun DrawScope.drawOscilloscopeWave(
    spectrum: AudioSpectrumFrame,
    heightScale: Float,
    widthScale: Float,
    phase: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    reflections: Boolean,
    scratch: ReusableVisualizerScratch,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val wf = spectrum.waveform
    val midY = size.height * 0.50f
    val amp = size.height * 0.38f * heightScale
    val path1 = scratch.pathA.apply { reset() }
    val path2 = scratch.pathB.apply { reset() }

    for (i in wf.indices) {
        val t = i.toFloat() / (wf.size - 1).coerceAtLeast(1)
        val x = t * size.width
        val sample = wf[i]
        val bandIdx = (t * (spectrum.bands.size - 1)).toInt().coerceIn(0, spectrum.bands.lastIndex.coerceAtLeast(0))
        val band = spectrum.bands.getOrElse(bandIdx) { 0f }
        val maxY = (size.height - 6f).coerceAtLeast(6f)
        val y1 = (midY + sample * amp + sin(t * 8f + phase) * (band * 24f)).coerceIn(6f, maxY)
        val y2 = (midY - sample * amp * 0.68f - cos(t * 6f + phase) * (band * 18f)).coerceIn(6f, maxY)
        if (i == 0) {
            path1.moveTo(x, y1)
            path2.moveTo(x, y2)
        } else {
            path1.lineTo(x, y1)
            path2.lineTo(x, y2)
        }
    }
    if (bloom > 0.05f && glow > 0.05f) {
        drawPath(
            path = path1,
            color = c1.copy(alpha = (0.30f * glow * bloom * alpha).coerceAtMost(0.62f)),
            style = Stroke(width = 10f * widthScale, cap = StrokeCap.Round)
        )
    }
    if (reflections) {
        drawPath(path2, color = c3.copy(alpha = 0.65f * alpha), style = Stroke(width = 2.6f * widthScale, cap = StrokeCap.Round))
    }
    drawPath(
        path1,
        brush = Brush.horizontalGradient(listOf(c1.copy(alpha = alpha), Color.White.copy(alpha = alpha), c2.copy(alpha = alpha))),
        style = Stroke(width = 3.6f * widthScale, cap = StrokeCap.Round)
    )
}

// 9. Radial Explosion
private fun DrawScope.drawRadialExplosion(
    spectrum: AudioSpectrumFrame,
    rings: List<ShockwaveRing>,
    count: Int,
    heightScale: Float,
    widthScale: Float,
    phase: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val minDim = size.minDimension
    val baseR = minDim * (0.14f + spectrum.bassEnergy * 0.22f * heightScale)
    drawCircle(
        brush = Brush.sweepGradient(listOf(c1.copy(alpha = alpha), c2.copy(alpha = alpha), c3.copy(alpha = alpha), c1.copy(alpha = alpha))),
        radius = baseR,
        center = center,
        style = Stroke(width = (3.5f + spectrum.bassEnergy * 5.5f) * widthScale)
    )
    val rays = count.coerceIn(16, 48)
    for (i in 0 until rays) {
        val band = spectrum.bands.getOrElse((i * 2).coerceIn(0, spectrum.bands.lastIndex.coerceAtLeast(0))) { 0f }
        if (band > 0.02f || spectrum.overallEnergy <= 0.004f) {
            val angle = (i.toFloat() / rays) * 2f * PI.toFloat() + phase * 0.12f
            val reach = minDim * (0.04f + band * 0.34f * heightScale)
            val cosA = cos(angle)
            val sinA = sin(angle)
            val start = Offset(center.x + cosA * (baseR * 0.65f), center.y + sinA * (baseR * 0.65f))
            val end = Offset(center.x + cosA * (baseR + reach), center.y + sinA * (baseR + reach))
            val col = lerp(c1, c3, i.toFloat() / rays).copy(alpha = (0.75f * alpha).coerceIn(0f, 1f))
            if (bloom > 0.05f && band > 0.10f) {
                drawLine(col.copy(alpha = 0.25f * glow * bloom * alpha), start, end, strokeWidth = 6f * widthScale, cap = StrokeCap.Round)
            }
            drawLine(col, start, end, strokeWidth = 2.4f * widthScale, cap = StrokeCap.Round)
        }
    }
    rings.forEach { ring ->
        drawCircle(
            color = lerp(c1, c3, ring.radiusNorm.coerceIn(0f, 1f)).copy(alpha = (ring.alpha * alpha).coerceIn(0f, 1f)),
            radius = minDim * ring.radiusNorm,
            center = center,
            style = Stroke(width = (3f * ring.strokeScale * widthScale).coerceIn(1.5f, 10f))
        )
    }
}

// 10. Spectrum Waterfall
private fun DrawScope.drawSpectrumWaterfall(
    spectrum: AudioSpectrumFrame,
    scratch: ReusableVisualizerScratch,
    heightScale: Float,
    phase: Float,
    alpha: Float,
    glow: Float,
    depth3d: Float,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val history = scratch.waterfallHistory
    if (history.isEmpty()) return
    val path = scratch.pathA
    val rowCount = history.size
    val horizonTop = size.height * 0.18f
    val spanY = size.height * 0.68f

    for (rIdx in rowCount - 1 downTo 0) {
        val row = history[rIdx]
        val depthT = rIdx.toFloat() / (rowCount - 1).coerceAtLeast(1)
        val yBase = horizonTop + spanY * (1f - depthT * 0.85f * depth3d.coerceIn(0.4f, 1.3f))
        val widthShrink = 1f - depthT * 0.24f * depth3d.coerceIn(0.3f, 1.2f)
        val xStart = (size.width * (1f - widthShrink)) * 0.5f
        val xSpan = size.width * widthShrink
        val rowAmp = size.height * 0.22f * heightScale * (1f - depthT * 0.4f)

        path.reset()
        for (i in row.indices) {
            val t = i.toFloat() / (row.size - 1).coerceAtLeast(1)
            val x = xStart + t * xSpan
            val y = (yBase - row[i] * rowAmp - sin(t * 4f + phase * 0.3f) * (spectrum.overallEnergy * 4f)).coerceAtLeast(6f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val rowColor = if (depthT < 0.5f) lerp(c1, c2, depthT * 2f) else lerp(c2, c3, (depthT - 0.5f) * 2f)
        val rowAlpha = ((1f - depthT * 0.72f) * alpha * (0.85f + glow * 0.15f)).coerceIn(0f, 1f)
        drawPath(
            path = path,
            color = rowColor.copy(alpha = rowAlpha),
            style = Stroke(width = (3.4f - depthT * 1.8f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        )
    }
}

// 11. Neon Tunnel
private fun DrawScope.drawNeonTunnel(
    spectrum: AudioSpectrumFrame,
    phase: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    depth3d: Float,
    intensity: Float,
    scratch: ReusableVisualizerScratch,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val ringCount = 9
    val maxRx = size.width * 0.48f
    val maxRy = size.height * 0.44f
    val bassBoost = 1f + spectrum.bassEnergy * 0.25f * intensity
    val path = scratch.pathA

    for (i in 0 until ringCount) {
        val rawZ = ((i.toFloat() / ringCount) + (phase * 0.18f)) % 1f
        val z = if (rawZ < 0f) rawZ + 1f else rawZ
        val p = z * z * depth3d.coerceIn(0.45f, 1.4f)
        val rx = (maxRx * p * bassBoost).coerceAtLeast(8f)
        val ry = (maxRy * p * bassBoost).coerceAtLeast(8f)
        val sides = 6
        val rot = z * 0.45f + phase * 0.08f
        path.reset()
        for (s in 0 until sides) {
            val a = rot + (s.toFloat() / sides) * 2f * PI.toFloat()
            val x = center.x + cos(a) * rx
            val y = center.y + sin(a) * ry
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        val col = if (z < 0.5f) lerp(c1, c2, z * 2f) else lerp(c2, c3, (z - 0.5f) * 2f)
        val ringAlpha = (z * 0.90f * alpha).coerceIn(0f, 1f)
        if (bloom > 0.05f) {
            drawPath(
                path = path,
                color = col.copy(alpha = (ringAlpha * 0.28f * glow * bloom).coerceAtMost(0.55f)),
                style = Stroke(width = (3f + z * 8f))
            )
        }
        drawPath(
            path = path,
            color = col.copy(alpha = ringAlpha),
            style = Stroke(width = (1.5f + z * 3.5f))
        )
    }
}

// 12. Electric Flame
private fun DrawScope.drawElectricFlame(
    spectrum: AudioSpectrumFrame,
    peakHold: FloatArray,
    count: Int,
    heightScale: Float,
    widthScale: Float,
    spacingScale: Float,
    phase: Float,
    alpha: Float,
    glow: Float,
    bloom: Float,
    reflections: Boolean,
    scratch: ReusableVisualizerScratch,
    c1: Color,
    c2: Color,
    c3: Color
) {
    val flameCount = count.coerceIn(16, 64)
    val bands = spectrum.bands
    val slotW = size.width / flameCount
    val baseY = size.height * 0.88f
    val maxH = baseY * 0.84f * heightScale
    val tongue = scratch.pathA

    for (i in 0 until flameCount) {
        val sym = if (i < flameCount / 2) (flameCount / 2 - 1 - i) * 2 else (i - flameCount / 2) * 2
        val raw = bands.getOrElse(sym.coerceIn(0, bands.lastIndex.coerceAtLeast(0))) { 0f }
        val flicker = if (spectrum.overallEnergy > 0.005f) {
            1f + sin(phase * 3.5f + i * 0.9f) * (0.08f + spectrum.trebleEnergy * 0.14f)
        } else 1f
        val h = (raw * maxH * flicker).coerceAtLeast(size.height * 0.045f)
        val cx = i * slotW + slotW * 0.5f
        val halfBase = (slotW * 0.44f * widthScale / spacingScale.coerceIn(0.6f, 1.5f)).coerceIn(3f, (slotW * 0.72f).coerceAtLeast(3f))
        val tipSway = sin(phase * 2.6f + i * 1.3f) * halfBase * 0.7f * spectrum.trebleEnergy
        val tipY = (baseY - h).coerceAtLeast(6f)

        val t = i.toFloat() / (flameCount - 1).coerceAtLeast(1)
        val flameColor = if (t < 0.5f) lerp(c1, c3, t * 2f) else lerp(c3, c2, (t - 0.5f) * 2f)

        tongue.reset()
        tongue.moveTo(cx - halfBase, baseY)
        tongue.quadraticTo(cx - halfBase * 0.45f, baseY - h * 0.55f, cx + tipSway, tipY)
        tongue.quadraticTo(cx + halfBase * 0.45f, baseY - h * 0.55f, cx + halfBase, baseY)
        tongue.close()

        drawPath(
            path = tongue,
            brush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.88f * alpha), flameColor.copy(alpha = 0.82f * alpha), flameColor.copy(alpha = 0.16f * alpha)),
                startY = tipY,
                endY = baseY
            )
        )
        if (bloom > 0.05f && raw > 0.08f) {
            drawPath(
                path = tongue,
                color = flameColor.copy(alpha = (0.24f * glow * bloom * alpha).coerceAtMost(0.55f)),
                style = Stroke(width = 4.5f)
            )
        }

        // Ember spark on peak hold
        val peakVal = peakHold.getOrElse(sym.coerceIn(0, 95)) { 0f }
        if (peakVal > 0.12f) {
            val sparkY = (baseY - peakVal * maxH - 8f).coerceAtLeast(4f)
            drawCircle(
                color = Color.White.copy(alpha = 0.85f * alpha),
                radius = 2.2f * widthScale,
                center = Offset(cx + tipSway * 0.5f, sparkY)
            )
        }

        if (reflections) {
            val reflH = (h * 0.22f).coerceAtMost(size.height - baseY - 2f)
            if (reflH > 2f) {
                drawLine(
                    brush = Brush.verticalGradient(listOf(flameColor.copy(alpha = 0.22f * alpha), Color.Transparent), startY = baseY, endY = baseY + reflH),
                    start = Offset(cx, baseY),
                    end = Offset(cx, baseY + reflH),
                    strokeWidth = halfBase
                )
            }
        }
    }
}
