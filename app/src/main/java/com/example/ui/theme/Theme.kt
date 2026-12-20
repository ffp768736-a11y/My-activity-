package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassConfig
import com.example.core.designsystem.LocalLiquidGlassConfig

private fun buildDarkScheme(
    accent: Color,
    secondary: Color,
    isMinimalBlack: Boolean
) = if (isMinimalBlack) {
    darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF050505),
        primaryContainer = accent.copy(alpha = 0.14f),
        onPrimaryContainer = Color(0xFFFAFAFA),
        secondary = secondary,
        onSecondary = Color(0xFF050505),
        secondaryContainer = Color(0xFF171717),
        onSecondaryContainer = Color(0xFFE5E5E5),
        tertiary = Color(0xFFA3A3A3),
        background = Color(0xFF000000),
        onBackground = Color(0xFFF5F5F5),
        surface = Color(0xFF0A0A0C),
        onSurface = Color(0xFFF5F5F5),
        surfaceVariant = Color(0xFF16161A),
        onSurfaceVariant = Color(0xFFA1A1AA),
        outline = Color.White.copy(alpha = 0.14f),
        error = RosePulse
    )
} else {
    darkColorScheme(
        primary = accent,
        onPrimary = DeepObsidian,
        primaryContainer = accent.copy(alpha = 0.18f),
        onPrimaryContainer = DarkTextPrimary,
        secondary = secondary,
        onSecondary = DarkTextPrimary,
        secondaryContainer = secondary.copy(alpha = 0.2f),
        onSecondaryContainer = DarkTextPrimary,
        tertiary = AuroraMint,
        background = DeepObsidian,
        onBackground = DarkTextPrimary,
        surface = MidnightSlate,
        onSurface = DarkTextPrimary,
        surfaceVariant = CosmicIndigo,
        onSurfaceVariant = DarkTextSecondary,
        outline = Color.White.copy(alpha = 0.18f),
        error = RosePulse
    )
}

private fun buildLightScheme(
    accent: Color,
    secondary: Color,
    isMinimalWhite: Boolean
) = if (isMinimalWhite) {
    lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = 0.10f),
        onPrimaryContainer = Color(0xFF0F172A),
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF1F5F9),
        onSecondaryContainer = Color(0xFF1E293B),
        tertiary = Color(0xFF334155),
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF09090B),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF09090B),
        surfaceVariant = Color(0xFFF4F4F5),
        onSurfaceVariant = Color(0xFF52525B),
        outline = Color(0xFF09090B).copy(alpha = 0.12f),
        error = Color(0xFFDC2626)
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = 0.14f),
        onPrimaryContainer = LightTextPrimary,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondary.copy(alpha = 0.14f),
        onSecondaryContainer = LightTextPrimary,
        tertiary = Color(0xFF059669),
        background = LightCloudSurface,
        onBackground = LightTextPrimary,
        surface = LightGlassTint,
        onSurface = LightTextPrimary,
        surfaceVariant = Color(0xFFE2E8F0),
        onSurfaceVariant = LightTextSecondary,
        outline = Color(0xFF0F172A).copy(alpha = 0.14f),
        error = Color(0xFFE11D48)
    )
}

@Composable
fun MyActivityTheme(
    config: LiquidGlassConfig = LiquidGlassConfig(),
    systemDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val isMinimalBlack = config.themeMode == "MINIMAL_BLACK"
    val isMinimalWhite = config.themeMode == "MINIMAL_WHITE"
    val isDark = when (config.themeMode) {
        "LIGHT", "MINIMAL_WHITE" -> false
        "DARK", "MINIMAL_BLACK" -> true
        else -> systemDark
    }
    val isMinimal = isMinimalBlack || isMinimalWhite
    val resolvedAccent = when {
        isMinimalBlack && config.accentHex.equals("#22D3EE", ignoreCase = true) -> Color.White
        isMinimalWhite && config.accentHex.equals("#22D3EE", ignoreCase = true) -> Color(0xFF0F172A)
        isDark -> config.accentColor
        config.accentColor == NeonCyan -> Color(0xFF0284C7)
        else -> config.accentColor.copy(alpha = 0.94f)
    }

    val colorScheme = if (isDark) {
        buildDarkScheme(resolvedAccent, config.secondaryColor, isMinimalBlack)
    } else {
        buildLightScheme(resolvedAccent, config.secondaryColor, isMinimalWhite)
    }

    val shapes = Shapes(
        small = RoundedCornerShape((config.cornerRadiusDp * 0.55f).dp),
        medium = RoundedCornerShape(config.cornerRadiusDp.dp),
        large = RoundedCornerShape((config.cornerRadiusDp * 1.25f).dp)
    )

    CompositionLocalProvider(
        LocalLiquidGlassConfig provides config.copy(
            isDarkEffective = isDark,
            isMinimalMode = isMinimal
        )
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = shapes,
            content = content
        )
    }
}
