package com.example.features.music.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class MusicSourceType(val displayName: String) {
    LOCAL("Local Device"),
    YOUTUBE_HANDOFF("YouTube"),
    JIOSAAVN_INFO("JioSaavn")
}

@Serializable
enum class RepeatModeOption(val displayName: String) {
    OFF("Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

@Serializable
enum class MusicSortOrder(val displayName: String) {
    TITLE_ASC("Title A–Z"),
    ARTIST_ASC("Artist A–Z"),
    DURATION_DESC("Longest First"),
    DATE_ADDED_DESC("Recently Added")
}

enum class MusicStudioTab(val label: String) {
    PLAYER("Player"),
    LIBRARY("Library"),
    SOURCES("Now Playing & Sources"),
    EQUALIZER("Equalizer")
}

@Serializable
@Immutable
data class MusicTrack(
    val id: String,
    val uriString: String,
    val title: String,
    val artist: String,
    val album: String = "Local Audio",
    val durationMs: Long = 0L,
    val artworkUriString: String? = null,
    val folderName: String = "Music",
    val folderPath: String = "",
    val dateAddedSec: Long = 0L,
    val sourceType: MusicSourceType = MusicSourceType.LOCAL
)

@Serializable
@Immutable
data class MusicFolderSource(
    val uriString: String,
    val displayName: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Serializable
@Immutable
data class MusicPlaylist(
    val id: String,
    val name: String,
    val trackIds: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis()
)

@Serializable
@Immutable
data class EqualizerBandState(
    val bandIndex: Int,
    val centerFreqHz: Int,
    val levelMillibels: Int,
    val minMillibels: Int,
    val maxMillibels: Int
) {
    val label: String
        get() = if (centerFreqHz >= 1000) {
            "${centerFreqHz / 1000}kHz"
        } else {
            "${centerFreqHz}Hz"
        }
}

@Serializable
@Immutable
data class EqualizerPresetProfile(
    val id: String,
    val name: String,
    val bandLevelsMb: List<Int>,
    val bassBoostStrength: Int = 0,
    val volumeBoostPercent: Int = 100,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f
)

@Immutable
data class AudioEffectsSupport(
    val equalizerSupported: Boolean = false,
    val bassBoostSupported: Boolean = false,
    val loudnessEnhancerSupported: Boolean = false,
    val hardwareSessionId: Int = 0,
    val statusNote: String = "Start playback to attach hardware audio effects"
)

@Immutable
data class EqualizerUiState(
    val enabled: Boolean = true,
    val bands: List<EqualizerBandState> = emptyList(),
    val hardwarePresets: List<String> = emptyList(),
    val selectedHardwarePresetIndex: Int = -1,
    val savedProfiles: List<EqualizerPresetProfile> = emptyList(),
    val bassBoostStrength: Int = 0, // 0..1000
    val volumeBoostPercent: Int = 100, // 100..200
    val playbackSpeed: Float = 1.0f, // 0.5..2.0
    val playbackPitch: Float = 1.0f, // 0.5..2.0
    val support: AudioEffectsSupport = AudioEffectsSupport()
)

@Serializable
@Immutable
data class MusicModuleLayoutSpec(
    val key: String,
    val visible: Boolean = true,
    val removed: Boolean = false,
    val widthSpan: Int = 2, // 1 = half-width on wide/2-col or compact width, 2 = full-width
    val heightDp: Int? = null
)

@Serializable
@Immutable
data class MusicStudioLayoutConfig(
    val editMode: Boolean = false,
    val layoutSchemaVersion: Int = 5,
    val visualizerHeightDp: Int = 176,
    val artworkSizeDp: Int = 148,
    val playerControlScale: Float = 1.0f,
    val playerPanelScale: Float = 1.0f,
    val playerCardSpacingDp: Int = 8,
    val audioToolsCompact: Boolean = true,
    val showQuickControlsRow: Boolean = true,
    val showPlaybackMetricsChip: Boolean = true,
    val showFolderBadge: Boolean = true,
    val sectionOrder: List<String> = DEFAULT_SECTION_ORDER,
    val hiddenSections: List<String> = emptyList(),
    val removedSections: List<String> = emptyList(),
    val moduleSpecs: Map<String, MusicModuleLayoutSpec> = emptyMap(),
    // Independent Full-Screen Visualizer customizable layout preferences
    val fullscreenShowArtwork: Boolean = true,
    val fullscreenArtworkSizeDp: Int = 112,
    val fullscreenControlsBottom: Boolean = true,
    val fullscreenShowBranding: Boolean = true
) {
    fun specFor(key: String): MusicModuleLayoutSpec =
        moduleSpecs[key] ?: MusicModuleLayoutSpec(
            key = key,
            visible = key !in hiddenSections && key !in removedSections,
            removed = key in removedSections,
            widthSpan = 2,
            heightDp = null
        )

    fun visibleNormalizedOrder(): List<String> =
        normalizeSectionOrder(sectionOrder).filter { key ->
            val spec = specFor(key)
            spec.visible && !spec.removed && key !in hiddenSections && key !in removedSections
        }

    companion object {
        val DEFAULT_SECTION_ORDER = listOf(
            "ARTWORK_INFO",
            "PLAYBACK_CONTROLS",
            "SEEK_BAR",
            "VISUALIZER_STAGE",
            "QUEUE_WIDGET",
            "EQUALIZER_WIDGET",
            "SLEEP_TIMER_WIDGET"
        )

        fun moveSection(order: List<String>, key: String, delta: Int): List<String> {
            val base = normalizeSectionOrder(order).toMutableList()
            val index = base.indexOf(key)
            if (index < 0) return base
            val target = (index + delta).coerceIn(0, base.lastIndex)
            if (target == index) return base
            val removed = base.removeAt(index)
            base.add(target, removed)
            return base
        }

        fun normalizeSectionOrder(order: List<String>): List<String> {
            val mapped = mutableListOf<String>()
            order.forEach { key ->
                when (key) {
                    "TRANSPORT", "MODES_FAVORITE" -> mapped.add("PLAYBACK_CONTROLS")
                    "AUDIO_TOOLS", "AUDIO_SHORTCUTS" -> {
                        mapped.add("QUEUE_WIDGET")
                        mapped.add("EQUALIZER_WIDGET")
                        mapped.add("SLEEP_TIMER_WIDGET")
                    }
                    else -> mapped.add(key)
                }
            }
            val known = DEFAULT_SECTION_ORDER.toSet()
            val cleaned = mapped.filter { known.contains(it) }.distinct().toMutableList()
            DEFAULT_SECTION_ORDER.forEach { key ->
                if (!cleaned.contains(key)) {
                    cleaned.add(key)
                }
            }
            return cleaned
        }
    }
}

@Immutable
data class PlaybackUiState(
    val currentTrack: MusicTrack? = null,
    val queue: List<MusicTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val audioSessionId: Int = 0,
    val sleepTimerRemainingSec: Int? = null,
    val activePlayingSeconds: Int = 0,
    val lastError: String? = null
)

@Immutable
data class ExternalQueueItem(
    val queueId: Long,
    val title: String,
    val artist: String,
    val artworkUri: String? = null
)

@Immutable
data class ExternalMediaSessionInfo(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val artist: String,
    val album: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val hasArtwork: Boolean,
    val supportsSeek: Boolean = false,
    val artworkUri: String? = null,
    val queue: List<ExternalQueueItem> = emptyList(),
    val activeQueueItemId: Long = -1L,
    val queueTitle: String? = null
)

enum class ActiveMusicSourceKind {
    NONE,
    EXTERNAL,
    INTERNAL
}

@Immutable
data class ResolvedNowPlaying(
    val kind: ActiveMusicSourceKind = ActiveMusicSourceKind.NONE,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val sourceLabel: String = "",
    val packageName: String = "",
    val artworkUri: String? = null,
    val externalBitmap: android.graphics.Bitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val supportsSeek: Boolean = false,
    val internalTrackId: String? = null,
    val externalQueue: List<ExternalQueueItem> = emptyList(),
    val externalActiveQueueItemId: Long = -1L,
    val externalQueueTitle: String? = null
) {
    val isExternal: Boolean get() = kind == ActiveMusicSourceKind.EXTERNAL
    val isInternal: Boolean get() = kind == ActiveMusicSourceKind.INTERNAL
    val hasActiveMedia: Boolean get() = kind != ActiveMusicSourceKind.NONE
    val progressFraction: Float?
        get() = if (isPlaying && durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else null
}

/**
 * Resolves the active now-playing media giving strict priority to an actively playing
 * External MediaSession (YouTube Music, JioSaavn, Spotify, etc.) over internal playback,
 * unless internal playback is actively playing and the user explicitly chose internal.
 */
fun resolveActiveNowPlaying(
    internalPlayback: PlaybackUiState,
    internalArtworkUri: String?,
    externalSession: ExternalMediaSessionInfo?,
    externalBitmap: android.graphics.Bitmap?,
    preferInternalSource: Boolean = false
): ResolvedNowPlaying {
    val internalTrack = internalPlayback.currentTrack
    val useExternal = when {
        externalSession == null -> false
        preferInternalSource && internalTrack != null && internalPlayback.isPlaying -> false
        externalSession.isPlaying -> true
        preferInternalSource && internalTrack != null -> false
        internalTrack == null -> true
        !internalPlayback.isPlaying -> true
        else -> false
    }

    return when {
        useExternal && externalSession != null -> ResolvedNowPlaying(
            kind = ActiveMusicSourceKind.EXTERNAL,
            title = externalSession.title,
            artist = externalSession.artist,
            album = externalSession.album,
            sourceLabel = externalSession.appLabel,
            packageName = externalSession.packageName,
            artworkUri = externalSession.artworkUri,
            externalBitmap = externalBitmap,
            isPlaying = externalSession.isPlaying,
            positionMs = externalSession.positionMs,
            durationMs = externalSession.durationMs,
            supportsSeek = externalSession.supportsSeek && externalSession.durationMs > 0L,
            internalTrackId = null,
            externalQueue = externalSession.queue,
            externalActiveQueueItemId = externalSession.activeQueueItemId,
            externalQueueTitle = externalSession.queueTitle
        )
        internalTrack != null -> ResolvedNowPlaying(
            kind = ActiveMusicSourceKind.INTERNAL,
            title = internalTrack.title,
            artist = internalTrack.artist,
            album = internalTrack.album,
            sourceLabel = "Local Audio",
            packageName = "",
            artworkUri = internalArtworkUri,
            externalBitmap = null,
            isPlaying = internalPlayback.isPlaying,
            positionMs = internalPlayback.positionMs,
            durationMs = internalPlayback.durationMs,
            supportsSeek = internalPlayback.durationMs > 0L,
            internalTrackId = internalTrack.id
        )
        else -> ResolvedNowPlaying()
    }
}
