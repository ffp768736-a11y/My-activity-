package com.example.features.music.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.widgets.UniversalSectionWidgetController
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.features.music.MusicStudioUiState
import com.example.features.music.model.MusicModuleLayoutSpec
import com.example.features.music.model.MusicStudioLayoutConfig
import com.example.features.music.model.MusicTrack
import com.example.features.visualizer.model.VisualizerSettings

private data class ModuleRowChunk(
    val id: String,
    val keys: List<String>
)

private fun buildAdaptiveModuleRows(
    keys: List<String>,
    layout: MusicStudioLayoutConfig
): List<ModuleRowChunk> {
    val rows = mutableListOf<ModuleRowChunk>()
    var idx = 0
    while (idx < keys.size) {
        val current = keys[idx]
        val currentSpec = layout.specFor(current)
        val next = keys.getOrNull(idx + 1)
        val nextSpec = next?.let { layout.specFor(it) }
        if (currentSpec.widthSpan == 1 && next != null && nextSpec?.widthSpan == 1) {
            rows.add(ModuleRowChunk(id = "${current}_${next}", keys = listOf(current, next)))
            idx += 2
        } else {
            rows.add(ModuleRowChunk(id = current, keys = listOf(current)))
            idx += 1
        }
    }
    return rows
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicPlayerTab(
    uiState: MusicStudioUiState,
    widgetController: UniversalSectionWidgetController,
    onLaunchWidgetPackage: (String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleSourcePreference: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectQueueTrack: (MusicTrack) -> Unit,
    onSelectExternalQueueItem: (Long) -> Unit = {},
    onSetEqualizerEnabled: (Boolean) -> Unit,
    onApplyHardwarePreset: (Int) -> Unit,
    onPickCustomArtwork: (String, Uri) -> Unit,
    onClearCustomArtwork: (String) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenFullscreen: () -> Unit,
    onOpenVisualizerSettings: () -> Unit,
    onUpdateVisualizer: ((VisualizerSettings) -> VisualizerSettings) -> Unit,
    onUpdateLayout: ((MusicStudioLayoutConfig) -> MusicStudioLayoutConfig) -> Unit,
    onResetLayout: () -> Unit
) {
    val feedback = LocalFeedbackManager.current
    val vis = uiState.visualizerSettings
    val playback = uiState.playback
    val resolved = uiState.resolvedNowPlaying
    val layout = uiState.persistedState.studioLayout
    val (c1, c2, _) = vis.resolvedColors()
    val track = playback.currentTrack
    val hasBothSources = uiState.externalSession != null && track != null
    val hasCustomArtwork = track != null && uiState.persistedState.customTrackArtworks.containsKey(track.id)
    val isFavorite = track != null && uiState.persistedState.favoriteTrackIds.contains(track.id)

    val visibleModules = remember(layout) { layout.visibleNormalizedOrder() }
    val hiddenOrRemovedModules = remember(layout) {
        MusicStudioLayoutConfig.DEFAULT_SECTION_ORDER.filter { it !in visibleModules }
    }
    val moduleRows = remember(visibleModules, layout) {
        buildAdaptiveModuleRows(visibleModules, layout)
    }

    val topWidgets = remember(widgetController.placedWidgets) {
        widgetController.placedWidgets.filter { it.placementZone == "TOP" }
    }
    val bottomWidgets = remember(widgetController.placedWidgets) {
        widgetController.placedWidgets.filter { it.placementZone == "BOTTOM" }
    }

    val artPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val currentTrackId = track?.id
        if (uri != null && currentTrackId != null) {
            onPickCustomArtwork(currentTrackId, uri)
        }
    }

    fun moveModule(key: String, delta: Int) {
        onUpdateLayout { cfg ->
            cfg.copy(sectionOrder = MusicStudioLayoutConfig.moveSection(cfg.sectionOrder, key, delta))
        }
    }

    fun updateModuleSpec(key: String, transform: (MusicModuleLayoutSpec) -> MusicModuleLayoutSpec) {
        onUpdateLayout { cfg ->
            val currentSpec = cfg.specFor(key)
            val nextSpec = transform(currentSpec)
            val nextHidden = cfg.hiddenSections.toMutableSet().apply {
                if (!nextSpec.visible) add(key) else remove(key)
            }.toList()
            val nextRemoved = cfg.removedSections.toMutableSet().apply {
                if (nextSpec.removed) add(key) else remove(key)
            }.toList()
            val nextSpecs = cfg.moduleSpecs.toMutableMap().apply { put(key, nextSpec) }
            cfg.copy(
                hiddenSections = nextHidden,
                removedSections = nextRemoved,
                moduleSpecs = nextSpecs
            )
        }
    }

    var draggedSectionKey by remember { mutableStateOf<String?>(null) }
    var dragAccumulatedY by remember { mutableFloatStateOf(0f) }
    val sectionHeightsPx = remember { mutableStateMapOf<String, Float>() }

    fun handleDragDelta(key: String, deltaY: Float) {
        dragAccumulatedY += deltaY
        val order = MusicStudioLayoutConfig.normalizeSectionOrder(layout.sectionOrder)
        val currentIndex = order.indexOf(key)
        if (currentIndex < 0) return

        val nextKey = order.getOrNull(currentIndex + 1)
        val prevKey = order.getOrNull(currentIndex - 1)
        val downThreshold = ((nextKey?.let { sectionHeightsPx[it] } ?: 110f) * 0.50f).coerceAtLeast(52f)
        val upThreshold = ((prevKey?.let { sectionHeightsPx[it] } ?: 110f) * 0.50f).coerceAtLeast(52f)

        if (nextKey != null && dragAccumulatedY > downThreshold) {
            feedback.selection()
            moveModule(key, 1)
            dragAccumulatedY -= downThreshold
        } else if (prevKey != null && dragAccumulatedY < -upThreshold) {
            feedback.selection()
            moveModule(key, -1)
            dragAccumulatedY += upThreshold
        }
    }

    var swipeDragOffset by remember { mutableFloatStateOf(0f) }
    val animatedSwipeOffset by animateFloatAsState(
        targetValue = swipeDragOffset,
        animationSpec = spring(stiffness = 500f),
        label = "playerSwipeOffset"
    )

    val controlScale = layout.playerControlScale.coerceIn(0.85f, 1.25f)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val availableWidthDp = maxWidth.value
        val responsiveMaxArtDp = (availableWidthDp - 128f).coerceIn(112f, 212f)
        val baseArtSizeDp = layout.artworkSizeDp.toFloat().coerceIn(112f, responsiveMaxArtDp)

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 144.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compact Top Strip: Active Track State + Edit Mode Toggle
            item(key = "player_header_strip") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            resolved.isExternal -> "External • ${resolved.sourceLabel}"
                            resolved.hasActiveMedia -> "Now Playing"
                            else -> "Music Studio"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (resolved.isExternal) c1 else MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (layout.editMode) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    .clickable {
                                        feedback.confirm()
                                        onResetLayout()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("music_header_reset_layout"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset player layout", modifier = Modifier.size(16.dp))
                                Text("Reset", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    if (layout.editMode) c1.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                )
                                .border(
                                    1.dp,
                                    if (layout.editMode) c1 else MaterialTheme.colorScheme.outlineVariant,
                                    CircleShape
                                )
                                .clickable { onUpdateLayout { it.copy(editMode = !it.editMode) } }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("music_layout_edit_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Customize modular player",
                                tint = if (layout.editMode) c1 else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (layout.editMode) "Done" else "Edit Modules",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (layout.editMode) {
                item(key = "player_customizer_panel") {
                    PlayerEditCustomizerPanel(
                        layout = layout,
                        accentColor = c1,
                        onUpdateLayout = onUpdateLayout,
                        onResetLayout = onResetLayout,
                        visSettings = vis,
                        onUpdateVisualizer = onUpdateVisualizer
                    )
                }
            }

            if (topWidgets.isNotEmpty()) {
                item(key = "music_top_widgets") {
                    UniversalSectionWidgetsBlock(
                        controller = widgetController,
                        widgetsOverride = topWidgets,
                        prioritizeMusicApps = true,
                        showPlacementControls = true,
                        renderModals = false,
                        onLaunchWidgetPackage = onLaunchWidgetPackage,
                        showEmptyDropSlot = false
                    )
                }
            }

            if (!layout.editMode) {
                item(key = "music_compact_unified_player") {
                    CompactUnifiedMusicPlayerCard(
                        resolved = resolved,
                        internalTrack = track,
                        playback = playback,
                        hasBothSources = hasBothSources,
                        hasCustomArtwork = hasCustomArtwork,
                        isFavorite = isFavorite,
                        showFolderBadge = layout.showFolderBadge,
                        swipeOffsetPx = animatedSwipeOffset,
                        controlScale = controlScale,
                        accentPrimary = c1,
                        accentSecondary = c2,
                        onToggleSourcePreference = onToggleSourcePreference,
                        onPickCustomArtwork = {
                            artPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearCustomArtwork = {
                            track?.let { onClearCustomArtwork(it.id) }
                        },
                        onPrevious = onPrevious,
                        onTogglePlayPause = onTogglePlayPause,
                        onNext = onNext,
                        onSeek = onSeek,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                        onToggleFavorite = { track?.let { onToggleFavorite(it.id) } },
                        onStartSleepTimer = onStartSleepTimer,
                        onOpenLibrary = onOpenLibrary,
                        onOpenQueue = onOpenQueue,
                        onOpenEqualizer = onOpenEqualizer,
                        onOpenSources = onOpenSources,
                        onSwipePrevious = {
                            feedback.selection()
                            onPrevious()
                        },
                        onSwipeNext = {
                            feedback.selection()
                            onNext()
                        }
                    )
                }
            }

            val compactMergedKeys = if (!layout.editMode) {
                setOf("ARTWORK_INFO", "PLAYBACK_CONTROLS", "SEEK_BAR", "SLEEP_TIMER_WIDGET", "QUEUE_WIDGET", "EQUALIZER_WIDGET")
            } else {
                emptySet()
            }
            val displayedRows = if (!layout.editMode) {
                moduleRows.mapNotNull { chunk ->
                    val kept = chunk.keys.filter { it !in compactMergedKeys }
                    if (kept.isEmpty()) null else chunk.copy(keys = kept)
                }
            } else {
                moduleRows
            }

            items(displayedRows, key = { it.id }) { rowChunk ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    rowChunk.keys.forEach { moduleKey ->
                        val spec = layout.specFor(moduleKey)
                        val isDraggingThis = draggedSectionKey == moduleKey
                        val moduleArtSize = if (spec.widthSpan == 1) (baseArtSizeDp * 0.65f).coerceIn(88f, 130f).dp else baseArtSizeDp.dp

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .zIndex(if (isDraggingThis) 10f else 0f)
                                .onSizeChanged { sz -> sectionHeightsPx[moduleKey] = sz.height.toFloat() }
                                .graphicsLayer {
                                    if (isDraggingThis) {
                                        translationY = dragAccumulatedY * 0.45f
                                        scaleX = 1.015f
                                        scaleY = 1.015f
                                    }
                                }
                        ) {
                            if (moduleKey == "VISUALIZER_STAGE" && !layout.editMode) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("music_module_card_$moduleKey")
                                ) {
                                    VisualizerStageSection(
                                        uiState = uiState,
                                        layout = layout,
                                        vis = vis,
                                        c1 = c1,
                                        c2 = c2,
                                        customHeightDp = spec.heightDp,
                                        onOpenVisualizerSettings = onOpenVisualizerSettings,
                                        onOpenFullscreen = onOpenFullscreen,
                                        onUpdateVisualizer = onUpdateVisualizer
                                    )
                                }
                            } else {
                            LiquidGlassCard(
                                cardId = "music_module_$moduleKey",
                                cornerRadius = 20.dp,
                                contentPadding = if (moduleKey == "VISUALIZER_STAGE") 8.dp else 12.dp,
                                highlightColor = c1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("music_module_card_$moduleKey")
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (layout.editMode) {
                                        ModuleEditHeaderBar(
                                            title = moduleLabel(moduleKey),
                                            spec = spec,
                                            accentColor = c1,
                                            isDragging = isDraggingThis,
                                            onMoveUp = { moveModule(moduleKey, -1) },
                                            onMoveDown = { moveModule(moduleKey, 1) },
                                            onToggleWidth = {
                                                updateModuleSpec(moduleKey) {
                                                    it.copy(widthSpan = if (it.widthSpan == 1) 2 else 1)
                                                }
                                            },
                                            onHide = { updateModuleSpec(moduleKey) { it.copy(visible = false) } },
                                            onRemove = { updateModuleSpec(moduleKey) { it.copy(visible = false, removed = true) } },
                                            onDragStart = {
                                                draggedSectionKey = moduleKey
                                                dragAccumulatedY = 0f
                                            },
                                            onDragDeltaY = { dy -> handleDragDelta(moduleKey, dy) },
                                            onDragEnd = {
                                                draggedSectionKey = null
                                                dragAccumulatedY = 0f
                                            }
                                        )
                                    }

                                    when (moduleKey) {
                                        "ARTWORK_INFO" -> UnifiedArtworkAndInfoBlock(
                                            resolved = resolved,
                                            internalTrack = track,
                                            hasBothSources = hasBothSources,
                                            hasCustomArtwork = hasCustomArtwork,
                                            queueSize = playback.queue.size,
                                            currentIndex = playback.currentIndex,
                                            artSizeDp = moduleArtSize,
                                            swipeOffsetPx = animatedSwipeOffset,
                                            showFolderBadge = layout.showFolderBadge,
                                            accentPrimary = c1,
                                            accentSecondary = c2,
                                            onToggleSourcePreference = onToggleSourcePreference,
                                            onPickCustomArtwork = {
                                                artPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            onClearCustomArtwork = {
                                                track?.let { onClearCustomArtwork(it.id) }
                                            },
                                            onOpenLibrary = onOpenLibrary,
                                            onOpenSources = onOpenSources,
                                            modifier = Modifier.pointerInput(resolved.title, playback.queue.size) {
                                                var triggered = false
                                                detectHorizontalDragGestures(
                                                    onDragStart = {
                                                        swipeDragOffset = 0f
                                                        triggered = false
                                                    },
                                                    onHorizontalDrag = { _, dragAmount ->
                                                        swipeDragOffset = (swipeDragOffset + dragAmount).coerceIn(-110f, 110f)
                                                        if (!triggered && swipeDragOffset <= -68f) {
                                                            triggered = true
                                                            feedback.selection()
                                                            onNext()
                                                        } else if (!triggered && swipeDragOffset >= 68f) {
                                                            triggered = true
                                                            feedback.selection()
                                                            onPrevious()
                                                        }
                                                    },
                                                    onDragEnd = { swipeDragOffset = 0f },
                                                    onDragCancel = { swipeDragOffset = 0f }
                                                )
                                            }
                                        )

                                        "PLAYBACK_CONTROLS" -> CompactPlaybackControlsBlock(
                                            resolved = resolved,
                                            playback = playback,
                                            isFavorite = isFavorite,
                                            controlScale = if (spec.widthSpan == 1) 0.88f else controlScale,
                                            accentPrimary = c1,
                                            accentSecondary = c2,
                                            onPrevious = onPrevious,
                                            onTogglePlayPause = onTogglePlayPause,
                                            onNext = onNext,
                                            onToggleShuffle = onToggleShuffle,
                                            onCycleRepeat = onCycleRepeat,
                                            onToggleFavorite = { track?.let { onToggleFavorite(it.id) } }
                                        )

                                        "SEEK_BAR" -> UnifiedSeekBarBlock(
                                            resolved = resolved,
                                            accentPrimary = c1,
                                            onSeek = onSeek
                                        )

                                        "VISUALIZER_STAGE" -> VisualizerStageSection(
                                            uiState = uiState,
                                            layout = layout,
                                            vis = vis,
                                            c1 = c1,
                                            c2 = c2,
                                            customHeightDp = spec.heightDp,
                                            onOpenVisualizerSettings = onOpenVisualizerSettings,
                                            onOpenFullscreen = onOpenFullscreen,
                                            onUpdateVisualizer = onUpdateVisualizer
                                        )

                                        "QUEUE_WIDGET" -> QueueWidgetBlock(
                                            resolved = resolved,
                                            playback = playback,
                                            accentPrimary = c1,
                                            onSelectTrack = onSelectQueueTrack,
                                            onSelectExternalQueueItem = onSelectExternalQueueItem,
                                            onOpenQueueSheet = onOpenQueue,
                                            onOpenLibrary = onOpenLibrary
                                        )

                                        "EQUALIZER_WIDGET" -> EqualizerWidgetBlock(
                                            uiState = uiState,
                                            accentPrimary = c1,
                                            accentSecondary = c2,
                                            onSetEqualizerEnabled = onSetEqualizerEnabled,
                                            onApplyHardwarePreset = onApplyHardwarePreset,
                                            onSetBassBoost = onSetBassBoost,
                                            onOpenEqualizerTab = onOpenEqualizer
                                        )

                                        "SLEEP_TIMER_WIDGET" -> SleepTimerWidgetBlock(
                                            remainingSec = playback.sleepTimerRemainingSec,
                                            accentSecondary = c2,
                                            onStartSleepTimer = onStartSleepTimer
                                        )
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }

            if (layout.editMode && hiddenOrRemovedModules.isNotEmpty()) {
                item(key = "music_restore_modules") {
                    LiquidGlassCard(contentPadding = 12.dp, cornerRadius = 18.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Restore Hidden / Removed Modules",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                hiddenOrRemovedModules.forEach { hiddenKey ->
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(c1.copy(alpha = 0.16f))
                                            .border(0.8.dp, c1.copy(alpha = 0.55f), CircleShape)
                                            .clickable {
                                                updateModuleSpec(hiddenKey) {
                                                    it.copy(visible = true, removed = false)
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                            .testTag("music_restore_module_$hiddenKey"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = c1, modifier = Modifier.size(14.dp))
                                        Text(moduleLabel(hiddenKey), style = MaterialTheme.typography.labelSmall, color = c1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (bottomWidgets.isNotEmpty()) {
                item(key = "music_bottom_widgets") {
                    UniversalSectionWidgetsBlock(
                        controller = widgetController,
                        widgetsOverride = bottomWidgets,
                        prioritizeMusicApps = true,
                        showPlacementControls = true,
                        renderModals = false,
                        onLaunchWidgetPackage = onLaunchWidgetPackage,
                        showEmptyDropSlot = false
                    )
                }
            }
        }
    }
}

private fun moduleLabel(key: String): String = when (key) {
    "ARTWORK_INFO" -> "Album Art & Track"
    "PLAYBACK_CONTROLS" -> "Controls"
    "SEEK_BAR" -> "Seek Bar"
    "VISUALIZER_STAGE" -> "Visualizer"
    "QUEUE_WIDGET" -> "Up Next Queue"
    "EQUALIZER_WIDGET" -> "Equalizer & Bass"
    "SLEEP_TIMER_WIDGET" -> "Sleep Timer"
    else -> key
}
