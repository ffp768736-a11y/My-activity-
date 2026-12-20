package com.example.features.launcher

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.db.AppCollectionEntity
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.widgets.PinnedShortcutUtils
import com.example.core.widgets.SectionCustomizeToolbar
import com.example.core.widgets.UniversalCardLayoutEngine
import com.example.core.widgets.UniversalCardLayoutItem
import com.example.core.widgets.UniversalEditableCardHost
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.core.widgets.rememberUniversalSectionController
import com.example.features.music.MusicStudioUiState

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun AppsHubScreen(
    viewModel: AppsHubViewModel,
    installedApps: List<InstalledAppItem>,
    musicState: MusicStudioUiState,
    quickTriggerAction: String? = null,
    onConsumeQuickAction: () -> Unit = {},
    onToggleInternalPlayPause: () -> Unit,
    onSkipInternalNext: () -> Unit,
    onSkipInternalPrevious: () -> Unit,
    onToggleExternalPlayPause: () -> Unit,
    onSkipExternalNext: () -> Unit,
    onOpenMusicStudio: () -> Unit,
    onExpandShade: () -> Unit,
    onLaunchFeedbackMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val feedback = LocalFeedbackManager.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(installedApps) {
        viewModel.updateInstalledApps(installedApps)
    }

    val defaultCards = remember {
        listOf(
            UniversalCardLayoutItem("apps_mini_player", "Now Playing Mini Player", widthSpan = 2),
            UniversalCardLayoutItem("apps_pinned", "Pinned Apps", widthSpan = 2),
            UniversalCardLayoutItem("apps_recent", "Recently Opened", widthSpan = 2),
            UniversalCardLayoutItem("apps_music", "Music Quick-Launch", widthSpan = 2),
            UniversalCardLayoutItem("apps_collections", "Collections & Shortcuts", widthSpan = 2),
            UniversalCardLayoutItem("apps_installed_grid", "All Installed Apps", widthSpan = 2)
        )
    }

    val sectionController = rememberUniversalSectionController(
        userId = uiState.userId,
        sectionId = "apps",
        sectionLabel = "Apps Hub",
        defaultCards = defaultCards
    )

    var showUniversalAdd by remember { mutableStateOf(false) }
    var showPinPicker by remember { mutableStateOf(false) }
    var showCreateShortcut by remember { mutableStateOf(false) }
    var showHiddenDialog by remember { mutableStateOf(false) }
    var editingCollection by remember { mutableStateOf<AppCollectionEntity?>(null) }
    var showCollectionDialog by remember { mutableStateOf(false) }
    var managingApp by remember { mutableStateOf<ManagedAppUiItem?>(null) }
    var manageAppsReorderMode by remember { mutableStateOf(false) }

    LaunchedEffect(quickTriggerAction) {
        when (quickTriggerAction) {
            "apps_add" -> {
                showUniversalAdd = true
                onConsumeQuickAction()
            }
            "apps_widgets" -> {
                sectionController.onOpenPicker()
                onConsumeQuickAction()
            }
            "apps_pinned" -> {
                showPinPicker = true
                onConsumeQuickAction()
            }
            "apps_recent" -> {
                viewModel.updatePrefs { it.copy(sortOrder = AppSortOrder.RECENT.key) }
                onConsumeQuickAction()
            }
            else -> if (quickTriggerAction != null) onConsumeQuickAction()
        }
    }

    fun launchAppAndReport(item: ManagedAppUiItem) {
        feedback.tap()
        if (!viewModel.launchManagedApp(item)) {
            onLaunchFeedbackMessage("Unable to open ${item.label}")
        }
    }

    val rows = remember(sectionController.cardItems) {
        UniversalCardLayoutEngine.buildRows(sectionController.cardItems)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionCustomizeToolbar(
                    sectionId = "apps",
                    isEditMode = sectionController.isEditMode,
                    hiddenCount = sectionController.cardItems.count { !it.visible || it.removed },
                    onToggleEditMode = { sectionController.onSetEditMode(!sectionController.isEditMode) },
                    onAddWidgetOrShortcut = { showUniversalAdd = true },
                    onShowHiddenSheet = sectionController.onOpenHiddenDialog,
                    onResetLayout = sectionController.onResetCardLayout,
                    onCancelEditMode = sectionController.onCancelEditMode
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        LiquidGlassPill(
                            label = "Add",
                            selected = true,
                            onClick = {
                                feedback.tap()
                                showUniversalAdd = true
                            },
                            icon = Icons.Rounded.Add,
                            modifier = Modifier.testTag("apps_universal_add_btn")
                        )
                    }
                    item {
                        LiquidGlassPill(
                            label = if (uiState.prefs.showMiniPlayer) "Player ON" else "Player OFF",
                            selected = uiState.prefs.showMiniPlayer,
                            onClick = {
                                viewModel.updatePrefs { it.copy(showMiniPlayer = !it.showMiniPlayer) }
                            },
                            icon = Icons.Rounded.GraphicEq,
                            modifier = Modifier.testTag("apps_toggle_mini_player")
                        )
                    }
                    item {
                        LiquidGlassPill(
                            label = if (manageAppsReorderMode) "Done Reorder" else "Reorder",
                            selected = manageAppsReorderMode,
                            onClick = { manageAppsReorderMode = !manageAppsReorderMode },
                            icon = Icons.Rounded.Tune,
                            modifier = Modifier.testTag("apps_toggle_reorder")
                        )
                    }
                    item {
                        LiquidGlassPill(
                            label = "Hidden (${uiState.hiddenApps.size})",
                            selected = false,
                            onClick = { showHiddenDialog = true },
                            icon = Icons.Rounded.VisibilityOff
                        )
                    }
                    item {
                        LiquidGlassPill(
                            label = "Shade",
                            selected = false,
                            onClick = onExpandShade,
                            icon = Icons.Rounded.Notifications
                        )
                    }
                }
            }

            if (uiState.unavailableApps.isNotEmpty() || uiState.unavailableShortcuts.isNotEmpty()) {
                item {
                    val count = uiState.unavailableApps.size + uiState.unavailableShortcuts.size
                    LiquidGlassCard(modifier = Modifier.testTag("apps_unavailable_banner")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$count Unavailable Shortcut(s) Detected",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Some pinned apps or custom shortcuts were uninstalled from this device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    feedback.confirm()
                                    viewModel.cleanUpAllUnavailable()
                                },
                                shape = CircleShape
                            ) {
                                Text("Clean Up")
                            }
                        }
                    }
                }
            }

            items(rows, key = { r -> r.joinToString("_") { it.id } }) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { cardSpec ->
                        Box(modifier = Modifier.weight(1f)) {
                            UniversalEditableCardHost(
                                item = cardSpec,
                                isEditMode = sectionController.isEditMode,
                                onEnterEditMode = { sectionController.onSetEditMode(true) },
                                onMoveUp = { sectionController.onMoveCard(cardSpec.id, -1) },
                                onMoveDown = { sectionController.onMoveCard(cardSpec.id, 1) },
                                onToggleWidth = { sectionController.onToggleCardWidth(cardSpec.id) },
                                onCycleHeight = { sectionController.onCycleCardHeight(cardSpec.id) },
                                onRename = { sectionController.onRenameCard(cardSpec.id, it) },
                                onHide = { sectionController.onHideCard(cardSpec.id) },
                                onRemove = { sectionController.onRemoveCard(cardSpec.id) },
                                onResizeHeightDp = { h -> sectionController.onResizeCardHeightDp(cardSpec.id, h) },
                                onUpdateItem = sectionController.onUpdateCardItem
                            ) { title, minHeightMod ->
                                when (cardSpec.id) {

                                    "apps_mini_player" -> {
                                        if (uiState.prefs.showMiniPlayer) {
                                            AppsHubCompactMiniPlayer(
                                                title = title,
                                                musicState = musicState,
                                                onToggleInternalPlayPause = onToggleInternalPlayPause,
                                                onSkipInternalNext = onSkipInternalNext,
                                                onSkipInternalPrevious = onSkipInternalPrevious,
                                                onToggleExternalPlayPause = onToggleExternalPlayPause,
                                                onSkipExternalNext = onSkipExternalNext,
                                                onOpenMusicStudio = onOpenMusicStudio,
                                                modifier = minHeightMod
                                            )
                                        }
                                    }

                                    "apps_pinned" -> {
                                        PinnedAppsSectionCard(
                                            title = "$title (${uiState.pinnedApps.size})",
                                            pinnedApps = uiState.pinnedApps,
                                            reorderMode = manageAppsReorderMode,
                                            onOpenPinPicker = { showPinPicker = true },
                                            onLaunch = ::launchAppAndReport,
                                            onLongPressOrManage = { managingApp = it },
                                            onMoveApp = { pkg, delta -> viewModel.moveAppInList(uiState.pinnedApps, pkg, delta) },
                                            onTogglePin = viewModel::togglePin,
                                            onCycleSize = viewModel::cycleSizeMode,
                                            modifier = minHeightMod
                                        )
                                    }

                                    "apps_recent" -> {
                                        RecentAppsSectionCard(
                                            title = title,
                                            recentApps = uiState.recentApps,
                                            onLaunch = ::launchAppAndReport,
                                            onManage = { managingApp = it },
                                            onClearHistory = {
                                                feedback.confirm()
                                                viewModel.clearRecentHistory()
                                            },
                                            modifier = minHeightMod
                                        )
                                    }

                                    "apps_music" -> {
                                        MusicAppsHubCard(
                                            title = title,
                                            recentMusicApps = uiState.recentMusicApps,
                                            quickMusicApps = uiState.quickMusicApps,
                                            onLaunch = ::launchAppAndReport,
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onOpenMusicStudio = onOpenMusicStudio,
                                            modifier = minHeightMod
                                        )
                                    }

                                    "apps_collections" -> {
                                        CategoriesAndCollectionsCard(
                                            title = title,
                                            uiState = uiState,
                                            onSelectCategory = viewModel::setCategoryFilter,
                                            onSelectCollection = viewModel::setCollectionFilter,
                                            onToggleFavoritesOnly = { viewModel.setFavoritesOnly(!uiState.favoritesOnly) },
                                            onCreateCollection = {
                                                editingCollection = null
                                                showCollectionDialog = true
                                            },
                                            onEditCollection = { col ->
                                                editingCollection = col
                                                showCollectionDialog = true
                                            },
                                            onCreateCustomShortcut = { showCreateShortcut = true },
                                            onLaunchShortcut = { sc ->
                                                if (sc.url.isNotBlank()) {
                                                    PinnedShortcutUtils.openPinnedWebsite(context, sc)
                                                } else {
                                                    InstalledAppsRepository.launchApp(context, sc.packageName)
                                                }
                                            },
                                            onRemoveShortcut = viewModel::removeCustomShortcut,
                                            modifier = minHeightMod
                                        )
                                    }

                                    "apps_installed_grid" -> {
                                        AllInstalledAppsGridCard(
                                            title = title,
                                            apps = uiState.filteredApps,
                                            totalInstalledCount = uiState.managedApps.count { it.isInstalled },
                                            searchQuery = uiState.searchQuery,
                                            onSearchChange = viewModel::setSearchQuery,
                                            sortOrder = AppSortOrder.fromKey(uiState.prefs.sortOrder),
                                            gridColumns = uiState.prefs.gridColumns,
                                            reorderMode = manageAppsReorderMode,
                                            onSelectSort = { order ->
                                                viewModel.updatePrefs { it.copy(sortOrder = order.key) }
                                            },
                                            onCycleColumns = {
                                                viewModel.updatePrefs {
                                                    it.copy(gridColumns = if (it.gridColumns == 3) 4 else if (it.gridColumns == 4) 2 else 3)
                                                }
                                            },
                                            onLaunch = ::launchAppAndReport,
                                            onManage = { managingApp = it },
                                            onMoveCustom = { pkg, delta ->
                                                viewModel.updatePrefs { it.copy(sortOrder = AppSortOrder.CUSTOM.key) }
                                                viewModel.moveAppInList(uiState.filteredApps, pkg, delta)
                                            },
                                            modifier = minHeightMod
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                UniversalSectionWidgetsBlock(
                    controller = sectionController,
                    showEmptyDropSlot = false,
                    onLaunchWidgetPackage = { pkg ->
                        uiState.managedApps.firstOrNull { it.packageName == pkg }?.let {
                            viewModel.launchManagedApp(it)
                        }
                    },
                    emptyTitle = "Apps Hub Native Widget Host",
                    emptySubtitle = "Pin any Android widget or app shortcut onto Apps Hub"
                )
            }
        }
    }

    if (showUniversalAdd) {
        AppsHubUniversalAddSheet(
            onPinOrAssignApp = { showPinPicker = true },
            onCreateCustomShortcut = { showCreateShortcut = true },
            onAddAndroidWidget = { sectionController.onOpenPicker() },
            onCreateCollection = {
                editingCollection = null
                showCollectionDialog = true
            },
            onDismiss = { showUniversalAdd = false }
        )
    }

    if (showPinPicker) {
        PinAppsPickerDialog(
            apps = uiState.managedApps,
            onTogglePin = viewModel::togglePin,
            onDismiss = { showPinPicker = false }
        )
    }

    if (showCreateShortcut) {
        CreateCustomAppShortcutDialog(
            installedApps = uiState.managedApps,
            onSave = viewModel::saveCustomAppShortcut,
            onDismiss = { showCreateShortcut = false }
        )
    }

    if (showHiddenDialog) {
        HiddenAppsRestoreDialog(
            hiddenApps = uiState.hiddenApps,
            onRestore = viewModel::toggleHidden,
            onDismiss = { showHiddenDialog = false }
        )
    }

    if (showCollectionDialog) {
        CreateCollectionDialog(
            existing = editingCollection,
            onSave = { name, hex, pinned ->
                viewModel.saveCollection(editingCollection, name, hex, pinned)
            },
            onDelete = editingCollection?.let { col -> { viewModel.deleteCollection(col.id) } },
            onDismiss = {
                showCollectionDialog = false
                editingCollection = null
            }
        )
    }

    val currentManaging = managingApp?.let { target ->
        uiState.managedApps.firstOrNull { it.packageName == target.packageName } ?: target
    }
    if (currentManaging != null) {
        AppManageSheet(
            item = currentManaging,
            collections = uiState.collections,
            onLaunch = { launchAppAndReport(currentManaging) },
            onTogglePin = { viewModel.togglePin(currentManaging) },
            onToggleFavorite = { viewModel.toggleFavorite(currentManaging) },
            onCycleSize = { viewModel.cycleSizeMode(currentManaging) },
            onToggleHidden = { viewModel.toggleHidden(currentManaging) },
            onSaveCategoryAndCollection = { cat, colId ->
                viewModel.updateCategoryAndCollection(currentManaging, cat, colId)
            },
            onOpenAppInfo = { viewModel.openAppInfoSettings(currentManaging.packageName) },
            onRemoveUnavailable = { viewModel.removeUnavailableEntry(currentManaging.packageName) },
            onDismiss = { managingApp = null }
        )
    }
}

@Composable
private fun AppsHubCompactMiniPlayer(
    title: String,
    musicState: MusicStudioUiState,
    onToggleInternalPlayPause: () -> Unit,
    onSkipInternalNext: () -> Unit,
    onSkipInternalPrevious: () -> Unit,
    onToggleExternalPlayPause: () -> Unit,
    onSkipExternalNext: () -> Unit,
    onOpenMusicStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalLiquidGlassConfig.current.accentColor
    val resolved = musicState.resolvedNowPlaying

    LiquidGlassCard(contentPadding = 10.dp, modifier = modifier.testTag("apps_hub_mini_player")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.2f))
                    .clickable { onOpenMusicStudio() },
                contentAlignment = Alignment.Center
            ) {
                when {
                    resolved.externalBitmap != null -> {
                        Image(
                            bitmap = resolved.externalBitmap.asImageBitmap(),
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
                        Icon(Icons.Rounded.GraphicEq, contentDescription = "Open Music Studio", tint = accent)
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenMusicStudio() }
            ) {
                if (resolved.hasActiveMedia) {
                    Text(
                        text = resolved.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${resolved.sourceLabel} • ${resolved.artist}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Open Music Studio or start playback",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (resolved.isExternal) {
                IconButton(
                    onClick = onToggleExternalPlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f), CircleShape)
                ) {
                    Icon(
                        if (resolved.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (resolved.isPlaying) "Pause" else "Play"
                    )
                }
                IconButton(onClick = onSkipExternalNext, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next external track")
                }
            } else if (resolved.isInternal) {
                IconButton(onClick = onSkipInternalPrevious, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track")
                }
                IconButton(
                    onClick = onToggleInternalPlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f), CircleShape)
                ) {
                    Icon(
                        if (resolved.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (resolved.isPlaying) "Pause" else "Play"
                    )
                }
                IconButton(onClick = onSkipInternalNext, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next track")
                }
            } else {
                OutlinedButton(onClick = onOpenMusicStudio, shape = CircleShape) {
                    Text("Studio")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedAppsSectionCard(
    title: String,
    pinnedApps: List<ManagedAppUiItem>,
    reorderMode: Boolean,
    onOpenPinPicker: () -> Unit,
    onLaunch: (ManagedAppUiItem) -> Unit,
    onLongPressOrManage: (ManagedAppUiItem) -> Unit,
    onMoveApp: (String, Int) -> Unit,
    onTogglePin: (ManagedAppUiItem) -> Unit,
    onCycleSize: (ManagedAppUiItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalLiquidGlassConfig.current.accentColor
    LiquidGlassCard(modifier = modifier.testTag("apps_pinned_section")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = onOpenPinPicker, shape = CircleShape) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pin Apps")
                }
            }
            if (pinnedApps.isEmpty()) {
                Text(
                    text = "Long-press any app below or tap Pin Apps to keep your essentials right at the top.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pinnedApps.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { app ->
                                var dragX by remember(app.packageName) { mutableFloatStateOf(0f) }
                                val isWide = app.entry.sizeMode == "WIDE"
                                val cardHeight = when (app.entry.sizeMode) {
                                    "WIDE" -> 84.dp
                                    "MEDIUM" -> 74.dp
                                    else -> 62.dp
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(if (isWide) 1.6f else 1f)
                                        .zIndex(if (dragX != 0f) 4f else 0f)
                                        .graphicsLayer { translationX = dragX }
                                        .pointerInput(app.packageName, pinnedApps.size) {
                                            detectDragGesturesAfterLongPress(
                                                onDragEnd = { dragX = 0f },
                                                onDragCancel = { dragX = 0f },
                                                onDrag = { _, dragAmount ->
                                                    dragX += dragAmount.x
                                                    if (dragX > 75f) {
                                                        onMoveApp(app.packageName, 1)
                                                        dragX = 0f
                                                    } else if (dragX < -75f) {
                                                        onMoveApp(app.packageName, -1)
                                                        dragX = 0f
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    LiquidGlassCard(
                                        contentPadding = 10.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(cardHeight)
                                            .combinedClickable(
                                                onClick = { onLaunch(app) },
                                                onLongClick = { onLongPressOrManage(app) }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (app.icon != null) {
                                                Image(
                                                    bitmap = app.icon,
                                                    contentDescription = app.label,
                                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                                                )
                                            } else {
                                                Icon(Icons.Rounded.Apps, contentDescription = app.label, tint = accent)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (app.isInstalled) app.entry.category else "Uninstalled",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (app.isInstalled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                                    maxLines = 1
                                                )
                                            }
                                            if (reorderMode) {
                                                IconButton(
                                                    onClick = { onCycleSize(app) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Rounded.AspectRatio, contentDescription = "Resize", modifier = Modifier.size(16.dp))
                                                }
                                                IconButton(
                                                    onClick = { onTogglePin(app) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Clear, contentDescription = "Unpin", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentAppsSectionCard(
    title: String,
    recentApps: List<ManagedAppUiItem>,
    onLaunch: (ManagedAppUiItem) -> Unit,
    onManage: (ManagedAppUiItem) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(modifier = modifier.testTag("apps_recent_section")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("$title (${recentApps.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                if (recentApps.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("apps_clear_recent_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear History")
                    }
                }
            }
            if (recentApps.isEmpty()) {
                Text(
                    text = "Launch any app from Apps Hub, Music Studio, or Shortcuts to track your recently opened apps here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recentApps, key = { it.packageName }) { app ->
                        LiquidGlassCard(
                            contentPadding = 10.dp,
                            modifier = Modifier
                                .width(88.dp)
                                .combinedClickable(
                                    onClick = { onLaunch(app) },
                                    onLongClick = { onManage(app) }
                                )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Icon(Icons.Rounded.Apps, contentDescription = app.label, modifier = Modifier.size(34.dp))
                                }
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicAppsHubCard(
    title: String,
    recentMusicApps: List<ManagedAppUiItem>,
    quickMusicApps: List<ManagedAppUiItem>,
    onLaunch: (ManagedAppUiItem) -> Unit,
    onToggleFavorite: (ManagedAppUiItem) -> Unit,
    onOpenMusicStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalLiquidGlassConfig.current.accentColor
    LiquidGlassCard(modifier = modifier.testTag("apps_music_section")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = accent)
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onOpenMusicStudio) {
                    Text("Music Studio")
                }
            }

            if (recentMusicApps.isNotEmpty()) {
                Text("Recently Used Music Apps", style = MaterialTheme.typography.labelMedium, color = accent)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recentMusicApps, key = { it.packageName }) { app ->
                        LiquidGlassPill(
                            label = app.label,
                            selected = true,
                            onClick = { onLaunch(app) }
                        )
                    }
                }
            }

            if (quickMusicApps.isEmpty()) {
                Text(
                    text = "No external music apps found on this device. Open Music Studio for built-in playback and visualizer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text("Quick-Launch Favourite Music Apps", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(quickMusicApps, key = { it.packageName }) { app ->
                        LiquidGlassCard(
                            onClick = { onLaunch(app) },
                            contentPadding = 10.dp,
                            modifier = Modifier.width(132.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Icon(Icons.Rounded.LibraryMusic, contentDescription = app.label)
                                    }
                                    IconButton(
                                        onClick = { onToggleFavorite(app) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (app.entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Favorite music app",
                                            tint = if (app.entry.isFavorite) Color(0xFFFF2E93) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoriesAndCollectionsCard(
    title: String,
    uiState: AppsHubUiState,
    onSelectCategory: (String?) -> Unit,
    onSelectCollection: (String?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onCreateCollection: () -> Unit,
    onEditCollection: (AppCollectionEntity) -> Unit,
    onCreateCustomShortcut: () -> Unit,
    onLaunchShortcut: (com.example.core.data.local.db.PinnedShortcutEntity) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onCreateCollection, shape = CircleShape) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Collection")
                    }
                    OutlinedButton(onClick = onCreateCustomShortcut, shape = CircleShape) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Shortcut")
                    }
                }
            }

            if (uiState.collections.isNotEmpty()) {
                Text("Pinned Collections (long-tap to edit)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LiquidGlassPill(
                        label = "All Collections",
                        selected = uiState.selectedCollectionId == null,
                        onClick = { onSelectCollection(null) }
                    )
                    uiState.collections.forEach { col ->
                        val selected = uiState.selectedCollectionId == col.id
                        val c = parseHexColor(col.accentHex, MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) c.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f), CircleShape)
                                .border(1.dp, if (selected) c else Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable { onSelectCollection(if (selected) null else col.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(col.name, style = MaterialTheme.typography.labelMedium, color = if (selected) c else MaterialTheme.colorScheme.onSurface)
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Edit ${col.name}",
                                modifier = Modifier.size(14.dp).clickable { onEditCollection(col) }
                            )
                        }
                    }
                }
            }

            Text("Categories & Favorites", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassPill(
                    label = "All",
                    selected = uiState.selectedCategory == null && !uiState.favoritesOnly,
                    onClick = {
                        onSelectCategory(null)
                        if (uiState.favoritesOnly) onToggleFavoritesOnly()
                    }
                )
                LiquidGlassPill(
                    label = "Favorites",
                    selected = uiState.favoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    icon = Icons.Rounded.Favorite
                )
                uiState.availableCategories.forEach { cat ->
                    LiquidGlassPill(
                        label = cat,
                        selected = uiState.selectedCategory.equals(cat, true),
                        onClick = { onSelectCategory(if (uiState.selectedCategory == cat) null else cat) }
                    )
                }
            }

            if (uiState.customShortcuts.isNotEmpty()) {
                val context = LocalContext.current
                Text("Custom App Shortcuts", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.customShortcuts.forEach { sc ->
                        val iconBmp = remember(sc.packageName) {
                            PinnedShortcutUtils.loadAppIconBitmap(context, sc.packageName)
                        }
                        val cardWidth = when (sc.sizeMode) {
                            "WIDE" -> 260.dp
                            "MEDIUM" -> 185.dp
                            else -> 148.dp
                        }
                        val installed = remember(sc.packageName, uiState.managedApps) {
                            uiState.managedApps.any { it.packageName == sc.packageName && it.isInstalled }
                        }
                        LiquidGlassCard(
                            onClick = { if (installed) onLaunchShortcut(sc) else onRemoveShortcut(sc.id) },
                            contentPadding = 10.dp,
                            modifier = Modifier.width(cardWidth)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (iconBmp != null) {
                                    Image(bitmap = iconBmp, contentDescription = sc.title, modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)))
                                } else {
                                    Icon(Icons.Rounded.Apps, contentDescription = sc.title)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sc.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (!installed) "Uninstalled • Tap to remove" else if (sc.url.isNotBlank()) sc.url else "App Shortcut",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!installed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onRemoveShortcut(sc.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Remove shortcut", modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun AllInstalledAppsGridCard(
    title: String,
    apps: List<ManagedAppUiItem>,
    totalInstalledCount: Int,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    sortOrder: AppSortOrder,
    gridColumns: Int,
    reorderMode: Boolean,
    onSelectSort: (AppSortOrder) -> Unit,
    onCycleColumns: () -> Unit,
    onLaunch: (ManagedAppUiItem) -> Unit,
    onManage: (ManagedAppUiItem) -> Unit,
    onMoveCustom: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(contentPadding = 12.dp, modifier = modifier.testTag("apps_installed_grid")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("$title (${apps.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                OutlinedButton(
                    onClick = onCycleColumns,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("${gridColumns} Cols")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search $totalInstalledCount installed apps...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_hub_search")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(AppSortOrder.entries, key = { it.key }) { order ->
                    LiquidGlassPill(
                        label = order.label,
                        selected = sortOrder == order,
                        onClick = { onSelectSort(order) }
                    )
                }
            }

            if (apps.isEmpty()) {
                Text(
                    text = "No matching installed apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val cols = gridColumns.coerceIn(2, 4)
                apps.chunked(cols).forEach { chunk ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        chunk.forEach { app ->
                            LiquidGlassCard(
                                contentPadding = 10.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .combinedClickable(
                                        onClick = { onLaunch(app) },
                                        onLongClick = { onManage(app) }
                                    )
                                    .testTag("apps_hub_app_${app.packageName}")
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        if (app.icon != null) {
                                            Image(
                                                bitmap = app.icon,
                                                contentDescription = app.label,
                                                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Apps, contentDescription = app.label, modifier = Modifier.size(36.dp))
                                        }
                                        if (app.entry.isPinned || app.entry.isFavorite) {
                                            Icon(
                                                imageVector = if (app.entry.isPinned) Icons.Rounded.PushPin else Icons.Rounded.Favorite,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.align(Alignment.TopEnd).size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    if (reorderMode) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            IconButton(onClick = { onMoveCustom(app.packageName, -1) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Rounded.ArrowBack, contentDescription = "Move left", modifier = Modifier.size(14.dp))
                                            }
                                            IconButton(onClick = { onManage(app) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Rounded.MoreVert, contentDescription = "Options", modifier = Modifier.size(14.dp))
                                            }
                                            IconButton(onClick = { onMoveCustom(app.packageName, 1) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Rounded.ArrowForward, contentDescription = "Move right", modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        repeat(cols - chunk.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
