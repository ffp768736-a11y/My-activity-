package com.example.features.music.ui

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.features.music.MusicStudioUiState
import com.example.features.music.model.MusicSortOrder
import com.example.features.music.model.MusicTrack

@Composable
fun MusicLibraryTab(
    uiState: MusicStudioUiState,
    onAddFolder: (Uri) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onAddFiles: (List<Uri>) -> Unit,
    onToggleMediaStoreScan: (Boolean) -> Unit,
    onToggleExcludedKeyword: (String) -> Unit,
    onSetSearchQuery: (String) -> Unit,
    onSetSortOrder: (MusicSortOrder) -> Unit,
    onSelectPlaylist: (String?) -> Unit,
    onToggleFavoritesFilter: () -> Unit,
    onCreatePlaylist: (String, String?) -> Unit,
    onToggleTrackInPlaylist: (String, String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onPlayTrack: (MusicTrack) -> Unit,
    onRefreshLibrary: () -> Unit,
    onPermissionResult: () -> Unit
) {
    val accent = LocalLiquidGlassConfig.current.accentColor
    val secondary = LocalLiquidGlassConfig.current.secondaryColor
    val persisted = uiState.persistedState
    val filtered = uiState.filteredTracks

    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var trackForPlaylistPicker by remember { mutableStateOf<MusicTrack?>(null) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onAddFolder(uri)
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onAddFiles(uris)
    }

    val readAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionResult()
        if (granted) onToggleMediaStoreScan(true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Folder & File Import Card
        item {
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Music Library",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${uiState.tracks.size} track(s) • ${persisted.folderSources.size} folder(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefreshLibrary,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Rescan folders", tint = accent)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { folderPicker.launch(null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("music_add_folder_button")
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Folder")
                    }
                    OutlinedButton(
                        onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("music_add_files_button")
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Audio")
                    }
                }

                if (persisted.folderSources.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(persisted.folderSources, key = { it.uriString }) { folder ->
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.14f))
                                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(folder.displayName, style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove ${folder.displayName}",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { onRemoveFolder(folder.uriString) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Scan Device Music Folders", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Excludes Call, Voice & WhatsApp recordings by default",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = persisted.includeMediaStoreScan,
                        onCheckedChange = { enable ->
                            if (enable && !uiState.hasReadAudioPermission) {
                                val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    Manifest.permission.READ_MEDIA_AUDIO
                                } else {
                                    Manifest.permission.READ_EXTERNAL_STORAGE
                                }
                                readAudioPermissionLauncher.launch(perm)
                            } else {
                                onToggleMediaStoreScan(enable)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Excluded Folders (tap to toggle)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf("Recordings", "Call", "WhatsApp Audio", "Voice", "Notifications", "Ringtones", "Alarms")
                    ) { kw ->
                        val active = persisted.excludedFolderKeywords.any { it.equals(kw, true) }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (active) Color(0xFFEF4444).copy(alpha = 0.16f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    1.dp,
                                    if (active) Color(0xFFEF4444).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                                    CircleShape
                                )
                                .clickable { onToggleExcludedKeyword(kw) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (active) "Excluded: $kw" else kw,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // Search, Sort, Favorites & Playlists
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSetSearchQuery,
                    placeholder = { Text("Search songs, artists, albums, folders") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChipPill(
                            label = "All (${uiState.tracks.size})",
                            selected = uiState.selectedPlaylistId == null && !uiState.showFavoritesOnly,
                            accent = accent,
                            onClick = {
                                onSelectPlaylist(null)
                                if (uiState.showFavoritesOnly) onToggleFavoritesFilter()
                            }
                        )
                    }
                    item {
                        FilterChipPill(
                            label = "Favorites (${persisted.favoriteTrackIds.size})",
                            selected = uiState.showFavoritesOnly,
                            accent = Color(0xFFFF2E93),
                            onClick = onToggleFavoritesFilter
                        )
                    }
                    items(persisted.playlists, key = { it.id }) { pl ->
                        FilterChipPill(
                            label = "${pl.name} (${pl.trackIds.size})",
                            selected = uiState.selectedPlaylistId == pl.id,
                            accent = secondary,
                            onClick = {
                                onSelectPlaylist(if (uiState.selectedPlaylistId == pl.id) null else pl.id)
                            }
                        )
                    }
                    item {
                        FilterChipPill(
                            label = "+ Playlist",
                            selected = false,
                            accent = accent,
                            onClick = { showCreatePlaylistDialog = true }
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MusicSortOrder.entries) { order ->
                        FilterChipPill(
                            label = order.displayName,
                            selected = persisted.sortOrder == order,
                            accent = accent,
                            onClick = { onSetSortOrder(order) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                LiquidGlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (uiState.isScanning) "Scanning selected audio folders..." else "Your Music Library Is Ready",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap Pick Folder or Pick Audio above to load your real music files without pulling in call or voice recordings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { track ->
                val isPlayingThis = uiState.playback.currentTrack?.id == track.id
                val isFav = persisted.favoriteTrackIds.contains(track.id)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isPlayingThis) accent.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .border(
                            1.dp,
                            if (isPlayingThis) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f),
                            RoundedCornerShape(18.dp)
                        )
                        .clickable { onPlayTrack(track) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("music_track_${track.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackArtworkThumb(
                        artworkUri = track.artworkUriString,
                        title = track.title,
                        size = 48.dp,
                        cornerRadius = 14.dp,
                        accentColor = accent,
                        secondaryColor = secondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isPlayingThis) accent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} • ${track.folderName} • ${formatMusicDuration(track.durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onToggleFavorite(track.id) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) Color(0xFFFF2E93) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { trackForPlaylistPicker = track },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "Add to playlist",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (isPlayingThis && uiState.playback.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                        contentDescription = "Play",
                        tint = if (isPlayingThis) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePlaylist(newPlaylistName, null)
                        newPlaylistName = ""
                        showCreatePlaylistDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }

    val pickedTrack = trackForPlaylistPicker
    if (pickedTrack != null) {
        AlertDialog(
            onDismissRequest = { trackForPlaylistPicker = null },
            title = { Text("Add \"${pickedTrack.title}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (persisted.playlists.isEmpty()) {
                        Text("No playlists yet. Create one first.")
                    } else {
                        persisted.playlists.forEach { pl ->
                            val inPl = pl.trackIds.contains(pickedTrack.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable { onToggleTrackInPlaylist(pl.id, pickedTrack.id) }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.name)
                                Text(if (inPl) "Added" else "Add", color = accent)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            trackForPlaylistPicker = null
                            showCreatePlaylistDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create New Playlist")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { trackForPlaylistPicker = null }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f))
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface
        )
    }
}
