package com.example.features.shell.dockstudio

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.navigation.ALL_CONTEXTUAL_SHORTCUT_CATALOG
import com.example.core.navigation.DockGestureAction
import com.example.core.navigation.DockGestureSlot
import com.example.core.navigation.DockProfile
import com.example.core.navigation.LiquidBarConfig
import com.example.core.navigation.MainSection
import com.example.core.navigation.dock.DockProfileManager
import com.example.core.navigation.dock.evaluateGestureEvent
import kotlin.math.roundToInt

@Composable
fun DockSettingsCategoryCard(
    title: String,
    subtitle: String,
    onResetCategory: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val feedback = LocalFeedbackManager.current
    LiquidGlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onResetCategory != null) {
                    IconButton(
                        onClick = {
                            feedback.confirm()
                            onResetCategory()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Reset $title",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
fun DockSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range
        )
    }
}

@Composable
fun DockSwitchRow(
    label: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockProfilesSectionContent(
    cfg: LiquidBarConfig,
    isAdvanced: Boolean,
    onUpdateConfig: ((LiquidBarConfig) -> LiquidBarConfig) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    val feedback = LocalFeedbackManager.current
    val allProfiles = remember(cfg.customProfiles) { DockProfileManager.allProfiles(cfg) }
    var createOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DockProfile?>(null) }
    var deletedUndo by remember { mutableStateOf<DockProfile?>(null) }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        allProfiles.forEach { profile ->
            val selected = cfg.activeProfileId == profile.id
            val pColor = parseHexColor(profile.configSnapshot.primaryColorHex, Color.Cyan)
            val sColor = parseHexColor(profile.configSnapshot.secondaryColorHex, Color.Magenta)
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected) pColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f)
                    )
                    .border(
                        width = if (selected) 1.8.dp else 1.dp,
                        color = if (selected) pColor else Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        feedback.selection()
                        onUpdateConfig {
                            DockProfileManager.activateProfile(it, profile.id, isManualUserChoice = true)
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Live Mini Dock Thumbnail Preview
                Box(
                    modifier = Modifier
                        .width(84.dp)
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(pColor.copy(alpha = 0.35f), sColor.copy(alpha = 0.35f))))
                        .border(1.2.dp, Brush.horizontalGradient(listOf(pColor, sColor)), CircleShape)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!profile.isBuiltIn && selected) {
                        IconButton(
                            onClick = { renameTarget = profile },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Rename ${profile.name}",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                onUpdateConfig { cur ->
                                    val (next, deleted) = DockProfileManager.deleteCustomProfile(cur, profile.id)
                                    deletedUndo = deleted
                                    next
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete ${profile.name}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    deletedUndo?.let { deleted ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Deleted \"${deleted.name}\"", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = {
                onUpdateConfig { DockProfileManager.restoreDeletedProfile(it, deleted) }
                deletedUndo = null
            }) {
                Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Undo")
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(onClick = { createOpen = true }, shape = CircleShape) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Save Current as Profile")
        }
        OutlinedButton(
            onClick = {
                onUpdateConfig { DockProfileManager.duplicateProfile(it, it.activeProfileId) }
            },
            shape = CircleShape
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Duplicate")
        }
        OutlinedButton(onClick = onExportJson, shape = CircleShape) {
            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Export JSON")
        }
        OutlinedButton(onClick = onImportJson, shape = CircleShape) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Import JSON")
        }
    }

    if (isAdvanced) {
        DockSwitchRow(
            label = "Smart Auto-Switch Profiles",
            subtitle = "Auto-switch for Music Playback or Dark/Light theme (respects manual overrides for 30m)",
            checked = cfg.smartAutoSwitchEnabled
        ) { v ->
            onUpdateConfig { it.copy(smartAutoSwitchEnabled = v, manualProfileOverrideUntilMs = 0L) }
        }
    }

    if (createOpen) {
        var name by remember { mutableStateOf("My Dock Preset") }
        AlertDialog(
            onDismissRequest = { createOpen = false },
            title = { Text("Create Dock Profile") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateConfig { DockProfileManager.createCustomProfile(it, name) }
                    createOpen = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { createOpen = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Profile") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateConfig { DockProfileManager.renameCustomProfile(it, target.id, newName) }
                    renameTarget = null
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockGesturesSectionContent(
    cfg: LiquidBarConfig,
    isAdvanced: Boolean,
    onUpdateConfig: ((LiquidBarConfig) -> LiquidBarConfig) -> Unit
) {
    val feedback = LocalFeedbackManager.current
    var testerLog by remember { mutableStateOf("Tap a slot below or trigger a test gesture") }

    DockSwitchRow(
        label = "Whole-Screen Horizontal Swipe",
        subtitle = "Swipe left/right anywhere across screens to glide between Dock sections",
        checked = cfg.wholeScreenHorizontalSwipeEnabled
    ) { v -> onUpdateConfig { it.copy(wholeScreenHorizontalSwipeEnabled = v) } }

    DockSwitchRow(
        label = "Press & Slide Dock Scrubbing",
        subtitle = "Long-press Dock and slide finger across items with rotary tick feedback",
        checked = cfg.pressSlideScrubEnabled
    ) { v -> onUpdateConfig { it.copy(pressSlideScrubEnabled = v) } }

    DockSliderRow(
        "Swipe Sensitivity (${String.format("%.2fx", cfg.swipeSensitivity)})",
        cfg.swipeSensitivity,
        0.5f..2.0f
    ) { v -> onUpdateConfig { it.copy(swipeSensitivity = v) } }

    DockGestureSlot.entries.forEach { slot ->
        if (!isAdvanced && (slot == DockGestureSlot.SWIPE_LEFT || slot == DockGestureSlot.SWIPE_RIGHT)) {
            return@forEach
        }
        val currentAction = cfg.gestureActionFor(slot)
        var menuOpen by remember { mutableStateOf(false) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .clickable { menuOpen = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(slot.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                if (slot == DockGestureSlot.DOUBLE_TAP && currentAction == DockGestureAction.NONE) {
                    Text("Unassigned (0ms zero-delay single tap active)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Box {
                Text(
                    text = currentAction.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DockGestureAction.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.displayName) },
                            onClick = {
                                menuOpen = false
                                feedback.selection()
                                onUpdateConfig { cur ->
                                    val nextMap = cur.gestureBindings.toMutableMap()
                                    nextMap[slot.name] = option.name
                                    cur.copy(gestureBindings = nextMap)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Gesture Tester Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Gesture Tester", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
        Text(testerLog, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(DockGestureSlot.TAP, DockGestureSlot.DOUBLE_TAP, DockGestureSlot.LONG_PRESS, DockGestureSlot.SWIPE_UP, DockGestureSlot.SWIPE_DOWN).forEach { slot ->
                LiquidGlassPill(
                    label = "Test ${slot.displayName}",
                    selected = false,
                    onClick = {
                        feedback.selection()
                        val eval = evaluateGestureEvent(slot, cfg)
                        val latencyNote = if (eval.zeroDelayTap) " • 0ms tap" else ""
                        testerLog = "${slot.displayName} -> ${eval.action.displayName}$latencyNote"
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DockContextualCustomizerRow(
    cfg: LiquidBarConfig,
    onUpdateConfig: ((LiquidBarConfig) -> LiquidBarConfig) -> Unit
) {
    var pickerSection by remember { mutableStateOf<MainSection?>(null) }
    Text("Customize Contextual Row per Section", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MainSection.entries.forEach { sec ->
            val hasCustom = !cfg.customContextualBySection[sec.key].isNullOrEmpty()
            LiquidGlassPill(
                label = if (hasCustom) "${sec.label} *" else sec.label,
                selected = hasCustom,
                onClick = { pickerSection = sec }
            )
        }
    }

    pickerSection?.let { sec ->
        val currentIds = cfg.customContextualBySection[sec.key].orEmpty().toSet()
        var selected by remember(sec, currentIds) { mutableStateOf(currentIds) }

        AlertDialog(
            onDismissRequest = { pickerSection = null },
            title = { Text("${sec.label} Quick Chips") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pick chips for ${sec.label} contextual row (leave empty for defaults):", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.height(240.dp)) {
                        androidx.compose.foundation.lazy.LazyColumn {
                            items(ALL_CONTEXTUAL_SHORTCUT_CATALOG.size) { idx ->
                                val item = ALL_CONTEXTUAL_SHORTCUT_CATALOG[idx]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selected = if (selected.contains(item.id)) selected - item.id else selected + item.id
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = selected.contains(item.id),
                                        onCheckedChange = {
                                            selected = if (selected.contains(item.id)) selected - item.id else selected + item.id
                                        }
                                    )
                                    Text(item.label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateConfig { cur ->
                        val next = cur.customContextualBySection.toMutableMap()
                        if (selected.isEmpty()) next.remove(sec.key) else next[sec.key] = selected.toList()
                        cur.copy(customContextualBySection = next)
                    }
                    pickerSection = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { pickerSection = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun DockMicFallbackToggleRow(
    cfg: LiquidBarConfig,
    onUpdateConfig: ((LiquidBarConfig) -> LiquidBarConfig) -> Unit
) {
    val context = LocalContext.current
    var showRationaleDialog by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateConfig { it.copy(micFallbackEnabled = true) }
        }
    }

    DockSwitchRow(
        label = "Mic Reactive Fallback",
        subtitle = "Foreground-only ambient frequency reaction (best with speakers; stops automatically when hidden/backgrounded; zero audio recorded)",
        checked = cfg.micFallbackEnabled
    ) { desired ->
        if (!desired) {
            onUpdateConfig { it.copy(micFallbackEnabled = false) }
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                onUpdateConfig { it.copy(micFallbackEnabled = true) }
            } else {
                showRationaleDialog = true
            }
        }
    }

    if (showRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showRationaleDialog = false },
            title = { Text("Enable Live Audio Mic Mode?") },
            text = {
                Text(
                    "Microphone FFT runs strictly in the foreground to drive live Dock wave/border visuals when external players do not expose audio spectrum data. No audio is ever stored or uploaded. Note: wired/Bluetooth headphones reduce speaker pickup."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showRationaleDialog = false
                    permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) { Text("Grant Microphone") }
            },
            dismissButton = {
                TextButton(onClick = { showRationaleDialog = false }) { Text("Cancel") }
            }
        )
    }
}
