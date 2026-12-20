package com.example.features.aihub

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.db.AiServiceEntity
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.widgets.PinnedWebsitesAndAppsBlock
import com.example.core.widgets.SectionCustomizeToolbar
import com.example.core.widgets.UniversalCardLayoutEngine
import com.example.core.widgets.UniversalCardLayoutItem
import com.example.core.widgets.UniversalEditableCardHost
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.core.widgets.launchInstalledOrPlayStore
import com.example.core.widgets.rememberUniversalSectionController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiHubScreen(
    viewModel: AiHubViewModel,
    quickTriggerPreset: String? = null,
    onConsumeQuickTrigger: () -> Unit = {}
) {
    val context = LocalContext.current
    val feedback = LocalFeedbackManager.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (quickTriggerPreset != null) {
        LaunchedEffect(quickTriggerPreset) {
            viewModel.triggerCoachPreset(quickTriggerPreset)
            onConsumeQuickTrigger()
        }
    }

    val defaultCards = remember {
        listOf(
            UniversalCardLayoutItem("ai_welcome", "Welcome & Gemini Prompt", widthSpan = 2),
            UniversalCardLayoutItem("ai_pinned", "Favorites & Pinned AI", widthSpan = 2),
            UniversalCardLayoutItem("ai_directory", "AI Discovery Center", widthSpan = 2),
            UniversalCardLayoutItem("ai_coach", "Gemini AI Coach", widthSpan = 2),
            UniversalCardLayoutItem("ai_shortcuts", "Websites & App Shortcuts", widthSpan = 2)
        )
    }
    val sectionController = rememberUniversalSectionController(
        userId = uiState.userId,
        sectionId = "ai_hub",
        sectionLabel = "AI Hub",
        defaultCards = defaultCards
    )

    var searchOrChatInput by remember { mutableStateOf("") }
    var showAddServiceDialog by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<AiServiceEntity?>(null) }
    var showHiddenServices by remember { mutableStateOf(false) }
    var showCoachSettings by remember { mutableStateOf(false) }
    var showJsonImportDialog by remember { mutableStateOf(false) }

    val greeting = remember { viewModel.currentGreeting() }

    val favoriteServices = remember(uiState.services) {
        uiState.services.filter { !it.entity.isHidden && it.entity.isFavorite }
    }
    val pinnedServices = remember(uiState.services) {
        uiState.services.filter { !it.entity.isHidden && it.entity.isPinned }
    }
    val filteredDirectoryServices = remember(
        uiState.services,
        uiState.selectedCategory,
        uiState.directorySearchQuery,
        uiState.installedOnlyFilter
    ) {
        val q = uiState.directorySearchQuery.trim().lowercase()
        uiState.services.filter { item ->
            val svc = item.entity
            if (svc.isHidden) return@filter false
            val matchesCategory = uiState.selectedCategory == AiDirectoryCategories.ALL ||
                svc.category.equals(uiState.selectedCategory, ignoreCase = true)
            val matchesInstalled = !uiState.installedOnlyFilter || item.isInstalled
            val matchesQuery = q.isBlank() ||
                svc.name.lowercase().contains(q) ||
                svc.tagline.lowercase().contains(q) ||
                svc.category.lowercase().contains(q) ||
                svc.officialUrl.lowercase().contains(q)
            matchesCategory && matchesInstalled && matchesQuery
        }
    }
    val hiddenServices = remember(uiState.services) {
        uiState.services.filter { it.entity.isHidden }
    }

    val rows = remember(sectionController.cardItems) {
        UniversalCardLayoutEngine.buildRows(sectionController.cardItems)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionCustomizeToolbar(
                    sectionId = "ai_hub",
                    isEditMode = sectionController.isEditMode,
                    hiddenCount = sectionController.cardItems.count { !it.visible || it.removed },
                    onToggleEditMode = { sectionController.onSetEditMode(!sectionController.isEditMode) },
                    onAddWidgetOrShortcut = sectionController.onOpenPicker,
                    onShowHiddenSheet = sectionController.onOpenHiddenDialog,
                    onResetLayout = sectionController.onResetCardLayout,
                    onCancelEditMode = sectionController.onCancelEditMode
                )
            }

            items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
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
                                    "ai_welcome" -> {
                                        AiWelcomeAndSearchCard(
                                            greeting = greeting,
                                            input = searchOrChatInput,
                                            onInputChange = { searchOrChatInput = it },
                                            isStreaming = uiState.isStreaming,
                                            onSubmitPrompt = {
                                                if (searchOrChatInput.isNotBlank()) {
                                                    viewModel.sendCoachPrompt(searchOrChatInput)
                                                    searchOrChatInput = ""
                                                }
                                            },
                                            modifier = minHeightMod
                                        )
                                    }

                                    "ai_pinned" -> {
                                        AiQuickFavoritesAndPinnedCard(
                                            title = title,
                                            favoriteServices = favoriteServices,
                                            pinnedServices = pinnedServices,
                                            hiddenServices = hiddenServices,
                                            showHiddenServices = showHiddenServices,
                                            onToggleShowHidden = { showHiddenServices = !showHiddenServices },
                                            onLaunch = { svc ->
                                                launchInstalledOrPlayStore(
                                                    context,
                                                    svc.entity.packageName,
                                                    svc.entity.officialUrl
                                                )
                                            },
                                            onUnhide = { svc -> viewModel.toggleHidden(svc.entity) },
                                            modifier = minHeightMod
                                        )
                                    }

                                    "ai_directory" -> {
                                        AiDiscoveryGridCard(
                                            title = title,
                                            uiState = uiState,
                                            services = filteredDirectoryServices,
                                            onSearchChange = viewModel::setDirectorySearchQuery,
                                            onSelectCategory = viewModel::setCategory,
                                            onToggleInstalledOnly = viewModel::toggleInstalledOnly,
                                            onAddCustom = {
                                                feedback.tap()
                                                editingService = null
                                                showAddServiceDialog = true
                                            },
                                            onSyncCatalog = {
                                                feedback.tap()
                                                viewModel.syncDirectoryCatalog()
                                            },
                                            onOpenImportJson = { showJsonImportDialog = true },
                                            onDismissStatus = viewModel::clearDirectoryStatus,
                                            onLaunch = { svc ->
                                                launchInstalledOrPlayStore(
                                                    context,
                                                    svc.entity.packageName,
                                                    svc.entity.officialUrl
                                                )
                                            },
                                            onPin = { viewModel.togglePin(it) },
                                            onFavorite = { viewModel.toggleFavorite(it) },
                                            onHide = { viewModel.toggleHidden(it) },
                                            onMoveUp = { viewModel.moveService(it.id, -1) },
                                            onMoveDown = { viewModel.moveService(it.id, 1) },
                                            onEdit = { editingService = it },
                                            onDelete = { if (it.isCustom) viewModel.deleteCustomService(it.id) },
                                            modifier = minHeightMod
                                        )
                                    }

                                    "ai_coach" -> {
                                        GeminiCoachPanelCard(
                                            title = title,
                                            uiState = uiState,
                                            onTriggerPreset = { viewModel.triggerCoachPreset(it) },
                                            onStopStreaming = { viewModel.stopStreaming() },
                                            onClearHistory = { viewModel.clearChatHistory() },
                                            onDismissError = { viewModel.dismissError() },
                                            onOpenSettings = { showCoachSettings = true },
                                            modifier = minHeightMod
                                        )
                                    }

                                    "ai_shortcuts" -> {
                                        PinnedWebsitesAndAppsBlock(
                                            userId = uiState.userId,
                                            sectionId = "ai_hub",
                                            sectionLabel = "AI Hub",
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
                    showEmptyDropSlot = false
                )
            }
        }
    }

    if (showAddServiceDialog || editingService != null) {
        AiServiceEditorDialog(
            existing = editingService,
            onSave = { name, tagline, pkg, url, accent, cat ->
                viewModel.upsertCustomService(editingService, name, tagline, pkg, url, accent, cat)
                showAddServiceDialog = false
                editingService = null
            },
            onDelete = editingService?.takeIf { it.isCustom }?.let { svc ->
                {
                    viewModel.deleteCustomService(svc.id)
                    editingService = null
                }
            },
            onDismiss = {
                showAddServiceDialog = false
                editingService = null
            }
        )
    }

    if (showJsonImportDialog) {
        CatalogImportDialog(
            onImport = { raw ->
                viewModel.importDirectoryJson(raw)
                showJsonImportDialog = false
            },
            onDismiss = { showJsonImportDialog = false }
        )
    }

    if (showCoachSettings) {
        AlertDialog(
            onDismissRequest = { showCoachSettings = false },
            title = { Text("Gemini AI Coach Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Powered directly by Firebase AI Logic (Gemini). Select response style:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Concise", "Balanced", "Detailed").forEach { style ->
                            LiquidGlassPill(
                                label = style,
                                selected = uiState.coachStyle == style,
                                onClick = { viewModel.setCoachStyle(style) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showCoachSettings = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun AiWelcomeAndSearchCard(
    greeting: TimeGreetingInfo,
    input: String,
    onInputChange: (String) -> Unit,
    isStreaming: Boolean,
    onSubmitPrompt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalLiquidGlassConfig.current
    val pulseScale = if (config.reduceMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "aiWelcome")
        val value by transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
            label = "emojiPulse"
        )
        value
    }

    LiquidGlassCard(cardId = "ai_welcome", modifier = modifier, contentPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = greeting.greeting,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = greeting.subline,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = greeting.emoji, fontSize = 19.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    placeholder = { Text("Ask Gemini AI Coach...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_hub_prompt_input")
                )
                Button(
                    onClick = onSubmitPrompt,
                    enabled = input.isNotBlank() && !isStreaming,
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_hub_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask Gemini AI")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiQuickFavoritesAndPinnedCard(
    title: String,
    favoriteServices: List<AiServiceUiItem>,
    pinnedServices: List<AiServiceUiItem>,
    hiddenServices: List<AiServiceUiItem>,
    showHiddenServices: Boolean,
    onToggleShowHidden: () -> Unit,
    onLaunch: (AiServiceUiItem) -> Unit,
    onUnhide: (AiServiceUiItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val combined = remember(favoriteServices, pinnedServices) {
        (pinnedServices + favoriteServices).distinctBy { it.entity.id }
    }
    LiquidGlassCard(cardId = "ai_pinned", modifier = modifier, contentPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$title (${combined.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hiddenServices.isNotEmpty()) {
                    TextButton(onClick = onToggleShowHidden) {
                        Text(if (showHiddenServices) "Close Hidden" else "Hidden (${hiddenServices.size})")
                    }
                }
            }

            if (combined.isEmpty()) {
                Text(
                    text = "Pin or favorite any AI tool below for 1-tap access.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(combined, key = { it.entity.id }) { svc ->
                        val accent = parseHexColor(svc.entity.accentHex, MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                                .border(0.8.dp, accent.copy(alpha = 0.55f), CircleShape)
                                .clickable { onLaunch(svc) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("ai_quick_chip_${svc.entity.catalogId.ifBlank { svc.entity.id }}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (svc.entity.isPinned) Icons.Rounded.PushPin else Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = svc.entity.name,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showHiddenServices && hiddenServices.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    hiddenServices.forEach { hidden ->
                        LiquidGlassPill(
                            label = "Restore ${hidden.entity.name}",
                            selected = false,
                            onClick = { onUnhide(hidden) },
                            icon = Icons.Rounded.Visibility
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiDiscoveryGridCard(
    title: String,
    uiState: AiHubUiState,
    services: List<AiServiceUiItem>,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleInstalledOnly: () -> Unit,
    onAddCustom: () -> Unit,
    onSyncCatalog: () -> Unit,
    onOpenImportJson: () -> Unit,
    onDismissStatus: () -> Unit,
    onLaunch: (AiServiceUiItem) -> Unit,
    onPin: (AiServiceEntity) -> Unit,
    onFavorite: (AiServiceEntity) -> Unit,
    onHide: (AiServiceEntity) -> Unit,
    onMoveUp: (AiServiceEntity) -> Unit,
    onMoveDown: (AiServiceEntity) -> Unit,
    onEdit: (AiServiceEntity) -> Unit,
    onDelete: (AiServiceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    LiquidGlassCard(cardId = "ai_directory", modifier = modifier, contentPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${services.size} tool(s) • ${uiState.selectedCategory}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSyncCatalog, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Sync AI Catalog", tint = accent)
                    }
                    IconButton(onClick = onOpenImportJson, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = "Import AI Catalog JSON")
                    }
                    Button(
                        onClick = onAddCustom,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("add_custom_ai_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Custom", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (!uiState.directoryUpdateStatus.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.directoryUpdateStatus,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismissStatus) { Text("OK") }
                }
            }

            // Directory Search Bar
            OutlinedTextField(
                value = uiState.directorySearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search Veo 3.1, Nemotron, Coding, 3D...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.directorySearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear AI search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_directory_search")
            )

            // Category Filter Strip + Installed-only toggle
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(AiDirectoryCategories.allTabs, key = { it }) { cat ->
                    val selected = uiState.selectedCategory == cat
                    LiquidGlassPill(
                        label = cat,
                        selected = selected,
                        onClick = { onSelectCategory(cat) },
                        modifier = Modifier.testTag("ai_cat_${cat.lowercase().replace(Regex("[^a-z0-9]+"), "_")}")
                    )
                }
                item {
                    LiquidGlassPill(
                        label = "Installed",
                        selected = uiState.installedOnlyFilter,
                        onClick = onToggleInstalledOnly,
                        modifier = Modifier.testTag("ai_filter_installed")
                    )
                }
            }

            if (services.isEmpty()) {
                Text(
                    text = "No AI services match the active search or category.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cols = if (maxWidth >= 560.dp) 3 else 2
                    val chunked = services.chunked(cols)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        chunked.forEach { rowList ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowList.forEach { svcItem ->
                                    AiCompactDiscoveryCard(
                                        item = svcItem,
                                        onLaunch = { onLaunch(svcItem) },
                                        onPin = { onPin(svcItem.entity) },
                                        onFavorite = { onFavorite(svcItem.entity) },
                                        onHide = { onHide(svcItem.entity) },
                                        onMoveUp = { onMoveUp(svcItem.entity) },
                                        onMoveDown = { onMoveDown(svcItem.entity) },
                                        onEdit = { onEdit(svcItem.entity) },
                                        onDelete = if (svcItem.entity.isCustom) {
                                            { onDelete(svcItem.entity) }
                                        } else null,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(cols - rowList.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiCompactDiscoveryCard(
    item: AiServiceUiItem,
    onLaunch: () -> Unit,
    onPin: () -> Unit,
    onFavorite: () -> Unit,
    onHide: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val svc = item.entity
    val accent = parseHexColor(svc.accentHex, MaterialTheme.colorScheme.primary)
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
            .padding(10.dp)
            .testTag("ai_service_card_${svc.id}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = svc.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Options for ${svc.name}", modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (svc.isPinned) "Unpin" else "Pin to Top") },
                        onClick = { menuOpen = false; onPin() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (svc.isFavorite) "Remove Favorite" else "Add Favorite") },
                        onClick = { menuOpen = false; onFavorite() }
                    )
                    DropdownMenuItem(
                        text = { Text("Move Earlier") },
                        onClick = { menuOpen = false; onMoveUp() }
                    )
                    DropdownMenuItem(
                        text = { Text("Move Later") },
                        onClick = { menuOpen = false; onMoveDown() }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = { menuOpen = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("Hide") },
                        onClick = { menuOpen = false; onHide() }
                    )
                    if (onDelete != null) {
                        DropdownMenuItem(
                            text = { Text("Delete Custom AI", color = MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; onDelete() }
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = svc.category,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (item.isInstalled) Color(0xFF10B981).copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (item.isInstalled) "Installed" else svc.platformBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (item.isInstalled) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        Text(
            text = svc.tagline,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.20f))
                .border(0.8.dp, accent.copy(alpha = 0.65f), CircleShape)
                .clickable { onLaunch() }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (item.isInstalled) "Open App" else "Open Web",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeminiCoachPanelCard(
    title: String,
    uiState: AiHubUiState,
    onTriggerPreset: (String) -> Unit,
    onStopStreaming: () -> Unit,
    onClearHistory: () -> Unit,
    onDismissError: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(cardId = "ai_coach", modifier = modifier, contentPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Firebase AI Logic • ${uiState.coachStyle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Coach settings")
                    }
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(onClick = onClearHistory, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear AI chat history")
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassPill(
                    label = "Understand My Day",
                    selected = false,
                    onClick = { onTriggerPreset("UNDERSTAND_DAY") },
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.testTag("ai_understand_day_btn")
                )
                LiquidGlassPill(
                    label = "Diary Analysis",
                    selected = false,
                    onClick = { onTriggerPreset("DIARY_ANALYSIS") },
                    modifier = Modifier.testTag("ai_diary_analysis_btn")
                )
                LiquidGlassPill(
                    label = "Activity Insights",
                    selected = false,
                    onClick = { onTriggerPreset("ACTIVITY_INSIGHTS") },
                    modifier = Modifier.testTag("ai_activity_insights_btn")
                )
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(uiState.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onDismissError) { Text("Dismiss") }
                }
            }

            if (uiState.isStreaming) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Gemini is analyzing your data...", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = onStopStreaming, shape = CircleShape) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop")
                    }
                }
            }

            if (uiState.messages.isEmpty() && uiState.streamingDraft.isBlank()) {
                Text(
                    text = "Ask above or tap a quick analysis preset to get grounded feedback from your real logs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.messages.takeLast(12).forEach { msg ->
                        val isUser = msg.role == "USER"
                        val ts = remember(msg.createdAtMillis) {
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.createdAtMillis))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                )
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = if (isUser) "Sandeep Sir • $ts" else "Gemini Coach • $ts",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = msg.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (uiState.streamingDraft.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Gemini Coach • Live",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = uiState.streamingDraft,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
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
private fun AiServiceEditorDialog(
    existing: AiServiceEntity?,
    onSave: (name: String, tagline: String, pkg: String, url: String, accent: String, category: String) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var tagline by remember(existing) { mutableStateOf(existing?.tagline ?: "") }
    var pkg by remember(existing) { mutableStateOf(existing?.packageName ?: "") }
    var url by remember(existing) { mutableStateOf(existing?.officialUrl ?: "https://") }
    var accent by remember(existing) { mutableStateOf(existing?.accentHex ?: "#22D3EE") }
    var category by remember(existing) {
        mutableStateOf(existing?.category?.takeIf { it.isNotBlank() } ?: AiDirectoryCategories.CHAT)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Custom AI Service" else "Customize ${existing.name}") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Service Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Description / Tagline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiDirectoryCategories.allTabs.filter { it != AiDirectoryCategories.ALL }.forEach { cat ->
                        LiquidGlassPill(
                            label = cat,
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }
                OutlinedTextField(
                    value = pkg,
                    onValueChange = { pkg = it },
                    label = { Text("Android Package Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Official Website URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accent,
                    onValueChange = { accent = it },
                    label = { Text("Accent HEX (#22D3EE)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, tagline, pkg, url, accent, category) },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
private fun CatalogImportDialog(
    onImport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var jsonInput by remember {
        mutableStateOf(
            """[{"catalogId":"custom_new","name":"Perplexity Sonar","tagline":"Fast API Search","category":"Research","officialUrl":"https://perplexity.ai","accentHex":"#14B8A6"}]"""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import / Update AI Catalog JSON") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste a JSON array of AI tools to merge without overwriting your pins or custom AI cards.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onImport(jsonInput) }, enabled = jsonInput.isNotBlank()) {
                Text("Merge")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
