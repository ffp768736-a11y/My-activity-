package com.example.features.visualizer.audio

import com.example.features.visualizer.model.AudioSourceStatus
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.features.visualizer.model.VisualizerSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object FftProcessor {

    /**
     * Computes real-valued magnitude spectrum from a power-of-two PCM frame using Cooley-Tukey Radix-2 FFT.
     */
    fun computeMagnitudeSpectrum(pcmSamples: ShortArray): FloatArray {
        val n = Integer.highestOneBit(pcmSamples.size.coerceAtLeast(256))
        val real = FloatArray(n)
        val imag = FloatArray(n)

        // Apply Hann window to eliminate spectral leakage
        val denom = (n - 1).coerceAtLeast(1)
        for (i in 0 until n) {
            val window = (0.5 * (1.0 - cos(2.0 * PI * i / denom))).toFloat()
            real[i] = (pcmSamples[i] / 32768f) * window
        }

        fftInPlace(real, imag)

        val half = n / 2
        val magnitudes = FloatArray(half)
        val scale = 2.0f / n
        for (k in 0 until half) {
            magnitudes[k] = hypot(real[k], imag[k]) * scale
        }
        return magnitudes
    }

    private fun fftInPlace(real: FloatArray, imag: FloatArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val angle = -2.0 * PI / len
            val wLenReal = cos(angle).toFloat()
            val wLenImag = sin(angle).toFloat()
            var i = 0
            while (i < n) {
                var wReal = 1f
                var wImag = 0f
                val halfLen = len / 2
                for (k in 0 until halfLen) {
                    val uReal = real[i + k]
                    val uImag = imag[i + k]
                    val vReal = real[i + k + halfLen] * wReal - imag[i + k + halfLen] * wImag
                    val vImag = real[i + k + halfLen] * wImag + imag[i + k + halfLen] * wReal
                    real[i + k] = uReal + vReal
                    imag[i + k] = uImag + vImag
                    real[i + k + halfLen] = uReal - vReal
                    imag[i + k + halfLen] = uImag - vImag

                    val nextWReal = wReal * wLenReal - wImag * wLenImag
                    wImag = wReal * wLenImag + wImag * wLenReal
                    wReal = nextWReal
                }
                i += len
            }
            len = len shl 1
        }
    }

    fun fromAndroidVisualizerFft(
        fftBytes: ByteArray,
        waveformBytes: ByteArray?,
        settings: VisualizerSettings,
        previousBands: FloatArray,
        rollingBassAvg: Float,
        sourceStatus: AudioSourceStatus,
        statusDetail: String
    ): Pair<AudioSpectrumFrame, Float> {
        val binCount = (fftBytes.size / 2).coerceAtLeast(1)
        val magnitudes = FloatArray(binCount)
        // Android Visualizer FFT layout: index 0 = DC real, index 1 = Nyquist real, pairs (2k, 2k+1) = (Re, Im)
        magnitudes[0] = kotlin.math.abs(fftBytes[0].toInt()).toFloat() / 128f
        for (k in 1 until binCount) {
            val re = fftBytes[2 * k].toFloat()
            val im = fftBytes[2 * k + 1].toFloat()
            magnitudes[k] = (hypot(re, im) / 128f)
        }

        val waveform = if (waveformBytes != null && waveformBytes.isNotEmpty()) {
            downsampleWaveformUnsignedBytes(waveformBytes, 64)
        } else {
            List(64) { 0f }
        }

        return mapMagnitudesToFrame(
            magnitudes = magnitudes,
            waveform = waveform,
            sampleRate = 44100,
            settings = settings,
            previousBands = previousBands,
            rollingBassAvg = rollingBassAvg,
            gainMultiplier = 1.65f,
            sourceStatus = sourceStatus,
            statusDetail = statusDetail
        )
    }

    fun fromMicrophonePcm(
        pcmSamples: ShortArray,
        sampleRate: Int,
        settings: VisualizerSettings,
        previousBands: FloatArray,
        rollingBassAvg: Float
    ): Pair<AudioSpectrumFrame, Float> {
        val magnitudes = computeMagnitudeSpectrum(pcmSamples)
        val waveform = downsampleWaveformShorts(pcmSamples, 64)
        return mapMagnitudesToFrame(
            magnitudes = magnitudes,
            waveform = waveform,
            sampleRate = sampleRate,
            settings = settings,
            previousBands = previousBands,
            rollingBassAvg = rollingBassAvg,
            gainMultiplier = 6.5f,
            sourceStatus = AudioSourceStatus.ACTIVE_MICROPHONE_FFT,
            statusDetail = "Live Microphone Frequency Analysis (not recorded or saved)"
        )
    }

    private fun mapMagnitudesToFrame(
        magnitudes: FloatArray,
        waveform: List<Float>,
        sampleRate: Int,
        settings: VisualizerSettings,
        previousBands: FloatArray,
        rollingBassAvg: Float,
        gainMultiplier: Float,
        sourceStatus: AudioSourceStatus,
        statusDetail: String
    ): Pair<AudioSpectrumFrame, Float> {
        val targetCount = settings.barCount.coerceIn(16, 96)
        val nyquist = sampleRate / 2f
        val maxBin = magnitudes.size - 1
        val smooth = settings.smoothing.coerceIn(0.05f, 0.92f)
        val bands = FloatArray(targetCount)

        val minFreq = 32f
        val maxFreq = min(14000f, nyquist)
        val logRatio = ln(maxFreq / minFreq)

        var bassSum = 0f
        var bassCount = 0
        var midSum = 0f
        var midCount = 0
        var trebleSum = 0f
        var trebleCount = 0

        for (i in 0 until targetCount) {
            val t0 = i.toFloat() / targetCount
            val t1 = (i + 1).toFloat() / targetCount
            val f0 = minFreq * kotlin.math.exp(logRatio * t0)
            val f1 = minFreq * kotlin.math.exp(logRatio * t1)

            val bin0 = ((f0 / nyquist) * maxBin).toInt().coerceIn(0, maxBin)
            val bin1 = ((f1 / nyquist) * maxBin).toInt().coerceIn(bin0, maxBin)

            var peak = 0f
            var sum = 0f
            val span = (bin1 - bin0 + 1).coerceAtLeast(1)
            for (b in bin0..bin1) {
                val v = magnitudes[b]
                if (v > peak) peak = v
                sum += v
            }
            val avg = sum / span
            var raw = (peak * 0.65f + avg * 0.35f) * gainMultiplier * settings.sensitivity

            // Frequency-band weighting (Bass, Mid, Treble)
            val centerFreq = sqrt(f0 * f1)
            val eqWeight = when {
                centerFreq < 250f -> settings.bassResponse
                centerFreq < 2400f -> settings.midResponse * 1.15f
                else -> settings.trebleResponse * 1.35f
            }
            raw *= eqWeight

            // Perceptual compression curve
            val compressed = (1f - kotlin.math.exp(-raw * 1.35f)).pow(0.85f).coerceIn(0f, 1f)
            val prev = if (i < previousBands.size) previousBands[i] else 0f

            // Fast attack, fluid decay
            val smoothed = if (compressed > prev) {
                prev * (smooth * 0.35f) + compressed * (1f - smooth * 0.35f)
            } else {
                prev * smooth + compressed * (1f - smooth)
            }
            bands[i] = smoothed.coerceIn(0f, 1f)

            when {
                centerFreq < 250f -> {
                    bassSum += bands[i]
                    bassCount++
                }
                centerFreq < 2400f -> {
                    midSum += bands[i]
                    midCount++
                }
                else -> {
                    trebleSum += bands[i]
                    trebleCount++
                }
            }
        }

        val bass = if (bassCount > 0) bassSum / bassCount else 0f
        val mid = if (midCount > 0) midSum / midCount else 0f
        val treble = if (trebleCount > 0) trebleSum / trebleCount else 0f
        val overall = (bass * 0.45f + mid * 0.35f + treble * 0.20f).coerceIn(0f, 1f)

        val nextRollingBass = rollingBassAvg * 0.90f + bass * 0.10f
        val beatDelta = max(0f, bass - nextRollingBass * 1.12f)
        val beatPulse = (beatDelta * 3.8f + (if (bass > 0.68f) (bass - 0.68f) * 1.2f else 0f)).coerceIn(0f, 1f)

        return AudioSpectrumFrame(
            bands = bands.toList(),
            waveform = waveform,
            bassEnergy = bass,
            midEnergy = mid,
            trebleEnergy = treble,
            overallEnergy = overall,
            beatPulse = beatPulse,
            sourceStatus = sourceStatus,
            statusDetail = statusDetail
        ) to nextRollingBass
    }

    private fun downsampleWaveformUnsignedBytes(bytes: ByteArray, outSize: Int): List<Float> {
        val result = MutableList(outSize) { 0f }
        val step = max(1, bytes.size / outSize)
        for (i in 0 until outSize) {
            val idx = (i * step).coerceIn(0, bytes.lastIndex)
            val unsigned = bytes[idx].toInt() and 0xFF
            result[i] = ((unsigned - 128) / 128f).coerceIn(-1f, 1f)
        }
        return result
    }

    private fun downsampleWaveformShorts(samples: ShortArray, outSize: Int): List<Float> {
        val result = MutableList(outSize) { 0f }
        val step = max(1, samples.size / outSize)
        for (i in 0 until outSize) {
            val idx = (i * step).coerceIn(0, samples.lastIndex)
            result[i] = (samples[idx] / 32768f).coerceIn(-1f, 1f)
        }
        return result
    }
}
