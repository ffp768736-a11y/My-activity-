package com.example.core.designsystem

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.core.feedback.LocalFeedbackManager
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.LightCloudSurface
import com.example.ui.theme.MidnightSlate
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalLiquidGlassConfig.current
    val context = LocalContext.current
    val isDark = config.isDarkEffective
    val isMinimalBlack = config.themeMode == "MINIMAL_BLACK" || config.wallpaperPreset == "PURE_BLACK"
    val isMinimalWhite = config.themeMode == "MINIMAL_WHITE" || config.wallpaperPreset == "PURE_WHITE"

    val gradientColors = when {
        isMinimalBlack -> listOf(Color(0xFF000000), Color(0xFF050507), Color(0xFF0A0A0D))
        isMinimalWhite -> listOf(Color(0xFFFFFFFF), Color(0xFFFAFAFC), Color(0xFFF4F6FA))
        config.wallpaperPreset == "ROSE_SILK" && isDark ->
            listOf(Color(0xFF190913), Color(0xFF280D1F), Color(0xFF110714))
        config.wallpaperPreset == "ROSE_SILK" ->
            listOf(Color(0xFFFFF1F5), Color(0xFFFCE7F3), Color(0xFFFDF2F8))
        config.wallpaperPreset == "EMERALD_NIGHT" && isDark ->
            listOf(Color(0xFF031412), Color(0xFF062520), Color(0xFF08121B))
        config.wallpaperPreset == "CYBER_GRID" && isDark ->
            listOf(Color(0xFF050714), Color(0xFF130B2E), Color(0xFF071926))
        isDark -> listOf(
            DeepObsidian.copy(alpha = 0.85f + config.backgroundDarkness * 0.15f),
            CosmicIndigo.copy(alpha = 0.75f),
            MidnightSlate
        )
        else -> listOf(LightCloudSurface, Color(0xFFEEF4FD), Color(0xFFE7EFFB))
    }

    val customFile = remember(config.customWallpaperPath) {
        config.customWallpaperPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && config.blurIntensity > 0.05f) {
        Modifier.blur((config.blurIntensity * 22f).dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors))
    ) {
        if (customFile != null && config.wallpaperPreset == "CUSTOM_IMAGE") {
            Image(
                painter = rememberAsyncImagePainter(
                    ImageRequest.Builder(context).data(customFile).crossfade(true).build()
                ),
                contentDescription = "Custom app wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDark) Color.Black.copy(alpha = (config.backgroundDarkness * 0.65f).coerceIn(0.15f, 0.8f))
                        else Color.White.copy(alpha = (1f - config.backgroundDarkness).coerceIn(0.12f, 0.65f))
                    )
            )
        } else if (!config.isMinimalMode && !isMinimalBlack && !isMinimalWhite) {
            val orbPrimary = config.accentColor.copy(
                alpha = if (isDark) 0.22f * (0.5f + config.glowIntensity) else 0.14f
            )
            val orbSecondary = (if (config.useGradient) config.secondaryColor else config.accentColor).copy(
                alpha = if (isDark) 0.20f * (0.5f + config.glowIntensity) else 0.12f
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbPrimary, Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.14f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.18f, size.height * 0.14f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbSecondary, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.72f),
                        radius = size.maxDimension * 0.6f
                    ),
                    radius = size.maxDimension * 0.6f,
                    center = Offset(size.width * 0.88f, size.height * 0.72f)
                )
            }
        }

        if (config.rosePetalEffectEnabled) {
            RosePetalAtmosphericOverlay(
                intensity = config.rosePetalIntensity,
                reduceMotion = config.reduceMotion,
                speed = config.animationSpeed,
                isDark = isDark
            )
        }

        content()
    }
}

