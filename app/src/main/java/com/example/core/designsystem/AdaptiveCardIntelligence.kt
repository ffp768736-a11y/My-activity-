package com.example.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.feedback.LocalFeedbackManager

enum class CardDensityMode(val key: String, val label: String) {
    COMPACT("COMPACT", "Compact"),
    COMFORTABLE("COMFORTABLE", "Comfortable");

    companion object {
        fun fromKey(key: String?): CardDensityMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: COMPACT
    }
}

@Immutable
data class AdaptiveCardConfig(
    val densityMode: CardDensityMode = CardDensityMode.COMPACT,
    val isCompactWidth: Boolean = false,
    val isWideScreen: Boolean = false,
    val cardPaddingDp: Float = 12f,
    val itemSpacingDp: Float = 8f,
    val sectionGapDp: Float = 10f,
    val horizontalScreenPaddingDp: Float = 12f,
    val cornerRadiusScale: Float = 0.88f,
    val suggestedColumns: Int = 1
) {
    val cardPadding: Dp get() = cardPaddingDp.dp
    val itemSpacing: Dp get() = itemSpacingDp.dp
    val sectionGap: Dp get() = sectionGapDp.dp
    val horizontalScreenPadding: Dp get() = horizontalScreenPaddingDp.dp
}

val LocalAdaptiveCardConfig = staticCompositionLocalOf { AdaptiveCardConfig() }

fun resolveAdaptiveCardConfig(
    densityMode: CardDensityMode,
    availableWidthDp: Float
): AdaptiveCardConfig {
    val compactWidth = availableWidthDp < 370f
    val wide = availableWidthDp >= 600f
    val ultraWide = availableWidthDp >= 840f
    val cols = when {
        ultraWide -> 3
        wide -> 2
        else -> 1
    }
    return when (densityMode) {
        CardDensityMode.COMPACT -> AdaptiveCardConfig(
            densityMode = densityMode,
            isCompactWidth = compactWidth,
            isWideScreen = wide,
            cardPaddingDp = if (compactWidth) 10f else if (wide) 13f else 11.5f,
            itemSpacingDp = if (compactWidth) 6f else 8f,
            sectionGapDp = if (compactWidth) 8f else 9f,
            horizontalScreenPaddingDp = if (compactWidth) 10f else 14f,
            cornerRadiusScale = 0.85f,
            suggestedColumns = cols
        )
        CardDensityMode.COMFORTABLE -> AdaptiveCardConfig(
            densityMode = densityMode,
            isCompactWidth = compactWidth,
            isWideScreen = wide,
            cardPaddingDp = if (compactWidth) 12f else if (wide) 16f else 14f,
            itemSpacingDp = if (compactWidth) 8f else 10f,
            sectionGapDp = if (compactWidth) 10f else 12f,
            horizontalScreenPaddingDp = if (compactWidth) 12f else 16f,
            cornerRadiusScale = 0.96f,
            suggestedColumns = cols
        )
    }
}

@Composable
fun rememberAdaptiveCardConfig(
    densityKey: String,
    availableWidthDp: Float
): AdaptiveCardConfig {
    val mode = remember(densityKey) { CardDensityMode.fromKey(densityKey) }
    return remember(mode, availableWidthDp) {
        resolveAdaptiveCardConfig(mode, availableWidthDp)
    }
}

@Composable
fun AdaptiveExpandableCard(
    title: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    badgeText: String? = null,
    highlightColor: Color? = null,
    cardId: String? = null,
    content: @Composable () -> Unit
) {
    val adaptive = LocalAdaptiveCardConfig.current
    val feedback = LocalFeedbackManager.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220),
        label = "adaptive_chevron"
    )
    val accent = highlightColor ?: MaterialTheme.colorScheme.primary

    LiquidGlassCard(
        cardId = cardId,
        highlightColor = highlightColor,
        contentPadding = adaptive.cardPadding,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable(role = Role.Button) {
                        feedback.selection()
                        onToggleExpanded()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!badgeText.isNullOrBlank()) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accent,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(chevronRotation)
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(adaptive.itemSpacing))
                    content()
                }
            }
        }
    }
}
