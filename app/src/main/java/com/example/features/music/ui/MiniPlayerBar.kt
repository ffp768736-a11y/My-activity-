package com.example.features.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.features.music.model.PlaybackUiState
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.features.visualizer.model.VisualizerSettings
import com.example.features.visualizer.ui.NeonCyberpunkVisualizerCanvas

@Composable
fun MiniPlayerBar(
    playback: PlaybackUiState,
    spectrum: AudioSpectrumFrame,
    settings: VisualizerSettings,
    onOpenMusicStudio: () -> Unit,
    onOpenFullscreenVisualizer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
    artworkUriOverride: String? = null
) {
    val track = playback.currentTrack ?: return
    val (c1, c2, _) = settings.resolvedColors()
    val cardShape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .height(74.dp)
            .clip(cardShape)
            .background(Color(0xFF0A1126).copy(alpha = 0.90f), cardShape)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(c1.copy(alpha = 0.55f), c2.copy(alpha = 0.45f))),
                shape = cardShape
            )
            .clickable { onOpenMusicStudio() }
            .testTag("mini_player_bar")
    ) {
        // Upgraded mini-visualizer sharing the EXACT same 12 styles & settings as Full-Screen!
        NeonCyberpunkVisualizerCanvas(
            spectrum = spectrum,
            settings = settings,
            isMiniMode = true,
            modifier = Modifier
                .fillMaxSize()
                .clip(cardShape)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF070B1A).copy(alpha = 0.80f),
                            Color(0xFF070B1A).copy(alpha = 0.55f),
                            Color(0xFF070B1A).copy(alpha = 0.82f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtworkThumb(
                artworkUri = artworkUriOverride ?: track.artworkUriString,
                title = track.title,
                size = 48.dp,
                cornerRadius = 14.dp,
                accentColor = c1,
                secondaryColor = c2
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} • ${settings.style.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c1.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(c1.copy(alpha = 0.22f), CircleShape)
                        .testTag("mini_player_play_pause")
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onOpenFullscreenVisualizer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_fullscreen")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "Open full-screen visualizer",
                        tint = c1
                    )
                }
            }
        }
    }
}
