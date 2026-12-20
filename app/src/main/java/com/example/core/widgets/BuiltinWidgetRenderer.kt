package com.example.core.widgets

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.data.local.db.ActivityCheckInEntity
import com.example.core.data.local.db.FinanceTransactionEntity
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.data.local.db.PlacedWidgetEntity
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.LocalLiquidGlassConfig
import com.example.core.designsystem.parseHexColor
import com.example.core.feedback.LocalFeedbackManager
import com.example.features.diary.todayDateKey
import com.example.features.music.playback.MusicLiveWidgetBridge
import com.example.features.visualizer.model.VisualizerSettings
import com.example.features.visualizer.ui.NeonCyberpunkVisualizerCanvas
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun BuiltinWidgetContent(
    widget: PlacedWidgetEntity,
    densityMode: WidgetDensityMode,
    modifier: Modifier = Modifier,
    onVisualizerLongClick: (() -> Unit)? = null
) {
    val kind = BuiltinWidgetKind.fromKey(widget.widgetKind) ?: return
    val context = LocalContext.current
    val db = remember(context) { PersonalOsDatabase.getInstance(context) }

    when (kind) {
        BuiltinWidgetKind.FINANCE_SNAPSHOT -> FinanceSmartWidget(
            userId = widget.userId,
            db = db,
            densityMode = densityMode,
            modifier = modifier
        )
        BuiltinWidgetKind.ACTIVITY_STREAKS -> ActivitySmartWidget(
            userId = widget.userId,
            db = db,
            densityMode = densityMode,
            modifier = modifier
        )
        BuiltinWidgetKind.MUSIC_NOW_PLAYING -> MusicNowPlayingSmartWidget(
            densityMode = densityMode,
            modifier = modifier
        )
        BuiltinWidgetKind.AUDIO_VISUALIZER -> VisualizerSmartWidget(
            densityMode = densityMode,
            targetHeightDp = widget.heightDp,
            onLongClick = onVisualizerLongClick,
            modifier = modifier
        )
        BuiltinWidgetKind.AI_QUICK_PROMPT -> AiQuickLaunchSmartWidget(
            userId = widget.userId,
            db = db,
            densityMode = densityMode,
            modifier = modifier
        )
        BuiltinWidgetKind.FOCUS_TIMER -> FocusTimerSmartWidget(
            densityMode = densityMode,
            modifier = modifier
        )
        BuiltinWidgetKind.DIARY_GOALS -> DiaryGoalsSmartWidget(
            userId = widget.userId,
            db = db,
            densityMode = densityMode,
            modifier = modifier
        )
    }
}

