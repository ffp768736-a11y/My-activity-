package com.example.features.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import com.example.features.music.model.AudioEffectsSupport
import com.example.features.music.model.EqualizerBandState
import com.example.features.music.model.EqualizerPresetProfile
import com.example.features.music.model.EqualizerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Manages real Android AudioEffect hardware DSP engines (Equalizer, BassBoost, LoudnessEnhancer)
 * bound to the active ExoPlayer audioSessionId, reporting honest hardware-support flags.
 */
class AudioEffectsController {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var boundSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerUiState())
    val state: StateFlow<EqualizerUiState> = _state.asStateFlow()

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) {
            release()
            _state.update {
                it.copy(
                    support = AudioEffectsSupport(
                        equalizerSupported = false,
                        bassBoostSupported = false,
                        loudnessEnhancerSupported = false,
                        hardwareSessionId = 0,
                        statusNote = "Play an audio track to bind hardware EQ & Bass Boost"
                    )
                )
            }
            return
        }
        if (audioSessionId == boundSessionId && (equalizer != null || loudnessEnhancer != null)) {
            return
        }

        release()
        boundSessionId = audioSessionId

        var eqSupported = false
        var bassSupported = false
        var boostSupported = false
        val bands = mutableListOf<EqualizerBandState>()
        val presets = mutableListOf<String>()

        try {
            val eq = Equalizer(0, audioSessionId).apply {
                enabled = _state.value.enabled
            }
            equalizer = eq
            eqSupported = true

            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val numBands = eq.numberOfBands.toInt()
            val prevBands = _state.value.bands

            for (i in 0 until numBands) {
                val freqHz = eq.getCenterFreq(i.toShort()) / 1000
                val existingLevel = prevBands.getOrNull(i)?.levelMillibels?.coerceIn(minMb, maxMb)
                    ?: eq.getBandLevel(i.toShort()).toInt()
                eq.setBandLevel(i.toShort(), existingLevel.toShort())
                bands += EqualizerBandState(
                    bandIndex = i,
                    centerFreqHz = freqHz,
                    levelMillibels = existingLevel,
                    minMillibels = minMb,
                    maxMillibels = maxMb
                )
            }

            val numPresets = eq.numberOfPresets.toInt()
            for (p in 0 until numPresets) {
                presets += eq.getPresetName(p.toShort())
            }
        } catch (e: Exception) {
            Log.w(TAG, "Hardware Equalizer unsupported on session $audioSessionId: ${e.message}")
        }

        try {
            val bb = BassBoost(0, audioSessionId)
            if (bb.strengthSupported) {
                bb.setStrength(_state.value.bassBoostStrength.coerceIn(0, 1000).toShort())
                bb.enabled = _state.value.enabled && _state.value.bassBoostStrength > 0
                bassBoost = bb
                bassSupported = true
            } else {
                bb.release()
            }
        } catch (e: Exception) {
            Log.w(TAG, "BassBoost unsupported on session $audioSessionId: ${e.message}")
        }

        try {
            val le = LoudnessEnhancer(audioSessionId)
            loudnessEnhancer = le
            boostSupported = true
            applyVolumeBoostInternal(_state.value.volumeBoostPercent)
        } catch (e: Exception) {
            Log.w(TAG, "LoudnessEnhancer unsupported on session $audioSessionId: ${e.message}")
        }

        val note = buildString {
            append("Session #$audioSessionId • ")
            val supportedParts = buildList {
                if (eqSupported) add("EQ")
                if (bassSupported) add("BassBoost")
                if (boostSupported) add("VolumeBoost")
            }
            if (supportedParts.isEmpty()) {
                append("Device output does not expose hardware DSP effects")
            } else {
                append("Active DSP: ${supportedParts.joinToString(", ")}")
            }
        }

        _state.update { current ->
            current.copy(
                bands = if (bands.isNotEmpty()) bands else current.bands,
                hardwarePresets = if (presets.isNotEmpty()) presets else current.hardwarePresets,
                support = AudioEffectsSupport(
                    equalizerSupported = eqSupported,
                    bassBoostSupported = bassSupported,
                    loudnessEnhancerSupported = boostSupported,
                    hardwareSessionId = audioSessionId,
                    statusNote = note
                )
            )
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && _state.value.bassBoostStrength > 0 }
        _state.update { it.copy(enabled = enabled) }
        applyVolumeBoostInternal(_state.value.volumeBoostPercent)
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val currentBands = _state.value.bands.toMutableList()
        val band = currentBands.getOrNull(bandIndex) ?: return
        val clamped = levelMb.coerceIn(band.minMillibels, band.maxMillibels)
        runCatching { equalizer?.setBandLevel(bandIndex.toShort(), clamped.toShort()) }
        currentBands[bandIndex] = band.copy(levelMillibels = clamped)
        _state.update { it.copy(bands = currentBands, selectedHardwarePresetIndex = -1) }
    }

    fun applyHardwarePreset(presetIndex: Int) {
        val eq = equalizer ?: return
        runCatching {
            eq.usePreset(presetIndex.toShort())
            val numBands = eq.numberOfBands.toInt()
            val updated = _state.value.bands.mapIndexed { idx, band ->
                if (idx < numBands) {
                    band.copy(levelMillibels = eq.getBandLevel(idx.toShort()).toInt())
                } else band
            }
            _state.update {
                it.copy(
                    bands = updated,
                    selectedHardwarePresetIndex = presetIndex,
                    enabled = true
                )
            }
            eq.enabled = true
        }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.setStrength(clamped.toShort())
            bassBoost?.enabled = _state.value.enabled && clamped > 0
        }
        _state.update { it.copy(bassBoostStrength = clamped) }
    }

    fun setVolumeBoostPercent(percent: Int) {
        val clamped = percent.coerceIn(100, 200)
        applyVolumeBoostInternal(clamped)
        _state.update { it.copy(volumeBoostPercent = clamped) }
    }

    private fun applyVolumeBoostInternal(percent: Int) {
        val le = loudnessEnhancer ?: return
        val clamped = percent.coerceIn(100, 200)
        // Map 100%..200% to 0..1000 millibels (safe hardware-bounded loudness boost without digital clipping)
        val gainMb = if (!_state.value.enabled || clamped <= 100) {
            0
        } else {
            (((clamped - 100) / 100f) * 1000f).roundToInt()
        }
        runCatching {
            le.setTargetGain(gainMb)
            le.enabled = gainMb > 0
        }
    }

    fun updateSpeedPitchState(speed: Float, pitch: Float) {
        _state.update {
            it.copy(
                playbackSpeed = speed.coerceIn(0.5f, 2.0f),
                playbackPitch = pitch.coerceIn(0.5f, 2.0f)
            )
        }
    }

    fun setSavedProfiles(profiles: List<EqualizerPresetProfile>) {
        _state.update { it.copy(savedProfiles = profiles) }
    }

    fun applySavedProfile(profile: EqualizerPresetProfile) {
        val updatedBands = _state.value.bands.mapIndexed { index, band ->
            val targetLevel = profile.bandLevelsMb.getOrElse(index) { band.levelMillibels }
                .coerceIn(band.minMillibels, band.maxMillibels)
            runCatching { equalizer?.setBandLevel(index.toShort(), targetLevel.toShort()) }
            band.copy(levelMillibels = targetLevel)
        }
        _state.update {
            it.copy(
                bands = updatedBands,
                selectedHardwarePresetIndex = -1,
                enabled = true
            )
        }
        runCatching { equalizer?.enabled = true }
        setBassBoost(profile.bassBoostStrength)
        setVolumeBoostPercent(profile.volumeBoostPercent)
    }

    fun resetFlat() {
        val flatBands = _state.value.bands.mapIndexed { idx, band ->
            runCatching { equalizer?.setBandLevel(idx.toShort(), 0) }
            band.copy(levelMillibels = 0)
        }
        setBassBoost(0)
        setVolumeBoostPercent(100)
        _state.update {
            it.copy(
                bands = flatBands,
                selectedHardwarePresetIndex = -1
            )
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        boundSessionId = 0
    }

    companion object {
        private const val TAG = "AudioEffectsController"
    }
}
