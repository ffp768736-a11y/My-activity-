package com.example.features.music.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.features.music.model.EqualizerPresetProfile
import com.example.features.music.model.MusicFolderSource
import com.example.features.music.model.MusicPlaylist
import com.example.features.music.model.MusicSortOrder
import com.example.features.music.model.MusicSourceType
import com.example.features.music.model.MusicStudioLayoutConfig
import com.example.features.music.model.MusicTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.util.UUID

private val Context.musicLibraryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "my_activity_music_library"
)

@Serializable
data class PersistedMusicState(
    val folderSources: List<MusicFolderSource> = emptyList(),
    val manualFiles: List<MusicTrack> = emptyList(),
    val favoriteTrackIds: List<String> = emptyList(),
    val playlists: List<MusicPlaylist> = emptyList(),
    val excludedFolderKeywords: List<String> = DEFAULT_EXCLUDED_KEYWORDS,
    val includeMediaStoreScan: Boolean = false,
    val sortOrder: MusicSortOrder = MusicSortOrder.TITLE_ASC,
    val savedEqProfiles: List<EqualizerPresetProfile> = emptyList(),
    val studioLayout: MusicStudioLayoutConfig = MusicStudioLayoutConfig(),
    val customTrackArtworks: Map<String, String> = emptyMap()
) {
    companion object {
        val DEFAULT_EXCLUDED_KEYWORDS = listOf(
            "Recordings",
            "Call",
            "WhatsApp Audio",
            "WhatsApp Voice",
            "Voice",
            "Notifications",
            "Ringtones",
            "Alarms"
        )
    }
}