@Composable
private fun RosePetalAtmosphericOverlay(
    intensity: Float,
    reduceMotion: Boolean,
    speed: Float,
    isDark: Boolean
) {
    val animProgress = if (reduceMotion) {
        0.25f
    } else {
        val transition = rememberInfiniteTransition(label = "rosePetals")
        val durationMs = (14000 / speed.coerceIn(0.5f, 2f)).toInt().coerceIn(5000, 28000)
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "petalCycle"
        )
        value
    }

    val petalCount = (8 + (intensity * 14).toInt()).coerceIn(6, 22)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baseGlow = Color(0xFFFB7185).copy(alpha = (if (isDark) 0.14f else 0.10f) * intensity)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(baseGlow, Color.Transparent),
                center = Offset(w * 0.5f, h * 0.25f),
                radius = w * 0.75f
            ),
            radius = w * 0.75f,
            center = Offset(w * 0.5f, h * 0.25f)
        )

        for (i in 0 until petalCount) {
            val seed = (i * 0.618034f) % 1f
            val cycle = (animProgress + seed) % 1f
            val driftX = sin((cycle * 2f * PI + i).toDouble()).toFloat() * (w * 0.06f)
            val x = (w * seed + driftX + w) % w
            val y = cycle * (h + 120f) - 60f
            val petalW = 14f + (i % 4) * 5f
            val petalH = petalW * 1.45f
            val angle = cycle * 240f + i * 35f
            val color = if (i % 2 == 0) {
                Color(0xFFFB7185).copy(alpha = 0.24f * intensity)
            } else {
                Color(0xFFF472B6).copy(alpha = 0.20f * intensity)
            }
            rotate(degrees = angle, pivot = Offset(x, y)) {
                drawOval(
                    color = color,
                    topLeft = Offset(x - petalW / 2f, y - petalH / 2f),
                    size = Size(petalW, petalH)
                )
            }
        }
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp? = null,
    highlightColor: Color? = null,
    cardId: String? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val config = LocalLiquidGlassConfig.current
    val cardVisual = LocalCardVisualOverride.current
    val adaptive = LocalAdaptiveCardConfig.current
    val feedback = LocalFeedbackManager.current
    val radius = cornerRadius ?: (config.cornerRadiusDp * adaptive.cornerRadiusScale).coerceIn(12f, 28f).dp
    val shape = RoundedCornerShape(radius)
    val isDark = config.isDarkEffective
    val isMinimal = config.isMinimalMode

    val resolvedCardTransparency = (cardVisual?.transparency ?: config.cardTransparency).coerceIn(0.04f, 0.56f)
    val resolvedBlur = (cardVisual?.blurIntensity ?: config.blurIntensity).coerceIn(0f, 1f)
    val resolvedPadding = cardVisual?.contentPaddingDp?.coerceIn(6, 28)?.dp
        ?: if (contentPadding == 16.dp) adaptive.cardPadding else contentPadding

    val surfaceAlpha = if (isDark) {
        (resolvedCardTransparency + (1f - resolvedBlur) * 0.04f).coerceIn(0.08f, 0.58f)
    } else {
        (0.76f + (0.28f - resolvedCardTransparency)).coerceIn(0.66f, 0.96f)
    }

    val fillBrush = when {
        isMinimal && isDark -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF15171F).copy(alpha = (0.82f + surfaceAlpha * 0.5f).coerceAtMost(0.96f)),
                Color(0xFF0E1016).copy(alpha = 0.96f),
                Color(0xFF090A0F).copy(alpha = 0.98f)
            )
        )
        isMinimal && !isDark -> Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF8FAFC), Color(0xFFF1F5F9))
        )
        isDark -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1B243B).copy(alpha = (surfaceAlpha + 0.44f).coerceIn(0.52f, 0.84f)),
                Color(0xFF10172A).copy(alpha = (surfaceAlpha + 0.50f).coerceIn(0.58f, 0.88f)),
                Color(0xFF090E1C).copy(alpha = (surfaceAlpha + 0.54f).coerceIn(0.64f, 0.92f))
            )
        )
        else -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (surfaceAlpha + 0.08f).coerceIn(0.76f, 0.97f)),
                Color(0xFFF5F8FF).copy(alpha = surfaceAlpha.coerceIn(0.70f, 0.94f)),
                Color(0xFFE9F0FA).copy(alpha = (surfaceAlpha * 0.96f).coerceIn(0.66f, 0.90f))
            )
        )
    }

    val localCardOverride = LocalCardBorderColorOverride.current
    val configCardOverride = config.resolvedCardBorderColor(cardId)
    val effectivePrimaryBorder = configCardOverride ?: localCardOverride ?: highlightColor ?: config.borderColor
    val effectiveSecondaryBorder = if (configCardOverride != null || localCardOverride != null || highlightColor != null) {
        effectivePrimaryBorder
    } else if (config.borderGradientEnabled || config.borderStyle == "GRADIENT_PRISM") {
        config.borderSecondaryColor
    } else {
        effectivePrimaryBorder
    }

    val resolvedOpacity = config.borderOpacity.coerceIn(0.12f, 1.0f)
    val resolvedGlow = (cardVisual?.borderGlowIntensity ?: config.borderGlowIntensity).coerceIn(0.0f, 1.0f)
    val resolvedBorderThickness = (cardVisual?.borderThicknessDp ?: config.borderThicknessDp).coerceIn(0.75f, 4.5f)

    val borderBrush = when {
        isMinimal && isDark && configCardOverride == null && localCardOverride == null && highlightColor == null -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (resolvedOpacity * 0.55f).coerceIn(0.14f, 0.80f)),
                effectivePrimaryBorder.copy(alpha = (resolvedOpacity * 0.45f).coerceIn(0.10f, 0.70f)),
                effectivePrimaryBorder.copy(alpha = (resolvedOpacity * 0.22f).coerceIn(0.06f, 0.42f))
            )
        )
        isMinimal && !isDark && configCardOverride == null && localCardOverride == null && highlightColor == null -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                effectivePrimaryBorder.copy(alpha = (resolvedOpacity * 0.42f).coerceIn(0.10f, 0.65f)),
                effectivePrimaryBorder.copy(alpha = (resolvedOpacity * 0.24f).coerceIn(0.06f, 0.42f))
            )
        )
        config.borderStyle == "SOLID_CRISP" -> Brush.linearGradient(
            colors = listOf(
                effectivePrimaryBorder.copy(alpha = resolvedOpacity),
                effectiveSecondaryBorder.copy(alpha = resolvedOpacity)
            )
        )
        config.borderStyle == "SUBTLE_GLASS" -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.36f * resolvedOpacity else 0.90f),
                effectivePrimaryBorder.copy(alpha = (resolvedOpacity * 0.52f).coerceIn(0.12f, 0.65f)),
                effectiveSecondaryBorder.copy(alpha = (resolvedOpacity * 0.34f).coerceIn(0.08f, 0.48f))
            )
        )
        config.borderStyle == "GRADIENT_PRISM" -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.48f * resolvedOpacity else 0.92f),
                effectivePrimaryBorder.copy(alpha = resolvedOpacity),
                effectiveSecondaryBorder.copy(alpha = resolvedOpacity)
            )
        )
        else -> Brush.linearGradient( // 3D Liquid Glass rim-lit border
            colors = listOf(
                Color.White.copy(alpha = if (isDark) (0.34f + resolvedGlow * 0.22f) * resolvedOpacity else 0.92f),
                effectivePrimaryBorder.copy(alpha = (resolvedOpacity * (0.58f + resolvedGlow * 0.40f)).coerceIn(0.14f, 1.0f)),
                effectiveSecondaryBorder.copy(alpha = (resolvedOpacity * (0.48f + resolvedGlow * 0.40f)).coerceIn(0.12f, 1.0f))
            )
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(),
            role = Role.Button
        ) {
            feedback.tap()
            onClick()
        }
    } else {
        Modifier
    }

    val effectiveShadowElevation = (config.shadowElevationDp.coerceAtMost(10f) * (0.45f + resolvedGlow * 0.40f))
        .coerceIn(2f, 12f)
    val shadowModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && effectiveShadowElevation > 0.5f) {
        val glowAlpha = if (isMinimal) 0.16f else (0.14f + resolvedGlow * 0.24f).coerceIn(0.08f, 0.38f)
        Modifier.shadow(
            elevation = effectiveShadowElevation.dp,
            shape = shape,
            ambientColor = if (isMinimal && configCardOverride == null) Color.Black.copy(alpha = 0.22f) else effectivePrimaryBorder.copy(alpha = glowAlpha),
            spotColor = if (isMinimal && configCardOverride == null) Color.Black.copy(alpha = 0.24f) else effectiveSecondaryBorder.copy(alpha = glowAlpha)
        )
    } else {
        Modifier
    }

    // Refined iOS Liquid Glass diagonal specular sheen + subtle bottom grounding
    val specularSheenBrush = remember(isDark, isMinimal, resolvedBlur) {
        if (isDark) {
            Brush.linearGradient(
                0.0f to Color.White.copy(alpha = if (isMinimal) 0.06f else (0.08f + resolvedBlur * 0.05f)),
                0.35f to Color.White.copy(alpha = 0.018f),
                0.72f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.12f)
            )
        } else {
            Brush.linearGradient(
                0.0f to Color.White.copy(alpha = 0.72f),
                0.40f to Color.White.copy(alpha = 0.18f),
                0.80f to Color.Transparent,
                1.0f to Color(0xFF94A3B8).copy(alpha = 0.08f)
            )
        }
    }

    val innerCatchlightBrush = remember(isDark, isMinimal) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) (if (isMinimal) 0.12f else 0.20f) else 0.88f),
                Color.White.copy(alpha = if (isDark) 0.03f else 0.20f),
                Color.Black.copy(alpha = if (isDark) 0.22f else 0.06f)
            )
        )
    }

    Box(
        modifier = modifier
            .then(shadowModifier)
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .background(brush = specularSheenBrush, shape = shape)
            .border(
                width = 0.6.dp,
                brush = innerCatchlightBrush,
                shape = shape
            )
            .border(
                width = resolvedBorderThickness.coerceAtMost(1.8f).dp,
                brush = borderBrush,
                shape = shape
            )
            .then(clickModifier)
            .padding(resolvedPadding),
        content = content
    )
}

