package com.example.features.music.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.designsystem.parseHexColor
import com.example.features.visualizer.model.AnimationDirection
import com.example.features.visualizer.model.AudioSpectrumFrame
import com.example.features.visualizer.model.AutoMusicPlayerPolicy
import com.example.features.visualizer.model.BrandingFontChoice
import com.example.features.visualizer.model.BrandingPosition
import com.example.features.visualizer.model.EffectLayerConfig
import com.example.features.visualizer.model.SandeepBrandingAnimation
import com.example.features.visualizer.model.VisualizerBackgroundEffect
import com.example.features.visualizer.model.VisualizerColorMode
import com.example.features.visualizer.model.VisualizerColorPalette
import com.example.features.visualizer.model.VisualizerPlaybackMode
import com.example.features.visualizer.model.VisualizerSettings
import com.example.features.visualizer.model.VisualizerShuffleEngine
import com.example.features.visualizer.model.VisualizerShufflePool
import com.example.features.visualizer.model.VisualizerStyle
import com.example.features.visualizer.ui.NeonCyberpunkVisualizerCanvas
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VisualizerSettingsSheet(
    settings: VisualizerSettings,
    activeStyles: List<VisualizerStyle> = settings.resolveActiveStyles(emptyList()),
    spectrum: AudioSpectrumFrame,
    hasMicPermission: Boolean,
    onPermissionResult: () -> Unit,
    onUpdateSettings: ((VisualizerSettings) -> VisualizerSettings) -> Unit,
    onSetPlaybackMode: (VisualizerPlaybackMode) -> Unit = { m -> onUpdateSettings { it.copy(playbackMode = m) } },
    onTriggerShuffleNow: () -> Unit = {},
    onUpdateEffectLayer: (VisualizerStyle, (EffectLayerConfig) -> EffectLayerConfig) -> Unit = { st, tr ->
        onUpdateSettings { it.withLayer(st, tr) }
    },
    onResetEffectLayer: (VisualizerStyle) -> Unit = { st ->
        onUpdateSettings { it.copy(effectLayers = it.effectLayers + (st.name to EffectLayerConfig.defaultFor(st))) }
    },
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onPermissionResult()
        if (granted) {
            onUpdateSettings { it.copy(useMicrophoneMode = true) }
        }
    }

    var studioTab by remember { mutableIntStateOf(0) }
    var editingLayerStyle by remember { mutableStateOf(settings.style) }
    val studioTabs = listOf("Modes & Shuffle", "Layer Studio", "Colors & Motion", "Stage & Mic")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF090F22)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(660.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Visualization Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = spectrum.statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onResetDefaults,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("vis_reset_defaults")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset visualizer settings", tint = Color(0xFF94A3B8))
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close visualizer studio", tint = Color.White)
                    }
                }
            }

            // Pinned Real-Time Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF040714))
                    .border(1.dp, Color(0xFF00F5FF).copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .testTag("vis_studio_live_preview")
            ) {
                NeonCyberpunkVisualizerCanvas(
                    spectrum = spectrum,
                    settings = settings,
                    isMiniMode = true,
                    activeStyles = activeStyles,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF040714).copy(alpha = 0.72f))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF00F5FF), modifier = Modifier.size(12.dp))
                    Text(
                        text = "${settings.playbackMode.displayName}: ${activeStyles.joinToString(" + ") { it.displayName }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Studio Category Switcher
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(studioTabs.size) { index ->
                    StudioChoicePill(
                        label = studioTabs[index],
                        selected = studioTab == index,
                        onClick = { studioTab = index }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (studioTab) {
                    0 -> {
                        // Playback Modes
                        item {
                            StudioGlassBlock("Visualization Playback Mode") {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VisualizerPlaybackMode.entries) { mode ->
                                        StudioChoicePill(
                                            label = mode.displayName,
                                            selected = settings.playbackMode == mode,
                                            onClick = { onSetPlaybackMode(mode) }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when (settings.playbackMode) {
                                        VisualizerPlaybackMode.SINGLE_EFFECT -> "Runs one selected audio visualization effect."
                                        VisualizerPlaybackMode.AUTOMATIC_SHUFFLE -> "Automatically switches effects smoothly every ${settings.shuffleIntervalSec}s."
                                        VisualizerPlaybackMode.ALL_TOGETHER -> "Runs ${activeStyles.size} enabled effects simultaneously as transparent layers."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }

                        if (settings.playbackMode == VisualizerPlaybackMode.AUTOMATIC_SHUFFLE) {
                            item {
                                StudioGlassBlock("Automatic Visualization Shuffle") {
                                    Text("Switch Interval", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VisualizerShuffleEngine.supportedIntervalsSec.forEach { sec ->
                                            StudioChoicePill(
                                                label = "${sec}s",
                                                selected = settings.shuffleIntervalSec == sec,
                                                onClick = { onUpdateSettings { it.copy(shuffleIntervalSec = sec) } }
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        OutlinedButton(
                                            onClick = onTriggerShuffleNow,
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Next", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Shuffle Pool", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A3B8))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(VisualizerShufflePool.entries) { pool ->
                                            StudioChoicePill(
                                                label = pool.displayName,
                                                selected = settings.shufflePool == pool,
                                                onClick = { onUpdateSettings { it.copy(shufflePool = pool) } }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 12 Effects Selector + Layer Enablement
                        item {
                            StudioGlassBlock("12 Visualization Effects") {
                                if (settings.playbackMode != VisualizerPlaybackMode.SINGLE_EFFECT) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                VisualizerStyle.entries.forEach { st ->
                                                    onUpdateEffectLayer(st) { it.copy(enabled = true) }
                                                }
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Enable All 12") }
                                        OutlinedButton(
                                            onClick = {
                                                VisualizerStyle.entries.forEach { st ->
                                                    onUpdateEffectLayer(st) { it.copy(enabled = (st == settings.style)) }
                                                }
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Solo Current") }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VisualizerStyle.entries.forEach { style ->
                                        val layer = settings.layerFor(style)
                                        val isPrimary = settings.style == style
                                        val isRunning = style in activeStyles
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (isPrimary) Color(0xFF00F5FF).copy(alpha = 0.14f)
                                                    else Color.White.copy(alpha = 0.04f)
                                                )
                                                .border(
                                                    width = if (isPrimary) 1.2.dp else 0.8.dp,
                                                    color = if (isPrimary) Color(0xFF00F5FF) else Color.White.copy(alpha = 0.12f),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable {
                                                    editingLayerStyle = style
                                                    onUpdateSettings { it.copy(style = style) }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                .testTag("vis_style_${style.name}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = style.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (isRunning) Color(0xFF00F5FF) else Color.White
                                                    )
                                                    if (isRunning) {
                                                        Text(
                                                            text = "LIVE",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFF34D399)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = style.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF94A3B8),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                TextButton(
                                                    onClick = {
                                                        editingLayerStyle = style
                                                        studioTab = 1
                                                    }
                                                ) {
                                                    Text("Edit", style = MaterialTheme.typography.labelSmall)
                                                }
                                                Switch(
                                                    checked = layer.enabled,
                                                    onCheckedChange = { en ->
                                                        onUpdateEffectLayer(style) { it.copy(enabled = en) }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Independent Effect Layer Editor
                        item {
                            StudioGlassBlock("Select Layer to Customize") {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VisualizerStyle.entries, key = { it.name }) { style ->
                                        StudioChoicePill(
                                            label = style.displayName,
                                            selected = editingLayerStyle == style,
                                            onClick = { editingLayerStyle = style }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val layer = settings.layerFor(editingLayerStyle)
                            StudioGlassBlock("${editingLayerStyle.displayName} Layer Controls") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Layer Enabled", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { onResetEffectLayer(editingLayerStyle) }) {
                                            Text("Reset Layer")
                                        }
                                        Switch(
                                            checked = layer.enabled,
                                            onCheckedChange = { en -> onUpdateEffectLayer(editingLayerStyle) { it.copy(enabled = en) } }
                                        )
                                    }
                                }

                                StudioLabeledSlider(
                                    label = "Layer Transparency / Opacity (${(layer.opacity * 100).roundToInt()}%)",
                                    value = layer.opacity,
                                    range = 0.10f..1.0f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(opacity = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Layer Scale (${(layer.scale * 100).roundToInt()}%)",
                                    value = layer.scale,
                                    range = 0.50f..1.60f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(scale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Horizontal Offset (${(layer.offsetX * 100).roundToInt()}%)",
                                    value = layer.offsetX,
                                    range = -0.35f..0.35f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(offsetX = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Vertical Offset (${(layer.offsetY * 100).roundToInt()}%)",
                                    value = layer.offsetY,
                                    range = -0.35f..0.35f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(offsetY = v) } }
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Layer Color Mode", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VisualizerColorMode.entries) { mode ->
                                        StudioChoicePill(
                                            label = mode.displayName,
                                            selected = layer.colorMode == mode,
                                            onClick = { onUpdateEffectLayer(editingLayerStyle) { it.copy(colorMode = mode) } }
                                        )
                                    }
                                }

                                if (layer.colorMode != VisualizerColorMode.PALETTE_GRADIENT) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    RgbAndHexColorEditor(
                                        colorMode = layer.colorMode,
                                        primaryHex = layer.primaryHex,
                                        secondaryHex = layer.secondaryHex,
                                        tertiaryHex = layer.tertiaryHex,
                                        onPrimaryChange = { hex -> onUpdateEffectLayer(editingLayerStyle) { it.copy(primaryHex = hex) } },
                                        onSecondaryChange = { hex -> onUpdateEffectLayer(editingLayerStyle) { it.copy(secondaryHex = hex) } },
                                        onTertiaryChange = { hex -> onUpdateEffectLayer(editingLayerStyle) { it.copy(tertiaryHex = hex) } }
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Layer Direction", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StudioChoicePill(
                                        label = "Global Default",
                                        selected = layer.direction == null,
                                        onClick = { onUpdateEffectLayer(editingLayerStyle) { it.copy(direction = null) } }
                                    )
                                    AnimationDirection.entries.forEach { dir ->
                                        StudioChoicePill(
                                            label = dir.displayName,
                                            selected = layer.direction == dir,
                                            onClick = { onUpdateEffectLayer(editingLayerStyle) { it.copy(direction = dir) } }
                                        )
                                    }
                                }

                                StudioLabeledSlider(
                                    label = "Layer Speed (${String.format("%.2fx", layer.speedScale)})",
                                    value = layer.speedScale,
                                    range = 0.4f..2.2f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(speedScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Intensity (${String.format("%.2fx", layer.intensity)})",
                                    value = layer.intensity,
                                    range = 0.4f..2.0f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(intensity = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Wave / Bar Height (${String.format("%.2fx", layer.heightScale)})",
                                    value = layer.heightScale,
                                    range = 0.4f..2.0f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(heightScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Bar Count Scale (${String.format("%.2fx", layer.barCountScale)})",
                                    value = layer.barCountScale,
                                    range = 0.5f..1.5f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(barCountScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Bar Width (${String.format("%.2fx", layer.barWidthScale)})",
                                    value = layer.barWidthScale,
                                    range = 0.4f..1.6f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(barWidthScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Bar Spacing (${String.format("%.2fx", layer.barSpacingScale)})",
                                    value = layer.barSpacingScale,
                                    range = 0.3f..1.6f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(barSpacingScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Particle Size (${String.format("%.2fx", layer.particleSizeScale)})",
                                    value = layer.particleSizeScale,
                                    range = 0.4f..2.0f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(particleSizeScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Glow (${String.format("%.2fx", layer.glowScale)})",
                                    value = layer.glowScale,
                                    range = 0.2f..1.8f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(glowScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Bloom (${(layer.bloomIntensity * 100).roundToInt()}%)",
                                    value = layer.bloomIntensity,
                                    range = 0f..1.4f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(bloomIntensity = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "3D Depth (${(layer.depth3d * 100).roundToInt()}%)",
                                    value = layer.depth3d,
                                    range = 0.2f..1.5f,
                                    onChange = { v -> onUpdateEffectLayer(editingLayerStyle) { it.copy(depth3d = v) } }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Layer Reflections", color = Color.White, style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = layer.reflectionsEnabled,
                                        onCheckedChange = { r -> onUpdateEffectLayer(editingLayerStyle) { it.copy(reflectionsEnabled = r) } }
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        // Global Colors, Speed, Sensitivity, Geometry, Bloom/3D, Overlay Transform
                        item {
                            StudioGlassBlock("Colors, Palettes & RGB/HEX") {
                                Text("Color Mode", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VisualizerColorMode.entries) { mode ->
                                        StudioChoicePill(
                                            label = mode.displayName,
                                            selected = settings.colorMode == mode,
                                            onClick = { onUpdateSettings { it.copy(colorMode = mode) } }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Gradient Presets", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VisualizerColorPalette.entries) { pal ->
                                        StudioChoicePill(
                                            label = pal.displayName,
                                            selected = settings.palette == pal,
                                            onClick = { onUpdateSettings { it.copy(palette = pal) } }
                                        )
                                    }
                                }
                                if (settings.palette == VisualizerColorPalette.CUSTOM_RGB || settings.colorMode != VisualizerColorMode.PALETTE_GRADIENT) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    RgbAndHexColorEditor(
                                        colorMode = settings.colorMode,
                                        primaryHex = settings.customPrimaryHex,
                                        secondaryHex = settings.customSecondaryHex,
                                        tertiaryHex = settings.customTertiaryHex,
                                        onPrimaryChange = { hex -> onUpdateSettings { it.copy(customPrimaryHex = hex) } },
                                        onSecondaryChange = { hex -> onUpdateSettings { it.copy(customSecondaryHex = hex) } },
                                        onTertiaryChange = { hex -> onUpdateSettings { it.copy(customTertiaryHex = hex) } }
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Backdrop Effect", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VisualizerBackgroundEffect.entries) { bg ->
                                        StudioChoicePill(
                                            label = bg.displayName,
                                            selected = settings.backgroundEffect == bg,
                                            onClick = { onUpdateSettings { it.copy(backgroundEffect = bg) } }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            StudioGlassBlock("Animation, Audio Sensitivity & Optics") {
                                Text("Animation Direction", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(AnimationDirection.entries) { dir ->
                                        StudioChoicePill(
                                            label = dir.displayName,
                                            selected = settings.animationDirection == dir,
                                            onClick = { onUpdateSettings { it.copy(animationDirection = dir) } }
                                        )
                                    }
                                }
                                StudioLabeledSlider(
                                    label = "Animation Speed (${String.format("%.2fx", settings.animationSpeed)})",
                                    value = settings.animationSpeed,
                                    range = 0.4f..2.2f,
                                    onChange = { v -> onUpdateSettings { it.copy(animationSpeed = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Audio Sensitivity (${String.format("%.2fx", settings.sensitivity)})",
                                    value = settings.sensitivity,
                                    range = 0.5f..2.5f,
                                    onChange = { v -> onUpdateSettings { it.copy(sensitivity = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Visual Intensity (${String.format("%.2fx", settings.visualIntensity)})",
                                    value = settings.visualIntensity,
                                    range = 0.4f..2.0f,
                                    onChange = { v -> onUpdateSettings { it.copy(visualIntensity = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Bass / Mid / Treble: ${(settings.bassResponse * 100).roundToInt()}% / ${(settings.midResponse * 100).roundToInt()}% / ${(settings.trebleResponse * 100).roundToInt()}%",
                                    value = settings.bassResponse,
                                    range = 0.4f..2.2f,
                                    onChange = { v -> onUpdateSettings { it.copy(bassResponse = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Mid Frequency Response (${String.format("%.2fx", settings.midResponse)})",
                                    value = settings.midResponse,
                                    range = 0.4f..2.0f,
                                    onChange = { v -> onUpdateSettings { it.copy(midResponse = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Treble Response (${String.format("%.2fx", settings.trebleResponse)})",
                                    value = settings.trebleResponse,
                                    range = 0.4f..2.2f,
                                    onChange = { v -> onUpdateSettings { it.copy(trebleResponse = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Fluid Smoothing (${(settings.smoothing * 100).roundToInt()}%)",
                                    value = settings.smoothing,
                                    range = 0.1f..0.90f,
                                    onChange = { v -> onUpdateSettings { it.copy(smoothing = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Bar / Wave Sample Count: ${settings.barCount}",
                                    value = settings.barCount.toFloat(),
                                    range = 16f..96f,
                                    onChange = { v -> onUpdateSettings { it.copy(barCount = v.roundToInt().coerceIn(16, 96)) } }
                                )
                                StudioLabeledSlider(
                                    label = "Wave & Bar Height (${String.format("%.2fx", settings.barHeightScale)})",
                                    value = settings.barHeightScale,
                                    range = 0.5f..2.0f,
                                    onChange = { v -> onUpdateSettings { it.copy(barHeightScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Bar Width (${String.format("%.2fx", settings.barWidthScale)})",
                                    value = settings.barWidthScale,
                                    range = 0.4f..1.5f,
                                    onChange = { v -> onUpdateSettings { it.copy(barWidthScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Bar Spacing (${String.format("%.2fx", settings.barSpacingScale)})",
                                    value = settings.barSpacingScale,
                                    range = 0.15f..1.5f,
                                    onChange = { v -> onUpdateSettings { it.copy(barSpacingScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Particle Density (${(settings.particleDensity * 100).roundToInt()}%)",
                                    value = settings.particleDensity,
                                    range = 0.2f..2.0f,
                                    onChange = { v -> onUpdateSettings { it.copy(particleDensity = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Particle Size (${String.format("%.2fx", settings.particleSizeScale)})",
                                    value = settings.particleSizeScale,
                                    range = 0.4f..2.2f,
                                    onChange = { v -> onUpdateSettings { it.copy(particleSizeScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Neon Glow (${(settings.glowIntensity * 100).roundToInt()}%)",
                                    value = settings.glowIntensity,
                                    range = 0.1f..1.5f,
                                    onChange = { v -> onUpdateSettings { it.copy(glowIntensity = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Bloom Halo (${(settings.bloomIntensity * 100).roundToInt()}%)",
                                    value = settings.bloomIntensity,
                                    range = 0f..1.5f,
                                    onChange = { v -> onUpdateSettings { it.copy(bloomIntensity = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "3D Depth (${(settings.depth3d * 100).roundToInt()}%)",
                                    value = settings.depth3d,
                                    range = 0.2f..1.5f,
                                    onChange = { v -> onUpdateSettings { it.copy(depth3d = v) } }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Mirror Reflections", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = settings.reflectionsEnabled,
                                        onCheckedChange = { r -> onUpdateSettings { it.copy(reflectionsEnabled = r) } }
                                    )
                                }
                            }
                        }

                        item {
                            StudioGlassBlock("Fullscreen Overlay Position, Size & Transparency") {
                                StudioLabeledSlider(
                                    label = "Overlay Transparency (${(settings.overlayOpacity * 100).roundToInt()}%)",
                                    value = settings.overlayOpacity,
                                    range = 0.15f..0.92f,
                                    onChange = { v -> onUpdateSettings { it.copy(overlayOpacity = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Overlay Size Scale (${(settings.overlayScale * 100).roundToInt()}%)",
                                    value = settings.overlayScale,
                                    range = 0.60f..1.40f,
                                    onChange = { v -> onUpdateSettings { it.copy(overlayScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Overlay Horizontal Offset (${(settings.overlayOffsetX * 100).roundToInt()}%)",
                                    value = settings.overlayOffsetX,
                                    range = -0.35f..0.35f,
                                    onChange = { v -> onUpdateSettings { it.copy(overlayOffsetX = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Overlay Vertical Offset (${(settings.overlayOffsetY * 100).roundToInt()}%)",
                                    value = settings.overlayOffsetY,
                                    range = -0.35f..0.35f,
                                    onChange = { v -> onUpdateSettings { it.copy(overlayOffsetY = v) } }
                                )
                            }
                        }
                    }

                    else -> {
                        // Stage, Mic & SANDEEP SIR Branding
                        item {
                            StudioGlassBlock("Live Microphone & Auto-Fullscreen") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = null,
                                            tint = if (settings.useMicrophoneMode) Color(0xFFFF2E93) else Color(0xFF38BDF8)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Live Microphone Mode", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text("Real-time ambient audio FFT", style = MaterialTheme.typography.bodySmall, color = Color(0xFF94A3B8))
                                        }
                                    }
                                    Switch(
                                        checked = settings.useMicrophoneMode,
                                        onCheckedChange = { enable ->
                                            if (enable && !hasMicPermission) {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            } else {
                                                onUpdateSettings { it.copy(useMicrophoneMode = enable) }
                                            }
                                        },
                                        modifier = Modifier.testTag("vis_mic_switch")
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                val normalizedAutoDelay = AutoMusicPlayerPolicy.normalizeInactivityDelaySec(
                                    settings.autoFullscreenDelaySec
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Auto-Open Music Player", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            "Opens after ${normalizedAutoDelay}s of screen inactivity while playing",
                                            color = Color(0xFF94A3B8),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Switch(
                                        checked = settings.autoFullscreenEnabled,
                                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoFullscreenEnabled = v) } },
                                        modifier = Modifier.testTag("auto_player_enable_switch")
                                    )
                                }
                                if (settings.autoFullscreenEnabled) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Inactivity Delay",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF94A3B8)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AutoMusicPlayerPolicy.SUPPORTED_INACTIVITY_DELAYS_SEC.forEach { sec ->
                                            StudioChoicePill(
                                                label = "${sec}s Inactivity",
                                                selected = normalizedAutoDelay == sec,
                                                onClick = {
                                                    onUpdateSettings { it.copy(autoFullscreenDelaySec = sec) }
                                                },
                                                modifier = Modifier.testTag("auto_player_delay_${sec}s")
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Show Album Art in Full-Screen", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = settings.showAlbumArtInFullscreen,
                                        onCheckedChange = { v -> onUpdateSettings { it.copy(showAlbumArtInFullscreen = v) } }
                                    )
                                }
                                if (settings.showAlbumArtInFullscreen) {
                                    StudioLabeledSlider(
                                        label = "Album Art Scale (${(settings.albumArtSizeScale * 100).roundToInt()}%)",
                                        value = settings.albumArtSizeScale,
                                        range = 0.65f..1.45f,
                                        onChange = { v -> onUpdateSettings { it.copy(albumArtSizeScale = v) } }
                                    )
                                }
                            }
                        }

                        item {
                            StudioGlassBlock("SANDEEP SIR Full-Screen Branding") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Show Animated SANDEEP SIR", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = settings.brandingVisible,
                                        onCheckedChange = { v -> onUpdateSettings { it.copy(brandingVisible = v) } }
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Animation", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(SandeepBrandingAnimation.entries) { anim ->
                                        StudioChoicePill(
                                            label = anim.displayName,
                                            selected = settings.brandingAnimation == anim,
                                            onClick = { onUpdateSettings { it.copy(brandingAnimation = anim) } }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Position", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(BrandingPosition.entries) { pos ->
                                        StudioChoicePill(
                                            label = pos.displayName,
                                            selected = settings.brandingPosition == pos,
                                            onClick = { onUpdateSettings { it.copy(brandingPosition = pos) } }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Font", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(BrandingFontChoice.entries) { font ->
                                        StudioChoicePill(
                                            label = font.displayName,
                                            selected = settings.brandingFont == font,
                                            onClick = { onUpdateSettings { it.copy(brandingFont = font) } }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Brand Color", color = Color(0xFF94A3B8), style = MaterialTheme.typography.labelMedium)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf("#00F5FF", "#FF2E93", "#8B5CF6", "#34D399", "#FBBF24", "#FFFFFF").forEach { hex ->
                                        val swatch = parseHexColor(hex, Color.Cyan)
                                        val active = settings.brandingColorHex.equals(hex, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(
                                                    width = if (active) 2.5.dp else 1.dp,
                                                    color = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                                                    shape = CircleShape
                                                )
                                                .clickable { onUpdateSettings { it.copy(brandingColorHex = hex) } }
                                        )
                                    }
                                }
                                StudioLabeledSlider(
                                    label = "Brand Size (${(settings.brandingSizeScale * 100).roundToInt()}%)",
                                    value = settings.brandingSizeScale,
                                    range = 0.65f..1.65f,
                                    onChange = { v -> onUpdateSettings { it.copy(brandingSizeScale = v) } }
                                )
                                StudioLabeledSlider(
                                    label = "Brand Neon Glow (${(settings.brandingGlow * 100).roundToInt()}%)",
                                    value = settings.brandingGlow,
                                    range = 0.1f..1.5f,
                                    onChange = { v -> onUpdateSettings { it.copy(brandingGlow = v) } }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
