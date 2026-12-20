package com.example.core.navigation.dock

import android.content.Context
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.navigation.DockPerformanceMode
import com.example.core.navigation.DockThemeMode
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.LiquidGlassBarStyle

@Immutable
data class ResolvedDockPalette(
    val isDarkGlass: Boolean,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val glassFill: Brush,
    val activeContentColor: Color,
    val inactiveContentColor: Color,
    val activePillFill: Color,
    val chipFill: Color,
    val restorePillBg: Color
)

@Immutable
data class DockRuntimeCapabilities(
    val effectivePerformanceMode: DockPerformanceMode,
    val isSystemBatterySaver: Boolean,
    val allowBackdropBlur: Boolean,
    val allowAgslRefraction: Boolean,
    val allowContinuousBorderAnim: Boolean,
    val allowTiltReflection: Boolean
)

fun resolveDockDarkMode(config: LiquidBarConfig, systemIsDark: Boolean): Boolean = when (config.dockThemeMode) {
    DockThemeMode.DARK -> true
    DockThemeMode.LIGHT -> false
    DockThemeMode.MINIMAL_BW -> systemIsDark
    DockThemeMode.SYSTEM -> systemIsDark
}

fun resolveDockCapabilities(
    config: LiquidBarConfig,
    isPowerSaveMode: Boolean,
    systemReduceMotion: Boolean
): DockRuntimeCapabilities {
    val effectiveMode = when {
        config.honorSystemBatterySaver && isPowerSaveMode -> DockPerformanceMode.BATTERY_SAVER
        else -> config.performanceMode
    }
    val reduceMotion = config.honorReduceMotion && systemReduceMotion
    return DockRuntimeCapabilities(
        effectivePerformanceMode = effectiveMode,
        isSystemBatterySaver = isPowerSaveMode,
        allowBackdropBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            effectiveMode != DockPerformanceMode.BATTERY_SAVER &&
            config.blurIntensity > 0.08f,
        allowAgslRefraction = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            effectiveMode == DockPerformanceMode.HIGH_QUALITY &&
            config.refractionEnabled &&
            !reduceMotion,
        allowContinuousBorderAnim = effectiveMode != DockPerformanceMode.BATTERY_SAVER && !reduceMotion,
        allowTiltReflection = config.tiltReflectionEnabled &&
            effectiveMode != DockPerformanceMode.BATTERY_SAVER &&
            !reduceMotion
    )
}

fun resolveDockPalette(
    config: LiquidBarConfig,
    systemIsDark: Boolean,
    colorScheme: ColorScheme,
    albumPrimaryOverride: Color? = null,
    albumSecondaryOverride: Color? = null
): ResolvedDockPalette {
    val isDark = resolveDockDarkMode(config, systemIsDark)
    val isMinimalBw = config.dockThemeMode == DockThemeMode.MINIMAL_BW

    val basePrimary = when {
        isMinimalBw -> if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
        albumPrimaryOverride != null && config.albumArtPaletteSync -> albumPrimaryOverride
        config.useMaterialYouDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> colorScheme.primary
        else -> config.primaryColor()
    }
    val baseSecondary = when {
        isMinimalBw -> if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)
        albumSecondaryOverride != null && config.albumArtPaletteSync -> albumSecondaryOverride
        config.useMaterialYouDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> colorScheme.tertiary
        else -> config.secondaryColor()
    }

    val alpha = config.transparency.coerceIn(0.35f, 0.98f)
    val topBase = when {
        isMinimalBw -> if (isDark) Color(0xFF0D0F14) else Color(0xFFF8FAFC)
        config.useMaterialYouDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            colorScheme.surfaceContainerHigh
        else -> when (config.glassStyle) {
            LiquidGlassBarStyle.CRYSTAL_FROST -> if (isDark) Color(0xFF1D2948) else Color(0xFFF8FAFC)
            LiquidGlassBarStyle.OBSIDIAN_MIRROR -> if (isDark) Color(0xFF080B14) else Color(0xFFE2E8F0)
            LiquidGlassBarStyle.AURORA_PRISM -> if (isDark) Color(0xFF121C3A) else Color(0xFFF1F5F9)
            LiquidGlassBarStyle.NEON_LIQUID -> if (isDark) Color(0xFF121A32) else Color(0xFFFFFFFF)
        }
    }
    val bottomBase = when {
        isMinimalBw -> if (isDark) Color(0xFF05070B) else Color(0xFFE2E8F0)
        config.useMaterialYouDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            colorScheme.surfaceContainer
        else -> when (config.glassStyle) {
            LiquidGlassBarStyle.CRYSTAL_FROST -> if (isDark) Color(0xFF101830) else Color(0xFFE2E8F0)
            LiquidGlassBarStyle.OBSIDIAN_MIRROR -> if (isDark) Color(0xFF03050B) else Color(0xFFCBD5E1)
            LiquidGlassBarStyle.AURORA_PRISM -> lerp(
                if (isDark) Color(0xFF0A1024) else Color(0xFFE8EEFA),
                baseSecondary,
                0.14f
            )
            LiquidGlassBarStyle.NEON_LIQUID -> if (isDark) Color(0xFF080D1D) else Color(0xFFF1F5F9)
        }
    }

    val tintedTop = lerp(topBase, basePrimary, if (isMinimalBw) 0f else if (isDark) 0.11f else 0.07f).copy(alpha = alpha)
    val tintedBottom = bottomBase.copy(alpha = (alpha + 0.06f).coerceAtMost(0.99f))
    val glassFill = if (config.useGradientFill && !isMinimalBw) {
        Brush.verticalGradient(listOf(tintedTop, tintedBottom))
    } else {
        SolidColor(tintedBottom)
    }

    // Contrast protection based on actual glass bottom luminance
    val bgLum = bottomBase.luminance()
    val useLightInk = if (config.contrastAutoProtect) bgLum < 0.44f else isDark

    val safeAccent = if (config.contrastAutoProtect) {
        if (useLightInk && basePrimary.luminance() < 0.28f) lerp(basePrimary, Color.White, 0.45f)
        else if (!useLightInk && basePrimary.luminance() > 0.65f) lerp(basePrimary, Color(0xFF0F172A), 0.55f)
        else basePrimary
    } else basePrimary

    val activeInk = if (useLightInk) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val inactiveInk = if (useLightInk) Color(0xFFCBD5E1).copy(alpha = 0.84f) else Color(0xFF334155).copy(alpha = 0.88f)
    val pillFill = safeAccent.copy(alpha = if (useLightInk) 0.24f else 0.17f)
    val chipFill = safeAccent.copy(alpha = if (useLightInk) 0.18f else 0.13f)

    return ResolvedDockPalette(
        isDarkGlass = useLightInk,
        primaryAccent = safeAccent,
        secondaryAccent = baseSecondary,
        glassFill = glassFill,
        activeContentColor = activeInk,
        inactiveContentColor = inactiveInk,
        activePillFill = pillFill,
        chipFill = chipFill,
        restorePillBg = bottomBase.copy(alpha = 0.92f)
    )
}

