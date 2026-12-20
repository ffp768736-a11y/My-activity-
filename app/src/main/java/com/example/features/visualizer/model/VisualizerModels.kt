package com.example.features.visualizer.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.core.designsystem.parseHexColor
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
enum class VisualizerStyle(val displayName: String, val subtitle: String) {
    LIQUID_RIVER("Liquid River", "Flowing multi-band harmonic liquid currents"),
    NEON_AURORA("Neon Aurora", "Translucent aurora curtains & spectral shimmer"),
    PARTICLE_FLOW("Particle Flow", "Audio-propelled glowing particle streams"),
    COSMIC_RING("Cosmic Ring", "360° orbital frequency halo & solar flares"),
    NEON_SNAKE("Neon Snake", "Sinusoidal neon ribbon trails synced to beat"),
    MIRROR_SPECTRUM_3D("3D Mirror Spectrum", "Extruded isometric dual-axis spectrum bars"),
    LIQUID_MORPH("Liquid Morph", "Organic audio-reactive metaball wave contour"),
    OSCILLOSCOPE_WAVE("Oscilloscope Wave", "Precision real-time PCM waveform spline"),
    RADIAL_EXPLOSION("Radial Explosion", "Bass-triggered radial shockwaves & rays"),
    SPECTRUM_WATERFALL("Spectrum Waterfall", "Cascading temporal frequency depth ridges"),
    NEON_TUNNEL("Neon Tunnel", "Perspective cyberpunk geometric warp frames"),
    ELECTRIC_FLAME("Electric Flame", "High-energy plasma tongues & ember sparks")
}

@Serializable
enum class VisualizerPlaybackMode(val displayName: String) {
    SINGLE_EFFECT("Single Effect"),
    AUTOMATIC_SHUFFLE("Auto Shuffle"),
    ALL_TOGETHER("All Effects")
}

@Serializable
enum class VisualizerShufflePool(val displayName: String) {
    INDIVIDUAL("Individual"),
    COMBINATION("Combination"),
    MIXED("Mixed")
}

@Serializable
enum class VisualizerColorMode(val displayName: String) {
    PALETTE_GRADIENT("Palette Gradient"),
    SINGLE_COLOR("Single Color"),
    CUSTOM_GRADIENT("Custom Gradient")
}

@Serializable
enum class AnimationDirection(val displayName: String, val sign: Float) {
    FORWARD("Forward", 1f),
    REVERSE("Reverse", -1f),
    MIRROR("Ping-Pong", 0f)
}

