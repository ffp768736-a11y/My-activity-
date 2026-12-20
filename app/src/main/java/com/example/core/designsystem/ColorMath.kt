package com.example.core.designsystem

import androidx.compose.ui.graphics.Color
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class RgbChannels(
    val red: Int,
    val green: Int,
    val blue: Int
)

data class HsvColor(
    val hue: Float,        // 0f..360f
    val saturation: Float, // 0f..1f
    val value: Float       // 0f..1f
)

object ColorConverter {
    fun hexToRgb(hex: String, fallback: RgbChannels = RgbChannels(34, 211, 238)): RgbChannels {
        val cleaned = hex.trim().removePrefix("#")
        val rgbHex = when (cleaned.length) {
            6 -> cleaned
            8 -> cleaned.substring(2)
            else -> return fallback
        }
        return runCatching {
            RgbChannels(
                red = rgbHex.substring(0, 2).toInt(16).coerceIn(0, 255),
                green = rgbHex.substring(2, 4).toInt(16).coerceIn(0, 255),
                blue = rgbHex.substring(4, 6).toInt(16).coerceIn(0, 255)
            )
        }.getOrDefault(fallback)
    }

    fun rgbToHex(r: Int, g: Int, b: Int): String =
        String.format(
            Locale.US,
            "#%02X%02X%02X",
            r.coerceIn(0, 255),
            g.coerceIn(0, 255),
            b.coerceIn(0, 255)
        )

    fun rgbToColor(r: Int, g: Int, b: Int, alpha: Float = 1f): Color =
        Color(
            red = r.coerceIn(0, 255) / 255f,
            green = g.coerceIn(0, 255) / 255f,
            blue = b.coerceIn(0, 255) / 255f,
            alpha = alpha.coerceIn(0f, 1f)
        )

    fun rgbToHsv(r: Int, g: Int, b: Int): HsvColor {
        val rf = r.coerceIn(0, 255) / 255f
        val gf = g.coerceIn(0, 255) / 255f
        val bf = b.coerceIn(0, 255) / 255f
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val delta = maxC - minC

        val hue = when {
            delta < 0.0001f -> 0f
            maxC == rf -> 60f * (((gf - bf) / delta) % 6f)
            maxC == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (maxC < 0.0001f) 0f else (delta / maxC).coerceIn(0f, 1f)
        return HsvColor(hue = hue.coerceIn(0f, 360f), saturation = sat, value = maxC.coerceIn(0f, 1f))
    }

    fun hsvToRgb(hue: Float, saturation: Float, value: Float): RgbChannels {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (rf, gf, bf) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return RgbChannels(
            red = ((rf + m) * 255f).roundToInt().coerceIn(0, 255),
            green = ((gf + m) * 255f).roundToInt().coerceIn(0, 255),
            blue = ((bf + m) * 255f).roundToInt().coerceIn(0, 255)
        )
    }

    fun hsvToHex(hue: Float, saturation: Float, value: Float): String {
        val rgb = hsvToRgb(hue, saturation, value)
        return rgbToHex(rgb.red, rgb.green, rgb.blue)
    }
}
