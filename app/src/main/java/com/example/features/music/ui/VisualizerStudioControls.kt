package com.example.features.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.parseHexColor
import com.example.features.visualizer.model.VisualizerColorMode
import kotlin.math.roundToInt

@Composable
internal fun StudioSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = Color(0xFF00F5FF)
    )
}

@Composable
internal fun StudioGlassBlock(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        StudioSectionLabel(title)
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}

@Composable
internal fun StudioChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFF00F5FF)
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                if (selected) accent.copy(alpha = 0.22f)
                else Color.White.copy(alpha = 0.07f)
            )
            .border(
                width = 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.18f),
                shape = CircleShape
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) accent else Color.White
        )
    }
}

@Composable
internal fun StudioLabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    accent: Color = Color(0xFF00F5FF)
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFE2E8F0)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.18f)
            )
        )
    }
}

@Composable
internal fun RgbAndHexColorEditor(
    colorMode: VisualizerColorMode,
    primaryHex: String,
    secondaryHex: String,
    tertiaryHex: String,
    onPrimaryChange: (String) -> Unit,
    onSecondaryChange: (String) -> Unit,
    onTertiaryChange: (String) -> Unit
) {
    var activeChannel by remember { mutableIntStateOf(0) }
    val slotCount = if (colorMode == VisualizerColorMode.SINGLE_COLOR) 1 else 3
    val currentSlot = activeChannel.coerceIn(0, slotCount - 1)

    val activeHex = when (currentSlot) {
        0 -> primaryHex
        1 -> secondaryHex
        else -> tertiaryHex
    }
    val onHexUpdated: (String) -> Unit = when (currentSlot) {
        0 -> onPrimaryChange
        1 -> onSecondaryChange
        else -> onTertiaryChange
    }

    val parsedColor = parseHexColor(activeHex, Color(0xFF00F5FF))
    val argb = parsedColor.toArgb()
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (slotCount > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Primary", "Secondary", "Accent").forEachIndexed { idx, label ->
                    val swatchHex = when (idx) {
                        0 -> primaryHex
                        1 -> secondaryHex
                        else -> tertiaryHex
                    }
                    StudioChoicePill(
                        label = label,
                        selected = currentSlot == idx,
                        accent = parseHexColor(swatchHex, Color(0xFF00F5FF)),
                        onClick = { activeChannel = idx }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(parsedColor)
                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
            )
            OutlinedTextField(
                value = activeHex,
                onValueChange = { raw ->
                    val clean = raw.uppercase().take(9)
                    onHexUpdated(clean)
                },
                label = { Text("HEX Color") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        RgbChannelSlider("Red", r, Color(0xFFFB7185)) { newR ->
            onHexUpdated(String.format("#%02X%02X%02X", newR, g, b))
        }
        RgbChannelSlider("Green", g, Color(0xFF34D399)) { newG ->
            onHexUpdated(String.format("#%02X%02X%02X", r, newG, b))
        }
        RgbChannelSlider("Blue", b, Color(0xFF38BDF8)) { newB ->
            onHexUpdated(String.format("#%02X%02X%02X", r, g, newB))
        }
    }
}

@Composable
private fun RgbChannelSlider(
    channelName: String,
    value: Int,
    tint: Color,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$channelName: $value",
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.weight(0.28f)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            ),
            modifier = Modifier.weight(0.72f).height(26.dp)
        )
    }
}