@Serializable
@Immutable
data class EffectLayerConfig(
    val enabled: Boolean = true,
    val opacity: Float = 0.68f,
    val scale: Float = 1.0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val colorMode: VisualizerColorMode = VisualizerColorMode.PALETTE_GRADIENT,
    val primaryHex: String = "#00F5FF",
    val secondaryHex: String = "#8B5CF6",
    val tertiaryHex: String = "#FF2E93",
    val speedScale: Float = 1.0f,
    val direction: AnimationDirection? = null,
    val intensity: Float = 1.0f,
    val heightScale: Float = 1.0f,
    val barCountScale: Float = 1.0f,
    val barWidthScale: Float = 1.0f,
    val barSpacingScale: Float = 1.0f,
    val particleDensityScale: Float = 1.0f,
    val particleSizeScale: Float = 1.0f,
    val glowScale: Float = 1.0f,
    val bloomIntensity: Float = 0.70f,
    val reflectionsEnabled: Boolean = true,
    val depth3d: Float = 0.80f
) {
    fun resolvedDirection(globalDirection: AnimationDirection): AnimationDirection = direction ?: globalDirection

    fun resolvedLayerColors(globalColors: Triple<Color, Color, Color>): Triple<Color, Color, Color> {
        return when (colorMode) {
            VisualizerColorMode.PALETTE_GRADIENT -> globalColors
            VisualizerColorMode.SINGLE_COLOR -> {
                val c = parseHexColor(primaryHex, globalColors.first)
                Triple(c, c, c)
            }
            VisualizerColorMode.CUSTOM_GRADIENT -> Triple(
                parseHexColor(primaryHex, globalColors.first),
                parseHexColor(secondaryHex, globalColors.second),
                parseHexColor(tertiaryHex, globalColors.third)
            )
        }
    }

    companion object {
        fun defaultFor(style: VisualizerStyle): EffectLayerConfig = when (style) {
            VisualizerStyle.LIQUID_RIVER -> EffectLayerConfig(opacity = 0.64f, primaryHex = "#00F5FF", secondaryHex = "#3B82F6", tertiaryHex = "#8B5CF6")
            VisualizerStyle.NEON_AURORA -> EffectLayerConfig(opacity = 0.56f, primaryHex = "#34D399", secondaryHex = "#22D3EE", tertiaryHex = "#8B5CF6")
            VisualizerStyle.PARTICLE_FLOW -> EffectLayerConfig(opacity = 0.76f, primaryHex = "#00F5FF", secondaryHex = "#FF2E93", tertiaryHex = "#FBBF24")
            VisualizerStyle.COSMIC_RING -> EffectLayerConfig(opacity = 0.72f, primaryHex = "#8B5CF6", secondaryHex = "#00F5FF", tertiaryHex = "#FF2E93")
            VisualizerStyle.NEON_SNAKE -> EffectLayerConfig(opacity = 0.74f, primaryHex = "#22D3EE", secondaryHex = "#EC4899", tertiaryHex = "#A855F7")
            VisualizerStyle.MIRROR_SPECTRUM_3D -> EffectLayerConfig(opacity = 0.70f, primaryHex = "#00F5FF", secondaryHex = "#8B5CF6", tertiaryHex = "#FF2E93")
            VisualizerStyle.LIQUID_MORPH -> EffectLayerConfig(opacity = 0.58f, primaryHex = "#EC4899", secondaryHex = "#8B5CF6", tertiaryHex = "#22D3EE")
            VisualizerStyle.OSCILLOSCOPE_WAVE -> EffectLayerConfig(opacity = 0.78f, primaryHex = "#34D399", secondaryHex = "#FFFFFF", tertiaryHex = "#22D3EE")
            VisualizerStyle.RADIAL_EXPLOSION -> EffectLayerConfig(opacity = 0.66f, primaryHex = "#FBBF24", secondaryHex = "#FF2E93", tertiaryHex = "#00F5FF")
            VisualizerStyle.SPECTRUM_WATERFALL -> EffectLayerConfig(opacity = 0.60f, primaryHex = "#3B82F6", secondaryHex = "#A855F7", tertiaryHex = "#FF2E93")
            VisualizerStyle.NEON_TUNNEL -> EffectLayerConfig(opacity = 0.58f, primaryHex = "#00F5FF", secondaryHex = "#8B5CF6", tertiaryHex = "#EC4899")
            VisualizerStyle.ELECTRIC_FLAME -> EffectLayerConfig(opacity = 0.68f, primaryHex = "#F97316", secondaryHex = "#FB7185", tertiaryHex = "#FBBF24")
        }
    }
}

@Serializable
enum class SandeepBrandingAnimation(val displayName: String) {
    BOUNCE("Bounce"),
    JUMP("Jump"),
    FLOAT("Float"),
    PULSE("Pulse"),
    RHYTHMIC("Rhythmic"),
    GLOW_SYNC("Glow Sync"),
    STATIC("Calm")
}

@Serializable
enum class BrandingPosition(val displayName: String) {
    TOP("Top"),
    ABOVE_ART("Above Art"),
    CENTER("Center"),
    BELOW_ART("Below Art"),
    BOTTOM("Bottom")
}

@Serializable
enum class BrandingFontChoice(val displayName: String) {
    SPACE_GROTESK("Space Grotesk"),
    OUTFIT("Outfit"),
    JETBRAINS_MONO("JetBrains Mono"),
    PLUS_JAKARTA("Plus Jakarta")
}

@Serializable
enum class VisualizerColorPalette(
    val displayName: String,
    val primaryHex: String,
    val secondaryHex: String,
    val tertiaryHex: String
) {
    CYBER_NEON("Cyber Neon", "#00F5FF", "#8B5CF6", "#FF2E93"),
    AURORA_MINT("Aurora Mint", "#34D399", "#22D3EE", "#3B82F6"),
    SOLAR_PLASMA("Solar Plasma", "#FBBF24", "#F97316", "#FB7185"),
    VIOLET_OVERDRIVE("Violet Overdrive", "#A855F7", "#EC4899", "#22D3EE"),
    CUSTOM_RGB("Custom RGB", "#00F5FF", "#8B5CF6", "#FF2E93")
}

