package com.example.features.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassConfig
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import kotlin.math.roundToInt

enum class RgbTargetMode(val label: String) {
    BORDER_PRIMARY("Border Color"),
    BORDER_SECONDARY("Border Gradient"),
    APP_ACCENT("App Accent"),
    PER_CARD("Per-Card Border")
}

private val INDIVIDUAL_CARD_TARGETS = listOf(
    "music_unified_player" to "Music Player Panel",
    "music_visualizer" to "Music Visualizer",
    "home_clock" to "Home Clock",
    "home_pulse" to "Home Pulse",
    "act_summary" to "Activity Pills",
    "fin_overview" to "Finance Summary",
    "diary_editor" to "Diary Editor",
    "ai_coach" to "AI Coach",
    "apps_mini_player" to "Apps Mini Player",
    "tool_calc" to "Tools Calculator"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BorderCustomizationCard(
    draft: LiquidGlassConfig,
    onUpdateDraft: (LiquidGlassConfig) -> Unit
) {
    var targetMode by remember { mutableStateOf(RgbTargetMode.BORDER_PRIMARY) }
    var selectedCardId by remember { mutableStateOf(INDIVIDUAL_CARD_TARGETS.first().first) }

    val activeHex = when (targetMode) {
        RgbTargetMode.BORDER_PRIMARY -> draft.borderColorHex
        RgbTargetMode.BORDER_SECONDARY -> draft.borderSecondaryHex
        RgbTargetMode.APP_ACCENT -> draft.accentHex
        RgbTargetMode.PER_CARD -> draft.cardBorderOverrides[selectedCardId] ?: draft.borderColorHex
    }

    LiquidGlassCard(modifier = Modifier.testTag("appearance_border_customization_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BorderStyle,
                    contentDescription = null,
                    tint = parseHexColor(draft.borderColorHex, MaterialTheme.colorScheme.primary)
                )
                Column {
                    Text(
                        text = "RGB Borders & Neon Glow",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Customize global borders, gradients, thickness, opacity & per-card colors",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Target selector pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RgbTargetMode.entries.forEach { mode ->
                    LiquidGlassPill(
                        label = mode.label,
                        selected = targetMode == mode,
                        onClick = { targetMode = mode }
                    )
                }
            }

            if (targetMode == RgbTargetMode.PER_CARD) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Select Card to Customize", style = MaterialTheme.typography.labelLarge)
                        if (draft.cardBorderOverrides.isNotEmpty()) {
                            Text(
                                text = "Reset All (${draft.cardBorderOverrides.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        onUpdateDraft(draft.copy(cardBorderOverrides = emptyMap()))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(INDIVIDUAL_CARD_TARGETS, key = { it.first }) { (cardId, label) ->
                            val overrideHex = draft.cardBorderOverrides[cardId]
                            val selected = selectedCardId == cardId
                            val badgeColor = overrideHex?.let { parseHexColor(it, draft.borderColor) }
                            LiquidGlassPill(
                                label = if (overrideHex != null) "$label • Custom" else label,
                                selected = selected,
                                onClick = { selectedCardId = cardId },
                                accentColor = badgeColor
                            )
                        }
                    }

                    val hasOverride = draft.cardBorderOverrides.containsKey(selectedCardId)
                    if (hasOverride) {
                        OutlinedButton(
                            onClick = {
                                onUpdateDraft(
                                    draft.copy(cardBorderOverrides = draft.cardBorderOverrides - selectedCardId)
                                )
                            },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Selected Card to Global Border")
                        }
                    }
                }
            }

            // Interactive RGB Picker & Spectrum Bar
            RgbColorPickerPanel(
                selectedHex = activeHex,
                title = when (targetMode) {
                    RgbTargetMode.BORDER_PRIMARY -> "Primary Border RGB Color"
                    RgbTargetMode.BORDER_SECONDARY -> "Gradient Border End RGB Color"
                    RgbTargetMode.APP_ACCENT -> "Global App Accent RGB Color"
                    RgbTargetMode.PER_CARD -> {
                        val cardLabel = INDIVIDUAL_CARD_TARGETS.firstOrNull { it.first == selectedCardId }?.second ?: selectedCardId
                        "Custom Border for $cardLabel"
                    }
                },
                onHexChanged = { newHex ->
                    val next = when (targetMode) {
                        RgbTargetMode.BORDER_PRIMARY -> draft.copy(
                            borderColorHex = newHex,
                            isMinimalMode = false
                        )
                        RgbTargetMode.BORDER_SECONDARY -> draft.copy(
                            borderSecondaryHex = newHex,
                            borderGradientEnabled = true,
                            isMinimalMode = false
                        )
                        RgbTargetMode.APP_ACCENT -> draft.copy(
                            accentHex = newHex
                        )
                        RgbTargetMode.PER_CARD -> draft.copy(
                            cardBorderOverrides = draft.cardBorderOverrides + (selectedCardId to newHex)
                        )
                    }
                    onUpdateDraft(next)
                }
            )

            // Border Style Pills
            Text("Border Style", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "NEON_GLOW" to "Neon Glow",
                    "GRADIENT_PRISM" to "Gradient Prism",
                    "SUBTLE_GLASS" to "Subtle Glass",
                    "SOLID_CRISP" to "Solid Crisp"
                ).forEach { (styleKey, label) ->
                    LiquidGlassPill(
                        label = label,
                        selected = draft.borderStyle == styleKey,
                        onClick = {
                            onUpdateDraft(
                                draft.copy(
                                    borderStyle = styleKey,
                                    borderGradientEnabled = styleKey == "GRADIENT_PRISM" || styleKey == "NEON_GLOW"
                                )
                            )
                        }
                    )
                }
            }

            // Gradient toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gradient Border Blending", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "Blend primary & secondary RGB colors along card edges",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = draft.borderGradientEnabled,
                    onCheckedChange = { onUpdateDraft(draft.copy(borderGradientEnabled = it)) }
                )
            }

            // Thickness Slider
            BorderMetricSlider(
                label = "Border Thickness",
                valueText = String.format("%.1fdp", draft.borderThicknessDp),
                value = draft.borderThicknessDp,
                range = 0.5f..4.0f,
                onValueChange = { onUpdateDraft(draft.copy(borderThicknessDp = it)) }
            )

            // Opacity Slider
            BorderMetricSlider(
                label = "Border Opacity",
                valueText = "${(draft.borderOpacity * 100).roundToInt()}%",
                value = draft.borderOpacity,
                range = 0.05f..1.0f,
                onValueChange = { onUpdateDraft(draft.copy(borderOpacity = it)) }
            )

            // Glow Intensity Slider
            BorderMetricSlider(
                label = "Border Neon Glow",
                valueText = "${(draft.borderGlowIntensity * 100).roundToInt()}%",
                value = draft.borderGlowIntensity,
                range = 0f..1f,
                onValueChange = { onUpdateDraft(draft.copy(borderGlowIntensity = it)) }
            )
        }
    }
}

@Composable
private fun BorderMetricSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