class OfflineMusicLibrary(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val stateKey = stringPreferencesKey("music_library_state_json")

    val persistedStateFlow: Flow<PersistedMusicState> = context.musicLibraryDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            decodeState(prefs[stateKey])
        }

    private fun decodeState(raw: String?): PersistedMusicState {
        if (raw.isNullOrBlank()) return PersistedMusicState()
        return try {
            val decoded = json.decodeFromString(PersistedMusicState.serializer(), raw)
            if (decoded.studioLayout.layoutSchemaVersion < 4) {
                decoded.copy(
                    studioLayout = MusicStudioLayoutConfig(
                        editMode = false,
                        layoutSchemaVersion = 4,
                        visualizerHeightDp = decoded.studioLayout.visualizerHeightDp.coerceIn(140, 360),
                        artworkSizeDp = decoded.studioLayout.artworkSizeDp.coerceIn(132, 240),
                        playerControlScale = decoded.studioLayout.playerControlScale.coerceIn(0.85f, 1.25f),
                        playerPanelScale = decoded.studioLayout.playerPanelScale.coerceIn(0.85f, 1.0f)
                    )
                )
            } else {
                decoded
            }
        } catch (_: Exception) {
            PersistedMusicState()
        }
    }

    suspend fun updateState(transform: (PersistedMusicState) -> PersistedMusicState) {
        context.musicLibraryDataStore.edit { prefs ->
            val current = decodeState(prefs[stateKey])
            val next = transform(current)
            prefs[stateKey] = json.encodeToString(PersistedMusicState.serializer(), next)
        }
    }

    suspend fun addSafFolder(treeUri: Uri): MusicFolderSource {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        } catch (_: SecurityException) {
        }
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val displayName = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Music Folder" }
        val source = MusicFolderSource(uriString = treeUri.toString(), displayName = displayName)
        updateState { state ->
            val filtered = state.folderSources.filterNot { it.uriString == source.uriString }
            state.copy(folderSources = filtered + source)
        }
        return source
    }

    suspend fun removeFolder(uriString: String) {
        try {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(uriString),
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        updateState { state ->
            state.copy(folderSources = state.folderSources.filterNot { it.uriString == uriString })
        }
    }

    suspend fun addManualFiles(uris: List<Uri>): List<MusicTrack> = withContext(Dispatchers.IO) {
        val extracted = uris.mapNotNull { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            extractTrackMetadata(uri = uri, folderName = "Picked Files", folderPath = "SAF")
        }
        if (extracted.isNotEmpty()) {
            updateState { state ->
                val existingByUri = state.manualFiles.associateBy { it.uriString }.toMutableMap()
                extracted.forEach { existingByUri[it.uriString] = it }
                state.copy(manualFiles = existingByUri.values.toList())
            }
        }
        extracted
    }

    suspend fun removeManualFile(trackId: String) {
        updateState { state ->
            state.copy(manualFiles = state.manualFiles.filterNot { it.id == trackId })
        }
    }

    suspend fun toggleFavorite(trackId: String) {
        updateState { state ->
            val current = state.favoriteTrackIds.toMutableSet()
            if (!current.add(trackId)) current.remove(trackId)
            state.copy(favoriteTrackIds = current.toList())
        }
    }

    suspend fun createPlaylist(name: String, initialTrackId: String? = null) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val playlist = MusicPlaylist(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            trackIds = initialTrackId?.let { listOf(it) } ?: emptyList()
        )
        updateState { state ->
            state.copy(playlists = state.playlists + playlist)
        }
    }

    suspend fun toggleTrackInPlaylist(playlistId: String, trackId: String) {
        updateState { state ->
            state.copy(
                playlists = state.playlists.map { pl ->
                    if (pl.id != playlistId) pl
                    else {
                        val updated = if (pl.trackIds.contains(trackId)) {
                            pl.trackIds - trackId
                        } else {
                            pl.trackIds + trackId
                        }
                        pl.copy(trackIds = updated)
                    }
                }
            )
        }
    }

    suspend fun deletePlaylist(playlistId: String) {
        updateState { state ->
            state.copy(playlists = state.playlists.filterNot { it.id == playlistId })
        }
    }

    suspend fun setIncludeMediaStoreScan(enabled: Boolean) {
        updateState { it.copy(includeMediaStoreScan = enabled) }
    }

    suspend fun toggleExcludedKeyword(keyword: String) {
        val clean = keyword.trim()
        if (clean.isBlank()) return
        updateState { state ->
            val next = if (state.excludedFolderKeywords.any { it.equals(clean, ignoreCase = true) }) {
                state.excludedFolderKeywords.filterNot { it.equals(clean, ignoreCase = true) }
            } else {
                state.excludedFolderKeywords + clean
            }
            state.copy(excludedFolderKeywords = next)
        }
    }

    suspend fun setSortOrder(order: MusicSortOrder) {
        updateState { it.copy(sortOrder = order) }
    }

    suspend fun saveEqProfile(profile: EqualizerPresetProfile) {
        updateState { state ->
            val filtered = state.savedEqProfiles.filterNot { it.id == profile.id || it.name.equals(profile.name, true) }
            state.copy(savedEqProfiles = filtered + profile)
        }
    }

    suspend fun updateStudioLayout(transform: (MusicStudioLayoutConfig) -> MusicStudioLayoutConfig) {
        updateState { state ->
            val next = transform(state.studioLayout).copy(layoutSchemaVersion = 4)
            state.copy(studioLayout = next)
        }
    }

    suspend fun resetStudioLayout() {
        updateState { state ->
            state.copy(studioLayout = MusicStudioLayoutConfig(editMode = state.studioLayout.editMode))
        }
    }

    suspend fun saveCustomTrackArtwork(trackId: String, sourceImageUri: Uri): String? = withContext(Dispatchers.IO) {
        if (trackId.isBlank()) return@withContext null
        val dir = File(context.filesDir, "custom_music_artwork").apply { mkdirs() }
        val safeName = trackId.replace(Regex("[^A-Za-z0-9._-]"), "_").take(40)
        val destFile = File(dir, "${safeName}_${System.currentTimeMillis()}.jpg")
        val copied = runCatching {
            context.contentResolver.openInputStream(sourceImageUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            destFile.exists() && destFile.length() > 0L
        }.getOrDefault(false)
        if (!copied) {
            runCatching { destFile.delete() }
            return@withContext null
        }
        val localUri = Uri.fromFile(destFile).toString()
        updateState { state ->
            val oldUri = state.customTrackArtworks[trackId]
            if (!oldUri.isNullOrBlank() && oldUri.startsWith("file://")) {
                runCatching { File(Uri.parse(oldUri).path ?: "").delete() }
            }
            state.copy(customTrackArtworks = state.customTrackArtworks + (trackId to localUri))
        }
        localUri
    }

    suspend fun clearCustomTrackArtwork(trackId: String) = withContext(Dispatchers.IO) {
        updateState { state ->
            val oldUri = state.customTrackArtworks[trackId]
            if (!oldUri.isNullOrBlank() && oldUri.startsWith("file://")) {
                runCatching { File(Uri.parse(oldUri).path ?: "").delete() }
            }
            state.copy(customTrackArtworks = state.customTrackArtworks - trackId)
        }
    }

    suspend fun scanAllTracks(hasAudioPermission: Boolean): List<MusicTrack> = withContext(Dispatchers.IO) {
        val state = persistedStateFlow.first()
        val found = LinkedHashMap<String, MusicTrack>()

        // 1. Scan explicit user-chosen SAF folders (highest priority, respects folder isolation)
        for (folder in state.folderSources) {
            runCatching {
                val treeUri = Uri.parse(folder.uriString)
                scanSafDirectoryRecursive(
                    treeUri = treeUri,
                    parentDocId = DocumentsContract.getTreeDocumentId(treeUri),
                    folderName = folder.displayName,
                    excludedKeywords = state.excludedFolderKeywords,
                    sink = found,
                    depth = 0
                )
            }
        }

        // 2. Include manually picked SAF audio files
        state.manualFiles.forEach { track ->
            found[track.uriString] = track
        }

        // 3. Optional MediaStore scan (only when enabled + permission granted; strictly filters out call/voice recordings)
        if (state.includeMediaStoreScan && hasAudioPermission) {
            scanMediaStoreMusic(
                excludedKeywords = state.excludedFolderKeywords,
                sink = found
            )
        }

        sortTracks(found.values.toList(), state.sortOrder)
    }

    private fun scanSafDirectoryRecursive(
        treeUri: Uri,
        parentDocId: String,
        folderName: String,
        excludedKeywords: List<String>,
        sink: MutableMap<String, MusicTrack>,
        depth: Int
    ) {
        if (depth > 4) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val modIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

            while (cursor.moveToNext()) {
                val docId = cursor.getString(idIdx) ?: continue
                val name = cursor.getString(nameIdx) ?: "Audio"
                val mime = cursor.getString(mimeIdx) ?: ""
                val modified = cursor.getLong(modIdx) / 1000L

                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (!isExcludedPath(name, excludedKeywords)) {
                        scanSafDirectoryRecursive(
                            treeUri = treeUri,
                            parentDocId = docId,
                            folderName = name,
                            excludedKeywords = excludedKeywords,
                            sink = sink,
                            depth = depth + 1
                        )
                    }
                } else if (isSupportedAudioFile(mime, name) && !isExcludedPath(docId, excludedKeywords)) {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    val track = extractTrackMetadata(
                        uri = docUri,
                        fallbackTitle = name.substringBeforeLast('.'),
                        folderName = folderName,
                        folderPath = docId,
                        dateAddedSec = modified
                    )
                    if (track != null) {
                        sink[track.uriString] = track
                    }
                }
            }
        }
    }

    private fun scanMediaStoreMusic(
        excludedKeywords: List<String>,
        sink: MutableMap<String, MusicTrack>
    ) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.IS_MUSIC
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection += MediaStore.Audio.Media.RELATIVE_PATH
        }

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 15000"
        runCatching {
            context.contentResolver.query(
                collection,
                projection.toTypedArray(),
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    if (isExcludedPath(relPath, excludedKeywords)) continue

                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val albumId = cursor.getLong(albumIdCol)
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId).toString()
                    } else null

                    val folder = relPath.trimEnd('/').substringAfterLast('/').ifBlank { "Device Music" }
                    val track = MusicTrack(
                        id = "ms_$id",
                        uriString = contentUri.toString(),
                        title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled Track",
                        artist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist",
                        album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() } ?: "Local Album",
                        durationMs = cursor.getLong(durCol).coerceAtLeast(0L),
                        artworkUriString = artUri,
                        folderName = folder,
                        folderPath = relPath,
                        dateAddedSec = cursor.getLong(dateCol),
                        sourceType = MusicSourceType.LOCAL
                    )
                    sink[track.uriString] = track
                }
            }
        }
    }

    private fun extractTrackMetadata(
        uri: Uri,
        fallbackTitle: String? = null,
        folderName: String,
        folderPath: String,
        dateAddedSec: Long = System.currentTimeMillis() / 1000L
    ): MusicTrack? {
        val displayName = fallbackTitle ?: queryDisplayName(uri)?.substringBeforeLast('.') ?: "Audio Track"
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: displayName
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: folderName
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val trackId = "saf_${uri.toString().hashCode()}"
            val embeddedArtUri = cacheEmbeddedArtwork(trackId, retriever.embeddedPicture)

            MusicTrack(
                id = trackId,
                uriString = uri.toString(),
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                artworkUriString = embeddedArtUri,
                folderName = folderName,
                folderPath = folderPath,
                dateAddedSec = dateAddedSec,
                sourceType = MusicSourceType.LOCAL
            )
        } catch (_: Exception) {
            MusicTrack(
                id = "saf_${uri.toString().hashCode()}",
                uriString = uri.toString(),
                title = displayName,
                artist = "Unknown Artist",
                album = folderName,
                durationMs = 0L,
                artworkUriString = null,
                folderName = folderName,
                folderPath = folderPath,
                dateAddedSec = dateAddedSec,
                sourceType = MusicSourceType.LOCAL
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun cacheEmbeddedArtwork(trackId: String, pictureBytes: ByteArray?): String? {
        if (pictureBytes == null || pictureBytes.isEmpty()) return null
        return runCatching {
            val cacheDir = File(context.cacheDir, "music_artwork_cache").apply { mkdirs() }
            val safeName = trackId.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val file = File(cacheDir, "$safeName.img")
            if (!file.exists() || file.length() == 0L) {
                file.writeBytes(pictureBytes)
            }
            Uri.fromFile(file).toString()
        }.getOrNull()
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun isSupportedAudioFile(mimeType: String, fileName: String): Boolean {
        if (mimeType.startsWith("audio/")) return true
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "wma")
    }

    private fun isExcludedPath(path: String, keywords: List<String>): Boolean {
        return keywords.any { kw -> kw.isNotBlank() && path.contains(kw, ignoreCase = true) }
    }

    fun sortTracks(tracks: List<MusicTrack>, order: MusicSortOrder): List<MusicTrack> {
        return when (order) {
            MusicSortOrder.TITLE_ASC -> tracks.sortedBy { it.title.lowercase() }
            MusicSortOrder.ARTIST_ASC -> tracks.sortedBy { it.artist.lowercase() }
            MusicSortOrder.DURATION_DESC -> tracks.sortedByDescending { it.durationMs }
            MusicSortOrder.DATE_ADDED_DESC -> tracks.sortedByDescending { it.dateAddedSec }
        }
    }
}