@Serializable
enum class VisualizerBackgroundEffect(val displayName: String) {
    CYBER_GRID("Cyber Grid"),
    DEEP_NEBULA("Deep Nebula"),
    PULSE_HALO("Pulse Halo"),
    MINIMAL_VOID("Minimal Void")
}

@Serializable
@Immutable
data class VisualizerSettings(
    val style: VisualizerStyle = VisualizerStyle.LIQUID_RIVER,
    val playbackMode: VisualizerPlaybackMode = VisualizerPlaybackMode.SINGLE_EFFECT,
    val shuffleIntervalSec: Int = 10,
    val shufflePool: VisualizerShufflePool = VisualizerShufflePool.MIXED,
    val barCount: Int = 48,
    val barHeightScale: Float = 1.15f,
    val barWidthScale: Float = 0.85f,
    val barSpacingScale: Float = 0.70f,
    val bassResponse: Float = 1.25f,
    val midResponse: Float = 1.00f,
    val trebleResponse: Float = 1.10f,
    val sensitivity: Float = 1.25f,
    val visualIntensity: Float = 1.05f,
    val smoothing: Float = 0.58f,
    val animationSpeed: Float = 1.00f,
    val animationDirection: AnimationDirection = AnimationDirection.FORWARD,
    val glowIntensity: Float = 0.90f,
    val bloomIntensity: Float = 0.75f,
    val reflectionsEnabled: Boolean = true,
    val depth3d: Float = 0.80f,
    val particleDensity: Float = 1.00f,
    val particleSizeScale: Float = 1.00f,
    val overlayOpacity: Float = 0.62f,
    val overlayScale: Float = 1.00f,
    val overlayOffsetX: Float = 0f,
    val overlayOffsetY: Float = 0f,
    val colorMode: VisualizerColorMode = VisualizerColorMode.PALETTE_GRADIENT,
    val palette: VisualizerColorPalette = VisualizerColorPalette.CYBER_NEON,
    val customPrimaryHex: String = "#00F5FF",
    val customSecondaryHex: String = "#8B5CF6",
    val customTertiaryHex: String = "#FF2E93",
    val effectLayers: Map<String, EffectLayerConfig> = emptyMap(),
    val backgroundEffect: VisualizerBackgroundEffect = VisualizerBackgroundEffect.CYBER_GRID,
    val showAlbumArtInFullscreen: Boolean = true,
    val albumArtSizeScale: Float = 1.0f,
    val autoFullscreenEnabled: Boolean = true,
    val autoFullscreenDelaySec: Int = 10,
    val brandingVisible: Boolean = true,
    val brandingAnimation: SandeepBrandingAnimation = SandeepBrandingAnimation.BOUNCE,
    val brandingPosition: BrandingPosition = BrandingPosition.ABOVE_ART,
    val brandingSizeScale: Float = 1.0f,
    val brandingFont: BrandingFontChoice = BrandingFontChoice.SPACE_GROTESK,
    val brandingColorHex: String = "#00F5FF",
    val brandingGlow: Float = 0.95f,
    val useMicrophoneMode: Boolean = false
) {
    fun resolvedColors(): Triple<Color, Color, Color> {
        val base = if (palette == VisualizerColorPalette.CUSTOM_RGB || colorMode == VisualizerColorMode.CUSTOM_GRADIENT) {
            Triple(
                parseHexColor(customPrimaryHex, Color(0xFF00F5FF)),
                parseHexColor(customSecondaryHex, Color(0xFF8B5CF6)),
                parseHexColor(customTertiaryHex, Color(0xFFFF2E93))
            )
        } else {
            Triple(
                parseHexColor(palette.primaryHex, Color(0xFF00F5FF)),
                parseHexColor(palette.secondaryHex, Color(0xFF8B5CF6)),
                parseHexColor(palette.tertiaryHex, Color(0xFFFF2E93))
            )
        }
        return if (colorMode == VisualizerColorMode.SINGLE_COLOR) {
            Triple(base.first, base.first, base.first)
        } else {
            base
        }
    }

    fun layerFor(targetStyle: VisualizerStyle): EffectLayerConfig {
        return effectLayers[targetStyle.name] ?: EffectLayerConfig.defaultFor(targetStyle)
    }

    fun withLayer(
        targetStyle: VisualizerStyle,
        transform: (EffectLayerConfig) -> EffectLayerConfig
    ): VisualizerSettings {
        val updated = transform(layerFor(targetStyle))
        return copy(effectLayers = effectLayers + (targetStyle.name to updated))
    }

    fun enabledEffects(): List<VisualizerStyle> {
        val list = VisualizerStyle.entries.filter { layerFor(it).enabled }
        return list.ifEmpty { listOf(style) }
    }

    fun resolveActiveStyles(shuffledStyles: List<VisualizerStyle>): List<VisualizerStyle> {
        return when (playbackMode) {
            VisualizerPlaybackMode.SINGLE_EFFECT -> listOf(style)
            VisualizerPlaybackMode.AUTOMATIC_SHUFFLE -> shuffledStyles.ifEmpty { listOf(style) }
            VisualizerPlaybackMode.ALL_TOGETHER -> VisualizerStyle.entries.filter { layerFor(it).enabled }
        }
    }

    fun resolvedBrandingColor(): Color = parseHexColor(brandingColorHex, Color(0xFF00F5FF))
}

