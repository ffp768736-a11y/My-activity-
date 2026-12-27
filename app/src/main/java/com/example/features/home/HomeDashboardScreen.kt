package com.example.features.home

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.designsystem.AdaptiveExpandableCard
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalAdaptiveCardConfig
import com.example.core.designsystem.parseHexColor
import com.example.core.navigation.MainSection
import com.example.core.widgets.SectionCustomizeToolbar
import com.example.core.widgets.UniversalCardLayoutEngine
import com.example.core.widgets.UniversalCardLayoutItem
import com.example.core.widgets.UniversalEditableCardHost
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.core.widgets.rememberUniversalSectionController
import com.example.features.activity.activityCategoryIcon
import com.example.features.aihub.computeGreetingForHour
import com.example.features.diary.todayDateKey
import com.example.features.shell.OsShellUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    uiState: OsShellUiState,
    onSelectSection: (MainSection) -> Unit,
    onOpenFinance: () -> Unit,
    onOpenActivityCalendar: (String) -> Unit,
    onOpenAppearanceStudio: () -> Unit,
    onSyncLayout: () -> Unit,
    onSelectClockStyle: (String) -> Unit
) {
    val context = LocalContext.current
    val db = remember(context) { PersonalOsDatabase.getInstance(context) }
    val adaptive = LocalAdaptiveCardConfig.current

    val todayKey = remember { todayDateKey() }
    val todayCheckIns by remember(uiState.userId, todayKey) {
        db.activityCheckInDao().observeForDate(uiState.userId, todayKey)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val transactions by remember(uiState.userId) {
        db.financeTransactionDao().observeAll(uiState.userId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val diaryEntries by remember(uiState.userId) {
        db.diaryEntryDao().observeAll(uiState.userId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date(nowMillis))
    }
    val greeting = remember { computeGreetingForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    val defaultCards = remember {
        listOf(
            UniversalCardLayoutItem("home_clock", "Clock & Greeting", widthSpan = 2),
            UniversalCardLayoutItem("home_pulse", "Today's Personal Life OS Summary", widthSpan = 2),
            UniversalCardLayoutItem("home_quick_nav", "Quick Modules & Appearance", widthSpan = 2),
            UniversalCardLayoutItem("home_sync", "Storage & Cloud Sync", widthSpan = 2)
        )
    }
    val sectionController = rememberUniversalSectionController(
        userId = uiState.userId,
        sectionId = "home",
        sectionLabel = "Home",
        defaultCards = defaultCards
    )

    val completedToday = remember(todayCheckIns) { todayCheckIns.count { it.status == "COMPLETED" } }
    val balance = remember(transactions) {
        transactions.filter { it.type == "INCOME" }.sumOf { it.amount } -
            transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    }
    val todayDiary = remember(diaryEntries, todayKey) { diaryEntries.firstOrNull { it.dateKey == todayKey } }

    val rows = remember(sectionController.cardItems) {
        UniversalCardLayoutEngine.buildRows(sectionController.cardItems)
    }

    var quickModulesExpanded by remember { mutableStateOf(true) }
    var syncCardExpanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = adaptive.horizontalScreenPadding, end = adaptive.horizontalScreenPadding, top = 4.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(adaptive.sectionGap)
        ) {
            if (uiState.preferences.banners.enabled && !uiState.lastContextualMessage.isNullOrBlank()) {
                item {
                    LiquidGlassCard(contentPadding = 10.dp, cornerRadius = 16.dp) {
                        Text(
                            text = uiState.lastContextualMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                SectionCustomizeToolbar(
                    sectionId = "home",
                    isEditMode = sectionController.isEditMode,
                    hiddenCount = sectionController.cardItems.count { !it.visible || it.removed },
                    onToggleEditMode = { sectionController.onSetEditMode(!sectionController.isEditMode) },
                    onAddWidgetOrShortcut = sectionController.onOpenPicker,
                    onShowHiddenSheet = sectionController.onOpenHiddenDialog,
                    onResetLayout = sectionController.onResetCardLayout,
                    onCancelEditMode = sectionController.onCancelEditMode
                )
            }

            items(rows, key = { r -> r.joinToString("_") { it.id } }) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(adaptive.sectionGap)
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
                                    "home_clock" -> {
                                        LiquidGlassCard(
                                            cornerRadius = (22f * adaptive.cornerRadiusScale).dp,
                                            modifier = minHeightMod
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "${greeting.emoji} ${greeting.greeting}",
                                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = dateText,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    OutlinedButton(
                                                        onClick = onOpenAppearanceStudio,
                                                        shape = CircleShape,
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        modifier = Modifier.testTag("home_open_appearance_btn")
                                                    ) {
                                                        Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Theme", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.Bottom
                                                ) {
                                                    Text(
                                                        text = timeText,
                                                        style = MaterialTheme.typography.displayMedium.copy(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontSize = when {
                                                                uiState.preferences.clock.style == "LARGE" -> 40.sp
                                                                adaptive.isCompactWidth -> 30.sp
                                                                else -> 34.sp
                                                            }
                                                        ),
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = uiState.preferences.clock.style,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(bottom = 6.dp)
                                                    )
                                                }
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    listOf("GLASS", "NEON", "LARGE", "MINIMAL").forEach { style ->
                                                        LiquidGlassPill(
                                                            label = style,
                                                            selected = uiState.preferences.clock.style == style,
                                                            onClick = { onSelectClockStyle(style) }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "home_pulse" -> {
                                        LiquidGlassCard(
                                            cornerRadius = (22f * adaptive.cornerRadiusScale).dp,
                                            modifier = minHeightMod
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    HomeMetricTile(
                                                        label = "Activities",
                                                        value = "$completedToday/${uiState.categories.size}",
                                                        color = Color(0xFF34D399),
                                                        onClick = { onSelectSection(MainSection.ACTIVITY) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    HomeMetricTile(
                                                        label = "Balance",
                                                        value = "₹${balance.toInt()}",
                                                        color = Color(0xFF22D3EE),
                                                        onClick = onOpenFinance,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    HomeMetricTile(
                                                        label = "Diary",
                                                        value = todayDiary?.mood ?: "Write",
                                                        color = Color(0xFFFB7185),
                                                        onClick = { onSelectSection(MainSection.DIARY) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                if (uiState.categories.isNotEmpty()) {
                                                    val todayMap = remember(todayCheckIns) {
                                                        todayCheckIns.associateBy { it.activityId }
                                                    }
                                                    FlowRow(
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        uiState.categories.forEach { cat ->
                                                            val doneToday = todayMap[cat.id]?.status == "COMPLETED"
                                                            LiquidGlassPill(
                                                                label = cat.name,
                                                                selected = doneToday,
                                                                accentColor = parseHexColor(
                                                                    cat.colorHex,
                                                                    MaterialTheme.colorScheme.primary
                                                                ),
                                                                icon = activityCategoryIcon(cat.categoryType),
                                                                onClick = { onOpenActivityCalendar(cat.id) },
                                                                modifier = Modifier.testTag("home_activity_pill_${cat.categoryType}")
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "home_quick_nav" -> {
                                        AdaptiveExpandableCard(
                                            title = title,
                                            subtitle = "Navigate sections & pin Work/Personal apps",
                                            expanded = quickModulesExpanded,
                                            onToggleExpanded = { quickModulesExpanded = !quickModulesExpanded },
                                            icon = Icons.Rounded.Widgets,
                                            modifier = minHeightMod
                                        ) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                MainSection.entries.filter { it != MainSection.HOME }.forEach { section ->
                                                    LiquidGlassPill(
                                                        label = section.label,
                                                        selected = false,
                                                        onClick = { onSelectSection(section) },
                                                        icon = section.selectedIcon,
                                                        modifier = Modifier.testTag("home_pillar_${section.key}")
                                                    )
                                                }
                                                LiquidGlassPill(
                                                    label = "Appearance",
                                                    selected = false,
                                                    onClick = onOpenAppearanceStudio,
                                                    icon = Icons.Rounded.AutoAwesome
                                                )
                                                LiquidGlassPill(
                                                    label = "Pin App / Work",
                                                    selected = false,
                                                    onClick = sectionController.onOpenPicker,
                                                    icon = Icons.Rounded.Widgets,
                                                    modifier = Modifier.testTag("home_pin_work_app_pill")
                                                )
                                            }
                                        }
                                    }

                                    "home_sync" -> {
                                        AdaptiveExpandableCard(
                                            title = title,
                                            subtitle = uiState.syncStatusMessage,
                                            expanded = syncCardExpanded,
                                            onToggleExpanded = { syncCardExpanded = !syncCardExpanded },
                                            icon = Icons.Rounded.CloudDone,
                                            modifier = minHeightMod
                                        ) {
                                            if (!uiState.cloudError.isNullOrBlank()) {
                                                Text(
                                                    uiState.cloudError,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            Button(
                                                onClick = onSyncLayout,
                                                shape = CircleShape,
                                                modifier = Modifier.testTag("sync_layout_button")
                                            ) {
                                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Sync Home Layout")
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
                    emptyTitle = "Home Widgets, Personal & Work Apps",
                    emptySubtitle = "Pin live Android widgets, Personal apps, or Work Profile shortcuts directly onto the Home Dashboard"
                )
            }
        }
    }
}

@Composable
private fun HomeMetricTile(
    label: String,
    value: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        onClick = onClick,
        highlightColor = color,
        cornerRadius = 16.dp,
        contentPadding = 10.dp,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
