package com.example.core.navigation.dock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import com.example.features.music.model.ExternalMediaSessionInfo
import com.example.features.music.model.PlaybackUiState
import com.example.features.music.model.resolveActiveNowPlaying
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class ExtractedAlbumColors(
    val primary: Color? = null,
    val secondary: Color? = null
)

/**
 * Extracts vibrant/muted album art accents asynchronously via androidx.palette.graphics.Palette
 * and caches per artwork key so frame renders do zero image decoding.
 */
@Composable
fun rememberAlbumArtPaletteColors(
    artworkUri: String?,
    externalBitmap: Bitmap?,
    enabled: Boolean
): ExtractedAlbumColors {
    val context = LocalContext.current
    var result by remember(enabled) { mutableStateOf(ExtractedAlbumColors()) }

    LaunchedEffect(enabled, artworkUri, externalBitmap) {
        if (!enabled) {
            result = ExtractedAlbumColors()
            return@LaunchedEffect
        }
        val colors = withContext(Dispatchers.Default) {
            val bmp = externalBitmap ?: artworkUri?.let { uriStr ->
                runCatching {
                    val uri = Uri.parse(uriStr)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                }.getOrNull()
            }
            if (bmp == null) {
                ExtractedAlbumColors()
            } else {
                val palette = runCatching { Palette.from(bmp).maximumColorCount(12).generate() }.getOrNull()
                val pInt = palette?.getVibrantColor(0)?.takeIf { it != 0 }
                    ?: palette?.getLightVibrantColor(0)?.takeIf { it != 0 }
                    ?: palette?.getDominantColor(0)?.takeIf { it != 0 }
                val sInt = palette?.getMutedColor(0)?.takeIf { it != 0 }
                    ?: palette?.getDarkVibrantColor(0)?.takeIf { it != 0 }
                ExtractedAlbumColors(
                    primary = pInt?.let { Color(it) },
                    secondary = sInt?.let { Color(it) }
                )
            }
        }
        result = colors
    }
    return result
}

/**
 * Tracks whether the screen is interactive & app is in foreground so reactive audio/border loops
 * halt immediately when backgrounded or screen turns off.
 */
@Composable
fun rememberIsDockForegroundActive(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isStarted by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    var isScreenOn by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> isStarted = true
                Lifecycle.Event.ON_STOP -> isStarted = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val screenReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> isScreenOn = false
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> isScreenOn = true
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(screenReceiver, filter)
            }
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { context.unregisterReceiver(screenReceiver) }
        }
    }

    return isStarted && isScreenOn
}

/**
 * Floating Now Playing pill shown above the Dock outside Music Studio.
 * Displays internal track or external MediaSession honestly; external seek slider appears ONLY
 * when external MediaSession explicitly advertises PlaybackState.ACTION_SEEK_TO.
 */
@Composable
fun NowPlayingDockBubble(
    visible: Boolean,
    internalPlayback: PlaybackUiState,
    internalArtworkUri: String?,
    externalSession: ExternalMediaSessionInfo?,
    externalArtwork: Bitmap?,
    accentColor: Color,
    isDarkGlass: Boolean,
    onOpenMusicStudio: () -> Unit,
    onTogglePlayPause: (isExternal: Boolean) -> Unit,
    onPrev: (isExternal: Boolean) -> Unit,
    onNext: (isExternal: Boolean) -> Unit,
    onSeek: (isExternal: Boolean, posMs: Long) -> Unit,
    modifier: Modifier = Modifier,
    preferInternalSource: Boolean = false
) {
    val resolved = resolveActiveNowPlaying(
        internalPlayback = internalPlayback,
        internalArtworkUri = internalArtworkUri,
        externalSession = externalSession,
        externalBitmap = externalArtwork,
        preferInternalSource = preferInternalSource
    )
    val isExternal = resolved.isExternal
    val active = visible && resolved.hasActiveMedia

    AnimatedVisibility(
        visible = active,
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = slideOutVertically { it / 2 } + fadeOut(),
        modifier = modifier
    ) {
        val title = resolved.title
        val subtitle = if (isExternal) {
            "${resolved.sourceLabel} • ${resolved.artist}"
        } else {
            resolved.artist
        }
        val isPlaying = resolved.isPlaying
        val canSeek = resolved.supportsSeek && resolved.durationMs > 0L
        val posMs = resolved.positionMs
        val durMs = resolved.durationMs

        val bg = if (isDarkGlass) Color(0xFF0E1629).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f)
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(bg)
                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenMusicStudio)
                .testTag("dock_now_playing_bubble")
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isExternal && resolved.externalBitmap != null -> Image(
                            bitmap = remember(resolved.externalBitmap) { resolved.externalBitmap.asImageBitmap() },
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(38.dp)
                        )
                        !resolved.artworkUri.isNullOrBlank() -> AsyncImage(
                            model = resolved.artworkUri,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(38.dp)
                        )
                        else -> Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accentColor)
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onPrev(isExternal) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", modifier = Modifier.size(20.dp))
                }
                IconButton(
                    onClick = { onTogglePlayPause(isExternal) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.20f))
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = { onNext(isExternal) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", modifier = Modifier.size(20.dp))
                }
            }

            if (canSeek && durMs > 0L) {
                Slider(
                    value = posMs.toFloat().coerceIn(0f, durMs.toFloat()),
                    onValueChange = { onSeek(isExternal, it.toLong()) },
                    valueRange = 0f..durMs.toFloat(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                )
            }
        }
    }
}
