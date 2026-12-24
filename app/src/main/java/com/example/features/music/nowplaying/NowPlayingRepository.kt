package com.example.features.music.nowplaying

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.example.features.music.model.ExternalMediaSessionInfo
import com.example.features.music.model.ExternalQueueItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NowPlayingBridge {
    private val _pulse = MutableStateFlow(0L)
    val pulse: StateFlow<Long> = _pulse.asStateFlow()

    fun notifyUpdated() {
        _pulse.value = System.currentTimeMillis()
    }
}

class NowPlayingRepository(private val context: Context) {

    private val _hasNotificationAccess = MutableStateFlow(isNotificationListenerEnabled())
    val hasNotificationAccess: StateFlow<Boolean> = _hasNotificationAccess.asStateFlow()

    private val _externalSession = MutableStateFlow<ExternalMediaSessionInfo?>(null)
    val externalSession: StateFlow<ExternalMediaSessionInfo?> = _externalSession.asStateFlow()

    private val _externalArtwork = MutableStateFlow<Bitmap?>(null)
    val externalArtwork: StateFlow<Bitmap?> = _externalArtwork.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeController: MediaController? = null
    private var activeSessionsListenerRegistered = false

    private val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        handleControllersSnapshot(controllers.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            syncFromController(activeController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            syncFromController(activeController)
        }

        override fun onQueueChanged(queue: MutableList<MediaSession.QueueItem>?) {
            syncFromController(activeController)
        }

        override fun onQueueTitleChanged(title: CharSequence?) {
            syncFromController(activeController)
        }

        override fun onSessionDestroyed() {
            detachCallback()
            refreshExternalSessions()
        }
    }

