package com.example.features.music

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.features.music.data.OfflineMusicLibrary
import com.example.features.music.data.PersistedMusicState
import com.example.features.music.model.EqualizerPresetProfile
import com.example.features.music.model.EqualizerUiState
import com.example.features.music.model.ExternalMediaSessionInfo
import com.example.features.music.model.MusicSortOrder
import com.example.features.music.model.MusicStudioLayoutConfig
import com.example.features.music.model.MusicStudioTab
import com.example.features.music.model.MusicTrack
import com.example.features.music.model.PlaybackUiState
import com.example.features.music.model.ResolvedNowPlaying
import com.example.features.music.model.resolveActiveNowPlaying
import com.example.features.music.nowplaying.NowPlayingBridge
import com.example.features.music.nowplaying.NowPlayingRepository
import com.example.features.music.playback.MusicLiveWidgetBridge
import com.example.features.music.playback.MusicPlayerController
import com.example.features.music.playback.MusicSessionBridge
import com.example.features.visualizer.audio.RealAudioVisualizerEngine
import com.example.features.visualizer.data.VisualizerSettingsStore
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.features.visualizer.model.AutoMusicPlayerPolicy
import com.example.features.visualizer.model.EffectLayerConfig
import com.example.features.visualizer.model.VisualizerPlaybackMode
import com.example.features.visualizer.model.VisualizerSettings
import com.example.features.visualizer.model.VisualizerShuffleEngine
import com.example.features.visualizer.model.VisualizerShufflePool
import com.example.features.visualizer.model.VisualizerStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class MusicStudioUiState(
    val selectedTab: MusicStudioTab = MusicStudioTab.PLAYER,
    val tracks: List<MusicTrack> = emptyList(),
    val searchQuery: String = "",
    val selectedPlaylistId: String? = null,
    val showFavoritesOnly: Boolean = false,
    val isScanning: Boolean = false,
    val persistedState: PersistedMusicState = PersistedMusicState(),
    val playback: PlaybackUiState = PlaybackUiState(),
    val equalizer: EqualizerUiState = EqualizerUiState(),
    val visualizerSettings: VisualizerSettings = VisualizerSettings(),
    val activeShuffledStyles: List<VisualizerStyle> = listOf(VisualizerStyle.LIQUID_RIVER),
    val spectrum: AudioSpectrumFrame = AudioSpectrumFrame(),
    val isFullscreenVisualizerOpen: Boolean = false,
    val isVisualizerSettingsOpen: Boolean = false,
    val isQueueSheetOpen: Boolean = false,
    val hasRecordAudioPermission: Boolean = false,
    val hasReadAudioPermission: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val externalSession: ExternalMediaSessionInfo? = null,
    val externalArtwork: Bitmap? = null,
    val preferInternalSource: Boolean = false,
    val statusBanner: String? = null
) {
    val activeVisualizerStyles: List<VisualizerStyle>
        get() = visualizerSettings.resolveActiveStyles(activeShuffledStyles)

    val resolvedNowPlaying: ResolvedNowPlaying
        get() = resolveActiveNowPlaying(
            internalPlayback = playback,
            internalArtworkUri = resolvedArtworkUri(playback.currentTrack),
            externalSession = externalSession,
            externalBitmap = externalArtwork,
            preferInternalSource = preferInternalSource
        )

    val filteredTracks: List<MusicTrack>
        get() {
            val query = searchQuery.trim().lowercase()
            val favs = persistedState.favoriteTrackIds.toSet()
            val playlistTrackIds = selectedPlaylistId?.let { id ->
                persistedState.playlists.firstOrNull { it.id == id }?.trackIds?.toSet()
            }
            return tracks.filter { track ->
                val matchesFav = !showFavoritesOnly || favs.contains(track.id)
                val matchesPl = playlistTrackIds == null || playlistTrackIds.contains(track.id)
                val matchesQuery = query.isBlank() ||
                    track.title.lowercase().contains(query) ||
                    track.artist.lowercase().contains(query) ||
                    track.album.lowercase().contains(query) ||
                    track.folderName.lowercase().contains(query)
                matchesFav && matchesPl && matchesQuery
            }
        }

    fun resolvedArtworkUri(track: MusicTrack?): String? =
        track?.let { persistedState.customTrackArtworks[it.id] ?: it.artworkUriString }
}

class MusicStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val library = OfflineMusicLibrary(appContext)
    private val visualizerStore = VisualizerSettingsStore(appContext)
    private val playerController = MusicPlayerController(appContext, viewModelScope)
    private val visualizerEngine = RealAudioVisualizerEngine(appContext, viewModelScope)
    private val nowPlayingRepo = NowPlayingRepository(appContext)

    private val _localFlags = MutableStateFlow(LocalMusicUiFlags())
    private val lastInteractionAtMs = AtomicLong(System.currentTimeMillis())
    private var playbackActiveSinceMs: Long = 0L
    private var wasPlayingPreviously = false
    private var shuffleLoopJob: Job? = null

    fun recordScreenInteraction() {
        lastInteractionAtMs.set(System.currentTimeMillis())
    }

    private data class LocalMusicUiFlags(
        val selectedTab: MusicStudioTab = MusicStudioTab.PLAYER,
        val tracks: List<MusicTrack> = emptyList(),
        val searchQuery: String = "",
        val selectedPlaylistId: String? = null,
        val showFavoritesOnly: Boolean = false,
        val isScanning: Boolean = false,
        val activeShuffledStyles: List<VisualizerStyle> = listOf(VisualizerStyle.LIQUID_RIVER),
        val isFullscreenVisualizerOpen: Boolean = false,
        val isVisualizerSettingsOpen: Boolean = false,
        val isQueueSheetOpen: Boolean = false,
        val hasRecordAudioPermission: Boolean = false,
        val hasReadAudioPermission: Boolean = false,
        val preferInternalSource: Boolean = false,
        val statusBanner: String? = null
    )

    private val baseFlow = combine(
        _localFlags,
        library.persistedStateFlow,
        playerController.playbackState,
        MusicSessionBridge.effectsController.state,
        visualizerStore.settingsFlow
    ) { flags, persisted, playback, eq, visSettings ->
        MusicStudioUiState(
            selectedTab = flags.selectedTab,
            tracks = flags.tracks,
            searchQuery = flags.searchQuery,
            selectedPlaylistId = flags.selectedPlaylistId,
            showFavoritesOnly = flags.showFavoritesOnly,
            isScanning = flags.isScanning,
            persistedState = persisted,
            playback = playback,
            equalizer = eq,
            visualizerSettings = visSettings,
            activeShuffledStyles = flags.activeShuffledStyles,
            isFullscreenVisualizerOpen = flags.isFullscreenVisualizerOpen,
            isVisualizerSettingsOpen = flags.isVisualizerSettingsOpen,
            isQueueSheetOpen = flags.isQueueSheetOpen,
            hasRecordAudioPermission = flags.hasRecordAudioPermission,
            hasReadAudioPermission = flags.hasReadAudioPermission,
            preferInternalSource = flags.preferInternalSource,
            statusBanner = flags.statusBanner
        )
    }

    val uiState: StateFlow<MusicStudioUiState> = combine(
        baseFlow,
        visualizerEngine.spectrum,
        nowPlayingRepo.hasNotificationAccess,
        nowPlayingRepo.externalSession,
        nowPlayingRepo.externalArtwork
    ) { base, spectrum, hasNotif, extSession, extArt ->
        base.copy(
            spectrum = spectrum,
            hasNotificationAccess = hasNotif,
            externalSession = extSession,
            externalArtwork = extArt
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = MusicStudioUiState()
    )

    init {
        MusicLiveWidgetBridge.onTogglePlayPause = ::toggleActivePlayPause
        MusicLiveWidgetBridge.onNext = ::skipActiveNext
        MusicLiveWidgetBridge.onPrevious = ::skipActivePrevious
        MusicLiveWidgetBridge.onOpenFullscreenVisualizer = ::openFullscreenVisualizer

        refreshPermissions()
        refreshLibrary()
        observeVisualizerWiring()
        observeLibraryProfiles()
        observeNowPlaying()
        observeAutoShuffle()
        observeAutoFullscreenTimer()
    }

    private fun observeVisualizerWiring() {
        viewModelScope.launch {
            visualizerStore.settingsFlow.collect { settings ->
                visualizerEngine.updateSettings(settings)
            }
        }
        viewModelScope.launch {
            playerController.playbackState.collect { pb ->
                visualizerEngine.updatePlaybackSession(pb.audioSessionId, pb.isPlaying)
            }
        }
    }

    private fun observeAutoFullscreenTimer() {
        viewModelScope.launch {
            while (isActive) {
                delay(250L)
                val now = System.currentTimeMillis()
                val state = uiState.value
                val isPlaying = state.resolvedNowPlaying.isPlaying
                if (isPlaying) {
                    if (!wasPlayingPreviously) {
                        playbackActiveSinceMs = now
                    }
                    wasPlayingPreviously = true

                    val visSettings = state.visualizerSettings
                    if (AutoMusicPlayerPolicy.shouldAutoOpenPlayer(
                            autoEnabled = visSettings.autoFullscreenEnabled,
                            isPlaying = true,
                            isAlreadyOpen = state.isFullscreenVisualizerOpen,
                            isBlockedBySheet = state.isVisualizerSettingsOpen || state.isQueueSheetOpen,
                            lastInteractionAtMs = lastInteractionAtMs.get(),
                            playbackActiveSinceMs = playbackActiveSinceMs,
                            nowMs = now,
                            delaySec = visSettings.autoFullscreenDelaySec
                        )
                    ) {
                        _localFlags.update { it.copy(isFullscreenVisualizerOpen = true) }
                    }
                } else {
                    playbackActiveSinceMs = 0L
                    wasPlayingPreviously = false
                }
            }
        }
    }

    private fun observeAutoShuffle() {
        viewModelScope.launch {
            visualizerStore.settingsFlow
                .map { Triple(it.playbackMode, it.shuffleIntervalSec, it.shufflePool) }
                .distinctUntilChanged()
                .collect { (mode, intervalSec, pool) ->
                    shuffleLoopJob?.cancel()
                    if (mode == VisualizerPlaybackMode.AUTOMATIC_SHUFFLE) {
                        shuffleLoopJob = launch {
                            val clampedSec = intervalSec.coerceIn(10, 30)
                            while (isActive) {
                                delay(clampedSec * 1000L)
                                pickNextShuffleSelection(pool)
                            }
                        }
                    }
                }
        }
    }

    private fun pickNextShuffleSelection(pool: VisualizerShufflePool = uiState.value.visualizerSettings.shufflePool) {
        val currentSettings = uiState.value.visualizerSettings
        val enabledPool = currentSettings.enabledEffects()
        val prev = _localFlags.value.activeShuffledStyles
        val next = VisualizerShuffleEngine.pickNextSelection(
            previous = prev,
            pool = pool,
            enabledPool = enabledPool
        )
        _localFlags.update { it.copy(activeShuffledStyles = next) }
    }

    private fun observeLibraryProfiles() {
        viewModelScope.launch {
            library.persistedStateFlow.collect { persisted ->
                MusicSessionBridge.effectsController.setSavedProfiles(persisted.savedEqProfiles)
            }
        }
    }

    private fun observeNowPlaying() {
        viewModelScope.launch {
            NowPlayingBridge.pulse.collect {
                nowPlayingRepo.refreshExternalSessions()
            }
        }
        viewModelScope.launch {
            var wasExternalPlaying = false
            nowPlayingRepo.externalSession.collect { ext ->
                val isExtPlaying = ext?.isPlaying == true
                if (isExtPlaying && !wasExternalPlaying && !uiState.value.playback.isPlaying) {
                    _localFlags.update { it.copy(preferInternalSource = false) }
                }
                wasExternalPlaying = isExtPlaying
            }
        }
        viewModelScope.launch {
            uiState.collect { state ->
                MusicLiveWidgetBridge.publish(
                    nowPlaying = state.resolvedNowPlaying,
                    spectrum = state.spectrum,
                    visualizerSettings = state.visualizerSettings,
                    activeVisualizerStyles = state.activeVisualizerStyles
                )
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(500L)
                if (uiState.value.externalSession?.isPlaying == true) {
                    nowPlayingRepo.refreshExternalSessions()
                }
            }
        }
    }

    /**
     * Called whenever the user taps Music in navigation.
     * Gives strict priority to any actively playing external Android MediaSession and
     * opens the Now Playing interface for it; otherwise opens Music Studio normally.
     */
    fun onMusicSectionOpened() {
        val ext = nowPlayingRepo.refreshExternalSessions()
        if (ext?.isPlaying == true) {
            _localFlags.update {
                it.copy(
                    preferInternalSource = false,
                    selectedTab = MusicStudioTab.PLAYER
                )
            }
        }
    }

    fun refreshPermissions() {
        val recordGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val readAudioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val readGranted = ContextCompat.checkSelfPermission(
            appContext,
            readAudioPerm
        ) == PackageManager.PERMISSION_GRANTED

        _localFlags.update {
            it.copy(
                hasRecordAudioPermission = recordGranted,
                hasReadAudioPermission = readGranted
            )
        }
        nowPlayingRepo.refreshExternalSessions()
        if (recordGranted) {
            visualizerEngine.restartCapture()
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            _localFlags.update { it.copy(isScanning = true) }
            val readAudioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            val hasPerm = ContextCompat.checkSelfPermission(
                appContext,
                readAudioPerm
            ) == PackageManager.PERMISSION_GRANTED
            val scanned = library.scanAllTracks(hasAudioPermission = hasPerm)
            _localFlags.update {
                it.copy(
                    tracks = scanned,
                    isScanning = false
                )
            }
        }
    }

    fun selectTab(tab: MusicStudioTab) {
        _localFlags.update { it.copy(selectedTab = tab) }
    }

    fun setSearchQuery(query: String) {
        _localFlags.update { it.copy(searchQuery = query) }
    }

    fun selectPlaylistFilter(playlistId: String?) {
        _localFlags.update { it.copy(selectedPlaylistId = playlistId) }
    }

    fun toggleFavoritesFilter() {
        _localFlags.update { it.copy(showFavoritesOnly = !it.showFavoritesOnly) }
    }

    fun addFolder(uri: Uri) {
        viewModelScope.launch {
            val folder = library.addSafFolder(uri)
            _localFlags.update { it.copy(statusBanner = "Added folder: ${folder.displayName}") }
            refreshLibrary()
        }
    }

    fun removeFolder(uriString: String) {
        viewModelScope.launch {
            library.removeFolder(uriString)
            refreshLibrary()
        }
    }

    fun addManualFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = library.addManualFiles(uris)
            _localFlags.update {
                it.copy(statusBanner = "Added ${added.size} audio file(s)")
            }
            refreshLibrary()
        }
    }

    fun toggleMediaStoreScan(enabled: Boolean) {
        viewModelScope.launch {
            library.setIncludeMediaStoreScan(enabled)
            refreshLibrary()
        }
    }

    fun toggleExcludedKeyword(keyword: String) {
        viewModelScope.launch {
            library.toggleExcludedKeyword(keyword)
            refreshLibrary()
        }
    }

    fun setSortOrder(order: MusicSortOrder) {
        viewModelScope.launch {
            library.setSortOrder(order)
            refreshLibrary()
        }
    }

    fun toggleFavorite(trackId: String) {
        viewModelScope.launch { library.toggleFavorite(trackId) }
    }

    fun createPlaylist(name: String, initialTrackId: String? = null) {
        viewModelScope.launch {
            library.createPlaylist(name, initialTrackId)
            _localFlags.update { it.copy(statusBanner = "Playlist \"$name\" created") }
        }
    }

    fun toggleTrackInPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch { library.toggleTrackInPlaylist(playlistId, trackId) }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            if (_localFlags.value.selectedPlaylistId == playlistId) {
                _localFlags.update { it.copy(selectedPlaylistId = null) }
            }
            library.deletePlaylist(playlistId)
        }
    }

    fun playTrack(track: MusicTrack, queueOverride: List<MusicTrack>? = null) {
        val list = queueOverride ?: uiState.value.filteredTracks.ifEmpty { uiState.value.tracks }
        val index = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        recordScreenInteraction()
        _localFlags.update { it.copy(preferInternalSource = true) }
        playerController.playQueue(list, index)
    }

    fun setPreferInternalSource(preferInternal: Boolean) {
        _localFlags.update { it.copy(preferInternalSource = preferInternal) }
    }

    fun togglePreferSource() {
        val state = uiState.value
        val nextPreferInternal = state.resolvedNowPlaying.isExternal
        _localFlags.update { it.copy(preferInternalSource = nextPreferInternal) }
    }

    fun toggleActivePlayPause() {
        if (uiState.value.resolvedNowPlaying.isExternal) {
            toggleExternalPlayPause()
        } else {
            togglePlayPause()
        }
    }

    fun skipActiveNext() {
        if (uiState.value.resolvedNowPlaying.isExternal) {
            skipExternalNext()
        } else {
            skipNext()
        }
    }

    fun skipActivePrevious() {
        if (uiState.value.resolvedNowPlaying.isExternal) {
            skipExternalPrevious()
        } else {
            skipPrevious()
        }
    }

    fun seekActiveTo(positionMs: Long) {
        if (uiState.value.resolvedNowPlaying.isExternal) {
            seekExternalTo(positionMs)
        } else {
            seekTo(positionMs)
        }
    }

    fun seekActiveByFraction(fraction: Float) {
        val dur = uiState.value.resolvedNowPlaying.durationMs
        if (dur > 0L) {
            seekActiveTo((dur * fraction.coerceIn(0f, 1f)).toLong())
        }
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun skipNext() = playerController.skipNext()
    fun skipPrevious() = playerController.skipPrevious()
    fun seekTo(positionMs: Long) = playerController.seekTo(positionMs)
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeatMode() = playerController.cycleRepeatMode()
    fun startSleepTimer(minutes: Int) = playerController.startSleepTimer(minutes)

    // Equalizer & DSP actions
    fun setEqualizerEnabled(enabled: Boolean) =
        MusicSessionBridge.effectsController.setEqualizerEnabled(enabled)

    fun setBandLevel(bandIndex: Int, levelMb: Int) =
        MusicSessionBridge.effectsController.setBandLevel(bandIndex, levelMb)

    fun applyHardwarePreset(index: Int) =
        MusicSessionBridge.effectsController.applyHardwarePreset(index)

    fun setBassBoost(strength: Int) =
        MusicSessionBridge.effectsController.setBassBoost(strength)

    fun setVolumeBoostPercent(percent: Int) =
        MusicSessionBridge.effectsController.setVolumeBoostPercent(percent)

    fun setSpeedAndPitch(speed: Float, pitch: Float) =
        playerController.setSpeedAndPitch(speed, pitch)

    fun resetEqualizerFlat() {
        MusicSessionBridge.effectsController.resetFlat()
        playerController.setSpeedAndPitch(1.0f, 1.0f)
    }

    fun saveCustomEqProfile(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val eq = uiState.value.equalizer
        val profile = EqualizerPresetProfile(
            id = UUID.randomUUID().toString(),
            name = clean,
            bandLevelsMb = eq.bands.map { it.levelMillibels },
            bassBoostStrength = eq.bassBoostStrength,
            volumeBoostPercent = eq.volumeBoostPercent,
            speed = eq.playbackSpeed,
            pitch = eq.playbackPitch
        )
        viewModelScope.launch {
            library.saveEqProfile(profile)
            _localFlags.update { it.copy(statusBanner = "Saved EQ profile \"$clean\"") }
        }
    }

    fun applySavedEqProfile(profile: EqualizerPresetProfile) {
        MusicSessionBridge.effectsController.applySavedProfile(profile)
        playerController.setSpeedAndPitch(profile.speed, profile.pitch)
    }

    // Studio layout customization
    fun updateStudioLayout(transform: (MusicStudioLayoutConfig) -> MusicStudioLayoutConfig) {
        viewModelScope.launch { library.updateStudioLayout(transform) }
    }

    fun resetStudioLayout() {
        viewModelScope.launch {
            library.resetStudioLayout()
            _localFlags.update { it.copy(statusBanner = "Music Player layout reset to default") }
        }
    }

    fun setCustomTrackArtwork(trackId: String, imageUri: Uri) {
        viewModelScope.launch {
            val saved = library.saveCustomTrackArtwork(trackId, imageUri)
            _localFlags.update {
                it.copy(
                    statusBanner = if (saved != null) "Updated custom album artwork" else "Could not load selected image"
                )
            }
        }
    }

    fun clearCustomTrackArtwork(trackId: String) {
        viewModelScope.launch {
            library.clearCustomTrackArtwork(trackId)
            _localFlags.update { it.copy(statusBanner = "Restored default metadata artwork") }
        }
    }

    // Visualizer customization, Shuffle, Multi-Layer & Full-Screen control
    fun updateVisualizerSettings(transform: (VisualizerSettings) -> VisualizerSettings) {
        recordScreenInteraction()
        viewModelScope.launch { visualizerStore.update(transform) }
    }

    fun setVisualizerPlaybackMode(mode: VisualizerPlaybackMode) {
        if (mode == VisualizerPlaybackMode.AUTOMATIC_SHUFFLE) {
            pickNextShuffleSelection()
        }
        updateVisualizerSettings { it.copy(playbackMode = mode) }
    }

    fun triggerShuffleNow() {
        pickNextShuffleSelection()
    }

    fun updateEffectLayer(style: VisualizerStyle, transform: (EffectLayerConfig) -> EffectLayerConfig) {
        updateVisualizerSettings { it.withLayer(style, transform) }
    }

    fun resetEffectLayer(style: VisualizerStyle) {
        updateVisualizerSettings {
            it.copy(effectLayers = it.effectLayers + (style.name to EffectLayerConfig.defaultFor(style)))
        }
    }

    fun resetVisualizerSettings() {
        viewModelScope.launch { visualizerStore.resetToDefault() }
    }

    fun openFullscreenVisualizer() {
        recordScreenInteraction()
        _localFlags.update { it.copy(isFullscreenVisualizerOpen = true) }
    }

    fun closeFullscreenVisualizer() {
        recordScreenInteraction()
        _localFlags.update { it.copy(isFullscreenVisualizerOpen = false) }
    }

    fun stopMicrophoneMode() {
        updateVisualizerSettings { it.copy(useMicrophoneMode = false) }
    }

    fun openVisualizerSettings(open: Boolean) {
        _localFlags.update { it.copy(isVisualizerSettingsOpen = open) }
    }

    fun openQueueSheet(open: Boolean) {
        _localFlags.update { it.copy(isQueueSheetOpen = open) }
    }

    fun openNotificationAccessSettings() = nowPlayingRepo.openNotificationAccessSettings()
    fun refreshExternalNowPlaying() = nowPlayingRepo.refreshExternalSessions()
    fun toggleExternalPlayPause() = nowPlayingRepo.togglePlayPause()
    fun skipExternalNext() = nowPlayingRepo.skipNext()
    fun skipExternalPrevious() = nowPlayingRepo.skipPrevious()
    fun seekExternalTo(positionMs: Long) = nowPlayingRepo.seekExternalTo(positionMs)
    fun skipToExternalQueueItem(queueId: Long) = nowPlayingRepo.skipToQueueItem(queueId)

    fun openYouTubeSearch(query: String) {
        val encoded = Uri.encode(query.ifBlank { "lofi chill beats" })
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=$encoded")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }

    fun openJioSaavnWeb(query: String) {
        val encoded = Uri.encode(query.ifBlank { "bollywood hits" })
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.jiosaavn.com/search/song/$encoded")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }

    fun clearBanner() {
        _localFlags.update { it.copy(statusBanner = null) }
        playerController.clearError()
    }

    fun onAppBackgrounded() {
        if (uiState.value.visualizerSettings.useMicrophoneMode) {
            stopMicrophoneMode()
        }
    }

    override fun onCleared() {
        shuffleLoopJob?.cancel()
        visualizerEngine.stopAll()
        nowPlayingRepo.release()
        playerController.release()
        super.onCleared()
    }
}
