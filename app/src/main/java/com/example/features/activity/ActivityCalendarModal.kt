package com.example.features.activity

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.data.local.db.ActivityCategoryEntity
import com.example.core.data.local.db.ActivityCheckInEntity
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.designsystem.parseHexColor
import com.example.features.diary.todayDateKey
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RosePulse
import com.example.ui.theme.SolarAmber

fun activityCategoryIcon(categoryType: String): ImageVector = when (categoryType) {
    "WORK" -> Icons.Rounded.Work
    "GYM" -> Icons.Rounded.FitnessCenter
    "SKINCARE" -> Icons.Rounded.Spa
    "SKILL" -> Icons.Rounded.School
    "PLANNING" -> Icons.Rounded.Flag
    else -> Icons.Rounded.Star
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityCalendarModal(
    category: ActivityCategoryEntity,
    allCategories: List<ActivityCategoryEntity>,
    allCheckIns: List<ActivityCheckInEntity>,
    initialDateKey: String,
    customFieldNames: List<String>,
    onSwitchCategory: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onSaveCheckIn: (
        category: ActivityCategoryEntity,
        dateKey: String,
        status: String,
        hours: Double?,
        earnings: Double?,
        notes: String?,
        payload: ActivityMetricsPayload
    ) -> Unit,
    onDeleteCheckIn: (category: ActivityCategoryEntity, dateKey: String) -> Unit,
    onUpdateCustomFieldNames: (activityId: String, fields: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val todayKey = remember { todayDateKey() }
    val accent = parseHexColor(category.colorHex, MaterialTheme.colorScheme.primary)
    val categoryIcon = remember(category.categoryType) { activityCategoryIcon(category.categoryType) }

    val initialYm = remember(initialDateKey) { ActivityCalendarEngine.parseYearMonth(initialDateKey) }
    var displayYear by remember(category.id) { mutableIntStateOf(initialYm.first) }
    var displayMonth by remember(category.id) { mutableIntStateOf(initialYm.second) }
    var selectedDateKey by remember(category.id, initialDateKey) { mutableStateOf(initialDateKey) }
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var isEditingDate by remember(category.id, selectedDateKey) { mutableStateOf(false) }

    val categoryCheckIns = remember(allCheckIns, category.id) {
        allCheckIns.filter { it.activityId == category.id }
    }
    val checkInsByDate = remember(categoryCheckIns) {
        categoryCheckIns.associateBy { it.dateKey }
    }
    val calendarWeeks = remember(displayYear, displayMonth, checkInsByDate, todayKey) {
        ActivityCalendarEngine.buildMonthCalendarGrid(
            year = displayYear,
            monthZeroBased = displayMonth,
            checkInsByDate = checkInsByDate,
            todayKey = todayKey
        )
    }
    val stats = remember(categoryCheckIns, displayYear, displayMonth, todayKey) {
        ActivityCalendarEngine.computeStats(
            allCheckInsForActivity = categoryCheckIns,
            selectedYear = displayYear,
            selectedMonthZeroBased = displayMonth,
            todayKey = todayKey
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler { onDismiss() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                highlightColor = accent,
                contentPadding = 14.dp,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .testTag("activity_calendar_modal_${category.categoryType}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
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
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.2f))
                                    .border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon,
                                    contentDescription = category.name,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${category.name} Calendar",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Daily Accountability & Saved History",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("calendar_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close calendar")
                        }
                    }

                    // Activity switcher pills inside modal
                    if (allCategories.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(allCategories, key = { it.id }) { cat ->
                                val catAccent = parseHexColor(cat.colorHex, MaterialTheme.colorScheme.primary)
                                LiquidGlassPill(
                                    label = cat.name,
                                    selected = cat.id == category.id,
                                    accentColor = catAccent,
                                    icon = activityCategoryIcon(cat.categoryType),
                                    onClick = {
                                        isEditingDate = false
                                        onSwitchCategory(cat.id)
                                    }
                                )
                            }
                        }
                    }

                    // Streaks & Overall Stats Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalendarStatBadge(
                            label = "Streak",
                            value = "${stats.currentStreak}d",
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = SolarAmber,
                            modifier = Modifier.weight(1f)
                        )
                        CalendarStatBadge(
                            label = "Best",
                            value = "${stats.longestStreak}d",
                            icon = Icons.Rounded.EmojiEvents,
                            tint = accent,
                            modifier = Modifier.weight(1f)
                        )
                        CalendarStatBadge(
                            label = "Done",
                            value = "${stats.totalCompleted}",
                            icon = Icons.Rounded.CheckCircle,
                            tint = AuroraMint,
                            modifier = Modifier.weight(1f)
                        )
                        CalendarStatBadge(
                            label = "Missed",
                            value = "${stats.totalMissed}",
                            icon = Icons.Rounded.Cancel,
                            tint = RosePulse,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Daily / Weekly / Monthly Completion %
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.24f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompletionRateMini("Daily", stats.dailyCompletionPercent, AuroraMint)
                        CompletionRateMini("Weekly", stats.weeklyCompletionPercent, NeonCyan)
                        CompletionRateMini("Monthly", stats.monthlyCompletionPercent, accent)
                    }

                    // Month & Year Navigation Bar
                    LiquidGlassCard(
                        highlightColor = accent.copy(alpha = 0.6f),
                        contentPadding = 12.dp
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        val (y, m) = ActivityCalendarEngine.shiftMonth(displayYear, displayMonth, -1)
                                        displayYear = y
                                        displayMonth = m
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("calendar_prev_month_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { showMonthYearPicker = !showMonthYearPicker }
                                        .minimumInteractiveComponentSize()
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("calendar_month_year_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = ActivityCalendarEngine.formatMonthTitle(displayYear, displayMonth),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        if (showMonthYearPicker) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Choose month and year",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = {
                                            val (ty, tm) = ActivityCalendarEngine.parseYearMonth(todayKey)
                                            displayYear = ty
                                            displayMonth = tm
                                            selectedDateKey = todayKey
                                            onSelectDate(todayKey)
                                            showMonthYearPicker = false
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("calendar_today_btn")
                                    ) {
                                        Text("Today")
                                    }
                                    IconButton(
                                        onClick = {
                                            val (y, m) = ActivityCalendarEngine.shiftMonth(displayYear, displayMonth, 1)
                                            displayYear = y
                                            displayMonth = m
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("calendar_next_month_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                                    }
                                }
                            }

                            // Inline Month & Year Switcher
                            AnimatedVisibility(visible = showMonthYearPicker) {
                                MonthYearPickerGrid(
                                    selectedYear = displayYear,
                                    selectedMonthZeroBased = displayMonth,
                                    accent = accent,
                                    onYearChange = { displayYear = it },
                                    onSelectMonth = { m ->
                                        displayMonth = m
                                        showMonthYearPicker = false
                                    }
                                )
                            }

                            // Weekday Headers & Calendar Weeks Grid (strictly equal 7 columns, zero overlap)
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val cellSpacing = if (maxWidth >= 340.dp) 6.dp else 4.dp
                                val approxCellWidth = ((maxWidth - cellSpacing * 6) / 7f).coerceAtLeast(28.dp)
                                val cellHeight = approxCellWidth.coerceIn(48.dp, 54.dp)

                                Column(verticalArrangement = Arrangement.spacedBy(cellSpacing)) {
                                    // Weekday Headers (Mon - Sun)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(cellSpacing)
                                    ) {
                                        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { dayName ->
                                            Box(
                                                modifier = Modifier.weight(1f),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = dayName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }

                                    // Calendar Weeks Grid
                                    calendarWeeks.forEach { week ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(cellSpacing)
                                        ) {
                                            week.forEach { cell ->
                                                CalendarDayGridCell(
                                                    cell = cell,
                                                    isSelected = cell.dateKey == selectedDateKey,
                                                    isToday = cell.dateKey == todayKey,
                                                    accent = accent,
                                                    onClick = {
                                                        selectedDateKey = cell.dateKey
                                                        onSelectDate(cell.dateKey)
                                                        isEditingDate = false
                                                        if (!cell.isCurrentMonth) {
                                                            val (cy, cm) = ActivityCalendarEngine.parseYearMonth(cell.dateKey)
                                                            displayYear = cy
                                                            displayMonth = cm
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(cellHeight)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Color Legend
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                CalendarLegendItem("Completed", AuroraMint)
                                CalendarLegendItem("Partial", SolarAmber)
                                CalendarLegendItem("Missed", RosePulse)
                                CalendarLegendItem("Pending", NeonCyan)
                                CalendarLegendItem("Upcoming", MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
                            }
                        }
                    }

                    // Monthly Summary & Activity-Specific Rollup
                    MonthlySummaryCard(
                        category = category,
                        monthTitle = ActivityCalendarEngine.formatMonthTitle(displayYear, displayMonth),
                        stats = stats,
                        accent = accent
                    )

                    // Selected Date Inspector & Inline Editor
                    val resolvedCustomFields = remember(customFieldNames, category.categoryType) {
                        customFieldNames.ifEmpty {
                            ActivityMetricsCodec.defaultCustomFieldNames(category.categoryType)
                        }
                    }
                    ActivityDateDetailAndEditorCard(
                        category = category,
                        dateKey = selectedDateKey,
                        todayKey = todayKey,
                        accent = accent,
                        checkIn = checkInsByDate[selectedDateKey],
                        customFieldNames = resolvedCustomFields,
                        isEditing = isEditingDate,
                        onSetEditing = { isEditingDate = it },
                        onSave = { status, hours, earnings, notes, payload ->
                            onSaveCheckIn(category, selectedDateKey, status, hours, earnings, notes, payload)
                        },
                        onDeleteRecord = {
                            onDeleteCheckIn(category, selectedDateKey)
                        },
                        onUpdateCustomFieldNames = { fields ->
                            onUpdateCustomFieldNames(category.id, fields)
                        },
                        onJumpToToday = {
                            val (ty, tm) = ActivityCalendarEngine.parseYearMonth(todayKey)
                            displayYear = ty
                            displayMonth = tm
                            selectedDateKey = todayKey
                            onSelectDate(todayKey)
                            isEditingDate = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarStatBadge(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tint
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun CompletionRateMini(label: String, percent: Int, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(tint)
        )
        Text(
            text = "$label ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthYearPickerGrid(
    selectedYear: Int,
    selectedMonthZeroBased: Int,
    accent: Color,
    onYearChange: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onYearChange(selectedYear - 1) },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous year")
            }
            Text(
                text = selectedYear.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            IconButton(
                onClick = { onYearChange(selectedYear + 1) },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next year")
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (0..11).forEach { m ->
                LiquidGlassPill(
                    label = ActivityCalendarEngine.monthShortName(m),
                    selected = m == selectedMonthZeroBased,
                    accentColor = accent,
                    onClick = { onSelectMonth(m) }
                )
            }
        }
    }
}

@Composable
private fun CalendarDayGridCell(
    cell: CalendarDayCell,
    isSelected: Boolean,
    isToday: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stateColor = statusAccentColor(cell.state)
    val bgAlpha = when (cell.state) {
        CalendarDayState.COMPLETED -> 0.28f
        CalendarDayState.PARTIAL -> 0.20f
        CalendarDayState.MISSED -> 0.14f
        CalendarDayState.PENDING -> 0.16f
        CalendarDayState.UPCOMING -> 0.08f
    }
    val cellBg = if (cell.state == CalendarDayState.UPCOMING) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
    } else {
        stateColor.copy(alpha = bgAlpha)
    }
    val borderColor = when {
        isSelected -> accent
        isToday -> NeonCyan
        cell.state == CalendarDayState.UPCOMING -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        else -> stateColor.copy(alpha = 0.45f)
    }
    val borderWidth = if (isSelected) 2.dp else 1.dp
    val cellShape = RoundedCornerShape(10.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .alpha(if (cell.isCurrentMonth) 1f else 0.45f)
            .clip(cellShape)
            .background(cellBg)
            .border(borderWidth, borderColor, cellShape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("calendar_day_${cell.dateKey}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = cell.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                color = if (cell.state == CalendarDayState.UPCOMING) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(3.dp))
        when (cell.state) {
            CalendarDayState.COMPLETED -> Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AuroraMint)
            )
            CalendarDayState.PARTIAL -> Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(SolarAmber)
            )
            CalendarDayState.MISSED -> Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(RosePulse)
            )
            CalendarDayState.PENDING -> Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, NeonCyan, CircleShape)
            )
            CalendarDayState.UPCOMING -> Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
            )
        }
        }
    }
}

@Composable
private fun CalendarLegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MonthlySummaryCard(
    category: ActivityCategoryEntity,
    monthTitle: String,
    stats: ActivityCalendarStats,
    accent: Color
) {
    LiquidGlassCard(
        highlightColor = accent.copy(alpha = 0.55f),
        contentPadding = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$monthTitle Summary",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${stats.monthlyCompletionPercent}% Completion",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            LinearProgressIndicator(
                progress = { (stats.monthlyCompletionPercent / 100f).coerceIn(0f, 1f) },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
            )

            Text(
                text = "${stats.monthCompleted} Completed • ${stats.monthPartial} Partial • ${stats.monthMissed} Missed • ${stats.monthPending} Pending • ${stats.monthUpcoming} Upcoming",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val activityRollup = when (category.categoryType) {
                "WORK" -> "Work Month Totals: ${String.format("%.1f", stats.monthTotalHours)}h logged • ₹${stats.monthTotalEarnings.toInt()} earned"
                "GYM" -> "Gym Month Totals: ${stats.monthGymMinutes} min • Avg ${stats.monthAvgProtein}g protein • Avg ${String.format("%.1f", stats.monthAvgHydration)}L water"
                "SKINCARE" -> "Skin Care Month Totals: ${stats.monthMorningRoutines} AM routines • ${stats.monthEveningRoutines} PM routines"
                "SKILL" -> "Skill Month Totals: ${stats.monthSkillMinutes} min practiced • Avg ${stats.monthAvgSkillProgress}% progress"
                else -> "Month Time Logged: ${String.format("%.1f", stats.monthTotalHours)}h across check-ins"
            }
            Text(
                text = activityRollup,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
