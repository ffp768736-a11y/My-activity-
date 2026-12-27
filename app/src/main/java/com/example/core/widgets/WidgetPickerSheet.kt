package com.example.core.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.features.launcher.InstalledAppItem
import com.example.features.launcher.InstalledAppsRepository

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WidgetPickerSheet(
    sectionLabel: String,
    prioritizeMusicApps: Boolean = false,
    showPlacementSelector: Boolean = false,
    selectedPlacementZone: String = "BOTTOM",
    onSelectPlacementZone: (String) -> Unit = {},
    onOpenMusicPlaybackIntegration: (() -> Unit)? = null,
    onAddBuiltinWidget: ((BuiltinWidgetKind) -> Unit)? = null,
    onAddWidgetProvider: (InstalledWidgetProviderItem) -> Unit,
    onAddAppShortcut: (InstalledAppItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hostManager = LocalWidgetHostManager.current
    val feedback = LocalFeedbackManager.current

    var selectedTab by remember { mutableIntStateOf(if (onAddBuiltinWidget != null && !prioritizeMusicApps) 0 else 1) }
    var musicOnlyFilter by remember(prioritizeMusicApps) { mutableStateOf(prioritizeMusicApps) }
    var profileFilter by remember { mutableStateOf("ALL") } // ALL, PERSONAL, WORK
    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var providers by remember { mutableStateOf<List<InstalledWidgetProviderItem>>(emptyList()) }
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }

    LaunchedEffect(hostManager) {
        isLoading = true
        providers = hostManager?.loadInstalledWidgetProviders().orEmpty()
        apps = InstalledAppsRepository.loadAllProfileApps(context)
        isLoading = false
    }

    val hasWorkApps = remember(apps) { apps.any { it.isWorkProfile } }

    val widgetCountByPackage = remember(providers) {
        providers.groupingBy { it.providerPackage }.eachCount()
    }

    val filteredSmartWidgets = remember(query, prioritizeMusicApps) {
        val base = if (prioritizeMusicApps) {
            BuiltinWidgetKind.entries.sortedByDescending {
                it == BuiltinWidgetKind.MUSIC_NOW_PLAYING || it == BuiltinWidgetKind.AUDIO_VISUALIZER
            }
        } else {
            BuiltinWidgetKind.entries
        }
        if (query.isBlank()) base
        else base.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
        }
    }

    val filteredProviders = remember(providers, query, musicOnlyFilter, prioritizeMusicApps) {
        val base = if (musicOnlyFilter) {
            providers.filter { it.isMusicApp }
        } else if (prioritizeMusicApps) {
            providers.sortedByDescending { it.isMusicApp }
        } else {
            providers
        }
        if (query.isBlank()) base
        else base.filter {
            it.appLabel.contains(query, ignoreCase = true) ||
                it.widgetLabel.contains(query, ignoreCase = true) ||
                it.providerPackage.contains(query, ignoreCase = true)
        }
    }

    val filteredApps = remember(apps, query, musicOnlyFilter, prioritizeMusicApps, profileFilter) {
        val profileScoped = when (profileFilter) {
            "PERSONAL" -> apps.filter { !it.isWorkProfile }
            "WORK" -> apps.filter { it.isWorkProfile }
            else -> apps
        }
        val base = if (musicOnlyFilter) {
            profileScoped.filter { it.isMusicApp }
        } else if (prioritizeMusicApps) {
            profileScoped.sortedByDescending { it.isMusicApp }
        } else {
            profileScoped
        }
        if (query.isBlank()) base
        else base.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Widget to $sectionLabel",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Smart live widgets, Android widgets, or quick shortcuts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close picker")
                }
            }

            if (showPlacementSelector) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "TOP" to "Above Player",
                        "BOTTOM" to "Below Player",
                        "TRAY" to "Widgets Tab"
                    ).forEach { (zoneKey, zoneLabel) ->
                        LiquidGlassPill(
                            label = zoneLabel,
                            selected = selectedPlacementZone == zoneKey,
                            onClick = { onSelectPlacementZone(zoneKey) }
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onAddBuiltinWidget != null) {
                    LiquidGlassPill(
                        label = "Smart (${filteredSmartWidgets.size})",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier.testTag("picker_tab_smart_widgets")
                    )
                }
                LiquidGlassPill(
                    label = "Android (${filteredProviders.size})",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = Icons.Rounded.Widgets,
                    modifier = Modifier.testTag("picker_tab_widgets")
                )
                LiquidGlassPill(
                    label = "Apps (${filteredApps.size})",
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = Icons.Rounded.Apps,
                    modifier = Modifier.testTag("picker_tab_shortcuts")
                )
                if (prioritizeMusicApps) {
                    LiquidGlassPill(
                        label = if (musicOnlyFilter) "Music Only" else "All Apps",
                        selected = musicOnlyFilter,
                        onClick = { musicOnlyFilter = !musicOnlyFilter },
                        icon = Icons.Rounded.LibraryMusic,
                        modifier = Modifier.testTag("picker_music_filter_pill")
                    )
                }
            }

            if (selectedTab == 2 && hasWorkApps) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ALL" to "All Profiles", "PERSONAL" to "Personal", "WORK" to "Work Profile").forEach { (key, label) ->
                        LiquidGlassPill(
                            label = label,
                            selected = profileFilter == key,
                            onClick = { profileFilter = key },
                            modifier = Modifier.testTag("picker_profile_${key.lowercase()}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        if (prioritizeMusicApps) "Search YouTube Music, JioSaavn, Smart widgets..."
                        else "Search smart widgets, Android widgets, or apps..."
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("widget_picker_search")
            )

            if (isLoading && selectedTab != 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Scanning installed widgets & apps...")
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            items(filteredSmartWidgets, key = { it.kindKey }) { kind ->
                                val accent = parseHexColor(kind.accentHex, MaterialTheme.colorScheme.primary)
                                LiquidGlassCard(contentPadding = 12.dp, highlightColor = accent) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(accent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(kind.icon, contentDescription = kind.title, tint = accent)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = kind.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = kind.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                feedback.confirm()
                                                onAddBuiltinWidget?.invoke(kind)
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier.testTag("add_smart_widget_${kind.kindKey}")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add")
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (filteredProviders.isEmpty()) {
                                item {
                                    LiquidGlassCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = if (musicOnlyFilter) {
                                                    "No native music widgets found in this filter. Switch to Smart Widgets or App Shortcuts."
                                                } else {
                                                    "No matching Android widgets found on this device."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (musicOnlyFilter) {
                                                    OutlinedButton(onClick = { musicOnlyFilter = false }, shape = CircleShape) {
                                                        Text("Show All Device Widgets")
                                                    }
                                                }
                                                if (onAddBuiltinWidget != null) {
                                                    Button(onClick = { selectedTab = 0 }, shape = CircleShape) {
                                                        Text("Smart Widgets")
                                                    }
                                                }
                                                if (onOpenMusicPlaybackIntegration != null) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            onDismiss()
                                                            onOpenMusicPlaybackIntegration()
                                                        },
                                                        shape = CircleShape
                                                    ) {
                                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Playback Sync")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(filteredProviders, key = { "${it.providerPackage}/${it.providerClass}" }) { item ->
                                    LiquidGlassCard(contentPadding = 12.dp) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (item.icon != null) {
                                                Image(
                                                    bitmap = item.icon,
                                                    contentDescription = item.widgetLabel,
                                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Widgets,
                                                    contentDescription = item.widgetLabel,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(36.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.widgetLabel,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${item.appLabel} • ${item.minWidthDp}x${item.minHeightDp}dp",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    feedback.confirm()
                                                    onAddWidgetProvider(item)
                                                },
                                                shape = CircleShape
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Add")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            if (filteredApps.isEmpty()) {
                                item {
                                    LiquidGlassCard {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "No matching launchable apps found.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (musicOnlyFilter) {
                                                OutlinedButton(onClick = { musicOnlyFilter = false }, shape = CircleShape) {
                                                    Text("Show All Apps")
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(
                                    filteredApps,
                                    key = { "${it.userSerialNumber}_${it.packageName}_${it.activityClassName}" }
                                ) { app ->
                                    val nativeWidgetCount = if (app.isWorkProfile) 0 else (widgetCountByPackage[app.packageName] ?: 0)
                                    LiquidGlassCard(contentPadding = 12.dp) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (app.icon != null) {
                                                Image(
                                                    bitmap = app.icon,
                                                    contentDescription = if (app.isWorkProfile) "${app.label} (Work)" else app.label,
                                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                                )
                                            } else {
                                                Icon(Icons.Rounded.Apps, contentDescription = app.label, modifier = Modifier.size(32.dp))
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        app.label,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (app.isWorkProfile) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (app.isProfilePaused) MaterialTheme.colorScheme.errorContainer
                                                                    else MaterialTheme.colorScheme.primaryContainer
                                                                )
                                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                                        ) {
                                                            Text(
                                                                text = if (app.isProfilePaused) "Work • Paused" else "Work",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (app.isProfilePaused) MaterialTheme.colorScheme.onErrorContainer
                                                                else MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = when {
                                                        app.isWorkProfile && app.isProfilePaused -> "Work Profile is currently paused"
                                                        app.isWorkProfile -> "Work Profile • ${app.packageName}"
                                                        nativeWidgetCount > 0 -> "$nativeWidgetCount native widget(s) available"
                                                        else -> app.packageName
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    feedback.confirm()
                                                    onAddAppShortcut(app)
                                                },
                                                shape = CircleShape
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Pin")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
