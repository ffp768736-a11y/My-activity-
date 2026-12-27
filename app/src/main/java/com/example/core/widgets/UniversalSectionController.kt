package com.example.core.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.data.local.db.PlacedWidgetEntity
import com.example.core.data.local.db.SectionLayoutEntity
import android.widget.Toast
import com.example.features.launcher.InstalledAppItem
import com.example.features.launcher.InstalledAppsRepository
import com.example.features.launcher.WorkShortcutCodec
import kotlinx.coroutines.launch
import java.util.UUID

data class PendingWidgetBind(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val heightDp: Int,
    val placementZone: String,
    val configureComponent: ComponentName?
)

fun cycleWidgetPlacementZone(current: String): String = when (current) {
    "TOP" -> "BOTTOM"
    "BOTTOM" -> "TRAY"
    else -> "TOP"
}

fun placementZoneLabel(zone: String): String = when (zone) {
    "TOP" -> "Above Player"
    "TRAY" -> "Widgets Tab"
    else -> "Below Player"
}

class UniversalSectionWidgetController(
    val sectionId: String,
    val sectionLabel: String,
    val placedWidgets: List<PlacedWidgetEntity>,
    val cardItems: List<UniversalCardLayoutItem>,
    val isEditMode: Boolean,
    val showPicker: Boolean,
    val showHiddenDialog: Boolean,
    val selectedPlacementZone: String,
    val onSelectPlacementZone: (String) -> Unit,
    val onSetEditMode: (Boolean) -> Unit,
    val onCancelEditMode: () -> Unit,
    val onOpenPicker: () -> Unit,
    val onOpenPickerForZone: (String) -> Unit,
    val onDismissPicker: () -> Unit,
    val onOpenHiddenDialog: () -> Unit,
    val onDismissHiddenDialog: () -> Unit,
    val onAddBuiltinWidget: (BuiltinWidgetKind) -> Unit,
    val onAddWidgetProvider: (InstalledWidgetProviderItem) -> Unit,
    val onAddAppShortcut: (InstalledAppItem) -> Unit,
    val onMoveWidget: (PlacedWidgetEntity, Int) -> Unit,
    val onToggleWidgetWidth: (PlacedWidgetEntity) -> Unit,
    val onCycleWidgetHeight: (PlacedWidgetEntity) -> Unit,
    val onResizeWidgetHeightDp: (PlacedWidgetEntity, Int) -> Unit,
    val onToggleWidgetPin: (PlacedWidgetEntity) -> Unit,
    val onCycleWidgetPlacement: (PlacedWidgetEntity) -> Unit,
    val onRenameWidget: (PlacedWidgetEntity, String) -> Unit,
    val onUpdateWidget: (PlacedWidgetEntity) -> Unit,
    val onRemoveWidget: (PlacedWidgetEntity) -> Unit,
    val onConfigureWidget: (PlacedWidgetEntity) -> Unit,
    val onMoveCard: (String, Int) -> Unit,
    val onToggleCardWidth: (String) -> Unit,
    val onCycleCardHeight: (String) -> Unit,
    val onResizeCardHeightDp: (String, Int) -> Unit,
    val onHideCard: (String) -> Unit,
    val onRemoveCard: (String) -> Unit,
    val onRestoreCard: (String) -> Unit,
    val onRenameCard: (String, String) -> Unit,
    val onUpdateCardItem: (UniversalCardLayoutItem) -> Unit,
    val onResetCardLayout: () -> Unit
)

