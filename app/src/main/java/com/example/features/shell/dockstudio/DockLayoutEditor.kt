package com.example.features.shell.dockstudio

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.navigation.DockIconFolder
import com.example.core.navigation.DockPinnedShortcut
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.MainSection
import com.example.core.navigation.dock.DockFeature
import com.example.core.navigation.dock.DockFeatureRegistry
import com.example.core.widgets.PinnedShortcutUtils
import com.example.features.launcher.InstalledAppItem
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Shared Icon Size / Order / Visibility / Folders / + Add Feature editor used in both
 * Live Preview Studio and 13-Category Settings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockLayoutEditorPanel(
    config: LiquidBarConfig,
    installedApps: List<InstalledAppItem>,
    onUpdateConfig: ((LiquidBarConfig) -> LiquidBarConfig) -> Unit
) {
    val feedback = LocalFeedbackManager.current
    var wiggleEnabled by remember { mutableStateOf(false) }
    var addFeatureOpen by remember { mutableStateOf(false) }
    var addWebsiteOpen by remember { mutableStateOf(false) }
    var createFolderOpen by remember { mutableStateOf(false) }
    var lastRemovedShortcut by remember { mutableStateOf<DockPinnedShortcut?>(null) }

    val orderedIds = remember(config.orderedItemIds, config.pinnedDockShortcuts, config.iconFolders) {
        LiquidBarConfig.normalizeOrderedIds(config.orderedItemIds, config.pinnedDockShortcuts, config.iconFolders)
    }

    val wiggleAngle = if (wiggleEnabled) {
        val inf = rememberInfiniteTransition(label = "dockWiggle")
        val deg by inf.animateFloat(
            initialValue = -1.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(tween(150), RepeatMode.Reverse),
            label = "wiggleDeg"
        )
        deg
    } else 0f

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    feedback.tap()
                    addFeatureOpen = true
                },
                shape = CircleShape,
                modifier = Modifier.testTag("dock_editor_add_feature_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+ Add Feature")
            }
            OutlinedButton(
                onClick = {
                    feedback.tap()
                    addWebsiteOpen = true
                },
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Website")
            }
            OutlinedButton(
                onClick = {
                    feedback.tap()
                    createFolderOpen = true
                },
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Folder")
            }
            LiquidGlassPill(
                label = if (wiggleEnabled) "Wiggle On" else "Wiggle Drag",
                selected = wiggleEnabled,
                onClick = {
                    feedback.selection()
                    wiggleEnabled = !wiggleEnabled
                }
            )
            OutlinedButton(
                onClick = {
                    feedback.confirm()
                    onUpdateConfig {
                        it.copy(
                            orderedItemIds = LiquidBarConfig.DEFAULT_SECTION_ORDER,
                            hiddenSectionKeys = emptyList(),
                            perItemScaleMap = emptyMap()
                        )
                    }
                },
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Restore Order")
            }
        }

        lastRemovedShortcut?.let { removed ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Removed \"${removed.title}\"", style = MaterialTheme.typography.bodySmall)
                TextButton(
                    onClick = {
                        feedback.confirm()
                        onUpdateConfig { cfg ->
                            cfg.copy(
                                pinnedDockShortcuts = cfg.pinnedDockShortcuts + removed,
                                orderedItemIds = cfg.orderedItemIds + removed.id
                            ).validated()
                        }
                        lastRemovedShortcut = null
                    }
                ) {
                    Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Undo")
                }
            }
        }

        var draggingId by remember { mutableStateOf<String?>(null) }
        var dragAccumY by remember { mutableFloatStateOf(0f) }

        val secMap = remember { MainSection.entries.associateBy { it.key } }
        val shortcutMap = remember(config.pinnedDockShortcuts) { config.pinnedDockShortcuts.associateBy { it.id } }
        val folderMap = remember(config.iconFolders) { config.iconFolders.associateBy { it.id } }

        orderedIds.forEachIndexed { index, id ->
            val sec = secMap[id]
            val sc = shortcutMap[id]
            val folder = folderMap[id]
            val title = sec?.label ?: sc?.title ?: folder?.title ?: id
            val isPermanentSection = sec == MainSection.PRIVATE_SPACE
            val subtitle = when {
                isPermanentSection -> "Core Section • Permanent"
                sec != null -> "Core Section"
                sc != null -> "${sc.kind} Shortcut"
                folder != null -> "Folder (${folder.memberIds.size} items)"
                else -> "Dock Item"
            }
            val isHidden = !isPermanentSection && config.hiddenSectionKeys.contains(id)
            val itemScale = (config.perItemScaleMap[id] ?: 1f).coerceIn(0.75f, 1.30f)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        rotationZ = if (wiggleEnabled) (if (index % 2 == 0) wiggleAngle else -wiggleAngle) else 0f
                        if (draggingId == id) {
                            scaleX = 1.02f
                            scaleY = 1.02f
                        }
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = if (isHidden) 0.03f else 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .pointerInput(id, orderedIds) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggingId = id
                                dragAccumY = 0f
                                feedback.longPress()
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumY += dragAmount.y
                                if (abs(dragAccumY) > 68f) {
                                    val delta = if (dragAccumY > 0f) 1 else -1
                                    dragAccumY = 0f
                                    feedback.crownTick()
                                    onUpdateConfig { cfg ->
                                        moveDockOrderId(cfg, id, delta)
                                    }
                                }
                            },
                            onDragEnd = {
                                draggingId = null
                                dragAccumY = 0f
                            },
                            onDragCancel = {
                                draggingId = null
                                dragAccumY = 0f
                            }
                        )
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (folder != null) Icons.Rounded.Folder else Icons.Rounded.DragIndicator,
                        contentDescription = "Drag to reorder $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isHidden) "$subtitle • Hidden" else subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${(itemScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            feedback.crownTick()
                            onUpdateConfig { moveDockOrderId(it, id, -1) }
                        },
                        enabled = index > 0,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move $title left/up", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            feedback.crownTick()
                            onUpdateConfig { moveDockOrderId(it, id, 1) }
                        },
                        enabled = index < orderedIds.lastIndex,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move $title right/down", modifier = Modifier.size(18.dp))
                    }
                    if (!isPermanentSection) {
                        IconButton(
                            onClick = {
                                feedback.toggle()
                                onUpdateConfig { cfg ->
                                    val nextHidden = cfg.hiddenSectionKeys.toMutableList()
                                    if (nextHidden.contains(id)) nextHidden.remove(id)
                                    else {
                                        // Always leave at least 1 core section visible
                                        val visibleSectionsCount = MainSection.entries.count { !nextHidden.contains(it.key) && it.key != id }
                                        if (sec == null || visibleSectionsCount >= 1) {
                                            nextHidden.add(id)
                                        }
                                    }
                                    cfg.copy(hiddenSectionKeys = nextHidden)
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (isHidden) "Show $title" else "Hide $title",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (sc != null || folder != null) {
                        IconButton(
                            onClick = {
                                feedback.selection()
                                if (sc != null) lastRemovedShortcut = sc
                                onUpdateConfig { cfg ->
                                    cfg.copy(
                                        pinnedDockShortcuts = cfg.pinnedDockShortcuts.filterNot { it.id == id },
                                        iconFolders = cfg.iconFolders.filterNot { it.id == id },
                                        orderedItemIds = cfg.orderedItemIds.filterNot { it == id }
                                    )
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove $title",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Slider(
                        value = itemScale,
                        onValueChange = { next ->
                            onUpdateConfig { cfg ->
                                val map = cfg.perItemScaleMap.toMutableMap()
                                map[id] = next.coerceIn(0.75f, 1.30f)
                                cfg.copy(perItemScaleMap = map)
                            }
                        },
                        valueRange = 0.75f..1.30f,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp)
                    )
                }
            }
        }
    }

    if (addFeatureOpen) {
        AddDockFeaturePickerDialog(
            installedApps = installedApps,
            onSelectFeature = { feat ->
                feedback.confirm()
                if (feat is DockFeature.VisualEffect) {
                    onUpdateConfig { cfg ->
                        val legacyFeat = com.example.core.navigation.LiquidBarCustomFeature(
                            id = feat.effectKey,
                            title = feat.title,
                            subtitle = feat.subtitle,
                            actionKey = feat.effectKey,
                            featureType = com.example.core.navigation.LiquidBarFeatureType.VISUAL_EFFECT,
                            enabled = true
                        )
                        val updatedLegacy = (cfg.customFeatures.filterNot { it.actionKey == feat.effectKey } + legacyFeat)
                        cfg.copy(customFeatures = updatedLegacy)
                    }
                } else {
                    val pinned = feat.toPinnedShortcut()
                    onUpdateConfig { cfg ->
                        if (cfg.pinnedDockShortcuts.any { it.id == pinned.id }) cfg
                        else cfg.copy(
                            pinnedDockShortcuts = cfg.pinnedDockShortcuts + pinned,
                            orderedItemIds = cfg.orderedItemIds + pinned.id
                        ).validated()
                    }
                }
                addFeatureOpen = false
            },
            onDismiss = { addFeatureOpen = false }
        )
    }

    if (addWebsiteOpen) {
        AddDockWebsiteDialog(
            onSave = { title, url ->
                val cleanUrl = PinnedShortcutUtils.normalizeWebsiteUrl(url) ?: url.trim()
                val sc = DockPinnedShortcut(
                    id = "dock_web_${UUID.randomUUID().toString().take(8)}",
                    kind = "WEBSITE",
                    title = title.trim().ifBlank { PinnedShortcutUtils.extractDomainLabel(cleanUrl) },
                    subtitle = cleanUrl,
                    iconKey = "globe",
                    targetUrl = cleanUrl,
                    accentHex = "#22D3EE"
                )
                onUpdateConfig { cfg ->
                    cfg.copy(
                        pinnedDockShortcuts = cfg.pinnedDockShortcuts + sc,
                        orderedItemIds = cfg.orderedItemIds + sc.id
                    ).validated()
                }
                addWebsiteOpen = false
            },
            onDismiss = { addWebsiteOpen = false }
        )
    }

    if (createFolderOpen) {
        CreateDockFolderDialog(
            config = config,
            onSave = { title, memberIds ->
                val folder = DockIconFolder(
                    id = "dock_folder_${UUID.randomUUID().toString().take(8)}",
                    title = title.trim().ifBlank { "Group" },
                    memberIds = memberIds
                )
                onUpdateConfig { cfg ->
                    cfg.copy(
                        iconFolders = cfg.iconFolders + folder,
                        orderedItemIds = cfg.orderedItemIds + folder.id
                    ).validated()
                }
                createFolderOpen = false
            },
            onDismiss = { createFolderOpen = false }
        )
    }
}

private fun moveDockOrderId(cfg: LiquidBarConfig, id: String, delta: Int): LiquidBarConfig {
    val list = LiquidBarConfig.normalizeOrderedIds(
        cfg.orderedItemIds,
        cfg.pinnedDockShortcuts,
        cfg.iconFolders
    ).toMutableList()
    val idx = list.indexOf(id)
    if (idx < 0) return cfg
    val target = (idx + delta).coerceIn(0, list.lastIndex)
    if (target == idx) return cfg
    val item = list.removeAt(idx)
    list.add(target, item)
    return cfg.copy(orderedItemIds = list)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddDockFeaturePickerDialog(
    installedApps: List<InstalledAppItem>,
    onSelectFeature: (DockFeature) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ALL") }
    val categories = remember {
        listOf("ALL", "Apps", "AI", "Music", "Quick Actions", "Visual Effects", "Custom Controls")
    }
    val filtered = remember(installedApps, query, category) {
        DockFeatureRegistry.catalogWithAppsAndWebsites(
            installedApps = installedApps,
            query = query,
            categoryFilter = category
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("+ Add Feature to Dock", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps, AI, music, quick actions...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dock_feature_search_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        LiquidGlassPill(
                            label = cat,
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { feat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable { onSelectFeature(feat) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = DockFeatureRegistry.iconForKey(feat.iconKey),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(feat.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${feat.category} • ${feat.subtitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                feat.requiresPermissionHint?.let { hint ->
                                    Text(
                                        text = hint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text("Add", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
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

@Composable
private fun AddDockWebsiteDialog(
    onSave: (title: String, url: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    val valid = PinnedShortcutUtils.normalizeWebsiteUrl(url) != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Website to Dock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Website URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, url) }, enabled = valid) {
                Text("Pin to Dock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreateDockFolderDialog(
    config: LiquidBarConfig,
    onSave: (title: String, memberIds: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("Quick Group") }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    val candidates = remember(config.pinnedDockShortcuts) {
        MainSection.entries.map { it.key to it.label } +
            config.pinnedDockShortcuts.map { it.id to it.title }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Dock Folder") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Select items to group inside folder:", style = MaterialTheme.typography.labelMedium)
                candidates.forEach { (id, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedIds = if (selectedIds.contains(id)) selectedIds - id else selectedIds + id
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedIds.contains(id),
                            onCheckedChange = {
                                selectedIds = if (selectedIds.contains(id)) selectedIds - id else selectedIds + id
                            }
                        )
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, selectedIds.toList()) },
                enabled = title.isNotBlank() && selectedIds.isNotEmpty()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
