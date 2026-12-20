package com.example.features.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.features.music.model.MusicStudioLayoutConfig
import com.example.features.music.model.PlaybackUiState
import com.example.features.music.model.ResolvedNowPlaying
import com.example.features.music.model.resolveActiveNowPlaying
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.features.visualizer.model.BrandingPosition
import com.example.features.visualizer.model.VisualizerPlaybackMode
import com.example.features.visualizer.model.VisualizerSettings
import com.example.features.visualizer.model.VisualizerStyle
import com.example.features.visualizer.ui.NeonCyberpunkVisualizerCanvas
import com.example.features.visualizer.ui.SandeepSirAnimatedBranding
import com.example.features.visualizer.ui.VisualizerBackgroundCanvas
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun FullScreenVisualizerScreen(
    playback: PlaybackUiState,
    spectrum: AudioSpectrumFrame,
    settings: VisualizerSettings,
    activeStyles: List<VisualizerStyle> = settings.resolveActiveStyles(emptyList()),
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleStyle: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onStopMic: () -> Unit,
    artworkUriOverride: String? = null,
    resolved: ResolvedNowPlaying = resolveActiveNowPlaying(playback, artworkUriOverride, null, null),
    layout: MusicStudioLayoutConfig = MusicStudioLayoutConfig(),
    onUpdateLayout: (((MusicStudioLayoutConfig) -> MusicStudioLayoutConfig) -> Unit)? = null
) {
    BackHandler { onClose() }

    val (c1, c2, _) = settings.resolvedColors()
    var customizePanelOpen by remember { mutableStateOf(false) }

    val artScale = 1f + spectrum.bassEnergy * 0.06f
    val showArtwork = layout.fullscreenShowArtwork && settings.showAlbumArtInFullscreen
    val artSize = (layout.fullscreenArtworkSizeDp * settings.albumArtSizeScale).roundToInt().coerceIn(88, 220).dp
    val showBranding = layout.fullscreenShowBranding && settings.brandingVisible

    val styleChipText = when (settings.playbackMode) {
        VisualizerPlaybackMode.SINGLE_EFFECT -> settings.style.displayName
        VisualizerPlaybackMode.AUTOMATIC_SHUFFLE -> if (activeStyles.size > 1) {
            "Shuffle • ${activeStyles.size} Mix"
        } else {
            "Shuffle • ${activeStyles.firstOrNull()?.displayName ?: settings.style.displayName}"
        }
        VisualizerPlaybackMode.ALL_TOGETHER -> "All Effects (${activeStyles.size})"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040714))
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Main)
                    val startPos = down.position
                    var dismissed = false
                    while (!dismissed) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        val dist = (change.position - startPos).getDistance()
                        if (dist > touchSlop) {
                            change.consume()
                            dismissed = true
                            onClose()
                        } else if (!change.pressed) {
                            change.consume()
                            dismissed = true
                            onClose()
                        }
                    }
                }
            }
            .testTag("fullscreen_visualizer_screen")
    ) {
        // Layer 1: Background Backdrop Layer
        VisualizerBackgroundCanvas(
            spectrum = spectrum,
            settings = settings,
            isMiniMode = false,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF040714).copy(alpha = 0.42f),
                            Color(0xFF040714).copy(alpha = 0.24f),
                            Color(0xFF040714).copy(alpha = 0.62f)
                        )
                    )
                )
        )

        // Layer 2: Clean Symmetrical Music Interface Layer (always clear & interactive)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Header Actions + Layout Customizer
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color(0xFF0A1024).copy(alpha = 0.78f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .testTag("fullscreen_close_button")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Minimize visualizer", tint = Color.White)
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF0A1024).copy(alpha = 0.80f), CircleShape)
                            .border(1.dp, c1.copy(alpha = 0.58f), CircleShape)
                            .shieldPlayerControlArea()
                            .clickable { onCycleStyle() }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("fullscreen_cycle_style"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c1, modifier = Modifier.size(15.dp))
                        Text(
                            text = styleChipText,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (onUpdateLayout != null) {
                            IconButton(
                                onClick = { customizePanelOpen = !customizePanelOpen },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(
                                        if (customizePanelOpen) c1.copy(alpha = 0.30f)
                                        else Color(0xFF0A1024).copy(alpha = 0.78f),
                                        CircleShape
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                    .testTag("fullscreen_layout_customize_btn")
                            ) {
                                Icon(Icons.Rounded.ViewQuilt, contentDescription = "Customize full-screen layout", tint = Color.White)
                            }
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color(0xFF0A1024).copy(alpha = 0.78f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .testTag("fullscreen_settings_button")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Visualizer studio settings", tint = Color.White)
                        }
                    }
                }

                if (settings.useMicrophoneMode) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        PersistentMicIndicator(
                            sourceStatus = spectrum.sourceStatus,
                            onStopMic = onStopMic
                        )
                    }
                }

                AnimatedVisibility(visible = customizePanelOpen && onUpdateLayout != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF0A1024).copy(alpha = 0.90f))
                            .border(1.dp, c1.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                            .shieldPlayerControlArea()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Full-Screen Layout",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = c1
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Artwork", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Switch(
                                checked = layout.fullscreenShowArtwork,
                                onCheckedChange = { v -> onUpdateLayout?.invoke { it.copy(fullscreenShowArtwork = v) } }
                            )
                        }
                        if (layout.fullscreenShowArtwork) {
                            Text(
                                text = "Artwork Size: ${layout.fullscreenArtworkSizeDp}dp",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1)
                            )
                            Slider(
                                value = layout.fullscreenArtworkSizeDp.toFloat().coerceIn(72f, 220f),
                                onValueChange = { v -> onUpdateLayout?.invoke { it.copy(fullscreenArtworkSizeDp = v.roundToInt()) } },
                                valueRange = 72f..220f
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show SANDEEP SIR Branding", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Switch(
                                checked = layout.fullscreenShowBranding,
                                onCheckedChange = { v -> onUpdateLayout?.invoke { it.copy(fullscreenShowBranding = v) } }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Transport HUD at Bottom", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Switch(
                                checked = layout.fullscreenControlsBottom,
                                onCheckedChange = { v -> onUpdateLayout?.invoke { it.copy(fullscreenControlsBottom = v) } }
                            )
                        }
                    }
                }
            }

            // Optional Top Position Transport Controls
            if (!layout.fullscreenControlsBottom && !customizePanelOpen) {
                FullscreenTransportCard(
                    resolved = resolved,
                    c1 = c1,
                    c2 = c2,
                    onSeek = onSeek,
                    onOpenQueue = onOpenQueue,
                    onPrevious = onPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    onOpenEqualizer = onOpenEqualizer
                )
            }

            // Center Symmetrical Music Card: Branding + Album Art + Title + Artist
            Column(
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = when (settings.brandingPosition) {
                    BrandingPosition.TOP, BrandingPosition.BOTTOM -> Arrangement.SpaceEvenly
                    else -> Arrangement.Center
                }
            ) {
                if (showBranding && settings.brandingPosition == BrandingPosition.TOP) {
                    SandeepSirAnimatedBranding(spectrum = spectrum, settings = settings)
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showBranding && settings.brandingPosition == BrandingPosition.ABOVE_ART) {
                        SandeepSirAnimatedBranding(spectrum = spectrum, settings = settings)
                    }

                    if (showArtwork) {
                        Box(contentAlignment = Alignment.Center) {
                            if (resolved.isExternal && resolved.externalBitmap != null) {
                                Image(
                                    bitmap = remember(resolved.externalBitmap) { resolved.externalBitmap.asImageBitmap() },
                                    contentDescription = "${resolved.title} artwork",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(artSize)
                                        .graphicsLayer {
                                            scaleX = artScale
                                            scaleY = artScale
                                        }
                                        .clip(RoundedCornerShape(24.dp))
                                        .border(1.4.dp, c1.copy(alpha = 0.78f), RoundedCornerShape(24.dp))
                                )
                            } else {
                                TrackArtworkThumb(
                                    artworkUri = resolved.artworkUri ?: artworkUriOverride,
                                    title = resolved.title.ifBlank { "Music Visualizer" },
                                    size = artSize,
                                    cornerRadius = 24.dp,
                                    accentColor = c1,
                                    secondaryColor = c2,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = artScale
                                        scaleY = artScale
                                    }
                                )
                            }
                            if (showBranding && settings.brandingPosition == BrandingPosition.CENTER) {
                                SandeepSirAnimatedBranding(spectrum = spectrum, settings = settings)
                            }
                        }
                    } else if (showBranding && settings.brandingPosition == BrandingPosition.CENTER) {
                        SandeepSirAnimatedBranding(spectrum = spectrum, settings = settings)
                    }

                    if (showBranding && settings.brandingPosition == BrandingPosition.BELOW_ART) {
                        SandeepSirAnimatedBranding(spectrum = spectrum, settings = settings)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF060B1A).copy(alpha = 0.56f))
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        if (resolved.hasActiveMedia) {
                            Text(
                                text = resolved.sourceLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = c1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = resolved.title,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = resolved.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE2E8F0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = spectrum.statusDetail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (showBranding && settings.brandingPosition == BrandingPosition.BOTTOM) {
                    Spacer(modifier = Modifier.height(10.dp))
                    SandeepSirAnimatedBranding(spectrum = spectrum, settings = settings)
                }
            }

            // Bottom Symmetrical Seek Bar & Playback Controls
            if (layout.fullscreenControlsBottom && !customizePanelOpen) {
                FullscreenTransportCard(
                    resolved = resolved,
                    c1 = c1,
                    c2 = c2,
                    onSeek = onSeek,
                    onOpenQueue = onOpenQueue,
                    onPrevious = onPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    onOpenEqualizer = onOpenEqualizer
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Layer 3: Separate Transparent Audio Visualization Overlay ABOVE the Music Interface
        // Non-clickable Canvas preserves full touch interactivity with controls underneath while maintaining transparency.
        NeonCyberpunkVisualizerCanvas(
            spectrum = spectrum,
            settings = settings,
            isMiniMode = false,
            activeStyles = activeStyles,
            transparentOverlay = true,
            modifier = Modifier
                .fillMaxSize()
                .testTag("fullscreen_transparent_overlay_visualizer")
        )
    }
}

@Composable
private fun FullscreenTransportCard(
    resolved: ResolvedNowPlaying,
    c1: Color,
    c2: Color,
    onSeek: (Long) -> Unit,
    onOpenQueue: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenEqualizer: () -> Unit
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
            .widthIn(max = 620.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF0A1024).copy(alpha = 0.80f), RoundedCornerShape(26.dp))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(c1.copy(alpha = 0.48f), c2.copy(alpha = 0.48f))),
                shape = RoundedCornerShape(26.dp)
            )
            .shieldPlayerControlArea()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("fullscreen_transport_card"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (resolved.hasActiveMedia && resolved.durationMs > 0L) {
            Slider(
                value = displayedPos.toFloat(),
                enabled = resolved.supportsSeek,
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
                    thumbColor = c1,
                    activeTrackColor = c1,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .testTag("fullscreen_seek_slider")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMusicDuration(displayedPos),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = c1
                )
                Text(
                    text = formatMusicDuration(resolved.durationMs),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = Color(0xFF94A3B8)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenQueue,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = "Open queue", tint = Color(0xFFCBD5E1))
            }

            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("fullscreen_prev_button")
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = Color.White, modifier = Modifier.size(32.dp))
            }

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(c1, c2)), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    .clickable { onTogglePlayPause() }
                    .testTag("fullscreen_play_pause"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (resolved.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (resolved.isPlaying) "Pause" else "Play",
                    tint = Color(0xFF040714),
                    modifier = Modifier.size(32.dp)
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("fullscreen_next_button")
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = Color.White, modifier = Modifier.size(32.dp))
            }

            IconButton(
                onClick = onOpenEqualizer,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.Equalizer, contentDescription = "Equalizer", tint = Color(0xFFCBD5E1))
            }
        }
    }
}

private fun Modifier.shieldPlayerControlArea(): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            event.changes.forEach { change ->
                if (!change.isConsumed) {
                    change.consume()
                }
            }
            if (event.changes.none { it.pressed }) break
        }
    }
}

