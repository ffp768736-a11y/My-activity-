package com.example.features.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.core.data.local.db.AppCollectionEntity
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import com.example.core.widgets.PinnedShortcutUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsHubUniversalAddSheet(
    onPinOrAssignApp: () -> Unit,
    onCreateCustomShortcut: () -> Unit,
    onAddAndroidWidget: () -> Unit,
    onCreateCollection: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add to Apps Hub",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pin installed apps, create custom shortcuts, add widgets, or build collections",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close add menu")
                }
            }

            AddOptionRow(
                icon = Icons.Rounded.PushPin,
                title = "Pin or Assign Installed App",
                subtitle = "Quick-pin apps to the top or add to a collection",
                tag = "universal_add_pin_app",
                onClick = {
                    onDismiss()
                    onPinOrAssignApp()
                }
            )
            AddOptionRow(
                icon = Icons.Rounded.Shortcut,
                title = "Create Custom App Shortcut",
                subtitle = "Resizable shortcut card with original app icon & optional link",
                tag = "universal_add_shortcut",
                onClick = {
                    onDismiss()
                    onCreateCustomShortcut()
                }
            )
            AddOptionRow(
                icon = Icons.Rounded.Widgets,
                title = "Add Compatible Android Widget",
                subtitle = "Embed real AppWidgetHost widgets inside Apps Hub",
                tag = "universal_add_widget",
                onClick = {
                    onDismiss()
                    onAddAndroidWidget()
                }
            )
            AddOptionRow(
                icon = Icons.Rounded.CreateNewFolder,
                title = "New App Collection / Category",
                subtitle = "Create customizable pinned app collections",
                tag = "universal_add_collection",
                onClick = {
                    onDismiss()
                    onCreateCollection()
                }
            )
        }
    }
}

