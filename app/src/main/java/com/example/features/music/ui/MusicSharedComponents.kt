package com.example.features.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.features.music.model.ExternalQueueItem
import com.example.features.music.model.MusicTrack
import com.example.features.visualizer.model.AudioSourceStatus
import java.util.Locale

fun formatMusicDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

@Composable
fun TrackArtworkThumb(
    artworkUri: String?,
    title: String,
    size: Dp,
    cornerRadius: Dp = 18.dp,
    accentColor: Color = LocalLiquidGlassConfig.current.accentColor,
    secondaryColor: Color = LocalLiquidGlassConfig.current.secondaryColor,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accentColor.copy(alpha = 0.25f),
                        Color(0xFF0E152E),
                        secondaryColor.copy(alpha = 0.28f)
                    )
                ),
                shape
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(accentColor.copy(alpha = 0.7f), secondaryColor.copy(alpha = 0.5f))),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Album,
            contentDescription = "$title artwork placeholder",
            tint = accentColor.copy(alpha = 0.75f),
            modifier = Modifier.size(size * 0.45f)
        )
        if (!artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = artworkUri,
                contentDescription = "$title album art",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(shape)
            )
        }
    }
}

@Composable
fun PersistentMicIndicator(
    sourceStatus: AudioSourceStatus,
    onStopMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillColor = if (sourceStatus == AudioSourceStatus.ACTIVE_MICROPHONE_FFT) {
        Color(0xFFFF2E93)
    } else {
        Color(0xFFF59E0B)
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFF0A0F24).copy(alpha = 0.88f), CircleShape)
            .border(1.dp, pillColor.copy(alpha = 0.85f), CircleShape)
            .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
            .testTag("persistent_mic_indicator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = "Microphone live analysis active",
            tint = pillColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = if (sourceStatus == AudioSourceStatus.ACTIVE_MICROPHONE_FFT) {
                "MIC LIVE • Not Recorded"
            } else {
                "MIC STANDBY"
            },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillColor.copy(alpha = 0.25f), CircleShape)
                .clickable { onStopMic() }
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("stop_mic_button")
        ) {
            Text(
                text = "Stop",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queue: List<MusicTrack>,
    currentIndex: Int,
    onSelectTrack: (MusicTrack) -> Unit,
    onDismiss: () -> Unit,
    isExternal: Boolean = false,
    externalSourceLabel: String = "",
    externalQueueTitle: String? = null,
    externalQueue: List<ExternalQueueItem> = emptyList(),
    externalActiveQueueItemId: Long = -1L,
    externalCurrentTitle: String = "",
    onSelectExternalQueueItem: (Long) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0B1124)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isExternal) {
                            externalQueueTitle ?: "$externalSourceLabel Queue"
                        } else {
                            "Playback Queue"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isExternal) {
                            "${externalQueue.size} track(s) in queue"
                        } else {
                            "${queue.size} track(s) in queue"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close queue",
                        tint = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (isExternal) {
                if (externalQueue.isEmpty()) {
                    Text(
                        text = "$externalSourceLabel did not publish an upcoming queue for this track.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(externalQueue, key = { idx, item -> "${idx}_${item.queueId}" }) { _, item ->
                            val active = (externalActiveQueueItemId != -1L && item.queueId == externalActiveQueueItemId) ||
                                (externalActiveQueueItemId == -1L && item.title.equals(externalCurrentTitle, ignoreCase = true))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (active) Color(0xFF00F5FF).copy(alpha = 0.16f)
                                        else Color.White.copy(alpha = 0.05f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (active) Color(0xFF00F5FF).copy(alpha = 0.65f)
                                        else Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        onSelectExternalQueueItem(item.queueId)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TrackArtworkThumb(
                                    artworkUri = item.artworkUri,
                                    title = item.title,
                                    size = 44.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (active) Color(0xFF00F5FF) else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF94A3B8),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (active) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                    contentDescription = if (active) "Now playing" else "Play track",
                                    tint = if (active) Color(0xFF00F5FF) else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }
            } else if (queue.isEmpty()) {
                Text(
                    text = "Queue is empty. Pick a song from your Library to start playback.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(queue, key = { idx, t -> "${idx}_${t.id}" }) { index, track ->
                        val active = index == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) Color(0xFF00F5FF).copy(alpha = 0.16f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (active) Color(0xFF00F5FF).copy(alpha = 0.65f)
                                    else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    onSelectTrack(track)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtworkThumb(
                                artworkUri = track.artworkUriString,
                                title = track.title,
                                size = 44.dp,
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (active) Color(0xFF00F5FF) else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.artist} • ${formatMusicDuration(track.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (active) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                contentDescription = if (active) "Now playing" else "Play track",
                                tint = if (active) Color(0xFF00F5FF) else Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
