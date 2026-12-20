package com.example.features.music.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.features.music.MusicStudioUiState
import com.example.features.music.model.MusicModuleLayoutSpec
import com.example.features.music.model.MusicStudioLayoutConfig
import com.example.features.music.model.MusicTrack
import com.example.features.music.model.PlaybackUiState
import com.example.features.music.model.RepeatModeOption
import com.example.features.music.model.ResolvedNowPlaying
import com.example.features.visualizer.model.AutoMusicPlayerPolicy
import com.example.features.visualizer.model.VisualizerSettings
import com.example.features.visualizer.model.VisualizerStyle
import com.example.features.visualizer.ui.NeonCyberpunkVisualizerCanvas
import com.example.features.visualizer.ui.SandeepSirAnimatedBranding
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
internal fun PlayerEditCustomizerPanel(
    layout: MusicStudioLayoutConfig,
    accentColor: Color,
    onUpdateLayout: ((MusicStudioLayoutConfig) -> MusicStudioLayoutConfig) -> Unit,
    onResetLayout: () -> Unit,
    visSettings: VisualizerSettings = VisualizerSettings(),
    onUpdateVisualizer: (((VisualizerSettings) -> VisualizerSettings) -> Unit)? = null
) {
    val controlScale = layout.playerControlScale.coerceIn(0.85f, 1.25f)
    LiquidGlassCard(
        cardId = "music_edit_panel",
        contentPadding = 12.dp,
        modifier = Modifier.testTag("music_player_edit_panel")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize Modular Player",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                    Text(
                        text = "Each block is independent: drag to reorder, resize 1x/2x width, hide or remove",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onResetLayout,
                    shape = CircleShape,
                    modifier = Modifier.testTag("music_layout_reset_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset")
                }
            }

            Text(
                text = "Artwork Size: ${layout.artworkSizeDp}dp",
                style = MaterialTheme.typography.labelMedium
            )
            Slider(
                value = layout.artworkSizeDp.toFloat().coerceIn(112f, 224f),
                onValueChange = { v -> onUpdateLayout { it.copy(artworkSizeDp = v.roundToInt()) } },
                valueRange = 112f..224f
            )

            Text(
                text = "Controls Scale: ${(controlScale * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium
            )
            Slider(
                value = controlScale,
                onValueChange = { v -> onUpdateLayout { it.copy(playerControlScale = v) } },
                valueRange = 0.85f..1.25f
            )

            Text(
                text = "Visualizer Stage Height: ${layout.visualizerHeightDp}dp",
                style = MaterialTheme.typography.labelMedium
            )
            Slider(
                value = layout.visualizerHeightDp.toFloat().coerceIn(132f, 340f),
                onValueChange = { v -> onUpdateLayout { it.copy(visualizerHeightDp = v.roundToInt()) } },
                valueRange = 132f..340f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Source & Album Subtitle", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = layout.showFolderBadge,
                    onCheckedChange = { v -> onUpdateLayout { it.copy(showFolderBadge = v) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live FFT / Bass Readout", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = layout.showPlaybackMetricsChip,
                    onCheckedChange = { v -> onUpdateLayout { it.copy(showPlaybackMetricsChip = v) } }
                )
            }
            if (onUpdateVisualizer != null) {
                val activeDelay = AutoMusicPlayerPolicy.normalizeInactivityDelaySec(visSettings.autoFullscreenDelaySec)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Auto-Open Player (Inactivity)",
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = listOf<Pair<String, Int?>>("Off" to null, "10s" to 10, "20s" to 20)
                    options.forEach { (label, sec) ->
                        val selected = if (sec == null) !visSettings.autoFullscreenEnabled else (visSettings.autoFullscreenEnabled && activeDelay == sec)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    if (selected) accentColor.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant,
                                    CircleShape
                                )
                                .clickable {
                                    onUpdateVisualizer { cur ->
                                        if (sec == null) cur.copy(autoFullscreenEnabled = false)
                                        else cur.copy(autoFullscreenEnabled = true, autoFullscreenDelaySec = sec)
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("player_edit_auto_delay_${label.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ModuleEditHeaderBar(
    title: String,
    spec: MusicModuleLayoutSpec,
    accentColor: Color,
    isDragging: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleWidth: () -> Unit,
    onHide: () -> Unit,
    onRemove: () -> Unit,
    onDragStart: () -> Unit,
    onDragDeltaY: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isDragging) accentColor.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
            )
            .border(
                width = 1.dp,
                color = if (isDragging) accentColor else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .pointerInput(title) {
                    detectVerticalDragGestures(
                        onDragStart = { onDragStart() },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            onDragDeltaY(dragAmount)
                        },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() }
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DragHandle,
                contentDescription = "Drag $title to reorder",
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDragging) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .clickable { onToggleWidth() }
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (spec.widthSpan == 1) "1/2" else "Full",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }
            IconButton(onClick = onMoveUp, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move $title up", modifier = Modifier.size(15.dp))
            }
            IconButton(onClick = onMoveDown, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move $title down", modifier = Modifier.size(15.dp))
            }
            IconButton(onClick = onHide, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide $title", modifier = Modifier.size(15.dp))
            }
            IconButton(onClick = onRemove, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove $title", tint = Color(0xFFF87171), modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
internal fun UnifiedArtworkAndInfoBlock(
    resolved: ResolvedNowPlaying,
    internalTrack: MusicTrack?,
    hasBothSources: Boolean,
    hasCustomArtwork: Boolean,
    queueSize: Int,
    currentIndex: Int,
    artSizeDp: Dp,
    swipeOffsetPx: Float,
    showFolderBadge: Boolean,
    accentPrimary: Color,
    accentSecondary: Color,
    onToggleSourcePreference: () -> Unit,
    onPickCustomArtwork: () -> Unit,
    onClearCustomArtwork: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSources: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glowIntensity = LocalLiquidGlassConfig.current.borderGlowIntensity.coerceIn(0f, 1f)
    if (!resolved.hasActiveMedia) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .testTag("player_artwork_swipe_card"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TrackArtworkThumb(
                artworkUri = null,
                title = "No Track",
                size = 54.dp,
                cornerRadius = 15.dp,
                accentColor = accentPrimary,
                secondaryColor = accentSecondary
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Ready to Play",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Open Library or play YouTube Music / JioSaavn",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onOpenLibrary,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Library", style = MaterialTheme.typography.labelSmall)
            }
        }
    } else {
        val compactWide = artSizeDp < 130.dp
        val artShape = RoundedCornerShape(20.dp)

        Column(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = swipeOffsetPx * 0.45f }
                .testTag("player_artwork_swipe_card"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Active Source Pill + Switcher when External & Internal are both loaded
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentPrimary.copy(alpha = 0.16f))
                        .border(0.8.dp, accentPrimary.copy(alpha = 0.45f), CircleShape)
                        .clickable { onOpenSources() }
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                        .testTag("music_active_source_badge"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accentPrimary, modifier = Modifier.size(13.dp))
                    Text(
                        text = if (resolved.isExternal) "External • ${resolved.sourceLabel}" else resolved.sourceLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasBothSources || (resolved.isExternal && !resolved.isPlaying)) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                            .clickable { onToggleSourcePreference() }
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                            .testTag("music_switch_source_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Switch audio source", modifier = Modifier.size(14.dp))
                        Text(
                            text = if (resolved.isExternal) "Local" else "External",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(artSizeDp + 12.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    accentPrimary.copy(alpha = 0.22f * (0.4f + glowIntensity)),
                                    accentSecondary.copy(alpha = 0.14f * (0.4f + glowIntensity)),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .size(artSizeDp)
                        .clip(artShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accentPrimary.copy(alpha = 0.22f),
                                    Color(0xFF0C1329),
                                    accentSecondary.copy(alpha = 0.24f)
                                )
                            ),
                            artShape
                        )
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    accentPrimary.copy(alpha = 0.85f),
                                    Color.White.copy(alpha = 0.35f),
                                    accentSecondary.copy(alpha = 0.80f)
                                )
                            ),
                            shape = artShape
                        )
                        .clickable(enabled = resolved.isInternal && internalTrack != null) { onPickCustomArtwork() }
                        .testTag("player_album_artwork"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = "${resolved.title} album art",
                        tint = accentPrimary.copy(alpha = 0.72f),
                        modifier = Modifier.size(artSizeDp * 0.40f)
                    )
                    if (resolved.isExternal && resolved.externalBitmap != null) {
                        Image(
                            bitmap = remember(resolved.externalBitmap) { resolved.externalBitmap.asImageBitmap() },
                            contentDescription = "${resolved.title} cover image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(artShape)
                        )
                    } else if (!resolved.artworkUri.isNullOrBlank()) {
                        AsyncImage(
                            model = resolved.artworkUri,
                            contentDescription = "${resolved.title} cover image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(artShape)
                        )
                    }

                    if (resolved.isInternal && internalTrack != null && !compactWide) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (hasCustomArtwork) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0A1024).copy(alpha = 0.78f), CircleShape)
                                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                        .clickable { onClearCustomArtwork() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Restore embedded cover art",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A1024).copy(alpha = 0.78f), CircleShape)
                                    .border(1.dp, accentPrimary.copy(alpha = 0.6f), CircleShape)
                                    .clickable { onPickCustomArtwork() }
                                    .testTag("player_pick_artwork_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = "Change cover art",
                                    tint = accentPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = resolved.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val artistLine = buildString {
                    append(resolved.artist)
                    if (showFolderBadge && resolved.album.isNotBlank()) {
                        append(" • ")
                        append(resolved.album)
                    }
                    if (resolved.isInternal && queueSize > 1) {
                        append(" (${currentIndex + 1}/$queueSize)")
                    } else if (resolved.isExternal && resolved.externalQueue.isNotEmpty()) {
                        val extIdx = resolved.externalQueue.indexOfFirst {
                            it.queueId == resolved.externalActiveQueueItemId
                        }.takeIf { it >= 0 } ?: resolved.externalQueue.indexOfFirst {
                            it.title.equals(resolved.title, ignoreCase = true)
                        }
                        if (extIdx >= 0) {
                            append(" (${extIdx + 1}/${resolved.externalQueue.size})")
                        }
                    }
                }
                Text(
                    text = artistLine,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = accentPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun CompactPlaybackControlsBlock(
    resolved: ResolvedNowPlaying,
    playback: PlaybackUiState,
    isFavorite: Boolean,
    controlScale: Float,
    accentPrimary: Color,
    accentSecondary: Color,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val skipIconDp = (26f * controlScale).coerceIn(22f, 34f).dp
    val playButtonDp = (52f * controlScale).coerceIn(48f, 68f).dp
    val playIconDp = (28f * controlScale).coerceIn(24f, 36f).dp
    val secIconDp = (19f * controlScale).coerceIn(17f, 24f).dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_compact_controls"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("player_prev_button")
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", modifier = Modifier.size(skipIconDp))
            }

            Box(contentAlignment = Alignment.Center) {
                if (resolved.isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(playButtonDp + 10.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(accentPrimary.copy(alpha = 0.34f), Color.Transparent)
                                )
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .size(playButtonDp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(accentPrimary, accentSecondary)), CircleShape)
                        .border(1.1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        .clickable { onTogglePlayPause() }
                        .testTag("player_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (resolved.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (resolved.isPlaying) "Pause" else "Play",
                        tint = Color(0xFF040714),
                        modifier = Modifier.size(playIconDp)
                    )
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("player_next_button")
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", modifier = Modifier.size(skipIconDp))
            }
        }

        if (resolved.isInternal && playback.currentTrack != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffleEnabled) accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(secIconDp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_repeat_button")
                ) {
                    Icon(
                        imageVector = if (playback.repeatMode == RepeatModeOption.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat mode: ${playback.repeatMode.displayName}",
                        tint = if (playback.repeatMode != RepeatModeOption.OFF) accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(secIconDp)
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    enabled = playback.currentTrack != null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite track",
                        tint = if (isFavorite) Color(0xFFFF2E93) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(secIconDp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun UnifiedSeekBarBlock(
    resolved: ResolvedNowPlaying,
    accentPrimary: Color,
    onSeek: (Long) -> Unit
) {
    val dur = resolved.durationMs.coerceAtLeast(1L)
    val seekKey = "${resolved.kind}_${resolved.title}"
    var isScrubbing by remember(seekKey) { mutableStateOf(false) }
    var scrubPosMs by remember(seekKey) { mutableLongStateOf(0L) }
    val displayedPos = when {
        !resolved.hasActiveMedia -> 0L
        isScrubbing -> scrubPosMs
        else -> resolved.positionMs.coerceIn(0L, dur)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_seek_card"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Slider(
            value = if (!resolved.hasActiveMedia) 0f else displayedPos.toFloat(),
            enabled = resolved.supportsSeek && resolved.durationMs > 0L,
            onValueChange = { value ->
                isScrubbing = true
                scrubPosMs = value.toLong().coerceIn(0L, dur)
            },
            onValueChangeFinished = {
                if (resolved.supportsSeek) onSeek(scrubPosMs)
                isScrubbing = false
            },
            valueRange = 0f..dur.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = accentPrimary,
                activeTrackColor = accentPrimary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .testTag("player_seek_slider")
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatMusicDuration(displayedPos),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = accentPrimary,
                modifier = Modifier.testTag("player_seek_current_time")
            )
            if (resolved.isExternal && !resolved.supportsSeek) {
                Text(
                    text = "${resolved.sourceLabel} timeline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (!resolved.hasActiveMedia || resolved.durationMs <= 0L) "0:00" else formatMusicDuration(resolved.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("player_seek_total_time")
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun VisualizerStageSection(
    uiState: MusicStudioUiState,
    layout: MusicStudioLayoutConfig,
    vis: VisualizerSettings,
    c1: Color,
    c2: Color,
    customHeightDp: Int? = null,
    onOpenVisualizerSettings: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onUpdateVisualizer: ((VisualizerSettings) -> VisualizerSettings) -> Unit
) {
    val stageHeight = (customHeightDp ?: layout.visualizerHeightDp.coerceAtLeast(188)).coerceIn(160, 360).dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF050816))
            .combinedClickable(
                onClick = onOpenFullscreen,
                onLongClick = onOpenVisualizerSettings
            )
            .testTag("music_studio_visualizer_stage")
    ) {
        NeonCyberpunkVisualizerCanvas(
            spectrum = uiState.spectrum,
            settings = vis,
            isMiniMode = false,
            activeStyles = uiState.activeVisualizerStyles,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
internal fun QueueWidgetBlock(
    playback: PlaybackUiState,
    accentPrimary: Color,
    onSelectTrack: (MusicTrack) -> Unit,
    onOpenQueueSheet: () -> Unit,
    onOpenLibrary: () -> Unit,
    resolved: ResolvedNowPlaying = ResolvedNowPlaying(),
    onSelectExternalQueueItem: (Long) -> Unit = {}
) {
    val isExternalMode = resolved.isExternal
    val extQueue = resolved.externalQueue
    val hasActiveQueue = if (isExternalMode) extQueue.isNotEmpty() else playback.queue.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_module_queue"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = accentPrimary, modifier = Modifier.size(18.dp))
                val headerLabel = when {
                    isExternalMode && extQueue.isNotEmpty() -> "${resolved.externalQueueTitle ?: "Up Next"} (${extQueue.size})"
                    isExternalMode -> "Up Next • ${resolved.sourceLabel}"
                    else -> "Up Next (${playback.queue.size})"
                }
                Text(
                    text = headerLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasActiveQueue) {
                TextButton(onClick = onOpenQueueSheet, modifier = Modifier.testTag("player_queue_button")) {
                    Text("Full Queue")
                }
            }
        }

        if (isExternalMode) {
            if (extQueue.isEmpty()) {
                Text(
                    text = "Upcoming queue not provided by ${resolved.sourceLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val activeIdx = remember(extQueue, resolved.externalActiveQueueItemId, resolved.title) {
                    extQueue.indexOfFirst { it.queueId == resolved.externalActiveQueueItemId }
                        .takeIf { it >= 0 }
                        ?: extQueue.indexOfFirst { it.title.equals(resolved.title, ignoreCase = true) }
                }
                val previewExternal = remember(extQueue, activeIdx) {
                    val start = activeIdx.coerceAtLeast(0)
                    extQueue.drop(start).take(3).ifEmpty { extQueue.take(3) }
                }
                previewExternal.forEach { item ->
                    val isCurrent = (resolved.externalActiveQueueItemId != -1L && item.queueId == resolved.externalActiveQueueItemId) ||
                        (resolved.externalActiveQueueItemId == -1L && item.title.equals(resolved.title, ignoreCase = true))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent) accentPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                            .clickable { onSelectExternalQueueItem(item.queueId) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isCurrent) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                            contentDescription = item.title,
                            tint = if (isCurrent) accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isCurrent) accentPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.artist.isNotBlank()) {
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else if (playback.queue.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "No queued tracks yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onOpenLibrary, shape = CircleShape) {
                    Text("Browse")
                }
            }
        } else {
            val previewTracks = remember(playback.queue, playback.currentIndex) {
                val start = playback.currentIndex.coerceAtLeast(0)
                playback.queue.drop(start).take(3).ifEmpty { playback.queue.take(3) }
            }
            previewTracks.forEach { t ->
                val isCurrent = playback.currentTrack?.id == t.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isCurrent) accentPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                        .clickable { onSelectTrack(t) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isCurrent) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                        contentDescription = t.title,
                        tint = if (isCurrent) accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = t.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isCurrent) accentPrimary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatMusicDuration(t.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EqualizerWidgetBlock(
    uiState: MusicStudioUiState,
    accentPrimary: Color,
    accentSecondary: Color,
    onSetEqualizerEnabled: (Boolean) -> Unit,
    onApplyHardwarePreset: (Int) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onOpenEqualizerTab: () -> Unit
) {
    val eq = uiState.equalizer
    val bassPct = (eq.bassBoostStrength / 10f).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_module_equalizer"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = accentPrimary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Equalizer & Bass",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Switch(
                    checked = eq.enabled,
                    onCheckedChange = onSetEqualizerEnabled
                )
                TextButton(onClick = onOpenEqualizerTab, modifier = Modifier.testTag("player_equalizer_btn")) {
                    Text("All Bands")
                }
            }
        }

        if (eq.hardwarePresets.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(eq.hardwarePresets.take(6).indices.toList(), key = { it }) { idx ->
                    val label = eq.hardwarePresets[idx]
                    val selected = eq.selectedHardwarePresetIndex == idx
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) accentPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                            .border(0.8.dp, if (selected) accentPrimary else Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable { onApplyHardwarePreset(idx) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) accentPrimary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Bass $bassPct%",
                style = MaterialTheme.typography.labelSmall,
                color = accentSecondary
            )
            Slider(
                value = eq.bassBoostStrength.toFloat().coerceIn(0f, 1000f),
                onValueChange = { onSetBassBoost(it.roundToInt()) },
                valueRange = 0f..1000f,
                modifier = Modifier.weight(1f).height(24.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SleepTimerWidgetBlock(
    remainingSec: Int?,
    accentSecondary: Color,
    onStartSleepTimer: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("music_module_sleep_timer"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = accentSecondary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Sleep Timer",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
            Text(
                text = if (remainingSec != null) {
                    val m = remainingSec / 60
                    val s = remainingSec % 60
                    String.format("%02d:%02d left", m, s)
                } else "Off",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (remainingSec != null) accentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
                val isSelected = (mins == 0 && remainingSec == null) ||
                    (mins > 0 && remainingSec != null && ((remainingSec + 59) / 60) in (mins - 14)..mins)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) accentSecondary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                        .border(0.8.dp, if (isSelected) accentSecondary else Color.White.copy(alpha = 0.14f), CircleShape)
                        .clickable { onStartSleepTimer(mins) }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                        .testTag("sleep_timer_chip_${mins}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                        color = if (isSelected) accentSecondary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
