package com.example.core.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.SoundEffectConstants
import android.view.View
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
data class FeedbackConfig(
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: Float = 0.7f, // 0.1f..1.0f
    val hapticStyle: String = "CRISP", // CRISP, SOFT, DEEP
    val clickSoundsEnabled: Boolean = false,
    val clickSoundVolume: Float = 0.5f, // 0.05f..1.0f
    val clickSoundStyle: String = "GLASS" // GLASS, TICK, POP, CHIME, SYSTEM
)

class FeedbackManager(
    private val context: Context,
    private val rootViewProvider: () -> View? = { null }
) {
    @Volatile
    var config: FeedbackConfig = FeedbackConfig()

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val audioManager: AudioManager? by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    private val glassClickPcm: ShortArray by lazy { generateDampedClickPcm(freqHz = 1550.0, ms = 14, decay = 260.0) }
    private val crispTickPcm: ShortArray by lazy { generateDampedClickPcm(freqHz = 2400.0, ms = 10, decay = 340.0) }
    private val softPopPcm: ShortArray by lazy { generateDampedClickPcm(freqHz = 920.0, ms = 16, decay = 220.0) }
    private val chimePcm: ShortArray by lazy { generateChimePcm() }

    private var soundPool: SoundPool? = null
    private val loadedSoundIds = mutableMapOf<String, Int>()
    private val readySoundIds = mutableSetOf<Int>()

    private var lastFeedbackMs: Long = 0L
    private var lastCrownTickMs: Long = 0L

    private fun ensureSoundPoolInitialized() {
        if (soundPool != null) return
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(3)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) readySoundIds.add(sampleId)
            }
            val packs = mapOf(
                "GLASS" to glassClickPcm,
                "TICK" to crispTickPcm,
                "POP" to softPopPcm,
                "CHIME" to chimePcm
            )
            packs.forEach { (key, pcm) ->
                val wavFile = File(context.cacheDir, "dock_sfx_${key.lowercase()}.wav")
                if (!wavFile.exists()) writePcmWav(wavFile, pcm, 22050)
                val sid = pool.load(wavFile.absolutePath, 1)
                if (sid > 0) loadedSoundIds[key] = sid
            }
            soundPool = pool
        }
    }

    fun tap() = trigger(durationMs = 14L, ampScale = 0.65f, playSound = true, primitive = PRIMITIVE_CLICK)

    fun selection() = trigger(durationMs = 18L, ampScale = 0.75f, playSound = true, primitive = PRIMITIVE_TICK)

    fun toggle() = trigger(durationMs = 22L, ampScale = 0.85f, playSound = true, primitive = PRIMITIVE_CLICK)

    fun longPress() = trigger(durationMs = 36L, ampScale = 1.0f, playSound = false, primitive = PRIMITIVE_THUD)

    fun confirm() = trigger(durationMs = 28L, ampScale = 0.95f, playSound = true, primitive = PRIMITIVE_CLICK)

    /**
     * Ultra-crisp rotary/scrub tick feedback for dock scrubbing and fine sliders.
     */
    fun crownTick() {
        val now = System.currentTimeMillis()
        if (now - lastCrownTickMs < 24L) return
        lastCrownTickMs = now
        val cfg = config
        if (cfg.hapticsEnabled) {
            vibrateOnce(baseDurationMs = 9L, ampScale = 0.45f, cfg = cfg, primitive = PRIMITIVE_TICK)
        }
        if (cfg.clickSoundsEnabled && !isDeviceMutedOrVibrateOnly()) {
            playClick(cfg.copy(clickSoundStyle = "TICK", clickSoundVolume = (cfg.clickSoundVolume * 0.65f).coerceIn(0.05f, 1f)))
        }
    }

    private fun trigger(durationMs: Long, ampScale: Float, playSound: Boolean, primitive: Int) {
        val now = System.currentTimeMillis()
        if (now - lastFeedbackMs < 35L) return
        lastFeedbackMs = now

        val cfg = config
        if (cfg.hapticsEnabled) {
            vibrateOnce(durationMs, ampScale, cfg, primitive)
        }
        if (playSound && cfg.clickSoundsEnabled && !isDeviceMutedOrVibrateOnly()) {
            playClick(cfg)
        }
    }

    private fun isDeviceMutedOrVibrateOnly(): Boolean {
        val ringer = runCatching { audioManager?.ringerMode }.getOrNull()
        return ringer == AudioManager.RINGER_MODE_SILENT || ringer == AudioManager.RINGER_MODE_VIBRATE
    }

    private fun vibrateOnce(baseDurationMs: Long, ampScale: Float, cfg: FeedbackConfig, primitive: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        val styleMult = when (cfg.hapticStyle) {
            "SOFT" -> 0.7f
            "DEEP" -> 1.25f
            else -> 1.0f
        }
        val effectiveScale = (cfg.hapticIntensity * ampScale * styleMult).coerceIn(0.08f, 1.0f)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val mappedPrimitive = when {
                    cfg.hapticStyle == "DEEP" -> VibrationEffect.Composition.PRIMITIVE_THUD
                    primitive == PRIMITIVE_TICK -> VibrationEffect.Composition.PRIMITIVE_TICK
                    primitive == PRIMITIVE_THUD -> VibrationEffect.Composition.PRIMITIVE_THUD
                    else -> VibrationEffect.Composition.PRIMITIVE_CLICK
                }
                val supported = runCatching { vib.areAllPrimitivesSupported(mappedPrimitive) }.getOrDefault(false)
                if (supported) {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(mappedPrimitive, effectiveScale)
                        .compose()
                    vib.vibrate(effect)
                    return
                }
            }

            val duration = (baseDurationMs * styleMult).toLong().coerceIn(8L, 60L)
            val amplitude = (255 * cfg.hapticIntensity * ampScale).toInt().coerceIn(1, 255)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(duration, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(duration)
            }
        } catch (_: Exception) {
        }
    }

    private fun playClick(cfg: FeedbackConfig) {
        try {
            val vol = cfg.clickSoundVolume.coerceIn(0.05f, 1.0f)
            if (cfg.clickSoundStyle == "SYSTEM") {
                val view = rootViewProvider()
                if (view != null) {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                } else {
                    audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, vol)
                }
                return
            }

            ensureSoundPoolInitialized()
            val normalizedStyle = when (cfg.clickSoundStyle) {
                "TICK", "PULSE" -> "TICK"
                "POP" -> "POP"
                "CHIME" -> "CHIME"
                else -> "GLASS"
            }
            val pool = soundPool
            val sid = loadedSoundIds[normalizedStyle]
            if (pool != null && sid != null && readySoundIds.contains(sid)) {
                pool.play(sid, vol, vol, 1, 0, 1f)
                return
            }

            val pcm = when (normalizedStyle) {
                "TICK" -> crispTickPcm
                "POP" -> softPopPcm
                "CHIME" -> chimePcm
                else -> glassClickPcm
            }
            playStaticPcm(pcm, vol)
        } catch (_: Exception) {
        }
    }

    private fun playStaticPcm(samples: ShortArray, volume: Float) {
        val sampleRate = 22050
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()

        track.write(samples, 0, samples.size)
        track.setVolume(volume)
        track.setNotificationMarkerPosition(samples.size)
        track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(t: AudioTrack?) {
                runCatching { t?.release() }
            }
            override fun onPeriodicNotification(t: AudioTrack?) {}
        })
        track.play()
    }

    private fun generateDampedClickPcm(freqHz: Double, ms: Int, decay: Double): ShortArray {
        val sampleRate = 22050
        val count = (sampleRate * ms / 1000).coerceAtLeast(64)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * decay)
            val wave = sin(2.0 * PI * freqHz * t) * env * 0.45
            (wave * Short.MAX_VALUE).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun generateChimePcm(): ShortArray {
        val sampleRate = 22050
        val count = (sampleRate * 28 / 1000).coerceAtLeast(128)
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 140.0)
            val wave = (sin(2.0 * PI * 1320.0 * t) * 0.6 + sin(2.0 * PI * 1980.0 * t) * 0.4) * env * 0.40
            (wave * Short.MAX_VALUE).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun writePcmWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }
        val body = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { body.putShort(it) }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(body.array())
        }
    }

    companion object {
        private const val PRIMITIVE_TICK = 1
        private const val PRIMITIVE_CLICK = 2
        private const val PRIMITIVE_THUD = 3
    }
}

val LocalFeedbackManager = staticCompositionLocalOf<FeedbackManager> {
    error("LocalFeedbackManager not provided")
}
