package com.example.features.music.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.widgets.HiddenCardsRestoreDialog
import com.example.core.widgets.InstalledWidgetProviderItem
import com.example.core.widgets.LocalWidgetHostManager
import com.example.core.widgets.SectionCustomizeToolbar
import com.example.core.widgets.UniversalCardLayoutItem
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.core.widgets.WidgetPickerSheet
import com.example.core.widgets.rememberUniversalSectionController
import com.example.features.launcher.InstalledAppItem
import com.example.features.launcher.InstalledAppsRepository
import com.example.features.music.MusicStudioUiState
import com.example.features.music.MusicStudioViewModel
import com.example.features.music.model.MusicStudioTab
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicStudioScreen(
    uiState: MusicStudioUiState,
    viewModel: MusicStudioViewModel,
    userId: String = "local_default"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val feedback = LocalFeedbackManager.current
    val hostManager = LocalWidgetHostManager.current
    val accent = LocalLiquidGlassConfig.current.accentColor
    var showWidgetsTray by remember { mutableStateOf(false) }

    val sectionController = rememberUniversalSectionController(
        userId = userId,
        sectionId = "music",
        sectionLabel = "Music Studio",
        defaultCards = listOf(
            UniversalCardLayoutItem("music_widgets_panel", "Music Widgets & Shortcuts", widthSpan = 2)
        )
    )

    var installedMusicApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var musicWidgetProviders by remember { mutableStateOf<List<InstalledWidgetProviderItem>>(emptyList()) }

    LaunchedEffect(hostManager) {
        val allApps = InstalledAppsRepository.loadLaunchableApps(context)
        installedMusicApps = allApps.filter { it.isMusicApp }
        musicWidgetProviders = hostManager?.loadInstalledWidgetProviders()
            ?.filter { it.isMusicApp }
            .orEmpty()
    }

    fun recordLaunch(pkg: String, label: String = "") {
        scope.launch {
            InstalledAppsRepository.recordAppOpenInRoom(context, userId, pkg, label)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.24f), CircleShape)
                        .border(1.dp, accent, CircleShape)
                        .clickable {
                            feedback.tap()
                            sectionController.onOpenPicker()
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag("music_add_widget_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Music Widget",
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Add Widget",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = accent
                    )
                }
            }
            items(MusicStudioTab.entries) { tab ->
                val selected = uiState.selectedTab == tab && !showWidgetsTray
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) accent.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.07f)
                        )
                        .border(
                            1.dp,
                            if (selected) accent else Color.White.copy(alpha = 0.14f),
                            CircleShape
                        )
                        .clickable {
                            showWidgetsTray = false
                            viewModel.selectTab(tab)
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .testTag("music_tab_${tab.name}")
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            item {
                val widgetCount = sectionController.placedWidgets.size
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (showWidgetsTray) accent.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.07f)
                        )
                        .border(
                            1.dp,
                            if (showWidgetsTray) accent else Color.White.copy(alpha = 0.14f),
                            CircleShape
                        )
                        .clickable { showWidgetsTray = !showWidgetsTray }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .testTag("music_tab_WIDGETS")
                ) {
                    Text(
                        text = if (widgetCount > 0) "Widgets ($widgetCount)" else "Widgets",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (showWidgetsTray) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (showWidgetsTray) accent else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (uiState.visualizerSettings.useMicrophoneMode) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                PersistentMicIndicator(
                    sourceStatus = uiState.spectrum.sourceStatus,
                    onStopMic = { viewModel.stopMicrophoneMode() }
                )
            }
        }

        val banner = uiState.playback.lastError ?: uiState.statusBanner
        if (!banner.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.15f))
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { viewModel.clearBanner() }) {
                    Text("Dismiss")
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (showWidgetsTray) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionCustomizeToolbar(
                    sectionId = "music",
                    isEditMode = sectionController.isEditMode,
                    hiddenCount = sectionController.cardItems.count { !it.visible || it.removed },
                    onToggleEditMode = { sectionController.onSetEditMode(!sectionController.isEditMode) },
                    onAddWidgetOrShortcut = sectionController.onOpenPicker,
                    onShowHiddenSheet = sectionController.onOpenHiddenDialog,
                    onResetLayout = sectionController.onResetCardLayout,
                    onCancelEditMode = sectionController.onCancelEditMode
                )

                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Universal Music Widgets",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Embed widgets from YouTube Music, JioSaavn, Spotify, or any music app. Use Edit mode to pin, resize, reorder, or move widgets Above / Below Player.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiquidGlassPill(
                                label = "+ Above Player",
                                selected = false,
                                onClick = { sectionController.onOpenPickerForZone("TOP") },
                                icon = Icons.Rounded.Widgets
                            )
                            LiquidGlassPill(
                                label = "+ Below Player",
                                selected = false,
                                onClick = { sectionController.onOpenPickerForZone("BOTTOM") },
                                icon = Icons.Rounded.Widgets
                            )
                            LiquidGlassPill(
                                label = "+ Widgets Tab",
                                selected = false,
                                onClick = { sectionController.onOpenPickerForZone("TRAY") },
                                icon = Icons.Rounded.Add
                            )
                        }
                    }
                }

                UniversalSectionWidgetsBlock(
                    controller = sectionController,
                    prioritizeMusicApps = true,
                    showPlacementControls = true,
                    renderModals = false,
                    onLaunchWidgetPackage = { pkg -> recordLaunch(pkg) },
                    showEmptyDropSlot = true,
                    emptyTitle = "+ Add Music Widget or App Shortcut",
                    emptySubtitle = "Pin audio widgets or music player shortcuts inside Music Studio"
                )

                // Installed Music Apps Fallback & Integration Strip
                LiquidGlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = accent)
                            Text(
                                text = "Installed Music Apps (${installedMusicApps.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        if (installedMusicApps.isEmpty()) {
                            Text(
                                text = "No external music player apps detected. Tap + Add Widget to browse all installed widgets or use External Now Playing sync.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            installedMusicApps.forEach { app ->
                                val widgetCount = musicWidgetProviders.count { it.providerPackage == app.packageName }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.04f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (widgetCount > 0) {
                                                "$widgetCount native widget(s) • Tap + Add Widget"
                                            } else {
                                                "No embeddable widget • Shortcut & Media Sync ready"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            feedback.tap()
                                            sectionController.onAddAppShortcut(app)
                                        },
                                        shape = CircleShape
                                    ) {
                                        Text("Pin")
                                    }
                                    Button(
                                        onClick = {
                                            feedback.tap()
                                            if (InstalledAppsRepository.launchApp(context, app.packageName)) {
                                                recordLaunch(app.packageName, app.label)
                                            }
                                        },
                                        shape = CircleShape
                                    ) {
                                        Text("Open")
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                showWidgetsTray = false
                                viewModel.selectTab(MusicStudioTab.SOURCES)
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Configure External Now Playing Control")
                        }
                    }
                }
            }
        } else {
            when (uiState.selectedTab) {
                MusicStudioTab.PLAYER -> MusicPlayerTab(
                    uiState = uiState,
                    widgetController = sectionController,
                    onLaunchWidgetPackage = { pkg -> recordLaunch(pkg) },
                    onTogglePlayPause = viewModel::toggleActivePlayPause,
                    onNext = viewModel::skipActiveNext,
                    onPrevious = viewModel::skipActivePrevious,
                    onSeek = viewModel::seekActiveTo,
                    onToggleSourcePreference = viewModel::togglePreferSource,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onSelectQueueTrack = { track -> viewModel.playTrack(track) },
                    onSelectExternalQueueItem = viewModel::skipToExternalQueueItem,
                    onSetEqualizerEnabled = viewModel::setEqualizerEnabled,
                    onApplyHardwarePreset = viewModel::applyHardwarePreset,
                    onPickCustomArtwork = viewModel::setCustomTrackArtwork,
                    onClearCustomArtwork = viewModel::clearCustomTrackArtwork,
                    onStartSleepTimer = viewModel::startSleepTimer,
                    onSetBassBoost = viewModel::setBassBoost,
                    onOpenQueue = { viewModel.openQueueSheet(true) },
                    onOpenEqualizer = { viewModel.selectTab(MusicStudioTab.EQUALIZER) },
                    onOpenLibrary = { viewModel.selectTab(MusicStudioTab.LIBRARY) },
                    onOpenSources = { viewModel.selectTab(MusicStudioTab.SOURCES) },
                    onOpenFullscreen = viewModel::openFullscreenVisualizer,
                    onOpenVisualizerSettings = { viewModel.openVisualizerSettings(true) },
                    onUpdateVisualizer = viewModel::updateVisualizerSettings,
                    onUpdateLayout = viewModel::updateStudioLayout,
                    onResetLayout = viewModel::resetStudioLayout
                )

                MusicStudioTab.LIBRARY -> MusicLibraryTab(
                    uiState = uiState,
                    onAddFolder = viewModel::addFolder,
                    onRemoveFolder = viewModel::removeFolder,
                    onAddFiles = viewModel::addManualFiles,
                    onToggleMediaStoreScan = viewModel::toggleMediaStoreScan,
                    onToggleExcludedKeyword = viewModel::toggleExcludedKeyword,
                    onSetSearchQuery = viewModel::setSearchQuery,
                    onSetSortOrder = viewModel::setSortOrder,
                    onSelectPlaylist = viewModel::selectPlaylistFilter,
                    onToggleFavoritesFilter = viewModel::toggleFavoritesFilter,
                    onCreatePlaylist = viewModel::createPlaylist,
                    onToggleTrackInPlaylist = viewModel::toggleTrackInPlaylist,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onPlayTrack = { track -> viewModel.playTrack(track) },
                    onRefreshLibrary = viewModel::refreshLibrary,
                    onPermissionResult = viewModel::refreshPermissions
                )

                MusicStudioTab.SOURCES -> MusicSourcesAndNowPlayingTab(
                    uiState = uiState,
                    onOpenNotificationSettings = viewModel::openNotificationAccessSettings,
                    onRefreshNowPlaying = viewModel::refreshExternalNowPlaying,
                    onExternalPlayPause = viewModel::toggleExternalPlayPause,
                    onExternalNext = viewModel::skipExternalNext,
                    onExternalPrevious = viewModel::skipExternalPrevious,
                    onOpenYouTubeSearch = viewModel::openYouTubeSearch,
                    onOpenJioSaavnWeb = viewModel::openJioSaavnWeb
                )

                MusicStudioTab.EQUALIZER -> MusicEqualizerTab(
                    uiState = uiState,
                    onSetEnabled = viewModel::setEqualizerEnabled,
                    onSetBandLevel = viewModel::setBandLevel,
                    onApplyHardwarePreset = viewModel::applyHardwarePreset,
                    onSetBassBoost = viewModel::setBassBoost,
                    onSetVolumeBoostPercent = viewModel::setVolumeBoostPercent,
                    onSetSpeedAndPitch = viewModel::setSpeedAndPitch,
                    onResetFlat = viewModel::resetEqualizerFlat,
                    onSaveCustomProfile = viewModel::saveCustomEqProfile,
                    onApplySavedProfile = viewModel::applySavedEqProfile
                )
            }
        }
    }

    if (sectionController.showPicker) {
        WidgetPickerSheet(
            sectionLabel = sectionController.sectionLabel,
            prioritizeMusicApps = true,
            showPlacementSelector = true,
            selectedPlacementZone = sectionController.selectedPlacementZone,
            onSelectPlacementZone = sectionController.onSelectPlacementZone,
            onOpenMusicPlaybackIntegration = {
                showWidgetsTray = false
                viewModel.selectTab(MusicStudioTab.SOURCES)
            },
            onAddWidgetProvider = sectionController.onAddWidgetProvider,
            onAddAppShortcut = sectionController.onAddAppShortcut,
            onAddBuiltinWidget = sectionController.onAddBuiltinWidget,
            onDismiss = sectionController.onDismissPicker
        )
    }

    if (sectionController.showHiddenDialog) {
        HiddenCardsRestoreDialog(
            hiddenItems = sectionController.cardItems.filter { !it.visible },
            onRestore = { id ->
                sectionController.onRestoreCard(id)
                if (sectionController.cardItems.count { !it.visible && it.id != id } == 0) {
                    sectionController.onDismissHiddenDialog()
                }
            },
            onDismiss = sectionController.onDismissHiddenDialog
        )
    }
}
