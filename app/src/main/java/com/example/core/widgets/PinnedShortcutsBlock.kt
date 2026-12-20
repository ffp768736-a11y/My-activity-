package com.example.core.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.data.local.db.PinnedShortcutEntity
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.features.launcher.InstalledAppItem
import com.example.features.launcher.InstalledAppsRepository
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PinnedWebsitesAndAppsBlock(
    userId: String,
    sectionId: String,
    sectionLabel: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val feedback = LocalFeedbackManager.current
    val db = remember(context) { PersonalOsDatabase.getInstance(context) }

    val allShortcuts by remember(userId, sectionId) {
        db.pinnedShortcutDao().observeForSection(userId, sectionId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var searchQuery by remember(sectionId) { mutableStateOf("") }
    var filterTab by remember(sectionId) { mutableStateOf("ALL") }
    var manageMode by remember(sectionId) { mutableStateOf(false) }
    var showAddChooser by remember(sectionId) { mutableStateOf(false) }
    var showWebsiteEditor by remember(sectionId) { mutableStateOf(false) }
    var editingWebsite by remember(sectionId) { mutableStateOf<PinnedShortcutEntity?>(null) }
    var editingAppShortcut by remember(sectionId) { mutableStateOf<PinnedShortcutEntity?>(null) }
    var showAppPicker by remember(sectionId) { mutableStateOf(false) }
    var showHiddenDrawer by remember(sectionId) { mutableStateOf(false) }
    var launchNotice by remember(sectionId) { mutableStateOf<String?>(null) }

    val pinnedWebsites = remember(allShortcuts, searchQuery) {
        PinnedShortcutUtils.filterShortcuts(allShortcuts, searchQuery, "WEBSITES").filter { it.isPinned }
    }
    val pinnedApps = remember(allShortcuts, searchQuery) {
        PinnedShortcutUtils.filterShortcuts(allShortcuts, searchQuery, "APPS").filter { it.isPinned }
    }
    val pinnedItems = remember(allShortcuts, searchQuery) {
        PinnedShortcutUtils.filterShortcuts(allShortcuts, searchQuery, "PINNED")
    }
    val visibleItems = remember(allShortcuts, searchQuery, filterTab) {
        PinnedShortcutUtils.filterShortcuts(allShortcuts, searchQuery, filterTab)
    }
    val hiddenItems = remember(allShortcuts) {
        allShortcuts.filter { it.isHidden }
    }

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    fun saveShortcut(entity: PinnedShortcutEntity) {
        scope.launch {
            db.pinnedShortcutDao().upsert(entity)
        }
    }

    fun reorderByDelta(id: String, delta: Int) {
        val updated = PinnedShortcutUtils.moveShortcutByDelta(allShortcuts, id, delta)
        if (updated !== allItemsRef(allShortcuts)) {
            scope.launch { db.pinnedShortcutDao().upsertAll(updated) }
        }
    }

    LiquidGlassCard(modifier = modifier.fillMaxWidth(), contentPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header + Dedicated "+ Add" button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$sectionLabel Websites & Apps",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pinnedWebsites.size} websites • ${pinnedApps.size} apps pinned",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            feedback.selection()
                            manageMode = !manageMode
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shortcuts_manage_btn_$sectionId")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Manage website & app cards",
                            tint = if (manageMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            feedback.tap()
                            showAddChooser = true
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("shortcuts_dedicated_add_btn_$sectionId")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", maxLines = 1, softWrap = false)
                    }
                }
            }

            // Explicit, responsive + Add Website and + Add App Shortcut buttons (never wrap/clip on narrow phones)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        feedback.tap()
                        editingWebsite = null
                        showWebsiteEditor = true
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_website_btn_$sectionId")
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Add Website", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = {
                        feedback.tap()
                        showAppPicker = true
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_app_shortcut_btn_$sectionId")
                ) {
                    Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Add App Shortcut", maxLines = 1, softWrap = false)
                }
            }

            if (!launchNotice.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = launchNotice ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { launchNotice = null }) { Text("OK") }
                }
            }

            // Website & App Shortcut Search
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search saved websites, URLs, or app shortcuts...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shortcuts_search_input_$sectionId")
            )

            // Filter Pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "All (${allShortcuts.count { !it.isHidden }})",
                    "PINNED" to "Pinned (${pinnedItems.size})",
                    "WEBSITES" to "Websites (${allShortcuts.count { !it.isHidden && it.kind == "WEBSITE" }})",
                    "APPS" to "Apps (${allShortcuts.count { !it.isHidden && it.kind == "APP" }})"
                ).forEach { (key, label) ->
                    LiquidGlassPill(
                        label = label,
                        selected = filterTab == key,
                        onClick = { filterTab = key }
                    )
                }
                if (hiddenItems.isNotEmpty()) {
                    LiquidGlassPill(
                        label = "Hidden (${hiddenItems.size})",
                        selected = showHiddenDrawer,
                        onClick = { showHiddenDrawer = !showHiddenDrawer },
                        icon = Icons.Rounded.Visibility
                    )
                }
            }

            // Dedicated Pinned Websites Area (always clearly accessible & organized)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                    .padding(10.dp)
                    .testTag("pinned_websites_area_$sectionId"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Pinned Websites (${pinnedWebsites.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = {
                            feedback.tap()
                            editingWebsite = null
                            showWebsiteEditor = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("+ Add", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (pinnedWebsites.isEmpty()) {
                    Text(
                        text = "No pinned websites yet. Tap + Add Website to save quick links here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pinnedWebsites.forEach { item ->
                            PinnedQuickChip(
                                item = item,
                                onLaunch = {
                                    feedback.tap()
                                    val ok = PinnedShortcutUtils.openPinnedWebsite(context, item)
                                    if (!ok) {
                                        launchNotice = "Could not open ${item.title}. Check URL."
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Pinned App Shortcuts Quick Access Row
            if (pinnedApps.isNotEmpty() && filterTab != "PINNED") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Pinned App Shortcuts (${pinnedApps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(pinnedApps, key = { "pin_app_${it.id}" }) { item ->
                            PinnedQuickChip(
                                item = item,
                                onLaunch = {
                                    feedback.tap()
                                    val ok = PinnedShortcutUtils.launchPinnedApp(context, item)
                                    if (!ok) {
                                        launchNotice = "Could not launch ${item.title}."
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Visible Shortcuts List/Grid with Long-Press Drag-and-Drop Reordering + Customize Controls
            if (visibleItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "No websites or app shortcuts saved in $sectionLabel yet. Tap + Add Website or + Add App Shortcut above to pin quick-launch cards.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "Long-press & drag cards to reorder, or tap Tune to pin, edit, resize, hide, or delete.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    // Use 1 column when managing cards or on very narrow screens so 48dp touch targets never overflow
                    val allowTwoCols = !manageMode && maxWidth >= 340.dp
                    val packedRows = remember(visibleItems, allowTwoCols) {
                        if (allowTwoCols) packShortcutRows(visibleItems) else visibleItems.map { listOf(it) }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        packedRows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { shortcut ->
                                    val isDraggingThis = draggingId == shortcut.id
                                    PinnedShortcutCardView(
                                        shortcut = shortcut,
                                        manageMode = manageMode,
                                        isDragging = isDraggingThis,
                                        dragOffsetY = if (isDraggingThis) dragAccumY else 0f,
                                        onDragStart = {
                                            feedback.confirm()
                                            draggingId = shortcut.id
                                            dragAccumY = 0f
                                        },
                                        onDragDelta = { deltaY ->
                                            dragAccumY += deltaY
                                            val stepThreshold = 74f
                                            if (dragAccumY >= stepThreshold) {
                                                dragAccumY -= stepThreshold
                                                reorderByDelta(shortcut.id, 1)
                                            } else if (dragAccumY <= -stepThreshold) {
                                                dragAccumY += stepThreshold
                                                reorderByDelta(shortcut.id, -1)
                                            }
                                        },
                                        onDragEnd = {
                                            draggingId = null
                                            dragAccumY = 0f
                                        },
                                        onLaunch = {
                                            feedback.tap()
                                            val ok = if (shortcut.kind == "WEBSITE") {
                                                PinnedShortcutUtils.openPinnedWebsite(context, shortcut)
                                            } else {
                                                PinnedShortcutUtils.launchPinnedApp(context, shortcut)
                                            }
                                            if (!ok) {
                                                launchNotice = "Unable to launch ${shortcut.title}."
                                            }
                                        },
                                        onTogglePin = {
                                            feedback.selection()
                                            saveShortcut(shortcut.copy(isPinned = !shortcut.isPinned, updatedAtMillis = System.currentTimeMillis()))
                                        },
                                        onCycleSize = {
                                            feedback.selection()
                                            saveShortcut(
                                                shortcut.copy(
                                                    sizeMode = PinnedShortcutUtils.cycleSizeMode(shortcut.sizeMode),
                                                    updatedAtMillis = System.currentTimeMillis()
                                                )
                                            )
                                        },
                                        onEdit = {
                                            if (shortcut.kind == "WEBSITE") {
                                                editingWebsite = shortcut
                                                showWebsiteEditor = true
                                            } else {
                                                editingAppShortcut = shortcut
                                            }
                                        },
                                        onMoveUp = { reorderByDelta(shortcut.id, -1) },
                                        onMoveDown = { reorderByDelta(shortcut.id, 1) },
                                        onHide = {
                                            saveShortcut(shortcut.copy(isHidden = true, updatedAtMillis = System.currentTimeMillis()))
                                        },
                                        onRemove = {
                                            scope.launch { db.pinnedShortcutDao().deleteById(userId, shortcut.id) }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .zIndex(if (isDraggingThis) 2f else 0f)
                                    )
                                }
                                if (allowTwoCols && rowItems.size == 1 && rowItems.first().sizeMode != "WIDE") {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showHiddenDrawer && hiddenItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Hidden Shortcuts", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        hiddenItems.forEach { hidden ->
                            LiquidGlassPill(
                                label = "Show ${hidden.title}",
                                selected = false,
                                onClick = {
                                    saveShortcut(hidden.copy(isHidden = false, updatedAtMillis = System.currentTimeMillis()))
                                },
                                icon = Icons.Rounded.Visibility
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddChooser) {
        AlertDialog(
            onDismissRequest = { showAddChooser = false },
            title = { Text("Add to $sectionLabel") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose what to pin permanently in $sectionLabel:")
                    Button(
                        onClick = {
                            showAddChooser = false
                            editingWebsite = null
                            showWebsiteEditor = true
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Website Card")
                    }
                    OutlinedButton(
                        onClick = {
                            showAddChooser = false
                            showAppPicker = true
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Installed App Shortcut")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddChooser = false }) { Text("Close") }
            }
        )
    }

    if (showWebsiteEditor) {
        WebsiteShortcutEditorDialog(
            existing = editingWebsite,
            onSave = { title, url, iconKey, accentHex, browserPkg, isPinned ->
                val nextOrder = (allShortcuts.maxOfOrNull { it.sortOrder } ?: -1) + 1
                val entity = editingWebsite?.copy(
                    title = title,
                    url = url,
                    iconKey = iconKey,
                    accentHex = accentHex,
                    browserPackage = browserPkg,
                    isPinned = isPinned,
                    updatedAtMillis = System.currentTimeMillis()
                ) ?: PinnedShortcutEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    sectionId = sectionId,
                    kind = "WEBSITE",
                    title = title,
                    url = url,
                    browserPackage = browserPkg,
                    iconKey = iconKey,
                    accentHex = accentHex,
                    isPinned = isPinned,
                    sizeMode = "COMPACT",
                    sortOrder = nextOrder
                )
                saveShortcut(entity)
                showWebsiteEditor = false
                editingWebsite = null
            },
            onDismiss = {
                showWebsiteEditor = false
                editingWebsite = null
            }
        )
    }

    if (showAppPicker) {
        AppShortcutPickerDialog(
            sectionLabel = sectionLabel,
            onPickApp = { app ->
                val nextOrder = (allShortcuts.maxOfOrNull { it.sortOrder } ?: -1) + 1
                saveShortcut(
                    PinnedShortcutEntity(
                        id = UUID.randomUUID().toString(),
                        userId = userId,
                        sectionId = sectionId,
                        kind = "APP",
                        title = app.label,
                        packageName = app.packageName,
                        iconKey = "app",
                        accentHex = "#22D3EE",
                        isPinned = true,
                        sizeMode = "COMPACT",
                        sortOrder = nextOrder
                    )
                )
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false }
        )
    }

    val appToEdit = editingAppShortcut
    if (appToEdit != null) {
        var label by remember(appToEdit.id) { mutableStateOf(appToEdit.title) }
        var pinned by remember(appToEdit.id) { mutableStateOf(appToEdit.isPinned) }
        var sizeMode by remember(appToEdit.id) { mutableStateOf(appToEdit.sizeMode) }

        AlertDialog(
            onDismissRequest = { editingAppShortcut = null },
            title = { Text("Edit App Shortcut") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Shortcut Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("COMPACT", "MEDIUM", "WIDE").forEach { mode ->
                            LiquidGlassPill(
                                label = mode,
                                selected = sizeMode == mode,
                                onClick = { sizeMode = mode }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pin to Quick Access")
                        Switch(checked = pinned, onCheckedChange = { pinned = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        saveShortcut(
                            appToEdit.copy(
                                title = label.trim().ifBlank { appToEdit.title },
                                isPinned = pinned,
                                sizeMode = sizeMode,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                        editingAppShortcut = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingAppShortcut = null }) { Text("Cancel") }
            }
        )
    }
}

private fun allItemsRef(list: List<PinnedShortcutEntity>) = list

private fun packShortcutRows(items: List<PinnedShortcutEntity>): List<List<PinnedShortcutEntity>> {
    val rows = mutableListOf<List<PinnedShortcutEntity>>()
    var pendingHalf: PinnedShortcutEntity? = null
    items.forEach { item ->
        if (item.sizeMode == "WIDE") {
            if (pendingHalf != null) {
                rows.add(listOf(pendingHalf!!))
                pendingHalf = null
            }
            rows.add(listOf(item))
        } else {
            if (pendingHalf == null) {
                pendingHalf = item
            } else {
                rows.add(listOf(pendingHalf!!, item))
                pendingHalf = null
            }
        }
    }
    if (pendingHalf != null) {
        rows.add(listOf(pendingHalf!!))
    }
    return rows
}

@Composable
private fun PinnedQuickChip(
    item: PinnedShortcutEntity,
    onLaunch: () -> Unit
) {
    val context = LocalContext.current
    val accent = parseHexColor(item.accentHex, MaterialTheme.colorScheme.primary)
    val appBitmap = remember(item.packageName, item.kind) {
        if (item.kind == "APP") PinnedShortcutUtils.loadAppIconBitmap(context, item.packageName) else null
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
            .clickable(onClick = onLaunch)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (appBitmap != null) {
            Image(
                bitmap = appBitmap,
                contentDescription = item.title,
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(5.dp))
            )
        } else {
            Icon(
                imageVector = if (item.kind == "WEBSITE") PinnedShortcutUtils.iconForKey(item.iconKey) else Icons.Rounded.Apps,
                contentDescription = item.title,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinnedShortcutCardView(
    shortcut: PinnedShortcutEntity,
    manageMode: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onCycleSize: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onHide: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = parseHexColor(shortcut.accentHex, MaterialTheme.colorScheme.primary)
    val appBitmap = remember(shortcut.packageName, shortcut.kind) {
        if (shortcut.kind == "APP") PinnedShortcutUtils.loadAppIconBitmap(context, shortcut.packageName) else null
    }
    val paddingDp = when (shortcut.sizeMode) {
        "MEDIUM" -> 14.dp
        "WIDE" -> 14.dp
        else -> 10.dp
    }

    LiquidGlassCard(
        highlightColor = accent,
        onClick = if (!manageMode) onLaunch else null,
        contentPadding = paddingDp,
        modifier = modifier
            .graphicsLayer {
                translationY = dragOffsetY
                if (isDragging) {
                    scaleX = 1.03f
                    scaleY = 1.03f
                    alpha = 0.92f
                }
            }
            .pointerInput(shortcut.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.y)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() }
                )
            }
            .testTag("pinned_shortcut_card_${shortcut.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (appBitmap != null) {
                    Image(
                        bitmap = appBitmap,
                        contentDescription = shortcut.title,
                        modifier = Modifier
                            .size(if (shortcut.sizeMode == "COMPACT") 34.dp else 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(if (shortcut.sizeMode == "COMPACT") 34.dp else 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (shortcut.kind == "WEBSITE") {
                                PinnedShortcutUtils.iconForKey(shortcut.iconKey)
                            } else {
                                Icons.Rounded.Apps
                            },
                            contentDescription = shortcut.title,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = shortcut.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (shortcut.isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    val sub = if (shortcut.kind == "WEBSITE") {
                        PinnedShortcutUtils.extractDomainLabel(shortcut.url)
                    } else {
                        "App Shortcut"
                    }
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!manageMode) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open ${shortcut.title}",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Drag to reorder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (shortcut.sizeMode != "COMPACT" && shortcut.kind == "WEBSITE") {
                Text(
                    text = shortcut.url,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (manageMode) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.Center
                ) {
                    IconButton(onClick = onTogglePin, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Pin or unpin",
                            tint = if (shortcut.isPinned) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onMoveUp, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onMoveDown, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onCycleSize, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.AspectRatio, contentDescription = "Resize card", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit card", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onHide, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide card", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove card", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WebsiteShortcutEditorDialog(
    existing: PinnedShortcutEntity?,
    onSave: (title: String, url: String, iconKey: String, accentHex: String, browserPackage: String, isPinned: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var urlInput by remember(existing) { mutableStateOf(existing?.url ?: "https://") }
    var titleInput by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var selectedIconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "globe") }
    var selectedAccent by remember(existing) { mutableStateOf(existing?.accentHex ?: "#22D3EE") }
    var selectedBrowser by remember(existing) { mutableStateOf(existing?.browserPackage ?: "") }
    var isPinned by remember(existing) { mutableStateOf(existing?.isPinned ?: true) }
    var urlError by remember { mutableStateOf<String?>(null) }
    var browsers by remember { mutableStateOf<List<InstalledBrowserOption>>(emptyList()) }

    LaunchedEffect(Unit) {
        browsers = PinnedShortcutUtils.loadInstalledBrowsers(context)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Pin Website Card" else "Edit Website Card") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        urlError = null
                    },
                    label = { Text("Website URL (e.g. https://chatgpt.com)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    singleLine = true,
                    isError = urlError != null,
                    supportingText = urlError?.let { msg -> { Text(msg) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("website_url_input")
                )

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Card Title") },
                    placeholder = { Text("Auto-filled from domain if blank") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("website_title_input")
                )

                Text("Choose Website Icon", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PinnedShortcutUtils.WEBSITE_ICONS, key = { it.key }) { opt ->
                        val selected = selectedIconKey == opt.key
                        val accentColor = parseHexColor(selectedAccent, MaterialTheme.colorScheme.primary)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) accentColor.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accentColor else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedIconKey = opt.key }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(opt.icon, contentDescription = opt.label, tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(opt.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Text("Accent Color", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PinnedShortcutUtils.ACCENT_SWATCHES) { hex ->
                        val col = parseHexColor(hex, Color.Cyan)
                        val selected = selectedAccent.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedAccent = hex }
                        )
                    }
                }

                Text("Open With", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        LiquidGlassPill(
                            label = "Default / Official",
                            selected = selectedBrowser.isBlank(),
                            onClick = { selectedBrowser = "" }
                        )
                    }
                    items(browsers, key = { it.packageName }) { b ->
                        LiquidGlassPill(
                            label = b.label,
                            selected = selectedBrowser == b.packageName,
                            onClick = { selectedBrowser = b.packageName }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin to Quick Access", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalized = PinnedShortcutUtils.normalizeWebsiteUrl(urlInput)
                    if (normalized == null) {
                        urlError = "Enter a valid website URL (e.g. github.com)"
                    } else {
                        val finalTitle = titleInput.trim().ifBlank { PinnedShortcutUtils.extractDomainLabel(normalized) }
                        onSave(finalTitle, normalized, selectedIconKey, selectedAccent, selectedBrowser, isPinned)
                    }
                },
                modifier = Modifier.testTag("website_save_btn")
            ) { Text("Save Website") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AppShortcutPickerDialog(
    sectionLabel: String,
    onPickApp: (InstalledAppItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        loading = true
        apps = InstalledAppsRepository.loadLaunchableApps(context)
        loading = false
    }

    val filtered = remember(apps, search) {
        if (search.isBlank()) apps
        else apps.filter { it.label.contains(search, ignoreCase = true) || it.packageName.contains(search, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add App Shortcut to $sectionLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search installed apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_shortcut_picker_search")
                )
                if (loading) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .clickable { onPickApp(app) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(Icons.Rounded.Apps, contentDescription = app.label, modifier = Modifier.size(32.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.Add, contentDescription = "Pin ${app.label}", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