    private fun isNotificationListenerEnabled(): Boolean {
        return runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }.getOrDefault(false)
    }

    fun checkNotificationAccess(): Boolean {
        val enabled = isNotificationListenerEnabled()
        _hasNotificationAccess.value = enabled
        return enabled
    }

    fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun detachCallback() {
        activeController?.let { prev ->
            runCatching { prev.unregisterCallback(controllerCallback) }
        }
        activeController = null
    }

    private fun ensureActiveSessionsListenerRegistered(manager: MediaSessionManager, component: ComponentName) {
        if (!activeSessionsListenerRegistered) {
            runCatching {
                manager.addOnActiveSessionsChangedListener(activeSessionsListener, component, mainHandler)
                activeSessionsListenerRegistered = true
            }
        }
    }

    private fun unregisterActiveSessionsListener() {
        if (activeSessionsListenerRegistered) {
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            runCatching { manager?.removeOnActiveSessionsChangedListener(activeSessionsListener) }
            activeSessionsListenerRegistered = false
        }
    }

    fun refreshExternalSessions(): ExternalMediaSessionInfo? {
        if (!checkNotificationAccess()) {
            unregisterActiveSessionsListener()
            detachCallback()
            _externalSession.value = null
            _externalArtwork.value = null
            return null
        }

        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return _externalSession.value
        val component = ComponentName(context, ExternalMediaListenerService::class.java)
        ensureActiveSessionsListenerRegistered(manager, component)
        val controllers = runCatching { manager.getActiveSessions(component) }.getOrNull().orEmpty()
        return handleControllersSnapshot(controllers)
    }

    private fun handleControllersSnapshot(controllers: List<MediaController>): ExternalMediaSessionInfo? {
        val externalCandidates = controllers.filter { it.packageName != context.packageName }
        // Select only active / buffering / paused external controllers; ignore stopped, error, or none states
        val external = externalCandidates.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING ||
                it.playbackState?.state == PlaybackState.STATE_FAST_FORWARDING ||
                it.playbackState?.state == PlaybackState.STATE_REWINDING
        } ?: externalCandidates.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_BUFFERING ||
                it.playbackState?.state == PlaybackState.STATE_CONNECTING
        } ?: externalCandidates.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PAUSED
        }

        if (external?.sessionToken != activeController?.sessionToken) {
            detachCallback()
            activeController = external
            if (external != null) {
                runCatching { external.registerCallback(controllerCallback, mainHandler) }
            }
        } else {
            activeController = external
        }

        return syncFromController(external)
    }

    private fun syncFromController(external: MediaController?): ExternalMediaSessionInfo? {
        if (external == null) {
            _externalSession.value = null
            _externalArtwork.value = null
            return null
        }

        val pb = external.playbackState
        val pbState = pb?.state
        // When external playback stops or clears, restore the existing Music Player mode cleanly
        if (pbState == PlaybackState.STATE_STOPPED ||
            pbState == PlaybackState.STATE_NONE ||
            pbState == PlaybackState.STATE_ERROR
        ) {
            _externalSession.value = null
            _externalArtwork.value = null
            return null
        }

        val meta = external.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeIf { it.isNotBlank() }
            ?: "Active External Media"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.takeIf { it.isNotBlank() }
            ?: "External Player"
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val art = listOfNotNull(
            runCatching { meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) }.getOrNull(),
            runCatching { meta?.getBitmap(MediaMetadata.METADATA_KEY_ART) }.getOrNull(),
            runCatching { meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON) }.getOrNull()
        ).firstOrNull { !it.isRecycled }
        val artUri = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?.takeIf { it.isNotBlank() }
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ART_URI)?.takeIf { it.isNotBlank() }
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)?.takeIf { it.isNotBlank() }

        val appLabel = runCatching {
            val ai = context.packageManager.getApplicationInfo(external.packageName, 0)
            context.packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(external.packageName)

        val isPlaying = pbState == PlaybackState.STATE_PLAYING ||
            pbState == PlaybackState.STATE_BUFFERING ||
            pbState == PlaybackState.STATE_FAST_FORWARDING ||
            pbState == PlaybackState.STATE_REWINDING
        val basePosition = pb?.position?.coerceAtLeast(0L) ?: 0L
        val livePosition = if (pbState == PlaybackState.STATE_PLAYING && pb.lastPositionUpdateTime > 0L) {
            val elapsedMs = (SystemClock.elapsedRealtime() - pb.lastPositionUpdateTime).coerceAtLeast(0L)
            val speed = pb.playbackSpeed.takeIf { it > 0f } ?: 1f
            val extrapolated = basePosition + (elapsedMs * speed).toLong()
            if (duration > 0L) extrapolated.coerceIn(0L, duration) else extrapolated
        } else {
            if (duration > 0L) basePosition.coerceIn(0L, duration) else basePosition
        }

        val pbActions = pb?.actions ?: 0L
        val canSeek = (pbActions and PlaybackState.ACTION_SEEK_TO) != 0L && duration > 0L

        val mappedQueue = runCatching {
            external.queue.orEmpty().take(100).mapNotNull { item ->
                val desc = item.description ?: return@mapNotNull null
                val qTitle = desc.title?.toString()?.trim().orEmpty()
                val qSub = desc.subtitle?.toString()?.trim().orEmpty()
                val qDesc = desc.description?.toString()?.trim().orEmpty()
                if (qTitle.isBlank() && qSub.isBlank()) return@mapNotNull null
                ExternalQueueItem(
                    queueId = item.queueId,
                    title = qTitle.ifBlank { "Queued Track" },
                    artist = qSub.ifBlank { qDesc }.ifBlank { appLabel },
                    artworkUri = desc.iconUri?.toString()?.takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())

        val activeQueueId = pb?.activeQueueItemId ?: MediaSession.QueueItem.UNKNOWN_ID.toLong()
        val queueTitle = runCatching {
            external.queueTitle?.toString()?.trim()?.takeIf { it.isNotBlank() }
        }.getOrNull()

        val info = ExternalMediaSessionInfo(
            packageName = external.packageName,
            appLabel = appLabel,
            title = title,
            artist = artist,
            album = album,
            isPlaying = isPlaying,
            positionMs = livePosition,
            durationMs = duration,
            hasArtwork = art != null || !artUri.isNullOrBlank(),
            supportsSeek = canSeek,
            artworkUri = artUri,
            queue = mappedQueue,
            activeQueueItemId = activeQueueId,
            queueTitle = queueTitle
        )

        _externalArtwork.value = art
        _externalSession.value = info
        return info
    }

    fun togglePlayPause() {
        val ctrl = activeController ?: return
        val state = ctrl.playbackState?.state
        val isPlaying = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        runCatching {
            if (isPlaying) ctrl.transportControls.pause() else ctrl.transportControls.play()
        }
        refreshExternalSessions()
    }

    fun skipNext() {
        runCatching { activeController?.transportControls?.skipToNext() }
        refreshExternalSessions()
    }

    fun skipPrevious() {
        runCatching { activeController?.transportControls?.skipToPrevious() }
        refreshExternalSessions()
    }

    fun seekExternalTo(positionMs: Long) {
        val ctrl = activeController ?: return
        val actions = ctrl.playbackState?.actions ?: 0L
        if ((actions and PlaybackState.ACTION_SEEK_TO) != 0L) {
            runCatching { ctrl.transportControls.seekTo(positionMs.coerceAtLeast(0L)) }
            refreshExternalSessions()
        }
    }

    fun skipToQueueItem(queueId: Long) {
        val ctrl = activeController ?: return
        runCatching { ctrl.transportControls.skipToQueueItem(queueId) }
        refreshExternalSessions()
    }

    fun release() {
        unregisterActiveSessionsListener()
        detachCallback()
    }
}
