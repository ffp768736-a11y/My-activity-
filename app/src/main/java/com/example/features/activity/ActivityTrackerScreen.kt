package com.example.features.activity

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import com.example.core.widgets.SectionCustomizeToolbar
import com.example.core.widgets.UniversalCardLayoutEngine
import com.example.core.widgets.UniversalCardLayoutItem
import com.example.core.widgets.UniversalEditableCardHost
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.core.widgets.rememberUniversalSectionController
import com.example.features.diary.buildRecentDateKeys
import com.example.features.diary.todayDateKey
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityTrackerScreen(
    viewModel: ActivityViewModel,
    quickFocusCategoryType: String? = null,
    onConsumeQuickFocus: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var todayKey by remember { mutableStateOf(todayDateKey()) }
    LaunchedEffect(Unit) {
        while (true) {
            todayKey = todayDateKey()
            delay(30_000L)
        }
    }

    if (quickFocusCategoryType != null) {
        LaunchedEffect(quickFocusCategoryType) {
            viewModel.focusCategoryByType(quickFocusCategoryType)
            onConsumeQuickFocus()
        }
    }

    val defaultCards = remember {
        listOf(
            UniversalCardLayoutItem("act_summary", "Activity Pills & Daily Progress", widthSpan = 2),
            UniversalCardLayoutItem("act_pillars", "Activity Accountability Cards", widthSpan = 2)
        )
    }
    val sectionController = rememberUniversalSectionController(
        userId = uiState.userId,
        sectionId = "activity",
        sectionLabel = "Activity",
        defaultCards = defaultCards
    )

    var showAddCategoryDialog by remember { mutableStateOf(false) }

    val dates = remember(uiState.selectedDateKey) { buildRecentDateKeys(uiState.selectedDateKey, 6) }
    val selectedDateCheckIns = remember(uiState.allCheckIns, uiState.selectedDateKey) {
        uiState.allCheckIns.filter { it.dateKey == uiState.selectedDateKey }.associateBy { it.activityId }
    }
    val completedCount = remember(selectedDateCheckIns) {
        selectedDateCheckIns.values.count { it.status == "COMPLETED" }
    }
    val totalWorkEarnings = remember(uiState.allCheckIns) {
        uiState.allCheckIns.sumOf { it.earnings ?: 0.0 }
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
                    sectionId = "activity",
                    isEditMode = sectionController.isEditMode,
                    hiddenCount = sectionController.cardItems.count { !it.visible || it.removed },
                    onToggleEditMode = { sectionController.onSetEditMode(!sectionController.isEditMode) },
                    onAddWidgetOrShortcut = sectionController.onOpenPicker,
                    onShowHiddenSheet = sectionController.onOpenHiddenDialog,
                    onResetLayout = sectionController.onResetCardLayout,
                    onCancelEditMode = sectionController.onCancelEditMode
                )
            }

            if (!uiState.syncNotice.isNullOrBlank()) {
                item {
                    LiquidGlassCard(contentPadding = 12.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = uiState.syncNotice ?: "",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearSyncNotice() }) {
                                Text("OK")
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
                                    "act_summary" -> {
                                        LiquidGlassCard(modifier = minHeightMod) {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            title,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        val selectedChip = ActivityCalendarEngine.formatRelativeDateChip(
                                                            uiState.selectedDateKey, todayKey
                                                        )
                                                        Text(
                                                            text = "$completedCount/${uiState.categories.size} completed ($selectedChip) • Work ₹${totalWorkEarnings.toInt()}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Button(
                                                        onClick = { showAddCategoryDialog = true },
                                                        shape = CircleShape,
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("activity_add_category_btn")
                                                    ) {
                                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Pillar")
                                                    }
                                                }

                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    uiState.categories.forEach { cat ->
                                                        val accent = parseHexColor(cat.colorHex, MaterialTheme.colorScheme.primary)
                                                        val checkIn = selectedDateCheckIns[cat.id]
                                                        val isDone = checkIn?.status == "COMPLETED"
                                                        LiquidGlassPill(
                                                            label = cat.name,
                                                            selected = isDone || uiState.openCalendarCategoryId == cat.id,
                                                            accentColor = accent,
                                                            icon = activityCategoryIcon(cat.categoryType),
                                                            onClick = {
                                                                viewModel.openCalendarForCategory(cat.id, uiState.selectedDateKey)
                                                            },
                                                            modifier = Modifier.testTag("activity_pill_${cat.categoryType}_${cat.id}")
                                                        )
                                                    }
                                                }

                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    if (uiState.selectedDateKey != todayKey) {
                                                        item(key = "jump_today") {
                                                            LiquidGlassPill(
                                                                label = "Today",
                                                                selected = false,
                                                                accentColor = NeonCyan,
                                                                icon = Icons.Rounded.Today,
                                                                onClick = { viewModel.selectDate(todayKey) },
                                                                modifier = Modifier.testTag("activity_jump_today")
                                                            )
                                                        }
                                                    }
                                                    items(dates, key = { it }) { d ->
                                                        val dateAccent = when {
                                                            d == todayKey -> NeonCyan
                                                            d > todayKey -> MaterialTheme.colorScheme.onSurfaceVariant
                                                            else -> AuroraMint
                                                        }
                                                        LiquidGlassPill(
                                                            label = ActivityCalendarEngine.formatRelativeDateChip(d, todayKey),
                                                            selected = d == uiState.selectedDateKey,
                                                            accentColor = dateAccent,
                                                            onClick = { viewModel.selectDate(d) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "act_pillars" -> {
                                        Column(modifier = minHeightMod, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            uiState.categories.forEach { cat ->
                                                val accent = parseHexColor(cat.colorHex, MaterialTheme.colorScheme.primary)
                                                val checkIn = selectedDateCheckIns[cat.id]
                                                val catCheckIns = remember(uiState.allCheckIns, cat.id) {
                                                    uiState.allCheckIns.filter { it.activityId == cat.id }
                                                }
                                                val ym = remember(uiState.selectedDateKey) {
                                                    ActivityCalendarEngine.parseYearMonth(uiState.selectedDateKey)
                                                }
                                                val catStats = remember(catCheckIns, ym, todayKey) {
                                                    ActivityCalendarEngine.computeStats(
                                                        allCheckInsForActivity = catCheckIns,
                                                        selectedYear = ym.first,
                                                        selectedMonthZeroBased = ym.second,
                                                        todayKey = todayKey
                                                    )
                                                }
                                                val icon = activityCategoryIcon(cat.categoryType)

                                                LiquidGlassCard(
                                                    onClick = {
                                                        viewModel.openCalendarForCategory(cat.id, uiState.selectedDateKey)
                                                    },
                                                    highlightColor = accent,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("activity_pillar_card_${cat.id}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Icon(icon, contentDescription = cat.name, tint = accent)
                                                            Column {
                                                                Text(
                                                                    cat.name,
                                                                    style = MaterialTheme.typography.titleMedium,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                val dateLabel = ActivityCalendarEngine.formatDayMonthLabel(uiState.selectedDateKey)
                                                                val statusText = when {
                                                                    checkIn == null -> {
                                                                        val fallbackState = ActivityCalendarEngine.resolveDayState(
                                                                            uiState.selectedDateKey, todayKey, null
                                                                        )
                                                                        "$dateLabel: ${fallbackState.label} • Streak ${catStats.currentStreak}d • ${catStats.monthlyCompletionPercent}% mo"
                                                                    }
                                                                    else -> "$dateLabel: ${ActivityCalendarEngine.summarizeCheckInForDisplay(cat, checkIn)} • Streak ${catStats.currentStreak}d"
                                                                }
                                                                Text(
                                                                    statusText,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                        OutlinedButton(
                                                            onClick = {
                                                                val nextStatus = if (checkIn?.status == "COMPLETED") "PENDING" else "COMPLETED"
                                                                viewModel.saveCheckIn(
                                                                    category = cat,
                                                                    dateKey = uiState.selectedDateKey,
                                                                    status = nextStatus,
                                                                    hours = checkIn?.hours,
                                                                    earnings = checkIn?.earnings,
                                                                    notes = checkIn?.notes
                                                                )
                                                            },
                                                            shape = CircleShape,
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .testTag("log_checkin_btn_${cat.categoryType}")
                                                        ) {
                                                            Icon(
                                                                if (checkIn?.status == "COMPLETED") Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                                contentDescription = "Quick complete ${cat.name}",
                                                                tint = accent,
                                                                modifier = Modifier.size(18.dp)
                                                            )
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

            item {
                UniversalSectionWidgetsBlock(
                    controller = sectionController,
                    showEmptyDropSlot = false,
                    emptyTitle = "Add Activity Widget or Shortcut",
                    emptySubtitle = "Pin habit, fitness, or timer Android widgets right here"
                )
            }
        }
    }

    if (showAddCategoryDialog) {
        var name by remember { mutableStateOf("") }
        var color by remember { mutableStateOf("#22D3EE") }
        var customFieldsText by remember { mutableStateOf("Focus Area, Target, Outcome") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("New Activity Pillar") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Activity Name (e.g. Reading, Meditation)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customFieldsText,
                        onValueChange = { customFieldsText = it },
                        label = { Text("Custom Check-In Fields (comma separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = color,
                        onValueChange = { color = it },
                        label = { Text("Accent Color HEX") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val fields = customFieldsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        viewModel.addCustomCategory(name, color, fields)
                        showAddCategoryDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}
