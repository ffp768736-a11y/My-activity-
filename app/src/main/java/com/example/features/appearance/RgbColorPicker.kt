package com.example.features.appearance

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.ColorConverter
import com.example.core.designsystem.isValidHexColor
import com.example.core.designsystem.parseHexColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

private val QUICK_RGB_SWATCHES = listOf(
    "#22D3EE", // Cyber Cyan
    "#8B5CF6", // Electric Violet
    "#FF2E93", // Neon Pink
    "#34D399", // Mint Neon
    "#FBBF24", // Solar Gold
    "#3B82F6", // Electric Blue
    "#FB7185", // Rose Blush
    "#F97316", // Amber Blaze
    "#FFFFFF", // Pure White
    "#94A3B8"  // Cool Slate
)

@Composable
fun RgbColorPickerPanel(
    selectedHex: String,
    onHexChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Interactive RGB Color Picker"
) {
    val rgb = remember(selectedHex) { ColorConverter.hexToRgb(selectedHex) }
    val hsv = remember(rgb) { ColorConverter.rgbToHsv(rgb.red, rgb.green, rgb.blue) }

    var hue by remember { mutableFloatStateOf(hsv.hue) }
    var sat by remember { mutableFloatStateOf(hsv.saturation) }
    var bri by remember { mutableFloatStateOf(hsv.value) }
    var hexInput by remember(selectedHex) { mutableStateOf(selectedHex.uppercase()) }

    LaunchedEffect(selectedHex) {
        val parsed = ColorConverter.hexToRgb(selectedHex)
        val parsedHsv = ColorConverter.rgbToHsv(parsed.red, parsed.green, parsed.blue)
        hue = parsedHsv.hue
        sat = parsedHsv.saturation
        bri = parsedHsv.value
        hexInput = selectedHex.uppercase()
    }

    val liveColor = parseHexColor(selectedHex, Color(0xFF22D3EE))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "R:${rgb.red}  G:${rgb.green}  B:${rgb.blue}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(liveColor)
                    .border(2.dp, Color.White.copy(alpha = 0.75f), CircleShape)
            )
        }

        // Interactive Rainbow Hue Color-Selection Bar
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Spectrum Color Bar",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SpectrumColorBar(
                hue = hue,
                onHueChange = { newHue ->
                    hue = newHue
                    val nextSat = if (sat < 0.08f) 0.85f else sat
                    val nextBri = if (bri < 0.12f) 0.95f else bri
                    sat = nextSat
                    bri = nextBri
                    onHexChanged(ColorConverter.hsvToHex(newHue, nextSat, nextBri))
                }
            )
        }

        // Saturation & Brightness Tone Bar
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Saturation", style = MaterialTheme.typography.labelSmall)
                    Text("${(sat * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = liveColor)
                }
                Slider(
                    value = sat,
                    onValueChange = { s ->
                        sat = s
                        onHexChanged(ColorConverter.hsvToHex(hue, s, bri))
                    },
                    valueRange = 0f..1f
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Brightness", style = MaterialTheme.typography.labelSmall)
                    Text("${(bri * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = liveColor)
                }
                Slider(
                    value = bri,
                    onValueChange = { b ->
                        bri = b
                        onHexChanged(ColorConverter.hsvToHex(hue, sat, b))
                    },
                    valueRange = 0f..1f
                )
            }
        }

        // Dedicated R / G / B Sliders (0..255)
        RgbChannelSlider(
            label = "Red (R)",
            value = rgb.red,
            channelColor = Color(0xFFEF4444),
            onValueChange = { r -> onHexChanged(ColorConverter.rgbToHex(r, rgb.green, rgb.blue)) },
            tag = "rgb_slider_red"
        )
        RgbChannelSlider(
            label = "Green (G)",
            value = rgb.green,
            channelColor = Color(0xFF22C55E),
            onValueChange = { g -> onHexChanged(ColorConverter.rgbToHex(rgb.red, g, rgb.blue)) },
            tag = "rgb_slider_green"
        )
        RgbChannelSlider(
            label = "Blue (B)",
            value = rgb.blue,
            channelColor = Color(0xFF3B82F6),
            onValueChange = { b -> onHexChanged(ColorConverter.rgbToHex(rgb.red, rgb.green, b)) },
            tag = "rgb_slider_blue"
        )

        // HEX Input + Quick Swatches
        OutlinedTextField(
            value = hexInput,
            onValueChange = { typed ->
                hexInput = typed
                if (isValidHexColor(typed)) {
                    val normalized = if (typed.startsWith("#")) typed.uppercase() else "#${typed.uppercase()}"
                    onHexChanged(normalized)
                }
            },
            label = { Text("HEX Color Code") },
            placeholder = { Text("#22D3EE") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rgb_hex_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(QUICK_RGB_SWATCHES) { hex ->
                val c = parseHexColor(hex, Color.Cyan)
                val isSelected = selectedHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onHexChanged(hex) }
                )
            }
        }
    }
}

@Composable
private fun SpectrumColorBar(
    hue: Float,
    onHueChange: (Float) -> Unit
) {
    val rainbowColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onHueChange(fraction * 360f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onHueChange(fraction * 360f)
                }
            }
            .testTag("rgb_spectrum_bar")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val radius = size.height / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(rainbowColors),
                cornerRadius = CornerRadius(radius, radius)
            )
            val thumbX = ((hue / 360f).coerceIn(0f, 1f)) * size.width
            val maxX = (size.width - radius).coerceAtLeast(radius)
            val thumbCenter = Offset(thumbX.coerceIn(radius, maxX), size.height / 2f)
            drawCircle(
                color = Color.White,
                radius = radius - 3f,
                center = thumbCenter,
                style = Stroke(width = 3.5f)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = radius - 6f,
                center = thumbCenter,
                style = Stroke(width = 1.5f)
            )
        }
    }
}

@Composable
private fun RgbChannelSlider(
    label: String,
    value: Int,
    channelColor: Color,
    onValueChange: (Int) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.width(68.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = channelColor,
                activeTrackColor = channelColor,
                inactiveTrackColor = channelColor.copy(alpha = 0.22f)
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(tag)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = value.toString().padStart(3, ' '),
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = channelColor,
            modifier = Modifier.width(32.dp)
        )
    }
}