@Composable
private fun FinanceSmartWidget(
    userId: String,
    db: PersonalOsDatabase,
    densityMode: WidgetDensityMode,
    modifier: Modifier = Modifier
) {
    val transactions by remember(userId) {
        db.financeTransactionDao().observeAll(userId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val goals by remember(userId) {
        db.budgetGoalDao().observeAll(userId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val scope = rememberCoroutineScope()
    val feedback = LocalFeedbackManager.current
    var quickLogType by remember { mutableStateOf<String?>(null) }

    val income = remember(transactions) { transactions.filter { it.type == "INCOME" }.sumOf { it.amount } }
    val expense = remember(transactions) { transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount } }
    val savings = remember(transactions) { transactions.filter { it.type == "SAVING" }.sumOf { it.amount } }
    val balance = income - expense

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("builtin_widget_finance"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Net Balance",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "₹${balance.toLong()}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = if (balance >= 0) Color(0xFF22D3EE) else Color(0xFFFB7185),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LiquidGlassPill(
                    label = "+ Exp",
                    selected = false,
                    onClick = { quickLogType = "EXPENSE" },
                    accentColor = Color(0xFFFB7185)
                )
                if (densityMode != WidgetDensityMode.COMPACT) {
                    LiquidGlassPill(
                        label = "+ Inc",
                        selected = false,
                        onClick = { quickLogType = "INCOME" },
                        accentColor = Color(0xFF34D399)
                    )
                }
            }
        }

        if (densityMode != WidgetDensityMode.COMPACT) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmartStatBadge("Income", "₹${income.toLong()}", Color(0xFF34D399), Modifier.weight(1f))
                SmartStatBadge("Expense", "₹${expense.toLong()}", Color(0xFFFB7185), Modifier.weight(1f))
                SmartStatBadge("Saved", "₹${savings.toLong()}", Color(0xFFA78BFA), Modifier.weight(1f))
            }
        } else {
            Text(
                text = "In ₹${income.toLong()} • Out ₹${expense.toLong()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (densityMode == WidgetDensityMode.EXPANDED) {
            goals.firstOrNull()?.let { goal ->
                val ratio = (goal.currentAmount / goal.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(goal.title, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth().clip(CircleShape))
                }
            }
            transactions.take(2).forEach { tx ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${if (tx.type == "INCOME") "+" else "-"}₹${tx.amount.toLong()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (tx.type == "INCOME") Color(0xFF34D399) else Color(0xFFFB7185)
                    )
                }
            }
        }
    }

    val targetType = quickLogType
    if (targetType != null) {
        var title by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { quickLogType = null },
            title = { Text(if (targetType == "INCOME") "Quick Income" else "Quick Expense") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        if (title.isNotBlank() && amt > 0.0) {
                            feedback.confirm()
                            scope.launch {
                                db.financeTransactionDao().upsert(
                                    FinanceTransactionEntity(
                                        id = UUID.randomUUID().toString(),
                                        userId = userId,
                                        type = targetType,
                                        amount = amt,
                                        category = if (targetType == "INCOME") "Salary" else "General",
                                        title = title.trim(),
                                        dateKey = todayDateKey()
                                    )
                                )
                            }
                            quickLogType = null
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { quickLogType = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivitySmartWidget(
    userId: String,
    db: PersonalOsDatabase,
    densityMode: WidgetDensityMode,
    modifier: Modifier = Modifier
) {
    val todayKey = remember { todayDateKey() }
    val categories by remember(userId) {
        db.activityCategoryDao().observeCategories(userId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val todayCheckIns by remember(userId, todayKey) {
        db.activityCheckInDao().observeForDate(userId, todayKey)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val scope = rememberCoroutineScope()
    val feedback = LocalFeedbackManager.current
    val todayMap = remember(todayCheckIns) { todayCheckIns.associateBy { it.activityId } }
    val doneCount = remember(categories, todayMap) {
        categories.count { todayMap[it.id]?.status == "COMPLETED" }
    }
    val total = categories.size.coerceAtLeast(1)
    val ratio = (doneCount.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("builtin_widget_activity"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Today's Streaks",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = "$doneCount/${categories.size} Done",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color(0xFF34D399)
            )
        }

        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )

        val shownCats = when (densityMode) {
            WidgetDensityMode.COMPACT -> categories.take(3)
            WidgetDensityMode.STANDARD -> categories.take(5)
            WidgetDensityMode.EXPANDED -> categories
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            shownCats.forEach { cat ->
                val done = todayMap[cat.id]?.status == "COMPLETED"
                val color = parseHexColor(cat.colorHex, MaterialTheme.colorScheme.primary)
                LiquidGlassPill(
                    label = cat.name,
                    selected = done,
                    accentColor = color,
                    icon = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    onClick = {
                        feedback.selection()
                        scope.launch {
                            val existing = todayMap[cat.id]
                            val nextStatus = if (existing?.status == "COMPLETED") "PENDING" else "COMPLETED"
                            db.activityCheckInDao().upsert(
                                existing?.copy(
                                    status = nextStatus,
                                    updatedAtMillis = System.currentTimeMillis()
                                ) ?: ActivityCheckInEntity(
                                    id = "${userId}_${cat.id}_$todayKey",
                                    userId = userId,
                                    activityId = cat.id,
                                    dateKey = todayKey,
                                    status = nextStatus
                                )
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MusicNowPlayingSmartWidget(
    densityMode: WidgetDensityMode,
    modifier: Modifier = Modifier
) {
    val liveState by MusicLiveWidgetBridge.state.collectAsStateWithLifecycle()
    val accent = LocalLiquidGlassConfig.current.accentColor
    val nowPlaying = liveState.nowPlaying

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("builtin_widget_music"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (densityMode == WidgetDensityMode.COMPACT) 38.dp else 46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    nowPlaying.externalBitmap != null -> Image(
                        bitmap = remember(nowPlaying.externalBitmap) { nowPlaying.externalBitmap.asImageBitmap() },
                        contentDescription = nowPlaying.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    !nowPlaying.artworkUri.isNullOrBlank() -> AsyncImage(
                        model = nowPlaying.artworkUri,
                        contentDescription = nowPlaying.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    else -> Icon(Icons.Rounded.Add, contentDescription = null, tint = accent)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nowPlaying.title.ifBlank { "No Track Active" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (nowPlaying.hasActiveMedia) {
                        "${nowPlaying.sourceLabel} • ${nowPlaying.artist}"
                    } else {
                        "Play Spotify, YouTube Music, or local tracks"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { MusicLiveWidgetBridge.triggerPrev() },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track")
            }
            IconButton(
                onClick = { MusicLiveWidgetBridge.triggerPlayPause() },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
            ) {
                Icon(
                    imageVector = if (nowPlaying.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (nowPlaying.isPlaying) "Pause" else "Play",
                    tint = accent
                )
            }
            IconButton(
                onClick = { MusicLiveWidgetBridge.triggerNext() },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track")
            }
        }

        if (densityMode == WidgetDensityMode.EXPANDED && nowPlaying.durationMs > 0L) {
            val frac = (nowPlaying.positionMs.toFloat() / nowPlaying.durationMs.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { frac },
                modifier = Modifier.fillMaxWidth().clip(CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VisualizerSmartWidget(
    densityMode: WidgetDensityMode,
    targetHeightDp: Int = 160,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val liveState by MusicLiveWidgetBridge.state.collectAsStateWithLifecycle()
    val fallbackHeight = when (densityMode) {
        WidgetDensityMode.COMPACT -> 112
        WidgetDensityMode.STANDARD -> 148
        WidgetDensityMode.EXPANDED -> 200
    }
    val stageHeight = targetHeightDp.coerceIn(100, 440).takeIf { targetHeightDp > 0 } ?: fallbackHeight
    val visSettings = liveState.visualizerSettings ?: VisualizerSettings()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF050816))
            .combinedClickable(
                onClick = { MusicLiveWidgetBridge.triggerOpenFullscreenVisualizer() },
                onLongClick = onLongClick
            )
            .testTag("builtin_widget_visualizer")
    ) {
        NeonCyberpunkVisualizerCanvas(
            spectrum = liveState.spectrum,
            settings = visSettings,
            isMiniMode = false,
            activeStyles = liveState.activeVisualizerStyles.ifEmpty {
                visSettings.resolveActiveStyles(emptyList())
            },
            modifier = Modifier.fillMaxWidth().height(stageHeight.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiQuickLaunchSmartWidget(
    userId: String,
    db: PersonalOsDatabase,
    densityMode: WidgetDensityMode,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val services by remember(userId) {
        db.aiServiceDao().observeAll(userId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val pinned = remember(services, densityMode) {
        services.filter { !it.isHidden }.let { list ->
            val preferred = list.filter { it.isPinned || it.isFavorite }.ifEmpty { list }
            preferred.take(if (densityMode == WidgetDensityMode.COMPACT) 3 else 6)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("builtin_widget_ai"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text("Quick AI Launch", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
            }
            Text("${pinned.size} ready", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pinned.forEach { svc ->
                val accent = parseHexColor(svc.accentHex, MaterialTheme.colorScheme.primary)
                LiquidGlassPill(
                    label = svc.name,
                    selected = svc.isPinned,
                    accentColor = accent,
                    onClick = {
                        launchInstalledOrPlayStore(context, svc.packageName, svc.officialUrl)
                    }
                )
            }
        }
    }
}

@Composable
private fun FocusTimerSmartWidget(
    densityMode: WidgetDensityMode,
    modifier: Modifier = Modifier
) {
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running) {
            delay(1000L)
            elapsedSec += 1L
        }
    }

    val mins = (elapsedSec / 60)
    val secs = elapsedSec % 60
    val formatted = String.format("%02d:%02d", mins, secs)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("builtin_widget_timer"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = formatted,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily
            ),
            color = MaterialTheme.colorScheme.primary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = { running = !running },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                if (densityMode != WidgetDensityMode.COMPACT) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (running) "Pause" else "Start", style = MaterialTheme.typography.labelSmall)
                }
            }
            OutlinedButton(
                onClick = {
                    running = false
                    elapsedSec = 0L
                },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset timer", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun DiaryGoalsSmartWidget(
    userId: String,
    db: PersonalOsDatabase,
    densityMode: WidgetDensityMode,
    modifier: Modifier = Modifier
) {
    val todayKey = remember { todayDateKey() }
    val entries by remember(userId) { db.diaryEntryDao().observeAll(userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val dreamGoals by remember(userId) { db.dreamGoalDao().observeAll(userId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val todayEntry = remember(entries, todayKey) { entries.firstOrNull { it.dateKey == todayKey } }
    val activeGoals = remember(dreamGoals) { dreamGoals.filter { it.status == "ACTIVE" } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("builtin_widget_diary"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = todayEntry?.let { "Today: ${it.mood}" } ?: "No diary note today",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${activeGoals.size} active goals",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val countToShow = if (densityMode == WidgetDensityMode.EXPANDED) 2 else 1
        val topGoals = activeGoals.take(countToShow)
        if (topGoals.isEmpty()) {
            Text(
                text = "Pin a Dream Goal inside Diary to track progress live here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            topGoals.forEach { goal ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${goal.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFB7185)
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (goal.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().clip(CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartStatBadge(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
