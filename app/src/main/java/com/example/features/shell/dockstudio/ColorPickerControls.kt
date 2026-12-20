package com.example.features.shell.dockstudio

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.ColorConverter
import com.example.core.designsystem.parseHexColor
import kotlin.math.roundToInt

val DOCK_COLOR_PALETTES: List<Pair<String, List<String>>> = listOf(
    "Neon Cyberpunk" to listOf("#00F5FF", "#8B5CF6", "#EC4899", "#34D399"),
    "Solar Sunset" to listOf("#F97316", "#FACC15", "#FB7185", "#A855F7"),
    "Ocean Aurora" to listOf("#38BDF8", "#10B981", "#6366F1", "#22D3EE"),
    "Minimal Mono" to listOf("#F8FAFC", "#CBD5E1", "#64748B", "#0F172A")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockColorPickerDialog(
    title: String,
    initialHex: String,
    initialOpacity: Float = 1f,
    showOpacitySlider: Boolean = false,
    onConfirm: (hex: String, opacity: Float) -> Unit,
    onDismiss: () -> Unit
) {
    val initialRgb = remember(initialHex) { ColorConverter.hexToRgb(initialHex) }
    val initialHsv = remember(initialHex) {
        ColorConverter.rgbToHsv(initialRgb.red, initialRgb.green, initialRgb.blue)
    }

    var hue by remember(initialHex) { mutableFloatStateOf(initialHsv.hue) }
    var sat by remember(initialHex) { mutableFloatStateOf(initialHsv.saturation) }
    var value by remember(initialHex) { mutableFloatStateOf(initialHsv.value) }
    var opacity by remember(initialOpacity) { mutableFloatStateOf(initialOpacity.coerceIn(0f, 1f)) }
    var hexInput by remember(initialHex) { mutableStateOf(ColorConverter.rgbToHex(initialRgb.red, initialRgb.green, initialRgb.blue)) }

    val currentHex = ColorConverter.hsvToHex(hue, sat, value)
    val currentColor = parseHexColor(currentHex, Color.Cyan)
    val currentRgb = ColorConverter.hexToRgb(currentHex)

    fun syncFromHsv(newHue: Float = hue, newSat: Float = sat, newVal: Float = value) {
        hue = newHue.coerceIn(0f, 360f)
        sat = newSat.coerceIn(0f, 1f)
        value = newVal.coerceIn(0f, 1f)
        hexInput = ColorConverter.hsvToHex(hue, sat, value)
    }

    val materialYouSwatches = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.primaryContainer
        ).map { color ->
            String.format("#%06X", 0xFFFFFF and color.toArgb())
        }
    } else emptyList()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live preview bar + HEX code
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(currentColor.copy(alpha = opacity))
                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            val cleaned = raw.trim()
                            if (cleaned.matches(Regex("^#?[0-9A-Fa-f]{6}$"))) {
                                val normalized = if (cleaned.startsWith("#")) cleaned else "#$cleaned"
                                val parsed = ColorConverter.hexToRgb(normalized)
                                val hsv = ColorConverter.rgbToHsv(parsed.red, parsed.green, parsed.blue)
                                hue = hsv.hue
                                sat = hsv.saturation
                                value = hsv.value
                            }
                        },
                        label = { Text("HEX Color") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("color_picker_hex_input")
                    )
                }

                // Interactive Saturation / Value pad
                val huePureColor = Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val s = (offset.x / size.width).coerceIn(0f, 1f)
                                val v = 1f - (offset.y / size.height).coerceIn(0f, 1f)
                                syncFromHsv(newSat = s, newVal = v)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val s = (change.position.x / size.width).coerceIn(0f, 1f)
                                val v = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                                syncFromHsv(newSat = s, newVal = v)
                            }
                        }
                ) {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color.White, huePureColor))
                    )
                    drawRect(
                        brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
                    )
                    val cx = sat.coerceIn(0f, 1f) * size.width
                    val cy = (1f - value.coerceIn(0f, 1f)) * size.height
                    drawCircle(
                        color = Color.White,
                        radius = 10.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                // Hue Slider
                Text("Hue (${hue.roundToInt()}°)", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = hue,
                    onValueChange = { syncFromHsv(newHue = it) },
                    valueRange = 0f..360f
                )

                // R, G, B fine sliders
                Text(
                    "RGB (${currentRgb.red}, ${currentRgb.green}, ${currentRgb.blue})",
                    style = MaterialTheme.typography.labelSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("R ${currentRgb.red}", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFB7185))
                        Slider(
                            value = currentRgb.red.toFloat(),
                            onValueChange = { r ->
                                val hsv = ColorConverter.rgbToHsv(r.roundToInt(), currentRgb.green, currentRgb.blue)
                                syncFromHsv(hsv.hue, hsv.saturation, hsv.value)
                            },
                            valueRange = 0f..255f
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("G ${currentRgb.green}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                        Slider(
                            value = currentRgb.green.toFloat(),
                            onValueChange = { g ->
                                val hsv = ColorConverter.rgbToHsv(currentRgb.red, g.roundToInt(), currentRgb.blue)
                                syncFromHsv(hsv.hue, hsv.saturation, hsv.value)
                            },
                            valueRange = 0f..255f
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("B ${currentRgb.blue}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8))
                        Slider(
                            value = currentRgb.blue.toFloat(),
                            onValueChange = { b ->
                                val hsv = ColorConverter.rgbToHsv(currentRgb.red, currentRgb.green, b.roundToInt())
                                syncFromHsv(hsv.hue, hsv.saturation, hsv.value)
                            },
                            valueRange = 0f..255f
                        )
                    }
                }

                if (showOpacitySlider) {
                    Text("Opacity (${(opacity * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = opacity,
                        onValueChange = { opacity = it.coerceIn(0f, 1f) },
                        valueRange = 0f..1f
                    )
                }

                if (materialYouSwatches.isNotEmpty()) {
                    Text("Material You Dynamic", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        materialYouSwatches.forEach { hex ->
                            SwatchDot(hex = hex, selected = currentHex.equals(hex, true)) {
                                val rgb = ColorConverter.hexToRgb(hex)
                                val hsv = ColorConverter.rgbToHsv(rgb.red, rgb.green, rgb.blue)
                                syncFromHsv(hsv.hue, hsv.saturation, hsv.value)
                            }
                        }
                    }
                }

                DOCK_COLOR_PALETTES.forEach { (paletteName, hexes) ->
                    Text(paletteName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        hexes.forEach { hex ->
                            SwatchDot(hex = hex, selected = currentHex.equals(hex, true)) {
                                val rgb = ColorConverter.hexToRgb(hex)
                                val hsv = ColorConverter.rgbToHsv(rgb.red, rgb.green, rgb.blue)
                                syncFromHsv(hsv.hue, hsv.saturation, hsv.value)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(currentHex, opacity) },
                modifier = Modifier.testTag("color_picker_confirm_btn")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SwatchDot(
    hex: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = parseHexColor(hex, Color.Cyan)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(if (selected) 2.5.dp else 1.dp, Color.White, CircleShape)
            .clickable(onClick = onClick)
    )
}