@Composable
fun LiquidGlassPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color? = null
) {
    val config = LocalLiquidGlassConfig.current
    val feedback = LocalFeedbackManager.current
    val resolvedAccent = accentColor ?: MaterialTheme.colorScheme.primary
    val isDark = config.isDarkEffective
    val animMs = if (config.reduceMotion) 0 else (200 / config.animationSpeed).toInt().coerceIn(80, 400)
    val bgTop by animateColorAsState(
        targetValue = if (selected) {
            resolvedAccent.copy(alpha = if (isDark) 0.34f else 0.22f)
        } else {
            if (isDark) Color(0xFF1F2A44).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.92f)
        },
        animationSpec = tween(animMs),
        label = "pillBgTop"
    )
    val bgBottom by animateColorAsState(
        targetValue = if (selected) {
            resolvedAccent.copy(alpha = if (isDark) 0.20f else 0.12f)
        } else {
            if (isDark) Color(0xFF0E1528).copy(alpha = 0.78f) else Color(0xFFE7EFFA).copy(alpha = 0.90f)
        },
        animationSpec = tween(animMs),
        label = "pillBgBottom"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            resolvedAccent.copy(alpha = 0.85f)
        } else if (accentColor != null) {
            accentColor.copy(alpha = 0.42f)
        } else {
            if (isDark) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        },
        animationSpec = tween(animMs),
        label = "pillBorder"
    )

    Row(
        modifier = modifier
            .shadow(elevation = if (selected) 3.dp else 1.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)), CircleShape)
            .border(0.85.dp, borderColor, CircleShape)
            .clickable {
                feedback.selection()
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) resolvedAccent else (accentColor ?: MaterialTheme.colorScheme.onSurfaceVariant),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LiquidGlassSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}
