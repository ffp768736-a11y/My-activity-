package com.example.features.visualizer.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.Visualizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.features.visualizer.model.AudioSourceStatus
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.features.visualizer.model.VisualizerSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Captures real frequency data from either the active ExoPlayer audio session (android.media.audiofx.Visualizer)
 * or live microphone input (AudioRecord, analyze-only in RAM, never recorded or saved).
 * Never generates random or fake beat animations.
 */
class RealAudioVisualizerEngine(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _spectrum = MutableStateFlow(AudioSpectrumFrame())
    val spectrum: StateFlow<AudioSpectrumFrame> = _spectrum.asStateFlow()

    private var androidVisualizer: Visualizer? = null
    private var micJob: Job? = null
    private var audioRecord: AudioRecord? = null
    @Volatile
    private var micLoopActive: Boolean = false

    @Volatile
    private var currentSettings: VisualizerSettings = VisualizerSettings()
    private var smoothedBands: FloatArray = FloatArray(96)
    @Volatile
    private var rollingBassAvg: Float = 0.05f
    private var activeAudioSessionId: Int = 0
    @Volatile
    private var isPlaybackActive: Boolean = false

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun updateSettings(settings: VisualizerSettings) {
        val micChanged = settings.useMicrophoneMode != currentSettings.useMicrophoneMode
        currentSettings = settings
        if (micChanged) {
            restartCapture()
        } else if (!isPlaybackActive && !settings.useMicrophoneMode) {
            // Keep bar count in sync while idle without generating fake movement
            _spectrum.value = AudioSpectrumFrame(
                bands = List(settings.barCount.coerceIn(16, 96)) { 0f },
                waveform = List(64) { 0f },
                sourceStatus = AudioSourceStatus.IDLE,
                statusDetail = "Play a track or switch to Microphone mode for live audio reactivity"
            )
        }
    }

    fun updatePlaybackSession(audioSessionId: Int, isPlaying: Boolean) {
        val sessionChanged = audioSessionId != activeAudioSessionId
        val playingChanged = isPlaying != isPlaybackActive
        activeAudioSessionId = audioSessionId
        isPlaybackActive = isPlaying

        if (!currentSettings.useMicrophoneMode && (sessionChanged || playingChanged)) {
            restartCapture()
        }
    }

    @Synchronized
    fun restartCapture() {
        stopAll()
        val settings = currentSettings
        if (settings.useMicrophoneMode) {
            startMicrophoneCapture()
            return
        }

        if (!isPlaybackActive || activeAudioSessionId <= 0) {
            smoothedBands = FloatArray(96)
            rollingBassAvg = 0.05f
            _spectrum.value = AudioSpectrumFrame(
                bands = List(settings.barCount.coerceIn(16, 96)) { 0f },
                waveform = List(64) { 0f },
                sourceStatus = AudioSourceStatus.IDLE,
                statusDetail = "Paused — play music or enable Microphone mode"
            )
            return
        }

        startPlaybackSessionVisualizer(activeAudioSessionId)
    }

    private fun startPlaybackSessionVisualizer(sessionId: Int) {
        try {
            val captureSizes = Visualizer.getCaptureSizeRange()
            if (captureSizes == null || captureSizes.size < 2) {
                _spectrum.value = AudioSpectrumFrame(
                    bands = List(currentSettings.barCount.coerceIn(16, 96)) { 0f },
                    sourceStatus = AudioSourceStatus.UNAVAILABLE,
                    statusDetail = "Audio FFT capture range unavailable on this device"
                )
                return
            }
            val desiredCaptureSize = captureSizes[1].coerceAtMost(1024).coerceAtLeast(captureSizes[0])
            val vis = Visualizer(sessionId).apply {
                captureSize = desiredCaptureSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int
                        ) {
                            // Combined in FFT callback
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int
                        ) {
                            if (fft == null || !isPlaybackActive) return
                            try {
                                val wf = ByteArray(desiredCaptureSize)
                                val gotWave = try {
                                    visualizer?.getWaveForm(wf) == Visualizer.SUCCESS
                                } catch (_: Exception) {
                                    false
                                }
                                val (frame, nextAvg) = FftProcessor.fromAndroidVisualizerFft(
                                    fftBytes = fft,
                                    waveformBytes = if (gotWave) wf else null,
                                    settings = currentSettings,
                                    previousBands = smoothedBands,
                                    rollingBassAvg = rollingBassAvg,
                                    sourceStatus = AudioSourceStatus.ACTIVE_PLAYBACK_FFT,
                                    statusDetail = "Live Playback FFT (Session #$sessionId)"
                                )
                                rollingBassAvg = nextAvg
                                frame.bands.forEachIndexed { idx, v ->
                                    if (idx < smoothedBands.size) smoothedBands[idx] = v
                                }
                                _spectrum.value = frame
                            } catch (e: Exception) {
                                Log.w(TAG, "Ignoring transient Visualizer FFT callback error", e)
                            }
                        }
                    },
                    Visualizer.getMaxCaptureRate().coerceAtMost(40_000),
                    false,
                    true
                )
                enabled = true
            }
            androidVisualizer = vis
        } catch (se: SecurityException) {
            Log.w(TAG, "Playback Visualizer requires RECORD_AUDIO on this device", se)
            _spectrum.value = AudioSpectrumFrame(
                bands = List(currentSettings.barCount.coerceIn(16, 96)) { 0f },
                sourceStatus = AudioSourceStatus.PERMISSION_NEEDED,
                statusDetail = "Grant audio permission to read live frequency spectrum, or use Microphone mode"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unable to attach Android Visualizer to session $sessionId", e)
            _spectrum.value = AudioSpectrumFrame(
                bands = List(currentSettings.barCount.coerceIn(16, 96)) { 0f },
                sourceStatus = AudioSourceStatus.UNAVAILABLE,
                statusDetail = "Direct audio FFT unavailable on this output; Microphone mode supported"
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startMicrophoneCapture() {
        if (!hasRecordAudioPermission()) {
            _spectrum.value = AudioSpectrumFrame(
                bands = List(currentSettings.barCount.coerceIn(16, 96)) { 0f },
                sourceStatus = AudioSourceStatus.PERMISSION_NEEDED,
                statusDetail = "Microphone permission required for real-time ambient audio visualization"
            )
            return
        }

        val sampleRate = 44100
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            _spectrum.value = AudioSpectrumFrame(
                bands = List(currentSettings.barCount.coerceIn(16, 96)) { 0f },
                sourceStatus = AudioSourceStatus.UNAVAILABLE,
                statusDetail = "Microphone audio input unsupported on this device"
            )
            return
        }

        val frameSize = 1024
        val bufferSize = maxOf(minBuf, frameSize * 4)

        try {
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                _spectrum.value = AudioSpectrumFrame(
                    bands = List(currentSettings.barCount.coerceIn(16, 96)) { 0f },
                    sourceStatus = AudioSourceStatus.UNAVAILABLE,
                    statusDetail = "Microphone hardware failed to initialize"
                )
                return
            }

            audioRecord = recorder
            recorder.startRecording()
            micLoopActive = true

            micJob = scope.launch(Dispatchers.Default) {
                val pcmBuffer = ShortArray(frameSize)
                try {
                    while (isActive && micLoopActive && currentSettings.useMicrophoneMode) {
                        val readCount = try {
                            recorder.read(pcmBuffer, 0, frameSize)
                        } catch (_: Exception) {
                            break
                        }
                        if (readCount > 0) {
                            val (frame, nextAvg) = FftProcessor.fromMicrophonePcm(
                                pcmSamples = pcmBuffer,
                                sampleRate = sampleRate,
                                settings = currentSettings,
                                previousBands = smoothedBands,
                                rollingBassAvg = rollingBassAvg
                            )
                            rollingBassAvg = nextAvg
                            frame.bands.forEachIndexed { idx, v ->
                                if (idx < smoothedBands.size) smoothedBands[idx] = v
                            }
                            _spectrum.value = frame
                        } else if (readCount < 0) {
                            break
                        } else {
                            delay(16L)
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Microphone visualizer loop stopped due to error", e)
                } finally {
                    // Release exclusively inside the reader coroutine so release() never races with read()
                    try {
                        if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                            recorder.stop()
                        }
                    } catch (_: Exception) {
                    }
                    try {
                        recorder.release()
                    } catch (_: Exception) {
                    }
                    if (audioRecord === recorder) {
                        audioRecord = null
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start microphone FFT analysis", e)
            stopAll()
            _spectrum.value = AudioSpectrumFrame(
                bands = List(currentSettings.barCount.coerceIn(16, 96)) { 0f },
                sourceStatus = AudioSourceStatus.UNAVAILABLE,
                statusDetail = "Microphone unavailable: ${e.localizedMessage ?: "error"}"
            )
        }
    }

    @Synchronized
    fun stopAll() {
        try {
            androidVisualizer?.enabled = false
            androidVisualizer?.release()
        } catch (_: Exception) {
        } finally {
            androidVisualizer = null
        }

        micLoopActive = false
        val runningJob = micJob
        micJob = null
        runningJob?.cancel()

        val rec = audioRecord
        audioRecord = null
        if (rec != null) {
            try {
                // Calling stop() unblocks any in-flight read() cleanly; release() runs in micJob's finally block
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
            } catch (_: Exception) {
            }
            if (runningJob == null || !runningJob.isActive) {
                try {
                    rec.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    companion object {
        private const val TAG = "RealVisualizerEngine"
    }
}