object VisualizerShuffleEngine {
    val supportedIntervalsSec = listOf(10, 20, 30)

    fun pickNextSelection(
        previous: List<VisualizerStyle>,
        pool: VisualizerShufflePool,
        enabledPool: List<VisualizerStyle>,
        random: Random = Random.Default
    ): List<VisualizerStyle> {
        val candidates = enabledPool.ifEmpty { VisualizerStyle.entries }
        if (candidates.size == 1) return candidates

        val chooseCombo = when (pool) {
            VisualizerShufflePool.INDIVIDUAL -> false
            VisualizerShufflePool.COMBINATION -> candidates.size >= 2
            VisualizerShufflePool.MIXED -> candidates.size >= 2 && random.nextBoolean()
        }

        if (!chooseCombo) {
            val singleChoices = candidates.filter { previous.size != 1 || it != previous.first() }
            val picked = (singleChoices.ifEmpty { candidates }).random(random)
            return listOf(picked)
        }

        val prevSet = previous.toSet()
        val comboSize = random.nextInt(2, minOf(4, candidates.size) + 1)
        repeat(12) {
            val picked = candidates.shuffled(random).take(comboSize)
            if (picked.toSet() != prevSet) {
                return picked
            }
        }
        val fallback = candidates.filter { it !in prevSet }.ifEmpty { candidates }.take(comboSize)
        return fallback
    }
}

enum class AudioSourceStatus {
    IDLE,
    ACTIVE_PLAYBACK_FFT,
    ACTIVE_MICROPHONE_FFT,
    PERMISSION_NEEDED,
    UNAVAILABLE
}

@Immutable
data class AudioSpectrumFrame(
    val bands: List<Float> = List(48) { 0f },
    val waveform: List<Float> = List(64) { 0f },
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val overallEnergy: Float = 0f,
    val beatPulse: Float = 0f,
    val sourceStatus: AudioSourceStatus = AudioSourceStatus.IDLE,
    val statusDetail: String = "Select a track or enable Microphone mode for live audio reactivity"
)

object AutoMusicPlayerPolicy {
    val SUPPORTED_INACTIVITY_DELAYS_SEC = listOf(10, 20)

    fun normalizeInactivityDelaySec(delaySec: Int): Int =
        if (delaySec >= 20) 20 else 10

    fun shouldAutoOpenPlayer(
        autoEnabled: Boolean,
        isPlaying: Boolean,
        isAlreadyOpen: Boolean,
        isBlockedBySheet: Boolean,
        lastInteractionAtMs: Long,
        playbackActiveSinceMs: Long,
        nowMs: Long,
        delaySec: Int
    ): Boolean {
        if (!autoEnabled || !isPlaying || isAlreadyOpen || isBlockedBySheet) return false
        val thresholdMs = normalizeInactivityDelaySec(delaySec) * 1000L
        val anchorMs = maxOf(lastInteractionAtMs, playbackActiveSinceMs)
        return (nowMs - anchorMs) >= thresholdMs
    }
}

