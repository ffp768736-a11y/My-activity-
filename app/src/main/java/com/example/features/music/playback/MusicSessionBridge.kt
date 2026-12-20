package com.example.features.music.playback

import com.example.features.music.model.ResolvedNowPlaying
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.features.visualizer.model.VisualizerSettings
import com.example.features.visualizer.model.VisualizerStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process bridge between MusicPlaybackService (ExoPlayer) and the Visualizer / AudioEffects layer.
 */
object MusicSessionBridge {
    val effectsController = AudioEffectsController()

    private val _audioSessionId = MutableStateFlow(0)
    val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

    private val _servicePlaying = MutableStateFlow(false)
    val servicePlaying: StateFlow<Boolean> = _servicePlaying.asStateFlow()

    fun onAudioSessionIdChanged(sessionId: Int) {
        _audioSessionId.value = sessionId
        effectsController.attachToAudioSession(sessionId)
    }

    fun onPlayingChanged(isPlaying: Boolean) {
        _servicePlaying.value = isPlaying
    }
}

data class MusicLiveWidgetSnapshot(
    val nowPlaying: ResolvedNowPlaying = ResolvedNowPlaying(),
    val spectrum: AudioSpectrumFrame = AudioSpectrumFrame(),
    val visualizerSettings: VisualizerSettings? = null,
    val activeVisualizerStyles: List<VisualizerStyle> = listOf(VisualizerStyle.LIQUID_RIVER)
)

object MusicLiveWidgetBridge {
    private val _state = MutableStateFlow(MusicLiveWidgetSnapshot())
    val state: StateFlow<MusicLiveWidgetSnapshot> = _state.asStateFlow()

    var onTogglePlayPause: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onOpenFullscreenVisualizer: (() -> Unit)? = null

    fun publish(
        nowPlaying: ResolvedNowPlaying,
        spectrum: AudioSpectrumFrame,
        visualizerSettings: VisualizerSettings,
        activeVisualizerStyles: List<VisualizerStyle> = visualizerSettings.resolveActiveStyles(emptyList())
    ) {
        _state.value = MusicLiveWidgetSnapshot(
            nowPlaying = nowPlaying,
            spectrum = spectrum,
            visualizerSettings = visualizerSettings,
            activeVisualizerStyles = activeVisualizerStyles
        )
    }

    fun triggerPlayPause() { onTogglePlayPause?.invoke() }
    fun triggerNext() { onNext?.invoke() }
    fun triggerPrev() { onPrevious?.invoke() }
    fun triggerOpenFullscreenVisualizer() { onOpenFullscreenVisualizer?.invoke() }
}