@Composable
private fun AddOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        onClick = onClick,
        contentPadding = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Rounded.Add, contentDescription = null)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppManageSheet(
    item: ManagedAppUiItem,
    collections: List<AppCollectionEntity>,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCycleSize: () -> Unit,
    onToggleHidden: () -> Unit,
    onSaveCategoryAndCollection: (String, String) -> Unit,
    onOpenAppInfo: () -> Unit,
    onRemoveUnavailable: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember(item.packageName) { mutableStateOf(item.entry.category) }
    var selectedCollectionId by remember(item.packageName) { mutableStateOf(item.entry.collectionId) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (item.icon != null) {
                    Image(
                        bitmap = item.icon,
                        contentDescription = item.label,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Icon(Icons.Rounded.Apps, contentDescription = item.label, modifier = Modifier.size(40.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (item.isInstalled) item.packageName else "Uninstalled (${item.packageName})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isInstalled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.isInstalled) {
                    Button(onClick = { onDismiss(); onLaunch() }, shape = CircleShape) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open")
                    }
                } else {
                    Button(onClick = { onRemoveUnavailable(); onDismiss() }, shape = CircleShape) {
                        Text("Remove")
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassPill(
                    label = if (item.entry.isPinned) "Pinned" else "Pin App",
                    selected = item.entry.isPinned,
                    onClick = onTogglePin,
                    icon = Icons.Rounded.PushPin
                )
                LiquidGlassPill(
                    label = if (item.entry.isFavorite) "Favorite" else "Favorite",
                    selected = item.entry.isFavorite,
                    onClick = onToggleFavorite,
                    icon = if (item.entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder
                )
                LiquidGlassPill(
                    label = "Size: ${item.entry.sizeMode}",
                    selected = item.entry.sizeMode != "COMPACT",
                    onClick = onCycleSize,
                    icon = Icons.Rounded.AspectRatio
                )
                LiquidGlassPill(
                    label = if (item.entry.isHidden) "Restore App" else "Hide App",
                    selected = item.entry.isHidden,
                    onClick = {
                        onToggleHidden()
                        onDismiss()
                    },
                    icon = if (item.entry.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff
                )
                if (item.isInstalled) {
                    LiquidGlassPill(
                        label = "App Info",
                        selected = false,
                        onClick = {
                            onOpenAppInfo()
                            onDismiss()
                        },
                        icon = Icons.Rounded.Info
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppsHubLogic.DEFAULT_CATEGORIES.forEach { cat ->
                    LiquidGlassPill(
                        label = cat,
                        selected = selectedCategory.equals(cat, ignoreCase = true),
                        onClick = {
                            selectedCategory = cat
                            onSaveCategoryAndCollection(cat, selectedCollectionId)
                        }
                    )
                }
            }

            if (collections.isNotEmpty()) {
                Text("Custom Pinned Collection", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiquidGlassPill(
                        label = "None",
                        selected = selectedCollectionId.isBlank(),
                        onClick = {
                            selectedCollectionId = ""
                            onSaveCategoryAndCollection(selectedCategory, "")
                        }
                    )
                    collections.forEach { col ->
                        LiquidGlassPill(
                            label = col.name,
                            selected = selectedCollectionId == col.id,
                            onClick = {
                                selectedCollectionId = col.id
                                onSaveCategoryAndCollection(selectedCategory, col.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCollectionDialog(
    existing: AppCollectionEntity? = null,
    onSave: (name: String, accentHex: String, isPinned: Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var accentHex by remember(existing?.id) { mutableStateOf(existing?.accentHex ?: "#22D3EE") }
    var isPinned by remember(existing?.id) { mutableStateOf(existing?.isPinned ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New App Collection" else "Edit Collection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Collection Name (e.g. Music Stack)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Accent Color", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PinnedShortcutUtils.ACCENT_SWATCHES.forEach { hex ->
                        val c = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (hex.equals(accentHex, true)) 2.5.dp else 1.dp, Color.White, CircleShape)
                                .clickable { accentHex = hex }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin Collection to Top", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }
                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(); onDismiss() },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete Collection", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), accentHex, isPinned)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCustomAppShortcutDialog(
    installedApps: List<ManagedAppUiItem>,
    onSave: (title: String, packageName: String, deepLinkUrl: String, accentHex: String, sizeMode: String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedPkg by remember { mutableStateOf(installedApps.firstOrNull()?.packageName ?: "") }
    var title by remember { mutableStateOf(installedApps.firstOrNull()?.label ?: "") }
    var deepLink by remember { mutableStateOf("") }
    var accentHex by remember { mutableStateOf("#22D3EE") }
    var sizeMode by remember { mutableStateOf("COMPACT") }

    val filtered = remember(installedApps, query) {
        val list = installedApps.filter { it.isInstalled }
        if (query.isBlank()) list
        else list.filter { it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom App Shortcut") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter installed apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        val selected = app.packageName == selectedPkg
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    selectedPkg = app.packageName
                                    title = app.label
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp))
                                )
                            }
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Shortcut Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deepLink,
                    onValueChange = { deepLink = it },
                    label = { Text("Optional URL / Deep Link") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("COMPACT" to "Compact", "MEDIUM" to "Medium", "WIDE" to "Wide").forEach { (k, lbl) ->
                        LiquidGlassPill(label = lbl, selected = sizeMode == k, onClick = { sizeMode = k })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && selectedPkg.isNotBlank()) {
                        onSave(title.trim(), selectedPkg, deepLink.trim(), accentHex, sizeMode)
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank() && selectedPkg.isNotBlank()
            ) { Text("Create Shortcut") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PinAppsPickerDialog(
    apps: List<ManagedAppUiItem>,
    onTogglePin: (ManagedAppUiItem) -> Unit,
    onDismiss: () -> Unit
) {
    var q by remember { mutableStateOf("") }
    val filtered = remember(apps, q) {
        val list = apps.filter { it.isInstalled }
        if (q.isBlank()) list else list.filter { it.label.contains(q, true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pin / Unpin Installed Apps") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it },
                    placeholder = { Text("Search apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTogglePin(app) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                )
                            }
                            Text(
                                text = app.label,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Toggle pin",
                                tint = if (app.entry.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun HiddenAppsRestoreDialog(
    hiddenApps: List<ManagedAppUiItem>,
    onRestore: (ManagedAppUiItem) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hidden Apps (${hiddenApps.size})") },
        text = {
            if (hiddenApps.isEmpty()) {
                Text("No apps are currently hidden.")
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(240.dp)) {
                    items(hiddenApps, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (app.icon != null) {
                                Image(
                                    bitmap = app.icon,
                                    contentDescription = app.label,
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                )
                            }
                            Text(
                                text = app.label,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            OutlinedButton(onClick = { onRestore(app) }, shape = CircleShape) {
                                Text("Restore")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}
