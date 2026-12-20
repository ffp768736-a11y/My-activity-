package com.example.features.visualizer.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.features.visualizer.model.BrandingFontChoice
import com.example.features.visualizer.model.SandeepBrandingAnimation
import com.example.features.visualizer.model.VisualizerSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SandeepSirAnimatedBranding(
    spectrum: AudioSpectrumFrame,
    settings: VisualizerSettings,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (!settings.brandingVisible) return

    val (_, secondaryColor, tertiaryColor) = settings.resolvedColors()
    val brandColor = settings.resolvedBrandingColor()

    var floatPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(settings.animationSpeed) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                if (spectrum.overallEnergy > 0.01f) {
                    floatPhase += dt * settings.animationSpeed * (2.2f + spectrum.overallEnergy * 3.2f)
                }
            }
        }
    }

    val bass = spectrum.bassEnergy
    val mid = spectrum.midEnergy
    val beat = spectrum.beatPulse

    val targetScale = when (settings.brandingAnimation) {
        SandeepBrandingAnimation.BOUNCE -> 1f + bass * 0.14f + beat * 0.10f
        SandeepBrandingAnimation.JUMP -> 1f + beat * 0.22f
        SandeepBrandingAnimation.FLOAT -> 1f + spectrum.overallEnergy * 0.08f
        SandeepBrandingAnimation.PULSE -> 1f + bass * 0.24f
        SandeepBrandingAnimation.RHYTHMIC -> 1f + mid * 0.14f + beat * 0.08f
        SandeepBrandingAnimation.GLOW_SYNC -> 1f + bass * 0.05f
        SandeepBrandingAnimation.STATIC -> 1f
    }

    val targetOffsetY = when (settings.brandingAnimation) {
        SandeepBrandingAnimation.BOUNCE -> -(bass * 18f + beat * 24f)
        SandeepBrandingAnimation.JUMP -> -(beat * 34f)
        SandeepBrandingAnimation.FLOAT -> sin(floatPhase) * (6f + spectrum.overallEnergy * 16f)
        SandeepBrandingAnimation.PULSE -> 0f
        SandeepBrandingAnimation.RHYTHMIC -> sin(floatPhase * 1.6f) * (4f + mid * 14f)
        SandeepBrandingAnimation.GLOW_SYNC, SandeepBrandingAnimation.STATIC -> 0f
    }

    val targetOffsetX = when (settings.brandingAnimation) {
        SandeepBrandingAnimation.FLOAT -> cos(floatPhase * 0.7f) * (4f + mid * 10f)
        SandeepBrandingAnimation.RHYTHMIC -> cos(floatPhase * 1.1f) * (4f + bass * 12f)
        else -> 0f
    }

    val targetRotation = when (settings.brandingAnimation) {
        SandeepBrandingAnimation.JUMP -> sin(floatPhase * 2f) * beat * 4.5f
        SandeepBrandingAnimation.RHYTHMIC -> sin(floatPhase) * mid * 3.5f
        else -> 0f
    }

    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "brandScale"
    )
    val animY by animateFloatAsState(
        targetValue = targetOffsetY,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 380f),
        label = "brandY"
    )
    val animX by animateFloatAsState(
        targetValue = targetOffsetX,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 300f),
        label = "brandX"
    )
    val animRot by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "brandRot"
    )

    val fontFamily = when (settings.brandingFont) {
        BrandingFontChoice.SPACE_GROTESK -> SpaceGroteskFontFamily
        BrandingFontChoice.OUTFIT -> OutfitFontFamily
        BrandingFontChoice.JETBRAINS_MONO -> JetBrainsMonoFontFamily
        BrandingFontChoice.PLUS_JAKARTA -> PlusJakartaSansFontFamily
    }

    val baseFontSp = if (compact) 15f else 26f
    val scaledSp = (baseFontSp * settings.brandingSizeScale).coerceIn(12f, 44f)
    val glowRadius = (10f + (bass * 24f + beat * 20f) * settings.brandingGlow).coerceIn(0f, 48f)

    val sideBars = if (compact) 4 else 6
    val bands = spectrum.bands

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = animScale
                scaleY = animScale
                translationX = animX
                translationY = animY
                rotationZ = animRot
            }
            .shadow(
                elevation = if (settings.brandingGlow > 0.1f) (8f + bass * 16f).dp else 0.dp,
                shape = CircleShape,
                ambientColor = brandColor.copy(alpha = 0.65f),
                spotColor = secondaryColor.copy(alpha = 0.65f)
            )
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF0A0F24).copy(alpha = 0.72f),
                        Color(0xFF141B38).copy(alpha = 0.80f),
                        Color(0xFF0A0F24).copy(alpha = 0.72f)
                    )
                ),
                CircleShape
            )
            .border(
                width = (1f + beat * 0.8f).dp,
                brush = Brush.horizontalGradient(listOf(brandColor, secondaryColor, tertiaryColor)),
                shape = CircleShape
            )
            .padding(
                horizontal = if (compact) 12.dp else 20.dp,
                vertical = if (compact) 6.dp else 10.dp
            )
            .testTag("sandeep_sir_branding"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
    ) {
        // Left reactive frequency bars
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            for (i in (sideBars - 1) downTo 0) {
                val e = bands.getOrElse(i * 3) { 0f }
                val barH = ((if (compact) 6f else 10f) + e * (if (compact) 14f else 24f)).dp
                Box(
                    modifier = Modifier
                        .width(if (compact) 2.5.dp else 3.dp)
                        .height(barH)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Brush.verticalGradient(listOf(brandColor, secondaryColor)))
                )
            }
        }

        Text(
            text = "SANDEEP SIR",
            style = TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = scaledSp.sp,
                letterSpacing = (if (compact) 1.5f else (2.4f + bass * 1.4f)).sp,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, brandColor, secondaryColor, Color.White)
                ),
                shadow = Shadow(
                    color = brandColor.copy(alpha = (0.55f + bass * 0.4f).coerceIn(0f, 1f)),
                    offset = Offset.Zero,
                    blurRadius = glowRadius
                )
            ),
            maxLines = 1
        )

        // Right symmetrical reactive frequency bars
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            for (i in 0 until sideBars) {
                val e = bands.getOrElse(i * 3) { 0f }
                val barH = ((if (compact) 6f else 10f) + e * (if (compact) 14f else 24f)).dp
                Box(
                    modifier = Modifier
                        .width(if (compact) 2.5.dp else 3.dp)
                        .height(barH)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Brush.verticalGradient(listOf(brandColor, tertiaryColor)))
                )
            }
        }
    }
}