@Composable
fun rememberUniversalSectionController(
    userId: String,
    sectionId: String,
    sectionLabel: String,
    defaultCards: List<UniversalCardLayoutItem>,
    defaultPlacementZone: String = "BOTTOM"
): UniversalSectionWidgetController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hostManager = LocalWidgetHostManager.current
    val db = remember(context) { PersonalOsDatabase.getInstance(context) }

    val layoutEntity by remember(userId, sectionId) {
        db.sectionLayoutDao().observeForSection(userId, sectionId)
    }.collectAsStateWithLifecycle(initialValue = null)

    val savedWidgets by remember(userId, sectionId) {
        db.placedWidgetDao().observeForSection(userId, sectionId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val savedCards = remember(layoutEntity?.layoutJson, defaultCards) {
        UniversalCardLayoutEngine.decodeOrDefault(layoutEntity?.layoutJson, defaultCards)
    }

    var isEditMode by remember(sectionId) { mutableStateOf(false) }
    var draftCards by remember(sectionId) { mutableStateOf<List<UniversalCardLayoutItem>?>(null) }
    var draftWidgets by remember(sectionId) { mutableStateOf<List<PlacedWidgetEntity>?>(null) }
    var pendingRemovedWidgets by remember(sectionId) { mutableStateOf<List<PlacedWidgetEntity>>(emptyList()) }

    val activeCards = if (isEditMode && draftCards != null) draftCards!! else savedCards
    val activeWidgets = if (isEditMode && draftWidgets != null) draftWidgets!! else savedWidgets

    var showPicker by remember(sectionId) { mutableStateOf(false) }
    var showHiddenDialog by remember(sectionId) { mutableStateOf(false) }
    var selectedPlacementZone by remember(sectionId) { mutableStateOf(defaultPlacementZone) }
    var pendingBind by remember { mutableStateOf<PendingWidgetBind?>(null) }
    var pendingConfigureWidget by remember { mutableStateOf<PlacedWidgetEntity?>(null) }

    fun persistCards(updated: List<UniversalCardLayoutItem>) {
        scope.launch {
            db.sectionLayoutDao().upsert(
                SectionLayoutEntity(
                    userId = userId,
                    sectionId = sectionId,
                    layoutJson = UniversalCardLayoutEngine.encode(updated),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateCards(transform: (List<UniversalCardLayoutItem>) -> List<UniversalCardLayoutItem>) {
        val next = transform(activeCards)
        if (isEditMode) {
            draftCards = next
        } else {
            persistCards(next)
        }
    }

    fun updateWidgets(transform: (List<PlacedWidgetEntity>) -> List<PlacedWidgetEntity>) {
        val next = transform(activeWidgets)
        if (isEditMode) {
            draftWidgets = next
        } else {
            scope.launch {
                db.placedWidgetDao().upsertAll(next)
            }
        }
    }

    fun commitEditMode() {
        val finalCards = draftCards
        val finalWidgets = draftWidgets
        val removed = pendingRemovedWidgets
        isEditMode = false
        draftCards = null
        draftWidgets = null
        pendingRemovedWidgets = emptyList()

        scope.launch {
            if (finalCards != null) {
                db.sectionLayoutDao().upsert(
                    SectionLayoutEntity(
                        userId = userId,
                        sectionId = sectionId,
                        layoutJson = UniversalCardLayoutEngine.encode(finalCards),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            if (finalWidgets != null) {
                db.placedWidgetDao().upsertAll(finalWidgets)
            }
            removed.forEach { w ->
                if (!w.isShortcutOnly && w.appWidgetId > 0) {
                    hostManager?.deleteWidgetId(w.appWidgetId)
                }
                db.placedWidgetDao().deleteById(userId, w.id)
            }
        }
    }

    fun cancelEditMode() {
        isEditMode = false
        draftCards = null
        draftWidgets = null
        pendingRemovedWidgets = emptyList()
    }

    fun persistPlacedWidget(
        appWidgetId: Int,
        providerPackage: String,
        providerClass: String,
        label: String,
        isShortcutOnly: Boolean,
        widthSpan: Int,
        heightDp: Int,
        placementZone: String,
        widgetKind: String
    ) {
        val nextOrder = (activeWidgets.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val entity = PlacedWidgetEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            sectionId = sectionId,
            appWidgetId = appWidgetId,
            providerPackage = providerPackage,
            providerClass = providerClass,
            label = label,
            isShortcutOnly = isShortcutOnly,
            widthSpan = widthSpan,
            heightDp = heightDp.coerceIn(100, 440),
            sortOrder = nextOrder,
            isPinned = false,
            placementZone = placementZone,
            widgetKind = widgetKind
        )
        if (isEditMode) {
            draftWidgets = activeWidgets + entity
        } else {
            scope.launch {
                db.placedWidgetDao().upsert(entity)
            }
        }
    }

    val configureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingBind
        if (pending != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                persistPlacedWidget(
                    appWidgetId = pending.appWidgetId,
                    providerPackage = pending.providerPackage,
                    providerClass = pending.providerClass,
                    label = pending.label,
                    isShortcutOnly = false,
                    widthSpan = 2,
                    heightDp = pending.heightDp,
                    placementZone = pending.placementZone,
                    widgetKind = "APP_WIDGET"
                )
            } else {
                hostManager?.deleteWidgetId(pending.appWidgetId)
            }
            pendingBind = null
        }
        pendingConfigureWidget = null
    }

    val bindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingBind ?: return@rememberLauncherForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            val cfg = pending.configureComponent
            if (cfg != null) {
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = cfg
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
                }
                val started = runCatching { configureLauncher.launch(cfgIntent); true }.getOrDefault(false)
                if (!started) {
                    persistPlacedWidget(
                        appWidgetId = pending.appWidgetId,
                        providerPackage = pending.providerPackage,
                        providerClass = pending.providerClass,
                        label = pending.label,
                        isShortcutOnly = false,
                        widthSpan = 2,
                        heightDp = pending.heightDp,
                        placementZone = pending.placementZone,
                        widgetKind = "APP_WIDGET"
                    )
                    pendingBind = null
                }
            } else {
                persistPlacedWidget(
                    appWidgetId = pending.appWidgetId,
                    providerPackage = pending.providerPackage,
                    providerClass = pending.providerClass,
                    label = pending.label,
                    isShortcutOnly = false,
                    widthSpan = 2,
                    heightDp = pending.heightDp,
                    placementZone = pending.placementZone,
                    widgetKind = "APP_WIDGET"
                )
                pendingBind = null
            }
        } else {
            hostManager?.deleteWidgetId(pending.appWidgetId)
            pendingBind = null
        }
    }

    fun startAddWidgetProvider(provider: InstalledWidgetProviderItem) {
        val zone = selectedPlacementZone
        showPicker = false
        if (hostManager == null) {
            persistPlacedWidget(
                appWidgetId = -1,
                providerPackage = provider.providerPackage,
                providerClass = provider.providerClass,
                label = provider.widgetLabel,
                isShortcutOnly = true,
                widthSpan = 1,
                heightDp = 140,
                placementZone = zone,
                widgetKind = "SHORTCUT"
            )
            return
        }
        val widgetId = hostManager.allocateWidgetId()
        val heightDp = provider.minHeightDp.coerceIn(140, 280)
        val bound = hostManager.tryBindWidgetId(widgetId, provider.componentName)
        if (bound) {
            val cfg = provider.providerInfo.configure
            if (cfg != null) {
                pendingBind = PendingWidgetBind(
                    appWidgetId = widgetId,
                    providerPackage = provider.providerPackage,
                    providerClass = provider.providerClass,
                    label = provider.widgetLabel,
                    heightDp = heightDp,
                    placementZone = zone,
                    configureComponent = cfg
                )
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = cfg
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                val started = runCatching { configureLauncher.launch(cfgIntent); true }.getOrDefault(false)
                if (!started) {
                    persistPlacedWidget(
                        appWidgetId = widgetId,
                        providerPackage = provider.providerPackage,
                        providerClass = provider.providerClass,
                        label = provider.widgetLabel,
                        isShortcutOnly = false,
                        widthSpan = 2,
                        heightDp = heightDp,
                        placementZone = zone,
                        widgetKind = "APP_WIDGET"
                    )
                    pendingBind = null
                }
            } else {
                persistPlacedWidget(
                    appWidgetId = widgetId,
                    providerPackage = provider.providerPackage,
                    providerClass = provider.providerClass,
                    label = provider.widgetLabel,
                    isShortcutOnly = false,
                    widthSpan = 2,
                    heightDp = heightDp,
                    placementZone = zone,
                    widgetKind = "APP_WIDGET"
                )
            }
        } else {
            pendingBind = PendingWidgetBind(
                appWidgetId = widgetId,
                providerPackage = provider.providerPackage,
                providerClass = provider.providerClass,
                label = provider.widgetLabel,
                heightDp = heightDp,
                placementZone = zone,
                configureComponent = provider.providerInfo.configure
            )
            val launched = runCatching {
                bindLauncher.launch(hostManager.createBindIntent(widgetId, provider.componentName))
                true
            }.getOrDefault(false)
            if (!launched) {
                hostManager.deleteWidgetId(widgetId)
                pendingBind = null
                persistPlacedWidget(
                    appWidgetId = -1,
                    providerPackage = provider.providerPackage,
                    providerClass = provider.providerClass,
                    label = provider.widgetLabel,
                    isShortcutOnly = true,
                    widthSpan = 1,
                    heightDp = 140,
                    placementZone = zone,
                    widgetKind = "SHORTCUT"
                )
            }
        }
    }

    return UniversalSectionWidgetController(
        sectionId = sectionId,
        sectionLabel = sectionLabel,
        placedWidgets = activeWidgets,
        cardItems = activeCards,
        isEditMode = isEditMode,
        showPicker = showPicker,
        showHiddenDialog = showHiddenDialog,
        selectedPlacementZone = selectedPlacementZone,
        onSelectPlacementZone = { selectedPlacementZone = it },
        onSetEditMode = { enter ->
            if (enter && !isEditMode) {
                draftCards = savedCards
                draftWidgets = savedWidgets
                pendingRemovedWidgets = emptyList()
                isEditMode = true
            } else if (!enter && isEditMode) {
                commitEditMode()
            }
        },
        onCancelEditMode = ::cancelEditMode,
        onOpenPicker = { showPicker = true },
        onOpenPickerForZone = { zone ->
            selectedPlacementZone = zone
            showPicker = true
        },
        onDismissPicker = { showPicker = false },
        onOpenHiddenDialog = { showHiddenDialog = true },
        onDismissHiddenDialog = { showHiddenDialog = false },
        onAddBuiltinWidget = { kind ->
            val zone = selectedPlacementZone
            showPicker = false
            persistPlacedWidget(
                appWidgetId = -1,
                providerPackage = "",
                providerClass = kind.kindKey,
                label = kind.title,
                isShortcutOnly = true,
                widthSpan = kind.defaultWidthSpan,
                heightDp = kind.defaultHeightDp,
                placementZone = zone,
                widgetKind = kind.kindKey
            )
        },
        onAddWidgetProvider = ::startAddWidgetProvider,
        onAddAppShortcut = { app ->
            val zone = selectedPlacementZone
            showPicker = false
            val encodedClass = if (app.isWorkProfile) {
                WorkShortcutCodec.encode(app.userSerialNumber, app.activityClassName)
            } else ""
            persistPlacedWidget(
                appWidgetId = -1,
                providerPackage = app.packageName,
                providerClass = encodedClass,
                label = app.label,
                isShortcutOnly = true,
                widthSpan = 1,
                heightDp = 128,
                placementZone = zone,
                widgetKind = if (app.isWorkProfile) "WORK_SHORTCUT" else "SHORTCUT"
            )
        },
        onMoveWidget = { target, delta ->
            updateWidgets { list ->
                val sorted = list.sortedWith(
                    compareByDescending<PlacedWidgetEntity> { it.isPinned }.thenBy { it.sortOrder }
                ).toMutableList()
                val idx = sorted.indexOfFirst { it.id == target.id }
                if (idx < 0 || sorted.isEmpty()) return@updateWidgets list
                val dest = (idx + delta).coerceIn(0, sorted.lastIndex)
                if (dest != idx) {
                    val moved = sorted.removeAt(idx)
                    sorted.add(dest, moved)
                    sorted.mapIndexed { i, item ->
                        item.copy(sortOrder = i, updatedAtMillis = System.currentTimeMillis())
                    }
                } else list
            }
        },
        onToggleWidgetWidth = { w ->
            updateWidgets { list ->
                list.map {
                    if (it.id == w.id) {
                        it.copy(widthSpan = if (it.widthSpan == 2) 1 else 2, updatedAtMillis = System.currentTimeMillis())
                    } else it
                }
            }
        },
        onCycleWidgetHeight = { w ->
            updateWidgets { list ->
                val next = when {
                    w.heightDp < 160 -> 190
                    w.heightDp < 230 -> 260
                    w.heightDp < 320 -> 340
                    else -> 130
                }
                list.map {
                    if (it.id == w.id) it.copy(heightDp = next, updatedAtMillis = System.currentTimeMillis()) else it
                }
            }
        },
        onResizeWidgetHeightDp = { w, newHeightDp ->
            val clamped = newHeightDp.coerceIn(100, 440)
            updateWidgets { list ->
                list.map {
                    if (it.id == w.id) it.copy(heightDp = clamped, updatedAtMillis = System.currentTimeMillis()) else it
                }
            }
        },
        onToggleWidgetPin = { w ->
            updateWidgets { list ->
                list.map {
                    if (it.id == w.id) it.copy(isPinned = !it.isPinned, updatedAtMillis = System.currentTimeMillis()) else it
                }
            }
        },
        onCycleWidgetPlacement = { w ->
            updateWidgets { list ->
                list.map {
                    if (it.id == w.id) {
                        it.copy(
                            placementZone = cycleWidgetPlacementZone(it.placementZone),
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    } else it
                }
            }
        },
        onRenameWidget = { w, title ->
            updateWidgets { list ->
                list.map {
                    if (it.id == w.id) it.copy(customTitle = title.trim(), updatedAtMillis = System.currentTimeMillis()) else it
                }
            }
        },
        onUpdateWidget = { updated ->
            updateWidgets { list ->
                list.map { if (it.id == updated.id) updated else it }
            }
        },
        onRemoveWidget = { w ->
            if (isEditMode) {
                draftWidgets = activeWidgets.filterNot { it.id == w.id }
                pendingRemovedWidgets = (pendingRemovedWidgets + w).distinctBy { it.id }
            } else {
                scope.launch {
                    if (!w.isShortcutOnly && w.appWidgetId > 0) {
                        hostManager?.deleteWidgetId(w.appWidgetId)
                    }
                    db.placedWidgetDao().deleteById(userId, w.id)
                }
            }
        },
        onConfigureWidget = { w ->
            val info = hostManager?.getProviderInfo(w.appWidgetId)
            val cfg = info?.configure
            if (cfg != null) {
                pendingConfigureWidget = w
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = cfg
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, w.appWidgetId)
                }
                runCatching { configureLauncher.launch(intent) }
            }
        },
        onMoveCard = { id, delta ->
            updateCards { UniversalCardLayoutEngine.moveCard(it, id, delta) }
        },
        onToggleCardWidth = { id ->
            updateCards { UniversalCardLayoutEngine.toggleWidth(it, id) }
        },
        onCycleCardHeight = { id ->
            updateCards { UniversalCardLayoutEngine.cycleHeight(it, id) }
        },
        onResizeCardHeightDp = { id, heightDp ->
            updateCards { UniversalCardLayoutEngine.setHeightDp(it, id, heightDp) }
        },
        onHideCard = { id ->
            updateCards { UniversalCardLayoutEngine.setVisible(it, id, false) }
        },
        onRemoveCard = { id ->
            updateCards { UniversalCardLayoutEngine.removeCard(it, id) }
        },
        onRestoreCard = { id ->
            updateCards { UniversalCardLayoutEngine.restoreCard(it, id) }
        },
        onRenameCard = { id, title ->
            updateCards { UniversalCardLayoutEngine.renameCard(it, id, title) }
        },
        onUpdateCardItem = { updated ->
            updateCards { UniversalCardLayoutEngine.updateCard(it, updated.id) { updated } }
        },
        onResetCardLayout = {
            val resetCards = defaultCards.mapIndexed { idx, item -> item.copy(order = idx) }
            val resetWidgets = savedWidgets.mapIndexed { idx, w ->
                w.copy(
                    widthSpan = if (w.isShortcutOnly) 1 else 2,
                    heightDp = if (w.isShortcutOnly) 140 else 180,
                    sortOrder = idx,
                    styleConfigJson = "",
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            isEditMode = false
            draftCards = null
            draftWidgets = null
            pendingRemovedWidgets = emptyList()
            persistCards(resetCards)
            if (resetWidgets.isNotEmpty()) {
                scope.launch {
                    db.placedWidgetDao().upsertAll(resetWidgets)
                }
            }
        }
    )
}

@Composable
fun UniversalSectionWidgetsBlock(
    controller: UniversalSectionWidgetController,
    widgetsOverride: List<PlacedWidgetEntity>? = null,
    prioritizeMusicApps: Boolean = false,
    showPlacementControls: Boolean = false,
    renderModals: Boolean = true,
    onOpenMusicPlaybackIntegration: (() -> Unit)? = null,
    onLaunchWidgetPackage: ((String) -> Unit)? = null,
    showEmptyDropSlot: Boolean = false,
    emptyTitle: String = "Space for Widgets & Shortcuts",
    emptySubtitle: String = "Pin smart in-app widgets, Android widgets, or shortcuts in ${controller.sectionLabel}"
) {
    val context = LocalContext.current
    var renamingWidget by remember { mutableStateOf<PlacedWidgetEntity?>(null) }
    val widgetsToRender = widgetsOverride ?: controller.placedWidgets

    if (widgetsToRender.isNotEmpty() || showEmptyDropSlot || controller.isEditMode) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val rows = remember(widgetsToRender) {
                UniversalCardLayoutEngine.buildWidgetRows(widgetsToRender)
            }
            rows.forEach { rowWidgets ->
                if (rowWidgets.size == 1 && rowWidgets.first().widthSpan >= 2) {
                    val w = rowWidgets.first()
                    PlacedWidgetCard(
                        widget = w,
                        isEditMode = controller.isEditMode,
                        onEnterEditMode = { controller.onSetEditMode(true) },
                        onMoveUp = { controller.onMoveWidget(w, -1) },
                        onMoveDown = { controller.onMoveWidget(w, 1) },
                        onToggleWidth = { controller.onToggleWidgetWidth(w) },
                        onCycleHeight = { controller.onCycleWidgetHeight(w) },
                        onResizeHeightDp = { h -> controller.onResizeWidgetHeightDp(w, h) },
                        onRename = { renamingWidget = w },
                        onRemove = { controller.onRemoveWidget(w) },
                        onLaunchApp = {
                            val workInfo = WorkShortcutCodec.decode(w.providerClass)
                            if (workInfo != null) {
                                val (ok, errMsg) = InstalledAppsRepository.launchProfileApp(
                                    context = context,
                                    packageName = w.providerPackage,
                                    activityClassName = workInfo.second,
                                    userSerialNumber = workInfo.first
                                )
                                if (!ok && !errMsg.isNullOrBlank()) {
                                    Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                onLaunchWidgetPackage?.invoke(w.providerPackage)
                                launchInstalledOrPlayStore(context, w.providerPackage)
                            }
                        },
                        onConfigureWidget = { controller.onConfigureWidget(w) },
                        onTogglePin = { controller.onToggleWidgetPin(w) },
                        onCyclePlacement = if (showPlacementControls) ({ controller.onCycleWidgetPlacement(w) }) else null,
                        placementLabel = if (showPlacementControls) placementZoneLabel(w.placementZone) else null,
                        onUpdateWidget = controller.onUpdateWidget,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowWidgets.forEach { w ->
                            PlacedWidgetCard(
                                widget = w,
                                isEditMode = controller.isEditMode,
                                onEnterEditMode = { controller.onSetEditMode(true) },
                                onMoveUp = { controller.onMoveWidget(w, -1) },
                                onMoveDown = { controller.onMoveWidget(w, 1) },
                                onToggleWidth = { controller.onToggleWidgetWidth(w) },
                                onCycleHeight = { controller.onCycleWidgetHeight(w) },
                                onResizeHeightDp = { h -> controller.onResizeWidgetHeightDp(w, h) },
                                onRename = { renamingWidget = w },
                                onRemove = { controller.onRemoveWidget(w) },
                                onLaunchApp = {
                                    val workInfo = WorkShortcutCodec.decode(w.providerClass)
                                    if (workInfo != null) {
                                        val (ok, errMsg) = InstalledAppsRepository.launchProfileApp(
                                            context = context,
                                            packageName = w.providerPackage,
                                            activityClassName = workInfo.second,
                                            userSerialNumber = workInfo.first
                                        )
                                        if (!ok && !errMsg.isNullOrBlank()) {
                                            Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        onLaunchWidgetPackage?.invoke(w.providerPackage)
                                        launchInstalledOrPlayStore(context, w.providerPackage)
                                    }
                                },
                                onConfigureWidget = { controller.onConfigureWidget(w) },
                                onTogglePin = { controller.onToggleWidgetPin(w) },
                                onCyclePlacement = if (showPlacementControls) ({ controller.onCycleWidgetPlacement(w) }) else null,
                                placementLabel = if (showPlacementControls) placementZoneLabel(w.placementZone) else null,
                                onUpdateWidget = controller.onUpdateWidget,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowWidgets.size == 1) {
                            Box(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (showEmptyDropSlot || (widgetsToRender.isEmpty() && controller.isEditMode)) {
                EmptyWidgetDropSlotCard(
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                    onAddClick = controller.onOpenPicker
                )
            }
        }
    }

    if (renderModals && controller.showPicker) {
        WidgetPickerSheet(
            sectionLabel = controller.sectionLabel,
            prioritizeMusicApps = prioritizeMusicApps,
            showPlacementSelector = showPlacementControls,
            selectedPlacementZone = controller.selectedPlacementZone,
            onSelectPlacementZone = controller.onSelectPlacementZone,
            onOpenMusicPlaybackIntegration = onOpenMusicPlaybackIntegration,
            onAddBuiltinWidget = controller.onAddBuiltinWidget,
            onAddWidgetProvider = controller.onAddWidgetProvider,
            onAddAppShortcut = controller.onAddAppShortcut,
            onDismiss = controller.onDismissPicker
        )
    }

    if (renderModals && controller.showHiddenDialog) {
        HiddenCardsRestoreDialog(
            hiddenItems = controller.cardItems.filter { !it.visible || it.removed },
            onRestore = { id ->
                controller.onRestoreCard(id)
                if (controller.cardItems.count { (!it.visible || it.removed) && it.id != id } == 0) {
                    controller.onDismissHiddenDialog()
                }
            },
            onDismiss = controller.onDismissHiddenDialog
        )
    }

    val targetRename = renamingWidget
    if (targetRename != null) {
        var text by remember(targetRename.id) {
            mutableStateOf(targetRename.customTitle.ifBlank { targetRename.label })
        }
        AlertDialog(
            onDismissRequest = { renamingWidget = null },
            title = { Text("Rename Widget / Shortcut") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    controller.onRenameWidget(targetRename, text)
                    renamingWidget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingWidget = null }) { Text("Cancel") }
            }
        )
    }
}
