package com.example.features.music.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.designsystem.LiquidGlassCard
import com.example.features.music.model.MusicTrack
import com.example.features.music.model.PlaybackUiState
import com.example.features.music.model.RepeatModeOption
import com.example.features.music.model.ResolvedNowPlaying

/**
 * Compact, single-card glass Music Player combining artwork, metadata, source switching,
 * seek timeline, primary/secondary transport controls, and quick links to Library, Queue,
 * Equalizer, and Sleep Timer.
 *
 * Intentionally rendered above the untouched VisualizerStageSection so the audio visualizer
 * keeps its exact layout, rendering, colors, and animations.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompactUnifiedMusicPlayerCard(
    resolved: ResolvedNowPlaying,
    internalTrack: MusicTrack?,
    playback: PlaybackUiState,
    hasBothSources: Boolean,
    hasCustomArtwork: Boolean,
    isFavorite: Boolean,
    showFolderBadge: Boolean,
    swipeOffsetPx: Float,
    controlScale: Float,
    accentPrimary: Color,
    accentSecondary: Color,
    onToggleSourcePreference: () -> Unit,
    onPickCustomArtwork: () -> Unit,
    onClearCustomArtwork: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSources: () -> Unit,
    onSwipePrevious: () -> Unit,
    onSwipeNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSleepPicker by remember { mutableStateOf(false) }

    val queueSummary = remember(resolved, playback.queue.size, playback.currentIndex) {
        when {
            resolved.isInternal && playback.queue.size > 1 -> "${playback.currentIndex + 1}/${playback.queue.size}"
            resolved.isExternal && resolved.externalQueue.isNotEmpty() -> {
                val extIdx = resolved.externalQueue.indexOfFirst {
                    it.queueId == resolved.externalActiveQueueItemId
                }.takeIf { it >= 0 } ?: resolved.externalQueue.indexOfFirst {
                    it.title.equals(resolved.title, ignoreCase = true)
                }
                if (extIdx >= 0) "${extIdx + 1}/${resolved.externalQueue.size}" else "${resolved.externalQueue.size}"
            }
            else -> null
        }
    }

    val skipIconDp = (26f * controlScale).coerceIn(22f, 32f).dp
    val playBtnDp = (50f * controlScale).coerceIn(48f, 60f).dp
    val playIconDp = (26f * controlScale).coerceIn(24f, 32f).dp
    val secIconDp = (19f * controlScale).coerceIn(17f, 22f).dp

    LiquidGlassCard(
        cardId = "music_compact_unified_player",
        cornerRadius = 22.dp,
        contentPadding = 12.dp,
        highlightColor = accentPrimary,
        modifier = modifier
            .fillMaxWidth()
            .testTag("music_compact_unified_player_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: Compact artwork + Track metadata + Source badge & switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = swipeOffsetPx * 0.45f }
                    .pointerInput(resolved.title, playback.queue.size) {
                        var offset = 0f
                        var triggered = false
                        detectHorizontalDragGestures(
                            onDragStart = {
                                offset = 0f
                                triggered = false
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                offset = (offset + dragAmount).coerceIn(-110f, 110f)
                                if (!triggered && offset <= -68f) {
                                    triggered = true
                                    onSwipeNext()
                                } else if (!triggered && offset >= 68f) {
                                    triggered = true
                                    onSwipePrevious()
                                }
                            }
                        )
                    }
                    .testTag("player_artwork_swipe_card"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accentPrimary.copy(alpha = 0.28f),
                                    accentSecondary.copy(alpha = 0.22f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = accentPrimary.copy(alpha = if (resolved.isPlaying) 0.72f else 0.35f),
                            shape = RoundedCornerShape(15.dp)
                        )
                        .clickable(enabled = resolved.isInternal && internalTrack != null) {
                            onPickCustomArtwork()
                        }
                        .testTag("player_compact_artwork"),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        resolved.isExternal && resolved.externalBitmap != null -> {
                            Image(
                                bitmap = remember(resolved.externalBitmap) { resolved.externalBitmap.asImageBitmap() },
                                contentDescription = resolved.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        !resolved.artworkUri.isNullOrBlank() -> {
                            AsyncImage(
                                model = resolved.artworkUri,
                                contentDescription = resolved.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = if (resolved.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                                contentDescription = "Track artwork",
                                tint = accentPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    if (resolved.isInternal && internalTrack != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Pick custom artwork",
                                tint = accentPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (resolved.hasActiveMedia) resolved.title else "Ready to Play",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("player_compact_title")
                    )
                    val subtitle = when {
                        !resolved.hasActiveMedia -> "Open Library or play YouTube Music / JioSaavn"
                        else -> buildString {
                            append(resolved.artist)
                            if (showFolderBadge && resolved.album.isNotBlank()) {
                                append(" • ")
                                append(resolved.album)
                            }
                            if (queueSummary != null) {
                                append(" ($queueSummary)")
                            }
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (resolved.hasActiveMedia) accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accentPrimary.copy(alpha = 0.14f))
                                .border(0.75.dp, accentPrimary.copy(alpha = 0.45f), CircleShape)
                                .clickable { onOpenSources() }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("player_source_badge")
                        ) {
                            Text(
                                text = resolved.sourceLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = accentPrimary,
                                maxLines = 1
                            )
                        }

                        if (hasCustomArtwork && resolved.isInternal && internalTrack != null) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .clickable { onClearCustomArtwork() }
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Reset cover art", modifier = Modifier.size(11.dp))
                                    Text("Reset Art", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                if (hasBothSources) {
                    IconButton(
                        onClick = onToggleSourcePreference,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_switch_source_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Switch audio source",
                            tint = accentPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Row 2: Seek bar + current/total durations (reuses existing UnifiedSeekBarBlock)
            UnifiedSeekBarBlock(
                resolved = resolved,
                accentPrimary = accentPrimary,
                onSeek = onSeek
            )

            // Row 3: Unified transport controls (Shuffle/Prev/Play-Pause/Next/Repeat + Favorite)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_compact_controls"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    enabled = resolved.isInternal && internalTrack != null,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Toggle shuffle",
                        tint = when {
                            !(resolved.isInternal && internalTrack != null) -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                            playback.shuffleEnabled -> accentPrimary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(secIconDp)
                    )
                }

                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("player_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(skipIconDp)
                    )
                }

                Box(contentAlignment = Alignment.Center) {
                    if (resolved.isPlaying) {
                        Box(
                            modifier = Modifier
                                .size(playBtnDp + 8.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(accentPrimary.copy(alpha = 0.30f), Color.Transparent)
                                    )
                                )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(playBtnDp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(accentPrimary, accentSecondary)), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape)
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
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(skipIconDp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (resolved.isInternal && internalTrack != null) {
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
                    } else {
                        IconButton(
                            onClick = onOpenSources,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_sources_icon_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Connected music sources",
                                tint = accentPrimary,
                                modifier = Modifier.size(secIconDp)
                            )
                        }
                    }
                }
            }

            // Row 4: Integrated quick access pills (Library, Queue, Equalizer, Favorite/Timer)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactPlayerActionPill(
                    label = "Library",
                    icon = Icons.Rounded.LibraryMusic,
                    accent = accentPrimary,
                    onClick = onOpenLibrary,
                    testTag = "player_quick_library_btn"
                )
                CompactPlayerActionPill(
                    label = if (queueSummary != null) "Queue $queueSummary" else "Queue",
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    accent = accentPrimary,
                    onClick = onOpenQueue,
                    testTag = "player_quick_queue_btn"
                )
                CompactPlayerActionPill(
                    label = "EQ",
                    icon = Icons.Rounded.Equalizer,
                    accent = accentSecondary,
                    onClick = onOpenEqualizer,
                    testTag = "player_quick_eq_btn"
                )
                if (resolved.isInternal && internalTrack != null) {
                    CompactPlayerActionPill(
                        label = if (isFavorite) "Liked" else "Like",
                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        accent = if (isFavorite) Color(0xFFFF2E93) else accentPrimary,
                        active = isFavorite,
                        onClick = onToggleFavorite,
                        testTag = "player_favorite_button"
                    )
                }
                val sleepRemainingSec = playback.sleepTimerRemainingSec ?: 0
                CompactPlayerActionPill(
                    label = if (sleepRemainingSec > 0) {
                        "${(sleepRemainingSec + 59) / 60}m"
                    } else {
                        "Timer"
                    },
                    icon = Icons.Rounded.Bedtime,
                    accent = accentSecondary,
                    active = sleepRemainingSec > 0 || showSleepPicker,
                    onClick = { showSleepPicker = !showSleepPicker },
                    testTag = "player_quick_timer_btn"
                )
            }

            AnimatedVisibility(visible = showSleepPicker) {
                val sleepRemainingSec = playback.sleepTimerRemainingSec ?: 0
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, label) ->
                        val active = (mins == 0 && sleepRemainingSec <= 0)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    if (active) accentSecondary.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .border(
                                    0.8.dp,
                                    if (active) accentSecondary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
                                    CircleShape
                                )
                                .clickable {
                                    onStartSleepTimer(mins)
                                    showSleepPicker = false
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("player_sleep_timer_${mins}m"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) accentSecondary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactPlayerActionPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    active: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(
                if (active) accent.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
            )
            .border(
                width = if (active) 1.dp else 0.75.dp,
                color = if (active) accent.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (active) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
