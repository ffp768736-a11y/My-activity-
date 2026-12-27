package com.example.features.diary

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.widgets.SectionCustomizeToolbar
import com.example.core.widgets.UniversalCardLayoutEngine
import com.example.core.widgets.UniversalCardLayoutItem
import com.example.core.widgets.UniversalEditableCardHost
import com.example.core.widgets.UniversalSectionWidgetsBlock
import com.example.core.widgets.rememberUniversalSectionController
import com.example.features.finance.FinanceScreen
import com.example.features.finance.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.Locale

private val DIARY_MOODS = listOf("Energized", "Focused", "Grateful", "Calm", "Reflective", "Stressed", "Tired")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiaryScreen(
    viewModel: DiaryViewModel,
    financeViewModel: FinanceViewModel? = null,
    openFinanceRequest: Boolean = false,
    onConsumeOpenFinance: () -> Unit = {},
    quickFinanceAction: String? = null,
    onConsumeQuickFinanceAction: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val feedback = LocalFeedbackManager.current
    var showFinanceMode by remember { mutableStateOf(false) }

    LaunchedEffect(openFinanceRequest, quickFinanceAction) {
        if (openFinanceRequest || quickFinanceAction != null) {
            showFinanceMode = true
            viewModel.setShowDreamGoalsSection(false)
            if (openFinanceRequest) onConsumeOpenFinance()
        }
    }

    if (uiState.isFullScreenWriting && !showFinanceMode) {
        FullScreenDiaryWriter(
            uiState = uiState,
            viewModel = viewModel,
            onClose = { viewModel.setFullScreenWriting(false) }
        )
        return
    }

    val showDreamGoals = !showFinanceMode && uiState.dreamGoalsFilter.showDreamGoalsSection

    val headerSwitcher: @Composable () -> Unit = {
        DiaryModeSwitcher(
            showFinance = showFinanceMode,
            showDreamGoals = showDreamGoals,
            dreamGoalsCount = uiState.dreamGoals.size,
            onOpenFinance = {
                feedback.selection()
                if (showFinanceMode) {
                    showFinanceMode = false
                    viewModel.setShowDreamGoalsSection(false)
                } else {
                    showFinanceMode = true
                    viewModel.setShowDreamGoalsSection(false)
                }
            },
            onOpenDreamGoals = {
                feedback.selection()
                showFinanceMode = false
                viewModel.setShowDreamGoalsSection(!showDreamGoals)
            },
            onBackToJournal = {
                feedback.selection()
                showFinanceMode = false
                viewModel.setShowDreamGoalsSection(false)
            }
        )
    }

    if (showFinanceMode && financeViewModel != null) {
        BackHandler {
            showFinanceMode = false
            viewModel.setShowDreamGoalsSection(false)
        }
        FinanceScreen(
            viewModel = financeViewModel,
            quickTriggerAction = quickFinanceAction,
            onConsumeQuickAction = onConsumeQuickFinanceAction,
            headerContent = headerSwitcher
        )
        return
    }

    if (showDreamGoals) {
        BackHandler { viewModel.setShowDreamGoalsSection(false) }
        DreamGoalsSection(
            uiState = uiState,
            viewModel = viewModel,
            headerContent = headerSwitcher
        )
        return
    }

    val defaultCards = remember {
        listOf(
            UniversalCardLayoutItem("diary_calendar", "Date & Calendar Strip", widthSpan = 2),
            UniversalCardLayoutItem("diary_ai_thought", "AI Daily Reflection", widthSpan = 2),
            UniversalCardLayoutItem("diary_editor", "Daily Journal Editor", widthSpan = 2),
            UniversalCardLayoutItem("diary_archive", "Past Entries & Search", widthSpan = 2)
        )
    }
    val sectionController = rememberUniversalSectionController(
        userId = uiState.userId,
        sectionId = "diary",
        sectionLabel = "Diary",
        defaultCards = defaultCards
    )

    val entryDatesSet = remember(uiState.entries) { uiState.entries.map { it.dateKey }.toSet() }
    val calendarDates = remember(uiState.selectedDateKey) { buildRecentDateKeys(uiState.selectedDateKey, 10) }

    val filteredEntries = remember(uiState.entries, uiState.searchQuery, uiState.moodFilter) {
        uiState.entries.filter { entry ->
            val moodOk = uiState.moodFilter == "ALL" || entry.mood.equals(uiState.moodFilter, ignoreCase = true)
            val q = uiState.searchQuery.trim()
            val queryOk = q.isEmpty() ||
                entry.title.contains(q, ignoreCase = true) ||
                entry.thoughts.contains(q, ignoreCase = true) ||
                entry.content.contains(q, ignoreCase = true) ||
                entry.achievements.contains(q, ignoreCase = true) ||
                entry.moments.contains(q, ignoreCase = true) ||
                entry.dateKey.contains(q, ignoreCase = true)
            moodOk && queryOk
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
            item { headerSwitcher() }

            item {
                SectionCustomizeToolbar(
                    sectionId = "diary",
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
                                    "diary_calendar" -> {
                                        LiquidGlassCard(modifier = minHeightMod) {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { viewModel.selectDate(todayDateKey()) },
                                                        shape = CircleShape,
                                                        modifier = Modifier.testTag("diary_today_btn")
                                                    ) {
                                                        Icon(Icons.Rounded.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Today")
                                                    }
                                                }
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    items(calendarDates, key = { it }) { dateKey ->
                                                        val selected = dateKey == uiState.selectedDateKey
                                                        val hasEntry = entryDatesSet.contains(dateKey)
                                                        val dayShort = remember(dateKey) {
                                                            runCatching {
                                                                val d = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateKey)!!
                                                                SimpleDateFormat("EEE\ndd MMM", Locale.getDefault()).format(d)
                                                            }.getOrDefault(dateKey)
                                                        }
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(14.dp))
                                                                .background(
                                                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                                                )
                                                                .border(
                                                                    1.dp,
                                                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                                    RoundedCornerShape(14.dp)
                                                                )
                                                                .clickable {
                                                                    feedback.selection()
                                                                    viewModel.selectDate(dateKey)
                                                                }
                                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                        ) {
                                                            Text(
                                                                text = dayShort,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                            )
                                                            if (hasEntry) {
                                                                Spacer(modifier = Modifier.height(3.dp))
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(6.dp)
                                                                        .clip(CircleShape)
                                                                        .background(MaterialTheme.colorScheme.tertiary)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    "diary_ai_thought" -> {
                                        LiquidGlassCard(modifier = minHeightMod) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                    }
                                                    Button(
                                                        onClick = { viewModel.generateDailyAiThought() },
                                                        enabled = !uiState.isGeneratingThought,
                                                        shape = CircleShape,
                                                        modifier = Modifier.testTag("diary_generate_thought_btn")
                                                    ) {
                                                        if (uiState.isGeneratingThought) {
                                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                        } else {
                                                            Text(if (uiState.draft.aiThought.isBlank()) "New AI Thought" else "Refresh")
                                                        }
                                                    }
                                                }
                                                if (!uiState.aiThoughtError.isNullOrBlank()) {
                                                    Text(
                                                        text = uiState.aiThoughtError ?: "",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                } else if (uiState.draft.aiThought.isNotBlank()) {
                                                    Text(
                                                        text = uiState.draft.aiThought,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                } else {
                                                    Text(
                                                        text = "Tap New AI Thought to generate a fresh, non-repeating reflection tailored to your day.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    "diary_editor" -> {
                                        DiaryEditorCard(
                                            title = title,
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            modifier = minHeightMod
                                        )
                                    }

                                    "diary_archive" -> {
                                        LiquidGlassCard(modifier = minHeightMod) {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text(
                                                    text = "$title (${filteredEntries.size})",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                OutlinedTextField(
                                                    value = uiState.searchQuery,
                                                    onValueChange = { viewModel.setSearchQuery(it) },
                                                    placeholder = { Text("Search thoughts, moments, achievements, dates...") },
                                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("diary_search_input")
                                                )
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    item {
                                                        LiquidGlassPill(
                                                            label = "ALL",
                                                            selected = uiState.moodFilter == "ALL",
                                                            onClick = { viewModel.setMoodFilter("ALL") }
                                                        )
                                                    }
                                                    items(DIARY_MOODS) { mood ->
                                                        LiquidGlassPill(
                                                            label = mood,
                                                            selected = uiState.moodFilter == mood,
                                                            onClick = { viewModel.setMoodFilter(mood) }
                                                        )
                                                    }
                                                }
                                                if (filteredEntries.isEmpty()) {
                                                    Text(
                                                        text = "No saved journal entries match your filter yet. Start writing above — auto-save records entries by date automatically.",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                } else {
                                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        filteredEntries.forEach { entry ->
                                                            val linkedIds = remember(entry.linkedActivitiesJson) {
                                                                decodeLinkedActivities(entry.linkedActivitiesJson)
                                                            }
                                                            val linkedLabels = uiState.categories
                                                                .filter { linkedIds.contains(it.id) }
                                                                .joinToString(", ") { it.name }
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clip(RoundedCornerShape(14.dp))
                                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                                                    .clickable { viewModel.selectDate(entry.dateKey) }
                                                                    .padding(12.dp)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    verticalAlignment = Alignment.Top,
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                                ) {
                                                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                                        Text(
                                                                            text = "${entry.dateKey} • ${entry.mood}",
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            color = MaterialTheme.colorScheme.primary
                                                                        )
                                                                        Text(
                                                                            text = entry.title,
                                                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                                            maxLines = 1,
                                                                            overflow = TextOverflow.Ellipsis
                                                                        )
                                                                        val preview = (entry.thoughts.ifBlank { entry.content }).trim()
                                                                        if (preview.isNotBlank()) {
                                                                            Text(
                                                                                text = preview,
                                                                                style = MaterialTheme.typography.bodySmall,
                                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                                maxLines = 2,
                                                                                overflow = TextOverflow.Ellipsis
                                                                            )
                                                                        }
                                                                        if (linkedLabels.isNotBlank()) {
                                                                            Text(
                                                                                text = "Linked: $linkedLabels",
                                                                                style = MaterialTheme.typography.labelSmall,
                                                                                color = MaterialTheme.colorScheme.tertiary
                                                                            )
                                                                        }
                                                                    }
                                                                    IconButton(
                                                                        onClick = { viewModel.deleteEntry(entry) },
                                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                                    ) {
                                                                        Icon(
                                                                            Icons.Rounded.DeleteOutline,
                                                                            contentDescription = "Delete entry",
                                                                            tint = MaterialTheme.colorScheme.error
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
                    }
                }
            }

            item {
                UniversalSectionWidgetsBlock(
                    controller = sectionController,
                    showEmptyDropSlot = false,
                    emptyTitle = "Space for Diary Widgets & Shortcuts",
                    emptySubtitle = "Pin quick note apps, calendar widgets, or shortcuts right beside your journal"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiaryEditorCard(
    title: String,
    uiState: DiaryUiState,
    viewModel: DiaryViewModel,
    modifier: Modifier = Modifier
) {
    val minBodyDp = when (uiState.editorHeightLevel) {
        0 -> 100.dp
        2 -> 240.dp
        else -> 150.dp
    }
    val draft = uiState.draft

    LiquidGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "$title • ${uiState.selectedDateKey}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                        Text(uiState.saveStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
                Row {
                    IconButton(onClick = { viewModel.cycleEditorHeight() }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Rounded.Height, contentDescription = "Resize diary panel height")
                    }
                    IconButton(
                        onClick = { viewModel.setFullScreenWriting(true) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("diary_fullscreen_btn")
                    ) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = "Full-screen writing mode")
                    }
                }
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { v -> viewModel.updateDraft { it.copy(title = v) } },
                label = { Text("Entry Title") },
                placeholder = { Text("Headline for ${draft.dateKey}") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_title_input")
            )

            Text("Mood & State", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DIARY_MOODS) { mood ->
                    LiquidGlassPill(
                        label = mood,
                        selected = draft.mood == mood,
                        onClick = { viewModel.updateDraft { it.copy(mood = mood) } }
                    )
                }
            }

            OutlinedTextField(
                value = draft.thoughts,
                onValueChange = { v -> viewModel.updateDraft { it.copy(thoughts = v) } },
                label = { Text("Daily Thoughts & Personal Notes") },
                placeholder = { Text("Write freely... auto-saves while you type.") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minBodyDp)
                    .testTag("diary_thoughts_input")
            )

            OutlinedTextField(
                value = draft.content,
                onValueChange = { v -> viewModel.updateDraft { it.copy(content = v) } },
                label = { Text("Deep Reflection / Detailed Log") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft.achievements,
                    onValueChange = { v -> viewModel.updateDraft { it.copy(achievements = v) } },
                    label = { Text("Achievements") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.moments,
                    onValueChange = { v -> viewModel.updateDraft { it.copy(moments = v) } },
                    label = { Text("Important Moments") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Link Activities to Today's Entry", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.categories.forEach { cat ->
                    LiquidGlassPill(
                        label = cat.name,
                        selected = draft.linkedActivityIds.contains(cat.id),
                        onClick = { viewModel.toggleLinkedActivity(cat.id) }
                    )
                }
            }

            Button(
                onClick = { viewModel.saveNow() },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_save_now_btn")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Entry")
            }
        }
    }
}

@Composable
private fun FullScreenDiaryWriter(
    uiState: DiaryUiState,
    viewModel: DiaryViewModel,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val draft = uiState.draft
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit full-screen diary")
                    }
                    Column {
                        Text("Focus Journal • ${draft.dateKey}", style = MaterialTheme.typography.titleLarge)
                        Text(uiState.saveStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
                Button(onClick = {
                    viewModel.saveNow()
                    onClose()
                }, shape = CircleShape) {
                    Text("Done")
                }
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { v -> viewModel.updateDraft { it.copy(title = v) } },
                label = { Text("Entry Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = draft.thoughts,
                onValueChange = { v -> viewModel.updateDraft { it.copy(thoughts = v) } },
                label = { Text("Daily Thoughts") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp)
            )
            OutlinedTextField(
                value = draft.content,
                onValueChange = { v -> viewModel.updateDraft { it.copy(content = v) } },
                label = { Text("Notes & Reflections") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp)
            )
            OutlinedTextField(
                value = draft.achievements,
                onValueChange = { v -> viewModel.updateDraft { it.copy(achievements = v) } },
                label = { Text("Today's Achievements") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = draft.moments,
                onValueChange = { v -> viewModel.updateDraft { it.copy(moments = v) } },
                label = { Text("Important Moments") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DiaryModeSwitcher(
    showFinance: Boolean,
    showDreamGoals: Boolean,
    dreamGoalsCount: Int,
    onOpenFinance: () -> Unit,
    onOpenDreamGoals: () -> Unit,
    onBackToJournal: () -> Unit
) {
    LiquidGlassCard(contentPadding = 8.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showFinance || showDreamGoals) {
                IconButton(
                    onClick = onBackToJournal,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("diary_back_to_journal_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Diary Journal",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            LiquidGlassPill(
                label = "Finance",
                selected = showFinance,
                onClick = onOpenFinance,
                icon = Icons.Rounded.AccountBalanceWallet,
                modifier = Modifier
                    .weight(1f)
                    .testTag("diary_tab_finance")
            )
            LiquidGlassPill(
                label = if (dreamGoalsCount > 0) "Dream Goals ($dreamGoalsCount)" else "Dream Goals",
                selected = showDreamGoals,
                onClick = onOpenDreamGoals,
                icon = Icons.Rounded.AutoAwesome,
                modifier = Modifier
                    .weight(1f)
                    .testTag("diary_tab_dream_goals")
            )
        }
    }
}