@Composable
fun rememberIsSystemPowerSaveMode(): Boolean {
    val context = LocalContext.current
    val powerManager = remember(context) { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    return remember(powerManager) {
        runCatching { powerManager?.isPowerSaveMode ?: false }.getOrDefault(false)
    }
}

/**
 * Low-rate foreground-only tilt listener (unregistering on ON_STOP/dispose) producing subtle
 * specular highlight shift (-1f..1f) for Liquid Glass tilt reflection.
 */
@Composable
fun rememberForegroundTiltOffset(enabled: Boolean): State<Offset> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val offsetState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(enabled, lifecycleOwner) {
        if (!enabled) {
            offsetState.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)

        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        val listener = object : SensorEventListener {
            private val rotMatrix = FloatArray(9)
            private val orientation = FloatArray(3)
            private var lastUpdateMs = 0L

            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                if (now - lastUpdateMs < 40L) return
                lastUpdateMs = now
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    SensorManager.getOrientation(rotMatrix, orientation)
                    val pitch = (orientation[1] / 0.9f).coerceIn(-1f, 1f)
                    val roll = (orientation[2] / 0.9f).coerceIn(-1f, 1f)
                    offsetState.value = Offset(roll, pitch)
                } else {
                    val gx = (event.values.getOrNull(0) ?: 0f) / 9.81f
                    val gy = (event.values.getOrNull(1) ?: 0f) / 9.81f
                    offsetState.value = Offset((-gx).coerceIn(-1f, 1f), gy.coerceIn(-1f, 1f))
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            runCatching {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
        }

        fun unregister() {
            runCatching { sensorManager.unregisterListener(listener) }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> unregister()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }

    return offsetState
}

/**
 * Subtle API 33+ AGSL rim specular dispersion applied exclusively to the glass background surface,
 * leaving foreground icons and labels crisp. Safely returns null if device GPU rejects the shader.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun createGlassRefractionRenderEffect(
    widthPx: Float,
    heightPx: Float,
    tiltX: Float,
    tiltY: Float,
    intensity: Float
): RenderEffect? {
    if (widthPx <= 8f || heightPx <= 8f || intensity <= 0.05f) return null
    return runCatching {
        val shader = RuntimeShader(AGSL_GLASS_RIM_SHADER)
        shader.setFloatUniform("uSize", widthPx, heightPx)
        shader.setFloatUniform("uTilt", tiltX, tiltY)
        shader.setFloatUniform("uStrength", intensity.coerceIn(0f, 1f))
        android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "uContent").asComposeRenderEffect()
    }.getOrNull()
}

private const val AGSL_GLASS_RIM_SHADER = """
uniform shader uContent;
uniform float2 uSize;
uniform float2 uTilt;
uniform float uStrength;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0));
    float2 centered = uv - float2(0.5);
    float edge = smoothstep(0.18, 0.50, length(centered));
    float2 offset = (centered * 3.2 + uTilt * 2.4) * edge * uStrength;
    half4 base = uContent.eval(fragCoord);
    half4 refracted = uContent.eval(fragCoord - offset);
    float sheen = clamp(0.5 + 0.5 * (centered.x * uTilt.x - centered.y * uTilt.y), 0.0, 1.0);
    half3 mixedRgb = mix(base.rgb, refracted.rgb, half(0.45 * uStrength));
    mixedRgb += half3(0.055 * edge * sheen * uStrength);
    return half4(mixedRgb, base.a);
}
"""
