package com.example.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class LiquidGlassConfig(
    val themeMode: String = "DARK", // DARK, LIGHT, SYSTEM, MINIMAL_BLACK, MINIMAL_WHITE
    val isDarkEffective: Boolean = true,
    val isMinimalMode: Boolean = false,
    val presetName: String = "Aurora Obsidian",
    val wallpaperPreset: String = "DEFAULT_AURA", // DEFAULT_AURA, PURE_BLACK, PURE_WHITE, ROSE_SILK, CYBER_GRID, EMERALD_NIGHT, CUSTOM_IMAGE
    val customWallpaperPath: String = "",
    val cardTransparency: Float = 0.16f, // 0.06f..0.48f
    val blurIntensity: Float = 0.7f, // 0.0f..1.0f
    val backgroundDarkness: Float = 0.85f, // 0.2f..1.0f
    val borderThicknessDp: Float = 1.1f, // 0.5f..4.0f
    val borderOpacity: Float = 0.65f, // 0.05f..1.0f
    val borderGlowIntensity: Float = 0.55f, // 0.0f..1.0f
    val borderColorHex: String = "#22D3EE",
    val borderSecondaryHex: String = "#8B5CF6",
    val borderGradientEnabled: Boolean = true,
    val borderStyle: String = "NEON_GLOW", // NEON_GLOW, GRADIENT_PRISM, SUBTLE_GLASS, SOLID_CRISP
    val cardBorderOverrides: Map<String, String> = emptyMap(),
    val cornerRadiusDp: Float = 22f, // 8f..34f
    val shadowElevationDp: Float = 10f, // 0f..24f
    val glowIntensity: Float = 0.45f, // 0f..1f
    val useGradient: Boolean = true,
    val accentHex: String = "#22D3EE",
    val secondaryHex: String = "#8B5CF6",
    val rosePetalEffectEnabled: Boolean = false,
    val rosePetalIntensity: Float = 0.55f, // 0.1f..1.0f
    val animationSpeed: Float = 1.0f, // 0.5f..2.0f
    val reduceMotion: Boolean = false
) {
    val accentColor: Color
        get() = parseHexColor(accentHex, NeonCyan)

    val secondaryColor: Color
        get() = parseHexColor(secondaryHex, ElectricViolet)

    val borderColor: Color
        get() = parseHexColor(borderColorHex, accentColor)

    val borderSecondaryColor: Color
        get() = parseHexColor(borderSecondaryHex, secondaryColor)

    fun resolvedCardBorderColor(cardId: String?): Color? {
        val hex = cardId?.let { cardBorderOverrides[it] } ?: return null
        return parseHexColor(hex, borderColor)
    }

    companion object {
        fun minimalBlackPreset() = LiquidGlassConfig(
            themeMode = "MINIMAL_BLACK",
            isDarkEffective = true,
            isMinimalMode = true,
            presetName = "Minimal Black",
            wallpaperPreset = "PURE_BLACK",
            cardTransparency = 0.08f,
            blurIntensity = 0.25f,
            backgroundDarkness = 1.0f,
            borderThicknessDp = 0.8f,
            borderOpacity = 0.22f,
            borderGlowIntensity = 0.08f,
            borderColorHex = "#FFFFFF",
            borderSecondaryHex = "#64748B",
            borderGradientEnabled = false,
            borderStyle = "SUBTLE_GLASS",
            cornerRadiusDp = 18f,
            shadowElevationDp = 2f,
            glowIntensity = 0.10f,
            useGradient = false,
            accentHex = "#FFFFFF",
            secondaryHex = "#94A3B8",
            rosePetalEffectEnabled = false
        )

        fun minimalWhitePreset() = LiquidGlassConfig(
            themeMode = "MINIMAL_WHITE",
            isDarkEffective = false,
            isMinimalMode = true,
            presetName = "Minimal White",
            wallpaperPreset = "PURE_WHITE",
            cardTransparency = 0.22f,
            blurIntensity = 0.25f,
            backgroundDarkness = 0.2f,
            borderThicknessDp = 0.9f,
            borderOpacity = 0.18f,
            borderGlowIntensity = 0.05f,
            borderColorHex = "#0F172A",
            borderSecondaryHex = "#94A3B8",
            borderGradientEnabled = false,
            borderStyle = "SUBTLE_GLASS",
            cornerRadiusDp = 18f,
            shadowElevationDp = 3f,
            glowIntensity = 0.08f,
            useGradient = false,
            accentHex = "#0F172A",
            secondaryHex = "#475569",
            rosePetalEffectEnabled = false
        )

        fun rosePetalPreset() = LiquidGlassConfig(
            themeMode = "DARK",
            isDarkEffective = true,
            isMinimalMode = false,
            presetName = "Rose Petal Silk",
            wallpaperPreset = "ROSE_SILK",
            cardTransparency = 0.16f,
            blurIntensity = 0.72f,
            backgroundDarkness = 0.85f,
            borderThicknessDp = 1.1f,
            borderOpacity = 0.65f,
            borderGlowIntensity = 0.58f,
            borderColorHex = "#FB7185",
            borderSecondaryHex = "#F472B6",
            borderGradientEnabled = true,
            borderStyle = "NEON_GLOW",
            cornerRadiusDp = 24f,
            shadowElevationDp = 12f,
            glowIntensity = 0.55f,
            useGradient = true,
            accentHex = "#FB7185",
            secondaryHex = "#F472B6",
            rosePetalEffectEnabled = true,
            rosePetalIntensity = 0.72f
        )
    }
}

fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val parsed = when (cleaned.length) {
            6 -> 0xFF000000L or cleaned.toLong(16)
            8 -> cleaned.toLong(16)
            else -> return fallback
        }
        Color(parsed.toInt())
    } catch (_: Exception) {
        fallback
    }
}

fun isValidHexColor(hex: String): Boolean {
    val cleaned = hex.trim().removePrefix("#")
    return (cleaned.length == 6 || cleaned.length == 8) && cleaned.all {
        it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F'
    }
}

@Immutable
data class CardVisualOverride(
    val transparency: Float? = null,
    val blurIntensity: Float? = null,
    val borderThicknessDp: Float? = null,
    val borderGlowIntensity: Float? = null,
    val contentPaddingDp: Int? = null
)

val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }
val LocalCardBorderColorOverride = staticCompositionLocalOf<Color?> { null }
val LocalCardVisualOverride = staticCompositionLocalOf<CardVisualOverride?> { null }
