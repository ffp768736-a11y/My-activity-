package com.example.features.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.features.music.model.MusicTrack
import com.example.features.music.model.PlaybackUiState
import com.example.features.music.model.RepeatModeOption
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MusicPlayerController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var currentQueueTracks: List<MusicTrack> = emptyList()
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null

    init {
        connectService()
        observeBridge()
    }

    private fun observeBridge() {
        scope.launch {
            MusicSessionBridge.audioSessionId.collect { sid ->
                _playbackState.update { it.copy(audioSessionId = sid) }
            }
        }
    }

    private fun connectService() {
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            val mc = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = mc
            mc.addListener(playerListener)
            syncFromPlayer(mc)
            startPositionPoller()
        }, ContextCompat.getMainExecutor(context))
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val mc = controller ?: return
            _playbackState.update {
                it.copy(
                    isPlaying = isPlaying,
                    activePlayingSeconds = if (isPlaying) it.activePlayingSeconds else 0
                )
            }
            syncFromPlayer(mc)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val mc = controller ?: return
            syncFromPlayer(mc)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val mc = controller ?: return
            syncFromPlayer(mc)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _playbackState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            val mapped = when (repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                else -> RepeatModeOption.OFF
            }
            _playbackState.update { it.copy(repeatMode = mapped) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    lastError = "Playback failed: ${error.errorCodeName}"
                )
            }
        }
    }

    private fun syncFromPlayer(mc: MediaController) {
        val idx = mc.currentMediaItemIndex
        val activeId = mc.currentMediaItem?.mediaId
        val matchedTrack = currentQueueTracks.firstOrNull { it.id == activeId }
            ?: currentQueueTracks.getOrNull(idx)
        val dur = mc.duration.takeIf { it > 0L } ?: matchedTrack?.durationMs ?: 0L
        _playbackState.update {
            it.copy(
                currentTrack = matchedTrack,
                queue = currentQueueTracks,
                currentIndex = if (matchedTrack != null) currentQueueTracks.indexOf(matchedTrack) else -1,
                isPlaying = mc.isPlaying,
                positionMs = mc.currentPosition.coerceAtLeast(0L),
                durationMs = dur,
                shuffleEnabled = mc.shuffleModeEnabled
            )
        }
    }

    private fun startPositionPoller() {
        positionJob?.cancel()
        positionJob = scope.launch {
            var tickAccumMs = 0L
            while (isActive) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    tickAccumMs += 250L
                    val addSec = if (tickAccumMs >= 1000L) {
                        tickAccumMs -= 1000L
                        1
                    } else 0
                    val dur = mc.duration.takeIf { it > 0L } ?: _playbackState.value.durationMs
                    _playbackState.update {
                        it.copy(
                            positionMs = mc.currentPosition.coerceAtLeast(0L),
                            durationMs = dur,
                            activePlayingSeconds = it.activePlayingSeconds + addSec
                        )
                    }
                } else {
                    tickAccumMs = 0L
                }
                delay(250L)
            }
        }
    }

    fun playQueue(tracks: List<MusicTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, tracks.lastIndex)
        currentQueueTracks = tracks
        val mc = controller
        if (mc == null) {
            _playbackState.update {
                it.copy(lastError = "Connecting audio service, tap again in a moment")
            }
            connectService()
            return
        }

        val mediaItems = tracks.map { track ->
            val metadata = MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .apply {
                    track.artworkUriString?.let { setArtworkUri(Uri.parse(it)) }
                }
                .setExtras(Bundle().apply { putString("folderName", track.folderName) })
                .build()

            MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(Uri.parse(track.uriString))
                .setMediaMetadata(metadata)
                .build()
        }

        mc.setMediaItems(mediaItems, safeIdx, 0L)
        mc.prepare()
        mc.play()
        _playbackState.update {
            it.copy(
                currentTrack = tracks[safeIdx],
                queue = tracks,
                currentIndex = safeIdx,
                activePlayingSeconds = 0,
                lastError = null
            )
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.mediaItemCount == 0 && currentQueueTracks.isNotEmpty()) {
                playQueue(currentQueueTracks, 0)
            } else {
                mc.play()
            }
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun skipNext() {
        val mc = controller ?: return
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
            mc.play()
        }
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3000L) {
            mc.seekTo(0L)
        } else if (mc.hasPreviousMediaItem()) {
            mc.seekToPreviousMediaItem()
            mc.play()
        } else {
            mc.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        mc.seekTo(positionMs.coerceAtLeast(0L))
        _playbackState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        val safePitch = pitch.coerceIn(0.5f, 2.0f)
        controller?.playbackParameters = PlaybackParameters(safeSpeed, safePitch)
        MusicSessionBridge.effectsController.updateSpeedPitchState(safeSpeed, safePitch)
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _playbackState.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        sleepTimerJob = scope.launch {
            var remaining = minutes * 60
            while (remaining > 0 && isActive) {
                _playbackState.update { it.copy(sleepTimerRemainingSec = remaining) }
                delay(1000L)
                remaining--
            }
            if (isActive) {
                controller?.pause()
                _playbackState.update { it.copy(sleepTimerRemainingSec = null) }
            }
        }
    }

    fun clearError() {
        _playbackState.update { it.copy(lastError = null) }
    }

    fun release() {
        positionJob?.cancel()
        sleepTimerJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
    }
}
